@@ 1 | MODULE | Phase 3 — ITIL 4 | Service management practices for the daily running of IT services |
# Phase 3: ITIL 4

If COBIT says what to govern, ITIL 4 describes how to run services that create value: from request to incident to improvement. ITIL 4 (published by PeopleCert/Axelos; verify current version) is a set of 34 practices inside a Service Value System. You will focus on those that GRC auditors look at most: incidents, problems, change enablement, service levels and continual improvement.

Jamuna Bank Tech uses ITIL language in its service desk, so auditors will ask for evidence such as ticket classification, SLA reports and post-incident reviews.

```mermaid
flowchart LR
    A["Service value system"] --> B["Service value chain"]
    B --> C["Incident and problem"]
    C --> D["Service levels"]
    D --> E["Change enablement"]
    E --> F["Continual improvement"]
```

@@ 2 | MODULE | The ITIL 4 service value system | The SVS, guiding principles, value chain and the practices GRC cares about | MUST
# The ITIL 4 service value system

The six topics here move from the model (SVS, principles, value chain) to the practices that produce audit evidence. Read them alongside COBIT's DSS domain: many ITIL practices are the working detail behind those objectives.

@@ 3 | TOPIC | Service value system and guiding principles | Opportunity, demand and value, the four dimensions and seven principles | MUST
# Service value system and guiding principles

## 1. In Simple Words

**Analogy: a bakery's whole operation.** Customers want bread (demand). The bakery has principles (fresh, honest weights), a routine from ordering flour to selling loaves, and a habit of improving recipes. ITIL's Service Value System is that whole bakery: it turns demand and opportunity into value for customers.

## 2. How It Works

The **Service Value System (SVS)** has five parts: guiding principles, governance, the service value chain, practices and continual improvement. Input is **opportunity and demand**; output is **value**.

**Four dimensions** to consider for every service: organisations and people; information and technology; partners and suppliers; value streams and processes. (Think of them as four table legs.)

**Seven guiding principles** (verify wording in the current publication):

| Principle | Short meaning |
|---|---|
| Focus on value | Everything must connect to value for the customer |
| Start where you are | Reuse what works before building anew |
| Progress iteratively with feedback | Small steps, learn, adjust |
| Collaborate and promote visibility | Break silos, share information |
| Think and work holistically | Whole system, not one part |
| Keep it simple and practical | Remove steps that do not add value |
| Optimise and automate | Simplify first, then automate |

Value is co-created: the provider and consumer both contribute. A **service** is a means of enabling value co-creation by facilitating outcomes the customer wants without them owning specific costs and risks.

Governance within SVS is about direction and oversight, consistent with COBIT's EDM.

## 3. Worked Example

JBT's mobile wallet team wants to add a "split bill" feature. Apply principles:

- **Focus on value:** survey says users share cab and meal costs; success measure: 15% of active users use it monthly.
- **Start where you are:** reuse the existing P2P transfer API and KYC checks.
- **Iterate:** pilot to 5,000 staff first.
- **Collaborate:** include fraud, support and legal early.
- **Simple:** one screen, no new roles.
- **Automate:** automated test on every transfer rule.

Dimension check: people (support trained), information and technology (API change), partners (SMS vendor volume), processes (dispute handling).

## 4. Pitfalls

- **Treating principles as slogans.** Use them as a checklist at design reviews.
- **ITIL as process police.** ITIL 4 explicitly favours adaptation. Fix: remove steps with no value.
- **Ignoring the four dimensions.** Many failures are people or supplier issues.
- **Forgetting the customer.** Define customer outcomes before technical scope.
- **Version confusion.** ITIL 3 (v3) terms differ; check you are using ITIL 4.

## 5. Try It

1. Pick a recent change at your workplace and evaluate it against all seven principles.
2. List the four dimensions for one service you run.

<details><summary>Answer</summary>
Look for a principle the change violated, such as visibility (nobody told support). For the four dimensions, an honest answer will expose at least one weak dimension, usually partners or people.
</details>

## 6. Recall

Q: What are the inputs and output of the ITIL 4 SVS?
A: Opportunity and demand go in; value comes out.

