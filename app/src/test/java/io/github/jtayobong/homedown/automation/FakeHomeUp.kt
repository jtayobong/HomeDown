package io.github.jtayobong.homedown.automation

import io.github.jtayobong.homedown.data.AppOpenCurve
import io.github.jtayobong.homedown.data.AppOpenSlider
import io.github.jtayobong.homedown.data.AppOpenTuning
import io.github.jtayobong.homedown.data.CubicBezier
import io.github.jtayobong.homedown.data.HomeGestureCurve
import io.github.jtayobong.homedown.data.HomeGestureSlider
import io.github.jtayobong.homedown.data.HomeGestureTuning
import io.github.jtayobong.homedown.data.HomeMotion
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.roundToInt

class FakeNode(
    id: String? = null,
    override val viewId: String? = id?.let { if (':' in it) it else OneUiTargets.id(it) },
    override val text: String? = null,
    override val isChecked: Boolean = false,
    override val isEnabled: Boolean = true,
    override val isVisible: Boolean = true,
    override val isScrollable: Boolean = false,
    override val bounds: Bounds = Bounds(0, 0, 0, 0),
    override val slider: SliderState? = null,
    private val children: List<UiNode> = emptyList(),
    private val onClick: (() -> Unit)? = null,
    private val onSet: (Int) -> Unit = {},
    private val onShow: () -> Unit = {},
    private val onScroll: () -> Unit = {},
) : UiNode {
    override val isClickable get() = onClick != null
    override val childCount get() = children.size
    override fun child(index: Int) = children.getOrNull(index)
    override fun click(): Boolean = (onClick != null).also { onClick?.invoke() }
    override fun setProgress(value: Int) = true.also { onSet(value) }
    override fun showOnScreen() = true.also { onShow() }
    override fun scrollForward() = true.also { onScroll() }
}

/**
 * Behaves like the Home Up described in docs/HOME_UP_MAP.md, including its quirks: a slider set
 * directly is lost unless it is then touched, a touch sets the slider from its position, only
 * one slider is on screen at a time, and touching overlapping curve points picks up the first.
 * Touches on a pad's right or bottom edge miss. A drag that starts while
 * a screen is still sliding in scrolls the page, and so does any drag before that has settled.
 */
class FakeHomeUp : HomeUpDriver {
    enum class Screen { CLOSED, MAIN, GESTURES, HOME_GESTURE, APP_OPEN, HOME_GESTURE_ADVANCED, APP_OPEN_ADVANCED, CURVE }

    class Feature(val sliders: MutableMap<SliderTarget, SliderState>, val curves: MutableMap<CurveTarget, CubicBezier>) {
        var on = false
        var mode = ""
        var motionButton = OneUiTargets.homeMotion(HomeMotion.Scale(85)).button
    }

    override val density = 2.8125f
    var clock: () -> Long = { 0 }
    private var pageSettledAt = 0L

    var homeUpOn = true
    var gesturesOn = true
    var vibrationOn = true
    val homeGesture = Feature(
        (HomeGestureSlider.entries.associate { OneUiTargets.slider(it) to middle(it.range) } + motionSliders() +
            (OneUiTargets.SIMPLE_SLIDER to SliderState(0, 100, 50))).toMutableMap(),
        HomeGestureCurve.entries.associate { OneUiTargets.curve(it) to CubicBezier(0, 100, 0, 100) }.toMutableMap(),
    ).apply { mode = OneUiTargets.HOME_GESTURE_SCREEN }
    val appOpen = Feature(
        (AppOpenSlider.entries.associate { OneUiTargets.slider(it) to middle(it.range) } + motionSliders()).toMutableMap(),
        AppOpenCurve.entries.associate { OneUiTargets.curve(it) to CubicBezier(0, 100, 0, 100) }.toMutableMap(),
    ).apply { mode = OneUiTargets.SIMPLE_MODE }

    // Ways to misbehave.
    var opens = true
    var ignoresTaps = false
    var ignoresShowOnScreen = false
    var rowsSwapped = false
    /** How many of the next gestures the user's touches cut short. */
    var gesturesToCancel = 0
    var tapOffsetPx = 0f
    var onGesture: () -> Unit = {}

    // What happened.
    var returnedToApp = false
    var taps = 0
    var drags = 0
    var scrolls = 0

    var screen = Screen.CLOSED
        private set
    private val shown = mutableMapOf<SliderTarget, Int>()
    private var onScreen: SliderTarget? = null
    private var curve: CurveTarget? = null
    private var curveParent = Screen.APP_OPEN_ADVANCED
    private var readsUntilReady = 0

    private val feature get() = when (screen) {
        Screen.HOME_GESTURE, Screen.HOME_GESTURE_ADVANCED -> homeGesture
        Screen.APP_OPEN, Screen.APP_OPEN_ADVANCED -> appOpen
        Screen.CURVE -> if (curveParent == Screen.HOME_GESTURE_ADVANCED) homeGesture else appOpen
        else -> error("no feature on $screen")
    }

    override fun launchHomeUp(): Boolean {
        if (opens) go(Screen.MAIN)
        return true
    }

