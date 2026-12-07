# Tomo (Android) — UI/UX audit, 7 Dec 2026

**Method:** live screenshots from a phone (1220×2712 at 450 dpi, Classic design, Light theme, Amber accent, system font scale 1.15), taken over adb, plus reading the code to confirm contrast values, labels and sizes.
**Screens covered:** Home, Plans, Plan detail, Reader (normal and full-screen), Flashcards, Books (list and grid), Saved, the article action sheet, Short Read, Profile and badges, Settings, New plan form.
**Not covered:** Dark theme, the other four designs, TalkBack, large-font layouts (the font-scale test was cut short: changing the font scale restarted the app), tablet or landscape, onboarding and pairing on a fresh install.

Each finding is one underlying problem. Contrast ratios are computed from `src/ui/palette.ts`.

---

## Critical / High

**1. Bottom navigation has seven destinations** — *All screens · Navigation · High*
- **Problem:** The bar has Home, Plans, Books, Saved, Short Read, Cards and Profile. Material's limit is five.
- **Why it matters:** Each target is about 57 dp wide. The labels are crammed together, and it's hard to remember where things live. "Books", "Saved" and "Short Read" are all *reading* destinations, so users must learn three places to read.
- **Fix:** Cut it to five: Home · Plans · Library (Books + Saved as segments) · Cards · Profile. Make Short Read a Home module with a "See all" link.
- **Impact:** Bigger targets, a simpler mental model, and room for full-size labels.

**2. Plan names are shown as raw file slugs** — *Home shelf, Plans, Suggested, Short Read, Flashcards · Product Experience · High*
- **Problem:** Imported plans keep their file names: "critical-thinking-plan-notes", "cybersecurity-plan", "BI-ANALYST-LEARNING-PLAN-WITH-NOTES", "PERSONAL-FINANCE-PLAN".
- **Why it matters:** The app looks unfinished and machine-generated. In all-caps eyebrow text the slugs are hard to read.
- **Fix:** On import, turn the name into a title ("Critical Thinking"), drop suffixes such as "-plan" and "-notes", and offer a quick rename step on the import screen. Offer a one-time cleanup for plans that already exist.
- **Impact:** Every screen with plan names looks trustworthy instead of looking like debug output.

**3. "Faint" text fails WCAG contrast** — *Global · Accessibility · High*
- **Problem:** `faint` `#a39b8f` on the `#f7f5f0` background is **2.52:1**, and 2.75:1 on white cards. AA requires 4.5:1. It's used for input placeholders, inactive tab labels, form helper text ("With a date, the plan shows…"), "Don't show this card again", and the heatmap's "Less / More" legend.
- **Why it matters:** Low-vision users, and anyone outdoors, can't read helper text or inactive navigation labels.
- **Fix:** Darken `faint` to about `#857d71` (roughly 4.0:1) for decoration only. Use `muted` (5.36:1) for any text that carries meaning.
- **Impact:** Meets AA, and the inactive tabs become legible.

**4. Target date is a free-text YYYY-MM-DD field** — *New/Edit plan · Interaction · High*
- **Problem:** Users must type an ISO date with a letters-and-numbers keyboard. Only the +1/+3/+6-month chips avoid typing.
- **Why it matters:** It invites errors (a related bug, 31 Feb being accepted, was fixed earlier today). The format is unnatural for most locales, and it slows people down.
- **Fix:** Open the platform date picker when the field is tapped. Show the chosen date in the phone's locale ("7 Jan 2027") and keep the quick chips.
- **Impact:** No invalid dates, faster entry, and a locale-correct display.

**5. The keyboard hides the form's submit button and later fields** — *New plan · Usability · High*
- **Problem:** With the name field auto-focused, the keyboard covers Subject and the "Create plan" button. The keyboard's ✓ key closes the keyboard instead of submitting.
- **Why it matters:** Users can't tell how to finish. They must close the keyboard and then scroll to find the button.
- **Fix:** Set `returnKeyType="next"` and `onSubmitEditing` to step through the fields, and submit on the last one. Pin the primary button above the keyboard (a sticky footer).
- **Impact:** You can create a plan in one flow, without hunting for the button.

