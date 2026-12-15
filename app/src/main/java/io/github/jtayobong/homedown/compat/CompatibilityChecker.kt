package io.github.jtayobong.homedown.compat

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import io.github.jtayobong.homedown.automation.OneUiTargets

/**
 * Gate for every automation entry point. Call [check] each time rather than caching the result:
 * Home Up can be installed, disabled or removed while the app is open.
 */
class CompatibilityChecker(context: Context) {
    private val packageManager = context.applicationContext.packageManager

    fun check(): Compatibility = DeviceInfo(
        manufacturer = Build.MANUFACTURER,
        oneUiVersion = OneUiVersion.parse(readSystemProperty(ONE_UI_VERSION_PROPERTY)),
        homeUp = readHomeUpInfo(),
    ).evaluateCompatibility()

    private fun readHomeUpInfo(): HomeUpInfo? = try {
        val info = packageManager.getPackageInfo(
            OneUiTargets.HOME_UP_PACKAGE,
            PackageManager.PackageInfoFlags.of(0),
        )
        HomeUpInfo(
            versionName = info.versionName,
            versionCode = info.longVersionCode,
            enabled = info.applicationInfo?.enabled == true,
        )
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    /** There is no public API for the One UI version, so a failed lookup is treated as unknown. */
    @SuppressLint("PrivateApi")
    private fun readSystemProperty(name: String): String? = try {
        Class.forName("android.os.SystemProperties")
            .getMethod("get", String::class.java)
            .invoke(null, name) as? String
    } catch (_: ReflectiveOperationException) {
        null
    }

    private companion object {
        const val ONE_UI_VERSION_PROPERTY = "ro.build.version.oneui"
    }
}
