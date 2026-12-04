@@ 1 | MODULE | Phase 4 — ETL, ELT and Data Pipelines | Moving, transforming and testing data reliably and repeatedly |
# Phase 4: ETL, ELT and Data Pipelines

A pipeline is only useful if it is **correct, repeatable and observable**. This phase covers how data moves (batch, incremental, change data capture, streaming), how to make jobs safe to re-run, how to orchestrate and test them, and how to see when something breaks. Python examples were executed with `python -I` against SQLite; orchestration and streaming configurations are illustrative and were not run here.

```mermaid
flowchart LR
    S["Source"] --> E["Extract"]
    E --> L["Load to raw"]
    L --> T["Transform in warehouse"]
    T --> Q["Quality checks"]
    Q --> P["Publish marts"]
    O["Orchestrator"] -.-> E
    O -.-> T
    O -.-> Q
```

@@ 2 | MODULE | Ingestion and loading | ETL versus ELT, incremental loads, CDC and idempotency | MUST
# Ingestion and loading

Three topics on getting data in: choosing ETL or ELT and an ingestion pattern, loading only what changed (watermarks and change data capture), and making every job idempotent so retries and backfills are safe.

@@ 3 | TOPIC | ETL, ELT and ingestion patterns | Where transformation happens and how data lands | MUST
# ETL, ELT and ingestion patterns

## 1. In Simple Words

**Analogy: groceries.** ETL is washing, peeling and chopping vegetables at the market before carrying them home (transform before load). ELT is carrying everything home in bags and prepping in your own kitchen (load first, transform in the warehouse). Cheap powerful kitchens (modern warehouses) made ELT popular, but sometimes you still chop at the market, for example to remove personal data before it travels.

## 2. How It Works

| | ETL | ELT |
|---|---|---|
| Transform location | Separate engine before the warehouse | Inside the warehouse with SQL |
| Raw data kept? | Often no | Yes, raw layer |
| Reprocessing | Rerun the source extract | Rerun SQL over raw |
| Good for | Masking, heavy parsing, legacy targets | Analytics on scalable warehouses |
| Typical tools | Custom Python, SSIS, Talend | dbt, SQL, Fivetran or Airbyte style loaders |

**Ingestion patterns:**

| Pattern | How | Use |
|---|---|---|
| Full snapshot | Copy entire table each run | Small tables, reference data |
| Incremental by timestamp | Pull rows changed since last watermark | Tables with reliable `write_date` |
| Change data capture (CDC) | Read the database log (WAL in PostgreSQL) for inserts, updates, deletes | Large tables, deletes matter, low latency |
| API pull | Paged HTTP requests with cursors | WMS, SaaS tools |
| File drop | CSV or Excel to a folder or bucket | Regional targets |
| Event stream | Messages from a queue | App events, near real time |

Choose by need: if a table has 3,000 rows, full snapshot is the simplest correct answer; if it has 200 million, incremental or CDC is needed.

Landing format: store raw extracts with metadata columns: `_loaded_at`, `_source_file`, `_batch_id`. Keep types loose in raw (text if unsure) and cast in the clean layer so a type surprise does not fail ingestion.

PostgreSQL CDC needs `wal_level = logical` and a replication slot; unmonitored slots retain WAL and can fill the disk.

## 3. Worked Example

Pattern choice for Meghna sources:

| Source table | Rows | Pattern | Reason |
|---|---|---|---|
| ERP product, partner | 20,000 | Full snapshot nightly | Small, simple |
| ERP sale_order_line | 10 million | Incremental on write_date plus nightly reconcile | Reliable timestamp |
| ERP stock_move | 50 million | CDC | Append-heavy, deletes of drafts matter |
| WMS pallet scans | 5 million | API pull with cursor | Only API available |
| Regional targets | 12 files | File drop to raw with file name | Spreadsheet |

Cost of full snapshot for stock_move: 50 million rows x about 100 bytes = 5 GB a night, compared with CDC volume of roughly 30,000 changes a day x 100 bytes = 3 MB. The difference (5,000 MB versus 3 MB) justifies CDC's operational complexity for that table only.

