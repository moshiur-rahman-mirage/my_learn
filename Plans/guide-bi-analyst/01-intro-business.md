@@ 1 | MODULE | Phase 1 — Introduction & Business Fundamentals | Understand what BI is and the business context it serves | 
# Phase 1: Introduction & Business Fundamentals

Business Intelligence (BI) is the work of turning a company's raw records into answers people can act on. Before you write a single query, you need to know *who* asks the questions, *what* they are trying to decide, and *how* those decisions differ across the business. That is what this phase is about.

You will meet the BI Analyst role and how it differs from data analysts, data scientists and data engineers. Then you tour the business functions you will serve (finance, marketing, operations, HR), learn the vocabulary of metrics and KPIs, and see the three levels of BI (operational, tactical, strategic) and the four types of analysis (descriptive, diagnostic, predictive, prescriptive).

**Running example for the whole plan: ShopLite**, a fictional online home-goods store selling bedding, kitchenware and living-room items through a website and a mobile app. Its database has five tables:

| Table | Columns |
|---|---|
| `orders` | order_id, customer_id, order_date, status, channel, total_amount |
| `order_items` | order_id, product_id, qty, unit_price |
| `customers` | customer_id, signup_date, country, segment |
| `products` | product_id, name, category, cost |
| `marketing_spend` | date, channel, spend |

Every example in this plan comes back to ShopLite, so the topics build on each other.

@@ 2 | MODULE | Introduction | What BI is and where the BI Analyst fits | MUST
# Introduction

This section answers three questions: what BI is, why companies pay for it, and what a BI Analyst actually does all day. The topics run in order. *What is BI?* defines the field and its pipeline (sources, warehouse, model, dashboards). *Why BI Matters?* shows the business value. *BI Analyst vs Other Roles* draws the borders between neighbouring data jobs, which matters in interviews and in your first week at a company. *Skills* and *Responsibilities* describe the toolkit and the daily work, and give you a checklist for the rest of the plan.

**Shared analogy: a ship's navigation room.** The engines, crew and cargo are the business. The navigation room collects readings (speed, fuel, weather), turns them into charts, and tells the captain where the ship is and where it is heading. BI is that navigation room, and the BI Analyst is the navigator who keeps the instruments honest and explains what they say.

@@ 3 | TOPIC | What is BI? |  | MUST
# What is BI?

## 1. In Simple Words
**Analogy: a car dashboard.** The engine produces thousands of signals every second. The dashboard picks a handful (speed, fuel, temperature, warning lights), shows them in a form you can read at a glance, and lets you decide: slow down, refuel, pull over.

| Car | BI |
|---|---|
| Engine sensors | Source systems: shop database, payment provider, ad platforms |
| Wiring that carries signals | Data pipelines (ETL/ELT) |
| The dashboard display | Reports and dashboards |
| Warning light | Alert on a KPI threshold |
| Driver deciding to refuel | Manager deciding to act |

Business Intelligence is the set of processes, tools and people that collect business data, clean and organise it, and present it so decisions are based on evidence instead of gut feeling. It answers "what happened, and why?" and increasingly "what will happen next?".

## 2. How It Works
A typical BI stack has five layers:

| Layer | What happens | Example tools |
|---|---|---|
| 1. Sources | Operational systems record events | App database, Shopify, Stripe, Google Ads, spreadsheets |
| 2. Ingestion | Data is copied out on a schedule | Fivetran, Airbyte, custom Python, SSIS |
| 3. Storage | One central, query-friendly copy | Data warehouse: Snowflake, BigQuery, Redshift, PostgreSQL |
| 4. Modelling | Raw tables become clean facts and dimensions with agreed definitions | SQL, dbt, Power BI semantic models |
| 5. Presentation | Dashboards, reports, alerts, ad-hoc analysis | Power BI, Tableau, Looker, Excel |

