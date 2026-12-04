@@ 1 | MODULE | Phase 1 - Foundations | The conceptual framework and the accounting cycle that every later topic builds on | 
Intermediate accounting is a rulebook, and every rule in it is an application of a small set of ideas. This phase gives you those ideas. First comes the Conceptual Framework: the objective of financial reporting, the qualitative characteristics that make information useful, the elements (assets, liabilities, equity, revenues, expenses), and the recognition and measurement concepts behind them. When a later standard looks arbitrary, you can usually trace it back to one of these building blocks.

Then comes the accounting cycle: the repeatable sequence from analysing a transaction to closing the books. Most of the course assumes you can already journalize, post, adjust and close, so the cycle is a refresher you must be fluent in, not a new topic.

The five topics move from vocabulary (explained, drilled with terminology problems and a lightning round) to mechanics (the cycle explained, then a comprehensive problem). Frameworks cited are US GAAP (FASB Concepts Statements, mainly CON 8) with IFRS Conceptual Framework differences noted (verify current version).

@@ 3 | TOPIC | Intro to Intermediate Accounting - The Conceptual Framework Explained | Objective, qualitative characteristics, elements, recognition and measurement | MUST
## 1. Concept Explained

Think of the Conceptual Framework as the constitution of accounting. Individual standards (revenue, leases, inventory) are like laws; when a law is silent or unclear, judges go back to the constitution. The framework itself is not a rule you apply to a transaction, it is the reasoning behind all the rules.

The framework has four layers. The **objective** is to give investors, lenders and other creditors information useful for deciding whether to provide resources to the entity. The **qualitative characteristics** say what makes information useful: two fundamental ones (relevance and faithful representation) and four enhancing ones (comparability, verifiability, timeliness, understandability). The **elements** define the building blocks of the statements. The **recognition, measurement and assumptions** say when and how an item gets onto the statements.

Under US GAAP the framework is FASB Concepts Statement No. 8 (verify current version); under IFRS it is the IASB Conceptual Framework (2018). They are very close. One difference: IFRS lists prudence as part of neutrality, while US GAAP's framework does not use the word as a separate principle.

```mermaid
flowchart TD
A["Objective: decision-useful information"] --> B["Qualitative characteristics"]
B --> C["Fundamental: relevance, faithful representation"]
B --> D["Enhancing: comparability, verifiability, timeliness, understandability"]
A --> E["Elements: assets, liabilities, equity, revenues, expenses, gains, losses"]
E --> F["Recognition and measurement"]
```

## 2. Formulas and Rules

| Concept | Meaning |
|---|---|
| Relevance | Information can change a decision: predictive value, confirmatory value, and materiality |
| Faithful representation | Complete, neutral, free from error |
| Comparability | Users can see similarities and differences between entities and periods |
| Verifiability | Independent observers would reach similar conclusions |
| Timeliness | Available in time to influence decisions |
| Understandability | Clear and concise presentation |
| Cost constraint | Benefits of information must justify the cost of providing it |

Basic equation and income relationships:

$$A = L + E$$

$$\text{Net income} = \text{Revenues} + \text{Gains} - \text{Expenses} - \text{Losses}$$

Assumptions: going concern, economic entity, monetary unit, periodicity. Recognition criteria: an item meets an element definition and can be measured reliably enough to be useful. Measurement bases: historical cost, fair value, net realizable value, present value.

Definitions: an **asset** is a resource controlled from past events with expected future economic benefit; a **liability** is a present obligation to transfer resources; **equity** is the residual (assets minus liabilities).

## 3. Sample Problem

Rajshahi Tools Ltd. had pre-tax income of $2,000,000. During the audit, management found a $4,000 invoice recorded in the wrong month (both months are in the same year). Separately, a $350,000 lawsuit loss estimated as probable was omitted from the statements. Management says the lawsuit is "too uncertain to bother users". For each item, decide whether the issue is material and name the qualitative characteristic affected.

## 4. Solution

