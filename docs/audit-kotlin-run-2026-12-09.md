# Audit prompt library run: Kotlin app (Tomo, `com.mylearn.tracker.kt`), 2026-12-09

Source: `mobile_application_audit_prompts.md`, one prompt at a time in the file's recommended order. Target: the
Kotlin/Compose rewrite in `android-native/`. Each finding is fixed in the same pass unless marked open.
Marks: **[P]** reproduced on the device or by a test; **[S]** seen in a screenshot; **[C]** read in code, not run.
Fixes are installed and re-checked in one batch at the end of each prompt (user asked to install later).

## Prompt 2: Functional QA

| ID | Sev | Mark | Screen | Finding | Fix |
|---|---|---|---|---|---|
| FQ-1 | Low | [S] | New plan, any text field | Android autofill offered the account holder's own name ("Moshiur Rahman") as a suggestion on the Name field of a new plan. | `importantForAutofill = NO_EXCLUDE_DESCENDANTS` on the window in `MainActivity`. |
| FQ-2 | Med | [C] | Wake-up screen, Emergency exit | After typing the full sentence, "Stop the alarm for today" was hidden behind the keyboard (reported by the user). | Dialog scrolls and makes room for the keyboard; the keyboard closes when the sentence matches. |
| FQ-3 | Med | [P] | Delete plan, any text field with a name-like label | The autofill strip replaced typed letters with the account holder's name ("Moshiur Rahmanst plan"), so the plan name to confirm a delete could not be typed. Same cause as FQ-1; seen again after the fix was installed: the exact name now types cleanly and the plan was deleted. | Autofill off (see FQ-1). |
| FQ-4 | Low | [S] | Plan, empty | "This plan is empty" gave no next step. | Added "Tap Add to write the first chapter, or import a roadmap from Plans." |
| FQ-5 | Low | [P] | Save article | An address that did not answer (a router at 192.168.0.1) showed "No internet connection" although the phone was online. | Wording: "Could not reach the site. Check your connection and the link." |
| FQ-6 | Low | [S] | Flashcards | A question with inline code showed its backticks literally ("`@api.ondelete(at_uninstall=False)`?"), while answers render Markdown. (The RN app did the same.) | Questions show `code` in a code font without the backticks (checked on the device); the screen-reader label drops the backticks too. |

Checked and fine (device): every route opens without a crash (24 routes incl. unknown plan/item/book ids, which show their "gone/not found" states); new plan with only spaces keeps Create disabled; create plan, add topics, mark done and undone (six rapid taps end at the right state), delete with the typed name; Plans search finds topics and notes with a highlighted snippet and says when no plan matches; a private-network link is allowed when typed by the user.
Note: after launching `pair`, the phone's security app (Bitdefender) showed "Malicious behavior detected: Tomo (Kotlin)". Not reproduced; most likely a heuristic hit on the freshly installed debug build. Untested whether the release build is flagged.

## Prompt 4: Security

