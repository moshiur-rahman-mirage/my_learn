@@ 1 | MODULE | Phase 2 - Recording Transactions | Debits, credits, the journal, T-accounts and the trial balance | 
Phase 1 showed the finished statements. Phase 2 shows how the numbers get there. Every transaction is first written in a **journal** using debits and credits, then copied (posted) into **T-accounts** in the ledger, and finally summed on a **trial balance** that proves total debits equal total credits.

Debits and credits are the part beginners fear most, but they are only a left/right convention: debit means the left side of an account, credit the right side. Which side increases an account depends on its type, and the rules in this phase fit on a single card.

You will meet the cycle in order: journalize (FA7 to FA9), post to T-accounts (FA10), and prove with a trial balance (FA11). The same cycle is the first half of the full accounting cycle that Phase 3 completes with adjusting and closing entries.

```mermaid
flowchart LR
  A["Transaction"] --> B["Journal entry"]
  B --> C["Ledger T-accounts"]
  C --> D["Trial balance"]
  D --> E["Financial statements"]
```

@@ 3 | TOPIC | Journal Entries Explained - Beginner's Guide to Debits and Credits | The debit and credit rules and how to write a journal entry | MUST
## 1. Concept Explained

Imagine a two-column notebook where each line must be written in matching pairs: something came in on the left, something went out or was owed on the right. A **journal entry** is exactly that pair. Debit means left, credit means right. They are not "good" and "bad".

Each transaction has at least two accounts, and total debits must equal total credits. That double-entry rule is what keeps the equation A = L + E in balance automatically.

To decide which side: ask "which accounts changed, what type are they, and did each go up or down?" Then apply the rule table. An asset going up is a debit; a liability going up is a credit.

A journal entry contains a date, the debited account(s) first, the credited account(s) indented second, and a short explanation.

## 2. Formulas and Rules

$$\sum \text{Debits} = \sum \text{Credits}$$

| Account type | Increase | Decrease |
|---|---|---|
| Assets | Debit | Credit |
| Expenses | Debit | Credit |
| Drawings / Dividends | Debit | Credit |
| Liabilities | Credit | Debit |
| Equity (capital, stock) | Credit | Debit |
| Revenues | Credit | Debit |

Memory aid: **DEAD CLIC** - Dividends, Expenses, Assets increase with Debits; Capital, Liabilities, Income (revenue) increase with Credits.

Steps: (1) identify accounts; (2) classify; (3) decide increase or decrease; (4) apply the rule; (5) check Dr = Cr.

## 3. Sample Problem

Maple Repairs (a sole proprietorship) has these January transactions. Journalize each.

1. Jan 1: Owner invests 10,000 cash.
2. Jan 3: Buys equipment for 4,000 cash.
3. Jan 5: Buys supplies on account for 600.
4. Jan 10: Performs repair services on account for 2,500.
5. Jan 20: Collects 1,000 cash from customers on account.
6. Jan 31: Pays rent of 800 cash.

## 4. Solution

**Jan 1** Owner invests cash

| Account | Debit | Credit |
|---|---|---|
| Cash | 10,000 | |
| Owner's Capital | | 10,000 |

**Jan 3** Equipment bought for cash

| Account | Debit | Credit |
|---|---|---|
| Equipment | 4,000 | |
| Cash | | 4,000 |

**Jan 5** Supplies on account

| Account | Debit | Credit |
|---|---|---|
| Supplies | 600 | |
| Accounts Payable | | 600 |

**Jan 10** Services on account

| Account | Debit | Credit |
|---|---|---|
| Accounts Receivable | 2,500 | |
| Service Revenue | | 2,500 |

**Jan 20** Collection

| Account | Debit | Credit |
|---|---|---|
| Cash | 1,000 | |
| Accounts Receivable | | 1,000 |

**Jan 31** Rent paid

