@@ 1 | MODULE | Phase 5 — Visualization & BI Tools | Present data clearly with the right tools | 
# Phase 5: Visualization & BI Tools

Analysis only creates value when someone understands it and acts. This phase is about getting from a clean ShopLite table to a chart or dashboard that a manager reads correctly in ten seconds.

It moves from ideas to tools:

1. **Visualization Fundamentals**: which chart answers which question, and how to build the six workhorse charts (bar, line, histogram, scatter, heatmap, map).
2. **Visualization Best Practices**: colour, accessibility, layout, the tricks that make charts mislead, and designing for phones.
3. **BI Platforms**: Excel, Power BI, Tableau, Qlik and Looker. Learn one of Power BI or Tableau deeply; know what the others are for.
4. **Programming Languages**: Python and R for analysis and charts that BI tools can't do easily.
5. **Cloud Computing**: where modern BI data lives, from cloud basics to data warehouses and the three big providers.

Code examples use pandas and matplotlib; tool examples give real DAX (Power BI) and calculated-field syntax (Tableau). Menu names in BI tools change often, so check them against your installed version.

@@ 2 | MODULE | Visualization Fundamentals | Choosing the right chart | MUST
# Visualization Fundamentals

A chart is a translation: numbers into shapes that the eye compares quickly. Pick the wrong shape and the reader works hard or reaches the wrong conclusion. Think of it like choosing a vehicle: a bike, a van and a bus all move things, but you pick based on what you carry.

This section starts with **Chart Categories**, a map from the question you're answering (compare, trend, distribution, relationship, composition, location) to suitable charts. Then each workhorse chart gets its own topic:

- **Barplot** for comparing categories.
- **Lineplot** for change over time.
- **Histogram** for the shape of one numeric variable.
- **Scatterplot** for the relationship between two numeric variables.
- **Heatmap** for a value across two categorical dimensions.
- **Map** for geographic patterns.

Each topic covers when to use the chart, how to build it well, a matplotlib example on ShopLite data, and the common mistakes.

@@ 3 | TOPIC | Chart Categories |  | MUST
# Chart Categories

## 1. In Simple Words
**Analogy: a toolbox.** A hammer, a screwdriver and a saw are all good tools, but each is right for one job. You don't ask "which tool is best?"; you ask "what am I trying to do?" Charts work the same way: start from the question, then pick the chart.

| Toolbox | Charts |
|---|---|
| The job (fix a shelf, cut a plank) | The question (compare, show trend, show spread) |
| Tool families (cutting, fastening) | Chart categories |
| A specific tool | A specific chart (bar, line, histogram) |

Chart categories group charts by the question they answer. If you can name the question, the category narrows the choice to two or three charts.

## 2. How It Works
| Category | Question | Good charts | ShopLite example |
|---|---|---|---|
| Comparison | Which is bigger? How do items rank? | Bar (vertical or horizontal), dot plot, bullet chart | Revenue by product category |
| Trend (change over time) | How did it move? | Line, area, column for few periods | Monthly revenue 2024–2025 |
| Distribution | How are values spread? Where is the typical value? | Histogram, box plot, density, violin | Spread of order values |
| Relationship | Do two measures move together? | Scatter, bubble, connected scatter | Daily marketing spend vs orders |
| Composition (part-to-whole) | What share does each part have? | Stacked bar, 100% bar, treemap, pie (2–3 parts only), waterfall | Revenue share by channel |
| Geographic | Where does it happen? | Choropleth, symbol (bubble) map | Customers by country |
| Matrix / two dimensions | How does a value vary across two categories? | Heatmap, highlight table | Orders by weekday and hour |
| Single number | Are we on track? | KPI card, big number with comparison, sparkline | This month's revenue vs target |

**How the eye ranks visual encodings.** Research going back to Cleveland and McGill (1984) found people judge some encodings far more accurately than others. Roughly from most to least accurate:

1. Position on a common scale (bar ends, dots on one axis)
2. Position on separate, aligned scales (small multiples)
3. Length
4. Angle and slope
5. Area
6. Colour intensity and hue

That is why bar charts beat pies for comparisons (length vs angle) and why bubble sizes are hard to compare precisely.

**A quick decision path:**

1. Is it one number? Use a KPI card with a comparison (vs target or last period).
2. Is there a time axis? Use a line (or columns for a few periods).
3. Comparing categories? Use bars, sorted.
4. Showing parts of a whole? Use a stacked or 100% bar; a pie only for 2–3 slices.
5. Two numeric measures? Use a scatter.
6. Spread of one measure? Use a histogram or box plot.
7. Location matters for the decision? Use a map; otherwise a sorted bar by region is often clearer.

## 3. Worked Example
A ShopLite manager asks five questions. Matching them to charts:

| Question | Category | Chart | Why |
|---|---|---|---|
| "Which category sells the most?" | Comparison | Horizontal bar, sorted descending | Long category names fit; length is easy to compare |
| "Is revenue growing?" | Trend | Line by month, with last year as a lighter line | Time is continuous; slope shows growth |
| "Are most orders small?" | Distribution | Histogram of `total_amount` | Shows skew and the typical range |
| "Does more ad spend bring more orders?" | Relationship | Scatter of daily spend vs orders | Each dot is a day; pattern shows correlation |
| "How big is the app channel now?" | Composition | 100% stacked bar per quarter | Share over a few periods is comparable on a common baseline |

A pie for the category question would fail: with eight categories, slices of 14% and 12% look the same. The sorted bar makes the ranking obvious.

## 4. Pitfalls
- **Picking a chart because it looks impressive.** 3D charts, radar charts and gauges are rarely the clearest choice. Start from the question.
- **Pies with many slices.** Angles are hard to compare. Use a sorted bar beyond 2–3 parts.
- **Line charts for categories.** A line implies continuity; connecting "Kitchen" to "Bath" makes no sense. Use bars.
- **One chart answering three questions.** Split into several simple charts.
- **Using a map when location is irrelevant.** If the decision doesn't depend on geography, a sorted bar by country compares better.

## 5. Try It
Pick a category and chart for each:
1. "How did weekly orders change during the Black Friday campaign?"
2. "What share of revenue comes from returning customers vs new ones this quarter?"
3. "Do products with higher cost have higher return rates?"

<details><summary>Answer</summary>

1. Trend: a line chart by week with the campaign period shaded.
2. Composition: a single 100% bar or two big numbers with percentages (a pie with two slices is also acceptable).
3. Relationship: a scatter plot of cost vs return rate, one dot per product.
</details>

## 6. Recall
Q: What should decide your chart type?
A: The question being answered, such as comparison, trend, distribution, relationship, composition or location.

Q: Which visual encoding do people judge most accurately?
A: Position along a common scale, which is why bars and dot plots compare well.

Q: When is a pie chart acceptable?
A: For part-to-whole with only two or three slices, when exact comparison isn't needed.

Q: Which chart shows the relationship between two numeric measures?
A: A scatter plot, one dot per observation.

@@ 3 | TOPIC | Barplot |  | MUST
# Barplot

## 1. In Simple Words
**Analogy: children lined up against a height chart on a wall.** Everyone stands on the same floor, so you see instantly who is tallest. If one child stood on a box, the comparison would be ruined.

| Height chart | Bar chart |
|---|---|
| The floor | The zero baseline |
| Each child | One bar per category |
| Height | The value |
| Lining up tallest to shortest | Sorting bars |

A bar chart shows one value per category as the length of a bar from a common baseline. It is the default chart for comparing categories because length from a shared baseline is easy to judge.

## 2. How It Works
**Variants:**

| Variant | Use |
|---|---|
| Vertical (column) | Few categories, short labels, or time periods |
| Horizontal | Many categories or long labels (product names) |
| Grouped (clustered) | Compare a few sub-groups within each category (web vs app per category) |
| Stacked | Total plus composition; only the bottom segment is easy to compare |
| 100% stacked | Shares across categories |
| Diverging | Positive vs negative values (profit/loss, survey agree/disagree) |

**Rules that make bars work:**

1. **Start at zero.** Bar length is the encoding; a cut axis exaggerates differences (see *Misleading charts*).
2. **Sort by value** unless the categories have a natural order (sizes S/M/L, months, age bands).
3. **Horizontal for long labels**, so text stays readable without rotation.
4. **One colour** for all bars; use a second, stronger colour only to highlight the bar you're talking about.
5. **Label directly** with values at the end of bars when precision matters, and drop the gridlines if you do.
6. **Limit groups.** Grouped bars with more than 3–4 sub-groups become a picket fence; use small multiples instead.
7. **Keep bars wider than gaps** so the eye reads them as shapes.

## 3. Worked Example
Revenue by product category for ShopLite, as a sorted horizontal bar with one highlighted category.

```python
import pandas as pd
import matplotlib.pyplot as plt

items = pd.DataFrame({
    "product_id": [1, 2, 3, 4, 5, 6, 1, 3],
    "qty":        [2, 1, 4, 1, 3, 2, 1, 2],
    "unit_price": [25.0, 120.0, 8.0, 60.0, 15.0, 40.0, 25.0, 8.0],
})
products = pd.DataFrame({
    "product_id": [1, 2, 3, 4, 5, 6],
    "category": ["Kitchen", "Furniture", "Kitchen", "Bedding", "Bath", "Bedding"],
})

df = items.merge(products, on="product_id")
df["revenue"] = df["qty"] * df["unit_price"]
by_cat = df.groupby("category")["revenue"].sum().sort_values()
print(by_cat.to_string())

colors = ["#257de0" if c == "Bedding" else "#b5b5b5" for c in by_cat.index]
fig, ax = plt.subplots(figsize=(6, 3))
bars = ax.barh(by_cat.index, by_cat.values, color=colors)
ax.bar_label(bars, fmt="$%.0f", padding=3)
ax.set_title("Bedding is ShopLite's top category")
ax.spines[["top", "right", "bottom"]].set_visible(False)
ax.set_xticks([])
fig.tight_layout()
fig.savefig("revenue_by_category.png", dpi=150)
print("saved")
```

Output:

```text
category
Bath          45.0
Furniture    120.0
Kitchen      123.0
Bedding      140.0
saved
```

`sort_values()` puts the smallest first, and `barh` draws the first item at the bottom, so the largest ends up on top. The title states the finding, the value labels replace the x-axis, and grey bars push attention to the highlighted one. Bedding (140) leads Kitchen (123) by about 14%; the value labels let readers judge the gap exactly instead of guessing from bar lengths.

## 4. Pitfalls
- **Non-zero baseline.** Starting the axis at 100 makes 120 look several times bigger than 105. Bars always start at zero; use a dot plot if you must zoom.
- **Alphabetical order.** It hides the ranking. Sort by value unless order is natural.
- **Rainbow colours.** Different colours per bar suggest the categories differ in some other way. Use one colour plus a highlight.
- **Stacked bars for comparing middle segments.** Only the bottom segment shares a baseline. Use grouped bars or small multiples for that.
- **Too many bars.** Thirty categories become noise. Show the top 10 and group the rest as "Other".

## 5. Try It
1. Modify the example to show revenue by category split by channel (web and app). Which variant would you use, and why?
2. A colleague shows a bar chart where the y-axis starts at 90 and two bars are 95 and 100. What do readers wrongly conclude?

<details><summary>Answer</summary>

1. A grouped horizontal bar (two bars per category) to compare channels within each category, or a 100% stacked bar if the question is about channel share. In pandas: `df.pivot_table(index="category", columns="channel", values="revenue", aggfunc="sum").plot.barh()`.
2. The 100 bar looks twice as tall as the 95 bar (10 units above the axis versus 5), but the real difference is about 5%.
</details>

## 6. Recall
Q: Why must a bar chart start at zero?
A: Because bar length encodes the value; a truncated axis exaggerates differences.

Q: When should you use horizontal bars?
A: When there are many categories or long labels, so the text stays readable.

Q: How should bars be ordered?
A: By value, unless the categories have a natural order such as months or sizes.

Q: What is the weakness of stacked bars?
A: Only the bottom segment shares a baseline, so the middle segments are hard to compare.

@@ 3 | TOPIC | Lineplot |  | MUST
# Lineplot

## 1. In Simple Words
**Analogy: a heart monitor in a hospital.** The line moves left to right with time; you read the overall rhythm, notice a sudden spike, and compare now with a minute ago, all without reading individual numbers.

| Heart monitor | Line chart |
|---|---|
| Time moving left to right | The x-axis (dates) |
| The height of the trace | The measured value |
| The rhythm | Trend and seasonality |
| A sudden spike | An anomaly worth investigating |

A line chart connects values in time order, so the eye reads direction, speed of change and patterns. It is the default for anything measured repeatedly over time.

## 2. How It Works
**When to use:** continuous time (days, weeks, months) and many points. For 3–5 periods, columns can work as well.

**Building a good line chart:**

1. **Time on the x-axis**, oldest to newest, with evenly spaced periods. Missing periods should show as gaps or zeros, not be silently skipped.
2. **Pick the right grain.** Daily data is noisy; weekly or monthly smooths it. A 7-day rolling average is a good middle ground for daily metrics.
3. **Limit series.** Up to about 4–5 lines. Beyond that use small multiples or highlight one line and grey out the rest.
4. **Label lines directly** at their right end instead of a legend, when space allows.
5. **The y-axis doesn't have to start at zero** (unlike bars), because a line encodes change in position, not length. But don't zoom so far that noise looks dramatic, and say so if the axis is cut.
6. **Add context**: a target line, last year as a lighter line, shaded campaign periods, annotations for known events.
7. **Avoid dual y-axes.** Two scales on one chart let you make any two lines appear to "move together". Use two aligned charts or index both series to 100 at the start.

**Year-over-year comparison:** plot months on the x-axis (Jan–Dec) and one line per year, rather than one long line, so seasonality lines up.

**Area charts** are line charts with the area filled. Use them for a single series or a cumulative total; stacked areas make upper layers hard to read.

## 3. Worked Example
Monthly ShopLite revenue for two channels, with direct labels.

```python
import pandas as pd
import matplotlib.pyplot as plt

orders = pd.DataFrame({
    "order_date": pd.to_datetime(["2025-01-10", "2025-01-22", "2025-02-05", "2025-02-18",
                                  "2025-03-03", "2025-03-25", "2025-04-08", "2025-04-19"]),
    "channel": ["web", "app", "web", "app", "web", "app", "web", "app"],
    "total_amount": [1200.0, 300.0, 1150.0, 420.0, 1100.0, 610.0, 1180.0, 790.0],
})

monthly = (orders.assign(month=orders["order_date"].dt.to_period("M").dt.to_timestamp())
                 .pivot_table(index="month", columns="channel", values="total_amount", aggfunc="sum"))
print(monthly.to_string())

growth = (monthly.iloc[-1] / monthly.iloc[0] - 1).round(2)
print(growth.to_string())

fig, ax = plt.subplots(figsize=(6, 3))
for ch, color in [("web", "#b5b5b5"), ("app", "#257de0")]:
    ax.plot(monthly.index, monthly[ch], color=color, linewidth=2)
    ax.annotate(ch, (monthly.index[-1], monthly[ch].iloc[-1]), xytext=(5, 0),
                textcoords="offset points", va="center", color=color)
ax.set_ylim(0, 1400)
ax.set_title("App revenue grew 163% from January to April")
ax.spines[["top", "right"]].set_visible(False)
fig.tight_layout()
fig.savefig("monthly_revenue.png", dpi=150)
print("saved")
```