1. Size the misstatement against income: 4,000 / 2,000,000 = 0.2%. Both months fall in the same year, so annual income is unchanged. It would not change a user's decision, so it is immaterial. Relevance (through materiality) is not affected.
2. Lawsuit: 350,000 / 2,000,000 = 17.5% of pre-tax income. A reasonable investor would want to know, so it is material.
3. Omitting it fails **faithful representation** (statements are incomplete) and, because management chose silence, also neutrality. It also removes information with **predictive value**, a part of relevance.
4. Conclusion: ignore the cutoff error (cost constraint), but record the probable, estimable loss (ASC 450; IAS 37 under IFRS, verify current version).

## 5. Pitfalls

- Treating materiality as a fixed percentage. It depends on size, nature and context; a small illegal payment can be material.
- Mixing up the two fundamental characteristics with the enhancing ones. Only relevance and faithful representation are fundamental; the rest enhance.
- Saying verifiability and faithful representation are the same. Verifiability is about reaching agreement; representation is about what is depicted.
- Assuming the framework overrides a standard. Standards take precedence.

## 6. Recall

Q: What is the objective of general-purpose financial reporting?
A: To give investors, lenders and other creditors information useful for decisions about providing resources to the entity.

Q: Name the two fundamental qualitative characteristics.
A: Relevance and faithful representation.

Q: Name the four enhancing characteristics.
A: Comparability, verifiability, timeliness and understandability.

Q: What constraint limits how much information is provided?
A: The cost constraint: benefits must justify the cost.

@@ 3 | TOPIC | Conceptual Framework Terminology Problem | Matching terms such as predictive value, neutrality and materiality to scenarios | MUST
## 1. Concept Explained

A language exam is a good comparison. You do not need to write poetry, but if you cannot tell "noun" from "verb" you cannot read the grammar book. Framework terminology is the grammar of accounting: exam questions describe a situation in everyday words and ask which term applies.

The skill is mapping a short description to the exact term. "The statements let a user see how this year compares with last year" is comparability. "Two auditors counting the same inventory reach the same total" is verifiability. "Information arrives after the decision date" is a timeliness failure. The approach is to ask first whether the issue is about the information's usefulness (fundamental characteristic) or its quality enhancement, then pick the term.

This topic drills the matching skill. Learn the key phrase that each term hides behind, and you can answer these questions in seconds.

## 2. Formulas and Rules

| Key phrase in the scenario | Term |
|---|---|
| Helps users forecast future results | Predictive value (relevance) |
| Helps users check earlier expectations | Confirmatory (feedback) value (relevance) |
| Omission would change a decision | Materiality |
| Complete, neutral, error-free | Faithful representation |
| Same method each period | Consistency (aids comparability) |
| Different auditors agree | Verifiability |
| Issued promptly | Timeliness |
| Clear language | Understandability |
| Cash flows are recorded in a stable currency unit | Monetary unit assumption |
| Business separate from owner | Economic entity assumption |
| Business will continue to operate | Going concern |
| Results reported in annual or quarterly slices | Periodicity |

Elements relationship:

$$\text{Comprehensive income} = \text{Net income} + \text{Other comprehensive income}$$

## 3. Sample Problem

Match each statement from Dhanmondi Retail Ltd. to a term: (a) The firm switched from FIFO to weighted average without disclosure, so this year cannot be compared with last year. (b) The owner paid a personal vacation from the company bank account, and the bookkeeper recorded it as expense. (c) Financial statements were delivered nine months after year end. (d) A $900 office-supply error was left uncorrected in $12,000,000 of sales. (e) Management smoothed income by delaying a known write-down, so the numbers are not neutral.

## 4. Solution

- (a) Comparability, specifically a consistency failure; a change in method requires disclosure.
- (b) Economic entity assumption: the personal vacation is not a business expense. Correct it as owner drawings or a receivable.
- (c) Timeliness: information is less useful when it arrives too late.
- (d) Materiality: 900 / 12,000,000 = 0.0075% of sales, so immaterial.
- (e) Faithful representation, because neutrality is a component and bias breaks it.

