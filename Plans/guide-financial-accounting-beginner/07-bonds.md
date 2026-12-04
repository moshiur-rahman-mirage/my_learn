@@ 1 | MODULE | Phase 7 - Bonds | How companies borrow from many lenders through bonds, how bond prices are set, and how discounts and premiums are recorded | 
When a company needs more money than one bank wants to lend, it can split a large loan into many small pieces and sell them to the public. Those pieces are **bonds**. The company promises to pay a fixed interest amount each period and to repay the face amount on a set maturity date. For the company, a bond is a long-term liability. For the buyer, it is an investment.

FA39 introduces the vocabulary and the simplest case, a bond sold exactly at face value. FA40 and FA41 explain why a bond can sell for more or less than face value, using the link between the bond's fixed interest and the market's changing interest rate, and how bond prices are quoted. FA42 and FA43 are two full worked examples, one for a **discount** and one for a **premium**, using the effective interest method.

The key idea of the phase: the interest the company *pays* is fixed by the contract, but the interest it *expenses* depends on the market rate at issue. The difference is the amortisation of the discount or premium.

```mermaid
flowchart LR
  A["Issue bonds: cash in"] --> B["Pay interest each period"]
  B --> C["Amortise discount or premium"]
  C --> D["Maturity: repay face amount"]
```

@@ 3 | TOPIC | What Are Bonds? - Intro to Liabilities | Face value, stated rate, maturity and the entries for a bond issued at par | MUST
## 1. Concept Explained

Imagine you need 100,000 to open a factory, and no single friend has that much. So you write 100 IOUs of 1,000 each. Each IOU says: "I will pay you 6% every year, and give you back 1,000 in five years." You sell the IOUs to 100 friends. Those IOUs are bonds.

Key words: the **face value** (par value, principal) is the amount repaid at maturity. The **stated rate** (coupon rate) is the fixed interest rate printed on the bond, applied to face value. The **maturity date** is when the face value is repaid. The **market rate** (effective rate) is the rate investors demand on similar bonds today. Interest is often paid semiannually (twice a year).

A bond is a liability, usually long-term, so it appears on the balance sheet. The interest is an expense, not a distribution of profit, which is the big difference between bonds and shares: interest must be paid whether or not the company earns profit, while dividends are optional. When the stated rate equals the market rate, bonds sell at face value ("at par"), and the accounting is simple.

## 2. Formulas and Rules

$$\text{Interest per period} = \text{Face value} \times \text{Stated annual rate} \times \frac{\text{months in period}}{12}$$

Where face value is the amount repaid at maturity.

Three entries for a bond issued at par:

| Event | Debit | Credit |
|---|---|---|
| Issue at par | Cash | Bonds Payable |
| Pay interest | Interest Expense | Cash |
| Maturity | Bonds Payable | Cash |

If a period ends between interest dates, accrue interest: debit Interest Expense, credit Interest Payable.

| Price relative to face | Name | Reason |
|---|---|---|
| Equal | At par | Stated rate = market rate |
| Below | At a discount | Stated rate < market rate |
| Above | At a premium | Stated rate > market rate |

## 3. Sample Problem

On July 1, Year 1, Delta Mills issues 200,000 face value of 10-year bonds at par. The stated rate is 9%, with interest paid each January 1 and July 1. Delta's year ends December 31.

Record (a) the issue, (b) the December 31 year-end accrual, (c) the January 1 payment, and (d) compute total interest paid over the life of the bonds.

## 4. Solution

Interest per period = 200,000 x 9% x 6/12 = **9,000**.

(a) July 1, Year 1:

| Account | Debit | Credit |
|---|---|---|
| Cash | 200,000 | |
| Bonds Payable | | 200,000 |

(b) December 31, Year 1 (six months of interest have built up):

| Account | Debit | Credit |
|---|---|---|
| Interest Expense | 9,000 | |
| Interest Payable | | 9,000 |

(c) January 1, Year 2:

| Account | Debit | Credit |
|---|---|---|
| Interest Payable | 9,000 | |
| Cash | | 9,000 |

(d) 10 years x 2 payments = 20 payments x 9,000 = **180,000** of interest in total, plus 200,000 repaid at maturity. Total cash paid back = 380,000 for 200,000 borrowed; the 180,000 difference is the cost of borrowing.

At maturity: debit Bonds Payable 200,000, credit Cash 200,000.

## 5. Pitfalls

- **Using the annual rate for a semiannual payment.** Fix: halve it (or multiply by 6/12).
- **Computing interest on the issue price.** Fix: the stated rate always applies to face value.
- **Treating bond interest like a dividend.** Fix: interest is an expense and is mandatory.
- **Forgetting the year-end accrual.** Fix: accrue interest from the last payment date to the balance sheet date.
- **Confusing stated and market rates.** Fix: stated rate sets the cash paid; market rate sets the price.

## 6. Recall

Q: What is the face value of a bond?
A: The principal amount repaid to the bondholder at maturity, and the base for computing stated interest.

Q: What is the entry when a bond is issued at par?
A: Debit Cash, credit Bonds Payable for the face value.

Q: How is semiannual bond interest computed?
A: Face value x stated annual rate x 6/12.

Q: How do bonds differ from shares for the issuer?
A: Bond interest is a mandatory expense, while dividends on shares are optional distributions.

@@ 3 | TOPIC | Understanding Bond Pricing - Discounts vs. Premiums | Why bonds sell above or below face value, and present value pricing | MUST
## 1. Concept Explained

Suppose your friend offers an IOU that pays 6 a year. Today, banks pay 8 a year on similar loans. Nobody will pay full price for the weaker IOU; they will pay less, until the 6 a year looks like 8 on the money they actually pay. That lower price is a **discount**. If banks pay only 4, your friend's 6 IOU is a bargain, and buyers will pay more: a **premium**.

A bond's cash payments are fixed on the day it is printed. But the market rate moves up and down before the bond is sold. The price adjusts so that the buyer earns exactly the market rate. In practice the price equals the **present value** of all the bond's future cash flows, discounted at the market rate: the periodic interest payments (an annuity) plus the face value paid at maturity (a single sum).

Rule of thumb: market rate higher than stated rate, bond sells at a discount; market rate lower, premium. Price and market rate move in opposite directions.

## 2. Formulas and Rules

$$\text{Price} = C \times \frac{1-(1+i)^{-n}}{i} + F \times (1+i)^{-n}$$

Where $C$ = interest payment per period (face x stated rate / periods per year), $F$ = face value, $i$ = market rate per period, $n$ = number of periods.

Convert annual to per-period: divide the annual market rate by payments per year, and multiply years by payments per year.

$$\text{Discount} = \text{Face value} - \text{Price}, \qquad \text{Premium} = \text{Price} - \text{Face value}$$

| Stated rate vs market rate | Price | Carrying amount over time |
|---|---|---|
| Stated < Market | Discount (below face) | Rises to face |
| Stated = Market | Par | Stays at face |
| Stated > Market | Premium (above face) | Falls to face |

```mermaid
flowchart TD
  A["Compare stated rate with market rate"] --> B{"Stated vs market"}
  B -- "Lower" --> C["Discount: price below face"]
  B -- "Equal" --> D["Par: price equals face"]
  B -- "Higher" --> E["Premium: price above face"]
```

## 3. Sample Problem

Eastern Telecom issues 100,000 face value, 5-year bonds with a stated rate of 6%, paid semiannually. Compute the issue price if the market rate is (a) 8% and (b) 4%. State whether each is a discount or premium and by how much. Use unrounded present value factors and round to the nearest cent.

## 4. Solution

Interest payment C = 100,000 x 6% / 2 = 3,000. Periods n = 5 x 2 = 10.

**(a) Market 8%:** i = 4% per period.

