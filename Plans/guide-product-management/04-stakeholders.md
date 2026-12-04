@@ 2 | MODULE | Stakeholder management | Influencing without authority across executives, sales, engineering and customers | MUST
# Stakeholder management

**Shared analogy: conducting an orchestra.** The conductor does not play every instrument and cannot order the violins to like the oboes. The job is to make sure everyone reads the same score, hears each other, and comes in at the right moment. A product manager does that with executives, sales, engineering, design and customers.

This section covers mapping and engaging stakeholders, communication rhythm and expectation setting, negotiation and saying no, and decision frameworks.

@@ 3 | TOPIC | Stakeholder Mapping and Engagement | Who matters, what they want, and how to involve them | MUST
# Stakeholder Mapping and Engagement

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Organising a village fair needs the landowner's permission, the volunteers' time, the vendors' stalls and the neighbours' patience. Miss one group and the fair stalls. A map of who cares, who can block and who can help prevents surprises.

## 2. How It Works
**Identify** stakeholders by function: executives, finance, sales, customer success, engineering, design, operations, legal and compliance, partners (distributors, banks), and customers.

**Map** on influence and interest:

| | Low interest | High interest |
|---|---|---|
| High influence | Keep satisfied (brief updates, no surprises) | Manage closely (co-create, involve in decisions) |
| Low influence | Monitor | Keep informed (regular updates, listen) |

**Understand each stakeholder:** goals and incentives (what are they measured on?), constraints, concerns, preferred communication, relationship quality, current position (supporter, neutral, sceptic).

**Engagement tactics:**
- **Supporters**: arm with data, ask them to advocate.
- **Neutral**: show relevance to their goals.
- **Sceptics**: listen first, find the underlying concern, include them in experiments.
- **Blockers with authority**: seek a sponsor, address risk head-on.

**Principles:** no surprises, share context not only conclusions, give credit publicly, disagree privately first, follow through on promises.

**Incentive map:** sales is measured on quotas, finance on cost and risk, engineering on stability and speed, support on tickets. Anticipate friction: a sales request for a custom feature may conflict with engineering's maintainability goal; the PM connects both to the strategy.

**Relationship maintenance:** regular one-to-ones (15 to 30 minutes), a shared channel for updates, and a quarterly review of the map.

```mermaid
quadrantChart
    title ShopSetu stakeholder map
    x-axis Low interest --> High interest
    y-axis Low influence --> High influence
    quadrant-1 Manage closely
    quadrant-2 Keep satisfied
    quadrant-3 Monitor
    quadrant-4 Keep informed
    CEO: [0.7, 0.95]
    Head of Sales: [0.9, 0.75]
    Engineering lead: [0.85, 0.7]
    Finance: [0.5, 0.8]
    Legal and compliance: [0.4, 0.65]
    Distributors: [0.8, 0.45]
    Support team: [0.75, 0.3]
```

## 3. Worked Example
Stakeholder notes for the payments launch:

| Stakeholder | Goal | Concern | Plan |
|---|---|---|---|
| CEO | Growth and cash | Regulatory risk | Monthly briefing; show compliance plan |
| Head of Sales | Close distributors | Late features hurt deals | Share roadmap view; involve in beta list |
| Engineering lead | Stable platform | Rushed payments code | Joint scope review, protect debt allocation |
| Finance | Reconciliation accuracy | Manual settlement work | Co-design settlement reports |
| Legal | Licence compliance | Handling customer funds | Early review, written sign-off |
| Distributors | Faster cash | Fees | Pilot with 10 distributors |

An early conflict appears: Head of Sales wants to launch in 6 weeks to meet a distributor deal; engineering says 10 weeks with compliance review. The PM converts the conflict into options: (A) beta with 10 distributors in 6 weeks with a limited payment method; (B) full launch in 10 weeks. Sales gets a visible beta for the deal, engineering avoids rushed compliance. Both leaders agree in a 30-minute meeting because the options map to their goals.

## 4. Pitfalls
- **Treating all stakeholders alike.** Tailor effort to influence and interest.
- **Only engaging when you need something.** Build relationships continuously.
- **Assuming silence is support.** Ask directly.
- **Ignoring incentives.** People act on what they are measured on.
- **Over-communicating to low-interest people.** It wastes attention; use short summaries.

