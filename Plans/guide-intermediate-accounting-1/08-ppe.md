@@ 1 | MODULE | Phase 8 - Property Plant and Equipment | Cost, depreciation, disposal, depletion and impairment of long-lived tangible assets | 
# Phase 8: Property, Plant and Equipment

Property, plant and equipment (PPE) are the tangible assets a business uses for more than a year to earn revenue: land, buildings, machines, vehicles. Their accounting follows a life cycle. You measure the cost at acquisition (what to capitalize and what to expense), spread that cost over the useful life through depreciation, adjust when estimates change, then record the disposal or write-down when the asset is sold or loses value.

This phase moves through that life cycle in order. First the cost side, including lump-sum purchases, exchanges and asset retirement obligations. Then the three depreciation methods exam questions love (straight-line, units-of-production, double-declining and sum-of-the-years'-digits), partial-year conventions, and the sale of an asset. It ends with changes in estimate, depletion of natural resources and impairment.

Standards: US GAAP ASC 360 and ASC 410-20; IFRS IAS 16, IAS 36, IAS 37 (verify current version). A key difference: IFRS permits the revaluation model for PPE and reversal of impairment losses; US GAAP does neither.

```mermaid
flowchart LR
    A["Acquire: capitalize cost"] --> B["Depreciate"]
    B --> C["Revise estimates"]
    C --> D["Impair"]
    D --> E["Dispose"]
```

@@ 2 | MODULE | Acquisition cost | What goes into the cost of PPE | 
Cost is every reasonable and necessary expenditure to get the asset ready for its intended use. The topics here cover the general rule, a practice problem on land and buildings, allocating one price across several assets, non-monetary exchanges, and the retirement obligation that increases cost.

@@ 3 | TOPIC | Property, Plant & Equipment Overview | Recognition, cost components and the life cycle | MUST
## 1. Concept Explained

Buying a machine is like buying a car you plan to use for years. The sticker price is only the start: you also pay tax, delivery, registration and a first service before you can drive. All of those are the cost of getting the car on the road, so they are part of what you "paid" for the car. Insurance for next year, repairs after an accident, and driver training are costs of running it, not of acquiring it.

PPE is recorded at historical cost: purchase price (net of trade discounts and, under the net method, cash discounts), import duties and non-refundable taxes, freight and handling, site preparation, installation, testing, and professional fees, all incurred up to the point the asset is ready for use. Training, general overhead, costs of operating below capacity, and later repairs are expensed. Land is not depreciated; buildings and equipment are. Subsequent expenditures that extend life or capacity are capitalized (betterments); routine maintenance is expensed.

## 2. Formulas and Rules

$$\text{Cost} = \text{Price} - \text{Discounts} + \text{Taxes} + \text{Freight} + \text{Installation} + \text{Testing} + \text{Other ready-for-use costs}$$

| Item | Treatment |
|---|---|
| Purchase price, import duty, non-refundable taxes | Capitalize |
| Freight, transit insurance, installation, testing | Capitalize |
| Employee training, relocation, advertising | Expense |
| Repair of damage during installation | Expense |
| Annual maintenance, routine repairs | Expense |
| Major overhaul extending life | Capitalize |

Entry: Dr Equipment (total cost), Cr Cash or Accounts payable.

## 3. Sample Problem

Banyan Printing buys a press. Invoice price 80,000 with 2% cash discount (taken); sales tax 5,600 (non-recoverable); freight 2,400; installation 3,000; test runs 1,500; operator training 2,000; transit insurance 600; repair of a part dropped during installation 900; first-year maintenance contract 1,200. Compute the capitalized cost and the amount expensed.

## 4. Solution

Cash discount: $80{,}000 \times 2\% = 1{,}600$.

Cost: $80{,}000 - 1{,}600 + 5{,}600 + 2{,}400 + 3{,}000 + 1{,}500 + 600 = 91{,}500$.

Expensed: $2{,}000 + 900 + 1{,}200 = 4{,}100$.

| Account | Debit | Credit |
|---|---|---|
| Equipment | 91,500 | |
| Training expense | 2,000 | |
| Repairs expense | 900 | |
| Prepaid maintenance | 1,200 | |
| Cash | | 95,600 |

Check: $91{,}500 + 4{,}100 = 95{,}600$. The maintenance contract is first a prepaid asset, then expensed over the year; the 4,100 counts it as an operating cost.

## 5. Pitfalls

- Capitalizing training and relocation. Fix: they do not make the asset ready; expense them.
- Ignoring the cash discount. Fix: reduce the cost (net method) even if you lose it, the loss is an expense.
- Depreciating land. Fix: land has no limited life.
- Capitalizing costs after the asset is ready. Fix: stop at ready-for-use.

## 6. Recall

Q: What is included in the cost of PPE?
A: All reasonable costs to acquire the asset and make it ready for use.

Q: Is training capitalized?
A: No, it is expensed.

Q: Which PPE category is not depreciated?
A: Land.

@@ 3 | TOPIC | What Costs to Capitalize? (Practice Problem) | Land, land improvements and building costs | MUST
## 1. Concept Explained

Imagine renovating a plot before building a house. Clearing the old shed is part of the price of the land, because you would not have bought that plot otherwise. The driveway you pave will wear out in 15 years, but the land stays. The house frame has its own life. Accountants keep three buckets, because each lasts a different time and so is depreciated differently.

Land holds everything that is permanent: purchase price, broker commission, legal and title fees, assumed back taxes, survey, clearing, grading and demolition of old buildings (net of salvage). Land improvements (fences, parking lots, landscaping) have limited lives and are depreciated. The building holds construction cost, architect fees, permits and capitalized interest during construction. Interest is capitalized only on qualifying expenditures during the construction period.

## 2. Formulas and Rules

$$\text{Land} = \text{Price} + \text{Commission} + \text{Legal} + \text{Back taxes} + \text{Demolition} - \text{Salvage} + \text{Survey} + \text{Grading}$$

$$\text{Building} = \text{Construction} + \text{Architect} + \text{Permits} + \text{Capitalized interest}$$

Land improvements: separate account, depreciated over their own useful life.

```mermaid
flowchart TD
    A["Expenditure"] --> B{"Permanent?"}
    B -->|"Yes"| C["Land"]
    B -->|"No, site feature"| D["Land improvements"]
    B -->|"No, structure"| E["Building"]
```

## 3. Sample Problem

Baobab Ltd buys a plot for a new factory. Purchase price 500,000; broker's commission 30,000; legal and title fees 8,000; back property taxes assumed 12,000; demolition of the old building 20,000; salvage from the demolition 5,000; survey 3,000; grading 15,000. Construction: architect 40,000; building permit 6,000; construction contract 900,000; capitalized interest 25,000. Parking lot 60,000. Compute the balance of Land, Land improvements and Building.

## 4. Solution

Land: $500{,}000 + 30{,}000 + 8{,}000 + 12{,}000 + 20{,}000 - 5{,}000 + 3{,}000 + 15{,}000 = 583{,}000$.

Building: $40{,}000 + 6{,}000 + 900{,}000 + 25{,}000 = 971{,}000$.

Land improvements: 60,000.

| Account | Debit | Credit |
|---|---|---|
| Land | 583,000 | |
| Building | 971,000 | |
| Land improvements | 60,000 | |
| Cash and interest payable | | 1,614,000 |

Total $583{,}000 + 971{,}000 + 60{,}000 = 1{,}614{,}000$.

## 5. Pitfalls

- Expensing demolition of an old building bought with the land. Fix: capitalize it to land net of salvage.
- Putting the parking lot in Land. Fix: land improvements are depreciable.
- Capitalizing interest on the purchase of land that is idle. Fix: only on qualifying construction expenditures.
- Forgetting salvage proceeds. Fix: subtract from the land cost.

## 6. Recall

Q: Where does the cost of demolishing an old building go?
A: Into Land, net of any salvage proceeds.

Q: Why separate land improvements from land?
A: They have limited lives and are depreciated; land is not.

Q: When is interest capitalized?
A: During construction on qualifying expenditures of a self-constructed asset.

@@ 3 | TOPIC | Lump-Sum Purchases of PPE (Basket Purchases) | Allocate one price across several assets by relative fair value | MUST
## 1. Concept Explained

If you buy a furnished flat for one price, the accountant wants to know how much of it was the flat, how much the sofa and how much the fridge. Each piece lasts a different time, so each must be recorded separately. The only fair way is to split the price in proportion to what each would have cost on its own.

In a basket purchase, you pay a single amount for land, building and equipment together. Allocate the total cost to each asset using relative fair values (or appraised values). The allocation matters mostly because land is not depreciated and the building and equipment are, with different lives. If fair value is unknown for one asset, use the residual after the others.

## 2. Formulas and Rules

$$\text{Allocated cost}_i = \text{Total price} \times \frac{FV_i}{\sum FV}$$

Add directly attributable acquisition costs to the total before allocating. Journal entry: Dr each asset at its allocated cost, Cr Cash or Note.

## 3. Sample Problem

Zephyr Ltd pays 900,000 for a site containing land (appraised 400,000), a building (500,000) and equipment (100,000). Allocate the price and prepare the entry.

## 4. Solution

Total appraised value: $400{,}000 + 500{,}000 + 100{,}000 = 1{,}000{,}000$.

| Asset | Appraised | Share | Allocated cost |
|---|---|---|---|
| Land | 400,000 | 40% | 360,000 |
| Building | 500,000 | 50% | 450,000 |
| Equipment | 100,000 | 10% | 90,000 |
| Total | 1,000,000 | 100% | 900,000 |

| Account | Debit | Credit |
|---|---|---|
| Land | 360,000 | |
| Building | 450,000 | |
| Equipment | 90,000 | |
| Cash | | 900,000 |

The discount versus appraisal (100,000) is spread proportionally; no gain is recorded.

## 5. Pitfalls

- Allocating using book values from the seller. Fix: use fair value.
- Booking the discount as a gain. Fix: reduce each asset proportionally.
- Allocating by asset count or area. Fix: relative fair value only.

## 6. Recall

Q: How is a lump-sum price allocated?
A: In proportion to the relative fair values of the assets.

Q: Why does the allocation matter?
A: Land is not depreciated while buildings and equipment are.

@@ 3 | TOPIC | Non-Monetary Exchanges of PPE | Trading one asset for another, with or without commercial substance | SHOULD
## 1. Concept Explained

Trading in an old truck on a new one is like part-exchange on a car. The dealer values your old car at today's market price; you pay the difference in cash. If the old car's book value is less than what the dealer credits you, you made a gain on it.

For an exchange with commercial substance (future cash flows change significantly), the new asset is recorded at the fair value of the asset given up plus cash paid, and a gain or loss is recognized on the old asset. Without commercial substance, gains are deferred by reducing the cost of the new asset, while losses are recognized immediately. The same logic applies under IFRS (IAS 16), where fair value of the new asset is used if it is more reliably measurable.

## 2. Formulas and Rules

$$\text{Gain (loss)} = FV_{old} - \text{Book value}_{old}$$

$$\text{New asset (with substance)} = FV_{old} + \text{Cash paid}$$

$$\text{New asset (no substance, gain)} = \text{Book value}_{old} + \text{Cash paid}$$

## 3. Sample Problem

Cobalt Ltd exchanges an old machine (cost 80,000, accumulated depreciation 50,000, fair value 40,000) plus 50,000 cash for a new machine (fair value 90,000). Record the exchange (a) with commercial substance and (b) without commercial substance.

## 4. Solution

Book value of the old machine: $80{,}000 - 50{,}000 = 30{,}000$. Gain: $40{,}000 - 30{,}000 = 10{,}000$.

(a) New machine: $40{,}000 + 50{,}000 = 90{,}000$.

| Account | Debit | Credit |
|---|---|---|
| New machine | 90,000 | |
| Accumulated depreciation | 50,000 | |
| Old machine | | 80,000 |
| Cash | | 50,000 |
| Gain on exchange | | 10,000 |

(b) New machine: $30{,}000 + 50{,}000 = 80{,}000$; gain deferred.

| Account | Debit | Credit |
|---|---|---|
| New machine | 80,000 | |
| Accumulated depreciation | 50,000 | |
| Old machine | | 80,000 |
| Cash | | 50,000 |

## 5. Pitfalls

- Using book value as the new asset cost in an exchange with substance. Fix: use fair value.
- Deferring a loss. Fix: losses are recognized immediately in both cases.
- Forgetting to remove accumulated depreciation. Fix: derecognize both old asset and its contra account.

## 6. Recall

Q: What cost does the new asset take in an exchange with commercial substance?
A: Fair value of the asset given up plus cash paid.

Q: How is a gain treated when the exchange lacks commercial substance?
A: It is deferred through a lower cost of the new asset.

@@ 3 | TOPIC | Asset Retirement Obligations (AROs) | Recording and accreting a future dismantling obligation | SHOULD
## 1. Concept Explained

Renting a shop means you promise to restore it to its original state when you leave. You already know you will owe that cost, so a careful accountant records the promise now, not on the last day. But the cost is far in the future, so today it is worth less, and that gap closes each year like interest on a loan.

An ARO is a legal obligation to retire a long-lived asset (decommission a plant, remove a drilling rig). Recognize the liability at the present value of expected cost when incurred, and add the same amount to the asset's cost. Each year the liability grows by accretion expense (discount rate times opening liability). The capitalized amount is depreciated over the asset's life. At settlement, the difference between the liability and actual cost is a gain or loss. IFRS (IAS 37) works the same way; discount rates differ (verify current version).

## 2. Formulas and Rules

$$PV = \frac{\text{Expected cost}}{(1+r)^n}$$

$$\text{Accretion}_t = r \times \text{Liability}_{t-1}$$

| Event | Debit | Credit |
|---|---|---|
| Recognition | Asset (ARO cost) | ARO liability |
| Each year | Accretion expense | ARO liability |
| Each year | Depreciation expense | Accumulated depreciation |
| Settlement | ARO liability, loss or | Cash, gain |

## 3. Sample Problem

Rana Power installs a plant on 1 January 2026. It must dismantle it after 10 years at an expected cost of 500,000. Credit-adjusted risk-free rate is 8%. Compute the initial ARO, 2026 accretion and depreciation of the ARO asset (straight-line). At the end of 10 years, the actual cost is 520,000. Record settlement (assume the liability has accreted to 500,000).

## 4. Solution

$PV = 500{,}000 / 1.08^{10} = 231{,}597$ (rounded).

| Account | Debit | Credit |
|---|---|---|
| Plant (ARO portion) | 231,597 | |
| ARO liability | | 231,597 |

Accretion 2026: $231{,}597 \times 8\% = 18{,}528$. Liability end 2026: 250,125.

| Account | Debit | Credit |
|---|---|---|
| Accretion expense | 18,528 | |
| ARO liability | | 18,528 |

Depreciation of the ARO asset: $231{,}597 / 10 = 23{,}160$ per year (rounded).

Settlement: loss $520{,}000 - 500{,}000 = 20{,}000$.

| Account | Debit | Credit |
|---|---|---|
| ARO liability | 500,000 | |
| Loss on settlement | 20,000 | |
| Cash | | 520,000 |

## 5. Pitfalls

- Recording the undiscounted cost. Fix: record present value.
- Calling accretion interest expense on a loan. Fix: it is a separate operating-type charge but not depreciation.
- Not depreciating the capitalized ARO. Fix: depreciate over the asset's life.
- Updating the original discount rate each year for unchanged estimates. Fix: upward revisions use current rate, downward revisions use the original (US GAAP).

## 6. Recall

Q: At what amount is an ARO first recorded?
A: The present value of the expected retirement cost.

Q: What increases the ARO liability each year?
A: Accretion expense (discount rate times opening liability).

Q: Where does the offsetting debit go?
A: Added to the carrying amount of the related asset.

@@ 2 | MODULE | Depreciation methods | Allocating cost over the useful life | 
Depreciation allocates the depreciable base (cost minus residual value) to the periods that benefit from the asset. It is allocation, not valuation. The choice of method should reflect how the asset's benefits are used up: evenly over time, with output, or faster early on. These topics cover the main methods and the partial-year convention that makes exam questions harder.

@@ 3 | TOPIC | Intro to Depreciation, Depletion & Impairment | The three ways cost leaves the balance sheet | MUST
## 1. Concept Explained

A new delivery van loses value the moment it leaves the lot, and loses more each year. A gold mine loses value as the gold is dug out. A factory whose product has become obsolete may suddenly be worth far less than its book value. Three different "cost leaves the balance sheet" events, three different names.

Depreciation spreads the cost of a tangible asset over its useful life. Depletion does the same for natural resources, based on extraction. Impairment is an unplanned write-down when the asset's carrying amount is not recoverable. Depreciation needs three inputs: cost, residual (salvage) value and useful life (or total units). Methods are straight-line, activity-based (units of production), and accelerated (double-declining balance, sum-of-the-years'-digits). Whatever method is chosen, total depreciation over the life equals cost minus residual value.

