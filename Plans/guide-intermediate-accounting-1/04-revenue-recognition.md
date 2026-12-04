@@ 1 | MODULE | Phase 4 - Revenue Recognition | The five-step model of ASC 606 and IFRS 15, applied to warranties, variable pricing, returns, bundles, long contracts and consignment. |
Revenue is the top line of the income statement, and it is where most accounting errors and frauds live. Since the converged standards ASC 606 (US GAAP) and IFRS 15 (verify current version), every company follows one principle: recognise revenue when control of a promised good or service passes to the customer, in the amount the company expects to be entitled to.

This phase starts with the five-step model and a full practice contract. It then handles the situations that make the model hard: warranties that are really a separate product, prices that vary with bonuses or rebates, customers who can return goods, bundles that must be split by standalone price, revenue earned over time on long projects, and goods sitting in someone else's shop on consignment.

Think of the five steps as a checklist an auditor walks through for every contract. Each later topic zooms in on one step: step 3 (price) for variable consideration and refunds, step 4 (allocation) for bundles and standalone prices, step 5 (timing) for percentage of completion and consignment. Learn the checklist first; the rest are applications.

@@ 3 | TOPIC | The 5 Steps of Revenue Recognition | ASC 606 and IFRS 15 five-step model: contract, performance obligations, price, allocation, recognition. | MUST
## 1. Concept Explained

Imagine ordering a custom suit. First you agree on a deal (the contract). The tailor promises specific things: the suit and free hemming (the promises). You agree a price. If the hemming is priced separately from the suit, you can say which part costs what (allocation). Finally, the tailor "earns" the money when you take the suit home or as each stage is finished (recognition). Revenue accounting is that same story in five steps.

The core principle of ASC 606 and IFRS 15 (verify current version) is that revenue is recognised when a company transfers control of promised goods or services to a customer, at the amount it expects to be entitled to. Control means the customer can direct the use of the asset and obtain substantially all of its remaining benefits. Delivery of risk and reward is a clue, not the test.

The model replaced a patchwork of industry rules (for example the old construction and software rules) with one framework. The judgement sits mainly in step 2 (what are the separate promises?) and step 5 (over time or at a point in time?).

## 2. Formulas and Rules

```mermaid
flowchart LR
  A["1 Identify contract"] --> B["2 Identify performance obligations"]
  B --> C["3 Determine transaction price"]
  C --> D["4 Allocate price to obligations"]
  D --> E["5 Recognise revenue when or as satisfied"]
```

| Step | Question | Key test |
|---|---|---|
| 1 | Is there a contract? | Approved, rights and payment terms identifiable, commercial substance, collection probable |
| 2 | What are we promising? | A promise is a separate performance obligation (PO) if it is distinct: customer can benefit on its own and it is separately identifiable in the contract |
| 3 | How much do we expect? | Fixed price plus variable consideration (constrained), significant financing, non-cash, less consideration payable to customer |
| 4 | How is price split? | Relative standalone selling price (SSP) |
| 5 | When is it earned? | Over time if any one of three criteria is met; otherwise at a point in time |

Over-time criteria: (a) the customer simultaneously receives and consumes the benefit; (b) the company's work creates or enhances an asset the customer controls; (c) the asset has no alternative use to the company and the company has an enforceable right to payment for work done.

Allocation formula:

$$\text{Allocated}_i = \text{Transaction price} \times \frac{SSP_i}{\sum SSP}$$

Journal patterns:

| Event | Account | Debit | Credit |
|---|---|---|---|
| Cash received before performance | Cash | X | |
| | Contract liability (unearned revenue) | | X |
| Performance satisfied | Contract liability | X | |
| | Revenue | | X |
| Performance before billing | Contract asset | X | |
| | Revenue | | X |

Variables: $SSP_i$ = price at which the company sells obligation $i$ separately.

## 3. Sample Problem

On 1 March, Lumen Print Ltd signs a contract to sell 1,000 custom brochures to a client for $8,000, delivery on 20 March, payment terms 30 days. The client has approved the contract and is creditworthy. Lumen also promises to store the master design file for free for 5 years at no extra price (it costs almost nothing and is not a distinct service the client expects to benefit from separately).

Required: walk through the five steps and record the revenue entry.

## 4. Solution

1. Contract: written, approved, rights and terms clear, payment probable. A contract exists on 1 March.
2. Performance obligations: the brochures are distinct. The free file storage is an administrative, immaterial promise, so no separate PO. One PO.
3. Transaction price: fixed at $8,000. No variable consideration, no significant financing (30 days).
4. Allocation: single PO, so all $8,000 goes to the brochures.
5. Recognition: control passes on delivery, 20 March, a point in time.

