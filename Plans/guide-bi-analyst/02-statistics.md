@@ 1 | MODULE | Phase 2 — Statistics Basics | Statistical foundations for analysis | 
# Phase 2: Statistics Basics

Statistics is what stops a BI analyst from reporting noise as news. When ShopLite's conversion rate goes from 3.0% to 3.4%, is that a real improvement or a lucky week? When web customers spend more than app customers, is the gap large enough to act on? This phase gives you the tools to answer such questions honestly.

The phase climbs in order:
1. **Variables and data types**: classify data so you pick the right summary and chart.
2. **Central tendency**: mean, median, mode, the "typical" value.
3. **Dispersion**: range, variance, standard deviation, IQR, how spread out values are.
4. **Distribution**: skewness and kurtosis, the shape of the data.
5. **Inferential statistics**: samples, hypothesis tests, p-values, confidence intervals, errors.
6. **Correlation and regression**: relationships between variables and simple models.

Each topic shows the formula, a small worked example with ShopLite numbers, and a short Python snippet using the standard library, NumPy or SciPy. You don't need to memorise formulas; you need to know what each measure tells you, when it misleads, and how to compute it.

**Recurring sample:** ten ShopLite order values: 24, 30, 45, 45, 60, 64, 72, 85, 120, 150 (sum 695).

@@ 2 | MODULE | Variables and Data Types | Classifying data correctly | MUST
# Variables and Data Types

Before you summarise or chart a column, you must know what kind of data it holds. The type decides which statistics make sense (you can average order values, not country codes), which charts fit (histogram vs bar chart), and which statistical tests apply later.

This section covers two splits:
- **Categorical vs Numerical**: is the value a label or a measured quantity?
- **Discrete vs Continuous**: for numbers, can the value only take separate steps (counts) or any value in a range (measurements)?

Getting this wrong produces nonsense such as "average customer_id = 2,481" or a line chart joining unrelated countries. In ShopLite, `country` and `segment` are categorical, `qty` is discrete, and `total_amount` is (practically) continuous.

**Shared analogy: sorting a kitchen drawer.** Some items you sort into labelled trays (forks, spoons: categories). Others you measure (how long is the knife, how many spoons: numbers). You wouldn't compute the "average tray". Knowing what kind of item you hold tells you what you can do with it.

@@ 3 | TOPIC | Categorical vs Numerical |  | MUST
# Categorical vs Numerical

## 1. In Simple Words
**Analogy: a library.** Books are shelved by genre (crime, history, cooking): labels you can count but not add. Each book also has a page count: a number you can add, average and compare.

| Library | Data |
|---|---|
| Genre label | Categorical variable |
| Genres with a natural order (beginner, intermediate, advanced) | Ordinal categorical |
| Page count | Numerical variable |
| "How many crime books?" | Frequency count of a category |
| "Average page count" | Mean of a numerical variable |

A **categorical** variable puts each record into a group (country, channel, status). A **numerical** variable is a measured or counted quantity where arithmetic makes sense (amount, quantity, cost).

## 2. How It Works
**The four classic measurement levels:**

| Level | Type | Meaning | ShopLite example | Valid operations |
|---|---|---|---|---|
| Nominal | Categorical | Labels, no order | `country`, `channel`, `category` | Count, mode, % share |
| Ordinal | Categorical | Ordered labels, gaps not equal | Customer rating 1–5 stars, size S/M/L | Count, mode, median, rank |
| Interval | Numerical | Equal gaps, no true zero | Temperature in °C, calendar year | Add, subtract, mean |
| Ratio | Numerical | Equal gaps, true zero | `total_amount`, `qty`, `cost`, `spend` | All arithmetic, ratios ("twice as much") |

**Traps:**
- **Numbers that are really labels:** `customer_id`, `product_id`, postcodes, phone numbers. Stored as integers but nominal. Never average them.
- **Ordinal coded as numbers:** star ratings 1–5. Many teams report average rating; strictly the gap between 1 and 2 stars isn't guaranteed equal to 4 to 5. Report the distribution and median alongside the mean.
- **Binary variables** (yes/no, returned/not) are categorical, but coded 0/1 their mean equals the proportion of 1s. That's handy: mean of `is_returned` = return rate.

**What to use for each type:**

| | Categorical | Numerical |
|---|---|---|
| Summary | Counts, % share, mode | Mean, median, std, min/max, quartiles |
| Charts | Bar chart, stacked bar | Histogram, box plot, line (over time), scatter |
| Comparison | Chi-square test | t-test, ANOVA, correlation |

## 3. Worked Example
Classify ShopLite's columns:

| Column | Type | Level |
|---|---|---|
| order_id, customer_id, product_id | Categorical (identifier) | Nominal |
| status, channel, country, segment, category | Categorical | Nominal |
| order_date, signup_date | Date/time (interval-like) | Interval |
| qty | Numerical, discrete | Ratio |
| unit_price, total_amount, cost, spend | Numerical, continuous in practice | Ratio |

Summaries that fit each type, on the 8-order sample:

```python
from collections import Counter
from statistics import mean

channels = ["web", "app", "web", "web", "app", "web", "app", "web"]
amounts  = [64.0, 30.0, 45.0, 120.0, 24.0, 150.0, 45.0, 60.0]
returned = [0, 0, 0, 0, 0, 0, 1, 0]

print(Counter(channels))          # categorical: counts
print(round(mean(amounts), 2))    # numerical: mean
print(mean(returned))             # binary 0/1: mean = proportion
```

Output:

```text
Counter({'web': 5, 'app': 3})
67.25
0.125
```

The mean of the 0/1 `returned` flag, 0.125, is the return rate: 1 of 8 orders (12.5%).

## 4. Pitfalls
- **Averaging IDs or codes.** "Average product_id" is meaningless. Check what a number represents before aggregating.
- **Treating ordinal as interval without thinking.** Report the rating distribution and median, not only the mean.
- **Line charts for nominal categories.** A line implies order and continuity. Use bars.
- **Storing categories inconsistently.** "UK", "U.K.", "United Kingdom" split one category into three. Standardise values in cleaning.
- **Leading zeros lost.** Postcodes or product codes stored as numbers drop leading zeros. Store identifiers as text.

## 5. Try It
1. Classify: (a) delivery rating Poor/OK/Good/Great, (b) number of items in an order, (c) payment method, (d) order weight in kg.

<details><summary>Answer</summary>

(a) categorical, ordinal; (b) numerical, discrete (ratio); (c) categorical, nominal; (d) numerical, continuous (ratio).
</details>

## 6. Recall
Q: What is the difference between categorical and numerical variables?
A: Categorical values are labels that place records in groups; numerical values are quantities where arithmetic makes sense.

Q: What distinguishes ordinal from nominal data?
A: Ordinal categories have a natural order (S/M/L); nominal ones do not (country).

Q: Why should customer_id never be averaged?
A: It is a nominal identifier stored as a number; arithmetic on it has no meaning.

Q: What does the mean of a 0/1 flag equal?
A: The proportion of records with value 1, for example the return rate.

@@ 3 | TOPIC | Discrete vs Continuous |  | MUST
# Discrete vs Continuous

## 1. In Simple Words
**Analogy: stairs vs a ramp.** On stairs you can stand on step 3 or step 4, never on step 3.6. On a ramp you can stop at any height at all.

| Stairs and ramp | Data |
|---|---|
| Steps you can stand on | Discrete values (0, 1, 2, ...) |
| Any height on a ramp | Continuous values (any number in a range) |
| Counting steps | Counting items, orders, visits |
| Measuring height with a ruler | Measuring time, weight, money |

**Discrete** numbers come from counting and take separate values, usually whole numbers (items in an order, number of visits). **Continuous** numbers come from measuring and can take any value in a range, limited only by measurement precision (delivery time, weight).

## 2. How It Works

| | Discrete | Continuous |
|---|---|---|
| Origin | Counting | Measuring |
| Values | Separate, countable (0, 1, 2...) | Any value in an interval |
| Examples (ShopLite) | `qty`, orders per customer, support tickets | Delivery hours, parcel weight, time on site |
| "Exactly X" question | Meaningful: P(qty = 2) | Not meaningful: P(time = 2.000... h) = 0; ask about ranges |
| Typical charts | Bar chart of counts per value | Histogram with bins, density curve |
| Typical distributions | Binomial, Poisson | Normal, exponential, log-normal |

**Money is a grey area.** Strictly it's discrete (cents), but there are so many possible values that we treat `total_amount` as continuous for analysis.

**Why it matters in practice:**
1. **Charts:** for discrete data with few values, a bar per value is clearer; for continuous data, you choose bin widths for a histogram, and the bin choice changes the picture.
2. **Averages of discrete data** can be non-integer: "2.4 items per order" is fine as a summary even though no single order has 2.4 items.
3. **Model choice later:** counts (orders per day) are often modelled with a Poisson distribution; measurements with normal or log-normal distributions.
4. **Binning:** you can turn continuous into discrete categories (order value bands: <25, 25–50, 50–100, 100+), which loses detail but helps communication.

**Probability distributions in one line each:**
- **Binomial:** number of successes in n yes/no trials (orders out of 100 visits with 3% conversion).
- **Poisson:** count of events in a fixed interval when they happen independently at a steady rate (orders per hour).
- **Normal:** symmetric bell curve for measurements that are sums of many small effects.

## 3. Worked Example
ShopLite order quantities (discrete) from 10 order lines: 1, 1, 2, 1, 3, 1, 2, 1, 1, 2.

Frequency table: qty 1 → 6, qty 2 → 3, qty 3 → 1. Mean = 15 / 10 = 1.5 items.

Delivery times (continuous, hours): 26.5, 31.2, 48.0, 22.9, 70.4, 35.1, 41.7, 29.8. These go into bins: 0–24 h: 1, 24–48 h: 5, 48–72 h: 2 (48.0 falls in the 48–72 bin using left-closed bins).

Poisson example: ShopLite gets on average 4 orders per hour overnight. Probability of exactly 0 orders in an hour?

P(X = k) = λ^k · e^(−λ) / k!, with λ = 4, k = 0 → e^(−4) ≈ 0.0183.

```python
import math
from collections import Counter

qty = [1, 1, 2, 1, 3, 1, 2, 1, 1, 2]
print(sorted(Counter(qty).items()), sum(qty) / len(qty))

hours = [26.5, 31.2, 48.0, 22.9, 70.4, 35.1, 41.7, 29.8]
bins = Counter(int(h // 24) * 24 for h in hours)   # left edge of each 24 h bin
print(sorted(bins.items()))

lam = 4
p0 = lam**0 * math.exp(-lam) / math.factorial(0)
print(round(p0, 4))
```

Output:

```text
[(1, 6), (2, 3), (3, 1)] 1.5
[(0, 1), (24, 5), (48, 2)]
0.0183
```

So an hour with zero orders overnight should happen about 1.8% of the time. If the monitoring sees three zero-order hours in one night, something is probably broken (checkout outage), which is an operational alert built on a discrete distribution.

## 4. Pitfalls
- **Histograms for few discrete values.** A bar per value is clearer than arbitrary bins.
- **Bin width bias.** Different bin widths can make the same continuous data look different. Try a few widths before publishing.
- **Rounding continuous data too early.** Rounding delivery times to days hides the difference between 25 and 47 hours. Round only for display.
- **Asking "exactly" questions of continuous data.** Ask about ranges ("under 48 hours").
- **Forgetting edge rules.** Decide whether 48.0 belongs to the 24–48 or 48–72 bin, and be consistent.

## 5. Try It
1. Classify: (a) number of reviews a product has, (b) average rating shown as 4.3, (c) time to first purchase in days measured from timestamps.
2. With λ = 4 orders per hour, compute P(exactly 1 order).

<details><summary>Answer</summary>

1. (a) discrete; (b) a summary of an ordinal/discrete variable, not itself a measurement; (c) continuous.
2. 4 · e^(−4) / 1 ≈ 0.0733.
</details>

## 6. Recall
Q: What is the difference between discrete and continuous data?
A: Discrete data comes from counting and takes separate values; continuous data comes from measuring and can take any value in a range.

Q: Why is money usually treated as continuous?
A: It has so many possible values (cents) that treating it as continuous works well in analysis.

Q: Which distribution models counts of events per time interval?
A: The Poisson distribution.

Q: Which chart suits continuous data?
A: A histogram (with chosen bins) or a density curve.

@@ 2 | MODULE | Central Tendency | Descriptive statistics: the middle of the data | MUST
# Central Tendency

Central tendency means finding one number that represents a "typical" value. Managers constantly ask for it: the typical order value, the typical delivery time, the most common product. There are three main measures:
- **Mean**: the arithmetic average, using every value.
- **Median**: the middle value when sorted, resistant to outliers.
- **Mode**: the most frequent value, the only one that works for categories.

They agree when data is symmetric and disagree when it is skewed, and that disagreement is itself information. ShopLite's order values are right-skewed (a few large business orders), so the mean sits above the median. Knowing which to report, and saying which one you used, is a core BI habit.

**Shared analogy: describing a town's houses with one number.** The average price is pulled up by two mansions. The middle house in a sorted list tells you what an ordinary buyer pays. The most common house type tells an estate agent what to stock. Each answer is "typical" in a different sense.

@@ 3 | TOPIC | Mean |  | MUST
# Mean

## 1. In Simple Words
**Analogy: sharing a pizza bill equally.** Everyone ordered different amounts, but you add up the bill and split it evenly. Each person's equal share is the mean.

| Pizza bill | Mean |
|---|---|
| Each person's order | Individual values |
| Total bill | Sum of values |
| Number of people | Count n |
| Equal share | Mean = sum / n |
| One person ordered a huge platter | Outlier pulling the mean up |

The mean is the sum of values divided by how many there are. It uses every value, which makes it informative but sensitive to extreme values.

## 2. How It Works
**Arithmetic mean:**

x̄ = (x₁ + x₂ + ... + xₙ) / n = Σx / n

Population mean uses μ; sample mean uses x̄. The formula is the same.

**Weighted mean:** when values carry different weights,

x̄_w = Σ(wᵢ · xᵢ) / Σwᵢ

This is how you average averages correctly: weight each group's mean by its size.

**Other means you may meet:**

| Mean | Formula | Use |
|---|---|---|
| Geometric | (x₁ · x₂ · ... · xₙ)^(1/n) | Average growth rates over periods |
| Harmonic | n / Σ(1/xᵢ) | Averaging rates like speed or price per unit with fixed totals |
| Trimmed | Mean after dropping top and bottom k% | Robust average with outliers |

**Properties:**
- Deviations from the mean sum to zero: Σ(xᵢ − x̄) = 0.
- Adding a constant to every value adds it to the mean; multiplying multiplies the mean.
- One extreme value can move it a lot: the mean has a "breakdown point" of 0%.

