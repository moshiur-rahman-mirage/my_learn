@@ 1 | MODULE | Phase 5 - Data Migration and Master Data Governance | Moving legacy data safely and keeping master data clean afterwards | MUST
# Phase 5: Data Migration and Master Data Governance

Bad data is the most common reason an ERP go-live hurts. Duplicate customers, inconsistent units and wrong opening balances do not show up in demos, but they ruin the first month-end. This phase covers the migration strategy, the mapping and cleansing work, reconciliation, and the governance that keeps master data healthy after go-live.

```mermaid
flowchart LR
    S["Strategy and scope"] --> M["Mapping and cleansing"]
    M --> L["Load and reconcile"]
    L --> G["Master data governance"]
```

**Prerequisites:** Phases 1 to 4.

@@ 2 | MODULE | Migration | Strategy, mapping, cleansing and reconciliation | MUST
# Migration

**Shared analogy: moving house.** You decide what to take, throw away old junk, label boxes by room, load the truck in order, and check on arrival that nothing is missing or broken. Moving junk costs the same as moving treasure, so sort first.

This section follows that order.

@@ 3 | TOPIC | Data Migration Strategy and Scope | What to migrate, how much history, which approach | MUST
# Data Migration Strategy and Scope

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
When moving house you do not carry ten years of old receipts into the new flat. You keep what you need to live and what the law requires, and archive the rest. Migration strategy decides what comes, what stays in the archive, and how it travels.

## 2. How It Works
**Data categories:**

| Category | Examples | Typical rule |
|---|---|---|
| Master data | Customers, vendors, items, BOMs, chart of accounts, employees | Migrate cleansed, all active |
| Open transactions | Open sales and purchase orders, open invoices, stock | Migrate as opening balances |
| Balances | GL balances, asset values | Migrate as trial balance by period |
| Historical transactions | Closed invoices, old orders | Usually archive, not migrate |
| Documents | Contracts, attachments | Case by case |

**Approaches:**
- **Big bang load** at cutover; simple but needs rehearsal.
- **Incremental / phased** by entity or module; more complex interfaces.
- **Trickle (continuous sync)** for coexistence periods.

**ETL pipeline** for migration: extract from legacy, transform (cleanse, map, convert), load via ERP import APIs (not direct database writes, to keep validations). Use staging tables.

**History decision.** Typical: current year plus prior year summarised for comparison, older in a read-only archive. Keep history only where reports or compliance need it. Check statutory retention periods with your adviser (verify).

**Migration team:** data owner (business), data lead, ETL developers, reconciliation owner, auditors for balances.

**Mock loads:** at least three full-volume loads (mock 1, mock 2, dress rehearsal) with measured timing and error rates; each load improves rules.

**Effort estimation:** count objects x complexity; allow time for cleansing, which usually exceeds the loading itself.

```mermaid
flowchart LR
    LEG["Legacy: Tally, Excel, old ERP"] --> EXT["Extract"]
    EXT --> STG[("Staging tables")]
    STG --> TRN["Transform and cleanse"]
    TRN --> VAL["Validate"]
    VAL --> LOAD["Load via ERP API"]
    LOAD --> NEW["New ERP"]
    VAL -. "errors" .-> FIX["Fix list for data owners"]
```

## 3. Worked Example
Meghna Foods migration scope:

| Object | Source | Volume | Approach |
|---|---|---|---|
| Customers | Tally and Excel | 4,200 | Cleanse, load |
| Vendors | Tally | 900 | Cleanse, load |
| Items | Excel | 3,100 | Cleanse, restructure categories |
| BOMs | Excel | 420 | Rebuild with production |
| Open sales orders | Legacy | 350 | Load as open |
| Stock | Physical count | 3,100 lines | Opening balance by batch |
| GL balances | Tally | 3 trial balances | Load at period end |
| Closed invoices older than current year | Tally | 180,000 | Archive |

Mock load results: Mock 1 error rate 18 percent; mock 2 6 percent; dress rehearsal 0.8 percent (below the 1 percent target). Load time shrinks from 14 hours to 5 hours by batching and disabling email notifications.