Q: Name the four dimensions of service management.
A: Organisations and people; information and technology; partners and suppliers; value streams and processes.

Q: Which principle encourages removing steps that add no value?
A: Keep it simple and practical.

@@ 3 | TOPIC | Service value chain and practices | The six activities and how practices plug into them | MUST
# Service value chain and practices

## 1. In Simple Words

**Analogy: a factory conveyor with six stations.** Ideas and requests enter, move through planning, design, building, delivery and support, and leave as a working product. Different workers (practices) operate at several stations, and the line bends when demand changes.

## 2. How It Works

The **service value chain** has six activities: **Plan, Improve, Engage, Design and transition, Obtain/build, Deliver and support.** They are combined into value streams, which are specific paths for specific outcomes (for example "new customer onboarding").

| Activity | Purpose | JBT example |
|---|---|---|
| Plan | Shared direction and portfolio | Annual roadmap |
| Improve | Continual improvement at all levels | Post-incident actions |
| Engage | Understand stakeholders, take demand | Service desk, relationship managers |
| Design and transition | Design products, move to live | Release of new wallet feature |
| Obtain/build | Get or create components | Develop API, buy HSM |
| Deliver and support | Run and fix | Operations, incident response |

ITIL 4 describes 34 **practices** in three groups: general management (for example risk management, information security management, relationship management), service management (for example incident management, change enablement, service desk) and technical management (for example deployment management, infrastructure management). Practices are not processes; each combines the four dimensions.

Value stream mapping: draw steps, wait times and hand-offs, then target the biggest delay. A typical sign of waste is a long wait between "approved" and "deployed".

```mermaid
flowchart LR
    P["Plan"] --> D["Design and transition"]
    E["Engage"] --> D
    D --> O["Obtain and build"]
    O --> S["Deliver and support"]
    S --> I["Improve"]
    I --> P
    E --> S
```

## 3. Worked Example

Value stream: "customer reports a failed transfer" at JBT.

| Step | Activity | Wait time (minutes) |
|---|---|---|
| Customer calls | Engage | 5 |
| Ticket logged and classified | Deliver and support | 10 |
| Wait for L2 queue | Deliver and support | 55 |
| Investigate and fix | Deliver and support | 40 |
| Confirm with customer | Engage | 10 |

Total elapsed = 5+10+55+40+10 = 120 minutes, of which waiting is 55 (46 percent: 55/120 = 0.458). Improvement: add auto-routing for payment tickets, expected to cut the L2 wait to about 15 minutes, giving 80 minutes total. That experiment is logged in Improve.

## 4. Pitfalls

- **Treating the chain as a sequence.** Activities interleave. Fix: model value streams.
- **Practice equals department.** A practice crosses teams.
- **Mapping without measuring.** Capture time and quality data.
- **Skipping Improve.** It is where most audit actions land.
- **Over-documenting.** One-page stream maps beat binders.

## 5. Try It

1. Map one value stream with wait times and identify the largest wait.
2. State which practice would reduce it.

<details><summary>Answer</summary>
Common outcomes: approval queues (change enablement) or manual handoffs (deployment management). Pick the stream's largest wait and attach a measurable target.
</details>

## 6. Recall

Q: Name the six service value chain activities.
A: Plan, Improve, Engage, Design and transition, Obtain/build, Deliver and support.

Q: How does a value stream differ from the value chain?
A: The chain is the generic model; a value stream is a specific path through it for a specific outcome.

Q: Are ITIL practices the same as processes?
A: No, practices are broader sets of resources covering the four dimensions.

@@ 3 | TOPIC | Incident management | Restoring service quickly with classification, priority and escalation | MUST
# Incident management

## 1. In Simple Words

**Analogy: a fire brigade.** When there is smoke, the brigade does not first investigate who left the stove on; it puts the fire out, then investigates later. Incident management restores normal service as fast as possible; finding root causes is a separate job.

## 2. How It Works

An **incident** is an unplanned interruption or reduction in quality of a service. The practice aims to minimise negative impact.

Lifecycle: detect and log, categorise, prioritise, diagnose, escalate (functional to L2/L3, hierarchical to management), resolve, close with the user's confirmation.