| 20 March | Debit | Credit |
|---|---|---|
| Accounts receivable | 8,000 | |
| Revenue | | 8,000 |

Matching cost entry (perpetual system, assume cost $5,000): Cost of goods sold Dr 5,000, Inventory Cr 5,000. No entry on 1 March because neither side has performed.

## 5. Pitfalls

- Recognising revenue when the contract is signed or cash received. Fix: signing creates rights only; revenue follows transfer of control.
- Treating every promise as its own PO. Fix: ask whether the promise is distinct and material in the context of the contract.
- Confusing delivery with control. Fix: look at who can direct use of the asset, for example bill-and-hold and consignment cases.
- Skipping step 1 collectibility. Fix: if collection is not probable, there is no contract, so any cash received is a liability.

## 6. Recall

Q: State the core principle of ASC 606.
A: Recognise revenue when control of goods or services transfers to the customer, in the amount of consideration the entity expects to be entitled to.

Q: What are the five steps?
A: Identify the contract, identify performance obligations, determine the transaction price, allocate it to the obligations, recognise revenue when or as each is satisfied.

Q: When is a promise a separate performance obligation?
A: When it is distinct: the customer can benefit from it on its own and it is separately identifiable from other promises.

Q: What is a contract liability?
A: The obligation to transfer goods or services for which the company has already received payment, often called unearned or deferred revenue.

@@ 3 | TOPIC | Applying the 5-Step Revenue Model (Practice Problem) | Full worked contract with a setup fee that is not distinct and revenue spread over time. | MUST
## 1. Concept Explained

Learning the five steps is like learning chess moves; a practice problem is the first real game. The classic trap is a gym membership with a joining fee. The joining fee feels like a separate product, but the member gets nothing for it on its own. It is just part of the price for the months of access that follow, so it gets spread over the membership.

The same logic applies to software-as-a-service (SaaS) onboarding, telecom activation fees and similar upfront charges. The skill here is to run the five steps in order, write down the conclusion of each, and then compute the journal entries. Doing it in this order stops you from jumping to "cash received equals revenue".

## 2. Formulas and Rules

Checklist for any contract:

1. Contract exists? (approval, rights, terms, substance, collectibility)
2. List promises, test each for distinctness. Setup activities that do not transfer a service are not POs.
3. Price = fixed + constrained variable. Include non-distinct fees.
4. Allocate by relative SSP if several POs.
5. Over time or point in time.

For a single PO satisfied evenly over time (stand-ready service):

$$\text{Revenue per period} = \frac{\text{Transaction price}}{\text{Number of periods}}$$

$$\text{Revenue to date} = \text{Revenue per period} \times \text{periods elapsed}$$

Journal entries:

| Event | Account | Debit | Credit |
|---|---|---|---|
| Receipt of upfront cash | Cash | X | |
| | Contract liability | | X |
| Each period | Contract liability | X | |
| | Revenue | | X |

## 3. Sample Problem

Nimbus Cloud Ltd signs a 12-month SaaS agreement with a customer on 1 November, year 1. Terms: $36,000 annual subscription plus a non-refundable onboarding fee of $2,400. Both are paid in cash on 1 November. Onboarding involves internal account setup only; the customer gets no usable service from it. Nimbus's year-end is 31 December.

Required: apply the five steps and prepare entries for 1 November and 31 December.

## 4. Solution

1. Contract: signed, payment received, so it exists.
2. Obligations: access to the platform for 12 months is one PO satisfied over time. Onboarding transfers nothing distinct, so it is not a PO.
3. Transaction price: $36,000 + $2,400 = $38,400.
4. Allocation: one PO, so $38,400.
5. Recognition: over time, straight line, because the customer simultaneously receives and consumes the service.

$$\frac{38{,}400}{12} = 3{,}200 \text{ per month}$$

| 1 Nov | Debit | Credit |
|---|---|---|
| Cash | 38,400 | |
| Contract liability | | 38,400 |

| 31 Dec (2 months) | Debit | Credit |
|---|---|---|
| Contract liability | 6,400 | |
| Revenue | | 6,400 |

