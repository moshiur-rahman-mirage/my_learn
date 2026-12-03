@@ 1 | MODULE | Phase 3 — BI Core Skills: Data & SQL | Where data comes from and how to query it | 
# Phase 3: BI Core Skills: Data & SQL

This phase is the technical core of the BI Analyst job. You'll learn what data actually is (structured, semi-structured, unstructured), where it comes from (databases, websites, apps, cloud services, APIs, sensors), what formats it arrives in (Excel, CSV, JSON, XML, Parquet and others), and, most importantly, how to query it with SQL.

The sections build a pipeline in your head:
1. **What is Data?**: the raw material and its shapes.
2. **Data Sources**: the systems that produce it.
3. **Data Formats**: how it travels between systems.
4. **SQL Fundamentals**: how you ask questions of it, from `SELECT` to window functions and query performance.
5. **Popular Databases**: the engines you'll meet at work (MySQL, PostgreSQL, SQLite, Oracle) and their dialect differences.

All SQL examples use the ShopLite schema and run in **SQLite** unless the topic is about another engine. To follow along, create a SQLite database with the five ShopLite tables (`orders`, `order_items`, `customers`, `products`, `marketing_spend`) and the small sample data shown in *Basic Queries*. You can run SQLite from Python with the built-in `sqlite3` module, so no installation is needed.

**Shared analogy: a water system.** Rain, rivers and wells are the sources. Pipes and tanks of different sizes are the formats and storage. The tap is SQL: you open it to draw exactly the water you need, filtered and measured.

@@ 2 | MODULE | What is Data? | Fundamentals of data | MUST
# What is Data?

Data is recorded facts: an order placed, a temperature reading, a customer review, a product photo. Before you can analyse it, you need to know what shape it's in, because the shape decides which tools you can use and how much work it takes to get answers.

This section covers:
- **Analog vs Digital Data**: continuous real-world signals vs the discrete numbers computers store.
- **Structured Data**: rows and columns with a fixed schema, the home ground of SQL and BI.
- **Semistructured Data**: self-describing formats like JSON and XML, flexible but nested.
- **Unstructured Data**: text, images, audio and video, which need extra processing before analysis.

Most BI work happens on structured data, but more and more of it starts life as semi-structured (API responses, event logs) or unstructured (reviews, support emails). A BI analyst's job is often to turn the latter into the former.

**Shared analogy: storing things at home.** A spice rack with labelled jars is structured. A drawer of folders, each with its own labelled pages in any order, is semi-structured. A box of loose photos and letters is unstructured. Finding the paprika takes one second; finding "that photo from the beach" takes a lot longer.

@@ 3 | TOPIC | Analog vs Digital Data |  | MUST
# Analog vs Digital Data

## 1. In Simple Words
**Analogy: a vinyl record vs an MP3.** A vinyl record's groove is a continuous wave that mirrors the sound. An MP3 stores the sound as a long list of numbers, each a snapshot of the wave taken thousands of times a second.

| Music | Data |
|---|---|
| Vinyl groove | Analog: continuous signal |
| MP3 numbers | Digital: discrete values (bits) |
| Snapshots per second | Sampling rate |
| Precision of each snapshot | Resolution / bit depth |
| Converting a record to MP3 | Analog-to-digital conversion (digitisation) |

**Analog** data is continuous and physical: a thermometer's mercury level, handwriting on a paper form, a phone call over old copper lines. **Digital** data is stored as discrete values, ultimately 0s and 1s, which computers can store, copy and process without degradation.

## 2. How It Works
**Comparison:**

| | Analog | Digital |
|---|---|---|
| Representation | Continuous signal | Discrete numbers |
| Examples | Paper receipts, handwritten forms, analog gauges, film photos | Database rows, spreadsheets, sensor readings, scanned images |
| Copying | Each copy degrades | Perfect copies |
| Processing by computers | Must be converted first | Direct |
| Storage | Physical | Files, databases |
| Noise | Accumulates | Can be detected and corrected |

**Analog-to-digital conversion (ADC):**
1. **Sampling:** measure the signal at regular intervals (e.g. a temperature sensor reading every 10 seconds).
2. **Quantisation:** round each measurement to the nearest available level (e.g. 0.1 °C steps).
3. **Encoding:** store as binary numbers.

Too few samples miss changes; too coarse a resolution loses detail. In audio, the Nyquist rule says you must sample at more than twice the highest frequency you want to capture.

**Why it matters for BI:**
- **Digitisation projects:** paper invoices, delivery notes and forms must be scanned and read (OCR, optical character recognition) before analysis. OCR makes errors; validate key fields.
- **Sensor data (IoT):** physical measurements arrive digitally, but sampling rate and resolution decide what you can see (a reading every hour can miss a 10-minute fridge failure).
- **Data quality starts at capture:** manual typing of paper forms introduces typos; prefer digital capture at the source.
- **Bits and bytes:** 1 byte = 8 bits; storage sizes (KB, MB, GB, TB) shape how much data you can keep and query cheaply.

## 3. Worked Example
ShopLite still receives some supplier invoices on paper. The process to make them analysable:

1. Scan each invoice (analog paper → digital image, unstructured).
2. Run OCR to extract text.
3. Parse fields: supplier, invoice number, date, line items, totals (now structured).
4. Validate: line totals must add up to the invoice total; flag mismatches for manual review.

Validation check in Python on OCR output:

```python
invoice = {"number": "INV-2207", "total": 1240.00,
           "lines": [{"sku": "LS-01", "qty": 20, "price": 22.0},
                     {"sku": "MG-03", "qty": 200, "price": 3.0},
                     {"sku": "WT-02", "qty": 10, "price": 18.0}]}
line_sum = sum(l["qty"] * l["price"] for l in invoice["lines"])
print(line_sum, line_sum == invoice["total"])
```

Output:

```text
1220.0 False
```

The lines add to 1,220 but OCR read the total as 1,240. Probably an OCR misread ("1220" read as "1240"), so the invoice goes to a person for checking.

**Sampling example:** ShopLite's warehouse fridge for a new food-gift line logs temperature. Sampling every 60 minutes, a 20-minute warm spell between readings is invisible. Sampling every 5 minutes catches it, at 12 times the data volume: about 105,000 readings per sensor per year instead of 8,760.

## 4. Pitfalls
- **Trusting OCR blindly.** OCR misreads digits (1/7, 0/8). Validate totals and key fields.
- **Sampling too rarely.** Short events vanish between readings. Match the sampling rate to the events you care about.
- **Assuming digital means accurate.** A digital number typed by hand from paper can still be wrong. Check at source.
- **Ignoring storage growth.** Higher sampling multiplies data volume. Aggregate older data if needed.
- **Losing the original.** Keep the scanned image so disputed values can be checked.

## 5. Try It
1. A sensor samples every 15 minutes. How many readings per day? Per year?
2. Give two analog sources of data a home-goods retailer might still have.

<details><summary>Answer</summary>

1. 96 per day; 96 × 365 = 35,040 per year.
2. Paper supplier invoices, handwritten delivery notes, printed customer feedback cards, in-store paper tallies (any two).
</details>

## 6. Recall
Q: What is the difference between analog and digital data?
A: Analog data is a continuous physical signal; digital data is stored as discrete numbers (bits) that computers process directly.

Q: What are the three steps of analog-to-digital conversion?
A: Sampling, quantisation and encoding.

Q: What is OCR and why must its output be validated?
A: Optical character recognition turns images of text into digital text; it misreads characters, so key fields and totals must be checked.

Q: Why does sampling rate matter for sensor data?
A: Events shorter than the gap between samples can be missed entirely.

@@ 3 | TOPIC | Structured Data |  | MUST
# Structured Data

## 1. In Simple Words
**Analogy: a train timetable.** Every row is a train, every column is the same kind of fact (departure, platform, destination), and every cell holds one value of the expected type. You can find "all trains to Leeds after 17:00" in seconds.

| Timetable | Structured data |
|---|---|
| Columns: time, platform, destination | Fixed schema (column names and types) |
| One row per train | One row per record |
| Platform is always a number | Data types enforced |
| Train code links to a separate route table | Keys and relationships |

Structured data fits a predefined schema of rows and columns, usually in relational databases or spreadsheets. It's the easiest data to query, aggregate and join, and it's the main input to BI.

## 2. How It Works
**Key ingredients:**

| Concept | Meaning | ShopLite example |
|---|---|---|
| Table | Collection of rows about one kind of thing | `orders` |
| Row (record) | One instance | Order 100 |
| Column (field) | One attribute, one data type | `total_amount REAL` |
| Schema | The definition of tables, columns, types, constraints | `CREATE TABLE ...` |
| Primary key | Column(s) uniquely identifying a row | `orders.order_id` |
| Foreign key | Column referencing another table's key | `orders.customer_id` → `customers.customer_id` |
| Constraint | Rule the database enforces | `NOT NULL`, `UNIQUE`, `CHECK (qty > 0)` |

**Schema-on-write:** the structure is defined before data is stored; data that doesn't fit is rejected. That gives consistency and fast queries, at the cost of flexibility (adding a column needs a schema change).

**Normalisation:** splitting data into related tables so each fact is stored once (customer country lives in `customers`, not repeated on every order). Good for writing and consistency. BI models often **denormalise** again (star schemas, Phase 9) for faster, simpler analysis.

**Where structured data lives:** relational databases (MySQL, PostgreSQL, SQL Server, Oracle, SQLite), data warehouses (Snowflake, BigQuery, Redshift), spreadsheets and CSV files (structured but without enforced types).

**Strengths and limits:**

| Strengths | Limits |
|---|---|
| Easy to query with SQL | Rigid: schema changes take effort |
| Consistent types and rules | Poor fit for nested or variable data |
| Efficient joins and aggregation | Can't natively hold free text meaning, images |

## 3. Worked Example
ShopLite's `orders` and `customers` schema with constraints (SQLite):

```sql
CREATE TABLE customers (
  customer_id INTEGER PRIMARY KEY,
  signup_date TEXT NOT NULL,
  country     TEXT NOT NULL,
  segment     TEXT CHECK (segment IN ('Consumer', 'Business'))
);
CREATE TABLE orders (
  order_id     INTEGER PRIMARY KEY,
  customer_id  INTEGER NOT NULL REFERENCES customers(customer_id),
  order_date   TEXT NOT NULL,
  status       TEXT NOT NULL,
  channel      TEXT NOT NULL,
  total_amount REAL CHECK (total_amount >= 0)
);
INSERT INTO customers VALUES (1, '2026-01-05', 'UK', 'Consumer');
INSERT INTO orders VALUES (100, 1, '2026-01-10', 'delivered', 'web', 64.0);
SELECT o.order_id, c.country, o.total_amount
FROM orders o JOIN customers c ON c.customer_id = o.customer_id;
```

Result: one row, `100 | UK | 64.0`.

Now try a bad row:

```sql
INSERT INTO customers VALUES (2, '2026-01-20', 'US', 'Reseller');
```

SQLite rejects it with `CHECK constraint failed: segment IN ('Consumer', 'Business')`, because 'Reseller' isn't an allowed segment. The schema protected data quality at the moment of writing. (Note: SQLite enforces foreign keys only after `PRAGMA foreign_keys = ON;`.)

## 4. Pitfalls
- **Assuming a CSV is "clean" because it's tabular.** CSVs have no enforced types; check for text in number columns.
- **Numbers stored as text.** '100' sorts before '20' as text. Cast or fix the column type.
- **Missing keys.** Without a primary key, duplicates sneak in. Check uniqueness before analysing.
- **Forgetting SQLite's foreign key pragma.** Enable it if you rely on referential integrity.
- **Over-normalised models for BI.** Ten-table joins for every chart are slow and error-prone. Model a star schema for reporting.

## 5. Try It
1. Name the primary key and the foreign keys in ShopLite's `order_items` table.

<details><summary>Answer</summary>

`order_items` has no single-column key; its natural key is the pair (order_id, product_id). Foreign keys: `order_id` → `orders.order_id`, `product_id` → `products.product_id`.
</details>

## 6. Recall
Q: What is structured data?
A: Data organised in rows and columns under a predefined schema with consistent types, typically in relational databases.

Q: What is a foreign key?
A: A column that references the primary key of another table, linking related rows.

Q: What does schema-on-write mean?
A: The structure is defined before data is stored, and data that doesn't fit is rejected.

Q: Why might BI models denormalise data?
A: Fewer joins make reporting queries simpler and faster.

@@ 3 | TOPIC | Semistructured Data |  | MUST
# Semistructured Data

## 1. In Simple Words
**Analogy: a box of labelled index cards.** Each card has labels ("Name:", "Phone:"), but cards differ: some have an email, some list three phone numbers, some have a sub-list of children's names. There's structure (labels), but not a fixed table.

| Index cards | Semi-structured data |
|---|---|
| Labels on each card | Keys / tags describe the values |
| Some cards have extra fields | Optional, variable fields |
| A list of children on one card | Nested arrays and objects |
| No master form everyone must fill | No fixed schema up front |

Semi-structured data carries its own structure through keys or tags, but records can differ in shape and contain nested data. JSON, XML, YAML and event logs are typical examples.

## 2. How It Works
**Characteristics:**
- **Self-describing:** each value has a label (`"status": "delivered"`).
- **Flexible schema:** a new field can appear without changing a table definition.
- **Hierarchical:** objects inside objects, arrays of items.
- **Schema-on-read:** structure is interpreted when you read/query it, not enforced on write.

**Common sources in BI:** API responses, web and app event tracking, NoSQL databases (MongoDB documents), application logs, configuration files, e-commerce platform exports.

**Turning it into tables:**
1. **Extract** fields by path (e.g. `$.customer.country`).
2. **Flatten** nested objects into columns (`customer_country`).
3. **Explode** arrays into child rows (one row per order item).
4. **Handle missing keys** as NULL.

**Querying JSON in SQL engines:**

| Engine | Extract a value |
|---|---|
| SQLite | `json_extract(doc, '$.customer.country')` or `doc ->> '$.customer.country'` (3.38+) |
| PostgreSQL | `doc -> 'customer' ->> 'country'` (jsonb) |
| MySQL | `JSON_EXTRACT(doc, '$.customer.country')` or `doc ->> '$.customer.country'` |
| BigQuery / Snowflake | `JSON_VALUE(...)` / `doc:customer.country` |

Arrays are exploded with `json_each` (SQLite), `jsonb_array_elements` (PostgreSQL), `JSON_TABLE` (MySQL 8, Oracle), `UNNEST` (BigQuery) or `FLATTEN` (Snowflake).

## 3. Worked Example
ShopLite's app sends order events as JSON. Store raw events in SQLite and turn them into rows:

```sql
CREATE TABLE app_events (id INTEGER PRIMARY KEY, payload TEXT);
INSERT INTO app_events (payload) VALUES
 ('{"order_id": 201, "customer": {"id": 7, "country": "UK"},
    "items": [{"product_id": 12, "qty": 2}, {"product_id": 10, "qty": 1}]}'),
 ('{"order_id": 202, "customer": {"id": 8},
    "items": [{"product_id": 11, "qty": 1}], "coupon": "SPRING10"}');

SELECT json_extract(payload, '$.order_id')         AS order_id,
       json_extract(payload, '$.customer.country') AS country,
       json_extract(payload, '$.coupon')           AS coupon,
       json_extract(i.value, '$.product_id')       AS product_id,
       json_extract(i.value, '$.qty')              AS qty
FROM app_events, json_each(payload, '$.items') AS i;
```

Output:

```text
order_id | country | coupon   | product_id | qty
201      | UK      | None     | 12         | 2
201      | UK      | None     | 10         | 1
202      | None    | SPRING10 | 11         | 1
```

