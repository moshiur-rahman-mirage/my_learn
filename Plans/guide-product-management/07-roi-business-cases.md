@@ 1 | MODULE | Phase 6 - ROI and Business Cases | Money maths for product decisions: NPV, payback, IRR, ROI and building the case | MUST
# Phase 6: ROI and Business Cases

Executives fund products when the numbers make sense. A technical leader who can build a clear, honest business case, with the arithmetic checked, gets projects funded and spots weak ideas early. This phase covers the time value of money, NPV, payback, IRR, ROI, how to write and stress-test a business case, and the build-versus-buy comparison.

All money figures are in BDT million for the ShopSetu **mobile payments module** unless stated: an upfront investment of 24 at time 0, then net benefits per year of 6, 10, 13, 14 and 14 over five years. These are illustrative assumptions. Every calculation in this phase was checked with Python.

```mermaid
flowchart LR
    A["Time value of money and NPV"] --> B["Payback and IRR"]
    B --> C["ROI and benefit-cost"]
    C --> D["Business case and sensitivity"]
    D --> E["Build versus buy"]
```

**Prerequisites:** Phases 1 to 5; school-level algebra.

@@ 2 | MODULE | The money maths | Discounting, NPV, payback and IRR | MUST
# The money maths

**Shared analogy: a fruit tree.** BDT 100 today can be planted (invested) and grow, so BDT 100 received in three years is worth less than BDT 100 now. Valuing future money in today's terms is the foundation of every investment decision.

@@ 3 | TOPIC | Time Value of Money and Net Present Value (NPV) | Why future cash is worth less, and how to add it up | MUST
# Time Value of Money and Net Present Value (NPV)

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
If someone offers you BDT 100 now or BDT 100 in three years, you take it now: you can save it, invest it, or avoid inflation and risk. To compare cash from different dates, shrink future amounts to "today's money" with a discount rate. Add everything up; if the total is above zero, the project creates value.

## 2. How It Works
**Present value (PV)** of an amount $C_t$ received at the end of year $t$ with discount rate $r$:

$$PV = \frac{C_t}{(1+r)^t}$$

**Net present value:**

$$NPV = \sum_{t=0}^{n} \frac{C_t}{(1+r)^t}$$

with $C_0$ typically negative (investment).

**Discount rate:** reflects the cost of capital and risk. Companies use a hurdle rate (for example 10 to 15 percent; set by your finance team, not by this note). Riskier projects use higher rates. Use a rate in real or nominal terms consistently with the cash flows.

**Decision rule:** NPV greater than 0 means accept (it earns more than the required return); choose the highest NPV among mutually exclusive options.

**Timing convention:** end-of-year cash flows are the simplest; mid-year convention is more accurate but less common in quick cases.

**What to include:** incremental cash flows only: extra revenue or savings, extra costs (people, hosting, support, marketing), taxes if relevant, working capital. **Exclude** sunk costs (money already spent). Include opportunity cost where relevant.

**Terminal value:** benefits beyond the horizon; be conservative (often assume none for a 5-year product case).

**NPV in a spreadsheet:** careful, Excel's NPV function discounts the first value one period; treat time 0 separately.

```mermaid
flowchart LR
    C0["Year 0: -24"] --> SUM["Add discounted flows"]
    C1["Year 1: 6 / 1.12"] --> SUM
    C2["Year 2: 10 / 1.12^2"] --> SUM
    C3["Year 3: 13 / 1.12^3"] --> SUM
    C4["Year 4: 14 / 1.12^4"] --> SUM
    C5["Year 5: 14 / 1.12^5"] --> SUM
    SUM --> NPV["NPV"]
```

## 3. Worked Example
Mobile payments module at a 12 percent discount rate (values rounded to 2 decimals; computed with Python):

| Year | Cash flow | Discount factor 1/(1.12)^t | Present value |
|---|---|---|---|
| 0 | -24 | 1.0000 | -24.00 |
| 1 | 6 | 0.8929 | 5.36 |
| 2 | 10 | 0.7972 | 7.97 |
| 3 | 13 | 0.7118 | 9.25 |
| 4 | 14 | 0.6355 | 8.90 |
| 5 | 14 | 0.5674 | 7.94 |
| Total | | | 15.42 |

NPV = -24.00 + 5.36 + 7.97 + 9.25 + 8.90 + 7.94 = BDT 15.42 million. Positive, so the project is worth doing at a 12 percent hurdle. At 8 percent NPV = 20.27; at 15 percent 12.29; at 20 percent 7.85. The NPV remains positive across these rates, which indicates it is not fragile to the discount rate. Quick sense check: the undiscounted sum of benefits is 57; PV of benefits is 39.42; 39.42 - 24 = 15.42.

