@@ 1 | MODULE | Phase 2 - Product Strategy | Vision, market, positioning and business model | MUST
# Phase 2: Product Strategy

Strategy is a set of choices about where to play and how to win, and equally a set of things you decide not to do. Without it, a roadmap becomes a list of requests ranked by whoever shouts loudest. This phase builds the strategy for ShopSetu from vision down to the pricing model.

```mermaid
flowchart LR
    A["Vision and strategy"] --> B["Market and competitors"]
    B --> C["Value proposition and positioning"]
    C --> D["Business model and pricing"]
```

**Prerequisites:** Phase 1.

@@ 2 | MODULE | Choosing where to play and how to win | Vision, market sizing, positioning and pricing | MUST
# Choosing where to play and how to win

**Shared analogy: choosing a route and a vehicle for a journey.** A vision is the destination; strategy picks the road and the vehicle given your fuel, the weather and other travellers. Going everywhere at once means arriving nowhere.

@@ 3 | TOPIC | Product Vision and Strategy | Vision, mission, strategy choices and guiding policies | MUST
# Product Vision and Strategy

**Level: Foundation | Priority: MUST**

## 1. In Simple Words
A ship's captain announces "we are heading to Chattogram" (vision), decides to go via the safe channel at night (strategy), and sets rules such as "never sail in a storm" (guiding policies). The crew can then make small decisions without asking each time.

## 2. How It Works
**Vision:** the future you want to create for users; inspiring and durable (3 to 10 years). **Mission:** why the product exists today. **Strategy:** the coherent set of choices to reach the vision; **goals** and **roadmap** implement it.

**A useful strategy structure** (diagnosis, guiding policy, coherent actions, paraphrasing the kernel idea):
1. **Diagnosis**: what is the challenge or opportunity?
2. **Guiding policy**: the approach to deal with it, including what to avoid.
3. **Coherent actions**: the initiatives that follow the policy and reinforce each other.

**Strategy questions:**
- Who is the target customer (and who is not)?
- What problem do we solve better than alternatives?
- What is our unique advantage (data, relationships, cost, speed)?
- Which metrics define winning?
- What will we say no to?

**Product strategy canvas elements:** vision, target segments, needs, value proposition, competitive advantage, revenue model, key metrics, constraints and risks.

**Levels of planning:** company strategy, product strategy, goals (OKRs), roadmap, backlog. Each level must be consistent with the one above.

**Testing a strategy:** a good strategy can be disagreed with (it excludes something), explains the trade-offs, and connects to evidence. "Be the best" is not a strategy.

```mermaid
flowchart TB
    VIS["Vision"] --> STR["Strategy"]
    STR --> OKR["Goals and OKRs"]
    OKR --> RM["Roadmap"]
    RM --> BL["Backlog"]
```

## 3. Worked Example
ShopSetu strategy document (condensed):

- **Vision:** every small shop in Bangladesh can restock in under a minute with prices and credit it can trust.
- **Diagnosis:** retailers lose sales to slow, error-prone phone ordering; distributors waste rep time; no one has trusted data about small shops. Competing options are phone, WhatsApp and generic apps.
- **Guiding policy:** (1) win the retailer first through speed and trust in Dhaka and Chattogram; (2) integrate with distributor systems, not replace them; (3) add payments and credit only after ordering habit is established.
- **Coherent actions:** repeat-order and order tracking (habit), live price list (trust), distributor integration (supply side), mobile payments (cash flow), then credit.
- **Not doing (this year):** consumer delivery, a manufacturer ad platform, countries outside Bangladesh.
- **Winning metric:** Weekly Active Ordering Retailers and orders per retailer per week.

Test: could a reasonable competitor choose differently? Yes (e.g. replace distributor systems), so it is a real strategy. Could a feature request be judged by it? A request for "consumer home delivery" is declined because it is in the not-doing list.

## 4. Pitfalls
- **Vision as slogan.** Make it concrete enough to guide choices.
- **Strategy as a list of features.** A feature list is a plan, not a strategy.
- **No exclusions.** If nothing is rejected, nothing is chosen.
- **Strategy that never changes.** Review quarterly against evidence.
- **Hidden from the team.** Share it and repeat it.

## 5. Try It
Write a three-line strategy (diagnosis, guiding policy, one action) for an internal HR-approval tool.