    /** The user goes to the home screen. */
    fun leave() {
        screen = Screen.CLOSED
        onScreen = null
        curve = null
    }

    override fun goBack(): Boolean {
        if (screen == Screen.CLOSED) return true
        go(
            when (screen) {
                Screen.CURVE -> curveParent
                Screen.HOME_GESTURE_ADVANCED -> Screen.HOME_GESTURE
                Screen.APP_OPEN_ADVANCED -> Screen.APP_OPEN
                Screen.HOME_GESTURE, Screen.APP_OPEN -> Screen.GESTURES
                else -> Screen.MAIN
            },
        )
        return true
    }

    override fun returnToApp() {
        returnedToApp = true
    }

    override fun root(): UiNode? {
        if (screen == Screen.CLOSED) return null
        if (readsUntilReady > 0) {
            readsUntilReady--
            return FakeNode("loading")
        }
        return FakeNode(children = when (screen) {
            Screen.CLOSED -> emptyList()
            Screen.MAIN -> listOf(
                switchBar("switch_bar", homeUpOn) { homeUpOn = !homeUpOn },
                FakeNode("gesture_menu", onClick = { go(Screen.GESTURES) }),
            )
            Screen.GESTURES -> listOf(
                switchBar("main_switch", gesturesOn) { gesturesOn = !gesturesOn },
                FakeNode("recycler_view", children = listOf(FakeNode(text = "tip"), FakeNode(text = "header")) +
                    listOf(row(Screen.HOME_GESTURE), row(Screen.APP_OPEN)).let { if (rowsSwapped) it.reversed() else it }),
            )
            Screen.HOME_GESTURE -> tuningScreen(
                listOf("preset_1_radio_button", "preset_2_radio_button", "preset_3_radio_button",
                    "preset_4_radio_button", "simple_radio_button", "advanced_radio_button"),
                Screen.HOME_GESTURE_ADVANCED,
            ) + sliderNode(OneUiTargets.SIMPLE_SLIDER, homeGesture.on && homeGesture.mode == OneUiTargets.SIMPLE_MODE)
            Screen.APP_OPEN -> tuningScreen(
                listOf("simple_radio_button", "advanced_radio_button"), Screen.APP_OPEN_ADVANCED,
            ) + FakeNode("speedometerView")
            Screen.HOME_GESTURE_ADVANCED, Screen.APP_OPEN_ADVANCED -> advancedScreen()
            Screen.CURVE -> listOf(
                FakeNode("cubic_bezier_text", text = feature.curves.getValue(curve!!).run {
                    "cubic-bezier(${x1 / 100f}, ${y1 / 100f}, ${x2 / 100f}, ${y2 / 100f})"
                }),
                FakeNode("cubic_bezier_control_view", bounds = PAD),
            )
        })
    }

    override suspend fun gesture(path: List<ScreenPoint>, durationMs: Long): Boolean {
        delay(durationMs)
        onGesture()
        if (gesturesToCancel > 0) {
            gesturesToCancel--
            return false
        }
        if (path.size == 1) tap(path.single()) else drag(path.first(), path.last())
        return true
    }

    private fun tap(point: ScreenPoint) {
        taps++
        val target = onScreen ?: return
        if (ignoresTaps || point.y !in TRACK.top.toFloat()..TRACK.bottom.toFloat()) return
        val slider = feature.sliders.getValue(target)
        // Like SeekBar: whole pixels, then the nearest step.
        val start = TRACK.left + 28
        val fraction = ((point.x + tapOffsetPx).roundToInt() - start) / (TRACK.width - 70f)
        val value = (slider.min + fraction * (slider.max - slider.min)).roundToInt().coerceIn(slider.min, slider.max)
        feature.sliders[target] = slider.copy(value = value)
        shown.remove(target)
    }

    private fun drag(from: ScreenPoint, to: ScreenPoint) {
        drags++
        val target = curve ?: return
        if (clock() < pageSettledAt) {
            pageSettledAt = clock() + 800
            return
        }
        if (from.x >= PAD.right || from.y >= PAD.bottom) return
        val now = feature.curves.getValue(target)
        fun at(p: ScreenPoint) = CurvePoint(
            ((p.x - PAD.left) * 100 / PAD.width).roundToInt().coerceIn(0, 100),
            ((PAD.bottom - p.y) * 100 / PAD.height).roundToInt().coerceIn(0, 100),
        )
        val touched = at(from)
        val end = at(to)
        fun near(p: CurvePoint) = hypot((p.x - touched.x).toFloat(), (p.y - touched.y).toFloat()) < 8
        feature.curves[target] = when {
            near(now.first) -> now.copy(x1 = end.x, y1 = end.y)
            near(now.second) -> now.copy(x2 = end.x, y2 = end.y)
            else -> now
        }
    }

    private fun go(to: Screen) {
        screen = to
        readsUntilReady = 3
        pageSettledAt = clock() + 900
        // Anything that was set but not touched is lost.
        shown.clear()
        onScreen = null
    }

