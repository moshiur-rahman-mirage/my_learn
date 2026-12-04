@@ 1 | MODULE | Phase 1 — Governance Foundations | What IT governance, risk and compliance mean, and the Jamuna Bank Tech running example |
# Phase 1: Governance Foundations

IT Governance, Risk and Compliance (GRC) is the discipline that makes sure technology serves the business, its risks are known and bounded, and its rules (laws, regulators, contracts, internal policies) are followed with evidence. You already build and run systems. GRC adds the layer above: who decides, who checks, and how you prove it.

The running example is **Jamuna Bank Tech**, the IT department of a fictional Bangladeshi fintech/bank. It runs a core banking system, a mobile wallet, card switching, an internet-banking portal and a data centre plus a disaster recovery site. About 180 staff, three regulators' worth of attention, and an internal audit team that reports to the board audit committee.

```mermaid
flowchart LR
    A["Governance vs management"] --> B["GRC and three lines"]
    B --> C["Jamuna Bank Tech context"]
    C --> D["COBIT"]
    D --> E["ITIL 4"]
    E --> F["ISO 27001"]
    F --> G["Risk and controls"]
    G --> H["Change governance"]
    H --> I["Capstone"]
```

**Note on versions:** standards change. Every standard here is marked "(verify current version)" where it matters. Treat edition years as a starting point and check the publisher before citing one in an audit.

@@ 2 | MODULE | Governance, risk and compliance basics | Vocabulary and structure shared by every framework later in the plan | MUST
# Governance, risk and compliance basics

Frameworks differ in vocabulary but share a skeleton: someone accountable sets direction, someone manages delivery, someone independent checks. These three topics build that skeleton so the later frameworks (COBIT, ITIL, ISO 27001) slot into it instead of feeling like separate worlds.

You will learn the difference between governing and managing, how GRC fits together, the three lines model for assurance, and the regulatory and business setting of Jamuna Bank Tech.

@@ 3 | TOPIC | IT governance versus IT management | Who directs, who runs, and why the distinction matters | MUST
# IT governance versus IT management

## 1. In Simple Words

**Analogy: a ship.** The owners and the board decide the destination, how much fuel money to spend and how much storm risk is acceptable. The captain and crew steer, maintain the engine and handle the day. If the captain also chooses the destination and audits their own log, nobody can tell whether the voyage serves the owners.

| Ship | IT |
|---|---|
| Owners and board | Board and executives |
| Choosing the destination and risk appetite | Governance: evaluate, direct, monitor |
| Captain and crew | IT management: plan, build, run, monitor |
| Ship's log | Reports, metrics, evidence |

**IT governance** ensures IT delivers value, within acceptable risk, using resources wisely. **IT management** carries out the activities that achieve it.

## 2. How It Works

A common way to state it (used by COBIT) is that governance has three verbs: **Evaluate** options and needs, **Direct** through priorities and policies, **Monitor** performance and compliance. Management has four areas: **Align/Plan/Organise, Build/Acquire/Implement, Deliver/Service/Support, Monitor/Evaluate/Assess.** Governance sets the "what and why"; management does the "how".

Five themes recur in IT governance writing: strategic alignment, value delivery, risk management, resource management, performance measurement.

| Question | Governance answers | Management answers |
|---|---|---|
| Which projects get funded? | Investment criteria and portfolio priorities | Business cases, project plans |
| How much risk is acceptable? | Risk appetite statement | Controls and treatment plans |
| Is IT delivering? | Review of KPIs against goals | Producing those KPIs |
| Who is accountable? | Roles, committees, decision rights | Day-to-day ownership |

Typical governance bodies at a bank: board IT committee (or board risk committee), an IT steering committee of executives, an architecture review board, and a change advisory board lower down. Decision rights matter most: who may approve a new vendor, accept a risk, or waive a policy. Written down, they stop disputes later.

## 3. Worked Example

Jamuna Bank Tech's CIO proposes migrating the core banking system to a new vendor, cost BDT 450 million over three years.

1. **Evaluate:** the IT steering committee reviews options (stay, upgrade, replace), the business case and the migration risk.
2. **Direct:** the board IT committee approves the budget, sets conditions (no go-live during Eid peak, regulator notification) and names the CIO accountable.
3. **Monitor:** quarterly, the committee receives milestones, spend versus plan and top risks. The internal auditor reviews the programme independently.

The CIO and the programme director **manage** (plan, vendor contracts, testing). The committee **governs** (approves, steers, checks). Note that the CIO takes part in committees but does not alone approve their own programme budget.

## 4. Pitfalls

