@@ 1 | MODULE | Phase 1 - Product Foundations and Discovery | What product management is, how to find real problems, and the ShopSetu starting point | MUST
# Phase 1: Product Foundations and Discovery

Engineering leaders are used to asking "how do we build this well?". Product management asks the earlier question: "should we build this at all, and for whom?". A technical lead who understands both is rare and valuable. This phase sets out the mindset, the discovery habits, and the running example.

**ShopSetu** is a fictional B2B ordering app for Bangladeshi small retailers (neighbourhood grocery and pharmacy shops). Retailers order from distributors through the app instead of phone calls and paper slips; distributors get cleaner orders and faster collection. ShopSetu earns a commission on orders and, later, fees on payments and credit.

Illustrative starting numbers (fictional): 4,000 active retailers a quarter, 120 distributors, about 3 orders per retailer per week, average order BDT 8,500.

```mermaid
flowchart LR
    A["Product mindset"] --> B["Discovery and customer research"]
    B --> C["ShopSetu users and problems"]
```

**Prerequisites:** none; software delivery experience helps.

@@ 2 | MODULE | Product mindset and discovery | From building to learning | MUST
# Product mindset and discovery

**Shared analogy: a restaurant owner versus a chef.** The chef perfects dishes; the owner decides what the neighbourhood will actually buy, at what price, and whether the restaurant survives. A product manager acts as the owner: outcomes first, craft second.

@@ 3 | TOPIC | Product Management for Technical Leaders | Product versus project thinking, outcomes versus outputs, and the PM's three lenses | MUST
# Product Management for Technical Leaders

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
A project manager delivers the bridge on time and budget. A product manager asks whether people need that bridge, where it should go, and how to know it helped. Think of a tour guide with a map and a destination: delivery is driving the bus, product is choosing where the tourists actually want to go.

## 2. How It Works
**Project versus product:**

| Aspect | Project | Product |
|---|---|---|
| Goal | Deliver scope on time | Create lasting value |
| Lifetime | Ends at handover | Continues while it has users |
| Success | On time, on budget | Adoption, retention, revenue, customer outcomes |
| Team | Assembled per project | Stable cross-functional team |

**Outputs versus outcomes.** An output is something built ("repeat-order button"). An outcome is a change in behaviour or result ("retailers reorder in 30 seconds, order frequency rises"). Teams measured on outputs ship features; teams measured on outcomes ship results.

**The three lenses of a product decision** (a common framing):
1. **Desirable**: do users want it (value)?
2. **Viable**: does it work for the business (money, strategy, regulation)?
3. **Feasible**: can we build and run it (technology, time, skills)?
A product is worth building where all three overlap. Technical leaders are strong on feasibility; the PM's added work is on the other two.

**PM responsibilities:** vision and strategy, discovery (what to build), prioritisation, roadmap, delivery collaboration, go-to-market, metrics and learning. The PM has influence, not authority: leads through evidence, clarity and relationships.

**Product trio:** product manager, designer, tech lead decide together what to build; engineering owns how.

**Dual-track:** discovery (learn what is valuable) runs alongside delivery (build what is validated).

**Technical leader's edge:** you can judge effort and risk early, spot cheap experiments, and prevent over-engineering; your risk is to jump to solutions or to over-weight feasibility.

```mermaid
flowchart TB
    subgraph Overlap
        D["Desirable: users want it"]
        V["Viable: works for the business"]
        F["Feasible: we can build and run it"]
    end
    D --> P["Build it"]
    V --> P
    F --> P
```

## 3. Worked Example
ShopSetu request: a distributor asks for a feature "export orders to Excel". Applying the lenses:

- **Desirable:** the distributor's clerks re-key orders into an accounting system; 40 clerks across 120 distributors spend about 1 hour a day on it.
- **Viable:** distributors pay more commission when clerks save time; a direct accounting integration could become a paid feature; Excel export is cheap but does not differentiate.
- **Feasible:** Excel export takes 3 days; an accounting integration 3 months for one vendor.

Outcome statement: "Distributor clerks spend under 15 minutes a day moving orders into accounting." Options: (a) Excel export now, (b) integration later, (c) a scheduled export file the accounting package can import. Choice: ship (a) in a week as an experiment and measure its use; if over 60 percent of distributors use it weekly, invest in (b). The request turned from a feature into an outcome with a cheap test.

## 4. Pitfalls
- **Treating a request as a requirement.** Ask what outcome the requester wants.
- **Measuring output only.** Features shipped is not value delivered; track outcomes.
- **Letting feasibility decide everything.** The cheapest build may serve nobody.
- **Building before testing demand.** Run a small test first.
- **Acting as a technical dictator.** The trio decides together; respect design and research.