| Account | Debit | Credit |
|---|---|---|
| Rent Expense | 800 | |
| Cash | | 800 |

Each entry has equal debits and credits. These six entries are reused in the T-accounts topic.

## 5. Pitfalls

- Thinking debit always means increase. Fix: it depends on account type (see table).
- Crediting the wrong revenue side. Fix: revenue increases with a credit, even when cash is not received.
- Recording a collection as new revenue. Fix: the revenue was recorded at the time of service; collection moves receivable into cash.
- Writing credits first. Fix: debit accounts go first, credits indented below.

## 6. Recall

Q: What does debit mean?
A: The left side of an account; it increases assets, expenses and dividends.

Q: What rule must every journal entry satisfy?
A: Total debits equal total credits.

Q: How do you record services performed on account?
A: Debit Accounts Receivable, credit Service Revenue.

Q: What is the entry when a customer pays an earlier invoice?
A: Debit Cash, credit Accounts Receivable.

@@ 3 | TOPIC | Journal Entry Bootcamp - Get Confident with Debits & Credits | Harder entries: unearned revenue, prepaids, loans, compound entries and dividends | MUST
## 1. Concept Explained

Think of a gym "bootcamp": the exercises are the same moves you already know, just more of them and with a twist. Here the twists are cash flowing at a different time than the revenue or expense.

- **Cash received before earning it** creates a liability (Unearned Revenue), because you owe service.
- **Cash paid before using it** creates an asset (Prepaid Expense), because you hold future benefit.
- **Compound entries** have more than two lines, for example paying part cash and the rest on account.
- **Dividends** reduce retained earnings of a corporation and are never an expense.

A good habit: before writing the entry, say aloud "I get ... and I give ...", then name accounts.

## 2. Formulas and Rules

| Situation | Debit | Credit |
|---|---|---|
| Receive cash in advance | Cash | Unearned Revenue |
| Prepay an expense | Prepaid Expense | Cash |
| Borrow from bank | Cash | Notes Payable |
| Buy asset part cash, part credit | Asset | Cash and Accounts Payable |
| Pay a payable | Accounts Payable | Cash |
| Dividend paid | Dividends | Cash |
| Cash sale of services | Cash | Service Revenue |

$$\text{Asset cost} = \text{cash paid} + \text{amount owed}$$

## 3. Sample Problem

Orbit Web Studio, Inc. has these January transactions. Journalize and give the ending cash balance.

1. Jan 2: Receives 6,000 cash from a client in advance for six months of services.
2. Jan 3: Pays 2,400 cash for a 12-month insurance policy.
3. Jan 5: Borrows 15,000 from the bank on a note payable.
4. Jan 8: Buys a computer for 3,000: pays 1,000 cash and owes the rest on account.
5. Jan 12: Pays salaries of 1,800 cash.
6. Jan 15: Pays 500 toward the amount owed for the computer.
7. Jan 20: Pays a dividend of 700 cash.
8. Jan 25: Receives 900 cash for services performed today.

## 4. Solution

| # | Account | Debit | Credit |
|---|---|---|---|
| 1 | Cash | 6,000 | |
| | Unearned Revenue | | 6,000 |
| 2 | Prepaid Insurance | 2,400 | |
| | Cash | | 2,400 |
| 3 | Cash | 15,000 | |
| | Notes Payable | | 15,000 |
| 4 | Equipment | 3,000 | |
| | Cash | | 1,000 |
| | Accounts Payable | | 2,000 |
| 5 | Salaries Expense | 1,800 | |
| | Cash | | 1,800 |
| 6 | Accounts Payable | 500 | |
| | Cash | | 500 |
| 7 | Dividends | 700 | |
| | Cash | | 700 |
| 8 | Cash | 900 | |
| | Service Revenue | | 900 |

Cash: +6,000 - 2,400 + 15,000 - 1,000 - 1,800 - 500 - 700 + 900 = 15,500.

