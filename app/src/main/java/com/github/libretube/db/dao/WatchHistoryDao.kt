package com.github.libretube.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.github.libretube.api.obj.WatchHistoryEntry
import com.github.libretube.api.obj.WatchHistoryEntryMetadata
import com.github.libretube.db.DatabaseHelper
import com.github.libretube.db.obj.WatchHistoryItem

data class WatchHistoryRow(
    @Embedded val item: WatchHistoryItem,
    val rowId: Long,
    val watchPosition: Long?
) {
    fun toWatchHistoryEntry(): WatchHistoryEntry {
        return WatchHistoryEntry(
            metadata = WatchHistoryEntryMetadata(
                videoId = item.videoId,
                finished = watchPosition?.let { DatabaseHelper.isVideoWatched(it, item.duration) }
                    ?: false,
                addedDate = -1,
                positionMillis = watchPosition,
            ),
            video = item.toStreamItem()
        )
    }
}

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watchHistoryItem")
    suspend fun getAll(): List<WatchHistoryItem>

    @Query(
        """
        SELECT h.*, h.rowid AS rowId, p.position AS watchPosition
        FROM watchHistoryItem AS h
        LEFT JOIN watchPosition AS p ON p.videoId = h.videoId
        WHERE h.rowid <= :cursor AND (
            :watched IS NULL OR (
                p.position IS NOT NULL
                AND (
                    (
                        (h.duration IS NULL OR h.duration <= 0)
                        AND p.position = 9223372036854775807
                    )
                    OR (
                        h.duration > 0
                        AND
                        h.duration - p.position / 1000 <= :absoluteWatchedThresholdSeconds
                        AND p.position / 1000 >= :relativeWatchedThreshold * h.duration
                    )
                )
            ) = :watched
        )
        ORDER BY h.rowid DESC
        LIMIT :limit
        """
    )
    suspend fun getPage(
        limit: Int,
        cursor: Long,
        watched: Boolean?,
        absoluteWatchedThresholdSeconds: Float,
        relativeWatchedThreshold: Float
    ): List<WatchHistoryRow>

    @Query("SELECT COUNT(videoId) FROM watchHistoryItem")
    suspend fun getSize(): Int

    @Query(
        """
        SELECT h.*, h.rowid AS rowId, p.position AS watchPosition
        FROM watchHistoryItem AS h
        LEFT JOIN watchPosition AS p ON p.videoId = h.videoId
        WHERE h.videoId = :videoId
        LIMIT 1
        """
    )
    suspend fun findById(videoId: String): WatchHistoryRow?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(watchHistoryItem: WatchHistoryItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(watchHistoryItems: List<WatchHistoryItem>)

    @Delete
    suspend fun delete(watchHistoryItem: WatchHistoryItem)

    @Query("SELECT * FROM watchHistoryItem LIMIT 1 OFFSET 0")
    suspend fun getOldest(): WatchHistoryItem

    @Query("DELETE FROM watchHistoryItem WHERE videoId = :id")
    suspend fun deleteByVideoId(id: String)

    @Query("DELETE FROM watchHistoryItem")
    suspend fun deleteAll()
}
