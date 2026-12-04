@@ 1 | MODULE | Phase 4 - ERP Implementation Methodology | How ERP projects are organised, tested, cut over and supported | MUST
# Phase 4: ERP Implementation Methodology

Most ERP failures are not technical. They come from unclear scope, weak governance, uncontrolled customisation, poor testing and people who were never trained. This phase covers the project machinery: choosing an approach, governing it, controlling fit-gap and customisation, testing, cutover and change management.

```mermaid
flowchart LR
    A["Approach"] --> B["Governance"]
    B --> C["Fit-gap and design"]
    C --> D["Build and test"]
    D --> E["Cutover and go-live"]
    E --> F["Hypercare and support"]
```

**Prerequisites:** Phases 1 to 3.

@@ 2 | MODULE | Approach and governance | Choosing a method and organising the team | MUST
# Approach and governance

**Shared analogy: building a hospital.** You need a blueprint, a builder, an inspector, a budget, and a plan for opening day. Opening without training the nurses is a disaster even if the building is perfect.

Topics: methodology choice and governance and roles.

@@ 3 | TOPIC | Implementation Methodologies | Waterfall, agile, hybrid and vendor-specific approaches | MUST
# Implementation Methodologies

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Building a bridge uses a full blueprint first (waterfall). Building an app grows through short experiments (agile). An ERP is like building a bridge while the city keeps driving over it, so most real projects mix both.

## 2. How It Works
| Approach | Idea | Strength | Weakness |
|---|---|---|---|
| Waterfall | Phases in order: plan, design, build, test, deploy | Clear milestones, contracts, audit | Late discovery of misfit |
| Agile | Short sprints with working increments | Early feedback | Hard to manage fixed-price and cross-module dependencies |
| Hybrid | Fixed overall phases; agile for build and configure | Balance | Needs discipline |
| Vendor methods | SAP Activate, Oracle's methods, Microsoft success by design, Odoo implementation guides (verify current names and phases) | Templates, accelerators | Vendor view may omit your context |

**Typical phases** (generic):
1. **Discover/Prepare**: scope, team, governance, as-is.
2. **Explore/Design**: to-be processes, fit-gap, solution blueprint.
3. **Realise/Build**: configuration, extensions, integration, migration.
4. **Test**: unit, integration, UAT, performance.
5. **Deploy**: cutover, go-live.
6. **Run**: hypercare, support, optimisation.

**Rollout strategies:**

| Strategy | Description | Risk |
|---|---|---|
| Big bang | All entities and modules at once | High risk, one disruption |
| Phased by module | Finance first, then supply chain | Interfaces to legacy needed |
| Phased by entity or site | Pilot site, then others | Longer, template reuse |
| Parallel run | Old and new in parallel for a period | Double work, safer |

A **template-and-rollout** approach builds a global template once and deploys it to entities with local variations.

```mermaid
gantt
    title Meghna ERP outline (months)
    dateFormat  YYYY-MM-DD
    section Preparation
    Discover and scope     :a1, 2027-01-01, 45d
    section Design
    To-be and fit-gap      :a2, after a1, 60d
    section Build
    Configure and extend   :a3, after a2, 120d
    section Test
    Integration and UAT    :a4, after a3, 60d
    section Deploy
    Cutover and go-live    :a5, after a4, 20d
```

## 3. Worked Example
Meghna Foods picks a **hybrid, phased rollout**:

- Wave 1 (Month 0 to 9): Finance, Sales, Inventory for Manufacturing Ltd and Distribution Ltd.
- Wave 2 (Month 9 to 14): Manufacturing and quality, plus Exports Ltd with multi-currency.
- Wave 3 (Month 14 to 18): HR and payroll.

Reason: finance and stock are the foundation; production needs correct item and BOM data that Wave 1 will clean; payroll is isolated and can wait. Design is done in waves up front (waterfall), configuration uses two-week sprints with demo to key users. Risk: legacy and new systems co-exist for a while, so interfaces for intercompany and consolidation are built twice. The steering committee accepts this cost as the price of lower risk.

