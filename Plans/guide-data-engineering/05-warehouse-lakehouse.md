@@ 1 | MODULE | Phase 5 — Data Warehouse and Lakehouse | Where analytical data lives: warehouse engines, lake files, table formats and cost |
# Phase 5: Data Warehouse and Lakehouse

Where should Meghna Foods keep analytical data? The options range from a PostgreSQL schema on a bigger server, to a columnar cloud warehouse, to files in object storage with table formats (the lakehouse). The right answer depends on volume, concurrency, skills and budget, and for Meghna's data sizes (tens of millions of rows, not billions) a simple choice usually wins.

This phase explains how each works, so that you can choose and defend your choice. Vendor names appear as examples only; features and prices change quickly, so verify current capabilities before deciding. No code here was run against cloud services.

```mermaid
flowchart LR
    A["Warehouse: managed tables"] --> D{"Choose by"}
    B["Data lake: files in object storage"] --> D
    C["Lakehouse: files plus table format"] --> D
    D --> E["Volume and growth"]
    D --> F["Users and concurrency"]
    D --> G["Skills and budget"]
```

@@ 2 | MODULE | Storage architectures | Columnar warehouses, lakes, table formats and the medallion layout | MUST
# Storage architectures

Four topics: how columnar warehouses make scans fast, how lakes and file formats work, what table formats such as Iceberg and Delta add, and how to choose and organise layers (medallion) with attention to cost.

@@ 3 | TOPIC | Warehouse architecture and columnar storage | Why analytic engines read less and compress more | MUST
# Warehouse architecture and columnar storage

## 1. In Simple Words

**Analogy: a spreadsheet stored by columns instead of rows.** If you want only the "amount" column of 10 million rows, a row store reads every cell of every row; a column store reads just that one column, which also compresses well because the values look alike.

## 2. How It Works

**Row store** (PostgreSQL heap): all columns of a row stored together; ideal for OLTP lookups. **Column store** (ClickHouse, Redshift, BigQuery, Snowflake, DuckDB, Parquet files): each column stored separately.

Why columnar wins for analytics:

1. **Column pruning:** read only the needed columns.
2. **Compression:** similar values compress with dictionary, run-length and delta encoding, often several times smaller than rows.
3. **Vectorised execution:** process batches of values per CPU instruction.
4. **Min/max statistics per block** allow skipping blocks (zone maps).

**MPP (massively parallel processing)** warehouses split data across nodes and run each query in parallel. Cloud designs separate **storage from compute**, so you scale compute up or down and pause it.

| Option | Strength | Consider when |
|---|---|---|
| PostgreSQL (plus partitioning, indexes) | Familiar, cheap, rich SQL | Up to roughly hundreds of millions of rows, few concurrent users |
| PostgreSQL with columnar extension | Column storage inside Postgres | Moderate growth, want one engine (verify extensions and support) |
| DuckDB | In-process columnar engine, reads Parquet | Single-node analytics, notebooks, small team |
| ClickHouse | Very fast scans, open source | High-volume event data |
| Managed cloud warehouse | Elastic, low operations | Spiky workloads, many users, budget available |

Distribution and sort keys (in MPP engines) place related rows together to reduce data movement. Concurrency and workload management protect dashboards from heavy ad-hoc queries.

Data residency and regulation: confirm where data may be stored (verify Bangladesh and sector rules before using offshore cloud regions).

## 3. Worked Example

Meghna's sales fact: 36 million rows, 12 columns. As a PostgreSQL heap table at about 100 bytes a row, it is 3.6 GB. A report needs only `sale_date`, `region_id`, `net_amount`: 3 of 12 columns.

| Scenario | Data read |
|---|---|
| Row store, full scan | 3.6 GB |
| Column store, 3 columns, uncompressed | 3.6 GB x 3/12 = 0.9 GB |
| Column store with 4x compression (typical order, varies) | 0.9 / 4 = 0.225 GB |

That is a 16-fold reduction (3.6 / 0.225 = 16). At a read speed of 1 GB per second the full row scan takes 3.6 seconds and the columnar read 0.23 seconds. At this size either is fine; the point is the scaling: at 1 billion rows the row scan reads 100 GB and the columnar 6.25 GB. Decision for Meghna: PostgreSQL warehouse schema plus partitioning for now; revisit with DuckDB or a columnar engine when facts exceed about 500 million rows or concurrency grows. The decision, with the numbers, is recorded in an architecture decision record.