The computer's payable now is 2,000 - 500 = 1,500. Transaction 1 creates no revenue yet; revenue is recognized later through an adjusting entry (Phase 3).

## 5. Pitfalls

- Recording advance cash as revenue. Fix: use Unearned Revenue until the service is delivered.
- Expensing the whole insurance premium. Fix: record Prepaid Insurance and expense it over time.
- Splitting a compound entry into incorrect pairs. Fix: total debits must equal the sum of all credits.
- Debiting an expense for a dividend. Fix: use the Dividends account.

## 6. Recall

Q: Journal entry for cash received before the service is done?
A: Debit Cash, credit Unearned Revenue (a liability).

Q: Is a prepaid expense an asset or an expense?
A: An asset, until the benefit is used.

Q: What is a compound journal entry?
A: An entry with more than two accounts, such as part cash and part credit purchase.

Q: Which account is debited when a dividend is paid?
A: Dividends (a reduction of retained earnings).

@@ 3 | TOPIC | More Journal Entry Examples | More practice including stock issues, notes and utility bills | SHOULD
## 1. Concept Explained

Practice is how debits and credits become automatic, like touch-typing. Each new example uses the same five question steps: what accounts, which types, up or down, which side, do debits equal credits?

New patterns in this set:

- **Issuing stock**: owners put in cash and receive shares. Cash is debited, Common Stock credited.
- **Buying land with a note**: land goes up, note payable goes up, cash may also go down.
- **Billing a customer, then collecting**: two separate entries on two dates.
- **Receiving a bill to pay later**: the expense is recorded when the bill is incurred (accrual basis), crediting Accounts Payable, not when cash is paid.

## 2. Formulas and Rules

$$\text{Dr}_{total} = \text{Cr}_{total}$$

| Event | Debit | Credit |
|---|---|---|
| Issue stock for cash | Cash | Common Stock |
| Buy land, partly financed | Land | Cash, Notes Payable |
| Bill customer | Accounts Receivable | Service Revenue |
| Collect from customer | Cash | Accounts Receivable |
| Receive bill, pay later | Expense | Accounts Payable |
| Repay principal | Notes Payable | Cash |

## 3. Sample Problem

Cedar Print Shop, Inc. records these transactions in March:

1. Issues common stock for 25,000 cash.
2. Buys land for 12,000: pays 4,000 cash and signs a note for 8,000.
3. Bills a customer 3,500 for printing.
4. Collects the 3,500 from that customer.
5. Receives a utility bill of 450 to be paid next month.
6. Pays the 450 utility bill.
7. Repays 2,000 of the note principal.

Journalize and find the ending Cash and Notes Payable.

## 4. Solution

| # | Account | Debit | Credit |
|---|---|---|---|
| 1 | Cash | 25,000 | |
| | Common Stock | | 25,000 |
| 2 | Land | 12,000 | |
| | Cash | | 4,000 |
| | Notes Payable | | 8,000 |
| 3 | Accounts Receivable | 3,500 | |
| | Service Revenue | | 3,500 |
| 4 | Cash | 3,500 | |
| | Accounts Receivable | | 3,500 |
| 5 | Utilities Expense | 450 | |
| | Accounts Payable | | 450 |
| 6 | Accounts Payable | 450 | |
| | Cash | | 450 |
| 7 | Notes Payable | 2,000 | |
| | Cash | | 2,000 |

Ending Cash: 25,000 - 4,000 + 3,500 - 450 - 2,000 = 22,050.
Ending Notes Payable: 8,000 - 2,000 = 6,000.
Ending Accounts Receivable: 3,500 - 3,500 = 0.
Ending Accounts Payable: 450 - 450 = 0.

## 5. Pitfalls

- Treating the land as an expense. Fix: land is an asset and is not depreciated.
- Waiting until payment to record the utility expense. Fix: record it when the bill is incurred.
- Mixing interest with principal. Fix: repaying principal reduces the note; interest is a separate expense.
- Double-counting revenue at collection. Fix: collection is only cash versus receivable.

