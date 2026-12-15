package io.github.jtayobong.homedown.compat

/** Facts about the device that decide whether automation can run. */
data class DeviceInfo(
    val manufacturer: String,
    /** Null when the One UI version can't be read. */
    val oneUiVersion: OneUiVersion?,
    /** Null when Home Up isn't installed for the current user. */
    val homeUp: HomeUpInfo?,
)

data class HomeUpInfo(
    val versionName: String?,
    val versionCode: Long,
    val enabled: Boolean,
)

sealed interface Compatibility {
    data class Compatible(
        val oneUiVersion: OneUiVersion,
        val homeUp: HomeUpInfo,
    ) : Compatibility

    sealed interface Incompatible : Compatibility
    data object NotSamsung : Incompatible

    /** [version] is null when the One UI version can't be read. */
    data class UnsupportedOneUi(val version: OneUiVersion?) : Incompatible
    data object HomeUpNotInstalled : Incompatible
    data object HomeUpDisabled : Incompatible
}

/** Reports the first blocker, ordered from what the user can't change to what they can. */
fun DeviceInfo.evaluateCompatibility(): Compatibility = when {
    !manufacturer.equals("samsung", ignoreCase = true) -> Compatibility.NotSamsung
    oneUiVersion == null || oneUiVersion < OneUiVersion.MIN_SUPPORTED ->
        Compatibility.UnsupportedOneUi(oneUiVersion)
    homeUp == null -> Compatibility.HomeUpNotInstalled
    !homeUp.enabled -> Compatibility.HomeUpDisabled
    else -> Compatibility.Compatible(oneUiVersion, homeUp)
}
