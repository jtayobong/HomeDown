package io.github.jtayobong.homedown.automation

import io.github.jtayobong.homedown.automation.AutomationState.ApplyingParameters
import io.github.jtayobong.homedown.data.AppOpenSlider
import io.github.jtayobong.homedown.data.AppOpenTuning
import io.github.jtayobong.homedown.data.CubicBezier
import io.github.jtayobong.homedown.data.HomeGestureTuning
import io.github.jtayobong.homedown.data.HomeMotion
import io.github.jtayobong.homedown.data.Tuning
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/**
 * Applies one [Tuning] by walking through Home Up's screens. Single use.
 *
 * Every wait is inside a [step], which fails after [STEP_TIMEOUT_MS].
 */
class TuningApplier(
    private val driver: HomeUpDriver,
    private val onState: (AutomationState.Running) -> Unit,
) {
    /** True once anything in Home Up may have been changed. */
    @Volatile
    var changedAnything = false
        private set

    private var homeVibrationTurnedOff = false

    /** @throws AutomationException when it can't continue. */
    suspend fun apply(tuning: Tuning): AutomationState.Completed {
        onState(AutomationState.LaunchingHomeUp)
        openHomeUp()
        onState(AutomationState.NavigatingToGestureSettings)
        openGestureSettings()
        onState(AutomationState.SelectingTuningCategory)
        openTuning(tuning)
        onState(AutomationState.SelectingTuningMode)
        when (tuning) {
            is HomeGestureTuning.Style -> select(OneUiTargets.styleButton(tuning.style))
            is HomeGestureTuning.Simple -> {
                select(OneUiTargets.SIMPLE_MODE)
                applyAll(listOf { setSlider(OneUiTargets.SIMPLE_SLIDER, tuning.speed) })
            }
            is HomeGestureTuning.Advanced -> {
                val screen = OneUiTargets.HOME_GESTURE_ADVANCED_SCREEN
                openAdvanced(screen)
                applyAdvanced(
                    screen = screen,
                    sliders = tuning.sliders.map { (slider, value) -> OneUiTargets.slider(slider) to value },
                    motion = tuning.homeMotion,
                    curves = tuning.curves.map { (curve, value) -> OneUiTargets.curve(curve) to value },
                )
            }
            is AppOpenTuning.Advanced -> {
                val screen = OneUiTargets.APP_OPEN_ADVANCED_SCREEN
                openAdvanced(screen)
                applyAdvanced(
                    screen = screen,
                    sliders = inSafeOrder(tuning.sliders)
                        .map { (slider, value) -> OneUiTargets.slider(slider) to value },
                    motion = tuning.homeMotion,
                    curves = tuning.curves.map { (curve, value) -> OneUiTargets.curve(curve) to value },
                )
            }
        }
        onState(AutomationState.ReturningToApp)
        return AutomationState.Completed(homeVibrationTurnedOff)
    }

    // Navigation

    private suspend fun openHomeUp() {
        if (!driver.launchHomeUp()) throw AutomationException(FailureReason.HomeUpDidNotOpen)
        // Home Up shows a splash screen for about 3 seconds, so this needs longer than other steps.
        step("main screen", FailureReason.HomeUpDidNotOpen, LAUNCH_TIMEOUT_MS) {
            poll { it.findById(OneUiTargets.GESTURE_MENU) }
        }
        delay(SETTLE_MS)
    }

    private suspend fun openGestureSettings() {
        val homeUpOn = step("Home Up switch") { poll { it.switchState(OneUiTargets.SWITCH_BAR) } }
        if (!homeUpOn) throw AutomationException(FailureReason.HomeUpSwitchedOff)
        open("gesture settings", OneUiTargets.GESTURE_LIST) { it.findById(OneUiTargets.GESTURE_MENU) }
        val gesturesOn = step("gesture switch") { poll { it.switchState(OneUiTargets.GESTURE_SWITCH_BAR) } }
        if (!gesturesOn) throw AutomationException(FailureReason.GestureSettingsSwitchedOff)
    }

    private suspend fun openTuning(tuning: Tuning) {
        // Waiting for an id that exists only on the right screen guards against reordered rows.
        val (row, screen) = when (tuning) {
            is HomeGestureTuning -> OneUiTargets.HOME_GESTURE_ROW to OneUiTargets.HOME_GESTURE_SCREEN
            is AppOpenTuning -> OneUiTargets.APP_OPEN_ROW to OneUiTargets.APP_OPEN_SCREEN
        }
        open("tuning screen", screen) { it.findSwitchRow(row) }
        val on = step("tuning switch") { poll { it.switchState(OneUiTargets.SWITCH_BAR) } }
        if (on) return
        changedAnything = true
        homeVibrationTurnedOff = tuning is HomeGestureTuning
        step("turn tuning on") {
            click { it.findById(OneUiTargets.SWITCH_BAR)?.findById(OneUiTargets.SWITCH_BAR_BUTTON) }
            poll { root -> true.takeIf { root.switchState(OneUiTargets.SWITCH_BAR) == true } }
        }
    }

    private suspend fun openAdvanced(screen: String) {
        select(OneUiTargets.ADVANCED_MODE)
        open("advanced tuning", screen) { it.findById(OneUiTargets.OPEN_ADVANCED) }
    }

    private suspend fun select(button: String) {
        step("select $button") {
            val node = poll { root -> root.findById(button)?.takeIf { it.isEnabled } }
            if (!node.isChecked) {
                changedAnything = true
                click { it.findById(button) }
                poll { root -> root.findById(button)?.takeIf { it.isChecked } }
            }
        }
    }

    // Values

    private suspend fun applyAdvanced(
        screen: String,
        sliders: List<Pair<SliderTarget, Int>>,
        motion: HomeMotion,
        curves: List<Pair<CurveTarget, CubicBezier>>,
    ) {
        val actions = buildList<suspend () -> Unit> {
            sliders.forEach { (target, value) -> add { setSlider(target, value) } }
            val motionTarget = OneUiTargets.homeMotion(motion)
            add {
                select(motionTarget.button)
                setSlider(motionTarget.slider, motionTarget.value)
            }
            curves.forEach { (target, value) -> add { setCurve(screen, target, value) } }
        }
        applyAll(actions)
    }

    private suspend fun applyAll(actions: List<suspend () -> Unit>) {
        actions.forEachIndexed { index, action ->
            onState(ApplyingParameters(index, actions.size))
            action()
        }
        onState(ApplyingParameters(actions.size, actions.size))
    }

    /** Home Up may not allow start > end even briefly, so move the end first when start passes it. */
    private suspend fun inSafeOrder(sliders: Map<AppOpenSlider, Int>): List<Pair<AppOpenSlider, Int>> {
        val end = step("read icon alpha") {
            poll { it.findSlider(OneUiTargets.slider(AppOpenSlider.ICON_ALPHA_END))?.slider }
        }
        val endFirst = sliders.getValue(AppOpenSlider.ICON_ALPHA_START) > end.value
        return sliders.toList().sortedBy { (slider, _) ->
            if (slider == AppOpenSlider.ICON_ALPHA_END && endFirst) 0 else 1
        }
    }

    /**
     * Home Up only saves a slider when it is touched, so the value is set directly, then confirmed
     * with a tap at the same place. The tap sets the value again from its position, so it is checked.
     */
    private suspend fun setSlider(target: SliderTarget, wanted: Int) {
        step("set ${target.id}") {
            val node = poll { root -> root.findSlider(target)?.takeIf { it.isEnabled && it.slider != null } }
            val state = checkNotNull(node.slider)
            if (state.value != wanted) {
                if (wanted !in state.min..state.max) throw rejected(target)
                changedAnything = true
                node.setProgress(wanted)
                val bounds = bringOnScreen(target)
                tapUntilSaved(target, wanted, bounds, SliderAim(bounds, state, driver.density))
            }
        }
    }

    private suspend fun tapUntilSaved(target: SliderTarget, wanted: Int, bounds: Bounds, aim: SliderAim) {
        var x = aim.xFor(wanted)
        repeat(MAX_TAPS) { attempt ->
            // The slider already shows the wanted value, so a tap cut short would look like a success.
            if (!gesture(listOf(ScreenPoint(x, bounds.centerY)), TAP_MS)) return@repeat
            val actual = poll { it.findSlider(target)?.slider }.value
            // Try at least twice for an exact hit before accepting a neighbour.
            val allowed = if (attempt == 0) 0 else aim.tolerance
            if (abs(actual - wanted) <= allowed) return
            x = aim.correct(x, wanted, actual)
        }
        throw rejected(target)
    }

    private fun rejected(target: SliderTarget) =
        AutomationException(FailureReason.ValueNotAccepted(target.id))

    /** Returns the slider's bounds once it is visible and has stopped moving. */
    private suspend fun bringOnScreen(target: SliderTarget): Bounds {
        poll { it.findSlider(target) }.showOnScreen()
        var previous: Bounds? = null
        var hiddenReads = 0
        while (true) {
            delay(POLL_MS)
            val root = driver.root() ?: continue
            val node = root.findSlider(target) ?: continue
            if (node.isVisible) {
                val bounds = node.bounds
                if (bounds == previous) return bounds
                previous = bounds
            } else {
                previous = null
                // Fall back to scrolling if Home Up ignored the request.
                if (++hiddenReads % READS_BEFORE_SCROLL == 0) root.find { it.isScrollable }?.scrollForward()
            }
        }
    }

    private suspend fun setCurve(screen: String, target: CurveTarget, wanted: CubicBezier) {
        open("open curve ${target.section}", OneUiTargets.CURVE_PAD) {
            it.findById(target.section)?.findById(target.row)
        }
        var current = step("read curve ${target.section}") { poll(::readCurve) }
        var previous: CubicBezier? = null
        var drags = 0
        var completed = true
        while (true) {
            // After a drag that was cut short, the curve may look right without being saved.
            val path = nextCurveDrag(current, wanted) ?: if (completed) break else confirmingDrag(wanted)
            if (++drags > MAX_DRAGS) throw AutomationException(FailureReason.ValueNotAccepted(target.section))
            if (current == previous || drags == 1) delay(PAGE_REST_MS)
            previous = current
            current = step("drag curve ${target.section}") {
                val pad = poll { it.findById(OneUiTargets.CURVE_PAD) }.bounds
                changedAnything = true
                completed = gesture(path.map { it.on(pad) }, DRAG_MS)
                poll(::readCurve)
            }
        }
        step("leave curve ${target.section}") {
            driver.goBack()
            poll { it.findById(screen) }
        }
        delay(SETTLE_MS)
    }

    private fun readCurve(root: UiNode): CubicBezier? =
        root.findById(OneUiTargets.CURVE_TEXT)?.text?.let(::parseCurve)

    /** Kept a pixel inside the right and bottom edges, where a touch would miss the pad. */
    private fun CurvePoint.on(pad: Bounds) = ScreenPoint(
        (pad.left + pad.width * x / 100f).coerceAtMost(pad.right - 1f),
        (pad.bottom - pad.height * y / 100f).coerceAtMost(pad.bottom - 1f),
    )

    // Building blocks

    /** Clicks [from] and waits for [screenId], which must exist only on the screen being opened. */
    private suspend fun open(name: String, screenId: String, from: (UiNode) -> UiNode?) {
        step(name) {
            click(from)
            poll { it.findById(screenId) }
        }
        // Give the new screen time to finish opening before touching it.
        delay(SETTLE_MS)
    }

    private suspend fun click(target: (UiNode) -> UiNode?) {
        poll { root -> target(root)?.takeIf { it.isEnabled && it.click() } }
    }

    /** False if it was cut short, so it has to be repeated. */
    private suspend fun gesture(path: List<ScreenPoint>, durationMs: Long): Boolean {
        val completed = driver.gesture(path, durationMs)
        delay(AFTER_GESTURE_MS)
        return completed
    }

    /** Re-reads the screen until [read] finds something. Only use inside a [step]. */
    private suspend fun <T : Any> poll(read: (UiNode) -> T?): T {
        while (true) {
            driver.root()?.let(read)?.let { return it }
            delay(POLL_MS)
        }
    }

    private suspend fun <T : Any> step(
        name: String,
        onTimeout: FailureReason = FailureReason.StepTimedOut(name),
        timeoutMs: Long = STEP_TIMEOUT_MS,
        block: suspend () -> T,
    ): T {
        withTimeoutOrNull(timeoutMs) { block() }?.let { return it }
        val left = onTimeout is FailureReason.StepTimedOut && driver.root() == null
        throw AutomationException(if (left) FailureReason.LeftHomeUp else onTimeout)
    }

    companion object {
        const val STEP_TIMEOUT_MS = 4_000L
        const val LAUNCH_TIMEOUT_MS = 8_000L
        private const val POLL_MS = 60L
        private const val SETTLE_MS = 300L

        /** A drag on a page that is still moving scrolls it instead of moving the point. */
        private const val PAGE_REST_MS = 1_000L
        private const val TAP_MS = 60L
        private const val DRAG_MS = 250L
        private const val AFTER_GESTURE_MS = 150L
        private const val MAX_TAPS = 5
        private const val MAX_DRAGS = 8
        private const val READS_BEFORE_SCROLL = 8
    }
}