**Priority = impact x urgency.** A typical matrix:

| Impact \ Urgency | High | Medium | Low |
|---|---|---|---|
| High | P1 | P2 | P3 |
| Medium | P2 | P3 | P4 |
| Low | P3 | P4 | P4 |

Each priority has response and resolution targets in the SLA. Major incidents (P1) have a separate procedure with an incident commander, communications lead, a bridge call and status updates at fixed intervals.

Useful metrics: mean time to detect, to acknowledge, to resolve (MTTR); percentage resolved within SLA; reopen rate; incidents per service.

```mermaid
stateDiagram-v2
    [*] --> Logged
    Logged --> Categorised
    Categorised --> Prioritised
    Prioritised --> InProgress
    InProgress --> Escalated
    Escalated --> InProgress
    InProgress --> Resolved
    Resolved --> Closed
    Resolved --> InProgress : user rejects
    Closed --> [*]
```

GRC angle: auditors sample tickets for completeness (timestamps, owner, priority rationale, approval for workarounds) and for regulatory incident reporting duties where a severe outage must be notified to the regulator (verify the current requirement and timeline).

## 3. Worked Example

JBT, 18:40: card authorisations fail for 30 percent of attempts. Impact is high (many customers), urgency high (revenue loss), so priority P1 under the matrix.

- 18:42 on-call engineer declares major incident; incident commander assigned.
- 18:50 cause suspected: a certificate on the card-switch gateway expired.
- 19:05 certificate renewed and deployed through an emergency change.
- 19:10 success rate normal. Service restored; ticket moves to Resolved.

Elapsed from start to resolve: 30 minutes (18:40 to 19:10). If the P1 resolution target is 60 minutes, the SLA is met. A problem record is opened to find why certificate expiry monitoring missed it.

## 4. Pitfalls

- **Root-cause hunting during the outage.** Restore first, investigate after.
- **Wrong priority by seniority.** Priority is impact x urgency, not who shouted.
- **Closing without confirmation.** Fix: require user or monitoring confirmation.
- **No communications.** Silence creates calls; fix with scheduled updates.
- **Incident tickets without timestamps.** Auditors cannot test SLAs.

## 5. Try It

1. Classify: (a) one teller's printer is jammed, (b) the internet banking portal is down for everyone.
2. Compute MTTR for incidents resolved in 30, 45, 90 and 15 minutes.

<details><summary>Answer</summary>
(a) impact low, urgency low or medium, so P3 or P4. (b) impact high, urgency high, so P1. MTTR = (30+45+90+15)/4 = 45 minutes.
</details>

## 6. Recall

Q: What is the goal of incident management?
A: To restore normal service as quickly as possible with minimum business impact.

Q: How is priority derived?
A: From impact multiplied by urgency, via a priority matrix.

Q: Who coordinates a major incident?
A: An incident commander, supported by a communications lead and technical leads.

@@ 3 | TOPIC | Problem management and known errors | Finding root causes and preventing recurrence | MUST
# Problem management and known errors

## 1. In Simple Words

**Analogy: the doctor and the cough.** Incident management gives you a cough syrup to feel better today. Problem management works out why you keep coughing (mould in the flat) and fixes it so you stop coughing for good.

## 2. How It Works

A **problem** is a cause, or potential cause, of one or more incidents. A **known error** is a problem with a documented root cause and a workaround. The practice has three phases: **problem identification** (trend analysis, major incident reviews), **problem control** (analysis, workaround, known error record) and **error control** (manage permanent fixes through change).

Root cause techniques:

| Technique | Use |
|---|---|
| Five whys | Simple chains of cause |
| Ishikawa (fishbone) | Many contributing factors, grouped by people, process, technology, environment |
| Timeline reconstruction | Major incidents, matching logs and actions |
| Pareto analysis | Which cause category produces most incidents |

Pareto idea: about 80 percent of effects often come from about 20 percent of causes (a rule of thumb, not a law). Sort incident categories by count and cumulative percentage.

A **blameless post-incident review** records timeline, impact, causes (technical and organisational), what went well, and actions with owners and dates. The aim is learning, not punishment, since blame hides facts.

