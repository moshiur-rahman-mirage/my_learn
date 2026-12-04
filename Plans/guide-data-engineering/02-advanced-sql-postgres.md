@@ 1 | MODULE | Phase 2 — Advanced SQL and PostgreSQL | Window functions, recursion, time series, JSONB, indexing, partitioning |
# Phase 2: Advanced SQL and PostgreSQL

You already write joins and group-bys. This phase covers the SQL that data engineers use daily to build marts and check data: window functions, recursive queries, gaps-and-islands, multi-level aggregation, JSONB, query plans and physical design. PostgreSQL is the target; where a query is portable, it was executed with SQLite 3.50 through Python and the output shown is real. PostgreSQL-only statements are marked and were not executed here.

The sample table used in many examples:

```sql
create table fact_sales(sale_id int, sale_date text, region text, sku text, qty int, amount int);
-- 9 rows: MILK1L and GHEE500 sold in Dhaka and Ctg on 2027-01-01 to 2027-01-03
```

```mermaid
flowchart LR
    A["Window functions"] --> B["CTEs and recursion"]
    B --> C["Gaps and islands"]
    C --> D["Multi-level aggregates"]
    D --> E["JSONB and lateral joins"]
    E --> F["Indexes and EXPLAIN"]
    F --> G["Partitioning and materialised views"]
```

@@ 2 | MODULE | Analytical SQL | Window functions, recursion, islands, grouping sets and semi-structured data | MUST
# Analytical SQL

Five topics for query-writing power: windows for running totals and ranking, recursive CTEs for hierarchies such as bills of materials, island detection for continuous periods, multi-level aggregation for report totals, and JSONB with lateral joins for semi-structured sources like the distributor app.

@@ 3 | TOPIC | Window functions in depth | Frames, ranking, lag and lead, shares and top-N per group | MUST
# Window functions in depth

## 1. In Simple Words

**Analogy: reading a ledger with a sliding ruler.** For each row you place a ruler over some neighbouring rows (the frame), look at them, write one number next to the row and move on. No rows are collapsed, unlike GROUP BY.

## 2. How It Works

Syntax: `function(...) OVER (PARTITION BY ... ORDER BY ... frame)`.

- **PARTITION BY** splits rows into groups; **ORDER BY** orders within them.
- **Frame:** `ROWS BETWEEN 1 PRECEDING AND CURRENT ROW` counts physical rows; `RANGE` counts by value peers; `GROUPS` counts peer groups (PostgreSQL 11+). With an ORDER BY and no frame, the default is `RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW`, giving running totals where ties share values.

| Family | Functions |
|---|---|
| Ranking | row_number, rank (gaps after ties), dense_rank, ntile |
| Offset | lag, lead, first_value, last_value, nth_value |
| Aggregate over frame | sum, avg, min, max, count |
| Distribution | percent_rank, cume_dist |

Evaluation order: FROM, WHERE, GROUP BY, HAVING, then windows, then SELECT output, ORDER BY, LIMIT. So you cannot filter on a window result in WHERE; wrap it in a subquery or CTE. In PostgreSQL 15 and later there is no QUALIFY clause; use a subquery.

`last_value` surprises people: with the default frame it returns the current row's peer, not the partition's last; specify `ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING`.

## 3. Worked Example

Daily running totals and rank per region for milk (portable, executed in SQLite):

```sql
select sale_date, region, amount,
       sum(amount) over (partition by region order by sale_date) run_total,
       rank() over (partition by sale_date order by amount desc) rnk
from fact_sales where sku='MILK1L' order by region, sale_date;
```

Output:

```
2027-01-01 Ctg   4800  4800  2
2027-01-02 Ctg   7200 12000  2
2027-01-03 Ctg   5600 17600  2
2027-01-01 Dhaka 8000  8000  1
2027-01-02 Dhaka 9600 17600  1
2027-01-03 Dhaka 6400 24000  1
```

Day-over-day change on total daily sales, and a 2-day moving average:

```sql
select sale_date, amount, lag(amount) over (order by sale_date) prev,
       round(100.0*(amount-lag(amount) over (order by sale_date))/lag(amount) over (order by sale_date),1) pct
from (select sale_date, sum(amount) amount from fact_sales group by sale_date) order by 1;
```

Results: totals 22,800, 21,800, 27,000; change -4.4 percent then +23.9 percent; the 2-day average is 22,800, 22,300, 24,400. Top product per region with row_number: Ctg gives MILK1L (17,600), Dhaka gives GHEE500 (25,000), while the share of region sales for Dhaka milk is 49.0 percent.

## 4. Pitfalls

- **Using rank when you need a single row.** Ties produce multiple rank 1 rows; use row_number with a tiebreaker.
- **Filtering window results in WHERE.** Wrap in a subquery.
- **Default frame surprises** with last_value. Specify the frame.
- **Sorting a large partition without index support.** Windows sort; watch memory and spill.
- **Using RANGE with dates by accident.** Know whether you count rows or values.

## 5. Try It

1. Write the query for each region's best day by amount (milk only).
2. Compute each SKU's share of the region total.

<details><summary>Answer</summary>
Use row_number() over (partition by region order by amount desc) in a subquery and keep rn = 1; Dhaka's best milk day is 2027-01-02 with 9,600, and Ctg's is 2027-01-02 with 7,200. Share uses sum(amount) over (partition by region) as the denominator.
</details>

## 6. Recall

Q: How do window functions differ from GROUP BY?
A: They compute values across related rows without collapsing the rows.

Q: What is the default frame when ORDER BY is given?
A: RANGE from unbounded preceding to the current row (including peers).

Q: Why use row_number rather than rank for top-1?
A: Rank returns ties; row_number gives exactly one row per partition if ordered deterministically.

@@ 3 | TOPIC | CTEs, recursion and bill-of-materials queries | Readable pipelines and hierarchy explosion | MUST
# CTEs, recursion and bill-of-materials queries

## 1. In Simple Words

**Analogy: a recipe within recipes.** Lassi needs milk, sugar and a bottle. The bottle needs plastic resin. To find the raw material per bottle of lassi you keep opening each ingredient's own recipe until you reach raw items. A recursive query does that opening automatically.

## 2. How It Works

A **CTE** (`WITH name AS (...)`) names a subquery for readability and reuse. In PostgreSQL 12 and later, non-recursive CTEs referenced once are inlined by default; use `MATERIALIZED` or `NOT MATERIALIZED` to control it.

A **recursive CTE** has an anchor member and a recursive member joined by `UNION ALL` (or `UNION` to deduplicate):

1. Run the anchor; its rows form the first working set.
2. Run the recursive member against the previous result; new rows form the next working set.
3. Stop when no new rows appear.

Guard against cycles: add a depth counter and limit, or track the path (array in PostgreSQL) and exclude rows already visited; PostgreSQL 14 adds `CYCLE` clause syntax (verify in your version).

Typical uses: BOM explosion, organisation trees, category paths, generating date series (`generate_series` in PostgreSQL is simpler), graph reachability.

Quantity propagates down by multiplication: quantity per parent unit times child quantity.

## 3. Worked Example

Meghna BOM: one litre of lassi needs 0.8 kg raw milk, 0.05 kg sugar, one bottle; a bottle needs 0.03 kg resin; sugar needs 1.0 kg of raw sugar cane product per kg (a toy rule). Portable query, executed in SQLite:

```sql
with recursive x(root, item, qty, depth) as (
  select parent, child, qty, 1 from bom where parent='LASSI_1L'
  union all
  select x.root, b.child, x.qty*b.qty, depth+1
  from x join bom b on b.parent=x.item)
select item, round(qty,4) per_unit, depth from x order by depth, item;
```

Output:

```
BOTTLE_1L     1.0   1
MILK_RAW      0.8   1
SUGAR         0.05  1
PET_RESIN     0.03  2
SUGAR_CANE_X  0.05  2
```

To plan raw material for 10,000 litres, multiply: 8,000 kg milk, 500 kg sugar, 300 kg resin, 500 kg cane product. Join the exploded result to stock levels to find shortages. Note that bottles themselves are an intermediate item and appear at depth 1 as well as their resin at depth 2; sum only leaf items for raw purchasing.

