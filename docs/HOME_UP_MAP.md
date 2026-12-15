# Home Up screen map

Mapped 2026-12-15 on a Galaxy SM-S938B, One UI 9 (API 37), Home Up 18.0.00.42, en-US.
Not checked on One UI 8 or any other Home Up version.

View IDs are `com.samsung.android.app.homestar:id/<id>` unless marked `android:`.
Activities are under `com.samsung.android.app.homestar.v2.ui`.

## Navigation

| Step | Activity | Target |
|---|---|---|
| Launch | `MainActivity` (via `SplashActivity`) | Intent action `com.samsung.android.app.homestar.action.SETTINGS` |
| Open Gesture settings | `gesture.GestureActivity` | Click `gesture_menu`. Its switch is `gesture_menu_switch`; Home Up's own is in `switch_bar` |
| Open Home gesture tuning | `gesture.GestureTuningActivity` | 1st preference row in `recycler_view` (adapter position 2) |
| Open App open tuning | `gesture.AppOpenTuningActivity` | 2nd preference row in `recycler_view` (adapter position 3) |
| Open detailed settings | `gesture.GestureAdvancedTuningActivity` / `gesture.AppOpenAdvancedTuningActivity` | Click `advanced_tuning_button` |

Positions 0 and 1 in `recycler_view` are the tip text and a category header. Preference rows have no
IDs of their own: click the row, not its `android:switch_widget`, which toggles the feature.

## Tuning screens

Both have the feature switch at `switch_bar` > `sesl_switchbar_switch`. Everything below it is
disabled while the switch is off, and `advanced_tuning_button` also needs `advanced_radio_button`
selected.

**Home gesture:** `preset_1_radio_button` (Classic), `preset_2_radio_button` (Elegance),
`preset_3_radio_button` (Dynamic), `preset_4_radio_button` (Sweet), `simple_radio_button`
(`seek_bar`, 0–100, Emotionally → Fast; disabled unless Simple is selected), `advanced_radio_button`.

**App open:** `simple_radio_button` (`speedometerView`, value shown in `speedText` as "Speed : 50"),
`advanced_radio_button`.

## Detailed sliders

All are `SeekBar`s with `RangeInfo` and `ACTION_SET_PROGRESS`. "Raw" is the `RangeInfo` value; Home Up
displays raw / 100 unless noted. "Seen" is the value on the test phone, not a confirmed default.

### Home gesture

| Section | Slider ID | Raw range | Seen |
|---|---|---|---|
| `icon_move` | `icon_move_damping_x_seek_bar` | 50–100 | 82 |
| `icon_move` | `icon_move_damping_y_seek_bar` | 50–100 | 82 |
| `icon_move` | `icon_move_stiffness_x_seek_bar` (shown raw) | 50–900 | 140 |
| `icon_move` | `icon_move_stiffness_y_seek_bar` (shown raw) | 50–900 | 140 |
| `icon_move` | `icon_move_friction_seek_bar` | 10–100 | 50 |
| `icon_scale` | `icon_scale_damping_seek_bar` | 50–100 | 96 |
| `icon_scale` | `icon_scale_stiffness_seek_bar` (shown raw) | 50–900 | 260 |
| `icon_tracking_position` | `icon_tracking_position_seek_bar` | 0–100 | 50 |
| `wallpaper` | `wallpaper_scale_seek_bar` | 100–200 | 130 |
| `wallpaper` | `wallpaper_duration_seek_bar` | 0–200 | 120 |
| `home` | `home_scale_seek_bar` | 50–200 | 85 |
| `home` | `home_translation_seek_bar` (shown raw) | 0–400 | 90 |
| `home` | `home_duration_seek_bar` | 0–200 | 70 |

Interpolators: `icon_scale`, `window_alpha`, `wallpaper`, `home`.

### App open

| Section | Slider ID | Raw range | Seen |
|---|---|---|---|
| `window_position` | `seek_bar` (duration) | 0–200 | 65 |
| `window_alpha` | `seek_bar` (duration) | 1–200 | 25 |
| `icon_alpha` | `lower_seek_bar` (start bound) | 0–100 | 2 |
| `icon_alpha` | `upper_seek_bar` (end bound) | 0–100 | 15 |
| `wallpaper` | `wallpaper_scale_seek_bar` | 100–200 | 130 |
| `wallpaper` | `wallpaper_duration_seek_bar` | 0–200 | 80 |
| `home` | `home_scale_seek_bar` | 50–200 | 85 |
| `home` | `home_translation_seek_bar` (shown raw) | 0–400 | 90 |
| `home` | `home_duration_seek_bar` | 0–200 | 80 |