## 6. Recall

Q: Entry for issuing stock for cash?
A: Debit Cash, credit Common Stock.

Q: What is debited when you receive a utility bill to be paid later?
A: Utilities Expense, with a credit to Accounts Payable.

Q: Does repaying note principal affect expenses?
A: No. It debits Notes Payable and credits Cash.

Q: Is land depreciated?
A: No. Land is recorded at cost and is not depreciated.

@@ 3 | TOPIC | T-Accounts Example Problem | Posting journal entries to T-accounts and finding balances | MUST
## 1. Concept Explained

A T-account is a tiny ledger page shaped like the letter T: debits on the left, credits on the right, and the account name on top. Think of a bank statement with two columns: deposits on one side, withdrawals on the other, and a closing balance at the bottom.

**Posting** means copying each journal line into the matching T-account. A group of all T-accounts is the **ledger**. After posting, you add each side and subtract to find the **balance**, which sits on the larger side.

For asset, expense and dividend accounts the balance is normally on the debit side; liabilities, equity and revenue on the credit side.

## 2. Formulas and Rules

$$\text{Balance (debit-normal)} = \sum \text{Debits} - \sum \text{Credits}$$

$$\text{Balance (credit-normal)} = \sum \text{Credits} - \sum \text{Debits}$$

```
      Cash
 Dr (left) | Cr (right)
```

Steps: (1) list accounts; (2) post every debit to the left, every credit to the right; (3) total each side; (4) compute balance; (5) confirm total debit balances = total credit balances.

## 3. Sample Problem

Post the six Maple Repairs entries from the journal entries topic to T-accounts and find each ending balance.

Entries (Dr / Cr):
1. Cash 10,000 / Owner's Capital 10,000
2. Equipment 4,000 / Cash 4,000
3. Supplies 600 / Accounts Payable 600
4. Accounts Receivable 2,500 / Service Revenue 2,500
5. Cash 1,000 / Accounts Receivable 1,000
6. Rent Expense 800 / Cash 800

## 4. Solution

| Cash | Debit | Credit |
|---|---|---|
| Entry 1 | 10,000 | |
| Entry 2 | | 4,000 |
| Entry 5 | 1,000 | |
| Entry 6 | | 800 |
| Total | 11,000 | 4,800 |
| **Balance** | **6,200 Dr** | |

| Account | Debit side | Credit side | Balance |
|---|---|---|---|
| Accounts Receivable | 2,500 | 1,000 | 1,500 Dr |
| Supplies | 600 | | 600 Dr |
| Equipment | 4,000 | | 4,000 Dr |
| Accounts Payable | | 600 | 600 Cr |
| Owner's Capital | | 10,000 | 10,000 Cr |
| Service Revenue | | 2,500 | 2,500 Cr |
| Rent Expense | 800 | | 800 Dr |

Cash check: 11,000 - 4,800 = 6,200.

Proof: debit balances 6,200 + 1,500 + 600 + 4,000 + 800 = 13,100; credit balances 600 + 10,000 + 2,500 = 13,100. They agree.

## 5. Pitfalls

- Posting a debit on the right. Fix: debits always go left, whatever the account.
- Subtracting in the wrong direction for credit-normal accounts. Fix: use credits minus debits.
- Skipping one of the two sides of an entry. Fix: tick off each line as posted; every entry creates two or more postings.
- Believing a T-account balance is always positive. Fix: an unusual side (such as a credit-balance cash) signals an error or an overdraft.

## 6. Recall

Q: Which side of a T-account is the debit?
A: The left side.

Q: What does posting mean?
A: Copying journal entry amounts into the matching ledger accounts.

Q: How do you compute an asset's balance?
A: Total debits minus total credits.

Q: What is the ledger?
A: The complete collection of all T-accounts.

