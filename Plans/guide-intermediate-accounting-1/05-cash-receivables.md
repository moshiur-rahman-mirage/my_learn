@@ 1 | MODULE | Phase 5 - Cash and Receivables | Cash and cash equivalents, discounts, returns, estimating uncollectible accounts, and factoring receivables. |
Cash is the simplest asset to count and the easiest to misclassify. Receivables are the next most liquid assets, and their accounting is mostly about one question: how much of what customers owe will we actually collect?

This phase begins with the definition of cash and cash equivalents and a practice classification exercise, because the balance sheet line "Cash and cash equivalents" has strict rules about what may sit in it. It then follows a sale from invoice to collection: trade and cash discounts that set the invoice amount, sales returns that undo part of a sale, and the allowance for doubtful accounts that trims receivables to net realisable value. Finally it covers factoring, where a company sells its receivables to raise cash early, and the key accounting question is whether it is a true sale or a loan.

Credit-loss rules differ by framework: US GAAP uses the CECL model of ASC 326 and IFRS 9 uses an expected credit loss model (verify current version). The aging method in this phase is a practical way to apply both.

@@ 3 | TOPIC | What is a Cash Equivalent? (Cash & Receivables Intro) | Definition of cash and cash equivalents and the three-month rule. | MUST
## 1. Concept Explained

Your wallet has notes, your bank has a current account, and your drawer has a short fixed deposit. Which of these is "cash" on a company's balance sheet? The test is how quickly and safely it turns into a known amount of money. Notes and bank balances obviously count. A very short deposit is almost the same as cash, so it counts too. A 5-year bond does not, even if it is near maturity, because it was meant as an investment.

Under US GAAP (ASC 230) and IFRS (IAS 7) (verify current version), cash equivalents are short-term, highly liquid investments that are readily convertible to known amounts of cash and so near maturity that interest-rate risk is insignificant. The usual benchmark: original maturity of three months or less from the date of acquisition. The test is applied at purchase, not at the balance sheet date.

## 2. Formulas and Rules

$$\text{Cash and cash equivalents} = \text{Currency} + \text{Demand deposits} + \text{Cash equivalents}$$

| Counts as cash or equivalent | Does not count |
|---|---|
| Coins, currency, petty cash | Postdated cheques from customers (receivable) |
| Checking and savings accounts | Stamps (prepaid or supplies) |
| Undeposited customer cheques | Restricted cash for long-term use (separate, non-current) |
| Money market funds, T-bills with original maturity of 3 months or less | Deposits and bonds with original maturity above 3 months (short-term investments) |
| Bank drafts, cashier's cheques | Overdrafts (liability, unless same bank offset) |

```mermaid
flowchart TD
  A["Item"] --> B{"Free to use now?"}
  B -->|No| C["Restricted cash - separate line"]
  B -->|Yes| D{"Original maturity 3 months or less and low risk?"}
  D -->|Yes| E["Cash and cash equivalents"]
  D -->|No| F["Short-term investment or other"]
```

## 3. Sample Problem

Sundial Traders lists the following at year end.

1. Petty cash and currency, $1,000
2. Checking account balance, $80,000
3. A 60-day Treasury bill bought 30 days before year-end, $20,000
4. A 5-year Treasury bond maturing in 2 months, $15,000
5. A 6-month certificate of deposit bought 1 month ago, $25,000
6. A money market fund, redeemable on demand, $10,000

Required: compute cash and cash equivalents and classify the rest.

## 4. Solution

| Item | Amount | Treatment |
|---|---|---|
| Currency, petty cash | 1,000 | Cash |
| Checking | 80,000 | Cash |
| 60-day T-bill | 20,000 | Equivalent (original maturity 60 days) |
| 5-year bond | 15,000 | No: original maturity is 5 years; investment |
| 6-month CD | 25,000 | No: original maturity above 3 months; short-term investment |
| Money market fund | 10,000 | Equivalent |

$$1{,}000 + 80{,}000 + 20{,}000 + 10{,}000 = 111{,}000$$

Cash and cash equivalents: $111{,}000$. Short-term investments: $15{,}000 + 25{,}000 = 40{,}000$ (both held to maturity or available for sale as applicable).

