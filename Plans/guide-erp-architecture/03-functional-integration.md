@@ 1 | MODULE | Phase 3 - Finance, SCM, HR and CRM Integration | How the functional areas hand data to each other inside the ERP | MUST
# Phase 3: Finance, SCM, HR and CRM Integration

Modules are only useful if they agree on the facts. When the warehouse ships, finance must recognise cost; when payroll runs, the ledger must show expense and liabilities; when sales wins a deal, production must see the demand. This phase is about **integration inside the ERP**: which module owns which data, which events create which documents, and where things typically break.

```mermaid
flowchart LR
    CRM["CRM"] --> SAL["Sales"]
    SAL --> INV["Inventory"]
    PUR["Purchasing"] --> INV
    INV --> FIN["Finance"]
    MFG["Manufacturing"] --> INV
    HR["HR and Payroll"] --> FIN
    SAL --> FIN
    PUR --> FIN
```

**Prerequisites:** Phases 1 and 2.

@@ 2 | MODULE | Finance and supply chain | The ledger as the hub and the stock flows that feed it | MUST
# Finance and supply chain

**Shared analogy: the water supply network.** Finance is the water-treatment plant that every pipe connects to. Purchasing, stock and production are pipes; if a pipe is not connected, the plant measures nothing.

Topics: finance as an integration hub, inventory valuation, and manufacturing planning.

@@ 3 | TOPIC | Finance as the Integration Hub | Sub-ledgers, automatic posting and reconciliation | MUST
# Finance as the Integration Hub

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Think of a school principal's office. Every class teacher submits attendance and marks; the principal's file must always reflect all of them. If a teacher keeps a private register that never reaches the office, the school's records are wrong. The general ledger is the principal's file; every module is a class teacher.

## 2. How It Works
**Sub-ledgers and the general ledger (GL).** Detailed records live in sub-ledgers: receivables (per customer), payables (per vendor), inventory (per item), fixed assets (per asset), payroll (per employee). Each posts summarised entries into **control accounts** in the GL. The sum of the sub-ledger must equal the control account at all times.

**Automatic posting** uses account determination rules: a transaction type plus a classification gives the accounts. Example in generic terms:

| Transaction | Classification | Debit | Credit |
|---|---|---|---|
| Goods receipt | Raw material | Inventory - raw | GR/IR clearing |
| Delivery | Finished good | COGS | Inventory - finished |
| Customer invoice | Domestic, standard VAT | Receivable | Revenue, VAT payable |
| Vendor bill | Service | Expense | Payable, VAT input |

Architects define the **posting matrix** with finance, because it is a contract: operations create documents, finance relies on them.

**Period-end processes** that touch every module: accruals, depreciation, FX revaluation, inventory costing run, bank reconciliation, intercompany reconciliation, then lock the period.

**Reconciliation checks to automate:**
- Sub-ledger totals equal control account totals.
- Inventory quantity value equals stock accounts.
- GR/IR (goods received not invoiced) ageing within limits.
- Bank statement lines matched to ledger entries.

```mermaid
flowchart TB
    AR["Receivables sub-ledger"] --> GL["General ledger"]
    AP["Payables sub-ledger"] --> GL
    INV["Inventory sub-ledger"] --> GL
    FA["Fixed assets"] --> GL
    PAY["Payroll"] --> GL
    GL --> REP["Financial statements"]
```

## 3. Worked Example
Daily reconciliation job for Meghna Distribution. The query returns the difference between receivables sub-ledger and control account:

```sql
SELECT (SELECT COALESCE(SUM(amount_due),0) FROM ar_open_items WHERE company_id = 2) AS subledger,
       (SELECT COALESCE(SUM(debit - credit),0) FROM gl_lines
          WHERE company_id = 2 AND account_code = '120100') AS control;
```

If subledger is 18,420,000 and control is 18,400,000, the difference of 20,000 means a manual journal hit the control account. The job raises an alert; the controller finds the journal, reverses it and posts through a proper receipt. The fix to the process: block manual postings to account 120100 for all but the controller.

## 4. Pitfalls
- **Posting rules defined by IT alone.** Finance must sign them off; wrong account mapping misstates results for months.
- **Allowing manual journals to control accounts.** Breaks the tie-out; restrict.
- **Late costing runs.** Inventory value is wrong at close; schedule before period lock.
- **No reconciliation owner.** Differences linger; assign each reconciliation to a named person.

## 5. Try It
1. Draw the entries for a vendor bill of BDT 100,000 plus 15 percent VAT (for exercise purposes, ignoring recoverability rules).
2. Name two reconciliations you would automate daily.