| ID | Sev | Mark | Area | Finding | Fix |
|---|---|---|---|---|---|
| SE-1 | Med | [C] | Manifest | `AlarmBootReceiver` and `BootReceiver` were exported, so any app could send them a fake "time changed" / "boot completed" intent. With a morning session open that made the wake-up alarm ring again within a minute and cleared its "ringing" flag. | Both are `exported="false"`; the system still delivers its own broadcasts. A real reboot was not run on the device, so the re-booking after reboot is still to be confirmed. |
| SE-2 | Low | [C] open | Network | `usesCleartextTraffic="true"` for the whole app. Needed: the desktop pairs over plain HTTP on the LAN (an IP address cannot be listed in a network-security config), and the pairing token travels unencrypted on that network. | Left as is; same as the RN app. Possible later: HTTPS on the desktop. |
| SE-3 | Low | [C] open | Data at rest | The sync token is stored in `app_meta` (plain, in the app's private database); `allowBackup` is off and the backup rules exclude everything. | Left as is (plan section 1, Secrets). |
| SE-4 | Low | [C] open | Note viewer | Notes are sanitised (DOMPurify) and navigation is blocked, but a synced note may still contain a remote `<img>`, which the WebView loads (a tracking pixel). | Left: the desktop shows such images too. |

Checked and fine (code): the JS bridge only accepts the viewer's own messages and opens only http(s)/mailto links; the FileProvider exposes only `cache/share`; no logging of tokens or note text; the share intent takes plain text only; the device-admin receiver is protected by `BIND_DEVICE_ADMIN`.

## Prompt 5 (order in the file): Accessibility

Method: `uiautomator dump` of 10 screens (Home, Plan, Topic, Settings, Morning alarm, Saved, Library, Profile, Sync, Flashcards) on the device, checking every clickable node for a spoken label (its own or a child's) and for a touch target of at least 48 dp. No TalkBack session was run.

| ID | Sev | Mark | Screen | Finding | Fix |
|---|---|---|---|---|---|
| AC-1 | Low | [P] open | Home (Editorial design), "See all" | Touch target 48 × 42 dp (118 px high). | Open: raising it moves the heading row; to do with the Home heading spacing. |
| AC-2 | Low | [P] | Flashcards | The screen-reader label of an unanswered card read the question's backticks aloud ("backtick super..."). | Backticks are dropped from the label (see FQ-6). |

Result: no clickable element without a spoken label on the 10 screens; all other targets are 48 dp or more (rows cut off by the screen edge or the tab bar were ignored).

## Prompt 6 (order in the file): Reliability (partial)

Checked and fine on the device: the app killed in the background (`am kill`) and reopened from recents returns to the same Topic screen; triple-tapping "Continue reading" opens one reader and a single Back returns to Home; the wake-up alarm gives up after 6 rings and ends the morning (ring 6 then no more); a re-ring after the app was swiped away came back with the reading time kept.
Not run: airplane mode / Wi-Fi off (it would cut the wireless adb link), low storage, a phone call during a ring, reboot, Doze.

## Status

Prompts run so far: 2 Functional QA (6 fixed), 4 Security (1 fixed, 3 open by design), Accessibility (1 fixed, 1 open), Reliability (partial, no defects). UI/UX was only started (Home, Library and Plans reviewed, nothing worth fixing beyond parity). Still to run: UI/UX in full, Performance, Network, Data, Compatibility, Localization, Content, Product, Master.

## Prompt 3: Performance

Device: the test phone (Android, wireless adb), debug build, screen on, real data (78 MB database, 24 plans, largest plan 457 topics). Methods: `am start -W`, `dumpsys gfxinfo`, `dumpsys meminfo`, `top`, `dumpsys batterystats`, and timed queries on a copy of the database on the PC (so those times are PC times, not phone times).

| ID | Sev | Mark | Area | Measured | Verdict |
|---|---|---|---|---|---|
| PF-1 | Info | [C] | Startup | Cold start 1084 / 1077 / 1103 ms (3 runs, force-stopped first). Hot resume 82-86 ms; one warm run 907 ms. | Acceptable for a debug build (no R8, no baseline profile). A release build with a baseline profile is expected to be faster; not measured. |
| PF-2 | Low | [C] open | Scrolling | Largest plan (457 topics), 16 fast swipes: 1684 frames, 44 janky (2.6%), median 6 ms, 90th 32 ms, 99th 69 ms, 0 slow bitmap uploads. | Mostly fine; the slow tail is a debug-build cost (Compose without R8). Re-measure on a release build before changing code. |
| PF-3 | Info | [C] | Memory | Total PSS 251 MB (Java heap 16 MB, native 38 MB, graphics 96 MB); 1 activity, 9 views, 0 WebViews when idle. | No leak seen after the route smoke test; the graphics share is the cover images. Not run: a long session or leak-canary. |
| PF-4 | Info | [C] | Size | APK 119 MB (debug, unminified, includes the bundled web renderer and PDF/EPUB engines). Database 78 MB plus a 28 MB WAL file. | The WAL is not truncated by the app: there is no `wal_autocheckpoint` / `journal_size_limit` setting, so SQLite's default (checkpoint at 1000 pages) applies and the file only shrinks when it is reopened. Suspected, not a defect; a `journal_size_limit` would bound it. |
| PF-5 | Info | [C] | Queries | Flashcard and Home queries join `item_note` by key only (no note text read). The one full scan of note text (`reindexIfStale`) runs once after a card-parser change. `COUNT(*)` on `item_note` takes about 200 ms on the PC because the table holds the note text. | No fix needed; avoid `COUNT(*)` on `item_note` on hot paths (none found). |
| PF-6 | Info | [C] | Background | No foreground service running when idle; 0.0% CPU while idle; wake locks in the app's stats are short (13 x about 30 ms). | Fine. |

Not measured: low-end device, release build, 5-minute battery drain, slow network, a 1000+ topic plan.

## Tab switching (user report: slower than the React app)

| ID | Sev | Mark | Finding | Fix |
|---|---|---|---|---|
| TS-1 | Med | [C] | Every tab switch destroyed the old screen and built the new one again. Debug build, Plans ↔ Home: slowest 1% of frames 400 ms, 95th 150 ms. | Tab screens are kept composed after first use (layer under the NavHost). Hidden tabs are placed off screen, hidden from the screen reader, and pause their queries and back handling. |
| TS-2 | Med | [C] | Found while testing TS-1: a pushed screen (Settings, a plan) left the tab underneath reachable by TalkBack, and touches on empty space could reach the tab's buttons. | The covered tab drops its semantics and an input-swallowing layer sits between it and the pushed screen. Checked: pushed screens now list only their own content. |
| TS-3 | Info | [C] | Release build (installed beside, same debug signing key), app unlocked, 6 Plans ↔ Home rounds: median frame 8 ms, 90th 27 ms, 99th 30 ms; cold start 281 / 210 / 212 ms. | An earlier release run was measured behind the PIN lock and is not valid. |

Tab-press haptic: a 14 ms vibrator tick (was the very faint text-handle haptic).

## Prompt 7: Compatibility (partial)

Device: Motorola edge 60 fusion, Android 15+ (the app's minSdk is 35), 450 dpi, default font scale 1.15 (restored after each test).

| ID | Sev | Mark | Screen | Finding |
|---|---|---|---|---|
| CO-1 | Low | [C] open | Tab bar at font scale 1.6 | "Flashcards" is cut to "Flashca…". Nothing else clipped on Home or Morning alarm; every control still reachable. |

Not run: dark mode, landscape, split screen, other manufacturers. Note: with App lock on, screenshots are black (the lock window is secure), which is intended.
