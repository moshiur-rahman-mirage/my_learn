@@ 1 | MODULE | Phase 9 - Cash Flow Statement | Why profit and cash differ, and how to build the statement of cash flows with the direct and indirect methods | 
A company can report a profit and still run out of cash, because the income statement uses accrual accounting (revenue when earned, expense when incurred) while a business pays its bills with actual cash. The **statement of cash flows** explains exactly where cash came from and where it went during the period, in three groups: operating, investing and financing activities.

FA47 introduces the statement and its structure. FA48 and FA49 build only the **operating** section of one company two ways: the **direct method** (list actual cash receipts and payments) and the **indirect method** (start from net income and adjust). Both give the same total. FA50 adds the investing and financing sections and completes the statement, proving that the net change in cash equals ending cash minus beginning cash.

The same company, Birchwood Supplies, Inc., is used in FA48 to FA50, so you can see one set of numbers produce one answer by different routes.

```mermaid
flowchart LR
  A["Beginning cash"] --> B["+ Operating activities"]
  B --> C["+ Investing activities"]
  C --> D["+ Financing activities"]
  D --> E["Ending cash"]
```

@@ 3 | TOPIC | What Is a Cash Flow Statement? | Operating, investing and financing activities and the two presentation methods | MUST
## 1. Concept Explained

Think of your own bank app. Your salary slip may say you "earned" 3,000 this month, but the app shows what really moved: cash in, cash out. The **statement of cash flows** is the company's bank-app view of the year. It reconciles the cash balance at the start of the period with the cash balance at the end.

Cash flows are sorted into three groups. **Operating activities** are the day-to-day activities that produce profit: receipts from customers, payments to suppliers and employees, interest and taxes paid. **Investing activities** are buying and selling long-term assets and investments in other companies. **Financing activities** are raising and repaying money from lenders and owners: borrowing, repaying loans, issuing shares, paying dividends.

Cash here includes cash equivalents, highly liquid short-term investments (for example, treasury bills maturing within about three months). Non-cash events such as buying equipment with a loan are not on the statement itself and are disclosed separately. US GAAP classifies interest paid and received, and taxes, in operating; IFRS gives more choice for interest and dividends (verify current version of ASC 230 and IAS 7).

## 2. Formulas and Rules

$$\text{Net change in cash} = \text{CFO} + \text{CFI} + \text{CFF}$$

$$\text{Ending cash} = \text{Beginning cash} + \text{Net change in cash}$$

Where CFO is cash from operating, CFI cash from investing, CFF cash from financing activities.

| Activity | Typical inflows | Typical outflows |
|---|---|---|
| Operating | Customer receipts, interest received | Suppliers, wages, interest paid, taxes |
| Investing | Sale of equipment, sale of investments | Purchase of equipment, purchase of investments |
| Financing | Loans received, shares issued | Loan principal repaid, dividends paid, share buybacks |

Two presentation methods for the operating section:

| Method | Starts from | Result |
|---|---|---|
| Direct | Actual cash receipts and payments | Same CFO |
| Indirect | Net income, adjusted for non-cash items and working capital changes | Same CFO |

Dividends and loan principal are financing; interest on the loan is operating under US GAAP.

## 3. Sample Problem

Laurel Trading had cash of 30,000 at the start of the year. During the year: cash received from customers 120,000; cash paid to suppliers and employees 70,000; interest paid 4,000; equipment purchased for cash 40,000; investments in other companies' bonds sold for 15,000; bank loan received 50,000; dividends paid 10,000; new shares issued for 25,000; loan principal repaid 12,000.

Classify every item, compute each section total, and find ending cash.

## 4. Solution

| Item | Amount | Section |
|---|---|---|
| Received from customers | +120,000 | Operating |
| Paid to suppliers and employees | -70,000 | Operating |
| Interest paid | -4,000 | Operating |
| Equipment purchased | -40,000 | Investing |
| Sold bond investments | +15,000 | Investing |
| Bank loan received | +50,000 | Financing |
| Dividends paid | -10,000 | Financing |
| Shares issued | +25,000 | Financing |
| Loan principal repaid | -12,000 | Financing |

- CFO = 120,000 - 70,000 - 4,000 = **46,000**.
- CFI = -40,000 + 15,000 = **-25,000**.
- CFF = 50,000 - 10,000 + 25,000 - 12,000 = **53,000**.
- Net change = 46,000 - 25,000 + 53,000 = **74,000**.
- Ending cash = 30,000 + 74,000 = **104,000**.

Notice that the company's financing was strong, so ending cash rose even though investing was a cash drain. A healthy mature company usually shows positive CFO, negative CFI (growth spending) and often negative CFF (repaying lenders and owners).

