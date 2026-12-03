@@ 1 | MODULE | Phase 4 — Data Preparation & Analysis | Clean, explore and transform data | 
# Phase 4: Data Preparation & Analysis

Analysts often say that 60–80% of the job is getting data ready. The exact share varies, but the point holds: a dashboard built on dirty data is a confident lie. This phase teaches you to make ShopLite's raw tables trustworthy, explore them, and reshape them for reporting.

It has three parts:

1. **Data Cleaning**: the four classic problems (inconsistent formats, missing values, duplicates, outliers) and how to decide what to do about each.
2. **Tools for Data Cleaning**: the same fixes done in Excel, SQL, pandas and R's dplyr, so you can work in whatever tool your team uses.
3. **Analysis**: exploratory data analysis (EDA) to understand the data before you report on it, and the transformations (aggregating, pivoting, binning, joining) that turn raw rows into report-ready tables.

Every topic uses the ShopLite tables: `orders`, `order_items`, `customers`, `products` and `marketing_spend`. Prerequisites: Phase 2 (mean, median, IQR) and Phase 3 (SQL basics).

@@ 2 | MODULE | Data Cleaning | Make data trustworthy | MUST
# Data Cleaning

Cleaning is the step where you decide which rows and values you trust and fix the ones you can. Think of a restaurant kitchen before service: vegetables are washed, trimmed and cut to the same size so every plate comes out consistent. Skip it and the best recipe still fails.

The four topics follow the order you usually work in:

- **Standardisation**: make the same thing look the same ("UK", "U.K.", "united kingdom" become one value).
- **Missing Values**: find gaps, understand why they exist, then drop, fill or flag them.
- **Duplicates**: remove repeated records without deleting real repeat purchases.
- **Outliers**: spot extreme values and decide whether they are errors or real events.

Standardise first, because duplicates and missing values are hard to see while "Web", "web " and "WEB" still count as three different channels. Always keep the raw data untouched and write your cleaning as repeatable steps (a script, a query or a Power Query recipe), never as manual edits.

@@ 3 | TOPIC | Standardisation |  | MUST
# Standardisation

## 1. In Simple Words
**Analogy: sorting a pile of coins from different countries before you count them.** If you add a euro, a dollar and a pound as "3 coins", the total is meaningless. You first convert everything to one currency.

| Coins | Data |
|---|---|
| Different currencies | Different formats for the same thing ("UK", "U.K.", "gb") |
| Exchange rate table | A mapping table or rule |
| Counting only after converting | Grouping and joining only after standardising |

Standardisation means making values that mean the same thing look the same: one spelling, one case, one date format, one unit. Without it, a `GROUP BY country` splits the UK into four rows and every total is wrong.

## 2. How It Works
Common kinds of inconsistency and their fixes:

| Problem | Example in ShopLite | Fix |
|---|---|---|
| Whitespace | `"web "`, `" app"` | Trim leading and trailing spaces |
| Case | `"Web"`, `"WEB"` | Lower-case (or upper-case) everything |
| Synonyms and typos | `"UK"`, `"U.K."`, `"United Kingdom"` | Mapping table to a standard code (ISO 3166 `GB`) |
| Date formats | `03/04/2025` (is it 3 April or 4 March?) | Parse with an explicit format, store as ISO `YYYY-MM-DD` |
| Units | weight in g and kg, money in USD and EUR | Convert to one unit; keep the original in another column |
| Number formats | `"1,250.00"`, `"$40"` | Strip symbols, convert to numeric type |
| Booleans | `"Y"`, `"yes"`, `"1"`, `"true"` | Map to a real boolean |
| Data types | `order_id` stored as text with leading zeros | Decide one type and cast consistently |

A reliable process:

1. **Profile** each text column: list distinct values and counts (`value_counts()` in pandas, `SELECT col, COUNT(*) ... GROUP BY col` in SQL). The messy variants jump out.
2. **Apply cheap rules first**: trim, lower-case, remove punctuation.
3. **Map what is left** with a lookup table (`raw_value → standard_value`). Store it as a file or table so it is reviewable and reusable.
4. **Validate**: after cleaning, the distinct list should contain only allowed values. Anything else is flagged, not silently passed through.
5. **Document** the rules so the next refresh does the same thing.

Standards worth knowing: ISO 8601 for dates (`2025-04-03`), ISO 3166 for country codes (`GB`, `US`, `DE`), ISO 4217 for currencies (`USD`, `EUR`). Using a published standard means your data joins cleanly with other teams' data.

## 3. Worked Example
ShopLite's `customers` export has messy `country` values and the `orders` export has messy `channel` values.

```python
import pandas as pd

customers = pd.DataFrame({
    "customer_id": [1, 2, 3, 4, 5, 6],
    "country": ["UK", "u.k.", " United Kingdom", "USA", "us", "Germany "],
})
orders = pd.DataFrame({
    "order_id": [101, 102, 103, 104],
    "channel": ["Web", "web ", "APP", "App"],
    "order_date": ["03/04/2025", "15/04/2025", "01/05/2025", "20/05/2025"],
})

# 1. cheap rules: trim, lower-case, drop dots
key = customers["country"].str.strip().str.lower().str.replace(".", "", regex=False)

# 2. mapping table to ISO 3166 codes
country_map = {"uk": "GB", "united kingdom": "GB", "usa": "US", "us": "US", "germany": "DE"}
customers["country_code"] = key.map(country_map)

orders["channel"] = orders["channel"].str.strip().str.lower()
orders["order_date"] = pd.to_datetime(orders["order_date"], format="%d/%m/%Y")

print(customers["country_code"].value_counts().to_string())
print(orders["channel"].value_counts().to_string())
print(orders["order_date"].dt.strftime("%Y-%m-%d").tolist())
print("unmapped:", customers["country_code"].isna().sum())
```

Output:

```text
country_code
GB    3
US    2
DE    1
channel
web    2
app    2
['2025-04-03', '2025-04-15', '2025-05-01', '2025-05-20']
unmapped: 0
```

Six raw spellings became three clean codes, and the explicit `format="%d/%m/%Y"` guarantees `03/04/2025` is read as 3 April. The `unmapped` check is the validation step: if a new spelling such as `"Deutschland"` appears next month, it shows up as a missing code instead of slipping through.

## 4. Pitfalls
- **Letting the tool guess date formats.** Automatic parsing may read `03/04` as March 4 for some rows and April 3 for others. Always pass an explicit format.
- **Overwriting the original column.** Keep `country_raw` next to `country_code` so you can audit and fix the mapping later.
- **Hard-coding fixes in one report.** If the rule lives only in one Power BI visual, every other report stays dirty. Clean once, upstream.
- **Mapping silently to "Other".** Unknown values should be flagged for review; dumping them into "Other" hides new problems.
- **Ignoring units.** Summing amounts in two currencies gives a number that looks fine and is wrong. Convert first, with a dated exchange rate.

## 5. Try It
1. ShopLite's `customers.segment` column contains `"Consumer"`, `"consumer "`, `"CONS"`, `"Business"`, `"biz"`, `"B2B"`. Write the cleaning rule and mapping table to produce two values: `consumer` and `business`.
2. A supplier sends product weights as `"1.2kg"`, `"800 g"`, `"0.5 KG"`. Describe the steps to get a numeric `weight_g` column.

<details><summary>Answer</summary>

1. Trim and lower-case first, giving `consumer`, `cons`, `business`, `biz`, `b2b`. Then map: `{"consumer": "consumer", "cons": "consumer", "business": "business", "biz": "business", "b2b": "business"}`. Finally check that no row is unmapped.
2. Lower-case and remove spaces (`1.2kg`, `800g`, `0.5kg`); split the number from the unit with a regex such as `(\d+\.?\d*)(kg|g)`; multiply by 1000 when the unit is `kg`; store the result as a float in `weight_g` and keep the raw text.
</details>

## 6. Recall
Q: What does data standardisation mean?
A: Making values that mean the same thing look the same, such as one spelling, case, date format and unit, so grouping and joining give correct results.

