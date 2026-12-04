@@ 1 | MODULE | Phase 5 - Merchandising and Inventory | How businesses that buy and resell goods record purchases, sales, discounts, statements and inventory costs | 
Until now most examples sold services. A merchandiser (a shop, a wholesaler, a distributor) buys goods, holds them as inventory, and resells them. This adds a new core number: Cost of Goods Sold (COGS), the cost of the items that left the shelf. Gross profit, sales minus COGS, is the first measure of whether the trading model works.

This phase covers the basic accounts (purchases, returns, freight), cash discounts offered for early payment on both the buying and selling side, and how those pieces flow into the three main statements for a merchandiser. A running example, Harbor Goods, ties the income statement, statement of retained earnings and balance sheet together.

The last four topics address a deceptively tricky question: when prices change, which cost belongs to the units sold and which to the units left? FIFO, LIFO and weighted average give different, equally legitimate answers. For an ERP-minded learner, this is exactly the logic behind inventory valuation settings in any ERP.

@@ 3 | TOPIC | Inventory Explained - Merchandising Accounting Basics | Inventory, COGS, perpetual versus periodic systems and the basic merchandising accounts | MUST
## 1. Concept Explained

A grocery shelf is like a bucket of water. Water goes in when the delivery truck arrives (purchases) and goes out when customers buy (sales). The water level at closing time is **ending inventory**. The water that flowed out, valued at what it cost you, is **Cost of Goods Sold (COGS)**. Whatever is not still in the bucket was sold.

A **merchandiser** buys finished goods and resells them. Its inventory is a current asset until sold, then becomes an expense (COGS). Inventory is recorded at **cost**, which includes the invoice price plus freight-in and anything needed to get the goods ready for sale, less discounts and returns.

Two ways to track inventory:
- **Perpetual system**: the Inventory account is updated with every purchase and sale; COGS is recorded at each sale. This is what barcode scanners and ERPs do.
- **Periodic system**: Inventory is updated only after a physical count at period end; COGS is worked out by a formula.

Freight terms matter: **FOB shipping point** means the buyer owns goods once they leave the seller and pays freight-in (added to inventory cost); **FOB destination** means the seller owns them until arrival and pays freight-out (a selling expense for the seller).

## 2. Formulas and Rules

$$\text{COGS} = \text{Beginning inventory} + \text{Net purchases} + \text{Freight-in} - \text{Ending inventory}$$

$$\text{Net purchases} = \text{Purchases} - \text{Purchase returns} - \text{Purchase discounts}$$

$$\text{Gross profit} = \text{Net sales} - \text{COGS}, \qquad \text{Gross margin \%} = \frac{\text{Gross profit}}{\text{Net sales}}$$

Perpetual entries:

| Event | Debit | Credit |
|---|---|---|
| Buy goods on credit | Inventory | Accounts Payable |
| Pay freight-in | Inventory | Cash |
| Sell on credit | Accounts Receivable | Sales Revenue |
| Record cost of the sale | Cost of Goods Sold | Inventory |

```mermaid
flowchart LR
A["Beginning inventory"] --> C["Goods available for sale"]
B["Net purchases + freight-in"] --> C
C --> D["Ending inventory (balance sheet)"]
C --> E["COGS (income statement)"]
```

## 3. Sample Problem

Maple Shoes (periodic system) reports: beginning inventory $20,000; purchases $90,000; purchase returns $3,000; freight-in $2,000; sales $130,000; ending inventory (physical count) $25,000. Compute COGS and gross profit. Then, using the perpetual system, record a sale of shoes for $1,200 cash that cost $700.

## 4. Solution

Goods available for sale = 20,000 + (90,000 - 3,000 + 2,000) = 20,000 + 89,000 = $109,000.

COGS = 109,000 - 25,000 = **$84,000**.

Gross profit = 130,000 - 84,000 = **$46,000**. Gross margin = 46,000 / 130,000 = 35.4%.

Perpetual sale entries:

| Account | Debit | Credit |
|---|---|---|
| Cash | 1,200 | |
| Sales Revenue | | 1,200 |

| Account | Debit | Credit |
|---|---|---|
| Cost of Goods Sold | 700 | |
| Inventory | | 700 |

Gross profit on that sale is 1,200 - 700 = $500. Two entries are needed: one for the price, one for the cost.

## 5. Pitfalls

- **Treating inventory purchases as expenses.** Fix: purchases are an asset until sold.
- **Putting freight-out into inventory.** Fix: freight-out is a selling expense; only freight-in joins inventory.
- **Recording only the sales entry** under perpetual. Fix: always add the COGS entry.
- **Using retail price for inventory.** Fix: always measure it at cost.

## 6. Recall

Q: What is COGS?
A: The cost of the inventory that was sold during the period.

Q: Perpetual versus periodic?
A: Perpetual updates inventory with every transaction; periodic updates it only after a physical count.

Q: What is freight-in?
A: Shipping paid by the buyer to receive goods; it is added to inventory cost.

Q: How do you compute gross profit?
A: Net sales minus cost of goods sold.

@@ 3 | TOPIC | Purchase Discounts | Cash discounts for early payment, terms such as 2/10 n/30, and the cost of skipping them | MUST
## 1. Concept Explained

A friend lends you money and says: "Pay me back this week and I will knock 2% off; wait a month and it is the full amount." The discount is a reward for speed. Suppliers do the same, because cash now is worth more than cash later.

Credit terms such as **2/10, n/30** read as: take a 2% discount if you pay within 10 days; otherwise the full amount is due within 30 days (n = net). The 10-day window is the **discount period**.

For the buyer, the discount is a **purchase discount**. It reduces the cost of inventory. Under the perpetual system and the **gross method** (record the invoice at full price, record the discount only if taken), a taken discount credits Inventory, since the goods now cost less. Under the **net method** the invoice is recorded net of the discount from day one.

