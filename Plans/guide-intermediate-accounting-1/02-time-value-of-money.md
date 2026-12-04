@@ 1 | MODULE | Phase 2 - Time Value of Money | Present and future value tools used for bonds, leases, notes, pensions and impairment | 
A dollar today is worth more than a dollar next year because today's dollar can be invested. Almost every long-term measurement in intermediate accounting depends on this idea: bonds payable, notes receivable, lease liabilities, pension obligations, asset retirement obligations and impairment tests are all present values of future cash flows. If you cannot compute a present value quickly, those later topics become memorisation instead of understanding.

This phase moves from the basic idea (future value and present value of a single sum) to solving for the missing variable (rate, number of periods), then to annuities (equal payments each period, ordinary or due) and finally to the most common accounting application: valuing a bond.

Each topic gives the formula in closed form, so you can verify results with a calculator or a few lines of code rather than relying on factor tables. Use the same notation throughout: $i$ is the rate per compounding period and $n$ the number of periods, not years. The mismatch between annual rates and period rates is the single most common source of errors.

@@ 3 | TOPIC | Intro to Time Value of Money (PV and FV) | Compounding, discounting, rates and periods | MUST
## 1. Concept Explained

Imagine a snowball rolling downhill. It picks up snow, and the snow it picked up also picks up more snow. Interest works the same way: you earn interest on your principal, then interest on the interest. That is compounding, and the future value (FV) is the size of the snowball at the bottom.

Present value (PV) runs the film backwards: given a snowball of a known final size, how big must it be at the top today? Discounting is the reverse of compounding.

Three ingredients appear in every problem: an amount, a rate, and a time. Always convert the stated annual rate and years into a per-period rate and a number of periods that match how often interest is compounded. A 6% annual rate compounded semiannually is 3% per period for 2 periods per year.

In accounting, the "rate" is often a market (effective) rate and the amounts are cash flows promised in a contract.

```mermaid
flowchart LR
A["PV today"] -->|"x (1+i)^n"| B["FV at n"]
B -->|"divide by (1+i)^n"| A
```

## 2. Formulas and Rules

$$FV = PV \times (1+i)^n$$

$$PV = \frac{FV}{(1+i)^n} = FV \times (1+i)^{-n}$$

- $i$ = interest rate per period = annual rate / compounding periods per year
- $n$ = number of periods = years x compounding periods per year
- Simple interest: $I = P \times r \times t$ (no interest on interest)

| Compounding | Periods per year | Rate for 8% annual |
|---|---|---|
| Annual | 1 | 8% |
| Semiannual | 2 | 4% |
| Quarterly | 4 | 2% |
| Monthly | 12 | 0.667% |

More frequent compounding gives a higher future value for the same stated rate.

## 3. Sample Problem

Meghna Supplies deposits $10,000 into an account paying 6% a year. Find: (a) the balance after 5 years with annual compounding; (b) the balance with semiannual compounding; (c) the amount that must be deposited today to have $10,000 in 5 years at 6% annual compounding; (d) the simple interest over 5 years.

## 4. Solution

(a) $FV = 10{,}000 \times 1.06^5 = 10{,}000 \times 1.338226 = \$13{,}382.26$.

(b) Rate 3% per period, 10 periods: $FV = 10{,}000 \times 1.03^{10} = \$13{,}439.16$. This is $56.90 more than annual compounding, the reward for earlier interest-on-interest.

(c) $PV = 10{,}000 / 1.06^5 = \$7{,}472.58$.

(d) Simple interest: $10{,}000 \times 0.06 \times 5 = \$3{,}000$, so the balance would be $13,000, lower than compound results.

Check: (a) 13,382.26 - 10,000 = 3,382.26 of interest versus 3,000 simple, so the extra 382.26 is interest on interest.

## 5. Pitfalls