Another view: BDT 100 received in 3 years at 12 percent is worth 100 / 1.12^3 = 71.18 today.

## 4. Pitfalls
- **Ignoring discounting.** Adding raw cash flows overstates value.
- **Including sunk costs.** Past spend should not affect a forward decision.
- **Optimistic benefits and no costs of running.** Include support and hosting.
- **Using a discount rate nobody agreed.** Ask finance for the hurdle rate.
- **Excel NPV mistakes.** Add the time-0 investment separately.

## 5. Try It
Compute NPV at 10 percent for flows -10, 4, 5, 6.

<details><summary>Answer</summary>

-10 + 4/1.1 + 5/1.21 + 6/1.331 = -10 + 3.636 + 4.132 + 4.508 = 2.28.
</details>

## 6. Recall
Q: Write the present value formula.
A: PV equals the cash flow divided by one plus the discount rate, raised to the number of years.

Q: What does a positive NPV mean?
A: The project earns more than the required return and creates value.

Q: Should sunk costs be included?
A: No; only future incremental cash flows count.

Q: Why use a higher discount rate for riskier projects?
A: Investors require more return for taking more risk.

@@ 3 | TOPIC | Payback Period and IRR | Simple recovery time and the internal rate of return | MUST
# Payback Period and IRR

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Payback asks: how long until I get my money back? IRR asks: what interest rate would this project be paying me? Payback is quick and intuitive but ignores what happens afterward; IRR gives a rate you can compare with a bank or the hurdle rate.

## 2. How It Works
**Simple payback:** time until cumulative cash flow becomes positive. When it crosses within a year, interpolate:

$$\text{Payback} = (t-1) + \frac{\text{unrecovered at start of year } t}{\text{cash flow in year } t}$$

**Discounted payback:** the same using discounted cash flows; always longer.

**IRR** is the discount rate that makes NPV equal zero:

$$\sum_{t=0}^{n} \frac{C_t}{(1+IRR)^t} = 0$$

Found numerically (spreadsheet IRR function, or iteration). **Decision rule:** accept if IRR exceeds the hurdle rate.

**Strengths and weaknesses:**

| Measure | Strength | Weakness |
|---|---|---|
| Payback | Simple, liquidity view | Ignores later cash and time value |
| Discounted payback | Time value included | Ignores cash after payback |
| NPV | Absolute value created | Needs a discount rate |
| IRR | Intuitive percentage | Can mislead for mutually exclusive projects of different size; multiple IRRs if cash flows change sign repeatedly; assumes reinvestment at IRR |

**Use together:** NPV for the value decision, IRR for communication, payback for risk and cash.

```mermaid
flowchart LR
    Y0["Y0: -24"] --> Y1["Y1: -18"]
    Y1 --> Y2["Y2: -8"]
    Y2 --> Y3["Y3: +5 (payback year)"]
    Y3 --> Y4["Y4: +19"]
    Y4 --> Y5["Y5: +33"]
```

## 3. Worked Example
Cumulative cash flow of the payments module: -24, -18, -8, +5, +19, +33.

**Simple payback:** it becomes positive during year 3. At the start of year 3 the unrecovered amount is 8; year 3 cash flow is 13. Payback = 2 + 8 / 13 = 2.62 years.

**Discounted payback (12 percent):** cumulative discounted flows are -24.00, -18.64, -10.67, -1.42, +7.48, +15.42. Year 4 crosses: 3 + 1.42 / 8.90 = 3.16 years.

**IRR:** NPV is 15.42 at 12 percent and 7.85 at 20 percent; the IRR is where NPV hits zero, found by iteration at 32.08 percent. Check: at 32.08 percent the discounted sum is zero by definition; far above a 12 percent hurdle.

**Size trap (NPV versus IRR):** compare two mutually exclusive projects at 12 percent. Project A: -10, then 4 for 4 years: NPV 2.15, IRR 21.9 percent. Project B: -30, then 10 for 5 years: NPV 6.05, IRR 19.9 percent. A has a higher IRR but B creates more value (NPV). If you can do only one and capital is not constrained, choose B; if capital is limited, rank by profitability index (NPV per BDT invested): A 0.215, B 0.202.

