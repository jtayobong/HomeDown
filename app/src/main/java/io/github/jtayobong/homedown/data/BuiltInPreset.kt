package io.github.jtayobong.homedown.data

import androidx.annotation.StringRes
import io.github.jtayobong.homedown.R

/**
 * Presets that ship with the app. They can't be edited or deleted.
 *
 * The curves in the two starting points are the One UI defaults that Home Up states itself. Their
 * slider values were read from one phone (docs/HOME_UP_MAP.md) and are not confirmed defaults.
 */
enum class BuiltInPreset(@param:StringRes val nameRes: Int, val tuning: Tuning) {
    CLASSIC(R.string.preset_classic, HomeGestureTuning.Style(HomeGestureStyle.CLASSIC)),
    ELEGANCE(R.string.preset_elegance, HomeGestureTuning.Style(HomeGestureStyle.ELEGANCE)),
    DYNAMIC(R.string.preset_dynamic, HomeGestureTuning.Style(HomeGestureStyle.DYNAMIC)),
    SWEET(R.string.preset_sweet, HomeGestureTuning.Style(HomeGestureStyle.SWEET)),
    HOME_GESTURE_STARTING_POINT(
        R.string.preset_home_gesture_starting_point,
        HomeGestureTuning.Advanced(
            sliders = mapOf(
                HomeGestureSlider.ICON_MOVE_DAMPING_X to 82,
                HomeGestureSlider.ICON_MOVE_DAMPING_Y to 82,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_X to 140,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_Y to 140,
                HomeGestureSlider.ICON_MOVE_FRICTION to 50,
                HomeGestureSlider.ICON_SCALE_DAMPING to 96,
                HomeGestureSlider.ICON_SCALE_STIFFNESS to 260,
                HomeGestureSlider.ICON_TRACKING_POSITION to 50,
                HomeGestureSlider.WALLPAPER_SCALE to 130,
                HomeGestureSlider.WALLPAPER_DURATION to 120,
                HomeGestureSlider.HOME_DURATION to 70,
            ),
            homeMotion = HomeMotion.Scale(85),
            curves = mapOf(
                HomeGestureCurve.ICON_SCALE to CubicBezier(0, 0, 90, 100),
                HomeGestureCurve.WINDOW_ALPHA to CubicBezier(100, 0, 82, 100),
                HomeGestureCurve.WALLPAPER to CubicBezier(5, 30, 0, 99),
                HomeGestureCurve.HOME to CubicBezier(30, 90, 50, 100),
            ),
        ),
    ),
    APP_OPEN_STARTING_POINT(
        R.string.preset_app_open_starting_point,
        AppOpenTuning.Advanced(
            sliders = mapOf(
                AppOpenSlider.WINDOW_POSITION_DURATION to 65,
                AppOpenSlider.WINDOW_ALPHA_DURATION to 25,
                AppOpenSlider.ICON_ALPHA_START to 2,
                AppOpenSlider.ICON_ALPHA_END to 15,
                AppOpenSlider.WALLPAPER_SCALE to 130,
                AppOpenSlider.WALLPAPER_DURATION to 80,
                AppOpenSlider.HOME_DURATION to 80,
            ),
            homeMotion = HomeMotion.Scale(85),
            curves = mapOf(
                AppOpenCurve.WINDOW_POSITION to CubicBezier(20, 94, 5, 100),
                AppOpenCurve.WINDOW_ALPHA to CubicBezier(0, 100, 0, 100),
                AppOpenCurve.ICON_ALPHA to CubicBezier(0, 80, 0, 100),
                AppOpenCurve.CORNER_RADIUS to CubicBezier(94, 0, 78, 62),
                AppOpenCurve.WALLPAPER to CubicBezier(5, 30, 0, 100),
                AppOpenCurve.HOME to CubicBezier(40, 0, 0, 100),
            ),
        ),
    ),
}
