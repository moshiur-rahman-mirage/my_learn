@@ 1 | MODULE | Phase 7 — BI Techniques | Advanced analytical techniques |
# Phase 7: BI Techniques

Phases 1–6 taught you to collect, clean, query and chart data. This phase adds the techniques that answer harder questions: "Is revenue really growing, or is it just Christmas?", "Did the new checkout page actually work?", "Do customers who joined in January stick around?" and "Can we predict who will buy again?"

Three sections build on each other:

1. **Time Series Analysis**: split a metric over time into seasonality, trend and noise, then forecast it.
2. **Experimentation**: A/B tests that prove cause and effect, and cohort analysis that tracks groups over time.
3. **Basic Machine Learning**: the three families of ML (supervised, unsupervised, reinforcement) at the level a BI analyst needs: what each one does, when to ask a data scientist, and how to judge the output.

All examples use **ShopLite**, the fictional online home-goods store, with its `orders`, `order_items`, `customers`, `products` and `marketing_spend` tables. The Python examples use only the standard library so you can run them anywhere; in a real job you would use pandas, statsmodels or scikit-learn for the same ideas.

@@ 2 | MODULE | Time Series Analysis |  | MUST
# Time Series Analysis

A time series is one metric measured at regular intervals: daily orders, weekly sessions, monthly revenue. Most business questions about "how are we doing?" are time series questions, and most mistakes come from reading one month in isolation.

**Shared analogy: the tide and the sea level.** Waves come and go every few seconds (noise). The tide rises and falls on a schedule (seasonality). Under both, the sea level may be slowly rising (trend). To know whether the sea is really rising, you have to look past the waves and the tide.

The three topics follow that order: **Seasonality** (the repeating pattern), **Trends** (the long-run direction) and **Forecasting** (using both to predict the next periods and checking how wrong you were). Together they let you say "Q4 revenue was up 15% on last Q4, and the underlying trend is about +3% a quarter" instead of "Q4 was our best quarter ever!"

@@ 3 | TOPIC | Seasonality |  | MUST
# Seasonality

## 1. In Simple Words
**Analogy: an ice-cream van's year.** The van sells more in July than January every single year. Nobody celebrates July or panics in January, because the pattern repeats on the calendar.

| Ice-cream van | Seasonality in BI |
|---|---|
| Summer peak, winter dip | A pattern that repeats at a fixed period (week, month, quarter, year) |
| "Good for a January" | Comparing a period with the same period in earlier cycles |
| Knowing July is always 2x January | A seasonal index |

Seasonality is a pattern tied to the calendar that repeats with a known period. ShopLite sells far more in Q4 (holiday gifts) and more on weekends. If you ignore it, every November looks like a triumph and every January looks like a crisis.

## 2. How It Works
**Common periods in e-commerce**

| Period | Example at ShopLite | Typical cause |
|---|---|---|
| Day of week | Sunday evening peak | When people browse at home |
| Month of year | November–December peak | Holidays, Black Friday |
| Pay cycle | Spike after the 1st and the 25th | Salaries |
| Event | Spring home-refresh sale | Marketing calendar |

**Detecting it**
- Plot the series with one line per year on a shared month axis ("seasonal plot"). Lines that rise and fall together show seasonality.
- Group by the period (`strftime('%w', order_date)` for weekday, `strftime('%m', ...)` for month) and compare averages.
- Look at the autocorrelation: a strong correlation at lag 7 (daily data) or lag 12 (monthly) points to weekly or yearly cycles.

**Seasonal index (multiplicative)**
`index for period p = average value in period p / overall average`

An index of 1.45 for Q4 means Q4 is typically 45% above an average quarter. Indexes should average to 1.

**Additive vs multiplicative**
- Additive: Q4 is "+40k above normal" every year. Use when the swing stays the same size as the business grows.
- Multiplicative: Q4 is "+45% above normal". Use when the swing grows with the business, which is normal for revenue.

**Removing it (deseasonalising)**
`deseasonalised value = actual / seasonal index` (multiplicative) or `actual − seasonal effect` (additive). This gives you a series where a real change stands out.

**Comparisons that respect seasonality**
- Year over year (YoY): this November vs last November.
- Same weekday: this Sunday vs the average of the last four Sundays.
- Deseasonalised month over month.

## 3. Worked Example
ShopLite's quarterly revenue in thousands of USD for 2024–2025:

```python
revenue = {
    "2024-Q1": 80, "2024-Q2": 90, "2024-Q3": 85, "2024-Q4": 145,
    "2025-Q1": 92, "2025-Q2": 104, "2025-Q3": 97, "2025-Q4": 167,
}
by_q = {}
for period, value in revenue.items():
    by_q.setdefault(period[-2:], []).append(value)

overall = sum(revenue.values()) / len(revenue)
for q, vals in sorted(by_q.items()):
    index = (sum(vals) / len(vals)) / overall
    print(q, round(index, 2))

idx_q4 = (sum(by_q["Q4"]) / 2) / overall
print("2025-Q4 deseasonalised:", round(revenue["2025-Q4"] / idx_q4, 1))
```

Output:

```text
Q1 0.8
Q2 0.9
Q3 0.85
Q4 1.45
2025-Q4 deseasonalised: 115.1
```

The overall average is 860 / 8 = 107.5. Q4 averages 156, so its index is 156 / 107.5 = 1.45. The 167k in 2025-Q4 looks huge, but deseasonalised it is 115.1k, a solid quarter, not a miracle. The honest headline is "2025-Q4 was 15% above 2024-Q4 (167 vs 145)".

## 4. Pitfalls
- **Month over month on seasonal data.** "January revenue fell 45%" is just the calendar. Compare YoY or deseasonalise first.
- **Too little history.** One year cannot separate seasonality from a one-off event. You need at least two full cycles, ideally three or more.
- **Moving holidays.** Easter, Ramadan, Diwali and Black Friday move between dates or weeks. Align on the event, not the date.
- **Different numbers of weekends.** A month with five Saturdays beats one with four. Compare per-day averages or same-weekday counts.
- **Using additive when the swing grows.** If Q4 is +45% every year, an additive model underestimates future peaks.

