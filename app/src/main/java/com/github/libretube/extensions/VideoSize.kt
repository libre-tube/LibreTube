package com.github.libretube.extensions

import android.util.Rational
import androidx.media3.common.VideoSize

fun VideoSize.toAspectRatio(): Rational {
    val ratio = (width.toFloat() / height)
    return when {
        ratio.isNaN() -> Rational(4, 3)
        ratio <= 0.418410 -> Rational(41841, 100000)
        ratio >= 2.390000 -> Rational(239, 100)
        else -> Rational(width, height)
    }
}
