package io.github.jtayobong.homedown.ui

import androidx.lifecycle.SavedStateHandle
import io.github.jtayobong.homedown.automation.AutomationController
import io.github.jtayobong.homedown.automation.AutomationState
import io.github.jtayobong.homedown.automation.FailureReason
import io.github.jtayobong.homedown.compat.Compatibility
import io.github.jtayobong.homedown.data.HomeGestureTuning
import io.github.jtayobong.homedown.data.Preset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class PresetsViewModelTest {
    private val preset = Preset("Mine", HomeGestureTuning.Simple(50))
    private val stored = MutableStateFlow(listOf(preset))
    private val savedState = SavedStateHandle()
    private val controller =
        AutomationController(CoroutineScope(UnconfinedTestDispatcher())) { Compatibility.NotSamsung }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        presets: Flow<List<Preset>> = stored,
        delete: suspend (String) -> Unit = { id -> stored.value = stored.value.filterNot { it.id == id } },
    ) = PresetsViewModel(presets, delete, controller, savedState)

    @Test
    fun `deleting removes the preset from the list`() {
        val viewModel = viewModel()
        assertEquals(listOf(preset), viewModel.presets.value)
        viewModel.delete(preset.id)
        assertTrue(viewModel.presets.value.isEmpty())
        assertFalse(viewModel.storageFailed.value)
    }

    @Test
    fun `reports storage that can't be read or changed`() {
        assertTrue(viewModel(presets = flow { throw IOException() }).storageFailed.value)

        val viewModel = viewModel(delete = { throw IOException() })
        viewModel.delete(preset.id)
        assertTrue(viewModel.storageFailed.value)
        viewModel.storageFailureShown()
        assertFalse(viewModel.storageFailed.value)
    }

    @Test
    fun `a result keeps its preset's name after recreation, until dismissed`() {
        viewModel().apply(preset.name, preset.tuning)

        val recreated = viewModel()
        assertEquals("Mine", recreated.runName)
        assertEquals(
            AutomationState.Failed(FailureReason.Incompatible(Compatibility.NotSamsung), partlyApplied = false),
            recreated.run.value,
        )
        recreated.dismissResult()
        assertEquals(AutomationState.Idle, recreated.run.value)
    }
}