Check of (d) by arithmetic: $900 / 12,000,000 = 0.000075$.

## 5. Pitfalls

- Choosing "relevance" for everything. Name the sub-term: predictive, confirmatory or materiality.
- Confusing consistency with comparability. Consistency is a tool; comparability is the goal.
- Treating going concern as a measurement rule. It is an assumption that, if broken, changes measurement (liquidation basis).
- Forgetting that economic entity applies to the owner's personal transactions too.

## 6. Recall

Q: Which characteristic does a "same method every year" policy support?
A: Comparability, through consistency.

Q: Which assumption separates owner from business?
A: The economic entity assumption.

Q: Which are the two ingredients of relevance besides materiality?
A: Predictive value and confirmatory value.

Q: Is neutrality part of relevance or faithful representation?
A: Faithful representation.

@@ 3 | TOPIC | Conceptual Framework Lightning Round | Rapid-fire true or false and element definitions | SHOULD
## 1. Concept Explained

A lightning round is like flash-card practice before a match: no long working, just quick, accurate recall. Short questions test whether you can separate close ideas, for example revenue versus gain, or expense versus loss, or comprehensive income versus net income.

The distinction usually turns on whether the item arises from the **ordinary, central operations** or from **peripheral or incidental** transactions. Revenue and expenses come from the core business; gains and losses come from the side. Another recurring distinction is who the element is measured for: equity is the owners' residual claim, so changes in equity come from owner transactions (investments and distributions) or from comprehensive income.

If you answer each question using one defining sentence from the framework, you rarely slip.

## 2. Formulas and Rules

| Element | Short definition |
|---|---|
| Asset | Present economic resource controlled |
| Liability | Present obligation to transfer a resource |
| Equity | Assets minus liabilities |
| Revenue | Inflow from ordinary activities |
| Gain | Increase in equity from peripheral transactions |
| Expense | Outflow from ordinary activities |
| Loss | Decrease in equity from peripheral transactions |
| Investment by owners | Increases equity |
| Distribution to owners | Decreases equity |

$$\Delta E = \text{Comprehensive income} + \text{Investments by owners} - \text{Distributions to owners}$$

Measurement bases: historical cost, current cost, fair value, net realizable value, present value of future cash flows. Under the IFRS framework, equity-related ideas are similar; IFRS also places revenue and gains in the single term "income" (verify current version).

## 3. Sample Problem

Answer true or false and say why: (1) Dividends declared are an expense. (2) A sale of land at a $30,000 profit by a retail clothing company produces revenue. (3) Equity at start $400,000; during the year comprehensive income $90,000, owner investments $50,000, dividends $20,000. Equity at end is $520,000. (4) A resource that the company does not control but benefits from cannot be an asset. (5) The going concern assumption means the company will never fail.

## 4. Solution

1. False. Dividends are a distribution to owners, which reduces equity but is not an expense.
2. False. Land is not the clothing company's inventory, so the profit is a gain, not revenue.
3. Compute: 400,000 + 90,000 + 50,000 - 20,000 = 520,000. **True.**
4. True. Control (the ability to direct use and benefit) is part of the asset definition.
5. False. It assumes continuation absent evidence otherwise; failure is possible, and if liquidation looks likely, a liquidation basis is used.

## 5. Pitfalls

- Treating dividends as an expense. Fix: they are an equity distribution.
- Saying all profits on asset sales are revenue. Fix: only if selling that asset is the ordinary business.
- Mixing up net income and comprehensive income. Fix: comprehensive includes OCI.
- Ignoring the control test. Leased or borrowed resources need analysis.

## 6. Recall

Q: What is a gain?
A: An increase in equity from peripheral or incidental transactions, other than revenue or owner investments.

Q: How do dividends affect equity?
A: They are a distribution to owners that reduces equity but are not an expense.

Q: Write the equity change formula.
A: Change in equity = comprehensive income + owner investments - distributions to owners.

Q: Does going concern guarantee survival?
A: No; it is an assumption that holds unless evidence says otherwise.