In SQL: `AVG(total_amount)`. Note `AVG` ignores NULLs, which changes n.

## 3. Worked Example
Recurring sample of ten ShopLite order values: 24, 30, 45, 45, 60, 64, 72, 85, 120, 150.

x̄ = 695 / 10 = **69.5**

If one business order of 1,200 is added: (695 + 1,200) / 11 = 1,895 / 11 = **172.3**. One order more than doubled the "typical" value.

**Weighted mean (averaging averages):**

| Channel | Orders | AOV |
|---|---|---|
| Web | 900 | 70 |
| App | 100 | 40 |

Wrong: (70 + 40) / 2 = 55. Right: (900·70 + 100·40) / 1,000 = (63,000 + 4,000) / 1,000 = **67**.

**Geometric mean for growth:** revenue grew +50% in year 1 and −20% in year 2. Arithmetic average of rates = +15%, but 1.5 × 0.8 = 1.2 over two years, so the true average annual growth is √1.2 − 1 = **9.5%**.

```python
from statistics import mean, fmean, geometric_mean

orders = [24, 30, 45, 45, 60, 64, 72, 85, 120, 150]
print(mean(orders))
print(round(mean(orders + [1200]), 1))

aov = [70, 40]; n = [900, 100]
print(fmean(aov, weights=n))            # Python 3.11+

print(round(geometric_mean([1.5, 0.8]) - 1, 3))
```

Output:

```text
69.5
172.3
67.0
0.095
```

Same weighted mean in SQL: compute from totals, not from per-channel averages.

```sql
SELECT SUM(total_amount) * 1.0 / COUNT(*) AS aov
FROM orders WHERE status = 'delivered';
```

## 4. Pitfalls
- **Averaging averages.** Weight by group size or compute from raw totals.
- **Reporting the mean of skewed data alone.** Show the median as well.
- **Arithmetic mean of growth rates.** Use the geometric mean for compounded growth.
- **NULLs silently dropped.** `AVG` skips NULLs; decide whether NULL means 0 or unknown.
- **Integer division.** In some SQL engines `SUM(int) / COUNT(*)` truncates. Multiply by `1.0` first.

## 5. Try It
1. Store A: 200 orders, AOV 50. Store B: 50 orders, AOV 90. What is the combined AOV?
2. Growth +10% then +30%. What is the average annual growth rate?

<details><summary>Answer</summary>

1. (200·50 + 50·90) / 250 = 14,500 / 250 = 58.
2. √(1.1 × 1.3) − 1 = √1.43 − 1 ≈ 19.6%.
</details>

## 6. Recall
Q: What is the formula for the arithmetic mean?
A: The sum of all values divided by the number of values, Σx / n.

Q: How do you correctly combine averages from groups of different sizes?
A: Use a weighted mean, weighting each group's average by its count, or compute from raw totals.

Q: Which mean should you use to average growth rates?
A: The geometric mean of the growth factors, minus 1.

Q: Why is the mean sensitive to outliers?
A: It uses every value's magnitude, so one extreme value can shift it a lot.

@@ 3 | TOPIC | Median |  | MUST
# Median

## 1. In Simple Words
**Analogy: lining people up by height.** Line everyone up from shortest to tallest and pick the person standing in the middle. If a basketball player joins the end of the line, the middle person barely changes.

| Height line-up | Median |
|---|---|
| Sorting people by height | Sorting values |
| Middle person | Median |
| Two people share the middle | Average of the two middle values |
| Basketball player joining | Outlier with little effect |

The median is the middle value of sorted data: half the values are below it, half above. It describes the typical case well when data is skewed or has outliers.

## 2. How It Works
**Steps:**
1. Sort the values.
2. If n is odd, median = value at position (n + 1) / 2.
3. If n is even, median = average of values at positions n/2 and n/2 + 1.

**Properties:**
- **Robust:** up to 50% of values can be extreme before the median goes wild (50% breakdown point).
- It is the 50th percentile and the second quartile (Q2).
- It minimises the sum of absolute deviations Σ|xᵢ − m|, while the mean minimises the sum of squared deviations.

**Mean vs median as a skew signal:**

| Shape | Relationship |
|---|---|
| Symmetric | Mean ≈ median |
| Right-skewed (long tail of large values) | Mean > median |
| Left-skewed | Mean < median |

Order values, incomes, delivery times and session lengths are usually right-skewed, so the median is often the better "typical" value.

**Medians don't add up.** The median of a combined group can't be computed from group medians. You need the raw data (unlike totals and weighted means). This matters in BI tools: you can't pre-aggregate medians the way you pre-aggregate sums.

**SQL:** many engines have `PERCENTILE_CONT(0.5) WITHIN GROUP (ORDER BY x)` (PostgreSQL, SQL Server, Oracle). SQLite and MySQL have no built-in median; use window functions (see Worked Example).

## 3. Worked Example
Recurring sample, already sorted: 24, 30, 45, 45, 60, 64, 72, 85, 120, 150.

n = 10 (even) → positions 5 and 6 → (60 + 64) / 2 = **62**.

Mean is 69.5 > median 62, so the data is right-skewed.

Add the 1,200 business order: n = 11, position 6 → **64**. The mean jumped from 69.5 to 172.3; the median moved from 62 to 64.

```python
from statistics import median

orders = [24, 30, 45, 45, 60, 64, 72, 85, 120, 150]
print(median(orders), median(orders + [1200]))
```

Output:

```text
62.0 64
```

Median in SQLite using window functions, on the ShopLite `orders` sample (all 8 orders: 24, 30, 45, 45, 60, 64, 120, 150):

```sql
WITH ranked AS (
  SELECT total_amount,
         ROW_NUMBER() OVER (ORDER BY total_amount) AS rn,
         COUNT(*)     OVER ()                      AS n
  FROM orders
)
SELECT AVG(total_amount) AS median_amount
FROM ranked
WHERE rn IN ((n + 1) / 2, (n + 2) / 2);
```

With n = 8, integer division gives positions 4 and 5 → (45 + 60) / 2 = **52.5**. For odd n both expressions point to the same row.

## 4. Pitfalls
- **Averaging medians.** The median of all data is not the average of group medians. Compute from raw rows.
- **Forgetting to sort.** The median is the middle of *sorted* data.
- **Using median when totals matter.** For budgeting revenue you need the mean (total = mean × n), not the median.
- **Ignoring ties and the even-n rule.** Know your tool's method; some return the lower middle value instead of the average.
- **Reporting median without spread.** Pair it with the IQR.

## 5. Try It
1. Find the median of delivery times (hours): 30, 22, 75, 41, 28.
2. Group A median 50, group B median 70, equal sizes. Can you say the combined median is 60?

<details><summary>Answer</summary>

1. Sorted: 22, 28, 30, 41, 75 → median 30.
2. No. The combined median depends on how the values interleave; you need the raw data.
</details>

## 6. Recall
Q: How do you find the median when n is even?
A: Sort the values and average the two middle ones.

Q: Why is the median robust to outliers?
A: It depends on the position of the middle value, not the size of extreme values.

Q: If mean > median, what shape is the data likely to have?
A: Right-skewed, with a long tail of large values.

Q: Why can't BI tools pre-aggregate medians like sums?
A: The median of a combined group can't be derived from group medians; it needs the raw values.

@@ 3 | TOPIC | Mode |  | MUST
# Mode

## 1. In Simple Words
**Analogy: the most popular ice-cream flavour.** An ice-cream shop counts scoops sold by flavour. The flavour sold most often is the mode. You can't "average" vanilla and chocolate, but you can say which is most popular.

| Ice-cream shop | Mode |
|---|---|
| Flavours | Values or categories |
| Scoop counts | Frequencies |
| Best-selling flavour | Mode |
| Two flavours tied at the top | Bimodal (two modes) |

The mode is the value that appears most often. It is the only measure of central tendency that works for categorical data, and it reveals peaks in numerical data.

## 2. How It Works
**Steps:** count the frequency of each value; the value(s) with the highest count are the mode(s).

| Case | Description |
|---|---|
| Unimodal | One clear peak |
| Bimodal / multimodal | Two or more values tie, or a histogram shows two peaks |
| No useful mode | All values unique (common in continuous data) |

**Continuous data:** exact repeats are rare (64.37 vs 64.38), so look at the **modal class**: the histogram bin with the highest count.

**Comparing the three measures:**

| | Mean | Median | Mode |
|---|---|---|---|
| Data types | Numerical | Numerical, ordinal | All, including nominal |
| Uses all values | Yes | No (position only) | No (frequency only) |
| Sensitive to outliers | Very | Hardly | No |
| Can be non-unique | No | No | Yes |
| BI use | Totals, AOV | Typical value of skewed data | Most common category, popular price point |

**Why bimodality matters:** two peaks usually mean two different populations mixed together. For ShopLite, an order-value histogram with peaks at 30 and 140 might be consumer orders vs business orders. The mean (somewhere between) describes neither group. Split by segment.

**SQL:** there is no standard `MODE()` aggregate in SQLite or MySQL; use `GROUP BY ... ORDER BY COUNT(*) DESC`. PostgreSQL and Oracle have `MODE() WITHIN GROUP (ORDER BY x)`, but it returns only one value even if there are ties.

## 3. Worked Example
Recurring sample: 24, 30, 45, 45, 60, 64, 72, 85, 120, 150. 45 appears twice; everything else once. Mode = **45**.

Most common channel and most common product in the ShopLite sample:

```sql
SELECT channel, COUNT(*) AS n
FROM orders
GROUP BY channel
ORDER BY n DESC;
```

Result on the sample: web 5, app 3 → modal channel **web**.

```sql
SELECT p.name, SUM(oi.qty) AS units
FROM order_items oi JOIN products p ON p.product_id = oi.product_id
GROUP BY p.name
ORDER BY units DESC
LIMIT 3;
```

Result: Linen Sheet Set 5, Oak Cutting Board 4, Ceramic Mug 4. The modal product is clear, but second place is a tie, so a "top 2" list would have to choose between Oak Cutting Board and Ceramic Mug. State a tie-break rule (e.g. by revenue) or show both.

```python
from statistics import mode, multimode

orders = [24, 30, 45, 45, 60, 64, 72, 85, 120, 150]
print(mode(orders))
print(multimode(["web", "app", "web", "app", "email"]))
```

Output:

```text
45
['web', 'app']
```

`multimode` returns all tied modes; `mode` returns the first one it meets.

## 4. Pitfalls
- **Mode of continuous data.** Exact repeats are coincidences. Use the modal bin of a histogram.
- **Hiding ties.** `LIMIT 1` silently picks one of several equal values. Check for ties.
- **Ignoring bimodality.** Two peaks mean two groups. Segment instead of averaging.
- **Reporting mode as "average".** Say "most common", not "average", for clarity.
- **Small samples.** A mode based on two repeats in ten values is fragile. Check counts.

## 5. Try It
1. Values: 2, 3, 3, 5, 7, 7, 9. What is the mode?
2. A histogram of ShopLite delivery times shows peaks at 1 day and 4 days. What might explain it?

<details><summary>Answer</summary>

1. Bimodal: 3 and 7.
2. Two groups, e.g. domestic UK deliveries vs international (US, DE), or two couriers. Split by country or courier.
</details>

## 6. Recall
Q: What is the mode?
A: The value or category that appears most often.

Q: Which measure of central tendency works for nominal data?
A: Only the mode.

Q: What does a bimodal distribution usually suggest?
A: Two different groups are mixed in the data and should be analysed separately.

Q: How do you find the mode in SQLite?
A: GROUP BY the column, ORDER BY COUNT(*) DESC, and check for ties at the top.

@@ 2 | MODULE | Dispersion | Descriptive statistics: spread of the data | MUST
# Dispersion

Two ShopLite warehouses both average 2 days to deliver. In one, every parcel arrives in 2 days. In the other, half arrive the next day and half take three days. Same mean, very different customer experience. Dispersion (spread) measures that difference.

This section covers four measures:
- **Range**: largest minus smallest; simple but driven by extremes.
- **Variance**: average squared distance from the mean; the mathematical foundation.
- **Standard deviation**: square root of variance, back in the original units.
- **IQR**: spread of the middle 50%; robust to outliers and the basis of box plots and outlier rules.

Always report a measure of spread with a measure of centre: mean with standard deviation, median with IQR. Spread is also what later makes statistical tests possible: a difference between two groups is only meaningful relative to how much values vary.

**Shared analogy: archers at a target.** Two archers can both centre their arrows on the bullseye on average, but one has a tight cluster and the other is scattered all over the board. Dispersion measures the size of the cluster.

@@ 3 | TOPIC | Range |  | MUST
# Range

## 1. In Simple Words
**Analogy: a weather forecast's high and low.** "Today: low 8°C, high 19°C." The gap of 11 degrees tells you at once how much the day varies, so you know whether to bring a jacket.

| Weather | Range |
|---|---|
| Daily low | Minimum |
| Daily high | Maximum |
| Gap between them | Range = max − min |
| One freak heat spike | Outlier that inflates the range |

The range is the difference between the largest and smallest values. It is the simplest measure of spread, quick to compute and easy to explain, but it depends entirely on the two most extreme values.

## 2. How It Works
**Formula:** Range = max − min

**Strengths:**
- Instant to compute (`MAX(x) - MIN(x)` in SQL).
- Easy to communicate ("prices run from 9 to 150").
- Useful for sanity checks: a negative minimum order value or a maximum of 999,999 reveals data errors.

**Weaknesses:**
- Uses only two values; ignores everything in between.
- Very sensitive to outliers.
- Tends to grow with sample size (more data → more chance of an extreme).

**Related measures:**

| Measure | Formula | Robust? |
|---|---|---|
| Range | max − min | No |
| Interquartile range (IQR) | Q3 − Q1 | Yes |
| 10–90 percentile range | P90 − P10 | Fairly |
| Min/max shown separately | – | Use for data-quality checks |

**Practical BI uses:**
- Data profiling: check min and max of every numeric column when you receive new data.
- Price bands and operational limits ("delivery times this week ranged from 18 to 96 hours").
- Control limits in simple monitoring.

## 3. Worked Example
Recurring sample: 24, 30, 45, 45, 60, 64, 72, 85, 120, 150.

Range = 150 − 24 = **126**.

Add the 1,200 business order: range = 1,200 − 24 = **1,176**. One value made the range more than nine times larger, while the middle of the data didn't change.

Profiling ShopLite tables with range checks:

