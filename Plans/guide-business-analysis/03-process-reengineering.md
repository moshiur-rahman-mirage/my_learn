@@ 1 | MODULE | Phase 3 - Business Process Reengineering | Measuring a process, finding root causes and redesigning it | MUST
# Phase 3: Business Process Reengineering

Business process reengineering (BPR) asks a blunt question: if we designed this process today, from scratch, with the technology we have, what would it look like? The aim is large improvement, not polishing. Hammer and Champy popularised the idea in the 1990s; modern practice blends it with Lean and continuous improvement because pure "start over" projects often fail.

This phase measures the as-is, finds causes, applies redesign principles, models and tests the to-be, and plans the change.

```mermaid
flowchart LR
    A["Measure as-is"] --> B["Find root causes"]
    B --> C["Redesign principles"]
    C --> D["Model and simulate to-be"]
    D --> E["Implement and track benefits"]
```

**Prerequisites:** Phases 1 and 2 (the as-is model of Padma Pharma).

@@ 2 | MODULE | Analyse | Metrics and root causes | MUST
# Analyse

**Shared analogy: a doctor reading test results.** You do not operate until you have measurements and a diagnosis. Process metrics are the blood tests; root-cause analysis is the diagnosis.

@@ 3 | TOPIC | Process Performance Metrics and Waste | Cycle time, throughput, work in progress and value-added analysis | MUST
# Process Performance Metrics and Waste

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A supermarket queue has three numbers: how fast people leave (throughput), how long each person waits (cycle time), and how many are standing in line (work in progress). They are linked: a long line with the same exit rate means a longer wait. Business processes obey the same law.

## 2. How It Works
**Core measures:**

| Measure | Meaning | Example |
|---|---|---|
| Cycle time | Elapsed time from start to end of one item | Order to delivery |
| Processing (touch) time | Time someone is actually working | 132 minutes |
| Waiting time | Cycle time minus processing time | 2,190 minutes |
| Throughput | Items completed per period | 900 orders a day |
| Work in progress (WIP) | Items started but not finished | Orders in process |
| First-pass yield | Items right the first time | 94 percent |
| Cost per transaction | Total cost divided by volume | BDT per order |

**Little's law** connects them for a stable process:

$$\text{WIP} = \text{Throughput} \times \text{Cycle time}$$

**Lean waste categories** (often remembered as TIMWOODS): transport, inventory, motion, waiting, over-production, over-processing, defects, skills unused. In office processes the biggest are waiting, rework (defects) and over-processing (extra approvals).

**Value-added analysis:** classify every step as value-adding (the customer would pay for it), business-value-adding (necessary for compliance or control) or non-value-adding (delay, rework, checking the checker). Aim to remove the third, minimise the second.

**Metric hygiene:** use time-stamped data from the system where possible; sample at least 30 cases for manual times; separate average from the long tail (use median and 90th percentile).

```mermaid
pie title Where order time goes (as-is, minutes)
    "Work" : 132
    "Waiting" : 2190
```

## 3. Worked Example
Padma Pharma: throughput 900 orders a day, cycle time 3.2 days.

WIP = 900 x 3.2 = 2,880 orders in process at any time. If cycle time falls to 1.5 days with the same throughput, WIP = 900 x 1.5 = 1,350. That is 1,530 fewer orders being chased, queried and stored in people's heads.

Value classification of the as-is steps (minutes of work):

| Step | Work | Class |
|---|---|---|
| Record on paper | 3 | Non-value (re-keying later) |
| Key into system | 4 | Business-value |
| Check credit by phone | 5 | Business-value (control) |
| Allocate stock | 3 | Business-value |
| Print invoice | 2 | Business-value |
| Pick and pack | 25 | Value-adding |
| Deliver | 90 | Value-adding |

Value-adding: 25 + 90 = 115 of 132 minutes (87 percent of work time) but only 115 / 2,322 = 5.0 percent of elapsed time. The problem is waiting, not working. First-pass yield for invoices: 94 percent (since 6 percent have errors).

## 4. Pitfalls
- **Optimising working time only.** Waiting dominates; attack queues and hand-offs.
- **Averages hiding the tail.** A few very late orders drive complaints; show percentiles.
- **Measuring what is easy.** Pick metrics tied to customer outcomes.
- **Treating control steps as waste.** Compliance steps are business-value; automate rather than delete.
- **Mixing different order types.** Cold items, credit and cash orders differ; segment.