Is the discount worth taking? Almost always yes. Skipping a 2/10 n/30 discount is like borrowing at an annual interest rate near 37%, far more than a typical bank loan.

The discount applies to the **merchandise price**, not to freight charges that the seller did not invoice as part of goods (check the terms; policies vary).

## 2. Formulas and Rules

$$\text{Discount} = \text{Invoice amount} \times \text{Discount rate}$$

$$\text{Cash paid} = \text{Invoice} \times (1 - \text{rate})$$

$$\text{Annualized cost of skipping} = \frac{d}{1-d} \times \frac{365}{N - D}$$

Where $d$ = discount rate, $N$ = full due days, $D$ = discount days.

Gross method, perpetual:

| Event | Debit | Credit |
|---|---|---|
| Purchase on account | Inventory | Accounts Payable |
| Pay within discount period | Accounts Payable | Cash, and Inventory (discount) |
| Pay after discount period | Accounts Payable | Cash |

## 3. Sample Problem

On June 1, Delta Cycles buys bicycles for $10,000 on account with terms 2/10, n/30. Record the purchase and the payment on June 8 (inside the discount period). Then compute the annualized cost of not taking the discount and the amount paid if Delta pays on June 25 instead.

## 4. Solution

June 1 purchase:

| Account | Debit | Credit |
|---|---|---|
| Inventory | 10,000 | |
| Accounts Payable | | 10,000 |

Discount = 10,000 x 2% = **$200**. Cash paid = 10,000 - 200 = **$9,800**.

June 8 payment:

| Account | Debit | Credit |
|---|---|---|
| Accounts Payable | 10,000 | |
| Cash | | 9,800 |
| Inventory | | 200 |

Inventory ends at 10,000 - 200 = $9,800, the true cost.

Annualized cost of skipping:
$\frac{0.02}{0.98} \times \frac{365}{30-10} = 0.020408 \times 18.25 = 0.3724$, about **37.2%**.

If Delta pays on June 25 (day 24, after day 10), no discount: it pays **$10,000**:

| Account | Debit | Credit |
|---|---|---|
| Accounts Payable | 10,000 | |
| Cash | | 10,000 |

```mermaid
timeline
title Terms 2/10 n/30
Day 0 : Invoice date
Day 10 : Last day for 2 percent discount
Day 30 : Full amount due
```

## 5. Pitfalls

- **Counting the days from the delivery date** when the invoice date rules. Fix: read the terms (some use end of month, EOM).
- **Recording the discount as revenue.** Fix: it reduces inventory cost under perpetual; under periodic it is a contra-purchases account.
- **Debiting Accounts Payable for the net 9,800 only.** Fix: the payable was 10,000, so clear all of it.
- **Ignoring the implied interest rate.** Fix: compare 37% to your borrowing cost.

## 6. Recall

Q: What does 2/10, n/30 mean?
A: A 2% discount if paid within 10 days; otherwise the full amount is due within 30 days.

Q: How does the buyer record a purchase discount under perpetual gross method?
A: Credit Inventory (reduce cost) when payment is made inside the discount period.

Q: Is it wise to skip a 2/10 n/30 discount?
A: Rarely; it implies an annual financing cost around 37%.

Q: What is the cash paid on a $10,000 invoice with a 2% discount?
A: $9,800.

@@ 3 | TOPIC | Purchase Discounts with Returns | How returns before payment change the discount base | MUST
## 1. Concept Explained

Suppose you order ten pizzas for a party, two arrive burnt, and you send them back. You would never pay for the burnt ones, and you would not expect a discount calculated on them either. A purchase return works the same way: goods sent back reduce what you owe, and the early-payment discount applies only to what you actually keep.

A **purchase return** (goods returned) or **purchase allowance** (price cut for damaged goods kept) reduces both Accounts Payable and Inventory at the original cost. Timing is key. If the return happens **before** payment, the discount is computed on the **net** amount: invoice minus returns. If the buyer returns goods after paying, the supplier refunds the cash actually paid for them (net of the discount).

The discount period normally still runs from the original invoice date; returning goods does not restart the clock.

Careful steps: record the return first, find the remaining balance, take the discount on that balance, and pay the rest. In ERP terms this is a debit note against the vendor bill followed by a payment with early-payment discount.

## 2. Formulas and Rules

$$\text{Net amount owed} = \text{Invoice} - \text{Returns and allowances}$$

$$\text{Discount} = (\text{Invoice} - \text{Returns}) \times d$$

$$\text{Cash paid} = (\text{Invoice} - \text{Returns}) \times (1 - d)$$

| Event | Debit | Credit |
|---|---|---|
| Purchase | Inventory | Accounts Payable |
| Return before payment | Accounts Payable | Inventory |
| Pay within discount period | Accounts Payable | Cash and Inventory (discount) |

Under the periodic system, use Purchase Returns and Allowances and Purchase Discounts as contra accounts of Purchases.

## 3. Sample Problem

Alpine Outfitters buys $10,000 of tents on May 3 with terms 2/10, n/30. On May 6 it returns $2,000 of defective tents. On May 10 it pays the remaining balance in full. Record the three entries and compute the cash paid.

## 4. Solution

May 3 purchase:

| Account | Debit | Credit |
|---|---|---|
| Inventory | 10,000 | |
| Accounts Payable | | 10,000 |

May 6 return:

| Account | Debit | Credit |
|---|---|---|
| Accounts Payable | 2,000 | |
| Inventory | | 2,000 |

Balance owed = 10,000 - 2,000 = $8,000.

May 10 payment (within 10 days of May 3): discount = 8,000 x 2% = **$160**. Cash = 8,000 - 160 = **$7,840**.

| Account | Debit | Credit |
|---|---|---|
| Accounts Payable | 8,000 | |
| Cash | | 7,840 |
| Inventory | | 160 |

Final inventory cost of the tents kept = 10,000 - 2,000 - 160 = **$7,840**, the same as the cash paid. A wrong approach would take 2% of 10,000 = $200, over-claiming $40.

