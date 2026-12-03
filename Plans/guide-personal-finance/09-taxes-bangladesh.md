@@ 1 | MODULE | Phase 9 — Taxes and the Bangladesh Toolkit | Tax principles, after-tax returns, the income tax return, rebates, Sanchayapatra, DPS, PF and the DSE |
# Phase 9: Taxes and the Bangladesh Toolkit

Tax is usually the biggest single expense in a professional's life, and it quietly changes the real return of every investment. This phase starts with principles that apply anywhere: how progressive slabs work, the difference between marginal and effective rates, and why you should compare investments after tax. Then it turns to the Bangladeshi toolkit Rahim actually uses: the annual income tax return, the investment rebate, Sanchayapatra, DPS and FDRs, the provident fund and gratuity, and investing on the DSE and CSE.

**Read this first.** Bangladesh's tax rates, slabs, exemption limits, rebate rules, savings-certificate rates and source-tax rates are revised often, usually in the annual budget (fiscal year July–June). Every specific figure in this phase is an illustration of the mechanism and is marked "(verify current rules)". Check the current Finance Act and NBR guidance, Bangladesh Bank, and the National Savings Directorate before acting, and consider a qualified tax adviser for your own return.

All calculations were checked in Python.

@@ 2 | MODULE | Tax principles | Progressive slabs, marginal vs effective rates and after-tax returns | MUST
# Tax principles

Two ideas prevent most tax confusion. First, progressive tax charges higher rates only on the slice of income in each higher band, so a raise never reduces your take-home pay. Second, what matters for any investment is the return you keep after tax (and after inflation).

These principles hold in Bangladesh, India, the US and almost everywhere with an income tax; only the numbers change.

@@ 3 | TOPIC | How Income Tax Works | Slabs, exemptions, marginal vs effective rate, worked on Rahim's salary | MUST
# How Income Tax Works

## 1. In Simple Words
**Analogy: filling a stack of buckets.** Picture buckets stacked one above another, each with a label showing the tax rate. Your income pours into the bottom bucket (0%) until it's full, then spills into the next (5%), and so on. Only the water in each bucket is taxed at that bucket's rate.

| Stacked buckets | Progressive tax |
|---|---|
| Each bucket | A tax slab (band) |
| Bucket size | Width of the slab |
| Label on the bucket | Tax rate for that slab |
| Highest bucket with water | Your marginal rate |
| Total tax ÷ total water | Your effective rate |

A common myth says "a raise can push me into a higher bracket and I'll take home less." It can't. Only the extra income lands in the higher bucket.

## 2. How It Works
**Steps to compute individual income tax (general structure):**
1. **Total income** from all heads: salary, business, rent, investments, capital gains, other.
2. **Less exemptions** allowed by law (for example, a portion of salary income is exempt in Bangladesh; verify current rules).
3. **= Taxable income.**
4. **Apply slab rates** to get gross tax.
5. **Less the investment rebate** (tax credit) and any other credits.
6. **Compare with minimum tax** (if your tax is below a minimum amount, you pay the minimum; in Bangladesh it has differed by location, verify current rules).
7. **Less tax already paid**: tax deducted at source (TDS) from salary, source tax on interest and dividends, advance tax.
8. **= Tax payable or refundable.**

**Illustrative slab structure for an individual in Bangladesh** (this is the shape used in recent years; the tax-free threshold is higher for women, senior citizens, people with disabilities and some others; all figures must be checked against the current Finance Act; verify current rules — check NBR):

| Slab of taxable income (BDT) | Rate |
|---|---|
| First 3,50,000 | 0% |
| Next 1,00,000 | 5% |
| Next 4,00,000 | 10% |
| Next 5,00,000 | 15% |
| Next 5,00,000 | 20% |
| Next 20,00,000 | 25% |
| Above that | 30% |

**Marginal vs effective rate:**
- **Marginal rate:** tax on your next taka of income. Use it for decisions such as "how much tax will this freelance job cost?" or "what does a deduction save me?"
- **Effective rate:** total tax ÷ income. Use it to understand your overall burden.

**Salary exemption (Bangladesh, illustrative):** under the Income Tax Act 2023, salaried individuals can exclude the lower of one-third of salary income or a fixed cap (the cap has been BDT 4,50,000 or 5,00,000 in recent years; verify current rules). Many old separate allowances (house rent, medical, conveyance) were folded into this single exemption.

## 3. Worked Example
Rahim's illustrative annual salary: 12 × 1,20,000 + two festival bonuses of 60,000 = **BDT 15,60,000** (simplified: ignoring PF and other items whose treatment you should verify).

```python
def slab_tax(taxable):
    slabs = [(350_000, 0.00), (100_000, 0.05), (400_000, 0.10),
             (500_000, 0.15), (500_000, 0.20), (2_000_000, 0.25)]
    tax, remaining = 0.0, taxable
    for width, rate in slabs:
        part = min(remaining, width)
        tax += part * rate
        remaining -= part
        if remaining <= 0:
            break
    tax += max(remaining, 0) * 0.30
    return tax

salary = 1_560_000
exempt = min(salary / 3, 500_000)
taxable = salary - exempt
gross_tax = slab_tax(taxable)
eligible_investment = 212_000
rebate = 0.15 * min(eligible_investment, 0.20 * taxable, 1_000_000)
net_tax = max(gross_tax - rebate, 5_000)
print(f"Taxable income: {taxable:,.0f}")
print(f"Tax before rebate: {gross_tax:,.0f}  (effective {gross_tax / taxable:.1%} of taxable)")
print(f"Rebate: {rebate:,.0f}  Net tax: {net_tax:,.0f}  Per month: {net_tax / 12:,.0f}")
```