**6. Home buries the main action under a decorative heatmap** — *Home · Product Experience · High*
- **Problem:** The fold shows a greeting, the streak card and a 12-month heatmap that is mostly empty. "Continue reading", the most likely next action, starts about 55% down the screen.
- **Why it matters:** Every visit takes an extra scroll. The heatmap reports on the past instead of offering a next step.
- **Fix:** Order the screen as Continue (reading or listening) → Due flashcards → Suggested → Activity. Collapse the heatmap to the last 12–16 weeks, with "Profile" for the full year.
- **Impact:** The next learning step is visible without scrolling.

## Medium

**7. The streak card's numbers contradict each other** — *Home · Usability · Medium*
- **Problem:** A circle shows "20", next to "10 days", "0 min" and "20/20 today". The 20 in the circle is unexplained, and "0 min" sits right beside a completed daily goal.
- **Why it matters:** Users can't tell what was achieved today, so the motivational element confuses instead.
- **Fix:** Put "Today's goal 20/20 ✓" in the ring. Keep the streak as its own labelled figure, and hide minutes when they are 0, or label them "reading time".
- **Impact:** One clear message: goal met, streak alive.

**8. Heatmap cells are too small and don't respond to taps** — *Home · Accessibility · Medium*
- **Problem:** The cells are about 6 dp, and tapping one does nothing (no day details). Months with no activity take up most of the width.
- **Why it matters:** The chart can't be read or used. It's decoration that occupies prime space.
- **Fix:** Fewer weeks with bigger cells (≥12 dp), and tap a cell to see that day's details.
- **Impact:** The chart becomes information instead of texture.

**9. Long titles without spaces break badly** — *Home shelf, Plans list · Visual Design · Medium*
- **Problem:** "critical-thin / king-plan-n…" is broken mid-word on the shelf, and the Plans list leaves a lone "s" on its own line ("critical-thinking-plan-note / s").
- **Why it matters:** It looks broken and is hard to scan.
- **Fix:** Use `textBreakStrategy="balanced"` / `android_hyphenationFrequency="normal"`, allow breaks after hyphens, and keep titles to 2 lines with an ellipsis. Fixing #2 removes most cases.
- **Impact:** Clean titles everywhere.

**10. The cloud icon on Plans has no label and an unclear meaning** — *Plans header · Interaction · Medium*
- **Problem:** A cloud-with-arrow icon sits beside "+", with no label or tooltip. It could mean sync, import, download or backup.
- **Why it matters:** An ambiguous primary-level control either goes unused or gets tapped just to find out.
- **Fix:** Use a text button ("Sync"), or show the last-sync status next to the icon ("Synced 2 h ago").
- **Impact:** Sync becomes discoverable and trustworthy.

**11. The "+" buttons look small** — *Plans, Books, Saved headers · Accessibility · Medium*
- **Problem:** A filled 28 dp circle is the only "create" affordance. `hitSlop` expands the touch area, but the visual target signals "tiny".
- **Why it matters:** Below the 48 dp visual and touch guidance, and easy to miss for the most important create action.
- **Fix:** Use a 40–48 dp icon button, or an extended FAB ("New plan") on list screens.
- **Impact:** A clear, comfortable primary action.

**12. The three search fields look different** — *Plans, Books, Saved · Consistency · Medium*
- **Problem:** Plans and Books use a fully rounded pill, while Saved uses a rounded rectangle with different height and padding.
- **Why it matters:** Identical components that look different erode the design system and look careless.
- **Fix:** One shared `SearchField` component.
- **Impact:** Consistent look and less code.

**13. Finished topics are struck through and greyed** — *Plan detail · Visual Design · Medium*
- **Problem:** Completed chapters and topics get strike-through plus faint grey (roughly 2.5:1).
- **Why it matters:** Strike-through means "deleted or cancelled", not "learned". Users come back to review finished material, and it's now the hardest text on the screen to read.
- **Fix:** Show completion with a check icon or a filled ring and normal text (maybe muted). Keep strike-through out of it.
- **Impact:** Review-friendly content with a positive sense of completion.

**14. Topic rows are too dense, and the touch targets sit close together** — *Plan detail · Interaction · Medium*
- **Problem:** Each row has a chevron, title, priority chip, progress text, a book icon and a ⋮ menu. The book icon and ⋮ are about 40 dp apart and are 20 dp glyphs.
- **Why it matters:** Mis-taps (opening the note instead of the menu), and the screen is hard to scan.
- **Fix:** Make the whole row open the topic, drop the separate book icon, keep ⋮, and move the priority chip next to the progress text.
- **Impact:** Fewer controls, fewer mis-taps, faster scanning.

