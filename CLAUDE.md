# CLAUDE.md

## Project Overview
**HomeDown** is an Android utility app for Samsung devices running **One UI 8+ (Android 16 / API 36+)**. It uses an Android `AccessibilityService` to automate Samsung's **Home Up** Good Lock module (`com.samsung.android.app.homestar`) and apply saved presets for **Home gesture animation tuning** and **App open animation tuning**.

## Tech Stack & Environment
- **Language:** Kotlin (100%) via AGP 9's built-in Kotlin support — do **not** apply the `org.jetbrains.kotlin.android` plugin in a module (the root build declares it `apply false` only to pin Kotlin 2.4.10, required by `oneui-design`)
- **Package / applicationId:** `io.github.jtayobong.homedown` (debug builds: `io.github.jtayobong.homedown.debug`)
- **UI Framework:** Native Samsung One UI look & feel via **SESL8** (Samsung Extended Support Library) + `io.github.tribalfs:oneui-design` (`@style/OneUITheme` with `meta_998_sesl_app` dynamic palette), ViewBinding, and SESL Preferences/Widgets (`ToolbarLayout`, `SeslSeekBar`, `SeslRecyclerView`)
- **Architecture & Async:** MVVM with Kotlin Coroutines, `StateFlow`, and lightweight manual dependency injection (`AppContainer`)
- **Optional Privilege Helper (parked, not built; see `PARKED.md`):** **Shizuku** (`dev.rikka.shizuku`) to grant `WRITE_SECURE_SETTINGS` and toggle `HomeDownAccessibilityService` in one tap without manual Settings navigation
- **Target / Min SDK:** `minSdk = 36` (Android 16 / One UI 8), `targetSdk = 36`, `compileSdk = 37.1` (required by SESL8; raise `targetSdk` to 37 only once the accessibility service can be tested on One UI 9, see D-002 in `DECISIONS.md`; the `OldTargetApi` lint warning is expected)
- **SESL dependencies:** hosted on GitHub Packages; builds need `gpr.user` / `gpr.key` (token with `read:packages`) in `~/.gradle/gradle.properties`, or `GITHUB_ACTOR` / `GITHUB_TOKEN` in CI. Never commit credentials. See `DECISIONS.md` for the rationale behind these choices.
- **Build & Distribution:** Gradle with Kotlin DSL (`build.gradle.kts`), Version Catalog (`libs.versions.toml`), distributed via **GitHub Releases** (unsigned debug builds locally; release APKs signed automatically in CI via GitHub Actions repository secrets so updates preserve signature continuity)

## Build, Test & ADB Commands
```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Run Android lint checks
./gradlew lintDebug

# Enable AccessibilityService via ADB during local testing (debug build).
# WARNING: this overwrites the list; read it first with `settings get secure enabled_accessibility_services`
# and append with ':' if other services are enabled.
adb shell settings put secure enabled_accessibility_services io.github.jtayobong.homedown.debug/io.github.jtayobong.homedown.service.HomeDownAccessibilityService

# Grant WRITE_SECURE_SETTINGS via ADB to test the Shizuku auto-enable path (debug build)
adb shell pm grant io.github.jtayobong.homedown.debug android.permission.WRITE_SECURE_SETTINGS

# Launch Samsung Home Up via ADB (Home Up 18.0.00.42 has no LAUNCHER activity).
# Opens MainActivity. See docs/HOME_UP_MAP.md for screens, view IDs and slider ranges.
adb shell am start -a com.samsung.android.app.homestar.action.SETTINGS -p com.samsung.android.app.homestar

# Dump active Home Up window hierarchy to inspect view IDs and node trees
# (fails on the detailed tuning screens: their looping preview never goes idle)
adb shell uiautomator dump /sdcard/window_dump.xml && adb pull /sdcard/window_dump.xml
```

## Architecture & Key Modules
- `ui/` — Native One UI-styled screens using `ToolbarLayout` (collapsible Samsung header), rounded-corner list containers, Preset Editor (`SeslSeekBar` sliders), Service Status banner, and Restricted Settings / Shizuku onboarding flow. Keep UI logic thin; hoist state to ViewModels.
- `service/` — `HomeDownAccessibilityService` and its window-event dispatcher, strictly scoped to `com.samsung.android.app.homestar`.
- `automation/` — Deterministic `StateFlow`-driven state machine (`AutomationState`), pure node-tree matchers, slider progress/gesture adjusters, and centralized target definitions (`OneUiTargets.kt`).
- `shizuku/` (parked, does not exist yet) — Shizuku binder lifecycle observer and safe `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` reader/appender.
- `compat/` — Samsung OEM checks (`Build.MANUFACTURER`), One UI 8+ version parser (`ro.build.version.oneui >= 80000`), and `com.samsung.android.app.homestar` installation/version verification.
- `data/` — Local persistence (Jetpack DataStore Preferences) for saved Home gesture and App open animation tuning profiles, built-in presets, and user preferences.