## 4. Pitfalls
- **Migrating everything.** It costs money and reproduces junk; archive history.
- **Loading directly into database tables.** Bypasses validation; use APIs or import tools.
- **Starting migration late.** Cleansing needs business time; start at design.
- **Ignoring data ownership.** IT cannot decide which duplicate is right; assign business data owners.
- **One mock load only.** Three, with timings.

## 5. Try It
Classify each as migrate or archive: open purchase orders, closed 2019 invoices, current item list, customer credit limits.

<details><summary>Answer</summary>

Migrate: open POs, item list, credit limits. Archive: closed 2019 invoices.
</details>

## 6. Recall
Q: Why not migrate all historical transactions?
A: It is costly, brings errors and is rarely needed; archive instead and keep balances.

Q: Why load through ERP APIs instead of direct DB writes?
A: To apply business validations and keep data consistent.

Q: How many mock loads are advisable?
A: At least three, including a dress rehearsal.

Q: Who decides which duplicate record survives?
A: The business data owner.

@@ 3 | TOPIC | Mapping, Cleansing and Transformation | Rules for turning legacy records into valid ERP records | MUST
# Mapping, Cleansing and Transformation

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Imagine translating handwritten address books from three people into one phone directory. You decide how to write names, merge the same person written twice, and fix typos. That is mapping and cleansing.

## 2. How It Works
**Field mapping spreadsheet** per object: source field, target field, transformation rule, mandatory flag, default, validation, owner. This document is a contract between business and the migration team.

**Cleansing activities:**
1. **Profiling**: counts of nulls, formats, distinct values, outliers.
2. **Standardising**: case, spacing, phone formats, address structure, units of measure.
3. **Deduplicating**: exact keys (tax ID, phone) and fuzzy name matching with human review.
4. **Enriching**: add missing fields (tax category, payment term).
5. **Validating**: required fields, reference integrity, allowed values.
6. **Mapping codes**: legacy codes to ERP codes (cross-reference table kept after go-live).

**Transformation examples:** split a single address line into street, city, district; convert "ctn" and "carton" to one unit of measure; map 14 legacy customer groups to 6.

**Keep the legacy ID** in the new record as an external reference, to trace and reconcile.

**Quality metrics:** completeness (percent of mandatory fields filled), uniqueness (duplicate rate), validity (percent matching rules), consistency (cross-field).

$$\text{Completeness} = \frac{\text{records with all mandatory fields}}{\text{total records}} \times 100$$

## 3. Worked Example
Duplicate detection on phone numbers after normalising, using Python. Output below is from running the code.

```python
import re

rows = [
    (1, "Shwapno Superstore Ltd.", "01711-000111"),
    (2, "SHWAPNO SUPER STORE LTD", "8801711000111"),
    (3, "Agora Retail", "01819222333"),
    (4, "Meena Bazar", "01555444333"),
]

def norm_phone(p):
    d = re.sub(r"\D", "", p)
    if d.startswith("880"):
        d = d[2:]          # +880 country code to local 01...
    return d

groups = {}
for rid, name, phone in rows:
    groups.setdefault(norm_phone(phone), []).append(rid)

for key, ids in groups.items():
    print(key, ids, "DUPLICATE" if len(ids) > 1 else "ok")
```

Output:

```
01711000111 [1, 2] DUPLICATE
01819222333 [3] ok
01555444333 [4] ok
```

Records 1 and 2 are the same customer written differently; the data owner merges them, keeps the cleaner name and records both legacy IDs. For a file of 4,200 customers with 310 flagged groups, review takes a day of the sales admin's time.

## 4. Pitfalls
- **Automatic merging without review.** Different branches of the same chain can share a phone; review fuzzy matches.
- **Losing legacy IDs.** Reconciliation and user queries become impossible; keep the cross-reference.
- **Cleansing in the legacy system only.** Fine, but track it in the mapping so the process is repeatable.
- **Defaulting missing mandatory values to junk** ("N/A"). Reports are polluted; set a real default or fix the source.
- **Mixed units of measure.** Normalise before loading stock.

## 5. Try It
Write a rule that maps legacy units ("ctn", "carton", "CTN.") to one standard value.

<details><summary>Answer</summary>

