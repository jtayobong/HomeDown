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
displays raw / 100 unless noted. "Default" is the value after pressing
`reset_button`, read on One UI 9 with Home Up 18.0.00.42.

### Home gesture

| Section | Slider ID | Raw range | Default |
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

| Section | Slider ID | Raw range | Default |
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
  (0.2, 0.94) to (0.3, 0.8) and back, landing exactly both times. Service drags were exact too (below). The grid is 840 px wide on this
  phone, so 0.01 is 8.4 px.
- **Overlapping points:** in App open `window_alpha` both points default to (0, 1). A drag there picks
  up point 1. To move only point 2, move point 1 out of the way first, then put it back.

## Rules for automation

1. **Scope IDs to their section.** `seek_bar`, `interpolator` and `duration` repeat on one screen.
2. **Don't wait for the UI to go idle.** The detailed screens loop a preview animation forever, so
   `uiautomator dump` fails there with "could not get idle state".
3. **Scrolling isn't needed to find sliders.** The full tree, including off-screen sliders, is
   readable from the root. `ACTION_CLICK` and `ACTION_SET_PROGRESS` also work off-screen, but saving
   a slider needs it on screen (see below).
4. **Home gesture vibration is a side effect.** Turning Home gesture tuning on and off again left
   Home gesture vibration (4th preference row) off, both times it was tried. It has to be turned
   back on separately.
5. **Two controls need gestures:** `speedometerView` and `cubic_bezier_control_view`.

## What works from an accessibility service

Tested 2026-12-15 with a throwaway service on the same phone, on App open's Advanced tuning screen.

**Service setup**
- `flagIncludeNotImportantViews` is required. Without it the section containers are missing from the
  tree, so repeated IDs such as `seek_bar` can't be told apart.
- Call `clearCache()` before re-reading values. Cached nodes returned old values after a change.
- To toggle a feature, click `sesl_switchbar_container`. `sesl_switchbar_switch` rejects clicks.

**Sliders: a direct set isn't saved.** `ACTION_SET_PROGRESS` moves the slider and its label, but the
old value is back after leaving the screen. A touch on the slider does save it. What worked:
1. `ACTION_SET_PROGRESS` to the target.
2. `ACTION_SHOW_ON_SCREEN` if it isn't visible.
3. Tap the slider (60 ms `dispatchGesture`) at the target's position.
4. Re-read the value, and correct it if the tap landed on a neighbour.

- Each slider needs its own tap. Tapping one doesn't save the others.
- The tap sets the value from its x position, so it must be accurate. All readings on 0–200 sliders fit
  `x = left + 28 + fraction * (width - 70)` px on this phone, where fraction is the target's place in
  the slider's range. The drawn handle is slightly offset from this. Other screens will need their own
  offsets, so don't rely on these numbers without step 4.
- Stiffness sliders have 850 steps over about 810 px, so some values may not be reachable. The five
  values tried (333, 418, 617, 140 and 260) were all saved exactly.
- Android rounds a tap to a whole pixel. At QHD+ a stiffness slider has about 1.27 px per step, so some
  values have a single pixel: only x = 435 gave 220, with 219 at 434 and 221 at 436. Corrections must
  therefore move in whole pixels and not jump back and forth over it (`SliderAim`).
- After reopening a screen, a slider can read 1 lower than its saved value: 1.17 came back as 116 and
  1.18 as 117, while the label was right. 114, 120, 129 and 130 came back unchanged.

**Curves: drags work and are saved.** 200 ms and 400 ms drags landed exactly for both points, and a
changed curve was still there after reopening its screen. Two things make a drag fail:
- **The page is still moving.** A drag about 0.3 s after the screen opened scrolled the page instead of
  moving the point, and quick retries kept failing the same way. After 1 s of rest it worked.
- **The touch starts exactly on the pad's right or bottom edge,** for example on a point at y = 0.
  It misses. Starting 1 px inside works.

**Timing:** full presets took 12 to 23 s (App open) and 21 s (Home gesture), including 3 to 4 s for Home
Up's splash screen. Two launches took longer than 4.5 s.

**Samsung can freeze HomeDown mid-run.** `FreecessController` in logcat froze the process (`reason: Bg`)
about 6 s after it was last woken, although its accessibility service was connected. Its timeouts stop
too. It stalled runs that had no window on screen, and none of the runs that kept the touch-detection
overlay showing.

## Still to test

- Whether Samsung ever freezes HomeDown while the overlay is showing, for example in power saving mode.
- Dragging the speed dial.
- One UI 8, and other locales (the numbers read from text may be formatted differently).
