@@ 1 | MODULE | Phase 8 — Professional Excellence | Communication, soft skills, governance and ethics |
# Phase 8: Professional Excellence

Technical skill gets you a BI job; this phase is what makes your work change decisions. An analysis nobody understands, a dashboard nobody trusts, or a report built on data you were not allowed to use, all have the same value: zero, or worse.

Five sections:

1. **Communication & Storytelling**: structure findings as a story, design slides and dashboards, write executive summaries.
2. **Soft Skills**: business acumen, critical thinking, project, change and stakeholder management.
3. **Data Governance & Ethics**: use data fairly, track where it came from, recognise and reduce bias.
4. **Privacy**: the two laws most BI teams meet first, GDPR (EU/UK) and CCPA as amended by CPRA (California).
5. **Data Quality**: six dimensions you check before anyone sees a number.

The running example is still **ShopLite**, the online home-goods store. You will write its executive summary, design its sales dashboard, handle a GDPR deletion request and run data-quality checks on its `orders` table.

Legal content here is a learning summary, not legal advice. Privacy rules change often; anything marked "(verify current rules)" should be checked against the regulator's current guidance.

@@ 2 | MODULE | Communication & Storytelling | Turn analysis into decisions | MUST
# Communication & Storytelling

An insight only has value when someone acts on it. Communication is the last mile of every analysis, and it is where many analysts lose the room: too many charts, the conclusion on slide 14, numbers without a "so what".

**Shared analogy: a news article.** The headline gives the main point, the first paragraph gives the key facts, and the detail follows for those who want it. Busy readers can stop at any point and still know what matters.

The four topics apply that idea to different formats. **Storytelling Framework** gives the structure (context, conflict, resolution; the pyramid principle). **Presentation Design** turns it into slides. **Dashboard Design** applies it to a screen people check every day. **Writing Executive Summaries** compresses it into one page a director reads in two minutes.

@@ 3 | TOPIC | Storytelling Framework |  | MUST
# Storytelling Framework

## 1. In Simple Words
**Analogy: a film trailer.** In two minutes it sets the scene (who, where), shows the conflict (something is wrong), and hints at the resolution (why you should care). It never shows every scene in order.

| Film trailer | Data story |
|---|---|
| Setting | Context: what the audience already knows |
| Conflict | Complication: the change, problem or opportunity in the data |
| Resolution | Recommendation and next step |
| Leaving out most scenes | Leaving out most of your analysis |

A data story is a short, ordered argument that takes an audience from what they know to a decision. The data is the evidence, not the plot.

## 2. How It Works
**Start with three questions**
1. Who is the audience and what do they already know?
2. What do I want them to know or do after this?
3. What is the one main point? Write it as a full sentence ("Free shipping over $50 would add about 4% revenue at a small margin cost"), not a topic ("Shipping analysis").

**Two common structures**

| Structure | Shape | Best for |
|---|---|---|
| Situation, Complication, Resolution (SCR) | Context → what changed → what to do | Problems and opportunities |
| Pyramid principle | Main point first → 3 supporting arguments → evidence under each | Busy executives, written reports |
| Narrative arc | Build-up → turning point → recommendation | Workshops, longer talks |

**The "big idea" test**: can you say the main point in one sentence, with a point of view and something at stake? If not, the analysis is not finished.

**Choosing evidence**: keep only charts that support the main point or answer a predictable objection. Move the rest to an appendix.

**Make numbers meaningful**
- Compare: "up 15% on last Q4" beats "167k".
- Translate: "about 1,100 extra orders a year" beats "0.7 percentage point lift".
- Round: "about 4%" in speech, exact numbers in the appendix.

**Ending**: a story ends with a clear ask: decision, owner, deadline.

## 3. Worked Example
ShopLite's head of e-commerce asks why Q3 revenue missed target.

**Weak version** (chronological): "We pulled the data, here's revenue by month, here's by channel, here's by category, here's the funnel..." The answer appears on slide 9.

**SCR version**
- **Situation**: Q3 revenue was 97k, 6% under the 103k target, while traffic was on plan.
- **Complication**: conversion on the app fell from 5.4% to 4.1% after the 14 July app release. Web conversion was flat. App checkout errors tripled the same week.
- **Resolution**: fix the payment bug in the app (engineering estimate: 3 days). If app conversion returns to 5.4%, the funnel model suggests about 5k a month recovered. Decision needed today: prioritise the fix over the planned wishlist feature.

Three charts support it: conversion by platform with the release date marked, checkout error count by day, and recovered revenue under two scenarios. Everything else goes in an appendix.

## 4. Pitfalls
- **Telling the analysis journey.** The audience wants the destination. Put the answer first.
- **No main point.** Twelve "interesting" facts are not a story. Find the one sentence.
- **Hiding uncertainty.** Say "likely" or give a range when that is the truth; it builds trust.
- **Story before data.** Choosing a narrative and then cherry-picking charts is misleading. Let the data decide the story, then tell it clearly.
- **Same story for every audience.** Executives want the decision; the data team wants the method. Adjust depth, not truth.

## 5. Try It
1. Rewrite "Analysis of marketing spend by channel" as a main-point sentence, using any plausible ShopLite finding.
2. Put these in SCR order: "Pause paid social for two weeks and test", "Paid social cost per order doubled since May", "Marketing spend is 18% of revenue".

<details><summary>Answer</summary>

1. Example: "Paid search returns $3.10 per dollar spent versus $1.20 for paid social, so moving 20% of social budget to search should lift revenue at the same cost."
2. Situation: spend is 18% of revenue. Complication: social cost per order doubled. Resolution: pause and test.
</details>

## 6. Recall
Q: What are the three parts of the SCR framework?
A: Situation (shared context), Complication (what changed or the problem) and Resolution (what to do).

Q: What is the pyramid principle?
A: Start with the main conclusion, then give a few supporting arguments, each backed by evidence.

Q: What makes a good "big idea" sentence?
A: It is one complete sentence with a point of view and something at stake for the audience.

Q: Where should charts that don't support the main point go?
A: In an appendix, available for questions but out of the main story.

@@ 3 | TOPIC | Presentation Design |  | MUST
# Presentation Design

## 1. In Simple Words
**Analogy: road signs.** A driver passing at speed reads one clear message per sign, in big type, with nothing extra. A sign covered in small text is ignored or causes a crash.

| Road sign | Slide |
|---|---|
| One message per sign | One point per slide |
| Big readable text | Action title, large labels |
| Familiar shapes and colours | Consistent layout and colour meaning |
| Seen in seconds | Understood in about 5 seconds |

A good slide is a single claim with the minimum evidence to support it. The slide supports the speaker; it is not the document.

## 2. How It Works
**Action titles**: the title states the conclusion. "App conversion fell 1.3 points after the July release" instead of "Conversion by platform". Read only the titles in order and you should get the whole story (the "ghost deck" test).

**Slide anatomy**
- Title: the claim, one or two lines.
- Body: one chart or a simple table that proves it.
- Annotation: a label or arrow on the exact point that matters.
- Source and date in small text at the bottom.

**Chart choices on slides**

| Message | Chart |
|---|---|
| Change over time | Line |
| Compare categories | Horizontal bar, sorted |
| Part of a whole (few parts) | Stacked bar or a single highlighted bar |
| Before vs after | Slope chart or two bars |
| One big number | Big number with a comparison |

**Declutter**: remove gridlines, borders, 3D effects, legends you can replace with direct labels, and decimals nobody needs.

**Use colour on purpose**: grey for context, one accent colour for the point. Keep colours consistent across slides (app = the same colour everywhere). Check contrast and avoid relying on red vs green alone.

**Deck structure**
1. Title slide with the main point.
2. Executive summary slide (often the only one some people read).
3. 3–6 evidence slides.
4. Recommendation and next steps.
5. Appendix: method, definitions, extra cuts.

**Live vs read-ahead decks**: a deck presented live can be sparse. A deck emailed to be read alone needs more text, closer to a written memo.

## 3. Worked Example
Before and after for one ShopLite slide.

**Before**
- Title: "Q3 Conversion Analysis"
- A clustered 3D column chart with 12 months × 2 platforms, a legend, gridlines and values on every bar.
- Bullet text underneath repeating the chart.

**After**
- Title: "App conversion fell from 5.4% to 4.1% after the 14 July release; web stayed flat"
- A two-line chart, July–September by week: web in grey, app in the accent colour.
- A vertical dashed line at 14 July labelled "App v3.2 release".
- Direct labels at line ends ("App 4.1%", "Web 5.3%"); no legend, light axis, no gridlines.
- Footer: "Source: ShopLite warehouse, fct_sessions, completed orders. Pulled 2 Oct 2025."

The audience gets the point before you speak, and your talk adds the why and the ask.

## 4. Pitfalls
- **Topic titles.** "Revenue by channel" makes the audience do the analysis. Write the conclusion.
- **Reading the slide aloud.** If the text is all there, the speaker is redundant. Keep slides sparse and talk around them.
- **Too many charts per slide.** One chart, one point. Split dense slides.
- **Inconsistent scales.** Two charts side by side with different y-axes invite false comparisons. Use shared scales or say clearly they differ.
- **Truncated bar axes.** Bars must start at zero, or small differences look huge.

## 5. Try It
1. Write an action title for a chart showing paid search ROAS of 3.1 vs paid social 1.2.
2. List three things you would remove from a default spreadsheet chart before putting it on a slide.

<details><summary>Answer</summary>

1. "Paid search returns $3.10 per dollar, over 2.5 times paid social."
2. Any three of: gridlines, legend (use direct labels), border, 3D effect, excess decimals, default colours, chart title that repeats the slide title.
</details>

## 6. Recall
Q: What is an action title?
A: A slide title that states the conclusion of the slide instead of naming its topic.

Q: What is the ghost deck test?
A: Reading only the slide titles in order; they should tell the full story on their own.

Q: How should colour be used on a slide chart?
A: Grey for context and one accent colour for the point, used consistently across the deck.

Q: How does a read-ahead deck differ from a live deck?
A: A read-ahead deck must stand alone, so it carries more explanatory text than one supported by a speaker.

@@ 3 | TOPIC | Dashboard Design |  | MUST
# Dashboard Design

## 1. In Simple Words
**Analogy: a car dashboard.** Speed is big and central, fuel and temperature are smaller, warning lights appear only when something is wrong. You glance at it in a second while driving; the detailed engine diagnostics live elsewhere.

| Car dashboard | BI dashboard |
|---|---|
| Speedometer front and centre | Top KPIs in the top-left |
| Fuel gauge with an "empty" zone | KPI with target or threshold |
| Warning light | Conditional highlight or alert |
| Mechanic's diagnostic tool | Drill-through or detail report |

A dashboard is a screen of visuals that lets a specific audience monitor a few metrics and spot what needs attention, at a glance and repeatedly.

## 2. How It Works
**Design steps**
1. **Audience and purpose**: who opens it, how often, and what decision follows? Executive daily check, operational monitoring, or analytical exploration.
2. **Questions, then metrics**: list 3–7 questions it must answer; choose one metric per question with a clear definition.
3. **Layout**: most important at top-left (people scan in an F or Z pattern). KPI cards on top, trends in the middle, breakdowns and detail at the bottom.
4. **Context for every number**: vs target, vs last period, vs same period last year.
5. **Interactivity**: a few global filters (date, channel, country), drill-down from summary to detail.
6. **Test with users**: watch someone use it; fix what confuses them.

**Dashboard types**

| Type | Audience | Refresh | Example |
|---|---|---|---|
| Strategic | Executives | Daily/weekly | Revenue, margin, active customers vs plan |
| Operational | Team leads | Near real time | Orders stuck in fulfilment, stock-outs |
| Analytical | Analysts | On demand | Funnel by segment with many filters |

**Visual rules**
- 5–9 visuals per page; split into tabs or pages if you need more.
- Consistent colours (one colour per channel everywhere), number formats and date ranges.
- Avoid pie charts with many slices, gauges that waste space and dual axes that mislead.
- Show the data refresh time and a link to metric definitions.
- Accessibility: sufficient contrast, colour-blind-safe palette, text alternatives, keyboard use where the tool supports it.

