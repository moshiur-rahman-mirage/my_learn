@@ 1 | MODULE | Phase 3 - Adjusting and Closing | Adjusting entries, the adjusted trial balance, statements and closing entries | 
Cash does not move on the exact day a cost is used or a service is performed, so the books at period end are almost always slightly wrong. **Adjusting entries** fix this at the end of each period so that revenues and expenses land in the right period (the accrual basis and the matching idea). After that you rebuild the trial balance, produce the statements, and **close** the temporary accounts so the next period starts at zero.

This phase walks through one complete accounting cycle. FA12 and FA13 teach the five kinds of adjustments with small examples. FA14 to FA17 are a four-part comprehensive problem about the same company, Greenleaf Consulting, Inc.: (1) adjusting entries, (2) adjusted trial balance, (3) financial statements, (4) closing entries and the post-closing trial balance.

```mermaid
flowchart LR
  A["Unadjusted trial balance"] --> B["Adjusting entries"]
  B --> C["Adjusted trial balance"]
  C --> D["Financial statements"]
  D --> E["Closing entries"]
  E --> F["Post-closing trial balance"]
```

@@ 3 | TOPIC | Adjusting Journal Entries Explained | The five types of adjustments and the logic behind them | MUST
## 1. Concept Explained

Imagine you pay a gym 1,200 for a whole year on January 1. By the end of March you have used three months of it, so a quarter of the payment is "used up" even though no money moved. Adjusting entries do that bookkeeping for the business: they recognize what was used, earned or owed but not yet recorded.

Adjustments always involve **one balance sheet account and one income statement account** and never involve Cash. They fall into two families:

- **Deferrals**: cash moved first, recognition later: prepaid expenses (asset to expense) and unearned revenue (liability to revenue).
- **Accruals**: recognition first, cash later: accrued expenses (e.g. wages owed) and accrued revenues (e.g. services done but not billed).

Plus **depreciation**: spreading the cost of a long-lasting asset over its useful life.

## 2. Formulas and Rules

| Type | Adjusting entry |
|---|---|
| Prepaid expense used | Dr Expense / Cr Prepaid asset (or Supplies) |
| Unearned revenue earned | Dr Unearned Revenue / Cr Revenue |
| Accrued expense | Dr Expense / Cr Payable (Salaries, Interest) |
| Accrued revenue | Dr Receivable / Cr Revenue |
| Depreciation | Dr Depreciation Expense / Cr Accumulated Depreciation |

$$\text{Prepaid used} = \frac{\text{cost}}{\text{months}} \times \text{months elapsed}$$

$$\text{Supplies used} = \text{balance before} - \text{count on hand}$$

$$\text{Depreciation per year} = \frac{\text{Cost} - \text{Salvage}}{\text{Useful life}}$$

```mermaid
flowchart TD
  Q["Has cash moved yet?"] -->|"Yes, before"| D["Deferral"]
  Q -->|"No, after"| A["Accrual"]
  D --> D1["Prepaid expense or Unearned revenue"]
  A --> A1["Accrued expense or Accrued revenue"]
```

## 3. Sample Problem

Summit Tutors, Inc. adjusts its books on December 31, 2026:

a. A 12-month insurance policy of 2,400 was bought on October 1 and debited to Prepaid Insurance.
b. Supplies account shows 1,000; a count shows 300 on hand.
c. Equipment costing 12,000 has a 5-year life and no salvage value (acquired January 1).
d. On December 1 the company received 3,000 for three months of tutoring, credited to Unearned Revenue.
e. Employees earned 1,500 of salaries not yet paid.
f. Tutoring worth 900 has been performed but not yet billed.

Prepare the adjusting entries.

## 4. Solution

| Item | Account | Debit | Credit |
|---|---|---|---|
| a | Insurance Expense | 600 | |
| | Prepaid Insurance | | 600 |
| b | Supplies Expense | 700 | |
| | Supplies | | 700 |
| c | Depreciation Expense | 2,400 | |
| | Accumulated Depreciation | | 2,400 |
| d | Unearned Revenue | 1,000 | |
| | Tutoring Revenue | | 1,000 |
| e | Salaries Expense | 1,500 | |
| | Salaries Payable | | 1,500 |
| f | Accounts Receivable | 900 | |
| | Tutoring Revenue | | 900 |

Calculations: (a) 2,400 / 12 x 3 months = 600; (b) 1,000 - 300 = 700; (c) 12,000 / 5 = 2,400; (d) 3,000 / 3 x 1 month = 1,000.