Key ideas:
- **Single source of truth.** Finance and marketing should get the same revenue number. BI centralises definitions so they do.
- **Separation from operations.** Heavy analytical queries run on the warehouse, not on the live shop database, so customers are not slowed down.
- **Historical view.** Operational systems often overwrite data (an order's status changes). A warehouse keeps history so you can compare periods.
- **Self-service.** Mature BI lets business users filter and explore on their own instead of filing a request for every number.

BI vs related terms:
- **Reporting** is one output of BI (fixed, recurring documents).
- **Analytics** is the broader act of examining data; BI is the organised, repeatable part of it.
- **Data science** focuses on prediction and modelling; BI focuses on accurate measurement and explanation.

## 3. Worked Example
ShopLite's CEO asks every Monday: "How did we do last week?" Without BI, someone exports orders from the shop admin, pastes them into Excel, removes cancelled orders by hand, and emails a total. Different people get different numbers.

With BI:
1. A nightly job copies `orders`, `order_items`, `customers`, `products` and `marketing_spend` into a warehouse.
2. A model defines **Net Revenue** = sum of `total_amount` where `status = 'delivered'`.
3. A dashboard shows Net Revenue, order count, average order value (AOV) and spend by channel, for last week vs the week before.

Suppose last week had 400 delivered orders totalling 24,000 and the week before had 380 totalling 21,280. The dashboard shows:
- Net Revenue: 24,000 (+12.8%, because 24,000 / 21,280 − 1 = 0.128)
- AOV: 60.0 vs 56.0 (+7.1%)
- Orders: 400 vs 380 (+5.3%)

The CEO reads in ten seconds that growth came more from bigger baskets than from more orders, and asks merchandising what changed.

## 4. Pitfalls
- **Thinking BI is just a tool.** Buying Power BI does not create BI. Without agreed definitions and clean data you get pretty charts of wrong numbers. Start with definitions.
- **Querying the live production database.** It slows the shop and has no history. Use a replica or a warehouse.
- **Too many metrics.** A dashboard with 60 numbers is a spreadsheet with colours. Show the few that drive decisions.
- **No owner for definitions.** If "revenue" means three things, trust collapses. Write a metric dictionary and get sign-off.
- **Confusing BI with data science.** BI is not lesser; accurate measurement is the foundation predictive work depends on.

## 5. Try It
1. Map ShopLite's five tables to the BI layers: which are sources, and where would a "Net Revenue" definition live?
2. Write two questions ShopLite's marketing lead might ask that BI should answer every week.

<details><summary>Answer</summary>

1. All five tables come from source systems (shop database, ad platforms). They are copied into the warehouse (storage). The Net Revenue definition lives in the modelling layer, so every dashboard uses the same rule.
2. Examples: "What was spend and revenue per channel last week?" and "What is our cost per new customer by channel?"
</details>

## 6. Recall
Q: What is Business Intelligence?
A: The processes, tools and people that collect, clean and organise business data and present it so decisions are based on evidence.

Q: Name the five layers of a typical BI stack.
A: Sources, ingestion, storage (warehouse), modelling, presentation.

Q: Why should analytical queries not run on the live production database?
A: They slow the operational system and it usually lacks history; a warehouse is built for analysis.

Q: What does "single source of truth" mean in BI?
A: Every team gets the same number for the same metric because definitions are centralised.

@@ 3 | TOPIC | Why BI Matters? |  | MUST
# Why BI Matters?

## 1. In Simple Words
**Analogy: driving at night with and without headlights.** You can drive in the dark, slowly, guessing where the road bends. Headlights don't drive the car for you, but you go faster, crash less and spot the turn you would have missed.

| Night drive | Business |
|---|---|
| Driving without lights | Deciding on instinct and anecdotes |
| Headlights | Dashboards and analysis |
| Spotting a pothole early | Seeing a drop in conversion before it costs a month |
| Seeing a side road | Finding an untapped customer segment |

BI matters because it makes decisions faster, more consistent and easier to check. It also exposes problems and opportunities that nobody would notice from inside one department.

## 2. How It Works
BI creates value in five ways:

| Value | What it means | Typical example |
|---|---|---|
| **Speed** | Answers in minutes, not days | Daily sales dashboard instead of a monthly Excel pack |
| **Accuracy and trust** | One agreed number | Finance and marketing stop arguing about revenue |
| **Visibility** | Problems surface early | Alert when return rate jumps |
| **Efficiency** | Less manual reporting | Automating a 6-hour weekly report |
| **Better decisions** | Choices backed by evidence | Moving budget from a weak channel to a strong one |

How to talk about BI value with a business person:
- **Revenue up:** find best customers, best products, best channels.
- **Cost down:** spot waste (unused ad spend, overstock, late deliveries).
- **Risk down:** catch fraud, compliance gaps, concentration on one supplier.
- **Time saved:** hours of manual reporting freed for analysis.

A simple way to estimate value is **(time saved × hourly cost) + (better-decision impact)**. The second term is harder to measure, so analysts often compare a metric before and after an insight was acted on, carefully noting other changes that happened at the same time.

What BI does **not** do: it does not make the decision, and it cannot fix a bad strategy. It makes the consequences of choices visible.

## 3. Worked Example
ShopLite spends money on two channels. Last month's numbers from a new BI dashboard:

| Channel | Spend | New customers | Revenue from new customers |
|---|---|---|---|
| Web ads | 9,000 | 300 | 21,000 |
| App ads | 6,000 | 100 | 6,500 |

Customer acquisition cost (CAC) = spend / new customers:
- Web: 9,000 / 300 = **30**
- App: 6,000 / 100 = **60**

Revenue per acquisition-spend unit (return on ad spend, ROAS) = revenue / spend:
- Web: 21,000 / 9,000 = **2.33**
- App: 6,500 / 6,000 = **1.08**

Before BI, the marketing team split budget 50/50 "to be fair". With these numbers they test moving 2,000 from app to web the next month. They also check whether app customers return more often later (they might be worth more over time), which is a fair counter-argument BI can also answer.

Meanwhile the finance analyst used to spend 6 hours a week building the sales pack. Automated, that time goes to analysis: 6 h × 50 weeks = 300 hours a year.

## 4. Pitfalls
- **Claiming every improvement as BI's success.** Sales may rise for seasonal reasons. Compare like-for-like periods and note other changes.
- **Measuring value only as hours saved.** That is the smallest part. Tie dashboards to decisions they changed.
- **Building dashboards nobody uses.** Check usage stats; retire unused reports.
- **Ignoring data quality.** One wrong number destroys trust built over months. Add checks before publishing.
- **Optimising the easy metric.** Low CAC is useless if those customers never buy again. Pair cost metrics with value metrics.

## 5. Try It
1. Using the table above, what would CAC be for app ads if spend stayed 6,000 but new customers rose to 150?
2. Give one cost-down and one risk-down use of BI for ShopLite.

<details><summary>Answer</summary>

1. 6,000 / 150 = 40.
2. Cost down: spot products with high return rates and stop promoting them. Risk down: alert when one supplier provides more than half of a category's stock.
</details>

## 6. Recall
Q: Name four ways BI creates value.
A: Speed, accuracy and trust, visibility of problems, efficiency, and better decisions (any four).

Q: How is customer acquisition cost (CAC) calculated?
A: Marketing spend divided by the number of new customers it brought in.

Q: Does BI make decisions?
A: No. It supplies evidence; people still decide.

Q: Why is "hours saved" a weak way to show BI value on its own?
A: It ignores the larger impact of better decisions, which is where most value comes from.

@@ 3 | TOPIC | BI Analyst vs Other Roles |  | MUST
# BI Analyst vs Other Roles

## 1. In Simple Words
**Analogy: a restaurant kitchen.**

| Kitchen | Data team |
|---|---|
| Supplier and delivery driver who bring ingredients in | Data engineer: builds pipelines that bring data in |
| Head chef who designs dishes the menu always serves | BI analyst: builds trusted, repeatable reports and dashboards |
| Chef who investigates why a dish gets complaints | Data analyst: digs into specific questions |
| Food scientist inventing new recipes | Data scientist: builds predictive models |
| Restaurant manager | Business stakeholder who decides |

The roles overlap a lot, and small companies merge them. The BI Analyst's core is turning data into **reliable, recurring insight** that business users can consume and explore themselves.

## 2. How It Works

| Role | Main question | Main outputs | Core tools |
|---|---|---|---|
| **BI Analyst** | What is happening and why, every week? | Dashboards, KPI definitions, semantic models, recurring reports | SQL, Power BI/Tableau/Looker, Excel, some DAX/LookML |
| **Data Analyst** | Why did X happen? What if we do Y? | Ad-hoc analyses, slide decks, A/B test reads | SQL, Excel, Python/R, BI tools |
| **Data Scientist** | What will happen? What should we do? | Predictive models, experiments, algorithms | Python/R, statistics, ML libraries |
| **Data Engineer** | How do we get data in reliably and fast? | Pipelines, warehouse tables, data quality checks | Python, SQL, Spark, Airflow, cloud services |
| **Analytics Engineer** | How do we model clean, tested tables? | dbt models, tests, documentation | SQL, dbt, Git |
| **Business Analyst** | What should the process or system do? | Requirements, process maps, user stories | Interviews, Visio, Jira, Excel |

Where the BI Analyst sits:
- **Upstream** they depend on data engineers for raw data and work with analytics engineers on models (in smaller teams they write the models themselves).
- **Downstream** they serve managers and analysts with dashboards.
- **Sideways** they share SQL skills with data analysts. The difference is emphasis: BI leans to *repeatable products*; data analysis leans to *one-off investigations*.

Job titles are inconsistent. One company's "Data Analyst" is another's "BI Developer". Read the responsibilities, not the title.

## 3. Worked Example
ShopLite notices revenue fell 10% in March. Watch how each role contributes:

1. **Data engineer**: confirms the nightly load of `orders` ran fully (it did: 8,412 rows loaded, matches the source count).
2. **BI analyst**: the revenue dashboard already splits by channel and category. It shows web revenue flat and app revenue down 30%. They add a "by app version" filter to the dashboard because the question will recur.
3. **Data analyst**: investigates why app revenue fell. Finds that checkout conversion on app version 4.2 dropped from 3.1% to 1.9% after release.
4. **Data scientist**: builds a model forecasting how much revenue is lost per week the bug stays, helping product prioritise.
5. **Product manager** (stakeholder): orders a hotfix.

The BI analyst's lasting contribution is the dashboard and filter that will catch the next such drop in hours, not weeks.

## 4. Pitfalls
- **Treating titles as fixed.** Compare responsibilities in job ads; many "Data Analyst" roles are BI roles.
- **Thinking BI is "just dashboards".** Defining metrics, modelling data and checking quality are most of the job.
- **Ignoring engineering basics.** BI analysts who understand pipelines debug wrong numbers far faster.
- **Doing data science without the stats.** Fitting a model without understanding error and bias produces confident nonsense. Learn the statistics phase first.
- **Working in a silo.** The best BI analysts sit close to the business; a technically perfect dashboard answering the wrong question is worthless.

## 5. Try It
1. Classify each task by most likely role: (a) build a churn prediction model, (b) fix a failing nightly load, (c) define "active customer" and build the KPI dashboard, (d) analyse why a promotion underperformed.

<details><summary>Answer</summary>

(a) Data scientist, (b) data engineer, (c) BI analyst, (d) data analyst (a BI analyst often does this too).
</details>

## 6. Recall
Q: What is the core output of a BI Analyst?
A: Reliable, recurring insight: dashboards, KPI definitions and models business users can consume and explore themselves.

Q: How does a BI Analyst differ from a Data Analyst?
A: BI leans to repeatable data products; data analysis leans to one-off investigations, though skills overlap heavily.

Q: What does a Data Engineer do?
A: Builds and maintains the pipelines and warehouse tables that bring data in reliably.

Q: Why should you read responsibilities rather than job titles?
A: Titles are used inconsistently across companies; the same work goes by different names.

@@ 3 | TOPIC | Skills |  | MUST
# Skills

## 1. In Simple Words
**Analogy: a translator between two countries.** A translator must speak both languages fluently and also understand both cultures, or the meaning gets lost.

| Translator | BI Analyst |
|---|---|
| Language A | Technical: SQL, data models, BI tools |
| Language B | Business: revenue, margin, churn, goals |
| Cultural awareness | Knowing what stakeholders really need |
| Clear delivery | Charts and storytelling |

A BI Analyst needs a mix of **technical**, **analytical**, **business** and **communication** skills. No single one is enough; the value comes from combining them.

## 2. How It Works

| Group | Skill | What "good" looks like | Where in this plan |
|---|---|---|---|
| Technical | SQL | Joins, aggregations, CTEs, window functions without looking things up | Phase 3 |
| Technical | BI tool | Build a model, measures and an interactive dashboard in Power BI or Tableau | Phase 5 |
| Technical | Spreadsheets | Pivot tables, lookups, quick checks | Phase 3–4 |
| Technical | Data modelling | Star schema, facts vs dimensions, grain | Phase 9 |
| Technical | Python (helpful) | pandas for cleaning and one-off analysis | Phase 4 |
| Analytical | Statistics | Averages, spread, distributions, tests, correlation | Phase 2 |
| Analytical | Critical thinking | Question odd numbers, check assumptions | All |
| Business | Domain knowledge | Know how the business makes money | Phases 1, 6 |
| Business | Metric design | Turn a goal into a measurable KPI | Phase 1 |
| Communication | Visualisation | Choose the right chart, remove clutter | Phase 5 |
| Communication | Storytelling | Lead with the answer, then the evidence | Phase 8 |
| Communication | Stakeholder management | Clarify requests, set expectations | Phases 1, 8 |

A useful mental model is the **T-shape**: broad familiarity across all groups, deep skill in two or three (usually SQL and one BI tool).

Soft skills interviewers probe:
- Can you explain a technical result to a non-technical manager in two sentences?
- When a number looks wrong, how do you check it?
- How do you push back on a vague request?

## 3. Worked Example
A ShopLite manager asks: "Can you show me how loyal our customers are?" Watch each skill being used:

1. **Stakeholder management:** "Loyal" is vague. You ask: "Do you mean how many buy again, or how long they stay?" They mean repeat buying.
2. **Metric design:** define *repeat purchase rate* = customers with 2+ delivered orders / customers with 1+ delivered orders, per quarter.
3. **SQL:** count delivered orders per customer and apply the rule.
4. **Statistics:** check whether a change from 22% to 24% is meaningful given only 500 customers (it might be noise).
5. **Business sense:** compare with typical home-goods repeat rates and note that bedding is a slow repeat category.
6. **Visualisation:** a simple line chart by quarter with the target line.
7. **Storytelling:** "Repeat rate rose to 24% this quarter, driven by kitchen buyers. Bedding buyers rarely return within 90 days, so we suggest a 6-month follow-up email."

Seven skills, one question.

## 4. Pitfalls
- **Over-investing in tools, under-investing in SQL.** Tools change; SQL lasts decades. Make SQL your strongest skill.
- **Skipping statistics.** Without it you report noise as trends. Learn the basics in Phase 2.
- **Ignoring business knowledge.** Learn the company's revenue model and top metrics in your first month.
- **Assuming communication is soft and optional.** An insight nobody understands changes nothing. Practise one-sentence summaries.
- **Trying to master everything at once.** Follow the T-shape: deep in SQL plus one BI tool first.

## 5. Try It
1. Rate yourself 1–5 on SQL, a BI tool, statistics, business knowledge and storytelling. Pick the two lowest and find the phase that covers them.
2. Rewrite this as a one-sentence business summary: "The SQL shows 1,240 of 5,000 customers had ≥2 delivered orders in Q3."

<details><summary>Answer</summary>

2. "About one in four customers (25%) bought from us at least twice in Q3."
</details>

## 6. Recall
Q: What are the four skill groups a BI Analyst needs?
A: Technical, analytical, business and communication.

Q: What is a T-shaped skill profile?
A: Broad familiarity across many skills plus deep expertise in two or three, usually SQL and one BI tool.

Q: Why prioritise SQL over a specific BI tool?
A: SQL is used everywhere and lasts for decades; BI tools change and are easier to learn once SQL is solid.

Q: What is the first step when a stakeholder asks a vague question?
A: Clarify what they mean and what decision it supports before touching data.

@@ 3 | TOPIC | Responsibilities |  | MUST
# Responsibilities

## 1. In Simple Words
**Analogy: a lighthouse keeper.** The keeper doesn't steer ships. They keep the light working every night, fix it when it fails, adjust it when the coastline changes, and warn ships when something is wrong.

| Lighthouse keeper | BI Analyst |
|---|---|
| Keep the light on every night | Keep dashboards fresh and correct |
| Repair broken lamps | Fix data issues and broken reports |
| Add a light for a new harbour | Build new reports for new needs |
| Send warnings | Flag anomalies to stakeholders |

The BI Analyst's responsibilities fall into: gathering requirements, preparing and modelling data, building reports, maintaining them, analysing, and communicating results.

## 2. How It Works
A typical request lifecycle:

| Stage | Responsibility | Output |
|---|---|---|
| 1. Intake | Understand the business question and decision | Written requirement, agreed KPIs |
| 2. Data discovery | Find which tables hold the data, check quality | Notes on sources, gaps, caveats |
| 3. Preparation | Write SQL / transformations, join and clean | Views or models |
| 4. Build | Create measures, visuals, filters | Dashboard or report |
| 5. Validate | Reconcile with source systems and finance | Sign-off |
| 6. Deliver | Publish, train users, document | Live report, user guide, metric dictionary entry |
| 7. Maintain | Monitor refresh, handle change requests | Fixes, version updates |
| 8. Analyse | Explain movements, answer follow-ups | Insights, recommendations |

A rough split of a BI analyst's week (varies by company):
- 30–40% data preparation and SQL
- 20–30% building and maintaining dashboards
- 15–20% meetings with stakeholders
- 10–20% ad-hoc analysis
- 5–10% documentation and data quality

Ongoing responsibilities that are easy to forget:
- **Data governance:** respect access rules (who can see customer personal data), follow privacy law such as GDPR where it applies.
- **Documentation:** a metric dictionary and notes on each dashboard's sources.
- **Performance:** keep dashboards loading quickly.
- **Retirement:** remove reports nobody uses.

## 3. Worked Example
ShopLite's operations lead files a request: "I need a report on late deliveries."

1. **Intake:** you ask what decision it supports. Answer: deciding whether to switch courier in the UK. You agree on KPI: *on-time delivery rate* = orders delivered within 3 days of `order_date` / delivered orders, by courier and week.
2. **Discovery:** `orders` has `status` but no delivery date. You find a `shipments` table in the courier integration (outside the five core tables) and note that 4% of rows lack a delivered timestamp.
3. **Preparation:** SQL joins orders to shipments, excludes cancelled orders, flags late ones.
4. **Build:** a line chart of on-time rate by week per courier, plus a table of the worst postcodes.
5. **Validate:** you hand-check 20 orders against the courier portal. Two mismatches reveal a timezone bug; you fix it.
6. **Deliver:** publish, write a one-paragraph guide, add "on-time delivery rate" to the metric dictionary with the 4% caveat.
7. **Maintain:** a month later the courier changes its API; the refresh fails and you fix it before Monday.
8. **Analyse:** you report: "Courier A is on time 91% of the time vs Courier B 78%; B's delays cluster in Scotland."

## 4. Pitfalls
- **Skipping intake.** Building before agreeing what success looks like leads to rework. Always write down the KPI definition.
- **Skipping validation.** Publishing an unchecked number damages trust. Reconcile with a known source.
- **Forgetting maintenance time.** Every dashboard you build is a dashboard you maintain. Plan for it.
- **No documentation.** When you are on holiday, nobody can explain the numbers. Keep a metric dictionary.
- **Ignoring access rules.** Exposing customer emails to the whole company can break privacy law. Check who should see what.

## 5. Try It
1. Put these in lifecycle order: publish, reconcile with finance, agree KPI, write SQL, find tables.

<details><summary>Answer</summary>

Agree KPI → find tables → write SQL → reconcile with finance → publish.
</details>

## 6. Recall
Q: What happens at the intake stage of a BI request?
A: You clarify the business question and decision it supports and agree written KPI definitions.

Q: Why validate a report before publishing?
A: To catch errors by reconciling with a trusted source; one wrong number damages trust badly.

Q: Name two easily forgotten ongoing BI responsibilities.
A: Documentation (metric dictionary), governance and access control, performance, and retiring unused reports (any two).

Q: Roughly what share of a BI analyst's time goes to data preparation?
A: Often 30–40%, more than building visuals.

@@ 2 | MODULE | Key Business Functions | How each function uses data | MUST
# Key Business Functions

A BI Analyst serves the whole company, and each department speaks its own language and asks different questions. This section tours four functions: **Finance** (money in, money out, profitability), **Marketing** (attracting and keeping customers), **Operations** (delivering the product efficiently) and **HR** (people). For each you will learn the core metrics, the typical reports, and where the data lives.

Knowing these functions lets you ask better questions at intake, spot when a number looks implausible, and design dashboards that match how each team thinks. The functions also connect: a marketing campaign (Marketing) drives orders that must be shipped (Operations), booked as revenue (Finance), and handled by staff (HR).

**Shared analogy: organs in a body.** Each organ has its own job and its own vital signs (heart rate, blood pressure, lung capacity). A doctor needs to read all of them, and to know that a problem in one shows up in another. The BI Analyst is that doctor, reading every department's vital signs.

@@ 3 | TOPIC | Finance |  | MUST
# Finance

## 1. In Simple Words
**Analogy: a household budget.** You track salary coming in, rent and groceries going out, and what is left over. You compare this month with last month and with what you planned.

| Household | Company finance |
|---|---|
| Salary | Revenue |
| Groceries for the meals you sell | Cost of goods sold (COGS) |
| Rent, phone, internet | Operating expenses (OpEx) |
| What is left | Profit |
| Monthly plan | Budget |
| Bank balance | Cash |

Finance measures whether the company makes money, keeps enough cash, and spends according to plan. It is often the strictest consumer of BI because its numbers go to investors, banks and tax authorities.

## 2. How It Works
**The profit cascade (income statement):**

| Line | Formula |
|---|---|
| Gross revenue | Sum of all sales |
| − Returns, discounts | |
| = Net revenue | |
| − COGS | Cost of the products sold |
| = **Gross profit** | Net revenue − COGS |
| − Operating expenses | Marketing, salaries, rent, software |
| = **Operating profit (EBIT)** | |
| − Interest, tax | |
| = **Net profit** | |

**Key finance metrics:**

| Metric | Formula |
|---|---|
| Gross margin % | Gross profit / net revenue |
| Operating margin % | Operating profit / net revenue |
| Budget variance | Actual − budget (and as % of budget) |
| Year-over-year growth | This period / same period last year − 1 |
| Cash runway | Cash / monthly net cash burn |
| Days sales outstanding | Receivables / revenue × days (for businesses selling on credit) |

**Typical finance reports:** monthly P&L (profit and loss), budget vs actual, forecast updates, cash flow.

**Data sources:** the accounting or ERP system (e.g. SAP, NetSuite, Xero), payment processors, and the sales database.

**Important nuance:** finance recognises revenue by accounting rules (for example, when goods are delivered), which may differ from the order date in the shop database. Always agree which date drives the report. Accounting standards vary by country (IFRS, US GAAP); don't assume, ask finance.

## 3. Worked Example
ShopLite, March, from the database:
- Delivered order value (sum of `total_amount`, status delivered): 120,000
- Returned orders: 6,000
- Product cost: for each order item, `qty × products.cost`; total for delivered, non-returned items: 48,000
- Operating expenses: marketing 18,000 (from `marketing_spend`), salaries 25,000, software and rent 9,000 = 52,000

Calculation:
- Net revenue = 120,000 − 6,000 = **114,000**
- Gross profit = 114,000 − 48,000 = **66,000** → gross margin 66,000 / 114,000 = **57.9%**
- Operating profit = 66,000 − 52,000 = **14,000** → operating margin **12.3%**

Budget for March was net revenue 110,000. Variance = 114,000 − 110,000 = **+4,000 (+3.6%)**, favourable.

SQL sketch for COGS in ShopLite:

```sql
SELECT SUM(oi.qty * p.cost) AS cogs
FROM order_items oi
JOIN orders o   ON o.order_id = oi.order_id
JOIN products p ON p.product_id = oi.product_id
WHERE o.status = 'delivered'
  AND o.order_date >= '2026-03-01' AND o.order_date < '2026-04-01';
```

## 4. Pitfalls
- **Mixing gross and net revenue.** State which one every chart uses. Finance usually means net.
- **Wrong date basis.** Order date vs delivery date vs payment date can shift revenue between months. Agree with finance.
- **Not reconciling to the ledger.** Your total must match the accounting system's or have an explained difference.
- **Ignoring currency.** ShopLite sells to UK, US and DE; convert at an agreed rate before summing.
- **Treating margin % changes as profit changes.** Margin can fall while profit rises if volume grows. Show both.

## 5. Try It
1. Revenue 80,000, COGS 36,000, OpEx 30,000. Compute gross margin % and operating profit.
2. Budget was 90,000 and actual 81,000. What is the variance in % ?

<details><summary>Answer</summary>

1. Gross profit 44,000 → gross margin 55%. Operating profit 44,000 − 30,000 = 14,000.
2. (81,000 − 90,000) / 90,000 = −10%, unfavourable.
</details>

## 6. Recall
Q: What is gross profit?
A: Net revenue minus cost of goods sold.

Q: How is budget variance calculated?
A: Actual minus budget, often also shown as a percentage of budget.

Q: Why must a BI revenue number be reconciled with the accounting system?
A: Finance reports to external parties; any unexplained difference destroys trust in the BI number.

Q: Why can revenue in BI differ from finance's revenue for the same month?
A: They may use different dates (order vs delivery) or gross vs net definitions.

@@ 3 | TOPIC | Marketing |  | MUST
# Marketing

## 1. In Simple Words
**Analogy: fishing.** You choose where to cast (channels), what bait to use (messages and offers), pay for the bait (spend), count how many fish bite (conversions), and figure out which spot and bait catch the most per coin spent.

| Fishing | Marketing |
|---|---|
| Fishing spot | Channel (search ads, social, email) |
| Bait | Ad creative, offer |
| Cost of bait | Marketing spend |
| Fish that look | Visitors, clicks |
| Fish caught | Conversions (orders, sign-ups) |
| Big fish that keep coming back | High lifetime-value customers |

Marketing uses data to decide where to spend money to attract customers, and how to keep them buying.

## 2. How It Works
**The funnel:** Impressions → Clicks → Visits → Add to cart → Orders. Each step has a rate.

| Metric | Formula |
|---|---|
| Click-through rate (CTR) | Clicks / impressions |
| Conversion rate | Orders / visits (or sessions) |
| Cost per click (CPC) | Spend / clicks |
| Customer acquisition cost (CAC) | Spend / new customers |
| Return on ad spend (ROAS) | Revenue attributed / spend |
| Average order value (AOV) | Revenue / orders |
| Customer lifetime value (CLV) | Roughly AOV × orders per year × years retained × margin |
| Retention / churn rate | Share of customers who return / who stop buying in a period |

**Attribution** decides which channel gets credit for an order when a customer touched several. Common models: last-click, first-click, linear (equal shares), and data-driven models in ad platforms. Different models give different ROAS, so always state the model.

**Typical marketing reports:** channel performance (spend, CAC, ROAS), campaign results, funnel conversion, cohort retention, CLV:CAC ratio.

**Data sources:** ad platforms (Google Ads, Meta), web analytics (e.g. Google Analytics), email tools, the CRM and the orders database.

## 3. Worked Example
ShopLite web channel, February:
- Spend 12,000; clicks 20,000; visits 18,000; orders 540; new customers 320; revenue 32,400.

Calculations:
- CPC = 12,000 / 20,000 = **0.60**
- Conversion rate = 540 / 18,000 = **3.0%**
- AOV = 32,400 / 540 = **60**
- CAC = 12,000 / 320 = **37.50**
- ROAS = 32,400 / 12,000 = **2.7**

CLV estimate: a customer orders 2.5 times a year, stays 2 years, AOV 60, gross margin 55%: 60 × 2.5 × 2 × 0.55 = **165**. CLV:CAC = 165 / 37.5 = **4.4**. A common rule of thumb treats around 3 or more as healthy, though it varies by business.

SQL joining spend and revenue by channel and month:

```sql
WITH rev AS (
  SELECT channel, strftime('%Y-%m', order_date) AS month,
         SUM(total_amount) AS revenue
  FROM orders WHERE status = 'delivered'
  GROUP BY channel, month
), sp AS (
  SELECT channel, strftime('%Y-%m', date) AS month, SUM(spend) AS spend
  FROM marketing_spend GROUP BY channel, month
)
SELECT r.channel, r.month, r.revenue, s.spend,
       ROUND(r.revenue / s.spend, 2) AS roas
FROM rev r JOIN sp s ON s.channel = r.channel AND s.month = r.month
ORDER BY r.month, r.channel;
```

Note this is a crude "same-channel" attribution: it credits all delivered revenue in a channel to that channel's spend.

## 4. Pitfalls
- **Comparing ROAS across attribution models.** Pick one model and state it.
- **Counting all customers in CAC.** Use only *new* customers, or the CAC looks artificially low.
- **Optimising CTR alone.** Clickbait gets clicks, not orders. Follow the funnel to revenue and margin.
- **Ignoring time lag.** Spend in late March may convert in April. Use attribution windows.
- **Revenue-based ROAS without margin.** A 2.0 ROAS on a 40% margin product loses money. Consider margin.

## 5. Try It
1. Spend 5,000, new customers 125, revenue 15,000. Find CAC and ROAS.
2. Visits 10,000 and conversion 2.5%. How many orders?

<details><summary>Answer</summary>

1. CAC = 40, ROAS = 3.0.
2. 10,000 × 0.025 = 250 orders.
</details>

## 6. Recall
Q: What is ROAS?
A: Revenue attributed to advertising divided by the advertising spend.

Q: What is attribution in marketing analytics?
A: The rule for deciding which channel gets credit for a conversion when a customer touched several channels.

Q: Why use only new customers when computing CAC?
A: Acquisition cost is about winning customers; including existing ones makes CAC look falsely low.

Q: Give a rough formula for customer lifetime value.
A: AOV × orders per year × years retained × gross margin.

@@ 3 | TOPIC | Operations |  | MUST
# Operations

## 1. In Simple Words
**Analogy: a busy pizza shop on Friday night.** Orders come in, dough and toppings must be in stock, ovens have limited capacity, drivers must deliver hot pizzas on time. The manager watches the queue, the stock and the delivery times.

| Pizza shop | Operations at ShopLite |
|---|---|
| Ingredients in the fridge | Inventory |
| Ovens | Warehouse picking and packing capacity |
| Drivers | Couriers |
| Hot pizza on time | On-time delivery |
| Burnt pizza sent back | Returns and defects |

Operations is about delivering the product reliably, quickly and cheaply. Its data is high volume and time sensitive, so operational dashboards often refresh hourly or in real time.

## 2. How It Works
**Core operations metrics:**

| Area | Metric | Formula |
|---|---|---|
| Fulfilment | Order cycle time | Delivery time − order time |
| Fulfilment | On-time delivery rate | On-time deliveries / deliveries |
| Fulfilment | Perfect order rate | Orders on time, complete, undamaged, correctly invoiced / orders |
| Inventory | Stock-out rate | SKUs at zero stock / active SKUs |
| Inventory | Inventory turnover | COGS / average inventory value |
| Inventory | Days of inventory | 365 / inventory turnover |
| Quality | Return rate | Returned orders / delivered orders |
| Capacity | Utilisation | Actual output / maximum output |
| Cost | Cost per order shipped | Fulfilment cost / orders shipped |

**Trade-offs operations manages:**
- More stock → fewer stock-outs but more cash tied up and storage cost.
- Faster shipping → happier customers but higher cost per order.

**Typical operations reports:** daily order backlog, delivery performance by courier and region, stock levels with reorder alerts, return reasons.

**Data sources:** warehouse management system (WMS), inventory system, courier APIs, the orders database, supplier systems.

## 3. Worked Example
ShopLite, one week:
- Delivered orders: 1,200; delivered within the 3-day promise: 1,080
- Returned orders: 60
- COGS for the year: 600,000; average inventory value: 150,000

Calculations:
- On-time delivery rate = 1,080 / 1,200 = **90%**
- Return rate = 60 / 1,200 = **5%**
- Inventory turnover = 600,000 / 150,000 = **4** per year
- Days of inventory = 365 / 4 = **91.25** days

Return rate by category from the ShopLite tables:

```sql
SELECT p.category,
       COUNT(DISTINCT CASE WHEN o.status = 'returned' THEN o.order_id END) * 1.0
       / COUNT(DISTINCT o.order_id) AS return_rate
FROM orders o
JOIN order_items oi ON oi.order_id = o.order_id
JOIN products p     ON p.product_id = oi.product_id
WHERE o.status IN ('delivered', 'returned')
GROUP BY p.category;
```

If Living has a return rate twice that of Kitchen, operations and merchandising investigate the return reasons (damaged in transit? colour not as pictured?).

## 4. Pitfalls
- **Averages hiding tails.** Average delivery 2.1 days can hide 8% of orders taking over a week. Track percentiles (e.g. 95th) too.
- **Inconsistent "on-time" definitions.** Business days or calendar days? From order or from dispatch? Write it down.
- **Stale data for live decisions.** A daily refresh is useless for an hourly backlog. Match refresh frequency to the decision.
- **Counting returns in the wrong period.** A return in April for a March order; decide whether to report by order month or return month.
- **Ignoring cost when improving speed.** Show cost per order next to delivery speed.

## 5. Try It
1. 2,000 orders delivered, 1,860 on time, 90 returned. Compute on-time rate and return rate.
2. COGS 480,000, average inventory 120,000. How many days of inventory?

<details><summary>Answer</summary>

1. On-time 93%, return rate 4.5%.
2. Turnover = 4, days = 365 / 4 = 91.25.
</details>

## 6. Recall
Q: What is inventory turnover?
A: COGS divided by average inventory value; how many times stock is sold and replaced in a period.

Q: Why track delivery-time percentiles, not just the average?
A: The average hides the slow tail of orders that cause most complaints.

Q: What is the perfect order rate?
A: The share of orders delivered on time, complete, undamaged and correctly invoiced.

Q: Name a classic operations trade-off.
A: Holding more stock reduces stock-outs but ties up cash and raises storage cost.

@@ 3 | TOPIC | HR |  | MUST
# HR

## 1. In Simple Words
**Analogy: a football club's squad management.** The club recruits players, trains them, tracks fitness and performance, pays wages, and worries when key players want to leave.

| Football club | HR |
|---|---|
| Scouting and signing | Recruiting and hiring |
| Squad size | Headcount |
| Players leaving | Attrition / turnover |
| Wage bill | Payroll cost |
| Training sessions | Learning and development |
| Injury list | Absence |

HR (Human Resources) uses data to hire the right people, keep them, pay them fairly and plan how many are needed. HR data is personal and sensitive, so access and privacy rules are strict.

## 2. How It Works
**Core HR metrics:**

| Metric | Formula |
|---|---|
| Headcount | Employees at a point in time (also FTE: full-time equivalents) |
| Attrition (turnover) rate | Leavers in period / average headcount in period |
| Voluntary attrition | Resignations only / average headcount |
| Time to hire | Offer accepted date − job opened date |
| Cost per hire | Recruiting costs / hires |
| Absence rate | Days absent / working days available |
| Offer acceptance rate | Offers accepted / offers made |
| Revenue per employee | Revenue / average headcount (or FTE) |
| Engagement score | From employee surveys |

Average headcount is usually (start headcount + end headcount) / 2, or the average of monthly headcounts for a year.

**Typical HR reports:** monthly headcount and attrition by department, recruiting pipeline, diversity reporting, absence trends, compensation bands.

**Data sources:** HR information system (HRIS, e.g. Workday, BambooHR), applicant tracking system (ATS), payroll, survey tools.

**Privacy and ethics:**
- Employee data is personal data under laws such as GDPR (EU/UK); rules differ by country.
- Use aggregation thresholds: don't show a group smaller than, say, 5 people, or individuals can be identified.
- Restrict salary and performance data to authorised roles.

## 3. Worked Example
ShopLite (fictional) has a small team. Year data:
- Headcount 1 January: 38; 31 December: 42
- Leavers during the year: 8, of whom 6 resigned and 2 were dismissed
- Hires: 12
- Revenue: 1,400,000

Calculations:
- Average headcount = (38 + 42) / 2 = **40**
- Attrition rate = 8 / 40 = **20%**
- Voluntary attrition = 6 / 40 = **15%**
- Check: 38 + 12 − 8 = 42 ✓ (start + hires − leavers = end)
- Revenue per employee = 1,400,000 / 40 = **35,000**

Breaking attrition down by department shows that the warehouse team (15 people) lost 6 of the 8 leavers: 6 / 15 = 40%. The customer-service team (4 people) had 1 leaver, but with only 4 people that group is below the privacy threshold, so it is rolled into "Other" in the dashboard.

## 4. Pitfalls
- **Dividing by end headcount.** Use average headcount for the period, or rates jump when the company grows or shrinks.
- **Showing tiny groups.** Small cells reveal individuals. Apply a minimum group size.
- **Mixing voluntary and involuntary leavers.** They mean different things. Report both.
- **Annual vs monthly rates.** A 2% monthly attrition is about 24% a year (roughly; compounding differs slightly). Label the period.
- **Ignoring who leaves.** Losing top performers matters more than the raw rate. Segment where allowed.

## 5. Try It
1. Start 100 employees, end 110, leavers 15. Compute average headcount and attrition rate.
2. Verify: how many hires must there have been?

<details><summary>Answer</summary>

1. Average 105; attrition 15 / 105 ≈ 14.3%.
2. 100 + hires − 15 = 110 → hires = 25.
</details>

## 6. Recall
Q: How is attrition rate calculated?
A: Leavers in the period divided by average headcount in the period.

Q: Why use an aggregation threshold in HR dashboards?
A: Small groups can identify individuals and expose personal data.

Q: What is the headcount reconciliation check?
A: Start headcount + hires − leavers = end headcount.

Q: What is the difference between voluntary and total attrition?
A: Voluntary counts only resignations; total also includes dismissals and other leavers.

@@ 2 | MODULE | Business Fundamentals | Business vocabulary for analysts | MUST
# Business Fundamentals

Two skills separate an analyst who produces numbers from one who produces impact: knowing **what to measure** and knowing **who cares about it**. This section covers both.

*Metrics and KPIs* explains the difference between any measurable number and the few that track progress towards a goal, how to define them precisely, and how to avoid vanity metrics. *Stakeholder Identification* explains how to find the people who own a decision, who supply the data, and who will be affected, and how to manage them differently according to their influence and interest.

The two topics connect directly: a KPI only matters if a stakeholder owns it and acts when it moves. In every request you get, you will ask "which KPI?" and "whose decision?".

**Shared analogy: a sports scoreboard and the people watching it.** The scoreboard shows the few numbers that decide the game (the KPIs), not every pass. And different people watch it for different reasons: the coach, the owner, the fans. You design the scoreboard for the people who make the calls.

@@ 3 | TOPIC | Metrics and KPIs |  | MUST
# Metrics and KPIs

## 1. In Simple Words
**Analogy: a fitness tracker.** It records dozens of numbers: steps, heart rate, sleep, floors climbed. But if your goal is to lose 5 kg, you focus on a few: weight, daily calories, weekly workouts. Those few are your key indicators; the rest are just metrics.

| Fitness tracker | Business |
|---|---|
| All recorded numbers | Metrics |
| The few tied to your goal | KPIs (key performance indicators) |
| Target weight by June | KPI target |
| Workouts this week (predicts weight later) | Leading indicator |
| Weight on the scale (result) | Lagging indicator |

A **metric** is any quantified measure. A **KPI** is a metric chosen because it shows progress towards a specific goal, has an owner and a target, and triggers action when it moves.

## 2. How It Works
**Every KPI needs a precise definition:**

| Field | Example |
|---|---|
| Name | Net Revenue |
| Business question | How much money do we keep from sales? |
| Formula | SUM(total_amount) for delivered orders, minus refunds |
| Grain and filters | By day; excludes cancelled and test orders |
| Date basis | order_date |
| Source | orders table in warehouse |
| Owner | Head of Finance |
| Target | 120,000 per month |
| Refresh | Daily 06:00 |

**Leading vs lagging:**
- *Lagging* indicators report results (revenue, churn). Accurate but late.
- *Leading* indicators move first and predict results (website visits, add-to-cart rate, trial sign-ups). Earlier but noisier.

A good KPI set mixes both.

**SMART targets:** Specific, Measurable, Achievable, Relevant, Time-bound. "Increase repeat purchase rate from 22% to 26% by end of Q4" is SMART; "improve loyalty" is not.

**Vanity vs actionable metrics:** total registered users only ever goes up and feels good but drives no decision. Active customers in the last 90 days can fall, and when it falls someone acts.

**Types of metric:**
- Count (orders), sum (revenue), ratio (conversion rate), average (AOV), distinct count (active customers).
- Ratios need care: average of daily ratios ≠ overall ratio. Compute ratios as sum(numerator) / sum(denominator).

**North Star metric:** some companies pick one metric that best captures the value customers get (for ShopLite maybe "delivered orders per month from repeat customers") and align teams to it.

## 3. Worked Example
ShopLite's goal for the year: *grow profitably with loyal customers*. A KPI tree:

```text
Goal: profitable, loyal growth
├── Net Revenue (lagging)           owner: Finance
│   ├── Orders                      = active customers × orders per customer
│   └── AOV                         = net revenue / orders
├── Gross Margin %                  owner: Finance
├── Repeat Purchase Rate (lagging)  owner: CRM lead
└── Add-to-cart rate (leading)      owner: Product
```

Ratio trap with ShopLite numbers. Two days:

| Day | Visits | Orders | Daily conversion |
|---|---|---|---|
| Mon | 1,000 | 40 | 4.0% |
| Tue | 9,000 | 180 | 2.0% |

- Average of daily rates = (4.0 + 2.0) / 2 = **3.0%** (wrong)
- True overall rate = (40 + 180) / (1,000 + 9,000) = 220 / 10,000 = **2.2%** (right)

In SQL, compute the ratio from sums:

```sql
SELECT channel,
       COUNT(*) AS orders,
       ROUND(SUM(total_amount) / COUNT(*), 2) AS aov
FROM orders
WHERE status = 'delivered'
GROUP BY channel;
```

## 4. Pitfalls
- **Too many KPIs.** If everything is key, nothing is. Aim for 3–7 per team.
- **Vague definitions.** "Revenue" without filters and date basis invites disputes. Use the definition template.
- **Averaging ratios.** Compute sum(numerator) / sum(denominator) over the period.
- **Goodhart's law.** When a measure becomes a target, people game it (e.g. pushing discounts to hit revenue while margin collapses). Pair KPIs with guardrail metrics.
- **No owner.** A KPI with no owner never gets acted on. Assign one.

## 5. Try It
1. Classify as leading or lagging for ShopLite: (a) monthly net revenue, (b) newsletter sign-ups, (c) churn rate, (d) items added to cart.
2. Rewrite as SMART: "We want fewer returns."

<details><summary>Answer</summary>

1. (a) lagging, (b) leading, (c) lagging, (d) leading.
2. "Reduce the return rate on Living products from 9% to 6% by 30 June."
</details>

## 6. Recall
Q: What is the difference between a metric and a KPI?
A: A metric is any measure; a KPI is a metric tied to a goal, with an owner and target, that triggers action.

Q: What is a leading indicator?
A: A metric that moves before the result and helps predict it, like add-to-cart rate predicting revenue.

Q: How should you compute a ratio over a period?
A: Sum of the numerator divided by sum of the denominator, not the average of daily ratios.

Q: What is Goodhart's law?
A: When a measure becomes a target, people optimise the number in ways that stop it reflecting what you care about.

Q: What is a vanity metric?
A: A number that looks impressive but drives no decision, such as cumulative registered users.

@@ 3 | TOPIC | Stakeholder Identification |  | MUST
# Stakeholder Identification

## 1. In Simple Words
**Analogy: planning a wedding.** The couple decides (owners), parents pay and have strong opinions (high influence), the venue and caterer supply what is needed (data providers), and guests are affected but don't get a vote. A planner who ignores the parents or forgets to tell the caterer is in trouble.

| Wedding | BI project |
|---|---|
| Couple | Decision owner / sponsor |
| Parents paying | Senior leaders with influence |
| Venue, caterer | Data owners, IT, engineering |
| Guests | End users of the dashboard |
| Planner | BI Analyst |

A stakeholder is anyone who affects or is affected by your work. Identifying them early tells you whose question you are answering, who must approve the numbers, and who can block you.

## 2. How It Works
**Step 1. List candidates** by asking:
- Who asked for this, and who will make the decision?
- Who pays for it or sponsors it?
- Who owns the source data?
- Who will use the output day to day?
- Who could be affected by what the numbers show (e.g. a team whose performance is measured)?
- Who must sign off (finance, legal, data protection)?

**Step 2. Map by power and interest** (a common grid):

| | Low interest | High interest |
|---|---|---|
| **High power** | Keep satisfied (brief updates, no detail) | Manage closely (involve in definitions, sign-off) |
| **Low power** | Monitor (occasional info) | Keep informed (demos, release notes) |

**Step 3. Assign roles** with a RACI chart: **R**esponsible (does the work), **A**ccountable (owns the outcome, one person), **C**onsulted (gives input), **I**nformed (told of results).

**Step 4. Plan communication:** how often, what format, which detail level. Executives want a one-line answer and a chart; analysts want filters and raw data.

**Interview questions for stakeholders:**
- What decision will this support?
- What do you look at today, and what is wrong with it?
- What would make you act differently?
- How often do you need it, and how fresh must it be?

## 3. Worked Example
ShopLite wants a **marketing performance dashboard**.

Stakeholders found:
- Head of Marketing: requested it, decides budget split → *manage closely*, **Accountable**
- CFO: approves marketing budget, cares about ROAS and CAC → *keep satisfied*, **Consulted** on definitions
- Channel managers (web, app): use it daily → *keep informed*, **Consulted** on filters
- Data engineer: owns `marketing_spend` ingestion → **Consulted**
- Data protection officer: checks customer-level data use → **Consulted** (one review)
- CEO: sees monthly summary → *keep satisfied*, **Informed**
- BI Analyst (you): **Responsible**

RACI for "define CAC":

| Task | You | Head of Mktg | CFO | Data eng | CEO |
|---|---|---|---|---|---|
| Define CAC formula | R | A | C | C | I |
| Build dashboard | R | A | I | C | I |
| Monthly review | R | A | C | – | I |

Finding the CFO early mattered: finance counts only spend that has been invoiced, while marketing counted committed spend. Agreeing on invoiced spend at the start avoided two versions of CAC later.

## 4. Pitfalls
- **Only talking to the requester.** Others may own the data or dispute the numbers. Map everyone first.
- **Missing the hidden veto.** Legal or data protection can block a launch. Involve them early.
- **More than one Accountable person.** Then nobody is. Keep exactly one A per task.
- **Same message for everyone.** Executives and analysts need different detail. Tailor it.
- **Forgetting affected teams.** A team whose performance becomes visible may resist. Explain the purpose and let them review definitions.

## 5. Try It
1. ShopLite's operations lead wants a courier performance report. List at least four stakeholders and place each on the power/interest grid.

<details><summary>Answer</summary>

Operations lead (high power, high interest: manage closely); warehouse supervisors (low power, high interest: keep informed); finance (high power, lower interest: keep satisfied, since courier costs matter); data engineer owning courier API data (consulted); couriers' account managers (affected, informed of findings); CEO (keep satisfied).
</details>

## 6. Recall
Q: What is a stakeholder in a BI project?
A: Anyone who affects or is affected by the work: requesters, decision owners, data owners, users and approvers.

Q: What are the four quadrants of the power/interest grid?
A: Manage closely, keep satisfied, keep informed, monitor.

Q: What does RACI stand for?
A: Responsible, Accountable, Consulted, Informed.

Q: Why should a task have exactly one Accountable person?
A: Shared accountability means nobody truly owns the outcome.

@@ 2 | MODULE | Types of BI Operations | Levels of decision-making BI supports | SHOULD
# Types of BI Operations

Decisions happen at different speeds and heights in a company. A warehouse supervisor decides in minutes which orders to pack first. A marketing manager decides each month how to split budget. The board decides once a year whether to enter a new country. Each needs different data, refresh rates and levels of detail.

This section splits BI into three levels:
- **Operational BI**: real-time or daily data for front-line, day-to-day actions.
- **Tactical BI**: weekly to quarterly analysis for middle managers who run departments and campaigns.
- **Strategic BI**: long-term trends and scenarios for executives setting direction.

Knowing the level of a request tells you how fresh the data must be, how much detail to show, and which chart types fit.

**Shared analogy: a sailing trip.** The helmsman adjusts the rudder every few seconds (operational). The skipper plans today's route around the weather (tactical). The owner decides which ocean to cross this year (strategic). Same boat, three timescales.

@@ 3 | TOPIC | Operational BI |  | SHOULD
# Operational BI

## 1. In Simple Words
**Analogy: an air traffic control screen.** Controllers watch planes moving right now and act within seconds. Last month's flight statistics are useless to them at this moment.

| Air traffic control | Operational BI |
|---|---|
| Live radar | Real-time or near-real-time dashboard |
| Plane too close: alarm | Threshold alert |
| Controller | Front-line staff, supervisors |
| Instruction to a pilot | Immediate action (re-route an order, restock a shelf) |

Operational BI supports day-to-day, often minute-to-minute decisions by front-line staff. It uses fresh, detailed data and simple, glanceable displays.

## 2. How It Works

| Attribute | Operational BI |
|---|---|
| Users | Supervisors, customer service, warehouse staff, on-call teams |
| Time horizon | Now, today |
| Refresh | Real time to hourly |
| Detail | Individual orders, tickets, items |
| Typical displays | Live counters, queues, status lists, traffic-light alerts |
| Questions | What needs attention right now? |

**Technical considerations:**
- **Freshness** often needs streaming (e.g. Kafka) or frequent incremental loads, or querying a read replica of the operational database rather than a nightly warehouse.
- **Alerts** matter more than charts: push a notification when a threshold breaks.
- **Load:** frequent queries must be cheap; pre-aggregate or index well.
- **Embedded analytics:** operational insights are often built into the tools staff already use (e.g. showing "customer's last 3 orders" inside the support app).

**Example operational metrics:** orders waiting to be packed, orders past dispatch deadline, payment failure rate in the last hour, stock below reorder point, open support tickets older than 24 hours.

## 3. Worked Example
ShopLite's warehouse supervisor dashboard, refreshed every 15 minutes:

- **Orders awaiting dispatch:** 214 (orders with status 'paid' and no shipment yet)
- **Past cut-off:** 18 orders placed before 14:00 yesterday still not shipped → red
- **Low stock:** Ceramic Mug at 35 units; reorder point 50 → amber
- **Payment failures last hour:** 4.8% vs normal 1.5% → alert sent to on-call engineer

A query behind "past cut-off" (SQLite, run against a replica; the status value 'paid' is part of this operational scenario):

```sql
SELECT order_id, customer_id, order_date, channel
FROM orders
WHERE status = 'paid'
  AND order_date < date('now', '-1 day')
ORDER BY order_date;
```

The supervisor prioritises the 18 late orders. Meanwhile the payment-failure alert leads an engineer to find a provider outage within 20 minutes, instead of discovering a revenue dip next morning.

## 4. Pitfalls
- **Using a nightly warehouse for live decisions.** Data is up to 24 hours old. Choose the right source and refresh.
- **Too many alerts.** Alert fatigue makes people ignore all of them. Alert only on actionable thresholds.
- **Heavy queries on production.** Use replicas, caching or pre-aggregation.
- **Complex charts.** Front-line staff need a glance. Use counts, lists and colours.
- **No owner for alerts.** An alert nobody receives is useless. Route each one to a named team.

## 5. Try It
1. Which of these belong in operational BI: (a) yearly revenue by country, (b) support tickets open over 24 hours, (c) monthly CAC trend, (d) items below reorder point?

<details><summary>Answer</summary>

(b) and (d). The others are tactical or strategic.
</details>

## 6. Recall
Q: Who uses operational BI?
A: Front-line staff and supervisors making day-to-day or immediate decisions.

Q: What refresh rate does operational BI typically need?
A: Real time to hourly.

Q: Why do alerts matter more than charts in operational BI?
A: Staff need to know immediately when something needs action, without watching a screen constantly.

Q: What is alert fatigue?
A: When too many alerts fire, people start ignoring them, including important ones.

@@ 3 | TOPIC | Tactical BI |  | SHOULD
# Tactical BI

## 1. In Simple Words
**Analogy: a football coach between matches.** The coach doesn't change club ownership (strategic) and isn't kicking the ball (operational). They review last week's game footage and stats, then adjust training and line-up for the next few matches.

| Football coach | Tactical BI |
|---|---|
| Match statistics | Weekly and monthly reports |
| Adjusting the line-up | Reallocating budget or staff |
| Next few matches | Coming weeks to a quarter |
| Coach | Department and middle managers |

Tactical BI supports middle managers who run departments, campaigns and projects. It compares performance over weeks to quarters, against targets, and helps allocate resources.

## 2. How It Works

| Attribute | Tactical BI |
|---|---|
| Users | Department heads, product managers, regional managers |
| Time horizon | Weeks to a quarter |
| Refresh | Daily to weekly |
| Detail | Aggregated by week, channel, region, product category; drill-down available |
| Typical displays | Trend lines vs target, variance tables, bar charts by segment, funnels |
| Questions | Are we on track this month? Which campaign or region is underperforming? Where should we shift resources? |

**Characteristics:**
- **Comparison is central:** vs target, vs last period, vs same period last year.
- **Drill-down:** start at department level, click into channel, then campaign.
- **Mix of metrics:** leading and lagging, with guardrails.
- **Data source:** the warehouse, refreshed nightly, is usually enough.

**Common tactical analyses:** campaign performance reviews, monthly budget vs actual, sales by region vs quota, inventory planning for next quarter, staffing plans for peak season.

## 3. Worked Example
ShopLite's marketing manager reviews March by channel using the warehouse. Query (SQLite):

```sql
WITH rev AS (
  SELECT channel, SUM(total_amount) AS revenue, COUNT(*) AS orders
  FROM orders
  WHERE status = 'delivered'
    AND order_date >= '2026-03-01' AND order_date < '2026-04-01'
  GROUP BY channel
), sp AS (
  SELECT channel, SUM(spend) AS spend
  FROM marketing_spend
  WHERE date >= '2026-03-01' AND date < '2026-04-01'
  GROUP BY channel
)
SELECT rev.channel, revenue, orders, spend,
       ROUND(revenue / spend, 2) AS roas
FROM rev JOIN sp ON sp.channel = rev.channel;
```

Suppose the full-month results are:

| Channel | Revenue | Spend | ROAS | Target ROAS |
|---|---|---|---|---|
| Web | 84,000 | 28,000 | 3.0 | 2.5 |
| App | 30,000 | 15,000 | 2.0 | 2.5 |

Decision for April: keep total spend at 43,000 but move 3,000 from app to web, and run an A/B test on app onboarding to fix the low conversion behind the weak ROAS. That is a tactical decision: one department, next month, within the existing strategy.

## 4. Pitfalls
- **No target line.** A trend without a target leaves managers guessing whether it's good. Always show the target or prior period.
- **Over-aggregating.** A healthy total can hide one failing region. Provide drill-down.
- **Comparing incomplete periods.** Month-to-date vs a full previous month always looks bad. Compare like-for-like (first 15 days vs first 15 days).
- **Seasonality blindness.** December vs November in retail is not a fair comparison. Use year-over-year too.
- **Reacting to noise.** A one-week dip may be random. Look at several periods before reallocating.

## 5. Try It
1. Classify: (a) "Should we enter the US market?" (b) "Which 3 campaigns should get more budget next month?" (c) "Which orders are late right now?"

<details><summary>Answer</summary>

(a) strategic, (b) tactical, (c) operational.
</details>

## 6. Recall
Q: Who uses tactical BI?
A: Middle managers running departments, campaigns and regions.

Q: What time horizon does tactical BI cover?
A: Weeks to a quarter.

Q: Why must tactical comparisons be like-for-like?
A: Comparing a partial month to a full month, or a seasonal peak to a normal month, gives misleading conclusions.

Q: What feature lets a manager go from department totals to campaign details?
A: Drill-down.

@@ 3 | TOPIC | Strategic BI |  | SHOULD
# Strategic BI

## 1. In Simple Words
**Analogy: a ship's captain planning a voyage across an ocean.** The captain studies long-range weather patterns, fuel costs and trade routes to choose the destination and route for the season. Hour-by-hour wave height is irrelevant at this level.

| Captain's voyage plan | Strategic BI |
|---|---|
| Choosing the destination | Setting company direction |
| Long-range weather patterns | Multi-year market and performance trends |
| Comparing routes | Scenario analysis |
| Captain and owners | Executives, board |

Strategic BI supports executives making long-term, high-stakes decisions: entering markets, launching product lines, acquisitions, pricing models. It relies on long time series, external data and scenarios.

## 2. How It Works

| Attribute | Strategic BI |
|---|---|
| Users | CEO, CFO, executive team, board, investors |
| Time horizon | Quarters to years |
| Refresh | Monthly to quarterly |
| Detail | Highly aggregated; a few headline KPIs |
| Typical displays | Executive scorecard, multi-year trends, market share, scenario tables |
| Questions | Where should we grow? Are we winning against competitors? What happens if...? |

**Inputs beyond internal data:**
- Market size and growth (industry reports)
- Competitor benchmarks
- Economic indicators (inflation, consumer confidence)
- Customer research and surveys

**Techniques:**
- **Trend and cohort analysis** over years.
- **Scenario analysis:** best / base / worst case with stated assumptions.
- **Forecasting** (see *Predictive Analysis*).
- **Balanced scorecard:** KPIs across financial, customer, internal process, and learning-and-growth perspectives.

## 3. Worked Example
ShopLite's board asks: *should we expand into Germany properly?* Currently a few DE customers order through the English site.

Internal analysis:
- DE customers: 4% of customers but growing 35% a year vs 10% overall.
- DE AOV: 72 vs overall 60.
- DE return rate: 9% vs 5% overall (German shoppers return more in many categories).

Scenario for year 1 after launching a German site (assumptions labelled):

| | Worst | Base | Best |
|---|---|---|---|
| New DE customers | 2,000 | 5,000 | 9,000 |
| Orders per customer | 1.5 | 2.0 | 2.3 |
| AOV | 65 | 72 | 75 |
| Revenue | 195,000 | 720,000 | 1,552,500 |
| Gross margin (after returns) | 45% | 50% | 52% |
| Gross profit | 87,750 | 360,000 | 807,300 |
| Launch + marketing cost | 400,000 | 400,000 | 400,000 |
| **Year-1 result** | **−312,250** | **−40,000** | **+407,300** |

Revenue = customers × orders × AOV (e.g. base: 5,000 × 2.0 × 72 = 720,000).

The board sees the base case roughly breaks even in year 1, and asks for a 3-year view plus sensitivity to the return rate, which is the biggest risk. BI's role: honest assumptions, clear ranges, no false precision.

## 4. Pitfalls
- **False precision.** Showing "year-3 revenue: 2,347,812" implies certainty you don't have. Use ranges and round numbers.
- **Hidden assumptions.** List every assumption; executives must be able to challenge them.
- **Only internal data.** Strategic choices need market context. Add external benchmarks.
- **Too much detail.** Executives want a few headline numbers with the option to drill in. Lead with the answer.
- **Confirmation bias.** Analysis built to justify a decision already made. Present the worst case honestly.

## 5. Try It
1. Recompute the best-case revenue if AOV were 70 instead of 75.
2. Name two external data sources useful for the Germany decision.

<details><summary>Answer</summary>

1. 9,000 × 2.3 × 70 = 1,449,000.
2. German e-commerce market reports, competitor pricing, return-rate benchmarks, consumer confidence index (any two).
</details>

## 6. Recall
Q: Who uses strategic BI?
A: Executives, the board and investors making long-term decisions.

Q: What is scenario analysis?
A: Modelling outcomes under different sets of stated assumptions, typically worst, base and best cases.

Q: Why does strategic BI need external data?
A: Long-term choices depend on markets and competitors, not only internal performance.

Q: What is a balanced scorecard?
A: A KPI framework covering financial, customer, internal process, and learning-and-growth perspectives.

@@ 2 | MODULE | Types of Data Analysis | The four analysis types | MUST
# Types of Data Analysis

Analysis questions climb a ladder of difficulty and value:

1. **Descriptive**: What happened?
2. **Diagnostic**: Why did it happen?
3. **Predictive**: What will probably happen?
4. **Prescriptive**: What should we do about it?

Each rung builds on the one below. You can't explain a drop (diagnostic) until you have measured it correctly (descriptive), and you can't recommend an action (prescriptive) without some idea of what will happen if you take it (predictive). Most BI work lives on the first two rungs; the higher rungs need more statistics and modelling, which Phase 2 begins.

**Shared analogy: a visit to the doctor.** Taking your temperature and blood pressure is descriptive. Finding that an infection causes the fever is diagnostic. Saying "without treatment this will get worse in three days" is predictive. Prescribing antibiotics is prescriptive. The four topics below follow ShopLite through all four rungs on a single problem: a drop in repeat purchases.

@@ 3 | TOPIC | Descriptive Analysis |  | MUST
# Descriptive Analysis

## 1. In Simple Words
**Analogy: a bank statement.** It lists what you spent, where, and when, with totals per category. It doesn't explain why you overspent or tell you what to do; it just summarises what happened, accurately.

| Bank statement | Descriptive analysis |
|---|---|
| List of transactions | Raw records |
| Total spent on groceries | Aggregations (sum, count, average) |
| This month vs last month | Period comparisons |
| Pie chart by category | Visual summary |

Descriptive analysis summarises historical data to answer "what happened?". It is the foundation of BI: every dashboard KPI, every monthly report is descriptive.

## 2. How It Works
**Tools of descriptive analysis:**

| Technique | Example |
|---|---|
| Counts and sums | Orders, revenue |
| Averages and medians | AOV, median delivery time |
| Rates and ratios | Conversion rate, return rate |
| Distributions | Histogram of order values |
| Grouping (segmentation) | Revenue by channel, country, category |
| Time comparisons | Month over month, year over year |
| Ranking | Top 10 products |
| Spread | Range, standard deviation (Phase 2) |

**Steps:**
1. Define the metric precisely (filters, date basis).
2. Aggregate at the right grain (day, week, customer).
3. Compare: to target, to previous period, across segments.
4. Visualise: lines for trends, bars for comparisons.
5. Describe in words, with numbers: "Revenue was X, up Y% on last month."

Descriptive analysis is not "easy" analysis: getting the definition, grain and filters exactly right is where most errors happen.

## 3. Worked Example
Using the small ShopLite sample data (8 orders, Jan–Mar 2026), monthly delivered revenue and orders:

```sql
SELECT strftime('%Y-%m', order_date) AS month,
       COUNT(*)                      AS orders,
       SUM(total_amount)             AS revenue,
       ROUND(AVG(total_amount), 2)   AS aov
FROM orders
WHERE status = 'delivered'
GROUP BY month
ORDER BY month;
```

Output on the sample:

```text
month   | orders | revenue | aov
2026-01 | 2      | 94.0    | 47.0
2026-02 | 2      | 69.0    | 34.5
2026-03 | 2      | 210.0   | 105.0
```

Repeat buyers on the same data:

```sql
SELECT COUNT(*) AS customers,
       SUM(CASE WHEN n >= 2 THEN 1 ELSE 0 END) AS repeaters
FROM (SELECT customer_id, COUNT(*) AS n
      FROM orders WHERE status = 'delivered'
      GROUP BY customer_id);
```

Result: 4 customers, 2 repeaters → repeat rate **50%**.

On real data at scale, ShopLite's descriptive dashboard shows: repeat purchase rate fell from 28% in Q4 to 22% in Q1. That is the "what happened". The next topic asks why.

## 4. Pitfalls
- **Wrong filters.** Including cancelled or test orders inflates numbers. State filters explicitly.
- **Mean hiding skew.** One big business order distorts AOV. Show the median too.
- **Incomplete periods.** The current month is partial; label it or exclude it.
- **Jumping to "why" too soon.** Get the description right first; many "problems" are definition errors.
- **Numbers without context.** "Revenue 210" means nothing without a comparison or target.

## 5. Try It
1. Using the sample data, how many orders are *not* delivered, and what are their statuses?
2. Write one sentence describing the monthly table above for a manager.

<details><summary>Answer</summary>

1. Two: order 103 (cancelled) and 106 (returned).
2. "March delivered revenue of 210 was the highest of the quarter, driven by a much larger average order (105)."
</details>

## 6. Recall
Q: What question does descriptive analysis answer?
A: What happened?

Q: Name four descriptive techniques.
A: Counts and sums, averages and medians, rates, distributions, segmentation, time comparisons, ranking (any four).

Q: Why is descriptive analysis harder than it looks?
A: Getting definitions, filters and grain exactly right is where most errors happen.

Q: Why show the median alongside the mean?
A: Outliers can distort the mean; the median shows the typical value.

@@ 3 | TOPIC | Diagnostic Analysis |  | MUST
# Diagnostic Analysis

## 1. In Simple Words
**Analogy: a mechanic finding why the car won't start.** The mechanic checks the battery, then the starter, then the fuel, ruling causes out one by one until the real one is found.

| Mechanic | Diagnostic analysis |
|---|---|
| "Car won't start" | A metric moved unexpectedly |
| Checking battery, fuel, starter | Breaking the metric down by segments and drivers |
| Ruling out causes | Testing hypotheses against data |
| Found: dead battery | Root cause identified |

Diagnostic analysis answers "why did it happen?". It drills into a descriptive finding, splits it into components and segments, and tests candidate explanations.

## 2. How It Works
**A practical diagnostic routine:**

1. **Confirm the change is real.** Check data loads, definitions, tracking changes. Is it bigger than normal week-to-week noise?
2. **Decompose the metric** into its drivers:
   - Revenue = orders × AOV
   - Orders = visits × conversion rate
   - AOV = items per order × price per item
3. **Segment:** by channel, country, device, category, customer type, new vs returning. Find where the change concentrates.
4. **Check the timeline:** when exactly did it start? Match it to events (releases, price changes, campaigns, outages).
5. **Form and test hypotheses** with data, ideally comparing affected vs unaffected groups.
6. **Report** root cause, evidence and confidence level.

**Techniques:** drill-down, variance decomposition, cohort analysis, funnel analysis, correlation (with care; see *Correlation vs Causation*), comparison of segments.

**Mix effect:** a total can change because the *mix* of segments changed, even if each segment is stable. Always check segment shares.

## 3. Worked Example
ShopLite's repeat purchase rate fell from 28% (Q4) to 22% (Q1).

**Step 1. Real?** Data loads are complete; definition unchanged. Quarterly rates have ranged 26–29% for two years, so 22% is outside the normal range.

**Step 2–3. Segment by acquisition channel:**

| Channel | Q4 customers | Q4 repeat | Q1 customers | Q1 repeat |
|---|---|---|---|---|
| Web | 3,000 | 30% | 3,000 | 29% |
| App | 1,000 | 22% | 3,000 | 15% |
| **Total** | 4,000 | **28%** | 6,000 | **22%** |

Check: Q4 = (3,000×0.30 + 1,000×0.22) / 4,000 = (900 + 220) / 4,000 = 28%. Q1 = (870 + 450) / 6,000 = 1,320 / 6,000 = 22%.

Two effects:
- **Mix:** app customers tripled and they repeat less.
- **Rate:** app repeat rate itself fell from 22% to 15%.

**Step 4. Timeline:** the app drop starts in mid-January, matching an app release that removed the "reorder" button.

**Step 5. Test:** customers on the old app version who never updated still repeat at 21%; updated users at 13%. Evidence points to the missing button.

**Report:** "Repeat rate fell mainly because of the app. Two causes: many more app customers (who repeat less), and the January release removed the reorder button, cutting app repeat rate from 22% to 15%. Confidence: high for the mix effect, medium-high for the button."

## 4. Pitfalls
- **Skipping the 'is it real?' check.** Many drops are tracking bugs. Verify data first.
- **Stopping at the first plausible story.** Test alternatives before declaring a cause.
- **Ignoring mix effects.** Totals can move while every segment is stable. Show segment shares.
- **Confusing correlation with cause.** Use comparisons between affected and unaffected groups.
- **Overclaiming certainty.** State confidence and what evidence would change your mind.

## 5. Try It
1. Revenue fell from 100,000 to 90,000. Orders went from 2,000 to 2,000. What changed, and what would you segment next?

<details><summary>Answer</summary>

AOV fell from 50 to 45, since orders were flat. Next, split AOV into items per order and price per item, and segment by category and discount usage.
</details>

## 6. Recall
Q: What question does diagnostic analysis answer?
A: Why did it happen?

Q: What is the first step of a diagnostic investigation?
A: Confirm the change is real: check data loads, definitions and normal variation.

Q: What is a mix effect?
A: A change in a total caused by a shift in the share of segments, even if each segment's rate is stable.

Q: Decompose revenue into two drivers.
A: Revenue = number of orders × average order value.

@@ 3 | TOPIC | Predictive Analysis |  | MUST
# Predictive Analysis

## 1. In Simple Words
**Analogy: a weather forecast.** Meteorologists use past patterns and current readings to say "70% chance of rain tomorrow". It's a probability, not a promise, and it gets less reliable the further ahead it looks.

| Weather forecast | Predictive analysis |
|---|---|
| Historical weather records | Historical business data |
| Today's pressure and wind | Current inputs (features) |
| Forecast model | Statistical or machine-learning model |
| "70% chance of rain" | Probability or range with uncertainty |
| Forecasts worse for next week | Accuracy drops with horizon |

Predictive analysis uses historical data and statistical models to estimate what will probably happen: next month's sales, which customers will churn, how many orders arrive on Black Friday.

## 2. How It Works
**Common predictive tasks:**

| Task | Output | Typical methods |
|---|---|---|
| Forecasting | Future value of a time series | Moving averages, exponential smoothing, ARIMA, Prophet, regression with seasonality |
| Classification | Probability of an event (churn, fraud) | Logistic regression, decision trees, gradient boosting |
| Regression | Numeric estimate (CLV, delivery time) | Linear regression, tree models |

**The workflow:**
1. Define the target precisely (e.g. churn = no order in next 90 days).
2. Gather features (recency, frequency, monetary value, channel).
3. Split data by time: train on the past, test on a later period.
4. Fit a model; compare it with a simple **baseline** (e.g. "same as last year").
5. Measure error: MAE (mean absolute error), MAPE (mean absolute percentage error), or accuracy/precision/recall for classifiers.
6. Report predictions **with uncertainty** (ranges or intervals).
7. Monitor accuracy over time and retrain.

**BI analyst's typical role:** simple forecasts in BI tools (most have built-in trend/forecast lines), RFM scoring, regression in Excel or Python. Complex models usually come from data scientists, but BI analysts present and monitor them.

## 3. Worked Example
Forecast ShopLite's April orders with a simple linear trend over recent months (fictional monthly order counts):

| Month | Index (x) | Orders (y) |
|---|---|---|
| Nov | 1 | 1,000 |
| Dec | 2 | 1,100 |
| Jan | 3 | 1,150 |
| Feb | 4 | 1,250 |
| Mar | 5 | 1,300 |

```python
from statistics import linear_regression  # Python 3.10+
x = [1, 2, 3, 4, 5]
y = [1000, 1100, 1150, 1250, 1300]
slope, intercept = linear_regression(x, y)
april = slope * 6 + intercept
print(round(slope, 1), round(intercept, 1), round(april))
```

Output:

```text
75.0 935.0 1385
```

The model says orders grow by about 75 per month, forecasting **1,385** for April. A naive baseline ("same as March") says 1,300. Check against reality next month: if April is 1,360, the trend model's error is 25 (1.8%), the baseline's is 60 (4.4%).

Caveats: five points is little data, there is no seasonality term, and November–December may include holiday effects. Report as "about 1,300–1,450".

## 4. Pitfalls
- **No baseline.** A complex model that can't beat "same as last year" adds nothing. Always compare.
- **Random train/test split on time data.** It leaks the future into training. Split by time.
- **Point forecasts without ranges.** Give an interval; decisions depend on the uncertainty.
- **Ignoring seasonality.** Retail has strong yearly cycles. Use year-over-year features or seasonal models.
- **Set and forget.** Behaviour changes; monitor accuracy and retrain.

## 5. Try It
1. With the slope and intercept above, what is the forecast for May (x = 7)?
2. Actual April = 1,420. Compute the absolute percentage error of the 1,385 forecast.

<details><summary>Answer</summary>

1. 75 × 7 + 935 = 1,460.
2. |1,420 − 1,385| / 1,420 = 35 / 1,420 ≈ 2.5%.
</details>

## 6. Recall
Q: What question does predictive analysis answer?
A: What will probably happen?

Q: Why compare a predictive model with a baseline?
A: To prove the model adds value over a trivial rule such as "same as last period".

Q: Why split time-series data by time rather than randomly?
A: A random split lets future information leak into training and overstates accuracy.

Q: What is MAPE?
A: Mean absolute percentage error: the average of |actual − forecast| / actual.

@@ 3 | TOPIC | Prescriptive Analysis |  | MUST
# Prescriptive Analysis

## 1. In Simple Words
**Analogy: a GPS navigation app.** It doesn't just show where you are (descriptive) or predict traffic (predictive). It recommends the best route, given your goal (arrive fastest) and constraints (avoid tolls), and re-routes when conditions change.

| GPS | Prescriptive analysis |
|---|---|
| Destination | Business objective (maximise profit) |
| Avoid tolls | Constraints (budget, stock, capacity) |
| Traffic prediction | Predictive model inputs |
| Suggested route | Recommended action |
| Re-routing | Updating recommendations as data changes |

Prescriptive analysis answers "what should we do?". It combines predictions with goals and constraints to recommend actions, often by comparing options or by optimisation.

## 2. How It Works
**Approaches, from simple to advanced:**

| Approach | How it works | Example |
|---|---|---|
| Business rules | If condition, then action | If stock < reorder point, reorder |
| Scenario comparison | Evaluate a few options with predicted outcomes | Compare three discount levels |
| Experimentation | A/B test options, choose winner | Test two email subject lines |
| Optimisation | Mathematical search for best option under constraints | Linear programming for budget allocation |
| Simulation | Run many random scenarios, pick robust option | Monte Carlo for inventory levels |
| Recommendation systems | Personalised next-best action | "Customers who bought X also bought Y" |

**Ingredients:**
1. A clear **objective** (maximise gross profit, minimise delivery cost).
2. **Decision options** (levers you control).
3. **Predicted outcomes** for each option.
4. **Constraints** (budget, capacity, policy).
5. A **decision rule** that picks the best option, plus human review.

Prescriptive output should always include expected impact, assumptions and risks. Humans keep the final call for high-stakes decisions.

## 3. Worked Example
Continuing the repeat-purchase story: the reorder button was removed. Options for ShopLite:

| Option | Cost | Predicted extra repeat customers per quarter | Gross profit per repeat customer | Expected net gain |
|---|---|---|---|---|
| A. Restore reorder button | 3,000 (dev time) | 200 | 33 | 200×33 − 3,000 = **3,600** |
| B. Win-back email with 10% discount | 1,500 + discount cost 4,000 | 250 | 33 | 8,250 − 5,500 = **2,750** |
| C. Both | 8,500 | 380 (overlap, less than 450) | 33 | 12,540 − 8,500 = **4,040** |

Gross profit per repeat customer = AOV 60 × margin 55% = 33.

Recommendation: **C**, if budget allows; otherwise **A** gives the best return for the lowest cost. Run B as an A/B test first, since its uplift estimate is the least certain.

A tiny budget-split optimisation in Python, choosing how to split 10,000 of ad spend between web and app in steps of 1,000, with diminishing returns (fictional response curves):

```python
import math

def revenue(web, app):
    # diminishing returns: each extra unit of spend brings less revenue
    return 4000 * math.log1p(web / 1000) + 2500 * math.log1p(app / 1000)

best = max(((w, 10000 - w) for w in range(0, 10001, 1000)),
           key=lambda s: revenue(*s))
print(best, round(revenue(*best)))
```

Output:

```text
(6000, 4000) 11807
```

The model recommends 6,000 to web and 4,000 to app. A human checks it against strategy (maybe app growth matters for other reasons) before acting.

## 4. Pitfalls
- **Recommending without predictions.** "Do X" needs an estimate of what X will achieve. Build the predictive step first.
- **Hidden constraints.** An optimal plan that ignores warehouse capacity fails. List constraints with stakeholders.
- **Double-counting overlapping effects.** Combined actions rarely add up fully. Estimate overlap.
- **Blind automation.** Fully automatic decisions can go wrong at scale. Keep human review and guardrails.
- **No follow-up.** Measure the outcome after acting and compare with the prediction.

## 5. Try It
1. If restoring the button cost 5,000 instead, what is option A's expected net gain? Does the recommendation change?

<details><summary>Answer</summary>

200 × 33 − 5,000 = 1,600. Option B (2,750) now beats A, and C becomes 12,540 − 10,500 = 2,040. B would be the best single choice, though the A/B test advice still applies because B's estimate is uncertain.
</details>

## 6. Recall
Q: What question does prescriptive analysis answer?
A: What should we do?

Q: Name the five ingredients of a prescriptive analysis.
A: Objective, decision options, predicted outcomes, constraints and a decision rule.

Q: Give three prescriptive approaches.
A: Business rules, scenario comparison, A/B testing, optimisation, simulation, recommendation systems (any three).

Q: Why keep humans in the loop for prescriptive recommendations?
A: Models miss context and constraints; high-stakes decisions need judgement and guardrails.