- Annuity factor = (1 - 1.04^-10) / 0.04 = 8.1109; PV of interest = 3,000 x 8.1109 = about 24,332.69.
- Single-sum factor = 1.04^-10 = 0.67556; PV of face = 100,000 x 0.67556 = about 67,556.42.
- **Price = 91,889.10.** Discount = 100,000 - 91,889.10 = **8,110.90**.

**(b) Market 4%:** i = 2% per period.

- Annuity factor = 8.98259; PV of interest = about 26,947.76.
- Single-sum factor = 0.82035; PV of face = about 82,034.83.
- **Price = 108,982.59.** Premium = **8,982.59**.

Sense check: investor in (a) pays 91,889 and receives 3,000 every half-year plus 100,000, which is a total return of 8% a year. Lower market rate in (b) pushes the price up. Both answers move the correct direction compared with par (100,000).

Entry for (a):

| Account | Debit | Credit |
|---|---|---|
| Cash | 91,889.10 | |
| Discount on Bonds Payable | 8,110.90 | |
| Bonds Payable | | 100,000.00 |

## 5. Pitfalls

- **Using the stated rate to discount.** Fix: discount at the market rate.
- **Using annual factors for semiannual bonds.** Fix: halve the rate and double the periods.
- **Thinking a discount means the company got less than it owes.** Fix: it owes the full face value at maturity; the discount is extra interest cost.
- **Getting the direction wrong.** Fix: higher market rate always means a lower price.
- **Using the interest-only annuity factor for the face amount.** Fix: interest uses the annuity factor; face uses the single-sum factor.

## 6. Recall

Q: When does a bond sell at a discount?
A: When its stated rate is lower than the market rate.

Q: What is a bond's price in theory?
A: The present value of its interest payments plus the present value of its face value, both discounted at the market rate.

Q: What happens to the price when market rates rise?
A: Existing bond prices fall.

Q: If bonds pay semiannually and the market rate is 8% a year, what rate and periods are used for a 5-year bond?
A: 4% per period and 10 periods.

@@ 3 | TOPIC | Bond Quotes Example - Market Pricing of Bonds | Reading a bond price quote as a percentage of face value | SHOULD
## 1. Concept Explained

When you read that a jacket is "30% of its original price", you instantly translate it to money. Bond quotes work the same way: a quote is the price as a **percentage of face value**, not a dollar amount. A quote of 96.25 means the bond sells for 96.25% of its face value.

Bonds usually have a face value of 1,000 each, so a quote of 96.25 means 962.50 per bond. A quote below 100 is a discount, a quote of 100 is par, and above 100 is a premium. This lets investors compare bonds of different sizes at a glance. Treasury bonds are quoted in 32nds of a point in some markets (verify current convention), but corporate bonds are usually quoted in decimals.

For the issuing company, the quote determines how much cash it receives: number of bonds x face value x quote / 100. It also lets you compute a quick measure of return called **current yield** (annual interest divided by price). The true return, the yield to maturity, is the market rate in the pricing formula from FA40.

## 2. Formulas and Rules

$$\text{Price per bond} = \text{Face value per bond} \times \frac{\text{Quote}}{100}$$

$$\text{Proceeds} = \text{Number of bonds} \times \text{Price per bond}$$

$$\text{Current yield} = \frac{\text{Annual interest per bond}}{\text{Price per bond}}$$

Where annual interest per bond = face x stated rate.

| Quote | Meaning | Price of a 1,000 bond |
|---|---|---|
| 100 | At par | 1,000.00 |
| 96.25 | Discount | 962.50 |
| 102.25 | Premium | 1,022.50 |

Entry for issue at a quote below 100: debit Cash (proceeds) and Discount on Bonds Payable, credit Bonds Payable (face). At a quote above 100: debit Cash, credit Bonds Payable and Premium on Bonds Payable.

## 3. Sample Problem