```sql
SELECT 'orders.total_amount' AS col,
       MIN(total_amount) AS min_v, MAX(total_amount) AS max_v,
       MAX(total_amount) - MIN(total_amount) AS range_v
FROM orders
UNION ALL
SELECT 'order_items.unit_price', MIN(unit_price), MAX(unit_price),
       MAX(unit_price) - MIN(unit_price)
FROM order_items
UNION ALL
SELECT 'order_items.qty', MIN(qty), MAX(qty), MAX(qty) - MIN(qty)
FROM order_items;
```

Output on the sample data:

```text
col                    | min_v | max_v | range_v
orders.total_amount    | 24.0  | 150.0 | 126.0
order_items.unit_price | 9.0   | 60.0  | 51.0
order_items.qty        | 1     | 2     | 1
```

Nothing negative, nothing absurd: the data passes this first check. If `qty` showed a max of 500, you'd investigate before analysing.

Range by channel, to compare spread:

```python
web = [64, 45, 120, 150, 60]
app = [30, 24, 45]
print(max(web) - min(web), max(app) - min(app))
```

Output:

```text
105 21
```

Web order values vary far more than app order values in this sample, which would prompt a look at the business orders placed through the web.

## 4. Pitfalls
- **Using range as the only spread measure.** It ignores all but two values. Add IQR or standard deviation.
- **Comparing ranges of different sample sizes.** Larger samples tend to have larger ranges. Compare robust measures instead.
- **Letting data errors set the range.** A test order of 0.01 or 99,999 distorts it. Clean first, then report.
- **Forgetting units and period.** "Range 126" of what, over which period? Label it.
- **Not using min/max for profiling.** It's the cheapest data-quality check there is; do it on every new dataset.

## 5. Try It
1. Delivery hours: 20, 24, 26, 30, 31, 33, 240. Compute the range with and without the last value.
2. Write SQL to show min, max and range of `spend` by channel in `marketing_spend`.

<details><summary>Answer</summary>

1. With: 240 − 20 = 220. Without: 33 − 20 = 13.
2. `SELECT channel, MIN(spend), MAX(spend), MAX(spend) - MIN(spend) AS range_spend FROM marketing_spend GROUP BY channel;`
</details>

## 6. Recall
Q: What is the range?
A: The maximum value minus the minimum value.

Q: What is the main weakness of the range?
A: It depends only on the two most extreme values, so outliers dominate it.

Q: What is a practical BI use of min and max?
A: Data profiling: spotting impossible or suspicious values in new data.

Q: Why does the range tend to grow with sample size?
A: More data gives more chances to include an extreme value.

@@ 3 | TOPIC | Variance |  | MUST
# Variance

## 1. In Simple Words
**Analogy: how far children stand from the teacher in a playground.** Measure each child's distance from the teacher, square it (so far-away children count a lot more), and average those squares. A big result means the class is scattered; a small one means they're huddled close.

| Playground | Variance |
|---|---|
| Teacher's position | Mean |
| Each child's distance | Deviation xᵢ − x̄ |
| Squaring distances | Makes all positive and punishes big gaps |
| Average of squares | Variance |

Variance is the average squared distance of values from their mean. It is the core measure of spread in statistics, but its units are squared (e.g. "currency squared"), so for reporting we usually take its square root, the standard deviation.

## 2. How It Works
**Population variance** (you have every value):

σ² = Σ(xᵢ − μ)² / N

**Sample variance** (you have a sample and estimate the population):

s² = Σ(xᵢ − x̄)² / (n − 1)

