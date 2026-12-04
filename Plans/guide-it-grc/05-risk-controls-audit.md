@@ 1 | MODULE | Phase 5 — IT Risk, Internal Controls and Audit | Managing risk, designing and testing controls, and facing auditors |
# Phase 5: IT Risk, Internal Controls and Audit

Frameworks tell you what good looks like; risk management tells you where to spend limited effort; controls turn decisions into repeatable safeguards; audit tests whether they work. This phase is the core of daily GRC work for a technical lead: build a risk register people actually use, design controls an auditor can test, and respond to findings without drama.

Jamuna Bank Tech runs a quarterly risk committee, an annual ITGC (IT general controls) audit by internal audit, and an external audit of financial reporting systems. You will build the artefacts those meetings need.

```mermaid
flowchart LR
    A["Risk fundamentals"] --> B["Risk register and quantification"]
    B --> C["Treatment and KRIs"]
    C --> D["Controls and ITGC"]
    D --> E["Audit process"]
    E --> F["Third party and continuity"]
```

@@ 2 | MODULE | IT risk management | Concepts, scoring, quantification, treatment and indicators | MUST
# IT risk management

Three topics: the vocabulary and process of risk management (ISO 31000 style), a register with qualitative and quantitative scoring, and treatment with key risk indicators that keep the register alive between reviews.

@@ 3 | TOPIC | Risk concepts and the risk process | Threat, vulnerability, asset, likelihood, impact, appetite | MUST
# Risk concepts and the risk process

## 1. In Simple Words

**Analogy: crossing a river.** The river is the threat. A rotten plank is the vulnerability. The thing you carry (your laptop, your child) is the asset. Risk is the chance you fall in times how badly it hurts. Appetite is how wet you are willing to get for a shortcut.

## 2. How It Works

Core terms:

| Term | Meaning |
|---|---|
| Asset | Anything of value: data, system, service, reputation |
| Threat | Something that can cause harm (attacker, outage, flood, error) |
| Vulnerability | Weakness that a threat can exploit |
| Likelihood | Chance an event occurs in a period |
| Impact | Consequence if it occurs (money, regulatory, safety, reputation) |
| Risk | Effect of uncertainty on objectives: likelihood combined with impact |
| Inherent risk | Before controls |
| Residual risk | After controls |
| Risk appetite | Amount of risk the board is willing to pursue for objectives |
| Risk tolerance | Acceptable variation around appetite for a specific objective |

Process (aligned with ISO 31000, verify current version): establish context, identify, analyse, evaluate, treat, with continuous communication, monitoring and review.

Risk statement format: "Because of [cause], [event] may occur, leading to [consequence]." This keeps risks specific; avoid vague entries like "cyber risk".

Techniques to identify: workshops, scenario analysis, incident history, audit findings, threat intelligence, vendor reports, architecture reviews.

```mermaid
flowchart TB
    C["Establish context"] --> I["Identify risks"]
    I --> A["Analyse"]
    A --> E["Evaluate against appetite"]
    E --> T["Treat"]
    T --> M["Monitor and review"]
    M --> I
```

## 3. Worked Example

Risk statement for JBT: "Because the mobile wallet API lacks rate limiting on the login endpoint, credential stuffing may succeed against weak customer passwords, leading to account takeover, fraud losses and regulatory reporting."

| Element | Value |
|---|---|
| Asset | Customer wallet accounts |
| Threat | Automated credential stuffing |
| Vulnerability | No rate limit, no breach-password check |
| Likelihood | 4 of 5 (attacks observed monthly) |
| Impact | 4 of 5 |
| Inherent | 4 x 4 = 16 |
| Board appetite | Nothing above 9 without a funded plan |

Because 16 exceeds 9, a treatment plan is mandatory: add rate limiting, device binding and breached-password screening.

## 4. Pitfalls

- **Vague risks.** Use the cause-event-consequence form.
- **Confusing threat and risk.** "Hackers" is a threat; the risk is a specific scenario.
- **Only technical risks.** Include people, process, vendor and regulatory risks.
- **No appetite statement.** Scores cannot be judged without it.
- **Registers copied from a template.** Make them specific to your systems.

## 5. Try It

1. Rewrite "data loss" as a proper risk statement for a system you know.
2. Identify its asset, threat and vulnerability.

