@@ 1 | MODULE | Phase 4 - Bank Reconciliation and Receivables | Match your books to the bank, and learn how to measure and write off customers who do not pay | 
Cash is the easiest asset to count and the easiest to get wrong. This phase starts with the bank reconciliation, the routine check that your own cash records agree with what the bank says you have. Differences usually come from timing (a cheque still travelling through the mail) or from items one side has not yet recorded (a bank fee, a bounced cheque), and occasionally from plain errors.

The second half is about accounts receivable, the money customers owe you after you sold on credit. A business that sells on credit must accept that some customers will never pay. Under the allowance method, you estimate that loss in the same period as the sale (matching principle), using either a percentage of sales or an aging schedule, and later write off specific accounts against the allowance.

Work through the six topics in order. The bank reconciliation gives you the habit of reconciling two views of one number. The receivables topics give you the habit of estimating before you know. Both ideas return in every later phase.

@@ 3 | TOPIC | What Is a Bank Reconciliation? | Why the bank balance and book balance differ and how to reconcile them | MUST
## 1. Concept Explained

Imagine you keep a diary of every dollar you spend, and your bank also keeps its own diary of your account. At month end you compare the two diaries. They rarely match, not because someone is lying, but because each diary learns about events at a different time. The bank reconciliation is the page where you explain every difference until both diaries end on the same number.

Your company's own record of cash is the **book balance** (the Cash account in your general ledger). The bank's record is the **bank statement balance**. A bank reconciliation is a short report, prepared by the company, that adjusts both balances to the true cash balance, called the **adjusted (correct) balance**.

Why they differ:
- **Timing differences on the bank side**: a *deposit in transit* (you deposited it, the bank has not yet counted it) and *outstanding checks* (you wrote and recorded them, the bank has not yet paid them). These need no journal entry, because your books are already right.
- **Items the bank knows but you do not yet**: service charges, interest earned, a customer's check that bounced (NSF, non-sufficient funds), notes collected by the bank for you. These need journal entries on your books.
- **Errors**: either side can make one, such as transposing digits. A bank error is fixed by contacting the bank. A book error is fixed with a journal entry.

The goal is control: reconciliation catches theft, mistakes, and forgotten fees. Good practice is that the person who reconciles does not also handle cash receipts.

## 2. Formulas and Rules

$$\text{Adjusted bank balance} = \text{Bank balance} + \text{Deposits in transit} - \text{Outstanding checks} \pm \text{Bank errors}$$

$$\text{Adjusted book balance} = \text{Book balance} + \text{Interest, collections} - \text{Bank fees, NSF checks} \pm \text{Book errors}$$

The two adjusted balances must be equal. That equal figure is the cash amount on the balance sheet.

| Item | Bank side | Book side | Journal entry needed? |
|---|---|---|---|
| Deposit in transit | add | - | No |
| Outstanding check | subtract | - | No |
| Bank service fee | - | subtract | Yes |
| NSF (bounced) customer check | - | subtract | Yes |
| Interest earned | - | add | Yes |
| Note collected by bank | - | add | Yes |
| Bank error | fix by +/- | - | No |
| Book error | - | fix by +/- | Yes |

```mermaid
flowchart LR
A["Bank statement balance"] --> B["+ Deposits in transit"]
B --> C["- Outstanding checks"]
C --> D["Adjusted balance"]
E["Book balance"] --> F["+ interest, collections"]
F --> G["- fees, NSF checks"]
G --> D
```

Rule of thumb: only the **book side** items get journal entries, because only the book side is "our" record.

## 3. Sample Problem

On June 30, Ridge Hardware's bank statement shows a balance of $8,200. Its Cash account shows $8,000. Checks totaling $1,300 are outstanding. A deposit of $900 made on June 30 does not appear on the statement. The bank charged a $50 service fee and returned a customer's $150 check marked NSF; neither is in the company's books. Prepare the reconciliation and the journal entries.

## 4. Solution

Bank side:

| Line | Amount |
|---|---|
| Balance per bank | 8,200 |
| Add: deposit in transit | 900 |
| Less: outstanding checks | (1,300) |
| **Adjusted bank balance** | **7,800** |

Book side:

| Line | Amount |
|---|---|
| Balance per books | 8,000 |
| Less: service fee | (50) |
| Less: NSF check | (150) |
| **Adjusted book balance** | **7,800** |

Both sides equal $7,800, so the reconciliation is complete. Entries (book-side items only):

| Account | Debit | Credit |
|---|---|---|
| Bank Service Charge Expense | 50 | |
| Cash | | 50 |

| Account | Debit | Credit |
|---|---|---|
| Accounts Receivable | 150 | |
| Cash | | 150 |

The NSF check debits Accounts Receivable because the customer still owes us. After the entries, Cash is $7,800.

## 5. Pitfalls

- **Journalizing deposits in transit or outstanding checks.** They are already in your books. Fix: no entry; they are just timing.
- **Adding NSF checks to the book side.** A bounced check reduces cash. Fix: subtract it and debit Accounts Receivable.
- **Reconciling bank to book directly.** Fix: bring *both* to the adjusted balance, as the figures must meet in the middle.
- **Ignoring bank errors on the book side.** Fix: bank errors adjust the bank balance; call the bank.

## 6. Recall

Q: What is a deposit in transit?
A: A deposit recorded in your books but not yet shown on the bank statement; add it to the bank balance.

Q: Which side needs journal entries after reconciliation?
A: The book side only: fees, NSF checks, interest, collections and book errors.

Q: How do you treat an NSF check?
A: Subtract it from the book balance and debit Accounts Receivable, since the customer still owes the money.

Q: What must be true at the end of a reconciliation?
A: The adjusted bank balance equals the adjusted book balance.

@@ 3 | TOPIC | Bank Reconciliation Example | A full reconciliation with outstanding checks, errors, collections and journal entries | MUST
## 1. Concept Explained

Think of a reconciliation as balancing two scales. One scale is the bank's, one is yours. You are allowed to put extra weights on each scale, but only weights you can name and prove. When both scales read the same, you are done.

This topic walks through a fuller example than the basic version, with every typical item present: a deposit in transit, outstanding checks, a bank error, a note collected by the bank, interest, a bank fee, an NSF check, and a book error. The method does not change: list items under the correct side, compute each adjusted balance, compare, then journalize the book side.

A useful working order:
1. Start from the two unadjusted balances.
2. Go through the bank statement and your cash book line by line, ticking matches.
3. Unticked items on your books are usually deposits in transit or outstanding checks.
4. Unticked items on the statement are usually fees, interest, collections or NSF checks.
5. Compare amounts of ticked items; a difference is an error. Decide whose error.

A bank error appears on the bank side (we cannot fix their books). A book error appears on the book side (we fix our books with a journal entry).

## 2. Formulas and Rules

$$\text{Adj. bank} = B + DIT - OC \pm E_{bank}$$

$$\text{Adj. book} = K + C + I - F - N \pm E_{book}$$

Where $B$ = bank statement balance, $DIT$ = deposits in transit, $OC$ = outstanding checks, $E_{bank}$ = bank errors, $K$ = book balance, $C$ = note and interest collected for us, $I$ = interest earned, $F$ = fees, $N$ = NSF checks, $E_{book}$ = book errors.

Journal patterns:

| Event | Debit | Credit |
|---|---|---|
| Note collected by bank | Cash | Notes Receivable |
| Interest earned | Cash | Interest Revenue |
| Bank fee | Bank Service Charge Expense | Cash |
| NSF check | Accounts Receivable | Cash |
| Check recorded too low (we wrote $540, booked $450) | Accounts Payable or the expense | Cash (for the $90 gap) |

## 3. Sample Problem

