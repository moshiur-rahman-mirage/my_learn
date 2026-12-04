@@ 1 | MODULE | Phase 6 — Enterprise Reporting Architecture | Serving trusted numbers to many audiences with one set of definitions |
# Phase 6: Enterprise Reporting Architecture

The warehouse is only useful when the business trusts and uses its numbers. At Meghna Foods, the CEO, regional sales heads, plant managers and finance all ask for "net sales" and often get different answers, because each report defines it differently. Enterprise reporting architecture solves that with tiers of reports, a **semantic layer** holding one definition per metric, security that follows the user, and performance design.

This plan does not repeat dashboard design (see the BI Analyst plan). It focuses on architecture: where logic lives, how access is controlled and how reports are kept fast and consistent.

```mermaid
flowchart LR
    M["Marts"] --> S["Semantic layer: metrics and dimensions"]
    S --> D["Dashboards"]
    S --> P["Paginated and regulatory reports"]
    S --> X["Self-service and notebooks"]
    S --> A["APIs and embedded analytics"]
    G["Security and governance"] -.-> S
```

@@ 2 | MODULE | Serving layer | Report tiers, semantic layer, security and performance | MUST
# Serving layer

Four topics: the types of reporting and who owns each, the semantic layer and metric definitions, row-level security and privacy, and performance and refresh strategy.

@@ 3 | TOPIC | Reporting tiers and architecture patterns | Governed, departmental and ad-hoc reporting | MUST
# Reporting tiers and architecture patterns

## 1. In Simple Words

**Analogy: a restaurant with a set menu, a salad bar and a kitchen you can book.** The set menu (governed reports) is the same every time and checked for quality. The salad bar (self-service) lets people mix approved ingredients. The booked kitchen (ad hoc) lets experts cook anything but nobody quotes its dishes as the official menu.

## 2. How It Works

| Tier | Audience | Source | Control | Example |
|---|---|---|---|---|
| Tier 1 governed | Board, regulators, finance | Certified marts and semantic layer | Change control, tests, sign-off | Monthly management pack, VAT reconciliation |
| Tier 2 departmental | Sales, plant, supply chain | Certified marts | Department owner, review | Regional sales scorecard |
| Tier 3 self-service | Analysts | Semantic layer with approved datasets | Guidelines, labelled "uncertified" | Ad hoc promotion analysis |
| Tier 4 exploration | Data team | Any layer including silver | Sandbox | Hypothesis testing |

Report types: **operational** (daily, lists and alerts), **analytical** (dashboards, trends), **paginated** (invoices, statements, regulatory formats), **embedded** (inside the distributor app), **extracts and APIs** (to other systems).

Architecture patterns:

| Pattern | Idea | Trade-off |
|---|---|---|
| Central BI team builds all | Highest consistency | Bottleneck |
| Hub and spoke | Central platform and semantic layer, spokes build reports | Needs standards |
| Data mesh style (domain ownership) | Domains publish data products with contracts | Needs maturity (verify suitability for team size) |

Principles: logic belongs upstream (in models or the semantic layer), not duplicated in each report; certify datasets and show certification status; report catalog lists owner, purpose, refresh and consumers; retire unused reports (usage logs).

## 3. Worked Example

Meghna report inventory audit: 140 reports found; usage logs show 38 opened in the past 90 days.

| Measure | Value |
|---|---|
| Reports total | 140 |
| Used in 90 days | 38 |
| Unused | 102 (73 percent) |
| Reports with their own net sales formula | 17 |
| Distinct net sales results for the same month | 4 |

Actions: retire the 102 unused after notice (archive definitions); consolidate the 17 formulas into one semantic-layer metric; move the 5 reports used by the board into Tier 1 with tests. Result target: one certified "Net sales" value that all Tier 1 and 2 reports use, with a monthly reconciliation to the ledger that finance signs. Check: 102/140 = 0.729, so 73 percent, supports a retirement drive; the effort of maintaining 140 reports shrinks to 38 plus the consolidated metrics.

## 4. Pitfalls

