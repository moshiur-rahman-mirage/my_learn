@@ 1 | MODULE | Phase 7 - Capstone: Meghna Foods Target Architecture | Putting every phase together into one architecture, one plan and one readiness review | MUST
# Phase 7: Capstone: Meghna Foods Target Architecture

You now have the pieces: enterprise structure, currencies, module integration, implementation method, data migration and integration patterns. The capstone assembles them into the document a solution architect actually delivers: a **target architecture** with recorded decisions, a **roadmap with a budget and risks**, and a **go-live readiness review**.

```mermaid
flowchart LR
    A["Target architecture and ADRs"] --> B["Roadmap, budget and risk"]
    B --> C["Readiness review"]
```

**Prerequisites:** Phases 1 to 6.

@@ 2 | MODULE | Deliverables | The three artefacts that close an architecture engagement | MUST
# Deliverables

**Shared analogy: the architect's drawing set for a house.** A house plan has a floor plan, wiring and plumbing drawings, a cost estimate and a handover inspection checklist. Together they let anyone build, pay for and accept the house without asking the architect each time.

@@ 3 | TOPIC | Target Architecture Document and Decision Records | Drawing the landscape and capturing why each choice was made | MUST
# Target Architecture Document and Decision Records

**Level: Advanced | Priority: MUST**

## 1. In Simple Words
Years from now someone asks "why did we put the price list in the ERP and not in the shop plugin?". If nobody wrote the reason, the team re-argues it. An architecture decision record (ADR) is a one-page note that keeps the argument and the answer.

## 2. How It Works
**Contents of a target architecture document:**
1. **Context and scope**: business drivers, entities, constraints.
2. **Business architecture**: L1/L2 process map, owners.
3. **Application landscape**: systems, their roles, which are kept, replaced, integrated.
4. **Data architecture**: master data ownership matrix, chart of accounts approach, currencies, migration approach.
5. **Integration architecture**: interface list, patterns, platform.
6. **Technology architecture**: hosting, environments, resilience (RPO and RTO), security.
7. **Transition architecture**: waves, coexistence, temporary interfaces.
8. **Non-functional requirements**: performance, availability, audit, retention.
9. **Risks and decisions**: ADR index.

**An ADR has:** title, status (proposed, accepted, superseded), context, options considered, decision, consequences. One page each, kept in the project repository.

**Views.** Keep a small set of diagrams: context diagram, landscape diagram, data flow, deployment diagram. Each has a purpose and an audience; avoid giant unreadable diagrams.

**Quality attributes** guide choices. A simple weighted scoring matrix makes trade-offs visible:

$$\text{Score}_{\text{option}} = \sum_i w_i \times s_i$$

with weights $w_i$ for each criterion and scores $s_i$ for the option.

```mermaid
flowchart TB
    subgraph Channels
        FS["Field-sales app"]
        ECO["E-commerce shop"]
    end
    subgraph Core
        ERP["ERP: finance, sales, stock, MRP, HR"]
    end
    subgraph Edge
        BANK["Banks"]
        TAX["Tax portal"]
        ATT["Attendance device"]
    end
    FS --> GW["API gateway and hub"]
    ECO --> GW
    GW --> ERP
    ERP --> GW
    GW --> BANK
    GW --> TAX
    ATT --> GW
    ERP --> DWH[("Reporting warehouse")]
```

## 3. Worked Example
ADR-004 for Meghna Foods:

- **Title:** Single ERP instance with three companies.
- **Status:** Accepted.
- **Context:** three entities, intercompany trade, shared product master, small IT team.
- **Options:** (A) three separate instances, (B) one instance, three companies, (C) one company with analytic split.
- **Scoring (weights 1 to 5, scores 1 to 5):**

| Criterion | Weight | A | B | C |
|---|---|---|---|---|
| Separate tax and ledgers | 5 | 5 | 5 | 1 |
| Easy consolidation | 4 | 2 | 4 | 5 |
| Operating effort | 3 | 1 | 4 | 5 |
| Shared master data | 3 | 1 | 5 | 5 |
| Risk isolation | 2 | 5 | 3 | 2 |

Scores: A = 25 + 8 + 3 + 3 + 10 = 49. B = 25 + 16 + 12 + 15 + 6 = 74. C = 5 + 20 + 15 + 15 + 4 = 59. Option B wins.
- **Decision:** B.
- **Consequences:** intercompany documents are real documents; user access must be company-aware; one upgrade window for all entities; failure of the instance affects all three.