- **Treating governance as paperwork.** Policies nobody reads do not govern. Tie each policy to a decision right and a metric.
- **Mixing roles.** When the same person sets policy, runs it and audits it, no one can trust the result. Separate them.
- **Governance only at the top.** Directions must cascade into team practices (change process, access reviews), or they stay slides.
- **Copying a framework wholesale.** Tailor to size and risk; a 180-person department does not need every COBIT objective at full capability.
- **No metrics.** "Monitor" requires measurable goals, so choose a few KPIs per goal.

## 5. Try It

1. List five decisions at your own organisation that are governance decisions and five that are management decisions.
2. Draw who approves a BDT 5 million vendor contract where you work. Is the approval independent of the requester?

<details><summary>Answer</summary>
Governance examples: risk appetite, annual IT budget, major vendor selection, policy approval, priority between competing programmes. Management examples: sprint plans, patching schedule, ticket handling, server sizing, test execution. For question 2, a sound chain has requester, budget owner, procurement and an approver above the requester's line; if the requester can approve alone, that is a control gap.
</details>

## 6. Recall

Q: What are the three governance verbs in COBIT language?
A: Evaluate, Direct and Monitor.

Q: What is the essential difference between governance and management?
A: Governance decides direction and checks results; management plans and runs activities to achieve that direction.

Q: Name two reasons to separate governing, managing and auditing roles.
A: To avoid conflicts of interest and to give independent assurance that results are reliable.

@@ 3 | TOPIC | GRC and the three lines model | How governance, risk and compliance fit together, and who assures what | MUST
# GRC and the three lines model

## 1. In Simple Words

**Analogy: a hospital.** Doctors and nurses treat patients and manage risk at the bedside. A quality and infection-control office sets rules and watches trends. An external inspector checks both independently and reports to the hospital's trustees. Each layer has a different job and a different level of independence.

GRC is three ideas managed together instead of in three silos: **governance** (direction and accountability), **risk** (what could stop us reaching goals) and **compliance** (meeting rules we must or choose to follow).

## 2. How It Works

The **three lines model** (published by the Institute of Internal Auditors; verify current version) describes:

| Line | Who | Role |
|---|---|---|
| Governing body | Board, audit committee | Sets direction, owns accountability, oversees |
| First line | Operational teams, IT delivery and operations | Own and manage risk, run controls |
| Second line | Risk, compliance, information security officer | Advise, monitor, challenge, set frameworks |
| Third line | Internal audit | Independent assurance to the governing body |
| External | Regulator, external auditor, certification body | Independent outside assurance |

Key properties: the first line **owns** risk; the second line **supports and challenges** but is not the owner; the third line stays independent and does not design controls it later audits.

GRC tooling (spreadsheet or platform) usually holds: a risk register, a control library mapped to many frameworks, policy documents, audit findings and action tracking, and evidence. The big benefit is **map once, comply many**: a single control (for example quarterly access review) satisfies an ISO 27001 control, a COBIT objective and a regulator requirement at the same time.

```mermaid
flowchart TB
    B["Board and audit committee"] --> L1["First line: IT operations and delivery"]
    B --> L2["Second line: risk, compliance, InfoSec"]
    B --> L3["Third line: internal audit"]
    L1 --- L2
    L3 -.->|"independent assurance"| B
    EXT["Regulator and external auditor"] -.-> B
```

## 3. Worked Example

Control: **quarterly review of privileged database accounts** at Jamuna Bank Tech.

- First line: the DBA team lead lists privileged accounts and removes those no longer needed, and keeps the signed review as evidence.
- Second line: the information security officer samples reviews each quarter, tracks completion in the GRC register and reports the exceptions rate.
- Third line: internal audit tests the control annually, checking that the review is complete, timely and that removals really happened in the system.

The one control is mapped to ISO 27001 access rights review, COBIT security-management objectives and the central bank's ICT security expectations (verify exact reference with the regulator's current guideline).

## 4. Pitfalls

- **Second line doing the first line's work.** If compliance runs the control, ownership gets lost. Fix: the business owner operates; compliance monitors.
- **Audit designing controls.** It destroys independence. Fix: audit recommends outcomes, management designs.
- **Duplicate control sets per framework.** Fix: one control library with mappings.
- **Compliance as a yearly scramble.** Fix: collect evidence continuously as a by-product of operations.
- **Confusing compliance with security.** A company can be compliant and still breached. Use compliance as a floor.

## 5. Try It

1. Place these in the correct line: patch deployment, risk-register challenge, annual ITGC audit, board approval of risk appetite.
2. Choose one control at your workplace and write who is its first-line owner and second-line monitor.

