@@ 1 | MODULE | Phase 2 - Multi-Company and Multi-Currency Architecture | Modelling several legal entities, ledgers and currencies in one ERP | MUST
# Phase 2: Multi-Company and Multi-Currency Architecture

Meghna Foods is not one company. It is three legal entities that trade with each other, hold bank accounts in different currencies, and must give the board one consolidated picture while each entity still files its own tax returns. Getting the **enterprise structure** wrong is the single most expensive mistake in an ERP: it is hard to change after go-live.

```mermaid
flowchart LR
    A["Enterprise structure"] --> B["Chart of accounts and ledgers"]
    B --> C["Currencies and rates"]
    C --> D["Intercompany and consolidation"]
    D --> E["Access, tax, localisation"]
```

**Prerequisites:** Phase 1, and basic accounting (debit and credit, trial balance).

@@ 2 | MODULE | Enterprise structure and ledgers | Legal entities, plants, warehouses, charts of accounts | MUST
# Enterprise structure and ledgers

**Shared analogy: a family with a shared house.** Each family member (legal entity) has their own wallet and tax file, but they live in one house (one ERP instance) with shared rooms (master data) and private rooms (entity data). The rules about what is shared and what is private must be written down.

This section covers how to map the real organisation onto ERP objects and how to design the chart of accounts.

@@ 3 | TOPIC | Enterprise Structure: Entities, Plants and Warehouses | Mapping the legal and operational organisation to ERP organisational objects | MUST
# Enterprise Structure: Entities, Plants and Warehouses

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A chain of grocery shops has a head office, several companies registered with the government, and many physical shops. The government cares about the **companies** (taxes, audited accounts). The manager cares about the **shops** (stock, staff). An ERP needs both views, and they are not the same tree.

## 2. How It Works
Three hierarchies exist side by side:

| Hierarchy | Purpose | ERP object (generic / Odoo style) |
|---|---|---|
| Legal | Who owns assets, files tax, signs contracts | Legal entity / Company |
| Operational | Where goods and people are | Plant, warehouse, location, branch |
| Management | How leaders see the business | Business unit, cost centre, analytic account |

**Design rules.**
- A **legal entity** owns a ledger, a tax registration and bank accounts. Anything that must be audited or taxed separately becomes its own company.
- **Operational units** belong to exactly one legal entity at a time.
- **Management dimensions** (product line, region) should be analytic tags, not separate companies. Creating a company for reporting purposes multiplies work.
- Shared data (products, partners) can be **cross-company** with entity-specific properties (price, account). Transactions are always entity-specific.

**Trade-offs: one instance versus many.** A single instance with multiple companies gives easy consolidation and shared master data. Separate instances isolate risk and can serve different countries, but consolidation needs integration.

```mermaid
flowchart TB
    G["Meghna Foods Group"] --> M["Meghna Manufacturing Ltd"]
    G --> D["Meghna Distribution Ltd"]
    G --> X["Meghna Exports Ltd"]
    M --> P1["Plant Gazipur"]
    M --> P2["Plant Narayanganj"]
    D --> W1["Warehouse Dhaka"]
    D --> W2["Warehouse Chattogram"]
    X --> W3["Export bonded warehouse"]
```

## 3. Worked Example
Meghna Foods decisions, with the reason:

| Question | Decision | Reason |
|---|---|---|
| Is the Gazipur plant a company? | No, plant of Manufacturing Ltd | Same tax registration and ledger |
| Separate company for each warehouse? | No | Only logistics difference |
| Product line "Juices" vs "Snacks" | Analytic accounts | Management view only |
| Export bonded warehouse | Location under Exports Ltd | Customs bond is entity-specific |
| Shared product master | Yes, cross-company | Same SKUs sold via Distribution |

Result: one ERP instance, 3 companies, 2 plants, 6 warehouses, 2 analytic plans (product line, region). Intercompany sales from Manufacturing to Distribution are real invoices between companies.

