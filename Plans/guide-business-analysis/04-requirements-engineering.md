@@ 1 | MODULE | Phase 4 - Requirements Engineering | Finding, writing, modelling, prioritising and controlling requirements | MUST
# Phase 4: Requirements Engineering

A requirement is a statement of what the solution must do or be so that the business gets its outcome. Most project overruns trace back to requirements that were missing, ambiguous, conflicting or changed without control. Requirements engineering is the discipline that prevents this.

```mermaid
flowchart LR
    A["Elicit"] --> B["Document"]
    B --> C["Analyse and model"]
    C --> D["Prioritise"]
    D --> E["Validate"]
    E --> F["Trace and manage change"]
```

**Prerequisites:** Phases 1 to 3. The running example is the Padma Pharma order-to-cash to-be process.

@@ 2 | MODULE | Elicitation and writing | Getting requirements out of people and onto paper | MUST
# Elicitation and writing

**Shared analogy: a tailor taking measurements.** Customers rarely know their measurements; the tailor asks questions, measures, shows fabric samples, and checks the first fitting. Requirements work the same way: you cannot only ask "what do you want?".

@@ 3 | TOPIC | Elicitation Techniques | Interviews, workshops, observation, documents, prototypes and surveys | MUST
# Elicitation Techniques

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
To learn how a kitchen really works, you can ask the chef (interview), watch for a day (observation), read the recipe book (document analysis), try a mock dish (prototype), or ask all the customers what they like (survey). Each gives something different; good analysts mix them.

## 2. How It Works
| Technique | Best for | Strength | Weakness |
|---|---|---|---|
| Interview | Deep detail from an individual | Rich, flexible | Time; individual bias |
| Workshop | Agreement across groups, process design | Fast consensus | Dominant voices |
| Observation (shadowing) | Real behaviour, workarounds | Reveals what people forget to say | Slow; people behave differently when watched |
| Document analysis | Rules, forms, reports, regulations | Objective | Documents may be outdated |
| Prototype / mock-up | Screens, user experience | Concrete feedback | May set wrong expectations |
| Survey | Many users, simple questions | Scale | Shallow |
| Data analysis | Volumes, error patterns | Evidence | Needs data access |
| Reverse engineering | Legacy system rules | Finds hidden logic | Costly |

**Preparing an interview:** goal, interviewee role, question list (open first, then probing), how you will record, how to confirm afterward. Ask for examples ("Walk me through the last order that went wrong").

**Question types:** open (why, how), closed (how many), probing (what happens next?), reflective (so you are saying...?). Avoid leading questions.

**Facilitating workshops:** agenda, ground rules, visible model on a wall, parking lot for off-topic items, decisions captured with owner.

**Triangulate:** confirm every important requirement from at least two sources.

**Tacit knowledge:** people cannot always articulate rules they follow by habit; observation and scenario walk-throughs reveal them.

**Recording and confirming:** write up within 24 hours; send a summary for correction.

```mermaid
flowchart TD
    Q["What do I need to learn?"] --> A{"Detail from one person?"}
    A -- "Yes" --> I["Interview"]
    A -- "No" --> B{"Many roles to align?"}
    B -- "Yes" --> W["Workshop"]
    B -- "No" --> C{"Need actual behaviour?"}
    C -- "Yes" --> O["Observation"]
    C -- "No" --> D["Documents or data analysis"]
```

## 3. Worked Example
BA plan for the Padma Pharma order desk:

| Day | Technique | Output |
|---|---|---|
| 1 | Document analysis of 50 invoices with errors | Error categories (price, quantity, bonus) |
| 2 | Shadowing at order desk (4 hours) | Discovery: reps phone in "usual order" with no quantities |
| 3 | Interviews: 3 clerks, finance head, depot manager | Rules: credit hold above 60 days overdue |
| 5 | Workshop with order desk, finance, sales | To-be order flow, 14 requirement candidates |
| 7 | Prototype of order screen, tested by 5 clerks | 6 changes (e.g. show last 3 orders) |

Insight from shadowing: the "usual order" case accounts for about 30 percent of phone orders. No interview mentioned it; it became the requirement "repeat last order with edits". Cost of this day: 4 hours; value: a feature that saves 1.5 minutes on 270 orders a day, which is 405 minutes (6.75 hours) of clerk time daily.

