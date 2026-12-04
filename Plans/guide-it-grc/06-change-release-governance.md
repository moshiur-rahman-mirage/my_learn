@@ 1 | MODULE | Phase 6 — Change and Release Governance | Controlling how change reaches production without stopping delivery |
# Phase 6: Change and Release Governance

Most outages and many audit findings come from change. A governance model for change must do two things that seem opposed: keep production safe and let teams ship often. The answer in modern practice is risk-based approval, automated evidence and strong separation of duties, not a weekly meeting that approves everything.

You will design the change policy, release controls for pipelines, the configuration data that makes impact assessment possible, and the measures that show whether the model works. Jamuna Bank Tech has two worlds: a monthly-release core banking system and weekly-release mobile apps, so the policy must flex.

```mermaid
flowchart LR
    A["Change policy and risk scoring"] --> B["CAB and delegated authority"]
    B --> C["Release and pipeline controls"]
    C --> D["Configuration management"]
    D --> E["Emergency and break-glass"]
    E --> F["Measuring change health"]
```

@@ 2 | MODULE | Designing change and release governance | Policy, approval tiers, pipeline controls, configuration data and metrics | MUST
# Designing change and release governance

Five topics: the policy and risk-based approval model, release controls in CI/CD with segregation of duties, configuration management and the CMDB, emergency and break-glass access, and metrics that prove it works.

@@ 3 | TOPIC | Change policy and risk-based approval | Tiers, CAB design and scoring that sends the right changes to the right people | MUST
# Change policy and risk-based approval

## 1. In Simple Words

**Analogy: airport security lanes.** Frequent travellers with pre-checked status go through a fast lane; most passengers use the normal lane; anyone flagged gets a full inspection. Same airport, three levels of scrutiny, based on risk. A change policy does the same for changes.

## 2. How It Works

A **change policy** states: what a change is, which systems are covered, tiers of approval, roles, minimum evidence, blackout windows and exceptions. Approval tiers follow a risk score.

**Risk score inputs:** system criticality, scope (users and data touched), complexity, novelty (done before?), test coverage and evidence, rollback ability, timing (peak or not). Convert to a band, for example:

| Band | Score | Authority | Evidence |
|---|---|---|---|
| Standard | pre-approved | Procedure owner | Automated checks |
| Low | 1 to 6 | Peer plus team lead | Test results, rollback note |
| Medium | 7 to 14 | Service owner | Test plan, impact analysis, comms |
| High | 15 to 25 | CAB | Full pack, rollback test, business sign-off |

**CAB design:** weekly slot, short agenda focused on high-risk and failed changes, representatives from operations, security, application owners, business and the release manager; chair rotates; decisions and rationale are minuted. The CAB reviews trends and approves new standard change templates; it should not read every ticket.

**Standard change criteria:** repeatable, low risk, documented procedure, tested, automated where possible, with a periodic review of failure rate. If a standard change fails twice in a quarter, it reverts to normal approval until fixed.

Segregation: the requester cannot be the approver; the implementer is not the sole verifier for high-risk changes.

## 3. Worked Example

JBT changes in a month (sample 60):

| Band | Count | Failures |
|---|---|---|
| Standard | 30 | 1 |
| Low | 15 | 1 |
| Medium | 10 | 2 |
| High | 5 | 1 |

Total failures = 1+1+2+1 = 5, success rate = 55/60 = 91.7 percent. Failure rates by band: 1/30 = 3.3, 1/15 = 6.7, 2/10 = 20, 1/5 = 20 percent. The medium band is failing at the same rate as high; the CAB finds medium changes skip rollback testing and updates the policy to require rollback proof at medium. Next quarter, 10 of the 15 low changes become standard templates, cutting CAB and approver load.

```mermaid
pie title Changes by band (sample 60)
    "Standard" : 30
    "Low" : 15
    "Medium" : 10
    "High" : 5
```

## 4. Pitfalls

- **One-size approval.** Delays everything and breeds workarounds. Fix: bands.
- **CAB as theatre.** Without data on failures it is a rubber stamp.
- **Scores without calibration.** Review band outcomes quarterly.
- **No post-implementation review.** Failed and emergency changes need one.
- **Policy without enforcement.** Block unlogged deployments in the pipeline.

## 5. Try It

1. Create a 5-factor risk scoring sheet for your environment.
2. Compute the success rate for your last 20 changes.

<details><summary>Answer</summary>
Success rate = successful divided by total, reported by band. If higher bands fail more often, that is expected; if lower bands fail as often, your scoring is not discriminating.
</details>

