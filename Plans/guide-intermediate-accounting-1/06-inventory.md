@@ 1 | MODULE | Phase 6 - Inventory | Inventory systems and cost flow assumptions: FIFO, LIFO and weighted average under perpetual and periodic systems. |
Inventory is often the largest current asset of a merchandiser, and the way costs are assigned to it moves both the balance sheet and profit. Two choices drive everything. First, the recording system: perpetual (update after every purchase and sale) or periodic (count at the end and work backwards). Second, the cost flow assumption: first-in first-out (FIFO), last-in first-out (LIFO) or weighted average.

This phase uses one running data set, a small trading company with beginning stock and three purchases and two sales in January, so you can compare all six combinations on the same numbers. You first learn what the choices mean, then calculate each method step by step, and finish by comparing results and effects on gross profit and tax.

Remember two framework rules. US GAAP allows LIFO; IFRS (IAS 2) prohibits it (verify current version). FIFO under perpetual and periodic always give the same answer; LIFO and weighted average do not.

Running data (Cobalt Trading, January):

| Date | Event | Units | Unit cost |
|---|---|---|---|
| 1 Jan | Beginning inventory | 100 | $10 |
| 10 Jan | Purchase | 200 | $12 |
| 15 Jan | Sale | 150 | sells at $25 |
| 20 Jan | Purchase | 100 | $14 |
| 28 Jan | Sale | 120 | sells at $25 |
| 30 Jan | Purchase | 50 | $15 |

@@ 3 | TOPIC | FIFO vs LIFO. Perpetual vs Periodic. Inventory Systems Explained | What the two recording systems and the cost flow assumptions mean, and how rising prices affect them. | MUST
## 1. Concept Explained

Picture a milk fridge. A careful shop puts new cartons behind old ones, so the oldest are sold first (FIFO). A lazy stacker puts new cartons in front and sells those first (LIFO). Either way, the milk physically sold does not have to match the accounting assumption; the assumption only decides which cost is assigned to the cost of goods sold and which stays in inventory.

Separately, a shop can either scan every sale and keep a live stock figure (perpetual) or ignore the details all month and count the shelves at the end (periodic), calculating cost of goods sold as a balancing figure. Together these give six combinations when weighted average is included.

With rising prices, FIFO gives lower COGS, higher profit and higher inventory; LIFO gives higher COGS, lower profit, lower inventory and lower tax. LIFO is permitted under US GAAP and prohibited by IAS 2 (verify current version).

## 2. Formulas and Rules

$$\text{Cost of goods available for sale} = \text{Beginning inventory} + \text{Net purchases}$$

$$\text{COGS} = \text{Goods available} - \text{Ending inventory}$$

| | Perpetual | Periodic |
|---|---|---|
| Records | Inventory and COGS updated at each sale | Purchases account; COGS found at period end |
| Count | For control only | Needed to determine ending inventory |
| Sale entry | Two entries: revenue and cost | One entry: revenue only |

```mermaid
flowchart TD
  A["Beginning inventory + Purchases"] --> B["Goods available for sale"]
  B --> C["Ending inventory (balance sheet)"]
  B --> D["Cost of goods sold (income statement)"]
```

Perpetual entries:

| Event | Account | Debit | Credit |
|---|---|---|---|
| Purchase | Inventory | X | |
| | Cash / AP | | X |
| Sale | Cash / AR | X | |
| | Revenue | | X |
| Cost of sale | COGS | X | |
| | Inventory | | X |

Periodic: purchases debit the Purchases account; at year end a closing entry sets inventory and COGS.

## 3. Sample Problem

Using the Cobalt Trading data in the phase intro, compute the cost of goods available for sale, the units in ending inventory, and ending inventory and COGS under periodic FIFO and periodic LIFO. State which gives higher gross profit with selling price $25.

## 4. Solution