- Using the annual rate with the number of years when interest compounds more often. Fix: convert both $i$ and $n$.
- Dividing when you should multiply (or the reverse). Fix: moving forward in time multiplies; moving back divides.
- Forgetting that FV and PV factors depend on the rate: a higher rate means a lower PV.
- Rounding the factor to two decimals; keep at least six places.

## 6. Recall

Q: What is the future value formula for a single sum?
A: FV = PV x (1 + i)^n.

Q: How do you adjust for quarterly compounding?
A: Divide the annual rate by 4 and multiply the years by 4.

Q: Does a higher discount rate raise or lower present value?
A: It lowers it.

Q: What makes compound interest differ from simple interest?
A: Interest is earned on previously earned interest.

@@ 3 | TOPIC | Present Value of a Lump Sum | Discounting a single future cash flow | MUST
## 1. Concept Explained

Suppose a friend promises to give you $50,000 in six years. What would you accept today in exchange for that promise? You would accept less, because you could invest the smaller amount and let it grow. The present value of a lump sum is the "fair swap today" for a single future payment.

The factor you divide by, $(1+i)^n$, grows with time and rate. A long wait or a high required return shrinks the present value sharply. This is why a bond promising a single payment of principal at maturity sells below face value when the market rate is above its stated rate.

In accounting, lump sums appear as zero-interest notes, deferred payments for assets, the face amount of a bond at maturity, and asset retirement obligations. The same rule applies: measure at the present value, then accrete interest over time.

## 2. Formulas and Rules

$$PV = \frac{FV}{(1+i)^n}$$

- $FV$ = amount to be received or paid at the end of period $n$
- $i$ = market (discount) rate per period
- $n$ = number of compounding periods

Journal pattern for a non-interest-bearing note payable issued for an asset:

| Account | Debit | Credit |
|---|---|---|
| Asset (at PV) | PV | |
| Discount on notes payable | face - PV | |
| Notes payable (face) | | face |

Interest expense each period is carrying amount x $i$; the discount amortizes upward to face (effective interest method).

## 3. Sample Problem

Jamuna Freight agrees to pay $50,000 for a machine in 6 years, with no interest stated. The market rate for similar borrowing is 8% compounded quarterly. Compute the amount recorded for the machine and the interest expense for the first year (with the carrying amount rolled forward by quarter rounding to the cent). Also compute the result if the rate were compounded annually.

## 4. Solution

Quarterly: $i = 8\% / 4 = 2\%$, $n = 6 \times 4 = 24$.

$PV = 50{,}000 / 1.02^{24} = 50{,}000 / 1.608437 = \$31{,}086.07$.

Annual compounding for comparison: $50{,}000 / 1.08^6 = \$31{,}508.48$. Quarterly compounding gives a lower PV because the effective annual rate is higher ($1.02^4 - 1 = 8.243\%$).

Entry on acquisition:

| Account | Debit | Credit |
|---|---|---|
| Machine | 31,086.07 | |
| Discount on notes payable | 18,913.93 | |
| Notes payable | | 50,000.00 |

Check: 50,000 - 31,086.07 = 18,913.93.

First quarter interest: $31{,}086.07 \times 2\% = 621.72$. After one quarter the carrying amount is $31{,}707.79$ and the discount drops to $18{,}292.21$. The discount of $18,913.93$ totals the interest expense over six years.

## 5. Pitfalls

- Using 8% per quarter. Fix: divide the annual rate by compounding frequency.
- Recording the machine at $50,000. Fix: record at PV; the difference is interest.
- Forgetting the discount account is contra to notes payable.
- Using a stated rate when the note says 0%: use the market rate for similar debt (imputed rate).

## 6. Recall

Q: What does present value of a lump sum represent?
A: The amount today equivalent to a single future payment, discounted at the market rate.

Q: How is the asset recorded when bought with a zero-interest note?
A: At the present value of the note, with the difference to face recorded as discount.

Q: What happens to the PV as the number of periods increases?
A: It decreases.

