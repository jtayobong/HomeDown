# Decisions

A log of project decisions and why they were made. Add new entries at the bottom; when a decision is
reversed, mark the old entry **Superseded** and link the new one rather than deleting it.

---

## D-001 — Package name / applicationId: `io.github.jtayobong.homedown`

**Date:** 2026-12-15 · **Status:** Accepted

**Context.** The Android Studio template created the app as `io.github.jtayobong.homedown`, while the
first draft of CLAUDE.md referred to `com.homedown`.

**Decision.** Keep `io.github.jtayobong.homedown` and update CLAUDE.md to match.

**Why.**
- An `applicationId` is permanent once a release ships. Changing it later makes Android treat it as a
  different app, so users lose their presets and have to approve restricted settings again.
- `com.homedown` implies we own `homedown.com`, and could clash with another app's ID.
- `io.github.<user>.<app>` is the standard choice for apps distributed through GitHub Releases.

**Consequences.**
- Debug builds use `applicationIdSuffix = ".debug"` (`io.github.jtayobong.homedown.debug`). Debug
  builds are signed with the local debug key and releases with the CI key, so a debug build can't
  install over a release. With the suffix, both can be installed side by side, and testing never
  wipes the release install's presets or accessibility setup.
- The accessibility service component string is **never hard-coded**. It is built at runtime with
  `ComponentName(context, HomeDownAccessibilityService::class.java).flattenToString()`, so the
  Shizuku code that adds it to `enabled_accessibility_services` always matches the installed package.

---

## D-002 — SDK levels: `compileSdk = 37.1`, `targetSdk = 36`, `minSdk = 36`

**Date:** 2026-12-15 · **Status:** Accepted

**Context.** The template set `targetSdk = 37`; CLAUDE.md specified 36.

**Decision.** Compile against 37, target 36.

**Why.**
- `compileSdk` only decides which APIs we can compile against, so using the newest costs nothing.
- `targetSdk` turns on the newer Android version's behaviour changes. Android
  tends to tighten accessibility and background rules with each version, which matters for an app
  built around an `AccessibilityService`. Until that service exists, we can't test what targeting 37
  would change.
- Google Play's minimum target level doesn't apply, since we distribute through GitHub Releases.

**Consequences.**
- `compileSdk` is `release(37) { minorApiLevel = 1 }` (API 37.1). The SESL8 libraries and
  `oneui-design` require it. This doesn't change runtime behaviour; `targetSdk` stays 36.
- Lint reports `OldTargetApi`. This is expected and left visible on purpose as a reminder.
- **Revisit when** the accessibility service works and can be tested with target 37 on One UI 9.

**Update (2026-12-15).** This entry first assumed the test device ran One UI 8. It runs One UI 9
(API 37), so a device is no longer the blocker. We keep target 36 until the service exists to test
against. Nothing has been tested on a real One UI 8 device yet.

---

## D-003 — UI library: SESL8 + `oneui-design` (over stock Material)

**Date:** 2026-12-15 · **Status:** Accepted

**Context.** The app's goal is to look and feel like a native Samsung One UI utility. Stock Material 3
needs no setup but won't look like Samsung's own apps.

**Decision.** Use tribalfs' SESL8 forks of AndroidX and Material plus `io.github.tribalfs:oneui-design`
(`0.9.20+oneui8`), with the `OneUITheme` theme and the `theming-meta` → `meta_998_sesl_app` manifest
entry so the app follows the device's color palette.

**Why.** It's the only practical way to get real One UI components (`ToolbarLayout`, `SeslSeekBar`,
`SeslRecyclerView`, One UI preferences) and the device's dynamic palette.

**Costs we accept.**
- **GitHub Packages authentication.** SESL artifacts are hosted on GitHub Packages, which requires a
  token even for public packages (scope `read:packages`).
  - Local: `gpr.user` / `gpr.key` in `~/.gradle/gradle.properties` (outside the repo). Never commit these.
  - CI: `GITHUB_ACTOR` / `GITHUB_TOKEN` env vars (see `settings.gradle.kts`). If the workflow's
    built-in `GITHUB_TOKEN` can't read tribalfs' packages, store a classic PAT with
    `read:packages` as a repository secret and pass it as `GITHUB_TOKEN`.
- **SESL replaces stock AndroidX modules.** `core`, `appcompat`, `fragment`, `recyclerview`,
  `preference`, `material` and others are excluded in `app/build.gradle.kts` (list taken from the
  sesl-androidx README) to avoid duplicate classes. New dependencies that pull these in transitively
  are handled by that exclude block. If a duplicate-class error appears, extend it.