Goods available: $100 \times 10 + 200 \times 12 + 100 \times 14 + 50 \times 15 = 1{,}000 + 2{,}400 + 1{,}400 + 750 = 5{,}550$.

Units available: $100 + 200 + 100 + 50 = 450$. Units sold: $150 + 120 = 270$. Ending units: $450 - 270 = 180$.

Periodic FIFO: ending inventory is the most recent 180 units: $50 \times 15 + 100 \times 14 + 30 \times 12 = 750 + 1{,}400 + 360 = 2{,}510$. COGS $= 5{,}550 - 2{,}510 = 3{,}040$.

Periodic LIFO: ending inventory is the oldest 180 units: $100 \times 10 + 80 \times 12 = 1{,}000 + 960 = 1{,}960$. COGS $= 5{,}550 - 1{,}960 = 3{,}590$.

Sales: $270 \times 25 = 6{,}750$.

| | FIFO | LIFO |
|---|---|---|
| Sales | 6,750 | 6,750 |
| COGS | 3,040 | 3,590 |
| Gross profit | 3,710 | 3,160 |
| Ending inventory | 2,510 | 1,960 |

Prices rose from $10 to $15, so FIFO shows $550 higher profit and higher inventory. At a 25% tax rate, LIFO defers about $137.50 of tax.

## 5. Pitfalls

- Believing the cost flow must match the physical flow. Fix: it is an assumption; disclose the policy.
- Mixing up which method gives higher profit. Fix: in rising prices FIFO is higher; in falling prices, the reverse.
- Forgetting that the sale needs two entries under perpetual. Fix: record revenue and cost separately.
- Using LIFO under IFRS. Fix: IAS 2 allows only FIFO and weighted average (verify current version).

## 6. Recall

Q: What is the difference between perpetual and periodic?
A: Perpetual updates inventory and COGS at each transaction; periodic counts stock at period end and derives COGS.

Q: Which method gives lower profit when prices rise?
A: LIFO.

Q: Formula for COGS?
A: Goods available for sale minus ending inventory.

Q: Is LIFO permitted under IFRS?
A: No, IAS 2 prohibits it (verify current version).

@@ 3 | TOPIC | FIFO Inventory Valuation (Perpetual System) | Layer-by-layer FIFO with a running inventory record. | MUST
## 1. Concept Explained

A queue at a bakery: the first customer in line is served first. FIFO treats inventory like that queue, so each sale takes the oldest cost layers, and what is left on the shelf carries the newest prices. You keep a running record, a "stock card", that updates after every sale.

Under FIFO, ending inventory is reported at close to current replacement cost, which many readers like on the balance sheet. COGS reflects older, usually lower costs when prices are rising. Because FIFO always takes the oldest cost first, the cost of an item sold does not depend on later purchases. That is why perpetual and periodic FIFO give the same figures.

## 2. Formulas and Rules

For each sale, take units from the oldest layer first, then move to the next:

$$\text{COGS}_{\text{sale}} = \sum_{\text{layers used}} \text{Units taken}_k \times \text{Unit cost}_k$$

$$\text{Ending inventory} = \sum_{\text{remaining layers}} \text{Units}_k \times \text{Unit cost}_k$$

Check: $\text{COGS (total)} + \text{Ending inventory} = \text{Goods available}$.

Entry per sale:

| Account | Debit | Credit |
|---|---|---|
| Cost of goods sold | cost of layers used | |
| Inventory | | cost of layers used |

## 3. Sample Problem

Using the Cobalt Trading data (phase intro), apply FIFO perpetual. Compute COGS for each sale, total COGS, ending inventory, and prepare entries for the 15 January sale.

## 4. Solution

Stock card:

| Date | Event | Layers on hand after event |
|---|---|---|
| 1 Jan | Begin | 100 @ 10 |
| 10 Jan | Buy 200 @ 12 | 100 @ 10, 200 @ 12 |
| 15 Jan | Sell 150 | take 100 @ 10 + 50 @ 12 = 1,000 + 600 = 1,600; left 150 @ 12 |
| 20 Jan | Buy 100 @ 14 | 150 @ 12, 100 @ 14 |
| 28 Jan | Sell 120 | take 120 @ 12 = 1,440; left 30 @ 12, 100 @ 14 |
| 30 Jan | Buy 50 @ 15 | 30 @ 12, 100 @ 14, 50 @ 15 |

COGS: $1{,}600 + 1{,}440 = 3{,}040$.

Ending inventory: $30 \times 12 + 100 \times 14 + 50 \times 15 = 360 + 1{,}400 + 750 = 2{,}510$.

Check: $3{,}040 + 2{,}510 = 5{,}550$ (goods available).

| 15 Jan sale | Debit | Credit |
|---|---|---|
| Accounts receivable (150 x 25) | 3,750 | |
| Sales revenue | | 3,750 |
| Cost of goods sold | 1,600 | |
| Inventory | | 1,600 |

Gross profit for the month: $6{,}750 - 3{,}040 = 3{,}710$.

## 5. Pitfalls

- Taking the cost of the newest layer for the sale. Fix: FIFO consumes the oldest layers first.
- Failing to carry forward the partly used layer. Fix: show 150 @ 12 remaining after the first sale, not 200.
- Forgetting a purchase after the last sale (the 30 Jan buy). Fix: it sits in ending inventory.
- Not doing the check. Fix: COGS plus ending inventory must equal goods available.

## 6. Recall

Q: Which cost layers does FIFO charge to COGS?
A: The oldest layers first.

Q: Which costs make up FIFO ending inventory?
A: The most recent purchases.

Q: Do FIFO perpetual and periodic differ?
A: No, they give the same COGS and ending inventory.

Q: FIFO perpetual COGS in the Cobalt example?
A: $3,040.

@@ 3 | TOPIC | FIFO Inventory Valuation (Periodic System) | Periodic FIFO: count the units, price them from the latest purchases. | MUST
## 1. Concept Explained

A greengrocer closes at the end of the month, counts what is left and values it by looking at the latest delivery invoices. Whatever is not left is assumed sold. That is the periodic approach: no live records, one calculation at the end.

Because FIFO sells the oldest first, whatever remains must be the newest. So ending inventory is priced from the latest purchases working backwards, regardless of when sales happened in the month. Cost of goods sold is the balancing figure.

## 2. Formulas and Rules

$$\text{Ending units} = \text{Units available} - \text{Units sold}$$

Price the ending units using the latest cost layers first.

$$\text{COGS} = \text{Beginning inventory} + \text{Purchases} - \text{Ending inventory}$$

| Entry | Account | Debit | Credit |
|---|---|---|---|
| Each purchase | Purchases | X | |
| | Cash / AP | | X |
| Each sale | Cash / AR | X | |
| | Sales revenue | | X |
| Year end, close beginning inventory | Cost of goods sold | beg inv | |
| | Inventory | | beg inv |
| Year end, close purchases | Cost of goods sold | purchases | |
| | Purchases | | purchases |
| Set up ending inventory | Inventory | end inv | |
| | Cost of goods sold | | end inv |

## 3. Sample Problem

Using the Cobalt Trading data, apply periodic FIFO. Compute ending inventory, COGS, and prepare the year-end entries.

## 4. Solution

Units available: 450. Units sold: 270. Ending units: 180.

Take the newest layers first:

| Layer | Units used | Cost |
|---|---|---|
| 30 Jan, @ 15 | 50 | 750 |
| 20 Jan, @ 14 | 100 | 1,400 |
| 10 Jan, @ 12 | 30 | 360 |
| Total | 180 | 2,510 |

Ending inventory $= 750 + 1{,}400 + 360 = 2{,}510$.

COGS $= 1{,}000 + (2{,}400 + 1{,}400 + 750) - 2{,}510 = 1{,}000 + 4{,}550 - 2{,}510 = 3{,}040$.