<details><summary>Answer</summary>

1. Dr Expense 100,000, Dr VAT input 15,000 / Cr Payable 115,000 (verify actual VAT treatment locally).
2. Sub-ledger to control account tie-out; bank statement matching.
</details>

## 6. Recall
Q: What is a control account?
A: A GL account whose balance must equal the total of a sub-ledger and that only the sub-ledger should post to.

Q: What is a posting matrix?
A: A table agreed with finance that maps each business transaction to debit and credit accounts.

Q: What is GR/IR?
A: A clearing account holding goods received but not yet invoiced.

Q: Why run costing before period lock?
A: So inventory and cost of sales are final before the books close.

@@ 3 | TOPIC | Procurement, Inventory and Valuation | From purchase order to stock value and cost of goods sold | MUST
# Procurement, Inventory and Valuation

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A grocery shelf holds cartons bought at different prices on different days. When you sell one, which price counts as your cost? Valuation methods answer that question. The answer changes your profit, not your cash.

## 2. How It Works
**Procurement flow:** requisition, request for quotation, purchase order, goods receipt, vendor bill, payment. Controls: approval limits, preferred vendors, three-way match, tolerance rules.

**Inventory structure:** warehouses, locations (shelf, bin), lots or batches (essential for food: expiry and recall), serial numbers, units of measure with conversions, and quality status (available, quarantine, blocked).

**Valuation methods:**

| Method | Idea | Effect |
|---|---|---|
| FIFO | Oldest cost leaves first | Cost of sales follows older prices |
| Weighted average | Average cost recalculated on each receipt | Smooths price swings |
| Standard cost | Fixed planned cost; variances posted | Common in manufacturing, needs variance analysis |

IFRS (and BFRS, verify) allow FIFO and weighted average; LIFO is not allowed under IFRS.

**Landed cost** adds freight, duty and insurance to the item cost. For imports this matters: Meghna's imported packaging film needs customs duty added to the stock value.

**Replenishment** methods: reorder point, min-max, MRP-driven, or manual. Safety stock covers lead-time variation.

**Food-specific controls:** FEFO (first expired, first out), shelf-life checks at sale, batch traceability from supplier lot to customer delivery.

```mermaid
flowchart LR
    PR["Requisition"] --> PO["Purchase order"]
    PO --> GR["Goods receipt"]
    GR --> QC{"Quality check"}
    QC -- "Pass" --> STK["Available stock"]
    QC -- "Fail" --> RET["Return to supplier"]
    STK --> VB["Vendor bill and match"]
```

## 3. Worked Example
Purchases of an item: 100 units at BDT 10, then 100 units at BDT 12. Sale of 150 units.

| Method | Cost of 150 sold | Value of 50 left |
|---|---|---|
| FIFO | 100 x 10 + 50 x 12 = 1,600 | 50 x 12 = 600 |
| Weighted average | average = (1,000 + 1,200) / 200 = 11; 150 x 11 = 1,650 | 50 x 11 = 550 |

Both add to 2,200 total cost. FIFO shows profit 50 higher in a rising-price period. The architect's job: select one method per product category, document it, and ensure the ERP product category carries the method so that finance and operations agree.

## 4. Pitfalls
- **Changing valuation method mid-year without a plan.** Revaluation entries and audit consequences follow; decide at design time.
- **Ignoring landed costs.** Margins look better than reality; configure cost components.
- **No batch tracking for food.** A recall becomes impossible. Make lot numbers mandatory.
- **Negative stock allowed.** Costs become wrong; block it or monitor tightly.
- **Unit-of-measure conversions wrong.** One carton equals 24 bottles but entered as 12; test conversions.

## 5. Try It
Under weighted average, purchases of 50 at BDT 20 and 150 at BDT 24 are followed by a sale of 100. Compute the cost of the sale.

<details><summary>Answer</summary>

Average = (1,000 + 3,600) / 200 = 23. Cost of sale = 100 x 23 = 2,300.
</details>

## 6. Recall
Q: Which inventory valuation method does IFRS prohibit?
A: LIFO.

Q: What is landed cost?
A: The item cost plus freight, duty, insurance and other costs to bring it to the warehouse.

Q: What does FEFO mean?
A: First expired, first out: stock with the nearest expiry is issued first.

Q: Why is lot tracking critical for a food manufacturer?
A: It lets you trace supplier lots to customers and run recalls.

@@ 3 | TOPIC | Manufacturing, MRP and Costing | Bills of materials, planning, work orders and production costing | MUST
# Manufacturing, MRP and Costing

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A bakery plans tomorrow's bread by looking at orders, the flour already in the store, and the flour on its way. Material requirements planning (MRP) does the same sum for every ingredient of every product, every day.

