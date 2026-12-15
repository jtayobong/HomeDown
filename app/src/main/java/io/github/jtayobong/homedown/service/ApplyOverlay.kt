package io.github.jtayobong.homedown.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.WindowManager
import io.github.jtayobong.homedown.R
import io.github.jtayobong.homedown.databinding.OverlayApplyingBinding
import io.github.jtayobong.homedown.ui.RunMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Covers the screen during a run, says what is happening and reports taps. It catches them, so that
 * a tap meant to stop the run can't also press something in Home Up. Our own gestures would be
 * caught too, so they have to go through [letThrough]. Use from the main thread.
 */
class ApplyOverlay(private val service: AccessibilityService, private val onTap: () -> Unit) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private var binding: OverlayApplyingBinding? = null
    private var gestureInFlight = false
    private var caughtGesture = false

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        fitInsetsTypes = 0
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }

    @SuppressLint("ClickableViewAccessibility") // Accessibility services use the click listener.
    fun show() {
        if (binding != null) return
        val inflater = LayoutInflater.from(ContextThemeWrapper(service, R.style.Theme_HomeDown))
        val added = OverlayApplyingBinding.inflate(inflater)
        added.root.setOnClickListener { onTap() }
        added.root.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                if (gestureInFlight) caughtGesture = true else onTap()
            }
            true
        }
        setTouchable(true)
        try {
            windowManager.addView(added.root, params)
            binding = added
        } catch (_: WindowManager.BadTokenException) {
            // The service is shutting down, which stops the run anyway.
        }
    }

    fun update(message: RunMessage) {
        binding?.title?.text = message.title
        binding?.message?.text = message.message
    }

    fun hide() {
        binding?.root?.let(windowManager::removeViewImmediate)
        binding = null
    }

    /**
     * Runs [gesture] while touches pass through to Home Up. The system applies that change a moment
     * later, so a gesture that was caught after all is repeated: Home Up never saw it.
     */
    suspend fun letThrough(gesture: suspend () -> Boolean): Boolean = withContext(Dispatchers.Main.immediate) {
        setTouchable(false)
        try {
            repeat(MAX_ATTEMPTS) {
                delay(PASS_THROUGH_DELAY_MS)
                caughtGesture = false
                gestureInFlight = true
                val completed = try {
                    gesture()
                } finally {
                    gestureInFlight = false
                }
                if (!caughtGesture) return@withContext completed
            }
            false
        } finally {
            setTouchable(true)
        }
    }

    private fun setTouchable(touchable: Boolean) {
        val flag = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        params.flags = if (touchable) params.flags and flag.inv() else params.flags or flag
        binding?.root?.let { windowManager.updateViewLayout(it, params) }
    }

    private companion object {
        const val PASS_THROUGH_DELAY_MS = 60L
        const val MAX_ATTEMPTS = 4
    }
}