## 5. Pitfalls

- **Putting dividends in operating.** Fix: dividends paid are financing.
- **Putting loan interest in financing under US GAAP.** Fix: interest paid is operating (IFRS allows a choice).
- **Treating the whole purchase of equipment as an expense.** Fix: it is an investing outflow.
- **Including non-cash items such as depreciation.** Fix: depreciation never appears as a cash flow, only in indirect reconciliation.
- **Mixing up the direction.** Fix: inflows are positive, outflows negative.

## 6. Recall

Q: What are the three sections of the cash flow statement?
A: Operating, investing and financing activities.

Q: Where do dividends paid appear?
A: In financing activities.

Q: What equation links the statement to the balance sheet?
A: Beginning cash + net change in cash (CFO + CFI + CFF) = ending cash.

Q: What is the difference between the direct and indirect methods?
A: They present operating cash flow differently, from actual receipts and payments versus from net income, but give the same total.

@@ 3 | TOPIC | Cash Flow Statement (Direct Method) - Operating Section Example | Converting each income statement line to cash received or paid | MUST
## 1. Concept Explained

Imagine you want to know how much you really spent on groceries this month, but you only have the supermarket's monthly invoice and your outstanding balance. If the invoice says 500 and your balance owed rose by 40, you paid cash of 460. The **direct method** does exactly this for every operating line: take the accrual figure from the income statement and adjust it by the change in the related balance sheet account.

The key idea is that accrual amounts and cash amounts differ only because of changes in receivables, payables, inventory and similar accounts. If customers owe you more at year end, you collected less cash than you sold. If you owe suppliers more, you paid less than you purchased.

The direct method is easy to understand, and regulators encourage it, but most companies publish the indirect method (see FA49) because it is easier to prepare from existing records. Both give the same result. The direct method also requires the indirect reconciliation as a supplement under US GAAP (verify current version).

## 2. Formulas and Rules

$$\text{Cash from customers} = \text{Sales} - \Delta\text{Accounts receivable}$$

$$\text{Purchases} = \text{COGS} + \Delta\text{Inventory}$$

$$\text{Cash paid to suppliers} = \text{Purchases} - \Delta\text{Accounts payable}$$

$$\text{Cash paid for expenses} = \text{Expense} + \Delta\text{Prepaid} - \Delta\text{Accrued payable}$$

Where delta means ending minus beginning balance. Increases in assets reduce cash; increases in liabilities increase cash.

| Income statement line | Related balance | Adjustment |
|---|---|---|
| Sales | Receivable up | Subtract the increase |
| COGS | Inventory up | Add the increase |
| Purchases | Payable up | Subtract the increase |
| Wages | Wages payable up | Subtract the increase |
| Depreciation, gains | None | Exclude (non-cash or investing) |

## 3. Sample Problem

Birchwood Supplies, Inc. reports for the year: sales 500,000; cost of goods sold 300,000; salaries expense 80,000; depreciation expense 20,000; other operating expenses 30,000 (all paid in cash); interest expense 10,000; income tax expense 20,000; gain on sale of equipment 5,000; net income 45,000.

Balance sheet changes: accounts receivable up 15,000; inventory up 10,000; accounts payable up 8,000; salaries payable down 3,000; interest payable up 1,000; income taxes payable up 4,000.

Prepare the operating section using the direct method.

## 4. Solution

- Cash from customers = 500,000 - 15,000 = **485,000**.
- Purchases = 300,000 + 10,000 = 310,000. Cash paid to suppliers = 310,000 - 8,000 = **302,000**.
- Cash paid for salaries = 80,000 + 3,000 (payable fell, so more cash left than expense) = **83,000**.
- Other operating expenses = **30,000**.
- Interest paid = 10,000 - 1,000 = **9,000**.
- Income taxes paid = 20,000 - 4,000 = **16,000**.
- Depreciation (non-cash) and the 5,000 gain (investing) are excluded.

| Operating activities (direct) | Amount |
|---|---|
| Cash received from customers | 485,000 |
| Cash paid to suppliers | (302,000) |
| Cash paid for salaries | (83,000) |
| Cash paid for other operating expenses | (30,000) |
| Cash paid for interest | (9,000) |
| Cash paid for income taxes | (16,000) |
| **Net cash from operating activities** | **45,000** |

Check: 485,000 - 302,000 - 83,000 - 30,000 - 9,000 - 16,000 = 45,000. FA49 reaches the same number from net income.

## 5. Pitfalls

