@@ 1 | MODULE | Phase 3 - Financial Statements | Income statement, balance sheet, AOCI and the statement of cash flows | 
The financial statements are the product of the whole accounting system, and intermediate accounting is largely about getting each line of them right. This phase shows how the statements are laid out and how they connect: the income statement reports performance for a period, the balance sheet reports resources and claims at a date, accumulated other comprehensive income (AOCI) holds gains and losses that skip the income statement for now, and the statement of cash flows explains the change in cash.

You will practise the two income statement formats (single-step and multi-step), discontinued operations with their tax-effected presentation, the classification of assets and liabilities into current and non-current, and the indirect method of cash flows, which reconciles net income to operating cash. Keep a mental picture of the links: net income feeds retained earnings, other comprehensive income feeds AOCI, and the cash flow statement explains the movement in the cash line of the balance sheet.

Presentation rules come from ASC 205, 220, 210 and 230 under US GAAP and from IAS 1, IAS 7 (and IFRS 18 from 2027) under IFRS (verify current version). Differences are noted where they matter.

@@ 3 | TOPIC | The Income Statement Explained | Purpose, components, quality of earnings and comprehensive income | MUST
## 1. Concept Explained

An income statement is a film of the company's performance over a stretch of time, whereas the balance sheet is a photograph at one instant. It answers one question: did the business earn more than it spent between two dates?

It lists revenues and gains, subtracts expenses and losses, and shows net income, which is then divided by the weighted average number of shares to give earnings per share (EPS). Items are grouped so users can separate the **recurring, core** results from the **unusual** ones: continuing operations, discontinued operations, and other comprehensive income (OCI) shown in a separate statement or after net income.

Users care about the "quality of earnings": income that comes from core operations and is likely to repeat is worth more than income from a one-off sale of land. Presentation therefore matters as much as the total.

```mermaid
flowchart TD
A["Revenues and gains"] --> B["Less expenses and losses"]
B --> C["Income from continuing operations before tax"]
C --> D["Less income tax"]
D --> E["Plus or minus discontinued operations, net of tax"]
E --> F["Net income"]
F --> G["Plus OCI = Comprehensive income"]
```

## 2. Formulas and Rules

$$\text{Net income} = \text{Revenues} + \text{Gains} - \text{Expenses} - \text{Losses}$$

$$\text{Comprehensive income} = \text{Net income} + \text{OCI}$$

$$\text{EPS} = \frac{\text{Net income} - \text{Preferred dividends}}{\text{Weighted average common shares}}$$

| Item | Where it appears |
|---|---|
| Sales, cost of goods sold, operating expenses | Operating section |
| Interest income, gains, losses on sale of assets | Other income and expense (US GAAP); IFRS has no "extraordinary" category either |
| Income tax expense | After pre-tax income |
| Discontinued operations | Below continuing operations, net of tax |
| Unrealized gain on debt securities at FVOCI | OCI, not net income |
| Extraordinary items | Eliminated under US GAAP (ASU 2015-01); prohibited under IFRS |

## 3. Sample Problem

Rupsha Goods Inc. reports: net sales $900,000; cost of goods sold $540,000; operating expenses $210,000; interest income $6,000; gain on sale of equipment $14,000; interest expense $20,000; lawsuit loss $10,000; tax rate 30%; 50,000 shares outstanding all year. OCI for the year: unrealized gain on debt securities $8,000, foreign currency translation loss $3,000, pension adjustment loss $2,000 (all after tax). Compute net income, EPS and comprehensive income.

## 4. Solution

Gross profit: 900,000 - 540,000 = 360,000.
Operating income: 360,000 - 210,000 = 150,000.
Other items: +6,000 + 14,000 - 20,000 - 10,000 = -10,000.
Income before tax: 150,000 - 10,000 = 140,000.
Tax: 140,000 x 30% = 42,000. **Net income = 98,000.**
EPS: 98,000 / 50,000 = **$1.96**.
OCI: 8,000 - 3,000 - 2,000 = 3,000. **Comprehensive income = 98,000 + 3,000 = 101,000.**

Closing entry to retained earnings (net income only):

| Account | Debit | Credit |
|---|---|---|
| Income summary | 98,000 | |
| Retained earnings | | 98,000 |

The OCI of 3,000 is closed to AOCI, not to retained earnings.

## 5. Pitfalls