## 4. Pitfalls
- **A company per cost centre.** Leads to endless intercompany entries; use analytics instead.
- **A single company hiding two tax registrations.** Tax filing becomes impossible to separate; split by registration.
- **Warehouses shared across companies without rules.** Stock ownership blurs; give each warehouse an owning entity.
- **Designing around today's org chart only.** Reorganisations happen; keep legal structure separate from management structure.

## 5. Try It
1. Should Meghna create a new company for a new dairy product line sold under the same VAT registration? Why or why not?
2. Sketch the three hierarchies for a company you know.

<details><summary>Answer</summary>

1. No. Same registration and ledger; use an analytic account or business unit for the line.
2. Compare with the table in section 2.
</details>

## 6. Recall
Q: Which hierarchy decides the number of ERP companies?
A: The legal hierarchy: entities that need separate ledgers, tax filings or audits.

Q: Why use analytic accounts rather than companies for product lines?
A: They give management reporting without duplicating ledgers or creating intercompany entries.

Q: Can a warehouse belong to two legal entities at once?
A: It should not; ownership of stock must be unambiguous.

Q: Single instance or many: what is the main benefit of single?
A: Easier consolidation and shared master data.

@@ 3 | TOPIC | Chart of Accounts and Multi-Ledger Design | Group chart, local charts, parallel ledgers and dimensions | MUST
# Chart of Accounts and Multi-Ledger Design

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A chart of accounts is the filing cabinet for money. A group must agree on the drawer labels, otherwise combining the books of three companies is like merging three libraries with different catalog systems.

## 2. How It Works
**Chart of accounts (CoA)** is the list of ledger accounts (assets, liabilities, equity, income, expense). Design options:

| Approach | Description | Fit |
|---|---|---|
| One shared CoA | Same accounts for all entities | Simple groups, easiest consolidation |
| Group CoA plus local CoA | Local accounts map to group accounts | Different local statutory needs |
| Per-entity CoA | No standard | Avoid, unless acquired entities |

**Account numbering** should leave room: e.g. 1xxxxx assets, 2 liabilities, 3 equity, 4 income, 5 cost of sales, 6 operating expense. Use **dimensions** (cost centre, product line, region, project) for detail rather than creating hundreds of accounts. A rule of thumb: put the dimension in analytics when it changes often.

**Parallel ledgers** record the same transaction under different accounting rules, for example a local statutory ledger and a group-reporting ledger (using IFRS adjustments). Not every ERP supports them natively; some use extra journals or adjustment periods. In Bangladesh, local standards follow the Bangladesh Financial Reporting Standards (BFRS, aligned with IFRS; verify the current standard names with your auditors).

**Fiscal calendar.** Decide fiscal year start (July to June is common in Bangladesh; verify per entity), period count and period-locking rules. All entities in a consolidation should share a calendar or have a clear mapping.

**Posting integrity.** Sub-ledgers (receivables, payables, inventory, assets) post to **control accounts** in the general ledger. Direct manual posting to control accounts is blocked.

```mermaid
flowchart LR
    LCOA["Local CoA: entity accounts"] -- "mapping table" --> GCOA["Group CoA"]
    GCOA --> RPT["Group reports"]
    LCOA --> STAT["Statutory reports"]
```

## 3. Worked Example
Meghna uses a **group CoA with local mapping**.

| Local account | Local name | Group account |
|---|---|---|
| 410100 | Sales - local juice | 400100 Revenue - domestic |
| 410200 | Sales - local snacks | 400100 Revenue - domestic |
| 420100 | Export sales | 400200 Revenue - export |

The detail "juice versus snacks" lives in the **product line** dimension, not in the account number. Group reports sum by group account; the product line view slices by dimension. Adding a new product line needs one new dimension value, not a new chart.

## 4. Pitfalls
- **Account explosion.** Creating an account for every combination of region and product makes reports unmanageable; use dimensions.
- **No mapping governance.** New local accounts without mapping silently drop out of group reports. Block creation without mapping.
- **Mismatched fiscal calendars.** Consolidation cannot align periods; fix at design time.
- **Manual posting to control accounts.** Breaks sub-ledger reconciliation; lock these accounts.