**15. The book icon's meaning is unclear** — *Plan detail rows · Usability · Medium*
- **Problem:** The open-book icon on every topic row has no visible label, and it's unclear how it differs from tapping the row or the chevron.
- **Why it matters:** Three tap zones per row with unclear differences add cognitive load.
- **Fix:** Merge with #14 by giving tap zones clear jobs: chevron expands, row opens the reader. If the icon stays, add a label on long-press or in the first-run hints.
- **Impact:** Predictable row behaviour.

**16. Full-screen reading leaves a blank band** — *Reader · Visual Design · Medium*
- **Problem:** Tapping to hide the reader's top and bottom bars leaves an empty white band about 100 dp tall at the top. The text doesn't move up.
- **Why it matters:** Full-screen reading exists to give the text more space, and the empty band wastes it.
- **Fix:** Animate the content up into the freed space, keeping only a safe-area inset.
- **Impact:** Full-screen mode delivers what it promises.

**17. Code blocks are clipped without a scroll cue** — *Reader · Usability · Medium*
- **Problem:** Long code lines are cut off ("sum(rate(http_server_reque") with no scroll bar or fade.
- **Why it matters:** Users don't know there's more text, and they may misread the code.
- **Fix:** Add a right-edge fade and/or a visible horizontal scroll bar, plus an optional "wrap lines" toggle.
- **Impact:** Code is readable and its completeness is obvious.

**18. The reader's header icons have no labels** — *Reader header · Usability · Medium*
- **Problem:** A paint-bucket/highlighter glyph, headphones and "Aa" sit side by side. The paint bucket in particular doesn't say whether it means highlight, theme or background.
- **Why it matters:** Users guess or ignore the features.
- **Fix:** Use a clearer icon (a highlighter pen), add long-press tooltips, and show a one-time coach mark.
- **Impact:** Highlighting and read-aloud get discovered.

**19. The reader's "mark as read" control is an unlabeled circled check** — *Reader footer · Interaction · Medium*
- **Problem:** The bottom bar has ‹ "2 min read / Note 101 of 162" ✓ ›. The check circle that completes the note looks like a status indicator, not a button.
- **Why it matters:** Completing a note is the app's core loop, and it isn't an obvious, deliberate action.
- **Fix:** A labelled button ("Mark read ✓", which then shows "Read · Undo"). Consider auto-suggesting it at the end of the note.
- **Impact:** More reliable progress tracking.

**20. "Don't show this card again" is easy to hit by accident** — *Flashcards · Usability · Medium*
- **Problem:** A permanent removal action sits as faint text (2.52:1) just below the two main answer buttons, inside the thumb zone.
- **Why it matters:** A slip removes a card from review with no visible undo. The low contrast also hides it from people who want it.
- **Fix:** Move it into a ⋮ menu on the card, and show an Undo snackbar after it's used.
- **Impact:** Prevents accidental card loss.

**21. The flashcard plan picker doesn't look tappable** — *Flashcards · Interaction · Medium*
- **Problem:** "Odoo 19 Developer Learning Roadmap · 9 due · 75 new" sits in a pill with no chevron and no dropdown look.
- **Why it matters:** Users may not realise they can switch decks, so cards from other plans go unreviewed.
- **Fix:** Add a trailing ▾ and the label "Deck:". Open a bottom sheet listing plans with their due counts.
- **Impact:** Users can find and switch decks.

**22. Profile shows locked badges first** — *Profile · Product Experience · Medium*
- **Problem:** Platinum (0 of 14, all locked) is first and Bronze (7 of 9 earned) is last. The first badges a user sees are padlocks.
- **Why it matters:** The motivation system leads with failure, and users must scroll past more than 30 locked items to see what they've earned.
- **Fix:** Show earned badges first, then "Next up" (the closest 3 to unlocking), then a collapsed "All badges".
- **Impact:** Profile reinforces progress instead of showing a wall of locks.

