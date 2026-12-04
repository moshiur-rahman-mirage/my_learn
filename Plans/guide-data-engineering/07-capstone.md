@@ 1 | MODULE | Phase 7 — Capstone: Meghna Foods Analytics Platform | Build, operate and review the platform end to end |
# Phase 7: Capstone, the Meghna Foods Analytics Platform

Now combine the parts. You will build a small but complete pipeline (raw, clean, mart, report) with quality gates and a reconciliation, design the production operating model (schedule, SLAs, incidents, security), and finish with an architecture review that sets a 12-month roadmap. The code in the first topic was executed with Python and SQLite; production syntax differs only in the points noted.

```mermaid
flowchart LR
    A["Mini pipeline with gates"] --> B["Operating model and SLAs"]
    B --> C["Architecture review and roadmap"]
```

@@ 2 | MODULE | Putting it together | A runnable pipeline, operations design and the review | MUST
# Putting it together

Three topics, in order: build and test an end-to-end pipeline, design how it runs in production, and review the architecture against requirements, risks and cost.

@@ 3 | TOPIC | Capstone: an end-to-end mini pipeline | Raw to clean to mart with quarantine, gates and reconciliation | MUST
# Capstone: an end-to-end mini pipeline

## 1. In Simple Words

**Analogy: a juice factory in miniature.** Fruit arrives (raw), bad fruit is set aside (quarantine), good fruit is washed and sorted (clean), then bottled with labels (mart), and a final check counts bottles against fruit weighed in (reconciliation).

## 2. How It Works

The pipeline stages:

1. **Raw:** everything as text with batch id.
2. **Clean:** cast types, drop exact duplicates, quarantine rows that fail rules (missing quantity), keep the reason.
3. **Mart:** join to the product dimension, compute `net_bdt = qty x price x fx_rate`.
4. **Gates:** no duplicate keys, no orphan facts, and totals reconcile with the clean layer.
5. **Report:** daily net sales by category.

In production each stage is a model or task orchestrated as a DAG (see the orchestration topic); here they are plain statements so you can run them.

```mermaid
flowchart LR
    R["raw_sale_line"] --> C["clean_sale_line"]
    R --> Q["quarantine"]
    C --> F["fact_sales"]
    P["dim_product"] --> F
    F --> G["Gates"]
    G --> REP["Daily report"]
```

## 3. Worked Example

Input: five raw rows, including one exact duplicate (line 3 twice), one USD line (JUICE, 50 units at USD 1.20, rate 110) and one row with empty quantity (line 4).

```python
import sqlite3
db = sqlite3.connect(":memory:")
db.executescript("""
create table raw_sale_line(id text, order_id text, sku text, qty text, price text, ccy text, fx text, sold_at text, _batch text);
insert into raw_sale_line values
 ('1','O1','MILK1L','100','80','BDT','1','2027-03-01','b1'),
 ('2','O1','GHEE500','10','500','BDT','1','2027-03-01','b1'),
 ('3','O2','JUICE','50','1.2','USD','110','2027-03-02','b1'),
 ('3','O2','JUICE','50','1.2','USD','110','2027-03-02','b1'),
 ('4','O3','MILK1L','','80','BDT','1','2027-03-02','b1');
create table dim_product(product_key integer primary key, sku text unique, category text);
insert into dim_product values (1,'MILK1L','Dairy'),(2,'GHEE500','Dairy'),(3,'JUICE','Beverage');
create table clean_sale_line as
 select distinct cast(id as int) line_id, order_id, sku, cast(qty as int) qty, cast(price as real) price,
        ccy, cast(fx as real) fx, sold_at from raw_sale_line where qty <> '';
create table quarantine as select *, 'missing qty' reason from raw_sale_line where qty = '';
create table fact_sales as
 select c.line_id, c.sold_at sale_date, p.product_key, c.qty, round(c.qty*c.price*c.fx,2) net_bdt
 from clean_sale_line c join dim_product p using(sku);
""")
```

Observed output of the checks:

```
raw rows      : 5
clean rows    : 3
quarantined   : 1
fact rows     : 3
dup keys      : 0
orphan facts  : 0
total net BDT : 19600.0
('2027-03-01', 'Dairy', 13000.0)
('2027-03-02', 'Beverage', 6600.0)
```

Reconcile: raw rows 5 = clean 3 + quarantined 1 + removed duplicates 1. Values: 100 x 80 = 8,000; 10 x 500 = 5,000; 50 x 1.2 x 110 = 6,600. Sum = 19,600 and Dairy day one = 13,000. The conservation rule `raw = clean + quarantined + duplicates` is a powerful generic gate.

To go to production: replace SQLite with PostgreSQL schemas (`raw`, `clean`, `mart`), add the `_loaded_at` metadata, run it from the orchestrator with the logical date, publish only if gates pass, and alert if quarantined rows exceed 1 percent of the batch.