Birch Supplies, November 30. Bank statement balance: $15,600. Cash account: $15,960.
- Deposit in transit: $2,400.
- Outstanding checks: #101 for $700 and #104 for $1,150.
- The bank wrongly deducted $300 for a check written by another customer.
- The bank collected a $1,000 note receivable for Birch and credited it; interest earned on the account was $20.
- Bank service fee: $40.
- A customer's check for $400 was returned NSF.
- Birch wrote check #102 for $540 for supplies, but recorded it as $450 in its books.

Prepare the reconciliation and journal entries.

## 4. Solution

**Bank side**

| Line | Amount |
|---|---|
| Balance per bank | 15,600 |
| Add: deposit in transit | 2,400 |
| Add: bank error | 300 |
| Less: outstanding checks (700 + 1,150 = 1,850) | (1,850) |
| **Adjusted bank balance** | **16,450** |

**Book side**

| Line | Amount |
|---|---|
| Balance per books | 15,960 |
| Add: note collected | 1,000 |
| Add: interest earned | 20 |
| Less: bank fee | (40) |
| Less: NSF check | (400) |
| Less: check recording error (540 - 450) | (90) |
| **Adjusted book balance** | **16,450** |

The two match at $16,450. Journal entries:

| Account | Debit | Credit |
|---|---|---|
| Cash | 1,000 | |
| Notes Receivable | | 1,000 |

| Account | Debit | Credit |
|---|---|---|
| Cash | 20 | |
| Interest Revenue | | 20 |

| Account | Debit | Credit |
|---|---|---|
| Bank Service Charge Expense | 40 | |
| Cash | | 40 |

| Account | Debit | Credit |
|---|---|---|
| Accounts Receivable | 400 | |
| Cash | | 400 |

| Account | Debit | Credit |
|---|---|---|
| Supplies (or Supplies Expense) | 90 | |
| Cash | | 90 |

No entry for the deposit in transit, outstanding checks or the bank error. Call the bank about the $300.

## 5. Pitfalls

- **Placing the $300 bank error on the book side.** Fix: bank mistakes adjust the bank balance.
- **Wrong direction on a recording error.** If you booked less than you paid, cash is overstated, so subtract. Fix: ask "was my cash too high or too low?"
- **Forgetting the matching debit.** Each book entry needs both sides, such as Notes Receivable when a note is collected.
- **Counting a check twice** when it appears both as outstanding and in the statement. Fix: tick every match.

## 6. Recall

Q: Where does a bank error go in the reconciliation?
A: On the bank side, as an addition or subtraction to the statement balance.

Q: What is the entry when the bank collects a note for you?
A: Debit Cash, credit Notes Receivable (and Interest Revenue for any interest).

Q: You wrote a check for $540 but booked $450. What do you do?
A: Subtract $90 from the book balance and journalize it, because cash was overstated.

Q: Do outstanding checks need a journal entry?
A: No. They are already recorded in your books.

@@ 3 | TOPIC | Introduction to Accounts Receivable | What receivables are, how they are recorded, and why net realizable value matters | MUST
## 1. Concept Explained

When you buy lunch with a card, the shop is paid almost immediately. But when a furniture wholesaler delivers 50 chairs to a hotel, the hotel will not pay today; it says "invoice us, we pay in 30 days". The wholesaler now holds a promise to be paid, like an IOU in a drawer. That promise is **Accounts Receivable** (AR), a current asset.

AR arises when you sell goods or services on credit. Revenue is recognised at the sale (accrual accounting), even though cash arrives later. Many businesses keep a **subsidiary ledger**, with one account per customer, while the general ledger holds one control account, Accounts Receivable, whose balance equals the total of all customer accounts.

Not every customer pays. So the balance sheet does not show AR at face value; it shows **net realizable value (NRV)**: the amount you actually expect to collect. The gap is held in a contra asset called **Allowance for Doubtful Accounts** (also called allowance for credit losses; US GAAP uses an expected credit loss approach under ASC 326, verify current version).

Other receivables exist, such as notes receivable (a written promise, often with interest) and non-trade receivables (employee loans). "Accounts" receivable usually means trade customers.