- **Every request becomes a new report.** Offer self-service on certified data.
- **Logic copied into each dashboard.** Centralise.
- **Unlabelled certification.** Users cannot tell official from experimental.
- **No retirement process.** Reports pile up.
- **Overbuilding governance for small teams.** Start with a few Tier 1 reports.

## 5. Try It

1. Classify your five most used reports into tiers.
2. Find two metrics that have more than one definition in your company.

<details><summary>Answer</summary>
Typical offenders: net sales (VAT, discounts, returns), active customer, stock on hand (reserved or not). Write the one definition and assign an owner.
</details>

## 6. Recall

Q: What is the purpose of reporting tiers?
A: To match control and effort to the audience and risk, separating official numbers from exploration.

Q: Where should metric logic live?
A: Upstream in models or the semantic layer, not duplicated in each report.

Q: What is a paginated report?
A: A fixed-layout report suited to printing or regulatory formats, such as invoices and statements.

@@ 3 | TOPIC | Semantic layer and metric definitions | One definition of net sales for every tool | MUST
# Semantic layer and metric definitions

## 1. In Simple Words

**Analogy: a dictionary the whole company uses.** If sales and finance each define "net sales" in their own words, arguments never end. A semantic layer is the agreed dictionary that every report looks up.

## 2. How It Works

A **semantic layer** sits between the warehouse and tools. It defines:

- **Entities and relationships** (sales joins product by product_key).
- **Dimensions** (region, category, month) and their hierarchies (division, district, outlet).
- **Measures/metrics** with exact formulas, filters, units, and aggregation rules (sum, distinct count, ratio).
- **Time logic** (month to date, same period last year, rolling 12 months, fiscal calendar).
- **Access rules.**

Implementations: BI-tool semantic models (Power BI datasets, Looker LookML, Superset datasets), headless metric layers (dbt Semantic Layer, Cube, MetricFlow; verify current products), or governed SQL views. Choose according to which tools consume it: a tool-independent layer avoids duplicate definitions across tools.

Metric types: **simple** (sum of net_amount), **ratio** (scrap / total, always sum numerator and denominator first), **derived** (gross margin = net sales - cost), **cumulative** (running total), **conversion** (funnel step ratios).

Documented definition card: name, definition in business words, formula, grain, filters, owner, source, known caveats, version history. Example caveat: returns posted in a later month reduce net sales in that month, not the original.

Version metric definitions in Git and announce changes; when a definition changes, show the old and new values side by side for a period.

## 3. Worked Example

Meghna's "Net sales (BDT)" is defined: invoiced line amount after discounts, excluding VAT, converted at the transaction-date rate, including returns as negatives, excluding cancelled orders.

Definition as a governed SQL view (PostgreSQL-style syntax; the logic is portable):

```sql
create view semantic.net_sales as
select d.month, p.category, r.division,
       sum(f.net_amount_bdt) as net_sales_bdt,
       sum(f.qty)            as qty
from mart.fact_sales f
join mart.dim_date d using (date_key)
join mart.dim_product p using (product_key)
join mart.dim_region r using (region_key)
where f.order_state <> 'cancel'
group by 1,2,3;
```

Ratio metric: average selling price = sum(net_amount_bdt) / sum(qty), never the average of line prices. Numeric check: two lines, 100 units at 80 and 10 units at 500. Sum of amounts 8,000 + 5,000 = 13,000; units 110; ASP = 13,000/110 = 118.18. The naive average of line prices (80 + 500)/2 = 290 is wrong, because it ignores volume weighting. A time-comparison metric follows the same rule: daily totals of 21,800 and 27,000 give +23.9 percent ((27,000-21,800)/21,800 = 0.2385), computed from totals, not from averaged ratios.

## 4. Pitfalls

- **Ratios averaged across rows.** Sum parts then divide.
- **Hidden filters** in dashboards that change numbers. Put them in the definition.
- **Metric changes without notice.** Version and announce.
- **Semantic layer per tool.** Duplicates logic; prefer one source.
- **Overloading the layer with every measure.** Curate.

