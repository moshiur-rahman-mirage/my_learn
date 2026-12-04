@@ 1 | MODULE | Phase 3 — Data Modelling for Analytics | Dimensional models, fact types, slowly changing dimensions, Data Vault and the Meghna model |
# Phase 3: Data Modelling for Analytics

A good model makes the right queries easy and the wrong ones hard. For analytics the workhorse is the **dimensional model** (facts and dimensions), supported by techniques for history (slowly changing dimensions) and alternatives for the integration layer (Data Vault, normalised, one big table). You will model the Meghna Foods sales, inventory and production processes and check queries by running them.

```mermaid
erDiagram
    FACT_SALES }o--|| DIM_DATE : "sold on"
    FACT_SALES }o--|| DIM_PRODUCT : "of"
    FACT_SALES }o--|| DIM_REGION : "in"
    FACT_SALES }o--|| DIM_CUSTOMER : "to"
```

@@ 2 | MODULE | Dimensional modelling | Grain, star schemas, fact table types and slowly changing dimensions | MUST
# Dimensional modelling

The method (popularised by Ralph Kimball) has four steps: choose the business process, declare the **grain** (what one fact row means), choose the dimensions, choose the facts. Getting the grain wrong is the most expensive mistake, because everything else follows from it.

@@ 3 | TOPIC | Star schemas, grain and keys | Facts, dimensions, surrogate keys and why the grain comes first | MUST
# Star schemas, grain and keys

## 1. In Simple Words

**Analogy: a receipt and its reference cards.** The receipt line says "2 units, 160 taka" and points to cards that describe the product, the shop and the date. The receipt line is the fact; the cards are dimensions. A star is the receipt line in the middle with cards around it.

## 2. How It Works

- **Fact table:** measurements of a business event, with foreign keys to dimensions and numeric measures (qty, net_amount). Usually the largest table.
- **Dimension table:** descriptive context (product name, category, region), wide and small, used to filter, group and label.
- **Grain:** one sentence describing one row, for example "one sales order line per product per day per customer". Declare it first and never mix grains in one table.
- **Surrogate key:** a meaningless integer key in the warehouse (product_key) instead of the source's business key (SKU). Benefits: stable under source changes, supports history, smaller joins.
- **Degenerate dimension:** an identifier kept on the fact (order number) with no dimension table.
- **Conformed dimension:** one shared definition (same product dimension) across facts so numbers from different processes line up.
- **Snowflake:** normalising dimensions into sub-tables; usually unnecessary in modern engines.

Additivity: **additive** measures sum across all dimensions (qty), **semi-additive** across some (stock balances sum across warehouses but not across time), **non-additive** (ratios, prices) must be recomputed from additive parts.

Design rules: store facts at the lowest practical grain; prefer integer date keys and a date dimension with Dhaka calendar attributes (fiscal month, weekday, holiday flag); never store a computed ratio as the only value.

## 3. Worked Example

Meghna sales star (portable SQL, executed in SQLite):

```sql
create table dim_product(product_key integer primary key, sku text, name text, category text);
create table dim_region(region_key integer primary key, region text, division text);
create table dim_date(date_key int primary key, d text, month text);
create table fact_sales(date_key int, product_key int, region_key int, qty int, net_amount int);
```

Question: net sales and quantity by month, category and division.

```sql
select d.month, p.category, r.division, sum(f.qty) qty, sum(f.net_amount) net
from fact_sales f join dim_date d using(date_key)
join dim_product p using(product_key) join dim_region r using(region_key)
group by 1,2,3 order by 1,2,3;
```

Result for five sample facts:

```
2027-01  Dairy     Chattogram   60   4800
2027-01  Dairy     Dhaka       120  18000
2027-02  Beverage  Dhaka        50   5000
2027-02  Dairy     Dhaka        90   7200
```

Total net = 4,800 + 18,000 + 5,000 + 7,200 = 35,000, which equals the sum of the fact rows (8,000 + 4,800 + 10,000 + 5,000 + 7,200 = 35,000). A reconciliation like this belongs in every pipeline test.

Semi-additive check on stock snapshots: warehouse totals per day are 800 and 770 for the same SKU; summing across days gives 1,570, which is meaningless as stock. Use the latest snapshot or an average (785).

## 4. Pitfalls

