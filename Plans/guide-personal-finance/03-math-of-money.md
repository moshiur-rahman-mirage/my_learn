@@ 1 | MODULE | Phase 3 — The Math of Money | Compound interest, rates, time value of money, inflation and real returns |
# Phase 3: The Math of Money

Every money decision is a comparison of cash at different times: pay now or in instalments, save now or spend now, take a loan or wait. This phase gives you the small set of formulas that make those comparisons exact. You have met many of them in your accounting and MBA finance courses; here they are applied to personal decisions with Rahim's numbers and short Python snippets you can run yourself.

The phase moves in three steps. **Interest and compounding** shows how money grows and how rates are quoted (and disguised). **Time value of money** converts cash between dates: present value, future value, annuities, EMIs, NPV and IRR. **Inflation and real returns** shows why a 10% return can mean you are standing still.

All calculations in this phase were checked in Python. Python prints numbers with Western grouping (2,259,374 rather than 22,59,374).

@@ 2 | MODULE | Interest and compounding | Simple vs compound interest, rate quoting and the Rule of 72 | MUST
# Interest and compounding

Interest is the price of using money over time. When interest itself starts earning interest, growth becomes exponential instead of linear, which is the single most important idea in long-term investing and the most dangerous one in debt.

This section compares simple and compound interest, explains how compounding frequency changes the true rate (APR vs effective rate), and gives you the Rule of 72 for mental maths: how fast money, prices or debts double.

@@ 3 | TOPIC | Simple vs Compound Interest | Linear vs exponential growth, with a 30-year comparison | MUST
# Simple vs Compound Interest

## 1. In Simple Words
**Analogy: a snowball rolling downhill.** A snowball picks up snow on its surface. The bigger it gets, the more surface it has, so it picks up more snow on each turn. Growth feeds itself.

| Snowball | Compound interest |
|---|---|
| Starting ball | Principal |
| Snow picked up each turn | Interest each period |
| Bigger ball, bigger surface | Interest earns interest |
| Length of the hill | Time |

With **simple interest**, you earn interest only on the original principal: growth is a straight line. With **compound interest**, each period's interest is added to the balance and earns interest too: growth is a curve that gets steeper over time. The longer the hill, the bigger the difference.

## 2. How It Works
**Simple interest:**

FV = P × (1 + r × t)

**Compound interest (compounded once a year):**

FV = P × (1 + r)^t

where P = principal, r = annual rate (as a decimal), t = years, FV = future value.

**Where you meet each:**

| Simple interest | Compound interest |
|---|---|
| Some short-term loans and deposits where interest is paid out rather than added | Reinvested deposits, investment returns, most loan and card balances |
| Profit paid out regularly (for example a savings certificate paying quarterly profit to your bank account, unless you reinvest it) | Mutual funds and stocks with reinvested dividends |

**Three drivers of compounding:**
1. **Rate**: a higher rate makes the curve steeper.
2. **Time**: the most powerful driver, because the exponent grows.
3. **Reinvestment**: interest that is withdrawn and spent stops compounding.

**The same force works against you in debt.** An unpaid credit card balance compounds monthly; the interest you don't pay this month earns interest next month.

## 3. Worked Example
BDT 1,00,000 at 10% a year:

```python
P = 100_000
rate = 0.10
for years in (1, 5, 10, 20, 30):
    simple = P * (1 + rate * years)
    compound = P * (1 + rate) ** years
    print(f"{years:>2} yrs  simple {simple:>12,.0f}  compound {compound:>12,.0f}")
```

Output:

```text
 1 yrs  simple      110,000  compound      110,000
 5 yrs  simple      150,000  compound      161,051
10 yrs  simple      200,000  compound      259,374
20 yrs  simple      300,000  compound      672,750
30 yrs  simple      400,000  compound    1,744,940
```

After one year they are equal. After 30 years, compounding produces BDT 17,44,940, more than four times the simple-interest result. Of that, BDT 16,44,940 is interest, and most of it was earned in the last decade.

**For Rahim:** at 28 he has 30+ working years ahead. Money he invests now has the longest hill. BDT 1,00,000 invested at 28 is worth far more by 58 than the same amount invested at 38 (2.59 lakh vs 6.73 lakh vs 17.45 lakh for 10, 20 and 30 years at 10%).

## 4. Pitfalls
- **Thinking linearly.** People expect 30 years to be "three times 10 years". It is about 6.7 times here. Fix: always use the exponent.
- **Withdrawing returns.** Spent interest doesn't compound. Fix: reinvest income on long-term money.
- **Ignoring compounding in debt.** Unpaid interest snowballs too. Fix: treat compounding debt as an emergency.
- **Assuming steady returns.** Real markets don't pay 10% every year. Fix: use compounding as an average model, not a promise.
- **Waiting to start.** Each delayed year removes the final, biggest year of growth. Fix: start small, now.

## 5. Try It
1. Run the code above with 8% and with 12%. How much bigger is the 30-year result at 12% than at 8%?
2. Without code: does BDT 50,000 at 10% simple interest for 6 years beat BDT 50,000 at 9% compound for 6 years?