Companies must disclose their policy for deciding which investments are cash equivalents, and the statement of cash flows reconciles to this balance.

## 5. Pitfalls

- Using remaining maturity. Fix: the three-month test starts on the purchase date.
- Putting restricted cash in the unrestricted line. Fix: show it separately, and classify as current or non-current by the restriction's term.
- Listing postdated cheques as cash. Fix: they are receivables until the date arrives.
- Mixing up a CD with a checking account. Fix: a CD has a maturity and penalty, so check original term.

## 6. Recall

Q: What is a cash equivalent?
A: A short-term, highly liquid investment convertible to a known amount of cash with insignificant risk of value change, typically original maturity of three months or less.

Q: From which date is the three-month test measured?
A: The date the company acquired the investment.

Q: Where do postdated customer cheques go?
A: Receivables.

Q: How is restricted cash presented?
A: Separately from unrestricted cash, current or non-current depending on the restriction.

@@ 3 | TOPIC | What Actually Counts as Cash? (Practice Problem) | Classifying a messy list of items into cash, receivables, investments, liabilities and restricted cash. | MUST
## 1. Concept Explained

A bank teller counts what is in your account; an accountant must decide where every item on a messy list belongs. It is like sorting laundry: whites, colours and delicates all pass through the same machine, but they end up in different drawers. Cash is the "whites" drawer, and only certain things go in.

Practice with a mixed list matters because the exam and real reconciliations both present items as they are found: an overdraft here, a postdated cheque there, a compensating balance somewhere else. The rule set is small; the skill is to apply it item by item and add up.

## 2. Formulas and Rules

| Item | Where it goes |
|---|---|
| Currency, bank balances, undeposited customer cheques | Cash |
| Cash equivalents (original maturity 3 months or less) | Cash and cash equivalents |
| Overdraft at a bank where no positive balance exists | Current liability |
| Overdraft at a bank where positive balance also exists | May offset (same bank, right of setoff) |
| Compensating balance required against current borrowing | Restricted cash, current; disclose |
| Compensating balance for long-term borrowing | Restricted cash, non-current |
| Postdated customer cheque | Accounts receivable |
| Postage stamps | Prepaid expenses / supplies |
| Deposits above 3 months original maturity | Short-term investment |
| IOUs from employees | Receivables |

$$\text{Cash and equivalents} = \text{Unrestricted cash} + \text{Qualifying equivalents} - \text{Items excluded}$$

## 3. Sample Problem

Rosewood Retail has these items at 31 December.

1. Checking account at Bank A: $60,000
2. Overdraft at Bank B, no other account there: $3,000
3. Currency on hand: $2,000
4. Customer cheques received and not yet deposited: $4,500
5. Postdated customer cheque dated 15 January: $2,400
6. Stamps on hand: $150
7. Balance held at Bank A as a compensating balance for a loan due in 3 years: $30,000. It is included in item 1.
8. A 4-month CD bought 1 month ago: $20,000
9. A 60-day T-bill bought 20 days ago: $10,000

Required: compute the cash and cash equivalents line and state where every other item belongs.

## 4. Solution

Item 1 includes the $30,000 compensating balance, which is restricted for 3 years. Unrestricted checking is $60{,}000 - 30{,}000 = 30{,}000$.

| Item | Amount | Placement |
|---|---|---|
| Unrestricted checking, Bank A | 30,000 | Cash |
| Currency | 2,000 | Cash |
| Undeposited customer cheques | 4,500 | Cash |
| 60-day T-bill | 10,000 | Cash equivalent |
| Compensating balance | 30,000 | Restricted cash, non-current |
| Overdraft Bank B | 3,000 | Current liability (not netted: different bank) |
| Postdated cheque | 2,400 | Receivable |
| Stamps | 150 | Prepaid / supplies |
| 4-month CD | 20,000 | Short-term investment |

$$30{,}000 + 2{,}000 + 4{,}500 + 10{,}000 = 46{,}500$$

Cash and cash equivalents: $46{,}500$.

If the problem had stated the compensating balance was not legally restricted, the figure would be $76{,}500$. Reading the restriction is the key judgement. Entries to reclassify:

| Reclass | Debit | Credit |
|---|---|---|
| Restricted cash, non-current | 30,000 | |
| Cash | | 30,000 |

