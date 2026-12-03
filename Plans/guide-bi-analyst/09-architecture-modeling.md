@@ 1 | MODULE | Phase 9 — Data Architectures & Modeling | How BI data is stored, modeled and moved |
# Phase 9: Data Architectures & Modeling

Dashboards sit on top of a stack: source systems, pipelines that move data, storage built for analysis, and models that shape tables for easy, correct querying. A BI analyst who understands that stack writes faster queries, spots broken numbers sooner and can talk to data engineers as a peer.

Three sections:

1. **Data Architectures**: where analytical data lives: the warehouse, the lake, data marts, and the cloud services that host them.
2. **Data Modeling for BI**: how tables are shaped: normalisation, facts and dimensions, star and snowflake schemas, calculated fields and measures.
3. **ETL**: how data moves: the extract-transform-load pattern, Airflow for scheduling, and dbt for SQL transformations.

**Running example: ShopLite.** Its shop database has `orders`, `order_items`, `customers`, `products` and `marketing_spend`. Through this phase you will turn those operational tables into a star schema with `fct_order_items`, `dim_date`, `dim_product` and `dim_customer`, load it with a small ETL job, schedule it with Airflow and rebuild it with dbt.

Product names and features in the cloud tooling space change quickly; anything marked "(verify current version)" should be checked against vendor documentation.

@@ 2 | MODULE | Data Architectures |  | MUST
# Data Architectures

Operational databases (OLTP) are built to record transactions quickly, one row at a time. Analysis needs the opposite: scanning millions of rows, joining history from many systems, and never slowing down the checkout. So analytical data is copied into separate systems designed for reading.

**Shared analogy: a city's water system.** Rivers and reservoirs collect raw water in bulk (the data lake). A treatment plant cleans it to a standard and pipes it to everyone (the data warehouse). Bottled water for a specific event is a data mart: a small, ready-to-use portion for one group. The utility company, pipes and meters together are the cloud BI ecosystem.

The four topics cover those pieces: **Data Warehouse**, **Data Lake**, **Data Mart** and **Cloud BI Ecosystem**. Modern platforms blur the lines (the "lakehouse"), but the ideas behind each remain the vocabulary of every data team.

@@ 3 | TOPIC | Data Warehouse |  | MUST
# Data Warehouse

## 1. In Simple Words
**Analogy: a well-organised central library.** Books arrive from many publishers, get checked, catalogued and shelved by subject. Readers find what they need quickly, and the library keeps old editions so you can see how things changed.

| Library | Data warehouse |
|---|---|
| Books from many publishers | Data from many source systems |
| Checking and cataloguing | Cleaning, conforming, modelling |
| Shelved by subject | Organised by business area (subject-oriented) |
| Old editions kept | History kept over time (time-variant) |
| Reading room, not a printing press | Built for reading and analysis, not transactions |

A data warehouse is a central database designed for analysis: it integrates cleaned data from many sources, keeps history, and is structured so business questions can be answered quickly and consistently.

## 2. How It Works
**OLTP vs OLAP**

| | OLTP (shop database) | OLAP (warehouse) |
|---|---|---|
| Purpose | Record transactions | Analyse history |
| Query pattern | Many small reads/writes of single rows | Few large scans and aggregations |
| Model | Normalised (3NF) | Dimensional (star schema) or wide tables |
| History | Current state | Years of history |
| Storage | Row-oriented | Usually columnar |

**Bill Inmon's classic definition**: subject-oriented, integrated, time-variant and non-volatile (data is added, not overwritten).

**Two design traditions**
- **Inmon (top-down)**: build a normalised enterprise warehouse first, then derive marts.
- **Kimball (bottom-up)**: build dimensional star schemas per business process, linked by conformed dimensions (shared dimensions such as date and customer).
Most modern teams use a layered Kimball-style approach.

**Typical layers**

| Layer | Also called | Contents |
|---|---|---|
| Raw / landing | Bronze | Exact copies of sources |
| Staging | Silver | Cleaned, renamed, typed |
| Marts | Gold | Facts, dimensions, aggregates for BI |

**Why columnar storage is fast**: a query `SUM(total_amount)` reads only that column, not whole rows, and columns compress well. Cloud warehouses also separate storage from compute so you can scale them independently.

**Keeping history: slowly changing dimensions (SCD)**
- Type 1: overwrite (no history).
- Type 2: add a new row with `valid_from`, `valid_to` and a new surrogate key (full history).
- Type 3: keep a "previous value" column (limited history).

## 3. Worked Example
ShopLite customer 42 moves from the consumer to the business segment on 10 May 2025. With SCD Type 2, sales before that date stay attributed to "consumer".

```sql
CREATE TABLE dim_customer(
  customer_key INTEGER PRIMARY KEY,   -- surrogate key
  customer_id  INTEGER,               -- natural key from the shop
  segment      TEXT,
  valid_from   TEXT,
  valid_to     TEXT,                  -- '9999-12-31' = still current
  is_current   INTEGER
);
INSERT INTO dim_customer VALUES (1, 42, 'consumer', '2024-03-01', '9999-12-31', 1);

UPDATE dim_customer
SET valid_to = '2025-05-10', is_current = 0
WHERE customer_id = 42 AND is_current = 1;
INSERT INTO dim_customer (customer_id, segment, valid_from, valid_to, is_current)
VALUES (42, 'business', '2025-05-10', '9999-12-31', 1);

-- Point-in-time join: each order gets the segment valid on its date
SELECT o.order_id, o.order_date, d.customer_key, d.segment, o.total_amount
FROM orders o
JOIN dim_customer d
  ON d.customer_id = o.customer_id
 AND o.order_date >= d.valid_from
 AND o.order_date <  d.valid_to
ORDER BY o.order_id;
```

With two orders for customer 42 (80 on 2025-01-15, 300 on 2025-06-02), SQLite returns:

| order_id | order_date | customer_key | segment | total_amount |
|---|---|---|---|---|
| 1 | 2025-01-15 | 1 | consumer | 80.0 |
| 2 | 2025-06-02 | 2 | business | 300.0 |

"Revenue by segment" for January stays correct even after the change. With Type 1, the January order would wrongly move to "business".

## 4. Pitfalls
- **Running analytics on the production database.** Heavy queries slow down the shop. Copy data to a warehouse or a read replica.
- **Copying sources without modelling.** A warehouse of raw tables just moves the mess. Build staging and mart layers.
- **Losing history with overwrites.** Use SCD Type 2 for attributes you report on historically.
- **Natural keys as join keys everywhere.** Source IDs can be reused or change. Use surrogate keys in dimensions.
- **No ownership or documentation.** Untrusted warehouses get bypassed by spreadsheets. Document and test.

## 5. Try It
1. Which SCD type would you use for a customer's email address, and why?
2. Why does a columnar warehouse answer `SELECT AVG(total_amount) FROM orders` faster than a row store?

<details><summary>Answer</summary>

1. Type 1 (overwrite): you rarely report on historical email addresses, and keeping old ones adds privacy risk.
2. It reads only the `total_amount` column, which is stored together and compressed, instead of reading every column of every row.
</details>

## 6. Recall
Q: What are Inmon's four properties of a data warehouse?
A: Subject-oriented, integrated, time-variant and non-volatile.

Q: How does OLAP differ from OLTP?
A: OLTP records many small transactions on current data; OLAP runs large analytical queries over history.

Q: What is an SCD Type 2?
A: A dimension change handled by adding a new row with validity dates and a new surrogate key, preserving history.

Q: Why use a surrogate key in a dimension?
A: It is stable and unique even when source IDs change, and it allows multiple historical versions of the same entity.

@@ 3 | TOPIC | Data Lake |  | MUST
# Data Lake

## 1. In Simple Words
**Analogy: a reservoir.** Water from many streams flows in as it is, without treatment. It's cheap to store huge amounts, and you treat whatever you need later. Without care it becomes a swamp.

