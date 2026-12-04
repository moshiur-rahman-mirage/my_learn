@@ 1 | MODULE | Phase 7 - Capstone: Padma Pharma Order-to-Cash Redesign | Running the whole BA lifecycle on one project | MUST
# Phase 7: Capstone: Padma Pharma Order-to-Cash Redesign

This capstone assembles the previous phases into a single engagement. You are the BA for Padma Pharma Distribution. The sponsor is the CEO; the process owner is the Head of Depot Operations; Finance owns credit and collections. You will frame the problem, model as-is and to-be, write requirements, run fit-gap, specify one critical function, and prepare UAT and a benefits review. Each topic is a deliverable you could hand to a real client.

```mermaid
flowchart LR
    A["Frame and model"] --> B["Requirements, fit-gap, specification"]
    B --> C["UAT pack and benefits review"]
```

**Prerequisites:** Phases 1 to 6.

@@ 2 | MODULE | Deliverable packs | Three packs that close the engagement | MUST
# Deliverable packs

**Shared analogy: the final portfolio of an architect.** A student's portfolio shows the brief, the sketches, the final drawings and the finished building photographed. Your BA portfolio shows the problem, the models, the specification, the tests and the measured result.

@@ 3 | TOPIC | Capstone Pack 1: Problem Framing and To-Be Process | Problem statement, scope, as-is metrics, redesign choices and the to-be model | MUST
# Capstone Pack 1: Problem Framing and To-Be Process

**Level: Advanced | Priority: MUST**

## 1. In Simple Words
Pack 1 answers three questions in order: what is wrong and how bad is it, what boundary are we working within, and what will the new process look like. Like a doctor's report: diagnosis, treatment plan, expected recovery.

## 2. How It Works
**Contents of Pack 1:**
1. **Problem statement** with baseline (Phase 1): 900 orders a day, 3.2 days order to delivery, 6 percent invoice errors, DSO 62.
2. **Stakeholder register and RACI**.
3. **Scope** (context diagram, in/out list).
4. **As-is BPMN with metrics** (Phase 2 and 3): 7 steps, 5 hand-offs, 5.7 percent efficiency.
5. **Root causes** (Pareto): wrong price 38 percent, wrong quantity 24 percent, bonus not applied 18 percent.
6. **Redesign principles applied** (ESIA).
7. **To-be BPMN** with exception handling and decision table for credit.
8. **Simulation or capacity estimate** and pilot plan.
9. **Business case** and KPI targets.

**Quality gate before moving on:** each as-is pain point maps to a to-be design feature; each to-be feature maps to a business goal; sponsor signs the scope and targets.

**Traceability fragment:**

| Pain point | Root cause | To-be feature | KPI |
|---|---|---|---|
| Wrong price | Excel price list | Single governed price list | Invoice error rate |
| Re-keying | Paper then system | Capture once (app or screen) | Entry time |
| Slow credit | Phone call | Automatic check, exception desk | Order-to-delivery |
| Slow cash | Late reminders | Reminders at day 25 and 31 | DSO |

```mermaid
flowchart LR
    S(("Order from app, rep or call")) --> E["Capture order once"]
    E --> C{"Automatic credit and stock check"}
    C -- "Pass" --> P["Pick and pack"]
    C -- "Fail" --> X["Exception desk decides"]
    X --> P
    P --> D["Deliver and e-sign"]
    D --> I["Invoice at dispatch"]
    I --> R["Reminders then collection"]
    R --> F(("Cash received"))
```

## 3. Worked Example
Key numbers for Pack 1, recomputed:

- **Error cost:** 6 percent x 900 x 300 = 16,200 invoices; x BDT 1,200 = BDT 19.44 million per year. Target 2 percent: 5,400 invoices, BDT 6.48 million. Saving BDT 12.96 million.
- **WIP:** 900 x 3.2 = 2,880 orders now; 900 x 1.5 = 1,350 at target.
- **Staffing:** keyed orders reduce from 900 to 540 (40 percent via app) giving 7 clerks instead of 9 (Phase 3 calculation).
- **Cash release:** DSO from 62 to 45 on BDT 12 million daily credit sales releases 17 x 12 = BDT 204 million.
- **Investment:** BDT 30 million. Payback on savings alone: 30 / 12.96 = 2.3 years.

Pack 1 decisions: choose app plus order desk screen (WhatsApp deferred), pilot in Dhaka depot for 8 weeks, Wave 1 depots after. Sign-off: CEO accepts scope and KPIs.

## 4. Pitfalls
- **Skipping the link from pain points to features.** Without it, features multiply and benefits are unprovable.
- **Optimistic baselines.** Measure; do not guess.
- **Promising the full benefit on day one.** Show a ramp-up.
- **Hiding staffing effects.** Include them in the change plan.
- **Scope without exclusions.** Keep the Won't list.

