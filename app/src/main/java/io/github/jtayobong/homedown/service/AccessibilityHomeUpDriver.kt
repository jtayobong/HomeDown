package io.github.jtayobong.homedown.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import io.github.jtayobong.homedown.automation.Bounds
import io.github.jtayobong.homedown.automation.HomeUpDriver
import io.github.jtayobong.homedown.automation.OneUiTargets
import io.github.jtayobong.homedown.automation.ScreenPoint
import io.github.jtayobong.homedown.automation.SliderState
import io.github.jtayobong.homedown.automation.UiNode
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.roundToInt

class AccessibilityHomeUpDriver(
    private val service: AccessibilityService,
    private val overlay: ApplyOverlay,
) : HomeUpDriver {
    override val density: Float get() = service.resources.displayMetrics.density

    @Volatile
    private var ownTouchUntil = 0L

    /** Whether a touch seen now may be one of our own gestures. */
    val isTouching: Boolean get() = SystemClock.elapsedRealtime() < ownTouchUntil

    override fun root(): UiNode? {
        // Without this, values can still read as they were before a change.
        service.clearCache()
        return service.rootInActiveWindow
            ?.takeIf { it.packageName == OneUiTargets.HOME_UP_PACKAGE }
            ?.let(::AccessibilityUiNode)
    }

    override fun launchHomeUp(): Boolean = try {
        service.startActivity(
            Intent(OneUiTargets.ACTION_OPEN_HOME_UP)
                .setPackage(OneUiTargets.HOME_UP_PACKAGE)
                // Start from the main screen, wherever Home Up was left.
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    override fun goBack(): Boolean = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)

    override fun returnToApp() {
        val intent = service.packageManager.getLaunchIntentForPackage(service.packageName) ?: return
        service.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override suspend fun gesture(path: List<ScreenPoint>, durationMs: Long): Boolean {
        val line = Path().apply {
            moveTo(path.first().x, path.first().y)
            path.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(line, 0, durationMs))
            .build()
        return overlay.letThrough { dispatch(gesture) }
    }

    private suspend fun dispatch(gesture: GestureDescription): Boolean {
        ownTouchUntil = Long.MAX_VALUE
        try {
            return suspendCancellableCoroutine { continuation ->
                val callback = object : AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(description: GestureDescription?) = finish(true)
                    override fun onCancelled(description: GestureDescription?) = finish(false)
                    private fun finish(completed: Boolean) {
                        if (continuation.isActive) continuation.resume(completed)
                    }
                }
                if (!service.dispatchGesture(gesture, callback, null)) continuation.resume(false)
            }
        } finally {
            ownTouchUntil = SystemClock.elapsedRealtime() + TOUCH_GRACE_MS
        }
    }

    private companion object {
        /** Our own touches can be reported slightly after the gesture has ended. */
        const val TOUCH_GRACE_MS = 150L
    }
}

private class AccessibilityUiNode(private val node: AccessibilityNodeInfo) : UiNode {
    override val viewId: String? get() = node.viewIdResourceName
    override val text: String? get() = node.text?.toString()
    override val isChecked get() = node.checked == AccessibilityNodeInfo.CHECKED_STATE_TRUE
    override val isEnabled get() = node.isEnabled
    override val isVisible get() = node.isVisibleToUser
    override val isClickable get() = node.isClickable
    override val isScrollable get() = node.isScrollable
    override val bounds: Bounds
        get() = Rect().also(node::getBoundsInScreen).run { Bounds(left, top, right, bottom) }
    override val slider: SliderState?
        get() = node.rangeInfo?.run { SliderState(min.roundToInt(), max.roundToInt(), current.roundToInt()) }
    override val childCount get() = node.childCount

    override fun child(index: Int): UiNode? = node.getChild(index)?.let(::AccessibilityUiNode)

    override fun click() = node.performAction(AccessibilityNodeInfo.ACTION_CLICK)

    override fun setProgress(value: Int): Boolean {
        val arguments = Bundle().apply {
            putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, value.toFloat())
        }
        return node.performAction(AccessibilityAction.ACTION_SET_PROGRESS.id, arguments)
    }

    override fun showOnScreen() = node.performAction(AccessibilityAction.ACTION_SHOW_ON_SCREEN.id)

    override fun scrollForward() = node.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
}