| Reservoir | Data lake |
|---|---|
| Streams flowing in untreated | Raw data in original formats |
| Huge, cheap storage | Object storage (S3, Azure Data Lake Storage, Google Cloud Storage) |
| Treating water when needed | Schema-on-read: structure applied at query time |
| Swamp | "Data swamp": no catalogue, no quality, no trust |

A data lake is cheap, scalable storage that holds raw data of any type (tables, JSON, logs, images) in files, to be processed and analysed later by different tools.

## 2. How It Works
**Warehouse vs lake**

| | Data warehouse | Data lake |
|---|---|---|
| Data | Structured, modelled | Any: structured, semi-structured, unstructured |
| Schema | Schema-on-write (defined before load) | Schema-on-read (applied when queried) |
| Storage | Managed database storage | Files in object storage |
| Users | Analysts, BI tools | Data engineers, data scientists, and analysts via query engines |
| Cost per TB | Higher | Lower |
| Risk | Rigid, slower to add new data | Becoming a swamp |

**File formats**
- CSV/JSON: easy, but slow and large.
- **Parquet** and ORC: columnar, compressed, store their schema; the standard for analytics.
- **Open table formats** (Delta Lake, Apache Iceberg, Apache Hudi): add a transaction log on top of Parquet files, giving ACID updates, deletes, schema evolution and "time travel" to old versions.

**Partitioning**: store files in folders by a column you often filter on, such as date:
`s3://shoplite-lake/silver/orders/order_date=2025-06-01/part-000.parquet`
A query `WHERE order_date = '2025-06-01'` reads only that folder (partition pruning).

**Lakehouse**: a lake with open table formats plus a SQL engine and governance, so it can serve BI like a warehouse. Examples include Databricks, Snowflake with Iceberg tables, BigQuery with BigLake, and Microsoft Fabric's OneLake (verify current version).

**Medallion layers**: bronze (raw), silver (cleaned and conformed), gold (business-ready aggregates and dimensional models).

**Query engines** that read the lake with SQL: Amazon Athena, Trino/Presto, Spark SQL, Databricks SQL, DuckDB for local work.

## 3. Worked Example
ShopLite wants to keep raw website clickstream events (about 5 million JSON events a day) alongside orders, to analyse funnels later. Loading every raw event into the warehouse is expensive and most fields are rarely used.

**Design**

```text
s3://shoplite-lake/
  bronze/clickstream/dt=2025-06-01/events-0001.json.gz    raw JSON, kept 90 days
  bronze/orders/dt=2025-06-01/orders.csv                  daily export, kept 1 year
  silver/sessions/session_date=2025-06-01/part-0.parquet  cleaned, one row per session
  gold/funnel_daily/                                      Iceberg table, one row per day x channel
```

Steps:
1. Raw events land in bronze untouched (so you can reprocess if logic changes).
2. A Spark or SQL job builds sessions in silver: parse JSON, remove bots, assign session IDs, convert to Parquet, partition by date.
3. A gold table aggregates sessions → product views → add to cart → checkout per day and channel.
4. The BI tool queries gold via the warehouse or a lake query engine; analysts can explore silver for ad-hoc questions.
5. A catalogue (for example AWS Glue Data Catalog or Unity Catalog) records schemas, owners and retention; personal data such as IP addresses is masked in silver.

Result: cheap storage for the raw firehose, and fast, modelled tables for dashboards.

## 4. Pitfalls
- **Data swamp.** Dumping files with no catalogue, owners or quality checks makes the lake unusable. Catalogue everything.
- **Millions of tiny files.** Many small files slow queries. Compact them into larger Parquet files.
- **No partition strategy.** Queries scan the whole lake. Partition on common filters, but not on high-cardinality columns such as customer ID.
- **Personal data everywhere.** Raw events often contain identifiers. Apply retention, masking and access control (see *GDPR*).
- **Pointing dashboards at bronze.** Raw data is inconsistent. BI should read silver or gold.

## 5. Try It
1. Why is Parquet usually faster than CSV for `SELECT SUM(total_amount)`?
2. Suggest a partition column for a lake table of orders queried mostly by month.

<details><summary>Answer</summary>

1. Parquet is columnar and compressed, so the engine reads only the `total_amount` column; CSV must be read and parsed row by row.
2. `order_date` (or `order_month`); partitioning by month keeps file counts reasonable.
</details>

## 6. Recall
Q: What is schema-on-read?
A: Applying structure to data when it is queried, rather than when it is loaded.

Q: What do open table formats like Iceberg and Delta add to a data lake?
A: ACID transactions, updates and deletes, schema evolution and time travel on top of files.

Q: What is a lakehouse?
A: A data lake with table formats, a SQL engine and governance, so it can serve BI workloads like a warehouse.

Q: What is partition pruning?
A: Skipping files in partitions that a query's filter excludes, so less data is read.

@@ 3 | TOPIC | Data Mart |  | MUST
# Data Mart

## 1. In Simple Words
**Analogy: a department's shelf in the office kitchen.** The main storeroom has everything. The marketing team's shelf has just what they use daily, arranged their way, within arm's reach.

| Kitchen shelf | Data mart |
|---|---|
| Main storeroom | Data warehouse |
| One team's shelf | Subject-specific subset |
| Arranged for that team | Modelled around their questions and metrics |
| Restocked from the storeroom | Refreshed from the warehouse |

A data mart is a smaller, focused set of tables built for one business area or team (marketing, finance, operations), so they get fast, simple access to exactly the data and metrics they need.

## 2. How It Works
**Types**

| Type | Built from | Pros | Cons |
|---|---|---|---|
| Dependent | The central warehouse | Consistent with other marts | Depends on warehouse team |
| Independent | Directly from sources | Quick to build | Silos, conflicting numbers |
| Hybrid | Warehouse plus extra sources | Flexible | Needs careful governance |

Dependent marts are the recommended default: built on conformed dimensions, they give every team the same "customer" and "date".

**What goes in a mart**
- Fact tables and dimensions relevant to the domain.
- Pre-joined, pre-aggregated tables for common questions (daily spend and revenue by channel).
- Business-friendly names and metric definitions.
- Row-level security and access rules for that team.

**Physical forms**: separate schema in the warehouse (`marts.marketing`), views or materialised tables, or a BI tool's semantic model/dataset built on top.

**When to build one**
- A team repeatedly writes the same complex joins.
- Dashboards are slow because they query detailed facts.
- A team needs data the others shouldn't see (for example HR).

## 3. Worked Example
ShopLite marketing needs daily spend, revenue and ROAS by channel. A view in the marketing mart:

```sql
CREATE VIEW mart_marketing_daily AS
WITH rev AS (
  SELECT order_date AS date, channel, SUM(total_amount) AS revenue, COUNT(*) AS orders
  FROM orders WHERE status = 'completed'
  GROUP BY order_date, channel
)
SELECT s.date, s.channel, s.spend,
       COALESCE(r.revenue, 0) AS revenue,
       COALESCE(r.orders, 0)  AS orders,
       ROUND(COALESCE(r.revenue, 0) / s.spend, 2) AS roas
FROM marketing_spend s
LEFT JOIN rev r ON r.date = s.date AND r.channel = s.channel;
```

On three days of sample data:

| date | channel | spend | revenue | orders | roas |
|---|---|---|---|---|---|
| 2025-06-01 | app | 30.0 | 45.0 | 1 | 1.5 |
| 2025-06-01 | web | 50.0 | 60.0 | 1 | 1.2 |
| 2025-06-02 | app | 30.0 | 0 | 0 | 0.0 |
| 2025-06-02 | web | 40.0 | 120.0 | 1 | 3.0 |
| 2025-06-03 | app | 35.0 | 80.0 | 1 | 2.29 |
| 2025-06-03 | web | 45.0 | 0 | 0 | 0.0 |

Marketing can now chart ROAS by channel without writing joins. In a real setup this would be built in dbt from the warehouse's `fct_orders` (dependent mart), and attributed revenue would come from an attribution model rather than the order's channel. The coherence check in *Coherence* confirms its revenue still matches the source. Note `s.spend` would divide by zero on a zero-spend day; guard with `NULLIF(s.spend, 0)`.

