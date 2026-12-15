package io.github.jtayobong.homedown.data

import androidx.annotation.StringRes
import io.github.jtayobong.homedown.R

/**
 * Presets that ship with the app. They can't be deleted.
 *
 * The stock ones are One UI's defaults: what Home Up shows after pressing Reset on its Advanced tuning
 * screens (docs/HOME_UP_MAP.md). They can't be edited, so there is always a way back. Editing any other
 * one saves a [Preset] with its [id], which is shown in its place (D-014).
 */
enum class BuiltInPreset(@param:StringRes val nameRes: Int, val tuning: Tuning) {
    STOCK_HOME_GESTURE(
        R.string.preset_stock,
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
    STOCK_APP_OPEN(
        R.string.preset_stock,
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
    PIXEL_HOME_GESTURE(
        R.string.preset_pixel,
        HomeGestureTuning.Advanced(
            sliders = mapOf(
                HomeGestureSlider.ICON_MOVE_DAMPING_X to 97,
                HomeGestureSlider.ICON_MOVE_DAMPING_Y to 95,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_X to 450,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_Y to 400,
                HomeGestureSlider.ICON_MOVE_FRICTION to 50,
                HomeGestureSlider.ICON_SCALE_DAMPING to 99,
                HomeGestureSlider.ICON_SCALE_STIFFNESS to 500,
                HomeGestureSlider.ICON_TRACKING_POSITION to 50,
                HomeGestureSlider.WALLPAPER_SCALE to 110,
                HomeGestureSlider.WALLPAPER_DURATION to 100,
                HomeGestureSlider.HOME_DURATION to 100,
            ),
            homeMotion = HomeMotion.Scale(85),
            curves = mapOf(
                HomeGestureCurve.ICON_SCALE to CubicBezier(0, 0, 100, 100),
                HomeGestureCurve.WINDOW_ALPHA to CubicBezier(90, 15, 60, 100),
                HomeGestureCurve.WALLPAPER to CubicBezier(30, 50, 0, 100),
                HomeGestureCurve.HOME to CubicBezier(30, 50, 0, 100),
            ),
        ),
    ),
    PIXEL_APP_OPEN(
        R.string.preset_pixel,
        AppOpenTuning.Advanced(
            sliders = mapOf(
                AppOpenSlider.WINDOW_POSITION_DURATION to 50,
                AppOpenSlider.WINDOW_ALPHA_DURATION to 5,
                AppOpenSlider.ICON_ALPHA_START to 5,
                AppOpenSlider.ICON_ALPHA_END to 15,
                AppOpenSlider.WALLPAPER_SCALE to 110,
                AppOpenSlider.WALLPAPER_DURATION to 50,
                AppOpenSlider.HOME_DURATION to 35,
            ),
            homeMotion = HomeMotion.Scale(97),
            curves = mapOf(
                AppOpenCurve.WINDOW_POSITION to CubicBezier(30, 40, 0, 100),
                AppOpenCurve.WINDOW_ALPHA to CubicBezier(0, 0, 100, 100),
                AppOpenCurve.ICON_ALPHA to CubicBezier(0, 0, 100, 100),
                AppOpenCurve.CORNER_RADIUS to CubicBezier(30, 40, 0, 100),
                AppOpenCurve.WALLPAPER to CubicBezier(35, 0, 65, 100),
                AppOpenCurve.HOME to CubicBezier(30, 90, 60, 100),
            ),
        ),
    ),
    COLOROS_HOME_GESTURE(
        R.string.preset_coloros,
        HomeGestureTuning.Advanced(
            sliders = mapOf(
                HomeGestureSlider.ICON_MOVE_DAMPING_X to 85,
                HomeGestureSlider.ICON_MOVE_DAMPING_Y to 85,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_X to 220,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_Y to 220,
                HomeGestureSlider.ICON_MOVE_FRICTION to 50,
                HomeGestureSlider.ICON_SCALE_DAMPING to 85,
                HomeGestureSlider.ICON_SCALE_STIFFNESS to 220,
                HomeGestureSlider.ICON_TRACKING_POSITION to 0,
                HomeGestureSlider.WALLPAPER_SCALE to 110,
                HomeGestureSlider.WALLPAPER_DURATION to 100,
                HomeGestureSlider.HOME_DURATION to 100,
            ),
            homeMotion = HomeMotion.Scale(85),
            curves = mapOf(
                HomeGestureCurve.ICON_SCALE to CubicBezier(0, 0, 100, 100),
                HomeGestureCurve.WINDOW_ALPHA to CubicBezier(90, 15, 60, 100),
                HomeGestureCurve.WALLPAPER to CubicBezier(30, 50, 0, 100),
                HomeGestureCurve.HOME to CubicBezier(30, 50, 0, 100),
            ),
        ),
    ),
    COLOROS_APP_OPEN(
        R.string.preset_coloros,
        AppOpenTuning.Advanced(
            sliders = mapOf(
                AppOpenSlider.WINDOW_POSITION_DURATION to 40,
                AppOpenSlider.WINDOW_ALPHA_DURATION to 5,
                AppOpenSlider.ICON_ALPHA_START to 5,
                AppOpenSlider.ICON_ALPHA_END to 15,
                AppOpenSlider.WALLPAPER_SCALE to 110,
                AppOpenSlider.WALLPAPER_DURATION to 40,
                AppOpenSlider.HOME_DURATION to 35,
            ),
            homeMotion = HomeMotion.Scale(97),
            curves = mapOf(
                AppOpenCurve.WINDOW_POSITION to CubicBezier(25, 30, 10, 100),
                AppOpenCurve.WINDOW_ALPHA to CubicBezier(0, 0, 100, 100),
                AppOpenCurve.ICON_ALPHA to CubicBezier(0, 0, 100, 100),
                AppOpenCurve.CORNER_RADIUS to CubicBezier(25, 30, 15, 100),
                AppOpenCurve.WALLPAPER to CubicBezier(35, 0, 65, 100),
                AppOpenCurve.HOME to CubicBezier(30, 90, 60, 100),
            ),
        ),
    ),
    HYPEROS_HOME_GESTURE(
        R.string.preset_hyperos,
        HomeGestureTuning.Advanced(
            sliders = mapOf(
                HomeGestureSlider.ICON_MOVE_DAMPING_X to 89,
                HomeGestureSlider.ICON_MOVE_DAMPING_Y to 89,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_X to 175,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_Y to 175,
                HomeGestureSlider.ICON_MOVE_FRICTION to 50,
                HomeGestureSlider.ICON_SCALE_DAMPING to 90,
                HomeGestureSlider.ICON_SCALE_STIFFNESS to 175,
                HomeGestureSlider.ICON_TRACKING_POSITION to 50,
                HomeGestureSlider.WALLPAPER_SCALE to 114,
                HomeGestureSlider.WALLPAPER_DURATION to 93,
                HomeGestureSlider.HOME_DURATION to 59,
            ),
            homeMotion = HomeMotion.Scale(85),
            curves = mapOf(
                HomeGestureCurve.ICON_SCALE to CubicBezier(0, 0, 90, 100),
                HomeGestureCurve.WINDOW_ALPHA to CubicBezier(0, 0, 100, 100),
                HomeGestureCurve.WALLPAPER to CubicBezier(25, 30, 10, 100),
                HomeGestureCurve.HOME to CubicBezier(25, 30, 15, 100),
            ),
        ),
    ),
    HYPEROS_APP_OPEN(
        R.string.preset_hyperos,
        AppOpenTuning.Advanced(
            sliders = mapOf(
                AppOpenSlider.WINDOW_POSITION_DURATION to 46,
                AppOpenSlider.WINDOW_ALPHA_DURATION to 36,
                AppOpenSlider.ICON_ALPHA_START to 2,
                AppOpenSlider.ICON_ALPHA_END to 15,
                AppOpenSlider.WALLPAPER_SCALE to 114,
                AppOpenSlider.WALLPAPER_DURATION to 80,
                AppOpenSlider.HOME_DURATION to 59,
            ),
            homeMotion = HomeMotion.Scale(85),
            curves = mapOf(
                AppOpenCurve.WINDOW_POSITION to CubicBezier(25, 40, 10, 100),
                AppOpenCurve.WINDOW_ALPHA to CubicBezier(25, 30, 15, 100),
                AppOpenCurve.ICON_ALPHA to CubicBezier(0, 80, 0, 100),
                AppOpenCurve.CORNER_RADIUS to CubicBezier(25, 40, 10, 100),
                AppOpenCurve.WALLPAPER to CubicBezier(30, 45, 10, 100),
                AppOpenCurve.HOME to CubicBezier(25, 30, 15, 100),
            ),
        ),
    ),
    HUAWEI_HOME_GESTURE(
        R.string.preset_huawei,
        HomeGestureTuning.Advanced(
            sliders = mapOf(
                HomeGestureSlider.ICON_MOVE_DAMPING_X to 83,
                HomeGestureSlider.ICON_MOVE_DAMPING_Y to 83,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_X to 158,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_Y to 158,
                HomeGestureSlider.ICON_MOVE_FRICTION to 50,
                HomeGestureSlider.ICON_SCALE_DAMPING to 83,
                HomeGestureSlider.ICON_SCALE_STIFFNESS to 158,
                HomeGestureSlider.ICON_TRACKING_POSITION to 50,
                HomeGestureSlider.WALLPAPER_SCALE to 110,
                HomeGestureSlider.WALLPAPER_DURATION to 65,
                HomeGestureSlider.HOME_DURATION to 57,
            ),
            homeMotion = HomeMotion.Scale(88),
            curves = mapOf(
                HomeGestureCurve.ICON_SCALE to CubicBezier(0, 0, 90, 100),
                HomeGestureCurve.WINDOW_ALPHA to CubicBezier(100, 0, 82, 100),
                HomeGestureCurve.WALLPAPER to CubicBezier(21, 0, 5, 100),
                HomeGestureCurve.HOME to CubicBezier(40, 60, 5, 100),
            ),
        ),
    ),
    HUAWEI_APP_OPEN(
        R.string.preset_huawei,
        AppOpenTuning.Advanced(
            sliders = mapOf(
                AppOpenSlider.WINDOW_POSITION_DURATION to 43,
                AppOpenSlider.WINDOW_ALPHA_DURATION to 16,
                AppOpenSlider.ICON_ALPHA_START to 2,
                AppOpenSlider.ICON_ALPHA_END to 15,
                AppOpenSlider.WALLPAPER_SCALE to 110,
                AppOpenSlider.WALLPAPER_DURATION to 45,
                AppOpenSlider.HOME_DURATION to 43,
            ),
            homeMotion = HomeMotion.Scale(88),
            curves = mapOf(
                AppOpenCurve.WINDOW_POSITION to CubicBezier(20, 25, 5, 100),
                AppOpenCurve.WINDOW_ALPHA to CubicBezier(25, 45, 10, 100),
                AppOpenCurve.ICON_ALPHA to CubicBezier(0, 80, 0, 100),
                AppOpenCurve.CORNER_RADIUS to CubicBezier(20, 25, 5, 100),
                AppOpenCurve.WALLPAPER to CubicBezier(21, 0, 40, 100),
                AppOpenCurve.HOME to CubicBezier(20, 25, 5, 100),
            ),
        ),
    ),
    SNAPPY_HOME_GESTURE(
        R.string.preset_snappy,
        HomeGestureTuning.Advanced(
            sliders = mapOf(
                HomeGestureSlider.ICON_MOVE_DAMPING_X to 92,
                HomeGestureSlider.ICON_MOVE_DAMPING_Y to 92,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_X to 240,
                HomeGestureSlider.ICON_MOVE_STIFFNESS_Y to 240,
                HomeGestureSlider.ICON_MOVE_FRICTION to 10,
                HomeGestureSlider.ICON_SCALE_DAMPING to 96,
                HomeGestureSlider.ICON_SCALE_STIFFNESS to 400,
                HomeGestureSlider.ICON_TRACKING_POSITION to 100,
                HomeGestureSlider.WALLPAPER_SCALE to 110,
                HomeGestureSlider.WALLPAPER_DURATION to 50,
                HomeGestureSlider.HOME_DURATION to 60,
            ),
            homeMotion = HomeMotion.Scale(75),
            curves = mapOf(
                HomeGestureCurve.ICON_SCALE to CubicBezier(20, 27, 93, 99),
                HomeGestureCurve.WINDOW_ALPHA to CubicBezier(100, 0, 51, 0),
                HomeGestureCurve.WALLPAPER to CubicBezier(5, 30, 0, 99),
                HomeGestureCurve.HOME to CubicBezier(13, 65, 22, 100),
            ),
        ),
    ),
    SNAPPY_APP_OPEN(
        R.string.preset_snappy,
        AppOpenTuning.Advanced(
            sliders = mapOf(
                AppOpenSlider.WINDOW_POSITION_DURATION to 55,
                AppOpenSlider.WINDOW_ALPHA_DURATION to 24,
                AppOpenSlider.ICON_ALPHA_START to 2,
                AppOpenSlider.ICON_ALPHA_END to 15,
                AppOpenSlider.WALLPAPER_SCALE to 110,
                AppOpenSlider.WALLPAPER_DURATION to 130,
                AppOpenSlider.HOME_DURATION to 40,
            ),
            homeMotion = HomeMotion.Scale(60),
            curves = mapOf(
                AppOpenCurve.WINDOW_POSITION to CubicBezier(21, 94, 0, 100),
                AppOpenCurve.WINDOW_ALPHA to CubicBezier(0, 100, 0, 100),
                AppOpenCurve.ICON_ALPHA to CubicBezier(0, 8, 0, 100),
                AppOpenCurve.CORNER_RADIUS to CubicBezier(94, 0, 42, 65),
                AppOpenCurve.WALLPAPER to CubicBezier(17, 61, 49, 100),
                AppOpenCurve.HOME to CubicBezier(40, 0, 0, 100),
            ),
        ),
    ),
    ;

    /** Saved edits are found by this, so don't rename the constants. */
    val id: String get() = "built_in_$name"

    val editable: Boolean get() = this != STOCK_HOME_GESTURE && this != STOCK_APP_OPEN
}
