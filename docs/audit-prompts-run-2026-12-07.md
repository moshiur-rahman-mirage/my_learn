# Audit prompt library run: mobile app (Tomo), 2026-12-07

Source: `mobile_application_audit_prompts.md`. The prompts were run one at a time, **from last to first**
(Master → 12 → … → 1), against the Expo / React Native app in `mobile/`. Each finding found in a run was
fixed in the same pass, unless noted otherwise.

## Method and limits

- **Inputs:**
  - the source code (`mobile/src`)
  - the unit and integration suite (vitest, Node SQLite)
  - the release build installed on one Android phone over adb wifi
  - guarded screenshots: the script only taps while the app is in front
- **Not available:**
  - other devices or OS versions
  - TalkBack sessions
  - network shaping (throttling, packet loss)
  - profilers
  - penetration tooling
- **What can and can't be claimed:**
  - Findings marked **[P]** were reproduced with a test or probe.
  - **[C]** means the code path is unambiguous, but the finding was not reproduced at runtime.
  - Nothing here claims a coverage area beyond those methods.
- **Checks after every pass:**
  - `npx tsc --noEmit`: clean
  - `npx eslint src`: clean
  - `npx vitest run`: 551 passed, 8 skipped
- **New regression tests:**
  - `test/syncPlanOnly.test.ts`
  - `test/syncPlanRename.test.ts`
  - `test/qaFixes.test.ts`
  - extra contrast assertions in `test/palette.test.ts`

---

## 13. Master Prompt: Consolidated Audit (run first, as the last prompt in the file)

Inputs consolidated:
- the Principal UI/UX audit (`docs/ui-ux-audit-2026-12-07.md`, 56 findings, prompt 1)
- the Senior QA run (40 verified and 10 suspected, prompt 2)
- the findings of prompts 3–12 below

Duplicates were merged. For example:
- the QA "Home counts retired cards" finding and the product "numbers that don't match" observation are one defect
- the QA "fails open" lock finding and the security review are one defect

**Executive summary**
- Overall quality: good. The architecture is careful (offline-first, a transactional SQLite layer, sync tests). Most defects sat in sync edge cases, races in fast-tap paths, and copy and consistency.
- Most serious risks:
  - sync data loss in one-plan syncs (now fixed)
  - a built-in app-lock bypass PIN (open; owner decision)
  - the sync token is sent over cleartext HTTP on the LAN (open; needs desktop TLS)
- Verified defects fixed in this run: 41 (below). Verified defects still open: 17. Suspected issues: 10, all from the QA run, not reproduced.

**Severity distribution of verified defects (fixed / open)**

| Severity | Fixed | Open |
|---|---|---|
| Critical | 1 (one-plan sync wipes other plans) | 0 |
| High | 5 | 1 (admin bypass PIN) |
| Medium | 17 | 6 |
| Low | 18 | 10 |

**Verified Defect Score:** 58 unique verified defects (41 fixed, 17 open). UI/UX improvement suggestions are counted separately.

**Severity-Weighted Score (C=5, H=3, M=2, L=1):** 5 + 18 + 46 + 28 = 97.

**Top 10 remediation priorities (done ✓ / open ○)**
1. ✓ One-plan sync during a pending re-download wiped every other plan
2. ✓ Edits made during a one-plan sync were marked as sent and lost
3. ✓ A new same-named plan from the computer hijacked a renamed local plan
4. ○ Fixed admin bypass PIN (same on every install, recoverable from the APK)
5. ✓ Concurrent book updates lost bookmarks and positions
6. ✓ Double tap on Got it / Again reviewed a card twice
7. ✓ One-plan sync echoed pulled rows back to the computer
8. ○ Sync token sent over cleartext HTTP (LAN), which needs HTTPS or pinning on the desktop
9. ✓ Home "cards due" counted cards set to "don't show again"
10. ✓ Reading position lost when leaving the reader within 1.2 s

