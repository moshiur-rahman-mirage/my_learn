@@ 1 | MODULE | Phase 7 - Investments | How companies account for debt and equity securities they hold | 
# Phase 7: Investments

Companies park spare cash in bonds and shares, or buy a stake in another business. The accounting depends on two questions: what kind of security is it (debt or equity), and what does the investor intend or control (hold to collect, trade for profit, or influence the investee). The answers decide the measurement basis (amortized cost, fair value through net income, fair value through OCI, or the equity method) and where gains and losses show up.

This phase starts with the classification map and then works through each category with the same pattern: purchase, income during the holding period, year-end measurement, and sale. The running thread is the same fictional bond (face 100,000, 5% coupon, 3 years, market rate 6%) so you can compare how amortized cost, FVNI and FVOCI treat identical facts.

Rules referenced: US GAAP ASC 320 and ASC 321 (debt and equity securities), ASC 323 (equity method); IFRS 9 (financial instruments) and IAS 28 (associates). Verify current version before citing.

```mermaid
flowchart LR
    A["Classification"] --> B["Debt: HTM, trading, AFS"]
    B --> C["Equity: FVNI"]
    C --> D["Equity method"]
```

@@ 2 | MODULE | Classification | The big map of investment categories | 
Before any journal entry you must classify the investment. This section gives you the decision tree that the rest of the phase fills in. Getting the category wrong changes both the balance sheet number and the profit number, so every later topic depends on it.

@@ 3 | TOPIC | Accounting for Investments Explained | Classify investments and pick the measurement basis | MUST
## 1. Concept Explained

Think of your investments as items in a household: a savings certificate you plan to keep until it matures, a stock you bought hoping to flip next month, and a share in a friend's restaurant where you also help choose the menu. You would track each differently. The first you value at what you will collect, the second at today's market price, the third by your share of the restaurant's profits.

Accounting does the same. The first question is the security type. Debt (bonds, notes) gives the right to receive interest and principal. Equity (shares) gives ownership. The second question is intent and influence. Debt can be held to maturity, traded, or available for sale. Equity is measured at fair value through net income unless the investor has significant influence (usually 20% to 50% of voting shares), which triggers the equity method, or control (above 50%), which triggers consolidation.

Under US GAAP, equity securities with readily determinable fair value no longer use an available-for-sale category (ASU 2016-01, verify current version). Under IFRS 9 classification depends on the business model and the contractual cash flows, giving amortized cost, FVOCI or FVTPL.

## 2. Formulas and Rules

```mermaid
flowchart TD
    S["Security"] --> T{"Debt or equity?"}
    T -->|"Debt"| D{"Intent"}
    D -->|"Hold to collect"| H["Amortized cost (HTM)"]
    D -->|"Trade"| TR["Fair value, gains in net income"]
    D -->|"Neither"| A["Fair value, gains in OCI (AFS)"]
    T -->|"Equity"| I{"Ownership"}
    I -->|"under 20%"| F["Fair value, gains in net income"]
    I -->|"20% to 50%"| E["Equity method"]
    I -->|"over 50%"| C["Consolidate"]
```

| Category | Balance sheet | Unrealized gain/loss | Income recognized |
|---|---|---|---|
| Held-to-maturity | Amortized cost | Not recognized | Effective interest |
| Trading (debt or equity) | Fair value | Net income | Interest or dividends |
| Available-for-sale (debt) | Fair value | OCI | Effective interest |
| Equity under 20% | Fair value | Net income | Dividends |
| Equity method | Cost plus share of earnings less dividends | Not applicable | Share of investee income |

Unrealized gain on fair value investments:

$$\text{Gain} = \text{Fair value}_{end} - \text{Carrying amount}_{start}$$

## 3. Sample Problem

Kestrel Trading Ltd holds the following at 31 December 2026. Classify each and state its year-end carrying amount.

1. 5-year bonds bought to collect interest; the company has intent and ability to hold. Amortized cost at year-end is 98,167; fair value is 98,500.
2. 10,000 shares of Orion Ltd (2% stake) bought for 50,000; fair value at year-end is 54,000.
3. 35% of Delta Mills for 700,000. Delta earned 100,000 net income and paid 10,000 total dividends to Kestrel.
4. 70% of Sable Ltd.

