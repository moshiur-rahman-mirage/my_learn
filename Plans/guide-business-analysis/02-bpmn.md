@@ 1 | MODULE | Phase 2 - BPMN 2.0 Process Modelling | A shared visual language for business processes | MUST
# Phase 2: BPMN 2.0 Process Modelling

Business Process Model and Notation (BPMN 2.0, an OMG standard; ISO/IEC 19510) is the standard language for drawing how work flows. A BPMN diagram lets finance, warehouse and developers read the same picture and agree on it. It is also exact enough that tools can execute it.

This phase moves from the simplest symbols to collaboration, events, sub-processes, data and good modelling style, and ends with a complete as-is model of Padma Pharma's order-to-cash.

```mermaid
flowchart LR
    A["Core elements"] --> B["Pools, lanes, messages"]
    B --> C["Events"]
    C --> D["Sub-processes and loops"]
    D --> E["Data and artefacts"]
    E --> F["Style and as-is model"]
```

Note: Mermaid has no BPMN notation, so diagrams in these notes are Mermaid flowcharts that mimic BPMN with labels (a diamond for a gateway, rounded boxes for tasks). Draw the real thing in a BPMN tool such as bpmn.io or Camunda Modeler.

**Prerequisites:** Phase 1.

@@ 2 | MODULE | BPMN building blocks | Elements, collaboration and events | MUST
# BPMN building blocks

**Shared analogy: road signs.** Every country uses the same circle, triangle and arrow shapes so drivers from anywhere can read the road. BPMN symbols are road signs for work: the shape tells the type, the label tells the specific meaning.

@@ 3 | TOPIC | BPMN Core Elements: Events, Activities, Gateways and Flows | The four families of symbols and how to combine them | MUST
# BPMN Core Elements: Events, Activities, Gateways and Flows

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
Think of a board game. Events are the start and finish squares (and special squares along the way), activities are the actions you take on your turn, gateways are forks where you choose or split paths, and arrows are the path from square to square. BPMN is a board for work.

## 2. How It Works
**Flow objects:**

| Family | Shape | Meaning | Naming convention |
|---|---|---|---|
| Event | Circle: thin (start), double (intermediate), thick (end) | Something that happens | Noun plus past participle: "Order received" |
| Activity | Rounded rectangle | Work to be done | Verb plus noun: "Check credit" |
| Gateway | Diamond | Decision, split or merge | Question on exclusive gateway: "Credit OK?" |

**Task types:** user task (a human uses a system), manual task, service task (system-only), send/receive task, script task, business rule task.

**Gateways:**
- **Exclusive (XOR)**: exactly one outgoing path chosen by condition.
- **Parallel (AND)**: all outgoing paths run in parallel; join waits for all.
- **Inclusive (OR)**: one or more paths depending on conditions.
- **Event-based**: waits for the first of several events.

**Flows:** sequence flow (solid arrow) within one pool; conditions on outgoing flows from gateways, with a default flow.

**Rules of thumb:**
1. Every process has at least one start and one end event.
2. Every path should end in an end event.
3. Use matching split and join gateways (an XOR split joins with an XOR merge, an AND split with an AND join).
4. Label all gateway outputs with conditions.

The BPMN 2.0 file is XML. A minimal process (checked for well-formedness and valid references with a script):

```xml
<process id="orderToCash" isExecutable="false">
  <startEvent id="start" name="Order received"/>
  <userTask id="checkCredit" name="Check credit"/>
  <exclusiveGateway id="gw1" name="Credit OK?"/>
  <userTask id="allocate" name="Allocate stock"/>
  <endEvent id="rejected" name="Order rejected"/>
  <endEvent id="done" name="Order ready"/>
  <sequenceFlow id="f1" sourceRef="start" targetRef="checkCredit"/>
  <sequenceFlow id="f2" sourceRef="checkCredit" targetRef="gw1"/>
  <sequenceFlow id="f3" name="Yes" sourceRef="gw1" targetRef="allocate"/>
  <sequenceFlow id="f4" name="No" sourceRef="gw1" targetRef="rejected"/>
  <sequenceFlow id="f5" sourceRef="allocate" targetRef="done"/>
</process>
```

