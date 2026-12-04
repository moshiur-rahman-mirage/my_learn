@@ 1 | MODULE | Phase 8 - Shareholders Equity | The owners' side of the balance sheet: stock, additional paid-in capital, retained earnings, dividends and treasury stock | 
Assets are funded in two ways: by borrowing (liabilities) or by owners (equity). In a corporation, the owners are shareholders, and their claim is split into several accounts that tell a story: how much they put in, how much profit the company kept, and what it paid back.

FA44 introduces the parts of equity: common stock, preferred stock, additional paid-in capital, retained earnings, treasury stock and accumulated other comprehensive income. FA45 runs a full set of transactions (issuing shares, buying back shares, earning profit, paying dividends) and shows the effect on each account. FA46 reads the finished equity section and extracts useful numbers such as shares outstanding and book value per share.

Remember the accounting equation from Phase 1: Assets = Liabilities + Equity. Everything here is the "Equity" part of that equation, and every transaction still keeps it in balance.

```mermaid
flowchart TD
  E["Shareholders' equity"] --> A["Paid-in capital: stock plus additional paid-in capital"]
  E --> B["Retained earnings"]
  E --> C["Treasury stock (deduction)"]
  E --> D["Accumulated other comprehensive income"]
```

@@ 3 | TOPIC | Introduction to Shareholders' Equity | Contributed capital, retained earnings and the main equity accounts | MUST
## 1. Concept Explained

Think of a pizza restaurant owned by friends. Each friend put money in at the start (that is **contributed capital**), and over the years the restaurant earned profit, some of which was handed out to the friends and some of which stayed in the business (that is **retained earnings**). Shareholders' equity records those two stories.

Corporations raise equity by selling **shares** of stock. **Common stock** gives voting rights and a share of profit after everyone else is paid. **Preferred stock** usually has no vote but gets its fixed dividend before common holders and has priority if the company closes. Each share often has a small **par value** set in the charter, such as 1 per share. Par is a legal label, not market value. If a share is sold for more than par, the extra goes to **Additional Paid-In Capital (APIC)**.

Profit that has not been paid out accumulates in **Retained Earnings**. A **dividend** is a payout to shareholders and reduces retained earnings. **Treasury stock** is the company's own shares that it bought back and holds; it is a deduction from equity, not an asset.

## 2. Formulas and Rules

$$\text{Total equity} = \text{Common stock} + \text{Preferred stock} + \text{APIC} + \text{Retained earnings} + \text{AOCI} - \text{Treasury stock}$$

$$\text{Ending retained earnings} = \text{Beginning RE} + \text{Net income} - \text{Dividends declared}$$

Issuing stock:

| Account | Debit | Credit |
|---|---|---|
| Cash | proceeds | |
| Common Stock (par x shares) | | par total |
| Additional Paid-In Capital | | excess over par |

Share counts: **authorized** (maximum the charter permits), **issued** (sold so far), **outstanding** = issued - treasury shares.

| Account | Type | Normal balance |
|---|---|---|
| Common / Preferred Stock | Equity | Credit |
| APIC | Equity | Credit |
| Retained Earnings | Equity | Credit |
| Treasury Stock | Contra-equity | Debit |
| Dividends declared | Reduces RE | Debit |

AOCI collects certain gains and losses that bypass net income (such as some foreign currency translation); it is covered only briefly here (verify current version of ASC 220).

## 3. Sample Problem

Ivory Software is formed and issues 10,000 shares of 1 par common stock for 12 per share cash. Later it earns net income of 25,000 in its first year and declares and pays a cash dividend of 0.50 per share. Prepare (a) the issuance entry, (b) the dividend entries, and (c) the equity section at year end.

## 4. Solution

(a) Cash received = 10,000 x 12 = 120,000. Par = 10,000 x 1 = 10,000. APIC = 120,000 - 10,000 = 110,000.

| Account | Debit | Credit |
|---|---|---|
| Cash | 120,000 | |
| Common Stock | | 10,000 |
| Additional Paid-In Capital | | 110,000 |

(b) Dividend = 10,000 x 0.50 = 5,000. On the declaration date:

| Account | Debit | Credit |
|---|---|---|
| Retained Earnings (or Dividends) | 5,000 | |
| Dividends Payable | | 5,000 |

On the payment date:

| Account | Debit | Credit |
|---|---|---|
| Dividends Payable | 5,000 | |
| Cash | | 5,000 |

(c) Retained earnings = 0 + 25,000 - 5,000 = 20,000.

| Equity section | Amount |
|---|---|
| Common stock, 1 par | 10,000 |
| Additional paid-in capital | 110,000 |
| Retained earnings | 20,000 |
| **Total shareholders' equity** | **140,000** |

## 5. Pitfalls

- **Thinking par equals market price.** Fix: par is a legal label; the rest of the price goes to APIC.
- **Recording the whole proceeds in Common Stock.** Fix: split into par and APIC.
- **Treating dividends as an expense.** Fix: dividends reduce retained earnings and never appear on the income statement.
- **Listing treasury stock as an asset.** Fix: it is a contra-equity account with a debit balance.
- **Confusing issued and outstanding shares.** Fix: outstanding = issued - treasury.