None of the entries touches Cash.

## 5. Pitfalls

- Debiting or crediting Cash in an adjusting entry. Fix: if cash moved, it was a normal entry.
- Recording the entire prepaid cost as expense. Fix: expense only the portion used so far.
- Crediting the asset directly for depreciation. Fix: use Accumulated Depreciation (contra asset).
- Forgetting accruals because no invoice arrived. Fix: review wages, interest and unbilled work at each period end.

## 6. Recall

Q: What are the two families of adjusting entries?
A: Deferrals (cash first) and accruals (recognition first), plus depreciation.

Q: Does an adjusting entry ever include Cash?
A: No. It involves one balance sheet and one income statement account.

Q: Entry for accrued wages?
A: Debit Salaries Expense, credit Salaries Payable.

Q: Entry for depreciation?
A: Debit Depreciation Expense, credit Accumulated Depreciation.

@@ 3 | TOPIC | Adjusting Entries Practice | Practice problem with prepaids, supplies, depreciation, unearned revenue and accruals | MUST
## 1. Concept Explained

Adjusting entries get easier if you ask the same three questions each time. What did the account balance say before? What should it say now? Which income statement account takes the difference?

Think of a bucket: the unadjusted balance is the water level you were told; the correct level is what the facts say; the difference is what you must pour out (credit the asset) into an expense, or pour in (debit the liability) into revenue.

Use time-based fractions for partial periods and the **interest formula** for accrued interest.

## 2. Formulas and Rules

$$\text{Interest} = \text{Principal} \times \text{Rate} \times \frac{\text{months}}{12}$$

$$\text{Depreciation for part year} = \frac{\text{Cost} - \text{Salvage}}{\text{Life}} \times \frac{\text{months}}{12}$$

$$\text{Supplies used} = \text{Beginning} + \text{Purchases} - \text{Ending}$$

$$\text{Earned portion} = \frac{\text{amount received}}{\text{months in contract}} \times \text{months elapsed}$$

## 3. Sample Problem

Blue Wave Pool Service, Inc. adjusts on December 31, 2026:

1. Prepaid Rent: 6,000 was paid November 1 for six months.
2. Supplies: beginning supplies 400, purchased 1,100 during the year (debited to Supplies), count at year end 500.
3. Equipment (cost 18,000, salvage 3,000, life 5 years) was bought July 1; record 6 months of depreciation.
4. Unearned Revenue: 4,800 was received on September 1 for eight months of service.
5. Employees worked 3 unpaid days at 200 per day.
6. A 10,000 note payable at 6% was issued November 1; no interest has been recorded.
7. Services of 750 were performed but not billed.

Prepare the adjusting entries and the net effect on net income.

## 4. Solution

| # | Account | Debit | Credit |
|---|---|---|---|
| 1 | Rent Expense | 2,000 | |
| | Prepaid Rent | | 2,000 |
| 2 | Supplies Expense | 1,000 | |
| | Supplies | | 1,000 |
| 3 | Depreciation Expense | 1,500 | |
| | Accumulated Depreciation | | 1,500 |
| 4 | Unearned Revenue | 2,400 | |
| | Service Revenue | | 2,400 |
| 5 | Wages Expense | 600 | |
| | Wages Payable | | 600 |
| 6 | Interest Expense | 100 | |
| | Interest Payable | | 100 |
| 7 | Accounts Receivable | 750 | |
| | Service Revenue | | 750 |

Calculations: (1) 6,000 / 6 x 2 = 2,000; (2) 400 + 1,100 - 500 = 1,000; (3) (18,000 - 3,000) / 5 = 3,000 a year, x 6/12 = 1,500; (4) 4,800 / 8 = 600 a month, 4 months (Sep to Dec) = 2,400; (5) 3 x 200 = 600; (6) 10,000 x 6% x 2/12 = 100.

Net effect on net income: expenses 2,000 + 1,000 + 1,500 + 600 + 100 = 5,200; revenues 2,400 + 750 = 3,150; net income decreases by 5,200 - 3,150 = 2,050.

## 5. Pitfalls

- Counting the wrong number of months. Fix: count from the start date inclusive of the first month used until year end.
- Using the full-year depreciation for a part year. Fix: multiply by months in service / 12.
- Forgetting that supplies purchased were already debited. Fix: use beginning + purchases - ending.
- Treating accrued interest as paid. Fix: credit Interest Payable, not Cash.

## 6. Recall