## 5. Pitfalls

- Netting an overdraft with a positive balance at a different bank. Fix: offset only within the same institution with a right of setoff.
- Counting the postdated cheque as cash. Fix: receivable until the date.
- Forgetting that restricted cash may sit inside a bank balance already counted. Fix: subtract it from the unrestricted line.
- Treating the 4-month CD as an equivalent because its remaining term may fall below 3 months later. Fix: original term decides.

## 6. Recall

Q: How is an overdraft at one bank shown when there is a positive balance at another bank?
A: As a current liability; no netting across banks.

Q: Where do stamps go?
A: Prepaid expenses or supplies.

Q: Compensating balance against a 3-year loan?
A: Restricted cash, non-current, with disclosure.

Q: Is a customer cheque not yet deposited cash?
A: Yes, it is included in cash.

@@ 3 | TOPIC | Accounting for Cash & Trade Discounts | Trade discounts versus cash discounts, gross and net methods, and the cost of skipping a discount. | MUST
## 1. Concept Explained

A shop's catalogue says $10,000 but the dealer price is 20% less. That "wholesale price" is a trade discount: it simply sets the real price, and nobody records the catalogue amount. Then the seller offers "pay within 10 days and take 2% off". That is a cash discount, a reward for paying early, and it is recorded.

Trade discounts adjust the list price to the invoice price, with no journal entry for the discount itself. Cash (sales) discounts are terms such as 2/10, n/30: 2% off if paid within 10 days, full amount due in 30. They can be recorded by the gross method (record the invoice at the full amount; show the discount only when taken) or the net method (record at the expected net amount; show lost discounts when not taken). Under ASC 606 and IFRS 15 (verify current version), discounts expected to be taken are variable consideration, which supports the net method.

## 2. Formulas and Rules

$$\text{Invoice price} = \text{List price} \times (1 - \text{Trade discount \%})$$

$$\text{Cash discount} = \text{Invoice price} \times \text{Discount \%}$$

Annualised cost of passing up a 2/10, n/30 discount:

$$\text{Cost} = \frac{d}{1-d} \times \frac{365}{N - D}$$

where $d$ = discount rate, $N$ = full credit days, $D$ = discount days.

| Method | Sale | Payment in discount period | Payment after |
|---|---|---|---|
| Gross | AR and Sales at invoice | Cash, Sales discounts, AR | Cash, AR |
| Net | AR and Sales at invoice less discount | Cash, AR | Cash, AR, Sales discounts forfeited (revenue) |

Sales discounts are a contra-revenue account.

## 3. Sample Problem

Maple Supply sells equipment with list price $10,000 to a customer on 5 May on terms 2/10, n/30, after a 20% trade discount. The customer pays in full on 14 May. Compute the entries under the gross and net methods, and the annualised cost to the customer of not taking the discount.

## 4. Solution

Invoice price: $10{,}000 \times 0.80 = 8{,}000$. Discount: $8{,}000 \times 0.02 = 160$. Cash paid: $7{,}840$. The payment is on day 9, within 10 days, so the discount is earned.

Gross method:

| 5 May | Debit | Credit |
|---|---|---|
| Accounts receivable | 8,000 | |
| Sales revenue | | 8,000 |

| 14 May | Debit | Credit |
|---|---|---|
| Cash | 7,840 | |
| Sales discounts | 160 | |
| Accounts receivable | | 8,000 |

Net method:

| 5 May | Debit | Credit |
|---|---|---|
| Accounts receivable | 7,840 | |
| Sales revenue | | 7,840 |

| 14 May | Debit | Credit |
|---|---|---|
| Cash | 7,840 | |
| Accounts receivable | | 7,840 |

Had the customer paid on day 30, net method: Cash $8,000, AR $7,840, Sales discounts forfeited $160 (credit).

Annualised cost of skipping:

$$\frac{0.02}{0.98} \times \frac{365}{20} = 0.3724 = 37.2\%$$

Paying early beats most borrowing rates.

## 5. Pitfalls

- Recording the trade discount as an expense. Fix: no entry; record the invoice at the reduced price.
- Computing the cash discount on list price. Fix: apply it to the invoice price after trade discount (and after freight and returns if terms say so).
- Mixing methods in one set of books. Fix: choose gross or net consistently.
- Treating forfeited discounts as interest income. Fix: show as part of sales revenue.

