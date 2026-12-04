@@ 1 | MODULE | Phase 1 — Analytics Platform Foundations | OLTP versus analytics, architecture layers, and the Meghna Foods analytics platform |
# Phase 1: Analytics Platform Foundations

This plan goes deeper than the BI Analyst plan (dashboards, basic SQL) and the AI Engineering plan (models). It is about the plumbing and the architecture: how data leaves operational systems, gets modelled, stored, tested and served, so that every report in the company agrees.

The running example is the **Meghna Foods analytics platform**. Meghna Foods is a Dhaka food manufacturer with an Odoo-style ERP on PostgreSQL (sales, inventory, manufacturing), a separate warehouse management system, a distributor mobile app and spreadsheets from regional offices. Management wants one trusted view of sales, stock and production, refreshed every morning, with some figures hourly.

```mermaid
flowchart LR
    A["Sources: ERP, WMS, app, files"] --> B["Ingestion"]
    B --> C["Raw layer"]
    C --> D["Clean and conformed layer"]
    D --> E["Marts: sales, inventory, production"]
    E --> F["Semantic layer"]
    F --> G["Reports and dashboards"]
```

**How SQL is verified in this plan:** PostgreSQL was not available in the authoring environment. Queries marked as portable were executed with Python's sqlite3 (SQLite 3.50); PostgreSQL-only features (generate_series, GROUPING SETS, JSONB, partitioning DDL, EXPLAIN output) are labelled and were not executed here. Run them on your own PostgreSQL before relying on them.

@@ 2 | MODULE | Architecture and the running example | Why analytics needs its own platform and what Meghna Foods needs from it | MUST
# Architecture and the running example

Two topics set the stage: the difference between operational and analytical workloads, which explains every design decision later, and the Meghna Foods source systems and requirements, which every later topic builds on.

@@ 3 | TOPIC | OLTP versus OLAP and analytics architecture layers | Why you do not report from the ERP database | MUST
# OLTP versus OLAP and analytics architecture layers

## 1. In Simple Words

**Analogy: a shop counter versus the accountant's back office.** The counter handles many small fast tasks (sell one item, give change) and must never be blocked. The back office reads the day's receipts, groups them and compares weeks. If the accountant stands at the counter reading every receipt, customers queue. Operational databases are the counter; analytical platforms are the back office.

## 2. How It Works

| Property | OLTP (operational) | OLAP (analytical) |
|---|---|---|
| Typical query | Insert or update a few rows by key | Scan millions of rows, group and aggregate |
| Schema | Normalised (3NF) to avoid update anomalies | Denormalised (star) to speed reads |
| Storage | Row-oriented | Often column-oriented |
| Users | Applications, thousands concurrently | Analysts, tools, dozens to hundreds |
| History | Current state mostly | Full history, snapshots |
| Latency goal | Milliseconds | Seconds to minutes |

Running heavy aggregates on the ERP primary slows order entry and holds locks or consumes I/O. A read replica helps but does not fix the schema, the missing history or the cross-system joins.

**Typical layers** in a modern analytics platform:

| Layer | Purpose | Meghna example |
|---|---|---|
| Sources | Operational systems | ERP, WMS, distributor app, regional Excel |
| Ingestion | Move data out reliably | Batch extracts, change data capture |
| Raw (bronze) | Unchanged copy, append-only | raw.erp_sale_order_line |
| Clean (silver) | Typed, deduplicated, conformed keys | clean.sales_line |
| Marts (gold) | Business-ready models | mart.fact_sales, mart.dim_product |
| Semantic | Shared metric definitions | "Net sales BDT" defined once |
| Consumption | BI, notebooks, APIs, ML | Dashboards, monthly pack |

Cross-cutting: orchestration (when jobs run), data quality, security, lineage and cost control.

## 3. Worked Example

Query: "Net sales by region for the last 30 days". On the ERP, it joins sale orders, lines, customers, partners, taxes and regions: seven tables, some with 40 million rows, and uses an index meant for lookups. Measured trial on a replica (illustrative figures a team might record): 95 seconds and heavy I/O. On a daily-built mart table with one row per day, region and product (about 18,000 rows for a 30-day window), the same question reads one table and finishes in under a second.

Cost check on the mart size: 30 days x 12 regions x 50 products = 18,000 rows maximum, which is tiny, so scanning all of it is cheap. The trade-off is freshness: the mart is as current as its last refresh, so the platform states "data as of 06:00" on every report.

```mermaid
flowchart TB
    subgraph OLTP
      ERP[("ERP PostgreSQL")]
    end
    subgraph Analytics
      R["raw"] --> S["clean"] --> M["mart"]
    end
    ERP -->|"nightly extract or CDC"| R
    M --> BI["Reports"]
```

## 4. Pitfalls