- **Mixed grain** (order headers and lines in one fact). Split them.
- **Natural keys as joins** break when sources change. Use surrogate keys.
- **Summing semi-additive measures over time.** Use snapshots correctly.
- **Dimensions with many unrelated attributes.** Group into junk or mini-dimensions.
- **NULL foreign keys** in facts. Point them to an "Unknown" dimension row.

## 5. Try It

1. State the grain for a production fact: one row per what?
2. Which of price, qty, margin percent, stock on hand is additive?

<details><summary>Answer</summary>
One production fact row per production order per finished product per day (or per work order step). Qty is additive; price and margin percent are non-additive; stock on hand is semi-additive.
</details>

## 6. Recall

Q: What is the grain of a fact table?
A: A precise statement of what one fact row represents.

Q: Why use surrogate keys?
A: They are stable, small and allow history to be tracked independently of source keys.

Q: What is a semi-additive measure?
A: One that sums across some dimensions but not others, such as stock balance across warehouses but not across time.

@@ 3 | TOPIC | Fact table types: transaction, snapshot, accumulating | Three shapes for three kinds of questions | MUST
# Fact table types: transaction, snapshot, accumulating

## 1. In Simple Words

**Analogy: a diary, a photo album and a delivery tracking page.** The diary records every event as it happens (transaction). The photo album captures how things looked each day (periodic snapshot). The tracking page has one row per parcel, with each step's time filled in as it progresses (accumulating snapshot).

## 2. How It Works

| Type | One row per | Updates | Good for | Meghna example |
|---|---|---|---|---|
| Transaction | Event | Insert only | Detailed analysis, flexible rollups | Sales order line, stock move |
| Periodic snapshot | Entity per period | Insert each period | Levels over time, trends | Daily stock on hand per warehouse and SKU |
| Accumulating snapshot | Process instance | Updated as stages complete | Lead times and pipeline stages | Order to delivery: ordered, packed, dispatched, delivered dates |
| Factless fact | Event or coverage | Insert | Attendance, eligibility, "what did not happen" | Distributor visits, promotions in force |

Details:

- **Transaction facts** are sparse: a product that does not sell on a day has no row. Count zero days via a date spine.
- **Snapshot facts** are dense: a row for every warehouse-SKU-day even if unchanged; 200 SKU x 6 warehouses x 365 days = 438,000 rows a year, small. Alternatively store changes only and fill forward in queries.
- **Accumulating snapshot** has multiple date keys (ordered_date_key, packed_date_key, delivered_date_key) plus durations (order-to-delivery hours); unfilled stages point to a "not yet" date row.

Pick by question: "what was stock at close on 31 January?" needs a snapshot; "which orders took over 3 days to deliver?" needs an accumulating snapshot; "what was sold by hour?" needs transactions.

## 3. Worked Example

Stock snapshot rows (portable, executed):

```sql
select snap, sum(qty) from inv group by snap order by 1;
```

For MILK1L: 2027-01-01 gives W1 500 + W2 300 = 800; 2027-01-02 gives W1 450 + W2 320 = 770. Daily total fell by 30 even though W2 rose by 20, because W1 fell by 50: -50 + 20 = -30, matching 770 - 800.

Accumulating snapshot for an order DA-1041 (distributor app):

| Stage | Date | Hours from previous |
|---|---|---|
| Ordered | 2027-03-01 09:00 | none |
| Packed | 2027-03-01 17:00 | 8 |
| Dispatched | 2027-03-02 06:00 | 13 |
| Delivered | 2027-03-02 15:00 | 9 |

Order-to-delivery = 8 + 13 + 9 = 30 hours (2027-03-01 09:00 to 2027-03-02 15:00 is 30 hours). Average over all orders and the share beyond a 48-hour promise become fill-rate KPIs. The row is updated three times as stages complete, which is the defining behaviour.

## 4. Pitfalls

- **Only transaction facts for stock.** Rebuilding balances each time is slow and error-prone. Add snapshots.
- **Snapshotting everything daily.** Large and often unnecessary.
- **Accumulating snapshot for non-linear processes.** If steps vary wildly use event facts instead.
- **Missing zero rows.** Use a date spine for "no sales" days.
- **Late-arriving data** misplaces stage dates. Allow updates and record load time.

## 5. Try It

