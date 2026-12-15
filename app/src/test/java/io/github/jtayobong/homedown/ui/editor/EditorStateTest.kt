package io.github.jtayobong.homedown.ui.editor

import io.github.jtayobong.homedown.data.AppOpenCurve
import io.github.jtayobong.homedown.data.AppOpenSlider
import io.github.jtayobong.homedown.data.AppOpenTuning
import io.github.jtayobong.homedown.data.BuiltInPreset
import io.github.jtayobong.homedown.data.CubicBezier
import io.github.jtayobong.homedown.data.HomeGestureCurve
import io.github.jtayobong.homedown.data.HomeGestureSlider
import io.github.jtayobong.homedown.data.HomeGestureTuning
import io.github.jtayobong.homedown.data.HomeMotion
import io.github.jtayobong.homedown.data.Preset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorStateTest {
    private val homeGesture = BuiltInPreset.HOME_GESTURE_STARTING_POINT.tuning as HomeGestureTuning.Advanced
    private val appOpen = BuiltInPreset.APP_OPEN_STARTING_POINT.tuning as AppOpenTuning.Advanced

    @Test
    fun `opening and saving a preset unchanged keeps it identical`() {
        listOf(
            HomeGestureTuning.Simple(37),
            homeGesture,
            homeGesture.copy(homeMotion = HomeMotion.VerticalMove(250)),
            appOpen,
            appOpen.copy(homeMotion = HomeMotion.VerticalMove(0)),
        ).forEach {
            val preset = Preset("Mine", it)
            assertEquals(preset, EditorState.edit(preset).toPreset())
        }
    }

    @Test
    fun `survives being written to text`() {
        val state = EditorState.new(TuningKind.APP_OPEN, "Mine").copy(useScale = false, verticalMove = 12)
        assertEquals(state, EditorState.fromJson(state.toJson()))
    }

    @Test
    fun `a copy is a separate preset`() {
        val preset = Preset("Mine", appOpen)
        assertNotEquals(preset.id, EditorState.from(preset.tuning, "Mine copy").id)
    }

    @Test
    fun `switching modes keeps the values of the other mode`() {
        val changed = EditorState.new(TuningKind.HOME_GESTURE, "Mine")
            .withSlider(HomeGestureSlider.ICON_MOVE_FRICTION.name, 77)
            .copy(scale = 120)
        val back = changed.copy(simple = true, useScale = false).copy(simple = false, useScale = true)
        val tuning = back.toTuning() as HomeGestureTuning.Advanced
        assertEquals(77, tuning.sliders[HomeGestureSlider.ICON_MOVE_FRICTION])
        assertEquals(HomeMotion.Scale(120), tuning.homeMotion)
    }

    @Test
    fun `icon alpha start and end can't cross`() {
        val start = AppOpenSlider.ICON_ALPHA_START.name
        val end = AppOpenSlider.ICON_ALPHA_END.name
        val state = EditorState.new(TuningKind.APP_OPEN, "Mine").withSlider(start, 10).withSlider(end, 40)

        val startMoved = state.withSlider(start, 60)
        assertEquals(60 to 60, startMoved.sliders[start] to startMoved.sliders[end])
        val endMoved = state.withSlider(end, 5)
        assertEquals(5 to 5, endMoved.sliders[start] to endMoved.sliders[end])
    }

    @Test
    fun `changes a curve`() {
        val curve = CubicBezier(1, 2, 3, 4)
        val tuning = EditorState.new(TuningKind.APP_OPEN, "Mine").withCurve(AppOpenCurve.HOME.name, curve).toTuning()
        assertEquals(appOpen.curves + (AppOpenCurve.HOME to curve), (tuning as AppOpenTuning.Advanced).curves)
    }

    @Test
    fun `needs a name, and trims it`() {
        val state = EditorState.new(TuningKind.HOME_GESTURE, "  ")
        assertFalse(state.canSave)
        assertTrue(state.copy(name = " Mine ").canSave)
        assertEquals("Mine", state.copy(name = " Mine ").toPreset().name)
    }

    @Test
    fun `the editor shows every slider and curve exactly once, with the right range`() {
        val home = editorSections(TuningKind.HOME_GESTURE)
        val open = editorSections(TuningKind.APP_OPEN)
        fun List<EditorSection>.ranges() = flatMap { it.sliders }.map { it.key to it.range }.sortedBy { it.first }
        fun List<EditorSection>.curves() = mapNotNull { it.curve }.sorted()

        assertEquals(HomeGestureSlider.entries.map { it.name to it.range }.sortedBy { it.first }, home.ranges())
        assertEquals(AppOpenSlider.entries.map { it.name to it.range }.sortedBy { it.first }, open.ranges())
        assertEquals(HomeGestureCurve.entries.map { it.name }.sorted(), home.curves())
        assertEquals(AppOpenCurve.entries.map { it.name }.sorted(), open.curves())
        assertEquals(1, home.count { it.hasMotion })
        assertEquals(1, open.count { it.hasMotion })
    }

    @Test
    fun `only stiffness is shown undivided`() {
        val undivided = TuningKind.entries.flatMap(::editorSections).flatMap { it.sliders }.filterNot { it.hundredths }
        assertEquals(
            HomeGestureSlider.entries.map { it.name }.filter { "STIFFNESS" in it }.toSet(),
            undivided.map { it.key }.toSet(),
        )
    }
}
