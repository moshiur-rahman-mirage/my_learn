@@ 1 | MODULE | Phase 10 - Financial Analysis | Turning financial statements into insight with horizontal, vertical and ratio analysis | 
Financial statements are only useful if someone reads them. Financial analysis is the set of simple tools that turn rows of numbers into answers: Is the business growing? Is it profitable? Can it pay its bills? Is it too deep in debt?

FA51 introduces the three tools and who uses them. FA52 covers **horizontal analysis**, which compares the same line across years (change in dollars and percent). FA53 covers **vertical analysis**, which expresses each line as a percentage of a base such as sales or total assets, producing common-size statements. FA54 covers **ratio analysis**: liquidity, profitability and solvency ratios.

One company, Summit Outfitters, Inc., is used in all four topics, so you can analyse the same two years of data from three angles. Its two years of statements are given in full in FA52, and the balance sheet identity (assets = liabilities + equity) holds in both years.

```mermaid
flowchart LR
  A["Financial statements"] --> B["Horizontal: change over time"]
  A --> C["Vertical: proportion of a base"]
  A --> D["Ratios: relationships between items"]
  B --> E["Conclusions and decisions"]
  C --> E
  D --> E
```

@@ 3 | TOPIC | Introduction to Financial Analysis | Who analyses statements, the three main tools and their limits | MUST
## 1. Concept Explained

When you visit a doctor, a single number such as your weight tells little. The doctor compares it with last year (trend), with your height (proportion) and with normal ranges (benchmarks). Financial analysis does the same with statements: a profit of 96,000 means little until you compare it with last year, with sales, and with similar companies.

Different users ask different questions. **Investors** ask whether the company earns a good return. **Lenders** ask whether it can repay. **Managers** ask where to improve. **Suppliers** ask whether they will be paid. Three tools answer most questions.

- **Horizontal analysis** compares the same item across periods (growth).
- **Vertical analysis** shows each item as a percent of a base figure within one period (structure).
- **Ratio analysis** divides one number by another to measure liquidity, profitability, solvency and efficiency.

Good analysis always uses comparisons: with prior years, with competitors and with industry averages. Limits: statements use historical cost, accounting policies differ between companies (for example FIFO versus LIFO), and one year can be unusual. Numbers raise questions; they do not give final answers.

## 2. Formulas and Rules

$$\text{Percent change} = \frac{\text{Current year} - \text{Base year}}{\text{Base year}} \times 100\%$$

$$\text{Common-size percent} = \frac{\text{Item}}{\text{Base}} \times 100\%$$

$$\text{Ratio} = \frac{\text{Numerator}}{\text{Denominator}}$$

Base for common-size: **net sales** on the income statement and **total assets** on the balance sheet.

| Question | Tool | Example |
|---|---|---|
| How fast are we growing? | Horizontal | Sales up 15% |
| How is each dollar of sales used? | Vertical | COGS is 58.7% of sales |
| Can we pay short-term debts? | Ratio (liquidity) | Current ratio 2.75 |
| Do we earn enough? | Ratio (profitability) | Net margin 10.4% |
| Are we too indebted? | Ratio (solvency) | Debt ratio 48.6% |

```mermaid
flowchart TD
  A["Ask a business question"] --> B{"About what?"}
  B -- "Change over time" --> C["Horizontal"]
  B -- "Composition" --> D["Vertical"]
  B -- "Relationship" --> E["Ratios"]
```

## 3. Sample Problem

Summit Outfitters reports sales of 800,000 in Year 1 and 920,000 in Year 2, and net income of 77,000 and 96,000. A banker asks three questions: (1) How fast did sales and profit grow? (2) What share of sales became profit each year? (3) Match each question to horizontal, vertical or ratio analysis and say one limitation.

## 4. Solution

(1) Sales growth = (920,000 - 800,000) / 800,000 = 120,000 / 800,000 = **15.0%**. Profit growth = (96,000 - 77,000) / 77,000 = 19,000 / 77,000 = **24.7%**. Profit grew faster than sales, which is a good sign: costs did not rise as fast as revenue.

