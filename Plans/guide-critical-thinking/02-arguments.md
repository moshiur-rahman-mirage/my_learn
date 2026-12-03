@@ 1 | MODULE | Phase 2 — Arguments, Charity and Clear Language | Reconstructing, mapping and fairly criticising arguments, logic, fallacies and clear writing |
# Phase 2 — Arguments, Charity and Clear Language

**Goal of this phase:** Take arguments apart and rebuild them fairly, including your own, then write so your claims can be checked.

**The big question:** *What exactly is being claimed, what supports it, and is the support good enough, including when the argument is mine?*

**Guiding analogy: a code review for reasoning.** In Phase 1 you studied the machine that writes the code: a mind with shortcuts and motives. Phase 2 teaches you to review the code itself. A good reviewer first understands what the change is trying to do (find the conclusion), reads it in its best light (charity), traces the logic step by step (validity), checks the inputs (premises and sources), and writes comments that are specific and checkable (clear language). A reviewer who skims and says "looks wrong to me" helps no one. Neither does one who only reviews other people's code.

How the weeks build:
- **Week 6:** the anatomy of an argument. Premises, conclusions, hidden assumptions, examples and analogies (Weston, Sinnott-Armstrong).
- **Week 7:** fairness and visibility. Rapoport's rules for criticising well (Dennett) and argument maps that make structure visible (van Gelder).
- **Week 8:** deduction. Validity versus soundness, and the conditional ("if… then") errors that show up in specs and debugging.
- **Week 9:** the everyday, non-deductive arguments: from authority, about causes, and the fallacies, treated as questions rather than labels.
- **Week 10:** clear language, a cumulative review, and Mastery Check 1.

**By the end of this phase you will be able to:** put any argument (an RFC, an op-ed, your own Slack message) into numbered premise–conclusion form with its hidden premises, map a real disagreement, restate an opposing view well enough that its holder would accept it, spot invalid conditional reasoning in debugging, and apply a personal 10-question checklist. Mastery Check 1 tests all of this against outside critique.

@@ 2 | MODULE | Week 6 — The anatomy of an argument | Reconstruct an argument in standard form, including unstated premises. | MUST
# Week 6 — The anatomy of an argument

**Time this week:** about 110 min essential (200 min with every optional item). **Level:** Foundation → Intermediate.

| # | Item | Type | Time | Priority |
|---|---|---|---|---|
| 1 | Premises, conclusions, generalisations and analogies | Book chapters | 50 min | Essential |
| 2 | Why argue, and how to spot and complete arguments | Book chapters | 90 min | Recommended |
| 3 | Practice — Reconstruction drill | Practice | 60 min | Essential |

**Guiding question:** *What is this person actually claiming, and what would have to be true for the claim to follow?*

Weston gives you short, practical rules for building and checking arguments, including arguments from examples and from analogy. Sinnott-Armstrong (recommended) explains why arguing is worth doing at all, and how to find arguments hidden in ordinary language: the words that mark premises and conclusions, the words that show where an arguer feels exposed, and the unstated premises you have to supply. The reconstruction drill applies both to three real texts, one of them yours. This is the foundation for everything else in Phase 2: you can't evaluate an argument until you've laid it out.

**Suggested order:**
1. Session 1: Weston introduction and chs. I–III; turn the rules into questions.
2. Session 2: Sinnott-Armstrong Part I and early Part II (or the first weeks of the free Coursera course).
3. Session 3: the reconstruction drill.
4. Session 4: brain dump, cards and journal reflection.

**Start-of-week recall (no notes):**
1. What is the testing effect, and why does rereading feel better than it works?
2. Which two study techniques did Dunlosky rate highest?
3. Name one illusion from Phase 1 (explanatory depth, fluency, introspection) and the habit that counters it.

@@ 3 | TOPIC | Premises, conclusions, generalisations and analogies | Reconstruct an argument in standard form, including unstated premises. | MUST
# Premises, conclusions, generalisations and analogies