@@ 3 | TOPIC | The Accounting Cycle Explained | The sequence from transaction analysis to closing entries | MUST
## 1. Concept Explained

A bakery's day follows a fixed routine: collect orders, bake, record sales, count leftovers, clean up, reset the till. The accounting cycle is the same kind of routine for the books, repeated every period so that nothing is missed.

During the period the bookkeeper analyses each transaction, journalizes it and posts it to the ledger. At period end the accountant prepares an unadjusted trial balance, makes adjusting entries (accruals, deferrals, depreciation, estimates), prepares an adjusted trial balance and the financial statements, then closes the temporary accounts into retained earnings and prepares a post-closing trial balance. Many firms add optional reversing entries on day one of the next period.

Accrual accounting is the reason adjustments exist: revenue is recognized when earned and expenses when incurred, whatever the cash timing.

```mermaid
flowchart LR
A["1 Analyze"] --> B["2 Journalize"]
B --> C["3 Post"]
C --> D["4 Unadjusted TB"]
D --> E["5 Adjust"]
E --> F["6 Adjusted TB"]
F --> G["7 Statements"]
G --> H["8 Close"]
H --> I["9 Post-closing TB"]
```

## 2. Formulas and Rules

$$A = L + E$$

$$\text{Ending RE} = \text{Beginning RE} + \text{Net income} - \text{Dividends}$$

Adjusting entry patterns:

| Type | Entry | Example |
|---|---|---|
| Prepaid expense used | Dr Expense, Cr Prepaid | Rent used up |
| Unearned revenue earned | Dr Unearned revenue, Cr Revenue | Subscription earned |
| Accrued expense | Dr Expense, Cr Payable | Wages owed |
| Accrued revenue | Dr Receivable, Cr Revenue | Interest earned |
| Depreciation | Dr Depreciation expense, Cr Accumulated depreciation | Equipment |

Closing: (1) close revenues to Income Summary, (2) close expenses, (3) close Income Summary to Retained Earnings, (4) close Dividends to Retained Earnings. Only temporary accounts (revenues, expenses, dividends) are closed; permanent accounts carry forward.

## 3. Sample Problem

On 31 December, Harbor Print Co. has these unadjusted balances: Prepaid rent $12,000 (paid 1 October for 12 months), Supplies $2,000 (a count shows $800 left), Equipment $24,000 (5-year life, no salvage, bought 1 January), and unpaid wages for the last week of $1,500. Prepare the adjusting entries and say what each does to net income.

## 4. Solution

Rent: 12,000 / 12 = 1,000 per month; October-December = 3 months = 3,000. Supplies used: 2,000 - 800 = 1,200. Depreciation: 24,000 / 5 = 4,800.

| Account | Debit | Credit |
|---|---|---|
| Rent expense | 3,000 | |
| Prepaid rent | | 3,000 |
| Supplies expense | 1,200 | |
| Supplies | | 1,200 |
| Depreciation expense | 4,800 | |
| Accumulated depreciation | | 4,800 |
| Wages expense | 1,500 | |
| Wages payable | | 1,500 |

Total expense added: 3,000 + 1,200 + 4,800 + 1,500 = 10,500, so net income falls by 10,500. Assets fall by 9,000 (3,000 + 1,200 + 4,800) and liabilities rise by 1,500, which together equal the reduction in equity of 10,500.

## 5. Pitfalls

- Adjusting entries never touch Cash. If you want to credit cash, it is not an adjustment.
- Closing permanent accounts. Fix: close only revenues, expenses and dividends.
- Forgetting accrued items because no document arrived. Fix: review payroll, interest, utilities.
- Counting the full year of rent when only three months passed.

## 6. Recall

Q: Which accounts are closed at period end?
A: Temporary accounts: revenues, expenses, and dividends (or drawings).

Q: What is the purpose of adjusting entries?
A: To apply accrual accounting so revenues and expenses fall in the right period.

Q: Do adjusting entries ever involve cash?
A: No.

Q: What is the last step of the cycle?
A: The post-closing trial balance (reversing entries are optional).

