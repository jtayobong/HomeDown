package io.github.jtayobong.homedown.service

import android.content.ComponentName
import android.content.Context
import android.provider.Settings

/**
 * Reads whether HomeDown's service is turned on in the phone's Accessibility settings.
 *
 * AccessibilityManager can't tell: it only lists services that are running. After an app update Android
 * can leave a service turned on but not running, until the user turns it off and on again.
 */
class ServiceSettings(private val context: Context) {
    private val component = ComponentName(context, HomeDownAccessibilityService::class.java)

    fun isEnabled(): Boolean = isListed(
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
        component.flattenToString(),
        component.flattenToShortString(),
    )
}

/** Whether a colon-separated [services] list has a component, by either of the names Android accepts. */
internal fun isListed(services: String?, name: String, shortName: String): Boolean =
    services.orEmpty().split(':').any { it == name || it == shortName }