Q: How is interest expense computed under the effective interest method?
A: Beginning carrying amount x market rate per period.

@@ 3 | TOPIC | Calculating the Rate of Return | Solving for i in a single-sum problem | SHOULD
## 1. Concept Explained

If you plant a sapling that is 2 feet tall and it is 3.2 feet tall after six years, you can work out the steady yearly growth percentage that produced that result. Solving for the interest rate does the same thing with money: given the amount invested, the amount received and the time, what constant rate connects them?

This is the implicit or effective rate, important when a note, lease or bond does not state a rate. The market price tells you what return the buyer is demanding.

The algebra is a root: raise the ratio of FV to PV to the power of one over the number of periods, then subtract 1. Calculators do this with the "y to the x" key; tables require interpolation.

## 2. Formulas and Rules

$$i = \left(\frac{FV}{PV}\right)^{1/n} - 1$$

To get an annual rate from a per-period rate $i_p$ with $m$ periods per year:

$$\text{Nominal} = i_p \times m \qquad \text{Effective annual} = (1+i_p)^m - 1$$

- $FV$ = amount received, $PV$ = amount invested, $n$ = number of periods.

## 3. Sample Problem

Padma Capital buys a note for $20,000 that pays $32,000 in 6 years with no other payments. What annual rate of return does it earn? Then, if the same amounts applied over 24 quarters, what quarterly rate and nominal annual rate would result?

## 4. Solution

Annual: $FV/PV = 32{,}000 / 20{,}000 = 1.6$.

$i = 1.6^{1/6} - 1 = 1.08148 - 1 = 8.148\%$.

Check: $20{,}000 \times 1.0814837^6 = 32{,}000$. At 8% the result would be $20{,}000 \times 1.08^6 = 31{,}737.49$, too low, confirming the rate is slightly above 8%.

Quarterly: $n = 24$, $i = 1.6^{1/24} - 1 = 1.9776\%$ per quarter, nominal $= 1.9776\% \times 4 = 7.91\%$ (effective annual is still 8.148%).

Journal entry at purchase for the lender (held to maturity):

| Account | Debit | Credit |
|---|---|---|
| Notes receivable | 20,000 | |
| Cash | | 20,000 |

Year 1 interest revenue: $20{,}000 \times 8.148\% = 1{,}629.67$.

## 5. Pitfalls

- Dividing the total gain by years (60% / 6 = 10%). Fix: use the root; compounding matters.
- Forgetting to use period count with quarterly flows.
- Reporting a per-period rate as an annual rate.
- Rounding the rate too early and then missing the future value by hundreds of dollars.

## 6. Recall

Q: What is the formula for the rate in a single-sum problem?
A: i = (FV/PV)^(1/n) - 1.

Q: How do you convert a quarterly rate to a nominal annual rate?
A: Multiply by 4; the effective annual rate is (1 + i)^4 - 1.

Q: Why not divide total growth by years?
A: Because growth compounds, so the simple average overstates the rate.

Q: When is an implicit rate needed in accounting?
A: When a note or lease states no rate or an unrealistic one.

@@ 3 | TOPIC | Calculating the Number of Periods | Solving for n with logarithms | SHOULD
## 1. Concept Explained

If a bathtub fills by a fixed percentage every minute, you can ask how many minutes until it reaches the target. Solving for the number of periods asks "how long until my investment grows to the goal at this rate?" Since the period count sits in an exponent, you use logarithms to bring it down.

The result is often not a whole number. You can report it as a fractional number of periods or, in practice, round up to the next whole period if the payment happens only at period end. In accounting contexts, this appears in estimating the term of an implied loan or testing how long recovery takes.

Remember the "rule of 72" as a sanity check: money doubles in about 72 / (rate in percent) years.

## 2. Formulas and Rules

$$n = \frac{\ln(FV/PV)}{\ln(1+i)}$$

