package io.github.jtayobong.homedown.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jtayobong.homedown.HomeDownApp
import io.github.jtayobong.homedown.data.Preset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

/** Edits the draft passed as [EXTRA_DRAFT]. Nothing is stored until [save]. */
class EditorViewModel(
    private val savePreset: suspend (Preset) -> Unit,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    enum class SaveStatus { EDITING, SAVING, SAVED, FAILED }

    private val original = EditorState.fromJson(checkNotNull(savedState[EXTRA_DRAFT]))
    private val _state =
        MutableStateFlow(savedState.get<String>(KEY_STATE)?.let(EditorState::fromJson) ?: original)
    val state: StateFlow<EditorState> = _state.asStateFlow()

    private val _saveStatus = MutableStateFlow(SaveStatus.EDITING)
    val saveStatus: StateFlow<SaveStatus> = _saveStatus.asStateFlow()

    val hasChanges: Boolean get() = _state.value != original

    fun update(change: (EditorState) -> EditorState) {
        val changed = change(_state.value)
        _state.value = changed
        savedState[KEY_STATE] = changed.toJson()
    }

    fun save() {
        val status = _saveStatus.value
        if (!_state.value.canSave || status == SaveStatus.SAVING || status == SaveStatus.SAVED) return
        _saveStatus.value = SaveStatus.SAVING
        viewModelScope.launch {
            _saveStatus.value = try {
                savePreset(_state.value.toPreset())
                SaveStatus.SAVED
            } catch (_: IOException) {
                SaveStatus.FAILED
            }
        }
    }

    /** Call once the failure has been shown, so that it isn't shown again. */
    fun failureShown() {
        if (_saveStatus.value == SaveStatus.FAILED) _saveStatus.value = SaveStatus.EDITING
    }

    companion object {
        /** An [EditorState] as JSON. */
        const val EXTRA_DRAFT = "draft"
        private const val KEY_STATE = "state"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as HomeDownApp).container
                EditorViewModel(container.presetRepository::save, createSavedStateHandle())
            }
        }
    }
}
