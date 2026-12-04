# Addendum: 5 enterprise plans (2026-12-03)

First read `Plans/agent-brief-plans.md` completely (file format, six headings, rules, build check). This addendum adds to it.

## Diagrams, charts and math are wanted

The phone and desktop render Mermaid and KaTeX (device-tested). Use them wherever they beat prose:
- ` ```mermaid ` blocks: flowchart, sequenceDiagram, classDiagram, stateDiagram-v2, erDiagram, pie, gantt, quadrantChart, journey, timeline, mindmap. Keep each block simple and **valid** (a broken one shows "Diagram error"). Use plain ASCII labels, quote labels with parentheses or special characters (`A["Order (draft)"]`), no HTML in labels.
- KaTeX: `$inline$` and `$$display$$` for formulas (NPV, ROI, RICE score, risk = likelihood x impact, etc.).
- Aim for at least one diagram in most topics, in How It Works or Worked Example. Use tables for comparisons. Use charts (pie, quadrantChart, gantt) where numbers or schedules appear.
- Code (SQL, Python, YAML, XML) goes in fenced blocks with a language tag. Run what you can.

## Plan size and structure

Each plan: 5-7 phases (level 1 MODULE), sections (level 2 MODULE), topics (level 3 TOPIC). Aim for 28-40 topics per plan, ordered so that topics build on each other. Cover every bullet the user listed for that plan, then add the sensible prerequisites and a **capstone phase** that applies everything to the running example. Every TOPIC has the six headings and 450-900 words. Mark priorities honestly (MUST / SHOULD / NICE).

The learner is a software/ERP-oriented technical lead in Bangladesh (works with Odoo-style ERP, Java/Spring, PostgreSQL). Where useful, relate examples to that world (BDT, VAT, local regulation such as Bangladesh Bank or BFRS only if you are sure; otherwise mark "verify"). Keep the analogies coming: the user loves them.

## Output

Write sources to `Plans/guide-<plan>/NN-<slug>.md` plus a copy of `_sections.txt` (same six headings as in `guide-devops-k8s/_sections.txt`). Build with a scratch name (`_check-<plan>.csv`), fix every problem, delete the scratch file. Then build the real CSV: `python -X utf8 build_plan_csv.py guide-<plan> <plan>-plan.csv`. Report files, topic counts, and what you could not verify. Do not touch other plans, the mobile app or git.

## The five plans

1. **erp-architecture** (`guide-erp-architecture`, CSV `erp-architecture-plan.csv`) - ERP Solution Architecture & Enterprise Systems: ERP architecture and business process modelling; multi-company and multi-currency architecture; Finance, SCM, HR, CRM integration; ERP implementation methodology; data migration and master data governance; enterprise integration patterns. Running example: **Meghna Foods Ltd**, a Dhaka food manufacturer with 3 legal entities, BDT plus USD/EUR trading, rolling out an ERP.
2. **business-analysis** (`guide-business-analysis`, CSV `business-analysis-plan.csv`) - Business Analysis & Process Management: BPMN 2.0; business process reengineering; requirements engineering; gap analysis and fit-gap analysis; functional specification; UAT and acceptance criteria. Running example: **Padma Pharma Distribution** order-to-cash redesign.
3. **it-grc** (`guide-it-grc`, CSV `it-grc-plan.csv`) - IT Governance, Risk & Compliance: COBIT; ITIL 4; ISO 27001; IT risk management; internal controls and audit; change and release governance. Running example: **Jamuna Bank Tech** (fictional fintech/bank IT department). Mark standard versions "(verify current version)".
4. **data-engineering** (`guide-data-engineering`, CSV `data-engineering-plan.csv`) - Data Engineering & Analytics Architecture: advanced SQL and PostgreSQL; ETL/ELT; data warehouse and lakehouse; data modelling; data pipelines; enterprise reporting architecture. Running example: **Meghna Foods analytics platform** (sales, inventory, production). Complements the existing BI Analyst and AI Engineering plans, so do not repeat basic SQL or BI dashboards; go deeper. Verify SQL with PostgreSQL if available, otherwise with Python sqlite3 where the syntax is shared, and say which.
5. **product-management** (`guide-product-management`, CSV `product-management-plan.csv`) - Product Management for Technical Leaders: product strategy; roadmap development; stakeholder management; prioritisation frameworks (RICE, WSJF, MoSCoW, Kano, value vs effort); product metrics and KPIs; ROI and business cases (NPV, payback, IRR with worked numbers; check the arithmetic with Python). Running example: **ShopSetu**, a fictional B2B ordering app.
