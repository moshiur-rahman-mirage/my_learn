@@ 1 | MODULE | Phase 6 — Investing Fundamentals | Asset classes, risk and return, diversification, allocation, index vs active, fees, rebalancing, DCA |
# Phase 6: Investing Fundamentals

With high-interest debt gone and an emergency fund growing, Rahim can finally invest. This phase is about principles, not products: what asset classes exist, how risk and return trade off, why diversification is the only free lunch, how to choose an asset allocation, why low-cost index investing beats most active managers, how fees compound against you, and how to keep a portfolio on track with rebalancing and regular investing.

These principles are global; the products available differ by country. Bangladesh has a smaller and less liquid capital market than the US or India, fewer low-cost index products and restrictions on investing abroad. Each topic notes what that means locally. Phase 7 then looks at the specific vehicles.

All calculations and code outputs in this phase were checked in Python. Return and volatility figures are illustrative assumptions, not forecasts.

@@ 2 | MODULE | Risk and return | Asset classes, measuring risk and the power of diversification | MUST
# Risk and return

The central rule of investing: higher expected return comes with higher risk. There is no safe 20%. This section names the main asset classes, shows how risk is measured (volatility, drawdowns, and the gap between average and compound returns), and explains diversification: combining assets that don't move together lowers risk without necessarily lowering return.

@@ 3 | TOPIC | Asset Classes | Cash, fixed income, equities, real estate, gold and alternatives | MUST
# Asset Classes

## 1. In Simple Words
**Analogy: players on a cricket team.** Openers protect the innings, middle-order batters score steadily, power hitters can win or lose the game in a few overs, and bowlers do a completely different job. A team of only power hitters collapses on a bad day.

| Cricket role | Asset class |
|---|---|
| Solid opener: low risk, steady | Cash and deposits |
| Reliable middle order | Bonds and fixed income (FDR, Sanchayapatra, government bonds) |
| Power hitter: big wins, big failures | Equities (shares, equity funds) |
| All-rounder who does something different | Real estate, gold |
| Unproven newcomer | Crypto and other speculative assets |

An **asset class** is a group of investments that behave similarly: similar risks, return drivers and reactions to the economy. Portfolios are built by combining classes, not by picking random products.

## 2. How It Works
| Asset class | What you own | Return comes from | Main risks | Liquidity |
|---|---|---|---|---|
| Cash and deposits | A claim on a bank | Interest | Inflation, bank failure (deposit insurance up to a limit) | High |
| Fixed income | A loan to a government or company | Interest (coupons), price changes | Inflation, interest-rate changes, default | Medium |
| Equities | Part-ownership of businesses | Dividends, earnings growth (price rises) | Business failure, market crashes, volatility | Medium to high for listed shares; depends on trading volume |
| Real estate | Land or buildings | Rent, price growth | Illiquidity, high entry cost, legal/title risk | Low |
| Gold | A physical metal or claim on it | Price changes only | No income, long flat periods, purity and storage | Medium |
| Alternatives (crypto, private businesses) | Varies | Price changes, business profits | Extreme volatility, fraud, legal uncertainty | Varies |

**Return drivers differ:**
- Fixed income pays you for lending and for waiting.
- Equities pay you for bearing business risk; over long periods this "equity risk premium" has historically produced higher returns than bonds in most major markets, with deep falls along the way.
- Gold and real estate tend to hold value against inflation over very long periods, with long stretches of poor returns.

**Local notes (Bangladesh):**
- Fixed-income options popular with households: FDRs, DPS, Sanchayapatra, provident funds and government treasury bonds (Phase 9).
- Equities: shares and mutual funds listed on the Dhaka Stock Exchange (DSE) and Chittagong Stock Exchange (CSE).
- Real estate and gold are traditionally very popular as stores of wealth.
- Investing abroad by residents is restricted by foreign exchange rules (verify current Bangladesh Bank rules).
- Crypto trading has been treated as illegal or unauthorised by Bangladesh Bank warnings (verify current legal status).

## 3. Worked Example
Rahim's assets mapped to classes (after clearing the card, 9 months from now, rounded):

| Asset | Class | BDT |
|---|---|---|
| Savings account and FDRs (emergency fund) | Cash | 1,00,000 |
| Provident fund | Fixed income | 3,10,000 |
| Gold jewellery from his mother | Gold | 1,50,000 |
| Equities | Equity | 0 |

Total: 5,60,000. Excluding the emergency fund (not investment money), his investable assets are 4,60,000: about **67% fixed income, 33% gold, 0% equity**. For a 28-year-old with 30 years until retirement, this is very conservative; it is unlikely to beat inflation by much. The next topics help him decide what mix fits him.

