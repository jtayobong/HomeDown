package io.github.jtayobong.homedown.compat

import org.junit.Assert.assertEquals
import org.junit.Test

class CompatibilityTest {
    private val homeUp = HomeUpInfo(versionName = "18.0.00.42", versionCode = 1_800_005_042, enabled = true)
    private val supported = DeviceInfo("samsung", OneUiVersion(80_000), homeUp)

    @Test
    fun `accepts the minimum One UI version and newer`() {
        listOf(80_000, 80_500, 90_000).map(::OneUiVersion).forEach {
            assertEquals(
                Compatibility.Compatible(it, homeUp),
                supported.copy(oneUiVersion = it).evaluateCompatibility(),
            )
        }
    }

    @Test
    fun `manufacturer match ignores case`() {
        assertEquals(
            Compatibility.Compatible(OneUiVersion(80_000), homeUp),
            supported.copy(manufacturer = "SAMSUNG").evaluateCompatibility(),
        )
    }

    @Test
    fun `rejects other manufacturers before anything else`() {
        assertEquals(
            Compatibility.NotSamsung,
            DeviceInfo("Google", oneUiVersion = null, homeUp = null).evaluateCompatibility(),
        )
    }

    @Test
    fun `rejects old and unknown One UI versions`() {
        listOf(OneUiVersion(79_999), OneUiVersion(70_000), null).forEach {
            assertEquals(
                Compatibility.UnsupportedOneUi(it),
                supported.copy(oneUiVersion = it).evaluateCompatibility(),
            )
        }
    }

    @Test
    fun `distinguishes missing from disabled Home Up`() {
        assertEquals(
            Compatibility.HomeUpNotInstalled,
            supported.copy(homeUp = null).evaluateCompatibility(),
        )
        assertEquals(
            Compatibility.HomeUpDisabled,
            supported.copy(homeUp = homeUp.copy(enabled = false)).evaluateCompatibility(),
        )
    }
}