(2) Net profit margin Year 1 = 77,000 / 800,000 = **9.6%**; Year 2 = 96,000 / 920,000 = **10.4%**. Each dollar of sales now leaves about 0.8 cent more profit.

(3) Question 1 is **horizontal** (change over time). Question 2 is a **vertical** analysis when shown as a percent of sales, and also a profitability **ratio** (net margin). A limitation: two years are a short trend, and the answer would be stronger with industry benchmarks. Without them, we cannot tell whether a 10.4% margin is good for outfitters.

## 5. Pitfalls

- **Computing percent change on the new year.** Fix: divide by the base (earlier) year.
- **Judging a number without a benchmark.** Fix: compare with past years and similar companies.
- **Using different bases for common-size.** Fix: use sales for the income statement, total assets for the balance sheet.
- **Ignoring accounting differences.** Fix: check inventory and depreciation methods before comparing companies.
- **Treating one year as a trend.** Fix: use at least three to five years when possible.

## 6. Recall

Q: What are the three main tools of financial analysis?
A: Horizontal analysis, vertical analysis and ratio analysis.

Q: How is percent change calculated?
A: (Current year - base year) / base year x 100%.

Q: What is the base for a common-size income statement?
A: Net sales.

Q: Name one limitation of financial statement analysis.
A: Historical cost and differing accounting policies make comparisons imperfect.

@@ 3 | TOPIC | Horizontal Analysis Example | Dollar and percent changes between two years | MUST
## 1. Concept Explained

Imagine tracking a child's height on a doorframe. Each pencil mark shows the change since the last birthday, both in centimetres and as a percentage. **Horizontal analysis** puts pencil marks on financial statements: for every line, it shows the change from one period to the next, in money and in percent.

It works by choosing a **base year**, usually the earlier year, and calculating, line by line, the dollar change (current - base) and the percent change (dollar change / base). Reading across a row ("horizontally") shows how that single item moved. When there are several years, an **index** (base year = 100) shows the trend.

The value comes from comparing changes. If sales rise 15% but inventory rises 40%, stock may be piling up. If expenses grow faster than revenue, margins are shrinking. A change from a very small base can give a huge percent that means little, so always read the dollar change next to the percent.

## 2. Formulas and Rules

$$\text{Dollar change} = \text{Current year} - \text{Base year}$$

$$\text{Percent change} = \frac{\text{Dollar change}}{\text{Base year}} \times 100\%$$

$$\text{Index} = \frac{\text{Year amount}}{\text{Base year amount}} \times 100$$

Rules: the base is always the earlier year; if the base is zero or negative, percent change is not meaningful and is shown as "n/m".

| Sign | Meaning for revenue and profit | Meaning for expenses and liabilities |
|---|---|---|
| Positive change | Good news usually | Needs checking: more cost or more debt |
| Negative change | Concern | May be good (cost saving, debt repaid) |

Compare related lines: if COGS grows slower than sales, gross margin improves.

## 3. Sample Problem

Summit Outfitters, Inc.:

Income statement: Year 1 / Year 2 - Sales 800,000 / 920,000; Cost of goods sold 480,000 / 540,000; Operating expenses 200,000 / 230,000; Interest expense 10,000 / 12,000; Income tax expense 33,000 / 42,000; Net income 77,000 / 96,000.

Balance sheet: Cash 60,000 / 90,000; Accounts receivable 80,000 / 100,000; Inventory 120,000 / 140,000; Property and equipment, net 340,000 / 370,000; Total assets 600,000 / 700,000; Current liabilities 100,000 / 120,000; Long-term debt 200,000 / 220,000; Equity 300,000 / 360,000.

Prepare horizontal analysis of both statements and comment.

## 4. Solution

**Income statement.**

| Item | Year 1 | Year 2 | $ change | % change |
|---|---|---|---|---|
| Sales | 800,000 | 920,000 | 120,000 | 15.0% |
| Cost of goods sold | 480,000 | 540,000 | 60,000 | 12.5% |
| Gross profit | 320,000 | 380,000 | 60,000 | 18.8% |
| Operating expenses | 200,000 | 230,000 | 30,000 | 15.0% |
| Interest expense | 10,000 | 12,000 | 2,000 | 20.0% |
| Income tax expense | 33,000 | 42,000 | 9,000 | 27.3% |
| Net income | 77,000 | 96,000 | 19,000 | 24.7% |