Fjord Energy issues 2,000 bonds with 1,000 face value each. The stated rate is 5% and the quote at issue is 96.25. (a) What cash does Fjord receive? (b) What is the discount? (c) What is the current yield? (d) An investor buys 100 bonds quoted at 102.25; what does she pay?

## 4. Solution

(a) Price per bond = 1,000 x 96.25 / 100 = 962.50. Proceeds = 2,000 x 962.50 = **1,925,000**.

(b) Face total = 2,000 x 1,000 = 2,000,000. Discount = 2,000,000 - 1,925,000 = **75,000**.

Entry:

| Account | Debit | Credit |
|---|---|---|
| Cash | 1,925,000 | |
| Discount on Bonds Payable | 75,000 | |
| Bonds Payable | | 2,000,000 |

(c) Annual interest per bond = 1,000 x 5% = 50. Current yield = 50 / 962.50 = **5.19%**, higher than the 5% stated rate because the investor pays less than face. Yield to maturity would be higher still, since the investor also gains the discount at maturity.

(d) Price per bond = 1,000 x 102.25 / 100 = 1,022.50. For 100 bonds: **102,250**. The 2,250 above face is the premium she pays.

## 5. Pitfalls

- **Reading the quote as dollars.** Fix: it is a percentage of face, so multiply by face / 100.
- **Calculating interest on the price paid.** Fix: interest is always stated rate x face.
- **Confusing current yield with yield to maturity.** Fix: current yield ignores the discount or premium that disappears by maturity.
- **Recording Bonds Payable at proceeds.** Fix: Bonds Payable is recorded at face; use a discount or premium account for the difference.
- **Ignoring bond size.** Fix: check the face per bond; not all bonds are 1,000.

## 6. Recall

Q: What does a bond quote of 97.5 mean?
A: The bond sells for 97.5% of its face value, so a 1,000 bond costs 975.

Q: How do you compute proceeds from a bond issue?
A: Number of bonds x face value per bond x quote / 100.

Q: What is current yield?
A: Annual interest divided by the current price of the bond.

Q: Is a bond quoted at 102 selling at a discount or premium?
A: Premium, because the price is above 100% of face.

@@ 3 | TOPIC | Bond Discount Accounting - Comprehensive Example | Issue, interest and amortisation schedule for a bond sold at a discount | MUST
## 1. Concept Explained

Picture borrowing 94,758 from a friend but promising to return 100,000 in three years, plus 3,000 every six months. You received less than you must repay, so the extra 5,242 is a hidden interest cost that you "pay" at the end. Honest accounting spreads that hidden cost over the loan's life instead of dumping it at maturity. This spreading is **amortising the discount**.

The **effective interest method** (required by US GAAP in general, with straight-line allowed only if the result is not materially different; verify current version) works like this. Each period, interest expense = opening carrying amount x market rate per period. The cash actually paid is fixed (face x stated rate). The difference between expense and cash is the discount amortised, and it increases the carrying amount, which climbs from 94,757.86 to exactly 100,000 at maturity.

Carrying amount = Bonds Payable minus the unamortised discount. Because the carrying amount rises, interest expense rises a little every period.

## 2. Formulas and Rules

$$\text{Interest expense} = \text{Opening carrying amount} \times i$$

$$\text{Cash interest} = \text{Face} \times \text{stated rate per period}$$

$$\text{Discount amortisation} = \text{Interest expense} - \text{Cash interest}$$

$$\text{New carrying amount} = \text{Opening carrying amount} + \text{Discount amortisation}$$

Interest entry each period:

| Account | Debit | Credit |
|---|---|---|
| Interest Expense | expense | |
| Discount on Bonds Payable | | amortisation |
| Cash | | cash interest |

Total interest expense over life = total cash interest + original discount. The straight-line alternative amortises discount / number of periods each time.

## 3. Sample Problem

