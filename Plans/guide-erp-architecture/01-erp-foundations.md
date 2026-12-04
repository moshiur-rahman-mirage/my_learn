@@ 1 | MODULE | Phase 1 - ERP Architecture and Process Modelling | What an ERP is made of, how businesses run on it, and how to model processes before configuring anything | MUST
# Phase 1: ERP Architecture and Process Modelling

An ERP is the nervous system of a company: every department reads and writes the same shared records. As a solution architect you rarely write the code; you decide **which processes the system runs, where data lives, and how pieces connect**. This phase builds the vocabulary and the modelling habits that every later phase uses.

Throughout the plan we follow **Meghna Foods Ltd**, a Dhaka food manufacturer with three legal entities (a manufacturing company, a distribution company and an export company), trading in BDT, USD and EUR, and about to roll out one ERP across all three.

```mermaid
flowchart LR
    A["ERP layers"] --> B["Deployment options"]
    B --> C["Core business processes"]
    C --> D["Process modelling"]
    D --> E["Meghna Foods landscape"]
```

**Prerequisites:** basic knowledge of databases and web applications. Odoo or any ERP experience helps.

@@ 2 | MODULE | What an ERP is | Layers, modules and deployment choices | MUST
# What an ERP is

**Shared analogy: a city.** The database is the land registry, modules are districts (finance, factory, shops), roads are integrations, and the city council is governance. Good cities are planned; bad ones grow one illegal building at a time.

This section explains the layers of an ERP, how modules share data, and the main deployment choices (on-premise, cloud, SaaS) with their trade-offs.

@@ 3 | TOPIC | ERP Architecture Layers and Modules | The presentation, application, data and integration layers of an ERP, and how modules share one database | MUST
# ERP Architecture Layers and Modules

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
Think of a restaurant. The dining room is what customers see (user interface). The kitchen follows recipes (business logic). The pantry stores ingredients (database). The delivery door connects to suppliers and delivery apps (integration). One pantry serves every dish, so the kitchen never asks "do we have flour?" in three different notebooks.

An ERP is the same: a single set of business data, one set of rules, many screens. The key idea is a **single source of truth** shared by modules such as finance, inventory, sales and HR.

## 2. How It Works
Most ERPs, including Odoo, SAP and Dynamics, follow a layered design.

| Layer | Role | Odoo-style example |
|---|---|---|
| Presentation | Web or mobile screens, reports, portals | Web client, website, POS |
| Application / business logic | Workflows, validations, posting rules | Python models, server actions |
| Data | Relational database, attachments | PostgreSQL |
| Integration | APIs, queues, file exchange | XML-RPC / JSON-RPC, REST, webhooks |
| Platform services | Security, scheduling, reporting, audit | Access rights, cron jobs, mail |

**Modules share master data.** A product record created once is used by sales (price), purchasing (cost), inventory (stock) and accounting (valuation account). A transaction in one module creates **documents or journal entries** in others. For example, a delivery order reduces stock and, depending on configuration, posts the cost of goods sold.

Two design styles matter:
- **Monolithic suite**: one vendor, one database, tight integration, fewer interfaces, but heavy customisation can block upgrades.
- **Composable / best-of-breed**: separate systems for finance, CRM, WMS, joined by integration. More flexibility, more interfaces to maintain.

```mermaid
flowchart TB
    UI["Presentation: web, mobile, portal"] --> BL["Business logic: workflows and rules"]
    BL --> DB[("Shared database")]
    BL --> INT["Integration layer: API, queues, files"]
    INT --> EXT["Banks, tax authority, e-commerce, partners"]
```

Architects also think in **non-functional** terms: how many concurrent users, peak posting load at month-end, recovery time after failure, audit trail, and data retention.

## 3. Worked Example
Meghna Foods sells 1,000 cartons of mango juice to a supermarket chain.