- Putting OCI items in net income. Fix: they go through OCI into AOCI.
- Showing a lawsuit loss in operating expenses and sale gain in revenue; classify by nature and company policy.
- Calling unusual items "extraordinary". Fix: that category no longer exists.
- Computing EPS with ending, not weighted average, shares.

## 6. Recall

Q: What does an income statement measure?
A: Performance over a period: revenues and gains less expenses and losses.

Q: How is comprehensive income calculated?
A: Net income plus other comprehensive income.

Q: Where do discontinued operations appear?
A: Below income from continuing operations, net of tax.

Q: Which share count is used in EPS?
A: The weighted average number of common shares outstanding.

@@ 3 | TOPIC | Single-Step Income Statement | One subtotal: total revenues less total expenses | SHOULD
## 1. Concept Explained

A single-step statement is like a household budget on one page: add up everything that came in, add up everything that went out, subtract once. It does not separate operating from non-operating results, so it is simple, but it hides the core profit margin.

Its virtues are simplicity and no arbitrary classification: each item is shown in one of two groups, revenues and gains, or expenses and losses. Smaller or service-oriented firms use it; gross profit is not shown.

Both formats must lead to the same net income. The choice affects only the presentation, not the total.

## 2. Formulas and Rules

$$\text{Income before tax} = \text{Total revenues and gains} - \text{Total expenses and losses}$$

$$\text{Net income} = \text{Income before tax} - \text{Income tax}$$

Layout:

| Section | Content |
|---|---|
| Revenues and gains | Net sales, interest income, gains |
| Expenses and losses | COGS, selling, administrative, interest, losses |
| Income before tax | Single subtotal |
| Income tax, net income, EPS | Bottom of the statement |

Net sales = sales - returns and allowances - sales discounts.

## 3. Sample Problem

Prepare a single-step income statement for Rupsha Goods Inc. using: sales $910,000; sales returns $10,000; interest income $6,000; gain on sale of equipment $14,000; cost of goods sold $540,000; selling expenses $120,000; administrative expenses $90,000; interest expense $20,000; lawsuit loss $10,000; tax 30%; 50,000 shares.

## 4. Solution

Net sales = 910,000 - 10,000 = 900,000.

| Rupsha Goods Inc. - Income statement | Amount |
|---|---|
| Net sales | 900,000 |
| Interest income | 6,000 |
| Gain on sale of equipment | 14,000 |
| **Total revenues and gains** | **920,000** |
| Cost of goods sold | 540,000 |
| Selling expenses | 120,000 |
| Administrative expenses | 90,000 |
| Interest expense | 20,000 |
| Lawsuit loss | 10,000 |
| **Total expenses and losses** | **780,000** |
| Income before income tax | 140,000 |
| Income tax (30%) | 42,000 |
| **Net income** | **98,000** |
| EPS (98,000 / 50,000) | $1.96 |

Check of totals: 540,000 + 120,000 + 90,000 + 20,000 + 10,000 = 780,000, and 920,000 - 780,000 = 140,000.

## 5. Pitfalls

- Listing sales without deducting returns. Fix: net them first.
- Adding tax into expenses before the pre-tax subtotal. Fix: show tax after.
- Believing single-step changes net income. It does not.
- Omitting EPS for a public company, where it is required.

## 6. Recall

Q: What characterizes a single-step statement?
A: Total revenues and gains less total expenses and losses in one step.

Q: Does it show gross profit?
A: No.

Q: Do single-step and multi-step give different net income?
A: No, only different presentation.

Q: How is net sales computed?
A: Sales minus returns, allowances and discounts.

@@ 3 | TOPIC | Multi-Step Income Statement | Gross profit, operating income and non-operating items | MUST
## 1. Concept Explained

A multi-step statement works like a waterfall in which water falls through several pools, each pool measuring something different. The first pool is gross profit (what the goods earned over their cost), the second is operating income (after running the business), the third is income before tax (after non-operating items), and the last is net income.

By showing the intermediate subtotals, readers can compute margins, compare operating performance across years and separate core performance from incidental gains and losses. This is why most merchandisers and manufacturers use it.

Non-operating items such as interest, investment gains and sale-of-equipment gains sit below operating income. IFRS allows more flexibility on whether to show a separate "operating profit" line, and IFRS 18 introduces defined subtotals from 2027 (verify current version).

## 2. Formulas and Rules

$$\text{Gross profit} = \text{Net sales} - \text{COGS}$$