## 2. Formulas and Rules

$$\text{Depreciable base} = \text{Cost} - \text{Residual value}$$

$$\text{SL} = \frac{\text{Cost} - \text{Residual}}{\text{Life}}$$

$$\text{DDB}_t = \frac{2}{\text{Life}} \times \text{Opening book value}_t$$

$$\text{SYD}_t = \frac{\text{Remaining life at start of year}}{\text{Life}(\text{Life}+1)/2} \times (\text{Cost} - \text{Residual})$$

DDB ignores residual in the rate but never depreciates below residual value. Entry: Dr Depreciation expense, Cr Accumulated depreciation.

```mermaid
flowchart LR
    A["Cost - residual"] --> B{"Pattern of use"}
    B -->|"Even"| C["Straight-line"]
    B -->|"Output"| D["Units of production"]
    B -->|"Front-loaded"| E["DDB or SYD"]
```

## 3. Sample Problem

Nimbus Ltd buys a machine on 1 January 2026 for 50,000, residual value 5,000, life 5 years. Compute year-1 depreciation under straight-line, double-declining balance and sum-of-the-years'-digits. Compare book values at the end of year 1.

## 4. Solution

Base: $50{,}000 - 5{,}000 = 45{,}000$.

| Method | Calculation | Year-1 | Book value end year 1 |
|---|---|---|---|
| Straight-line | $45{,}000 / 5$ | 9,000 | 41,000 |
| DDB | $40\% \times 50{,}000$ | 20,000 | 30,000 |
| SYD | $5/15 \times 45{,}000$ | 15,000 | 35,000 |

