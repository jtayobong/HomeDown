package io.github.jtayobong.homedown.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TuningTest {
    private val homeGesture =
        BuiltInPreset.HOME_GESTURE_STARTING_POINT.tuning as HomeGestureTuning.Advanced
    private val appOpen = BuiltInPreset.APP_OPEN_STARTING_POINT.tuning as AppOpenTuning.Advanced

    @Test
    fun `sliders accept their limits and reject values beyond them`() {
        HomeGestureSlider.entries.forEach { slider ->
            fun with(value: Int) = homeGesture.copy(sliders = homeGesture.sliders + (slider to value))
            with(slider.range.first)
            with(slider.range.last)
            assertRejected { with(slider.range.first - 1) }
            assertRejected { with(slider.range.last + 1) }
        }
        AppOpenSlider.entries.forEach { slider ->
            fun with(value: Int) = appOpen.copy(sliders = appOpen.sliders + (slider to value))
            with(slider.range.first)
            with(slider.range.last)
            assertRejected { with(slider.range.first - 1) }
            assertRejected { with(slider.range.last + 1) }
        }
    }

    @Test
    fun `advanced tunings must set every slider and curve`() {
        assertRejected { homeGesture.copy(sliders = homeGesture.sliders - HomeGestureSlider.HOME_DURATION) }
        assertRejected { homeGesture.copy(curves = homeGesture.curves - HomeGestureCurve.HOME) }
        assertRejected { appOpen.copy(sliders = appOpen.sliders - AppOpenSlider.HOME_DURATION) }
        assertRejected { appOpen.copy(curves = appOpen.curves - AppOpenCurve.HOME) }
    }

    @Test
    fun `other values are range checked`() {
        assertRejected { HomeGestureTuning.Simple(101) }
        assertRejected { HomeMotion.Scale(49) }
        assertRejected { HomeMotion.VerticalMove(401) }
        assertRejected { CubicBezier(0, 0, 0, 101) }
        assertRejected { CubicBezier(-1, 0, 0, 0) }
        assertRejected { Preset("  ", HomeGestureTuning.Simple(50)) }
    }

    @Test
    fun `covers the 22 mapped sliders and 10 curves`() {
        // Each feature's Scale and Vertical move sliders are modelled by HomeMotion.
        assertEquals(22, HomeGestureSlider.entries.size + AppOpenSlider.entries.size + 2 * 2)
        assertEquals(10, HomeGestureCurve.entries.size + AppOpenCurve.entries.size)
    }

    private fun assertRejected(block: () -> Unit) {
        assertThrows(IllegalArgumentException::class.java) { block() }
    }
}