Q: Formula for accrued interest?
A: Principal times annual rate times months over 12.

Q: How do you find supplies used?
A: Beginning supplies plus purchases minus ending count.

Q: Why does depreciation use salvage value?
A: Only cost minus the expected resale value is spread over the asset's life.

Q: What effect do expense adjustments have on net income?
A: They reduce net income; revenue adjustments increase it.

@@ 3 | TOPIC | Adjusting Entries - Comprehensive Problem (Part 1 of 4) | Journalizing the year-end adjustments from an unadjusted trial balance | MUST
## 1. Concept Explained

A comprehensive problem follows one company through the full cycle. It is like building a house: part 1 is the foundation (adjusting entries), part 2 the walls (adjusted trial balance), part 3 the roof (financial statements) and part 4 the cleanup (closing).

You begin with an **unadjusted trial balance** and a list of year-end facts. For each fact decide which accounts need fixing, compute the amount, and record the entry. Then scan: every adjustment should involve exactly one balance sheet and one income statement account, and none should touch cash.

## 2. Formulas and Rules

$$\text{Insurance expense} = \frac{\text{premium}}{12} \times \text{months used}$$

$$\text{Interest} = P \times r \times \frac{n}{12}$$

$$\text{Depreciation} = \frac{\text{Cost} - \text{Salvage}}{\text{Life}}$$

Checklist: prepaids, supplies, depreciation, unearned revenue, accrued wages, accrued interest, unbilled revenue.

## 3. Sample Problem

Greenleaf Consulting, Inc. has this unadjusted trial balance at December 31, 2026:

| Account | Debit | Credit |
|---|---|---|
| Cash | 30,000 | |
| Accounts Receivable | 12,000 | |
| Supplies | 3,000 | |
| Prepaid Insurance | 2,400 | |
| Equipment | 36,000 | |
| Accounts Payable | | 5,000 |
| Unearned Revenue | | 6,000 |
| Notes Payable | | 10,000 |
| Common Stock | | 20,000 |
| Retained Earnings | | 8,000 |
| Dividends | 4,000 | |
| Service Revenue | | 79,000 |
| Salaries Expense | 28,000 | |
| Rent Expense | 9,000 | |
| Utilities Expense | 3,600 | |
| **Totals** | **128,000** | **128,000** |

Facts: (a) supplies on hand 1,200; (b) the 2,400 insurance is a 12-month policy begun October 1; (c) equipment, bought January 1, has a 6-year life and no salvage; (d) Unearned Revenue is for services paid for November 1 covering six months; (e) salaries of 2,500 are unpaid; (f) the 10,000 note carries 12% interest and was issued December 1; (g) services of 1,500 were performed but not billed.

Journalize the adjusting entries.

## 4. Solution

| Item | Account | Debit | Credit |
|---|---|---|---|
| a | Supplies Expense | 1,800 | |
| | Supplies | | 1,800 |
| b | Insurance Expense | 600 | |
| | Prepaid Insurance | | 600 |
| c | Depreciation Expense | 6,000 | |
| | Accumulated Depreciation | | 6,000 |
| d | Unearned Revenue | 2,000 | |
| | Service Revenue | | 2,000 |
| e | Salaries Expense | 2,500 | |
| | Salaries Payable | | 2,500 |
| f | Interest Expense | 100 | |
| | Interest Payable | | 100 |
| g | Accounts Receivable | 1,500 | |
| | Service Revenue | | 1,500 |

Calculations: (a) 3,000 - 1,200 = 1,800; (b) 2,400 / 12 x 3 = 600; (c) 36,000 / 6 = 6,000; (d) 6,000 / 6 x 2 = 2,000; (f) 10,000 x 12% x 1/12 = 100.

Total debits and credits of the adjustments each equal 14,500 (1,800 + 600 + 6,000 + 2,000 + 2,500 + 100 + 1,500).

## 5. Pitfalls

- Using the January date for the insurance. Fix: the policy began October 1, so only three months are used.
- Forgetting Accumulated Depreciation is new. Fix: create it; it was not on the unadjusted trial balance.
- Adjusting an account that already is correct. Fix: read each fact, compare with the balance given.
- Not checking totals. Fix: debits equal credits across all adjusting entries.

## 6. Recall

Q: Which accounts appear in every adjusting entry?
A: One balance sheet account and one income statement account, never cash.

Q: Insurance 2,400 for 12 months, 3 months used: expense?
A: 600.

Q: Interest on 10,000 at 12% for one month?
A: 100.

