@@ 1 | MODULE | Phase 6 - Long-Term Assets | Spreading the cost of equipment over its useful life, and recording the sale of an asset | 
A delivery van, a machine or a building helps a business earn money for many years, not just one. Accounting does not charge the whole price to the year of purchase. Instead it spreads the cost over the years the asset is used. That spreading is called **depreciation**, and it follows the matching idea from Phase 3: put the cost in the same period as the revenue it helps create.

FA36 explains what depreciation is, what it is not (it is not a way of saving cash, and it is not market value), and builds the straight-line method. FA37 compares three methods side by side: straight-line, units of production and double-declining balance. FA38 finishes the life of an asset: when you sell or scrap it, you compare the sale price with the book value and record a gain or a loss.

```mermaid
flowchart LR
  A["Buy asset (record at cost)"] --> B["Use it: record depreciation each period"]
  B --> C["Dispose: sell or scrap"]
  C --> D["Gain or loss = price - book value"]
```

@@ 3 | TOPIC | Introduction to Depreciation - Accounting for Long-Term Assets | Cost, residual value, useful life, book value and the straight-line entry | MUST
## 1. Concept Explained

Imagine you buy a car for 30,000 and drive it for five years. You would not say "I lost 30,000 this year and nothing after that". The car wears out slowly, so the fair view is that you "use up" about 6,000 of it each year. **Depreciation** is the accounting version of that idea: a long-term asset's cost is turned into an expense gradually over its **useful life**.

Three things must be known. The **cost** is everything paid to get the asset ready for use: price, freight, installation, registration. The **useful life** is how long the business expects to use it. The **residual (salvage) value** is what the business expects to get when it finally disposes of it. Only the part that will be used up, cost minus residual value, is depreciated. This is called the **depreciable base**.

Depreciation is an allocation of cost, not a valuation. The asset's **book value** (also called carrying amount) is cost minus **accumulated depreciation**, and it can be quite different from what the asset would sell for today. Land is never depreciated, because it does not wear out.

## 2. Formulas and Rules

$$\text{Depreciable base} = \text{Cost} - \text{Residual value}$$

$$\text{Straight-line depreciation per year} = \frac{\text{Cost} - \text{Residual value}}{\text{Useful life in years}}$$

$$\text{Book value} = \text{Cost} - \text{Accumulated depreciation}$$

For a part-year, multiply by months used divided by 12.

Journal entry each period:

| Account | Debit | Credit |
|---|---|---|
| Depreciation Expense | X | |
| Accumulated Depreciation | | X |

Accumulated Depreciation is a **contra-asset**: it has a credit balance and is subtracted from the asset on the balance sheet. The asset account itself stays at original cost.

| Item | Where it appears | Normal balance |
|---|---|---|
| Equipment (cost) | Balance sheet, assets | Debit |
| Accumulated Depreciation | Balance sheet, deducted from equipment | Credit |
| Depreciation Expense | Income statement | Debit |

Other rules: depreciation never exceeds the depreciable base, so book value never falls below residual value. Under US GAAP and IFRS, the estimates of life and residual value are reviewed and changed going forward if they turn out wrong (verify current version).

## 3. Sample Problem

On October 1, Year 1, Ridge Courier Co. buys a delivery van. The invoice price is 36,000, and registration and sign painting cost another 2,000. The company expects to use the van for 7 years and then sell it for about 3,000. The company's year ends December 31 and uses straight-line depreciation.

(a) What is the cost of the van? (b) Compute depreciation for Year 1, 2 and 3. (c) Give the Year 1 adjusting entry. (d) What is the book value at the end of Year 3?

## 4. Solution

(a) Cost = 36,000 + 2,000 = **38,000** (registration and painting are needed to make the van ready for use).

(b) Depreciable base = 38,000 - 3,000 = 35,000. Annual depreciation = 35,000 / 7 = **5,000**.

| Year | Months | Depreciation | Accumulated | Book value |
|---|---|---|---|---|
| 1 | 3 (Oct-Dec) | 5,000 x 3/12 = 1,250 | 1,250 | 36,750 |
| 2 | 12 | 5,000 | 6,250 | 31,750 |
| 3 | 12 | 5,000 | 11,250 | 26,750 |

(c) Year 1 entry on December 31:

| Account | Debit | Credit |
|---|---|---|
| Depreciation Expense - Van | 1,250 | |
| Accumulated Depreciation - Van | | 1,250 |

(d) Book value at the end of Year 3 = 38,000 - 11,250 = **26,750**. On the balance sheet: Van 38,000, less accumulated depreciation (11,250), net 26,750.

## 5. Pitfalls

- **Depreciating the full cost.** Residual value is not depreciated. Fix: use cost minus residual value as the base.
- **Forgetting extra costs.** Freight and installation belong in the asset's cost, not in expenses. Fix: capitalise every cost needed to get the asset ready for use.
- **Crediting the asset directly.** Fix: credit Accumulated Depreciation, so the original cost stays visible.
- **Thinking depreciation sets aside cash.** It is a non-cash expense. Fix: remember no cash moves when you record it.
- **Depreciating land.** Land has an unlimited life. Fix: depreciate buildings, never land.

