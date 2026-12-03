@@ 1 | MODULE | Phase 6 — Business Applications | Apply BI to real industry problems | 
# Phase 6: Business Applications

The earlier phases gave you statistics, SQL, cleaning and charts. This phase shows what businesses actually ask BI analysts to do with them, industry by industry. The core skills transfer; what changes is the vocabulary, the key metrics and the rules.

| Industry | Running example | Typical questions |
|---|---|---|
| Retail & E-commerce | **ShopLite** (online home goods) | Are sales on target? Do we have the right stock? Which campaigns pay back? |
| Manufacturing | **Norvik Fittings** (fictional maker of metal brackets and hinges) | When will a machine fail? How efficient is the line? Are defects under control? |
| Finance | **Tallyrock Bank** (fictional retail bank) and ShopLite's finance team | How risky is the loan book? Is this transaction fraud? What is a customer worth? |
| Healthcare | **Kestrel Valley Hospital** (fictional 300-bed hospital) | How long do patients stay? Are beds used well? What must we report? |

Each topic gives the key metrics with formulas, a worked calculation in SQL or pandas, and the traps specific to that domain. Knowing two industries well is a real advantage in interviews: you can talk about metrics the hiring manager cares about from day one.

@@ 2 | MODULE | Retail & E-commerce |  | SHOULD
# Retail & E-commerce

Retail is the most common first BI job, and ShopLite is a retail business, so this section uses the plan's main tables directly.

Think of a shop as a bucket with a tap and a leak: marketing brings customers in (the tap), sales turn them into revenue, inventory and the supply chain make sure there is something to sell, and poor stock or slow delivery lets customers drain away (the leak).

- **Sales Performance**: revenue, orders, average order value, growth and target tracking, and breaking a change into its drivers.
- **Inventory Optimization**: how much stock to hold and when to reorder (ABC analysis, safety stock, reorder point, EOQ).
- **Marketing Campaigns**: spend, ROAS, customer acquisition cost and attribution, using `marketing_spend`.
- **Supply Chain Analytics**: supplier lead times, on-time-in-full delivery and fill rates.

The four topics connect: a campaign lifts sales, sales drain inventory, and inventory depends on suppliers delivering on time.

@@ 3 | TOPIC | Sales Performance |  | SHOULD
# Sales Performance

## 1. In Simple Words
**Analogy: a car dashboard on a road trip.** The speedometer shows how fast you're going now (this month's revenue), the trip meter shows distance covered (year to date), and the satnav shows whether you'll arrive on time (versus target). When you slow down, you want to know why: traffic, a hill, or the driver.

| Car dashboard | Sales performance |
|---|---|
| Speedometer | Current period revenue |
| Trip meter | Year-to-date revenue |
| Satnav ETA vs plan | Actual vs target / forecast |
| Why did we slow down? | Driver analysis: fewer orders, smaller orders, or a different mix |

Sales performance analysis tracks how much the business sells, compares it with targets and past periods, and explains what drove the change.

## 2. How It Works
**Core metrics (ShopLite definitions):**

| Metric | Formula | Note |
|---|---|---|
| Gross revenue | `SUM(total_amount)` for completed orders | Decide whether cancelled and returned orders count |
| Orders | `COUNT(DISTINCT order_id)` | |
| AOV (average order value) | Revenue / Orders | |
| Units per order | `SUM(qty)` / Orders | From `order_items` |
| Conversion rate | Orders / Sessions | Needs web analytics data |
| Revenue per customer | Revenue / Distinct customers | |
| Growth | (This period − Comparison period) / Comparison period | MoM, YoY, vs target |

**The revenue tree.** Revenue = Orders × AOV, and Orders = Sessions × Conversion rate. When revenue moves, walk down the tree to find which branch moved. AOV in turn depends on units per order and price per unit.

**Comparisons that make sense:**

- **YoY** (same month last year) removes seasonality; **MoM** is noisy for seasonal businesses.
- **Like-for-like**: compare the same stores, products or markets that existed in both periods.
- **Vs target and vs forecast**: target is the commitment, forecast is the current best guess.
- **Run rate**: month-to-date revenue ÷ days elapsed × days in month, a rough projection (weak when weekdays differ).

**Price–volume–mix (PVM)** splits a revenue change into: volume (more units), price (higher price per unit) and mix (selling more of expensive vs cheap products). A simple two-factor version for orders and AOV:

- Volume effect = (Orders_now − Orders_before) × AOV_before
- Rate (AOV) effect = (AOV_now − AOV_before) × Orders_now
- The two add up to the total change.

## 3. Worked Example
Monthly ShopLite sales with month-over-month growth, in SQL (SQLite, PostgreSQL and MySQL 8+ support `LAG`).

```sql
CREATE TABLE orders (order_id INT, order_date TEXT, status TEXT, total_amount REAL);
INSERT INTO orders VALUES
 (1, '2025-03-02', 'delivered', 50), (2, '2025-03-10', 'delivered', 70),
 (3, '2025-03-15', 'cancelled', 40), (4, '2025-03-28', 'delivered', 60),
 (5, '2025-04-03', 'delivered', 45), (6, '2025-04-09', 'delivered', 55),
 (7, '2025-04-17', 'delivered', 40), (8, '2025-04-25', 'delivered', 52),
 (9, '2025-04-29', 'delivered', 48);

WITH monthly AS (
  SELECT substr(order_date, 1, 7) AS month,
         COUNT(*)                  AS orders,
         SUM(total_amount)         AS revenue
  FROM orders
  WHERE status <> 'cancelled'
  GROUP BY 1
)
SELECT month, orders, revenue,
       ROUND(revenue * 1.0 / orders, 2) AS aov,
       ROUND(100.0 * (revenue - LAG(revenue) OVER (ORDER BY month))
             / LAG(revenue) OVER (ORDER BY month), 1) AS revenue_mom_pct
FROM monthly
ORDER BY month;
```

Result:

| month | orders | revenue | aov | revenue_mom_pct |
|---|---|---|---|---|
| 2025-03 | 3 | 180.0 | 60.0 | NULL |
| 2025-04 | 5 | 240.0 | 48.0 | 33.3 |

Driver analysis of the +60 change:

- Volume effect = (5 − 3) × 60 = +120
- AOV effect = (48 − 60) × 5 = −60
- Total = +60 ✔

Story for the manager: "April revenue rose 33% because we got two more orders, but each order was 20% smaller. If AOV had held, revenue would be up 67%. Next step: check whether the smaller orders come from a discount campaign or new customers buying single items."

## 4. Pitfalls
- **Unclear revenue definition.** Gross vs net of returns, with or without tax and shipping. Write it down and use the same definition as finance.
- **MoM in a seasonal business.** December vs November always looks great for ShopLite. Use YoY for seasonal comparisons.
- **Comparing partial periods.** Month-to-date vs full last month always looks like a drop. Compare the same number of days.
- **Averages hiding mix.** AOV can fall even if every category's AOV rose, if mix shifted to cheaper categories. Break down by segment.
- **Growth on tiny bases.** +300% on a channel that went from 2 to 8 orders is not a headline. Show absolute numbers too.

## 5. Try It
1. Last May ShopLite had 4,000 orders at $55 AOV; this May 4,400 orders at $52. Compute revenue change and split it into volume and AOV effects.
2. On 10 June, month-to-date revenue is $30,000. What is the simple run rate for June, and why might it mislead?

<details><summary>Answer</summary>

1. Before 220,000; now 228,800; change +8,800. Volume = 400 × 55 = +22,000; AOV = (52 − 55) × 4,400 = −13,200; total +8,800.
2. 30,000 / 10 × 30 = $90,000. It ignores weekday mix, campaigns later in the month, and payday effects.
</details>

## 6. Recall
Q: What is the revenue tree for an online shop?
A: Revenue = Orders × AOV, and Orders = Sessions × Conversion rate, so a change can be traced to traffic, conversion or order size.

Q: Why prefer YoY over MoM for seasonal businesses?
A: YoY compares the same season, removing seasonal swings that dominate month-to-month changes.

Q: How do you split a revenue change into volume and AOV effects?
A: Volume effect = change in orders × old AOV; AOV effect = change in AOV × new orders; they sum to the total change.

Q: What is like-for-like comparison?
A: Comparing only units (stores, products, markets) that existed in both periods, so openings and closures don't distort growth.

@@ 3 | TOPIC | Inventory Optimization |  | SHOULD
# Inventory Optimization

## 1. In Simple Words
**Analogy: keeping your fridge stocked.** Buy too little milk and you run out before the next shop; buy too much and it goes off. You learn how much you drink per day, how long until the next shop, and keep a little extra in case guests arrive.

| Fridge | Inventory |
|---|---|
| Milk you drink per day | Average daily demand |
| Days until next shopping trip | Supplier lead time |
| Extra carton for guests | Safety stock |
| "Time to buy milk" moment | Reorder point |
| Milk going off | Holding cost, obsolescence |

Inventory optimisation balances two costs: running out (lost sales, unhappy customers) and holding too much (cash tied up, storage, write-offs). BI provides the numbers to set stock levels per product.

## 2. How It Works
**Key metrics:**

| Metric | Formula | Tells you |
|---|---|---|
| Stock-out rate | Days (or orders) out of stock / total | Lost-sales risk |
| Inventory turnover | COGS / average inventory value | How fast stock sells; higher is leaner |
| Days of supply (cover) | Stock on hand / average daily demand | How long current stock lasts |
| Sell-through rate | Units sold / units received in period | How well a delivery sold |
| Fill rate | Units shipped on first attempt / units ordered | Service level actually delivered |

**ABC analysis** (Pareto): rank products by revenue (or margin). **A** = top items making about 80% of revenue, **B** the next ~15%, **C** the last ~5%. Manage A items tightly (frequent review, higher service level); C items loosely.

**Reorder logic** for a product with fairly steady demand:

- Safety stock **SS = z × σ_d × √L**, where σ_d is the standard deviation of daily demand, L the lead time in days, z the service-level factor (1.65 ≈ 95%, 2.33 ≈ 99%, from the normal distribution).
- Reorder point **ROP = d × L + SS**, with d the average daily demand. When stock falls to ROP, place an order.
- Economic order quantity **EOQ = √(2DS / H)**, with D annual demand, S cost per order, H holding cost per unit per year. It balances ordering often (many order costs) against ordering big (high holding costs).

These formulas assume demand is roughly stable and normal. For seasonal or promotional products, base them on a forecast (see *Forecasting*) rather than the historical average.

## 3. Worked Example
ShopLite's best-selling mug (product 1): average demand 10 per day, standard deviation 3 per day, supplier lead time 9 days, order cost $50, holding cost $2 per mug per year, target service level 95%.

```python
import math
import pandas as pd

d, sigma_d, lead_time, z = 10, 3, 9, 1.65
annual_demand, order_cost, holding_cost = d * 365, 50, 2

safety_stock = z * sigma_d * math.sqrt(lead_time)
reorder_point = d * lead_time + safety_stock
eoq = math.sqrt(2 * annual_demand * order_cost / holding_cost)
print(f"safety stock {safety_stock:.1f}, reorder point {reorder_point:.1f}, EOQ {eoq:.0f}")

# ABC analysis on revenue
rev = pd.Series({"mug": 3200, "towel": 2500, "sofa throw": 1800, "lamp": 900,
                 "candle": 350, "coaster": 150, "hook": 100})
abc = rev.sort_values(ascending=False).to_frame("revenue")
abc["cum_share"] = (abc["revenue"].cumsum() / abc["revenue"].sum()).round(3)
abc["class"] = pd.cut(abc["cum_share"], bins=[0, 0.8, 0.95, 1.0], labels=["A", "B", "C"])
print(abc.to_string())
```

Output:

```text
safety stock 14.8, reorder point 104.8, EOQ 427
            revenue  cum_share class
mug            3200      0.356     A
towel          2500      0.633     A
sofa throw     1800      0.833     B
lamp            900      0.933     B
candle          350      0.972     C
coaster         150      0.989     C
hook            100      1.000     C
```

Policy: reorder about 427 mugs whenever stock drops to 105 (rounded up). On average 90 mugs sell during the 9-day lead time; the 15 extra cover demand spikes about 95% of the time. Mug and towel are A items: review weekly. Candles, coasters and hooks are C items: a simple monthly check is enough.

## 4. Pitfalls
- **Using sales as demand.** When a product is out of stock, sales are zero but demand isn't. Exclude or adjust stock-out days.
- **One service level for everything.** 99% for C items ties up cash for little benefit. Set by ABC class.
- **Ignoring lead-time variability.** If the supplier sometimes takes 15 days instead of 9, safety stock must cover that too.
- **Average demand for seasonal items.** A yearly average under-stocks December and over-stocks February. Use forecasts.
- **Counting units, not money.** 1,000 coasters and 1,000 sofas are very different risks. Report inventory value as well as units.

## 5. Try It
1. Recompute safety stock and reorder point for the mug at a 99% service level (z = 2.33).
2. A towel has 600 units in stock and average demand of 20 per day. What are its days of supply?

