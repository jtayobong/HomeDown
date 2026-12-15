package io.github.jtayobong.homedown.data

import androidx.annotation.StringRes
import io.github.jtayobong.homedown.R

/**
 * Presets that ship with the app. They can't be edited or deleted.
 *
 * Their values are One UI's defaults: what Home Up shows after pressing Reset on its Advanced tuning
 * screens (docs/HOME_UP_MAP.md).
 */
enum class BuiltInPreset(@param:StringRes val nameRes: Int, val tuning: Tuning) {
    DEFAULT_HOME_GESTURE(
        R.string.preset_default_home_gesture,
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
    DEFAULT_APP_OPEN(
        R.string.preset_default_app_open,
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