```mermaid
flowchart LR
A["Invoice 10,000"] --> B["Return 2,000"]
B --> C["Net 8,000"]
C --> D["2 percent discount 160"]
D --> E["Cash 7,840"]
```

## 5. Pitfalls

- **Computing the discount on the full invoice.** Fix: deduct returns first.
- **Recording the return as a purchase discount.** Fix: use the return/allowance route.
- **Missing the discount deadline because of the return.** Fix: the window still starts at the invoice date.
- **Forgetting to credit Inventory for the discount.** Fix: three-line payment entry.

## 6. Recall

Q: On what amount is a purchase discount computed when goods were returned before payment?
A: The invoice amount minus the returns.

Q: What entry records a purchase return before payment?
A: Debit Accounts Payable, credit Inventory.

Q: Does a return extend the discount period?
A: No, it still runs from the invoice date.

Q: Cash paid for a $10,000 invoice with $2,000 returned and 2% discount?
A: $7,840.

@@ 3 | TOPIC | Sales Discounts | The seller's view of early-payment discounts and contra revenue | MUST
## 1. Concept Explained

A coffee shop gives a small "pay now" discount to a corporate customer that usually pays after 60 days. The shop gives up a little revenue but gets cash sooner and avoids chasing invoices. Every purchase discount for a buyer is a **sales discount** for the seller: same event, mirror-image view.

Under the **gross method**, the seller records the sale at the full invoice price. If the customer pays within the discount period, the difference is recorded in **Sales Discounts**, a **contra-revenue account** (it has a debit balance and reduces sales). Net sales = sales - returns - discounts.

Under the perpetual system, two entries accompany each sale: revenue/receivable at selling price, and COGS/inventory at cost. The discount affects only the revenue side; cost is not touched.

Why contra revenue instead of an expense? Because the discount is a price reduction, not a cost of running the business. Keeping it separate still lets managers see how much is being given away.

The customer's 2/10 n/30 terms are the same as in the previous topics. Always check whether the discount is taken before recording cash.

## 2. Formulas and Rules

$$\text{Sales discount} = \text{Invoice} \times d$$

$$\text{Net sales} = \text{Sales} - \text{Sales returns and allowances} - \text{Sales discounts}$$

| Event | Debit | Credit |
|---|---|---|
| Sale on account | Accounts Receivable | Sales Revenue |
| Cost of sale (perpetual) | Cost of Goods Sold | Inventory |
| Payment within period | Cash and Sales Discounts | Accounts Receivable |
| Payment after period | Cash | Accounts Receivable |

## 3. Sample Problem

On April 2, Greenfield Wholesale sells goods for $8,000 on account to a retailer with terms 2/10, n/30. The goods cost Greenfield $4,800. The customer pays on April 10. Record all entries on Greenfield's books and compute the gross profit on the sale. What if the customer paid on April 28 instead?

## 4. Solution

April 2 sale:

| Account | Debit | Credit |
|---|---|---|
| Accounts Receivable | 8,000 | |
| Sales Revenue | | 8,000 |

| Account | Debit | Credit |
|---|---|---|
| Cost of Goods Sold | 4,800 | |
| Inventory | | 4,800 |

April 10 payment: discount = 8,000 x 2% = **$160**; cash = **$7,840**.

| Account | Debit | Credit |
|---|---|---|
| Cash | 7,840 | |
| Sales Discounts | 160 | |
| Accounts Receivable | | 8,000 |

Net sales = 8,000 - 160 = 7,840. Gross profit = 7,840 - 4,800 = **$3,040**.

If the customer pays on April 28 (after the discount period), cash received is the full $8,000:

| Account | Debit | Credit |
|---|---|---|
| Cash | 8,000 | |
| Accounts Receivable | | 8,000 |

Gross profit would then be 8,000 - 4,800 = $3,200. The discount costs Greenfield $160 but brings cash 18 days earlier.

## 5. Pitfalls

- **Debiting an expense account** for the discount. Fix: use the contra-revenue Sales Discounts.
- **Reducing Accounts Receivable by only the cash received.** Fix: credit the full 8,000 or an unpaid 160 remains.
- **Reducing COGS because of the discount.** Fix: the cost of goods does not change.
- **Recording the discount at sale date.** Fix: under gross method, only when the customer actually takes it.

## 6. Recall

Q: What type of account is Sales Discounts?
A: A contra-revenue account with a normal debit balance.

Q: What is the entry when a customer pays within the discount period?
A: Debit Cash and Sales Discounts, credit Accounts Receivable for the full invoice.

Q: Does a sales discount change cost of goods sold?
A: No, only the revenue side.

Q: Net sales formula?
A: Sales minus returns and allowances minus sales discounts.

@@ 3 | TOPIC | Sales Discounts with Returns | Seller's entries when goods come back before the customer pays | MUST
## 1. Concept Explained

A customer buys ten lamps from your shop, finds two cracked, and returns them. You refund their value and put the lamps back on the shelf if they are fine, or in the damaged bin if they are not. Any "pay early" discount then applies only to the eight lamps they keep.

For the seller, a **sales return** needs two entries under perpetual inventory. First, reverse the revenue: debit **Sales Returns and Allowances** (contra revenue), credit Accounts Receivable. Second, if the goods are resellable, put them back: debit Inventory, credit Cost of Goods Sold at the original cost. If goods are unusable, the inventory is recorded at their salvage value, and the rest stays in cost of goods sold.

Then the discount: compute it on invoice minus returns, exactly mirroring the buyer's side. Because both sides must agree, check the customer's debit note against your credit note.

Contra-revenue accounts keep the data visible: a rising sales-returns ratio is an early warning of quality problems, which would be hidden if you just reduced Sales directly.

## 2. Formulas and Rules

$$\text{Discount} = (\text{Invoice} - \text{Returns}) \times d$$