## 2. Formulas and Rules

$$\text{AR (ending)} = \text{AR (beginning)} + \text{Credit sales} - \text{Returns and allowances} - \text{Collections} - \text{Write-offs}$$

$$\text{Net realizable value} = \text{Accounts receivable} - \text{Allowance for doubtful accounts}$$

| Event | Debit | Credit |
|---|---|---|
| Sale on account | Accounts Receivable | Sales Revenue |
| Customer returns goods | Sales Returns and Allowances | Accounts Receivable |
| Customer pays | Cash | Accounts Receivable |

```mermaid
flowchart LR
A["Sale on credit"] --> B["AR rises"]
B --> C{"Customer pays?"}
C -- Yes --> D["Cash rises, AR falls"]
C -- No --> E["Estimate loss in Allowance"]
```

Receivables are normally current assets, listed after cash and short-term investments, ordered by liquidity.

## 3. Sample Problem

Lakeside Furniture starts March with no receivables. During March it sells $5,000 on account to Hotel Alba and $3,200 on account to Cafe Brio. Alba returns $400 of damaged goods. Alba then pays $4,600. At month end, management estimates 2% of receivables will not be collected. Find the March 31 AR by customer, the allowance, and net realizable value, and record the entries (ignore cost of goods sold).

## 4. Solution

Entries:

| Account | Debit | Credit |
|---|---|---|
| Accounts Receivable (Alba 5,000; Brio 3,200) | 8,200 | |
| Sales Revenue | | 8,200 |

| Account | Debit | Credit |
|---|---|---|
| Sales Returns and Allowances | 400 | |
| Accounts Receivable (Alba) | | 400 |

| Account | Debit | Credit |
|---|---|---|
| Cash | 4,600 | |
| Accounts Receivable (Alba) | | 4,600 |

Customer balances: Alba = 5,000 - 400 - 4,600 = 0. Brio = 3,200. Control account = 8,200 - 400 - 4,600 = $3,200.

Allowance = 2% x 3,200 = $64. Adjusting entry:

| Account | Debit | Credit |
|---|---|---|
| Bad Debt Expense | 64 | |
| Allowance for Doubtful Accounts | | 64 |

Net realizable value = 3,200 - 64 = **$3,136**. The balance sheet shows AR $3,200 less allowance $64, net $3,136.

## 5. Pitfalls

- **Crediting Sales when a customer pays.** The sale was already recorded. Fix: credit Accounts Receivable.
- **Reporting AR at face value.** Fix: subtract the allowance.
- **Forgetting the subsidiary ledger must equal the control account.** Fix: reconcile them monthly.
- **Treating returns as an expense.** Fix: use the contra revenue account Sales Returns and Allowances.

## 6. Recall

Q: What is accounts receivable?
A: Money owed to a company by customers for goods or services sold on credit; a current asset.

Q: What is net realizable value of receivables?
A: AR minus the allowance for doubtful accounts, the amount expected to be collected.

Q: What entry records a customer payment?
A: Debit Cash, credit Accounts Receivable.

Q: What is a subsidiary ledger?
A: A detailed set of customer accounts whose total equals the AR control account.

@@ 3 | TOPIC | Percentage of Sales Method - Estimating Bad Debts | Estimating bad debt expense as a percentage of credit sales (income statement approach) | MUST
## 1. Concept Explained

A bakery that sells wedding cakes on credit knows from experience that about 1 in 70 customers disappears without paying. It would not wait for a customer to vanish before admitting the cost. It prices that loss in the same month as the sales. That is the **matching principle**: expenses are recorded in the period of the revenue they helped earn.

The **percentage of sales method** (also called the income statement method) estimates **bad debt expense** directly: take credit sales for the period and multiply by a historical loss rate. It focuses on getting the *expense* right. Whatever balance the Allowance account already has is ignored when computing the expense; it simply grows by the new amount.