1. Pick the fact type for: cash collected, bank balance, loan approval pipeline.
2. Compute snapshot rows per year for 120 SKUs in 4 warehouses.

<details><summary>Answer</summary>
Cash collected: transaction; bank balance: periodic snapshot; loan pipeline: accumulating snapshot. Rows: 120 x 4 x 365 = 175,200.
</details>

## 6. Recall

Q: What distinguishes an accumulating snapshot fact?
A: One row per process instance, updated as each stage completes.

Q: Which fact type suits "stock at month end"?
A: A periodic snapshot.

Q: What is a factless fact table?
A: A fact that records events or coverage with no numeric measure, such as attendance or visits.

@@ 3 | TOPIC | Slowly changing dimensions | Type 1, 2 and 3 with a working SCD2 load | MUST
# Slowly changing dimensions

## 1. In Simple Words

**Analogy: an employee's address book entry.** If a customer moves, you can overwrite the address (you lose history), add a new dated row (you keep both), or add a "previous address" column (you keep one old value). Each is a different slowly changing dimension type.

## 2. How It Works

| Type | Behaviour | History | Use when |
|---|---|---|---|
| 0 | Never changes | Original only | Birth date, original sign-up channel |
| 1 | Overwrite | None | Corrections, attributes where history is not needed |
| 2 | Add a new row with validity dates and current flag | Full | Reports must reflect the attribute as it was at the time (customer tier, sales rep) |
| 3 | Add column for previous value | One step | Simple "before and after" |
| 6 | Hybrid of 1, 2, 3 | Full plus current | Both historical and current view needed |

**SCD2 mechanics:** the dimension has a surrogate key, the business key, tracked attributes, `valid_from`, `valid_to` (high date like 9999-12-31 for current) and `is_current`. Facts store the surrogate key that was current when the fact occurred, so historical facts keep their historical attributes.

Load algorithm: compare staging to current rows on tracked attributes; for changed keys, close the current row (set valid_to, is_current = 0) and insert a new row; for new keys, insert. Detect changes via comparison or a hash of tracked columns. Dates to use: the effective date of the change if known, otherwise the load time; document the choice. Late-arriving changes require inserting a row in the middle of history and re-pointing facts.

## 3. Worked Example

Customer C1 was Silver since 2026-01-01; on 2027-03-01 the ERP says Gold, and a new customer C2 appears as Silver. Portable SQL executed in SQLite:

```sql
update dim_customer set valid_to='2027-03-01', is_current=0
 where is_current=1 and exists (select 1 from stg
   where stg.cid=dim_customer.cid and stg.tier<>dim_customer.tier);
insert into dim_customer(cid,tier,valid_from,valid_to,is_current)
 select s.cid, s.tier, '2027-03-01','9999-12-31',1 from stg s
 where not exists (select 1 from dim_customer d where d.cid=s.cid and d.is_current=1);
```

Result:

```
(1, 'C1', 'Silver', '2026-01-01', '2027-03-01', 0)
(2, 'C1', 'Gold',   '2027-03-01', '9999-12-31', 1)
(3, 'C2', 'Silver', '2027-03-01', '9999-12-31', 1)
```

Order for C1 placed on 2027-02-15 keeps surrogate key 1, so a report of sales by tier counts it as Silver; an order on 2027-03-10 uses key 2 and counts as Gold. The order of statements matters: update first (closing rows) so the insert's not-exists test sees C1 has no current row. Both statements run in one transaction so a failure cannot leave C1 with no current row.

## 4. Pitfalls

- **SCD2 on every attribute.** Row explosion; track only attributes where history matters.
- **Using the current surrogate for old facts.** Look up by event date between valid_from and valid_to.
- **Overlapping validity ranges.** Add a constraint or test.
- **Timestamps in different zones.** Use one zone.
- **No transaction.** Partial loads corrupt history.

## 5. Try It

1. Which SCD type would you use for product category, sales rep territory and customer birth date?
2. Write the lookup that finds the dimension row valid on an order date.

<details><summary>Answer</summary>
Product category: type 2 if reports must reflect past classification, else type 1; territory: type 2; birth date: type 0 or 1 for corrections. Lookup: `where cid = ? and order_date >= valid_from and order_date < valid_to`.
</details>

## 6. Recall

Q: How does SCD type 2 preserve history?
A: By closing the old row and inserting a new row with validity dates, so facts link to the version valid at the time.