## 2. How It Works
**Core master data:**
- **Bill of materials (BOM)**: ingredients, quantities and scrap per unit of product. May be multi-level.
- **Routing**: operations, work centres, time per operation.
- **Work centres**: capacity, cost per hour.

**MRP logic** for each component:

$$\text{Net requirement} = \text{Gross requirement} - \text{On hand} - \text{On order} + \text{Safety stock}$$

Then apply lot sizing and lead time to suggest purchase orders or work orders.

**Production execution:** planned order, released work order, material issue (backflush or manual), operation confirmation, quality inspection, finished-goods receipt, by-products and waste recorded.

**Production costing:** actual cost = materials + labour + overhead. Planned versus actual gives **variances** (price, usage, efficiency).

**Food-specific:** yield and moisture loss, co-products, recipe versions, allergen flags, batch records and shelf-life dates.

**Integration points:** MRP creates purchase requisitions (procurement), work order issues stock (inventory), completion posts to the ledger (finance), labour hours come from time records (HR).

```mermaid
flowchart LR
    DEM["Demand: orders and forecast"] --> MRP["MRP run"]
    MRP --> PRQ["Purchase requisitions"]
    MRP --> WO["Work orders"]
    WO --> ISS["Issue materials"]
    ISS --> FG["Finished goods receipt"]
    FG --> COST["Production cost to ledger"]
```

## 3. Worked Example
Order: 1,000 cartons of mango juice. BOM per carton: 6 kg mango pulp, 1.5 kg sugar.

| Component | Gross | On hand | On order | Safety | Net |
|---|---|---|---|---|---|
| Mango pulp (kg) | 6,000 | 2,000 | 1,000 | 0 | 6,000 - 2,000 - 1,000 = 3,000 |
| Sugar (kg) | 1,500 | 500 | 0 | 200 | 1,500 - 500 - 0 + 200 = 1,200 |

MRP suggests purchase requisitions for 3,000 kg pulp and 1,200 kg sugar, timed back from the production date by the supplier lead time (for example 7 days for sugar). Standard cost per carton: pulp 6 x 120 = 720, sugar 1.5 x 110 = 165, labour and overhead 95, total 980 BDT.

## 4. Pitfalls
- **Wrong BOMs.** MRP amplifies bad data. Own the BOM with production, review quarterly.
- **Unrealistic lead times.** Late suppliers break plans; track actual lead times.
- **No scrap or yield in BOM.** Stock drifts; include yield factors.
- **Backflushing without accurate counts.** Errors accumulate silently; reconcile with counts.
- **Treating MRP output as law.** Planners must review exceptions.

## 5. Try It
Gross requirement 800, on hand 150, on order 250, safety 50. Compute net requirement.

<details><summary>Answer</summary>

800 - 150 - 250 + 50 = 450.
</details>

## 6. Recall
Q: What does a bill of materials define?
A: The components and quantities needed to make one unit of a product.

Q: Write the net requirement formula.
A: Gross minus on hand minus on order plus safety stock.

Q: What are production variances?
A: Differences between planned (standard) and actual cost: price, usage and efficiency.

Q: Which module's data feeds labour cost into production costing?
A: HR and time tracking.

@@ 2 | MODULE | People and customers | HR, payroll and CRM connected to the rest of the ERP | SHOULD
# People and customers

**Shared analogy: the front door and the staff door.** Customers come in through the front (CRM and sales); employees come through the back (HR and payroll). Both must end up in the same accounting office.

Topics: HR and payroll integration; CRM-to-sales integration; and a cross-module data-ownership map.

@@ 3 | TOPIC | HR and Payroll Integration | Employee master, attendance, payroll posting and cost allocation | SHOULD
# HR and Payroll Integration

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
Payroll is like a school's report cards: it needs attendance (HR), marks (rules), and ends with a record that goes into the school's permanent file (the ledger). Wrong attendance means wrong marks, and the final file inherits the mistake.

## 2. How It Works
**HR master data:** employee, position, department, grade, manager, contract, bank account, legal entity. The **employer entity** matters: payroll is posted to the company that employs the person; cross-charges go via intercompany.

**Time data:** attendance (biometric devices), leave, overtime, shift. Integration is usually a file or API from the attendance device to the HR module, with a daily validation.

**Payroll run:** earnings (basic, allowances, overtime) less deductions (tax, provident fund, loans), producing net pay. Rules differ by country; verify current Bangladesh income tax and labour-law rules before coding them.