## 4. Pitfalls

- **Infinite recursion on cyclic data.** Add depth limits or cycle checks.
- **UNION ALL double counting** when the same item appears via two paths. This is correct for BOMs (quantities add), but wrong for reachability; choose deliberately.
- **Assuming CTEs are always materialised.** Check your version's behaviour.
- **Deep recursion on huge hierarchies.** Consider materialised paths or closure tables.
- **Summing parents and children together.** Filter leaf items for purchasing.

## 5. Try It

1. Add a leaf flag to the exploded result (items that are not a parent in bom).
2. Compute the raw requirement for 2,500 litres.

<details><summary>Answer</summary>
Leaf items are those with no row where parent = item: MILK_RAW, PET_RESIN and SUGAR_CANE_X. For 2,500 litres: milk 2,000, resin 75, cane product 125.
</details>

## 6. Recall

Q: What are the two parts of a recursive CTE?
A: An anchor query and a recursive member, combined with UNION or UNION ALL.

Q: How do you prevent infinite recursion?
A: Track depth or visited path, or use the CYCLE clause where available.

Q: How does quantity propagate through a BOM?
A: By multiplying the parent's accumulated quantity by the child's quantity per parent.

@@ 3 | TOPIC | Gaps, islands and sessionisation | Finding continuous runs in event data | SHOULD
# Gaps, islands and sessionisation

## 1. In Simple Words

**Analogy: highlighting streaks on a calendar.** Mark the days a line produced goods. Runs of consecutive coloured days are islands; the white stretches between are gaps. You want each streak's start, end and length.

## 2. How It Works

The classic trick: for consecutive dates, `date - row_number()` is constant within an island. Group by that constant.

Steps:
1. Remove duplicates per entity and day.
2. Number rows in order with `row_number() over (partition by entity order by day)`.
3. Compute `grp = day - row_number` (as days).
4. Group by entity and grp: min is start, max is end, count is length.

Variations:

| Need | Approach |
|---|---|
| Sessions with 30-minute inactivity | `lag` the timestamp, flag a new session when gap exceeds 30 minutes, cumulative sum the flags |
| Missing dates (gaps) | Join a date spine and look for nulls, or use lead to find next date minus current above 1 |
| Status periods | Compare status to lag status and number the changes |

In PostgreSQL, subtracting an integer from a date gives a date, and `generate_series` produces date spines; in SQLite, use `julianday`.

## 3. Worked Example

Production days for line L1 and L2 (a plant manager wants unbroken runs). Portable query:

```sql
select line, min(d) start_d, max(d) end_d, count(*) days from (
  select line, d,
         julianday(d) - row_number() over (partition by line order by d) grp
  from prod_day)
group by line, grp order by line, start_d;
```

Data: L1 ran on 1, 2, 3, 6, 7 February 2027; L2 only on 2 February. Output:

```
L1  2027-02-01  2027-02-03  3
L1  2027-02-06  2027-02-07  2
L2  2027-02-02  2027-02-02  1
```

The gap on 4 and 5 February for L1 (a Thursday and Friday) shows between the islands. Whether it is a stoppage or a day off depends on the plant calendar; Friday is the usual weekly holiday in Bangladesh, so use a calendar table to define working days instead of assuming Saturday and Sunday. Session version for the app logs, in PostgreSQL syntax (not executed here):

```sql
select user_id, session_no, min(ts), max(ts), count(*) from (
  select *, sum(new_flag) over (partition by user_id order by ts) session_no from (
    select *, case when ts - lag(ts) over (partition by user_id order by ts) > interval '30 minutes'
                   or lag(ts) over (partition by user_id order by ts) is null then 1 else 0 end new_flag
    from app_events) a) b
group by user_id, session_no;
```

## 4. Pitfalls

- **Duplicates per day** break the numbering. Deduplicate first.
- **Ignoring the working calendar.** Use a calendar dimension.
- **Wrong ordering.** Ties in ordering produce unstable islands; add a tiebreaker.
- **Time zones.** Convert timestamps to one zone, Asia/Dhaka, before dating.
- **Datetime arithmetic across systems.** Check function names per database.