## 5. Try It
Take a request from your team and write it as an outcome statement plus one cheap experiment.

<details><summary>Answer</summary>

Example: "Support agents resolve password resets in under 2 minutes" with an experiment to add a self-service link in the login page, measured by ticket count.
</details>

## 6. Recall
Q: Output versus outcome?
A: An output is what you build; an outcome is the change in user behaviour or business result it creates.

Q: What are the three lenses of a product decision?
A: Desirable, viable and feasible.

Q: Project versus product success?
A: Project success is on time and on budget; product success is sustained value such as adoption and retention.

Q: What is dual-track agile?
A: Running discovery alongside delivery so the team builds validated ideas.

@@ 3 | TOPIC | Customer Discovery, Jobs To Be Done and Research | Learning what customers actually need before building | MUST
# Customer Discovery, Jobs To Be Done and Research

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
People do not buy a drill; they want a hole in the wall (and perhaps a hung picture). A retailer does not "want an ordering app"; they want to restock before the shelf is empty, without a long phone queue. Discovery means finding the real job so you do not build the wrong tool.

## 2. How It Works
**Discovery cycle:** assumptions, interviews and observation, synthesis, experiments, decision.

**Jobs To Be Done (JTBD):** a job is the progress a person wants in a situation. Statement: "When [situation], I want to [motivation], so I can [outcome]." Customers "hire" a product for a job and "fire" it when something does it better. Competition includes non-products (a phone call, paper notebook).

**Research methods:**

| Method | Use | Notes |
|---|---|---|
| Customer interviews | Understand stories and context | Ask about past behaviour, not hypothetical wants |
| Contextual observation | See real use | Visit shops and depots |
| Surveys | Quantify known questions | After interviews, not before |
| Analytics | What people do | Does not explain why |
| Support tickets and sales calls | Pain frequency | Cheap and rich |
| Usability tests | Detect friction | 5 users reveal most major issues in a flow |

**Interview rules** (Mom Test style, paraphrased): talk about their life, not your idea; ask for specific past events; look for pain and workarounds; do not pitch; note commitments (time, money) not compliments.

**Opportunity solution tree:** desired outcome at top, opportunities (needs, pains) below, solutions beneath, experiments at the leaves. It keeps discovery connected to outcomes.

**Assumption mapping:** list assumptions, rate each by importance and by evidence; test the high-importance, low-evidence ones first.

**Sample size:** for qualitative patterns, 5 to 8 interviews per segment often show main themes (a heuristic; the number depends on diversity).

```mermaid
flowchart TB
    OUT["Outcome: retailers reorder weekly"] --> O1["Opportunity: forgets what to order"]
    OUT --> O2["Opportunity: slow phone ordering"]
    OUT --> O3["Opportunity: unsure of price"]
    O1 --> S1["Solution: repeat last order"]
    O2 --> S2["Solution: in-app ordering"]
    O3 --> S3["Solution: live price list"]
    S1 --> E1["Experiment: prototype with 10 shops"]
```

## 3. Worked Example
Eight interviews at neighbourhood grocery shops in Dhaka, tallied for the job "restock before I run out":

| Finding | Shops |
|---|---|
| Orders by phone to a distributor's rep | 7 of 8 |
| Reorders mostly the same 15 to 20 items | 6 of 8 |
| Has been surprised by a price change on delivery | 5 of 8 |
| Waits more than 10 minutes on phone at least weekly | 4 of 8 |
| Keeps a paper notebook of what is missing | 8 of 8 |

JTBD: "When my shelf is nearly empty on a busy day, I want to restock my usual items quickly with a price I trust, so that I do not lose sales." Opportunities ranked by frequency: notebook (8), same items (6), price surprise (5), phone queue (4). The first experiment: a prototype that turns the "usual items" list into a one-tap order, tested with 10 shops for 2 weeks. Success: at least 6 of 10 use it twice. Result is a hypothesis test, not a feature commitment.

## 4. Pitfalls
- **Asking "would you use this?".** People say yes politely; ask about last time.
- **Interviewing friends and colleagues.** They are biased; recruit real users.
- **Only listening to the loudest customers.** They may not represent the segment.
- **Discovery as a one-off phase.** Do it continuously, weekly.
- **Skipping synthesis.** Notes without patterns do not drive decisions.

## 5. Try It
Write a JTBD statement for a distributor's order clerk.

<details><summary>Answer</summary>

"When many orders arrive by phone and message on a busy morning, I want to see them in one list ready to process, so I can deliver on time with fewer mistakes."
</details>

## 6. Recall
Q: What is a job to be done?
A: The progress a person wants to make in a given situation, which they hire a product to achieve.

Q: Why ask about past behaviour in interviews?
A: People predict their own future badly; past events are more reliable.

