package com.github.libretube.ui.listeners

import android.text.format.DateUtils
import android.view.View
import android.view.ViewGroup.MarginLayoutParams
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat
import androidx.core.view.isGone
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.TimeBar
import com.github.libretube.api.obj.ChapterSegment
import com.github.libretube.databinding.ExoStyledPlayerControlViewBinding
import com.github.libretube.helpers.PlayerHelper
import com.github.libretube.ui.interfaces.TimeFrameReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.absoluteValue

@UnstableApi
class SeekbarPreviewListener(
    private val timeFrameReceiver: TimeFrameReceiver,
    private val playerBinding: ExoStyledPlayerControlViewBinding,
    private val duration: Long,
    private val chapters: List<ChapterSegment>
) : TimeBar.OnScrubListener {
    private var currentChapterIndex: Int? = null
    private var lastPreviewPosition = Long.MAX_VALUE
    private var prevProcessPreviewJob : Job? = null

    override fun onScrubStart(timeBar: TimeBar, position: Long) {
        processPreview(position)
    }

    /**
     * Show a preview of the scrubber position
     */
    override fun onScrubMove(timeBar: TimeBar, position: Long) {
        playerBinding.seekbarPreviewPosition.text = DateUtils.formatElapsedTime(position / 1000)
        updateChapterName(position)

        // minimum of five seconds of additional seeking in order to show a preview
        if ((lastPreviewPosition - position).absoluteValue < 5000) {
            updatePreviewX(position)
            return
        }

        playerBinding.previewProgressIndicator.isVisible = true
        processPreview(position)
        updatePreviewX(position)
    }

    /**
     * Hide the seekbar preview with a short delay
     */
    override fun onScrubStop(timeBar: TimeBar, position: Long, canceled: Boolean) {
        prevProcessPreviewJob?.cancel()
        prevProcessPreviewJob = null

        // animate the disappearance of the preview image
        playerBinding.seekbarPreview.animate()
            .alpha(0f)
            .translationYBy(30f)
            .setDuration(200)
            .withEndAction {
                playerBinding.seekbarPreview.isGone = true
                playerBinding.seekbarPreview.translationY -= 30f
                playerBinding.seekbarPreview.alpha = 1f
            }
            .start()
    }

    /**
     * Make a request to get the image frame and update its position
     */
    private fun processPreview(position: Long) {
        prevProcessPreviewJob?.cancel()
        prevProcessPreviewJob = CoroutineScope(Dispatchers.IO).launch {
            lastPreviewPosition = position

            val frame = timeFrameReceiver.getFrameAtTime(position)
            withContext(Dispatchers.Main) {
                playerBinding.previewProgressIndicator.isInvisible = true
                playerBinding.seekbarPreviewImage.setImageBitmap(frame)
                playerBinding.seekbarPreview.isVisible = true
            }
        }
    }

    /**
     * Update the offset of the preview image to fit the current scrubber position
     */
    private fun updatePreviewX(position: Long) {
        playerBinding.seekbarPreview.updateLayoutParams<MarginLayoutParams> {
            val parentWidth = (playerBinding.seekbarPreview.parent as View).width
            // calculate the center-offset of the preview image view
            val offset = parentWidth * (position.toFloat() / duration.toFloat()) -
                playerBinding.seekbarPreview.width / 2
            // normalize the offset to keep a minimum distance at left and right
            val maxPadding = parentWidth - MIN_PADDING - playerBinding.seekbarPreview.width
            marginStart = offset.toInt().coerceIn(MIN_PADDING, maxPadding)
        }
    }

    /**
     * Update the displayed chapter name to fit the current scrubber position,
     * with haptic feedback if it changed.
     */
    private fun updateChapterName(position: Long) {
        val chapterIndex = PlayerHelper.getCurrentChapterIndex(position, chapters)?.also {
            playerBinding.seekbarPreviewChapterName.text = chapters[it].title
        }
        playerBinding.seekbarPreviewChapterNameContainer.isVisible = chapterIndex != null

        if (chapterIndex != currentChapterIndex) {
            currentChapterIndex = chapterIndex
            ViewCompat.performHapticFeedback(playerBinding.seekbarPreviewChapterName,
                HapticFeedbackConstantsCompat.SEGMENT_FREQUENT_TICK)
        }
    }

    companion object {
        /**
         * The minimum start and end padding for the seekbar preview
         */
        const val MIN_PADDING = 20
    }
}