$$\text{Cash received} = (\text{Invoice} - \text{Returns}) \times (1 - d)$$

| Event | Debit | Credit |
|---|---|---|
| Sale | Accounts Receivable | Sales Revenue |
| Cost of sale | Cost of Goods Sold | Inventory |
| Return (revenue side) | Sales Returns and Allowances | Accounts Receivable |
| Return (cost side, goods resellable) | Inventory | Cost of Goods Sold |
| Payment within period | Cash and Sales Discounts | Accounts Receivable |

## 3. Sample Problem

Greenfield Wholesale sells $8,000 of goods on account (cost $4,800) with terms 2/10, n/30. Three days later the customer returns goods priced at $1,500 (cost $900), which are in good condition. The customer then pays the remaining balance within the discount period. Record all entries and compute net sales and gross profit.

## 4. Solution

Sale:

| Account | Debit | Credit |
|---|---|---|
| Accounts Receivable | 8,000 | |
| Sales Revenue | | 8,000 |
| Cost of Goods Sold | 4,800 | |
| Inventory | | 4,800 |

Return:

| Account | Debit | Credit |
|---|---|---|
| Sales Returns and Allowances | 1,500 | |
| Accounts Receivable | | 1,500 |
| Inventory | 900 | |
| Cost of Goods Sold | | 900 |

Balance receivable = 8,000 - 1,500 = $6,500. Discount = 6,500 x 2% = **$130**. Cash = 6,500 - 130 = **$6,370**.

Payment:

| Account | Debit | Credit |
|---|---|---|
| Cash | 6,370 | |
| Sales Discounts | 130 | |
| Accounts Receivable | | 6,500 |

Net sales = 8,000 - 1,500 - 130 = **$6,370**. COGS = 4,800 - 900 = $3,900. Gross profit = 6,370 - 3,900 = **$2,470**.

Check: customer keeps goods that cost $3,900 and pays $6,370, so the profit is $2,470.

## 5. Pitfalls

- **Forgetting the cost-side entry.** Fix: put resellable goods back into Inventory and out of COGS.
- **Discounting the full $8,000.** Fix: return amount comes off first.
- **Returning damaged goods at full cost.** Fix: value at net realizable value, the rest is a loss.
- **Debiting Sales instead of Sales Returns and Allowances.** Fix: keep contra accounts for visibility.

## 6. Recall

Q: Which two entries record a sales return under perpetual inventory?
A: Debit Sales Returns and Allowances, credit AR; and debit Inventory, credit COGS at cost.

Q: What is the discount base when goods were returned?
A: Invoice minus returns.

Q: Cash from an $8,000 invoice with $1,500 returned and a 2% discount?
A: $6,370.

Q: Why use Sales Returns and Allowances rather than debiting Sales?
A: To keep return levels visible as a quality signal.

@@ 3 | TOPIC | Income Statement for a Merchandiser - Full Example (Part 1 of 3) | A multi-step income statement with COGS schedule, gross profit and operating income | MUST
## 1. Concept Explained

A restaurant menu is organised in courses: starters, mains, dessert. A **multi-step income statement** is organised in steps too, each giving a profit measure: gross profit (after COGS), operating income (after operating expenses), and net income (after other items and taxes). A service firm may skip the first step; a merchandiser cannot, because COGS is its biggest cost.

Layout:
1. **Net sales** = sales less returns and discounts.
2. **COGS** (from a supporting schedule under the periodic system).
3. **Gross profit**.
4. **Operating expenses**, split into selling and administrative.
5. **Operating income**.
6. **Other income and expenses** (interest, gains), then **income tax**, then **net income**.

Our running example is **Harbor Goods**, which uses the periodic system. Parts 2 and 3 use its net income to build the statement of retained earnings and the balance sheet, so every statement ties to the others.

## 2. Formulas and Rules

$$\text{Net sales} = \text{Sales} - \text{Returns} - \text{Discounts}$$

$$\text{Cost of goods purchased} = \text{Purchases} - \text{Returns} - \text{Discounts} + \text{Freight-in}$$

$$\text{COGS} = \text{Beginning inventory} + \text{Cost of goods purchased} - \text{Ending inventory}$$

$$\text{Operating income} = \text{Gross profit} - \text{Operating expenses}$$

$$\text{Net income} = \text{Operating income} + \text{Other income} - \text{Other expenses} - \text{Taxes}$$

```mermaid
flowchart TD
A["Net sales"] --> B["minus COGS"]
B --> C["Gross profit"]
C --> D["minus operating expenses"]
D --> E["Operating income"]
E --> F["plus other income, minus other expenses and tax"]
F --> G["Net income"]
```

## 3. Sample Problem

Harbor Goods, year ended December 31. Sales $250,000; sales returns $6,000; sales discounts $4,000. Beginning inventory $30,000; purchases $150,000; purchase returns $5,000; purchase discounts $3,000; freight-in $4,000; ending inventory $36,000. Selling expenses: delivery $4,000, advertising $6,000. Administrative expenses: salaries $40,000, rent $12,000, utilities $3,000, depreciation $5,000. Interest expense $2,000; interest revenue $500. Income tax rate 20%. Prepare the multi-step income statement.

## 4. Solution

Net sales = 250,000 - 6,000 - 4,000 = **240,000**.

COGS schedule:

| Line | Amount |
|---|---|
| Beginning inventory | 30,000 |
| Purchases | 150,000 |
| Less: returns | (5,000) |
| Less: discounts | (3,000) |
| Net purchases | 142,000 |
| Add: freight-in | 4,000 |
| Cost of goods purchased | 146,000 |
| Goods available for sale | 176,000 |
| Less: ending inventory | (36,000) |
| **COGS** | **140,000** |

Income statement:

| Line | Amount |
|---|---|
| Net sales | 240,000 |
| COGS | (140,000) |
| **Gross profit** | **100,000** |
| Selling expenses (4,000 + 6,000) | (10,000) |
| Administrative expenses (40,000 + 12,000 + 3,000 + 5,000) | (60,000) |
| **Operating income** | **30,000** |
| Interest revenue | 500 |
| Interest expense | (2,000) |
| Income before tax | 28,500 |
| Income tax (20%) | (5,700) |
| **Net income** | **22,800** |

Gross margin = 100,000 / 240,000 = 41.7%.

## 5. Pitfalls

- **Using gross sales as the top line.** Fix: net sales, after returns and discounts.
- **Adding freight-out to COGS.** Fix: freight-out is a selling expense.
- **Mixing up purchases with cost of goods purchased.** Fix: build the schedule line by line.
- **Counting interest in operating expenses.** Fix: interest is below operating income.

## 6. Recall

Q: What are the three profit levels of a multi-step income statement?
A: Gross profit, operating income, and net income.

Q: How is COGS computed under the periodic system?
A: Beginning inventory plus cost of goods purchased minus ending inventory.

Q: Where does interest expense appear?
A: In other income and expenses, after operating income.

Q: How is net sales calculated?
A: Sales minus returns and allowances minus sales discounts.

@@ 3 | TOPIC | Statement of Retained Earnings for a Merchandiser (Part 2 of 3) | Rolling retained earnings forward using net income and dividends | MUST
## 1. Concept Explained

Retained earnings is a company's savings account of past profits. Each year the profit is added, and whatever the owners take out as dividends is subtracted. The **statement of retained earnings** simply shows how that savings balance moved from the start of the year to the end.

For a merchandiser nothing about the method changes; the only new link is that net income comes from the merchandiser income statement, which already contains COGS and discounts. That is why this statement is prepared **second**: it needs net income from Part 1, and its ending number feeds the balance sheet in Part 3.

Retained earnings are not a pile of cash. They are a claim by owners on assets in general, which the business may already have spent on inventory or equipment. A company with big retained earnings can still have little cash.

Items affecting it: net income (increase), net loss (decrease), dividends declared (decrease), and prior-period error corrections (rare). Note that dividends are not an expense and never appear on the income statement.

## 2. Formulas and Rules

$$\text{Ending RE} = \text{Beginning RE} + \text{Net income} - \text{Dividends}$$

| Line | Sign |
|---|---|
| Beginning retained earnings | start |
| Net income | + |
| Net loss | - |
| Dividends declared | - |
| Ending retained earnings | = |

Closing entries produce the same result in the ledger:

| Account | Debit | Credit |
|---|---|---|
| Income Summary | 22,800 | |
| Retained Earnings | | 22,800 |

(for a profit; reverse for a loss), and Dividends is closed to Retained Earnings.

## 3. Sample Problem

Harbor Goods had retained earnings of $60,000 on January 1. From Part 1, net income for the year was $22,800. The board declared dividends of $8,000. Prepare the statement of retained earnings and the closing entries for net income and dividends.

## 4. Solution

Harbor Goods, Statement of Retained Earnings, year ended December 31:

| Line | Amount |
|---|---|
| Retained earnings, January 1 | 60,000 |
| Add: net income | 22,800 |
| | 82,800 |
| Less: dividends | (8,000) |
| **Retained earnings, December 31** | **74,800** |

Check: 60,000 + 22,800 - 8,000 = 74,800.

Closing entries:

| Account | Debit | Credit |
|---|---|---|
| Income Summary | 22,800 | |
| Retained Earnings | | 22,800 |

| Account | Debit | Credit |
|---|---|---|
| Retained Earnings | 8,000 | |
| Dividends | | 8,000 |

(First, revenue and expense accounts, including Sales, COGS, and Sales Discounts, are closed into Income Summary, leaving a $22,800 credit balance.)

The ending $74,800 carries into the equity section of the balance sheet.

## 5. Pitfalls

- **Subtracting dividends from net income** on the income statement. Fix: dividends belong only here.
- **Using the wrong beginning balance.** Fix: take it from last year's ending balance sheet.
- **Treating retained earnings as cash.** Fix: look at the cash line separately.
- **Reversing the sign of a net loss.** Fix: a loss reduces retained earnings.

## 6. Recall

Q: What is the formula for ending retained earnings?
A: Beginning retained earnings plus net income minus dividends.

Q: Are dividends an expense?
A: No; they distribute profit and reduce retained earnings directly.

Q: Why is this statement prepared before the balance sheet?
A: Its ending balance is the retained earnings figure on the balance sheet.

Q: Does large retained earnings mean large cash?
A: No; profits may be invested in inventory, equipment and other assets.

@@ 3 | TOPIC | Balance Sheet for a Merchandiser (Part 3 of 3) | A classified balance sheet with inventory, net receivables and the final equation check | MUST
## 1. Concept Explained

A balance sheet is a photograph of the company on one day, showing what it owns, what it owes and what is left for the owners. For a merchandiser, the photograph includes a new, large item: **inventory**. It sits in current assets, valued at cost (or lower if market value has dropped, under lower of cost and net realizable value rules; verify current version).

A **classified balance sheet** groups items: current assets (cash, receivables, inventory, prepaids, ordered by liquidity), property, plant and equipment (net of accumulated depreciation), current liabilities (due within a year), long-term liabilities, and equity.

Receivables are shown net: AR less the allowance for doubtful accounts. Equity combines contributed capital and retained earnings, where the ending retained earnings come from Part 2. The whole point: **Assets = Liabilities + Equity** must hold, and it ties everything in Parts 1 and 2 to the final statement.

## 2. Formulas and Rules

$$\text{Assets} = \text{Liabilities} + \text{Equity}$$

$$\text{Working capital} = \text{Current assets} - \text{Current liabilities}$$

$$\text{Current ratio} = \frac{\text{Current assets}}{\text{Current liabilities}}$$