## 6. Recall

Q: What is Additional Paid-In Capital?
A: The amount received from shareholders above the par value of the shares.

Q: What is the formula for ending retained earnings?
A: Beginning retained earnings + net income - dividends declared.

Q: What is treasury stock?
A: The company's own shares that it has repurchased; it is a deduction from equity.

Q: How do preferred shareholders differ from common shareholders?
A: Preferred holders typically receive a fixed dividend first and have priority on liquidation but often have no vote.

@@ 3 | TOPIC | Shareholders' Equity Transactions - Example Problem | Issuing, repurchasing and reselling shares, earning profit and paying dividends | MUST
## 1. Concept Explained

Imagine a savings club. Members put in money (issue shares), the club buys back some membership from a leaving member (treasury stock), makes some profit, and pays a bonus (dividends). After each step the club's rule book must still balance: what the club owns equals what it owes plus what the members own.

This topic is a worked tour through the standard equity transactions, tracking each one's effect. Four patterns appear again and again. **Issuing stock** increases cash and equity. **Buying treasury stock** (the **cost method**) reduces cash and equity at the price paid. **Reissuing treasury stock** above cost credits a special APIC account and below cost debits APIC first and then retained earnings. **Dividends** are declared (liability created) and later paid (cash leaves).

Cash dividends are paid on shares *outstanding* only; treasury shares receive nothing. Preferred dividends are paid first, usually as a fixed percentage of par.

## 2. Formulas and Rules

| Transaction | Debit | Credit |
|---|---|---|
| Issue stock | Cash | Stock (par), APIC (excess) |
| Buy treasury | Treasury Stock (cost) | Cash |
| Reissue above cost | Cash | Treasury Stock (cost), APIC - Treasury (excess) |
| Reissue below cost | Cash, APIC - Treasury (up to balance), then Retained Earnings | Treasury Stock (cost) |
| Declare dividend | Retained Earnings | Dividends Payable |
| Pay dividend | Dividends Payable | Cash |

$$\text{Preferred dividend} = \text{Par value total} \times \text{Dividend rate}$$

$$\text{Common dividend} = \text{Dividend per share} \times \text{Shares outstanding}$$

$$\text{Shares outstanding} = \text{Issued} - \text{Treasury}$$

A small stock dividend (below about 20-25%) is recorded at market value: debit Retained Earnings, credit Common Stock and APIC. It moves amounts within equity but leaves total equity unchanged.

## 3. Sample Problem

Juniper Outdoor Inc. begins the year with no equity. During the year:

1. Issues 50,000 shares of common stock (1 par) at 10 each.
2. Issues 2,000 shares of 6% preferred stock (50 par) at 55 each.
3. Buys back 1,000 common shares at 14 each (treasury stock, cost method).
4. Reissues 400 treasury shares at 16 each.
5. Reports net income of 90,000.
6. Declares and pays dividends: the full preferred dividend and 0.50 per outstanding common share.

Journalize the transactions and prepare the ending equity section.

## 4. Solution

1. Cash 500,000; common stock 50,000; APIC 450,000.
2. Cash 110,000; preferred stock 100,000 (2,000 x 50); APIC - preferred 10,000.
3. Treasury Stock 14,000.
4. Cash 6,400 (400 x 16); cost removed 5,600 (400 x 14); APIC - treasury 800.

| Account | Debit | Credit |
|---|---|---|
| Cash | 500,000 | |
| Common Stock | | 50,000 |
| APIC - Common | | 450,000 |
| Cash | 110,000 | |
| Preferred Stock | | 100,000 |
| APIC - Preferred | | 10,000 |
| Treasury Stock | 14,000 | |
| Cash | | 14,000 |
| Cash | 6,400 | |
| Treasury Stock | | 5,600 |
| APIC - Treasury Stock | | 800 |

5. Net income of 90,000 flows to retained earnings through the closing entries.
6. Shares outstanding = 50,000 - 1,000 + 400 = 49,400. Preferred dividend = 100,000 x 6% = 6,000. Common dividend = 49,400 x 0.50 = 24,700. Total = **30,700**.

| Account | Debit | Credit |
|---|---|---|
| Retained Earnings | 30,700 | |
| Dividends Payable | | 30,700 |
| Dividends Payable | 30,700 | |
| Cash | | 30,700 |

Retained earnings = 90,000 - 30,700 = 59,300. Treasury stock remaining = 600 shares x 14 = 8,400.

| Equity section | Amount |
|---|---|
| Preferred stock, 6%, 50 par | 100,000 |
| Common stock, 1 par | 50,000 |
| APIC - common | 450,000 |
| APIC - preferred | 10,000 |
| APIC - treasury stock | 800 |
| Retained earnings | 59,300 |
| Less: treasury stock (600 shares at cost) | (8,400) |
| **Total equity** | **661,700** |

## 5. Pitfalls