## 4. Pitfalls
- **Thinking of products, not classes.** Five different FDRs are still one asset class. Fix: classify everything you own.
- **Counting the emergency fund as an investment.** Fix: keep it separate from the portfolio.
- **Forgetting the PF.** It's often a large fixed-income holding. Fix: include it in your allocation.
- **Treating gold jewellery as an investment.** Making charges, purity and emotional value make it a poor one. Fix: count only realistic resale value, and don't plan to sell family heirlooms.
- **Chasing the latest hot asset.** Fix: understand what drives a class's returns before investing.

## 5. Try It
1. Map everything you own into asset classes and compute the percentages (excluding your emergency fund).
2. Why does a bond holder face less risk than a shareholder of the same company?

<details><summary>Answer</summary>
2. Bondholders are lenders with a contractual claim to interest and principal and are paid before shareholders if the company fails. Shareholders get what's left after everyone else is paid.
</details>

## 6. Recall
Q: What is an asset class?
A: A group of investments with similar risks, return drivers and behaviour, such as equities or fixed income.

Q: Where do equity returns come from?
A: Dividends and growth in company earnings, compensating investors for bearing business risk.

Q: Why should the emergency fund be excluded from asset allocation?
A: It isn't investment money; it exists for safety and liquidity.

Q: What is the main risk of holding only cash and fixed income for 30 years?
A: Inflation can erode real returns, leaving little real growth.

@@ 3 | TOPIC | Risk and Return | Volatility, drawdowns, average vs compound return and the risk premium | MUST
# Risk and Return

## 1. In Simple Words
**Analogy: two routes to the airport.** Route A always takes 50 minutes. Route B averages 45 minutes, but some days it takes 25 and some days 90. If your flight is in 60 minutes, Route B's average doesn't help you on a bad day.

| Airport routes | Investing |
|---|---|
| Average trip time | Expected (average) return |
| Day-to-day variation | Volatility (standard deviation) |
| Missing the flight on a bad day | Needing money when markets are down |
| Plenty of spare time | Long time horizon absorbs volatility |

**Return** is what an investment earns. **Risk**, in everyday terms, is the chance of not getting what you need when you need it. Investors usually measure it with **volatility** (how much returns swing) and **drawdown** (how far value falls from a peak).

## 2. How It Works
**Measures of risk:**

| Measure | Meaning |
|---|---|
| Standard deviation | Typical spread of yearly returns around the average |
| Maximum drawdown | Largest peak-to-trough fall |
| Probability of loss over your horizon | Chance of ending with less than you put in |
| Permanent loss | Losing money for good (fraud, a failed company); worse than temporary falls |

**Average vs compound return.** The simple average of yearly returns (arithmetic mean) overstates what you actually earn. What matters is the **compound annual growth rate (CAGR)**:

CAGR = (ending value ÷ starting value)^(1/years) − 1

Volatility drags CAGR below the average. Extreme case: +50% then −50% averages 0%, but BDT 100 becomes 150, then 75. You lost 25%.

**Recovering from losses needs bigger gains:** a 20% loss needs a 25% gain to recover; a 50% loss needs 100%.

**Time horizon changes risk.** Over one year, stocks can lose a lot. Over 15–20 years, broad stock markets in major economies have historically been far more likely to deliver positive real returns, though not guaranteed. Money needed within about 3–5 years shouldn't depend on equities.

**The risk premium.** Investors demand extra expected return for bearing extra risk. A "high return with no risk" offer means either the risk is hidden or it is a scam.

## 3. Worked Example
Rahim compares a deposit at 9% with a hypothetical stock fund over five years:

```python
import statistics as st

returns = {
    "Deposit": [0.09, 0.09, 0.09, 0.09, 0.09],
    "Stock fund": [0.25, -0.15, 0.30, -0.05, 0.12],
}
for name, rs in returns.items():
    mean = st.mean(rs)
    sd = st.stdev(rs)
    growth = 1.0
    for r in rs:
        growth *= 1 + r
    cagr = growth ** (1 / len(rs)) - 1
    print(f"{name:<10} mean {mean:6.2%}  stdev {sd:6.2%}  CAGR {cagr:6.2%}  "
          f"1,00,000 -> {100_000 * growth:,.0f}")
```

Output:

```text
Deposit    mean  9.00%  stdev  0.00%  CAGR  9.00%  1,00,000 -> 153,862
Stock fund mean  9.40%  stdev 19.22%  CAGR  8.00%  1,00,000 -> 146,965
```

The stock fund's average return (9.4%) is higher than the deposit's, but volatility drags its compound return down to 8.0%, and over this particular five years it ends lower. This is one made-up sample: over longer periods, equities have historically earned a meaningful premium. The lesson is to judge investments by CAGR and to expect volatility, not to avoid equities.

