@@ 1 | MODULE | Phase 1 - Business Analysis Foundations | The BA role, stakeholders, scope and the Padma Pharma starting point | MUST
# Phase 1: Business Analysis Foundations

A business analyst stands between people who have a problem and people who can build a solution. The skill is not drawing diagrams; it is making sure the right problem is solved, and that everyone agrees on what "done" means.

Throughout this plan we follow **Padma Pharma Distribution**, a Bangladeshi wholesaler that buys medicines from manufacturers and sells to about 2,500 pharmacies and clinics from 6 depots. Its order-to-cash process is slow and error-prone, and the company wants to redesign it and support it with a new ERP workflow.

Baseline numbers used in later phases (fictional): average order-to-delivery 3.2 days, invoice errors 6 percent of invoices, days sales outstanding (DSO) 62 days, about 900 orders a day.

```mermaid
flowchart LR
    A["BA role and lifecycle"] --> B["Stakeholders"]
    B --> C["Problem, scope and business case"]
    C --> D["Domain knowledge"]
```

**Prerequisites:** none. Familiarity with ERP or software projects helps.

@@ 2 | MODULE | The analyst and the problem | What a BA does, who they work with, and how a problem becomes a scope | MUST
# The analyst and the problem

**Shared analogy: a doctor.** A doctor listens to symptoms, asks questions, orders tests, diagnoses, and only then prescribes. A BA does the same with a business: understand, diagnose, then recommend. A doctor who prescribes before diagnosis is dangerous; so is an analyst who writes requirements before understanding the problem.

@@ 3 | TOPIC | The BA Role, Lifecycle and Deliverables | What business analysts do from idea to acceptance | MUST
# The BA Role, Lifecycle and Deliverables

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
Think of an architect for a house. The family says "we need more space". The architect asks how many people, what budget, which rooms matter, then draws plans the builder can follow and the family can approve. The BA is that translator between business wishes and technical build.

## 2. How It Works
**Core responsibilities:**
- Understand the business need and the problem behind it.
- Elicit, analyse and document requirements.
- Model processes, data and rules.
- Validate that the proposed solution meets the need.
- Support testing and acceptance, then the benefit realisation.

**Lifecycle of a BA engagement** (aligned with common BA frameworks such as the BABOK knowledge areas; verify current edition):

| Stage | Question | Typical outputs |
|---|---|---|
| Strategy and need | Why change? | Problem statement, business case |
| Elicitation | What do people need? | Interview notes, workshop results |
| Analysis and modelling | What does it mean? | Process models, use cases, data model |
| Specification | How exactly? | Requirements, functional spec |
| Solution evaluation | Does it fit? | Fit-gap, test and UAT results |
| Benefits | Did it help? | KPI report |

**Delivery contexts.** In a predictive (waterfall) project the BA produces a business requirements document upfront. In agile the BA maintains a backlog, refines user stories, and co-defines acceptance criteria every sprint. In ERP projects the BA often runs fit-gap workshops and writes functional specifications for customisations.

**Skills:** listening and questioning, facilitation, modelling (BPMN, UML), writing precisely, negotiation, domain learning, and numeracy for business cases.

**Typical collaboration:**

| Counterpart | BA gets | BA gives |
|---|---|---|
| Business owner | Goals, priorities, decisions | Options and impacts |
| Users | Process detail | Validated model |
| Developers | Technical limits | Clear specs |
| Testers | Test questions | Acceptance criteria |

```mermaid
flowchart LR
    N["Business need"] --> E["Elicit"]
    E --> AN["Analyse and model"]
    AN --> SP["Specify"]
    SP --> V["Validate"]
    V --> T["Support build and test"]
    T --> B["Measure benefits"]
```

## 3. Worked Example
Padma Pharma's CEO says: "We need a mobile app for orders." The BA does not start with the app. A 90-minute discovery produces:

- Symptom: orders arrive by phone, WhatsApp and paper; the order desk re-keys 900 orders a day.
- Measured: 6 percent invoice errors; average 3.2 days from order to delivery.
- Question list: Who re-keys? How many errors come from re-keying? Do pharmacies have smartphones?

The BA reframes: "The need is accurate, fast order capture; an app may be one option." Deliverables for the next two weeks: problem statement, stakeholder map, as-is order-to-cash model, and a first list of options (app, web portal, WhatsApp-to-ERP tool, call-centre improvement). The CEO's idea survives as one option, evaluated against criteria.