## 4. Pitfalls
- **Documents nobody reads.** Keep them short with diagrams and keep a one-page summary.
- **Decisions without alternatives.** An ADR with a single option is a justification, not a decision.
- **Updating the code but not the architecture.** Review documents at each wave.
- **Technology-first design.** Start from processes and data.
- **Scores treated as truth.** Use them to discuss, then confirm with judgement.

## 5. Try It
Write a short ADR (five lines) on whether the field-sales app should call the ERP directly or via a gateway.

<details><summary>Answer</summary>

Decision: via gateway. Context: security, throttling and a stable contract are needed; the ERP should not be exposed. Consequence: one more component to run, but the app is shielded from ERP changes.
</details>

## 6. Recall
Q: What does an ADR record?
A: The context, options, decision and consequences of one architecture choice.

Q: Name three views to include in an architecture document.
A: Context diagram, application landscape and deployment diagram (also data flow).

Q: Why include a transition architecture?
A: It describes the temporary states and interfaces while waves roll out.

Q: How does a weighted scoring matrix work?
A: Multiply each criterion's weight by the option's score and sum.

@@ 3 | TOPIC | Roadmap, Budget and Risk Plan | Turning the architecture into waves, costs and mitigations | MUST
# Roadmap, Budget and Risk Plan

**Level: Advanced | Priority: MUST**

## 1. In Simple Words
A road trip needs a route (roadmap), a fuel budget and a list of what can go wrong (flat tyre, roadworks). The ERP roadmap links the architecture to calendar months, money and risks.

## 2. How It Works
**Roadmap structure:** waves with scope, entry and exit criteria, dependencies, and resource needs. Build in buffers for holidays, fiscal year-end and external dependencies (banks, tax portal approvals).

**Budget components:**
- Licences or subscriptions
- Hosting and environments
- Implementation partner and internal effort (backfill)
- Data migration and cleansing
- Integrations
- Training and change
- Contingency (commonly 10 to 20 percent; a planning heuristic)
- Annual run cost: support, hosting, licences, upgrades

**Estimation techniques:** bottom-up by workstream and role (days x rate), analogy with similar projects, and three-point estimate:

$$E = \frac{O + 4M + P}{6}$$

where $O$ is optimistic, $M$ most likely and $P$ pessimistic.

**Risk plan:** top ten risks with owner, trigger, mitigation and contingency; reviewed in steering. Dependencies between waves flagged.

**Benefits tracking:** define baseline and target for each business case benefit (close time, stock accuracy, order cycle) and the measurement owner.

```mermaid
gantt
    title Meghna ERP waves
    dateFormat  YYYY-MM-DD
    section Wave 1
    Finance, sales, inventory   :w1, 2027-01-01, 270d
    section Wave 2
    Manufacturing, exports      :w2, after w1, 150d
    section Wave 3
    HR and payroll              :w3, after w2, 120d
    section Benefits
    Close time and stock accuracy tracking :b1, after w1, 240d
```

## 3. Worked Example
Estimates in person-days with the three-point formula:

| Work package | O | M | P | E = (O + 4M + P)/6 |
|---|---|---|---|---|
| Finance design and config | 90 | 120 | 180 | (90 + 480 + 180)/6 = 125 |
| Inventory and sales | 80 | 110 | 170 | (80 + 440 + 170)/6 = 115 |
| Integrations (8) | 60 | 100 | 160 | (60 + 400 + 160)/6 = 103.3 |
| Data migration | 70 | 100 | 190 | (70 + 400 + 190)/6 = 110 |
| Testing and training | 80 | 110 | 160 | (80 + 440 + 160)/6 = 113.3 |

Total expected effort = 125 + 115 + 103.3 + 110 + 113.3 = 566.6 person-days. With a 15 percent contingency: 566.6 x 1.15 = 651.6, rounded to 652 days. At an assumed blended cost of BDT 25,000 per day, the Wave 1 labour budget is about BDT 16.3 million (652 x 25,000 = 16,300,000), before licences and hosting. The rate is an assumption for the exercise; use real quotes.

## 4. Pitfalls
- **Single-point estimates.** Use ranges; show uncertainty.
- **No contingency, or contingency hidden inside tasks.** State it and govern its release.
- **Forgetting internal effort.** Business staff time is a real cost.
- **Treating run costs as an afterthought.** Include them in the business case.
- **Benefits never measured.** Assign owners and review quarterly.

## 5. Try It
Compute the expected effort for O = 40, M = 60, P = 110 days.