<details><summary>Answer</summary>
1. At 8%: about 10,06,266. At 12%: about 29,95,992. Roughly three times bigger from a 4-point higher rate.
2. Simple: 50,000 × 1.6 = 80,000. Compound: 50,000 × 1.09^6 ≈ 83,855. Compound wins despite the lower rate.
</details>

## 6. Recall
Q: What is the formula for compound interest compounded annually?
A: FV = P × (1 + r)^t.

Q: What is the key difference between simple and compound interest?
A: Simple interest is earned only on principal; compound interest is also earned on past interest.

Q: Which driver of compounding is most powerful over long periods?
A: Time, because it sits in the exponent.

Q: How does compounding affect credit card debt?
A: Unpaid interest is added to the balance and itself charged interest, so the debt grows faster.

@@ 3 | TOPIC | Compounding Frequency, APR and Effective Rate | How quoted rates hide the true cost or return | MUST
# Compounding Frequency, APR and Effective Rate

## 1. In Simple Words
**Analogy: watering a plant.** A litre of water a week given all at once, or split into a cup each day, totals the same, but the plant absorbs and grows differently. With money, splitting the rate into more frequent pieces means interest starts earning interest sooner.

| Watering | Interest |
|---|---|
| Total water per week | Quoted annual rate (APR, nominal rate) |
| How often you water | Compounding frequency |
| How much the plant actually grows | Effective annual rate (EAR) |

A **nominal rate** or **APR** is the annual rate as quoted. The **effective annual rate (EAR)** is what you actually earn or pay in a year once compounding is included. The more often interest compounds, the higher the EAR. Lenders like quoting the lower number; savers should compare EARs.

## 2. How It Works
**Effective annual rate:**

EAR = (1 + APR / m)^m − 1

where m = compounding periods per year (1 annual, 4 quarterly, 12 monthly, 365 daily).

**Future value with m periods a year:**

FV = P × (1 + APR / m)^(m × t)

**BDT 1,00,000 at 12% APR for 5 years:**

| Compounding | m | Future value (BDT) | EAR |
|---|---|---|---|
| Annual | 1 | 1,76,234 | 12.00% |
| Quarterly | 4 | 1,80,611 | 12.55% |
| Monthly | 12 | 1,81,670 | 12.68% |
| Daily | 365 | 1,82,194 | 12.75% |

The jump from annual to monthly matters; monthly to daily adds little.

**Common traps in quoted rates:**
- **Monthly rates.** "Only 2% a month" sounds small. As an EAR: (1.02)^12 − 1 = 26.82%.
- **Flat rates.** Some lenders charge interest on the *original* loan amount for the whole term, even though you repay principal each month. A "10% flat" loan costs much more than 10% on a reducing balance; its effective rate is roughly double for typical terms (see *Loans and Amortization*).
- **Fees.** Processing fees, insurance and "documentation charges" raise the true cost above the quoted rate. Compute the IRR of the real cash flows (see *NPV and IRR*).

**Rule of thumb:** compare loans by EAR including fees, compare deposits by EAR after tax.

## 3. Worked Example
**Rahim's credit card.** His card statement shows an annual rate of 24% (illustrative; card rates in Bangladesh are subject to Bangladesh Bank rules and caps that change — verify current rules), charged monthly.

- Monthly rate = 24% ÷ 12 = 2%
- EAR = (1 + 0.02)^12 − 1 = 1.2682 − 1 = **26.82%**

On a BDT 1,20,000 balance left unpaid for a year, interest is about 1,20,000 × 26.82% = **BDT 32,190**, not the BDT 28,800 that "24%" suggests.

**His personal loan.** Quoted at 13% a year on a reducing balance, monthly. EAR = (1 + 0.13/12)^12 − 1 = **13.80%**.

**Comparing two FDRs.** Bank A offers 9.5% compounded quarterly; Bank B offers 9.6% paid annually.
- A: (1 + 0.095/4)^4 − 1 = 9.84%
- B: 9.60%
Bank A pays more despite the lower headline rate (assuming you reinvest the quarterly interest and both banks are equally sound).

## 4. Pitfalls
- **Comparing APRs with different frequencies.** Fix: convert everything to EAR.
- **Believing monthly rates are small.** Fix: compound them to a yearly figure: 2% a month is 26.8% a year.
- **Ignoring flat-rate quotes.** Fix: ask whether interest is on a reducing balance; if flat, compute the effective rate.
- **Forgetting fees.** Fix: include every charge in the cash flows and compute the true rate.
- **Comparing deposits before tax.** Fix: apply source tax to interest before comparing (Phase 9).

## 5. Try It
1. A lender charges 1.5% a month. What is the EAR?
2. Which is better for a saver: 10% compounded monthly or 10.4% compounded annually?

<details><summary>Answer</summary>
1. (1.015)^12 − 1 ≈ 19.56%.
2. 10% monthly: (1 + 0.10/12)^12 − 1 ≈ 10.47%, slightly better than 10.4% annual.
</details>

## 6. Recall
Q: What is the formula for the effective annual rate?
A: EAR = (1 + APR/m)^m − 1, where m is the number of compounding periods per year.

