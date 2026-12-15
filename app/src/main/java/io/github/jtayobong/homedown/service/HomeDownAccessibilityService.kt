package io.github.jtayobong.homedown.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import io.github.jtayobong.homedown.HomeDownApp
import io.github.jtayobong.homedown.automation.AutomationController
import io.github.jtayobong.homedown.automation.AutomationState
import io.github.jtayobong.homedown.ui.toMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Lets [AutomationController] operate Home Up. It does nothing unless the user has started a run,
 * and the system limits it to Home Up (see accessibility_service_config.xml).
 */
class HomeDownAccessibilityService : AccessibilityService() {
    private val controller: AutomationController
        get() = (application as HomeDownApp).container.automationController

    private var driver: AccessibilityHomeUpDriver? = null
    private var scope: CoroutineScope? = null

    override fun onServiceConnected() {
        disconnect()
        // Only the user's taps reach this; our own gestures are let through.
        val overlay = ApplyOverlay(this) { controller.stop() }
        val driver = AccessibilityHomeUpDriver(this, overlay).also { this.driver = it }
        val touchWatcher = TouchWatcher(this) {
            if (!driver.isTouching) controller.stop()
        }
        controller.attach(driver)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main).also { scope ->
            scope.launch {
                try {
                    controller.state
                        .map { it is AutomationState.Running }
                        .distinctUntilChanged()
                        .collect { running ->
                            if (running) {
                                // The watcher only hears about touches on windows below it, so it goes last.
                                overlay.show()
                                touchWatcher.start()
                            } else {
                                touchWatcher.stop()
                                overlay.hide()
                            }
                        }
                } finally {
                    touchWatcher.stop()
                    overlay.hide()
                }
            }
            scope.launch {
                controller.state.filterIsInstance<AutomationState.Running>().collect { state ->
                    state.toMessage(this@HomeDownAccessibilityService, controller.presetName)?.let(overlay::update)
                }
            }
        }
    }

    /** Unused: the engine reads the screen itself while a run is active, so idle events cost nothing. */
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = controller.stop()

    override fun onUnbind(intent: Intent?): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        disconnect()
        super.onDestroy()
    }

    private fun disconnect() {
        driver?.let(controller::detach)
        driver = null
        scope?.cancel()
        scope = null
    }
}