1. Sales creates a **sales order** (customer, price list, payment terms).
2. The warehouse picks and ships; the **delivery** reduces stock of finished goods.
3. The system posts: Debit Cost of Goods Sold, Credit Inventory (at the item's cost).
4. Accounting issues an **invoice**: Debit Accounts Receivable, Credit Sales Revenue and VAT Payable.
5. The customer pays; the bank statement is **reconciled**: Debit Bank, Credit Accounts Receivable.

One order, five document types, three modules, one database. If sales, inventory and finance were separate systems, each hand-over would need an integration and a reconciliation.

## 4. Pitfalls
- **Treating the ERP as only software.** It encodes processes; if the process is wrong, the software makes it wrong faster. Fix the process first.
- **Customising the core directly.** Upgrades become painful. Prefer configuration, then extension modules, then core change.
- **Ignoring non-functional needs.** A design that works for 20 users may fail at 300 on month-end. State load, availability and recovery targets early.
- **Duplicating master data in side systems.** Two product lists drift apart. Decide one owner per data type.

## 5. Try It
1. Draw the five layers for an ERP you know (Odoo, or the system at your workplace) and name the technology in each.
2. List three documents created by one purchase of raw sugar, from request to payment.

<details><summary>Answer</summary>

1. For Odoo: browser client; Python models and workflows; PostgreSQL; XML-RPC/REST and cron; access groups and logging.
2. Purchase order, goods receipt (stock move), vendor bill, payment (also journal entries behind them).
</details>

## 6. Recall
Q: What is the "single source of truth" in an ERP?
A: One shared set of master data and transactions that all modules read and write, instead of separate copies per department.

Q: Name the five typical ERP architecture layers.
A: Presentation, application logic, data, integration, and platform services.

Q: Why is customising the core a risk?
A: It makes upgrades hard and expensive because each upgrade must re-test and re-merge your changes.

Q: Monolithic suite versus composable: main trade-off?
A: Suite means tight integration but vendor lock-in; composable means flexibility but more interfaces to run.

@@ 3 | TOPIC | Deployment Models and Technical Architecture | On-premise, private cloud, public cloud and SaaS, plus environments and sizing | MUST
# Deployment Models and Technical Architecture

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
Choosing where to run an ERP is like choosing how to get a workshop: buy a building and hire guards (on-premise), rent a floor in a managed building (cloud hosting), or rent a bench in a shared makerspace where someone else maintains the machines (SaaS). The more you hand over, the less you control and the less you maintain.

## 2. How It Works
| Model | You manage | Vendor manages | Typical fit |
|---|---|---|---|
| On-premise | Hardware, OS, DB, ERP, backups, security | Nothing | Strict data residency, heavy customisation |
| Hosted / IaaS cloud | OS, DB, ERP, backups | Hardware, data centre | Lift and shift of existing ERP |
| PaaS-based | ERP and data | Runtime, DB engine | Teams with moderate DevOps skill |
| SaaS | Configuration, data, users | Everything else | Standard processes, fast start |

Questions that drive the choice:
- **Data residency and regulation.** Some Bangladesh financial and government customers expect data in the country (verify the current rule for your sector).
- **Connectivity.** Factory floors with unreliable internet need local resilience or offline modes.
- **Customisation depth.** SaaS limits what you can change; that is often a feature, not a bug.
- **Total cost.** Compare 5-year cost including staff, licences, hardware refresh and downtime, not only the first-year bill.

**Environments.** A mature setup has at least: Development, Test/QA, UAT (user acceptance), Training, and Production. Data is copied downwards only after masking personal data. Changes travel upward through a controlled pipeline.

**Sizing and resilience.** Estimate concurrent users, transactions per day, database growth per year and report load. Decide targets for **RPO** (how much data you can lose) and **RTO** (how long you can be down).

```mermaid
flowchart LR
    DEV["Development"] --> QA["Test / QA"]
    QA --> UAT["UAT"]
    UAT --> PROD["Production"]
    PROD -. "masked copy" .-> TRN["Training"]
```

## 3. Worked Example
Meghna Foods compares two options for 150 users:

- Option A: on-premise Odoo on two servers. Cost: hardware, a DBA, backup tape, power backup.
- Option B: hosted Odoo on cloud VMs with managed PostgreSQL and daily off-site backup.

Decision matrix (1 = poor, 5 = good):

| Criterion (weight) | A | B |
|---|---|---|
| Control (2) | 5 | 3 |
| Speed to start (3) | 2 | 4 |
| Staff needed (3) | 2 | 4 |
| Resilience (3) | 3 | 4 |

Weighted score: A = 5x2 + 2x3 + 2x3 + 3x3 = 31. B = 3x2 + 4x3 + 4x3 + 4x3 = 42. Option B wins unless a regulation forbids it. Set RPO = 15 minutes (WAL archiving) and RTO = 4 hours.

## 4. Pitfalls
- **Only one environment.** Testing in production corrupts real data. Keep at least test and production separate.
- **Copying production data to test unmasked.** It leaks salaries and customer details. Mask or scramble.
- **Ignoring backup restore tests.** A backup that was never restored is a hope. Schedule restore drills.
- **Choosing SaaS then demanding unlimited customisation.** The two conflict; decide which wins.
- **Forgetting licence and integration costs of cloud.** Network egress and API limits can surprise you.

## 5. Try It
1. Define RPO and RTO for Meghna Foods' production database and suggest a technique for each.
2. Name three reasons a factory might keep a local system next to a cloud ERP.

<details><summary>Answer</summary>

1. RPO 15 minutes via continuous WAL archiving to another site; RTO 4 hours via a warm standby or scripted rebuild from backup.
2. Unreliable internet, real-time machine integration (weighing scales, PLCs), and legal or latency constraints.
</details>

## 6. Recall
Q: What do RPO and RTO mean?
A: RPO is the maximum acceptable data loss measured in time; RTO is the maximum acceptable downtime.

Q: Which deployment model gives the least customisation freedom?
A: SaaS.

Q: Why mask data when copying production to test?
A: To avoid exposing personal and confidential data to people and systems that should not see it.

Q: List the usual ERP environments.
A: Development, test/QA, UAT, training, production.

@@ 2 | MODULE | Business processes and modelling | The end-to-end cycles every ERP supports and how to draw them | MUST
# Business processes and modelling

**Shared analogy: a subway map.** A subway map does not show real distances. It shows lines, stations and interchanges so that passengers can plan a trip. A process model is the same: it simplifies a business so everyone can agree on the route.

Here we cover the four classic end-to-end cycles, how to model them, and how to capture the Meghna Foods landscape.

@@ 3 | TOPIC | End-to-End Business Cycles (O2C, P2P, R2R, M2S) | The four value chains that carry most ERP transactions | MUST
# End-to-End Business Cycles (O2C, P2P, R2R, M2S)

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
A company is like a river system. Money and goods flow in through purchasing, get transformed in the factory, flow out through sales, and the books record every drop. The end-to-end cycles are the main rivers; modules are just the towns along them.

## 2. How It Works
| Cycle | Full name | Typical steps | Main modules |
|---|---|---|---|
| O2C | Order to Cash | Quote, sales order, pick, ship, invoice, collect | CRM, Sales, Inventory, Finance |
| P2P | Procure to Pay | Requisition, PO, receipt, vendor bill, payment | Purchasing, Inventory, Finance |
| M2S | Make to Stock (or Plan to Produce) | Forecast, MRP, work order, production, quality, stock | Manufacturing, Inventory |
| R2R | Record to Report | Journals, close, consolidate, report | Finance |
| H2R | Hire to Retire | Recruit, onboard, attendance, payroll, exit | HR, Payroll |

Cycles touch each other. Production consumes goods bought in P2P and produces goods sold in O2C; both feed R2R.

**Where accounting happens.** Every cycle posts to the ledger at defined **trigger events**: goods receipt, delivery, invoice, payment, production completion. Architects document these triggers as a **posting matrix** so finance and operations agree.

**Control points** are the places where approval or validation is required: credit check before shipping, three-way match (PO, receipt, bill) before paying, period lock at month-end.

```mermaid
flowchart LR
    SUP["Supplier"] --> P2P["P2P"]
    P2P --> STK[("Stock")]
    STK --> M2S["Manufacturing"]
    M2S --> STK
    STK --> O2C["O2C"]
    O2C --> CUS["Customer"]
    P2P --> R2R["R2R: ledger and reports"]
    M2S --> R2R
    O2C --> R2R
```

## 3. Worked Example
Meghna Foods P2P for 10,000 kg of sugar at BDT 110 per kg:

| Event | Document | Accounting entry (BDT) |
|---|---|---|
| Receive goods | Goods receipt | Dr Inventory 1,100,000 / Cr Goods Received Not Invoiced 1,100,000 |
| Supplier bill | Vendor bill | Dr Goods Received Not Invoiced 1,100,000 / Cr Accounts Payable 1,100,000 |
| Pay | Payment | Dr Accounts Payable 1,100,000 / Cr Bank 1,100,000 |

Three-way match compares PO quantity (10,000), receipt quantity (10,000) and bill quantity (10,000) and price. If the bill said 10,500 kg, the system blocks payment until resolved. VAT and advance income tax rules are Bangladesh-specific (verify with finance team).

## 4. Pitfalls
- **Modelling by department instead of by cycle.** Handoffs between departments are where errors hide; follow the document across departments.
- **Missing the posting triggers.** If finance does not know when inventory hits the ledger, month-end will not reconcile.
- **Skipping exception paths.** Returns, cancellations, partial deliveries are common; model them.
- **Leaving out R2R.** Consolidation and reporting needs shape master data from day one.

## 5. Try It
1. Write the O2C steps for a Meghna Foods export order and mark two control points.
2. Draw the accounting entries for delivery plus invoice of a BDT 500,000 sale with cost BDT 320,000 (ignore VAT).

<details><summary>Answer</summary>

1. Quote, export order, credit/LC check (control), pick, ship, export documents, invoice, collection; second control: shipment release after LC verification.
2. Delivery: Dr COGS 320,000 / Cr Inventory 320,000. Invoice: Dr Receivable 500,000 / Cr Revenue 500,000.
</details>

## 6. Recall
Q: What does O2C stand for and what ends it?
A: Order to Cash; it ends when the customer's payment is collected and reconciled.

Q: What is a three-way match?
A: Comparing purchase order, goods receipt and vendor bill before approving payment.

Q: What is a posting trigger?
A: An event, such as goods receipt or invoice, at which the system creates ledger entries.

Q: Which cycle produces the financial statements?
A: Record to Report (R2R).

@@ 3 | TOPIC | Business Process Modelling for ERP | Levels of process detail, modelling notations and what to capture per process | MUST
# Business Process Modelling for ERP

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
Building a house needs a city map, a floor plan and a wiring diagram. You would never use only one. Process modelling for ERP also works at levels: a company map of processes, a flow of each process, and a step-by-step instruction of each task.

## 2. How It Works
**Three levels of detail** (often called L1, L2, L3):

| Level | Shows | Audience | Example |
|---|---|---|---|
| L1 Process map | Process groups and how they relate | Executives | Sell, Make, Buy, Finance |
| L2 Process flow | Steps, roles, decisions, documents | Process owners | Order to Cash flow |
| L3 Work instruction / system steps | Screens, fields, rules | Key users, consultants | Create sales order, set payment term |

**Notations.** BPMN 2.0 is the most common standard (see the Business Analysis plan for depth). Simple swimlane flowcharts are fine for ERP discovery workshops. Event-driven process chains (EPC) appear in SAP-world projects.

**What to capture for each L2 process:**
- Trigger and end event
- Roles and systems (swimlanes)
- Documents and master data used
- Business rules and approval limits
- Volumes (orders per day) and exceptions
- Reports and KPIs needed
- Compliance requirements (tax, audit)

**Modelling for ERP is two-sided.** First "as-is" (what happens today), then "to-be" (how it will run in the ERP). The gap between them is the work of the project. Each to-be step is marked as **standard** (ERP does it out of the box), **configured** or **custom**.

```mermaid
flowchart LR
    A["Order received"] --> B{"Credit OK?"}
    B -- "Yes" --> C["Confirm order"]
    B -- "No" --> D["Escalate to finance"]
    D --> C
    C --> E["Deliver and invoice"]
```

## 3. Worked Example
Meghna Foods L1 map: **Plan, Buy, Make, Sell, Deliver, Finance, People**. For "Sell" we drill into L2 "Domestic order to cash". The workshop with sales and finance reveals:

- Orders arrive by phone, WhatsApp and a field-sales app.
- Credit limit is checked by the finance manager by phone.
- Discounts above 5 percent need a director's approval, done on paper.

To-be decisions: all orders enter through one sales order screen; credit limit is a system rule; discount approvals are a configured workflow. Each decision is tagged: order screen (standard), credit rule (configured), field-sales app sync (custom integration). This tagging directly produces the fit-gap list used in later phases.

## 4. Pitfalls
- **Modelling at too fine a level too early.** L3 for every process wastes weeks. Detail only the processes that carry risk or differ from standard.
- **Interviewing only managers.** Clerks know the workarounds. Walk the floor.
- **Modelling the as-is without questioning it.** Do not automate a bad process.
- **Models nobody maintains.** Keep one repository with an owner and a version number.

## 5. Try It
1. Choose "goods receipt of raw material" and list the information you must capture at L2.
2. Mark each to-be step "standard", "configured" or "custom" for the Meghna discount approval.

<details><summary>Answer</summary>

1. Trigger (truck arrives), roles (gate, store, QC), documents (PO, challan, QC report), rules (tolerance on quantity), volumes (trucks per day), exceptions (rejections).
2. Discount field is standard; threshold and approver are configured; a WhatsApp approval is custom and probably should be dropped.
</details>

## 6. Recall
Q: What are the three common levels of process detail?
A: L1 process map, L2 process flow, L3 work instruction or system steps.

Q: What is the difference between as-is and to-be?
A: As-is is how work happens today; to-be is the designed future process in the ERP.

Q: Why tag each to-be step standard, configured or custom?
A: It exposes gaps and cost drivers and feeds directly into the fit-gap analysis.

Q: Which notation is the common standard for process models?
A: BPMN 2.0.

@@ 3 | TOPIC | Meghna Foods: Landscape, Scope and Requirements | Setting up the running example: current systems, entities, scope and success criteria | MUST
# Meghna Foods: Landscape, Scope and Requirements

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
Before renovating a house you walk through it with a notebook: which walls are load-bearing, which wires are old, who lives where. An ERP project starts the same way, with a **landscape survey**: what systems exist, what the business wants, and what is out of scope.

## 2. How It Works
A scoping document answers six questions:

1. **Who**: legal entities, plants, warehouses, user groups.
2. **What**: processes in scope (L1 and L2 list).
3. **Where**: sites and countries, languages, currencies.
4. **Which systems**: current systems and what happens to each (replace, keep, integrate, retire).
5. **Why**: business drivers and measurable success criteria.
6. **Constraints**: budget, deadline, regulation, skills.

**Current-state systems inventory** is a table: system, owner, purpose, data held, interfaces, retire or keep. **Non-functional baselines** (users, transaction volumes, uptime) are recorded too.

**Requirements** are written as testable statements and prioritised (MoSCoW: Must, Should, Could, Won't). Good scoping records what is **out of scope** explicitly, otherwise it returns as a surprise.

```mermaid
mindmap
  root((Meghna Foods ERP))
    Entities
      Meghna Manufacturing
      Meghna Distribution
      Meghna Exports
    Currencies
      BDT
      USD
      EUR
    Processes
      Order to cash
      Procure to pay
      Production
      Record to report
```

## 3. Worked Example
Meghna Foods survey results:

| System | Purpose | Decision |
|---|---|---|
| Tally accounting (separate per entity) | Books | Replace by ERP finance |
| Excel production plans | Planning | Replace by ERP MRP |
| Custom field-sales Android app | Order capture | Keep and integrate |
| Biometric attendance device | Time data | Keep and integrate |
| Bank portals | Payments | Keep, add file exchange |

Scope: 3 entities, 2 plants (Gazipur and Narayanganj), 6 warehouses, 320 users. Success criteria: month-end close in 5 working days (from 15), stock accuracy of 98 percent, one consolidated group report. Out of scope for Wave 1: HR recruitment and e-commerce. The scope statement is signed by the steering committee so later change requests have a baseline.

## 4. Pitfalls
- **Vague success criteria** ("better visibility"). Use measurable targets and a baseline.
- **Forgetting small systems.** Excel and WhatsApp carry real business logic; list them.
- **No out-of-scope list.** Add it and get it signed.
- **Scope set before understanding data quality.** If item master is a mess, migration effort will blow the plan.

## 5. Try It
1. Write three measurable success criteria for a retail ERP rollout.
2. List five fields of a systems-inventory table.

<details><summary>Answer</summary>

1. Example: daily stock count variance below 2 percent; invoice issued within 4 hours of delivery; month-end close within 5 days.
2. System name, owner, purpose, data held, interfaces, retire or keep decision (also volumes, technology).
</details>

## 6. Recall
Q: What does a systems inventory record?
A: For each existing system: owner, purpose, data, interfaces, and whether it is replaced, kept or integrated.

Q: Why list out-of-scope items?
A: To prevent silent scope creep and set a baseline for change requests.

Q: What does MoSCoW stand for?
A: Must, Should, Could, Won't.

Q: What makes a success criterion good?
A: It is measurable, has a baseline and a target.
