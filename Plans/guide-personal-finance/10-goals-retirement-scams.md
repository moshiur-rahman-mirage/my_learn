@@ 1 | MODULE | Phase 10 — Goals, Retirement and Scams | Goal-based planning, the retirement number, investment scams and digital fraud |
# Phase 10: Goals, Retirement and Scams

Everything so far has been about tools. This phase points them at Rahim's actual life goals: a wedding, a flat, and eventually financial independence. The first section turns vague wishes into funded goals with inflation-adjusted targets and monthly amounts, then works out his retirement number. The second section defends the plan against the fastest way to lose money in Bangladesh: scams. Ponzi schemes, MLM, fake e-commerce deals and mobile-wallet fraud have taken savings from hundreds of thousands of people, many of them educated.

The numbers reveal a hard truth: Rahim can't fund every goal at once on his current income. Choosing priorities and timing is part of the plan, and the capstone in Phase 11 resolves it.

All calculations were checked in Python. Returns and inflation rates are illustrative assumptions.

@@ 2 | MODULE | Goal and retirement planning | SMART goals, inflation-adjusted targets and the retirement number | MUST
# Goal and retirement planning

A goal without a number and a date is a wish. This section uses Phase 3's time-value tools to convert each goal into a future cost and a monthly saving, matched to the right asset allocation for its horizon (Phase 6). The second topic answers the biggest goal of all: how much is enough to stop depending on a salary, and what monthly saving gets you there.

@@ 3 | TOPIC | Goal-Based Planning | SMART goals, inflating costs, monthly amounts and priorities | MUST
# Goal-Based Planning

## 1. In Simple Words
**Analogy: planning a trip with several stops.** You list each stop, when you must arrive, what it costs, and how you'll travel to each one. A nearby stop gets a quick, reliable bus; a far one gets a longer, cheaper route.

| Trip planning | Goal planning |
|---|---|
| Each stop | Each financial goal |
| Arrival date | Goal deadline |
| Cost of each leg | Inflation-adjusted target amount |
| Bus vs long route | Safe assets for near goals, growth assets for far ones |
| Budget for the whole trip | Your monthly savings capacity |

Goal-based planning gives each goal its own target, date, monthly saving and investment bucket. It makes trade-offs visible: if the total monthly saving required exceeds what you can save, you must change amounts, dates or income.

## 2. How It Works
**Make each goal SMART:** Specific, Measurable, Achievable, Relevant, Time-bound. "Save for a flat" becomes "BDT 10 lakh in today's money for a down payment in 5 years."

**Steps for each goal:**
1. **Cost today** in today's taka.
2. **Future cost** = cost today × (1 + goal-specific inflation)^years. Use a rate suited to the goal: property, education and weddings may inflate differently from general CPI.
3. **Choose a bucket** by horizon (Phase 6): under 3 years cash and deposits; 3–7 years mostly fixed income; 7+ years equity-heavy.
4. **Monthly saving** = FV × i ÷ [(1 + i)^n − 1], using the bucket's expected return (from *Annuities, SIPs and the EMI Formula*).
5. **Subtract existing savings** earmarked for the goal (grown to the goal date).
6. **Add up all goals** and compare with your savings capacity.

**When the total is too high,** adjust one or more levers:

| Lever | Example |
|---|---|
| Reduce the amount | A smaller wedding or flat |
| Extend the date | Buy the flat in 7 years, not 5 |
| Increase income | Promotion, job switch, freelancing |
| Increase savings rate | Save half of every raise |
| Prioritise | Retirement and protection first; "nice to have" goals flex |

**Step-up saving.** Monthly amounts don't have to be flat. Increasing savings by 5–10% each year as income rises makes big goals reachable.

## 3. Worked Example
Rahim's goals (illustrative inflation and return assumptions):