<details><summary>Answer</summary>

Diagnosis: approvals take 5 days because forms travel by email. Policy: one tool, one place, escalate automatically; do not build custom reports. Action: web form with approval chain and reminder after 24 hours.
</details>

## 6. Recall
Q: Name the three parts of a strategy structure.
A: Diagnosis, guiding policy and coherent actions.

Q: How can you test a strategy?
A: A good strategy excludes something, explains trade-offs and could be reasonably disagreed with.

Q: Vision versus roadmap?
A: The vision is the long-term destination; the roadmap shows the planned steps toward it.

Q: Why list what you will not do?
A: It focuses effort and gives a basis to decline requests.

@@ 3 | TOPIC | Market Sizing and Competitive Analysis | TAM, SAM, SOM and understanding alternatives | MUST
# Market Sizing and Competitive Analysis

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Before opening a tea stall you count how many people pass the street, how many drink tea, and which other stalls are nearby. Market sizing counts the crowd; competitive analysis checks the neighbouring stalls and what customers do instead.

## 2. How It Works
**Market size layers:**
- **TAM (total addressable market)**: everyone who could possibly buy.
- **SAM (serviceable available market)**: the part your model and geography can serve.
- **SOM (serviceable obtainable market)**: the share you can realistically win in a time period.

**Methods:**
- **Top-down**: start from an industry figure and apply percentages (cheap, often inflated).
- **Bottom-up**: number of customers x annual value per customer (more credible).
Prefer bottom-up and cross-check with top-down.

**Competitive analysis:**
1. List **direct competitors**, **indirect** (other ways to solve the job) and **status quo** (phone, paper).
2. Compare on dimensions that matter to the customer (price, speed, coverage, trust, credit, language).
3. Identify gaps and your differentiators.
4. Watch their moves (pricing, features, funding).
5. Consider **Porter's five forces** (rivals, new entrants, substitutes, buyer power, supplier power) for structure.

**Positioning map:** plot competitors on two axes (for example price versus convenience) to spot space.

**Moats for a marketplace:** liquidity (many distributors and retailers), data (order history enabling credit scoring), integrations (switching cost), brand trust.

```mermaid
quadrantChart
    title Competitive positioning (illustrative)
    x-axis Low convenience --> High convenience
    y-axis Low trust and credit --> High trust and credit
    quadrant-1 Aim here
    quadrant-2 Trusted but slow
    quadrant-3 Weak
    quadrant-4 Convenient but thin
    Phone ordering: [0.2, 0.55]
    WhatsApp groups: [0.6, 0.25]
    Generic B2B apps: [0.7, 0.35]
    ShopSetu target: [0.85, 0.8]
```

## 3. Worked Example
Bottom-up market sizing for ShopSetu. The inputs are assumptions to be verified with market research, not facts.

- Assumed number of small retail shops buying from distributors (target categories): 800,000.
- Average annual purchases via distributors per shop: 3 orders a week x 52 x BDT 8,500 = BDT 1,326,000; rounded to BDT 1,300,000.

| Layer | Definition | Shops | GMV (BDT) |
|---|---|---|---|
| TAM | All assumed shops | 800,000 | 800,000 x 1,300,000 = 1.04 trillion |
| SAM | Dhaka and Chattogram metro, 20 percent | 160,000 | 208 billion |
| SOM | 5 percent of SAM in 3 years | 8,000 | 10.4 billion |

SOM revenue at 1.5 percent commission = 10.4 billion x 0.015 = BDT 156 million per year. Sanity check: current 4,000 shops are half of 8,000, so the goal is a doubling, plausible over 3 years. The analysis tells the team the business is attractive only if shop count and order frequency can reach SOM; a SOM of 800 shops would yield BDT 15.6 million, too small to support the team, so scale is the key risk.

## 4. Pitfalls
- **"If we get 1 percent of a huge market..."** Top-down fantasies are not plans; build bottom-up.
- **Ignoring the status quo.** Your biggest competitor is often the phone call.
- **Copying competitor features.** Understand the job first.
- **Treating assumptions as facts.** Label and test them.
- **One-time analysis.** Revisit when the market moves.

## 5. Try It
Compute SOM revenue if SOM is 6,000 shops, annual GMV per shop is BDT 1,300,000 and commission 1.2 percent.