## 5. Try It

1. Write a definition card for "Active distributor".
2. Compute ASP for 250 units at 90 and 50 units at 300.

<details><summary>Answer</summary>
Amount = 22,500 + 15,000 = 37,500; units = 300; ASP = 125. The simple average of prices would be 195, which is wrong.
</details>

## 6. Recall

Q: What does a semantic layer provide?
A: Shared definitions of entities, dimensions and metrics so all tools give consistent numbers.

Q: How should a ratio metric be aggregated?
A: Sum the numerator and denominator separately, then divide.

Q: What goes on a metric definition card?
A: Name, business definition, formula, grain, filters, owner, source, caveats and version.

@@ 3 | TOPIC | Security, row-level access and privacy | Giving each user only what they should see | MUST
# Security, row-level access and privacy

## 1. In Simple Words

**Analogy: a hotel key card.** The same card system opens the guest's own room, the gym and the lift, but not other rooms. Row-level security gives each user a key that opens only their rows.

## 2. How It Works

Layers of control:

| Layer | Mechanism |
|---|---|
| Authentication | Single sign-on, MFA, service accounts for pipelines |
| Authorisation | Roles (analyst, regional manager, finance), least privilege |
| Row-level security (RLS) | Rows filtered by user attributes (region) |
| Column-level security and masking | Hide or mask phone, salary, cost price |
| Encryption | In transit (TLS) and at rest |
| Audit | Who queried what |

PostgreSQL RLS (not executed here):

```sql
alter table mart.fact_sales enable row level security;
create policy region_policy on mart.fact_sales
  using (region_key in (select region_key from security.user_region
                        where username = current_user));
```

Role design: grant to roles, not users; keep a mapping table from users to regions maintained from HR or IAM. Remember that the table owner and superusers bypass RLS unless forced (`force row level security`), and BI tools that connect with one service account defeat per-user RLS; use the tool's own RLS feature or pass user identity.

**Privacy:** classify columns (public, internal, confidential, personal). Techniques: masking (show last 3 digits of phone), hashing or tokenising identifiers, aggregation thresholds (hide groups under 5 customers), pseudonymised data for analysts. Check obligations under applicable Bangladeshi data protection rules and sector requirements (verify current law and regulator guidance; status and scope change).

Cost price and margin are commercially sensitive: restrict columns to finance and management.

## 3. Worked Example

Roles at Meghna: `sales_head_dhaka`, `sales_head_ctg`, `finance`, `analyst`. Mapping table `security.user_region(username, region_key)`:

| username | region_key |
|---|---|
| rahim | 1 (Dhaka) |
| nusrat | 2 (Chattogram) |

With the RLS policy, rahim runs the same dashboard query as nusrat and sees only Dhaka rows. Using the five sample facts from the star schema topic, `select sum(net_amount) from fact_sales` returns the Dhaka total for rahim and the Chattogram total for nusrat. Dhaka rows are 8,000 + 10,000 + 5,000 + 7,200 = 30,200 and Chattogram has 4,800; together 35,000, equal to the unrestricted total, so the rule partitions the data without loss. Test plan: log in as each test user, run the same query, verify totals sum to the whole; attempt to read other regions; verify finance sees all but cost price hidden for sales roles.

## 4. Pitfalls

- **Shared service account in BI.** RLS is bypassed. Pass identity.
- **Security only in the dashboard.** Users with direct SQL access bypass it. Enforce in the database or semantic layer.
- **Hard-coded user lists.** Use mapping tables.
- **Masking in the report but not the extract.** Apply consistently.
- **No audit.** Log access to sensitive datasets.

## 5. Try It

1. Write the policy for a plant manager seeing only their plant.
2. List which columns in your marts are personal data.

<details><summary>Answer</summary>
Policy mirrors the region one with plant_key and a user_plant mapping. Typical personal columns: customer name, phone, address, national ID, email.
</details>

## 6. Recall

Q: What is row-level security?
A: A rule that filters which rows each user can see, based on their identity or attributes.