Output:

```text
channel       app     web
month                    
2025-01-01  300.0  1200.0
2025-02-01  420.0  1150.0
2025-03-01  610.0  1100.0
2025-04-01  790.0  1180.0
channel
app    1.63
web   -0.02
saved
```

The app line is the story, so it gets the colour; web is context in grey. The title states the finding with a number that the printed `growth` confirms (790 / 300 − 1 = 1.63).

## 4. Pitfalls
- **Lines for categories.** Joining "Kitchen" to "Bath" implies a sequence that doesn't exist. Use bars.
- **Spaghetti charts.** Ten coloured lines are unreadable. Highlight one or two, grey the rest, or use small multiples.
- **Hidden gaps.** If April has no data and the line jumps straight from March to May, readers assume a smooth change. Show the gap.
- **Dual axes.** They suggest correlations that depend only on how each axis was scaled. Use separate panels or an index.
- **Partial last period.** Plotting the current month to date makes it look like a crash. Mark it as incomplete or leave it out.

## 5. Try It
1. ShopLite's daily orders jump around between 40 and 90. How would you make the trend visible without losing the daily data?
2. Write the pandas line that indexes both monthly series to 100 in January.

<details><summary>Answer</summary>

1. Plot the daily values as a thin light line and overlay a 7-day rolling average (`s.rolling(7).mean()`) as a thicker line.
2. `indexed = monthly / monthly.iloc[0] * 100`
</details>

## 6. Recall
Q: When is a line chart the right choice?
A: When showing how a measure changes over continuous time with many points.

Q: Must a line chart's y-axis start at zero?
A: No, because lines encode position and slope rather than length, but don't zoom so far that noise looks dramatic.

Q: What is a better alternative to a dual-axis chart?
A: Two aligned charts, or both series indexed to 100 at the start date.

Q: How do you handle a partial current month on a trend line?
A: Mark it as incomplete or exclude it, so it doesn't look like a drop.

@@ 3 | TOPIC | Histogram |  | MUST
# Histogram

## 1. In Simple Words
**Analogy: sorting coins into jars by size.** You have jars labelled 1p–5p, 10p–20p, 50p–£1, and you drop each coin in its jar. Afterwards the jar heights tell you which kinds of coin you have most of, without looking at a single coin.

| Coin jars | Histogram |
|---|---|
| Jars with size ranges | Bins (intervals of values) |
| Number of coins in a jar | Bar height (count or frequency) |
| Jar heights side by side | The shape of the distribution |
| Choosing jar ranges | Choosing bin width |

A histogram shows how values of **one numeric variable** are spread: where most values fall, how wide the spread is, whether it is skewed and whether there are gaps or outliers.

## 2. How It Works
**Steps:**

1. Choose a **bin width** (or number of bins).
2. Count how many values fall in each bin.
3. Draw adjacent bars with **no gaps** (the x-axis is continuous, unlike a bar chart).

**Histogram vs bar chart:**

| | Histogram | Bar chart |
|---|---|---|
| x-axis | Numeric ranges (continuous) | Categories |
| Gaps between bars | No | Yes |
| Order of bars | Fixed by value | Free (usually sorted) |
| Shows | Distribution of one variable | Value per category |

**Choosing bins.** Too few bins hide the shape; too many make random noise look like a pattern. Start with a rule (matplotlib and numpy offer `bins="auto"`, which picks between the Sturges and Freedman–Diaconis rules) then try a few widths. Prefer round, explainable widths for business audiences ("$10 bands").

**Reading shapes** (see Phase 2 *Skewness*):

| Shape | Meaning | ShopLite example |
|---|---|---|
| Symmetric, bell-like | Mean ≈ median | Delivery time in days for one warehouse |
| Right-skewed (long tail to the right) | Mean > median | Order values: many small, a few large |
| Bimodal (two peaks) | Two groups mixed | Consumer and business orders together |
| Spike at one value | Default or placeholder | Many orders exactly $0 (test orders?) |

**Related charts:** a **box plot** summarises the same distribution in five numbers and compares many groups side by side; a **density plot** is a smoothed histogram; a **cumulative** histogram answers "what share of orders is under $X?".

## 3. Worked Example
The distribution of ShopLite order values.

```python
import numpy as np
import matplotlib.pyplot as plt

amounts = np.array([12, 18, 22, 25, 27, 30, 31, 33, 35, 38, 40, 42, 45,
                    48, 52, 55, 60, 68, 75, 90, 110, 145, 210])

counts, edges = np.histogram(amounts, bins=range(0, 250, 25))
for lo, hi, c in zip(edges[:-1], edges[1:], counts):
    print(f"{lo:>3}-{hi:<3} {'#' * c} {c}")
print("mean", round(amounts.mean(), 1), "median", np.median(amounts))

fig, ax = plt.subplots(figsize=(6, 3))
ax.hist(amounts, bins=range(0, 250, 25), color="#257de0", edgecolor="white")
ax.axvline(np.median(amounts), color="#191919", linestyle="--", linewidth=1)
ax.set_xlabel("Order value ($)")
ax.set_ylabel("Orders")
ax.set_title("Most orders are under $75; a few large ones stretch the tail")
fig.tight_layout()
fig.savefig("order_value_hist.png", dpi=150)
```

Output:

```text
  0-25  ### 3
 25-50  ########### 11
 50-75  #### 4
 75-100 ## 2
100-125 # 1
125-150 # 1
150-175  0
175-200  0
200-225 # 1
mean 57.0 median 42.0
```

Most orders sit between $25 and $50, and the tail runs to $210. The mean (57.0) is pulled above the median (42.0), which is why the median line is drawn on the chart.

## 4. Pitfalls
- **Gaps between bars.** They make a histogram look like a category bar chart. Bins touch.
- **One bin width and done.** A shape can appear or vanish with bin width. Try at least three before you describe the shape.
- **Comparing groups by overlapping histograms.** Overlaps become muddy. Use small multiples with the same axes, or box plots.
- **Unequal bin widths with raw counts.** A wider bin collects more values just by being wider. Keep widths equal, or plot density.
- **Ignoring the tail.** Cutting the x-axis at $100 hides the large orders that matter for revenue. Show them or note how many were cut.

## 5. Try It
1. Using the `amounts` array, what share of orders is under $50? Which chart type would answer that directly?
2. A histogram of ShopLite delivery times shows two peaks, at 2 days and at 6 days. What would you check?

<details><summary>Answer</summary>

1. 14 of 23 orders, about 61% (`(amounts < 50).mean()`). A cumulative histogram or an ECDF plot answers it directly.
2. Split by warehouse, shipping method or country. Two peaks usually mean two groups mixed together, such as standard vs express shipping.
</details>

## 6. Recall
Q: What does a histogram show?
A: The distribution of one numeric variable: how many values fall into each range (bin).

Q: Why are there no gaps between histogram bars?
A: The x-axis is a continuous numeric scale, and the bins are adjacent intervals.

Q: What does a right-skewed histogram imply about mean and median?
A: The mean is greater than the median because a long tail of large values pulls it up.

Q: What might two peaks in a histogram indicate?
A: Two different groups mixed in the data, such as consumer and business orders.

@@ 3 | TOPIC | Scatterplot |  | MUST
# Scatterplot

## 1. In Simple Words
**Analogy: pins on a corkboard showing each student's study hours (left to right) and exam score (bottom to top).** If the pins drift upward to the right, more study goes with higher scores. A pin far from the cloud is a student worth asking about.

| Corkboard | Scatter plot |
|---|---|
| One pin per student | One dot per observation |
| Left–right position | x variable |
| Up–down position | y variable |
| Overall drift of pins | Correlation / relationship |
| Lone pin | Outlier |

A scatter plot places each observation at the intersection of two numeric values. It shows whether, how strongly and in what shape two measures are related.

## 2. How It Works
**Reading a scatter:**

| Pattern | Meaning |
|---|---|
| Dots rise left to right | Positive relationship |
| Dots fall left to right | Negative relationship |
| Tight band | Strong relationship |
| Wide cloud | Weak relationship |
| Curve that flattens | Diminishing returns (common for ad spend) |
| Separate clusters | Different groups; colour by group |
| Isolated points | Outliers to investigate |

**Building a good scatter:**

1. Put the **driver** (what you control or what comes first) on x and the **outcome** on y.
2. Use **small, semi-transparent markers** (`alpha`) when there are many points, so dense areas show up.
3. Add a **trend line** (linear fit or smoothed curve) only as a guide; report the correlation coefficient *r* alongside.
4. **Colour by a category** (up to 3–4) to reveal groups; **size** by a third measure makes a bubble chart, but sizes are hard to compare.
5. Use a **log scale** when values span orders of magnitude (customer revenue from $10 to $10,000).
6. Label only the interesting points.

**Correlation is not causation.** A scatter of ice-cream sales and sunburn cases rises nicely; heat drives both. See Phase 2 *Correlation vs Causation*.

## 3. Worked Example
Does daily marketing spend relate to daily orders at ShopLite?

```python
import numpy as np
import pandas as pd
import matplotlib.pyplot as plt

daily = pd.DataFrame({
    "spend":  [100, 150, 200, 250, 300, 350, 400, 450, 500, 550],
    "orders": [ 42,  50,  61,  66,  74,  77,  82,  84,  85,  87],
})

r = daily["spend"].corr(daily["orders"])
slope, intercept = np.polyfit(daily["spend"], daily["orders"], 1)
print(f"r = {r:.2f}")
print(f"linear fit: orders = {intercept:.1f} + {slope:.3f} x spend")
print("orders per extra $100, first half:",
      round((daily.orders[4] - daily.orders[0]) / 2, 1),
      "second half:", round((daily.orders[9] - daily.orders[5]) / 2, 1))

fig, ax = plt.subplots(figsize=(5, 3.5))
ax.scatter(daily["spend"], daily["orders"], s=40, color="#257de0", alpha=0.8)
xs = np.array([100, 550])
ax.plot(xs, intercept + slope * xs, color="#9c9c9c", linewidth=1, linestyle="--")
ax.set_xlabel("Daily marketing spend ($)")
ax.set_ylabel("Orders")
ax.set_title("More spend, more orders, but each extra $ adds less")
fig.tight_layout()
fig.savefig("spend_vs_orders.png", dpi=150)
```

Output:

```text
r = 0.96
linear fit: orders = 38.7 + 0.099 x spend
orders per extra $100, first half: 16.0 second half: 5.0
```

The correlation is strong (r = 0.96), but the dots bend: the first $200 of extra spend added 32 orders, the last $200 only 10. A straight line would overstate the return on more spend. This is diminishing returns, and it matters for budget decisions (see *Marketing Campaigns*).