> **Source:** [A Rulebook for Arguments (4th or 5th ed.)](https://openlibrary.org/search?title=A+Rulebook+for+Arguments&author=Weston) — Anthony Weston · Book chapters · ~50 min · Essential
> **What to read:** Read the introduction and the first three chapters (general rules for short arguments; arguments by example/generalisation; arguments by analogy). Short and dense — each rule is a question you can ask of any argument.

## 1. Why It Matters
Most disagreements at work never get as far as evaluating an argument, because nobody has laid one out. People trade conclusions ("We should use GraphQL") and impressions ("REST is old"), and the louder or more senior voice wins. Weston's short book gives you the basic moves: separate premises from conclusion, check the premises, and test the two most common kinds of everyday argument, generalising from examples and reasoning by analogy. Each rule becomes a question you can ask in any meeting, and those questions grow into your personal checklist in Week 9.

## 2. Big Picture
**Analogy: a building inspection.** An inspector doesn't ask "Do I like this house?" They ask specific questions: Is the foundation solid? Are the beams the right size for the load? Is this extension built to the same standard as the original? An argument is a structure too: the conclusion is the roof, the premises are the walls holding it up. Arguments from examples are like checking a few bricks to judge the whole wall: fine if the bricks you checked are typical. Arguments from analogy are like saying "this house will survive storms because a similar house did": only as good as the similarity in the ways that matter.

Weston's thesis: an argument is not a quarrel but an attempt to support a view with reasons. A few clear rules, each a question to ask, let you build arguments worth making and spot weak ones quickly.

## 3. Key Ideas

### What an argument is (Introduction)
For Weston, to give an argument is to offer **reasons (premises)** in support of a **conclusion**. Arguments are a way of *finding out* which views are better, not only of defending views you already hold. He presents the book as a set of rules, not a theory, and suggests reading it as a practical guide (chapter numbering differs between editions, so go by chapter titles).

### Rules for short arguments (ch. I)
The opening rules, in paraphrase:
- **Identify the premises and the conclusion.** Ask "What am I trying to prove?" first. Words like *so*, *therefore*, *thus* often mark conclusions; *because*, *since*, *given that* often mark premises.
- **Present ideas in a natural order.** Usually premises first, conclusion last, or conclusion first then reasons.
- **Start from reliable premises.** A valid-looking structure built on a doubtful premise is worthless.
- **Be concrete and concise.** Avoid abstract, vague language; give specifics.
- **Build on substance, not overreach.** Don't inflate claims or use emotionally loaded language in place of reasons.
- **Use consistent terms.** Keep each key term meaning the same thing throughout; shifting meanings hide gaps.

### Generalisations: arguments by example (ch. II)
Many arguments go from some cases to a general claim ("Our last three microservices had fewer incidents; microservices are more reliable"). Weston's tests:
| Rule (paraphrased) | Question to ask |
|---|---|
| Use more than one example | Is there enough evidence, or is this an anecdote? |
| Use representative examples | Are these cases typical of the whole group, or chosen because they fit? |
| Background rates may be crucial | Compared with what? What's the base rate in the population? |
| Statistics need a critical eye | How was the number produced, and what is the denominator? |
| Consider counterexamples | Are there known cases that go the other way? |

The "background rates" rule anticipates base-rate neglect (Weeks 14 and 16); "representative examples" anticipates selection effects and survivorship (Week 12).

### Arguments by analogy (ch. III)
An analogy argues that because two cases are alike in some respects, they are alike in another. Weston's central rule: **analogies require relevantly similar examples**. The question is not "Are they similar?" (everything is similar to everything in some way) but "Are they similar *in the respects that matter for the conclusion*?" He discusses William Paley's watch argument (from a watch's design to a designer of the world) as a classic analogy whose strength depends on how far the watch and the world are relevantly alike.

To test an analogy:
1. State the two cases and the conclusion carried from one to the other.
2. List the similarities the argument relies on.
3. List the differences, and ask whether any of them matter for the conclusion.

### What to do with these rules
Turn each rule into a question you ask by default. That's the exercise: by the end of Week 9 these questions become a short checklist.

## 4. Apply It
In a planning meeting, a product manager argues: "Spotify uses squads and tribes and they ship fast, so we should reorganise into squads." Tanvir runs Weston's questions. *Premises and conclusion:* conclusion "we should reorganise"; premises "Spotify uses squads" and "Spotify ships fast", with a hidden premise "squads cause Spotify's speed" and another "what works at Spotify will work for us". *Analogy:* relevantly similar? Spotify is far larger and has its own culture, and even people who worked there have said the model was more aspiration than practice. *Examples:* one company is one example, and a famous success at that. He doesn't say "that's wrong"; he asks for two comparable companies of their size and what problem the reorganisation would solve.

**Your exercise:**
1. Go through Weston's introduction and chs. I–III and list each rule.
2. Rewrite each rule as a question you could ask of any argument (e.g. "Are the examples representative?", "What's the background rate?", "Are the two cases similar in the ways that matter?").
3. Keep the list on one page of your journal titled "Argument questions v1".
4. Use at least two questions on real arguments this week and mark which ones produced something useful.

*Reflection: which question would have changed a decision you remember? Why didn't anyone ask it at the time?*

## 5. Read It Critically
Weston deliberately keeps things short, so the rules are heuristics, not a full theory of argument; real arguments often mix generalisation, analogy and causation in one paragraph. The book treats arguments mainly as written, one-directional texts; Week 7 (charity) and Sinnott-Armstrong add the social side of arguing with someone. Some rules, such as "use consistent terms", are easy to state and hard to apply in technical work, where words like "service", "scalable" or "done" quietly shift meaning. Editions differ in chapter numbering and some examples, so check the edition you have.

**Think about it:** Why are analogies so persuasive in engineering discussions even when they're weak?

<details><summary>Model answer</summary>

They're concrete and easy to picture (System 1 likes coherent stories, Week 2), and they borrow the credibility of a famous success. They also hide their premises: "do what Spotify did" smuggles in "Spotify's success came from that practice" and "our situation is relevantly similar". Making those hidden premises explicit is what weakens a bad analogy.
</details>

## 6. Recall
Q: According to Weston, what is an argument?
A: An attempt to support a conclusion with reasons (premises), and a way of finding out which views are better, not a quarrel.

Q: What is the first thing to do when building or analysing an argument?
A: Identify the conclusion (what is being argued for) and the premises supporting it.

Q: Give three of Weston's questions for an argument by example.
A: Is there more than one example? Are the examples representative? What's the background rate? (Also: are there counterexamples, and how were the statistics produced?)

Q: What makes an analogy strong?
A: The two cases are similar in the respects relevant to the conclusion, and the differences don't matter for it.

Q: Why does "use consistent terms" matter?
A: If a key word changes meaning mid-argument, the conclusion may not follow even though it seems to.

Q: A colleague says "Netflix moved to the cloud and it worked, so we should." Which rules apply?
A: Generalisation from one (unrepresentative, famous) example, and an analogy that needs relevant similarity; ask about base rates and differences in scale and needs.

Q: How does "background rates may be crucial" connect to later weeks?
A: It's base-rate neglect: ignoring how common something is in the population, covered in Weeks 14 and 16.

@@ 3 | TOPIC | Why argue, and how to spot and complete arguments | Use arguments as tools for understanding rather than winning; supply missing premises charitably. | SHOULD
# Why argue, and how to spot and complete arguments

> **Source:** [Think Again: How to Reason and Argue (2018)](https://openlibrary.org/search?title=Think+Again+How+to+Reason+and+Argue&author=Sinnott-Armstrong) — Walter Sinnott-Armstrong · Book chapters · ~90 min · Recommended
> **What to read:** Read Part I (Why to Argue) and the first half of Part II (spotting, stopping and completing arguments). Pay attention to 'assuring', 'guarding' and 'discounting' words — they show where an arguer is confident or exposed.
> **Note:** Free alternative: Duke's Coursera course 'Think Again I: How to Understand Arguments' (free to audit): https://www.coursera.org/learn/understanding-arguments

## 1. Why It Matters
Weston tells you how arguments should look; Sinnott-Armstrong shows how they actually appear in the wild, buried in ordinary language with half their premises unstated. He also makes the case *for* arguing in a polarised time: giving reasons is a way to understand people you disagree with, not just to beat them. For a new team lead, both halves matter. You'll spend a lot of time reading proposals and settling disagreements, and small words like "obviously" or "probably" tell you where to look.

## 2. Big Picture
**Analogy: a pull request with hidden dependencies.** A PR's diff looks self-contained, but it quietly relies on a config value, a library version or a database state that isn't in the diff. To review it properly you have to surface those dependencies. Everyday arguments are the same: the stated reasons rely on unstated premises, and the author's word choices ("clearly", "in most cases", "although") show where they feel secure and where they're exposed.

Sinnott-Armstrong's thesis: arguments are valuable because they let us exchange reasons and understand each other, which is especially needed when people are polarised. To use them well we need to spot them, see how arguers protect their premises, and complete them charitably with the premises they need.

## 3. Key Ideas

### Why argue (Part I)
Sinnott-Armstrong begins from political and social polarisation: people increasingly see opponents as stupid or malicious and stop talking. He argues that arguments, understood as **reasons offered to support a claim**, are a remedy rather than a cause. An argument in this sense isn't a fight. It shows *why* someone believes something, which builds understanding and mutual respect even without agreement. He distinguishes purposes of arguments: to **persuade**, to **justify** a belief, and to **explain** why something happened (check in the chapter for his exact terms).

### Spotting arguments: markers
- **Reason markers** (*because*, *since*, *for*) introduce premises.
- **Conclusion markers** (*so*, *therefore*, *thus*, *hence*) introduce conclusions.
A useful technique is **close analysis**: going through a passage word by word, marking each word's role, then laying out the argument in standard form (numbered premises, then "therefore" and the conclusion).

### Stopping the regress: assuring, guarding, discounting
Every premise can be questioned ("Why believe that?"), which threatens an endless chain of justification. Arguers use three kinds of words to deal with this:
| Kind | Words | What it does | What to check |
|---|---|---|---|
| **Assuring** | *certainly, obviously, clearly, studies show, experts agree* | Signals the claim is backed by some (unstated) authority or evidence | Is there really support? Assurance often appears where support is weakest |
| **Guarding** | *probably, many, most, may, in most cases* | Weakens the claim so it's harder to attack | Is the guarded claim still strong enough to support the conclusion? |
| **Discounting** | *but, although, even though, however, nevertheless* | Acknowledges an objection and sets it aside | Is the objection really outweighed? |

He also notes **evaluative words** (*good, bad, should, ought, right, wrong*) and how they carry judgements into an argument.

### Completing arguments: suppressed premises
Most real arguments are **enthymemes**: they leave premises unstated. To evaluate them you must add the missing premises, and you should add premises that are **charitable** (plausible, the kind the arguer would accept) and that make the argument work. If the only premise that makes it work is obviously false, that's a real weakness; if you add a silly premise the arguer didn't need, you've built a straw man (Week 9).

Steps of reconstruction (paraphrased):
1. Mark the conclusion and stated premises.
2. Put them in standard form.
3. Add suppressed premises needed for the conclusion to follow.
4. Check whether each added premise is plausible.
5. Note where assuring, guarding or discounting words appear.

## 4. Apply It
Tanvir reviews a design document: "Clearly, the current monolith cannot scale. Most of our latency comes from database contention, although caching has helped. So we should move to separate databases per service." *Clearly* is an assurance with no data behind it. *Most* is a guard: if it's 51%, the argument is weaker than it sounds. *Although caching has helped* discounts an alternative without showing it's insufficient. Suppressed premises: "separate databases would remove the contention" and "the costs of splitting are smaller than the benefit". Tanvir's review comments target exactly those points.

**Your exercise:**
1. Choose one opinion piece (news or blog) and one internal design document or proposal.
2. Highlight in three colours: **assuring** words, **guarding** words, **discounting** words.
3. For each assuring word, write whether real support is given anywhere.
4. For each discounting word, write the objection being set aside and whether it's really answered.
5. Write the main argument of one text in standard form, adding at least one suppressed premise.

*Reflection: which kind of word do you overuse in your own writing? What does that say about where you feel exposed?*

## 5. Read It Critically
Sinnott-Armstrong's diagnosis of polarisation is largely about US politics, and the claim that more arguing reduces polarisation is plausible but not well tested; some research suggests that exposure to opposing arguments can sometimes harden views. The assuring/guarding/discounting framework is a useful heuristic rather than a strict rule: "clearly" sometimes really is clear, and guarding can be honest calibration rather than evasion (Week 20 will encourage you to guard your own claims more). The book is based on a long-running Duke course and textbook, so its tools are well tested in teaching, if not in experiments.

**Think about it:** Is guarding ("probably", "in most cases") a weakness in an argument or a strength?

<details><summary>Model answer</summary>

It depends. Honest guarding reflects real uncertainty and makes a claim more likely to be true; that's calibration, which this course values. It becomes a weakness when the guarded premise is too weak to support the conclusion ("Some users want this, so we must build it"). The check is whether the conclusion still follows from the guarded version.
</details>

## 6. Recall
Q: Why does Sinnott-Armstrong think we should argue more, not less?
A: Arguments, as exchanges of reasons, help people understand and respect each other, which counters polarisation.

Q: What are assuring words, and what should you check when you see one?
A: Words like "clearly" or "studies show" that claim backing for a premise; check whether real support is given, as they often mark weak spots.

Q: What do guarding words do?
A: They weaken a claim (probably, most) to make it harder to attack; check whether the weaker claim still supports the conclusion.

Q: What do discounting words do?
A: They acknowledge an objection and dismiss it (although, but); check whether the objection is really outweighed.

Q: What is a suppressed premise?
A: An unstated premise the argument needs for its conclusion to follow.

Q: How do you add suppressed premises charitably?
A: Add plausible premises the arguer would accept and that make the argument work; avoid adding a weak premise they didn't need.

Q: "Obviously we need Kubernetes; most teams use it." Analyse the wording.
A: "Obviously" assures without support; "most teams" is a guard and an appeal to popularity; the suppressed premise is "what most teams use is right for us".

@@ 3 | TOPIC | Practice — Reconstruction drill | Apply standard-form reconstruction to real arguments, including your own. | MUST
# Practice — Reconstruction drill

> **Exercise** · ~60 min · Essential

## Goal
Build the core skill of Phase 2: turning prose into a numbered premise–conclusion argument, including hidden premises, and finding its weakest point. Do it on three real texts, one of them your own.

## Steps
1. **Collect three texts (5 min):** an op-ed, a technical proposal (RFC, design doc, ADR), and an argument you made recently (a Slack message, review comment or email).
2. **Find the conclusion of each (5 min).** Write it in one sentence. If you can't, the text may have several conclusions; pick the main one.
3. **List stated premises (15 min).** Number them P1, P2, … Remove rhetoric and repetition; keep the reasons.
4. **Add hidden premises (15 min).** Ask: "What else must be true for the conclusion to follow?" Mark added premises with an asterisk (*P3). Add them charitably: plausible ones the author would accept.
5. **Mark the weakest premise (10 min).** For each argument, circle the premise most likely to be false or least supported, and write one sentence on why.
6. **Reflect (10 min).** Was your own argument harder to reconstruct fairly? Write the answer in your journal.

## Template
```text
Source:
Conclusion (one sentence):

P1:
P2:
*P3 (hidden):
*P4 (hidden):
---------------------
C:

Weakest premise: P_ because…
Words that assure / guard / discount:
```

## Worked Example
**Tanvir's own argument** (Slack, last month): "We shouldn't adopt the new feature-flag service. Our last vendor tool took three months to integrate and we still have outages from it. Plus we can build flags ourselves in a week."

```text
Conclusion: We should not adopt the new feature-flag service.

P1: Our last vendor tool took three months to integrate.
P2: That tool still causes outages.
*P3 (hidden): The new service will be similar to the last vendor tool in integration effort and reliability.
P4: We can build our own feature flags in about a week.
*P5 (hidden): A home-built system will be as reliable as, and cheaper over time than, the vendor service.
*P6 (hidden): The main costs to compare are integration time and outages.
---------------------
C: We should not adopt the new service.
```

**Weakest premise:** \*P3. It generalises from one vendor to another with no evidence they're alike; it's a weak analogy (Weston ch. III). \*P5 is a close second: "a week" ignores maintenance, audit logs and the UI the vendor provides. Writing out \*P6 also shows the argument ignored ongoing cost entirely.

Tanvir notes it took him much longer to write the hidden premises for his own argument. When he wrote the message, it felt complete; the gaps were invisible from inside (the illusion of explanatory depth again, Week 4). He also noticed a temptation to state P3 in a stronger, more defensible form than he had actually believed.

## Reflect
- Was your own argument harder to reconstruct fairly? Did you catch yourself "improving" it as you wrote it out?
- Which hidden premise, once stated, made you least comfortable?
- In the proposal, did the author's assurance words sit next to the weakest premises?
- How would the conversation have gone if the hidden premises had been stated at the time?

## What Good Looks Like
- [ ] Three real arguments, one of them your own.
- [ ] Each conclusion stated in one sentence.
- [ ] Premises numbered; hidden premises marked and stated charitably.
- [ ] The premises, if true, would actually support the conclusion (check: could they all be true and the conclusion false?).
- [ ] A weakest premise identified for each, with a reason.
- [ ] A written reflection comparing your own argument with the others.

@@ 2 | MODULE | Week 7 — Charity, steelmanning and argument mapping | Use a small set of practical habits for fair, productive criticism. | MUST
# Week 7 — Charity, steelmanning and argument mapping

**Time this week:** about 135 min essential (175 min with every optional item). **Level:** Intermediate.

| # | Item | Type | Time | Priority |
|---|---|---|---|---|
| 1 | Thinking tools: mistakes, Rapoport's rules, Sturgeon's law | Book chapters | 75 min | Essential |
| 2 | Why practice and argument mapping work | Academic article | 40 min | Recommended |
| 3 | Practice — Map a real disagreement | Practice | 60 min | Essential |

**Guiding question:** *How do I criticise an argument fairly and usefully, and how do I see its whole structure at once?*

Week 6 taught you to lay out an argument. This week adds two things. Dennett's "dozen general thinking tools" are habits for criticising well: Rapoport's rules (restate the other view so well its holder thanks you before you criticise it), Sturgeon's law, and alarms for words like "surely". van Gelder's paper explains why thinking skills improve only with deliberate practice and why making reasoning *visible* in a map helps. The practice row combines them: map a real disagreement, then steelman the side you oppose. This is the antidote to Week 3's soldier mindset: you can't defend a position against a view you've restated better than its holders.

**Suggested order:**
1. Session 1: Dennett, first six tools.
2. Session 2: Dennett, remaining tools; pick a tool for each day.
3. Session 3: van Gelder; then start the map.
4. Session 4: finish the map and the Rapoport restatement; journal.

**Start-of-week recall (no notes):**
1. Write Weston's tests for an argument by example and an argument by analogy.
2. What are assuring, guarding and discounting words, and what should you check for each?
3. What is a suppressed premise, and how do you add one charitably?

@@ 3 | TOPIC | Thinking tools: mistakes, Rapoport's rules, Sturgeon's law | Use a small set of practical habits for fair, productive criticism. | MUST
# Thinking tools: mistakes, Rapoport's rules, Sturgeon's law

> **Source:** [Intuition Pumps and Other Tools for Thinking (2013)](https://openlibrary.org/search?title=Intuition+Pumps+and+Other+Tools+for+Thinking&author=Dennett) — Daniel C. Dennett · Book chapters · ~75 min · Essential
> **What to read:** Read the section 'A Dozen General Thinking Tools' (about 45 pages, very short chapters). Focus on: using mistakes, reductio ad absurdum, Rapoport's rules (restate the other view so well its holder thanks you before you criticise it), Sturgeon's law, Occam's broom, the 'surely' alarm, rhetorical questions, and 'deepities'.
> **Note:** Free taste: Dennett's 2013 Observer extract 'Daniel Dennett's seven tools for thinking': https://www.theguardian.com/books/2013/may/19/daniel-dennett-intuition-pumps-thinking-tools

## 1. Why It Matters
Knowing how to take arguments apart can make you worse company and no wiser: you become quick to spot flaws in others and slow to learn from them. Dennett's short section gives a set of thinking habits that point the other way: use your mistakes, criticise only after you've understood, expect most of any field to be weak, and notice the words that signal weak spots. For a team lead running design reviews and retros, Rapoport's rules alone can change the tone of every disagreement.

## 2. Big Picture
**Analogy: a carpenter's toolbox.** A carpenter doesn't carry one universal tool; they carry a dozen simple ones, each suited to a particular job: a level for checking, a plane for smoothing, a square for corners. Each is easy to use, but you have to know when to reach for which. Dennett offers a toolbox for thinking: small, named habits, each matched to a situation (criticising, evaluating a field, reading a slippery sentence).

Dennett's thesis: good thinking is not a single grand method but a collection of simple, portable tools, which he calls intuition pumps and other devices. The general ones in this section are about how to make and learn from mistakes, how to argue fairly, and how to detect tricks, including the ones you play on yourself.

## 3. Key Ideas

### Making mistakes
Dennett argues that mistakes are the raw material of progress: you try something, see how it fails, and adjust. The key is to make mistakes in the open, admit them quickly and study them rather than hide them. This is the same idea as blameless postmortems (Week 24) and Galef's scout mindset (Week 3).

### Reductio ad absurdum, by parody of reasoning
A **reductio** shows a claim is false by showing it leads to an absurd or contradictory consequence. Dennett treats it as an everyday tool ("If that were true, then… which is ridiculous"), while warning that the "absurd" consequence must really follow, or you've built a straw man. Week 8 treats it formally.

### Rapoport's rules
Named after the game theorist Anatol Rapoport, these are Dennett's rules for composing a successful critical commentary on an opponent's view (paraphrased):
1. Re-express your target's position so clearly, vividly and fairly that they say, "Thanks, I wish I'd thought of putting it that way."
2. List any points of agreement, especially if they're not matters of general agreement.
3. Mention anything you have learned from your target.
4. Only then are you permitted to say so much as a word of rebuttal or criticism.

Why it works: your target is more receptive, you are forced to understand the view before attacking it, and you often discover your criticism was aimed at a weaker version. It's the same idea as **steelmanning**, the opposite of a straw man.

### Sturgeon's law
Named after the science-fiction writer Theodore Sturgeon: about 90% of everything is rubbish. Applied to thinking: don't judge a field, method or school by its worst examples, and don't waste your time attacking them. Find the best 10% and engage with that. Dennett warns against "cheap shots" at the weakest work in a field you dislike.

### Occam's razor and Occam's broom
**Occam's razor**: don't multiply entities beyond necessity; prefer simpler explanations, other things equal. **Occam's broom** (a term Dennett credits to the biologist Sydney Brenner) is the opposite, and a trick: quietly sweeping inconvenient facts under the carpet so a theory looks cleaner than it is. Ask: "What facts would a critic say were swept away here?"

### Using lay audiences as decoys
When experts explain their views to an intelligent non-expert audience, they must drop jargon and make assumptions explicit, which helps other experts understand them too. A version for you: explain your design to someone from another team before the architecture review.

### Jootsing
"Jumping out of the system" (a term from Douglas Hofstadter): creative breakthroughs often come from breaking a rule of the current system, but you can only break a rule usefully if you understand the system well.

### Three species of goulash
A pun on the name of the biologist Stephen Jay Gould: three rhetorical moves Dennett attributes to him. The most widely useful is **rathering**: "It's not X; it's rather Y", which presents a choice when both may be true or the middle ground is ignored ("Engineering isn't about writing code; it's rather about solving problems"). The other two, "piling on" and the "Gould two-step", are tricks of misrepresenting a target's view (check in the book for Dennett's descriptions).

### The "surely" alarm and rhetorical questions
- **"Surely"** often marks the point where an author is *not* sure and hopes you won't check. Dennett suggests treating it as an alarm: look hard at the sentence it's in. (Compare Sinnott-Armstrong's assuring words.)
- **Rhetorical questions** are often a substitute for an argument: "Who could seriously believe that…?" Answer them literally; sometimes the answer is "Many careful people, for good reasons."

### Deepities
A **deepity** is a statement that seems profound because it is ambiguous: on one reading it's true but trivial, on the other it would be important if true but is false. Dennett's example is "Love is just a word": true of the *word* "love", false (or meaningless) of love itself. Corporate versions: "Culture eats strategy for breakfast", "Data is the new oil".

| Tool | Use it when… |
|---|---|
| Rapoport's rules | Criticising someone's proposal or view |
| Sturgeon's law | Dismissing a whole field or technology |
| Occam's broom | A theory or post-mortem seems too neat |
| "Surely" alarm | Reading confident prose |
| Rhetorical questions | Someone asks a question instead of arguing |
| Deepity check | A slogan feels profound |

## 4. Apply It
In a design review, a senior engineer proposes event sourcing for the order system. Tanvir's instinct is to say "It's overkill." Instead he uses Rapoport's rules: he restates the proposal ("You want a full audit trail and the ability to rebuild state for the disputes team, and you think a CRUD model will keep producing reconciliation bugs"). The engineer says "Exactly, and also replay for testing." Tanvir lists agreement (the reconciliation bugs are real), says what he learned (he hadn't known how much time support spent on disputes), and only then raises his concern: operational complexity for a team with no event-sourcing experience. The discussion moves to a smaller option, an append-only audit table, which both accept.

**Your exercise:**
1. Choose six or seven tools from the section (for example Rapoport's rules, Sturgeon's law, Occam's broom, the "surely" alarm, rhetorical questions, deepities, using mistakes).
2. Assign one tool to each working day this week.
3. Use that day's tool deliberately at least once, in a meeting, code review, document or conversation.
4. Log it each evening: the situation, what you did, what happened, and whether the tool helped.
5. At the end of the week, mark the two tools you'll keep using.

*Reflection: which tool felt most unnatural to use? Is the discomfort a sign it's useless, or a sign it targets a habit you have?*

## 5. Read It Critically
Dennett's tools are practical wisdom from a philosopher, not research findings; they're presented with wit and examples rather than evidence that they work. Some are aimed at his own opponents in philosophy of mind, so the examples carry polemical weight. Sturgeon's "90%" is a joke figure, not a measurement. Rapoport's rules are powerful but costly in time and can be misused as a ritual ("Great point, but…") without real understanding. And Dennett himself was not always gentle with opponents, which shows how hard the rules are to follow.

**Think about it:** When would following Rapoport's rules be a bad idea?

<details><summary>Model answer</summary>

When the view is in bad faith or dangerous and restating it "vividly" would amplify it to a wider audience; when time is critical (during an incident, you need a decision, not a seminar); or when the "points of agreement" step would become empty flattery. Even then, the core idea, understanding a view before criticising it, still applies privately.
</details>

## 6. Recall
Q: State Rapoport's four rules in order.
A: Restate the view so well its holder thanks you; list points of agreement; mention what you learned from them; only then criticise.

Q: Why do Rapoport's rules make criticism more effective?
A: They force you to understand the view, make your target receptive, and stop you attacking a weaker version.

Q: What is Sturgeon's law, and how should it affect criticism?
A: About 90% of everything is rubbish; judge a field by its best work, not its worst.

Q: What is Occam's broom?
A: Sweeping inconvenient facts out of sight so a theory looks cleaner than it is.

Q: Why is "surely" an alarm word?
A: It often marks the point where an author is least sure and hopes the reader won't check.

Q: What is a deepity? Give an example.
A: An ambiguous statement that is true but trivial on one reading and important but false on another; e.g. "Love is just a word."

Q: How should you respond to a rhetorical question in a debate?
A: Answer it literally; it often hides a missing argument.

Q: How does Dennett's view of mistakes connect to blameless postmortems?
A: Both treat mistakes as the raw material of learning, to be exposed and studied rather than hidden.

@@ 3 | TOPIC | Why practice and argument mapping work | Understand the evidence that critical thinking improves through deliberate practice with visible reasoning. | SHOULD
# Why practice and argument mapping work

> **Source:** [Teaching Critical Thinking: Some Lessons from Cognitive Science (College Teaching 53(1), 2005)](https://doi.org/10.3200/CTCH.53.1.41-48) — Tim van Gelder · Academic article · ~40 min · Recommended
> **What to read:** Short and practical. Six lessons; the key ones are that critical thinking is hard, needs deliberate practice, and is helped by making the structure of reasoning visible (argument maps).

## 1. Why It Matters
Willingham (Week 1) left a sobering message: thinking skills transfer poorly and taught strategies help only modestly. van Gelder, a philosopher and cognitive scientist who taught critical thinking for years, agrees that it is hard, but argues that the right kind of practice works much better than the usual kind. His short paper is a design manual for how to practise, and it is the reason this course asks you to draw argument maps instead of only reading about arguments.

## 2. Big Picture
**Analogy: learning to play chess.** You can read a book about chess principles and still play badly. Strong players improve by playing many games, studying their mistakes with a coach, and, crucially, *looking at the board*. The board makes the whole position visible at once, so you can see relationships you'd miss in a list of moves. An argument written as prose is like a game described in notation; an argument map is the board.

van Gelder's thesis: critical thinking is a hard, high-level skill. Like other skills, it improves through **deliberate practice**, needs specific practice for **transfer**, benefits from some **theory**, must fight our tendency towards **belief preservation**, and is greatly helped by **argument mapping**, which makes reasoning visible.

## 3. Key Ideas

### The six lessons
| # | Lesson | Core idea | Where this course applies it |
|---|---|---|---|
| 1 | **Critical thinking is hard** | It's a late, effortful, unnatural achievement; most adults are not very good at it, even with education | Weeks 2–3 (why the mind takes shortcuts) |
| 2 | **Practice makes perfect** | Improvement needs *deliberate* practice: effortful exercises aimed at improving, with feedback, done a lot | Weekly practice rows, Week 25 |
| 3 | **Practise for transfer** | Skills don't transfer automatically; practise across many contexts and practise the transfer itself | Week 1 (your two domains) |
| 4 | **Some theory helps** | Knowing concepts (validity, fallacies, evidence types) helps you see what you're doing | Weeks 6, 8, 9 |
| 5 | **Belief preservation** | People tend to fit evidence to their existing beliefs; skill training must work against this | Weeks 3, 18, 19 |
| 6 | **Map it** | Argument mapping makes structure visible and supports the other lessons | Week 7 practice, Mastery Check 1 |

### Deliberate practice
van Gelder draws on the psychologist K. Anders Ericsson's research on expertise. Deliberate practice is not just doing the activity: it is practice designed to improve specific aspects of performance, at the edge of your ability, with **feedback**, repeated many times. A typical critical-thinking course offers little of this: students mostly hear lectures and write a few essays. That, van Gelder suggests, is one reason gains are usually small.

### Belief preservation
He describes the general tendency to protect existing beliefs: noticing supporting evidence more, scrutinising opposing evidence harder. (This is motivated reasoning from Week 3 and confirmation bias from Week 16.) Teaching students rules is not enough; they need practice in deliberately considering the other side.

### Why argument mapping helps
An **argument map** is a box-and-arrow diagram: the main claim at the top, reasons and objections beneath it, and evidence at the bottom. It helps because:
- Prose is linear, but argument structure is a tree; a map shows the tree directly.
- It makes hidden premises and gaps obvious (an arrow with nothing beneath it).
- It reduces working-memory load, so you can think about more of the argument at once.
- It allows precise feedback ("this reason doesn't support that claim").
van Gelder reports results from his own courses at the University of Melbourne, using mapping software, with pre/post gains on a standard critical-thinking test that were larger than typical for such courses (check the paper for the figures and conditions).

## 4. Apply It
Tanvir's team argues for a week about whether to replace their homegrown job scheduler. Discussion goes in circles. He draws a quick map on the whiteboard: main claim "Replace the scheduler with a managed service". Reasons: on-call pages, missing features. Objections: migration risk, cost. Under "on-call pages" he writes the evidence: 14 pages in three months, 11 from one bug. The map shows that the strongest reason rests mostly on one fixable bug. The conversation changes from "replace or not" to "fix that bug, then revisit in a quarter".

**Your exercise:**
1. Copy the six lessons into your journal as a table.
2. For each lesson, write whether this course plan already applies it, and where (use the table above as a start, but check against your own experience so far).
3. Mark the lessons you need to add or strengthen in *your* practice (e.g. "I don't get feedback on my reasoning from anyone").
4. For each gap, write one concrete change (e.g. "Ask a colleague to critique one argument map per month").

*Reflection: in which of your skills (coding, debugging, design) did you improve fastest? Which of the six lessons were present there?*

## 5. Read It Critically
This is a short, practical paper with a clear point of view. Its evidence for argument mapping comes partly from van Gelder's own courses and his collaborators, and he was involved in developing commercial argument-mapping software, which is a potential conflict of interest worth noting. Later reviews of argument mapping have found positive effects, but often smaller than early reports and with varied designs. "Deliberate practice" itself has been debated: later meta-analyses found it explains less of the variation in skill than early accounts suggested, and the popular "10,000 hours" rule is a simplification Ericsson himself disputed.

**Think about it:** How does van Gelder's view differ from Willingham's, and do they really disagree?

<details><summary>Model answer</summary>

Willingham stresses the limits: skills are bound to knowledge and taught strategies give modest gains. van Gelder is more optimistic: with deliberate practice, feedback and argument mapping, gains can be substantial. They largely agree on the diagnosis (it's hard, transfer is weak) and differ in emphasis and in which interventions they've seen. Both imply the same practical plan: lots of feedback-rich practice on real, varied material.
</details>

## 6. Recall
Q: Name van Gelder's six lessons.
A: Critical thinking is hard; practice makes perfect; practise for transfer; some theory helps; beware belief preservation; map it.

Q: What makes practice "deliberate"?
A: It targets specific weaknesses at the edge of your ability, involves feedback and is repeated a lot; it's not just doing the activity.

Q: What is an argument map?
A: A diagram with the main claim at the top, reasons and objections below it, and evidence at the leaves, showing how they support or oppose each other.

Q: Why does mapping help reasoning?
A: It shows the tree structure prose hides, reveals gaps and hidden premises, lowers memory load and allows precise feedback.

Q: What is belief preservation?
A: The tendency to fit evidence to existing beliefs, giving support more weight than opposition.

Q: What caution applies to van Gelder's evidence on mapping?
A: Much of it comes from his own courses and software, and later reviews find smaller, more variable effects.

@@ 3 | TOPIC | Practice — Map a real disagreement | Represent a disagreement as a map of claims, reasons, objections and rebuttals, and steelman the side you oppose. | MUST
# Practice — Map a real disagreement

> **Exercise** · ~60 min · Essential
> **Setup:** Paper, a whiteboard, or a text-based tool (e.g. Argdown, https://argdown.org) all work.

## Goal
Represent a real disagreement as an argument map, then restate the side you oppose so well that someone who holds it would accept your version (Rapoport's rules).

## Steps
1. **Pick a live disagreement (5 min).** A team decision is best (a technology choice, process change, priority call); a public debate works too. It must be one where you hold a view.
2. **Write the main claim (5 min).** One sentence, at the top. Phrase it as a claim, not a question: "We should move to trunk-based development."
3. **Add reasons and objections (20 min).** Directly under the claim, add reasons (supporting) and objections (opposing). Under each, add the next layer: why believe this reason? What rebuts this objection? Mark hidden premises.
4. **Add evidence at the leaves (10 min).** Where possible, end each branch with evidence: data, incidents, a source. Branches ending in opinion are visible gaps.
5. **Rapoport restatement (15 min).** Write the side you *oppose* as a short paragraph, following Rapoport's rules: restate it vividly and fairly, list points of agreement, say what you learned from it, and only then add one line of criticism.
6. **Check it (5 min, later).** If possible, show the restatement to someone who holds that view and ask, "Is this fair? What did I miss?" Record their answer.

## Template
```text
[CLAIM] ……………………………………
├── [REASON] ……………………
│     ├── [EVIDENCE] ……………
│     └── [HIDDEN PREMISE] ……
├── [REASON] ……………………
│     └── [OBJECTION] ………… → [REBUTTAL] …………
└── [OBJECTION] ………………
      ├── [EVIDENCE] ……………
      └── [REBUTTAL] …………

Rapoport restatement of the opposing view:
1. Their view, at its best:
2. Where we agree:
3. What I learned from it:
4. My one criticism:
Checked with a holder of the view? Their response:
```

## Worked Example
Disagreement: whether Tanvir's team should move from fortnightly releases to continuous deployment. Tanvir is in favour.

```text
[CLAIM] We should move to continuous deployment this quarter.
├── [REASON] Smaller changes are easier to debug.
│     └── [EVIDENCE] Last 3 release incidents each involved 40+ merged PRs.
├── [REASON] Faster feedback from users.
│     └── [HIDDEN PREMISE] Users notice and report small changes quickly. (no evidence yet)
├── [OBJECTION] Our test suite is too flaky to gate deployment.
│     ├── [EVIDENCE] 8% of CI runs fail and pass on re-run.
│     └── [REBUTTAL] We could fix the top 10 flaky tests first. (estimate: 2 weeks)
└── [OBJECTION] Support team needs release notes to answer customers.
      └── [REBUTTAL?] — none yet
```

The map shows one strong reason, one reason resting on an untested premise, and one objection with no rebuttal at all.

**Rapoport restatement** (of Priya, the QA lead, who opposes): "Your concern is that continuous deployment removes the last human checkpoint before customers see a change, while our automated tests can't yet be trusted to catch regressions; the fortnightly release is, in effect, our safety net. We agree that big-batch releases have caused incidents and that the flaky tests are a real problem. I hadn't realised how much the support team depends on release notes. My one concern is that the safety net is catching problems we create by batching." Priya reads it and adds: "Also, the regulated payment flows need sign-off." Tanvir hadn't known that. The map gets a new branch.

## Reflect
- Which branch of your map ended in opinion rather than evidence? Was it on your side?
- How hard was step 1 of Rapoport's rules? Where did you want to slip in criticism early?
- If you checked with someone, what did they correct? What does that say about your understanding before?
- Did mapping change your confidence in your own view? By how much?

## What Good Looks Like
- [ ] The main claim is one clear, debatable sentence.
- [ ] Both reasons *and* objections appear, at least two levels deep.
- [ ] Hidden premises are marked; leaves show evidence or are clearly marked as gaps.
- [ ] The restatement follows all four Rapoport rules in order.
- [ ] A holder of the opposing view would recognise it (best: they said so).
- [ ] You recorded at least one thing you learned.

@@ 2 | MODULE | Week 8 — Deduction, conditionals, necessary and sufficient | Tell validity from soundness; spot affirming the consequent and denying the antecedent. | MUST
# Week 8 — Deduction, conditionals, necessary and sufficient

**Time this week:** about 85 min essential (135 min with every optional item). **Level:** Intermediate.

| # | Item | Type | Time | Priority |
|---|---|---|---|---|
| 1 | Valid forms and common invalid forms | Book chapter | 40 min | Essential |
| 2 | Validity and soundness, more formally | Open textbook | 50 min | Recommended |
| 3 | Practice — Conditionals at work | Practice | 45 min | Essential |

**Guiding question:** *When does a conclusion really follow from its premises, and how do "if… then" statements trip us up?*

So far you've judged arguments informally. This week adds the precise core of logic. Weston's chapter on deductive arguments gives the handful of valid forms you'll actually use (modus ponens, modus tollens, chains, disjunctions, dilemmas, reductio), and *forall x* (recommended) gives exact definitions: an argument is **valid** if the premises can't all be true while the conclusion is false, and **sound** if it's valid and the premises are true. The practice row applies this to two places engineers live: requirements ("only if", "unless") and debugging, where affirming the consequent is the classic error.

**Suggested order:**
1. Session 1: try the Wason selection task cold (in the practice row's setup), then Weston's deductive chapter.
2. Session 2: *forall x* Part I; build the four example arguments.
3. Session 3: the conditionals practice.
4. Session 4: brain dump, cards, journal.

**Start-of-week recall (no notes):**
1. State Rapoport's four rules in order.
2. What are Sturgeon's law, Occam's broom and a deepity?
3. Name at least four of van Gelder's six lessons and the one this course relies on most.

@@ 3 | TOPIC | Valid forms and common invalid forms | Tell validity from soundness; spot affirming the consequent and denying the antecedent. | MUST
# Valid forms and common invalid forms

> **Source:** [A Rulebook for Arguments (4th or 5th ed.)](https://openlibrary.org/search?title=A+Rulebook+for+Arguments&author=Weston) — Anthony Weston · Book chapter · ~40 min · Essential
> **What to read:** Read the chapter on deductive arguments (modus ponens, modus tollens, hypothetical syllogism, disjunctive syllogism, dilemma, reductio ad absurdum).

## 1. Why It Matters
Most everyday arguments are not deductive, but the deductive forms are the skeleton inside many of them, and engineers use them constantly without naming them: "If the service is healthy, the health check returns 200; it didn't, so the service isn't healthy." Knowing the valid forms, and their invalid look-alikes, lets you spot broken reasoning in debugging, incident reviews and specifications in seconds. Weston's chapter is the shortest useful tour.

## 2. Big Picture
**Analogy: type-checking.** A type checker doesn't care whether your values are correct; it checks whether the *shape* of the program guarantees that, if the inputs are of the right type, the output will be too. Deductive logic is a type checker for arguments: a valid form guarantees that *if* the premises are true, the conclusion is true. It says nothing about whether the premises actually are true; that's a separate check, like testing with real data.

Weston's thesis: deductive arguments are those in which the conclusion follows with certainty from the premises, and a small number of standard forms cover most of the deductive reasoning we do. Learn them, and learn the invalid forms that look similar.

## 3. Key Ideas

### Deductive arguments
In a **deductive** argument, if the premises are true, the conclusion *must* be true. This contrasts with the inductive arguments of Weston's earlier chapters (examples, analogy, causes), where premises make a conclusion only more likely. Weston uses letters (p, q) to stand for sentences so the form is visible.

### The valid forms
| Form | Pattern | Engineering example |
|---|---|---|
| **Modus ponens** | If p then q. p. Therefore q. | If a migration runs, the schema version increments. The migration ran. So the version incremented. |
| **Modus tollens** | If p then q. Not q. Therefore not p. | If the cache were serving requests, the hit counter would rise. It didn't rise. So the cache isn't serving requests. |
| **Hypothetical syllogism** | If p then q. If q then r. Therefore if p then r. | If we drop the index, queries slow down. If queries slow down, the API times out. So if we drop the index, the API times out. |
| **Disjunctive syllogism** | p or q. Not p. Therefore q. | The failure is in the client or the server. Server logs show no errors and correct responses. So it's in the client. |
| **Dilemma** | p or q. If p then r. If q then s. Therefore r or s. | We either ship Friday or slip to next sprint. If we ship Friday, we skip load testing. If we slip, we miss the client demo. So we either skip load testing or miss the demo. |
| **Reductio ad absurdum** | Assume p. Derive a contradiction or absurdity. Therefore not p. | Suppose this ID generator never collides. It uses 16 random bits; with millions of IDs, collisions are certain. So the assumption is false. |

Weston also discusses **deductive arguments in several steps**: chaining forms together, which is how real proofs and debugging chains work.

### The invalid look-alikes
Two common mistakes resemble the valid conditional forms (Weston lists them in the fallacies appendix):
- **Affirming the consequent:** If p then q. q. Therefore p. ("If the cache is stale, users see old data. Users see old data. So the cache is stale.") Other causes can produce q.
- **Denying the antecedent:** If p then q. Not p. Therefore not q. ("If we add the index, queries get faster. We didn't add it. So queries won't get faster.") Something else might speed them up.

### Dilemmas and false dilemmas
A dilemma is only as good as its "p or q" premise. If there are other options (ship Friday *with* a reduced scope), it's a **false dilemma**, one of the most common tricks in planning discussions. Weston suggests looking for a third option, or "going between the horns".

### What to do with it
When someone draws a conclusion from an "if", ask: which form is this? If it's affirming the consequent or denying the antecedent, ask, "What else could produce this?" In logic terms: is the condition **necessary**, **sufficient**, or neither? (Practised in this week's exercise.)

## 4. Apply It
During an incident, a colleague says: "If the deploy broke it, error rates would jump right after 14:00. They jumped at 14:02. So the deploy broke it — let's roll back." That's affirming the consequent. Tanvir agrees rolling back is cheap and sensible, but asks the team to keep looking, because a traffic spike from a marketing email at 14:00 would produce the same symptom. A quick modus tollens test helps: "If the deploy caused it, the errors would appear only on the new version's pods." They check: errors appear on old pods too. So the deploy isn't the (only) cause.

**Your exercise:**
1. Read Weston's deductive chapter and write each form in letters (p, q, r).
2. For each of the six forms, write one example from your own work (code, incidents, planning, reviews).
3. For each example, write one line: are the premises actually true? (Validity is not truth.)
4. Write one example each of affirming the consequent and denying the antecedent that you have heard at work.

*Reflection: which form do you use most in debugging? Have you ever treated affirming the consequent as proof? What did it cost?*

## 5. Read It Critically
Weston's treatment is intentionally brief and informal. Real-world conditionals are often not strict ("If you deploy on Friday, you'll have problems" means "probably"), so applying deductive forms to them can make arguments seem more certain than they are. Disjunctive syllogism and dilemmas depend on the alternatives being exhaustive, which is rarely guaranteed outside logic. And affirming the consequent is not always worthless: in practice it's the shape of **abductive** reasoning (inference to the best explanation), which is legitimate if you check the alternatives (Week 13). The fallacy is treating it as certain.

**Think about it:** Debugging often reasons "If bug X, then symptom Y; we see Y; so probably X." Is that a fallacy?

<details><summary>Model answer</summary>

As a deduction, yes: it's affirming the consequent, and Y doesn't guarantee X. As a hypothesis, no: it's a reasonable inference to a candidate explanation. The discipline is to treat X as a hypothesis, list the other causes of Y, and look for a test that separates them (often a modus tollens: "If X, we'd also see Z; do we?").
</details>

## 6. Recall
Q: What is the difference between deductive and inductive arguments?
A: In a deductive argument, true premises guarantee the conclusion; in an inductive one they only make it more likely.

Q: State modus ponens and modus tollens.
A: Modus ponens: if p then q; p; so q. Modus tollens: if p then q; not q; so not p.

Q: What is affirming the consequent? Give an engineering example.
A: If p then q; q; so p (invalid). "If the DB is down, the API errors; the API errors; so the DB is down."

Q: What is denying the antecedent?
A: If p then q; not p; so not q (invalid). Something else could still bring about q.

Q: When does a dilemma fail?
A: When the "either/or" premise misses other options (a false dilemma).

Q: How does a reductio work?
A: Assume the claim, derive a contradiction or absurdity, and conclude the claim is false.

Q: Why is modus tollens useful in debugging?
A: It lets you rule out hypotheses: if cause X would produce effect Z and Z is absent, X is ruled out (assuming the conditional holds).

@@ 3 | TOPIC | Validity and soundness, more formally | Use the precise definitions of argument, validity and soundness. | SHOULD
# Validity and soundness, more formally

> **Source:** [forall x: Calgary – An Introduction to Formal Logic (free)](https://forallx.openlogicproject.org/) — P. D. Magnus, Tim Button et al. · Open textbook · ~50 min · Recommended
> **What to read:** Read Part I only (the first three short chapters: arguments, the scope of logic, other logical notions). Stop before symbolisation unless you enjoy it.

## 1. Why It Matters
"That's not logical" and "That doesn't follow" are used loosely in meetings to mean anything from "I disagree" to "that's surprising". *forall x* gives the precise definitions logicians use. Getting them exactly right pays off: it lets you separate two very different criticisms, "your reasoning is broken" (invalid) and "your facts are wrong" (unsound), and it explains why a true conclusion doesn't prove the argument for it was good.

## 2. Big Picture
**Analogy: a pipeline and its inputs.** Think of an argument as a data pipeline. **Validity** is a property of the pipeline: if correct data goes in, correct data must come out. **Soundness** is pipeline plus inputs: a valid pipeline *and* correct input data. A valid pipeline fed bad data can output garbage (valid but unsound). A buggy pipeline can occasionally output the right answer by luck (invalid, with a true conclusion). You need to check both the pipeline and the inputs.

The book's thesis for Part I: logic studies whether conclusions follow from premises, not whether premises are true. An argument is valid when there is no possible case in which all its premises are true and its conclusion false.

## 3. Key Ideas

### Arguments (ch. 1)
In logic, an **argument** is a set of sentences: some are **premises**, one is the **conclusion**. This is a technical sense, unrelated to quarrelling. The book shows how to identify premises and conclusions using indicator words and how to put an argument in standard form (premises listed, a line, then the conclusion).

### The scope of logic (ch. 2)
- An argument is **valid** if and only if it is *impossible* for all the premises to be true and the conclusion false. Validity is about the connection, not about actual truth.
- An argument is **sound** if and only if it is valid *and* all its premises are true. A sound argument's conclusion must be true.
- Logic is concerned with validity; checking whether premises are actually true is mostly a job for other kinds of knowledge (science, engineering, history).
- **Inductive** arguments (e.g. "every observed X was Y, so the next X will be Y") can be good arguments but are not valid in this strict sense; the premises could be true and the conclusion false.
The text also discusses how some arguments are valid because of their **form** (any argument of that shape is valid) and how some seem compelling for other reasons (check in the chapter for how the Calgary edition draws this distinction).

### Other logical notions (ch. 3)
- **Joint possibility (consistency):** sentences are jointly possible if they could all be true together. Inconsistent requirements are a familiar engineering version.
- **Necessary truths, necessary falsehoods, contingent sentences:** some sentences must be true, some can't be, most could go either way.
- **Necessary equivalence:** two sentences that must have the same truth value in every case.

### The four combinations
| | Premises all true | At least one premise false |
|---|---|---|
| **Valid** | Sound: conclusion must be true | Unsound: conclusion may be true or false |
| **Invalid** | Conclusion may be true or false | Conclusion may be true or false |

The key lesson in the table: **only** the top-left cell guarantees a true conclusion. A true conclusion tells you nothing about the argument's quality.

### Testing validity: the counterexample method
To show an argument is invalid, describe a possible situation where all premises are true and the conclusion false. In debugging terms: a single reproducible case where the premises hold and the conclusion fails is enough to show the reasoning is broken.

## 4. Apply It
In a postmortem, a colleague argues: "All our outages this year happened during deploys. Today's outage happened during a deploy. So it was caused by the deploy." Tanvir checks the form: the premises (if true) don't rule out a different cause that happened to coincide with a deploy, so the argument is invalid, even if the conclusion turns out to be true. A second argument: "Every request to service A goes through the gateway. The gateway logs every request. So every request to A is logged." That's valid, but Tanvir knows the gateway samples logs at 10% under load, so a premise is false: valid but unsound. Different flaws, different fixes.

**Your exercise:**
1. Read Part I (chs. 1–3) and write the definitions of argument, validity and soundness in your own words.
2. Build **two arguments that are valid but unsound** (correct form, at least one false premise). Use your work or daily life.
3. Build **two arguments that are invalid but have true premises and a true conclusion**.
4. For each of the four, explain in one line why it lands in its cell of the table.
5. Optional: describe a counterexample situation for each invalid argument.

*Reflection: when you hear an argument whose conclusion you already believe, do you check the reasoning as carefully? What does your answer say about Week 3?*

## 5. Read It Critically
Formal logic's notion of validity is precise but narrow. Most real arguments are inductive, probabilistic or depend on context, and judging them as "invalid" in the strict sense misses whether they're *strong*. Logic also takes premise truth as given, while in practice the hard work is usually there. *forall x* is a rigorous, free, open textbook and its definitions are standard; just remember that Weeks 9 and 11–15 deal with the messier, more common kinds of reasoning.

**Think about it:** Why can't you judge an argument by whether its conclusion is true?

<details><summary>Model answer</summary>

Because invalid arguments, and valid ones with false premises, can still have true conclusions by luck. A true conclusion doesn't show the reasoning would work in other cases. If you accept bad reasoning because you like the conclusion, you'll accept the same reasoning when it leads somewhere false, which is exactly how motivated reasoning (Week 3) slips in.
</details>

## 6. Recall
Q: Define validity precisely.
A: An argument is valid if it is impossible for all the premises to be true and the conclusion false.

Q: Define soundness.
A: An argument is sound if it is valid and all its premises are true.

Q: Can an invalid argument have true premises and a true conclusion?
A: Yes; validity is about whether truth is guaranteed, not whether it happens to hold.

Q: How do you show an argument is invalid?
A: Describe a possible situation in which all the premises are true and the conclusion is false (a counterexample).

Q: Why are inductive arguments not "valid" in the logician's sense?
A: Their premises can be true while their conclusion is false; they make the conclusion likely, not certain.

Q: Which combination guarantees a true conclusion?
A: Only a valid argument with all true premises (a sound argument).

@@ 3 | TOPIC | Practice — Conditionals at work | Apply conditional reasoning to specifications and debugging. | MUST
# Practice — Conditionals at work

> **Exercise** · ~45 min · Essential
> **Setup:** Before reading anything, try the Wason selection task (cards showing E, K, 4, 7; rule: 'If a card has a vowel on one side, it has an even number on the other'. Which cards must you turn over?). Answer: E and 7.

## Goal
Apply conditional reasoning where it matters most for you: making requirements precise (necessary vs sufficient conditions) and catching affirming the consequent in debugging.

## Steps
1. **Wason task first (5 min).** Do the selection task in the setup above *before* reading the answer. Note your choice. Most people pick E and 4; the correct answer is E and 7, because only a vowel with an odd number on the back (E with odd, or 7 with a vowel) could break the rule. Turning 4 can't falsify it. This is the confirmation pull (testing cases that could *confirm*) in its purest form.
2. **Learn the translations (5 min):**
   - "If A, then B": A is **sufficient** for B; B is **necessary** for A.
   - "A only if B": B is **necessary** for A (equivalent to "If A, then B").
   - "A if and only if B": each is necessary and sufficient for the other.
   - "A unless B": usually "If not B, then A".
3. **Rewrite five requirements (15 min).** Take five requirements from tickets, specs or policies at work. Rewrite each as an "if", "only if" or "unless" statement. Mark which condition is necessary and which is sufficient. Note any requirement whose original wording was ambiguous.
4. **Debugging story (15 min).** Find or recall a debugging story with affirming the consequent ("If the cache is stale, users see old data; users see old data; so the cache is stale"). List at least four other causes that fit the symptom.
5. **Design a test (5 min).** For the story, write one modus tollens test that would separate the hypotheses ("If the cache is stale, then bypassing the cache would show fresh data").

## Template
| # | Original requirement | Rewritten as conditional | Necessary condition | Sufficient condition | Ambiguity found? |
|---|---|---|---|---|---|
| 1 | | | | | |
| 2 | | | | | |

```text
Debugging story:
  If ___, then ___.        (conditional)
  We observed ___.         (consequent)
  So we concluded ___.     (affirming the consequent)
Other causes of the same symptom:
  1.  2.  3.  4.
Separating test (modus tollens): If ___, then we'd also see ___. Do we?
```

## Worked Example
**Requirements.** Tanvir's ticket says: "Users can export reports if they are admins." Rewritten: "If a user is an admin, they can export" makes admin *sufficient*. But the product manager meant "Users can export **only if** they are admins", which makes admin *necessary*: a different access rule. The original wording would let a developer also allow, say, managers. Another: "The job retries unless the error is a validation error" becomes "If the error is not a validation error, the job retries." Does a validation error mean "never retry"? The sentence doesn't say; he asks.

**Debugging story.** A customer sees an old price. Team reasoning: "If the cache is stale, users see old prices. This user sees an old price. So the cache is stale." They flush the cache; the problem returns next day. Other causes that fit: (1) the browser or CDN caches the page; (2) a read replica lags behind the primary; (3) the price update job failed for some products; (4) the user's region uses a different price list. Separating test: "If our cache were stale, the API with cache bypassed would show the new price." It shows the *old* price, so the cache is ruled out. The replica lag turns out to be the cause.

## Reflect
- What did you choose in the Wason task? Why did "4" feel relevant?
- Which requirement was ambiguous between necessary and sufficient? Who would have discovered that, and when?
- In your debugging story, how long did the team stay with the first hypothesis? What finally made them look elsewhere?
- Where else do you test only the cases that could confirm your idea (tests, A/B results, hiring)?

## What Good Looks Like
- [ ] Wason task attempted before reading the answer, and the error explained in your own words.
- [ ] Five real requirements rewritten, each with necessary and sufficient conditions marked correctly.
- [ ] At least one ambiguity found and a clarifying question written.
- [ ] A real debugging story in affirming-the-consequent form, with four or more alternative causes.
- [ ] A separating test that could actually rule a hypothesis out.

@@ 2 | MODULE | Week 9 — Induction, sources, causes and fallacies | Judge arguments from authority and causal arguments, and use fallacies as questions rather than labels. | MUST
# Week 9 — Induction, sources, causes and fallacies

**Time this week:** about 95 min essential (215 min with every optional item). **Level:** Intermediate.

| # | Item | Type | Time | Priority |
|---|---|---|---|---|
| 1 | Sources, causal arguments and fallacies | Book chapters | 50 min | Essential |
| 2 | How not to argue: fallacies and refutation | Book chapters | 90 min | Recommended |
| 3 | Fallacies in context | Encyclopedia article | 30 min | Optional |
| 4 | Practice — Your argument checklist | Practice | 45 min | Essential |

**Guiding question:** *How do I judge the everyday arguments that aren't deductive: "experts say", "X caused Y", and the familiar fallacies?*

Week 8 gave you certainty-preserving logic; most real arguments aren't like that. Weston's chapters on sources and causes cover two of the most common kinds: arguing from authority and arguing from correlation to cause. His fallacies appendix, Sinnott-Armstrong's Part III (recommended) and Dowden's encyclopedia article (optional) then treat fallacies, with an important twist: many "fallacies" are reasonable in some contexts, so a fallacy name is a *question to ask*, not a verdict. The practice row condenses everything from Weeks 6–9 into a checklist of no more than ten questions you'll actually use.

**Suggested order:**
1. Session 1: Weston on sources and causes; add questions to your list.
2. Session 2: Weston's fallacies appendix; Sinnott-Armstrong Part III if time.
3. Session 3: Dowden (optional); build the checklist.
4. Session 4: apply the checklist to two articles; journal.

**Start-of-week recall (no notes):**
1. Define validity and soundness, and give an example of a valid but unsound argument.
2. What is affirming the consequent, and why is it tempting in debugging?
3. Translate "A only if B" into an "if… then" statement. Which condition is necessary?

@@ 3 | TOPIC | Sources, causal arguments and fallacies | Judge arguments from authority and causal arguments, and use fallacies as questions rather than labels. | MUST
# Sources, causal arguments and fallacies

> **Source:** [A Rulebook for Arguments (4th or 5th ed.)](https://openlibrary.org/search?title=A+Rulebook+for+Arguments&author=Weston) — Anthony Weston · Book chapters · ~50 min · Essential
> **What to read:** Read the chapters on arguments about sources (authority) and arguments about causes, plus the appendix on fallacies.

## 1. Why It Matters
Two kinds of argument dominate working life. The first relies on sources: "The AWS docs say…", "Our principal engineer thinks…", "A Gartner report shows…". The second is about causes: "Since we adopted code reviews, bugs dropped." Neither is deductive, and both are often fine, but each has a characteristic way of going wrong. Weston gives a few sharp rules for each, plus a compact appendix of fallacies. This is also the bridge to Phase 3, where sources (Week 11) and causation (Week 13) get full weeks.

## 2. Big Picture
**Analogy: references and root causes in an incident review.** When you hire, you check references: Does this person actually know the candidate's work? Do they have a reason to oversell? Do other references agree? When you investigate an incident, you don't stop at "the error started after the deploy": you ask what else changed, whether the arrow could point the other way, and whether several factors combined. Weston's rules for sources are reference checks; his rules for causes are root-cause analysis.

Weston's thesis for these chapters: arguments from authority are legitimate when sources are cited, informed, impartial and cross-checked. Arguments about causes start from correlations, but a correlation has several possible explanations, and the job is to work towards the most likely one while expecting complexity.

## 3. Key Ideas

### Arguments about sources
Weston's rules, paraphrased as questions:
| Rule | Question |
|---|---|
| **Cite your sources** | Where exactly does this claim come from? Can I check it? |
| **Seek informed sources** | Is the source an expert on *this specific* question, with access to the facts? |
| **Seek impartial sources** | Does the source have a stake in the conclusion (vendor, competitor, political side)? |
| **Cross-check sources** | Do independent sources agree? |
| **Use the web with care** | Who is behind this page, and what do other sites say about it? (Some editions add more here.) |

Key point: an expert in one field is not automatically an authority in another, and an informed source with a strong interest needs cross-checking. Deferring to genuine, impartial, agreeing experts is not a fallacy; it's usually the rational move (see "Fallacies in context" this week).

### Arguments about causes
Weston's rules:
1. **Causal arguments start with correlations.** "A and B go together" is the evidence.
2. **Correlations may have alternative explanations.** The main ones:
   - **Chance** (small samples, coincidence).
   - **A common cause** (C causes both A and B).
   - **Reverse direction** (B causes A).
   - **Complex causation** (A and B cause each other, or many factors combine).
3. **Work towards the most likely explanation.** Compare the alternatives; prefer the one that explains the evidence best and fits what else you know.
4. **Expect complexity.** Most real effects have many causes; be suspicious of single-cause stories.

Example: "Teams that do more code reviews have fewer bugs." Chance? Possibly, if few teams. Common cause? Mature teams both review more and write fewer bugs. Reverse? Teams with fewer fires have time to review. The evidence alone can't decide; you need comparisons or experiments (Week 13).

### The fallacies appendix
Weston begins with what he calls the two great fallacies: **overgeneralising** (concluding too much from too few or unrepresentative examples) and **overlooking alternatives** (assuming one explanation or option when there are others). He then lists named fallacies alphabetically, briefly. A selection useful for work:
- **Ad hominem:** attacking the person instead of the argument.
- **Ad ignorantiam:** "No one has shown it's false, so it's true."
- **Ad populum:** "Everyone does it."
- **Ad verecundiam:** appeal to an authority who isn't qualified on this question.
- **Begging the question:** assuming the conclusion in the premises.
- **False cause / post hoc:** "It happened after, so it was caused by."
- **False dilemma:** only two options presented when there are more.
- **Slippery slope:** assuming one step will inevitably lead to an extreme.
- **Straw man:** attacking a weaker version of the view.
- **Equivocation:** a key word shifts meaning in mid-argument.
(Check the appendix in your edition for the full list.)

## 4. Apply It
Tanvir's director circulates a vendor white paper: "Teams using our observability platform resolve incidents 60% faster." Tanvir's source questions: informed? Yes, they have data. Impartial? No, it's their product. Cross-checked? No independent study. His causal questions: correlation between using the platform and resolving incidents faster. Common cause? Teams with budget for premium tools may also have mature on-call practices. Reverse? Teams that are already good may adopt better tools. Chance? Unknown sample. He replies: "Promising; can we trial it on one team and compare incident times with the other teams for a quarter?"

**Your exercise:**
1. Read the sources and causes chapters and the fallacies appendix.
2. Turn each rule into a question (as in Week 6), e.g. "Is the source impartial?", "What common cause could explain this correlation?"
3. Add the new questions to your "Argument questions" list from Week 6. Mark each new question with "W9".
4. For the two great fallacies (overgeneralising, overlooking alternatives), write one example each that you've seen at work.

*Reflection: which kind of source do you trust too easily? A senior colleague, a famous company's engineering blog, a familiar website?*

## 5. Read It Critically
Weston's rules are sound but brief; causation especially gets only a few pages, and he gives little guidance on how to *test* among alternative explanations (Week 13 does that). The source rules were written before today's information environment, and editions handle the internet differently; Caulfield's SIFT method (Week 11) is a more practical update. The fallacies appendix lists names with one-line definitions, which risks the label-collecting habit this course warns against. Treat it as a reference, not a list to memorise.

**Think about it:** Is "Our principal engineer says we should use Postgres" a fallacy?

<details><summary>Model answer</summary>

Not necessarily. It's a legitimate argument from authority if the principal engineer is informed on this question (databases, our workload), reasonably impartial (no strong personal stake), and consistent with other informed views. It becomes a fallacy if their expertise is in another area, if they have a strong bias (e.g. they built the current Postgres setup and will lose face otherwise), or if their word is used to shut down evidence to the contrary.
</details>

## 6. Recall
Q: Name Weston's tests for an argument from authority.
A: Is the source cited, informed (on this exact question), impartial, and cross-checked against independent sources?

Q: List four explanations of a correlation between A and B other than "A causes B".
A: Chance, a common cause, reverse causation (B causes A), and complex or mutual causation.

Q: What are Weston's two "great fallacies"?
A: Overgeneralising and overlooking alternatives.

Q: Why is deferring to experts often not a fallacy?
A: When the experts are informed on the exact question, impartial and in agreement, deferring to them is usually more reliable than your own judgement.

Q: "Since we added stand-ups, velocity rose." What questions do you ask?
A: Could it be chance? A common cause (new hires, easier sprint)? Reverse direction? Several factors at once? What comparison would tell?

Q: What does "expect complexity" mean for incident reviews?
A: Most failures have several contributing causes; be suspicious of a single root cause (a theme of Week 24).

Q: What is the difference between ad hominem and a legitimate concern about bias?
A: Ad hominem dismisses the argument because of the person; noting a source's stake is a reason to cross-check their claims, not to reject the argument outright.

@@ 3 | TOPIC | How not to argue: fallacies and refutation | Recognise fallacies of clarity, relevance and vacuity, and refute arguments constructively. | SHOULD
# How not to argue: fallacies and refutation

> **Source:** [Think Again: How to Reason and Argue (2018)](https://openlibrary.org/search?title=Think+Again+How+to+Reason+and+Argue&author=Sinnott-Armstrong) — Walter Sinnott-Armstrong · Book chapters · ~90 min · Recommended
> **What to read:** Read the second half of Part II (evaluating arguments) and Part III (How Not to Argue: avoiding fallacies; refuting arguments), plus the Conclusion 'Rules to Follow'.

## 1. Why It Matters
Weston's appendix names the fallacies; Sinnott-Armstrong explains *why* they fail, groups them into a few families you can actually remember, and, just as importantly, shows how to respond constructively. A list of thirty fallacy names is hard to use in the moment. Three families (unclear, irrelevant, empty) plus a handful of refutation techniques are something you can carry into a design review.

## 2. Big Picture
**Analogy: three kinds of bug.** Some bugs come from **ambiguous specs** (the code does what the words said, not what was meant). Some come from **wiring the wrong input** (the function works, but it's fed data that has nothing to do with the result). Some come from **circular dependencies** (A needs B, B needs A, so nothing is ever actually computed). Sinnott-Armstrong's three families of fallacy map neatly: **unclarity** (vague or ambiguous words), **irrelevance** (premises that don't bear on the conclusion) and **vacuity** (arguments that go in a circle or can't be tested).

His thesis: good arguments can be evaluated by standard criteria (validity for deduction, strength for induction), and bad arguments fail in recurring ways. Recognising these ways, and refuting arguments with care rather than labels, makes disagreements more productive.

## 3. Key Ideas

### Evaluating arguments (later Part II)
Sinnott-Armstrong distinguishes:
- **Deductive** arguments, judged by **validity** (as in Week 8).
- **Inductive** arguments, judged by **strength**: how likely the premises make the conclusion. He covers several kinds, including generalisations from samples, inferences to the best explanation, arguments from analogy, causal reasoning and probability (check in the book for exactly which he includes in which chapter).

### Fallacies of unclarity
- **Vagueness:** a word with blurry boundaries ("large", "scalable", "soon"), so the claim can't be checked. Not always bad, but vagueness at the crucial point is.
- **Ambiguity and equivocation:** a word with two meanings, used in one sense in a premise and another in the conclusion. Example: "The service is *stable* (no crashes this month), so we don't need to change it (*stable* = no new features required)."

### Fallacies of relevance
- **Ad hominem:** attacking the arguer instead of the argument.
- **Appeals to authority** that fail the tests from Weston (not expert on this question, biased, disputed).
- Appeals to emotion or popularity in place of reasons (check which ones he treats).
The test: even if the premise were true, would it bear on the conclusion?

### Fallacies of vacuity
- **Begging the question (circularity):** the premise assumes the conclusion. "This design is the most maintainable because it's the easiest to maintain."
- **Self-sealing arguments:** claims made immune to any possible evidence. "If the project failed, it's because people didn't follow the framework properly." Nothing could count against it.

### Refuting arguments
Sinnott-Armstrong treats refutation as a skill with several techniques (paraphrased):
| Technique | How it works |
|---|---|
| **Counterexample** | Show a case where the premises hold but the conclusion is false |
| **Reductio** | Show the claim leads to something unacceptable |
| **Parallel argument** | Build an argument of the same form with obviously true premises and an obviously false conclusion, to show the form is bad |

Combined with charity (Week 7), the goal is to find the real weakness of the strongest version, not to score points.

### Rules to follow (Conclusion)
The book closes with practical rules for arguing well, along the lines of: be curious, be humble about your own view, be charitable to others, ask questions, define your terms, look for areas of agreement, avoid insults and exaggeration, and know when to quit. (Check the Conclusion for his exact list.)

### Straw man
Not a fallacy *family* but the main failure of charity: attacking a distorted or weaker version of someone's position. The cure is Rapoport's rules.

## 4. Apply It
In a retro, a teammate says: "We should drop TDD. People who are against TDD say it slows us down, and look, our velocity is the lowest in the department." Tanvir sees three problems. First, a possible **equivocation**: "TDD" here means the team's unusual rule of 100% coverage, not test-first development in general. Second, a **straw man** risk on the other side: the TDD defender replies, "So you want no tests at all?", which no one proposed. Third, low velocity is linked to TDD without considering alternatives (Weston's "overlooking alternatives"). Tanvir asks each side to restate the other's view and to define "TDD" before arguing further.

**Your exercise:**
1. Read the second half of Part II, Part III and the Conclusion.
2. In recent material (news, Slack, meetings, design docs, social media), find one real example each of:
   - **equivocation** (a key word shifting meaning),
   - a **straw man** (a view attacked in weaker form),
   - **begging the question** (the conclusion assumed in a premise).
3. For each, write: the original text, why it fits the fallacy, and a charitable rewrite that avoids it.
4. For one of them, write a constructive refutation using a counterexample or parallel argument.

*Reflection: did you find any of these in your own writing? If not, did you look as hard there as elsewhere?*

## 5. Read It Critically
Classifications of fallacies vary between authors, and Sinnott-Armstrong's three families are a teaching device rather than a settled theory. Fallacy-spotting has a known risk: people use labels to dismiss arguments rather than engage with them ("That's ad hominem!"). The book warns against this, but the risk remains when learning many names. Dowden's encyclopedia article (next row) is a good corrective: many patterns are fallacious only in some contexts. His claims about arguments reducing polarisation (Part I) remain hopeful rather than demonstrated.

**Think about it:** Is a self-sealing argument always deliberate?

<details><summary>Model answer</summary>

No. People often drift into self-sealing positions through motivated reasoning: each time evidence goes against a cherished framework, they add an excuse ("it wasn't done properly"), until nothing could count against it. The test is to ask, "What result would show this is wrong?" If the honest answer is "none", the claim has become vacuous, whatever the intent.
</details>

## 6. Recall
Q: What are Sinnott-Armstrong's three families of fallacy?
A: Unclarity (vagueness, ambiguity), irrelevance (premises that don't bear on the conclusion), and vacuity (circularity, self-sealing).

Q: What is equivocation? Give a work example.
A: Using a word in two senses in one argument, e.g. "stable" meaning "no crashes" in a premise and "needs no changes" in the conclusion.

Q: What is begging the question?
A: Assuming the conclusion in a premise, so the argument goes in a circle.

Q: What makes an argument self-sealing?
A: It is framed so that no possible evidence could count against it.

Q: How does a parallel argument refute a bad argument?
A: It uses the same form with clearly true premises and a clearly false conclusion, showing the form doesn't guarantee its conclusion.

Q: How are inductive arguments judged, as opposed to deductive ones?
A: By strength (how probable the premises make the conclusion), not validity.

Q: What is the risk of learning fallacy names?
A: Using labels to dismiss arguments instead of understanding and engaging with them.

@@ 3 | TOPIC | Fallacies in context | Understand why many 'fallacies' are reasonable in some contexts (e.g. deferring to genuine experts). | NICE
# Fallacies in context

> **Source:** [Fallacies (Internet Encyclopedia of Philosophy)](https://iep.utm.edu/fallacy/) — Bradley Dowden · Encyclopedia article · ~30 min · Optional
> **What to read:** Read the opening sections on what a fallacy is; use the long A–Z list only as a reference.

## 1. Why It Matters
After two readings full of fallacy names, it's easy to start seeing fallacies everywhere and to treat every appeal to an expert or every "if we do this, then that follows" as an error. Dowden's encyclopedia entry corrects this. It explains what a fallacy actually is and shows that many named "fallacies" are reasonable moves in the right context. This protects you from becoming the colleague who shouts "slippery slope!" at every risk assessment.

## 2. Big Picture
**Analogy: a linter.** A linter flags patterns that are *often* bugs: an unused variable, a very long function, a broad exception catch. But a good engineer doesn't treat every warning as an error; sometimes the pattern is intentional and correct. Fallacy names are linter warnings for arguments: useful prompts to look closer, not automatic verdicts.

Dowden's thesis (in paraphrase): a fallacy is a kind of error in reasoning, and the named fallacies are patterns that frequently involve such errors. But whether a particular argument that fits the pattern is actually fallacious often depends on context: the evidence available, the goals of the discussion, and the strength of the specific premises.

## 3. Key Ideas

### What a fallacy is
Dowden treats a fallacy as a kind of error in reasoning, and notes that the term is used loosely and that there is no universally agreed definition or list. Many fallacies are **informal**: the error lies in the content or context, not in the logical form. A smaller group are **formal**: the form itself is invalid (affirming the consequent, Week 8).

### Fallacies are context-dependent
A pattern that's a fallacy in one setting can be good reasoning in another:
| Pattern | When it's fallacious | When it's reasonable |
|---|---|---|
| Appeal to authority | The "authority" isn't expert on this question, is biased, or contradicts consensus | Deferring to genuine experts who agree, on their own subject |
| Slippery slope | Each step is assumed inevitable without evidence | There's real evidence that one step makes the next likely (e.g. precedent effects) |
| Ad hominem | The person is attacked instead of the argument | The person's reliability *is* the issue (e.g. a witness with a record of lying) |
| Appeal to popularity | "Everyone uses it, so it's right" | Popularity is relevant evidence (e.g. a large ecosystem means more support and libraries) |
| Arguing from ignorance | "No one has disproved it, so it's true" | A thorough search would have found it if it existed ("we checked all logs; no access occurred") |

### Use the A–Z list as a reference
The bulk of the entry is a long alphabetical list of named fallacies with short descriptions and examples. Don't memorise it. Use it to look up a name when you meet one, and read the entry's discussion of why a pattern fails, not just its label.

### What to do with it
Turn every fallacy name into a question about the specific case: not "That's an appeal to authority" but "Is this authority expert on this exact question, and independent?" That's the format of your checklist this week.

## 4. Apply It
Tanvir's team debates whether to roll their own encryption for a file-sharing feature. One engineer says, "The security team and every cryptographer I've read say never roll your own crypto, so we should use a vetted library." Another objects: "That's an appeal to authority." Tanvir points out that it's a *legitimate* one: the advice comes from real experts on exactly this question, it's a broad consensus, and the team has no cryptography expertise to evaluate a custom design. Deferring here is the rational choice.

**Your exercise:**
1. Read the opening sections of the entry (what a fallacy is, and the discussion of context).
2. Find one real case, from work or public life, where an "appeal to authority" was the right move.
3. Write a short paragraph explaining why: who was the authority, why were they expert on that exact question, were they independent, and did other experts agree?
4. Add one line: what would have made it a fallacious appeal instead?

*Reflection: have you ever dismissed a good argument by naming a fallacy? What did the label let you avoid thinking about?*

## 5. Read It Critically
An encyclopedia article covers a lot of ground briefly; the long list includes some fallacies that overlap and some named so loosely that they're rarely useful. Philosophers disagree about whether "fallacy" should mean an invalid form, a violation of rules for good discussion, or simply a common error. Some argumentation theorists (for example Douglas Walton) treat many fallacies as legitimate argument schemes that become fallacious only when misused, which is close to the view taken here.

**Think about it:** Why is "Is this authority expert on this exact question, and independent?" more useful than the label "appeal to authority"?

<details><summary>Model answer</summary>

Because the label only says the argument fits a pattern; it doesn't say whether this instance is good or bad. The question forces you to check the actual conditions that make deferring reasonable or not, so you neither dismiss genuine expertise nor accept false authority.
</details>

## 6. Recall
Q: What is the difference between a formal and an informal fallacy?
A: A formal fallacy is an invalid logical form (e.g. affirming the consequent); an informal fallacy is an error in content or context.

Q: When is an appeal to authority reasonable?
A: When the authority is expert on this exact question, independent, and in line with expert consensus.

Q: When can a slippery-slope argument be reasonable?
A: When there is real evidence that each step makes the next likely.

Q: How should you use the long list of named fallacies?
A: As a reference to look up names, not as a list to memorise or a set of automatic verdicts.

Q: When is "we found no evidence of it" a reasonable argument?
A: When a thorough search would have found the evidence if it existed.

@@ 3 | TOPIC | Practice — Your argument checklist | Condense the rules into a short checklist you will actually use. | MUST
# Practice — Your argument checklist

> **Exercise** · ~45 min · Essential

## Goal
Condense everything from Weeks 6–9 into a personal checklist of at most ten questions, test it on two real articles, and keep only the questions that earn their place.

## Steps
1. **Gather (5 min).** Open your "Argument questions" list (Week 6, plus the W9 additions). It probably has 20–30 questions.
2. **Merge and cut (15 min).** Group similar questions and merge them. Rank by how often each would apply and how much it changes a judgement. Keep **no more than ten**. Phrase each as a question you can ask aloud in a meeting.
3. **Order them (2 min).** Put them roughly in the order you'd use them: understand first (conclusion, premises), then evaluate (sources, causes, alternatives), then check yourself.
4. **Test on two articles (20 min).** Choose two argumentative pieces: one from your field (an engineering blog post, an RFC) and one from outside (an op-ed, a finance or health article). Apply every question. Note which produced a useful finding.
5. **Prune (3 min).** Remove any question you never used. Replace it only if a gap appeared. Date the checklist "v1" and put it at the front of your journal.

## Template
| # | Question | Covers | Used on article 1? | Used on article 2? | Keep? |
|---|---|---|---|---|---|
| 1 | What exactly is the conclusion, in one sentence? | Week 6 | | | |
| 2 | What must be true for this to follow? (hidden premises) | Weeks 6, 8 | | | |
| 3 | | | | | |
| … | | | | | |
| 10 | | | | | |

## Worked Example
Tanvir's checklist v1:
1. What exactly is the conclusion, in one sentence?
2. What must be true for this to follow? (hidden premises)
3. Are the examples enough and representative? Compared with what base rate?
4. Is the analogy similar in the ways that matter?
5. Is the source expert on *this exact* question, and independent? Do others agree?
6. What else could explain this? (chance, common cause, reverse direction)
7. Does a key word change meaning, or is it too vague to check?
8. Is this a false choice? What's the third option?
9. Have I stated the opposing view so its holders would accept it?
10. Would I accept this reasoning if it supported the other side?

**Article 1**, a blog post, "Why we moved from microservices back to a monolith": Q1 helped (the conclusion was narrower than the title: "for teams under 20 engineers"). Q3 found one company's experience generalised to "most teams". Q6: the improvement coincided with halving the product scope, a strong alternative explanation. Q5: the author sells monolith consulting.

**Article 2**, a finance article, "Gold always protects against inflation": Q3 (selected periods), Q6 (other factors in those periods) and Q7 ("always" and "protects" both vague) did the work.

Q4 and Q8 weren't used on either article. Tanvir keeps Q8, because he knows false dilemmas are common in his planning meetings, but notes it should be tested there. He drops Q4 into a "spare" list.

## Reflect
- Which question produced the most useful finding? Why that one?
- Which question did you find hardest to apply honestly? (Often Q9 or Q10.)
- Did you apply the checklist as carefully to the article you agreed with?
- Where will you physically keep the checklist so you see it at the moment of use (review template, meeting notes, phone)?

## What Good Looks Like
- [ ] No more than ten questions, each one sentence, phrased so you could ask it aloud.
- [ ] Covers understanding (conclusion, premises), evaluation (examples, analogies, sources, causes, language) and self-checks (charity, symmetry).
- [ ] Applied fully to two real articles, one inside and one outside your field.
- [ ] Unused questions removed or deliberately kept with a reason.
- [ ] Saved as "v1" where you'll see it; you'll revise it after Mastery Check 1.

@@ 2 | MODULE | Week 10 — Clear language — review and Mastery Check 1 | Connect vague, inflated language with vague thinking, and write more precisely. | MUST
# Week 10 — Clear language — review and Mastery Check 1

**Time this week:** about 230 min essential (230 min with every optional item). **Level:** Intermediate.

| # | Item | Type | Time | Priority |
|---|---|---|---|---|
| 1 | Clear language and clear thought | Essay | 40 min | Essential |
| 2 | Writing as a test of understanding | Essay | 10 min | Essential |
| 3 | Practice — Cumulative review: Weeks 1–9 | Review | 60 min | Essential |
| 4 | Practice — Mastery Check 1: map and critique | Assessment | 120 min | Essential |

**Guiding question:** *Can I say clearly what I think, and can I analyse a substantial argument fairly, as judged by someone other than me?*

Two short essays close Phase 2. Orwell argues that vague, inflated language and vague thinking feed each other, which is why "plain, checkable language" is one of the mastery-check criteria. Graham argues that writing something down is the real test of whether you understand it, which is Week 4's illusion of explanatory depth applied to your own ideas. Then you consolidate: a cumulative recall of Weeks 1–9 without notes, and Mastery Check 1, in which you map and critique a 2,000-word argument and compare your self-score with an outside critic's. That comparison is the metacognitive point of the week. This week can take two weeks; don't compress it.

**Suggested order:**
1. Session 1: Orwell and Graham; the rewrite exercise.
2. Session 2: cumulative review (60 min, no notes first).
3. Sessions 3–4: Mastery Check 1 (map, critique, verdict, self-score). Send it for outside critique and compare when it returns.

**Start-of-week recall (no notes):**
1. Name Weston's rules for sources and the four alternative explanations for a correlation.
2. What are Sinnott-Armstrong's three families of fallacy? Give one example of each.
3. Write your 10-question checklist from memory, then compare it with the saved version.

@@ 3 | TOPIC | Clear language and clear thought | Connect vague, inflated language with vague thinking, and write more precisely. | MUST
# Clear language and clear thought

> **Source:** [Politics and the English Language (1946)](https://www.orwellfoundation.com/the-orwell-foundation/orwell/essays-and-other-works/politics-and-the-english-language/) — George Orwell · Essay · ~40 min · Essential
> **What to read:** Read the whole essay. Note the six rules at the end and Orwell's point that the rules are less important than the attitude behind them.

## 1. Why It Matters
Every phase of this course depends on clear claims: you can't map, test, forecast or learn from a statement that can't be checked. Orwell's 1946 essay is the classic case that sloppy, inflated language isn't just ugly, it lets writers avoid thinking and lets readers be misled. Workplace prose ("leverage synergies", "drive alignment", "we're on track") is a modern instance. This reading gives you both the diagnosis and a short set of rules, and it links directly to the "plain, checkable language" criterion in Mastery Check 1.

## 2. Big Picture
**Analogy: copy-pasted code.** A developer under pressure pastes in large blocks from elsewhere: it compiles, it looks professional, but nobody, including the author, fully knows what it does. Over time the codebase becomes a pile of borrowed fragments, and bugs hide in it. Orwell says much writing is built the same way, from ready-made phrases "tacked together", and that the result hides meaning from the reader and from the writer.

His thesis: the decline of language is not just a symptom of bad thinking but also a cause. Ugly, inaccurate language makes foolish thoughts easier; but the process is reversible. If you write clearly, you think more clearly, and political language, designed to make the indefensible sound acceptable, becomes harder to use.

## 3. Key Ideas

### The feedback loop
Orwell argues that a language becomes ugly and inaccurate because our thoughts are foolish, and the slovenliness of the language makes it easier to have foolish thoughts. Effect becomes cause and reinforces it. He compares it to a person who drinks because they feel a failure, and then fails more completely because they drink. Breaking the habit is possible, and it begins with the individual writer.

### Four faults of bad prose
Orwell quotes five passages by contemporary writers and identifies the faults they share:
| Fault | What it is | Modern workplace equivalent |
|---|---|---|
| **Dying metaphors** | Worn-out images used without thinking what they mean | "Move the needle", "boil the ocean", "low-hanging fruit" |
| **Operators or verbal false limbs** | Phrases that replace a simple verb with a noun plus padding | "Make a decision regarding" for "decide"; "drive the implementation of" for "build" |
| **Pretentious diction** | Fancy, foreign or scientific-sounding words to give dignity | "Leverage", "paradigm", "synergise" |
| **Meaningless words** | Words used with no agreed meaning, so claims can't be checked | "Robust", "world-class", "best-in-class", "scalable" (with no number) |

### Ready-made phrases do your thinking for you
His central image: modern prose consists less of words chosen for their meaning than of phrases tacked together like the sections of a prefabricated hen-house. Ready-made phrases save the writer the trouble of thinking, and they partly conceal your meaning even from yourself.

### Political language
Orwell's harshest point is that vague, euphemistic language is used to defend the indefensible. His famous examples describe violence in neutral, abstract terms (such as calling the bombing of villages "pacification"), so that readers don't picture what is actually happening. The workplace analogue is milder but real: "rightsizing" for layoffs, "a minor service degradation" for a four-hour outage.

### The writer's questions and six rules
Orwell suggests a scrupulous writer asks, of every sentence: What am I trying to say? What words will express it? What image or idiom will make it clearer? Is this image fresh enough to have an effect? And perhaps: Could I put it more shortly? Have I said anything that is avoidably ugly?

His six rules (paraphrased):
1. Never use a metaphor, simile or other figure of speech that you are used to seeing in print.
2. Never use a long word where a short one will do.
3. If it is possible to cut a word out, always cut it out.
4. Never use the passive where you can use the active.
5. Never use a foreign phrase, a scientific word or a jargon word if you can think of an everyday English equivalent.
6. Break any of these rules sooner than say anything outright barbarous.

He stresses that the rules are less important than the attitude behind them: let the meaning choose the words, not the other way round. Think in pictures or concrete terms first, then find words.

## 4. Apply It
Tanvir's quarterly update to his director reads: "We made significant progress on platform stability, leveraging improved observability to drive down incident volume, and remain on track to deliver key reliability initiatives." Applying Orwell, he asks what each phrase claims. "Significant progress" can't be checked. "Leveraging improved observability" hides what was done. "On track" says nothing about dates. Rewrite: "Incidents fell from 14 in Q2 to 6 in Q3. Most of the drop came from alerting on queue depth, which caught three problems before users noticed. The database upgrade is two weeks behind its 30 November target because of a vendor delay." It's longer in one place, shorter in others, and every claim can now be checked, including the bad news.

**Your exercise:**
1. Read the whole essay; mark the four faults and the six rules.
2. Find one vague paragraph from your workplace: a strategy statement, a status update, a job advert or your own message.
3. For each sentence, ask Orwell's questions: What is it trying to say? Could anyone check it?
4. Rewrite the paragraph so that **every claim could be checked**: add numbers, dates, names and concrete actions; cut dying metaphors and meaningless words.
5. Keep both versions in your journal and note which claims became *less* comfortable once they were checkable.

*Reflection: when you write vaguely, what is the vagueness protecting? (Recall Week 3: comfort, image, persuasion…)*

## 5. Read It Critically
Orwell's rules are style advice, not laws, and some have been criticised by linguists. The passive voice, for example, is often useful (and Orwell uses it in the essay himself), and short words are not always clearer. His claim that language shapes thought is plausible but loosely stated; modern research on language and thought gives a more limited picture. The essay is also a product of the 1940s: its examples come from wartime propaganda and Stalinism. Read it as an argument about the *attitude* of writing honestly and concretely, which holds up well.

**Think about it:** Why might people in organisations prefer vague language, even when they could write clearly?

<details><summary>Model answer</summary>

Because vague claims can't be shown wrong. "We're on track" protects image and comfort; precise dates and numbers create accountability and can be disproved. Vagueness also hides disagreement, which keeps meetings pleasant. Clear language is a small act of scout mindset: it accepts the risk of being visibly wrong in exchange for being understood and correctable.
</details>

## 6. Recall
Q: What is Orwell's feedback loop between language and thought?
A: Foolish thoughts produce sloppy language, and sloppy language makes foolish thoughts easier; but the loop can be reversed by writing clearly.

Q: Name Orwell's four faults of bad prose.
A: Dying metaphors, operators or verbal false limbs, pretentious diction, and meaningless words.

Q: What does Orwell mean by ready-made phrases?
A: Stock phrases strung together that save the writer from thinking and conceal meaning, even from the writer.

Q: State three of Orwell's six rules.
A: E.g. never use a long word where a short one will do; if a word can be cut, cut it; never use the passive where the active will do.

Q: What does Orwell say matters more than the rules?
A: The attitude behind them: letting the meaning choose the words, thinking concretely first.

Q: Why does Orwell's essay matter for critical thinking, not just writing?
A: Vague language hides unclear thinking and makes claims impossible to check or criticise.

Q: Rewrite "We're leveraging synergies to drive alignment" in Orwell's spirit.
A: Say what is actually happening, e.g. "The two teams now share one backlog and meet weekly to agree priorities."

Q: Give a modern example of euphemism in Orwell's sense.
A: E.g. "rightsizing" for layoffs, or "a minor service degradation" for a long outage.

@@ 3 | TOPIC | Writing as a test of understanding | Use writing to find gaps in your own thinking. | MUST
# Writing as a test of understanding

> **Source:** [Putting Ideas into Words (2022)](https://paulgraham.com/words.html) — Paul Graham · Essay · ~10 min · Essential
> **What to read:** Very short. Connect it to the illusion of explanatory depth (Week 4).

## 1. Why It Matters
In Week 4 you discovered that the feeling "I understand how this works" collapses when you try to explain it. Graham's short essay turns that discovery into a working method: write your ideas down, because writing is where you find out what you actually think, and where better ideas appear. It is also the reason this course asks for written thinking samples, critiques and memos, not just reading. For Mastery Check 1, writing the critique *is* the test of understanding.

## 2. Big Picture
**Analogy: compiling versus sketching on a whiteboard.** On a whiteboard, a design looks complete: boxes, arrows, everyone nods. When you actually write the code, the compiler asks questions the whiteboard never did: What's the type here? What happens when this is null? Which module owns this? Writing prose does for ideas what compiling does for designs. It forces every vague arrow to become a specific claim.

Graham's thesis: writing about something, even something you know well, usually shows you that you didn't know it as well as you thought. Putting ideas into words is a severe test, and the ideas you end up with after writing are better than the ones you started with.

## 3. Key Ideas

### Writing reveals gaps
Graham argues that when you write about a topic, you almost always discover things you hadn't thought through: steps you skipped, claims you can't support, cases you hadn't considered. The feeling of understanding was produced by not having to be specific (the illusion of explanatory depth again).

### Writing generates ideas, not just records them
His stronger claim is that writing is not merely transcribing finished thoughts. The act of trying to express an idea precisely forces you to fill gaps, and filling gaps produces new ideas. He suggests that a good deal of what ends up in an essay was discovered during the writing (paraphrase; check his exact wording).

### The severity of the test
Words are a demanding medium: a sentence either says something definite or visibly fails to. That makes writing a good **detector** of half-formed ideas, much as a test suite is a detector of broken code. Graham concedes that writing isn't the only way to have good ideas, and that some kinds of thinking (he mentions examples such as visual or physical skills; check in the essay) don't depend on words. But for ideas that *can* be put in words, he argues, if you haven't written them down you probably don't fully understand them.

### Connection to this course
| Week | Idea | How writing tests it |
|---|---|---|
| 4 | Illusion of explanatory depth | Writing a causal explanation reveals gaps |
| 5 | Retrieval practice | Writing from memory is retrieval |
| 6 | Hidden premises | Standard form forces unstated premises into view |
| 10 | Orwell | Vague words hide vague thought; precise words expose it |
| 21 | Decision journal | Written reasons can't be rewritten by hindsight |

## 4. Apply It
Tanvir is sure he knows why the team should adopt trunk-based development; he's argued it in meetings for months. Writing a one-page proposal, he gets stuck at "and this reduces merge conflicts." Does it? Only if branches were long-lived because of process, not because features are big. He realises the real problem is feature size and that trunk-based development would expose it, not solve it. The proposal he finally writes is about splitting features behind flags, a better idea that only appeared because he had to write the step down.

**Your exercise (this reading's exercise is the Mastery Check below):**
1. Before starting Mastery Check 1, write three sentences stating what you currently think of the essay you'll critique.
2. Do the mastery check (map, critique, verdict).
3. Afterwards, compare: what did writing the critique reveal that your three sentences missed? Note one idea that appeared only while writing.

*Reflection: in which part of your work do you most often "know" something you've never written down? What would writing it reveal?*

## 5. Read It Critically
This is a short personal essay by an essayist and investor, offered as experience and argument, not evidence. Its claim that people who don't write don't fully understand things is strong and hard to test; many skilled practitioners (surgeons, engineers, musicians) understand their work deeply in ways they find hard to express. The research on self-explanation and the illusion of explanatory depth supports the milder version: explaining in words reliably exposes gaps. Graham also writes from a culture that prizes essay-writing; talking an idea through with a sceptical colleague may serve some people as well.

**Think about it:** Is talking through an idea with a colleague as good a test as writing it?

<details><summary>Model answer</summary>

Partly. Talking does force some explanation, and a good questioner can find gaps fast. But conversation lets you wave hands, rely on shared context and skip steps when the listener nods; there's no fixed record to re-read. Writing is slower but more severe and leaves a record you can check later. The best combination is to write first, then have someone critique the writing.
</details>

## 6. Recall
Q: What is Graham's central claim?
A: Writing about something usually shows you didn't understand it as well as you thought, and the ideas you have after writing are better.

Q: Why does writing generate ideas, not just record them?
A: Trying to state ideas precisely forces you to fill gaps, and filling gaps produces new ideas.

Q: How does Graham's essay connect to the illusion of explanatory depth?
A: Both show that the feeling of understanding is unreliable until you produce an explicit explanation.

Q: What limit does Graham acknowledge?
A: Not all thinking depends on words; the claim applies to ideas that can be expressed in words.

Q: What's a practical habit based on this essay?
A: Before arguing a position in a meeting, write a one-page version of the argument and see where it breaks.

@@ 3 | TOPIC | Practice — Cumulative review: Weeks 1–9 | Retrieve and connect what you have learned, and find your gaps. | MUST
# Practice — Cumulative review: Weeks 1–9

> **Exercise** · ~60 min · Essential
> **Setup:** No new reading.

## Goal
Retrieve and connect nine weeks of learning without notes, find the real gaps, and re-study only those. This uses the retrieval practice from Week 5 at the scale of a whole phase and a half.

## Steps
1. **Recall without notes (40 min, about 4–5 min per week).** For each of Weeks 1–9, write a half-page on a blank sheet:
   - the **core idea** in one or two sentences,
   - **one example from your own life** or work,
   - **one question you still have**.
   Don't look anything up. If a week is blank, write "blank" and move on; that's useful data.
2. **Check (10 min).** Open your notes and flashcards. For each week, mark what you got right, what you got wrong and what you missed entirely.
3. **Mark gaps (5 min).** Make a short list of gaps: ideas missing or wrong. Rank them by importance for the rest of the course.
4. **Re-study only the gaps (5 min now, plus spare time this week).** Don't reread everything. For each gap, re-read the relevant section, then close it and write the idea from memory. Add or fix flashcards for it.
5. **Connect (optional, 5 min).** Draw lines between weeks: which ideas are the same idea in a different setting? (E.g. Week 4's illusion of explanatory depth and Week 10's Graham.)

## Template
| Week | Core idea (from memory) | Example from my life | Question I still have | Check: ✓ / ✗ / missed |
|---|---|---|---|---|
| 1 | | | | |
| 2 | | | | |
| 3 | | | | |
| 4 | | | | |
| 5 | | | | |
| 6 | | | | |
| 7 | | | | |
| 8 | | | | |
| 9 | | | | |

Gap list (ranked): 1. … 2. … 3. …

## Worked Example
Tanvir's recall, two entries:

**Week 3 (from memory):** "Soldier vs scout. We ask 'Can I believe it?' for things we like and 'Must I believe it?' for things we don't. Soldier mindset protects… comfort, self-esteem, belonging… and two more I can't remember." *Example:* rejecting the reviewer's race-condition comment. *Question:* how do I tell a motivated rejection from a justified one in the moment? *Check:* missed morale and persuasion and image. He had five of six slots blank-ish. Gap noted.

**Week 8 (from memory):** "Valid = if premises are true the conclusion must be. Sound = valid plus true premises. Affirming the consequent: If p then q, q, so p; invalid." *Example:* the stale-cache incident. *Question:* is inference to the best explanation just affirming the consequent with extra steps? *Check:* correct. He also wrote modus tollens but confused "only if" direction. Gap noted: "A only if B" means "if A then B".

**Gap list:** (1) Week 3's six protected needs; (2) "only if"; (3) Week 4: he remembered Flavell's "experiences" but not the other three parts; (4) Week 7: forgot two of van Gelder's lessons. He spends 25 minutes across the week on just these, writing each from memory after checking, and adds four cards.

Notice what he did *not* do: reread all his notes. Weeks 2, 5, 6 and 9 came back fine, so he left them alone.

## Reflect
- Which week came back most easily? Was it the one you studied most, or the one you *practised* most?
- Did any "example from my life" come easily for a week whose core idea you'd forgotten? What does that say?
- How accurate was your prediction, before starting, of which weeks you'd remember?
- Which open question is most worth bringing to Phase 3?

## What Good Looks Like
- [ ] All nine weeks attempted from memory before any checking.
- [ ] Each entry has an idea, a personal example and an open question.
- [ ] An honest check against notes, with gaps marked, not quietly fixed.
- [ ] A ranked gap list.
- [ ] Re-study limited to the gaps, each finished with a recall from memory and updated cards.

@@ 3 | TOPIC | Practice — Mastery Check 1: map and critique | Show that you can analyse a substantial argument fairly and clearly. | MUST
# Practice — Mastery Check 1: map and critique

> **Exercise** · ~120 min · Essential
> **Setup:** Choose a well-argued essay or internal proposal of about 2,000 words that you disagree with, or are unsure about.

## Goal
Show that you can analyse a substantial argument fairly and clearly, using every tool from Phase 2, and measure your metacognitive accuracy by comparing your self-score with an outside critique.

## Steps
1. **Choose the text (10 min).** A well-argued essay or internal proposal of about 2,000 words that you disagree with or are unsure about. Avoid texts you already agree with; they make charity too easy. Read it once straight through.
2. **Reconstruct (20 min).** Write the main claim in one sentence. List the key premises in standard form, including hidden ones (Week 6). Mark assuring, guarding and discounting words.
3. **(a) Argument map (25 min).** Main claim at the top; reasons and objections below; evidence at the leaves (Week 7). Mark weak or unsupported branches.
4. **(b) One-page charitable critique (30 min).** Open with a Rapoport-style restatement (Week 7). Then apply your checklist (Week 9): name the strongest objection to the argument and the weakest premise. Write in plain, checkable language (Week 10).
5. **(c) Verdict (5 min).** One sentence on whether the argument succeeds, with a % confidence that its main conclusion is true.
6. **Self-score (5 min).** Score yourself 0–2 on each of the five criteria below. Write down the total *before* any outside feedback.
7. **Outside critique (time varies).** Send the map, critique and verdict to a colleague, or to an AI assistant told to act as a harsh, specific reviewer using the same five criteria. Ask them to score each criterion 0–2 with a reason.
8. **Compare (15 min).** For each criterion, record your score, theirs and the gap. Write down where your self-assessment was off and why.

## Template
| Criterion | 0 | 1 | 2 | My score | Critic's score | Gap |
|---|---|---|---|---|---|---|
| Main claim stated in one sentence | Missing or wrong | Roughly right but vague or two claims | Precise; the author would agree | | | |
| Key premises, including hidden ones | Few or misread | Main stated premises only | Stated and hidden premises, charitably phrased | | | |
| Strongest objection identified | None or trivial | A real but not the strongest objection | The objection the author would most need to answer | | | |
| No straw men | Distorts the view | Minor distortion or uncharitable reading | The author would accept the restatement | | | |
| Plain, checkable language | Vague, inflated | Mostly clear, some unchecked claims | Every claim specific and checkable | | | |
| **Total (/10)** | | | | | | |

```text
Verdict: The argument [succeeds / partly succeeds / fails] because …
Confidence the main conclusion is true: __%
Where my self-assessment was off, and why:
What I'll do differently next time:
```

## Worked Example
Tanvir chooses an internal proposal by another team lead: "Adopt a four-day on-call rotation with mandatory handover meetings." He's sceptical.

His **main claim**: "We should replace weekly on-call with four-day rotations plus a 30-minute handover, because shorter shifts reduce fatigue-driven errors." His map shows two reasons (fatigue, knowledge sharing) and one objection the author raised (more handovers). Under "fatigue", the only evidence is a survey of eight engineers. Hidden premise: "Errors during incidents are mainly caused by fatigue, rather than missing runbooks."

His **critique** restates the proposal fairly, agrees that on-call fatigue is real, and says he learned that two recent incidents happened on day six of a shift. The strongest objection: the proposal doesn't show fatigue, rather than poor runbooks, caused the errors; the incident data could separate them. **Verdict:** partly succeeds; 55% that four-day rotations would reduce incident errors.

**Self-score:** 2, 2, 2, 2, 1 = 9/10.

**Critic** (a senior colleague): main claim 2; premises 1 ("you missed that the proposal assumes handovers will actually happen under load"); strongest objection 1 ("the bigger issue is that four-day rotations double the number of people on-call each month for a team of six"); no straw men 2; language 1 ("'poor runbooks' and 'fatigue' aren't defined; what would count?"). Total 7/10.

**Gap:** 2 points, both on the criteria he felt surest about. His note: "I was most confident on 'strongest objection', and that's where I was most wrong: I picked the objection *I* found most interesting, not the one most threatening to the proposal. Next time I'll list three objections and ask which one the author would least like to answer."

## Reflect
- On which criterion was the gap between your score and the critic's largest? Did you score too high or too low?
- Were you more confident about the criteria where you were wrong? (If so, that's Week 2's confidence-from-coherence in action.)
- Was it hard to be charitable to a text you disagree with? Where did you notice yourself slipping?
- Would your verdict's % confidence have been different if the conclusion had suited you better?

## What Good Looks Like
Score each 0–2 (scale in the template); 8–10 is a strong pass, 5–7 means revisit the weakest week, under 5 means redo the check with a new text after review.
- [ ] **Main claim** in one precise sentence.
- [ ] **Key premises**, stated and hidden, charitably phrased.
- [ ] **Strongest objection**, the one the author would most need to answer.
- [ ] **No straw men**: the restatement would satisfy the author.
- [ ] **Plain, checkable language** throughout.
- [ ] Plus the metacognitive part (not scored but essential): self-score written *before* feedback, an outside score, and a written explanation of the gap. Over the course, this gap should shrink.
