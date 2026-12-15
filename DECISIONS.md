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

## D-002 — SDK levels: `compileSdk = 37`, `targetSdk = 36`, `minSdk = 36`

**Date:** 2026-12-15 · **Status:** Accepted

**Context.** The template set `targetSdk = 37`; CLAUDE.md specified 36.

**Decision.** Compile against 37, target 36.

**Why.**
- `compileSdk` only decides which APIs we can compile against, so using the newest costs nothing.
- `targetSdk` turns on the newer Android version's behaviour changes. Our test devices are One UI 8
  (Android 16 / API 36). Targeting 37 would turn on Android 17 behaviour we can't test, and Android
  tends to tighten accessibility and background rules with each version, which matters for an app
  built around an `AccessibilityService`.
- Google Play's minimum target level doesn't apply, since we distribute through GitHub Releases.

**Consequences.**
- Lint reports `OldTargetApi`. This is expected and left visible on purpose as a reminder.
- **Revisit when** a One UI 9 (Android 17) device is available to test on.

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

**Decision.** Don't apply `org.jetbrains.kotlin.android` (AGP 9 conflicts with it). Use Java 17 for
`sourceCompatibility` / `targetCompatibility`, and enable ViewBinding (`buildFeatures.viewBinding`),
as CLAUDE.md specifies.