## 5. Try It
Throughput is 40 cases a day and WIP is 120 cases. What is the cycle time?

<details><summary>Answer</summary>

Cycle time = WIP / throughput = 120 / 40 = 3 days.
</details>

## 6. Recall
Q: State Little's law.
A: WIP equals throughput times cycle time.

Q: What is first-pass yield?
A: The share of items completed correctly the first time, without rework.

Q: Which waste is usually largest in office processes?
A: Waiting, along with rework and over-processing.

Q: Why show percentiles as well as averages?
A: Averages hide the long tail of very late items.

@@ 3 | TOPIC | Root Cause Analysis: Five Whys, Fishbone and Pareto | Finding what really causes the pain | MUST
# Root Cause Analysis: Five Whys, Fishbone and Pareto

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
If a tap drips, wiping the floor fixes the symptom for an hour. The cause is a worn washer. Root cause analysis keeps asking "why" until you reach the washer, then counts which causes matter most so you fix the big ones first.

## 2. How It Works
**Five Whys:** ask why repeatedly (usually three to five times) until the answer is a cause you can act on, not a person to blame. It works for single failures; for complex problems use several chains.

**Fishbone (Ishikawa) diagram:** the problem at the head; bones for categories of causes. For processes: People, Process, Systems, Data, Policy, Environment. Brainstorm causes into the bones.

**Pareto analysis:** count occurrences by cause, sort descending, compute cumulative percentage. Typically a few causes account for most defects (the 80/20 pattern, not a law).

**Process of RCA:**
1. Define the problem with data (what, where, how often).
2. Collect examples (at least 30 to 50 cases).
3. Generate causes (fishbone), test them with data.
4. Quantify by Pareto.
5. Verify the cause (if fixed, does the problem go away?).
6. Choose countermeasures.

**Beware correlation:** two things moving together do not prove cause; test with a change or by looking at cases without the supposed cause.

```mermaid
mindmap
  root((Invoice errors 6 percent))
    People
      Rushed order desk
      No training on bonus rules
    Process
      Paper then re-key
      No second check
    Systems
      Prices in Excel
      No bonus field
    Data
      Old price lists
      Duplicate customers
```

## 3. Worked Example
Five Whys on "wrong price on invoice":
1. Why was the price wrong? The clerk typed an old price.
2. Why? The clerk used last month's Excel price list.
3. Why? The ERP price list is not maintained; Excel is easier.
4. Why? Updating the ERP price list needs three approvals and takes 2 weeks.
5. Why? No fast path for routine price updates. Root cause: price governance.

Pareto on a sample of 500 invoice errors (counts), verified by calculation:

| Cause | Count | Share | Cumulative |
|---|---|---|---|
| Wrong price | 190 | 38 percent | 38 percent |
| Wrong quantity | 120 | 24 percent | 62 percent |
| Bonus not applied | 90 | 18 percent | 80 percent |
| Wrong batch | 60 | 12 percent | 92 percent |
| Other | 40 | 8 percent | 100 percent |

The first three causes are 80 percent of errors. A single price list owned by Sales with a fast approval path, plus a bonus field in order entry, addresses 56 percent (wrong price and bonus) immediately. Quantity errors (24 percent) point to re-keying, solved by capturing orders once at source.

## 4. Pitfalls
- **Stopping at "human error".** Ask why the system allowed the error.
- **Blaming individuals.** The goal is a fixable cause in the process.
- **Brainstorming without data.** Test causes with counts.
- **Pareto on too few cases.** Collect enough to be representative.
- **Fixing the smallest bar first.** Start with the largest effect for the least effort.

## 5. Try It
Run a Five Whys for "delivery arrived after the pharmacy closed".

<details><summary>Answer</summary>

Example chain: truck left late; loading finished late; picking started late; allocation was delayed; credit approval by phone queue. Root cause: manual credit approvals; countermeasure: automatic credit check.
</details>

## 6. Recall
Q: What is the Pareto principle in analysis?
A: A small number of causes usually account for most of the defects.

Q: What are common fishbone categories for processes?
A: People, process, systems, data, policy, environment.

