# Tomo: rewriting the Android app in Kotlin

This file is the brief and the to-do list for rewriting the Tomo mobile app in Kotlin. The current app lives in `mobile/` and is built with Expo / React Native. The new app is native Kotlin with Jetpack Compose and goes in `android-native/`.

Claude reads this file at the start of every session, works through the tasks in order, and ticks each one off as it is finished.

---

## 0. The brief (read this first)

**Goal.** Rebuild Tomo as a native Android app in Kotlin with Jetpack Compose. It must do everything the React Native app in `mobile/` does, look the same, and give the same results. It must also work with the existing desktop backend: same database schema, same sync protocol, same pairing. Nothing in `backend/` or `frontend/` changes.

**Where the truth lives.** When the plan and the code disagree, follow this order:
1. `docs/SYNC_PROTOCOL.md` and `backend/src/main/resources/db/migration/*.sql`: the wire format and the schema. They must match exactly.
2. `mobile/src/domain/*.ts` and the `mobile/test/*.test.ts` files that test them: the business rules. Port each test along with its code.
3. `mobile/src/app/**` and `mobile/src/ui/**`: the screens, their behaviour and their text.
4. `mobile/modules/tomo-alarm` and `mobile/modules/tomo-speech`: Kotlin that already works on real devices. Reuse it rather than rewriting it.
5. `docs/audit-*.md` and `docs/ANDROID_PROGRESS.md`: device bugs that have already been fixed. The new app must not bring them back.

