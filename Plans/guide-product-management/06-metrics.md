@@ 1 | MODULE | Phase 5 - Product Metrics and KPIs | Measuring whether the product creates value, and learning from experiments | MUST
# Phase 5: Product Metrics and KPIs

What gets measured gets managed, and what is measured badly gets managed badly. This phase gives you the structure to choose a small set of meaningful metrics, read funnels and retention, run honest experiments and understand unit economics. It ties directly to the OKRs and prioritisation you have already seen.

```mermaid
flowchart LR
    A["Metric foundations and North Star"] --> B["AARRR and HEART"]
    B --> C["Funnels and cohorts"]
    C --> D["Experiments"]
    D --> E["Unit economics"]
```

**Prerequisites:** Phases 1 to 4. Basic SQL and statistics help.

@@ 2 | MODULE | Measuring the product | Choosing, reading and testing metrics | MUST
# Measuring the product

**Shared analogy: a car dashboard.** A dashboard shows speed, fuel and warning lights, not every sensor in the engine. Too many dials and you miss the warning; too few and you run out of fuel. Product metrics are the dashboard: a few clear dials tied to the destination.

@@ 3 | TOPIC | Metric Foundations and the North Star | Vanity versus actionable metrics, input and output metrics, guardrails | MUST
# Metric Foundations and the North Star

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A shopkeeper who counts footsteps outside the shop feels busy; one who counts customers who bought something knows the business. The first is a vanity metric, the second is a real one. A North Star is the single number that best captures the value customers get.

## 2. How It Works
**Types of metrics:**
- **Output (lagging)**: results such as revenue, retention; slow to change.
- **Input (leading)**: behaviours that drive outputs, such as orders per retailer; faster to move.
- **Vanity**: look good but do not guide action (total downloads).
- **Actionable**: tied to something the team can change.
- **Guardrail (health)**: must not get worse (support tickets, error rate).

**Good metric properties:** understandable, comparable over time, a ratio or rate rather than a raw total, tied to a decision, and hard to game.

**North Star metric:** one measure of the core value delivered, correlated with long-term revenue. Examples: weekly nights booked, weekly messages sent. A good North Star reflects value to customers, is measurable, and the team can influence it. For ShopSetu: **Weekly Active Ordering Retailers (WAOR)**, complemented by GMV.

**Metric tree:** decompose the North Star into drivers so teams can own parts:

$$\text{GMV} = \text{active retailers} \times \text{orders per retailer} \times \text{average order value}$$

Each factor has sub-drivers (activation, retention, frequency, basket size).

**Definitions matter:** write exact definitions (what counts as "active"?), the data source, time zone, and owner; keep them in a metric dictionary.