## 4. Pitfalls
- **Taking solutions as requirements.** "We need an app" is a solution; ask what problem it solves.
- **Writing without validating.** Documents nobody confirmed are fiction; review with owners.
- **Becoming a scribe.** Analyse, challenge and structure; do not only transcribe.
- **Skipping the benefits stage.** Without measurement the project cannot show value.
- **Forgetting the developers.** Ambiguity costs rework; agree precision level early.

## 5. Try It
Take a request from your workplace ("add a button to export") and rewrite it as a need and problem statement.

<details><summary>Answer</summary>

Example: "Finance spends 3 hours a week copying data into spreadsheets for the audit. We need a way to produce the audit extract automatically with correct totals."
</details>

## 6. Recall
Q: What is the BA's main job?
A: Understand the real business need and translate it into clear, validated requirements and acceptance.

Q: Why avoid starting from a solution?
A: The solution may not address the real problem; ask what outcome is needed first.

Q: Name three BA lifecycle stages.
A: Elicitation, analysis and modelling, specification (also validation and benefits).

Q: Who helps the BA define test conditions?
A: Testers, together with the BA through acceptance criteria.

@@ 3 | TOPIC | Stakeholder Analysis and Communication | Finding who matters, what they want and how to engage them | MUST
# Stakeholder Analysis and Communication

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
Planning a wedding means knowing who pays, who cooks, who is invited and who might object. Missing one important relative can ruin the day. A project works the same way: skip a stakeholder and they show up at go-live with a veto.

## 2. How It Works
**Stakeholder identification:** list everyone who is affected, funds, uses, builds, regulates or supports. Use the process model, organisation chart and "who else?" questions.

**Power-interest grid:**

| | Low interest | High interest |
|---|---|---|
| High power | Keep satisfied | Manage closely |
| Low power | Monitor | Keep informed |

**Analysis fields:** name, role, interest, influence, attitude (champion, neutral, sceptic), expectations, risk if ignored, engagement plan.

**RACI** clarifies decisions: Responsible, Accountable (one only), Consulted, Informed.

**Communication plan:** audience, message, channel, frequency, owner. Executives want impact, cost and decisions; users want "what changes for me"; developers want precision.

**Conflict among stakeholders:** collect objectives, find the underlying interest, use data and the business goals to arbitrate, escalate decisions to the accountable owner.

**Working with remote or large groups:** short workshops, written pre-reads, decision logs, shared glossary.

```mermaid
quadrantChart
    title Padma Pharma stakeholder grid
    x-axis Low interest --> High interest
    y-axis Low power --> High power
    quadrant-1 Manage closely
    quadrant-2 Keep satisfied
    quadrant-3 Monitor
    quadrant-4 Keep informed
    CEO: [0.7, 0.95]
    Finance head: [0.85, 0.8]
    Depot managers: [0.8, 0.55]
    Order desk staff: [0.9, 0.25]
    Pharmacies: [0.5, 0.3]
    Drug regulator: [0.3, 0.7]
```

## 3. Worked Example
Padma Pharma stakeholder register extract:

| Stakeholder | Interest | Attitude | Plan |
|---|---|---|---|
| CEO | Growth, lower cost | Champion | Fortnightly briefing, decisions on scope |
| Finance head | Lower DSO, fewer disputes | Champion | Co-owner of credit rules |
| Depot managers | Delivery speed, workload | Sceptic: fear of more control | Workshops, show benefits |
| Order desk staff | Job security | Resistant | Early involvement, retraining story |
| Pharmacies | Easy ordering, stock | Neutral | Pilot with 20 pharmacies |
| Drug regulator | Compliance (verify applicable rules) | Neutral | Check requirements with compliance officer |

Communication plan: weekly 30-minute project note to all depots; monthly steering demo; "ask me anything" session for the order desk before design workshops. The RACI for credit-limit rules: Finance head accountable, BA responsible for documenting, depot managers consulted, CEO informed.

## 4. Pitfalls
- **Only talking to managers.** Operators know the workarounds; include them.
- **Treating resistance as stupidity.** It signals a real concern; ask what they fear.
- **One accountable person per decision is missing.** Decisions loop; name the owner.
- **Static register.** Update it every phase.
- **Too many meetings.** Match frequency to need; use written updates.