<details><summary>Answer</summary>
Example: "Because backups are never restore-tested, a storage failure may leave the ledger unrecoverable, leading to prolonged outage and regulatory breach." Asset: ledger; threat: storage failure; vulnerability: untested restore.
</details>

## 6. Recall

Q: What is the difference between inherent and residual risk?
A: Inherent is before controls; residual is what remains after controls.

Q: What is risk appetite?
A: The amount and type of risk the board is willing to take in pursuit of objectives.

Q: What is the standard risk statement structure?
A: Because of a cause, an event may occur, leading to a consequence.

@@ 3 | TOPIC | Risk register, scoring and quantification | Qualitative matrices, annualised loss and when to use each | MUST
# Risk register, scoring and quantification

## 1. In Simple Words

**Analogy: weather forecasts.** "Likely rain" (qualitative) helps you take an umbrella. "70 percent chance of 20 mm" (quantitative) helps a farmer decide on irrigation. Use the simple form for broad triage and the numeric form when a big spending decision needs a number.

## 2. How It Works

**Risk register columns:** ID, statement, category, owner, likelihood, impact, inherent score, existing controls, residual score, treatment, due date, status, KRIs, last review.

**Qualitative matrix** ($L \times I$, 1 to 5 each):

| Score | Rating |
|---|---|
| 1 to 4 | Low |
| 5 to 9 | Medium |
| 10 to 16 | High |
| 17 to 25 | Critical |

Define each level concretely, for example impact 5 = loss above BDT 100 million, or national regulatory action, or outage over 24 hours.

**Quantitative basics:**

- Single loss expectancy: $SLE = AV \times EF$ (asset value times exposure factor).
- Annualised rate of occurrence (ARO): expected events per year.
- Annualised loss expectancy: $ALE = SLE \times ARO$.
- Control worth: $\text{ALE before} - \text{ALE after} - \text{annual control cost}$.

Quantitative work needs good data; otherwise it creates false precision. FAIR (Factor Analysis of Information Risk) is a method for structured quantification with ranges and simulation (verify current Open Group standard). When data is weak, use ranges (low, likely, high) instead of single numbers.

| Use qualitative | Use quantitative |
|---|---|
| Many risks to triage | Justifying a large investment |
| Little data | Good incident or loss data |
| Board heat map | Insurance or capital decisions |

## 3. Worked Example

JBT considers a DDoS protection service for internet banking.

- Revenue and goodwill loss per full-day outage: BDT 12 million (asset value for this scenario). Exposure factor 0.5 (half-day effective loss) gives SLE = 12,000,000 x 0.5 = BDT 6,000,000.
- Expected frequency before: 2 events a year, so ALE = 6,000,000 x 2 = BDT 12,000,000.
- After the service: events still arrive but 80 percent are absorbed, ARO becomes 0.4, ALE = 6,000,000 x 0.4 = BDT 2,400,000.
- Service costs BDT 3,500,000 a year.

Net benefit = 12,000,000 - 2,400,000 - 3,500,000 = BDT 6,100,000 a year, so the control is justified on these assumptions. Test the sensitivity: if ARO were only 0.8 before, ALE before = 4,800,000; after (0.16) = 960,000; benefit = 4,800,000 - 960,000 - 3,500,000 = 340,000, still positive but thin. Present both.

## 4. Pitfalls

- **False precision.** Show ranges and assumptions.
- **Heat-map arithmetic.** Multiplying ordinal scales is only a ranking aid; do not add or average scores.
- **Single-owner registers.** Spread ownership across business and IT.
- **Never closing risks.** Archive closed risks with reasoning.
- **Ignoring correlation.** Many risks share one cause (for example a single data centre).

## 5. Try It

1. Compute ALE for a risk with SLE BDT 2 million and ARO 0.25.
2. Decide whether a control costing BDT 400,000 a year that halves that ALE is worth it.

<details><summary>Answer</summary>
ALE = 2,000,000 x 0.25 = 500,000. Halving saves 250,000, which is less than the 400,000 cost, so on numbers alone it is not justified, though compliance or non-financial impact might override.
</details>

## 6. Recall

Q: What is ALE?
A: Annualised loss expectancy, equal to single loss expectancy times annual rate of occurrence.

Q: Why is multiplying ordinal scores weak?
A: Ordinal categories have no true numeric distance, so scores only rank risks.

Q: When is quantification useful?
A: When data is available and a significant investment decision needs a number.