**Accounting integration:**
- Salary expense by cost centre (department or production line).
- Liabilities: salary payable, tax payable, provident fund payable.
- Bank payment file for salaries (format from the bank).

**Cost allocation:** factory labour feeds production cost (direct labour); office salaries go to overheads.

**Privacy:** employee data is confidential; payroll roles are separated from general HR roles.

```mermaid
flowchart LR
    ATT["Attendance device"] --> HR["HR time records"]
    HR --> PAY["Payroll run"]
    PAY --> GL["Ledger postings"]
    PAY --> BANK["Bank salary file"]
    PAY --> SLIP["Payslips"]
```

## 3. Worked Example
Employee in Meghna Manufacturing: basic 40,000, house rent 20,000, medical 5,000 (gross 65,000). Deductions: provident fund 10 percent of basic = 4,000; income tax withheld 2,500 (assumed). Employer matches provident fund 4,000 (assumed policy).

Net pay = 65,000 - 4,000 - 2,500 = 58,500.

| Account | Debit | Credit |
|---|---|---|
| Salary expense | 65,000 | |
| Provident fund expense | 4,000 | |
| Salary payable | | 58,500 |
| Provident fund payable | | 8,000 |
| Tax payable | | 2,500 |
| Total | 69,000 | 69,000 |

Debits equal credits. Paying salary later: Dr Salary payable 58,500 / Cr Bank 58,500. The salary expense is allocated to the cost centre "Gazipur production" for costing.

## 4. Pitfalls
- **Payroll on a different employee list from HR.** Ghost employees appear; one master only.
- **Manual overtime sheets.** Errors and fraud; integrate with attendance.
- **Hard-coding tax rules.** They change yearly; keep them as configurable tables.
- **Not separating payroll access.** Salaries leak; restrict roles and log access.
- **Employees posted to the wrong legal entity.** Costs and tax filings go to the wrong company.

## 5. Try It
Compute net pay for gross 80,000, deductions 6,000 PF and 4,000 tax. Which accounts hold employer liabilities?

<details><summary>Answer</summary>

Net = 80,000 - 6,000 - 4,000 = 70,000. Liabilities: salary payable, provident fund payable, tax payable.
</details>

## 6. Recall
Q: Which entity posts the payroll expense?
A: The legal entity that employs the person.

Q: Why integrate attendance devices with payroll?
A: To avoid manual overtime and leave errors and fraud.

Q: Where do production staff costs go?
A: Into production cost (direct labour) via cost centres.

Q: Why keep tax rules in tables?
A: They change regularly and must be updated without code changes.

@@ 3 | TOPIC | CRM, Sales and Customer Data Integration | From lead to order, and keeping one customer record | SHOULD
# CRM, Sales and Customer Data Integration

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
A shop owner who remembers each customer's name, taste and credit limit is a walking CRM. When the business grows, that memory must live in a system so any salesperson, accountant and delivery driver sees the same customer.

## 2. How It Works
**Lead-to-cash chain:** lead, opportunity, quotation, sales order, delivery, invoice, payment, after-sales service. CRM covers the first stages; the ERP carries the rest. Smooth conversion needs the **customer record** to be shared: a lead converts to a customer without retyping.

**Key integration points:**
- Quotation to sales order: price lists, discounts, taxes, delivery terms carry over.
- Credit limit: finance sets it; sales order checks it against open receivables.
- Customer segments and territories drive pricing and reporting.
- Field-sales app orders flow into the ERP (offline-capable queue).
- Service tickets link to invoices and warranty.

**Customer master design:** one **party** record with roles (customer, vendor, bank) and multiple addresses and contacts. De-duplication rules (tax ID, phone, name similarity) and a data steward matter.

**Pipeline metrics:** conversion rate, average deal size, sales cycle. Forecasts from the pipeline can feed demand planning if probability weights are used:

$$\text{Weighted forecast} = \sum_i \text{value}_i \times p_i$$

```mermaid
flowchart LR
    L["Lead"] --> O["Opportunity"]
    O --> Q["Quotation"]
    Q --> SO["Sales order"]
    SO --> DEL["Delivery"]
    DEL --> INV["Invoice"]
    INV --> PAY["Payment"]
```

## 3. Worked Example
Pipeline for a supermarket chain contract:

| Opportunity | Value (BDT) | Probability | Weighted |
|---|---|---|---|
| Chain A | 12,000,000 | 0.6 | 7,200,000 |
| Chain B | 8,000,000 | 0.4 | 3,200,000 |
| Restaurant group | 3,000,000 | 0.8 | 2,400,000 |
| Total | 23,000,000 | | 12,800,000 |