Balance sheet at 31 Dec: contract liability $32,000 (10 months), all current. The wrong answer of recognising $2,400 at once would overstate year 1 revenue by $1,600 ($2,400 minus the two months' share of $400).

## 5. Pitfalls

- Booking the onboarding fee as immediate revenue. Fix: ask what the customer receives for it; if nothing distinct, fold it into the price.
- Using the invoice date instead of the service start date. Fix: count months of service actually provided.
- Forgetting the current versus non-current split of the contract liability. Fix: portion earned within 12 months is current.
- Using days when the contract specifies months. Fix: follow the pattern of transfer; monthly is normal for SaaS.

## 6. Recall

Q: Is a non-refundable setup fee revenue at signing?
A: Not if the setup does not transfer a distinct service; it is added to the transaction price and recognised as the main service is delivered.

Q: What account holds cash received before service?
A: Contract liability (unearned revenue).

Q: Straight-line revenue for a 12-month, $38,400 service after 2 months?
A: $6,400, since $38,400 / 12 = $3,200 per month.

Q: Why does a SaaS subscription qualify for over-time recognition?
A: The customer simultaneously receives and consumes the benefit as the company performs.

@@ 3 | TOPIC | Accounting for Warranties (Revenue Recognition) | Assurance-type versus service-type warranties and how each is recorded. | MUST
## 1. Concept Explained

A new phone comes with a one-year promise that it works. That promise is part of the phone. But the shop also offers "extended care" for two more years at an extra price. That is a separate product you may buy or skip, like buying travel insurance on top of a ticket.

ASC 606 and ASC 460 (verify current version) split warranties accordingly. An assurance-type warranty only promises the product meets agreed specifications. It is not a separate performance obligation; the company accrues the expected repair cost as an expense when it sells (matching). A service-type warranty gives the customer a service beyond that assurance, usually sold separately. It is a separate performance obligation, so part of the price is deferred and recognised over the coverage period. If a warranty cannot be separated into two parts, treat the whole as one PO. IFRS 15 and IAS 37 give the same split.

## 2. Formulas and Rules

| Feature | Assurance-type | Service-type |
|---|---|---|
| Sold separately? | No (included) | Yes, or customer can choose |
| Covers | Defects existing at sale | Beyond defects, or beyond normal period |
| Accounting | Accrue expense and liability at sale | Defer revenue, recognise over term |

Estimated warranty cost:

$$\text{Warranty expense} = \text{Units sold} \times \text{Estimated cost per unit}$$

$$\text{Liability end} = \text{Accrued} - \text{Actual costs incurred}$$

Service-type revenue per year:

$$\text{Revenue per year} = \frac{\text{Warranty price} \times \text{contracts}}{\text{Coverage years}}$$

| Event | Account | Debit | Credit |
|---|---|---|---|
| Sale, assurance | Warranty expense | X | |
| | Warranty liability | | X |
| Repair incurred | Warranty liability | X | |
| | Cash / parts | | X |
| Sale, extended | Cash | X | |
| | Contract liability | | X |
| Each year | Contract liability | X | |
| | Revenue | | X |

## 3. Sample Problem

In year 1, Kestrel Appliances sells 2,000 washers at $400 each, cash, including a standard one-year assurance warranty. Estimated warranty cost is $12 per unit. Actual repair costs in year 1 were $15,600. In addition, 500 customers buy a separate two-year extended warranty for $60 each, paid in cash at the start of the year. Coverage begins immediately; assume costs are incurred evenly.

Required: entries for year 1 and the warranty liability at year end.

## 4. Solution

Assurance accrual: $2{,}000 \times 12 = 24{,}000$.

| Sale | Debit | Credit |
|---|---|---|
| Warranty expense | 24,000 | |
| Warranty liability | | 24,000 |

| Repairs | Debit | Credit |
|---|---|---|
| Warranty liability | 15,600 | |
| Cash and parts | | 15,600 |

Year-end warranty liability: $24{,}000 - 15{,}600 = 8{,}400$.

Extended warranty: $500 \times 60 = 30{,}000$ received.

| On sale | Debit | Credit |
|---|---|---|
| Cash | 30,000 | |
| Contract liability | | 30,000 |

Year-end recognition: $30{,}000 / 2 = 15{,}000$.

| Year end | Debit | Credit |
|---|---|---|
| Contract liability | 15,000 | |
| Revenue | | 15,000 |

Contract liability remaining: $15{,}000$. Sales revenue of the washers, $800{,}000, is unaffected by the assurance warranty.

## 5. Pitfalls

- Deferring revenue for a standard assurance warranty. Fix: only service-type warranties create a PO; assurance is an expense accrual.
- Debiting warranty expense when repairs happen. Fix: expense at sale, then charge repairs against the liability.
- Mixing up the revenue for extended warranty with its costs. Fix: costs are expensed as incurred; revenue is separate.
- Ignoring updates to the estimate. Fix: change in estimate is recorded in the current period.

## 6. Recall

Q: How is an assurance-type warranty accounted for?
A: As a cost accrual: expense and liability when the product is sold.

Q: When is a warranty a separate performance obligation?
A: When it is service-type, such as one sold separately or covering more than defects present at sale.

Q: What happens to the price of an extended warranty?
A: It is deferred as a contract liability and recognised as revenue over the coverage period.

Q: Which standards cover assurance warranties?
A: ASC 460 under US GAAP and IAS 37 under IFRS (verify current version).

@@ 3 | TOPIC | Variable Consideration (Revenue Recognition) | Estimating bonuses, rebates and discounts, the constraint, and later changes in estimate. | MUST
## 1. Concept Explained

A taxi fare is fixed, but a restaurant bill with "10% off if you leave a review" is uncertain until you do it. Contracts often have prices that depend on future events: volume rebates, performance bonuses, penalties, price concessions. The seller still must book revenue as it delivers, so it must estimate the price.

Under ASC 606 and IFRS 15 (verify current version), the seller estimates variable consideration using either the expected value (probability-weighted sum, best with many outcomes) or the most likely amount (best with two outcomes). It then applies the constraint: include only the amount for which a significant reversal of cumulative revenue is not probable (IFRS: highly probable). Estimates are updated every reporting date, and the change is booked in the period of change.

## 2. Formulas and Rules

$$E[X] = \sum_{i} p_i x_i$$

where $p_i$ is the probability of outcome $i$ and $x_i$ its amount.

$$\text{Transaction price} = \text{Fixed} + \text{Constrained variable}$$

| Method | Use when |
|---|---|
| Expected value | Many possible outcomes, large portfolio |
| Most likely amount | Two or few outcomes |

Constraint factors: amount outside the company's influence (market, weather), long uncertainty, limited experience, broad range of outcomes, price concessions history.

Entries when sales are booked net of estimated rebate:

| Event | Account | Debit | Credit |
|---|---|---|---|
| Sale | Accounts receivable | gross | |
| | Revenue | | gross less est. rebate |
| | Refund liability | | est. rebate |
| Rebate paid | Refund liability | X | |
| | Cash | | X |
| Estimate change | Refund liability / Revenue | adjusts | adjusts |

## 3. Sample Problem

Orion Parts Ltd sells goods to a distributor for $100,000 gross, on account. The distributor receives a retroactive volume rebate depending on the year's purchases. Orion's estimate: 2% rebate (probability 30%), 5% (50%), 8% (20%). Orion has long experience with this distributor and the constraint is satisfied for the expected value. Later the final rebate is set at 5%.

Required: revenue and entries at sale and when the rebate is settled.

## 4. Solution

Expected rebate:

$$0.30 \times 2{,}000 + 0.50 \times 5{,}000 + 0.20 \times 8{,}000 = 600 + 2{,}500 + 1{,}600 = 4{,}700$$

Revenue initially: $100{,}000 - 4{,}700 = 95{,}300$.

| At sale | Debit | Credit |
|---|---|---|
| Accounts receivable | 100,000 | |
| Revenue | | 95,300 |
| Refund liability | | 4,700 |

Final rebate: $5\% \times 100{,}000 = 5{,}000$. The liability was $4{,}700$, so revenue is reduced by $300$.

| Settlement | Debit | Credit |
|---|---|---|
| Refund liability | 4,700 | |
| Revenue | 300 | |
| Cash (or AR credit) | | 5,000 |

Final revenue: $95{,}300 - 300 = 95{,}000$.

## 5. Pitfalls

- Using expected value for a binary bonus. Fix: with two outcomes the most likely amount is usually a better predictor.
- Skipping the constraint. Fix: even if the estimate is 80% likely, ask whether including it risks a big reversal.
- Booking the rebate as a marketing expense. Fix: it reduces revenue.
- Restating prior periods for changed estimates. Fix: change in estimate goes through current-period revenue.

## 6. Recall

Q: Name the two methods for estimating variable consideration.
A: Expected value (probability-weighted) and most likely amount.

Q: What does the constraint do?
A: Limits revenue to the amount for which a significant reversal is not probable.

Q: Where does a change in the estimated rebate show up?
A: In revenue of the period in which the estimate changes.

Q: Is a volume rebate an expense?
A: No, it is a reduction of the transaction price (revenue).

@@ 3 | TOPIC | Refund Liabilities & Return Assets | Sales with a right of return: refund liability, return asset and revenue net of expected returns. | MUST
## 1. Concept Explained

A shop with a 30-day return policy is like a library lending you a book you may keep: until the window closes, part of the sale can be undone. The seller cannot count revenue for goods it expects to come back. Instead it books a refund liability for the money it will return and a return asset for the inventory it will get back.

Under ASC 606 and IFRS 15 (verify current version), a right of return is not a separate PO. It is variable consideration. Revenue is recognised only for the units not expected to be returned; the rest is a refund liability. The company also recognises a right to recover goods (return asset) at the former carrying cost, less expected recovery costs and impairment, and reduces cost of goods sold.

## 2. Formulas and Rules

$$\text{Revenue} = (\text{Units sold} - \text{Expected returns}) \times \text{Price}$$

$$\text{Refund liability} = \text{Expected returns} \times \text{Price}$$

$$\text{Return asset} = \text{Expected returns} \times \text{Unit cost}$$

$$\text{COGS} = (\text{Units sold} - \text{Expected returns}) \times \text{Unit cost}$$

| Event | Account | Debit | Credit |
|---|---|---|---|
| Sale | Cash / AR | gross | |
| | Revenue | | net |
| | Refund liability | | expected refunds |
| Cost | COGS | net cost | |
| | Return asset | expected cost | |
| | Inventory | | total cost |

Return asset and refund liability are shown separately (not netted).

## 3. Sample Problem

Fable Gadgets sells 500 units at $80 each on credit (cost $50 each). Based on experience, 6% will be returned. At the end of the return period, 36 units are actually returned in resalable condition, and cash is refunded (customers paid immediately; assume AR was collected).

Required: sale entries and settlement entries.

## 4. Solution

Expected returns: $500 \times 6\% = 30$ units.

- Revenue: $470 \times 80 = 37{,}600$
- Refund liability: $30 \times 80 = 2{,}400$
- COGS: $470 \times 50 = 23{,}500$
- Return asset: $30 \times 50 = 1{,}500$
- Inventory out: $500 \times 50 = 25{,}000$

| Sale | Debit | Credit |
|---|---|---|
| Accounts receivable | 40,000 | |
| Refund liability | | 2,400 |
| Revenue | | 37,600 |

| Cost | Debit | Credit |
|---|---|---|
| Cost of goods sold | 23,500 | |
| Return asset | 1,500 | |
| Inventory | | 25,000 |

Actual returns: 36 units. Refund: $36 \times 80 = 2{,}880$, which is $480$ more than the liability.

| Refund | Debit | Credit |
|---|---|---|
| Refund liability | 2,400 | |
| Revenue | 480 | |
| Cash | | 2,880 |

Inventory returned: $36 \times 50 = 1{,}800$, versus the return asset of $1{,}500$.

| Goods back | Debit | Credit |
|---|---|---|
| Inventory | 1,800 | |
| Return asset | | 1,500 |
| Cost of goods sold | | 300 |

## 5. Pitfalls

- Recording full revenue and a "returns" expense later. Fix: net the expected returns at the sale date.
- Netting the return asset against the refund liability. Fix: show both gross.
- Valuing the return asset at selling price. Fix: use former carrying amount of inventory.
- Ignoring updates. Fix: re-estimate returns each period and adjust both sides.

## 6. Recall

Q: What is a refund liability?
A: The amount of consideration the seller expects to refund to customers for goods it expects to be returned.

Q: At what amount is a return asset recorded?
A: At the former carrying amount (cost) of the goods, less expected recovery costs.

Q: Is a right of return a separate performance obligation?
A: No, it is variable consideration affecting revenue.

Q: Effect on COGS of expected returns?
A: COGS is reduced by the cost of the units expected to be returned.

@@ 3 | TOPIC | Allocating Price to Multiple Performance Obligations | Relative standalone selling price allocation for bundled contracts. | MUST
## 1. Concept Explained

A restaurant sells a combo meal at a discount: burger $8, fries $3, drink $2, combo $11. If the till has to report burger revenue, fries revenue and drink revenue, how does it split $11? It shares the discount in proportion to what each would cost alone. That is relative standalone selling price allocation.

When a contract has several distinct performance obligations, step 4 of the model requires allocating the transaction price to each in proportion to its standalone selling price (SSP). A bundle discount is therefore spread across all items rather than dumped on one. Each portion is recognised when its own obligation is satisfied, which can be at different dates.

## 2. Formulas and Rules

$$\text{Allocated}_i = TP \times \frac{SSP_i}{\sum_j SSP_j}$$

$$\text{Discount} = \sum SSP - TP$$

Variables: $TP$ = transaction price of the contract; $SSP_i$ = standalone price of obligation $i$.

Rules:

- SSP is determined at contract inception and not updated.
- Observable price when sold separately is the best evidence.
- A discount belongs to one PO only if three conditions hold (regularly sells that bundle at a discount, observable evidence, discount matches).
- Revenue for each PO follows its own timing.

```mermaid
flowchart TD
  TP["Contract price 9,900"] --> L["Laptop 7,200"]
  TP --> S["Software 1,800"]
  TP --> T["Training 900"]
  L --> R1["Revenue at delivery"]
  S --> R2["Revenue at delivery"]
  T --> R3["Revenue as sessions occur"]
```

## 3. Sample Problem

Vega Systems sells a bundle to a customer for $9,900 cash, signed 1 October. The bundle includes a laptop (SSP $8,000), a licence for software (SSP $2,000) and six months of training sessions, delivered evenly from 1 October (SSP $1,000). The laptop and software are delivered on 1 October. Year-end is 31 December.

Required: allocate the price and prepare entries at 1 October and 31 December.

## 4. Solution

Total SSP: $8{,}000 + 2{,}000 + 1{,}000 = 11{,}000$. The discount is $1{,}100$ (10%). Each item gets $9{,}900 / 11{,}000 = 0.90$ of its SSP.

| Item | SSP | Allocated |
|---|---|---|
| Laptop | 8,000 | 7,200 |
| Software | 2,000 | 1,800 |
| Training | 1,000 | 900 |
| Total | 11,000 | 9,900 |

| 1 Oct | Debit | Credit |
|---|---|---|
| Cash | 9,900 | |
| Revenue, laptop | | 7,200 |
| Revenue, software | | 1,800 |
| Contract liability, training | | 900 |

Training is delivered evenly over 6 months; by 31 December, 3 months are done: $900 \times 3/6 = 450$.

| 31 Dec | Debit | Credit |
|---|---|---|
| Contract liability | 450 | |
| Revenue, training | | 450 |

Year 1 revenue from the contract: $7{,}200 + 1{,}800 + 450 = 9{,}450$. The remaining $450$ is a current contract liability.

## 5. Pitfalls

- Allocating by cost instead of selling price. Fix: use SSP; cost is only an estimation input.
- Assigning the whole discount to the item that "feels" discounted. Fix: spread proportionally unless the three criteria are met.
- Updating SSP at year end. Fix: SSP is fixed at inception.
- Recognising all revenue on delivery of the main item. Fix: each PO is timed on its own.

## 6. Recall

Q: What is the allocation base for a multi-PO contract?
A: The relative standalone selling price of each performance obligation.

Q: Is SSP re-evaluated after inception?
A: No, it is set at contract inception.

Q: Allocate $9,900 to items with SSP 8,000 and 3,000.
A: Laptop $7,200 and the other $2,700, because each gets 9,900 / 11,000 = 0.9 of its SSP.

Q: Can one PO receive the whole bundle discount?
A: Only if specific criteria show the discount relates to that PO alone.

@@ 3 | TOPIC | Estimating Standalone Price | Methods to estimate SSP when no observable price exists, including the residual approach. | SHOULD
## 1. Concept Explained

If you want to price a new custom-made cake that the bakery has never sold alone, you would look at what rivals charge, or add a sensible profit to your ingredient and labour cost. If the bakery sells "mystery boxes" at wildly different prices, you might price the known items first and treat what remains as the mystery box. Those are the three estimation methods for standalone selling price when there is no direct observable sale.

SSP is the price at which the company would sell the item separately. The best evidence is an observable price. When there is none, ASC 606 and IFRS 15 (verify current version) require estimation that maximises observable inputs.

## 2. Formulas and Rules

| Method | How | When |
|---|---|---|
| Adjusted market assessment | Estimate what customers would pay, using competitor prices adjusted | Market data available |
| Expected cost plus margin | Forecast cost plus a suitable margin | Cost-based pricing, unique items |
| Residual approach | Transaction price minus observable SSPs of other items | Only if price is highly variable or uncertain |

$$SSP_{\text{cost-plus}} = \text{Cost} \times (1 + \text{Markup})$$

$$SSP_{\text{residual}} = TP - \sum SSP_{\text{others}}$$

Residual is only allowed when the item's price is highly variable (sold to different customers at broad range) or not yet established (new product, no price history). If the residual gives zero or a tiny amount, check reasonableness.

```mermaid
flowchart TD
  A["Observable price?"] -->|Yes| B["Use it"]
  A -->|No| C["Price highly variable or new?"]
  C -->|Yes| D["Residual approach allowed"]
  C -->|No| E["Market assessment or cost plus margin"]
```

## 3. Sample Problem

Atlas Software sells a bundle on 1 July for $80,000. It includes (A) a standard module regularly sold alone at $45,000, (B) installation services that Atlas never sells separately; expected cost is $12,000 and Atlas uses a 25% markup on cost for such services, and (C) a new analytics add-on with no sales history yet, sold to different customers at widely varying prices.

Required: estimate SSP for each item and allocate the price.

## 4. Solution

- A: observable, $45{,}000$.
- B: expected cost plus margin: $12{,}000 \times 1.25 = 15{,}000$.
- C: new and highly variable, so residual is allowed:

$$80{,}000 - 45{,}000 - 15{,}000 = 20{,}000$$

Allocation: since C's SSP is derived as the residual, the SSPs sum exactly to the price, so each item is allocated its SSP.

| Item | Method | SSP / allocation |
|---|---|---|
| A module | Observable | 45,000 |
| B installation | Cost plus 25% | 15,000 |
| C analytics | Residual | 20,000 |
| Total | | 80,000 |

Sanity check: C's residual is plausible and positive. Each item is then recognised at its own timing: A at delivery, B as installation is performed, C when access is granted.

## 5. Pitfalls

- Using the residual approach for everything. Fix: allowed only for highly variable or uncertain prices.
- Confusing markup on cost with margin on price. Fix: 25% markup is cost $\times$ 1.25; 25% margin on price is cost / 0.75.
- Using list price as SSP. Fix: use prices customers actually pay.
- Ignoring reasonableness. Fix: if residual is near zero, use another method.

## 6. Recall

Q: Name three methods to estimate SSP.
A: Adjusted market assessment, expected cost plus margin, and the residual approach.

Q: When is the residual approach allowed?
A: When the item's price is highly variable or has not yet been established.

Q: SSP using cost $12,000 and 25% markup?
A: $15,000 (12,000 x 1.25).

Q: Is list price automatically SSP?
A: No; SSP should reflect what the company actually charges.

@@ 3 | TOPIC | Percentage of Completion Method | Recognising revenue over time on long-term contracts with the cost-to-cost input method. | MUST
## 1. Concept Explained

Building a house for a client takes 18 months. A builder who waits until the keys are handed over would show no income for a year and a half, then a giant profit. That hides the real picture. Instead, like a farmer counting how much of the field has been ploughed, the builder measures progress and books a matching slice of the contract each year.

When criteria for over-time recognition are met (for example the customer controls the asset as it is built), ASC 606 requires a single method of measuring progress. The cost-to-cost input method is the most common: progress is cost incurred to date divided by total estimated cost. Revenue to date is progress times the contract price, and revenue for the period is the difference from the previous cumulative figure. Estimates are revised each period (change in estimate, catch-up). An expected total loss on the contract is recognised immediately.

## 2. Formulas and Rules

$$\text{Progress}_t = \frac{\text{Cumulative cost to date}}{\text{Total estimated cost}}$$

$$\text{Cumulative revenue}_t = \text{Progress}_t \times \text{Contract price}$$

$$\text{Revenue}_t = \text{Cumulative revenue}_t - \text{Cumulative revenue}_{t-1}$$

$$\text{Gross profit}_t = \text{Revenue}_t - \text{Cost}_t$$

| Event | Account | Debit | Credit |
|---|---|---|---|
| Costs incurred | Construction in progress (CIP) | X | |
| | Cash / payables | | X |
| Progress billings | Accounts receivable | X | |
| | Billings on construction (contra to CIP) | | X |
| Revenue | Cost of construction | cost | |
| | CIP (gross profit part) | GP | |
| | Revenue | | rev |

CIP above billings is a contract asset; billings above CIP is a contract liability. IFRS 15 uses the same logic (verify current version).

## 3. Sample Problem

Harbor Build Ltd signs a fixed-price contract for $5,000,000. Original total cost estimate is $4,000,000.

| | Year 1 | Year 2 | Year 3 |
|---|---|---|---|
| Cost incurred in the year | 1,200,000 | 1,800,000 | 1,300,000 |
| Estimated total cost at year end | 4,000,000 | 4,200,000 | 4,300,000 |

Required: revenue and gross profit each year.

## 4. Solution

Year 1: cumulative cost $1{,}200{,}000$; progress $1.2/4.0 = 30\%$. Revenue $= 0.30 \times 5{,}000{,}000 = 1{,}500{,}000$. Gross profit $= 1{,}500{,}000 - 1{,}200{,}000 = 300{,}000$.

Year 2: cumulative cost $3{,}000{,}000$; progress $3.0/4.2 = 71.43\%$. Cumulative revenue $= 3{,}571{,}429$. Year 2 revenue $= 3{,}571{,}429 - 1{,}500{,}000 = 2{,}071{,}429$. Gross profit $= 2{,}071{,}429 - 1{,}800{,}000 = 271{,}429$.

Year 3: contract complete. Revenue $= 5{,}000{,}000 - 3{,}571{,}429 = 1{,}428{,}571$. Gross profit $= 1{,}428{,}571 - 1{,}300{,}000 = 128{,}571$.

| Year | Revenue | Cost | Gross profit |
|---|---|---|---|
| 1 | 1,500,000 | 1,200,000 | 300,000 |
| 2 | 2,071,429 | 1,800,000 | 271,429 |
| 3 | 1,428,571 | 1,300,000 | 128,571 |
| Total | 5,000,000 | 4,300,000 | 700,000 |

Check: total gross profit equals $5{,}000{,}000 - 4{,}300{,}000 = 700{,}000$.

Year 1 entry:

| Year 1 | Debit | Credit |
|---|---|---|
| Construction in progress (costs) | 1,200,000 | |
| Cash | | 1,200,000 |
| Cost of construction | 1,200,000 | |
| Construction in progress (gross profit) | 300,000 | |
| Revenue | | 1,500,000 |

## 5. Pitfalls

- Applying progress to the current cost only. Fix: use cumulative cost and cumulative revenue, then subtract the prior total.
- Forgetting to revise the cost estimate. Fix: update total estimated cost each period; the effect flows into the current period.
- Missing a loss contract. Fix: if total cost exceeds price, recognise the entire expected loss at once.
- Treating billings as revenue. Fix: billings are an invoicing event; revenue follows progress.

## 6. Recall

Q: Formula for cost-to-cost progress?
A: Cumulative cost incurred to date divided by total estimated cost.

Q: How is period revenue found?
A: Progress times price gives cumulative revenue; subtract revenue recognised in earlier periods.

Q: What happens when an expected loss on the contract appears?
A: The full expected loss is recognised immediately.

Q: What is a contract asset in this setting?
A: Construction in progress exceeding progress billings.

@@ 3 | TOPIC | Consignment Sales Example | Why goods held by a consignee are still the consignor's inventory, and when revenue is recognised. | SHOULD
## 1. Concept Explained

Think of a farmer who leaves jars of honey at a village shop. The shop keeps a commission on each jar sold, but the farmer still owns every jar on the shelf. If the shop never sells any, the farmer gets them back. The shop is only a sales agent, so no sale has happened until a real customer buys.

In accounting terms, a consignment arrangement means the consignor ships goods to a consignee but keeps control. Under ASC 606 and IFRS 15 (verify current version), control has not transferred to the consignee, so the consignor does not recognise revenue on shipment and keeps the goods in its inventory (often a separate "inventory on consignment" account). Revenue is recognised when the consignee sells to the end customer. The consignee never records the goods as its own inventory.

## 2. Formulas and Rules

| Item | Consignor | Consignee |
|---|---|---|
| On shipment | Reclassify inventory to consignment inventory; add freight to cost | No entry (memo) |
| On sale to end customer | Revenue, commission expense, COGS | Cash received; owes consignor net of commission |
| Unsold goods | Remain in inventory at cost | Not on its books |

$$\text{Cost per unit} = \text{Unit cost} + \frac{\text{Freight paid by consignor}}{\text{Units shipped}}$$

$$\text{Net remittance} = \text{Sales} - \text{Commission}$$

$$\text{Commission} = \text{Sales} \times \text{Rate}$$

Key indicators of consignment: consignee has no obligation to pay until it sells; consignor can demand return or transfer to another dealer.

## 3. Sample Problem

Alpine Goods ships 400 skis to Brightmart on consignment. Cost is $30 per unit; retail price $50. Alpine pays freight of $400. Commission is 10% of sales. During the period Brightmart sells 300 units for cash and sends the net remittance to Alpine.

Required: Alpine's entries and its ending inventory.

## 4. Solution

Freight per unit: $400 / 400 = 1$, so cost per unit is $31$.

| On shipment | Debit | Credit |
|---|---|---|
| Inventory on consignment ($31 x 400 = 12,400) | 12,400 | |
| Finished goods inventory ($30 x 400) | | 12,000 |
| Cash (freight) | | 400 |

Sales: $300 \times 50 = 15{,}000$. Commission: $1{,}500$. Net remittance: $13{,}500$.

| Report of sales | Debit | Credit |
|---|---|---|
| Cash | 13,500 | |
| Commission expense | 1,500 | |
| Revenue | | 15,000 |

| Cost of sales | Debit | Credit |
|---|---|---|
| Cost of goods sold ($31 x 300) | 9,300 | |
| Inventory on consignment | | 9,300 |

Gross profit after commission: $15{,}000 - 1{,}500 - 9{,}300 = 4{,}200$.

Ending consignment inventory: $100 \times 31 = 3{,}100$, held on Alpine's balance sheet, even though it is in Brightmart's store.

## 5. Pitfalls

- Recognising revenue at shipment. Fix: wait for the consignee's sale to a third party.
- Leaving freight as an expense. Fix: add freight to inventory cost of the consigned goods.
- Counting consigned goods in the consignee's inventory. Fix: exclude them in the physical count.
- Netting commission against revenue without noting it. Fix: show gross revenue and commission expense (or net, with disclosure) consistently.

## 6. Recall

Q: Who owns consigned goods?
A: The consignor, until the consignee sells them to a customer.

Q: When does the consignor record revenue?
A: When the consignee sells to the end customer.

Q: How is freight paid by the consignor treated?
A: Added to the cost of the consigned inventory.

Q: Does the consignee report consigned goods as inventory?
A: No.
