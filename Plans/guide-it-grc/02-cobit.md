@@ 1 | MODULE | Phase 2 — COBIT | The governance framework for enterprise IT: principles, goals cascade, objectives, capability |
# Phase 2: COBIT

COBIT is a framework for the governance and management of enterprise information and technology, published by ISACA. The current generation is COBIT 2019 (verify current version). It does not tell you how to run a help desk or write code; it tells you what to govern, what outcomes to aim at and how mature each process is.

For Jamuna Bank Tech, COBIT is the umbrella: ITIL describes service practices, ISO 27001 describes the security management system, and COBIT connects them to board-level goals.

```mermaid
flowchart LR
    A["Stakeholder needs"] --> B["Enterprise goals"]
    B --> C["Alignment goals"]
    C --> D["Governance and management objectives"]
    D --> E["Capability and performance"]
```

@@ 2 | MODULE | COBIT 2019 essentials | Principles, the goals cascade, objectives and capability levels | MUST
# COBIT 2019 essentials

These four topics walk through COBIT in the order you would use it: understand the governance system and principles, translate stakeholder needs through the goals cascade, learn the objective domains, then measure capability and tailor the system.

@@ 3 | TOPIC | COBIT governance system and principles | Six principles of a governance system and three principles of a framework | MUST
# COBIT governance system and principles

## 1. In Simple Words

**Analogy: building a house to a brief.** The family's needs (space, budget, safety) come first. An architect translates them into rooms, then builders follow standard practices, and an inspector checks the result. COBIT is the architect's pattern book for IT: start from needs, derive goals, apply practices, check capability.

## 2. How It Works

COBIT 2019 (verify current version) describes a **governance system** built from components, guided by two sets of principles.

**Principles for a governance system:**
1. Provide stakeholder value.
2. Holistic approach (components work together).
3. Dynamic governance system (adapt when factors change).
4. Governance distinct from management.
5. Tailored to enterprise needs.
6. End-to-end governance system (covers the whole enterprise, not just the IT department).

**Principles for a governance framework:** based on a conceptual model, open and flexible, aligned to major standards.

**Components** of the system: processes; organisational structures; principles, policies and frameworks; information; culture, ethics and behaviour; people, skills and competencies; services, infrastructure and applications.

**Design factors** drive tailoring: enterprise strategy, goals, risk profile, IT-related issues, threat landscape, compliance requirements, role of IT, sourcing model, IT implementation methods, technology adoption strategy, enterprise size.

| Design factor | JBT value | Effect |
|---|---|---|
| Compliance requirements | High (regulated bank) | Prioritise audit and security objectives |
| Threat landscape | High (financial fraud) | Strong security and risk objectives |
| Role of IT | Strategic | Weight value and innovation objectives |
| Sourcing | Mixed (vendors plus in-house) | Strong supplier management |

Think of components as a seven-legged table: if the culture leg is missing, the best process leg still wobbles.

## 3. Worked Example

JBT's CIO wants to show the board why the governance system must emphasise security and compliance. She scores two design factors on a simple 1 to 5 scale (a practical shortcut, not an official COBIT worksheet):

| Factor | Score |
|---|---|
| Compliance | 5 |
| Threat landscape | 5 |
| Agility need | 3 |
| Cost pressure | 4 |

High scores in compliance and threat landscape justify high target capability on security and assurance objectives; the moderate agility score justifies a lighter target on innovation objectives. The board accepts the focus list: security, risk, supplier management, change. The rest are kept at baseline.

## 4. Pitfalls

- **Adopting every objective.** COBIT is a toolkit; tailor with design factors.
- **Confusing COBIT with a process manual.** It does not give step-by-step procedures; combine with ITIL or ISO practice.
- **Ignoring non-process components.** Culture and structures often decide success.
- **Treating the version as fixed.** Check ISACA for the current publication set.
- **IT-only scope.** COBIT is enterprise-wide; business ownership is required.

## 5. Try It

1. List the seven component types and one example of each in your organisation.
2. Score your own organisation on four design factors and note which governance objectives that points to.

<details><summary>Answer</summary>
Example components: process (change management), structure (CAB), policy (access policy), information (risk register), culture (blameless reviews), people (security skills), services and infrastructure (monitoring platform). Scores are a judgement; defend each with one fact.
</details>

## 6. Recall

Q: What is the difference between COBIT governance and management?
A: Governance evaluates, directs and monitors; management plans, builds, runs and monitors activities.

Q: What are design factors for?
A: To tailor the governance system to the enterprise's strategy, risk, compliance and size.

Q: Name three COBIT governance system components.
A: Processes, organisational structures, and policies (others include information, culture, people, and services and infrastructure).

@@ 3 | TOPIC | Goals cascade and stakeholder needs | From stakeholder drivers to enterprise goals, alignment goals and objectives | MUST
# Goals cascade and stakeholder needs

## 1. In Simple Words

**Analogy: a restaurant's menu planning.** Customers want tasty, affordable food (needs). The owner turns that into business goals (margin, reputation). The head chef turns those into kitchen goals (consistent quality, less waste), which dictate which stations and routines get attention. Each step narrows the one above it.

