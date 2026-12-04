@@ 1 | MODULE | Phase 7 - Capstone: ShopSetu Plan and Pitch | Combining strategy, prioritisation, roadmap, metrics and the business case into one decision pack | MUST
# Phase 7: Capstone: ShopSetu Plan and Pitch

You are the product lead for ShopSetu and have been asked to present a plan for the next four quarters to the CEO and the board. The pack must answer: what are we trying to achieve, what will we build and in what order, how will we know it works, and why is the investment worth it. Everything here reuses numbers from earlier phases so you can trace each figure.

```mermaid
flowchart LR
    A["Strategy and goals"] --> B["Prioritised four-quarter roadmap"]
    B --> C["Metrics and experiments"]
    C --> D["Business case and ask"]
```

**Prerequisites:** Phases 1 to 6.

@@ 2 | MODULE | The decision pack | From strategy to the board ask | MUST
# The decision pack

**Shared analogy: a pilot's flight plan.** The pilot files a destination (goals), a route with waypoints (roadmap), the instruments she will watch (metrics), and the fuel needed (business case). The control tower approves because every part fits the others.

@@ 3 | TOPIC | Capstone: From Strategy to a Four-Quarter Roadmap | Combine vision, scoring, capacity and OKRs into a plan | MUST
# Capstone: From Strategy to a Four-Quarter Roadmap

**Level: Advanced | Priority: MUST**

## 1. In Simple Words
This is the moment you turn the shopping list into a menu for the week. You know the strategy (which dishes fit the restaurant), the ratings (which dishes customers like), and the kitchen capacity (how many dishes the cooks can make). The roadmap is the weekly menu with the order of cooking.

## 2. How It Works
**Steps:**
1. **Restate strategy** (Phase 2): win the retailer through speed and trust, integrate with distributors, add payments and credit after habit forms.
2. **Set goals** as OKRs (Phase 3).
3. **Filter and score the backlog** (Phase 4): strategic filter, then RICE and WSJF; use MoSCoW for the first release; use Kano for the feature mix.
4. **Fit to capacity** (Phase 3): team of 8 engineers, focus factor 0.7, 60 percent new value.
5. **Sequence** by dependencies and cost of delay.
6. **Define metrics and guardrails** (Phase 5).
7. **Check money** (Phase 6).
8. **Communicate** as a Now-Next-Later and outcome roadmap with confidence labels.

**Capacity per quarter:** 8 x 3 x 0.7 = 16.8 person-months; new-value budget 60 percent = about 10.1; tech debt 20 percent = 3.4; buffer 20 percent = 3.4.

**Dependencies:** credit needs payments and a scoring model; payments needs gateway integration and regulatory review; the price list needs distributor integrations.

```mermaid
gantt
    title ShopSetu four-quarter roadmap
    dateFormat  YYYY-MM-DD
    section Q1 Habit
    Repeat order             :a1, 2027-01-01, 45d
    Order tracking           :a2, 2027-01-01, 35d
    Payments pilot stage 1   :a3, 2027-02-01, 60d
    section Q2 Trust and cash
    Payments full release    :b1, 2027-04-01, 60d
    Live price list          :b2, 2027-04-01, 75d
    section Q3 and Q4 Credit
    Credit pilot             :c1, 2027-07-01, 120d
    Distributor reporting    :c2, 2027-07-15, 60d
```

## 3. Worked Example
Quarter plan with effort (person-months) against the 10.1 new-value budget:

| Quarter | Items | Effort | Fit |
|---|---|---|---|
| Q1 | Repeat order 2.0, tracking 1.5, payments stage 1 2.0, onboarding experiments 1.0 | 6.5 | 3.6 spare, used for discovery on price list |
| Q2 | Payments full 2.0, live price list 3.0, experiments 1.0 | 6.0 | 4.1 spare |
| Q3 | Credit pilot part 1 3.0, distributor reporting 2.5 | 5.5 | 4.6 spare |
| Q4 | Credit pilot part 2 3.0, scale and hardening 2.0 | 5.0 | 5.1 spare |

Total build 23.0 person-months across 4 quarters; budget 40.4 (4 x 10.1). Why so much spare? Real teams take extra on support, incidents and unplanned work, and the plan intentionally leaves around 40 percent slack in new-value capacity (the roadmap is a hypothesis list). If slack remains at mid-quarter reviews, add a Should item (for example reporting). Consistency check with RICE: repeat order (3,200) and tracking (3,000) come first, payments (1,575) next, dark mode (400) is in the backlog but not scheduled, credit (375) is a strategic bet scheduled after payments.