## 5. Try It

1. Find the longest run for L1 and the longest gap.
2. Adapt the query to weekly islands.

<details><summary>Answer</summary>
Longest run: 3 days (1 to 3 Feb). Gap: 2 days (4 and 5 Feb). For weekly islands use week numbers or `week_start - 7*row_number` days.
</details>

## 6. Recall

Q: What is the key identity in the islands trick?
A: For consecutive values, value minus row_number is constant within an island.

Q: How do you detect a new session?
A: Compare the timestamp to the previous one; if the gap exceeds the timeout, flag a new session and cumulatively sum flags.

Q: Why deduplicate before numbering?
A: Duplicates break the one-row-per-day assumption that makes the constant work.

@@ 3 | TOPIC | Multi-level aggregation: ROLLUP, CUBE, GROUPING SETS and FILTER | Totals and subtotals in one query | SHOULD
# Multi-level aggregation: ROLLUP, CUBE, GROUPING SETS and FILTER

## 1. In Simple Words

**Analogy: a sales report with subtotals.** A printed report lists each product, then a subtotal per region and a grand total at the bottom. Instead of writing three queries and stapling them, you ask once for all levels.

## 2. How It Works

PostgreSQL supports (these are PostgreSQL features; SQLite lacks them):

| Clause | Produces |
|---|---|
| `GROUP BY ROLLUP (a, b)` | (a,b), (a), () : hierarchical subtotals |
| `GROUP BY CUBE (a, b)` | (a,b), (a), (b), () : all combinations |
| `GROUP BY GROUPING SETS ((a,b), (a), ())` | exactly the sets you list |

Subtotal rows show NULL in rolled-up columns; the function `GROUPING(col)` returns 1 when a NULL came from rollup rather than data, which separates real NULLs from subtotal NULLs.

**FILTER** for conditional aggregates: `sum(amount) FILTER (WHERE channel = 'online')` is cleaner than `sum(case when ...)`. Both give the same result; SQLite 3.30 and later also supports FILTER on aggregates.

**Pivot-style** output: use several FILTER aggregates, one per output column.

The equivalent that works anywhere is `UNION ALL` of separate group-bys, shown below and executed in SQLite, so you can check the logic.

## 3. Worked Example

Data: Dhaka MILK 10, Dhaka GHEE 5, Ctg MILK 7. Portable equivalent of ROLLUP (region, sku), executed:

```sql
select region, sku, sum(amt) from s group by region, sku
union all select region, null, sum(amt) from s group by region
union all select null, null, sum(amt) from s order by 1,2;
```

Output:

```
None  None   22
Ctg   None    7
Ctg   MILK    7
Dhaka None   15
Dhaka GHEE    5
Dhaka MILK   10
```

PostgreSQL form (not executed here):

```sql
select coalesce(region,'ALL') region, coalesce(sku,'ALL') sku, sum(amt)
from s
group by rollup (region, sku)
order by region, sku;
```

Using GROUPING() properly:

```sql
select region, sku, grouping(region) g_region, grouping(sku) g_sku, sum(amt)
from s group by rollup (region, sku);
```

The grand total row has g_region = 1 and g_sku = 1. Check: 15 + 7 = 22 matches. This is how a finance pack gets subtotals in a single scan rather than three.

## 4. Pitfalls

- **COALESCE hiding real NULLs.** Use GROUPING().
- **CUBE on many columns.** Combinations grow as 2^n.
- **Assuming portable syntax.** Check each engine.
- **Double-counting when joining the totals back.** Keep levels labelled.
- **BI tools doing it again.** Decide whether the database or BI layer computes subtotals.

## 5. Try It

1. Write the GROUPING SETS version of the rollup.
2. Count rows CUBE would produce for the sample data.

<details><summary>Answer</summary>
`group by grouping sets ((region, sku), (region), ())`. CUBE adds the (sku) level: MILK 17 and GHEE 5, so 6 rollup rows plus 2 sku-only rows = 8.
</details>

## 6. Recall