## 6. Recall

Q: Is a trade discount recorded?
A: No; the sale is recorded at the invoice price after the trade discount.

Q: What does 2/10, n/30 mean?
A: A 2% discount if paid within 10 days; full payment due in 30 days.

Q: Which method records the sale net of the expected cash discount?
A: The net method.

Q: Annualised cost of skipping 2/10, n/30?
A: About 37.2%.

@@ 3 | TOPIC | Accounting for Sales Returns | Recording returns and allowances, contra-revenue presentation and year-end estimates. | MUST
## 1. Concept Explained

When you bring back a shirt that does not fit, the shop does two things: it gives you your money back and it puts the shirt back on the rack. Accounting must show both halves. Sales shrink by the refund, and inventory comes back at what the shirt cost, unless it is too damaged to resell.

Returns and allowances are recorded in a contra-revenue account (Sales returns and allowances) so management can see the return rate rather than just a lower sales figure. Net sales equals gross sales less returns, allowances and discounts. At year end, an estimate of returns still to come is added under the ASC 606 approach: a refund liability and a return asset, as in the prior topic.

## 2. Formulas and Rules

$$\text{Net sales} = \text{Gross sales} - \text{Returns and allowances} - \text{Sales discounts}$$

$$\text{Return rate} = \frac{\text{Returns}}{\text{Gross sales}}$$

| System | Revenue-side entry | Cost-side entry |
|---|---|---|
| Perpetual | Dr Sales returns and allowances; Cr AR / Cash | Dr Inventory; Cr COGS (at cost, if resalable) |
| Periodic | Dr Sales returns and allowances; Cr AR / Cash | None; ending inventory count captures it |

Damaged goods: put inventory at net realisable value, with the difference to COGS (or loss).

Allowance (price reduction without return): Dr Sales returns and allowances, Cr AR, no inventory entry.

## 3. Sample Problem

Birch Wear sells 1,000 jackets on credit for $120 each; cost is $70 each (perpetual system). Customers return 30 jackets in resalable condition before year-end. At year end, Birch estimates another 20 jackets will be returned after year-end.

Required: record the sales, the actual returns, the year-end estimate, and compute net sales.

## 4. Solution

Sale: revenue $120{,}000$, cost $70{,}000$.

| Sale | Debit | Credit |
|---|---|---|
| Accounts receivable | 120,000 | |
| Sales revenue | | 120,000 |
| Cost of goods sold | 70,000 | |
| Inventory | | 70,000 |

Actual returns: $30 \times 120 = 3{,}600$; cost $30 \times 70 = 2{,}100$.

| Returns | Debit | Credit |
|---|---|---|
| Sales returns and allowances | 3,600 | |
| Accounts receivable | | 3,600 |
| Inventory | 2,100 | |
| Cost of goods sold | | 2,100 |

Year-end estimate: $20 \times 120 = 2{,}400$; cost $20 \times 70 = 1{,}400$.

| Estimate | Debit | Credit |
|---|---|---|
| Sales returns and allowances | 2,400 | |
| Refund liability | | 2,400 |
| Return asset | 1,400 | |
| Cost of goods sold | | 1,400 |

Net sales: $120{,}000 - 3{,}600 - 2{,}400 = 114{,}000$. Net cost of goods sold: $70{,}000 - 2{,}100 - 1{,}400 = 66{,}500$. Gross profit: $114{,}000 - 66{,}500 = 47{,}500$.

## 5. Pitfalls

- Debiting Sales directly. Fix: use the contra account so return rates remain visible.
- Reversing COGS for damaged items at full cost. Fix: restore inventory at net realisable value and charge the loss.
- Omitting the cost entry in a perpetual system. Fix: every return of resalable goods needs the inventory leg.
- Forgetting the year-end estimate. Fix: book expected returns of sales made before year end.

## 6. Recall

Q: Which account records returns?
A: Sales returns and allowances, a contra-revenue account.

Q: What is the cost-side entry for a resalable return under perpetual?
A: Debit Inventory, credit Cost of goods sold, at original cost.

Q: Net sales formula?
A: Gross sales less returns and allowances and sales discounts.