## 4. Solution

1. Held-to-maturity debt. Carrying amount is amortized cost: 98,167. The 333 difference to fair value is ignored.
2. Equity with no influence, measured at fair value through net income. Carrying amount 54,000. Unrealized gain 4,000 goes to net income.

| Account | Debit | Credit |
|---|---|---|
| Fair value adjustment (investment) | 4,000 | |
| Unrealized gain (net income) | | 4,000 |

3. Equity method. Share of income is $35\% \times 100{,}000 = 35{,}000$. Carrying amount: $700{,}000 + 35{,}000 - 10{,}000 = 725{,}000$.
4. Control, so Sable is consolidated line by line; no investment account appears in consolidated statements.

## 5. Pitfalls

- Using intent alone for equity. Equity securities are not "held to maturity". Fix: percentage ownership and influence decide.
- Treating 20% as a hard line. It is a presumption. Fix: look for board seats, technology dependence and material transactions.
- Recognizing unrealized HTM gains. Fix: HTM ignores fair value changes.
- Putting AFS equity gains in OCI under US GAAP. Fix: equity at fair value goes through net income.

## 6. Recall

Q: Which measurement basis applies to debt held to maturity?
A: Amortized cost using the effective interest method.

Q: What ownership range presumes significant influence?
A: Roughly 20% to 50% of voting shares, which triggers the equity method.

Q: Where do unrealized gains on trading securities go?
A: Net income.

Q: Where do unrealized gains on AFS debt go under US GAAP?
A: Other comprehensive income, accumulated in AOCI.

@@ 2 | MODULE | Debt investments | Held-to-maturity, trading and available-for-sale bonds | 
Debt investments earn interest and eventually return principal. Because a bond is usually bought at a discount or premium, the interest income is not equal to the cash coupon. The three categories differ only in how they treat fair value changes: ignore them (held to maturity), put them in profit (trading) or park them in OCI (available for sale). All three use the same bond, so you can compare outcomes.

@@ 3 | TOPIC | Debt Investments: Held-to-Maturity (Amortized Cost) | Effective-interest amortization of a bond held to maturity | MUST
## 1. Concept Explained

Imagine lending 97,327 to a friend who promises to repay 100,000 in three years plus 5,000 a year. Your real return is more than 5%, because you get back more principal than you lent. Each year you recognize your true return on the amount you still have outstanding, and the gap between that return and the cash coupon slowly grows the loan balance up to 100,000.

A held-to-maturity (HTM) investment works exactly this way. The investor has positive intent and ability to hold to maturity, so market price swings are irrelevant. The bond is carried at amortized cost: purchase price (plus transaction costs) adjusted for the amortization of discount or premium. Interest income uses the effective interest method: carrying amount times the market rate at purchase.

Under IFRS 9 the equivalent is the amortized cost category, available when the business model is to collect contractual cash flows and the cash flows are solely payments of principal and interest.

## 2. Formulas and Rules

$$P = \sum_{t=1}^{n}\frac{C}{(1+r)^t} + \frac{F}{(1+r)^n}$$

$$\text{Interest income}_t = r \times \text{Carrying amount}_{t-1}$$

$$\text{Amortization}_t = \text{Interest income}_t - C$$

- $P$ = purchase price, $F$ = face value, $C$ = coupon cash, $r$ = effective (market) rate per period, $n$ = periods.
- Discount: carrying amount rises toward face. Premium: carrying amount falls.

| Event | Debit | Credit |
|---|---|---|
| Purchase | Investment in bonds (HTM) | Cash |
| Interest, discount | Cash, Investment in bonds | Interest income |
| Interest, premium | Cash | Interest income, Investment in bonds |
| Maturity | Cash | Investment in bonds |

## 3. Sample Problem