**Balance sheet.**

| Item | Year 1 | Year 2 | $ change | % change |
|---|---|---|---|---|
| Cash | 60,000 | 90,000 | 30,000 | 50.0% |
| Accounts receivable | 80,000 | 100,000 | 20,000 | 25.0% |
| Inventory | 120,000 | 140,000 | 20,000 | 16.7% |
| Property and equipment, net | 340,000 | 370,000 | 30,000 | 8.8% |
| Total assets | 600,000 | 700,000 | 100,000 | 16.7% |
| Current liabilities | 100,000 | 120,000 | 20,000 | 20.0% |
| Long-term debt | 200,000 | 220,000 | 20,000 | 10.0% |
| Equity | 300,000 | 360,000 | 60,000 | 20.0% |

**Comments.** Sales rose 15.0%, but COGS rose only 12.5%, so gross profit grew 18.8%, faster than sales. Operating expenses grew in line with sales. Net income rose 24.7%. On the balance sheet, receivables rose 25.0%, faster than sales at 15.0%, so customers may be paying more slowly; this is worth a follow-up. Cash grew 50%, and equity grew 20%, mostly from retained profit. Net income index (Year 1 = 100) is 96,000 / 77,000 x 100 = 124.7.

## 5. Pitfalls

- **Dividing by the later year.** Fix: always divide the change by the base (earlier) year.
- **Reading percent without dollars.** Fix: show both; a 50% rise on a tiny number can be unimportant.
- **Comparing unrelated lines.** Fix: compare lines that logically connect (sales vs receivables, sales vs COGS).
- **Computing percent change on negative bases.** Fix: label as not meaningful.
- **Ignoring non-recurring items.** Fix: check for one-time gains and restructuring before concluding.

## 6. Recall

Q: What is the base year in horizontal analysis?
A: The earlier period, against which later periods are compared.

Q: How do you calculate percent change?
A: (Current - base) / base x 100%.

Q: If sales rise 15% and receivables rise 25%, what might this indicate?
A: Customers may be paying more slowly, or credit terms have loosened.

Q: What is an index in trend analysis?
A: Each year's amount divided by the base-year amount, times 100.

@@ 3 | TOPIC | Vertical Analysis Example - Common-Size Financial Statements | Expressing each line as a percent of sales or total assets | MUST
## 1. Concept Explained

Think of a pie chart of your monthly salary: rent is 30%, food 20%, savings 15%. You can compare your pie with a friend who earns three times as much, because percentages remove the size difference. **Vertical analysis** slices the financial statements the same way, and a statement made entirely of percentages is called a **common-size statement**.

For the income statement, every line is divided by **net sales** (sales = 100%). For the balance sheet, every line is divided by **total assets** (total assets = 100%, and total liabilities plus equity = 100%). Reading down a column ("vertically") shows the structure: how much of each sales dollar goes to costs and how the assets are financed.

Because the percentages ignore size, you can compare a small and a large company, or the same company across years. A common-size income statement tells you at a glance where the profit margin is made or lost.

## 2. Formulas and Rules

$$\text{Common-size percent} = \frac{\text{Line item}}{\text{Base}} \times 100\%$$

Bases: net sales (income statement), total assets (balance sheet; also equal to total liabilities plus equity).

| Statement | Base (100%) | Typical insight |
|---|---|---|
| Income statement | Net sales | Cost structure, margins |
| Balance sheet | Total assets | Asset mix, financing mix |

Check: the subtotals must add up (for example COGS % + gross profit % = 100%). Small rounding differences of 0.1 are normal.

```mermaid
pie title "Year 2: where each sales dollar went"
  "COGS" : 58.7
  "Operating expenses" : 25.0
  "Interest and tax" : 5.9
  "Net income" : 10.4
```

## 3. Sample Problem