## 2. How It Works

The **goals cascade** translates what stakeholders want into what IT must focus on:

1. **Stakeholder drivers and needs** (regulation, competition, technology change).
2. **Enterprise goals** (for example customer experience, financial transparency, compliance).
3. **Alignment goals** (IT-related goals such as security of information, delivery of IT services in line with business needs).
4. **Governance and management objectives** that realise those alignment goals.

COBIT publishes mapping tables between the levels (verify the current tables in the official guide). The mapping marks each pair as primary (P) or secondary (S), so you can select objectives mechanically.

Method:
- Interview stakeholders; list drivers.
- Rate enterprise goals by importance.
- Look up primary mappings to alignment goals and objectives.
- Sum importance to rank objectives.

```mermaid
flowchart TB
    N["Need: regulator demands resilient payments"] --> E["Enterprise goal: business continuity and service availability"]
    E --> A["Alignment goal: IT service availability and security"]
    A --> O1["Objective: managed continuity"]
    A --> O2["Objective: managed security"]
    A --> O3["Objective: managed availability and capacity"]
```

Cascade logic is a funnel: many needs become a few enterprise goals, then a manageable list of objectives to improve first.

## 3. Worked Example

JBT drivers: (a) a payments outage last Eid cost BDT 18 million in lost fees and reputation, (b) the regulator has asked for a DR test, (c) the board wants mobile wallet growth.

| Enterprise goal | Importance 1-5 |
|---|---|
| Service availability | 5 |
| Regulatory compliance | 5 |
| Growth and innovation | 4 |
| Cost optimisation | 2 |

Apply a simple weighting (our own scoring; COBIT does not mandate this arithmetic): each objective gets the sum of importance for goals where it is primary.

| Objective | Goals mapped | Score |
|---|---|---|
| Managed continuity | Availability (5) + Compliance (5) | 10 |
| Managed security | Compliance (5) + Availability (5) | 10 |
| Managed innovation | Growth (4) | 4 |
| Managed cost | Cost (2) | 2 |

Priority list: continuity and security first. This gives the board a reasoned answer to "why these first?".

## 4. Pitfalls

- **Skipping stakeholder interviews.** Without them the cascade is the IT team's opinion.
- **Treating mapping as maths truth.** It is a structured starting point; apply judgement.
- **Too many priorities.** Pick five to eight objectives.
- **Not revisiting.** Re-run yearly or after a major event.
- **Mixed up levels.** Enterprise goals are business outcomes, not IT activities.

## 5. Try It

1. Take one business driver at your organisation and trace it down to two IT objectives.
2. Defend why one enterprise goal ranks lower than another.

<details><summary>Answer</summary>
A trace such as "fraud losses rising, then enterprise goal of risk management, then alignment goal of information security, then security and risk objectives" is acceptable. The ranking defence should cite a number, a regulator letter or a board decision.
</details>

## 6. Recall

Q: What are the levels of the COBIT goals cascade?
A: Stakeholder needs, enterprise goals, alignment goals, then governance and management objectives.

Q: Why use a goals cascade?
A: To link IT priorities to business needs transparently and to select objectives on evidence.

Q: Is the mapping score in the worked example official COBIT arithmetic?
A: No, it is a simple illustrative weighting; the official mapping tables should be used and adjusted by judgement.

@@ 3 | TOPIC | Governance and management objectives | The five domains EDM, APO, BAI, DSS and MEA | MUST
# Governance and management objectives

## 1. In Simple Words

**Analogy: a company org chart for processes.** Instead of departments, COBIT lists the jobs IT must do well, grouped into families: the board's oversight, planning, building, running and checking.

## 2. How It Works

COBIT 2019 groups 40 objectives into five domains (verify current version for exact list and codes):

| Domain | Type | Focus | Example objectives |
|---|---|---|---|
| EDM: Evaluate, Direct, Monitor | Governance | Board-level oversight | Benefits delivery, risk optimisation, resource optimisation |
| APO: Align, Plan, Organise | Management | Strategy, architecture, budget, vendors, risk, security | Managed strategy, managed risk, managed security, managed vendors |
| BAI: Build, Acquire, Implement | Management | Projects, requirements, changes, knowledge | Managed programmes, managed change, managed configuration |
| DSS: Deliver, Service, Support | Management | Operations, incidents, continuity | Managed operations, incidents, continuity, security services |
| MEA: Monitor, Evaluate, Assess | Management | Performance, internal control, compliance | Managed performance, managed assurance |

Each objective is described through components: a purpose, practices with activities, related metrics, inputs and outputs, roles (RACI), policies, skills, culture and linked guidance. Practices are numbered (for example a code pattern of domain, objective number, practice number) so audits can cite them.

Relation to other frameworks: ITIL 4 practices map mostly into DSS and BAI, ISO 27001 maps into APO security and DSS security services, and COSO-style internal controls map into MEA.

| JBT problem | Domain | Objective type |
|---|---|---|
| Board lacks IT risk reports | EDM | Risk optimisation |
| No vendor risk process | APO | Managed vendors |
| Releases break production | BAI | Managed change |
| Slow incident recovery | DSS | Managed incidents |
| No audit of controls | MEA | Managed assurance |