Q: What is the first document in a comprehensive adjusting problem?
A: The unadjusted trial balance.

@@ 3 | TOPIC | Adjusted Trial Balance - Comprehensive Problem (Part 2 of 4) | Combining unadjusted balances with adjustments to prove the books again | MUST
## 1. Concept Explained

After adjustments are journalized and posted, you list every account again. This second list is the **adjusted trial balance**, and it contains the final numbers for the statements. Picture a recipe: the unadjusted trial balance is the dough, the adjustments are the final seasoning, and the adjusted trial balance is the dish.

A worksheet layout makes the mechanics clear: unadjusted columns, adjustment columns, adjusted columns. For each account: adjusted balance = unadjusted +/- adjustments on the account's normal side.

## 2. Formulas and Rules

$$\text{Adjusted balance (debit-normal)} = \text{Unadjusted} + \text{Dr adj} - \text{Cr adj}$$

$$\text{Adjusted balance (credit-normal)} = \text{Unadjusted} + \text{Cr adj} - \text{Dr adj}$$

New accounts created by adjustments (Accumulated Depreciation, Salaries Payable, Interest Payable and the new expense accounts) are added to the list.

## 3. Sample Problem

Using the unadjusted trial balance and the seven adjusting entries for Greenleaf Consulting, Inc. from Part 1 (supplies expense 1,800, insurance expense 600, depreciation 6,000, unearned revenue earned 2,000, salaries accrued 2,500, interest accrued 100, unbilled revenue 1,500), prepare the adjusted trial balance at December 31, 2026.

## 4. Solution

| Account | Unadjusted | Adjustments | Adjusted Dr | Adjusted Cr |
|---|---|---|---|---|
| Cash | 30,000 | | 30,000 | |
| Accounts Receivable | 12,000 | +1,500 | 13,500 | |
| Supplies | 3,000 | -1,800 | 1,200 | |
| Prepaid Insurance | 2,400 | -600 | 1,800 | |
| Equipment | 36,000 | | 36,000 | |
| Accumulated Depreciation | 0 | +6,000 | | 6,000 |
| Accounts Payable | 5,000 | | | 5,000 |
| Salaries Payable | 0 | +2,500 | | 2,500 |
| Interest Payable | 0 | +100 | | 100 |
| Unearned Revenue | 6,000 | -2,000 | | 4,000 |
| Notes Payable | 10,000 | | | 10,000 |
| Common Stock | 20,000 | | | 20,000 |
| Retained Earnings | 8,000 | | | 8,000 |
| Dividends | 4,000 | | 4,000 | |
| Service Revenue | 79,000 | +3,500 | | 82,500 |
| Salaries Expense | 28,000 | +2,500 | 30,500 | |
| Rent Expense | 9,000 | | 9,000 | |
| Utilities Expense | 3,600 | | 3,600 | |
| Supplies Expense | 0 | +1,800 | 1,800 | |
| Insurance Expense | 0 | +600 | 600 | |
| Depreciation Expense | 0 | +6,000 | 6,000 | |
| Interest Expense | 0 | +100 | 100 | |
| **Totals** | | | **138,100** | **138,100** |

Check: debits 30,000 + 13,500 + 1,200 + 1,800 + 36,000 + 4,000 + 30,500 + 9,000 + 3,600 + 1,800 + 600 + 6,000 + 100 = 138,100. Credits 6,000 + 5,000 + 2,500 + 100 + 4,000 + 10,000 + 20,000 + 8,000 + 82,500 = 138,100.

Service revenue rises by 2,000 + 1,500 = 3,500, from 79,000 to 82,500.

## 5. Pitfalls

- Adding an adjustment to the wrong side. Fix: use the normal-balance formula for each account.
- Omitting new accounts. Fix: scan the adjusting entries and list each new account.
- Carrying forward the unadjusted total. Fix: totals must change (128,000 to 138,100 here).
- Assuming equality proves accuracy. Fix: it only shows debits equal credits.

## 6. Recall

Q: What is the adjusted trial balance used for?
A: As the source for preparing financial statements after adjustments.

Q: How do you adjust a credit-normal account for a credit adjustment?
A: Add the credit adjustment to the unadjusted balance.

Q: Which accounts are new after adjusting?
A: Accumulated Depreciation, payables for accrued items and new expense accounts.

Q: Total debits and credits in this problem?
A: 138,100 each.