- **Adding the receivable increase instead of subtracting.** Fix: rising receivables mean you collected less.
- **Forgetting to convert COGS to purchases.** Fix: add the inventory increase, then adjust for payables.
- **Including depreciation as a cash payment.** Fix: it is non-cash.
- **Including the gain on sale in operating.** Fix: gains belong to investing; the proceeds are not operating cash.
- **Wrong sign on liabilities that fell.** Fix: a payable decrease means extra cash paid.

## 6. Recall

Q: How do you compute cash received from customers?
A: Sales minus the increase in accounts receivable (or plus a decrease).

Q: How do you get cash paid to suppliers from COGS?
A: Add the increase in inventory to get purchases, then subtract the increase in accounts payable.

Q: Why is depreciation excluded in the direct method?
A: It is a non-cash expense, so there is no cash paid.

Q: Which method requires a reconciliation from net income as a supplement?
A: The direct method, under US GAAP.

@@ 3 | TOPIC | Cash Flow Statement (Indirect Method) - Operating Section Example | Starting from net income and adjusting for non-cash items and working capital | MUST
## 1. Concept Explained

Suppose your friend says "I made 45 profit this month", and you ask "Did you also receive 45 in cash?" To answer, you start from the profit and correct it: add back costs that did not use cash (like depreciation), remove gains that belong somewhere else, and adjust for money tied up in customers, stock, and suppliers. That is the **indirect method**: net income is converted into cash from operations by a list of adjustments.

Why does this work? Net income includes non-cash items and timing differences. Remove them and what remains is cash. The adjustments fall into three groups: (1) non-cash expenses such as depreciation are added back; (2) gains are subtracted and losses added back, since the cash from the sale goes to investing; (3) changes in operating current assets and liabilities are adjusted by simple rules.

Most companies use this method because it links the income statement to the balance sheet. It is also a useful sanity check on the direct method: both must equal.

## 2. Formulas and Rules

$$\text{CFO} = \text{Net income} + \text{Non-cash expenses} - \text{Gains} + \text{Losses} \pm \text{Working capital changes}$$

Working capital rules:

| Account | Increase during period | Decrease during period |
|---|---|---|
| Operating current asset (receivable, inventory, prepaid) | Subtract | Add |
| Operating current liability (payable, accrued, taxes payable) | Add | Subtract |

Memory trick: assets and cash move in opposite directions (more money tied up means less cash), liabilities and cash move together (more owed means you kept more cash).

| Adjustment | Sign |
|---|---|
| Depreciation expense | Add |
| Gain on sale | Subtract |
| Loss on sale | Add |

## 3. Sample Problem

Use Birchwood Supplies, Inc. from FA48: net income 45,000; depreciation 20,000; gain on sale of equipment 5,000; accounts receivable up 15,000; inventory up 10,000; accounts payable up 8,000; salaries payable down 3,000; interest payable up 1,000; income taxes payable up 4,000.

Prepare the operating section using the indirect method and confirm it matches the direct method.

## 4. Solution

| Operating activities (indirect) | Amount |
|---|---|
| Net income | 45,000 |
| Adjustments for non-cash items: | |
| Depreciation expense | 20,000 |
| Gain on sale of equipment | (5,000) |
| Changes in operating assets and liabilities: | |
| Increase in accounts receivable | (15,000) |
| Increase in inventory | (10,000) |
| Increase in accounts payable | 8,000 |
| Decrease in salaries payable | (3,000) |
| Increase in interest payable | 1,000 |
| Increase in income taxes payable | 4,000 |
| **Net cash from operating activities** | **45,000** |

Running total: 45,000 + 20,000 = 65,000; - 5,000 = 60,000; - 15,000 = 45,000; - 10,000 = 35,000; + 8,000 = 43,000; - 3,000 = 40,000; + 1,000 = 41,000; + 4,000 = **45,000**.

This equals the direct-method result of 45,000 from FA48. In this case, the coincidence that CFO equals net income arises because the adjustments cancel out; usually they differ.

## 5. Pitfalls

- **Adding gains.** Fix: subtract gains (the full proceeds are shown in investing).
- **Reversing the working capital signs.** Fix: asset up means subtract; liability up means add.
- **Adding back dividends or loans.** Fix: those are financing, not part of operating adjustments.
- **Using balances instead of changes.** Fix: adjust only by the change between year start and year end.
- **Thinking depreciation creates cash.** Fix: it only reverses a non-cash deduction.

## 6. Recall

Q: What is the starting point of the indirect method?
A: Net income.

Q: Why is depreciation added back?
A: It reduced net income but required no cash payment.

Q: What happens to an increase in accounts receivable in the indirect method?
A: It is subtracted, because sales were recorded but cash was not yet collected.

Q: What is done with a gain on sale of equipment?
A: Subtracted from net income, since the proceeds are an investing inflow.

