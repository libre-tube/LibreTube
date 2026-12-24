package com.github.libretube.player

import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.github.libretube.player.parser.CompositeBuffer
import com.github.libretube.player.parser.PlaybackRequest
import com.github.libretube.player.parser.SabrClient
import java.io.IOException

@UnstableApi
class SabrDataSource(
    private val sabrClient: SabrClient,
) : BaseDataSource(true) {
    private var data: CompositeBuffer? = null

    class Factory(
        private val sabrClient: SabrClient
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource = SabrDataSource(sabrClient)
    }

    override fun open(dataSpec: DataSpec): Long {
        val playbackRequest = dataSpec.customData as? PlaybackRequest
            ?: throw IOException("Missing playback request")

        transferInitializing(dataSpec)
        transferStarted(dataSpec)
        val segment = try {
            sabrClient.getNextSegment(playbackRequest)
        } catch (e: Exception) {
            Log.e(
                SabrClient::class.java.name,
                "open: failed to get segment ${playbackRequest.segment} for ${playbackRequest.format.itag}: $e"
            )
            throw IOException(
                "Failed to get segment ${playbackRequest.segment} for ${playbackRequest.format.itag}",
                e
            )
        } catch (e: AssertionError) {
            // AssertionErrors are Errors and would otherwise escape to ExoPlayer's loader thread
            // and crash the whole app instead of failing this load.
            Log.e(
                SabrClient::class.java.name,
                "open: assertion failed to get segment ${playbackRequest.segment} for ${playbackRequest.format.itag}: $e"
            )
            throw IOException(
                "Failed to get segment ${playbackRequest.segment} for ${playbackRequest.format.itag}",
                e
            )
        } ?: run {
            Log.w(
                SabrClient::class.java.name,
                "open: segment ${playbackRequest.segment} for ${playbackRequest.format.itag} is not available"
            )
            throw IOException(
                "Segment ${playbackRequest.segment} for ${playbackRequest.format.itag} is not available"
            )
        }

        val buffer = CompositeBuffer(segment.data)
        data = buffer
        return buffer.remaining().toLong()
    }

    override fun getUri(): Uri? {
        if (data?.hasRemaining() != true) {
            // signal that this data source failed to be opened
            return null
        }
        return sabrClient.url.toUri()
    }

    override fun close() {
        transferEnded()
        data = null
    }

    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        val data = data ?: return C.RESULT_END_OF_INPUT
        if (length == 0) {
            return 0;
        }

        if (!data.hasRemaining()) {
            return C.RESULT_END_OF_INPUT
        }

        val bytesToRead = minOf(length, data.remaining())
        data.read(buffer, offset, bytesToRead)

        // this is not the actual amount of bytes transferred, since the SABR stream has some overhead,
        // e.g. for format metadata
        bytesTransferred(bytesToRead)
        return bytesToRead
    }
}