Q: What is the EAR of 2% a month?
A: About 26.82% a year.

Q: Why is a "flat rate" loan more expensive than it looks?
A: Interest is charged on the original amount for the whole term, even as you repay principal.

Q: How should you compare loan offers?
A: By effective annual rate including all fees.

@@ 3 | TOPIC | The Rule of 72 | Doubling time for money, prices and debt in your head | MUST
# The Rule of 72

## 1. In Simple Words
**Analogy: a speed-and-distance shortcut.** Drivers know that at 60 km/h you cover a kilometre a minute. It isn't a full physics calculation, but it's close enough to plan a trip.

| Driving shortcut | Rule of 72 |
|---|---|
| Speed | Growth or interest rate |
| Time to cover a set distance | Years to double |
| Quick mental estimate | 72 ÷ rate |

The **Rule of 72** says money growing at r% a year doubles in about 72 ÷ r years. It works for anything compounding: investments, debts, prices under inflation, even population.

## 2. How It Works
**Rule:** doubling time ≈ 72 ÷ (rate in percent)

**Exact formula:** doubling time = ln(2) ÷ ln(1 + r)

**How accurate is it?**

| Rate | Rule of 72 | Exact years |
|---|---|---|
| 6% | 12.0 | 11.90 |
| 8% | 9.0 | 9.01 |
| 9% | 8.0 | 8.04 |
| 12% | 6.0 | 6.12 |
| 24% | 3.0 | 3.22 |

It is most accurate around 6–10% and drifts at high rates. Variants: the Rule of 70 or 69.3 is slightly better for low rates and continuous compounding. 72 is popular because it divides evenly by 2, 3, 4, 6, 8, 9 and 12.

**Reverse use:** the rate needed to double in t years ≈ 72 ÷ t. To double money in 6 years you need about 12% a year.

**Four uses:**
1. **Investments:** at 10%, money doubles roughly every 7.2 years, so it grows about 16 times in 29 years (four doublings).
2. **Inflation:** at 9% inflation, prices double in about 8 years. Your money's purchasing power halves in the same time.
3. **Debt:** an unpaid balance at 24% doubles in about 3 years.
4. **Too-good-to-be-true offers:** "We double your money in 12 months" means about 72% a year. Legitimate low-risk investments don't do that (see *Ponzi Schemes, MLM and Investment Scams*).

## 3. Worked Example
**Rahim at 28, thinking about age 64** (36 years):
- At 8% a year: doubles every 9 years → 4 doublings → 2^4 = **16 times**. BDT 1 lakh becomes about BDT 16 lakh.
- At 12% a year: doubles every 6 years → 6 doublings → 2^6 = **64 times**. BDT 1 lakh becomes about BDT 64 lakh.

A 4-point difference in return produces four times more money over 36 years. This is why fees and returns matter so much (see *Fees and Cost Drag*).

**Inflation check.** If inflation in Bangladesh runs around 9% (recent years have been near or above that level; verify current figures with Bangladesh Bureau of Statistics), the rent and grocery bill Rahim pays today (BDT 39,000 together) would be about BDT 78,000 in 8 years and BDT 1,56,000 in 16 years.

**His card.** BDT 1,20,000 left untouched at 24% would roughly double to BDT 2,40,000 in about 3 years.

## 4. Pitfalls
- **Using it at very high rates.** At 50% or more the error grows. Fix: use the exact formula for big rates.
- **Applying it to non-compounding growth.** Simple interest doesn't double on this schedule. Fix: use it only for compounding.
- **Forgetting it works on prices.** Fix: apply it to inflation when planning long goals.
- **Forgetting it works on debt.** Fix: run it on any unpaid balance.
- **Mistaking "doubling" offers for good deals.** Fix: convert the claim into a yearly rate and compare with safe returns.

## 5. Try It
1. Inflation is 6%. How long until prices double? How long until they quadruple?
2. A scheme promises to double money in 18 months. What annual rate is that roughly?

<details><summary>Answer</summary>
1. About 12 years to double, 24 years to quadruple.
2. 72 ÷ 1.5 = about 48% a year (exact: about 59%). Far above any safe return, a strong red flag.
</details>

## 6. Recall
Q: What does the Rule of 72 estimate?
A: The number of years for something compounding at r% a year to double: 72 ÷ r.

Q: At 9% inflation, how long until prices double?
A: About 8 years.

Q: How do you use the Rule of 72 in reverse?
A: The rate needed to double in t years is about 72 ÷ t.

Q: Where is the Rule of 72 least accurate?
A: At high rates, where the exact formula ln(2) ÷ ln(1 + r) should be used.

@@ 2 | MODULE | Time value of money | Present and future value, annuities and EMIs, NPV and IRR | MUST
# Time value of money

A taka today is worth more than a taka next year, because today's taka can be invested, and because inflation shrinks tomorrow's taka. Time value of money (TVM) is the toolkit for moving cash between dates so you can compare them fairly.

This section covers the four building blocks you'll use for the rest of the plan: present and future value of a single sum, annuities (regular payments such as SIPs and EMIs), and NPV and IRR for comparing whole decisions, such as an instalment offer or an MBA.

