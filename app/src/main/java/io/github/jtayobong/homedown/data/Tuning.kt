package io.github.jtayobong.homedown.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// What a preset can set in Home Up. Ranges come from docs/HOME_UP_MAP.md and use the raw slider
// values Home Up reports; most are shown on screen divided by 100.
//
// Class @SerialNames, property names and enum constant names are the saved format: renaming one
// makes existing users' presets unreadable.

@Serializable
sealed interface Tuning

@Serializable
sealed interface HomeGestureTuning : Tuning {
    /** One of Home Up's ready-made styles. */
    @Serializable
    @SerialName("home_gesture_style")
    data class Style(val style: HomeGestureStyle) : HomeGestureTuning

    /** Home Up's single slider, from 0 (Emotionally) to 100 (Fast). */
    @Serializable
    @SerialName("home_gesture_simple")
    data class Simple(val speed: Int) : HomeGestureTuning {
        init {
            requireInRange("speed", speed, SPEED_RANGE)
        }

        companion object {
            val SPEED_RANGE = 0..100
        }
    }

    @Serializable
    @SerialName("home_gesture_advanced")
    data class Advanced(
        val sliders: Map<HomeGestureSlider, Int>,
        val homeMotion: HomeMotion,
        val curves: Map<HomeGestureCurve, CubicBezier>,
    ) : HomeGestureTuning {
        init {
            requireComplete(sliders.keys, HomeGestureSlider.entries)
            requireComplete(curves.keys, HomeGestureCurve.entries)
            sliders.forEach { (slider, value) -> requireInRange(slider.name, value, slider.range) }
        }
    }
}

/** App open's Simple speed dial isn't supported yet (DECISIONS.md D-005). */
@Serializable
sealed interface AppOpenTuning : Tuning {
    @Serializable
    @SerialName("app_open_advanced")
    data class Advanced(
        val sliders: Map<AppOpenSlider, Int>,
        val homeMotion: HomeMotion,
        val curves: Map<AppOpenCurve, CubicBezier>,
    ) : AppOpenTuning {
        init {
            requireComplete(sliders.keys, AppOpenSlider.entries)
            requireComplete(curves.keys, AppOpenCurve.entries)
            sliders.forEach { (slider, value) -> requireInRange(slider.name, value, slider.range) }
        }
    }
}

enum class HomeGestureStyle { CLASSIC, ELEGANCE, DYNAMIC, SWEET }

enum class HomeGestureSlider(val range: IntRange) {
    ICON_MOVE_DAMPING_X(50..100),
    ICON_MOVE_DAMPING_Y(50..100),
    ICON_MOVE_STIFFNESS_X(50..900),
    ICON_MOVE_STIFFNESS_Y(50..900),
    ICON_MOVE_FRICTION(10..100),
    ICON_SCALE_DAMPING(50..100),
    ICON_SCALE_STIFFNESS(50..900),
    ICON_TRACKING_POSITION(0..100),
    WALLPAPER_SCALE(100..200),
    WALLPAPER_DURATION(0..200),
    HOME_DURATION(0..200),
}

enum class AppOpenSlider(val range: IntRange) {
    WINDOW_POSITION_DURATION(0..200),
    WINDOW_ALPHA_DURATION(1..200),
    ICON_ALPHA_START(0..100),
    ICON_ALPHA_END(0..100),
    WALLPAPER_SCALE(100..200),
    WALLPAPER_DURATION(0..200),
    HOME_DURATION(0..200),
}

enum class HomeGestureCurve { ICON_SCALE, WINDOW_ALPHA, WALLPAPER, HOME }

enum class AppOpenCurve { WINDOW_POSITION, WINDOW_ALPHA, ICON_ALPHA, CORNER_RADIUS, WALLPAPER, HOME }

/**
 * How the home screen moves. Home Up disables the Vertical move slider while Scale is selected,
 * so a preset holds only the value of the mode it uses.
 */
@Serializable
sealed interface HomeMotion {
    @Serializable
    @SerialName("scale")
    data class Scale(val value: Int) : HomeMotion {
        init {
            requireInRange("scale", value, RANGE)
        }

        companion object {
            val RANGE = 50..200
        }
    }

    @Serializable
    @SerialName("vertical_move")
    data class VerticalMove(val value: Int) : HomeMotion {
        init {
            requireInRange("vertical move", value, RANGE)
        }

        companion object {
            val RANGE = 0..400
        }
    }
}

/** Curve control points in hundredths, so `20` is 0.20. Home Up works in steps of 0.01. */
@Serializable
data class CubicBezier(val x1: Int, val y1: Int, val x2: Int, val y2: Int) {
    init {
        listOf(x1, y1, x2, y2).forEach { requireInRange("curve point", it, RANGE) }
    }

    companion object {
        val RANGE = 0..100
    }
}

private fun requireInRange(name: String, value: Int, range: IntRange) =
    require(value in range) { "$name must be in $range but was $value" }

private fun <T> requireComplete(keys: Set<T>, expected: List<T>) =
    require(keys.containsAll(expected)) { "missing values for ${expected - keys}" }