The known error database lets L1 staff apply workarounds quickly. GRC angle: auditors look for linkage between incidents, problems and changes, and for overdue problem actions.

## 3. Worked Example

JBT logged 40 incidents last month in a service desk export:

| Category | Count | Cumulative % |
|---|---|---|
| Certificate and TLS | 14 | 35% |
| Database connection pool | 10 | 60% |
| Batch job overrun | 8 | 80% |
| Printer and desktop | 5 | 92.5% |
| Other | 3 | 100% |

Cumulative of first two: (14+10)/40 = 60 percent; with the third: 32/40 = 80 percent. Three categories explain 80 percent of incidents, so problem records open for them. Five whys on certificates: services expired, because no inventory, because teams self-manage certificates, because no owner, because no policy. Permanent fix: central certificate inventory with 30-day expiry alerting, owned by the platform team, raised as a change.

## 4. Pitfalls

- **Problem tickets that never close.** Set review dates and aging reports.
- **Stopping at the first cause.** Keep asking until you reach something you can change.
- **Blame culture.** Keep reviews blameless and focused on systems.
- **No link to changes.** Permanent fixes must go through change enablement.
- **Workarounds forgotten.** Publish known errors to the service desk.

## 5. Try It

1. Take your last major incident and run five whys.
2. Build a Pareto table of your last month's tickets.

<details><summary>Answer</summary>
A good five whys ends at a process or ownership gap, not at "human error". The Pareto table should show cumulative percentage and name the top two categories for problem records.
</details>

## 6. Recall

Q: What distinguishes a problem from an incident?
A: A problem is an underlying cause of incidents; an incident is an actual service disruption.

Q: What is a known error?
A: A problem with a documented root cause and a workaround.

Q: Why must post-incident reviews be blameless?
A: Because fear of blame hides facts, and the aim is to fix system weaknesses.

@@ 3 | TOPIC | Service level management and continual improvement | SLAs, SLOs, OLAs and the improvement register | SHOULD
# Service level management and continual improvement

## 1. In Simple Words

**Analogy: a delivery promise.** A pizza shop promises 30 minutes. The promise (SLA), the kitchen's internal targets (OLA) and the tracking of late pizzas let the shop decide where to improve. If you never write the promise down, you cannot tell whether you kept it.

## 2. How It Works

**Service level management** defines, documents and manages service levels so that agreed targets are met and customers can see it.

| Term | Meaning |
|---|---|
| SLA | Agreement with the customer on service targets |
| SLO | Internal measurable objective supporting the SLA |
| OLA | Agreement between internal teams |
| Underpinning contract | Agreement with an external supplier |
| SLI | The measured indicator (for example success rate) |

Availability formula: $$A = \frac{\text{uptime}}{\text{uptime} + \text{downtime}}$$

A monthly target of 99.9 percent permits roughly 43 minutes of downtime in a 30-day month: $30 \times 24 \times 60 \times 0.001 = 43.2$ minutes. Measure from the customer's view (successful transactions), not from server ping.

Service reviews compare actuals to targets, discuss breaches, and agree actions. Reports should show trend, not just a single month.

**Continual improvement** uses the improvement model: vision, current state, target state, plan, act, check, then repeat. Keep a **continual improvement register** with ID, description, owner, expected benefit, due date and status, so ideas do not vanish.

Link to COBIT: MEA performance objectives consume the SLA data, and DSS service objectives produce it.

## 3. Worked Example

JBT's internet banking SLA: 99.9 percent monthly availability. November has 30 days = 43,200 minutes. Outages: 22 minutes (certificate) and 31 minutes (database failover).

Downtime = 22 + 31 = 53 minutes. Allowed = 43.2 minutes. Availability = (43,200 - 53) / 43,200 = 43,147 / 43,200 = 0.99877, which is 99.877 percent, below 99.9 so the SLA is breached by about 9.8 minutes (53 - 43.2).

Actions entered in the improvement register: certificate monitoring (owner: platform), faster database failover test (owner: DBA lead), and a quarterly SLA review with the business. Credits or penalties follow the contract terms.

## 4. Pitfalls