## 4. Pitfalls
- **Big bang because it looks cheaper.** One failure stops all operations; consider phasing.
- **Pure agile without fixed scope boundaries.** Budget overruns; agree a scope envelope and a change control board.
- **Copying the vendor's plan without adaptation.** Add your constraints and calendar (festivals, fiscal year-end, import seasons).
- **Underestimating testing and data time.** These are the most common overruns; reserve at least a third of the schedule.
- **No pilot.** Learn on a small site first.

## 5. Try It
1. Choose a rollout strategy for a company with a single site and 40 users. Justify.
2. List the phases of your last project and map them to the generic phases.

<details><summary>Answer</summary>

1. Big bang can be acceptable with one site and a short window, preceded by a full dress rehearsal. Alternatively phased by module if finance can go first.
2. Compare with the six generic phases.
</details>

## 6. Recall
Q: Name the main ERP rollout strategies.
A: Big bang, phased by module, phased by entity or site, and parallel run.

Q: What is a hybrid methodology?
A: A fixed overall phase structure with agile sprints inside the build phase.

Q: Why is a pilot valuable?
A: It exposes design and data problems at small scale before the main rollout.

Q: Which activities usually cause overruns?
A: Data migration and testing.

@@ 3 | TOPIC | Project Governance, Roles and the Steering Structure | Who decides, who delivers and how to control scope, risk and change | MUST
# Project Governance, Roles and the Steering Structure

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A ship needs an owner who chooses the destination (steering committee), a captain who runs the day (project manager), navigators who know their waters (process owners), and a rule for changing course (change control). Without them, every crew member steers.

## 2. How It Works
**Governance layers:**

| Level | Who | Decides |
|---|---|---|
| Steering committee | CEO or CFO as sponsor, department heads, vendor executive | Budget, scope baseline, major risks, go-live |
| Project management office | Project manager, PMO analyst | Plan, status, risks, issues, dependencies |
| Workstream leads | Finance, supply chain, technical, data, change | Design and delivery per area |
| Process owners | Business managers | Business decisions on process and policy |
| Key users | Staff from business | Requirements, test, training of others |
| Solution architect | You | Overall design coherence, standards, decisions log |

**Artifacts that keep it controlled:**
- **RAID log**: risks, assumptions, issues, dependencies.
- **Decision log** with owner, date, rationale (architecture decisions go here as ADRs).
- **Change control**: request, impact on scope/time/cost, board decision, baseline update.
- **RACI** across workstreams.
- **Status reports**: scope, schedule, cost, quality, risk, with traffic lights tied to measurable thresholds.

**Risk scoring** uses:

$$\text{Risk score} = \text{Likelihood} \times \text{Impact}$$

with 1 to 5 scales, giving a score from 1 to 25. Anything at or above an agreed threshold (e.g. 15) goes to the steering committee.

**Vendor management.** Define deliverables, acceptance criteria, payment milestones tied to accepted outputs (not elapsed time), and an exit clause. Include named key personnel in the contract.

```mermaid
flowchart TB
    SC["Steering committee"] --> PM["Project manager and PMO"]
    PM --> WS1["Finance workstream"]
    PM --> WS2["Supply chain workstream"]
    PM --> WS3["Technical and data workstream"]
    PM --> WS4["Change and training workstream"]
    ARCH["Solution architect"] --- PM
```

## 3. Worked Example
Risk register excerpt for Meghna Foods:

| ID | Risk | L | I | Score | Response |
|---|---|---|---|---|---|
| R1 | Item master has duplicates | 5 | 4 | 20 | Start cleansing now, assign data owner |
| R2 | Key users too busy | 4 | 4 | 16 | Backfill, 50 percent release written in plan |
| R3 | Bank integration delays | 3 | 3 | 9 | Early bank workshop |
| R4 | Tax rule change | 2 | 4 | 8 | Monitor, config tables |

R1 and R2 exceed the threshold of 15 and go to the steering committee. Change request CR-07 ("add WhatsApp order intake") is assessed: 40 days effort, delays Wave 1 by three weeks. The board rejects it for Wave 1 and logs it for Wave 2.