| Section | Typical items |
|---|---|
| Current assets | Cash, net AR, inventory, prepaid expenses |
| PP&E | Land, building, equipment less accumulated depreciation |
| Current liabilities | Accounts payable, salaries payable, income tax payable, current part of debt |
| Long-term liabilities | Notes payable, bonds |
| Equity | Common stock, retained earnings |

## 3. Sample Problem

Harbor Goods, December 31: cash $30,500; accounts receivable $40,000; allowance for doubtful accounts $2,000; inventory $36,000; prepaid insurance $3,000; equipment $120,000; accumulated depreciation $25,000; accounts payable $28,000; salaries payable $4,000; income tax payable $5,700; long-term notes payable $40,000; common stock $50,000; retained earnings (from Part 2). Prepare the classified balance sheet and compute working capital and the current ratio.

## 4. Solution

Retained earnings = **74,800** (from Part 2).

| Assets | Amount |
|---|---|
| Cash | 30,500 |
| Accounts receivable, net (40,000 - 2,000) | 38,000 |
| Inventory | 36,000 |
| Prepaid insurance | 3,000 |
| **Total current assets** | **107,500** |
| Equipment, net (120,000 - 25,000) | 95,000 |
| **Total assets** | **202,500** |

| Liabilities and equity | Amount |
|---|---|
| Accounts payable | 28,000 |
| Salaries payable | 4,000 |
| Income tax payable | 5,700 |
| **Total current liabilities** | **37,700** |
| Notes payable (long-term) | 40,000 |
| **Total liabilities** | **77,700** |
| Common stock | 50,000 |
| Retained earnings | 74,800 |
| **Total equity** | **124,800** |
| **Total liabilities and equity** | **202,500** |

Balanced: 202,500 = 77,700 + 124,800.

Working capital = 107,500 - 37,700 = **$69,800**. Current ratio = 107,500 / 37,700 = **2.85**, a comfortable liquidity level.

```mermaid
pie title Harbor Goods assets
"Cash" : 30500
"Net receivables" : 38000
"Inventory" : 36000
"Prepaid" : 3000
"Equipment net" : 95000
```

## 5. Pitfalls

- **Showing AR gross only.** Fix: net of allowance.
- **Listing equipment without accumulated depreciation.** Fix: show the net book value.
- **Mismatch in totals.** Fix: re-check the retained earnings figure from Part 2.
- **Putting the tax payable in equity.** Fix: it is a liability.

## 6. Recall

Q: Where is inventory classified on the balance sheet?
A: In current assets, usually after receivables.

Q: What must hold for every balance sheet?
A: Assets equal liabilities plus equity.

Q: How do you compute the current ratio?
A: Current assets divided by current liabilities.

Q: Where does ending retained earnings come from?
A: The statement of retained earnings.

@@ 3 | TOPIC | Inventory Costing Methods Explained - FIFO, LIFO, Weighted Average | Why cost flow assumptions are needed and how the three methods compare | MUST
## 1. Concept Explained

Imagine a gas tank filled in three trips at three different prices. When you drive 100 km, which fuel did you "use"? You cannot tell, and you do not need to; but your books need one answer. Inventory costing methods are agreed rules for deciding which cost goes to the units sold (COGS) and which stays on the shelf (ending inventory) when purchase prices change.

The physical flow does not have to match the cost flow. The three main assumptions:
- **FIFO (first-in, first-out)**: the oldest costs are sold first. Ending inventory holds the newest costs.
- **LIFO (last-in, first-out)**: the newest costs are sold first. Ending inventory holds the oldest costs.
- **Weighted average**: every unit is valued at the average cost of goods available.

When prices rise: FIFO gives lower COGS, higher profit and higher inventory; LIFO gives higher COGS, lower profit (and lower tax) and lower inventory. Weighted average sits between them.

**US GAAP vs IFRS:** LIFO is permitted under US GAAP (and accepted by the US tax code if also used in books) but prohibited under IFRS (IAS 2; verify current version). A company must apply the same method consistently.

## 2. Formulas and Rules

$$\text{Goods available for sale (cost)} = \text{Beginning inventory} + \text{Purchases}$$

$$\text{COGS} + \text{Ending inventory} = \text{Cost of goods available}$$

$$\text{Weighted average cost per unit} = \frac{\text{Cost of goods available}}{\text{Units available}}$$

| Prices rising | FIFO | LIFO | Weighted avg |
|---|---|---|---|
| COGS | Lowest | Highest | Middle |
| Net income | Highest | Lowest | Middle |
| Ending inventory | Highest | Lowest | Middle |
| Income tax | Highest | Lowest | Middle |

```mermaid
flowchart LR
A["Goods available"] --> B{"Method"}
B --> C["FIFO: oldest to COGS"]
B --> D["LIFO: newest to COGS"]
B --> E["Average: blended cost to both"]
```

## 3. Sample Problem

Nova Gadgets (periodic system) starts the month with 100 units at $10. It buys 200 units at $12 and later 200 units at $14. It sells 300 units. Compute COGS and ending inventory under FIFO, LIFO and weighted average. Which method gives the highest gross profit if sales are $6,000?

## 4. Solution

Units available = 500; cost available = 100x10 + 200x12 + 200x14 = 1,000 + 2,400 + 2,800 = **$6,200**. Ending units = 200.

FIFO: sold 100@10 + 200@12 = 1,000 + 2,400 = **3,400**; ending = 200@14 = **2,800**.

LIFO (periodic): sold 200@14 + 100@12 = 2,800 + 1,200 = **4,000**; ending = 100@10 + 100@12 = 1,000 + 1,200 = **2,200**.

Weighted average: 6,200 / 500 = $12.40 per unit. COGS = 300 x 12.40 = **3,720**; ending = 200 x 12.40 = **2,480**.

| Method | COGS | Ending inventory | Gross profit |
|---|---|---|---|
| FIFO | 3,400 | 2,800 | 2,600 |
| LIFO | 4,000 | 2,200 | 2,000 |
| Weighted average | 3,720 | 2,480 | 2,280 |