## 4. Pitfalls
- **Independent marts everywhere.** Each team's "revenue" drifts apart. Build marts from the shared warehouse.
- **Copying the whole warehouse.** A mart with everything isn't a mart. Keep it focused.
- **Business logic duplicated across marts.** Define shared metrics once upstream and reuse.
- **Dropped rows in joins.** Revenue without spend rows is lost in the view above. Reconcile totals.
- **Forgotten marts.** Unused marts cost money and confuse. Review usage.

## 5. Try It
1. Change the ROAS expression so a zero-spend day returns NULL instead of an error or infinity.
2. Which type of mart would you build for a finance team that needs ERP data not yet in the warehouse, and what is the risk?

<details><summary>Answer</summary>

1. `ROUND(COALESCE(r.revenue, 0) / NULLIF(s.spend, 0), 2) AS roas`.
2. A hybrid mart (warehouse data plus the ERP source). Risk: the ERP logic is not shared, so plan to move it into the warehouse.
</details>

## 6. Recall
Q: What is a data mart?
A: A focused set of tables for one business area, built for fast and simple access to its data and metrics.

Q: What is a dependent data mart?
A: A mart built from the central warehouse, sharing its conformed dimensions and definitions.

Q: Why are independent marts risky?
A: They create silos where the same metric is defined differently, so numbers conflict.

Q: When is building a mart worthwhile?
A: When a team repeats complex joins, needs faster dashboards, or needs separately secured data.

@@ 3 | TOPIC | Cloud BI Ecosystem |  | SHOULD
# Cloud BI Ecosystem

## 1. In Simple Words
**Analogy: a food court.** Instead of building your own kitchen, you pick stalls: one for drinks, one for mains, one for dessert, all sharing seating and payment. Some food courts are run by one company with matching stalls; others mix independent vendors.

| Food court | Cloud BI ecosystem |
|---|---|
| Stalls | Managed services (ingestion, storage, transformation, BI) |
| One operator's matching stalls | A single cloud's native stack |
| Independent vendors | "Modern data stack" of best-of-breed tools |
| Shared seating and payment | Shared identity, networking and billing |

The cloud BI ecosystem is the set of managed services that cover the whole analytics flow, from loading data to dashboards, rented by usage instead of run on your own servers.

## 2. How It Works
**Layers and example services** (vendors and product names change; verify current version)

| Layer | AWS | Azure / Microsoft | Google Cloud | Independent tools |
|---|---|---|---|---|
| Ingestion | AWS Glue, DMS, Kinesis | Data Factory, Fabric pipelines | Datastream, Pub/Sub | Fivetran, Airbyte |
| Storage (lake) | S3 | Azure Data Lake Storage, OneLake | Cloud Storage | |
| Warehouse | Redshift | Synapse / Fabric Warehouse | BigQuery | Snowflake, Databricks SQL |
| Transformation | Glue, EMR | Fabric notebooks, Data Factory | Dataform | dbt |
| Orchestration | MWAA (managed Airflow), Step Functions | Data Factory | Cloud Composer (managed Airflow) | Airflow, Dagster, Prefect |
| BI | QuickSight | Power BI | Looker, Looker Studio | Tableau, Metabase, Superset |
| Catalogue/governance | Glue Data Catalog, Lake Formation | Purview | Dataplex | Atlan, DataHub |

**Pricing models**
- Pay per query or data scanned (BigQuery on-demand, Athena).
- Pay per compute time (Snowflake warehouses, Redshift Serverless, Databricks).
- Pay per user (most BI tools) or per capacity (Power BI/Fabric capacities).
Exact prices and plans change often; check vendor pages.

**Choosing a stack**: consider what cloud the company already uses, the team's skills (SQL-first vs Python/Spark), data volume, need for real time, security and data residency requirements, and cost predictability.

**Cost control habits**: partition and cluster large tables, select only needed columns (no `SELECT *` on big tables), set query and budget alerts, auto-suspend idle compute, materialise heavy aggregates once instead of in every dashboard.

## 3. Worked Example
ShopLite (small team, 2 analysts, 1 data engineer, already on Google Workspace) designs its first cloud stack.

| Need | Choice | Reason |
|---|---|---|
| Load shop DB, ad platforms | A managed connector tool | No engineering time to build connectors |
| Warehouse | BigQuery | Serverless, pay per query suits small, spiky workloads |
| Transform | dbt | SQL-based, tests and docs, works with any warehouse |
| Orchestrate | dbt job scheduler at first; Airflow later | Simple until there are more dependencies |
| BI | Looker Studio for basic dashboards; review Power BI or Looker later | Low starting cost |
| Governance | Warehouse IAM roles, dbt docs | Enough for the current size |

Cost guardrails: partition `fct_order_items` by `order_date`, require a date filter on big tables, set a monthly budget alert.

An equally valid choice would be Snowflake plus Power BI if the company used Microsoft tools. The architecture (ingest → store → transform → serve) is the same whatever the logos.

## 4. Pitfalls
- **Choosing tools before requirements.** Start with data sources, users, volume and skills.
- **Unbounded on-demand costs.** One `SELECT *` over a large table can be expensive. Set budgets, partition and limit scans.
- **Too many tools for a small team.** Each tool adds cost, logins and failure points. Start simple.
- **Ignoring data residency.** Some data must stay in certain regions by law or contract. Pick regions deliberately.
- **Lock-in without thought.** Proprietary features are convenient but hard to leave. Prefer open formats (Parquet, Iceberg) and portable SQL where it matters.

## 5. Try It
1. Map ShopLite's stack above onto the four layers: ingest, store, transform, serve.
2. Name two cost controls for a pay-per-data-scanned warehouse.

<details><summary>Answer</summary>

1. Ingest: managed connectors. Store: BigQuery. Transform: dbt. Serve: Looker Studio.
2. Partition (and cluster) tables and filter on the partition column; avoid `SELECT *`; set budget alerts; materialise aggregates.
</details>

## 6. Recall
Q: What are the main layers of a cloud BI stack?
A: Ingestion, storage, transformation, orchestration, BI/serving and governance.

Q: Name one native warehouse from each of AWS, Microsoft and Google.
A: Redshift (AWS), Synapse or Fabric Warehouse (Microsoft) and BigQuery (Google).

Q: What does "pay per data scanned" mean for query design?
A: Cost depends on how much data a query reads, so selecting fewer columns and filtering partitions saves money.

Q: Why prefer open file formats in the cloud?
A: They reduce lock-in and let several engines read the same data.

@@ 2 | MODULE | Data Modeling for BI |  | MUST
# Data Modeling for BI

Data modelling decides the shape of the tables analysts and BI tools query. The same data can be stored in a way that makes every question easy, or in a way that makes every question a ten-table join with a hidden double count.

**Shared analogy: organising a kitchen.** Ingredients (dimensions: who, what, when, where) live in labelled jars; each cooking event (facts: what happened, how much) is written in a log that refers to the jars. A star schema is a kitchen where every jar is one step from the stove.