@@ 3 | TOPIC | Present Value and Future Value | Moving a single sum between dates with a discount rate | MUST
# Present Value and Future Value

## 1. In Simple Words
**Analogy: a currency exchange across time.** Just as you convert USD to BDT at an exchange rate, you convert "money in 5 years" to "money today" at a discount rate.

| Currency exchange | Time value of money |
|---|---|
| USD and BDT | Future taka and today's taka |
| Exchange rate | Discount rate (your required return) |
| Converting before comparing | Finding present value before comparing options |

**Future value (FV)** answers: "What will today's money grow to?" **Present value (PV)** answers: "What is a future amount worth today?" You can only compare money at the same date, so you move everything to one date first.

## 2. How It Works
**Future value of a single sum:**

FV = PV × (1 + r)^n

**Present value of a single sum:**

PV = FV ÷ (1 + r)^n

where r is the rate per period and n the number of periods.

**Choosing the discount rate r.** It is the return you could earn elsewhere at similar risk (the opportunity cost):

| Decision | Reasonable r |
|---|---|
| Comparing guaranteed payments | A safe deposit or government savings rate |
| Valuing a goal you'll fund with a balanced portfolio | The portfolio's expected return |
| Valuing a risky investment | A higher rate, reflecting the risk |

**Key relationships:**
- Higher rate → lower present value of future money.
- Longer time → lower present value.
- Discounting is compounding run backwards.

**Solving for other variables:**
- Required rate: r = (FV ÷ PV)^(1/n) − 1
- Required time: n = ln(FV ÷ PV) ÷ ln(1 + r)

## 3. Worked Example
**Goal: Rahim wants BDT 10,00,000 for a flat down payment in 5 years.** How much would he need to invest today, as a lump sum?

At 10%: PV = 10,00,000 ÷ 1.10^5 = 10,00,000 ÷ 1.6105 = **BDT 6,20,921**
At 8%: PV = 10,00,000 ÷ 1.08^5 = **BDT 6,80,583**

A lower expected return means he needs to start with more.

**Comparing two offers.** A relative offers to repay a BDT 2,00,000 loan from Rahim as either (a) BDT 2,00,000 now or (b) BDT 3,00,000 in 5 years. If Rahim can safely earn 9% a year:
- PV of (b) = 3,00,000 ÷ 1.09^5 = 3,00,000 ÷ 1.5386 = **BDT 1,94,980**
- (a) is worth 2,00,000 today, slightly more than (b). Ignoring family considerations and the risk that the later payment doesn't arrive, (a) wins.

**Required rate check.** If BDT 3,00,000 grows to BDT 5,48,412 in 7 years, the implied rate is (5,48,412 ÷ 3,00,000)^(1/7) − 1 = **9%**.

## 4. Pitfalls
- **Comparing amounts at different dates directly.** BDT 3 lakh in 5 years is not "more" than BDT 2 lakh today without discounting. Fix: move both to the same date.
- **Picking an unrealistic discount rate.** Too high flatters lump sums today; too low flatters future payments. Fix: use the return of a real alternative of similar risk.
- **Mixing periods.** A yearly rate with monthly periods gives nonsense. Fix: match rate and period.
- **Ignoring risk.** A promised future payment may not arrive. Fix: use a higher rate for riskier promises.
- **Forgetting inflation.** A future BDT 10 lakh buys less. Fix: inflate goal costs first (see *Inflation and Purchasing Power*).

## 5. Try It
1. What is BDT 5,00,000 received in 3 years worth today at 10%?
2. You have BDT 2,00,000 and want BDT 4,00,000 in 8 years. What annual return do you need?

<details><summary>Answer</summary>
1. 5,00,000 ÷ 1.331 ≈ BDT 3,75,657.
2. 2^(1/8) − 1 ≈ 9.05% a year (the Rule of 72 gives 72 ÷ 8 = 9%).
</details>

## 6. Recall
Q: What is the formula for present value of a single future amount?
A: PV = FV ÷ (1 + r)^n.

Q: What should the discount rate represent?
A: The return you could earn on an alternative with similar risk (your opportunity cost).

Q: What happens to present value when the discount rate rises?
A: It falls, because future money is worth less relative to today.

Q: Why must amounts be moved to the same date before comparing?
A: Money at different dates has different value because of returns and inflation.

@@ 3 | TOPIC | Annuities, SIPs and the EMI Formula | Regular payments: growing a monthly investment and repaying a loan | MUST
# Annuities, SIPs and the EMI Formula

## 1. In Simple Words
**Analogy: filling a bucket with a steady drip, versus draining it.** A drip that adds a fixed cup every day fills the bucket over time. A loan works the other way: the bank hands you a full bucket and you refill its tank a cup at a time.

| Bucket | Finance |
|---|---|
| Fixed cup each day | Fixed monthly payment |
| Filling an empty bucket | SIP (systematic investment plan): future value of an annuity |
| Repaying a full bucket you were given | Loan EMI: present value of an annuity |

