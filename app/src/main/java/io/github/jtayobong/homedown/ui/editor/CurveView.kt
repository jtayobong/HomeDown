package io.github.jtayobong.homedown.ui.editor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.withStyledAttributes
import io.github.jtayobong.homedown.data.CubicBezier
import kotlin.math.min

/** Draws a curve and its two points. It is only a preview: the sliders below it do the editing. */
class CurveView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    var curve = CubicBezier(0, 0, 100, 100)
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val framePaint = strokePaint(1f)
    private val handlePaint = strokePaint(1.5f)
    private val curvePaint = strokePaint(3f)
    private val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        context.withStyledAttributes(attrs = intArrayOf(android.R.attr.textColorSecondary)) {
            framePaint.color = getColor(0, 0)
            framePaint.alpha = FRAME_ALPHA
            handlePaint.color = getColor(0, 0)
        }
        context.withStyledAttributes(attrs = intArrayOf(androidx.appcompat.R.attr.colorPrimary)) {
            curvePaint.color = getColor(0, 0)
            pointPaint.color = getColor(0, 0)
        }
    }

    override fun onDraw(canvas: Canvas) {
        val margin = POINT_RADIUS_DP * density
        val size = min(width, height) - 2 * margin
        val left = (width - size) / 2
        val bottom = (height + size) / 2
        fun x(value: Int) = left + size * value / 100f
        fun y(value: Int) = bottom - size * value / 100f

        canvas.drawRect(x(0), y(100), x(100), y(0), framePaint)
        canvas.drawLine(x(0), y(0), x(curve.x1), y(curve.y1), handlePaint)
        canvas.drawLine(x(100), y(100), x(curve.x2), y(curve.y2), handlePaint)
        path.rewind()
        path.moveTo(x(0), y(0))
        path.cubicTo(x(curve.x1), y(curve.y1), x(curve.x2), y(curve.y2), x(100), y(100))
        canvas.drawPath(path, curvePaint)
        canvas.drawCircle(x(curve.x1), y(curve.y1), margin, pointPaint)
        canvas.drawCircle(x(curve.x2), y(curve.y2), margin, pointPaint)
    }

    private fun strokePaint(widthDp: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = widthDp * density
    }

    private companion object {
        const val POINT_RADIUS_DP = 6f
        const val FRAME_ALPHA = 100
    }
}