## 4. Pitfalls

- **Choosing big technology for small data.** Operations cost more than compute.
- **Row-by-row inserts into a column store.** Batch loads.
- **Select star on wide tables.** Defeats pruning.
- **Ignoring concurrency.** One heavy query can stall dashboards; use queues.
- **Region and legal checks skipped.** Confirm before choosing a cloud region.

## 5. Try It

1. Estimate the read size for 5 of 40 columns over 200 million rows at 80 bytes a row.
2. Choose an engine for 2 TB of events with 10 analysts.

<details><summary>Answer</summary>
Row table size 200,000,000 x 80 = 16 GB; five of 40 columns about 2 GB before compression. For 2 TB of events a columnar engine (ClickHouse, DuckDB on Parquet, or a managed warehouse) is appropriate.
</details>

## 6. Recall

Q: Why are column stores faster for analytics?
A: They read only needed columns, compress well and process data in vectorised batches.

Q: What does separating storage from compute allow?
A: Scaling and pausing compute independently of stored data.

Q: When is plain PostgreSQL enough for a warehouse?
A: When data is up to hundreds of millions of rows with modest concurrency.

@@ 3 | TOPIC | Data lakes and file formats | Parquet, partitioning and why small files hurt | MUST
# Data lakes and file formats

## 1. In Simple Words

**Analogy: a big storeroom with labelled boxes.** Anyone can drop in anything, cheaply. Without labels and organisation it becomes a swamp. File formats and folder layout are the labels.

## 2. How It Works

A **data lake** stores files (CSV, JSON, Parquet, images) in object storage (S3-compatible, Azure Blob, Google Cloud Storage, or on-premises MinIO). Compute engines (Spark, Trino, DuckDB, warehouse external tables) read the files. Storage is cheap and flexible; governance is your job.

| Format | Layout | Notes |
|---|---|---|
| CSV | Row text | Human readable, no types, big, slow |
| JSON Lines | Row text | Flexible, large |
| Avro | Row binary with schema | Good for streams and exchange |
| Parquet | Columnar binary, compressed, with statistics | Standard for analytics |
| ORC | Columnar | Common in Hive ecosystems |

**Parquet** structure: file contains row groups; each group has column chunks with min/max statistics, so engines skip groups that cannot match a filter. Compression codecs: Snappy (fast), ZSTD (smaller).

**Partitioning by folder:** `sales/year=2027/month=01/part-0001.parquet`. Queries filtering on month read only matching folders (pruning). Choose low-cardinality columns that queries filter on; over-partitioning (by customer) makes many tiny files.

**Small file problem:** thousands of files of a few KB make listing and open costs dominate. Target file sizes of roughly 128 MB to 1 GB (guidance varies by engine); compact periodically.

Limits of a bare lake: no transactions (readers can see half-written files), no row-level updates and deletes, no easy schema evolution or time travel. Those gaps lead to table formats (next topic).

## 3. Worked Example

Meghna stock moves exported to the lake. 50 million rows, 60 bytes per row raw = 3 GB; Parquet with compression about 0.5 GB (assumption: 6 times smaller; measure your own).

Layout choice A: partition by day, 3 years, 1,095 partitions of about 460 KB each (0.5 GB / 1,095 = 0.46 MB). That is too small per file: many tiny files. Layout B: partition by month, 36 folders, each about 14 MB (0.5 GB / 36 = 13.9 MB), still small but acceptable at this scale; at 10x growth it gets closer to the target. Layout C: partition by year and month only for the large facts and no partition at all for dimensions.

DuckDB can query the files directly (illustrative; DuckDB syntax, not executed here):

```sql
select region_id, sum(qty) from read_parquet('lake/stock_moves/year=2027/month=*/*.parquet')
where move_date >= date '2027-01-01' group by 1;
```

Rule of thumb applied: for data this small, a lake adds more moving parts than value; Meghna uses it for raw archive and semi-structured logs, while the curated marts live in the warehouse database.

## 4. Pitfalls

- **Data swamp.** No catalog or owners. Register datasets.
- **Too many partitions.** Pick coarse grain.
- **Writing files in place while readers query.** Use a table format or atomic swaps.
- **Schema drift between files.** Enforce schemas on write.
- **CSV as the analytics format.** Convert to Parquet.

## 5. Try It