On 1 January 2026 Lotus Corp buys 100,000 face value bonds, 5% coupon paid each 31 December, maturing in 3 years, when the market rate is 6%. Lotus classifies them HTM. Compute the purchase price (round to the dollar), prepare the amortization schedule, and journalize the 2026 interest and the 2028 maturity. Fair value at 31 December 2026 is 98,500.

## 4. Solution

Price: $5{,}000 \times 2.67301 + 100{,}000 \times 0.83962 = 97{,}327$ (rounded).

| Year | Opening | Interest at 6% | Cash 5% | Amortization | Closing |
|---|---|---|---|---|---|
| 2026 | 97,327 | 5,840 | 5,000 | 840 | 98,167 |
| 2027 | 98,167 | 5,890 | 5,000 | 890 | 99,057 |
| 2028 | 99,057 | 5,943 | 5,000 | 943 | 100,000 |

Purchase:

| Account | Debit | Credit |
|---|---|---|
| Investment in bonds (HTM) | 97,327 | |
| Cash | | 97,327 |

2026 interest:

| Account | Debit | Credit |
|---|---|---|
| Cash | 5,000 | |
| Investment in bonds (HTM) | 840 | |
| Interest income | | 5,840 |

The 98,500 fair value is ignored; the balance sheet shows 98,167. At maturity: Dr Cash 100,000, Cr Investment in bonds 100,000 (the 2028 interest entry is booked first).

## 5. Pitfalls

- Computing interest as the coupon rate times face. Fix: effective rate times opening carrying amount.
- Amortizing straight-line without being told. Fix: effective interest unless the difference is immaterial.
- Booking a fair value adjustment. Fix: HTM stays at amortized cost; only credit losses (CECL, verify current version) or impairment adjust it.
- Using the wrong direction for premium. Fix: premium reduces carrying amount.

## 6. Recall

Q: How is annual interest income on an HTM bond computed?
A: Market rate at purchase times the opening carrying amount.

Q: Does fair value matter for an HTM bond?
A: No, it is carried at amortized cost and fair value changes are not recorded.

Q: What happens to the carrying amount of a discount bond over time?
A: It rises to face value at maturity.

@@ 3 | TOPIC | Debt Investments: Trading Securities (FVNI) | Fair value through net income for debt held for short-term profit | MUST
## 1. Concept Explained

Picture a market stall owner who buys crates of mangoes each morning to resell by evening. The mangoes on the shelf are always priced at today's market rate, and any change in price shows up immediately in the day's profit. Nobody cares what the owner originally paid.

Trading securities are bonds bought principally to sell in the near term. They are reported at fair value, and every unrealized change in fair value goes through net income, so profit swings with the market. Interest is booked as earned. Because you plan to sell, effective interest amortization is generally not performed; the fair value adjustment captures price movement, including the pull to par. Trading securities are usually current assets, and their cash flows are operating cash flows.

Under IFRS 9 this is fair value through profit or loss (FVTPL).

## 2. Formulas and Rules

$$\text{Unrealized gain (loss)} = FV_{end} - \text{Carrying amount}_{start}$$

$$\text{Realized gain (loss)} = \text{Proceeds} - \text{Carrying amount at sale}$$

| Event | Debit | Credit |
|---|---|---|
| Purchase (cost excludes brokerage, which is expensed) | Trading investment | Cash |
| Interest received | Cash | Interest income |
| Fair value up | Trading investment (FV adjustment) | Unrealized gain, net income |
| Fair value down | Unrealized loss, net income | Trading investment |
| Sale | Cash | Trading investment; gain or loss for the difference |

## 3. Sample Problem

Lotus Corp instead classifies the same bonds as trading. It buys them for 97,327 on 1 January 2026. Fair values: 98,000 at 31 December 2026; 97,500 at 31 December 2027. On 2 January 2028 it sells them for 97,900. Coupons of 5,000 are received each year. Journalize 2026, 2027 and the sale.

## 4. Solution

2026:

| Account | Debit | Credit |
|---|---|---|
| Cash | 5,000 | |
| Interest income | | 5,000 |
| Trading investment | 673 | |
| Unrealized gain (net income) | | 673 |