Entry (DDB): Dr Depreciation expense 20,000, Cr Accumulated depreciation 20,000.

All three reach 5,000 book value at the end of year 5.

## 5. Pitfalls

- Using cost as the base for SL and SYD. Fix: subtract residual value first.
- Applying the DDB rate to cost every year. Fix: apply to opening book value.
- Calling depreciation a valuation. Fix: it is cost allocation.
- Depreciating below residual. Fix: cap the last year.

## 6. Recall

Q: What is the depreciable base?
A: Cost minus residual value.

Q: What is the difference between depreciation and impairment?
A: Depreciation is a planned allocation; impairment is an unplanned write-down.

Q: Which method ignores residual in the rate?
A: Double-declining balance.

@@ 3 | TOPIC | Straight-Line Depreciation (Partial Year) | Even charge each year with a first-year fraction | MUST
## 1. Concept Explained

Renting a flat for 5 years at a flat rent means each month carries the same cost. If you move in on 1 April, your first calendar year includes only nine of those months. Straight-line depreciation is that flat rent applied to an asset.

Annual depreciation is the same each full year. When the asset is bought mid-year, the first (and last) fiscal years carry a fraction of the annual amount. The common conventions are months in service divided by 12, or the half-year convention. The total over the life stays equal to cost minus residual value, so the final partial year picks up the remaining months.

