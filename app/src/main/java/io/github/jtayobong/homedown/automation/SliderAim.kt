package io.github.jtayobong.homedown.automation

import kotlin.math.round
import kotlin.math.sign

/**
 * Works out where to tap a slider for one value. The track is inset from the slider's bounds by
 * amounts measured on one phone, so callers must read the value back and use [correct].
 *
 * Android rounds taps to whole pixels, so this only uses those. It remembers which ones were too low
 * or too high: where a value has a single pixel, the next guess could otherwise keep jumping over it.
 */
class SliderAim(bounds: Bounds, private val slider: SliderState, density: Float) {
    private val start = bounds.left + TRACK_START_DP * density
    private val end = bounds.right - TRACK_END_DP * density
    private val pxPerStep = (end - start) / (slider.max - slider.min).coerceAtLeast(1)

    /** The pixels that may still give the wanted value. */
    private var first = bounds.left.toFloat()
    private var last = bounds.right - 1f

    /** Steps a tap may be off by: none, unless the slider has more steps than pixels. */
    val tolerance = if (pxPerStep < 1f) 1 else 0

    fun xFor(value: Int): Float = round(start + (value - slider.min) * pxPerStep).coerceIn(first, last)

    /** The next x to try after tapping [x] gave [actual] instead of [wanted]. */
    fun correct(x: Float, wanted: Int, actual: Int): Float {
        if (actual < wanted) first = maxOf(first, x + 1) else last = minOf(last, x - 1)
        // No pixel gives this value.
        if (first > last) return x
        val shift = (wanted - actual) * pxPerStep
        return (x + if (round(shift) == 0f) sign(shift) else round(shift)).coerceIn(first, last)
    }

    private companion object {
        const val TRACK_START_DP = 10f
        const val TRACK_END_DP = 15f
    }
}
