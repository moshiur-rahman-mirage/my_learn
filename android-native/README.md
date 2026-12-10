# Tomo: native Android app (Kotlin + Jetpack Compose)

This is the Kotlin rewrite of the Expo / React Native app in `../mobile`. The plan and progress are in [`../docs/KOTLIN_REWRITE_PLAN.md`](../docs/KOTLIN_REWRITE_PLAN.md).

## Build

Requires JDK 17+ and the Android SDK with platform 37.2. Gradle comes from the wrapper.

```powershell
.\build-install.ps1               # ktlint + unit tests + lint + debug build + install + open
.\build-install.ps1 -SkipChecks   # build and install only
.\build-install.ps1 -NoInstall    # checks and build only (CI)
.\gradlew ktlintFormat            # fix code style
```

Debug builds install as **`com.mylearn.tracker.kt`** ("Tomo (Kotlin)"), next to the working React Native app. Release builds use `com.mylearn.tracker` and are signed with the same key as the installed app, so installing one **replaces** that app. The script refuses to install a release build unless you pass `-ReplaceInstalledApp`.

## Modules

| Module | Contents |
|---|---|
| `:app` | Activity, navigation, screens |
| `:core:domain` | Business rules: plain Kotlin, tested on the JVM |
| `:core:data` | Room database, repositories, preferences |
| `:core:sync` | Sync with the desktop backend, pairing |
| `:feature:alarm` | Wake-up alarm, uninstall protection |
| `:feature:reader` | WebView hosts for notes, articles, books |

## Faster builds

Already set: parallel module builds, the configuration cache, JUnit test classes run in parallel
(root `build.gradle.kts`), larger Gradle/Kotlin daemon heaps with ParallelGC (`gradle.properties`),
and lint skips test sources (`app/build.gradle.kts`).

- **Don't run `ktlintFormat` on everything.** It is never up to date, so it reformats every source set
  of every module (~20 s each). Run `ktlintCheck` (incremental: only changed source sets), and when it
  fails fix just that one, e.g. `./gradlew :core:domain:ktlintMainSourceSetFormat`.
- **Inner loop:** `./gradlew ktlintCheck test assembleDebug` (~10 s after a one-file change).
  Add `lintDebug` (~15 s) at milestones and before installing; `build-install.ps1` always runs it.
- **Build cache is off.** On this PC Windows Defender locks new cache entries while Gradle renames
  them (`AccessDeniedException ... .part -> ...`), in `~/.gradle` and in the project alike.
  Excluding the build folders from real-time scanning fixes that and speeds up every build
  (Gradle's own Windows advice). In an **administrator** PowerShell:

      Add-MpPreference -ExclusionPath "C:\mylearn", "$env:USERPROFILE\.gradle", "$env:USERPROFILE\.android"

  Then set `org.gradle.caching=true` in `gradle.properties`. Trade-off: files in those folders are no
  longer scanned when written.

## Quick test installs

`./gradlew :app:assembleRelease -Ptomo.fast` skips R8 (code and resource shrinking) for a much quicker build. Use it to try a change on the
phone; the final release build must be made without the flag.
