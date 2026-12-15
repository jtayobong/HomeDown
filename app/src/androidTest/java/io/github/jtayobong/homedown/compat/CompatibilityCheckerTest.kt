package io.github.jtayobong.homedown.compat

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Needs a supported Samsung device with Home Up installed and enabled. */
@RunWith(AndroidJUnit4::class)
class CompatibilityCheckerTest {
    @Test
    fun supportedDeviceIsCompatible() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val result = CompatibilityChecker(context).check()
        assertTrue("was $result", result is Compatibility.Compatible)
    }
}