<details><summary>Answer</summary>

1. SS = 2.33 × 3 × 3 = 20.97 ≈ 21; ROP = 90 + 21 = 111.
2. 600 / 20 = 30 days.
</details>

## 6. Recall
Q: What is the safety stock formula for steady demand?
A: SS = z × standard deviation of daily demand × square root of lead time in days.

Q: How is the reorder point calculated?
A: Average daily demand × lead time + safety stock.

Q: What does ABC analysis do?
A: It ranks products by revenue contribution so A items (about 80% of revenue) get tight control and C items get light control.

Q: Why is historical sales not the same as demand?
A: During stock-outs sales are zero even though customers wanted the product, so raw sales underestimate demand.

@@ 3 | TOPIC | Marketing Campaigns |  | SHOULD
# Marketing Campaigns

## 1. In Simple Words
**Analogy: a fishing trip with several rods.** Each rod (channel) costs money for bait. At the end of the day you count fish per rod to decide where to put more bait tomorrow. The tricky part: some fish nibbled at one rod before biting at another.

| Fishing | Marketing |
|---|---|
| Rods | Channels: search ads, social ads, email |
| Bait cost | Spend |
| Fish caught | Orders and revenue |
| Fish per dollar of bait | ROAS, cost per acquisition |
| Nibbled one rod, caught on another | Attribution across touchpoints |

Marketing campaign analysis measures what each channel and campaign costs and what it brings back, so budget moves to what works.

## 2. How It Works
**Core metrics:**

| Metric | Formula | Note |
|---|---|---|
| CTR (click-through rate) | Clicks / Impressions | Ad appeal |
| Conversion rate | Orders / Clicks (or sessions) | Landing page and offer |
| CPA / CAC | Spend / Orders (or new customers) | CAC uses **new** customers only |
| ROAS | Attributed revenue / Spend | 4.0 means $4 revenue per $1 spend |
| ROI | (Attributed profit − Spend) / Spend | Uses margin, not revenue |
| Break-even ROAS | 1 / Gross margin % | At 40% margin, ROAS must exceed 2.5 |
| CLV : CAC | Customer lifetime value / CAC | 3:1 is a common rule of thumb |

**Attribution:** which channel gets credit for an order when the customer saw several?

| Model | Credit goes to | Bias |
|---|---|---|
| Last click | Final touch before purchase | Favours search and email (close to purchase) |
| First click | First touch | Favours awareness channels |
| Linear | Equal share to all touches | Simple, ignores importance |
| Time decay | More to recent touches | Middle ground |
| Data-driven | Statistical model of paths | Needs a lot of data; a black box |

All attribution models measure correlation along paths. To know whether a channel *causes* extra sales (**incrementality**), run experiments: holdout groups, geo tests, or switching a channel off in some regions (see *A/B Testing*).

**Campaign analysis steps:** define the goal and KPI before launch; set a comparison (control group or pre-period); track spend and results daily; report ROAS and CAC per channel and campaign; check incrementality for big budgets.

## 3. Worked Example
ShopLite's `marketing_spend` table records daily spend per marketing channel. For this example ShopLite also has an attribution table `order_attribution(order_id, mkt_channel)` holding the last-click marketing channel for each order. Gross margin is 40%.

```python
import pandas as pd

spend = pd.DataFrame({
    "date": ["2025-05-01", "2025-05-01", "2025-05-01", "2025-05-02", "2025-05-02", "2025-05-02"],
    "channel": ["search", "social", "email", "search", "social", "email"],
    "spend": [300.0, 250.0, 20.0, 320.0, 260.0, 20.0],
})
orders = pd.DataFrame({
    "order_id": range(1, 11),
    "total_amount": [120, 90, 60, 150, 80, 70, 110, 95, 40, 85],
})
attribution = pd.DataFrame({
    "order_id": range(1, 11),
    "mkt_channel": ["search", "search", "social", "search", "email",
                    "social", "search", "search", "email", "social"],
})

rev = (orders.merge(attribution, on="order_id")
             .groupby("mkt_channel")
             .agg(orders=("order_id", "count"), revenue=("total_amount", "sum")))
cost = spend.groupby("channel")["spend"].sum()
report = rev.join(cost)
report["roas"] = (report["revenue"] / report["spend"]).round(2)
report["cpa"] = (report["spend"] / report["orders"]).round(2)
report["profit_after_ads"] = report["revenue"] * 0.40 - report["spend"]
print(report.to_string())
print("break-even ROAS:", 1 / 0.40)
```

Output:

```text
             orders  revenue  spend  roas    cpa  profit_after_ads
mkt_channel                                                       
email             2      120   40.0  3.00   20.0               8.0
search            5      565  620.0  0.91  124.0            -394.0
social            3      215  510.0  0.42  170.0            -424.0
break-even ROAS: 2.5
```

With a 40% margin every channel needs ROAS above 2.5 to pay for itself on the first order. Email clears it (3.0). Search and social lose money on first orders. Before cutting them, check two things: do these customers come back (compare CAC with CLV, see *CLV*), and would they have bought anyway (incrementality test)?

## 4. Pitfalls
- **ROAS on revenue instead of margin.** ROAS of 2 looks positive but loses money at a 40% margin. Compare with break-even ROAS.
- **Trusting platform-reported conversions.** Ad platforms each claim the same order. Use your own order data and one attribution rule.
- **Last-click as truth.** It undervalues channels that create demand. Test incrementality for big budget decisions.
- **Ignoring time lag.** A campaign today may sell next week. Use an attribution window and report it.
- **Judging on first orders only.** A channel bringing loyal customers can be worth a high CAC. Use CLV : CAC.

## 5. Try It
1. A campaign spent $5,000 and brought 125 new customers with first-order revenue of $9,000. Gross margin is 35%. Compute CAC, ROAS and break-even ROAS. Does the first order pay back?
2. Why might search get most of the credit under last-click attribution?

<details><summary>Answer</summary>

1. CAC = $40; ROAS = 1.8; break-even ROAS = 1 / 0.35 ≈ 2.86. No: first-order profit is 9,000 × 0.35 = $3,150, less than $5,000. It pays back only if repeat purchases add enough margin.
2. Customers often search for the brand right before buying, after discovering it through social, email or word of mouth, so search is the last click.
</details>

## 6. Recall
Q: What is ROAS?
A: Return on ad spend: attributed revenue divided by ad spend.

Q: How do you calculate break-even ROAS?
A: 1 divided by the gross margin percentage; at 40% margin it is 2.5.

Q: What is the difference between CPA and CAC?
A: CPA is spend per conversion of any kind; CAC is spend per newly acquired customer.

Q: Why run incrementality tests in addition to attribution?
A: Attribution assigns credit by correlation along paths; experiments show whether a channel actually causes extra sales.

@@ 3 | TOPIC | Supply Chain Analytics |  | SHOULD
# Supply Chain Analytics

## 1. In Simple Words
**Analogy: a relay race.** The baton passes from supplier to warehouse to courier to customer. The race is only as fast as the slowest runner, and one dropped baton (a late or incomplete delivery) loses the race no matter how fast the others ran.

| Relay race | Supply chain |
|---|---|
| Runners | Supplier, warehouse, carrier |
| Baton | The goods |
| Split times | Lead times per stage |
| Dropped baton | Late, short or damaged delivery |
| Finishing time | Order-to-delivery time for the customer |

Supply chain analytics measures how reliably and quickly goods flow from suppliers to customers, finds bottlenecks, and holds suppliers and carriers to account.

## 2. How It Works
**Key metrics for a retailer like ShopLite:**

| Metric | Formula | Good for |
|---|---|---|
| Supplier lead time | Received date − PO (purchase order) date | Planning reorder points |
| Lead-time variability | Std dev of lead time | Safety stock |
| On-time rate | POs received by promised date / all POs | Supplier reliability |
| In-full rate | POs with full quantity / all POs | Supplier completeness |
| OTIF (on time in full) | POs both on time and in full / all POs | One strict reliability score |
| Fill rate | Units received / units ordered | Volume completeness |
| Order cycle time | Delivered − ordered (customer) | Customer experience |
| Perfect order rate | On time × in full × undamaged × correct paperwork | End-to-end quality |
| Cost to serve | Logistics cost / order | Profitability by region or channel |

**Supplier scorecard:** a table per supplier with OTIF, average lead time and variability, defect/damage rate and cost trend, reviewed monthly. Weighting the measures into one score helps rank suppliers, but always show the parts.

**Analysing delays:** break the order-to-delivery time into stages (order placed → picked → shipped → delivered) to see which stage grew. Plot lead-time distributions, not just averages: a supplier averaging 9 days with some 20-day deliveries is riskier than one with a steady 10.

**Data sources:** purchase orders and goods receipts (ERP), warehouse management system (WMS), carrier tracking, and `orders` for customer delivery.

## 3. Worked Example
ShopLite purchase orders from two suppliers (an extra table for this topic: `purchase_orders(po_id, supplier, ordered, promised, received, qty_ordered, qty_received)`).

```python
import pandas as pd

po = pd.DataFrame({
    "po_id": range(1, 9),
    "supplier": ["Acme", "Acme", "Acme", "Acme", "Birch", "Birch", "Birch", "Birch"],
    "ordered":  pd.to_datetime(["2025-03-01", "2025-03-08", "2025-03-15", "2025-03-22"] * 2),
    "promised": pd.to_datetime(["2025-03-10", "2025-03-17", "2025-03-24", "2025-03-31"] * 2),
    "received": pd.to_datetime(["2025-03-09", "2025-03-17", "2025-03-30", "2025-03-30",
                                "2025-03-11", "2025-03-18", "2025-03-25", "2025-04-01"]),
    "qty_ordered":  [500, 400, 600, 500, 500, 400, 600, 500],
    "qty_received": [500, 400, 600, 450, 500, 400, 600, 500],
})

po["lead_days"] = (po["received"] - po["ordered"]).dt.days
po["on_time"] = po["received"] <= po["promised"]
po["in_full"] = po["qty_received"] >= po["qty_ordered"]
po["otif"] = po["on_time"] & po["in_full"]

card = po.groupby("supplier").agg(
    avg_lead=("lead_days", "mean"),
    lead_std=("lead_days", "std"),
    on_time=("on_time", "mean"),
    in_full=("in_full", "mean"),
    otif=("otif", "mean"),
    fill_rate=("qty_received", "sum"),
)
card["fill_rate"] = card["fill_rate"] / po.groupby("supplier")["qty_ordered"].sum()
print(card.round(2).to_string())
```

Output:

```text
          avg_lead  lead_std  on_time  in_full  otif  fill_rate
supplier                                                       
Acme          10.0      3.37     0.75     0.75   0.5       0.98
Birch         10.0      0.00     0.00     1.00   0.0       1.00
```

Both suppliers average 10 days, but they fail differently. Birch is perfectly predictable: always exactly 10 days, one day later than the 9 days it promises. Fixing the promise date (or planning with 10 days) solves its "lateness" entirely. Acme is unpredictable (std 3.37 days, one delivery 6 days late) and once delivered short, so it needs more safety stock or a performance conversation.

## 4. Pitfalls
- **Averages only.** Equal average lead times can hide very different reliability. Report variability and the distribution.
- **OTIF definitions that differ.** "On time" by day or by hour? "In full" by line or by order? Agree definitions with suppliers in writing.
- **Promised date changed after the fact.** If the system overwrites the original promise, late deliveries look on time. Keep the first promised date.
- **Blaming the supplier for internal delays.** Goods may arrive on time but sit unrecorded at the dock. Separate supplier and warehouse stages.
- **Ignoring cost.** The most reliable supplier may be the most expensive. Show reliability and landed cost together.

## 5. Try It
1. In the example, what would Birch's on-time rate be if its promised dates were one day later?
2. A carrier delivers 950 of 1,000 parcels by the promised date, and 30 of the on-time parcels are damaged. What is the on-time-and-undamaged rate?

<details><summary>Answer</summary>

1. 100%: each received date would equal the new promised date. Its OTIF would also be 100%.
2. (950 − 30) / 1,000 = 92%.
</details>

## 6. Recall
Q: What does OTIF stand for and measure?
A: On time in full: the share of orders delivered by the promised date with the full quantity.

Q: Why report lead-time variability and not only the average?
A: Unpredictable lead times force higher safety stock and cause stock-outs even when the average looks fine.

Q: What is fill rate?
A: Units received (or shipped) divided by units ordered.

Q: What belongs on a supplier scorecard?
A: OTIF, average and variability of lead time, fill rate, defect or damage rate, and cost trend.

@@ 2 | MODULE | Manufacturing |  | NICE
# Manufacturing

Manufacturing BI turns machine, production and quality data into decisions on the factory floor and in planning. The running example is **Norvik Fittings**, a fictional company that stamps and finishes metal brackets and hinges on four press lines, buying steel coil from three suppliers.