## 2. Formulas and Rules

$$\text{Annual depreciation} = \frac{\text{Cost} - \text{Residual}}{\text{Life in years}}$$

$$\text{Partial-year depreciation} = \text{Annual} \times \frac{\text{Months in use}}{12}$$

Entry: Dr Depreciation expense, Cr Accumulated depreciation. Book value = Cost - Accumulated depreciation.

## 3. Sample Problem

Helix Ltd buys equipment on 1 April 2026 for 120,000. Residual value 12,000; life 5 years; year-end 31 December. Compute depreciation for each fiscal year and the book value at 31 December 2027.

## 4. Solution

Annual: $(120{,}000 - 12{,}000) / 5 = 21{,}600$.

| Year | Months | Depreciation | Accumulated | Book value |
|---|---|---|---|---|
| 2026 | 9 | 16,200 | 16,200 | 103,800 |
| 2027 | 12 | 21,600 | 37,800 | 82,200 |
| 2028 | 12 | 21,600 | 59,400 | 60,600 |
| 2029 | 12 | 21,600 | 81,000 | 39,000 |
| 2030 | 12 | 21,600 | 102,600 | 17,400 |
| 2031 | 3 | 5,400 | 108,000 | 12,000 |

2026: $21{,}600 \times 9/12 = 16{,}200$; 2031: $21{,}600 \times 3/12 = 5{,}400$. Book value at 31 December 2027 is 82,200.