## 4. Pitfalls
- **Choosing by payback alone.** It ignores profits after payback.
- **Choosing by IRR among mutually exclusive projects.** Use NPV, or incremental IRR.
- **Unconventional cash flows.** Multiple sign changes can give several IRRs.
- **Reporting IRR without the assumptions.** The cash flows matter more than the percentage.
- **Comparing IRR to the wrong hurdle.** Use the company's approved rate.

## 5. Try It
Cash flows: -12, 5, 5, 5. Compute simple payback.

<details><summary>Answer</summary>

Cumulative: -12, -7, -2, +3. Payback = 2 + 2/5 = 2.4 years.
</details>

## 6. Recall
Q: What is IRR?
A: The discount rate at which a project's NPV equals zero.

Q: Why is discounted payback longer than simple payback?
A: Future cash flows are shrunk by discounting, so recovery takes longer.

Q: When can IRR mislead?
A: Comparing mutually exclusive projects of different size or with repeated sign changes in cash flows.

Q: Which measure shows total value created?
A: NPV.

@@ 3 | TOPIC | ROI, Benefit-Cost Ratio and Choosing the Right Measure | Simple return ratios and what they hide | SHOULD
# ROI, Benefit-Cost Ratio and Choosing the Right Measure

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
If you put BDT 100 in and get BDT 130 out, the return is 30 percent. But did it take one year or ten? ROI is a quick check, useful when time is not a factor and dangerous when it is.

## 2. How It Works
**Return on investment:**

$$ROI = \frac{\text{total benefits} - \text{total costs}}{\text{total costs}}$$

It ignores timing. **Annualised ROI** divides by the number of years (also rough).

**Benefit-cost ratio (BCR):**

$$BCR = \frac{PV(\text{benefits})}{PV(\text{costs})}$$

BCR greater than 1 means NPV is positive. A **profitability index** is NPV per unit invested.

**Hard versus soft benefits:** hard (revenue, cost savings, avoided costs measured in money) versus soft (satisfaction, brand). Convert soft benefits to money cautiously, with a stated assumption, or list them separately.

**Benefit categories:** revenue growth, cost reduction, cost avoidance, risk reduction (expected loss avoided = probability x impact), and strategic value (option value).

**Total cost of ownership (TCO):** build, run, support, upgrade, training, integration, compliance, and the cost of delay.

**Choosing the measure:**

| Question | Measure |
|---|---|
| Does it create value? | NPV |
| Is the return above our hurdle? | IRR |
| How soon do we recover cash? | Payback |
| Which of many small projects first when capital is limited? | Profitability index |
| Quick scan | ROI or BCR |

```mermaid
flowchart TD
    Q["Which measure?"] --> A{"Need value created?"}
    A -- "Yes" --> NPV["NPV"]
    A -- "No" --> B{"Need rate to compare?"}
    B -- "Yes" --> IRR["IRR"]
    B -- "No" --> C{"Cash tight?"}
    C -- "Yes" --> PB["Payback"]
    C -- "No" --> ROI["ROI or BCR"]
```

## 3. Worked Example
Payments module: total undiscounted benefits = 6 + 10 + 13 + 14 + 14 = 57. Total cost = 24.

**ROI** = (57 - 24) / 24 = 1.375 = 137.5 percent over five years, about 27.5 percent a year simple average. That looks great but hides timing.

**BCR (12 percent):** PV of benefits = 39.42; PV of costs = 24 (upfront). BCR = 39.42 / 24 = 1.64. NPV = 15.42 (positive, consistent with BCR above 1). Profitability index = 15.42 / 24 = 0.64.

**Risk-reduction benefit example:** without a payments feature, ShopSetu faces fraud and cash-handling losses. Estimated expected annual loss avoided = probability 10 percent x impact BDT 5 million = BDT 0.5 million a year. This is soft until evidence supports the 10 percent; show it as a separate line and exclude it from the base case, adding it as upside.

**TCO check:** if annual running cost (hosting, support, 2 people) is 3 million and was omitted from the net benefits, net benefits would be 3, 7, 10, 11, 11, giving NPV = 15.42 - 3 x 3.6048 = 15.42 - 10.81 = 4.61 (3.6048 is the annuity factor for 5 years at 12 percent). Therefore always confirm that "net benefits" already deduct running costs.

## 4. Pitfalls
- **ROI without time.** A 100 percent ROI over 10 years is poor.
- **Counting gross benefits as net.** Subtract running costs.
- **Soft benefits at inflated values.** Show them separately.
- **Double counting.** A saved hour cannot be both a cost saving and extra revenue.
- **Ignoring TCO.** Maintenance often exceeds build cost over years.

