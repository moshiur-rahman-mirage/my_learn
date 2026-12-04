@@ 1 | MODULE | Phase 7 — Capstone: JBT GRC Programme | Combine governance, ITIL, ISO 27001, risk, controls and change into one working programme |
# Phase 7: Capstone, the JBT GRC Programme

You now have the parts: COBIT for direction, ITIL 4 for service practices, ISO 27001 for security, a risk method, controls and audit, and change governance. The capstone assembles them into a programme that the board, regulator and auditors can follow, using one control library, one risk register and one roadmap.

The deliverables are documents and tables you could actually present: an operating model, a control mapping with test plan, and a 12-month roadmap with board report. Treat them as templates for your own organisation.

```mermaid
flowchart LR
    A["Operating model"] --> B["Control library and mapping"]
    B --> C["Audit readiness"]
    C --> D["Roadmap and board report"]
```

@@ 2 | MODULE | Building the programme | Operating model, unified controls, audit readiness and the roadmap | MUST
# Building the programme

Four deliverables: the GRC operating model (roles, committees, cadence), a unified control library mapped to several frameworks, an audit-readiness pack with a test plan, and a 12-month roadmap with a board report. Work through them in order; each one feeds the next.

@@ 3 | TOPIC | Capstone: GRC operating model and calendar | Roles, committees, decision rights and an annual rhythm | MUST
# Capstone: GRC operating model and calendar

## 1. In Simple Words

**Analogy: a school timetable.** Subjects (frameworks) are not taught randomly; each has a slot, a teacher and exams at known times. An operating model is the timetable that makes governance happen predictably.

## 2. How It Works

Design the operating model in five parts:

1. **Roles and RACI:** Board IT committee, CIO, CISO, Head of Risk, Head of Internal Control, service owners, control owners, internal audit.
2. **Committees and cadence:** monthly operations review, weekly CAB, monthly security forum, quarterly risk committee, semi-annual board IT committee, annual management review for the ISMS.
3. **Policy hierarchy:** policy (why and what, board-approved), standards (mandatory requirements), procedures (how), guidelines (advice). Each document has an owner and review date.
4. **Control library:** one list of controls with owners.
5. **Calendar:** the recurring activities that produce evidence.

Sample RACI excerpt (R responsible, A accountable, C consulted, I informed):

| Activity | CIO | CISO | Head of Risk | Control owner | Internal audit |
|---|---|---|---|---|---|
| Approve risk appetite (board approves) | C | C | R | I | I |
| Operate access review | I | C | I | R/A | I |
| ISMS management review | A | R | C | C | I |
| Test ITGCs independently | I | I | I | C | R/A |

Keep exactly one accountable role for each activity.

## 3. Worked Example

JBT annual calendar (excerpt):

| Month | Activity | Output |
|---|---|---|
| Jan | Risk appetite review, annual plan | Board-approved appetite |
| Feb | Obligations register refresh | Updated register |
| Mar | Quarterly access review, risk committee | Sign-offs, risk report |
| Apr | DR test 1 | Test report |
| Jun | Internal audit ITGC fieldwork, board IT committee | Audit report |
| Jul | ISMS surveillance prep | Evidence pack |
| Sep | Quarterly access review, risk committee | Reports |
| Oct | DR test 2, ISMS management review | Reports, minutes |
| Dec | Vendor tiering review, policy review | Updated tiers and policies |

Counting recurring evidence events: access reviews 4 per year, risk committees 4, DR tests 2, board committees 2, management review 1, audit fieldwork 1, vendor review 1, policy review 1 = 16 scheduled events. Each is a calendar item with an owner, so no review is forgotten.

```mermaid
gantt
    title JBT GRC annual rhythm
    dateFormat  YYYY-MM-DD
    axisFormat  %b
    section Governance
    Risk appetite and plan      :2027-01-05, 20d
    Board IT committee H1       :2027-06-10, 5d
    Board IT committee H2       :2027-11-10, 5d
    section Assurance
    DR test 1                   :2027-04-10, 5d
    ITGC audit                  :2027-06-01, 30d
    DR test 2                   :2027-10-10, 5d
    Management review           :2027-10-20, 5d
```