**Why n − 1 (Bessel's correction)?** The sample mean is computed from the same data, so values sit a little closer to x̄ than to the true μ. Dividing by n − 1 instead of n corrects that downward bias. For large n the difference is tiny.

**Why square instead of absolute values?** Squaring makes the maths tidy (variances of independent variables add up, calculus works smoothly) and it penalises large deviations more. The mean absolute deviation exists but is used less.

**Useful properties:**
- Variance ≥ 0; it's 0 only if all values are equal.
- Adding a constant doesn't change variance; multiplying by c multiplies variance by c².
- For independent variables: Var(X + Y) = Var(X) + Var(Y).

**Tool defaults matter:**

| Tool | Sample (n − 1) | Population (n) |
|---|---|---|
| Python `statistics` | `variance` | `pvariance` |
| NumPy | `np.var(x, ddof=1)` | `np.var(x)` (default ddof=0) |
| pandas | `Series.var()` (default ddof=1) | `Series.var(ddof=0)` |
| Excel | `VAR.S` | `VAR.P` |
| PostgreSQL | `VAR_SAMP` / `VARIANCE` | `VAR_POP` |

SQLite has no built-in variance; compute it from sums (below).

## 3. Worked Example
Recurring sample: 24, 30, 45, 45, 60, 64, 72, 85, 120, 150. Mean = 69.5.

| x | x − 69.5 | (x − 69.5)² |
|---|---|---|
| 24 | −45.5 | 2,070.25 |
| 30 | −39.5 | 1,560.25 |
| 45 | −24.5 | 600.25 |
| 45 | −24.5 | 600.25 |
| 60 | −9.5 | 90.25 |
| 64 | −5.5 | 30.25 |
| 72 | 2.5 | 6.25 |
| 85 | 15.5 | 240.25 |
| 120 | 50.5 | 2,550.25 |
| 150 | 80.5 | 6,480.25 |
| **Sum** | 0 | **14,228.5** |

- Population variance = 14,228.5 / 10 = **1,422.85**
- Sample variance = 14,228.5 / 9 = **1,580.94**

```python
from statistics import variance, pvariance
import numpy as np

orders = [24, 30, 45, 45, 60, 64, 72, 85, 120, 150]
print(round(pvariance(orders), 2), round(variance(orders), 2))
print(round(np.var(orders), 2), round(np.var(orders, ddof=1), 2))
```

Output:

```text
1422.85 1580.94
1422.85 1580.94
```

**Variance in SQLite** using the shortcut s² = (Σx² − (Σx)²/n) / (n − 1):

```sql
SELECT COUNT(*) AS n,
       (SUM(total_amount * total_amount)
        - SUM(total_amount) * SUM(total_amount) / COUNT(*))
       / (COUNT(*) - 1) AS sample_variance
FROM orders;
```

On the 8-order sample (24, 30, 45, 45, 60, 64, 120, 150) this returns n = 8 and a sample variance of about **1,991.64**. (The shortcut can lose precision with huge values; it's fine for typical business data.)

## 4. Pitfalls
- **Mixing up n and n − 1.** NumPy defaults to population, pandas to sample. Set `ddof` explicitly.
- **Reporting variance to business users.** Squared units confuse people. Report standard deviation instead.
- **Forgetting outliers.** Squaring makes extreme values dominate. Check for outliers first.
- **Adding variances of dependent variables.** Var(X + Y) = Var(X) + Var(Y) only if X and Y are independent.
- **Integer arithmetic in SQL.** Make sure sums are computed as decimals (`* 1.0` if needed).

## 5. Try It
1. Values 2, 4, 6. Compute population and sample variance.

<details><summary>Answer</summary>

Mean 4; squared deviations 4, 0, 4, sum 8. Population 8 / 3 ≈ 2.67; sample 8 / 2 = 4.
</details>

## 6. Recall
Q: What is variance?
A: The average squared deviation of values from their mean.

Q: Why does sample variance divide by n − 1?
A: To correct the bias from measuring deviations around the sample mean rather than the true population mean (Bessel's correction).

Q: What is NumPy's default for np.var?
A: Population variance (ddof=0); use ddof=1 for sample variance.

Q: Why is variance rarely shown on business dashboards?
A: Its units are squared; standard deviation is in the original units and easier to read.

@@ 3 | TOPIC | STD | Standard deviation | MUST
# STD

## 1. In Simple Words
**Analogy: a bus timetable's reliability.** Two buses are both scheduled at 8:00 and both average 8:02. One usually arrives within a minute of that; the other can be ten minutes early or late. The "typical miss" in minutes is the standard deviation.

| Bus | Standard deviation |
|---|---|
| Average arrival time | Mean |
| Typical minutes off from average | Standard deviation |
| Reliable bus | Small SD |
| Unreliable bus | Large SD |

Standard deviation (SD) is the square root of variance. It measures the typical distance of values from the mean, in the same units as the data, which makes it the standard way to report spread.

## 2. How It Works
**Formulas:**
- Population: σ = √( Σ(xᵢ − μ)² / N )
- Sample: s = √( Σ(xᵢ − x̄)² / (n − 1) )

**Interpreting SD with the normal distribution (68–95–99.7 rule):** if data is roughly bell-shaped,
- about 68% of values lie within 1 SD of the mean,
- about 95% within 2 SD,
- about 99.7% within 3 SD.

This rule fails for skewed data; check the shape first.

**Z-score:** how many SDs a value is from the mean.

z = (x − x̄) / s

|z| > 2 is unusual and |z| > 3 very unusual in roughly normal data. Z-scores let you compare values on different scales.

**Coefficient of variation (CV):** relative spread, unitless.

CV = s / x̄

Use it to compare variability of things with different means (e.g. spend volatility of a big vs small channel).

**Standard deviation vs standard error:**

| | Standard deviation (s) | Standard error (SE = s / √n) |
|---|---|---|
| Describes | Spread of individual values | Uncertainty of the sample mean |
| Shrinks with more data? | No (settles at the true SD) | Yes |
| Used for | Describing data, z-scores | Confidence intervals, tests |

**In tools:** Python `statistics.stdev` (sample) / `pstdev` (population); NumPy `np.std(x, ddof=1)`; Excel `STDEV.S` / `STDEV.P`; PostgreSQL `STDDEV_SAMP` / `STDDEV_POP`. SQLite has no built-in SD (take `sqrt` of the variance from the previous topic; `sqrt` is available in SQLite builds with math functions, 3.35+).

## 3. Worked Example
Recurring sample: 24, 30, 45, 45, 60, 64, 72, 85, 120, 150. Sample variance = 1,580.94.

s = √1,580.94 ≈ **39.76**

z-score of the 150 order: (150 − 69.5) / 39.76 ≈ **2.02**: unusually large, but this data is skewed, so treat the 68–95–99.7 rule loosely.

CV = 39.76 / 69.5 ≈ **0.57** (57%).

Comparing delivery reliability of two couriers (hours):

```python
from statistics import mean, stdev

courier_a = [46, 48, 47, 49, 50, 48]
courier_b = [30, 62, 41, 55, 38, 62]
for name, d in [("A", courier_a), ("B", courier_b)]:
    print(name, round(mean(d), 1), round(stdev(d), 1))

orders = [24, 30, 45, 45, 60, 64, 72, 85, 120, 150]
s = stdev(orders)
print(round(s, 2), round((150 - mean(orders)) / s, 2), round(s / mean(orders), 2))
```

Output:

```text
A 48 1.4
B 48 13.5
39.76 2.02 0.57
```

Both couriers average 48 hours, but courier B's SD is nearly ten times larger. If ShopLite promises "delivery in 2 days", A keeps that promise; B regularly breaks it. Spread, not the mean, drives the decision.

## 4. Pitfalls
- **Applying the 68–95–99.7 rule to skewed data.** It holds only for roughly normal data. Look at a histogram first.
- **Confusing SD with standard error.** SD describes individual values; SE describes the precision of the mean.
- **Comparing SDs of very different means.** Use the coefficient of variation.
- **Sample vs population mix-ups.** Know which your tool computes.
- **Reporting the mean without SD.** "Average delivery 48 hours" hides courier B's problem. Always add a spread measure.

## 5. Try It
1. Mean delivery time 40 hours, SD 8 hours, roughly normal. What range holds about 95% of deliveries?
2. An order of 200 when mean = 70 and SD = 40. What is its z-score?

<details><summary>Answer</summary>

1. 40 ± 2 × 8 → 24 to 56 hours.
2. (200 − 70) / 40 = 3.25: very unusual.
</details>

## 6. Recall
Q: What is the standard deviation?
A: The square root of variance: the typical distance of values from the mean, in the data's own units.

Q: State the 68–95–99.7 rule.
A: For roughly normal data, about 68%, 95% and 99.7% of values lie within 1, 2 and 3 standard deviations of the mean.

Q: What is a z-score?
A: The number of standard deviations a value lies from the mean: (x − mean) / SD.

Q: How does standard error differ from standard deviation?
A: SD measures spread of individual values; SE = SD / √n measures uncertainty of the sample mean and shrinks with more data.

@@ 3 | TOPIC | IQR | Interquartile range | MUST
# IQR

## 1. In Simple Words
**Analogy: describing a race by the middle of the pack.** Ignore the elite runners at the front and the walkers at the back. Where do the middle half of runners finish? That middle band tells you what a typical runner experiences.

| Race | IQR |
|---|---|
| Runner a quarter of the way through the field | Q1 (25th percentile) |
| Runner three quarters of the way through | Q3 (75th percentile) |
| Gap between them | IQR = Q3 − Q1 |
| Elite runners and walkers | Outliers, ignored |

The interquartile range is the spread of the middle 50% of the data: Q3 minus Q1. Because it ignores the top and bottom quarters, it is robust to outliers, which makes it the natural partner of the median.

## 2. How It Works
**Quartiles** split sorted data into four equal parts:
- Q1: 25% of values below
- Q2: the median (50%)
- Q3: 75% of values below

IQR = Q3 − Q1

**Computation methods differ.** There are several conventions for quartiles of small samples. Two common ones:

| Method | Used by | Recurring sample Q1 / Q3 |
|---|---|---|
| Linear interpolation (inclusive) | Excel `QUARTILE.INC`, NumPy and pandas default, Python `quantiles(method='inclusive')` | 45 / 81.75 |
| Exclusive | Excel `QUARTILE.EXC`, Python `statistics.quantiles` default | 41.25 / 93.75 |

For large datasets the difference is negligible; for small ones, say which method you used.

**The 1.5 × IQR outlier rule (Tukey's fences):**
- Lower fence = Q1 − 1.5 × IQR
- Upper fence = Q3 + 1.5 × IQR
- Values outside the fences are flagged as potential outliers.

**Box plot:** box from Q1 to Q3, a line at the median, whiskers to the most extreme values inside the fences, dots for outliers. It shows centre, spread, skew and outliers in one picture and is ideal for comparing groups.

**Five-number summary:** min, Q1, median, Q3, max.

## 3. Worked Example
Recurring sample: 24, 30, 45, 45, 60, 64, 72, 85, 120, 150.

Using the inclusive (linear interpolation) method, position = 1 + p × (n − 1):
- Q1 position = 1 + 0.25 × 9 = 3.25 → 45 + 0.25 × (45 − 45) = **45**
- Q3 position = 1 + 0.75 × 9 = 7.75 → 72 + 0.75 × (85 − 72) = **81.75**
- IQR = 81.75 − 45 = **36.75**

Fences: lower = 45 − 1.5 × 36.75 = **−10.125**; upper = 81.75 + 55.125 = **136.875**. The 150 order is above the upper fence → flagged as a potential outlier (a business order, worth checking, not deleting blindly).

```python
from statistics import quantiles, median
import numpy as np

orders = [24, 30, 45, 45, 60, 64, 72, 85, 120, 150]
q1, q2, q3 = quantiles(orders, n=4, method="inclusive")
iqr = q3 - q1
upper = q3 + 1.5 * iqr
print(q1, q2, q3, iqr)
print([x for x in orders if x > upper or x < q1 - 1.5 * iqr])
print(np.percentile(orders, [25, 75]))
```

Output:

```text
45.0 62.0 81.75 36.75
[150]
[45.   81.75]
```

Adding the 1,200 order changes the IQR only slightly (Q1 45, Q3 102.5 with the inclusive method on 11 values, IQR 57.5), while the range jumps from 126 to 1,176. That is robustness in action.

## 4. Pitfalls
- **Not stating the quartile method.** Excel, Python and SQL tools may give different Q1/Q3 on small data. Name the method.
- **Deleting every flagged outlier.** The 1.5 × IQR rule flags candidates. Investigate: some are errors, others are your most valuable customers.
- **Using the 1.5 × IQR rule on heavily skewed data.** It flags many legitimate large values. Consider a log scale or a higher multiplier.
- **Reporting IQR without the median.** Pair them, as you pair mean with SD.
- **Box plots for tiny samples.** With 5 values a box plot is misleading. Show the points instead.

## 5. Try It
1. Q1 = 30, Q3 = 70. Compute the IQR and the fences. Is 140 an outlier?

<details><summary>Answer</summary>

IQR = 40. Lower fence 30 − 60 = −30; upper fence 70 + 60 = 130. 140 > 130, so it is flagged.
</details>

## 6. Recall
Q: What is the IQR?
A: Q3 minus Q1: the spread of the middle 50% of the data.

Q: State Tukey's outlier rule.
A: Flag values below Q1 − 1.5 × IQR or above Q3 + 1.5 × IQR.

Q: Why is the IQR robust?
A: It ignores the top and bottom 25% of values, so extremes don't affect it.

Q: What is the five-number summary?
A: Minimum, Q1, median, Q3, maximum.

@@ 2 | MODULE | Distribution | Shape of the data | SHOULD
# Distribution

Centre and spread don't tell the whole story. Two datasets can have the same mean and standard deviation but completely different shapes: one symmetric, one with a long tail of huge values; one with a sharp peak and fat tails, one flat. The **distribution** describes that shape.

This section covers two shape measures:
- **Skewness**: is the data lopsided, with a long tail to one side?
- **Kurtosis**: how heavy are the tails, meaning how often do extreme values occur?

Shape matters in BI because it decides which summary to trust (mean or median), whether the 68–95–99.7 rule applies, whether statistical tests that assume normality are safe, and whether a log scale would make a chart readable. ShopLite's order values, like most money data, are right-skewed.

**Shared analogy: a sand pile.** Pour sand from above and it forms a symmetric cone (normal). Pour it while the wind blows and the pile leans to one side (skew). Pour it from very high and you get a sharp spike with sand scattered far out (heavy tails, high kurtosis). Always look at the pile, not just its average height.

@@ 3 | TOPIC | Skewness |  | SHOULD
# Skewness

## 1. In Simple Words
**Analogy: salaries at a company.** Most staff earn similar amounts, but a few executives earn far more. Plot it and you get a big hump on the left and a long thin tail stretching right. That lopsidedness is skewness.

| Company salaries | Skewness |
|---|---|
| Most staff in a hump | Bulk of the data |
| A few huge executive pay packets | Long right tail |
| Average pulled up by executives | Mean > median |
| A lopsided pile | Positive (right) skew |

Skewness measures asymmetry. **Right (positive) skew** has a long tail of large values; **left (negative) skew** has a long tail of small values; zero means roughly symmetric.

## 2. How It Works
**Sample skewness (Fisher–Pearson, the "biased" version):**

g₁ = [ (1/n) Σ(xᵢ − x̄)³ ] / [ (1/n) Σ(xᵢ − x̄)² ]^(3/2)

Cubing keeps the sign of deviations, so a long right tail produces a positive sum. Many tools apply a small-sample correction (adjusted skewness, used by pandas and Excel's `SKEW`):

G₁ = g₁ × √(n(n − 1)) / (n − 2)

**Rules of thumb (rough, not laws):**

| Skewness | Interpretation |
|---|---|
| −0.5 to 0.5 | Approximately symmetric |
| 0.5 to 1 (or −1 to −0.5) | Moderately skewed |
| > 1 (or < −1) | Highly skewed |

**Quick signs without formulas:**
- Mean > median → probably right-skewed.
- Histogram with a long tail to the right.
- Box plot: median closer to Q1, longer upper whisker, outliers above.

**Typical right-skewed BI data:** order values, customer lifetime value, session length, delivery times, income, number of purchases per customer. Left skew is rarer: scores on an easy test, product age at return when most returns happen late.

**What to do about skew:**
1. Report the **median** and IQR, not just mean and SD.
2. Use a **log scale** on charts so the bulk isn't squashed into one corner.
3. **Log-transform** for modelling (log(x) of right-skewed data is often near-normal).
4. **Segment:** skew often comes from mixing groups (consumers vs businesses).

## 3. Worked Example
Recurring sample: 24, 30, 45, 45, 60, 64, 72, 85, 120, 150. Mean 69.5, median 62 → mean > median hints at right skew.

Computing g₁:
- Σ(x − x̄)² = 14,228.5 → (1/n) = 1,422.85; raised to 1.5 ≈ 53,670.9
- Σ(x − x̄)³ = 467,925 → (1/n) = 46,792.5
- g₁ ≈ 46,792.5 / 53,670.9 ≈ **0.87** (moderate right skew)
- Adjusted: 0.87 × √(10 × 9) / 8 ≈ **1.03**

```python
from scipy import stats
import math

orders = [24, 30, 45, 45, 60, 64, 72, 85, 120, 150]
print(round(stats.skew(orders), 2), round(stats.skew(orders, bias=False), 2))

logged = [math.log(x) for x in orders]
print(round(stats.skew(logged), 2))
```

Output:

```text
0.87 1.03
-0.01
```

After a log transform the skewness drops to about −0.01, almost symmetric. That is why analysts often model or chart order values on a log scale.

## 4. Pitfalls
- **Mixing up direction.** Skew is named after the tail, not the hump. A long right tail = right (positive) skew.
- **Trusting skewness on tiny samples.** With 10 values it's unstable. Look at the histogram too.
- **Removing the tail as "outliers".** In revenue data the tail is often your most valuable customers. Segment rather than delete.
- **Different tool formulas.** pandas and Excel give the adjusted value, SciPy the biased one by default. State which.
- **Applying normal-based rules to skewed data.** The 68–95–99.7 rule and z-score cut-offs mislead. Use percentiles.

## 5. Try It
1. Mean delivery time 52 hours, median 40 hours. What skew would you expect, and which number should the headline use?

<details><summary>Answer</summary>

Mean > median suggests right skew (a tail of slow deliveries). Headline the median (40 h) and add a high percentile such as the 90th to show the tail.
</details>

## 6. Recall
Q: What does positive skewness mean?
A: The distribution has a long tail of large values to the right; usually mean > median.

Q: Name three right-skewed business variables.
A: Order value, customer lifetime value, delivery time, session length, income (any three).

Q: What transformation often makes right-skewed data closer to symmetric?
A: Taking the logarithm.

Q: What range of skewness is roughly symmetric by common rule of thumb?
A: Between −0.5 and 0.5.

@@ 3 | TOPIC | Kurtosis |  | SHOULD
# Kurtosis

## 1. In Simple Words
**Analogy: weather in two cities.** Both have the same average temperature and similar day-to-day variation. But one city has occasional brutal heatwaves and cold snaps far outside the usual range. That city's weather has "heavy tails": rare extremes happen more often than you'd expect.

| Weather | Kurtosis |
|---|---|
| Typical daily swings | Body of the distribution |
| Rare extreme days | Tails |
| City with frequent extremes | High kurtosis (heavy tails) |
| City with no extremes | Low kurtosis (light tails) |

Kurtosis measures how heavy the tails of a distribution are compared with a normal distribution. High kurtosis means extreme values occur more often; it is about tails and outliers, not really about how "peaked" the middle looks.

## 2. How It Works
**Formula (population-style):**

kurtosis = [ (1/n) Σ(xᵢ − x̄)⁴ ] / [ (1/n) Σ(xᵢ − x̄)² ]²

The 4th power makes far-out values dominate. A normal distribution has kurtosis **3**.

**Excess kurtosis** = kurtosis − 3, so the normal distribution scores 0. Most software (SciPy default, pandas, Excel `KURT`) reports **excess** kurtosis. Always check which.

| Excess kurtosis | Name | Meaning |
|---|---|---|
| ≈ 0 | Mesokurtic | Tails like a normal distribution |
| > 0 | Leptokurtic | Heavy tails: more extreme values than normal |
| < 0 | Platykurtic | Light tails: fewer extremes (e.g. uniform distribution, −1.2) |

**Why a BI analyst cares:**
- **Risk of surprises:** heavy-tailed data (daily revenue with occasional viral days, fraud amounts) produces extremes more often than a normal model predicts. Alerts and forecasts built on normal assumptions will be "surprised" too often.
- **Outlier rules:** z-score cut-offs flag too many points in heavy-tailed data.
- **Test reliability:** many tests assume roughly normal data; heavy tails reduce their reliability for small samples (consider non-parametric tests).

**Common misconception:** "high kurtosis = tall, pointy peak". A distribution can look peaked and have ordinary tails, or flat-topped with heavy tails. Kurtosis is dominated by the tails.

## 3. Worked Example
Recurring sample: 24, 30, 45, 45, 60, 64, 72, 85, 120, 150.

```python
from scipy import stats

orders = [24, 30, 45, 45, 60, 64, 72, 85, 120, 150]
print(round(stats.kurtosis(orders), 2))                 # excess, biased
print(round(stats.kurtosis(orders, fisher=False), 2))   # plain kurtosis
print(round(stats.kurtosis(orders, bias=False), 2))     # excess, adjusted (like pandas)

daily_revenue = [980, 1010, 1005, 995, 1020, 990, 1000, 1015, 985, 4200]
print(round(stats.kurtosis(daily_revenue), 2))
```

Output:

```text
-0.23
2.77
0.55
5.11
```

Reading it:
- The order sample has excess kurtosis around −0.23 (biased) or 0.55 (adjusted): with only 10 values, nothing clearly unusual about the tails.
- Ten days of ShopLite revenue, with one viral day of 4,200 among values near 1,000, gives excess kurtosis about **5.1**: heavy tails driven by a single extreme day.

Practical consequence: if ShopLite set an alert at "mean + 3 SD" on daily revenue, the viral day itself would inflate the mean and SD so much that a later genuine spike could slip under the threshold. With heavy-tailed data, use robust thresholds (median + k × IQR, or percentiles).

## 4. Pitfalls
- **Kurtosis vs excess kurtosis confusion.** A normal distribution is 3 or 0 depending on the definition. Check your tool.
- **Thinking kurtosis measures peakedness.** It mainly measures tail weight.
- **Trusting it on small samples.** One value can swing kurtosis massively. Use with large samples and plots.
- **Using mean ± 3 SD alerts on heavy-tailed data.** Use percentile- or IQR-based thresholds.
- **Ignoring it entirely.** In finance, fraud and demand planning, tails are where the money is lost.

## 5. Try It
1. A tool reports kurtosis 3.1 for daily orders. Is that heavy-tailed?
2. Which would you expect to have higher excess kurtosis: daily orders of a steady product, or daily orders of a product that occasionally goes viral on social media?

<details><summary>Answer</summary>

1. If it's plain kurtosis, 3.1 ≈ normal (excess 0.1). If it's excess kurtosis, 3.1 means heavy tails. Check the definition.
2. The viral product: rare extreme days create heavy tails.
</details>

## 6. Recall
Q: What does kurtosis measure?
A: How heavy the tails of a distribution are compared with a normal distribution.

Q: What is excess kurtosis?
A: Kurtosis minus 3, so that a normal distribution scores 0.

Q: What does positive excess kurtosis (leptokurtic) mean in practice?
A: Extreme values occur more often than a normal distribution would predict.

Q: Why are mean ± 3 SD alerts risky on heavy-tailed data?
A: Extremes inflate the mean and SD, and normal-based thresholds misjudge how often extremes occur.

@@ 2 | MODULE | Inferential Statistics | Drawing conclusions from samples | MUST
# Inferential Statistics

Descriptive statistics summarise the data you have. Inferential statistics let you draw conclusions about data you don't have: all future customers, the whole population, what would happen if every visitor saw the new checkout. It is the toolkit for questions like "Did the new checkout really increase conversion, or was it luck?".

The topics build on each other:
1. **Population & Sample**: the difference between what you measure and what you want to know.
2. **Hypothesis Testing**: the framework for deciding if an effect is real.
3. **Statistical tests**: which test fits which question (t-test, chi-square, and others).
4. **p-value**: what it means, and the many ways it is misread.
5. **Confidence Intervals**: a range of plausible values, often more useful than a yes/no test.
6. **Types of Errors**: false alarms vs missed effects, and how sample size controls them.

Running case: ShopLite tests a new one-page checkout (variant B) against the old one (control A), with 2,000 visitors each.

**Shared analogy: tasting soup.** You don't drink the whole pot to know if it needs salt; you stir it and taste a spoonful. Inferential statistics is the science of how much you can trust that spoonful, and how big the spoon must be.

@@ 3 | TOPIC | Population & Sample |  | MUST
# Population & Sample

## 1. In Simple Words
**Analogy: an election poll.** Pollsters can't ask every voter, so they ask about 1,000 people chosen carefully, and use the answers to estimate how the whole country will vote, with a margin of error.

| Election poll | Statistics |
|---|---|
| All voters | Population |
| The 1,000 people asked | Sample |
| Share of the 1,000 voting for party X | Statistic (sample estimate) |
| True share among all voters | Parameter (unknown) |
| Margin of error | Uncertainty from sampling |
| Calling only landlines | Sampling bias |

The **population** is the full group you want to understand. A **sample** is the subset you actually observe. You compute statistics from the sample to estimate parameters of the population.

## 2. How It Works

| | Population | Sample |
|---|---|---|
| Size | N | n |
| Mean | μ (parameter) | x̄ (statistic) |
| SD | σ | s |
| Proportion | p | p̂ |

**Sampling methods:**

| Method | How | Use |
|---|---|---|
| Simple random | Every member has equal chance | Default ideal |
| Stratified | Random within groups (country, segment) | Ensure small groups are represented |
| Cluster | Randomly pick whole groups (stores, days) | Cheaper when groups are natural |
| Systematic | Every k-th record | Easy on ordered lists; beware periodic patterns |
| Convenience | Whoever is easy to reach | Fast but biased |

**Common biases:**
- **Selection bias:** sample differs systematically (survey only app users).
- **Survivorship bias:** only seeing those who stayed (analysing current customers ignores churned ones).
- **Non-response bias:** those who answer differ from those who don't.

**Sampling error vs bias:** random samples vary from the population by chance (sampling error), which shrinks as n grows. Bias doesn't shrink with more data; a huge biased sample is still wrong.

**Standard error of the mean:** SE = s / √n. Quadrupling the sample halves the uncertainty.

**Central Limit Theorem (CLT):** for reasonably large n (often 30+ is quoted, more for very skewed data), the distribution of sample means is approximately normal, whatever the shape of the original data. This is why tests and confidence intervals on means work even for skewed order values.

**"But I have all the data!"** BI analysts often query every order. For describing the past, that's a population. But for questions about the future or about cause ("will the new checkout work for future visitors?"), your data is a sample of a larger process, and inference applies.

## 3. Worked Example
ShopLite has 60,000 customers (population). A satisfaction survey goes to a random 500 (sample). 410 say they're satisfied.

- p̂ = 410 / 500 = **0.82**
- SE = √(p̂(1 − p̂)/n) = √(0.82 × 0.18 / 500) ≈ **0.0172**
- Rough 95% margin of error ≈ 1.96 × 0.0172 ≈ **±3.4 points** → 78.6% to 85.4%

If the survey had been emailed only to customers who ordered in the last month, it would suffer selection bias: recent buyers are likely happier. A sample of 5,000 such customers would still be biased.

Simulating the CLT with skewed order values:

```python
import random
from statistics import mean, stdev

random.seed(1)
population = [random.lognormvariate(4, 0.6) for _ in range(60000)]
sample_means = [mean(random.sample(population, 50)) for _ in range(2000)]
print(round(mean(population), 1), round(mean(sample_means), 1))
print(round(stdev(population) / 50 ** 0.5, 1), round(stdev(sample_means), 1))
```

The two numbers on each line come out close: the average of sample means matches the population mean, and their spread matches σ / √n, even though order values are skewed. (Exact digits depend on the random generator.)

## 4. Pitfalls
- **Assuming a big sample fixes bias.** It only reduces random error. Fix how the sample is selected.
- **Survivorship bias.** Analysing only current customers misses why others left. Include churned customers.
- **Over-trusting small subgroups.** A segment of 30 respondents has a wide margin of error. Show it.
- **Treating "all the data" as the final word for future questions.** The future is a different population; inference still applies.
- **Non-random A/B assignment.** Let the system randomise users, not managers.

## 5. Try It
1. A sample of 400 customers has mean basket 62, SD 40. Compute the standard error.
2. What is the main bias if ShopLite surveys only customers who left a product review?

<details><summary>Answer</summary>

1. 40 / √400 = 40 / 20 = 2.
2. Selection (and non-response) bias: reviewers tend to be more engaged or have stronger opinions than typical customers.
</details>

## 6. Recall
Q: What is the difference between a parameter and a statistic?
A: A parameter describes the population (μ); a statistic is computed from a sample (x̄) to estimate it.

Q: Does a larger sample reduce bias?
A: No. It reduces random sampling error, but a biased selection stays biased.

Q: What does the Central Limit Theorem say?
A: For large enough samples, sample means are approximately normally distributed, whatever the shape of the original data.

Q: How does standard error change if you quadruple the sample size?
A: It halves, because SE = s / √n.

@@ 3 | TOPIC | Hypothesis Testing |  | MUST
# Hypothesis Testing

## 1. In Simple Words
**Analogy: a criminal trial.** The defendant is presumed innocent. The prosecution brings evidence. If the evidence would be very unlikely were the defendant innocent, the jury convicts; otherwise it acquits. "Not guilty" doesn't mean proven innocent, just not enough evidence.

| Trial | Hypothesis test |
|---|---|
| Presumed innocent | Null hypothesis H₀: no effect |
| Prosecution's claim | Alternative hypothesis H₁: there is an effect |
| Evidence | Sample data and test statistic |
| "Beyond reasonable doubt" | Significance level α (e.g. 0.05) |
| Convict | Reject H₀ |
| Acquit | Fail to reject H₀ (not "accept") |

Hypothesis testing is a formal way to decide whether an observed difference is large enough that chance alone is an unlikely explanation.

## 2. How It Works
**The steps:**
1. **State hypotheses.**
   - H₀: no difference (conversion B = conversion A).
   - H₁: a difference (B ≠ A for two-sided; B > A for one-sided).
2. **Choose α** before looking at results, usually 0.05.
3. **Choose the test** that fits the data (see *Statistical tests*).
4. **Check assumptions** (independence, sample size, distribution).
5. **Compute the test statistic** (z, t, χ²), which measures how far the data is from H₀ in units of expected noise.
6. **Find the p-value:** probability of a result at least this extreme if H₀ were true.
7. **Decide:** p ≤ α → reject H₀; p > α → fail to reject.
8. **Report** effect size and confidence interval, not just "significant".

**One-sided vs two-sided:** two-sided asks "is there any difference?"; one-sided asks "is B better?". Decide before seeing data. Two-sided is the safer default.

**Statistical vs practical significance:** with huge samples, a 0.01-point lift can be "significant" but worthless. With small samples, a big real effect can fail to reach significance. Always look at the size of the effect.

**Two-proportion z-test** (for comparing conversion rates):

p̂ = (x₁ + x₂) / (n₁ + n₂) (pooled rate)
SE = √( p̂(1 − p̂)(1/n₁ + 1/n₂) )
z = (p̂₂ − p̂₁) / SE

## 3. Worked Example
ShopLite checkout test:

| Group | Visitors | Orders | Conversion |
|---|---|---|---|
| A (old checkout) | 2,000 | 60 | 3.0% |
| B (new checkout) | 2,000 | 84 | 4.2% |

1. H₀: p_B = p_A. H₁: p_B ≠ p_A. α = 0.05, two-sided.
2. Pooled p̂ = 144 / 4,000 = 0.036.
3. SE = √(0.036 × 0.964 × (1/2,000 + 1/2,000)) ≈ 0.00589.
4. z = (0.042 − 0.030) / 0.00589 ≈ **2.04**.
5. Two-sided p-value ≈ **0.042**.
6. 0.042 ≤ 0.05 → reject H₀. The new checkout's higher conversion is unlikely to be pure chance.

```python
import math
from statistics import NormalDist

x_a, n_a, x_b, n_b = 60, 2000, 84, 2000
p_a, p_b = x_a / n_a, x_b / n_b
p_pool = (x_a + x_b) / (n_a + n_b)
se = math.sqrt(p_pool * (1 - p_pool) * (1 / n_a + 1 / n_b))
z = (p_b - p_a) / se
p_value = 2 * (1 - NormalDist().cdf(abs(z)))
print(round(z, 2), round(p_value, 3))
```

Output:

```text
2.04 0.042
```

**Report:** "The new checkout raised conversion from 3.0% to 4.2% (+1.2 points, a 40% relative lift; p = 0.04). The evidence is moderate: p is close to the threshold, so we recommend rolling out while monitoring conversion for two more weeks."

## 4. Pitfalls
- **Peeking and stopping early.** Checking daily and stopping when p dips below 0.05 inflates false positives. Fix the sample size or use sequential methods designed for peeking.
- **"Fail to reject" read as "no effect".** It means not enough evidence; the test may have been too small.
- **Choosing one-sided after seeing data.** Decide the direction in advance.
- **Testing many metrics and reporting the one that's significant.** With 20 metrics at α = 0.05, one will likely be "significant" by chance. Pre-register a primary metric or correct for multiple tests.
- **Ignoring effect size.** Report the lift and its confidence interval, not only the p-value.

## 5. Try It
1. A: 1,000 visitors, 50 orders. B: 1,000 visitors, 60 orders. Compute pooled p̂, SE and z. Is it significant at α = 0.05 (two-sided, critical |z| = 1.96)?

<details><summary>Answer</summary>

p̂ = 110 / 2,000 = 0.055. SE = √(0.055 × 0.945 × 0.002) ≈ 0.0102. z = (0.06 − 0.05) / 0.0102 ≈ 0.98. Not significant: |z| < 1.96, so fail to reject H₀ (the test is probably too small to detect a lift of this size).
</details>

## 6. Recall
Q: What is the null hypothesis?
A: The default claim of no effect or no difference, which the test tries to find evidence against.

Q: What does "fail to reject H₀" mean?
A: The data doesn't give enough evidence against H₀; it does not prove H₀ is true.

Q: Why is peeking at an A/B test and stopping early a problem?
A: Repeated checking inflates the chance of a false positive.

Q: What is the difference between statistical and practical significance?
A: Statistical significance says an effect is unlikely to be chance; practical significance says it is big enough to matter.

@@ 3 | TOPIC | Statistical tests |  | MUST
# Statistical tests

## 1. In Simple Words
**Analogy: a toolbox.** A hammer for nails, a screwdriver for screws, a wrench for bolts. Using the wrong tool doesn't just slow you down; it can damage the job. Statistical tests are the same: the right one depends on what you're comparing.

| Toolbox | Statistical tests |
|---|---|
| Nail, screw, bolt | Type of data and question |
| Hammer, screwdriver, wrench | t-test, chi-square, ANOVA... |
| Reading the instructions | Checking assumptions |
| Using a hammer on a screw | Wrong test, misleading result |

Each test asks the same basic question ("is this pattern bigger than chance?") but for a specific data type and design. Choose by: what kind of outcome variable, how many groups, and whether samples are paired.

## 2. How It Works
**Test chooser:**

| Question | Outcome type | Groups | Test | Non-parametric alternative |
|---|---|---|---|---|
| Compare a mean to a target | Numerical | 1 | One-sample t-test | Wilcoxon signed-rank |
| Compare two group means | Numerical | 2 independent | Welch's t-test | Mann–Whitney U |
| Before/after on same units | Numerical | 2 paired | Paired t-test | Wilcoxon signed-rank |
| Compare 3+ group means | Numerical | 3+ | One-way ANOVA | Kruskal–Wallis |
| Compare two proportions | Binary | 2 | Two-proportion z-test | Fisher's exact (small counts) |
| Association between categories | Categorical | Table | Chi-square test of independence | Fisher's exact |
| Relationship between two numbers | Numerical × numerical | – | Pearson correlation test | Spearman correlation |

**Parametric vs non-parametric:** parametric tests (t, ANOVA) assume roughly normal data or large samples (CLT). Non-parametric tests use ranks, make fewer assumptions, and suit skewed data or small samples, at some loss of power.

**Welch's t-test** (two independent means, unequal variances; a safe default over the classic Student's t):

t = (x̄₁ − x̄₂) / √(s₁²/n₁ + s₂²/n₂)

**Chi-square test of independence:** compares observed counts O in a table with expected counts E if the variables were independent, where E = row total × column total / grand total.

χ² = Σ (O − E)² / E

Assumption: expected counts of at least about 5 per cell; otherwise use Fisher's exact test. For 2×2 tables, SciPy applies Yates' continuity correction by default.

**ANOVA** tests whether at least one of several group means differs. If significant, use post-hoc tests (e.g. Tukey HSD) to find which ones.

## 3. Worked Example
**(a) Do web orders have a higher AOV than app orders?** Samples of 8 orders each:

- Web: 64, 45, 150, 60, 85, 72, 120, 58 → mean 81.75, s ≈ 35.7
- App: 30, 24, 45, 40, 52, 35, 48, 38 → mean 39.0, s ≈ 9.3

**(b) Does return rate depend on channel?** Delivered orders:

| | Returned | Not returned | Total |
|---|---|---|---|
| Web | 30 | 470 | 500 |
| App | 30 | 270 | 300 |

Return rates: web 6%, app 10%.

```python
from scipy import stats

web = [64, 45, 150, 60, 85, 72, 120, 58]
app = [30, 24, 45, 40, 52, 35, 48, 38]
t = stats.ttest_ind(web, app, equal_var=False)       # Welch's t-test
print(round(t.statistic, 2), round(t.pvalue, 4))

u = stats.mannwhitneyu(web, app, alternative="two-sided")
print(u.statistic, round(u.pvalue, 4))

table = [[30, 470], [30, 270]]   # rows web, app; cols returned, not returned
chi2, p, dof, expected = stats.chi2_contingency(table)
print(round(chi2, 2), round(p, 3), dof)
print(expected)
```

Output:

```text
3.28 0.0114
61.5 0.0023
3.77 0.052 1
[[ 37.5 462.5]
 [ 22.5 277.5]]
```

Reading the results:
- **AOV:** Welch t = 3.28, p ≈ 0.011. Mann–Whitney agrees (p ≈ 0.002). Web AOV is higher, beyond chance. Given the skew and small n, the agreement of the rank-based test adds confidence.
- **Returns:** χ² = 3.77, p ≈ 0.052 (with Yates' correction). Just above 0.05: the 6% vs 10% gap is suggestive but not conclusive at this sample size. Expected counts are all well above 5, so the test is valid. Collect more data before claiming app orders are returned more.

## 4. Pitfalls
- **Using the wrong test for the data type.** Means of categories or a t-test on counts in a table give nonsense. Use the chooser.
- **Independent test on paired data.** Before/after on the same customers needs a paired test.
- **Running many pairwise t-tests instead of ANOVA.** It inflates false positives. Use ANOVA plus post-hoc tests.
- **Chi-square with tiny expected counts.** Use Fisher's exact test.
- **Treating p = 0.052 and p = 0.048 as opposite truths.** They are nearly the same evidence. Report the numbers and effect sizes.

## 5. Try It
Pick the test:
1. Compare average delivery time across 4 couriers.
2. Did the same 200 customers spend more in the month after a loyalty programme launched than the month before?
3. Is product category associated with payment method?

<details><summary>Answer</summary>

1. One-way ANOVA (Kruskal–Wallis if very skewed).
2. Paired t-test (Wilcoxon signed-rank if skewed).
3. Chi-square test of independence.
</details>

## 6. Recall
Q: Which test compares two independent group means with possibly unequal variances?
A: Welch's t-test.

Q: Which test checks association between two categorical variables?
A: The chi-square test of independence (Fisher's exact test for small counts).

Q: When should you use a non-parametric test?
A: When data is clearly non-normal or skewed with small samples, or is ordinal; they rely on ranks rather than distribution assumptions.

Q: Why use ANOVA instead of many t-tests for 4 groups?
A: Multiple t-tests inflate the false-positive rate; ANOVA tests all groups at once.

@@ 3 | TOPIC | p-value |  | MUST
# p-value

## 1. In Simple Words
**Analogy: a suspicious coin.** A friend claims a coin is fair. You flip it 10 times and get 9 heads. You ask: "If the coin really were fair, how often would I see something this lopsided?" The answer, about 2%, is the p-value. Small p means "this would be surprising if the claim were true".

| Coin test | p-value |
|---|---|
| "The coin is fair" | Null hypothesis H₀ |
| 9 heads out of 10 | Observed data |
| How often a fair coin gives ≥ this extreme | p-value |
| "I'm suspicious if under 5%" | Significance level α |

The p-value is the probability of getting a result at least as extreme as the one observed, **assuming the null hypothesis is true**. It measures how surprising the data is under H₀, nothing more.

## 2. How It Works
**Definition:** p = P(data at least this extreme | H₀ true)

**Decision rule:** if p ≤ α (commonly 0.05), reject H₀.

**What the p-value is NOT:**

| Common misreading | Why it's wrong |
|---|---|
| "p = 0.03 means a 3% chance H₀ is true" | p assumes H₀ is true; it can't give H₀'s probability |
| "p = 0.03 means a 97% chance the effect is real" | Same error in reverse |
| "Small p means a big effect" | A tiny effect with huge n can give tiny p |
| "p > 0.05 proves no effect" | It may just mean too little data |
| "p = 0.049 and 0.051 are worlds apart" | They are almost identical evidence |

**What drives the p-value down:**
- Bigger effect (larger difference)
- Larger sample size
- Less noise (smaller variance)

**One-sided vs two-sided:** a two-sided p counts extremes in both directions; for symmetric tests it's twice the one-sided p.

**Good reporting practice:** give the exact p (p = 0.042, not "p < 0.05"), the effect size, and a confidence interval. The American Statistical Association's 2016 statement warns against basing decisions on p < 0.05 alone.

**Multiple testing:** if you test 20 independent metrics where nothing is really going on, the chance of at least one p < 0.05 is 1 − 0.95²⁰ ≈ 64%. The **Bonferroni correction** divides α by the number of tests (0.05 / 20 = 0.0025), which is simple but conservative.

## 3. Worked Example
**Coin:** P(≥ 9 heads in 10 | fair) = [C(10,9) + C(10,10)] / 2¹⁰ = (10 + 1) / 1,024 ≈ **0.0107** one-sided, ≈ **0.0215** two-sided (9+ heads or 9+ tails).

**ShopLite checkout:** z = 2.04 → two-sided p ≈ **0.042**. Interpretation: "If the new checkout had no effect, we'd see a gap this large or larger in about 4% of tests like this." It does *not* mean there's a 96% chance the checkout works.

**Same effect, different sample sizes:** conversion 3.0% vs 4.2%.

```python
import math
from math import comb
from statistics import NormalDist

one_sided = (comb(10, 9) + comb(10, 10)) / 2**10
print(round(one_sided, 4), round(2 * one_sided, 4))

def two_prop_p(p_a, p_b, n):
    pool = (p_a + p_b) / 2
    se = math.sqrt(pool * (1 - pool) * 2 / n)
    z = (p_b - p_a) / se
    return 2 * (1 - NormalDist().cdf(abs(z)))

for n in (500, 2000, 8000):
    print(n, round(two_prop_p(0.030, 0.042, n), 4))

print(round(1 - 0.95**20, 2))
```

Output:

```text
0.0107 0.0215
500 0.3084
2000 0.0416
8000 0.0
0.64
```

With 500 visitors per group the same 1.2-point lift gives p ≈ 0.31 (not significant); with 8,000 it's far below 0.0001 (prints as 0.0 after rounding). The effect didn't change; only the evidence did. The last line shows the 64% chance of at least one false positive across 20 tests.

## 4. Pitfalls
- **Reading p as the probability H₀ is true.** It's the probability of the data given H₀.
- **Equating small p with big effect.** Report effect size and a confidence interval.
- **"p-hacking".** Trying many cuts, filters or metrics until something hits p < 0.05. Decide the analysis plan before looking.
- **Treating 0.05 as magic.** It's a convention. Weigh p with effect size, cost and prior evidence.
- **Writing "p = 0.000".** Write "p < 0.001".

## 5. Try It
1. A test gives p = 0.20. Your manager says "so the new design definitely doesn't work". What do you reply?
2. You test 10 metrics. Using Bonferroni, what α should each test use for an overall 0.05?

<details><summary>Answer</summary>

1. "Not quite: we don't have enough evidence it works. The test may be too small to detect the effect; here's the confidence interval and the sample size we'd need."
2. 0.05 / 10 = 0.005.
</details>

## 6. Recall
Q: What is a p-value?
A: The probability of getting a result at least as extreme as the observed one, assuming the null hypothesis is true.

Q: Does p = 0.03 mean a 3% chance the null hypothesis is true?
A: No. The p-value assumes H₀ is true; it cannot give the probability that H₀ is true.

Q: What three things make a p-value smaller?
A: A larger effect, a larger sample, and less noise.

Q: What is the Bonferroni correction?
A: Dividing α by the number of tests to control false positives when testing many hypotheses.

@@ 3 | TOPIC | Confidence Intervals |  | MUST
# Confidence Intervals

## 1. In Simple Words
**Analogy: a fishing net vs a spear.** Trying to spear a fish with one throw (a single estimate) usually misses. Casting a net (a range) catches it far more reliably. A wider net catches more often but tells you less precisely where the fish is.

| Fishing | Confidence interval |
|---|---|
| Spear throw | Point estimate (e.g. mean = 69.5) |
| Net | Interval (e.g. 41 to 98) |
| How often the net method catches the fish | Confidence level (95%) |
| Wider net | Higher confidence or less data → wider interval |

A confidence interval (CI) is a range of plausible values for a population parameter, computed from sample data. A 95% CI comes from a method that captures the true value in 95% of repeated samples.

## 2. How It Works
**General form:** estimate ± critical value × standard error

**CI for a mean (t-interval):**

x̄ ± t* × s / √n, with t* from the t-distribution with n − 1 degrees of freedom.

For large n, t* ≈ z* = 1.96 for 95%.

**CI for a proportion (normal approximation, fine when n·p̂ and n·(1 − p̂) are both at least about 10):**

p̂ ± z* × √(p̂(1 − p̂)/n)

For small samples or rates near 0% or 100%, the Wilson interval is better.

**CI for a difference in proportions (A/B tests):**

(p̂_B − p̂_A) ± z* × √(p̂_A(1 − p̂_A)/n_A + p̂_B(1 − p̂_B)/n_B)

**Common critical values:**

| Confidence | z* |
|---|---|
| 90% | 1.645 |
| 95% | 1.96 |
| 99% | 2.576 |

**What makes the interval narrower:** larger n (width shrinks with √n, so 4× data halves the width), less variability, lower confidence level.

**Correct interpretation:** "We're 95% confident the true AOV lies between 41 and 98" is accepted shorthand. Strictly, the 95% describes the method: across many samples, 95% of intervals built this way contain the true value. A specific interval either contains it or not.

**Link to hypothesis tests:** if a 95% CI for a difference excludes 0, a two-sided test at α = 0.05 would reject "no difference" (for matching methods). CIs are often more useful than p-values because they show the size of the effect and its uncertainty.

## 3. Worked Example
**(a) Mean AOV** from the recurring sample (n = 10, x̄ = 69.5, s = 39.76):
- SE = 39.76 / √10 ≈ 12.57
- t* (9 df, 95%) ≈ 2.262
- CI = 69.5 ± 2.262 × 12.57 = 69.5 ± 28.4 → **41.1 to 97.9**

Very wide: ten orders tell you little about the true AOV.

**(b) Conversion of new checkout B:** 84 / 2,000 = 4.2%
- SE = √(0.042 × 0.958 / 2,000) ≈ 0.00449
- CI = 4.2% ± 1.96 × 0.449% → **3.32% to 5.08%**

**(c) Lift B − A:** 4.2% − 3.0% = 1.2 points
- SE = √(0.03 × 0.97 / 2,000 + 0.042 × 0.958 / 2,000) ≈ 0.00586
- CI = 1.2 ± 1.96 × 0.586 → **0.05 to 2.35 points**

The interval excludes 0 (consistent with p ≈ 0.04), but the lift could be anywhere from almost nothing to over 2 points. That uncertainty is important for forecasting revenue impact.

```python
import math
from statistics import mean, stdev
from scipy import stats

orders = [24, 30, 45, 45, 60, 64, 72, 85, 120, 150]
m, s, n = mean(orders), stdev(orders), len(orders)
t_star = stats.t.ppf(0.975, n - 1)
half = t_star * s / math.sqrt(n)
print(round(t_star, 3), round(m - half, 1), round(m + half, 1))

pa, pb, n = 0.030, 0.042, 2000
se = math.sqrt(pa * (1 - pa) / n + pb * (1 - pb) / n)
diff = pb - pa
print(round((diff - 1.96 * se) * 100, 2), round((diff + 1.96 * se) * 100, 2))
```

Output:

```text
2.262 41.1 97.9
0.05 2.35
```

## 4. Pitfalls
- **"95% probability the true value is in this interval."** Common shorthand, but the 95% refers to the method's long-run success rate.
- **Using z instead of t for small samples.** With n = 10, 1.96 gives an interval that's too narrow. Use t*.
- **Normal approximation for rare events.** With 3 conversions in 200 visits, use the Wilson interval.
- **Overlapping CIs ≠ no significant difference.** Two group CIs can overlap while their difference is significant. Compute the CI of the difference directly.
- **Showing point estimates only.** Add error bars or ranges on dashboards where samples are small.

## 5. Try It
1. A survey of 400 customers gives 70% satisfied. Compute the 95% CI.
2. How many customers would you need to halve that interval's width?

<details><summary>Answer</summary>

1. SE = √(0.7 × 0.3 / 400) ≈ 0.0229; CI = 70% ± 4.5 → 65.5% to 74.5%.
2. Four times as many: 1,600.
</details>

## 6. Recall
Q: What is the general form of a confidence interval?
A: Estimate ± critical value × standard error.

Q: What does "95% confidence" refer to?
A: The method: across many repeated samples, 95% of intervals built this way contain the true value.

Q: How do you halve the width of a confidence interval?
A: Quadruple the sample size, since width shrinks with the square root of n.

Q: Why can CIs be more useful than p-values?
A: They show both the size of the effect and its uncertainty, not just whether it differs from zero.

@@ 3 | TOPIC | Types of Errors | Type I and Type II errors | MUST
# Types of Errors

## 1. In Simple Words
**Analogy: a smoke alarm.** It can fail in two ways. It can go off when there's no fire (you burnt toast): a false alarm. Or it can stay silent during a real fire: a missed detection. Make it more sensitive and you get more false alarms; make it less sensitive and you risk missing fires.

| Smoke alarm | Hypothesis test |
|---|---|
| Alarm with no fire | Type I error (false positive) |
| Silence during a fire | Type II error (false negative) |
| Sensitivity setting | Significance level α |
| Chance of catching a real fire | Power (1 − β) |

Every test can be wrong in two ways: declaring an effect that isn't there (Type I) or missing one that is (Type II). You control the first with α and the second mainly with sample size.

## 2. How It Works

| | H₀ actually true (no effect) | H₀ actually false (real effect) |
|---|---|---|
| **Reject H₀** | Type I error (α): false positive | Correct: true positive (power = 1 − β) |
| **Fail to reject H₀** | Correct: true negative | Type II error (β): false negative |

- **α** = P(Type I) = the significance level you choose, often 0.05.
- **β** = P(Type II); **power** = 1 − β, often targeted at 0.80.

**The trade-off:** lowering α (being stricter) raises β, unless you increase the sample size.

**Power depends on:**
1. Effect size: bigger effects are easier to detect.
2. Sample size: more data, more power.
3. Variability: less noise, more power.
4. α: a looser α gives more power (and more false positives).

**Sample size for comparing two proportions** (approximate, per group):

n ≈ (z_{α/2} + z_β)² × [p₁(1 − p₁) + p₂(1 − p₂)] / (p₂ − p₁)²

With α = 0.05 (two-sided) z_{α/2} = 1.96; power 0.80 → z_β = 0.84.

**Business costs decide the balance:**
- Type I in A/B testing: rolling out a change that does nothing, wasting development effort, possibly hurting users.
- Type II: shelving an improvement that would have earned money.
- Fraud detection: a false positive blocks a good customer; a false negative lets fraud through. Set thresholds by comparing these costs.

**Minimum detectable effect (MDE):** the smallest effect a test of a given size can reliably detect. Agree on it before running an experiment.

## 3. Worked Example
ShopLite wants to detect a lift from 3.0% to 3.6% conversion (a 20% relative lift), α = 0.05 two-sided, power 0.80.

n ≈ (1.96 + 0.84)² × [0.03 × 0.97 + 0.036 × 0.964] / (0.006)²
= 7.84 × [0.0291 + 0.034704] / 0.000036
= 7.84 × 0.063804 / 0.000036 ≈ **13,895 per group**

The earlier test used 2,000 per group. What was its power to detect that 3.0% → 3.6% lift?

```python
import math
from statistics import NormalDist

N = NormalDist()

def n_per_group(p1, p2, alpha=0.05, power=0.80):
    za, zb = N.inv_cdf(1 - alpha / 2), N.inv_cdf(power)
    return (za + zb) ** 2 * (p1 * (1 - p1) + p2 * (1 - p2)) / (p2 - p1) ** 2

def power(p1, p2, n, alpha=0.05):
    za = N.inv_cdf(1 - alpha / 2)
    se = math.sqrt(p1 * (1 - p1) / n + p2 * (1 - p2) / n)
    return 1 - N.cdf(za - abs(p2 - p1) / se)

print(math.ceil(n_per_group(0.030, 0.036)))
print(round(power(0.030, 0.036, 2000), 2))
print(round(power(0.030, 0.042, 2000), 2))
```

Output:

```text
13911
0.18
0.53
```

(13,911 vs the hand result 13,895 because the code uses exact z-values 1.95996 and 0.84162.)

So a 2,000-per-group test had only about an 18% chance of detecting a 20% relative lift, and about a 53% chance of detecting the 40% lift that actually appeared. If ShopLite had seen p > 0.05, concluding "no effect" would have been a likely Type II error. Size tests before running them.

## 4. Pitfalls
- **Running underpowered tests.** Most will miss real effects. Calculate sample size first.
- **Treating α = 0.05 as "5% of my wins are false".** The false share among your significant results can be much higher when true effects are rare. Be sceptical of surprising wins.
- **Ignoring costs.** Choose α and power by comparing the cost of each error.
- **Shrinking α without adding data.** Fewer false positives, many more misses.
- **Forgetting multiple testing.** Many tests multiply Type I errors. Correct or pre-register a primary metric.

## 5. Try It
1. In fraud detection at ShopLite, which is a Type I error and which is a Type II error if H₀ = "transaction is legitimate"?
2. Using the formula, how many visitors per group to detect 3.0% → 4.5%? (Use 1.96 and 0.84.)

<details><summary>Answer</summary>

1. Type I: flagging a legitimate transaction as fraud. Type II: letting a fraudulent transaction through.
2. 7.84 × (0.0291 + 0.042975) / 0.000225 = 7.84 × 0.072075 / 0.000225 ≈ 2,511 per group.
</details>

## 6. Recall
Q: What is a Type I error?
A: Rejecting a true null hypothesis: a false positive, with probability α.

Q: What is a Type II error?
A: Failing to reject a false null hypothesis: a false negative, with probability β.

Q: What is statistical power?
A: The probability of detecting a real effect, 1 − β, commonly targeted at 80%.

Q: Name four factors that affect power.
A: Effect size, sample size, variability and the significance level α.

@@ 2 | MODULE | Correlation & Regression | Relationships between variables | MUST
# Correlation & Regression

Business questions are often about relationships: Does more ad spend bring more revenue? Do customers who buy kitchenware also buy bedding? How much does a price change affect units sold? This section gives you the tools to measure and model such relationships, and the discipline not to over-interpret them.

The topics in order:
1. **Correlation vs Causation**: the single most important caution in analytics.
2. **Correlation Analysis**: measuring the strength and direction of a relationship (Pearson, Spearman).
3. **Regression Analysis**: the general idea of modelling an outcome from predictors.
4. **Linear Regression**: fitting a straight line, interpreting slope, intercept and R².
5. **Beyond Linear Regression**: multiple, polynomial, logistic and other models.

Running data for this section: eight weeks of ShopLite web ad spend and web revenue.

| Week | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
|---|---|---|---|---|---|---|---|---|
| Spend | 200 | 250 | 300 | 350 | 400 | 450 | 500 | 550 |
| Revenue | 900 | 1,050 | 1,100 | 1,300 | 1,250 | 1,500 | 1,600 | 1,580 |

**Shared analogy: footprints in the snow.** Two sets of footprints walking side by side tell you the walkers were together (correlation). They don't tell you who was leading whom (causation). Regression is measuring the stride so you can predict where the next footprint will land.

@@ 3 | TOPIC | Correlation vs Causation |  | MUST
# Correlation vs Causation

## 1. In Simple Words
**Analogy: ice cream and sunburn.** Ice-cream sales and sunburn cases rise and fall together. Ice cream doesn't cause sunburn; hot sunny weather causes both. The two are correlated because of a hidden third factor.

| Ice cream and sunburn | Analytics |
|---|---|
| Ice-cream sales | Variable X |
| Sunburn cases | Variable Y |
| Sunny weather | Confounder Z |
| "Ban ice cream to stop sunburn" | Wrong decision from correlation |

**Correlation** means two variables move together. **Causation** means changing one actually changes the other. Correlation is evidence worth investigating, not proof of cause.

## 2. How It Works
**Why X and Y can be correlated without X causing Y:**

| Reason | Explanation | ShopLite example |
|---|---|---|
| Confounding | A third factor drives both | December: ad spend and revenue both rise because of Christmas |
| Reverse causation | Y causes X | Marketing raises budgets when sales are already rising |
| Chance | Coincidence, especially with many variables | Revenue correlated with the number of blog posts last quarter |
| Selection bias | How data was selected creates the link | Analysing only customers who stayed |
| Common trend | Both grow over time | Customers and staff headcount both rising |

**Ways to establish causation, strongest first:**
1. **Randomised controlled experiments (A/B tests):** random assignment balances confounders on average. The gold standard.
2. **Natural experiments:** an external event splits groups as if randomly (e.g. an ad platform outage in one region).
3. **Quasi-experimental methods:** difference-in-differences, regression discontinuity, matched comparisons.
4. **Controlling for confounders in regression:** helps, but only for confounders you measured.

**Bradford Hill-style checks** (originally from epidemiology) help judge observational evidence: strength of association, consistency across settings, correct time order (cause before effect), dose–response (more X → more Y), plausible mechanism.

**Simpson's paradox:** a trend in combined data can reverse inside every subgroup because of a confounder. Always check key segments.

## 3. Worked Example
**Claim:** "Customers who use the ShopLite app spend 40% more per year, so we should push everyone to the app."

Check reasons:
- **Selection/confounding:** loyal, high-spending customers are more likely to install the app in the first place. Spending may cause app use, not the reverse.
- **Test:** randomly send half of web-only customers an app-install incentive. Compare annual spend of the whole incentive group with the whole control group (intention-to-treat), not just those who installed.

Result after 6 months (fictional): incentive group spend +6% vs control. The real causal effect of pushing the app is about 6%, not 40%.

**Simpson's paradox with ShopLite return rates:**

| Category | Web returns | Web orders | Web rate | App returns | App orders | App rate |
|---|---|---|---|---|---|---|
| Kitchen | 8 | 400 | 2.0% | 1 | 100 | 1.0% |
| Living | 20 | 100 | 20.0% | 72 | 400 | 18.0% |
| **Total** | 28 | 500 | **5.6%** | 73 | 500 | **14.6%** |

In each category the app has the *lower* return rate, yet overall the app looks far worse, because app customers buy mostly Living items, which are returned more. Category is the confounder.

```python
web = {"Kitchen": (8, 400), "Living": (20, 100)}
app = {"Kitchen": (1, 100), "Living": (72, 400)}
for cat in web:
    print(cat, web[cat][0] / web[cat][1], app[cat][0] / app[cat][1])
tot = lambda d: sum(r for r, n in d.values()) / sum(n for r, n in d.values())
print("Total", tot(web), tot(app))
```

Output:

```text
Kitchen 0.02 0.01
Living 0.2 0.18
Total 0.056 0.146
```

## 4. Pitfalls
- **Writing causal language for correlations.** Say "is associated with", not "drives", unless you ran an experiment.
- **Comparing self-selected groups.** App users, loyalty members and newsletter readers chose themselves. Randomise or control.
- **Ignoring time order.** If Y rose before X, X can't have caused it.
- **Mining many variables for correlations.** Some will appear by chance. Validate on new data.
- **Forgetting segments.** Check for Simpson's paradox in key dimensions.

## 5. Try It
1. ShopLite finds that weeks with more customer-service tickets have more revenue. Give two non-causal explanations.

<details><summary>Answer</summary>

Confounding: more orders lead to both more revenue and more tickets (order volume drives both). Common trend or seasonality: both peak in busy seasons such as November–December.
</details>

## 6. Recall
Q: What is a confounder?
A: A third variable that influences both X and Y, creating a correlation between them without X causing Y.

Q: What is the gold-standard method for establishing causation?
A: A randomised controlled experiment, such as an A/B test.

Q: What is Simpson's paradox?
A: A trend that appears in combined data but reverses within every subgroup, usually because of a confounder.

Q: What is reverse causation?
A: When Y actually causes X, rather than X causing Y.

@@ 3 | TOPIC | Correlation Analysis |  | MUST
# Correlation Analysis

## 1. In Simple Words
**Analogy: dancing partners.** Watch two dancers. If one steps forward whenever the other does, they move together strongly (high positive correlation). If one steps back whenever the other steps forward, they mirror each other (negative correlation). If their moves are unrelated, the correlation is near zero.

| Dancers | Correlation |
|---|---|
| Moving in step | r close to +1 |
| Mirroring each other | r close to −1 |
| Dancing independently | r close to 0 |
| Tight, precise steps vs loose and sloppy | Strength of the relationship |

A correlation coefficient is a single number from −1 to +1 measuring how strongly two numerical variables move together. Pearson's r measures **linear** relationships; Spearman's ρ measures **monotonic** ones (consistently up or down, not necessarily in a straight line).

## 2. How It Works
**Pearson correlation:**

r = Σ(xᵢ − x̄)(yᵢ − ȳ) / √[ Σ(xᵢ − x̄)² × Σ(yᵢ − ȳ)² ]

Equivalently, covariance divided by the product of the SDs: r = cov(X, Y) / (s_X · s_Y).

**Spearman correlation:** convert each variable to ranks, then compute Pearson's r on the ranks. Robust to outliers and works for ordinal data.

**Rough interpretation of |r| (context-dependent, not universal rules):**

| |r| | Description |
|---|---|
| 0 – 0.1 | Negligible |
| 0.1 – 0.3 | Weak |
| 0.3 – 0.5 | Moderate |
| 0.5 – 0.7 | Strong |
| 0.7 – 1.0 | Very strong |

**r² (coefficient of determination)** for simple linear relationships: the share of variance in Y explained by a linear fit on X. r = 0.7 → r² = 0.49, about half.

**Testing significance:** the p-value for r tests H₀: true correlation = 0. With small n, even a large r can be chance; with huge n, a tiny r becomes "significant".

**Pearson vs Spearman:**

| | Pearson | Spearman |
|---|---|---|
| Measures | Linear relationship | Monotonic relationship |
| Outliers | Sensitive | Robust |
| Data | Numerical, roughly linear | Numerical or ordinal |

**Always plot first.** Anscombe's quartet is four datasets with identical r ≈ 0.82 but completely different shapes (a line, a curve, one outlier, a vertical cluster). r alone can mislead.

**Correlation matrix:** in BI, a matrix of pairwise correlations across many metrics, often shown as a heatmap, is a quick way to spot relationships worth investigating.

## 3. Worked Example
Eight weeks of ShopLite web data (spend vs revenue, see section intro).

```python
from scipy import stats
import numpy as np

spend   = [200, 250, 300, 350, 400, 450, 500, 550]
revenue = [900, 1050, 1100, 1300, 1250, 1500, 1600, 1580]

r, p = stats.pearsonr(spend, revenue)
rho, p_s = stats.spearmanr(spend, revenue)
print(round(r, 3), f"{p:.1e}")
print(round(rho, 3), f"{p_s:.1e}")
print(round(r**2, 3))
print(np.round(np.corrcoef(spend, revenue), 3))
```

Output:

```text
0.973 4.9e-05
0.952 2.6e-04
0.947
[[1.    0.973]
 [0.973 1.   ]]
```

Reading it:
- r = 0.97: a very strong positive linear relationship; p ≈ 0.00005, so very unlikely to be chance even with 8 points.
- Spearman 0.95 is slightly lower because two pairs of weeks swap order (week 5 revenue dips below week 4; week 8 dips below week 7).
- r² = 0.95: a straight line in spend accounts for about 95% of the week-to-week variation in revenue in this sample.

**But:** ShopLite raised spend steadily over the 8 weeks while also heading into spring. The correlation could partly be a seasonal trend (see *Correlation vs Causation*). A test that randomly varies spend by region or week would show the causal effect.

## 4. Pitfalls
- **Not plotting.** Anscombe's quartet shows identical r for very different patterns. Always look at a scatter plot.
- **Pearson on curved relationships.** A strong U-shape can give r ≈ 0. Plot, and consider Spearman or a transform.
- **Outliers driving r.** One extreme point can create or destroy a correlation. Check with Spearman.
- **Correlating trends over time.** Two growing series correlate strongly by default. Correlate period-to-period changes instead.
- **Reading r as a slope.** r = 0.97 doesn't say how much revenue per unit of spend; that's regression.

## 5. Try It
1. If r = −0.6 between delivery time and repeat purchase rate, describe it in words and give r².

<details><summary>Answer</summary>

A strong negative linear association: longer delivery times go with lower repeat purchase rates. r² = 0.36, so about 36% of the variation is explained linearly. It is not proof that delivery time causes lower repeats.
</details>

## 6. Recall
Q: What range can Pearson's r take?
A: From −1 (perfect negative linear relationship) to +1 (perfect positive), with 0 meaning no linear relationship.

Q: When should you use Spearman instead of Pearson?
A: When the relationship is monotonic but not linear, there are outliers, or the data is ordinal.

Q: What does Anscombe's quartet demonstrate?
A: Datasets with the same correlation can look completely different, so you must plot the data.

Q: Why is correlating two upward-trending time series risky?
A: Shared trends create strong correlation even without a real relationship; correlate changes instead.

@@ 3 | TOPIC | Regression Analysis |  | MUST
# Regression Analysis

## 1. In Simple Words
**Analogy: estimating a taxi fare.** The fare depends on a fixed start fee plus a rate per kilometre, plus extra for waiting time. If you knew those numbers, you could predict any fare. Regression works backwards: from many past trips, it estimates the start fee and the rates.

| Taxi fare | Regression |
|---|---|
| Fare paid | Outcome (dependent variable) y |
| Distance, waiting time | Predictors (independent variables) x₁, x₂ |
| Start fee | Intercept β₀ |
| Rate per km | Coefficient β₁ |
| Random traffic, tips | Error term ε |

Regression analysis models how an outcome depends on one or more predictors. It lets you **explain** (how much does revenue change per unit of spend, holding other things fixed?) and **predict** (what revenue should we expect next week?).

## 2. How It Works
**General model:**

y = β₀ + β₁x₁ + β₂x₂ + ... + βₖxₖ + ε

The fitting method (usually **ordinary least squares**, OLS) chooses the β values that minimise the sum of squared residuals, Σ(yᵢ − ŷᵢ)².

**Workflow:**
1. **Define the question:** explanation or prediction? Which outcome?
2. **Choose predictors** using business knowledge (and include likely confounders).
3. **Explore:** scatter plots, correlations, check for outliers and missing data.
4. **Fit the model.**
5. **Check fit:** R², adjusted R², residual plots, error on held-out data.
6. **Check assumptions** (for inference):
   - Linearity: the relationship is roughly linear in the parameters.
   - Independence of errors (watch time series).
   - Constant variance of errors (homoscedasticity).
   - Errors roughly normal (matters for small-sample p-values and intervals).
   - No severe multicollinearity (predictors not near-duplicates of each other).
7. **Interpret** coefficients in business terms, with confidence intervals.
8. **Validate** on new data before relying on predictions.

**Key outputs:**

| Output | Meaning |
|---|---|
| Coefficient βⱼ | Expected change in y for a 1-unit increase in xⱼ, holding other predictors constant |
| Standard error, p-value | Uncertainty and significance of each coefficient |
| R² | Share of variance in y explained by the model |
| Adjusted R² | R² penalised for the number of predictors |
| Residual | Actual − predicted for each row |
| RMSE / MAE | Typical prediction error, in y's units |

**Types of regression** (see *Linear Regression* and *Beyond Linear Regression*): simple linear, multiple linear, polynomial, logistic (binary outcomes), Poisson (counts), time-series regression.

## 3. Worked Example
ShopLite wants to explain weekly revenue from ad spend **and** whether a promotion ran. Eight weeks:

| Week | Spend | Promo (1 = yes) | Revenue |
|---|---|---|---|
| 1 | 200 | 0 | 900 |
| 2 | 250 | 0 | 1,050 |
| 3 | 300 | 1 | 1,100 |
| 4 | 350 | 1 | 1,300 |
| 5 | 400 | 0 | 1,250 |
| 6 | 450 | 1 | 1,500 |
| 7 | 500 | 0 | 1,600 |
| 8 | 550 | 1 | 1,580 |

```python
import numpy as np

spend   = np.array([200, 250, 300, 350, 400, 450, 500, 550])
promo   = np.array([0, 0, 1, 1, 0, 1, 0, 1])
revenue = np.array([900, 1050, 1100, 1300, 1250, 1500, 1600, 1580])

X = np.column_stack([np.ones(len(spend)), spend, promo])   # intercept, spend, promo
beta, *_ = np.linalg.lstsq(X, revenue, rcond=None)
pred = X @ beta
r2 = 1 - ((revenue - pred) ** 2).sum() / ((revenue - revenue.mean()) ** 2).sum()
print(np.round(beta, 2), round(r2, 3))
```

Output:

```text
[512.4    2.04  17.2 ] 0.948
```

Fitted model: **revenue ≈ 512.4 + 2.04 × spend + 17.2 × promo**.

Interpretation:
- Each extra unit of weekly spend is associated with about 2.04 more revenue, holding promo constant.
- Promotion weeks show about 17 more revenue at the same spend: small and, with 8 weeks, indistinguishable from zero. The promo adds almost nothing beyond spend here (R² rises only from 0.947 in the spend-only model to 0.948).
- These are associations; promo timing wasn't randomised.

## 4. Pitfalls
- **Interpreting coefficients as causal.** Regression controls only for measured predictors. Use experiments for causal claims.
- **Extrapolating.** The model saw spend from 200 to 550; predicting at 5,000 assumes the line continues, which it rarely does (diminishing returns).
- **Overfitting.** Many predictors and few rows fit noise. Use adjusted R² and test on held-out data.
- **Multicollinearity.** Two nearly identical predictors make coefficients unstable. Drop or combine them.
- **Skipping residual checks.** Patterns in residuals reveal a wrong model shape.

## 5. Try It
1. Using the fitted model, predict revenue for a week with spend 420 and a promotion.

<details><summary>Answer</summary>

512.4 + 2.04 × 420 + 17.2 = 512.4 + 856.8 + 17.2 ≈ 1,386.
</details>

## 6. Recall
Q: What does regression analysis do?
A: Models how an outcome depends on one or more predictors, for explanation and prediction.

Q: How do you interpret a coefficient in multiple regression?
A: The expected change in the outcome for a one-unit increase in that predictor, holding the other predictors constant.

Q: What does ordinary least squares minimise?
A: The sum of squared residuals between actual and predicted values.

Q: Why is extrapolating a regression risky?
A: The relationship may not hold outside the range of data the model was fitted on.

@@ 3 | TOPIC | Linear Regression |  | MUST
# Linear Regression

## 1. In Simple Words
**Analogy: a phone plan bill.** Your bill is a fixed monthly fee plus a price per gigabyte. Plot bills against gigabytes used and they fall on a straight line. The fixed fee is where the line starts; the price per gigabyte is how steep it climbs.

| Phone bill | Linear regression |
|---|---|
| Fixed monthly fee | Intercept b₀ |
| Price per GB | Slope b₁ |
| Gigabytes used | Predictor x |
| Bill | Outcome y |
| Small random extras | Residuals |

Simple linear regression fits the straight line ŷ = b₀ + b₁x that best describes how y changes with x, by minimising squared vertical distances from points to the line.

## 2. How It Works
**Least-squares formulas:**

b₁ = Σ(xᵢ − x̄)(yᵢ − ȳ) / Σ(xᵢ − x̄)²
b₀ = ȳ − b₁x̄

Equivalently b₁ = r × (s_y / s_x), linking slope and correlation.

**Goodness of fit:**
- SST = Σ(yᵢ − ȳ)² (total variation)
- SSE = Σ(yᵢ − ŷᵢ)² (unexplained)
- R² = 1 − SSE / SST. In simple regression, R² = r².
- RMSE = √(SSE / n): typical error size (some tools divide by n − 2 for the "residual standard error").

**Inference on the slope:** t = b₁ / SE(b₁) with n − 2 degrees of freedom; a 95% CI is b₁ ± t* × SE(b₁).

**Residual checks:** plot residuals vs fitted values. A random cloud is good. A curve means the relationship isn't linear; a funnel means variance grows with x (consider log transforms).

**Interpretation template:** "Each additional [unit of x] is associated with [b₁] more/less [y], on average, within the observed range of x."

**Tools:** Excel `SLOPE`, `INTERCEPT`, `RSQ` or a chart trendline; Python `statistics.linear_regression`, `scipy.stats.linregress`, `numpy.polyfit`; SQL engines like PostgreSQL have `REGR_SLOPE` and `REGR_INTERCEPT`; SQLite doesn't, but you can compute from sums.

## 3. Worked Example
Spend vs revenue, eight ShopLite weeks. x̄ = 375, ȳ = 1,285.

- Σ(x − x̄)² = 105,000
- Σ(x − x̄)(y − ȳ) = 216,500
- b₁ = 216,500 / 105,000 ≈ **2.062**
- b₀ = 1,285 − 2.062 × 375 ≈ **511.8**

Model: **revenue ≈ 511.8 + 2.06 × spend**. R² ≈ 0.947.

Prediction for spend 600 (just outside the observed range, so treat with care): 511.8 + 2.062 × 600 ≈ **1,749**.

```python
from scipy import stats

spend   = [200, 250, 300, 350, 400, 450, 500, 550]
revenue = [900, 1050, 1100, 1300, 1250, 1500, 1600, 1580]
res = stats.linregress(spend, revenue)
print(round(res.slope, 3), round(res.intercept, 1), round(res.rvalue**2, 3))
print(round(res.stderr, 3), f"{res.pvalue:.1e}")
print(round(res.intercept + res.slope * 600))

t_star = stats.t.ppf(0.975, len(spend) - 2)
print(round(res.slope - t_star * res.stderr, 2), round(res.slope + t_star * res.stderr, 2))
```

Output:

```text
2.062 511.8 0.947
0.2 4.9e-05
1749
1.57 2.55
```

Slope 95% CI: **1.57 to 2.55** revenue per unit of spend. Even at the low end, spend appears to pay back more than 1:1 in revenue (before product costs).

The same slope in SQLite from sums:

```sql
WITH d(x, y) AS (VALUES (200,900),(250,1050),(300,1100),(350,1300),
                        (400,1250),(450,1500),(500,1600),(550,1580))
SELECT (COUNT(*) * SUM(x * y) - SUM(x) * SUM(y)) * 1.0
       / (COUNT(*) * SUM(x * x) - SUM(x) * SUM(x)) AS slope
FROM d;
```

This returns about **2.0619**.

## 4. Pitfalls
- **Fitting a line to a curve.** Plot first and check residuals. Use a transform or polynomial term if curved.
- **Extrapolating far outside the data.** Ad spend has diminishing returns; a straight line overestimates at high spend.
- **Outliers with leverage.** One extreme x can tilt the whole line. Inspect influential points.
- **Swapping x and y.** Regressing spend on revenue gives a different line. Put the outcome on y.
- **Confusing R² with accuracy of each prediction.** High R² can still mean large errors in absolute terms. Report RMSE.

## 5. Try It
1. Model: revenue = 511.8 + 2.062 × spend. If spend rises by 100, how much does predicted revenue change?
2. Points (1, 2), (2, 4), (3, 5). Compute b₁ and b₀.

<details><summary>Answer</summary>

1. +206.2.
2. x̄ = 2, ȳ = 3.667. Σ(x − x̄)(y − ȳ) = (−1)(−1.667) + 0 + (1)(1.333) = 3; Σ(x − x̄)² = 2. b₁ = 1.5; b₀ = 3.667 − 3 = 0.667.
</details>

## 6. Recall
Q: What is the formula for the slope in simple linear regression?
A: b₁ = Σ(x − x̄)(y − ȳ) / Σ(x − x̄)², equivalently r × s_y / s_x.

Q: What does R² measure?
A: The proportion of variance in y explained by the model; in simple regression it equals r².

Q: How do you interpret the slope b₁?
A: The average change in y for each one-unit increase in x, within the observed range.

Q: What should a good residual plot look like?
A: A random cloud around zero with no curve or funnel shape.

@@ 3 | TOPIC | Beyond Linear Regression |  | SHOULD
# Beyond Linear Regression

## 1. In Simple Words
**Analogy: a toolkit beyond the ruler.** A ruler draws straight lines well. For curves you need a flexible curve template; for yes/no questions you need a switch; for counting you need a tally counter. Each regression type is a tool shaped for a different kind of outcome.

| Tool | Regression type |
|---|---|
| Ruler | Simple linear regression |
| Several rulers combined | Multiple linear regression |
| Flexible curve | Polynomial or log-transformed regression |
| On/off switch | Logistic regression (yes/no outcomes) |
| Tally counter | Poisson regression (counts) |
| Decision flowchart | Tree-based models |

When the outcome is binary, a count, or curved in its relationship to predictors, a straight line gives wrong or impossible predictions (like a −20% churn probability). Other models fix that.

## 2. How It Works

| Model | Outcome | Equation idea | BI example |
|---|---|---|---|
| Multiple linear | Numerical | y = β₀ + β₁x₁ + β₂x₂ + ... | Revenue from spend, price, season |
| Polynomial | Numerical, curved | y = β₀ + β₁x + β₂x² | Diminishing returns of ad spend |
| Log transforms | Numerical, multiplicative effects | log(y) = β₀ + β₁·log(x) | Price elasticity: β₁ = % change in units per 1% price change |
| Logistic | Binary (yes/no) | log(p / (1 − p)) = β₀ + β₁x | Probability a customer churns or converts |
| Poisson | Counts | log(E[y]) = β₀ + β₁x | Orders per day, support tickets |
| Regularised (ridge, lasso) | Numerical | Linear with a penalty on large coefficients | Many correlated predictors |
| Tree-based (decision tree, random forest, gradient boosting) | Any | Rules split data into groups | Churn prediction with many features |
| Time-series (ARIMA, exponential smoothing) | Numerical over time | Uses past values and seasonality | Weekly sales forecasting |

**Logistic regression in more detail:**
- Predicts a probability p between 0 and 1 via the logistic (sigmoid) function: p = 1 / (1 + e^−(β₀ + β₁x)).
- Coefficients are in **log-odds**. e^β₁ is an **odds ratio**: the multiplicative change in odds per unit of x.
- Evaluate with accuracy, precision, recall, ROC AUC, not R².

**Choosing a model:**
1. What type is the outcome? (number, yes/no, count)
2. Is the relationship curved? (plot it)
3. Do you need to explain (simple, interpretable models) or just predict well (trees, boosting)?
4. How much data do you have? (complex models need more)

## 3. Worked Example
**(a) Diminishing returns with a polynomial fit.** ShopLite web spend vs revenue over a wider range (fictional):

```python
import numpy as np

spend   = np.array([100, 300, 500, 700, 900, 1100])
revenue = np.array([600, 1300, 1800, 2100, 2250, 2300])

lin  = np.polyfit(spend, revenue, 1)
quad = np.polyfit(spend, revenue, 2)

def r2(coefs):
    pred = np.polyval(coefs, spend)
    return 1 - ((revenue - pred) ** 2).sum() / ((revenue - revenue.mean()) ** 2).sum()

print(round(r2(lin), 3), round(r2(quad), 3))
print(np.round(quad, 5))
print(round(np.polyval(quad, 1300)), round(np.polyval(lin, 1300)))
```

Output:

```text
0.882 0.999
[-2.0800000e-03  4.1553600e+00  2.2129464e+02]
2115 2890
```

The quadratic (R² 0.999) captures the flattening curve; the straight line (R² 0.882) would predict 2,890 at spend 1,300, while the curve predicts about 2,115 (revenue starting to fall, a sign the quadratic should not be pushed far beyond the data either).

**(b) Logistic regression for churn.** Suppose a fitted model on ShopLite customers gives:

log-odds(churn) = −2.0 + 0.03 × days_since_last_order

For a customer 60 days since last order: log-odds = −2.0 + 1.8 = −0.2 → p = 1 / (1 + e^0.2) ≈ **0.45**.
For 120 days: log-odds = 1.6 → p ≈ **0.83**.
Odds ratio per extra 30 days: e^(0.03 × 30) = e^0.9 ≈ **2.46**: each additional month without ordering multiplies the odds of churning by about 2.5.

```python
import math
for days in (60, 120):
    z = -2.0 + 0.03 * days
    print(days, round(1 / (1 + math.exp(-z)), 2))
print(round(math.exp(0.03 * 30), 2))
```

Output:

```text
60 0.45
120 0.83
2.46
```

## 4. Pitfalls
- **Linear regression on a yes/no outcome.** It can predict probabilities below 0 or above 1. Use logistic regression.
- **Reading logistic coefficients as probability changes.** They are log-odds; convert to odds ratios or probabilities.
- **High-degree polynomials.** They fit noise and explode outside the data. Stay low-degree and validate.
- **Black-box models without explanation.** Stakeholders need to trust predictions. Use feature importance or simpler models where explanation matters.
- **Judging classifiers by accuracy alone.** If 5% churn, a model saying "nobody churns" is 95% accurate. Use precision and recall.

## 5. Try It
1. Which model fits each? (a) predicting whether an order will be returned, (b) daily count of support tickets, (c) weekly revenue from spend, price and holiday flag.
2. With the churn model, what's the probability at 0 days?

<details><summary>Answer</summary>

1. (a) logistic regression (or a tree classifier), (b) Poisson regression, (c) multiple linear regression.
2. log-odds = −2 → p = 1 / (1 + e²) ≈ 0.12.
</details>

## 6. Recall
Q: Which regression model suits a binary outcome?
A: Logistic regression, which predicts a probability between 0 and 1.

Q: What is an odds ratio in logistic regression?
A: e raised to a coefficient: the multiplicative change in the odds of the outcome per one-unit increase in the predictor.

Q: How can you model diminishing returns with regression?
A: Add a squared term (polynomial) or use a log transform of the predictor.

Q: Which model suits count outcomes like orders per day?
A: Poisson regression.

Q: Why is accuracy a poor metric for rare-event classifiers?
A: Predicting the majority class gives high accuracy while missing every rare event; use precision and recall.