$$\text{Operating income} = \text{Gross profit} - \text{Operating expenses}$$

$$\text{Pre-tax income} = \text{Operating income} \pm \text{Other income and expenses}$$

$$\text{Gross margin} = \frac{\text{Gross profit}}{\text{Net sales}}$$

```mermaid
flowchart TD
A["Net sales"] --> B["Gross profit"]
B --> C["Operating income"]
C --> D["Income before tax"]
D --> E["Net income"]
```

## 3. Sample Problem

Using the Rupsha Goods Inc. data (sales $910,000, returns $10,000, COGS $540,000, selling expenses $120,000, administrative $90,000, interest income $6,000, gain on equipment $14,000, interest expense $20,000, lawsuit loss $10,000, tax 30%, 50,000 shares), prepare a multi-step income statement and compute the gross margin and operating margin.

## 4. Solution

| Rupsha Goods Inc. - Income statement | Amount |
|---|---|
| Sales | 910,000 |
| Less sales returns | (10,000) |
| **Net sales** | **900,000** |
| Cost of goods sold | (540,000) |
| **Gross profit** | **360,000** |
| Selling expenses | (120,000) |
| Administrative expenses | (90,000) |
| **Operating income** | **150,000** |
| Interest income | 6,000 |
| Gain on sale of equipment | 14,000 |
| Interest expense | (20,000) |
| Lawsuit loss | (10,000) |
| Net other items | (10,000) |
| **Income before tax** | **140,000** |
| Income tax (30%) | (42,000) |
| **Net income** | **98,000** |
| EPS | $1.96 |

Gross margin = 360,000 / 900,000 = 40.0%. Operating margin = 150,000 / 900,000 = 16.7%. Net income equals the single-step result of 98,000, confirming the formats differ only in layout.

## 5. Pitfalls

- Putting interest expense above operating income. Fix: financing costs are non-operating for a non-financial firm.
- Subtracting returns twice or not at all.
- Calculating margin on gross sales instead of net sales.
- Treating a one-off gain as operating, which overstates the recurring profit.

## 6. Recall

Q: What is gross profit?
A: Net sales minus cost of goods sold.

Q: Where are interest and investment gains placed in a multi-step statement?
A: In the other income and expenses section, below operating income.

Q: What is the benefit of a multi-step format?
A: It shows subtotals so users can analyse margins and core performance.

Q: How do you compute operating margin?
A: Operating income divided by net sales.

@@ 3 | TOPIC | Income Statement with Discontinued Operations Practice Problem | Presenting a disposed component net of tax | MUST
## 1. Concept Explained

If a restaurant chain closes its entire catering arm, investors want to know what the chain earns without it, because the catering results will not repeat. Discontinued operations presentation separates the closed business so continuing results remain a fair guide to the future.

A disposal qualifies when it is a component (or group of components) that represents a **strategic shift** with a major effect on operations and has been disposed of or classified as held for sale (ASC 205-20; IFRS 5 uses "major line of business" as the test; verify current version). The results of the component from operations, plus any gain or loss on disposal (or on write-down to fair value less costs to sell), are shown below continuing operations, each net of income tax. EPS is disclosed for both continuing and discontinued results.

## 2. Formulas and Rules

$$\text{Net-of-tax amount} = \text{Pre-tax amount} \times (1 - t)$$

$$\text{Net income} = \text{Income from continuing operations} + \text{Discontinued operations, net of tax}$$

| Piece | Presentation |
|---|---|
| Operating loss of component | Included in discontinued line, net of tax |
| Loss (gain) on disposal or write-down | Included, net of tax |
| Prior periods | Recast to show the component as discontinued |
| Held-for-sale assets | Presented separately on the balance sheet, not depreciated |

## 3. Sample Problem

Ganges Foods Ltd. has income from continuing operations before tax of $400,000. During the year it decided to dispose of its beverage division, a strategic shift. The division had an operating loss of $80,000 before tax, and its sale produced a loss of $30,000 before tax. The tax rate is 25% for all items; 50,000 shares outstanding. Present the lower part of the income statement and EPS.

## 4. Solution

Continuing: tax 400,000 x 25% = 100,000, so income from continuing operations = 300,000.

Discontinued, pre-tax: 80,000 + 30,000 = 110,000 loss. Tax benefit 110,000 x 25% = 27,500. Net loss = 110,000 - 27,500 = 82,500.

