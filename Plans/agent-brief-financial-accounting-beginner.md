# Brief: Financial Accounting Beginner plan (2026-12-04)

Read `Plans/agent-brief-plans.md` (file format, marker lines, rules) and `Plans/agent-brief-plans-2.md` (Mermaid/KaTeX allowed) first. Then follow the differences below.

## Plan
Name: **Financial Accounting Beginner**. Source: a 54-video playlist "FA1-FA54" for absolute beginners (US GAAP basics). **Each video = one TOPIC; topic name = video title** (drop the "FAn -" prefix and subtitle fluff like "Step-by-Step Accounting Tutorial"; no `|`).
Folder: `Plans/guide-financial-accounting-beginner/`, files `NN-slug.md`, `_sections.txt` already exists (do not edit).
Audience is a complete beginner: plain language, define every term, small round numbers, every analogy welcome.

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
Phases (level 1 MODULE, 80-200 word intro), topics level 3 TOPIC (sections optional). Priority MUST/SHOULD/NICE. Phases across all agents:
1 Accounting Basics and Statements (FA1-6), 2 Recording Transactions (7-11), 3 Adjusting and Closing (12-17), 4 Bank Reconciliation and Receivables (18-23), 5 Merchandising and Inventory (24-35), 6 Long-Term Assets (36-38), 7 Bonds (39-43), 8 Shareholders Equity (44-46), 9 Cash Flow Statement (47-50), 10 Financial Analysis (51-54).
Name phases like `Phase 4 - Bank Reconciliation and Receivables`; include marker rows only for phases in your files.

## Check
From `D:\mylearn\Plans`: `python -X utf8 build_plan_csv.py guide-financial-accounting-beginner _check-fab-<letter>.csv`, fix all problems, then delete your scratch CSV. Do NOT build the final CSV, touch other plans, the app, or git. Report files, topic counts, uncertainties.