**Performance**: slow dashboards are abandoned. Pre-aggregate in the warehouse, limit visuals, and avoid high-cardinality filters on huge tables.

## 3. Worked Example
**ShopLite Daily Sales dashboard** for the e-commerce leadership team (checked each morning).

Questions: Are we on track for the month? Which channel is driving the change? Is conversion healthy? Which categories are moving?

Layout (one page, 16:9):

| Row | Content |
|---|---|
| Top: 4 KPI cards | Month-to-date revenue vs target (98.2k of 120k, 82%, on pace), orders, AOV, conversion; each with a small arrow vs last year |
| Middle left | Line: daily revenue this month vs same days last year, 7-day moving average |
| Middle right | Bar: revenue by channel vs last month, sorted |
| Bottom left | Table: top 10 categories with revenue, change %, margin %, conditional colour on change |
| Bottom right | Funnel: sessions → product views → add to cart → checkout → orders |
| Footer | "Data refreshed 06:00 UTC. Revenue = completed orders, excl. tax and shipping. Definitions: link." |

Filters: date range, channel, country. Clicking a category opens a product-level detail page.

## 4. Pitfalls
- **Everything on one page.** 25 charts means nothing stands out. Cut to what drives decisions.
- **Numbers without context.** "Revenue 98.2k" is meaningless alone. Add target, prior period or trend.
- **Undefined metrics.** If sales and finance disagree on "revenue", the dashboard loses trust. Link definitions.
- **Decoration over clarity.** Gauges, 3D and heavy colour slow reading. Prefer bars, lines and tables.
- **Built and forgotten.** Track usage; retire dashboards nobody opens.

## 5. Try It
1. Sketch the KPI row for a ShopLite marketing dashboard. Which four metrics and what comparison for each?
2. A user says "I can't tell if 4.8% conversion is good." What do you add?

<details><summary>Answer</summary>

1. Example: spend (vs budget), revenue attributed (vs last month), ROAS (vs target), new customers (vs last year), each with a direction arrow.
2. Context: target or benchmark line, last period and last year's value, and a trend sparkline.
</details>

## 6. Recall
Q: Where should the most important metric go on a dashboard?
A: The top-left, because users scan from there first.

Q: What are the three main dashboard types?
A: Strategic for executives, operational for monitoring daily work, and analytical for exploration.

Q: Why does every KPI need context?
A: A number alone cannot be judged; comparing to a target, prior period or trend shows whether it is good or bad.

Q: Name two ways to keep a dashboard fast.
A: Pre-aggregate data in the warehouse and limit the number of visuals and high-cardinality filters.

@@ 3 | TOPIC | Writing Executive Summaries |  | MUST
# Writing Executive Summaries

## 1. In Simple Words
**Analogy: a doctor's note to your employer.** It doesn't list every test. It says what is wrong, what it means for work, and when you'll be back. The full medical file exists if needed.

| Doctor's note | Executive summary |
|---|---|
| Diagnosis in one line | Bottom line up front |
| Impact on work | Business impact in money, customers or risk |
| Return date | Recommendation, owner and deadline |
| Medical file elsewhere | Full analysis in the appendix |

An executive summary is a short, standalone piece of writing (often half a page to one page) that tells a senior reader the conclusion, why it matters and what to decide, without reading anything else.

## 2. How It Works
**BLUF: bottom line up front.** The first sentence carries the main point and, if needed, the ask.

**A reliable template**
1. **Headline** (1 sentence): the finding and its size.
2. **Why it matters** (1–2 sentences): money, customers, risk, time.
3. **Key evidence** (3 bullets max): the numbers that support it, each with a comparison.
4. **Recommendation** (1–3 bullets): action, owner, date, expected effect.
5. **Risks and confidence** (1–2 sentences): what could make this wrong.
6. **Pointer**: where the details are.

**Writing rules**
- Plain words, active voice, short sentences.
- Numbers rounded and compared ("up 15% on last year").
- No jargon (write "customers who came back" not "M1 retention" unless the reader uses that term).
- Every sentence earns its place: if removing it changes nothing, remove it.
- Bold the decision, not random words.

**Length guide**: a director should finish it in about two minutes. If it runs past one page, cut evidence, not the conclusion.

**Checklist before sending**: Can the reader act on it without asking a question? Are all numbers consistent with the dashboard? Is the decision date clear?

## 3. Worked Example
**ShopLite: Q3 revenue shortfall, executive summary**

**Q3 revenue was 97k, 6% below target, almost entirely because an app checkout bug cut app conversion from 5.4% to 4.1% after the 14 July release.**

Why it matters: the app is 40% of orders. If unfixed, Q4 (our biggest quarter) could miss by about 15k.

Evidence:
- Web conversion was flat at 5.3%; traffic on both platforms was on plan.
- App payment errors rose from about 40 to 130 a week starting 14 July.
- Customers who hit an error rarely retried; most never completed an order that week.

Recommendation:
- **Prioritise the app payment fix this sprint** (owner: mobile lead; engineering estimate 3 days).
- Add a checkout error-rate alert to the daily dashboard (owner: BI; by 15 Oct).

Confidence and risks: high that the bug caused most of the drop (timing and platform match exactly). Recovery estimate assumes conversion returns to the pre-release level.

Details: Q3 performance deck, appendix A (method and funnel tables).

## 4. Pitfalls
- **Burying the conclusion.** Starting with "This report analyses..." wastes the most-read sentence. Lead with the finding.
- **Methodology first.** Executives trust the method if the conclusion is clear; put method in the appendix.
- **No ask.** A summary without a recommendation is a status update. Say what you need.
- **Vague numbers.** "Significant drop" means nothing. Give the size and comparison.
- **Inconsistent figures.** If the summary says 97k and the dashboard says 96.4k, explain the definition or fix it.

## 5. Try It
1. Rewrite as a BLUF sentence: "This document reviews the results of the free-shipping test run from 1 to 28 September across web and app."
2. Cut this to one bullet: "We looked at a lot of channels and it seems paid social has become much more expensive, possibly double, over the past several months."

<details><summary>Answer</summary>

1. Example: "Free shipping over $50 raised conversion by 0.6 points with no drop in margin per order; we recommend rolling it out to all customers in October."
2. "Paid social cost per order doubled since May (from $14 to $28)." (Figures illustrative.)
</details>

## 6. Recall
Q: What does BLUF stand for?
A: Bottom line up front: the main point goes in the first sentence.

Q: Name the core parts of an executive summary.
A: Headline finding, why it matters, key evidence, recommendation with owner and date, risks, and a pointer to details.

Q: Where does methodology belong?
A: In an appendix or the full report, not in the executive summary.

Q: What is the difference between a summary and a status update?
A: A summary leads to a recommendation or decision; a status update only reports facts.

@@ 2 | MODULE | Soft Skills |  | SHOULD
# Soft Skills

BI analysts sit between data and decisions, so most of the job is working with people: understanding what the business needs, questioning assumptions, delivering on time, helping teams adopt new tools and keeping stakeholders aligned.

**Shared analogy: a translator at a negotiation.** Fluency in both languages (data and business) is the starting point, but the good translator also reads the room, clarifies what each side really means and keeps the conversation moving.

Five topics: **Business Acumen** (how the company makes money and what its metrics mean), **Critical Thinking** (questioning data and conclusions), **Project Management** (scoping and delivering analysis work), **Change Management** (getting people to actually use what you build) and **Stakeholder Management** (mapping, aligning and communicating with the people who care). These skills often decide promotions more than technical depth.

@@ 3 | TOPIC | Business Acumen |  | SHOULD
# Business Acumen

## 1. In Simple Words
**Analogy: knowing how a lemonade stand makes money.** You know the price per cup, what lemons and sugar cost, how many cups you sell on hot days, and that a cheaper price only helps if enough extra people buy. That understanding tells you which numbers matter.

| Lemonade stand | Business acumen |
|---|---|
| Price per cup, cups sold | Revenue drivers |
| Lemons, sugar, cups | Cost of goods |
| Hot days | Seasonality and external factors |
| "Will a discount pay off?" | Trade-off judgement |

Business acumen is understanding how your company creates value and makes money, so that your analysis answers the questions that move the business, in its language.

## 2. How It Works
**Know the business model**: for ShopLite (e-commerce): attract visitors → convert to buyers → maximise basket and margin → bring them back.

**Revenue tree** (decompose a metric into drivers):
`Revenue = Sessions × Conversion rate × Average order value`
`Gross profit = Revenue − Cost of goods sold`
`Contribution = Gross profit − shipping − payment fees − marketing`

**Core e-commerce metrics**

| Metric | Formula | Why it matters |
|---|---|---|
| AOV | Revenue / orders | Basket size |
| Conversion rate | Orders / sessions | Funnel efficiency |
| Gross margin % | (Revenue − COGS) / Revenue | Profitability of what you sell |
| CAC | Marketing spend / new customers | Cost to acquire |
| LTV | Expected gross profit per customer over their life | Value of a customer |
| LTV:CAC | LTV / CAC | Whether growth is sustainable |
| ROAS | Revenue / ad spend | Ad efficiency (not profit) |
| Repeat rate | Customers with 2+ orders / all customers | Loyalty |

**How to build acumen**
- Read the company's strategy, annual plan or earnings reports (for public companies).
- Learn the P&L: revenue, COGS, gross margin, operating costs, operating profit.
- Ask stakeholders "what decision will this help you make?" and "what does success look like this quarter?"
- Follow the industry: competitors, seasonality, regulation.
- Sit in on sales, support or warehouse work if you can.

**Translate findings into business impact**: money, customers, time or risk. "Conversion +0.5 points ≈ 600 extra orders a month ≈ 50k revenue a month at current AOV."

## 3. Worked Example
Marketing asks ShopLite BI: "Should we offer 10% off all orders next month?"

Without acumen: run a query showing the last discount raised orders 20%. "Yes!"

With acumen, build the trade-off. Suppose AOV is $80, gross margin 45% (so gross profit $36 per order), and a typical month has 3,000 orders.
- Without discount: 3,000 × $36 = $108,000 gross profit.
- With 10% off: price drops $8, gross profit per order drops to $28.
- Break-even orders = 108,000 / 28 ≈ 3,857, so orders must rise about 29% just to stand still.
- Last discount raised orders 20%, and some of those were purchases pulled forward from the next month.

Recommendation: a blanket 10% discount likely loses money. Test a targeted offer (lapsed customers only, or free shipping over $60) instead.

## 4. Pitfalls
- **Optimising a vanity metric.** More sessions or clicks don't matter if revenue and margin don't follow. Tie metrics to profit.
- **Revenue without margin.** A sale that boosts revenue can destroy profit. Always check the margin effect.
- **Ignoring time effects.** Promotions pull demand forward; look at the weeks after.
- **Using jargon the business doesn't.** Say "customers who came back", not "M3 retention cohort delta", unless they use those words.
- **Analysis without a decision.** Ask what decision the work supports before starting.

## 5. Try It
1. Sessions 100,000, conversion 3%, AOV $80. What is revenue? What if conversion rises to 3.3%?
2. CAC is $40 and expected gross profit per customer over their lifetime is $100. Is acquisition healthy?

<details><summary>Answer</summary>

1. 100,000 × 0.03 × 80 = $240,000. At 3.3%: $264,000 (+$24,000).
2. LTV:CAC = 2.5. Positive but below the common 3:1 rule of thumb; check payback time and whether LTV is measured on gross profit.
</details>

## 6. Recall
Q: What is business acumen for a BI analyst?
A: Understanding how the company makes money, so analysis targets the decisions and metrics that matter.

Q: How can revenue be decomposed for an online store?
A: Revenue equals sessions times conversion rate times average order value.

Q: Why is ROAS not a profit measure?
A: It compares revenue to ad spend and ignores cost of goods, shipping and other costs.

Q: What question should you ask before starting any analysis?
A: What decision will this help you make?

@@ 3 | TOPIC | Critical Thinking |  | SHOULD
# Critical Thinking

## 1. In Simple Words
**Analogy: a detective at a crime scene.** The obvious suspect is not always guilty. The detective checks alibis, looks for evidence that would disprove the theory, and considers other explanations before naming anyone.