@@ 3 | TOPIC | Preparing Financial Statements - Comprehensive Problem (Part 3 of 4) | Building the income statement, retained earnings statement and balance sheet from the adjusted trial balance | MUST
## 1. Concept Explained

Part 3 is the payoff: you convert the adjusted trial balance into the three statements in the right order. Think of a relay race. The income statement runs first and hands net income to the statement of retained earnings, which passes ending retained earnings to the balance sheet.

Revenue and expense accounts go to the income statement; the retained earnings statement uses the opening balance, net income and dividends; everything else goes to the balance sheet. A good check is that the balance sheet balances.

## 2. Formulas and Rules

$$NI = \text{Revenue} - \text{Expenses}$$

$$RE_{end} = RE_{begin} + NI - \text{Dividends}$$

$$\text{Total Assets} = \text{Liabilities} + \text{Common Stock} + RE_{end}$$

Accumulated Depreciation is subtracted from Equipment to give net book value.

## 3. Sample Problem

From the adjusted trial balance of Greenleaf Consulting, Inc. (December 31, 2026; see Part 2), prepare the income statement, statement of retained earnings and balance sheet.

Key balances: Cash 30,000; Accounts Receivable 13,500; Supplies 1,200; Prepaid Insurance 1,800; Equipment 36,000; Accumulated Depreciation 6,000; Accounts Payable 5,000; Salaries Payable 2,500; Interest Payable 100; Unearned Revenue 4,000; Notes Payable 10,000; Common Stock 20,000; Retained Earnings (January 1) 8,000; Dividends 4,000; Service Revenue 82,500; Salaries 30,500; Rent 9,000; Utilities 3,600; Supplies Expense 1,800; Insurance Expense 600; Depreciation 6,000; Interest 100.

## 4. Solution

**Income Statement, Year Ended December 31, 2026**

| Item | Amount |
|---|---|
| Service revenue | 82,500 |
| Salaries expense | 30,500 |
| Rent expense | 9,000 |
| Depreciation expense | 6,000 |
| Utilities expense | 3,600 |
| Supplies expense | 1,800 |
| Insurance expense | 600 |
| Interest expense | 100 |
| Total expenses | 51,600 |
| **Net income** | **30,900** |

**Statement of Retained Earnings, Year Ended December 31, 2026**

| Item | Amount |
|---|---|
| Retained earnings, January 1 | 8,000 |
| Add: Net income | 30,900 |
| Less: Dividends | (4,000) |
| **Retained earnings, December 31** | **34,900** |

**Balance Sheet, December 31, 2026**

| Assets | Amount |
|---|---|
| Cash | 30,000 |
| Accounts receivable | 13,500 |
| Supplies | 1,200 |
| Prepaid insurance | 1,800 |
| Equipment | 36,000 |
| Less: accumulated depreciation | (6,000) |
| **Total assets** | **76,500** |

| Liabilities and equity | Amount |
|---|---|
| Accounts payable | 5,000 |
| Salaries payable | 2,500 |
| Interest payable | 100 |
| Unearned revenue | 4,000 |
| Notes payable | 10,000 |
| Total liabilities | 21,600 |
| Common stock | 20,000 |
| Retained earnings | 34,900 |
| Total equity | 54,900 |
| **Total liabilities and equity** | **76,500** |

Checks: expenses 30,500 + 9,000 + 6,000 + 3,600 + 1,800 + 600 + 100 = 51,600; 82,500 - 51,600 = 30,900; 8,000 + 30,900 - 4,000 = 34,900; assets 30,000 + 13,500 + 1,200 + 1,800 + 30,000 = 76,500; 21,600 + 54,900 = 76,500.

## 5. Pitfalls

- Using the unadjusted Retained Earnings figure on the balance sheet. Fix: use ending retained earnings from the statement.
- Preparing the balance sheet before net income is known. Fix: follow income statement, retained earnings, balance sheet order.
- Including Dividends on the income statement. Fix: it goes on the retained earnings statement.
- Forgetting the contra-asset. Fix: subtract Accumulated Depreciation from Equipment.

## 6. Recall

Q: In what order are the statements prepared?
A: Income statement, retained earnings statement, balance sheet.

Q: Greenleaf's net income?
A: 30,900.

Q: How does Accumulated Depreciation appear?
A: As a deduction from Equipment on the balance sheet.

Q: Greenleaf's ending retained earnings?
A: 34,900 (8,000 + 30,900 - 4,000).

