# Audit prompt library run: mobile app (Tomo), 2026-12-08

Source: `mobile_application_audit_prompts.md`. Second run, one prompt at a time, in the file's
**recommended order** (Functional QA → UI/UX → Accessibility → Security → Performance → Reliability →
Network → Data → Compatibility → Localization → Content → Product → Master). Yesterday's run
(`audit-prompts-run-2026-12-07.md`) is not repeated: this pass looked for new defects, with extra weight on
read aloud, the audiobook player and the Saved queue (the newest code), prompted by a report that read
aloud with BookFusion Voice is very slow. Every finding was fixed in the same pass unless marked open.

## Method and limits

- **Inputs:** the source in `mobile/`, the vitest suite, and the release build installed over wireless adb
  on one phone (Motorola edge 60 fusion, Android 17, density 450, font scale 1.15, default TTS engine
  BookFusion Voice). Screenshots were taken with a guard that taps only while the app is in front.
- **Not available:** other devices, TalkBack sessions, network shaping, profilers, penetration tooling.
- **Marks:** **[P]** reproduced with a test or on the device; **[S]** seen in a device screenshot;
  **[C]** the code path is unambiguous but it was not reproduced at runtime.
- **Checks after the pass:** `npx tsc --noEmit` clean, `npx expo lint` clean, `npx vitest run`
  569 passed, 8 skipped (was 558).
- **New tests:** `test/readAloudQueue.test.ts`; additions to `test/qaFixes.test.ts`,
  `test/savedArticles.test.ts`, `test/articleMarkdown.test.ts`, `test/speechText.test.ts`.

---

## 13. Master: consolidated register

| ID | Sev | Mark | Finding | Fix |
|---|---|---|---|---|
| F-2 | High | [P] | Read aloud handed the engine one 500-character piece at a time and waited for it to finish before sending the next. With a neural engine (BookFusion Voice) every piece had to be synthesized while the listener heard silence. | `platform/speech.ts` keeps 2 pieces queued ahead (`LOOKAHEAD`), so the engine synthesizes while the current one plays. |
| F-1 | High | [C] | The native module called `setLanguage` / `setVoice` and listed every engine voice before **every** piece. A neural engine may reload its model on each of these. | `TomoSpeechModule.kt` applies voice, language and rate only when they change (reset when the engine changes). |
| Q-1 | High | [C] | An audiobook and read aloud played over each other: `pauseAudio` existed but nothing called it, and the audiobook never stopped the voice. | New `platform/audioFocus.ts`: starting one source silences the other. |
| P-1 | Med | [C] | After tapping Listen with a slow voice, nothing showed that anything was happening for seconds. | Native `onSpeakStart` event; "Preparing voice…" in the reader's read-aloud bar and the queue bar until the voice starts. |
| C-1 | Med | [C] | When the voice engine failed, read aloud in the article and book readers just switched off, silently. | A message pointing to Android's text-to-speech settings. |
| L-1 | Med | [P] | Long Bengali / Hindi paragraphs (sentences end in `।`) were cut for the voice at exactly 500 characters, inside a word. | `speechChunks` splits at `।`, `॥` and CJK sentence ends, and cuts an over-long sentence at a space. Tested. |
| R-1 | Med | [C] | `stop()` and `speak()` went to the native module as independent async calls; a stop arriving after the following speaks would flush them and leave read aloud silent after a seek or resume. | `modules/tomo-speech/index.ts` runs native calls strictly in order. |
| Q-2 | Med | [C] | Opening and closing a book while "Play all" ran stopped the voice but left the queue bar showing "Reading aloud · 2 of 5". | The book reader only stops its own read aloud when leaving. |
| Q-4 | Med | [C] | A quick double tap on Save in New item / New plan created two items and went back two screens. | The shared `Button` ignores taps while the previous async press is running. |
| S-1 | Med | [C] | `learningtracker://share?text=<url>` fetched any URL as soon as the screen opened, including local-network hosts, so a web page could make the phone send requests into the home network with one tap. | `isPrivateHost()`: such links are filled in and wait for "Fetch article". Tested. |
| A-3 | Med | [C] | The read-aloud seek bar was announced as adjustable but had no value and no increment / decrement actions: screen-reader users could not move it. | `accessibilityValue` and actions that step one piece. |
| U-2 | Med | [S] | Home header "10 · 0/20": the 0/20 had no visible meaning. | Now "0/20 today" (the spoken label was already full). |
| U-3 | Med | [S] | "Play all" in Articles was a bare red ▶ next to Add: it read as media playback, not "read these aloud". | A "Listen" pill with the headset icon used elsewhere for read aloud. |
| U-4 | Med | [S][P] | A Medium article began with the site's own "9 min read" while the reader footer said "14 min read", plus a lone "--". | The converter drops "N min read" and dash-only lines among the first blocks. Applies to articles saved from now on. Tested. |
| Q-3 | Low | [C] | Save article: double tap could save twice; "Read later" had no `catch`, so a failure showed nothing. | Busy ref and an error message. |
| R-2 | Low | [C] | Opening two audiobooks in quick succession could create two players; the first could no longer be stopped. | Load token in `loadAudio`; state is re-read after the awaits. |
| N-1 | Low | [P] | In the offline link queue, a timeout (slow network) counted as a failed attempt; after 5 the link was saved without its text. | A timeout skips the link without using an attempt. Tested. |
| D-1 | Low | [C] | The Saved list's reading-time cache never refreshed after an article's text changed (edit, sync). | Cleared on every data change. |
| U-1 | Low | [S] | Home cover tile broke the plan name mid-word ("Develop / er Learn / ing") at font scale 1.15. | Hyphenation, fit-to-box text, capped font growth. |
| U-5 | Low | [S] | A saved article's footer said "Note 3 of 3 in this plan" (the hidden plan is internal). | "Article 3 of 3". |
| A-1 | Low | [C] | Close buttons on the mini player and queue bar were about 38–40 dp, beside other controls. | 44 dp box + hit slop. |
| A-2 | Low | [C] | Six icon buttons were dimmed when disabled but not announced as disabled. | `accessibilityState.disabled`. |
| B-1 | Low | [P] | `scripts/ship-android.sh` only recognised `IP:port` devices; an mDNS wireless device (`adb-…._adb-tls-connect._tcp`) was missed, and the script then ran `adb kill-server`, dropping the working connection. | Any ready device line is accepted. Build + install verified. |