## 6. Recall

Q: What is depreciation in accounting?
A: The systematic allocation of a long-term asset's cost to expense over its useful life; it is not a valuation and not a cash outflow.

Q: What is the formula for straight-line depreciation?
A: (Cost - Residual value) / Useful life.

Q: What kind of account is Accumulated Depreciation?
A: A contra-asset with a credit balance, deducted from the asset's cost to get book value.

Q: Is land depreciated?
A: No, land does not wear out, so it is carried at cost.

@@ 3 | TOPIC | Depreciation Examples - Straight-Line, Units Of Production, Double Declining Balance | Three depreciation methods compared on one machine | MUST
## 1. Concept Explained

Think of three ways to eat a big cake over five days. You can cut equal slices (straight-line). You can eat in proportion to how hungry you were each day (units of production). Or you can eat a big slice on day one and smaller ones afterwards (double-declining balance). The cake, which is the depreciable cost, is the same; only the pattern differs.

**Straight-line** gives the same expense every year, and is the simplest and most common. **Units of production** ties expense to actual use (hours, miles, units made), which suits machines whose wear depends on usage. **Double-declining balance (DDB)** is an *accelerated* method: it records more expense in early years, which suits assets that lose most of their usefulness quickly.

Over the whole life, every method depreciates exactly the same total (cost minus residual value). Only the timing changes. A company must pick the method that best matches how the asset's benefits are used up, and apply it consistently.

## 2. Formulas and Rules

$$\text{Straight-line} = \frac{\text{Cost} - \text{Residual}}{\text{Life}}$$

$$\text{Rate per unit} = \frac{\text{Cost} - \text{Residual}}{\text{Total expected units}}, \qquad \text{Depreciation} = \text{Rate per unit} \times \text{Units used}$$

$$\text{DDB rate} = 2 \times \frac{1}{\text{Life}}, \qquad \text{DDB depreciation} = \text{DDB rate} \times \text{Beginning book value}$$

Key DDB rules: residual value is **ignored** when computing each year's amount, but depreciation must stop once book value reaches residual value, so the last year is just the amount needed to reach residual value.

```mermaid
flowchart TD
  A["Choose a method"] --> B{"Does wear depend on use?"}
  B -- "Yes" --> C["Units of production"]
  B -- "No" --> D{"Is the asset more useful early?"}
  D -- "Yes" --> E["Double-declining balance"]
  D -- "No" --> F["Straight-line"]
```

| Method | Pattern | Needs residual value in formula? |
|---|---|---|
| Straight-line | Equal each year | Yes |
| Units of production | Varies with use | Yes |
| Double-declining balance | High then low | No (only as a floor) |

## 3. Sample Problem

Birch Bakery buys an oven on January 1 for 100,000. Useful life is 5 years, residual value 10,000. The oven is expected to bake 450,000 loaves in total. Actual loaves baked: Year 1 100,000; Year 2 120,000; Year 3 80,000; Year 4 90,000; Year 5 60,000.

Compute depreciation for each year under (a) straight-line, (b) units of production, (c) double-declining balance. Show that totals are equal.

## 4. Solution

**(a) Straight-line:** (100,000 - 10,000) / 5 = **18,000 per year**.

**(b) Units of production:** rate = 90,000 / 450,000 = 0.20 per loaf.

**(c) DDB:** rate = 2 x 1/5 = 40%.

| Year | Straight-line | Units (loaves x 0.20) | DDB (40% x opening BV) | DDB book value |
|---|---|---|---|---|
| 1 | 18,000 | 100,000 x 0.20 = 20,000 | 40,000 | 60,000 |
| 2 | 18,000 | 24,000 | 24,000 | 36,000 |
| 3 | 18,000 | 16,000 | 14,400 | 21,600 |
| 4 | 18,000 | 18,000 | 8,640 | 12,960 |
| 5 | 18,000 | 12,000 | 2,960 | 10,000 |
| **Total** | **90,000** | **90,000** | **90,000** | |

Notice Year 5 under DDB: 40% x 12,960 = 5,184 would push book value below 10,000, so only 12,960 - 10,000 = **2,960** is recorded.

Year 1 entry under DDB:

| Account | Debit | Credit |
|---|---|---|
| Depreciation Expense - Oven | 40,000 | |
| Accumulated Depreciation - Oven | | 40,000 |

All three totals equal 90,000, confirming only timing differs.

## 5. Pitfalls

- **Subtracting residual value in DDB.** Fix: apply the rate to full opening book value; use residual only as the stopping point.
- **Using the wrong DDB rate.** Fix: double the straight-line rate, 2/Life (40% for 5 years), not 20%.
- **Depreciating below residual value.** Fix: in the final year, record only what brings book value to residual value.
- **Using units of production with the wrong total.** Fix: divide by total expected units over the whole life, not one year's units.
- **Switching methods every year.** Fix: apply the chosen method consistently; a change needs justification and disclosure.

## 6. Recall

