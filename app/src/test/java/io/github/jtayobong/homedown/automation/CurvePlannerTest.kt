package io.github.jtayobong.homedown.automation

import io.github.jtayobong.homedown.data.CubicBezier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurvePlannerTest {
    @Test
    fun `reads Home Up's curve text`() {
        assertEquals(CubicBezier(20, 94, 5, 100), parseCurve("cubic-bezier(0.2, 0.94, 0.05, 1.0)"))
        assertEquals(CubicBezier(5, 30, 0, 99), parseCurve("cubic-bezier(0.05, 0.3, 0.0, 0.99)"))
        listOf("", "cubic-bezier(0.2, 0.94, 0.05)", "cubic-bezier(1.2, 0.0, 0.0, 1.0)", "cubic-bezier(0.1, -0.5, 0.0, 1.0)")
            .forEach { assertNull(it, parseCurve(it)) }
    }

    @Test
    fun `does nothing when the curve matches`() {
        val curve = CubicBezier(20, 94, 5, 100)
        assertNull(nextCurveDrag(curve, curve))
    }

    @Test
    fun `parks the first point when it covers the second`() {
        val drag = nextCurveDrag(CubicBezier(0, 100, 0, 100), CubicBezier(0, 100, 30, 90))!!
        assertEquals(CurvePoint(0, 100), drag.first())
        assertTrue(drag.last().distanceTo(CurvePoint(0, 100)) > 15)
    }

    @Test
    fun `short drags take a detour`() {
        val drag = nextCurveDrag(CubicBezier(20, 94, 80, 10), CubicBezier(21, 94, 80, 10))!!
        assertEquals(3, drag.size)
        assertEquals(CurvePoint(21, 94), drag.last())
    }

    @Test
    fun `always reaches the target, even when the first point is picked up by mistake`() {
        val corners = listOf(0, 3, 50, 97, 100)
        val curves = corners.flatMap { a -> corners.flatMap { b -> corners.map { c -> CubicBezier(a, b, c, a) } } }
        for (from in curves) for (to in curves) {
            var now = from
            var drags = 0
            while (true) {
                val drag = nextCurveDrag(now, to) ?: break
                val end = drag.last()
                now = if (drag.first().distanceTo(now.first) < 8) now.copy(x1 = end.x, y1 = end.y)
                else now.copy(x2 = end.x, y2 = end.y)
                assertTrue("$from to $to", ++drags <= 3)
            }
            assertEquals(to, now)
        }
    }
}