An **annuity** is a series of equal payments at regular intervals. Two everyday uses: a monthly investment (SIP or DPS) growing toward a goal, and an EMI (equated monthly instalment) repaying a loan.

## 2. How It Works
Let PMT = payment per period, i = rate per period (annual rate ÷ 12 for monthly), n = number of payments. Payments at the end of each period:

**Future value of an annuity (growing a SIP):**

FV = PMT × [(1 + i)^n − 1] ÷ i

**Payment needed to reach a goal:**

PMT = FV × i ÷ [(1 + i)^n − 1]

**Present value of an annuity (what a stream of payments is worth today):**

PV = PMT × [1 − (1 + i)^−n] ÷ i

**EMI (rearranging PV for PMT):**

EMI = P × i × (1 + i)^n ÷ [(1 + i)^n − 1]

where P is the loan principal.

**Annuity due:** if payments are at the start of each period (common for a DPS paid at the start of the month), multiply FV or PV by (1 + i).

## 3. Worked Example
```python
def fv_sip(monthly, annual_rate, years):
    i = annual_rate / 12
    n = years * 12
    return monthly * ((1 + i) ** n - 1) / i

def pmt_for_goal(goal, annual_rate, years):
    i = annual_rate / 12
    n = years * 12
    return goal * i / ((1 + i) ** n - 1)

print(f"SIP 10,000 for 30 yrs: {fv_sip(10_000, 0.10, 30):,.0f}")
print(f"SIP 10,000 for 20 yrs: {fv_sip(10_000, 0.10, 20):,.0f}")
print(f"Monthly for 10 lakh in 5 yrs at 8%: {pmt_for_goal(1_000_000, 0.08, 5):,.0f}")
```

Output:

```text
SIP 10,000 for 30 yrs: 22,604,879
SIP 10,000 for 20 yrs: 7,593,688
Monthly for 10 lakh in 5 yrs at 8%: 13,610
```

**Reading it with Rahim:**
- BDT 10,000 a month at an assumed 10% for 30 years (age 28 to 58) grows to about **BDT 2.26 crore**. He would put in only BDT 36 lakh.
- Starting 10 years later (20 years of payments) gives about **BDT 76 lakh**, a third as much, from contributions only one-third smaller (24 lakh).
- Phase 1 suggested he could reach BDT 25,000 a month of savings with the save-half-of-raises rule. At 10% for 25 years that grows to about **BDT 3.32 crore** in nominal terms (before inflation, see *Real vs Nominal Returns*).

**His personal loan EMI:** P = 4,00,000, i = 0.13 ÷ 12 = 0.010833, n = 36.
EMI = 4,00,000 × 0.010833 × 1.010833^36 ÷ (1.010833^36 − 1) = **BDT 13,478**.
Total paid = 13,478 × 36 = BDT 4,85,193, so total interest is about **BDT 85,193**.

## 4. Pitfalls
- **Using the annual rate as the monthly rate.** Fix: divide by 12 (and the number of years by multiplying by 12).
- **Assuming the projected return is guaranteed.** Market SIPs don't earn a fixed 10%. Fix: run conservative, middle and optimistic cases.
- **Ignoring inflation in big future numbers.** BDT 2.26 crore in 30 years buys far less than today. Fix: use real returns for goal planning.
- **Comparing EMIs instead of total cost.** A longer tenure lowers the EMI but raises total interest. Fix: compare total paid.
- **Forgetting annuity-due timing.** Fix: multiply by (1 + i) if payments are at the start of the period.

## 5. Try It
1. Using the EMI formula, compute the EMI on BDT 4,00,000 at 13% for 60 months. How much more total interest is that than the 36-month loan?
2. How much a month must you invest at 9% to have BDT 5,00,000 in 3 years?

<details><summary>Answer</summary>
1. EMI ≈ BDT 9,101; total paid ≈ 5,46,074; interest ≈ 1,46,074, about BDT 60,900 more than the 36-month loan.
2. i = 0.0075, n = 36: PMT = 5,00,000 × 0.0075 ÷ (1.0075^36 − 1) ≈ BDT 12,150.
</details>

## 6. Recall
Q: What is an annuity?
A: A series of equal payments made at regular intervals, such as a SIP or a loan EMI.

Q: What is the future value of an annuity formula?
A: FV = PMT × [(1 + i)^n − 1] ÷ i, with i the rate per period.

Q: What is the EMI formula?
A: EMI = P × i × (1 + i)^n ÷ [(1 + i)^n − 1].

Q: Why does a longer loan tenure cost more even though the EMI is lower?
A: Interest accrues for more months, so total interest paid rises.

@@ 3 | TOPIC | NPV and IRR for Personal Decisions | Valuing instalment offers, courses and other cash-flow decisions | SHOULD
# NPV and IRR for Personal Decisions

## 1. In Simple Words
**Analogy: a cricket player's net run rate.** A team's net run rate sums up a whole tournament of runs scored and conceded into one number you can rank on. NPV does the same for a decision: it sums all money in and out, adjusted for timing, into one number.