<details><summary>Answer</summary>

GMV = 6,000 x 1,300,000 = 7.8 billion; revenue = 7.8 billion x 0.012 = BDT 93.6 million.
</details>

## 6. Recall
Q: TAM, SAM, SOM: what is each?
A: Total possible market, the part you can serve, and the part you can realistically win.

Q: Why prefer bottom-up sizing?
A: It is built from countable customers and values, so it is more credible than percentages of big numbers.

Q: Who is the "status quo" competitor?
A: The existing way customers solve the job, such as phone ordering.

Q: Name three marketplace moats.
A: Liquidity, data and integrations (also brand trust).

@@ 3 | TOPIC | Value Proposition, Positioning and the Lean Canvas | Stating why customers choose you and testing the business model on one page | SHOULD
# Value Proposition, Positioning and the Lean Canvas

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
A shopkeeper puts a sign over the door: "Fresh fish, cheapest in the market, home delivery". It tells the passer-by who it is for, what is special and why to come inside. The value proposition is that sign, and the lean canvas is the whole shop's business plan on one sheet.

## 2. How It Works
**Value proposition:** for [target customer] who [need], our [product] is a [category] that [key benefit]; unlike [alternative], we [differentiator].

**Value proposition canvas:** customer jobs, pains, gains versus the product's pain relievers and gain creators; check the fit.

**Positioning** has five parts: target, frame of reference (what category), points of difference, reasons to believe (evidence), and the one-sentence promise.

**Lean canvas** (nine boxes on one page): 1) Problem, 2) Customer segments, 3) Unique value proposition, 4) Solution, 5) Channels, 6) Revenue streams, 7) Cost structure, 8) Key metrics, 9) Unfair advantage. Early adopters and existing alternatives are noted. Fill in order: problem, segment, value proposition, solution, then the rest. Treat each box as a hypothesis.

**Evidence ladder for hypotheses:** opinion, interview statement, behaviour in a test, paid commitment. Higher rungs need more weight.

**Messaging for two sides:** retailer promise (restock in a minute with trusted prices) and distributor promise (clean orders, faster payment).

```mermaid
mindmap
  root((ShopSetu lean canvas))
    Problem
      Slow phone ordering
      Price surprises
      Re-keying orders
    Segments
      Grocery and pharmacy shops
      Mid-size distributors
    Value
      Restock in a minute
      Trusted prices
    Revenue
      Commission
      Payment fees
      Credit margin
    Metrics
      Weekly ordering retailers
      GMV
```

## 3. Worked Example
Value proposition statements:

- **Retailer:** "For small shop owners who lose sales when shelves empty, ShopSetu is an ordering app that restocks your usual items in one minute at the price you saw. Unlike phone calls, you see prices and delivery time before you confirm."
- **Distributor:** "For distributors whose reps waste time taking orders, ShopSetu delivers clean, priced orders straight into your system, so reps can sell and clerks stop re-keying."

Evidence ladder for "retailers trust the price list": interviews (5 of 8 had price surprises, medium evidence); a test where 10 shops order with live prices and report disputes (behaviour); a distributor pays a monthly fee for the live price-list feature (commitment). Currently at rung 2. The next test: 10 distributors offered a BDT 3,000 monthly tier; success if 4 sign. Break-even logic: the cost of building the live price-list integration is BDT 6 million; with 40 distributors at BDT 3,000 per month the annual revenue is 40 x 3,000 x 12 = BDT 1.44 million, payback over about 4.2 years on that stream alone, so it must also drive order volume to justify.

## 4. Pitfalls
- **Features instead of benefits.** Say what changes for the customer.
- **One proposition for two sides.** Write one for each.
- **A canvas filled once and filed.** Update with evidence.
- **Claims without proof.** Add reasons to believe.
- **"Everyone" as the segment.** Pick a beachhead segment.

## 5. Try It
Write a one-sentence value proposition for an internal ERP self-service reporting tool.

<details><summary>Answer</summary>

"For finance managers who wait days for reports, the self-service tool provides up-to-date dashboards in one click, unlike requesting extracts from IT."
</details>

## 6. Recall
Q: Name the nine boxes of a lean canvas.
A: Problem, segments, unique value proposition, solution, channels, revenue, costs, key metrics, unfair advantage.

