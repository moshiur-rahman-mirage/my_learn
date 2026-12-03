# Brief: writing a learning plan guide (for agents)

You write Markdown source files that `Plans/build_plan_csv.py` turns into a CSV the user imports into
their Learning Tracker app. Read this whole brief, then look at 2–3 topics in
`Plans/guide-ielts-reading/00-orientation.md` and `Plans/guide-java-spring/01-java-foundations.md` to see the house style.

## File format

Each `guide-<plan>/NN-<slug>.md` file holds rows. Every row starts with a marker line:

```
@@ level | TYPE | name | description | PRIORITY
```

and everything after it, up to the next marker, is that row's Markdown note.
- `level`: 1 = phase, 2 = section, 3 = topic. `TYPE`: MODULE or TOPIC. `PRIORITY`: MUST / SHOULD / NICE (or empty on phases).
- A TOPIC must be a leaf (the next row may not be deeper).
- Never put a `|` character in the name or description (it splits the marker). Pipes inside the note body (tables) are fine.
- No text before the first marker in a file. Code fences must be balanced.
- File names sort in phase order: `01-...md`, `02-...md`, ...

## Note content

**MODULE rows** (phases/sections): a short intro, 80–200 words: what this part covers, why it matters, how the topics connect. No required sections.

**TOPIC rows** must contain these six headings, spelled exactly like this (the build checks it, see `_sections.txt` in the folder):

```
## 1. In Simple Words
## 2. How It Works
## 3. Worked Example
## 4. Pitfalls
## 5. Try It
## 6. Recall
```

1. **In Simple Words**: lead with an everyday **analogy** and map its parts onto the concept (the user loves analogies; skip one only if it would be forced). Then 2–4 plain sentences.
2. **How It Works**: the real substance: mechanics, rules, formulas, steps, comparison tables. This is the longest section.
3. **Worked Example**: concrete numbers, a query, code, a config or a scenario, worked through to the result. Code must be correct and realistic. If you show output, it must match what the code produces.
4. **Pitfalls**: 3–6 bullets with common mistakes and misconceptions, each with the fix.
5. **Try It**: 1–3 exercises the learner can actually do, with a short answer or hint in a `<details><summary>Answer</summary> … </details>` block.
6. **Recall**: 3–5 flashcards, each as two lines `Q: …` then `A: …`, with a blank line between cards. Answers are 1–2 sentences. The app turns these into spaced-repetition cards.

Target is **450–900 words per topic**: substantial, but not padded. Use tables where they help comparison.

## Rules

- Write original explanations. Don't copy text from books, courses or vendor docs.
- Be accurate. When something is version-, law- or country-specific, say so. Mark anything that changes fast with "(verify current version)" and don't invent precise numbers you aren't sure of.
- Use one fictional **running example** per plan, named in your section of the brief, so topics build on each other.
- Use plain, direct English. No filler like "In today's fast-paced world".
- Cross-link sparingly in prose ("see *Window Functions*") and never with markup the app doesn't support.

## Check your work

From `D:\mylearn\Plans` run:

```
python -X utf8 build_plan_csv.py guide-<plan> <scratch>.csv
```

Use a scratch output name such as `_check-<plan>.csv`, delete it afterwards, and never overwrite the real CSVs in `Plans/`. The build prints problems (missing sections, unbalanced fences, TOPIC with children) and exits 1. Fix them all. If you write code, run it where you can (Python with `python -I`, SQL with `sqlite3` via Python), and fix any output that doesn't match.

When you finish, report the files you wrote, the topic count, and anything you couldn't verify.
