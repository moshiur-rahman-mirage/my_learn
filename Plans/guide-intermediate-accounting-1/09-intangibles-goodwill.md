@@ 1 | MODULE | Phase 9 - Intangible Assets and Goodwill | Assets without physical substance, and the premium paid in acquisitions | 
# Phase 9: Intangible Assets and Goodwill

Patents, trademarks, licences, customer lists and software are real economic assets even though you cannot touch them. They raise two difficult questions: when is the cost an asset rather than an expense, and over what period should it be written off? Goodwill is the special intangible that appears only when one company buys another for more than the fair value of its identifiable net assets.

This phase follows that path. First the recognition rules, including the US GAAP versus IFRS split on research and development. Then amortization of finite-lived intangibles and impairment testing of indefinite-lived ones. Finally the business-combination arithmetic that produces goodwill (or a bargain purchase gain).

Standards: US GAAP ASC 350, ASC 805, ASC 730; IFRS IAS 38, IFRS 3, IAS 36 (verify current version). Under IFRS, development costs meeting six criteria must be capitalized; under US GAAP nearly all R&D is expensed.

```mermaid
flowchart LR
    A["Recognize intangible"] --> B["Amortize or test"]
    B --> C["Goodwill in acquisition"]
```

@@ 2 | MODULE | Intangibles and goodwill | Recognition, amortization and goodwill measurement | 
The three topics build on one another: recognition decides what is on the balance sheet, amortization and impairment decide how it is carried, and the business combination topic shows how acquired intangibles and goodwill are measured at the date of acquisition.

@@ 3 | TOPIC | Intro to Intangible Assets & Goodwill | What qualifies as an intangible and what must be expensed | MUST
## 1. Concept Explained

A business is a bit like a restaurant. The oven and tables are physical. The recipe, the brand name on the door and the loyal customer list are not, but they earn money too. Accountants will put a recipe on the balance sheet only if they can point at a purchase or a clear legal right. Anything you built through your own effort, like a good reputation, is not recorded because its cost cannot be separated from running the business.

An intangible asset is identifiable, non-physical and gives future economic benefit under the entity's control. Purchased intangibles are recorded at cost. Internally generated intangibles: research costs are expensed; under US GAAP development costs are also expensed (software and website development have special rules), while under IFRS development costs are capitalized once technical feasibility, intention, ability to use or sell, probable benefits, resources and reliable measurement are demonstrated. Internally generated goodwill, brands, mastheads and customer lists are never recognized. Legal fees to register a patent are capitalized; advertising is expensed.

## 2. Formulas and Rules

$$\text{Capitalized intangible} = \text{Purchase price} + \text{Direct registration and legal costs}$$

| Item | US GAAP | IFRS |
|---|---|---|
| Purchased patent or customer list | Capitalize | Capitalize |
| Registration and legal fees | Capitalize | Capitalize |
| Research costs | Expense | Expense |
| Development costs | Expense | Capitalize when criteria are met |
| Internally generated goodwill | Never | Never |
| Advertising, training | Expense | Expense |

```mermaid
flowchart TD
    A["Cost incurred"] --> B{"Purchased or internal?"}
    B -->|"Purchased"| C["Capitalize"]
    B -->|"Internal"| D{"Research or development?"}
    D -->|"Research"| E["Expense"]
    D -->|"Development"| F{"US GAAP or IFRS?"}
    F -->|"US GAAP"| E
    F -->|"IFRS and criteria met"| C
```

## 3. Sample Problem

Aster Software incurred the following in 2026: purchased a patent 200,000; registration and legal fees for an internally developed patent 15,000; purchased a customer list 80,000; research and development 450,000, of which 120,000 was incurred after all IFRS development criteria were met; advertising 60,000. Compute the amount capitalized and the amount expensed under US GAAP and IFRS.

## 4. Solution

US GAAP capitalized: $200{,}000 + 15{,}000 + 80{,}000 = 295{,}000$. Expensed: R&D 450,000 + advertising 60,000 = 510,000.

IFRS capitalized: $295{,}000 + 120{,}000 = 415{,}000$. Expensed: $(450{,}000 - 120{,}000) + 60{,}000 = 390{,}000$.