## 4. Pitfalls
- **Judging by average returns.** Fix: use CAGR, which reflects actual growth.
- **Ignoring time horizon.** Fix: match risky assets to long horizons only.
- **Believing high return with low risk.** Fix: treat it as a warning sign.
- **Confusing volatility with permanent loss.** A diversified fund falling 20% is temporary for a long-term holder; a single fraudulent company going to zero is permanent. Fix: diversify to reduce permanent-loss risk.
- **Selling after a crash.** It turns temporary losses into permanent ones. Fix: decide your allocation in calm times and stick to it.

## 5. Try It
1. An investment returns +30%, −20%, +10%. What is its arithmetic mean and CAGR?
2. A fund fell 40%. What gain does it need to get back to the starting value?

<details><summary>Answer</summary>
1. Mean = 6.67%. Growth = 1.3 × 0.8 × 1.1 = 1.144; CAGR = 1.144^(1/3) − 1 ≈ 4.59%.
2. 1 ÷ 0.6 − 1 ≈ 66.7%.
</details>

## 6. Recall
Q: What is volatility, and how is it usually measured?
A: How much returns swing around their average, usually measured by standard deviation.

Q: Why is CAGR lower than the arithmetic average when returns are volatile?
A: Losses hit a larger base and gains then work on a smaller base, so volatility drags down compound growth.

Q: What gain is needed to recover from a 50% loss?
A: 100%.

Q: Why should money needed within 3–5 years not depend on equities?
A: Equities can fall sharply over short periods, and there may not be time to recover.

@@ 3 | TOPIC | Diversification and Correlation | Combining assets that don't move together to lower risk | MUST
# Diversification and Correlation

## 1. In Simple Words
**Analogy: selling umbrellas and sunglasses.** A shop selling only umbrellas does well in the monsoon and badly in dry months. A shop selling both has steadier income all year, because the products do well at different times.

| Umbrella and sunglasses shop | Portfolio |
|---|---|
| Umbrellas | One asset |
| Sunglasses | Another asset that does well at different times |
| Weather | Economic conditions |
| Steadier income | Lower portfolio volatility |

**Diversification** means spreading money across many investments so that no single failure hurts much. It works best when the investments have low **correlation**: they don't all rise and fall together. It's often called the only free lunch in investing, because it can lower risk without lowering expected return.

## 2. How It Works
**Correlation** ranges from −1 to +1:

| Correlation | Meaning | Diversification benefit |
|---|---|---|
| +1 | Move perfectly together | None |
| 0 | Unrelated | Good |
| −1 | Move perfectly opposite | Maximum (in theory) |

**Portfolio volatility for two assets:**

σp = √(w1²σ1² + w2²σ2² + 2·w1·w2·σ1·σ2·ρ)

where w = weights, σ = standard deviations, ρ = correlation.

**Two kinds of risk:**
- **Specific (unsystematic) risk:** risk of one company or sector (fraud, a failed product). Diversification can remove most of it. Studies suggest a portfolio of a few dozen stocks across sectors removes much of it; a broad index fund removes nearly all.
- **Market (systematic) risk:** risk of the whole market falling (recession, crisis). Diversifying within stocks can't remove it; only mixing asset classes reduces it.

**Ways to diversify:**
1. Across companies (many stocks, not 3–4).
2. Across sectors (not only banks, or only pharma).
3. Across asset classes (equity, fixed income, gold).
4. Across countries, where rules allow (difficult for Bangladeshi residents given foreign-exchange restrictions; verify current rules).
5. Across time (investing regularly rather than all at once; see *Dollar-Cost Averaging*).

**Caution:** correlations rise in crises; many assets fall together in a panic. Diversification reduces risk, it doesn't eliminate it.

## 3. Worked Example
Two assets, each with 20% volatility, combined 50/50:

```python
import math

def portfolio_sd(w1, sd1, sd2, corr):
    w2 = 1 - w1
    var = (w1 * sd1) ** 2 + (w2 * sd2) ** 2 + 2 * w1 * w2 * sd1 * sd2 * corr
    return math.sqrt(var)

for corr in (1.0, 0.5, 0.0, -0.5):
    print(f"correlation {corr:+.1f}: portfolio stdev {portfolio_sd(0.5, 0.20, 0.20, corr):.2%}")
```

Output:

```text
correlation +1.0: portfolio stdev 20.00%
correlation +0.5: portfolio stdev 17.32%
correlation +0.0: portfolio stdev 14.14%
correlation -0.5: portfolio stdev 10.00%
```

With zero correlation, risk drops from 20% to about 14% with no change in expected return (if both assets expect the same return).

**Rahim's friend's portfolio:** BDT 5 lakh in four DSE stocks, all banks. That's poorly diversified: one sector, highly correlated, exposed to banking-sector problems such as bad loans. A better approach: a diversified mutual fund, or holdings spread across sectors, combined with fixed income.