A landing statement in PostgreSQL (not executed here):

```sql
create table raw.erp_sale_order_line (
  id bigint, order_id bigint, product_id bigint, qty text, price_unit text, write_date text,
  _loaded_at timestamptz default now(), _batch_id text
);
```

## 4. Pitfalls

- **ETL into a black box with no raw copy.** You cannot replay.
- **Trusting write_date blindly.** Some updates do not touch it; reconcile regularly.
- **Ignoring deletes.** Incremental loads miss them. Use CDC or soft-delete flags or a periodic key comparison.
- **Unbounded replication slots** fill disks. Monitor.
- **Heavy extracts on peak hours.** Schedule and throttle, or use a replica.

## 5. Try It

1. Choose a pattern for each of five of your own tables.
2. Estimate nightly load size for a full snapshot of 8 million rows at 150 bytes.

<details><summary>Answer</summary>
8,000,000 x 150 = 1.2 GB. Acceptable nightly for many setups, but compare with incremental size and the time the source can bear.
</details>

## 6. Recall

Q: What is the main difference between ETL and ELT?
A: ETL transforms before loading into the target; ELT loads raw data first and transforms inside the warehouse.

Q: Which ingestion pattern captures deletes naturally?
A: Change data capture from the database log.

Q: Why keep a raw layer?
A: To replay and audit transformations without re-extracting from the source.

@@ 3 | TOPIC | Incremental loads, watermarks and CDC | Loading only what changed without losing rows | MUST
# Incremental loads, watermarks and CDC

## 1. In Simple Words

**Analogy: a bookmark in a long diary.** Each day you read only the pages after the bookmark, then move it. If a page was edited after you passed it, you would miss it unless the diary tells you which pages changed. The watermark is the bookmark; the edits are updates your incremental load must catch.

## 2. How It Works

**Watermark pattern:**

1. Read the stored watermark (last processed `write_date`).
2. Extract rows with `write_date > watermark` (often with a small overlap, such as 5 minutes, to catch late commits).
3. Upsert into the target by primary key.
4. Only after success, advance the watermark to the maximum timestamp seen.

Because the upsert is idempotent, an overlap does no harm. Store the watermark in a state table, and update it in the same transaction as the load where possible.

Risks: rows committed late with an earlier timestamp (long transactions), clock skew, updates that do not touch the column, hard deletes. Mitigation: overlap window, periodic full-key reconciliation (compare counts and checksums per day), soft deletes.

**CDC tools** (examples; verify current versions): Debezium reads PostgreSQL's logical replication and publishes events (insert, update, delete, with before and after images) to Kafka; managed services offer similar. The warehouse then applies events to tables, using operation type and sequence.

**Applying events:** keep latest per key: `row_number() over (partition by id order by lsn desc) = 1`, then merge; deletes become tombstones or flags.

Late-arriving data: a sale of January loaded in March must still land in January's partition and trigger rebuild of affected aggregates.

## 3. Worked Example

Executed Python with SQLite. Source rows: id 1 (updated 28 Feb), id 2 (1 Mar 08:00), id 3 (1 Mar 09:30). Target already holds id 1; watermark is 2027-03-01 00:00:00.

```python
wm = c.execute("select watermark from etl_state where job='sale_line'").fetchone()[0]
rows = c.execute("select id,qty,write_date from src where write_date > ? order by write_date", (wm,)).fetchall()
c.executemany("""insert into tgt values (?,?,?)
                 on conflict(id) do update set qty=excluded.qty, write_date=excluded.write_date""", rows)
if rows:
    c.execute("update etl_state set watermark=? where job='sale_line'", (max(r[2] for r in rows),))
```

Run output:

```
extracted 2 rows after 2027-03-01 00:00:00   (ids 2, 3 loaded)
extracted 0 rows after 2027-03-01 09:30:00   (second run: nothing new)
```

