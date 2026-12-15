package io.github.jtayobong.homedown.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import io.github.jtayobong.homedown.R
import io.github.jtayobong.homedown.automation.ScreenPoint
import io.github.jtayobong.homedown.databinding.OverlayApplyingBinding
import io.github.jtayobong.homedown.ui.RunMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Covers the screen during a run so that stray touches can't reach Home Up, and shows the progress
 * and a Cancel button. Use from the main thread.
 *
 * Our own gestures would be blocked too, so they have to go through [letThrough]. The card with the
 * button is a window of its own, which keeps Cancel working while the rest lets a gesture through.
 *
 * Something has to stay on screen for the whole run anyway: without it, Samsung freezes the app.
 */
class ApplyOverlay(private val service: AccessibilityService, private val onCancel: () -> Unit) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private var blocker: Layer? = null
    private var card: Layer? = null
    private var cardContent: OverlayApplyingBinding? = null
    private var gestureInFlight = false
    private var blockedGesture = false

    fun show() {
        if (blocker != null) return
        val context = ContextThemeWrapper(service, R.style.Theme_HomeDown)
        val scrim = View(context).apply {
            setBackgroundColor(service.getColor(R.color.overlay_scrim))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val content = OverlayApplyingBinding.inflate(LayoutInflater.from(context))
        content.cancel.setOnClickListener { onCancel() }
        try {
            blocker = Layer(scrim, WindowManager.LayoutParams.MATCH_PARENT).apply {
                params.fitInsetsTypes = 0
                params.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                add()
            }
            // At the top, where it rarely covers anything that has to be touched.
            card = Layer(content.root, WindowManager.LayoutParams.WRAP_CONTENT).apply {
                params.gravity = Gravity.TOP
                add()
            }
            cardContent = content
        } catch (_: WindowManager.BadTokenException) {
            // The service is shutting down, which stops the run anyway.
        }
    }

    fun update(message: RunMessage) {
        cardContent?.title?.text = message.title
        cardContent?.message?.text = message.message
    }

    fun hide() {
        blocker?.remove()
        card?.remove()
        blocker = null
        card = null
        cardContent = null
    }

    /**
     * Runs [gesture] while touches pass through to Home Up. The system applies that change a moment
     * later, so a gesture that was blocked after all is repeated: Home Up never saw it.
     */
    suspend fun letThrough(path: List<ScreenPoint>, gesture: suspend () -> Boolean): Boolean =
        withContext(Dispatchers.Main.immediate) {
            val layers = listOfNotNull(blocker, card?.takeIf { it.isCrossedBy(path) })
            layers.forEach { it.setTouchable(false) }
            try {
                repeat(MAX_ATTEMPTS) {
                    delay(PASS_THROUGH_DELAY_MS)
                    blockedGesture = false
                    gestureInFlight = true
                    val completed = try {
                        gesture()
                    } finally {
                        gestureInFlight = false
                    }
                    if (!blockedGesture) return@withContext completed
                }
                false
            } finally {
                layers.forEach { it.setTouchable(true) }
            }
        }

    /** One window. Touches it gets are dropped, apart from those on buttons inside [view]. */
    private inner class Layer(private val view: View, height: Int) {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        )
        private var isAdded = false

        @SuppressLint("ClickableViewAccessibility") // There is nothing to click here.
        fun add() {
            view.setOnTouchListener { _, event ->
                if (gestureInFlight && event.actionMasked == MotionEvent.ACTION_DOWN) blockedGesture = true
                true
            }
            windowManager.addView(view, params)
            isAdded = true
        }

        fun remove() {
            if (isAdded) windowManager.removeViewImmediate(view)
            isAdded = false
        }

        fun setTouchable(touchable: Boolean) {
            val flag = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            params.flags = if (touchable) params.flags and flag.inv() else params.flags or flag
            if (isAdded) windowManager.updateViewLayout(view, params)
        }

        fun isCrossedBy(path: List<ScreenPoint>): Boolean {
            val origin = IntArray(2).also(view::getLocationOnScreen)
            val area = Rect(origin[0], origin[1], origin[0] + view.width, origin[1] + view.height)
            val reach = RectF(
                path.minOf { it.x } - 1,
                path.minOf { it.y } - 1,
                path.maxOf { it.x } + 1,
                path.maxOf { it.y } + 1,
            )
            return RectF.intersects(reach, RectF(area))
        }
    }

    private companion object {
        const val PASS_THROUGH_DELAY_MS = 60L
        const val MAX_ATTEMPTS = 4
    }
}