## 4. Pitfalls
- **Owning many products in one sector.** Ten bank shares are not diversified. Fix: spread across sectors and asset classes.
- **Overconcentration in your employer's or industry's stock.** Your job and investments fail together. Fix: limit exposure to your own industry.
- **Expecting diversification to prevent all losses.** Fix: it reduces specific risk; market risk remains.
- **Diworsification:** owning dozens of overlapping funds. Fix: check what each fund holds.
- **Ignoring correlation spikes in crises.** Fix: hold genuinely different assets (fixed income, gold) alongside equities.

## 5. Try It
1. Use the code to compute portfolio volatility for 70% in an asset with 25% volatility and 30% in one with 5% volatility, correlation 0.1.
2. Why doesn't adding more bank stocks diversify a portfolio of bank stocks much?

<details><summary>Answer</summary>
1. portfolio_sd(0.7, 0.25, 0.05, 0.1) ≈ 17.71%.
2. They are highly correlated: the same sector risks (bad loans, regulation, interest rates) hit them all.
</details>

## 6. Recall
Q: What is diversification?
A: Spreading money across many investments so no single failure hurts much, ideally ones that don't move together.

Q: What does correlation measure?
A: How closely two investments move together, from −1 (opposite) to +1 (identical).

Q: Which risk can diversification remove, and which can't it?
A: It can remove most company-specific risk but not market-wide (systematic) risk.

Q: Why is diversification called a free lunch?
A: It can lower risk without lowering expected return.

@@ 2 | MODULE | Building a portfolio | Allocation, index vs active, fees, rebalancing and regular investing | MUST
# Building a portfolio

Research consistently finds that the mix of asset classes in a portfolio explains most of the variation in its returns over time, much more than which individual stocks or funds were picked. So the most important investing decision is asset allocation.

This section covers choosing an allocation, implementing it cheaply (index vs active, fees), and maintaining it (rebalancing, dollar-cost averaging). Together these make a simple, robust system that a busy software engineer can run in an hour a quarter.

@@ 3 | TOPIC | Asset Allocation | Choosing the equity, fixed income and gold mix for your goals and risk | MUST
# Asset Allocation

## 1. In Simple Words
**Analogy: a ship's ballast.** A ship carries heavy ballast low in the hull so it doesn't capsize in storms, and sails to catch the wind. Too much ballast and it barely moves; too little and one gust tips it over.

| Ship | Portfolio |
|---|---|
| Sails | Equities (growth) |
| Ballast | Fixed income and cash (stability) |
| Weather | Market conditions |
| Ship's design for its voyage | Allocation designed for your goals and horizon |

**Asset allocation** is how you divide money between asset classes. It sets most of your portfolio's long-run return and its ups and downs. It should depend on your goals, time horizon, risk capacity and risk tolerance, not on market predictions.

## 2. How It Works
**Four inputs:**

| Input | Question | Effect |
|---|---|---|
| Time horizon | When will you need the money? | Longer → more equity possible |
| Risk capacity | Could you survive a big fall financially? (stable income, emergency fund, few dependants) | Higher → more equity possible |
| Risk tolerance | Will you stay calm in a 30% fall? | Lower → less equity, or you'll sell at the bottom |
| Need | What return do your goals require? | Don't take more risk than you need |

**Goal-based buckets.** Different goals get different allocations:

| Goal horizon | Typical allocation |
|---|---|
| Under 3 years | Cash and short-term deposits |
| 3–7 years | Mostly fixed income, some equity |
| Over 7 years | Equity-heavy, with fixed income ballast |

**Rules of thumb** (starting points, not answers): equity % ≈ 100 or 110 minus age. A 28-year-old would get 72–82% equity. Adjust for local conditions, personal risk tolerance and the quality of available products.

**Include everything:** your PF and any Sanchayapatra are fixed income; count them in the allocation.

**Illustrative expected return and risk** (assumed: equity 12% return with 22% volatility, fixed income 9% with 2%, gold 7% with 15%, low correlations; not forecasts):

| Equity / fixed income / gold | Expected return | Volatility |
|---|---|---|
| 20 / 80 / 0 | 9.6% | 4.8% |
| 40 / 55 / 5 | 10.1% | 9.0% |
| 60 / 35 / 5 | 10.7% | 13.3% |
| 80 / 15 / 5 | 11.3% | 17.6% |

Under these assumptions, each step up in equity adds about half a point of expected return but much more volatility. With fixed income paying high nominal rates (as Bangladeshi savings instruments have in some periods), the extra reward for equity risk can look thin, which is a real local consideration.