**Roadmap**
- **Immediate:** decide on the bypass PIN (remove it, or make it per-install and shown once at setup).
- **Short term:**
  - card XP should not drop on "Again" (#15)
  - badge re-announce (#23)
  - imported-finished plans awarding badges (#24)
- **Medium term:**
  - reserve the "Saved articles" plan name, or key the store by id (#9)
  - unify reading-time estimates (#39)
  - reschedule reminders when notes are read or deleted (#40)
- **Longer term:** TLS for desktop sync, and a TalkBack pass with real users.

**Coverage and limitations**
- **Screens inspected on device:** Home, Plans, plan detail, Library (Books and Articles), Flashcards, Profile, Settings.
- **Tested:** one Android phone (arm64, release build, font scale 1.15) on Wi-Fi.
- **Not tested:** other OS versions and devices, tablets and landscape, TalkBack, slow or lossy networks, profiling, and penetration testing.

---

## 12. Mobile Accessibility Specialist

| # | Finding | Status | Fix |
|---|---|---|---|
| A-1 | Reduce motion (system "Remove animations") was ignored everywhere: fade-ins, pulsing skeletons, springy toasts, the lock-screen shake. [C] | Fixed | New `platform/motion.ts` follows `AccessibilityInfo` reduce motion. `FadeIn`, `ProgressBar`, `SkeletonBlock`, `Celebrations` and `AppLock` skip decorative motion. |
| A-2 | Icon-only buttons without labels (scanned all `Pressable`s that hold only an icon). | No defect | All 20 candidates have `accessibilityLabel`. |
| A-3 | Faint text was below 4.5:1 contrast (from the UI audit). | Fixed earlier | Text moved to `muted`. `faint` and `track` were darkened, and `test/palette.test.ts` now asserts ≥3:1 for icons and placeholders and ≥1.25:1 for tracks. |
| A-4 | The Library title was not announced as a header. | Fixed | `LibraryHeader` sets `accessibilityRole="header"`. |

Not done: a TalkBack walk-through on device, and switch access.

## 11. Mobile Content and Microcopy Auditor

| # | Finding | Status | Fix |
|---|---|---|---|
| M-1 | Failure titles were mixed: "Could not …" in 8 places, "Couldn't …" in the rest. | Fixed | All failure titles now read "Couldn't …". |
| M-2 | "Could not retire card" used internal jargon (the UI says "Stop reviewing this card"). | Fixed | Now "Couldn't hide this card". |
| M-3 | The "Remove N duplicates" count understated what is deleted (archived copies go too). | Fixed | Label is "Remove duplicates". The confirm text says "in every folder and the archive". The toast reports the real number. |
| M-4 | The error "Remove and add the connection again" pointed to a control that doesn't exist. | Fixed | A damaged saved-connections list is now dropped quietly, and pairing again recreates it. |
| M-5 | A sync timeout was reported as "Can't reach your computer…". | Fixed | Separate message: "Your computer took too long to answer…". |
| M-6 | The plans card said "across N plans", but N followed the filter while the numbers didn't. | Fixed | Now "in your active plans". |
| M-7 | Short Read headline: "47 minutes of reading". | Fixed | "3 picks · about 47 min". |

## 10. Localization and Internationalization Auditor

| # | Finding | Status | Fix |
|---|---|---|---|
| L-1 | Bengali and Hindi words were counted about twice (vowel signs split words), inflating reading-time estimates. [P] | Fixed | The word pattern now includes `\p{M}`. Tested in `test/qaFixes.test.ts`. |
| L-2 | Plan search folded case only for A–Z ("физ" didn't find "Физика", "éco" didn't find "Économie"). [P] | Fixed | Matching moved to JS `toLocaleLowerCase`. Tested. |
| L-3 | Calendar weekday letters were hard-coded in English. | Fixed | Generated with `toLocaleDateString(…, { weekday: 'narrow' })`. |
| L-4 | Numbers are formatted with a fixed `en-US` (profile). | Kept | The UI is English-only. This is consistent and intentional. |
| L-5 | Plural rules use `n === 1 ? '' : 's'`, which is English-only. | Open (by design) | Needs `Intl.PluralRules` if the UI is ever translated. |

## 9. Data Integrity and Backend Integration Auditor

| # | Finding | Status | Fix |
|---|---|---|---|
| D-1 | A one-plan sync with a pending re-download wiped every other plan (Critical). [P] | Fixed | `performSync` ignores the plan filter while a rebuild is pending. Tested in `test/syncPlanOnly.test.ts`. |
| D-2 | A one-plan sync marked edits made during the request as sent. [P] | Fixed | Marking is limited to `seq <= pushedUpTo`. Tested. |
| D-3 | A one-plan sync left pulled rows marked as phone changes, so they were echoed back. [P] | Fixed | Rows with `seq > before` are marked `origin='server'`. Tested. |
| D-4 | Name-based adoption let a new plan take over a renamed one. [P] | Fixed | A plan is not adopted if its key is in the same batch, and known plans are applied first. Tested in `test/syncPlanRename.test.ts`. |
| D-5 | Impossible days such as `2026-02-31` were accepted from sync (Date.parse rolls them over). [P] | Fixed | `isRealDay()` round-trips the date. Tested. |
| D-6 | Overall progress counted the hidden "Saved articles" plan. [P] | Fixed | Excluded in `overallProgress`. Tested. |
| D-7 | Home "cards due" counted retired cards. [P] | Fixed | New `countDueCards` filters retired cards. Tested. |
| D-8 | Import used a typed but un-applied header row. [C] | Fixed | Uses the header row the preview was built with. |
| D-9 | Renaming a folder could create "Tech" and "tech". [P] | Fixed | Case-insensitive uniqueness check. Tested. |
| D-10 | Archiving a plan wiped its Subject tag. | Fixed (sprint work) | `tag` is passed through. |

## 8. Network and Offline Resilience Engineer

| # | Finding | Status | Fix |
|---|---|---|---|
| N-1 | Timeout and unreachable gave the same message. | Fixed | Separate timeout message (see M-5). |
| N-2 | The Sync screen spun forever if saved connections were damaged, so Unpair was unreachable. [C] | Fixed | The connection-list error is non-fatal, and load errors are shown instead of a spinner. |
| N-3 | Request timeouts and stalled bodies. | No defect | `fetchTransport` aborts the whole exchange and reports partial answers. |
| N-4 | The sync token is sent over cleartext HTTP on the LAN. | Open | Needs desktop-side TLS or certificate pinning. |

Not done: throttled or lossy network runs. Offline behaviour was judged from code only.

## 7. Mobile Compatibility and Device Testing Engineer

| # | Finding | Status | Fix |
|---|---|---|---|
| C-1 | Orientation was locked to portrait for everyone, including tablets and foldables. | Fixed (sprint work) | `platform/orientation.ts` keeps phones portrait and lets large screens rotate. |
| C-2 | Bottom-nav labels clipped at large font scale. | Fixed (sprint work) | `adjustsFontSizeToFit`, minimum 0.85. |
| C-3 | Library Books and Articles headers used different font size and layout, so switching made the title and Add button jump. Reported by the user. | Fixed | Shared `LibraryHeader` for both. Verified by screenshot: identical positions. |

Not done: other devices and OS versions, and landscape on a tablet. Rotating the test phone would change your settings.

## 6. Principal Product Experience Auditor

| # | Finding | Status | Fix |
|---|---|---|---|
| P-1 | Logged study time (+15′ / +25′ / +50′) could not be undone. [C] | Fixed | An "Undo +N′" link appears after a quick log. `logTime` now returns the entry id. |
| P-2 | Short Read stayed "all caught up" for the whole session, even after new notes arrived. [C] | Fixed | An empty pick list is re-asked. |
| P-3 | Library was split across two tabs. | Fixed (sprint work) | One Library tab with a Books / Articles switch. |
| P-4 | Card XP dropped back to 0 on "Again". | Fixed | Levels earned are banked when a card is forgotten. |

## 5. Principal Reliability and Edge-Case Engineer

| # | Finding | Status | Fix |
|---|---|---|---|
| R-1 | The note editor didn't save when the app was backgrounded (the system may kill it there). [C] | Fixed | Flushes on `AppState` change away from active. |
| R-2 | The reader lost the position when leaving within 1.2 s of scrolling. [C] | Fixed | The pending save runs on unmount. |
| R-3 | Book index writes raced and lost bookmarks. [P] | Fixed | State updates synchronously, and file writes are serialised and write the latest list. |
| R-4 | A double tap on Got it / Again reviewed twice. [C] | Fixed | Busy ref. |
| R-5 | A double tap on a move target moved twice and went back two screens. [C] | Fixed | Busy ref. |
| R-6 | Plan delete failure spun forever. [C] | Fixed | Error alert, and the button is re-enabled. |
| R-7 | The read-aloud voice reset after a restart if its id contained `#`. [P] | Fixed | `#` is allowed. Tested. |

## 4. Senior Mobile Application Security Auditor

| # | Finding | Status | Fix |
|---|---|---|---|
| S-1 | A hard-coded admin bypass PIN opens every install's lock. The 4-digit hash is recoverable offline in seconds. [P] | **Open, owner decision** | It is a deliberate feature, so it was not removed silently. Recommended: delete it, or generate a per-install recovery code. |
| S-2 | The app lock failed open on a transient keystore error. [C] | Partly fixed | One retry before giving up. A fully fail-closed lock needs a recovery path, so it depends on S-1. |
| S-3 | Reminder notifications showed topic and plan names on the lock screen even with the app lock on. | Fixed | With the lock on, the text is generic. |
| S-4 | Sync token over cleartext HTTP. | Open | See N-4. |
| S-5 | Backups of app data. | Fixed earlier | `allowBackup=false`, and unused permissions are blocked. |

## 3. Principal Mobile Performance Engineer

No profiler or trace was available, so nothing here is claimed as measured.

| # | Finding | Status | Fix |
|---|---|---|---|
| F-1 | Decorative animations run even when the system asks for none. | Fixed | See A-1. |
| F-2 | The Saved list reads each article's full note (including embedded `data:` images) to count words. [C] | Open | Store a word count on save, or compute it in SQL. Needs measurement first. |

## 2. Senior Functional QA Engineer

Run earlier by a separate agent: 40 verified and 10 suspected (the report is quoted in this session's notes).

- **Fixed in this run:** #1, #2, #3, #5, #6, #8, #10, #11, #12, #13, #14, #16, #17, #18, #20, #21, #22, #25, #26, #31, #32, #34, #38.
- **Partly fixed:** #7.
- **Open:** #4 (owner decision).
- **Fixed in the follow-up, same day:**
  - #9 "Saved articles" is now a reserved plan name
  - #15 card XP is kept on "Again" (levels are banked in `app_meta.card_levels_banked`)
  - #19 covered by the P-1 undo
  - #23 milestones are announced once: the snapshot keeps every badge ever announced and the highest level
  - #24 Finisher needs at least one topic ticked by you
  - #27 a parent topic's note counts as read once all its children are done
  - #28 no half emoji at a title cut
  - #29 `#/` and `#!/` routes are kept in the duplicate key
  - #30 an open code fence is closed before a quick card
  - #33 converting a rich-text note no longer saves it until you edit
  - #35 Short Read picks are cleared after a re-download
  - #36 "read" means actually marked read
  - #37 chapter numbers have no gaps
  - #39 the Saved list uses the reader's estimate
  - #40 reminders are re-picked when you leave the app (at most hourly)
  - Tests: `test/smallBugs.test.ts`, `test/savedArticles.test.ts`.

## 1. Principal UI/UX Designer

Run earlier: `docs/ui-ux-audit-2026-12-07.md`, 56 findings and a 4-sprint roadmap. All four sprints were completed in this session:
- contrast tokens
- the 5-tab nav with Library
- the date picker
- the sticky plan-form footer
- the slug-name Tidy banner
- the flashcard deck picker
- the badge shelf
- settings jump links
- the reader "Mark read" pill
- the carousel peek
- the Duplicate action
- and the rest listed in that file

Items judged as needing no change are noted there (#8, #14/#15, #16, #20, #24, #36).

---

## Files changed in this run (mobile/)

- **Sync:**
  - `src/sync/client.ts`
  - `src/sync/apply.ts`
- **Security and platform:**
  - `src/platform/appLock.ts`
  - `src/platform/motion.ts` (new)
- **Data:**
  - `src/data/books.ts`
  - `src/data/flashcards.ts`
  - `src/data/today.ts`
  - `src/data/plans.ts`
  - `src/data/savedArticles.ts`
  - `src/data/extras.ts`
  - `src/data/dailyReminder.ts`
- **Domain and state:**
  - `src/domain/shortRead.ts`
  - `src/state/prefs.ts`
  - `src/state/shortReadPicks.ts`
- **UI:**
  - `src/ui/components.tsx` (`LibraryHeader`, reduce motion)
  - `src/ui/Fancy.tsx`
  - `src/ui/Celebrations.tsx`
  - `src/ui/AppLock.tsx`
  - `src/ui/DatePickerSheet.tsx`
  - `src/ui/itemTools.tsx`
  - `src/ui/bookImport.ts`
- **Screens:**
  - `src/app/(tabs)/cards.tsx`
  - `src/app/(tabs)/plans.tsx`
  - `src/app/(tabs)/books.tsx`
  - `src/app/(tabs)/saved.tsx`
  - `src/app/(tabs)/_layout.tsx`
  - `src/app/import.tsx`
  - `src/app/sync.tsx`
  - `src/app/settings.tsx`
  - `src/app/move/[id].tsx`
  - `src/app/plan-delete/[id].tsx`
  - `src/app/read/[id].tsx`
  - `src/app/note/[id].tsx`
- **Tests:**
  - `test/syncPlanOnly.test.ts`
  - `test/syncPlanRename.test.ts`
  - `test/qaFixes.test.ts`
  - `test/palette.test.ts`
