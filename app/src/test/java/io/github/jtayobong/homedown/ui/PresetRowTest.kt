package io.github.jtayobong.homedown.ui

import io.github.jtayobong.homedown.data.BuiltInPreset
import io.github.jtayobong.homedown.data.HomeGestureTuning
import io.github.jtayobong.homedown.data.Preset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetRowTest {
    private val snappy = BuiltInPreset.SNAPPY_HOME_GESTURE
    private fun rows(vararg saved: Preset) = presetRows(saved.toList()) { it.name }

    @Test
    fun `only the stock presets can't be edited`() {
        val locked = rows().filterNot { it.canEdit }.map { it.builtIn }
        assertEquals(listOf(BuiltInPreset.STOCK_HOME_GESTURE, BuiltInPreset.STOCK_APP_OPEN), locked)
        assertTrue(rows().none { it.canDelete || it.canReset || it.saved })
    }

    @Test
    fun `an edited built-in preset takes the original's place until it is reset`() {
        val edit = Preset("My Snappy", HomeGestureTuning.Simple(70), snappy.id)
        val own = Preset("Own", HomeGestureTuning.Simple(10))
        val rows = rows(edit, own)

        assertEquals(BuiltInPreset.entries.size + 1, rows.size)
        val row = rows[snappy.ordinal]
        assertEquals(PresetRow(snappy.id, "My Snappy", edit.tuning, snappy, saved = true), row)
        assertTrue(row.canReset)
        assertFalse(row.canDelete)
        assertEquals(PresetRow(own.id, "Own", own.tuning, builtIn = null, saved = true), rows.last())
        assertTrue(rows.last().canEdit && rows.last().canDelete)
    }

    @Test
    fun `saving a built-in preset unchanged doesn't count as an edit`() {
        assertEquals(rows(), rows(Preset(snappy.name, snappy.tuning, snappy.id)))
    }
}