```mermaid
flowchart LR
    S(("Order received")) --> A["Check credit"]
    A --> G{"Credit OK?"}
    G -- "Yes" --> B["Allocate stock"]
    G -- "No" --> R(("Order rejected"))
    B --> E(("Order ready"))
```

## 3. Worked Example
Model: "Prepare delivery" at a Padma depot. After allocation, picking and printing the invoice can happen in parallel, but loading the truck needs both.

1. Start event: "Allocation confirmed".
2. Parallel split gateway (AND).
3. Branch 1: "Pick items". Branch 2: "Print invoice and challan".
4. Parallel join gateway (AND): continues only when both are complete.
5. Task: "Load truck".
6. End event: "Delivery dispatched".

If you wrongly used an exclusive merge, the truck would be loaded twice (once after each branch). If you used an exclusive split, only one branch would run. The gateway choice is a business statement, not decoration.

Quick check of the elapsed time: pick 40 minutes, print 10 minutes in parallel; elapsed = max(40, 10) = 40 minutes, not 50. Parallelism saves 10 minutes per delivery.

## 4. Pitfalls
- **Tasks named with nouns only** ("Credit"). Use verb plus noun so the action is clear.
- **Mismatched gateways.** A parallel split with an exclusive merge deadlocks or duplicates; match them.
- **Multiple start events without meaning.** Use one start unless there are genuinely separate triggers.
- **Unlabeled decision branches.** Readers guess; label each condition.
- **Modelling system clicks.** Keep tasks at a business level, not "click save".

## 5. Try It
Model: "A refund request is checked. If the amount is under BDT 5,000 approve automatically; otherwise a manager approves. Then the refund is paid."

<details><summary>Answer</summary>

Start "Refund requested", task "Check request", exclusive gateway "Amount under 5,000?"; Yes to "Auto approve", No to "Manager approves"; merge exclusive gateway; task "Pay refund"; end "Refund paid".
</details>

## 6. Recall
Q: What does a double-lined circle represent in BPMN?
A: An intermediate event, something that happens during the process.

Q: Exclusive versus parallel gateway?
A: Exclusive chooses exactly one path; parallel starts all paths and the join waits for all.

Q: How should activities be named?
A: Verb plus noun, for example "Check credit".

Q: What should every process have?
A: At least one start event and an end event for each path.

@@ 3 | TOPIC | Pools, Lanes and Message Flows | Showing who does what and how participants communicate | MUST
# Pools, Lanes and Message Flows

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
Picture a relay race with swimming lanes labelled by runner. Each lane shows who carries the baton at which stage. A pool is a whole team's track; messages are notes passed between different teams.

## 2. How It Works
**Pool**: one participant (organisation or role at a high level), containing its own process. **Lane**: a subdivision of a pool for roles, departments or systems.

**Sequence flow** stays inside a pool and cannot cross pool boundaries. **Message flow** (dashed arrow, open circle at origin) connects different pools and carries information (an order, an invoice, a confirmation).

**Collaboration diagram:** two or more pools. The partner pool may be "black box" (collapsed, with no internal detail) when you do not control it, for example the customer or the bank.

**Choosing lanes:**
- Roles (order desk, warehouse picker) for as-is analysis.
- Departments for cross-functional processes.
- Systems (ERP, field app) to show automation.

**Reading tips:** hand-offs happen when the sequence flow crosses a lane boundary. Hand-offs are where delays and errors accumulate, so count them.

**Collaboration versus choreography.** A collaboration shows each participant's internal process. A choreography shows only the message exchange. Use choreography for contracts between organisations.

$$\text{Hand-offs} = \text{number of sequence flows that cross lane boundaries}$$

```mermaid
flowchart LR
    subgraph Pharmacy
        P1(("Need stock")) --> P2["Place order"]
        P6["Receive goods and sign"]
    end
    subgraph Order desk
        O1["Check credit"] --> O2["Confirm order"]
    end
    subgraph Warehouse
        W1["Pick and pack"] --> W2["Dispatch"]
    end
    P2 -. "Order message" .-> O1
    O2 --> W1
    W2 -. "Goods and challan" .-> P6
```

## 3. Worked Example
Hand-off count for Padma's as-is process, listing steps in order with the lane responsible:

| Step | Lane |
|---|---|
| 1 Take phone order | Order desk |
| 2 Write on paper | Order desk |
| 3 Key into system | Order desk |
| 4 Check credit by phone | Finance |
| 5 Allocate stock | Warehouse |
| 6 Print invoice | Order desk |
| 7 Pick and pack | Warehouse |
| 8 Deliver | Driver |

Lane changes: 3 to 4 (Order desk to Finance), 4 to 5 (Finance to Warehouse), 5 to 6 (Warehouse to Order desk), 6 to 7 (Order desk to Warehouse), 7 to 8 (Warehouse to Driver) = 5 hand-offs across 8 steps. The redesign target is 2 hand-offs: system credit check (no hand-off) and automatic invoice at dispatch. Fewer hand-offs reduce waiting and transcription errors.

## 4. Pitfalls
- **Sequence flow between pools.** Illegal in BPMN; use message flow.
- **Too many lanes.** Cluttered diagrams hide the story; combine small roles.
- **Lanes for individuals.** People change jobs; use roles.
- **Forgetting the customer pool.** Orders and deliveries begin and end with them.
- **Showing internals of partners you do not control.** Use a collapsed pool.

## 5. Try It
Count the hand-offs for: clerk A creates a request; manager B approves; clerk A pays.

<details><summary>Answer</summary>

Two hand-offs: A to B and B back to A.
</details>

## 6. Recall
Q: What connects two pools?
A: Message flows (dashed arrows), not sequence flows.

Q: What do lanes represent?
A: Roles, departments or systems inside a participant's pool.

Q: Why count hand-offs?
A: Each lane change is a chance for delay and error.

Q: When to use a collapsed pool?
A: For a partner whose internal process you do not control or need.

@@ 3 | TOPIC | Events in Depth: Timers, Messages, Errors and Boundaries | Modelling waiting, triggers, deadlines and exceptions | MUST
# Events in Depth: Timers, Messages, Errors and Boundaries

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Real life is full of "if the parcel does not arrive in 3 days, call the courier" and "if the pharmacy phones to cancel, stop packing". Events are how BPMN says "something happens" and "wait until". Boundary events are alarms attached to a task.

## 2. How It Works
**Event position:** start (begins process), intermediate (during process), end (finishes a path).

**Event definitions** (the icon inside):

| Icon | Meaning | Example |
|---|---|---|
| None | Plain | Start: "Process begins" |
| Message | Receive or send a message | "Order received" |
| Timer | At a time or after a duration | "After 7 days" |
| Error | Technical or business failure | "Payment failed" |
| Escalation | Notify upward but continue | "Delay escalated" |
| Signal | Broadcast to many | "Price list changed" |
| Conditional | When a condition becomes true | "Stock below minimum" |
| Terminate | Ends the whole process | Fraud stop |

**Throwing versus catching.** A catching event waits (start events, most intermediate); a throwing event sends (end message, intermediate throw).

**Boundary events** attach to the border of an activity. Interrupting (solid double line): when it fires, the task is cancelled. Non-interrupting (dashed): the task continues and a parallel path starts.

**Patterns:**
- **Timeout**: timer boundary event on a waiting task, leading to reminders or escalation.
- **Cancellation**: message boundary on "Pick and pack" for customer cancellation.
- **Error handling**: error boundary on a service task, with compensation or manual path.

**Event-based gateway** waits for the first of several events (customer payment versus 30-day timer).

```mermaid
flowchart LR
    S(("Invoice issued")) --> W{"Wait for first event"}
    W -- "Payment received" --> P["Reconcile payment"]
    W -- "30 days elapsed" --> R["Send reminder"]
    R --> W
    P --> E(("Invoice closed"))
```

## 3. Worked Example
Collections at Padma Pharma (credit sale, due in 30 days).

1. Start: "Invoice issued".
2. Event-based gateway with two catches: message "Payment received" or timer "30 days".
3. Timer path: "Send reminder", then another timer of 15 days, then "Escalate to finance head" (escalation, non-interrupting).
4. Payment path: "Reconcile payment" then end "Invoice closed".

Timeline calculation: invoice day 0, due day 30, reminder at day 30, escalation at day 45. If average payment arrives day 62 (DSO), the reminder and escalation each triggered for most invoices, a sign the reminder timing may be too late. Redesign: first reminder at day 25 (5 days before due), second at day 31. Moving the first reminder earlier is a single timer change on the diagram, which shows why timers belong in the model rather than in someone's memory.