Using Summit Outfitters' figures from FA52, prepare common-size statements for Year 1 and Year 2 (percent of sales and percent of total assets, one decimal) and comment on structure.

Reminder of data: Year 1 / Year 2 sales 800,000 / 920,000; COGS 480,000 / 540,000; operating expenses 200,000 / 230,000; interest 10,000 / 12,000; tax 33,000 / 42,000; net income 77,000 / 96,000. Balance sheet: cash 60,000 / 90,000; receivables 80,000 / 100,000; inventory 120,000 / 140,000; property and equipment 340,000 / 370,000; total assets 600,000 / 700,000; current liabilities 100,000 / 120,000; long-term debt 200,000 / 220,000; equity 300,000 / 360,000.

## 4. Solution

**Income statement, percent of sales.**

| Item | Year 1 | Year 2 |
|---|---|---|
| Sales | 100.0% | 100.0% |
| Cost of goods sold | 60.0% | 58.7% |
| Gross profit | 40.0% | 41.3% |
| Operating expenses | 25.0% | 25.0% |
| Interest expense | 1.3% | 1.3% |
| Income tax | 4.1% | 4.6% |
| Net income | 9.6% | 10.4% |

Example: Year 2 COGS = 540,000 / 920,000 = 58.7%.

**Balance sheet, percent of total assets.**

| Item | Year 1 | Year 2 |
|---|---|---|
| Cash | 10.0% | 12.9% |
| Accounts receivable | 13.3% | 14.3% |
| Inventory | 20.0% | 20.0% |
| Property and equipment, net | 56.7% | 52.9% |
| Total assets | 100.0% | 100.0% |
| Current liabilities | 16.7% | 17.1% |
| Long-term debt | 33.3% | 31.4% |
| Equity | 50.0% | 51.4% |

**Comments.** The gross margin improved from 40.0% to 41.3% because COGS fell as a share of sales, and operating expenses stayed at 25.0%, so the whole gain flows down to net margin (9.6% to 10.4%). The asset mix shifted slightly toward cash. Financing is about half equity and half liabilities, and the share financed by equity rose from 50.0% to 51.4%, so the company became a little less leveraged. (Totals may differ from 100% by 0.1 because of rounding.)

## 5. Pitfalls

- **Using the wrong base.** Fix: sales for income items, total assets for balance sheet items.
- **Expecting percentages to show growth.** Fix: use horizontal analysis for growth.
- **Dividing every line by net income.** Fix: net income is just one line, not the base.
- **Not checking totals.** Fix: columns should sum to the subtotal within rounding.
- **Comparing companies with different policies.** Fix: confirm methods first.

## 6. Recall

Q: What is the base of a common-size income statement?
A: Net sales, which equals 100%.

Q: What is the base of a common-size balance sheet?
A: Total assets, which equals total liabilities plus equity.

Q: What does vertical analysis reveal that horizontal does not?
A: The structure of costs, assets and financing within a single period.

Q: Why use common-size statements for comparing companies?
A: Percentages remove differences in company size.

@@ 3 | TOPIC | Ratio Analysis Example - Liquidity, Profitability, and Solvency Ratios | Computing and interpreting the main ratios for two years | MUST
## 1. Concept Explained

A car dashboard shows several gauges: fuel, speed, temperature. Each gauge answers one question about the same car. **Financial ratios** are the gauges of a company. Each divides one number by another to answer a question.

The three families covered here:

- **Liquidity** ratios ask: can the company pay its short-term bills? Higher is safer, but too high may mean idle cash.
- **Profitability** ratios ask: how well does the company turn sales and investment into profit?
- **Solvency** ratios ask: can the company survive in the long term, given its debt?

A ratio means little alone. Compare with the company's own past, competitors and industry norms (verify industry averages from a current source). Ratios from averages (average assets, average equity) are better than year-end figures when beginning balances are available.

## 2. Formulas and Rules

$$\text{Current ratio} = \frac{\text{Current assets}}{\text{Current liabilities}}$$

$$\text{Quick ratio} = \frac{\text{Cash} + \text{Receivables}}{\text{Current liabilities}}$$