## 3. Worked Example
Rahim's long-term retirement bucket (excluding the emergency fund):
- Horizon: 30 years. Risk capacity: good (stable job in demand, emergency fund growing, no debt soon). Risk tolerance: untested; he has never seen a crash with his own money.
- Rule of thumb: 72–82% equity.

He chooses **60% equity, 35% fixed income, 5% gold** as a start, planning to move toward 70% equity after he has lived through at least one market fall without selling. Fixed income includes his PF (which is large today), so new money will go mostly into equity until he reaches 60%.

For his 5-year flat down-payment goal, he uses a separate bucket: **20% equity, 80% fixed income** (FDRs, Sanchayapatra, DPS).

## 4. Pitfalls
- **Choosing allocation after a rally.** Recent gains make risk feel small. Fix: decide using a written risk questionnaire and your goals, not last year's returns.
- **Ignoring the PF and existing holdings.** Fix: count everything when measuring allocation.
- **One allocation for all goals.** Fix: separate buckets by horizon.
- **Overestimating tolerance.** Fix: start more conservatively and increase after experiencing a downturn.
- **Changing allocation with every news headline.** Fix: change only when your life or goals change.

## 5. Try It
1. Write down your horizon, risk capacity and risk tolerance, and choose an allocation for your longest goal.
2. A 45-year-old plans to buy a house in 2 years with savings of BDT 30 lakh. Should that money be 80% equity?

<details><summary>Answer</summary>
2. No. A 2-year goal belongs in cash and short-term fixed income; a market fall could delay the purchase.
</details>

## 6. Recall
Q: What is asset allocation?
A: How a portfolio is divided between asset classes such as equity, fixed income and gold.

Q: What four inputs shape an allocation?
A: Time horizon, risk capacity, risk tolerance and the return your goals need.

Q: What is the "100 or 110 minus age" rule?
A: A rough starting point for the equity percentage, to be adjusted for personal and local factors.

Q: Why use separate allocations for separate goals?
A: Goals with different horizons can tolerate different levels of risk.

@@ 3 | TOPIC | Index Funds vs Active Management | Why low-cost market tracking beats most stock pickers, and local limits | MUST
# Index Funds vs Active Management

## 1. In Simple Words
**Analogy: guessing the number of sweets in a jar.** Individual guesses are wildly off, but the average of many guesses is often very close. Beating that average consistently is extremely hard, and if you pay someone for each guess, their errors plus their fees usually do worse than the average.

| Sweets jar | Investing |
|---|---|
| The crowd's average guess | The market index |
| A confident individual guesser | An active fund manager |
| Fee per guess | Management fees and trading costs |
| Averaging all guesses for free | Buying a low-cost index fund |

An **index fund** (or index ETF) simply holds the companies in a market index, aiming to match the market's return at very low cost. An **active fund** pays a manager to pick investments and try to beat the market. After fees, most active funds fail to beat their index over long periods.

## 2. How It Works
**The arithmetic of active management.** Before costs, the average actively managed taka must earn the market return, because together active investors *are* the market. After costs, the average active taka must earn less than the market. Index funds have lower costs, so on average they come out ahead.

**The evidence.** S&P's SPIVA reports, which compare active funds with their benchmarks, have repeatedly found that a large majority of actively managed US equity funds underperform their benchmark over 10–15 years (often 80–90%; verify the latest SPIVA report). Similar patterns appear in many other markets. Past winners rarely stay winners.

| | Index investing | Active investing |
|---|---|---|
| Goal | Match the market | Beat the market |
| Cost | Very low (often 0.03–0.2% a year globally) | Higher (often 1–2%+) |
| Turnover and taxes | Low | Higher |
| Manager risk | None | Manager may underperform or leave |
| Effort for you | Minimal | Choosing and monitoring managers |

**When active can make sense:** in less efficient markets where information is poor and some skilled managers may add value, or where no index product exists. But it is hard to identify skill in advance.

**The Bangladesh situation.** The DSE publishes indices such as DSEX (broad), DS30 (blue chips) and DSES (Shariah) (verify current index names). Low-cost index funds tracking them have been limited, and many local mutual funds have had mixed or weak track records (verify current products and performance with BSEC and fund factsheets). Practical options for a Bangladeshi resident:
1. A few well-managed, diversified mutual funds with reasonable fees and transparent holdings.
2. A self-built, diversified basket of fundamentally sound large companies across sectors, held for the long term with low trading.
3. Any genuine low-cost index product that becomes available.

## 3. Worked Example
**Global (USD) example.** An investor puts USD 10,000 into a broad US index fund with a 0.05% fee versus an active fund charging 1.5% that matches the index before fees. At 8% gross for 30 years:
- Index: 10,000 × 1.0795^30 ≈ **USD 99,238**
- Active: 10,000 × 1.065^30 ≈ **USD 66,144**