Q: When to stop asking why?
A: When the answer is a cause you can act on in the process.

Q: Why quantify causes?
A: To prioritise fixes by effect, not by opinion.

@@ 2 | MODULE | Redesign | Principles, to-be design and tests of the new process | MUST
# Redesign

**Shared analogy: redesigning a kitchen.** You do not repaint the old layout. You watch how the cook moves, notice the fridge is far from the stove, and rebuild the workflow so ingredients come to the cook, not the other way round.

@@ 3 | TOPIC | BPR Principles and Redesign Heuristics | Eliminate, simplify, integrate, automate and rethink the process | MUST
# BPR Principles and Redesign Heuristics

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
When redesigning a school timetable you ask: can we drop a class (eliminate), merge two similar classes (combine), move something to the same room (reduce travel), or use a bell instead of a person to announce changes (automate)? Redesign heuristics are those questions for processes.

## 2. How It Works
**The ESIA checklist** (a common summary, here with an extra R):
- **Eliminate**: remove steps that add no value (duplicate data entry, approvals that never reject).
- **Simplify**: fewer forms, rules, exceptions.
- **Integrate**: connect systems and roles so data is captured once; empower one person to complete the case ("case worker").
- **Automate**: rules, calculations, notifications, document generation.
- **Rethink**: change the order, location or policy (do it at the customer's place, in parallel, at source).

**Heuristics from the BPR literature (paraphrased):**
1. Capture data once, at the source.
2. Do tasks in parallel instead of in sequence.
3. Decision points where the work is done (decentralise decisions; central rules).
4. Reduce hand-offs and checks; build quality in.
5. Offer a single point of contact for the customer.
6. Handle exceptions separately from the standard flow (straight-through processing for the 80 percent).
7. Use technology to enable, not to copy the old process.

**Redesign alternatives** are compared on benefit, cost, risk, time and fit. Tools: weighted scoring, pilot.

**Risk of BPR:** large upheaval, resistance, loss of tacit knowledge, over-promising. Many organisations prefer incremental redesign or staged waves with pilots.

**Rule: automate after simplifying.** Automating a bad process makes errors faster.

```mermaid
flowchart TD
    AS["As-is step list"] --> Q1{"Adds value or required by control?"}
    Q1 -- "No" --> EL["Eliminate"]
    Q1 -- "Yes" --> Q2{"Can it be simpler?"}
    Q2 -- "Yes" --> SI["Simplify"]
    Q2 -- "No" --> Q3{"Rule-based and repeatable?"}
    Q3 -- "Yes" --> AU["Automate"]
    Q3 -- "No" --> KP["Keep with a clear owner"]
```

## 3. Worked Example
Applying the checklist to Padma's as-is steps:

| As-is step | Idea | To-be |
|---|---|---|
| Record on paper | Eliminate | Order captured once in app or by order desk screen |
| Key into system | Integrate | Pharmacy app and rep tablet write directly to ERP |
| Check credit by phone | Automate | Automatic credit check on order entry; exceptions to finance |
| Allocate stock | Automate | FEFO allocation by the system |
| Print invoice | Automate and rethink | Invoice generated at dispatch (no clerk) |
| Pick and pack | Keep | Pick list sorted by location |
| Deliver | Rethink | Route planning, pharmacy signs on a tablet |

Effect on steps: 7 as-is steps become 5 (record and key merge; print becomes automatic). Hand-offs fall from 5 to 2 (Order system to Warehouse; Warehouse to Driver), the credit exception path only affects about 10 percent of orders (assumed from sample), so 90 percent of orders flow straight through without manual touch. Expected manual touch per order falls from 132 minutes to about 40 (pick and pack 25, a quick check 5, delivery handled separately in driver time). The number 40 is an estimate to validate in the pilot.

## 4. Pitfalls
- **Automating the old process.** Redesign first, then automate.
- **Designing without the front line.** Include the people who do the work in workshops.
- **Over-redesign (big bang).** Pilot in one depot and measure.
- **Removing controls with the waste.** Keep necessary controls, make them automatic.
- **No ownership of the new process.** Appoint a process owner with authority.

## 5. Try It
Apply ESIA to a process "expense claim approved by three managers sequentially".

<details><summary>Answer</summary>

Eliminate the third approval (never rejects), simplify the form, integrate with the accounting system, automate approvals under a limit; rethink: approve in parallel.
</details>

## 6. Recall
Q: What do the letters ESIA stand for here?
A: Eliminate, simplify, integrate, automate (with rethink as an additional prompt).

Q: What should come first, simplify or automate?
A: Simplify first; automating a bad process just makes errors faster.

Q: What is straight-through processing?
A: Handling standard cases end to end without manual intervention, with exceptions routed separately.

Q: Why pilot a redesign?
A: To test assumptions and measure real effects before wide rollout.

@@ 3 | TOPIC | To-Be Process Design and Simulation | Modelling the new process and estimating its performance | SHOULD
# To-Be Process Design and Simulation

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
Before moving the walls in a restaurant, you simulate how waiters will walk. A simulation of a process runs many imaginary orders through the new design and shows where queues will form, before anyone spends money.

## 2. How It Works
**To-be model**: the same notation as the as-is, with new tasks, roles and systems, plus exceptions. Keep a traceability link from each as-is pain point to the design change that addresses it.

**Simulation inputs:** arrival rate, processing time distribution per task, resource counts and calendars, probabilities at gateways (for example 10 percent credit exceptions), cost per resource.

**Simulation outputs:** average and 90th percentile cycle time, resource utilisation, queue lengths, bottlenecks, cost per case.

**Quick capacity calculation (without a tool):**

$$\text{Resources needed} = \frac{\text{arrivals per day} \times \text{minutes per case}}{\text{available minutes per resource} \times \text{target utilisation}}$$

Utilisation above about 85 percent makes queues grow quickly; keep headroom for variation.

**What-if scenarios:** (a) volume rises 20 percent; (b) 40 percent of orders arrive by app; (c) credit exceptions double. Compare outcomes.

**Validation of the model**: replay the as-is parameters and check the simulator reproduces known measures (within about 10 percent); only then trust the to-be results.

**Pilot as real simulation:** run the to-be in one depot for 4 to 6 weeks, compare KPIs with a control depot.

```mermaid
flowchart LR
    ORD["Orders: app, rep, call"] --> ENT["Order entry (single screen)"]
    ENT --> AUTO{"Credit and stock automatic OK?"}
    AUTO -- "About 90 percent" --> PICK["Pick and pack"]
    AUTO -- "About 10 percent" --> EXC["Exception desk"]
    EXC --> PICK
    PICK --> DEL["Deliver and e-sign"]
    DEL --> INV["Invoice posted"]
```

## 3. Worked Example
Order-entry capacity at Padma Pharma (900 orders a day, 4 minutes to key an order, 8 working hours = 480 minutes per clerk, target utilisation 85 percent).

As-is: all orders keyed. 900 x 4 = 3,600 minutes. Clerks = 3,600 / (480 x 0.85) = 3,600 / 408 = 8.82, so 9 clerks.

To-be scenario: 40 percent of orders arrive by app (no keying), exception handling adds 5 minutes for 10 percent of orders:
- Keyed orders: 540 x 4 = 2,160 minutes.
- Exceptions: 90 x 5 = 450 minutes.
- Total 2,610 minutes. Clerks = 2,610 / 408 = 6.4, so 7 clerks.

If app share reaches 70 percent: keyed 270 x 4 = 1,080; exceptions 450; total 1,530; clerks = 3.75, so 4. The model shows the staffing implication of adoption speed; reassignment and retraining are part of the change plan, and the number of clerks affected (up to 5) must be handled honestly with HR.

## 4. Pitfalls
- **Using averages only.** Variation creates queues; model distributions where tools allow.
- **Assuming 100 percent utilisation.** Plan 80 to 85 percent.
- **Untested probabilities.** The 10 percent exception rate must be checked on data.
- **Simulating without validating the baseline.** Reproduce the as-is first.
- **Hiding people effects.** Staff changes belong in the business case and change plan.

## 5. Try It
With 600 orders a day, 3 minutes each, 480 minute shifts and 80 percent utilisation, how many staff?

<details><summary>Answer</summary>

600 x 3 = 1,800 minutes; 480 x 0.8 = 384; 1,800 / 384 = 4.69, so 5 staff.
</details>

## 6. Recall
Q: What inputs does a process simulation need?
A: Arrival rate, task times, resources and calendars, and gateway probabilities.

Q: Why avoid 100 percent utilisation?
A: Queues and waiting grow sharply as utilisation approaches 100 percent.

Q: How do you validate a simulation model?
A: Reproduce the measured as-is performance before trusting to-be results.

Q: What is a pilot?
A: A limited real run of the new process, compared with a control, to measure actual effects.

@@ 3 | TOPIC | Implementing BPR: Change, Benefits and Continuous Improvement | Rollout, resistance, benefit tracking and keeping gains | SHOULD
# Implementing BPR: Change, Benefits and Continuous Improvement

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
A new road layout works only if drivers learn it, signs are put up, and someone checks accidents have dropped. After going live, the road still needs maintenance. Process change is the same: design is one third; adoption and follow-through are the rest.

## 2. How It Works
**Implementation steps:**
1. Confirm the to-be and the business case with the sponsor.
2. Plan the rollout: pilot depot, then waves.
3. Prepare people: role changes, training, new KPIs and incentives aligned to the new process.
4. Prepare systems and documents: procedures, work instructions, forms.
5. Go live with support (floor walkers, hotline).
6. Measure, compare with baseline, adjust.
7. Hand over to the process owner for continuous improvement.

**Change levers:** sponsorship, clear "why", involvement of staff in design, quick wins, training, and consequences (old paths closed). A model such as ADKAR or Kotter can structure the change (verify current terminology of any model you cite).

**Resistance:** treat as information. Typical causes: job fear, loss of control, extra work, no trust. Respond with honest messages, retraining paths, and by involving sceptics as testers.

**Benefit tracking:** baseline, target, measurement method, owner, date, realised value. Report monthly for a year. Benefits not tracked are not delivered.

**Sustain:** process owner reviews KPIs; PDCA cycles (plan, do, check, act); a lightweight improvement backlog; audits of compliance with the new procedure. Define a **control chart** or threshold to detect drift.

$$\text{Benefit realisation} = \frac{\text{achieved improvement}}{\text{targeted improvement}} \times 100$$

```mermaid
timeline
    title Padma Pharma redesign rollout
    Month 1 : Design signed off : Pilot depot prepared
    Month 2 : Pilot in Dhaka depot : Measure vs control
    Month 4 : Wave 1 depots (2)
    Month 6 : Wave 2 depots (3)
    Month 9 : Hand over to process owner
```

## 3. Worked Example
KPI tracker after the pilot (Dhaka depot), against baseline and target:

| KPI | Baseline | Target | Month 2 actual | Realisation |
|---|---|---|---|---|
| Order-to-delivery (days) | 3.2 | 1.5 | 2.1 | (3.2 - 2.1) / (3.2 - 1.5) = 1.1 / 1.7 = 65 percent |
| Invoice error rate | 6 percent | 2 percent | 3 percent | 3 / 4 = 75 percent |
| DSO (days) | 62 | 45 | 58 | 4 / 17 = 24 percent |

DSO moves slowly because it depends on customer payment behaviour and collection process changes that come later (reminders at day 25). The BA reports honestly: 2 of 3 KPIs are on track; DSO needs the collections redesign in Wave 1. The sponsor approves expanding the pilot while adding the collection reminders.

## 4. Pitfalls
- **Declaring victory at go-live.** Measure for months; benefits fade without ownership.
- **New KPIs that conflict with old incentives.** Align targets, or staff revert.
- **No fallback during pilot.** Keep a documented fallback for critical failures.
- **Hiding job impacts.** Mistrust grows; be honest and offer retraining.
- **Process owner without authority.** Give budget and decision rights.

## 5. Try It
Compute benefit realisation for a KPI: baseline 6 percent, target 2 percent, actual 3.5 percent.

<details><summary>Answer</summary>

(6 - 3.5) / (6 - 2) = 2.5 / 4 = 62.5 percent.
</details>

## 6. Recall
Q: What is the purpose of a pilot rollout?
A: To test the redesign on a small scale and learn before wider deployment.

Q: How is benefit realisation calculated?
A: Achieved improvement divided by targeted improvement, as a percentage.

Q: Who maintains the process after the project?
A: The process owner, using KPIs and PDCA improvement cycles.

Q: How should resistance be treated?
A: As information about concerns that can be addressed.