- **Duplicate `androidx.picker` namespace.** `picker-basic`, `picker-app` and `picker-color`
  (pulled in by `oneui-design`) all declare the namespace `androidx.picker`, which AGP 9 rejects.
  `gradle.properties` sets `android.uniquePackageNames=false` to allow it. Remove that line once
  upstream gives them unique namespaces.
- **Don't declare `sesl.androidx.fragment` directly.** Gradle resolves it to the version
  `oneui-design` needs anyway (`1.9.0+1.0.5-sesl8+rev1`), even when a newer one is declared. We
  don't use fragments directly, so we leave the version to `oneui-design`.
- **`keep.xml` for the palette file.** `res/xml/meta_998_sesl_app.xml` is referenced only by name
  from the manifest, so `res/raw/keep.xml` stops lint flagging it and stops the release resource
  shrinker from removing it.
- **Version lockstep.** All `sesl.*` artifacts must be the same SESL generation (`-sesl8`) as the
  `oneui-design` variant (`+oneui8`). Bump them together. One UI 9 / SESL9 support in
  `oneui-design` was "coming soon" as of 2026-12-15.

**Open question.** `res/xml/meta_998_sesl_app.xml` declares
`TargetPackageName="io.github.jtayobong.homedown"`, which doesn't match the `.debug` package. If the
palette doesn't apply on debug builds, consider a debug-only copy of that file in
`app/src/debug/res/xml/`.

---

## D-004 — Kotlin via AGP 9 built-in support

**Date:** 2026-12-15 · **Status:** Accepted

**Context.** The project uses Android Gradle Plugin 9.5, which compiles Kotlin on its own.

**Decision.** Don't apply `org.jetbrains.kotlin.android` in a module (AGP 9 conflicts with it).
The root `build.gradle.kts` does declare it with `apply false` at version `2.4.10`. That only raises
the Kotlin version used by AGP's built-in support: AGP 9.5.3 defaults to Kotlin 2.2, which can't
read `oneui-design` (compiled with Kotlin 2.4). Keep the Kotlin version at or above whatever
`oneui-design` is compiled with. Use Java 21 (raised from 17, because the SESL libraries are built for 21) for
`sourceCompatibility` / `targetCompatibility`, and enable ViewBinding (`buildFeatures.viewBinding`),
as CLAUDE.md specifies.

---

## D-005 — What presets cover in the first version

**Date:** 2026-12-15 · **Status:** Accepted

**Context.** Mapping Home Up (see `docs/HOME_UP_MAP.md`) showed three kinds of control: standard
sliders with a "set value" action, interpolator curves edited by dragging two points, and a custom
speed dial.

**Decision.** Presets cover:
- Home gesture: the four ready-made styles (removed in D-013), the Simple slider and Advanced tuning.
- App open: Advanced tuning.
- In Advanced tuning: all 22 sliders, the Scale / Vertical move choice and all 10 interpolator curves.

App open's Simple speed dial (`speedometerView`) is left out for now.

**Why.**
- Curves shape how an animation feels, so presets without them would capture only part of a setup.
- All 10 curve screens share one editor, and a test drag over ADB landed exactly on target.
- The speed dial has no "set value" action, and Advanced tuning gives finer control over app opening.

**Consequences.**
- Dragging from the accessibility service still has to be proven, including when both points overlap
  (the default for App open Window alpha).
- Applying every curve means 10 screens and up to 20 drags. The flow timeout was raised for this
  (D-008).
- Turning on Home gesture tuning switches off Home gesture vibration. The app must tell the user.

---

## D-006 — How presets are saved

**Date:** 2026-12-15 · **Status:** Accepted

**Decision.** Each user preset is one JSON entry in a Preferences DataStore file, written with
`kotlinx.serialization`. Slider values are stored as Home Up's raw values and curve points in
hundredths, so everything is a whole number. Built-in presets live in code (`BuiltInPreset`) and are
never saved.

**Why.**
- One entry per preset means an unreadable one can't take the others down. It is hidden, but kept on
  disk.
- Whole numbers match Home Up's 0.01 steps and compare exactly, which automation needs in order to
  skip values that are already set.

**Consequences.**
- Enum constant names, property names and `@SerialName` values in `data/Tuning.kt` are the saved
  format. After the first release, renaming one or adding a required slider needs a migration. Tests
  in `PresetRepositoryTest` pin the format.
- The slider values in the two built-in presets were later confirmed as One UI's defaults (D-013).

---

## D-007 — Keep Google libraries and network permissions out

**Date:** 2026-12-15 · **Status:** Accepted

**Context.** HomeDown must work fully offline. `oneui-design` includes a QR scanner built on ML Kit,
which added `INTERNET`, `ACCESS_NETWORK_STATE` and Google's data-upload service to our APK, although
our own manifest asked for none of them.