**Working rules.**
- Work through the tasks in order. Don't start a phase until the one before it is done, unless a task says it can run alongside.
- Every task has a **Done when** line. A task is done only when that is true **and** `./gradlew :app:testDebugUnitTest :app:lintDebug` passes. Then change `[ ]` to `[x]`, add the date and the commit's short hash after it, and add one line to the progress log (section 3).
- A task that is partly finished stays `[ ]`. Note what's left in the progress log. Never tick off something that hasn't been checked.
- If you have to change a task (split it, find it doesn't apply, or hit a blocker), edit this file and say why in the log. Don't change it silently.
- **No commits** (the user's instruction, 2026-12-08): work stays uncommitted in the working tree until the user asks for commits. In the done mark, write `uncommitted` where the commit hash would go.
- Port, don't redesign: same features, same text, same edge cases. Write improvements down in section 4 instead of building them.
- Use the stable libraries pinned in `gradle/libs.versions.toml`. Before using an AndroidX API, check its current documentation; don't rely on memory.
- If you're blocked on something only the user can decide, ask once with a recommended answer, then carry on with tasks that don't depend on it.

**Speed tips.**
- Read only the TypeScript files the current task names; this file stands in for the rest of the codebase.
- Port a file together with its test: translate the test first, then make it pass.
- Pure logic in `domain/` has no Android dependencies, so it is fast to port and test with plain JVM tests (no emulator).

---

## 1. Architecture

| Concern | React Native today | Kotlin target |
|---|---|---|
| Language / UI | TypeScript, React 19, RN 0.88 | Kotlin 2.x, Jetpack Compose, Material 3 |
| Navigation | expo-router (`src/app/**`) | Navigation Compose with type-safe routes |
| State | zustand stores, `useQuery` | ViewModel + `StateFlow`; Hilt for dependency injection |
| Database | expo-sqlite (FTS on), migrations copied from the backend | **androidx.sqlite bundled driver + a port of the small `Db` interface** (raw SQL, as today), with the backend's own SQL migrations (P1.3) and FTS5. *Not Room* (changed 2026-12-08): Room keeps its own version in `PRAGMA user_version`, where the app already keeps the schema version (10), and it rejects a schema it didn't create. |
| Preferences | `app_meta` table | stays in `app_meta` (it isn't synced), wrapped in a `PrefsRepository` |
| Secrets | expo-secure-store | Android Keystore + DataStore (encrypted) |
| HTTP / sync | `fetch` | OkHttp + kotlinx.serialization |
| Pairing camera | expo-camera | CameraX + ML Kit barcode scanning |
| App lock | expo-local-authentication | BiometricPrompt |
| Notifications | expo-notifications | NotificationManagerCompat + AlarmManager / WorkManager |
| Audio playback | expo-audio | Media3 ExoPlayer + MediaSessionService |
| Read-aloud | `tomo-speech` module | `TextToSpeech` service (reuse the module's code) |
| Wake alarm | `tomo-alarm` module | move the module's Kotlin in directly; remove the bridge |
| Notes / articles / books / PDF | WebView + bundles in `renderer/` | keep the WebView renderer: reuse the built bundles in `renderer/` as assets |
| Article extraction | Readability in a hidden WebView | same: a hidden WebView runs the built extractor bundle |
| Share intent | expo-share-intent | `ACTION_SEND` intent filter |
| Fonts | expo-google-fonts | bundled `res/font` (Literata, Fraunces, Plus Jakarta Sans, Space Grotesk) |
| Tests | vitest (65 files) | JUnit 5; data tests run on the JVM build of the same bundled SQLite (as `test/nodeDb.ts`); Compose UI tests |

**Modules:** `:app` (screens), `:core:domain` (pure Kotlin), `:core:data` (pure Kotlin: `Db`, migrations, repositories), `:core:sync`, `:feature:alarm`, `:feature:reader` (WebView hosts).

Package: keep **`com.mylearn.tracker`**, so the new app installs as an update over the old one. Before release, check that the old app's database and secrets carry over (P9.3).

---

## 2. Tasks

### Phase 0: Project setup
- [x] **P0.1** Create the Gradle project in `android-native/`: version catalog, the modules listed above, minSdk 35 (Android 15+, the user's choice; was 24) and targetSdk matching `mobile/android`, the `com.mylearn.tracker` package, and a debug build that installs. *Done when:* `./gradlew assembleDebug` succeeds and an empty Compose screen opens on a device. — done 2026-12-08, uncommitted (no branch created, because of the no-commit rule)
- [x] **P0.2** Port the release signing from `mobile/plugins/withReleaseSigning.js` and `mobile/docs/RELEASE_SIGNING.md`, and port the launcher icons and splash screen. *Done when:* the release APK is signed with the same key as the current app. — done 2026-12-08, uncommitted
- [x] **P0.3** Set up CI and local checks: ktlint or detekt, Android lint, unit tests, and a `scripts/` equivalent of `build-install-arm64.ps1`. *Done when:* one command builds, tests and installs. — done 2026-12-08, uncommitted (`android-native/build-install.ps1`; the repo has no CI, so `-NoInstall` is the CI command for when one is added)

### Phase 1: Data layer
- [x] **P1.1** Port `mobile/src/db/types.ts` (the `Db` interface, transaction queue) onto androidx.sqlite: `core/data/.../db/Db.kt, DriverDb.kt, SqlScript.kt`, opened by `app/.../db/AppDatabase.kt` at expo-sqlite's path `filesDir/SQLite/learning-tracker.db`. (`domain/types.ts` moves to P2.1.) *Done when:* the schema on a device is identical to the backend migrations' schema. — done 2026-12-08, uncommitted
- [x] **P1.2** Port `migrate.ts` and `fingerprint.ts`: run the backend's `V*.sql` files in order and keep the same schema fingerprint. *Done when:* the cases in `test/migrate.test.ts` pass in Kotlin. — done 2026-12-08, uncommitted
- [x] **P1.3** Add a Gradle task that copies `backend/.../db/migration/*.sql` into assets, replacing `gen-migrations.mjs`, and fails if the version numbers have gaps. — done 2026-12-08, uncommitted (`generateMigrations` in `core/data/build.gradle.kts`: Java resources plus `index.txt`)
- [x] **P1.4** Port `PrefsRepository` (`state/prefs.ts`, `PrefsLoader.tsx`). *Done when:* `test/prefs.test.ts` passes. — done 2026-12-08, uncommitted (`core/data/.../prefs/`; PrefsLoader's theme handling moves to P5.1)
- [x] **P1.5** Port the snapshot, backup and restore code (`domain/snapshot*.ts`; the database swap from `expoDb.ts`). *Done when:* `restoreAppDb.test.ts`, `snapshot.test.ts` and `snapshotRestore.test.ts` pass. — done 2026-12-08, uncommitted. The Android file parts of `platform/snapshot*.ts` (create, share, save to a folder via SAF, restore at start-up) and the check that a backup made by the RN app restores moved to **P6.6**, where the screen that drives them is built.

### Phase 2: Domain logic (pure Kotlin, JVM tests; can run alongside Phase 1)
Port each file in `mobile/src/domain/` together with its test. Tick off each group when all of its tests pass.
- [x] **P2.1** Basics: `dates, text, hash, base64, regions, types, tempFiles` — done 2026-12-08, uncommitted
- [x] **P2.2** Plans and tree: `tree, visibleRows, planName, planPath, planTags, planEstimate, progress, pace, libraryList, search` — done 2026-12-08, uncommitted (LibraryList tests are ported with P2.5)
- [x] **P2.3** Learning: `flashcards, highlights, readingTime, readingInfo, readQueue, shortRead, today, weeklyReview, yearTrend, rangeCharts, gamification, celebrate` — done 2026-12-08, uncommitted (DB-backed cases come with P3)
- [x] **P2.4** Reminders and alarm: `dailyReminder, backupReminder, wakeAlarm, appLock` — done 2026-12-08, uncommitted (storage cases come with P3)
- [x] **P2.5** Media and books: `audio, audioChapters, speechText, bookFormat, bookMarks, bookSafety, pdfLayout` — done 2026-12-08, uncommitted (pdfLayout has no TS test; tested when the PDF reader is ported)
- [x] **P2.6** Import and export: `importParser, spreadsheet` (+ `data/importer.ts`, `data/exportCsv.ts`, `data/sampleCsv.ts`) — done 2026-12-08, uncommitted
- [x] **P2.7** Parity check: port `test/parity.test.ts`, `rules.test.ts`, `qaFixes.test.ts` and `smallBugs.test.ts`. *Done when:* all of them pass. — done 2026-12-08, uncommitted; the isRealDay case of qaFixes comes with sync/apply (P4.2)

### Phase 3: Repositories (`mobile/src/data/*.ts` → `:core:data`)
- [x] **P3.1** `plans, items, structure, tree, itemDetail, notes, extras` (+ their tests) — done 2026-12-08, uncommitted
- [x] **P3.2** `reviews, flashcards, quickCards, highlights, reading, readingSpeed, readingTime, stats, today, weeklyReview, yearTrend, planEstimate` — done 2026-12-08, uncommitted; readingTime (file + timer) moves to P7 with the reader; weeklyReview takes the minutes map as input
- [x] **P3.3** `books, savedArticles, articleQueue, libraryView, search` (FTS), `shortRead` — done 2026-12-08, uncommitted; processing the article queue (processQueue) moves to P7.3 with capture
- [x] **P3.4** `dailyReminder, backupReminder, wakeAlarm, audioPlayer` (state only) — done 2026-12-08, uncommitted; notification scheduling and the ringing stay in P8, the Media3 player in P7.5

### Phase 4: Sync and pairing
- [x] **P4.1** Port the wire types in `sync/protocol.ts` to kotlinx.serialization. *Done when:* JSON produced by the RN tests' fixtures round-trips exactly. — done 2026-12-08, uncommitted
- [x] **P4.2** Port `sync/client, batching, apply, force, snapshots, phoneName`. *Done when:* `planSend`, `noteReadSync` and the sync tests pass against a fake server. — done 2026-12-08, uncommitted
- [ ] **P4.3** Pairing screen (`app/pair.tsx`): CameraX QR scanning, with tokens stored in Keystore. *Done when:* the phone pairs with the real desktop backend.
- [ ] **P4.4** Sync screen and banner (`app/sync.tsx`, `ui/SyncBanner.tsx`, `useSync.ts`). *Done when:* the e2e scenario in `test/e2e/sync.e2e.test.ts` passes against a backend started with docker-compose.

### Phase 5: Design system and app shell
- [x] **P5.1** Theme: port `ui/palette.ts` and `ui/theme.ts`, meaning the 5 designs (classic, aurora, sage, playful, editorial), 5 accents, light/dark, `space`/`radius`/`type` tokens, and fonts. *Done when:* `palette.test.ts` passes and a preview screen shows every design and accent. — done 2026-12-08, uncommitted
- [x] **P5.2** Shared components: `ui/components.tsx, Fancy, Gradient, ProgressRing, ActionSheet, SwipeRow, DatePickerSheet, PaceBadge, PlanCover`. — done 2026-12-08, uncommitted
- [ ] **P5.3** App shell: the Navigation graph that matches the routes in `app/_layout.tsx` (including modal and fade transitions), `BottomNav`, the 7 tabs, and the overlays (MiniPlayer, ReadQueueBar, PomodoroBar, Celebrations).
- [ ] **P5.4** App lock gate (`ui/AppLock*.tsx`, `platform/appLock.ts`) with BiometricPrompt. *Done when:* `appLock.test.ts` passes and the app locks again after the timeout.

### Phase 6: Screens (each is done when it matches the RN screen side by side, in light and dark)
- [ ] **P6.1** Home: `(tabs)/index.tsx` with the 4 home variants in `ui/homes/*`, `dashboard.tsx`, `HomeNudges`, `ContinueBookCard`
- [ ] **P6.2** Plans: `(tabs)/plans.tsx, plan/[id], plan-form, plan-delete/[id], move/[id], PlanPath, knowledge-map` (+ `KnowledgeMap.tsx`)
- [ ] **P6.3** Items: `item/[id], item-form, itemActions, itemTools, highlightsUi`
- [ ] **P6.4** Cards and review: `(tabs)/cards.tsx`, `weekly-review.tsx`, `WeekCharts, RangeBars, YearTrendChart` (drawn with Compose Canvas)
- [ ] **P6.5** Short read and saved: `(tabs)/short-read.tsx, (tabs)/saved.tsx, SearchHitRow`
- [ ] **P6.6** Profile and settings: `(tabs)/profile.tsx, settings.tsx`, the reading prefs, and `AppLockSettings`. Also the platform half of snapshots (`platform/snapshot.ts`, `snapshotFs.ts`: a real `RestoreFs` on `filesDir`, create/share/save to a folder, `recoverInterruptedRestore` at start-up) and the phone-backup restore. *Done when (extra):* a snapshot made by the RN app restores in the Kotlin app.
- [ ] **P6.7** Import and export: `import.tsx` (document picker via SAF), CSV export, and sharing

### Phase 7: Readers and media
- [ ] **P7.1** WebView host: load the built `renderer/` bundles (`main.ts`, `note.css`, mermaid) from assets and add the JS ↔ Kotlin bridge. *Done when:* `note/[id]` renders markdown and mermaid the same as RN. **Decision 2026-12-08:** notes stay on this WebView renderer (parity with the desktop; mermaid has no native renderer).
- [ ] **P7.2** Article reader `read/[id]` with `readingChrome`, highlights, reading speed and progress.
- [ ] **P7.3** Article capture: the share intent (`share.tsx`, `ShareIntentHandler`), the hidden extractor WebView (`ArticleExtractorHost`, `article/*`), the queue, the size limits in `limits.ts`, and saved images. *Done when:* the `articleCapture`, `articleMarkdown` and `articleUrl` tests pass, using `test/article-fixtures`. **Decision 2026-12-08:** extract natively with Readability4J + jsoup instead of the hidden extractor WebView; re-check every `test/article-fixtures` case.
- [ ] **P7.4** Book reader `book/[id]`: the foliate bundle, `pdf-scroll.js`, pages vs. scrolling, margins, justification, and the clock/battery footer. *Done when:* EPUB and PDF open and the reading position is restored. **Decision 2026-12-08:** use the native Readium Kotlin toolkit for EPUB (and its PDF support, or PdfRenderer) instead of the foliate WebView; keep reading positions compatible with saved RN positions.
- [ ] **P7.5** Audio `audio/[id]`: Media3 player, chapters, MiniPlayer, and background playback with a media notification.
- [ ] **P7.6** Read-aloud: move the `TomoSpeechModule.kt` logic into a TTS service with a queue (`readAloudQueue.test.ts`), voice and speed prefs, and `ReadQueueBar`.
- [ ] **P7.7** Audio focus: a single `AudioFocusManager` shared by the player, TTS and the alarm (`platform/audioFocus.ts`). *Done when:* each of these keeps or pauses as the RN app does: alarm over audio, TTS over audio, and a phone call interrupting each.

### Phase 8: System features
- [ ] **P8.1** Wake alarm: move `AlarmReceiver, AlarmRingService, AlarmScheduler, AlarmStore, BootReceiver` and the manifest entries into `:feature:alarm`. Delete `TomoAlarmModule`/`Package` (the Expo bridge).
- [ ] **P8.2** Alarm screens: `alarm.tsx` (settings, choosing a plan) and `wake-alarm.tsx` (full screen, back disabled, stopped only by reading). *Done when:* the cases in `docs/audit-alarm-tests-2026-12-08.md` pass on a real device, including reboot, Doze and the lock screen.
- [ ] **P8.3** Uninstall protection: `TomoAdminReceiver` and the device-admin flow (from commit 817d78b).
- [ ] **P8.4** Daily reminder and backup reminder notifications (`useDailyReminder`, `backupReminder`), with the `daily-short-read` channel and colour `#167C69`.
- [ ] **P8.5** Pomodoro (`state/pomodoro.ts`, `PomodoroBar`), haptics, keep-awake, orientation (phones portrait, tablets rotate), and clearing the cache (`platform/cacheCleanup.ts`).

### Phase 9: Testing and release
- [ ] **P9.1** Every one of the 65 vitest files has a Kotlin counterpart that passes. Keep a table of them in section 5.
- [ ] **P9.2** Compose UI smoke tests: every route opens without crashing, with seeded data.
- [ ] **P9.3** Upgrade in place: install the RN build, add data and pair, then install the Kotlin build over it. *Done when:* the data, pairing, alarm, prefs and app lock all survive.
- [ ] **P9.4** Performance: cold start under the RN app's time, and the alarm screen visible in under 1 s after it fires.
- [ ] **P9.5** Release checklist: version code above the RN app's, a signed release APK, and `docs/ANDROID_PROGRESS.md` updated. Ask the user before removing or archiving `mobile/`.

---

## 3. Progress log
One line per session or task: `YYYY-MM-DD · task · commit · note / what's left`.

- 2026-12-08 · plan written · — · not started
- 2026-12-08 · P0.1 · uncommitted · AGP 9.5.3 (built-in Kotlin), Kotlin 2.5.0, Gradle 9.9.3, Compose BOM 2026.12.00. Installed SDK platform 37.2 (Compose 1.13 needs compileSdk ≥ 37.1). Debug builds use the id `com.mylearn.tracker.kt` ("Tomo (Kotlin)") so they install beside the working RN app; release keeps `com.mylearn.tracker`. Gradle's build cache is off (Windows AccessDenied when moving cache entries). Installed on the phone: the activity resumes with no crash. The phone was locked, so the screen wasn't checked visually. Lint: 0 errors; warnings remain for OldTargetApi (targetSdk 36 is deliberate) and MissingApplicationIcon (fixed in P0.2). A DataExtractionRules warning still shows despite tools:ignore (stale report?), to recheck in P0.2.
- 2026-12-08 · P0.2 · uncommitted · The installed RN app is signed with `mobile/android/app/debug.keystore` (SHA-256 `fac61745…033b9c`), because no keystore.properties exists. That key is copied to `android-native/app/debug.keystore`, and release falls back to it unless `android-native/keystore.properties` / `TOMO_KEYSTORE_PROPERTIES` is set. The release APK's certificate matches the installed app's. The release build was NOT installed: it would replace the working app. Icons, round icons and splash logos are copied; the night splash logos were byte-identical, so dropped; core-splashscreen 1.2.0. The earlier DataExtractionRules warning was a stale report. Remaining lint warnings: OldTargetApi (deliberate), MonochromeLauncherIcon (see section 4), notification colour unused until P8.4.
- 2026-12-08 · P0.3 · uncommitted · ktlint 1.8.0 via the Gradle plugin 15.0.0 on every module (`.editorconfig`: android_studio style, Composable naming allowed). `build-install.ps1` runs ktlint, tests, lint, build, install and open; it refuses to install a release build without `-ReplaceInstalledApp`. Reinstalled `com.mylearn.tracker.kt` once: the first placeholder had the default debug key. It is my own placeholder with no user data; `com.mylearn.tracker` was not touched.
- 2026-12-08 · P1.1–P1.3 · uncommitted · Replaced Room with a port of the `Db` interface on androidx.sqlite 2.7.1 (reason in section 1); `:core:data` became a plain Kotlin module so its tests run on the JVM (the bundled SQLite works on Windows, with FTS5). `SqlScript` splits migration scripts into statements (keeping trigger bodies and comments whole). 15 data tests pass, including all of migrate.test.ts plus fingerprint, FTS and nested transactions. On the phone (debug app, fresh database): user_version 10, and all 72 schema objects are identical to Python running the backend's migrations, down to the SQL text (the first version dropped comments; fixed). Not yet tested: opening the RN app's real database. That needs the release build to replace the RN app, so it is P9.3. A temporary database status line is on the placeholder screen.
- 2026-12-08 · P1.4 · uncommitted · `Prefs` data class with enums whose `wire` text equals what the RN app stored; `PrefKeys.load/save` and a `PrefsStore` (StateFlow) replace the zustand store. Numbers are saved as JS `String(n)` would write them (`30`, not `30.0`). 6 tests: the 3 from prefs.test.ts plus reading RN-stored values, voice validation and the store. Next: P1.5 (snapshot / backup / restore).
- 2026-12-08 · P1.5 · uncommitted · `domain/snapshot/Snapshot.kt` (same byte format: big-endian u32 / f64 like DataView) and `SnapshotRestore.kt` (runRestore, recoverRestore, verifySnapshot, ThrottledProgress). `data/db/DatabaseFile.kt` holds the open connection and `restoreFrom` (the restoreAppDb swap), tested on real files: 5 tests, plus 24 snapshot/restore tests including the 60 crash points. Platform half moved to P6.6.
- 2026-12-08 · decision · — · **The app requires Android 15+ (minSdk 35)**, the user's decision (first 12+, then changed to 15+ the same day). targetSdk stays 36. Phones below Android 15 can no longer update from the RN app. Java APIs up to API 35 are available in the plain Kotlin modules (String.strip and readNBytes are fine now); `lint { checkDependencies = true }` in `:app` checks those modules against minSdk.
- 2026-12-08 · P2.1–P2.2 · uncommitted · `Dates, Text, Codec (SHA-256 synchronous via MessageDigest), Types, Progresses, Trees, PlanTag, Pace, Regions, PlanView (VisibleRows, PlanNames, PlanPath, PlanEstimate, SearchText), LibraryList, TempFiles`. 63 tests in BasicsTest and PlanViewTest. The DB-backed cases of pace and planEstimate come with P3. **Parallel work:** at the user's request, three agents now port P2.3, P2.4+P2.5, and P2.6+P4.1, each in its own copy of the project under the scratchpad, copying back only new files.
- 2026-12-08 · build speed · uncommitted · Profiled with `--profile`. `ktlintFormat` is never up to date and reformatted all 16 source sets (~47 s per loop), so the loop now uses `ktlintCheck` and formats only a failing source set. JUnit classes run in parallel; lint skips test sources; daemon heaps are larger with ParallelGC. A one-line code change: about 47 s → 22.6 s with lint, about 10 s without. The build cache still fails (Defender locks entries), so it stays off; README "Faster builds" has the admin exclusion to fix it.
- 2026-12-08 · P2.3–P2.6, P4.1, P5.1 · uncommitted · Merged the agents' work: learning rules (P2.3, 72 tests), media and reminders (P2.4/P2.5: 8 files, which I finished after that agent stopped at the usage limit; tests: AudioTest, WakeAlarmTest, RemindersMediaTest, 31 in total), import parser and spreadsheet (P2.6 pure part, 13 tests), and the sync protocol (P4.1, with :core:sync now a JVM module, 6 tests). P5.1: Palette, Designs, Theme (TomoTheme, Tomo.colors/design/type) and 5 bundled fonts (PaletteTest, 4 tests). P5.2 started: Components.kt, and Ionicons bundled as a font with a generated glyph map. 208 tests in total, all green. From now on no agents: at the user's request I work alone.
- 2026-12-08 · P3.1 · uncommitted · `:core:data` repositories in `data/repo`: Items (rows, tree, extras, completion, ancestors), Plans, Reviews, Notes (with card sync and [[links]]), Structure, Extras, ItemDetail. They are synchronous; the UI calls them off the main thread. Tests: StructureTest (13) and PlanQueriesTest (4, with a Fixtures helper). 43 tests in :core:data, all green.
- 2026-12-08 · P3.2 (+ shortRead from P3.3) · uncommitted · Cards (flashcard study, retire, batch, banked levels), QuickCards, NoteHighlights, Reading (nav, last read, progress, peek, wpm), ShortReads (picks, read markers, readsByDay, wake read), Stats (load, yearActivity, yearTrendDays, today, homeCounts, weeklyReview, planEstimate). LearningTest has 14 tests; :core:data has 57 tests, all green.
- 2026-12-08 · P3.3 · uncommitted · SavedArticles (plan, save, duplicates, folders, flags, search, thumbnails), ArticleQueueStore, Search (FTS + tag), and phone-only file stores in `data/files`: BookLibrary (keeps each raw record so unknown fields survive; atomic writes), LibraryViewStore, ReadingTimeStore. New pure `domain/article`: Urls (OkHttp HttpUrl as the WHATWG-like parser; OkHttp 5.5.1 added to the catalog), ArticleNote, ArticleMarkdown escaping helpers, ArticleQueue. Tests: SavedArticlesTest 9, BookLibraryTest 3, ArticleUrlTest 7, ArticleQueueTest 2. domain 212 / data 69 tests, all green.
- 2026-12-08 · P3.4 · uncommitted · DailyReminders, BackupReminders, WakeAlarms (settings, outcomes, plan choices, morning plans) in repo/Reminders.kt; AudioState + AudioPrefsStore (audio-prefs.json) in data/files. RemindersTest 5. data 74 tests, all green.
- 2026-12-08 · P2.6 (data half) · uncommitted · Importer (preview, confirm: new / existing / all sheets, edited-export and re-import checks, one transaction), CsvExport (desktop format, BOM, slug), SampleCsv (notes and LLM prompt generated verbatim from the TS). ImportExportTest 7, including the sample CSV importing with its 4 cards. data 81 tests, all green.
- 2026-12-08 · P2.7 · uncommitted · parity.test.ts was already ported (FlashcardsTest, against the backend fixture). RulesTest (20): all of rules.test.ts plus the database cases of qaFixes and smallBugs. QaFixesTest (4): their pure cases. All passed on the first run. domain 216 / data 101 tests.
- 2026-12-08 · P4.2 · uncommitted · `:core:sync`: Apply (with isRealDay), Snapshots, Force, Batching, phoneName, SyncClient (pair, rebuild, unpair, one-plan sync, pages, deferred children, plan copies and acks, coalesced concurrent syncs) and OkHttpTransport. The transport is a blocking `Transport` interface that exchanges JSON text, so tests use a scripted fake desktop. SyncClientTest 20 and SyncFeaturesTest 19 (planSend, noteReadSync, syncPlanRename, syncBatching, syncPlanOnly, syncTransport against a local HttpServer, and the isRealDay case of qaFixes). All 45 sync tests passed on the first run.
- 2026-12-08 · P5.3 (started) · uncommitted · `AppGraph` (database, prefs, one database thread, a change counter for reloads), `ui/nav`: Screen/Routes (every RN route, with push / fade / modal transitions), Navigator via LocalNavigator, StackHeader, BottomNav (bar / floating / pill / line, sync-failed dot, hidden on reading and settings-like screens and while typing), AppShell (NavHost). MainActivity keeps the splash until the database and prefs are ready; the temporary DatabaseStatus line is gone. Screens show a placeholder until phase 6. The first device run crashed: Android's ICU regex rejects a bare `}` (the JVM accepts it), so `\{(\w+)\}` is escaped now, and the `]]` in Notes.LINK too. Then it crashed on a missing icon: the glyph map holds only the icons in use, and the fallback `help-circle-outline` wasn't one of them. Added it plus `construct-outline`; `Icon` no longer throws on an unknown name; IconNamesTest checks every icon name in the code against the map. Checked on the phone: Home opens, and the Plans tab switches with its header and highlight. Lesson: escape `}` and `]` in every regex that runs on Android.
- 2026-12-08 · P5.1–P5.2 · uncommitted · Design preview screen (every design in light and dark with each accent: cards, plan cover, priority, progress, chips, buttons, ring), reached from Profile until Settings exists; checked on the phone. Components: Fancy.kt (shade, gradient, GradientTile, ProgressRing, pressScale, FadeIn honouring reduced motion, designShadow, PlanCover, ArticleCover, coverFor/hashOf/initials, PaceBadge) and Sheets.kt (ActionSheet and DatePickerSheet on ModalBottomSheet, SwipeRow, monthCells). hashOf returns a Long: Kotlin's abs(Int.MIN_VALUE) stays negative where JS gives 2^31 ("polygenelubricants" is the test). Tests: FancyTest 4, SheetsTest 1; IconNamesTest also checks icons passed to SheetAction, SwipeSide, NavArrow, PaceLook and the cover icons. App tests: 10, all green.
- 2026-12-08 · P6.2 (started) · uncommitted · Plans tab (overall ring, tidy-names card, search with topic and note hits a moment after typing stops, Active/Archived/All, plan rows with cover, progress and pace, pull to sync or reload, empty states). App plumbing: `state/QueryState.kt` (rememberQuery: loads on the database thread, reloads on key change, after any write, and on demand), `SyncController` (useSync), `Alerts` + `AlertHost` (Alert.alert), SyncBanner, SearchHitRow. Debug builds get a "Load sample plan" button on the Profile placeholder (imports SampleCsv). Checked on the phone: the sample plan lists, and searching "bean" finds three topics with the word highlighted. Device helper: scratchpad `phone.py` (tap by text through uiautomator, screenshots via exec-out cat).
- 2026-12-08 · P6.2/P6.3/P7.1 (progress) · uncommitted · Plan screen (`PlanScreen.kt`: cover, facts, reading-time estimate, pace, table of contents with chapter numbers, expand/collapse kept per plan in `state/Expanded`, hide done, priorities only when mixed, Continue button, row and plan menus with Short Read / morning / archive / CSV export / sync this plan / send to computer) and Playful's path (`PlanPathView.kt`, Canvas path, star rings, level sheet). `ItemActions.kt`, topic screen (`ItemScreen.kt`) with `ItemTools.kt` (confidence, time + undo, focus timer start, tags, links), `Forms.kt` (item form, plan form with date sheet and month chips, move, delete plan). `state/Pomodoro.kt` (same app_meta JSON as RN; the bar comes with the overlays). `platform/Share.kt` + a FileProvider (cache/share). **Note renderer:** `feature/reader/NoteView.kt` hosts the RN-built `note-viewer.html` in a WebView; the page's `window.ReactNativeWebView.postMessage` is a `@JavascriptInterface`, so the bundles are used unchanged; `copyRenderer` packages `mobile/assets/renderer/*.html` as assets (keep rule for the interface in proguard-rules). Found on the way: a `/*` inside a KDoc in a `.gradle.kts` opens a nested comment that silently swallows the rest of the script. Checked on the phone: tick, item form (add, edit), delete with confirmation, plan form, move, CSV share sheet, topic screen with the note rendered by the desktop renderer, confidence, time log + undo, tags. Still open: knowledge-map (P6.2), highlightsUi (P6.3, with the reader), mermaid check (P7.1), Playful path not yet seen on the phone (needs Settings to switch design).

## Environment (for later sessions)
- Build: `cd android-native && ./gradlew assembleDebug test :app:lintDebug`
- Install: `adb install -r app/build/outputs/apk/debug/app-debug.apk` (installs as `com.mylearn.tracker.kt`). **Never uninstall `com.mylearn.tracker`**: that is the user's working app and its data.
- JAVA_HOME = JDK 17 (Temurin). SDK at `%LOCALAPPDATA%\Android\Sdk`, path in `android-native/local.properties` (gitignored).

## 4. Ideas for after the rewrite (don't build during the port)
- A monochrome layer for the adaptive icon (themed icons on Android 13+; Android 16 QPR2 tints the colour icon without one).
- Raise targetSdk from 36 to 37 once the port is stable (it changes runtime behaviour, so not during the port).
- A real release key (RELEASE_SIGNING.md). Switching keys forces an uninstall, so back up first.

## 5. Test parity table (filled in during P9.1)
| vitest file | Kotlin test | status |
|---|---|---|
