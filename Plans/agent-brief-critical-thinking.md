# Brief: Critical Thinking & Metacognition study notes (for agents)

You fill in Markdown study notes in `Plans/guide-critical-thinking/*.md`. `Plans/build_plan_csv.py` turns
them into `critical-thinking-plan-notes.csv`, which the user imports into their Learning Tracker app. The
course design is in `Plans/critical-thinking-syllabus.md`. Read §3 there for the phase and week you are working on.

## What is already there (do not change it)
The files are generated skeletons. Every row starts with a marker line `@@ level | TYPE | name | description | PRIORITY`.
- **Never edit marker lines, `# headings` or the `> **Source:** / > **What to read:** / > **Exercise** / > **Uses:** / > **Setup:** / > **Note:**` quote block.**
- Replace each `<!-- WRITE ... -->` placeholder with content (see below). Delete the `<!-- PLAN EXERCISE: ... -->`
  comment once you have used it: it tells you the exercise the plan sets for that row, and that exercise must appear in your note.
- When done, no `<!--` may remain in your files.
- Never use `|` in a marker line. Tables in note bodies are fine.

## Who the reader is
A busy software engineer (backend/Java/Spring, also building a Vue and mobile app), studying alone at 3–4 h/week.
They want to become a **better thinker and learner**, not to memorise terminology. **They love analogies**:
open every reading note's Big Picture with an everyday analogy and map its parts onto the idea.

**Running example character:** use **Tanvir**, a backend engineer who has recently become a team lead at a
mid-sized product company. Tanvir is also managing personal finances and learning new skills. Use him in the
Apply It sections and practice worked examples: his sprint estimates, code reviews, incidents, design debates,
hiring, a job-offer decision, investment choices, health-news claims. Keep him realistic, not a caricature.