Then the source updates id 2 to qty 25 at 2027-03-02 07:00. Third run: `extracted 1 rows`, target id 2 becomes qty 25, watermark moves to 2027-03-02 07:00:00; the fourth run extracts 0. Re-running never duplicated rows, which shows idempotency. In production add the overlap (`wm - interval '5 minutes'`) and a nightly check comparing source and target row counts per day.

## 4. Pitfalls

- **Advancing the watermark before the load commits.** A crash then loses rows. Advance after.
- **Using `>=` without dedupe** or `>` with equal timestamps losing ties. Use overlap plus upsert.
- **Assuming no deletes.** Add reconciliation.
- **Timestamps in local time with daylight shifts.** Use UTC (Bangladesh has no DST currently, but sources may differ).
- **CDC without schema change handling.** Plan for added columns.

## 5. Try It

1. Modify the loop to use a 10-minute overlap and show it still gives the same final table.
2. Write a daily reconcile query comparing counts by day.

<details><summary>Answer</summary>
With upsert, extra overlapping rows rewrite identical values. Reconcile: `select date(write_date), count(*) from tbl group by 1` on both sides and diff the results; any mismatch flags the day for reload.
</details>

## 6. Recall

Q: When should the watermark advance?
A: Only after the batch has been successfully loaded.

Q: Why use an overlap window?
A: To catch rows that committed late with earlier timestamps; an idempotent upsert makes repeats harmless.

Q: What can incremental loads on timestamps miss?
A: Hard deletes and updates that do not change the timestamp.

@@ 3 | TOPIC | Idempotent pipelines, upserts and backfills | Safe to retry, safe to rerun | MUST
# Idempotent pipelines, upserts and backfills

## 1. In Simple Words

**Analogy: pressing the lift button.** Pressing it once or ten times gives the same result: the lift comes. An idempotent job gives the same final state whether it runs once or five times, so retries after a failure cannot double-count.

## 2. How It Works

Techniques:

| Technique | How |
|---|---|
| Upsert by key | `INSERT ... ON CONFLICT (key) DO UPDATE` (PostgreSQL 9.5 and later; SQLite 3.24 and later) |
| Delete and insert by partition | Delete the day or batch, insert it again, in one transaction |
| Overwrite partition | Replace a whole partition atomically (swap or truncate and load) |
| MERGE | SQL standard `MERGE` (PostgreSQL 15 and later) |
| Deterministic outputs | No `now()` or random in transformations that must be reproducible; pass the logical date as a parameter |
| Batch ids | Record which batch produced which rows to roll back one batch |

**Backfill:** reprocessing historical ranges after fixing logic or loading late data. With idempotent, date-parameterised jobs you can run a range of days, preferably in controlled parallelism. Check that downstream aggregates are rebuilt for the affected range.

**Atomic publish:** build into a staging table, validate, then swap names or insert in one transaction so users never see half-loaded data.

Exactly-once is mostly "at-least-once delivery plus idempotent writes".

## 3. Worked Example

Executed upsert in SQLite (same syntax as PostgreSQL):

```sql
insert into t values (2,25,'b'),(3,30,'b')
on conflict(id) do update set qty=excluded.qty, upd=excluded.upd;
```

Starting rows (1,10,a), (2,20,a); after one run: (1,10,a), (2,25,b), (3,30,b). Running the same statement again leaves the same three rows: the idempotency test passes.

Daily partition replace for the mart (PostgreSQL, not executed here):

```sql
begin;
delete from mart.fact_sales_daily where sale_date = :run_date;
insert into mart.fact_sales_daily
select sale_date, region_id, sku_id, sum(qty), sum(net_amount)
from clean.sales_line where sale_date = :run_date group by 1,2,3;
commit;
```

Backfill of January 2027 means running the job for 31 dates with `run_date` set to each. If each run takes 40 seconds, sequentially 31 x 40 = 1,240 seconds (about 21 minutes); with 4 parallel workers about 5 minutes (1,240/4 = 310 seconds). A check query compares total qty in the mart with the clean layer for the range and must be zero difference.

## 4. Pitfalls

