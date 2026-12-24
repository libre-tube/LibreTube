package com.github.libretube.extensions

import android.util.Rational
import androidx.media3.common.VideoSize

private val MINIMUM = Rational(41841, 100000)
private val MAXIMUM = Rational(239, 100)
private val DEFAULT = Rational(4, 3)

fun VideoSize.toAspectRatio(): Rational {
    val rational = Rational(width, height)
    return if (rational.isFinite) rational.coerceIn(MINIMUM, MAXIMUM) else DEFAULT
}