## 5. Try It
Pick a stakeholder who is sceptical of your project and plan three actions.

<details><summary>Answer</summary>

1) A listening conversation to find their concern. 2) Involve them in defining the success metric. 3) Offer a small experiment with a review date.
</details>

## 6. Recall
Q: What are the two axes of the stakeholder grid?
A: Influence (power) and interest.

Q: How do you handle a sceptic?
A: Listen first, find the underlying concern and involve them in tests or decisions.

Q: What does "no surprises" mean in practice?
A: Share bad news and changes early, privately, before others hear it elsewhere.

Q: Why map incentives?
A: To predict conflicts and align requests with what people are measured on.

@@ 3 | TOPIC | Communication Rhythm and Expectation Setting | Updates, escalation and honest status | MUST
# Communication Rhythm and Expectation Setting

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
A bus has a timetable: people trust it because it is regular, even when delayed. Product communication needs a timetable too, so that people do not need to chase you for news.

## 2. How It Works
**Cadence:**

| Channel | Frequency | Audience | Content |
|---|---|---|---|
| Weekly update (written) | Weekly | Wider stakeholders | Progress, metrics, risks, asks |
| Sprint review / demo | Every 2 weeks | Team, sales, support | Working software |
| Monthly steering | Monthly | Executives | Outcomes, roadmap changes, decisions |
| Quarterly planning | Quarterly | Everyone | Strategy, OKRs, roadmap |
| One-to-one | Weekly or fortnightly | Key stakeholders | Context, concerns |

**Update format (short):** headline status (green, amber, red), what happened, what is next, risks and mitigations, decisions needed (with deadline and owner). Put the **decision needed** at the top.

**Status honesty:** define colours by criteria (for example, amber if a milestone slips by more than a week or a risk exceeds a threshold). Early amber is better than late red.

**Escalation ladder:** discuss with the peer, then with the line manager, then with the sponsor. State the issue, impact, options and a recommendation. Escalate a decision, not a complaint.

**Expectation setting:** tell people what to expect, by when, and with what confidence ("likely in Q3, 70 percent confidence; confirmed after payment pilot"). Under-promise on dates, over-communicate progress.

**Communicating bad news:** early, factual, with a plan: what happened, impact, what we are doing, what we need.

**Written first:** a written one-page brief enables asynchronous decisions and creates a record. Use meetings to decide, not to read.

**Customer communication:** release notes in plain language, in-app announcements, and support briefings before launches.

```mermaid
flowchart LR
    W["Weekly update"] --> M["Monthly steering"]
    M --> Q["Quarterly planning"]
    W -. "issue" .-> E["Escalation: issue, impact, options, recommendation"]
```

## 3. Worked Example
Weekly update for the payments project, in the recommended order:

**Status: Amber.**
**Decision needed (by Friday, CEO):** approve a 10-day extension for compliance review, or launch beta without bank X.
**What happened:** payment gateway integrated in test; reconciliation report v1 shared with finance.
**Next:** security review, beta onboarding of 10 distributors.
**Risks:** bank approval timing (probability 40 percent of slipping 2 weeks; mitigation: parallel path with bank Y).
**Metrics:** test payment success rate 96 percent (target 99 percent).

Why amber: the bank approval risk pushes the launch past the committed milestone with probability 0.4; the criteria for amber are "risk of milestone slipping above 30 percent". Expected delay = 0.4 x 2 weeks = 0.8 weeks, so the PM adds a one-week buffer to the external plan and communicates "target 15 September, confirm on 1 September".

## 4. Pitfalls
- **Burying the ask.** Put decisions first.
- **Green until red.** Teams lose trust; use clear criteria and report amber early.
- **Long meetings to share information.** Send a note; meet to decide.
- **Escalating without options.** Bring a recommendation.
- **Over-promising dates to please.** A missed date costs more than a cautious one.

## 5. Try It
Draft a three-line message announcing that a feature will slip by 3 weeks.

<details><summary>Answer</summary>

"Repeat-order will release on 12 July, three weeks later than planned, because the stock-sync fix needs more testing. Impact: the pilot with 10 distributors starts after the release; no other roadmap items move. We will confirm on 1 July after load tests."
</details>