Q: What is an opportunity solution tree?
A: A diagram linking an outcome to opportunities, solutions and experiments.

Q: Which assumptions should be tested first?
A: Those that are high importance with little evidence.

@@ 3 | TOPIC | ShopSetu: Users, Problems and Product Principles | Setting up the running example with personas, pains and principles | SHOULD
# ShopSetu: Users, Problems and Product Principles

**Level: Foundation | Priority: SHOULD**

## 1. In Simple Words
A marketplace has two crowds: shoppers and sellers. ShopSetu is a marketplace between small retailers and their distributors. Understanding both crowds, and what each wants from the other, is the groundwork for every later decision.

## 2. How It Works
**Parties and goals:**

| Party | Goal | Pain today |
|---|---|---|
| Retailer (shop owner) | Restock without losing sales | Phone queues, price surprises, paper notes |
| Distributor | More orders, fewer errors, faster cash | Re-keying orders, late payment, rep time wasted |
| Distributor sales rep | Visit more shops | Spends time taking orders instead of selling |
| Manufacturer (brand) | Reach and visibility | Little data on small shops |
| ShopSetu | Sustainable revenue | Needs liquidity on both sides |

**Persona** (a composite): Rahim, 38, runs a grocery shop in Mirpur, 300 products, uses a smartphone, buys from 3 distributors, pays cash on delivery or on credit for 7 days.

**Marketplace dynamics:** two-sided network effects (more distributors attract more retailers and vice versa); the chicken-and-egg start; the risk of disintermediation (retailer and distributor trade offline once introduced). Revenue options: commission, subscription, payment fees, credit, advertising.

**Product principles** (examples to guide decisions): 1) mobile first and low-bandwidth friendly; 2) Bangla first; 3) works with the distributor's current system, not instead of it; 4) trust (price and delivery promises are kept).

**North Star metric** (see later): Weekly Active Ordering Retailers (WAOR) and Gross Merchandise Value (GMV).

**Current funnel snapshot** (fictional): of 10,000 downloads, 6,500 register, 4,000 place a first order within 30 days, 2,400 order at least weekly after 2 months.

```mermaid
flowchart LR
    R["Retailer"] -- "Orders" --> S["ShopSetu"]
    S -- "Order details" --> D["Distributor"]
    D -- "Delivery" --> R
    R -- "Payment" --> S
    S -- "Settlement minus commission" --> D
    M["Manufacturer"] -. "Promotions" .-> S
```

## 3. Worked Example
Revenue model check. Assume 4,000 active retailers, 3 orders a week, average order BDT 8,500, commission 1.5 percent.

- Weekly GMV = 4,000 x 3 x 8,500 = BDT 102,000,000.
- Weekly revenue = 102,000,000 x 0.015 = BDT 1,530,000.
- Annual (52 weeks) revenue = 1,530,000 x 52 = BDT 79,560,000.

A hypothetical 0.5 percent payment fee on 50 percent of GMV adds 102,000,000 x 0.5 x 0.005 = BDT 255,000 a week (BDT 13,260,000 a year). These are illustrative assumptions to show the arithmetic, not forecasts; the point is that two small percentages applied to a large GMV define the viable range of the business, so adoption and order frequency matter more than fee level.

Funnel check: first order conversion = 4,000 / 6,500 = 61.5 percent; weekly retention = 2,400 / 4,000 = 60 percent. The weakest step is activation from download (6,500 / 10,000 = 65 percent registration) and retention.

## 4. Pitfalls
- **Treating retailers and distributors as one customer.** Each side has different needs; design for both.
- **Ignoring disintermediation.** If relationships go offline, revenue disappears; add value beyond matching (credit, payments, data).
- **Feature parity with big marketplaces.** Local context (Bangla, cash, credit) wins.
- **Principles nobody remembers.** Keep three or four and refer to them in decisions.
- **Revenue from week one.** A marketplace may need subsidised growth first.

## 5. Try It
Recompute annual revenue if commission falls to 1.2 percent and retailers rise to 5,000.

<details><summary>Answer</summary>

Weekly GMV = 5,000 x 3 x 8,500 = 127,500,000. Weekly revenue = 1,530,000 (127.5 million x 0.012). Annual = 79,560,000. The two changes offset each other exactly.
</details>

## 6. Recall
Q: What is a two-sided marketplace's chicken-and-egg problem?
A: Each side joins only if the other side is already there.

Q: What is disintermediation?
A: Parties trade directly offline after being introduced, bypassing the platform.

Q: Why have product principles?
A: They give the team a quick filter for decisions and trade-offs.

Q: Which funnel step is weakest in the ShopSetu snapshot?
A: Download to registration and long-term retention.