## 4. Pitfalls
- **Using a task "wait for payment".** Waiting is an event, not work.
- **Interrupting when you meant non-interrupting.** An escalation should not cancel the original task.
- **Unhandled exceptions.** Add paths for failures and cancellations.
- **Timer without a clear duration.** State the unit and the reference time.
- **Overusing exotic events.** Use the few that readers understand.

## 5. Try It
Model: "If the pharmacy does not accept the delivery within 2 hours, the driver calls the depot."

<details><summary>Answer</summary>

Task "Wait for acceptance" with a timer boundary (2 hours, non-interrupting or interrupting) leading to "Driver calls depot".
</details>

## 6. Recall
Q: Interrupting versus non-interrupting boundary event?
A: Interrupting cancels the host task when it fires; non-interrupting starts a parallel path and lets the task continue.

Q: What does an event-based gateway do?
A: Waits for the first of several events and follows that path.

Q: Which is a catching event?
A: One that waits for a trigger, such as a message start event.

Q: Why model a wait as an event?
A: Waiting is not work; events show triggers and time clearly.

@@ 2 | MODULE | Structure and style | Sub-processes, data and good modelling habits | SHOULD
# Structure and style

**Shared analogy: a book with chapters.** A good book has a table of contents (high level) and chapters with detail. A process model works the same way: a short top-level story, with detail hidden in sub-processes, so readers can zoom in only where needed.

@@ 3 | TOPIC | Sub-Processes, Call Activities and Loops | Managing complexity with hierarchy and repetition | SHOULD
# Sub-Processes, Call Activities and Loops

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
A recipe says "make the sauce" in one line and gives the sauce method in its own box. If three recipes need the same sauce, you refer to one shared page instead of copying it. BPMN has the same idea: sub-processes hide detail and call activities reuse shared processes.

## 2. How It Works
| Element | What it is | Use |
|---|---|---|
| Embedded sub-process | A collapsed group of steps inside the parent | Organise detail |
| Event sub-process | Sub-process triggered by an event inside a parent | Exception handling, cancellation |
| Call activity | Calls a separate, reusable process | "Credit check" used by several processes |
| Transaction sub-process | A group that completes together or compensates | Booking multi-part actions |
| Ad-hoc sub-process | Tasks in any order | Knowledge work |

**Repetition markers:**
- **Loop**: repeat until a condition is met (retry delivery).
- **Parallel multi-instance**: one instance per item at the same time (pick each order line).
- **Sequential multi-instance**: one instance after another (approve each level in order).

**Hierarchy guideline:** a diagram should fit on one page with 7 plus or minus 2 main elements. Level 1: value chain. Level 2: process. Level 3: sub-process detail.

**Reuse**: build a library of call-activity processes (credit check, customer creation, approvals). Changing the shared process updates all callers.

**Compensation**: a compensating task undoes completed work (credit note reverses an invoice), triggered by a compensation event, instead of pretending the work never happened.

```mermaid
flowchart TB
    subgraph Parent["Order fulfilment"]
        A["Confirm order"] --> B["Pick order lines (multi-instance)"]
        B --> C["Dispatch"]
    end
    subgraph Shared["Call activity: Credit check"]
        S1["Fetch exposure"] --> S2["Compare with limit"]
    end
    A -. "calls" .-> S1
```

## 3. Worked Example
Order fulfilment with 12 lines. Pick lines in parallel using two pickers.

- Each line takes 4 minutes. Sequential: 12 x 4 = 48 minutes.
- Parallel with 2 pickers: 12 / 2 = 6 lines each = 24 minutes.
- The BPMN model uses a parallel multi-instance task "Pick order line" with collection "order lines". The completion condition: all instances finished.

Credit check is a call activity: used by order entry, quotation and reorder processes. When finance changes the rule from "exposure under limit" to "exposure plus order under limit and no overdue above 60 days", they edit one process and all three callers inherit it. For the picking time, 24 minutes versus 48 saves 24 minutes per order; at 900 orders a day that is only available if the lines are split across a team, so the improvement assumption depends on labour availability, which the BA records as an assumption.

