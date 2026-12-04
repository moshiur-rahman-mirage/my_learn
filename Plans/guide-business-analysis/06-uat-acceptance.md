@@ 1 | MODULE | Phase 6 - UAT and Acceptance Criteria | Proving that the solution does what the business needed | MUST
# Phase 6: UAT and Acceptance Criteria

A solution is not finished when the developer says so; it is finished when the business accepts it. User acceptance testing (UAT) is that moment of truth, and it works only if acceptance criteria were written well, tests were derived from requirements, and defects were handled fairly. The BA is the thread connecting requirement to criterion to test to sign-off.

```mermaid
flowchart LR
    R["Requirement"] --> AC["Acceptance criteria"]
    AC --> TC["Test cases"]
    TC --> UAT["UAT execution"]
    UAT --> DEF["Defect triage"]
    DEF --> SO["Sign-off"]
```

**Prerequisites:** Phases 4 and 5.

@@ 2 | MODULE | Criteria and tests | Writing criteria and turning them into test cases | MUST
# Criteria and tests

**Shared analogy: a driving test.** The examiner has a written list of what you must do (stop at red, park within lines, check mirrors). Both examiner and candidate know the list beforehand, so pass or fail is not a matter of mood. Acceptance criteria are that list.

@@ 3 | TOPIC | Acceptance Criteria: Given-When-Then, Rules and Examples | Writing criteria that are specific, testable and agreed | MUST
# Acceptance Criteria: Given-When-Then, Rules and Examples

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
"Make the cake taste good" cannot be tested. "The cake is 20 cm across, has 3 layers and the sugar tests under 40 percent" can. Acceptance criteria turn hopes into checks that anyone can run and agree on.

## 2. How It Works
**Formats:**
1. **Given-When-Then (Gherkin style)**: Given a starting situation, When an action occurs, Then an observable result follows.
2. **Rule-oriented list**: bullet statements ("Orders over limit are held").
3. **Examples tables** (specification by example): input and expected output rows.
4. **Checklist for NFRs**: measure, condition, target.

**Properties of good criteria:** testable (pass or fail), unambiguous, independent of implementation, covering the happy path, alternatives and exceptions, and agreed by business, BA, developer and tester **before** build ("three amigos" conversation).

**Gherkin sample:**

```gherkin
Feature: Credit check on order confirmation
  Scenario: Order within credit limit
    Given customer "City Pharmacy" has credit limit 500000 and exposure 350000
    When the clerk confirms an order of 100000
    Then the order status is "Confirmed"

  Scenario: Order exceeds credit limit
    Given customer "City Pharmacy" has credit limit 500000 and exposure 350000
    When the clerk confirms an order of 200000
    Then the order status is "On Hold"
    And the reason is "Limit"
    And a task is created for finance
```

**Scenario outlines** use an examples table to cover many variants without copying text:

| exposure | order | overdue_days | expected |
|---|---|---|---|
| 350000 | 100000 | 10 | Confirmed |
| 350000 | 150000 | 10 | Confirmed |
| 350000 | 150001 | 10 | On Hold (Limit) |
| 350000 | 100000 | 61 | On Hold (Overdue) |

**Definition of Done vs acceptance criteria:** Definition of Done is the team-wide quality checklist (code reviewed, tested, documented); acceptance criteria are specific to one story.

**Quantity:** typically 3 to 8 criteria per story. More suggests the story is too big.

```mermaid
flowchart LR
    G["Given: starting state"] --> W["When: action"]
    W --> T["Then: observable outcome"]
```

## 3. Worked Example
Story: "As a depot manager, I want the system to allocate the batch with the earliest expiry that still meets the customer's minimum shelf life so that stock does not expire on the shelf."

Draft criteria from a first review, then improved:

| Draft | Problem | Final |
|---|---|---|
| "System allocates correctly" | Vague | See below |
| "Uses FEFO" | Missing shelf-life rule | Scenario 1 |

