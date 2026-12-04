# Brief: Intermediate Accounting 1 plan (2026-12-04)

Read `Plans/agent-brief-plans.md` (file format, marker lines, rules) and `Plans/agent-brief-plans-2.md` (Mermaid/KaTeX allowed) first. Then follow the differences below.

## Plan
Name: **Intermediate Accounting 1**. Source: a 64-video playlist "IFA1-IFA64" (Intermediate Financial Accounting, US GAAP with IFRS differences noted). **Each video = one TOPIC; the topic name is the video title** (drop the "IFAn –" prefix and the trailing channel-style fluff, keep it readable, no `|`).
Folder: `Plans/guide-intermediate-accounting-1/`, files `NN-slug.md`, `_sections.txt` already exists (do not edit).

## Topic note: exactly these six headings
```
## 1. Concept Explained   (plain explanation, short everyday analogy first, then the substance; 150-300 words)
## 2. Formulas and Rules  (every formula in KaTeX $$..$$, plus journal-entry patterns and rule tables; list variable meanings)
## 3. Sample Problem      (a realistic exam-style problem with concrete numbers; state it fully; no answer here)
## 4. Solution            (step-by-step worked solution, with journal entries / tables / computed results. Verify ALL arithmetic with Python before writing it.)
## 5. Pitfalls            (3-5 bullets, mistake + fix)
## 6. Recall              (3-5 cards: "Q: ..." / "A: ..." with blank line between)
```
Journal entries as markdown tables (Account | Debit | Credit). Use fictional companies, USD. Target 450-900 words per topic. Where a topic is a video of several problems, pick the central one. Mermaid diagrams where useful (decision flows, timelines). Mark standards "(verify current version)" e.g. ASC 606, IFRS 15; mention US GAAP vs IFRS when the topic differs (inventory LIFO, impairment, PPE revaluation, development costs).

## Structure (rows)
Phases (level 1 MODULE, 80-200 word intro), sections optional (level 2 MODULE), topics level 3 TOPIC. Priority MUST/SHOULD/NICE. Phase list across all agents:
1 Foundations (IFA1-5), 2 Time Value of Money (6-12), 3 Financial Statements (13-19), 4 Revenue Recognition (20-28), 5 Cash and Receivables (29-34), 6 Inventory (35-41), 7 Investments (42-47), 8 Property Plant and Equipment (48-61), 9 Intangible Assets and Goodwill (62-64).
Use phase names like `Phase 4 - Revenue Recognition`. Put a phase marker row only for phases in your files.

## Check
From `D:\mylearn\Plans`: `python -X utf8 build_plan_csv.py guide-intermediate-accounting-1 _check-ia1-<letter>.csv`, fix all problems, then delete your scratch CSV. Do NOT build the final CSV, touch other plans, the app, or git. Report files, topic counts, uncertainties.