Q: What is the difference between a return and an allowance?
A: A return sends goods back; an allowance reduces the price while the customer keeps the goods.

@@ 3 | TOPIC | Estimating Bad Debt Expense (Aging Method) | Allowance for doubtful accounts using an aging schedule and the effect of the existing balance. | MUST
## 1. Concept Explained

Think of a fruit shop: apples on the shelf for a day are fine, apples a week old are likely spoiled. Customer invoices behave the same way. The longer an invoice is overdue, the less likely it will ever be paid. The aging method sorts receivables into age buckets and assigns each bucket a higher loss rate.

The result is the required ending balance of the Allowance for doubtful accounts (a contra-asset). Bad debt expense is then the amount needed to bring the allowance from its current balance to that target. US GAAP uses the current expected credit loss (CECL) model in ASC 326, IFRS uses IFRS 9 expected credit losses (verify current version); the aging schedule or provision matrix is a common tool for both. The older direct write-off method is not GAAP.

## 2. Formulas and Rules

$$\text{Required allowance} = \sum_{k} \text{Balance}_k \times \text{Loss rate}_k$$

$$\text{Bad debt expense} = \text{Required allowance} - \text{Unadjusted allowance balance}$$

(A credit balance reduces expense; a debit balance increases it.)

| Event | Account | Debit | Credit |
|---|---|---|---|
| Year-end adjustment | Bad debt expense | X | |
| | Allowance for doubtful accounts | | X |
| Write-off of a specific account | Allowance for doubtful accounts | X | |
| | Accounts receivable | | X |
| Recovery of written-off account | AR | X | |
| | Allowance | | X |
| | Cash | X | |
| | AR | | X |

$$\text{Net realisable value} = \text{Gross AR} - \text{Allowance}$$

A write-off does not change net receivables or expense.

## 3. Sample Problem

Cedar Wholesale has this aging schedule at 31 December:

| Age | Balance | Loss rate |
|---|---|---|
| Current | 300,000 | 1% |
| 1-30 days past due | 120,000 | 3% |
| 31-60 days past due | 60,000 | 10% |
| 61-90 days past due | 30,000 | 25% |
| Over 90 days | 10,000 | 50% |

Before adjustment, the allowance has a credit balance of $4,000.

Required: compute the required allowance, the adjusting entry and the net receivables. Then repeat if the unadjusted balance were a $1,500 debit.

## 4. Solution

| Age | Balance | Rate | Required |
|---|---|---|---|
| Current | 300,000 | 1% | 3,000 |
| 1-30 | 120,000 | 3% | 3,600 |
| 31-60 | 60,000 | 10% | 6,000 |
| 61-90 | 30,000 | 25% | 7,500 |
| Over 90 | 10,000 | 50% | 5,000 |
| Total | 520,000 | | 25,100 |

Required allowance: $25{,}100$.

Case A (credit $4,000): expense $= 25{,}100 - 4{,}000 = 21{,}100$.

| Adjustment | Debit | Credit |
|---|---|---|
| Bad debt expense | 21,100 | |
| Allowance for doubtful accounts | | 21,100 |

Net receivables: $520{,}000 - 25{,}100 = 494{,}900$.

Case B (debit $1,500, from write-offs exceeding the prior allowance): expense $= 25{,}100 + 1{,}500 = 26{,}600$. Net receivables are the same $494{,}900$.

Write off a $2,000 account later: Dr Allowance 2,000, Cr AR 2,000. Net receivables stay unchanged: $(520{,}000 - 2{,}000) - (25{,}100 - 2{,}000) = 494{,}900$.

## 5. Pitfalls

- Setting expense equal to the required allowance. Fix: subtract the existing credit balance (or add a debit balance).
- Expensing at write-off time. Fix: expense is estimated in the adjusting entry; the write-off only moves amounts between AR and the allowance.
- Applying one blanket rate to the aging total. Fix: use bucket rates.
- Forgetting loss rates need regular updating with history and forecasts. Fix: review each year against actual losses.

## 6. Recall

Q: What is the aging method's output?
A: The required ending balance of the allowance for doubtful accounts.

Q: Bad debt expense formula under aging?
A: Required allowance less the unadjusted credit balance, or plus an unadjusted debit balance.

