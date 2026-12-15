package io.github.jtayobong.homedown.automation

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

class SliderAimTest {
    /** Home Up's stiffness sliders have the most steps: 850. */
    private val stiffness = SliderState(min = 50, max = 900, value = 50)

    /** Taps a slider that is [width] px wide, the way Android and Home Up do, until it has [wanted]. */
    private fun tapUntilSet(wanted: Int, width: Int, density: Float, trackOffset: Float): Int {
        val aim = SliderAim(Bounds(200, 0, 200 + width, 100), stiffness, density)
        val start = 200 + 10 * density + trackOffset
        val length = width - 25 * density
        var x = aim.xFor(wanted)
        var actual = 0
        repeat(5) { attempt ->
            // Android rounds a tap to a whole pixel.
            val fraction = ((x.roundToInt() - start) / length).coerceIn(0f, 1f)
            actual = (stiffness.min + fraction * (stiffness.max - stiffness.min)).roundToInt()
            if (abs(actual - wanted) <= if (attempt == 0) 0 else aim.tolerance) return actual
            x = aim.correct(x, wanted, actual)
        }
        return actual
    }

    private fun missed(width: Int, density: Float, allowed: Int) =
        listOf(-3f, -1.4f, -0.6f, 0f, 0.3f, 0.5f, 1.2f, 3f).flatMap { offset ->
            (stiffness.min + 5..stiffness.max - 5)
                .filter { abs(tapUntilSet(it, width, density, offset) - it) > allowed }
        }

    @Test
    fun `reaches every value when there is a pixel for each`() {
        assertEquals("QHD+", emptyList<Int>(), missed(width = 1165, density = 3.5f, allowed = 0))
        assertEquals("wider", emptyList<Int>(), missed(width = 1450, density = 3.5f, allowed = 0))
        assertEquals("much wider", emptyList<Int>(), missed(width = 2000, density = 3.5f, allowed = 0))
    }

    @Test
    fun `gets within one step when there are fewer pixels than values`() {
        assertEquals("FHD+", emptyList<Int>(), missed(width = 873, density = 2.625f, allowed = 1))
        assertEquals("HD+", emptyList<Int>(), missed(width = 582, density = 1.75f, allowed = 1))
    }
}