## 6. Recall
Q: Where should the decision needed go in an update?
A: At the top, with owner and deadline.

Q: What should an escalation include?
A: The issue, its impact, the options and a recommendation.

Q: Why define the meaning of green, amber and red?
A: So status is objective and early warnings are not hidden.

Q: How do you phrase an uncertain date honestly?
A: With a target, a confidence level and a date when it will be confirmed.

@@ 3 | TOPIC | Negotiation, Saying No and Managing Conflict | Finding agreements without damaging relationships | MUST
# Negotiation, Saying No and Managing Conflict

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Two children both want the last orange. One wants the juice, the other wants the peel for a cake. Asking "why do you want it?" lets both win. Negotiation is finding the interest behind each position.

## 2. How It Works
**Interest-based negotiation** (principled approach): separate people from the problem; focus on interests, not positions; invent options for mutual gain; use objective criteria; know your alternative if there is no agreement (BATNA, best alternative to a negotiated agreement).

**Process:**
1. Prepare: your goals, their likely interests, your BATNA, trade-offs you can offer.
2. Listen: ask open questions; restate what you heard.
3. Explore interests and constraints.
4. Generate options (at least three).
5. Evaluate against criteria (strategy, metric, capacity).
6. Agree and write down what was decided, by whom, by when.

**Saying no well:**
- Start with the goal behind the request.
- Explain the trade-off ("if we add this, we delay X, which supports goal Y").
- Offer an alternative (smaller, later, a different way to meet the need).
- Be clear and kind; do not leave a vague maybe.
- Log the request and the reason.

**The "yes, if" and "not now" forms:** "Yes, if we drop the price list this quarter" and "Not now: it is in Later; we will revisit after the payments pilot."

**Conflict types:** about facts (settle with data), about goals (escalate to strategy), about methods (run experiments), about values (clarify principles).

**Common negotiation tools:** anchoring (the first number influences), concession patterns (trade, do not give away), time pressure (do not decide under artificial deadlines), and silence.

**Decision rules:** consensus where practical, disagree and commit where needed, with a named decider.

```mermaid
flowchart LR
    REQ["Request (position)"] --> INT["Ask why: find the interest"]
    INT --> OPT["Generate options"]
    OPT --> CRI["Test against goals and capacity"]
    CRI --> AGR["Agree, record and follow up"]
```

## 3. Worked Example
A distributor's CEO asks ShopSetu to build a custom report in 2 weeks (position). The PM asks why. Interest: the distributor's board meets monthly and wants to see order trends by area.

Options:
1. Custom report: 4 person-weeks, only for this distributor.
2. Scheduled export (CSV) of orders with area and date: 3 days, helps all distributors.
3. Add a standard "orders by area" dashboard: 3 weeks, planned in Later.

Criteria: impact on retention of a top-10 distributor (high), reuse, and capacity (budget 10 percent for such requests). Cost of option 1: 4 person-weeks = about 1 person-month; the quarter's flex budget (10 percent of 16.8) is 1.7 person-months, so affordable but spends 60 percent of the flex. Chosen: option 2 now (3 days, 0.15 person-months) and a commitment to include the dashboard in the next quarter's discovery. The CEO accepts because the board gets its data by month-end. Result written down and shared. Cost saved: 1.0 - 0.15 = 0.85 person-months.

## 4. Pitfalls
- **Negotiating positions.** Dig for interests.
- **Vague maybes.** They create future conflict; say yes, no, or not now with reason.
- **Winning an argument and losing the relationship.** Aim for agreement, not victory.
- **Giving concessions without trades.** Ask for something in return.
- **Decisions not written down.** People remember differently.

## 5. Try It
Respond to: "Sales needs a WhatsApp ordering channel by next month."

<details><summary>Answer</summary>

Ask what outcome Sales needs (more orders from shops that do not use the app?). Options: a pilot with a WhatsApp number routed to the order desk; improve app onboarding; defer WhatsApp. Decide against capacity and the metric, and answer with a reason and next date.
</details>

## 6. Recall
Q: What is a BATNA?
A: Your best alternative to a negotiated agreement, which sets your walk-away point.

Q: How do you say no constructively?
A: Start from their goal, explain the trade-off, offer an alternative and be clear.

Q: Position versus interest?
A: A position is what someone asks for; an interest is the reason behind it.

