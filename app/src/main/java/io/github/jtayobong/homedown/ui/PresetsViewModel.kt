package io.github.jtayobong.homedown.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jtayobong.homedown.HomeDownApp
import io.github.jtayobong.homedown.automation.AutomationController
import io.github.jtayobong.homedown.automation.AutomationState
import io.github.jtayobong.homedown.data.Preset
import io.github.jtayobong.homedown.data.Tuning
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

/** The user's saved presets, and the run that applies one. */
class PresetsViewModel(
    presets: Flow<List<Preset>>,
    private val deletePreset: suspend (String) -> Unit,
    private val controller: AutomationController,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val _storageFailed = MutableStateFlow(false)

    /** Whether saved presets couldn't be read or changed. */
    val storageFailed: StateFlow<Boolean> = _storageFailed.asStateFlow()

    val presets: StateFlow<List<Preset>> = presets
        .catch { if (it is IOException) _storageFailed.value = true else throw it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val run: StateFlow<AutomationState> = controller.state

    /** Name of the preset the current or last run is about. */
    val runName: String get() = savedState[KEY_RUN_NAME] ?: ""

    fun apply(name: String, tuning: Tuning) {
        if (run.value is AutomationState.Running) return
        savedState[KEY_RUN_NAME] = name
        controller.start(tuning)
    }

    fun stopRun() = controller.stop()

    fun dismissResult() = controller.dismissResult()

    fun delete(id: String) {
        viewModelScope.launch {
            try {
                deletePreset(id)
            } catch (_: IOException) {
                _storageFailed.value = true
            }
        }
    }

    /** Call once the failure has been shown, so that it isn't shown again. */
    fun storageFailureShown() {
        _storageFailed.value = false
    }

    companion object {
        private const val KEY_RUN_NAME = "run_name"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as HomeDownApp).container
                PresetsViewModel(
                    presets = container.presetRepository.presets,
                    deletePreset = container.presetRepository::delete,
                    controller = container.automationController,
                    savedState = createSavedStateHandle(),
                )
            }
        }
    }
}