## 3. Worked Example

JBT chooses its first 6 objectives from the cascade: security, continuity, change, incidents, vendors, assurance. A one-page register:

| Objective | Domain | Owner | Why now |
|---|---|---|---|
| Managed security | APO | CISO | Regulator and fraud |
| Managed continuity | DSS | Head of Infrastructure | Eid outage, DR test |
| Managed change | BAI | Release manager | 14 failed changes last year |
| Managed incidents | DSS | Service desk lead | Recovery too slow |
| Managed vendors | APO | Procurement lead | 12 critical vendors |
| Managed assurance | MEA | Head of internal control | Audit findings open |

Each objective gets a named owner and a target capability level, which the next topic explains.

## 4. Pitfalls

- **Memorising codes.** Understand the family logic first; look up codes in the guide.
- **Treating EDM as management.** EDM is the board's loop.
- **No owner per objective.** Assign an accountable executive.
- **Copying sample practices verbatim.** Convert them into your procedures.
- **Using an old edition.** Confirm the current publication.

## 5. Try It

1. Place five problems from your own IT department into domains.
2. For one, write purpose, two activities and one metric.

<details><summary>Answer</summary>
For example "no tested restore" belongs to DSS continuity; activities: define recovery objectives and run quarterly restore tests; metric: percentage of critical systems restored within target during test.
</details>

## 6. Recall

Q: Name the five COBIT 2019 domains.
A: EDM, APO, BAI, DSS and MEA.

Q: Which domain is governance and which are management?
A: EDM is governance; APO, BAI, DSS and MEA are management.

Q: Where would incident handling sit?
A: In DSS, Deliver Service and Support.

@@ 3 | TOPIC | Capability, performance and tailoring | Measuring process capability and setting target levels | SHOULD
# Capability, performance and tailoring

## 1. In Simple Words

**Analogy: belts in martial arts.** A white belt can do the moves sometimes; a black belt does them reliably, measurably and teaches others. You do not need every process at black belt; a bakery needs a master baker, not a master accountant. Capability levels say how well-established a process is, and tailoring says how good it needs to be.

## 2. How It Works

COBIT 2019 uses a capability scale from 0 to 5 for processes (verify current model: it is aligned to the ISO/IEC 33000 assessment family):

| Level | Meaning |
|---|---|
| 0 | Incomplete: process not implemented or fails its purpose |
| 1 | Performed: purpose achieved, informally |
| 2 | Managed: planned, monitored, work products controlled |
| 3 | Defined: standard process in use across the organisation |
| 4 | Predictable: measured and operates within limits |
| 5 | Optimising: continuously improved using data |

**Performance management** is a separate view, assessing outcomes with metrics (for example the percentage of changes that succeed).

Assessment steps: pick objectives, gather evidence (documents, interviews, tickets), rate each practice, aggregate to a level, compare to target, produce an improvement plan.

**Tailoring**: use design factors and focus areas (for example information security, DevOps, small and medium enterprise) to set targets. Higher risk objectives get higher targets.

```mermaid
flowchart LR
    A["Select objectives"] --> B["Assess current level"]
    B --> C["Set target level"]
    C --> D["Gap analysis"]
    D --> E["Improvement roadmap"]
    E --> B
```

## 3. Worked Example

JBT assessment results:

| Objective | Current | Target | Gap |
|---|---|---|---|
| Managed security | 2 | 4 | 2 |
| Managed continuity | 1 | 3 | 2 |
| Managed change | 2 | 3 | 1 |
| Managed incidents | 2 | 3 | 1 |
| Managed vendors | 1 | 3 | 2 |

Gap total = 2+2+1+1+2 = 8 level-steps. Roadmap: Q1 continuity (write the DR plan, run first test), Q2 vendors (inventory, tiering), Q3 security (metrics to reach level 4 need measured limits), Q4 change and incidents. The board sees movement as a heat map each quarter.

## 4. Pitfalls

- **Level inflation.** Rating by intent rather than evidence. Fix: require artefacts per practice.
- **Chasing level 5 everywhere.** Costly with no return; set targets by risk.
- **One-time assessment.** Capability decays; reassess yearly.
- **Confusing capability and performance.** A defined process can still perform badly.
- **Self-rating bias.** Use a second-line or external reviewer.

## 5. Try It

1. Rate one process you know (for example backup) from 0 to 5 and list evidence for each practice.
2. Decide a target and justify it by risk.

<details><summary>Answer</summary>
A backup job that runs but is never restore-tested is level 1 at best. Level 2 needs planned, monitored operation with tracked outputs. A justified target uses business impact: customer ledger backups deserve level 3 or 4.
</details>

## 6. Recall

Q: What is a COBIT capability level 2 process?
A: A managed process: planned, monitored and with controlled work products.

Q: Why tailor target levels?
A: Because the cost of high maturity is only worth it where risk and importance are high.

Q: Capability versus performance?
A: Capability is how well-established the process is; performance measures its actual outcomes with metrics.