Q: What is disagree and commit?
A: Voicing disagreement, then fully supporting the decision made by the decider.

@@ 3 | TOPIC | Decision-Making Frameworks and Working with Engineering and Sales | DACI, RACI, trade-off discussions and shared goals | SHOULD
# Decision-Making Frameworks and Working with Engineering and Sales

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
When many cooks decide the menu, nothing gets cooked. A good kitchen has a head chef who decides after hearing the team. DACI makes that explicit: who drives, who approves, who contributes, who is informed.

## 2. How It Works
**DACI:**
- **Driver**: runs the process, gathers input, makes sure a decision happens.
- **Approver**: single person who makes the final call.
- **Contributors**: provide input and expertise.
- **Informed**: told about the decision.

**RACI** (Responsible, Accountable, Consulted, Informed) suits ongoing responsibilities; DACI suits one-off decisions.

**Decision record:** the question, options, criteria, decision, rationale, date, owner. Keep a log.

**Reversible versus irreversible decisions:** decide reversible ones fast with less data; slow down for irreversible ones (pricing commitments, architecture lock-in, regulatory choices).

**Working with engineering:**
- Bring problems and outcomes, not only solutions.
- Share customer evidence and metrics.
- Involve the tech lead in discovery early.
- Respect estimates; discuss scope, not pressure.
- Protect time for quality and debt.
- Understand constraints (architecture, security, operations).

**Working with sales and customer success:**
- Treat them as a source of market signal; collect and structure requests (problem, customer, deal size, frequency).
- Offer roadmap views with honest confidence.
- Give them language for customers ("planned pilot, not a promise").
- Close the loop on requests.

**Working with design and data:** include in the trio; agree what evidence is needed before committing.

**Handling the "HiPPO" (highest paid person's opinion):** bring data and a framework; ask to test; keep it respectful.

```mermaid
flowchart TB
    D["Driver: collects input and proposes"] --> A["Approver: decides"]
    C["Contributors: engineering, sales, finance"] --> D
    A --> I["Informed: wider team"]
```

## 3. Worked Example
Decision: "Should ShopSetu hold customer funds in a wallet or settle directly between retailer and distributor?"

DACI: Driver = PM; Approver = CEO; Contributors = Engineering lead, Finance, Legal, Head of Sales; Informed = whole company.

Options and criteria (score 1 to 5):

| Criterion (weight) | Wallet | Direct settlement |
|---|---|---|
| Regulatory simplicity (5) | 1 | 4 |
| Customer experience (3) | 5 | 3 |
| Engineering effort (3) | 2 | 4 |
| Revenue potential (4) | 5 | 3 |

Weighted totals: Wallet = 5x1 + 3x5 + 3x2 + 4x5 = 5 + 15 + 6 + 20 = 46. Direct = 5x4 + 3x3 + 3x4 + 4x3 = 20 + 9 + 12 + 12 = 53. Direct settlement wins at 53 versus 46, mainly because of regulation (verify current Bangladesh Bank rules with legal). The decision is reversible in the sense that a wallet can be added later, so the approver chooses direct settlement now and records "revisit after licence feasibility study in Q4". The decision log lists the date, the options, the scores and the revisit trigger.

## 4. Pitfalls
- **No named approver.** Decisions drift; name one.
- **Consensus as a requirement.** It slows work; seek input, then decide.
- **Bringing solutions only.** Share the problem and let engineering propose.
- **Sales requests handled ad hoc.** Use a structured intake.
- **Unrecorded decisions.** Re-debated later; keep a log.

## 5. Try It
Assign DACI roles for "choose a payment gateway vendor".

<details><summary>Answer</summary>

Driver: PM; Approver: engineering lead or head of product (one person); Contributors: finance, legal, security, support; Informed: sales and the wider company.
</details>

## 6. Recall
Q: What does DACI stand for?
A: Driver, Approver, Contributors, Informed.

Q: Why distinguish reversible from irreversible decisions?
A: Reversible decisions can be made quickly; irreversible ones deserve more analysis.

Q: How should sales requests be captured?
A: With the problem, customer, deal size and frequency in a structured log.

Q: What is a decision log for?
A: Recording the question, options, rationale and owner so decisions are not re-argued.