**Decision.** Exclude the `com.google.mlkit`, `com.google.android.gms`,
`com.google.android.datatransport` and `com.google.firebase` groups in `app/build.gradle.kts`, and
remove both network permissions in `AndroidManifest.xml` with `tools:node="remove"`.

**Consequences.**
- The manifest rule strips these two permissions even if a future library asks for them.
- `oneui-design`'s QR scanner can't be used: it would crash without ML Kit.
- After adding or updating a library, check the merged manifest for new permissions and services.

---

## D-008 — How the automation engine works

**Date:** 2026-12-15 · **Status:** Accepted

**Context.** Testing from a real accessibility service (see `docs/HOME_UP_MAP.md`) showed that Home Up
doesn't save a slider set through accessibility alone, and that applying every value of one feature
takes an estimated 25 to 30 seconds.

**Decision.**
- **Time limits:** 60 seconds per feature (raised from 20) and still 4 seconds per step, except 8 seconds
  for opening Home Up, whose splash screen alone takes about 3.
- **Sliders:** set the value, tap the slider at that position so Home Up saves it, then read it back
  and correct the tap if needed. Sliders with more steps than pixels may end up 1 step off.
- **Curves:** let the page rest for 1 second, drag each point, read the result back and repeat until it
  matches.
- **Reading the screen:** the engine re-reads Home Up every 60 ms during a run instead of reacting to
  accessibility events, because the detailed screens animate constantly. Idle cost is zero.
- **User takeover:** replaced by the blocking overlay and Cancel button in D-010. Some window of ours has
  to stay on screen for the whole run: without one, Samsung froze the app part-way.
- **`UiNode` instead of mocked `AccessibilityNodeInfo`:** the engine works on a small interface, so it
  can be unit tested against a fake Home Up that behaves like the real one.

**Consequences.**
- A run that stops part-way leaves a mix of old and new values. `Failed.partlyApplied` says so, and the
  UI must tell the user.
- HomeDown doesn't switch Home Up or its Gesture settings on. If they are off, the run fails with a
  reason the UI can explain.
- A failed or finished run stays in `Failed` or `Completed` until the UI dismisses it, then returns to
  `Idle`.

---

## D-009 — How presets are edited

**Date:** 2026-12-15 · **Status:** Accepted

**Decision.**
- Every value, including a curve's two points, is edited with a number slider and single-step buttons.
  A curve also has a preview of its shape, which can't be dragged.
- Section and slider names follow Home Up's own.
- Built-in presets can't be changed. They can be copied. (Changed by D-014: only the stock ones are locked.)
- Moving Icon alpha's start past its end (or the reverse) moves the other one along.

**Why.**
- Sliders reach exact values and work with TalkBack. Dragging can be added later without changing the
  saved format.
- Matching names let people compare a preset with what Home Up shows.

**Consequences.**
- The editor works on a draft (`EditorState`) that keeps the values of unselected modes. Saving keeps
  only the selected mode, so the other mode's values are gone when the preset is opened again.

---

## D-010 — Overlay while a preset is applied

**Date:** 2026-12-15 · **Status:** Accepted

**Decision.** While a preset is applied, a dimmed layer covers the screen and blocks touches. A card at the
top shows the preset's name, the progress and a Cancel button. Cancel returns to HomeDown, which says
whether values were already changed.

**Why.**
- A stray touch no longer ruins a run or presses something in Home Up, such as Reset.
- HomeDown's own taps and drags have to reach Home Up, so the layer opens just while one is made. The card
  is a separate window, so that Cancel keeps working at those moments.

**Consequences.**
- The system applies the switch a moment later, so each gesture waits 60 ms first. A gesture that is
  blocked anyway is repeated. Without that, a slider could look set but not be saved.
- A touch during one of our gestures (up to about 0.4 s) can still reach Home Up, and Android then cuts our
  gesture short. The engine repeats it.
- Cancel is let through as well when a gesture has to cross the card. The card sits at the top because
  that is rare there.
- The overlay uses the accessibility service's own window type, so it needs no "display over other apps"
  permission.

---

## D-011 — Importing and exporting presets

**Date:** 2026-12-15 · **Status:** Accepted

**Decision.**
- Presets are exported to a versioned XML file (`PresetXml`), either all saved presets or one at a time.
  Built-in presets aren't exported unless the user edited them, since every install has them.
- Values are the raw whole numbers from D-006, and names are the enum constant names.
- Importing only adds. Presets already saved are skipped, and a name that is taken gets a number.
- An invalid preset is skipped and counted, and the rest of the file is still imported.
- Files are opened and saved with Android's file picker, so no storage permission is needed.