Same as perpetual FIFO ($3{,}040$ and $2{,}510$).

| Closing entries | Debit | Credit |
|---|---|---|
| Cost of goods sold | 1,000 | |
| Inventory (beginning) | | 1,000 |
| Cost of goods sold | 4,550 | |
| Purchases | | 4,550 |
| Inventory (ending) | 2,510 | |
| Cost of goods sold | | 2,510 |

After posting, COGS has a balance of $1{,}000 + 4{,}550 - 2{,}510 = 3{,}040$.

## 5. Pitfalls

- Pricing ending inventory from the oldest layers. Fix: FIFO leaves the newest costs in inventory.
- Using sales dates to adjust the layers. Fix: periodic ignores timing of sales.
- Forgetting to close beginning inventory. Fix: it is part of goods available.
- Counting wrong units. Fix: ending units come from the physical count; shrinkage is hidden inside COGS under periodic.

## 6. Recall

Q: In periodic FIFO, which layers are in ending inventory?
A: The most recent purchases.

Q: How is COGS found in the periodic system?
A: Beginning inventory plus purchases minus ending inventory.

Q: Hidden weakness of periodic systems?
A: Losses and theft are buried in COGS because no running record exists.

Q: Ending inventory in the Cobalt example?
A: $2,510.

@@ 3 | TOPIC | LIFO Inventory Valuation (Perpetual System) | LIFO with a running stock card, where each sale takes the latest layers available at that moment. | SHOULD
## 1. Concept Explained

Think of a stack of plates: you take from the top, and the plate that went on last comes off first. LIFO perpetual works this way at every sale. Crucially, it takes the most recent layers that exist at that moment, not the latest of the month. If a sale happens before a later purchase, the later purchase cannot be in that sale.

That timing detail is why LIFO perpetual and LIFO periodic differ. Old, low-cost layers stay at the bottom of the stack and may sit in inventory for years (the "LIFO layers"). Under US GAAP LIFO is permitted and used for tax deferral in rising prices; the IRS conformity rule requires LIFO also in the financial statements. IFRS prohibits it (verify current version).

## 2. Formulas and Rules

At each sale, consume units from the newest layer on hand, then the next newest:

$$\text{COGS}_{\text{sale}} = \sum_{\text{newest layers}} \text{Units}_k \times \text{Cost}_k$$

$$\text{Ending inventory} = \text{Goods available} - \text{Total COGS}$$

| Entry | Account | Debit | Credit |
|---|---|---|---|
| Cost of sale | Cost of goods sold | cost of layers used | |
| | Inventory | | same |

## 3. Sample Problem

Using the Cobalt Trading data, apply LIFO perpetual. Compute COGS for each sale and ending inventory, and the gross profit.

## 4. Solution

| Date | Event | Layers on hand (oldest to newest) |
|---|---|---|
| 1 Jan | Begin | 100 @ 10 |
| 10 Jan | Buy 200 @ 12 | 100 @ 10, 200 @ 12 |
| 15 Jan | Sell 150 | take 150 @ 12 = 1,800; left 100 @ 10, 50 @ 12 |
| 20 Jan | Buy 100 @ 14 | 100 @ 10, 50 @ 12, 100 @ 14 |
| 28 Jan | Sell 120 | take 100 @ 14 + 20 @ 12 = 1,400 + 240 = 1,640; left 100 @ 10, 30 @ 12 |
| 30 Jan | Buy 50 @ 15 | 100 @ 10, 30 @ 12, 50 @ 15 |

COGS $= 1{,}800 + 1{,}640 = 3{,}440$.

Ending inventory $= 1{,}000 + 360 + 750 = 2{,}110$.

Check: $3{,}440 + 2{,}110 = 5{,}550$.

| 28 Jan cost entry | Debit | Credit |
|---|---|---|
| Cost of goods sold | 1,640 | |
| Inventory | | 1,640 |