## 5. Try It
1. Using the indexes above, what revenue would you expect in 2026-Q1 if the deseasonalised level is 120k?
2. Write the SQLite query that returns ShopLite's average daily revenue by weekday from `orders` (completed only).

<details><summary>Answer</summary>

1. 120 × 0.80 = 96k.
2. Aggregate to days first, then average by weekday. (Days with zero orders are missing from `daily`; join to a calendar table if they should count as 0.)

```sql
WITH daily AS (
  SELECT order_date, SUM(total_amount) AS revenue
  FROM orders
  WHERE status = 'completed'
  GROUP BY order_date
)
SELECT strftime('%w', order_date) AS weekday_0_is_sunday,
       ROUND(AVG(revenue), 2)     AS avg_daily_revenue
FROM daily
GROUP BY weekday_0_is_sunday
ORDER BY weekday_0_is_sunday;
```
</details>

## 6. Recall
Q: What is seasonality?
A: A pattern in a time series that repeats at a fixed, known calendar period, such as weekly or yearly.

Q: How do you compute a multiplicative seasonal index?
A: Divide the average value for that period by the overall average; 1.45 means 45% above a typical period.

Q: When do you choose a multiplicative over an additive seasonal model?
A: When the size of the seasonal swing grows with the level of the series, as revenue usually does.

Q: Why is month-over-month a poor comparison for seasonal data?
A: The change mostly reflects the calendar; year-over-year or deseasonalised figures show the real change.

@@ 3 | TOPIC | Trends |  | MUST
# Trends

## 1. In Simple Words
**Analogy: a child's height chart on the door frame.** Day to day the child seems the same height (noise), and some years they shoot up faster (growth spurts), but the marks on the frame show a clear upward direction over years.

| Height chart | Trend analysis |
|---|---|
| Marks over the years | Long-run direction of the metric |
| Wobbly daily measurements | Noise you smooth away |
| Growth spurt | Change in the slope (a break in trend) |

A trend is the long-run direction of a metric once seasonality and noise are set aside. It answers "is the business actually growing, flat or shrinking, and how fast?"

## 2. How It Works
**Ways to see a trend**

| Method | What it does | Good for |
|---|---|---|
| Moving average (MA) | Average of the last *k* periods | Smoothing noise in dashboards |
| Rolling 12-month total | Sum of the last 12 months | Removing yearly seasonality completely |
| YoY growth | (this period − same period last year) / last year | Seasonal businesses |
| Linear regression | Fits `y = a + b·t`; slope *b* is growth per period | Quantifying the trend |
| CAGR | `(end / start)^(1 / years) − 1` | Multi-year growth rate |

**Moving averages in SQL** use a window frame:
`AVG(revenue) OVER (ORDER BY month ROWS BETWEEN 2 PRECEDING AND CURRENT ROW)` is a trailing 3-month MA. A trailing MA lags behind turns in the data; a centred MA (one before, one after) does not lag but cannot be computed for the latest period.

**Choosing the window**: match it to the seasonality. A 7-day MA removes weekday patterns from daily data; a 12-month MA removes yearly patterns from monthly data. A window that is not a multiple of the cycle leaves part of the pattern in.

**Linear vs exponential trend**: a linear trend adds the same amount each period (+4k a month). An exponential trend grows by the same percentage (+3% a month). Plot on a log scale: an exponential trend becomes a straight line.

**Trend breaks**: a price change, a new marketing channel or a tracking bug can change the slope suddenly. Annotate known events on the chart and fit separate trends before and after.

**Is the trend real?** Short series with lots of noise can show a slope by chance. Check the size of the slope against the noise, and prefer more periods before calling a direction.

## 3. Worked Example
ShopLite monthly revenue (thousands) for January–July 2025, with a 3-month moving average and month-over-month change:

```sql
SELECT month,
       revenue,
       ROUND(AVG(revenue) OVER (
             ORDER BY month
             ROWS BETWEEN 2 PRECEDING AND CURRENT ROW), 1) AS ma_3m,
       ROUND(100.0 * (revenue - LAG(revenue) OVER (ORDER BY month))
             / LAG(revenue) OVER (ORDER BY month), 1) AS mom_pct
FROM monthly_revenue
ORDER BY month;
```

| month | revenue | ma_3m | mom_pct |
|---|---|---|---|
| 2025-01 | 100 | 100.0 | NULL |
| 2025-02 | 96 | 98.0 | -4.0 |
| 2025-03 | 110 | 102.0 | 14.6 |
| 2025-04 | 104 | 103.3 | -5.5 |
| 2025-05 | 118 | 110.7 | 13.5 |
| 2025-06 | 112 | 111.3 | -5.1 |
| 2025-07 | 126 | 118.7 | 12.5 |

The raw month-over-month numbers zig-zag between −5% and +14%, which would cause alarm every other month. The moving average rises steadily. Fitting a line with `statistics.linear_regression(range(1, 8), revenue)` gives slope 4.21 and intercept 92.57: revenue grows about 4.2k per month. Note the first two MA values average fewer than three months, so treat them with care.

## 4. Pitfalls
- **Calling a trend from two points.** "Up 12.5% this month" is not a trend. Use at least several periods and a smoothed view.
- **Trend on seasonal data without adjusting.** A line fitted to Jan–Dec revenue is pulled up by the December peak. Deseasonalise first or use YoY / rolling 12 months.
- **Ignoring the lag of trailing averages.** A 12-month MA reacts months late to a real downturn. Show it alongside the raw series.
- **Extrapolating forever.** A linear trend fitted to a launch period will not continue indefinitely; markets saturate.
- **Mixing mix effects with growth.** Revenue up because of a price rise is not the same as more customers. Split revenue into orders × average order value.

## 5. Try It
1. ShopLite revenue was 2.0M in 2022 and 2.9M in 2025. Compute the CAGR.
2. Change the SQL above to a centred 3-month average.

<details><summary>Answer</summary>