## 5. Try It
List five stakeholders for a "new purchasing approval workflow" and place them on the grid.

<details><summary>Answer</summary>

Example: CFO (high power, high interest), department heads (high, medium), buyers (low power, high interest), vendors (low, low), internal audit (medium power, medium interest). Manage CFO closely; keep buyers informed.
</details>

## 6. Recall
Q: What does the power-interest grid decide?
A: How much attention and what style of engagement each stakeholder needs.

Q: What does RACI stand for?
A: Responsible, Accountable, Consulted, Informed.

Q: Why identify the underlying interest in a conflict?
A: Positions conflict, but interests can often both be met.

Q: What should a communication plan state?
A: Audience, message, channel, frequency and owner.

@@ 3 | TOPIC | Problem Statement, Scope and Business Case | Framing the problem, setting boundaries and justifying the work | MUST
# Problem Statement, Scope and Business Case

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
Before buying medicine you want to know the illness, the dose, the cost and the expected recovery. A problem statement names the illness, scope sets the dose, the business case compares the cost with the recovery.

## 2. How It Works
**Problem statement:** the current situation, the pain with numbers, who is affected, and the desired outcome, without prescribing the solution.

**Template:** "Because [cause], [who] experiences [problem], costing [impact]. We want [outcome] measured by [metric]."

**Scope tools:**
- **Context diagram**: system in the middle, external parties around, data flows between.
- **In/out list**: explicit exclusions.
- **Capability list** or L1 process list.
- **Assumptions, constraints and dependencies**.

**Objectives:** SMART (specific, measurable, achievable, relevant, time-bound).

**Business case elements:** options (including do nothing), costs (one-off and recurring), benefits (hard and soft), risks, payback and recommendation. Simple measures:

$$\text{ROI} = \frac{\text{benefit} - \text{cost}}{\text{cost}}, \qquad \text{Payback} = \frac{\text{investment}}{\text{annual net benefit}}$$

(The Product Management plan treats NPV and IRR in depth.)

**Options analysis:** compare against weighted criteria, not gut feeling.

```mermaid
flowchart LR
    PH["Pharmacies"] -- "Orders, queries" --> SYS["Order-to-cash solution"]
    SYS -- "Confirmations, invoices" --> PH
    SYS -- "Purchase demand" --> MAN["Manufacturers"]
    SYS -- "Delivery tasks" --> DEP["Depots and drivers"]
    SYS -- "Postings" --> FIN["Accounting"]
    BANK["Banks and mobile payments"] -- "Collections" --> SYS
```

## 3. Worked Example
Padma Pharma problem statement:

"Because orders are taken by phone and re-keyed, the 900 daily orders have a 6 percent invoice error rate and take 3.2 days to deliver, causing disputes and a DSO of 62 days. We want orders captured once, correct at source, with delivery in 1.5 days and DSO of 45 days within 12 months."

Scope: in: order capture, credit check, stock allocation, delivery, invoicing, collection, returns of expired goods. Out: purchasing from manufacturers, HR, depot construction.

Business case (BDT, fictional):
- Invoice error cost today: 6 percent x 900 orders x 300 days = 16,200 bad invoices a year at BDT 1,200 each (rework and credit notes) = BDT 19,440,000.
- Target error rate 2 percent: 5,400 bad invoices, cost 6,480,000. Saving 12,960,000 per year.
- Working capital: if daily sales are BDT 12 million and DSO drops from 62 to 45 days, cash released = 17 x 12,000,000 = BDT 204 million (one-off).
- Investment: BDT 30 million. Payback on error savings alone: 30 / 12.96 = 2.3 years; with financing benefit of released cash the case is much stronger.

## 4. Pitfalls
- **Problem statements that hide a solution.** "Lack of an app" is not a problem.
- **Benefits without owners.** Name who will realise each benefit.
- **Counting soft benefits as hard.** Separate them.
- **No exclusions.** Scope creeps; list what is out.
- **Missing the do-nothing option.** It is the baseline for comparison.

## 5. Try It
Compute the payback for investment 8 million and annual net benefit 3.2 million.

<details><summary>Answer</summary>

8 / 3.2 = 2.5 years.
</details>

## 6. Recall
Q: What does a problem statement avoid?
A: Prescribing a solution.