Q: Why should you keep a mapping table instead of writing many replace statements?
A: A mapping table is reviewable, reusable across reports, and easy to extend when a new variant appears.

Q: Which ISO standards cover dates, countries and currencies?
A: ISO 8601 for dates, ISO 3166 for country codes and ISO 4217 for currency codes.

Q: How do you catch new messy values after the cleaning rules are written?
A: Validate the output against the allowed list and flag anything unmapped instead of passing it through or labelling it "Other".

@@ 3 | TOPIC | Missing Values |  | MUST
# Missing Values

## 1. In Simple Words
**Analogy: a class register with some empty boxes.** A blank next to a student's name could mean they were absent, the teacher forgot to mark it, or the student had not joined the class yet. Each reason calls for a different action, and you cannot treat all blanks as "absent".

| Class register | Data |
|---|---|
| Empty box | A null / NaN / blank value |
| The reason it is empty | The missingness mechanism |
| Asking the teacher | Asking the data owner or checking the source system |
| Writing "absent" in pencil | Filling (imputing) and flagging that you did |

Missing values are gaps in your data. Before you fix them, find out *why* they are missing, because the reason decides whether dropping or filling them will bias your numbers.

## 2. How It Works
**How missing values show up.** True nulls (`NULL` in SQL, `NaN`/`None` in pandas), but also disguised ones: empty strings, `"N/A"`, `"unknown"`, `0`, `-1`, `1900-01-01`. Convert the disguised ones to real nulls first, or your counts will miss them.

**Why data goes missing (the three mechanisms):**

| Mechanism | Meaning | ShopLite example | Safe to drop? |
|---|---|---|---|
| MCAR: missing completely at random | Gap has nothing to do with any value | A logging bug lost 2% of `channel` values at random | Usually yes, you only lose sample size |
| MAR: missing at random | Gap depends on *other* observed columns | `channel` is blank mostly for orders placed by phone | Risky; fill using the related column |
| MNAR: missing not at random | Gap depends on the missing value itself | Customers with very high income skip the income question | No; dropping biases results |

**Options for handling:**

| Strategy | When to use | Watch out |
|---|---|---|
| Drop rows | Few rows affected, MCAR | Can shrink data or bias it if not MCAR |
| Drop column | Mostly empty and not important | You lose the column for everyone |
| Fill with a constant | Category with meaning, e.g. `"unknown"` channel | Must not pretend to be a real value |
| Fill with mean / median | Numeric, roughly symmetric (mean) or skewed (median) | Shrinks variance, hides uncertainty |
| Fill by group | Value depends on a category, e.g. median price per category | Needs enough rows per group |
| Forward / back fill | Time series where the last value still holds (stock level) | Wrong for things that change every period |
| Derive from other columns | `total_amount = SUM(qty * unit_price)` from `order_items` | Best option when possible |
| Flag | Always, alongside any fill | Add `is_imputed` so you can filter later |

**Rule of thumb:** report the missing rate per column before and after cleaning, and never fill a value that changes the answer to the business question without saying so.

## 3. Worked Example
ShopLite's `orders` extract has gaps in `channel` and `total_amount`.

```python
import pandas as pd
import numpy as np

orders = pd.DataFrame({
    "order_id": [1, 2, 3, 4, 5, 6],
    "channel": ["web", "N/A", "app", "web", None, "app"],
    "total_amount": [52.0, 18.5, np.nan, 40.0, 75.0, np.nan],
})
items = pd.DataFrame({
    "order_id": [3, 3, 6],
    "qty": [2, 1, 3],
    "unit_price": [10.0, 9.5, 12.0],
})

# 1. turn disguised missing values into real ones
orders["channel"] = orders["channel"].replace("N/A", np.nan)
print(orders.isna().sum().to_string())

# 2. derive total_amount from order_items where possible
items["line_total"] = items["qty"] * items["unit_price"]
derived = items.groupby("order_id")["line_total"].sum()
orders["amount_imputed"] = orders["total_amount"].isna()
orders["total_amount"] = orders["total_amount"].fillna(orders["order_id"].map(derived))

# 3. fill the category with an explicit label
orders["channel"] = orders["channel"].fillna("unknown")
print(orders.to_string(index=False))
```

Output:

```text
order_id        0
channel         2
total_amount    2
 order_id channel  total_amount  amount_imputed
        1     web          52.0           False
        2 unknown          18.5           False
        3     app          29.5            True
        4     web          40.0           False
        5 unknown          75.0           False
        6     app          36.0            True
```

Without step 1, `isna()` would report only one missing channel. Step 2 recovers the true amounts (2×10 + 1×9.5 = 29.5 and 3×12 = 36.0) instead of guessing with a mean, and `amount_imputed` keeps the audit trail.

## 4. Pitfalls
- **Counting only true nulls.** `"N/A"`, `""` and `0` placeholders hide in text and numeric columns. Profile distinct values first.
- **Filling revenue with the mean.** It invents money and flattens variation. Derive from detail tables or leave the gap and report it.
- **Treating a meaningful blank as missing.** An empty `cancel_date` on a delivered order is correct, not missing. Ask what a blank means in the source system.
- **Dropping rows with `dropna()` on the whole table.** One empty optional column can wipe half your rows. Drop on the columns that matter: `dropna(subset=["total_amount"])`.
- **AVG in SQL ignores NULLs.** `AVG(total_amount)` divides by non-null rows only. That is often what you want, but know it, and use `COALESCE` deliberately when a null should count as zero.

## 5. Try It
1. 30% of ShopLite customers have no `segment`, and almost all of them signed up before the field was added in 2023. Which mechanism is this, and what would you do?
2. Write the pandas line that fills missing `products.cost` with the median cost of the same `category`.

<details><summary>Answer</summary>

1. MAR: the gap depends on another observed column (`signup_date`). Don't drop these customers (you would lose all older customers). Label them `"unknown"` and, if the segment matters, infer it from behaviour (for example order size) with a flag.
2. `products["cost"] = products["cost"].fillna(products.groupby("category")["cost"].transform("median"))`
</details>

## 6. Recall
Q: What are the three missingness mechanisms?
A: MCAR (unrelated to any value), MAR (depends on other observed columns) and MNAR (depends on the missing value itself).

Q: Why convert placeholders like "N/A" or -1 before counting missing values?
A: Tools only count true nulls, so disguised missing values make the data look more complete than it is.

Q: What is the best way to fill a missing order total in ShopLite?
A: Derive it from `order_items` as the sum of qty times unit_price, and flag it as imputed.

Q: Why add an "is_imputed" flag when you fill values?
A: So anyone can see which values are estimates and filter them out or test how much they change the result.

@@ 3 | TOPIC | Duplicates |  | MUST
# Duplicates

## 1. In Simple Words
**Analogy: a wedding guest list merged from the bride's and groom's families.** "Aunt Mary Smith" appears twice, once as "Mary Smith" and once as "M. Smith". If you don't merge them, you order one dinner too many. But two different guests can share a name, so you check the address before merging.

| Guest list | Data |
|---|---|
| Same guest written twice | Duplicate record |
| Checking address before merging | Choosing the right key columns |
| "Mary Smith" vs "M. Smith" | Fuzzy (near) duplicate |
| Two real Mary Smiths | Legitimate repeat that must stay |

A duplicate is the same real-world event or entity recorded more than once. Duplicates inflate counts and sums: one order loaded twice doubles its revenue.

## 2. How It Works
**Types of duplicates:**

| Type | Example | How to find |
|---|---|---|
| Exact | Same row loaded twice by a retried ETL job | All columns identical |
| Key duplicate | Two rows with `order_id = 1042`, one with an updated status | Same business key, different other values |
| Fuzzy | `"Jon Smith, jon@x.com"` and `"John Smith, JON@X.COM"` | Standardise first, then match; or similarity scores |
| Join-created | Joining `orders` to a table with several rows per order | Row count grows after a join ("fan-out") |

**Steps:**