| Item | Amount |
|---|---|
| Income from continuing operations before tax | 400,000 |
| Income tax expense | (100,000) |
| **Income from continuing operations** | **300,000** |
| Loss from operations of discontinued division (net of tax benefit 20,000) | (60,000) |
| Loss on disposal (net of tax benefit 7,500) | (22,500) |
| **Discontinued operations, net of tax** | **(82,500)** |
| **Net income** | **217,500** |

Per share: continuing 300,000 / 50,000 = $6.00; discontinued (82,500) / 50,000 = $(1.65); net $4.35.

Entry for tax benefit effect is embedded in income tax accounts; if the loss on disposal is recognized: Dr Loss on disposal 30,000, Cr Division assets 30,000.

## 5. Pitfalls

- Presenting discontinued losses before tax. Fix: use net-of-tax amounts, with tax disclosed.
- Treating an ordinary closure of one store as discontinued; it fails the strategic-shift test.
- Not recasting prior-year statements.
- Putting the discontinued line above continuing operations.

## 6. Recall

Q: How are discontinued operations presented?
A: Separately, below continuing operations, net of tax.

Q: What does a component need to qualify under US GAAP?
A: A disposal representing a strategic shift with a major effect on operations.

Q: What two items go into the discontinued line?
A: The component's operating results and the gain or loss on disposal.

Q: Do prior periods change?
A: Yes, they are recast.

@@ 3 | TOPIC | The Balance Sheet and AOCI Explained | Elements, classification and accumulated other comprehensive income | MUST
## 1. Concept Explained

The balance sheet is a photograph of the company on one day. On the left of the frame stand the resources, on the right the people who funded them: creditors (liabilities) and owners (equity). The two sides must match because every resource was funded by someone.

Equity has several pieces: contributed capital (common stock, additional paid-in capital), retained earnings (profits kept), treasury stock (shares bought back) and **accumulated other comprehensive income (AOCI)**. AOCI is the running total of other comprehensive income: gains and losses that bypass the income statement for now because they are unrealized or tied to remeasurements.

Think of AOCI as a "pending" tray. Typical items are unrealized gains and losses on debt securities classified as available for sale (FVOCI under IFRS), foreign currency translation adjustments, certain pension adjustments and cash flow hedge effects. When realized, they are reclassified to net income (recycled), for most items.

Under IFRS the revaluation surplus for PPE also sits in equity; under US GAAP revaluation is not allowed (verify current version).

## 2. Formulas and Rules

$$A = L + E$$

$$\text{Ending AOCI} = \text{Beginning AOCI} + \text{OCI for the year}$$

$$E = \text{Common stock} + \text{APIC} + \text{RE} + \text{AOCI} - \text{Treasury stock}$$

| Component | Typical items |
|---|---|
| Contributed capital | Common stock, preferred stock, APIC |
| Retained earnings | Cumulative net income less dividends |
| AOCI | Unrealized AFS debt gains, translation adjustments, pension items |
| Treasury stock | Contra-equity at cost |

## 3. Sample Problem

Brahmaputra Textile Ltd. ended the year with: common stock $200,000; additional paid-in capital $150,000; retained earnings $310,000; treasury stock at cost $20,000; AOCI beginning balance $15,000. During the year, OCI items were: unrealized gain on debt securities $8,000, foreign currency translation loss $3,000 and pension adjustment loss $2,000 (all net of tax). Net income was $98,000. Compute ending AOCI, total equity and comprehensive income. Retained earnings above is the ending balance. Total liabilities are $420,000; find total assets.

## 4. Solution

OCI for the year = 8,000 - 3,000 - 2,000 = 3,000. Ending AOCI = 15,000 + 3,000 = **18,000**.

Equity = 200,000 + 150,000 + 310,000 + 18,000 - 20,000 = **658,000**.

Comprehensive income = 98,000 + 3,000 = **101,000**.

Total assets = liabilities + equity = 420,000 + 658,000 = **1,078,000**.

Entry to record the unrealized gain (before tax effects assumed zero in this simplified case):

| Account | Debit | Credit |
|---|---|---|
| Debt securities (fair value adjustment) | 8,000 | |
| Unrealized gain - OCI | | 8,000 |

Unrealized gain - OCI is closed into AOCI, a component of equity, not into retained earnings.

## 5. Pitfalls

- Adding AOCI into retained earnings. Fix: report it as a separate equity component.
- Treating treasury stock as an asset. Fix: it is contra-equity.
- Forgetting the tax effect on OCI items; present net of tax.
- Believing AOCI never reaches income: reclassification adjustments recycle realized amounts.