Weighted forecast: BDT 12.8 million, which production planning can use as a soft demand signal (not as firm orders). When Chain A signs, the quotation becomes a sales order: the ERP checks Chain A's credit limit (BDT 10 million) against open receivables of BDT 4 million plus the first order of BDT 5 million: 9 million is under the limit, so it is confirmed. A second order of BDT 3 million would exceed it and require finance approval.

## 4. Pitfalls
- **CRM and ERP as two silos with duplicate customers.** Choose one owner and sync with unique IDs.
- **Counting pipeline as demand.** Weighted forecast is a hint, not an order.
- **Discounts without approval rules.** Margin erodes; configure approval workflows.
- **Field app sync conflicts.** Define last-write rules and ID generation (offline orders need temporary numbers).

## 5. Try It
Compute the weighted forecast for deals of 5 million at 0.5 and 2 million at 0.9.

<details><summary>Answer</summary>

2.5 + 1.8 = 4.3 million.
</details>

## 6. Recall
Q: Which record should be shared between CRM and ERP?
A: The customer (party) master with its contacts and addresses.

Q: What does a credit check compare?
A: The customer's credit limit against open receivables plus the new order.

Q: Weighted pipeline formula?
A: Sum of deal value times win probability.

Q: Why is a data steward needed for customer data?
A: To prevent duplicates and keep the master accurate.

@@ 3 | TOPIC | Cross-Module Data Ownership and Integration Map | Deciding which module owns each data object and event | MUST
# Cross-Module Data Ownership and Integration Map

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
In a shared kitchen everyone assumes someone else buys salt. A data-ownership map says: "Ravi buys salt." In an ERP the same idea prevents three modules from each keeping their own copy of price lists.

## 2. How It Works
A **data ownership matrix** lists each business object, the **owner module and role** (who creates and changes it), the **consumers**, and the **sync rule**.

| Object | Owner | Consumers | Rule |
|---|---|---|---|
| Customer | Sales (steward), credit by Finance | Sales, AR, CRM | Created once, credit fields locked to Finance |
| Product | Product team | Sales, Purchase, Inventory, Finance | Created with category, UoM and accounts |
| Vendor | Procurement | AP, Purchase | Bank change needs second approval |
| Price list | Sales | Sales, e-commerce | Version with validity dates |
| Employee | HR | Payroll, Access, Finance | Single master |
| Chart of accounts | Finance | All | Controlled change |

**Event map** complements it: business events (order confirmed, goods shipped, invoice posted, payment received) with the modules that react. When you plan integrations with external systems (Phase 6), you reuse this map.

**RACI** (Responsible, Accountable, Consulted, Informed) per object avoids disputes about who may change what.

```mermaid
flowchart LR
    SO["Order confirmed"] --> RES["Reserve stock"]
    SO --> CR["Update credit exposure"]
    SH["Goods shipped"] --> COGS["Post cost of goods sold"]
    SH --> INVC["Allow invoicing"]
    PAYR["Payment received"] --> AR["Close receivable"]
    PAYR --> CR2["Release credit exposure"]
```

## 3. Worked Example
Problem at Meghna Distribution: product prices exist in the ERP price list, in an Excel sheet used by field sales, and in the e-commerce plugin. Prices disagree on 7 percent of items.

Decision: the ERP price list is the owner. Excel is retired. The field-sales app and e-commerce read prices through an API once per hour. A change request process: Sales manager edits the price list; finance approves changes above 5 percent; effective date is mandatory. After two months a reconciliation script shows 0 mismatches, tested by comparing hashes of the three price lists nightly.

## 4. Pitfalls
- **Shared ownership.** "Everyone owns it" means nobody does. Name one owner.
- **Ownership without a process.** Document the change path and approvals.
- **Forgetting derived data.** Reports and caches copy data; know how they refresh.
- **Updating master data directly in the database.** Skips validations and audit; forbid it.

## 5. Try It
Create a mini-matrix for vendor bank details, naming owner, consumers and a control.

<details><summary>Answer</summary>

Owner: procurement master data team; consumers: AP, payment runs; control: any bank change requires a second approver and a call-back to the vendor.
</details>

## 6. Recall
Q: What does a data ownership matrix list?
A: Each object with its owner, consumers and sync or change rule.

Q: Why have a single owner per data object?
A: It prevents conflicting copies and unclear accountability.

Q: What does RACI stand for?
A: Responsible, Accountable, Consulted, Informed.

Q: What links modules besides master data?
A: Business events that trigger documents and postings in other modules.