## 5. Try It
Pick one pain point and build a row: root cause, feature, KPI, measure and owner.

<details><summary>Answer</summary>

Example: long delivery wait; batching trucks; route planning and dispatch waves; order-to-delivery days; measured from system timestamps; owner Head of Depot Operations.
</details>

## 6. Recall
Q: What links pain points to the design?
A: A traceability table from pain point to root cause, to-be feature and KPI.

Q: What is the payback formula?
A: Investment divided by annual net benefit.

Q: What must the sponsor sign at the end of Pack 1?
A: The scope and the KPI targets.

Q: Why pilot before the wave rollout?
A: To validate assumptions with real data and adjust.

@@ 3 | TOPIC | Capstone Pack 2: Requirements, Fit-Gap and Specification | The requirement set, traceability matrix, fit-gap decision and one specification | MUST
# Capstone Pack 2: Requirements, Fit-Gap and Specification

**Level: Advanced | Priority: MUST**

## 1. In Simple Words
Pack 2 turns the picture of the new process into a build-ready kit: a numbered list of needs, a check against the product, and a precise description of the trickiest function. It is the document the developers and the vendor will actually live by.

## 2. How It Works
**Contents of Pack 2:**
1. **Requirements catalogue** with IDs, types, priority (MoSCoW), source, status, acceptance criteria link.
2. **Non-functional requirements** (performance, availability, security, localisation).
3. **Fit-gap table** with class, evidence, effort and decision.
4. **Traceability matrix** (goal to requirement to design to test).
5. **Functional specification** for the highest-risk item (FEFO allocation, FS-009).
6. **Interface specifications** (field app, bank collections).
7. **Open issues and assumptions** log.
8. **Change control** log.

**Checks before sign-off:** every Must has acceptance criteria; every gap has an owner and effort; every requirement traces to a goal; NFRs are measurable; open issues are dated.

**Coverage calculation:** the traceability matrix reveals orphans (requirements without tests, tests without requirements).

$$\text{Test coverage} = \frac{\text{requirements with at least one test}}{\text{total requirements}} \times 100$$

```mermaid
flowchart TB
    GOAL["Goal: DSO 45 days"] --> R5["R5: reminders at day 25 and 31"]
    GOAL --> R2["R2: automatic credit check"]
    R5 --> D5["Dunning configuration"]
    R2 --> FS7["FS-007"]
    D5 --> T5["TC-31 to TC-33"]
    FS7 --> T2["TC-1 to TC-5"]
```

## 3. Worked Example
Excerpt of the requirement catalogue and traceability for 10 requirements:

| ID | Requirement | Priority | Fit-gap class | Tests |
|---|---|---|---|---|
| R1 | Single order screen | Must | Configure | 4 |
| R2 | Automatic credit check | Must | Extension | 5 |
| R3 | FEFO allocation by batch with min shelf life | Must | Extension | 6 |
| R4 | Invoice at dispatch | Must | Configure | 3 |
| R5 | Reminders at day 25 and 31 | Should | Configure | 3 |
| R6 | Bonus calculation | Should | Extension | 4 |
| R7 | Repeat last order | Should | Standard | 2 |
| R8 | Driver e-signature | Could | Third-party | 0 |
| R9 | Hold release by finance only | Must | Configure | 2 |
| R10 | Order audit trail | Must | Standard | 0 |

Coverage: requirements with at least one test = R1 to R7 and R9 = 8 of 10 = 80 percent. R8 (Could) is deferred; R10 (Must) has no test yet: an orphan that must be fixed before UAT. Must requirements: R1, R2, R3, R4, R9, R10 (6); tested: 5 of 6 = 83 percent. Effort by class (days, assumed): extensions R2 (12), R3 (25), R6 (12) = 49. Third-party R8 deferred.

FS-009 (extract): "When an order line is confirmed, the system shall allocate from batches with remaining shelf life of at least the customer's minimum, earliest expiry first. If total eligible stock is less than the requested quantity, the system shall allocate the available quantity, flag the shortfall and notify the order clerk." Test examples are those of the FEFO acceptance criteria.

## 4. Pitfalls
- **Catalogue with no priority.** Everything looks equal; set MoSCoW.
- **Untested Must requirements.** Coverage must be 100 percent for Musts before UAT.
- **Specification and requirement drift.** Keep IDs linked; update both.
- **No assumptions log.** Hidden assumptions break later; list them.
- **Skipping interface specs.** Integration defects appear late.

## 5. Try It
Add a test to cover R10 (order audit trail) and update the coverage numbers.

<details><summary>Answer</summary>

