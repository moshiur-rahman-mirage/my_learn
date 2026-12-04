@@ 1 | MODULE | Phase 3 - Roadmaps, Goals and Stakeholders | Turning strategy into a plan people can follow and agree on | MUST
# Phase 3: Roadmaps, Goals and Stakeholders

A roadmap is a communication tool, not a promise of dates for every feature. This phase covers the kinds of roadmap, goals with OKRs, planning against real capacity, how to share a roadmap honestly, and how to manage the people who will want to change it.

```mermaid
flowchart LR
    A["Roadmap types"] --> B["OKRs"]
    B --> C["Capacity and dependencies"]
    C --> D["Communicating and defending the roadmap"]
    D --> E["Stakeholders"]
```

**Prerequisites:** Phases 1 and 2.

@@ 2 | MODULE | Building the roadmap | Formats, goals, capacity and communication | MUST
# Building the roadmap

**Shared analogy: a travel itinerary.** A good itinerary lists the cities (themes) in order and roughly when, but does not schedule every minute. Flights are delayed, so you leave slack. A roadmap works the same way: direction and sequence, with certainty falling the further out you look.

@@ 3 | TOPIC | Roadmap Types and Formats | Timeline, now-next-later, theme and outcome roadmaps | MUST
# Roadmap Types and Formats

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A weather forecast says "sunny tomorrow, probably cloudy next week, unknown next month" and nobody is angry when week three changes. A roadmap should speak the same way: confident about now, honest about later.

## 2. How It Works
| Format | Shows | Strength | Weakness |
|---|---|---|---|
| Timeline (Gantt-like) | Features against dates | Familiar to executives, sales | Looks like a promise |
| Now-Next-Later | Three horizons without dates | Honest about uncertainty | Some stakeholders want dates |
| Theme-based | Problems or themes per quarter | Focus on outcomes | Needs trust |
| Outcome-based | Goals and metrics, solutions hidden | Strong alignment | Harder to explain delivery |
| Release / delivery | Specific releases, scope | Delivery teams | Not strategy |

**Choosing:** use outcome or theme roadmaps for strategy and leadership, now-next-later for the product team, and release plans only for near-term delivery. Maintain different **views** of one source of truth for different audiences (executives, sales, engineers).

**Principles:**
- Show **outcomes and problems**, not just features.
- Certainty decreases with distance; label confidence.
- Include **non-feature work**: tech debt, reliability, compliance, research.
- Be explicit about **what is not on the roadmap**.
- Review monthly; replan quarterly.
- Link each item to a strategic goal and a metric.

**Confidence levels:** committed (in build), planned (validated), exploring (hypothesis). Date commitments only for committed items.

**Roadmap hygiene:** avoid more than 3 to 5 themes per quarter; cap work in progress.

```mermaid
gantt
    title ShopSetu theme roadmap (quarters)
    dateFormat  YYYY-MM-DD
    section Habit
    Repeat order and tracking   :done, h1, 2027-01-01, 90d
    section Trust
    Live price list             :t1, 2027-04-01, 90d
    section Cash flow
    Mobile payments             :c1, 2027-04-01, 120d
    section Credit
    Credit pilot                :cr1, after c1, 90d
```

## 3. Worked Example
Same content in two formats.

**Now-Next-Later (for the team):**

| Now | Next | Later |
|---|---|---|
| Repeat last order, order tracking | Live price list, mobile payments | Credit for retailers, reporting for distributors |

**Outcome roadmap (for executives):**

| Quarter | Goal | Success measure |
|---|---|---|
| Q1 | Habit: retailers order weekly | Orders per retailer per week from 3.0 to 3.4 |
| Q2 | Trust and cash flow | Price disputes below 2 percent; 30 percent of GMV paid in-app |
| Q3 to Q4 | Credit pilot | 500 retailers; default under 3 percent |

A sales colleague asks "Will credit launch in September?". Honest answer: "Credit is in the exploring horizon. Our plan is a pilot in Q3 if the payments launch hits its measure; we will confirm in the Q2 review." That keeps the promise honest.

## 4. Pitfalls
- **Dates for every item.** Dates become commitments; use ranges and horizons.
- **Roadmap as a feature list.** Add goals and metrics.
- **Ignoring tech debt on the roadmap.** It returns as outages and delays.
- **One roadmap for every audience.** Create views.
- **Never saying what was dropped.** Publish a "not doing" list and changes.