@@ 3 | TOPIC | Investing and Financing Sections - Completing the Cash Flow Statement | Investing and financing flows, and the proof against the balance sheet | MUST
## 1. Concept Explained

After the operating section tells you how the business engine ran, the other two sections answer two simple questions: "What did we do with long-term assets?" (investing) and "How did we fund ourselves?" (financing). Think of a household: buying a house or selling a car is investing; taking a mortgage, repaying it or paying yourself a dividend from the family business is financing.

To find these figures you compare the balance sheet at the start and end of the year and use the income statement. Each long-term asset account, loan account and equity account is analysed so you can see the cash portion of the movement. For equipment, the gain or loss and the accumulated depreciation removed help you compute the sale price. For notes payable, new borrowing less repayments explains the change. For retained earnings, net income less the change in the account gives dividends.

The finished statement ends with a proof: beginning cash + net change = ending cash, which must agree with the balance sheet.

## 2. Formulas and Rules

$$\text{Proceeds from sale} = \text{Book value} + \text{Gain} \quad (\text{or } - \text{Loss})$$

$$\text{Dividends} = \text{Beginning RE} + \text{Net income} - \text{Ending RE}$$

$$\text{Equipment purchased} = \text{Ending cost} - \text{Beginning cost} + \text{Cost of equipment sold}$$

$$\text{Net change in cash} = \text{CFO} + \text{CFI} + \text{CFF}$$

| Account that changed | Section | Reasoning |
|---|---|---|
| Equipment, investments | Investing | Purchases and sale proceeds |
| Notes or bonds payable | Financing | Borrowing and repayment |
| Common or preferred stock | Financing | Issues and buybacks |
| Retained earnings | Financing (dividends) | Cash dividends paid |

```mermaid
flowchart TD
  A["Balance sheet changes"] --> B{"Which account?"}
  B -- "Long-term asset" --> C["Investing"]
  B -- "Debt or equity" --> D["Financing"]
  B -- "Current asset or liability" --> E["Operating"]
```

## 3. Sample Problem

Complete the cash flow statement for Birchwood Supplies, Inc. (indirect method, CFO = 45,000 from FA49). Additional facts: beginning cash 40,000. Equipment costing 30,000 with accumulated depreciation of 22,000 was sold at a gain of 5,000. New equipment of 50,000 was bought for cash. A bank note payable of 40,000 was borrowed and 15,000 repaid. Common stock of 20,000 was issued for cash. Retained earnings rose by 33,000 during the year (net income 45,000).

Prepare the investing and financing sections and prove ending cash.

## 4. Solution

**Investing.** Book value of equipment sold = 30,000 - 22,000 = 8,000. Proceeds = 8,000 + 5,000 gain = **13,000**. Purchase = **(50,000)**.

CFI = 13,000 - 50,000 = **-37,000**.

**Financing.** Dividends = 45,000 - 33,000 = **12,000**.

CFF = 40,000 - 15,000 + 20,000 - 12,000 = **+33,000**.

| Birchwood Supplies - Statement of cash flows | Amount |
|---|---|
| Net cash from operating activities | 45,000 |
| Proceeds from sale of equipment | 13,000 |
| Purchase of equipment | (50,000) |
| **Net cash used in investing activities** | **(37,000)** |
| Proceeds from note payable | 40,000 |
| Repayment of note payable | (15,000) |
| Issuance of common stock | 20,000 |
| Dividends paid | (12,000) |
| **Net cash from financing activities** | **33,000** |
| **Net increase in cash** | **41,000** |
| Cash at beginning of year | 40,000 |
| **Cash at end of year** | **81,000** |

Proof: 45,000 - 37,000 + 33,000 = 41,000, and 40,000 + 41,000 = 81,000, which must match the cash line on the balance sheet. If it does not, a balance sheet change has been missed.

## 5. Pitfalls

- **Reporting the gain instead of the proceeds.** Fix: investing shows the cash received (13,000), not the gain.
- **Netting borrowing against repayment.** Fix: show proceeds and repayments separately.
- **Forgetting dividends.** Fix: back them out from retained earnings.
- **Treating interest paid as financing.** Fix: US GAAP puts it in operating.
- **Not proving ending cash.** Fix: always reconcile to the balance sheet.

## 6. Recall

Q: How do you find the cash proceeds of an equipment sale?
A: Book value plus any gain, or minus any loss.

Q: How do you compute dividends paid from retained earnings?
A: Beginning RE + net income - ending RE.

Q: In which section does issuing new shares appear?
A: Financing.

Q: What proves the statement is complete?
A: Beginning cash plus net change in cash equals the ending cash on the balance sheet.