- **Append-only loads without dedupe.** Retries double rows. Use keys or partition replace.
- **Non-atomic delete and insert.** Wrap in a transaction.
- **Jobs that depend on "today".** Pass the logical date as a parameter.
- **Backfill overloading the source.** Throttle.
- **Forgetting dependent tables.** Rebuild downstream.

## 5. Try It

1. Make a pipeline step idempotent: it currently inserts a CSV into a table each night.
2. Write the reconciliation for a backfill.

<details><summary>Answer</summary>
Add a batch key or business key and upsert, or delete the day's rows and reinsert in one transaction. Reconciliation: compare count and sum for the range between source and target; the difference should be zero.
</details>

## 6. Recall

Q: What does idempotent mean for a data job?
A: Running it multiple times leaves the same final state as running it once.

Q: How do you get effectively exactly-once results?
A: Combine at-least-once delivery with idempotent writes.

Q: Why pass the run date as a parameter?
A: So the same job can be reproduced and backfilled for any date.

@@ 2 | MODULE | Orchestration, transformation and quality | Scheduling DAGs, layered SQL transformations, tests and streaming | MUST
# Orchestration, transformation and quality

Data pipelines are chains of dependent tasks. These topics show how to schedule and retry them (orchestration), organise transformations as tested SQL models, test data with quality gates, handle streaming where it is needed, and observe the whole system.

@@ 3 | TOPIC | Orchestration with DAGs | Scheduling, dependencies, retries and sensors | MUST
# Orchestration with DAGs

## 1. In Simple Words

**Analogy: a kitchen pass with order tickets.** The head chef knows that sauce must be done before plating, that the oven needs 20 minutes, and what to do if a pan burns (retry or call for help). An orchestrator is the head chef for data jobs: it knows order, timing and failure rules.

## 2. How It Works

A **DAG** (directed acyclic graph) is a set of tasks and dependencies with no cycles. Orchestrators (Apache Airflow, Dagster, Prefect, cron plus scripts for the simplest cases; verify current versions) provide:

| Feature | Purpose |
|---|---|
| Schedule | Time-based or event or data-aware triggers |
| Dependencies | Task B runs only after A succeeds |
| Retries with backoff | Handle transient failures |
| Parameters / logical date | Reproducible runs and backfills |
| Sensors | Wait for a file or upstream table |
| Alerts and SLAs | Notify on failure or lateness |
| Concurrency pools | Limit load on sources |
| Logs and history | Audit and debugging |

Design principles: tasks small and idempotent; no heavy work in the orchestrator itself (it triggers, the database or workers compute); secrets in a vault, not in code; one DAG per domain, not one per table; clear ownership and on-call.

Airflow-style example (illustrative, not executed here):

```python
from airflow import DAG
from airflow.operators.bash import BashOperator
from datetime import datetime, timedelta

with DAG("meghna_daily", start_date=datetime(2027, 1, 1), schedule="0 2 * * *",
         catchup=False, default_args={"retries": 2, "retry_delay": timedelta(minutes=5)}) as dag:
    extract = BashOperator(task_id="extract_erp", bash_command="python extract.py --date {{ ds }}")
    load    = BashOperator(task_id="load_raw",    bash_command="python load_raw.py --date {{ ds }}")
    build   = BashOperator(task_id="build_marts", bash_command="dbt build --select tag:daily")
    test    = BashOperator(task_id="reconcile",   bash_command="python reconcile.py --date {{ ds }}")
    extract >> load >> build >> test
```

## 3. Worked Example

Meghna's nightly DAG at 02:00 Asia/Dhaka (cron expressions run in the scheduler's configured time zone; verify your setup):

```mermaid
flowchart LR
    A["Wait for ERP load flag"] --> B["Extract ERP sales"]
    A --> C["Extract stock moves"]
    A --> D["Pull WMS API"]
    B --> E["Load raw"]
    C --> E
    D --> E
    E --> F["Build clean layer"]
    F --> G["Quality gate"]
    G --> H["Build marts"]
    H --> I["Refresh dashboards"]
```

