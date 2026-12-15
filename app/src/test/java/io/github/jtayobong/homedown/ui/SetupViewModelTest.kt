package io.github.jtayobong.homedown.ui

import androidx.lifecycle.SavedStateHandle
import io.github.jtayobong.homedown.compat.Compatibility
import io.github.jtayobong.homedown.compat.HomeUpInfo
import io.github.jtayobong.homedown.compat.OneUiVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SetupViewModelTest {
    private var compatibility: Compatibility =
        Compatibility.Compatible(OneUiVersion(90_000), HomeUpInfo("18", 18, true))
    private var enabled = false
    private val connected = MutableStateFlow(false)
    private val savedState = SavedStateHandle()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = SetupViewModel({ compatibility }, { enabled }, connected, savedState)

    @Test
    fun `follows the service from off to ready and back`() {
        val viewModel = viewModel()
        assertEquals(SetupStatus.ServiceOff, viewModel.status.value)

        enabled = true
        viewModel.refresh()
        assertEquals(SetupStatus.ServiceStarting, viewModel.status.value)

        connected.value = true
        assertEquals(SetupStatus.Ready, viewModel.status.value)

        enabled = false
        connected.value = false
        assertEquals(SetupStatus.ServiceOff, viewModel.status.value)
    }

    @Test
    fun `an unsupported phone is reported even when the service runs`() {
        connected.value = true
        compatibility = Compatibility.HomeUpNotInstalled
        assertEquals(SetupStatus.Unsupported(Compatibility.HomeUpNotInstalled), viewModel().status.value)
    }

    @Test
    fun `notices Home Up being installed when the screen comes back`() {
        val installed = compatibility
        compatibility = Compatibility.HomeUpNotInstalled
        val viewModel = viewModel()
        compatibility = installed
        viewModel.refresh()
        assertEquals(SetupStatus.ServiceOff, viewModel.status.value)
    }

    @Test
    fun `accepting the disclosure survives recreation`() {
        val viewModel = viewModel()
        assertFalse(viewModel.disclosureAccepted.value)
        viewModel.acceptDisclosure()
        assertTrue(viewModel.disclosureAccepted.value)
        assertTrue(viewModel().disclosureAccepted.value)
    }
}