Final:
1. Given item X with lots A (expires in 4 months, 50 units), B (10 months, 100) and C (18 months, 200) and customer minimum shelf life 6 months, when an order for 80 units is confirmed, then 80 units are allocated from lot B.
2. Given the same lots and an order for 120 units, when confirmed, then 100 from B and 20 from C are allocated, and A is untouched.
3. Given only lot A (short shelf life) is in stock, when an order is confirmed, then the line is flagged "No eligible stock" and not allocated.
4. Given the customer has accepted near-expiry in writing, when an order for 50 units is confirmed, then lot A may be allocated first.

Check scenario 2 arithmetic: B has 100, so 100 from B and 120 - 100 = 20 from C; total 120 ✓.

## 4. Pitfalls
- **Criteria written after build.** They become descriptions of what was built; write before.
- **Implementation detail in criteria.** "Click the blue button" breaks when the UI changes; describe behaviour.
- **Only happy paths.** Failures are where defects hide.
- **Too many scenarios in one criterion.** Split; one idea each.
- **Criteria the tester cannot verify.** Ensure test data and environment support them.

## 5. Try It
Write Given-When-Then for: "An invoice is issued automatically when the order is dispatched."

<details><summary>Answer</summary>

Given a confirmed order with picked lines, when the warehouse marks it Dispatched, then an invoice is created with the order lines and prices and linked to the order. And, if dispatch is partial, only dispatched quantities are invoiced.
</details>

## 6. Recall
Q: What does Given-When-Then express?
A: A starting state, an action, and the observable outcome.

Q: When should acceptance criteria be written?
A: Before development, agreed by business, BA, developer and tester.

Q: Definition of Done versus acceptance criteria?
A: Definition of Done applies to all work items; acceptance criteria are specific to one requirement.

Q: What is specification by example?
A: Using concrete input and output examples to define behaviour.

@@ 3 | TOPIC | Test Design from Requirements | Deriving test cases, boundaries and coverage from requirements | MUST
# Test Design from Requirements

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
To test a lift you do not ride it a thousand times at random. You test the ground floor, the top floor, the weight limit and the emergency button. Good test design picks the few cases that reveal the most.

## 2. How It Works
**From requirement to test:** each requirement gets at least one test; each acceptance criterion maps to one or more cases; the **traceability matrix** proves coverage.

**Test design techniques:**
- **Equivalence partitioning**: divide inputs into groups that should behave the same; test one value from each group.
- **Boundary value analysis**: test values at and next to boundaries (60 and 61 days).
- **Decision table testing**: one test per rule row.
- **State transition testing**: each valid transition, and key invalid ones.
- **Use-case / scenario testing**: end-to-end business paths.
- **Error guessing** from experience.

**Test case anatomy:** ID, requirement link, title, preconditions and data, steps, expected result, priority, type (positive or negative).

**Test data:** realistic, covers edge cases, safe (masked personal data), reset between runs.

**Coverage:** requirements coverage = tested requirements / total requirements. Aim for 100 percent of Must requirements before UAT.

$$\text{Requirements coverage} = \frac{\text{requirements with at least one passed test}}{\text{total requirements}} \times 100$$

**Negative tests** try invalid or unexpected input and confirm safe behaviour.

```mermaid
flowchart TD
    REQ["Requirement: hold if overdue over 60 days"] --> EP["Partitions: 0 to 60, over 60"]
    EP --> BV["Boundaries: 60, 61"]
    BV --> TC["Test cases"]
    REQ --> DT["Combine with limit rule: decision table"]
    DT --> TC
```

## 3. Worked Example
Rules: hold if overdue over 60 days; else hold if exposure plus order exceeds the limit. Test cases derived by boundary analysis, executed with the code below (output from an actual run):