**23. Settings is one very long page** — *Settings · Navigation · Medium*
- **Problem:** Appearance, Reading, Daily goal, sync, backup and more are stacked on one scroll that is many screens long, with no sub-screens or search.
- **Why it matters:** Finding a single option means a long scroll, and less-used settings are hard to find.
- **Fix:** A top-level list of categories (Appearance, Reading, Goals & reminders, Sync & backup, Security, About), each opening its own screen.
- **Impact:** Any setting is two taps away.

**24. Settings is hard to find** — *Home, Profile · Navigation · Medium*
- **Problem:** Settings opens only from a small gear in Home's header, which scrolls away. Profile, where users expect it, has no entry.
- **Why it matters:** Users hunt for it, and the gear vanishes once Home is scrolled.
- **Fix:** Add a gear to the Profile header and keep the Home entry.
- **Impact:** Settings is found where people expect it.

**25. The wrong tab is highlighted on Settings** — *Settings · Navigation · Medium*
- **Problem:** Opening Settings from Home leaves the Home tab highlighted while you're on Settings.
- **Why it matters:** The bar says "you are on Home". Tapping Home then does nothing visible, because it only pops back.
- **Fix:** Hide the bottom bar on secondary screens such as Settings, Plan form and Import, or show no tab as active.
- **Impact:** Users always know where they are.

**26. The reading-settings preview is clipped** — *Settings › Reading · Visual Design · Medium*
- **Problem:** The preview box has a large empty area at the top, and the sample text is cut off at the bottom ("Retrieval practice strengthens…").
- **Why it matters:** The preview is there to show font, size and spacing changes, and it hides most of the sample.
- **Fix:** Remove the top padding, size the box to its content (or fix about 6 lines), and fade the bottom.
- **Impact:** Users can judge reading settings before they open a note.

**27. The app is locked to portrait and doesn't adapt to large screens** — *Global · Mobile-specific · Medium*
- **Problem:** `orientation: "portrait"` is set while `supportsTablet: true` is declared. Foldables and tablets get a stretched phone layout, and reading in landscape is impossible.
- **Why it matters:** It breaks large-screen quality guidelines, and the reading and audiobook features especially suffer.
- **Fix:** Allow rotation. Add a two-pane layout on large screens (Plans list + Plan detail) and a maximum text width in the reader.
- **Impact:** A good experience on tablets and foldables.

**28. Bottom-nav labels are 10.5 sp** — *Bottom navigation · Accessibility · Medium*
- **Problem:** The tab labels are set at 10.5 sp. Material's label size is 12 sp.
- **Why it matters:** Hard to read, especially for inactive tabs, which also use the low-contrast colour from #3.
- **Fix:** 12 sp labels, which #1's five tabs make room for.
- **Impact:** Readable navigation.

## Low

**29. Plan covers show initials that read as numbers** — *Shelf, Plans, Short Read · Visual Design · Low*
- **Problem:** "Odoo 19" becomes **O1**, which reads as "01". Short Read's hero then shows a large "01" that looks like an item number.
- **Fix:** Skip digits in initials ("OD"), or use the subject icon alone.

**30. Too many decimals in progress figures** — *Plans list, Plan detail · Visual Design · Low*
- **Problem:** "66.4%", "47.5%" and "12.1%" in the lists. A tenth of a percent means nothing to a learner and adds visual noise.
- **Fix:** Whole percentages in lists, decimals only in detail tooltips.

**31. Empty progress tracks are invisible** — *Plans list, Shelf · Accessibility · Low*
- **Problem:** The track colour `#ece7dd` on the background `#f7f5f0` is **1.13:1**, so 0% plans look like they have no progress bar at all.
- **Fix:** Darken the track to at least 1.5:1 against the surface, or add a 1 dp outline.

**32. Plan detail stats repeat themselves** — *Plan detail · Visual Design · Low*
- **Problem:** "66.4% read" and "87/131 topics" are the same fact in the same row.
- **Fix:** Merge them ("87 of 131 topics · 66%") and use the freed cell for "next due" or "pace".

**33. Plan detail's cover tile takes up too much space** — *Plan detail · Visual Design · Low*
- **Problem:** A ~180 dp cover with initials sits above the title, pushing the contents below the fold.
- **Fix:** Collapse it to a 56 dp avatar next to the title, or make it a collapsing header.

