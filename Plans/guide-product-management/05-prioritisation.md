@@ 1 | MODULE | Phase 4 - Prioritisation Frameworks | Choosing what to build first with evidence instead of opinion | MUST
# Phase 4: Prioritisation Frameworks

Every team has more ideas than capacity. Prioritisation is the discipline of choosing, and of explaining the choice. No framework gives the truth: each one structures the conversation, makes assumptions visible and reduces bias. In this phase you learn RICE, WSJF, MoSCoW, Kano and value-versus-effort (with ICE), and how to combine them.

All examples use the ShopSetu backlog: **repeat last order**, **order tracking**, **mobile payments**, **credit limit for retailers**, **dark mode**.

```mermaid
flowchart LR
    A["Principles and cost of delay"] --> B["RICE"]
    B --> C["WSJF"]
    C --> D["MoSCoW"]
    D --> E["Kano"]
    E --> F["Value vs effort, ICE, combining"]
```

**Prerequisites:** Phases 1 to 3.

@@ 2 | MODULE | Principles and scoring frameworks | Ranking by value, cost of delay and customer need | MUST
# Principles and scoring frameworks

**Shared analogy: packing a suitcase for a short trip.** You cannot take everything. You choose by importance (passport first), by weight (what costs space), and by when you need it (the umbrella is only useful if it rains). Frameworks make those trade-offs explicit.

@@ 3 | TOPIC | Prioritisation Principles, Cost of Delay and Bias | What every framework tries to do and where it goes wrong | MUST
# Prioritisation Principles, Cost of Delay and Bias

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A hospital triage nurse does not treat patients in arrival order. She asks how bad it is, how fast it gets worse, and how long treatment takes. Prioritising a backlog is triage: severity, urgency and effort.

## 2. How It Works
**What every framework weighs:** value (benefit to users and business), effort (cost), urgency (cost of delay), risk and confidence (how sure are we?), and strategic fit.

**Cost of delay (CoD):** the value lost per unit of time that an item is late. Three common shapes:
- **Standard**: steady loss per week (missed revenue).
- **Fixed date**: value drops sharply after a deadline (regulatory date, festival season).
- **Intangible or growing**: loss grows slowly then accelerates (security risk, tech debt).

**Sequencing rule:** to maximise value with limited capacity, do the items with the highest CoD per unit of effort first (the weighted shortest job first idea):

$$\text{priority} = \frac{\text{cost of delay}}{\text{duration or effort}}$$