Q: What does ROLLUP (a, b) produce?
A: Group (a,b), group (a) subtotals and the grand total.

Q: What does GROUPING(col) tell you?
A: Whether a NULL in that column is a subtotal marker rather than a real NULL.

Q: What is FILTER for?
A: Applying a condition to a single aggregate function, replacing sum(case when ...).

@@ 3 | TOPIC | JSONB, lateral joins and semi-structured sources | Handling the distributor app's nested orders | SHOULD
# JSONB, lateral joins and semi-structured sources

## 1. In Simple Words

**Analogy: parcels with boxes inside boxes.** The distributor app sends one parcel per order, with item boxes inside. You can leave parcels unopened (store raw JSON) and open them when needed (extract fields), or unpack into tidy shelves (relational tables) for reporting.

## 2. How It Works

The following are PostgreSQL features (not executed here):

- Types: `json` (text, preserves formatting) and `jsonb` (binary, indexable, normalised). Prefer jsonb.
- Operators: `->` returns JSON, `->>` returns text, `#>>` path text, `@>` containment, `?` key exists.
- Functions: `jsonb_array_elements`, `jsonb_each`, `jsonb_to_recordset`, `jsonb_path_query`.
- Index: GIN index on a jsonb column supports `@>` and `?` queries.
- **LATERAL join:** a subquery on the right may reference columns of tables on the left, row by row. Use it to unnest arrays and to get "top N per row".

Design guidance:

| Keep as JSONB | Extract to columns |
|---|---|
| Varied or evolving attributes | Fields used in joins, filters and groups |
| Raw landing zone | Mart layer |

Always cast extracted values to proper types (`(doc->>'qty')::numeric`) and handle missing keys explicitly. Landing raw JSON preserves fidelity, and the clean layer converts it.

## 3. Worked Example

Raw table `raw.app_orders(id bigint, received_at timestamptz, doc jsonb)` with a document:

```json
{"order_no":"DA-1041","distributor":"D-77","items":[{"sku":"MILK1L","qty":40,"price":80},{"sku":"GHEE500","qty":5,"price":500}]}
```

Flatten into one row per item (PostgreSQL):

```sql
select o.id,
       o.doc->>'order_no'              as order_no,
       o.doc->>'distributor'           as distributor,
       i->>'sku'                       as sku,
       (i->>'qty')::int                as qty,
       (i->>'price')::numeric(12,2)    as price
from raw.app_orders o
cross join lateral jsonb_array_elements(o.doc->'items') as i;
```

Expected result for the sample: two rows, (DA-1041, D-77, MILK1L, 40, 80.00) and (DA-1041, D-77, GHEE500, 5, 500.00). Order value = 40 x 80 + 5 x 500 = 3,200 + 2,500 = BDT 5,700. Test the logic in Python on the same document to confirm the arithmetic before relying on it in a pipeline. Add `create index on raw.app_orders using gin (doc);` if you filter on document content.

## 4. Pitfalls

- **Leaving everything in JSONB.** Reports become slow and untyped. Extract key fields.
- **Casting without checks.** Bad values fail the whole query; use a safe cast function or a staging check.
- **Treating missing keys as zero.** Decide and document.
- **Schema drift.** Keep the raw copy and test new keys.
- **GIN on every column.** Index writes cost.

## 5. Try It

1. Write the flatten query for a nested field `doc->'delivery'->>'city'`.
2. Compute the order value in SQL from the flattened result.

<details><summary>Answer</summary>
Add `o.doc#>>'{delivery,city}'` to the select list. Order value is `sum((i->>'qty')::int * (i->>'price')::numeric)` grouped by order, giving 5,700 for the sample.
</details>

## 6. Recall

Q: Why prefer jsonb over json in PostgreSQL?
A: jsonb is stored in binary form and can be indexed and queried efficiently.

Q: What does a LATERAL join allow?
A: The right-side subquery can reference columns of the left row, useful for unnesting arrays.

Q: Which fields should leave JSONB for real columns?
A: Fields used in joins, filters and groupings.

@@ 2 | MODULE | PostgreSQL performance and physical design | Reading plans, indexing, partitioning and precomputation | MUST
# PostgreSQL performance and physical design