## 4. Pitfalls

- **Too many committees.** Merge where members overlap.
- **Two accountable owners.** Accountability must be singular.
- **Calendar without evidence capture.** Each event should create a stored artefact.
- **Policy sprawl.** Reduce duplicates and set review dates.
- **Ignoring culture.** Train and reward doing the control, not avoiding it.

## 5. Try It

1. Draft a RACI for five activities at your organisation.
2. Build a 12-month calendar of recurring control events.

<details><summary>Answer</summary>
A correct RACI has one A per row. Your calendar should total the number of recurring evidence events and name the owner of each.
</details>

## 6. Recall

Q: What is the rule for the A in a RACI?
A: Exactly one accountable person or role per activity.

Q: What are the four tiers of a policy hierarchy?
A: Policy, standards, procedures and guidelines.

Q: Why keep an annual GRC calendar?
A: So recurring controls and reviews happen on time and produce evidence.

@@ 3 | TOPIC | Capstone: unified control library and framework mapping | One control, many frameworks, with a test plan | MUST
# Capstone: unified control library and framework mapping

## 1. In Simple Words

**Analogy: one passport for many countries' visas.** You hold a single document and show it at each border. A unified control library lets one control and one piece of evidence satisfy COBIT, ISO 27001, ITIL, the regulator and the auditor.

## 2. How It Works

Build the library as a table with these columns: Control ID, name, description, owner, type, frequency, evidence, test method, and mapping columns for each framework.

Procedure:

1. Collect requirements from each framework and the obligations register.
2. Group overlapping requirements into one control statement.
3. Write precise operation and evidence rules.
4. Map to each framework reference (look up the exact current clause or objective numbers; the mapping below uses topics rather than numbers so you can verify them).
5. Define test method and frequency; plan the second-line and third-line testing.
6. Review for gaps: any framework requirement without a control, any control without a requirement (possibly unnecessary).

Coverage formula: $\text{coverage} = \dfrac{\text{requirements with a mapped, tested control}}{\text{total requirements}}$.

Sample mapping:

| Control | ISO 27001 theme | COBIT area | ITIL practice | Regulator or other |
|---|---|---|---|---|
| C-01 Joiner-mover-leaver | Access control (organisational) | Managed security (APO) | Service request | Central bank access expectations (verify) |
| C-02 Quarterly privileged review | Privileged access (technological) | Managed security | Information security management | Audit committee request |
| C-03 Risk-based change approval | Change management (technological) | Managed change (BAI) | Change enablement | ITGC |
| C-04 Restore test | Backup (technological) | Managed continuity (DSS) | Service continuity | DR requirement |
| C-05 Vendor tiering | Supplier relationships (organisational) | Managed vendors (APO) | Supplier management | Outsourcing rules (verify) |

## 3. Worked Example

JBT has 120 requirements gathered across frameworks. After consolidation, 46 controls cover them.

| Measure | Value |
|---|---|
| Requirements | 120 |
| Mapped to a control | 112 |
| Control tested in the last 12 months | 96 |
| Coverage (mapped and tested) | 96/120 = 80 percent |
| Gaps (no control) | 8 |
| Consolidation ratio | 120/46 = 2.6 requirements per control |

Gap list: the 8 unmapped requirements are ranked by risk; three become new controls (vendor exit plans, data retention enforcement, security awareness for contractors), five are covered by updating existing control descriptions. The 16 mapped-but-untested requirements go to the testing plan for the second line in Q1.

## 4. Pitfalls

- **Mapping by keyword.** Read the requirement intent.
- **A control per requirement.** Consolidate; duplicates cost owners time.
- **Stale framework versions.** Record the version of each mapped standard.
- **No testing column.** A control not tested is only a claim.
- **Mapping without owners.** Each control needs one.

## 5. Try It