Lowercase, strip punctuation and spaces, then map in a dictionary: {"ctn": "carton", "carton": "carton"}.
</details>

## 6. Recall
Q: What does a field mapping specification contain?
A: Source field, target field, transformation rule, mandatory flag, default and validation for each field.

Q: Why keep the legacy ID in the new record?
A: To trace, reconcile and answer user questions after migration.

Q: Name three cleansing activities.
A: Standardising, deduplicating and enriching (also profiling and validating).

Q: How is completeness computed?
A: Records with all mandatory fields divided by total records, as a percentage.

@@ 3 | TOPIC | Reconciliation, Validation and Opening Balances | Proving that migrated data equals the source | MUST
# Reconciliation, Validation and Opening Balances

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
After the moving truck leaves, you count boxes on both sides. Reconciliation is the same: counts and values must agree between legacy and ERP, and a person must sign that they do.

## 2. How It Works
**Reconciliation layers:**

| Layer | Check | Example |
|---|---|---|
| Record count | Source rows = loaded rows + rejected rows | 4,200 = 4,171 + 29 |
| Field validity | Mandatory and format rules pass | Tax ID format |
| Value totals | Sums match (stock value, open receivables) | Total receivables |
| Financial balances | Trial balance debits = credits, by account | GL accounts |
| Business sampling | Users verify sample records and documents | 20 customers check |
| Process test | Run key transactions on migrated data | Create invoice for migrated customer |

**Opening balance design:**
- GL: trial balance per entity at cutover date by account (mapped to new chart).
- Receivables and payables: open items with original document date, due date and currency (so ageing and FX revaluation work).
- Inventory: quantity and value by item, location and batch, reconciled to the GL inventory account.
- Fixed assets: cost, accumulated depreciation, remaining life.
- Use a **conversion clearing account** that nets to zero after all loads; a non-zero balance shows an error.

**Sign-off**: data owners and finance sign reconciliation reports; auditors may review. Keep evidence.

**Rejects handling**: rejected records go to an error list with reason codes; fix at source or in rules; reload.

```mermaid
flowchart TD
    A["Load complete"] --> B{"Counts match?"}
    B -- "No" --> X["Investigate rejects"]
    B -- "Yes" --> C{"Totals match?"}
    C -- "No" --> X
    C -- "Yes" --> D{"Business sample OK?"}
    D -- "No" --> X
    D -- "Yes" --> E["Sign-off"]
```

## 3. Worked Example
A reconciliation script comparing legacy and ERP balances per account (Python, run output shown):

```python
legacy = {"1100": 5000000.00, "1200": 3200000.50, "2100": -4100000.00}
erp    = {"1100": 5000000.00, "1200": 3200000.00, "2100": -4100000.00}
for k in legacy:
    d = round(erp[k] - legacy[k], 2)
    print(k, "OK" if d == 0 else f"DIFF {d}")
```

```
1100 OK
1200 DIFF -0.5
2100 OK
```

The BDT 0.50 difference on account 1200 comes from rounding of a unit price during import (the ERP rounded to whole taka). Fix: set the price precision to 2 decimals and reload the affected items, then re-run. Finally the conversion clearing account balance must be 0.00 before sign-off.

## 4. Pitfalls
- **Reconciling counts only.** Counts can match while values are wrong; reconcile values too.
- **Opening balances without open-item detail.** Ageing and dunning will not work; load open items.
- **Skipping the conversion clearing account.** Hidden imbalances persist.
- **Signing off by the migration team alone.** Business must own sign-off.
- **Rounding differences ignored.** Small differences hide systematic errors; investigate.

## 5. Try It
Legacy receivables 12,450,000; ERP receivables 12,435,000 after load. Name two likely causes.

<details><summary>Answer</summary>

Rejected invoices not reloaded, or credit notes loaded as positive; compare by customer to find the 15,000.
</details>

## 6. Recall
Q: What is a conversion clearing account for?
A: Absorbs the opposite side of opening-balance entries so a non-zero balance reveals errors.

Q: Why load open items rather than totals for receivables?
A: So ageing, reminders and FX revaluation work on actual documents.