On January 1, Year 1, Gale Foods issues 100,000 face value, 3-year bonds with a 6% stated rate, interest paid June 30 and December 31. The market rate is 8%, so the bonds sell for 94,757.86. Prepare (a) the issue entry, (b) the full amortisation schedule using the effective interest method, (c) the entries on June 30, Year 1 and at maturity, and (d) total interest expense. Round to the cent.

## 4. Solution

(a) Discount = 100,000 - 94,757.86 = 5,242.14.

| Account | Debit | Credit |
|---|---|---|
| Cash | 94,757.86 | |
| Discount on Bonds Payable | 5,242.14 | |
| Bonds Payable | | 100,000.00 |

(b) Cash interest = 100,000 x 3% = 3,000. Market rate per period = 4%.

| Period | Opening carrying | Interest expense (4%) | Cash paid | Amortisation | Closing carrying |
|---|---|---|---|---|---|
| 1 | 94,757.86 | 3,790.31 | 3,000 | 790.31 | 95,548.17 |
| 2 | 95,548.17 | 3,821.93 | 3,000 | 821.93 | 96,370.10 |
| 3 | 96,370.10 | 3,854.80 | 3,000 | 854.80 | 97,224.90 |
| 4 | 97,224.90 | 3,889.00 | 3,000 | 889.00 | 98,113.90 |
| 5 | 98,113.90 | 3,924.56 | 3,000 | 924.56 | 99,038.46 |
| 6 | 99,038.46 | 3,961.54 | 3,000 | 961.54 | 100,000.00 |

(c) June 30, Year 1:

| Account | Debit | Credit |
|---|---|---|
| Interest Expense | 3,790.31 | |
| Discount on Bonds Payable | | 790.31 |
| Cash | | 3,000.00 |

At maturity (December 31, Year 3) after the final interest entry, the discount is fully amortised, and:

| Account | Debit | Credit |
|---|---|---|
| Bonds Payable | 100,000 | |
| Cash | | 100,000 |

(d) Total interest expense = 3,790.31 + 3,821.93 + 3,854.80 + 3,889.00 + 3,924.56 + 3,961.54 = **23,242.14** = cash interest 18,000 + discount 5,242.14. The final carrying amount lands exactly on 100,000, a built-in check.

## 5. Pitfalls

- **Using the stated rate to compute expense.** Fix: expense = opening carrying amount x market rate per period.
- **Crediting Cash for the expense amount.** Fix: cash is fixed at face x stated rate; the rest is amortisation.
- **Using the original price every period.** Fix: update the carrying amount each time.
- **Debiting the discount on amortisation.** Fix: the discount is a contra-liability (debit balance); amortising it is a credit.
- **Not checking the ending balance.** Fix: the last carrying amount must equal face value (allow cent rounding).

## 6. Recall

Q: How is interest expense computed under the effective interest method?
A: Opening carrying amount x market interest rate per period.

Q: What happens to the carrying amount of a discount bond over time?
A: It rises each period until it equals face value at maturity.

Q: What is the journal credit to Discount on Bonds Payable called?
A: Amortisation of the discount, which makes interest expense higher than the cash paid.

Q: Total interest expense over the life of a discount bond equals what?
A: Total cash interest plus the original discount.

@@ 3 | TOPIC | Bond Premium Accounting - Comprehensive Example | Issue, interest and amortisation schedule for a bond sold at a premium | MUST
## 1. Concept Explained

This time you borrow 105,601 from a friend and promise to return only 100,000 in three years, plus 3,000 every six months. You got more than you must repay, so part of each 3,000 you pay is really handing back some of that extra money, not pure interest. The true interest cost is lower than the cash paid. Spreading this saving over the loan's life is **amortising the premium**.

Everything mirrors the discount case, flipped. Interest expense = opening carrying amount x market rate per period, which is *less* than the cash interest because the market rate (2% per period) is below the stated rate (3% per period). The difference reduces the carrying amount, which falls from 105,601.43 to exactly 100,000 at maturity, so the expense gets smaller every period.