@@ 3 | TOPIC | Closing Entries - Comprehensive Problem (Part 4 of 4) | Closing revenues, expenses and dividends to retained earnings and the post-closing trial balance | MUST
## 1. Concept Explained

At the end of a season a sports league resets the scoreboard to zero but keeps the final standings on record. Closing entries do the same: revenue, expense and dividend accounts are **temporary**; they track one period only, so we move their balances into **Retained Earnings** (a permanent account) and reset them to zero.

The four closing entries use a temporary account called **Income Summary**: (1) close revenues, (2) close expenses, (3) close Income Summary to Retained Earnings, (4) close Dividends to Retained Earnings. Afterwards a **post-closing trial balance** lists only permanent accounts.

## 2. Formulas and Rules

$$\text{Income Summary balance after steps 1 and 2} = \text{Revenue} - \text{Expenses} = NI$$

$$RE_{end} = RE_{begin} + NI - \text{Dividends}$$

| Step | Debit | Credit |
|---|---|---|
| 1 Close revenues | Revenue accounts | Income Summary |
| 2 Close expenses | Income Summary | Each expense account |
| 3 Close Income Summary | Income Summary | Retained Earnings (profit) |
| 4 Close dividends | Retained Earnings | Dividends |

If there is a net loss, step 3 is a debit to Retained Earnings and credit to Income Summary.

## 3. Sample Problem

Greenleaf Consulting, Inc. has the adjusted balances from Part 2: Service Revenue 82,500 (credit); Salaries Expense 30,500; Rent 9,000; Depreciation 6,000; Utilities 3,600; Supplies Expense 1,800; Insurance Expense 600; Interest Expense 100 (all debits); Dividends 4,000; Retained Earnings 8,000.

Prepare the closing entries and the post-closing trial balance.

## 4. Solution

| Step | Account | Debit | Credit |
|---|---|---|---|
| 1 | Service Revenue | 82,500 | |
| | Income Summary | | 82,500 |
| 2 | Income Summary | 51,600 | |
| | Salaries Expense | | 30,500 |
| | Rent Expense | | 9,000 |
| | Depreciation Expense | | 6,000 |
| | Utilities Expense | | 3,600 |
| | Supplies Expense | | 1,800 |
| | Insurance Expense | | 600 |
| | Interest Expense | | 100 |
| 3 | Income Summary | 30,900 | |
| | Retained Earnings | | 30,900 |
| 4 | Retained Earnings | 4,000 | |
| | Dividends | | 4,000 |

Income Summary: credit 82,500, debit 51,600 leaves 30,900 credit, which is net income, closed in step 3. Retained earnings: 8,000 + 30,900 - 4,000 = 34,900.

**Post-closing trial balance, December 31, 2026**

| Account | Debit | Credit |
|---|---|---|
| Cash | 30,000 | |
| Accounts Receivable | 13,500 | |
| Supplies | 1,200 | |
| Prepaid Insurance | 1,800 | |
| Equipment | 36,000 | |
| Accumulated Depreciation | | 6,000 |
| Accounts Payable | | 5,000 |
| Salaries Payable | | 2,500 |
| Interest Payable | | 100 |
| Unearned Revenue | | 4,000 |
| Notes Payable | | 10,000 |
| Common Stock | | 20,000 |
| Retained Earnings | | 34,900 |
| **Totals** | **82,500** | **82,500** |

Debits: 30,000 + 13,500 + 1,200 + 1,800 + 36,000 = 82,500. Credits: 6,000 + 5,000 + 2,500 + 100 + 4,000 + 10,000 + 20,000 + 34,900 = 82,500. No revenue, expense or dividend accounts remain.

## 5. Pitfalls

- Closing Dividends through Income Summary. Fix: Dividends close directly to Retained Earnings; they are not an expense.
- Closing permanent accounts such as Cash. Fix: only revenue, expense, dividend and Income Summary accounts are closed.
- Wrong direction on a net loss. Fix: debit Retained Earnings, credit Income Summary.
- Leaving temporary accounts on the post-closing trial balance. Fix: it should contain only balance sheet accounts.

## 6. Recall

Q: Which accounts are closed at year end?
A: Revenues, expenses, Dividends (or Drawings) and Income Summary.

Q: What are the four closing entries?
A: Close revenues, close expenses, close Income Summary to Retained Earnings, close Dividends to Retained Earnings.

Q: What does the post-closing trial balance contain?
A: Only permanent (balance sheet) accounts, all at their ending balances.

Q: Where does net income end up after closing?
A: In Retained Earnings.