```python
def decide(limit, exposure, order, overdue_days):
    if overdue_days > 60: return "HOLD-OVERDUE"
    if exposure + order > limit: return "HOLD-LIMIT"
    return "CONFIRMED"
tests = [
 ("TC1 overdue 60 days (boundary, not over)", (500000,350000,100000,60), "CONFIRMED"),
 ("TC2 overdue 61 days", (500000,350000,100000,61), "HOLD-OVERDUE"),
 ("TC3 total exactly equals limit", (500000,350000,150000,10), "CONFIRMED"),
 ("TC4 total 1 over limit", (500000,350000,150001,10), "HOLD-LIMIT"),
 ("TC5 both violated", (500000,350000,200000,90), "HOLD-OVERDUE"),
]
for n, a, e in tests:
    got = decide(*a)
    print(n, "PASS" if got == e else f"FAIL got {got}")
```

```
TC1 overdue 60 days (boundary, not over) PASS
TC2 overdue 61 days PASS
TC3 total exactly equals limit PASS
TC4 total 1 over limit PASS
TC5 both violated PASS
```

TC5 documents the precedence: when both rules are violated, the reason is "Overdue". This sample reflects the specification, not the real system: the point is that the BA states expected results from the specification, so that if the real system gives a different reason, the defect is clear. Five tests cover two rules fully at the boundaries. Traceability: R2 (credit check) is covered by TC1 to TC5; coverage for R2 is 100 percent.

## 4. Pitfalls
- **Testing only the happy path.** Add boundaries and invalid input.
- **Expected results written after seeing the system.** Derive them from the requirement.
- **Test data that is too clean.** Real data has gaps and duplicates; include them.
- **Redundant tests.** Many tests of the same partition waste effort.
- **No linkage to requirements.** Coverage unknown; keep the matrix.

## 5. Try It
Derive boundary tests for "discount applies when order value is at least BDT 100,000".

<details><summary>Answer</summary>

99,999 (no discount), 100,000 (discount), 100,001 (discount). Also 0 and a very large value as extremes.
</details>

## 6. Recall
Q: What is boundary value analysis?
A: Testing values at and next to the edges of valid ranges, where defects cluster.

Q: What is equivalence partitioning?
A: Grouping inputs that behave alike and testing one representative of each group.

Q: Why write expected results from requirements?
A: So the test judges the system against the need, not against whatever it currently does.

Q: How is requirements coverage measured?
A: Requirements with passed tests divided by total requirements.

@@ 2 | MODULE | UAT and sign-off | Running acceptance and closing it responsibly | MUST
# UAT and sign-off

**Shared analogy: the final walkthrough of a new flat.** Before taking the keys, you walk through with the builder, open every tap, flip every switch, list the defects (snagging list), agree which must be fixed before moving in and which can wait. UAT is that walkthrough for a business solution.

@@ 3 | TOPIC | UAT Planning and Execution | Entry criteria, scenarios, roles, environment, schedule | MUST
# UAT Planning and Execution

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Only the people who will live with the system can say whether it works for them. UAT puts the system in front of them, with real-looking work, and records their verdict. The BA organises it so that users test the business flow, not the code.

## 2. How It Works
**Where UAT sits:** after unit and system integration testing, before go-live. It validates the **business fit**, not low-level technical correctness.

**Entry criteria:** system test completed; no open critical or high defects (or accepted deviations); UAT environment stable with migrated or realistic data; testers trained; scenarios and scripts ready; support available.

**Roles:**

| Role | Responsibility |
|---|---|
| UAT lead (BA or business) | Plan, coordinate, report |
| Business testers | Execute scenarios, log results |
| Process owners | Decide acceptance |
| Test coordinator | Environment, accounts, data |
| Developers and consultants | Fix defects, support |
| Sponsor | Final sign-off |

**Scenario design:** end-to-end business scenarios from the process model (not screen-by-screen), covering normal paths, exceptions and month-end cases; each with role, data, steps, expected result, and a pass or fail with evidence (screenshot, document number).