## 6. Recall

Q: What is the purpose of risk-based change approval?
A: To give each change only as much scrutiny as its risk warrants, keeping safety and speed.

Q: What should the CAB focus on?
A: High-risk and failed changes, trends and approval of new standard change templates.

Q: What happens if a standard change keeps failing?
A: It loses pre-approval and returns to normal assessment until fixed.

@@ 3 | TOPIC | Release governance and pipeline controls | Segregation of duties, gates and audit evidence in CI/CD | MUST
# Release governance and pipeline controls

## 1. In Simple Words

**Analogy: a factory quality line.** Each station checks the product and stamps it; the last station will not ship unless every stamp is present. A pipeline is that line, and its stamps are your audit evidence.

## 2. How It Works

Auditors accept modern pipelines as controls if they can show: authorisation of the change, tested code, segregation of duties and a complete record.

**Controls to build into the pipeline:**

| Control | Mechanism | Evidence |
|---|---|---|
| Change authorisation | Pipeline requires a linked approved ticket ID | Ticket reference on every deployment |
| Code review | Branch protection: at least one reviewer who is not the author | Merge request history |
| Automated tests and scans | Unit, integration, SAST, dependency scan, secrets scan must pass | Pipeline logs and reports |
| Segregation of duties | Developers cannot approve their own production deployment | Role-based approvals |
| Artifact integrity | Build once, sign, promote the same artefact | Hashes and signatures |
| Environment promotion | Dev, test, staging, then production, with gates | Promotion records |
| Immutable logs | Pipeline logs shipped to a store developers cannot edit | Log retention |

**Release types:** big-bang (monthly core release), rolling, blue-green and canary. Governance depends on blast radius: canary with automated rollback can be low risk; a data migration is high risk whatever the tooling.

**Release readiness checklist:** scope agreed, tests passed, security sign-off, performance check, rollback plan, communications, support briefed, regulator or partner notification where required, go/no-go decision recorded.

**Feature flags** separate deployment from release; flag changes in production must also be logged and governed since they alter behaviour without a deployment.

DevOps and control align: small frequent changes are easier to test and revert than big releases, so lead time and failure rate usually improve together.

## 3. Worked Example

JBT mobile wallet pipeline stages:

```yaml
stages: [build, test, scan, stage, approve, prod]
rules:
  prod:
    require_ticket: true          # approved change ID in commit trailer
    require_approvals: 1          # approver must differ from author
    require_checks: [unit, integration, sast, dependency, secrets]
    deploy_strategy: canary_10_percent_then_100
    auto_rollback_on: error_rate_above_2_percent
```

(Illustrative pipeline policy, not tied to a specific tool.) Evidence pack for an audit sample: ticket CHG-2041 approved, merge request reviewed by Rahim (author: Nusrat), test report ID, scan report ID, deployment record with timestamp and canary result. Auditor asks for 25 random production deployments; the team exports them by query in minutes and all 25 match approved tickets. Without a pipeline gate, that same request took two weeks of screenshots.

## 4. Pitfalls

- **Pipeline admins can bypass gates.** Restrict and log admin actions.
- **Same person authors and approves.** Enforce through tooling.
- **Build per environment.** You must deploy the tested artefact.
- **Secrets in pipelines.** Use a vault with audit logs.
- **Evidence scattered.** Centralise queries.

## 5. Try It

1. List five pipeline controls for your project with their evidence.
2. Explain how to catch a direct production deployment outside the pipeline.

<details><summary>Answer</summary>
Detect by comparing production deployment records or artefact hashes against pipeline records; any production artefact without a pipeline run is an exception to investigate.
</details>

## 6. Recall

Q: Why build once and promote the same artefact?
A: So what was tested is exactly what is deployed.

Q: How do pipelines support segregation of duties?
A: By enforcing that author and approver differ and by restricting who can trigger production deployment.

Q: What do feature flags need from governance?
A: Logging and approval of flag changes, since they alter production behaviour without a deployment.

@@ 3 | TOPIC | Configuration management and the CMDB | Knowing what you have so you can assess impact | SHOULD
# Configuration management and the CMDB

## 1. In Simple Words

**Analogy: a city map with pipes and cables.** Before digging a road you check the map for gas pipes. Without it, you cut something important. The configuration management database (CMDB) is the map of your IT estate and how pieces depend on each other.

## 2. How It Works

