@@ 1 | MODULE | Phase 10 — Career Development | Portfolio, job search and growth |
# Phase 10: Career Development

Skills alone don't get you hired; evidence of skills does. This phase turns everything you built in Phases 1–9 into proof an employer can see, then prepares you for the job search and for growing after you land the role.

Four sections:

1. **Building Your Portfolio**: an end-to-end analytics project, a dashboard and a data pipeline, all public and well explained.
2. **Professional Development**: certifications worth considering and networking that doesn't feel fake.
3. **Job Preparation**: resume, portfolio presentation, interviews and salary negotiation.
4. **Community & Growth**: communities, competitions, open source and conferences.

The **ShopLite** example becomes your portfolio centrepiece: a fictional online home-goods store with `orders`, `order_items`, `customers`, `products` and `marketing_spend`. You can generate realistic synthetic data for it, or swap in a public dataset with the same shape (for example a public e-commerce dataset on Kaggle or Google BigQuery's public data; check the licence before using any dataset).

Templates in this phase are starting points. Replace every bracket with your real work, and never claim results you didn't achieve. Salary figures are not given here because they vary hugely by country, city, industry and year; the negotiation topic shows how to research them.

@@ 2 | MODULE | Building Your Portfolio |  | MUST
# Building Your Portfolio

A portfolio is a set of public projects that shows how you think and work: the business question, the messy data, the decisions you made, and the result. For career changers and juniors it often matters more than the CV, because it lets a hiring manager see skills directly.

**Shared analogy: an architect's portfolio.** Nobody hires an architect from a list of software they know. They look at buildings: the brief, the plans, the finished result, and why choices were made.

Three topics map to the three things BI hiring managers want to see. **End-to-end Analytics Project**: one question taken from raw data to recommendation. **Dashboard Design**: a polished, usable dashboard that follows the design rules from Phase 8. **Data Pipeline Design**: evidence you can model data and automate its flow, with dbt and an orchestrator. One strong ShopLite project can cover all three, which is better than ten shallow tutorial copies.

@@ 3 | TOPIC | End-to-end Analytics Project |  | MUST
# End-to-end Analytics Project

## 1. In Simple Words
**Analogy: a cooking show that films everything.** Not just the final plated dish, but choosing ingredients, the burnt first attempt, the fix, and the tasting. Viewers trust the chef because they saw the whole process.

| Cooking show | Portfolio project |
|---|---|
| Choosing the dish | Business question |
| Ingredients from the market | Raw data |
| Prep and cooking | Cleaning, modelling, analysis |
| Fixing the burnt sauce | Documented problems and decisions |
| Plated dish and tasting | Recommendation and dashboard |

An end-to-end project takes one business question from raw data to a recommendation, and shows every step clearly enough that a reviewer can follow your reasoning.

## 2. How It Works
**What makes a project stand out**
- A **business question**, not a dataset tour ("Which acquisition channel brings customers who are still buying after 6 months?").
- **Messy, realistic data** and documented cleaning decisions.
- **Several skills**: SQL, modelling, statistics, visualisation, written communication.
- **A clear recommendation** with impact and caveats.
- **Reproducible**: code in a repository, instructions to run, data or a generator script.

**Project structure (repository)**

```text
shoplite-analytics/
  README.md              question, findings, screenshots, how to run
  data/                  small sample or generator script
  sql/ or dbt/           staging and mart models
  notebooks/             exploratory analysis
  dashboard/             screenshots and link to the live dashboard
  docs/                  data dictionary, decisions log
```

**The README is the project** for most reviewers. Many will spend only a few minutes on it, so the top must carry the result.

**Portfolio project brief template**

| Section | Content |
|---|---|
| Title | One line with the finding |
| Business question | What decision does this support, for whom? |
| Data | Sources, size, time range, how generated or where from, licence |
| Approach | Steps and tools (SQL, dbt, Python, BI tool) |
| Key findings | 3 bullets with numbers |
| Recommendation | Action, expected impact, caveats |
| Limitations and next steps | What you'd do with more time or data |
| How to run | Commands to reproduce |

## 3. Worked Example
**Brief: "ShopLite: app-acquired customers retain better, but paid social customers churn fast"**

- **Business question**: The marketing lead must cut 20% of spend next quarter. Which channels bring customers worth keeping?
- **Data**: synthetic ShopLite data generated with a Python script: 50,000 orders, 12,000 customers, 24 months, plus daily `marketing_spend` by channel. Deliberate quality issues added (duplicate orders, mixed-case channels, missing amounts) to show cleaning.
- **Approach**: load to DuckDB or PostgreSQL; dbt staging and mart models (`fct_orders`, `dim_customer` with acquisition channel); cohort retention SQL (Phase 7); CAC and 6-month gross profit per customer by channel; dashboard in Power BI or Tableau Public.
- **Key findings** (from the synthetic data): 6-month retention by acquisition channel; 6-month gross profit per customer vs CAC; which channel has the weakest ratio.
- **Recommendation**: cut the weakest channel first, with the expected effect on new customers and profit, and an A/B or holdout test to confirm.
- **Limitations**: synthetic data; last-touch attribution only; no returns data.

README top section:

```text
# ShopLite Customer Value by Channel
Question: Which marketing channels bring customers worth paying for?
Answer: [one sentence with the main finding and number]
Recommendation: [action + expected impact]
Live dashboard: [link]   Tools: SQL, dbt, DuckDB, Python, Tableau Public
```

Fill the brackets only with numbers your project actually produced.

## 4. Pitfalls
- **Tutorial clones.** The Titanic or a famous dashboard tutorial says "I followed steps". Pick an original question, even on a common dataset.
- **No business question.** "Exploratory analysis of sales data" shows tools, not thinking.
- **Hiding the result.** A reviewer who has to run a notebook to find the conclusion won't. Put it at the top of the README.
- **Unreadable code.** Format SQL, name models clearly, comment non-obvious logic.
- **Confidential data.** Never publish an employer's data, even "anonymised". Use synthetic or public data.

## 5. Try It
1. Write a one-sentence business question for a ShopLite project about discounts.
2. List three deliberate data issues you could add to synthetic ShopLite data to demonstrate cleaning.

<details><summary>Answer</summary>

1. Example: "Do customers whose first order used a discount code spend less over the next 12 months than full-price customers?"
2. Duplicate order rows, inconsistent channel spelling (`Web`, `web`), missing or negative amounts, orders before signup dates, test orders with an internal email domain.
</details>

## 6. Recall
Q: What should an end-to-end portfolio project start with?
A: A specific business question tied to a decision, not a dataset.

Q: Why is the README the most important file?
A: Most reviewers only skim it, so it must state the question, finding and recommendation at the top.

Q: What sections belong in a portfolio project brief?
A: Title, business question, data, approach, findings, recommendation, limitations and how to run.

Q: Why should you not use employer data in a portfolio?
A: It is confidential and may contain personal data; use synthetic or properly licensed public data.

@@ 3 | TOPIC | Dashboard Design |  | MUST
# Dashboard Design

## 1. In Simple Words
**Analogy: a shop window.** It shows a few of the best items, beautifully arranged, with prices clear, so passers-by understand the shop in seconds and want to walk in.

| Shop window | Portfolio dashboard |
|---|---|
| A few best items | A focused set of visuals |
| Clear price tags | Clear labels and context |
| Understood from the street | Understood without explanation |
| Invitation to come in | Link to the full project |

A portfolio dashboard is a public, polished dashboard that demonstrates your design judgement and tool skills to employers. The design principles are the same as in Phase 8's *Dashboard Design*; here the focus is on showcasing them.

## 2. How It Works
**Where to publish** (free tiers and features change; verify current version)
- Tableau Public: free public hosting, a large gallery, widely viewed by recruiters.
- Power BI: "Publish to web" may be restricted by organisation settings; many people share screenshots, a video walkthrough or the `.pbix` file in a repository.
- Looker Studio: free, shareable by link.
- Open-source tools (Metabase, Superset, Evidence, Streamlit) deployed on a free host, or screenshots in the repository.

**What reviewers look for**
1. A clear audience and purpose written on the dashboard.
2. KPI row with context (vs target or last period).
3. Sensible chart choices; no 3D, no rainbow colours.
4. Consistent formatting and alignment.
5. Useful interactivity: filters, drill-down, tooltips.
6. Correct numbers (they will check a total if your data is public).
7. A short "how to read this" note and data source.

**Show the thinking around the dashboard**
- A design brief: audience, questions, metrics, layout sketch.
- Before/after images if you iterated.
- A 2–3 minute video walkthrough.

**Build two styles** if you can: one executive (few KPIs, clear story) and one analytical (filters, exploration). It shows range.

## 3. Worked Example
**ShopLite Executive Sales Dashboard (portfolio version)**

Design brief, placed in the project's `dashboard/README.md`:

| Item | Content |
|---|---|
| Audience | ShopLite leadership, weekly review |
| Questions | Are we on track vs plan? Which channels and categories drive change? Is customer retention improving? |
| KPIs | Net revenue vs plan, orders, AOV, repeat customer rate; each with change vs last year |
| Layout | KPI row; revenue trend with 7-day MA vs last year; channel bar chart; category table with margin; cohort retention heatmap |
| Filters | Date range, country, channel |
| Data | Synthetic ShopLite data, 24 months; definitions page linked |

Polish checklist before publishing:
- Title states purpose: "ShopLite weekly performance: are we on plan?"
- Every chart has an action title or clear label, units and date range.
- One accent colour for "this year", grey for "last year".
- Colour-blind-safe palette; status shown with arrows as well as colour.
- Footer: "Synthetic data generated for portfolio purposes. Revenue = completed orders excl. shipping."
- Tested at the size reviewers see (laptop screen) and on the tool's mobile layout if available.

On the portfolio page, place the dashboard image first, then three bullets: what question it answers, one design decision you made and why ("replaced a pie chart with a sorted bar chart because categories were close in size"), and the link.

## 4. Pitfalls
- **Over-decoration.** Backgrounds, icons and gradients distract. Clarity impresses more.
- **No context on KPIs.** Numbers without comparison show weak design judgement.
- **Broken or private links.** Test links logged out, in a private browser window.
- **No explanation.** A dashboard alone doesn't show why you made choices. Add a brief and a short write-up.
- **Copying a gallery design exactly.** Reviewers recognise popular templates. Take inspiration, build your own.

## 5. Try It
1. Write the three bullets you would place under your ShopLite dashboard image.
2. Name two checks to run on a dashboard before sharing its public link.

<details><summary>Answer</summary>

1. Example: "Answers: is ShopLite on plan and what drives the gap?"; "Design choice: cohort heatmap instead of 12 line charts, so retention changes stand out"; "Built with dbt models on DuckDB and Tableau Public. Link."
2. Open the link logged out; check a total against the source; check filters reset correctly; check readability at laptop size.
</details>

## 6. Recall
Q: What should a portfolio dashboard state on its face?
A: Its audience and purpose, with clear KPIs, context and the data source.

Q: Why include a design brief with a portfolio dashboard?
A: It shows your reasoning about audience, questions and layout, not just the tool output.

Q: How should you test a public dashboard link?
A: Open it logged out or in a private window to confirm others can see it.

Q: Why build both an executive and an analytical dashboard?
A: It shows you can design for different audiences and purposes.

@@ 3 | TOPIC | Data Pipeline Design |  | SHOULD
# Data Pipeline Design

## 1. In Simple Words
**Analogy: a model railway layout.** Anyone can put a train on a track. A good layout shows planning: stations, junctions, signals and a timetable so trains run in the right order without crashing.

| Model railway | Portfolio pipeline |
|---|---|
| Stations | Raw, staging and mart layers |
| Tracks between stations | Transformations |
| Signals | Tests and quality checks |
| Timetable | Orchestration schedule |
| Layout plan on the wall | Architecture diagram and README |

A portfolio pipeline project shows that you can move and model data reliably: ingest raw data, transform it with tested models, schedule it, and document the design. It signals readiness for analytics engineering or senior BI work.

## 2. How It Works
**A realistic, low-cost stack for a portfolio**

| Layer | Option | Why |
|---|---|---|
| Source | Python script generating ShopLite data daily, or a public API | Fresh data every run |
| Storage | DuckDB (local file) or PostgreSQL; a cloud free tier if you want cloud experience | Free and simple |
| Transform | dbt Core with the matching adapter | Industry standard, tests and docs |
| Orchestrate | GitHub Actions on a schedule, or Airflow/Dagster locally | Shows automation |
| Quality | dbt tests, source freshness | Shows reliability thinking |
| Serve | BI tool or a simple app on the mart | Closes the loop |

**What to demonstrate**
- Layered models (staging → intermediate → marts) and a star schema (Phase 9).
- Idempotent, incremental loads.
- Tests on keys and accepted values; at least one custom test (for example, line totals match order totals).
- Documentation: dbt docs with descriptions; an architecture diagram.
- CI: run `dbt build` on every pull request.
- A decisions log: why DuckDB, why incremental, how late data is handled.

**Architecture diagram** in the README (text or image):

```text
generate_data.py --> raw.orders, raw.order_items, raw.customers, raw.products, raw.marketing_spend
        |                       (DuckDB file)
        v
dbt: staging (stg_*) --> marts (fct_order_items, dim_customer, dim_product, dim_date, mart_marketing_daily)
        |                       tests + docs
        v
Dashboard (Tableau Public / Metabase)
Schedule: GitHub Actions daily 06:00 UTC -> python generate_data.py && dbt build
```

## 3. Worked Example
A minimal scheduled pipeline using GitHub Actions to regenerate data and run dbt with DuckDB. This is illustrative: check action versions and adapter names when you set it up.

```yaml
# .github/workflows/daily.yml
name: daily-pipeline
on:
  schedule:
    - cron: "0 6 * * *"        # 06:00 UTC daily
  workflow_dispatch: {}         # allow manual runs
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-python@v5
        with:
          python-version: "3.12"
      - run: pip install dbt-duckdb
      - run: python generate_data.py --days 1
      - run: dbt build --profiles-dir .
```

README "Design decisions" section:

| Decision | Reason |
|---|---|
| DuckDB file instead of a cloud warehouse | Free, fast, reproducible on any laptop |
| `fct_order_items` incremental with a 3-day lookback | Handles late status changes without full rebuilds |
| `accepted_values` on order status | Catches new source statuses before they distort revenue |
| Singular test `assert_order_totals_match_lines` | Accuracy check from Phase 8 |
| Surrogate keys via `dbt_utils.generate_surrogate_key` | Stable keys across rebuilds |

What the reviewer sees: a green workflow history, a dbt docs lineage graph screenshot, test results, and a dashboard fed by the marts.

## 4. Pitfalls
- **Over-engineering.** Kafka, Kubernetes and five tools for 50,000 rows signal poor judgement. Choose tools that fit the scale and explain why.
- **No tests.** A pipeline without tests looks like a script. Add key, relationship and business-rule tests.
- **Secrets in the repository.** Never commit passwords or API keys. Use the CI platform's secrets store.
- **Undocumented decisions.** The reasoning is what interviewers ask about. Keep a decisions log.
- **Nothing runs.** Make sure a reviewer can reproduce it in a few commands, and keep the scheduled run green.

## 5. Try It
1. Write the SQL for the singular dbt test `assert_order_totals_match_lines`, returning failing orders.
2. Name two things a reviewer can check quickly to see your pipeline is reliable.

<details><summary>Answer</summary>

1. A singular test fails if it returns rows:

```sql
select o.order_id, o.total_amount_usd, i.items_total_usd
from {{ ref('fct_orders') }} o
join (
    select order_id, sum(qty * unit_price) as items_total_usd
    from {{ ref('stg_order_items') }}
    group by order_id
) i on i.order_id = o.order_id
where abs(o.total_amount_usd - i.items_total_usd) > 0.01
```

2. The workflow run history (green daily runs) and dbt test results or docs lineage graph.
</details>

## 6. Recall
Q: What does a portfolio pipeline project demonstrate?
A: That you can ingest, model, test, schedule and document data reliably.

Q: Why keep a decisions log in the README?
A: Interviewers ask why you chose tools and designs; the log shows judgement, not just output.

Q: What is a low-cost stack for a portfolio pipeline?
A: A Python data generator, DuckDB or PostgreSQL, dbt Core, and a scheduler such as GitHub Actions.

Q: How should secrets be handled in a public pipeline repository?
A: Store them in the CI platform's secrets store, never in the code.

@@ 2 | MODULE | Professional Development |  | SHOULD
# Professional Development

After the portfolio, two levers speed up a BI career: credentials that help your CV pass screening, and relationships that bring opportunities and advice.

**Shared analogy: a driving licence and a local guide.** The licence (certification) proves to strangers you've met a standard. The local guide (your network) knows the shortcuts, the roads that are closed and the jobs that never get advertised.

Two topics. **Certifications**: which ones are relevant to BI, what they prove, how to prepare, and when they're worth it (and when a portfolio matters more). **Networking**: building genuine professional relationships online and offline, with message templates you can adapt. Both work best together with the portfolio: a certification gets your CV read, a project shows what you can do, and a contact gets you the conversation.

@@ 3 | TOPIC | Certifications |  | SHOULD
# Certifications

## 1. In Simple Words
**Analogy: a food hygiene certificate in a restaurant window.** It doesn't prove the food is delicious, but it tells customers the kitchen meets a standard. A great chef with no certificate might lose customers who never step in.

| Restaurant certificate | BI certification |
|---|---|
| Proves a standard was met | Proves you passed a tested syllabus |
| Doesn't prove great cooking | Doesn't prove you can solve real problems |
| Helps strangers trust you | Helps CVs pass screening and keyword filters |

A certification is a credential from a vendor or body showing you passed an exam on a tool or skill. For BI it mainly helps you get past screening and gives a structured study path; your portfolio proves ability.

## 2. How It Works
**Common BI-relevant certifications** (names, codes, prices and syllabuses change often; verify current version on the vendor's site)

| Area | Examples | Proves |
|---|---|---|
| BI tools | Microsoft Power BI Data Analyst (PL-300); Tableau certifications (for example Tableau Certified Data Analyst); Qlik Sense certifications | Tool skills: modelling, DAX/calculations, visualisation |
| Cloud data | Microsoft Fabric Analytics Engineer (DP-600) or its successors; Google Cloud data certifications; AWS data certifications (for example AWS Certified Data Engineer – Associate) | Cloud warehouse and pipeline knowledge |
| Transformation | dbt certifications (for example dbt Analytics Engineering) | Modelling and dbt practice |
| Foundations | Google Data Analytics Professional Certificate; IBM Data Analyst certificate (on online course platforms) | Entry-level breadth, structured learning |
| Data management | CDMP (DAMA) | Governance and data management concepts |

**When a certification is worth it**
- Job ads in your target market list it repeatedly.
- You're changing careers and need a recognised signal.
- Your employer uses the tool and pays for it.
- You want structure to learn a tool properly.

**When to skip or delay**
- You already have strong experience and portfolio projects with the tool.
- It's expensive and rarely requested where you're applying.

**How to prepare**
1. Download the official skills outline; turn it into a checklist.
2. Use the vendor's free learning paths.
3. Build something real with each skill area (a ShopLite Power BI model for PL-300).
4. Take official practice tests; review wrong answers.
5. Book the exam to create a deadline.

**Show it well**: list it under "Certifications" with the date; link to the verification badge; mention the project you built while preparing.

## 3. Worked Example
Choosing a certification for a career changer targeting BI analyst roles.

**Step 1: research demand.** Collect 30 job ads in your target city or remote market and tally tool mentions:

| Tool / cert mentioned | Ads (example tally) |
|---|---|
| SQL | 28 |
| Power BI | 19 |
| Tableau | 9 |
| Python | 12 |
| dbt | 5 |
| "PL-300 preferred" | 4 |

**Step 2: decide.** SQL appears most but has no single dominant certification, so prove it with the portfolio. Power BI appears in most ads, and some mention PL-300, so PL-300 is the best certification for this market.

**Step 3: plan (8 weeks, about 6–8 hours a week)**
- Weeks 1–2: Power Query and data preparation on ShopLite CSVs.
- Weeks 3–4: star schema model, relationships, DAX measures (revenue, AOV, margin %, YoY).
- Weeks 5–6: report design, row-level security, publishing and workspace concepts.
- Week 7: practice tests, weak areas.
- Week 8: exam.

**Step 4: show it.** The ShopLite Power BI report goes in the portfolio, and the CV line reads "Microsoft Certified: Power BI Data Analyst Associate (PL-300), [month year]".

Your own tally will differ; the method is what matters.

## 4. Pitfalls
- **Collecting certificates instead of building.** Five certificates and no projects look like exam skills only. Pair each with a project.
- **Choosing by hype.** Pick what job ads in your market ask for.
- **Brain-dump exam sites.** Memorising leaked questions breaks exam rules and teaches nothing. Use official materials.
- **Letting certifications expire unnoticed.** Many require renewal. Track dates.
- **Outdated syllabus.** Exams are retired and replaced. Check the current version before studying.

## 5. Try It
1. Collect 20 job ads for BI analyst roles in your market and tally tools and certifications. Which certification, if any, appears most?
2. Write the CV line for a certification you plan to earn.

<details><summary>Answer</summary>

1. Answers vary by market; the method is a simple tally in a spreadsheet, then choose the tool with high demand that you can also prove with a project.
2. Format: "[Official certification name] ([exam code]), [Month Year]" with a link to the verification badge.
</details>

## 6. Recall
Q: What does a BI certification prove, and what doesn't it prove?
A: It proves you passed a tested syllabus; it does not prove you can solve real business problems.

Q: How should you choose which certification to pursue?
A: Based on how often job ads in your target market request the tool or certificate.

Q: How do you prepare effectively for a vendor certification?
A: Use the official skills outline as a checklist, vendor learning paths, a real project and official practice tests.

Q: Why pair a certification with a portfolio project?
A: The certificate gets the CV through screening; the project shows practical ability.

@@ 3 | TOPIC | Networking |  | SHOULD
# Networking

## 1. In Simple Words
**Analogy: a garden, not a vending machine.** You don't put in a message and get a job out. You plant relationships, water them with small, genuine contact, and over months they grow into advice, referrals and opportunities.

| Garden | Networking |
|---|---|
| Planting seeds | First contact with people in the field |
| Watering | Regular small contact: comments, sharing, thanks |
| Giving to neighbours | Helping others first |
| Harvest after months | Referrals and opportunities |

Networking is building genuine professional relationships with people in your field: learning from them, helping them, and becoming known for your work.

## 2. How It Works
**Where BI people gather**
- LinkedIn (posts, comments, groups).
- Tool communities: Power BI Community forums, Tableau Community and its user groups, the dbt Community Slack, Locally Optimistic Slack (verify current version, communities move).
- Local meetups and user groups.
- Conferences and webinars (see *Conferences & Webinars*).
- Alumni networks, bootcamp cohorts, former colleagues.

**Approaches that work**
1. **Share your work**: post a short write-up of a portfolio finding with one chart. People connect around useful content.
2. **Comment thoughtfully**: add a real point to others' posts, not just "Great post!".
3. **Informational interviews**: 20-minute calls to learn about a role or company, not to ask for a job.
4. **Help first**: answer questions in forums, share resources.
5. **Follow up**: thank people and tell them what you did with their advice.

**Message templates** (personalise every one)

Connection request:
> Hi [Name], I read your post on [specific topic] and liked your point about [detail]. I'm moving into BI from [background] and building a retention analysis for a fictional store. Would be glad to connect.

Informational interview request:
> Hi [Name], I'm exploring BI analyst roles and noticed you've worked as one at [company type] for [time]. Could I ask you three questions over a 20-minute call in the next few weeks? I'm especially curious how your team decides which dashboards to build. No worries if you're busy.

Follow-up:
> Thanks again for the call, [Name]. I took your advice and added a cohort analysis to my ShopLite project: [link]. Your point about [detail] changed how I framed the findings.

**Tracking**: keep a simple sheet: name, where you met, date, topic, next step.

## 3. Worked Example
A 6-week networking plan for someone finishing the ShopLite portfolio.

| Week | Actions |
|---|---|
| 1 | Update LinkedIn headline ("Aspiring BI Analyst / SQL, dbt, Power BI") and the About section with a link to the portfolio. Join two communities. |
| 2 | Post a short write-up: "What a cohort table taught me about a fictional store's retention", one chart, three insights, link. |
| 3 | Comment thoughtfully on 10 posts by BI practitioners; answer two questions in a tool forum. |
| 4 | Send 5 personalised informational interview requests; aim for 2 calls. |
| 5 | Attend one local meetup or online webinar; introduce yourself to the speaker afterwards with a specific question. |
| 6 | Send follow-ups; post a second write-up (the dashboard design decisions); review the tracking sheet. |

Questions for an informational interview:
1. What does a typical week look like in your BI role?
2. Which skills matter most that courses don't teach?
3. How does your team decide what to build?
4. What would make a junior candidate stand out to you?
5. Is there anyone else you'd suggest I talk to?

## 4. Pitfalls
- **Asking for a job in the first message.** It feels transactional. Ask to learn, offer something, be specific.
- **Generic copy-paste messages.** Mention something specific about the person's work.
- **Only taking.** Share, help and credit others too.
- **Disappearing after a call.** Follow up and keep in occasional touch.
- **Waiting until you need a job.** Start building relationships early.

## 5. Try It
1. Write a personalised connection request to a BI analyst whose post you read this week.
2. Draft two questions you'd ask in an informational interview about a specific industry (for example e-commerce).

<details><summary>Answer</summary>

1. Use the template: specific reference to their post, one line about you, a low-pressure reason to connect.
2. Examples: "Which e-commerce metrics does leadership look at most often?" "How do you handle attribution disagreements between marketing and finance?"
</details>

## 6. Recall
Q: What is an informational interview?
A: A short conversation to learn about a role, team or company, not a request for a job.

Q: What makes a connection request effective?
A: A specific reference to the person's work, a short line about you and a low-pressure reason to connect.

Q: Why share your portfolio work publicly?
A: Useful content attracts connections and shows your skills to people who might refer you.

Q: What should you do after someone gives you advice?
A: Thank them and follow up later to show how you used it.

@@ 2 | MODULE | Job Preparation |  | MUST
# Job Preparation

The job search is a funnel, like a ShopLite checkout: applications → screening calls → technical rounds → final interviews → offer. Each step loses candidates, and each has its own fix.

**Shared analogy: a product launch.** The resume is the advert, the portfolio is the product demo, the interview is the sales meeting, and negotiation is agreeing the price. A great product with a bad advert never gets demoed.

Four topics: **Resume optimization** (get through screening with bullets that show impact), **Portfolio presentation** (walk someone through your work in five minutes), **Interview preparation** (SQL, case, dashboard and behavioural rounds, with STAR templates) and **Salary negotiation strategies** (research and conversation, no invented numbers). Track your own funnel in a spreadsheet: if applications don't lead to calls, fix the resume; if calls don't lead to offers, fix interviewing.

@@ 3 | TOPIC | Resume optimization |  | MUST
# Resume optimization

## 1. In Simple Words
**Analogy: a film poster.** It has seconds to make you want to watch. It shows the title, the stars and one striking image, not the whole script.

| Film poster | Resume |
|---|---|
| Seconds of attention | A recruiter's quick first scan |
| Title and stars | Target role and top skills |
| One striking image | Two or three impact bullets |
| Not the whole script | Not every task you ever did |

A resume (CV) is a one- to two-page marketing document whose only job is to get you an interview. It should show impact, match the role and be easy for both people and applicant tracking systems (ATS) to read.

## 2. How It Works
**Structure for a BI analyst**
1. Header: name, city/country (or "remote"), email, LinkedIn, portfolio link, GitHub.
2. Summary (2–3 lines): target role, core skills, one proof point.
3. Skills: grouped (SQL; BI tools; Python; dbt/ETL; cloud; statistics).
4. Experience: reverse chronological, 3–5 bullets per role.
5. Projects: 2–3 portfolio projects with links (essential for career changers).
6. Education and certifications.

**Impact bullet formula**: **Action verb + what you did + tool/method + measurable result or scope**.

| Weak | Strong |
|---|---|
| Responsible for reports | Automated weekly sales reporting in Power BI and SQL, cutting preparation time from about 6 hours to 30 minutes |
| Did data cleaning | Built dbt tests on 12 source tables, catching status-mapping errors before they reached finance dashboards |
| Worked with stakeholders | Partnered with marketing to define CAC and ROAS metrics, adopted across 4 team dashboards |

If you don't have exact numbers, use honest scope (rows, tables, users, frequency) or approximate figures you can explain ("about", "~"). Never invent results.

**Resume bullet templates**
- Built [dashboard/model] in [tool] for [audience], used [frequency] to [decision], [result].
- Reduced [time/cost/errors] by [amount] by [method] using [tool].
- Analysed [data, scale] with [SQL/Python/method] to find [insight], leading to [action/impact].
- Designed [data model/pipeline] with [dbt/Airflow], serving [number] dashboards / [users].
- Ran [A/B test/cohort analysis] on [topic], showing [result], which informed [decision].

**ATS tips**
- Use standard section headings and a simple layout (avoid tables, text boxes and images for key content).
- Mirror important keywords from the job ad (if it says "Power BI" and "DAX", and you have those skills, use those words).
- Save as PDF unless asked otherwise; use a clear file name (`Firstname-Lastname-BI-Analyst.pdf`).

**Tailoring**: keep a master resume with every bullet; for each application, pick and reorder the most relevant ones.

## 3. Worked Example
A career changer from retail operations targeting BI analyst roles.

**Before**
> Retail Supervisor, 2021–2025. Responsible for store reports. Managed stock. Used Excel a lot. Good with people.

**After**
> **Retail Operations Supervisor**, [Company], 2021–2025
> - Built an Excel and Power Query stock report covering about 1,500 products, replacing manual counts in weekly planning meetings.
> - Identified slow-moving lines from 12 months of sales data; the store reduced reorders on them, freeing shelf space for best sellers.
> - Trained 6 colleagues on the reporting workbook and wrote a one-page guide.
>
> **Projects**
> - **ShopLite Customer Value by Channel** (SQL, dbt, DuckDB, Tableau Public) [link]: modelled 24 months of synthetic e-commerce data into a star schema with tested dbt models; cohort analysis compares 6-month retention and gross profit per customer by acquisition channel.
> - **ShopLite Daily Pipeline** (Python, dbt, GitHub Actions) [link]: scheduled daily build with incremental models and 20+ data tests.

**Summary line**
> BI analyst with a retail operations background, skilled in SQL, dbt and Power BI. Built end-to-end analytics projects from raw data to executive dashboards.

Every figure above must be one the candidate can explain in an interview.

## 4. Pitfalls
- **Duties instead of impact.** "Responsible for" says nothing about results. Start with a verb and end with an outcome.
- **Invented or inflated numbers.** Interviewers ask follow-ups. Use only figures you can defend.
- **One resume for every job.** Tailor keywords and bullet order to each role.
- **Fancy templates.** Columns, icons and graphics can confuse ATS parsers. Keep it simple.
- **No links.** For BI roles, a portfolio link is one of the strongest signals. Put it in the header.

## 5. Try It
1. Rewrite: "Made dashboards for the sales team."
2. Write a project bullet for a ShopLite A/B test analysis.

<details><summary>Answer</summary>

1. Example: "Built 3 Power BI dashboards for a 12-person sales team, used in weekly pipeline reviews to track revenue vs target by region." (Use your real numbers.)
2. Example: "Designed and analysed a simulated checkout A/B test (20,000 users) with a two-proportion z-test and power analysis; documented why an early stop would inflate false positives."
</details>

## 6. Recall
Q: What is the formula for a strong resume bullet?
A: Action verb, what you did, the tool or method, and a measurable result or scope.

Q: How do you handle missing exact numbers on a resume?
A: Use honest scope or approximate figures you can explain, and never invent results.

Q: Name two ATS-friendly practices.
A: Simple layout with standard headings, and using the job ad's keywords for skills you genuinely have.

Q: Why include a projects section?
A: It shows practical skills, especially for career changers without BI job titles.

@@ 3 | TOPIC | Portfolio presentation |  | MUST
# Portfolio presentation

## 1. In Simple Words
**Analogy: an estate agent's house tour.** They don't open every cupboard. They start with the best room, tell you what life would be like there, point out the clever features and answer questions as you go, all in about ten minutes.

| House tour | Portfolio presentation |
|---|---|
| Best room first | The headline finding first |
| "Imagine living here" | The business problem and impact |
| Clever features | Key technical decisions |
| Answering questions | Handling follow-up questions |
| Ten minutes | A 5–10 minute walkthrough |

Portfolio presentation is how you package and talk through your projects, on a portfolio page and live in an interview, so a reviewer quickly sees your skills and thinking.

## 2. How It Works
**The portfolio page** (GitHub profile README, personal site or Notion page)
- One line about you and your target role.
- 2–3 featured projects as cards: image, one-sentence finding, tools, links (dashboard, repository, write-up).
- Contact details and resume link.
- Keep it current; remove weak or tutorial projects.

**The 5-minute walkthrough structure**

| Minute | Content |
|---|---|
| 0–1 | Business question and why it matters (who decides what) |
| 1–2 | Data: sources, size, main quality problems and how you handled them |
| 2–3.5 | Approach: model, key technique (cohort, A/B test), one interesting decision or trade-off |
| 3.5–4.5 | Result: the dashboard or chart, the recommendation and its impact |
| 4.5–5 | What you'd do next, limitations, what you learned |

**Prepare for follow-up questions**
- Why did you choose this tool or method over alternatives?
- How did you validate the numbers?
- What was the hardest problem and how did you solve it?
- What would change with 100 times more data?
- If the stakeholder disagreed with your recommendation, what would you do?

**Take-home and presentation rounds**: some interviews give a dataset and ask for a presentation. Use the same structure; spend more time on the question and recommendation than on tool tricks; state assumptions; stay within the time.

**Practice**: record yourself, time it, cut jargon; rehearse on a non-technical friend.

## 3. Worked Example
Script outline for the ShopLite Customer Value project (5 minutes, screen share):

1. **Question** (show README top): "ShopLite's marketing lead has to cut 20% of spend. I wanted to find which channels bring customers worth keeping."
2. **Data** (show model diagram): "Synthetic data for 24 months: 50,000 orders, 12,000 customers. I added realistic problems: duplicate orders, inconsistent channel names, missing amounts. dbt staging models clean them and tests catch them."
3. **Approach** (show cohort SQL or dbt lineage): "I defined cohorts by first completed order month, compared 6-month retention and gross profit per customer with CAC by channel. One decision: I used gross profit instead of revenue, because one channel's customers bought heavily discounted items."
4. **Result** (show dashboard): "This chart shows each channel's 6-month profit per customer against CAC. The recommendation is to cut the weakest channel first and confirm with a holdout test."
5. **Next** (back to README): "Limitations: synthetic data and last-touch attribution. Next I'd add returns data and test a multi-touch model."

Anticipated question: "How did you know your numbers were right?" Answer: "dbt tests on keys and accepted values, a singular test that order totals match line items, and a reconciliation of mart revenue with the source orders table."

## 4. Pitfalls
- **Starting with tools.** "I used Python, then SQL, then..." loses the listener. Start with the question.
- **Showing everything.** Pick one or two decisions that show judgement.
- **Overrunning.** Stick to the time; offer detail if asked.
- **Unrehearsed screen sharing.** Open tabs in order, close notifications, zoom in on charts.
- **Claiming certainty about synthetic data.** Be clear what is simulated and what that means for conclusions.

## 5. Try It
1. Write the first two sentences of your walkthrough for any portfolio project.
2. Prepare an answer to "What would you do differently?" for that project.

<details><summary>Answer</summary>

1. Start with who decides what: "[Stakeholder] needed to decide [decision]. I analysed [data] to find [question]."
2. Name a concrete improvement and why: "I'd start with a data dictionary before modelling, because I had to rework two models when I found that status values had changed."
</details>

## 6. Recall
Q: What should the first minute of a portfolio walkthrough cover?
A: The business question, who decides what, and why it matters.

Q: What belongs on a portfolio project card?
A: An image, a one-sentence finding, the tools used and links to the dashboard, repository and write-up.

Q: How should you prepare for follow-up questions?
A: List likely questions on tool choice, validation, hard problems, scale and disagreement, and rehearse short answers.

Q: How do you handle a take-home presentation round?
A: Use the same question-data-approach-result-next structure, state assumptions and stay within time.

@@ 3 | TOPIC | Interview preparation |  | MUST
# Interview preparation

## 1. In Simple Words
**Analogy: a driving test.** There's a theory part, a practical drive and the examiner's questions about what you'd do in situations. You pass by practising each part in conditions like the real test, not by reading the highway code once.

| Driving test | BI interview |
|---|---|
| Theory test | Concept questions (joins, star schema, statistics) |
| Practical drive | Live SQL, case study, dashboard exercise |
| "What would you do if..." | Behavioural questions |
| Practising on real roads | Mock interviews with time limits |

BI interviews test whether you can query data, reason about business problems, communicate clearly and work well with people. Each round type has a predictable pattern you can prepare for.

## 2. How It Works
**Common rounds**

| Round | What it tests | How to prepare |
|---|---|---|
| Recruiter screen | Motivation, basics, logistics | 60-second pitch, why this company |
| SQL (live or take-home) | Joins, GROUP BY, window functions, CTEs, NULLs, dates | Daily practice; explain while writing |
| Case / business problem | Metric thinking, structured reasoning | Practise "metric dropped" and "measure success of X" cases |
| Dashboard / visualisation | Design judgement, tool skills | Critique dashboards; walk through your own |
| Statistics | A/B testing, distributions, correlation vs causation | Phase 7 topics |
| Behavioural | Collaboration, conflict, ownership | STAR stories |

**SQL patterns that come up often**: top-N per group (ROW_NUMBER), running totals, month-over-month change (LAG), retention/cohorts, deduplication, finding customers with no orders (LEFT JOIN ... IS NULL), ratio of sums.

**Case framework for "metric X dropped 10%"**
1. Clarify the metric definition, time frame and size of the drop.
2. Check data issues (tracking, pipeline, definition changes).
3. Decompose (sessions × conversion × AOV) and segment (platform, channel, country, new vs returning).
4. Check internal events (releases, campaigns) and external ones (holidays, competitors).
5. Hypothesise, say how you'd test, and propose actions.

**STAR for behavioural answers**: **Situation** (brief context), **Task** (your responsibility), **Action** (what *you* did, the longest part), **Result** (outcome, ideally measured, plus what you learned). Aim for 1.5–2 minutes.

**Build a story bank** of 6–8 stories that each cover several themes: a conflict with a stakeholder, a mistake you made, a time you influenced a decision with data, a tight deadline, handling ambiguity, learning a tool fast.

**Your questions for them**: How is BI work prioritised? Who are the main stakeholders? What does the data stack look like? What would success look like in the first 6 months?

## 3. Worked Example
**SQL question**: "For each ShopLite customer, show their first completed order date and total completed revenue; include customers with no orders."

```sql
SELECT c.customer_id,
       MIN(o.order_date)              AS first_order_date,
       COALESCE(SUM(o.total_amount), 0) AS completed_revenue
FROM customers c
LEFT JOIN orders o
  ON o.customer_id = c.customer_id
 AND o.status = 'completed'          -- filter in the ON clause keeps customers with no orders
GROUP BY c.customer_id
ORDER BY c.customer_id;
```

Say out loud why the status filter is in `ON`, not `WHERE`: a `WHERE o.status = 'completed'` would remove customers with no orders, turning the LEFT JOIN into an inner join.

**STAR answer template** ("Tell me about a time you disagreed with a stakeholder"):

> **Situation**: [Team/company], [stakeholder] wanted [request] by [date].
> **Task**: I was responsible for [your part].
> **Action**: I [checked data / built a quick comparison], showed [evidence], proposed [alternative], and agreed [compromise/next step].
> **Result**: [Outcome, with a number if real]. I learned [lesson].

**Filled example** (from a portfolio context, honest about scope):

> **Situation**: In a group capstone project, a teammate wanted to report revenue including cancelled orders because it made growth look stronger.
> **Task**: I owned the data model and metric definitions.
> **Action**: I built a small table showing both versions by month and explained that cancelled orders were 8% of the total in our dataset, so the higher figure would overstate revenue. I proposed showing "gross order value" and "net revenue" side by side with clear labels.
> **Result**: The team adopted both metrics, and the reviewer specifically praised the definitions page. I learned to resolve disagreements with a concrete comparison rather than opinions.

## 4. Pitfalls
- **Silent coding.** Interviewers grade reasoning. Talk through your approach, assumptions and checks.
- **Jumping into a case.** Clarify the definition and data issues first.
- **"We" in STAR answers.** Interviewers want your actions. Say "I".
- **Rambling stories.** Keep Situation and Task short; spend most time on Action and Result.
- **No questions for them.** It signals low interest. Prepare three thoughtful ones.

## 5. Try It
1. Write a SQL query for the top 3 products by revenue in each category using `order_items` and `products`.
2. Draft a STAR answer about a mistake you made with data.

<details><summary>Answer</summary>

1. Aggregate first, then rank:

```sql
WITH product_revenue AS (
  SELECT p.category, p.product_id, p.name,
         SUM(i.qty * i.unit_price) AS revenue
  FROM order_items i
  JOIN products p USING (product_id)
  GROUP BY p.category, p.product_id, p.name
),
ranked AS (
  SELECT *, ROW_NUMBER() OVER (PARTITION BY category ORDER BY revenue DESC) AS rn
  FROM product_revenue
)
SELECT category, name, revenue
FROM ranked
WHERE rn <= 3
ORDER BY category, rn;
```

2. Structure: what went wrong (for example, a join that double counted), how you found it, how you fixed it and told stakeholders, and the check you added so it can't happen again.
</details>

## 6. Recall
Q: What does STAR stand for?
A: Situation, Task, Action and Result.

Q: What is the first step when a case says "a metric dropped 10%"?
A: Clarify the metric definition and time frame, and check for data or tracking issues.

Q: Why put a status filter in the ON clause of a LEFT JOIN?
A: A WHERE filter on the right table removes unmatched rows and turns the LEFT JOIN into an inner join.

Q: What is a story bank?
A: A prepared set of 6–8 real experiences that can answer many different behavioural questions.

@@ 3 | TOPIC | Salary negotiation strategies |  | SHOULD
# Salary negotiation strategies

## 1. In Simple Words
**Analogy: buying a used car.** You research what similar cars sell for, know your walk-away price, and negotiate politely on the whole deal (price, warranty, extras), not just the sticker number. The seller expects a counter-offer.

| Buying a car | Salary negotiation |
|---|---|
| Researching market prices | Researching salary ranges for the role and location |
| Walk-away price | Your minimum acceptable package |
| Warranty and extras | Benefits, bonus, equity, flexibility, learning budget |
| Seller expects a counter | Employers usually expect some negotiation |

Salary negotiation is the conversation in which you and the employer agree your pay and benefits. Preparation and a calm, evidence-based approach matter more than clever tactics.

## 2. How It Works
**1. Research ranges** (figures differ widely by country, city, industry, company size and year, so gather your own)
- Salary ranges in job ads (some places require pay ranges in ads by law; verify current rules for your location).
- Salary surveys from recruiters and industry bodies.
- Crowd-sourced sites (Glassdoor, Levels.fyi and similar), noting sample sizes.
- Conversations with people in similar roles (see *Networking*).
Write down a low, mid and high figure for the exact role, level and location.

**2. Define your numbers**
- Target: a figure near the upper part of the researched range, justified by your skills.
- Walk-away: the minimum you'd accept, considering your costs and alternatives.
- BATNA (best alternative to a negotiated agreement): your other offers or current job. A strong BATNA gives you leverage.

**3. Handle the "expected salary" question early**
- Option A: deflect politely: "I'd like to learn more about the role first. What range has been budgeted?"
- Option B: give a researched range: "Based on my research for BI analyst roles in [city], I'm looking at [range]." Make the bottom of your range a figure you'd be happy with.
- Some jurisdictions restrict employers from asking about salary history (verify current rules).

**4. When the offer arrives**
- Thank them, show enthusiasm, ask for it in writing, and ask for time to review (a day or two is normal).
- Evaluate the total package: base, bonus, equity, pension/retirement contributions, health benefits, leave, remote work, learning budget, title, start date.

**5. Counter-offer**
- Ask once, clearly, with reasons: market data, skills, competing offers.
- If base is fixed, negotiate other items: signing bonus, review after 6 months, extra leave, training budget.
- Be honest; never invent competing offers.

**6. Close**: confirm the final package in writing before resigning from a current job.

## 3. Worked Example
A counter-offer conversation template (fill in your own researched figures):

**Email reply to an offer**

> Hi [Name],
>
> Thank you for the offer for the BI Analyst role. I'm excited about the work on [specific project, for example the customer analytics platform] and the team.
>
> Based on my research for similar roles in [location] and the skills I bring in SQL, dbt and Power BI, demonstrated in [portfolio project], I'd like to ask whether the base salary could be [your target figure]. If the base is fixed, I'd also welcome discussing [a signing bonus / a salary review after six months / a training budget for certification].
>
> I'm keen to make this work and look forward to hearing from you.
>
> Best regards,
> [Name]

**Phone version (key lines)**
- "Thank you, I'm really excited about this role."
- "Based on market data for this role and level, I was hoping for something closer to [target]. Is there flexibility?"
- Then pause and let them respond.
- If no: "I understand. Could we look at [alternative item]?"

**Preparation sheet**

| Item | Your entry |
|---|---|
| Researched range (low / mid / high) | [from your sources] |
| Sources and dates | [list] |
| Target | [figure] |
| Walk-away | [figure] |
| BATNA | [other offer / current job] |
| Non-salary priorities | [remote days, learning budget, title] |
| Evidence of value | [portfolio, certification, relevant experience] |

## 4. Pitfalls
- **No research.** Guessing leads to anchoring too low or losing credibility by asking far too high.
- **Accepting on the spot.** Thank them and ask for time; it's normal.
- **Only negotiating base.** Benefits, bonus, flexibility and training can matter as much.
- **Lying about other offers.** It can backfire badly. Use real alternatives and market data.
- **Being adversarial.** You'll work with these people. Stay warm, specific and collaborative.

## 5. Try It
1. Fill in the preparation sheet for a BI role in your target location using at least three sources.
2. Write your response to "What are your salary expectations?" in a first-round call.

<details><summary>Answer</summary>

1. Answers depend on your market; record sources and dates, because ranges change.
2. Example: "I'd like to understand the full scope first. Could you share the budgeted range?" If pressed: "Based on my research for this role in [city], I'm looking at [researched range], depending on the overall package."
</details>

## 6. Recall
Q: What is a BATNA?
A: Your best alternative to a negotiated agreement, such as another offer or staying in your current job.

Q: What should you do when you first receive an offer?
A: Thank them, show enthusiasm, ask for it in writing and request time to review the full package.

Q: What can you negotiate if base salary is fixed?
A: Items such as a signing bonus, an early salary review, extra leave, remote work, title or a training budget.

Q: Why research salary ranges from several sources?
A: Pay varies by location, industry, level and time, and single sources can be biased or out of date.

@@ 2 | MODULE | Community & Growth |  | NICE
# Community & Growth

Landing the job is the start. The BI field changes fast: new tools, new features in existing ones, new practices such as semantic layers and AI assistants. Communities, competitions, open source and conferences keep your skills current and your network warm.

**Shared analogy: a gym with classes.** You can train alone, but classes give you new routines, people to learn from, friendly competition and accountability.

Four topics: **BI Communities** (where to learn and help online and locally), **BI Competitions** (visualisation challenges and data competitions that sharpen skills and build a portfolio), **Open-Source Projects** (contributing to tools you use, even with documentation), and **Conferences & Webinars** (learning from practitioners and meeting them). All four also feed back into *Networking* and your portfolio. Treat them as optional extras: pick one or two that suit your time and goals.

@@ 3 | TOPIC | BI Communities |  | NICE
# BI Communities

## 1. In Simple Words
**Analogy: a neighbourhood allotment.** Gardeners share tips, swap seeds, warn each other about pests and help newcomers. You grow faster there than alone in your back garden.

| Allotment | BI community |
|---|---|
| Sharing tips | Answering and asking questions |
| Swapping seeds | Sharing templates, code and resources |
| Pest warnings | News about bugs, changes and best practice |
| Helping newcomers | Mentoring and being mentored |

A BI community is a group of practitioners who share knowledge, questions and opportunities, online or in person, often around a tool or a practice.

## 2. How It Works
**Types of communities** (names and platforms change; verify current version)

| Type | Examples |
|---|---|
| Tool vendor forums | Microsoft Fabric / Power BI Community, Tableau Community Forums, Qlik Community |
| User groups | Tableau User Groups (TUGs), Power BI / Fabric user groups, local meetups |
| Slack/Discord groups | dbt Community Slack, Locally Optimistic, Measure (analytics) communities |
| Social challenges | Makeover Monday, Workout Wednesday (Tableau and Power BI), #TidyTuesday (R community, data sets reusable in any tool) |
| Q&A sites | Stack Overflow, Database Administrators Stack Exchange, Reddit communities such as r/BusinessIntelligence and r/dataengineering |

**How to get value**
1. **Lurk first**: read pinned posts and rules, learn the culture.
2. **Ask good questions**: context, what you tried, a small reproducible example, expected vs actual result. Never post confidential data.
3. **Answer questions**: even beginners can answer beginner questions; explaining deepens understanding.
4. **Share**: write-ups of your projects, tips you discovered.
5. **Show up regularly**: a little each week beats a burst once.

**Good question template**
> Goal: Show monthly revenue with a 3-month moving average in SQL (SQLite).
> Data: `monthly_revenue(month TEXT, revenue REAL)`, sample of 5 rows below.
> Tried: `AVG(revenue) OVER (ORDER BY month)` but it averages all months so far.
> Expected: average of the current and two previous months.

## 3. Worked Example
A 4-week plan to join the community around a tool you're learning (Power BI here; the pattern works for any tool).

| Week | Action | Output |
|---|---|---|
| 1 | Join the official forum and one Slack/Discord group; read rules and top posts | Notes on 5 common beginner problems |
| 2 | Answer 3 beginner questions you know (for example, "why does my measure show the same value on every row?") | 3 answers |
| 3 | Do a weekly visualisation challenge with the ShopLite style (or the challenge's own dataset) and post it with one sentence on your design choice | 1 published visual |
| 4 | Attend one user group session online; post a short summary with credit to the speaker | 1 post, 2 new connections |

Answering the "same value on every row" question also tests your knowledge: it's usually a missing or inactive relationship between the fact and the dimension used on the rows, or a measure that ignores filter context (see *Star vs Snowflake Schema*).

## 4. Pitfalls
- **Only asking, never giving.** Communities work on reciprocity. Answer and share too.
- **Vague questions.** "My dashboard doesn't work" gets ignored. Use the question template.
- **Posting confidential data.** Mock up the problem with fake data.
- **Self-promotion only.** Posting only "hire me" links annoys members. Lead with useful content.
- **Joining everything.** Ten communities means none properly. Pick two or three.

## 5. Try It
1. Rewrite this question using the template: "DAX measure wrong help!!"
2. Find and answer one beginner question in a community for a tool you use.

<details><summary>Answer</summary>

1. Example: "Goal: margin % by category. Model: fct_order_items related to dim_product on product_key. Measure: AVERAGE(fct[margin_pct]). Expected 52.9% overall, getting 54.2%." (Answer: use DIVIDE(SUM(margin), SUM(revenue)) instead of averaging ratios.)
2. Answers vary; choose a question you can answer confidently and include a short explanation, not just code.
</details>

## 6. Recall
Q: What makes a good community question?
A: The goal, data structure, what you tried, expected vs actual result and a small reproducible example without confidential data.

Q: Why answer questions as a beginner?
A: Explaining deepens your understanding and builds your reputation in the community.

Q: Name three types of BI communities.
A: Vendor forums, user groups or meetups, and Slack or Discord groups (also social challenges and Q&A sites).

Q: What is a common community etiquette rule?
A: Read the rules and existing posts first, and give back rather than only asking or self-promoting.

@@ 3 | TOPIC | BI Competitions |  | NICE
# BI Competitions

## 1. In Simple Words
**Analogy: a cooking competition with a mystery box.** Everyone gets the same ingredients and the same time. You learn more from seeing how others used the same box than from cooking alone.

| Cooking competition | BI competition |
|---|---|
| Mystery box | Shared dataset |
| Time limit | Weekly or event deadline |
| Judges | Community feedback or a panel |
| Seeing others' dishes | Gallery of other entries |

BI competitions and challenges give everyone the same data and brief, so you practise under constraints, get feedback and build portfolio pieces.

## 2. How It Works
**Types** (check current schedules and rules; verify current version)

| Type | Examples | Skill focus |
|---|---|---|
| Weekly visualisation challenges | Makeover Monday, Workout Wednesday (Tableau and Power BI), #TidyTuesday datasets | Visual design, tool techniques, speed |
| Vendor or community contests | Tableau's Iron Viz; Power BI / Fabric community contests and datathons | Storytelling, polish |
| Data science competitions | Kaggle competitions and Kaggle datasets with notebooks; DrivenData (social impact) | Modelling, analysis, forecasting |
| Hackathons and datathons | University, city open-data and company events | Teamwork, end-to-end delivery under time pressure |
| Case competitions | Business analytics case contests at universities | Business reasoning, presentation |

**How to get the most from them**
1. **Read the brief twice**: what question and audience?
2. **Timebox**: for weekly challenges, an hour or two is normal; the constraint teaches prioritisation.
3. **One clear message**: a single insight presented well beats ten charts.
4. **Study the gallery**: after submitting, look at the best entries and note one technique to try.
5. **Write a short reflection**: what you'd change; this becomes portfolio material.
6. **Ask for feedback**: many challenges run review sessions or welcome comments.

**Competitions vs portfolio projects**: competitions build speed and design range; your main portfolio project shows depth and business thinking. Feature only your best 2–3 competition pieces.

## 3. Worked Example
A Makeover Monday-style exercise using ShopLite. The original "chart" a colleague made:

> A pie chart with 8 slices showing revenue by category for one year, rainbow colours, legend on the side, percentages to two decimals.

**Makeover (one hour)**
1. **Question**: which categories drive revenue, and which grew?
2. **Chart**: horizontal bar chart sorted by revenue, with a second small column showing YoY change.
3. **Colour**: grey bars, accent colour only on the two fastest-growing categories.
4. **Labels**: direct labels at bar ends in thousands of USD; no legend.
5. **Title**: "Lighting and Textiles drive 55% of revenue; Outdoor grew fastest (+40% YoY)" (numbers from your data).
6. **Reflection post**: "Changed pie to sorted bars because eight similar slices were impossible to compare; highlighted growth instead of share because the brief asked what to invest in."

This takes one evening and produces a before/after image, which is a strong small portfolio piece.

## 4. Pitfalls
- **Over-designing.** Fancy custom visuals can hide the message. Clarity wins most challenges.
- **Ignoring the brief.** A beautiful answer to the wrong question doesn't help. Re-read it.
- **Copying top entries.** Learn techniques, but build your own.
- **Leaderboard chasing on data science sites.** Tiny score gains from complex ensembles teach less BI-relevant skill than clear analysis and communication.
- **Never reflecting.** The learning comes from comparing and writing what you'd change.

## 5. Try It
1. Take any default chart you made recently and do a 30-minute makeover using the six steps above.
2. Write a one-sentence action title for your makeover.

<details><summary>Answer</summary>

1. Check: sorted where order matters, one accent colour, direct labels, no unnecessary legend, a clear title.
2. The title should state the insight with a number, for example "Weekend orders are 35% higher than weekdays, driven by app users." (Use your real figures.)
</details>

## 6. Recall
Q: What is the main benefit of weekly visualisation challenges?
A: Practising design under a time limit and learning from how others treat the same data.

Q: How should competition entries be used in a portfolio?
A: Feature only the best two or three, as evidence of design range alongside a deeper main project.

Q: Why write a reflection after a challenge?
A: Comparing your entry with others and noting changes is where most learning happens, and it makes portfolio material.

Q: Why can Kaggle leaderboard chasing be less useful for BI?
A: Small score gains from complex models build less of the analysis and communication skills BI roles need.

@@ 3 | TOPIC | Open-Source Projects |  | NICE
# Open-Source Projects

## 1. In Simple Words
**Analogy: a community garden's shared toolshed.** Everyone uses the tools, and anyone can sharpen a blade, fix a handle or label the shelves. Small contributions keep it working for all, and regulars get to know each other.

| Toolshed | Open source |
|---|---|
| Shared tools | Open-source software (dbt Core, Superset, Metabase, DuckDB) |
| Labelling shelves | Documentation fixes |
| Fixing a handle | Bug fixes |
| New tool donated | New feature or package |
| Regulars | Maintainers and contributors |

Open-source projects are software whose code is public and open to contributions. Contributing builds skills, visible public work and relationships with practitioners.

## 2. How It Works
**BI-relevant open-source projects** (activity levels change; verify current version)

| Area | Projects |
|---|---|
| Transformation | dbt Core, dbt packages (dbt-utils, dbt-expectations), SQLMesh |
| BI / visualisation | Apache Superset, Metabase, Evidence, Lightdash |
| Databases / engines | DuckDB, PostgreSQL, Trino |
| Orchestration | Apache Airflow, Dagster, Prefect |
| Data quality | Great Expectations, Soda Core |
| Python data | pandas, Polars, Plotly, Streamlit |

**Ways to contribute, easiest first**
1. Fix documentation: typos, unclear steps, missing examples.
2. Reproduce and report bugs clearly.
3. Answer questions in the project's discussions or Slack.
4. Add tests or examples.
5. Fix issues labelled "good first issue" or "help wanted".
6. Build and publish your own small package or template (for example, a dbt package of e-commerce metrics).

**The workflow on GitHub**
1. Read `CONTRIBUTING.md` and the code of conduct.
2. Find or open an issue; comment that you'd like to work on it.
3. Fork the repository, create a branch, make the change, run the project's tests.
4. Open a pull request that links the issue and explains what and why.
5. Respond to review comments politely; iterate.

**What it shows employers**: you can read others' code, use Git properly, write clear issues and pull requests, and take feedback.

## 3. Worked Example
A first contribution path using ShopLite experience.

**Situation**: while building the ShopLite dbt project, you notice that a dbt package's README example for a macro uses an argument name that changed in a newer release, so the example fails.

**Steps**
1. Check the project's issues: nobody has reported it.
2. Open an issue:
   > **Title**: README example for `[macro name]` uses old argument `[old_name]`
   > **Steps**: copy the example from the README into a project on version [x.y]; run `dbt build`.
   > **Expected**: example runs. **Actual**: error "[error text]".
   > **Suggested fix**: rename the argument to `[new_name]` in the README. Happy to open a PR.
3. A maintainer replies "PR welcome". Fork, branch `fix-readme-macro-example`, edit the README, preview it.
4. Open a pull request: "Fixes #[issue]: updates README example to the `[new_name]` argument introduced in [version]."
5. Address a review comment (they ask you to update a second example too). Merged.

**On your CV and portfolio**: "Contributed documentation fix to [package] (merged PR link)". Small but real, and a talking point in interviews.

## 4. Pitfalls
- **Starting with a huge feature.** Large unsolicited pull requests are often rejected. Start small and discuss first.
- **Ignoring contribution guidelines.** Each project has rules for formatting, tests and commit messages. Read them.
- **Disappearing mid-review.** Respond to comments or say if you can't continue.
- **Taking rejection personally.** Maintainers balance many needs. Ask what would make it acceptable.
- **Sharing employer code.** Only contribute code you have the right to share.

## 5. Try It
1. Find one BI-related open-source repository and list two issues labelled "good first issue" or documentation.
2. Draft a bug report for any small problem you've seen in a tool's docs.

<details><summary>Answer</summary>

1. Search the repository's issues with the label filter; read `CONTRIBUTING.md` before choosing.
2. Include title, version, steps to reproduce, expected vs actual behaviour and a suggested fix.
</details>

## 6. Recall
Q: What is the easiest way to start contributing to open source?
A: Fix documentation or report a reproducible bug clearly.

Q: What file should you read before contributing to a project?
A: CONTRIBUTING.md, along with the code of conduct.

Q: What should a good bug report include?
A: Title, version, steps to reproduce, expected and actual behaviour, and a suggested fix if possible.

Q: What do open-source contributions show employers?
A: That you can work with others' code, use Git, communicate clearly and accept feedback.

@@ 3 | TOPIC | Conferences & Webinars |  | NICE
# Conferences & Webinars

## 1. In Simple Words
**Analogy: a trade fair.** Everyone in the industry gathers in one place: you see new products, hear how others solve problems, and chat with people you'd never meet otherwise. Going without a plan means sore feet and a bag of free pens.

| Trade fair | Conference or webinar |
|---|---|
| New products on stands | New tool features and practices |
| Demonstrations | Talks and workshops |
| Chatting at stands | Hallway conversations, Q&A, community chat |
| Free pens | Swag that teaches nothing |

Conferences and webinars are events where practitioners and vendors share ideas, case studies and new features. They help you stay current, learn from real projects and meet people.

## 2. How It Works
**Types and examples** (event names, dates and formats change; verify current version)

| Type | Examples | Cost |
|---|---|---|
| Vendor conferences | Tableau Conference, Microsoft Fabric Community Conference, Snowflake Summit, Databricks Data + AI Summit, dbt Labs' Coalesce | Usually paid; many publish recordings |
| Community conferences | Local data and analytics conferences, PyData events, SQL and data community days (some free) | Free to modest |
| Meetups and user groups | Tableau User Groups, Power BI / Fabric user groups, local data meetups | Usually free |
| Webinars | Vendor product updates, community talks | Usually free |
| Recorded talks | Conference YouTube channels | Free |

**Before**
- Choose talks matching your goals (for example semantic layers, dashboard design, dbt in practice).
- Note 3 people (speakers or attendees) you'd like to meet and a question for each.
- Ask your employer about training budgets; many cover conferences.

**During**
- Take notes in a fixed format: idea, how it applies to my work, action.
- Ask a question in Q&A; introduce yourself to speakers afterwards.
- Hallway conversations are often more valuable than talks.

**After**
- Post a short summary crediting speakers (it builds your network and reputation).
- Try one idea within two weeks (for example in your ShopLite project).
- Follow up with the people you met.

**Speaking**: later, propose a talk at a meetup about your portfolio project or a lesson learned. Meetups are a friendly first stage, and speaking makes you visible.

## 3. Worked Example
Getting value from a free one-hour webinar on dashboard performance.

**Before (10 minutes)**: write two questions: "How do you decide when to pre-aggregate?" and "How do you measure slow visuals?"

**Notes during the webinar**

| Idea | How it applies to ShopLite | Action |
|---|---|---|
| Pre-aggregate daily facts for executive dashboards | KPI page queries line-level facts every time | Build `mart_sales_daily` in dbt |
| Use the tool's performance analyser to find slow visuals | Cohort heatmap is slow | Profile it, reduce the date range by default |
| Limit high-cardinality slicers | Product filter with thousands of values | Replace with a category filter plus search |

**After**
- Implement `mart_sales_daily`, record before/after load times, add a "Performance" section to the project README.
- LinkedIn post: three takeaways, credit the speaker, one before/after number from your project.
- Send the speaker a short thank-you message mentioning what you changed.

A one-hour webinar turned into a project improvement, a post and a new contact.

## 4. Pitfalls
- **Attending without goals.** You'll remember little. Pick topics and questions in advance.
- **Only watching talks.** People are the main value in person. Talk to speakers and attendees.
- **Ignoring recordings.** Many talks are free online afterwards. Watch selectively instead of paying for everything.
- **No follow-through.** Ideas fade fast. Apply one within two weeks.
- **Vendor talks taken as neutral.** Vendor sessions promote their products. Compare with community views.

## 5. Try It
1. Find one free webinar or recorded conference talk on a BI topic this month and fill in the idea/apply/action table.
2. Draft a three-bullet summary post crediting the speaker.

<details><summary>Answer</summary>

1. Choose a talk matching a current gap (for example, data modelling); aim for at least two concrete actions.
2. Structure: "Three takeaways from [speaker]'s talk on [topic]: 1) ... 2) ... 3) ... I applied #1 to my project: [result/link]."
</details>

## 6. Recall
Q: How should you prepare for a conference?
A: Choose talks that match your goals, list people to meet and questions to ask, and ask about training budgets.

Q: What is often more valuable than the talks at an in-person conference?
A: Hallway conversations and meeting speakers and other attendees.

Q: What should you do within two weeks after an event?
A: Apply at least one idea, post a short summary crediting speakers and follow up with contacts.

Q: Why be careful with vendor conference talks?
A: They promote the vendor's products, so compare their claims with independent community views.