| Account | Debit | Credit |
|---|---|---|
| Depreciation expense (2026) | 16,200 | |
| Accumulated depreciation | | 16,200 |

## 5. Pitfalls

- Forgetting a sixth fiscal year. Fix: a 5-year life starting mid-year spans 6 fiscal years.
- Using 12 months in year 1. Fix: prorate by months in use.
- Depreciating to zero. Fix: stop at residual.
- Mixing conventions. Fix: state the convention and apply it consistently.

## 6. Recall

Q: What is the straight-line formula?
A: (Cost - residual) divided by useful life.

Q: How is first-year partial depreciation computed?
A: Annual depreciation times months in use over 12.

Q: How many fiscal years does a 5-year asset bought in April span?
A: Six.

@@ 3 | TOPIC | Units-of-Production Depreciation | Depreciation driven by usage | MUST
## 1. Concept Explained

A car's tyres wear by kilometres driven, not by the calendar. Idle for a year, they barely change. Units-of-production depreciation follows that logic: a machine that produces more this year is used up more.

You first compute a rate per unit (hours, kilometres or units of output) from the depreciable base and total expected activity. Each period's depreciation is that rate times the period's activity. It suits assets whose wear is output-related and which have variable usage. It ignores time, so very idle assets might still deteriorate from obsolescence; some companies cap using a time-based floor.

## 2. Formulas and Rules

$$\text{Rate} = \frac{\text{Cost} - \text{Residual}}{\text{Total expected units}}$$

$$\text{Depreciation}_t = \text{Rate} \times \text{Units}_t$$

No partial-year proration is needed: the units already reflect use. Stop when cumulative depreciation reaches cost minus residual.

## 3. Sample Problem

Quill Ltd buys a press for 240,000 with residual value 30,000. It is expected to produce 700,000 units. Output: 2026, 90,000; 2027, 120,000; 2028, 150,000. Compute depreciation and the book value at the end of 2028.

## 4. Solution

Rate: $(240{,}000 - 30{,}000) / 700{,}000 = 0.30$ per unit.

| Year | Units | Depreciation | Accumulated | Book value |
|---|---|---|---|---|
| 2026 | 90,000 | 27,000 | 27,000 | 213,000 |
| 2027 | 120,000 | 36,000 | 63,000 | 177,000 |
| 2028 | 150,000 | 45,000 | 108,000 | 132,000 |

| Account | Debit | Credit |
|---|---|---|
| Depreciation expense (2028) | 45,000 | |
| Accumulated depreciation | | 45,000 |

## 5. Pitfalls

- Using cost, not the depreciable base, to compute the rate. Fix: subtract residual.
- Prorating for part-year. Fix: units already capture use.
- Continuing after the base is exhausted. Fix: cap at residual.

## 6. Recall

Q: How is the per-unit rate found?
A: (Cost - residual) divided by total expected units.

Q: Does units-of-production need a partial-year adjustment?
A: No; the activity measure covers it.

@@ 3 | TOPIC | Double-Declining-Balance Depreciation (Partial Year) | Accelerated depreciation at twice the straight-line rate | SHOULD
## 1. Concept Explained

New phones lose the most value in the first year. Double-declining balance (DDB) mirrors that: a bigger charge early, smaller later. The rate is twice the straight-line rate, applied to a book value that keeps shrinking.

DDB rate is $2/\text{life}$, applied to opening book value, with no deduction of residual value in the base. Depreciation stops once book value hits residual. With a mid-year purchase, compute depreciation by asset-year (each 12 months from the purchase date), then allocate to fiscal years by months: each fiscal year takes the portion of two adjacent asset-years it overlaps.

## 2. Formulas and Rules

$$\text{Rate} = \frac{2}{\text{Life}}$$

$$D_t = \text{Rate} \times BV_{t-1}, \quad D_t \le BV_{t-1} - \text{Residual}$$

Fiscal year allocation (purchase with $m$ months in year 1): year 1 = $m/12 \times D_1$; year $k$ = $(12-m)/12 \times D_{k-1} + m/12 \times D_k$.

## 3. Sample Problem

Fable Ltd buys equipment on 1 October 2026 for 100,000, residual 10,000, life 5 years, year-end 31 December. Compute DDB depreciation for each fiscal year.

## 4. Solution

Rate 40%. Asset-year depreciation:

| Asset year | Opening BV | Depreciation | Closing BV |
|---|---|---|---|
| 1 | 100,000 | 40,000 | 60,000 |
| 2 | 60,000 | 24,000 | 36,000 |
| 3 | 36,000 | 14,400 | 21,600 |
| 4 | 21,600 | 8,640 | 12,960 |
| 5 | 12,960 | 2,960 (capped) | 10,000 |

Year 5 would be 5,184 but is capped at $12{,}960 - 10{,}000 = 2{,}960$.

Fiscal years (3 months in 2026):

