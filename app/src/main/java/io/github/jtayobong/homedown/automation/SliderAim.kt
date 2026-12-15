package io.github.jtayobong.homedown.automation

import kotlin.math.abs
import kotlin.math.sign

/**
 * Works out where to tap a slider for a value. The track is inset from the slider's bounds by
 * amounts measured on one phone, so callers must read the value back and use [correct].
 */
class SliderAim(private val bounds: Bounds, private val slider: SliderState, density: Float) {
    private val start = bounds.left + TRACK_START_DP * density
    private val end = bounds.right - TRACK_END_DP * density
    private val pxPerStep = (end - start) / (slider.max - slider.min).coerceAtLeast(1)

    /** Steps a tap may be off by: none, unless the slider has more steps than pixels. */
    val tolerance = if (pxPerStep < 1f) 1 else 0

    fun xFor(value: Int): Float = clamp(start + (value - slider.min) * pxPerStep)

    /** The next x to try after tapping [x] gave [actual] instead of [wanted]. */
    fun correct(x: Float, wanted: Int, actual: Int): Float {
        val shift = (wanted - actual) * pxPerStep
        return clamp(x + if (abs(shift) < 1f) sign(shift) else shift)
    }

    private fun clamp(x: Float) = x.coerceIn(bounds.left.toFloat(), bounds.right - 1f)

    private companion object {
        const val TRACK_START_DP = 10f
        const val TRACK_END_DP = 15f
    }
}