<details><summary>Answer</summary>
Patch deployment: first line. Risk-register challenge: second line. Annual ITGC audit: third line. Approval of risk appetite: governing body. For question 2, there should be exactly one named operational owner; if you cannot name one, the control has no real owner.
</details>

## 6. Recall

Q: What does the first line of the three lines model do?
A: It owns and manages risk and operates the controls.

Q: Why must internal audit stay independent?
A: So it can give objective assurance to the board without auditing its own design work.

Q: What does "map once, comply many" mean?
A: One well-defined control is mapped to several frameworks so a single piece of evidence satisfies all of them.

@@ 3 | TOPIC | Jamuna Bank Tech and its regulatory landscape | The running example, its assets, obligations and compliance drivers | MUST
# Jamuna Bank Tech and its regulatory landscape

## 1. In Simple Words

**Analogy: a city with several police forces.** A bank's IT department answers to the central bank, the tax authority, card networks, its own auditors and data law, each with different rules and different visits. Knowing who can ask what, and when, is half the job.

This topic sets up the fictional organisation used in every later topic and explains how to build an inventory of obligations.

## 2. How It Works

**Jamuna Bank Tech (JBT)** profile:

| Item | Detail |
|---|---|
| Core systems | Core banking (Java, PostgreSQL), mobile wallet, internet banking, card switch, payment gateway |
| Sites | Primary data centre in Dhaka, DR site elsewhere, cloud for non-critical analytics |
| People | About 180 IT staff, 12 vendors, a 6-person security team |
| Governance | Board IT committee, IT steering committee, CAB, internal audit |
| Crown jewels | Customer data, ledger integrity, payment availability |

**Obligations register.** The first GRC deliverable is a table of every external and internal requirement, who owns it, and how you prove it.

| Source | Type | Example topic | Verify |
|---|---|---|---|
| Central bank ICT security guidelines | Regulatory | Access control, DR, audit, outsourcing | Check current Bangladesh Bank guideline and edition |
| Payment card standard (PCI DSS) | Contractual | Card data protection | Verify current version |
| ISO 27001 | Voluntary certification | ISMS | Verify current version |
| Data protection law | Statutory | Personal data handling | Verify status and scope of Bangladesh law |
| Tax and VAT rules | Statutory | Records retention | Check with legal |
| Internal policies | Internal | Acceptable use, change policy | Own |

I am not asserting the content of specific Bangladeshi regulations; in practice you obtain the current text from the regulator and have legal counsel confirm applicability.

Steps to build the register: gather sources, break each into discrete requirements, assign an owner, map to controls, define evidence and review frequency, and re-check on regulator updates.

```mermaid
flowchart LR
    S["Sources: law, regulator, contracts"] --> R["Discrete requirements"]
    R --> O["Owner and control"]
    O --> E["Evidence and review date"]
    E --> A["Audit and reporting"]
```

## 3. Worked Example

A requirement is read as: "the bank must be able to restore critical systems within a defined time after a disaster, and test it." JBT turns it into:

- Requirement ID R-014: critical system recovery capability.
- Owner: Head of Infrastructure.
- Control: DR failover test twice a year for core banking, with a recovery time objective of 4 hours (JBT's own target, set by its business impact analysis).
- Evidence: test plan, timestamps from the run, signed result.
- Review: after each test and when the regulator updates guidance.

If the last test took 6 hours, the gap is raised as a finding with a remediation date, not hidden.

## 4. Pitfalls

- **Assuming a law applies.** Scope depends on facts; confirm with legal.
- **Register without owners.** Requirements without a named owner are never done.
- **Reading the headline only.** Regulators' detail sits in the numbered clauses.
- **Outdated sources.** Fix with a periodic review date on the register.
- **Forgetting contracts.** Card network and customer contracts bind you too.

## 5. Try It

1. Pick three obligations for a system you run and write owner, control and evidence for each.
2. Which obligation in your register has no test evidence yet?

<details><summary>Answer</summary>
A good entry has a short ID, a plain-language statement, a named person, one repeatable control and an artefact that an outsider can inspect. Any obligation without such an artefact is an audit risk.
</details>

## 6. Recall

Q: What is an obligations register?
A: A list of every legal, regulatory, contractual and internal requirement with an owner, a control and evidence.

Q: Why should you obtain regulator text directly?
A: Summaries and memory go stale; the current official text and its edition are what auditors check.

Q: What turns a requirement into something auditable?
A: A defined control plus repeatable evidence.