Output:

```text
Taxable income: 1,060,000
Tax before rebate: 76,500  (effective 7.2% of taxable)
Rebate: 31,800  Net tax: 44,700  Per month: 3,725
```

Slab by slab: 0 on the first 3,50,000; 5,000 on the next 1,00,000; 40,000 on the next 4,00,000; and 15% on the remaining 2,10,000 = 31,500. Total **BDT 76,500**.

- Marginal rate: **15%**. An extra BDT 10,000 of freelance income costs BDT 1,500 in tax.
- Effective rate before rebate: 7.2% of taxable income, 4.9% of gross salary.
- After the investment rebate (next topics), tax falls to **BDT 44,700**, about BDT 3,725 a month withheld by his employer. That's how his take-home of about BDT 1,10,000 was worked out (1,20,000 − 6,000 PF − 3,725 tax).

## 4. Pitfalls
- **Believing a raise can lower take-home pay.** Only the extra income is taxed at the higher rate. Fix: use the bucket model.
- **Using the effective rate for marginal decisions.** Fix: use the marginal rate when judging extra income or deductions.
- **Using last year's slabs.** Fix: check the current Finance Act every July.
- **Forgetting other income.** Interest, dividends, rent and freelancing all count. Fix: list every income source.
- **Assuming TDS settles everything.** Withholding is an estimate. Fix: compute your actual liability in the return.

## 5. Try It
1. Using the illustrative slabs, compute tax on a taxable income of BDT 6,00,000.
2. Rahim earns an extra BDT 2,00,000 from freelance work. Using the same slabs and ignoring the rebate change, how much extra tax?

<details><summary>Answer</summary>
1. 0 + 5,000 + 10% × 1,50,000 = BDT 20,000 (effective 3.3%).
2. Taxable rises from 10,60,000 to 12,60,000, all within the 15% slab: extra tax = BDT 30,000.
</details>

## 6. Recall
Q: What is a marginal tax rate?
A: The rate charged on your next taka of income, the rate of your highest slab.

Q: Can a raise reduce your take-home pay under progressive slabs?
A: No. Only the extra income is taxed at the higher rate.

Q: When should you use the marginal rate rather than the effective rate?
A: For decisions about extra income or deductions.

Q: What is Rahim's illustrative tax before and after the rebate?
A: About BDT 76,500 before and BDT 44,700 after the investment rebate.

@@ 3 | TOPIC | After-Tax Returns and Tax-Efficient Investing | Source tax on interest and dividends, comparing products after tax | MUST
# After-Tax Returns and Tax-Efficient Investing

## 1. In Simple Words
**Analogy: comparing salaries in two cities.** A higher salary in one city may leave you poorer after rent and transport. What matters is what's left in your pocket.

| Two job offers | Two investments |
|---|---|
| Headline salary | Headline return |
| City's rent and costs | Taxes, fees and charges |
| What's left each month | After-tax return |
| Living standard after prices | After-tax real return |

A 12% product taxed heavily can deliver less than a 10% product taxed lightly. Compare all investments on **after-tax returns**, and use tax-favoured products where they genuinely fit your plan.

## 2. How It Works
**After-tax return** = pre-tax return × (1 − tax rate on that return)

**How investment income is often taxed in Bangladesh** (mechanisms only; all rates change and must be checked; verify current rules — check NBR):

| Income | Typical mechanism |
|---|---|
| Bank deposit interest (savings account, FDR, DPS) | Tax deducted at source by the bank, often at a lower rate with a TIN/return and a higher rate without |
| Sanchayapatra profit | Source tax deducted at payment, at rates that have depended on the amount invested |
| Cash dividends | Tax withheld by the company, with rates depending on TIN status |
| Capital gains on listed shares | Individuals have received favourable treatment, with exemptions up to a limit in some years |
| Bank balances | Excise duty charged on balances above certain thresholds (not an income tax, but a cost) |

Whether a source tax is **final** (no further tax) or **adjustable** against your total liability depends on the income type and current law. This matters because if your marginal rate is higher than the source rate, a final tax is favourable.

**Tax-efficient habits (general):**
1. Use investments that earn the investment rebate, if they also fit your plan (next topic).
2. Hold for the long term; frequent trading creates more taxable events and costs.
3. Keep a TIN and file returns: source-tax rates are often higher without a TIN or proof of return submission.
4. Compare after-tax, after-fee, after-inflation returns, never headlines.

## 3. Worked Example
Rahim compares options for his medium-term bucket, with illustrative pre-tax returns and tax rates and 8% inflation (verify current rates):

| Option | Pre-tax | Tax on return | After-tax | Real (exact) |
|---|---|---|---|---|
| FDR | 10.0% | 10% source tax | 9.00% | 0.93% |
| Sanchayapatra (3-year, quarterly profit) | 11.8% | 10% source tax | 10.62% | 2.43% |
| Savings account | 4.0% | 10% source tax | 3.60% | −4.07% |
| Diversified equity fund (expected, not guaranteed) | 12.0% | Mostly lightly taxed in this illustration | about 11.5% | about 3.2% |