## 5. Try It
Benefits total 90, costs 60. Compute ROI. If the benefits arrive over 6 years, what is the simple annual figure?

<details><summary>Answer</summary>

ROI = 30 / 60 = 50 percent; about 8.3 percent a year simple (50 / 6).
</details>

## 6. Recall
Q: What is the formula for ROI?
A: Total benefits minus total costs, divided by total costs.

Q: Why is ROI insufficient on its own?
A: It ignores when the cash arrives.

Q: What does a BCR above 1 imply?
A: The present value of benefits exceeds the present value of costs, so NPV is positive.

Q: What is TCO?
A: Total cost of ownership: all costs to build, run and support over the product's life.

@@ 3 | TOPIC | Building and Stress-Testing a Business Case | Structure, scenarios, sensitivity and break-even | MUST
# Building and Stress-Testing a Business Case

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Before building a bridge, engineers test it against heavy trucks and storms on paper. A business case does the same with the numbers: what if the benefits come late, are smaller, or the costs rise? A case that survives the stress is more believable than one that only works in sunshine.

## 2. How It Works
**Structure of a business case document:**
1. Executive summary and recommendation (the ask).
2. Problem and opportunity (with evidence).
3. Options considered, including do nothing.
4. Recommended solution and scope.
5. Costs (build, run, risk) and benefits (hard, soft) with assumptions.
6. Financial analysis: NPV, IRR, payback, ROI.
7. Risks and mitigations.
8. Implementation plan and milestones.
9. Success measures and benefit tracking.

**Assumption register:** every number has a source and an owner; mark confidence.

**Scenario analysis:** pessimistic, base, optimistic (for example benefits -30 percent and one year late; benefits +20 percent). Weight by probability to get an expected NPV.

**Sensitivity analysis:** change one variable at a time (benefit size, delay, cost, discount rate) and see NPV. A **tornado chart** ranks variables by influence.

**Break-even analysis:** what must be true for NPV = 0? For example, the fall in benefits that makes NPV zero: if PV of benefits is $B$ and cost is $K$, benefits can drop by $1 - K/B$.

**Staged funding:** release money in stages tied to evidence (pilot, then scale), which reduces risk; value the option to stop.

**Ownership:** assign a benefits owner; review at 6 and 12 months after launch.

```mermaid
flowchart LR
    BASE["Base case NPV 15.4"] --> S1["Benefits -20 percent"]
    BASE --> S2["One-year delay"]
    BASE --> S3["Costs +30 percent"]
    BASE --> S4["Discount rate 15 percent"]
    S1 --> R["Compare and decide"]
    S2 --> R
    S3 --> R
    S4 --> R
```

## 3. Worked Example
Scenarios for the payments module (BDT million, 12 percent, values computed):

| Scenario | Assumption | NPV | IRR |
|---|---|---|---|
| Pessimistic | Benefits start 1 year late, 30 percent lower | -4.33 | 6.2 percent |
| Base | As planned | 15.42 | 32.1 percent |
| Optimistic | Benefits +20 percent | 23.31 | 40.9 percent |

Probability weights 25 percent, 50 percent, 25 percent: expected NPV = 0.25 x (-4.33) + 0.5 x 15.42 + 0.25 x 23.31 = -1.08 + 7.71 + 5.83 = 12.46.

Sensitivity: benefits -20 percent only: NPV = 15.42 - 0.2 x 39.42 = 15.42 - 7.88 = 7.54, still positive. **Break-even:** benefits can fall by 1 - 24 / 39.42 = 39.1 percent before NPV reaches zero.

Interpretation: the base case is strong but a delay combined with lower benefits turns NPV negative. The case recommends staged funding: Stage 1 pilot with 10 distributors (cost BDT 6 million) with the gate "at least 30 percent of GMV paid in-app and failure rate under 1 percent"; only then release the remaining 18. That reduces the loss in the bad scenario from 24 to about 6 on stopping.

## 4. Pitfalls
- **A single-scenario case.** Show a range.
- **Hidden assumptions.** Put them in a register.
- **Reverse-engineered numbers.** Do not choose benefits to hit a target NPV.
- **No decision criteria for stop or continue.** Define gates up front.
- **Not tracking benefits afterwards.** Use the case as the baseline for review.

## 5. Try It
PV of benefits is 50 and cost is 35. By what percentage can benefits fall before NPV becomes zero?

<details><summary>Answer</summary>

1 - 35 / 50 = 30 percent.
</details>

## 6. Recall
Q: What does break-even analysis ask?
A: What must be true (for example how far benefits can fall) for NPV to reach zero.