1. **Define the grain.** What should one row represent? In `orders`, one order (`order_id`). In `order_items`, one product per order (`order_id, product_id`). In `marketing_spend`, one channel per day.
2. **Test uniqueness** on that key: `COUNT(*)` vs `COUNT(DISTINCT key)`. If they differ, you have duplicates.
3. **Decide which copy wins.** Usual rules: the latest update, the most complete row, or the record from the most trusted system.
4. **Remove or merge** with a repeatable rule, such as `ROW_NUMBER()` in SQL or `drop_duplicates(keep=...)` in pandas.
5. **Prevent** recurrence: primary keys or unique constraints in the database, and idempotent loads (re-running a load does not add rows).

**Not every repeat is a duplicate.** A customer buying the same mug twice on the same day gives two orders with different `order_id` values. Removing "identical-looking" rows without a key would delete real sales.

## 3. Worked Example
A retried load put some ShopLite orders in the staging table twice, and order 2 was later updated from `pending` to `shipped`. Keep the latest version of each order. This runs in SQLite, PostgreSQL and MySQL 8+.

```sql
CREATE TABLE stg_orders (order_id INT, status TEXT, total_amount REAL, loaded_at TEXT);
INSERT INTO stg_orders VALUES
 (1, 'delivered', 52.0, '2025-05-01 08:00'),
 (1, 'delivered', 52.0, '2025-05-01 09:00'),
 (2, 'pending',   18.5, '2025-05-01 08:00'),
 (2, 'shipped',   18.5, '2025-05-02 08:00'),
 (3, 'delivered', 40.0, '2025-05-01 08:00');

-- 1. test the grain
SELECT COUNT(*) AS row_count, COUNT(DISTINCT order_id) AS distinct_orders FROM stg_orders;

-- 2. keep the most recently loaded row per order
WITH ranked AS (
  SELECT *, ROW_NUMBER() OVER (PARTITION BY order_id ORDER BY loaded_at DESC) AS rn
  FROM stg_orders
)
SELECT order_id, status, total_amount FROM ranked WHERE rn = 1 ORDER BY order_id;
```

Result:

| row_count | distinct_orders |
|---|---|
| 5 | 3 |

| order_id | status | total_amount |
|---|---|---|
| 1 | delivered | 52.0 |
| 2 | shipped | 18.5 |
| 3 | delivered | 40.0 |

Revenue before deduplication: 52 + 52 + 18.5 + 18.5 + 40 = 181. After: 110.5. The duplicate rows inflated revenue by 64%. The pandas equivalent is `df.sort_values("loaded_at").drop_duplicates("order_id", keep="last")`.

## 4. Pitfalls
- **Using `SELECT DISTINCT` as a fix.** It only removes rows identical in every column, so the two versions of order 2 survive. Deduplicate on the key with a rule.
- **Deduplicating without a key.** Dropping rows that "look the same" can delete legitimate repeat purchases. Always define the grain first.
- **Join fan-out.** Joining `orders` to `order_items` and then summing `orders.total_amount` counts each order once per item. Aggregate items first, then join.
- **Fuzzy matching before standardising.** `"JON@X.COM"` and `"jon@x.com"` look different until you lower-case. Standardise, then match.
- **Fixing it only once.** If the load is not idempotent, duplicates return tomorrow. Add a unique constraint or a merge (upsert) step.

## 5. Try It
1. In ShopLite, `SELECT COUNT(*), COUNT(DISTINCT order_id) FROM orders` returns 10,240 and 10,240, but after joining to `order_items` your revenue is 2.3 times too high. What happened?
2. Write the pandas code that keeps one row per `customer_id` in a customers table, preferring the row with the most recent `signup_date`.

<details><summary>Answer</summary>

1. Join fan-out: each order matches several item rows, so `total_amount` is repeated once per item. Either sum `qty * unit_price` from `order_items`, or aggregate items per order before joining.
2. `customers.sort_values("signup_date").drop_duplicates("customer_id", keep="last")`
</details>

## 6. Recall
Q: What is the first step before removing duplicates?
A: Define the grain, meaning what one row should represent, and its key columns.

Q: How do you test whether a table has duplicate keys in SQL?
A: Compare `COUNT(*)` with `COUNT(DISTINCT key)`; if they differ, some keys repeat.

Q: Why is SELECT DISTINCT often not enough to deduplicate?
A: It only removes rows identical in every column, so updated versions of the same record survive.

Q: What is join fan-out?
A: When a join matches several rows per key, repeating values such as order totals and inflating sums.

@@ 3 | TOPIC | Outliers |  | MUST
# Outliers

## 1. In Simple Words
**Analogy: a bathroom scale that says 4 kg one morning.** You don't log it as your weight; the battery is dying. But if a friend steps on and it says 140 kg, that might be completely real. An extreme number is a question, not an automatic error.

| Bathroom scale | Data |
|---|---|
| Reading far from normal | Outlier |
| Dead battery | Data error (typo, unit mix-up, test record) |
| Heavy friend | Genuine extreme value (a real bulk order) |
| Deciding which it is | Investigating before removing |

An outlier is a value far from most of the others. Some are mistakes to fix, some are the most interesting rows in your data. Your job is to detect them, investigate, and handle them consistently.

## 2. How It Works
**Detection methods:**

| Method | Rule | Good for | Weakness |
|---|---|---|---|
| IQR fences (Tukey) | Below Q1 − 1.5×IQR or above Q3 + 1.5×IQR | Skewed data like order values; robust | Flags many points in long-tailed data |
| Z-score | \|x − mean\| / std > 3 | Roughly normal data | Mean and std are themselves pulled by outliers |
| Modified z-score | Uses median and MAD; flag if > 3.5 | Robust alternative to z-score | Less familiar to stakeholders |
| Business rules | `qty <= 0`, `total_amount > 10000`, `order_date` in the future | Impossible values | Needs domain knowledge |
| Visual | Box plot, histogram, scatter plot | Seeing shape and clusters | Manual |

**Deciding what to do:**

| Cause | Example | Action |
|---|---|---|
| Entry or unit error | Price entered as 4500 instead of 45.00 | Fix if the right value is known, else set to null |
| Test or internal record | `customer_id = 0`, staff test orders | Remove, and add a filter upstream |
| Genuine but rare | A hotel ordering 300 towels | Keep; report it separately or use robust statistics |
| Different population | Wholesale orders in a retail dataset | Segment them out and analyse separately |

**Handling options for genuine extremes:** keep them and report the **median** alongside the mean; **cap** (winsorise) at a percentile such as the 99th for modelling; or **log-transform** for charts and regressions. Never delete real business events just because they make the chart ugly; finance will notice the missing revenue.

## 3. Worked Example
Flag unusual ShopLite order totals with IQR fences.

```python
import pandas as pd

orders = pd.DataFrame({
    "order_id": range(1, 11),
    "total_amount": [35, 42, 48, 51, 55, 58, 62, 70, 4500, -20],
})

q1 = orders["total_amount"].quantile(0.25)
q3 = orders["total_amount"].quantile(0.75)
iqr = q3 - q1
low, high = q1 - 1.5 * iqr, q3 + 1.5 * iqr
print(f"Q1={q1}, Q3={q3}, IQR={iqr}, fences=({low}, {high})")

orders["outlier"] = ~orders["total_amount"].between(low, high)
print(orders[orders["outlier"]].to_string(index=False))
print("mean all:", orders["total_amount"].mean(), "median all:", orders["total_amount"].median())
```

Output:

```text
Q1=43.5, Q3=61.0, IQR=17.5, fences=(17.25, 87.25)
 order_id  total_amount  outlier
        9          4500     True
       10           -20     True
mean all: 490.1 median all: 53.0
```

Investigation: order 10 is a refund recorded as a negative order (move it to a returns table). Order 9 turns out to be a real office bulk purchase. It stays in revenue, but the "typical order" KPI should use the median (53.0), because the mean (490.1) describes no real customer.