## 5. Try It
Convert "Release 3.2 on June 15: bulk order upload, new login, report export" into an outcome roadmap item.

<details><summary>Answer</summary>

Theme: "Distributor onboarding is faster". Measure: median onboarding time from 14 to 5 days; features (bulk upload, report export) are candidate solutions.
</details>

## 6. Recall
Q: What is a now-next-later roadmap?
A: A roadmap with three horizons and no fixed dates, expressing certainty that fades with distance.

Q: Why show outcomes instead of only features?
A: Outcomes keep the team focused on value and allow flexibility in how to achieve it.

Q: Should tech debt appear on a roadmap?
A: Yes, as explicit work with a goal, so capacity is protected.

Q: Which roadmap format looks most like a promise?
A: The timeline with dates.

@@ 3 | TOPIC | OKRs: Objectives and Key Results | Setting measurable goals and scoring them honestly | MUST
# OKRs: Objectives and Key Results

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
An objective is where you want to go ("be the shop's default way to restock"); key results are the road signs that show you are getting there ("3.6 orders a week", "70 percent retention"). Together they replace "work harder" with "move these numbers".

## 2. How It Works
**Objective:** qualitative, inspiring, time-bound (a quarter or a year). **Key results (KR):** 2 to 5 measurable outcomes with a start value and a target; each measures progress toward the objective, not tasks done.

**Rules:**
- A KR is a **result**, not an **activity**: "increase weekly orders per retailer" not "launch repeat order".
- Include a baseline and a target.
- **Committed** versus **aspirational** (stretch) OKRs: committed ones should be achieved about fully; aspirational ones are scored around 0.6 to 0.7 as typical (a convention of some organisations; adapt to yours).
- Limit to 3 to 5 objectives per team.
- Align vertically (company to team) without mechanically cascading.
- OKRs are not performance reviews or a task list.

**Scoring a key result:**

$$\text{Score} = \frac{\text{actual} - \text{start}}{\text{target} - \text{start}}$$

capped between 0 and 1. The objective score is the average of its KR scores (or weighted).

**Health metrics** (guardrails) protect against gaming: for example, support tickets per order must not rise.

**Cadence:** set at quarter start, check-in weekly or fortnightly, mid-quarter review, score and retrospective at the end.

**Link with roadmap:** initiatives (features and experiments) are bets on moving KRs.

```mermaid
flowchart TB
    O["Objective: be the default way shops restock"] --> K1["KR1: orders per retailer per week 3.0 to 3.6"]
    O --> K2["KR2: 8-week retention 60 to 70 percent"]
    O --> K3["KR3: price disputes 5 to 2 percent"]
    K1 --> I1["Initiative: repeat order"]
    K2 --> I2["Initiative: order tracking"]
    K3 --> I3["Initiative: live price list"]
```

## 3. Worked Example
Quarter-end scoring for the objective above.

| KR | Start | Target | Actual | Score |
|---|---|---|---|---|
| KR1 orders per retailer per week | 3.0 | 3.6 | 3.4 | (3.4 - 3.0) / 0.6 = 0.67 |
| KR2 8-week retention | 60 percent | 70 percent | 66 percent | 6 / 10 = 0.60 |
| KR3 price disputes | 5 percent | 2 percent | 2 percent | 3 / 3 = 1.00 |

Objective score = (0.67 + 0.60 + 1.00) / 3 = 0.76. Interpretation for an aspirational objective: a good quarter. The retrospective asks why KR2 lagged: retention depends on order tracking, which slipped by 4 weeks. The next OKR keeps KR2 and adds a guardrail (support tickets per 100 orders stays below 3). KR3 hit target; the team retires it and replaces it with a new measure so the target stops steering effort.

## 4. Pitfalls
- **KRs that are tasks.** "Ship feature X" is an output; measure the effect.
- **Sandbagging.** Teams set easy targets; use aspirational targets and honest scoring.
- **Too many OKRs.** Focus fails; limit.
- **Using OKRs for individual bonuses.** People hide risk; separate from compensation.
- **Never checking in.** OKRs die in a spreadsheet; review regularly.

## 5. Try It
Score a KR: start 40, target 60, actual 55.