| Net run rate | NPV and IRR |
|---|---|
| Runs scored and conceded | Cash inflows and outflows |
| Overs played | Time periods |
| One number to rank teams | NPV: one number to judge a decision |
| The break-even run rate | IRR: the rate at which NPV is exactly zero |

**NPV (net present value)** is the sum of all cash flows of a decision, each discounted to today. Positive NPV means the decision beats your alternative. **IRR (internal rate of return)** is the discount rate that makes NPV zero, the decision's own built-in return (or cost, for a loan).

## 2. How It Works
**NPV:**

NPV = CF0 + CF1 ÷ (1 + r) + CF2 ÷ (1 + r)^2 + ... + CFn ÷ (1 + r)^n

Sign convention: money you receive is positive, money you pay is negative.

**Decision rules:**

| Tool | Rule |
|---|---|
| NPV at your discount rate | > 0: accept; < 0: reject |
| IRR of an investment | Accept if IRR > your required return |
| IRR of a loan or instalment plan | It is the true interest cost; compare with other borrowing |

**Personal uses:**
- "0% EMI" or instalment offers versus a cash discount.
- Paying for a course or degree against expected salary gains.
- Rent vs buy, solar panels, a generator: upfront cost vs savings over time.
- Comparing insurance policies with savings components (Phase 5).

**Caveat:** IRR can mislead with unusual cash-flow patterns (several sign changes) or when comparing projects of different sizes. NPV is the more reliable rule; IRR is the more intuitive one.

## 3. Worked Example
```python
def npv(rate, cashflows):
    """cashflows[0] happens now, cashflows[t] at the end of period t."""
    return sum(cf / (1 + rate) ** t for t, cf in enumerate(cashflows))

def irr(cashflows, low=-0.99, high=1.0, tol=1e-7):
    """Find the rate where NPV = 0 by bisection (assumes one sign change)."""
    for _ in range(200):
        mid = (low + high) / 2
        if npv(low, cashflows) * npv(mid, cashflows) <= 0:
            high = mid
        else:
            low = mid
        if high - low < tol:
            break
    return (low + high) / 2

# Laptop: take 1,20,000 now, then repay 10,800 a month for 12 months
laptop = [120_000] + [-10_800] * 12
m = irr(laptop)
print(f"Monthly rate: {m:.4%}  Yearly (APR): {m*12:.2%}  Effective: {(1+m)**12-1:.2%}")

# Executive MBA: pay 2,00,000 now and in a year, then earn 1,80,000 more a year for 10 years
mba = [-200_000, -200_000] + [180_000] * 10
print(f"MBA NPV at 10%: {npv(0.10, mba):,.0f}")
print(f"MBA IRR: {irr(mba):.2%}")
```

Output:

```text
Monthly rate: 1.2043%  Yearly (APR): 14.45%  Effective: 15.45%
MBA NPV at 10%: 623,656
MBA IRR: 36.36%
```

**The laptop.** A shop offers Rahim a laptop for BDT 1,20,000 cash or a "no interest" plan of 12 × BDT 10,800 (BDT 1,29,600). Treating the instalment plan as a loan of 1,20,000, its IRR shows a true cost of about **15.45% effective a year**. "No interest" really means the interest is built into the price. If he has the cash (from a sinking fund), paying cash is cheaper.

**The MBA.** An executive MBA costs BDT 2,00,000 a year for two years, and Rahim estimates it raises his income by BDT 1,80,000 a year for the following 10 years. At a 10% discount rate, NPV is about **BDT 6.24 lakh**, and IRR is about **36%**. On these assumptions it is a strong investment. The real uncertainty is the salary gain, so he should test a pessimistic case too (try it below).

## 4. Pitfalls
- **Believing "0% interest" labels.** The cost may hide in the price or fees. Fix: compare with the cash price and compute IRR.
- **Wrong signs.** Mixing up inflows and outflows flips the answer. Fix: money in = positive, money out = negative, from your point of view.
- **Optimistic inputs.** NPV is only as good as the cash-flow estimates. Fix: run pessimistic, base and optimistic cases.
- **Relying on IRR alone.** It can mislead for irregular flows or different sizes. Fix: check NPV too.
- **Ignoring non-money factors.** Fix: use NPV as one input, alongside risk, time and personal goals.

## 5. Try It
1. Rerun the MBA with a salary gain of only BDT 70,000 a year. Is NPV at 10% still positive?
2. A phone costs BDT 60,000 cash or 6 monthly payments of BDT 10,500. Is the instalment plan cheap credit?

<details><summary>Answer</summary>
1. NPV ≈ +9,200 at 10%, barely positive; the IRR falls to about 10.5%. The decision depends heavily on the salary assumption.
2. Total 63,000. The monthly IRR is about 1.41%, roughly 16.9% APR or 18.3% effective. Not cheap.
</details>

## 6. Recall
Q: What is NPV?
A: The sum of all cash flows of a decision, each discounted to today at your required rate.

Q: What is IRR?
A: The discount rate that makes a decision's NPV equal to zero, its built-in return or cost.

Q: How can NPV/IRR expose a "0% EMI" offer?
A: Compare it with the cash price; the IRR of the instalments shows the hidden interest rate.