Fast analytics comes from three things: knowing what the planner does (EXPLAIN), giving it the right access paths (indexes), and shaping the data physically (partitions, precomputed aggregates). These topics are PostgreSQL specific and were not executed in the authoring environment, so test on a copy with realistic row counts.

@@ 3 | TOPIC | Reading EXPLAIN and choosing indexes | Plans, scans, joins and index types | MUST
# Reading EXPLAIN and choosing indexes

## 1. In Simple Words

**Analogy: finding a book in a library.** You can read every shelf (sequential scan), use the catalogue to jump to the right shelf (index scan) or fetch a whole section when you need most of it anyway. The planner picks the cheapest route using statistics about the library.

## 2. How It Works

`EXPLAIN` shows the plan with cost estimates. `EXPLAIN (ANALYZE, BUFFERS)` runs the query and shows actual rows, time and buffer hits. Note: ANALYZE executes the statement, so wrap data-changing statements in a transaction and roll back.

Key plan nodes:

| Node | Meaning |
|---|---|
| Seq Scan | Reads the whole table; fine when most rows are needed |
| Index Scan, Index Only Scan | Uses an index; index-only avoids table visits when the visibility map allows |
| Bitmap Heap Scan | Combines several index matches, then reads pages in order |
| Nested Loop, Hash Join, Merge Join | Join strategies for small, large unsorted and sorted inputs |
| Sort, HashAggregate, GroupAggregate | Ordering and aggregation |

Compare estimated rows to actual rows: large mismatches mean stale or insufficient statistics; run `ANALYZE` and consider extended statistics for correlated columns.

**Index types:**

| Type | Good for |
|---|---|
| B-tree (default) | Equality, ranges, sorting |
| BRIN | Huge append-ordered tables (dates), tiny index |
| GIN | JSONB, arrays, full-text |
| GiST | Geometry, ranges, nearest neighbour |
| Hash | Equality only (rarely better than B-tree) |

Techniques: composite index with equality columns first then range column; **partial index** (`where state = 'sale'`); **covering index** with `INCLUDE` columns; expression index. Remember that each index slows writes and uses storage, and analytics tables loaded in bulk often need few indexes.

## 3. Worked Example

Query on a 20 million row `sale_order_line`:

```sql
explain (analyze, buffers)
select sum(price_unit*qty) from sale_order_line
where order_date >= date '2027-01-01' and order_date < date '2027-02-01';
```

Without an index: Seq Scan, filter removes about 19.4 million of the 20 million rows. If the table is naturally ordered by date (append-only), a BRIN index is ideal:

```sql
create index sol_order_date_brin on sale_order_line using brin (order_date);
```

Expected change (typical behaviour, verify on your data): plan becomes a Bitmap Heap Scan reading only the date range's pages; the BRIN index is a few hundred KB versus a B-tree of hundreds of MB. Estimating selectivity: If the table holds about 20 million rows over 3 years, January is roughly 1 of 36 months, so about 555,000 rows (20,000,000/36). If the planner estimates 555,000 and the actual is 580,000, statistics are healthy.

## 4. Pitfalls

- **Indexing everything.** Costs writes; index for measured queries.
- **Functions on indexed columns** (`date(order_ts) = ...`) disable the index; use ranges or an expression index.
- **Trusting cost numbers across queries.** They are relative units.
- **Stale statistics after bulk loads.** Run ANALYZE.
- **Reading EXPLAIN without ANALYZE.** Estimates can be far off.

## 5. Try It

1. Rewrite `where date(order_ts) = '2027-01-15'` to use a range.
2. Choose an index for "sales by state for the last 7 days".

<details><summary>Answer</summary>
Use `order_ts >= '2027-01-15' and order_ts < '2027-01-16'`. For the second, a composite index on (state, order_date) or BRIN on order_date if data is append-ordered; test both.
</details>

## 6. Recall

Q: What does EXPLAIN ANALYZE add over EXPLAIN?
A: It executes the query and reports actual rows, timings and buffer usage.