Timing budget: A waits at most 30 minutes; extracts run in parallel and take the longest (stock moves, 20 minutes); load raw 10; clean 15; quality gate 5; marts 20; refresh 5. Critical path = 30 + 20 + 10 + 15 + 5 + 20 + 5 = 105 minutes, so the finish time is about 03:45 and the dashboards are ready by the 06:00 target with a 2 hour 15 minute buffer. If a retry adds 10 minutes the target still holds; an SLA alert fires if the DAG is not done by 05:30.

## 4. Pitfalls

- **Heavy compute inside the orchestrator.** Push work to the warehouse.
- **Catch-up surprises.** Set catchup deliberately.
- **Silent failures.** Alert on failure and on lateness.
- **Cross-DAG hidden dependencies.** Make them explicit.
- **Secrets in DAG files.** Use connections and a vault.

## 5. Try It

1. Draw the DAG for your own daily report with timings and compute the critical path.
2. Decide the retry count and alert rules.

<details><summary>Answer</summary>
Critical path equals the longest dependent chain, not the sum of all tasks. Retries should cover transient errors (two or three with backoff); alert on final failure and on a missed deadline.
</details>

## 6. Recall

Q: What is a DAG in orchestration?
A: A graph of tasks with directed dependencies and no cycles.

Q: Why keep tasks idempotent?
A: Because the orchestrator will retry and backfill them.

Q: What is the critical path?
A: The longest chain of dependent tasks, which sets the minimum completion time.

@@ 3 | TOPIC | SQL transformations as models, dbt style | Layered, tested, documented SQL in version control | MUST
# SQL transformations as models, dbt style

## 1. In Simple Words

**Analogy: assembly stations.** Each station takes parts from the previous one, does one job and passes it on, with an inspector at each station. A model is a station: one SQL file producing one table or view from earlier models.

## 2. How It Works

Tools such as **dbt** (verify current version) treat each transformation as a `select` statement in a file. The tool builds a dependency graph from `ref()` calls, runs models in order and creates tables or views. Similar approaches: SQLMesh, plain SQL scripts in a repository with a runner.

Layer convention:

| Layer | Prefix | Purpose |
|---|---|---|
| Sources | `source()` | Declare raw tables, freshness checks |
| Staging | `stg_` | One per source table: rename, cast types, light cleaning |
| Intermediate | `int_` | Joins and business rules reused by marts |
| Marts | `dim_`, `fact_` | Final star schema tables |

Materialisation choices: view (always fresh, slower), table (rebuilt each run), **incremental** (only new or changed rows, with a unique key), and snapshot (SCD2 history captured by the tool).

Practices: SQL in Git with code review; tests declared next to models (unique, not_null, relationships, accepted_values, custom); documentation and lineage generated from the graph; separate dev, test and production schemas; CI that builds changed models on a small dataset.

An incremental model example (dbt-style Jinja, illustrative):

```sql
{{ config(materialized='incremental', unique_key='line_id') }}
select line_id, order_id, product_id, qty, net_amount_bdt, write_date
from {{ ref('stg_erp_sale_order_line') }}
{% if is_incremental() %}
where write_date > (select max(write_date) - interval '10 minutes' from {{ this }})
{% endif %}
```

## 3. Worked Example

Meghna staging model (PostgreSQL syntax; the casting logic is the same elsewhere):

```sql
-- models/staging/stg_erp_sale_order_line.sql
select
    id::bigint                          as line_id,
    order_id::bigint                    as order_id,
    product_id::bigint                  as product_id,
    nullif(qty, '')::numeric(12,3)      as qty,
    nullif(price_unit, '')::numeric(14,2) as price_unit,
    write_date::timestamp               as write_date
from {{ source('erp', 'sale_order_line') }}
where id is not null
```

Tests in YAML:

```yaml
models:
  - name: stg_erp_sale_order_line
    columns:
      - name: line_id
        tests: [unique, not_null]
      - name: product_id
        tests:
          - not_null
          - relationships: {to: ref('stg_erp_product'), field: product_id}
```