## 4. Pitfalls
- **Deleting every flagged point.** IQR and z-score find unusual values, not wrong ones. Investigate before you remove.
- **Using z-scores on skewed data.** Order values are right-skewed; one huge order inflates the standard deviation and hides itself. Prefer IQR or a modified z-score.
- **Checking only one column.** A 1-unit order of £900 may be normal for a sofa but an error for a mug. Check outliers within groups (per category).
- **Not documenting the rule.** If one analyst caps at the 99th percentile and another doesn't, their numbers never match. Write the rule down.
- **Forgetting low-side outliers.** Negative quantities, zero prices and dates in 1900 are outliers too.

## 5. Try It
1. ShopLite's daily `marketing_spend` for the email channel is about $200 every day, except one day at $20,000. List three possible explanations and how you would check each.
2. For order totals 20, 25, 30, 32, 35, 38, 40, 300 (Q1 = 28.75, Q3 = 38.5), compute the IQR fences and say which values are flagged.

<details><summary>Answer</summary>

1. A typo (an extra two zeros): compare with the invoice. A one-off annual contract booked on one day: ask finance. A unit or currency mix-up (cents instead of dollars): check the source system's definition. Until confirmed, flag the row rather than delete it.
2. IQR = 9.75; fences = 28.75 − 14.625 = 14.125 and 38.5 + 14.625 = 53.125. Only 300 is flagged.
</details>

## 6. Recall
Q: What are the IQR outlier fences?
A: Q1 − 1.5×IQR and Q3 + 1.5×IQR; values outside them are flagged.

Q: Why is the z-score method weak for skewed data?
A: The mean and standard deviation are pulled by the extremes themselves, so outliers can hide.

Q: What should you do with a genuine but extreme value, such as a real bulk order?
A: Keep it, report robust statistics like the median, and segment or cap it only where the analysis needs it.

Q: Name two business-rule outlier checks for ShopLite orders.
A: Quantity or amount less than or equal to zero, and an order date in the future.

@@ 2 | MODULE | Tools for Data Cleaning | Pick at least one spreadsheet, SQL and code tool | SHOULD
# Tools for Data Cleaning

The cleaning ideas from the previous section are the same in every tool; only the syntax changes. Think of them as the same recipe cooked on a gas stove, an induction hob or a camp fire.

- **Excel** (with Power Query) is everywhere and perfect for small files and one-off checks. Power Query makes the steps repeatable.
- **SQL** cleans data where it lives, at scale, and is the language of data warehouses and tools like dbt.
- **Pandas** (Python) handles files, APIs and complex logic, and is the standard for scripted analysis.
- **dplyr** (R) is the tidyverse equivalent, popular in statistics-heavy teams.

You don't need all four on day one. Aim for one tool from each family: a spreadsheet, SQL, and one programming language. Each topic below cleans the same small piece of ShopLite data so you can compare the tools side by side.

@@ 3 | TOPIC | Excel |  | SHOULD
# Excel for Data Cleaning

## 1. In Simple Words
**Analogy: a home kitchen.** It is right there, everyone knows how to use it, and it is perfect for dinner for four. Cooking for 500 needs a commercial kitchen. Excel is the same: fast and familiar for small data, painful at scale.

| Home kitchen | Excel |
|---|---|
| Hand tools (knife, peeler) | Cell formulas: `TRIM`, `PROPER`, `XLOOKUP` |
| A written recipe you can repeat | Power Query steps |
| The kitchen gets crowded | Slow beyond a few hundred thousand rows; hard limit of 1,048,576 rows per sheet |

Excel cleans data in two ways: **formulas** in helper columns for quick fixes, and **Power Query** (Data > Get & Transform) for repeatable, recorded steps that rerun with one click when new data arrives.

## 2. How It Works
**Useful formulas (Excel 365 names; older versions lack some):**

| Task | Formula |
|---|---|
| Remove extra spaces | `=TRIM(A2)` (also collapses double spaces inside text) |
| Remove non-printing characters | `=CLEAN(A2)` |
| Fix case | `=LOWER(A2)`, `=UPPER(A2)`, `=PROPER(A2)` |
| Replace text | `=SUBSTITUTE(A2,".","")` |
| Text to number | `=VALUE(SUBSTITUTE(A2,"$",""))` |
| Text to date | `=DATE(RIGHT(A2,4),MID(A2,4,2),LEFT(A2,2))` for `dd/mm/yyyy` |
| Map to standard value | `=XLOOKUP(B2,map[raw],map[standard],"UNMAPPED")` |
| Flag blanks | `=IF(TRIM(A2)="","MISSING",A2)` |
| Count repeats of a key | `=COUNTIF($A$2:$A$1000,A2)` (value > 1 means duplicate) |
| Flag outliers | `=OR(C2<$H$1,C2>$H$2)` with fences in H1:H2 from `QUARTILE.INC` |

**Built-in features:** Data > Remove Duplicates (choose the key columns!), Text to Columns, Flash Fill (Ctrl+E, learns a pattern from examples), Find & Replace, Conditional Formatting > Duplicate Values, and Filters to spot odd values.

**Power Query** (in Excel and also the data-prep engine inside Power BI): each click records a step in a language called M. Typical steps: Trim, Clean, Lowercase, Replace Values, Change Type (with locale, for dates), Remove Duplicates, Fill Down, Merge Queries (a join to a mapping table), Group By. Click **Refresh** and every step reruns on the new file. Menu names move between releases (verify current version).

**Excel's rule of thumb:** formulas for exploring, Power Query for anything you will do more than once.

## 3. Worked Example
A ShopLite orders export arrives as `orders.csv` with columns A `order_id`, B `channel`, C `total_amount` (text like `"$52.00"`), D `order_date` (`dd/mm/yyyy` text). In helper columns:

| Cell | Formula | Input → Result |
|---|---|---|
| E2 (clean channel) | `=LOWER(TRIM(B2))` | `" Web "` → `web` |
| F2 (amount) | `=VALUE(SUBSTITUTE(SUBSTITUTE(C2,"$",""),",",""))` | `"$1,250.00"` → `1250` |
| G2 (date) | `=DATE(RIGHT(D2,4),MID(D2,4,2),LEFT(D2,2))` | `"03/04/2025"` → 3 April 2025 |
| H2 (duplicate flag) | `=COUNTIF($A$2:$A$5000,A2)>1` | `TRUE` if the order id repeats |

The same in Power Query (generated M, lightly tidied):

```text
let
    Source  = Csv.Document(File.Contents("C:\data\orders.csv"), [Delimiter=",", Encoding=65001]),
    Headers = Table.PromoteHeaders(Source),
    Channel = Table.TransformColumns(Headers, {{"channel", each Text.Lower(Text.Trim(_)), type text}}),
    Amount  = Table.TransformColumns(Channel, {{"total_amount",
                each Number.From(Text.Remove(_, {"$", ","})), type number}}),
    Dates   = Table.TransformColumnTypes(Amount, {{"order_date", type date}}, "en-GB"),
    Dedup   = Table.Distinct(Dates, {"order_id"})
in
    Dedup
```

The `"en-GB"` locale tells Power Query to read `03/04/2025` as day/month/year. Next month, drop the new file in the same folder and press Refresh.

## 4. Pitfalls
- **Excel auto-converting values.** Opening a CSV by double-click turns IDs like `00123` into `123` and some codes into dates. Import through Data > From Text/CSV and set column types.
- **Remove Duplicates on the wrong columns.** With all columns ticked it keeps updated versions; with too few it deletes real rows. Tick the key columns only, and sort first so the right copy is kept (it keeps the first occurrence).
- **Manual edits.** Typing fixes directly into cells leaves no trail and is lost on the next export. Use helper columns or Power Query.
- **Hitting the row limit.** A sheet holds 1,048,576 rows; when a bigger CSV is opened, the extra rows are not loaded and the warning is easy to click past. Load large data into the Data Model or use SQL.
- **TRIM does not remove non-breaking spaces** (character 160) from web copies. Use `SUBSTITUTE(A2,CHAR(160)," ")` first.