The method is simple and gives good matching on the income statement. Its weakness is that the balance sheet allowance may end up too high or low, because it never looks at the receivables actually outstanding. That is why many companies use the aging method (next topic) or a mix.

The percentage comes from history: last years' write-offs divided by last years' credit sales, adjusted for current conditions (economy, new customers, credit policy). Only credit sales count; cash sales cannot go bad.

## 2. Formulas and Rules

$$\text{Bad debt expense} = \text{Net credit sales} \times \text{Loss rate}$$

$$\text{Ending allowance} = \text{Beginning allowance} \pm \text{Write-offs and recoveries} + \text{Bad debt expense}$$

Adjusting entry:

| Account | Debit | Credit |
|---|---|---|
| Bad Debt Expense | estimate | |
| Allowance for Doubtful Accounts | | estimate |

| Feature | Percentage of sales | Percentage of receivables / aging |
|---|---|---|
| Focus | Income statement | Balance sheet |
| Computes | Expense | Required ending allowance |
| Existing allowance balance | Ignored | Used to find the entry |

## 3. Sample Problem

Summit Electronics had credit sales of $400,000 and cash sales of $90,000 this year. History shows 1.5% of credit sales are never collected. Before adjustment, the Allowance for Doubtful Accounts has a credit balance of $800. Accounts Receivable is $60,000. Record the adjusting entry, find the ending allowance and the net realizable value. Then say what the entry would be if the allowance had a $800 debit balance instead.

## 4. Solution

Bad debt expense = 400,000 x 1.5% = **$6,000**. Cash sales are excluded.

| Account | Debit | Credit |
|---|---|---|
| Bad Debt Expense | 6,000 | |
| Allowance for Doubtful Accounts | | 6,000 |

Ending allowance = 800 + 6,000 = **$6,800** (credit).

Net realizable value = 60,000 - 6,800 = **$53,200**.

If the allowance had started with an $800 *debit* balance (write-offs exceeded the old estimate), the entry is still $6,000, because this method ignores the existing balance. The ending allowance would then be 6,000 - 800 = $5,200 credit.

Income statement shows Bad Debt Expense $6,000. Balance sheet shows AR $60,000 less allowance $6,800.

Quick check with the formula: $400,000 \times 0.015 = 6{,}000$.

## 5. Pitfalls

- **Subtracting the existing allowance from the expense.** That is the aging method. Fix: here, expense = sales x rate, full stop.
- **Using total sales.** Fix: use credit sales only.
- **Debiting the Allowance account in the adjusting entry.** Fix: debit Bad Debt Expense, credit Allowance.
- **Expecting the allowance to equal the percentage.** Fix: the percentage gives the expense; the allowance balance is cumulative.

## 6. Recall

Q: What does the percentage of sales method estimate?
A: Bad debt expense, as a percentage of net credit sales.

Q: Does the existing allowance balance change the expense under this method?
A: No. It only changes the ending allowance balance.

Q: Why is the loss recorded in the same period as the sale?
A: Matching principle: the expense belongs with the revenue it helped earn.

Q: Which sales are used in the calculation?
A: Credit sales only; cash sales carry no collection risk.

@@ 3 | TOPIC | Aging of Accounts Receivable - Estimating Uncollectibles | Estimating the required allowance by age of receivables (balance sheet approach) | MUST
## 1. Concept Explained

Think of milk in a fridge. Milk bought yesterday is probably fine; milk two weeks old is a risk; milk two months old goes in the bin. Receivables behave the same way: the older an invoice, the lower the chance it gets paid.

The **aging method** sorts every customer balance into age buckets (days since the invoice date or since due date), assigns a higher uncollectible percentage to older buckets, and adds up the result. That total is the **required ending balance** of the Allowance for Doubtful Accounts. The adjusting entry then tops the allowance up (or down) to that target.

This is the balance sheet approach: it focuses on getting the *allowance* right, so AR is shown at a realistic net realizable value. The expense becomes the plug.

An **aging schedule** is the table that does this. The percentages come from history, for instance 1% for current invoices, rising to 50% for invoices over 90 days.