Gross profit: $6{,}750 - 3{,}440 = 3{,}310$.

Compared with FIFO perpetual: COGS is $400$ higher ($3{,}440 - 3{,}040$), profit $400$ lower.

## 5. Pitfalls

- Using the 20 January purchase on the 15 January sale. Fix: only layers on hand on the sale date can be used.
- Treating perpetual LIFO as equal to periodic LIFO. Fix: they differ whenever a purchase follows a sale.
- Removing a layer entirely when only part is used. Fix: carry forward the leftover units.
- Using LIFO in IFRS reports. Fix: not allowed; convert to FIFO or average.

## 6. Recall

Q: Which layers does perpetual LIFO charge at a sale?
A: The newest layers on hand at the date of that sale.

Q: Why does perpetual LIFO differ from periodic LIFO?
A: Perpetual cannot use purchases made after the sale date.

Q: LIFO perpetual COGS in the Cobalt example?
A: $3,440.

Q: What does LIFO leave in ending inventory?
A: The oldest layers.

@@ 3 | TOPIC | LIFO Inventory Valuation (Periodic System) | LIFO at period end: sales are assumed to come from the newest purchases of the whole period. | SHOULD
## 1. Concept Explained

A warehouse worker who counts the shelves only at month-end decides, with hindsight, that the units sold were taken from the latest deliveries. The whole month is treated as one big pile. Sale dates play no role: even a sale made on the 15th is treated as if it took goods delivered on the 30th.

The result is simpler arithmetic but sometimes odd: an early sale may be "assigned" a cost from a purchase that had not yet arrived. Periodic LIFO is common in textbooks and in small companies, though most businesses with LIFO keep perpetual records in units and apply cost layers at year end.

## 2. Formulas and Rules

Ending units from the count; price them from the oldest layers upward (beginning inventory first):

$$\text{Ending inventory} = \sum_{\text{oldest layers}} \text{Units}_k \times \text{Cost}_k$$

$$\text{COGS} = \text{Goods available} - \text{Ending inventory}$$

Equivalent: COGS is priced from the newest purchases backwards.

If ending units exceed beginning units, a new LIFO layer is added at the earliest prices of the year. If ending units fall below beginning units, old layers are liquidated and profit rises (LIFO liquidation).

## 3. Sample Problem

Using the Cobalt Trading data, apply periodic LIFO. Compute ending inventory, COGS, gross profit, and compare with LIFO perpetual.

## 4. Solution

Units available 450, sold 270, ending 180.

Price ending units from the oldest layers:

| Layer | Units | Cost |
|---|---|---|
| Beginning, @ 10 | 100 | 1,000 |
| 10 Jan, @ 12 | 80 | 960 |
| Total | 180 | 1,960 |

Ending inventory: $1{,}960$.

COGS $= 5{,}550 - 1{,}960 = 3{,}590$.

Check by newest layers: $50 \times 15 + 100 \times 14 + 120 \times 12 = 750 + 1{,}400 + 1{,}440 = 3{,}590$. ✓.

Gross profit $= 6{,}750 - 3{,}590 = 3{,}160$.

| Method | COGS | Ending inventory | Gross profit |
|---|---|---|---|
| LIFO perpetual | 3,440 | 2,110 | 3,310 |
| LIFO periodic | 3,590 | 1,960 | 3,160 |

The difference of $150$ arises because periodic LIFO lets the 15 and 28 January sales use the 30 January purchase at $15, which perpetual LIFO cannot. The 100-unit beginning layer at $10 is identical under both.

Closing entries are the same as periodic FIFO, with ending inventory of $1{,}960$ (Dr Inventory, Cr COGS).

## 5. Pitfalls