## 5. Try It
1. Write one formula that turns `"  united KINGDOM "` into `United Kingdom`.
2. Which Power Query step would you use to fill a `category` column that is filled only on the first row of each group (as in many printed reports)?

<details><summary>Answer</summary>

1. `=PROPER(TRIM(A2))`
2. **Fill Down** (Transform > Fill > Down), which copies the last non-null value into the blanks below it.
</details>

## 6. Recall
Q: Why use Power Query instead of formulas for regular cleaning?
A: Power Query records each step and reruns them all on new data with one Refresh, so the cleaning is repeatable.

Q: What is the maximum number of rows in one Excel worksheet?
A: 1,048,576 rows.

Q: Which formula flags a repeated order_id in column A?
A: `=COUNTIF($A$2:$A$5000,A2)>1`, which is TRUE when the id appears more than once.

Q: How do you stop Excel turning "00123" into 123 when opening a CSV?
A: Import through Data > From Text/CSV (or Power Query) and set the column type to Text instead of double-clicking the file.

@@ 3 | TOPIC | SQL |  | SHOULD
# SQL for Data Cleaning

## 1. In Simple Words
**Analogy: washing vegetables at the farm instead of in every customer's kitchen.** Clean them once where they are stored, and every restaurant gets clean vegetables. Cleaning data in SQL, inside the database, means every report and dashboard downstream starts from the same clean table.

| Farm | Database |
|---|---|
| Raw harvest | Raw / staging tables |
| Washing station | Cleaning queries or views |
| Washed crates | Clean tables that reports read |
| Same rules for every crate | One query, applied to millions of rows |

SQL cleaning uses ordinary functions (`TRIM`, `LOWER`, `CASE`, `COALESCE`, `CAST`) inside `SELECT` statements, usually saved as a view or a table such as `clean_orders`. It scales to billions of rows and is the basis of tools like dbt (Phase 9).

## 2. How It Works
**The cleaning toolkit** (portable across most databases; dialect notes in brackets):

| Task | SQL |
|---|---|
| Trim and case | `LOWER(TRIM(channel))` |
| Replace characters | `REPLACE(country, '.', '')` |
| Placeholder to NULL | `NULLIF(TRIM(channel), 'N/A')` |
| NULL to default | `COALESCE(channel, 'unknown')` |
| Map values | `CASE WHEN x IN ('uk','united kingdom') THEN 'GB' ... END` or join a mapping table |
| Change type | `CAST(total_amount AS DECIMAL(10,2))` (`TRY_CAST` in SQL Server, Snowflake, DuckDB returns NULL instead of failing) |
| Parse dates | `TO_DATE(s, 'DD/MM/YYYY')` (PostgreSQL, Oracle), `STR_TO_DATE(s, '%d/%m/%Y')` (MySQL) |
| Deduplicate | `ROW_NUMBER() OVER (PARTITION BY key ORDER BY updated_at DESC) = 1` |
| Find bad values | `WHERE qty <= 0 OR order_date > CURRENT_DATE` |
| Profile a column | `SELECT channel, COUNT(*) FROM orders GROUP BY channel ORDER BY 2 DESC` |

**A layered pattern** most teams use:

1. **Raw / staging**: data exactly as loaded. Never edited.
2. **Clean**: one view or table per source, with standardised names, types and values, duplicates removed.
3. **Reporting / marts**: joins and aggregates built only from clean tables.

Prefer a **mapping table** over long `CASE` statements: business users can maintain it, and a `LEFT JOIN` plus `WHERE map.standard IS NULL` instantly lists unmapped values.

## 3. Worked Example
Build `clean_orders` from a messy ShopLite staging table, using a mapping table for channels. Runs in SQLite and PostgreSQL.

```sql
CREATE TABLE stg_orders (order_id INT, channel TEXT, status TEXT, total_amount TEXT);
INSERT INTO stg_orders VALUES
 (1, ' Web',  'Delivered', '52.00'),
 (2, 'N/A',   'delivered', '18.50'),
 (3, 'mobile app', 'CANCELLED', '29.50'),
 (4, 'WEB ',  'delivered', NULL);

CREATE TABLE channel_map (raw TEXT, standard TEXT);
INSERT INTO channel_map VALUES ('web', 'web'), ('mobile app', 'app'), ('app', 'app');

SELECT o.order_id,
       COALESCE(m.standard, 'unknown')         AS channel,
       LOWER(TRIM(o.status))                   AS status,
       CAST(o.total_amount AS DECIMAL(10,2))   AS total_amount
FROM stg_orders o
LEFT JOIN channel_map m
       ON m.raw = NULLIF(LOWER(TRIM(o.channel)), 'n/a')
ORDER BY o.order_id;
```

Result:

| order_id | channel | status | total_amount |
|---|---|---|---|
| 1 | web | delivered | 52 |
| 2 | unknown | delivered | 18.5 |
| 3 | app | cancelled | 29.5 |
| 4 | web | delivered | NULL |

(SQLite displays `52` and `18.5`; PostgreSQL shows `52.00` and `18.50`.) Order 4's amount stays NULL: SQL cleaning should not invent revenue. A separate query can fill it from `order_items`. Save the `SELECT` as `CREATE VIEW clean_orders AS ...` so every report reads the same logic.

## 4. Pitfalls
- **Comparing with `= NULL`.** It is never true. Use `IS NULL` / `IS NOT NULL`.
- **CAST failing on one bad row.** A single `"$52"` stops the whole query in strict databases. Strip symbols first or use `TRY_CAST` where available.
- **Editing raw tables with UPDATE.** You lose the original values and the ability to re-run. Build clean views or new tables instead.
- **String comparisons depend on collation.** `'Web' = 'web'` is true in default MySQL collations but false in PostgreSQL. Lower-case explicitly instead of relying on it.
- **Long `CASE` blocks copied into many queries.** They drift apart. Centralise in a mapping table or one clean view.

## 5. Try It
1. Write a query that lists every distinct raw channel in `stg_orders` that is **not** in `channel_map` after trimming and lower-casing.
2. Write the SQL expression that turns `total_amount` text such as `'$1,250.00'` into a number.

<details><summary>Answer</summary>

1. `SELECT DISTINCT LOWER(TRIM(o.channel)) FROM stg_orders o LEFT JOIN channel_map m ON m.raw = LOWER(TRIM(o.channel)) WHERE m.raw IS NULL;`
2. `CAST(REPLACE(REPLACE(total_amount, '$', ''), ',', '') AS DECIMAL(10,2))`
</details>

## 6. Recall
Q: What does NULLIF(x, 'N/A') do?
A: It returns NULL when x equals 'N/A' and returns x otherwise, turning a placeholder into a real NULL.

Q: Why build clean views instead of running UPDATE on raw tables?
A: Raw data stays untouched and the cleaning logic is repeatable and visible to every report.

Q: How do you keep only the latest row per key in SQL?
A: Use ROW_NUMBER() OVER (PARTITION BY key ORDER BY updated_at DESC) and keep rows where it equals 1.

Q: Why is a mapping table better than a long CASE statement?
A: It is maintainable by business users, reusable, and a LEFT JOIN quickly exposes unmapped values.

@@ 3 | TOPIC | Pandas |  | SHOULD
# Pandas for Data Cleaning

## 1. In Simple Words
**Analogy: a programmable food processor.** You tell it once "peel, chop, then blend", and it repeats exactly the same steps on every batch, big or small. Pandas does that for tables: you write the cleaning steps once as code and re-run them on every new file.

| Food processor | Pandas |
|---|---|
| The bowl | A `DataFrame` (rows and named columns) |
| One blade or attachment | A method: `str.strip()`, `fillna()`, `drop_duplicates()` |
| A saved program | A cleaning function or script |
| Any ingredient | CSV, Excel, JSON, SQL, Parquet inputs |

Pandas is a Python library for working with tabular data in memory. It is the usual choice when data comes from files or APIs, the logic is too complex for SQL, or you want cleaning, analysis and charts in one notebook.