- **SLA without measurement.** Define the indicator and data source first.
- **Targets of 100 percent.** Impossible and costly; negotiate realistic levels.
- **Server-centric metrics.** Customers feel failed transactions, not CPU.
- **Watermelon reporting.** Green outside, red inside; add customer-experience measures.
- **Improvement ideas lost.** Keep one register with owners.

## 5. Try It

1. Compute allowed downtime per 30-day month for 99.5, 99.9 and 99.99 percent.
2. Draft an SLI for "a customer can complete a transfer".

<details><summary>Answer</summary>
43,200 minutes times 0.005 = 216; times 0.001 = 43.2; times 0.0001 = 4.32 minutes. SLI: successful transfers divided by total transfer attempts, excluding customer errors, measured at the API gateway.
</details>

## 6. Recall

Q: What is the difference between SLA and OLA?
A: An SLA is with the customer; an OLA is between internal teams that support the service.

Q: How much downtime does 99.9 percent allow in 30 days?
A: About 43 minutes.

Q: What is a continual improvement register?
A: A tracked list of improvement ideas with owners, benefits, dates and status.

@@ 3 | TOPIC | Change enablement in ITIL 4 | Change types, authority and the balance of speed and control | MUST
# Change enablement in ITIL 4

## 1. In Simple Words

**Analogy: road works.** Painting road markings at night with a standard permit needs no meeting. Closing the main bridge needs a council decision. ITIL 4 gives each kind of change the lightest approval that is still safe.

## 2. How It Works

**Change enablement** maximises successful changes by assessing risk, authorising and scheduling. ITIL 4 uses three change types:

| Type | Description | Authority | Example |
|---|---|---|---|
| Standard | Low risk, pre-authorised, repeatable | Procedure itself | Add a user to a role by ticket |
| Normal | Needs assessment and authorisation | Change authority by risk level | Upgrade a database minor version |
| Emergency | Urgent fix to restore service or stop major risk | Emergency change authority | Replace expired certificate in an outage |

ITIL 4 stresses **change authority** may be delegated: peer review for low risk, the head of function for medium, a CAB or executive for high. A **change advisory board** advises; it is not a rubber stamp for everything.

Assessment inputs: scope, risk, impact, back-out plan, test evidence, schedule, resources, communication. Risk score can be likelihood x impact (each 1 to 5), giving 1 to 25.

Measures: change success rate, emergency change share, changes causing incidents, lead time for approval.

Link to DevOps: automated pipelines with test and approval gates can make routine deployments standard changes, with the pipeline record as evidence. Later in this plan *Change and release governance* applies this to JBT in depth.

## 3. Worked Example

Risk scoring at JBT: a change to the card-switch routing table. Likelihood of failure 3 (moderate testing), impact 5 (all card payments). Score = 3 x 5 = 15.

Policy band: 1-5 peer approval, 6-12 service owner, 13-25 CAB. Score 15 goes to CAB with a tested rollback plan and a 02:00 window outside the peak. Last year's data: 120 changes, 14 failed, so success rate = 106/120 = 88.3 percent. The CAB sets a target of 95 percent and proposes more standard changes for routine low-risk work to free capacity.

## 4. Pitfalls

- **Everything through CAB.** Slows delivery and causes shadow changes. Fix: standard changes.
- **Emergency changes as routine.** Track and review them; high shares signal weak planning.
- **No rollback plan.** Require one for normal changes.
- **Approval without evidence.** Attach test results.
- **Changes outside the system.** Detect through configuration drift monitoring.

## 5. Try It

1. Classify five recent changes into standard, normal, emergency.
2. Calculate your last quarter's success rate.

<details><summary>Answer</summary>
Success rate = successful changes divided by total changes. Emergency share is worth reporting alongside it; more than a small minority suggests planning problems.
</details>

## 6. Recall

Q: Name the three ITIL 4 change types.
A: Standard, normal and emergency.

Q: Is the CAB the only change authority in ITIL 4?
A: No, authority can be delegated by risk level, with the CAB used for higher risk.

Q: What does a standard change need at runtime?
A: No fresh approval, since the procedure and risk were pre-authorised.