A related simpler approach is a single percentage of total receivables. Aging is more accurate because it recognises that age matters. US GAAP now uses expected credit losses (ASC 326, verify current version), and aging schedules are a common practical tool for it.

## 2. Formulas and Rules

$$\text{Required allowance} = \sum_i \left(\text{Balance}_i \times \text{Rate}_i\right)$$

$$\text{Bad debt expense} = \text{Required allowance} - \text{Existing credit balance}$$

If the existing balance is a **debit**, add it: expense = required + debit balance.

| Existing allowance | Expense calculation |
|---|---|
| Credit balance | Required - credit balance |
| Debit balance | Required + debit balance |
| Zero | Required |

The entry is always Debit Bad Debt Expense, Credit Allowance for Doubtful Accounts.

## 3. Sample Problem

Orchard Wholesale has Accounts Receivable of $100,000 at year end, aged as shown. The allowance has a credit balance of $1,500 before adjustment.

| Age | Balance | Uncollectible % |
|---|---|---|
| Current | 60,000 | 1% |
| 1-30 days past due | 20,000 | 5% |
| 31-60 days | 10,000 | 15% |
| 61-90 days | 6,000 | 30% |
| Over 90 days | 4,000 | 50% |

Compute the required allowance, the adjusting entry, and net realizable value. Also state the expense if the allowance had a $700 debit balance.

## 4. Solution

| Age | Balance | Rate | Estimate |
|---|---|---|---|
| Current | 60,000 | 1% | 600 |
| 1-30 | 20,000 | 5% | 1,000 |
| 31-60 | 10,000 | 15% | 1,500 |
| 61-90 | 6,000 | 30% | 1,800 |
| Over 90 | 4,000 | 50% | 2,000 |
| **Total** | **100,000** | | **6,900** |

Required allowance = **$6,900**. Existing credit balance $1,500, so expense = 6,900 - 1,500 = **$5,400**.

| Account | Debit | Credit |
|---|---|---|
| Bad Debt Expense | 5,400 | |
| Allowance for Doubtful Accounts | | 5,400 |

After the entry, the allowance is 1,500 + 5,400 = $6,900. Net realizable value = 100,000 - 6,900 = **$93,100**.

If the allowance had started with a $700 debit balance: expense = 6,900 + 700 = **$7,600**, so the credit of 7,600 turns -700 into +6,900.

```mermaid
flowchart TD
A["Age each customer invoice"] --> B["Apply rate per bucket"]
B --> C["Sum = required allowance"]
C --> D["Expense = required minus existing balance"]
```

## 5. Pitfalls

- **Booking the required allowance as the expense.** Fix: subtract the existing credit balance.
- **Subtracting a debit balance** instead of adding it. Fix: a debit balance means the allowance is in the hole; add it.
- **Applying one rate to every bucket.** Fix: use the schedule's graded rates.
- **Dating from the wrong point.** Fix: be consistent, either by invoice date or due date.

## 6. Recall

Q: What does the aging method produce directly?
A: The required ending balance of the Allowance for Doubtful Accounts.

Q: How do you find bad debt expense under aging?
A: Required allowance minus the existing credit balance (plus a debit balance).

Q: Why are older receivables given higher percentages?
A: The longer an invoice is unpaid, the less likely it is to be collected.

Q: Is aging an income statement or balance sheet approach?
A: Balance sheet approach.

@@ 3 | TOPIC | Writing Off Bad Debts - Allowance Method Example | Writing off a specific customer account, recoveries, and the direct write-off contrast | MUST
## 1. Concept Explained

Picture a school that sets aside a "lost textbooks" fund at the start of the year, based on how many go missing every year. When a particular book is lost, the school does not hit the budget again; it just removes the book from the shelf list and draws on the fund. The cost was already accepted when the fund was set up.