- **Pointing BI tools at the ERP.** Fix: replica at minimum, platform preferably.
- **Treating the warehouse as a second ERP.** It is read-only for the business.
- **Skipping the raw layer.** Without it you cannot reprocess after fixing a bug.
- **Too many layers.** Add layers only when they solve a problem.
- **No freshness statement.** Users will assume real time.

## 5. Try It

1. List five queries in your company that hurt the operational database and where each would move.
2. Choose a freshness target for three reports (daily, hourly, near real time) and justify it.

<details><summary>Answer</summary>
Freshness should follow a decision: a monthly pack can be daily; stock-out alerts for plant managers may need hourly. Real time is expensive, so require a named decision that needs it.
</details>

## 6. Recall

Q: Why are analytical schemas denormalised?
A: To reduce joins and speed large reads, accepting duplicated attributes that are loaded by controlled pipelines.

Q: What is the purpose of a raw layer?
A: An unchanged, append-only copy so data can be reprocessed and audited after logic changes.

Q: Why separate analytics from the ERP database?
A: To protect transaction performance and to keep history and cross-system joins that the ERP does not provide.

@@ 3 | TOPIC | Meghna Foods sources, requirements and data contracts | Source inventory, business questions and agreements with data owners | MUST
# Meghna Foods sources, requirements and data contracts

## 1. In Simple Words

**Analogy: a restaurant's supplier list.** Before designing the menu you list suppliers, what each delivers, how often and in what condition. A data platform starts the same way: what each source provides, who owns it, how reliable it is and what we promise downstream.

## 2. How It Works

Steps: inventory sources, list business questions, derive the data needs, write contracts, then design.

**Source inventory (Meghna Foods):**

| Source | System | Key tables or files | Volume | Change pattern |
|---|---|---|---|---|
| ERP sales | PostgreSQL | sale_order, sale_order_line, partner | 2 million lines a year | Inserts and updates on status |
| ERP inventory | PostgreSQL | stock_move, stock_quant | 10 million moves a year | Append-heavy |
| Manufacturing | PostgreSQL | production_order, bom, work_order | 400,000 a year | Status updates |
| WMS | Vendor API | pallet scans | 5 million a year | Append |
| Distributor app | MongoDB export | orders, visits | 1 million a year | Updates |
| Regional targets | Excel | monthly sales target | 12 files a month | Replaced |

**Business questions** (each drives a mart): daily net sales by product, region and channel versus target; stock cover in days by warehouse; production yield and waste by line; distributor fill rate.

**Data contract** (agreement between producer and consumer) states: schema, types, meaning, freshness, completeness expectations, change notice period, owner and contact. Example fields: `sale_order_line.price_unit` is in BDT excluding VAT; `state` values are draft, sale, done, cancel; the table is loaded at 02:00; the owner warns two weeks before schema changes.

Prioritise by value and effort: start with sales (high value, clean data), then inventory, then production.

## 3. Worked Example

Contract excerpt in YAML for the sales line source:

```yaml
dataset: erp.sale_order_line
owner: erp-team@meghna.example
freshness: loaded by 02:30 daily
primary_key: [id]
columns:
  id:           {type: bigint, nullable: false}
  order_id:     {type: bigint, nullable: false}
  product_id:   {type: bigint, nullable: false}
  qty:          {type: numeric(12,3), min: 0}
  price_unit:   {type: numeric(14,2), unit: BDT, vat_included: false}
  write_date:   {type: timestamp, meaning: last modification time, used for incremental loads}
checks:
  - row_count_change_vs_yesterday_within: 20%
  - no_null: [order_id, product_id]
change_notice_days: 14
```

Capacity estimate: 2 million lines a year is about 5,500 a day, a few MB: even five years is about 10 million rows, trivial for PostgreSQL. This matters for choosing technology: Meghna does not need a big-data cluster; a PostgreSQL warehouse or a single-node columnar engine will do. The decision (documented) avoids over-engineering.

## 4. Pitfalls

- **Starting with technology.** Start with questions and volumes.
- **Unwritten assumptions** (units, VAT, time zone). Put them in contracts.
- **Ignoring spreadsheets.** They feed targets; control their template.
- **No owner per source.** Incidents bounce between teams.
- **Planning for imaginary scale.** Size from actual numbers.

## 5. Try It

1. Fill a source inventory table for your own company with volumes.
2. Write a contract for one table with five columns and two checks.

<details><summary>Answer</summary>
Include units, nullability, freshness and an owner. A check should be automatable, for example "row count within 20 percent of yesterday".
</details>

## 6. Recall

Q: What does a data contract contain?
A: Schema, meaning and units, freshness, quality expectations, owner and change notice rules.

Q: Why estimate data volume early?
A: To choose proportionate technology and avoid over-engineering.

Q: What drives the design of a mart?
A: The business questions it must answer.