<details><summary>Answer</summary>

E = (40 + 240 + 110)/6 = 65 days.
</details>

## 6. Recall
Q: State the three-point estimate formula.
A: E = (optimistic + 4 x most likely + pessimistic) / 6.

Q: Why track benefits after go-live?
A: To prove the project delivered the baseline-to-target improvements in the business case.

Q: What is contingency for?
A: To cover uncertainty in estimates; its use is governed by the steering committee.

Q: What belongs in the annual run cost?
A: Support, hosting, licences or subscription and upgrades.

@@ 3 | TOPIC | Go-Live Readiness Review and Architecture Governance | Final checklist and how the architecture lives after go-live | MUST
# Go-Live Readiness Review and Architecture Governance

**Level: Advanced | Priority: MUST**

## 1. In Simple Words
Before a pilot flies, they run through a checklist even when everyone feels confident. Readiness review does the same, and it is run by someone who does not own the schedule.

## 2. How It Works
**Readiness dimensions** with example criteria:

| Dimension | Example criterion |
|---|---|
| Process | All critical processes tested end to end; owners signed |
| System | No open critical or high defects; performance targets met |
| Data | Reconciliation signed; mock loads under error target |
| Integration | All interfaces tested with real partners; monitoring live |
| Security | SoD matrix reviewed; privileged access approved |
| People | Training completion at target; champions in place |
| Support | Service desk, tiers, SLAs, hypercare roster ready |
| Cutover | Two rehearsals passed; rollback tested |
| Business | Business continuity plan for downtime; steering sign-off |
| Compliance | Tax, statutory reports and audit trail verified |

**Scoring** each dimension red, amber or green with evidence. A go decision needs no red; amber items have owners and dates.

**Post-go-live architecture governance:**
- **Architecture board** reviews significant changes and new interfaces.
- **Technical debt register** for workarounds and temporary interfaces.
- **Upgrade policy**: regular upgrades with regression suite.
- **Fitness functions**: automated checks (for example, "no direct database writes from outside", "all interfaces have contracts").
- **Continuous improvement backlog** with benefits.

```mermaid
quadrantChart
    title Open issues before go-live
    x-axis Low impact --> High impact
    y-axis Low likelihood --> High likelihood
    quadrant-1 Fix before go-live
    quadrant-2 Monitor closely
    quadrant-3 Accept
    quadrant-4 Prepare contingency
    Bank file format: [0.8, 0.4]
    Slow month-end report: [0.5, 0.7]
    Missing Bangla label: [0.2, 0.3]
    Item duplicates: [0.85, 0.8]
```

## 3. Worked Example
Readiness scorecard for Wave 1 at T minus 2 weeks:

| Dimension | Status | Evidence or action |
|---|---|---|
| Process | Green | 40 of 40 critical scenarios passed |
| System | Amber | 2 high defects; fix due in 5 days |
| Data | Amber | Duplicate rate 1.4 percent vs target 1; run clean-up |
| Integration | Green | Bank test file accepted |
| Security | Green | SoD review signed |
| People | Amber | Training 91 percent vs target 95 |
| Support | Green | Rota published |
| Cutover | Green | Rehearsal 2 in 50 of 60 hours |

Decision rule: no red, at most three amber each with an owner and a date before T minus 3 days. Result: conditional go. The steering committee reconvenes at T minus 3 days. Counting: green 5, amber 3, red 0 out of 8 reported dimensions.

## 4. Pitfalls
- **Readiness review run by the project team alone.** An independent reviewer gives more honest answers.
- **Green by optimism.** Demand evidence per criterion.
- **No post-go-live governance.** Architecture erodes as quick fixes accumulate; keep a board.
- **Ignoring business continuity.** What if the system is down on day 2? Plan manual fallback.
- **Not recording lessons learned.** Capture them for the next wave.

## 5. Try It
Make a readiness checklist of five criteria for the export entity (Wave 2).

<details><summary>Answer</summary>

Example: multi-currency rates feed live; export documents (invoice, packing list) tested; LC and bank interfaces tested; FX revaluation run on test data; export staff trained.
</details>

## 6. Recall
Q: Who should lead the readiness review?
A: A person or panel independent of the project schedule, such as the architect or an assurance lead.

Q: What is a fitness function?
A: An automated check that an architectural rule still holds.

Q: When is a conditional go acceptable?
A: When there are no red items and each amber has an owner and a date before go-live.

Q: Why keep a technical debt register?
A: To make workarounds visible and plan their removal.