## Accuracy rules (most important)
These notes summarise real books and papers from your own knowledge. The reader may trust them instead of the source.
1. **Summarise only what you are confident the source actually says.** For famous ideas (WYSIATI, base-rate
   neglect, Rapoport's rules, Brier scores, leverage points…) write fully. If you are unsure whether a detail is in
   *this* chapter, describe the idea without claiming the chapter says it, or write "(check in the chapter)".
2. **No invented quotations, page numbers, statistics or study results.** Paraphrase. Quote only very short,
   famous lines you know verbatim (e.g. Feynman: "The first principle is that you must not fool yourself — and you
   are the easiest person to fool."). When in doubt, paraphrase.
3. **Flag contested or failed-to-replicate findings** in "Read It Critically": priming and ego depletion, the
   popular Dunning–Kruger curve, the "10,000 hours" simplification, learning styles, power posing, and so on.
4. Do not reproduce long passages from any copyrighted text. Write everything in your own words.
5. The notes must also **teach the idea on their own** for a reader who can't get the book, while making clear
   that reading the source is better.

## Style
- Plain, warm, precise English. Short paragraphs (2–4 sentences). Explain any technical term the first time you use it.
- No filler, no hype, no "In today's fast-paced world". Keep jargon low without losing depth.
- Use `###` subheadings, short tables and bullet lists where they help. Bold the key terms sparingly.
- Connect ideas across weeks ("this is the same failure as WYSIATI in Week 2"). That spiral is the point of the course.

## Reading notes (every TOPIC whose name does NOT start with "Practice")
Replace `<!-- WRITE -->` with exactly these six sections, which the build checks (`_sections.txt`):

```
## 1. Why It Matters
## 2. Big Picture
## 3. Key Ideas
## 4. Apply It
## 5. Read It Critically
## 6. Recall
```

1. **Why It Matters** (60–120 words): what problem in real thinking this reading solves, and where it sits in the course.
2. **Big Picture** (100–180 words): an everyday analogy, mapped explicitly onto the idea, plus the thesis of the reading in 2–3 sentences.
3. **Key Ideas** (500–1,000 words for Essential/Recommended rows, 300–600 for Optional): the substance, as real study notes.
   Use `###` per chapter or per key idea. Give definitions, the mechanism (why it happens), the classic example or
   study (accurately), and what to do about it. Include one small table or list where it clarifies.
4. **Apply It** (150–300 words): a short Tanvir scenario showing the idea at work in an engineering, leadership or
   personal decision. Then the plan's exercise (from the PLAN EXERCISE comment), rewritten as clear numbered steps.
   End with one **metacognitive reflection prompt** in italics.
5. **Read It Critically** (80–200 words): the source's limits: what is contested, what didn't replicate, what
   the author over-generalises, who disagrees. Then one **Think about it** question with a model answer in
   `<details><summary>Model answer</summary>` … `</details>` (blank line after the `<summary>` line).
6. **Recall** (6–10 cards for Essential/Recommended, 4–6 for Optional) in this exact format, with a blank line between cards:
   ```
   Q: question
   A: answer
   ```
   Test understanding and application, not just definitions ("Why does X happen?", "What would you do if…?").

## Practice / assessment notes (TOPIC names starting with "Practice —")
These are exempt from the section check. Replace `<!-- WRITE -->` with:
- `## Goal`: 1–2 sentences.
- `## Steps`: numbered, concrete, time-boxed. It must include the plan's exercise.
- `## Template`: a copy-paste template (Markdown table or fenced text block) where one makes sense.
- `## Worked Example`: a short, realistic Tanvir example (150–300 words) showing what a good answer looks like.
- `## Reflect`: 3–4 metacognitive questions.
- `## What Good Looks Like`: a short rubric or checklist (for Mastery Checks use the plan's scoring criteria, 0–2 each).
Length 350–700 words (Mastery Checks and the Capstone may run to 1,000).

## Phase and week overviews (MODULE rows)
- `<!-- WRITE: phase intro -->` (150–250 words): the phase's big question, a guiding analogy, how its weeks build on each other, and what the reader will be able to *do* by the end.
- `<!-- WRITE: week overview -->` (100–200 words, after the generated table): the week's guiding question, how the
  items connect, a suggested order across 3–4 sessions, and a **Start-of-week recall** prompt (2–3 questions on the
  previous week, answered without notes). For Week 1, replace the recall prompt with a setup checklist.

## Sample reading note (the standard to match)
This is the finished note for the first topic in `01-foundations.md`. Agent A pastes it in place of that
topic's `<!-- PLAN EXERCISE -->` and `<!-- WRITE -->` lines.

````markdown
## 1. Why It Matters
Most people assume critical thinking is a general muscle: train it once and use it everywhere. If that were true, a weekend course on fallacies would make you a better engineer, investor and voter all at once. Willingham's essay explains why it rarely works that way. Its conclusion shapes this entire course: every tool you learn will be practised on *your own* domains and recurring decisions, not on abstract puzzles.

## 2. Big Picture
**Analogy: critical thinking is like cooking, not like a kitchen knife.** A knife is a general tool: once you own it, it works on any vegetable. Cooking is different. Knowing that "you should balance flavours" doesn't help much if you don't know what the ingredients taste like. A great Bengali home cook is not automatically good at French pastry. The general principles are real, but they only work when combined with knowledge of the particular ingredients.

Willingham argues that thinking skills behave like cooking. Strategies such as "consider the other side" or "look for evidence" are real and worth learning. But whether you can *use* them depends heavily on what you know about the domain in front of you. Practice must therefore happen inside domains.

## 3. Key Ideas

### Critical thinking is not a free-floating skill
Willingham, a cognitive scientist, treats critical thinking as a family of activities: reasoning, making judgements and decisions, and solving problems. His central claim is that these do not behave like a skill such as riding a bicycle, which works the same everywhere. People who think critically in one area often fail to do so in another, even soon after being taught.

### Surface structure hides deep structure
One reason is that we notice a problem's **surface** (its story, its setting) before its **deep structure** (the principle needed to solve it). Classic analogy experiments in psychology show this: people who have just read a story whose solution is to converge forces from several directions often fail to apply the same idea to a medical problem with a different "cover story", unless someone hints that the two are related. Studies of physics experts and novices show the same pattern. Experts sort problems by underlying principle; novices sort them by the objects mentioned. Seeing deep structure is largely a product of **domain knowledge and experience**.

| What you see | Novice | Expert |
|---|---|---|
| Problem features noticed | Surface (story, objects) | Deep structure (principle) |
| Source of the difference | — | Knowledge built through practice |

### Knowledge and thinking are intertwined
Even a well-learned strategy needs knowledge to run. "Think of alternative explanations" only helps if you can think of plausible alternatives, and that requires knowing the field. Willingham notes that scientific reasoning in particular depends on knowing the content: you cannot design a good test of a hypothesis you don't understand.

### Strategies still help, but only modestly
Willingham does not say teaching thinking is useless. Explicitly taught **metacognitive strategies** (reminders to look at a problem from several sides, to check your reasoning, to plan) do produce gains. But the gains are modest. They depend on learners recognising *when* a strategy applies, and on having the knowledge to carry it out. Practice across many examples helps people recognise the deep structure.

### Implications for a self-learner
- Learn the general strategies, but practise them **inside domains you know** (for you: software engineering, leadership, personal finance).
- **Deliberately vary the surface** of practice problems so you learn to spot the deep structure.
- Keep building **domain knowledge**: it is part of thinking well, not separate from it.
- Make the strategy explicit and **cue yourself to use it** (checklists, journal prompts), because remembering to apply it is half the battle.

## 4. Apply It
Tanvir completes an online course on logical fallacies and feels sharper. A week later, in a design review, a senior colleague argues: "Every company that moved to microservices scaled successfully, so we should too." Tanvir senses something is off but can't say what. It is survivorship bias: we hear only about the companies that succeeded. He knows the term, but the setting (architecture, a respected colleague, time pressure) looked nothing like the course examples. The knowledge was there; the transfer wasn't.

**Your exercise:**
1. Write half a page: "Which two domains will I practise in?" (for example, software engineering and personal finance).
2. For each domain, list three recurring decisions or disagreements (estimates, technology choices, code-review disputes, spending or investment choices).
3. Keep this list at the front of your Thinking Journal. Every exercise in the course should use items from it.

*Reflection: think of an area where you are an expert. What do you notice there in seconds that a newcomer would miss? How did you learn to notice it?*

## 5. Read It Critically
The essay is written for teachers and is about classroom instruction. Its picture of "modest gains" comes from studies of students, not working professionals, and later research on argument mapping and deliberate practice (Week 7) is somewhat more optimistic about trainable reasoning. Some researchers also argue that general dispositions, such as the willingness to reflect, do transfer more than specific skills do. Read the essay as a strong warning against generic training, not as proof that general skills don't exist.

**Think about it:** If thinking skills depend on domain knowledge, why bother with a general critical-thinking course at all?

<details><summary>Model answer</summary>

Because general strategies are still real and do help modestly, and they give you vocabulary and checklists that you can deliberately apply inside each domain. The point is not to abandon general training but to pair it with practice in specific domains: learn the tool once, then rehearse it on varied, real problems from your own work so you learn to recognise when it applies.
</details>

## 6. Recall
Q: What is Willingham's central claim about critical thinking?
A: It is not a general skill that works in any context; it depends heavily on domain knowledge and practice.

Q: What is the difference between surface structure and deep structure?
A: Surface structure is a problem's story and objects; deep structure is the underlying principle needed to solve it. Novices notice the first, experts the second.

Q: Why do people often fail to apply a strategy they have just learned?
A: The new problem looks different on the surface, so they don't recognise that the same deep structure (and strategy) applies.

Q: Does teaching metacognitive strategies work, according to Willingham?
A: Yes, modestly. Learners must recognise when to use them and have enough knowledge to carry them out.

Q: Why does "think of alternative explanations" depend on knowledge?
A: You can only generate plausible alternatives if you know enough about the domain.

Q: What are two practical implications for a self-learner?
A: Practise thinking tools inside your own domains, and vary the surface of practice problems so you learn to spot the deep structure.

Q: In the cooking analogy, what plays the role of the ingredients?
A: Domain knowledge: the specific facts and experience that general thinking principles must work with.
````

## Workflow and checks
1. Read this brief, `critical-thinking-syllabus.md` §3–5, and your assigned file(s) in full.
2. Write one file at a time. Rewrite the whole file with Write, keeping every marker, heading and quote block exactly as it was.
3. After each file, run from `Plans/`: `python -X utf8 build_plan_csv.py guide-critical-thinking critical-thinking-plan-notes.csv`.
   Errors about *other* agents' files that still have placeholders are expected only as missing sections. Make sure **your** files report none.
   Also check: `grep -n "<!--" guide-critical-thinking/<your file>` must print nothing.
4. Do not edit files that are not assigned to you, the build script, or the CSVs.
5. Report: files done, topic count, approximate word count, and any facts you were unsure about and flagged.