Gain: $98{,}000 - 97{,}327 = 673$.

2027: interest entry repeats. Fair value change: $97{,}500 - 98{,}000 = -500$.

| Account | Debit | Credit |
|---|---|---|
| Unrealized loss (net income) | 500 | |
| Trading investment | | 500 |

Sale on 2 January 2028: carrying amount 97,500, proceeds 97,900, gain 400.

| Account | Debit | Credit |
|---|---|---|
| Cash | 97,900 | |
| Trading investment | | 97,500 |
| Realized gain on sale | | 400 |

Total income over the life: interest 10,000 + 673 - 500 + 400 = 10,573, equal to total cash 10,000 + 97,900 less 97,327.

## 5. Pitfalls

- Sending unrealized gains to OCI. Fix: trading gains hit net income.
- Computing the realized gain against original cost. Fix: compare proceeds with the current carrying amount.
- Capitalizing brokerage fees. Fix: expense them for FVNI items.
- Double counting gains at sale. Fix: only the movement since the last fair value adjustment is new.

## 6. Recall

Q: Where do unrealized gains on trading securities appear?
A: In net income, in the period the fair value changes.

Q: How is the gain on sale of a trading security measured?
A: Proceeds minus the last carrying amount (fair value).

Q: What is the IFRS 9 label for trading investments?
A: Fair value through profit or loss (FVTPL).

@@ 3 | TOPIC | Debt Investments: Available for Sale (FVOCI) | Fair value with changes in OCI and reclassification on sale | MUST
## 1. Concept Explained

Think of a mortgage on a rental flat. The monthly rent follows a contract, so your income is steady, but you also keep an eye on what the flat would sell for. You do not want a paper valuation to distort this year's rent income, yet you want the balance sheet to show what the asset is worth now.

Available-for-sale (AFS) debt is the middle category: neither held to maturity nor traded. It is reported at fair value, but interest income is still computed with the effective interest method as for HTM, and the difference between fair value and amortized cost sits in other comprehensive income (OCI), accumulating in AOCI within equity. When the bond is sold, the accumulated amount is reclassified into net income.

Under IFRS 9 this is FVOCI with business model "collect and sell". Credit losses go through profit in both frameworks (verify current version).

## 2. Formulas and Rules

$$\text{OCI change} = (FV_{end} - \text{Amortized cost}_{end}) - \text{AOCI}_{start}$$

$$\text{Realized gain} = \text{Proceeds} - \text{Amortized cost at sale}$$

| Event | Debit | Credit |
|---|---|---|
| Interest | Cash, Investment (discount amortization) | Interest income |
| Fair value above amortized cost | Investment | Unrealized gain (OCI) |
| Fair value below amortized cost | Unrealized loss (OCI) | Investment |
| Sale | Cash, and AOCI loss balance | Investment, AOCI gain balance, realized gain |

Interest income and amortization are identical to the HTM schedule.

## 3. Sample Problem

Lotus Corp classifies the bonds (bought 1 January 2026 for 97,327) as AFS. Amortized costs: 98,167 (2026), 99,057 (2027). Fair values: 98,500 at 31 December 2026 and 98,800 at 31 December 2027. On 2 January 2028 Lotus sells for 99,100. Journalize the year-end fair value adjustments and the sale.

## 4. Solution

2026 interest is as in the HTM topic (interest income 5,840, amortization 840). Fair value adjustment: $98{,}500 - 98{,}167 = +333$.

| Account | Debit | Credit |
|---|---|---|
| Investment (FV adjustment) | 333 | |
| Unrealized gain on AFS (OCI) | | 333 |

2027: required AOCI is $98{,}800 - 99{,}057 = -257$. Existing AOCI is +333, so the change is $-257 - 333 = -590$.

| Account | Debit | Credit |
|---|---|---|
| Unrealized loss on AFS (OCI) | 590 | |
| Investment (FV adjustment) | | 590 |

Sale on 2 January 2028: carrying amount 98,800 (AOCI debit 257). Realized gain is $99{,}100 - 99{,}057 = 43$.