The active fund needs to beat the market by 1.45% a year, every year, just to break even with the index.

**Rahim's choice.** For his equity bucket, he'll split new money between two diversified open-end mutual funds with long records and moderate fees, plus a small basket of large DSE companies across 6–8 sectors that he will hold and rarely trade. He'll compare each fund's return with DSEX every year (see *Mutual Funds and NAV*).

## 4. Pitfalls
- **Picking funds by last year's return.** Winners rarely repeat. Fix: look at long-term records, costs and process.
- **Believing a smart manager can always beat the market.** Fix: compare after fees with an index over 5–10 years.
- **Ignoring fees.** Fix: always check the expense ratio and loads.
- **Assuming index funds exist everywhere.** Fix: check local products; where absent, use diversified low-cost alternatives.
- **Trading frequently.** Costs and taxes add up and timing usually fails. Fix: buy and hold diversified holdings.

## 5. Try It
1. Find the expense ratio of any mutual fund you hold or are considering.
2. Why must the average actively managed taka underperform the market after costs?

<details><summary>Answer</summary>
2. All investors together own the market, so before costs active investors as a group earn the market return. Their higher costs then push their average below it.
</details>

## 6. Recall
Q: What is an index fund?
A: A fund that holds the companies in a market index, aiming to match its return at low cost.

Q: What do SPIVA-type studies typically find?
A: Most actively managed funds underperform their benchmark index over long periods.

Q: Why do index funds tend to win over the long run?
A: They capture the market return at lower costs than the average active fund.

Q: What are practical equity options in Bangladesh where index funds are limited?
A: Diversified, reasonably priced mutual funds and a diversified long-term basket of sound large companies.

@@ 3 | TOPIC | Fees and Cost Drag | How small percentage fees compound into large losses | MUST
# Fees and Cost Drag

## 1. In Simple Words
**Analogy: a small leak in a water pipe.** A drip a second seems trivial. Over a year, it wastes thousands of litres. Fees are drips from your returns, every year, compounding.

| Leaking pipe | Investment fees |
|---|---|
| Drip per second | Annual fee percentage |
| Water flowing through | Your growing portfolio |
| Water lost in a year | Fees paid, plus the growth they would have earned |
| Fixing the leak early | Choosing low-cost products from the start |

A fee of 2% a year sounds small next to a 10% return, but it takes about a fifth of your return every year, and the money lost would itself have compounded.

## 2. How It Works
**Types of costs:**

| Cost | What it is |
|---|---|
| Expense ratio / management fee | Annual percentage of assets charged by a fund |
| Front-end or back-end load | Fee to buy or sell fund units (where charged) |
| Brokerage commission | Paid per trade on the stock exchange |
| Bid-ask spread and market impact | Hidden cost of trading, larger for illiquid shares |
| Taxes on trading gains and dividends | Higher with frequent trading (Phase 9) |
| Account fees | BO account maintenance, custody fees |

**Net return ≈ gross return − annual costs.** Since costs are certain and returns aren't, cutting costs is the most reliable way to improve results.

**Fee as a share of return:** 2% fee ÷ 10% gross return = 20% of your return goes to fees. In real terms it's worse: if inflation is 7%, real gross return is about 3%, and a 2% fee takes two-thirds of it.

## 3. Worked Example
BDT 10,000 a month for 30 years at 10% gross:

```python
def grow_sip(monthly, gross_return, annual_fee, years):
    net = gross_return - annual_fee
    i = net / 12
    value = 0.0
    for _ in range(years * 12):
        value = value * (1 + i) + monthly
    return value

for fee in (0.002, 0.01, 0.02):
    v = grow_sip(10_000, 0.10, fee, 30)
    print(f"fee {fee:.1%}: {v:>12,.0f}")
```

Output:

```text
fee 0.2%:   21,662,857
fee 1.0%:   18,307,435
fee 2.0%:   14,903,594
```

A 2% fee instead of 0.2% costs Rahim about **BDT 67.6 lakh** over 30 years, roughly **31%** of his final value, even though he contributed the same BDT 36 lakh either way.

**Trading costs.** If Rahim traded his DSE shares frequently, paying brokerage on each buy and sell (commission rates vary by broker; verify current rates) plus spreads, these costs would add up quickly. A buy-and-hold approach keeps them small.

## 4. Pitfalls
- **Ignoring "small" percentages.** Fix: convert fees into taka over your full horizon.
- **Paying for active management that doesn't beat the index.** Fix: compare after-fee performance with the benchmark.
- **Overtrading.** Commissions, spreads and taxes eat returns. Fix: trade rarely.
- **Hidden costs in insurance-investment products.** Fix: compute the IRR (see *Term vs Whole Life*).
- **Choosing a product only because it's cheap.** Fix: cost matters most among comparable, sound products; quality and diversification still come first.