    private fun row(to: Screen) =
        FakeNode(children = listOf(FakeNode("android:id/switch_widget", onClick = { error("must not toggle") })), onClick = { go(to) })

    private fun switchBar(id: String, on: Boolean, toggle: () -> Unit) = FakeNode(id, children = listOf(
        FakeNode("sesl_switchbar_container", onClick = toggle, children = listOf(FakeNode("sesl_switchbar_switch", isChecked = on))),
    ))

    private fun tuningScreen(buttons: List<String>, advanced: Screen): List<UiNode> {
        val feature = feature
        return listOf(switchBar("switch_bar", feature.on) {
            feature.on = !feature.on
            if (feature === homeGesture && feature.on) vibrationOn = false
        }) + buttons.map { radio(it, feature.on, feature.mode) { id -> feature.mode = id } } +
            FakeNode("advanced_tuning_button", isEnabled = feature.on && feature.mode == OneUiTargets.ADVANCED_MODE, onClick = { go(advanced) })
    }

    private fun radio(id: String, enabled: Boolean, selected: String, onSelect: (String) -> Unit) =
        OneUiTargets.id(id).let { FakeNode(it, isEnabled = enabled, isChecked = it == selected, onClick = { onSelect(it) }) }

    private fun advancedScreen(): List<UiNode> {
        val parent = screen
        val feature = feature
        val sections = (feature.sliders.keys.mapNotNull { it.section } + feature.curves.keys.map { it.section }).distinct()
        return listOf(FakeNode(isScrollable = true, onScroll = ::scroll, children = sections.map { section ->
            FakeNode(section, children = feature.sliders.keys.filter { it.section == section }.map { target ->
                sliderNode(target, enabled = target.id !in MOTION_SLIDERS || MOTION_SLIDERS[target.id] == feature.motionButton)
            } + feature.curves.keys.filter { it.section == section }.map { target ->
                FakeNode(target.row, onClick = { curveParent = parent; go(Screen.CURVE); curve = target })
            } + if (section == OneUiTargets.id("home")) {
                listOf("scale_radio_button", "translation_radio_button")
                    .map { radio(it, true, feature.motionButton) { id -> feature.motionButton = id } }
            } else {
                emptyList()
            })
        } + FakeNode("reset_button", onClick = { error("must never reset") })))
    }

    private fun sliderNode(target: SliderTarget, enabled: Boolean): UiNode {
        val saved = feature.sliders.getValue(target)
        val visible = onScreen == target
        return FakeNode(
            target.id,
            isEnabled = enabled,
            isVisible = visible,
            bounds = if (visible) TRACK else Bounds(147, 5000, 1015, 2301),
            slider = saved.copy(value = shown[target] ?: saved.value),
            onSet = { shown[target] = it },
            onShow = { if (!ignoresShowOnScreen) onScreen = target },
        )
    }

    /** Brings the next slider on screen. */
    private fun scroll() {
        scrolls++
        val all = feature.sliders.keys.toList()
        onScreen = all[(all.indexOf(onScreen) + 1) % all.size]
    }

    companion object {
        val TRACK = Bounds(147, 1593, 1015, 1677)
        val PAD = Bounds(120, 1267, 960, 2107)
        private val SCALE = OneUiTargets.homeMotion(HomeMotion.Scale(85))
        private val MOVE = OneUiTargets.homeMotion(HomeMotion.VerticalMove(90))
        private val MOTION_SLIDERS = mapOf(SCALE.slider.id to SCALE.button, MOVE.slider.id to MOVE.button)

        private fun middle(range: IntRange) = SliderState(range.first, range.last, (range.first + range.last) / 2)
        private fun motionSliders() = mapOf(
            SCALE.slider to SliderState(50, 200, 100),
            MOVE.slider to SliderState(0, 400, 200),
        )
    }
}

fun FakeHomeUp.Feature.valueOf(target: SliderTarget) = sliders.getValue(target).value

fun FakeHomeUp.savedHomeGesture() = HomeGestureTuning.Advanced(
    sliders = HomeGestureSlider.entries.associateWith { homeGesture.valueOf(OneUiTargets.slider(it)) },
    homeMotion = homeGesture.savedMotion(),
    curves = HomeGestureCurve.entries.associateWith { homeGesture.curves.getValue(OneUiTargets.curve(it)) },
)

fun FakeHomeUp.savedAppOpen() = AppOpenTuning.Advanced(
    sliders = AppOpenSlider.entries.associateWith { appOpen.valueOf(OneUiTargets.slider(it)) },
    homeMotion = appOpen.savedMotion(),
    curves = AppOpenCurve.entries.associateWith { appOpen.curves.getValue(OneUiTargets.curve(it)) },
)

private fun FakeHomeUp.Feature.savedMotion(): HomeMotion {
    val scale = OneUiTargets.homeMotion(HomeMotion.Scale(85))
    val move = OneUiTargets.homeMotion(HomeMotion.VerticalMove(90))
    return if (motionButton == scale.button) HomeMotion.Scale(valueOf(scale.slider)) else HomeMotion.VerticalMove(valueOf(move.slider))
}