Each row satisfies COGS + ending = 6,200. FIFO gives the highest gross profit ($2,600) because prices rose.

## 5. Pitfalls

- **Assuming physical flow decides the method.** Fix: it is an accounting choice, not a shelf-order fact.
- **Using LIFO under IFRS.** Fix: IFRS forbids it.
- **Forgetting the rule reverses when prices fall.** Fix: with falling prices FIFO shows lower profit.
- **Averaging the unit prices simply** (10+12+14)/3. Fix: weight by units.

## 6. Recall

Q: What does FIFO assume?
A: The oldest inventory costs are sold first, leaving the newest costs in ending inventory.

Q: Which method is banned under IFRS?
A: LIFO.

Q: With rising prices, which method gives the highest profit?
A: FIFO.

Q: How is weighted average cost computed?
A: Total cost of goods available divided by total units available.

@@ 3 | TOPIC | FIFO Method Example | Applying first-in first-out to compute COGS and ending inventory | MUST
## 1. Concept Explained

Think of a supermarket dairy shelf: the oldest cartons are pushed to the front so they sell first. FIFO (first-in, first-out) copies that idea in the books. When units are sold, the **oldest** purchase layers are assigned to cost of goods sold, and the **newest** layers remain in inventory.

Because the remaining inventory contains recent prices, the balance sheet shows an inventory figure close to current replacement cost. The income statement, however, matches old costs against current sales prices, so in a period of rising prices profit looks higher.

FIFO works the same in perpetual and periodic systems: the oldest layers are always consumed first, so the answer is identical. That makes it the easiest method to compute and audit, and it follows the physical flow of most perishable goods. It is allowed under both US GAAP and IFRS.

Method: list the layers in date order (beginning inventory, then each purchase), then use up layers from the top until the units sold are covered. Layers not used form ending inventory.

## 2. Formulas and Rules

$$\text{COGS} = \sum (\text{units from oldest layers} \times \text{layer cost})$$

$$\text{Ending inventory} = \text{Cost of goods available} - \text{COGS}$$

Steps:
1. Total units and total cost available.
2. Take sold units from the oldest layer, then the next, until enough.
3. What is left is ending inventory (the newest layers).
4. Check COGS + ending inventory = goods available.

Sale entry (perpetual): Debit Cost of Goods Sold, credit Inventory for the FIFO cost.

## 3. Sample Problem

Pine Tools (data used in the next two topics). Beginning inventory March 1: 50 units at $20. March 5: purchased 150 units at $22. March 18: purchased 100 units at $25. March 25: sold 220 units at $40 each. Using FIFO, compute COGS, ending inventory and gross profit, and record the sale (perpetual).

## 4. Solution

Units available = 50 + 150 + 100 = 300. Cost available = 1,000 + 3,300 + 2,500 = **$6,800**. Ending units = 300 - 220 = 80.

Layers used for the 220 units sold:

| Layer | Units | Cost | Amount |
|---|---|---|---|
| Beginning | 50 | 20 | 1,000 |
| March 5 | 150 | 22 | 3,300 |
| March 18 | 20 | 25 | 500 |
| **COGS** | **220** | | **4,800** |

Ending inventory = 80 units x $25 = **$2,000**. Check: 4,800 + 2,000 = 6,800.

Sales = 220 x 40 = $8,800. Gross profit = 8,800 - 4,800 = **$4,000**.

Entries for the March 25 sale:

| Account | Debit | Credit |
|---|---|---|
| Accounts Receivable (or Cash) | 8,800 | |
| Sales Revenue | | 8,800 |
| Cost of Goods Sold | 4,800 | |
| Inventory | | 4,800 |

## 5. Pitfalls

- **Taking the newest layer first.** Fix: FIFO consumes the oldest cost layer first.
- **Partial layers.** Fix: only 20 of the 100 units at $25 are sold; 80 remain.
- **Using average price for the leftover layer.** Fix: ending inventory keeps actual layer costs.
- **Forgetting to check COGS + ending inventory = available.** Fix: do it every time.

## 6. Recall

Q: Which costs go to COGS under FIFO?
A: The oldest costs.

Q: What does ending inventory contain under FIFO?
A: The most recent purchase costs.

Q: Does FIFO give different answers in perpetual versus periodic?
A: No; the result is the same.

Q: Pine Tools FIFO COGS for 220 units?
A: $4,800.

@@ 3 | TOPIC | LIFO Method Example | Applying last-in first-out (periodic) and its tax and reporting effects | MUST
## 1. Concept Explained

Picture a stack of plates in a cafeteria: the last plate put on top is the first taken. LIFO (last-in, first-out) assumes the **newest** purchase costs are the first to be sold. The oldest costs stay in ending inventory, sometimes for decades, forming "LIFO layers".

Why would a company choose LIFO? In inflationary times, LIFO matches the latest (highest) costs against current sales, which gives lower profit and therefore lower income tax. It also shows a more current COGS. The price is a balance sheet with out-of-date inventory values, and if inventory units shrink, old low-cost layers hit COGS (a "LIFO liquidation") and inflate profit.

**US GAAP vs IFRS:** US GAAP permits LIFO, and the US tax code requires that a company using LIFO for tax must also use it in its financial reports (the conformity rule). IFRS (IAS 2) prohibits LIFO (verify current version), so multinational groups often convert.

This topic uses the **periodic** system: layers are assigned after the period ends, using all purchases of the period. Perpetual LIFO assigns costs at each sale date and gives a different answer.

## 2. Formulas and Rules

$$\text{COGS} = \sum (\text{units from newest layers} \times \text{layer cost})$$

$$\text{Ending inventory} = \text{Cost of goods available} - \text{COGS}$$

Steps (periodic):
1. Total units and cost available for the whole period.
2. Assign sold units to the **newest** layers first, ending with the oldest needed.
3. Ending inventory = oldest layers remaining (beginning inventory first).
4. Check the sum equals goods available.