1. Choose partition columns for web logs with 5 million rows a day.
2. Compute file count if you write 1,000 files a day for 90 days.

<details><summary>Answer</summary>
Partition by date (and perhaps hour only for very large volumes). 1,000 x 90 = 90,000 files, a symptom of too many small files; compact into fewer, larger ones daily.
</details>

## 6. Recall

Q: Why is Parquet good for analytics?
A: It is columnar and compressed, with statistics that let engines skip data.

Q: What is the small file problem?
A: Many tiny files increase listing and open overhead and slow queries.

Q: What does a bare data lake lack?
A: Transactions, row-level updates and deletes, and managed schema evolution.

@@ 3 | TOPIC | Lakehouse table formats: Iceberg, Delta and Hudi | Transactions, time travel and schema evolution on files | SHOULD
# Lakehouse table formats: Iceberg, Delta and Hudi

## 1. In Simple Words

**Analogy: a library catalogue over loose pages.** Pages (Parquet files) sit in boxes. The catalogue (table metadata) says which pages form the current book, which were replaced, and what the book looked like last Tuesday. You can update the catalogue atomically, so readers never see a half-edited book.

## 2. How It Works

A **table format** adds a metadata layer on top of files in object storage, giving database-like features. The three common open formats (verify current versions and engine support): **Apache Iceberg**, **Delta Lake**, **Apache Hudi**.

Core features:

| Feature | Meaning |
|---|---|
| ACID transactions | Writers commit atomically; readers see consistent snapshots |
| Snapshots and time travel | Query the table as of a time or version |
| Schema evolution | Add, rename or drop columns without rewriting everything |
| Partition evolution (Iceberg) | Change partitioning without rewriting history |
| Row-level update, delete, merge | Implemented by writing new files and marking old ones obsolete |
| Compaction | Rewrite small files into larger ones |
| Statistics and pruning | Metadata lets engines skip files |

How a commit works: a writer writes new data files, then writes a new metadata snapshot listing the files; the commit is an atomic swap of a pointer (with optimistic concurrency, conflicts retry). Old files remain until a cleanup (expire snapshots, vacuum) removes them, so storage grows unless you clean.

**Lakehouse** = lake storage plus table format plus SQL engines, aiming to serve BI, data science and streaming from one copy.

Fit for Meghna: moderate. Benefits grow with scale, many engines and ML workloads; at tens of millions of rows a single warehouse database does the job. Know the concepts because vendors and interview questions use them.

```mermaid
flowchart TB
    M["Catalog pointer"] --> S1["Snapshot v7 metadata"]
    S1 --> F1["data-001.parquet"]
    S1 --> F2["data-002.parquet"]
    S1 --> F3["data-004.parquet (replaces 003)"]
    S0["Snapshot v6 metadata"] --> F1
    S0 --> F2
    S0 --> F0["data-003.parquet"]
```

## 3. Worked Example

An update on the lake: correct the price of 120 lines in a partition of 4 million rows. In plain Parquet you would rewrite the whole partition file set by hand. With a table format:

```sql
-- Spark SQL or Trino style, illustrative, not executed here
merge into lake.sales_line t
using corrections c on t.line_id = c.line_id
when matched then update set price_unit = c.price_unit;
```

The engine finds the data files containing those 120 rows (using statistics), rewrites only those files as new files and commits a new snapshot. Suppose the 120 rows sit in 3 files of 128 MB: it rewrites about 384 MB, not the whole table (say 4 GB, 10 times more). Yesterday's report can still be reproduced with `select ... as of timestamp '2027-03-01 06:00'` (syntax differs by engine). Storage check: a week of such snapshots each rewriting 384 MB adds roughly 7 x 384 MB = 2.7 GB until old snapshots expire.

## 4. Pitfalls

- **Never expiring snapshots.** Storage grows. Schedule cleanup.
- **Concurrent writers without understanding conflicts.** Design write patterns.
- **Mixing formats casually.** Choose per engine support.
- **Tiny streaming commits creating many files.** Compact.
- **Using a lakehouse where a database suffices.** Complexity must buy something.

## 5. Try It

1. List three features a plain Parquet folder cannot give you.
2. Estimate the rewrite size for an update touching 5 files of 256 MB.

<details><summary>Answer</summary>
Atomic commits, time travel and row-level updates. Rewrite size: 5 x 256 MB = 1,280 MB (1.25 GB), plus metadata.
</details>

