@@ 1 | MODULE | Phase 5 - Gap Analysis, Fit-Gap and Functional Specification | From what we have to what we need, and how to describe the solution precisely | MUST
# Phase 5: Gap Analysis, Fit-Gap and Functional Specification

Once the to-be process and requirements exist, two questions follow. First: how far is the current state from the target, and what closes the distance (gap analysis)? Second, when buying a package such as an ERP: how much of the need does the product already satisfy, and what has to be configured, extended or changed (fit-gap)? The answers become functional specifications that developers and configurators can build from.

```mermaid
flowchart LR
    A["Gap analysis"] --> B["Fit-gap analysis"]
    B --> C["Functional specification"]
    C --> D["Business rules and interfaces"]
```

**Prerequisites:** Phases 1 to 4.

@@ 2 | MODULE | Gap and fit-gap | Measuring the distance and choosing how to close it | MUST
# Gap and fit-gap

**Shared analogy: a tailor altering a ready-made suit.** A suit off the rack either fits, needs small alterations (take in the waist), needs big alterations (rebuild the shoulders), or is the wrong suit. Fit-gap classifies every requirement the same way, and gap analysis decides how to get from the old wardrobe to the new.

@@ 3 | TOPIC | Gap Analysis | Comparing current state with target state and planning how to close each gap | MUST
# Gap Analysis

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
If you are in Dhaka and the meeting is in Chattogram, the gap is the 250 km between. You can bridge it by bus, train or plane, each with different cost and time. Gap analysis states the target, the present position, the distance, and the options to cross.

## 2. How It Works
**Steps:**
1. Define the **target state** (to-be process, capabilities, KPIs).
2. Describe the **current state** with the same dimensions.
3. Identify the **gaps**: differences that matter.
4. **Analyse** each gap: cause, size, impact.
5. Define **actions** to close it, with owner, cost, effort, and risk.
6. **Prioritise** and plan.

**Dimensions to compare** (use as checklist so none is forgotten):

| Dimension | Current | Target | Gap |
|---|---|---|---|
| Process | Phone orders re-keyed | Single capture at source | New order channels |
| People and skills | Order desk keying | Exception handling | Retraining |
| Data | Prices in Excel | One governed price list | Cleanse and migrate |
| Systems | Tally and Excel | ERP with sales and stock | New system |
| Organisation | Order desk per depot | Central exception desk | Role change |
| Policy and rules | Verbal credit rules | Written, system-enforced | Document and configure |
| Performance | 3.2 days, 6 percent error | 1.5 days, 2 percent | KPI measures |

**Gap types:** capability (we cannot do it), capacity (not enough), quality (not good enough), compliance (rule not met), knowledge (people lack skill).

**Size and priority** can be scored: impact on goal (1 to 5), difficulty (1 to 5), urgency (1 to 5). Rank by $\text{priority} = \text{impact} \times \text{urgency} / \text{difficulty}$ to start with high-value, easier items (a heuristic, not a law).

**Output:** gap register, action plan and roadmap.

```mermaid
flowchart LR
    CS["Current state"] -- "Gap" --> TS["Target state"]
    CS --> AC["Actions: train, configure, build, change policy"]
    AC --> TS
```

## 3. Worked Example
Gap register for Padma Pharma (excerpt) with scores:

| ID | Gap | Impact | Urgency | Difficulty | Priority |
|---|---|---|---|---|---|
| G1 | No system credit check | 5 | 5 | 2 | 5 x 5 / 2 = 12.5 |
| G2 | Prices in Excel | 5 | 4 | 2 | 10.0 |
| G3 | Bonus not in stock records | 3 | 3 | 3 | 3.0 |
| G4 | No route planning | 4 | 2 | 4 | 2.0 |
| G5 | Order desk skills | 4 | 4 | 3 | 5.3 |

Ranking: G1 (12.5), G2 (10.0), G5 (5.3), G3 (3.0), G4 (2.0). The plan: G1 and G2 in Wave 1 by configuration; G5 through training programme starting 8 weeks before go-live; G3 in Wave 2; G4 deferred to the optimisation phase. Check: G5 = 4 x 4 / 3 = 5.33.

## 4. Pitfalls
- **Describing the gap as the solution** ("need new ERP"). State the capability gap, then options.
- **Comparing different dimensions.** Use the same dimensions for current and target.
- **Ignoring people and policy gaps.** Technology gaps are only part of the distance.
- **No owners or dates on actions.** Gaps remain; assign each.
- **Over-precise scoring.** Use scores to discuss and rank roughly; do not pretend precision.

## 5. Try It
Create a three-row gap table for the collection process (current: reminders by phone ad hoc; target: automatic reminders and escalation).