Q: What is type 1?
A: Overwriting the attribute, keeping no history.

Q: Why run the SCD2 update and insert in one transaction?
A: To avoid a state where a key has no current row if the load fails midway.

@@ 3 | TOPIC | Data Vault, 3NF and one big table | Choosing a model for the integration and serving layers | SHOULD
# Data Vault, 3NF and one big table

## 1. In Simple Words

**Analogy: a warehouse for incoming goods versus a shop display.** Incoming goods sit on labelled pallets by supplier and delivery date so nothing is lost and anything can be traced (Data Vault). The shop displays goods by theme so customers find things fast (star schema). A giant packed table is a pre-assembled gift box: quick to hand over, hard to rearrange (one big table).

## 2. How It Works

| Approach | Structure | Strength | Weakness |
|---|---|---|---|
| 3NF (Inmon style) | Normalised enterprise model | Single integrated truth, low redundancy | Many joins, slow for BI directly |
| Dimensional (Kimball) | Stars with conformed dimensions | Fast, understandable | Needs careful grain and conformance |
| Data Vault 2.0 | Hubs (business keys), links (relationships), satellites (descriptive history) | Auditable, handles many changing sources, parallel loading | More tables, needs marts on top |
| One big table (OBT) | Wide denormalised table | Simple for BI and ML | Duplication, hard to change, storage |

**Data Vault parts:** a **hub** stores unique business keys with load date and source; a **link** stores relationships between hubs; a **satellite** stores attributes with history, versioned by load date and hash difference. Raw vault keeps source data unchanged; the business vault adds rules; marts are built on top as stars.

When to choose: a mid-size company with a few stable sources (Meghna Foods) usually gets the best value from a staged layer plus Kimball marts. Data Vault pays off with many sources, strict audit needs and frequent source change, as in a bank integrating dozens of systems. OBT is a convenient serving format built from a star, not a replacement for modelling.

Practical rule: layer, do not choose one. Raw (as-is), integration (cleaned, keyed), marts (star or OBT).

## 3. Worked Example

Meghna customer data arrives from the ERP and the distributor app, each with its own ID. In Data Vault form:

| Table | Kind | Key columns |
|---|---|---|
| hub_customer | Hub | customer_hk (hash of business key), customer_bk, load_dts, record_source |
| sat_customer_erp | Satellite | customer_hk, load_dts, hash_diff, name, tier, credit_limit |
| sat_customer_app | Satellite | customer_hk, load_dts, hash_diff, phone, device |
| link_order_customer | Link | order_hk, customer_hk |

Analysis of cost: for 6 sources, 4 hubs, 5 links and 12 satellites there are 21 tables in the vault layer, against about 8 tables for a pure star over the same domain. Meghna's team of three engineers judges the extra tables not worth it today and records the decision: use staged raw plus conformed layer plus stars, revisit if sources exceed ten or auditors demand full source-level history. A hash key example in Python (SHA-256 of an upper-cased, trimmed business key) keeps the key deterministic across systems.

```python
import hashlib
def hk(*parts):
    return hashlib.sha256("|".join(str(p).strip().upper() for p in parts).encode()).hexdigest()
print(hk("c-1001")[:12])
```

## 4. Pitfalls

- **Adopting Data Vault for fashion.** It adds cost; justify with sources and audit needs.
- **Querying the vault directly from BI.** Build marts.
- **OBT as the only model.** Changes force full rebuilds and metrics diverge.
- **Hash collisions and inconsistent keys.** Standardise casing and delimiters.
- **Skipping naming standards.** Layers become unreadable.

## 5. Try It

1. Decide which approach fits a company with 3 sources and no audit needs.
2. Draw hub, link and satellites for product and order.

<details><summary>Answer</summary>
A small, stable landscape usually fits staging plus star schemas. For product and order: hub_product, hub_order, link_order_product, satellites for product attributes and order attributes.
</details>

## 6. Recall

Q: What are the three Data Vault table types?
A: Hubs for business keys, links for relationships and satellites for descriptive history.

Q: When does Data Vault pay off?
A: With many changing sources and strict audit or traceability needs.

Q: Why build marts on top of a vault?
A: BI users need simple, fast schemas; the vault is for integration and audit.

