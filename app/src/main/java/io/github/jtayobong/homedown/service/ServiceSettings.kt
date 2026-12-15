package io.github.jtayobong.homedown.service

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.view.accessibility.AccessibilityManager

/** Reads whether HomeDown's service is turned on in the phone's Accessibility settings. */
class ServiceSettings(context: Context) {
    private val manager = context.getSystemService(AccessibilityManager::class.java)
    private val component = ComponentName(context, HomeDownAccessibilityService::class.java)

    fun isEnabled(): Boolean =
        manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { ComponentName.unflattenFromString(it.id) == component }
}