## 4. Pitfalls
- **Only interviewing managers.** Operators know the actual process.
- **Leading questions.** "Wouldn't a mobile app be better?" suggests the answer; ask neutral questions.
- **One workshop with everyone.** Small groups first, then combine.
- **No follow-up summary.** Misunderstandings persist; send notes.
- **Believing the first answer.** Probe and check with data.

## 5. Try It
Plan three elicitation steps to learn how depots handle returns of expired goods.

<details><summary>Answer</summary>

Document analysis of last month's credit notes; shadow the returns clerk for half a day; interview the finance and quality people and then hold a short workshop to align rules.
</details>

## 6. Recall
Q: Why use observation in addition to interviews?
A: People forget or do not realise their workarounds; observation shows real behaviour.

Q: What is triangulation?
A: Confirming a requirement from at least two independent sources.

Q: Give an example of a leading question.
A: "Wouldn't a mobile app solve this?", which suggests a solution.

Q: When is a prototype most useful?
A: To get concrete feedback on screens and flows before building.

@@ 3 | TOPIC | Requirement Types and Quality Criteria | Business, stakeholder, solution and transition requirements, and what makes one good | MUST
# Requirement Types and Quality Criteria

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
Saying "the shop should be nice" does not tell a builder what to do. "The shop has a 3-metre door for wheelchairs and 4 shelves per wall" does. Good requirements are specific enough to build and test, but still say what, not how.

## 2. How It Works
**Types** (as in common BA practice):

| Type | Answers | Example |
|---|---|---|
| Business requirement | Why the organisation needs it | Reduce DSO from 62 to 45 days |
| Stakeholder requirement | What a group needs | Collections officer sees overdue invoices by customer |
| Functional (solution) requirement | What the system does | The system blocks an order if overdue exceeds 60 days |
| Non-functional | How well | Order screen loads in under 2 seconds |
| Transition requirement | Needed to move to the new solution | Migrate open orders at cutover |
| Constraint | Fixed boundary | Data stored in Bangladesh (verify) |

**Quality criteria** (from IEEE 830 and later practice, paraphrased): a requirement should be
- **Necessary** and traceable to a goal.
- **Unambiguous**: one reading only.
- **Complete**: includes conditions and exceptions.
- **Consistent**: no conflict with others.
- **Atomic**: one thing per statement.
- **Testable / verifiable**: pass or fail can be decided.
- **Feasible**.
- **Solution-independent** where possible.

**Writing patterns:** "The [system] shall [action] [object] [condition]". Use "shall" for mandatory, "should" for desirable. Avoid vague words: fast, user-friendly, appropriate, etc., and, adequate, flexible.

**EARS style** (Easy Approach to Requirements Syntax) templates: ubiquitous ("The system shall..."), event-driven ("When X, the system shall..."), state-driven ("While X..."), unwanted behaviour ("If X, then the system shall...").

**IDs and attributes:** unique ID, source, priority, status, owner, version, acceptance link.

```mermaid
flowchart TB
    BR["Business requirement: reduce DSO"] --> SR["Stakeholder requirement: collections sees overdue"]
    SR --> FR["Functional: overdue report by customer"]
    FR --> TC["Acceptance test"]
    SR --> NFR["Non-functional: report under 5 seconds"]
```

## 3. Worked Example
Rewriting weak requirements:

| Weak | Problem | Improved |
|---|---|---|
| "The system must be fast." | Not testable | "When a user opens an order, the screen shall load within 2 seconds for 95 percent of requests with 200 concurrent users." |
| "Support credit checks and discounts." | Two items | Split: R12 credit check, R13 discount |
| "The order desk shall use a user-friendly app." | Vague, a solution | "A clerk shall be able to enter a 10-line order in under 3 minutes after one hour of training." |
| "Block orders when overdue." | Missing condition | "If a customer has an invoice more than 60 days overdue, the system shall hold new orders for finance approval." |

Quality check on the last: necessary (reduces bad debt), unambiguous (60 days, hold for approval), testable (create overdue invoice and an order), atomic (one rule). EARS form: "If a customer has an invoice more than 60 days overdue, then the system shall hold new orders for finance approval." That is the pattern "unwanted behaviour".

## 4. Pitfalls
- **Mixing requirements with design.** "Use a dropdown" belongs to design unless a constraint.
- **Compound requirements.** Hard to test and trace; split.
- **Unmeasurable adjectives.** Replace with numbers.
- **Missing exception conditions.** State what happens in the unhappy case.
- **No source.** You cannot resolve conflicts without knowing who wants it.