A **configuration item (CI)** is any component that needs managing: server, database, application, certificate, licence, network device, cloud account, contract. The **CMDB** stores CIs, attributes and **relationships** (runs on, depends on, connects to).

Why governance cares: change impact analysis, incident diagnosis, ISO 27001 asset inventory, DR planning, licence compliance, vulnerability prioritisation.

**Data quality is the hard part.** Approaches: automated discovery (agents, cloud APIs, network scans), integration from deployment pipelines, and manual entries for what cannot be discovered. Define an owner for each CI class, required attributes and a reconciliation rule when sources conflict.

Baselines: record approved configurations (golden images, hardening standard such as CIS benchmarks; verify current benchmark versions) and detect **drift** (differences between actual and approved).

Infrastructure as code helps: configuration lives in version control, changes are reviewed, drift is detected by re-planning.

Measures: percentage of production CIs with an owner; accuracy from sampling (does the CMDB match reality?); drift items open.

```mermaid
erDiagram
    SERVICE ||--o{ APPLICATION : "delivered by"
    APPLICATION ||--o{ SERVER : "runs on"
    APPLICATION ||--o{ DATABASE : "uses"
    SERVER }o--|| DATACENTRE : "located in"
    SERVICE }o--o{ VENDOR : "supported by"
```

## 3. Worked Example

Change request: patch the PostgreSQL cluster hosting the ledger. Impact query through the CMDB relationships:

| Step | Result |
|---|---|
| CI: ledger-db-cluster | Production, tier 1 |
| Depends on it | Core banking, mobile wallet, statements |
| Business services affected | Transfers, balance enquiry, statements |
| Owners to notify | 3 application owners, service desk |

Accuracy audit: JBT samples 40 servers from the data centre floor list and checks the CMDB: 36 found with correct attributes, 4 missing or wrong. Accuracy = 36/40 = 90 percent. Target 98 percent; actions: nightly discovery for virtual machines and a rule that a server cannot receive a network VLAN until it has a CI and owner.

## 4. Pitfalls

- **Big-bang CMDB projects.** Start with critical services and expand.
- **Manual-only data.** It decays within weeks.
- **No relationships.** A list of servers cannot do impact analysis.
- **No owner.** Unowned data is wrong data.
- **Confusing asset register and CMDB.** Finance assets and technical CIs overlap but differ.

## 5. Try It

1. Draw the CI relationships for one service you operate.
2. Design an accuracy sampling test.

<details><summary>Answer</summary>
Sample from reality to the CMDB and from the CMDB to reality, since each direction finds different errors (missing CIs versus ghost CIs).
</details>

## 6. Recall

Q: What is a CMDB for?
A: To record configuration items and their relationships to support impact analysis, incident work and audit.

Q: What is configuration drift?
A: A difference between the actual configuration and the approved baseline.

Q: Why sample in both directions when testing accuracy?
A: Reality to CMDB finds missing items; CMDB to reality finds stale items.

@@ 3 | TOPIC | Emergency changes and privileged break-glass access | Fast fixes that stay controlled | MUST
# Emergency changes and privileged break-glass access

## 1. In Simple Words

**Analogy: the fire exit alarm.** In an emergency you break the glass and get through, but an alarm sounds and someone checks afterwards whether it was a real fire. Emergency access and emergency change work the same way: fast now, reviewed after.

## 2. How It Works

**Emergency change** criteria: restoring a service in a major incident, or stopping an imminent severe security or compliance exposure. It is not a way to meet a deadline.

Flow: declare, approve verbally or electronically by an emergency authority (small group, always reachable), implement with a second person watching where possible, record in the change system within a fixed time (for example 24 hours), then **post-implementation review** within days.

**Break-glass accounts:** high-privilege credentials stored in a vault, not used daily. Use triggers alerts, requires a reason or ticket number, may need dual control (two approvers), session recording where possible, and auto-expiry. After use the credentials are rotated.

| Control | Purpose |
|---|---|
| Vault check-out with reason | Traceability |
| Alert to security team | Real-time detection |
| Session recording | Evidence of actions |
| Rotation after use | Limits reuse |
| Monthly review of all uses | Detect abuse |

KPIs: share of changes that are emergency (a healthy level is low and falling), percentage with a completed retrospective record, break-glass uses without matching incident ticket (should be zero).

GRC link: ISO 27001 privileged access control, COBIT managed change, and auditors' ITGC testing of emergency changes all want the same evidence.

## 3. Worked Example