## 4. Pitfalls

- **Silent drops.** Count every row in and out.
- **Casting failures killing the whole batch.** Quarantine bad rows.
- **Float arithmetic for money.** Use numeric/decimal in production (SQLite here uses real for brevity).
- **Duplicate detection only on exact copies.** Real duplicates may differ in a timestamp; define the key.
- **Gates that only log.** Make failure block publishing.

## 5. Try It

1. Add a rule that rejects negative prices and check the conservation equation.
2. Add a currency check: non-BDT rows must have fx greater than 1.

<details><summary>Answer</summary>
Add `and cast(price as real) >= 0` to the clean filter and send the others to quarantine with reason 'negative price'; the conservation equation then includes the new quarantine rows. For the currency rule, a violation count above zero should block publishing.
</details>

## 6. Recall

Q: What is the conservation check in a pipeline?
A: Rows in must equal rows out plus quarantined plus removed duplicates, so nothing disappears silently.

Q: Why use numeric/decimal for money in production?
A: Floating point can introduce rounding errors; decimal types are exact.

Q: What should block publishing?
A: Failed gates such as duplicate keys, orphan facts and reconciliation mismatches.

@@ 3 | TOPIC | Capstone: operating the platform | Schedules, SLAs, security, backups and incident drills | MUST
# Capstone: operating the platform

## 1. In Simple Words

**Analogy: running a train service, not just building the track.** Timetables, maintenance, a plan for breakdowns and clear announcements keep passengers trusting the trains. The platform needs the same.

## 2. How It Works

Operating model components:

| Area | Decisions |
|---|---|
| Schedule | Nightly DAG at 02:00, micro-batch stock every 15 minutes, monthly close process |
| SLAs | Sales mart ready by 06:00 on 98 percent of days; stock mart under 30 minutes old in working hours |
| Ownership | Source owners (contracts), data engineers (pipelines), analytics engineers (marts), report owners |
| On-call | Rota for pipeline failures, escalation path, runbooks |
| Security | Roles, RLS, masking, secrets in a vault, access reviews each quarter |
| Backup and recovery | Warehouse backups, tested restores, recovery time and point objectives, rebuild from raw as a second path |
| Change control | Git, pull requests, CI that builds changed models, release notes for metric changes |
| Cost | Monthly review of storage and compute, budgets |
| Documentation | Catalogue, lineage, metric cards, runbooks |

Recovery thinking: because bronze is immutable and silver and gold are rebuilt from it, a corrupted mart is recoverable by rerunning transformations for the affected range; the recovery objective is then bounded by rebuild time, not backup age.

**Drills:** quarterly, simulate a source schema change, a failed load and a restore, and time the response.

Link to governance: the BI platform is a controlled system for audit (access, change, backup, retention). If your company runs a GRC programme, plug these controls into it.

## 3. Worked Example

Capacity and recovery numbers for Meghna:

- Rebuild time: full silver and gold rebuild from raw takes 55 minutes for 3 years of data; a one-month backfill takes 4 minutes.
- Recovery objective: reports restored within 4 hours (RTO), up to 24 hours of data lag acceptable (RPO) because bronze can be reloaded from sources.
- Warehouse backup: nightly base backup plus WAL archiving to a second location; a restore test last quarter took 1 hour 40 minutes to recover a 250 GB database (a figure to measure for yourself), well within the 4-hour RTO.

Incident drill: ERP renames `price_unit` to `unit_price`. Detection by the schema check at 02:10 (extract fails with an explicit message), alert to on-call, mitigation: update staging model alias (15 minutes), rerun from step 2; mart ready 03:30 against a 06:00 SLA. Time budget: detection 10 minutes + fix 15 + rerun 55 = 80 minutes; 02:10 + 80 minutes = 03:30, matching the plan. Post-incident action: add the field to the contract's change-notice list and a CI test that compares extract schemas to the contract.

```mermaid
timeline
    title SLA incident drill
    02:00 : DAG starts
    02:10 : Schema check fails and alert sent
    02:25 : Staging alias fixed
    03:30 : Marts rebuilt and gates pass
    06:00 : SLA deadline met with margin
```

## 4. Pitfalls

- **Untested restores.** Test and time them.
- **No rota.** Failures wait until morning complaints.
- **Single person knowledge.** Document and rotate.
- **Metric changes without release notes.** Announce.
- **Only technical SLAs.** Include freshness from the user's view.

## 5. Try It

1. Draft an SLA table for three marts with owners.
2. Compute the time budget if detection takes 20 minutes, fix 30 and rebuild 70.

<details><summary>Answer</summary>
Total = 20 + 30 + 70 = 120 minutes. Starting from 02:00 plus the failure time, check that completion precedes the 06:00 deadline; if not, shorten detection or rebuild with partial reruns.
</details>