Q: When is NPV more reliable than IRR?
A: When cash flows change sign more than once or when comparing decisions of different sizes.

@@ 2 | MODULE | Inflation and real returns | Purchasing power, personal inflation and nominal vs real returns | MUST
# Inflation and real returns

Inflation is the quiet tax on money that sits still. If prices rise 9% a year and your deposit earns 9% before tax, you are not growing, you are treading water, and after tax you are sinking.

This section explains how inflation erodes purchasing power, why your personal inflation rate may differ from the official one, and how to convert nominal returns into real returns with the Fisher equation. These ideas underpin every goal and retirement calculation later in the plan.

@@ 3 | TOPIC | Inflation and Purchasing Power | How rising prices shrink money, and measuring personal inflation | MUST
# Inflation and Purchasing Power

## 1. In Simple Words
**Analogy: a slowly leaking balloon.** The balloon still looks like the same balloon, but each day it holds a little less air. A BDT 1,000 note still says 1,000, but each year it buys a little less.

| Leaking balloon | Inflation |
|---|---|
| Air inside | What your money can buy |
| The leak | Rising prices |
| Same balloon, less air | Same taka, less purchasing power |
| Pumping air in | Earning returns above inflation |

**Inflation** is the general rise in prices over time. **Purchasing power** is how much a unit of money can buy. When inflation is 9%, BDT 1,00,000 held as cash for a year buys only what about BDT 91,743 buys today, and after 10 years only what about BDT 42,000 buys today.

## 2. How It Works
**Future price of something:**

future price = today's price × (1 + inflation)^n

**Purchasing power of money held as cash:**

real value = amount ÷ (1 + inflation)^n

**How inflation is measured.** The Bangladesh Bureau of Statistics (BBS) publishes the Consumer Price Index (CPI), which tracks a basket of goods and services. Inflation is the percentage change in the CPI, usually reported year on year, with food and non-food components. Recent years have seen inflation in Bangladesh around or above 9% (verify current figures with BBS and Bangladesh Bank).

**Personal inflation** differs from the official rate because your basket differs:

| Spending item | Share of Rahim's spending | His experience |
|---|---|---|
| Rent | Large | Dhaka rents often rise faster than average at renewal |
| Food | Medium | Follows food inflation closely |
| Gadgets | Small | Can be steady or fall in local terms, but import costs rise with taka depreciation |
| Education, health | Rising with age | Often rise faster than general CPI |

**Inflation and the exchange rate.** When the taka depreciates against the dollar, imported goods (electronics, fuel, many medicines, foreign education) become more expensive in BDT. This matters for goals priced in dollars, such as studying abroad.

**Who wins and loses:**
- Losers: holders of cash and low-rate deposits; people on fixed incomes.
- Winners: borrowers with fixed-rate loans (they repay with cheaper taka), owners of assets that rise with prices.

## 3. Worked Example
**Purchasing power of BDT 1,00,000 at 9% inflation:**
- After 5 years: 1,00,000 ÷ 1.09^5 = **BDT 64,993** in today's money.
- After 10 years: 1,00,000 ÷ 1.09^10 = **BDT 42,241** in today's money.

**Rahim's monthly living cost.** His essential spending without the loan EMI is about BDT 67,000. At 9% inflation:
- In 10 years: 67,000 × 1.09^10 = 67,000 × 2.3674 = **BDT 1,58,613** a month for the same lifestyle.

So a salary that "feels big" today needs to more than double in a decade just to stand still.

**Personal inflation estimate.** Rahim weights his basket: rent 37% rising 10%, food 21% rising 9%, parents 22% (he raises support with prices, 9%), other 20% rising 7%. Weighted personal inflation ≈ 0.37×10 + 0.21×9 + 0.22×9 + 0.20×7 = 3.70 + 1.89 + 1.98 + 1.40 = **8.97%**.

## 4. Pitfalls
- **Thinking cash is "safe".** It is safe from market drops, not from inflation. Fix: hold only emergency and short-term money in cash.
- **Planning goals in today's prices.** A BDT 20 lakh goal in 10 years needs about 47 lakh at 9%. Fix: inflate goal costs first.
- **Assuming official CPI matches your life.** Fix: estimate personal inflation from your own tracked spending.
- **Ignoring currency depreciation for dollar goals.** Fix: plan foreign-currency goals in that currency and add exchange-rate risk.
- **Panicking about one high month.** Fix: plan with a long-run average rate and a cushion.

## 5. Try It
1. Your monthly costs are BDT 50,000. At 8% inflation, what will the same lifestyle cost in 15 years?
2. Estimate your personal inflation using three or four weighted categories from your tracked spending.

<details><summary>Answer</summary>
1. 50,000 × 1.08^15 ≈ 50,000 × 3.172 ≈ BDT 1,58,608 a month.
</details>

## 6. Recall
Q: What is purchasing power?
A: How much a unit of money can buy; inflation reduces it.

Q: How do you compute a future price under inflation?
A: Today's price × (1 + inflation)^n.

Q: Why can your personal inflation differ from the official CPI?
A: Your spending basket (rent, education, health, imports) has different weights from the CPI basket.