1. (2.9 / 2.0)^(1/3) − 1 = 1.45^(0.333) − 1 ≈ 13.2% per year.
2. Use `ROWS BETWEEN 1 PRECEDING AND 1 FOLLOWING`. The first and last months then average only two values, so blank them out in reports.
</details>

## 6. Recall
Q: What is a trend in a time series?
A: The long-run direction of the metric after setting aside seasonality and noise.

Q: How do you choose the window for a moving average?
A: Make it a multiple of the seasonal cycle, such as 7 days for daily data or 12 months for monthly data.

Q: What is the downside of a trailing moving average?
A: It lags behind real turning points, so changes show up late.

Q: How do you tell linear from exponential growth on a chart?
A: Plot on a log scale; exponential growth becomes a straight line.

@@ 3 | TOPIC | Forecasting |  | MUST
# Forecasting

## 1. In Simple Words
**Analogy: a weather forecast.** The forecaster uses what usually happens this time of year (seasonality), recent direction (trend) and gives a range ("70% chance of rain"), not a promise. They also keep score of how often they were right.

| Weather forecast | Business forecast |
|---|---|
| Typical July weather | Seasonal pattern |
| A warm front moving in | Trend |
| "Between 18 and 24 °C" | Prediction interval |
| Checking yesterday's forecast | Backtesting against a holdout period |

A forecast is a best estimate of future values, built from history plus assumptions, with an honest range of error. BI analysts forecast revenue, orders, stock needs and staffing.

## 2. How It Works
**The workflow**
1. Define the target, grain and horizon: "weekly ShopLite orders for the next 13 weeks".
2. Clean history: remove or flag outages, tracking bugs and one-off events.
3. Split into **train** and **test** (holdout) by time. Never shuffle a time series.
4. Fit simple baselines first, then better models.
5. Measure error on the test period, pick the model, then refit on all data.
6. Publish the forecast with a range and the assumptions.

**Methods from simple to advanced**

| Method | Idea | When it fits |
|---|---|---|
| Naive | Next = last value | Very short horizons, a baseline |
| Seasonal naive | Next Q4 = last Q4 | A strong seasonal baseline |
| Moving average | Next = average of last *k* | Flat, noisy series |
| Decomposition | Trend × seasonal index | Clear trend and season |
| Exponential smoothing (ETS, Holt-Winters) | Weighted average, recent data weighted more, with trend and season terms | Most business series |
| ARIMA / SARIMA | Models autocorrelation | Statistically stable series |
| Regression with drivers | Revenue ~ marketing spend + price + holidays | When you know the drivers |
| ML / Prophet-style tools | Many features, automatic seasonality | Many series, lots of data |

**Error metrics**
- MAE = average of |actual − forecast|. In the units of the data, easy to explain.
- MAPE = average of |actual − forecast| / actual × 100. A percentage; breaks when actuals are near zero.
- RMSE = square root of average squared error. Punishes big misses.

**Prediction intervals**: report a range such as "Q1 revenue 84k, likely between 76k and 92k". The width grows the further ahead you go.

## 3. Worked Example
Forecast ShopLite's 2025 quarterly revenue using 2023–2024 as training data, then compare with the real 2025 figures.

```python
import statistics

history = [70, 78, 74, 126,   80, 90, 85, 145,   92, 104, 97, 167]
train, test = history[:8], history[8:]          # hold out 2025

naive = train[-4:]                              # seasonal naive

years = [train[0:4], train[4:8]]
season = [statistics.mean(y[q] / statistics.mean(y) for y in years)
          for q in range(4)]
deseason = [v / season[i % 4] for i, v in enumerate(train)]
fit = statistics.linear_regression(range(1, 9), deseason)
decomp = [(fit.intercept + fit.slope * t) * season[(t - 1) % 4]
          for t in range(9, 13)]

def mae(actual, pred):
    return sum(abs(a - p) for a, p in zip(actual, pred)) / len(actual)

def mape(actual, pred):
    return 100 * sum(abs(a - p) / a for a, p in zip(actual, pred)) / len(actual)

print("season index", [round(s, 2) for s in season])
print("naive  ", naive, "MAE", round(mae(test, naive), 1),
      "MAPE", round(mape(test, naive), 1))
print("decomp ", [round(v) for v in decomp], "MAE", round(mae(test, decomp), 1),
      "MAPE", round(mape(test, decomp), 1))
```

Output:

```text
season index [0.8, 0.9, 0.85, 1.45]
naive   [80, 90, 85, 145] MAE 15.0 MAPE 13.0
decomp  [84, 96, 93, 162] MAE 6.1 MAPE 5.8
```

The seasonal naive forecast misses because it ignores growth. Decomposition (deseasonalise, fit a trend line, put the season back) is off by about 6k a quarter on average, under 6%. You would now refit it on all 12 quarters to forecast 2026.

## 4. Pitfalls
- **No baseline.** A fancy model that cannot beat seasonal naive is not worth its complexity. Always report the baseline.
- **Random train/test split.** Shuffling lets the model see the future. Split by time.
- **Single-number forecasts.** Leaders read 162k as a promise. Always show a range.
- **MAPE on small numbers.** One day with 2 actual orders and a forecast of 6 gives 200% error. Use MAE or weighted MAPE.
- **Forgetting known future events.** A planned price rise or a new channel is not in history. Adjust explicitly and write the assumption down.
- **Training on bad periods.** A site outage week teaches the model a false dip. Flag or impute it.

## 5. Try It
1. Using the season index above and a deseasonalised level of 125k, forecast 2026-Q4.
2. A forecast for four weeks was 100, 110, 120, 130 and actuals were 90, 115, 120, 150. Compute MAE.

<details><summary>Answer</summary>

1. 125 × 1.45 ≈ 181k.
2. Errors 10, 5, 0, 20; MAE = 35 / 4 = 8.75.
</details>

## 6. Recall
Q: Why must a time series be split into train and test by date?
A: A random split leaks future information into training, so test error looks better than real-world error.