Four topics: **Normalization vs Denormalization** (the trade-off between avoiding duplication and making reads easy), **Fact vs Dimension Tables** (the two building blocks), **Star vs Snowflake Schema** (how they're arranged), and **Calculated Fields & Measures** (where and how to compute metrics so they aggregate correctly). All use ShopLite's order data turned into a dimensional model.

@@ 3 | TOPIC | Normalization vs Denormalization |  | MUST
# Normalization vs Denormalization

## 1. In Simple Words
**Analogy: an address book vs printed party invitations.** The address book stores each friend's address once; if they move, you update one place. The invitations copy the address onto every card: handy to read, but if someone moves, every card is wrong.

| Address book vs invitations | Normalisation vs denormalisation |
|---|---|
| Address stored once | Normalised: each fact in one place |
| Update one entry | No update anomalies |
| Address copied on every card | Denormalised: data repeated for easy reading |
| Read a card without the book | No joins needed |

Normalisation splits data into many related tables to avoid duplication, which suits systems that write a lot. Denormalisation combines tables and repeats data so queries are simpler and faster, which suits analysis.

## 2. How It Works
**Normal forms (the main three)**

| Form | Rule | Violation example |
|---|---|---|
| 1NF | Atomic values, no repeating groups | `products = "lamp, throw"` in one cell |
| 2NF | 1NF, and non-key columns depend on the whole key | In `order_items(order_id, product_id, product_name)`, name depends only on product_id |
| 3NF | 2NF, and no non-key column depends on another non-key column | `orders(customer_id, customer_country)`: country depends on the customer, not the order |

ShopLite's source tables are roughly 3NF: `customers`, `products`, `orders` and `order_items` each store one kind of thing.

**Anomalies normalisation prevents**
- Update: change a customer's country in one row but not others.
- Insert: can't add a product until someone orders it.
- Delete: deleting the last order loses the customer's details.

**Trade-offs**

| | Normalised | Denormalised |
|---|---|---|
| Duplication | Minimal | Repeated values |
| Writes | Fast, safe | Slower, risk of inconsistency |
| Reads | Many joins | Few or no joins |
| Best for | OLTP systems | Warehouses, BI, dashboards |
| Storage | Smaller | Larger (columnar compression reduces the gap) |

**In BI the usual answer is "partly denormalised"**: dimensional models (star schemas) denormalise dimensions (category stored on every product row) but keep facts and dimensions separate. Some teams go further with "one big table" (OBT) for specific dashboards. Columnar warehouses make the extra storage cheap, but you still need a single trusted source for each attribute.

## 3. Worked Example
Normalised ShopLite query: revenue by country needs a join every time. A denormalised wide table built once makes it trivial:

```sql
CREATE TABLE orders_wide AS
SELECT o.order_id, o.order_date, o.status, o.channel, o.total_amount,
       c.customer_id, c.country, c.segment
FROM orders o JOIN customers c USING (customer_id);

SELECT country, SUM(total_amount)
FROM orders_wide
WHERE status = 'completed'
GROUP BY country
ORDER BY country;
```

With five sample orders (one cancelled) for three customers:

| country | SUM(total_amount) |
|---|---|
| UK | 125.0 |
| US | 180.0 |

The trade-off appears when customer 2 moves from the UK to Ireland. In `customers` you update one row. In `orders_wide`, every past order still says UK until the table is rebuilt, which may be exactly what you want (country at time of order) or a bug (current country). That's why wide tables are **rebuilt from the normalised source** by a pipeline, never edited by hand, and why the definition must say which version of country it holds.

## 4. Pitfalls
- **Denormalising the source system.** Duplicated data in an OLTP system causes inconsistent writes. Keep sources normalised.
- **Fully normalised warehouse for BI users.** Fifteen-table joins confuse users and BI tools. Provide star schemas or wide tables.
- **Editing denormalised tables directly.** They drift from the source. Rebuild them from normalised data.
- **Fan-out when denormalising.** Joining orders to order_items repeats order totals per line; summing them double counts. Choose the grain carefully (see *Fact vs Dimension Tables*).
- **Ignoring "as of" meaning.** A copied attribute is a snapshot. Document whether it's current or historical.

## 5. Try It
1. Which normal form does `order_items(order_id, product_id, qty, unit_price, category)` break, and why?
2. If you join `orders` (with `total_amount`) to `order_items` and sum `total_amount`, what goes wrong?

<details><summary>Answer</summary>

1. 2NF: `category` depends only on `product_id`, part of the composite key, not on the whole key.
2. Each order's total repeats on every line item, so orders with several lines are counted several times. Sum line revenue instead, or aggregate before joining.
</details>

## 6. Recall
Q: What is the goal of normalisation?
A: To store each fact once, avoiding duplication and update, insert and delete anomalies.

Q: What does 3NF require?
A: Every non-key column depends on the key and nothing but the key, with no dependencies between non-key columns.

Q: Why are analytical models often denormalised?
A: Fewer joins make queries simpler and faster, and columnar storage makes repeated values cheap.

Q: What is fan-out?
A: Row duplication when joining to a table at a finer grain, which causes double counting if you sum the coarser measure.

@@ 3 | TOPIC | Fact vs Dimension Tables |  | MUST
# Fact vs Dimension Tables

## 1. In Simple Words
**Analogy: a till receipt and the shop's reference lists.** The receipt records what happened: quantities and amounts at a time. The product list, customer list and calendar describe the things on the receipt. You count and sum receipts; you group and filter by the lists.

| Receipt and lists | Fact and dimensions |
|---|---|
| Receipt lines | Fact rows (events with numbers) |
| Quantity, price paid | Measures |
| Product list, customer list, calendar | Dimension tables |
| "Lighting sales on weekends" | Filter and group facts by dimension attributes |

A **fact table** records business events or measurements, mostly numbers plus keys. A **dimension table** describes the who, what, when and where of those events with descriptive attributes used to filter and group.

## 2. How It Works
**Comparison**

| | Fact table | Dimension table |
|---|---|---|
| Contains | Foreign keys + numeric measures | Surrogate key + descriptive attributes |
| Rows | Many (millions+), grows fast | Fewer, grows slowly |
| Shape | Narrow and long | Wide and short |
| Example | `fct_order_items(date_key, product_key, customer_key, qty, revenue, cost)` | `dim_product(product_key, name, category, brand)` |
| Used for | SUM, COUNT, AVG | WHERE, GROUP BY, labels |

**Grain**: the most important decision. State in one sentence what one row means: "one row per order line". Every measure must be true at that grain.

**Types of fact tables**

| Type | Row means | ShopLite example |
|---|---|---|
| Transaction | One event | One order line |
| Periodic snapshot | State at regular intervals | Stock level per product per day |
| Accumulating snapshot | One process with milestones, updated as it progresses | Order with placed, paid, shipped, delivered dates |
| Factless | An event with no measure | Customer viewed a product (count rows) |

**Types of measures**
- Additive: sum across all dimensions (revenue, qty).
- Semi-additive: sum across some dimensions but not time (stock level, account balance; average or take the last value over time).
- Non-additive: never sum (ratios such as margin %, unit price); compute from additive parts.

**Special dimensions**
- `dim_date`: one row per day with year, quarter, month, weekday, holiday flags. Always build one.
- Conformed dimension: shared across many fact tables.
- Degenerate dimension: an ID kept on the fact with no table of its own (`order_id`).
- Junk dimension: small flags combined into one table.

## 3. Worked Example
ShopLite's order-line fact and its dimensions:

```sql
CREATE TABLE dim_date(date_key INTEGER PRIMARY KEY, full_date TEXT, month TEXT, quarter TEXT, is_weekend INTEGER);
CREATE TABLE dim_product(product_key INTEGER PRIMARY KEY, product_id INTEGER, name TEXT, category TEXT);
CREATE TABLE dim_customer(customer_key INTEGER PRIMARY KEY, customer_id INTEGER, country TEXT, segment TEXT);
CREATE TABLE fct_order_items(
  order_id     INTEGER,                         -- degenerate dimension
  date_key     INTEGER REFERENCES dim_date,
  product_key  INTEGER REFERENCES dim_product,
  customer_key INTEGER REFERENCES dim_customer,
  channel      TEXT,
  qty          INTEGER,                         -- additive
  revenue      REAL,                            -- additive: qty * unit_price
  cost         REAL                             -- additive: qty * product cost at order time
);
```

**Grain**: one row per order line. Mapping from the source:
- `order_items` gives `qty` and `unit_price` → `revenue = qty * unit_price`.
- `products.cost` at load time → `cost = qty * cost` (stored, so later cost changes don't rewrite history).
- `orders.order_date` → `date_key` (20250601 style), `orders.channel` kept as a small attribute.
- `orders.total_amount` is **not** stored on this fact: it's at order grain, and repeating it on each line would double count.

Questions now answer with simple joins: revenue by category by month, weekend vs weekday sales, margin by segment. The query is in *Star vs Snowflake Schema*.

## 4. Pitfalls
- **Undefined grain.** Mixing order-level and line-level measures in one table causes double counting. Write the grain down first.
- **Storing ratios in facts and summing them.** Store numerator and denominator; compute the ratio in the measure.
- **Summing semi-additive measures over time.** Adding daily stock levels for a month is meaningless. Use average or last value.
- **No date dimension.** Analysts reinvent weekday and holiday logic in every query. Build `dim_date` once.
- **Text measures in facts.** Descriptions belong in dimensions; facts should be keys and numbers.

## 5. Try It
1. Classify each as additive, semi-additive or non-additive: units sold, end-of-day stock, conversion rate.
2. What is the grain of a table with one row per product per day showing units in stock?

<details><summary>Answer</summary>

1. Units sold: additive. End-of-day stock: semi-additive. Conversion rate: non-additive.
2. One row per product per day: a periodic snapshot fact.
</details>

## 6. Recall
Q: What is the grain of a fact table?
A: A precise statement of what one row represents, such as one order line.

Q: What does a dimension table contain?
A: A key plus descriptive attributes used to filter, group and label facts.

Q: What is a semi-additive measure?
A: A measure that can be summed across some dimensions but not across time, such as a stock level.

Q: What is a degenerate dimension?
A: An identifier such as order_id stored on the fact table without its own dimension table.

@@ 3 | TOPIC | Star vs Snowflake Schema |  | MUST
# Star vs Snowflake Schema

## 1. In Simple Words
**Analogy: a bicycle wheel vs a tree.** In a wheel every spoke goes straight from the hub to the rim. In a tree, branches split into smaller branches. Getting to a leaf takes more steps.

| Wheel vs tree | Star vs snowflake |
|---|---|
| Hub | Fact table |
| Spokes | Direct joins to dimensions |
| One step to the rim | Every attribute one join away (star) |
| Branches splitting further | Dimensions normalised into sub-tables (snowflake) |

A **star schema** has a central fact table joined directly to denormalised dimension tables. A **snowflake schema** normalises some dimensions into further tables (product → category → department), so the diagram branches like a snowflake.

## 2. How It Works
**Star**
```text
             dim_date
                |
dim_customer - fct_order_items - dim_product
                |
            dim_channel
```
`dim_product` holds name, category and department in one table; category values repeat on many rows.

**Snowflake**
```text
fct_order_items - dim_product - dim_category - dim_department
```
`dim_product` stores a `category_key`; category details live in `dim_category`.

**Comparison**

| | Star | Snowflake |
|---|---|---|
| Dimension tables | Denormalised | Normalised |
| Joins per query | Fewer | More |
| Query simplicity | High; easy for BI users and tools | Lower |
| Storage | Some repetition (small for dimensions) | Less repetition |
| Maintenance of shared hierarchies | Update many rows | Update one row |
| BI tool support | Preferred by most (Power BI's model guidance, for example, recommends star) | Works, but more relationships |

**When to snowflake**
- A large dimension has a sub-entity with many attributes used independently (for example, a `dim_store` with a large `dim_region` hierarchy shared by other facts).
- A hierarchy must be shared or governed separately.
- Otherwise, prefer star: dimensions are small compared with facts, so the storage saving is rarely worth the complexity.

**Galaxy (fact constellation)**: several fact tables (orders, marketing spend, stock snapshots) sharing conformed dimensions such as `dim_date` and `dim_product`. Most real warehouses look like this.

## 3. Worked Example
Revenue and margin by month and category on ShopLite's star schema (built in *Fact vs Dimension Tables*):

```sql
SELECT d.month,
       p.category,
       SUM(f.revenue)                                   AS revenue,
       ROUND(100.0 * SUM(f.revenue - f.cost) / SUM(f.revenue), 1) AS margin_pct
FROM fct_order_items f
JOIN dim_date    d ON d.date_key    = f.date_key
JOIN dim_product p ON p.product_key = f.product_key
GROUP BY d.month, p.category
ORDER BY d.month, p.category;
```

On five sample order lines:

| month | category | revenue | margin_pct |
|---|---|---|---|
| 2025-06 | Lighting | 180.0 | 47.8 |
| 2025-06 | Textiles | 40.0 | 55.0 |
| 2025-07 | Lighting | 120.0 | 60.0 |
| 2025-07 | Textiles | 80.0 | 55.0 |

June Lighting: revenue 60 + 120 = 180, cost 24 + 70 = 94, margin (180 − 94) / 180 = 47.8%.

The same question by department on a **snowflake** version needs an extra join:

```sql
SELECT c.department, SUM(f.revenue) AS revenue
FROM fct_order_items f
JOIN dim_product_sf p ON p.product_key  = f.product_key
JOIN dim_category   c ON c.category_key = p.category_key
GROUP BY c.department
ORDER BY revenue DESC;
```

With Lighting in "Home Decor" and Textiles in "Soft Furnishings", it returns Home Decor 300.0 and Soft Furnishings 120.0. In a star, `department` would sit directly on `dim_product` and need no extra join.

## 4. Pitfalls
- **Snowflaking by habit.** Normalising every dimension adds joins for little gain. Default to star.
- **Facts joined to facts.** Joining two fact tables directly causes fan-out. Aggregate each to a shared grain, then join on conformed dimensions.
- **Bi-directional or many-to-many relationships in BI tools.** They cause ambiguous filters. Keep one-to-many from dimension to fact.
- **Missing dimension rows.** Facts with keys not found in dimensions vanish in inner joins. Add an "Unknown" member (key −1) and point unmatched facts to it.
- **Different dimensions per fact.** Two versions of `dim_customer` break comparisons. Use conformed dimensions.

## 5. Try It
1. Draw (in text) a star schema for ShopLite's `marketing_spend` fact.
2. Why add an "Unknown" row to each dimension?

<details><summary>Answer</summary>

1. `fct_marketing_spend(date_key, channel_key, spend)` joined to `dim_date` and `dim_channel`. Sharing `dim_date` and `dim_channel` with `fct_order_items` lets you compute ROAS.
2. So facts with missing or late-arriving dimension keys still join and are counted, under an explicit "Unknown" label instead of disappearing.
</details>

## 6. Recall
Q: What is a star schema?
A: A fact table joined directly to denormalised dimension tables.

Q: How does a snowflake schema differ?
A: Some dimensions are normalised into sub-tables, so queries need extra joins.

Q: Why do most BI tools prefer star schemas?
A: Fewer joins and simple one-to-many relationships make models faster and easier to understand.

Q: What is a galaxy schema?
A: Several fact tables sharing conformed dimensions.

@@ 3 | TOPIC | Calculated Fields & Measures |  | MUST
# Calculated Fields & Measures

## 1. In Simple Words
**Analogy: a school report.** Each test score on a single exam is a row-level fact; "percentage on this test" is calculated per test. The term average is calculated across all tests. You can't get the right term average by averaging percentages of tests with different maximum marks; you add up marks and divide by total possible marks.

| School report | BI |
|---|---|
| Percentage on one test | Calculated field (row level) |
| Term average | Measure (aggregate level) |
| Total marks / total possible | Ratio of sums |
| Averaging percentages | Average of ratios (often wrong) |

A **calculated field** (calculated column) is computed for every row before aggregation. A **measure** is computed after aggregation, in the context of whatever filters and groupings the user picks.

## 2. How It Works
**Comparison**

| | Calculated field / column | Measure |
|---|---|---|
| Evaluated | Per row | Over the filtered set of rows |
| Example | `line_revenue = qty * unit_price` | `Margin % = SUM(margin) / SUM(revenue)` |
| Stored? | Often stored (uses memory/storage) | Computed at query time |
| Changes with filters? | No | Yes |
| Power BI | Calculated column (DAX) | Measure (DAX) |
| Tableau | Row-level calculation | Aggregate calculation; LOD expressions for fixed levels |
| SQL | Expression in SELECT before GROUP BY | Aggregate expression after GROUP BY |

**Golden rule for ratios**: compute the numerator and denominator as sums, then divide (ratio of sums). Averaging row-level ratios weights small rows the same as big ones.

**Common measures for ShopLite**
- Revenue = SUM(qty × unit_price)
- Orders = COUNT(DISTINCT order_id)
- AOV = Revenue / Orders
- Gross margin % = SUM(revenue − cost) / SUM(revenue)
- Conversion = Orders / Sessions (from different facts, aggregated separately)
- YoY growth = (Revenue this period − Revenue same period last year) / Revenue same period last year

**Where to put the logic**
- Stable, row-level business logic (line revenue, flags such as `is_first_order`): in the warehouse model (dbt), so every tool shares it.
- Context-dependent measures (ratios, time comparisons): in the semantic layer or BI tool, defined once and reused.
- Avoid copies of the same logic in many dashboards.

## 3. Worked Example
Four ShopLite order lines, with product costs:

```sql
SELECT i.order_id, p.name,
       i.qty * i.unit_price                         AS line_revenue,
       i.qty * (i.unit_price - p.cost)              AS line_margin,
       ROUND(100.0 * (i.unit_price - p.cost) / i.unit_price, 1) AS line_margin_pct
FROM order_items i JOIN products p USING (product_id);
```

| order_id | name | line_revenue | line_margin | line_margin_pct |
|---|---|---|---|---|
| 101 | Oak Lamp | 60.0 | 36.0 | 60.0 |
| 101 | Linen Throw | 40.0 | 22.0 | 55.0 |
| 102 | Floor Lamp | 120.0 | 50.0 | 41.7 |
| 103 | Oak Lamp | 120.0 | 72.0 | 60.0 |

Now the measures:

```sql
WITH lines AS (
  SELECT i.order_id, i.qty * i.unit_price AS rev, i.qty * (i.unit_price - p.cost) AS margin,
         100.0 * (i.unit_price - p.cost) / i.unit_price AS margin_pct
  FROM order_items i JOIN products p USING (product_id))
SELECT SUM(rev)                                      AS revenue,
       COUNT(DISTINCT order_id)                      AS orders,
       ROUND(SUM(rev) / COUNT(DISTINCT order_id), 2) AS aov,
       ROUND(100.0 * SUM(margin) / SUM(rev), 1)      AS margin_pct_correct,
       ROUND(AVG(margin_pct), 1)                     AS margin_pct_wrong
FROM lines;
```

| revenue | orders | aov | margin_pct_correct | margin_pct_wrong |
|---|---|---|---|---|
| 340.0 | 3 | 113.33 | 52.9 | 54.2 |

The correct margin is 180 / 340 = 52.9%. Averaging the four line percentages gives 54.2% because the small, high-margin Linen Throw line counts as much as the big Floor Lamp line. Note AOV uses `COUNT(DISTINCT order_id)`: order 101 has two lines but is one order.

## 4. Pitfalls
- **Average of ratios.** Use ratio of sums for margin %, conversion and AOV.
- **COUNT instead of COUNT DISTINCT.** Counting lines as orders inflates order counts and shrinks AOV.
- **Calculated columns for everything.** In tools like Power BI they use memory and don't respond to filters. Use measures for aggregates.
- **Logic copied across dashboards.** Two slightly different "margin" formulas will appear. Define once in the model or semantic layer.
- **Dividing by zero.** Guard with `NULLIF(denominator, 0)` in SQL or `DIVIDE()` in DAX.

## 5. Try It
1. Two days: day 1 has 100 sessions and 5 orders, day 2 has 1,000 sessions and 20 orders. Compute average-of-ratios and ratio-of-sums conversion.
2. Should `is_weekend` be a calculated field or a measure?

<details><summary>Answer</summary>

1. Average of ratios = (5% + 2%) / 2 = 3.5%. Ratio of sums = 25 / 1,100 ≈ 2.27%. The second is correct.
2. A row-level calculated field, ideally a column in `dim_date`.
</details>

## 6. Recall
Q: What is the difference between a calculated field and a measure?
A: A calculated field is computed per row before aggregation; a measure is computed after aggregation and changes with filters.

Q: Why is ratio of sums usually correct for margin percentage?
A: It weights each row by its size, while averaging row ratios treats small and large rows equally.

Q: How should AOV be calculated?
A: Total revenue divided by the distinct count of orders.

Q: Where should row-level business logic live?
A: In the warehouse model, such as dbt, so all tools share one definition.

@@ 2 | MODULE | ETL |  | SHOULD
# ETL

ETL (extract, transform, load) is how data gets from source systems into the warehouse in a usable shape. Every number on a dashboard has passed through a pipeline; when it breaks, numbers go stale or wrong, so analysts need to understand it even if engineers build it.

**Shared analogy: a restaurant supply chain.** Ingredients are collected from farms (extract), washed, chopped and prepared (transform), and stocked in the kitchen (load). A head chef's schedule says what happens in what order (orchestration). A recipe book that everyone follows keeps dishes consistent (transformation code under version control).

Three topics: **ETL basics** (the pattern, ETL vs ELT, batch vs streaming, incremental loads and idempotency), **Airflow** (scheduling and orchestrating pipeline steps as DAGs) and **dbt** (writing transformations as tested, documented SQL models inside the warehouse). Together they form the most common modern setup: a loader extracts and loads raw data, dbt transforms it, and Airflow (or another orchestrator) runs everything in order.

@@ 3 | TOPIC | ETL basics |  | MUST
# ETL basics

## 1. In Simple Words
**Analogy: doing the laundry.** You gather clothes from every room (extract), sort, wash and fold them (transform), and put them away in the right drawers (load). If you do it again with the same clothes, you shouldn't end up with two of every shirt in the drawer.

| Laundry | ETL |
|---|---|
| Gathering from rooms | Extract from sources |
| Sort, wash, fold | Clean, standardise, join |
| Put in drawers | Load into target tables |
| No duplicate shirts on a rerun | Idempotent loads |

ETL is the process of pulling data from sources, transforming it into a clean, consistent shape, and loading it into an analytical store, usually on a schedule.

## 2. How It Works
**ETL vs ELT**

| | ETL | ELT |
|---|---|---|
| Order | Transform before loading | Load raw, transform inside the warehouse |
| Where transforms run | Separate engine (Python, Spark, ETL tool) | Warehouse SQL (often with dbt) |
| Raw data kept? | Often not | Yes, in a raw layer |
| Fits | Limited warehouse power, sensitive data that must be filtered first | Modern cloud warehouses |

**Extract patterns**
- Full extract: copy the whole table every time (simple, fine for small tables).
- Incremental: only rows changed since the last run, using `updated_at` or an ID watermark.
- Change data capture (CDC): read the database's change log to get inserts, updates and deletes.
- APIs and files: ad platforms, payment providers, CSV exports.

**Common transformations**: type conversion, date parsing, standardising codes (`Web` → `web`), deduplication, filtering test data, joining, deriving fields, aggregating, masking personal data.

**Load patterns**
- Append: add new rows (event logs).
- Overwrite/truncate-and-load: replace the table.
- Upsert/merge: insert new rows, update existing ones by key.

**Idempotency**: running the same job twice for the same period gives the same result. Use upserts on a key, or delete-then-insert the partition being loaded. This makes retries and backfills safe.

**Batch vs streaming**: batch runs on a schedule (hourly, nightly); streaming processes events continuously (Kafka, Kinesis). Most BI runs on batch.

**Operational must-haves**: logging, row counts in vs out, rejected-row handling, alerts on failure, data-quality checks before publishing, and the ability to backfill past dates.

## 3. Worked Example
A small ShopLite ETL job in standard-library Python: yesterday's order export arrives as CSV with US-style dates, mixed-case values, a duplicate row and a missing amount.

```python
import csv, io, sqlite3
from datetime import datetime

# EXTRACT: yesterday's export from the shop platform (normally a file or API)
raw = io.StringIO("""order_id,customer_id,order_date,status,channel,total_amount
1001,1,06/01/2025,completed,Web,60.00
1002,2,06/01/2025,COMPLETED,app,45.50
1002,2,06/01/2025,COMPLETED,app,45.50
1003,3,06/02/2025,cancelled,web,20.00
1004,4,06/02/2025,completed,web,
""")
rows = list(csv.DictReader(raw))

# TRANSFORM: dedupe, standardise, convert types, reject bad rows
clean, rejects, seen = [], [], set()
for r in rows:
    if r["order_id"] in seen:
        continue
    seen.add(r["order_id"])
    if not r["total_amount"]:
        rejects.append(r["order_id"])
        continue
    clean.append((
        int(r["order_id"]), int(r["customer_id"]),
        datetime.strptime(r["order_date"], "%m/%d/%Y").date().isoformat(),
        r["status"].lower(), r["channel"].lower(), float(r["total_amount"]),
    ))

# LOAD: upsert so re-running the job does not create duplicates
con = sqlite3.connect(":memory:")
con.execute("""CREATE TABLE orders(order_id INTEGER PRIMARY KEY, customer_id INTEGER,
               order_date TEXT, status TEXT, channel TEXT, total_amount REAL)""")
for _ in range(2):                                   # simulate a re-run
    con.executemany("INSERT OR REPLACE INTO orders VALUES (?,?,?,?,?,?)", clean)
con.commit()

print("loaded:", con.execute("SELECT COUNT(*) FROM orders").fetchone()[0], "rejected:", rejects)
for r in con.execute("SELECT * FROM orders"): print(r)
```

Output:

```text
loaded: 3 rejected: ['1004']
(1001, 1, '2025-06-01', 'completed', 'web', 60.0)
(1002, 2, '2025-06-01', 'completed', 'app', 45.5)
(1003, 3, '2025-06-02', 'cancelled', 'web', 20.0)
```

The duplicate is dropped, dates become ISO, cases are standardised, order 1004 goes to a reject list for follow-up, and loading twice still leaves 3 rows because `INSERT OR REPLACE` upserts on the primary key. In production you would write rejects to a table and alert on them, not just print.

## 4. Pitfalls
- **Non-idempotent loads.** Plain `INSERT` on a retry doubles the data. Upsert or replace the partition.
- **Silently dropping bad rows.** Lost rows become missing revenue. Log rejects and alert.
- **Only "yesterday".** Late-arriving updates are missed. Reprocess a lookback window.
- **Hard deletes in the source.** Incremental extracts by `updated_at` don't see deleted rows. Use CDC or periodic full reconciliation.
- **Transforming without keeping raw.** If logic was wrong, you can't rebuild. Keep a raw layer (ELT).

## 5. Try It
1. Why is `INSERT OR REPLACE` idempotent here but plain `INSERT` without a primary key is not?
2. A source table has `updated_at`. Describe an incremental extract.

<details><summary>Answer</summary>

1. With a primary key, the second load replaces the same rows; without one, plain inserts add duplicates every run.
2. Store the highest `updated_at` loaded last time (the watermark); next run extract `WHERE updated_at > watermark` (often minus a small overlap), upsert, then save the new watermark.
</details>

## 6. Recall
Q: What is the difference between ETL and ELT?
A: ETL transforms data before loading it; ELT loads raw data first and transforms it inside the warehouse.

Q: What is an idempotent pipeline?
A: One that produces the same result when run more than once for the same input or period.

Q: What is change data capture?
A: Reading a database's change log to capture inserts, updates and deletes for incremental loading.

Q: Why keep a raw data layer?
A: So you can rebuild transformed tables if logic changes or a bug is found.

@@ 3 | TOPIC | Airflow |  | NICE
# Airflow

## 1. In Simple Words
**Analogy: a conductor with a score.** The score lists which instruments play, in what order, and which must wait for others. The conductor starts each part at the right moment, and if a player misses an entry, they bring them back in.

| Orchestra | Airflow |
|---|---|
| Score | DAG (pipeline definition in Python) |
| Each instrument's part | Task |
| "Strings wait for brass" | Dependencies |
| Conductor | Scheduler |
| Bringing a player back in | Retries |

Apache Airflow is an open-source orchestrator: you define pipelines as Python code, and it schedules, runs, retries and monitors the steps in the right order.

## 2. How It Works
**Core concepts**

| Concept | Meaning |
|---|---|
| DAG | Directed acyclic graph: tasks and their dependencies, no loops |
| Task | One unit of work (run SQL, call an API, run dbt) |
| Operator | A template for a task (`BashOperator`, `PythonOperator`, provider operators for Snowflake, BigQuery and so on) |
| TaskFlow API | Decorators (`@dag`, `@task`) that turn Python functions into tasks and pass results between them |
| Schedule | Cron string or preset (`@daily`) for when runs start |
| Logical date | The period a run is for (formerly called `execution_date`), available as `ds` |
| Catchup / backfill | Running past periods that were missed or need reprocessing |
| XCom | Small messages passed between tasks (not for big data) |
| Sensor | A task that waits for something (a file, another DAG) |

**Architecture**: a scheduler decides what to run, executors and workers run tasks, a metadata database stores state, and a web UI shows runs, logs and graphs.

**Versions**: Airflow 3.0 was released in 2025 and introduced a task SDK (`airflow.sdk`), DAG versioning and other changes; Airflow 2.x code uses `airflow.decorators` and `airflow.operators`. Managed services include Amazon MWAA, Google Cloud Composer and Astronomer (verify current version and imports for your environment).

**Good DAG practices**
- Tasks should be idempotent and use the logical date, not "now", so reruns and backfills give the same result.
- Keep heavy processing in the warehouse or Spark; Airflow coordinates.
- Keep top-level DAG code light: it's parsed often.
- Set retries, timeouts and alerts.
- Pass file paths or table names via XCom, not datasets.

## 3. Worked Example
A daily ShopLite pipeline: extract orders for the logical date, load to the warehouse, then run dbt. Written for Airflow 3 with the 2.x imports in comments. This is illustrative: the helper functions are placeholders, and it needs an Airflow installation to run.

```python
from datetime import datetime, timedelta

from airflow.sdk import dag, task                    # Airflow 2.x: from airflow.decorators import dag, task
from airflow.providers.standard.operators.bash import BashOperator
# Airflow 2.x: from airflow.operators.bash import BashOperator


@dag(
    schedule="0 5 * * *",                            # 05:00 UTC daily
    start_date=datetime(2025, 1, 1),
    catchup=False,
    default_args={"retries": 2, "retry_delay": timedelta(minutes=10)},
    tags=["shoplite"],
)
def shoplite_daily():

    @task
    def extract_orders(ds=None) -> str:
        """Export orders for the logical date (ds = 'YYYY-MM-DD') to a file."""
        path = f"/data/raw/orders/{ds}.csv"
        # export_orders_from_shop_db(order_date=ds, path=path)  # placeholder
        return path

    @task
    def load_to_warehouse(path: str) -> None:
        """Delete-then-insert that day's partition so reruns are idempotent."""
        # load_csv_partition(path, table="raw.orders")           # placeholder
        print(f"loaded {path}")

    dbt_build = BashOperator(
        task_id="dbt_build",
        bash_command="cd /opt/dbt/shoplite && dbt build --target prod",
    )

    load_to_warehouse(extract_orders()) >> dbt_build


shoplite_daily()
```

How it runs: at 05:00 on 2 June, Airflow starts a run. In Airflow 2.x a cron schedule creates data intervals, so this run's logical date is 1 June (the day it covers); Airflow 3 by default treats a cron schedule as a trigger time, so the logical date is the run time itself (verify current version). Make the extract window match whichever your setup uses. `extract_orders` receives `ds` from the context, returns a path, which TaskFlow passes to `load_to_warehouse`. Only after loading succeeds does `dbt build` run models and tests. If extraction fails, it retries twice, 10 minutes apart; then the run fails and alerts. To reprocess May, you'd trigger a backfill for those dates, and the idempotent load means no duplicates.

## 4. Pitfalls
- **Using "now" instead of the logical date.** Backfills then load today's data for every past date. Use `ds` or the data interval.
- **Heavy work inside Airflow workers.** Pulling millions of rows into Python on a worker is slow and fragile. Push work to the warehouse.
- **Large data in XCom.** XCom is for small values. Pass paths or table names.
- **Accidental catchup.** A `start_date` far in the past with catchup on can launch hundreds of runs. Set `catchup=False` unless you want them.
- **Version mix-ups.** Import paths differ between Airflow 2 and 3. Check your environment's version.

## 5. Try It
1. Write the dependency line if `dbt_build` should run only after both `load_orders` and `load_spend` finish.
2. What does `schedule="0 5 * * *"` mean?

<details><summary>Answer</summary>

1. `[load_orders, load_spend] >> dbt_build`
2. A cron expression: minute 0, hour 5, every day of every month, every weekday, so 05:00 daily (in the scheduler's time zone, UTC by default).
</details>

## 6. Recall
Q: What is a DAG in Airflow?
A: A directed acyclic graph of tasks and dependencies that defines a pipeline in Python.

Q: Why should tasks use the logical date instead of the current time?
A: So reruns and backfills process the intended period and give the same results.

Q: What is XCom used for?
A: Passing small values such as file paths between tasks, not large datasets.

Q: What does catchup do?
A: It creates runs for past schedule intervals between the start date and now that have not run.

@@ 3 | TOPIC | dbt |  | SHOULD
# dbt

## 1. In Simple Words
**Analogy: a recipe book with built-in taste tests.** Each recipe (model) says which other recipes it uses ("start with the stock from page 12"). The book works out the cooking order, and after each dish a taste test (data test) checks it before it's served.

| Recipe book | dbt |
|---|---|
| Recipe | Model: one `SELECT` in a `.sql` file |
| "Use the stock from page 12" | `ref('stg_orders')` |
| Working out the cooking order | Dependency graph (DAG) |
| Taste test | Data tests (`unique`, `not_null` ...) |
| Recipe notes | Documentation |

dbt (data build tool) lets analysts write transformations as SQL `SELECT` statements; dbt turns them into tables or views in the warehouse, in the right order, with tests and documentation. It's the T in ELT.

## 2. How It Works
**Project pieces**

| Piece | Purpose |
|---|---|
| `models/*.sql` | One `SELECT` per model; dbt wraps it in `CREATE TABLE/VIEW AS` |
| `source()` | Points to raw tables loaded by other tools |
| `ref()` | Points to another model; builds the dependency graph |
| YAML files | Sources, descriptions, tests, freshness |
| Materialisations | `view`, `table`, `incremental`, `ephemeral` |
| Jinja | Templating: variables, loops, macros |
| `seeds/` | Small CSVs loaded as tables (mapping lists) |
| `snapshots/` | SCD Type 2 history of changing source rows |

**Common commands**
- `dbt run`: build models.
- `dbt test`: run data tests.
- `dbt build`: run models, tests, seeds and snapshots in dependency order.
- `dbt source freshness`: check source freshness.
- `dbt docs generate` / `dbt docs serve`: documentation site with lineage graph.
- Selectors: `dbt build --select stg_orders+` (model and everything downstream).

**Typical layers**: `staging` (one model per source table: rename, cast, light cleaning) → `intermediate` (reusable joins) → `marts` (facts and dimensions for BI).

**Generic tests**: `unique`, `not_null`, `accepted_values`, `relationships`; packages such as dbt-utils and dbt-expectations add more. Singular tests are SQL files that return failing rows.

**Versions**: dbt Core is open source; dbt Cloud (the managed platform) adds scheduling and an IDE. Newer releases renamed `tests:` to `data_tests:` in YAML (1.8+) and have been changing how test arguments and configs are written (verify current version).

## 3. Worked Example
ShopLite's raw orders land in `raw_shoplite.orders`. Three files build a clean, tested fact table.

`models/staging/stg_orders.sql`:

```sql
with source as (
    select * from {{ source('shoplite', 'orders') }}
),

renamed as (
    select
        order_id,
        customer_id,
        cast(order_date as date) as order_date,
        lower(status)            as status,
        lower(channel)           as channel,
        total_amount             as total_amount_usd
    from source
)

select * from renamed
```

`models/marts/fct_orders.sql` (incremental, reprocessing the last 3 days for late changes):

```sql
{{ config(materialized='incremental', unique_key='order_id') }}

with orders as (
    select * from {{ ref('stg_orders') }}
),

items as (
    select
        order_id,
        sum(qty * unit_price) as items_total_usd,
        count(*)              as line_count
    from {{ ref('stg_order_items') }}
    group by order_id
)

select
    o.order_id,
    o.customer_id,
    o.order_date,
    o.channel,
    o.status,
    o.status = 'completed' as is_completed,
    o.total_amount_usd,
    i.items_total_usd,
    i.line_count
from orders o
left join items i on i.order_id = o.order_id

{% if is_incremental() %}
where o.order_date >= (
    select {{ dbt.dateadd('day', -3, 'max(order_date)') }} from {{ this }}
)
{% endif %}
```

`models/schema.yml`:

```yaml
version: 2

sources:
  - name: shoplite
    schema: raw_shoplite
    tables:
      - name: orders
      - name: order_items

models:
  - name: stg_orders
    columns:
      - name: order_id
        data_tests: [unique, not_null]
      - name: status
        data_tests:
          - accepted_values:
              values: ['completed', 'cancelled', 'refunded', 'pending']
  - name: fct_orders
    description: "One row per ShopLite order, all statuses. Use is_completed for revenue."
    columns:
      - name: order_id
        data_tests: [unique, not_null]
      - name: customer_id
        data_tests:
          - relationships:
              to: ref('stg_customers')
              field: customer_id
```

`dbt build --select +fct_orders` builds `stg_orders`, `stg_order_items` (and `stg_customers` for the test) first, then `fct_orders`, and runs every test. If the shop adds a new status like `completed_partial`, the `accepted_values` test fails and the bad data never reaches dashboards (the story from *Data Lineage*). The first run builds the full table; later runs only process the last 3 days and merge on `order_id`. These files assume `stg_order_items` and `stg_customers` exist; they weren't run here, so check syntax against your dbt version.

## 4. Pitfalls
- **Hard-coded table names.** `from analytics.stg_orders` breaks lineage and environments. Always use `ref()` and `source()`.
- **Business logic in staging.** Staging should rename and cast; joins and metrics belong in intermediate or mart models.
- **Incremental filters that miss late data.** Filtering on `> max(order_date)` loses updates to older rows. Use a lookback window and `unique_key`.
- **No tests on keys.** At minimum test `unique` and `not_null` on primary keys and `relationships` on foreign keys.
- **Everything as tables.** Views are cheaper for light staging models; tables or incremental for big, heavily queried marts.

## 5. Try It
1. Which command rebuilds `fct_orders` and everything downstream of it?
2. Why does `fct_orders` keep all statuses and expose `is_completed` instead of filtering to completed orders?

<details><summary>Answer</summary>

1. `dbt build --select fct_orders+`
2. With an incremental model, an order loaded as completed that later becomes cancelled would stay in a filtered table; keeping all statuses and merging on `order_id` updates its status. It also lets other teams analyse cancellations.
</details>

## 6. Recall
Q: What does `ref()` do in dbt?
A: It references another model, letting dbt resolve the right schema and build models in dependency order.

Q: Name the four built-in generic tests in dbt.
A: unique, not_null, accepted_values and relationships.

Q: What does an incremental materialisation do?
A: After the first full build, it processes only new or changed rows and merges them, usually on a unique key.

Q: What is the difference between `dbt run` and `dbt build`?
A: `dbt run` builds models only; `dbt build` runs models, tests, seeds and snapshots in dependency order.