## 4. Pitfalls
- **Sponsor in name only.** The executive must remove blockers; schedule monthly steering.
- **Key users part-time with no relief.** The project starves; protect their time in writing.
- **Unwritten decisions.** Memories fade; log every design decision.
- **Payment by time, not outcome.** The vendor has no incentive to finish; pay on accepted milestones.
- **Status always green.** Define objective thresholds for amber and red.

## 5. Try It
Score a risk with likelihood 4 and impact 5. Under a threshold of 15, who sees it?

<details><summary>Answer</summary>

Score 20; it goes to the steering committee.
</details>

## 6. Recall
Q: What does a RAID log contain?
A: Risks, assumptions, issues and dependencies.

Q: What is the purpose of change control?
A: To assess and approve scope changes against time, cost and risk before they enter the baseline.

Q: Who owns business decisions on process design?
A: Process owners from the business, not the vendor or IT.

Q: How is a risk score computed?
A: Likelihood multiplied by impact.

@@ 2 | MODULE | Design control and quality | Fit-gap, customisation policy, testing and cutover | MUST
# Design control and quality

**Shared analogy: renovating a rented flat.** Moving a wall (customisation) needs the landlord's approval and may be undone at your cost; repainting (configuration) is fine. Test the plumbing before moving in, and plan moving day.

Topics here: fit-gap and customisation policy, testing strategy, cutover and go-live, change management and hypercare.

@@ 3 | TOPIC | Fit-Gap and Customisation Policy | Deciding configure, extend or change the process | MUST
# Fit-Gap and Customisation Policy

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Buying a ready-made suit and altering the sleeve length is cheap. Rebuilding the shoulders costs a fortune and may not survive washing. Fit-gap asks: does the ERP fit the process as is? If not, can a setting fix it, can a small extension fix it, or should the business change its habit?

## 2. How It Works
Every requirement gets a classification:

| Class | Meaning | Cost and risk |
|---|---|---|
| Standard | Works out of the box | Lowest |
| Configure | Settings, rules, fields | Low |
| Extend | Add-on module or low-code extension that does not touch the core | Medium |
| Customise | Change core logic | High, blocks upgrades |
| Process change | Business adapts to the system | Change management cost |
| Out of scope | Not doing | None |

**Decision rules** (a policy the steering committee signs):
1. Prefer standard. Ask "why do we do it this way?" three times.
2. Configure before extending; extend before customising.
3. Customisation needs business case: benefit, effort, upgrade cost, owner.
4. Every custom item has a spec, tests, documentation and a named maintainer.
5. Regulatory requirements are always honoured, whatever the cost.

**Scoring** a gap: value to business (1 to 5), frequency, regulatory flag, effort. A simple filter: accept if (value x frequency) is high and effort is low, challenge otherwise. For more depth see the Business Analysis plan.

**Cost over life:** a custom feature costs not only the build but every upgrade. As a rule of thumb, plan annual maintenance of 15 to 25 percent of build effort (a planning heuristic, not a measured constant).

```mermaid
flowchart TD
    G["Gap identified"] --> Q1{"Standard feature or setting?"}
    Q1 -- "Yes" --> CF["Configure"]
    Q1 -- "No" --> Q2{"Regulatory or high value?"}
    Q2 -- "No" --> PC["Change the process"]
    Q2 -- "Yes" --> Q3{"Extension possible?"}
    Q3 -- "Yes" --> EX["Extend without touching core"]
    Q3 -- "No" --> CU["Customise with approval"]
```

## 3. Worked Example
Fit-gap sample for Meghna Foods:

| Req | Description | Class | Decision |
|---|---|---|---|
| F01 | Sales order by customer segment price | Standard | Price lists |
| F02 | Discount approval above 5 percent | Configure | Approval rule |
| F03 | Mushak VAT form output | Extend (regulatory) | Local module |
| F04 | Orders taken on WhatsApp | Process change | Field app only |
| F05 | Custom pallet label with shelf-life colour | Extend | Report template |
| F06 | Change inventory valuation logic | Customise | Rejected |