## Critical Domain Rules (`AccessibilityService`, Home Up & One UI 8)
1. **Strict Event & Package Scoping:** Keep `android:packageNames="com.samsung.android.app.homestar"` in `accessibility_service_config.xml`. Gate all event processing behind an active automation state (`state !is AutomationState.Idle`) so idle battery and CPU overhead is zero.
2. **Locale-Resilient Node Matching:** Never match UI nodes solely by visible English text (`node.text`). Prefer `viewIdResourceName`, widget class type (`SeekBar`, `Switch`, `RecyclerView`), `RangeInfo`, or stable container index, as Samsung One UI users run varied system locales and Galaxy Store updates to Home Up can shift labels.
3. **API 36+ Node Handling:** Targeting `minSdk = 36`, do not call deprecated `AccessibilityNodeInfo.recycle()`; rely on standard JVM garbage collection and bounded recursive traversal helpers to avoid infinite loops on cyclic view hierarchies.
4. **Timeout, Scroll & Recovery Guarantees:** Enforce a per-step timeout (4 seconds, or 8 for opening Home Up) and a global flow timeout (60 seconds per feature, see D-008 in `DECISIONS.md`). If a target slider is off-screen inside a scrollable container, perform `ACTION_SCROLL_FORWARD` before failing. Block the user's touches during a run and offer a Cancel button (D-010). On timeout or cancellation, abort cleanly, reset state to `Idle`, and surface an actionable error in the UI.
5. **Samsung & Home Up Compatibility Guard:** Gate automation entry points behind explicit checks for Samsung OEM (`Build.MANUFACTURER.equals("samsung", ignoreCase = true)`), One UI 8+ (`ro.build.version.oneui >= 80000`), and `com.samsung.android.app.homestar` installation status.
6. **GitHub Sideload "Restricted Settings" UX:** APKs sideloaded from GitHub Releases trigger Android's Restricted Settings lock on `AccessibilityService`. Provide a two-path onboarding card: (a) **One-tap enable via Shizuku** (parked, see `PARKED.md`), or (b) guided steps: try to turn on the service, then **App Info → ⋮ → Allow restricted settings**, then turn it on. The ⋮ menu only appears after Android has blocked the first attempt (checked on One UI 9).

## Privacy & Security Constraints
- **Zero Network & Zero Data Exfiltration:** Do not declare `android.permission.INTERNET`. HomeDown operates 100% offline. Never log, persist, or transmit `AccessibilityNodeInfo` text, view hierarchies, or window contents in release builds.
- **Transparent In-App Disclosure:** Display a clear in-app explanation of *what* Home Up screens HomeDown automates and *why* `AccessibilityService` is required before prompting the user to enable the service.
- **Safe `ENABLED_ACCESSIBILITY_SERVICES` Mutation:** When enabling the service via Shizuku / `WRITE_SECURE_SETTINGS`, always read the existing colon-separated `enabled_accessibility_services` value and append HomeDown's own component—never overwrite other user-enabled accessibility services. Build the component string at runtime with `ComponentName(context, HomeDownAccessibilityService::class.java).flattenToString()`; never hard-code it (the debug `applicationIdSuffix` changes the package).

## Git & GitHub Workflow
- **Feature Branching Convention:** Never implement new features directly on `main`. Before starting any new feature or enhancement, create and switch to a new branch using the naming convention `dev-<new-feature-name>` in lowercase kebab-case (e.g., `git checkout -b dev-shizuku-auto-enable`, `git checkout -b dev-preset-editor`).
- **Pre-Commit Verification:** Run `./gradlew testDebugUnitTest` and `./gradlew lintDebug` before committing changes to ensure zero compilation or lint regressions.
- **Atomic Commits:** Group related changes into small, focused commits with concise imperative messages (e.g., `feat: add Home Up slider range matcher`, `fix: handle scroll fallback in tuning screen`).
- **Ignored Artifacts:** Never stage or commit signing keystores (`*.jks`, `*.keystore`), `local.properties`, or raw UI hierarchy dumps (`window_dump.xml`).
- **Pull Requests & Releases:** Push feature branches to `origin` (`git push -u origin dev-<new-feature-name>`) and open a Pull Request into `main`. Pushing a version tag (`v*`) on `main` triggers the GitHub Actions CI pipeline to build and sign the release APK.

## Code Conventions
- Prefer small, pure functions for node-tree queries (`(AccessibilityNodeInfo) -> AccessibilityNodeInfo?`) so traversal and matching logic can be unit-tested against mocked node trees.
- Use sealed interfaces for automation states (`Idle`, `LaunchingHomeUp`, `NavigatingToGestureSettings`, `SelectingTuningCategory`, `SelectingTuningMode`, `ApplyingParameters`, `ReturningToApp`, `Completed`, `Failed(reason)`).
- Keep all Home Up package names, activity intents, parameter keys, and view IDs centralized in `automation/OneUiTargets.kt` for fast updates across One UI and Home Up patches.
- Follow standard Kotlin official code style and keep XML layout filenames cleanly prefixed (`activity_`, `fragment_`, `item_`, `view_`).