| Detective | Analyst |
|---|---|
| Obvious suspect | First explanation of a metric change |
| Checking alibis | Checking data quality and definitions |
| Other suspects | Alternative explanations |
| Evidence that clears someone | Disconfirming evidence |

Critical thinking is questioning data, assumptions and conclusions systematically before accepting them, including your own.

## 2. How It Works
**Questions to ask about any number**
1. Where does it come from, and is the data complete and fresh?
2. How is it defined? (Revenue gross or net? Including cancelled orders?)
3. Compared to what? (Last week, last year, target?)
4. Is the change bigger than normal noise?
5. What else changed at the same time?
6. What would I expect to see if my explanation were wrong?

**Common reasoning traps**

| Trap | What it looks like | Antidote |
|---|---|---|
| Correlation vs causation | "Customers using the app spend more, so push everyone to the app" | Look for confounders; run an experiment |
| Confirmation bias | Only looking for data that supports your first idea | Actively seek disconfirming evidence |
| Survivorship bias | Studying only customers still active | Include those who left |
| Simpson's paradox | A trend reverses when data is split by group | Check key segments |
| Base-rate neglect | "Conversion doubled!" from 2 to 4 orders | Show absolute numbers and sample size |
| Regression to the mean | A record week is followed by a "decline" | Compare to the long-run average |

**Structured approach to "why did the metric change?"**
1. Confirm the change is real (data pipeline, tracking, definitions).
2. Decompose the metric (sessions × conversion × AOV).
3. Segment (channel, device, country, new vs returning).
4. Check the timeline of internal events (releases, campaigns, price changes) and external events (holidays, competitor sales, outages).
5. Form hypotheses, test each against data, and state your confidence.

## 3. Worked Example
**Simpson's paradox at ShopLite.** Conversion by platform for two months:

| | June orders / sessions | July orders / sessions |
|---|---|---|
| Web | 400 / 8,000 = 5.0% | 210 / 4,000 = 5.25% |
| App | 100 / 4,000 = 2.5% | 220 / 8,000 = 2.75% |
| **Total** | 500 / 12,000 = 4.17% | 430 / 12,000 = 3.58% |

Headline: "Conversion fell from 4.17% to 3.58%!" But both web and app conversion **rose**. The total fell because traffic shifted to the app, which converts lower. The right action is not "fix conversion" but "find out why traffic moved to the app (a campaign?) and improve app conversion".

## 4. Pitfalls
- **Stopping at the first explanation.** List at least two alternatives before concluding.
- **Trusting data you haven't checked.** Many "insights" are tracking bugs. Check the pipeline first.
- **Overconfidence.** State confidence and what would change your mind.
- **Criticism without alternatives.** Questioning is useful when it leads to a better answer; suggest how to test it.
- **Ignoring your own incentives.** If you built the feature, you want it to work. Ask a colleague to review.

## 5. Try It
1. A manager says "Customers who receive our newsletter spend 40% more, so let's email everyone more often." Give two alternative explanations.
2. Weekly orders hit a record 1,500 then fell to 1,250 next week (average 1,200). What is likely going on?

<details><summary>Answer</summary>

1. Self-selection: engaged customers are more likely to subscribe and already spend more. Survivorship or tenure: subscribers have been customers longer. Test causality with a randomised email-frequency experiment.
2. Regression to the mean: the record week was unusually high; 1,250 is still above average.
</details>

## 6. Recall
Q: What is Simpson's paradox?
A: A trend that appears in combined data reverses or disappears when the data is split into groups, often due to a change in mix.

Q: What is the first step when a metric changes unexpectedly?
A: Confirm the change is real by checking data quality, tracking and definitions.

Q: What is survivorship bias?
A: Drawing conclusions only from cases that "survived", such as active customers, while ignoring those that dropped out.

Q: How do you guard against confirmation bias?
A: Actively look for evidence that would disprove your explanation, and have someone else review it.

@@ 3 | TOPIC | Project Management |  | SHOULD
# Project Management

## 1. In Simple Words
**Analogy: planning a dinner party.** You decide the guest list and menu (scope), work backwards from serving time (schedule), shop and prep in order (tasks), and check whether guests have allergies before you cook (requirements). Changing the menu at 7 pm is expensive.

| Dinner party | Analytics project |
|---|---|
| Guest list and menu | Scope and requirements |
| Serving time | Deadline |
| Shopping, prepping, cooking | Task breakdown |
| Allergies | Constraints and data access |
| Last-minute menu change | Scope creep |

Project management for BI is scoping, planning and delivering analysis work so that the right thing arrives on time with no surprises.

## 2. How It Works
**Scope with a brief** (before writing any SQL)
- Business question and the decision it supports.
- Stakeholder and audience.
- Deliverable: one-off analysis, dashboard, data model.
- Definitions: metrics, filters, time range.
- Out of scope: what you will not do.
- Deadline and check-in dates.

**Common methods**

| Method | How it works | Fits |
|---|---|---|
| Waterfall | Requirements → build → test → deliver in sequence | Fixed, well-known requirements |
| Agile / Scrum | Short sprints (1–2 weeks), backlog, review each sprint | Evolving dashboards and data products |
| Kanban | Board with To do / Doing / Done, limit work in progress | Ad-hoc request queues |