Real (exact) = (1 + after-tax) ÷ 1.08 − 1. For example, FDR: 1.09 ÷ 1.08 − 1 = 0.93%.

The after-tax view shows why Sanchayapatra is popular with Bangladeshi savers when its rates are high, and why savings accounts belong only to the emergency tier. It also shows how thin real returns on fixed income can be.

## 4. Pitfalls
- **Comparing headline rates.** Fix: compute after-tax, then after-inflation returns.
- **Not having a TIN or not filing.** Higher source-tax rates can apply. Fix: register and file every year.
- **Letting tax drive the whole decision.** A tax break doesn't fix a bad product. Fix: choose by goal fit first, tax second.
- **Ignoring excise duty and charges.** Fix: include them as costs on large balances.
- **Assuming last year's rules.** Fix: re-check after each budget.

## 5. Try It
1. A product pays 11% with 10% source tax; inflation is 8%. What is the after-tax real return?
2. Why can a "final" source tax be good for someone in a 25% slab?

<details><summary>Answer</summary>
1. After-tax 9.9%; real = 1.099 ÷ 1.08 − 1 ≈ 1.76%.
2. If the income is taxed at, say, 10% finally, it escapes the 25% marginal rate they'd otherwise pay.
</details>

## 6. Recall
Q: How do you calculate an after-tax return?
A: Pre-tax return × (1 − tax rate on that return).

Q: Why does having a TIN and filing returns matter for investors in Bangladesh?
A: Source-tax rates on interest and dividends are often higher without a TIN or proof of return.

Q: What is the difference between a final and an adjustable source tax?
A: A final tax settles the liability on that income; an adjustable tax is credited against your total tax.

Q: Should tax benefits be the main reason to choose an investment?
A: No. Goal fit, safety and return come first; tax is a secondary benefit.

@@ 2 | MODULE | The Bangladesh toolkit | Tax return, investment rebate, Sanchayapatra, DPS and FDR, provident fund, DSE and CSE | MUST
# The Bangladesh toolkit

This section covers the products and procedures a salaried professional in Bangladesh deals with: registering and filing the annual income tax return, using the investment rebate, government savings certificates (Sanchayapatra), bank DPS and FDRs, the employer provident fund and gratuity, and the stock market through a BO account.

The mechanisms here have been fairly stable; the numbers have not. Treat every rate, limit and deadline as something to check against current NBR, Bangladesh Bank, National Savings Directorate and BSEC sources (verify current rules).

@@ 3 | TOPIC | The Income Tax Return in Bangladesh | e-TIN, who must file, the return, deadlines, proof of submission and records | MUST
# The Income Tax Return in Bangladesh

## 1. In Simple Words
**Analogy: the annual car fitness check.** Every year you take the car in, show its papers, and get a certificate you'll need for other things. Skip it and you face fines and get stuck when you need the certificate.

| Car fitness check | Income tax return |
|---|---|
| Annual visit | Annual return filing |
| Car papers | Income, investment and asset records |
| Fitness certificate | Acknowledgement / proof of return submission |
| Needed for other services | Needed for loans, credit cards, Sanchayapatra above limits, trade licences and more |

The **income tax return** is your yearly statement to the National Board of Revenue (NBR) of income, tax paid, investments and (for many taxpayers) assets and liabilities. You need an **e-TIN** (taxpayer identification number) to file.

## 2. How It Works
**Key elements** (verify current rules — check NBR):

| Element | How it generally works |
|---|---|
| e-TIN | Registered online through NBR's e-TIN system using your NID |
| Income year | July to June (fiscal year) |
| Deadline for individuals | Has usually been 30 November ("Tax Day"), with extensions possible on application; verify current date |
| Who must file | Those with taxable income above the threshold, and many others required by law (for example, holders of certain licences, loans, credit cards, or investments above limits); verify current list |
| Filing method | Paper or online e-return through NBR's system; online filing has been expanded and in some cases made mandatory for certain groups (verify) |
| Proof of submission | An acknowledgement slip or Proof of Submission of Return (PSR), required for many services |
| Statement of assets and liabilities | Required for many individuals; shows net worth and its changes |