@@ 3 | TOPIC | Modelling the Meghna Foods marts | Sales, inventory and production stars with conformed dimensions | MUST
# Modelling the Meghna Foods marts

## 1. In Simple Words

**Analogy: one town map used by three delivery services.** Sales, stock and production each have their own routes but all use the same street names (conformed dimensions). That is why a product or date means the same thing in every report.

## 2. How It Works

Bus matrix (processes against conformed dimensions):

| Process (fact) | Date | Product | Customer | Region or warehouse | Plant line |
|---|---|---|---|---|---|
| Sales order line (transaction) | x | x | x | x | |
| Stock snapshot (periodic) | x | x | | x | |
| Production output (transaction) | x | x | | | x |
| Order fulfilment (accumulating) | x | x | x | x | |
| Targets (aggregate grain) | x (month) | x (category) | | x | |

Steps:
1. Define each fact's grain and measures.
2. Build conformed dimensions once: product (SCD2 on category and pack size), customer (SCD2 on tier and territory), date (Dhaka calendar, fiscal months, holiday flags), region and warehouse.
3. Handle **currency**: store amount in transaction currency and BDT with the exchange rate used and the rate date; Meghna also trades in USD and EUR. Do not compute BDT later from today's rate.
4. Handle **targets** at a coarser grain: do not join them to the sales fact row by row; aggregate both to month, region and category first (drill-across).
5. Add data quality checks and a reconciliation to the ERP total.

Naming: `dim_` and `fact_` prefixes, `_key` for surrogate keys, `_bk` for business keys.

## 3. Worked Example

Measures and grain:

| Fact | Grain | Measures |
|---|---|---|
| fact_sales | Order line | qty, gross_amount_bdt, discount_bdt, net_amount_bdt, vat_bdt, amount_txn, currency_key, fx_rate |
| fact_stock_daily | Warehouse, SKU, day | qty_on_hand, qty_reserved, value_bdt |
| fact_production | Production order, day | qty_planned, qty_good, qty_scrap, machine_hours |

Derived KPIs computed at query time from additive parts: scrap rate = qty_scrap / (qty_good + qty_scrap); stock cover days = qty_on_hand / average daily sales over 30 days.

Numeric check: a line of 100 units of USD-priced juice at USD 1.20, fx rate 110 BDT per USD on the order date: amount_txn = 120.00 USD, net_amount_bdt = 120 x 110 = 13,200. Production example: 9,500 good and 500 scrap gives scrap rate 500/10,000 = 5 percent. Do not average daily scrap rates; sum scrap and total over the period, then divide, so large batches weigh correctly. Drill-across report: sales actual versus target by month and category joins two aggregated result sets on conformed month, category and region, never the raw facts.

```mermaid
erDiagram
    DIM_DATE ||--o{ FACT_SALES : ""
    DIM_PRODUCT ||--o{ FACT_SALES : ""
    DIM_CUSTOMER ||--o{ FACT_SALES : ""
    DIM_DATE ||--o{ FACT_STOCK_DAILY : ""
    DIM_PRODUCT ||--o{ FACT_STOCK_DAILY : ""
    DIM_WAREHOUSE ||--o{ FACT_STOCK_DAILY : ""
    DIM_PRODUCT ||--o{ FACT_PRODUCTION : ""
    DIM_LINE ||--o{ FACT_PRODUCTION : ""
```

## 4. Pitfalls

- **Separate product dimensions per mart.** Conform them.
- **Converting currency at report time with today's rate.** Store the rate used.
- **Joining facts directly** (fan-out). Aggregate first.
- **Averaging ratios.** Recompute from totals.
- **Ignoring VAT treatment.** State whether amounts include VAT and apply the rule consistently (verify tax rules with finance).

## 5. Try It

1. Add a purchasing process to the bus matrix.
2. Compute scrap rate for 38,000 good and 2,000 scrap.

<details><summary>Answer</summary>
Purchasing fits date, product (material), supplier and warehouse dimensions. Scrap rate = 2,000/40,000 = 5 percent.
</details>

## 6. Recall

Q: What is a bus matrix?
A: A grid of business processes against conformed dimensions that plans a consistent warehouse.

Q: Why aggregate before joining two facts?
A: To avoid fan-out duplication that inflates measures.

Q: Why store the exchange rate with the fact?
A: So historical BDT amounts remain reproducible and not affected by later rate changes.