Think of a factory as a kitchen during service: machines must be working (maintenance), orders must flow without waiting (efficiency), ingredients must arrive on time (supply chain), and every plate must meet the standard (quality).

- **Predictive Maintenance**: using sensor and failure history to fix machines before they break.
- **Supply chain optimization**: choosing suppliers and quantities by total cost, not just price.
- **Production Efficiency**: OEE and its three losses (availability, performance, quality).
- **Quality Control**: control charts, defect rates and Pareto analysis.

Manufacturing data is often time series from sensors and machine logs, so time-based thinking (rolling averages, intervals between events) matters more here than in retail.

@@ 3 | TOPIC | Predictive Maintenance |  | NICE
# Predictive Maintenance

## 1. In Simple Words
**Analogy: changing your car's brake pads because they started squeaking, not because the calendar says so or because the brakes failed.** The squeak is an early warning; acting on it is cheaper than a breakdown and less wasteful than replacing good pads on a fixed schedule.

| Car brakes | Factory machine |
|---|---|
| Waiting until brakes fail | Reactive maintenance |
| Changing pads every 20,000 km | Preventive (time-based) maintenance |
| Acting on the squeak | Predictive (condition-based) maintenance |
| The squeak | Sensor signal: vibration, temperature, current |

Predictive maintenance uses machine data to estimate when equipment is likely to fail, so repairs are scheduled just in time: fewer breakdowns, less unnecessary servicing.

## 2. How It Works
**Maintenance strategies compared:**

| Strategy | Trigger | Downside |
|---|---|---|
| Reactive | Breakdown | Unplanned downtime, collateral damage |
| Preventive | Calendar or run hours | Replaces parts that still had life |
| Condition-based | Sensor crosses a threshold | Needs sensors and good thresholds |
| Predictive | Model estimates failure risk or remaining useful life | Needs history of failures and data skills |

**Reliability metrics BI reports:**

| Metric | Formula | Meaning |
|---|---|---|
| MTBF (mean time between failures) | Total operating time / number of failures | Higher is better |
| MTTR (mean time to repair) | Total repair time / number of repairs | Lower is better |
| Availability | MTBF / (MTBF + MTTR) | Share of time the machine can run |
| Planned maintenance % | Planned maintenance hours / all maintenance hours | Maturity indicator |

**The data pipeline:** sensors (often via IoT gateways) produce readings every second or minute → stored as time series → aggregated into features per machine per hour or shift (mean, max, rolling trend of vibration and temperature) → joined with the maintenance log (failure dates and causes) → rules or models flag risk → a dashboard and alerts tell planners which machine to service.