@@ 3 | TOPIC | Risk treatment, KRIs and reporting | Treatment plans, key risk indicators and board reports | SHOULD
# Risk treatment, KRIs and reporting

## 1. In Simple Words

**Analogy: a car dashboard.** The fuel gauge, temperature light and speedometer are not the risks themselves; they are early signals. Key risk indicators (KRIs) warn you that a risk is rising before you break down at the side of the road.

## 2. How It Works

**Treatment options:** mitigate (add controls), accept (within appetite, with sign-off), avoid (stop the activity), transfer (insurance, contract, outsourcing; note you cannot transfer accountability). A **treatment plan** needs action, owner, budget, date and the expected residual score.

**KRI** properties: measurable, predictive, tied to a specific risk, with thresholds (green, amber, red) and a response when breached.

| Risk | KRI | Green | Amber | Red |
|---|---|---|---|---|
| Unpatched systems | Critical vulnerabilities older than 30 days | 0 | 1 to 5 | above 5 |
| Insider fraud | Privileged accounts without review | 0 | 1 to 3 | above 3 |
| Capacity | Peak DB CPU | below 60 percent | 60 to 80 | above 80 |
| Vendor failure | Critical vendors without recent assessment | 0 | 1 to 2 | above 2 |

**Reporting:** to the risk committee, show top risks, movements since last quarter, KRIs in amber and red, overdue actions, and decisions needed. A board pack should fit on one page of the key facts.

Distinguish KRI from KPI (performance toward a goal) and KCI (key control indicator, which says whether a control is operating).

## 3. Worked Example

Quarterly JBT risk report extract:

| Risk ID | Rating last quarter | Rating now | Trend | Action status |
|---|---|---|---|---|
| R-07 admin credential theft | 15 | 10 | down | PAM rollout 70 percent |
| R-12 vendor concentration | 12 | 12 | flat | Assessment overdue 30 days |
| R-19 data centre single power feed | 10 | 20 | up | Needs funding decision |

R-19 moved because a fault occurred on the grid feed twice in the quarter: likelihood moved from 2 to 4 with impact 5, so 4 x 5 = 20, critical, above appetite. Decision requested: approve BDT 28 million for a second feed and generator upgrade, or formally accept the risk until the next budget cycle. The committee approves the funding and sets a completion date; the risk owner is the Head of Infrastructure.

## 4. Pitfalls

- **KRIs with no thresholds.** A number without a trigger changes nothing.
- **Too many KRIs.** Pick a few per key risk.
- **Accepting risks by default.** Acceptance needs an owner and review date.
- **Treating transfer as done.** Insurance does not cover reputation or all regulatory fines.
- **Reports with no decisions.** Always show what you need from the committee.

## 5. Try It

1. Define a KRI with thresholds for patching.
2. Write the one-line decision request for a risk over appetite.

<details><summary>Answer</summary>
Example KRI: percentage of critical vulnerabilities remediated within 14 days; green above 95, amber 85 to 95, red below 85. Decision request: "Approve BDT X to reduce risk R-n from 20 to 8 by [date], or accept until [date]."
</details>

## 6. Recall

Q: What are the four classic risk treatment options?
A: Mitigate, accept, avoid, transfer.

Q: What makes a good KRI?
A: It is measurable, predictive, linked to a risk and has thresholds with a defined response.

Q: Can you transfer accountability to an insurer?
A: No, you may transfer financial impact but not accountability.

@@ 2 | MODULE | Internal controls and audit | Control design, ITGCs, audit process and handling findings | MUST
# Internal controls and audit

Controls are the working parts of governance. Audit is how the organisation checks they work. These topics cover how to design controls an auditor can test, which controls matter most in IT (access, change, operations), how an audit runs, and how to handle third-party and continuity risk, two areas regulators press hard.

@@ 3 | TOPIC | Internal control concepts and COSO | Control types, objectives, design versus operating effectiveness | MUST
# Internal control concepts and COSO

## 1. In Simple Words

**Analogy: the bank vault procedure.** The vault has a lock (preventive), cameras (detective) and a procedure to change the combination after a breach (corrective). Two managers hold separate keys. Each element is a control; the vault is safe only if all of them are used consistently.

## 2. How It Works

An **internal control** is a process or mechanism that provides reasonable assurance about achieving objectives in operations, reporting and compliance.