## 5. Try It
Rewrite "Invoices should be sent quickly and accurately to customers."

<details><summary>Answer</summary>

R1: When goods are dispatched, the system shall generate the invoice within 10 minutes. R2: The invoice shall use the price list valid on the order date (accuracy criterion tested by price comparison).
</details>

## 6. Recall
Q: Name four qualities of a good requirement.
A: Unambiguous, testable, atomic and consistent (also necessary, complete, feasible).

Q: Functional versus non-functional?
A: Functional says what the system does; non-functional says how well it does it.

Q: What does EARS provide?
A: Sentence templates that make requirements consistent and clear.

Q: What is a transition requirement?
A: A need that exists only to move from the old solution to the new, such as data migration.

@@ 3 | TOPIC | User Stories, Use Cases and Documents | Choosing the right format for the audience and the project | MUST
# User Stories, Use Cases and Documents

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
A note on the fridge ("buy milk") is fine for yourself. A shopping instruction for a stranger needs more: brand, size, shop. User stories are fridge notes that start a conversation; use cases and specifications are the stranger-proof instructions.

## 2. How It Works
**User story:** "As a [role], I want [capability] so that [benefit]." Good stories follow **INVEST**: Independent, Negotiable, Valuable, Estimable, Small, Testable. Acceptance criteria attach to each story. Stories fit agile backlogs and are refined with the team.

**Use case:** a structured description of an actor achieving a goal with the system.

| Part | Content |
|---|---|
| Name and goal | "Place order" |
| Actor | Order desk clerk |
| Preconditions | Customer exists, user logged in |
| Main flow | Numbered steps |
| Alternative flows | Variations |
| Exception flows | Failures |
| Postconditions | Order saved, stock reserved |
| Business rules | Credit, discount |

**Documents:**
- **BRD (business requirements document)**: goals, scope, high-level requirements.
- **SRS (software requirements specification)**: detailed functional and non-functional requirements.
- **Functional specification**: how the system will behave for a solution (see Phase 5).
- **Product backlog**: ordered list of stories (agile).

**Choice guide:**

| Situation | Format |
|---|---|
| Agile product team | Stories plus acceptance criteria |
| Contracted ERP customisation | Use case or functional spec with sign-off |
| Regulated system | Formal SRS with traceability |
| Quick idea | Story map or one-pager |

**Story splitting** keeps stories small: by workflow step, rule, data type, user role, or happy path first.

```mermaid
flowchart LR
    EPIC["Epic: Place order"] --> S1["Story: Enter order lines"]
    EPIC --> S2["Story: Repeat last order"]
    EPIC --> S3["Story: Automatic credit check"]
    S3 --> A1["AC: hold if overdue over 60 days"]
```

## 3. Worked Example
Story from Padma Pharma:

"As an order desk clerk, I want to repeat a customer's last order and edit quantities so that I can enter regular orders in under 1 minute."

Acceptance criteria (Given/When/Then):
1. Given a customer with previous orders, when I choose "Repeat last order", then lines from the latest confirmed order appear with the same quantities.
2. Given a repeated line whose item is out of stock, when the order is saved, then the system flags the line and offers a substitute.
3. Given repeated lines, when I change a quantity, then the price and bonus recalculate.

Splitting: if the story is too big (estimate 13 points), split into "repeat last order basic" (5), "stock flag and substitute" (5), "bonus recalculation" (3). Total unchanged but delivery order is flexible.

Use-case main flow for "Place order": 1) Clerk searches customer. 2) System shows credit status. 3) Clerk adds lines. 4) System checks stock and prices. 5) Clerk confirms. 6) System reserves stock and issues order number. Alternative 3a: repeat last order. Exception 2a: customer on hold, order requires finance approval.

## 4. Pitfalls
- **Stories as mini-specs.** Keep conversation alive; add details in acceptance criteria.
- **Use cases that describe screens.** Describe goals and interaction, not layout.
- **One huge BRD nobody reads.** Keep it short; link to detail.
- **Stories with no "so that".** Value unclear; add the benefit.
- **Choosing the format by habit.** Match audience and risk.

## 5. Try It
Write a user story with two acceptance criteria for: "finance can see overdue invoices".

<details><summary>Answer</summary>