## 2. How It Works
**The cleaning cheat sheet:**

| Task | Pandas |
|---|---|
| Load | `pd.read_csv(path, dtype={"order_id": "string"})` |
| Inspect | `df.info()`, `df.head()`, `df.describe()`, `df["col"].value_counts(dropna=False)` |
| Rename columns | `df.columns = df.columns.str.strip().str.lower().str.replace(" ", "_")` |
| Text cleanup | `df["channel"].str.strip().str.lower()` |
| Map values | `df["country"].map(mapping)` (unmapped become NaN) or `.replace(mapping)` (unmapped kept) |
| Types | `pd.to_numeric(s, errors="coerce")`, `pd.to_datetime(s, format="%d/%m/%Y")`, `astype("category")` |
| Missing | `isna().sum()`, `dropna(subset=[...])`, `fillna(value)`, `groupby(...).transform("median")` |
| Duplicates | `duplicated(subset=[...])`, `drop_duplicates(subset=[...], keep="last")` |
| Filter bad rows | `df[df["qty"] > 0]` or `df.query("qty > 0")` |
| Check rules | `assert df["order_id"].is_unique` |

**Method chaining** keeps a cleaning recipe readable: each line is one step, and `.pipe()` lets you insert your own functions. `.assign()` adds or replaces columns inside the chain.

**Habits that make pandas cleaning reliable:**

1. Never modify the loaded raw DataFrame in place; produce a new clean one.
2. Wrap the steps in a function `clean_orders(raw) -> DataFrame` so it is testable.
3. Use `errors="coerce"` to turn unparseable values into NaN, then **count** them instead of ignoring them.
4. End with `assert` checks for keys, allowed values and ranges, so bad data fails loudly.
5. For data that does not fit in memory, push the work to SQL or use a tool built for scale (DuckDB, Polars, Spark).

## 3. Worked Example
A complete cleaning function for a messy ShopLite orders export.

```python
import pandas as pd

raw = pd.DataFrame({
    "Order ID": [1, 2, 2, 3, 4],
    " Channel": ["Web ", "app", "app", "N/A", "WEB"],
    "Total Amount": ["$52.00", "18.5", "18.5", "abc", "$1,250.00"],
    "Order Date": ["03/04/2025", "15/04/2025", "15/04/2025", "01/05/2025", "20/05/2025"],
})

def clean_orders(df: pd.DataFrame) -> pd.DataFrame:
    out = (
        df.rename(columns=lambda c: c.strip().lower().replace(" ", "_"))
          .assign(
              channel=lambda d: d["channel"].str.strip().str.lower().replace("n/a", pd.NA),
              total_amount=lambda d: pd.to_numeric(
                  d["total_amount"].str.replace(r"[$,]", "", regex=True), errors="coerce"),
              order_date=lambda d: pd.to_datetime(d["order_date"], format="%d/%m/%Y"),
          )
          .drop_duplicates(subset="order_id", keep="last")
          .reset_index(drop=True)
    )
    assert out["order_id"].is_unique
    return out

clean = clean_orders(raw)
print(clean.to_string(index=False))
print("unparseable amounts:", clean["total_amount"].isna().sum())
```

Output:

```text
 order_id channel  total_amount order_date
        1     web          52.0 2025-04-03
        2     app          18.5 2025-04-15
        3     NaN           NaN 2025-05-01
        4     web        1250.0 2025-05-20
unparseable amounts: 1
```

Column names were normalised, the duplicate order 2 removed, `"abc"` became NaN and was counted, and the dates were parsed with an explicit format. Run `clean_orders` on next month's file and you get the same treatment.

## 4. Pitfalls
- **`SettingWithCopyWarning`.** Assigning to a filtered slice (`df[df.x > 0]["y"] = 1`) may not change anything. Use `.loc[mask, "y"] = 1` or `.assign()`.
- **Silent type inference.** `read_csv` turns `00123` into `123` and mixed columns into `object`. Pass `dtype=` for IDs and codes.
- **`errors="coerce"` without counting.** It hides problems by turning them into NaN. Always report how many values were coerced.
- **`map` vs `replace`.** `map` turns unmapped values into NaN; `replace` leaves them unchanged. Pick the one that matches the validation you want.
- **Chained `inplace=True`.** It returns `None`, breaks chains, and is discouraged by the pandas team. Assign the result instead.

## 5. Try It
1. Write a chain that loads `customers.csv`, lower-cases and trims `segment`, and drops rows where `customer_id` is missing.
2. How would you check that every `orders.customer_id` exists in `customers`?

<details><summary>Answer</summary>

1. `pd.read_csv("customers.csv").assign(segment=lambda d: d["segment"].str.strip().str.lower()).dropna(subset=["customer_id"])`
2. `missing = ~orders["customer_id"].isin(customers["customer_id"])`, then `print(missing.sum())`, or an `assert not missing.any()` check.
</details>

## 6. Recall
Q: What does pd.to_numeric(s, errors="coerce") do with a value like "abc"?
A: It turns it into NaN instead of raising an error, so you must count the NaNs afterwards.

Q: What is the difference between Series.map(dict) and Series.replace(dict)?
A: map returns NaN for values not in the dict; replace leaves them unchanged.

Q: Why wrap pandas cleaning steps in a function?
A: So the same tested steps can be re-run on every new file and checked with asserts.

Q: How do you avoid SettingWithCopyWarning when changing values?
A: Use df.loc[mask, "col"] = value or .assign() instead of assigning to a chained slice.

@@ 3 | TOPIC | dplyr |  | NICE
# dplyr for Data Cleaning

## 1. In Simple Words
**Analogy: an assembly line with labelled stations.** A part moves down the line: one station filters, the next paints, the next groups, the last packs. Each station does one simple job, and the conveyor belt (`|>` or `%>%`) carries the result to the next one.

| Assembly line | dplyr |
|---|---|
| Conveyor belt | The pipe `|>` (base R 4.1+) or `%>%` (magrittr) |
| Stations | Verbs: `filter`, `mutate`, `select`, `arrange`, `group_by`, `summarise` |
| The part | A data frame / tibble |
| The finished product | A clean, tidy table |

dplyr is the data-manipulation package of R's tidyverse. Its verbs read almost like English, which makes cleaning scripts easy to review. If your team works in R (common in research, healthcare and statistics), dplyr is the R equivalent of pandas.

## 2. How It Works
**Core verbs and their pandas / SQL equivalents:**

| dplyr | Does | pandas | SQL |
|---|---|---|---|
| `filter()` | Keep rows | `df[mask]`, `query()` | `WHERE` |
| `select()` | Keep / drop columns | `df[[cols]]` | `SELECT cols` |
| `mutate()` | Add / change columns | `assign()` | expressions in `SELECT` |
| `arrange()` | Sort | `sort_values()` | `ORDER BY` |
| `group_by()` + `summarise()` | Aggregate | `groupby().agg()` | `GROUP BY` |
| `distinct()` | Remove duplicates | `drop_duplicates()` | `DISTINCT` |
| `rename()` | Rename | `rename()` | `AS` |
| `left_join()` | Join | `merge(how="left")` | `LEFT JOIN` |

**Helpers for cleaning** (from dplyr, tidyr, stringr and lubridate, all part of the tidyverse):

| Task | Function |
|---|---|
| Trim / case | `str_trim()`, `str_to_lower()` |
| Placeholder to NA | `na_if(x, "N/A")` |
| NA to value | `coalesce(x, "unknown")` or `tidyr::replace_na()` |
| Recode values | `case_when()`, `recode()` |
| Parse dates | `lubridate::dmy("03/04/2025")` (day-month-year) |
| Parse numbers | `readr::parse_number("$1,250.00")` gives 1250 |
| Same change to many columns | `mutate(across(where(is.character), str_trim))` |
| Fill down | `tidyr::fill(col)` |

`janitor::clean_names()` (a separate package) normalises column names to `snake_case` in one call.