**COSO Internal Control Integrated Framework** (verify current edition) has five components: control environment, risk assessment, control activities, information and communication, monitoring. It lists 17 principles under them. Financial auditors use it to assess internal control over financial reporting; COBIT and ISO map to it.

**Control types:**

| By timing | Example |
|---|---|
| Preventive | MFA, approval before payment release |
| Detective | Log review, reconciliations, alerts |
| Corrective | Restore from backup, patching after a scan |

| By nature | Example |
|---|---|
| Manual | Reviewer signs access report |
| Automated | System enforces maker-checker |
| IT-dependent manual | Reviewer uses a system report whose completeness must be tested |

**Control attributes:** objective, risk addressed, owner, frequency, procedure, evidence, population. **Design effectiveness** asks whether the control, if operated as described, would address the risk. **Operating effectiveness** asks whether it actually operated consistently over the period. Auditors test both.

Segregation of duties: no single person controls a whole critical transaction (initiate, approve, record, reconcile).

## 3. Worked Example

JBT control for interbank transfers above BDT 5 million: "A second authorised officer approves before release (maker-checker); the system blocks self-approval."

| Attribute | Value |
|---|---|
| Risk | Fraudulent or erroneous large transfers |
| Type | Preventive, automated |
| Owner | Head of Payments Operations |
| Frequency | Every transaction |
| Evidence | System configuration, log of approvals, exception report |

Design test: inspect configuration; confirm self-approval is blocked. Operating test: sample 40 transfers over the year; check that each has a different maker and checker and that the amount was above the threshold when approved. If 39 of 40 pass and one lacks a second approver because of a break-glass override, the auditor investigates the override control rather than failing the whole design.

## 4. Pitfalls

- **Controls described by intent.** Write exact steps and evidence.
- **Confusing design and operation.** A perfect design can still not be operating.
- **Too many controls.** Cost and noise; focus on key controls tied to significant risks.
- **Overrides without monitoring.** Break-glass access needs after-the-fact review.
- **Unowned manual controls.** They fade; assign owners and calendar them.

## 5. Try It

1. Write a control description for a quarterly access review with attributes.
2. Classify it as preventive, detective or corrective.

<details><summary>Answer</summary>
Access review is detective (it finds inappropriate access after it exists); its corrective part is the removal. Evidence: the signed report and the tickets that removed the accounts.
</details>

## 6. Recall

Q: Name the three timing types of control.
A: Preventive, detective and corrective.

Q: What is the difference between design and operating effectiveness?
A: Design asks whether the control would work if followed; operating asks whether it was actually followed consistently.

Q: What does segregation of duties prevent?
A: One person controlling an entire critical transaction from start to finish.

@@ 3 | TOPIC | IT general controls | Access, change, operations and the application controls they support | MUST
# IT general controls

## 1. In Simple Words

**Analogy: the foundations and wiring of a building.** Individual business rules (application controls) are like fittings in a room. IT general controls are the foundations, wiring and locks that make those fittings trustworthy. If the wiring is faulty, nothing downstream can be relied on.

## 2. How It Works

**ITGCs** apply across systems and underpin application controls and automated reports. Four classic areas:

| Area | Typical controls | Typical evidence |
|---|---|---|
| Access to programs and data | Joiner-mover-leaver process, unique IDs, MFA, privileged access control, periodic review, password policy | Approval tickets, review sign-offs, directory logs |
| Program change | Authorisation, testing, segregation of developer and release, emergency change review | Change tickets, test results, deployment logs |
| Program development and acquisition | Requirements, UAT, data conversion checks | Project artefacts |
| Computer operations | Job scheduling, backup and restore, incident handling, monitoring | Job logs, restore tests, incident tickets |

**Application controls** are inside the application: input validation, calculation checks, workflow approvals, interface reconciliation, audit trails. Reliance on them requires effective ITGCs; if ITGCs fail, auditors cannot rely on automated controls and perform much more manual testing.

Auditors typically test with:

1. **Inquiry** (ask), 2. **Observation**, 3. **Inspection** of documents, 4. **Re-performance**.

Typical sample sizes grow with frequency, for example about 25 for daily controls and fewer for monthly or quarterly ones; these depend on the audit firm's methodology (verify with your auditor rather than assuming).

Database and infrastructure layers are in scope too: privileged database access, direct data changes, and operating system access can bypass the application, so they are watched closely.

## 3. Worked Example