| Account | Debit | Credit |
|---|---|---|
| Cash | 99,100 | |
| Investment | | 98,800 |
| AOCI (clears debit balance) | | 257 |
| Gain on sale (net income) | | 43 |

Debits 99,100 equal credits 98,800 + 257 + 43 = 99,100.

## 5. Pitfalls

- Adjusting from fair value to prior fair value rather than to amortized cost. Fix: AOCI equals fair value minus amortized cost.
- Skipping amortization for AFS. Fix: effective interest still applies.
- Forgetting to reclassify AOCI at sale. Fix: realized gain is proceeds minus amortized cost.
- Showing OCI gains in net income. Fix: report them in the statement of comprehensive income.

## 6. Recall

Q: What is the balance in AOCI for an AFS bond at any date?
A: Fair value minus amortized cost.

Q: How is realized gain on an AFS bond computed?
A: Proceeds minus amortized cost.

Q: Does AFS use effective interest?
A: Yes, interest income is computed the same way as for HTM.

@@ 2 | MODULE | Equity investments | Fair value and the equity method | 
Shares work differently from bonds because there is no maturity and no fixed coupon. If you own a small stake you care about market price and dividends. If you own enough to influence the company, you share its fortunes, so the investment account follows the investee's earnings rather than its share price. These two topics cover both ends of that spectrum.

@@ 3 | TOPIC | Equity Investments: Trading Securities (FVNI) | Shares without significant influence at fair value through net income | MUST
## 1. Concept Explained

Owning 2% of a listed company is like holding a lottery ticket worth whatever the market pays today. You cannot steer the company, so you value the stake at its current price, and any rise or fall lands in your profit for the year. Dividends are just income when received.

Under US GAAP (ASC 321, verify current version) equity securities without significant influence are measured at fair value with changes in net income, whether or not you intended to trade. Transaction costs are expensed. Under IFRS 9 equity is FVTPL by default, with an irrevocable election to present changes in OCI for non-trading equity (no recycling to profit on sale).

## 2. Formulas and Rules

$$\text{Unrealized gain} = (P_{end} - P_{start}) \times \text{Shares}$$

$$\text{Dividend income} = \text{Dividend per share} \times \text{Shares}$$

| Event | Debit | Credit |
|---|---|---|
| Buy shares | Equity investment (cost) | Cash |
| Brokerage | Expense | Cash |
| Dividend | Cash | Dividend income |
| Price rise | Equity investment | Unrealized gain |
| Sale | Cash, loss | Equity investment, gain |

## 3. Sample Problem

On 1 March 2026 Zenith Ltd buys 10,000 shares of Orion Ltd at 20.00 each, paying brokerage of 2,000. It receives a dividend of 0.50 per share in July. The share price on 31 December 2026 is 23.00. On 15 February 2027 Zenith sells all shares at 22.00. Journalize.

## 4. Solution

Purchase: $10{,}000 \times 20 = 200{,}000$.

| Account | Debit | Credit |
|---|---|---|
| Equity investment (FVNI) | 200,000 | |
| Brokerage expense | 2,000 | |
| Cash | | 202,000 |

Dividend: $10{,}000 \times 0.50 = 5,000$. Dr Cash 5,000, Cr Dividend income 5,000.

Year-end: $10{,}000 \times (23 - 20) = 30{,}000$ gain.

| Account | Debit | Credit |
|---|---|---|
| Equity investment (FV adjustment) | 30,000 | |
| Unrealized gain (net income) | | 30,000 |

Sale: carrying amount 230,000, proceeds $10{,}000 \times 22 = 220{,}000$, loss 10,000.

| Account | Debit | Credit |
|---|---|---|
| Cash | 220,000 | |
| Loss on sale | 10,000 | |
| Equity investment | | 230,000 |

Net 2026 income effect: $5{,}000 + 30{,}000 - 2{,}000 = 33{,}000$.

## 5. Pitfalls

- Capitalizing brokerage. Fix: expense it for FVNI.
- Measuring the sale loss against cost. Fix: use the year-end carrying amount (230,000).
- Treating dividends as a reduction of cost. Fix: under the fair value approach they are income.
- Using the AFS category for equity under US GAAP. Fix: it was eliminated for equity.