Result: of 6 items: 1 standard, 1 configure, 2 extend, 1 process change, 1 rejected. F03 is estimated at 15 days; future maintenance at 20 percent, i.e. 3 days per year.

## 4. Pitfalls
- **"The old system did it" as justification.** Challenge the reason, not just the feature.
- **Customising reports and workflows in the core code.** Prefer extension points.
- **No owner for custom code.** It rots; assign maintainers.
- **Ignoring upgrade tests.** Reserve effort for regression after every upgrade.
- **Gold-plating at design workshops.** Time-box and prioritise.

## 5. Try It
Classify: "print Bangla invoice text", "approval of purchase orders above BDT 1 million", "new costing method".

<details><summary>Answer</summary>

Bangla text: configure or extend (language and report template); PO approval: configure; new costing method: customise or reject unless regulatory.
</details>

## 6. Recall
Q: What is the preferred order of resolving a gap?
A: Standard, configure, extend, customise; or change the process.

Q: Why is customising the core costly over time?
A: Every upgrade must re-test and re-merge the custom changes.

Q: Who must approve customisations?
A: The steering committee or change board, with a business case.

Q: Which requirements ignore cost rules?
A: Regulatory requirements that must be met.

@@ 3 | TOPIC | Testing Strategy and Quality Gates | Unit, integration, performance and user acceptance testing for ERP | MUST
# Testing Strategy and Quality Gates

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Before an airline carries passengers, it tests the engine alone, the plane with all systems, a full-load flight, and finally with a test crew. ERP testing has the same ladder, from small parts to the whole business day.

## 2. How It Works
| Test level | Scope | Who | Data |
|---|---|---|---|
| Unit | One configuration or extension | Consultant, developer | Small sets |
| Integration (SIT) | End-to-end cycle across modules and interfaces | Test team plus key users | Realistic master data |
| Performance | Peak load, batch runs, reports | Technical team | Volume-scaled |
| Security | Roles, SoD, penetration | Security | Test accounts |
| Data migration test | Load, reconcile | Data team | Production-like |
| UAT | Real business scenarios | Business users | Migrated data |
| Regression | Re-run after change | Automated | Stable set |

**Test design:** derive scenarios from the L2 process models (one test per path, including exceptions); each has steps, expected result, data prerequisites and pass criteria. Use traceability: requirement to scenario to defect.

**Quality gates** before moving on: e.g. 100 percent of critical scenarios executed, no open critical or high defects, migration reconciliation signed off, performance targets met.

**Defect management:** severity (critical, high, medium, low), priority, owner, status. A triage meeting daily during SIT and UAT.

**Automation** pays off for regression of stable flows (order to cash), using API tests or UI tools; do not automate unstable screens.

$$\text{Defect density} = \frac{\text{defects found}}{\text{scenarios executed}}$$

Track it per module to see where to look harder.

```mermaid
flowchart LR
    U["Unit"] --> S["Integration SIT"]
    S --> P["Performance and security"]
    P --> M["Migration test"]
    M --> UAT["UAT"]
    UAT --> GO["Go-live decision"]
```

## 3. Worked Example
SIT results for Meghna Wave 1 (week 3):

| Module | Scenarios | Executed | Passed | Defects open (critical/high) |
|---|---|---|---|---|
| Sales | 40 | 40 | 36 | 0 / 2 |
| Inventory | 35 | 30 | 25 | 1 / 3 |
| Finance | 50 | 45 | 43 | 0 / 1 |

Executed 115 of 125 = 92 percent; passed 104 of 115 = 90.4 percent. The gate requires 100 percent execution and zero critical or high defects; the project is not ready. Inventory shows the highest defect pressure: 4 of 30 executed scenarios have open serious defects. The team adds a week for fixes and reruns inventory regression.

## 4. Pitfalls
- **Testing with clean fake data.** Real data exposes real problems; migrate a production-like set.
- **UAT as training.** Users should test, trained beforehand; do not discover the system during UAT.
- **No exception scenarios.** Returns and cancellations hide bugs.
- **Passing a gate under pressure.** Define gates in advance and have the steering committee own exceptions.
- **No performance test.** The first month-end becomes the load test; simulate it.