<details><summary>Answer</summary>

Process gap (no schedule): define dunning schedule; system gap (no reminders): configure notifications; people gap (collectors lack ageing view): report and training.
</details>

## 6. Recall
Q: What are the steps of gap analysis?
A: Define target, describe current state, identify and analyse gaps, define actions, prioritise.

Q: Name five dimensions to compare.
A: Process, people, data, systems and policy (also organisation and performance).

Q: Name two gap types.
A: Capability and capacity (also quality, compliance, knowledge).

Q: Why avoid writing a gap as a solution?
A: It closes options early; describe the capability missing first.

@@ 3 | TOPIC | Fit-Gap Analysis for Packaged Software | Classifying each requirement against what the product does out of the box | MUST
# Fit-Gap Analysis for Packaged Software

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Before buying a ready-made kitchen, you check each of your needs against what the catalogue offers: "36-inch oven? Yes. A shelf for twenty spices? Not standard, add a rack. A fish tank under the sink? Rebuild the cupboards or drop the idea." The result is a list that shows the true cost of choosing this product.

## 2. How It Works
**Inputs:** prioritised requirements, product documentation or demo, access to a demo or sandbox system, the vendor's solution consultant.

**Classification scale** (names vary by vendor):

| Class | Meaning | Effort and risk |
|---|---|---|
| Fit (standard) | Works out of the box | Minimal |
| Fit with configuration | Settings, workflows, fields | Low |
| Partial fit | Core works, small extension needed | Medium |
| Gap: extension | Custom module or low-code, not touching the core | Higher |
| Gap: customisation | Core change | High, upgrade risk |
| Gap: third-party | Buy an add-on or integrate another product | Medium, licence cost |
| Process change | Business adapts | Change management |
| Not supported / out | Cannot meet or drop | Risk accepted |

**Method:**
1. Walk each requirement through the product (live, in a sandbox, not slideware).
2. Classify; record the evidence (screen, document reference, demo date).
3. Estimate effort for gaps with the vendor and an internal developer.
4. Check **business impact** if the gap is not closed.
5. Decide per gap (Phase 4 of the ERP plan, "Fit-Gap and Customisation Policy").
6. Present a summary to the steering committee.

**Key metrics:**

$$\text{Fit percentage} = \frac{\text{Fit} + \text{Configuration}}{\text{Total requirements}} \times 100$$

Weight by priority: a Must gap matters more than a Could gap. A product with 85 percent fit that misses three Must requirements may be worse than one with 75 percent fit and all Musts covered.

**Evidence discipline:** vendors say "yes" generously; require a demonstration for Must items, with your data.

```mermaid
pie title Fit-gap results for 30 requirements
    "Fit standard" : 18
    "Configure" : 6
    "Extension" : 4
    "Customise" : 2
```

## 3. Worked Example
Padma Pharma compares two products against 30 requirements, of which 10 are Must.

Product A: Fit 18, Configure 6, Extension 4, Customise 2 → fit % = (18 + 6) / 30 = 80 percent. Musts: 8 covered by fit or configure, 1 extension, 1 customisation.

Product B: Fit 14, Configure 8, Extension 5, Customise 3 → (14 + 8) / 30 = 73.3 percent. Musts: 10 of 10 fit or configure.

Effort estimate for gaps (days): A: extensions 4 x 10 = 40, customisation 2 x 25 = 50, total 90. B: extensions 5 x 10 = 50, customisation 3 x 25 = 75, total 125.

A looks better on percentage and effort, but its Must customisation (FEFO batch allocation with customer minimum shelf life) is core to the business; B covers all Musts. The recommendation weighs risk: choose A only if the vendor commits to deliver the FEFO extension in a fixed-price, upgrade-safe form; otherwise choose B. The BA presents both numbers and the Must view. The decision is the steering committee's.

## 4. Pitfalls
- **Fit-gap on slides.** Demand live demonstration.
- **Counting all requirements equally.** Weight by priority.
- **Optimistic classification.** Vendors may call a gap "configuration" when it requires scripting; check evidence.
- **Ignoring non-functional fit.** Performance, security and localisation also have gaps.
- **No re-run after scope change.** Update the fit-gap with every change.

## 5. Try It
A product has Fit 10, Configure 5, Extension 3, Customise 2 for 20 requirements. Compute fit percentage.

<details><summary>Answer</summary>

(10 + 5) / 20 = 75 percent.
</details>

## 6. Recall
Q: What is the difference between configuration and customisation?
A: Configuration uses built-in settings; customisation changes the product's code or core behaviour.

Q: How is fit percentage computed?
A: Fit plus configuration requirements divided by total requirements.