OKRs for Q1: Objective "Make weekly ordering a habit". KR1 orders per retailer per week 3.0 to 3.6; KR2 8-week retention 60 to 70 percent; KR3 price disputes 5 to 2 percent (setting the base for Q2's price list). Guardrails: support tickets per 100 orders under 3; cancellation rate under 2 percent. Cost of delay: payments must launch before the festival season; a fixed-date item, so it moves up in the sequence if the season is within 6 months.

## 4. Pitfalls
- **Planning to 100 percent of capacity.** Leave slack for real life.
- **Scores overriding strategy.** A strategic bet may rank low; decide explicitly.
- **No dependency check.** Credit depends on payments; sequence accordingly.
- **Roadmap with dates for everything.** Use confidence levels.
- **Goals without guardrails.** Metrics can be gamed or hurt quality.

## 5. Try It
Draft Q2 OKRs for the "Trust and cash" theme.

<details><summary>Answer</summary>

Objective: Retailers trust price and payment. KR1: price disputes from 2 to under 1.5 percent. KR2: share of GMV paid in-app from 0 to 30 percent. KR3: payment failure rate below 1 percent. Guardrail: support tickets per 100 orders under 3.
</details>

## 6. Recall
Q: In what order do you build a roadmap from strategy?
A: Strategy, goals, filter and score, fit to capacity, sequence by dependencies, define metrics, check money, communicate.

Q: Why leave slack in the plan?
A: Support, incidents and learning consume capacity, and the plan is a hypothesis.

Q: When may a low-scoring item still be scheduled?
A: When it is a strategic bet or enables later value, if the decision is explicit.

Q: What links a roadmap theme to its goal?
A: An OKR with measurable key results and guardrails.

@@ 3 | TOPIC | Capstone: The Business Case and Board Pitch | One-page case, numbers, risks and the ask | MUST
# Capstone: The Business Case and Board Pitch

**Level: Advanced | Priority: MUST**

## 1. In Simple Words
A board member has five minutes and one question: "Should I approve this money?". A good pitch gives the answer first, the proof next, the risks honestly, and a clear next step, the way a surgeon explains an operation to a family.

## 2. How It Works
**One-page structure (the pyramid principle):**
1. **Recommendation and ask:** approve BDT 24 million for the payments module, staged in two releases.
2. **Why now:** retailers lose time and trust; competitors; festival season.
3. **What we will do:** scope and roadmap in one picture.
4. **The numbers:** NPV, IRR, payback, scenarios, break-even.
5. **Risks and mitigations:** regulation, adoption, delay.
6. **How we will know:** KPIs, gates and review dates.
7. **Decision needed and date.**

**Appendix:** assumption register, detailed cash flows, metric definitions, alternative options (including do nothing and buy).

**Presenting numbers:** state the base case and the range; show the stress case; explain what would make you stop.

**Tone:** confident about the problem, honest about uncertainty, specific about the ask.

**Decision hygiene:** circulate the pre-read in advance, give the decision rule (e.g. NPV positive at 12 percent and stage gate), and record the decision with owner and date in the decision log.

```mermaid
flowchart TB
    ASK["Recommendation and ask"] --> WHY["Why now"]
    WHY --> PLAN["Plan and roadmap"]
    PLAN --> NUM["Numbers and scenarios"]
    NUM --> RISK["Risks and gates"]
    RISK --> DEC["Decision needed"]
```

## 3. Worked Example
Board one-pager for ShopSetu payments (BDT million; 12 percent hurdle rate):

**Ask:** approve 24 over two stages: Stage 1 pilot 6 (10 distributors, 8 weeks), Stage 2 scale 18, released if the gate is met.

**Numbers (base case):**
- Cash flows: -24, 6, 10, 13, 14, 14.
- NPV 15.42; IRR 32.1 percent; simple payback 2.6 years; discounted payback 3.2 years.
- ROI over five years 137.5 percent; benefit-cost ratio 1.64.

**Scenarios:**

| Scenario | NPV | IRR |
|---|---|---|
| Pessimistic (one-year delay, -30 percent) | -4.33 | 6.2 percent |
| Base | 15.42 | 32.1 percent |
| Optimistic (+20 percent) | 23.31 | 40.9 percent |
| Probability-weighted (25/50/25) | 12.46 | |

**Break-even:** benefits can fall 39.1 percent before NPV is zero. **Build versus buy:** buying a gateway costs PV 25.63 versus building 34.81; recommendation: buy the gateway and build the retailer experience, with a fee cap and exit clause (the five-year costs above refer to the gateway component only). **Stage gate:** at least 30 percent of GMV through the app among pilot distributors, payment failure rate under 1 percent, no unresolved compliance finding; if missed, stop and lose at most 6 rather than 24.

**Risks:** regulation (legal review before pilot; verify current Bangladesh Bank requirements), distributor adoption (pilot with agreed incentives), delay (staged scope, buffer in plan). **Decision needed by 15 January:** approve Stage 1 now and conditionally approve Stage 2.

Check list for the pack: every number appears with its source phase; every assumption is in the register; the do-nothing option is shown (no payments: GMV growth limited by cash handling, estimated loss of expected value 15.42).

## 4. Pitfalls
- **Burying the ask on slide 10.** Lead with it.
- **Presenting only the base case.** Show the stress case and the stop rule.
- **Mixing build costs with the buy option in the numbers.** State clearly which cost basis each figure uses.
- **Over-long decks.** One page plus appendix.
- **No decision date or owner.** Close with the next step.

## 5. Try It
Write the first two sentences of the pitch for a project with NPV 8 and payback 2 years.

<details><summary>Answer</summary>

"I recommend approving BDT 20 million for the new reporting module, staged in two releases. At a 12 percent hurdle rate it creates BDT 8 million of present value and pays back in two years; we can stop after the pilot if the gate is not met."
</details>

## 6. Recall
Q: What goes first in a board pitch?
A: The recommendation and the specific ask.

Q: Why stage the funding?
A: To limit the loss if the pilot fails and release money against evidence.

Q: What should the numbers section show besides the base case?
A: Scenarios, break-even and the stop rule.

Q: What belongs in the appendix?
A: Assumptions, detailed cash flows, metric definitions and alternative options.