Q: What is a seasonal naive forecast?
A: Predicting each period as the value of the same period one cycle earlier, such as last year's Q4; it is a common baseline.

Q: When is MAPE misleading?
A: When actual values are near zero, because small absolute misses become huge percentages.

Q: What should a published forecast always include besides the number?
A: A prediction range and the key assumptions behind it.

@@ 2 | MODULE | Experimentation |  | SHOULD
# Experimentation

Observational data tells you what happened; experiments tell you what *caused* it. If ShopLite launches a new checkout and sales rise the same week, was it the checkout, a payday, or a competitor's outage? Only a controlled comparison can answer.

**Shared analogy: a fair taste test.** Two cups, the tasters don't know which is which, and you count how many prefer each. Randomisation and blinding make the comparison fair.

This section has two topics. **A/B Testing** is the controlled experiment: random groups, one change, a statistical test. **Cohort Analysis** is a way to follow groups of customers who started at the same time, to see retention and lifetime value. It is not an experiment itself, but it is the standard way to watch whether a change (a new onboarding email, a pricing change) shifts behaviour over the following months, and it often supplies the metric an A/B test is judged on.

@@ 3 | TOPIC | A/B Testing |  | SHOULD
# A/B Testing

## 1. In Simple Words
**Analogy: a coin-flip taste test in a café.** Each customer who walks in is given recipe A or recipe B by a coin flip. Because the coin decides, both groups have the same mix of hungry, picky and tired people. If B sells more, the recipe is the only plausible reason.

| Café test | A/B test |
|---|---|
| Coin flip | Random assignment of users |
| Recipe A / recipe B | Control / variant |
| Sales per customer | Primary metric (conversion rate) |
| "Could just be luck" | Statistical significance |

An A/B test randomly splits users into groups that see different versions, then measures whether a metric differs by more than chance would explain. It is the cleanest way for a BI team to prove cause and effect.

## 2. How It Works
**Before the test (write it down)**
1. Hypothesis: "One-page checkout raises conversion because it removes a step."
2. Primary metric: orders / visitors who reach checkout. Pick one.
3. Guardrail metrics: average order value, refund rate, page load time.
4. Minimum detectable effect (MDE): the smallest lift worth acting on.
5. Sample size and duration from alpha (usually 0.05), power (usually 0.8), baseline rate and MDE. Run whole weeks to cover weekday effects.

**Sample size per group for two proportions**
`n = (z_(1−α/2) + z_power)² × (p1(1−p1) + p2(1−p2)) / (p2 − p1)²`

**After the test**
- Two-proportion z-test: pooled rate `p = (x_A + x_B) / (n_A + n_B)`, `SE = sqrt(p(1−p)(1/n_A + 1/n_B))`, `z = (p_B − p_A) / SE`.
- p-value: the probability of a difference at least this large if there were truly no effect. It is **not** the probability that B is better.
- Confidence interval for the difference: the range of plausible true effects. Report it with the p-value.

**Key terms**

| Term | Meaning |
|---|---|
| Type I error (α) | Declaring a winner when there is no effect |
| Type II error (β) | Missing a real effect; power = 1 − β |
| SRM (sample ratio mismatch) | Groups not split as planned, e.g. 52/48 instead of 50/50; signals a bug |
| Novelty effect | Users click something just because it is new |
| Peeking | Checking daily and stopping when p < 0.05; inflates false positives |