1. Map one control of yours to two frameworks and write the evidence.
2. Compute coverage for 50 requirements, 44 mapped, 38 tested.

<details><summary>Answer</summary>
Coverage by the definition above = 38/50 = 76 percent; mapped-only is 44/50 = 88 percent. State which definition you report.
</details>

## 6. Recall

Q: What is the benefit of a unified control library?
A: One control and one set of evidence satisfy multiple frameworks, reducing duplicate work.

Q: How is coverage defined here?
A: Requirements with a mapped, tested control divided by total requirements.

Q: Why record framework versions in the mapping?
A: Because clause numbers and content change between editions.

@@ 3 | TOPIC | Capstone: audit readiness and testing plan | Evidence packs, walkthroughs and a mock audit | MUST
# Capstone: audit readiness and testing plan

## 1. In Simple Words

**Analogy: packing for an exam.** You do not learn the subject the night before; you keep notes organised all term, know the syllabus, and do a practice paper. Audit readiness is keeping evidence ready all year and doing a mock audit.

## 2. How It Works

Readiness components:

1. **Evidence library:** per control, a folder or query that produces dated, system-generated evidence on demand.
2. **Walkthrough scripts:** a 10-minute explanation per control with who, what, when, and where evidence lives.
3. **Test plan:** per control, population source, sample size, attributes tested, pass criteria.
4. **Mock audit:** second line or an external party tests 10 to 20 percent of key controls using the auditor's method.
5. **Findings tracker:** every issue with owner, due date, and retest status.