<details><summary>Answer</summary>

(55 - 40) / (60 - 40) = 15 / 20 = 0.75.
</details>

## 6. Recall
Q: What is the difference between an objective and a key result?
A: The objective is the qualitative aim; key results are measurable outcomes that show progress.

Q: How is a KR scored?
A: (Actual - start) divided by (target - start), capped between 0 and 1.

Q: Why add health metrics?
A: To prevent gaming a KR at the expense of quality elsewhere.

Q: Should KRs be tasks?
A: No, they should be outcomes.

@@ 3 | TOPIC | Capacity Planning, Dependencies and Release Planning | Fitting ambition into real engineering capacity | MUST
# Capacity Planning, Dependencies and Release Planning

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A truck has a weight limit. You can have the best roadmap in the world, but if the load exceeds capacity, something falls off on the way. Capacity planning counts how much the team can really carry in a quarter, and dependencies tell you what must be loaded first.

## 2. How It Works
**Capacity** = people x time x focus factor. Subtract leave, meetings, support and unplanned work. A focus factor of 0.6 to 0.75 is a common planning range (calibrate with your own data).

$$\text{Capacity (person-months)} = \text{people} \times \text{months} \times \text{focus factor}$$

**Allocation policy:** split capacity by purpose, for example 60 percent new value, 20 percent tech debt and reliability, 20 percent buffer for support and surprises. The policy protects the long term.

**Estimation:** use relative sizing (story points) or time ranges (best, likely, worst). Early estimates should be ranges; refine as discovery proceeds.