Run effect: `dbt build` creates staging views, then marts, then runs the tests; if `unique` on line_id fails (say 12 duplicates among 10,000,000 rows, a 0.00012 percent rate), downstream models are skipped so bad data does not reach dashboards, and the on-call engineer sees which test failed. The arithmetic: 12 / 10,000,000 = 1.2e-6, which is 0.00012 percent; any non-zero count fails a uniqueness test regardless of how small the rate is.

## 4. Pitfalls

- **One giant model.** Break into staging, intermediate and marts.
- **Business logic in BI tools.** Put it in tested models.
- **No tests.** A model without tests is a guess.
- **Incremental models never fully refreshed.** Schedule periodic full rebuilds.
- **Environment mix-ups.** Separate dev and prod targets.

## 5. Try It

1. Write a staging model for one of your tables with casts and a not_null filter.
2. Define two tests for a mart key.

<details><summary>Answer</summary>
Tests: unique and not_null on the primary key; relationships from fact foreign keys to dimension keys. These catch duplicates and orphan facts.
</details>

## 6. Recall

Q: What does ref() do in dbt?
A: It references another model and records the dependency so models run in the correct order.

Q: What is an incremental model?
A: One that processes only new or changed rows each run, merging them into the existing table by a unique key.

Q: Why layer staging, intermediate and marts?
A: To isolate cleaning, reusable logic and final presentation so each is simple and testable.

@@ 3 | TOPIC | Data quality tests, reconciliation and contracts | Gates that stop bad data before the dashboard | MUST
# Data quality tests, reconciliation and contracts

## 1. In Simple Words

**Analogy: airport baggage scanners.** Bags are checked before boarding; a suspicious one is pulled aside, not loaded into the plane. Quality checks stop bad data before it reaches reports, and tell you who owns the problem.

## 2. How It Works

Dimensions of data quality: **completeness** (no missing rows or values), **uniqueness**, **validity** (formats, ranges, allowed values), **consistency** (agrees across systems), **timeliness** (fresh enough), **accuracy** (matches reality, hardest to test).

Check types:

| Type | Example |
|---|---|
| Schema | Expected columns and types present |
| Volume | Row count within 20 percent of 7-day average |
| Null or key | No nulls in keys; no duplicate primary keys |
| Referential | Every fact product_key exists in dim_product |
| Range | qty >= 0; price between limits |
| Reconciliation | Sum of net sales in mart equals ERP for the day |
| Freshness | max(write_date) within 26 hours |
| Distribution | Share of null customers not above baseline |

Severity: **error** (stop the pipeline and block publishing), **warn** (continue and alert). Quarantine bad rows to an exceptions table with the reason so owners can fix them.

Contracts agreed with source owners reduce surprises; tests enforce them. Tools: dbt tests, Great Expectations, Soda (verify current versions), or plain SQL.

## 3. Worked Example

Executed in SQLite: a fact table with one duplicate line, one null foreign key and one negative quantity.

```python
checks = {
 "dup_pk":  "select count(*) from (select line_id from fs group by line_id having count(*)>1)",
 "null_fk": "select count(*) from fs where product_key is null",
 "neg_qty": "select count(*) from fs where qty<0",
}
for name, sql in checks.items():
    print(name, c.execute(sql).fetchone()[0])
```

Output: `dup_pk 1`, `null_fk 1`, `neg_qty 1`, and `rows (5, 6040)`.

Interpretation: three failed checks block publishing. The negative-quantity row may be a legitimate return, so the owner decides: map returns into a separate flagged measure. Reconciliation: the ERP's true total for the four real lines is 800 + 2,500 + 320 - 80 = 3,540, but the table sums to 6,040. The difference, 6,040 - 3,540 = 2,500, equals the duplicated line, so the reconciliation confirms the duplicate explains the whole gap. The key and uniqueness tests localise the fault; the reconciliation proves the size of its effect.

## 4. Pitfalls