- $FV$ = target amount, $PV$ = amount invested, $i$ = rate per period.
- Rule of 72: doubling time $\approx 72 / i\%$.
- Answer is in periods; convert to years by dividing by compounding periods per year.

## 3. Sample Problem

Sundarban Fund invests $30,000 at 5% per year compounded annually. (a) How many years until it reaches $50,000? (b) How many full years until the balance first exceeds $50,000, and what is the balance then? (c) At 7%, how long to double any amount?

## 4. Solution

(a) $n = \ln(50{,}000/30{,}000) / \ln(1.05) = \ln(1.666667) / \ln(1.05) = 0.510826 / 0.048790 = 10.47$ years.

Check: $30{,}000 \times 1.05^{10.47} = \$50{,}000$.

(b) After 10 years: $30{,}000 \times 1.05^{10} = 48{,}866.84$ (below 50,000). After 11 years: $30{,}000 \times 1.05^{11} = \$51{,}310.18$. The balance first exceeds $50,000 at the end of year 11.

(c) $n = \ln 2 / \ln 1.07 = 10.24$ years. Rule of 72 estimate: $72 / 7 = 10.29$, close.

Note for payments made at period end: the fund reaches the goal only at the year-end after 10.47 years, so 11 full years.

## 5. Pitfalls

- Using log base ten for one term and natural log for the other. Fix: use either base for both.
- Reporting 10.47 years when cash events occur only at year end. Fix: round up.
- Using the percentage 5 rather than 0.05 inside the log.
- Forgetting that $n$ counts periods, so quarterly compounding requires dividing by 4 for years.

## 6. Recall

Q: What formula solves for the number of periods?
A: n = ln(FV/PV) / ln(1 + i).

Q: What is the rule of 72?
A: Years to double is roughly 72 divided by the percentage rate.

Q: Why use logarithms?
A: The unknown period count is in an exponent.

Q: What if the period count is fractional but payments occur at period end?
A: Round up to the next whole period.

@@ 3 | TOPIC | PV of an Annuity and Annuity Due Practice Problem | Ordinary annuity versus annuity due | MUST
## 1. Concept Explained

Rent is a good picture of an annuity: equal payments at regular intervals. The only question is whether you pay at the start of each month (annuity due, like rent paid in advance) or at the end (ordinary annuity, like a salary paid in arrears). Paying one period earlier makes every payment worth more in present-value terms, so the annuity due is worth more.

An annuity is just a stack of lump sums, each discounted for a different number of periods. The closed form adds them all at once. For an annuity due, the first payment happens today and is not discounted at all.

Accounting uses ordinary annuities for bond interest and loan payments, and annuities due for most leases paid in advance.

```mermaid
flowchart LR
A["Time 0"] --> B["Time 1"] --> C["Time 2"] --> D["Time 3"]
```

Ordinary annuity: payments at 1, 2, 3. Annuity due: payments at 0, 1, 2.

## 2. Formulas and Rules

$$PVA = R \times \frac{1 - (1+i)^{-n}}{i}$$

$$PVAD = PVA \times (1+i)$$

$$FVA = R \times \frac{(1+i)^n - 1}{i}$$

- $R$ = equal payment per period, $i$ = rate per period, $n$ = number of payments.
- Annuity due present value = ordinary present value x (1 + i), or equivalently first payment plus an ordinary annuity of $n-1$ payments.

## 3. Sample Problem

Karnaphuli Leasing will receive $12,000 a year for 5 years from a customer; the market rate is 8%. Compute the present value if payments come (a) at the end of each year and (b) at the beginning of each year. What is the difference and why?

## 4. Solution

Annuity factor: $\frac{1 - 1.08^{-5}}{0.08} = \frac{1 - 0.680583}{0.08} = 3.992710$.

(a) Ordinary: $12{,}000 \times 3.992710 = \$47{,}912.52$.

(b) Due: $47{,}912.52 \times 1.08 = \$51{,}745.52$.

