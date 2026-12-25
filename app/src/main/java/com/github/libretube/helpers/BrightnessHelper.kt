package com.github.libretube.helpers

import android.app.Activity
import android.view.WindowManager
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max

class BrightnessHelper(
    activity: Activity,
    /* Dim amount in addition to screen brightness.
    * 0 = don't dim at all, 1 = black screen
     */
    private val setExtraDim: (Float) -> Unit
) {
    private val window = activity.window

    /**
     * Wrapper for the current screen brightness, linearly scaled between 0 and 1.
     */
    var windowBrightness: Float = gammaToLinear(window.attributes.screenBrightness).coerceIn(0f, 1f)
        set(value) {
            if (value.isNaN()) return

            val brightness = linearToGamma((value - EXTRA_DIM_THRESHOLD) / (1 - EXTRA_DIM_THRESHOLD)).coerceIn(0f, 1f)
            val extraDim = max(EXTRA_DIM_THRESHOLD - value, 0f) * (EXTRA_DIM_MAX / EXTRA_DIM_THRESHOLD)

            // until EXTRA_DIM_THRESHOLD: change screen brightness
            // after that: set extra dim amount until EXTRA_DIM_MAX
            window.attributes = window.attributes.apply { screenBrightness = max(0f, brightness) }
            setExtraDim(extraDim)

            savedWindowBrightness = value
            field = value
        }

    /**
     * Wrapper for the brightness saved per session.
     * Used to restore the previous fullscreen brightness when entering fullscreen.
     */
    var savedWindowBrightness = windowBrightness
        private set

    /**
     * Restore screen brightness to device system brightness.
     */
    fun resetToSystemBrightness() {
        window.attributes = window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        setExtraDim(0f)
    }

    /**
     * Set current screen brightness to saved brightness value.
     */
    fun restoreSavedBrightness() {
        windowBrightness = savedWindowBrightness
    }

    /**
     * Logarithmically scale brightness changes, in order to have more control over the lower brightness area
     * @param value brightness value in the interval [0, 1]
     * @return scaled brightness value in the same interval [0, 1]
     *
     * see https://tunjid.medium.com/reverse-engineering-android-pies-logarithmic-brightness-curve-ecd41739d7a2
     * and resolve the formula to x=... the constants are slightly adjusted to actually reach 100% max
     */
    private fun linearToGamma(value: Float): Float {
        // original formula: (Math.exp((value*100+9.411)/19.811) / 255.0).toFloat()
        return (exp((value * LINEAR_MAX + LINEAR_OFFSET) / SCALING_FACTOR) / GAMMA_MAX).toFloat()
    }

    /**
     * Inverse method for [linearToGamma]
     */
    private fun gammaToLinear(value: Float): Float {
        return ((SCALING_FACTOR * ln(value * GAMMA_MAX) - LINEAR_OFFSET) / LINEAR_MAX).toFloat()
    }

    companion object {
        // constants only used for linear-gamma conversion
        private const val GAMMA_MAX = 255.0
        private const val LINEAR_MAX = 100.0
        private const val LINEAR_OFFSET = 9.7
        private const val SCALING_FACTOR = 19.9

        // constants for dimming the screen even more than the minimum screen brightness
        private const val EXTRA_DIM_THRESHOLD = 0.1f
        private const val EXTRA_DIM_MAX = 0.8f
    }
}