**Targets:** set from baseline and benchmarks; use ranges; avoid targets so rigid that people game the metric (Goodhart's law: when a measure becomes a target it stops being a good measure).

**Dashboard rule:** at most 5 to 7 headline metrics per team.

```mermaid
flowchart TB
    GMV["GMV"] --> AR["Active retailers"]
    GMV --> OPR["Orders per retailer per week"]
    GMV --> AOV["Average order value"]
    AR --> ACT["Activation"]
    AR --> RET["Retention"]
    OPR --> HAB["Habit features: repeat order, reminders"]
    AOV --> RECO["Recommendations and bundles"]
```

## 3. Worked Example
ShopSetu current metrics: 4,000 weekly active ordering retailers, 3.0 orders per retailer per week, BDT 8,500 average order value.

GMV per week = 4,000 x 3.0 x 8,500 = BDT 102,000,000.

What if each driver improves by 10 percent? 4,400 x 3.3 x 9,350 = BDT 135,762,000? Compute: 4,400 x 3.3 = 14,520; x 9,350 = 135,762,000. That is a 33.1 percent increase (1.1^3 = 1.331), showing multiplicative effects: three 10 percent gains give 33 percent, not 30. Improving only frequency by 10 percent gives 112,200,000 (+10 percent). The team's quarter OKR targets frequency (3.0 to 3.6, +20 percent), predicted GMV effect +20 percent = BDT 122.4 million weekly if other drivers hold. Guardrails: support tickets per 100 orders below 3 and order cancellation rate below 2 percent.

Vanity check: total downloads (10,000 and growing) does not tell the team whether retailers order. WAOR is the actionable one.

## 4. Pitfalls
- **Too many metrics.** Attention scatters; keep a few.
- **Raw totals instead of rates.** Totals grow even when quality falls; use per-user or per-order rates.
- **Ambiguous definitions.** "Active" differs across teams; write a dictionary.
- **Optimising a metric at the cost of value.** Add guardrails and qualitative checks.
- **A North Star that sales cannot influence or customers cannot feel.** It must reflect real value.

## 5. Try It
Decompose "weekly revenue" for ShopSetu into three drivers and name one lever for each.

<details><summary>Answer</summary>

Revenue = GMV x take rate. GMV = active retailers x orders per week x order value. Levers: onboarding, reminders and repeat order, bundles. Take rate: pricing and payment fees.
</details>

## 6. Recall
Q: What is a vanity metric?
A: A number that looks good but does not guide decisions, such as total downloads.

Q: What is Goodhart's law?
A: When a measure becomes a target, it stops being a good measure.

Q: Why decompose the North Star into a tree?
A: So different teams can own and improve specific drivers.

Q: What does a guardrail metric do?
A: Ensures an improvement in one metric does not damage something important.

@@ 3 | TOPIC | Metric Frameworks: AARRR and HEART | Pirate metrics for growth and HEART for experience | SHOULD
# Metric Frameworks: AARRR and HEART

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
A restaurant owner tracks: how many people walk in, how many sit down and order, how many return next week, how many bring friends, how much they pay. AARRR is that sequence for apps. HEART looks at the quality of the experience from the diner's side.

## 2. How It Works
**AARRR (pirate metrics):**

| Stage | Question | ShopSetu example metric |
|---|---|---|
| Acquisition | How do users find us? | Installs per channel |
| Activation | Do they get the first value? | Percent placing first order within 7 days |
| Retention | Do they come back? | Weekly retention at week 4, 8 |
| Revenue | Do we earn money? | Take rate, revenue per retailer |
| Referral | Do they tell others? | Referral invites accepted |

Focus on the weakest stage first; improving acquisition before fixing activation wastes money.

**HEART (user-centred metrics, from Google research):**
- **Happiness**: satisfaction, NPS, ratings.
- **Engagement**: frequency, depth of use.
- **Adoption**: new users of a feature.
- **Retention**: users who stay.
- **Task success**: completion rate, time on task, error rate.

For each, define **Goals, Signals, Metrics** (the GSM approach): goal (retailers reorder easily), signal (they use repeat order), metric (percent of orders created with repeat order; time to place a reorder).

**NPS** (Net Promoter Score): ask "How likely are you to recommend...?" 0 to 10; promoters 9 to 10, detractors 0 to 6:

$$\text{NPS} = \%\text{promoters} - \%\text{detractors}$$

**Choosing:** AARRR for growth funnels, HEART for feature and UX changes. Do not use all metrics everywhere.

```mermaid
flowchart LR
    A1["Acquisition"] --> A2["Activation"]
    A2 --> R1["Retention"]
    R1 --> R2["Revenue"]
    R2 --> R3["Referral"]
    R1 -. "loop" .-> A1
```

## 3. Worked Example
ShopSetu funnel for a month's installs: 10,000 installs, 6,500 registered (65 percent), 4,000 placed a first order within 30 days (61.5 percent of registered), 2,400 weekly orderers after 8 weeks (60 percent of first-order users). Overall install to weekly orderer = 2,400 / 10,000 = 24 percent.

Where to focus: the step conversions are 65, 61.5 and 60 percent; each is similar. A 5-point improvement in each step gives 0.70 x 0.665 x 0.65 = 0.3026, so 30.3 percent overall (about +26 percent relative). The cheapest to move: registration (a form with 3 fields instead of 8). So the next experiment targets registration.

NPS survey of 200 retailers: 90 promoters (45 percent), 70 passives (35 percent), 40 detractors (20 percent). NPS = 45 - 20 = 25. HEART task success: median time to reorder 4.1 minutes; target 1 minute with repeat order.

## 4. Pitfalls
- **Optimising acquisition before activation.** Leaky bucket.
- **NPS alone.** It lacks detail; follow up with open questions.
- **Applying all frameworks.** Choose those that fit the decision.
- **Counting signups as activation.** Activation means reaching first value.
- **Averages hiding segments.** Split by retailer type and city.

## 5. Try It
Compute NPS: 60 promoters, 30 passives, 30 detractors out of 120 respondents.

<details><summary>Answer</summary>

Promoters 50 percent, detractors 25 percent, NPS = 25.
</details>

## 6. Recall
Q: What do the letters in AARRR stand for?
A: Acquisition, Activation, Retention, Revenue, Referral.

Q: What does HEART measure?
A: Happiness, Engagement, Adoption, Retention and Task success.

Q: How is NPS calculated?
A: Percentage of promoters minus percentage of detractors.

Q: Why fix activation before acquisition?
A: Otherwise new users arrive and leave, wasting acquisition spend.

@@ 3 | TOPIC | Funnels, Cohorts and Retention Analysis | Reading behaviour over time with SQL | MUST
# Funnels, Cohorts and Retention Analysis

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Imagine tracking a class of students who joined in January: how many still attend in February, March, April? That is a cohort. A funnel is a queue at a gate: how many people pass each gate on the way to the final goal.

## 2. How It Works
**Funnel:** an ordered series of steps with counts and step conversion. Find the biggest drop-off, check whether it is an experience problem or a targeting problem.

**Cohort:** a group of users sharing a start event or period (for example, retailers whose first order was in week 0). Track a metric for the cohort over time.

**Retention curves:**
- **N-day or N-week retention**: share active exactly in week N.
- **Unbounded (return) retention**: share active in week N or later; usually higher.
- **Rolling retention**: active at any time in the window.
A healthy product's curve flattens above zero; a curve that falls to zero signals no lasting value.

**Segmenting:** by channel, city, retailer size, version. Segments reveal what an average hides.

**Caution on averages:** a small, enthusiastic segment can lift the average while most users leave.

**SQL building blocks:** a cohort table (first activity), a join to activity by period, and a division by cohort size. A sample using SQLite (the same syntax works in PostgreSQL apart from date functions):

```sql
SELECT week,
       COUNT(DISTINCT retailer) AS active,
       ROUND(100.0 * COUNT(DISTINCT retailer) /
             (SELECT COUNT(DISTINCT retailer) FROM orders WHERE week = 0), 1) AS pct
FROM orders
GROUP BY week
ORDER BY week;
```

```mermaid
flowchart TB
    S0["Week 0 cohort: all new retailers"] --> S1["Week 1 active"]
    S1 --> S2["Week 2 active"]
    S2 --> S3["Week 3 active"]
```

## 3. Worked Example
Orders table (retailer, week of ordering) for 6 retailers who all ordered in week 0: retailer 1 ordered weeks 0, 1, 2, 3; retailer 2 weeks 0, 1; retailer 3 weeks 0, 2, 3; retailer 4 week 0 only; retailer 5 weeks 0, 1, 2, 3; retailer 6 weeks 0, 1, 3.

Running the query above (output from an actual run on this data):

```
(0, 6, 100.0)
(1, 4, 66.7)
(2, 3, 50.0)
(3, 4, 66.7)
```

Week 1 retention is 66.7 percent (4 of 6), week 2 is 50 percent, and week 3 returns to 66.7 percent because retailers 3 and 6 skipped a week and came back: this is unbounded-style behaviour, so weekly retention is not monotonic. Ordering frequency is not weekly for all; the product might measure "active within 14 days" instead.

Funnel check: 10,000 installs to 6,500 to 4,000 to 2,400: step conversions 65.0, 61.5 and 60.0 percent. If 70 percent of retailers who place a repeat order in week 1 are still active in week 8 versus 35 percent of others, the repeat order feature is associated with retention, suggesting (not proving) that making repeat order central in onboarding could lift retention. Verify with an experiment, since habit-forming users may self-select.

## 4. Pitfalls
- **Mixing cohorts.** Compare users of the same age.
- **Survivorship bias.** Counting only users who stayed hides churn.
- **Calendar-based retention for rare-use products.** Use a period matching natural frequency.
- **Mistaking correlation for cause.** Test with an experiment.
- **Small cohorts.** Percentages swing wildly; show counts.

## 5. Try It
A cohort of 500 retailers has 320, 250 and 230 active in weeks 1, 2 and 3. Compute retention percentages.

<details><summary>Answer</summary>

Week 1 = 64 percent, week 2 = 50 percent, week 3 = 46 percent.
</details>

## 6. Recall
Q: What is a cohort?
A: A group of users defined by a shared start point, followed over time.

Q: What does a flattening retention curve mean?
A: A group of users finds lasting value; it is a sign of product fit.

Q: Why show counts alongside percentages?
A: Small cohorts make percentages unstable.

Q: Why test before claiming a feature causes retention?
A: Engaged users may choose the feature, so correlation is not causation.

@@ 3 | TOPIC | Experimentation and A/B Testing | Designing, sizing and reading product experiments | MUST
# Experimentation and A/B Testing

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
To learn whether a new recipe is better, you serve the old and the new to similar guests at the same time and compare. If you ask only guests who love spicy food, you learn nothing. An A/B test does this with users: random assignment, same period, one change.

## 2. How It Works
**Steps:**
1. **Hypothesis**: "Because X, changing Y will improve metric Z by at least d."
2. **Primary metric** and **guardrails** defined before the test.
3. **Randomise** at the right unit (user, retailer, session).
4. **Sample size** from baseline rate, minimum detectable effect (MDE), significance level (usually 5 percent) and power (usually 80 percent).
5. **Run** for full weekly cycles; do not peek and stop early.
6. **Analyse**: effect size, confidence interval, p-value, segments (carefully), guardrails.
7. **Decide** and record learning.

**Sample size per arm** for a conversion rate $p$ and absolute effect $d$ (approximate formula, 5 percent two-sided significance, 80 percent power):

$$n \approx \frac{2\,(1.96 + 0.84)^2\, p\,(1-p)}{d^2}$$

**Two-proportion z-test:**

$$z = \frac{\hat p_2 - \hat p_1}{\sqrt{\hat p\,(1-\hat p)\left(\tfrac{1}{n_1} + \tfrac{1}{n_2}\right)}}$$

**Statistical versus practical significance:** a tiny effect can be significant in a huge sample but not worth the cost.

**Pitfalls to design against:** peeking, multiple metrics and segments (false positives), novelty effects, sample ratio mismatch, interference between users (network effects in marketplaces), small samples in B2B.

**When not to A/B test:** too few users (use qualitative tests, before-after with controls), irreversible or ethical risk, very long feedback loops.

```mermaid
flowchart LR
    H["Hypothesis"] --> D["Design: metric, size, duration"]
    D --> R["Randomise and run"]
    R --> A["Analyse effect and interval"]
    A --> DEC{"Ship?"}
    DEC -- "Yes" --> SH["Roll out and monitor"]
    DEC -- "No or unclear" --> LR["Learn and iterate"]
```

## 3. Worked Example
Test: shorten registration from 8 fields to 3. Baseline registration-to-first-order conversion 20 percent; want to detect +2 percentage points.

Sample size: n = 2 x (2.80)^2 x 0.2 x 0.8 / 0.02^2 = 2 x 7.84 x 0.16 / 0.0004 = 6,272 per arm (the script gives 6,279 with more exact z values), about 6,300 per arm, 12,600 users in total. With 1,800 new registrations a week that takes 7 weeks; the team chooses to test on an MDE of +4 points if business value justifies: n = 1,570 per arm, 3,140 total, 1.7 weeks.

Result of a completed test (6,300 per arm): control 1,260 conversions (20.0 percent), variant 1,386 (22.0 percent). Pooled p = 2,646 / 12,600 = 0.21; z = 2.756, two-sided p-value approximately 0.006. The 95 percent confidence interval for the difference: +0.58 to +3.42 percentage points. Decision: ship; the lower bound is positive, effect is practically meaningful, and the guardrail (fraudulent registrations) is unchanged. Estimated weekly gain: 1,800 registrations x 2 points = 36 extra first orders a week, each worth BDT 8,500 GMV on first order (assumption) = about BDT 306,000 GMV a week.

## 4. Pitfalls
- **Peeking and stopping early.** Inflates false positives; decide the duration in advance.
- **Testing many things at once without correction.** Pre-register the primary metric.
- **Underpowered tests.** Inconclusive results waste time; compute sample size.
- **Ignoring practical significance.** Ask if the gain is worth the cost.
- **Randomising the wrong unit.** In B2B, randomise by distributor or retailer cluster to avoid contamination.

## 5. Try It
Estimate sample size per arm for baseline 10 percent and an absolute effect of 1 point.

<details><summary>Answer</summary>

n = 2 x 7.84 x 0.1 x 0.9 / 0.0001 = 14,112 per arm.
</details>

## 6. Recall
Q: What inputs determine A/B sample size?
A: Baseline rate, minimum detectable effect, significance level and power.

Q: Why avoid peeking?
A: Repeatedly checking and stopping at a good-looking result inflates false positives.

Q: Statistical versus practical significance?
A: Statistical significance says the effect is unlikely to be chance; practical significance says it is big enough to matter.

Q: When is an A/B test inappropriate?
A: With too few users, high ethical or irreversible risk, or very long feedback loops.

@@ 3 | TOPIC | Unit Economics: CAC, LTV and Payback | Whether each customer is worth acquiring | MUST
# Unit Economics: CAC, LTV and Payback

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A shop spends BDT 100 on a flyer that brings in one new customer who then spends BDT 600 over the years at a 25 percent margin. The customer yields BDT 150 gross margin for BDT 100 cost: positive. Unit economics checks this sum for each customer before the business scales it.

## 2. How It Works
**Key terms:**
- **CAC** (customer acquisition cost): total sales and marketing spend divided by new customers in the period.
- **ARPU** (average revenue per user): revenue per user per period.
- **Gross margin**: revenue minus direct cost to serve, as a share of revenue.
- **Churn**: share of customers lost per period.
- **Lifetime**: expected life, approximately 1 / churn.
- **LTV** (lifetime value): gross margin per period times lifetime.

$$\text{LTV} = \frac{\text{monthly gross margin per customer}}{\text{monthly churn}}, \qquad \text{CAC payback (months)} = \frac{\text{CAC}}{\text{monthly gross margin per customer}}$$

**Rules of thumb (SaaS-origin, adapt carefully to marketplaces):** LTV to CAC ratio of about 3 or more; payback under 12 months. These are heuristics, not laws.

**Marketplace specifics:** both sides have CAC and LTV; liquidity affects retention; take rate applies to GMV; incentives (vouchers, subsidies) count as CAC.

**Contribution margin per order:**

$$\text{CM per order} = \text{take-rate revenue} - \text{variable costs (payment fees, support, incentives)}$$

**Cohort-based LTV** is more reliable than the churn formula: sum actual margin by cohort over time.

**Sensitivity:** LTV is very sensitive to churn; a small error in churn creates a large error in LTV.

```mermaid
flowchart LR
    SPEND["Marketing and sales spend"] --> CAC["CAC per retailer"]
    ORD["Orders per month"] --> REV["Take-rate revenue"]
    REV --> GM["Monthly gross margin"]
    GM --> LTV["LTV = margin / churn"]
    CAC --> RATIO["LTV to CAC and payback"]
    LTV --> RATIO
```

## 3. Worked Example
ShopSetu retailer economics (illustrative assumptions):

- Orders per retailer per month: 12 (3 a week), average order BDT 8,500, GMV = BDT 102,000 per month.
- Take rate 1.5 percent: revenue = BDT 1,530 a month. Variable costs (payment fees, support, incentives) take about 70 percent of that, leaving about BDT 459, which we round down to a margin of BDT 450 per retailer per month.
- Monthly churn 5 percent: lifetime = 20 months.
- LTV = 450 / 0.05 = BDT 9,000.
- CAC = BDT 1,800 (field agent plus voucher).
- LTV : CAC = 9,000 / 1,800 = 5.0. CAC payback = 1,800 / 450 = 4 months.

Sensitivity: if churn is 8 percent, lifetime 12.5 months, LTV = 450 / 0.08 = 5,625, ratio 3.1. If churn is 10 percent, LTV = 4,500, ratio 2.5. If CAC rises to BDT 3,000 with churn 5 percent: ratio 3.0. Decision: scale acquisition while monitoring churn and cohort margin monthly; set a stop rule: pause paid acquisition if LTV to CAC (measured by cohort) falls under 3 or payback exceeds 8 months.

## 4. Pitfalls
- **Using revenue instead of margin for LTV.** Costs matter.
- **Blended CAC hiding channel differences.** Compute per channel.
- **Ignoring discounting and uncertainty.** Long lifetimes are uncertain; cap at 3 to 5 years.
- **Using early cohorts for the whole future.** Later users may churn faster.
- **Forgetting the other side of a marketplace.** Distributors have their own CAC and LTV.

## 5. Try It
CAC 2,400; monthly margin 300; monthly churn 4 percent. Compute LTV, ratio and payback.

<details><summary>Answer</summary>

LTV = 300 / 0.04 = 7,500. Ratio = 7,500 / 2,400 = 3.125. Payback = 2,400 / 300 = 8 months.
</details>

## 6. Recall
Q: How is LTV approximated?
A: Monthly gross margin per customer divided by monthly churn.

Q: What is CAC payback?
A: The months of gross margin needed to recover the cost of acquiring a customer.

Q: Why is LTV sensitive to churn?
A: Because it divides by churn, so small changes in churn move it a lot.

Q: What belongs in CAC for a marketplace?
A: Sales and marketing spend plus incentives such as vouchers.
