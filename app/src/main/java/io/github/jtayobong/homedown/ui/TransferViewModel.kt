package io.github.jtayobong.homedown.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jtayobong.homedown.HomeDownApp
import io.github.jtayobong.homedown.data.BuiltInPreset
import io.github.jtayobong.homedown.data.Preset
import io.github.jtayobong.homedown.data.PresetXml
import io.github.jtayobong.homedown.ui.editor.kind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

sealed interface TransferResult {
    data class Exported(val count: Int) : TransferResult
    data object ExportFailed : TransferResult

    /**
     * @property alreadySaved Skipped, because they were imported before or are copies of saved presets.
     * @property unreadable Skipped, because the file holds something that isn't a valid preset.
     */
    data class Imported(val added: Int, val alreadySaved: Int, val unreadable: Int) : TransferResult
    data object ImportFailed : TransferResult
    data object NotAPresetFile : TransferResult
    data object NewerVersion : TransferResult
}

/** Exports saved presets to a file, and imports them from one. */
class TransferViewModel(
    private val presets: Flow<List<Preset>>,
    /** Built-in presets as they ship, under their shown names. */
    private val builtIns: List<Preset>,
    private val savePresets: suspend (List<Preset>) -> Unit,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val _result = MutableStateFlow<TransferResult?>(null)

    /** What to tell the user, until [resultShown]. */
    val result: StateFlow<TransferResult?> = _result.asStateFlow()

    /** Remembers what to export while the user picks a file. Null means every saved preset. */
    fun prepareExport(id: String?) {
        savedState[KEY_EXPORT_ID] = id
    }

    fun export(write: suspend (String) -> Unit) {
        val id = savedState.get<String>(KEY_EXPORT_ID)
        viewModelScope.launch {
            _result.value = try {
                val chosen = presets.first().filter { id == null || it.id == id }
                write(PresetXml.write(chosen))
                TransferResult.Exported(chosen.size)
            } catch (_: IOException) {
                TransferResult.ExportFailed
            }
        }
    }

    fun import(read: suspend () -> String) {
        viewModelScope.launch {
            _result.value = try {
                when (val file = PresetXml.read(read())) {
                    PresetXml.Result.NotAPresetFile -> TransferResult.NotAPresetFile
                    PresetXml.Result.NewerVersion -> TransferResult.NewerVersion
                    is PresetXml.Result.Presets -> {
                        val saved = presets.first()
                        val savedIds = saved.map { it.id }.toSet()
                        val new = newPresets(file.presets, builtIns.filterNot { it.id in savedIds } + saved)
                        savePresets(new)
                        TransferResult.Imported(new.size, file.presets.size - new.size, file.unreadable)
                    }
                }
            } catch (_: IOException) {
                TransferResult.ImportFailed
            }
        }
    }

    fun resultShown() {
        _result.value = null
    }

    companion object {
        private const val KEY_EXPORT_ID = "export_id"

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as HomeDownApp
                val repository = app.container.presetRepository
                val builtIns = BuiltInPreset.entries.map { Preset(app.getString(it.nameRes), it.tuning, it.id) }
                TransferViewModel(repository.presets, builtIns, repository::saveAll, createSavedStateHandle())
            }
        }
    }
}

/**
 * Leaves out presets the user already has, and numbers names that are taken: "Snappy" becomes
 * "Snappy (2)". Home gesture and App open presets can share a name. A preset saved under such a number
 * counts as already saved too, so importing a file twice adds nothing the second time.
 */
internal fun newPresets(imported: List<Preset>, saved: List<Preset>): List<Preset> {
    val result = saved.toMutableList()
    imported.forEach { preset ->
        val names = generateSequence(1) { it + 1 }.map { if (it == 1) preset.name else "${preset.name} ($it)" }
        for (name in names) {
            val existing = result.filter { it.name == name && it.tuning.kind == preset.tuning.kind }
            if (existing.any { it.tuning == preset.tuning }) break
            if (existing.isEmpty()) {
                result += preset.copy(name = name)
                break
            }
        }
    }
    return result.drop(saved.size)
}