As a collections officer, I want a list of invoices overdue by customer so that I can chase the largest debts first. AC1: Given overdue invoices, when I open the list, then they are grouped by customer and sorted by overdue amount. AC2: Given a customer with no overdue invoices, then it does not appear.
</details>

## 6. Recall
Q: What does INVEST stand for?
A: Independent, Negotiable, Valuable, Estimable, Small, Testable.

Q: What is an alternative flow in a use case?
A: A variation of the main flow that still reaches the goal.

Q: When is a formal SRS appropriate?
A: In regulated or contract-driven projects needing detailed traceability.

Q: How can a large story be split?
A: By workflow step, business rule, data variation, role or happy path first.

@@ 3 | TOPIC | Non-Functional Requirements and Constraints | Performance, security, availability, usability and regulation expressed so they can be tested | MUST
# Non-Functional Requirements and Constraints

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Two cars may both "drive from A to B"; one takes 50 minutes in a rattling seat and breaks down weekly. Functional requirements say "it drives". Non-functional requirements say how fast, how comfortable and how reliable. Customers often judge a system by these, not by features.

## 2. How It Works
**Categories** (with the ISO 25010 quality model as a checklist; verify current edition):

| Category | Question | Example measure |
|---|---|---|
| Performance | How fast, how many? | 95 percent of screens under 2 s at 200 users |
| Availability | When must it work? | 99.5 percent between 07:00 and 23:00 |
| Reliability and recovery | How fast to recover? | RTO 4 hours, RPO 15 minutes |
| Security | Who may do what? | Role-based access, audit log of price changes |
| Usability | Easy to learn? | New clerk enters order in 3 minutes after 1 hour training |
| Compatibility | What works with it? | Android 10 and above |
| Maintainability | How easy to change? | Rules in tables, no code change |
| Compliance | Which rules? | Tax and drug records retention (verify) |
| Scalability | Growth? | 2,000 orders a day within 2 years |
| Localisation | Language? | Bangla and English UI |

**Writing measurable NFRs:** state the metric, target, condition and measurement method ("under what load, measured how"). Use ranges such as "target" and "minimum acceptable".

**Trade-offs:** security versus usability; performance versus cost. Record the priority and the decision.

**Constraints** are not negotiable: budget, deadline, technology standards, regulation. Record them separately with the source.

**Cost of availability:** availability downtime per year for a given percentage:

$$\text{Downtime per year} = (1 - A) \times 8{,}760\ \text{hours}$$

```mermaid
pie title NFR categories in the Padma specification
    "Performance" : 4
    "Security" : 6
    "Availability" : 3
    "Usability" : 5
    "Compliance" : 4
```

## 3. Worked Example
Availability target for the order system: "99.5 percent during 07:00 to 23:00 daily" (16 hours).

Monthly (30 days) operating hours = 16 x 30 = 480 hours. Allowed downtime = 0.5 percent x 480 = 2.4 hours a month. For comparison, 99.9 percent would allow 0.48 hours (about 29 minutes). The business is asked: is the extra cost of 99.9 percent (redundant servers) justified? Cost of lost orders: 900 orders a day, 16 hours means about 56 orders per hour; 2.4 hours of downtime delays about 135 orders (not all lost; reps retry). Decision: accept 99.5 percent with an offline fallback in the app, which captures orders during outages. Recorded as NFR-04 with owner, measurement (monitoring tool uptime report) and reviewed after 3 months.

Another NFR in testable form: NFR-09: "When 200 clerks use the system concurrently, 95 percent of order-save requests shall complete within 2 seconds, measured in the performance test with production-like data volume."

## 4. Pitfalls
- **Skipping NFRs until late.** Fixing architecture later is expensive; collect early.
- **Unmeasurable adjectives.** "Secure" and "fast" need metrics.
- **Requesting the maximum for everything.** Cost rises sharply; ask what the business loses at each level.
- **Forgetting compliance.** Verify regulation with the right officer.
- **No measurement plan.** A target without a measurement is a wish.

## 5. Try It
Compute the allowed monthly downtime for 99.9 percent availability during a 24x7 service (30 days).

<details><summary>Answer</summary>

Hours = 720; 0.1 percent = 0.72 hours, about 43 minutes.
</details>

## 6. Recall
Q: What makes a non-functional requirement testable?
A: A metric, a target, a condition and a measurement method.

Q: Why record constraints separately?
A: They are fixed boundaries that limit the solution and have a known source.