## 5. Try It
1. Map three local expense accounts (electricity factory, electricity office, gas) to two group accounts.
2. Decide: should "Dhaka region" be an account, a company or a dimension?

<details><summary>Answer</summary>

1. Both electricity accounts to Utilities; gas also to Utilities (or a separate Energy account if management needs it).
2. A dimension (analytic tag), because it is a management view.
</details>

## 6. Recall
Q: What is a control account?
A: A general-ledger account that summarises a sub-ledger (e.g. receivables) and is posted to only by the sub-ledger.

Q: Why prefer dimensions to extra accounts?
A: They keep the chart small and allow flexible slicing without changing the structure.

Q: What is a parallel ledger?
A: A second ledger recording the same transactions under a different accounting rule set, such as local statutory versus group IFRS.

Q: What breaks group reporting when a local account is created?
A: A missing mapping to the group chart.

@@ 2 | MODULE | Currency, intercompany and consolidation | Foreign exchange, trading between entities and group reporting | MUST
# Currency, intercompany and consolidation

**Shared analogy: a travelling market.** You carry rupees, taka and dollars. Each day the exchange rate changes. You must decide in which currency you keep the books, how to record what you owe in dollars, and what to do when a rate moves while you hold a debt.

This section covers currency types, revaluation, intercompany and consolidation.

@@ 3 | TOPIC | Multi-Currency Accounting and Revaluation | Transaction, functional and reporting currency, exchange rates, realised and unrealised differences | MUST
# Multi-Currency Accounting and Revaluation

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
You sell juice to a German buyer for EUR 20,000. On the day of the sale a euro is worth BDT 130; on payment day it is worth BDT 126. You wrote BDT 2,600,000 in your books but received BDT 2,520,000. The BDT 80,000 gap is **exchange difference**: the cost of waiting while rates moved.

## 2. How It Works
**Three currency roles:**

| Role | Meaning | Meghna Foods example |
|---|---|---|
| Transaction currency | The currency printed on the document | USD, EUR |
| Functional currency | The main operating currency of the entity, used for its ledger | BDT |
| Reporting (presentation) currency | Currency of group reports | BDT |

**Exchange rate table**: rate type (spot, average, closing, budget), currency pair, date, source (central bank or bank rate). Define which rate each process uses: transactions use the spot rate at document date; the balance sheet uses the closing rate; the income statement of a foreign subsidiary typically uses an average rate.

**Exchange differences:**
- **Realised**: arises when a foreign-currency receivable or payable is settled. Posted to a gain or loss account.
- **Unrealised**: arises at period end when open foreign-currency items are **revalued** at the closing rate. Usually reversed at the start of the next period (or the system tracks it automatically).

**Foreign-currency bank accounts** are revalued the same way. Cash held in USD gives gains when USD strengthens.

**Design decisions:** which rate source, how often rates are loaded (daily automatic feed), who approves manual rates, and rounding precision (rates need more decimals than amounts, commonly 6).

```mermaid
flowchart LR
    DOC["Foreign document: USD"] --> SP["Convert at spot rate to BDT"]
    SP --> OPEN["Open item in BDT and USD"]
    OPEN --> REV["Period end: revalue at closing rate"]
    REV --> UNR["Unrealised gain or loss"]
    OPEN --> SET["Settlement: realised gain or loss"]
```

## 3. Worked Example
Invoice: USD 10,000 at spot 108.00 on 15 March.
- Booked: Dr Receivable BDT 1,080,000 / Cr Revenue BDT 1,080,000.
- 31 March closing rate 110.00: receivable should be BDT 1,100,000. Revalue: Dr Receivable 20,000 / Cr Unrealised FX gain 20,000.
- 5 April payment received at 109.00: bank receives BDT 1,090,000.
- Reverse the unrealised entry (Dr Unrealised gain 20,000 / Cr Receivable 20,000), leaving the receivable at 1,080,000. Settle: Dr Bank 1,090,000, Cr Receivable 1,080,000, Cr Realised FX gain 10,000.