- **Tests only on marts.** Test staging too to localise faults.
- **Everything is an error** leading to constant blocks, or everything a warning that nobody reads. Choose severity by impact.
- **No ownership of failures.** Route alerts to the data owner.
- **Thresholds hard-coded and stale.** Review quarterly.
- **Fixing in the warehouse silently.** Fix at the source or record a documented rule.

## 5. Try It

1. Write five checks for your most important fact table.
2. Decide which block publishing and which only warn.

<details><summary>Answer</summary>
Block on duplicate keys, null keys and reconciliation failure beyond a small tolerance; warn on mild volume drift or small null-rate increases.
</details>

## 6. Recall

Q: Name four dimensions of data quality.
A: Completeness, uniqueness, validity and timeliness (also consistency and accuracy).

Q: What is a reconciliation check?
A: Comparing a total or count in the warehouse with the source system for the same period.

Q: Why quarantine bad rows instead of dropping them?
A: So owners can see and fix the cause, and so the loss is visible and auditable.

@@ 3 | TOPIC | Streaming and near-real-time patterns | When batch is not enough and how Kafka-style streams work | NICE
# Streaming and near-real-time patterns

## 1. In Simple Words

**Analogy: a conveyor belt versus a delivery truck.** Batch is a truck arriving once a night with all the boxes. Streaming is a belt carrying boxes as they come. The belt gives you boxes sooner but needs more equipment and attention.

## 2. How It Works

Most reporting needs hourly or daily freshness, so streaming is justified only by a decision that cannot wait: fraud checks, stock-out alerts, live plant dashboards.

**Core concepts (Apache Kafka as the common example; verify current version):**

| Concept | Meaning |
|---|---|
| Topic | Named stream of events |
| Partition | Ordered shard of a topic; ordering is guaranteed within a partition only |
| Producer, consumer | Writers and readers |
| Consumer group | Consumers sharing partitions of a topic for scale |
| Offset | Position of a consumer in a partition |
| Retention | How long events are kept for replay |

Delivery semantics: at-most-once, at-least-once (default practical), exactly-once (needs idempotent producers and transactional or idempotent sinks).

**Stream processing** adds windows (tumbling, sliding, session), event time versus processing time, **watermarks** for late events and state stores. Engines: Kafka Streams, Flink, Spark Structured Streaming (verify current versions).

**Micro-batch** is a pragmatic compromise: run the incremental batch every 5 or 15 minutes. For Meghna, a 15-minute micro-batch of stock moves provides near-real-time stock cover without any stream engine.

Lambda and Kappa architectures: Lambda keeps a batch and a speed path (two codebases); Kappa uses a single streaming path with replay. Most mid-size teams prefer one batch path plus micro-batches.

## 3. Worked Example

Requirement: alert the plant manager when a line's scrap rate over the last 30 minutes exceeds 8 percent.

- Events: one message per production output record with line, good, scrap, event_time.
- Tumbling windows of 30 minutes by event_time; late events accepted up to 5 minutes.
- Computation per window: scrap / (good + scrap).

Numbers for one window: good 1,150, scrap 130; rate = 130 / (1,150 + 130) = 130 / 1,280 = 10.2 percent (0.1016), above 8 percent so an alert is sent. A 5-minute micro-batch in SQL achieves the same without Kafka:

```sql
select line, sum(scrap)::numeric / nullif(sum(good) + sum(scrap), 0) as scrap_rate
from clean.production_output
where event_time >= now() - interval '30 minutes'
group by line
having sum(scrap)::numeric / nullif(sum(good) + sum(scrap), 0) > 0.08;
```

(PostgreSQL syntax, not executed here.) Because the ERP is the system of record, the micro-batch is simpler; the team chooses it and keeps Kafka as a later option.

## 4. Pitfalls

- **Streaming for its own sake.** Ask what decision needs it.
- **Ignoring late and out-of-order events.** Use event time and watermarks.
- **Assuming exactly-once everywhere.** Make sinks idempotent.
- **One partition per topic** limiting throughput; plan keys.
- **No replay plan.** Set retention to cover recovery.

