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
import io.github.jtayobong.homedown.data.Tuning
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

/** The Home Up feature a tuning belongs to. */
enum class TuningKind { HOME_GESTURE, APP_OPEN }

val Tuning.kind: TuningKind
    get() = when (this) {
        is HomeGestureTuning -> TuningKind.HOME_GESTURE
        is AppOpenTuning -> TuningKind.APP_OPEN
    }

/**
 * A preset being edited. Unlike a [Tuning], it keeps the values of the modes that aren't selected,
 * so switching back and forth loses nothing. Sliders and curves are keyed by enum constant name.
 */
@Serializable
data class EditorState(
    val id: String,
    val name: String,
    val kind: TuningKind,
    /** Home gesture only: use the single speed slider instead of the detailed values. */
    val simple: Boolean,
    val speed: Int,
    val sliders: Map<String, Int>,
    val useScale: Boolean,
    val scale: Int,
    val verticalMove: Int,
    val curves: Map<String, CubicBezier>,
) {
    val canSave: Boolean get() = name.isNotBlank()

    fun withSlider(key: String, value: Int): EditorState {
        val changed = sliders + (key to value)
        // Home Up has one slider with two ends for these, so start can't pass end.
        val start = AppOpenSlider.ICON_ALPHA_START.name
        val end = AppOpenSlider.ICON_ALPHA_END.name
        val fixed = when {
            kind != TuningKind.APP_OPEN || changed.getValue(start) <= changed.getValue(end) -> changed
            key == start -> changed + (end to value)
            else -> changed + (start to value)
        }
        return copy(sliders = fixed)
    }

    fun withCurve(key: String, curve: CubicBezier) = copy(curves = curves + (key to curve))

    fun toPreset() = Preset(name.trim(), toTuning(), id)

    fun toTuning(): Tuning {
        val motion = if (useScale) HomeMotion.Scale(scale) else HomeMotion.VerticalMove(verticalMove)
        return when (kind) {
            TuningKind.HOME_GESTURE ->
                if (simple) {
                    HomeGestureTuning.Simple(speed)
                } else {
                    HomeGestureTuning.Advanced(
                        HomeGestureSlider.entries.associateWith { sliders.getValue(it.name) },
                        motion,
                        HomeGestureCurve.entries.associateWith { curves.getValue(it.name) },
                    )
                }
            TuningKind.APP_OPEN -> AppOpenTuning.Advanced(
                AppOpenSlider.entries.associateWith { sliders.getValue(it.name) },
                motion,
                AppOpenCurve.entries.associateWith { curves.getValue(it.name) },
            )
        }
    }

    fun toJson(): String = Json.encodeToString(serializer(), this)

    companion object {
        private const val DEFAULT_SPEED = 50
        private const val DEFAULT_SCALE = 85
        private const val DEFAULT_VERTICAL_MOVE = 90

        fun fromJson(json: String): EditorState = Json.decodeFromString(serializer(), json)

        fun edit(preset: Preset) = from(preset.tuning, preset.name, preset.id)

        fun new(kind: TuningKind, name: String) = from(startingPoint(kind), name)

        /** Starts a new preset with the values of [tuning]. Values it doesn't have get defaults. */
        fun from(tuning: Tuning, name: String, id: String = UUID.randomUUID().toString()): EditorState {
            val base = EditorState(
                id = id,
                name = name,
                kind = tuning.kind,
                simple = false,
                speed = DEFAULT_SPEED,
                sliders = emptyMap(),
                useScale = true,
                scale = DEFAULT_SCALE,
                verticalMove = DEFAULT_VERTICAL_MOVE,
                curves = emptyMap(),
            ).withDetails(startingPoint(tuning.kind))
            return when (tuning) {
                is HomeGestureTuning.Style -> base
                is HomeGestureTuning.Simple -> base.copy(simple = true, speed = tuning.speed)
                is HomeGestureTuning.Advanced, is AppOpenTuning.Advanced -> base.withDetails(tuning)
            }
        }

        private fun startingPoint(kind: TuningKind) = when (kind) {
            TuningKind.HOME_GESTURE -> BuiltInPreset.HOME_GESTURE_STARTING_POINT
            TuningKind.APP_OPEN -> BuiltInPreset.APP_OPEN_STARTING_POINT
        }.tuning

        private fun EditorState.withDetails(tuning: Tuning): EditorState = when (tuning) {
            is HomeGestureTuning.Advanced -> withDetails(tuning.sliders, tuning.homeMotion, tuning.curves)
            is AppOpenTuning.Advanced -> withDetails(tuning.sliders, tuning.homeMotion, tuning.curves)
            is HomeGestureTuning.Style, is HomeGestureTuning.Simple -> this
        }

        private fun EditorState.withDetails(
            sliders: Map<out Enum<*>, Int>,
            motion: HomeMotion,
            curves: Map<out Enum<*>, CubicBezier>,
        ) = copy(
            sliders = sliders.mapKeys { it.key.name },
            useScale = motion is HomeMotion.Scale,
            scale = (motion as? HomeMotion.Scale)?.value ?: scale,
            verticalMove = (motion as? HomeMotion.VerticalMove)?.value ?: verticalMove,
            curves = curves.mapKeys { it.key.name },
        )
    }
}