**Schedule:** include time for fix and retest cycles. A typical pattern: round 1 (full scenarios), fix week, round 2 (failed and regression), final confirmation.

**Daily rhythm:** morning briefing, testing, afternoon triage, dashboard update.

**Exit criteria:** all Must scenarios passed; no open critical defects; no more than an agreed number of medium defects with workarounds; sign-off by process owners.

**Metrics:** scenarios executed, passed, failed, blocked; defect arrival rate; retest pass rate. A flattening arrival rate suggests stability.

```mermaid
gantt
    title UAT schedule (weeks)
    dateFormat  YYYY-MM-DD
    section Prepare
    Scenarios and data       :p1, 2027-06-01, 10d
    Tester training          :p2, after p1, 3d
    section Execute
    Round 1                  :e1, after p2, 10d
    Fix and retest           :e2, after e1, 7d
    Round 2 and regression   :e3, after e2, 5d
    section Close
    Sign-off                 :c1, after e3, 2d
```

## 3. Worked Example
UAT dashboard for Padma Pharma (Round 1, day 10):

| Area | Scenarios | Passed | Failed | Blocked | Not run |
|---|---|---|---|---|---|
| Order entry | 18 | 14 | 3 | 1 | 0 |
| Credit and holds | 10 | 7 | 2 | 0 | 1 |
| Allocation (FEFO) | 12 | 8 | 3 | 1 | 0 |
| Dispatch and invoice | 14 | 12 | 1 | 0 | 1 |
| Collections | 8 | 6 | 1 | 0 | 1 |
| Total | 62 | 47 | 10 | 2 | 3 |

Check: passed 47 + failed 10 + blocked 2 + not run 3 = 62 ✓. Pass rate = 47 / 62 = 75.8 percent; executed = 59 of 62 = 95.2 percent. Exit criteria require 100 percent of Must scenarios passed, so Round 2 is needed. FEFO has the weakest results (8 of 12), pointing to a defect cluster that the team investigates first. Round 2 plan: retest 10 failures plus regression of 20 core scenarios, within 5 working days.

## 4. Pitfalls
- **UAT as training.** Users must already know the system; train before UAT.
- **Testers too busy.** Allocate time and cover their usual work.
- **Unrealistic data.** Use migrated data and real documents.
- **Testing screens, not business flow.** Write scenarios from the process model.
- **Compressing the fix and retest time.** Budget at least one full round of fixes.

## 5. Try It
Draft entry and exit criteria for UAT of the collections process.

<details><summary>Answer</summary>

Entry: ageing report works with migrated invoices; collectors trained; test environment ready. Exit: all Must collection scenarios passed (reminders, payment allocation, credit note), no critical defects open, finance head signs.
</details>

## 6. Recall
Q: What does UAT validate?
A: Business fit: that the solution supports real business processes as users need them.

Q: Name three UAT entry criteria.
A: System test complete, stable environment with realistic data, trained testers and ready scenarios.

Q: Why plan time for retest?
A: Failed scenarios are fixed and must be re-executed; the schedule must include it.

Q: Which scenario source suits UAT best?
A: End-to-end business scenarios derived from the process model.

@@ 3 | TOPIC | Defect Triage, Severity and Sign-Off | Deciding what must be fixed, what can wait and who accepts | MUST
# Defect Triage, Severity and Sign-Off

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
After the flat walkthrough you have a snagging list. A leaking pipe must be fixed before you move in; a scratched skirting board can wait. Triage sorts the list by importance. Sign-off is the signature that says "I accept with these known items".

## 2. How It Works
**Defect record:** ID, title, description, steps to reproduce, expected versus actual, evidence, environment, requirement link, reporter, severity, priority, status, owner, fix version.

**Severity** (impact on the business) and **priority** (urgency to fix) differ:

| Severity | Meaning | Example |
|---|---|---|
| Critical | Blocks a business process or corrupts data; no workaround | Invoice amount wrong |
| High | Major function impaired; workaround is costly | FEFO allocates the wrong batch |
| Medium | Minor impact; reasonable workaround | Report column misaligned |
| Low | Cosmetic | Typo |

Priority example: a typo on the login page (low severity) may be high priority if the regulator reads it.

**Status flow:** New, Triaged, In progress, Fixed, Ready for retest, Closed, or Rejected, Deferred, Duplicate.

**Triage meeting:** BA, tester, developer lead, business owner. Decide: valid defect or misunderstanding (requirement gap versus bug)? Severity? Fix before go-live, workaround, or defer?

**Defect or change request?** If the system does what the signed requirement says, but the business now wants something else, it is a **change request**, not a defect. Distinguish with the baseline.

**Sign-off:** a formal acceptance with scope (what is accepted), version of the solution, known issues list and conditions, signed by the process owner and sponsor. Conditional acceptance lists items to fix by a date.

**Go/no-go inputs:** exit criteria, defect trend, risk assessment, readiness of people and data.

$$\text{Defect leakage} = \frac{\text{defects found in production}}{\text{defects found in test and production}} \times 100$$

```mermaid
stateDiagram-v2
    [*] --> New
    New --> Triaged: Review
    Triaged --> InProgress: Accepted
    Triaged --> Rejected: Not a defect
    Triaged --> Deferred: Low priority
    InProgress --> Fixed
    Fixed --> ReadyForRetest
    ReadyForRetest --> Closed: Passes
    ReadyForRetest --> InProgress: Fails
    Closed --> [*]
```

## 3. Worked Example
Triage of 10 failed scenarios from Round 1:

| ID | Defect | Severity | Decision |
|---|---|---|---|
| D1 | Invoice total ignores bonus lines | Critical | Fix before UAT round 2 |
| D2 | FEFO allocates short-dated lot | High | Fix before round 2 |
| D3 | Hold reason shows code, not text | Low | Defer to release 1.1 |
| D4 | Statement report slow (12 s) | Medium | Fix if time, workaround: run overnight |
| D5 | Clerk asks for "repeat last order" with price change prompt | n/a | Change request (not in baseline) |

Outcome counts for the 10 (including 5 not listed): 2 critical, 3 high, 3 medium, 1 low, 1 change request. Critical and high (5) must be fixed; medium (3): 2 fixed, 1 workaround accepted; low deferred; change request logged to the board.

Defect leakage after launch: 2 defects found in production, 38 found in test: 2 / (2 + 38) x 100 = 5 percent.

Conditional sign-off wording: "The order-to-cash release 1.0, build 214, is accepted on 2027-06-30 with 3 known issues (D3, D4, D9) listed in Appendix A, to be fixed in release 1.1 by 2027-08-15." Signed by the Finance Head, Depot Operations Head and CEO.

## 4. Pitfalls
- **Severity inflated for leverage.** Use agreed definitions and challenge in triage.
- **Defect versus change disputes.** Use the signed baseline to decide.
- **Closing defects without retest.** Always retest and record.
- **Signing off with hidden known issues.** List them explicitly.
- **No post-go-live defect tracking.** Keep the process during hypercare.

## 5. Try It
Classify: (a) the invoice shows a wrong customer name; (b) a button colour is grey instead of blue; (c) pharmacies request WhatsApp ordering.

<details><summary>Answer</summary>

(a) high or critical depending on legal effect, defect; (b) low, defect or cosmetic backlog; (c) change request.
</details>

## 6. Recall
Q: Severity versus priority?
A: Severity is business impact of the defect; priority is how urgently it should be fixed.

Q: When is a "defect" really a change request?
A: When the system matches the signed requirement and the business now wants different behaviour.

Q: What should a sign-off document state?
A: Scope accepted, solution version, known issues with owners and dates, and signatories.

Q: What does defect leakage measure?
A: The share of defects that escaped to production.