**Dependencies:** technical (service B before feature A), team (another team's API), external (bank approval, regulator), data (migration), and people (a key expert). Draw them; the **critical path** is the longest chain.

**Release planning:** continuous delivery avoids "big release dates"; use feature flags to separate deploy from release; plan milestones around external events (launch dates, partner dates).

**Risks to schedule:** unknown scope, new technology, external approvals. Add buffers at the plan level, not each task.

**Cost of delay** matters when sequencing: a small item that blocks a large one should go first.

```mermaid
flowchart LR
    API["Payment gateway integration"] --> PAY["Mobile payments in app"]
    BANK["Bank and regulator approval"] --> PAY
    PAY --> CRED["Credit pilot"]
    SCORE["Credit scoring model"] --> CRED
```

## 3. Worked Example
ShopSetu team: 8 engineers, one quarter (3 months), focus factor 0.7.

Capacity = 8 x 3 x 0.7 = 16.8 person-months. Allocation: 60 percent new value = 10.1; 20 percent tech debt = 3.4; 20 percent buffer = 3.4 (total 16.9 with rounding; use 16.8).

Candidate items and effort (person-months): repeat order 2.0, order tracking 1.5, live price list 3.0, mobile payments 4.0, credit pilot 6.0. New-value budget is 10.1.

- Choose repeat order + order tracking + mobile payments = 2.0 + 1.5 + 4.0 = 7.5; remaining 2.6, not enough for live price list (3.0).
- Option: swap payments for live price list: 2.0 + 1.5 + 3.0 = 6.5; remaining 3.6 (not enough for payments at 4.0).
- Could we do both price list and payments? 2.0 + 1.5 + 3.0 + 4.0 = 10.5 exceeds 10.1 by 0.4 (about 4 percent). Options: reduce scope of one item, borrow from the buffer (risky), or move tracking to next quarter.

The credit pilot at 6.0 depends on payments, so it cannot start this quarter anyway. Decision: ship repeat order, tracking and mobile payments; start price list next quarter; the 2.6 left is spent on discovery for the price list and on payment compliance work.

## 4. Pitfalls
- **Planning to 100 percent.** No slack means any surprise breaks the plan.
- **Ignoring support and tech debt.** They consume capacity either way.
- **Hidden dependencies.** Ask teams and external parties early.
- **Estimates treated as promises.** Share ranges and confidence.
- **Re-planning only at quarter end.** Adjust monthly.

## 5. Try It
Compute capacity for 6 engineers over 3 months at focus factor 0.65 and the 60 percent new-value share.

<details><summary>Answer</summary>

6 x 3 x 0.65 = 11.7 person-months; 60 percent = 7.0.
</details>

## 6. Recall
Q: How is capacity calculated?
A: People times months times a focus factor that accounts for non-project time.

Q: Why allocate capacity to tech debt?
A: To protect long-term speed and reliability from being crowded out by features.

Q: What is the critical path?
A: The longest chain of dependent tasks that determines the earliest finish.

Q: Why use feature flags in release planning?
A: They separate deployment from release, reducing risk and date pressure.

@@ 3 | TOPIC | Communicating the Roadmap and Managing Technical Debt | Telling the story, saying no with evidence and protecting engineering health | SHOULD
# Communicating the Roadmap and Managing Technical Debt

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
Imagine telling a family why the holiday route changed. You explain the reason (road closed), the new plan and what it means for arrival, not a long apology. A roadmap review is the same: context, change, impact, ask.

## 2. How It Works
**Roadmap presentation structure:**
1. Strategy and goals recap (one slide).
2. Results so far (metrics).
3. What we learned.
4. The plan: now, next, later, with confidence.
5. What is not on the roadmap, and why.
6. Risks, dependencies and the asks (decisions needed).

**Audience-specific views:** executives (outcomes, investment, risk), sales and support (what is coming, what to say to customers, no dates unless committed), engineering (priority and rationale), customers (public roadmap with themes only).

**Handling change requests:** acknowledge, record, evaluate against goals and capacity, answer with a decision and reason within a set time. A transparent **request log** with status builds trust.

**Technical debt:** make it visible. Categories: deliberate (prudent shortcuts), accidental, bit rot, architecture limits. Describe it in business terms: "deploys take 4 hours so each bug fix is delayed", not "refactor module X".

**Debt quantification:** estimate interest as extra time per change or incident cost:

$$\text{Debt interest per quarter} = \text{extra hours per change} \times \text{changes per quarter} \times \text{hourly cost}$$

Compare with the cost to repay. Repay when payback is short or risk (outages, security) is high.

**Guardrails:** a standing allocation (for example 20 percent), a debt register with owners, and "boy-scout" rules for small clean-ups in touched code.

```mermaid
flowchart LR
    CR["Change request"] --> LOG["Log and acknowledge"]
    LOG --> EV["Evaluate vs goals and capacity"]
    EV --> DEC{"Fits now?"}
    DEC -- "Yes" --> PL["Schedule"]
    DEC -- "No" --> BK["Backlog or decline with reason"]
```

## 3. Worked Example
Debt case: ShopSetu's order service has slow tests; every change costs an extra 3 hours of waiting. The team makes 60 changes a quarter; engineer cost is BDT 1,500 an hour.

Interest = 3 x 60 x 1,500 = BDT 270,000 per quarter. Repair effort: 1 person-month (about 160 hours at BDT 1,500 = BDT 240,000). The repair pays back in 240,000 / 270,000 = 0.89 quarters, so within about 11 weeks. Strong case; presented as "faster releases and fewer late bugs". The product manager commits one engineer for one month from the debt allocation, communicated in the roadmap as a theme "Release speed" with a measure: lead time from commit to production from 2 days to under 1 day.

Sales asks for "credit in September". The answer uses the template: "Credit depends on payments launch results in Q2; our plan is a pilot in Q3. We will update you after the Q2 review; for customer conversations, say 'planned pilot', not a date."

## 4. Pitfalls
- **Surprise changes.** Communicate early; do not wait for the quarterly review.
- **Apologetic tone for every "no".** Give reasons and alternatives.
- **Describing debt in jargon.** Translate to delay, risk and cost.
- **Debt work with no measure.** Define the outcome (lead time, incidents).
- **Hiding the not-doing list.** It helps stakeholders understand trade-offs.

## 5. Try It
Compute payback in quarters: interest BDT 150,000 per quarter, repair cost BDT 300,000.

<details><summary>Answer</summary>

300,000 / 150,000 = 2 quarters.
</details>

## 6. Recall
Q: What should be in a roadmap presentation?
A: Strategy recap, results, learning, plan with confidence, not-doing list, and risks with decisions needed.

Q: How do you make tech debt understandable to business people?
A: Express its impact as delay, risk and cost, not as code details.

Q: What is the formula for debt interest?
A: Extra hours per change times changes per period times hourly cost.

Q: Why keep a request log?
A: It makes decisions transparent and builds trust with requesters.