Q: Why does a shared service account defeat RLS?
A: Because the database sees one identity for all users, so per-user filters cannot apply.

Q: Name two privacy techniques for analytics data.
A: Masking and pseudonymisation (also aggregation thresholds).

@@ 3 | TOPIC | Performance, caching and refresh strategy | Making reports fast and honest about freshness | SHOULD
# Performance, caching and refresh strategy

## 1. In Simple Words

**Analogy: a bakery with a morning batch and a warm tray.** Most bread is baked early and sold all day (precomputed). A few items are baked to order (live queries). The sign on the counter tells customers when the batch was baked (freshness label).

## 2. How It Works

Levers, from cheapest to costliest:

| Lever | Effect |
|---|---|
| Model for the question | Right grain and star schema |
| Aggregate tables | Pre-sum to day-region-SKU for dashboards |
| Indexes and partitions | Faster scans (PostgreSQL) |
| Extract or import mode in the BI tool | In-memory copy, fast but stale |
| Query cache | Same query within a window returns cached result |
| Incremental refresh | Refresh only recent partitions |
| DirectQuery or live connection | Always fresh, depends on database speed |

Freshness tiers: batch (daily), micro-batch (15 minutes), live. Choose per report; state "data as of" on each report.

Design for load: dashboards open at 09:00 by many users create a spike, so schedule refresh before then, cache the first load, and avoid per-user heavy queries (limit visuals per page, avoid unbounded filters).

**Capacity thinking:** concurrent users x queries per page load x query cost. For example 60 users loading a 10-visual page produce 600 queries; if each takes 0.5 seconds on a single connection pool of 10, total work 300 seconds / 10 = 30 seconds of wall time for the surge, which is too slow, so cache or aggregate.

Monitor: slowest queries, p95 page load, refresh duration, failed refreshes.

## 3. Worked Example

Dashboard "Daily Sales" queries `fact_sales` (36 million rows). Direct query: 6 seconds per visual, 8 visuals, loaded in parallel across 4 connections: 8 x 6 / 4 = 12 seconds.

Add an aggregate table `agg_sales_daily` (date, region, category): 1,095 days x 12 regions x 5 categories = 65,700 rows. Visuals now take 0.1 seconds: 8 x 0.1 / 4 = 0.2 seconds. Speed-up = 12 / 0.2 = 60 times. Freshness trade-off: aggregate is rebuilt at 06:00 and incrementally every hour for the current day (reprocess only today's partition), and the dashboard shows "Data as of 14:00". Aggregate build query for one day (PostgreSQL style):

```sql
delete from mart.agg_sales_daily where sale_date = current_date;
insert into mart.agg_sales_daily
select f.sale_date, r.region_key, p.category, sum(f.net_amount_bdt), sum(f.qty)
from mart.fact_sales f join mart.dim_product p using (product_key)
join mart.dim_region r using (region_key)
where f.sale_date = current_date group by 1,2,3;
```

Reconciliation test: sum over the aggregate for any day must equal the sum over the fact for that day.

## 4. Pitfalls

- **Aggregates drifting from facts.** Reconcile automatically.
- **Too many aggregates** to maintain. Build for real queries.
- **Hidden staleness.** Always label freshness.
- **Huge dashboards.** Split pages and limit visuals.
- **Tuning the BI tool when the model is wrong.** Fix the model first.

## 5. Try It

1. Estimate rows for an aggregate by month, region and category with 36 months, 12 regions, 5 categories.
2. Compute surge wall time for 100 queries at 0.4 seconds on 5 connections.

<details><summary>Answer</summary>
36 x 12 x 5 = 2,160 rows. Surge: 100 x 0.4 / 5 = 8 seconds.
</details>

## 6. Recall

Q: Why show "data as of" on reports?
A: So users know how fresh the numbers are and do not assume real time.

Q: What is the cheapest performance lever?
A: Modelling the data at the right grain, before adding hardware or caching.

Q: How do you protect aggregates from drifting?
A: Reconcile aggregate totals with the fact table in automated tests.