Q: Why write separate value propositions for a two-sided product?
A: Each side has different jobs, pains and gains.

Q: What is a beachhead segment?
A: The narrow first customer group you target to win before expanding.

Q: What stronger evidence than interview opinions can you collect?
A: Behaviour in a test or a paid commitment.

@@ 3 | TOPIC | Business Model and Pricing | Revenue models, pricing metrics and unit logic for a marketplace | SHOULD
# Business Model and Pricing

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
A tea stall can charge by the cup or sell a monthly pass. A market organiser can charge stall rent or take a cut of each sale. Pricing is choosing what you charge for and how, so that customers feel it is fair and you stay in business.

## 2. How It Works
**Revenue models:**

| Model | Description | Fit |
|---|---|---|
| Commission | Percentage of transaction | Aligns with value; marketplaces |
| Subscription | Fixed fee per period | Predictable; SaaS tools |
| Usage-based | Per order, API call | Scales with use |
| Freemium | Free base plus paid tier | Growth, but needs conversion |
| Transaction and payment fee | Fee on payments | Payments products |
| Financing margin | Interest or fee on credit | Needs risk management and licences (verify regulation) |
| Advertising | Brands pay for visibility | Needs large traffic |

**Pricing principles:**
1. **Price to value** (what the customer gains), not cost plus.
2. **Choose a pricing metric** that grows with the customer's benefit (orders, GMV, seats).
3. **Simple and predictable.**
4. **Test with real customers** (willingness to pay interviews, A/B on new users, pilot offers).
5. **Consider competitive anchors** and the cost of switching.

**Two-sided pricing:** charge the side with less price sensitivity or more value; subsidise the side that brings liquidity. ShopSetu typically keeps retailers free and charges distributors.

**Break-even between models:** commission versus subscription break-even GMV:

$$\text{GMV}_{\text{break-even}} = \frac{\text{subscription fee}}{\text{commission rate}}$$

**Unit economics link:** price must exceed cost to serve plus acquisition cost over the customer's lifetime (see the metrics phase).

**Regulation:** payments and lending in Bangladesh are regulated (Bangladesh Bank rules and licences; verify current requirements before designing fees or credit).

```mermaid
pie title ShopSetu target revenue mix in year 3 (illustrative)
    "Commission" : 60
    "Payment fees" : 25
    "Credit margin" : 10
    "Subscriptions" : 5
```

## 3. Worked Example
Commission versus subscription for a typical distributor on ShopSetu.

Assume the distributor receives BDT 3,680,000 of GMV a month through the app (illustrative).

- Commission at 1.5 percent = BDT 55,200 a month.
- Subscription tier at BDT 3,000 a month.
- Break-even GMV = 3,000 / 0.015 = BDT 200,000 a month.

For a small distributor with BDT 150,000 GMV, commission yields BDT 2,250, below the subscription; for one with BDT 3.68 million, commission yields BDT 55,200, 18 times the subscription. A hybrid model fits: free for first 3 months, then 1.5 percent capped at BDT 25,000 a month. Cap effect: the distributor at BDT 3.68 million pays 25,000 instead of 55,200 (a 54.7 percent reduction); revenue per distributor falls but retention rises. Whether the cap is wise depends on churn data: if the cap reduces annual churn from 20 to 10 percent for large distributors, it may pay for itself.

## 4. Pitfalls
- **Cost-plus pricing.** Customers pay for value, not for your cost.
- **Charging the side you need for liquidity.** Subsidise the scarce side first.
- **Complex price lists.** Simplicity sells.
- **Ignoring regulation.** Payment and credit features need compliance review.
- **Never testing price.** Run pilots and read the data.

## 5. Try It
A subscription is BDT 5,000 a month and commission is 2 percent. Find the break-even monthly GMV.

<details><summary>Answer</summary>

5,000 / 0.02 = BDT 250,000 per month.
</details>

## 6. Recall
Q: What does "price to value" mean?
A: Setting prices based on the benefit to the customer, not on your cost.

Q: How do you find the break-even between subscription and commission?
A: Divide the subscription fee by the commission rate.

Q: In a two-sided market, which side is subsidised?
A: The side whose presence attracts the other and who is more price sensitive.

Q: Why check regulation before offering credit?
A: Lending and payment services require licences and compliance in Bangladesh.