## 4. Pitfalls
- **Reading causation into a pattern.** Spend may rise on days that were busy anyway (weekends, holidays). Test with experiments (see *A/B Testing*).
- **Overplotting.** Thousands of solid dots form a blob. Use transparency, smaller markers, or a 2D density/hexbin plot.
- **Trusting r alone.** Very different shapes (curves, clusters, one outlier) can give the same r. Always look at the plot.
- **Linear trend on curved data.** It misstates the effect at the ends. Try a log x-axis or a curved fit.
- **Mixing groups.** A positive overall trend can reverse inside each group (Simpson's paradox). Colour by segment and check.

## 5. Try It
1. Plot ShopLite customers with x = number of orders and y = total revenue. What pattern do you expect, and what would points far above the cloud mean?
2. If the spend-vs-orders scatter showed r = 0.05, would you conclude marketing has no effect?

<details><summary>Answer</summary>

1. A positive pattern: more orders, more revenue. Points far above the cloud are customers with few but very large orders (possibly business buyers), worth segmenting.
2. No. r measures only linear association, and a weak r can hide a delayed effect (spend today, orders next week), a curve, or confounding. Check lags, the shape, and run an experiment.
</details>

## 6. Recall
Q: What does a scatter plot show?
A: The relationship between two numeric variables, one dot per observation.

Q: Which variable usually goes on the x-axis?
A: The driver or explanatory variable; the outcome goes on the y-axis.

Q: How do you deal with overplotting?
A: Use transparency, smaller markers, sampling, or a hexbin or density plot.

Q: Why should you not rely on the correlation coefficient alone?
A: Very different shapes, including curves and outlier-driven patterns, can produce the same r.

@@ 3 | TOPIC | Heatmap |  | MUST
# Heatmap

## 1. In Simple Words
**Analogy: a weather map of temperatures painted on a grid.** You don't read every number; dark red patches tell you where it is hot, pale ones where it is mild. Your eye finds the hot spots in a second.

| Weather grid | Heatmap |
|---|---|
| Rows and columns of the grid | Two categorical dimensions (weekday × hour) |
| Temperature in each square | The value in each cell |
| Colour scale from pale to dark | Sequential colour scale |
| Hot spots | Peaks in the data |

A heatmap is a table where each cell is coloured by its value. It shows patterns across two dimensions at once, such as when customers order or how cohorts retain.

## 2. How It Works
**Typical BI uses:**

| Heatmap | Rows | Columns | Value |
|---|---|---|---|
| Activity pattern | Weekday | Hour | Orders |
| Cohort retention | Signup month | Months since signup | % still active |
| Correlation matrix | Variable | Variable | r from −1 to 1 |
| Highlight table | Region | Product category | Revenue (with numbers printed) |

**Building a good heatmap:**

1. **Choose the scale type by the data:**
   - *Sequential* (one hue, light to dark) for values from low to high, such as counts or revenue.
   - *Diverging* (two hues with a neutral middle) for values with a meaningful centre, such as correlation (0) or change vs target (0%).
2. **Order rows and columns meaningfully**: time in order, categories sorted by total, or clustered so similar rows sit together.
3. **Show the numbers** in cells when the grid is small (a "highlight table"); readers can't decode exact values from colour.
4. **Include a legend** (colour bar) with clear units.
5. **Watch out for scale domination:** one extreme cell washes out the rest. Cap the scale or use a log scale, and say so.
6. **Normalise** when rows have very different sizes (show % of row total instead of raw counts).

## 3. Worked Example
When do ShopLite customers order? Orders by weekday and time block.

```python
import pandas as pd
import matplotlib.pyplot as plt

orders = pd.DataFrame({
    "order_ts": pd.to_datetime([
        "2025-06-02 09:15", "2025-06-02 20:30", "2025-06-03 21:05", "2025-06-04 12:40",
        "2025-06-05 20:10", "2025-06-06 19:45", "2025-06-07 10:20", "2025-06-07 11:05",
        "2025-06-08 10:50", "2025-06-08 20:55", "2025-06-08 21:30", "2025-06-01 11:15",
    ])
})
orders["weekday"] = orders["order_ts"].dt.day_name().str[:3]
orders["block"] = pd.cut(orders["order_ts"].dt.hour, bins=[0, 12, 18, 24], right=False,
                         labels=["morning", "afternoon", "evening"])

days = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"]
grid = (pd.crosstab(orders["weekday"], orders["block"])
          .reindex(index=days, fill_value=0))
print(grid.to_string())

fig, ax = plt.subplots(figsize=(4, 4))
im = ax.imshow(grid.values, cmap="Blues")
ax.set_xticks(range(grid.shape[1]), grid.columns)
ax.set_yticks(range(grid.shape[0]), grid.index)
for i in range(grid.shape[0]):
    for j in range(grid.shape[1]):
        ax.text(j, i, grid.values[i, j], ha="center", va="center")
fig.colorbar(im, ax=ax, label="Orders")
ax.set_title("Weekday evenings and weekend mornings")
fig.tight_layout()
fig.savefig("order_heatmap.png", dpi=150)
```

Output:

```text
block    morning  afternoon  evening
weekday                             
Mon            1          0        1
Tue            0          0        1
Wed            0          1        0
Thu            0          0        1
Fri            0          0        1
Sat            2          0        0
Sun            2          0        2
```

Even on twelve orders a pattern appears: weekday orders mostly come in the evening, weekend orders in the morning. With a year of data this tells the marketing team when to send emails. `reindex` keeps the weekdays in calendar order instead of alphabetical, and the printed numbers make exact values readable.

## 4. Pitfalls
- **Rainbow colour scales** (jet). They create false boundaries and fail for colour-blind readers. Use a single-hue sequential scale or a proper diverging one.
- **Diverging scale for one-directional data.** A neutral middle implies a meaningful centre; order counts don't have one.
- **Alphabetical weekday order.** "Fri, Mon, Sat..." destroys the pattern. Use natural order.
- **Too many cells with numbers.** A 50×50 grid of numbers is noise. Print numbers only on small grids.
- **Raw counts across uneven groups.** A big cohort looks "hot" just because it's big. Normalise to rates.

## 5. Try It
1. Which colour scale would you use for a correlation matrix of ShopLite metrics, and what colour should r = 0 have?
2. How would you change the example to show the share of each day's orders in each block?

<details><summary>Answer</summary>

1. A diverging scale (for example blue for negative, red/orange for positive) with a neutral light grey or white at 0, and the scale fixed from −1 to 1.
2. `pd.crosstab(orders["weekday"], orders["block"], normalize="index")`, which divides each row by its total. Use `.reindex(days)` to keep the order (rows without orders become NaN).
</details>

## 6. Recall
Q: What is a heatmap?
A: A grid where each cell's colour shows the value for one combination of two dimensions.

Q: When do you use a diverging colour scale?
A: When values have a meaningful midpoint, such as zero correlation or 0% change.

Q: Why print numbers in cells of a small heatmap?
A: Readers can't decode exact values from colour, so numbers add precision.

Q: Name two common BI heatmaps.
A: Weekday-by-hour activity patterns and cohort retention tables.

@@ 3 | TOPIC | Map |  | SHOULD
# Map

## 1. In Simple Words
**Analogy: a pin board in a sales office with coloured pins for each customer.** It quickly shows where business clusters and where the gaps are. But a city with many pins might just be a big city; you need to compare against how many people live there.

| Sales pin board | Map visual |
|---|---|
| Pins | Symbols or points |
| Shading whole regions | Choropleth |
| Big city with many pins | Population effect: raw counts follow population |
| Comparing pins per million people | Normalising to a rate |

A map shows data by location. It earns its place when location itself matters for the decision: where to open a warehouse, which regions a campaign should target, where deliveries are slow.

## 2. How It Works
**Main map types:**

| Type | How | Best for | Watch out |
|---|---|---|---|
| Choropleth (filled map) | Regions shaded by value | **Rates** and percentages per region | Big regions dominate visually regardless of value |
| Symbol / bubble map | Circle sized by value at a location | **Counts and totals** | Overlapping bubbles; area is hard to judge |
| Point / dot map | One dot per event | Density of individual events | Overplotting in cities |
| Heat (density) map | Smoothed intensity | Hot spots of many points | Hides exact values |
| Flow map | Lines between places | Shipments, migration | Clutter |

**Rules:**

1. **Normalise choropleths.** Shade by rate (revenue per customer, orders per 100k people, delivery delay %) not by raw totals, or you just redraw population.
2. **Use totals on symbol maps**, where the circle size shows quantity.
3. **Sequential colour** for low-to-high rates, **diverging** for above/below a benchmark.
4. **Classify carefully.** A continuous scale or 5–7 classes; quantile classes give equal counts per colour but can exaggerate small differences.
5. **Add a ranked bar chart** next to the map; maps show where, bars show how much.
6. **Geocoding:** BI tools turn names into locations. Ambiguous names ("Georgia", "Paris") need country context or codes (ISO 3166). Use codes and postal codes where possible.

**In BI tools:** Power BI has Map, Filled map, Azure Maps and Shape map visuals; Tableau builds maps automatically when a field has a geographic role (Country, State, Postal Code). Map visuals and their licensing change often (verify current version), and some need admin settings enabled.

## 3. Worked Example
ShopLite wants to know where to focus a campaign. Raw revenue vs revenue per customer:

```python
import pandas as pd

customers = pd.DataFrame({
    "customer_id": range(1, 11),
    "country": ["US", "US", "US", "US", "US", "GB", "GB", "DE", "DE", "IE"],
})
orders = pd.DataFrame({
    "customer_id": [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 10],
    "total_amount": [40, 35, 50, 30, 45, 90, 70, 60, 85, 120, 80],
})

df = orders.merge(customers, on="customer_id")
by_country = df.groupby("country").agg(
    revenue=("total_amount", "sum"),
    customers=("customer_id", "nunique"),
)
by_country["revenue_per_customer"] = by_country["revenue"] / by_country["customers"]
print(by_country.sort_values("revenue", ascending=False).to_string())
```

Output:

```text
         revenue  customers  revenue_per_customer
country                                          
US           200          5                  40.0
IE           200          1                 200.0
GB           160          2                  80.0
DE           145          2                  72.5
```

A filled map of raw revenue paints the US and Ireland the same (200 each). Revenue per customer tells the useful story: the one Irish customer spends five times the US average. Use a **symbol map** for revenue (where the money comes from) and a **choropleth of revenue per customer** (where customers are most valuable), and caveat that Ireland is based on one customer.

## 4. Pitfalls
- **Choropleth of raw counts.** It mostly reflects population or region size. Use rates.
- **Large empty regions dominate.** Canada or Russia look important because they are big. Consider a symbol map, tile map or a bar chart.
- **Small samples on rates.** A region with one customer can top the map by chance. Show counts in tooltips and set a minimum.
- **Geocoding errors.** "Georgia" may land in the US or the Caucasus. Use ISO codes and check unmatched locations.
- **A map when location doesn't matter.** If the decision isn't geographic, a sorted bar is faster to read.

## 5. Try It
1. Your Power BI filled map of ShopLite orders by US state shows California darkest. What change would make the map more useful?
2. When would a symbol map be better than a choropleth?

<details><summary>Answer</summary>

1. Shade by a rate such as orders per 100k residents, revenue per customer, or conversion rate, so California's population doesn't dominate. Add a ranked bar chart beside it.
2. When showing totals or counts (revenue, number of orders), or when regions vary hugely in size, because circle size shows quantity regardless of area.
</details>

## 6. Recall
Q: What should a choropleth usually show: totals or rates?
A: Rates or percentages, because raw totals mostly mirror population or region size.

Q: Which map type suits totals such as revenue by city?
A: A symbol or bubble map, where circle size encodes quantity.

Q: Why use ISO codes for geographic fields?
A: Names can be ambiguous (Georgia, Paris), and codes geocode reliably.

Q: When is a map the wrong choice?
A: When location doesn't matter for the decision; a sorted bar chart compares values more accurately.

@@ 2 | MODULE | Visualization Best Practices | Charts that inform rather than mislead | MUST
# Visualization Best Practices

Knowing chart types is like knowing words; best practices are grammar and style. A correct chart can still be hard to read, exclude colour-blind readers, mislead by accident, or break on a phone.

This section covers five habits:

- **Color theory**: choosing colour by its job (categories, magnitude, divergence, highlight).
- **Accessibility**: contrast, colour-blind safety, alt text and keyboard-friendly dashboards.
- **Design principles**: hierarchy, decluttering and titles that state the finding.
- **Misleading charts**: the common distortions (truncated axes, dual axes, cherry-picked ranges) so you can avoid and spot them.
- **Mobile-responsiveness**: designing dashboards that work on small screens.

They all serve one goal: the reader gets the right message quickly. The examples critique and fix ShopLite charts built in the previous section.

@@ 3 | TOPIC | Color theory |  | MUST
# Color theory

## 1. In Simple Words
**Analogy: traffic lights and road signs.** They use very few colours, and each colour has one fixed meaning: red stops, green goes. If every sign were a random colour, drivers would have to read every word. Colour in charts should work the same way: few colours, each with a job.

| Road signs | Charts |
|---|---|
| Red always means stop | One colour always means the same thing across a dashboard |
| Few colours | A small palette |
| Bright for warnings only | Strong colour only for what matters |
| Grey roads, coloured signs | Grey context, coloured focus |

Colour theory for charts is less about beauty and more about meaning: pick colours by what they must communicate, keep them consistent, and use as few as possible.

## 2. How It Works
**Colour has three properties:** **hue** (red, blue, green), **lightness** (light to dark) and **saturation** (grey to vivid). Hue says "different kind"; lightness says "more or less".

**Four jobs for colour:**

| Job | Palette type | Rule | ShopLite example |
|---|---|---|---|
| Identity (categories) | Categorical / qualitative | Distinct hues, similar lightness, max about 6–8 | web, app, marketplace channels |
| Magnitude | Sequential | One hue, light (low) to dark (high) | Revenue by state on a map |
| Polarity (above / below a midpoint) | Diverging | Two hues, neutral grey or white at the centre | Growth vs last year: red for decline, blue for growth |
| Focus | Highlight | One strong colour, everything else grey | The category the title talks about |

**Practical rules:**

1. **Start grey, add colour with purpose.** Colour only what the reader should notice.
2. **Keep meaning consistent.** If "web" is blue on one page, it is blue everywhere. In Power BI, set colours in a theme file; in Tableau, assign colours to the dimension once.
3. **Colour follows the entity, not its rank.** Filtering out a channel must not repaint the others.
4. **No rainbows for ordered data.** Rainbow scales have uneven lightness steps, creating fake boundaries.
5. **Respect cultural and business conventions:** red for bad and green for good is common in Western finance, but in some markets (for example China's stock tickers) red means up. Pair colour with a sign, icon or label.
6. **Reserve status colours** (red, amber, green) for status; don't use red as just "series 4".
7. **Check contrast and colour-blind safety** (see *Accessibility*).

**Tools:** ColorBrewer (sequential, diverging, qualitative schemes), the viridis family (perceptually uniform, colour-blind friendly), Power BI theme JSON files, and Tableau's colour palettes.

## 3. Worked Example
Applying the jobs to ShopLite charts in matplotlib:

```python
import matplotlib
import matplotlib.pyplot as plt

seq = matplotlib.colormaps["Blues"]        # sequential: magnitude
div = matplotlib.colormaps["RdBu"]         # diverging: red low, blue high, white middle
cat = ["#257de0", "#f47230", "#00b894"]   # categorical: web, app, marketplace
channel_color = dict(zip(["web", "app", "marketplace"], cat))

growth = {"Kitchen": -0.12, "Bath": -0.03, "Bedding": 0.05, "Furniture": 0.21}
fig, ax = plt.subplots(figsize=(5, 2.5))
names = list(growth)
vals = [growth[n] for n in names]
norm = matplotlib.colors.TwoSlopeNorm(vmin=-0.25, vcenter=0, vmax=0.25)
ax.barh(names, vals, color=[div(norm(v)) for v in vals])
ax.axvline(0, color="#666666", linewidth=1)
ax.set_title("Year-over-year growth by category")
fig.tight_layout()
fig.savefig("growth_diverging.png", dpi=150)

print(channel_color["app"])
print([round(float(norm(v)), 2) for v in vals])
```

Output:

```text
#f47230
[0.26, 0.44, 0.6, 0.92]
```

`TwoSlopeNorm` pins 0% growth to the neutral middle of the diverging scale (0.5), so declines (below 0.5) are red-ish and growth is blue-ish. The fixed `channel_color` dictionary is the code version of "colour follows the entity": every chart that plots channels looks up the same colour.

## 4. Pitfalls
- **Too many hues.** Beyond 6–8 categories, colours become indistinguishable. Group into "Other", highlight, or use small multiples.
- **Diverging palette with the midpoint in the wrong place.** If the neutral colour sits at the average instead of at 0 or at target, readers misjudge good and bad.
- **Red/green as the only signal.** About 1 in 12 men with Northern European ancestry has red–green colour-vision deficiency. Add +/− signs or icons.
- **Inconsistent colours across pages.** "App" orange on one page and blue on another forces readers to re-learn. Use a theme.
- **Saturated colours everywhere.** If everything shouts, nothing stands out. Use muted colours for context.

## 5. Try It
1. Pick a palette type for: (a) number of orders by weekday and hour, (b) profit margin vs a 30% target by product, (c) revenue split by four channels.
2. A dashboard uses red for "Bath" in one chart and red for "below target" in another. What's wrong?

<details><summary>Answer</summary>

1. (a) Sequential, one hue. (b) Diverging centred at 30%. (c) Categorical, four distinct hues of similar lightness, or one highlight colour plus grey if one channel is the focus.
2. Red is doing two jobs, identity and status, so readers may think Bath is performing badly. Reserve red for status and give Bath a non-status hue.
</details>

## 6. Recall
Q: What are the four jobs colour can do in a chart?
A: Identity (categorical), magnitude (sequential), polarity (diverging) and focus (highlight).

Q: What does a sequential palette look like?
A: A single hue going from light for low values to dark for high values.

Q: Where should the neutral colour sit in a diverging palette?
A: At the meaningful midpoint, such as zero change or the target.

Q: Why avoid rainbow colour scales for ordered data?
A: Their lightness changes unevenly, creating false boundaries and hurting colour-blind readers.

@@ 3 | TOPIC | Accessibility |  | MUST
# Accessibility

## 1. In Simple Words
**Analogy: a building with a ramp next to the stairs.** The ramp is essential for wheelchair users, but parents with buggies and delivery workers with trolleys use it too. Accessible charts work the same way: designed for people with disabilities, they become easier for everyone.

| Building | Chart or dashboard |
|---|---|
| Ramp | Information not carried by colour alone |
| Clear signs with big letters | Readable text size and contrast |
| Braille on lift buttons | Alt text and screen-reader-friendly tables |
| Doors that open without a handle | Keyboard navigation |

Accessibility means everyone can perceive and understand your charts, including people with colour-vision deficiency, low vision, or who use screen readers or keyboards only.

## 2. How It Works
**The standard:** the Web Content Accessibility Guidelines (WCAG). Many organisations target WCAG 2.1 or 2.2 level AA, and public bodies in many countries are legally required to (verify current requirements for your country).

**Key requirements for charts:**

| Area | Guideline (WCAG AA) | In practice |
|---|---|---|
| Text contrast | At least 4.5:1 (3:1 for large text, about 24px, or 18.7px bold) | Dark grey or black text on white; no light grey labels |
| Graphics contrast | At least 3:1 for chart elements needed to understand the data (WCAG 1.4.11) | Bars and lines visible against the background |
| Use of colour | Colour is not the only way to convey information (1.4.1) | Direct labels, patterns, markers, icons, +/− signs |
| Text alternatives | Non-text content has a text alternative (1.1.1) | Alt text stating the takeaway; a data table option |
| Keyboard | All functionality available by keyboard (2.1.1) | Slicers and filters reachable with Tab |

**Colour-vision deficiency (CVD).** Roughly 8% of men and 0.5% of women of Northern European ancestry have some form, most often red–green. Design for it by:

- Choosing palettes that differ in **lightness**, not just hue (blue and orange is a classic safe pair).
- Labelling series directly, so identity doesn't depend on matching colours to a legend.
- Simulating CVD: tools such as Coblis, Color Oracle, or the vision-deficiency emulation in Chrome DevTools.

**Contrast ratio formula** (from WCAG): convert each colour to relative luminance L, then ratio = (L_lighter + 0.05) / (L_darker + 0.05). It ranges from 1:1 (same colour) to 21:1 (black on white).

**Alt text for a chart** should give the chart type, what it shows and the key insight, for example: "Line chart of ShopLite monthly revenue, January to April 2025. App revenue grew from $300 to $790 while web stayed flat at about $1,150."

**BI tools:** Power BI has alt text on every visual, tab order settings, a "show as table" option and high-contrast theme support; Tableau supports alt text and keyboard navigation in published views (verify current version for exact features).

## 3. Worked Example
Check whether ShopLite's chosen label and bar colours pass WCAG contrast on white.

```python
def luminance(hex_color):
    rgb = [int(hex_color[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    lin = [c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in rgb]
    return 0.2126 * lin[0] + 0.7152 * lin[1] + 0.0722 * lin[2]

def contrast(a, b):
    la, lb = sorted([luminance(a), luminance(b)], reverse=True)
    return (la + 0.05) / (lb + 0.05)

white = "#ffffff"
checks = {
    "axis label #666666": ("#666666", 4.5),
    "axis label #b5b5b5": ("#b5b5b5", 4.5),
    "bar fill #257de0":   ("#257de0", 3.0),
    "bar fill #f2a600":   ("#f2a600", 3.0),
}
for name, (color, needed) in checks.items():
    ratio = contrast(color, white)
    print(f"{name}: {ratio:.2f}:1 {'PASS' if ratio >= needed else 'FAIL'} (needs {needed}:1)")
```

Output:

```text
axis label #666666: 5.74:1 PASS (needs 4.5:1)
axis label #b5b5b5: 2.05:1 FAIL (needs 4.5:1)
bar fill #257de0: 4.13:1 PASS (needs 3.0:1)
bar fill #f2a600: 2.05:1 FAIL (needs 3.0:1)
```

The light grey `#b5b5b5` works as a background bar (context) but fails as text. The yellow bar fails the 3:1 graphics rule on white; if you keep it, give the bars a darker outline or direct value labels so the information doesn't depend on seeing the fill.

## 4. Pitfalls
- **Light grey text for a "clean" look.** It often fails 4.5:1. Use at least `#666666` on white.
- **Legend-only identification.** Matching five colours to a legend is hard for everyone and impossible for some. Label directly.
- **Alt text that says "chart".** State the type, the data and the insight.
- **Tooltips as the only source of values.** Mouse-only hover excludes keyboard and touch users. Offer labels or a table view.
- **Assuming accessibility is optional.** For public-sector and many enterprise dashboards it is a legal or contractual requirement.

## 5. Try It
1. Write alt text for the ShopLite heatmap of orders by weekday and time block.
2. A line chart shows web (green) and app (red) lines. List two fixes that make it CVD-friendly.

<details><summary>Answer</summary>

1. "Heatmap of ShopLite orders by weekday and time of day, 1–8 June 2025. Weekday orders mostly arrive in the evening; weekend orders peak in the morning."
2. Switch to a blue/orange pair that differs in lightness, label each line directly at its end, and optionally use different line styles or markers.
</details>

## 6. Recall
Q: What contrast ratio does WCAG AA require for normal text?
A: At least 4.5:1 (3:1 for large text).

Q: What contrast does WCAG require for chart graphics needed to understand the data?
A: At least 3:1 against adjacent colours (success criterion 1.4.11).

Q: What should good alt text for a chart contain?
A: The chart type, what data it shows, and the key insight.

Q: How do you make series identifiable without relying on colour?
A: Direct labels, different markers or line styles, patterns, or icons and signs.

@@ 3 | TOPIC | Design principles |  | MUST
# Design principles

## 1. In Simple Words
**Analogy: a well-designed road sign.** "Exit 12: Airport, 2 km" is readable at 100 km/h because there is nothing extra: big text, one message, a clear arrow. A sign with a paragraph of text and decorations would cause accidents.

| Road sign | Chart |
|---|---|
| One message | Title states the takeaway |
| Big, clear lettering | Visual hierarchy |
| No decoration | Decluttering (remove chart junk) |
| Standard shapes everyone knows | Familiar chart types |

Design principles are the habits that make a chart readable in seconds: one clear message, a deliberate visual hierarchy, and nothing that competes with the data.

## 2. How It Works
**1. Lead with the message.** Use an **action title** that states the finding ("App revenue grew 163% since January") rather than a label ("Revenue by channel"). The subtitle gives scope: metric, period, filters.

**2. Declutter (maximise the data-ink ratio).** Edward Tufte's idea: most ink should show data. Remove or lighten:

| Remove or mute | Keep |
|---|---|
| Heavy gridlines, borders, background fills | Light gridlines only if needed for reading values |
| 3D effects, shadows, gradients | Flat marks |
| Legends when direct labels fit | Direct labels |
| Redundant axis titles ("Month" under month names) | Units ("$ thousands") |
| Decimal places nobody needs | Rounded values |

**3. Use pre-attentive attributes.** The eye notices some differences before conscious reading: colour, size, position, orientation, enclosure. Use exactly one of them to point at what matters (a single coloured bar among grey ones).

**4. Apply Gestalt principles** (how the eye groups things):

| Principle | Means | Use |
|---|---|---|
| Proximity | Close items belong together | Put a KPI next to its chart |
| Similarity | Same colour/shape belong together | Consistent colour for "web" everywhere |
| Enclosure | Boxed items form a group | Light background panel around filters |
| Connection | Linked items relate | Lines connect points in time |
| Alignment | Aligned items look organised | A grid layout for dashboards |

**5. Build a visual hierarchy on dashboards.** People scan in a roughly F- or Z-shaped pattern. Put the most important KPIs top-left, trend charts next, detail tables at the bottom. Use size to show importance.

**6. Be consistent.** Same fonts, number formats, colours and time periods across pages.

**7. Know your audience.** An executive wants three KPIs and a trend; an analyst wants filters and detail. One dashboard rarely serves both.

## 3. Worked Example
Before and after for a ShopLite chart.

**Before:** title "Revenue by Channel by Month"; 3D clustered columns in five colours; legend at the right; gridlines every $100; y-axis labels with two decimals; a grey gradient background.

**After:**

| Change | Why |
|---|---|
| Title: "App revenue grew 163% from January to April; web was flat" | The message is read first |
| Subtitle: "Monthly revenue, USD, Jan–Apr 2025" | Scope and units |
| Line chart instead of 3D columns | Trend over time, no distortion |
| App line in blue, web in grey | Pre-attentive focus on the story |
| Direct labels at line ends, legend removed | No eye travel |
| Gridlines at $500 steps in light grey, no decimals | Less noise |
| White background, no border | More data-ink |

The data is identical, but the reader now gets the point in about five seconds. The matplotlib version of the "after" chart is the example in *Lineplot*.

A quick self-review checklist before you share any chart:

1. Can someone state the takeaway after five seconds?
2. Is every element needed? Delete one thing and see if anything is lost.
3. Are units, period and source stated?
4. Does the colour draw attention to the right thing?
5. Would it still work printed in greyscale?

## 4. Pitfalls
- **Descriptive titles.** "Sales by Region" makes readers find the insight themselves. State it.
- **Decoration over data.** Icons, gradients, 3D and logos steal attention. Remove them.
- **Everything highlighted.** Bold, colour and size on every element means no hierarchy. Pick one focus per chart.
- **Inconsistent formats.** $1.2M on one tile and 1,200,000 on another slows reading. Standardise.
- **Overcrowded dashboards.** Twelve charts on one page means none gets attention. Aim for five or six at most per view and move details to drill-through pages.

## 5. Try It
1. Rewrite these titles as action titles: (a) "Orders by Weekday", (b) "Marketing Spend vs Orders".
2. Name three elements you could remove from a default Excel column chart.

<details><summary>Answer</summary>

1. (a) "Weekend orders are 40% higher than weekday orders" (use your real number). (b) "Orders rise with spend, but returns fall above $400 a day."
2. The legend (if one series), the gridlines, the chart border, decimal places on axis labels, and the y-axis itself if bars are labelled directly.
</details>

## 6. Recall
Q: What is an action title?
A: A chart title that states the main finding, such as "App revenue grew 163%", instead of just naming the data.

Q: What is the data-ink ratio?
A: Tufte's idea that most of the ink in a chart should show data, so non-data decoration should be removed.

Q: What are pre-attentive attributes?
A: Visual properties like colour, size and position that the eye notices before conscious reading, used to direct attention.

Q: Where should the most important KPIs go on a dashboard?
A: Top-left, because readers typically scan in an F- or Z-shaped pattern.

@@ 3 | TOPIC | Misleading charts |  | MUST
# Misleading charts

## 1. In Simple Words
**Analogy: a fairground mirror.** It shows your real body, but stretched or squashed, so you look taller or wider than you are. A misleading chart uses real data but bends the picture, so the reader comes away with the wrong size of effect.

| Fairground mirror | Misleading chart |
|---|---|
| Real reflection | Real numbers |
| Curved glass | Truncated axis, odd scale, 3D perspective |
| You look twice as tall | A 5% gain looks like a doubling |
| Knowing it's a funny mirror | Checking axes, baselines and ranges |

Charts mislead through design choices, often by accident. You need to avoid these tricks in your own work and spot them in others'.

## 2. How It Works
**The common distortions:**

| Trick | How it misleads | Fix |
|---|---|---|
| Truncated bar axis | Bars starting at 90 make 95 vs 100 look like 1 vs 2 | Bars start at zero |
| Inconsistent scales | Small multiples with different y-axes look comparable but aren't | Shared axes, or label clearly |
| Dual y-axes | Scales chosen so two unrelated lines cross or move together | Two charts or index to 100 |
| Cherry-picked time range | Starting at a low point to show "growth" | Show a full, standard period; explain the window |
| Area / volume scaling | Doubling a circle's radius quadruples its area | Scale area, not radius; prefer bars |
| 3D effects | Perspective makes front slices or bars look bigger | Flat 2D |
| Cumulative charts | A cumulative line always rises, hiding a slowdown | Show period values too |
| Missing denominators | "Complaints up 50%" when orders doubled | Show rates |
| Uneven intervals on the time axis | 2019, 2020, 2024, 2025 spaced equally | Proportional spacing or mark the gap |
| Pie slices that don't add to 100% | Overlapping categories or missing "Other" | Check totals |

**Tufte's lie factor** measures distortion: lie factor = (size of effect shown in the graphic) / (size of effect in the data). A value near 1 is honest; well above 1 exaggerates.

**Questions to ask of any chart:**

1. Where does the axis start, and are the scales the same across panels?
2. What period is shown, and why that start date?
3. Raw numbers or rates? What's the denominator?
4. Are there two y-axes?
5. Is the encoding length, area or volume?

## 3. Worked Example
A ShopLite slide shows Q1 vs Q2 revenue as bars with the y-axis starting at $95k. Q1 = $100k, Q2 = $105k.

```python
q1, q2 = 100_000, 105_000
axis_start = 95_000

data_change = (q2 - q1) / q1
shown_change = ((q2 - axis_start) - (q1 - axis_start)) / (q1 - axis_start)
lie_factor = shown_change / data_change
print(f"real change: {data_change:.0%}")
print(f"visual change: {shown_change:.0%}")
print(f"lie factor: {lie_factor:.0f}")

# bubble chart: radius scaled by value instead of area
r1, r2 = 1.0, 2.0          # value doubled, radius doubled
area_ratio = (r2 / r1) ** 2
print(f"value ratio 2, area ratio {area_ratio:.0f}")
```

Output:

```text
real change: 5%
visual change: 100%
lie factor: 20
value ratio 2, area ratio 4
```

The Q2 bar is twice as tall as Q1 on the slide, but revenue grew 5%: the chart exaggerates twentyfold. Same story for bubbles: if radius tracks the value, a 2× value looks 4× as big. The honest fixes: bars from zero, and for a 5% change, say "+5%" in text or show a line of monthly revenue with an appropriate (labelled) range.

## 4. Pitfalls
- **Assuming misleading means dishonest.** Most distortion comes from software defaults (auto axis ranges in Excel, for example). Check every chart you publish.
- **Zero baseline dogma for lines.** Lines don't need zero; bars do. The question is whether the chosen range overstates the change.
- **Ignoring denominators.** A rise in fraud cases may only reflect more orders. Show fraud per 1,000 orders.
- **Smoothing that hides events.** A 30-day average can hide a two-day outage. State the smoothing.
- **Selective filters.** A dashboard filtered to "web only" by default, without saying so, misleads every viewer. Show active filters.

## 5. Try It
1. Compute the lie factor for a bar chart with y-axis starting at 40, where values are 50 and 60.
2. A ShopLite report shows "Returns doubled in December!" (40 to 80). December orders went from 2,000 to 5,000. Rewrite the headline honestly.

<details><summary>Answer</summary>

1. Real change: 20%. Visual: bar heights 10 and 20, a 100% change. Lie factor = 100 / 20 = 5.
2. The return rate fell from 2.0% to 1.6% of orders. "Returns rose to 80 as orders more than doubled; the return rate fell from 2.0% to 1.6%."
</details>

## 6. Recall
Q: What is the lie factor?
A: The size of the effect shown in the graphic divided by the size of the effect in the data; near 1 is honest.

Q: Why are dual-axis charts risky?
A: Each axis can be scaled to make two series appear to move together or cross, regardless of any real relationship.

Q: Do line charts need to start at zero?
A: No, but the range shouldn't overstate changes; bar charts must start at zero.

Q: What is the problem with scaling bubbles by radius?
A: Area grows with the square of the radius, so a doubled value looks four times as large.

@@ 3 | TOPIC | Mobile-responsiveness |  | SHOULD
# Mobile-responsiveness

## 1. In Simple Words
**Analogy: a newspaper versus a phone news app.** The paper spreads stories across a wide page; the app shows the same stories one after another in a single column, with bigger headlines and less text. Same news, rearranged for the screen.

| Newspaper vs app | Dashboard |
|---|---|
| Wide broadsheet page | Desktop layout with many side-by-side visuals |
| Single scrolling column | Phone layout with stacked visuals |
| Headline first | KPIs first |
| Fewer words per story | Fewer, simpler visuals |
| Tap to read more | Drill-through instead of everything on one screen |

Mobile-responsive dashboards adapt to small screens: a single column, the most important numbers first, and touch-friendly controls. Many managers check KPIs on their phones before work, so this view may get more use than the desktop one.

## 2. How It Works
**Design rules for phones:**

1. **Prioritise.** Show the 3–5 numbers that answer "are we OK today?", then one or two trends. Move detail to other pages.
2. **Stack vertically.** One visual per row; users scroll down, not sideways.
3. **Choose phone-friendly visuals:** KPI cards, sparklines, short bar charts (horizontal bars fit narrow screens), simple lines. Avoid wide tables, scatter plots with tiny points, and maps with small regions.
4. **Make touch targets big.** WCAG 2.2 sets a minimum of 24×24 CSS pixels (level AA); Apple and Google guidelines recommend about 44 pt / 48 dp. Small slicers are frustrating with a thumb.
5. **No hover-only information.** Phones have no hover; tap shows tooltips, but put key values in labels.
6. **Shorter labels and bigger fonts.** "Rev" with a clear title beats a truncated "Revenue (USD, exc...".
7. **Mind performance.** Mobile networks are slower; fewer visuals and pre-aggregated data load faster.
8. **Test on a real phone**, in portrait and landscape.

**Tool support** (features and menu names change; verify current version):

| Tool | How |
|---|---|
| Power BI | Each report page has a separate **mobile layout** (View > Mobile layout) where you place and resize visuals for portrait phones; the Power BI mobile apps use it automatically. |
| Tableau | **Device Designer** (Dashboard > Device Preview) creates phone and tablet layouts of a dashboard; it can auto-generate a phone layout you then adjust. |
| Looker / Looker Studio | Dashboards reflow to a single column on small screens; Looker Studio offers responsive layout options. |
| Custom (web) | CSS grid/flexbox with breakpoints; charts that resize with their container. |

## 3. Worked Example
ShopLite's desktop "Daily Sales" page has 10 visuals: 4 KPI cards, a revenue line, a channel bar, a map, a category table, a top-products table and five slicers. The regional manager opens it on a phone every morning.

**Phone layout plan:**

| Order | Visual | Change from desktop |
|---|---|---|
| 1 | Revenue yesterday vs same day last week (KPI card) | Kept, full width |
| 2 | Orders yesterday and conversion rate (two small cards side by side) | Kept, two per row |
| 3 | Revenue last 14 days (line) | Shortened from 90 days so the line is readable |
| 4 | Revenue by channel (horizontal bar) | Kept |
| 5 | Date slicer (single dropdown) | Replaced five slicers with one; others moved to the filter pane |
| — | Map, category table, top-products table | Removed from the phone layout; reachable via a "Details" drill-through page |

In Power BI this is done by opening View > Mobile layout for the page and dragging the chosen visuals onto the phone canvas; visuals left out still exist on desktop. Result: the morning check takes 10 seconds and one scroll.

## 4. Pitfalls
- **Shrinking the desktop page.** A scaled-down 16:9 page has unreadable text. Build a real phone layout.
- **Wide tables on phones.** Users must scroll sideways and lose context. Show top 5 rows or a bar instead.
- **Tiny slicers.** Fingers miss them. Use fewer, larger controls or the filter pane.
- **Hover-dependent design.** Tooltips are awkward on touch. Put important numbers in labels.
- **Never testing.** The emulator in a desktop tool is not the same as the real app on a real phone.

## 5. Try It
1. Pick the three visuals you would keep from ShopLite's marketing dashboard (spend by channel, ROAS by channel, daily spend line, campaign table with 12 columns, map of clicks) for a phone layout, and justify.
2. Why is a horizontal bar chart usually better than a vertical one on a phone?

<details><summary>Answer</summary>

1. ROAS by channel (the decision number), spend by channel (horizontal bars), and the daily spend line (short window). Drop the wide campaign table and the map, or move them to a detail page.
2. Phones are tall and narrow; horizontal bars have room for category labels on the left and stack nicely as you scroll.
</details>

## 6. Recall
Q: What is the first rule of a mobile dashboard layout?
A: Prioritise: show the few KPIs that answer the key question first, and move detail elsewhere.

Q: How do Power BI and Tableau support phone layouts?
A: Power BI has a separate mobile layout per report page; Tableau has the Device Designer for phone and tablet layouts.

Q: Why avoid hover-only information on mobile?
A: Touch screens have no hover, so information hidden in tooltips is hard to reach.

Q: What minimum touch-target size does WCAG 2.2 AA set?
A: 24 by 24 CSS pixels; platform guidelines recommend about 44 to 48 points.

@@ 2 | MODULE | BI Platforms | Learn one deeply (Power BI or Tableau) | MUST
# BI Platforms

A BI platform connects to data, models it, and lets you build interactive reports that others can open, filter and share. Think of them as different car brands: they all get you there, the controls are in different places, and once you can drive one well, switching takes days, not months.

This section covers:

- **Excel**: the universal starting point, with PivotTables and the Power Pivot data model.
- **Power BI**: Microsoft's platform, the most common in job postings, built around Power Query and DAX.
- **Tableau**: known for visual exploration and flexible design, with calculated fields and LOD expressions.
- **Qlik**: the associative engine where every selection shows what is related and what isn't.
- **Looker**: Google Cloud's semantic-layer platform where metrics are defined in code (LookML).

Learn **one of Power BI or Tableau deeply** (check which one local job adverts ask for), keep Excel sharp, and know what Qlik and Looker are for. Each topic uses the same ShopLite measures (revenue, orders, average order value, year-over-year growth) so you can compare the syntax.

@@ 3 | TOPIC | Excel |  | MUST
# Excel as a BI Tool

## 1. In Simple Words
**Analogy: a Swiss Army knife.** It isn't the best saw or the best screwdriver, but it's in everyone's pocket and handles most small jobs. Excel is the BI tool every stakeholder already has and knows.

| Swiss Army knife | Excel |
|---|---|
| Many small tools in one | Formulas, PivotTables, charts, Power Query, Power Pivot |
| Always in your pocket | Installed on almost every office computer |
| Not for building a house | Not for large, governed, many-user reporting |

For BI, Excel's core features are **PivotTables** (drag-and-drop summaries), **PivotCharts** and **slicers** (interactive filters), **Power Query** (repeatable data prep) and **Power Pivot** (a data model with relationships and DAX measures, the same engine as Power BI).

## 2. How It Works
**The Excel BI stack** (Microsoft 365 for Windows; Mac has fewer features, verify current version):

| Layer | Feature | Purpose |
|---|---|---|
| Get data | Data > Get Data (Power Query) | Connect to CSV, databases, web; clean with recorded steps |
| Model | Data Model / Power Pivot | Load several tables, create relationships, write DAX measures; handles millions of rows beyond the sheet limit |
| Summarise | PivotTable | Rows, columns, values, filters by drag and drop |
| Interact | Slicers, timelines | Clickable filters connected to one or more PivotTables |
| Visualise | PivotCharts, standard charts, conditional formatting, sparklines | Charts linked to pivots |
| Formulas | `SUMIFS`, `XLOOKUP`, `FILTER`, `UNIQUE`, `GETPIVOTDATA` | Custom report layouts and KPIs |

**Key formulas for reporting:**

- `=SUMIFS(Orders[total_amount], Orders[channel], "web", Orders[order_date], ">="&DATE(2025,1,1))` sums with conditions.
- `=COUNTIFS(...)` counts with conditions; `=AVERAGEIFS(...)` averages.
- `=UNIQUE(Orders[channel])` and `=FILTER(Orders, Orders[total_amount]>100)` are dynamic arrays (Excel 365).
- `=GETPIVOTDATA("total_amount", $A$3, "channel", "web")` pulls one value from a PivotTable into a KPI cell.

**Format data as a Table first** (Ctrl+T). Tables expand automatically, give columns names (`Orders[channel]`), and PivotTables based on them pick up new rows on refresh.

**When to move beyond Excel:** many users, scheduled refresh from databases, row-level security, version control, or files emailed around in conflicting copies ("final_v7_REAL.xlsx").

## 3. Worked Example
Build a ShopLite monthly channel report in Excel:

1. Import `orders.csv` with Data > From Text/CSV, clean in Power Query, and **Load To > PivotTable Report** (tick "Add this data to the Data Model").
2. In the PivotTable: `order_date` to Rows (grouped by Months), `channel` to Columns, `total_amount` to Values (Sum).
3. Add a measure in the Data Model (Power Pivot > Measures > New Measure):

```text
Total Revenue := SUM ( orders[total_amount] )
Order Count   := DISTINCTCOUNT ( orders[order_id] )
AOV           := DIVIDE ( [Total Revenue], [Order Count] )
```

4. Insert > Slicer on `channel` and Insert > Timeline on `order_date`.
5. Insert a PivotChart (line) from the same PivotTable.

With the sample data from *Lineplot*, the PivotTable shows:

| Month | app | web | Grand Total |
|---|---|---|---|
| Jan | 300 | 1,200 | 1,500 |
| Feb | 420 | 1,150 | 1,570 |
| Mar | 610 | 1,100 | 1,710 |
| Apr | 790 | 1,180 | 1,970 |

Next month, replace the CSV and click **Data > Refresh All**: Power Query reloads, the pivot and chart update. `DIVIDE` returns blank instead of an error when there are no orders, which is why it is preferred to `/`.

## 4. Pitfalls
- **Ranges instead of Tables.** New rows outside the source range are silently left out of the pivot. Use Tables or the Data Model.
- **Hard-coded numbers in KPI cells.** Typed values go stale. Link them to pivots with `GETPIVOTDATA` or formulas.
- **Calculated fields on averages.** A pivot calculated field sums first, then calculates, which can surprise you; DAX measures are clearer and correct for ratios.
- **Email-based distribution.** Copies diverge and nobody knows which is current. Store on SharePoint/OneDrive and share a link, or move to Power BI.
- **Overloading one workbook.** Dozens of sheets, links to other files and volatile formulas make it slow and fragile.

## 5. Try It
1. Write a `SUMIFS` formula for ShopLite revenue from the app channel in March 2025.
2. Why load data to the Data Model instead of a worksheet when you have 3 million orders?

<details><summary>Answer</summary>

1. `=SUMIFS(Orders[total_amount], Orders[channel], "app", Orders[order_date], ">="&DATE(2025,3,1), Orders[order_date], "<"&DATE(2025,4,1))`
2. A worksheet holds at most 1,048,576 rows; the Data Model stores data compressed in memory, handles millions of rows, and supports relationships and DAX measures.
</details>

## 6. Recall
Q: What do slicers do in Excel?
A: They are clickable filters that can control one or more PivotTables and PivotCharts at once.

Q: What is the Excel Data Model (Power Pivot)?
A: An in-memory model holding several related tables with DAX measures, the same engine used by Power BI.

Q: Why convert a range to a Table (Ctrl+T) before building a pivot?
A: Tables expand with new rows and give named columns, so pivots pick up new data on refresh.

Q: Why use DIVIDE instead of the / operator in DAX?
A: DIVIDE returns blank (or a chosen value) instead of an error when the denominator is zero.

@@ 3 | TOPIC | Power BI |  | MUST
# Power BI

## 1. In Simple Words
**Analogy: a restaurant with a kitchen, a recipe book and a dining room.** Ingredients arrive and are prepped in the kitchen, recipes say how to combine them, and guests only see finished plates in the dining room.

| Restaurant | Power BI |
|---|---|
| Kitchen prep | Power Query (get and clean data, M language) |
| Pantry layout: what is stored where | The data model (tables and relationships) |
| Recipes | DAX measures |
| Dining room | Report pages with visuals |
| Delivery service | Power BI Service: publish, share, schedule refresh |

Power BI is Microsoft's BI platform. You build reports in **Power BI Desktop** (free, Windows) and publish them to the **Power BI Service** (cloud) where others view them in a browser, Teams or the mobile apps. It is increasingly part of Microsoft Fabric (verify current version).

## 2. How It Works
**The workflow:**

1. **Get data** from files, databases, cloud services. Choose **Import** (data copied into the model, fastest) or **DirectQuery** (queries the source live, for very large or real-time data).
2. **Transform** in Power Query: types, cleaning, merges. Each step is M code.
3. **Model**: build a **star schema** (see *Star vs Snowflake Schema*): fact tables (`orders`, `order_items`) related to dimension tables (`customers`, `products`, a `Date` table). Relationships are usually one-to-many, filtering from dimension to fact.
4. **Measures** in DAX.
5. **Visualise** on report pages; add slicers, drill-through and bookmarks.
6. **Publish** to a workspace, set **scheduled refresh** (a gateway is needed for on-premises sources), share via apps, and apply **row-level security (RLS)** so each user sees only their data.

**DAX essentials:**

| Concept | Meaning |
|---|---|
| Measure | Calculated at query time in the current **filter context** (what slicers, rows and columns select) |
| Calculated column | Calculated row by row at refresh and stored; use sparingly |
| `CALCULATE` | Evaluates an expression with modified filters, the most important DAX function |
| Iterators (`SUMX`, `AVERAGEX`) | Evaluate an expression row by row, then aggregate |
| Time intelligence | `TOTALYTD`, `SAMEPERIODLASTYEAR`, `DATEADD`; need a proper Date table marked as a date table |

**Licensing** (Free, Pro, Premium Per User, Fabric capacities) and prices change; check the current Microsoft pages before quoting them.

## 3. Worked Example
Core ShopLite measures. Assume tables `orders`, `order_items`, `products`, `customers` and a `Date` table related to `orders[order_date]`.

```text
Total Revenue = SUM ( orders[total_amount] )

Order Count = DISTINCTCOUNT ( orders[order_id] )

AOV = DIVIDE ( [Total Revenue], [Order Count] )

Revenue LY = CALCULATE ( [Total Revenue], SAMEPERIODLASTYEAR ( 'Date'[Date] ) )

Revenue YoY % = DIVIDE ( [Total Revenue] - [Revenue LY], [Revenue LY] )

Web Revenue = CALCULATE ( [Total Revenue], orders[channel] = "web" )

Web Share = DIVIDE ( [Web Revenue], CALCULATE ( [Total Revenue], ALL ( orders[channel] ) ) )

Gross Margin =
SUMX (
    order_items,
    order_items[qty] * ( order_items[unit_price] - RELATED ( products[cost] ) )
)

Revenue YTD = TOTALYTD ( [Total Revenue], 'Date'[Date] )
```

How filter context works with these: in a matrix with months on rows, `[Total Revenue]` for the "Mar 2025" row sums only March orders. `Revenue LY` shifts that filter to March 2024. `Web Share` uses `ALL(orders[channel])` to remove any channel filter in the denominator, so it divides web revenue by the total for all channels.

Worked numbers: if March 2025 revenue is $1,710 and March 2024 was $1,500, `Revenue YoY %` = (1,710 − 1,500) / 1,500 = 14%.

A simple Date table in DAX (Modeling > New table):

```text
Date =
ADDCOLUMNS (
    CALENDAR ( DATE ( 2024, 1, 1 ), DATE ( 2025, 12, 31 ) ),
    "Year", YEAR ( [Date] ),
    "Month", FORMAT ( [Date], "mmm" ),
    "MonthNo", MONTH ( [Date] )
)
```

Then mark it as a date table and relate `Date[Date]` to `orders[order_date]`.

## 4. Pitfalls
- **Calculated columns instead of measures.** Ratios such as AOV computed per row and then summed are wrong. Use measures for anything aggregated.
- **No Date table.** Time-intelligence functions need a continuous date table marked as such; using `orders[order_date]` directly gives gaps and errors.
- **Flat, wide tables or many-to-many relationships everywhere.** They make DAX complex and slow. Model a star schema.
- **Bi-directional relationships by default.** They cause ambiguous filter paths. Keep single direction unless you have a clear reason.
- **Heavy transformations in DAX.** Clean and shape in Power Query or upstream SQL; keep DAX for business logic.

## 5. Try It
1. Write a DAX measure for the number of distinct customers who ordered, and one for revenue per customer.
2. Write a measure for revenue in the previous month using `DATEADD`.

<details><summary>Answer</summary>

1. `Customers = DISTINCTCOUNT ( orders[customer_id] )` and `Revenue per Customer = DIVIDE ( [Total Revenue], [Customers] )`
2. `Revenue PM = CALCULATE ( [Total Revenue], DATEADD ( 'Date'[Date], -1, MONTH ) )`
</details>

## 6. Recall
Q: What is the difference between a measure and a calculated column in Power BI?
A: A measure is computed at query time in the current filter context; a calculated column is computed per row at refresh and stored.

Q: What does CALCULATE do?
A: It evaluates an expression after modifying the filter context, for example adding a channel filter or shifting dates.

Q: What do time-intelligence functions like SAMEPERIODLASTYEAR require?
A: A continuous Date table marked as a date table and related to the fact table.

Q: What is the difference between Import and DirectQuery?
A: Import copies data into the model for speed; DirectQuery sends queries to the source each time, for very large or near real-time data.

@@ 3 | TOPIC | Tableau |  | MUST
# Tableau

## 1. In Simple Words
**Analogy: an artist's studio with paints and a canvas.** You drag colours (fields) onto the canvas (shelves) and the picture appears instantly; change your mind and drag again. Tableau is built for that fast, visual "try it and see" style.

| Artist's studio | Tableau |
|---|---|
| Paint tubes | Fields in the Data pane (dimensions and measures) |
| Canvas | The view (worksheet) |
| Where you put the paint | Shelves: Rows, Columns, Marks card (Color, Size, Label) |
| Mixing new colours | Calculated fields |
| Gallery wall | Dashboards and stories |

Tableau (owned by Salesforce) turns drag-and-drop actions into queries and charts. Products include Tableau Desktop for authoring, Tableau Cloud and Tableau Server for sharing, Tableau Prep for data preparation, and the free Tableau Public. Product names and packaging change (verify current version).

## 2. How It Works
**Key concepts:**

| Concept | Meaning |
|---|---|
| Dimension vs measure | Dimensions slice (channel, category); measures are aggregated (SUM of total_amount) |
| Discrete (blue) vs continuous (green) | Discrete creates headers/categories; continuous creates axes |
| Marks card | Encodes Color, Size, Label, Detail, Tooltip |
| Live vs extract | Live queries the source; an extract (.hyper) is a fast snapshot |
| Relationships and joins | Relationships (the "noodle" model) join at the right level per query; physical joins merge tables first |
| Filters | Order matters: extract, data source, context, dimension, measure, table calculation filters |

**Three kinds of calculations:**

1. **Row-level and aggregate calculations**: `[Unit Price] - [Cost]` (per row), `SUM([Total Amount]) / COUNTD([Order Id])` (aggregate).
2. **Level of Detail (LOD) expressions**: compute at a level different from the view.
   - `{ FIXED [Customer Id] : MIN([Order Date]) }`: first order date per customer, regardless of the view.
   - `{ INCLUDE [Order Id] : SUM([Total Amount]) }`: adds a finer level.
   - `{ EXCLUDE [Channel] : SUM([Total Amount]) }`: removes a dimension from the view's level.
3. **Table calculations**: computed on the results in the view: `RUNNING_SUM(SUM([Total Amount]))`, `WINDOW_AVG(...)`, `RANK(...)`, percent of total, `LOOKUP(SUM([Total Amount]), -1)` for the previous value.

**Dashboards** combine sheets with filters and **actions** (click a bar to filter other sheets, highlight, or go to a URL). **Parameters** let users switch a measure or set a value, for example a "what-if" discount rate.

## 3. Worked Example
ShopLite calculated fields (field names as they appear in the data source):

```text
// AOV
SUM([Total Amount]) / COUNTD([Order Id])

// Web Revenue
SUM(IF [Channel] = "web" THEN [Total Amount] END)

// First Order Date (LOD)
{ FIXED [Customer Id] : MIN([Order Date]) }

// New vs Returning (row level, uses the LOD above)
IF [Order Date] = [First Order Date] THEN "New" ELSE "Returning" END

// Revenue YoY % (table calculation, with YEAR(Order Date) on Columns)
(ZN(SUM([Total Amount])) - LOOKUP(ZN(SUM([Total Amount])), -1))
/ ABS(LOOKUP(ZN(SUM([Total Amount])), -1))

// Order Size Band
IF [Total Amount] < 25 THEN "Small"
ELSEIF [Total Amount] < 50 THEN "Medium"
ELSE "Large"
END
```

Building a view: drag `Order Date` to Columns (set to continuous month), `Total Amount` to Rows, `Channel` to Color: a line chart per channel appears. Drag `New vs Returning` to Color instead to see how much revenue comes from repeat buyers.

Worked numbers for the LOD: customer 1 ordered on 5 Jan, 20 Jan and 3 Mar. `{FIXED [Customer Id] : MIN([Order Date])}` returns 5 Jan on all three rows, so the first order is "New" and the other two are "Returning", even in a view that shows only March.

Comments start with `//` and are allowed in calculated fields.

## 4. Pitfalls
- **Aggregate vs non-aggregate errors.** "Cannot mix aggregate and non-aggregate arguments" appears when you write `[Total Amount] / SUM(...)`. Wrap both sides consistently or use an LOD.
- **Table calcs computing in the wrong direction.** Results depend on "Compute Using" (table across, down, specific dimensions). Always set it explicitly.
- **FIXED LODs ignore normal dimension filters.** They are computed before dimension filters. Add the filter to context if it should apply.
- **Averaging an average.** `AVG([AOV field])` is wrong when AOV is already a ratio. Compute ratios from sums.
- **Too many quick filters on a dashboard.** Each one runs a query and slows the dashboard. Use actions or fewer filters.

## 5. Try It
1. Write a calculated field for gross margin per line, assuming the data source joins `order_items` to `products`.
2. Write an LOD for each customer's total lifetime revenue.

<details><summary>Answer</summary>

1. `[Qty] * ([Unit Price] - [Cost])`, then `SUM()` it in the view.
2. `{ FIXED [Customer Id] : SUM([Total Amount]) }`
</details>

## 6. Recall
Q: What is the difference between discrete and continuous fields in Tableau?
A: Discrete (blue) fields create headers and categories; continuous (green) fields create axes.

Q: What does a FIXED LOD expression do?
A: It computes an aggregate at the specified dimension level regardless of the dimensions in the view.

Q: When are table calculations computed?
A: On the aggregated results already in the view, for example running totals, ranks and percent of total.

Q: Why does "cannot mix aggregate and non-aggregate arguments" appear?
A: A calculation combines row-level fields with aggregated ones; both sides must be at the same level.

@@ 3 | TOPIC | Qlik |  | NICE
# Qlik

## 1. In Simple Words
**Analogy: a library card catalogue that lights up.** Pick an author and every related book, shelf and year lights up green; everything unrelated turns grey. You see instantly not only what matches, but what doesn't, which is often the more interesting part.

| Lit-up catalogue | Qlik |
|---|---|
| Your choice | A selection (green) |
| Related items | Possible values (white) |
| Unrelated items | Excluded values (grey) |
| The wiring between cards | The associative engine linking all tables |

Qlik (Qlik Sense, and the older QlikView) is a BI platform built around an **associative engine**: every selection filters the whole data model, and the green/white/grey colouring shows what is related and what is excluded.

## 2. How It Works
**Associative model vs query-based tools.** In many tools a filter answers "show me rows matching X". Qlik also shows the **excluded** values. Select "app" channel, and the grey products are ones never bought through the app: a question you didn't have to write a query for.

**Selection states:**

| Colour | Meaning |
|---|---|
| Green | Selected |
| White | Possible (associated with the selection) |
| Light grey | Alternative (would be possible if this field's selection changed) |
| Dark grey | Excluded |

**Building an app:**

1. **Load script**: Qlik's own scripting language loads and transforms data. Tables are linked automatically by **field names that match**.
2. **Data model viewer**: check the links. Two tables sharing more than one field name create a **synthetic key**; usually rename fields to avoid it.
3. **Sheets and charts**: drag dimensions and measures; expressions use Qlik's chart functions.
4. **Set analysis**: a syntax for calculating over a set of records different from the current selection, for example last year regardless of the selected year.

**Products:** Qlik Sense (client-managed or Qlik Cloud), plus data integration tools. Product lines change (verify current version).

## 3. Worked Example
Load ShopLite tables in the script editor:

```text
orders:
LOAD
    order_id,
    customer_id,
    Date(Date#(order_date, 'YYYY-MM-DD')) AS order_date,
    Year(Date#(order_date, 'YYYY-MM-DD'))  AS order_year,
    Lower(Trim(channel)) AS channel,
    total_amount
FROM [lib://ShopLite/orders.csv]
(txt, utf8, embedded labels, delimiter is ',');

customers:
LOAD
    customer_id,
    country,
    segment
FROM [lib://ShopLite/customers.csv]
(txt, utf8, embedded labels, delimiter is ',');
```

`customer_id` appears in both tables, so Qlik links them automatically.

Chart expressions:

```text
Total revenue:            Sum(total_amount)
AOV:                      Sum(total_amount) / Count(DISTINCT order_id)
Revenue 2025:             Sum({<order_year = {2025}>} total_amount)
Web revenue, any channel selection:
                          Sum({<channel = {'web'}>} total_amount)
Revenue, all years (ignores year selection):
                          Sum({<order_year = >} total_amount)
Last year vs selected year:
                          Sum({<order_year = {$(=Max(order_year) - 1)}>} total_amount)
```

The `{< >}` part is set analysis: `order_year = {2025}` fixes the year; `order_year = ` clears any year selection; `$(=...)` is a dollar-sign expansion that computes a value first (the year before the latest selected year).

Using the associative view: select `country = DE` in a filter pane. The `segment` list shows "consumer" white and "business" dark grey, telling you instantly that ShopLite has no business customers in Germany.

## 4. Pitfalls
- **Synthetic keys and circular references.** Tables accidentally sharing several field names (`date`, `id`) link in unintended ways. Rename or qualify fields in the script.
- **Treating Qlik like SQL.** The power is in associations and exclusions; use filter panes and look at the grey values.
- **Overusing set analysis.** Many hard-coded sets make apps rigid. Use variables and keep selections meaningful.
- **Date fields as text.** Without `Date#()`/`Date()` conversion, dates sort alphabetically and time functions fail.
- **Ignoring load script performance.** Repeated loads from slow sources slow reloads; use QVD files (Qlik's fast storage format) for incremental loads.

## 5. Try It
1. Write a set analysis expression for revenue from the `app` channel in 2024.
2. A user selects "Kitchen" category and sees some customers in dark grey. What does that mean?

<details><summary>Answer</summary>

1. `Sum({<channel = {'app'}, order_year = {2024}>} total_amount)`
2. Those customers have never bought a Kitchen product (they are excluded by the selection), which could be a cross-sell target list.
</details>

## 6. Recall
Q: What makes Qlik's engine "associative"?
A: Every selection filters the whole model and shows related (white) and excluded (grey) values, not only matching rows.

Q: How does Qlik link tables in the data model?
A: Automatically, by fields with identical names.

Q: What is set analysis?
A: Syntax inside aggregation functions that calculates over a defined set of records, independent of the current selection.

Q: What is a synthetic key in Qlik?
A: An automatic composite key created when two tables share more than one field name, usually a sign the model needs fixing.

@@ 3 | TOPIC | Looker |  | NICE
# Looker

## 1. In Simple Words
**Analogy: a restaurant's master recipe book that every branch must use.** Whichever branch you visit, "house burger" is made the same way, because the recipe is written once centrally. Looker writes metric definitions once in code, so "revenue" means the same thing in every dashboard.

| Master recipe book | Looker |
|---|---|
| Written recipes | LookML files (views, models) |
| Head chef approves changes | Version control with Git, code review |
| Branch kitchens | Explores and dashboards |
| Customers ordering from a menu | Business users picking fields in an Explore |

Looker (part of Google Cloud) is a BI platform built on a **semantic layer**: developers define dimensions, measures and joins in **LookML**, and Looker generates SQL against the database. Note that **Looker Studio** (formerly Google Data Studio) is a different, lighter tool (verify current naming and packaging).

## 2. How It Works
**Architecture:**

1. **Connection** to a SQL database or warehouse (BigQuery, Snowflake, Redshift, PostgreSQL...). Looker doesn't store the data; it queries it in place.
2. **LookML project** in Git:
   - **View**: one table (or derived table); defines dimensions and measures.
   - **Model**: which views are joined and exposed as **Explores**.
3. **Explore**: users pick dimensions and measures; Looker writes the SQL, including joins.
4. **Looks and dashboards**: saved Explore queries and their visualisations.

**Why a semantic layer matters:** in many tools each report defines "revenue" its own way (with or without cancelled orders), and numbers disagree. In Looker the measure is defined once in LookML; change it there and every report updates.

| Feature | Looker |
|---|---|
| Logic lives in | LookML (code, in Git) |
| Data storage | In the database (no extract by default; caching and aggregate tables available) |
| Strength | Governed, consistent metrics; embedded analytics |
| Learning curve | Developers need SQL and LookML; end users just explore |

## 3. Worked Example
A ShopLite `orders` view and an Explore.

```text
# views/orders.view.lkml
view: orders {
  sql_table_name: shoplite.orders ;;

  dimension: order_id {
    primary_key: yes
    type: number
    sql: ${TABLE}.order_id ;;
  }

  dimension_group: order {
    type: time
    timeframes: [date, week, month, year]
    sql: ${TABLE}.order_date ;;
  }

  dimension: channel {
    type: string
    sql: ${TABLE}.channel ;;
  }

  dimension: is_completed {
    type: yesno
    sql: ${TABLE}.status <> 'cancelled' ;;
  }

  measure: total_revenue {
    type: sum
    sql: ${TABLE}.total_amount ;;
    filters: [is_completed: "yes"]
    value_format_name: usd
  }

  measure: order_count {
    type: count_distinct
    sql: ${order_id} ;;
  }

  measure: aov {
    type: number
    sql: ${total_revenue} / NULLIF(${order_count}, 0) ;;
    value_format_name: usd
  }
}

# models/shoplite.model.lkml
explore: orders {
  join: customers {
    type: left_outer
    sql_on: ${orders.customer_id} = ${customers.customer_id} ;;
    relationship: many_to_one
  }
}
```

(The `customer_id` dimension in `orders` and the `customers` view are defined the same way and omitted for space.) When a user picks `Order Month`, `Customers Country` and `Total Revenue`, Looker generates SQL roughly like:

```text
SELECT DATE_TRUNC(orders.order_date, MONTH) AS orders_order_month,
       customers.country AS customers_country,
       COALESCE(SUM(CASE WHEN orders.status <> 'cancelled' THEN orders.total_amount END), 0)
         AS orders_total_revenue
FROM shoplite.orders AS orders
LEFT JOIN shoplite.customers AS customers ON orders.customer_id = customers.customer_id
GROUP BY 1, 2
```

(Exact SQL depends on the database dialect.) Every dashboard that uses `total_revenue` excludes cancelled orders, because the rule lives in one place. Note: `aov` divides the filtered revenue by all orders, including cancelled ones; a real model should apply the same filter to `order_count`. Spotting that kind of mismatch is exactly what code review in a semantic layer is for.

## 4. Pitfalls
- **Confusing Looker with Looker Studio.** They are different products with different capabilities and pricing.
- **Wrong `relationship` in joins.** Declaring `one_to_one` when it is `many_to_one` breaks Looker's protection against fan-out (symmetric aggregates).
- **Missing primary keys.** Symmetric aggregates need `primary_key: yes` on each view.
- **Putting everything in one giant Explore.** Users get lost. Create focused Explores per business question.
- **Skipping Git workflow.** LookML changes go live for everyone; use development mode, review and validation before deploying.

## 5. Try It
1. Add a measure `customer_count` that counts distinct customers in the `orders` view.
2. Why does Looker need `relationship: many_to_one` in the join to customers?

<details><summary>Answer</summary>

1. `measure: customer_count { type: count_distinct sql: ${TABLE}.customer_id ;; }`
2. So Looker knows many orders map to one customer and can compute sums correctly (symmetric aggregates) without double counting when fields from both views are used.
</details>

## 6. Recall
Q: What is LookML?
A: Looker's modelling language for defining views, dimensions, measures, joins and explores in version-controlled code.

Q: What is the main benefit of Looker's semantic layer?
A: Metrics are defined once centrally, so every report uses the same logic.

Q: Does Looker store copies of the data?
A: Not by default; it generates SQL and queries the database directly, with optional caching and aggregate tables.

Q: What is an Explore in Looker?
A: A starting point defined in the model where users select dimensions and measures, and Looker writes the SQL including joins.

@@ 2 | MODULE | Programming Languages | Scripting for analysis | SHOULD
# Programming Languages

BI platforms cover most reporting, but some work is easier in code: automating a weekly report, cleaning messy files, statistics, forecasting, or charts no drag-and-drop tool offers. Think of BI tools as a well-equipped kitchen and programming as being able to build your own utensils when you need one.

- **Python** is the most common choice in BI and data teams: pandas for data, matplotlib/seaborn/plotly for charts, Jupyter notebooks, and scripts that run on a schedule. Power BI and Tableau can both run Python.
- **R** is strong in statistics and research, with the tidyverse (dplyr, ggplot2) and Shiny for interactive apps.

Learn Python first unless your team uses R. The Phase 4 cleaning topics already introduced pandas and dplyr; these topics zoom out to the language ecosystems and how they fit with BI tools.

@@ 3 | TOPIC | Python |  | SHOULD
# Python for BI

## 1. In Simple Words
**Analogy: a power drill with interchangeable bits.** The drill (Python) is general-purpose; the bits (libraries) make it a screwdriver, a sander or a hole saw. You learn one handle and swap bits for each job.

| Power drill | Python |
|---|---|
| The drill body | The Python language |
| Bits | Libraries: pandas, matplotlib, SQLAlchemy, statsmodels |
| A workbench | Jupyter notebook or VS Code |
| A timer switch | A scheduler that runs your script every Monday |

Python is a general programming language whose libraries make it a complete analytics toolkit: load data from anywhere, clean it, analyse it, chart it, and automate the whole thing.

## 2. How It Works
**The BI analyst's Python stack:**

| Job | Libraries |
|---|---|
| Tables | pandas (also Polars, DuckDB for speed) |
| Numbers | NumPy |
| Database access | SQLAlchemy, database drivers (psycopg, pyodbc), `pandas.read_sql` |
| Static charts | matplotlib, seaborn |
| Interactive charts / apps | plotly, Dash, Streamlit |
| Statistics / forecasting | SciPy, statsmodels, Prophet |
| Machine learning | scikit-learn |
| Excel output | openpyxl, XlsxWriter (`df.to_excel`) |
| APIs | requests |

**Where Python fits around BI tools:**

1. **Before the BI tool**: extract from APIs, clean files, build a table the dashboard reads.
2. **Inside the BI tool**: Power BI supports Python scripts in Power Query and Python visuals; Tableau connects to Python through TabPy. Both need setup and have limits in the cloud service (verify current version).
3. **Instead of the BI tool**: automated emailed reports, one-off deep dives, statistical tests, forecasts.

**Good practice:**

- Use **virtual environments** (`python -m venv .venv`) and a `requirements.txt` with pinned versions.
- Keep exploratory work in **notebooks**, move repeatable logic into **.py scripts** or functions.
- Never hard-code passwords; use environment variables or a secrets manager.
- Put code in **Git**.
- Schedule with cron, Windows Task Scheduler, or an orchestrator such as Airflow (see Phase 9).

## 3. Worked Example
A weekly ShopLite KPI script: read from a database, compute KPIs, save a chart and a CSV. Uses SQLite in memory so it runs anywhere.

```python
import sqlite3
import pandas as pd
import matplotlib.pyplot as plt

con = sqlite3.connect(":memory:")
con.executescript("""
CREATE TABLE orders (order_id INT, customer_id INT, order_date TEXT, status TEXT,
                     channel TEXT, total_amount REAL);
INSERT INTO orders VALUES
 (1, 10, '2025-06-02', 'delivered', 'web', 45.0),
 (2, 11, '2025-06-03', 'delivered', 'app', 30.0),
 (3, 10, '2025-06-05', 'cancelled', 'web', 60.0),
 (4, 12, '2025-06-06', 'delivered', 'web', 80.0),
 (5, 13, '2025-06-09', 'delivered', 'app', 25.0),
 (6, 11, '2025-06-10', 'delivered', 'web', 55.0),
 (7, 14, '2025-06-12', 'delivered', 'app', 40.0);
""")

orders = pd.read_sql("SELECT * FROM orders WHERE status <> 'cancelled'", con,
                     parse_dates=["order_date"])
weekly = (orders.set_index("order_date")
                .resample("W-SUN")
                .agg({"total_amount": "sum", "order_id": "count", "customer_id": "nunique"})
                .rename(columns={"total_amount": "revenue", "order_id": "orders",
                                 "customer_id": "customers"}))
weekly["aov"] = (weekly["revenue"] / weekly["orders"]).round(2)
print(weekly.to_string())

weekly.to_csv("weekly_kpis.csv")
ax = weekly["revenue"].plot(kind="bar", color="#257de0", figsize=(4, 3), rot=0)
ax.set_xticklabels([d.strftime("%d %b") for d in weekly.index])
ax.set_title("Weekly revenue (completed orders)")
plt.tight_layout()
plt.savefig("weekly_revenue.png", dpi=150)
```

Output:

```text
            revenue  orders  customers    aov
order_date                                   
2025-06-08    155.0       3          3  51.67
2025-06-15    120.0       3          3  40.00
```

`resample("W-SUN")` groups into weeks ending Sunday (labelled by the week's last day). The cancelled order is filtered in SQL, close to the data. Swap `sqlite3.connect(":memory:")` for a real database connection and schedule the script, and the KPI pack builds itself each Monday.

## 4. Pitfalls
- **Notebook-only work.** Cells run out of order give results nobody can reproduce. "Restart and run all" before sharing; move repeated logic to scripts.
- **Pulling whole tables into pandas.** `SELECT *` on 200 million rows exhausts memory. Filter and aggregate in SQL first.
- **Unpinned libraries.** A pandas upgrade can change behaviour. Pin versions in `requirements.txt`.
- **Credentials in code.** Committed passwords leak. Use environment variables.
- **Rebuilding a BI tool in Python.** For shared, interactive dashboards with security, a BI platform is usually the better choice; use Python where it adds something.

## 5. Try It
1. Change the script to show revenue per channel per week.
2. Where would you run this script so it executes every Monday at 7:00?

<details><summary>Answer</summary>

1. `orders.groupby([pd.Grouper(key="order_date", freq="W-SUN"), "channel"])["total_amount"].sum().unstack(fill_value=0)`
2. On a server or VM with cron (`0 7 * * 1 python weekly_kpis.py`), Windows Task Scheduler, or an orchestrator such as Airflow; in the cloud, a scheduled function or job.
</details>

## 6. Recall
Q: Which Python library is the core tool for tabular data?
A: pandas.

Q: Name two ways Python integrates with BI tools.
A: Power BI runs Python scripts in Power Query and Python visuals; Tableau connects to Python via TabPy.

Q: Why filter and aggregate in SQL before loading into pandas?
A: It moves less data and avoids running out of memory, since pandas holds data in RAM.

Q: How do you keep a Python analysis reproducible?
A: Use a virtual environment with pinned versions, scripts in Git, and notebooks that run top to bottom.

@@ 3 | TOPIC | R |  | NICE
# R for BI

## 1. In Simple Words
**Analogy: a specialist laboratory.** A general workshop can build almost anything, but a lab is set up for experiments and measurement, with instruments ready on the bench. R was built by statisticians for statistics, so analysis and charts are first-class from the start.

| Laboratory | R |
|---|---|
| Lab instruments | Built-in statistics: tests, models, distributions |
| Lab notebook | R Markdown / Quarto reports |
| Standard lab equipment set | The tidyverse (dplyr, ggplot2, tidyr, readr) |
| Display window for results | Shiny interactive apps |

R is a language for statistics and data analysis. In BI it shines for statistical work, publication-quality charts (ggplot2), and reproducible reports that mix code, text and charts.

## 2. How It Works
**The ecosystem:**

| Job | Package |
|---|---|
| Data manipulation | dplyr, tidyr (see *dplyr* in Phase 4) |
| Import | readr (CSV), readxl (Excel), DBI + odbc (databases) |
| Charts | ggplot2 (grammar of graphics), plotly (interactive) |
| Reports | R Markdown, Quarto (render to HTML, PDF, Word, slides) |
| Apps | Shiny |
| Statistics | base R `lm()`, `t.test()`, `glm()`; forecast and fable for time series |
| IDE | RStudio / Posit, also VS Code |

**The grammar of graphics (ggplot2).** A chart is built from layers:

1. `data`: the data frame.
2. `aes()`: aesthetic mappings, which column goes to x, y, colour, size.
3. `geom_*()`: the mark type (`geom_col`, `geom_line`, `geom_point`, `geom_histogram`).
4. Optional: `facet_wrap()` for small multiples, `scale_*()` for axes and colours, `labs()` for titles, `theme_*()` for look.

The same grammar idea underlies Tableau's drag-and-drop and Python's plotnine and Vega-Lite.

**R and BI tools:** Power BI supports R scripts and R visuals (with limits in the service); Tableau connects through Rserve. Quarto and Shiny are often used for analysis that dashboards can't host (verify current version for integration details).

**R vs Python:** both can do the full analytics job. R has deeper statistics packages and ggplot2; Python is more general (automation, APIs, ML engineering) and more common in BI job adverts. Many teams use both.

## 3. Worked Example
Monthly ShopLite revenue by channel with dplyr and ggplot2. (R is not part of this plan's test setup; the code uses standard tidyverse functions, so check it in RStudio or Posit Cloud.)

```r
library(dplyr)
library(ggplot2)

orders <- tibble(
  order_date   = as.Date(c("2025-01-10", "2025-01-22", "2025-02-05", "2025-02-18",
                           "2025-03-03", "2025-03-25", "2025-04-08", "2025-04-19")),
  channel      = c("web", "app", "web", "app", "web", "app", "web", "app"),
  total_amount = c(1200, 300, 1150, 420, 1100, 610, 1180, 790)
)

monthly <- orders |>
  mutate(month = as.Date(format(order_date, "%Y-%m-01"))) |>
  group_by(month, channel) |>
  summarise(revenue = sum(total_amount), .groups = "drop")

print(monthly)

p <- ggplot(monthly, aes(x = month, y = revenue, colour = channel)) +
  geom_line(linewidth = 1) +
  geom_point() +
  scale_colour_manual(values = c(web = "#b5b5b5", app = "#257de0")) +
  scale_y_continuous(limits = c(0, NA), labels = scales::dollar) +
  labs(title = "App revenue grew 163% from January to April",
       x = NULL, y = NULL, colour = NULL) +
  theme_minimal()

ggsave("monthly_revenue.png", p, width = 6, height = 3, dpi = 150)
```

Expected `monthly`: 8 rows, for example 2025-01-01 app 300, 2025-01-01 web 1200, ..., 2025-04-01 web 1180, the same numbers as the Python version in *Lineplot*. In a Quarto document (`.qmd`), put this code in a chunk with a short paragraph above it, render, and you have a reproducible HTML report.

## 4. Pitfalls
- **Factor surprises.** Text columns used as factors sort alphabetically; months then appear as Apr, Feb, Jan. Use real dates or set factor levels.
- **`group_by` without `ungroup`.** Later operations run per group. Use `.groups = "drop"` or `ungroup()`.
- **Mixing base R plots and ggplot2.** They work differently. Pick ggplot2 for consistency.
- **Package version drift.** Use `renv` to lock package versions per project.
- **Choosing R alone in a Python team.** Handover becomes hard. Match the team's language for shared work.

## 5. Try It
1. Change the ggplot to show one small panel per channel instead of two coloured lines.
2. Which R tool would you use to give a manager an interactive app where they choose a country and see its revenue trend?

<details><summary>Answer</summary>

1. Remove `colour = channel` from `aes()` and add `+ facet_wrap(~ channel)`.
2. Shiny, with a `selectInput` for country and a `renderPlot` for the chart (or Quarto with Shiny components).
</details>

## 6. Recall
Q: What are the three core parts of a ggplot2 chart?
A: Data, aesthetic mappings (aes) and a geom layer.

Q: What are R Markdown and Quarto used for?
A: Reproducible reports that combine code, results, charts and text, rendered to HTML, PDF, Word or slides.

Q: What is Shiny?
A: An R framework for building interactive web apps and dashboards.

Q: When might you choose R over Python in BI?
A: For heavy statistical work, ggplot2 charts, or when the team already works in R.

@@ 2 | MODULE | Cloud Computing | Cloud foundations for BI | SHOULD
# Cloud Computing

Most BI data now lives in the cloud: orders stream from web apps into cloud databases, land in cloud storage, and are queried in cloud data warehouses that Power BI, Tableau and Looker connect to. Think of it as the shift from every household running its own generator to plugging into the electricity grid: you use what you need and pay for it, and someone else runs the power station.

This section gives a BI analyst enough cloud knowledge to work with data engineers and make sensible cost and performance choices:

- **Cloud Computing Basics**: service models (IaaS, PaaS, SaaS), pay-as-you-go pricing, regions and security responsibilities.
- **Cloud data warehouses**: Snowflake, BigQuery, Redshift and others; why they are fast and how their pricing affects the queries you write.
- **Providers: AWS, GCP, Azure**: the main services each offers for data and BI, mapped side by side.

Prices and product names change quickly, so treat any figures as examples and check current pages.

@@ 3 | TOPIC | Cloud Computing Basics |  | SHOULD
# Cloud Computing Basics

## 1. In Simple Words
**Analogy: renting versus owning a car.** Owning means buying up front, insuring, repairing and parking it even when unused. Renting or ride-hailing means paying only for trips; someone else maintains the fleet, and you can get a van for one day when you move house.

| Car | Cloud |
|---|---|
| Buying a car | Buying servers for your own data centre (on-premises) |
| Car rental | IaaS: rent virtual machines, you drive |
| Taxi | PaaS: managed database, you choose the destination |
| Bus ticket to a fixed route | SaaS: ready-made software like Power BI Service |
| Van for one day | Elastic scaling for month-end peaks |

Cloud computing means renting computing resources (servers, storage, databases, software) over the internet from a provider, paying for what you use, and scaling up or down in minutes.

## 2. How It Works
**Service models:**

| Model | You manage | Provider manages | BI example |
|---|---|---|---|
| IaaS (Infrastructure) | OS, software, data | Hardware, network, virtualisation | A VM running PostgreSQL that you patch |
| PaaS (Platform) | Data, schema, queries | Servers, OS, database engine, backups | Managed PostgreSQL, BigQuery, Snowflake |
| SaaS (Software) | Your content and users | Everything else | Power BI Service, Tableau Cloud, Looker |

**Key characteristics:**

- **On-demand and self-service**: create a database in minutes from a web console.
- **Elasticity**: add compute for a heavy month-end query, release it after.
- **Pay-as-you-go**: billed per second/hour of compute, per GB stored, per TB scanned, per GB transferred out. Reserved or committed-use discounts trade flexibility for lower prices.
- **Regions and availability zones**: data centres in many locations. Choose a region close to users and compliant with data-residency rules (for example keeping EU customer data in the EU under GDPR).
- **Managed services**: backups, high availability and patching done by the provider.

**Shared responsibility model.** The provider secures the cloud (hardware, facilities, core services); you secure what you put in it (who has access, encryption settings, public sharing). Most cloud data leaks come from customer misconfiguration, such as a storage bucket accidentally made public.

**Cost concepts a BI analyst meets:**

| Cost driver | Typical BI cause | Control |
|---|---|---|
| Compute time | Warehouse running all day for a few queries | Auto-suspend, right-size |
| Data scanned | `SELECT *` on huge tables | Select only needed columns, partition filters |
| Storage | Many copies of the same data | Retention rules, cheaper storage tiers |
| Egress (data out) | Exporting big extracts out of the cloud | Keep BI tool and data in the same cloud/region |

## 3. Worked Example
ShopLite runs reporting on one on-premises server and is considering the cloud. A simplified comparison with illustrative, made-up prices (real prices vary by provider and region; check current pricing):

| | On-premises server | Cloud managed warehouse |
|---|---|---|
| Up-front cost | $12,000 server, replaced every 4 years | $0 |
| Monthly running cost | $250 power, space, admin time | Compute: 3 hours/day × 30 days × $4/hour = $360; storage: 500 GB × $0.025 = $12.50 |
| Month-end peak | Reports take 40 minutes | Scale up for 2 hours, extra $16 |
| Monthly total | $12,000 / 48 + $250 = $500 | about $360 + $12.50 + $16 = $388.50 |

The cloud wins here because compute only runs 3 hours a day and auto-suspends otherwise. If the warehouse were left running 24/7 (24 × 30 × $4 = $2,880 per month), the cloud would cost almost six times more. The lesson for analysts: the cloud is cheap when used deliberately and expensive when left on.

## 4. Pitfalls
- **"The cloud is always cheaper."** Not when resources run idle or queries scan everything. Set budgets, alerts and auto-suspend.
- **Ignoring data residency.** Storing EU personal data in another region may break GDPR or contracts. Pick regions deliberately.
- **Assuming the provider handles security.** Access rights and public sharing settings are your responsibility.
- **Egress surprises.** Moving large data out of a cloud costs money. Keep BI tools close to the data.
- **Lock-in blindness.** Proprietary features make switching hard. That can be fine, but decide knowingly.

## 5. Try It
1. Classify as IaaS, PaaS or SaaS: (a) Tableau Cloud, (b) an Amazon EC2 VM running MySQL you installed, (c) Google BigQuery.
2. Using the example's prices, what would ShopLite pay per month if compute ran 8 hours a day?

<details><summary>Answer</summary>

1. (a) SaaS, (b) IaaS, (c) PaaS (some describe serverless warehouses as SaaS-like; the key point is that you manage only data and queries).
2. 8 × 30 × $4 = $960 compute + $12.50 storage + $16 peak = $988.50.
</details>

## 6. Recall
Q: What is the difference between IaaS, PaaS and SaaS?
A: IaaS rents infrastructure you manage, PaaS provides a managed platform where you handle data and code, and SaaS delivers ready-to-use software.

Q: What is the shared responsibility model?
A: The provider secures the underlying cloud; the customer secures their data, access and configuration.

Q: Name three cloud cost drivers relevant to BI.
A: Compute time, data scanned by queries, storage, and data egress.

Q: Why does region choice matter?
A: It affects latency and data-residency compliance, such as keeping EU personal data in the EU.

@@ 3 | TOPIC | Cloud data warehouses |  | SHOULD
# Cloud data warehouses

## 1. In Simple Words
**Analogy: a huge library where the books (storage) and the reading-room staff (compute) are separate.** On a quiet day two librarians fetch books; during exams you hire fifty temporary helpers for a few hours, then send them home. The books stay on the shelves either way.

| Library | Cloud data warehouse |
|---|---|
| Book stacks | Storage (cheap, durable, shared) |
| Librarians | Compute clusters / virtual warehouses / slots |
| Hiring extra helpers for exams | Scaling compute for a peak |
| Books shelved by subject | Columnar storage and partitions, so only relevant data is read |
| Paying staff by the hour | Paying for compute time or data scanned |

A cloud data warehouse is a managed analytical database that stores large volumes of data and answers aggregate queries fast. It is the usual source for Power BI, Tableau and Looker in modern companies.

## 2. How It Works
**Why they are fast for analytics:**

| Feature | What it means | Why it helps |
|---|---|---|
| Columnar storage | Data stored by column, not row | `SUM(total_amount)` reads one column, not whole rows; columns compress well |
| Massively parallel processing (MPP) | Work split across many nodes | Big scans finish quickly |
| Separation of storage and compute | Scale each independently | Many teams query the same data without competing |
| Partitioning / clustering | Data organised by date or key | Queries filtered on the partition column skip most data ("pruning") |
| Result caching | Repeated identical queries return instantly | Dashboards refresh cheaply |

**Main products** (features and pricing models change; verify current version):

| Product | Provider | Pricing model (broadly) | Notes |
|---|---|---|---|
| Snowflake | Independent, runs on AWS, Azure, GCP | Credits per second of virtual warehouse runtime + storage | Auto-suspend/resume, zero-copy cloning, data sharing |
| BigQuery | Google Cloud | On-demand per TB scanned, or capacity (slots) + storage | Serverless; partitioned and clustered tables |
| Amazon Redshift | AWS | Provisioned nodes or Redshift Serverless (per compute unit-hour) | Integrates with S3 and the AWS ecosystem |
| Azure Synapse / Microsoft Fabric Warehouse | Microsoft | Capacity-based (Fabric) or pools | Tight integration with Power BI |
| Databricks SQL | Independent, on all three clouds | Per DBU (compute unit) | Lakehouse on open table formats (Delta Lake) |

**OLTP vs OLAP:** ShopLite's app database (OLTP) handles many small writes ("insert this order"). The warehouse (OLAP) handles fewer, large reads ("revenue by month by country for 3 years"). Reporting directly on the app database slows the shop; data is copied to the warehouse by ETL/ELT (Phase 9).

**Writing cost-aware queries:**

1. Select only the columns you need (columnar engines charge or work by columns read).
2. Filter on the partition column (usually a date).
3. Pre-aggregate for dashboards (summary tables or materialised views).
4. Use `LIMIT` for previews only where the engine actually reduces scanning; in BigQuery, `LIMIT` does **not** reduce bytes scanned on a normal table.

## 3. Worked Example
ShopLite's `order_items` table in BigQuery is 2 TB, partitioned by `order_date` and holding 4 years of data spread evenly. The table has 10 columns of similar size. Compare two queries (BigQuery SQL):

```text
-- Query A
SELECT *
FROM shoplite.order_items_wide
WHERE category = 'Kitchen';

-- Query B
SELECT order_date, SUM(qty * unit_price) AS revenue
FROM shoplite.order_items_wide
WHERE order_date >= '2025-01-01' AND order_date < '2025-04-01'
  AND category = 'Kitchen'
GROUP BY order_date;
```

Estimated bytes scanned:

| | Columns read | Partitions read | Data scanned |
|---|---|---|---|
| A | 10 of 10 | all (no date filter) | 2 TB |
| B | 4 of 10 (order_date, qty, unit_price, category) | 3 months of 48 | 2 TB × 4/10 × 3/48 = 0.05 TB = 50 GB |

With on-demand pricing at an illustrative $6 per TB (check the current rate), Query A costs about $12 every time it runs; Query B about $0.30. If Query A sits behind a dashboard refreshed hourly, that's roughly $8,600 a month. BigQuery shows the estimated bytes before you run a query; check it.

## 4. Pitfalls
- **`SELECT *` habits.** In columnar warehouses every extra column costs time or money. Name the columns.
- **Leaving compute running.** A Snowflake warehouse without auto-suspend bills while idle. Set short auto-suspend times.
- **Filtering on a function of the partition column.** `WHERE EXTRACT(YEAR FROM order_date) = 2025` may block pruning in some engines. Filter on the raw column range.
- **Dashboards on raw detail tables.** Every visual scans billions of rows. Build aggregated tables for dashboards.
- **Treating the warehouse like an app database.** Row-by-row updates and single-row lookups are slow and expensive there.

## 5. Try It
1. In the example, how much data would Query B scan if it covered the full year 2025 instead of one quarter?
2. Why can 50 analysts query Snowflake at the same time without slowing down the nightly load job?

<details><summary>Answer</summary>

1. 2 TB × 4/10 × 12/48 = 0.2 TB (200 GB).
2. Storage and compute are separate: the load job and the analysts can use different virtual warehouses reading the same stored data, so they don't compete for compute.
</details>

## 6. Recall
Q: Why is columnar storage fast for analytics?
A: Queries read only the columns they need, and columns compress well, so aggregates over a few columns scan far less data.

Q: What is partition pruning?
A: When a query filters on the partition column, the engine skips partitions that cannot match, scanning less data.

Q: What does separation of storage and compute allow?
A: Scaling and paying for each independently, and letting many workloads query the same data without competing.

Q: Name three cloud data warehouses.
A: Snowflake, Google BigQuery and Amazon Redshift (also Microsoft Fabric/Synapse and Databricks SQL).

@@ 3 | TOPIC | Providers: AWS, GCP, Azure |  | SHOULD
# Providers: AWS, GCP, Azure

## 1. In Simple Words
**Analogy: three big supermarket chains.** They sell mostly the same things under different brand names; one is famous for its bakery, another for its wine section. Once you know what you need ("bread", "milk"), finding it in any chain is easy.

| Supermarkets | Cloud providers |
|---|---|
| Chains | AWS, Google Cloud (GCP), Microsoft Azure |
| Same product, different brand | Same service type, different name (S3 / Cloud Storage / Blob Storage) |
| Bakery famous at one chain | Each provider's strength (BigQuery, Power BI integration, breadth) |
| Shopping list | The BI architecture you need |

The three largest public cloud providers offer similar building blocks for data and BI. Learn the categories, then map the names.

## 2. How It Works
**Service mapping for BI** (names change; verify current version):

| Need | AWS | Google Cloud | Azure / Microsoft |
|---|---|---|---|
| Object storage (data lake) | Amazon S3 | Cloud Storage | Azure Blob Storage / Data Lake Storage Gen2, OneLake (Fabric) |
| Managed relational DB (OLTP) | Amazon RDS, Aurora | Cloud SQL, AlloyDB | Azure SQL Database, Azure Database for PostgreSQL/MySQL |
| Data warehouse | Amazon Redshift | BigQuery | Microsoft Fabric Warehouse, Azure Synapse Analytics |
| Query files in the lake with SQL | Amazon Athena | BigQuery external tables | Fabric Lakehouse SQL endpoint, Synapse serverless SQL |
| ETL / data integration | AWS Glue | Dataflow, Data Fusion | Azure Data Factory, Fabric Data Factory |
| Streaming | Kinesis, Amazon MSK | Pub/Sub | Event Hubs |
| Orchestration (Airflow) | Amazon MWAA | Cloud Composer | Data Factory, Fabric workflows |
| BI tool | Amazon QuickSight | Looker, Looker Studio | Power BI |
| Machine learning | SageMaker | Vertex AI | Azure Machine Learning |
| Identity and access | IAM | Cloud IAM | Microsoft Entra ID (formerly Azure AD) |

**Typical strengths** (generalisations, not rules):

| Provider | Often chosen because |
|---|---|
| AWS | Largest service catalogue and market share; mature ecosystem |
| Google Cloud | BigQuery (serverless analytics), strong data and ML tooling, Looker |
| Azure | Microsoft 365 / Entra ID integration; Power BI and Fabric; common in enterprises already on Microsoft |

**Many companies are multi-cloud** (for example Salesforce and Google Analytics data in GCP, ERP on Azure) and use tools that run on all three, such as Snowflake, Databricks, dbt, Tableau and Fivetran.

**What a BI analyst needs to know:** which warehouse holds the data, how your BI tool connects (connector, gateway, credentials), the region and residency rules, and how queries are billed. You rarely configure the infrastructure yourself.

## 3. Worked Example
ShopLite's three-stage BI architecture on each cloud:

| Stage | AWS | GCP | Azure |
|---|---|---|---|
| 1. Raw files from the shop app and ad platforms land in | S3 bucket `shoplite-raw` | Cloud Storage bucket | Data Lake Storage / OneLake |
| 2. Loaded and modelled into | Redshift (with dbt) | BigQuery (with dbt) | Fabric Warehouse (with dbt or Data Factory) |
| 3. Dashboards in | QuickSight or Tableau | Looker / Looker Studio | Power BI |

Decision scenario: ShopLite already uses Microsoft 365, staff log in with Microsoft accounts, and the marketing team builds reports in Power BI. Azure with Fabric keeps sign-in, security and Power BI in one ecosystem, which reduces setup work. If instead the marketing data was already flowing into BigQuery from Google Analytics and Google Ads, GCP would avoid moving data across clouds, and Power BI could still connect to BigQuery with its connector.

The point is not that one provider is "best", but that existing tools, skills, data location and contracts usually decide.

## 4. Pitfalls
- **Memorising names without categories.** Learn "object storage, warehouse, ETL, BI" first; names are easy to map later.
- **Choosing a cloud by brand preference.** Existing contracts, data location, skills and compliance matter more.
- **Ignoring cross-cloud data transfer.** Querying data in one cloud from a BI tool in another adds egress cost and latency.
- **Assuming equal features.** Similar services differ in pricing models, SQL dialects and limits. Check documentation for the specific service.
- **Outdated names.** Azure AD became Microsoft Entra ID; Data Studio became Looker Studio. Check current names before writing documentation.

## 5. Try It
1. Name the object storage, warehouse and native BI tool on each of the three providers.
2. ShopLite's data team wants to query CSV files in their data lake with SQL without loading them into a warehouse. Which service would they use on AWS?

<details><summary>Answer</summary>

1. AWS: S3, Redshift, QuickSight. GCP: Cloud Storage, BigQuery, Looker (or Looker Studio). Azure: Blob/Data Lake Storage (or OneLake), Fabric Warehouse/Synapse, Power BI.
2. Amazon Athena, which runs SQL directly on files in S3 (charged by data scanned).
</details>

## 6. Recall
Q: What is the data warehouse service on AWS, GCP and Azure?
A: Amazon Redshift, Google BigQuery, and Microsoft Fabric Warehouse or Azure Synapse Analytics.

Q: What is the object storage service on each provider?
A: Amazon S3, Google Cloud Storage, and Azure Blob Storage / Data Lake Storage.

Q: Which BI tool is native to each provider?
A: Amazon QuickSight, Looker (and Looker Studio) on Google Cloud, and Power BI for Microsoft.

Q: What usually decides the choice of cloud provider?
A: Existing tools and contracts, where the data already lives, team skills and compliance requirements.
