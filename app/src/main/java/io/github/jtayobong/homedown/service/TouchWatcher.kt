package io.github.jtayobong.homedown.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

/**
 * Reports when the screen is touched during a run, so the user can always take over, even in the
 * moments when [ApplyOverlay] lets touches through. It adds an
 * invisible 1 px window that the system tells about touches elsewhere, without their position and
 * without blocking them. Use from the main thread.
 */
class TouchWatcher(private val service: AccessibilityService, private val onTouch: () -> Unit) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private var view: View? = null

    @SuppressLint("ClickableViewAccessibility") // Never clicked; it only hears about outside touches.
    fun start() {
        if (view != null) return
        val params = WindowManager.LayoutParams(
            1,
            1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START }
        val watcher = View(service).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) onTouch()
                false
            }
        }
        try {
            windowManager.addView(watcher, params)
            view = watcher
        } catch (_: WindowManager.BadTokenException) {
            // The service is shutting down, which stops the run anyway.
        }
    }

    fun stop() {
        view?.let(windowManager::removeViewImmediate)
        view = null
    }
}