## 5. Try It
Design three UAT scenarios for goods receipt with partial delivery.

<details><summary>Answer</summary>

1) Full receipt; 2) partial receipt then second receipt closes PO; 3) over-delivery beyond tolerance blocked. Each with expected stock and ledger result.
</details>

## 6. Recall
Q: What is SIT?
A: System integration testing: end-to-end processes across modules and interfaces.

Q: Where do test scenarios come from?
A: From the to-be process models, including exception paths.

Q: What is a quality gate?
A: A pre-agreed condition that must be met before moving to the next phase.

Q: Why test performance before go-live?
A: To avoid discovering capacity limits during real month-end processing.

@@ 3 | TOPIC | Cutover and Go-Live Planning | The runbook, dress rehearsals and the go or no-go decision | MUST
# Cutover and Go-Live Planning

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Moving a restaurant to a new building overnight requires a minute-by-minute checklist: who packs the knives, who turns off the gas, when the cooks arrive. Cutover is the same with data and systems.

## 2. How It Works
**Cutover plan (runbook)** lists every task with owner, start time, duration, dependency and rollback point. Typical content:

1. Freeze legacy transactions at a defined time.
2. Extract final data; load master data and open items.
3. Reconcile (balances, stock counts, open orders).
4. Configure live settings (users, interfaces, bank connections).
5. Smoke test with key users.
6. Go or no-go decision.
7. Open the system; communicate.

**Dress rehearsals.** At least two full rehearsals with timings. The second must run within the planned window. Capture lessons, then adjust the runbook.

**Go/no-go criteria:** test gates passed, data reconciled, users trained, support ready, backup and rollback tested, steering approval.

**Rollback plan** defines the point of no return and the steps to revert.

**Timing:** choose a window with low activity, away from fiscal year-end and festival peaks (for example Eid holidays; plan around local calendar). Stock counts are done just before freeze, and opening balances in the ERP are the counted values.

**Legacy retention:** keep a read-only archive for audit and tax periods (verify retention requirements with the tax adviser).

```mermaid
sequenceDiagram
    participant L as Legacy system
    participant D as Data team
    participant E as New ERP
    participant U as Key users
    L->>D: Freeze and final extract
    D->>E: Load masters and open items
    E->>D: Reconciliation report
    D->>U: Request sign-off
    U->>E: Smoke tests
    E-->>U: Go-live approved
```

## 3. Worked Example
Cutover plan for Meghna Wave 1, weekend of 3 days:

| Time | Task | Owner | Duration |
|---|---|---|---|
| Fri 18:00 | Freeze sales and purchase in legacy | Operations lead | 1 h |
| Fri 19:00 | Physical stock count | Warehouse | 8 h |
| Sat 04:00 | Final extract | Data team | 3 h |
| Sat 08:00 | Load items, partners, open orders | Data team | 6 h |
| Sat 18:00 | Trial balance check | Finance | 3 h |
| Sun 10:00 | Smoke test | Key users | 4 h |
| Sun 16:00 | Go/no-go | Steering | 1 h |

Total elapsed is about 46 hours, within the 60-hour window. Rehearsal 2 completed in 50 hours, leaving a safety margin of 10 hours. Reconciliation criteria: GL trial balance difference below BDT 1 and stock value difference below 0.1 percent.

## 4. Pitfalls
- **No rehearsal.** Surprises arrive on the live night; run at least two.
- **Cutover owned only by IT.** Business tasks (counts, sign-off) need business owners.
- **No rollback decision point.** Panic leads to bad choices; define the criteria and the time.
- **Go-live on a Monday morning.** Weekend cutover leaves a day for fixes.
- **Undocumented manual steps.** Put everything in the runbook.

## 5. Try It
Add a rollback checkpoint to the runbook above and say what must be true to pass it.

<details><summary>Answer</summary>

Checkpoint Sat 18:00 after trial balance check: continue only if trial balance and stock value match legacy within thresholds; otherwise restore legacy and reopen by Sunday evening.
</details>