## 6. Recall

Q: What is AOCI?
A: The cumulative total of other comprehensive income items, shown as a separate component of equity.

Q: Name three typical AOCI items.
A: Unrealized gains and losses on available-for-sale debt securities, foreign currency translation adjustments and pension adjustments.

Q: How is treasury stock presented?
A: As a deduction (contra-equity) at cost.

Q: How does ending AOCI relate to beginning AOCI?
A: Ending AOCI = beginning AOCI + OCI for the year.

@@ 3 | TOPIC | The Classified Balance Sheet (Practice Problem) | Current versus non-current, ordering, and ratios | MUST
## 1. Concept Explained

A classified balance sheet is like a well-organised pantry: staples you will use this week on the front shelf, long-life items at the back. Grouping assets and liabilities by timing lets users judge liquidity (can the firm pay its near-term bills?) and solvency (can it survive in the long run?).

**Current** assets are cash and items expected to be converted to cash, sold or consumed within one year or the operating cycle, whichever is longer. Current liabilities are due within the same horizon. Everything else is non-current. Under US GAAP, assets are usually listed in order of liquidity; IFRS (IAS 1) allows either order and many IFRS filers list non-current first (verify current version).

The current portion of long-term debt is moved into current liabilities. Allowances are deducted from receivables to show net realizable value.

## 2. Formulas and Rules

$$\text{Working capital} = \text{Current assets} - \text{Current liabilities}$$

$$\text{Current ratio} = \frac{\text{Current assets}}{\text{Current liabilities}}$$

$$A = L + E$$

| Classification | Items |
|---|---|
| Current assets | Cash, short-term investments, net receivables, inventory, prepaids |
| Investments | Long-term investments |
| PPE | Land, buildings, equipment less accumulated depreciation |
| Intangibles | Patents, goodwill |
| Current liabilities | Accounts payable, accrued liabilities, unearned revenue, current portion of long-term debt |
| Long-term liabilities | Notes and bonds payable (non-current part), deferred taxes |

## 3. Sample Problem

Meghdoot Trading Co. has: cash $45,000; accounts receivable $80,000 with allowance $5,000; inventory $120,000; prepaid expenses $10,000; short-term investments $20,000; long-term investments $60,000; land $100,000; building $400,000 with accumulated depreciation $150,000; equipment $200,000 with accumulated depreciation $80,000; patents $40,000; goodwill $30,000; accounts payable $55,000; accrued liabilities $15,000; unearned revenue $20,000; notes payable $250,000 of which $30,000 is due within a year; deferred tax liability $30,000; common stock $300,000; retained earnings $200,000. Prepare the classified balance sheet and compute working capital and the current ratio.

## 4. Solution

Current assets: 45,000 + (80,000 - 5,000) + 120,000 + 10,000 + 20,000 = **270,000**.

PPE (net): 100,000 + (400,000 - 150,000) + (200,000 - 80,000) = 100,000 + 250,000 + 120,000 = **470,000**.

Intangibles: 40,000 + 30,000 = **70,000**. Long-term investments: **60,000**.

Total assets = 270,000 + 60,000 + 470,000 + 70,000 = **870,000**.

Current liabilities: 55,000 + 15,000 + 20,000 + 30,000 = **120,000**.

Long-term liabilities: (250,000 - 30,000) + 30,000 = **250,000**. Total liabilities = **370,000**.

Equity: 300,000 + 200,000 = **500,000**. Liabilities plus equity = 870,000, which equals total assets.

Working capital = 270,000 - 120,000 = **150,000**. Current ratio = 270,000 / 120,000 = **2.25**.

Reclassification entry for the current portion at year end (presentation):

| Account | Debit | Credit |
|---|---|---|
| Notes payable (long-term) | 30,000 | |
| Current portion of notes payable | | 30,000 |

## 5. Pitfalls

- Leaving the whole note in long-term liabilities. Fix: separate the part due within a year.
- Showing receivables at gross. Fix: net of the allowance.
- Treating land as depreciable.
- Classifying inventory as non-current because it is slow-moving; it is still current if within the operating cycle.

## 6. Recall

Q: What is a current asset?
A: One expected to be converted to cash, sold or consumed within one year or the operating cycle, whichever is longer.

Q: How do you compute working capital?
A: Current assets minus current liabilities.