## 6. Recall

Q: How are equity securities without influence measured under US GAAP?
A: At fair value with changes in net income.

Q: How are brokerage costs treated for FVNI shares?
A: Expensed as incurred.

Q: What is the IFRS 9 OCI election for equity?
A: An irrevocable choice for non-trading equity; gains are not recycled to profit on sale.

@@ 3 | TOPIC | The Equity Method (Passive vs. Significant Influence) | Investor accounts for its share of investee earnings | MUST
## 1. Concept Explained

Suppose you own 30% of a bakery and sit on its board. When the bakery earns 100, you effectively own 30 of it, whether or not it pays you a cent. Your stake grows with that profit; when the bakery pays a dividend, it is just moving money from the bakery's pocket to yours, shrinking your stake rather than being new income.

That is the equity method. The investment account starts at cost, increases by the investor's share of the investee's net income, and decreases by dividends received. It is used when the investor has significant influence (presumed at 20% to 50% of voting shares). Below that, the investment is passive and uses fair value. Above 50% is control and consolidation.

If the price paid exceeds the investor's share of book value, the excess is allocated to undervalued identifiable assets and extra depreciation reduces equity income; any remainder is goodwill, which is not amortized or separately tested. IAS 28 is the IFRS equivalent (associates).

## 2. Formulas and Rules

$$\text{Carrying amount}_{end} = \text{Cost} + s\times NI - s\times \text{Div} - \text{Excess amortization}$$

$$\text{Excess} = \text{Cost} - s \times \text{Book value of net assets}$$

- $s$ = ownership share, $NI$ = investee net income, $Div$ = total dividends declared.

| Event | Debit | Credit |
|---|---|---|
| Purchase | Investment in associate | Cash |
| Share of income | Investment in associate | Equity income |
| Dividend | Cash | Investment in associate |
| Excess depreciation | Equity income | Investment in associate |

```mermaid
flowchart LR
    A["Cost"] --> B["Add share of income"]
    B --> C["Less dividends"]
    C --> D["Less excess depreciation"]
    D --> E["Carrying amount"]
```

## 3. Sample Problem

On 1 January 2026 Kestrel Trading buys 30% of Delta Mills for 600,000. Delta's net assets have a book value of 1,800,000; the excess of the price over Kestrel's share is due to equipment with 6 years remaining life. For 2026 Delta reports net income of 200,000 and pays total dividends of 80,000. Compute equity income and the year-end carrying amount, and journalize.

## 4. Solution

Share of book value: $0.30 \times 1{,}800{,}000 = 540{,}000$. Excess: $600{,}000 - 540{,}000 = 60{,}000$. Annual excess depreciation: $60{,}000 / 6 = 10{,}000$.

Equity income: $0.30 \times 200{,}000 - 10{,}000 = 50{,}000$.

| Account | Debit | Credit |
|---|---|---|
| Investment in Delta | 50,000 | |
| Equity income | | 50,000 |

Dividends received: $0.30 \times 80{,}000 = 24{,}000$.

| Account | Debit | Credit |
|---|---|---|
| Cash | 24,000 | |
| Investment in Delta | | 24,000 |

Carrying amount: $600{,}000 + 50{,}000 - 24{,}000 = 626{,}000$.

## 5. Pitfalls

- Recording dividends as income. Fix: under the equity method they reduce the investment.
- Ignoring the excess depreciation. Fix: allocate excess to assets and amortize it.
- Applying 20% mechanically. Fix: assess influence qualitatively.
- Using fair value after significant influence is gained. Fix: switch prospectively to the equity method.

## 6. Recall

Q: What happens to the investment account when the investee pays a dividend?
A: It decreases by the investor's share of the dividend.

Q: What ownership level presumes significant influence?
A: 20% to 50% of voting shares.

Q: How is excess of cost over book value treated?
A: Allocated to undervalued assets and depreciated; the rest is goodwill, not amortized.
