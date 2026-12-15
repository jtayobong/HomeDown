package io.github.jtayobong.homedown.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.core.net.toUri
import io.github.jtayobong.homedown.R
import io.github.jtayobong.homedown.automation.OneUiTargets

// Screens outside HomeDown that the user is sent to.

fun Activity.openAccessibilitySettings() = open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

fun Activity.openAppInfo(packageName: String) =
    open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))

fun Activity.openHomeUpInStore() = open(Intent(Intent.ACTION_VIEW, OneUiTargets.HOME_UP_STORE_URI.toUri()))

private fun Activity.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.error_screen_not_found, Toast.LENGTH_LONG).show()
    }
}