- **Paying dividends on treasury shares.** Fix: use shares outstanding only.
- **Recording a gain on reselling treasury stock.** Fix: a company cannot profit from its own shares; credit APIC - Treasury Stock instead.
- **Computing the preferred dividend on issue price.** Fix: use par (or stated) value.
- **Debiting Dividend Payable at declaration.** Fix: debit Retained Earnings and credit the liability.
- **Forgetting the remaining treasury stock.** Fix: 1,000 bought - 400 resold = 600 still held, at cost.

## 6. Recall

Q: How is treasury stock reissued above cost recorded?
A: Debit Cash, credit Treasury Stock at cost and credit APIC - Treasury Stock for the excess.

Q: On which shares are common dividends paid?
A: Shares outstanding, which excludes treasury shares.

Q: What is the effect of declaring a cash dividend on equity?
A: Retained earnings fall and a liability (Dividends Payable) rises.

Q: How is a preferred dividend normally computed?
A: Par value total x stated dividend rate.

@@ 3 | TOPIC | Shareholders' Equity Section Explained - Balance Sheet Analysis | Reading the equity section and computing outstanding shares, book value and returns | SHOULD
## 1. Concept Explained

The equity section of a balance sheet is like the ownership page of a family business file. It tells you how many shares exist, how many are in the family's hands, what was paid in, and how much profit stayed home. Reading it quickly is a practical skill: it answers "how many shares are really outstanding?" and "what is each share's accounting worth?"

Order of presentation is usually: preferred stock, common stock, APIC, retained earnings, accumulated other comprehensive income, then treasury stock as a deduction. Each stock line normally discloses par value, shares authorized, shares issued and (via the treasury line) shares outstanding.

Two common analysis numbers come from this section. **Book value per common share** is the accounting net worth available to common holders divided by outstanding common shares. **Return on equity** compares net income with the owners' investment. Book value is based on historical cost and is rarely equal to the market price.

## 2. Formulas and Rules

$$\text{Shares outstanding} = \text{Shares issued} - \text{Treasury shares}$$

$$\text{Book value per common share} = \frac{\text{Total equity} - \text{Preferred equity}}{\text{Common shares outstanding}}$$

$$\text{EPS} = \frac{\text{Net income} - \text{Preferred dividends}}{\text{Common shares outstanding}}$$

$$\text{ROE} = \frac{\text{Net income}}{\text{Total equity}}$$

Where equity may be the average of beginning and ending equity if both are known; here the ending balance is used for simplicity. (EPS formally uses the weighted-average shares outstanding.)

| Section item | What it tells you |
|---|---|
| Par value and issued shares | Legal capital per share and count sold |
| APIC | Amount paid above par |
| Retained earnings | Accumulated profit kept |
| AOCI | Gains and losses outside net income |
| Treasury stock | Own shares repurchased (reduces outstanding shares) |

## 3. Sample Problem

Kestrel Marine Corp. reports this equity section at December 31:

- 6% preferred stock, 100 par, 1,000 shares issued and outstanding: 100,000
- Common stock, 2 par, 300,000 shares issued: 600,000
- Additional paid-in capital: 1,500,000
- Retained earnings: 900,000
- Accumulated other comprehensive loss: (20,000)
- Treasury stock, 10,000 common shares at cost of 6: (60,000)

Net income for the year was 270,000 and common dividends were 58,000. Compute (a) total equity, (b) common shares outstanding, (c) book value per common share, (d) EPS (use year-end shares), (e) ROE, and (f) dividends per share.

## 4. Solution

(a) Total equity = 100,000 + 600,000 + 1,500,000 + 900,000 - 20,000 - 60,000 = **3,020,000**.

(b) Outstanding = 300,000 - 10,000 = **290,000 shares**.

(c) Common equity = 3,020,000 - 100,000 = 2,920,000. Book value per share = 2,920,000 / 290,000 = **10.07**.

(d) Preferred dividend = 100,000 x 6% = 6,000. EPS = (270,000 - 6,000) / 290,000 = **0.91**.

(e) ROE = 270,000 / 3,020,000 = **8.9%**.

(f) Dividends per share = 58,000 / 290,000 = **0.20**.

Interpretation: if the stock trades on the market at 18, the market is valuing it well above book value, perhaps because it expects future profit that is not yet in historical-cost accounts. The treasury stock also shows management bought back 10,000 shares at 6, which is below book value per share.

## 5. Pitfalls

- **Using issued shares for per-share numbers.** Fix: use outstanding shares.
- **Including preferred equity in common book value.** Fix: subtract it first.
- **Ignoring preferred dividends in EPS.** Fix: subtract them from net income.
- **Treating retained earnings as cash.** Fix: it is an accumulated claim; cash may be spent on assets.
- **Comparing book value with market price as if equal.** Fix: they measure different things.

## 6. Recall

Q: How are shares outstanding calculated?
A: Shares issued minus treasury shares.

Q: What is book value per common share?
A: (Total equity - preferred equity) / common shares outstanding.

Q: Where does treasury stock appear in the equity section?
A: As a deduction, usually at the bottom of equity, shown at cost.

Q: How do preferred dividends affect EPS?
A: They are subtracted from net income before dividing by common shares.