## 4. Pitfalls
- **Copy-pasting shared steps.** Updates diverge; use call activities.
- **Deeply nested sub-processes.** Readers get lost; limit to three levels.
- **Parallel multi-instance for tasks that must be sequenced.** Order matters in approvals; use sequential.
- **Hiding critical paths in collapsed sub-processes.** Show decisions at the right level.
- **No exception sub-process.** Cancellations and failures need a home.

## 5. Try It
Model: "Each invoice line is checked for correct VAT; when all lines are checked, the invoice is posted."

<details><summary>Answer</summary>

Parallel multi-instance task "Check VAT of line", then a task "Post invoice" after all instances finish.
</details>

## 6. Recall
Q: Embedded sub-process versus call activity?
A: An embedded sub-process is part of its parent; a call activity invokes a separate reusable process.

Q: When use sequential multi-instance?
A: When items must be handled one after another, such as multi-level approvals.

Q: What does a compensation task do?
A: Reverses the effect of completed work, such as issuing a credit note.

Q: How many hierarchy levels are advisable?
A: About three; deeper nesting confuses readers.

@@ 3 | TOPIC | Data, Artefacts and Business Rules in BPMN | Documents, data stores, annotations and decision tasks | SHOULD
# Data, Artefacts and Business Rules in BPMN

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
A recipe lists the steps but also the ingredients and where they are stored. In BPMN, steps are flow objects and the "ingredients" are data objects and stores that show which information goes in or out.

## 2. How It Works
**Data elements:**
- **Data object**: a document or information used in a process instance (order, invoice).
- **Data store**: persistent storage outside the instance (ERP database, customer file).
- **Data input and output**: process-level inputs and outputs.
- Dotted **data associations** connect tasks to data.

**Artefacts:** text annotations (comments), groups (visual grouping, no semantics).

**Business rules and decisions.** A **business rule task** invokes a decision. DMN (Decision Model and Notation, another OMG standard) describes decision tables. Keep rules out of the flow: the diagram says "Determine discount", the table says how.

**Decision table anatomy (DMN hit policy "first" or "unique"):**

| Customer class | Order value (BDT) | Discount |
|---|---|---|
| A | 100,000 or more | 4 percent |
| A | under 100,000 | 2 percent |
| B | 100,000 or more | 2 percent |
| B | under 100,000 | 0 percent |
| C | any | 0 percent |

**Why separate rules?** Rules change faster than process flow; business people can maintain a table; tests can cover every row.

**Documentation properties:** name, owner, version, purpose, trigger, inputs, outputs, KPIs, systems, regulations. Store them with the model.

```mermaid
flowchart LR
    T1["Enter order"] --> T2["Determine discount (business rule)"]
    T2 --> T3["Confirm order"]
    D1[("Customer master")] -.-> T2
    D2["Order document"] -.-> T1
    N["Rule table owned by Sales head"] -.- T2
```

## 3. Worked Example
Test the decision table from the previous section as code (run and output verified):

```python
def discount(cls, value):
    if cls == "A": return 4 if value >= 100000 else 2
    if cls == "B": return 2 if value >= 100000 else 0
    return 0

cases = [("A", 150000), ("A", 90000), ("B", 100000), ("B", 50000), ("C", 500000)]
for c, v in cases:
    print(c, v, discount(c, v))
```

```
A 150000 4
A 90000 2
B 100000 2
B 50000 0
C 500000 0
```

Each test row corresponds to a table row: a BA can send this to the developer as the acceptance data. A boundary case (B at exactly 100,000) shows the "or more" interpretation; the table must say clearly whether 100,000 belongs to the upper band. Cost: an order of BDT 150,000 for class A gets 4 percent, which is BDT 6,000 discount.

## 4. Pitfalls
- **Rules buried in gateway labels.** Complex decisions cannot be tested; use a table.
- **Overlapping or gapped rows.** Check the table covers every case once.
- **Data objects on everything.** Show only data that matters to understanding.
- **No rule owner.** Changes stall; name an owner.
- **Annotations that restate the labels.** Add only new information.

## 5. Try It
Add a row so that class A customers with order value over 500,000 get 6 percent, and say what else must change.

<details><summary>Answer</summary>

Split the A rows into three bands: under 100,000: 2; 100,000 to 500,000: 4; over 500,000: 6. The upper bound of the middle band must be stated unambiguously; update tests.
</details>

## 6. Recall
Q: What is the difference between a data object and a data store?
A: A data object exists within a process instance; a data store persists beyond it.