Q: Why is fit percentage alone misleading?
A: It ignores priority; missing a Must matters more than missing a Could.

Q: What evidence should support a fit claim?
A: A live demonstration or documented reference, not a verbal claim.

@@ 2 | MODULE | Specification | Describing the solution precisely enough to build and test | MUST
# Specification

**Shared analogy: a recipe for a cook who has never seen the dish.** The recipe must list ingredients, steps, timing, what to do when the sauce splits, and how the finished dish should look. A functional specification is the same for a developer.

@@ 3 | TOPIC | Writing a Functional Specification | Structure, level of detail and a worked example | MUST
# Writing a Functional Specification

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A requirement says "what" the business needs. The functional specification says "how the system will behave" in enough detail that two different developers would build the same thing. Think of the requirement as "a bridge here" and the specification as the engineering drawing.

## 2. How It Works
**Typical structure of a functional specification (FS):**

1. **Document control**: ID, version, author, reviewers, status, change history.
2. **Purpose and scope**: what this function covers; what it does not.
3. **Reference**: requirement IDs, process model, related FS.
4. **Overview and context**: where it sits in the process; trigger and actors.
5. **Preconditions and postconditions**.
6. **Functional behaviour**: numbered steps, rules, calculations.
7. **Data**: fields, types, validation, defaults, master data used.
8. **User interface**: screens or wireframes, messages, roles.
9. **Interfaces and integration**: inputs and outputs, files, APIs.
10. **Business rules and error handling**: each failure and the system response.
11. **Non-functional notes**: performance, audit, security.
12. **Acceptance criteria and test notes**.
13. **Open points and assumptions**.

**Level of detail:** enough that a developer does not need to guess and a tester can derive test cases; not so detailed that it prescribes code structure.

**Language:** short sentences, numbered rules, "shall", tables for fields and rules, diagrams for flows and states.

**Review cycle:** author, business owner check (is the behaviour right?), technical check (feasible?), tester check (testable?), then sign-off with version.

**Ambiguity checklist:** every noun defined in the glossary; every "and/or" resolved; every number has a unit; every condition has an else.

```mermaid
flowchart TD
    T["Order confirmation requested"] --> A{"Overdue over 60 days?"}
    A -- "Yes" --> H1["Hold order: overdue"]
    A -- "No" --> B{"Exposure plus order over limit?"}
    B -- "Yes" --> H2["Hold order: limit"]
    B -- "No" --> OK["Confirm order"]
```

## 3. Worked Example
**FS-007: Credit check on order confirmation** (extract).

- **Trigger:** clerk selects Confirm on a draft order.
- **Rules:**
  1. If the customer has any invoice more than 60 days overdue, the order status becomes On Hold with reason "Overdue".
  2. Otherwise, if current exposure plus order value exceeds the credit limit, the status becomes On Hold with reason "Limit".
  3. Otherwise the order status becomes Confirmed and stock is reserved.
- **Exposure** = sum of open invoice amounts for the customer.
- **Message:** "Order on hold: finance approval needed" shown to clerk; finance receives a task.

Data used (SQL, tested on SQLite with the 2027-05-01 date as "today"):

```sql
SELECT c.name, c.credit_limit,
       SUM(i.amount_due) AS exposure,
       MAX(CAST(julianday('2027-05-01') - julianday(i.due_date) AS INTEGER)) AS max_days_overdue
FROM customer c JOIN invoice i ON i.customer_id = c.id
GROUP BY c.id ORDER BY c.id;
```

Result with sample data: City Pharmacy limit 500,000, exposure 350,000, max days overdue 61; Lazz Pharma limit 300,000, exposure 150,000, max days overdue 111.

Applying the rules: City Pharmacy orders a new BDT 100,000 order: overdue is 61 days (over 60), so On Hold (Overdue), even though 350,000 + 100,000 = 450,000 is within the 500,000 limit. If overdue were 40 days and the order were 200,000: 350,000 + 200,000 = 550,000 over limit, so On Hold (Limit). With 40 days and 100,000: Confirmed. The order of rules matters (overdue first), so it is written in the FS.

## 4. Pitfalls
- **Specifying the how-to-code.** Describe behaviour, not class design.
- **Missing error paths.** Developers will invent them; specify.
- **Undefined terms.** "Exposure" needs a precise definition.
- **Specification in one person's head.** Write it down and version it.
- **Copying the requirement without added detail.** If the FS says no more than the requirement, it is not a specification.

## 5. Try It
Write rule steps for "Apply bonus: for every 10 units ordered of an item flagged bonus-eligible, add 1 free unit".

<details><summary>Answer</summary>