**Levels of sophistication:** start with **thresholds** and **trend rules** (vibration rising for 3 days), then **anomaly detection** (reading far from the machine's own normal, using a z-score against a rolling baseline), then **classification models** that predict "failure within 7 days" from labelled history (see *Supervised Learning*).

## 3. Worked Example
Norvik's press P3 logs average vibration (mm/s) per shift. Flag shifts where vibration is more than 3 standard deviations above the press's rolling baseline of the previous 6 shifts, and compute MTBF from the failure log.

```python
import pandas as pd

vib = pd.Series([2.1, 2.0, 2.2, 2.1, 2.3, 2.2, 2.1, 2.4, 2.9, 3.6, 4.4],
                index=pd.RangeIndex(1, 12, name="shift"))
baseline = vib.shift(1).rolling(6).mean()
spread = vib.shift(1).rolling(6).std()
z = (vib - baseline) / spread
alerts = pd.DataFrame({"vibration": vib, "baseline": baseline.round(2), "z": z.round(1)})
print(alerts[z > 3].to_string())

# failure log: operating hours for P3 over a quarter
operating_hours, failures, repair_hours = 1800, 3, 18
mtbf = operating_hours / failures
mttr = repair_hours / failures
availability = mtbf / (mtbf + mttr)
print(f"MTBF {mtbf:.0f} h, MTTR {mttr:.0f} h, availability {availability:.1%}")
```

Output:

```text
       vibration  baseline    z
shift                          
9            2.9      2.22  5.8
10           3.6      2.33  4.2
11           4.4      2.58  3.2
MTBF 600 h, MTTR 6 h, availability 99.0%
```

The alert fires at shift 9 (z = 5.8), when vibration is clearly off its normal level of about 2.2. Notice that z falls in shifts 10 and 11 even though vibration keeps rising: the rising readings enter the rolling baseline and widen its standard deviation. In practice you freeze the baseline (or drop flagged shifts from it) once an alert fires. Scheduling a bearing check after shift 9 costs a planned two-hour stop; waiting for failure has historically meant an average 6-hour repair plus scrapped parts. Note the baseline uses `shift(1)` so the current reading isn't part of its own baseline.

## 4. Pitfalls
- **Too few failures to learn from.** Good machines rarely fail, so models have little data. Start with rules and anomaly detection; pool similar machines.
- **Alert fatigue.** Thresholds set too tight produce constant false alarms that operators learn to ignore. Track precision of alerts and tune.
- **Baselines that include the problem.** A rolling mean that includes the current reading dampens the alert. Exclude the current point and known fault periods.
- **Ignoring operating context.** Vibration is higher at full speed or with thicker steel. Compare like with like (same product, speed).
- **Poor maintenance logs.** Free-text "fixed it" entries make failure causes unusable. Push for coded failure reasons.

## 5. Try It
1. A machine ran 2,000 hours in a year with 4 failures and 40 hours of repair in total. Compute MTBF, MTTR and availability.
2. Why is predictive maintenance hard to evaluate even after it is introduced?

<details><summary>Answer</summary>

1. MTBF = 500 h, MTTR = 10 h, availability = 500 / 510 ≈ 98.0%.
2. Prevented failures are invisible: you can't observe a breakdown that didn't happen. Compare failure rates and downtime before and after, or against similar machines not yet on the programme.
</details>

## 6. Recall
Q: What is the difference between preventive and predictive maintenance?
A: Preventive maintenance follows a fixed schedule; predictive maintenance acts when data shows failure risk rising.

Q: How is MTBF calculated?
A: Total operating time divided by the number of failures.

Q: How is availability calculated from MTBF and MTTR?
A: Availability = MTBF / (MTBF + MTTR).

Q: Why exclude the current reading from a rolling baseline?
A: Including it pulls the baseline towards the anomaly and weakens the alert.

@@ 3 | TOPIC | Supply chain optimization |  | NICE
# Supply chain optimization

## 1. In Simple Words
**Analogy: planning a weekly food shop across three supermarkets.** One has the cheapest prices but is far away (petrol cost and time), one is close but expensive, and one is cheap but often out of stock. The "cheapest" shop depends on the total cost of the trip, not the price tag.

| Food shop | Manufacturing supply chain |
|---|---|
| Price tag | Unit price of steel coil |
| Petrol and time | Freight, duties, handling |
| Out-of-stock risk | Supplier reliability, lead time |
| Total cost of the trip | Total landed cost |
| Splitting the shop between stores | Sourcing from several suppliers |

Supply chain optimisation chooses suppliers, order quantities, stock locations and transport so that customers are served at the lowest total cost and acceptable risk.

## 2. How It Works
**Typical decisions and the analysis behind them:**

| Decision | Analysis |
|---|---|
| Which supplier for each material? | Total landed cost, quality, OTIF, risk |
| How much to order and when? | EOQ, reorder points, forecasts (see *Inventory Optimization*) |
| Where to hold stock? | Network models: warehouse locations vs transport cost and delivery time |
| How to route shipments? | Transportation and routing models |
| How to plan production across plants? | Capacity planning, linear programming |

**Total landed cost per unit** = unit price + freight + duties and taxes + handling + cost of quality problems (scrap, rework from defects) + inventory carrying cost of the lead time + a risk allowance.

**The bullwhip effect.** Small changes in customer demand grow into large swings further up the chain, because each stage over-reacts and orders in batches. Sharing real demand data with suppliers and ordering smaller, more frequent batches dampens it. BI shows it by plotting order variability at each stage.

**Optimisation methods:** analysts usually compare scenarios in spreadsheets or pandas; operations research teams use **linear programming** (minimise cost subject to capacity and demand constraints) with solvers such as Excel Solver, PuLP or OR-Tools. The BI role is often to supply clean inputs and visualise scenario results.

**Risk:** single-source suppliers, long sea freight and geopolitical exposure. Dual sourcing costs more but reduces the chance of a line stoppage. Present cost and risk side by side so managers make the trade-off explicitly.

## 3. Worked Example
Norvik needs 1,200 tonnes of steel coil per year. Three supplier quotes:

```python
import pandas as pd

suppliers = pd.DataFrame({
    "supplier": ["Coilworks", "Easthaven Steel", "Fjordmetal"],
    "price_per_t": [610, 580, 640],
    "freight_per_t": [25, 70, 15],
    "duty_rate": [0.00, 0.05, 0.00],
    "defect_rate": [0.010, 0.030, 0.005],
    "lead_time_days": [14, 45, 10],
})
annual_t = 1200
carrying_rate = 0.20          # yearly cost of holding inventory, as share of value
scrap_cost_per_defective_t = 900

s = suppliers
s["duty_per_t"] = s["price_per_t"] * s["duty_rate"]
s["quality_per_t"] = s["defect_rate"] * scrap_cost_per_defective_t
s["pipeline_per_t"] = (s["price_per_t"] * carrying_rate * s["lead_time_days"] / 365).round(2)
s["landed_per_t"] = s[["price_per_t", "freight_per_t", "duty_per_t",
                       "quality_per_t", "pipeline_per_t"]].sum(axis=1).round(2)
s["annual_cost"] = (s["landed_per_t"] * annual_t).round(0)
print(s[["supplier", "price_per_t", "landed_per_t", "annual_cost"]]
      .sort_values("landed_per_t").to_string(index=False))
```

Output:

```text
       supplier  price_per_t  landed_per_t  annual_cost
      Coilworks          610        648.68     778416.0
     Fjordmetal          640        663.01     795612.0
Easthaven Steel          580        720.30     864360.0
```

The cheapest quote (Easthaven, $580) is the most expensive once freight, duty, scrap and 45 days of inventory in transit are counted: $720 per tonne, about $86,000 a year more than Coilworks. Coilworks wins on cost; Fjordmetal costs about $17,000 more per year but has the shortest lead time and fewest defects, so a 70/30 split could be a sensible way to reduce single-supplier risk.

## 4. Pitfalls
- **Choosing on unit price.** Freight, duty, quality and lead time often reverse the ranking. Always compute landed cost.
- **Ignoring risk.** The cheapest single supplier can stop your line for weeks. Quantify the cost of a stoppage and consider dual sourcing.
- **Static analysis.** Prices, freight rates and exchange rates move. Rebuild the comparison with current inputs and run sensitivities.
- **Local optimisation.** Purchasing saving $10/t while production loses more on scrap is a net loss. Measure end to end.
- **Optimisers fed with bad data.** A linear program confidently returns nonsense from wrong capacities. Validate inputs with operations staff.

## 5. Try It
1. Easthaven offers to cut its price to $540 per tonne. Does it become the cheapest? (Duty and pipeline cost depend on price.)
2. Explain the bullwhip effect in one sentence and name one way to reduce it.

<details><summary>Answer</summary>

1. Duty = 27.00; quality = 27.00; pipeline = 540 × 0.2 × 45/365 ≈ 13.32; landed = 540 + 70 + 27 + 27 + 13.32 = 677.32. Still more than Coilworks at 648.68.
2. Small changes in customer demand become larger swings in orders further up the supply chain; sharing real demand data (or ordering smaller, more frequent batches) reduces it.
</details>

## 6. Recall
Q: What is total landed cost?
A: The full cost of getting a unit into your plant: price, freight, duties, handling, quality costs, carrying cost and risk.

Q: What is the bullwhip effect?
A: The amplification of demand variability as orders move up the supply chain from retailer to manufacturer to suppliers.

Q: Which technique finds the lowest-cost plan subject to capacity and demand constraints?
A: Linear programming, solved with tools like Excel Solver, PuLP or OR-Tools.

Q: Why consider dual sourcing even if it costs more?
A: It reduces the risk and cost of a line stoppage if one supplier fails.

@@ 3 | TOPIC | Production Efficiency |  | NICE
# Production Efficiency

## 1. In Simple Words
**Analogy: a bakery oven over a shift.** The oven could bake 100 loaves an hour for 8 hours. But it was off for cleaning for an hour, ran slower because the dough wasn't ready, and some loaves burned. What you actually got is a fraction of what was possible, and each loss has a different fix.

| Bakery | Production line |
|---|---|
| Oven switched off | Availability loss (downtime) |
| Baking slower than possible | Performance loss (speed) |
| Burned loaves | Quality loss (defects) |
| Good loaves / possible loaves | OEE |

Production efficiency measures how much of a machine's or line's potential output turns into good product. The standard metric is **OEE (Overall Equipment Effectiveness)**.

## 2. How It Works
**OEE = Availability × Performance × Quality**

| Factor | Formula | Loss it captures |
|---|---|---|
| Availability | Run time / Planned production time | Breakdowns, changeovers, waiting for material |
| Performance | (Ideal cycle time × Total count) / Run time | Slow cycles, minor stops |
| Quality | Good count / Total count | Scrap, rework |
| OEE | Good count × Ideal cycle time / Planned production time | All three combined |

Planned production time excludes planned shutdowns (breaks, no orders), so OEE measures how well the planned time was used. **TEEP** extends this to all calendar time, showing unused capacity.

**Benchmarks:** about 85% is often quoted as "world-class" for discrete manufacturing; many plants run at 40–60%. Treat these as rough guides; compare a line mainly with its own history.

**The six big losses** (from Total Productive Maintenance), grouped under the three factors:

| Factor | Losses |
|---|---|
| Availability | Unplanned stops (breakdowns); planned stops such as changeovers and setup |
| Performance | Minor stops; reduced speed |
| Quality | Production rejects; start-up rejects |

**Other efficiency metrics:** throughput (units per hour), cycle time, takt time (available time / customer demand, the pace needed to meet demand), changeover time, labour productivity (units per labour hour), scrap rate.

**BI view:** an OEE dashboard per line and shift, with a waterfall from planned time down to good output, and a Pareto of downtime reasons. Data comes from machine counters, MES (manufacturing execution system) and operator downtime codes.

## 3. Worked Example
Norvik press line 2, one 8-hour shift with a 30-minute break. Downtime: 45 minutes (a die change of 30 minutes plus a 15-minute jam). Ideal cycle time 2 seconds per bracket. Output: 11,000 brackets, of which 330 were scrap.

```python
shift_min, break_min, downtime_min = 480, 30, 45
ideal_cycle_s, total_count, scrap = 2.0, 11_000, 330

planned_min = shift_min - break_min
run_min = planned_min - downtime_min
good = total_count - scrap

availability = run_min / planned_min
performance = (ideal_cycle_s * total_count) / (run_min * 60)
quality = good / total_count
oee = availability * performance * quality
check = good * ideal_cycle_s / (planned_min * 60)

print(f"planned {planned_min} min, run {run_min} min")
print(f"availability {availability:.1%}, performance {performance:.1%}, quality {quality:.1%}")
print(f"OEE {oee:.1%} (check {check:.1%})")
print(f"lost output vs perfect: {planned_min * 60 / ideal_cycle_s - good:.0f} brackets")
```

Output:

```text
planned 450 min, run 405 min
availability 90.0%, performance 90.5%, quality 97.0%
OEE 79.0% (check 79.0%)
lost output vs perfect: 2830 brackets
```

All three factors look decent on their own (90%, 90.5%, 97%), but multiplied they lose about a fifth of potential output: 2,830 brackets. The biggest single loss is availability (45 minutes = 1,350 brackets at ideal speed), and two-thirds of it is the die change. A quick-changeover project (SMED) would be the first improvement to propose.

## 4. Pitfalls
- **Inflated ideal cycle time.** Using a "realistic" cycle time instead of the true ideal hides speed losses and can give performance above 100%. Use the design or best demonstrated rate.
- **Comparing OEE across different machines.** A packaging line and a CNC machine have different natural levels. Compare a line with its own trend.
- **Excluding changeovers as "planned".** It makes OEE look better but hides a big improvement opportunity. Be explicit about what is excluded.
- **Averaging OEE percentages across lines.** Weight by planned time or compute from totals.
- **Uncoded downtime.** "Other" as the top downtime reason makes the Pareto useless. Keep codes short and specific.

## 5. Try It
1. A line had 420 minutes planned, 60 minutes of downtime, an ideal cycle time of 3 seconds, and produced 6,600 units with 132 rejects. Compute OEE.
2. Takt time: Norvik must ship 9,000 hinges per day from 450 minutes of planned time. What is the takt time in seconds?

<details><summary>Answer</summary>

1. Run 360 min. Availability 85.7%; performance 3 × 6,600 / 21,600 = 91.7%; quality 6,468 / 6,600 = 98.0%. OEE ≈ 77.0% (check: 6,468 × 3 / 25,200 = 77.0%).
2. 450 × 60 / 9,000 = 3 seconds per hinge.
</details>

## 6. Recall
Q: What is the OEE formula?
A: OEE = Availability × Performance × Quality, equivalently good count × ideal cycle time / planned production time.

Q: What losses does each OEE factor capture?
A: Availability captures downtime, performance captures slow cycles and minor stops, quality captures scrap and rework.

Q: What is takt time?
A: Available production time divided by customer demand: the pace needed to meet demand.

Q: Why can performance exceed 100%, and what does it mean?
A: The ideal cycle time used is too slow; correct it to the true design or best demonstrated rate.

@@ 3 | TOPIC | Quality Control |  | NICE
# Quality Control

## 1. In Simple Words
**Analogy: checking your body temperature.** Normal varies a little, between about 36.1 and 37.2 °C, and you don't call the doctor for 36.8. But 39 °C, or a slow rise every day for a week, signals something real. You need to know the normal range before you can spot a problem.

| Body temperature | Quality control |
|---|---|
| Normal daily wobble | Common-cause variation |
| Fever | Special-cause variation (something changed) |
| Normal range | Control limits |
| Rising every day | A trend rule on a control chart |

Quality control uses data to keep a process producing within specification and to detect changes before they produce many defects. The main tool is **statistical process control (SPC)** with control charts.

## 2. How It Works
**Two kinds of variation (Shewhart's idea):**

- **Common cause**: the natural noise of a stable process. Reacting to it ("tampering") makes things worse.
- **Special cause**: a real change (worn tool, new material batch). Investigate and fix.

**Control charts** plot a measurement over time with a centre line (mean) and control limits at about ±3 standard deviations of the process. Common types:

| Chart | Data | Example |
|---|---|---|
| X̄-R / X̄-S | Average and range (or std) of small samples | Bracket hole diameter, 5 parts per hour |
| I-MR | Individual values and moving range | One measurement per batch |
| p-chart | Proportion defective | % of hinges failing inspection per day |
| c / u chart | Count of defects | Scratches per panel |

**Signals of special cause** (Western Electric / Nelson rules, simplified):

1. One point outside the 3σ limits.
2. Eight or more consecutive points on one side of the centre line (rules vary between 7 and 9).
3. Six points steadily increasing or decreasing.
4. Two of three points beyond 2σ on the same side.

**Control limits vs specification limits:** control limits come from the process data (what it *does*); specification limits come from the customer or design (what it *must* do). A process can be in control and still produce out-of-spec parts if it is too wide or off-centre.

**Capability:** Cp = (USL − LSL) / 6σ (could it fit?), Cpk = min(USL − mean, mean − LSL) / 3σ (does it fit, given where it is centred?). Cpk ≥ 1.33 is a common target.

**Other quality metrics:** defect rate, first-pass yield (good first time / total), DPMO (defects per million opportunities), cost of poor quality, customer complaints per million units. A **Pareto chart** of defect types shows the vital few causes to fix first.

## 3. Worked Example
Norvik measures the hole diameter on one bracket per batch (target 8.00 mm, spec 7.90–8.10 mm). Phase 1: compute limits from 10 stable batches. Phase 2: check new batches.

```python
import numpy as np

baseline = np.array([8.01, 7.99, 8.00, 8.02, 7.98, 8.00, 8.01, 7.99, 8.00, 8.00])
mean = baseline.mean()
mr_bar = np.abs(np.diff(baseline)).mean()      # average moving range
sigma = mr_bar / 1.128                         # d2 constant for moving ranges of 2
ucl, lcl = mean + 3 * sigma, mean - 3 * sigma
print(f"centre {mean:.3f}, sigma {sigma:.4f}, limits {lcl:.3f} to {ucl:.3f}")

cpk = min(8.10 - mean, mean - 7.90) / (3 * sigma)
print(f"Cpk {cpk:.2f}")

new = np.array([8.01, 8.02, 8.01, 8.03, 8.02, 8.02, 8.03, 8.04, 8.06])
for i, x in enumerate(new, start=1):
    flag = "OUT OF CONTROL" if (x > ucl or x < lcl) else ""
    print(i, x, flag)
above = new > mean
print("8 in a row above centre:", any(above[i:i + 8].all() for i in range(len(above) - 7)))
```

Output:

```text
centre 8.000, sigma 0.0148, limits 7.956 to 8.044
Cpk 2.26
1 8.01 
2 8.02 
3 8.01 
4 8.03 
5 8.02 
6 8.02 
7 8.03 
8 8.04 
9 8.06 OUT OF CONTROL
8 in a row above centre: True
```

The run rule fires at batch 8 (eight in a row above the centre line), one batch before any point crosses the limit and well before any part leaves the 8.10 spec. That is the value of SPC: the punch was wearing, and replacing it after batch 8 avoids scrap. With Cpk 2.26 the stable process has plenty of room inside the specification.

## 4. Pitfalls
- **Using spec limits as control limits.** Specs say what's acceptable, not what's normal. You'd miss drifts until parts are already bad.
- **Tampering.** Adjusting the machine after every small wobble adds variation. Act only on rule signals.
- **Limits from unstable data.** Calculating limits from a period with problems makes them too wide. Use a stable baseline and recalculate after real process changes.
- **Using the overall std for I-charts.** If there's a drift, the overall std is inflated. Use the moving range method.
- **Defect counts without denominators.** 40 defects on a 10,000-unit day is better than 30 on a 2,000-unit day. Use p- or u-charts.

## 5. Try It
1. A process has mean 8.03 mm and σ 0.02 mm, spec 7.90–8.10. Compute Cp and Cpk. What does the difference tell you?
2. Defect counts by type for a month: scratches 120, burrs 85, wrong hole position 20, bent 10, other 15. Which types should the improvement team focus on?

<details><summary>Answer</summary>

1. Cp = 0.20 / 0.12 = 1.67; Cpk = min(0.07, 0.13) / 0.06 = 1.17. The process is narrow enough (Cp) but off-centre towards the upper limit; re-centring it would raise Cpk.
2. Scratches and burrs: together 205 of 250 = 82% of defects (Pareto's vital few).
</details>

## 6. Recall
Q: What is the difference between common-cause and special-cause variation?
A: Common-cause is the natural noise of a stable process; special-cause comes from a real change that should be investigated.

Q: Where are control limits usually placed?
A: At about plus and minus three standard deviations of the process around the centre line.

Q: What is the difference between control limits and specification limits?
A: Control limits describe what the process does, from its data; specification limits describe what the customer requires.

Q: What does Cpk measure?
A: How well the process fits within specification limits given its spread and centring; 1.33 or higher is a common target.

@@ 2 | MODULE | Finance |  | SHOULD
# Finance

Finance is where BI numbers are audited, regulated and tied directly to money, so precision and reconciliation matter even more than elsewhere. This section uses two examples: **Tallyrock Bank**, a fictional retail bank with loans and cards, and **ShopLite's own finance team**.

Think of a finance department as a ship's navigation room: it checks where the ship is (financial performance), watches for storms and rocks (risk), keeps the logbook the authorities inspect (compliance), guards against stowaways (fraud) and decides which passengers are worth keeping (customer lifetime value).

- **Risk Analytics**: credit risk with PD, LGD and EAD, and market risk with Value at Risk.
- **Compliance Reporting**: regulatory reports, controls and reconciliation.
- **Financial Performance**: P&L, margins, budget vs actual and variance analysis.
- **Fraud Detection**: rules, anomaly scores and measuring how good detection is.
- **CLV**: what a customer is worth over their whole relationship, and how that guides marketing spend.

@@ 3 | TOPIC | Risk Analytics |  | SHOULD
# Risk Analytics

## 1. In Simple Words
**Analogy: lending money to friends.** Before you lend, you think: how likely is this friend to not pay me back? If they don't, how much can I still recover (maybe they return the bike they bought)? And how much will they owe at that point? Multiply those and you have a sensible guess at your expected loss.

| Lending to friends | Credit risk |
|---|---|
| Chance they won't pay | PD: probability of default |
| Share you lose after recovering what you can | LGD: loss given default |
| What they owe at that moment | EAD: exposure at default |
| Your expected loss | EL = PD × LGD × EAD |

Risk analytics measures the chance and size of losses: customers not repaying (credit risk), market prices moving against you (market risk), and process or system failures (operational risk). BI analysts build the reports and dashboards that monitor these risks.

## 2. How It Works
**Types of financial risk:**

| Risk | Question | Typical measures |
|---|---|---|
| Credit | Will borrowers repay? | PD, LGD, EAD, expected loss, delinquency rates |
| Market | What if prices, rates or FX move? | Value at Risk (VaR), stress tests |
| Liquidity | Can we pay what's due? | Liquidity ratios, cash-flow gaps |
| Operational | What if processes, people or systems fail? | Loss events, incident counts, key risk indicators |

**Credit risk metrics:**

- **Expected loss (EL) = PD × LGD × EAD**. Banks hold provisions for expected loss and capital for unexpected loss.
- **Delinquency buckets**: share of balances 30, 60, 90+ days past due. 90+ days is commonly used as the default definition, but definitions vary by regulator.
- **Roll rates**: share of accounts moving from one bucket to the next each month; an early warning of rising defaults.
- **Vintage analysis**: loans grouped by origination month and tracked over time, like cohort analysis (see *Cohort Analysis*), to see whether newer loans perform worse.
- **Scorecards**: models predicting PD from application data; BI monitors their stability and accuracy over time.

**Market risk: Value at Risk.** "1-day 95% VaR of $X" means: on 95% of days, the loss should not exceed $X. **Historical VaR** takes past daily returns, applies them to today's portfolio and reads off the 5th percentile loss. VaR says nothing about how bad the worst 5% can be; **Expected Shortfall** (average loss beyond VaR) covers that and is used in newer Basel rules.

**Regulation:** Basel III/IV standards and accounting rules (IFRS 9, CECL in the US) shape how banks measure and report credit losses. Details vary by country (verify current rules).

## 3. Worked Example
Tallyrock Bank's personal loan book, by risk grade:

```python
import numpy as np
import pandas as pd

book = pd.DataFrame({
    "grade": ["A", "B", "C", "D"],
    "ead":   [40_000_000, 25_000_000, 10_000_000, 5_000_000],
    "pd":    [0.005, 0.02, 0.06, 0.15],
    "lgd":   [0.40, 0.45, 0.50, 0.60],
})
book["expected_loss"] = book["pd"] * book["lgd"] * book["ead"]
book["el_rate"] = (book["expected_loss"] / book["ead"]).round(4)
print(book.to_string(index=False))
total_el = book["expected_loss"].sum()
print(f"total EL {total_el:,.0f} = {total_el / book['ead'].sum():.2%} of the book")

# historical 1-day VaR for a $10m bond portfolio from 20 daily returns
returns = np.array([0.002, -0.004, 0.001, -0.012, 0.003, 0.000, -0.006, 0.004, -0.002, 0.005,
                    -0.009, 0.001, 0.002, -0.003, 0.006, -0.001, -0.015, 0.003, 0.002, -0.005])
pnl = returns * 10_000_000
var95 = -np.percentile(pnl, 5)
print(f"1-day 95% historical VaR: {var95:,.0f}")
```

Output:

```text
grade      ead    pd  lgd  expected_loss  el_rate
    A 40000000 0.005 0.40        80000.0    0.002
    B 25000000 0.020 0.45       225000.0    0.009
    C 10000000 0.060 0.50       300000.0    0.030
    D  5000000 0.150 0.60       450000.0    0.090
total EL 1,055,000 = 1.32% of the book
1-day 95% historical VaR: 121,500
```

Grade D is only 6% of the book but 43% of expected loss (450k of 1,055k). A risk dashboard should show both exposure mix and loss mix by grade. The VaR says that on 19 of 20 days the portfolio shouldn't lose more than about $121,500; with only 20 days of history that estimate is very rough (real VaR uses hundreds of days).

## 4. Pitfalls
- **Mixing default definitions.** 90 days past due in one report and 60 in another make numbers incomparable. Use the regulatory definition consistently.
- **Averages across grades.** A stable average PD can hide a shift towards riskier grades. Report by grade and vintage.
- **Treating VaR as the worst case.** It is a threshold exceeded on a known share of days. Show expected shortfall and stress tests.
- **Short history.** Calm years produce low risk estimates. Include stressed periods.
- **Ignoring data lineage.** Regulators ask where each number comes from. Document sources and transformations (see *Data Lineage*).

## 5. Try It
1. A credit card portfolio has EAD $8m, PD 4%, LGD 75%. What is expected loss?
2. What is a vintage analysis and why is it useful in lending?

<details><summary>Answer</summary>

1. 0.04 × 0.75 × 8,000,000 = $240,000.
2. Loans grouped by the month they were issued and tracked month by month for delinquency or default. It shows whether newer lending (after a policy change, for example) performs worse than older lending at the same age.
</details>

## 6. Recall
Q: What is the expected loss formula in credit risk?
A: EL = PD × LGD × EAD: probability of default times loss given default times exposure at default.

Q: What does a 1-day 95% VaR of $1 million mean?
A: On 95% of days, the loss is expected not to exceed $1 million; on the other 5% it can be larger.

Q: What are roll rates?
A: The share of accounts moving from one delinquency bucket to the next each month, an early warning of rising defaults.

Q: What does Expected Shortfall add to VaR?
A: The average loss on the days beyond the VaR threshold, describing how bad the tail is.

@@ 3 | TOPIC | Compliance Reporting |  | SHOULD
# Compliance Reporting (Finance)

## 1. In Simple Words
**Analogy: a tax return backed by a shoebox of receipts.** The return itself is a few pages of numbers, but the tax office can ask how you got each figure, and you must produce the receipts. A good compliance report is the same: correct numbers, on time, with a trail back to the source.

| Tax return | Compliance reporting |
|---|---|
| The form | Regulatory report template |
| Filing deadline | Reporting calendar |
| Receipts | Source data and lineage |
| Checking sums before filing | Reconciliations and controls |
| Inspector asking questions | Auditor or regulator review |

Compliance reporting means producing reports that laws, regulators or auditors require, such as capital and liquidity returns for banks, transaction reports and anti-money-laundering (AML) reports, accurately, on time and with evidence of how each number was produced.

## 2. How It Works
**Examples of finance compliance reporting** (requirements vary by country and change; verify current rules):

| Area | Examples |
|---|---|
| Prudential (bank safety) | Capital adequacy and liquidity reports under Basel standards (for example COREP in the EU, FR Y-9C and call reports in the US) |
| Financial statements | Audited accounts; internal controls over financial reporting (SOX in the US for listed companies) |
| Anti-money-laundering | Suspicious activity reports, large cash transaction reports, sanctions screening evidence |
| Conduct and consumer | Complaint statistics, treatment of vulnerable customers |
| Data protection | Breach reporting under GDPR and similar laws |

**What makes compliance reporting different from normal BI:**

1. **Fixed definitions** set by the regulator, not by the business. A "default" or "large exposure" has a precise legal definition.
2. **Deadlines** with penalties for lateness.
3. **Accuracy and completeness** must be proven: every number reconciles to the general ledger or source system.
4. **Auditability**: lineage from report cell back to source rows, version control of logic, and sign-off records.
5. **Controls**: documented checks run every period, with evidence kept.

**Standard controls in the pipeline:**

| Control | Example |
|---|---|
| Completeness | Row counts and totals match the source extract |
| Reconciliation | Report totals match the general ledger within tolerance |
| Validity | Codes are in allowed lists; dates in the reporting period |
| Variance review | Big movements vs last period are explained |
| Four-eyes sign-off | Preparer and reviewer are different people |

**BCBS 239**, a Basel Committee standard for large banks, sets principles for risk data aggregation and reporting: accuracy, completeness, timeliness and adaptability. It is why banks invest in data lineage and governance.

## 3. Worked Example
Tallyrock Bank's quarterly loan report must reconcile to the general ledger (GL) per product before submission. SQLite example:

```sql
CREATE TABLE loan_report (product TEXT, balance REAL);
INSERT INTO loan_report VALUES
 ('mortgage', 1250000.00), ('personal', 310500.00), ('card', 98200.00);

CREATE TABLE gl_balances (product TEXT, gl_balance REAL);
INSERT INTO gl_balances VALUES
 ('mortgage', 1250000.00), ('personal', 312000.00), ('card', 98200.00), ('auto', 45000.00);

SELECT COALESCE(g.product, r.product)                 AS product,
       r.balance                                      AS report_balance,
       g.gl_balance,
       ROUND(COALESCE(r.balance, 0) - COALESCE(g.gl_balance, 0), 2) AS difference,
       CASE WHEN ABS(COALESCE(r.balance, 0) - COALESCE(g.gl_balance, 0)) <= 100
            THEN 'OK' ELSE 'BREAK' END                AS status
FROM gl_balances g
LEFT JOIN loan_report r ON r.product = g.product
ORDER BY product;
```

Result:

| product | report_balance | gl_balance | difference | status |
|---|---|---|---|---|
| auto | NULL | 45000.0 | -45000.0 | BREAK |
| card | 98200.0 | 98200.0 | 0.0 | OK |
| mortgage | 1250000.0 | 1250000.0 | 0.0 | OK |
| personal | 310500.0 | 312000.0 | -1500.0 | BREAK |

Two breaks to resolve before submission: the **auto** product is missing from the report entirely (a completeness failure, perhaps a new product code not mapped), and **personal** loans are $1,500 short (maybe loans booked on the last day after the report extract ran). Each break is investigated, explained or fixed, and the evidence is filed. (A production version would use a `FULL OUTER JOIN`, supported in SQLite 3.39+ and PostgreSQL, to also catch products in the report but not in the GL.)

## 4. Pitfalls
- **Using business definitions for regulatory numbers.** The marketing "active customer" isn't the regulator's definition. Use the rulebook's definitions and document them.
- **Manual spreadsheet steps.** Copy-paste between workbooks breaks lineage and invites errors. Automate and log every step.
- **Reconciling only totals.** Totals can match while products are mis-classified. Reconcile at the level the report is submitted.
- **Late discovery.** Finding breaks on deadline day forces risky fixes. Run controls daily or weekly during the period.
- **No change control.** Editing report logic without review and versioning fails audits. Use Git, tickets and sign-off.

## 5. Try It
1. Name four controls you would run before submitting a quarterly regulatory report.
2. Why is a reconciliation only at grand-total level not enough?

<details><summary>Answer</summary>

1. Completeness (row counts vs source), reconciliation to the general ledger, validity checks on codes and dates, variance analysis vs last quarter with explanations, and four-eyes sign-off.
2. Errors can cancel out: one product overstated and another understated by the same amount gives a matching total but two wrong report lines.
</details>

## 6. Recall
Q: What makes compliance reporting different from normal BI reporting?
A: Fixed regulatory definitions, hard deadlines, proven accuracy and completeness, auditability and documented controls.

Q: What is a reconciliation in compliance reporting?
A: Checking that report figures match an authoritative source, such as the general ledger, within a tolerance, and explaining any breaks.

Q: What is BCBS 239?
A: A Basel Committee standard setting principles for banks' risk data aggregation and reporting: accuracy, completeness, timeliness and adaptability.

Q: What is four-eyes sign-off?
A: A control where a report prepared by one person is reviewed and approved by a different person.

@@ 3 | TOPIC | Financial Performance |  | SHOULD
# Financial Performance

## 1. In Simple Words
**Analogy: a household budget at the end of the month.** You compare what came in (salary) with what went out (rent, food, fun), see whether you saved money, and check against the budget you planned. If you overspent, you look at which category blew up.

| Household | Business |
|---|---|
| Salary | Revenue |
| Groceries for meals you sold (if you ran a café) | Cost of goods sold (COGS) |
| Rent, phone, subscriptions | Operating expenses |
| What's left | Profit (gross, operating, net) |
| Planned budget | Budget / forecast |
| "Why did we overspend?" | Variance analysis |

Financial performance analysis measures profitability and efficiency over time and against plan, and explains the differences. BI analysts build the P&L dashboards and variance reports finance teams and executives review every month.

## 2. How It Works
**The income statement (P&L) structure:**

| Line | Formula | ShopLite source |
|---|---|---|
| Revenue | Sales net of returns and discounts | `order_items.qty × unit_price` |
| − COGS | Cost of products sold | `qty × products.cost` |
| = Gross profit | Revenue − COGS | |
| − Marketing | Ad spend | `marketing_spend` |
| = Contribution margin | Gross profit − variable costs (marketing, shipping, payment fees) | |
| − Fixed operating costs | Salaries, rent, software | Finance system |
| = EBITDA / operating profit | | |
| − Depreciation, interest, tax | | |
| = Net profit | | |

**Key ratios:**

| Ratio | Formula |
|---|---|
| Gross margin % | Gross profit / Revenue |
| Contribution margin % | Contribution / Revenue |
| Operating margin % | Operating profit / Revenue |
| Marketing as % of revenue | Marketing spend / Revenue |
| Revenue growth % | (This period − last) / last |
| Working-capital measures | Days sales outstanding, days inventory outstanding |

**Budget vs actual (variance analysis):** variance = actual − budget. For revenue a positive variance is favourable; for costs a positive variance is unfavourable. Always label "favourable / unfavourable" rather than relying on signs. Explain large variances by driver (volume, price, mix, cost per unit).

**Accrual vs cash.** The P&L records revenue when earned and costs when incurred, not when cash moves. A BI revenue number from `orders` (order date) may differ from finance's recognised revenue (often at shipment or delivery). Agree which you report.

## 3. Worked Example
ShopLite's gross and contribution margin by category for one month (SQLite).

```sql
CREATE TABLE order_items (order_id INT, product_id INT, qty INT, unit_price REAL);
CREATE TABLE products (product_id INT, name TEXT, category TEXT, cost REAL);
INSERT INTO products VALUES
 (1, 'Stoneware mug', 'Kitchen', 4.0), (2, 'Linen throw', 'Bedding', 22.0),
 (3, 'Bath towel', 'Bath', 6.0);
INSERT INTO order_items VALUES
 (1, 1, 4, 10.0), (2, 2, 1, 55.0), (3, 3, 3, 15.0),
 (4, 1, 2, 10.0), (5, 2, 2, 50.0), (6, 3, 2, 15.0);

SELECT p.category,
       SUM(oi.qty * oi.unit_price)                                 AS revenue,
       SUM(oi.qty * p.cost)                                        AS cogs,
       SUM(oi.qty * (oi.unit_price - p.cost))                      AS gross_profit,
       ROUND(100.0 * SUM(oi.qty * (oi.unit_price - p.cost))
             / SUM(oi.qty * oi.unit_price), 1)                     AS gross_margin_pct
FROM order_items oi
JOIN products p ON p.product_id = oi.product_id
GROUP BY p.category
ORDER BY gross_profit DESC;
```

Result:

| category | revenue | cogs | gross_profit | gross_margin_pct |
|---|---|---|---|---|
| Bedding | 155.0 | 66.0 | 89.0 | 57.4 |
| Bath | 75.0 | 30.0 | 45.0 | 60.0 |
| Kitchen | 60.0 | 24.0 | 36.0 | 60.0 |

Totals: revenue 290, COGS 120, gross profit 170 (58.6%). If marketing spend for the month was $80, contribution is 170 − 80 = 90 (31.0% of revenue).

Variance vs budget (budget: revenue 320, gross profit 185, marketing 70):

| Line | Actual | Budget | Variance | |
|---|---|---|---|---|
| Revenue | 290 | 320 | −30 | Unfavourable |
| Gross profit | 170 | 185 | −15 | Unfavourable |
| Marketing | 80 | 70 | +10 | Unfavourable (cost over budget) |
| Contribution | 90 | 115 | −25 | Unfavourable |

The story: revenue missed by 9% while marketing overspent by 14%, so contribution fell 22% short. Bedding sold one throw at a discount ($50 instead of $55), which also trimmed its margin.

## 4. Pitfalls
- **Signs without labels.** "+10" for marketing looks good but is overspend. Label favourable/unfavourable.
- **BI revenue that doesn't match finance.** Order-date revenue vs recognised revenue, gross vs net of returns, with or without tax. Reconcile and document.
- **Margin on list price.** Use actual selling price after discounts.
- **Ignoring returns.** A category with high returns looks profitable until refunds are deducted.
- **Averaging margins.** Average of category margin % isn't the total margin %. Compute from totals.

## 5. Try It
1. Using the example, what is the average of the three category gross margins, and why is it different from the total margin of 58.6%?
2. Budgeted COGS was $130 and actual $120. Is the variance favourable? What else should you check before celebrating?

<details><summary>Answer</summary>

1. (57.4 + 60.0 + 60.0) / 3 = 59.1%. It weights each category equally, while the total margin weights by revenue; Bedding is the biggest category and has the lowest margin.
2. Favourable by $10 in isolation, but revenue was also below budget. COGS fell because fewer items were sold; check COGS as a % of revenue (41.4% vs a budgeted 40.6% if budget revenue was 320), which is slightly worse.
</details>

## 6. Recall
Q: What is gross profit?
A: Revenue minus cost of goods sold.

Q: What is contribution margin?
A: Gross profit minus variable costs such as marketing, shipping and payment fees.

Q: Is a positive cost variance (actual above budget) favourable?
A: No. For costs, actual above budget is unfavourable; always label variances explicitly.

Q: Why might BI revenue differ from finance's reported revenue?
A: Different recognition timing (order vs shipment), returns, discounts, tax or shipping treatment.

@@ 3 | TOPIC | Fraud Detection |  | SHOULD
# Fraud Detection

## 1. In Simple Words
**Analogy: a shop security guard.** The guard knows the usual customers and their habits. Someone trying on ten watches, paying with three different cards, at closing time, gets a closer look. Most people who get a second look are innocent, so the guard must balance catching thieves against annoying honest shoppers.

| Security guard | Fraud detection |
|---|---|
| Knowing usual habits | Customer behaviour profile |
| Suspicious signs | Rules and risk features |
| A closer look | Alert, review or step-up check (e.g. one-time code) |
| Annoying honest shoppers | False positives |
| Missing a thief | False negatives |

Fraud detection finds transactions or accounts that are likely fraudulent, using rules, anomaly detection and machine learning, and measures how well it works.

## 2. How It Works
**Common fraud types:** stolen card used online (card-not-present), account takeover, fake accounts to abuse promotions, refund and return fraud, first-party fraud ("item never arrived"), and money laundering patterns.

**Detection layers:**

| Layer | Example | Strength | Weakness |
|---|---|---|---|
| Rules | Block if billing and shipping countries differ and amount > $500 | Transparent, fast to deploy | Easy to game, many false positives |
| Velocity checks | More than 3 cards tried on one account in 10 minutes | Catches card testing | Needs real-time data |
| Anomaly detection | Amount far above this customer's normal (z-score) | Finds new patterns | Unusual ≠ fraud |
| Supervised models | Gradient boosting trained on labelled fraud | Highest accuracy | Needs labels; can drift |
| Network analysis | Many accounts sharing one device or address | Finds fraud rings | Complex |

**Measuring detection:** fraud is rare (often well under 1% of transactions), so accuracy is useless: flagging nothing gives 99%+ accuracy. Use:

| Metric | Formula | Question |
|---|---|---|
| Precision | True frauds flagged / all flagged | How many alerts are real? |
| Recall | True frauds flagged / all frauds | How much fraud do we catch? |
| False positive rate | Good transactions flagged / all good | How many customers do we bother? |
| Fraud loss rate | Fraud losses / total sales (often in basis points) | The money outcome |

There is always a trade-off: lowering a threshold raises recall and lowers precision. Choose the threshold by cost: cost of missed fraud vs cost of reviews and declined good customers.

**Labels arrive late.** Chargebacks can come weeks after the transaction, so recent periods look cleaner than they are. Report fraud by transaction date with a maturity note.

## 3. Worked Example
Tallyrock Bank's card transactions for one customer, plus a portfolio-level evaluation of a rule.

```python
import pandas as pd

tx = pd.DataFrame({
    "tx_id": range(1, 9),
    "amount": [25.0, 40.0, 32.0, 28.0, 35.0, 30.0, 650.0, 38.0],
    "country": ["GB", "GB", "GB", "GB", "GB", "GB", "BR", "GB"],
})
history = tx.iloc[:6]
mean, std = history["amount"].mean(), history["amount"].std()
tx["z"] = ((tx["amount"] - mean) / std).round(1)
tx["rule_country"] = tx["country"] != "GB"
tx["alert"] = (tx["z"] > 3) | tx["rule_country"]
print(f"baseline mean {mean:.2f}, std {std:.2f}")
print(tx[tx["alert"]].to_string(index=False))

# evaluate a rule on 10,000 labelled transactions
tp, fp, fn, tn = 40, 160, 20, 9780
precision = tp / (tp + fp)
recall = tp / (tp + fn)
fpr = fp / (fp + tn)
print(f"precision {precision:.0%}, recall {recall:.0%}, false positive rate {fpr:.2%}")
```

Output:

```text
baseline mean 31.67, std 5.32
 tx_id  amount country     z  rule_country  alert
     7   650.0      BR 116.3          True   True
precision 20%, recall 67%, false positive rate 1.61%
```

Transaction 7 trips both the amount anomaly and the foreign-country rule; transaction 8 ($38) is normal. At portfolio level the rule catches two-thirds of fraud, but four of every five alerts are genuine customers. If a review costs $5 and an average fraud $300, the 200 alerts cost $1,000 and save $12,000, which is worth it; the next step is to add features (device, merchant type, velocity) to raise precision.

## 4. Pitfalls
- **Reporting accuracy.** With rare fraud, accuracy is always high. Use precision, recall and loss rate.
- **Ignoring customer friction.** Declining good customers loses sales and loyalty. Track false positives and their cost.
- **Unmatured labels.** Recent data looks fraud-free until chargebacks arrive. Use a maturity window.
- **Static rules.** Fraudsters adapt within weeks. Monitor rule performance monthly and retire weak rules.
- **Biased features.** Rules on country or postcode can discriminate unfairly and may be illegal in some contexts. Review features for fairness (see *Bias Recognition*).

## 5. Try It
1. A model flags 500 transactions; 150 are fraud. There were 200 frauds in total. Compute precision and recall.
2. Why is a supervised fraud model trained on last year's data likely to get worse over time?

<details><summary>Answer</summary>

1. Precision = 150 / 500 = 30%; recall = 150 / 200 = 75%.
2. Fraud patterns change as fraudsters adapt (concept drift), and customer behaviour shifts too. Monitor performance and retrain regularly.
</details>

## 6. Recall
Q: Why is accuracy a poor metric for fraud detection?
A: Fraud is rare, so a model that flags nothing still scores very high accuracy while catching no fraud.

Q: What do precision and recall mean for fraud alerts?
A: Precision is the share of alerts that are real fraud; recall is the share of all fraud that was flagged.

Q: What is a velocity check?
A: A rule that counts events in a short time window, such as several cards tried on one account within minutes.

Q: Why does fraud data need a maturity window?
A: Fraud labels such as chargebacks arrive weeks later, so recent periods look cleaner than they really are.

@@ 3 | TOPIC | CLV | Customer lifetime value | SHOULD
# CLV (Customer Lifetime Value)

## 1. In Simple Words
**Analogy: a coffee shop regular.** One latte is $4, but a regular buys three a week for years. Seen that way, giving them a free drink on their birthday is cheap. Customer lifetime value is the value of the whole relationship, not one purchase.

| Coffee shop | CLV |
|---|---|
| One latte | One order (AOV) |
| Three a week | Purchase frequency |
| For years | Customer lifespan / retention |
| Profit on each latte | Gross margin |
| Free birthday drink | Spend you can justify to keep or win customers |

CLV estimates the total profit a customer brings over their relationship with the business. It tells you how much you can afford to spend to acquire (CAC) and retain customers, and which segments to prioritise.

## 2. How It Works
**Three common approaches:**

**1. Historical CLV**: sum of actual margin per customer to date. Simple and factual, but ignores the future and is unfair to new customers.

**2. Simple formula (average-based):**

CLV = AOV × purchases per year × gross margin % × expected lifespan in years

**3. Retention-based formula** (with a discount rate):

CLV = m × r / (1 + d − r)

where m = annual margin per customer, r = annual retention rate, d = discount rate. This assumes margin arrives at the end of each year and only for customers who stay. Variants that include the first year's margin add m. Use one version consistently and state it.

**4. Predictive models**: probabilistic models such as BG/NBD with Gamma-Gamma (Python package `lifetimes` or its successors) or machine learning predict each customer's future purchases. Better for individual-level targeting; need more data and validation.

**Using CLV:**

| Use | How |
|---|---|
| Marketing budget | Keep CAC well below CLV; CLV : CAC ≥ 3 is a common rule of thumb |
| Segmentation | Compare CLV by acquisition channel, first product or country |
| Retention | Prioritise retention offers for high-CLV customers at risk |
| Payback period | Months until cumulative margin covers CAC |

**CLV by cohort:** track cumulative margin per customer by signup month (see *Cohort Analysis*). It shows whether newer customers are worth more or less than older ones.

## 3. Worked Example
ShopLite: historical margin per customer, then a simple forward-looking CLV by acquisition segment.

```python
import pandas as pd

orders = pd.DataFrame({
    "customer_id": [1, 1, 1, 2, 3, 3, 4, 4, 4, 4, 5],
    "total_amount": [60, 45, 75, 120, 40, 50, 30, 35, 40, 45, 200],
})
customers = pd.DataFrame({
    "customer_id": [1, 2, 3, 4, 5],
    "segment": ["consumer", "consumer", "consumer", "consumer", "business"],
})
margin_rate = 0.40

hist = (orders.groupby("customer_id")
              .agg(orders=("total_amount", "size"), revenue=("total_amount", "sum"))
              .join(customers.set_index("customer_id")))
hist["margin_to_date"] = hist["revenue"] * margin_rate
print(hist.to_string())

# simple CLV formula per segment, using assumed yearly figures
seg = pd.DataFrame({
    "aov": [50.0, 200.0],
    "orders_per_year": [3.0, 2.0],
    "retention": [0.60, 0.80],
}, index=["consumer", "business"])
d = 0.10
seg["annual_margin"] = seg["aov"] * seg["orders_per_year"] * margin_rate
seg["clv"] = (seg["annual_margin"] * seg["retention"] / (1 + d - seg["retention"])).round(2)
print(seg.to_string())
```

Output:

```text
             orders  revenue   segment  margin_to_date
customer_id                                           
1                 3      180  consumer            72.0
2                 1      120  consumer            48.0
3                 2       90  consumer            36.0
4                 4      150  consumer            60.0
5                 1      200  business            80.0
            aov  orders_per_year  retention  annual_margin     clv
consumer   50.0              3.0        0.6           60.0   72.00
business  200.0              2.0        0.8          160.0  426.67
```

Consumer CLV ≈ $72 (60 × 0.6 / 0.5), business ≈ $427 (160 × 0.8 / 0.3). With the 3:1 rule, ShopLite can justify a CAC of up to about $24 for consumers and $142 for business buyers. Compare that with the *Marketing Campaigns* example, where search cost $124 per order: worth it only if it brings business customers.

## 4. Pitfalls
- **CLV on revenue instead of margin.** Revenue-based CLV justifies acquisition spend that loses money. Use margin.
- **One CLV for everyone.** The average hides huge segment differences. Compute by segment, channel or cohort.
- **Too-optimistic retention.** A 90% retention assumption more than doubles CLV compared with 70%. Base it on observed cohort data and show sensitivity.
- **Ignoring discounting and time.** $100 in five years is worth less than $100 now, and long horizons are uncertain. Discount and cap the horizon.
- **Treating predicted CLV as fact.** It is an estimate; validate predictions against what customers actually did later.

## 5. Try It
1. Compute consumer CLV with the formula if retention improved from 60% to 70% (other inputs unchanged).
2. A customer segment has CLV $90 and CAC $45. Is acquisition attractive? What else would you check?

<details><summary>Answer</summary>

1. 60 × 0.7 / (1 + 0.1 − 0.7) = 42 / 0.4 = $105, up from $72: a 10-point retention gain lifts CLV by 46%.
2. CLV : CAC = 2:1, below the 3:1 rule of thumb, so it's marginal. Check the payback period (months to recover $45 of margin), how reliable the retention estimate is, and whether the channel brings customers who would have come anyway.
</details>

## 6. Recall
Q: What does CLV measure?
A: The total profit a customer is expected to generate over their whole relationship with the business.

Q: Give a simple CLV formula.
A: CLV = AOV × purchases per year × gross margin % × expected lifespan in years.

Q: What is the retention-based CLV formula?
A: CLV = m × r / (1 + d − r), with m annual margin, r retention rate and d discount rate.

Q: What CLV to CAC ratio is a common rule of thumb?
A: About 3:1 or higher.

@@ 2 | MODULE | Healthcare |  | NICE
# Healthcare

Healthcare BI helps hospitals treat more patients safely with limited beds, staff and money, while meeting strict privacy and reporting rules. The running example is **Kestrel Valley Hospital**, a fictional 300-bed general hospital with an emergency department (ED), wards and operating theatres.

Think of a hospital as a busy airport: patients arrive (admissions) and depart (discharges), beds are gates that must be turned around quickly, delays cascade from one area to the next, and everything is recorded for regulators.

- **Patient management**: length of stay, readmissions, missed appointments and patient flow.
- **Hospital Efficiency**: bed occupancy, ED waiting times, theatre utilisation and staffing.
- **Compliance Reporting**: quality and safety reporting, privacy rules (HIPAA in the US, GDPR in Europe), de-identification and small-number suppression.
- **Public Health**: rates per 100,000, age standardisation and disease surveillance at population level.

Health data is sensitive personal data in almost every jurisdiction. Every example here uses fictional, aggregated data, and the privacy rules apply to all of them.

@@ 3 | TOPIC | Patient management |  | NICE
# Patient management

## 1. In Simple Words
**Analogy: a hotel's front desk.** It tracks who checks in, how long they stay, who checks out, and who comes back unexpectedly the next week because something went wrong. A guest returning because the room was bad is a quality problem, not a loyalty success.

| Hotel | Hospital |
|---|---|
| Check-in | Admission |
| Nights stayed | Length of stay (LOS) |
| Check-out | Discharge |
| Coming back because something went wrong | Unplanned readmission |
| Booked guest who never arrives | Outpatient no-show (DNA, "did not attend") |

Patient management analytics follows patients through the hospital to improve outcomes and flow: how long they stay, whether they come back unexpectedly, and whether appointments are used.

## 2. How It Works
**Key metrics:**

| Metric | Formula | Note |
|---|---|---|
| Length of stay (LOS) | Discharge date − admission date (in days; same-day stays often count as 0) | Report median and mean; LOS is right-skewed |
| ALOS (average LOS) | Total inpatient days / discharges | Compare within the same specialty or diagnosis group |
| 30-day readmission rate | Discharges followed by an unplanned admission within 30 days / eligible discharges | Exclude planned readmissions (e.g. scheduled chemotherapy) and deaths |
| No-show (DNA) rate | Missed appointments / booked appointments | Drives reminder and overbooking policies |
| Delayed discharge days | Days patients are medically fit but still in hospital | Often waiting for social care |
| Patient flow | Admissions, discharges and occupancy by hour of day | Shows bottlenecks |

**Risk adjustment.** Sicker, older patients stay longer and are readmitted more. Comparing raw rates between wards, doctors or hospitals is unfair. Compare within diagnosis groups (such as DRGs) or use risk-adjusted expected values: observed / expected ratio.

**Typical analyses:**

- LOS distribution by specialty, with outliers ("long-stayers" over 21 days) reviewed.
- Readmission rates by discharge diagnosis, day of week, and whether follow-up was booked.
- No-show rates by appointment lead time, age group and reminder method, to target text reminders.
- Discharge timing: share of discharges before noon, which frees beds for the day's admissions.

**Data sources:** the patient administration system (PAS) or electronic health record (EHR), with admission, discharge and appointment events.

## 3. Worked Example
Kestrel Valley's discharges for one month (patient IDs are pseudonyms). Compute LOS and the 30-day readmission rate.

```python
import pandas as pd

adm = pd.DataFrame({
    "patient": ["P1", "P2", "P3", "P1", "P4", "P5", "P2", "P6"],
    "admit":     pd.to_datetime(["2025-03-01", "2025-03-02", "2025-03-03", "2025-03-20",
                                 "2025-03-05", "2025-03-06", "2025-05-10", "2025-03-08"]),
    "discharge": pd.to_datetime(["2025-03-05", "2025-03-04", "2025-03-13", "2025-03-23",
                                 "2025-03-06", "2025-03-09", "2025-05-12", "2025-03-30"]),
    "planned":   [False, False, False, False, False, False, False, False],
})
adm["los"] = (adm["discharge"] - adm["admit"]).dt.days
print("mean LOS", round(adm["los"].mean(), 1), "median LOS", adm["los"].median())

adm = adm.sort_values(["patient", "admit"])
adm["next_admit"] = adm.groupby("patient")["admit"].shift(-1)
adm["next_planned"] = adm.groupby("patient")["planned"].shift(-1, fill_value=False)
gap = (adm["next_admit"] - adm["discharge"]).dt.days
adm["readmit_30"] = gap.le(30) & ~adm["next_planned"]

march = adm[adm["discharge"].dt.month == 3]
print(march[["patient", "admit", "discharge", "los", "readmit_30"]].to_string(index=False))
print(f"30-day readmission rate (March discharges): {march['readmit_30'].mean():.1%}")
```

Output:

```text
mean LOS 5.9 median LOS 3.0
patient      admit  discharge  los  readmit_30
     P1 2025-03-01 2025-03-05    4        True
     P1 2025-03-20 2025-03-23    3       False
     P2 2025-03-02 2025-03-04    2       False
     P3 2025-03-03 2025-03-13   10       False
     P4 2025-03-05 2025-03-06    1       False
     P5 2025-03-06 2025-03-09    3       False
     P6 2025-03-08 2025-03-30   22       False
30-day readmission rate (March discharges): 14.3%
```

Mean LOS (5.9 days) is well above the median (3.0) because one 22-day stay (P6) pulls it up. P1 came back 15 days after discharge (one readmission out of seven March discharges). P2's return was 66 days later, outside the window. P6's 22-day stay should be reviewed as a long-stayer (delayed discharge?).

## 4. Pitfalls
- **Mean LOS only.** One long stay distorts it. Report median and the share of long-stayers too.
- **Counting planned readmissions.** Scheduled treatment cycles aren't failures. Exclude them using admission type.
- **Not risk-adjusting.** A ward treating frailer patients looks worse on raw rates. Compare within case-mix groups or use observed/expected.
- **Readmissions to other hospitals missed.** Your own data only sees returns to your hospital. Note the limitation or use regional data.
- **Incomplete recent periods.** March's 30-day readmissions aren't known until the end of April. Report with a lag.

## 5. Try It
1. A ward had 120 discharges in a month and 900 inpatient days. What is its ALOS?
2. Why should the readmission rate for March discharges not be reported on 5 April?

<details><summary>Answer</summary>

1. 900 / 120 = 7.5 days.
2. Patients discharged late in March still have days left in their 30-day window, so readmissions are incomplete. Wait until the end of April.
</details>

## 6. Recall
Q: How is length of stay calculated?
A: Discharge date minus admission date in days; same-day stays are often counted as zero.

Q: What is a 30-day readmission rate?
A: The share of eligible discharges followed by an unplanned admission within 30 days.

Q: Why should hospitals' outcome rates be risk-adjusted?
A: Patients differ in age and severity, so raw rates unfairly penalise hospitals or wards treating sicker patients.

Q: Why report median LOS as well as mean?
A: LOS is right-skewed; a few very long stays pull the mean up.

@@ 3 | TOPIC | Hospital Efficiency |  | NICE
# Hospital Efficiency

## 1. In Simple Words
**Analogy: a busy restaurant on a Saturday night.** Tables (beds) must be cleared and reset quickly, the queue at the door (emergency department) shouldn't grow, the kitchen (operating theatre) should never sit idle while orders wait, and you need the right number of waiters on shift.

| Restaurant | Hospital |
|---|---|
| Tables | Beds |
| Table turnover | Bed turnover, discharge timing |
| Queue at the door | ED waiting times |
| Kitchen time actually cooking | Theatre utilisation |
| Waiters per shift | Nurse staffing ratios |

Hospital efficiency analytics measures how well beds, theatres, staff and time are used, so more patients are treated safely without long waits.

## 2. How It Works
**Key metrics:**

| Metric | Formula | Watch out |
|---|---|---|
| Bed occupancy | Occupied bed-days / available bed-days | Very high occupancy (often quoted above about 85%) makes it hard to admit emergencies |
| Bed turnover | Discharges / available beds (per period) | |
| Turnover interval | (Available bed-days − occupied bed-days) / discharges | Average days a bed sits empty between patients |
| ED length of stay | Departure time − arrival time | Many systems set targets (e.g. a 4-hour standard in England; verify current targets) |
| Door-to-provider time | First clinician seen − arrival | |
| Left without being seen | Patients leaving before assessment / arrivals | Safety signal |
| Theatre utilisation | Used session minutes / scheduled session minutes | Count only time with a patient in the room |
| Cancelled operations on the day | Cancelled / scheduled | Often due to no bed |
| Staffing | Patients per nurse per shift, overtime %, agency spend | |

**Flow thinking.** Departments are linked: if wards don't discharge, beds aren't free, ED patients wait for admission ("boarding"), and ED waits rise. Efficiency problems often show up in one place but start in another. Plot admissions and discharges by hour: if discharges peak at 4 p.m. and admissions at 11 a.m., patients wait in ED all afternoon.

**Little's Law** links the three: average number in a system = arrival rate × average time in the system. If 10 patients arrive at ED per hour and each stays 4 hours, about 40 are in ED on average. Cutting stay time to 3 hours brings that to 30.

**Efficiency vs quality.** Shorter stays and higher occupancy look efficient but can raise readmissions and harm. Always pair efficiency metrics with quality metrics (see *Patient management*).

## 3. Worked Example
Kestrel Valley's medical ward: 40 beds, a 30-day month, census taken at midnight each night.

```python
beds, days = 40, 30
occupied_bed_days = 1_116        # sum of midnight census over the month
discharges = 150
arrivals_per_hour, ed_hours = 10, 4.2

available = beds * days
occupancy = occupied_bed_days / available
turnover_interval = (available - occupied_bed_days) / discharges
alos = occupied_bed_days / discharges
in_ed = arrivals_per_hour * ed_hours

print(f"occupancy {occupancy:.1%}")
print(f"turnover interval {turnover_interval:.2f} days, ALOS {alos:.2f} days")
print(f"average patients in ED (Little's Law): {in_ed:.0f}")

# theatre: two 4-hour sessions, with patient-in-room minutes
scheduled = 2 * 240
used = 150 + 175
print(f"theatre utilisation {used / scheduled:.1%}")
```

Output:

```text
occupancy 93.0%
turnover interval 0.56 days, ALOS 7.44 days
average patients in ED (Little's Law): 42
theatre utilisation 67.7%
```

The ward runs at 93% occupancy, with beds empty only about half a day between patients: there is little room for emergency admissions, which explains ED boarding. Meanwhile theatres use only 68% of scheduled time. The proposal to managers: look at early-in-the-day discharges on the ward (to free beds before ED peaks) and at theatre start times and cancellations, not at adding beds first.

## 4. Pitfalls
- **Midnight census only.** Day-case patients who arrive and leave the same day never appear at midnight. Use hourly occupancy for flow analysis.
- **Utilisation that counts the wrong time.** Including set-up and clean-up as "used" inflates theatre utilisation. Define precisely.
- **Efficiency without quality.** Pushing occupancy and short stays can increase harm and readmissions. Show quality metrics alongside.
- **Averages hiding peaks.** Average ED wait of 2 hours can include many 8-hour waits on Monday evenings. Show distributions and percentiles (e.g. 95th).
- **Blaming the department where delays show up.** ED waits often start with ward discharges or social care. Follow the flow.

## 5. Try It
1. A 25-bed ward had 690 occupied bed-days in a 30-day month and 115 discharges. Compute occupancy and turnover interval.
2. ED gets 12 arrivals per hour and holds an average of 60 patients. What is the average time in ED?

<details><summary>Answer</summary>

1. Available bed-days 750; occupancy = 690 / 750 = 92%; turnover interval = (750 − 690) / 115 ≈ 0.52 days.
2. By Little's Law, time = number in system / arrival rate = 60 / 12 = 5 hours.
</details>

## 6. Recall
Q: How is bed occupancy calculated?
A: Occupied bed-days divided by available bed-days for the period.

Q: What is Little's Law?
A: Average number in a system equals arrival rate times average time in the system.

Q: How is theatre utilisation usually defined?
A: Minutes with a patient in the theatre divided by scheduled session minutes.

Q: Why pair efficiency metrics with quality metrics in hospitals?
A: Pushing for shorter stays and higher occupancy can harm patients and raise readmissions.

@@ 3 | TOPIC | Compliance Reporting |  | NICE
# Compliance Reporting (Healthcare)

## 1. In Simple Words
**Analogy: a doctor's sealed envelope.** The doctor passes summary results to the health ministry so it can track quality, but never the patient's name or anything that would let someone work out who it is. The envelope carries what's required and nothing that identifies a person.

| Sealed envelope | Healthcare compliance reporting |
|---|---|
| Required summary results | Mandated quality and safety measures |
| No name on it | De-identification |
| Nothing that lets you guess who | Small-number suppression, removing quasi-identifiers |
| Rules on who can open it | Access controls, minimum necessary access |

Healthcare compliance reporting delivers the measures that regulators, payers and accreditation bodies require (quality, safety, activity), while protecting patient privacy under laws such as HIPAA in the US and GDPR in Europe.

## 2. How It Works
**What gets reported** (varies by country and changes; verify current requirements):

| Type | Examples |
|---|---|
| Quality measures | Readmission and mortality rates, infection rates (e.g. central-line infections), timely treatment measures |
| Patient safety | Serious incidents, falls, medication errors, "never events" |
| Activity and finance | Admissions, procedures, costs for payment systems (DRG coding) |
| Waiting times | ED and elective waiting-time standards |
| Public health | Notifiable diseases (see *Public Health*) |

**Privacy law essentials for analysts:**

| Law / concept | Key points for BI |
|---|---|
| HIPAA (US) | Protected health information (PHI) may be used and disclosed only under its rules; "minimum necessary" access; de-identification by the **Safe Harbor** method (remove 18 listed identifiers, such as names, most dates except year, small geographic units, record numbers) or **Expert Determination** |
| GDPR (EU/UK) | Health data is "special category" data needing a specific legal basis; pseudonymised data is still personal data; truly anonymised data is outside GDPR |
| Pseudonymisation | Replace identifiers with a code; the key is kept separately. Reduces risk, doesn't remove legal duties |
| Small-number suppression | Hide counts below a threshold so individuals can't be identified. Thresholds differ: for example CMS in the US requires suppressing cells of 1–10 in many data uses (verify for your context) |

**Building compliant reports:**

1. Use the **official measure specification** (numerator, denominator, exclusions, time window) exactly.
2. Work with **minimum necessary data**: aggregate early, drop direct identifiers.
3. Apply **suppression** and **complementary suppression** (also hide another cell so the suppressed one can't be calculated from totals).
4. Keep **lineage and audit logs** of who accessed what.
5. Have a **clinical and governance review** before publication.

## 3. Worked Example
Kestrel Valley publishes hospital-acquired infection counts by ward. Its rule: suppress counts from 1 to 10 (0 may be shown), and if only one cell in a row is suppressed, suppress the next-smallest too so it can't be back-calculated from the total.

```python
import pandas as pd

infections = pd.DataFrame({
    "ward": ["Cardiology", "Surgery", "Medicine", "Paediatrics"],
    "patients": [820, 1240, 1610, 410],
    "infections": [14, 7, 22, 0],
})
total = int(infections["infections"].sum())

def suppress(df, col, low=1, high=10):
    out = df.copy()
    small = out[col].between(low, high)
    if small.sum() == 1:                     # complementary suppression
        candidates = out.loc[~small & (out[col] > 0), col]
        small |= out.index == candidates.idxmin()
    out[col] = out[col].astype(object)
    out.loc[small, col] = "suppressed"
    return out

published = suppress(infections, "infections")
print(published.to_string(index=False))
print("published total:", total)
```

Output:

```text
       ward  patients infections
 Cardiology       820 suppressed
    Surgery      1240 suppressed
   Medicine      1610         22
Paediatrics       410          0
published total: 43
```

Surgery's 7 is suppressed, and Cardiology's 14 (the next-smallest non-zero count) is also suppressed, because otherwise 43 − 22 − 14 − 0 would reveal Surgery's 7. Rates per 1,000 patients can be shown for unsuppressed wards. Before publishing, the measure definition (which infections count, from which day of stay) is checked against the official specification.

## 4. Pitfalls
- **Suppressing one cell but publishing totals.** The hidden value can be computed by subtraction. Use complementary suppression.
- **Thinking pseudonymised means anonymous.** Under GDPR pseudonymised data is still personal data. Combining age, postcode and admission date can re-identify people.
- **Using local definitions.** A "readmission" defined differently from the official measure makes the report non-compliant. Follow the specification exactly.
- **Too much access.** Analysts with full patient records "just in case" breach minimum-necessary principles. Use aggregated or de-identified extracts.
- **Exports to personal tools.** Downloading patient-level data to a laptop or unapproved cloud tool is a common breach cause. Use approved, secured environments.

## 5. Try It
1. Why is a table showing "Ward X, age 97, female, admitted 3 March: 1 fall" a privacy risk even without a name?
2. A row shows counts 4, 25, 30 and a total of 59. Which cells should be suppressed under a 1–10 rule with complementary suppression?

<details><summary>Answer</summary>

1. The combination of ward, exact age, sex and date (quasi-identifiers) could identify the individual to staff, family or the press. Aggregate ages into bands, dates into months, and suppress small counts.
2. Suppress the 4, and also the 25 (the next-smallest), so neither can be derived from the total of 59.
</details>

## 6. Recall
Q: What is HIPAA's Safe Harbor de-identification method?
A: Removing 18 specified identifiers, such as names, most date elements and small geographic units, so the data is no longer protected health information.

Q: Is pseudonymised health data still personal data under GDPR?
A: Yes; only truly anonymised data falls outside GDPR.

Q: What is complementary suppression?
A: Hiding an additional cell so a suppressed small count can't be calculated from totals.

Q: Why must official measure specifications be followed exactly?
A: Compliance reports must match the regulator's numerator, denominator, exclusions and time window to be valid and comparable.

@@ 3 | TOPIC | Public Health |  | NICE
# Public Health

## 1. In Simple Words
**Analogy: a weather service for disease.** It doesn't treat individual patients; it watches the whole population, spots storms forming (outbreaks), compares regions fairly, and warns people early. Like weather, it relies on many reporting stations and on comparing today with what's normal for the season.

| Weather service | Public health analytics |
|---|---|
| Weather stations | Hospitals, labs, GPs reporting cases |
| Rainfall per square km | Cases per 100,000 people |
| Comparing with the seasonal normal | Comparing with expected baseline (excess cases) |
| Storm warning | Outbreak alert |

Public health analytics measures health at population level: how common diseases are, who is most affected, whether rates are rising, and whether interventions (vaccination, screening) work.

## 2. How It Works
**Core measures:**

| Measure | Formula | Example |
|---|---|---|
| Incidence rate | New cases in period / population at risk × 100,000 | New flu cases per 100,000 per week |
| Prevalence | Existing cases at a point in time / population | Share of adults with diabetes |
| Mortality rate | Deaths / population × 100,000 | |
| Case fatality rate | Deaths among cases / cases | Severity of a disease |
| Vaccination coverage | Vaccinated / eligible population | |
| Excess cases / deaths | Observed − expected (from previous years) | Detecting unusual seasons |

**Why rates, not counts.** A city of 2 million will have more cases than a town of 50,000. Rates per 100,000 make places comparable.

**Age standardisation.** Many diseases are much more common in older people. An area with an older population looks worse on crude rates even if each age group is doing better. **Direct standardisation** applies each area's age-specific rates to one standard population and compares the resulting rates.

**Surveillance.** Weekly counts of notifiable diseases compared with a seasonal baseline; alerts when counts exceed an upper threshold (for example the baseline plus two standard deviations, or more advanced methods). Reporting delays mean the latest weeks are always incomplete ("nowcasting" adjusts for this).

**Data sources:** disease notifications, lab results, death registrations, hospital data, surveys, and census population estimates for denominators.

**Small numbers** create unstable rates in small areas. Show confidence intervals, combine years, or suppress (see *Compliance Reporting*).

## 3. Worked Example
Kestrel Valley's regional health office compares heart-attack admissions in two districts. Northbridge has an older population.

```python
import pandas as pd

df = pd.DataFrame({
    "age_band": ["0-44", "45-64", "65+"] * 2,
    "district": ["Northbridge"] * 3 + ["Southmere"] * 3,
    "population": [20_000, 15_000, 15_000, 35_000, 10_000, 5_000],
    "cases":      [4, 30, 105, 10, 25, 40],
})
standard = pd.Series({"0-44": 0.60, "45-64": 0.25, "65+": 0.15})   # standard population shares

df["rate_per_100k"] = df["cases"] / df["population"] * 100_000
crude = df.groupby("district")[["cases", "population"]].sum()
crude["crude_rate"] = (crude["cases"] / crude["population"] * 100_000).round(1)

df["weight"] = df["age_band"].map(standard)
df["weighted"] = df["rate_per_100k"] * df["weight"]
crude["age_std_rate"] = df.groupby("district")["weighted"].sum().round(1)

print(df.pivot(index="age_band", columns="district", values="rate_per_100k").round(1).to_string())
print(crude.to_string())
```

Output:

```text
district  Northbridge  Southmere
age_band                        
0-44             20.0       28.6
45-64           200.0      250.0
65+             700.0      800.0
             cases  population  crude_rate  age_std_rate
district                                                
Northbridge    139       50000       278.0         167.0
Southmere       75       50000       150.0         199.6
```

On crude rates Northbridge looks almost twice as bad (278 vs 150 per 100,000). But in every age band Southmere's rate is higher. Northbridge's high crude rate comes from its older population. After age standardisation Southmere is worse (199.6 vs 167.0). A prevention campaign targeted on crude rates would have gone to the wrong district.

## 4. Pitfalls
- **Comparing counts.** Bigger populations have more cases. Use rates per 100,000.
- **Crude rates across different age structures.** Use age-standardised rates for comparisons between areas or over long periods.
- **Unstable small-area rates.** A village with 2 cases can top the league table. Show confidence intervals or pool years.
- **Ignoring reporting delays.** The latest week always looks low. Mark recent data as provisional.
- **Wrong denominators.** Use the population at risk (e.g. women for cervical screening, the right age band for vaccination).

## 5. Try It
1. A district of 80,000 people had 36 new cases of a disease this year. What is the incidence rate per 100,000?
2. Why might a seaside town with many retirees show a high crude cancer rate even if its health services are excellent?

<details><summary>Answer</summary>

1. 36 / 80,000 × 100,000 = 45 per 100,000.
2. Cancer risk rises steeply with age, so an older population produces more cases per head. Age-standardised rates would show whether the town is actually worse than elsewhere.
</details>

## 6. Recall
Q: What is the difference between incidence and prevalence?
A: Incidence counts new cases in a period; prevalence counts all existing cases at a point in time.

Q: Why are rates per 100,000 used instead of counts?
A: They adjust for population size, so areas of different sizes can be compared.

Q: What does age standardisation do?
A: It applies each area's age-specific rates to a common standard population, removing the effect of different age structures.

Q: Why are the most recent weeks of surveillance data often too low?
A: Reporting delays mean some cases haven't been reported yet, so recent data is provisional.