Q: Why use scenarios as well as sensitivity?
A: Scenarios vary several assumptions together, as they would in real life.

Q: What is staged funding?
A: Releasing money in steps tied to evidence, so you can stop early if results are poor.

Q: What is the first item in a business case document?
A: An executive summary with the recommendation and the ask.

@@ 3 | TOPIC | Build versus Buy and the Cost of Delay | Comparing options with present-value costs | SHOULD
# Build versus Buy and the Cost of Delay

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
Should you cook at home or order delivery? Cooking costs groceries, time and kitchen set-up; delivery costs a fee each time. The cheaper option depends on how often you eat, how long you will do it, and how much your time is worth. Technology build-versus-buy works the same way, only the bills are bigger.

## 2. How It Works
**Compare the present value of total costs** over the same horizon (usually 5 years), not only the first-year price.

**Cost components:**

| | Build | Buy / subscribe |
|---|---|---|
| Upfront | Design, build, integration, testing | Licence set-up, integration, migration |
| Recurring | Maintenance, hosting, support, upgrades, security | Subscription or per-transaction fees, support |
| Hidden | Opportunity cost of team, key-person risk | Vendor lock-in, customisation limits, price rises |

**Strategic questions beyond cost:**
- Is it a **core differentiator**? Build what makes you different, buy commodity.
- **Time to market**: buying is faster.
- **Control and data**: building gives more control; check regulatory needs.
- **Risk**: vendor failure, price changes versus delivery risk of building.
- **Skills**: do we have and want to keep the team?

**Cost of delay in the decision:** if buying delivers 4 months earlier, add the lost benefits of the delay to the cost of building:

$$\text{Cost of delay} = \text{monthly benefit} \times \text{months of delay}$$

**Hybrid:** buy the platform, build the differentiating layer.

**Exit plan:** how to leave a vendor; data export, contracts.

```mermaid
flowchart TD
    Q["Build or buy?"] --> A{"Core differentiator?"}
    A -- "Yes" --> B["Lean towards build or hybrid"]
    A -- "No" --> C{"Good vendor fit?"}
    C -- "Yes" --> D["Buy"]
    C -- "No" --> E["Build or choose another vendor"]
```

## 3. Worked Example
Payments gateway for ShopSetu, five-year costs at 12 percent (BDT million):

- **Build:** 24 upfront, then 3 per year maintenance (years 1 to 5).
- **Buy:** 4 integration upfront, then 6 per year subscription and fees.

PV of build = 24 + 3 x 3.605 = 24 + 10.81 = 34.81. PV of buy = 4 + 6 x 3.605 = 4 + 21.63 = 25.63. Buy is BDT 9.2 million cheaper over five years.

Adjust for time: buy launches 4 months earlier. Monthly benefit at maturity is about 14 / 12 = 1.17 million. Cost of delay for building = 1.17 x 4 = BDT 4.7 million. That strengthens "buy". But if volume doubles, fees double: buy recurring = 12 per year, PV of buy = 4 + 12 x 3.605 = 47.26, more than build's 34.81. So the answer depends on volume: break-even annual fee where PV equals build: (34.81 - 4) / 3.605 = 8.55 million per year. Decision: buy now with a contract that caps fees (or a volume discount), with a review at the 8.5 million level; keep an exit clause and own the customer data. The numbers were computed with Python; the annuity factor 3.6048 is the five-year factor at 12 percent.

## 4. Pitfalls
- **Comparing year-one prices.** Use five-year present value.
- **Ignoring volume growth.** Usage-based fees can overtake build costs.
- **Underestimating maintenance of built software.** Include upgrades and security work.
- **Overlooking lock-in.** Plan exit and data portability.
- **Building commodity because "we can".** Spend scarce engineers on differentiators.

## 5. Try It
Build: 10 upfront, 1 per year for 5 years; buy: 2 upfront, 3 per year. At 12 percent (annuity factor 3.605), which has lower PV?

<details><summary>Answer</summary>

Build = 10 + 3.605 = 13.61. Buy = 2 + 10.81 = 12.81. Buy is slightly cheaper (by about 0.8).
</details>

## 6. Recall
Q: Why compare present value of total costs?
A: Build and buy differ in timing of costs; discounting and a common horizon make them comparable.

Q: When lean towards building?
A: When the capability is a core differentiator and you have the skills.

Q: How does cost of delay enter the decision?
A: Delayed benefits from a slower option are added as a cost to that option.

Q: What hybrid approach is common?
A: Buy the commodity platform and build the differentiating layer on top.