Sampling guide (illustrative; follow your auditor's methodology):

| Control frequency | Typical population | Typical sample |
|---|---|---|
| Annual | 1 | 1 |
| Quarterly | 4 | 2 |
| Monthly | 12 | 2 to 5 |
| Weekly | 52 | 5 to 15 |
| Daily or per transaction | 250 or more | 25 to 60 |

Readiness score per control: design documented (1), owner trained (1), evidence available in 24 hours (1), last test passed (1). Score out of 4.

Dry-run the audit request list: collect last year's request lists and answer them in a tracker with time taken.

```mermaid
flowchart LR
    L["Evidence library"] --> W["Walkthrough scripts"]
    W --> T["Test plan"]
    T --> M["Mock audit"]
    M --> F["Findings tracker"]
    F --> L
```

## 3. Worked Example

JBT scores 46 controls:

| Score | Controls |
|---|---|
| 4 of 4 | 28 |
| 3 of 4 | 11 |
| 2 of 4 | 5 |
| 1 or 0 | 2 |

Check: 28+11+5+2 = 46. Average = (28x4 + 11x3 + 5x2 + 2x0.5)/46 where the two weakest average 0.5: (112 + 33 + 10 + 1)/46 = 156/46 = 3.39. Controls with score 2 or lower (7) get a remediation sprint before the audit window; all key controls over 3 required. The mock audit tests 8 key controls and finds 2 evidence gaps (leaver tickets lacking timestamps, DR test lacking sign-off), both fixed before the real audit, shortening fieldwork by an estimated week according to the team's own comparison with last year.

## 4. Pitfalls

- **Evidence created for the audit.** Auditors detect backfilled records.
- **Walkthrough by a different person than the owner.** Owners must explain their own control.
- **Ignoring population completeness.** Auditors test whether the list is complete.
- **Surprise findings from lack of dry-run.** Practice with a friendly tester.
- **Findings tracked in email.** Use a single tracker.

## 5. Try It

1. Score five of your controls on the four readiness points.
2. Write a test plan for the quarterly access review.

<details><summary>Answer</summary>
Test plan: population = all quarterly reviews in the period (4); sample 2; attributes: performed on time, complete scope, reviewer independent, removals actioned; pass criteria: all attributes met.
</details>

## 6. Recall

Q: What is a walkthrough in audit readiness?
A: A short explanation by the control owner of how the control operates and where its evidence is.

Q: Why check population completeness?
A: Because a sample drawn from an incomplete list can hide missing items.

Q: What is the value of a mock audit?
A: It finds evidence and design gaps before the real auditors do.

@@ 3 | TOPIC | Capstone: 12-month roadmap and board report | Prioritise, schedule, fund and report progress | MUST
# Capstone: 12-month roadmap and board report

## 1. In Simple Words

**Analogy: a renovation plan.** After the survey (assessments) you list repairs, order them by danger and budget, schedule contractors and give the owners a monthly progress sheet. The roadmap turns findings from COBIT, ISO, risk and audit work into a funded sequence.

## 2. How It Works

Inputs: COBIT capability gaps, ISO 27001 SoA partial controls, risk register items above appetite, open audit findings, regulator requirements, change metrics.

Method:

1. **Consolidate** items into initiatives (a single initiative can close several gaps).
2. **Score** by risk reduction, regulatory deadline, effort, dependencies.
3. **Sequence** respecting dependencies (inventory before monitoring).
4. **Budget and owner** per initiative.
5. **Track** with milestones and benefits (which risk or finding closes).

Prioritisation score example: $\text{priority} = \dfrac{\text{risk reduction} + \text{regulatory weight}}{\text{effort}}$, each on a 1 to 5 scale. It is a ranking aid, so apply judgement.

**Board report** (one to two pages): headline status (red, amber, green) for key areas; top five risks and movement; programme progress; audit findings (open, overdue); incidents and SLA; decisions requested. Plain language, trends, and no jargon walls.

## 3. Worked Example

JBT initiatives:

| Initiative | Risk reduction | Regulatory | Effort | Priority |
|---|---|---|---|---|
| Second power feed and generator | 5 | 3 | 5 | (5+3)/5 = 1.6 |
| Privileged access management | 5 | 4 | 3 | (5+4)/3 = 3.0 |
| Certificate inventory and alerting | 4 | 2 | 1 | (4+2)/1 = 6.0 |
| Vendor tiering and assessments | 3 | 4 | 2 | (3+4)/2 = 3.5 |
| CMDB discovery | 3 | 1 | 3 | (3+1)/3 = 1.3 |

Order: certificates (6.0), vendors (3.5), PAM (3.0), power feed (1.6), CMDB (1.3). Judgement override: the power feed is raised to Q1 start because risk R-19 is above appetite and procurement lead time is long, even though its score is lower; the overridden reason is recorded.

```mermaid
gantt
    title JBT 12-month roadmap
    dateFormat  YYYY-MM-DD
    axisFormat  %b
    section Quick wins
    Certificate inventory      :2027-01-05, 45d
    Vendor tiering             :2027-02-01, 90d
    section Foundations
    Privileged access mgmt     :2027-03-01, 150d
    Second power feed          :2027-01-15, 240d
    section Later
    CMDB discovery             :2027-07-01, 120d
    ISO 27001 Stage 1 and 2    :2027-10-01, 60d
```

Board report line: "Overall status amber. 1 of 5 top risks above appetite (power feed), funded and in progress. 3 audit findings open, 1 overdue by 14 days. Decision requested: approve BDT 28 million for power resilience."

## 4. Pitfalls

- **Roadmap of 40 initiatives.** Limit to what teams can deliver.
- **No benefit tracking.** Link each initiative to a risk or finding it closes.
- **Dates without dependencies.** Build the order carefully.
- **Board report as data dump.** Lead with decisions.
- **Formula worship.** Use score to start the discussion, not end it.

## 5. Try It

1. Score five initiatives for your organisation and rank them.
2. Write a three-sentence board summary.

<details><summary>Answer</summary>
A good summary states overall status, the one or two exceptions that matter, and the decision requested with its amount and date.
</details>

## 6. Recall

Q: What goes into a GRC roadmap?
A: Capability gaps, control gaps, risks above appetite, open audit findings and regulator requirements, consolidated into initiatives.

Q: What should a board report lead with?
A: Overall status and the decisions the board must take.

Q: Why record overrides of the priority score?
A: So judgement is transparent and auditable.