Q: What does a context diagram show?
A: The system boundary with external parties and the data flowing across it.

Q: Payback formula?
A: Investment divided by annual net benefit.

Q: Why include a do-nothing option?
A: It is the baseline against which other options are measured.

@@ 3 | TOPIC | Domain Knowledge: Pharma Distribution Order-to-Cash | Learning the business well enough to ask good questions | SHOULD
# Domain Knowledge: Pharma Distribution Order-to-Cash

**Level: Foundation | Priority: SHOULD**

## 1. In Simple Words
Interviewing a pharmacist without knowing what a batch number is would be like talking to a pilot without knowing what a runway is. A BA learns enough domain language to ask sharp questions and spot impossible answers.

## 2. How It Works
**How the learning is done:** read process documents, shadow users for a day, learn the glossary, study the regulations through the compliance officer, and review last month's exceptions.

**Distribution order-to-cash in outline:**
1. Pharmacy places an order (phone, rep visit, message).
2. Order desk checks customer status and credit.
3. Stock is allocated by batch (FEFO: first expiry, first out), respecting minimum remaining shelf life agreed with the customer.
4. Warehouse picks, packs (with cold-chain items separated), prints invoice and delivery challan.
5. Truck delivers; the pharmacy signs.
6. Invoice posted; collection follows on credit terms.
7. Returns (damaged, near expiry) go through a credit note.

**Domain concepts:** batch and expiry date, cold chain (2 to 8 degrees Celsius), controlled or prescription-only categories (verify applicable rules with the compliance officer), trade discount and bonus (free goods), credit limit and ageing, salesman territory, collections by cash, cheque or mobile banking.

**Glossary:** maintain a single page defining each term; resolve synonyms (for example "challan" versus "delivery note").

**Rules and regulation:** Bangladesh drug regulation (via the Directorate General of Drug Administration; verify current requirements) affects licences, storage and records. A BA does not interpret law alone; the compliance officer confirms.

```mermaid
flowchart LR
    O["Order"] --> CC["Credit check"]
    CC --> AL["Allocate by batch (FEFO)"]
    AL --> PK["Pick and pack"]
    PK --> DL["Deliver and sign"]
    DL --> IV["Invoice"]
    IV --> CO["Collect"]
    DL --> RT["Returns"]
    RT --> CN["Credit note"]
```

## 3. Worked Example
Glossary and rule discovery from a half-day at the Dhaka depot:

| Term | Meaning | Rule discovered |
|---|---|---|
| Bonus | Free units with an order (e.g. 10+1) | Not recorded in stock today; causes variance |
| Near-expiry | Under 6 months to expiry | Needs customer's written acceptance |
| Cold item | Insulin, vaccines | Must ship in boxes with ice packs, same day |
| Challan | Delivery note signed by the pharmacy | Used as proof for collection |

FEFO worked example: item stock lots: A expires in 4 months (50 units), B in 10 months (100 units), C in 18 months (200 units). An order of 80 units for a customer requiring at least 6 months of remaining shelf life takes B (80 units). Lot A is unsuitable (4 months < 6). Remaining: A 50, B 20, C 200.

## 4. Pitfalls
- **Assuming you know pharma from other retail.** Batch and expiry rules change everything.
- **Using synonyms silently.** Different people mean different things; keep the glossary.
- **Acting as the regulatory interpreter.** Confirm with the compliance officer.
- **Learning only from managers.** Shadow the order desk and warehouse.
- **Ignoring exceptions.** Returns and near-expiry cases are where the process breaks.

## 5. Try It
Under FEFO with min shelf life 6 months, which lot would serve an order for 60 units? Lots: X expires in 5 months (40), Y in 8 months (30), Z in 12 months (100).

<details><summary>Answer</summary>

X is too short. Take Y first (30, expiring earliest of eligible), then 30 from Z. Result: Y empty, Z 70 left.
</details>

## 6. Recall
Q: What does FEFO mean?
A: First expired, first out: issue the stock that expires soonest, within customer constraints.

Q: Why record bonus quantities in stock?
A: Free units still leave the warehouse; otherwise stock variance appears.

Q: Who confirms regulatory interpretation?
A: The compliance officer, not the BA alone.

Q: Why keep a glossary?
A: To ensure everyone uses the same meaning for each term.