## 6. Recall

Q: What does a table format add on top of Parquet files?
A: A metadata layer giving transactions, snapshots, schema evolution and row-level changes.

Q: How is a commit made atomic?
A: By atomically swapping a pointer to a new snapshot metadata file after the data files are written.

Q: Why must old snapshots be expired?
A: Because obsolete data files stay in storage until cleanup, so cost grows.

@@ 3 | TOPIC | Medallion layers, platform choice and cost control | Bronze, silver, gold and a decision record | SHOULD
# Medallion layers, platform choice and cost control

## 1. In Simple Words

**Analogy: refining ore into jewellery.** Raw ore (bronze) arrives as is, refined metal (silver) is cleaned and standard, finished jewellery (gold) is ready for customers. Each stage keeps the previous so you can re-refine when the recipe changes.

## 2. How It Works

**Medallion layout:**

| Layer | Content | Rules | Meghna example |
|---|---|---|---|
| Bronze (raw) | As received, append-only, with load metadata | No business logic | raw.erp_sale_order_line |
| Silver (clean) | Typed, deduplicated, conformed keys, business rules | Tested | clean.sales_line |
| Gold (marts) | Star schemas, aggregates, features | Documented, contract-backed | mart.fact_sales |

Operational rules: bronze is kept for replay (retention policy defined); silver is rebuilt from bronze; gold is the only layer BI reads; access is narrowest at bronze (engineers), broader at gold.

**Choosing a platform: write a decision record** (ADR): context, options, decision, consequences. Criteria: data volume and growth, concurrency, latency, skills, operating effort, security and residency, cost, vendor lock-in, ecosystem.

**Cost control:**

- Storage: compress (Parquet or columnar), set retention, tier old data.
- Compute: right-size, auto-suspend idle warehouses, schedule heavy jobs off-peak, avoid repeated recomputation (materialise).
- Queries: partition filters, avoid select star, limit ad-hoc scans, set query timeouts.
- Visibility: tag cost by team, report monthly, budgets and alerts.

Total cost of ownership includes people: a simple PostgreSQL warehouse that the team understands can beat a more powerful service nobody can operate.

## 3. Worked Example

ADR for Meghna Foods (condensed):

| Criterion | Weight | PostgreSQL warehouse | Cloud warehouse | Lakehouse |
|---|---|---|---|---|
| Fits 36M rows growing 20 percent a year | 3 | 5 | 5 | 4 |
| Team skills (SQL, PostgreSQL) | 3 | 5 | 3 | 2 |
| Operating effort | 2 | 3 | 5 | 2 |
| Cost at current scale | 2 | 5 | 3 | 3 |
| Scales to 10x | 1 | 3 | 5 | 5 |

Weighted totals: PostgreSQL = 3x5 + 3x5 + 2x3 + 2x5 + 1x3 = 15 + 15 + 6 + 10 + 3 = 49. Cloud warehouse = 15 + 9 + 10 + 6 + 5 = 45. Lakehouse = 12 + 6 + 4 + 6 + 5 = 33. Decision: PostgreSQL warehouse now, with Parquet export of cold raw data for archive, review in 12 months or when facts exceed 500 million rows.

Growth check: 36M x 1.2 = 43.2M after one year, 51.8M after two, 62.2M after three (36 x 1.2^3 = 62.2): far below the 500M review threshold, which would take about 14 years at 20 percent growth (ln(500/36)/ln(1.2) = 14.4).

## 4. Pitfalls

- **Medallion as dogma.** Skip layers that add no value for a given source.
- **Silver used by BI directly.** Gold is the contract.
- **Decision by fashion.** Use criteria and weights, record them.
- **No cost visibility.** Budgets and tags from day one.
- **Raw layer never pruned.** Retention rules, legal retention first.

## 5. Try It

1. Fill in the ADR table with your own criteria and weights.
2. Compute years until 100M rows at 25 percent annual growth from 30M.

<details><summary>Answer</summary>
ln(100/30) / ln(1.25) = 1.204 / 0.223 = 5.4 years.
</details>

## 6. Recall

Q: What are the medallion layers?
A: Bronze (raw), silver (cleaned and conformed) and gold (business-ready marts).

Q: What does an ADR record?
A: The context, options considered, decision and consequences.

Q: Name two levers for compute cost control.
A: Auto-suspend idle compute and avoid recomputation by materialising results.