Q: What is the double-declining balance rate for a 5-year asset?
A: 2 x (1/5) = 40%, applied to the opening book value.

Q: Is residual value subtracted when computing DDB depreciation?
A: No, but depreciation stops when book value reaches residual value.

Q: How is units-of-production depreciation calculated?
A: (Cost - Residual) / total expected units gives a rate per unit, multiplied by units used in the year.

Q: Which method gives the largest expense in Year 1 for most assets?
A: Double-declining balance, an accelerated method.

@@ 3 | TOPIC | Selling an Asset - Gains and Losses on Disposal | Updating depreciation, then comparing proceeds to book value | MUST
## 1. Concept Explained

Selling a used car is a good picture. You paid 20,000 years ago, and the value on your records is now 8,000. If a buyer pays 10,000 you made a 2,000 gain; if they pay only 6,000 you suffered a 2,000 loss. Gain or loss is always **proceeds compared with book value**, never compared with original cost.

When a business disposes of a long-term asset, three things must happen. First, record depreciation up to the date of sale, so the book value is current. Second, remove both the asset's cost and its accumulated depreciation from the books. Third, record the cash received and the difference as a **gain** (credit) or **loss** (debit) on disposal. Gains and losses go to the income statement, usually under other income and expenses, not in sales revenue.

A scrapped asset is the same with proceeds of zero, which creates a loss equal to its book value (if it has any left).

## 2. Formulas and Rules

$$\text{Book value at sale} = \text{Cost} - \text{Accumulated depreciation (up to the sale date)}$$

$$\text{Gain (loss)} = \text{Proceeds} - \text{Book value}$$

Proceeds above book value is a gain; below is a loss.

Entry pattern:

| Account | Debit | Credit |
|---|---|---|
| Cash (proceeds) | X | |
| Accumulated Depreciation | X | |
| Loss on Disposal (if loss) | X | |
| Asset (at cost) | | X |
| Gain on Disposal (if gain) | | X |

```mermaid
flowchart TD
  A["Update depreciation to sale date"] --> B["Compute book value"]
  B --> C{"Proceeds vs book value"}
  C -- "Higher" --> D["Credit Gain on Disposal"]
  C -- "Lower" --> E["Debit Loss on Disposal"]
  C -- "Equal" --> F["No gain or loss"]
```

## 3. Sample Problem

Cedar Print Shop owns a press that cost 60,000 on January 1, Year 1, with no residual value and an 8-year life (straight-line). On July 1, Year 5, the shop sells it. Accumulated depreciation at January 1, Year 5 is already recorded.

Record the sale (a) for 30,000 cash, (b) for 20,000 cash, and (c) if the press is scrapped for nothing. Include the depreciation update.

## 4. Solution

Annual depreciation = 60,000 / 8 = 7,500. Accumulated depreciation at January 1, Year 5 = 4 x 7,500 = 30,000.

**Step 1: update depreciation for 6 months** (Jan 1 to Jul 1): 7,500 x 6/12 = 3,750.

| Account | Debit | Credit |
|---|---|---|
| Depreciation Expense - Press | 3,750 | |
| Accumulated Depreciation - Press | | 3,750 |

Accumulated depreciation is now 33,750. **Book value = 60,000 - 33,750 = 26,250.**

**(a) Sale for 30,000:** gain = 30,000 - 26,250 = **3,750**.

| Account | Debit | Credit |
|---|---|---|
| Cash | 30,000 | |
| Accumulated Depreciation - Press | 33,750 | |
| Press | | 60,000 |
| Gain on Disposal | | 3,750 |

**(b) Sale for 20,000:** loss = 20,000 - 26,250 = **(6,250)**.

| Account | Debit | Credit |
|---|---|---|
| Cash | 20,000 | |
| Accumulated Depreciation - Press | 33,750 | |
| Loss on Disposal | 6,250 | |
| Press | | 60,000 |

**(c) Scrapped:** the loss equals the full book value of 26,250 (debit Accumulated Depreciation 33,750 and Loss 26,250, credit Press 60,000).

Check: each entry balances (sale (a) totals 63,750 each side; sale (b) totals 60,000 each side).

## 5. Pitfalls

- **Skipping the depreciation update.** The book value would be wrong. Fix: depreciate up to the sale date first.
- **Comparing proceeds with cost.** Fix: always compare with book value.
- **Leaving the asset on the books.** Fix: remove both cost and accumulated depreciation.
- **Reporting the gain as sales revenue.** Fix: show it as other income, below operating results.
- **Mixing debits and credits for gain and loss.** Fix: gain is a credit, loss is a debit.

## 6. Recall

Q: How is the gain or loss on selling an asset computed?
A: Proceeds minus book value, where book value = cost minus accumulated depreciation to the sale date.

Q: What must be done before recording the sale of a depreciable asset mid-year?
A: Record depreciation from the last adjustment up to the date of sale.

Q: Is a gain on disposal debited or credited?
A: Credited; a loss is debited.

Q: What is the loss if an asset with book value 5,000 is scrapped for nothing?
A: A 5,000 loss on disposal.