## 5. Try It
1. Using the code, how much does a 1.5% fee cost compared with 0.5% on BDT 5,000 a month for 25 years at 11% gross?
2. Why is reducing fees more reliable than seeking higher returns?

<details><summary>Answer</summary>
1. About BDT 72.3 lakh at 0.5% versus about BDT 61.0 lakh at 1.5%, a difference of roughly BDT 11.3 lakh.
2. Fees are certain and within your control; future returns are uncertain.
</details>

## 6. Recall
Q: Why do small fees matter so much over long periods?
A: They are taken every year and the lost money would have compounded too.

Q: What share of a 10% gross return does a 2% fee take?
A: About 20%.

Q: In Rahim's 30-year SIP, how much did a 2% fee cost versus 0.2%?
A: About BDT 67.6 lakh, roughly 31% of the final value.

Q: Name three types of investing costs.
A: Fund expense ratios, brokerage commissions and trading spreads (also loads, account fees and taxes).

@@ 3 | TOPIC | Rebalancing | Restoring your target allocation and selling high, buying low by rule | SHOULD
# Rebalancing

## 1. In Simple Words
**Analogy: trimming a hedge.** You decide the hedge should be a certain shape. Some parts grow faster than others, so periodically you trim them back to the shape you chose.

| Hedge | Portfolio |
|---|---|
| Chosen shape | Target allocation |
| Parts that grow faster | Assets that rose more |
| Trimming | Selling some of the winners |
| Filling gaps | Buying more of what fell behind |

**Rebalancing** is bringing your portfolio back to its target allocation after market moves have pushed it off. It controls risk (stops equities from drifting to 80% when you chose 60%) and enforces a disciplined "sell relatively high, buy relatively low" habit without forecasting.

## 2. How It Works
**Two common rules:**

| Method | How | Pros and cons |
|---|---|---|
| Calendar | Rebalance once a year (or every six months) | Simple; may miss big drifts in between |
| Threshold (band) | Rebalance when an asset class drifts more than, say, 5 percentage points from target | Responds to big moves; needs more monitoring |

Many people combine them: check every six months, act only if a band is breached.

**Ways to rebalance (cheapest first):**
1. **Direct new contributions** to the underweight asset (no selling, no costs or taxes).
2. **Direct income** (dividends, interest) to the underweight asset.
3. **Sell the overweight and buy the underweight** (costs and possibly taxes).

**Why it helps:**
- Keeps risk at the level you chose.
- Removes emotion: you buy what has fallen and trim what has soared, by rule.
- Can modestly improve risk-adjusted returns, though in a long bull market it may slightly reduce returns versus letting equities run. Its main job is risk control.

## 3. Worked Example
Rahim's portfolio a few years from now: BDT 10,00,000 at a target of 60% equity, 40% fixed income (ignoring gold for simplicity).

| | Start | After a year (equity +30%, fixed income +5%) | Target 60/40 | Action |
|---|---|---|---|---|
| Equity | 6,00,000 | 7,80,000 (65%) | 7,20,000 | Sell 60,000 |
| Fixed income | 4,00,000 | 4,20,000 (35%) | 4,80,000 | Buy 60,000 |
| Total | 10,00,000 | 12,00,000 | 12,00,000 | |

Equity drifted to 65%, at his 5-point band edge. Instead of selling, Rahim can direct his next months of new contributions (say BDT 30,000 a month) entirely into fixed income for two months, reaching the target without selling anything. Had the market fallen 30% instead, the same rule would have him buying equities when they were cheap, exactly when his instincts would say sell.

## 4. Pitfalls
- **Never rebalancing.** Equity drifts up in bull markets and your risk grows unnoticed. Fix: set a calendar reminder.
- **Rebalancing too often.** Costs and taxes add up. Fix: annually, or when bands are breached.
- **Selling when new money could do the job.** Fix: rebalance with contributions first.
- **Abandoning the rule in a crash.** That is when it matters most. Fix: write the rule into your investment policy statement (Phase 11).
- **Forgetting the PF and other accounts.** Fix: rebalance across your whole portfolio.

## 5. Try It
1. Your target is 70/30. After a crash, equity is BDT 4,90,000 and fixed income BDT 3,10,000. What trade restores the target?
2. Why is rebalancing with new contributions preferred?

<details><summary>Answer</summary>
1. Total 8,00,000; target equity 5,60,000. Buy BDT 70,000 of equity and sell BDT 70,000 of fixed income (or direct new money to equity).
2. It avoids selling costs and taxes and is psychologically easier.
</details>

## 6. Recall
Q: What is rebalancing?
A: Bringing a portfolio back to its target allocation after market moves cause drift.

Q: What are the two common rebalancing rules?
A: Calendar (for example annually) and threshold (when an asset drifts beyond a set band).