For continuous metrics such as order value, use a t-test (or Welch's t-test) instead of the proportion test.

## 3. Worked Example
ShopLite tests a one-page checkout. The plan required detecting 5.2% → 5.9% conversion with α = 0.05 and power 0.8.

```python
from math import sqrt, ceil
from statistics import NormalDist

visitors_a, orders_a = 10_000, 520
visitors_b, orders_b = 10_000, 590

p_a, p_b = orders_a / visitors_a, orders_b / visitors_b
p_pool = (orders_a + orders_b) / (visitors_a + visitors_b)
se_pool = sqrt(p_pool * (1 - p_pool) * (1 / visitors_a + 1 / visitors_b))
z = (p_b - p_a) / se_pool
p_value = 2 * (1 - NormalDist().cdf(abs(z)))

se_diff = sqrt(p_a * (1 - p_a) / visitors_a + p_b * (1 - p_b) / visitors_b)
lo, hi = (p_b - p_a) - 1.96 * se_diff, (p_b - p_a) + 1.96 * se_diff

print(f"A {p_a:.2%}  B {p_b:.2%}  lift {(p_b - p_a) / p_a:.1%}")
print(f"z = {z:.2f}, p = {p_value:.4f}")
print(f"95% CI for difference: {lo:.2%} to {hi:.2%}")

za, zb = NormalDist().inv_cdf(0.975), NormalDist().inv_cdf(0.80)
p1, p2 = 0.052, 0.059
n = (za + zb) ** 2 * (p1 * (1 - p1) + p2 * (1 - p2)) / (p2 - p1) ** 2
print("needed per group:", ceil(n))
```

Output:

```text
A 5.20%  B 5.90%  lift 13.5%
z = 2.16, p = 0.0306
95% CI for difference: 0.07% to 1.33%
needed per group: 16790
```

The result looks significant (p = 0.03), but the plan said 16,790 visitors per group and the test stopped at 10,000. If someone stopped early because the number looked good, this is peeking, and the false-positive rate is higher than 5%. The right call: keep running to the planned size. Also note the interval: the true lift could be as small as 0.07 points, which might not pay for the engineering work.

## 4. Pitfalls
- **Peeking and stopping early.** Fix the sample size in advance, or use a sequential testing method designed for continuous monitoring.
- **Too many metrics.** Testing 20 metrics at α = 0.05 gives about one false winner by chance. Name one primary metric; correct for multiple comparisons on the rest.
- **Ignoring SRM.** A 50/50 split that arrives as 51.5/48.5 on large traffic usually means a bug in assignment or tracking. Check with a chi-square test before reading results.
- **Wrong unit of randomisation.** Randomise by user, not by page view, or the same person sees both versions.
- **Reading p as "probability B is better".** Report the effect size and confidence interval in plain words.
- **Running over a holiday only.** Results from Black Friday week may not hold in March.

## 5. Try It
1. If 10,000 visitors per group gave z = 2.16, roughly what happens to z with 40,000 per group and the same rates?
2. Name one guardrail metric for a "free shipping over $50" test and say why.

<details><summary>Answer</summary>

1. The standard error shrinks by √4 = 2, so z roughly doubles to about 4.3.
2. Average order value or margin per order: free shipping may raise conversion but cut profit if it costs more than the extra orders bring.
</details>

## 6. Recall
Q: Why does random assignment allow causal conclusions in an A/B test?
A: It balances all other factors between groups on average, so the change is the only systematic difference.

Q: What does a p-value of 0.03 mean?
A: If there were truly no effect, a difference at least this large would appear about 3% of the time by chance.

Q: What is peeking and why is it a problem?
A: Checking results repeatedly and stopping when significant; it inflates the false-positive rate well above alpha.

Q: What is a sample ratio mismatch?
A: When the observed group sizes differ from the planned split by more than chance, which usually signals a bug.

Q: Which four inputs determine an A/B test's sample size?
A: Baseline rate, minimum detectable effect, significance level (alpha) and power.

@@ 3 | TOPIC | Cohort Analysis |  | SHOULD
# Cohort Analysis

## 1. In Simple Words
**Analogy: school class photos.** Each year's intake (the class of 2023, 2024, 2025) is photographed every year. You can see how many of each class are still there in year 2 and year 3, and whether newer classes stay better than older ones.

| School classes | Cohort analysis |
|---|---|
| Intake year | Cohort (customers grouped by first-order month) |
| Years since joining | Period number (month 0, 1, 2 ...) |
| Students still enrolled | Retained customers |
| Comparing class photos | Comparing cohorts row by row |

A cohort is a group of customers who share a starting event in the same period. Cohort analysis tracks each group over time since that start, so you compare like with like instead of mixing loyal old customers with brand-new ones.

## 2. How It Works
**Steps**
1. Choose the cohort event: first order, signup, first app install.
2. Choose the grain: weekly or monthly cohorts.
3. Choose the activity: placed a completed order, logged in, revenue.
4. Compute each customer's period number: months between cohort month and activity month.
5. Pivot: cohorts as rows, period numbers as columns, values as counts, percentages of cohort size, or cumulative revenue per customer.

**Reading the triangle**

| | M0 | M1 | M2 | M3 |
|---|---|---|---|---|
| Jan | 100% | 32% | 25% | 22% |
| Feb | 100% | 35% | 27% | |
| Mar | 100% | 38% | | |

- **Read a row** to see how one cohort decays.
- **Read a column** to compare cohorts at the same age. Rising M1 retention (32% → 38%) means newer customers stick better.
- **Read a diagonal** to see calendar effects: one bad month hits every cohort at once.
- The triangle is empty at the bottom right because those periods have not happened yet.

**Cohort metrics**
- Retention rate: active in period *n* / cohort size.
- Cumulative revenue per customer (a simple LTV curve).
- Churn: 1 − retention, or customers with no order for 90 days.

**Cohort vs segment**: a segment groups by an attribute (country, channel); a cohort groups by when they started. You can combine them: "January web cohort vs January app cohort".

## 3. Worked Example
A monthly retention table for ShopLite, counting only completed orders. Cohort = month of a customer's first completed order.

```sql
WITH valid AS (
  SELECT customer_id, DATE(order_date, 'start of month') AS order_month
  FROM orders
  WHERE status = 'completed'
),
first_month AS (
  SELECT customer_id, MIN(order_month) AS cohort_month
  FROM valid
  GROUP BY customer_id
),
activity AS (
  SELECT DISTINCT f.cohort_month,
         v.customer_id,
         (CAST(strftime('%Y', v.order_month) AS INT) * 12 + CAST(strftime('%m', v.order_month) AS INT))
       - (CAST(strftime('%Y', f.cohort_month) AS INT) * 12 + CAST(strftime('%m', f.cohort_month) AS INT))
           AS month_number
  FROM valid v
  JOIN first_month f USING (customer_id)
)
SELECT cohort_month,
       COUNT(DISTINCT CASE WHEN month_number = 0 THEN customer_id END) AS size,
       ROUND(100.0 * COUNT(DISTINCT CASE WHEN month_number = 1 THEN customer_id END)
             / COUNT(DISTINCT CASE WHEN month_number = 0 THEN customer_id END), 0) AS m1_pct,
       ROUND(100.0 * COUNT(DISTINCT CASE WHEN month_number = 2 THEN customer_id END)
             / COUNT(DISTINCT CASE WHEN month_number = 0 THEN customer_id END), 0) AS m2_pct
FROM activity
GROUP BY cohort_month
ORDER BY cohort_month;
```

On a sample of 13 orders from January to March 2025 (customers 1–4 first ordered in January, 5–6 in February, 7 in March; customer 7's first order was cancelled and then re-placed) it returns:

| cohort_month | size | m1_pct | m2_pct |
|---|---|---|---|
| 2025-01-01 | 4 | 50 | 50 |
| 2025-02-01 | 2 | 50 | 0 |
| 2025-03-01 | 1 | 0 | 0 |

The January row is real: 2 of 4 came back in February and 2 in March. But the February M2 and all March cells are **not zero retention**: the data ends in March, so those months have not happened. A real report must blank them (for example, add a condition that the cohort month plus *n* months is before the data's last complete month).

## 4. Pitfalls
- **Showing unobserved periods as 0%.** As above. Blank cells that are in the future.
- **Including the current, partial month.** A month that is half over looks like a retention drop. Use complete periods only.
- **Counting cancelled or test orders.** Customer 7 above would form a cohort a day early. Filter on status first.
- **Tiny cohorts.** A cohort of 7 customers swings 14 points per person. Show cohort size next to percentages.
- **Mixing cohort definitions.** Signup cohorts and first-order cohorts give different answers. Label which one you used.

## 5. Try It
1. In the table above, which cells are trustworthy if the data runs to 31 March 2025?
2. How would you change the query to show cumulative revenue per customer instead of retention?

<details><summary>Answer</summary>

1. January M0–M2, February M0–M1, March M0. The rest have not happened yet.
2. Keep `total_amount` in `valid`, sum it by cohort and month_number, then divide a running sum (`SUM(...) OVER (PARTITION BY cohort_month ORDER BY month_number)`) by the cohort size.
</details>

## 6. Recall
Q: What is a cohort?
A: A group of customers who share a starting event, such as their first order, in the same period.

Q: What does reading down a column of a cohort table tell you?
A: How different cohorts compare at the same age, for example whether newer customers retain better.

Q: Why is the bottom-right of a cohort table empty?
A: Those cohort ages are in the future and have not been observed yet.

Q: How does a cohort differ from a segment?
A: A cohort groups by when customers started; a segment groups by an attribute such as country or channel.

@@ 2 | MODULE | Basic Machine Learning |  | NICE
# Basic Machine Learning

BI analysts are not usually expected to build production ML systems, but they are expected to understand them: to frame a problem as ML or not, prepare the data, judge a model's output and explain it to the business. Many BI tools also ship built-in ML features (forecasting, clustering, anomaly detection, "key influencers") that you should know how to read.

**Shared analogy: three ways to learn to cook.** Following recipes with photos of the finished dish (supervised: examples with answers). Sorting a pantry into groups that seem to belong together, with no labels (unsupervised). Trying dishes on guests and adjusting from their reactions (reinforcement).

The three topics map to those: **Supervised Learning** (predict a known label such as "will this customer buy again?"), **Unsupervised Learning** (find structure such as customer segments) and **Reinforcement Learning** (learn by trial and reward, such as choosing which homepage banner to show). The examples use plain Python so you can see the idea without a library.

@@ 3 | TOPIC | Supervised Learning |  | NICE
# Supervised Learning

## 1. In Simple Words
**Analogy: a student with an answer key.** The student works through practice questions that already have answers, notices patterns ("questions about angles usually need this rule"), then takes an exam with new questions. The exam score, not the practice score, shows how well they learned.

| Student | Supervised learning |
|---|---|
| Practice questions with answers | Training data with labels |
| Patterns the student notices | The model |
| Exam with new questions | Test set |
| Memorising answers without understanding | Overfitting |

Supervised learning learns a mapping from inputs (features) to a known output (label) from past examples, then predicts the label for new cases.

## 2. How It Works
**Two kinds of task**

| Task | Label | ShopLite example | Common models |
|---|---|---|---|
| Classification | A category | Will a new customer reorder within 90 days? | Logistic regression, decision trees, random forest, gradient boosting |
| Regression | A number | Next month's spend per customer | Linear regression, tree-based regressors |

**Workflow**
1. Frame the question and the label precisely, with a time window ("second order within 90 days of the first").
2. Build features using only data available **at prediction time** (first-30-day visits, first order value, channel).
3. Split into train and test (by time when possible).
4. Train on train data; tune on a validation set.
5. Evaluate on test data with suitable metrics.
6. Explain the model and decide the action (who gets a discount email).

**Classification metrics** come from the confusion matrix:

| | Predicted yes | Predicted no |
|---|---|---|
| Actually yes | TP | FN |
| Actually no | FP | TN |

- Accuracy = (TP + TN) / all. Misleading when classes are imbalanced.
- Precision = TP / (TP + FP): of those we flagged, how many were right.
- Recall = TP / (TP + FN): of the real positives, how many we caught.
- Regression metrics: MAE, RMSE, R².

**Overfitting**: the model fits noise in training data and does worse on new data. Signs: high training score, much lower test score. Fixes: simpler models, more data, regularisation, cross-validation.

In practice you would use scikit-learn (`LogisticRegression`, `train_test_split`, `classification_report`); the idea is the same as below.

## 3. Worked Example
Predict whether a new ShopLite customer will reorder within 90 days from the number of site visits in their first 30 days. The "model" is a single threshold learned from training data (a decision stump, the simplest decision tree).

```python
train = [(1,0),(2,0),(2,0),(3,0),(3,1),(4,0),(5,1),(5,1),(6,1),(7,1),(8,1),(2,1)]
test  = [(1,0),(3,0),(4,1),(6,1),(2,0),(7,0),(5,1),(3,1)]

def accuracy(data, threshold):
    return sum((x >= threshold) == bool(y) for x, y in data) / len(data)

best = max(range(1, 10), key=lambda t: accuracy(train, t))
print("learned rule: predict repeat if visits >=", best)
print("train accuracy:", round(accuracy(train, best), 2))

tp = sum(1 for x, y in test if x >= best and y == 1)
fp = sum(1 for x, y in test if x >= best and y == 0)
fn = sum(1 for x, y in test if x < best and y == 1)
tn = sum(1 for x, y in test if x < best and y == 0)
print("TP FP FN TN:", tp, fp, fn, tn)
print("test accuracy:", (tp + tn) / len(test))
print("precision:", round(tp / (tp + fp), 2), "recall:", round(tp / (tp + fn), 2))
```

Output:

```text
learned rule: predict repeat if visits >= 5
train accuracy: 0.83
TP FP FN TN: 2 1 2 3
test accuracy: 0.625
precision: 0.67 recall: 0.5
```

Training accuracy is 83%, test accuracy only 62.5%: the gap is a small-scale picture of overfitting and of how optimistic training scores are. Recall of 0.5 means the rule misses half of real repeat buyers. For a "send a welcome-back coupon" use case you might lower the threshold to catch more of them (higher recall) at the cost of precision.

## 4. Pitfalls
- **Data leakage.** Using a feature that is only known after the outcome (for example "total orders in first 90 days" to predict a reorder in 90 days). Check every feature's timestamp.
- **Judging on training data.** Always report test or cross-validated scores.
- **Accuracy on imbalanced classes.** If 3% of customers churn, "nobody churns" is 97% accurate and useless. Use precision, recall, or PR-AUC.
- **Correlation read as causation.** A model that says "app users reorder more" does not prove the app causes it. Test that with an experiment.
- **No baseline.** Compare with a simple rule or the base rate before celebrating.

## 5. Try It
1. With threshold 4 instead of 5, recompute TP, FP, FN, TN on the test set.
2. Is "predict next month's revenue per customer" classification or regression?

<details><summary>Answer</summary>

1. Predicted yes for visits ≥ 4: (4,1) TP, (6,1) TP, (7,0) FP, (5,1) TP. Predicted no: (1,0) TN, (3,0) TN, (2,0) TN, (3,1) FN. So TP 3, FP 1, FN 1, TN 3: accuracy 0.75, recall 0.75.
2. Regression, because the label is a number.
</details>

## 6. Recall
Q: What makes learning "supervised"?
A: The training data includes the correct answer (label) for each example.

Q: What is the difference between classification and regression?
A: Classification predicts a category; regression predicts a number.

Q: What is data leakage?
A: Using information in training that would not be available at prediction time, which makes the model look better than it is.

Q: Define precision and recall.
A: Precision is the share of predicted positives that are correct; recall is the share of real positives the model finds.

@@ 3 | TOPIC | Unsupervised Learning |  | NICE
# Unsupervised Learning

## 1. In Simple Words
**Analogy: sorting a box of mixed buttons.** Nobody tells you the categories. You notice that some buttons are small and black, some large and wooden, some shiny and metal, and you make piles. Later you name the piles.

| Buttons | Unsupervised learning |
|---|---|
| No labels on the buttons | No target column |
| Size, colour, material | Features |
| Piles that form | Clusters |
| Naming the piles afterwards | Interpreting clusters as segments |

Unsupervised learning finds structure in data without a known answer. In BI the most common uses are customer segmentation, anomaly detection and market basket analysis.

## 2. How It Works
**Main techniques**

| Technique | What it finds | ShopLite use |
|---|---|---|
| Clustering (k-means, hierarchical, DBSCAN) | Groups of similar rows | Customer segments |
| Dimensionality reduction (PCA) | A few combined features that keep most variation | Plotting many features in 2D |
| Association rules (Apriori) | Items bought together | "Lamp buyers also buy bulbs" |
| Anomaly detection (isolation forest, z-scores) | Unusual rows | Fraud, data-quality spikes |

**k-means step by step**
1. Choose *k*, the number of clusters.
2. Pick *k* starting centres.
3. Assign every point to its nearest centre (usually Euclidean distance).
4. Move each centre to the mean of its points.
5. Repeat 3–4 until assignments stop changing.

**Scaling matters**: distance mixes features. If one feature is in dollars (0–250) and another is order count (1–10), dollars dominate. Scale features to a common range (min-max) or standardise (z-scores) first.

**Choosing k**: the elbow method (plot within-cluster spread against *k* and look for the bend), the silhouette score, and above all whether the clusters are useful and stable for the business.

**Association rule metrics**
- Support = share of baskets containing A and B.
- Confidence = P(B | A).
- Lift = confidence / P(B). Lift above 1 means A and B occur together more than chance.

**RFM** (recency, frequency, monetary) is a rule-based cousin of clustering that BI teams use a lot: score each customer 1–5 on each dimension and group by the scores.

## 3. Worked Example
Cluster nine ShopLite customers on orders per year and average order value (AOV), with k = 3.

```python
from math import dist

customers = [(1, 30), (2, 35), (1, 40),
             (8, 45), (10, 50), (9, 40),
             (2, 220), (3, 250), (1, 240)]

def scale(col):
    lo, hi = min(col), max(col)
    return [(v - lo) / (hi - lo) for v in col]
xs, ys = zip(*customers)
points = list(zip(scale(xs), scale(ys)))

centroids = [points[0], points[3], points[6]]   # simple fixed start
for _ in range(10):
    clusters = [[] for _ in centroids]
    for i, p in enumerate(points):
        nearest = min(range(len(centroids)), key=lambda k: dist(p, centroids[k]))
        clusters[nearest].append(i)
    centroids = [tuple(sum(points[i][d] for i in c) / len(c) for d in range(2))
                 for c in clusters]

for k, members in enumerate(clusters):
    freq = sum(customers[i][0] for i in members) / len(members)
    aov = sum(customers[i][1] for i in members) / len(members)
    print(f"cluster {k}: customers {members}  avg orders {freq:.1f}  avg AOV ${aov:.0f}")
```

Output:

```text
cluster 0: customers [0, 1, 2]  avg orders 1.3  avg AOV $35
cluster 1: customers [3, 4, 5]  avg orders 9.0  avg AOV $45
cluster 2: customers [6, 7, 8]  avg orders 2.0  avg AOV $237
```

The algorithm only produced numbers 0, 1 and 2. The analyst names them: "Occasional small buyers", "Loyal regulars" and "Big-ticket furnishers". Marketing can now act: a loyalty scheme for cluster 1, a room-design consultation offer for cluster 2. With real data you would use `sklearn.cluster.KMeans` with several random starts (`n_init`).

## 4. Pitfalls
- **Not scaling features.** Without the `scale` step, AOV would decide everything. Scale or standardise first.
- **Treating clusters as truth.** k-means always returns *k* clusters, even on random data. Check that segments differ in ways that matter and stay stable across months.
- **Bad starting centres.** k-means can get stuck. Use several random starts or k-means++ initialisation.
- **Outliers.** One wholesale buyer drags a centroid. Cap extreme values or use a robust method.
- **Lift without support.** "Lift 8" on two baskets is noise. Set a minimum support.

## 5. Try It
1. 1,000 baskets: 100 contain a lamp, 80 contain bulbs, 40 contain both. Compute support, confidence (lamp → bulbs) and lift.
2. Why might k-means struggle with a long, curved cluster?

<details><summary>Answer</summary>

1. Support = 40 / 1,000 = 4%. Confidence = 40 / 100 = 40%. P(bulbs) = 8%, so lift = 0.40 / 0.08 = 5.
2. k-means assumes roughly round clusters around a centre; a density-based method such as DBSCAN handles odd shapes better.
</details>

## 6. Recall
Q: What makes a learning method "unsupervised"?
A: There is no label or target; the algorithm looks for structure such as groups or unusual points.

Q: Why must features be scaled before k-means?
A: k-means uses distance, so a feature with a larger range would dominate the clustering.

Q: What does a lift greater than 1 mean in association rules?
A: The two items appear together more often than they would if they were independent.

Q: Name two ways to choose k in k-means.
A: The elbow method and the silhouette score, checked against whether the clusters are useful to the business.

@@ 3 | TOPIC | Reinforcement Learning |  | NICE
# Reinforcement Learning

## 1. In Simple Words
**Analogy: a new busker finding the best street corner.** On day one they don't know which corner pays best. They mostly play at the corner that has paid best so far, but now and then try another in case it is better. Tips are the reward; over weeks they settle on the best spot without anyone telling them.

| Busker | Reinforcement learning |
|---|---|
| Busker | Agent |
| City streets | Environment |
| Choosing a corner | Action |
| Tips | Reward |
| Mostly the best corner, sometimes a new one | Exploit vs explore |

Reinforcement learning (RL) is learning by trial and error: an agent takes actions, gets rewards, and adjusts its choices to maximise total reward over time. Unlike supervised learning, nobody gives it the right answer, only feedback.

## 2. How It Works
**Core loop**: observe the state → choose an action → receive a reward and a new state → update the policy (the rule for choosing actions).

**Explore vs exploit**: exploiting uses the best-known action; exploring tries others to learn. Too little exploration locks onto a mediocre choice; too much wastes rewards.

**Families**

| Type | Idea | Example |
|---|---|---|
| Multi-armed bandit | One decision, no lasting state; pick among options to maximise reward | Which banner or email subject to show |
| Contextual bandit | Bandit that also uses features of the user | Banner per customer segment |
| Full RL (Q-learning, policy gradients) | Actions change future states; reward can be delayed | Dynamic pricing over a season, robotics, game playing |

**Bandit strategies**
- **Epsilon-greedy**: with probability ε explore at random, otherwise choose the best estimate.
- **Upper Confidence Bound (UCB)**: favour options with high estimates or high uncertainty.
- **Thompson sampling**: sample from a probability distribution of each option's rate and pick the highest sample.

**Bandit vs A/B test**: an A/B test keeps a fixed split until the end, which gives a clean estimate of the effect. A bandit shifts traffic towards the winner while learning, which earns more during the test but gives less precise effect estimates. Use A/B for decisions you need to explain; bandits for ongoing optimisation such as rotating promotions.

**Where a BI analyst meets RL**: mostly through bandit-based tools in marketing and personalisation platforms. Your job is to define the reward (click? order? margin?), check for bias and report results honestly.

## 3. Worked Example
ShopLite rotates three homepage banners. An epsilon-greedy bandit (ε = 0.1) learns which one gets the most clicks over 20,000 visits. The true click rates are hidden from the agent.

```python
import random

random.seed(42)
true_ctr = {"sofa_sale": 0.030, "free_shipping": 0.045, "new_lamps": 0.020}
shows = {b: 0 for b in true_ctr}
clicks = {b: 0 for b in true_ctr}
epsilon = 0.1

def estimate(b):
    return clicks[b] / shows[b] if shows[b] else 0.0

for visitor in range(20_000):
    if random.random() < epsilon:                  # explore
        banner = random.choice(list(true_ctr))
    else:                                          # exploit best so far
        banner = max(true_ctr, key=estimate)
    shows[banner] += 1
    if random.random() < true_ctr[banner]:         # reward = 1 click
        clicks[banner] += 1

for b in true_ctr:
    print(f"{b:14} shown {shows[b]:6}  est CTR {estimate(b):.3f}")
print("total clicks:", sum(clicks.values()))
```

Output on CPython 3.13:

```text
sofa_sale      shown   1507  est CTR 0.023
free_shipping  shown  17864  est CTR 0.049
new_lamps      shown    629  est CTR 0.013
total clicks: 909
```

The bandit sent about 89% of traffic to the best banner. A fixed three-way A/B split would have shown each banner about 6,667 times and earned roughly 6,667 × (0.030 + 0.045 + 0.020) ≈ 633 clicks. Note the estimates for the weaker banners are imprecise (0.013 vs a true 0.020) because they were shown little: this is the trade-off described above.

## 4. Pitfalls
- **Wrong reward.** Optimising clicks may pick clickbait that does not sell. Reward orders or margin when you can.
- **No exploration.** A greedy agent may lock onto whatever got lucky first. Keep some exploration, or use UCB or Thompson sampling.
- **Changing environments.** Banner appeal shifts with seasons. Use a decaying memory or keep exploring.
- **Treating bandit results as an experiment.** Uneven traffic and adaptive allocation bias simple comparisons. Don't report bandit results as if they came from a fixed A/B split.
- **Using full RL where a bandit or rule will do.** Full RL needs lots of data, a simulator and careful safety checks.

## 5. Try It
1. Why is choosing a banner a bandit problem rather than full RL?
2. What happens to the run above with ε = 0?

<details><summary>Answer</summary>

1. Each visit is a separate decision and the choice does not change future states; the reward is immediate.
2. The agent always exploits. All estimates start at 0, so it picks the first banner and keeps it until another gets a click; it can easily get stuck on a weaker banner.
</details>

## 6. Recall
Q: What are the agent, action and reward in reinforcement learning?
A: The agent makes decisions, the action is what it chooses, and the reward is the feedback signal it tries to maximise.

Q: What is the explore-exploit trade-off?
A: Choosing between the best-known option (exploit) and trying others to learn more (explore).

Q: How does epsilon-greedy work?
A: With probability epsilon it picks a random option; otherwise it picks the option with the best estimated reward.

Q: When would you use an A/B test instead of a bandit?
A: When you need a clean, unbiased estimate of the effect to explain a decision, rather than maximising reward during the test.