**Prioritisation**: impact vs effort (do high-impact, low-effort first), or MoSCoW (Must, Should, Could, Won't).

**Estimating**: break work into tasks of a day or less; data access and cleaning usually take longest; add buffer for unknowns.

**The iron triangle**: scope, time and quality (or resources). If the deadline is fixed and scope grows, something else has to give. Make that trade-off explicit.

**Delivery habits**: share an early rough version (a "sketch" dashboard or first numbers) within days, not at the end; confirm definitions in writing; keep a decision log.

## 3. Worked Example
Request: "We need a customer retention dashboard."

**Brief (one page)**
- Question: Are customers acquired in 2025 coming back more or less than 2024 customers, and by channel?
- Decision: whether to shift budget towards channels with better-retaining customers.
- Audience: head of marketing, weekly.
- Deliverables: monthly cohort retention chart, repeat rate by acquisition channel, filters for country and segment.
- Definitions: active = completed order in the month; cohort = month of first completed order.
- Out of scope: predicting churn, email engagement data.
- Timeline: day 3 data check, day 6 mock-up review, day 10 launch.

**Task breakdown (Kanban)**

| Task | Estimate |
|---|---|
| Confirm access to `orders`, `customers` | 0.5 day |
| Build cohort model in dbt and test | 2 days |
| Validate numbers against finance repeat-rate figure | 1 day |
| Mock-up and review | 1 day |
| Build dashboard | 2 days |
| User testing, fixes, documentation | 1.5 days |

Midway, marketing asks to add email open rates. You reply: "That needs a new data source, about 3 more days. We can launch on day 10 without it and add it in the next sprint, or move launch to day 13. Which do you prefer?"

## 4. Pitfalls
- **Starting without a brief.** Vague asks produce rework. Write the question and definitions down first.
- **Silent scope creep.** Every addition has a cost. Name the trade-off and let the stakeholder choose.
- **Big-bang delivery.** Showing work only at the end risks building the wrong thing. Share early.
- **Underestimating data work.** Access, quality and definitions take longer than charts. Budget for them.
- **No definition of done.** Agree on what "finished" means: validated, documented, handed over.

## 5. Try It
1. Write the "out of scope" line for a "Why are refunds rising?" analysis.
2. Your deadline is fixed and two new requirements arrive. What three options do you offer?

<details><summary>Answer</summary>

1. Example: "Out of scope: fixing the refund process, analysing refunds before 2024, supplier-level root causes."
2. Drop or defer something else, extend the deadline, or add resources; or reduce quality/depth explicitly. Let the stakeholder choose.
</details>

## 6. Recall
Q: What goes into an analytics project brief?
A: The question and decision, audience, deliverable, metric definitions, out-of-scope items and timeline.

Q: What is scope creep?
A: Requirements growing during a project without matching changes to time or resources.

Q: When does Kanban suit BI work well?
A: For a steady queue of ad-hoc requests, with work-in-progress limits to avoid overload.

Q: Why share an early rough version?
A: It catches misunderstandings before you spend time building the wrong thing.

@@ 3 | TOPIC | Change Management |  | SHOULD
# Change Management

## 1. In Simple Words
**Analogy: moving house.** Even a better house is disruptive. People need to know why you're moving, what happens to their things, where the light switches are, and someone to help on moving day. Without that they keep driving to the old address.

| Moving house | Change management |
|---|---|
| Why we're moving | The case for change |
| Packing plan | Rollout plan |
| Showing where things are | Training and documentation |
| Driving to the old address | Users going back to the old spreadsheet |

Change management is the work of getting people to adopt a new tool, process or metric, not just delivering it. A dashboard nobody uses is a failed project, however good it is.

## 2. How It Works
**Why people resist**: the old way works for them, they don't trust the new numbers, they fear looking incompetent, or nobody explained what's in it for them.

**A popular model: ADKAR** (Prosci)

| Stage | Question | BI action |
|---|---|---|
| Awareness | Why is this changing? | Explain the problem with the old report |
| Desire | Why should I care? | Show what it saves or enables for them |
| Knowledge | How do I use it? | Training, short videos, guides |
| Ability | Can I do it in my real work? | Office hours, help in the first weeks |
| Reinforcement | Will it stick? | Retire the old report, celebrate wins, track usage |

**Kotter's 8 steps** is another well-known model (create urgency, build a coalition, form a vision ... anchor changes in culture), useful for larger organisational change.

**Practical tactics for BI**
- Involve future users early (requirements, mock-up reviews).
- Find champions in each team who help colleagues.
- Reconcile the new numbers with the old ones and explain differences before launch.
- Run old and new side by side briefly, then switch off the old.
- Measure adoption: weekly active viewers, exports, questions asked.

## 3. Worked Example
ShopLite replaces a manually emailed Excel sales report with a self-service dashboard.

**Plan**
- **Awareness** (week 1): head of e-commerce announces the change, explaining that the Excel report takes 6 hours a week to build and is often late or inconsistent with finance.
- **Desire**: show regional managers they get daily data instead of weekly, with their own filters.
- **Knowledge** (week 2): 30-minute demo, a one-page guide, a 3-minute screen recording.
- **Reconciliation**: a table showing last month's Excel numbers vs the dashboard; the 1.2% difference is explained (Excel included cancelled orders).
- **Ability** (weeks 2–4): twice-weekly drop-in sessions; a champion in each regional team.
- **Reinforcement** (week 5): Excel email stops; usage reviewed monthly; the dashboard is used in the weekly sales meeting.

Result to track: share of managers who opened the dashboard at least weekly, rising from 0 to a target of 80% within six weeks.

## 4. Pitfalls
- **"Build it and they will come."** Launch is the start. Plan adoption work.
- **Unexplained number differences.** One mismatch with the old report destroys trust. Reconcile and explain before launch.
- **Keeping the old way forever.** Parallel running without an end date means nobody switches. Set a cut-off.
- **Training once.** People forget. Offer guides, recordings and ongoing help.
- **Ignoring influential sceptics.** Win over the respected senior user early; others follow.

## 5. Try It
1. A sales manager says "I'll keep using my spreadsheet, I trust it." Which ADKAR stage is missing, and what do you do?
2. Name two metrics to measure dashboard adoption.

<details><summary>Answer</summary>

1. Desire, and often trust. Reconcile their spreadsheet with the dashboard together, show what they gain, and make them a champion if possible.
2. Weekly active viewers, views per user, share of target users active, number of exports or questions.
</details>

## 6. Recall
Q: What does ADKAR stand for?
A: Awareness, Desire, Knowledge, Ability and Reinforcement.

Q: Why reconcile a new dashboard with the old report before launch?
A: Unexplained differences destroy trust, so users go back to the old report.

Q: What is a champion in change management?
A: A respected user in a team who adopts early and helps colleagues switch.

Q: How do you know a BI change has stuck?
A: Usage metrics stay high after the old report is retired and the tool is used in real meetings.

@@ 3 | TOPIC | Stakeholder Management |  | SHOULD
# Stakeholder Management

## 1. In Simple Words
**Analogy: a wedding planner.** The couple decides, the parents pay and have opinions, the venue has rules, and guests just need to know where to be. The planner treats each differently, keeps them informed and handles conflicts before the big day.

| Wedding planner | BI analyst |
|---|---|
| The couple | Decision maker (sponsor) |
| Parents with opinions | Influential stakeholders |
| Venue rules | Data owners, IT, legal |
| Guests | People who just need updates |

Stakeholder management is identifying everyone affected by or influencing your work, understanding what each needs, and communicating with them so work is useful and surprises are avoided.

## 2. How It Works
**1. Identify** stakeholders: requesters, decision makers, data owners, engineers, end users, legal/compliance.

**2. Map by power and interest**

| | Low interest | High interest |
|---|---|---|
| **High power** | Keep satisfied (brief, occasional updates) | Manage closely (involve in key decisions) |
| **Low power** | Monitor (light touch) | Keep informed (regular updates) |

**3. Understand needs**: ask about goals, the decision they face, how they like to receive information (dashboard, email, meeting), and what success looks like.

**4. Plan communication**: who gets what, how often. For example, weekly 15-minute check-in with the sponsor; fortnightly email to the wider group.

**5. Handle conflict**: when two stakeholders want different definitions (sales counts revenue at order time, finance at shipment), bring them together with the options and consequences, and escalate to the metric owner if needed. Write the decision down.

**6. Manage expectations**: say no or "not now" with a reason and an alternative. Under-promise and over-deliver on dates.

**RACI** clarifies roles for a deliverable: Responsible (does the work), Accountable (signs off, one person), Consulted, Informed.

## 3. Worked Example
ShopLite BI is building a new "Revenue" metric definition for all dashboards.

**Stakeholder map**

| Stakeholder | Power / interest | Need | Approach |
|---|---|---|---|
| CFO | High / high | Revenue matches the accounts | Manage closely: review definition |
| Head of e-commerce | High / high | Daily view, includes pending orders | Manage closely |
| Marketing analysts | Low / high | Channel attribution | Keep informed |
| Data engineering | Medium / medium | Feasible pipeline | Consult on model |
| Warehouse team | Low / low | None directly | Monitor |

**Conflict**: e-commerce wants pending orders included, finance wants only completed, net of refunds. Resolution proposed by BI: two clearly named metrics, "Gross order value (incl. pending)" for operations and "Net revenue" (completed, minus refunds) as the official figure. CFO is Accountable for the definition (RACI); BI is Responsible for implementation.

**Communication**: decision note emailed to all, definitions added to the data catalogue, dashboards updated with a banner for two weeks.

## 4. Pitfalls
- **Only talking to the requester.** Others (finance, data owners) can block or overturn your work. Map everyone early.
- **Saying yes to everything.** Overcommitting leads to missed deadlines. Prioritise openly.
- **Surprising senior people.** Bad news delivered first in a big meeting damages trust. Brief them privately first.
- **Undocumented agreements.** Verbal decisions get forgotten. Follow up in writing.
- **Treating all stakeholders the same.** Match frequency and detail to power and interest.

## 5. Try It
1. Place these on the power/interest grid: the CEO who wants a monthly KPI pack; a customer-support lead who uses your refund dashboard daily.
2. Write a short reply declining an urgent ad-hoc request that would delay the CFO's report.

<details><summary>Answer</summary>

1. CEO: high power, medium-high interest, so keep satisfied or manage closely with concise updates. Support lead: low power, high interest, so keep informed.
2. Example: "I can't start this before Friday because I'm finishing the CFO's quarter-end report. I can send last month's version of these numbers today, or do the full cut on Monday. Which works better?"
</details>

## 6. Recall
Q: What are the four quadrants of a power-interest grid?
A: Manage closely, keep satisfied, keep informed and monitor.

Q: What does RACI stand for?
A: Responsible, Accountable, Consulted and Informed.

Q: How should you resolve two stakeholders wanting different metric definitions?
A: Bring them together with options and consequences, decide with the metric owner, and document it.

Q: Why brief senior stakeholders before a big meeting?
A: So they are not surprised by bad news in public, which protects trust.

@@ 2 | MODULE | Data Governance & Ethics |  | MUST
# Data Governance & Ethics

Governance is the set of rules, roles and processes that decide who may use which data, for what, and how its quality and history are tracked. Ethics asks the harder question: even when something is legal and possible, is it fair and right?

**Shared analogy: a public library.** It has rules on who may borrow what (access), a catalogue that records where every book came from (lineage), and librarians who make sure the collection doesn't only represent one point of view (bias).

Four topics: **Ethical Data Use** (purpose, consent, minimisation, transparency), **Data Lineage** (tracing data from source to dashboard), **Bias Recognition** and **Mitigation Strategies** (finding and reducing algorithmic bias). For a BI analyst these show up daily: deciding whether to join two datasets, explaining where a number came from, and checking whether a model or targeting rule treats groups unfairly.

@@ 3 | TOPIC | Ethical Data Use |  | MUST
# Ethical Data Use

## 1. In Simple Words
**Analogy: a house key given to a cat-sitter.** They may enter to feed the cat. They should not read your mail, invite friends round or make a copy of the key, even though they physically could.

| Cat-sitter's key | Data ethics |
|---|---|
| Permission to feed the cat | Purpose the data was collected for |
| Not reading your mail | Purpose limitation |
| Not copying the key | Not keeping or sharing more than needed |
| You know who has the key | Transparency |

Ethical data use means using data only in ways the people it describes would reasonably expect and accept, beyond what the law strictly requires.

## 2. How It Works
**Principles** (they overlap with privacy law, see *GDPR*, but apply everywhere)

| Principle | Meaning | ShopLite example |
|---|---|---|
| Purpose limitation | Use data for the reasons it was collected | Address collected for delivery is not sold to partners |
| Data minimisation | Use the least data needed | Analyse by country, not full address |
| Transparency | People know what you do with their data | Clear privacy notice |
| Fairness | No unjust harm or discrimination | Prices don't rise for people in poorer postcodes |
| Accountability | Someone is responsible and decisions are documented | Data owner signs off new uses |
| Security | Protect data from misuse | Role-based access, no customer exports to personal laptops |

**A practical ethics check before an analysis**
1. Would the customers be surprised or upset if they knew?
2. Could this harm a group, even unintentionally?
3. Do I need personal data at all, or would aggregated or pseudonymised data do?
4. Who could misuse the output, and how?
5. Would I be comfortable if this were reported in the news?

**Techniques**
- Aggregate (report counts, not people); suppress small groups (for example, hide cells under 10 customers).
- Pseudonymise (replace names and emails with IDs) for analysis; keep the key separate.
- Restrict access by role; log who queries sensitive tables.
- Set retention periods and delete data you no longer need.

**Gray areas**: inferring sensitive traits (pregnancy, health, religion) from purchases; combining datasets to re-identify people; dark patterns that push consent.

## 3. Worked Example
Marketing asks ShopLite BI: "Use purchase history to find customers who seem to be moving house or having a baby, and target them with offers."

**Ethics check**
- Surprise: customers did not expect purchase data to be used to infer life events; inferring pregnancy is widely seen as intrusive.
- Harm: wrong or unwanted inferences (miscarriage, someone else's purchase on a shared account) can cause real distress.
- Minimisation: the goal (relevant offers) can be met with less sensitive signals.

**Recommendation**
- Don't infer sensitive life events such as pregnancy or health.
- Offer category recommendations based on what customers actually browsed ("you looked at nursery lamps"), which is expected behaviour for a shop.
- Let customers set interests in their account (opt-in).
- Report campaign results in aggregate, suppressing segments under 10 customers.

Write the decision and reasoning down so the team can reuse it.

## 4. Pitfalls
- **"It's legal, so it's fine."** Laws set a minimum. Customers judge by expectations.
- **Collecting "just in case".** Extra data adds risk and cost. Collect what has a purpose.
- **Assuming pseudonymised means anonymous.** Joining enough attributes can re-identify people. Treat pseudonymised data as personal data.
- **Small cells in reports.** A segment of 3 customers in a small town can identify individuals. Suppress or group small cells.
- **No one owns the decision.** Escalate questionable uses to a data owner or privacy lead, and document.

## 5. Try It
1. Which principle is broken if delivery phone numbers are used for SMS marketing without consent?
2. Suggest a less intrusive way to measure "regional demand" than mapping individual customer addresses.

<details><summary>Answer</summary>

1. Purpose limitation (and, under laws like GDPR, it may lack a lawful basis or valid consent).
2. Aggregate orders by region or postcode area, suppressing areas with fewer than a threshold of customers.
</details>

## 6. Recall
Q: What is purpose limitation?
A: Using data only for the purposes it was collected for and that people would expect.

Q: What is data minimisation?
A: Using or collecting only the data needed for the task.

Q: Why suppress small cells in reports?
A: Very small groups can identify individuals, especially when combined with other attributes.

Q: Is pseudonymised data anonymous?
A: No; it can often be re-identified, so it should still be treated as personal data.

@@ 3 | TOPIC | Data Lineage |  | SHOULD
# Data Lineage

## 1. In Simple Words
**Analogy: a food supply chain label.** A good label tells you the farm, the factory, the transport and the shop. If there's a contamination scare, you can trace which batches are affected, forwards and backwards.

| Food supply chain | Data lineage |
|---|---|
| Farm | Source system (shop database, ad platform) |
| Factory steps | Transformations (staging, joins, aggregations) |
| Shop shelf | Dashboard or report |
| Tracing a contaminated batch | Impact analysis and root-cause analysis |

Data lineage is the record of where data comes from, how it is transformed, and where it goes. It answers "where did this number come from?" and "what breaks if I change this table?"

## 2. How It Works
**Levels of lineage**

| Level | Shows | Example |
|---|---|---|
| Table level | Which tables feed which | `orders` → `stg_orders` → `fct_orders` → Sales dashboard |
| Column level | Which columns feed which | `fct_orders.net_revenue` = `orders.total_amount` − refunds |
| Business level | Plain-language flow for non-technical users | "Revenue comes from the shop platform, refreshed nightly" |

**Two directions**
- **Upstream** (backwards): a number looks wrong; trace back to the source to find the cause.
- **Downstream** (forwards): you plan to rename a column; find every model and dashboard that uses it (impact analysis).

**How lineage is captured**
- Automatically from code: dbt builds a lineage graph from `ref()` and `source()`; many warehouses and BI tools parse SQL query logs.
- Data catalogues (for example DataHub, OpenMetadata, Atlan, Collibra, Microsoft Purview, Unity Catalog) collect lineage across tools. (Verify current product names and features.)
- OpenLineage is an open standard for emitting lineage events from pipelines such as Airflow and Spark.
- Manually: diagrams and documentation (goes stale quickly).

**Why it matters**
- Trust: users can see the data source and refresh time.
- Debugging: find where a bad value was introduced.
- Change safety: know what breaks before deploying.
- Compliance: show regulators where personal data flows, and find it for deletion requests (see *GDPR*).

## 3. Worked Example
The ShopLite dashboard shows June revenue 4% lower than finance's figure. Trace upstream using the dbt lineage graph:

```text
source: shop_db.orders ─┐
                        ├─> stg_orders ──> fct_orders ──> mart_sales_daily ──> Sales dashboard
source: shop_db.order_items ─> stg_order_items ─┘
```

Steps:
1. Dashboard tile uses `mart_sales_daily.net_revenue`.
2. That column sums `fct_orders.net_revenue`.
3. `fct_orders` filters `WHERE status = 'completed'`.
4. `stg_orders` maps statuses; a new status `completed_partial` (added by the shop platform in June) is not mapped, so those orders were dropped.

Fix: map `completed_partial` in `stg_orders`, add an `accepted_values` test on status so a new value fails the build next time. Downstream impact check: the lineage graph shows `mart_customer_ltv` also depends on `fct_orders`, so its owner is told about the correction.

## 4. Pitfalls
- **Manual diagrams only.** They go out of date within weeks. Generate lineage from code and metadata where possible.
- **Table-level only for sensitive data.** Knowing a table contains email somewhere is not enough for privacy work; column-level lineage helps.
- **Ignoring BI-layer logic.** Calculations inside dashboards are invisible to warehouse lineage. Keep important logic in the modelled layer.
- **Lineage without ownership.** Knowing who owns each node matters as much as the arrows.
- **Spreadsheets in the chain.** Manual exports break lineage. Replace them with modelled sources.

## 5. Try It
1. You want to drop the column `orders.channel`. Which lineage direction do you check and why?
2. Name one way dbt records lineage.

<details><summary>Answer</summary>

1. Downstream, to find every model, dashboard and export that uses `channel` before removing it.
2. Through `ref()` and `source()` calls in models, which dbt turns into a dependency graph shown in its docs site.
</details>

## 6. Recall
Q: What is data lineage?
A: A record of where data comes from, how it is transformed and where it is used.

Q: What is the difference between upstream and downstream lineage?
A: Upstream traces back to sources for root causes; downstream traces forward to find what is affected by a change.

Q: What is column-level lineage?
A: Lineage that shows which source columns feed each output column, not only which tables.

Q: Why does lineage help with privacy compliance?
A: It shows where personal data flows, so you can find it for deletion and access requests.

@@ 3 | TOPIC | Bias Recognition | Algorithmic bias | MUST
# Bias Recognition

## 1. In Simple Words
**Analogy: a bathroom scale that reads 2 kg heavy.** Every measurement is consistently wrong in the same direction. You won't notice from one reading; you need to compare with a trusted scale.

| Faulty scale | Algorithmic bias |
|---|---|
| Consistently off in one direction | Systematic error, not random |
| Looks normal on its own | Hidden in overall accuracy |
| Comparing with another scale | Comparing outcomes across groups |

Algorithmic bias is when a model or rule systematically produces worse or unfair outcomes for some groups of people. It usually comes from the data and design choices, not malicious intent.

## 2. How It Works
**Where bias comes from**

| Source | Description | ShopLite example |
|---|---|---|
| Historical bias | Data reflects past unfairness | Offers historically sent only to big-city customers, so the model "learns" others don't respond |
| Representation (sampling) bias | Some groups are under-represented | Few BD customers in training data |
| Measurement bias | A feature or label is measured worse for some groups | "Engagement" from app only, missing web-only users |
| Proxy bias | A neutral feature stands in for a protected one | Postcode as a proxy for ethnicity or income |
| Aggregation bias | One model for groups that behave differently | Same churn rule for consumers and businesses |
| Feedback loop | The model's decisions shape its future training data | Only offered customers can respond, so the model keeps choosing the same people |

**How to detect it**
1. Define the groups that matter (protected attributes by law, plus business-relevant groups such as country or segment).
2. Compare outcome rates and error rates by group.
3. Look at features that may be proxies.

**Fairness metrics**

| Metric | Compares | Question |
|---|---|---|
| Demographic parity | Positive outcome rate | Do groups get offers at similar rates? |
| Disparate impact ratio | Rate of group A / rate of group B | Below 0.8 is a common warning sign (the US "four-fifths rule" from employment guidance) |
| Equal opportunity | True positive rate | Of those who would respond, are groups caught equally? |
| Equalised odds | TPR and FPR | Are both kinds of error similar? |
| Calibration | Predicted vs actual rate per group | Does a score of 0.3 mean 30% for everyone? |

These metrics can conflict; you usually can't satisfy all at once when base rates differ. Choosing one is a business and ethical decision, not just a technical one.

## 3. Worked Example
ShopLite's model decides who gets a free-shipping offer. Check by country:

```python
decisions = ([("US", 1)] * 300 + [("US", 0)] * 700 +
             [("BD", 1)] * 30 + [("BD", 0)] * 170)

def rate(country):
    rows = [d for c, d in decisions if c == country]
    return sum(rows) / len(rows)

us, bd = rate("US"), rate("BD")
print(f"offer rate US {us:.0%}, BD {bd:.0%}")
print(f"disparate impact ratio BD/US = {bd / us:.2f}")
```

Output:

```text
offer rate US 30%, BD 15%
disparate impact ratio BD/US = 0.50
```

A ratio of 0.50 is far below 0.8. Next questions: Is there a legitimate reason (shipping cost to BD is higher)? Is the model using a proxy? Do BD customers who *would* respond get missed (compare true positive rates using past response data)? The finding goes to the model owner with a recommendation from *Mitigation Strategies*.

## 4. Pitfalls
- **Only checking overall accuracy.** A model can be 90% accurate overall and much worse for a small group. Always break metrics down by group.
- **"We removed the protected attribute, so it's fair."** Proxies like postcode carry the same information. Test outcomes, not just inputs.
- **Tiny groups.** Rates on 20 people are noisy. Show counts and confidence intervals.
- **Treating 0.8 as a legal bright line everywhere.** It is a rule of thumb from US employment guidance, not a universal standard. Ask legal teams for the rules that apply.
- **Ignoring feedback loops.** A biased model creates biased future data. Keep a random holdout.

## 5. Try It
1. Group A gets loan-style "pay later" approval 60% of the time, group B 51%. Compute the disparate impact ratio. Is it below 0.8?
2. Give one possible proxy for age in ShopLite data.

<details><summary>Answer</summary>

1. 0.51 / 0.60 = 0.85, above 0.8, but still check error rates and the reasons.
2. Signup channel (app vs web), product categories bought, or email domain; check each before using it.
</details>

## 6. Recall
Q: What is algorithmic bias?
A: A model or rule systematically producing worse or unfair outcomes for some groups.

Q: What is a proxy variable in fairness?
A: A seemingly neutral feature, such as postcode, that strongly correlates with a protected attribute.

Q: How is the disparate impact ratio calculated?
A: The positive-outcome rate of one group divided by that of the reference group; below 0.8 is a common warning sign.

Q: Why can't all fairness metrics usually be satisfied together?
A: When groups have different base rates, metrics such as parity and calibration mathematically conflict.

@@ 3 | TOPIC | Mitigation Strategies | Algorithmic bias | MUST
# Mitigation Strategies

## 1. In Simple Words
**Analogy: a fair running race.** You can fix unfairness before the race (equal training access), during it (same track rules for everyone) or after it (adjusting for a faulty starting gun). Each fix works at a different stage.

| Running race | Bias mitigation |
|---|---|
| Fair access to training | Pre-processing: fix the data |
| Same track rules | In-processing: constrain the model |
| Correcting for a faulty start | Post-processing: adjust decisions |
| Race officials | Governance and monitoring |

Bias mitigation is the set of techniques that reduce unfair outcomes once you've found them, plus the process that keeps checking.

## 2. How It Works
**Three technical stages**

| Stage | Technique | How it works |
|---|---|---|
| Pre-processing | Collect better data | Add samples from under-represented groups |
| | Re-sampling | Over- or under-sample groups to balance |
| | Reweighing | Give each (group, label) cell a weight so group and label look independent |
| | Remove or transform proxies | Drop or coarsen features that act as proxies |
| In-processing | Fairness constraints | Train with a penalty for unfairness (libraries such as Fairlearn or AIF360 offer this) |
| | Simpler, interpretable models | Easier to inspect for unfair logic |
| Post-processing | Group-specific thresholds | Adjust cut-offs to equalise a chosen metric (legal limits may apply) |
| | Reject option | Send borderline cases to human review |

**Reweighing formula**: for each group *g* and label *y*,
`weight = (count(g) × count(y) / N) / count(g, y)`
Cells that are rarer than they would be if group and label were independent get weights above 1.

**Process (often matters more than the algorithm)**
1. Decide which fairness metric fits the use case and document why.
2. Measure before and after mitigation; check accuracy too.
3. Human review for high-stakes decisions.
4. Keep a random holdout to break feedback loops.
5. Monitor fairness metrics on a dashboard after launch; re-check after retraining.
6. Document in a model card: purpose, data, groups tested, results, limits.

**Legal context**: using a protected attribute directly (for example, different thresholds by ethnicity) may itself be illegal in some places and uses. Involve legal or compliance teams. (Verify current rules for your jurisdiction.)

## 3. Worked Example
ShopLite's training data for a "will respond to offer" model has few positive business customers. Reweighing:

```python
from collections import Counter

rows = ([("consumer", 1)] * 400 + [("consumer", 0)] * 400 +
        [("business", 1)] * 20 + [("business", 0)] * 180)
n = len(rows)
group = Counter(g for g, _ in rows)
label = Counter(y for _, y in rows)
cell = Counter(rows)

for (g, y), observed in sorted(cell.items()):
    expected = group[g] * label[y] / n
    print(f"{g:9} label={y}  n={observed:3}  weight={expected / observed:.2f}")
```

Output:

```text
business  label=0  n=180  weight=0.64
business  label=1  n= 20  weight=4.20
consumer  label=0  n=400  weight=1.16
consumer  label=1  n=400  weight=0.84
```

Business responders get weight 4.20, so the model pays them more attention in training (most libraries accept a `sample_weight` argument). Check: business responders expected = 200 × 420 / 1,000 = 84, observed 20, so 84 / 20 = 4.2. After retraining, compare offer rates and true positive rates by segment again, and record the results in the model card. Weights don't fix the root cause: also ask whether business customers were rarely offered anything in the past (historical bias).

## 4. Pitfalls
- **Mitigating without a chosen metric.** "Make it fair" is not testable. Pick the metric and justify it.
- **One-off fixes.** Bias returns with new data. Monitor continuously.
- **Hurting the group you meant to help.** Lower thresholds can lead to offers people can't use or credit they can't repay. Look at real outcomes.
- **Technical fix for a process problem.** If data collection excludes a group, fix collection.
- **Ignoring the law.** Some mitigation methods involve using protected attributes; get legal advice.

## 5. Try It
1. Using the formula, compute the reweighing weight for a group of 100 with 10 positives, in a dataset of 1,000 rows with 300 positives overall.
2. When would you prefer human review over automated post-processing?

<details><summary>Answer</summary>

1. Expected = 100 × 300 / 1,000 = 30; observed 10; weight = 3.0.
2. For high-stakes or borderline decisions (credit, account bans, fraud flags) where errors cause serious harm and context matters.
</details>

## 6. Recall
Q: What are the three technical stages of bias mitigation?
A: Pre-processing (fix data), in-processing (constrain the model) and post-processing (adjust decisions).

Q: What does reweighing do?
A: It weights each group-label combination so that group membership and label look statistically independent in training.

Q: What is a model card?
A: A document describing a model's purpose, data, tested groups, results and limitations.

Q: Why monitor fairness after launch?
A: Data and behaviour change over time, so bias can return after deployment or retraining.

@@ 2 | MODULE | Privacy |  | MUST
# Privacy

Privacy laws decide what personal data you may collect, how you may use it, and what rights people have over it. BI analysts handle more personal data than most roles: customer tables, order histories, web tracking. A careless export or join can be a legal breach.

**Shared analogy: borrowing someone's diary.** You need a good reason to read it, you may use it only for what you said, you must give it back or destroy it when asked, and you must not leave it on the bus.

Two topics cover the laws a BI analyst meets most often: **GDPR** (EU General Data Protection Regulation, with a near-identical UK version) and **CCPA** (California Consumer Privacy Act, as amended by the CPRA). Many other places have similar laws, such as Brazil's LGPD, Canada's PIPEDA, India's DPDP Act and a growing list of US states. Treat these notes as a working summary, not legal advice; check details marked "(verify current rules)" with your privacy team or the regulator's current guidance.

@@ 3 | TOPIC | GDPR |  | MUST
# GDPR

## 1. In Simple Words
**Analogy: a coat check.** You hand over your coat (data) for a stated reason. The attendant may only store it, not wear it; must tell you what they're doing with it; must give it back when you ask; and is responsible if it's lost.

| Coat check | GDPR |
|---|---|
| Handing over the coat | Collecting personal data |
| Ticket saying why | Lawful basis and privacy notice |
| Not wearing your coat | Purpose limitation |
| Asking for it back | Data subject rights (access, erasure) |
| Responsible if lost | Accountability and breach notification |

The General Data Protection Regulation (EU 2016/679, applying since 25 May 2018) protects personal data of people in the EU. It applies to organisations in the EU and to organisations outside the EU that offer goods or services to, or monitor, people in the EU. The UK has its own near-identical "UK GDPR" alongside the Data Protection Act 2018.

## 2. How It Works
**Key terms**
- **Personal data**: any information relating to an identified or identifiable person: name, email, customer ID, IP address, device ID, location.
- **Special category data**: health, ethnicity, religion, political opinions, sexual orientation, biometrics, genetics, trade union membership. Extra conditions apply.
- **Controller**: decides why and how data is processed (ShopLite). **Processor**: processes on the controller's behalf (a cloud warehouse vendor).
- **Pseudonymised** data is still personal data; truly **anonymised** data (no reasonable way to re-identify) is outside GDPR.

**The seven principles (Article 5)**: lawfulness, fairness and transparency; purpose limitation; data minimisation; accuracy; storage limitation; integrity and confidentiality; accountability.

**Six lawful bases (Article 6)**: consent, contract, legal obligation, vital interests, public task, legitimate interests. Analytics often relies on legitimate interests (with a balancing test) or consent; marketing cookies and similar tracking generally need consent under the separate ePrivacy rules.

**Data subject rights**

| Right | What it means for BI |
|---|---|
| Information | Privacy notice explains analytics uses |
| Access | Export everything held about a person |
| Rectification | Correct wrong data |
| Erasure ("right to be forgotten") | Delete across systems, including the warehouse, where no exemption applies |
| Restriction | Stop processing while a dispute is resolved |
| Portability | Provide data in a machine-readable format |
| Objection | Stop processing based on legitimate interests, and always for direct marketing |
| Automated decisions | Rights around solely automated decisions with legal or similarly significant effects |

Organisations normally have one month to respond to a request, extendable in some cases.

**Other duties**: records of processing; Data Protection Impact Assessment (DPIA) for high-risk processing; breach notification to the regulator within 72 hours where required; data protection by design and default; safeguards for transfers outside the EU/EEA (adequacy decisions, standard contractual clauses).

**Fines**: up to €20 million or 4% of worldwide annual turnover, whichever is higher, for the most serious breaches.

## 3. Worked Example
A ShopLite customer in Germany emails: "Delete all my data."

1. **Verify identity** through the account, without collecting excessive extra data.
2. **Find the data** using lineage (see *Data Lineage*): `customers`, `orders`, `order_items` via orders, marketing tools, the warehouse staging and mart tables, backups, exported spreadsheets.
3. **Check exemptions**: tax law requires keeping invoice records for a number of years (the period varies by country; verify current rules), so order financial records are kept but restricted.
4. **Act**: delete or anonymise profile data (name, email, address); replace `customer_id` links in the warehouse with an anonymised key so aggregates still add up; suppress from marketing lists.
5. **Respond** within one month, confirming what was deleted and what is retained and why.
6. **Log** the request and action for accountability.

For BI design this means: keep direct identifiers in few tables, use surrogate keys elsewhere, and make deletion a repeatable pipeline step rather than a manual hunt.

## 4. Pitfalls
- **"We're not in the EU, so GDPR doesn't apply."** Offering goods to or monitoring people in the EU brings you into scope.
- **Treating pseudonymised data as anonymous.** It's still personal data under GDPR.
- **Consent as the default basis.** Consent must be freely given and withdrawable; other bases may fit better. Pick and document the basis.
- **Forgetting copies.** Spreadsheets, extracts and test databases hold personal data too.
- **Keeping data forever.** Storage limitation requires retention periods.

## 5. Try It
1. Is a hashed email address personal data under GDPR?
2. Which right lets a customer stop receiving direct marketing, and is it absolute?

<details><summary>Answer</summary>

1. Usually yes. A hash is pseudonymisation; anyone with the email list can re-create and match the hash.
2. The right to object; for direct marketing it is absolute.
</details>

## 6. Recall
Q: Who does GDPR apply to outside the EU?
A: Organisations that offer goods or services to, or monitor the behaviour of, people in the EU.

Q: Name the six lawful bases under GDPR.
A: Consent, contract, legal obligation, vital interests, public task and legitimate interests.

Q: How long does an organisation normally have to respond to a data subject request?
A: One month, extendable in some circumstances.

Q: What is the maximum GDPR fine tier?
A: Up to €20 million or 4% of worldwide annual turnover, whichever is higher.

Q: What is the difference between a controller and a processor?
A: The controller decides why and how data is processed; the processor processes it on the controller's behalf.

@@ 3 | TOPIC | CCPA |  | MUST
# CCPA

## 1. In Simple Words
**Analogy: a shop's loyalty card with a "don't share" box.** You can ask the shop what it knows about you, ask it to delete it, and tick a box so it doesn't sell or share your shopping list with other companies. The shop can't punish you for ticking the box.

| Loyalty card | CCPA/CPRA |
|---|---|
| Asking what they know | Right to know |
| Asking to delete | Right to delete |
| "Don't share" box | Right to opt out of sale or sharing |
| No punishment | Non-discrimination |

The California Consumer Privacy Act (2018, effective 1 January 2020) gives California residents rights over personal information held by businesses. The California Privacy Rights Act (CPRA), approved by voters in 2020 and largely effective from 1 January 2023, amended and expanded it and created the California Privacy Protection Agency (CPPA) to enforce it alongside the Attorney General.

## 2. How It Works
**Who it applies to**: for-profit businesses that do business in California and meet at least one threshold:
- annual gross revenue above a set amount (originally $25 million, now adjusted for inflation; verify current rules),
- buy, sell or share personal information of 100,000 or more California consumers or households a year,
- derive 50% or more of annual revenue from selling or sharing personal information.

**Personal information**: information that identifies or could reasonably be linked to a consumer or household, including identifiers, purchase history, browsing data, geolocation and inferences. CPRA added **sensitive personal information** (for example precise geolocation, government IDs, account logins, racial or ethnic origin, health, contents of private messages).

**Consumer rights (as amended by CPRA)**

| Right | Meaning |
|---|---|
| Know / access | What is collected, from where, why, and with whom it's shared; specific pieces |
| Delete | Delete personal information, with exceptions |
| Correct | Fix inaccurate information (added by CPRA) |
| Opt out of sale or sharing | "Sharing" means for cross-context behavioural advertising (added by CPRA) |
| Limit use of sensitive PI | Restrict to necessary purposes (added by CPRA) |
| Non-discrimination | No penalty for using rights (loyalty programs allowed with notice) |

**Business duties**: notice at collection; a "Do Not Sell or Share My Personal Information" link (or alternative opt-out); honouring Global Privacy Control browser signals as an opt-out; responding to requests (generally within 45 days, extendable); contracts with service providers; reasonable security; data minimisation and retention limits (added by CPRA).

**Key differences from GDPR**

| | GDPR | CCPA/CPRA |
|---|---|---|
| Model | Need a lawful basis before processing | Processing generally allowed; consumers can opt out of sale/sharing |
| Scope | Anyone processing EU personal data | Businesses meeting thresholds |
| Covers households | No | Yes |
| Employee and B2B data | Yes | Yes, since 1 January 2023 |

**Penalties**: administrative fines per violation (higher for intentional violations and those involving minors), with amounts adjusted over time (verify current rules); a private right of action exists for certain data breaches.

## 3. Worked Example
ShopLite sends website visitor data to an ad platform for retargeting, and some customers live in California.

1. **Classify**: sending browsing data for cross-context behavioural advertising is "sharing" under CPRA.
2. **Notice**: privacy policy and notice at collection describe the categories and purposes.
3. **Opt out**: add a "Do Not Sell or Share My Personal Information" link; honour Global Privacy Control signals.
4. **Data model**: add `customers.ccpa_opt_out_share` (with timestamp); the export pipeline to the ad platform filters `WHERE ccpa_opt_out_share = 0`.
5. **Requests**: a "right to know" request triggers the same lineage-driven export used for GDPR access requests; respond within 45 days.
6. **Reporting**: BI tracks request volumes and response times for compliance (some large businesses have public reporting duties; verify current rules).

A single privacy flag table, shared by GDPR and CCPA processes, keeps the warehouse simpler than one system per law.

## 4. Pitfalls
- **Assuming "we don't sell data".** Sharing for targeted advertising counts even without money changing hands.
- **Ignoring Global Privacy Control.** Browser opt-out signals must be honoured.
- **Copying GDPR answers.** Timelines (45 days vs one month), definitions and the opt-out model differ.
- **Forgetting downstream copies.** Opt-outs must reach every export and audience file, not just the CRM.
- **Using outdated thresholds.** Dollar amounts are adjusted; check the current figures.

## 5. Try It
1. Name two rights CPRA added to the original CCPA.
2. ShopLite has $8M revenue but tracks 150,000 California visitors a year for ad targeting. Is it likely in scope?

<details><summary>Answer</summary>

1. Any two of: right to correct, right to limit use of sensitive personal information, opt out of "sharing" (cross-context behavioural advertising).
2. Likely yes: it buys, sells or shares personal information of 100,000 or more consumers or households, regardless of revenue. Confirm with legal.
</details>

## 6. Recall
Q: What did the CPRA do to the CCPA?
A: Amended and expanded it, adding rights such as correction and limiting sensitive data use, and created a dedicated enforcement agency.

Q: What does "sharing" mean under CCPA as amended by CPRA?
A: Disclosing personal information for cross-context behavioural advertising, even without payment.

Q: How long does a business generally have to respond to a CCPA request?
A: 45 days, which can be extended in some cases.

Q: What is the main model difference between GDPR and CCPA?
A: GDPR requires a lawful basis before processing; CCPA generally allows processing but gives consumers rights to opt out and control their data.

@@ 2 | MODULE | Data Quality | Dimensions of data quality | MUST
# Data Quality

Every chart and model inherits the quality of the data underneath. One wrong revenue figure in a board meeting can cost a BI team months of trust. Data quality is not one property but several, and each needs its own checks.

**Shared analogy: buying fresh produce.** You want the right item for the recipe (relevance), fresh today (timeliness), on a shelf you can reach (accessibility), with a clear label (interpretability), weighed correctly (accuracy), and the same price at the till as on the shelf (coherence).

The six topics follow that list. Frameworks name dimensions differently: some add completeness, validity, uniqueness and consistency; the six here come from statistical quality frameworks used by national statistics offices and the IMF, and map well onto BI work. Each topic includes concrete checks you can run on ShopLite data, usually as SQL tests or dbt tests that run before a dashboard refreshes.

@@ 3 | TOPIC | Relevance |  | MUST
# Relevance

## 1. In Simple Words
**Analogy: a map of the wrong city.** It can be accurate, up to date and beautifully printed, and still useless if you're in Paris holding a map of Rome.

| Wrong map | Data relevance |
|---|---|
| Accurate but wrong city | Correct data that doesn't answer the question |
| Map scale too coarse | Wrong granularity |
| Map of last decade's roads | Outdated scope or definition |

Relevance is how well data meets the needs of its users: does it measure the thing the decision actually depends on, at the right level of detail and coverage?

## 2. How It Works
**Relevance questions**
1. **Concept**: does the metric measure what the decision needs? (Revenue vs profit; sessions vs engaged visitors.)
2. **Granularity**: daily or monthly? Order or line item? Country or city?
3. **Coverage**: does it include all relevant channels, countries and products?
4. **Time span**: enough history for trends and seasonality?
5. **Definitions**: do they match how the business thinks? (Does "active customer" mean ordered in 30, 90 or 365 days?)

**How BI teams keep data relevant**
- Requirements gathering: start from the decision, then the questions, then the metrics (see *Project Management*).
- A metric catalogue with owner, definition, grain and intended use.
- Usage tracking: dashboards and tables nobody uses are probably irrelevant; retire them.
- Periodic review with stakeholders as strategy changes.

**Proxy metrics**: sometimes the ideal measure isn't available, so you use a proxy (add-to-cart rate as a proxy for purchase intent). State that it is a proxy and check that it moves with the real outcome.

**Relevance vs other dimensions**

| Data can be... | ...and still irrelevant because |
|---|---|
| Accurate | It measures the wrong thing |
| Timely | It arrives fast but at the wrong grain |
| Coherent | All sources agree on a metric nobody needs |

## 3. Worked Example
ShopLite's operations manager asks: "Which products should we stop stocking?"

The existing dashboard shows **revenue by product**. It is accurate and fresh, but not relevant: a high-revenue product can lose money, and revenue ignores storage space and returns.

The relevant measure is **contribution per product**, using `order_items` and `products`:

```sql
SELECT p.product_id,
       p.name,
       SUM(i.qty * i.unit_price)            AS revenue,
       SUM(i.qty * (i.unit_price - p.cost)) AS gross_profit,
       SUM(i.qty)                           AS units
FROM order_items i
JOIN products p USING (product_id)
JOIN orders o   USING (order_id)
WHERE o.status = 'completed'
  AND o.order_date >= DATE('now', '-12 months')
GROUP BY p.product_id, p.name
ORDER BY gross_profit ASC;
```

Then you would add returns and storage cost if available, and flag that `products.cost` is the current cost, not the historical one (a relevance and accuracy limitation to mention). The answer changes from "drop the lowest revenue items" to "drop items with low or negative contribution".

## 4. Pitfalls
- **Answering the question you have data for.** Don't swap the real question for an easier one. Say what's missing.
- **Wrong grain.** Monthly data can't answer a weekday staffing question.
- **Unstated proxies.** If a metric is a proxy, label it and validate it.
- **Stale definitions.** Strategy changes (for example, a new subscription product) can make old metrics misleading. Review regularly.
- **Keeping everything.** Irrelevant dashboards clutter and confuse. Retire them.

## 5. Try It
1. Marketing wants to know which channel brings the most *valuable* customers. Why is "orders by channel last month" not relevant enough?
2. Suggest a more relevant metric.

<details><summary>Answer</summary>

1. It counts first orders in one month and ignores repeat purchases, margin and acquisition cost.
2. 12-month gross profit per acquired customer by acquisition channel, compared with CAC.
</details>

## 6. Recall
Q: What is data relevance?
A: How well data meets user needs: measuring the right concept, at the right grain, with the right coverage.

Q: Can accurate data be irrelevant?
A: Yes; accurate data that measures the wrong thing or uses the wrong grain doesn't help the decision.

Q: What should you do when using a proxy metric?
A: Label it as a proxy and check that it moves with the real outcome.

Q: How can usage tracking help with relevance?
A: Unused tables and dashboards are likely irrelevant and can be reviewed or retired.

@@ 3 | TOPIC | Timeliness |  | MUST
# Timeliness

## 1. In Simple Words
**Analogy: a newspaper.** Yesterday's paper is fine for background reading, useless for today's stock trades, and a weather forecast delivered after the storm is worthless however accurate it was.

| Newspaper | Data timeliness |
|---|---|
| Printing deadline | Refresh schedule |
| Delay from event to print | Latency |
| Yesterday's paper on your desk | Stale data |
| Different papers for different needs | Freshness SLA per use case |

Timeliness is how quickly data becomes available after the events it describes, and whether that is fast enough for the decision it supports.

## 2. How It Works
**Key measures**
- **Latency**: time from the event (order placed) to data available in the warehouse or dashboard.
- **Freshness**: how old the newest data is right now.
- **Punctuality**: did data arrive when promised (for example, by 06:00 daily)?

**Match freshness to the decision**

| Use case | Needed freshness | Typical approach |
|---|---|---|
| Board pack | Monthly, after close | Batch |
| Daily sales dashboard | By 06:00 each day | Nightly batch |
| Marketing campaign pacing | Hourly | Micro-batch |
| Fraud or stock-out alerts | Seconds to minutes | Streaming |

Faster is more expensive and more complex. Ask "what would you do differently with fresher data?"

**Freshness SLAs and checks**
- Define an SLA per source ("orders no more than 26 hours old by 06:00").
- Check `MAX(loaded_at)` or `MAX(event_time)` against the current time; alert when breached.
- dbt supports `freshness` checks on sources with `warn_after` and `error_after` thresholds, using a `loaded_at_field`.
- Show "data as of" timestamps on every dashboard.

**Late-arriving data**: events can arrive after their date (an offline app order synced later, a refund days after the order). Pipelines should reprocess a lookback window (for example, the last 3 days) rather than only "yesterday".

**Timeliness vs accuracy**: early figures may be revised. Label provisional numbers ("flash estimate") and say when they become final.

## 3. Worked Example
At 08:00 on 5 June 2025 ShopLite's daily dashboard looks quiet. Check freshness:

```sql
SELECT MAX(order_date) AS latest_order,
       ROUND(julianday('2025-06-05 08:00') - julianday(MAX(order_date)), 1) AS days_behind
FROM orders;
```

On the sample data this returns:

| latest_order | days_behind |
|---|---|
| 2025-06-03 | 2.3 |

`order_date` is a date (midnight), so 2.3 days means the latest data is from 3 June: the 4 June load is missing. The SLA is "yesterday's data by 06:00", so this is a breach. Action: add a banner "Data delayed: latest 3 June", alert data engineering, and add an automated check so next time the dashboard warns before anyone opens it. In a real pipeline you'd compare a `loaded_at` timestamp too, because the source might have no orders on a quiet day.

## 4. Pitfalls
- **Real time by default.** Streaming costs more and adds complexity. Use it only where decisions need it.
- **No "as of" label.** Users assume data is current. Always show refresh time.
- **Only loading yesterday.** Late-arriving events get lost. Reprocess a lookback window.
- **Partial periods in charts.** Today's half-day looks like a crash. Exclude or mark incomplete periods.
- **Silent failures.** A failed job leaves old data that looks normal. Alert on freshness, not just job errors.

## 5. Try It
1. A marketing manager asks for "real-time" campaign data. What question do you ask first?
2. Write a dbt source freshness config idea in words: warn at 12 hours, error at 26 hours, based on `_loaded_at`.

<details><summary>Answer</summary>

1. "What decision would you make differently with data from the last minute instead of the last hour?" Usually hourly is enough.
2. In the source YAML: `loaded_at_field: _loaded_at`, `freshness: {warn_after: {count: 12, period: hour}, error_after: {count: 26, period: hour}}`, then run `dbt source freshness`.
</details>

## 6. Recall
Q: What is data timeliness?
A: How soon data is available after the events it describes, relative to what the decision needs.

Q: What is the difference between latency and freshness?
A: Latency is the delay from event to availability; freshness is how old the newest available data is now.

Q: Why reprocess a lookback window?
A: To capture late-arriving events such as delayed syncs or refunds.

Q: Why show "data as of" on a dashboard?
A: Users otherwise assume the data is current and may act on stale numbers.

@@ 3 | TOPIC | Accessibility |  | MUST
# Accessibility

## 1. In Simple Words
**Analogy: a well-run public library.** Books are catalogued so you can find them, the building has ramps and large-print editions, and your library card gets you into the sections you're allowed. A great book locked in the basement with no catalogue entry might as well not exist.

| Library | Data accessibility |
|---|---|
| Catalogue | Data catalogue and documentation |
| Library card | Role-based access |
| Ramps, large print | Accessible design for people with disabilities |
| Locked basement | Data that exists but nobody can find or use |

As a data quality dimension, accessibility means users can find, get to and use the data they are entitled to, in a usable form, with appropriate security. It also includes making reports usable by people with disabilities.

## 2. How It Works
**Parts of accessibility**

| Part | Questions | Practices |
|---|---|---|
| Discoverability | Can people find the right table or dashboard? | Data catalogue, clear names, certified datasets |
| Access | Can the right people get in quickly? | Role-based access control, request workflow, no shared logins |
| Usability | Is it in a form they can use? | Modelled marts, semantic layer, BI tool connection, export where allowed |
| Documentation | Do they know how to use it? | Descriptions, owners, example queries |
| Inclusive design | Can everyone read the report? | Contrast, colour-blind-safe palettes, alt text, keyboard navigation |

**Balancing access and security**: least privilege (minimum needed), row-level security (regional managers see their region), column masking for personal data (see *GDPR*). Accessibility doesn't mean everyone sees everything; it means the right people get the right data without friction.

**Inclusive report design** (based on WCAG principles, version 2.2 at the time of writing; verify current version)
- Text contrast of at least 4.5:1 for normal text.
- Don't rely on colour alone; add labels, patterns or icons.
- Provide alt text or a summary for charts.
- Logical reading order and keyboard-accessible filters.
- Avoid tiny fonts; test with screen readers where possible.

## 3. Worked Example
ShopLite's regional managers keep emailing BI for the same refund numbers.

**Diagnosis**
- The data exists in `fct_refunds`, but managers don't have warehouse access and don't know the table exists.
- The only refund report is a PDF emailed monthly, with red/green status cells.

**Fix**
1. Publish a certified "Refunds" dataset in the BI tool with a plain description and owner.
2. Apply row-level security so each manager sees only their country:

```sql
-- Illustrative security view: users see rows for their own country
CREATE VIEW v_refunds_secure AS
SELECT r.*
FROM fct_refunds r
JOIN user_country_access a
  ON a.country = r.country
WHERE a.user_email = CURRENT_USER;   -- the function name varies by warehouse
```

3. Mask customer emails; managers need counts and amounts, not identities.
4. Redesign the report: add "↑/↓" symbols and text labels next to red/green, raise contrast, add a chart summary sentence.
5. Add it to the catalogue with example questions it answers.

Result: fewer ad-hoc requests, faster answers, and no extra exposure of personal data.

## 4. Pitfalls
- **Locking everything down.** Over-restriction drives people to shadow spreadsheets. Make legitimate access easy.
- **Opening everything up.** Wide access to raw personal data creates privacy risk. Use least privilege and masking.
- **Undocumented tables.** A table without description or owner is effectively inaccessible. Document as you build.
- **Colour-only status.** About 1 in 12 men has some colour vision deficiency. Add symbols or text.
- **PDF-only distribution.** Static files are hard to filter and often unreadable by screen readers. Prefer interactive, accessible reports.

## 5. Try It
1. Give two ways to let regional managers see only their region's data.
2. A KPI tile shows green or red with no text. Suggest two fixes.

<details><summary>Answer</summary>

1. Row-level security in the BI tool or warehouse, or separate filtered views or datasets per region.
2. Add an arrow or icon and a text label ("Below target by 6%"), and make sure contrast meets WCAG guidance.
</details>

## 6. Recall
Q: What does accessibility mean as a data quality dimension?
A: Authorised users can find, access and use the data in a usable form, with appropriate security.

Q: What is row-level security?
A: A rule that limits which rows a user can see, such as only their own region.

Q: How do you make a red/green status accessible?
A: Add text labels, symbols or patterns so colour is not the only signal, and check contrast.

Q: How does least privilege relate to accessibility?
A: Users get the minimum data they need, which balances easy access with security.

@@ 3 | TOPIC | Interpretability |  | MUST
# Interpretability

## 1. In Simple Words
**Analogy: medicine labels.** A pill is useless or dangerous without the label: what it is, the dose, the units (mg or g?), when to take it. The same pill with a clear label is safe to use.

| Medicine label | Data interpretability |
|---|---|
| Drug name | Clear column and metric names |
| Dose and units | Units, currency, time zone |
| Instructions | Definitions and business rules |
| Warnings | Known limitations and caveats |

Interpretability is how easily users can understand data correctly: what each field and metric means, how it is calculated, its units and its limits.

## 2. How It Works
**What users need to interpret data**

| Element | Example |
|---|---|
| Clear names | `net_revenue_usd` instead of `amt2` |
| Definition | "Completed orders, excluding tax, shipping and refunds" |
| Units and currency | USD, thousands, percentage points |
| Time zone and date basis | Order date in UTC; or local shop time |
| Grain | One row per order line |
| Coding schemes | `status`: completed, cancelled, refunded; `segment`: consumer, business |
| Known caveats | "Tracking for app sessions started 1 March 2024" |
| Owner and contact | "Owner: BI team, #bi-help" |

**Tools and practices**
- **Data dictionary / catalogue** with descriptions for tables and columns.
- **dbt docs**: descriptions in YAML next to the models, published as a website.
- **Semantic layer or metric store**: one shared definition of "net revenue" used by every dashboard.
- **On-dashboard help**: info icons, footnotes, "definitions" pages.
- **Consistent naming conventions**: prefixes such as `stg_`, `fct_`, `dim_`; suffixes such as `_at` (timestamp), `_date`, `_usd`, `_pct`, `is_` for booleans.

**Percent vs percentage point**: conversion rising from 5% to 6% is +1 percentage point and +20%. Write which one you mean.

## 3. Worked Example
A ShopLite manager sees "Revenue 412" on one dashboard and "Sales 455" on another for the same week, and loses trust.

**Investigation**
- "Revenue 412" = net revenue in thousands of USD: completed orders minus refunds, excluding shipping.
- "Sales 455" = gross order value in thousands of USD: all orders including pending and cancelled, including shipping.

Both are correct. The problem is interpretability.

**Fix**: define metrics once in dbt YAML, with descriptions, and use the same names everywhere:

```yaml
version: 2
models:
  - name: fct_orders
    description: "One row per ShopLite order. Order dates are in UTC."
    columns:
      - name: order_id
        description: "Primary key from the shop platform."
      - name: gross_order_value_usd
        description: "Order total incl. shipping, all statuses. Operational use only."
      - name: net_revenue_usd
        description: "Completed orders, excl. shipping and tax, minus refunds. Official revenue figure."
```

Then rename dashboard tiles to "Net revenue (USD k)" and "Gross order value (USD k)" with an info icon linking to the definitions page.

## 4. Pitfalls
- **Cryptic names.** `rev_f2` means nothing to the next person. Use descriptive names with units.
- **Same name, different meaning.** "Revenue" defined differently in two places destroys trust. Define once, reuse.
- **Missing units.** Is it USD or EUR, thousands or units? Always say.
- **Unstated time zone.** A day in UTC is not a day in New York; daily totals differ. State the time zone.
- **Percent vs percentage points confusion.** Be explicit.

## 5. Try It
1. Rename these columns to be interpretable: `amt`, `dt`, `flag1` (meaning a first order).
2. Conversion went from 4% to 5%. Write the change in percent and in percentage points.

<details><summary>Answer</summary>

1. For example `total_amount_usd`, `order_date` (with time zone documented), `is_first_order`.
2. +25% relative, +1 percentage point.
</details>

## 6. Recall
Q: What is data interpretability?
A: How easily users can correctly understand what data means, including definitions, units and limits.

Q: What does a semantic layer do for interpretability?
A: It holds one shared definition of each metric that all tools use, so numbers mean the same everywhere.

Q: Why state time zones on daily metrics?
A: A day's boundaries differ by time zone, so daily totals change depending on the zone used.

Q: What is the difference between percent and percentage-point change?
A: Percentage points are the absolute difference between two percentages; percent change is relative to the starting value.

@@ 3 | TOPIC | Accuracy |  | MUST
# Accuracy

## 1. In Simple Words
**Analogy: a kitchen scale.** If it says 500 g when the flour really weighs 450 g, every cake comes out wrong, however carefully you follow the recipe.

| Kitchen scale | Data accuracy |
|---|---|
| True weight of the flour | Real-world value |
| Scale reading | Recorded value |
| Calibrating against a known weight | Validating against a trusted source |
| A scale that's always 10% high | Systematic error |

Accuracy is how closely recorded data matches the real-world values it represents. It is the dimension most people mean when they say "the data is wrong".

## 2. How It Works
**Common causes of inaccurate data**
- Manual entry errors (typos, wrong units).
- Bugs in tracking or ETL code (double counting, wrong joins).
- Duplicates from retries or re-loads.
- Stale reference data (old product costs).
- Wrong defaults (missing country filled as "US").

**Related checks** (some frameworks list these as separate dimensions)

| Check | Question | SQL idea |
|---|---|---|
| Validity | Is the value allowed? | `total_amount < 0`, `channel NOT IN (...)` |
| Completeness | Is it present? | `COUNT(*) WHERE x IS NULL` |
| Uniqueness | Is each entity recorded once? | `GROUP BY order_id HAVING COUNT(*) > 1` |
| Referential integrity | Does the foreign key exist? | `LEFT JOIN customers ... WHERE c.customer_id IS NULL` |
| Cross-field logic | Do fields agree? | Order date not before signup date |
| Reconciliation | Does it match a trusted source? | Header total = sum of line items; revenue = finance ledger |

**Where to check**
- At ingestion: schema and type checks.
- In transformation: dbt tests (`unique`, `not_null`, `accepted_values`, `relationships`, custom tests).
- Before publishing: reconciliation with finance or the source system.
- Continuously: anomaly detection on row counts and totals.

**Measuring accuracy**: error rate = failed rows / checked rows. Track it over time and set thresholds (warn vs fail).

## 3. Worked Example
Run accuracy checks on a sample of ShopLite data (5 orders, their line items, 3 customers).

```sql
-- Header total must equal the sum of its lines
SELECT o.order_id, o.total_amount, SUM(i.qty * i.unit_price) AS line_total
FROM orders o JOIN order_items i USING (order_id)
GROUP BY o.order_id, o.total_amount
HAVING ABS(o.total_amount - SUM(i.qty * i.unit_price)) > 0.01;
```

| order_id | total_amount | line_total |
|---|---|---|
| 102 | 45.0 | 40.0 |
| 104 | -15.0 | 15.0 |

```sql
SELECT 'negative_amount' AS check_name, COUNT(*) AS failures FROM orders WHERE total_amount < 0
UNION ALL
SELECT 'orphan_customer', COUNT(*) FROM orders o
  LEFT JOIN customers c USING (customer_id) WHERE c.customer_id IS NULL
UNION ALL
SELECT 'bad_channel', COUNT(*) FROM orders WHERE channel NOT IN ('web', 'app')
UNION ALL
SELECT 'order_before_signup', COUNT(*) FROM orders o
  JOIN customers c USING (customer_id) WHERE o.order_date < c.signup_date;
```

| check_name | failures |
|---|---|
| negative_amount | 1 |
| orphan_customer | 1 |
| bad_channel | 1 |
| order_before_signup | 2 |

Interpretation: order 102 differs by 5.00, possibly shipping included in the header (a definition question, not necessarily an error). Order 104 has a sign error. One order references customer 9, who doesn't exist. One channel is "App" (case problem). Customer 2's signup date is after two of their orders, which suggests signup_date is overwritten when someone re-registers. Each finding goes to the source owner; the checks become automated tests.

## 4. Pitfalls
- **Fixing data silently in a dashboard.** Patching in the BI layer hides the problem. Fix at the source or in the modelled layer, and document.
- **Assuming the source system is right.** Source systems have bugs too. Reconcile.
- **All-or-nothing thresholds.** One bad row shouldn't block a board report; a 10% failure rate should. Use warn and error levels.
- **Checking once.** Data changes daily; automate checks in the pipeline.
- **Confusing a definition difference with an error.** Investigate before "correcting" (order 102 above).

## 5. Try It
1. Write a SQL query that finds duplicate `order_id` values in `orders`.
2. Which dbt generic test checks that every `orders.customer_id` exists in `customers`?

<details><summary>Answer</summary>

1. `SELECT order_id, COUNT(*) FROM orders GROUP BY order_id HAVING COUNT(*) > 1;`
2. The `relationships` test, with `to: ref('customers')` (or the staging model) and `field: customer_id`.
</details>

## 6. Recall
Q: What is data accuracy?
A: How closely recorded values match the real-world values they represent.

Q: What is reconciliation?
A: Comparing data with an independent trusted source, such as line items against order totals or revenue against the finance ledger.

Q: Name the four built-in dbt generic tests.
A: unique, not_null, accepted_values and relationships.

Q: Why use warn and error thresholds?
A: Small, known issues shouldn't block reporting, while large failures should stop bad data reaching users.

@@ 3 | TOPIC | Coherence |  | MUST
# Coherence

## 1. In Simple Words
**Analogy: a jigsaw puzzle.** Each piece might be perfect on its own, but if pieces come from different boxes, the edges won't fit and the picture makes no sense.

| Jigsaw | Data coherence |
|---|---|
| Pieces from the same box | Data built on shared definitions |
| Edges that fit | Totals that reconcile across reports |
| Same picture on the box | Consistent concepts over time |
| A piece from another puzzle | A source using a different definition |

Coherence is how well data from different sources, reports and time periods fits together: the same concept measured the same way, so numbers can be compared and combined.

## 2. How It Works
**Types of coherence**

| Type | Meaning | ShopLite example |
|---|---|---|
| Across sources | Systems agree on shared concepts | Shop platform orders = warehouse orders = payment provider totals |
| Across reports | Dashboards show the same number for the same metric | Sales dashboard revenue = board pack revenue |
| Over time | Definitions stay stable, or breaks are documented | "Active customer" didn't silently change from 90 to 30 days |
| Internal | Parts add up to the whole | Revenue by channel sums to total revenue |

**Causes of incoherence**
- Different definitions (gross vs net, order date vs ship date).
- Different time zones or calendar cut-offs.
- Different filters (test orders, cancelled orders).
- Different refresh times.
- Currency conversion at different rates.

**How to build coherence**
- **Conformed dimensions**: one `dim_date`, `dim_customer`, `dim_product` shared by all fact tables (see *Fact vs Dimension Tables*).
- **Single metric definitions**: a semantic layer or shared dbt models.
- **Reconciliation tests**: compare totals between layers and against finance each run.
- **Change logs**: when a definition changes, version it, restate history if possible, and annotate charts.

## 3. Worked Example
ShopLite has a marketing data mart built from `orders` and `marketing_spend`. Check that its revenue reconciles with the source orders table.

```sql
SELECT (SELECT SUM(total_amount) FROM orders WHERE status = 'completed') AS source_revenue,
       (SELECT SUM(revenue) FROM mart_marketing_daily)                   AS mart_revenue;
```

On the sample data both are 305.0, so the mart is coherent with the source. The mart uses a `LEFT JOIN` from spend to revenue, which carries one hidden risk: revenue on a day or channel with **no spend row** would be dropped, and the totals would stop matching. Turning this query into an automated test (fail when the absolute difference exceeds a small tolerance) catches that the first time it happens.

A coherence check across systems might compare daily totals from three sources:

| Date | Shop platform | Warehouse | Payment provider |
|---|---|---|---|
| 2025-06-01 | 105.00 | 105.00 | 105.00 |
| 2025-06-02 | 150.00 | 120.00 | 150.00 |

A 30.00 gap on 2 June in the warehouse points to a pipeline problem (a missing order load, or an unmapped status) to investigate before anyone uses that day's numbers.

## 4. Pitfalls
- **Two "revenue" definitions in two dashboards.** Users will find the mismatch. Define once, label clearly.
- **Silent definition changes.** Changing "active" from 90 to 30 days creates a fake drop. Version definitions and annotate.
- **Joins that drop rows.** Inner joins (or left joins from the wrong side) quietly lose data. Reconcile totals after joins.
- **Different time zones.** Marketing in local time, orders in UTC: daily ROAS goes wrong. Standardise.
- **Ignoring small differences.** Small gaps often reveal systematic issues. Set a tolerance and investigate breaches.

## 5. Try It
1. Revenue by channel sums to 98k but total revenue shows 100k. Give two possible causes.
2. How would you fix the mart's potential problem of revenue on days with no spend row?

<details><summary>Answer</summary>

1. Orders with a NULL or unexpected channel value excluded from the breakdown; a join to a channel table that drops unmatched rows; different filters on the two tiles.
2. Build the mart from the full set of (date, channel) keys from both sources (a union of keys, then left join both), or use a full outer join where supported.
</details>

## 6. Recall
Q: What is data coherence?
A: How well data from different sources, reports and periods fits together under shared definitions.

Q: What are conformed dimensions?
A: Dimension tables shared by multiple fact tables so that all reports slice data the same way.

Q: Why must definition changes be versioned and annotated?
A: Otherwise a change in definition looks like a real change in the business.

Q: How do you test coherence between layers?
A: Automated reconciliation that compares totals between source, warehouse and marts within a tolerance.