Q: Name three reconciliation layers.
A: Record counts, value totals and business sampling (also validity and process tests).

Q: Who signs off migrated data?
A: Business data owners and finance, not only the migration team.

@@ 2 | MODULE | Master data governance | Keeping data clean after go-live | MUST
# Master data governance

**Shared analogy: a library.** The library does not simply collect books; it has a catalogue, rules for new entries, a librarian per section, and a way to retire damaged copies. Master data needs the same discipline or the clean migration decays within months.

@@ 3 | TOPIC | Master Data Governance Operating Model | Roles, policies, workflows and quality metrics for ongoing data health | MUST
# Master Data Governance Operating Model

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Every neighbourhood has a rubbish collection schedule, someone who answers complaints and rules about what you may leave on the street. Without them the street fills up. Master data governance is that service for data.

## 2. How It Works
**Master data domains** at Meghna Foods: customer, vendor, item, BOM and recipe, chart of accounts, employee, asset, price list, bank.

**Roles:**

| Role | Duty |
|---|---|
| Data owner | Accountable executive for a domain (e.g. Head of Sales for customers) |
| Data steward | Daily quality work, approves requests, resolves duplicates |
| Data custodian (IT) | Systems, access, backups, integration |
| Data council | Cross-domain decisions, policies, KPI review |

**Policies and standards:** naming rules, mandatory fields, code structures (item code design), lifecycle states (draft, active, blocked, archived), retention.

**Workflow:** request, validate (duplicate check, mandatory fields), approve by steward, create, notify. Sensitive changes (vendor bank account, credit limit) require a second approver and verification by call-back.

**Quality KPIs:** duplicate rate, completeness, timeliness (days to approve a request), validity, error tickets by cause. Publish a monthly scorecard.

**MDM architectural styles:**

| Style | Description | Fit |
|---|---|---|
| Registry | Index of IDs across systems, data stays | Light touch |
| Consolidation | Central hub for analysis, copies | Reporting |
| Coexistence | Hub and sources both edit and sync | Several systems |
| Centralised | Hub is the only place to create | Strong control, more effort |

For Meghna, the ERP itself is the master for most domains (centralised in effect); the field-sales app and e-commerce consume data.

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> PendingApproval: Submit
    PendingApproval --> Active: Steward approves
    PendingApproval --> Draft: Rejected
    Active --> Blocked: Risk or inactivity
    Blocked --> Active: Reinstate
    Blocked --> Archived: Retire
    Archived --> [*]
```

## 3. Worked Example
Governance in action: Vendor "Dhaka Packaging" changes its bank account.

1. Procurement clerk submits the change request with a letter.
2. The system flags the vendor as high risk (bank change) and requires a second approver.
3. The steward calls the vendor on the number held in the master (not the one in the letter).
4. Finance manager approves; change is logged.
5. A report to internal audit lists all bank changes in the month.

Scorecard in month 3: duplicate rate for customers 0.4 percent (target 0.5); item completeness 99.2 percent; average approval time 1.2 days (target 2). Stewards decide to add a mandatory "shelf life" field to items because 3 of 8 inventory defects came from its absence.

## 4. Pitfalls
- **Governance as a project phase.** It must continue after go-live; budget stewards permanently.
- **Stewards with no authority.** Give them sign-off power and management backing.
- **Everyone can create master records.** Restrict creation; others request.
- **No quality metrics.** What is not measured decays; publish a scorecard.
- **Item codes with meaning that gets out of date.** Prefer short meaningless IDs plus attributes.

## 5. Try It
Design the approval workflow for creating a new item.

<details><summary>Answer</summary>

Request with category, unit, shelf life, tax class; automatic duplicate check by name and barcode; steward approves; finance confirms accounts via category defaults; the system creates and notifies.
</details>

## 6. Recall
Q: Data owner versus data steward?
A: The owner is the accountable executive for a domain; the steward does day-to-day quality work.

Q: Name three master data quality KPIs.
A: Duplicate rate, completeness and approval timeliness.

Q: Why use call-back verification for bank changes?
A: To stop fraudulent change requests by confirming through a known contact.

Q: What is the registry MDM style?
A: An index linking records across systems without moving the data.