**Biases to watch:**
- HiPPO (highest paid person's opinion).
- Recency (the last customer call).
- Loudest voice.
- Sunk cost (we already started).
- Confirmation (we look for supporting data).
- Shiny object (new technology).
- Planning fallacy (underestimating effort).

**Guardrails:** score as a group, record assumptions, use ranges for uncertain inputs, review scores after delivery to calibrate ("we estimated reach 4,000, actual 2,800").

**Frameworks are conversation tools:** if the ranking surprises you, investigate the inputs, do not just override or obey.

**Strategic filter first:** drop items that do not support the current goals before scoring.

```mermaid
flowchart LR
    BL["Backlog ideas"] --> FIL["Strategy filter: supports current goals?"]
    FIL --> SC["Score with a framework"]
    SC --> RK["Rank"]
    RK --> CH["Sanity check and capacity fit"]
    CH --> CM["Commit to roadmap"]
```

## 3. Worked Example
Cost-of-delay shapes at ShopSetu:

| Item | Shape | Example |
|---|---|---|
| Mobile payments | Standard | Each month of delay loses fee revenue (BDT 255,000 a week at assumed volumes) |
| Eid festival ordering feature | Fixed date | Value is high only if live before the festival rush |
| Fixing a security issue | Intangible | Risk of a breach grows with exposure |

For the fixed-date item (festival feature): if it ships 2 weeks late, a large share of its seasonal value disappears, so it must come first even if its normal-score value is modest. Compare two items for 2 person-months: A (CoD BDT 400,000 per month, effort 2) gives 200,000 per effort-month; B (CoD 300,000 per month, effort 1) gives 300,000 per effort-month; B first even though A has the higher absolute CoD. If done B then A: total delay cost A waits 1 month (400,000), B waits 0 = 400,000. If A then B: B waits 2 months = 600,000. B first saves BDT 200,000.

## 4. Pitfalls
- **Using a framework as an oracle.** Scores hide assumptions; discuss them.
- **Scoring alone.** Group scoring reduces individual bias.
- **Ignoring cost of delay.** A deadline can outrank value scores.
- **False precision.** Scores such as 3,142.7 imply certainty that does not exist; use ranges.
- **Never revisiting.** Re-score as evidence arrives.

## 5. Try It
Which goes first: item X with CoD 600,000 a month and effort 3, or item Y with CoD 250,000 a month and effort 1?

<details><summary>Answer</summary>

X: 600,000 / 3 = 200,000 per effort-month. Y: 250,000 / 1 = 250,000. Y first.
</details>

## 6. Recall
Q: What is cost of delay?
A: The value lost for each unit of time a feature is not delivered.

Q: What is the HiPPO bias?
A: Deciding by the opinion of the highest paid person rather than evidence.

Q: What does the "cost of delay divided by effort" rule maximise?
A: Total value delivered when capacity is limited.

Q: Name two ways to reduce bias in scoring.
A: Score as a group and record and later check assumptions.

@@ 3 | TOPIC | RICE Scoring | Reach, Impact, Confidence and Effort | MUST
# RICE Scoring

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Imagine choosing which village to bring a mobile clinic to. You count how many people it would reach, how much it would help each, how sure you are, and how long the trip takes. RICE multiplies the first three and divides by the cost.

## 2. How It Works
**RICE score:**

$$\text{RICE} = \frac{\text{Reach} \times \text{Impact} \times \text{Confidence}}{\text{Effort}}$$

- **Reach**: number of users or events affected in a time period (for example retailers per quarter). Use real data.
- **Impact**: effect per person on the goal, on a scale: 3 massive, 2 high, 1 medium, 0.5 low, 0.25 minimal.
- **Confidence**: how sure you are of the estimates: 100 percent high, 80 percent medium, 50 percent low. Below 50 percent means "do research first".
- **Effort**: person-months across product, design and engineering.

**Strengths:** forces teams to think about reach, penalises uncertain ideas, easy to compute. **Weaknesses:** Impact is subjective, ignores dependencies and strategic fit, and favours broad small improvements over a focused big one; reach depends on the chosen period and segment.

**Tips:** define the metric each Impact refers to (e.g. orders per retailer); calibrate Impact with past examples; keep Effort ranges; review results after launch to improve estimates.

**Sensitivity check:** vary the most uncertain input and see if the ranking changes. If it does, gather evidence for that input.

```mermaid
flowchart LR
    R["Reach"] --> M["Multiply"]
    I["Impact"] --> M
    C["Confidence"] --> M
    M --> D["Divide by Effort"]
    D --> S["RICE score"]
```

## 3. Worked Example
ShopSetu quarter backlog scored with RICE (calculated with a short script):

| Item | Reach | Impact | Confidence | Effort | RICE |
|---|---|---|---|---|---|
| Repeat last order | 4,000 | 2 | 0.8 | 2.0 | 4,000 x 2 x 0.8 / 2 = 3,200 |
| Order tracking | 5,000 | 1 | 0.9 | 1.5 | 5,000 x 1 x 0.9 / 1.5 = 3,000 |
| Mobile payments | 3,000 | 3 | 0.7 | 4.0 | 3,000 x 3 x 0.7 / 4 = 1,575 |
| Dark mode | 800 | 0.25 | 1.0 | 0.5 | 800 x 0.25 x 1 / 0.5 = 400 |
| Credit limit | 1,500 | 3 | 0.5 | 6.0 | 1,500 x 3 x 0.5 / 6 = 375 |

Ranking: repeat order (3,200), tracking (3,000), payments (1,575), dark mode (400), credit (375).

Sensitivity: if repeat order's confidence were 0.5 instead of 0.8: 4,000 x 2 x 0.5 / 2 = 2,000, which would put it below tracking. So run a prototype test to raise confidence. Credit ranks last because of low confidence (0.5) and high effort, but it is strategically important (enables revenue later); RICE does not capture that, so the team treats it as a strategic bet to de-risk with research, not as a feature to rank away.

## 4. Pitfalls
- **Impact scored by feel.** Anchor to a metric and past examples.
- **Using reach from a different period.** Compare on the same period and segment.
- **Over-trusting low-confidence ideas that score high.** Confidence is part of the formula; do not inflate it.
- **Ignoring strategy and dependencies.** Overlay them after scoring.
- **Gaming effort estimates.** Use engineering-owned estimates.

## 5. Try It
Compute RICE: Reach 2,500, Impact 1, Confidence 0.8, Effort 2.

<details><summary>Answer</summary>

2,500 x 1 x 0.8 / 2 = 1,000.
</details>

## 6. Recall
Q: What does RICE stand for?
A: Reach, Impact, Confidence, Effort.

Q: What does a confidence below 50 percent suggest?
A: Do more research before committing.

Q: A weakness of RICE?
A: Impact is subjective and strategy and dependencies are not captured.

Q: Why run a sensitivity check?
A: To see whether the ranking depends on one uncertain input that needs evidence.

@@ 3 | TOPIC | WSJF: Weighted Shortest Job First | Sequencing by cost of delay divided by job size | SHOULD
# WSJF: Weighted Shortest Job First

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
A courier with a full van delivers the small, urgent parcels first, because many customers get happy fast. Big parcels with little urgency wait. WSJF applies this to features: the quickest high-value-per-day items go first.

## 2. How It Works
WSJF comes from lean economics and is used in the Scaled Agile Framework (verify current SAFe terminology).

$$\text{WSJF} = \frac{\text{Cost of Delay}}{\text{Job Size}}, \quad \text{Cost of Delay} = \text{UBV} + \text{TC} + \text{RR/OE}$$

- **User or business value (UBV)**: relative value to users and the business.
- **Time criticality (TC)**: how value decays with time; deadlines, windows.
- **Risk reduction or opportunity enablement (RR/OE)**: how much the item reduces risk or opens later options.
- **Job size**: relative effort (duration).

Use **relative scoring** with a Fibonacci-like scale (1, 2, 3, 5, 8, 13, 20): pick the smallest item for each criterion as 1 and rate others against it. Score as a group.

**Strengths:** includes time and enablement; produces a clear sequence for limited capacity. **Weaknesses:** relative scores are subjective; job size can be gamed; comparing across unlike items is hard.

**When to use:** many items of different sizes, a delivery team with a fixed capacity, and genuine deadlines or dependencies.

**Rule of thumb:** small, urgent, enabling items rise to the top.

```mermaid
flowchart TB
    UBV["User and business value"] --> COD["Cost of Delay"]
    TC["Time criticality"] --> COD
    RR["Risk reduction and opportunity enablement"] --> COD
    COD --> W["Divide by job size"]
    JS["Job size"] --> W
    W --> OUT["WSJF score: higher goes first"]
```

## 3. Worked Example
ShopSetu items scored relatively (values assigned by the team; calculated by script):

| Item | UBV | TC | RR/OE | CoD | Job size | WSJF |
|---|---|---|---|---|---|---|
| Repeat order | 8 | 5 | 3 | 16 | 2 | 8.0 |
| Order tracking | 5 | 3 | 2 | 10 | 3 | 3.3 |
| Mobile payments | 8 | 13 | 5 | 26 | 8 | 3.25 |
| Credit limit | 13 | 13 | 8 | 34 | 13 | 2.6 |

Ranking: repeat order (8.0), tracking (3.3), payments (3.25), credit (2.6). Repeat order wins by being small and valuable. Payments has high time criticality (a distributor deal and a festival season, TC 13), so its CoD is large, but job size 8 drags the score down. Tracking and payments are almost tied (3.33 versus 3.25), so a tie-break by strategy (payments enable credit) favours payments if the capacity allows both. Note the difference from RICE: tracking edged payments by a wide margin there because Reach dominated; here time criticality and enablement help payments. Neither is "right"; the team discusses what the differences reveal.

## 4. Pitfalls
- **Using absolute numbers.** WSJF uses relative scores; do not mix scales.
- **Inflating time criticality.** Everything seems urgent; require a stated reason or date.
- **Ignoring size accuracy.** Poor estimates distort the order; revisit as discovery proceeds.
- **Applying to unlike work.** A security fix and a feature may need different handling.
- **Treating the rank as final.** Check dependencies and capacity.

## 5. Try It
Compute WSJF for UBV 5, TC 8, RR/OE 3, job size 4.

<details><summary>Answer</summary>

CoD = 16; WSJF = 16 / 4 = 4.
</details>

## 6. Recall
Q: What are the components of cost of delay in WSJF?
A: User or business value, time criticality, and risk reduction or opportunity enablement.

Q: What does WSJF favour?
A: Small items with high cost of delay.

Q: Why use relative scoring?
A: Absolute estimates are unreliable; comparing items against each other is easier.

Q: What can make an item score well on WSJF even with low user value?
A: High time criticality or strong enablement of later work.

@@ 3 | TOPIC | MoSCoW Prioritisation | Must, Should, Could and Won't for release scoping | MUST
# MoSCoW Prioritisation

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
Packing for a flight: passport (must), laptop (should), a second book (could), the kitchen sink (won't). MoSCoW puts each item into a bucket so that when the suitcase is full you know what stays behind.

## 2. How It Works
**Categories** (for a defined time box, such as a release):
- **Must have**: without it the release is not viable or legal; the product fails its purpose.
- **Should have**: important but there is a workaround for now; painful to omit.
- **Could have**: desirable, small impact if left out.
- **Won't have this time**: agreed as out of scope for this time box (not "never").

**Guidance:**
- Keep Must items to roughly 60 percent of the capacity, Should 20 percent, Could 20 percent (a commonly cited rule of thumb in some methods; adapt to your risk).
- Define Must objectively: legal, safety, or "the release fails without it".
- Ask the **"what happens if we do not ship this?"** question.
- Record Won't items so they are visible and revisited.
- Re-run at each planning cycle; items move.

**Strengths:** simple, understood by everyone, good for scope negotiation and fixed deadlines. **Weaknesses:** no ordering within a bucket; "everything is Must" inflation; no effort or value numbers.

**Combine** with RICE or WSJF to order inside buckets, and use capacity to check the Must share.

```mermaid
pie title Release 1 capacity by MoSCoW (person-months)
    "Must" : 6
    "Should" : 1.5
    "Could" : 1
    "Buffer" : 1.5
```

## 3. Worked Example
Payments release at ShopSetu, capacity for new value 10 person-months.

| Item | Effort | MoSCoW | Reason |
|---|---|---|---|
| Pay via mobile wallet at checkout | 3.0 | Must | The release purpose |
| Settlement report for distributors | 2.0 | Must | Distributors cannot reconcile otherwise |
| Payment failure handling and retries | 1.0 | Must | Money safety |
| Refund flow | 1.5 | Should | Manual refund is a workaround |
| Saved payment method | 1.0 | Could | Convenience |
| Multiple wallet providers | 2.5 | Won't (this release) | Start with one |

Must total = 3.0 + 2.0 + 1.0 = 6.0 person-months, which is 60 percent of 10. Should = 1.5 (15 percent). Could = 1.0 (10 percent). Sum = 8.5, leaving 1.5 (15 percent) unallocated as buffer. The Won't item is visible: "multiple providers" will be re-evaluated after the pilot. When engineering finds that retries need 0.5 extra, the team uses the buffer instead of cutting a Must.

## 4. Pitfalls
- **Everything is a Must.** Challenge each with "what breaks if it is missing?".
- **No time box.** MoSCoW needs a defined release or period.
- **Treating Won't as never.** It means not now; revisit.
- **No ordering within Must.** Sequence them by dependencies and risk.
- **Skipping capacity checks.** The Must list must fit.

## 5. Try It
Classify "export order history to CSV" for a payments release.

<details><summary>Answer</summary>

Probably Could or Won't for that release, as it does not affect payment viability; unless a distributor deal requires it, then Should.
</details>

## 6. Recall
Q: What does the W in MoSCoW stand for?
A: Won't have this time, meaning agreed out of scope for the time box.

Q: What guideline limits Must items?
A: Roughly 60 percent of capacity, leaving room for Should, Could and buffer.

Q: What question tests whether something is a Must?
A: "What happens if we do not ship this?"

Q: A weakness of MoSCoW?
A: It does not rank within buckets and is prone to inflation.

@@ 3 | TOPIC | Kano Model | Basic, performance and delight features from customer responses | SHOULD
# Kano Model

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
In a hotel room you expect a clean bed (not noticed if present, awful if missing). Faster wifi makes you happier the better it is. A free welcome fruit basket surprises you, and you would not miss it if absent. Kano sorts features into these three kinds because each affects satisfaction differently.

## 2. How It Works
**Categories:**
- **Must-be (basic)**: expected; absent causes dissatisfaction, present gives no extra delight.
- **One-dimensional (performance)**: more is better; satisfaction rises linearly.
- **Attractive (delighters)**: unexpected; absent causes no complaint, present delights.
- **Indifferent**: users do not care.
- **Reverse**: some users dislike it.

**Survey method:** for each feature ask two questions: a **functional** question ("If the app has this feature, how do you feel?") and a **dysfunctional** one ("If it does not, how do you feel?"). Answers: I like it, I expect it, I am neutral, I can tolerate it, I dislike it. Combine with the evaluation table:

| Functional (has) \ Dysfunctional (lacks) | Like | Expect | Neutral | Tolerate | Dislike |
|---|---|---|---|---|---|
| Like | Questionable | Attractive | Attractive | Attractive | One-dimensional |
| Expect | Reverse | Indifferent | Indifferent | Indifferent | Must-be |
| Neutral | Reverse | Indifferent | Indifferent | Indifferent | Must-be |
| Tolerate | Reverse | Indifferent | Indifferent | Indifferent | Must-be |
| Dislike | Reverse | Reverse | Reverse | Reverse | Questionable |

Classify each respondent, then take the most frequent category (mode) per feature. Use 15 to 30 respondents per segment (heuristic).

**Dynamics:** delighters become performance features and then basics over time (mobile payments, once novel, become expected).

**Use:** choose a balanced release: all must-be items, some performance, one delighter.

```mermaid
quadrantChart
    title Kano categories (illustrative placement)
    x-axis Feature absent --> Feature well implemented
    y-axis Dissatisfied --> Satisfied
    quadrant-1 Delighters
    quadrant-2 Weak
    quadrant-3 Must-be gaps
    quadrant-4 Basics met
    Stock accuracy: [0.8, 0.45]
    Order tracking: [0.7, 0.7]
    Repeat order: [0.85, 0.9]
    Login works: [0.9, 0.4]
```

## 3. Worked Example
Survey of 20 retailers for three features. Counts of respondents per category:

| Feature | Must-be | One-dim | Attractive | Indifferent | Other |
|---|---|---|---|---|---|
| Accurate delivery time | 12 | 5 | 1 | 2 | 0 |
| Order tracking | 4 | 11 | 3 | 2 | 0 |
| Repeat last order | 2 | 5 | 11 | 2 | 0 |

Mode: delivery time = Must-be (12 of 20 = 60 percent); tracking = One-dimensional (55 percent); repeat order = Attractive (55 percent). Checks: row totals are 20 each. Interpretation: invest enough in delivery-time accuracy to avoid dissatisfaction; improve tracking in proportion to value; repeat order delights, which suits a launch headline. Caveat: delighters fade, so measure again in 12 months. Combine with RICE: repeat order also has the highest score (3,200), a convergent signal.

## 4. Pitfalls
- **Surveying the wrong segment.** Needs differ between retailers and distributors.
- **Small samples.** Patterns are unstable; collect enough.
- **Treating categories as permanent.** They shift as markets evolve.
- **Using Kano alone.** It ignores cost; combine with effort.
- **Leading questions.** Use the standard paired format.

## 5. Try It
Classify the response pair: functional "like", dysfunctional "dislike".

<details><summary>Answer</summary>

One-dimensional (performance).
</details>

## 6. Recall
Q: What are the three main Kano categories?
A: Must-be, one-dimensional (performance) and attractive (delighters).

Q: What two questions does a Kano survey ask per feature?
A: A functional question (if it has the feature) and a dysfunctional one (if it lacks it).

Q: How do delighters change over time?
A: They become performance features and eventually basic expectations.

Q: What does Kano not capture?
A: The cost of building the feature.

@@ 3 | TOPIC | Value versus Effort, ICE and Choosing a Framework | Quick triage, a lightweight score, and combining methods | SHOULD
# Value versus Effort, ICE and Choosing a Framework

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
When choosing between jobs around the house you do the quick, useful ones first (replace a bulb), plan the big useful ones (repaint), and skip big pointless ones. A two-by-two grid of value and effort gives the same quick sort for a backlog.

## 2. How It Works
**Value versus effort matrix:** plot items; quadrants: **Quick wins** (high value, low effort), **Big bets** (high value, high effort), **Fill-ins** (low value, low effort), **Time sinks** (low value, high effort: avoid).

**ICE score:** Impact, Confidence, Ease, each 1 to 10:

$$\text{ICE} = \text{Impact} \times \text{Confidence} \times \text{Ease}$$

(Some teams average rather than multiply.) It is faster than RICE (no reach) and suits experiments and growth ideas.

**Choosing a framework:**

| Situation | Use |
|---|---|
| Fixed release, scope negotiation | MoSCoW |
| Many ideas, data on reach | RICE |
| Deadlines and dependencies, different sizes | WSJF |
| Feature design for satisfaction | Kano |
| Quick triage in a workshop | Value versus effort |
| Fast experiment backlog | ICE |

**Combining:** (1) strategy filter, (2) Kano or MoSCoW to find must-haves, (3) RICE or WSJF to order, (4) capacity and dependency check, (5) sanity check with the team. **Document**: scores, assumptions and the final decision with reasons.

**Calibrate:** after launch compare actual with predicted impact; adjust future scoring.

```mermaid
quadrantChart
    title ShopSetu value versus effort
    x-axis Low effort --> High effort
    y-axis Low value --> High value
    quadrant-1 Big bets
    quadrant-2 Quick wins
    quadrant-3 Fill-ins
    quadrant-4 Time sinks
    Repeat order: [0.15, 0.85]
    Order tracking: [0.25, 0.65]
    Mobile payments: [0.65, 0.8]
    Credit limit: [0.9, 0.7]
    Dark mode: [0.1, 0.2]
```

## 3. Worked Example
ICE for five experiments on the ShopSetu onboarding funnel (scores 1 to 10, computed by script):

| Idea | Impact | Confidence | Ease | ICE |
|---|---|---|---|---|
| Simplify registration to 3 fields | 7 | 8 | 8 | 448 |
| Add Bangla voice help | 6 | 4 | 3 | 72 |
| WhatsApp reminder to first-time users | 8 | 6 | 7 | 336 |
| Redesign home screen | 6 | 5 | 4 | 120 |
| Offer BDT 100 first-order voucher | 8 | 7 | 9 | 504 |

Ranking: voucher 504, simplify registration 448, WhatsApp reminder 336, redesign 120, voice help 72. The voucher costs money: if 4,000 first orders each get BDT 100, the cost is BDT 400,000; the team checks it against expected extra orders and uses a cap, which ICE does not do. Combined method: the strategy filter keeps all five (they serve activation); ICE orders them; capacity (two weeks) fits the top three; a note records that the voucher needs a budget check and that voice help is dropped for now.

## 4. Pitfalls
- **Overlaying numbers on a bad idea.** Scores do not fix weak problem understanding.
- **Using a different framework for each argument.** Pick a method per decision type and keep it.
- **Comparing scores across teams.** They are only meaningful within one calibrated group.
- **Ignoring cost beyond effort.** Money, risk and dependencies matter.
- **Not recording the decision.** Later debates repeat.

## 5. Try It
Compute ICE for Impact 6, Confidence 5, Ease 8 and classify its quadrant if value is "medium" and effort "low".

<details><summary>Answer</summary>

ICE = 6 x 5 x 8 = 240. Medium value and low effort is between quick win and fill-in; treat it as a quick win if its confidence can be raised cheaply.
</details>

## 6. Recall
Q: What do the quadrants of value versus effort represent?
A: Quick wins, big bets, fill-ins and time sinks.

Q: How is ICE computed?
A: Impact times Confidence times Ease, each scored 1 to 10.

Q: Which framework suits scope negotiation for a fixed release?
A: MoSCoW.

Q: Why calibrate scores after launch?
A: To compare predictions with actual results and improve future estimates.