## 6. Recall
Q: What is a cutover runbook?
A: A time-ordered checklist of every task, owner, duration and rollback point for moving to the new system.

Q: Why run dress rehearsals?
A: To measure actual timings and uncover problems before the real event.

Q: What is the point of no return?
A: The moment after which rolling back is no longer practical.

Q: Which data should be counted before cutover?
A: Physical stock, to form accurate opening balances.

@@ 3 | TOPIC | Change Management, Training and Hypercare | Preparing people, then supporting them after go-live | MUST
# Change Management, Training and Hypercare

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A new road is useless if drivers keep taking the old, familiar one. The best ERP fails when people keep their spreadsheets. Change management is the signs, lessons and traffic officers that move people to the new road.

## 2. How It Works
**Stakeholder analysis** lists groups affected, how they are affected, their influence, and their likely attitude. Typical groups: finance, warehouse, sales, production, senior management.

**Change plan:**
- **Communication**: why, what changes, when, who to ask. Repeated through different channels.
- **Sponsorship**: visible executive support; no parallel spreadsheets after go-live.
- **Champions**: key users in each department who coach colleagues.
- **Training**: role-based, scenario-based, using the training environment with realistic data. Short sessions plus quick guides in Bangla and English where needed.
- **Readiness assessment**: survey and practical check before go-live.

**Resistance patterns:** fear of job loss, extra work in the short term, loss of status or shortcuts. Address with honest communication and "what is in it for me".

**Hypercare** is the stabilisation period after go-live (typically 4 to 8 weeks; verify against contract). It includes on-site floor support, a fast-track defect process, daily stand-up, a command centre, and key-user rounds. Exit criteria: ticket volumes decline, no critical defects, first month-end closed.

**Handover to support:** define support tiers (L1 service desk, L2 functional, L3 technical/vendor), SLAs, knowledge base and change process for the run state.

**Adoption KPIs:** percentage of orders created in the system, spreadsheet usage, ticket counts, training completion, user satisfaction.

```mermaid
journey
    title Warehouse clerk experience
    section Before go-live
      Hear about the project: 2: Clerk
      Attend training: 4: Clerk
    section Go-live week
      First scan with floor support: 3: Clerk
      Struggle with exceptions: 2: Clerk
    section After hypercare
      Fast daily routine: 5: Clerk
```

## 3. Worked Example
Training plan for Meghna Wave 1, 320 users:

| Role group | Users | Course length | Sessions of 20 |
|---|---|---|---|
| Sales and order desk | 60 | 1 day | 3 |
| Warehouse | 90 | 1 day | 5 |
| Finance | 40 | 2 days | 2 |
| Managers | 30 | Half day | 2 |
| Others and read-only | 100 | Quick guide | 0 |

Sessions: 12 for 220 trained users in classroom. Training completion target: 95 percent before go-live; access to production is granted only after a pass in the scenario exercise. Hypercare runs 6 weeks: daily stand-up first two weeks, then three times a week. Ticket forecast: 300 in week 1 falling to under 50 by week 6; if week 4 stays above 150, hypercare extends.

## 4. Pitfalls
- **Training too early.** Skills decay; train 2 to 4 weeks before go-live with refreshers.
- **Generic training.** People need their own scenarios, not screen tours.
- **Ending support abruptly.** Taper hypercare using exit criteria.
- **Letting shadow spreadsheets continue.** They mask adoption problems; remove access or authority.
- **No feedback loop.** Collect issues and fix the top five quickly to build trust.

## 5. Try It
Draft three exit criteria for hypercare.

<details><summary>Answer</summary>

Example: no open critical defects for 2 weeks; daily ticket volume below target; first month-end close completed on schedule.
</details>

## 6. Recall
Q: What is hypercare?
A: An intensive support period after go-live until the system and users are stable.

Q: Why use champions?
A: They coach peers locally and give fast feedback to the project.

Q: Which metric shows adoption?
A: Share of transactions created in the ERP rather than in side spreadsheets.

Q: When should training happen relative to go-live?
A: A few weeks before, with refreshers close to the date.