IFRS entry:

| Account | Debit | Credit |
|---|---|---|
| Patents | 200,000 | |
| Patents (registration) | 15,000 | |
| Customer list | 80,000 | |
| Development costs | 120,000 | |
| Research expense | 330,000 | |
| Advertising expense | 60,000 | |
| Cash | | 805,000 |

Check: $415{,}000 + 390{,}000 = 805{,}000$ (US GAAP: $295{,}000 + 510{,}000 = 805{,}000$). The difference in profit is 120,000.

## 5. Pitfalls

- Capitalizing the full cost of an internally developed brand. Fix: only legal and registration fees count.
- Applying IFRS development rules in a US GAAP question. Fix: expense it (except software specifics).
- Capitalizing advertising. Fix: always expense.
- Recording internally generated goodwill. Fix: never recognized.

## 6. Recall

Q: Are research costs capitalized?
A: No, under both frameworks.

Q: What is the main US GAAP versus IFRS difference for development costs?
A: IFRS capitalizes them once criteria are met; US GAAP generally expenses them.

Q: Can internally generated goodwill be recorded?
A: No.

@@ 3 | TOPIC | Accounting for Intangible Assets & Amortization | Finite versus indefinite lives, amortization and impairment | MUST
## 1. Concept Explained

A magazine subscription lasts a year, so you spread its cost over 12 months. A trademark for a brand that will exist as long as the company does has no end date, so you do not spread it, but you do check regularly that it has not lost value.

Intangibles with a finite useful life are amortized over that life, straight-line unless another pattern is shown, to the residual value (usually zero). The life is the shorter of legal life and expected economic life. Indefinite-life intangibles are not amortized; they are tested for impairment at least annually. After acquisition, costs to successfully defend a patent are capitalized and amortized over the remaining life; unsuccessful defence is expensed. IFRS allows a revaluation model only with an active market; US GAAP does not.

## 2. Formulas and Rules

$$\text{Annual amortization} = \frac{\text{Carrying amount} - \text{Residual}}{\text{Remaining useful life}}$$

| Event | Debit | Credit |
|---|---|---|
| Amortization | Amortization expense | Intangible asset (or accumulated amortization) |
| Successful defence | Patent | Cash |
| Impairment | Impairment loss | Intangible asset |

Change in estimated life is prospective, as for PPE.

## 3. Sample Problem

On 1 January 2026 Aster Software buys a patent for 360,000. Legal life 20 years; expected useful life 12 years. On 2 January 2028 it spends 90,000 successfully defending the patent. The expected remaining life is unchanged. Compute amortization for 2026, 2027 and 2028 and the carrying amount at 31 December 2028.

## 4. Solution

Amortization: $360{,}000 / 12 = 30{,}000$ per year (use the shorter economic life, not the legal 20 years).

2026 and 2027: Dr Amortization expense 30,000, Cr Patent 30,000 each year. Carrying amount at 31 December 2027: $360{,}000 - 60{,}000 = 300{,}000$.

Defence cost on 2 January 2028:

| Account | Debit | Credit |
|---|---|---|
| Patent | 90,000 | |
| Cash | | 90,000 |

Carrying amount: $300{,}000 + 90{,}000 = 390{,}000$. Remaining life: $12 - 2 = 10$ years. Amortization 2028: $390{,}000 / 10 = 39{,}000$.

| Account | Debit | Credit |
|---|---|---|
| Amortization expense | 39,000 | |
| Patent | | 39,000 |

Carrying amount at 31 December 2028: $390{,}000 - 39{,}000 = 351{,}000$.

If the defence had failed, the 90,000 would be expensed and the patent tested for impairment.

## 5. Pitfalls

- Amortizing over legal life when economic life is shorter. Fix: use the shorter.
- Amortizing indefinite-life assets. Fix: test for impairment instead.
- Expensing a successful defence. Fix: capitalize and amortize prospectively.
- Restating prior amortization. Fix: changes are prospective.

## 6. Recall

Q: What life is used to amortize a patent?
A: The shorter of legal life and expected economic life.