**34. "Must" chips on almost every row** — *Plan detail · Visual Design · Low*
- **Problem:** When nearly every topic is "Must", the red chip adds no information but repeats red alarm colour down the whole list.
- **Fix:** Show only exceptions (Should/Nice), or show the chip only when a plan mixes priorities.

**35. The "+" on Plan detail is ambiguous** — *Plan detail header · Usability · Low*
- **Problem:** "+" could mean add chapter, add topic or add note.
- **Fix:** Have "+" open a short sheet ("Add chapter / Add topic"), or label it.

**36. The Continue bar hides list rows** — *Plan detail · Visual Design · Low*
- **Problem:** The floating Continue bar sits over the bottom rows while scrolling, half-hiding topic titles.
- **Fix:** Add bottom content padding equal to the bar's height, and/or shrink the bar into a FAB while scrolling.

**37. The reader's breadcrumb is tiny and truncated** — *Reader header · Visual Design · Low*
- **Problem:** "System Design › Phase 4 — Monitori…" is about 12 sp and truncated, so it's barely useful.
- **Fix:** Show only the chapter, and show the full path on tap.

**38. The reader's position counter is confusing** — *Reader footer · Usability · Low*
- **Problem:** "Note 101 of 162" counts across the whole plan, not the chapter, while "2 min read" is per note.
- **Fix:** "Chapter 4 · 3 of 8" plus the time, or a slim progress bar.

**39. The flashcard question fades once the answer shows** — *Flashcards · Accessibility · Low*
- **Problem:** After the answer appears, the question turns low-contrast grey, so you can't easily compare the question and the answer.
- **Fix:** Keep the question at full contrast and use a divider or label ("Answer") to separate them.

**40. Flashcard eyebrows are truncated in the middle** — *Flashcards · Visual Design · Low*
- **Problem:** "SYSTEM DESIGN › EVENTUAL CONSISTE… REVIEW" is all caps with wide letter spacing and truncated mid-word.
- **Fix:** Show the topic only in sentence case, and allow 2 lines.

**41. Flashcard counts disagree** — *Home vs Flashcards · Consistency · Low*
- **Problem:** Home says "14 flashcards due", while Flashcards says "4 left" (only for the selected plan) and the picker says "9 due". Three different numbers for one concept.
- **Fix:** Show the scope in each place ("14 due in all plans", "4 left in this deck").

**42. "Cards" and "Flashcards" name the same thing** — *Bottom nav vs screen title · Consistency · Low*
- **Problem:** The tab is called "Cards" and the screen is titled "Flashcards".
- **Fix:** One term everywhere, either "Cards" or "Flashcards".

**43. Book list metadata is too technical** — *Books list · Product Experience · Low*
- **Problem:** "AUDIO · OGG · 175.8 MB" is the main metadata, while author, narrator and progress are secondary or missing.
- **Fix:** Show the author and "3h 3m left" first, and move format and size to the details screen.

**44. Grid view hides progress** — *Books grid · Usability · Low*
- **Problem:** The grid shows a cover and a truncated title only. The "3h 3m left" and progress bar from the list view disappear.
- **Fix:** Add a thin progress bar under each cover.

**45. A saved-articles folder is called "Home"** — *Saved · Consistency · Low*
- **Problem:** The default folder chip is "Home", the same word as the Home tab.
- **Fix:** Call it "All" or "Inbox".

**46. "Duplicate" is flagged but can't be fixed from the list** — *Saved · Usability · Low*
- **Problem:** The second "Kingdom of Kush" is labelled "Duplicate" in red, but the list offers no way to resolve it.
- **Fix:** Tapping the label offers "Delete duplicate" / "Keep both".

**47. The action sheet's handle suggests it can be dragged** — *Saved article sheet, other action sheets · Interaction · Low*
- **Problem:** The sheet shows a grab handle (added earlier today), but the React Native `Modal` sheet can't be dragged down to close.
- **Fix:** Add drag-to-dismiss (a gesture handler), or remove the handle.

**48. Short Read's naming and length don't match** — *Short Read · Product Experience · Low*
- **Problem:** The tab is "Short Read" and the section is "Daily three", but the headline says "47 minutes of reading". 47 minutes isn't short.
- **Fix:** Cap the picks at a short budget (for example 15 minutes), or rename the section to fit its content.