**What goes into a salaried person's return:**
1. Salary income (from the employer's salary certificate) and other income (interest, dividends, rent, freelance).
2. Tax deducted at source (salary TDS, bank and Sanchayapatra source tax, dividend withholding), with certificates.
3. Investments eligible for the rebate, with proof.
4. Assets and liabilities: bank balances, savings certificates, shares, gold, property, loans.
5. Living expenses, which together with income and asset changes should reconcile.

**The reconciliation idea** will feel familiar from accounting: opening net worth + income after tax − expenses = closing net worth. Big unexplained increases in assets raise questions.

**Records to keep:** salary certificate, bank statements and source-tax certificates, Sanchayapatra and DPS statements, BO account statements and dividend certificates, insurance premium receipts, loan statements, and previous returns. Keep them for several years.

## 3. Worked Example
Rahim's filing checklist for the income year ending in June:

| Step | Detail |
|---|---|
| 1 | Confirm his e-TIN is active |
| 2 | Get the salary certificate from HR (gross salary BDT 15,60,000, TDS BDT 44,700) |
| 3 | Download bank interest certificates (source tax already deducted) |
| 4 | Gather rebate proofs: PF statement, DPS statement, mutual fund purchase confirmation |
| 5 | Prepare the assets and liabilities statement: savings, FDRs, PF, gold (resale value per rules), devices if required, and loans |
| 6 | Reconcile: last year's net worth + this year's income − tax − living expenses ≈ this year's net worth |
| 7 | File online before the deadline and save the acknowledgement / PSR |

Because his employer withheld tax based on his declared rebate investments, his return should show little or nothing extra to pay. If he forgot to declare an investment to HR, he may have overpaid and could claim the difference.

The reconciliation also connects to Phase 1: his tax return's assets statement is a formal version of his personal balance sheet.

## 4. Pitfalls
- **Not filing because TDS was deducted.** Many people must still file. Fix: check whether you're required; filing is also useful for PSR and lower source-tax rates.
- **Missing the deadline.** Penalties and loss of some benefits can apply. Fix: file early, or apply for an extension in time.
- **Unreconciled net worth.** Unexplained asset growth draws scrutiny. Fix: record all income and realistic living expenses.
- **Losing certificates.** Fix: keep a folder (digital and paper) for each tax year.
- **Copying last year's form.** Fix: use the current year's form and rules.

## 5. Try It
1. Check that your e-TIN works and list the documents you'd need for your next return.
2. Opening net worth BDT 5,00,000; income after tax BDT 12,00,000; living expenses BDT 9,00,000. What closing net worth should the return roughly show?

<details><summary>Answer</summary>
2. 5,00,000 + 12,00,000 − 9,00,000 = BDT 8,00,000 (ignoring asset revaluations).
</details>

## 6. Recall
Q: What is an e-TIN?
A: The taxpayer identification number, registered online with NBR, needed to file a return.

Q: When does Bangladesh's income year run?
A: July to June.

Q: What is a PSR, and why does it matter?
A: Proof of Submission of Return; many services such as loans and larger savings certificates require it.

Q: What should reconcile in the assets and liabilities statement?
A: Opening net worth plus after-tax income minus living expenses should roughly equal closing net worth.

@@ 3 | TOPIC | The Investment Rebate Concept | Tax credit for eligible investments, the three-way limit and planning it | MUST
# The Investment Rebate Concept

## 1. In Simple Words
**Analogy: a shop's loyalty cashback with a cap.** The shop gives 15% back on what you spend in certain aisles, but only up to a limit tied to your income, and never more than a fixed maximum.

| Loyalty cashback | Investment rebate |
|---|---|
| Qualifying aisles | Eligible investments (PF, DPS, Sanchayapatra, listed securities, insurance premiums) |
| 15% back | Rebate rate on the eligible amount (verify current rate) |
| Cap tied to income | Percentage of taxable income limit |
| Absolute maximum | Fixed taka cap |

In Bangladesh, individuals can reduce their tax with a **rebate** (a tax credit) for certain investments and contributions. The rebate is a percentage of the smallest of three amounts. It directly reduces tax, not just taxable income.

## 2. How It Works
**The rebate formula** (as structured under the Income Tax Act 2023 in recent years; verify current rules — check NBR):

rebate = 15% × the lowest of:
1. the actual eligible investment,
2. 20% of taxable income (with certain adjustments), and
3. a fixed cap (BDT 10,00,000 in recent years).

**Commonly eligible items** (each may have its own limit; verify current list):

| Item | Notes |
|---|---|
| Contributions to a recognised provident fund (employee and employer) | Check how your employer's fund is treated |
| DPS | Has had an annual limit (for example BDT 1,20,000) |
| Government savings certificates (Sanchayapatra) | Within limits |
| Listed shares and mutual funds (purchases in the year) | Rules on holding periods may apply |
| Life insurance premiums | Within a percentage of sum assured |
| Government treasury bonds | Within limits |
| Donations to approved institutions | Specific approved funds |

**Rebate vs deduction.** A deduction reduces taxable income, so its value depends on your marginal rate. This rebate is a fixed percentage credit, so every eligible taka saves the same 15 paisa (within the limits) regardless of your slab.

**Planning steps:**
1. Compute the maximum useful investment = min(20% of taxable income, cap).
2. Count what you already invest automatically (PF, DPS).
3. Fill the gap with investments you'd choose anyway for your plan.
4. Declare planned investments to your employer early, so monthly TDS reflects the rebate.

## 3. Worked Example
Rahim's taxable income is BDT 10,60,000 (from *How Income Tax Works*).

- 20% of taxable income = **BDT 2,12,000**
- Fixed cap = BDT 10,00,000 (illustrative)
- So his useful maximum is BDT 2,12,000.

Eligible investments this year:

| Item | BDT |
|---|---|
| His PF contribution (6,000 × 12) | 72,000 |
| Employer PF contribution (6,000 × 12), if eligible for his fund | 72,000 |
| DPS (5,000 × 12) | 60,000 |
| Diversified mutual fund purchase | 8,000 |
| **Total** | **2,12,000** |

Rebate = 15% × 2,12,000 = **BDT 31,800**. Tax falls from 76,500 to **44,700**.

The extra 8,000 in the mutual fund (which he wanted anyway for his equity bucket) saves BDT 1,200 of tax, an instant 15% "return" on top of the investment's own return. Investing beyond 2,12,000 earns no further rebate this year.

## 4. Pitfalls
- **Buying unsuitable products for the rebate.** A poor endowment policy isn't rescued by a 15% credit. Fix: use investments that fit your plan.
- **Investing beyond the limit for tax reasons.** No extra rebate above the smallest limit. Fix: compute the cap first.
- **Waiting until June.** Rushed choices and over-withheld TDS. Fix: plan in July and declare to HR.
- **Missing proof.** Fix: keep statements and certificates for each eligible item.
- **Assuming the rate and limits are fixed.** Fix: check the current Finance Act each year.

## 5. Try It
1. Your taxable income is BDT 8,00,000 and you invest BDT 1,00,000 in eligible items. What is your rebate under the illustrative rules?
2. Why is the rebate worth the same to someone in the 10% slab as to someone in the 25% slab?

<details><summary>Answer</summary>
1. Limits: 1,00,000 actual; 20% × 8,00,000 = 1,60,000; cap 10,00,000. Lowest is 1,00,000. Rebate = BDT 15,000.
2. It's a credit at a fixed 15% of the eligible amount, not a deduction from income, so it doesn't depend on the marginal rate.
</details>

## 6. Recall
Q: How is the investment rebate calculated (illustrative structure)?
A: 15% of the lowest of actual eligible investment, 20% of taxable income, and a fixed cap.

Q: How does a rebate differ from a deduction?
A: A rebate reduces tax directly at a fixed rate; a deduction reduces taxable income, so its value depends on the marginal rate.

Q: What was Rahim's maximum useful eligible investment?
A: BDT 2,12,000, which is 20% of his BDT 10,60,000 taxable income.

Q: Why declare rebate investments to your employer early?
A: So monthly tax deducted at source reflects the rebate and you don't overpay.

@@ 3 | TOPIC | Sanchayapatra | Government savings certificates: schemes, rates, limits, source tax and encashment | MUST
# Sanchayapatra

## 1. In Simple Words
**Analogy: lending money to a very reliable uncle who pays fixed interest.** The uncle (the government) is almost certain to pay, so it's safe. But he sets the terms, he changes them for new loans from time to time, and if you want your money back early he pays less.

| Reliable uncle | Sanchayapatra |
|---|---|
| Almost certain to pay | Government-backed |
| Fixed interest on your loan | Fixed profit rate for the scheme's term |
| Changes terms for new loans | Rates revised periodically for new purchases |
| Pays less if you ask early | Lower rates on early encashment |
| Limits how much you can lend | Investment ceilings per person |

**Sanchayapatra** (national savings certificates) are savings instruments issued by the government through the **National Savings Directorate**, sold through banks and post offices. They have been popular because rates have often been higher than bank deposits, with government backing.

## 2. How It Works
**Main schemes** (names and features as commonly offered; verify current terms with the National Savings Directorate):

| Scheme | Term | Profit paid | Who can buy |
|---|---|---|---|
| 5-year Bangladesh Sanchayapatra | 5 years | Per scheme rules | Individuals |
| 3-year profit-based (quarterly) Sanchayapatra | 3 years | Every three months | Individuals |
| Paribar (family) Sanchayapatra | 5 years | Monthly | Women, people with disabilities, senior citizens (as defined) |
| Pensioner Sanchayapatra | 5 years | Quarterly | Retired government employees and some others |

**Rates.** Profit rates are set by the government and revised from time to time; in recent years they have been tiered, with a different rate for smaller and larger investment amounts, and revised in line with treasury yields (verify current rates — check National Savings Directorate). The rate is fixed for the certificate's term once you buy.

**Key rules to check:**
- **Investment ceilings** per person (individual and joint, across schemes).
- **TIN/PSR requirement** above certain investment amounts.
- **Source tax** on profit, which has been lower for smaller total investments (verify current rates).
- **Early encashment:** allowed after a minimum period at lower rates, and profit already received above the early rate may be adjusted.
- **Purchase process:** online system with NID, linked bank account (profit and principal paid by electronic transfer), nominee details.

**Fit in a plan:** good for medium-term goals and the conservative part of a portfolio (fixed income), and for retirees wanting regular income. Not ideal for emergency funds because of encashment rules.

## 3. Worked Example
Rahim, saving for a 5-year flat down payment, puts BDT 5,00,000 into a 3-year profit-based Sanchayapatra (illustrative rate 11.8%, source tax 10%; verify current rates).

- Quarterly profit = 5,00,000 × 11.8% ÷ 4 = **BDT 14,750**
- Source tax 10% = 1,475; net quarterly profit = **BDT 13,275**
- Net yearly = 13,275 × 4 = BDT 53,100, a net yield of **10.62%**

He sets the profit to go to a separate account and reinvests it in an FDR, so it keeps compounding for his goal. He names his mother as nominee, keeps the online purchase record, and includes the certificate in his tax return's asset statement and rebate claim (within limits).

**Early exit check:** if he needed the money after 18 months, the early encashment rate would apply (lower than 11.8%), and some profit already received might be deducted. That's why this money is for a fixed goal, not emergencies.

## 4. Pitfalls
- **Using Sanchayapatra as an emergency fund.** Fix: keep emergencies in bank deposits; use Sanchayapatra for fixed-horizon goals.
- **Assuming today's rate for future purchases.** Rates change. Fix: check the rate on the day you buy.
- **Exceeding ceilings or skipping TIN requirements.** Fix: check limits across all your schemes.
- **Spending all the profit.** Fix: reinvest profit if the goal is growth.
- **Putting all savings into one product.** Fix: it's one part of fixed income; diversify by product and term.

## 5. Try It
1. Find the current rates, investment ceilings and source-tax rules for two Sanchayapatra schemes (verify current rules — check National Savings Directorate).
2. BDT 3,00,000 at 11% with 5% source tax, profit paid quarterly. What is the net quarterly profit?

<details><summary>Answer</summary>
2. Gross = 3,00,000 × 11% ÷ 4 = 8,250; tax 412.50; net ≈ BDT 7,837.50.
</details>

## 6. Recall
Q: Who issues Sanchayapatra?
A: The government, through the National Savings Directorate, sold via banks and post offices.

Q: Why is Sanchayapatra a poor emergency fund?
A: Early encashment pays a lower rate and may claw back profit, so it isn't built for quick access.

Q: Is the profit rate fixed after you buy?
A: Yes, for the certificate's term, though rates for new purchases are revised periodically.

Q: What should you check before buying Sanchayapatra?
A: The current rate, investment ceilings, TIN/PSR requirements, source tax and encashment rules.

@@ 3 | TOPIC | DPS and FDR | Bank deposit schemes: monthly DPS, fixed deposits, laddering, tax and bank safety | SHOULD
# DPS and FDR

## 1. In Simple Words
**Analogy: a piggy bank that you can't easily break, and a locked drawer.** The DPS is a piggy bank you feed every month; breaking it early has a cost, which is exactly why it works. The FDR is a locked drawer: you put a lump sum in for a fixed time and get it back with interest.

| Piggy bank and drawer | Bank products |
|---|---|
| Coin fed every month | DPS (deposit pension scheme): fixed monthly instalment |
| Breaking the piggy bank early costs you | Early DPS closure pays less interest |
| Locked drawer for a lump sum | FDR (fixed deposit receipt) for a fixed term |
| Several drawers opening at different times | FDR ladder |

A **DPS** is a recurring deposit: you pay a fixed amount each month for a set term (often 3, 5 or 10 years) and receive a lump sum at maturity. An **FDR** is a lump-sum deposit for a fixed term (for example 3, 6 or 12 months, or longer) at a set rate. Both are simple, predictable fixed-income tools.

## 2. How It Works
**DPS:**
- Fixed monthly instalment by auto-debit.
- Maturity value is set by the bank's rate and compounding method.
- Missing instalments may bring penalties; early closure usually pays a lower rate.
- Acts as a commitment device (see *Habits, Automation and Pay Yourself First*).
- Has been eligible for the tax rebate within an annual limit (verify current rules).

**FDR:**
- Rate depends on term and bank; can auto-renew at the prevailing rate.
- Breaking early usually means a reduced rate, not loss of principal.
- Useful for emergency-fund tiers, sinking funds and medium-term goals.

**FDR ladder.** Instead of one big FDR, split it into several maturing at different times (for example every 3 months). You always have one maturing soon (liquidity), and you reinvest at current rates as each one matures.

**Costs and taxes** (verify current rules — check NBR and your bank):
- Source tax on interest, typically lower with a TIN/return.
- Excise duty on balances above thresholds, charged yearly.
- Account maintenance fees.

**Bank safety.** Some Bangladeshi banks and non-bank financial institutions have faced serious distress, and a few NBFIs have failed to repay depositors on time. Bank deposits are covered by a deposit insurance scheme up to a limit (verify current limit with Bangladesh Bank). Prefer financially sound banks, avoid chasing the highest rate from weak institutions, and spread large deposits.

## 3. Worked Example
**Rahim's DPS:** BDT 5,000 a month for 5 years at an illustrative 9% a year, compounded monthly, paid at the start of each month.

FV = 5,000 × [(1 + 0.0075)^60 − 1] ÷ 0.0075 × 1.0075 ≈ **BDT 3,79,949**

- Total deposited: BDT 3,00,000
- Interest: about BDT 79,949; after an illustrative 10% source tax, about BDT 71,954 net
- Net maturity value ≈ **BDT 3,71,954**

(Banks' actual compounding methods and published maturity tables differ; check your bank's table.)

**His FDR ladder** for the emergency fund's second tier (BDT 1,61,000): two 3-month FDRs of BDT 80,500 started six weeks apart, both auto-renewing. Every six weeks one matures, so cash is never more than about six weeks away without breaking anything.

## 4. Pitfalls
- **Chasing the highest rate at a weak institution.** Fix: safety first; check the institution's health and deposit insurance coverage.
- **Breaking a DPS for non-emergencies.** Fix: keep a separate emergency fund so the DPS can run to maturity.
- **One giant FDR.** Fix: ladder for flexibility.
- **Ignoring source tax and excise duty.** Fix: compare net returns.
- **Auto-renewing without checking rates.** Fix: review at each maturity.

## 5. Try It
1. Ask your bank for its DPS maturity table for BDT 5,000 a month over 5 years and compare it with the formula.
2. Design a 4-rung FDR ladder for BDT 2,00,000 so that one rung matures every 3 months.

<details><summary>Answer</summary>
2. Four 12-month FDRs of BDT 50,000 each, started 3 months apart (or start with 3-, 6-, 9- and 12-month FDRs and renew each for 12 months when it matures).
</details>

## 6. Recall
Q: What is a DPS?
A: A bank recurring deposit where you pay a fixed amount monthly for a set term and receive a lump sum at maturity.

Q: What happens if you break an FDR early?
A: You usually get a reduced interest rate, but your principal is safe.

Q: What is an FDR ladder?
A: Splitting deposits into several FDRs that mature at different times, for liquidity and rate averaging.

Q: Why does bank choice matter for deposits in Bangladesh?
A: Some institutions have faced distress; deposit insurance covers only up to a limit, so safety and spreading matter.

@@ 3 | TOPIC | Provident Fund and Gratuity | Employer PF contributions, vesting, interest, withdrawal and gratuity | SHOULD
# Provident Fund and Gratuity

## 1. In Simple Words
**Analogy: a matching savings jar at work.** Every month you drop money into a jar and your employer drops in the same amount. The jar's keepers invest it and add interest. You take the jar when you leave, as long as you've stayed long enough for the employer's share to become yours.

| Office jar | Provident fund |
|---|---|
| Your coins | Employee contribution (often a percentage of basic salary) |
| Employer's matching coins | Employer contribution |
| Keepers investing the jar | PF trustees investing in approved securities |
| Staying long enough | Vesting period |
| A thank-you gift for long service | Gratuity |

A **provident fund (PF)** is a retirement savings fund at work: you and your employer each contribute, usually a fixed percentage of basic salary, and it earns returns. **Gratuity** is a lump sum some employers pay for long service, often based on last basic salary and years served.

## 2. How It Works
**PF basics** (company rules vary; verify your fund's rules and current tax treatment — check NBR):
- **Recognised PF:** approved by the tax authority, with favourable tax treatment of contributions and income within limits.
- **Contribution:** commonly up to 10% of basic salary from the employee, matched by the employer.
- **Investment:** trustees invest in approved instruments, often government securities and deposits; returns credited yearly.
- **Vesting:** you always own your own contributions; the employer's share may vest only after a minimum service period (for example 2–5 years, depending on the fund).
- **Withdrawal:** usually on leaving the job or retiring; some funds allow loans against the balance.
- **Nominee:** name and update one.

**Gratuity** (verify your employer's policy and current labour law):
- Some employers have a gratuity scheme, often one month's last basic salary for each completed year of service after a qualifying period.
- Bangladesh's labour law sets gratuity or similar benefits for workers covered by it; coverage and amounts depend on the law and your contract.

**How to treat them in planning:**
- PF is **fixed income** in your asset allocation (Phase 6).
- Count only the **vested** balance in net worth.
- When changing jobs, avoid spending a withdrawn PF balance: reinvest it in your retirement bucket.
- Factor vesting into job-change timing if a large employer share is about to vest.

## 3. Worked Example
Rahim's basic salary is BDT 60,000. He and his employer each contribute 10% (BDT 6,000), so BDT 12,000 a month. His current balance is BDT 2,00,000.

**Projection to age 55** (27 years) at an illustrative 8% return, with contributions kept flat (they would really rise with salary):

FV = 2,00,000 × (1 + 0.08/12)^324 + 12,000 × [(1 + 0.08/12)^324 − 1] ÷ (0.08/12) ≈ **BDT 1.54 crore**

In today's money at 7% inflation, that's about 1.54 crore ÷ 1.07^27 ≈ **BDT 24.8 lakh**. Useful, but far from enough for retirement on its own, which is why Phase 10 adds other investments.

**Gratuity:** his company pays one basic salary per completed year after 5 years (illustrative). After 6 years at a final basic of BDT 60,000, gratuity would be 6 × 60,000 = **BDT 3,60,000**.

**Job change rule:** when he moves jobs, he'll transfer or reinvest the PF and gratuity into his retirement bucket rather than spending them.

## 4. Pitfalls
- **Spending PF on job change.** Fix: reinvest it for retirement.
- **Counting unvested employer contributions.** Fix: check vesting rules and count only vested amounts.
- **Forgetting PF in asset allocation.** You may be more conservative than you think. Fix: include it as fixed income.
- **Not naming a nominee.** Fix: name and update one.
- **Assuming PF alone will fund retirement.** Fix: project it and fill the gap with other investments.

## 5. Try It
1. Find your PF contribution rate, vesting rules, current balance and nominee.
2. Rahim has 4 years 10 months of service and the employer share vests at 5 years. He has a slightly better offer elsewhere. What should he consider?

<details><summary>Answer</summary>
2. Leaving two months early could forfeit the unvested employer share (about 6,000 × 58 months plus returns). He could negotiate a later start date or ask the new employer to compensate.
</details>

## 6. Recall
Q: What is a provident fund?
A: A workplace retirement fund where employee and employer both contribute, usually a percentage of basic salary.

Q: What is vesting?
A: The point after which the employer's contributions become yours to keep when you leave.

Q: How should PF be treated in asset allocation?
A: As fixed income.

Q: What is gratuity?
A: A long-service lump sum, often based on last basic salary and years served, depending on employer policy and law.

@@ 3 | TOPIC | Investing on the DSE and CSE | BO accounts, brokers, settlement, costs, categories and practical rules | SHOULD
# Investing on the DSE and CSE

## 1. In Simple Words
**Analogy: a regulated wholesale market.** You can't walk into the wholesale market floor yourself; you go through a licensed trader. Your goods are stored in a central warehouse under your name, and a market authority sets the rules and punishes cheating.

| Wholesale market | Bangladeshi stock market |
|---|---|
| Market floors | Dhaka Stock Exchange (DSE) and Chittagong Stock Exchange (CSE) |
| Licensed trader | Broker (TREC holder) or merchant bank |
| Your storage account at the warehouse | BO (beneficial owner) account at the depository |
| Central warehouse | CDBL (Central Depository Bangladesh Limited) |
| Market authority | Bangladesh Securities and Exchange Commission (BSEC) |

To buy listed shares or mutual funds in Bangladesh, you open a **BO account** through a broker, which holds your securities electronically at CDBL. You place orders through the broker (often via an app), and trades settle a few days later.

## 2. How It Works
**Getting started** (verify current procedures and fees):
1. Choose a reputable broker (check its standing with BSEC and the exchange; read reviews; avoid brokers with past fund-misuse issues).
2. Open a BO account with NID, photos, bank account details and nominee; pay the BO fee.
3. Deposit money into your broker account.
4. Place orders through the broker's app or dealer.

**Key mechanics** (verify current rules with DSE and BSEC):

| Feature | What to know |
|---|---|
| Settlement | Trades settle a set number of working days after the trade (for example T+2 for many categories, longer for some) |
| Price limits (circuit breakers) | Daily limits on how far a share's price can move |
| Categories | A, B, N, Z and others based on dividends, AGMs and compliance |
| Indices | DSEX (broad), DS30 (large caps), DSES (Shariah) |
| Costs | Brokerage commission per trade, BO account annual fee, small regulatory charges |
| IPOs | Allocation rules for general investors have changed over time (lottery, pro rata); check current rules |
| Dividends | Paid into your linked bank account, after withholding tax |

**History lessons:** the market had major booms and crashes in 1996 and 2010–11, and regulators imposed floor prices in some periods (notably 2020–2024), which froze trading in many shares. These episodes hurt small investors who borrowed, bought on rumours or concentrated in weak shares.

**Practical rules for a salaried investor:**
- **No margin loans.** Borrowing to buy shares magnified losses in past crashes.
- **Monthly, planned investing** in diversified funds and a few sound companies (core-satellite).
- **Avoid Z-category and thinly traded shares**, tip groups and IPO frenzies.
- **Keep money at the broker only as needed;** move dividends and idle cash to your bank. Check statements from CDBL directly as well as the broker's.
- **Watch for "price-sensitive information" timing** that looks suspicious.

## 3. Worked Example
Rahim opens a BO account with a well-established broker and names his mother as nominee. His monthly plan, once his debts are cleared:

| Item | Amount (BDT) |
|---|---|
| Open-end mutual fund A (via the AMC, not the exchange) | 7,000 |
| Open-end mutual fund B | 5,000 |
| Satellite: one large, well-governed DSE company per quarter | 3,000 a month set aside, invested quarterly |

**Costs check:** if brokerage is 0.4% (illustrative; verify your broker's rate), a BDT 9,000 quarterly share purchase costs about BDT 36 to buy and roughly the same to sell later. Investing quarterly rather than in tiny monthly lots keeps costs small. If he traded BDT 10,000 in and out every month, commission alone would be about 10,000 × 0.4% × 2 × 12 = BDT 960 a year, nearly 10% of the BDT 10,000 he keeps cycling, before taxes and spreads.

He checks his CDBL statement every quarter to confirm the holdings his broker reports.

## 4. Pitfalls
- **Using margin loans.** Fix: invest only your own money.
- **Choosing a broker by convenience alone.** Fix: check reputation and regulatory record; confirm holdings with CDBL.
- **Trading on tips.** Fix: follow your investment policy and analysis checklist.
- **Overtrading.** Fix: buy and hold; invest in planned lots.
- **Ignoring category and liquidity.** Fix: prefer A-category, liquid, well-governed companies and diversified funds.

## 5. Try It
1. List three things you'd check before choosing a broker.
2. Why is borrowing on margin especially dangerous in a market with price limits and periods of frozen trading?

<details><summary>Answer</summary>
1. Regulatory standing and any history of client-fund problems, costs (commission, BO fees), and app reliability and service; also confirm holdings via CDBL.
2. Losses are magnified, and when prices hit limits or trading freezes you may be unable to sell, while margin calls and interest keep accumulating.
</details>

## 6. Recall
Q: What is a BO account?
A: A beneficial owner account at the central depository (CDBL), opened through a broker, that holds your securities electronically.

Q: Who regulates Bangladesh's stock market?
A: The Bangladesh Securities and Exchange Commission (BSEC).

Q: What is DSEX?
A: The DSE's broad market index.

Q: What is the single most important rule for a salaried investor on the DSE?
A: Never use margin loans; invest your own money in a planned, diversified way.