Q: Why use decision tables for rules?
A: They are testable, readable by business people and easy to change without redrawing the process.

Q: What does DMN stand for?
A: Decision Model and Notation.

Q: What must a decision table avoid?
A: Overlapping rows and uncovered cases.

@@ 3 | TOPIC | BPMN Modelling Style and the As-Is Order-to-Cash Model | Conventions for readable diagrams, applied to Padma Pharma | MUST
# BPMN Modelling Style and the As-Is Order-to-Cash Model

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A well-written map has a legend, uses the same symbols everywhere, and does not try to show every footpath. Style rules make a BPMN diagram readable by someone who was not in the room.

## 2. How It Works
**Style conventions:**
- Model left to right; keep the main (happy) path straight.
- Name tasks verb plus noun; events as state; gateways as questions.
- One start event; explicit end events with meaning.
- Keep lines from crossing; align elements.
- Limit one diagram to about 15 to 20 elements; use sub-processes.
- No "spaghetti": long return flows should become loops or sub-processes.
- Consistent level of detail across the diagram.
- Colour only to carry meaning (for example, pain points in red), with a legend.

**Modelling steps for as-is:**
1. Define the trigger, outcome, boundaries and owner.
2. Interview people at different lanes; validate by walking through the diagram with them ("Is this how it really happens?").
3. Model the happy path first, then exceptions.
4. Annotate with times, volumes and pain points.
5. Validate with a second group; version and baseline.

**Metrics to record per step:** processing time, waiting time, volume, error rate, system used.

$$\text{Process efficiency} = \frac{\text{value-adding time}}{\text{total elapsed time}}$$

**Process documentation sheet:** name, owner, purpose, trigger, inputs, outputs, KPIs, systems, regulations, pain points, version.

```mermaid
flowchart LR
    S(("Order by phone")) --> A["Record on paper"]
    A --> B["Key into system"]
    B --> C["Check credit by phone"]
    C --> D{"Credit OK?"}
    D -- "No" --> X(("Order held"))
    D -- "Yes" --> E["Allocate stock"]
    E --> F["Print invoice"]
    F --> G["Pick and pack"]
    G --> H["Deliver"]
    H --> I(("Delivered"))
```

## 3. Worked Example
As-is annotations for Padma's happy path (minutes of work time, elapsed waiting in minutes):

| Step | Work | Wait before |
|---|---|---|
| Record on paper | 3 | 0 |
| Key into system | 4 | 60 |
| Check credit by phone | 5 | 120 |
| Allocate stock | 3 | 180 |
| Print invoice | 2 | 90 |
| Pick and pack | 25 | 240 |
| Deliver | 90 | 1,500 |

Total work: 3 + 4 + 5 + 3 + 2 + 25 + 90 = 132 minutes. Total wait: 0 + 60 + 120 + 180 + 90 + 240 + 1,500 = 2,190 minutes. Elapsed: 132 + 2,190 = 2,322 minutes, about 38.7 hours (consistent with a typical 1.6-day average elapsed within business hours; the 3.2-day overall average includes exceptions and weekends). Efficiency = 132 / 2,322 = 5.7 percent. Pain points marked red: paper recording, phone credit check, and the 1,500-minute wait before delivery (batching trucks).

## 4. Pitfalls
- **Modelling the ideal rather than the real.** As-is must include the workarounds, or the redesign misses the real problems.
- **Skipping validation.** Walk through the diagram with the people who do the work.
- **Models too big to read.** Split with sub-processes.
- **No metrics.** Without times and volumes you cannot prove improvement.
- **Different detail across lanes.** It misleads about where effort lies.

## 5. Try It
Add one exception path to the as-is diagram: stock not available for an item.

<details><summary>Answer</summary>

After "Allocate stock" add a gateway "All lines available?"; No leads to "Offer substitute or backorder" and back to confirmation; Yes continues.
</details>

## 6. Recall
Q: What is process efficiency?
A: Value-adding time divided by total elapsed time.

Q: Why model the happy path first?
A: It gives a stable spine; exceptions are then added without confusion.

Q: What should be annotated on an as-is model?
A: Times, volumes, errors and pain points per step.

Q: How can a reviewer validate an as-is model?
A: By walking through it with the people who actually perform the work.