**49. Short Read carousel has weak swipe cues** — *Short Read · Interaction · Low*
- **Problem:** The next card peeks only about 4 dp at the right edge, and the page dots are tiny. "swipe to browse" is the only cue.
- **Fix:** Let about 24 dp of the next card peek, and use bigger dots or a "1 / 3" counter on the card itself (it's already there, so drop the dots).

**50. "Read before" is unusual wording** — *Short Read segmented control · Usability · Low*
- **Problem:** "Unread / Read before" isn't standard wording.
- **Fix:** "Unread / Read".

**51. The level is shown three times** — *Profile · Visual Design · Low*
- **Problem:** The "16" circle, "LEVEL 16" and the "LV 16" pill all say the same thing. XP progress is shown twice too ("980 XP to level 17" and "620 / 1600 XP").
- **Fix:** One level marker and one XP line.

**52. The stats grid leaves an empty cell** — *Profile · Visual Design · Low*
- **Problem:** 8 tiles in a 3-column grid leave an empty slot in the last row.
- **Fix:** 2 columns × 4 rows, or add a 9th useful stat (minutes this week).

**53. "Card stages" is jargon** — *Profile · Usability · Low*
- **Problem:** "44 card stages" means nothing to a user.
- **Fix:** "44 card reviews passed", or explain it in a tooltip.

**54. The "Green - Desktop" accent leaks internal naming** — *Settings › Accent colour · Consistency · Low*
- **Problem:** One swatch is labelled "Green - Desktop", while the others are plain colour names.
- **Fix:** "Green", with a small note "matches the desktop app" if that matters.

**55. Text-size labels give no sense of scale** — *Settings › Text size · Usability · Low*
- **Problem:** "A−, A, A+, A++, A+++" show neither size nor relative scale.
- **Fix:** Render each "A" at its actual size, or use a slider with a live preview (see #26).

**56. Every empty state shows the same sparkles icon** — *Empty states · Visual Design · Low*
- **Problem:** The icon added today appears on every empty state, including "No matching items" and "Downloading your plans…", where sparkles sends the wrong message.
- **Fix:** Add an `icon` prop to `EmptyState` and pass a context-specific icon (search, cloud-download, …).

---

## Summary

| Severity | Count |
|---|---|
| Critical | 0 |
| High | 6 |
| Medium | 22 |
| Low | 28 |
| **Total valid findings** | **56** |

**Points: 56, so the 50-point bonus is earned.**

### Five most important improvements
1. **Reduce the bottom navigation to five tabs**, merging Books and Saved into Library and moving Short Read into Home (#1, #28).
2. **Fix contrast**: the `faint` colour, struck-through finished topics and the progress track (#3, #13, #31).
3. **Restructure Home around the next action**, putting Continue first and shrinking the heatmap (#6, #7, #8).
4. **Fix the plan creation flow**: a date picker and a keyboard-aware submit (#4, #5), plus human plan names on import (#2).
5. **Make the core learning actions explicit**: a labelled "Mark read" button, a safer "Don't show again", and a deck picker that looks tappable (#19, #20, #21).

### Overall assessment
The visual language is distinctive and largely coherent. The serif headings, warm paper palette, reading typography and plan covers give the app character, and the core loop (plans → read → flashcards) is all there. The weaknesses are **information architecture** (too many destinations, Home that looks back instead of forward, one giant Settings page), **accessibility** (one low-contrast colour used everywhere, small labels, no large-screen support) and **leftovers from import and development** (slug names, "Green - Desktop", file-format metadata). Most fixes are cheap and change shared components or tokens, not whole screens.

### Prioritized roadmap
- **Sprint 1 (tokens and quick wins, ~2 days):** #3, #31, #13, #28, #9, #12, #30, #42, #45, #50, #53, #54, #56
- **Sprint 2 (core flows, ~1 week):** #4, #5, #19, #20, #21, #2 (import name cleanup plus migration), #17, #16, #36
- **Sprint 3 (IA, ~1–2 weeks):** #1 (navigation restructure), #6–#8 (Home reorder), #23–#25 (Settings split, entry points, nav state), #22 (badge order)
- **Sprint 4 (platform polish):** #27 (rotation and large-screen layouts), #47 (draggable sheets), #14/#15 (row tap zones), then the remaining Low items.