Q: What happens to the current portion of long-term debt?
A: It is reported in current liabilities.

Q: Is land depreciated?
A: No.

@@ 3 | TOPIC | Statement of Cash Flows (Indirect Method) | Reconciling net income to operating cash flow | MUST
## 1. Concept Explained

Net income and cash rarely agree, just as your salary slip and your bank balance rarely agree: some expenses are non-cash (depreciation), some sales were made on credit, and some bills are still unpaid. The statement of cash flows explains how the cash balance moved during the period by classifying flows into operating, investing and financing activities.

The **indirect method** starts with net income and adjusts it in two steps: add back non-cash expenses and remove gains and losses that belong to investing or financing, then adjust for changes in working capital accounts. The direct method lists cash receipts and payments; US GAAP permits either but encourages direct and requires a reconciliation, while IFRS also allows both. Most companies use indirect.

```mermaid
flowchart LR
A["Net income"] --> B["Add non-cash expenses"]
B --> C["Remove gains and add losses"]
C --> D["Working capital changes"]
D --> E["Cash from operations"]
```

## 2. Formulas and Rules

$$\text{CFO} = NI + \text{Depreciation} + \text{Losses} - \text{Gains} - \Delta\text{Noncash current assets} + \Delta\text{Current liabilities}$$

$$\Delta\text{Cash} = CFO + CFI + CFF$$

| Change | Effect on CFO |
|---|---|
| Increase in receivable or inventory | Subtract |
| Decrease in receivable or inventory | Add |
| Increase in payable or accrued liability | Add |
| Decrease in payable | Subtract |
| Depreciation and amortization | Add |
| Loss on sale of assets | Add |
| Gain on sale of assets | Subtract |

Interest paid and received are operating under US GAAP; IFRS allows operating or financing for interest paid (verify current version). Dividends paid are financing.

## 3. Sample Problem

Surma Engineering Ltd. reports net income of $98,000, depreciation $25,000 and a loss on sale of equipment $5,000. Accounts receivable rose by $12,000; inventory fell by $8,000; accounts payable rose by $6,000; taxes payable fell by $3,000. Investing: purchased equipment $60,000 and sold old equipment for $15,000 cash. Financing: issued bonds $40,000, paid dividends $30,000 and repaid notes $20,000. Beginning cash was $50,000. Prepare the statement and find ending cash.

## 4. Solution

Operating: 98,000 + 25,000 + 5,000 - 12,000 + 8,000 + 6,000 - 3,000 = **127,000**.

Investing: -60,000 + 15,000 = **(45,000)**.

Financing: 40,000 - 30,000 - 20,000 = **(10,000)**.

Net change in cash: 127,000 - 45,000 - 10,000 = **72,000**. Ending cash = 50,000 + 72,000 = **122,000**.

| Surma Engineering Ltd. - Cash flows | Amount |
|---|---|
| Net income | 98,000 |
| Depreciation | 25,000 |
| Loss on sale of equipment | 5,000 |
| Increase in accounts receivable | (12,000) |
| Decrease in inventory | 8,000 |
| Increase in accounts payable | 6,000 |
| Decrease in taxes payable | (3,000) |
| **Net cash from operating activities** | **127,000** |
| Purchase of equipment | (60,000) |
| Proceeds from sale of equipment | 15,000 |
| **Net cash from investing activities** | **(45,000)** |
| Issue of bonds | 40,000 |
| Dividends paid | (30,000) |
| Repayment of notes | (20,000) |
| **Net cash from financing activities** | **(10,000)** |
| **Net increase in cash** | **72,000** |

The ending balance of 122,000 must equal the cash line on the balance sheet.

## 5. Pitfalls

- Adding an increase in receivables. Fix: it means sales not yet collected, so subtract.
- Including the sale proceeds in operating cash. Fix: the full proceeds go to investing; only the loss is added back in operating.
- Treating dividends paid as operating (US GAAP: financing).
- Forgetting non-cash investing and financing items (such as equipment bought with a note) disclosure.

## 6. Recall

Q: What are the three sections of the cash flow statement?
A: Operating, investing and financing activities.

Q: In the indirect method, what is added back for a loss on sale of equipment?
A: The loss, because it is a non-cash item whose cash effect belongs in investing.

Q: What does an increase in accounts receivable do to operating cash flow?
A: It reduces it.

Q: Where do dividends paid appear under US GAAP?
A: Financing activities.