Total gain over the life: 10,000. Realised gain matches the cash result. Check: 10,000 x (109 - 108) = 10,000. Formula: $\text{FX difference} = \text{amount} \times (\text{rate}_{\text{settle}} - \text{rate}_{\text{booking}})$.

## 4. Pitfalls
- **Using one rate for everything.** Different processes need different rate types; define them.
- **Skipping period-end revaluation.** The balance sheet overstates or understates foreign balances.
- **Rates loaded by hand.** Errors happen; automate the feed and require approval for overrides.
- **Rounding at document level only.** Accumulated cents break reconciliation; follow the ERP's rounding configuration.
- **Confusing translation with revaluation.** Revaluation restates foreign-currency items; translation restates a foreign subsidiary's whole ledger for consolidation.

## 5. Try It
EUR 20,000 receivable booked at 130, settled at 126. Compute the realised difference and name the account type.

<details><summary>Answer</summary>

20,000 x (126 - 130) = -80,000 BDT: a realised exchange loss (expense).
</details>

## 6. Recall
Q: What is the functional currency?
A: The main currency of the entity's operating environment, used to keep its ledger.

Q: Realised versus unrealised exchange difference?
A: Realised arises on settlement; unrealised arises from revaluing open items at period end.

Q: Which rate is used to revalue open items at period end?
A: The closing rate.

Q: Why store rates with more decimals than amounts?
A: To avoid rounding error accumulating on large amounts.

@@ 3 | TOPIC | Intercompany Transactions and Eliminations | Trading between group entities and removing it from group results | MUST
# Intercompany Transactions and Eliminations

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
If you move BDT 1,000 from your left pocket to your right pocket, you are not richer. A group is the same: when Manufacturing sells to Distribution, the group has not earned anything until Distribution sells to an outside customer. Group reports must remove these internal transactions.

## 2. How It Works
**Intercompany (IC) flows** in Meghna Foods:
- Manufacturing sells finished goods to Distribution (sale and purchase).
- Exports buys from Manufacturing; Exports invoices foreign buyers.
- Shared services (head office IT) charged to entities (service recharge).
- Loans and dividends between entities.

**Mechanics.** An IC sale creates a sales invoice in company A and a matching vendor bill in company B. Mirror accounts (IC receivable in A, IC payable in B) must **match in amount and currency**. Good ERPs create the mirror document automatically.