| Goal | Today's cost | Years | Inflation | Future cost | Bucket return | Monthly needed |
|---|---|---|---|---|---|---|
| Wedding | 5,00,000 | 3 | 6% | 5,95,508 | 8% (deposits) | 14,691 |
| Flat down payment | 10,00,000 | 5 | 8% | 14,69,328 | 9% (mostly fixed income) | 19,481 |
| Retirement (next topic) | | 27 | | | 3% real | 30,450 (today's taka) |
| **Total** | | | | | | **64,622** |

Example calculation for the flat: future cost = 10,00,000 × 1.08^5 = 14,69,328; monthly = 14,69,328 × 0.0075 ÷ (1.0075^60 − 1) ≈ 19,481.

Once his debts are gone, Rahim expects to save about BDT 33,500 a month (the BDT 20,000 card payment plus the BDT 13,478 loan EMI), rising with his raises. BDT 64,622 is nearly double that. He can't do everything at once on these dates. Phase 11 resolves the trade-offs: protecting retirement saving, extending the flat to 7 years, trimming the wedding budget, and stepping up savings with each raise.

## 4. Pitfalls
- **Planning in today's prices.** Fix: inflate each goal at a suitable rate.
- **Using equity for short goals.** Fix: match bucket to horizon.
- **Ignoring the total.** Each goal looks affordable alone. Fix: add up all monthly amounts.
- **Sacrificing retirement for every near goal.** Time lost for compounding can't be recovered. Fix: keep some retirement saving going always.
- **Never reviewing.** Fix: update goals yearly as costs, income and life change.

## 5. Try It
1. Write three SMART goals and compute each one's future cost and monthly saving.
2. An MBA costing BDT 4 lakh today in 2 years, education inflation 10%, savings at 8%. Future cost and monthly saving?

<details><summary>Answer</summary>
2. Future cost = 4,00,000 × 1.1^2 = 4,84,000. Monthly = 4,84,000 × 0.006667 ÷ (1.006667^24 − 1) ≈ BDT 18,663.
</details>

## 6. Recall
Q: What does SMART stand for in goal setting?
A: Specific, Measurable, Achievable, Relevant and Time-bound.

Q: How do you find a goal's future cost?
A: Cost today × (1 + goal-specific inflation)^years.

Q: What levers can you pull when goals need more saving than you have?
A: Reduce amounts, extend dates, raise income, raise the savings rate, or prioritise.

Q: Why should retirement saving continue even while funding near goals?
A: Lost years of compounding can't be recovered later.

@@ 3 | TOPIC | Your Retirement Number | Withdrawal rates, the 25x–30x rule, and the monthly saving to get there | MUST
# Your Retirement Number

## 1. In Simple Words
**Analogy: a well that must supply water for decades.** You can take a certain number of buckets a year without the well running dry, as long as rain (returns) refills it. Take too much and it empties before you die; take a careful amount and it lasts.

| Well | Retirement |
|---|---|
| Water in the well | Retirement corpus |
| Buckets taken each year | Annual withdrawals for living costs |
| Rain refilling it | Investment returns |
| Droughts | Bad market years and high inflation |
| Safe number of buckets | Safe withdrawal rate |

Your **retirement number** (or financial independence number) is the portfolio size that can fund your yearly spending, rising with inflation, for the rest of your life. A common shortcut: number ≈ annual spending × 25 to 30.

## 2. How It Works
**Withdrawal rate** = first-year withdrawal ÷ portfolio. The **4% rule** comes from US research (Bengen, 1994, and the "Trinity study"): with a balanced US stock-bond portfolio, withdrawing 4% in year one and raising it with inflation survived every 30-year period in US history. That gives:

number = annual spending ÷ withdrawal rate = annual spending × 25 (at 4%)

**Why be more conservative in Bangladesh:**
- The research used US market history; local markets are smaller and more volatile.
- Early retirement means more than 30 years of withdrawals.
- Higher inflation and taka depreciation make real returns uncertain.
- Health costs rise with age and insurance may be limited.

So many planners use 3–3.5% (about 28–33 times spending). This plan uses **30x** (about 3.3%).

**Steps:**
1. **Spending in retirement** in today's taka (often 70–100% of current spending; rent may vanish if you own a home, health costs rise).
2. **Target** = annual spending × 30 (today's taka).
3. **Project existing assets** (PF, investments) to retirement using a real return.
4. **Gap** = target − projected assets.
5. **Monthly saving** for the gap using a real return; if you raise contributions with inflation, the result is in today's taka.

**Sequence risk:** a crash early in retirement does more damage than one later, because withdrawals lock in losses. A cash/fixed income buffer of 2–3 years of spending helps.

## 3. Worked Example
Rahim wants to be financially independent at 55 (27 years away), spending BDT 60,000 a month in today's money. Assume a 3% real return, and that his PF contributions (BDT 12,000 a month) grow with inflation.

```python
annual_spend = 60_000 * 12          # today's taka
multiple = 30                       # about a 3.3% withdrawal rate
target = annual_spend * multiple
real_return = 0.03
months = 27 * 12
i = real_return / 12
growth = (1 + i) ** months

pf_value = 200_000 * growth + 12_000 * (growth - 1) / i
gap = target - pf_value
monthly_needed = gap * i / (growth - 1)
print(f"Target (today's taka): {target:,.0f}")
print(f"PF at 55 (today's taka): {pf_value:,.0f}")
print(f"Gap: {gap:,.0f}  Extra monthly saving needed (today's taka): {monthly_needed:,.0f}")
```

Output:

```text
Target (today's taka): 21,600,000
PF at 55 (today's taka): 6,428,185
Gap: 15,171,815  Extra monthly saving needed (today's taka): 30,450
```

- Target: **BDT 2.16 crore in today's money** (in nominal terms at 7% inflation, his annual spending at 55 would be about BDT 44.7 lakh, and the target about BDT 13.4 crore).
- His PF covers about 30%.
- He needs about **BDT 30,450 a month** extra, rising with inflation, starting now.

If he starts 5 years later, the required amount rises substantially; if he can earn a 4% real return, it falls. Run both cases in the exercise.

## 4. Pitfalls
- **Using the 4% rule blindly outside the US.** Fix: use 3–3.5% for long or uncertain retirements.
- **Mixing nominal and real numbers.** Fix: work in today's taka with real returns, as here.
- **Forgetting health costs.** Fix: budget extra for medical care and keep insurance in place.
- **Assuming PF is enough.** Fix: project it and fill the gap.
- **Delaying the start.** Fix: begin small now and step up with raises.

## 5. Try It
1. Rerun the code with real return 4%. What monthly saving is needed?
2. Rerun with retirement at 60 (32 years) and 3% real. What changes?

<details><summary>Answer</summary>
1. About BDT 24,100 a month (PF grows to about 75.7 lakh, so the gap shrinks to about 1.40 crore).
2. About BDT 20,760 a month: five more years of compounding and contributions make a large difference.
</details>

## 6. Recall
Q: What is the 4% rule?
A: US research found that withdrawing 4% of a portfolio in year one, adjusted for inflation afterwards, lasted every 30-year US period historically.

Q: How do you estimate a retirement number?
A: Annual spending in today's money × 25 to 30 (or ÷ the chosen withdrawal rate).

Q: Why use a lower withdrawal rate in Bangladesh?
A: Smaller, more volatile markets, higher inflation, possibly longer retirements and health costs make 4% less safe.

Q: What is sequence risk?
A: The danger that poor returns early in retirement, combined with withdrawals, permanently deplete the portfolio.

@@ 2 | MODULE | Scams and red flags | Ponzi schemes, MLM, fake investments and digital fraud | MUST
# Scams and red flags

A plan built over years can be destroyed in a week by one scam. Bangladesh has seen large-scale schemes, from MLM companies such as Jubok and Destiny 2000 to e-commerce platforms such as Evaly that took advance payments for heavily discounted goods, plus a constant stream of fake forex, crypto and "investment club" offers. Mobile financial services brought convenience and also new fraud: fake calls, PIN and OTP theft, and SIM swaps.

This section teaches the patterns, which repeat across every scheme, and simple rules that protect you and your family.

@@ 3 | TOPIC | Ponzi Schemes, MLM and Investment Scams | How they work, why they collapse, Bangladesh cases and red flags | MUST
# Ponzi Schemes, MLM and Investment Scams

## 1. In Simple Words
**Analogy: a bucket with no bottom, kept full by pouring faster.** Water poured in from the top falls straight out the bottom to whoever is waiting below. It looks full only as long as more water keeps arriving, faster and faster. When the pouring slows, it's empty at once.

| Bottomless bucket | Ponzi scheme |
|---|---|
| Water poured in | New investors' money |
| Water falling out the bottom | "Returns" paid to earlier investors |
| Pouring must speed up | Recruitment must keep growing |
| Pouring slows, bucket empties | Scheme collapses; most lose everything |

A **Ponzi scheme** pays "returns" to earlier investors from later investors' money, not from real profits. A **pyramid or fraudulent MLM** scheme rewards people mainly for recruiting others rather than for selling real products to real customers. Both need ever-growing recruitment, which is mathematically impossible, so they always collapse.

## 2. How It Works
**Why collapse is certain.** Suppose a scheme promises 5% a month. That's (1.05)^12 − 1 ≈ **79.6% a year**, doubling money roughly every 14 months (72 ÷ 5 ≈ 14.4). No legitimate business sustains that. To keep paying, new money must exceed payouts, so each wave of investors needs a bigger next wave. Populations are finite; the recruits run out.

**Common forms:**

| Form | Pattern |
|---|---|
| Classic Ponzi | "Guaranteed" high monthly returns from a secret strategy |
| Pyramid MLM | Join fee, income from recruits' fees, products are a cover |
| Fake e-commerce mega-discounts | Huge discounts funded by later customers' advance payments; deliveries stop when growth slows |
| Forex, crypto and "trading" apps | Fake dashboards show profits; withdrawals blocked or "fees" demanded |
| Cooperative and "samity" schemes | Very high deposit rates from unregistered or poorly regulated groups |
| Affinity fraud | Spread through religious, alumni, office or family networks |

**Bangladesh history** (widely reported cases): Jubok (mid-2000s) and Destiny 2000 (around 2012) drew huge numbers of members through MLM-style models; Evaly and several other e-commerce firms (around 2021) collected large advance payments for discounted goods and failed to deliver. MLM business models have been restricted by law (the Multi-Level Marketing Activities (Control) Act 2013; verify current law). These cases followed the same pattern: impossible returns or discounts sustained only by growth.

**Red flags checklist:**
1. Guaranteed high returns with "no risk".
2. Returns far above bank and government rates, especially monthly figures.
3. Pressure to recruit others, or bonuses for referrals.
4. Vague or secret strategy ("algorithm", "special access").
5. Unregistered with BSEC, Bangladesh Bank or other relevant regulators.
6. Difficulty withdrawing, or new "fees" to release money.
7. Urgency: "limited slots", "offer ends today".
8. Testimonials from friends who "already got paid" (early payouts are part of the scheme).

## 3. Worked Example
A colleague tells Rahim about an "agro investment club": invest BDT 2,00,000, get BDT 10,000 every month "from cattle trading", principal back after a year, plus BDT 5,000 for each new member he brings.

Rahim runs the checklist:
- Return: 10,000 ÷ 2,00,000 = 5% a month ≈ **79.6% a year**. Red flag.
- "Guaranteed" with no explanation of how cattle trading earns that. Red flag.
- Referral bonus. Red flag.
- He searches for its registration with relevant regulators: nothing. Red flag.
- His colleague has received three monthly payments. That proves nothing; early payouts are how such schemes recruit.

He declines and warns his colleague, gently, with the numbers. If the colleague insists, Rahim suggests at least withdrawing the principal now, as a test.

## 4. Pitfalls
- **"My friend got paid, so it's real."** Early payments are the bait. Fix: judge by the business model and registration.
- **Thinking you'll exit before the collapse.** Nobody knows when it comes. Fix: don't enter.
- **Trusting people in your community.** Affinity fraud exploits trust. Fix: apply the same checklist to everyone.
- **Being embarrassed to ask questions.** Fix: ask how returns are generated and where you can verify registration.
- **Chasing losses with "recovery" services.** Second scams target victims. Fix: report to police and regulators; don't pay anyone promising recovery.

## 5. Try It
1. Convert 3% a month into an annual effective rate and compare it with a typical FDR rate.
2. List the red flags in this offer: "Join our trading group, 2% daily profit, minimum BDT 50,000, extra 10% for every friend you bring, limited seats."

<details><summary>Answer</summary>
1. (1.03)^12 − 1 ≈ 42.6% a year, several times a typical FDR rate. A strong red flag.
2. Impossible returns (2% daily is far beyond any real investment), referral bonus, vague "trading", urgency ("limited seats"), and presumably no registration.
</details>

## 6. Recall
Q: How does a Ponzi scheme pay returns?
A: From new investors' money, not real profits, so it collapses when recruitment slows.

Q: What annual rate is 5% a month?
A: About 79.6% a year, far beyond any legitimate low-risk investment.

Q: Why is "my friend already got paid" not evidence of legitimacy?
A: Early payouts from new money are how Ponzi schemes build trust and recruit.

Q: Name four red flags of an investment scam.
A: Guaranteed high returns, recruitment bonuses, secret strategies, and no regulatory registration (also urgency and withdrawal problems).

@@ 3 | TOPIC | Digital and MFS Fraud | PIN and OTP theft, fake calls, phishing, SIM swaps and fake job offers | SHOULD
# Digital and MFS Fraud

## 1. In Simple Words
**Analogy: the key to your house.** No real plumber, landlord or police officer needs your house key over the phone. Anyone asking for it is a burglar, however official they sound.

| House key | Digital money |
|---|---|
| Your key | PIN, OTP, card CVV, passwords |
| Burglar pretending to be a plumber | Fraudster pretending to be your bank or MFS provider |
| Changing the locks | Changing your PIN and blocking accounts |
| Never handing over the key | Never sharing PIN or OTP with anyone |

Most digital fraud doesn't hack systems; it tricks people into handing over access. Mobile financial services (bKash, Nagad and others), bank apps and cards are all targets.

## 2. How It Works
**Common scams in Bangladesh:**

| Scam | How it works |
|---|---|
| "Wrong send money" call | Fake SMS shows money "sent by mistake"; caller begs you to send it back. No money actually arrived |
| Fake customer service | Caller claims to be from your MFS provider or bank, says your account will be blocked, asks for PIN or OTP |
| Prize or offer | "You've won a prize; pay a fee" or "share the code we sent to claim it" |
| Phishing links | Fake login pages for banks, MFS or e-commerce sent via SMS, email or social media |
| SIM swap | Fraudster gets a replacement SIM in your name to receive your OTPs |
| Fake job or freelancing offers | Upfront "registration" or "training" fees; or tasks that end in deposits you can't withdraw |
| Card skimming and online card theft | Card details copied at compromised terminals or fake websites |
| Impersonating family | Messages from a "new number" claiming to be a relative in urgent need |

**Rules that stop almost all of it:**
1. **Never share your PIN, OTP, password or CVV**, with anyone, for any reason. Providers say they never ask for them.
2. **Verify through official channels:** hang up and call the number on the official app, website or card.
3. **Check your balance in the app** before believing any "money received" SMS.
4. **Don't click links** in unexpected messages; open the official app instead.
5. **Enable app lock, biometrics and transaction alerts;** set card limits and turn off international or online use when not needed.
6. **If your phone suddenly loses network,** contact your operator immediately (possible SIM swap).
7. **Report quickly:** call your bank or MFS provider to block the account, then report to police (including any cybercrime units) and keep records.

## 3. Worked Example
Rahim's mother receives an SMS that looks like "You have received Tk 5,000" in her mobile wallet, then a call: "Apa, I sent it by mistake, please send it back, I'm in hospital."

What Rahim taught her beforehand:
1. Open the wallet app and check the balance and transaction history. The balance hasn't changed; the SMS came from an ordinary phone number, not the provider's official sender.
2. Don't send anything. A real mistaken transfer would be handled through the provider's customer care.
3. Block the number.

A week later, someone calls Rahim claiming to be from his bank's card department, saying his card is blocked and asking for the OTP "to verify". He hangs up, calls the number on the back of his card, and confirms nothing is wrong. He also sets up a family rule: anyone asking for money urgently by phone must be called back on their known number.

## 4. Pitfalls
- **Believing SMS alone.** SMS content and sender names can be faked. Fix: check the balance in the app.
- **Sharing an OTP to "stop" a fraud.** That is the fraud. Fix: never share OTPs.
- **Clicking links in urgent messages.** Fix: always use the official app or type the address yourself.
- **Delaying reports.** Fix: block and report immediately; speed matters.
- **Not teaching older family members.** They're common targets. Fix: teach the rules and set a family call-back rule.

## 5. Try It
1. Turn on transaction alerts and biometric login on your banking and MFS apps, and check your card's online and international settings.
2. A caller says your MFS account will be closed unless you share the code just sent to your phone. What do you do?

<details><summary>Answer</summary>
2. Refuse, hang up, and contact the provider through its official helpline or app. The code is an OTP that would let the caller take over your account.
</details>

## 6. Recall
Q: Will a legitimate bank or MFS provider ask for your PIN or OTP?
A: No. Anyone asking is a fraudster.

Q: How do you verify a "money received" SMS?
A: Check the balance and history in the official app; SMS can be faked.

Q: What is a SIM swap scam?
A: A fraudster obtains a replacement SIM in your name to receive your OTPs and take over accounts.

Q: What should you do first after spotting fraud on your account?
A: Contact your bank or MFS provider immediately to block it, then report to police.
