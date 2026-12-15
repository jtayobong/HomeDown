package io.github.jtayobong.homedown.ui

import androidx.lifecycle.SavedStateHandle
import io.github.jtayobong.homedown.data.BuiltInPreset
import io.github.jtayobong.homedown.data.HomeGestureTuning
import io.github.jtayobong.homedown.data.Preset
import io.github.jtayobong.homedown.data.PresetXml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TransferViewModelTest {
    private val calm = Preset("Calm", HomeGestureTuning.Simple(10))
    private val fast = Preset("Fast", HomeGestureTuning.Simple(90))
    private val stored = MutableStateFlow(listOf(calm, fast))
    private val builtIns = listOf(
        Preset("Snappy", BuiltInPreset.SNAPPY_HOME_GESTURE.tuning, "built-in 1"),
        Preset("Snappy", BuiltInPreset.SNAPPY_APP_OPEN.tuning, "built-in 2"),
    )
    private val savedState = SavedStateHandle()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = TransferViewModel(stored, builtIns, { stored.value += it }, savedState)
    private fun storedNames() = stored.value.map { it.name }

    @Test
    fun `exports everything, or one preset even if the screen was recreated meanwhile`() {
        var file = ""
        val viewModel = viewModel()
        viewModel.prepareExport(null)
        viewModel.export { file = it }
        assertEquals(PresetXml.write(listOf(calm, fast)), file)
        assertEquals(TransferResult.Exported(2), viewModel.result.value)
        viewModel.resultShown()
        assertNull(viewModel.result.value)

        viewModel.prepareExport(fast.id)
        viewModel().export { file = it }
        assertEquals(PresetXml.write(listOf(fast)), file)
    }

    @Test
    fun `importing adds new presets, skips saved ones and never replaces`() {
        val changed = Preset("Fast", HomeGestureTuning.Simple(95))
        val new = Preset("New", HomeGestureTuning.Simple(50))
        val file = PresetXml.write(listOf(calm, changed, new))

        val viewModel = viewModel()
        viewModel.import { file }
        assertEquals(TransferResult.Imported(added = 2, alreadySaved = 1, unreadable = 0), viewModel.result.value)
        assertEquals(listOf("Calm", "Fast", "Fast (2)", "New"), storedNames())

        viewModel.import { file }
        assertEquals(TransferResult.Imported(added = 0, alreadySaved = 3, unreadable = 0), viewModel.result.value)
        assertEquals(4, stored.value.size)
    }

    @Test
    fun `importing compares with built-in presets, and each kind has its own names`() {
        val changed = Preset("Snappy", BuiltInPreset.HYPEROS_APP_OPEN.tuning)
        val sameNameOtherKind = Preset("Calm", BuiltInPreset.HYPEROS_APP_OPEN.tuning)
        val viewModel = viewModel()
        viewModel.import { PresetXml.write(builtIns + changed + sameNameOtherKind) }
        assertEquals(TransferResult.Imported(added = 2, alreadySaved = 2, unreadable = 0), viewModel.result.value)
        assertEquals(listOf("Calm", "Fast", "Snappy (2)", "Calm"), storedNames())
    }

    @Test
    fun `reports what went wrong and changes nothing`() {
        val viewModel = viewModel()
        viewModel.import { "<html/>" }
        assertEquals(TransferResult.NotAPresetFile, viewModel.result.value)
        viewModel.import { "<homedown-presets version=\"9\"/>" }
        assertEquals(TransferResult.NewerVersion, viewModel.result.value)
        viewModel.import { throw IOException() }
        assertEquals(TransferResult.ImportFailed, viewModel.result.value)
        viewModel.export { throw IOException() }
        assertEquals(TransferResult.ExportFailed, viewModel.result.value)
        assertEquals(listOf("Calm", "Fast"), storedNames())
    }
}