## 6. Recall

Q: Why can raw retention improve recovery?
A: Silver and gold can be rebuilt from raw, so recovery is bounded by rebuild time rather than backup age.

Q: What is a data incident drill?
A: A rehearsal of a failure scenario to test detection, response and recovery time.

Q: What should a platform SLA measure?
A: Data readiness and freshness from the consumer's point of view.

@@ 3 | TOPIC | Capstone: architecture review and 12-month roadmap | Risks, decisions, cost and a sequenced plan | MUST
# Capstone: architecture review and 12-month roadmap

## 1. In Simple Words

**Analogy: a building inspection before extending the house.** You check the foundations, wiring and plumbing against what you plan to add, list repairs by urgency, and schedule builders. An architecture review does the same for the platform.

## 2. How It Works

Review checklist:

| Area | Questions |
|---|---|
| Requirements | Do marts answer the top 20 business questions? Who uses them? |
| Data quality | Pass rate of tests, reconciliation to ERP, open incidents |
| Reliability | SLA attainment, MTTR, restore tested |
| Performance | p95 dashboard load, longest pipeline step |
| Security and privacy | RLS tested, PII classified, access reviews done |
| Cost | Monthly cost per user and per GB, trend |
| Maintainability | Test coverage, docs, bus factor |
| Scalability | Headroom versus growth forecast |
| Fit | Is the technology proportionate (see the platform decision record)? |

Prioritise improvements with a simple value-over-effort score and a risk override. Sequence respecting dependencies (contracts and tests before more sources; semantic layer before self-service).

**Roadmap themes:** (1) trust (tests, reconciliation, lineage), (2) coverage (new sources and marts), (3) self-service and semantic layer, (4) performance and cost, (5) advanced (CDC, streaming, lakehouse if justified, ML features).

Communicate to stakeholders: a one-page status with SLA attainment, adoption, top risks and the next quarter's commitments. Keep a decision log.

```mermaid
gantt
    title Meghna analytics roadmap
    dateFormat  YYYY-MM-DD
    axisFormat  %b
    section Trust
    Tests and reconciliation      :a1, 2027-04-01, 60d
    Lineage and catalogue         :a2, after a1, 60d
    section Coverage
    Production and WMS marts      :b1, 2027-05-01, 90d
    section Self-service
    Semantic layer v1             :c1, 2027-07-01, 75d
    section Scale
    CDC for stock moves           :d1, 2027-09-15, 60d
    Cost and performance review   :d2, 2027-12-01, 30d
```

## 3. Worked Example

Scoring candidate initiatives (value 1 to 5, effort 1 to 5, score = value / effort):

| Initiative | Value | Effort | Score |
|---|---|---|---|
| Tests and reconciliation on sales | 5 | 2 | 2.5 |
| Semantic layer v1 | 5 | 3 | 1.7 |
| Production and WMS marts | 4 | 4 | 1.0 |
| CDC for stock moves | 3 | 3 | 1.0 |
| Streaming scrap alerts | 2 | 5 | 0.4 |
| Lakehouse migration | 2 | 5 | 0.4 |

Ranking: tests (2.5), semantic layer (1.7), marts and CDC (1.0 each), then streaming and lakehouse (0.4). Adjustment: trust work comes first regardless, and the lakehouse is deferred with the review trigger recorded (facts above 500 million rows or a need for multi-engine access). Benefit check for tests: if wrong figures cost the business two decision errors a year at an estimated BDT 1.5 million each, the avoidable exposure is BDT 3 million a year, against an effort of two engineer-months (a team estimate). The checks run daily and make the trade-off clearly positive; document the assumption and revisit.

Final deliverables of the plan: contracts, models, tests, orchestrated DAG, semantic layer, access model, runbooks, ADRs, roadmap. You can now defend each design choice with numbers.

## 4. Pitfalls

- **Roadmap of technologies, not outcomes.** Tie each item to a business question or risk.
- **Skipping trust work for new features.** Bad numbers destroy adoption.
- **Scoring as truth.** Use it to start the discussion.
- **No decision log.** Future teams repeat debates.
- **No success measures.** Define adoption and SLA targets.

## 5. Try It

1. Score five of your own initiatives and rank them.
2. Write three success measures for the platform.

<details><summary>Answer</summary>
Examples: monthly active report users, SLA attainment above 98 percent, percentage of Tier 1 metrics with tests and an owner.
</details>

## 6. Recall

Q: What should come first on a data platform roadmap?
A: Trust work (tests, reconciliation, lineage), because adoption depends on correct numbers.

Q: What is a decision log for?
A: Recording why choices were made so they are not relitigated and can be revisited with triggers.

Q: How can you prioritise initiatives simply?
A: Score value over effort, then adjust for dependencies and risk.