Q: Are indefinite-life intangibles amortized?
A: No, they are tested for impairment at least annually.

Q: How are successful legal defence costs treated?
A: Capitalized and amortized over the remaining useful life.

@@ 3 | TOPIC | Calculating Goodwill in a Business Combination | Purchase price less fair value of identifiable net assets | MUST
## 1. Concept Explained

If you buy a bakery for more than the value of its ovens, stock and recipes, the extra is what you pay for things you cannot list: location, reputation, a trained team. That extra is goodwill. If you pay less than the value of what you get, you have found a bargain.

In an acquisition, the acquirer measures identifiable assets (including intangibles the target never recorded, like customer relationships) and liabilities at fair value. Goodwill is consideration transferred plus any non-controlling interest (NCI) and previously held interest, minus the fair value of net identifiable assets. Goodwill is not amortized (US GAAP private companies may elect amortization, verify current version) but tested annually for impairment. If the result is negative, it is a bargain purchase: recognized as a gain in profit after reassessing the measurements.

IFRS 3 lets the acquirer measure NCI at fair value (full goodwill) or at its share of net identifiable assets (partial goodwill); US GAAP requires fair value (full goodwill).

## 2. Formulas and Rules

$$\text{Goodwill} = \text{Consideration} + FV_{NCI} + FV_{previous\ stake} - \text{FV of net identifiable assets}$$

$$\text{Net identifiable assets} = FV_{assets} - FV_{liabilities}$$

| Result | Treatment |
|---|---|
| Positive | Goodwill asset, impairment-tested |
| Negative | Gain on bargain purchase in net income |

Acquisition costs are expensed. Entry: Dr identifiable assets (FV), Dr Goodwill, Cr liabilities (FV), Cr Cash and NCI.

## 3. Sample Problem

Meridian Ltd buys 100% of Corvid Ltd for 5,000,000 cash. Corvid's identifiable assets at fair value are 6,200,000 (including 800,000 of customer relationships not on Corvid's books); liabilities at fair value are 2,100,000. Compute goodwill. Then (a) suppose the price were 3,800,000; and (b) suppose Meridian buys 80% for 3,400,000 and the NCI fair value is 850,000.

## 4. Solution

Net identifiable assets: $6{,}200{,}000 - 2{,}100{,}000 = 4{,}100{,}000$.

Goodwill: $5{,}000{,}000 - 4{,}100{,}000 = 900{,}000$.

| Account | Debit | Credit |
|---|---|---|
| Identifiable assets (FV) | 6,200,000 | |
| Goodwill | 900,000 | |
| Liabilities | | 2,100,000 |
| Cash | | 5,000,000 |

(a) Price 3,800,000: $3{,}800{,}000 - 4{,}100{,}000 = -300{,}000$, a bargain purchase gain of 300,000 after reassessment.

| Account | Debit | Credit |
|---|---|---|
| Identifiable assets (FV) | 6,200,000 | |
| Liabilities | | 2,100,000 |
| Cash | | 3,800,000 |
| Gain on bargain purchase | | 300,000 |

(b) Full goodwill: $3{,}400{,}000 + 850{,}000 - 4{,}100{,}000 = 150{,}000$. Under IFRS partial goodwill with NCI at $20\% \times 4{,}100{,}000 = 820{,}000$ gives $3{,}400{,}000 + 820{,}000 - 4{,}100{,}000 = 120{,}000$.

## 5. Pitfalls

- Using book values of the target. Fix: use fair values, including unrecorded intangibles.
- Capitalizing deal fees into goodwill. Fix: expense acquisition costs.
- Amortizing goodwill by default. Fix: impairment test (private company alternative exists).
- Recognizing a bargain purchase without reassessing. Fix: re-check measurements first.

## 6. Recall

Q: How is goodwill computed?
A: Consideration plus NCI (and previous stake) minus fair value of net identifiable assets.

Q: What happens if the result is negative?
A: A bargain purchase gain is recognized after reassessment.

Q: Is goodwill amortized?
A: Not under IFRS or public-company US GAAP; it is tested for impairment annually.
