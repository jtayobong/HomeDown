package io.github.jtayobong.homedown.ui.editor

import androidx.annotation.StringRes
import io.github.jtayobong.homedown.R
import io.github.jtayobong.homedown.data.AppOpenCurve
import io.github.jtayobong.homedown.data.AppOpenSlider
import io.github.jtayobong.homedown.data.HomeGestureCurve
import io.github.jtayobong.homedown.data.HomeGestureSlider

// What the editor shows, in the order and wording of Home Up's own screens.

class EditorSection(
    @param:StringRes val title: Int,
    val sliders: List<SliderSpec> = emptyList(),
    /** Key of the section's curve, if it has one. */
    val curve: String? = null,
    /** Whether the section has the choice between Scale and Vertical move. */
    val hasMotion: Boolean = false,
)

class SliderSpec(
    val key: String,
    @param:StringRes val label: Int,
    val range: IntRange,
    /** Home Up shows most values divided by 100. */
    val hundredths: Boolean = true,
    @param:StringRes val hint: Int? = null,
)

fun editorSections(kind: TuningKind): List<EditorSection> = when (kind) {
    TuningKind.HOME_GESTURE -> listOf(
        EditorSection(
            R.string.section_icon_move,
            listOf(
                slider(HomeGestureSlider.ICON_MOVE_DAMPING_X, R.string.slider_damping_x, R.string.hint_damping),
                slider(HomeGestureSlider.ICON_MOVE_DAMPING_Y, R.string.slider_damping_y, R.string.hint_damping),
                slider(
                    HomeGestureSlider.ICON_MOVE_STIFFNESS_X,
                    R.string.slider_stiffness_x,
                    R.string.hint_stiffness,
                    hundredths = false,
                ),
                slider(
                    HomeGestureSlider.ICON_MOVE_STIFFNESS_Y,
                    R.string.slider_stiffness_y,
                    R.string.hint_stiffness,
                    hundredths = false,
                ),
                slider(HomeGestureSlider.ICON_MOVE_FRICTION, R.string.slider_friction, R.string.hint_friction),
            ),
        ),
        EditorSection(
            R.string.section_icon_scale,
            listOf(
                slider(HomeGestureSlider.ICON_SCALE_DAMPING, R.string.slider_damping, R.string.hint_damping),
                slider(
                    HomeGestureSlider.ICON_SCALE_STIFFNESS,
                    R.string.slider_stiffness,
                    R.string.hint_stiffness,
                    hundredths = false,
                ),
            ),
            curve = HomeGestureCurve.ICON_SCALE.name,
        ),
        EditorSection(
            R.string.section_icon_tracking,
            listOf(slider(HomeGestureSlider.ICON_TRACKING_POSITION, R.string.slider_position, R.string.hint_tracking)),
        ),
        EditorSection(R.string.section_window_alpha, curve = HomeGestureCurve.WINDOW_ALPHA.name),
        EditorSection(
            R.string.section_wallpaper,
            listOf(
                slider(HomeGestureSlider.WALLPAPER_SCALE, R.string.slider_scale),
                slider(HomeGestureSlider.WALLPAPER_DURATION, R.string.slider_duration),
            ),
            curve = HomeGestureCurve.WALLPAPER.name,
        ),
        EditorSection(
            R.string.section_home,
            listOf(slider(HomeGestureSlider.HOME_DURATION, R.string.slider_duration)),
            curve = HomeGestureCurve.HOME.name,
            hasMotion = true,
        ),
    )
    TuningKind.APP_OPEN -> listOf(
        EditorSection(
            R.string.section_window_position,
            listOf(slider(AppOpenSlider.WINDOW_POSITION_DURATION, R.string.slider_duration)),
            curve = AppOpenCurve.WINDOW_POSITION.name,
        ),
        EditorSection(
            R.string.section_window_alpha,
            listOf(slider(AppOpenSlider.WINDOW_ALPHA_DURATION, R.string.slider_duration)),
            curve = AppOpenCurve.WINDOW_ALPHA.name,
        ),
        EditorSection(
            R.string.section_icon_alpha,
            listOf(
                slider(AppOpenSlider.ICON_ALPHA_START, R.string.slider_start),
                slider(AppOpenSlider.ICON_ALPHA_END, R.string.slider_end),
            ),
            curve = AppOpenCurve.ICON_ALPHA.name,
        ),
        EditorSection(R.string.section_corner_radius, curve = AppOpenCurve.CORNER_RADIUS.name),
        EditorSection(
            R.string.section_wallpaper,
            listOf(
                slider(AppOpenSlider.WALLPAPER_SCALE, R.string.slider_scale),
                slider(AppOpenSlider.WALLPAPER_DURATION, R.string.slider_duration),
            ),
            curve = AppOpenCurve.WALLPAPER.name,
        ),
        EditorSection(
            R.string.section_home,
            listOf(slider(AppOpenSlider.HOME_DURATION, R.string.slider_duration)),
            curve = AppOpenCurve.HOME.name,
            hasMotion = true,
        ),
    )
}

private fun slider(
    slider: HomeGestureSlider,
    @StringRes label: Int,
    @StringRes hint: Int? = null,
    hundredths: Boolean = true,
) = SliderSpec(slider.name, label, slider.range, hundredths, hint)

private fun slider(slider: AppOpenSlider, @StringRes label: Int) = SliderSpec(slider.name, label, slider.range)
