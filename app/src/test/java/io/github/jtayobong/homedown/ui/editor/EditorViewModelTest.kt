package io.github.jtayobong.homedown.ui.editor

import androidx.lifecycle.SavedStateHandle
import io.github.jtayobong.homedown.data.Preset
import io.github.jtayobong.homedown.ui.editor.EditorViewModel.SaveStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class EditorViewModelTest {
    private val draft = EditorState.new(TuningKind.HOME_GESTURE, "Mine")
    private val savedState = SavedStateHandle(mapOf(EditorViewModel.EXTRA_DRAFT to draft.toJson()))
    private val saved = mutableListOf<Preset>()
    private var storageWorks = true

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() =
        EditorViewModel({ if (storageWorks) saved += it else throw IOException() }, savedState)

    @Test
    fun `edits survive recreation and still count as changes`() {
        viewModel().update { it.copy(speed = 80) }
        val recreated = viewModel()
        assertEquals(80, recreated.state.value.speed)
        assertTrue(recreated.hasChanges)
    }

    @Test
    fun `undoing an edit by hand leaves nothing to discard`() {
        val viewModel = viewModel()
        assertFalse(viewModel.hasChanges)
        viewModel.update { it.copy(name = "Other") }
        viewModel.update { it.copy(name = "Mine") }
        assertFalse(viewModel.hasChanges)
    }

    @Test
    fun `saves once`() {
        val viewModel = viewModel()
        viewModel.save()
        viewModel.save()
        assertEquals(SaveStatus.SAVED, viewModel.saveStatus.value)
        assertEquals(listOf(draft.toPreset()), saved)
    }

    @Test
    fun `doesn't save without a name`() {
        val viewModel = viewModel()
        viewModel.update { it.copy(name = " ") }
        viewModel.save()
        assertEquals(SaveStatus.EDITING, viewModel.saveStatus.value)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `can try again after saving fails`() {
        val viewModel = viewModel()
        storageWorks = false
        viewModel.save()
        assertEquals(SaveStatus.FAILED, viewModel.saveStatus.value)
        viewModel.failureShown()
        storageWorks = true
        viewModel.save()
        assertEquals(SaveStatus.SAVED, viewModel.saveStatus.value)
        assertEquals(1, saved.size)
    }
}
