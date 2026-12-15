package io.github.jtayobong.homedown.compat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OneUiVersionTest {
    @Test
    fun `parses major and minor versions`() {
        assertEquals("8.0", OneUiVersion.parse("80000").toString())
        assertEquals("8.5", OneUiVersion.parse("80500").toString())
        assertEquals("9.0", OneUiVersion.parse(" 90000\n").toString())
        assertEquals("10.1", OneUiVersion.parse("100100").toString())
    }

    @Test
    fun `returns null for missing or malformed values`() {
        listOf(null, "", "  ", "8.0", "abc", "0", "-80000", "99999999999").forEach {
            assertNull("input: $it", OneUiVersion.parse(it))
        }
    }

    @Test
    fun `orders by version`() {
        assertTrue(OneUiVersion(70_000) < OneUiVersion(80_000))
        assertTrue(OneUiVersion(80_500) < OneUiVersion(90_000))
        assertTrue(OneUiVersion(90_000) < OneUiVersion(100_000))
    }
}
