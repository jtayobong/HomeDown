package io.github.jtayobong.homedown.ui

import io.github.jtayobong.homedown.compat.Compatibility

/** What stands between the user and applying a preset. */
sealed interface SetupStatus {
    data class Unsupported(val reason: Compatibility.Incompatible) : SetupStatus
    data object ServiceOff : SetupStatus

    /**
     * Turned on in Settings, but Android hasn't started it. Normally this lasts a moment, but an app
     * update can leave it stuck.
     */
    data object ServiceStarting : SetupStatus
    data object Ready : SetupStatus
}

fun setupStatus(
    compatibility: Compatibility,
    serviceEnabled: Boolean,
    serviceConnected: Boolean,
): SetupStatus = when {
    compatibility is Compatibility.Incompatible -> SetupStatus.Unsupported(compatibility)
    serviceConnected -> SetupStatus.Ready
    serviceEnabled -> SetupStatus.ServiceStarting
    else -> SetupStatus.ServiceOff
}