That is the **allowance method**. The estimate (bad debt expense) was booked earlier by an adjusting entry. When a specific customer is finally judged uncollectible, the company **writes off** that account: it removes the receivable and uses up some of the allowance. Because the cost was already recorded, a write-off has **no effect on net income** and **no effect on net realizable value**.

If the customer later pays, you **reinstate** the account (reverse the write-off) and then record the cash receipt. Two entries, so the customer's payment history stays complete.

Contrast the **direct write-off method**: do nothing until a specific account is deemed bad, then debit Bad Debt Expense. It is simple and used for tax in the US, but it breaks matching and is not allowed under GAAP when losses are material.

## 2. Formulas and Rules

| Event | Debit | Credit |
|---|---|---|
| Estimate (adjusting) | Bad Debt Expense | Allowance for Doubtful Accounts |
| Write off a specific account | Allowance for Doubtful Accounts | Accounts Receivable |
| Reinstate after recovery | Accounts Receivable | Allowance for Doubtful Accounts |
| Collect the reinstated amount | Cash | Accounts Receivable |

$$\text{NRV before} = \text{AR} - \text{Allowance} = \text{NRV after write-off}$$

Because AR and Allowance fall by the same amount, NRV is unchanged. Working check: gross AR falls, total assets net of allowance stay equal.

```mermaid
flowchart LR
A["Estimate: Dr Expense, Cr Allowance"] --> B["Customer defaults"]
B --> C["Write-off: Dr Allowance, Cr AR"]
C --> D{"Later pays?"}
D -- Yes --> E["Reinstate then collect"]
```

## 3. Sample Problem

Crestview Tools has AR of $100,000 and an Allowance for Doubtful Accounts with a credit balance of $6,900. On September 10 it learns that Zed Garage, owing $2,500, has gone bankrupt and writes the account off. On December 5 Zed unexpectedly pays $1,000. Record the entries, show the effect on net realizable value, and show what a direct write-off would have done to expense.

## 4. Solution

September 10 write-off:

| Account | Debit | Credit |
|---|---|---|
| Allowance for Doubtful Accounts | 2,500 | |
| Accounts Receivable (Zed Garage) | | 2,500 |

Effect: AR = 100,000 - 2,500 = 97,500. Allowance = 6,900 - 2,500 = 4,400. NRV = 97,500 - 4,400 = **$93,100**, the same as before (100,000 - 6,900 = 93,100). No expense.

December 5 recovery of $1,000 (two entries):

| Account | Debit | Credit |
|---|---|---|
| Accounts Receivable (Zed Garage) | 1,000 | |
| Allowance for Doubtful Accounts | | 1,000 |

| Account | Debit | Credit |
|---|---|---|
| Cash | 1,000 | |
| Accounts Receivable (Zed Garage) | | 1,000 |

Allowance becomes 4,400 + 1,000 = $5,400. The remaining $1,500 of Zed's debt stays written off.

Under the **direct write-off method**, September 10 would instead be Debit Bad Debt Expense 2,500, Credit Accounts Receivable 2,500. Expense hits in September, possibly a year after the sale, which distorts matching.

## 5. Pitfalls

- **Debiting Bad Debt Expense at write-off** under the allowance method. Fix: debit the Allowance; the expense was booked already.
- **Thinking the write-off lowers profit.** Fix: it does not; NRV and income are unchanged.
- **Skipping the reinstatement** and crediting revenue on recovery. Fix: reverse the write-off first, then record cash.
- **Writing off before reasonable collection effort.** Fix: follow the company's policy and document it.

## 6. Recall

Q: What is the entry to write off a customer account under the allowance method?
A: Debit Allowance for Doubtful Accounts, credit Accounts Receivable.

Q: How does a write-off affect net income?
A: It does not; the expense was recorded earlier in the estimate.

Q: What do you do when a written-off customer pays?
A: Reinstate (debit AR, credit Allowance), then record the cash (debit Cash, credit AR).

Q: What is the direct write-off method's main flaw?
A: It books the expense when the account is written off, not in the period of the sale, breaking matching.