JBT core banking ITGC test of "direct database changes need approval". Population: 64 production data fixes in the year, extracted from DBA session logs. Sample 25.

| Attribute | Pass | Fail |
|---|---|---|
| Ticket exists | 25 | 0 |
| Approval before execution | 22 | 3 |
| Executed by authorised DBA | 25 | 0 |
| Peer review of script | 20 | 5 |

Deviation rate for approval = 3/25 = 12 percent; for peer review 5/25 = 20 percent. Both exceed an expected tolerance (auditors often set near zero for key controls). Result: control deficiency, reported to management with the cause (urgent fixes at night approved verbally). Corrective plan: retrospective approval within 24 hours as a system-enforced step, a daily report of unapproved direct changes, and retest next quarter.

## 4. Pitfalls

- **Relying on application controls with failing ITGCs.** Fix ITGCs first.
- **Logs that DBAs can edit.** Ship logs to an independent store.
- **Shared admin accounts.** Use named accounts and PAM.
- **Developers deploying to production.** Separate release rights or use pipeline gates with evidence.
- **Evidence assembled by hand at audit time.** Automate collection.

## 5. Try It

1. List the four ITGC areas and one control and evidence for each in your system.
2. Compute the deviation rate if 2 of 40 samples fail.

<details><summary>Answer</summary>
2/40 = 5 percent. Whether that is acceptable depends on the control's tolerance; for a key preventive control the expected tolerance is often zero deviations.
</details>

## 6. Recall

Q: Why do auditors test ITGCs first?
A: Because application controls and reports can only be relied on if the general controls beneath them operate effectively.

Q: Name the four audit test techniques.
A: Inquiry, observation, inspection and re-performance.

Q: What is a risk of direct database changes?
A: They can bypass application controls, so they need approval, logging and review.

@@ 3 | TOPIC | The audit process, findings and evidence | Planning, fieldwork, reporting and responding to findings | MUST
# The audit process, findings and evidence

## 1. In Simple Words

**Analogy: a vehicle roadworthiness inspection.** The inspector reads your papers, looks at the car, tests brakes, then writes defects. You do not argue the brakes work because the car feels fine; you show the test result and fix the defects.

## 2. How It Works

Stages of an internal or external audit:

| Stage | What happens |
|---|---|
| Planning | Scope, risks, criteria, schedule, evidence request list |
| Fieldwork | Walkthroughs, sampling, testing, interviews |
| Findings | Draft findings agreed for factual accuracy |
| Reporting | Rating, root cause, recommendation, management response |
| Follow-up | Track remediation until closed and validated |

A well-formed **finding** has five parts (the "five Cs"): **Condition** (what is), **Criteria** (what should be), **Cause**, **Consequence**, **Corrective action**.

Ratings vary by organisation: high, medium, low, or significant deficiency and material weakness in a financial reporting context.

**Evidence quality:** sufficient (enough), reliable (from independent or system sources), relevant (supports the test), timely. A screenshot of a configuration is weaker than a system-generated export with date and user; evidence produced by the auditee must be checked for completeness.

How to prepare: keep a control and evidence library, name an audit coordinator, give auditors read-only access to tools rather than screenshots when policy allows, answer each request once and track it, and agree the facts of a draft quickly.

```mermaid
sequenceDiagram
    participant A as Auditor
    participant C as Coordinator
    participant O as Control owner
    A->>C: Evidence request list
    C->>O: Assign requests with due date
    O->>C: System-generated evidence
    C->>A: Evidence pack
    A->>C: Draft finding
    C->>O: Validate facts
    O->>C: Management response and action plan
```

## 3. Worked Example

Finding drafted at JBT:

- **Condition:** 14 of 60 sampled leavers retained VPN access for 5 to 40 days.
- **Criteria:** access policy requires removal within 1 business day.
- **Cause:** VPN directory not connected to the HR leaver feed.
- **Consequence:** unauthorised access to the internal network by former staff.
- **Corrective action:** integrate VPN groups with the identity platform; weekly orphan-account report.

Deviation = 14/60 = 23.3 percent, rated High. Management response: owner Head of Security, due in 90 days; interim: manual daily check. Follow-up: internal audit retests a new sample of 25 after the due date; closure only on passing evidence, not on a promise.

## 4. Pitfalls