| Fiscal year | Calculation | Depreciation |
|---|---|---|
| 2026 | 3/12 x 40,000 | 10,000 |
| 2027 | 9/12 x 40,000 + 3/12 x 24,000 | 36,000 |
| 2028 | 9/12 x 24,000 + 3/12 x 14,400 | 21,600 |
| 2029 | 9/12 x 14,400 + 3/12 x 8,640 | 12,960 |
| 2030 | 9/12 x 8,640 + 3/12 x 2,960 | 7,220 |
| 2031 | 9/12 x 2,960 | 2,220 |
| Total | | 90,000 |

Total equals cost minus residual: $100{,}000 - 10{,}000 = 90{,}000$.

## 5. Pitfalls

- Subtracting residual before applying the rate. Fix: use book value; residual only caps.
- Applying 3/12 only in year 1 and full years thereafter. Fix: split each asset-year across fiscal years.
- Depreciating below residual. Fix: cap the final year.
- Using rate 2 times SL on cost each year. Fix: apply to declining book value.

## 6. Recall

Q: What is the DDB rate for a 5-year asset?
A: 40% (2 divided by 5).

Q: Is residual used in the DDB calculation?
A: Not in the base; it only limits the final depreciation.

Q: How is partial year handled?
A: Compute by asset-year, then allocate by months to fiscal years.

@@ 3 | TOPIC | Sum-of-the-Years'-Digits Depreciation (Partial Year) | Accelerated depreciation with a falling fraction | SHOULD
## 1. Concept Explained

Think of splitting a 15-slice pizza among five years, giving the first year 5 slices, then 4, 3, 2 and 1. The sum of the digits 1 to 5 is 15, so the first year gets 5/15 of the base, the second 4/15, and so on. Early years take bigger bites.

SYD applies a declining fraction to a constant depreciable base (cost minus residual). Denominator is $n(n+1)/2$; numerator is the remaining life at the start of each asset-year. As with DDB, a mid-year purchase requires allocating asset-year amounts across fiscal years by months.

## 2. Formulas and Rules

$$\text{SYD} = \frac{n(n+1)}{2}$$

$$D_t = \frac{n - t + 1}{\text{SYD}} \times (\text{Cost} - \text{Residual})$$

Fiscal year allocation as in DDB: year 1 = $m/12 \times D_1$; year $k$ = $(12-m)/12 \times D_{k-1} + m/12 \times D_k$.

## 3. Sample Problem

Fable Ltd buys equipment on 1 October 2026 for 100,000, residual 10,000, life 5 years, year-end 31 December. Compute SYD depreciation per fiscal year.

## 4. Solution

SYD: $5 \times 6 / 2 = 15$. Base 90,000.

| Asset year | Fraction | Depreciation |
|---|---|---|
| 1 | 5/15 | 30,000 |
| 2 | 4/15 | 24,000 |
| 3 | 3/15 | 18,000 |
| 4 | 2/15 | 12,000 |
| 5 | 1/15 | 6,000 |

Fiscal years:

| Fiscal year | Calculation | Depreciation |
|---|---|---|
| 2026 | 3/12 x 30,000 | 7,500 |
| 2027 | 9/12 x 30,000 + 3/12 x 24,000 | 28,500 |
| 2028 | 9/12 x 24,000 + 3/12 x 18,000 | 22,500 |
| 2029 | 9/12 x 18,000 + 3/12 x 12,000 | 16,500 |
| 2030 | 9/12 x 12,000 + 3/12 x 6,000 | 10,500 |
| 2031 | 9/12 x 6,000 | 4,500 |
| Total | | 90,000 |

Book value at 31 December 2027: $100{,}000 - 7{,}500 - 28{,}500 = 64{,}000$.

## 5. Pitfalls

- Using cost without subtracting residual. Fix: base is cost minus residual.
- Using the wrong denominator. Fix: $n(n+1)/2$, not the life.
- Ignoring the fiscal-year allocation. Fix: blend adjacent asset-years.
- Reversing the fractions. Fix: first year gets the largest numerator.

## 6. Recall

Q: What is the SYD denominator for a 5-year life?
A: 15.

Q: Does SYD deduct residual value from the base?
A: Yes, the base is cost minus residual.

Q: Which fraction applies to the first asset-year?
A: n/SYD (5/15 for a 5-year life).

@@ 2 | MODULE | Disposal, estimates, depletion and impairment | Events after the asset is in service | 
Once an asset is in use, three things can change the story: you sell it, your estimates change, or the asset loses value beyond what depreciation assumes. Natural resources have their own allocation method, depletion. These topics show how to bring depreciation up to date, remove the asset, revise estimates prospectively and test for impairment under US GAAP and IFRS.

@@ 3 | TOPIC | Sale of a Capital Asset (Gain or Loss) | Update depreciation, remove the asset, compute gain or loss | MUST
## 1. Concept Explained

Selling a used car, you first work out what it's "worth in your books" (what you paid minus the wear you've already charged), then compare it with the sale price. The difference is your gain or loss. But if you sell mid-year, you must first book the depreciation up to the sale date, otherwise the book value is overstated.

Steps: (1) record depreciation from the last year-end to the sale date; (2) compute book value; (3) remove the asset and its accumulated depreciation; (4) recognize the gain or loss as proceeds minus book value. Gains and losses appear in operating income as other items.

