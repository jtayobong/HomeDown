package io.github.jtayobong.homedown.ui

import io.github.jtayobong.homedown.data.BuiltInPreset
import io.github.jtayobong.homedown.data.Preset
import io.github.jtayobong.homedown.data.Tuning

/**
 * A preset in the list.
 *
 * @property builtIn The built-in preset this is, or is an edit of.
 * @property saved Whether it is in the user's storage: their own preset, or an edited built-in one.
 */
data class PresetRow(
    val id: String,
    val name: String,
    val tuning: Tuning,
    val builtIn: BuiltInPreset?,
    val saved: Boolean,
) {
    val canEdit: Boolean get() = builtIn == null || builtIn.editable
    val canReset: Boolean get() = builtIn != null && saved
    val canDelete: Boolean get() = builtIn == null
}

/** Built-in presets first, with the user's edits in place of the originals, then the user's own. */
fun presetRows(saved: List<Preset>, nameOf: (BuiltInPreset) -> String): List<PresetRow> {
    val savedById = saved.associateBy { it.id }
    val builtIn = BuiltInPreset.entries.map { original ->
        val name = nameOf(original)
        // Saving without changing anything isn't an edit.
        val edit = savedById[original.id]?.takeIf { it.name != name || it.tuning != original.tuning }
        PresetRow(original.id, edit?.name ?: name, edit?.tuning ?: original.tuning, original, saved = edit != null)
    }
    val builtInIds = BuiltInPreset.entries.map { it.id }.toSet()
    val own = saved.filterNot { it.id in builtInIds }
        .map { PresetRow(it.id, it.name, it.tuning, builtIn = null, saved = true) }
    return builtIn + own
}