- Pricing ending inventory from the newest layers. Fix: LIFO leaves the oldest costs in inventory.
- Comparing periodic and perpetual results as if they must match. Fix: they differ for LIFO.
- Ignoring LIFO liquidation. Fix: if the count falls below the opening layer, old low costs flow to COGS and inflate profit.
- Forgetting to include the late-month purchase in COGS. Fix: periodic LIFO treats it as sold first.

## 6. Recall

Q: In periodic LIFO, which layers are in ending inventory?
A: The oldest layers, starting with beginning inventory.

Q: Cobalt periodic LIFO COGS?
A: $3,590.

Q: What is LIFO liquidation?
A: Selling more than purchased so old low-cost layers enter COGS, raising profit.

Q: Why does periodic LIFO give higher COGS than perpetual LIFO here?
A: It applies the latest purchase ($15) to sales made before it arrived.

@@ 3 | TOPIC | Weighted Average Inventory Valuation (Perpetual) | Moving average cost recalculated after every purchase. | SHOULD
## 1. Concept Explained

Imagine mixing paint from several tins into one big bucket. After each new tin goes in, the colour (cost) of the whole bucket shifts a little. When you scoop out paint for a customer, you take it at the bucket's current blended cost. That is the moving average method under perpetual records.

You recalculate the average unit cost after each purchase. Sales are priced at the average on hand at the time of sale. It smooths price swings and is allowed under both US GAAP and IFRS (IAS 2).

## 2. Formulas and Rules

$$\text{Average cost} = \frac{\text{Total cost of units on hand}}{\text{Units on hand}}$$

$$\text{COGS}_{\text{sale}} = \text{Units sold} \times \text{Average cost at sale date}$$

Recompute after each purchase only; a sale does not change the average (it removes units at that cost).

| Entry | Account | Debit | Credit |
|---|---|---|---|
| Cost of sale | Cost of goods sold | units x avg | |
| | Inventory | | units x avg |

## 3. Sample Problem

Using the Cobalt Trading data, apply the moving average (perpetual). Compute COGS for each sale, ending inventory and gross profit.

## 4. Solution

| Date | Event | Units on hand | Total cost | Average |
|---|---|---|---|---|
| 1 Jan | Begin | 100 | 1,000 | 10.0000 |
| 10 Jan | Buy 200 @ 12 | 300 | 3,400 | 11.3333 |
| 15 Jan | Sell 150 | 150 | 1,700 | 11.3333 |
| 20 Jan | Buy 100 @ 14 | 250 | 3,100 | 12.4000 |
| 28 Jan | Sell 120 | 130 | 1,612 | 12.4000 |
| 30 Jan | Buy 50 @ 15 | 180 | 2,362 | 13.1222 |

COGS 15 Jan: $150 \times 11.3333 = 1{,}700$.
COGS 28 Jan: $120 \times 12.40 = 1{,}488$.

Total COGS: $1{,}700 + 1{,}488 = 3{,}188$.

Ending inventory: $2{,}362$ (that is $180 \times 13.1222$).

Check: $3{,}188 + 2{,}362 = 5{,}550$.

| 28 Jan cost entry | Debit | Credit |
|---|---|---|
| Cost of goods sold | 1,488 | |
| Inventory | | 1,488 |

Gross profit: $6{,}750 - 3{,}188 = 3{,}562$.

Because the average is rounded, carry the average to four decimals or compute COGS as total cost times units sold over units on hand to avoid residual cents.

## 5. Pitfalls

- Averaging the unit prices ($10, $12, $14). Fix: weight by units: total cost / total units.
- Recomputing the average after a sale. Fix: only purchases change it.
- Rounding the average to cents early. Fix: keep extra decimals and plug the last sale to clear inventory.
- Using the simple average of the month. Fix: that is the periodic method.

## 6. Recall

Q: How is the moving average cost computed?
A: Total cost of units on hand divided by units on hand, recalculated after each purchase.

Q: Does a sale change the average cost?
A: No; it removes units at the current average.

Q: Perpetual average COGS for Cobalt?
A: $3,188.