## 5. Try It

1. List three of your use cases and decide batch, micro-batch or streaming.
2. Compute the scrap rate for good 2,300 and scrap 140.

<details><summary>Answer</summary>
140 / (2,300 + 140) = 140 / 2,440 = 5.7 percent, below the alert threshold.
</details>

## 6. Recall

Q: What does a Kafka partition guarantee?
A: Ordering of events within that partition only.

Q: What is a watermark in stream processing?
A: A rule for how long to wait for late events before closing a time window.

Q: When is micro-batch preferable to streaming?
A: When minutes of latency are acceptable and simplicity matters more than seconds-level freshness.

@@ 3 | TOPIC | Pipeline observability, lineage and incident handling | Seeing failures before the business does | SHOULD
# Pipeline observability, lineage and incident handling

## 1. In Simple Words

**Analogy: a hospital monitor.** Heart rate, oxygen and blood pressure give early warnings. If you only notice when the patient collapses, it is too late. Pipelines need vital signs too: runtime, row counts, freshness and failures.

## 2. How It Works

Signals to collect:

| Signal | Example metric | Alert when |
|---|---|---|
| Freshness | Hours since latest data in each mart | Above agreed SLA |
| Volume | Rows loaded per run | Far from baseline |
| Duration | Runtime per task | 2x median |
| Failures | Failed tasks, retries | Any final failure |
| Quality | Failing tests, quarantined rows | Above threshold |
| Cost | Compute or storage per day | Above budget |

**Lineage:** a map from source columns to report fields, generated from the model graph or query logs. Uses: impact analysis ("which dashboards break if ERP column X changes"), root cause, compliance.

**Data catalog:** searchable inventory of datasets with owners, descriptions, tags (PII), freshness and quality status.

**Incident process:** detect, triage by consumer impact, communicate on a status page or channel ("sales dashboard delayed, expected 09:00"), fix, backfill, review without blame. Track **data SLAs**: for example 98 percent of days the sales mart is ready by 06:00.

Runbooks: for each common failure (source not ready, test failure, schema change) write the first three actions.

## 3. Worked Example

Freshness table query for a monitoring dashboard (PostgreSQL syntax; not executed here):

```sql
select 'mart.fact_sales' as dataset, max(loaded_at) as last_load,
       extract(epoch from (now() - max(loaded_at)))/3600 as hours_old
from mart.fact_sales;
```

Meghna's 30-day record for the sales mart: ready on time 28 days, late 2 days. SLA attainment = 28/30 = 93.3 percent against a 98 percent target, so the team reviews causes. Of the two late days: one source delay (ERP backup ran long) and one schema change (a column renamed). Actions: contract notice period enforced with the ERP team, an earlier schema-drift check at extract time, and a flag file so the DAG waits for the ERP backup to finish. Next month's target of 29 of 30 days (96.7 percent) is set as an interim step.

```mermaid
flowchart LR
    A["Alert: sales mart late"] --> B["Triage: which consumers?"]
    B --> C["Communicate status"]
    C --> D["Fix and backfill"]
    D --> E["Blameless review"]
    E --> F["Runbook and test added"]
```

## 4. Pitfalls

- **Alert fatigue.** Alert on conditions that need action.
- **No lineage.** Changes break reports unnoticed.
- **Monitoring only job success.** A green job can load zero rows.
- **Fixing without backfilling.** Downstream tables stay wrong.
- **No communication.** Users lose trust faster than data.

## 5. Try It

1. Define three SLAs for your marts.
2. Compute SLA attainment for 27 on-time days out of 30.

<details><summary>Answer</summary>
27/30 = 90 percent. Set targets by business need (for example daily sales by 06:00) and track attainment monthly.
</details>

## 6. Recall

Q: What is data lineage used for?
A: Impact analysis and root-cause tracing from source columns to reports.

Q: Why monitor volume as well as job success?
A: A job can succeed while loading zero or partial rows.

Q: What should a data incident include besides the fix?
A: Communication to consumers, backfill and a blameless review with preventive actions.