Q: Who tends to gain from inflation?
A: Borrowers with fixed-rate loans and owners of assets whose prices rise with inflation.

@@ 3 | TOPIC | Real vs Nominal Returns | The Fisher equation, after-tax real returns and why deposits can lose money | MUST
# Real vs Nominal Returns

## 1. In Simple Words
**Analogy: walking up a down escalator.** You walk at a certain speed (your return), but the escalator moves down (inflation). Your real progress is your speed minus the escalator's.

| Down escalator | Investing |
|---|---|
| Your walking speed | Nominal return |
| Escalator speed down | Inflation |
| Progress relative to the building | Real return |
| Carrying a heavy bag | Taxes and fees, which slow you further |

The **nominal return** is the percentage your money grows in taka. The **real return** is the growth in what your money can buy, after inflation. Real returns are what actually build wealth.

## 2. How It Works
**Exact (Fisher) equation:**

1 + real = (1 + nominal) ÷ (1 + inflation)

**Approximation** (fine for low rates):

real ≈ nominal − inflation

**After-tax real return** (the one that matters):
1. After-tax nominal = nominal × (1 − tax rate on the return)
2. Real = (1 + after-tax nominal) ÷ (1 + inflation) − 1

Note that tax is charged on the *nominal* return, including the part that only compensates for inflation. That makes taxes heavier in real terms than they look.

**Typical behaviour of asset classes over long periods** (global historical patterns, not forecasts):

| Asset | Real return tendency | Comment |
|---|---|---|
| Cash and savings accounts | Around zero or negative | Loses to inflation in high-inflation periods |
| Fixed deposits, savings certificates | Small positive to negative, depending on rate vs inflation | Varies with the rate cycle |
| Bonds | Small positive over long periods | Hurt by unexpected inflation |
| Stocks (broad market) | Higher over long periods, very volatile | Businesses can raise prices with inflation |
| Gold | Roughly keeps pace over very long periods, with long flat stretches | Pays no income |

**Use real returns for long-term planning.** If you project with real returns, results come out in today's taka, which are easier to understand.

## 3. Worked Example
Rahim compares three options with inflation at 9% (all rates illustrative; deposit rates and source tax rates change — verify current rules with your bank and NBR):

**Option A: FDR at 10% nominal, 10% tax deducted at source on interest**
- After-tax nominal: 10% × 0.90 = 9.00%
- Real: 1.09 ÷ 1.09 − 1 = **0.00%**. He stands still.

**Option B: a savings product at 12% nominal, 10% source tax**
- After-tax nominal: 12% × 0.90 = 10.80%
- Real: 1.108 ÷ 1.09 − 1 = **1.65%** (approximation 10.8 − 9 = 1.8%)

**Option C: savings account at 4%, tax 10%**
- After-tax nominal: 3.6%
- Real: 1.036 ÷ 1.09 − 1 = **−4.95%**. He loses about 5% of purchasing power a year.

**Long-term planning.** In *Annuities, SIPs and the EMI Formula*, BDT 25,000 a month at 10% nominal grew to about BDT 3.32 crore in 25 years. At 9% inflation the real return is only 0.92%, so in today's money it is worth only about BDT 38 lakh (3.32 crore ÷ 1.09^25). His contributions would rise with his income over time, but the lesson stands. If he earns 12% nominal, the real return is about 2.75% a year. Real returns in Bangladesh are thin when inflation is high, which is why diversifying across assets and minimising taxes and fees matters (Phase 6).

## 4. Pitfalls
- **Celebrating nominal returns.** 10% in a 9% inflation world is 1%. Fix: always subtract inflation.
- **Ignoring tax on the inflation part.** Fix: compute after-tax first, then adjust for inflation.
- **Using the approximation at high rates.** Fix: use the exact Fisher equation when rates are high.
- **Mixing nominal and real.** Projecting with nominal returns but today's goal costs overstates success. Fix: use real returns with today's prices, or nominal returns with inflated goals, never a mix.
- **Assuming past real returns repeat.** Fix: use conservative assumptions.

## 5. Try It
1. A deposit pays 9% nominal, tax on interest is 10%, inflation is 7%. What is the after-tax real return?
2. Why can an investor "lose money" in a deposit whose balance grows every year?

<details><summary>Answer</summary>
1. After-tax nominal = 8.1%. Real = 1.081 ÷ 1.07 − 1 ≈ 1.03%.
2. If the after-tax growth is below inflation, the balance buys less each year even though the number grows.
</details>

## 6. Recall
Q: What is the Fisher equation?
A: 1 + real return = (1 + nominal return) ÷ (1 + inflation).

Q: Why are taxes heavier in real terms than they look?
A: Tax is charged on the nominal return, including the part that merely compensates for inflation.

Q: What is Rahim's real return on a 10% FDR with 10% tax and 9% inflation?
A: Zero: the after-tax 9% exactly matches inflation.

Q: What rule should you follow when mixing nominal and real numbers in plans?
A: Use real returns with today's prices, or nominal returns with inflated costs, never a mix.
