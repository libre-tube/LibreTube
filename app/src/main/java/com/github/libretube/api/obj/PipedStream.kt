package com.github.libretube.api.obj

import android.os.Parcelable
import com.github.libretube.db.obj.DownloadItem
import com.github.libretube.enums.FileType
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable
import kotlin.io.path.Path

@Serializable
@Parcelize
data class PipedStream(
    var url: String? = null,
    val format: String? = null,
    val quality: String? = null,
    val mimeType: String? = null,
    val codec: String? = null,
    val videoOnly: Boolean? = null,
    val bitrate: Int? = null,
    val initStart: Int? = null,
    val initEnd: Int? = null,
    val indexStart: Int? = null,
    val indexEnd: Int? = null,
    val width: Int? = null,
    val height: Int? = null,
    val fps: Int? = null,
    val durationMs: Long? = null,
    val audioTrackName: String? = null,
    val audioTrackId: String? = null,
    val contentLength: Long = -1,
    val audioTrackType: String? = null,
    val audioTrackLocale: String? = null,
    val itag: Int? = null,
    val lastModified: Long? = null,
    val isDrc: Boolean? = null,
    val xtags: String? = null,
): Parcelable {
    private fun getQualityString(videoId: String): String {
        return "${videoId}_${quality?.replace(" ", "_")}_$format." +
            mimeType?.split("/")?.last()
    }

    fun toDownloadItem(fileType: FileType, videoId: String) = DownloadItem(
        type = fileType,
        videoId = videoId,
        fileName = getQualityString(videoId),
        path = Path(""),
        format = format,
        quality = quality,
        language = audioTrackLocale,
        downloadSize = contentLength
    )

    /**
     * Whether the stream is using high dynamic range colors.
     *
     */
    // Source: https://gist.github.com/MartinEesmaa/2f4b261cb90a47e9c41ba115a011a4aa
    fun isHdr() = itag!! in 330..337 || itag in 694..702
}
