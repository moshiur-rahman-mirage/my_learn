# Audit prompt library, test prompts: wake-up alarm only, 2026-12-08

Source: `mobile_application_audit_prompts.md`, the testing prompts: **2 Functional QA**, **5 Reliability and
Edge Cases**, **7 Compatibility** and **8 Network and Offline**. Scope narrowed by the user to the wake-up
alarm (Morning alarm page, wake-up screen, native `modules/tomo-alarm`); the rest of the app was covered
by `audit-prompts-run-2026-12-08.md`. Device testing was stopped early at the user's request.
Every finding was fixed in the same pass.

## Method and limits

- **Device:** Motorola edge 60 fusion, Android 17, density 450, font scale 1.15, over USB adb, release build.
  Phone settings changed for testing (stay awake while charging) were restored afterwards.
- **Marks:** **[P]** reproduced on the device; **[S]** seen in a device screenshot; **[C]** the code path is
  unambiguous but the device run was inconclusive.
- **Network (prompt 8):** not applicable. The alarm makes no network requests: the schedule, the session
  and the notes are on the phone. Nothing to test.
- **Checks after the fixes:** `tsc` and `expo lint` clean; vitest **590 passed**; `:tomo-alarm` compiles;
  the release APK was rebuilt and installed, and it starts without errors. **The fixes have not been
  re-tested by hand on the device.**

## Findings

| ID | Sev | Mark | Finding | Fix |
|---|---|---|---|---|
| W-1 | Med | [P] | While the emergency exit dialog was open, the doze tracker kept running: holding the button and typing don't count as activity, so after 45 s the "Looks like you dozed off" overlay covered the dialog mid-typing. The reading timer also kept counting during the dialog. | `pauseAwake()`: while the dialog is open, no time is credited and the idle clock holds. The heartbeat continues, so it doesn't ring meanwhile. Tested. |
| W-2 | Med | [P] | Finishing (or skipping) while the phone is locked hid the result at once: "You're up ✓" / "Alarm skipped" vanished behind the lock screen, because the app stopped showing over it when the morning ended. | `finishSession` no longer clears the show-over-lock-screen flag; the result screen clears it when you leave it. |
| W-3 | Med | [S] | The "Emergency exit" link was invisible on the reading page: translucent white (made for the dark ringing screen) on the light page. | Faint theme colour on the reading page; slightly stronger white on the ringing screen. |
| W-4 | Med | [C] | A ring left untouched until it times out (3 min) put the screen into reading mode by itself, timer and "Still awake?" checks included, as if "Start reading" had been tapped. | Native `reading` flag, set by "Start reading" and cleared by every ring. Until then the screen stays on the alarm page, which says "Missed it? It rings again at 5:08 unless you start now." |
| W-5 | Low | [S] | The "Test alarm set" dialog stayed open on top of the ringing screen after the test alarm fired. | A line under "Test the alarm" ("Rings at 1:15:43 pm…") instead of a dialog. |

## Tested and working (device)

- Wake-up screen opened by link with nothing ringing: "No alarm is ringing" with a way back.
- Alarm time: "25:00" is refused with "Enter a 24-hour time such as 05:00".
- Days: six quick taps all register; unticking the last day is refused ("Choose at least one day").
- Switching on books an exact alarm with Android for the next 5:00. "Skip only the next alarm" moves it a
  day and shows "Skipping Wednesday, 9 Dec · undo"; undo moves it back; switching off cancels it.
- Earlier today: ringing with the screen off and the phone locked, Start reading, doze pause, the re-ring
  keeping the time already read, and finishing at 5:00 (`ANDROID_PROGRESS.md`).
- Emergency exit: a 3 s hold resets; a 10 s hold unlocks the sentence; a partial sentence leaves the
  stop button disabled; the full sentence stops it, with nothing left ringing or pending.

## Not tested (stopped early, or not possible on this setup)

- The ring timing out untouched on the device (W-4 was found in the code); the re-ring after swiping the
  app away; an unanswered "Still awake?" check; the give-up after 6 rings.
- Doze and battery saver; notifications switched off for Tomo; a phone call during a ring.
- A muted alarm volume: this phone's alarm volume can't go below 1.
- Reboot, app update, time or time-zone change (the receivers need a real reboot or root).
- Compatibility (prompt 7): only this phone. Large text, dark mode, other screen sizes, OEM battery managers
  (Samsung, Xiaomi) and Android 8–13 are untested. Suggested matrix: one Samsung (One UI), one Xiaomi
  (HyperOS), one Pixel on Android 13, each with font scale 1.3 and dark mode.