Q: What is the cheapest way to rebalance?
A: Direct new contributions and income to the underweight asset class.

Q: What is the main purpose of rebalancing?
A: To keep the portfolio's risk at the level you chose.

@@ 3 | TOPIC | Dollar-Cost Averaging vs Lump Sum | Regular investing, average cost and what the evidence says | NICE
# Dollar-Cost Averaging vs Lump Sum

## 1. In Simple Words
**Analogy: buying rice every month instead of all at once.** If you buy the same taka amount of rice each month, you automatically get more kilos when it's cheap and fewer when it's expensive. You never need to guess the best month.

| Buying rice monthly | Dollar-cost averaging |
|---|---|
| Fixed taka each month | Fixed amount invested each period |
| More kilos when cheap | More units when prices are low |
| No guessing the best month | No market timing |

**Dollar-cost averaging (DCA)** means investing a fixed amount at regular intervals regardless of price. A **lump sum** means investing all available money at once. For salaried people, investing monthly from salary is natural DCA. The real debate is what to do with a windfall: invest it all now, or spread it out?

## 2. How It Works
**Why DCA lowers your average cost:** a fixed amount buys more units at low prices, so your average cost per unit ends up below the simple average price over the period.

**Lump sum vs DCA for a windfall:**

| | Lump sum | DCA over, say, 6–12 months |
|---|---|---|
| Expected return | Higher on average (markets rise more often than they fall, so money invested sooner usually earns more) | Slightly lower on average |
| Regret if market falls right after | High | Lower |
| Behaviour | Needs nerves | Easier to stick with |

Studies of US and other markets (for example by Vanguard) have found that lump-sum investing beat DCA roughly two-thirds of the time over typical periods (verify latest research). DCA is a behavioural tool: it trades a little expected return for less regret.

**Practical rules:**
- Salary investing: automate a monthly SIP on payday. This is DCA by default and is ideal.
- Windfalls: if you'd panic seeing a big fall right after investing, spread the amount over 3–12 months on a fixed schedule. Otherwise lump sum (within your allocation) is fine.
- Never use DCA as an excuse to keep money in cash indefinitely.

## 3. Worked Example
Rahim invests BDT 10,000 a month for five months in a fund whose unit price moves 100 → 80 → 60 → 80 → 100.

| Month | Price | Units bought |
|---|---|---|
| 1 | 100 | 100.00 |
| 2 | 80 | 125.00 |
| 3 | 60 | 166.67 |
| 4 | 80 | 125.00 |
| 5 | 100 | 100.00 |
| **Total** | | **616.67** |

- Total invested: BDT 50,000
- Average cost per unit: 50,000 ÷ 616.67 = **BDT 81.08**
- Simple average price: (100 + 80 + 60 + 80 + 100) ÷ 5 = **BDT 84.00**
- Value at month 5 (price 100): 616.67 × 100 = **BDT 61,667**

The price ended exactly where it started, yet his DCA investment gained 23%. A lump sum of 50,000 in month 1 would be worth just 50,000. In this V-shaped market DCA won; in a steadily rising market the lump sum would have won.

## 4. Pitfalls
- **Stopping the SIP when markets fall.** That's when DCA buys cheapest. Fix: automate and leave it running.
- **Waiting for a "dip" to start.** Time out of the market usually costs more. Fix: start the SIP now.
- **Thinking DCA guarantees profit.** If prices fall and stay down, you still lose. Fix: combine DCA with diversification.
- **Holding a windfall in cash for years "to DCA".** Fix: set a fixed schedule of 3–12 months and follow it.
- **Ignoring transaction costs on very small purchases.** Fix: choose an interval where costs are negligible.

## 5. Try It
1. Compute DCA average cost if BDT 6,000 a month buys at 50, 40, 60.
2. You receive a BDT 3 lakh bonus and your plan says it goes to equity. Lump sum or DCA?

<details><summary>Answer</summary>
1. Units = 120 + 150 + 100 = 370. Average cost = 18,000 ÷ 370 ≈ BDT 48.65, below the simple average price of 50.
2. Either is reasonable. Lump sum has higher expected return; if a fall right after would make you panic, spread it over 3–6 months on a fixed schedule.
</details>

## 6. Recall
Q: What is dollar-cost averaging?
A: Investing a fixed amount at regular intervals regardless of price.

Q: Why is the DCA average cost below the average price?
A: A fixed amount buys more units when prices are low and fewer when they are high.

Q: Which usually earns more for a windfall, lump sum or DCA?
A: Lump sum, roughly two-thirds of the time in historical studies, because markets rise more often than they fall.

Q: What is the main benefit of DCA?
A: It reduces regret and makes it easier to keep investing through market falls.