$$\text{Gross margin} = \frac{\text{Gross profit}}{\text{Sales}}, \quad \text{Net margin} = \frac{\text{Net income}}{\text{Sales}}$$

$$\text{ROA} = \frac{\text{Net income}}{\text{Average total assets}}, \quad \text{ROE} = \frac{\text{Net income}}{\text{Average equity}}$$

$$\text{Debt ratio} = \frac{\text{Total liabilities}}{\text{Total assets}}, \quad \text{Debt-to-equity} = \frac{\text{Total liabilities}}{\text{Equity}}$$

$$\text{Times interest earned} = \frac{\text{Income before interest and tax}}{\text{Interest expense}}$$

| Family | Ratio | Higher means |
|---|---|---|
| Liquidity | Current, quick | Safer short term |
| Profitability | Margins, ROA, ROE | Better returns |
| Solvency | Debt ratio, debt-to-equity | More risk |
| Solvency | Times interest earned | Safer |

## 3. Sample Problem

Compute and interpret for Summit Outfitters (data from FA52): current assets Year 1 / Year 2 = 260,000 / 330,000 (cash + receivables + inventory); cash 60,000 / 90,000; receivables 80,000 / 100,000; current liabilities 100,000 / 120,000; total assets 600,000 / 700,000; total liabilities 300,000 / 340,000; equity 300,000 / 360,000; sales 800,000 / 920,000; gross profit 320,000 / 380,000; net income 77,000 / 96,000; interest 10,000 / 12,000; income before interest and tax 120,000 / 150,000.

Compute for Year 2: current ratio, quick ratio, gross margin, net margin, ROA, ROE (use Year 1 and Year 2 averages), debt ratio, debt-to-equity and times interest earned. Compare with Year 1 where possible.

## 4. Solution

| Ratio | Year 1 | Year 2 |
|---|---|---|
| Current ratio | 260/100 = 2.60 | 330/120 = **2.75** |
| Quick ratio | (60+80)/100 = 1.40 | (90+100)/120 = **1.58** |
| Gross margin | 320/800 = 40.0% | 380/920 = **41.3%** |
| Net margin | 77/800 = 9.6% | 96/920 = **10.4%** |
| ROA | n/a (no earlier balance) | 96 / ((600+700)/2) = 96/650 = **14.8%** |
| ROE | n/a | 96 / ((300+360)/2) = 96/330 = **29.1%** |
| Debt ratio | 300/600 = 50.0% | 340/700 = **48.6%** |
| Debt-to-equity | 300/300 = 1.00 | 340/360 = **0.94** |
| Times interest earned | 120/10 = 12.0 | 150/12 = **12.5** |

(Table amounts are shown in thousands of dollars for readability; the ratios are the same.)

**Interpretation.**
- *Liquidity:* both ratios rose, so the firm can cover current debts more than twice over even without selling inventory (quick ratio above 1.0).
- *Profitability:* margins rose because costs grew slower than sales. ROE of 29.1% is much higher than ROA of 14.8% because the company uses borrowed money (leverage).
- *Solvency:* the debt ratio fell slightly and interest is covered 12.5 times, so debt looks manageable.

Overall: a stronger year on all three fronts, though a banker would also check receivables, which grew faster than sales (FA52).

## 5. Pitfalls

- **Including inventory in the quick ratio.** Fix: use cash, receivables and marketable securities only.
- **Using current assets instead of total liabilities in the debt ratio.** Fix: debt ratio = total liabilities / total assets.
- **Using EBIT incorrectly.** Fix: times interest earned uses income before interest and taxes.
- **Using only year-end balances for ROA and ROE.** Fix: use averages when you have both balances.
- **Reading ratios alone.** Fix: compare with trend and industry.

## 6. Recall

Q: What does the current ratio measure?
A: Ability to pay short-term liabilities from current assets (current assets / current liabilities).

Q: How does the quick ratio differ from the current ratio?
A: It excludes inventory and prepaids, using only cash, receivables and similar liquid assets.

Q: What is ROE?
A: Net income divided by average shareholders' equity.

Q: What does times interest earned show?
A: How many times income before interest and taxes covers interest expense.