Alternative check for (b): $12{,}000 + 12{,}000 \times \frac{1 - 1.08^{-4}}{0.08} = 12{,}000 + 12{,}000 \times 3.312127 = 12{,}000 + 39{,}745.52 = 51{,}745.52$.

Difference $= 51{,}745.52 - 47{,}912.52 = \$3{,}833.00$. Each payment arrives one year sooner, so it is discounted one period less, which adds 8% to the total.

Lessor entry for a due-type lease receivable at start:

| Account | Debit | Credit |
|---|---|---|
| Lease receivable | 51,745.52 | |
| Asset or revenue accounts | | 51,745.52 |

## 5. Pitfalls

- Using the ordinary factor when payments are in advance. Fix: multiply by $(1+i)$.
- Using $n$ instead of $n-1$ in the second formula for annuity due.
- Mixing the annuity factor with the lump-sum factor.
- Applying an annual rate to monthly payments.

## 6. Recall

Q: Formula for present value of an ordinary annuity?
A: R x [1 - (1+i)^-n] / i.

Q: How do you convert an ordinary annuity PV to annuity due?
A: Multiply by (1 + i).

Q: Which has the higher present value for the same payments?
A: The annuity due.

Q: Which common accounting item is an ordinary annuity?
A: The periodic coupon interest on a bond.

@@ 3 | TOPIC | Present Value of an Annuity | Solving for the payment or the price | MUST
## 1. Concept Explained

A mortgage is an annuity in disguise. The bank hands you a lump sum today and you repay it with equal monthly payments. The loan amount is the present value of those payments. If you know the loan amount, the rate and the term, you can solve for the payment; if you know the payment, you can solve for how much the bank will lend.

Every payment is part interest (on the outstanding balance) and part principal. Early payments are mostly interest; later ones mostly principal, because the balance shrinks. That pattern is an amortization schedule.

In accounting, notes payable, mortgages and lease liabilities are measured at the present value of payments and then amortized this way.

## 2. Formulas and Rules

$$R = \frac{PV \times i}{1 - (1+i)^{-n}} = \frac{PV}{\text{annuity factor}}$$

$$\text{Interest}_t = \text{Balance}_{t-1} \times i \qquad \text{Principal}_t = R - \text{Interest}_t$$

- Loan journal: Dr Cash, Cr Notes payable at issue.
- Payment: Dr Interest expense, Dr Notes payable, Cr Cash.

## 3. Sample Problem

Bhairab Printing borrows $200,000 on 1 January with 36 equal monthly payments at the end of each month. The annual rate is 12% compounded monthly. Compute the payment, the interest and principal in the first two payments and the balance after payment two.

## 4. Solution

$i = 12\%/12 = 1\%$, $n = 36$. Annuity factor $= (1 - 1.01^{-36}) / 0.01 = 30.107505$.

$R = 200{,}000 / 30.107505 = \$6{,}642.86$.

Payment 1: interest $= 200{,}000 \times 1\% = 2{,}000.00$; principal $= 6{,}642.86 - 2{,}000.00 = 4{,}642.86$; balance $= 195{,}357.14$.

Payment 2: interest $= 195{,}357.14 \times 1\% = 1{,}953.57$; principal $= 4{,}689.29$; balance $= 190{,}667.85$.

| Account | Debit | Credit |
|---|---|---|
| Interest expense | 2,000.00 | |
| Notes payable | 4,642.86 | |
| Cash | | 6,642.86 |

Check: 36 x 6,642.86 = 239,142.96, so total interest is $39,142.96 (rounding differences of cents appear in the final payment).

## 5. Pitfalls

- Using 12% per month. Fix: divide by 12 first.
- Recording the whole payment as expense. Fix: split into interest and principal.
- Forgetting that the final payment is adjusted for rounding.
- Using annuity due factor for end-of-month payments.

## 6. Recall