@@ 3 | TOPIC | Comprehensive Accounting Cycle Problem | Full cycle for one year with statements and closing entries | MUST
## 1. Concept Explained

Running the cycle end to end is like assembling flat-pack furniture: each step is easy, but you only believe the piece will stand once all the parts are in. A comprehensive problem forces you to carry numbers from journal to ledger, trial balance, adjustments, statements and closing without losing the thread.

The check at every stage is that debits equal credits. After posting, the unadjusted trial balance must balance. After adjustments, the adjusted trial balance balances. The statements link together: net income from the income statement goes into retained earnings; the ending balance sheet must satisfy $A = L + E$. If it does not, trace the error backward through the cycle.

Work in an order: record, adjust, statements, close. Keep a T-account or spreadsheet to track balances.

## 2. Formulas and Rules

$$A = L + E$$

$$\text{NI} = \text{Revenues} - \text{Expenses}$$

$$\text{Ending RE} = \text{Beginning RE} + \text{NI} - \text{Dividends}$$

Closing entries:

| Account | Debit | Credit |
|---|---|---|
| Each revenue | amount | |
| Income summary | | total revenue |
| Income summary | total expenses | |
| Each expense | | amount |
| Income summary | net income | |
| Retained earnings | | net income |
| Retained earnings | dividends | |
| Dividends | | dividends |

## 3. Sample Problem

Harbor Print Co. began the year (1 January) and during the year: (1) issued common stock for $80,000 cash; (2) bought equipment for $24,000 cash on 1 January and supplies of $2,000 cash; (3) earned service revenue of $50,000, of which $40,000 was cash and $10,000 on account; (4) paid wages of $18,000; (5) paid $12,000 on 1 October for 12 months of rent; (6) paid dividends of $5,000. Adjustments: supplies on hand $800; depreciation on equipment over 5 years straight line; accrued wages $1,500; rent expired. Compute net income, ending cash, total assets and prepare the closing entries.

## 4. Solution

Cash: 80,000 - 24,000 - 2,000 + 40,000 - 18,000 - 12,000 - 5,000 = 59,000.

Adjustments: rent expense 3,000 (3 of 12 months), supplies expense 1,200, depreciation 4,800, wages accrued 1,500.

Expenses: wages 18,000 + 1,500 = 19,500; rent 3,000; supplies 1,200; depreciation 4,800; total 28,500. Net income = 50,000 - 28,500 = **21,500**.

| Asset | Amount |
|---|---|
| Cash | 59,000 |
| Accounts receivable | 10,000 |
| Supplies | 800 |
| Prepaid rent | 9,000 |
| Equipment, net (24,000 - 4,800) | 19,200 |
| **Total assets** | **98,000** |

Liabilities: wages payable 1,500. Equity: stock 80,000 + RE (21,500 - 5,000 = 16,500) = 96,500. Check: 1,500 + 96,500 = 98,000. Balanced.

| Closing entry | Debit | Credit |
|---|---|---|
| Service revenue | 50,000 | |
| Income summary | | 50,000 |
| Income summary | 28,500 | |
| Wages, rent, supplies, depreciation expense | | 28,500 |
| Income summary | 21,500 | |
| Retained earnings | | 21,500 |
| Retained earnings | 5,000 | |
| Dividends | | 5,000 |

## 5. Pitfalls

- Debiting expenses for the whole $12,000 rent. Fix: only the expired portion; the rest is prepaid.
- Leaving dividends out of retained earnings. Fix: close dividends directly to RE.
- Using equipment cost on the balance sheet without accumulated depreciation.
- Forgetting accrued wages because no cash moved.

## 6. Recall

Q: What does the income summary hold temporarily?
A: Closing totals of revenues and expenses before the net result moves to retained earnings.

Q: How are dividends closed?
A: Directly to retained earnings: debit Retained earnings, credit Dividends.

Q: What checks the trial balance?
A: Total debits equal total credits.

Q: What is ending retained earnings?
A: Beginning RE plus net income minus dividends.