@@ 3 | TOPIC | Trial Balance Example Problem | Listing ending balances to prove debits equal credits and hunting errors | MUST
## 1. Concept Explained

A trial balance is like adding up your restaurant bill: you do not know for certain it is right, but if the left column and right column disagree you know something is wrong. It lists every account with its ending balance in a debit or credit column at a given date and checks that **total debits equal total credits**.

It is not a financial statement, but it is the working document from which statements are built. It also cannot catch every mistake: if an amount was posted to the wrong account but on the correct side, the totals still agree.

## 2. Formulas and Rules

$$\sum \text{Debit balances} = \sum \text{Credit balances}$$

Order of accounts: assets, liabilities, equity, dividends, revenues, expenses (the order of the chart of accounts).

Error clues when totals disagree by an amount $d$:

| Clue | Likely cause |
|---|---|
| $d$ is divisible by 9 | Transposed digits (for example 540 written as 450) |
| $d$ equals one balance | An account was omitted or a posting was missed |
| $d$ is twice an amount | A balance was placed in the wrong column |
| $d$ equals one entry | Only one side of an entry was posted |

Errors the trial balance does not detect: wrong account same side, wholly omitted entry, same error posted both sides.

## 3. Sample Problem

Prepare the December 31, 2026 trial balance for Harbor Cleaning Co. from these unsorted ending balances: Service Revenue 20,000; Cash 9,000; Notes Payable 8,000; Rent Expense 3,000; Accounts Receivable 4,000; Common Stock 10,000; Equipment 15,000; Salaries Expense 9,000; Accounts Payable 3,500; Dividends 1,500; Supplies 1,200; Retained Earnings 2,000; Utilities Expense 800.

Then, if the credit total had been 360 less than the debit total, what error would you suspect?

## 4. Solution

| Account | Debit | Credit |
|---|---|---|
| Cash | 9,000 | |
| Accounts Receivable | 4,000 | |
| Supplies | 1,200 | |
| Equipment | 15,000 | |
| Accounts Payable | | 3,500 |
| Notes Payable | | 8,000 |
| Common Stock | | 10,000 |
| Retained Earnings | | 2,000 |
| Dividends | 1,500 | |
| Service Revenue | | 20,000 |
| Salaries Expense | 9,000 | |
| Rent Expense | 3,000 | |
| Utilities Expense | 800 | |
| **Totals** | **43,500** | **43,500** |

Debits: 9,000 + 4,000 + 1,200 + 15,000 + 1,500 + 9,000 + 3,000 + 800 = 43,500.
Credits: 3,500 + 8,000 + 10,000 + 2,000 + 20,000 = 43,500. Balanced.

Part 2: a difference of 360 is divisible by 9 (360 / 9 = 40), so suspect a transposition of two adjacent digits. For instance, copying 2,150 as 2,510 changes the amount by 360 (the hundreds and tens digits differ by 4, and a swap of those places changes the total by 90 x 4). The clue tells you to look for swapped digits; it does not locate them, so recompute balances from the ledger and compare. If the difference equals a known balance (say Dividends), suspect an omission instead.

## 5. Pitfalls

- Assuming a balanced trial balance proves the books are correct. Fix: it only proves equal debits and credits.
- Putting a balance in the wrong column. Fix: use the normal balance of each account.
- Forgetting Retained Earnings opening balance. Fix: include it from the prior balance sheet.
- Calling it a financial statement. Fix: it is an internal check, not a report for outsiders.

## 6. Recall

Q: What does a trial balance prove?
A: That total debit balances equal total credit balances.

Q: Which error will a trial balance not detect?
A: Posting to the wrong account on the correct side, or leaving out a whole entry.

Q: What does a difference divisible by 9 suggest?
A: A transposition error in digits.

Q: What order are accounts listed in?
A: Assets, liabilities, equity, dividends, revenues, expenses.