Q: How do you find a level loan payment?
A: Divide the loan amount by the present value annuity factor.

Q: How is interest in a payment calculated?
A: Opening balance x rate per period.

Q: What happens to the interest portion over time?
A: It falls, since the balance falls.

Q: What kind of annuity is a month-end loan payment?
A: An ordinary annuity.

@@ 3 | TOPIC | Bond Valuation Practice Problem | Pricing a bond with coupon annuity and principal lump sum | MUST
## 1. Concept Explained

A bond is two promises bundled together: a stream of equal interest payments (an annuity) and a lump sum of face value at the end. Its price is the present value of both, discounted at the **market** rate, not the stated coupon rate.

If the market rate exceeds the coupon rate, buyers will pay less than face: the bond sells at a discount. If the market rate is lower, it sells at a premium. Think of a concert ticket printed with a $50 price: if everyone now values the show less, the ticket sells for less than its printed price.

The issuer records the bond at its price, then amortizes the discount or premium with the effective interest method so that interest expense equals carrying amount times the market rate.

```mermaid
flowchart TD
A["Market rate vs coupon rate"] --> B["Market higher: discount"]
A --> C["Market equal: par"]
A --> D["Market lower: premium"]
```

## 2. Formulas and Rules

$$\text{Price} = C \times \frac{1 - (1+i)^{-n}}{i} + F \times (1+i)^{-n}$$

- $C$ = coupon per period = face x stated rate / periods per year
- $F$ = face (maturity) value, $i$ = market rate per period, $n$ = total periods.
- Interest expense = carrying amount x $i$; cash interest = $C$; amortization = difference.

IFRS and US GAAP both use the effective interest method; issue costs are deducted from the carrying amount under IFRS 9 and ASC 835-30 (verify current version).

## 3. Sample Problem

Teesta Power issues 5-year bonds with a face of $100,000 and a 6% stated rate, interest paid semiannually, when the market rate is 8%. Compute the issue price, the journal entry and the first two interest periods.

## 4. Solution

$C = 100{,}000 \times 6\% / 2 = 3{,}000$. $i = 4\%$, $n = 10$.

Annuity PV $= 3{,}000 \times 8.110896 = 24{,}332.69$.

Lump sum PV $= 100{,}000 \times 0.675564 = 67{,}556.42$.

**Price = 91,889.10** (computed with unrounded factors; the two rounded parts differ by a cent), a discount of 8,110.90.

| Account | Debit | Credit |
|---|---|---|
| Cash | 91,889.10 | |
| Discount on bonds payable | 8,110.90 | |
| Bonds payable | | 100,000.00 |

Period 1: interest expense $= 91{,}889.10 \times 4\% = 3{,}675.56$; cash $= 3{,}000$; discount amortization $= 675.56$; carrying amount $= 92{,}564.66$.

Period 2: expense $= 92{,}564.66 \times 4\% = 3{,}702.59$; cash 3,000; amortization $702.59$; carrying amount $= 93{,}267.25$.

| Account | Debit | Credit |
|---|---|---|
| Interest expense | 3,675.56 | |
| Discount on bonds payable | | 675.56 |
| Cash | | 3,000.00 |

The carrying amount rises toward 100,000 by maturity.

## 5. Pitfalls

- Discounting at the coupon rate. Fix: always use the market rate for pricing.
- Using annual figures with semiannual coupons.
- Booking interest expense at the cash amount (straight-line) when the effective method is required.
- Forgetting that the discount increases total interest expense above cash paid.

## 6. Recall

Q: What does a bond price equal?
A: The present value of the coupon annuity plus the present value of face value, at the market rate.

Q: When does a bond sell at a discount?
A: When the market rate is higher than the stated coupon rate.

Q: How is effective interest expense calculated?
A: Carrying amount x market rate per period.

Q: What happens to the carrying amount of a discount bond over time?
A: It increases toward face value.