Q: Give an example of a trade-off between NFRs.
A: Strong security controls versus ease of use.

Q: How is annual downtime derived from availability?
A: One minus availability multiplied by hours in the period.

@@ 2 | MODULE | Analysis and control | Models, priorities, traceability and change | MUST
# Analysis and control

**Shared analogy: building plans and a change order.** Architects draw plans from several angles (floor plan, elevation, wiring). If the owner wants a window moved halfway through, a change order records the cost and effect. Requirements need views from several angles and a change process.

@@ 3 | TOPIC | Analysis Models: Use Case, Data, State and Rules | Choosing the right diagram to expose gaps | SHOULD
# Analysis Models: Use Case, Data, State and Rules

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
One photo of a building cannot show the wiring. Models are different photos: use cases show who does what, data models show what is remembered, state diagrams show how things change, and rule tables show the decisions.

## 2. How It Works
| Model | Question it answers | Notation |
|---|---|---|
| Context / use case diagram | Who interacts with the system and why? | UML use case, context diagram |
| Process model | What sequence of work? | BPMN |
| Data model | What information and how related? | ER diagram, UML class |
| State model | How does an object change over time? | State machine |
| Decision model | What rule decides? | Decision table |
| Prototype | What will it look like? | Wireframe |

**Entity-relationship basics:** entity, attribute, relationship, cardinality (one-to-many), keys. Conceptual model first (business view), then logical.

**State diagrams** are powerful for objects with a lifecycle: order, invoice, delivery. They expose illegal transitions and missing states (what if an order is cancelled after picking?).

**Gap finding with models:** each model should be reconciled with the others. For example, every state change in the state diagram should map to a process step and a requirement.

**CRUD matrix:** which process Creates, Reads, Updates, Deletes which data entity; empty cells show missing requirements.

```mermaid
erDiagram
    CUSTOMER ||--o{ SALES_ORDER : places
    SALES_ORDER ||--|{ ORDER_LINE : contains
    ITEM ||--o{ ORDER_LINE : "ordered as"
    ORDER_LINE }o--o{ BATCH : "allocated from"
    SALES_ORDER ||--o| INVOICE : generates
```

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> OnHold: Credit exceeded
    OnHold --> Confirmed: Finance approves
    Draft --> Confirmed: Credit OK
    Confirmed --> Picked: Warehouse picks
    Picked --> Dispatched: Truck leaves
    Dispatched --> Delivered: Pharmacy signs
    Confirmed --> Cancelled: Customer cancels
    Delivered --> [*]
    Cancelled --> [*]