Q: Does a write-off reduce net receivables?
A: No; it reduces both gross AR and the allowance.

Q: Which standard introduced CECL in US GAAP?
A: ASC 326 (verify current version).

@@ 3 | TOPIC | Factoring Receivables: With vs. Without Recourse | Selling receivables to raise cash, and the accounting difference between recourse and non-recourse deals. | SHOULD
## 1. Concept Explained

Suppose your friend owes you $200 in 60 days and you need cash today. A buyer offers $184 now, takes a $6 fee and holds back $10 as a safety margin. That is factoring. The big question: if your friend never pays, do you carry the loss (with recourse) or does the buyer (without recourse)?

Accounting treats the deal as a sale only if control of the receivables has passed (ASC 860 US GAAP; IFRS 9 derecognition rules; verify current version): the transferred assets are legally isolated, the buyer can pledge or sell them, and the seller has no effective control. Without recourse nearly always meets this and is a sale. With recourse may still be a sale, but the seller must record a recourse liability for expected losses; otherwise it is a secured borrowing.

## 2. Formulas and Rules

$$\text{Cash received} = \text{AR sold} - \text{Fee} - \text{Holdback}$$

$$\text{Fee} = \text{AR sold} \times \text{Fee \%}$$

$$\text{Loss on sale} = \text{Fee} + \text{Recourse liability (if any)}$$

| Treatment | Cash | Due from factor | Loss / charge | Liability |
|---|---|---|---|---|
| Sale, no recourse | Dr | Dr (holdback) | Dr loss on sale (fee) | none |
| Sale, with recourse | Dr | Dr | Dr loss (fee + recourse) | Cr recourse liability |
| Secured borrowing | Dr | Dr | Dr finance charge | Cr loan payable (full AR) |

Holdback is released if customers pay without disputes.

## 3. Sample Problem

Dune Industries factors $200,000 of receivables. The factor charges a 3% fee and withholds 5% as a holdback. Estimated uncollectible receivables under a recourse agreement: $8,000.

Required: entries for (a) a sale without recourse, (b) a sale with recourse, (c) a secured borrowing.

## 4. Solution

Fee: $200{,}000 \times 3\% = 6{,}000$. Holdback: $200{,}000 \times 5\% = 10{,}000$. Cash: $200{,}000 - 6{,}000 - 10{,}000 = 184{,}000$.

(a) Without recourse:

| Entry | Debit | Credit |
|---|---|---|
| Cash | 184,000 | |
| Due from factor | 10,000 | |
| Loss on sale of receivables | 6,000 | |
| Accounts receivable | | 200,000 |

(b) With recourse, treated as a sale, recourse liability $8,000:

| Entry | Debit | Credit |
|---|---|---|
| Cash | 184,000 | |
| Due from factor | 10,000 | |
| Loss on sale of receivables | 14,000 | |
| Accounts receivable | | 200,000 |
| Recourse liability | | 8,000 |

Check: debits $184{,}000 + 10{,}000 + 14{,}000 = 208{,}000$ equals credits $200{,}000 + 8{,}000$.

(c) Secured borrowing:

| Entry | Debit | Credit |
|---|---|---|
| Cash | 184,000 | |
| Due from factor | 10,000 | |
| Finance charge | 6,000 | |
| Liability (loan payable) | | 200,000 |

Receivables stay on the balance sheet in (c). In (a) and (b) they are derecognised.

## 5. Pitfalls

- Ignoring the holdback. Fix: record it as a receivable from the factor, not as expense.
- Treating every recourse deal as a loan. Fix: it is still a sale if control is surrendered; the recourse obligation is a liability.
- Forgetting the recourse liability's effect on the loss. Fix: loss includes expected recourse cost.
- Calling the fee interest. Fix: in a sale, it is a loss on sale; in a borrowing, a finance charge.

## 6. Recall

Q: Who bears bad-debt risk in non-recourse factoring?
A: The factor.

Q: What extra item is recorded in a recourse sale?
A: A recourse liability for expected losses, increasing the loss on sale.

Q: What is the factor's holdback?
A: Part of the price withheld until customers pay, recorded as a receivable from the factor.

Q: When is factoring a secured borrowing?
A: When control of the receivables has not transferred to the factor.