Q: Which frameworks permit weighted average?
A: Both US GAAP and IFRS.

@@ 3 | TOPIC | Weighted Average Inventory (Periodic) & Method Comparison | Single period average cost, plus a side-by-side comparison of all six combinations. | MUST
## 1. Concept Explained

Instead of a bucket you re-mix after every tin, periodic weighted average pours everything bought in the month into one big vat and works out one blended cost per unit. Every unit sold and every unit left is valued at that single price.

It is the simplest of the three methods, and it is the middle ground in rising prices: profit and inventory lie between FIFO and LIFO. After calculating it, the best way to understand inventory methods is to line them up on the same data and see which line moves.

## 2. Formulas and Rules

$$\text{Weighted average cost} = \frac{\text{Beginning inventory cost} + \text{Purchases cost}}{\text{Beginning units} + \text{Units purchased}}$$

$$\text{COGS} = \text{Units sold} \times \text{Weighted average cost}$$

$$\text{Ending inventory} = \text{Ending units} \times \text{Weighted average cost}$$

Rules of thumb in rising prices:

| Measure | FIFO | Weighted average | LIFO |
|---|---|---|---|
| COGS | Lowest | Middle | Highest |
| Gross profit | Highest | Middle | Lowest |
| Ending inventory | Highest | Middle | Lowest |
| Income tax | Highest | Middle | Lowest |

## 3. Sample Problem

Using the Cobalt Trading data, compute periodic weighted average COGS and ending inventory. Then build a comparison table of all methods and state the effect of choosing LIFO periodic over FIFO.

## 4. Solution

Average cost: $5{,}550 / 450 = 12.3333$ per unit.

COGS: $270 \times 12.3333 = 3{,}330$.

Ending inventory: $180 \times 12.3333 = 2{,}220$.

Check: $3{,}330 + 2{,}220 = 5{,}550$.

Comparison, with sales of $6{,}750$:

| Method | COGS | Ending inventory | Gross profit |
|---|---|---|---|
| FIFO (perpetual = periodic) | 3,040 | 2,510 | 3,710 |
| LIFO perpetual | 3,440 | 2,110 | 3,310 |
| LIFO periodic | 3,590 | 1,960 | 3,160 |
| Weighted average perpetual | 3,188 | 2,362 | 3,562 |
| Weighted average periodic | 3,330 | 2,220 | 3,420 |

```mermaid
pie title Gross profit by method
  "FIFO 3710" : 3710
  "Average 3420" : 3420
  "LIFO 3160" : 3160
```

Choosing periodic LIFO over FIFO lowers gross profit by $3{,}710 - 3{,}160 = 550$ and ending inventory by $2{,}510 - 1{,}960 = 550$. With a 25% tax rate, it defers $137.50$ of tax, but the balance sheet shows inventory $550$ below its more current cost. US GAAP companies using LIFO must disclose the LIFO reserve (difference to FIFO or current cost). Switching methods is a change in accounting principle needing justification.

## 5. Pitfalls

- Using the simple average of unit costs. Fix: divide total cost by total units.
- Assuming periodic and perpetual averages match. Fix: the moving average gives $3{,}188$, the periodic gives $3{,}330$.
- Concluding LIFO is always "better". Fix: it lowers reported profit and, in falling prices, the opposite occurs; IFRS prohibits it.
- Forgetting the identity COGS + ending = available. Fix: use it as a check in every problem.

## 6. Recall

Q: Periodic weighted average cost formula?
A: (Beginning inventory cost + purchases cost) divided by (beginning units + units purchased).

Q: Rank COGS in rising prices.
A: FIFO lowest, weighted average middle, LIFO highest.

Q: Which method is the same under perpetual and periodic?
A: FIFO.

Q: What is the LIFO reserve?
A: The difference between inventory under FIFO (or current cost) and under LIFO, disclosed by LIFO users.