(`None` is how Python's sqlite3 shows SQL NULL.) Notice: event 202 has no country (missing key → NULL) and has a coupon field event 201 lacks. The nested `items` array became one row per item, matching the shape of `order_items`.

## 4. Pitfalls
- **Assuming every record has every key.** Missing keys become NULL; handle them in logic and counts.
- **Exploding arrays then summing order-level fields.** After exploding items, order totals repeat per item. Aggregate at the right grain.
- **Type drift.** `"qty": "2"` (text) in one event and `2` (number) in another. Cast explicitly.
- **Querying raw JSON in every report.** It's slow and fragile. Flatten into tables once in the pipeline.
- **Ignoring schema changes.** A renamed key silently produces NULLs. Monitor for sudden NULL spikes.

## 5. Try It
1. Write a SQLite query that counts events with a coupon in `app_events`.

<details><summary>Answer</summary>

`SELECT COUNT(*) FROM app_events WHERE json_extract(payload, '$.coupon') IS NOT NULL;` returns 1.
</details>

## 6. Recall
Q: What makes data semi-structured?
A: It carries its own labels (keys or tags) but has no fixed schema, so records can vary and nest.

Q: What does schema-on-read mean?
A: Structure is applied when data is read or queried, not enforced when it's written.

Q: How do you turn a nested JSON array into rows in SQLite?
A: Use the table-valued function json_each on the array path, then extract fields from each value.

Q: What happens to a missing JSON key when you extract it in SQL?
A: It returns NULL.

@@ 3 | TOPIC | Unstructured Data |  | MUST
# Unstructured Data

## 1. In Simple Words
**Analogy: a pile of handwritten letters.** They contain valuable information, complaints, compliments, ideas, but there are no labelled fields. To count "how many complain about delivery", someone has to read them and tag them.

| Letters | Unstructured data |
|---|---|
| Free-form handwriting | Text, images, audio, video |
| Reading and tagging | Processing: NLP, image recognition, transcription |
| Tally of complaint types | Structured output you can analyse |
| Hours of reading | Processing cost |

Unstructured data has no predefined model: product reviews, support emails, chat transcripts, call recordings, product photos, PDFs. It's commonly estimated to make up the large majority of company data, but it must be processed into structured features before standard BI can use it.

## 2. How It Works
**Types and how to extract structure:**

| Type | ShopLite example | Techniques | Structured output |
|---|---|---|---|
| Text | Reviews, support emails | Keyword rules, sentiment analysis, topic modelling, classification, LLM extraction | sentiment score, topic label, mentioned product |
| Images | Product photos, damage photos from customers | Image classification, object detection | damage yes/no, product category |
| Audio | Support calls | Speech-to-text, then text techniques | transcript, call reason |
| Video | Product demo videos | Frame analysis, transcription | views by segment, topics |
| Documents | PDF invoices, contracts | OCR, document parsing | invoice fields |

**Pipeline:**
1. **Collect and store** raw files (object storage such as S3, a data lake).
2. **Process** with rules or models.
3. **Store results** as structured columns linked by keys (review_id, order_id, product_id).
4. **Analyse** like any other table: sentiment by category over time.
5. **Validate** a sample by hand: models make mistakes.

**Simple vs advanced text analysis:**
- Keyword matching: fast and transparent, misses synonyms and negation ("not damaged").
- Machine-learning classifiers and large language models: better accuracy, but cost, need checking, and may raise privacy questions when sending customer text to external services.

**Storage:** data lakes or object stores hold raw files cheaply; metadata (file name, date, customer id) is structured and lives in tables.

## 3. Worked Example
ShopLite collects free-text reviews. Classify them with simple keyword rules and summarise:

```python
from collections import Counter

reviews = [
    (101, "Mug arrived broken, very disappointed"),
    (102, "Lovely wool throw, fast delivery"),
    (103, "Delivery took two weeks"),
    (104, "Sheets are soft and great quality"),
    (105, "Box was damaged and the board is cracked"),
]
rules = {"damage": ["broken", "damaged", "cracked"],
         "delivery": ["delivery", "late", "weeks"],
         "quality": ["quality", "soft", "lovely"]}

tags = []
for order_id, text in reviews:
    words = text.lower()
    found = [topic for topic, keys in rules.items() if any(k in words for k in keys)]
    tags.append((order_id, found))
    print(order_id, found)

print(Counter(t for _, f in tags for t in f))
```

Output:

```text
101 ['damage']
102 ['delivery', 'quality']
103 ['delivery']
104 ['quality']
105 ['damage']
Counter({'damage': 2, 'delivery': 2, 'quality': 2})
```

Now the review topics are structured rows (order_id, topic) that join to `orders` and `products`. Note review 102 is tagged "delivery" for "fast delivery", a *positive* mention. Keyword rules can't tell praise from complaint; adding sentiment (or a better model) fixes that. Hand-check a sample before publishing.

## 4. Pitfalls
- **Treating model output as truth.** Sentiment and topic models make errors. Validate a random sample and report accuracy.
- **Keyword rules without negation.** "Not broken" matches "broken". Add negation handling or use a model.
- **Losing the link to keys.** A review without order_id or product_id can't join to anything. Capture keys at collection.
- **Privacy.** Reviews and calls may contain personal data. Mask names, emails and phone numbers; check rules before sending to external AI services.
- **Storing only the derived labels.** Keep raw text so you can reprocess with better methods later.

## 5. Try It
1. Add a rule so "fast delivery" is not counted as a delivery problem. Describe the approach.

<details><summary>Answer</summary>

Split delivery into "delivery_positive" (fast, quick, on time) and "delivery_negative" (late, weeks, slow), checking positive phrases first; or add a simple sentiment score and only count delivery mentions with negative sentiment.
</details>

## 6. Recall
Q: What is unstructured data?
A: Data without a predefined model, such as free text, images, audio and video.

Q: How does unstructured data become usable in BI?
A: It is processed (NLP, OCR, image recognition, transcription) into structured features linked by keys.

Q: What is a weakness of keyword-based text classification?
A: It misses synonyms and context such as negation or positive mentions.

Q: Why keep the raw unstructured data after extracting labels?
A: So it can be reprocessed later with better methods and disputed labels can be checked.

@@ 2 | MODULE | Data Sources | Where BI data originates | MUST
# Data Sources

Every number on a dashboard started life in some system: a database recording orders, a website logging clicks, an app sending events, a SaaS tool in the cloud, a partner's API, or a sensor in a warehouse. Knowing how each source works tells you how fresh its data can be, how reliable it is, what it misses, and how to get it into the warehouse.

This section covers six source families:
- **Databases**: operational systems of record.
- **Web**: site analytics, logs and public web data.
- **Mobile Apps**: in-app events and app-store data.
- **Cloud**: SaaS tools and cloud storage.
- **APIs**: programmatic access to other systems.
- **IoT**: sensors and connected devices.

For ShopLite, `orders`, `order_items`, `customers` and `products` come from the shop's database; `marketing_spend` comes from ad platforms via APIs; web and app behaviour come from tracking tools.

**Shared analogy: rivers feeding a lake.** Each river has its own speed, clarity and seasonal flow. The lake (warehouse) is only as good as the rivers you connect and how well you filter what flows in.

@@ 3 | TOPIC | Databases |  | MUST
# Databases

## 1. In Simple Words
**Analogy: a shop's till and its accounts ledger.** The till records each sale instantly and must never lose one (operational). At month end, an accountant copies totals into a ledger designed for reviewing the whole year (analytical). Same sales, two purposes, two designs.

| Shop | Databases |
|---|---|
| Till recording each sale | OLTP database (operational) |
| Accountant's yearly ledger | OLAP / data warehouse (analytical) |
| Copying totals at month end | ETL / ELT pipeline |
| "Never lose a sale" | Transactions, ACID guarantees |

A database is an organised store of data managed by software (a DBMS) that lets applications and people insert, update and query it safely. For BI, operational databases are usually the most important source.

## 2. How It Works
**OLTP vs OLAP:**

| | OLTP (operational) | OLAP (analytical) |
|---|---|---|
| Purpose | Run the business: take orders, update stock | Analyse the business |
| Queries | Many small reads/writes of single rows | Few large scans and aggregations |
| Design | Normalised tables | Denormalised star schemas, columnar storage |
| Data | Current state | History |
| Examples | MySQL, PostgreSQL, SQL Server, Oracle | Snowflake, BigQuery, Redshift, Synapse, ClickHouse |

**Database families:**

| Family | Model | Examples | BI relevance |
|---|---|---|---|
| Relational (SQL) | Tables, keys, SQL | PostgreSQL, MySQL, SQL Server, Oracle | Main BI source |
| Document | JSON documents | MongoDB, Couchbase | Semi-structured; flatten for BI |
| Key-value | Key → value | Redis, DynamoDB | Caches, sessions; rarely analysed directly |
| Wide-column | Column families | Cassandra, HBase | High-volume events |
| Graph | Nodes and edges | Neo4j | Relationships, recommendations |
| Columnar warehouse | Column storage for analytics | Snowflake, BigQuery | Where BI queries usually run |

**ACID** (for transactions): Atomicity (all or nothing), Consistency (rules hold), Isolation (concurrent transactions don't interfere), Durability (committed data survives crashes).

**Getting data out for BI:**
- **Full extract:** copy whole tables (simple; fine for small tables).
- **Incremental extract:** copy only rows changed since the last run, using an `updated_at` column.
- **Change data capture (CDC):** read the database's transaction log to stream every insert, update and delete (e.g. Debezium).
- **Read replica:** a copy of the database for heavy queries, so the live system isn't slowed.

## 3. Worked Example
ShopLite's nightly incremental load: copy only orders created or changed since the last successful run. The source `orders` table would need an `updated_at` column (an addition to the core schema for this example).

```sql
CREATE TABLE src_orders (order_id INTEGER PRIMARY KEY, status TEXT,
                         total_amount REAL, updated_at TEXT);
CREATE TABLE wh_orders  (order_id INTEGER PRIMARY KEY, status TEXT,
                         total_amount REAL, updated_at TEXT);
CREATE TABLE load_log   (last_loaded_at TEXT);

INSERT INTO wh_orders VALUES (100, 'paid', 64.0, '2026-03-01 10:00');
INSERT INTO load_log VALUES ('2026-03-01 23:00');
INSERT INTO src_orders VALUES
 (100, 'delivered', 64.0, '2026-03-02 09:00'),   -- changed
 (101, 'paid',      30.0, '2026-03-02 11:30'),   -- new
 (102, 'paid',      45.0, '2026-02-28 08:00');   -- old, unchanged

INSERT INTO wh_orders (order_id, status, total_amount, updated_at)
SELECT order_id, status, total_amount, updated_at
FROM src_orders
WHERE updated_at > (SELECT MAX(last_loaded_at) FROM load_log)
ON CONFLICT(order_id) DO UPDATE SET
  status = excluded.status,
  total_amount = excluded.total_amount,
  updated_at = excluded.updated_at;

SELECT * FROM wh_orders ORDER BY order_id;
```

Output:

```text
order_id | status    | total_amount | updated_at
100      | delivered | 64.0         | 2026-03-02 09:00
101      | paid      | 30.0         | 2026-03-02 11:30
```

Order 100 was updated, 101 inserted, and 102 skipped because it hasn't changed since the last load (in a real first load it would already be in the warehouse). This "upsert" pattern (`INSERT ... ON CONFLICT DO UPDATE`) works in SQLite 3.24+ and PostgreSQL; MySQL uses `ON DUPLICATE KEY UPDATE`.

## 4. Pitfalls
- **Running heavy analytics on the production database.** It slows customers' checkouts. Use a replica or warehouse.
- **Incremental loads that miss deletes.** `updated_at` doesn't show deleted rows. Use soft-delete flags or CDC.
- **Trusting `updated_at` blindly.** Some code paths forget to update it. Reconcile counts periodically with a full compare.
- **Timezones.** Source timestamps in local time and warehouse in UTC break incremental filters. Standardise on UTC.
- **Ignoring history.** Operational tables overwrite status. Keep snapshots or change history in the warehouse if you need "status as of" analysis.

## 5. Try It
1. Classify as OLTP or OLAP: (a) adding an item to a basket, (b) monthly revenue by category for 3 years, (c) updating stock after a sale.

<details><summary>Answer</summary>

(a) OLTP, (b) OLAP, (c) OLTP.
</details>

## 6. Recall
Q: What is the difference between OLTP and OLAP?
A: OLTP systems handle many small transactions to run the business; OLAP systems handle large analytical queries over history.

Q: What does ACID stand for?
A: Atomicity, Consistency, Isolation, Durability.

Q: What is an incremental extract?
A: Copying only rows that are new or changed since the last load, often using an updated_at column.

Q: What is change data capture?
A: Reading a database's transaction log to capture every insert, update and delete as it happens.

@@ 3 | TOPIC | Web |  | MUST
# Web

## 1. In Simple Words
**Analogy: a shop with a doorman who keeps a notebook.** The doorman notes who came in, which aisles they visited, how long they stayed and whether they bought. The shop's website does the same, automatically, for every visitor.

| Shop doorman | Web data |
|---|---|
| Notebook of visits | Web analytics / server logs |
| Which aisles | Pages viewed, events |
| Where they came from (the bus, a flyer) | Traffic source, referrer, UTM tags |
| Bought or left | Conversion |
| Recognising regulars | Cookies, logged-in user IDs |

Web data covers everything collected from websites: visitor behaviour from analytics tools, server logs, form submissions, and public data gathered from other sites.

## 2. How It Works
**Main web data sources:**

| Source | How it's collected | Examples |
|---|---|---|
| Web analytics | JavaScript tag sends events from the browser | Google Analytics 4, Adobe Analytics, Matomo |
| Server logs | Web server records each request | Nginx/Apache access logs, CDN logs |
| Product analytics | Event tracking of user actions | Amplitude, Mixpanel, Segment |
| Forms and CRM | Submissions stored in a database | Newsletter sign-ups, contact forms |
| Web scraping | Programs read public web pages | Competitor prices, product listings |

**Key concepts:**
- **Session:** a group of interactions by one visitor within a time window (often ended by 30 minutes of inactivity).
- **Event:** a single action (page_view, add_to_cart, purchase), with parameters.
- **UTM parameters:** tags on links like `?utm_source=newsletter&utm_medium=email&utm_campaign=spring` that record where traffic came from.
- **Cookies and identifiers:** first-party cookies identify a browser; a login ID identifies a person across devices.

**Limits of web data:**
- **Consent and privacy:** in the EU/UK, GDPR and ePrivacy rules require consent for most non-essential tracking cookies; users who decline aren't tracked, so analytics undercount. Rules differ by country (verify current regulations).
- **Ad blockers and browser privacy features** block some tracking.
- **Analytics vs database mismatches:** analytics "purchases" rarely equal database orders exactly. The database is the source of truth for revenue.

**Web scraping:** check the site's terms of service and robots.txt, respect rate limits, avoid personal data, and prefer an official API when available. Legality varies by country and use (verify locally).

## 3. Worked Example
ShopLite's web server logs, parsed to find the conversion funnel by traffic source. A simplified log extract (already parsed into fields):

```python
from collections import defaultdict
from urllib.parse import urlparse, parse_qs

hits = [
    ("s1", "/?utm_source=google&utm_medium=cpc", "page_view"),
    ("s1", "/product/12", "add_to_cart"),
    ("s1", "/checkout/done", "purchase"),
    ("s2", "/?utm_source=newsletter&utm_medium=email", "page_view"),
    ("s2", "/product/10", "add_to_cart"),
    ("s3", "/?utm_source=google&utm_medium=cpc", "page_view"),
    ("s4", "/", "page_view"),
]

source, funnel = {}, defaultdict(lambda: defaultdict(set))
for session, url, event in hits:
    if session not in source:   # first hit decides the source
        qs = parse_qs(urlparse(url).query)
        source[session] = qs.get("utm_source", ["direct"])[0]
    funnel[source[session]][event].add(session)

for src, steps in sorted(funnel.items()):
    print(src, {e: len(s) for e, s in steps.items()})
```

Output:

```text
direct {'page_view': 1}
google {'page_view': 2, 'add_to_cart': 1, 'purchase': 1}
newsletter {'page_view': 1, 'add_to_cart': 1}
```

Google brought 2 sessions with 1 purchase (50% session conversion); the newsletter session added to cart but didn't buy. At real scale you'd compare these purchase counts against `orders` in the database: if analytics shows 900 purchases and the database 1,000, about 10% of buyers weren't tracked (consent declined, blockers).

## 4. Pitfalls
- **Using analytics as the revenue source.** Tracking is incomplete. Use the orders database for revenue; use analytics for behaviour.
- **Inconsistent UTM tags.** "Newsletter", "newsletter" and "email-news" split one source three ways. Publish a tagging convention.
- **Ignoring consent effects.** Opt-out rates vary by country and over time, distorting trends. Note consent changes on charts.
- **Counting bots as visitors.** Filter known bots and suspicious traffic in logs.
- **Scraping without checking rules.** Read terms and robots.txt, throttle requests, avoid personal data.

## 5. Try It
1. What UTM tags would you put on a link in ShopLite's spring Instagram post?

<details><summary>Answer</summary>

Something like `?utm_source=instagram&utm_medium=social&utm_campaign=spring_2026`, following the agreed lowercase convention.
</details>

## 6. Recall
Q: What are UTM parameters?
A: Tags added to links (source, medium, campaign) that record where web traffic came from.

Q: Why don't analytics purchases match database orders?
A: Consent refusals, ad blockers and tracking gaps mean analytics misses some buyers; the database is the source of truth.

Q: What is a web session?
A: A group of one visitor's interactions within a time window, often ended after 30 minutes of inactivity.

Q: What should you check before scraping a website?
A: Its terms of service and robots.txt, rate limits, personal-data issues and whether an official API exists.

@@ 3 | TOPIC | Mobile Apps |  | MUST
# Mobile Apps

## 1. In Simple Words
**Analogy: a fitness band.** It records your activity all day, even offline, and syncs to your phone when it reconnects. Some readings arrive late, in a burst, and occasionally twice.

| Fitness band | Mobile app data |
|---|---|
| Records activity | App logs events (screen views, taps, purchases) |
| Works offline, syncs later | Events queued and sent in batches |
| Readings arrive late | Late-arriving data |
| Duplicate sync | Duplicate events |
| Band ID | Device ID / user ID |

Mobile app data comes from events your app sends (via an analytics SDK), from the app's back-end database, and from app stores. It's rich behavioural data, but it arrives with delays, duplicates and privacy restrictions.

## 2. How It Works
**Sources:**

| Source | Data | Examples |
|---|---|---|
| Analytics SDK in the app | Screen views, taps, custom events, sessions, device info | Firebase/Google Analytics, Amplitude, Mixpanel |
| App back-end | Orders, accounts (same as web: the database) | Shop database |
| App stores | Downloads, ratings, reviews, crashes, revenue from in-app purchases | App Store Connect, Google Play Console |
| Attribution tools | Which ad led to an install | AppsFlyer, Adjust, Branch |
| Crash and performance | Crashes, slow screens | Crashlytics, Sentry |

**Typical app event payload (JSON):**
`{"event": "add_to_cart", "user_id": 7, "device_id": "a1b2", "ts": "2026-03-05T18:22:10Z", "app_version": "4.2", "os": "iOS", "product_id": 12}`

**Mobile-specific challenges:**
- **Offline and batching:** events are queued and sent later, so yesterday's numbers keep changing for a few days.
- **Device clock errors:** phone time can be wrong; prefer server-received timestamps for ordering, keep both.
- **Duplicates:** retries can send the same event twice; deduplicate on an event ID.
- **App versions:** behaviour and tracking differ by version; always include `app_version`.
- **Privacy rules:** Apple's App Tracking Transparency requires opt-in for cross-app tracking (identifier for advertisers); Android has its own controls. This limits ad attribution (verify current platform policies).

**Key app metrics:** installs, daily/monthly active users (DAU/MAU), DAU/MAU ratio (stickiness), retention day 1 / day 7 / day 30, crash-free sessions, in-app conversion rate.

## 3. Worked Example
ShopLite's app events land in a table. Deduplicate them and compute daily active users by app version (SQLite):

```sql
CREATE TABLE app_raw (event_id TEXT, user_id INTEGER, event TEXT,
                      event_date TEXT, app_version TEXT);
INSERT INTO app_raw VALUES
 ('e1', 7, 'open',        '2026-03-05', '4.1'),
 ('e2', 7, 'add_to_cart', '2026-03-05', '4.1'),
 ('e2', 7, 'add_to_cart', '2026-03-05', '4.1'),   -- duplicate retry
 ('e3', 8, 'open',        '2026-03-05', '4.2'),
 ('e4', 9, 'open',        '2026-03-05', '4.2'),
 ('e5', 9, 'purchase',    '2026-03-05', '4.2');

WITH dedup AS (
  SELECT DISTINCT event_id, user_id, event, event_date, app_version
  FROM app_raw
)
SELECT app_version,
       COUNT(DISTINCT user_id) AS dau,
       COUNT(*) AS events,
       SUM(event = 'purchase') AS purchases
FROM dedup
GROUP BY app_version;
```

Output:

```text
app_version | dau | events | purchases
4.1         | 1   | 2      | 0
4.2         | 2   | 3      | 1
```

Without deduplication, version 4.1 would show 3 events. `SUM(event = 'purchase')` works in SQLite and MySQL because a comparison returns 1 or 0; in PostgreSQL use `COUNT(*) FILTER (WHERE event = 'purchase')`.

Retention example: of 1,000 users who installed on 1 March, 380 opened the app on 2 March (day-1 retention 38%) and 150 on 8 March (day-7 retention 15%).

## 4. Pitfalls
- **Reporting yesterday's app numbers as final.** Late events keep arriving. Use a settling window (e.g. 3 days) or label recent days as provisional.
- **No deduplication.** Retries double-count. Deduplicate on event ID.
- **Trusting device timestamps.** Phone clocks drift. Keep server-received time.
- **Mixing app versions.** A tracking bug in one version looks like a behaviour change. Segment by version.
- **Counting devices as people.** One person with a phone and a tablet is two devices. Use logged-in user IDs where possible.

## 5. Try It
1. MAU = 20,000 and average DAU = 5,000. Compute stickiness and explain it.

<details><summary>Answer</summary>

DAU/MAU = 25%: on an average day, a quarter of the month's active users open the app (roughly 7–8 days a month per user).
</details>

## 6. Recall
Q: Why does mobile app data for recent days keep changing?
A: Events are queued offline and sent later in batches, so they arrive late.

Q: How do you handle duplicate app events?
A: Deduplicate on a unique event ID.

Q: What is the DAU/MAU ratio?
A: Daily active users divided by monthly active users, a measure of how often users return (stickiness).

Q: Why include app_version in every event?
A: Behaviour and tracking differ by version; segmenting by version separates real changes from tracking bugs.

@@ 3 | TOPIC | Cloud |  | MUST
# Cloud

## 1. In Simple Words
**Analogy: renting a fully equipped flat vs building a house.** Building a house (on-premises servers) means buying land, materials and doing all repairs yourself. Renting a serviced flat (cloud) means you move in, pay monthly for what you use, and the landlord fixes the boiler.

| Housing | Cloud |
|---|---|
| Building your own house | On-premises servers |
| Renting an empty flat | IaaS (virtual machines) |
| Serviced flat, furniture included | PaaS (managed databases, warehouses) |
| Hotel room, everything done for you | SaaS (ready-made apps like Shopify, Salesforce) |
| Paying per night | Pay-as-you-go billing |

For BI, "cloud" means two things: cloud **data sources** (SaaS apps where business data lives) and cloud **platforms** where you store and analyse data (warehouses, lakes, object storage).

## 2. How It Works
**Service models:**

| Model | You manage | Provider manages | Examples |
|---|---|---|---|
| IaaS | OS, software, data | Hardware, network | AWS EC2, Azure VMs, Google Compute Engine |
| PaaS | Data, configuration | Servers, OS, database software | AWS RDS, Azure SQL Database, Cloud SQL |
| SaaS | Your data and settings | Everything else | Shopify, Salesforce, HubSpot, Google Ads, Stripe |

**Cloud as a source (SaaS):** much of ShopLite's data lives in SaaS tools: the e-commerce platform, payments (Stripe), email marketing, ad platforms, support desk. You get data out through their APIs, built-in exports or managed connectors (Fivetran, Airbyte, Stitch).

**Cloud as a platform for BI:**

| Component | Purpose | Examples |
|---|---|---|
| Object storage | Cheap storage for files (raw data lake) | Amazon S3, Azure Blob/ADLS, Google Cloud Storage |
| Cloud data warehouse | Fast SQL analytics on large data | Snowflake, BigQuery, Redshift, Azure Synapse / Fabric |
| Lakehouse | Warehouse-style SQL on files in a lake | Databricks, Microsoft Fabric |
| Managed pipelines | Move and transform data | Fivetran, Airbyte Cloud, AWS Glue, Azure Data Factory |
| Cloud BI | Dashboards as a service | Power BI Service, Tableau Cloud, Looker |

**Why companies move BI to the cloud:** scale up and down on demand, no hardware purchase, managed backups and updates, separation of storage and compute (pay for queries only when they run).

**Watch-outs:**
- **Cost control:** pay-per-query warehouses can surprise you with big bills from careless queries. Select only needed columns and filter partitions.
- **Data residency:** some laws or contracts require data to stay in a region (e.g. EU). Choose cloud regions accordingly.
- **Security:** misconfigured storage buckets are a common cause of data leaks. Use least-privilege access.

## 3. Worked Example
ShopLite's cloud BI architecture:

```text
Shopify (SaaS) ─┐
Stripe (SaaS) ──┤  Fivetran (managed connector)
Google Ads API ─┼──────────────────────────────▶ BigQuery (warehouse)
Meta Ads API ───┤                                    │  dbt models
App events ─────┘  → Cloud Storage (raw JSON) ───────┤
                                                     ▼
                                              Power BI / Looker dashboards
```

Cost reasoning for a pay-per-data-scanned warehouse (pricing models vary; verify current prices). Suppose the `orders` table holds 50 GB across 10 columns of similar size, and a query needs 3 columns for one month of a table partitioned by month over 5 years:

- `SELECT *` over all data scans about **50 GB**.
- Selecting 3 of 10 columns scans about **15 GB** (columnar storage reads only those columns).
- Filtering to one month's partition out of 60 scans about 15 / 60 = **0.25 GB**.

The same business question costs about 200 times less with careful SQL. That's why "don't `SELECT *`" matters even more in the cloud.

## 4. Pitfalls
- **`SELECT *` on pay-per-scan warehouses.** Costs scale with data read. Select columns and filter partitions.
- **Assuming SaaS exports are complete.** Some fields or history aren't available via API. Check before promising a report.
- **Ignoring API and connector limits.** Connectors sync on schedules and may lag. Know the freshness of each source.
- **Public storage buckets.** Lock down access; audit permissions.
- **Ignoring data residency.** Check where data must be stored before choosing a region.

## 5. Try It
1. Classify as IaaS, PaaS or SaaS: (a) Stripe, (b) a managed PostgreSQL service, (c) a virtual machine you install software on.

<details><summary>Answer</summary>

(a) SaaS, (b) PaaS, (c) IaaS.
</details>

## 6. Recall
Q: What are the three cloud service models?
A: IaaS (infrastructure), PaaS (platform) and SaaS (software as a service).

Q: Why is SELECT * expensive in a pay-per-scan cloud warehouse?
A: Cost depends on data scanned; reading every column of every partition scans far more than needed.

Q: What is object storage used for in cloud BI?
A: Cheap storage of raw files, forming a data lake that feeds the warehouse.

Q: What is data residency?
A: A requirement that data be stored and processed in a particular geographic region.

@@ 3 | TOPIC | APIs |  | MUST
# APIs

## 1. In Simple Words
**Analogy: a restaurant waiter.** You don't walk into the kitchen. You read the menu, give your order to the waiter in a set format, and the waiter brings back exactly what you asked for. If you order too fast, the waiter asks you to slow down.

| Restaurant | API |
|---|---|
| Menu | API documentation (endpoints, parameters) |
| Your order | Request (URL, method, parameters) |
| Waiter | The API |
| Kitchen | The provider's internal system |
| Dish | Response (usually JSON) |
| Membership card | API key / token (authentication) |
| "Please slow down" | Rate limit (HTTP 429) |

An API (Application Programming Interface) is a defined way for one program to request data or actions from another. For BI, APIs are how you pull data out of SaaS tools, ad platforms and partners.

## 2. How It Works
**REST API basics** (the most common style):

| Part | Example |
|---|---|
| Base URL | `https://api.example.com/v1` |
| Endpoint | `/orders` |
| Method | `GET` (read), `POST` (create), `PUT/PATCH` (update), `DELETE` |
| Query parameters | `?since=2026-03-01&limit=100` |
| Headers | `Authorization: Bearer <token>` |
| Response | JSON body + HTTP status code |

**Status codes to know:** 200 OK, 201 Created, 400 Bad Request, 401 Unauthorized, 403 Forbidden, 404 Not Found, 429 Too Many Requests, 500/503 server errors.

**Authentication:** API keys, OAuth 2.0 tokens (common for Google, Meta, Salesforce), basic auth. Keep secrets out of code and dashboards: use environment variables or a secrets manager.

**Pagination:** large results come in pages. Styles: page number (`?page=2`), offset/limit, or cursor (`?cursor=abc123` returned in each response). Loop until there's no next page.

**Rate limits:** maximum requests per time window. Respect them, and retry with **exponential backoff** (wait 1 s, 2 s, 4 s...) on 429 or 5xx errors.

**Incremental pulls:** request only records updated since the last run (`updated_since=`), like incremental database extracts.

**Other API styles:** GraphQL (ask for exactly the fields you want in one query), SOAP (older, XML-based), webhooks (the provider pushes events to you when something happens), bulk/export APIs (large asynchronous downloads).

## 3. Worked Example
Pull ShopLite's daily ad spend from an ad platform API with cursor pagination. To keep it runnable offline, a fake `get_page` stands in for the HTTP call; the loop is the real pattern.

```python
import time

FAKE_API = {
    None: {"data": [{"date": "2026-03-01", "channel": "web", "spend": 300.0},
                    {"date": "2026-03-01", "channel": "app", "spend": 150.0}],
           "next_cursor": "p2"},
    "p2": {"data": [{"date": "2026-03-02", "channel": "web", "spend": 280.0}],
           "next_cursor": None},
}

def get_page(cursor):
    # Real code: requests.get(URL, params={"cursor": cursor},
    #   headers={"Authorization": f"Bearer {token}"}, timeout=30)
    return 200, FAKE_API[cursor]

def fetch_all(max_retries=5):
    rows, cursor = [], None
    while True:
        for attempt in range(max_retries):
            status, body = get_page(cursor)
            if status == 200:
                break
            if status in (429, 500, 503):
                time.sleep(2 ** attempt)          # exponential backoff
            else:
                raise RuntimeError(f"HTTP {status}")
        rows.extend(body["data"])
        cursor = body["next_cursor"]
        if cursor is None:
            return rows

rows = fetch_all()
print(len(rows), sum(r["spend"] for r in rows))
```

Output:

```text
3 730.0
```

The three rows map directly onto ShopLite's `marketing_spend(date, channel, spend)` table. In production you would also store the last date loaded, re-pull the last few days (ad platforms revise recent spend), and upsert into the table.

## 4. Pitfalls
- **Hard-coding API keys.** Keys in scripts end up in Git. Use environment variables or a secrets manager.
- **Ignoring pagination.** You silently get only the first page. Loop until no next page.
- **No retry or backoff.** One 429 crashes the job. Retry with exponential backoff.
- **Assuming past data never changes.** Ad platforms revise recent days. Re-pull a trailing window.
- **Not checking API versions.** Providers deprecate versions. Track deprecation notices (verify current version of each API you use).

## 5. Try It
1. An API returns 100 records per page and you need 2,350 records. How many requests at minimum?
2. What HTTP status tells you to slow down?

<details><summary>Answer</summary>

1. 24 (23 full pages plus one with 50 records).
2. 429 Too Many Requests.
</details>

## 6. Recall
Q: What is an API?
A: A defined interface that lets one program request data or actions from another.

Q: What is pagination in an API?
A: Splitting large results into pages that you fetch one after another, using page numbers, offsets or cursors.

Q: What is exponential backoff?
A: Retrying a failed request after increasingly long waits, such as 1, 2, 4, 8 seconds.

Q: Where should API keys be stored?
A: In environment variables or a secrets manager, never in code or dashboards.

@@ 3 | TOPIC | IoT |  | MUST
# IoT

## 1. In Simple Words
**Analogy: a nervous system.** Nerve endings all over the body constantly send tiny signals (heat, pressure, pain) to the brain, which notices patterns and reacts. Most signals are boring; a few demand instant action.

| Nervous system | IoT |
|---|---|
| Nerve endings | Sensors and devices |
| Constant tiny signals | High-frequency readings (telemetry) |
| Spinal reflexes | Edge processing near the device |
| Brain | Cloud platform and analytics |
| Pulling your hand from heat | Real-time alert and action |

The Internet of Things (IoT) means physical devices with sensors that send data over a network: temperature sensors, GPS trackers, smart shelves, barcode scanners, machines on a production line. IoT data is high-volume time-series data, often needing real-time handling.

## 2. How It Works
**Typical IoT data flow:**

1. **Devices/sensors** measure (temperature, location, weight, vibration).
2. **Gateway or edge** collects readings, filters or aggregates locally.
3. **Messaging** sends data using lightweight protocols such as **MQTT** or HTTPS.
4. **Ingestion platform** receives streams (AWS IoT Core, Azure IoT Hub, Kafka).
5. **Storage:** time-series databases (InfluxDB, TimescaleDB) or a data lake.
6. **Analytics:** real-time alerts, dashboards, aggregated history in the warehouse.

**Characteristics of IoT data:**

| Trait | Implication for BI |
|---|---|
| High volume and frequency | Aggregate (per minute/hour) before loading to the warehouse |
| Time-series | Analyse by time windows; rolling averages |
| Noisy, missing readings | Smooth, interpolate, flag gaps |
| Out-of-order arrival | Use event time, not arrival time |
| Device metadata | Join readings to a device table (location, type) |

**Retail and logistics IoT uses relevant to ShopLite:**
- Warehouse temperature and humidity (protect wool, linen, wood products).
- GPS on delivery vans (estimated arrival, route efficiency).
- Barcode/RFID scans at each fulfilment step (picking times, bottlenecks).
- Smart shelves or weight sensors (stock levels).

**Edge vs cloud:** processing at the edge reduces bandwidth and gives faster reactions; sending raw data to the cloud keeps full detail for later analysis. Many systems do both.

## 3. Worked Example
ShopLite's warehouse humidity sensor reports every minute. Wool and wood should stay below 60% relative humidity. Aggregate readings into 5-minute windows and flag windows above the threshold (SQLite):

```sql
CREATE TABLE sensor_readings (device_id TEXT, ts TEXT, humidity REAL);
INSERT INTO sensor_readings VALUES
 ('wh1-zoneA', '2026-03-05 10:00', 55.0), ('wh1-zoneA', '2026-03-05 10:01', 56.0),
 ('wh1-zoneA', '2026-03-05 10:02', 57.5), ('wh1-zoneA', '2026-03-05 10:03', 58.0),
 ('wh1-zoneA', '2026-03-05 10:04', 59.0), ('wh1-zoneA', '2026-03-05 10:05', 61.0),
 ('wh1-zoneA', '2026-03-05 10:06', 62.5), ('wh1-zoneA', '2026-03-05 10:07', 63.0),
 ('wh1-zoneA', '2026-03-05 10:09', 60.5);   -- 10:08 missing

SELECT device_id,
       strftime('%H:', ts) ||
         printf('%02d', (CAST(strftime('%M', ts) AS INTEGER) / 5) * 5) AS window_start,
       COUNT(*)                AS readings,
       ROUND(AVG(humidity), 1) AS avg_humidity,
       MAX(humidity)           AS max_humidity,
       CASE WHEN AVG(humidity) > 60 THEN 'ALERT' ELSE 'ok' END AS status
FROM sensor_readings
GROUP BY device_id, window_start
ORDER BY window_start;
```

Output:

```text
device_id | window_start | readings | avg_humidity | max_humidity | status
wh1-zoneA | 10:00        | 5        | 57.1         | 59.0         | ok
wh1-zoneA | 10:05        | 4        | 61.8         | 63.0         | ALERT
```

Nine readings became two rows. The second window shows only 4 readings instead of 5, a gap worth flagging (sensor or network issue). The dashboard stores 5-minute aggregates; raw minute data stays in cheap storage for investigations.

## 4. Pitfalls
- **Loading every raw reading into BI dashboards.** Billions of rows make them slow. Aggregate to the needed grain.
- **Ignoring missing readings.** A silent sensor looks like "no problem". Track readings per window and alert on gaps.
- **Using arrival time instead of event time.** Delayed messages distort windows. Window on the device timestamp.
- **Alerting on single noisy readings.** One spike may be noise. Alert on window averages or several consecutive breaches.
- **Forgetting device metadata.** A reading is useless without knowing where the device is. Maintain a device table.

## 5. Try It
1. A sensor sends one reading per second. How many rows per day? If aggregated to one-minute averages, how many?

<details><summary>Answer</summary>

86,400 per day raw; 1,440 per day as minute averages (60 times fewer).
</details>

## 6. Recall
Q: What is IoT data?
A: Readings from networked physical devices and sensors, usually high-frequency time-series data.

Q: What is MQTT?
A: A lightweight messaging protocol commonly used to send IoT sensor data.

Q: Why aggregate IoT data before loading it into BI?
A: Raw readings are huge in volume; aggregates at the needed grain keep dashboards fast and storage cheap.

Q: Why window IoT data on event time rather than arrival time?
A: Messages can arrive late or out of order; event time reflects when the measurement actually happened.

@@ 2 | MODULE | Data Formats | Common file and exchange formats | MUST
# Data Formats

Data moves between systems in files and messages, and each format has its own strengths, quirks and traps. A BI analyst receives Excel files from finance, CSV exports from SaaS tools, JSON from APIs, XML from older enterprise systems and partners, and Parquet files from the data lake. Opening each one correctly, without losing leading zeros, mangling dates or breaking accents, is a basic professional skill.

This section covers:
- **Excel**: the business world's universal tool, powerful and error-prone.
- **CSV**: the simplest tabular exchange format, with hidden pitfalls.
- **JSON**: the language of web APIs; nested and flexible.
- **XML**: tag-based, verbose, still common in enterprise and finance.
- **Other formats**: Parquet, Avro, ORC, TSV, fixed-width, database dumps and more.

For each, you'll learn when it's used, how to read it reliably, and the classic mistakes.

**Shared analogy: shipping containers.** Goods (data) travel in different containers: a cardboard box (CSV), a filing cabinet with drawers (Excel), a set of nested boxes with labels (JSON, XML), a vacuum-packed crate (Parquet). Choose the container for the journey, and know how to unpack each one without breaking what's inside.

@@ 3 | TOPIC | Excel |  | MUST
# Excel

## 1. In Simple Words
**Analogy: a Swiss Army knife.** It does almost everything (calculations, charts, data entry, small databases), it's in everyone's pocket, and it's perfect for quick jobs. But you wouldn't build a house with it.

| Swiss Army knife | Excel |
|---|---|
| Many tools in one | Formulas, pivots, charts, Power Query |
| Everyone has one | Universal in business |
| Great for quick fixes | Ad-hoc analysis, quick checks |
| Wrong tool for big jobs | Poor for large data, version control, automation |

Excel (`.xlsx`) is a spreadsheet application and file format. For a BI analyst it's both a **data source** (finance budgets, manual mappings) and a **tool** for quick analysis, reconciliation and sharing small outputs.

## 2. How It Works
**File facts:**
- `.xlsx` is a zipped set of XML files (since Excel 2007). `.xls` is the older binary format; `.xlsm` contains macros; `.csv` is plain text.
- One workbook holds many **sheets**; each sheet up to 1,048,576 rows × 16,384 columns.
- Cells store values *and* formatting; dates are stored as serial numbers (days since 1900 on Windows by default), shown as dates through formatting.

**Core skills for BI analysts:**

| Skill | Use |
|---|---|
| `XLOOKUP` / `VLOOKUP` / `INDEX-MATCH` | Bring values from one table into another (like a SQL join) |
| `SUMIFS`, `COUNTIFS`, `AVERAGEIFS` | Conditional aggregation (like `GROUP BY` with `WHERE`) |
| Pivot tables | Summarise by rows/columns; quick exploration |
| Tables (Ctrl+T) | Structured ranges that grow automatically, named columns |
| Power Query | Repeatable import and cleaning steps (also in Power BI) |
| Data validation | Drop-down lists to stop typos in input sheets |
| Conditional formatting | Highlight outliers, thresholds |

**Excel ↔ SQL equivalents:**

| Excel | SQL |
|---|---|
| Filter | `WHERE` |
| `SUMIFS(amount, channel, "web")` | `SUM(amount) ... WHERE channel = 'web'` |
| Pivot table by channel | `GROUP BY channel` |
| `XLOOKUP` | `LEFT JOIN` |
| Remove duplicates | `SELECT DISTINCT` |

**Reading Excel into analysis tools:** pandas `read_excel` (needs `openpyxl`), Power BI and Tableau connect natively, Power Query in Excel. Always specify the sheet and header row, and read identifier columns as text.

## 3. Worked Example
Finance sends ShopLite's monthly budget as `budget.xlsx`:

| | A | B | C |
|---|---|---|---|
| 1 | month | channel | budget_revenue |
| 2 | 2026-03 | web | 80000 |
| 3 | 2026-03 | app | 32000 |

You build a budget-vs-actual sheet. Actuals (delivered revenue) are pasted from a SQL query into a sheet `actuals` with columns month, channel, revenue (84,000 web, 30,000 app).

Formulas on the budget sheet:
- D2 (actual): `=SUMIFS(actuals!C:C, actuals!A:A, A2, actuals!B:B, B2)` → 84,000
- E2 (variance): `=D2-C2` → 4,000
- F2 (variance %): `=E2/C2` → 5.0%
- Row 3 gives actual 30,000, variance −2,000, −6.25%.

The same logic in SQL, once the budget is loaded into a table:

```sql
CREATE TABLE budget (month TEXT, channel TEXT, budget_revenue REAL);
INSERT INTO budget VALUES ('2026-03', 'web', 80000), ('2026-03', 'app', 32000);
CREATE TABLE actuals (month TEXT, channel TEXT, revenue REAL);
INSERT INTO actuals VALUES ('2026-03', 'web', 84000), ('2026-03', 'app', 30000);

SELECT b.month, b.channel, b.budget_revenue, a.revenue,
       a.revenue - b.budget_revenue AS variance,
       ROUND(100.0 * (a.revenue - b.budget_revenue) / b.budget_revenue, 2) AS variance_pct
FROM budget b
LEFT JOIN actuals a ON a.month = b.month AND a.channel = b.channel;
```

Output:

```text
month   | channel | budget_revenue | revenue | variance | variance_pct
2026-03 | web     | 80000.0        | 84000.0 | 4000.0   | 5.0
2026-03 | app     | 32000.0        | 30000.0 | -2000.0  | -6.25
```

Excel is fine for this two-row check. When the budget has 5,000 rows across months, products and countries, load it into the warehouse and do it in SQL.

## 4. Pitfalls
- **Auto-conversion of values.** Excel turns "1-3" into a date and drops leading zeros from codes like "00123". Import as text, or use Power Query with explicit types.
- **Merged cells and multi-row headers.** They break imports. Keep source sheets as clean tables: one header row, one value per cell.
- **Hard-coded numbers in formulas.** `=B2*1.2` hides an assumption. Put assumptions in labelled cells.
- **Manual copy-paste pipelines.** Error-prone and unrepeatable. Use Power Query or move the process to SQL.
- **Version chaos.** "budget_final_v3_REAL.xlsx". Use one shared location with version history.

## 5. Try It
1. Write an Excel formula that counts ShopLite orders in a sheet `orders` (columns: A order_id, D status, E channel) where channel is "app" and status is "delivered".

<details><summary>Answer</summary>

`=COUNTIFS(orders!E:E, "app", orders!D:D, "delivered")`, equivalent to `SELECT COUNT(*) FROM orders WHERE channel = 'app' AND status = 'delivered';`
</details>

## 6. Recall
Q: What is an .xlsx file internally?
A: A zipped collection of XML files.

Q: What is the SQL equivalent of SUMIFS?
A: SUM with a WHERE clause, or SUM per group with GROUP BY.

Q: Name two ways Excel silently corrupts imported data.
A: Converting text like "1-3" into dates and dropping leading zeros from codes (also long numbers losing precision).

Q: How does Excel store dates?
A: As serial numbers counting days from a base date, displayed as dates through formatting.

@@ 3 | TOPIC | CSV |  | MUST
# CSV

## 1. In Simple Words
**Analogy: a shopping list written on one line per item, with commas between details.** "milk,2,litres". Anyone can read or write it with any tool, but if an item itself contains a comma ("tomatoes, cherry") the list breaks unless you wrap it in quotes.

| Shopping list | CSV |
|---|---|
| One line per item | One line per record |
| Commas between details | Delimiter between fields |
| First line naming the columns | Header row |
| Quotes around "tomatoes, cherry" | Quoting fields that contain commas |
| No rule saying "2" is a number | No data types: everything is text |

CSV (comma-separated values) is plain text where each line is a row and fields are separated by a delimiter. It's the most common format for exporting and exchanging tabular data, because every tool supports it.

## 2. How It Works
**Format rules (RFC 4180 is the closest thing to a standard):**
- One record per line; first line is usually a header.
- Fields separated by commas.
- Fields containing commas, quotes or line breaks are wrapped in double quotes.
- A double quote inside a quoted field is escaped by doubling it: `"6"" plate"`.

**Variations you'll meet:**

| Variation | Example | Why |
|---|---|---|
| Semicolon delimiter | `name;price` | Countries using comma as the decimal separator (e.g. Germany) |
| Tab delimiter (TSV) | `name\tprice` | Avoids comma problems |
| Decimal comma | `12,50` | Locale settings |
| Encoding | UTF-8, UTF-8 with BOM, Windows-1252 | Accents and symbols (é, £, €) break if misread |
| Line endings | `\r\n` (Windows) vs `\n` | Usually handled automatically |

**No types:** "00123", "2026-03-05", "TRUE" and "12.50" are all just text. The reading tool guesses types, often wrongly. Specify types explicitly when reading.

**Reading CSV reliably:**
1. Check encoding (UTF-8 is the modern default; Excel exports may add a BOM, so read with `utf-8-sig` in Python).
2. Check delimiter and decimal separator.
3. Read identifiers as text.
4. Parse dates with an explicit format.
5. Count rows and compare with the source system.

**Writing CSV:** use a proper CSV library (it handles quoting), UTF-8, ISO dates (`YYYY-MM-DD`), dot decimals, and a header row.

## 3. Worked Example
A ShopLite product export where names contain commas and quotes:

```python
import csv, io

raw = '''product_id,name,category,cost
010,"Linen Sheet Set, King",Bedding,22.00
011,Oak Cutting Board,Kitchen,9.00
012,"Ceramic Mug ""Classic""",Kitchen,3.00
'''

rows = list(csv.DictReader(io.StringIO(raw)))
for r in rows:
    print(r["product_id"], "|", r["name"], "|", float(r["cost"]))

# The naive split breaks on the embedded comma:
print(raw.splitlines()[1].split(","))
```

Output:

```text
010 | Linen Sheet Set, King | 22.0
011 | Oak Cutting Board | 9.0
012 | Ceramic Mug "Classic" | 3.0
['010', '"Linen Sheet Set', ' King"', 'Bedding', '22.00']
```

The `csv` module handles quotes correctly and keeps `product_id` as text "010" (leading zero preserved). A naive `split(",")` produces five fields instead of four. Loading the same file into SQLite:

```python
import csv, io, sqlite3

raw = 'product_id,name,category,cost\n010,"Linen Sheet Set, King",Bedding,22.00\n011,Oak Cutting Board,Kitchen,9.00\n'
con = sqlite3.connect(":memory:")
con.execute("CREATE TABLE products (product_id TEXT, name TEXT, category TEXT, cost REAL)")
reader = csv.reader(io.StringIO(raw))
next(reader)                                   # skip header
con.executemany("INSERT INTO products VALUES (?, ?, ?, ?)", reader)
print(con.execute("SELECT COUNT(*), SUM(cost) FROM products").fetchone())
```

Output:

```text
(2, 31.0)
```

Row count 2 matches the source: always check that after loading.

## 4. Pitfalls
- **Splitting on commas yourself.** Embedded commas and quotes break it. Use a CSV parser.
- **Wrong encoding.** "CafÃ©" instead of "Café" means UTF-8 read as Windows-1252. Specify encoding; use `utf-8-sig` for Excel exports with a BOM.
- **Leading zeros and long numbers.** Opening a CSV in Excel can strip zeros or round 16-digit IDs. Read IDs as text; import via Power Query rather than double-clicking.
- **Locale mismatch.** "1.234,50" in a German export is 1234.50. Check delimiter and decimal separator.
- **No row-count check.** Truncated files load silently. Compare counts with the source.

## 5. Try It
1. How should the value `12" plate, white` be written in a CSV field?

<details><summary>Answer</summary>

`"12"" plate, white"`: wrap in quotes because of the comma, and double the inner quote.
</details>

## 6. Recall
Q: What does CSV stand for, and what is its main weakness?
A: Comma-separated values; it has no data types, so tools must guess them and often guess wrong.

Q: How is a comma inside a CSV field handled?
A: The whole field is wrapped in double quotes.

Q: Why read Excel-exported CSVs with utf-8-sig in Python?
A: Excel often adds a byte order mark (BOM) that would otherwise appear in the first column name.

Q: Why do some European CSVs use semicolons?
A: Those locales use the comma as decimal separator, so the semicolon separates fields.

@@ 3 | TOPIC | JSON |  | MUST
# JSON

## 1. In Simple Words
**Analogy: Russian nesting dolls with name tags.** Each doll has a label, and inside a doll there may be more labelled dolls, or a row of identical small dolls. You open them by following labels: "customer → address → city".

| Nesting dolls | JSON |
|---|---|
| Label on a doll | Key |
| What's inside | Value |
| Doll containing dolls | Object `{ }` |
| A row of small dolls | Array `[ ]` |
| Following labels inward | Path like `customer.address.city` |

JSON (JavaScript Object Notation) is a lightweight text format of key–value pairs and lists. It's the standard format of web APIs and app events, and the most common semi-structured format a BI analyst handles.

## 2. How It Works
**Data types:**

| JSON type | Example |
|---|---|
| Object | `{"order_id": 100, "status": "delivered"}` |
| Array | `[12, 10, 11]` |
| String | `"web"` (double quotes only) |
| Number | `64.0`, `2` (no separate integer type) |
| Boolean | `true`, `false` |
| Null | `null` |

**Rules:** keys must be double-quoted strings; no trailing commas; no comments; UTF-8 text. Dates have no type, so they're usually ISO 8601 strings (`"2026-03-05T18:22:10Z"`).

**JSON Lines (NDJSON):** one JSON object per line. Common for logs and large exports because you can read it line by line and append easily.

**Flattening JSON for BI:**
- Nested objects → columns with combined names (`customer.country` → `customer_country`).
- Arrays → separate child table (one row per array element), keyed by the parent ID.
- Missing keys → NULL.

**Tools:** Python `json` module (and pandas `json_normalize`), SQL JSON functions (see *Semistructured Data*), Power Query's JSON connector, `jq` on the command line.

**JSON vs CSV vs XML:**

| | CSV | JSON | XML |
|---|---|---|---|
| Structure | Flat table | Nested objects and arrays | Nested tags |
| Types | None | Basic (string, number, bool, null) | None without a schema |
| Verbosity | Smallest | Medium | Largest |
| Typical use | Exports, spreadsheets | APIs, app events, NoSQL | Enterprise, finance, documents |

## 3. Worked Example
An API returns ShopLite orders as JSON. Flatten into an orders table and an items table:

```python
import json

payload = '''[
  {"order_id": 105, "order_date": "2026-03-05", "channel": "web",
   "customer": {"id": 3, "country": "UK", "segment": "Business"},
   "items": [{"product_id": 10, "qty": 2, "unit_price": 55.0},
             {"product_id": 11, "qty": 1, "unit_price": 30.0},
             {"product_id": 12, "qty": 1, "unit_price": 10.0}]},
  {"order_id": 106, "order_date": "2026-03-12", "channel": "app",
   "customer": {"id": 5, "country": "US"},
   "items": [{"product_id": 13, "qty": 1, "unit_price": 45.0}]}
]'''

orders, items = [], []
for o in json.loads(payload):
    c = o["customer"]
    orders.append((o["order_id"], o["order_date"], o["channel"],
                   c["id"], c["country"], c.get("segment")))
    for it in o["items"]:
        items.append((o["order_id"], it["product_id"], it["qty"], it["unit_price"]))

for row in orders:
    print(row)
print(len(items), sum(q * p for _, _, q, p in items))
```

Output:

```text
(105, '2026-03-05', 'web', 3, 'UK', 'Business')
(106, '2026-03-12', 'app', 5, 'US', None)
4 195.0
```

Two orders became two rows in `orders` and four rows in `order_items`, matching ShopLite's relational schema. Order 106 had no `segment`, so `c.get("segment")` returns `None` instead of crashing as `c["segment"]` would. Total item value 195 = 150 (order 105) + 45 (order 106), which reconciles with `total_amount` in the database.

## 4. Pitfalls
- **Accessing keys that may be missing.** `obj["key"]` raises an error; use `.get()` and handle NULLs.
- **Joining exploded items back to order totals.** Order-level amounts repeat per item. Sum at the right level.
- **Numbers as strings.** `"qty": "2"` sorts and sums wrongly. Cast types explicitly.
- **Trusting date strings.** Check time zones (`Z` = UTC) before grouping by day.
- **Loading huge JSON files at once.** Memory runs out. Use JSON Lines and stream line by line.

## 5. Try It
1. Is this valid JSON? `{'status': 'delivered', 'qty': 2,}` If not, fix it.

<details><summary>Answer</summary>

No: keys and strings need double quotes, and trailing commas aren't allowed. Valid: `{"status": "delivered", "qty": 2}`.
</details>

## 6. Recall
Q: What are JSON's two structural types?
A: Objects (key–value pairs in braces) and arrays (ordered lists in brackets).

Q: How do you turn a nested JSON array into relational data?
A: Put each array element in a child table row, keyed by the parent's ID.

Q: What is JSON Lines?
A: A format with one JSON object per line, easy to stream and append.

Q: Does JSON have a date type?
A: No. Dates are usually stored as ISO 8601 strings.

@@ 3 | TOPIC | XML |  | MUST
# XML

## 1. In Simple Words
**Analogy: a formal letter with labelled envelopes inside envelopes.** Every piece of content sits inside an envelope with its name written on the outside, both at the start and the end. It's very clear and very bulky.

| Envelopes | XML |
|---|---|
| Labelled envelope | Element `<order>...</order>` |
| Envelope inside envelope | Nested child elements |
| Sticky note on the envelope | Attribute `<order id="100">` |
| Label written twice (open and close) | Opening and closing tags |
| Post office rules on envelope format | Schema (XSD) |

XML (eXtensible Markup Language) is a text format that wraps data in named tags. It's older and wordier than JSON but still common in enterprise systems, finance, government, supplier feeds and office files (`.xlsx` and `.docx` are zipped XML).

## 2. How It Works
**Building blocks:**

| Part | Example |
|---|---|
| Declaration | `<?xml version="1.0" encoding="UTF-8"?>` |
| Element | `<status>delivered</status>` |
| Attribute | `<order id="100" channel="web">` |
| Nesting | `<order><items><item>...</item></items></order>` |
| Empty element | `<coupon/>` |
| Namespace | `<inv:invoice xmlns:inv="http://example.com/invoice">` |
| Escapes | `&amp;` for &, `&lt;` for <, `&gt;` for > |

**Rules:** one root element; every opening tag has a closing tag; tags are case-sensitive; elements nest properly (no overlaps).

**Schemas:** an **XSD** (XML Schema Definition) defines allowed elements, types and structure, so documents can be validated, which is a strength over plain JSON in regulated exchanges.

**Where BI analysts meet XML:**
- Supplier and B2B feeds (e.g. product catalogues, EDI-style messages)
- Financial and tax reporting formats (e.g. XBRL for financial statements, SAF-T in some countries)
- Older SOAP web services
- RSS/Atom feeds, sitemaps
- Office file internals

**Parsing:** Python `xml.etree.ElementTree` (standard library), `lxml`, pandas `read_xml`; SQL Server, Oracle and PostgreSQL have XML functions; Power Query reads XML. **XPath** is the query language for navigating XML (`//item[@sku="LS-01"]/qty`).

**Security note:** parsing untrusted XML with some parsers can be exploited (XML external entity attacks, "billion laughs"). Use safe parser settings or a library such as `defusedxml` for untrusted input.

## 3. Worked Example
A ShopLite supplier sends a stock update in XML. Parse it into rows:

```python
import xml.etree.ElementTree as ET

xml_text = '''<?xml version="1.0" encoding="UTF-8"?>
<stock_update supplier="NordicHome" date="2026-03-05">
  <item sku="LS-01" product_id="10">
    <name>Linen Sheet Set</name><qty>120</qty><unit_cost currency="GBP">22.00</unit_cost>
  </item>
  <item sku="WT-02" product_id="13">
    <name>Wool Throw &amp; Cushion</name><qty>40</qty><unit_cost currency="GBP">18.00</unit_cost>
  </item>
</stock_update>'''

root = ET.fromstring(xml_text)
print(root.tag, root.get("supplier"), root.get("date"))
for item in root.findall("item"):
    print(int(item.get("product_id")),
          item.findtext("name"),
          int(item.findtext("qty")),
          float(item.findtext("unit_cost")),
          item.find("unit_cost").get("currency"))
```

Output:

```text
stock_update NordicHome 2026-03-05
10 Linen Sheet Set 120 22.0 GBP
13 Wool Throw & Cushion 40 18.0 GBP
```

Notes:
- The `&amp;` escape became `&` after parsing.
- `product_id` is an attribute; `qty` is a child element. Both styles appear in real feeds, so check the structure.
- Every value arrives as text; convert to int/float explicitly.
- The result maps onto ShopLite's `products` (product_id, name, cost) plus a stock table.

## 4. Pitfalls
- **Treating XML as plain text.** Regex on XML breaks with nesting and escapes. Use a parser.
- **Ignoring namespaces.** With namespaces, `findall("item")` finds nothing. Include the namespace in queries.
- **Forgetting all values are text.** Cast numbers and dates.
- **Attributes vs elements confusion.** Data can be in either. Inspect a sample first.
- **Unsafe parsing of untrusted files.** Use safe parser settings or `defusedxml`.

## 5. Try It
1. Write the XML for an order 107, channel web, total 60.00, with one item (product 11, qty 2), using attributes for IDs.

<details><summary>Answer</summary>

```xml
<order id="107" channel="web">
  <total_amount>60.00</total_amount>
  <items>
    <item product_id="11"><qty>2</qty></item>
  </items>
</order>
```
</details>

## 6. Recall
Q: What is the difference between an XML element and an attribute?
A: An element is a tagged block that can contain text or children; an attribute is a name–value pair inside an opening tag.

Q: What is an XSD?
A: An XML Schema Definition that specifies allowed elements, types and structure so documents can be validated.

Q: How is "&" written inside XML text?
A: As the escape &amp;.

Q: Name two places a BI analyst still meets XML.
A: Supplier/B2B feeds, financial reporting formats like XBRL, SOAP services, RSS feeds, office file internals (any two).

@@ 3 | TOPIC | Other formats |  | NICE
# Other formats

## 1. In Simple Words
**Analogy: luggage for different trips.** A backpack (CSV) is fine for a day out. A suitcase with compartments (Parquet) packs far more, neatly, for a long trip. A shipping crate with a packing list stuck to it (Avro) is made for freight between companies.

| Luggage | Format |
|---|---|
| Backpack | CSV/TSV: simple, everyone can open |
| Compartmented suitcase | Parquet/ORC: columnar, compressed, typed |
| Crate with packing list | Avro: rows with an embedded schema, for streaming |
| Vacuum bag | Compression (gzip, snappy, zstd) |

Beyond Excel, CSV, JSON and XML, BI analysts meet formats designed for big data, streaming and specific systems. The most important is **Parquet**, the default storage format of modern data lakes.

## 2. How It Works

| Format | Type | Key traits | Where you meet it |
|---|---|---|---|
| **Parquet** | Columnar, binary | Typed, compressed, stores column statistics; read only needed columns | Data lakes, Spark, Databricks, Snowflake/BigQuery external tables, DuckDB |
| **ORC** | Columnar, binary | Similar to Parquet | Hadoop/Hive ecosystems |
| **Avro** | Row-based, binary | Schema stored with data; supports schema evolution | Kafka streaming, data pipelines |
| **TSV** | Text | Tab-delimited CSV variant | Exports, logs |
| **Fixed-width** | Text | Each field at fixed character positions | Legacy mainframe and bank files |
| **YAML** | Text | Human-friendly, indentation-based | Config files (dbt, CI pipelines) |
| **SQL dump** | Text | `CREATE` and `INSERT` statements | Database backups and migration |
| **Delta Lake / Apache Iceberg / Hudi** | Table formats on top of Parquet | Add transactions, versioning ("time travel"), schema evolution | Lakehouse platforms |
| **Arrow** | In-memory columnar | Fast exchange between tools without conversion | pandas, Polars, DuckDB internals |
| **PDF** | Document | Visual layout, hard to extract | Reports, invoices: needs parsing or OCR |

**Row vs columnar storage:**

| | Row-based (CSV, Avro, OLTP databases) | Columnar (Parquet, ORC, warehouses) |
|---|---|---|
| Stores | Whole rows together | Each column together |
| Good at | Writing and reading whole records | Aggregating a few columns over many rows |
| Compression | Lower | Higher (similar values sit together) |
| BI fit | Ingestion, transactions | Analytics |

Analytical queries such as "sum of total_amount by month" touch 2 of many columns, so columnar formats read a fraction of the data. They also store min/max per chunk, so engines skip chunks that can't match a filter ("predicate pushdown").

**Compression:** gzip (high ratio, slower), snappy (fast, common default for Parquet), zstd (good balance). Compressed text files like `orders.csv.gz` are common for exports.

## 3. Worked Example
ShopLite's orders export: 10 million rows, 6 columns. Comparing storage options (rough, typical orders of magnitude; real numbers depend on data):

| Format | Typical size | Query "revenue by month" reads |
|---|---|---|
| CSV | 1× (baseline, say 600 MB) | All 600 MB, then parse text |
| CSV gzip | ~0.2–0.3× | All of it, decompress, parse |
| Parquet (snappy) | ~0.1–0.25× | Only `order_date` and `total_amount` columns |

Reading a fixed-width legacy bank file with Python's standard library (positions: account 1–8, date 9–16, amount 17–26):

```python
lines = [
    "00012345202603050000064.00",
    "00012346202603050000150.00",
]
for line in lines:
    account, date, amount = line[0:8], line[8:16], float(line[16:26])
    print(account, f"{date[:4]}-{date[4:6]}-{date[6:]}", amount)
```

Output:

```text
00012345 2026-03-05 64.0
00012346 2026-03-05 150.0
```

Without the layout specification (which characters belong to which field), a fixed-width file is unreadable, so always ask for the spec. For Parquet, tools such as DuckDB can query files directly with SQL, for example `SELECT strftime(order_date, '%Y-%m') AS month, SUM(total_amount) FROM 'orders.parquet' GROUP BY month;` (DuckDB syntax).

## 4. Pitfalls
- **Using CSV for large analytical datasets.** Slow and untyped. Store in Parquet for analysis.
- **Too many tiny Parquet files.** Thousands of small files slow queries. Compact into fewer, larger files (often 100 MB–1 GB each).
- **Ignoring schema evolution.** A column changing type breaks downstream reads. Use formats and table layers (Avro, Delta, Iceberg) that manage schema changes.
- **Fixed-width files without a spec.** Off-by-one positions corrupt every field. Get the layout document and test on known records.
- **Expecting to extract tables from PDFs cleanly.** PDF stores layout, not tables. Ask for the source data instead when possible.

## 5. Try It
1. Which format would you choose for: (a) a 2 GB monthly orders history for analysis, (b) a quick list of 50 products to email a manager, (c) a Kafka event stream with evolving fields?

<details><summary>Answer</summary>

(a) Parquet, (b) Excel or CSV, (c) Avro.
</details>

## 6. Recall
Q: Why is Parquet well suited to analytics?
A: It is columnar, compressed and typed, so queries read only needed columns and can skip chunks using stored statistics.

Q: What is Avro typically used for?
A: Row-based binary serialisation with an embedded schema, common in Kafka streaming and pipelines.

Q: What is the difference between row-based and columnar storage?
A: Row-based stores whole records together (good for transactions); columnar stores each column together (good for aggregations).

Q: What do table formats like Delta Lake and Iceberg add on top of Parquet?
A: Transactions, versioning (time travel) and schema evolution.

@@ 2 | MODULE | SQL Fundamentals | Core querying skill (see roadmap.sh SQL roadmap) | MUST
# SQL Fundamentals

SQL (Structured Query Language) is the single most important technical skill for a BI Analyst. Nearly every BI tool, warehouse and database speaks it, and most interview take-home tasks are SQL. This section builds from the basics to the techniques that separate juniors from seniors:

- **Basic Queries**: `SELECT`, `WHERE`, `ORDER BY`, aggregates, `GROUP BY`, `HAVING`, joins.
- **Advanced Queries**: subqueries, CTEs, `CASE`, set operations, date handling, NULL logic.
- **Window Functions**: ranking, running totals, period-over-period comparisons without collapsing rows.
- **Performance**: indexes, query plans and habits that keep queries fast and cheap.

Every example runs in SQLite against ShopLite's tables with the sample data given in *Basic Queries*, so you can check each result yourself with Python's built-in `sqlite3` module. Where other engines differ, the topic says so. For a broader map of SQL topics, see the roadmap.sh SQL roadmap.

**Shared analogy: asking a librarian.** You don't search the shelves yourself; you hand the librarian a precise request: "history books, published after 2000, sorted by author, just titles". SQL is that request form. The more precisely you write it, the faster and more accurate the answer.

@@ 3 | TOPIC | Basic Queries |  | MUST
# Basic Queries

## 1. In Simple Words
**Analogy: ordering at a sandwich counter.** You say which ingredients you want (columns), from which counter (table), with conditions ("no onions": filter), grouped how ("one bag per person": group), in which order (sort).

| Sandwich order | SQL clause |
|---|---|
| Choose ingredients | `SELECT` columns |
| From the deli counter | `FROM` table |
| No onions | `WHERE` filter rows |
| One bag per person | `GROUP BY` |
| Only bags over 10 items | `HAVING` filter groups |
| Smallest first | `ORDER BY` |
| Just the first three | `LIMIT` |

A basic SQL query selects columns from tables, filters rows, combines tables with joins, groups and aggregates, and sorts the result.

## 2. How It Works
**Clause order as written vs as executed:**

| Written | Logical execution order |
|---|---|
| `SELECT` | 5 |
| `FROM` / `JOIN` | 1 |
| `WHERE` | 2 |
| `GROUP BY` | 3 |
| `HAVING` | 4 |
| `ORDER BY` | 6 |
| `LIMIT` | 7 |

This explains why you can't use a `SELECT` alias in `WHERE` (it doesn't exist yet), but you can in `ORDER BY`. (SQLite and MySQL are lenient and also allow aliases in `GROUP BY` and `HAVING`; PostgreSQL allows them in `GROUP BY` but not `HAVING`.)

**Filtering:** `=`, `<>`, `<`, `>`, `BETWEEN`, `IN (...)`, `LIKE 'Oak%'`, `IS NULL`, combined with `AND`, `OR`, `NOT` (use parentheses).

**Aggregates:** `COUNT(*)` (rows), `COUNT(col)` (non-NULL values), `COUNT(DISTINCT col)`, `SUM`, `AVG`, `MIN`, `MAX`.

**GROUP BY rule:** every selected column must be either in `GROUP BY` or inside an aggregate. (SQLite and older MySQL modes allow violations and return an arbitrary value; don't rely on it.)

**WHERE vs HAVING:** `WHERE` filters rows before grouping; `HAVING` filters groups after aggregation.

**Joins:**

| Join | Returns |
|---|---|
| `INNER JOIN` | Only rows with a match in both tables |
| `LEFT JOIN` | All rows from the left table, matches from the right (NULL if none) |
| `RIGHT JOIN` | Mirror of LEFT (SQLite supports it from 3.39) |
| `FULL OUTER JOIN` | All rows from both (SQLite 3.39+; not in MySQL) |
| `CROSS JOIN` | Every combination |

**ShopLite sample data** used throughout this section:

```sql
CREATE TABLE customers(customer_id INTEGER PRIMARY KEY, signup_date TEXT, country TEXT, segment TEXT);
CREATE TABLE products(product_id INTEGER PRIMARY KEY, name TEXT, category TEXT, cost REAL);
CREATE TABLE orders(order_id INTEGER PRIMARY KEY, customer_id INTEGER, order_date TEXT,
                    status TEXT, channel TEXT, total_amount REAL);
CREATE TABLE order_items(order_id INTEGER, product_id INTEGER, qty INTEGER, unit_price REAL);
CREATE TABLE marketing_spend(date TEXT, channel TEXT, spend REAL);
INSERT INTO customers VALUES (1,'2026-01-05','UK','Consumer'),(2,'2026-01-20','US','Consumer'),
 (3,'2026-02-02','UK','Business'),(4,'2026-02-15','DE','Consumer'),(5,'2026-03-01','US','Business');
INSERT INTO products VALUES (10,'Linen Sheet Set','Bedding',22.0),(11,'Oak Cutting Board','Kitchen',9.0),
 (12,'Ceramic Mug','Kitchen',3.0),(13,'Wool Throw','Living',18.0);
INSERT INTO orders VALUES
 (100,1,'2026-01-10','delivered','web',64.0),(101,2,'2026-01-25','delivered','app',30.0),
 (102,1,'2026-02-03','delivered','web',45.0),(103,3,'2026-02-10','cancelled','web',120.0),
 (104,4,'2026-02-20','delivered','app',24.0),(105,3,'2026-03-05','delivered','web',150.0),
 (106,5,'2026-03-12','returned','app',45.0),(107,2,'2026-03-20','delivered','web',60.0);
INSERT INTO order_items VALUES (100,10,1,55.0),(100,12,1,9.0),(101,11,1,30.0),(102,13,1,45.0),
 (103,10,2,60.0),(104,12,2,12.0),(105,10,2,55.0),(105,11,1,30.0),(105,12,1,10.0),
 (106,13,1,45.0),(107,11,2,30.0);
INSERT INTO marketing_spend VALUES ('2026-01-01','web',200),('2026-01-01','app',100),
 ('2026-02-01','web',250),('2026-02-01','app',120),('2026-03-01','web',300),('2026-03-01','app',150);
```

## 3. Worked Example
**Q1. Delivered revenue and order count by country, countries with more than one order, largest first.**

```sql
SELECT c.country,
       COUNT(*)            AS orders,
       SUM(o.total_amount) AS revenue
FROM orders o
JOIN customers c ON c.customer_id = o.customer_id
WHERE o.status = 'delivered'
GROUP BY c.country
HAVING COUNT(*) > 1
ORDER BY revenue DESC;
```

Output:

```text
country | orders | revenue
UK      | 3      | 259.0
US      | 2      | 90.0
```

DE (1 order) is removed by `HAVING`. Order 103 (cancelled) and 106 (returned) are removed by `WHERE` before grouping.

**Q2. Every customer with their number of delivered orders, including customers with none.**

```sql
SELECT c.customer_id, c.segment,
       COUNT(o.order_id) AS delivered_orders
FROM customers c
LEFT JOIN orders o
       ON o.customer_id = c.customer_id
      AND o.status = 'delivered'
GROUP BY c.customer_id, c.segment
ORDER BY c.customer_id;
```

Output:

```text
customer_id | segment  | delivered_orders
1           | Consumer | 2
2           | Consumer | 2
3           | Business | 1
4           | Consumer | 1
5           | Business | 0
```

Customer 5's only order was returned, so they show 0. Two details matter: the status filter is in the `ON` clause (putting it in `WHERE` would drop customer 5), and `COUNT(o.order_id)` counts non-NULL matches, while `COUNT(*)` would wrongly give 1.

## 4. Pitfalls
- **Filtering the right table of a LEFT JOIN in WHERE.** It turns the join into an INNER JOIN. Put such conditions in `ON`.
- **`COUNT(*)` after a LEFT JOIN.** Counts unmatched rows as 1. Count a column from the right table.
- **Using `= NULL`.** It's never true. Use `IS NULL`.
- **Mixing AND/OR without parentheses.** `status = 'delivered' OR status = 'returned' AND channel = 'web'` doesn't mean what you think. Bracket it.
- **Join fan-out.** Joining `orders` to `order_items` repeats `total_amount` per item; summing it overstates revenue. Aggregate at the right grain.

## 5. Try It
1. Write a query for units sold per product category (all statuses), highest first.
2. What is the result on the sample data?

<details><summary>Answer</summary>

```sql
SELECT p.category, SUM(oi.qty) AS units
FROM order_items oi JOIN products p ON p.product_id = oi.product_id
GROUP BY p.category
ORDER BY units DESC;
```

Kitchen 8, Bedding 5, Living 2.
</details>

## 6. Recall
Q: In what logical order are SELECT, FROM, WHERE, GROUP BY, HAVING and ORDER BY executed?
A: FROM/JOIN, WHERE, GROUP BY, HAVING, SELECT, ORDER BY (then LIMIT).

Q: What is the difference between WHERE and HAVING?
A: WHERE filters rows before grouping; HAVING filters groups after aggregation.

Q: What does a LEFT JOIN return?
A: All rows from the left table plus matching rows from the right, with NULLs where there is no match.

Q: Why does putting a right-table filter in WHERE break a LEFT JOIN?
A: Unmatched rows have NULL there, the filter removes them, and the join behaves like an INNER JOIN.

@@ 3 | TOPIC | Advanced Queries |  | MUST
# Advanced Queries

## 1. In Simple Words
**Analogy: cooking a complex dish with prep bowls.** Instead of doing everything in one pan, you prepare the sauce in one bowl, chop vegetables in another, then combine. Each bowl has a name and a single job, which makes the recipe easy to follow and fix.

| Kitchen | SQL |
|---|---|
| Prep bowls with labels | CTEs (`WITH name AS (...)`) |
| A quick taste test inside a step | Subquery |
| "If it's spicy, add yoghurt" | `CASE WHEN` |
| Combining two ingredient lists | `UNION` / `INTERSECT` / `EXCEPT` |
| Checking an ingredient exists in the pantry | `EXISTS` |

Advanced queries break complex questions into named steps (CTEs), use queries inside queries (subqueries), add conditional logic (`CASE`), combine result sets, and handle dates and NULLs correctly.

## 2. How It Works
**Subqueries:**
- **Scalar** (returns one value): `WHERE total_amount > (SELECT AVG(total_amount) FROM orders)`
- **List** with `IN`: `WHERE customer_id IN (SELECT customer_id FROM customers WHERE segment = 'Business')`
- **Correlated** (refers to the outer row; runs per row conceptually): `WHERE EXISTS (SELECT 1 FROM order_items oi WHERE oi.order_id = o.order_id AND oi.qty > 1)`
- **Derived table** in `FROM`: `FROM (SELECT ...) AS t`

**CTEs (Common Table Expressions):** `WITH a AS (...), b AS (... FROM a ...) SELECT ... FROM b`. Easier to read and debug than nested subqueries. **Recursive CTEs** (`WITH RECURSIVE`) generate sequences or walk hierarchies.

**CASE:** `CASE WHEN cond THEN x WHEN cond2 THEN y ELSE z END`. Use for bucketing, flags and conditional aggregation: `SUM(CASE WHEN channel = 'web' THEN total_amount ELSE 0 END)`.

**Set operations:** `UNION` (combine, remove duplicates), `UNION ALL` (combine, keep duplicates; faster), `INTERSECT` (in both), `EXCEPT` (in first, not second; Oracle traditionally uses `MINUS`). Columns must match in number and compatible types.

**NULL handling:** `COALESCE(x, 0)` replaces NULL; `NULLIF(a, b)` returns NULL if equal (useful to avoid division by zero: `revenue / NULLIF(orders, 0)`). Any comparison with NULL gives NULL (unknown), so `NOT IN` with a NULL in the list returns no rows; prefer `NOT EXISTS`.

**Dates in SQLite:** stored as ISO text; functions `date()`, `strftime('%Y-%m', d)`, `julianday(d2) - julianday(d1)` for day differences. Other engines: `DATE_TRUNC('month', d)` (PostgreSQL, Snowflake), `DATE_FORMAT` (MySQL), `TRUNC(d, 'MM')` (Oracle).

## 3. Worked Example
**Q1. First-order month cohort and repeat buyers (CTEs + CASE).** For each customer's first delivered order month, how many customers, and how many ordered again later?

```sql
WITH delivered AS (
  SELECT customer_id, order_id, order_date
  FROM orders
  WHERE status = 'delivered'
),
first_order AS (
  SELECT customer_id, MIN(order_date) AS first_date
  FROM delivered
  GROUP BY customer_id
),
flags AS (
  SELECT f.customer_id,
         strftime('%Y-%m', f.first_date) AS cohort,
         CASE WHEN EXISTS (SELECT 1 FROM delivered d
                           WHERE d.customer_id = f.customer_id
                             AND d.order_date > f.first_date)
              THEN 1 ELSE 0 END AS repeated
  FROM first_order f
)
SELECT cohort, COUNT(*) AS customers, SUM(repeated) AS repeaters
FROM flags
GROUP BY cohort
ORDER BY cohort;
```

Output:

```text
cohort  | customers | repeaters
2026-01 | 2         | 2
2026-02 | 1         | 0
2026-03 | 1         | 0
```

Customers 1 and 2 (January cohort) both bought again; customer 4 (February) and customer 3 (first *delivered* order in March, since their February order was cancelled) did not.

**Q2. Orders above the average delivered order value, with a size band.**

```sql
SELECT order_id, total_amount,
       CASE WHEN total_amount >= 100 THEN 'large'
            WHEN total_amount >= 50  THEN 'medium'
            ELSE 'small' END AS band
FROM orders
WHERE status = 'delivered'
  AND total_amount > (SELECT AVG(total_amount) FROM orders WHERE status = 'delivered')
ORDER BY total_amount DESC;
```

Average delivered value = 373 / 6 ≈ 62.17. Output:

```text
order_id | total_amount | band
105      | 150.0        | large
100      | 64.0         | medium
```

**Q3. Customers who signed up but never had a delivered order (EXCEPT).**

```sql
SELECT customer_id FROM customers
EXCEPT
SELECT customer_id FROM orders WHERE status = 'delivered';
```

Output: `5`.

## 4. Pitfalls
- **`NOT IN` with NULLs.** If the subquery returns any NULL, `NOT IN` returns nothing. Use `NOT EXISTS`.
- **`UNION` when you meant `UNION ALL`.** `UNION` silently removes legitimate duplicate rows and is slower.
- **Division by zero.** Wrap denominators in `NULLIF(x, 0)`.
- **Integer division.** In SQLite, PostgreSQL and SQL Server, `5 / 2` = 2. Multiply by `1.0`.
- **Deeply nested subqueries.** Hard to read and debug. Refactor into CTEs with clear names.
- **Dates stored as text in different formats.** '03/05/2026' doesn't sort or compare correctly. Store ISO `YYYY-MM-DD`.

## 5. Try It
1. Write a query returning each channel's delivered revenue as columns: one row with `web_revenue` and `app_revenue`.

<details><summary>Answer</summary>

```sql
SELECT SUM(CASE WHEN channel = 'web' THEN total_amount ELSE 0 END) AS web_revenue,
       SUM(CASE WHEN channel = 'app' THEN total_amount ELSE 0 END) AS app_revenue
FROM orders WHERE status = 'delivered';
```

Result: web 319.0, app 54.0.
</details>

## 6. Recall
Q: What is a CTE?
A: A named temporary result defined with WITH that later parts of the query can reference, making complex queries readable.

Q: What is a correlated subquery?
A: A subquery that references columns of the outer query, so it is evaluated per outer row.

Q: Why prefer NOT EXISTS over NOT IN?
A: NOT IN returns no rows if the subquery contains a NULL; NOT EXISTS handles NULLs correctly.

Q: What is the difference between UNION and UNION ALL?
A: UNION removes duplicate rows; UNION ALL keeps all rows and is faster.

Q: How do you avoid division-by-zero errors in SQL?
A: Wrap the denominator in NULLIF(denominator, 0), which returns NULL instead of dividing by zero.

@@ 3 | TOPIC | Window Functions |  | MUST
# Window Functions

## 1. In Simple Words
**Analogy: a class photo with everyone's rank written underneath.** Each student is still in the photo (no one is merged away), but under each face you write extra facts computed from the whole class: their rank by height, the class average, how much taller they are than the person to their left.

| Class photo | Window functions |
|---|---|
| Every student still visible | Every row kept (unlike GROUP BY) |
| Looking at the whole class | `OVER ()` window |
| Comparing within each class separately | `PARTITION BY` |
| Lined up by height | `ORDER BY` inside `OVER` |
| Rank under each face | `RANK()`, `ROW_NUMBER()` |
| Height difference from neighbour | `LAG()`, `LEAD()` |

A window function computes a value for each row using a set of related rows (its "window"), without collapsing rows the way `GROUP BY` does. They power rankings, running totals, moving averages and period-over-period comparisons.

## 2. How It Works
**Syntax:**

```text
function(...) OVER (
  PARTITION BY group_columns      -- optional: restart per group
  ORDER BY sort_columns           -- optional: order within the window
  ROWS BETWEEN ... AND ...        -- optional: frame
)
```

**Function families:**

| Family | Functions | Use |
|---|---|---|
| Ranking | `ROW_NUMBER()`, `RANK()`, `DENSE_RANK()`, `NTILE(n)` | Top-N per group, deduplication, quartiles |
| Offset | `LAG(col, n)`, `LEAD(col, n)`, `FIRST_VALUE`, `LAST_VALUE` | Previous/next period comparisons |
| Aggregate | `SUM`, `AVG`, `COUNT`, `MIN`, `MAX` with `OVER` | Running totals, share of total, moving averages |

**Ranking differences on ties (values 150, 120, 120, 64):**

| Value | ROW_NUMBER | RANK | DENSE_RANK |
|---|---|---|---|
| 150 | 1 | 1 | 1 |
| 120 | 2 | 2 | 2 |
| 120 | 3 | 2 | 2 |
| 64 | 4 | 4 | 3 |

**Frames:** with `ORDER BY` inside `OVER`, aggregate windows default to `RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW` (a running total, where rows with the same sort value are included together). For moving averages, specify `ROWS BETWEEN 2 PRECEDING AND CURRENT ROW` (3-row window).

**Filtering on a window result:** you can't use window functions in `WHERE` (they're computed after it). Wrap in a CTE and filter outside. (Some warehouses such as Snowflake, BigQuery and Databricks support `QUALIFY` for this; SQLite, PostgreSQL and MySQL don't.)

**Support:** SQLite 3.25+, MySQL 8.0+, PostgreSQL, SQL Server, Oracle, all major warehouses.

## 3. Worked Example
**Q1. Monthly delivered revenue with running total, previous month and month-over-month change.**

```sql
WITH monthly AS (
  SELECT strftime('%Y-%m', order_date) AS month, SUM(total_amount) AS revenue
  FROM orders WHERE status = 'delivered'
  GROUP BY month
)
SELECT month, revenue,
       SUM(revenue) OVER (ORDER BY month) AS running_total,
       LAG(revenue) OVER (ORDER BY month) AS prev_month,
       ROUND(100.0 * (revenue - LAG(revenue) OVER (ORDER BY month))
             / LAG(revenue) OVER (ORDER BY month), 1) AS mom_pct
FROM monthly
ORDER BY month;
```

Output:

```text
month   | revenue | running_total | prev_month | mom_pct
2026-01 | 94.0    | 94.0          | None       | None
2026-02 | 69.0    | 163.0         | 94.0       | -26.6
2026-03 | 210.0   | 373.0         | 69.0       | 204.3
```

**Q2. Each customer's largest order (top-1 per group) and each order's share of its customer's total.**

```sql
WITH ranked AS (
  SELECT customer_id, order_id, total_amount,
         ROW_NUMBER() OVER (PARTITION BY customer_id
                            ORDER BY total_amount DESC) AS rn,
         ROUND(100.0 * total_amount
               / SUM(total_amount) OVER (PARTITION BY customer_id), 1) AS pct_of_customer
  FROM orders
  WHERE status = 'delivered'
)
SELECT customer_id, order_id, total_amount, pct_of_customer
FROM ranked
WHERE rn = 1
ORDER BY customer_id;
```

Output:

```text
customer_id | order_id | total_amount | pct_of_customer
1           | 100      | 64.0         | 58.7
2           | 107      | 60.0         | 66.7
3           | 105      | 150.0        | 100.0
4           | 104      | 24.0         | 100.0
```

Customer 1's largest order (64) is 58.7% of their delivered total (64 + 45 = 109). Every order row was ranked without collapsing, then the outer query kept rank 1 per customer.

**Q3. Days since the customer's previous order.**

```sql
SELECT customer_id, order_id, order_date,
       julianday(order_date)
         - julianday(LAG(order_date) OVER (PARTITION BY customer_id ORDER BY order_date))
         AS days_since_prev
FROM orders
WHERE customer_id IN (1, 2)
ORDER BY customer_id, order_date;
```

Output:

```text
customer_id | order_id | order_date | days_since_prev
1           | 100      | 2026-01-10 | None
1           | 102      | 2026-02-03 | 24.0
2           | 101      | 2026-01-25 | None
2           | 107      | 2026-03-20 | 54.0
```

## 4. Pitfalls
- **Filtering a window result in WHERE.** Not allowed; wrap in a CTE (or use `QUALIFY` where supported).
- **ROW_NUMBER on ties.** Picks one tied row arbitrarily. Add a tie-breaker column to `ORDER BY`, or use `RANK` to keep ties.
- **Default frame surprises.** `LAST_VALUE` with the default frame returns the current row. Specify `ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING`.
- **Missing periods in LAG.** If a month has no data, `LAG` compares with the month before it. Build a complete calendar first.
- **Forgetting PARTITION BY.** Without it, rankings and running totals span all customers.

## 5. Try It
1. Write a 2-month moving average of the monthly revenue from Q1. What is March's value?

<details><summary>Answer</summary>

`AVG(revenue) OVER (ORDER BY month ROWS BETWEEN 1 PRECEDING AND CURRENT ROW)`. March: (69 + 210) / 2 = 139.5.
</details>

## 6. Recall
Q: How does a window function differ from GROUP BY aggregation?
A: It computes a value per row from related rows without collapsing the rows.

Q: What is the difference between RANK and DENSE_RANK?
A: Both give ties the same rank; RANK leaves gaps after ties (1, 2, 2, 4), DENSE_RANK doesn't (1, 2, 2, 3).

Q: What does LAG do?
A: Returns a value from a previous row in the window order, used for period-over-period comparisons.

Q: How do you filter on a window function result in SQLite?
A: Compute it in a CTE or subquery, then filter in the outer query.

Q: What does PARTITION BY do?
A: Splits rows into groups so the window function restarts for each group.

@@ 3 | TOPIC | Performance |  | SHOULD
# Performance

## 1. In Simple Words
**Analogy: finding a recipe in a cookbook.** Without an index you flip through every page. With the index at the back, you jump straight to "Pancakes, page 212". But every new recipe added means updating the index too.

| Cookbook | Database |
|---|---|
| Flipping every page | Full table scan |
| Index at the back | Index (B-tree) |
| Jumping to page 212 | Index seek |
| Updating the index when adding recipes | Slower inserts, extra storage |
| Reading the table of contents first | Query plan (`EXPLAIN`) |

Query performance is about making the database read as little data as possible. The main tools are indexes, good query habits, and reading the query plan to see what the engine actually does.

## 2. How It Works
**How the engine runs a query:** it parses the SQL, the **optimiser** chooses a plan (which indexes, which join order and method), then executes. `EXPLAIN` (or `EXPLAIN QUERY PLAN` in SQLite, `EXPLAIN ANALYZE` in PostgreSQL) shows the plan.

**Indexes:**
- A B-tree index keeps a column's values sorted with pointers to rows, so lookups and ranges are fast.
- **Composite index** `(customer_id, order_date)` serves filters on `customer_id`, or on `customer_id` + `order_date`, but not on `order_date` alone (leftmost-prefix rule).
- **Covering index:** contains all columns a query needs, so the table isn't touched.
- Cost: storage and slower writes. Index columns used in frequent filters, joins and sorts, not everything.

**Habits that make queries fast:**

| Habit | Why |
|---|---|
| Select only needed columns, not `SELECT *` | Less data read; crucial in columnar warehouses |
| Filter early, on indexed or partitioned columns | Fewer rows flow through joins |
| Keep filters "sargable": `order_date >= '2026-03-01'`, not `strftime('%Y-%m', order_date) = '2026-03'` | Functions on a column usually prevent index use |
| Avoid leading wildcards: `LIKE '%mug'` | Can't use a B-tree index |
| Aggregate before joining large tables | Smaller intermediate results |
| Use `EXISTS` for existence checks | Can stop at the first match |
| Avoid needless `DISTINCT` and `ORDER BY` | Sorting is expensive |
| `UNION ALL` instead of `UNION` if duplicates are impossible | Skips the de-duplication step |

**Warehouses differ from OLTP databases:** Snowflake, BigQuery and Redshift rely on columnar storage, partitioning/clustering and pruning more than on classic indexes. The habits (fewer columns, partition filters, pre-aggregation) matter even more there because cost often scales with data scanned.

**BI-specific techniques:** summary (aggregate) tables, materialised views, incremental models, BI tool extracts or caches, so dashboards don't re-scan raw data on every click.

## 3. Worked Example
SQLite query plan before and after adding an index on the ShopLite `orders` table:

```sql
EXPLAIN QUERY PLAN
SELECT order_id, total_amount FROM orders
WHERE customer_id = 3 AND order_date >= '2026-02-01';
```

Plan before an index: `SCAN orders`, every row is read.

```sql
CREATE INDEX idx_orders_cust_date ON orders(customer_id, order_date);

EXPLAIN QUERY PLAN
SELECT order_id, total_amount FROM orders
WHERE customer_id = 3 AND order_date >= '2026-02-01';
```

Plan after: `SEARCH orders USING INDEX idx_orders_cust_date (customer_id=? AND order_date>?)`. The engine jumps straight to customer 3's rows from February on.

Now a non-sargable version of the same filter:

```sql
EXPLAIN QUERY PLAN
SELECT order_id FROM orders
WHERE customer_id = 3 AND strftime('%Y', order_date) = '2026';
```

Plan: `SEARCH orders USING COVERING INDEX idx_orders_cust_date (customer_id=?)`: the index helps with `customer_id` only ("covering" because `order_id` is the rowid, already stored in the index); the wrapped date column can't use the index's second part. Rewrite as `order_date >= '2026-01-01' AND order_date < '2027-01-01'` to use both.

(Exact plan text varies between SQLite versions; these were produced with SQLite 3.50.)

Timing illustration in Python with 200,000 generated orders:

```python
import sqlite3, random, time

con = sqlite3.connect(":memory:")
con.execute("CREATE TABLE orders (order_id INTEGER PRIMARY KEY, customer_id INTEGER, total_amount REAL)")
random.seed(0)
con.executemany("INSERT INTO orders VALUES (?, ?, ?)",
                ((i, random.randint(1, 20000), random.uniform(10, 200)) for i in range(200000)))

def timed(sql):
    t = time.perf_counter()
    for c in range(1, 501):
        con.execute(sql, (c,)).fetchall()
    return time.perf_counter() - t

q = "SELECT SUM(total_amount) FROM orders WHERE customer_id = ?"
before = timed(q)
con.execute("CREATE INDEX idx_cust ON orders(customer_id)")
after = timed(q)
print(f"{before / after:.0f}x faster with the index")
```

On a typical laptop the indexed version is hundreds of times faster for these 500 lookups (the exact factor depends on the machine, so the output isn't shown).

## 4. Pitfalls
- **Indexing everything.** Each index slows inserts and updates and uses storage. Index for real query patterns.
- **Wrapping indexed columns in functions.** `WHERE strftime(...)`, `WHERE LOWER(email) = ...` usually skip the index. Rewrite as ranges or use expression indexes.
- **Wrong composite order.** An index on `(order_date, customer_id)` helps less for `customer_id = ?` queries. Put the equality-filtered column first.
- **Optimising without measuring.** Read the plan and time the query before and after.
- **`SELECT *` in dashboards.** Pulls unneeded columns on every refresh. Select what the visual needs.

## 5. Try It
1. Rewrite to be index-friendly: `SELECT * FROM orders WHERE strftime('%Y-%m', order_date) = '2026-03';`

<details><summary>Answer</summary>

`SELECT order_id, customer_id, total_amount FROM orders WHERE order_date >= '2026-03-01' AND order_date < '2026-04-01';` (select only needed columns, and use a range on the raw column so an index on `order_date` can be used).
</details>

## 6. Recall
Q: What does EXPLAIN QUERY PLAN show in SQLite?
A: How the engine will execute the query, for example whether it scans the whole table or searches using an index.

Q: What is the leftmost-prefix rule for composite indexes?
A: An index on (a, b) helps filters on a, or on a and b, but not on b alone.

Q: What makes a filter "sargable"?
A: It compares the raw column to values (e.g. a range) so an index can be used, instead of wrapping the column in a function.

Q: What is the cost of adding an index?
A: Extra storage and slower inserts, updates and deletes.

@@ 2 | MODULE | Popular Databases | Know the main relational engines | SHOULD
# Popular Databases

SQL is a standard, but every database engine speaks its own dialect, and each has its own strengths, licences and typical home. A BI analyst often queries two or three engines in one job: the shop runs on MySQL, the warehouse is PostgreSQL-flavoured, a finance system sits on Oracle, and quick local analysis happens in SQLite.

This section introduces four relational engines:
- **MySQL**: the web's workhorse, behind countless e-commerce sites.
- **PostgreSQL**: feature-rich and standards-friendly, popular for analytics and modern apps.
- **SQLite**: a database in a single file, embedded everywhere, perfect for learning.
- **Oracle**: the enterprise heavyweight in banks, telecoms and large ERP systems.

For each, you'll learn where it's used, its strengths, and the dialect differences that trip people up (date functions, string concatenation, `LIMIT` syntax, upserts). Features and versions change, so check the current documentation for your version.

**Shared analogy: English spoken in different countries.** British, American and Australian English share grammar and most words, but "boot", "pants" and date formats differ. SQL dialects are the same: learn the common core, then the local quirks.

@@ 3 | TOPIC | MySQL |  | SHOULD
# MySQL

## 1. In Simple Words
**Analogy: a reliable city bus.** It's everywhere, cheap to run, carries huge numbers of passengers on familiar routes, and nearly every driver knows how to operate it. It isn't the fanciest vehicle, but it gets the job done day after day.

| City bus | MySQL |
|---|---|
| Everywhere in the city | Most widely deployed open-source database for web apps |
| Many passengers, short trips | Many small, fast transactions (OLTP) |
| Familiar to every driver | Huge community, hosting support everywhere |
| Different bus companies, same model | Variants: MariaDB, Percona, cloud versions |

MySQL is an open-source relational database owned by Oracle Corporation, widely used for websites and e-commerce platforms (the classic LAMP stack: Linux, Apache, MySQL, PHP). Many shop platforms, WordPress/WooCommerce among them, run on MySQL, so it's a common BI **source**.

## 2. How It Works
**Key facts:**
- Storage engine **InnoDB** (default) provides transactions, row-level locking and foreign keys.
- Editions: Community (free, GPL) and commercial Enterprise. **MariaDB** is a community fork with high compatibility but growing differences.
- Managed cloud versions: Amazon RDS / Aurora MySQL, Azure Database for MySQL, Google Cloud SQL.
- Version 8.0 added window functions, CTEs (including recursive) and better JSON support; 8.4 is a long-term support release (verify current version).

**Dialect notes (vs SQLite and standard SQL):**

| Task | MySQL |
|---|---|
| Limit rows | `LIMIT 10` (also `LIMIT 10 OFFSET 20`) |
| Concatenate | `CONCAT(a, b)` (`||` means OR unless `PIPES_AS_CONCAT` mode is set) |
| Month bucket | `DATE_FORMAT(order_date, '%Y-%m')` |
| Date difference | `DATEDIFF(d2, d1)` (days) |
| Current date | `CURDATE()`, `NOW()` |
| Upsert | `INSERT ... ON DUPLICATE KEY UPDATE col = VALUES(col)` (newer versions prefer a row alias) |
| Identifier quoting | Backticks `` `order` `` |
| Boolean | `TINYINT(1)`; `TRUE` = 1 |
| Full outer join | Not supported; emulate with `LEFT JOIN ... UNION ... RIGHT JOIN` |
| Median | No built-in; use window functions |

**Things to watch:**
- **Case sensitivity:** string comparisons are case-insensitive under the default collations (`'Web' = 'web'` is true). Table-name case sensitivity depends on the operating system.
- **`ONLY_FULL_GROUP_BY`** mode (default since 5.7) rejects non-aggregated columns not in `GROUP BY`. Older setups without it returned arbitrary values.
- **Character set:** use `utf8mb4` for full Unicode (including emoji); the old `utf8` alias holds only 3-byte characters.
- **Analytics at scale:** MySQL is built for OLTP; heavy BI queries belong on a replica or a warehouse.

## 3. Worked Example
ShopLite's shop database runs on MySQL. Monthly delivered revenue by channel, plus a full-outer-join emulation comparing revenue with marketing spend. MySQL 8 syntax (not runnable in SQLite as written):

```sql
-- MySQL 8.0+
SELECT DATE_FORMAT(order_date, '%Y-%m') AS month,
       channel,
       COUNT(*)          AS orders,
       SUM(total_amount) AS revenue
FROM orders
WHERE status = 'delivered'
GROUP BY DATE_FORMAT(order_date, '%Y-%m'), channel
ORDER BY month, channel;

-- FULL OUTER JOIN emulation: months with revenue or spend or both
WITH rev AS (
  SELECT DATE_FORMAT(order_date, '%Y-%m') AS month, SUM(total_amount) AS revenue
  FROM orders WHERE status = 'delivered' GROUP BY 1
), sp AS (
  SELECT DATE_FORMAT(`date`, '%Y-%m') AS month, SUM(spend) AS spend
  FROM marketing_spend GROUP BY 1
)
SELECT rev.month, rev.revenue, sp.spend FROM rev LEFT JOIN sp ON sp.month = rev.month
UNION
SELECT sp.month, rev.revenue, sp.spend FROM rev RIGHT JOIN sp ON sp.month = rev.month;
```

Notes: `date` is backticked because it's a keyword-like name; `GROUP BY 1` refers to the first selected column (supported in MySQL, PostgreSQL and SQLite). On the ShopLite sample data the first query gives the same numbers as the SQLite version with `strftime('%Y-%m', ...)`: for example 2026-03 web, 2 orders, 210.0.

Upsert of a product cost update:

```sql
-- MySQL
INSERT INTO products (product_id, name, category, cost)
VALUES (12, 'Ceramic Mug', 'Kitchen', 3.20)
ON DUPLICATE KEY UPDATE cost = VALUES(cost);
```

## 4. Pitfalls
- **Case-insensitive comparisons surprise you.** `WHERE channel = 'WEB'` matches 'web'. Use a binary collation if case matters.
- **Using `||` for concatenation.** In default MySQL it's logical OR. Use `CONCAT`.
- **The old `utf8` charset.** Can't store emoji and some characters. Use `utf8mb4`.
- **Assuming FULL OUTER JOIN exists.** It doesn't; emulate with UNION.
- **Running BI on the primary.** Use a read replica or warehouse.

## 5. Try It
1. Translate to MySQL: `SELECT strftime('%Y-%m', order_date), julianday('2026-03-20') - julianday(order_date) FROM orders;`

<details><summary>Answer</summary>

`SELECT DATE_FORMAT(order_date, '%Y-%m'), DATEDIFF('2026-03-20', order_date) FROM orders;`
</details>

## 6. Recall
Q: What is InnoDB?
A: MySQL's default storage engine, providing transactions, row-level locking and foreign keys.

Q: How do you concatenate strings in MySQL?
A: With CONCAT(a, b); || is logical OR by default.

Q: How do you format a date as year-month in MySQL?
A: DATE_FORMAT(order_date, '%Y-%m').

Q: Which character set should MySQL use for full Unicode?
A: utf8mb4.

@@ 3 | TOPIC | PostgreSQL |  | SHOULD
# PostgreSQL

## 1. In Simple Words
**Analogy: a professional chef's kitchen.** Everything a serious cook could want is there: precise tools, specialist equipment, room to add your own gadgets. It takes a little more learning than a basic kitchen, but there's almost nothing you can't make.

| Chef's kitchen | PostgreSQL |
|---|---|
| Full set of professional tools | Rich SQL: window functions, CTEs, JSONB, arrays, full-text search |
| Add your own gadgets | Extensions (PostGIS, TimescaleDB, pgvector) |
| Follows classic technique | Strong SQL standards compliance |
| Community-run restaurant | Open source, community-governed (PostgreSQL licence) |

PostgreSQL ("Postgres") is an open-source, feature-rich relational database known for correctness, standards compliance and extensibility. It's popular both as an application database and for analytics, and several warehouses (Redshift, among others) started from a PostgreSQL base, so its dialect is widely useful.

## 2. How It Works
**Strengths:**
- Advanced SQL: window functions, CTEs, `FILTER` clause, `DISTINCT ON`, `LATERAL` joins, `GROUPING SETS`/`ROLLUP`/`CUBE`.
- Data types: `jsonb` (indexed binary JSON), arrays, ranges, `uuid`, `interval`, geospatial via PostGIS.
- Strict typing: `'5' + 1` style sloppiness is rejected, so errors surface early.
- MVCC concurrency: readers don't block writers.
- Extensions: TimescaleDB (time series), pgvector (vector search), Citus (distributed).
- Managed options: Amazon RDS / Aurora PostgreSQL, Azure Database for PostgreSQL, Google Cloud SQL / AlloyDB, Supabase, Neon.

**Dialect notes:**

| Task | PostgreSQL |
|---|---|
| Month bucket | `DATE_TRUNC('month', order_date)` (returns a timestamp) or `TO_CHAR(order_date, 'YYYY-MM')` |
| Date difference | `order_date2 - order_date1` (integer days for `date` type) |
| Concatenate | `a || b` or `CONCAT(a, b)` |
| Conditional count | `COUNT(*) FILTER (WHERE status = 'delivered')` |
| Median | `PERCENTILE_CONT(0.5) WITHIN GROUP (ORDER BY total_amount)` |
| First row per group | `SELECT DISTINCT ON (customer_id) ... ORDER BY customer_id, order_date` |
| Upsert | `INSERT ... ON CONFLICT (key) DO UPDATE SET ...` |
| Case-insensitive match | `ILIKE` |
| Cast | `x::numeric`, `'2026-03-01'::date` |
| Integer division | `5 / 2` = 2; use `5 / 2.0` or `::numeric` |

**Identifiers:** unquoted names are folded to lower case. `"OrderID"` with quotes is a different, case-sensitive name, a common source of "column does not exist" errors.

## 3. Worked Example
ShopLite's analytics database is PostgreSQL. Revenue summary by month with conditional counts, a median, and a ROLLUP total row (PostgreSQL syntax, not runnable in SQLite as written):

```sql
-- PostgreSQL
SELECT TO_CHAR(order_date, 'YYYY-MM')                          AS month,
       COUNT(*)                                                 AS orders,
       COUNT(*) FILTER (WHERE status = 'delivered')             AS delivered,
       SUM(total_amount) FILTER (WHERE status = 'delivered')    AS revenue,
       PERCENTILE_CONT(0.5) WITHIN GROUP (ORDER BY total_amount) AS median_amount
FROM orders
GROUP BY ROLLUP (TO_CHAR(order_date, 'YYYY-MM'))
ORDER BY month NULLS LAST;
```

Expected result on the ShopLite sample (`order_date` as a `date` column):

```text
month   | orders | delivered | revenue | median_amount
2026-01 | 2      | 2         | 94      | 47
2026-02 | 3      | 2         | 69      | 45
2026-03 | 3      | 2         | 210     | 60
(null)  | 8      | 6         | 373     | 52.5
```

The ROLLUP row (month NULL) is the grand total. The median uses all statuses (no filter), e.g. February has 45, 120, 24 → median 45.

First order per customer with `DISTINCT ON`:

```sql
-- PostgreSQL
SELECT DISTINCT ON (customer_id) customer_id, order_id, order_date
FROM orders
WHERE status = 'delivered'
ORDER BY customer_id, order_date;
```

Extracting from a `jsonb` column of app events: `SELECT payload->'customer'->>'country' FROM app_events;`

## 4. Pitfalls
- **Quoted mixed-case identifiers.** `"CustomerID"` must always be quoted exactly. Use lower_snake_case names.
- **Integer division.** `SUM(int_col) / COUNT(*)` truncates. Cast to `numeric`.
- **`DATE_TRUNC` returns a timestamp.** Format or cast to `date` for display.
- **Strict types.** Comparing text to numbers errors. Cast explicitly; it's a feature that catches bugs.
- **Long transactions in analytics sessions.** Idle open transactions hold back cleanup (VACUUM). Close sessions and use autocommit for ad-hoc queries.

## 5. Try It
1. Rewrite in PostgreSQL: `SELECT SUM(CASE WHEN channel='app' THEN 1 ELSE 0 END) FROM orders;`

<details><summary>Answer</summary>

`SELECT COUNT(*) FILTER (WHERE channel = 'app') FROM orders;` returns 3 on the sample.
</details>

## 6. Recall
Q: What does the FILTER clause do in PostgreSQL?
A: Restricts which rows an aggregate counts, e.g. COUNT(*) FILTER (WHERE status = 'delivered').

Q: How do you compute a median in PostgreSQL?
A: PERCENTILE_CONT(0.5) WITHIN GROUP (ORDER BY column).

Q: What does DISTINCT ON do?
A: Keeps the first row per group according to the ORDER BY, a PostgreSQL-specific shortcut.

Q: What is jsonb?
A: PostgreSQL's binary JSON type, which can be indexed and queried efficiently.

@@ 3 | TOPIC | SQLite |  | SHOULD
# SQLite

## 1. In Simple Words
**Analogy: a notebook in your pocket vs a library.** A library (server database) needs a building, staff and opening hours. A notebook (SQLite) is just there: no setup, works anywhere, perfect for personal use, though not for hundreds of people writing at once.

| Notebook | SQLite |
|---|---|
| A single physical notebook | A single database file (`shoplite.db`) |
| No librarian needed | Serverless: a library linked into the application |
| Fits in your pocket | Embedded in phones, browsers, apps |
| One writer at a time | Many readers, one writer at a time |

SQLite is a small, fast, self-contained SQL database engine stored in a single file. It's the most widely deployed database in the world (every smartphone and major browser includes it) and an ideal tool for learning SQL and for local analysis.

## 2. How It Works
**Key facts:**
- **Serverless:** no install or server process; the application reads and writes the file directly. Python ships the `sqlite3` module.
- **Public domain**, very stable file format.
- **Transactions are ACID**, even in a single file.
- **Concurrency:** many readers, one writer at a time (WAL mode improves this).
- Supports CTEs, window functions (3.25+), `RIGHT`/`FULL OUTER JOIN` (3.39+), JSON functions (built in by default since 3.38), upserts (3.24+), `STRICT` tables (3.37+), math functions such as `sqrt` (3.35+, if compiled in).

**Type system ("type affinity"):** SQLite is flexibly typed. A column declared `INTEGER` can store text; values have types, columns have preferences. Use `STRICT` tables to enforce types.

**Dates:** no date type; store ISO-8601 text (`'2026-03-05'`), or Unix time integers. Functions: `date()`, `datetime()`, `strftime()`, `julianday()`, `unixepoch()` (3.38+).

**Dialect notes:**

| Task | SQLite |
|---|---|
| Month bucket | `strftime('%Y-%m', order_date)` |
| Date difference (days) | `julianday(d2) - julianday(d1)` |
| Add days | `date(order_date, '+7 days')` |
| Concatenate | `a || b` |
| Conditional count | `SUM(status = 'delivered')` or `COUNT(*) FILTER (WHERE ...)` (3.30+) |
| Upsert | `INSERT ... ON CONFLICT(key) DO UPDATE SET ...` |
| Median / percentiles | No built-in; use window functions |
| Foreign keys | Off by default: `PRAGMA foreign_keys = ON;` |

**When to use it in BI:** learning and practising SQL, local analysis of CSV exports, prototyping models, small embedded dashboards, offline mobile apps. **When not to:** many concurrent writers, very large multi-user warehouses.

**Related:** DuckDB is an embedded database like SQLite but columnar and built for analytics, increasingly popular for local BI work on Parquet and CSV.

## 3. Worked Example
Load a ShopLite CSV export into SQLite from Python and analyse it, all in a few lines:

```python
import csv, io, sqlite3

csv_text = """order_id,customer_id,order_date,status,channel,total_amount
100,1,2026-01-10,delivered,web,64.0
101,2,2026-01-25,delivered,app,30.0
102,1,2026-02-03,delivered,web,45.0
103,3,2026-02-10,cancelled,web,120.0
104,4,2026-02-20,delivered,app,24.0
"""

con = sqlite3.connect(":memory:")          # or "shoplite.db" for a file
con.execute("""CREATE TABLE orders (order_id INTEGER PRIMARY KEY, customer_id INTEGER,
               order_date TEXT, status TEXT, channel TEXT, total_amount REAL) STRICT""")
rows = csv.DictReader(io.StringIO(csv_text))
con.executemany("""INSERT INTO orders VALUES (:order_id, :customer_id, :order_date,
                   :status, :channel, :total_amount)""", rows)

sql = """
SELECT strftime('%Y-%m', order_date) AS month,
       SUM(status = 'delivered') AS delivered,
       SUM(CASE WHEN status = 'delivered' THEN total_amount END) AS revenue,
       date(MAX(order_date), '+30 days') AS follow_up_by
FROM orders GROUP BY month ORDER BY month
"""
for row in con.execute(sql):
    print(row)
print(sqlite3.sqlite_version >= "3.37")
```

Output (with SQLite 3.37 or newer, needed for `STRICT`):

```text
('2026-01', 2, 94.0, '2026-02-24')
('2026-02', 2, 69.0, '2026-03-22')
True
```

The `STRICT` table converts the CSV's text values to INTEGER and REAL as it inserts them, and would reject a value like 'abc' in `total_amount`. (The last line compares version strings, which works here but isn't a general version check.)

## 4. Pitfalls
- **Assuming column types are enforced.** Without `STRICT`, a REAL column can hold text. Use `STRICT` or validate input.
- **Foreign keys silently ignored.** Run `PRAGMA foreign_keys = ON;` on each connection.
- **Inconsistent date formats.** '5/3/2026' won't work with date functions. Store ISO text.
- **Many concurrent writers.** Expect "database is locked" errors. Use WAL mode or a server database.
- **Version differences.** Features like `RIGHT JOIN`, `STRICT` and JSON `->>` depend on the SQLite version bundled with your Python. Check `sqlite3.sqlite_version`.

## 5. Try It
1. Write a SQLite query that returns, for each order, the date 14 days later and the weekday number of the order date (0 = Sunday). SQLite has no built-in weekday name.

<details><summary>Answer</summary>

`SELECT date(order_date, '+14 days'), strftime('%w', order_date) FROM orders;`
</details>

## 6. Recall
Q: What does "serverless" mean for SQLite?
A: There is no separate server process; the application reads and writes the database file directly through a library.

Q: How does SQLite store dates?
A: It has no date type; dates are stored as ISO text, Julian day numbers or Unix time integers and handled with date functions.

Q: How do you enforce column types in SQLite?
A: Declare the table STRICT (SQLite 3.37+).

Q: Are foreign keys enforced by default in SQLite?
A: No. You must run PRAGMA foreign_keys = ON on each connection.

@@ 3 | TOPIC | Oracle |  | SHOULD
# Oracle

## 1. In Simple Words
**Analogy: an ocean liner.** Huge, powerful, packed with features, built for long voyages with thousands of passengers and strict safety rules. Expensive to run, needs a trained crew, and changes course slowly, but it's what big institutions trust for critical journeys.

| Ocean liner | Oracle Database |
|---|---|
| Huge capacity, strict safety | Enterprise scale, high availability, security features |
| Trained crew | DBAs, specialised skills |
| Expensive tickets | Commercial licences, often priced per core with paid options |
| Big institutions' choice | Banks, telecoms, governments, large ERP systems |

Oracle Database is a commercial relational database from Oracle Corporation, long dominant in large enterprises. Many ERP and finance systems (Oracle E-Business Suite, JD Edwards, and others) run on it, so BI analysts in large companies often query it as a source.

## 2. How It Works
**Key facts:**
- Editions include Enterprise, Standard and the free Express/Free editions; Oracle Cloud offers Autonomous Database (verify current editions and names).
- Recent long-term releases include 19c and 23ai (verify current version).
- Language extensions: **PL/SQL** (procedural code: stored procedures, functions, packages).
- Strong features: partitioning, materialised views, analytic (window) functions since the late 1990s, flashback queries ("as of" a past time), Real Application Clusters for high availability.

**Dialect notes:**

| Task | Oracle |
|---|---|
| Limit rows | `FETCH FIRST 10 ROWS ONLY` (12c+); older: `WHERE ROWNUM <= 10` |
| Dummy table | `SELECT SYSDATE FROM dual` (23ai allows `SELECT` without `FROM`) |
| Month bucket | `TRUNC(order_date, 'MM')` or `TO_CHAR(order_date, 'YYYY-MM')` |
| Date type | `DATE` includes a time part (to the second) |
| Date difference | `d2 - d1` (days, may be fractional) |
| Add months | `ADD_MONTHS(d, 1)` |
| NULL replacement | `NVL(x, 0)` (also `COALESCE`) |
| Concatenate | `a || b` |
| Set difference | `MINUS` (`EXCEPT` accepted in 21c+) |
| Empty string | `''` is treated as NULL |
| Upsert | `MERGE INTO target USING source ON (...) WHEN MATCHED THEN UPDATE ... WHEN NOT MATCHED THEN INSERT ...` |
| Strings | `VARCHAR2` type |
| Date literal | `DATE '2026-03-01'` or `TO_DATE('2026-03-01', 'YYYY-MM-DD')` |

**Identifiers:** unquoted names are folded to UPPER case (opposite of PostgreSQL).

## 3. Worked Example
ShopLite's finance team uses an Oracle-based ERP. Top 3 delivered orders in March and a monthly summary (Oracle syntax, not runnable in SQLite):

```sql
-- Oracle 12c+
SELECT order_id, customer_id, total_amount
FROM orders
WHERE status = 'delivered'
  AND order_date >= DATE '2026-03-01'
  AND order_date <  DATE '2026-04-01'
ORDER BY total_amount DESC
FETCH FIRST 3 ROWS ONLY;

SELECT TO_CHAR(TRUNC(order_date, 'MM'), 'YYYY-MM') AS month,
       COUNT(*) AS orders,
       NVL(SUM(CASE WHEN status = 'delivered' THEN total_amount END), 0) AS revenue
FROM orders
GROUP BY TRUNC(order_date, 'MM')
ORDER BY TRUNC(order_date, 'MM');
```

On the ShopLite sample the first query returns orders 105 (150) and 107 (60): only two delivered orders exist in March. The second matches the SQLite monthly results (94, 69, 210).

Note the date range filter: because Oracle `DATE` values carry a time, `order_date = DATE '2026-03-05'` would miss an order at 14:30 that day. Ranges (`>=` start, `<` next day) are safe.

Upsert of product costs with `MERGE`:

```sql
-- Oracle
MERGE INTO products p
USING (SELECT 12 AS product_id, 3.20 AS cost FROM dual) s
ON (p.product_id = s.product_id)
WHEN MATCHED THEN UPDATE SET p.cost = s.cost
WHEN NOT MATCHED THEN INSERT (product_id, cost) VALUES (s.product_id, s.cost);
```

## 4. Pitfalls
- **Empty string is NULL.** `WHERE name = ''` never matches; `'' IS NULL` is true. Test with `IS NULL`.
- **DATE has a time part.** Equality on dates misses rows. Use ranges or `TRUNC(order_date)`.
- **`ROWNUM` with `ORDER BY`.** `WHERE ROWNUM <= 3 ORDER BY x` limits before sorting. Use `FETCH FIRST` or sort in a subquery.
- **Upper-case identifiers.** Quoted lower-case names (`"orders"`) differ from `ORDERS`. Avoid quoting.
- **Licensing.** Features like partitioning may be paid options. Check before relying on them in a design (verify with your DBA).

## 5. Try It
1. Translate to Oracle: `SELECT * FROM orders ORDER BY order_date DESC LIMIT 5;`

<details><summary>Answer</summary>

`SELECT * FROM orders ORDER BY order_date DESC FETCH FIRST 5 ROWS ONLY;` (12c+), or on older versions `SELECT * FROM (SELECT * FROM orders ORDER BY order_date DESC) WHERE ROWNUM <= 5;`
</details>

## 6. Recall
Q: How do you limit rows in modern Oracle?
A: FETCH FIRST n ROWS ONLY (12c and later); older versions use ROWNUM.

Q: What surprising thing does Oracle do with empty strings?
A: It treats '' as NULL.

Q: Why use date ranges instead of equality on Oracle DATE columns?
A: Oracle DATE includes a time component, so equality to a date literal misses rows with non-midnight times.

Q: What is PL/SQL?
A: Oracle's procedural extension to SQL for stored procedures, functions and packages.

Q: Which statement does Oracle use for upserts?
A: MERGE.
