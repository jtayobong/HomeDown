package io.github.jtayobong.homedown.automation

import io.github.jtayobong.homedown.data.CubicBezier
import kotlin.math.hypot
import kotlin.math.roundToInt

/** A curve control point in hundredths. */
data class CurvePoint(val x: Int, val y: Int) {
    fun distanceTo(other: CurvePoint) = hypot((x - other.x).toFloat(), (y - other.y).toFloat())
}

val CubicBezier.first get() = CurvePoint(x1, y1)
val CubicBezier.second get() = CurvePoint(x2, y2)

/**
 * The next drag that brings [current] closer to [target], as the points to pass through, or null
 * when they match. Call it again with the curve read from the screen after each drag.
 *
 * Touching overlapping points picks up the first one, so it is parked elsewhere before the second
 * is moved.
 */
fun nextCurveDrag(current: CubicBezier, target: CubicBezier): List<CurvePoint>? = when {
    current.second != target.second ->
        if (current.first.distanceTo(current.second) < MIN_SEPARATION) {
            drag(current.first, PARKING_SPOTS.maxBy { it.distanceTo(current.second) })
        } else {
            drag(current.second, target.second)
        }
    current.first != target.first -> drag(current.first, target.first)
    else -> null
}

/** Moves the first point of [curve] away and back, to have the curve saved as it is. */
fun confirmingDrag(curve: CubicBezier): List<CurvePoint> = drag(curve.first, curve.first)

/** Short drags take a detour, so they aren't mistaken for a tap. */
private fun drag(from: CurvePoint, to: CurvePoint): List<CurvePoint> {
    if (from.distanceTo(to) >= MIN_DRAG) return listOf(from, to)
    val detour = from.copy(x = if (from.x < 50) from.x + DETOUR else from.x - DETOUR)
    return listOf(from, detour, to)
}

/** Reads text such as `cubic-bezier(0.2, 0.94, 0.05, 1.0)`. */
fun parseCurve(text: String): CubicBezier? {
    val values = NUMBER.findAll(text).map { (it.value.toFloat() * 100).roundToInt() }.toList()
    if (values.size != 4 || values.any { it !in CubicBezier.RANGE }) return null
    return CubicBezier(values[0], values[1], values[2], values[3])
}

// In hundredths of the pad's size.
private const val MIN_SEPARATION = 15f
private const val MIN_DRAG = 10f
private const val DETOUR = 20
private val PARKING_SPOTS =
    listOf(CurvePoint(20, 20), CurvePoint(20, 80), CurvePoint(80, 20), CurvePoint(80, 80))
private val NUMBER = Regex("""-?\d+\.\d+""")