## 3. Worked Example
The same ShopLite orders clean-up as in the pandas topic. (R is not part of this plan's test setup; the code uses standard tidyverse functions, so run it in RStudio or Posit Cloud to check.)

```r
library(dplyr)
library(stringr)
library(lubridate)
library(readr)

raw <- tibble(
  order_id     = c(1, 2, 2, 3, 4),
  channel      = c("Web ", "app", "app", "N/A", "WEB"),
  total_amount = c("$52.00", "18.5", "18.5", "abc", "$1,250.00"),
  order_date   = c("03/04/2025", "15/04/2025", "15/04/2025", "01/05/2025", "20/05/2025")
)

clean <- raw |>
  mutate(
    channel      = na_if(str_to_lower(str_trim(channel)), "n/a"),
    total_amount = suppressWarnings(parse_number(total_amount)),
    order_date   = dmy(order_date)
  ) |>
  distinct(order_id, .keep_all = TRUE)

clean
summarise(clean, unparseable = sum(is.na(total_amount)))
```

Expected result: four rows (orders 1–4); channels `web`, `app`, `NA`, `web`; amounts 52, 18.5, NA, 1250; dates 2025-04-03 to 2025-05-20; and `unparseable = 1`. `distinct(..., .keep_all = TRUE)` keeps the **first** row per key, so sort with `arrange()` first if a specific version should win.

## 4. Pitfalls
- **Forgetting to assign the result.** dplyr never modifies data in place; `raw |> mutate(...)` alone prints and discards. Use `clean <- ...`.
- **`group_by` that lingers.** A grouped tibble stays grouped and later `mutate` calls work per group. Use `ungroup()` or `summarise(..., .groups = "drop")`.
- **Mixing `|>` and `%>%` semantics.** They are mostly interchangeable, but the placeholder differs (`_` vs `.`). Pick one per project.
- **Ambiguous date parsers.** `dmy()` and `mdy()` read `03/04/2025` differently. Choose based on the source system, not guesswork.
- **`parse_number` is generous.** It extracts the first number from `"approx 50 units"`, which may hide bad input. Validate afterwards.

## 5. Try It
1. Write a dplyr pipeline that counts ShopLite orders and total revenue per cleaned channel, sorted by revenue descending.
2. Which function applies `str_trim` to every text column at once?

<details><summary>Answer</summary>

1. `clean |> group_by(channel) |> summarise(orders = n(), revenue = sum(total_amount, na.rm = TRUE), .groups = "drop") |> arrange(desc(revenue))`
2. `mutate(across(where(is.character), str_trim))`
</details>

## 6. Recall
Q: Which dplyr verbs correspond to SQL WHERE, SELECT and GROUP BY?
A: filter(), select(), and group_by() followed by summarise().

Q: What does na_if(x, "N/A") do?
A: It replaces the value "N/A" with NA, turning a placeholder into a real missing value.

Q: How do you parse "03/04/2025" as 3 April in R?
A: Use lubridate::dmy(), which reads day, month, year.

Q: Why call ungroup() after group_by() operations?
A: A grouped tibble stays grouped, so later operations would silently run per group.

@@ 2 | MODULE | Analysis | Understand and reshape data | MUST
# Analysis

With clean data in hand, two jobs remain before you build any report: understand the data, and shape it for the question.

- **Exploratory Data Analysis (EDA)** is the detective stage. You profile every column, look at distributions, compare groups and look for relationships, so that you know what the data can and cannot say. It catches problems cleaning missed and gives you the first hypotheses.
- **Data Transformation Techniques** are the carpentry stage: aggregating to the right grain, pivoting between long and wide, binning, scaling, deriving new columns and joining tables, so a chart or model can use the data directly.

In practice you loop between them: EDA reveals that order values are heavily skewed, so you transform them (log scale or bins) and explore again. Both build on Phase 2 statistics and lead straight into Phase 5 visualisation.

@@ 3 | TOPIC | Exploratory Data Analysis (EDA) |  | MUST
# Exploratory Data Analysis (EDA)

## 1. In Simple Words
**Analogy: a doctor's general check-up.** Before treating anything, the doctor measures height, weight, blood pressure and asks questions. Most readings are normal; a few prompt follow-up tests. Only then is a diagnosis made.

| Check-up | EDA |
|---|---|
| Measuring vital signs | Summary statistics per column |
| Comparing with normal ranges | Spotting odd values, gaps, skew |
| Follow-up tests | Group comparisons and drill-downs |
| Diagnosis | Hypotheses to test and report on |

EDA is the open-ended look at a dataset before formal analysis: what is in it, how it is distributed, how columns relate, and what looks wrong. It is driven by questions and quick charts, not by a fixed recipe.

## 2. How It Works
**A practical EDA checklist:**

| Step | Questions | Tools |
|---|---|---|
| 1. Shape and grain | How many rows and columns? What is one row? Which period does it cover? | `df.shape`, `min/max` of dates |
| 2. Types | Are numbers stored as numbers, dates as dates? | `df.info()`, `dtypes` |
| 3. Completeness | What % is missing per column? | `df.isna().mean()` |
| 4. Univariate: numeric | Centre, spread, skew, outliers | `describe()`, histogram, box plot |
| 5. Univariate: categorical | How many categories? Are a few dominant? Any odd labels? | `value_counts()`, bar chart |
| 6. Bivariate | How does a metric differ by group? Do two numbers move together? | `groupby().agg()`, scatter, correlation |
| 7. Time | Trend, seasonality, sudden breaks? | Line chart by day/week/month |
| 8. Sanity checks against known totals | Does revenue match the finance report? | Reconcile with a trusted figure |
| 9. Write down findings | What did you learn, what is suspicious, what to ask? | A short notes list |

**Good habits:**

- **Start with a question** ("Why did revenue dip in March?") but stay open to surprises.
- **Look at raw rows** as well as summaries: `df.sample(10)` often reveals problems statistics hide.
- **Compare mean and median** for every money column; a big gap signals skew or outliers.
- **Segment early**: averages across mixed groups mislead (Simpson's paradox). Check by channel, country and segment.
- **Correlation is a lead, not a conclusion** (see *Correlation vs Causation*).
- **Keep it quick and disposable.** EDA charts are for you; polished charts come later.

## 3. Worked Example
A first look at a small ShopLite order sample joined to customers.

```python
import pandas as pd

orders = pd.DataFrame({
    "order_id": range(1, 11),
    "customer_id": [1, 2, 1, 3, 4, 2, 5, 3, 1, 4],
    "channel": ["web", "app", "web", "web", "app", "app", "web", "web", "app", "web"],
    "total_amount": [40, 25, 55, 30, 20, 35, 300, 45, 60, 50],
})
customers = pd.DataFrame({
    "customer_id": [1, 2, 3, 4, 5],
    "segment": ["consumer", "consumer", "consumer", "consumer", "business"],
})
df = orders.merge(customers, on="customer_id", how="left")

print(df.shape)
print(df["total_amount"].describe().round(1).to_string())
print(df.groupby("channel")["total_amount"].agg(["count", "mean", "median"]).round(1).to_string())
print(df.groupby("segment")["total_amount"].agg(["count", "mean"]).round(1).to_string())
```

Output:

```text
(10, 5)
count     10.0
mean      66.0
std       83.2
min       20.0
25%       31.2
50%       42.5
75%       53.8
max      300.0
         count  mean  median
channel                     
app          4  35.0    30.0
web          6  86.7    47.5
          count   mean
segment               
business      1  300.0
consumer      9   40.0
```

Findings to write down:

1. Mean (66.0) is far above median (42.5): one large order (300) skews the data.
2. "Web has much bigger orders" (86.7 vs 35.0) is mostly that one order: the web median is 47.5 vs 30 for app, a smaller gap.
3. The 300 order belongs to the only **business** customer. Next question: should business customers be analysed separately?

## 4. Pitfalls
- **Jumping straight to the dashboard.** Without EDA you report averages distorted by outliers and duplicates you never saw.
- **Only reading `describe()`.** Summary statistics hide bimodal shapes and odd categories. Plot histograms and look at raw rows.
- **Ignoring the time dimension.** A "stable" average can hide a trend or a broken tracking period. Always plot the metric over time.
- **Not reconciling.** If your total revenue doesn't match finance's number, find out why before anything else.
- **Treating EDA findings as proven.** Patterns found by browsing many cuts can be chance. Confirm important ones with a test or fresh data.

## 5. Try It
1. In the example, compute the app and web means again after excluding the business customer. What changes?
2. List three charts you would make first when exploring ShopLite's `marketing_spend` table.

<details><summary>Answer</summary>

1. Web without the 300 order: (40 + 55 + 30 + 45 + 50) / 5 = 44.0; app stays 35.0. The gap shrinks from 51.7 to 9, so most of the "web advantage" was one business order.
2. A line chart of daily spend per channel (trend and spikes), a bar chart of total spend by channel (mix), and a histogram of daily spend (shape and outliers). A scatter of spend against same-day orders is a good fourth.
</details>

## 6. Recall
Q: What is the purpose of EDA?
A: To understand what a dataset contains, its distributions, relationships and problems, before formal analysis or reporting.

Q: What does a large gap between mean and median suggest?
A: The data is skewed or has outliers, so the median is a safer "typical" value.

Q: Why segment data early in EDA?
A: Averages across mixed groups can mislead; one segment can drive a pattern that disappears or reverses within groups.

Q: Name one sanity check to run during EDA.
A: Reconcile a key total, such as monthly revenue, with a trusted source like the finance report.

@@ 3 | TOPIC | Data Transformation Techniques |  | MUST
# Data Transformation Techniques

## 1. In Simple Words
**Analogy: turning a heap of LEGO bricks into a model.** The same bricks can be sorted by colour, grouped into bags of 10, stacked into a tower or laid out flat. Nothing is added or lost; you rearrange so the next step is easy.

| LEGO | Data |
|---|---|
| Sorting by colour | Grouping and aggregating |
| Laying flat vs stacking | Long vs wide format (melt and pivot) |
| Putting bricks into size bags | Binning |
| Joining two half-built models | Joining tables |
| Snapping on a new piece | Derived columns |

Transformation reshapes clean data into the form a chart, report or model needs. The question decides the shape: "revenue per month per channel" needs a different table than "orders per customer".

## 2. How It Works
| Technique | What it does | ShopLite example | pandas / SQL |
|---|---|---|---|
| Aggregation | Rows to summaries at a coarser grain | Orders to monthly revenue | `groupby().agg()` / `GROUP BY` |
| Derived columns | New values from existing ones | `margin = unit_price - cost` | `assign()` / expressions |
| Date parts | Extract year, month, weekday | `order_month` | `dt.to_period("M")` / `DATE_TRUNC` |
| Pivot (long to wide) | Values of one column become columns | Channels as columns, months as rows | `pivot_table()` / `CASE WHEN` + `SUM` |
| Melt / unpivot (wide to long) | Columns become rows | Spreadsheet with one column per month | `melt()` / `UNPIVOT` or `UNION ALL` |
| Binning | Numbers to ranges | Order size bands `<25`, `25–50`, `50+` | `pd.cut()` / `CASE` |
| Encoding | Categories to numbers for models | One-hot channel | `pd.get_dummies()` |
| Scaling | Put numbers on a common range | Min-max 0–1 or z-score | arithmetic |
| Log transform | Compress right-skewed values | `log(total_amount)` | `np.log1p()` / `LN()` |
| Joining | Combine tables on keys | Orders + customers | `merge()` / `JOIN` |
| Window calculations | Values relative to other rows | Running total, rank, % of total | `cumsum()`, `rank()` / `OVER()` |

**Long vs wide:** BI tools (Power BI, Tableau) and most plotting libraries prefer **long** (tidy) data: one row per observation, one column per variable. Humans reading a report often prefer **wide**. Store long, pivot for display.

**Get the grain right before joining.** Aggregate `order_items` to one row per order before joining to `orders`, or the totals multiply (see *Duplicates*).

**Ratios after aggregation.** Average order value is `SUM(revenue) / COUNT(orders)` at the reporting grain, not the average of per-row ratios.

## 3. Worked Example
Build a month-by-channel revenue table and order-size bands from ShopLite orders.

```python
import pandas as pd

orders = pd.DataFrame({
    "order_id": range(1, 9),
    "order_date": pd.to_datetime(["2025-01-05", "2025-01-12", "2025-01-20", "2025-02-02",
                                  "2025-02-14", "2025-02-20", "2025-02-25", "2025-03-03"]),
    "channel": ["web", "app", "web", "web", "app", "app", "web", "app"],
    "total_amount": [40.0, 22.0, 65.0, 30.0, 18.0, 55.0, 80.0, 25.0],
})

orders["month"] = orders["order_date"].dt.to_period("M").astype(str)

# long, aggregated table
long = orders.groupby(["month", "channel"], as_index=False)["total_amount"].sum()
print(long.to_string(index=False))

# wide table for a report
wide = long.pivot_table(index="month", columns="channel", values="total_amount", fill_value=0)
wide["share_web"] = (wide["web"] / (wide["web"] + wide["app"])).round(2)
print(wide.to_string())

# binning
orders["size_band"] = pd.cut(orders["total_amount"], bins=[0, 25, 50, float("inf")],
                             labels=["small", "medium", "large"])
print(orders["size_band"].value_counts(sort=False).to_string())
```

Output:

```text
  month channel  total_amount
2025-01     app          22.0
2025-01     web         105.0
2025-02     app          73.0
2025-02     web         110.0
2025-03     app          25.0
channel   app    web  share_web
month                          
2025-01  22.0  105.0       0.83
2025-02  73.0  110.0       0.60
2025-03  25.0    0.0       0.00
size_band
small     3
medium    2
large     3
```

The long table feeds a BI tool; the wide one suits a printed summary. `fill_value=0` makes March web an explicit 0 instead of a gap. `pd.cut` bins are right-inclusive, so 25 is "small" and 50 would be "medium".

## 4. Pitfalls
- **Averaging averages.** The mean of monthly average order values is not the overall average when months have different order counts. Recompute from sums and counts.
- **Joining at the wrong grain.** Joining detail to header rows multiplies header values. Aggregate first.
- **Losing zeros.** A month with no app orders disappears from a grouped table, and a line chart then draws a misleading straight line across the gap. Fill missing combinations with 0 when zero is the truth.
- **Bin edges that overlap or leave gaps.** Decide inclusive/exclusive edges and label them clearly (`25–50` vs `>25–50`).
- **Scaling with information from the future.** In forecasting, compute scaling parameters on training data only.

## 5. Try It
1. A finance sheet has columns `channel, Jan, Feb, Mar` with one row per channel. Write the pandas call that turns it into long format with columns `channel, month, spend`.
2. Write SQL that produces monthly revenue with one column per channel (`web_revenue`, `app_revenue`) from `orders`.

<details><summary>Answer</summary>

1. `df.melt(id_vars="channel", var_name="month", value_name="spend")`
2. `SELECT strftime('%Y-%m', order_date) AS month, SUM(CASE WHEN channel = 'web' THEN total_amount ELSE 0 END) AS web_revenue, SUM(CASE WHEN channel = 'app' THEN total_amount ELSE 0 END) AS app_revenue FROM orders GROUP BY 1 ORDER BY 1;` (SQLite; use `DATE_TRUNC('month', order_date)` in PostgreSQL.)
</details>

## 6. Recall
Q: What is the difference between long and wide data?
A: Long data has one row per observation with a column naming the variable; wide data spreads one variable's values across several columns.

Q: Which format do BI tools and plotting libraries usually prefer?
A: Long (tidy) format, one row per observation and one column per variable.

Q: Why aggregate order_items before joining to orders?
A: To match the order grain; otherwise order-level values repeat once per item and sums inflate.

Q: How should you compute average order value for a month?
A: Divide total revenue by number of orders for that month, not average the per-row or per-day averages.