**Pricing.** Transfer prices must be defensible (arm's-length) for tax; the tax authority may query them. Record the method (cost plus, resale minus). Verify local transfer-pricing rules with tax advisers.

**Elimination at consolidation:**
1. Eliminate IC receivable against IC payable.
2. Eliminate IC revenue against IC cost of sales (or purchases).
3. Eliminate **unrealised profit in closing inventory**: goods bought internally but not yet sold outside carry the seller's margin.

**Reconciliation.** At period end the IC balances are compared and differences investigated (timing, FX, disputed amounts). A monthly IC reconciliation report and a deadline prevent last-minute chaos.

```mermaid
flowchart LR
    M["Manufacturing: sells"] -- "Invoice BDT 50m" --> D["Distribution: buys"]
    D -- "sells outside" --> C["External customers"]
    M -. "eliminate at group level" .- D
```

## 3. Worked Example
Manufacturing sells goods to Distribution for BDT 50,000,000 (cost to Manufacturing BDT 40,000,000, margin 10,000,000). At period end Distribution still holds 30 percent of these goods.

Eliminations on consolidation:
- IC revenue / IC purchase: 50,000,000 eliminated on both sides.
- IC receivable / payable: any open balance eliminated.
- Unrealised profit: 30 percent x 10,000,000 = 3,000,000. Entry: Dr Group cost of sales (or profit) 3,000,000 / Cr Inventory 3,000,000.

Group inventory is reduced to the original cost of what is held (30 percent x 40,000,000 = 12,000,000), not the transfer price (15,000,000).

## 4. Pitfalls
- **IC mismatches discovered at month-end.** Use mirrored automatic documents and a mid-month check.
- **IC in different currencies without agreed rate.** Agree the rate source and date.
- **Forgetting unrealised profit.** Group profit is overstated.
- **Transfer prices set without tax review.** Risk of penalties; document the method.
- **Using intercompany accounts for ordinary external partners.** Flag partners as IC properly so the system knows what to eliminate.

## 5. Try It
Distribution still holds 40 percent of goods bought at 20,000,000 whose cost to the seller was 16,000,000. Compute the unrealised profit.

<details><summary>Answer</summary>

Margin = 4,000,000; 40 percent = 1,600,000 unrealised profit to eliminate.
</details>

## 6. Recall
Q: Why eliminate intercompany sales in group reports?
A: Internal trading does not create revenue for the group, so it would be double counted.

Q: What is unrealised profit in inventory?
A: The seller's margin on goods still held by the buying group entity.

Q: How should IC partners be flagged?
A: As internal companies in the partner master so the system routes eliminations.

Q: What must IC receivable and payable do at period end?
A: Match in amount and currency, with differences explained.

@@ 3 | TOPIC | Consolidation and Group Reporting | Combining entity ledgers into one set of group financial statements | MUST
# Consolidation and Group Reporting

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Three students each submit a report; the teacher needs one class report. She adds the numbers but removes anything counted twice (what students lent each other) and converts everything to the same units. That is consolidation.

## 2. How It Works
**Steps of a consolidation cycle:**
1. **Close** each entity's books for the period.
2. **Map** local accounts to group accounts.
3. **Translate** foreign-currency ledgers to reporting currency (closing rate for balance sheet, average rate for income statement; difference goes to a translation reserve in equity).
4. **Adjust** for group policies (IFRS differences, fair-value adjustments).
5. **Eliminate** intercompany balances, transactions and unrealised profit.
6. **Handle ownership**: full, proportional or equity method; non-controlling interest if ownership is below 100 percent.
7. **Report**: group balance sheet, income statement, cash flow, segment reports.

**Where it runs.** Options: inside the ERP (native consolidation or multi-company reports), a dedicated tool (a consolidation module or EPM tool), or spreadsheets. For three entities in one ERP instance, native multi-company reporting plus an elimination journal is often enough. Mark the choice in the architecture.

**Controls.** Period locks, a close calendar, a checklist, sign-off per entity, and an audit trail of adjustments.

Meghna is 100 percent owned by one family holding, so non-controlling interest does not arise; if a new joint venture appears, the design must be revisited.

```mermaid
flowchart LR
    E1["Entity ledger 1"] --> MAP["Map to group CoA"]
    E2["Entity ledger 2"] --> MAP
    E3["Entity ledger 3"] --> MAP
    MAP --> ELI["Eliminate intercompany"]
    ELI --> ADJ["Group adjustments"]
    ADJ --> REP["Group statements"]
```

## 3. Worked Example
Trial balance extract, BDT million, after mapping:

| Line | Manufacturing | Distribution | Exports | Sum | Eliminations | Group |
|---|---|---|---|---|---|---|
| Revenue | 400 | 300 | 100 | 800 | -50 | 750 |
| Cost of sales | 280 | 230 | 70 | 580 | -50 +3 | 533 |
| Gross profit | 120 | 70 | 30 | 220 | -3 | 217 |

Check: revenue 800 - 50 = 750. Cost of sales 580 - 50 + 3 = 533. Gross profit 750 - 533 = 217, which equals 220 - 3. The 3 is the unrealised profit from the previous topic. The close calendar: Day 3 entity close, day 4 intercompany reconciliation, day 5 consolidation and sign-off.

## 4. Pitfalls
- **Consolidating before entities are closed.** Late entries make group numbers wrong; enforce the calendar.
- **No audit trail for manual eliminations.** Use journal entries with references and approval.
- **Forgetting translation differences.** Equity does not balance. Use a translation reserve account.
- **Tool choice by habit.** Do not buy a consolidation tool for three simple entities; do not use spreadsheets for twenty.

## 5. Try It
Revenue is 500 and 300 for two entities, with 40 of IC sales between them. What is group revenue?

<details><summary>Answer</summary>

500 + 300 - 40 = 760.
</details>

## 6. Recall
Q: What is the sequence of consolidation steps?
A: Close entities, map accounts, translate currency, adjust to group policy, eliminate intercompany, report.

Q: Which rates are used for translation?
A: Closing rate for the balance sheet and average rate for the income statement, with the difference in a translation reserve.

Q: When does non-controlling interest appear?
A: When the group owns less than 100 percent of a consolidated subsidiary.

Q: What controls protect the close?
A: A close calendar, period locks, sign-off per entity and an audit trail.

@@ 3 | TOPIC | Multi-Company Security, Tax and Localisation | Access boundaries between entities and country-specific rules in one ERP | SHOULD
# Multi-Company Security, Tax and Localisation

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
An apartment building has one main door but each flat has its own lock. A group ERP is the same: everyone enters the same system, but a clerk in Distribution should not open the Manufacturing payroll.

## 2. How It Works
**Access model.** Combine three ideas:
- **Roles** (what you can do: create invoice, approve payment).
- **Company access** (which entities you may see or post to).
- **Data rules** (record-level limits such as own region or own warehouse).

Add **segregation of duties (SoD)**: the person who creates a vendor should not approve its payments. Document conflicting role pairs and review them every quarter.

**Shared versus entity-specific data**:

| Data | Typical scope |
|---|---|
| Product master | Shared, entity properties |
| Customer and vendor | Shared with entity-specific credit, accounts |
| Chart of accounts | Per entity (mapped to group) |
| Prices, taxes, banks | Entity-specific |
| Employees, payroll | Entity-specific, restricted |

**Tax and localisation.** Each country or entity needs its own tax set: VAT rates, withholding or advance taxes, tax reports, e-invoicing. In Bangladesh, VAT rules, mushak forms and electronic filing change over time (verify current rules and any e-invoicing mandate with the tax adviser and the ERP vendor's localisation pack). Ensure the ERP version has a maintained localisation, or budget for building and updating one.

**Audit and privacy.** Log who changed master data and payments. Treat employee and customer data under applicable data protection obligations (verify current Bangladesh data protection law status).

```mermaid
flowchart TB
    U["User"] --> R["Roles"]
    U --> CA["Company access"]
    R --> P["Permissions"]
    CA --> D["Visible entities"]
    P --> A["Allowed actions"]
    D --> A
```

## 3. Worked Example
Fatema works in Distribution's accounts receivable.

| Setting | Value |
|---|---|
| Role | AR clerk |
| Company access | Meghna Distribution only |
| Warehouse rule | Dhaka and Chattogram |
| SoD | Cannot approve credit notes above BDT 50,000 |

She can see Distribution customers, post receipts, and run Distribution reports. A consolidation report available to the CFO shows all companies. A quarterly SoD report lists users holding conflicting roles; Fatema appears nowhere on it. If she were also made "vendor creator" and "payment approver", the report would flag her.

## 4. Pitfalls
- **Giving admin rights "temporarily".** They are rarely removed; use time-limited elevated access with approval.
- **Role explosion.** Hundreds of roles are unmanageable; design around job families with a few add-ons.
- **Ignoring localisation updates.** Tax rule changes break invoices; budget for patching.
- **Shared logins.** Destroy auditability; one person, one account.

## 5. Try It
List two conflicting role pairs in procurement and finance.

<details><summary>Answer</summary>

Create vendor plus approve payment; raise purchase order plus approve goods receipt (or create invoice plus approve credit note).
</details>

## 6. Recall
Q: What is segregation of duties?
A: Splitting critical steps among different people so one person cannot both commit and conceal an error or fraud.

Q: Which three ideas form a multi-company access model?
A: Roles, company access and record-level data rules.

Q: Why check a localisation pack before choosing an ERP?
A: Tax and statutory reports differ by country and must be maintained as rules change.

Q: Who should own an elevated-access review?
A: Someone independent of the users involved, such as internal audit or the security officer.