## 2. Formulas and Rules

$$\text{Book value} = \text{Cost} - \text{Accumulated depreciation (to sale date)}$$

$$\text{Gain (loss)} = \text{Proceeds} - \text{Book value}$$

| Event | Debit | Credit |
|---|---|---|
| Update depreciation | Depreciation expense | Accumulated depreciation |
| Sale | Cash, Accumulated depreciation, (Loss) | Asset, (Gain) |

## 3. Sample Problem

Helix Ltd bought equipment on 1 January 2024 for 120,000, residual 12,000, life 5 years, straight-line. It sold it on 1 July 2026 for 55,000. Record the entries.

## 4. Solution

Annual depreciation: $108{,}000 / 5 = 21{,}600$. Accumulated at 31 December 2025: $2 \times 21{,}600 = 43{,}200$.

Update for 6 months: $21{,}600 \times 6/12 = 10{,}800$.

| Account | Debit | Credit |
|---|---|---|
| Depreciation expense | 10,800 | |
| Accumulated depreciation | | 10,800 |

Accumulated: $43{,}200 + 10{,}800 = 54{,}000$. Book value: $120{,}000 - 54{,}000 = 66{,}000$. Loss: $55{,}000 - 66{,}000 = -11{,}000$.

| Account | Debit | Credit |
|---|---|---|
| Cash | 55,000 | |
| Accumulated depreciation | 54,000 | |
| Loss on sale | 11,000 | |
| Equipment | | 120,000 |

Debits $55{,}000 + 54{,}000 + 11{,}000 = 120{,}000$.

## 5. Pitfalls

- Skipping depreciation to the sale date. Fix: update first.
- Computing gain against cost. Fix: compare with book value.
- Leaving accumulated depreciation on the books. Fix: debit it in the disposal entry.
- Putting the loss in OCI. Fix: it goes in net income.

## 6. Recall

Q: What must be done before recording a mid-year sale?
A: Record depreciation up to the date of sale.

Q: How is gain or loss on sale computed?
A: Proceeds minus book value.

@@ 3 | TOPIC | Revision of Depreciation Rates (Change in Estimate) | Prospective change in life or residual value | SHOULD
## 1. Concept Explained

You planned to keep a laptop for four years but it still runs great in year four, so you decide it will last two more. You do not rewrite the past; you spread what's left over the new remaining time. A change in estimate works the same way.

Changes in useful life, residual value or method (a change in estimate effected by a change in method) are applied prospectively: no restatement. Compute the book value at the revision date, subtract the new residual, and divide by the new remaining life. Disclose the nature and effect. Under IFRS (IAS 8) the treatment is the same.

## 2. Formulas and Rules

$$D_{new} = \frac{BV_{revision} - \text{New residual}}{\text{Remaining life}}$$

$$\text{Remaining life} = \text{New total life} - \text{Years already depreciated}$$

No catch-up adjustment and no change to prior-period figures.

## 3. Sample Problem

Mosaic Ltd bought a machine for 90,000 with residual 10,000 and a life of 8 years (straight-line). After 3 years of use (end of year 3), management decides the total life is 11 years and the residual is 5,000. Compute the new annual depreciation.

## 4. Solution

Original depreciation: $(90{,}000 - 10{,}000) / 8 = 10{,}000$. After 3 years accumulated 30,000; book value 60,000.

Remaining life: $11 - 3 = 8$ years.

New depreciation: $(60{,}000 - 5{,}000) / 8 = 6{,}875$.

| Account | Debit | Credit |
|---|---|---|
| Depreciation expense | 6,875 | |
| Accumulated depreciation | | 6,875 |

Years 4 to 11 each carry 6,875, ending at book value 5,000: $60{,}000 - 8 \times 6{,}875 = 5{,}000$.

## 5. Pitfalls

- Restating prior years. Fix: apply prospectively.
- Dividing by the new total life instead of remaining life. Fix: subtract years already used.
- Forgetting the new residual. Fix: use it in the base.
- Booking a catch-up. Fix: none is allowed for estimate changes.

## 6. Recall

Q: How is a change in estimate applied?
A: Prospectively, with no restatement.

Q: What base is depreciated after a revision?
A: Book value at revision minus new residual value.

@@ 3 | TOPIC | Depletion of Natural Resources | Units-based allocation of resource cost | SHOULD
## 1. Concept Explained

A coal mine is like a jar of sweets. Each time you take some out, there is less left, and the cost of the jar should be spread over the sweets taken, not over calendar time. Depletion allocates the cost of a natural resource to the units extracted.

The depletable base includes acquisition cost, development cost and the discounted restoration obligation (ARO), minus residual value of the land. Depletion per unit is base divided by estimated recoverable units. Depletion goes to inventory when the resource is extracted, and to cost of goods sold when sold. Assets such as buildings and equipment at the site are depreciated over the shorter of their life or the resource life.

## 2. Formulas and Rules

$$\text{Depletion rate} = \frac{\text{Cost} + \text{Development} + \text{ARO} - \text{Residual}}{\text{Estimated recoverable units}}$$

$$\text{Depletion} = \text{Rate} \times \text{Units extracted}$$

| Event | Debit | Credit |
|---|---|---|
| Extract | Inventory | Accumulated depletion |
| Sell | Cost of goods sold | Inventory |

