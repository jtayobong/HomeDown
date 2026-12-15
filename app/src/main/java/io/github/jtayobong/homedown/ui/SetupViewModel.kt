package io.github.jtayobong.homedown.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jtayobong.homedown.HomeDownApp
import io.github.jtayobong.homedown.compat.Compatibility
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Shared by the main and setup screens. */
class SetupViewModel(
    private val checkCompatibility: () -> Compatibility,
    private val isServiceEnabled: () -> Boolean,
    private val serviceConnected: StateFlow<Boolean>,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val _status = MutableStateFlow(readStatus())
    val status: StateFlow<SetupStatus> = _status.asStateFlow()

    /** Whether the user has read what the service does and chosen to continue. */
    val disclosureAccepted: StateFlow<Boolean> = savedState.getStateFlow(KEY_ACCEPTED, false)

    init {
        viewModelScope.launch { serviceConnected.collect { refresh() } }
    }

    /** Call when a screen comes back, because everything except the connection can change unnoticed. */
    fun refresh() {
        _status.value = readStatus()
    }

    fun acceptDisclosure() {
        savedState[KEY_ACCEPTED] = true
    }

    private fun readStatus() =
        setupStatus(checkCompatibility(), isServiceEnabled(), serviceConnected.value)

    companion object {
        private const val KEY_ACCEPTED = "disclosure_accepted"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as HomeDownApp).container
                SetupViewModel(
                    checkCompatibility = container.compatibilityChecker::check,
                    isServiceEnabled = container.serviceSettings::isEnabled,
                    serviceConnected = container.automationController.connected,
                    savedState = createSavedStateHandle(),
                )
            }
        }
    }
}