- **Defensiveness.** Argue facts, not the existence of the finding.
- **Late evidence.** Delays turn into extra findings or scope.
- **Verbal commitments.** Put action, owner, date in writing.
- **Closing on completion of an action, not effectiveness.** Validate with retest.
- **Different answers to different auditors.** Keep one source of truth.

## 5. Try It

1. Rewrite a vague audit finding into the five-part form.
2. List what evidence you would give for "all production changes are approved".

<details><summary>Answer</summary>
Evidence: complete list of production deployments from the pipeline, matched to change tickets with approvals dated before deployment; unmatched items listed and explained.
</details>

## 6. Recall

Q: What are the five parts of an audit finding?
A: Condition, criteria, cause, consequence and corrective action.

Q: Which evidence is stronger, a screenshot or a system export with date and user?
A: The system-generated export, because it is more reliable and complete.

Q: When should a finding be closed?
A: After remediation is validated by retesting, not merely after an action is declared complete.

@@ 3 | TOPIC | Third-party risk and business continuity | Vendor tiering, due diligence, BIA and recovery objectives | MUST
# Third-party risk and business continuity

## 1. In Simple Words

**Analogy: a building with a single bridge.** Your shop depends on suppliers delivering goods and on the bridge staying open. You check suppliers' reliability (third-party risk) and plan an alternate route and stock (continuity). Regulators care because your customers cannot see these dependencies.

## 2. How It Works

**Third-party risk management (TPRM) lifecycle:** identify and tier vendors, due diligence, contract clauses, ongoing monitoring, exit planning.

| Tier | Criteria | Diligence |
|---|---|---|
| 1 Critical | Handles customer data or supports critical services | Full assessment, audit rights, annual review, exit plan |
| 2 Important | Moderate impact | Questionnaire, evidence, 2-year review |
| 3 Low | Little data or impact | Basic checks |

Contract clauses: security obligations, breach notification time, audit and inspection rights, data location and return or deletion, subcontracting, SLAs with credits, business continuity, exit assistance. Where outsourcing is regulated, the regulator may require notification or approval (verify the current rules with the regulator).

Cloud: shared responsibility. The provider secures the underlying infrastructure; you secure configuration, identities and data. Collect independent assurance reports (for example SOC 2 or ISO 27001 certificates) and check scope and dates.

**Business continuity (BCM):** Business impact analysis (BIA) finds critical processes and their dependencies. Key terms: **RTO** (recovery time objective: how fast), **RPO** (recovery point objective: how much data loss), **MTPD** (maximum tolerable period of disruption). ISO 22301 is the continuity standard (verify current version). Test plans: tabletop, component failover, full DR exercise.

## 3. Worked Example

JBT BIA excerpt:

| Process | MTPD | RTO | RPO | Design |
|---|---|---|---|---|
| Card authorisation | 4 h | 1 h | 5 min | Active-active across sites |
| Internet banking | 8 h | 4 h | 15 min | Warm standby, async replication |
| Monthly statement | 72 h | 24 h | 24 h | Restore from backup |

Replication lag measured in the last DR test: 9 minutes, which exceeds the 5-minute RPO for card authorisation (9 > 5), so the gap is recorded as a finding with action to move to synchronous replication or accept a revised RPO via the risk owner. Vendor example: the SMS provider is tier 1 because it delivers one-time passwords; the contract has a 24-hour breach notice and an exit clause; a secondary provider is configured for failover, tested twice a year.

## 4. Pitfalls

- **Treating the vendor as responsible for everything.** Accountability stays with you.
- **Questionnaires with no evidence.** Ask for reports and test claims.
- **BCP never tested.** An untested plan is a hypothesis.
- **RTO and RPO set by IT alone.** The business must own them via BIA.
- **Hidden fourth parties.** Ask about subcontractors.

## 5. Try It

1. Tier five vendors you use and state the diligence for each.
2. State RTO and RPO for a system and say what design meets them.

<details><summary>Answer</summary>
An RPO of near zero requires synchronous replication or equivalent; an RPO of hours can use periodic backups. RTO under one hour usually needs hot standby and automated failover.
</details>

## 6. Recall

Q: What do RTO and RPO measure?
A: RTO is the target time to restore service; RPO is the maximum acceptable data loss measured in time.

Q: Why tier vendors?
A: To spend diligence effort in proportion to the risk each vendor poses.

Q: Does outsourcing transfer accountability?
A: No, the organisation remains accountable to customers and regulators.