## 3. Sample Problem

Granite Mining buys a mine for 2,700,000, expects to incur 300,000 of restoration cost (PV already counted in this amount), and expects land residual value of 600,000. Estimated reserves: 4,000,000 tonnes. In 2026 it extracts 500,000 tonnes and sells 400,000. Compute depletion, cost of sales and ending inventory cost.

## 4. Solution

Base: $2{,}700{,}000 + 300{,}000 - 600{,}000 = 2{,}400{,}000$.

Rate: $2{,}400{,}000 / 4{,}000{,}000 = 0.60$ per tonne.

Depletion for extraction: $0.60 \times 500{,}000 = 300{,}000$.

| Account | Debit | Credit |
|---|---|---|
| Inventory (coal) | 300,000 | |
| Accumulated depletion | | 300,000 |

Sold: $0.60 \times 400{,}000 = 240{,}000$ to cost of goods sold; inventory remains $0.60 \times 100{,}000 = 60{,}000$.

| Account | Debit | Credit |
|---|---|---|
| Cost of goods sold (depletion) | 240,000 | |
| Inventory | | 240,000 |

## 5. Pitfalls

- Expensing depletion for tonnes extracted but unsold. Fix: it stays in inventory.
- Forgetting the restoration cost. Fix: include the ARO in the base.
- Ignoring residual land value. Fix: subtract it.
- Changing reserves without revising. Fix: revise the rate prospectively.

## 6. Recall

Q: How is depletion calculated?
A: Depletable base divided by estimated units, times units extracted.

Q: Where does depletion go before the resource is sold?
A: Into inventory.

@@ 3 | TOPIC | Asset Impairment: US GAAP vs. IFRS | Recoverability tests and loss measurement | MUST
## 1. Concept Explained

A restaurant whose neighbourhood empties out may still be worth running, but not for what you paid for the kitchen. Impairment recognizes that the asset's book value is higher than what it can recover.

US GAAP (ASC 360) uses a two-step test for assets held and used. Step 1 (recoverability): if the carrying amount exceeds the undiscounted future cash flows, the asset is impaired. Step 2 (measurement): loss is carrying amount minus fair value. IFRS (IAS 36) has a one-step test: if carrying amount exceeds recoverable amount (the higher of fair value less costs of disposal and value in use, which is discounted cash flows), the loss is the difference. IFRS allows reversal (not for goodwill), capped at the carrying amount that would have existed without the impairment; US GAAP prohibits reversal for held-and-used assets.

## 2. Formulas and Rules

$$\text{US GAAP loss} = CA - FV \quad \text{if } CA > \sum \text{undiscounted CF}$$

$$\text{IFRS loss} = CA - \max(FVLCD,\ VIU)$$

```mermaid
flowchart TD
    A["Indicator of impairment"] --> B{"US GAAP: CA above undiscounted CF?"}
    B -->|"No"| C["No loss"]
    B -->|"Yes"| D["Loss = CA - fair value"]
    A --> E{"IFRS: CA above recoverable amount?"}
    E -->|"Yes"| F["Loss = CA - recoverable amount"]
```

Entry: Dr Impairment loss, Cr Accumulated impairment (or asset).

## 3. Sample Problem

Tidal Ltd has a plant with carrying amount 800,000 and remaining life 4 years (no residual). Undiscounted expected cash flows 760,000; fair value 650,000; costs of disposal 10,000; value in use 680,000. (a) Compute the loss under US GAAP and IFRS. (b) After one year under IFRS the recoverable amount is 700,000; compute the reversal.

## 4. Solution

(a) US GAAP: $800{,}000 > 760{,}000$ so impaired; loss $800{,}000 - 650{,}000 = 150{,}000$.

| Account | Debit | Credit |
|---|---|---|
| Impairment loss | 150,000 | |
| Plant (accumulated impairment) | | 150,000 |

IFRS: FVLCD $= 650{,}000 - 10{,}000 = 640{,}000$; recoverable amount $= \max(640{,}000, 680{,}000) = 680{,}000$. Loss $800{,}000 - 680{,}000 = 120{,}000$.

(b) After impairment: carrying 680,000, depreciation $680{,}000 / 4 = 170{,}000$; after year 1: 510,000. Without impairment: $800{,}000 - 200{,}000 = 600{,}000$.

Reversal: $\min(700{,}000, 600{,}000) - 510{,}000 = 90{,}000$.

| Account | Debit | Credit |
|---|---|---|
| Plant | 90,000 | |
| Reversal of impairment (profit) | | 90,000 |

US GAAP: no reversal; the written-down carrying amount is the new cost basis.

## 5. Pitfalls

- Computing the loss from undiscounted cash flows under US GAAP. Fix: undiscounted is only the trigger; fair value measures the loss.
- Using the higher of fair value and VIU after deducting no costs. Fix: use FVLCD.
- Reversing under US GAAP. Fix: prohibited.
- Reversing above the pre-impairment depreciated cost. Fix: cap it.

## 6. Recall

Q: What is the first test under US GAAP impairment?
A: Compare carrying amount with undiscounted future cash flows.

Q: What is recoverable amount under IFRS?
A: The higher of fair value less costs of disposal and value in use.

Q: Can impairment be reversed?
A: Under IFRS yes (except goodwill), under US GAAP no for held-and-used assets.
