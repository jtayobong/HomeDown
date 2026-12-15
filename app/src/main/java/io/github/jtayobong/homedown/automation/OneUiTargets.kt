package io.github.jtayobong.homedown.automation

import io.github.jtayobong.homedown.data.AppOpenCurve
import io.github.jtayobong.homedown.data.AppOpenSlider
import io.github.jtayobong.homedown.data.HomeGestureCurve
import io.github.jtayobong.homedown.data.HomeGestureSlider
import io.github.jtayobong.homedown.data.HomeGestureStyle
import io.github.jtayobong.homedown.data.HomeMotion

/** Single home for every Home Up identifier the app depends on. See docs/HOME_UP_MAP.md. */
object OneUiTargets {
    /** Also declared in the manifest's `<queries>` and in accessibility_service_config.xml. */
    const val HOME_UP_PACKAGE = "com.samsung.android.app.homestar"
    const val HOME_UP_STORE_URI = "samsungapps://ProductDetail/$HOME_UP_PACKAGE"
    const val ACTION_OPEN_HOME_UP = "com.samsung.android.app.homestar.action.SETTINGS"

    // Shared switch bar. The switch itself rejects clicks; its container accepts them.
    val SWITCH_BAR = id("switch_bar")
    val SWITCH_BAR_BUTTON = id("sesl_switchbar_container")
    val SWITCH_BAR_STATE = id("sesl_switchbar_switch")

    // Main screen.
    val GESTURE_MENU = id("gesture_menu")

    // Gesture settings. Rows have no ids of their own, so they are found by order.
    val GESTURE_SWITCH_BAR = id("main_switch")
    val GESTURE_LIST = id("recycler_view")
    const val ROW_SWITCH = "android:id/switch_widget"
    const val HOME_GESTURE_ROW = 0
    const val APP_OPEN_ROW = 1

    // Tuning screens.
    val HOME_GESTURE_SCREEN = id("preset_1_radio_button")
    val APP_OPEN_SCREEN = id("speedometerView")
    val SIMPLE_MODE = id("simple_radio_button")
    val ADVANCED_MODE = id("advanced_radio_button")
    val OPEN_ADVANCED = id("advanced_tuning_button")
    val SIMPLE_SLIDER = SliderTarget(section = null, id = id("seek_bar"))

    // Advanced screens.
    val HOME_GESTURE_ADVANCED_SCREEN = id("icon_move_damping_x_seek_bar")
    val APP_OPEN_ADVANCED_SCREEN = id("lower_seek_bar")

    // Curve editor.
    val CURVE_TEXT = id("cubic_bezier_text")
    val CURVE_PAD = id("cubic_bezier_control_view")

    fun styleButton(style: HomeGestureStyle): String = when (style) {
        HomeGestureStyle.CLASSIC -> id("preset_1_radio_button")
        HomeGestureStyle.ELEGANCE -> id("preset_2_radio_button")
        HomeGestureStyle.DYNAMIC -> id("preset_3_radio_button")
        HomeGestureStyle.SWEET -> id("preset_4_radio_button")
    }

    fun slider(slider: HomeGestureSlider): SliderTarget = when (slider) {
        HomeGestureSlider.ICON_MOVE_DAMPING_X -> sliderIn("icon_move", "icon_move_damping_x_seek_bar")
        HomeGestureSlider.ICON_MOVE_DAMPING_Y -> sliderIn("icon_move", "icon_move_damping_y_seek_bar")
        HomeGestureSlider.ICON_MOVE_STIFFNESS_X -> sliderIn("icon_move", "icon_move_stiffness_x_seek_bar")
        HomeGestureSlider.ICON_MOVE_STIFFNESS_Y -> sliderIn("icon_move", "icon_move_stiffness_y_seek_bar")
        HomeGestureSlider.ICON_MOVE_FRICTION -> sliderIn("icon_move", "icon_move_friction_seek_bar")
        HomeGestureSlider.ICON_SCALE_DAMPING -> sliderIn("icon_scale", "icon_scale_damping_seek_bar")
        HomeGestureSlider.ICON_SCALE_STIFFNESS -> sliderIn("icon_scale", "icon_scale_stiffness_seek_bar")
        HomeGestureSlider.ICON_TRACKING_POSITION ->
            sliderIn("icon_tracking_position", "icon_tracking_position_seek_bar")
        HomeGestureSlider.WALLPAPER_SCALE -> sliderIn("wallpaper", "wallpaper_scale_seek_bar")
        HomeGestureSlider.WALLPAPER_DURATION -> sliderIn("wallpaper", "wallpaper_duration_seek_bar")
        HomeGestureSlider.HOME_DURATION -> sliderIn("home", "home_duration_seek_bar")
    }

    fun slider(slider: AppOpenSlider): SliderTarget = when (slider) {
        AppOpenSlider.WINDOW_POSITION_DURATION -> sliderIn("window_position", "seek_bar")
        AppOpenSlider.WINDOW_ALPHA_DURATION -> sliderIn("window_alpha", "seek_bar")
        AppOpenSlider.ICON_ALPHA_START -> sliderIn("icon_alpha", "lower_seek_bar")
        AppOpenSlider.ICON_ALPHA_END -> sliderIn("icon_alpha", "upper_seek_bar")
        AppOpenSlider.WALLPAPER_SCALE -> sliderIn("wallpaper", "wallpaper_scale_seek_bar")
        AppOpenSlider.WALLPAPER_DURATION -> sliderIn("wallpaper", "wallpaper_duration_seek_bar")
        AppOpenSlider.HOME_DURATION -> sliderIn("home", "home_duration_seek_bar")
    }

    fun curve(curve: HomeGestureCurve): CurveTarget = when (curve) {
        HomeGestureCurve.ICON_SCALE -> curveIn("icon_scale")
        HomeGestureCurve.WINDOW_ALPHA -> curveIn("window_alpha", "window_alpha_layout")
        HomeGestureCurve.WALLPAPER -> curveIn("wallpaper")
        HomeGestureCurve.HOME -> curveIn("home")
    }

    fun curve(curve: AppOpenCurve): CurveTarget = when (curve) {
        AppOpenCurve.WINDOW_POSITION -> curveIn("window_position")
        AppOpenCurve.WINDOW_ALPHA -> curveIn("window_alpha")
        AppOpenCurve.ICON_ALPHA -> curveIn("icon_alpha")
        AppOpenCurve.CORNER_RADIUS -> curveIn("corner_radius", "corner_radius_layout")
        AppOpenCurve.WALLPAPER -> curveIn("wallpaper")
        AppOpenCurve.HOME -> curveIn("home")
    }

    fun homeMotion(motion: HomeMotion): HomeMotionTarget = when (motion) {
        is HomeMotion.Scale -> HomeMotionTarget(
            button = id("scale_radio_button"),
            slider = sliderIn("home", "home_scale_seek_bar"),
            value = motion.value,
        )
        is HomeMotion.VerticalMove -> HomeMotionTarget(
            button = id("translation_radio_button"),
            slider = sliderIn("home", "home_translation_seek_bar"),
            value = motion.value,
        )
    }

    fun id(name: String) = "$HOME_UP_PACKAGE:id/$name"

    private fun sliderIn(section: String, name: String) = SliderTarget(id(section), id(name))

    private fun curveIn(section: String, row: String = "interpolator") = CurveTarget(id(section), id(row))
}

/** [section] scopes the lookup, because ids such as `seek_bar` repeat on one screen. */
data class SliderTarget(val section: String?, val id: String)

data class CurveTarget(val section: String, val row: String)

data class HomeMotionTarget(val button: String, val slider: SliderTarget, val value: Int)