**Still open**
- F-3 (carried from yesterday's F-2): the Saved list reads each article's full text to estimate minutes. Lazy and cached; needs a measurement before changing.
- Yesterday's S-1 (fixed admin bypass PIN) and N-4 (sync token over cleartext HTTP) are unchanged.

**Scores**
- Verified Defect Score: **23** unique defects, all fixed (marks above say how each was verified).
- Severity-weighted (C=5, H=3, M=2, L=1): 3×3 + 11×2 + 9×1 = **40**.

**Top priorities done in this pass:** F-2, F-1, Q-1 (the read-aloud speed and the double audio), then P-1 / C-1 (feedback while the voice starts or fails).

## What you can do about a slow neural voice

The app now gives the engine work ahead of time and stops re-loading its voice per piece. The remaining
wait before the **first** sentence is the engine's own synthesis time on the phone's CPU. Pick a lighter
voice model in the BookFusion Voice app if it has one, set its battery use to Unrestricted, or use Google's
engine when speed matters more than voice quality.

## Files changed (mobile/)

- Read aloud: `src/platform/speech.ts`, `src/platform/audioFocus.ts` (new), `src/platform/readQueue.ts`,
  `src/domain/speechText.ts`, `modules/tomo-speech/index.ts`, `modules/tomo-speech/android/.../TomoSpeechModule.kt`
- Audio: `src/data/audioPlayer.ts`, `src/ui/MiniPlayer.tsx`, `src/ui/ReadQueueBar.tsx`
- Screens: `src/app/read/[id].tsx`, `src/app/book/[id].tsx`, `src/app/share.tsx`, `src/app/(tabs)/saved.tsx`
- Shared: `src/ui/components.tsx`, `src/ui/readingChrome.tsx`, `src/ui/homes/EditorialHome.tsx`
- Articles: `src/article/url.ts`, `src/article/markdown.ts`, `src/data/articleQueue.ts`
- Build: `scripts/ship-android.sh`