JBT, 02:15: payments queue stuck after a failed schema migration. The on-call lead requests an emergency change, approved by the duty director by phone. The DBA checks out the break-glass account with ticket INC-9012; the vault alerts security; the session is recorded; the fix runs for 12 minutes. Service restored 02:50.

Next day: change record completed (within the 24-hour rule), credentials rotated, and a review held. Monthly numbers: 96 changes, 7 emergency = 7.3 percent (7/96 = 0.0729). The target is below 5 percent. Review finds 4 of 7 were caused by untested migrations, so the policy now requires a migration rehearsal on production-like data for all schema changes.

## 4. Pitfalls

- **Emergency as a habit.** Track the share and analyse causes.
- **Shared break-glass password.** Use vault with individual check-out.
- **No retrospective record.** Enforce deadlines and chase overdue ones.
- **No alerting on use.** Detection is half the control.
- **Permanent elevated access "for convenience".** Use just-in-time.

## 5. Try It

1. Write the emergency change criteria in three bullets.
2. Compute your emergency share for a month.

<details><summary>Answer</summary>
Share = emergency changes divided by all changes. Pair it with root-cause categories so the trend leads to prevention work.
</details>

## 6. Recall

Q: What must happen after an emergency change?
A: It must be recorded and reviewed retrospectively, with causes addressed.

Q: How do break-glass controls detect abuse?
A: Through alerts on use, ticket references, session recording and monthly review.

Q: Why rotate break-glass credentials after use?
A: Because the credentials were exposed to the session and could be reused.

@@ 3 | TOPIC | Measuring change health | Balancing control and delivery metrics | SHOULD
# Measuring change health

## 1. In Simple Words

**Analogy: a car dashboard with both speed and warning lights.** Going fast without warning lights is reckless, and watching only warning lights while parked is pointless. Change governance needs both delivery speed measures and risk and control measures.

## 2. How It Works

Two families of metrics:

| Family | Metrics |
|---|---|
| Delivery (DORA style) | Deployment frequency, lead time for changes, change failure rate, time to restore service |
| Control | Percentage of changes with approved ticket before deployment, emergency share, unauthorised change count, change-caused incidents, overdue post-implementation reviews |

Change failure rate: $\text{CFR} = \dfrac{\text{failed changes}}{\text{total changes}}$.

Detection of **unauthorised change:** compare production change evidence (deployment logs, config drift scans, file integrity monitoring) with approved tickets. Unmatched items are investigated.

Targets by tier avoid one blunt number: a tier 1 system may accept fewer, slower, safer deployments; a tier 3 service may deploy daily.

Show trend and distribution, not only averages: lead time median and 90th percentile. Use control charts or simple monthly trend lines. Beware gaming: if you reward low failure rate alone, teams hide failures; pair with reporting of near misses.

Reporting cadence: monthly operational review; quarterly to the risk committee with exceptions and decisions.

## 3. Worked Example

JBT quarter, mobile wallet versus core banking:

| Measure | Mobile wallet | Core banking |
|---|---|---|
| Deployments | 78 | 3 |
| Failed | 4 | 1 |
| Change failure rate | 4/78 = 5.1 percent | 1/3 = 33 percent |
| Median lead time | 2 days | 21 days |
| Unauthorised changes found | 0 | 2 |

Findings: core banking batches many changes into few releases, so each failure is large; two unauthorised changes were hot fixes applied by a vendor engineer outside the ticket system. Actions: split core releases into smaller increments, and require vendor access only through the vault with a ticket reference. A trend chart is added to the risk committee pack.

## 4. Pitfalls

- **Measuring only speed or only control.** Use both.
- **Comparing teams unfairly.** Different risk profiles need different baselines.
- **Small samples.** One failure in three changes is 33 percent but statistically thin; show counts.
- **Gaming.** Reclassifying failures to improve numbers. Fix: audit samples.
- **Dashboards no one acts on.** Tie metrics to decisions.

## 5. Try It

1. Compute CFR for 60 changes with 5 failures.
2. Choose three control metrics for your policy.

<details><summary>Answer</summary>
5/60 = 8.3 percent. Good control metrics: share with pre-approved ticket, unauthorised change count, emergency share.
</details>

## 6. Recall

Q: What is change failure rate?
A: The proportion of changes that fail or require remediation, equal to failed changes divided by total changes.

Q: Name one metric that detects unauthorised change.
A: Count of production changes found without a matching approved ticket.

Q: Why show counts alongside percentages?
A: Because a percentage from a tiny sample can mislead.