```

## 3. Worked Example
Examining the state diagram for gaps leads to questions:

1. Can an order be cancelled after Picked? (Not shown.) Business: yes, but the goods return to stock and a restocking task is needed. New requirement and a transition Picked to Cancelled.
2. What if the pharmacy refuses part of a delivery? A new state "Partially delivered" and a credit note flow.
3. Who can release OnHold? Only finance. Becomes a role-based permission.

CRUD matrix (excerpt):

| Entity | Place order | Allocate | Dispatch | Invoice | Receive payment |
|---|---|---|---|---|---|
| Customer | R | R | R | R | U (balance) |
| Order | C | U | U | R | R |
| Batch stock | R | U | U | | |
| Invoice | | | | C | U |

Empty cells show Order is not updated at Invoice: is the status "Invoiced" tracked? The BA adds a requirement to set the order status to Invoiced. Models found three requirements that interviews missed.

## 4. Pitfalls
- **Modelling everything.** Choose the models that remove risk for this project.
- **Models that disagree.** Reconcile after drawing each one.
- **Only happy paths in state diagrams.** Add cancellations and exceptions.
- **Technical ER models for business readers.** Start with a conceptual view.
- **Never updating models after changes.** Keep them current or retire them.

## 5. Try It
Draw the states of a credit note: Draft, Approved, Applied, Cancelled. List the allowed transitions.

<details><summary>Answer</summary>

Draft to Approved; Draft to Cancelled; Approved to Applied; Approved to Cancelled (before application). Applied is final.
</details>

## 6. Recall
Q: What does a state diagram expose?
A: Missing states and illegal or missing transitions in an object's lifecycle.

Q: What is a CRUD matrix?
A: A table showing which processes create, read, update and delete each data entity.

Q: Conceptual versus logical data model?
A: Conceptual shows business entities and relationships; logical adds attributes, keys and normalisation.

Q: How do models help find requirements?
A: By comparing views, inconsistencies and gaps become visible.

@@ 3 | TOPIC | Prioritisation, Traceability and Change Control | Deciding what comes first, linking requirements end to end and managing change | MUST
# Prioritisation, Traceability and Change Control

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A moving truck has limited space. You decide what goes first (priority), keep an inventory so each box can be found (traceability), and agree a rule for adding a last-minute sofa (change control).

## 2. How It Works
**Prioritisation techniques:**

| Technique | How | When |
|---|---|---|
| MoSCoW | Must, Should, Could, Won't (this time) | Release scoping |
| Value versus effort | Plot on a grid; do high value, low effort first | Quick triage |
| Kano | Basic, performance, delight needs | Product features |
| Weighted scoring | Criteria weights times scores | Formal selection |
| Ranking | Strict order | Small lists |

For MoSCoW, a rule of thumb is that Must items take at most about 60 percent of capacity, leaving room for contingency (a planning heuristic).

**Traceability:** a **requirements traceability matrix (RTM)** links business objective, requirement, design item, test case and status. Forward traceability shows each requirement is built and tested; backward traceability shows each item has a reason.

**Validation techniques:** reviews, walk-throughs, prototype demos, acceptance criteria checks.

**Change control:**
1. Raise a change request (what, why, who).
2. Impact analysis: scope, time, cost, risk, other requirements.
3. Decision by the change board.
4. Update baseline and notify.
5. Version history.

Keep **baselines** (version 1.0 signed) and **status** (proposed, approved, implemented, verified, rejected).

**Volatility metric:** percentage of requirements changed after baseline.

$$\text{Volatility} = \frac{\text{changed or added after baseline}}{\text{baselined requirements}} \times 100$$

```mermaid
flowchart LR
    G["Business goal"] --> R["Requirement"]
    R --> D["Design or configuration item"]
    D --> T["Test case"]
    T --> U["UAT result"]
    R -. "change request" .-> CR["Impact analysis and decision"]
```

## 3. Worked Example
Release 1 scoping with MoSCoW and effort (days). Capacity 100 days. Must items should not exceed 60 days.

| Req | Description | MoSCoW | Effort |
|---|---|---|---|
| R1 | Single order entry screen | Must | 20 |
| R2 | Automatic credit check | Must | 15 |
| R3 | FEFO batch allocation | Must | 20 |
| R4 | Invoice at dispatch | Must | 10 |
| R5 | Repeat last order | Should | 8 |
| R6 | Bonus calculation | Should | 12 |
| R7 | Driver e-signature | Could | 15 |
| R8 | WhatsApp order intake | Won't (this release) | 30 |

Must total = 20 + 15 + 20 + 10 = 65 days (a little above the 60-day guideline, flagged to sponsor). Must plus Should = 85 days; adding R7 = 100 days exactly leaves no contingency. Decision: R7 deferred; release contains Must and Should, 85 days, leaving a 15-day buffer.

Change request CR-03 later asks for WhatsApp intake; the impact analysis shows 30 days and delays go-live by 3 weeks; the board rejects it for Release 1. Volatility: 1 change of 8 baselined requirements = 12.5 percent (a small sample for illustration).

## 4. Pitfalls
- **Everything is Must.** Force trade-offs; challenge each Must.
- **No traceability.** Cannot prove coverage or find impact of change.
- **Changes through hallway agreements.** Use change control even for small changes.
- **Prioritising by loudest voice.** Use criteria and data.
- **Static priorities.** Review at each release.

## 5. Try It
With capacity 50 days, choose from: A (Must, 25), B (Must, 20), C (Should, 10), D (Could, 8). What goes in Release 1?

<details><summary>Answer</summary>

A + B = 45 (Must). C would bring 55, over capacity; deferring C and D keeps a 5-day buffer. Flag that Must is 90 percent of capacity: risky; ask if one Must can be reduced.
</details>

## 6. Recall
Q: What does MoSCoW stand for?
A: Must have, Should have, Could have, Won't have this time.

Q: What is an RTM?
A: A matrix linking goals, requirements, design items, tests and status for traceability.

Q: Why run impact analysis on a change request?
A: To understand effect on scope, time, cost, risk and other requirements before deciding.

Q: What does requirements volatility measure?
A: The share of requirements changed or added after baseline.