**Why.**
- Files come from other people, so each preset goes through the same checks as the app's own values.
  Files with a DOCTYPE or over 1 MB are refused.

**Consequences.**
- The enum constant names are now also a public file format. `PresetXmlTest` pins it.
- A change that older versions would misread needs a higher file version. Older apps then ask the user
  to update.

---

## D-012 — How releases are built and signed

**Date:** 2026-12-15 · **Status:** Accepted

**Decision.**
- Pushing a tag such as `v1.2.3` on `main` publishes a signed APK on GitHub Releases. The steps are in
  `docs/RELEASING.md`.
- The version comes only from the tag. `versionCode` is `major * 10000 + minor * 100 + patch`. Local
  builds are called `dev`.
- The APK is built in one job and signed in another. Gradle has no signing setup.
- The same build also runs on every pull request and on `main`. It fails if the APK asks for `INTERNET`.
- GitHub Actions are pinned to exact commits.

**Why.**
- The signing key can't be replaced without making every user reinstall. Signing in a separate job keeps
  it away from Gradle and all third-party build code.
- Taking the version from the tag means they can't disagree.

**Consequences.**
- Minor and patch can't go above 99.
- The pinned actions need updating by hand.

---

## D-013 — Built-in presets are One UI's defaults only

**Date:** 2026-12-15 · **Status:** Partly replaced by D-014, which adds and renames presets

**Decision.**
- The only built-in presets are **Default Home Gesture** and **Default App Open**.
- Classic, Elegance, Dynamic and Sweet are removed, along with the code that applied them.

**Why.**
- The four styles have no values to tune, and choosing one in Home Up takes a single tap.
- Default presets give people a way back after trying others. Their values match what Home Up shows after
  pressing Reset on both Advanced tuning screens (One UI 9, Home Up 18.0.00.42).

**Consequences.**
- No saved or exported preset is affected: the app never let anyone copy or export a style.
- The defaults may differ on other One UI or Home Up versions.

---

## D-014 — More built-in presets, which can be edited

**Date:** 2026-12-15 · **Status:** Accepted

**Decision.**
- One UI's defaults are now called **Stock**, under both Home gesture and App open.
- Four more pairs ship with the app: **Pixel Android 17**, **ColorOS 16 hybrid**, **HyperOS** and **Snappy**.
- These can be edited. The edit is saved as a normal preset with the built-in one's ID and is shown in its
  place. **Reset to original** deletes the edit.
- The stock presets stay locked.

**Why.**
- The list already has a heading for each feature, so names don't need to repeat it.
- Good starting points make the app useful without hunting for settings.
- A locked Stock is always a way back.

**Consequences.**
- An app update can change a built-in preset's values, but the user's edit of it stays as it was.
- `BuiltInPreset` constant names identify saved edits, so they can't be renamed.
- Importing treats built-in presets as ones the user already has. Names only clash within one feature.
- The values imitate other systems within what Home Up can do, so they aren't exact copies.

---

## D-015 — Huawei preset

**Date:** 2026-12-15 · **Status:** Accepted

**Decision.** A fifth editable pair, **Huawei**, ships with the app. Its values come from Huawei's launcher
(`com.huawei.android.launcher` 14.6.0.136).

**Values in the launcher** (phone, not tablet or foldable):

| Animation | Value |
|---|---|
| App open: window, corners, home screen | spring, damping 1.157, response 0.2733 s |
| App open: fade | spring, damping 1.157, response 0.1 s |
| App close: window, icon, home screen | spring, damping 0.825, response 0.5 s |
| Home screen scale | 0.88 |
| Wallpaper scale | 1.1 |
| Wallpaper, open | 0.45 s, (0.21, 0, 0.4, 1) |
| Wallpaper, close | 0.65 s, (0.21, 0, 0.05, 1) |

**How they were converted.**
- Stiffness is (2π / response)², so 158 for closing. Damping 0.825 is rounded to 0.83.
- Home Up has a duration and a curve where the launcher has a spring. The duration is the time until the
  spring stays within 0.5% of its target, and the curve is the closest one on a 0.05 grid.
- Friction, the icon scale and window alpha curves for Home gesture, and icon alpha for App open have no clear
  match in the launcher, so they keep One UI's defaults.

**Consequences.**
- The closing spring overshoots by about 1%. Home Up's curves can't, so the home screen doesn't.
- The launcher uses these springs only if a system setting is on. Without it, closing uses similar springs
  that vary with the icon's position, and opening is timed differently.
- The name is **Huawei** because the launcher doesn't say which EMUI or HarmonyOS version it belongs to.
