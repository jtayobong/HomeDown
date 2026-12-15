package io.github.jtayobong.homedown.automation

import io.github.jtayobong.homedown.compat.Compatibility
import io.github.jtayobong.homedown.compat.HomeUpInfo
import io.github.jtayobong.homedown.compat.OneUiVersion
import io.github.jtayobong.homedown.data.AppOpenCurve
import io.github.jtayobong.homedown.data.AppOpenSlider
import io.github.jtayobong.homedown.data.AppOpenTuning
import io.github.jtayobong.homedown.data.BuiltInPreset
import io.github.jtayobong.homedown.data.CubicBezier
import io.github.jtayobong.homedown.data.HomeGestureSlider
import io.github.jtayobong.homedown.data.HomeGestureTuning
import io.github.jtayobong.homedown.data.HomeMotion
import io.github.jtayobong.homedown.data.Tuning
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class AutomationControllerTest {
    private val compatible: Compatibility = Compatibility.Compatible(OneUiVersion(90_000), HomeUpInfo("18", 18, true))
    private val homeUp = FakeHomeUp()
    private val homeGesture = BuiltInPreset.HOME_GESTURE_STARTING_POINT.tuning as HomeGestureTuning.Advanced
    private val appOpen = BuiltInPreset.APP_OPEN_STARTING_POINT.tuning as AppOpenTuning.Advanced

    // Applying

    @Test
    fun `applies a ready-made style`() = runTest {
        assertEquals(AutomationState.Completed(homeVibrationTurnedOff = true), apply(BuiltInPreset.DYNAMIC.tuning))
        assertTrue(homeUp.homeGesture.on)
        assertEquals(OneUiTargets.id("preset_3_radio_button"), homeUp.homeGesture.mode)
        assertTrue(homeUp.returnedToApp)
    }

    @Test
    fun `applies the simple slider`() = runTest {
        assertCompleted(apply(HomeGestureTuning.Simple(73)))
        assertEquals(OneUiTargets.SIMPLE_MODE, homeUp.homeGesture.mode)
        assertEquals(73, homeUp.homeGesture.valueOf(OneUiTargets.SIMPLE_SLIDER))
    }

    @Test
    fun `saves every app open value exactly`() = runTest {
        assertEquals(AutomationState.Completed(homeVibrationTurnedOff = false), apply(appOpen))
        assertEquals(appOpen, homeUp.savedAppOpen())
        assertTrue("took $currentTime ms", currentTime < AutomationController.FLOW_TIMEOUT_MS)
    }

    @Test
    fun `saves every home gesture value, allowing one step on stiffness`() = runTest {
        assertCompleted(apply(homeGesture))
        val saved = homeUp.savedHomeGesture()
        assertEquals(homeGesture.curves, saved.curves)
        assertEquals(homeGesture.homeMotion, saved.homeMotion)
        homeGesture.sliders.forEach { (slider, wanted) ->
            val allowed = if ("STIFFNESS" in slider.name) 1 else 0
            assertTrue("$slider: ${saved.sliders[slider]}", abs(saved.sliders.getValue(slider) - wanted) <= allowed)
        }
    }

    @Test
    fun `moves curve points off every edge and corner of the pad`() = runTest {
        val edges = listOf(
            CubicBezier(94, 0, 78, 62), CubicBezier(100, 50, 100, 0), CubicBezier(0, 100, 0, 100),
            CubicBezier(0, 0, 100, 100), CubicBezier(100, 0, 100, 0), CubicBezier(50, 0, 0, 50),
        )
        AppOpenCurve.entries.zip(edges).forEach { (curve, value) -> homeUp.appOpen.curves[OneUiTargets.curve(curve)] = value }
        assertCompleted(apply(appOpen.copy(curves = appOpen.curves.mapValues { CubicBezier(31, 72, 64, 88) })))
        assertTrue(homeUp.savedAppOpen().curves.values.all { it == CubicBezier(31, 72, 64, 88) })
    }

    @Test
    fun `switches the home screen to vertical move`() = runTest {
        val tuning = appOpen.copy(homeMotion = HomeMotion.VerticalMove(137))
        assertCompleted(apply(tuning))
        assertEquals(tuning, homeUp.savedAppOpen())
    }

    @Test
    fun `corrects taps that land in the wrong place`() = runTest {
        homeUp.tapOffsetPx = 23f
        assertCompleted(apply(appOpen))
        assertEquals(appOpen, homeUp.savedAppOpen())
    }

    @Test
    fun `scrolls when Home Up ignores the request to show a slider`() = runTest {
        homeUp.ignoresShowOnScreen = true
        assertCompleted(apply(appOpen))
        assertEquals(appOpen, homeUp.savedAppOpen())
        assertTrue(homeUp.scrolls > 0)
    }

    @Test
    fun `touches nothing when everything already matches`() = runTest {
        apply(appOpen)
        homeUp.taps = 0
        homeUp.drags = 0
        assertCompleted(apply(appOpen))
        assertEquals(0, homeUp.taps + homeUp.drags)
    }

    @Test
    fun `reports vibration only when it turned tuning on`() = runTest {
        homeUp.homeGesture.on = true
        assertEquals(AutomationState.Completed(homeVibrationTurnedOff = false), apply(BuiltInPreset.SWEET.tuning))
        assertTrue(homeUp.vibrationOn)
    }

    @Test
    fun `reports progress in order`() = runTest {
        val seen = mutableListOf<AutomationState>()
        val applier = TuningApplier(homeUp) { seen += it }
        applier.apply(HomeGestureTuning.Simple(10))
        assertEquals(
            listOf(
                AutomationState.LaunchingHomeUp,
                AutomationState.NavigatingToGestureSettings,
                AutomationState.SelectingTuningCategory,
                AutomationState.SelectingTuningMode,
                AutomationState.ApplyingParameters(0, 1),
                AutomationState.ApplyingParameters(1, 1),
                AutomationState.ReturningToApp,
            ),
            seen,
        )
    }

    // Failing

    @Test
    fun `fails without touching anything when Home Up never opens`() = runTest {
        homeUp.opens = false
        assertEquals(AutomationState.Failed(FailureReason.HomeUpDidNotOpen, partlyApplied = false), apply(appOpen))
        assertEquals(TuningApplier.LAUNCH_TIMEOUT_MS, currentTime)
    }

    @Test
    fun `explains which switch is off and leaves it alone`() = runTest {
        homeUp.gesturesOn = false
        assertEquals(AutomationState.Failed(FailureReason.GestureSettingsSwitchedOff, false), apply(appOpen))
        assertFalse(homeUp.gesturesOn)
        homeUp.homeUpOn = false
        assertEquals(AutomationState.Failed(FailureReason.HomeUpSwitchedOff, false), apply(appOpen))
        assertFalse(homeUp.homeUpOn)
    }

    @Test
    fun `stops before changing anything if the rows were reordered`() = runTest {
        homeUp.rowsSwapped = true
        assertEquals(
            AutomationState.Failed(FailureReason.StepTimedOut("tuning screen"), partlyApplied = false),
            apply(appOpen),
        )
        assertFalse(homeUp.homeGesture.on || homeUp.appOpen.on)
    }

    @Test
    fun `gives up on a slider that is far off`() = runTest {
        // Every tap lands on the minimum.
        homeUp.tapOffsetPx = -5_000f
        val result = apply(HomeGestureTuning.Simple(80)) as AutomationState.Failed
        assertTrue(result.reason is FailureReason.ValueNotAccepted)
        assertTrue(result.partlyApplied)
        assertTrue(homeUp.returnedToApp)
    }

    @Test
    fun `stops at the flow timeout`() = runTest {
        // Every drag stays within its step's limit, but 18 of them don't fit in the flow's.
        val slow = object : HomeUpDriver by homeUp {
            override suspend fun gesture(path: List<ScreenPoint>, durationMs: Long): Boolean {
                if (path.size > 1) delay(3_300)
                return homeUp.gesture(path, durationMs)
            }
        }
        val controller = controller()
        controller.attach(slow)
        val curve = CubicBezier(50, 50, 70, 70)
        controller.start(appOpen.copy(curves = appOpen.curves.mapValues { curve }))
        advanceUntilIdle()
        assertEquals(AutomationState.Failed(FailureReason.FlowTimedOut, partlyApplied = true), controller.state.value)
        assertEquals(AutomationController.FLOW_TIMEOUT_MS, currentTime)
    }

    // Stopping

    @Test
    fun `repeats gestures that the user's touches cut short`() = runTest {
        homeUp.gesturesToCancel = 3
        assertCompleted(apply(appOpen))
        assertEquals(appOpen, homeUp.savedAppOpen())
    }

    @Test
    fun `gives up when gestures never complete`() = runTest {
        homeUp.gesturesToCancel = Int.MAX_VALUE
        val failed = apply(appOpen) as AutomationState.Failed
        assertTrue(failed.reason is FailureReason.ValueNotAccepted)
        assertTrue(failed.partlyApplied)
        assertTrue(homeUp.returnedToApp)
    }

    @Test
    fun `says so when the user leaves Home Up`() = runTest {
        val controller = controller().apply { attach(homeUp) }
        controller.start(appOpen)
        advanceTimeBy(5_000)
        homeUp.leave()
        advanceUntilIdle()
        assertEquals(AutomationState.Failed(FailureReason.LeftHomeUp, partlyApplied = true), controller.state.value)
    }

    @Test
    fun `stop ends the run at once`() = runTest {
        val controller = controller().apply { attach(homeUp) }
        controller.start(appOpen)
        advanceTimeBy(5_000)
        controller.stop()
        val stoppedAt = currentTime
        advanceUntilIdle()
        assertEquals(stoppedAt, currentTime)
        assertEquals(AutomationState.Failed(FailureReason.Interrupted, partlyApplied = true), controller.state.value)
        assertTrue(homeUp.returnedToApp)

        controller.dismissResult()
        assertEquals(AutomationState.Idle, controller.state.value)
        controller.start(appOpen)
        advanceUntilIdle()
        assertCompleted(controller.state.value)
    }

    @Test
    fun `stopping before the run begins still reports it`() = runTest {
        val controller = controller().apply { attach(homeUp) }
        controller.start(appOpen)
        controller.stop()
        advanceUntilIdle()
        assertEquals(AutomationState.Failed(FailureReason.Interrupted, partlyApplied = false), controller.state.value)
        assertEquals(FakeHomeUp.Screen.CLOSED, homeUp.screen)
    }

    @Test
    fun `losing the service ends the run`() = runTest {
        val controller = controller().apply { attach(homeUp) }
        controller.start(appOpen)
        advanceTimeBy(1_000)
        controller.detach(homeUp)
        advanceUntilIdle()
        assertEquals(FailureReason.ServiceNotRunning, (controller.state.value as AutomationState.Failed).reason)
        assertFalse(controller.connected.value)
    }

    // Starting

    @Test
    fun `refuses to start without the service or on an unsupported phone`() = runTest {
        val noService = controller()
        noService.start(appOpen)
        assertEquals(AutomationState.Failed(FailureReason.ServiceNotRunning, false), noService.state.value)

        val unsupported = AutomationController(this as CoroutineScope) { Compatibility.NotSamsung }.apply { attach(homeUp) }
        unsupported.start(appOpen)
        assertEquals(
            AutomationState.Failed(FailureReason.Incompatible(Compatibility.NotSamsung), false),
            unsupported.state.value,
        )
        assertEquals(FakeHomeUp.Screen.CLOSED, homeUp.screen)
    }

    @Test
    fun `ignores a second start while running`() = runTest {
        val controller = controller().apply { attach(homeUp) }
        controller.start(appOpen)
        advanceTimeBy(1_000)
        controller.start(BuiltInPreset.SWEET.tuning)
        advanceUntilIdle()
        assertCompleted(controller.state.value)
        assertEquals(appOpen, homeUp.savedAppOpen())
        assertFalse(homeUp.homeGesture.on)
    }

    @Test
    fun `every slider and curve has its own target`() {
        val home = HomeGestureSlider.entries.map(OneUiTargets::slider)
        val app = AppOpenSlider.entries.map(OneUiTargets::slider)
        assertEquals(home.size, home.toSet().size)
        assertEquals(app.size, app.toSet().size)
    }

    private fun TestScope.controller(): AutomationController {
        homeUp.clock = { currentTime }
        return AutomationController(this) { compatible }
    }

    private fun TestScope.apply(tuning: Tuning): AutomationState {
        val controller = controller().apply { attach(homeUp) }
        controller.start(tuning)
        advanceUntilIdle()
        return controller.state.value
    }

    private fun assertCompleted(state: AutomationState) =
        assertTrue("was $state", state is AutomationState.Completed)
}