Same journal entry pattern as FIFO; only the amounts change.

## 3. Sample Problem

Pine Tools, March: beginning inventory 50 units at $20; March 5 purchase 150 at $22; March 18 purchase 100 at $25; March 25 sale of 220 units at $40. Using periodic LIFO, compute COGS, ending inventory and gross profit, and compare to FIFO.

## 4. Solution

Cost available = **$6,800** for 300 units; ending units = 80.

| Layer sold (newest first) | Units | Cost | Amount |
|---|---|---|---|
| March 18 | 100 | 25 | 2,500 |
| March 5 | 120 | 22 | 2,640 |
| **COGS** | **220** | | **5,140** |

Remaining layers (ending inventory):

| Layer | Units | Cost | Amount |
|---|---|---|---|
| Beginning | 50 | 20 | 1,000 |
| March 5 | 30 | 22 | 660 |
| **Ending inventory** | **80** | | **1,660** |

Check: 5,140 + 1,660 = 6,800.

Gross profit = 8,800 - 5,140 = **$3,660**.

| | FIFO | LIFO |
|---|---|---|
| COGS | 4,800 | 5,140 |
| Ending inventory | 2,000 | 1,660 |
| Gross profit | 4,000 | 3,660 |

LIFO profit is $340 lower, so at a 25% tax rate the tax would be $85 lower (340 x 0.25), assuming the method is also used for tax.

## 5. Pitfalls

- **Using LIFO under IFRS.** Fix: not permitted; convert for group reporting.
- **Assuming newest purchases are always entirely sold.** Fix: stop when sold units are covered (120 of 150 in the March 5 layer).
- **Mixing perpetual and periodic LIFO.** Fix: periodic uses all period purchases, even those after the sale date.
- **Ignoring LIFO liquidation effects.** Fix: watch for falling inventory units.

## 6. Recall

Q: Which costs go to COGS under LIFO?
A: The newest costs.

Q: Pine Tools LIFO COGS for 220 units?
A: $5,140.

Q: Why choose LIFO when prices rise?
A: It gives lower taxable profit by matching higher recent costs to sales.

Q: Is LIFO allowed under IFRS?
A: No, IAS 2 prohibits it (verify current version); US GAAP allows it.

@@ 3 | TOPIC | Weighted Average Method Example | Computing a single average cost per unit for COGS and ending inventory | MUST
## 1. Concept Explained

Imagine pouring three jugs of juice, bought at different prices, into one big tank. After mixing, you cannot say which juice is which, so every litre has the same blended cost. The **weighted average method** does this to inventory: it spreads the total cost of goods available evenly over all units available.

The word "weighted" matters. A purchase of 200 units counts twice as much as a purchase of 100 units. A simple average of prices would give the wrong answer.

The result sits between FIFO and LIFO. It smooths price swings, so profit and inventory move gently. It suits goods that are indistinguishable and mixed, like fuel, grain or bulk chemicals, and it is allowed under both US GAAP and IFRS.

In the **periodic** system, you compute one average for the whole period. In the **perpetual** system, a new average is computed after every purchase (the "moving average"). This topic uses the periodic version.

## 2. Formulas and Rules

$$\text{Average cost per unit} = \frac{\text{Beginning inventory cost} + \text{Purchases cost}}{\text{Units available}}$$

$$\text{COGS} = \text{Units sold} \times \text{Average cost}$$

$$\text{Ending inventory} = \text{Units on hand} \times \text{Average cost}$$

Check: COGS + ending inventory = cost available (use unrounded average to avoid a small rounding difference, or assign the last figure as the remainder).

## 3. Sample Problem

Pine Tools, March: beginning inventory 50 units at $20; March 5 purchase 150 at $22; March 18 purchase 100 at $25; March 25 sale of 220 units at $40. Using periodic weighted average, compute the average cost, COGS, ending inventory and gross profit. Compare with FIFO and LIFO.

## 4. Solution

Cost available = 1,000 + 3,300 + 2,500 = **$6,800**; units = 300.

Average cost = 6,800 / 300 = **$22.6667** per unit.

COGS = 220 x 22.6667 = **$4,986.67**.

Ending inventory = 6,800 - 4,986.67 = **$1,813.33** (check: 80 x 22.6667 = 1,813.33).

Gross profit = 8,800 - 4,986.67 = **$3,813.33**.

| Method | COGS | Ending inventory | Gross profit |
|---|---|---|---|
| FIFO | 4,800.00 | 2,000.00 | 4,000.00 |
| Weighted average | 4,986.67 | 1,813.33 | 3,813.33 |
| LIFO | 5,140.00 | 1,660.00 | 3,660.00 |

The average method falls between the other two, as expected when prices rise.

Entry for the sale (periodic version records COGS at period end; perpetual style shown):

| Account | Debit | Credit |
|---|---|---|
| Cost of Goods Sold | 4,986.67 | |
| Inventory | | 4,986.67 |

```mermaid
flowchart LR
A["Total cost 6,800"] --> C["Divide by 300 units"]
B["Units 300"] --> C
C --> D["22.67 per unit"]
D --> E["COGS 220 units"]
D --> F["Inventory 80 units"]
```

## 5. Pitfalls

- **Using a simple average of prices** (20+22+25)/3 = 22.33. Fix: weight by units.
- **Rounding the average early.** Fix: keep full precision, round the final amounts.
- **Mixing periodic and moving average.** Fix: periodic uses one average for the period.
- **Not checking the total.** Fix: COGS + ending inventory must equal $6,800.

## 6. Recall

Q: How is weighted average cost per unit computed?
A: Total cost of goods available divided by total units available.

Q: Pine Tools average cost per unit?
A: About $22.67 (6,800 / 300).

Q: Where does weighted average COGS sit relative to FIFO and LIFO when prices rise?
A: Between them.

Q: What is the perpetual version of weighted average called?
A: Moving average, recalculated after each purchase.