1. For each order line with item.bonus_eligible = true, bonus_qty = floor(qty / 10). 2. Add a free line of bonus_qty at price 0 and flag it as bonus. 3. Reduce stock for both paid and bonus quantities. Example: 25 units gives 2 free units.
</details>

## 6. Recall
Q: What level of detail does a functional spec need?
A: Enough that independent developers build the same behaviour and testers can derive tests.

Q: Name three things that must be specified besides the happy path.
A: Validations, error handling and edge cases such as exceptions and boundaries.

Q: Who reviews a functional specification?
A: Business owner, technical lead and tester, before sign-off.

Q: What does a good spec say about order of rules?
A: It states precedence explicitly, because order changes the outcome.

@@ 3 | TOPIC | Business Rules, Decision Tables and Interface Specifications | Capturing rules in testable tables and defining data exchanges | SHOULD
# Business Rules, Decision Tables and Interface Specifications

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
A traffic light is a decision table: three colours, three actions. Writing business rules the same way avoids paragraphs of "if... unless...". An interface specification is the plug-and-socket drawing: it tells two systems exactly what shape the connection has.

## 2. How It Works
**Business rule types:** definitions (a customer is "on hold" when...), constraints (discount may not exceed 10 percent), derivations (exposure = sum of open invoices), triggers (when overdue exceeds 60 days, notify finance), and authorisations (only finance releases holds).

**Rule documentation fields:** ID, statement, source (policy, regulation), owner, effective dates, exceptions, linked requirements.

**Decision tables:** conditions across columns, outcomes in the last column; check **completeness** (every combination covered) and **consistency** (no two rows fire together). For a table with $n$ binary conditions, full coverage needs $2^n$ combinations before simplification.

**Interface specification** includes:
- Purpose, direction, frequency, volume
- Protocol (REST, file, message)
- Data elements: name, type, length, mandatory, format, code lists, example
- Validation and error codes
- Security (authentication, encryption)
- Idempotency and retry rules
- SLA and monitoring
- Test data and sample payloads

**Sample payload for pharmacy order from the field app** (JSON, validated for syntax):

```json
{
  "externalId": "FS-2027-000123",
  "customerCode": "C-10452",
  "orderDate": "2027-05-01",
  "lines": [
    {"itemCode": "PCM500", "qty": 20, "unit": "STRIP"},
    {"itemCode": "INS10", "qty": 5, "unit": "VIAL"}
  ]
}
```

**Versioning:** changes are additive; breaking changes get a new version.

```mermaid
flowchart LR
    APP["Field-sales app"] -- "JSON order v1" --> API["Order API"]
    API --> V{"Valid?"}
    V -- "No" --> ERR["Error code and message"]
    V -- "Yes" --> ERP["Create draft order"]
    ERP --> RES["Return order number"]
```

## 3. Worked Example
Rules for allowing a near-expiry sale (shelf life under 6 months). Conditions: customer accepted near-expiry in writing (Y/N); remaining shelf life (under 3 months, 3 to 6 months).

| Customer accepted? | Shelf life | Decision |
|---|---|---|
| N | 3 to 6 months | Do not allocate |
| N | under 3 months | Do not allocate |
| Y | 3 to 6 months | Allocate |
| Y | under 3 months | Allocate only with finance approval |

Two binary or multi-valued conditions: 2 x 2 = 4 combinations; all are present (complete), and none duplicates (consistent). Test: customer accepted = Y with 2 months shelf life returns "needs finance approval".

Interface validation list for the JSON above: externalId unique (duplicate returns 200 with the original order number, idempotent); customerCode exists (error E101); qty greater than 0 (E102); unit must be in code list (E103); items need at least one line (E104). Sample verification with a short Python script confirms the payload parses and has 2 lines with total quantity 25.

## 4. Pitfalls
- **Rules hidden inside narrative.** Extract them into IDs and tables.
- **Incomplete decision tables.** Missing combinations become bugs; count the combinations.
- **Interface spec without error behaviour.** Partners need to know what a failure looks like.
- **Undefined code lists.** "Unit" must refer to a defined list.
- **No owner for rule changes.** Policy changes then never reach the system.

## 5. Try It
A table has 3 binary conditions. How many rows are needed for full coverage before simplification?

<details><summary>Answer</summary>

2 to the power 3 = 8 rows.
</details>

## 6. Recall
Q: What two properties should a decision table have?
A: Completeness and consistency.

Q: Name three items in an interface specification.
A: Data elements with types and formats, error codes, and security or SLA details.

Q: What is an idempotent interface?
A: One where repeating the same request does not create duplicate effects.

Q: Why give each business rule an owner and ID?
A: To trace it to its source and know who may change it.