Interpolators: `window_position`, `window_alpha`, `icon_alpha`, `corner_radius`, `wallpaper`, `home`.

### Shared controls

- `home` has two modes: `scale_radio_button` and `translation_radio_button`. `home_translation_seek_bar`
  is disabled while Scale is selected.
- Interpolator rows are `interpolator` inside their section, except `corner_radius_layout` and
  `window_alpha_layout` (Home gesture only).
- `reset_button` resets to One UI's defaults. Automation must never click it by accident.

## Interpolator screens

All 10 use the same editor. Activities are under `gesture.`; the default is the one Home Up states in
its own Tips text, and matched the test phone in every case.

| Feature | Section | Activity | Default (x1, y1, x2, y2) |
|---|---|---|---|
| Home gesture | `icon_scale` | `IconScaleCubicBezierActivity` | 0.00, 0.00, 0.90, 1.00 |
| Home gesture | `window_alpha` | `WindowAlphaCubicBezierActivity` | 1.00, 0.00, 0.82, 1.00 |
| Home gesture | `wallpaper` | `WallpaperCubicBezierActivity` | 0.05, 0.30, 0.00, 0.99 |
| Home gesture | `home` | `HomeCubicBezierActivity` | 0.30, 0.90, 0.50, 1.00 |
| App open | `window_position` | `AppOpenWindowPositionCubicBezierActivity` | 0.20, 0.94, 0.05, 1.00 |
| App open | `window_alpha` | `AppOpenWindowAlphaCubicBezierActivity` | 0.00, 1.00, 0.00, 1.00 |
| App open | `icon_alpha` | `AppOpenIconAlphaCubicBezierActivity` | 0.00, 0.80, 0.00, 1.00 |
| App open | `corner_radius` | `AppOpenCornerRadiusCubicBezierActivity` | 0.94, 0.00, 0.78, 0.62 |
| App open | `wallpaper` | `AppOpenWallpaperCubicBezierActivity` | 0.05, 0.30, 0.00, 1.00 |
| App open | `home` | `AppOpenHomeCubicBezierActivity` | 0.40, 0.00, 0.00, 1.00 |

- The current curve is readable from `cubic_bezier_text`, e.g. `cubic-bezier(0.2, 0.94, 0.05, 1.0)`.
- `cubic_bezier_control_view` has no accessibility action, so its two points must be dragged. A point
  (x, y) sits at `left + x * width`, `bottom - y * height` of the view's bounds. Always read the
  bounds: the view is 53 px lower on the wallpaper and home screens.
- Tested once, on App open `window_position`: an 800 ms `adb shell input swipe` moved point 1 from
  (0.2, 0.94) to (0.3, 0.8) and back, landing exactly both times. The grid is 840 px wide on this
  phone, so 0.01 is 8.4 px.
- **Overlapping points:** in App open `window_alpha` both points default to (0, 1). Which one a drag
  picks up is untested.

## Rules for automation

1. **Scope IDs to their section.** `seek_bar`, `interpolator` and `duration` repeat on one screen.
2. **Don't wait for the UI to go idle.** The detailed screens loop a preview animation forever, so
   `uiautomator dump` fails there with "could not get idle state".
3. **Scrolling isn't needed to find sliders.** The full tree, including off-screen sliders, is
   readable from the root. `ACTION_CLICK` also works on off-screen interpolator rows. Whether
   `ACTION_SET_PROGRESS` works off-screen is untested.
4. **Home gesture vibration is a side effect.** Turning Home gesture tuning on and off again left
   Home gesture vibration (4th preference row) off, both times it was tried. It has to be turned
   back on separately.
5. **Two controls need gestures:** `speedometerView` and `cubic_bezier_control_view`.

## Still to test

- Setting values: `ACTION_SET_PROGRESS`, on- and off-screen, and whether values save immediately.
- Dragging the speed dial.
- Curves: dragging from an accessibility service (`dispatchGesture`), point 2, overlapping points,
  and whether a changed curve is still saved after leaving the screen.
- One UI 8, and other locales (the numbers read from text may be formatted differently).