Test: change a price on a confirmed order and verify the audit log shows user, time, old and new value. With 1 test, coverage becomes 9 of 10 = 90 percent; Must coverage 6 of 6 = 100 percent.
</details>

## 6. Recall
Q: What does a traceability matrix reveal?
A: Requirements without tests, tests without requirements, and impact of changes.

Q: What must every Must requirement have before UAT?
A: Acceptance criteria and at least one passing test.

Q: What is an orphan requirement?
A: One with no link to a goal or to tests.

Q: Why keep an assumptions log?
A: Hidden assumptions can invalidate the design if they prove false.

@@ 3 | TOPIC | Capstone Pack 3: UAT, Go-Live Acceptance and Benefits Review | The acceptance pack, sign-off and the 90-day benefits check | MUST
# Capstone Pack 3: UAT, Go-Live Acceptance and Benefits Review

**Level: Advanced | Priority: MUST**

## 1. In Simple Words
Pack 3 answers "did we build the right thing, and did it help?". It has two halves: the acceptance record (users agree the system works) and the benefits review (three months later, did the numbers move?).

## 2. How It Works
**Contents of Pack 3:**
1. **UAT plan**: scope, roles, entry and exit criteria, schedule, environment and data.
2. **Scenario catalogue** derived from the to-be BPMN: normal, exception and period-end scenarios.
3. **Results and defect log** with triage decisions.
4. **Acceptance sign-off** with known issues.
5. **Go-live readiness** link to the ERP plan: training done, cutover rehearsed, support ready.
6. **Hypercare monitoring**: defects, KPIs, user feedback.
7. **Benefits review at 30, 60 and 90 days**: KPI vs baseline vs target.
8. **Lessons learned** and improvement backlog.

**Scenario categories:**

| Category | Examples |
|---|---|
| Happy path | App order to delivery to payment |
| Exception | Over limit, out of stock, partial delivery, return of expired goods |
| Control | Hold release only by finance, price change audit |
| Month-end | Ageing report, accruals, DSO calculation |
| Integration | Mobile-banking payment import, field app sync |

**Benefits review method:** measure with the same method as the baseline; compare pilot and non-pilot depots; separate seasonal effects.

$$\text{Improvement} = \frac{\text{baseline} - \text{current}}{\text{baseline}} \times 100$$

for metrics that should fall (error rate, days).

```mermaid
timeline
    title Acceptance and benefits timeline
    UAT : Round 1 : Fix : Round 2 : Sign-off
    Go-live : Cutover weekend : Hypercare begins
    Day 30 : First KPI check
    Day 60 : Second KPI check
    Day 90 : Benefits review to sponsor
```

## 3. Worked Example
Ninety-day review for the Dhaka pilot depot:

| KPI | Baseline | Target | Day 90 | Improvement | Realisation |
|---|---|---|---|---|---|
| Order-to-delivery (days) | 3.2 | 1.5 | 1.7 | (3.2 - 1.7) / 3.2 = 46.9 percent | 1.5 / 1.7 = 88 percent |
| Invoice error rate | 6 percent | 2 percent | 2.4 percent | 60 percent | 3.6 / 4 = 90 percent |
| DSO (days) | 62 | 45 | 52 | 16.1 percent | 10 / 17 = 59 percent |
| Manual keying share | 100 percent | 60 percent | 55 percent | 45 percent | 100 percent (exceeds) |

Reading: delivery time and error rate are close to target; DSO lags because customers' payment habits change slowly and dunning at day 25 started only in month 2. Recommendation: proceed with Wave 1; add a customer communication campaign about payment terms; review DSO again at day 180. Lessons: shadowing found the "usual order" case; FEFO was the riskiest function and benefited from early specification; the training for exception desk staff was started late and should begin 8 weeks before go-live in the next wave.

## 4. Pitfalls
- **Treating sign-off as the end.** Benefits are proved afterwards.
- **Comparing with a different measurement method.** Use the baseline method.
- **Ignoring seasonality.** Compare with the same period or a control group.
- **No lessons-learned record.** The next wave repeats mistakes.
- **Claiming the whole improvement for the project.** Account for other changes.

## 5. Try It
Compute the improvement in invoice error rate from 6 percent to 2.4 percent.

<details><summary>Answer</summary>

(6 - 2.4) / 6 = 60 percent improvement.
</details>

## 6. Recall
Q: What are the two halves of Pack 3?
A: The acceptance record (UAT and sign-off) and the benefits review after go-live.

Q: Why compare pilot with a control depot?
A: To separate the effect of the change from seasonal or external factors.

Q: When are benefits first reviewed?
A: At 30, 60 and 90 days after go-live.

Q: What should lessons learned feed?
A: The next rollout wave and the improvement backlog.