The premium is shown on the balance sheet added to Bonds Payable (an adjunct account), so carrying amount = Bonds Payable + Premium on Bonds Payable. Remember the premium is not income; it is a reduction of interest cost.

## 2. Formulas and Rules

$$\text{Interest expense} = \text{Opening carrying amount} \times i$$

$$\text{Premium amortisation} = \text{Cash interest} - \text{Interest expense}$$

$$\text{New carrying amount} = \text{Opening carrying amount} - \text{Premium amortisation}$$

Interest entry each period:

| Account | Debit | Credit |
|---|---|---|
| Interest Expense | expense | |
| Premium on Bonds Payable | amortisation | |
| Cash | | cash interest |

Total interest expense over life = total cash interest - original premium.

| | Discount bond | Premium bond |
|---|---|---|
| Market vs stated | Market higher | Market lower |
| Expense vs cash | Expense above cash | Expense below cash |
| Carrying amount | Rises to face | Falls to face |
| Expense trend | Rises | Falls |

## 3. Sample Problem

On January 1, Year 1, Harbor Steel issues 100,000 face value, 3-year bonds with a 6% stated rate, interest paid June 30 and December 31. The market rate is 4%, so the bonds sell for 105,601.43. Prepare (a) the issue entry, (b) the effective interest amortisation schedule, (c) the June 30 entry, and (d) total interest expense. Round to the cent.

## 4. Solution

(a) Premium = 105,601.43 - 100,000 = 5,601.43.

| Account | Debit | Credit |
|---|---|---|
| Cash | 105,601.43 | |
| Bonds Payable | | 100,000.00 |
| Premium on Bonds Payable | | 5,601.43 |

(b) Cash interest = 3,000. Market rate per period = 2%.

| Period | Opening carrying | Interest expense (2%) | Cash paid | Premium amortised | Closing carrying |
|---|---|---|---|---|---|
| 1 | 105,601.43 | 2,112.03 | 3,000 | 887.97 | 104,713.46 |
| 2 | 104,713.46 | 2,094.27 | 3,000 | 905.73 | 103,807.73 |
| 3 | 103,807.73 | 2,076.15 | 3,000 | 923.85 | 102,883.88 |
| 4 | 102,883.88 | 2,057.68 | 3,000 | 942.32 | 101,941.56 |
| 5 | 101,941.56 | 2,038.83 | 3,000 | 961.17 | 100,980.39 |
| 6 | 100,980.39 | 2,019.61 | 3,000 | 980.39 | 100,000.00 |

(c) June 30, Year 1:

| Account | Debit | Credit |
|---|---|---|
| Interest Expense | 2,112.03 | |
| Premium on Bonds Payable | 887.97 | |
| Cash | | 3,000.00 |

At maturity: debit Bonds Payable 100,000, credit Cash 100,000, since the premium is fully amortised.

(d) Total interest expense = **12,398.57** = cash interest 18,000 - premium 5,601.43. Check: the six expense amounts add to 12,398.57, and the final carrying amount equals 100,000.

## 5. Pitfalls

- **Treating the premium as revenue.** Fix: it is a reduction of interest expense spread over the life.
- **Adding amortisation to the carrying amount.** Fix: for premiums, the carrying amount falls.
- **Crediting Premium on Bonds Payable when amortising.** Fix: it has a credit balance, so amortisation is a debit.
- **Using 3% instead of the market rate.** Fix: 2% per period (4% annual market rate divided by 2).
- **Forgetting that expense falls over time.** Fix: a falling carrying amount means falling expense.

## 6. Recall

Q: Why is interest expense lower than cash interest on a premium bond?
A: Because the market rate is below the stated rate, and part of each cash payment returns the premium.

Q: What happens to a premium bond's carrying amount over time?
A: It falls each period until it equals face value at maturity.

Q: What is the amortisation entry's effect on Premium on Bonds Payable?
A: It debits the account, reducing it toward zero.

Q: Total interest expense over the life of a premium bond equals what?
A: Total cash interest minus the original premium.