Q: When is BRIN a good choice?
A: For very large tables where a column's values correlate with physical order, such as append-only dates.

Q: Why can a function on a column prevent index use?
A: The index stores column values, not function results, so the planner cannot match the predicate.

@@ 3 | TOPIC | Partitioning, materialised views and precomputation | Keeping large tables fast and refreshes cheap | SHOULD
# Partitioning, materialised views and precomputation

## 1. In Simple Words

**Analogy: a filing cabinet with a drawer per month plus a summary sheet.** To find March you open one drawer, not the whole cabinet. For a report asked daily, you keep a pre-written summary sheet and update it, not recount all files each time.

## 2. How It Works

These are PostgreSQL features (not executed here).

**Declarative partitioning** (PostgreSQL 10 and later, refined since): a parent table partitioned by RANGE (dates), LIST (region) or HASH. Benefits: partition pruning (queries touching one month read one partition), cheap retention (drop or detach a partition rather than delete millions of rows), parallel maintenance. Costs: more objects, primary keys must include the partition key, and planning time grows with partition count.

```sql
create table fact_sales (
  sale_id bigint, sale_date date not null, region_id int, sku_id int, qty numeric, amount numeric
) partition by range (sale_date);
create table fact_sales_2027_01 partition of fact_sales
  for values from ('2027-01-01') to ('2027-02-01');
```

Rule of thumb: partition when tables reach tens of millions of rows or when you need fast retention; do not partition small tables.

**Materialised views** store a query result: `create materialized view mv_daily as select ...;` refreshed with `refresh materialized view mv_daily;` (locks readers) or `... concurrently` (needs a unique index, lets readers continue).

| Option | Pro | Con |
|---|---|---|
| View | Always current | Recomputed each time |
| Materialised view | Fast reads | Stale until refresh; full recompute |
| Summary table maintained by the pipeline | Incremental updates, control | You write the logic |

Incremental summary tables are common in warehouses: update only the days that changed.

## 3. Worked Example

Meghna's `fact_sales` has 36 million rows over 3 years, about 1 million a month. Queries mostly ask for the current and previous month.

- Monthly range partitions: 36 partitions of roughly 1 million rows.
- A query for January reads 1 of 36 partitions: about 2.8 percent of the data (1/36 = 0.0278).
- Retention: a 5-year policy; each month a job detaches and archives the partition older than 60 months.
- A materialised view `mv_sales_daily` (one row per date, region, SKU: about 1,095 days x 12 regions x 50 SKUs = 657,000 rows) answers dashboards. `refresh materialized view concurrently mv_sales_daily` at 06:00 takes seconds to minutes, and a unique index on (sale_date, region_id, sku_id) permits concurrent refresh.

Check: 1,095 x 12 x 50 = 657,000. Dashboards read 657,000 rows instead of 36 million, which is 1.8 percent of the volume (657,000/36,000,000 = 0.018). If refresh grows too slow, move to an incremental summary that reprocesses only the last 7 days.

## 4. Pitfalls

- **Over-partitioning** (daily partitions for small data). Choose coarse grain.
- **Queries without the partition key** scan all partitions.
- **Forgetting future partitions.** Automate creation or inserts fail.
- **Refreshing a materialised view during business use without CONCURRENTLY.**
- **Treating the materialised view as truth.** Show "as of" time.

## 5. Try It

1. Design partitions for 5 years of daily stock snapshots with 200,000 rows a day.
2. Decide whether a materialised view or incremental table suits an hourly dashboard.

<details><summary>Answer</summary>
200,000 rows x 365 = 73 million rows a year; monthly partitions (about 6 million rows each) are a reasonable grain. Hourly freshness favours an incremental summary of the latest hours over a full materialised-view refresh.
</details>

## 6. Recall

Q: What is partition pruning?
A: The planner skipping partitions that cannot match the query's filter on the partition key.

Q: Why does REFRESH MATERIALIZED VIEW CONCURRENTLY need a unique index?
A: It diffs old and new results row by row, which requires unique row identity.

Q: When is an incremental summary table better than a materialised view?
A: When only a small part of the data changes and full recomputation is too slow.
