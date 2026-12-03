@@ 1 | MODULE | Phase 5 — Decisions, Uncertainty and Systems | Calibration, forecasting, decision quality, premortems, systems thinking and complex failure |
# Phase 5 — Decisions, Uncertainty and Systems

**Goal of this phase:** Make better decisions under uncertainty, learn from outcomes without hindsight bias, and see systems instead of events.

**The big question:** *How do I make good decisions when I can't know the outcome, and how do I learn from what happens without fooling myself?*

**Guiding analogy: a ship's navigator before GPS.** The navigator can't see the destination. She estimates position from speed, heading and time (a forecast), commits to a course (a decision), checks landmarks and stars to correct it (feedback), and keeps a logbook so the next voyage goes better. She also knows the sea is a system of currents and winds: steering harder against a current is often less useful than understanding where the current comes from. A storm that blows the ship off course does not prove she was a bad navigator, and a calm crossing does not prove she was a good one.

The five weeks build on each other:
- **Week 20** turns vague confidence into numbers you can score: probabilities, Brier scores and a forecasting log (Tetlock, Galef).
- **Week 21** separates the quality of a decision from the luck of its outcome (Duke), and starts every estimate from the outside view (Kahneman). You begin a decision journal.
- **Week 22** gives you lightweight processes that catch errors before you commit: the premortem, a 12-question checklist, and matching effort to how reversible a decision is.
- **Week 23** zooms out from single decisions to systems: stocks, flows, feedback loops, traps and leverage points (Meadows).
- **Week 24** looks at failure in complex systems (Cook, Google SRE), and closes with Pólya's method for solving problems.

**By the end of this phase you will be able to:** state forecasts as probabilities and score them; judge a past decision by what you knew at the time; run a premortem and a decision checklist on a real proposal; draw a causal loop diagram of a recurring problem and propose a higher-leverage fix; and write a blameless postmortem with several contributing factors. The forecasting log and decision journal you start here are the records you will score in Week 27.

@@ 2 | MODULE | Week 20 — Calibration and forecasting | Make, score and improve probabilistic forecasts. | MUST
# Week 20 — Calibration and forecasting

**Time this week:** about 180 min essential (180 min with every optional item). **Level:** Advanced.

| # | Item | Type | Time | Priority |
|---|---|---|---|---|
| 1 | What makes forecasters accurate | Book chapters | 100 min | Essential |
| 2 | How sure are you? | Book chapter | 35 min | Essential |
| 3 | Practice — Forecasting log | Practice | 45 min | Essential |

**Guiding question:** *When I say I'm "pretty sure", what number do I mean, and how often am I right at that number?*

Week 17 showed that intuition needs fast, clear feedback to become trustworthy, and that most of your judgements at work get almost none. This week builds that feedback deliberately. Tetlock explains how forecasting accuracy can be measured (Brier scores) and what separates the best forecasters from the rest: they start from base rates, update in small steps and treat their own judgement as something to debug. Galef's chapter turns calibration into a personal skill you can practise in minutes. The practice row starts the third running record of the course, a forecasting log, which you will score in Week 27.

**Suggested order:**
1. Session 1: recall, then *Superforecasting* ch. 1 and ch. 3.
2. Session 2: ch. 8 and the Ten Commandments appendix.
3. Session 3: Galef ch. 6 and its calibration practice; compare with your Week 1 score.
4. Session 4: set up the forecasting log and write all 15 forecasts.

**Start-of-week recall (no notes):**
1. What did you change your confidence to in Mastery Check 3, and what exactly moved it?
2. Why does Graham say discussions about religion and politics go badly, and what is his advice?
3. According to Mercier and Sperber, why are we better at judging other people's arguments than our own?

@@ 3 | TOPIC | What makes forecasters accurate | Make, score and improve probabilistic forecasts. | MUST
# What makes forecasters accurate

> **Source:** [Superforecasting: The Art and Science of Prediction (2015)](https://openlibrary.org/search?title=Superforecasting&author=Tetlock) — Philip E. Tetlock & Dan Gardner · Book chapters · ~100 min · Essential
> **What to read:** Read ch. 1 'An Optimistic Skeptic', ch. 3 'Keeping Score', ch. 8 'Perpetual Beta', and the Appendix 'Ten Commandments for Aspiring Superforecasters'. Note: Brier scores, the outside view first, then the inside view, and updating often in small steps.
> **Note:** Commandments summary from Good Judgment: https://goodjudgment.com/philip-tetlocks-10-commandments-of-superforecasting/

## 1. Why It Matters
Every engineering and life decision rests on a forecast: "this migration will take six weeks", "this candidate will do well", "this fund will beat inflation". Yet almost nobody keeps score, so nobody learns whether their forecasts are any good. Pundits keep their jobs whatever happens, and so do our own private hunches. Tetlock's research shows that forecasting accuracy can be measured, that some people are reliably better at it, and that the habits behind it can be learned. This reading turns the overconfidence of Week 17 into something you can track and train.

## 2. Big Picture
**Analogy: a weather forecaster versus a TV pundit.** When a weather forecaster says "70% chance of rain", you can check her: across all the days she said 70%, did it rain on about 70% of them? Over a few years she gets thousands of scored forecasts and her skill improves. A TV pundit says "the market could well crash". "Could well" can't be wrong, so it can't be scored, so the pundit never learns. The forecaster's numbers are the precise questions; the rain is the clear outcome; the scorecard is the feedback loop.

Tetlock and Gardner argue that good forecasting is possible within limits, that it needs precise questions, numerical probabilities and scoring, and that the best forecasters are distinguished less by raw intelligence than by how they think: they gather many perspectives, start from base rates and keep updating.

## 3. Key Ideas

### Ch. 1 — An optimistic skeptic
Tetlock's earlier project, *Expert Political Judgment* (2005), collected many thousands of predictions from a few hundred experts over roughly two decades. On average the experts did little better than chance on many questions, which gave rise to the famous joke that the average expert was about as accurate as a dart-throwing chimpanzee. Tetlock says this punchline was widely misread. The real finding was more nuanced: some experts did clearly better than others, and the difference depended on *how* they thought.

He is a **skeptic** because some things can't be forecast far ahead: small causes can have large effects (the "butterfly effect" from chaos theory), and accuracy falls towards chance as the time horizon lengthens. He is an **optimist** because forecasts a few months to about a year ahead can be made better than chance, and better still with practice.

The evidence comes from the **Good Judgment Project (GJP)**, run by Tetlock and Barbara Mellers. From 2011 a US intelligence research agency (IARPA) ran a forecasting tournament on geopolitical questions ("Will X happen before date Y?"). GJP recruited thousands of volunteers, scored every forecast, and beat the other research teams and the control group by wide margins. A small fraction of volunteers were consistently excellent; Tetlock calls them **superforecasters**. Ordinary people such as a retired irrigation worker were among them (check the chapter for the exact figures on GJP's margins).

### Ch. 3 — Keeping score
You can't improve what you can't measure, and forecasts are hard to measure for two reasons.

**1. Vague language.** Words like "a serious possibility" or "a fair chance" are read very differently by different people. The chapter tells cautionary stories from US intelligence in which a phrase meant to convey one level of risk was understood as something quite different by the readers who acted on it. The fix is to use **numbers**.

**2. One forecast can't be judged.** If you say 70% and it doesn't happen, were you wrong? Not necessarily: 70% events fail 30% of the time. Only **many** forecasts can be judged.

The tool is the **Brier score**, invented by the meteorologist Glenn Brier in 1950. It measures the distance between your forecasts and what happened. The simplest version, for a yes/no question, is:

> Brier = (probability you gave − outcome)², where outcome = 1 if it happened, 0 if not. Average it across all forecasts.

| Forecast | Happened? | Score (0–1 version) |
|---|---|---|
| 90% | Yes | (0.9 − 1)² = 0.01 |
| 90% | No | (0.9 − 0)² = 0.81 |
| 70% | Yes | 0.09 |
| 50% (hedge) | Either | 0.25 |

Lower is better; 0 is perfect. The book uses Brier's original formula, which adds the error on both "yes" and "no", so its scores run from 0 to 2 and a permanent 50% hedge scores 0.5. Both versions rank forecasters the same way; just don't mix them.

A Brier score combines two things:
- **Calibration:** when you say 70%, do things happen about 70% of the time?
- **Resolution:** do you dare to move away from 50% when you have reason to? A forecaster who always says 50% can be perfectly "calibrated" yet useless.

A score also needs a **benchmark**: compare it with a simple rule such as "nothing changes" or the base rate, because some questions are easy.

**Foxes and hedgehogs.** In the EPJ data, Tetlock borrowed an old line (via Isaiah Berlin): "The fox knows many things, but the hedgehog knows one big thing." **Hedgehogs** organised their thinking around one big idea or ideology and pushed every problem through it; they were confident and quotable. **Foxes** were pragmatic, drew on many ideas, used words like "however", and were more willing to admit error. Foxes beat hedgehogs on both calibration and resolution. Hedgehogs did especially badly on their own specialities, and the book notes that the more famous an expert was, the *less* accurate their forecasts tended to be. The media rewards a clear story, not accuracy.

The chapter ends with the image of the **dragonfly eye**: a dragonfly sees through thousands of lenses at once. Good forecasters combine many perspectives into one judgement.

### Ch. 8 — Perpetual beta
"Perpetual beta" is software language: a program that is never finished, always being improved. The chapter argues that the single strongest predictor of becoming a superforecaster was not intelligence but commitment to **updating beliefs and improving oneself** (check the chapter for how much stronger it was than intelligence).

Key points:
- **Learning needs clear, fast feedback.** Weather forecasters get it and become well calibrated; people who judge lies or long-term policy usually don't, and stay overconfident. (This is Kahneman and Klein's condition from Week 17.)
- **Postmortems for forecasts.** Superforecasters reviewed both misses *and* hits, asking whether they were right for the right reasons. A hit for the wrong reasons teaches the wrong lesson.
- **Beware hindsight.** After the fact, people "remember" being more certain than they were. Writing the forecast down is the only protection.
- **Grit and growth mindset.** Tetlock links the superforecasters' persistence to Carol Dweck's idea that ability can grow with effort.

The chapter closes with a composite portrait of the superforecaster: cautious, humble, non-deterministic, actively open-minded, intelligent, reflective, numerate, pragmatic, analytical, "dragonfly-eyed", probabilistic, a thoughtful updater, a good intuitive psychologist, with a growth mindset and grit.

### Appendix — Ten Commandments (in brief)
1. **Triage:** spend effort on questions where effort pays off, not on the impossible or the trivial.
2. **Break problems into parts** (as the physicist Enrico Fermi did with rough estimates): what would have to be true?
3. **Balance outside and inside views:** start from the base rate of similar cases, then adjust for specifics.
4. **Balance under- and overreacting to evidence:** update often, usually in small steps.
5. **Look for clashing causal forces:** list the reasons for *and* against.
6. **Distinguish as many degrees of doubt as the problem allows:** 60% and 70% are different claims.
7. **Balance under- and overconfidence,** prudence and decisiveness.
8. **Look for the errors behind your mistakes,** but beware hindsight.
9. **Bring out the best in others** and let them bring out the best in you (teams).
10. **Master the error-balancing bicycle:** you learn this by doing and getting feedback, not by reading.
11. **Don't treat the commandments as commandments:** they are guidelines, not laws.

## 4. Apply It
Tanvir's director asks whether the new search service will be ready for the March launch. Tanvir's habit is to say "Should be fine." This time he writes a number. First the outside view: of the last six services his department launched, two shipped on time and four slipped by two weeks or more. That gives a base rate of about 33%. Then the inside view: the team is experienced, but the service depends on a data-platform team that has missed its last two deadlines. He settles on 40% for "ready by March 1" and 80% for "ready by March 21". When the data team delivers early in February he updates to 55%, a small step and not a leap to "it's fine now".

**Your exercise:**
1. Pick three questions from your work that will resolve within two months (a release date, a metric, a hiring outcome).
2. For each, write the **outside view** first: what happened in similar cases? Give a base-rate percentage.
3. Then list two inside-view factors that push the number up or down, and write your final probability.
4. Write one piece of news that would move you by 10 percentage points or more.
5. Add all three to the forecasting log you build in this week's practice row.

*Reflection: when you wrote your first number, which came to mind first, the base rate or the story of this particular case? What does that tell you about your default?*

## 5. Read It Critically
The GJP evidence comes from one kind of question: geopolitical events, mostly resolving within a year, chosen so that they *could* be resolved. It says little about rare, high-impact events (Nassim Taleb's "black swans") or long horizons, and Tetlock himself admits accuracy fades with time. The "dart-throwing chimp" line is often quoted as "experts are useless", which the book explicitly rejects. The growth-mindset link is the weakest part: large studies and meta-analyses since 2015 have found growth-mindset interventions produce small average effects, so treat it as plausible, not proven. Finally, the superforecasters were selected from volunteers and kept being superforecasters, which is real evidence of skill, but some of their edge probably also reflected time, interest and numeracy.

**Think about it:** Your colleague says "Brier scores are pointless for us; every project is unique." What would you reply?

<details><summary>Model answer</summary>

Uniqueness is exactly why scoring helps. Each project is different in detail, but your *judgement* is the same instrument across all of them, and a Brier score measures the instrument. Over 20–30 forecasts you learn whether your "80%" behaves like 80% or like 55%, and that is useful whatever the next project looks like. "Every project is unique" is also the inside-view thinking that Week 21 warns about: unique projects still belong to reference classes.
</details>

## 6. Recall
Q: What did Tetlock's Expert Political Judgment study actually find, beyond the "chimp" joke?
A: Average experts did little better than chance on many questions, but some did clearly better, and the difference depended on their style of thinking (foxes beat hedgehogs).

Q: How do you compute a Brier score for a yes/no forecast (0–1 version)?
A: Square the difference between the probability you gave and the outcome (1 or 0), then average over all forecasts. Lower is better.

Q: Why can't a single forecast tell you whether a forecaster is good?
A: A 70% forecast is expected to fail 30% of the time; only many forecasts reveal whether the stated probabilities match reality.

Q: What is the difference between calibration and resolution?
A: Calibration: your stated probabilities match observed frequencies. Resolution: you move away from 50% when you have reason to, distinguishing likely from unlikely events.

Q: Why did hedgehogs forecast worse than foxes?
A: They forced every problem through one big idea, were overconfident and slow to admit error; foxes combined many views and updated more readily.

Q: What does "outside view first" mean in practice?
A: Start with the base rate for similar cases, then adjust for the specifics of this case.

Q: Why should you review forecasts that turned out right?
A: You may have been right for the wrong reasons; learning from that hit would reinforce a bad method.

Q: What did Tetlock find was the strongest predictor of becoming a superforecaster?
A: Being in "perpetual beta": a commitment to updating beliefs and improving oneself, more than intelligence.

Q: Why does vague language ("serious possibility") make learning impossible?
A: Different people read it as very different probabilities, and it can never be clearly wrong, so it produces no feedback.

@@ 3 | TOPIC | How sure are you? | Check whether your confidence matches your accuracy. | MUST
# How sure are you?

> **Source:** [The Scout Mindset (2021)](https://openlibrary.org/search?title=The+Scout+Mindset&author=Galef) — Julia Galef · Book chapter · ~35 min · Essential
> **What to read:** Read ch. 6 'How Sure Are You?' and do its calibration practice.

## 1. Why It Matters
Tetlock shows that confidence can be scored across many forecasts. Galef brings this down to the level of a single belief you hold right now. Most of us talk in two settings, "sure" and "no idea", and the words we use ("definitely", "probably") hide what we actually believe. This chapter teaches you to put a number on a belief and to check, with a quick quiz, whether your numbers mean anything. It is the personal, everyday half of calibration, and it lets you compare yourself directly with your Week 1 baseline.

## 2. Big Picture
**Analogy: a kitchen scale you have never tested.** It shows "500 g" and you trust it. Then one day you put a 1 kg bag of rice on it and it reads 1.3 kg. You don't throw the scale away; you learn that it reads about 30% high, and you correct for that. Your sense of confidence is the scale, a quiz of facts with known answers is the bag of rice, and the correction is calibration.

Galef argues that confidence should be **graded, not binary**, and that being well calibrated is a skill. You can measure it in a few minutes and improve it with practice. A scout doesn't aim to be certain; a scout aims for confidence that matches the evidence.

## 3. Key Ideas

### We like to feel certain
Certainty feels good and sounds good. Galef notes how often people, including experts, speak as if there were no room for doubt, and how natural that feels from the inside. The cost is that "I'm sure" stops carrying information. If you are "sure" of things that turn out right 70% of the time, your certainty is miscalibrated, and you take bets you shouldn't.

### Quantify your uncertainty
The first move is to replace words with **probabilities**. "Probably" might mean 60% to you and 85% to a colleague. A number forces you to decide what you actually believe, and makes later learning possible. Galef's point is not that every belief needs a decimal place, but that thinking "is this more like 60% or 90%?" changes how you act: how much you check, how much you hedge, how strongly you argue.

### Calibration practice
The chapter includes a short calibration quiz: factual statements (or questions with two possible answers) where you choose an answer and a confidence level from a fixed set, for example 55%, 65%, 75%, 85% or 95%. You then group your answers by confidence level and count how often you were right in each group (check the chapter for the exact format).

| Confidence you gave | Questions | Correct | Hit rate | Verdict |
|---|---|---|---|---|
| 55% | 8 | 5 | 63% | Fine |
| 75% | 10 | 6 | 60% | Overconfident |
| 95% | 10 | 7 | 70% | Badly overconfident |

On a calibration chart, a perfectly calibrated person's points lie on the diagonal. Most people's points fall *below* it at high confidence: their "95%" is right far less than 95% of the time. Galef reports that calibration tends to improve quickly with practice, because simply seeing your own chart changes how you use the numbers.

### The equivalent bet test
How do you find out what you really believe? Galef suggests imagining a choice between two bets for the same prize: one pays out if your belief is true, the other pays out if you draw a winning ball from a bag with a known mix of balls (say 4 winning balls out of 5, an 80% chance). If you would rather bet on the bag, your confidence in the belief is lower than 80%; adjust the bag until you are indifferent between the two. The test works because a hypothetical stake cuts through the social and emotional value of *sounding* sure. It is the same idea as Annie Duke's "Wanna bet?" in Week 21.

### Epistemic confidence is not social confidence
A related point runs through Galef's book (developed further in ch. 9): sounding sure in a meeting (social confidence) is different from being sure of a claim (epistemic confidence). You can speak calmly and decisively while saying "I think this is about 70% likely to work". Calibration does not require sounding timid.

### What to do with it
- Attach a percentage to beliefs that matter, privately at least.
- When you notice "I'm certain", run the equivalent bet test.
- Track a sample of your claims and check your hit rate at each confidence level.
- Treat a miss at 95% as more informative than a miss at 60%: it means your scale is off.

## 4. Apply It
In a sprint planning meeting, Tanvir hears himself say, "The caching fix will definitely solve the latency spikes." Afterwards he runs the equivalent bet test. Would he rather win a dinner if the fix works, or if he draws a winning ball from a bag with 9 winners out of 10? He picks the bag without hesitation. With 7 out of 10 he hesitates; with 6 out of 10 he would bet on the fix. His real confidence is about 65%. That changes his plan: he asks a colleague to add a latency dashboard and schedules a check after one week, instead of closing the ticket when the fix merges. (The fix reduced spikes by half; the other half came from a slow downstream service.)

**Your exercise:**
1. Do the chapter's calibration practice in one sitting, without looking anything up.
2. Group your answers by confidence level and work out the hit rate for each group. Sketch the calibration chart.
3. Open your sealed Week 1 calibration result (hits out of 10 for 90% ranges). Write both results side by side.
4. Write three sentences: Is the pattern the same (for example, overconfident at the top)? What has changed since Week 1? What one habit will you adopt this week?
5. Run the equivalent bet test on one belief you stated as "certain" this week, and record the number.

*Reflection: at which confidence level were you most wrong, and what kind of question was it? Is there a domain where your "sure" deserves less trust?*

## 5. Read It Critically
A trivia quiz measures calibration on trivia; calibration on your own projects or investments may differ, because there motivation is stronger (Week 3) and feedback slower. So treat the quiz as a warm-up and the forecasting log as the real test. The equivalent bet test assumes you can imagine stakes honestly; a hypothetical bet with no real money may still be answered to protect your self-image. The claim that calibration improves quickly with practice is supported by forecasting research, but improvement on quizzes does not automatically transfer to other domains (Willingham, Week 1).

**Think about it:** You were right on 9 out of 10 of your "95%" answers. Are you well calibrated?

<details><summary>Model answer</summary>

Probably close, but ten answers is a tiny sample: a perfectly calibrated person would get 9 out of 10 fairly often by chance, and so would someone whose true rate is 85%. You need many more answers at each level, ideally in your own domains, before concluding much. It is also worth checking your other levels: you could be well calibrated at 95% and underconfident at 55%.
</details>

## 6. Recall
Q: What does it mean to be well calibrated?
A: Your stated confidence matches how often you are right: things you call 70% likely happen about 70% of the time.

Q: How does the equivalent bet test work?
A: Compare a bet on your belief with a bet on drawing a winner from a bag with known odds; adjust the odds until you're indifferent. That point is your real confidence.

Q: Why does the equivalent bet test reveal more than asking "How sure am I?"
A: Imagining a stake separates what you believe from the social and emotional value of sounding or feeling sure.

Q: On a calibration chart, where do overconfident people's points fall?
A: Below the diagonal at high confidence levels: their high-confidence answers are right less often than claimed.

Q: What is the difference between social and epistemic confidence?
A: Social confidence is how sure you sound and act; epistemic confidence is how sure you are that a claim is true. You can be socially confident while expressing honest uncertainty.

Q: Why replace "probably" with a number?
A: Words mean different probabilities to different people and can't be scored; numbers force you to decide what you believe and allow feedback.

Q: Your Week 1 ranges caught 5 of 10 values, and now your 95% answers are right 75% of the time. What does this suggest?
A: A consistent pattern of overconfidence: your high-confidence judgements need wider ranges or lower numbers, and more checking.

@@ 3 | TOPIC | Practice — Forecasting log | Build feedback on your judgement — the ingredient intuition needs (Week 17). | MUST
# Practice — Forecasting log

> **Exercise** · ~45 min · Essential
> **Uses:** [Forecasting log (optionally on Good Judgment Open)](https://www.gjopen.com/) — Self (you)
> **Setup:** Use a spreadsheet: question · date · probability · resolution date · outcome.

## Goal
Start the third running record of the course: a log of 15 precise, scored forecasts. It gives your judgement the fast, clear feedback that Week 17 said intuition needs, and gives you a calibration measure to compare with your Week 1 baseline in Week 27.

## Steps
1. **Set up the sheet (5 min).** Use the columns in the template below. Add a formula column for the Brier score: `=(probability − outcome)^2` with probability as a decimal and outcome as 1 or 0.
2. **Write 10 work forecasts (20 min).** Each must resolve within 1–8 weeks and be checkable without argument. Good: "The payments refactor is merged to main by 15 March: 70%." Weak: "The refactor goes well." Mix easy and hard questions, and some you expect *not* to happen.
3. **Write 5 public forecasts (10 min).** Use questions from Good Judgment Open, or write your own about public events (an interest-rate decision, a product launch date, a sports result, a weather or exchange-rate threshold). Write the exact resolution rule.
4. **For each forecast, note the base rate (in the "Outside view" column) before your number.** This applies Tetlock's third commandment.
5. **Avoid lazy 50s and 100s.** Use 50% only when you truly can't tell; avoid 0% and 100% entirely.
6. **Schedule reviews (5 min).** A weekly 5-minute calendar slot: record outcomes as they resolve, and update open forecasts if news arrives (add a new row with the date; never overwrite the original).
7. **Week 27.** Compute the average Brier score and the calibration table (below). Compare with the Week 1 calibration test.

## Template
**Forecast log**
| # | Date | Question (exact resolution rule) | Outside view / base rate | Probability | Resolves by | Outcome (1/0) | Brier | Notes (why; what would change it) |
|---|---|---|---|---|---|---|---|---|
| 1 | | | | | | | | |

**Week 27 calibration table**
| Probability band | No. of forecasts | No. that happened | Hit rate | Expected |
|---|---|---|---|---|
| 50–59% | | | | ~55% |
| 60–69% | | | | ~65% |
| 70–79% | | | | ~75% |
| 80–89% | | | | ~85% |
| 90–99% | | | | ~95% |

(For forecasts below 50%, flip them: "30% yes" is "70% no". This puts every forecast in a band from 50% up.)

## Worked Example
Tanvir's first five work rows:

| # | Question | Outside view | Prob. |
|---|---|---|---|
| 1 | Search service passes load test by 1 Mar | 3 of last 5 load tests passed first time | 55% |
| 2 | Sprint 14 completes ≥ 80% of committed points | Last 6 sprints: 2 did | 35% |
| 3 | Backend hire accepts offer by 20 Feb | Our last 4 offers: 3 accepted | 70% |
| 4 | P1 incidents in February ≤ 1 | Last 6 months: 4 months had ≤ 1 | 65% |
| 5 | Vendor ships SDK fix before our release | Vendor hit 1 of 3 promised dates | 30% |

His first draft for row 2 was 75%: "this sprint is better planned". Writing the base rate first exposed the gap, and he settled on 35%. For row 5 he wrote "my gut says yes", then noticed that wishful thinking (Week 3) was supplying the yes.

By Week 27 all 15 have resolved. His average Brier score (0–1 version) is 0.21, a little better than the 0.25 he would get by always saying 50%. His calibration table shows the problem: of five forecasts in the 80–89% band, only three happened. His 70s are about right. He writes: "My high-confidence work forecasts are still too high. Next round: every forecast above 80% needs a named reason why the base rate doesn't apply."

## Reflect
- Which forecasts were hardest to make precise? What does that tell you about how vaguely you usually plan?
- Did writing the base rate first change any of your numbers? In which direction?
- When a forecast resolved against you, what was your first explanation: bad luck, or a flaw in your reasoning? (Week 21 will make this question central.)
- Which forecasts did you avoid writing because you didn't want to be scored on them?

## What Good Looks Like
- [ ] 15 forecasts: about 10 from work, 5 public, each resolving in 1–8 weeks.
- [ ] Every question has an unambiguous resolution rule and date.
- [ ] A base rate written before each probability.
- [ ] A spread of probabilities, not all 70–80%; no 0% or 100%.
- [ ] Updates added as new rows, originals never edited.
- [ ] A weekly review slot and a Week 27 scoring reminder in the calendar.

@@ 2 | MODULE | Week 21 — Decision quality vs outcome quality | Judge decisions by process and information, not only by outcome. | MUST
# Week 21 — Decision quality vs outcome quality

**Time this week:** about 185 min essential (185 min with every optional item). **Level:** Advanced.

| # | Item | Type | Time | Priority |
|---|---|---|---|---|
| 1 | Resulting, luck and learning from outcomes | Book chapters | 100 min | Essential |
| 2 | The outside view and the planning fallacy | Book chapters | 40 min | Essential |
| 3 | Practice — Decision journal | Practice | 45 min | Essential |

**Guiding question:** *Was that a good decision, or did I just get a good (or bad) outcome?*

Last week you learned to put numbers on what you expect. This week asks what to do when those expectations meet reality. Annie Duke, a former professional poker player, shows how we confuse decision quality with outcome quality ("resulting") and how that ruins learning. Kahneman's two chapters show where our plans go wrong in the first place: we take the inside view of our own project and ignore how long similar projects really took. The practice row starts your fourth running record, a decision journal, which captures what you knew *before* the outcome so hindsight can't rewrite it.

**Suggested order:**
1. Session 1: recall, then Duke's Introduction and ch. 1.
2. Session 2: skim Duke ch. 2, read ch. 3.
3. Session 3: Kahneman ch. 23–24, then the reference-class re-estimate.
4. Session 4: set up the decision journal and retro-review two past decisions.

**Start-of-week recall (no notes):**
1. Write the Brier score formula and score an 80% forecast that didn't happen.
2. Name three of Tetlock's Ten Commandments.
3. What is the equivalent bet test, and what did your calibration practice show compared with Week 1?

@@ 3 | TOPIC | Resulting, luck and learning from outcomes | Judge decisions by process and information, not only by outcome. | MUST
# Resulting, luck and learning from outcomes

> **Source:** [Thinking in Bets (2018)](https://openlibrary.org/search?title=Thinking+in+Bets&author=Annie+Duke) — Annie Duke · Book chapters · ~100 min · Essential
> **What to read:** Read the Introduction and ch. 1 'Life Is Poker, Not Chess'; skim ch. 2 'Wanna Bet?'; read ch. 3 'Bet to Learn: Fielding the Unfolding Future'. Key ideas: 'resulting' (judging a decision by its result), and asking 'Wanna bet?' to test how sure you really are.

## 1. Why It Matters
After an incident, a failed hire or a bad investment, the natural question is "Who made the wrong call?" After a success, nobody asks whether the call was good or just lucky. Both habits teach the wrong lessons: you abandon good processes after bad luck and repeat bad ones after good luck. Duke's book gives a precise name to this error and a practical way out: treat decisions as bets made with incomplete information, and learn from outcomes by asking how much was skill and how much was luck. It is the foundation for the decision journal you start this week.

## 2. Big Picture
**Analogy: chess versus poker.** In chess, almost everything is visible and there is very little luck. If you lose, you almost certainly played worse. In poker, cards are hidden and luck is large. You can play a hand perfectly and lose, or play it badly and win. A poker player who judges every hand by whether it won will learn nonsense.

Duke's thesis is that life, including engineering and management, is poker, not chess. Hidden information and luck sit between your decision and its outcome. A good decision is a good *bet*: the best choice given what you knew and could reasonably have found out. Outcomes are evidence about decisions, but noisy evidence, and must be sorted carefully into skill and luck.

## 3. Key Ideas

### Introduction and ch. 1 — Life is poker, not chess
Duke opens with a famous play call. In the 2015 Super Bowl, with seconds left and the ball near the opponent's goal line, Seattle coach Pete Carroll called a pass instead of a run. The pass was intercepted and Seattle lost. The next day's headlines called it one of the worst calls in Super Bowl history. Duke argues the call was defensible: passes intercepted from that position were rare, and the choice had clock-management advantages. Had the pass been caught, he would have been praised for an unexpected masterstroke. Critics were judging the decision by its outcome.

**Resulting** is the poker players' name for that error: judging the quality of a decision by the quality of its result. Duke describes asking audiences to name their best and worst decisions; people almost always describe their best and worst *outcomes* instead.

Resulting is fuelled by **hindsight bias** (Week 17): once we know the outcome, it feels as if it was predictable all along. Duke also borrows from the mathematician John von Neumann, who said real games are not like chess but involve bluffing and hidden information: that is why game theory is modelled on poker.

A useful way to hold the idea is a 2×2 grid:

| | Good outcome | Bad outcome |
|---|---|---|
| **Good decision** | Deserved success | Bad luck |
| **Bad decision** | Dumb luck | Deserved failure |

Resulting collapses the grid into one column. Learning requires using all four cells.

Duke also redefines being **wrong**. If you say something is 70% likely and it doesn't happen, you weren't "wrong"; the 30% happened. Saying "I'm not sure" and giving a probability is not weakness, it is accuracy. (This is the same lesson as Tetlock's: one outcome can't judge one forecast.)

### Ch. 2 — Wanna bet? (skim)
A **bet** is any decision about an uncertain future where you give up something (time, money, options) for a hoped-for result. Every decision is a bet, even when no one else is "betting against" you: you are betting against all the futures you didn't choose.

Our beliefs are often formed carelessly: we tend to believe what we hear and rarely go back to check. Then motivated reasoning (Week 3) protects those beliefs. Duke reports research suggesting that being smart doesn't protect you from this; more numerate or knowledgeable people can be *better* at rationalising (the bias blind spot from Week 18).

The antidote is the question poker players ask each other: **"Wanna bet?"** Imagining money on the line makes you notice how sure you really are, what you might not know, and what the other side might know. Duke recommends expressing beliefs with probabilities ("I'm about 70% on this") because it invites others to share information instead of fighting over who is right. The chapter includes a story of a poker player taking a large bet that he could live in a small city for a month, and quitting within days: the stake revealed how little he had thought it through (check the chapter for details).

### Ch. 3 — Bet to learn: fielding the unfolding future
Outcomes are how we learn, but only if we sort them correctly. Duke calls this **fielding** outcomes: deciding whether an outcome was mainly due to our decisions (skill, information, effort) or to things outside our control (luck, hidden information).

The main obstacle is **self-serving bias**: we field our good outcomes as skill and our bad outcomes as luck, and do the reverse for other people. She cites research on car-accident reports in which drivers overwhelmingly blamed other drivers or circumstances. The result: we learn from nobody's failures, our own or others'.

Fixes Duke offers:
- **Ask "Wanna bet?" about your own attributions.** Would you bet that the loss was *entirely* bad luck?
- **Look for the learning in every outcome,** not just the bad ones.
- **Change what you take pride in.** Habits run on rewards. If you get your satisfaction from accurate fielding ("I spotted the part that was my mistake") rather than from being right, the habit becomes self-sustaining.
- **Treat other people's outcomes with the same fairness** as your own: their wins may be skill, their losses may be luck.

### What to do with it
- Before deciding, write down what you know, what you don't, and your probability.
- After the outcome, review the *decision* using only what you knew then.
- Ask two questions: "What could I have known?" and "How much was luck?"
- Separate decision reviews from outcome reviews in team retrospectives.

## 4. Apply It
Tanvir approved a quick database index change on a Friday afternoon. It worked and saved a weekend of slow reports. The team praised him. A month later, a similar Friday change by a junior engineer caused a lock that took down checkout for twenty minutes. In the retro, people want a "no Friday changes" rule and some quietly blame the engineer.

Tanvir fields both outcomes honestly. His own change had no load test and no rollback plan; it was a bad decision with a lucky outcome. The junior engineer copied his example. The decision quality was the same in both cases: only the dice differed. He says this in the retro, and the team adopts a short pre-change checklist (load test or explicit risk note, rollback command ready) rather than a blanket Friday ban.

**Your exercise:**
1. List three outcomes from the past year: one success, one failure, one mixed (work or personal).
2. For each, place it in the 2×2 grid: decision quality (good or bad, *given what you knew then*) versus outcome.
3. For each, write what you knew at the time, what you could reasonably have found out, and roughly how much was luck.
4. Ask "Wanna bet?" of your attribution: would you bet money that the failure was mostly bad luck, or the success mostly skill?
5. Write one lesson about your *process*, not about the outcome.

*Reflection: which outcome was hardest to field honestly? Did you notice a pull to credit skill for the success and luck for the failure?*

## 5. Read It Critically
Duke's examples come largely from poker and sport, where probabilities are known and repeated play gives lots of feedback. In one-off life decisions, you often can't know the odds, so "it was a good bet" can become a convenient excuse: "my process was fine, it was just luck." The skill/luck split is not usually clean; most outcomes mix the two, and repeated bad outcomes *are* evidence about decision quality. The Carroll example is still debated by football analysts, so treat it as an illustration of resulting, not proof that the call was right. Several of the psychology studies she cites are summarised briefly; check the originals before relying on specific results.

**Think about it:** How can you tell the difference between "I made a good decision and got unlucky" and "I'm using luck as an excuse"?

<details><summary>Model answer</summary>

Look at the record made *before* the outcome: what you knew, your probability, and what you said could go wrong. If the bad outcome was one you had named and judged unlikely, luck is a fair explanation. If it came from something you could easily have checked but didn't, the decision was weak. Patterns help too: one bad outcome says little, but repeated bad outcomes from the same kind of decision are evidence about your process. A decision journal makes this check possible.
</details>

## 6. Recall
Q: What is "resulting"?
A: Judging the quality of a decision by the quality of its outcome.

Q: Why does Duke say life is more like poker than chess?
A: Because of hidden information and luck: good decisions can lead to bad outcomes and vice versa, as in poker.

Q: What are the four cells of the decision–outcome grid?
A: Good decision/good outcome (deserved success), good decision/bad outcome (bad luck), bad decision/good outcome (dumb luck), bad decision/bad outcome (deserved failure).

Q: What does "fielding" an outcome mean?
A: Sorting it into how much came from your decisions (skill, information) and how much from luck or factors outside your control.

Q: What is self-serving bias in fielding outcomes?
A: Crediting our successes to skill and blaming our failures on luck, while doing the reverse for others.

Q: How does asking "Wanna bet?" improve thinking?
A: Imagining a stake reveals your real confidence, prompts you to look for what you don't know, and invites others to share information.

Q: You said 70% and it didn't happen. Were you wrong?
A: Not necessarily: 70% events fail 30% of the time. Only many forecasts, or flaws in your reasoning at the time, can show that.

Q: How can a team review avoid resulting after an incident?
A: Review the decision using only what was known at the time, separately from the outcome, and ask what could reasonably have been known and how much was luck.

@@ 3 | TOPIC | The outside view and the planning fallacy | Start estimates from a reference class before adjusting for specifics. | MUST
# The outside view and the planning fallacy

> **Source:** [Thinking, Fast and Slow (2011)](https://openlibrary.org/search?title=Thinking%2C+Fast+and+Slow&author=Kahneman) — Daniel Kahneman · Book chapters · ~40 min · Essential
> **What to read:** Read ch. 23 'The Outside View' and ch. 24 'The Engine of Capitalism'.

## 1. Why It Matters
Software estimates are famously late, and so are kitchen renovations, theses, and government buildings. The usual explanation is "unexpected problems", but the unexpected problems are always there. Kahneman explains why planners keep ignoring them: we build a forecast from the story of *our* project and ignore how similar projects actually turned out. These two chapters give you the **outside view** and **reference-class forecasting**, perhaps the single most useful estimating tool in the course. They also explain why optimism, though it drives risk-taking and progress, so often leads us astray. They link Week 14's base rates to Week 20's forecasting.

## 2. Big Picture
**Analogy: predicting your commute from the map versus from your history.** Look at the map and you think: 12 km, empty road, 15 minutes. That is the inside view: built from the details of this trip as you imagine it. Look at your record of the last 50 commutes and the median is 32 minutes, because there is always roadworks, a school run or rain. That is the outside view. The map is not wrong, it is just missing everything that usually goes wrong, and no single trip's missing items can be predicted in advance.

Kahneman argues that people naturally take the inside view, producing plans close to the best case: the **planning fallacy**. The remedy is to start from the distribution of outcomes in a **reference class** of similar cases, then adjust. Chapter 24 adds that optimism, about ourselves and our ventures, is widespread, often useful, and costly.

## 3. Key Ideas

### Ch. 23 — The outside view: the curriculum story
Years before *Thinking, Fast and Slow*, Kahneman led a team writing a school curriculum and textbook on judgement and decision-making in Israel. About a year in, he asked each team member to estimate privately how long it would take to finish. The estimates clustered around two years.

He then asked the team's curriculum expert how long *similar* teams had taken. The expert, after thinking, said that a substantial fraction of such teams never finished at all, and that those who did took roughly seven to ten years. He also judged their own team as somewhat below average in resources and skills. Nobody, including the expert himself, had used this knowledge in his own estimate. The team carried on anyway; the book took about eight years and was then barely used. Kahneman calls the decision to continue **irrational perseverance**.

The lessons:
- The **inside view** focuses on our specific case, our plan and our progress so far. It extrapolates from the early, smooth part and can't see the "unknown unknowns".
- The **outside view** ignores the details and asks: in the class of cases like this, what is the distribution of outcomes?
- Having the statistics is not enough: the expert *knew* the base rate and still didn't apply it to his own case. The case-specific story feels more relevant than "mere" statistics (the same pull as base-rate neglect in Week 14).

### The planning fallacy
Kahneman and Tversky's term for plans and forecasts that are unrealistically close to the best case and could be improved by consulting the statistics of similar cases. Kahneman gives public examples, such as the Scottish Parliament building, whose final cost was roughly ten times the original estimate, and summarises studies of rail projects and home renovations showing that overruns are the norm (check the chapter for the figures).

### Reference-class forecasting
Kahneman endorses the method developed by the planning researcher Bent Flyvbjerg:
1. **Identify a reference class** of similar past projects.
2. **Get the statistics** for that class (cost overruns, durations as a % of plan), and use them for a **baseline prediction**.
3. **Adjust** the baseline using specific information about your case, but only if there is a real reason to think your case is unusual.

Kahneman also notes an organisational cause: plans are optimistic partly because optimism wins funding and approval. The solution has to be institutional, not just personal: organisations should reward precise planning and penalise failure to anticipate difficulties.

### Ch. 24 — The engine of capitalism: optimism
Most people are optimistic about their own futures, and the most optimistic tend to have outsized influence: entrepreneurs, inventors, executives. Optimism has real benefits: persistence, resilience, a better mood and health. It also leads people to take risks they would avoid if they knew the odds.

Key points Kahneman makes:
- **Entrepreneurs** commonly rate their own chance of success far above the base rate for businesses like theirs, and many keep going even after independent advisers rate their idea as hopeless (he cites a Canadian programme that assessed inventions).
- **Competition neglect:** people focus on their own plans and skills and ignore what competitors are doing. He reports a film executive's one-word explanation for why so many big films open on the same weekend: "Hubris."
- **Overconfidence in experts:** in a long-running survey, chief financial officers' forecasts of the stock market had essentially no correlation with what happened, yet their confidence intervals were far too narrow. Kahneman argues that organisations reward confident-sounding people, so expressed uncertainty is punished.
- **The premortem.** The chapter ends with Gary Klein's premortem as a partial remedy for optimistic plans. You will read Klein's own article in Week 22.

| Inside view asks | Outside view asks |
|---|---|
| What are the steps in our plan? | How long did similar projects take? |
| What will we do next? | What fraction of similar efforts failed? |
| How fast are we going now? | What is the usual overrun ratio? |
| Why is our case special? | Is our case *really* special, and by how much? |

## 4. Apply It
Tanvir's team must estimate integrating a new payment provider. The inside view is easy: SDK, three endpoints, webhooks, tests. "Three weeks." Before saying it aloud, Tanvir opens Jira and finds the last five third-party integrations. Their planned durations totalled 14 weeks; actual durations totalled 31, a ratio of about 2.2. The slowest one tripled because of sandbox limitations and a compliance review nobody planned for.

His baseline: 3 weeks × 2.2 ≈ 6.5 weeks. Is there a reason to adjust? This provider has better documentation than most (adjust down a little), but it requires a security review (adjust up). He reports "5–8 weeks, most likely 6", with a note that the security review is the biggest risk. His director grumbles, but the integration ships in week 6.

**Your exercise:**
1. Choose one upcoming project or task (work, or personal: a move, a course, a renovation).
2. **Inside view first, quickly:** write the estimate you would naturally give. Seal it.
3. **Reference class:** list 3–6 similar past projects (your team's tickets, your own history, published data). Note planned vs actual duration or cost for each.
4. Compute the typical ratio (actual ÷ planned) and apply it to your inside estimate to get a **baseline**.
5. **Adjust** only for specific, nameable differences. Write each adjustment and its reason.
6. Compare the final estimate with your sealed inside view. Log it as a forecast in your forecasting log (probability of finishing by a date).

*Reflection: when you looked at the reference class, did you feel the urge to say "but ours is different"? Which differences survived scrutiny?*

## 5. Read It Critically
Choosing the reference class is the hard part, and the method doesn't tell you how. Too broad ("all software projects") and it ignores real differences; too narrow ("projects exactly like ours") and you have no data. Choose a class, and check whether a second plausible class gives a similar answer. Flyvbjerg's data on large projects are influential but have been debated: some researchers argue his samples overstate overruns or that "optimism bias" is not the only cause (strategic misrepresentation, changing scope). Kahneman's CFO and entrepreneur findings come from specific studies; the broad message about optimism is well supported, but specific percentages should be checked in the sources. Finally, optimism has benefits that the chapter acknowledges: a perfectly calibrated founder might never start.

**Think about it:** Your team says, "Past projects overran because of problems we've now fixed, so the reference class doesn't apply." How do you respond?

<details><summary>Model answer</summary>

Every past team also believed its specific problems were one-offs; the reference class captures the fact that *new* unexpected problems appear each time, even if old ones are fixed. Accept the fixes as a reason to adjust the baseline modestly, not to discard it. A good compromise is to estimate from the reference class, shade it down by a stated amount for the improvements, and log the forecast so the claim can be tested.
</details>

## 6. Recall
Q: What is the planning fallacy?
A: Making plans and forecasts that are unrealistically close to the best case, when consulting the outcomes of similar cases would improve them.

Q: What is the difference between the inside view and the outside view?
A: The inside view builds a forecast from the details of this case; the outside view starts from the distribution of outcomes in a class of similar cases.

Q: What are the three steps of reference-class forecasting?
A: Identify a reference class; use its statistics as a baseline prediction; adjust for case-specific information only where justified.

Q: In Kahneman's curriculum story, why is it striking that the expert's own estimate was also too optimistic?
A: He knew the base rate for similar teams yet didn't apply it to his own team: having the statistics isn't enough when the specific story feels more relevant.

Q: What is competition neglect?
A: Focusing on your own plans and abilities while ignoring what competitors are doing, which leads to over-entry and overconfidence.

Q: Why do organisations tend to produce optimistic plans, according to Kahneman?
A: Optimistic plans win approval and funding, and confident people are rewarded while expressed uncertainty is penalised.

Q: What makes choosing a reference class tricky, and how can you check your choice?
A: Too broad ignores real differences; too narrow leaves no data. Try a second plausible reference class and see whether it gives a similar answer.

Q: Which technique does Kahneman recommend at the end of ch. 24 as a partial remedy for optimism?
A: Gary Klein's premortem.

@@ 3 | TOPIC | Practice — Decision journal | Record decisions so you can learn from them without hindsight bias. | MUST
# Practice — Decision journal

> **Exercise** · ~45 min · Essential
> **Setup:** Template: date · decision · context · options considered · choice · expected outcome with probability · what I'll watch · how I feel (tired, rushed, angry?) · review date.

## Goal
Start the fourth running record: a decision journal that captures what you knew, expected and felt *before* the outcome, so that later reviews judge the decision, not the luck. Then practise that review on two past decisions.

## Steps
1. **Set up the journal (5 min).** Use the template below, in the same place as your Thinking Journal (a separate section) or as its own file.
2. **Define "significant" (5 min).** Write your own threshold, for example: affects other people for more than a week; costs more than a set sum of money; hard to reverse (Week 22 will sharpen this); or one you'd be embarrassed to get wrong. Aim for 1–3 entries a week, not dozens.
3. **Log one live decision now (10 min).** Fill in every field. The probability and "what I'll watch" are the fields people skip; don't.
4. **Retro-review two past decisions (20 min).** Choose one that turned out well and one that turned out badly. For each, reconstruct as honestly as you can what you knew *then*, and fill in the review section: decision quality vs luck, and "would I decide the same again with the same information?"
5. **Schedule reviews (5 min).** Put each entry's review date in your calendar, and add "review resolved decisions" to your weekly 20-minute slot alongside the forecasting log.

## Template
```text
DECISION JOURNAL ENTRY
Date:                    Review date:
Decision (one sentence):
Context (what's going on, constraints, deadline):
Options considered (at least 2, ideally 3+):
Choice and main reasons:
Expected outcome, with probability:   e.g. "Team ships v2 by 30 Apr: 65%"
What I'll watch (early signals it's going right / wrong):
What I don't know that matters:
How I feel (tired / rushed / angry / excited / pressured?):

--- REVIEW (fill in on review date) ---
What actually happened:
Decision quality given what I knew (1–5):
How much was luck (low / medium / high), and which luck:
What could I reasonably have known or checked?
Would I decide the same again with the same information? Why?
Process lesson (one line):
```

## Worked Example
Tanvir's retro-review of a past decision:

**Decision (8 months ago):** hire Rafi, a mid-level engineer, after a strong interview, without the usual take-home exercise, because a competitor was about to make an offer. **Outcome:** Rafi struggled with the codebase and left after five months.

**What he knew then:** strong system-design interview; one weak, vague answer about testing; references not yet checked; the team badly needed capacity. **Expected outcome (reconstructed honestly, not as he'd like to remember it):** about 70% that Rafi would be productive within three months.

**Fielding:** Some bad luck: Rafi's family moved city, which was a factor in him leaving. But the decision had a process flaw: Tanvir skipped the one step that tested the skill he was unsure about (testing practices), and he decided under time pressure. His feeling at the time was "rushed, afraid of losing him", which he now sees as the key line.

**Decision quality:** 2/5. **Same again with the same information?** "No. I'd still move fast, but I'd do a 90-minute paired exercise instead of the take-home, and check one reference by phone."

**Process lesson:** "When I'm rushed by an external deadline, cut the slow steps, not the steps that test my biggest uncertainty."

His second review, a successful decision to delay a release by a week, scores 4/5: he had named the main risk and the delay addressed it. He notes the success could also have been luck, since the risk might never have materialised; that is why the score is 4, not 5.

## Reflect
- When reconstructing past decisions, where did you catch yourself remembering what you *now* know as what you knew *then*?
- Which field in the template was hardest to fill in honestly for the live decision?
- Do your entries show a pattern in how you feel when you decide badly?
- How will you make sure the reviews actually happen?

## What Good Looks Like
- [ ] A written threshold for "significant" decisions.
- [ ] One live decision logged with every field, including a probability and early signals.
- [ ] Two retro-reviews, one good and one bad outcome, each separating decision quality from luck.
- [ ] A clear "same again?" answer with a reason for each.
- [ ] One process lesson per review, phrased as something you'll *do*.
- [ ] Review dates in the calendar.

@@ 2 | MODULE | Week 22 — Decision processes: premortems, checklists, reversibility | Surface hidden risks by imagining the project has already failed. | MUST
# Week 22 — Decision processes: premortems, checklists, reversibility

**Time this week:** about 125 min essential (215 min with every optional item). **Level:** Advanced.

| # | Item | Type | Time | Priority |
|---|---|---|---|---|
| 1 | The premortem | Article | 10 min | Essential |
| 2 | A 12-question decision-quality checklist | Article | 40 min | Essential |
| 3 | One-way and two-way doors | Primary source | 15 min | Essential |
| 4 | The WRAP process | Book chapters | 90 min | Optional |
| 5 | Practice — Decision process drill | Practice | 60 min | Essential |

**Guiding question:** *What light-weight process would catch my errors before I commit, and how much process does this decision deserve?*

Weeks 16–19 showed that knowing about biases barely protects you; changing your process does. This week gives three such processes, each short enough to use at work. Klein's **premortem** imagines the project has already failed and asks why. Kahneman, Lovallo and Sibony's **12 questions** let a decision-maker check the *process* behind a team's recommendation. Bezos's **one-way and two-way doors** tell you when to use heavy process and when to move fast. The optional Heath brothers' book wraps these into one framework (WRAP). The drill applies all three to real decisions.

**Suggested order:**
1. Session 1: recall, then Klein (short) and Bezos (short).
2. Session 2: Kahneman–Lovallo–Sibony; copy the 12 questions onto one page.
3. Session 3: the drill: premortem and the checklist.
4. Session 4: classify five decisions by reversibility; optional *Decisive* chapters.

**Start-of-week recall (no notes):**
1. What is "resulting", and what are the four cells of the decision–outcome grid?
2. Describe Kahneman's curriculum story and what it shows about the inside view.
3. What are the three steps of reference-class forecasting?

@@ 3 | TOPIC | The premortem | Surface hidden risks by imagining the project has already failed. | MUST
# The premortem

> **Source:** [Performing a Project Premortem (Harvard Business Review, Sept 2007)](https://hbr.org/2007/09/performing-a-project-premortem) — Gary Klein · Article · ~10 min · Essential
> **What to read:** Two pages. Note why imagining failure as certain ('it failed — why?') produces more reasons than asking 'what could go wrong?'.

## 1. Why It Matters
By the time a team commits to a plan, raising doubts feels disloyal. People who see a problem stay quiet, especially if the leader is enthusiastic, and the optimism of Week 21 runs unchecked. Klein's premortem is a ten-minute ritual that flips this: it makes finding reasons for failure the *task*, so dissent becomes a contribution, not a betrayal. It is one of the few debiasing tools that Kahneman himself recommends, and it fits easily into sprint planning, design reviews and personal decisions.

## 2. Big Picture
**Analogy: a fire drill.** In a real fire, nobody thinks clearly about exits. So you hold a drill on a calm day and pretend the building is burning. Pretending makes people notice the locked door and the blocked stairwell that nobody saw in normal use. The premortem is a fire drill for a plan: you pretend, on a calm day, that the plan has already failed, and the pretence makes hidden weaknesses visible.

Klein's thesis: a **postmortem** helps the next project, but comes too late for this one. A **premortem**, done at the start, asks the team to assume the project has failed and explain why. Because it assumes failure as a fact, it produces more and more specific risks than asking "what might go wrong?", and it makes it safe for people to voice them.

## 3. Key Ideas

### The procedure
Klein's article describes a simple sequence:
1. **Brief:** the team is familiar with the plan (just after it has been briefed or agreed).
2. **Imagine the failure:** the leader says something like, "Imagine it's some months from now. We carried out the plan, and it was a fiasco." Failure is stated as certain.
3. **Write privately:** everyone, independently, writes down every reason they can think of for the failure, in a couple of minutes. Writing alone, before discussion, prevents the first speaker from anchoring the group (Week 16) and prevents groupthink.
4. **Share in rounds:** the leader goes round the room; each person gives one reason at a time until all are recorded.
5. **Strengthen the plan:** the project owner reviews the list and decides how to address the most serious reasons. Klein suggests revisiting the list periodically during the project.

### Why it works: prospective hindsight
Klein cites research on **prospective hindsight** (Mitchell, Russo and Pennington, 1989): imagining that an event *has already happened* increased people's ability to identify reasons for the outcome, by about 30% according to Klein's summary. The psychological explanation is that "Why did it fail?" is a question with a definite answer, so the mind searches for causes. "Could it fail?" invites a quick, comfortable "probably not".

There is also a social mechanism. In a normal planning meeting, voicing doubts signals that you are not a team player. In a premortem, finding failure reasons is the assignment, and the people who find the best ones look smart. Klein notes that it helps reduce the "damn the torpedoes" overconfidence of teams that have fallen in love with a plan.

### Benefits Klein mentions
- **Surfaces risks early,** while it is still cheap to change the plan.
- **Legitimises dissent,** including from quieter or junior people.
- **Sensitises the team to warning signs:** having imagined the failure paths, people recognise early signals when they appear. (This connects to "what I'll watch" in your decision journal.)

### Where it fits in the course
| Tool | When | Main bias it counters |
|---|---|---|
| Outside view (Week 21) | Estimating | Planning fallacy, optimism |
| **Premortem** | Just after committing to a plan | Overconfidence, groupthink, disaster neglect |
| 12-question checklist (next) | Reviewing a recommendation | A dozen specific biases |
| Postmortem (Week 24) | After an outcome | Hindsight bias, blame |

The premortem is also question 11 of the Kahneman–Lovallo–Sibony checklist ("Is the worst case bad enough?").

### Practical tips
- Make the failure vivid and specific in time ("It's the end of Q3; the migration was rolled back").
- Use silent writing first, always.
- Ask for reasons, not solutions, during the session; fix things afterwards.
- Include "people" reasons (a key engineer leaves, stakeholders lose interest), not only technical ones.
- Alone, it still works: write the failure story as a short paragraph, then list causes.

## 4. Apply It
Tanvir's team has agreed to move their notification service from a cron-based design to an event-driven one in six weeks. Everyone is enthusiastic. Tanvir runs a 15-minute premortem: "It's six weeks from now and we've rolled back. Why?"

Silent writing produces 23 reasons. Several are predictable (underestimated testing). Three are new: the operations engineer points out that the message broker has never been load-tested with their peak volume; a junior engineer, who had said nothing in planning, writes that the mobile app depends on the old notification timing in an undocumented way; someone else notes that the product manager will probably add requirements mid-project. The team adds a load test to week 1, a contract check with the mobile team, and a scope freeze. Tanvir notices that the junior engineer's point would never have come up in a normal meeting.

**Your exercise:**
1. Choose a real plan you or your team have recently committed to.
2. Write one sentence making failure certain and specific: "It is [date]. [Plan] has failed badly."
3. Set a timer for 5 minutes and write every reason you can think of, without filtering.
4. Mark the three most likely and the three most damaging reasons.
5. For each of these, write one change to the plan or one early-warning signal to watch.
6. If possible, repeat with two or three teammates and compare lists. (You'll do the full version in this week's drill.)

*Reflection: which reasons did you hesitate to write down, and why? Was it because they were unlikely, or because they were uncomfortable?*

## 5. Read It Critically
The article is a two-page practitioner piece, not a research report. The "30%" figure comes from a study on generating explanations for imagined events, which is not the same as showing that premortems improve project outcomes. Direct evidence on premortems is limited: a few small studies suggest they reduce overconfidence somewhat compared with other critique methods, but there are no large field trials (check the sources if you need certainty). A premortem can also turn into a ritual: lists get written and ignored, or the session becomes a venue for pessimism without priorities. And it depends on psychological safety: if the boss reacts badly to reasons, people stop writing honest ones.

**Think about it:** Why does a premortem collect more risks than asking the team "What could go wrong?"

<details><summary>Model answer</summary>

Two reasons. Cognitively, treating failure as certain turns an open, easily dismissed question ("could it fail?") into an explanatory task ("why did it fail?"), which sets the mind searching for causes (prospective hindsight). Socially, it changes the incentive: finding failure reasons becomes the task, so voicing doubts is rewarded rather than seen as disloyal. Silent individual writing adds a third benefit, preventing anchoring and groupthink.
</details>

## 6. Recall
Q: What is a premortem?
A: A session at the start of a project where the team imagines it has already failed and lists the reasons why, to strengthen the plan.

Q: What are the main steps of Klein's premortem?
A: Brief the plan; announce the project has failed; everyone writes reasons privately; share reasons one at a time in rounds; the owner revises the plan.

Q: What is prospective hindsight?
A: Imagining that an event has already happened; research cited by Klein found it improves people's ability to generate reasons for the outcome.

Q: Why is silent individual writing important?
A: It prevents anchoring on the first speaker and groupthink, and lets quieter people contribute.

Q: How does a premortem change the social dynamics of a planning meeting?
A: Raising doubts becomes the assignment, so dissent is rewarded instead of seen as disloyal.

Q: How does the premortem connect to the decision journal?
A: Imagined failure paths become the "what I'll watch" early-warning signals.

Q: What is a limitation of the evidence for premortems?
A: The cited study is about generating explanations, not project success; direct evidence that premortems improve outcomes is limited.

@@ 3 | TOPIC | A 12-question decision-quality checklist | Review the decision process behind a recommendation, not just its content. | MUST
# A 12-question decision-quality checklist

> **Source:** [Before You Make That Big Decision… (Harvard Business Review, June 2011)](https://hbr.org/2011/06/the-big-idea-before-you-make-that-big-decision) — Daniel Kahneman, Dan Lovallo & Olivier Sibony · Article · ~40 min · Essential
> **What to read:** Read all of it and copy the 12 questions (self-interest, affect heuristic, groupthink, saliency, confirmation, availability, anchoring, halo, sunk cost, overconfidence, disaster neglect, loss aversion).

## 1. Why It Matters
Week 18's bias blind spot leaves a problem: you can't reliably see your own biases. But you can often see them in other people's work. This article, by Kahneman and two decision researchers with consulting backgrounds, turns that asymmetry into a tool. A leader who receives a recommendation (a new architecture, a vendor, an acquisition) can review the *process* that produced it with 12 questions, each aimed at a specific bias. As a team lead, Tanvir now sits on both sides: he makes proposals and approves them.

## 2. Big Picture
**Analogy: a pilot's pre-flight checklist.** Pilots are highly skilled, but they still run through a checklist before take-off, because skilled people under routine pressure skip things. The checklist doesn't fly the plane; it catches predictable omissions. Kahneman, Lovallo and Sibony offer a pre-flight checklist for big decisions: it doesn't make the decision, it checks whether the usual failure points were inspected.

Their argument: individuals can't debias their own thinking, but organisations can build **quality control for decisions**. A decision-maker reviewing a team's recommendation can ask 12 questions that reveal whether self-interest, emotion, groupthink or specific judgement biases shaped it, and can then send the proposal back for specific fixes.

## 3. Key Ideas

### The core idea: review the process, not just the content
The authors start from the familiar finding that we see others' errors more easily than our own. In organisations, recommendations come from teams and decisions are made by leaders, so the leader can act as the bias detector. The checklist is aimed at important, non-routine decisions where a team has made a recommendation; it is not for daily choices. The authors argue that the reviewer should be independent of the team, and that the checklist should be used systematically, not only when someone already suspects a problem. They also cite research suggesting that the quality of the decision *process* matters more for results than the quantity of analysis (check the article for the study details).

### The 12 questions
The questions fall into three groups.

**Ask yourself (the decision-maker):**
1. **Self-interested biases:** Is there any reason to suspect the team of errors motivated by self-interest? *Fix:* review the proposal with extra care, especially for over-optimism.

**Ask the recommenders:**
2. **Affect heuristic:** Has the team fallen in love with its proposal? *Fix:* apply all the checklist's controls rigorously.
3. **Groupthink:** Were there dissenting opinions in the team, and were they explored adequately? *Fix:* ask for dissenting views, discreetly if necessary.
4. **Saliency bias:** Could the diagnosis be overly influenced by a memorable analogy (a past success, a famous case)? *Fix:* ask for more analogies and check how similar they really are.
5. **Confirmation bias:** Have credible alternatives been considered? *Fix:* request additional options.
6. **Availability bias:** If you had to make this decision again in a year, what information would you want, and can you get more of it now? *Fix:* use checklists of the data needed for each kind of decision.
7. **Anchoring bias:** Do you know where the numbers came from? Could there be unsubstantiated numbers, extrapolation from history, or a motivation to use a particular anchor? *Fix:* re-anchor with figures from other models or benchmarks.
8. **Halo effect:** Is the team assuming that a person, organisation or approach that succeeded in one area will succeed in another? *Fix:* eliminate false inferences; look for more comparable examples.
9. **Sunk-cost fallacy and endowment effect:** Are the recommenders overly attached to a history of past decisions? *Fix:* consider the issue as if you were a new leader starting fresh.

**Ask about the proposal itself:**
10. **Overconfidence, planning fallacy, optimistic biases, competitor neglect:** Is the base case overly optimistic? *Fix:* build a case from an outside view; use war games.
11. **Disaster neglect:** Is the worst case bad enough? *Fix:* conduct a premortem.
12. **Loss aversion:** Is the recommending team overly cautious? *Fix:* realign incentives to share responsibility for the risk, or remove risk.

Notice question 12: the checklist is not only about over-optimism. Teams can also be too timid, especially when failure is punished personally (a link to Week 24's blameless culture).

### How to use it well
- **Apply it to recommendations from others**, where you can see bias more easily, and invite others to apply it to yours.
- **Ask the questions of the team, not about them:** the aim is a better proposal, not catching people out.
- **Act on the answers:** each "yes" should lead to a specific fix, such as more options, a re-anchored estimate, or a premortem.
- **Separate decision quality from outcome** (Week 21): a proposal that passes the checklist can still fail.

### Mapping to the course
Many questions are old friends: anchoring and availability (Week 16), halo and overconfidence (Week 17), self-justification and sunk cost (Week 18), groupthink and dissent (Week 19), the outside view (Week 21), the premortem (this week). The checklist is a compact summary of much of Phase 4, turned into action.

## 4. Apply It
A senior engineer brings Tanvir a proposal: replace the team's PostgreSQL reporting queries with a new analytical database, estimated at "four weeks, saves 60% of query time". Tanvir runs the checklist. Self-interest (Q1): the engineer wants experience with this database for his career; not disqualifying, but worth noting. Affect (Q2): his slides are full of enthusiasm and no downsides. Alternatives (Q5): nobody tried adding indexes or a materialised view. Anchoring (Q7): the "60%" came from a vendor benchmark on different data. Halo (Q8): "Company X uses it" is offered as evidence. Worst case (Q11): no plan for running two databases if the migration stalls.

Tanvir doesn't reject the idea. He asks for two cheaper alternatives, a benchmark on their own data, and a premortem. The materialised-view option gets most of the benefit in a week; the new database is deferred.

**Your exercise:**
1. Copy the 12 questions onto one page (or into your notes app) in your own words.
2. Pick one pending proposal at work or in your personal life (a purchase, a project, a vendor, an investment).
3. Answer each question in one line. Mark each as "OK", "concern" or "can't tell".
4. For every "concern" or "can't tell", write the specific fix you would ask for.
5. Note which three questions produced the most useful concerns. Those are your personal priority questions.

*Reflection: imagine someone running this checklist on a proposal you made recently. Which question would you least like them to ask?*

## 5. Read It Critically
The article is a practitioner's piece by authors with consulting backgrounds. The checklist is plausible and draws on solid bias research, but there is little direct evidence that using *this* checklist improves decisions; the supporting study on process versus analysis is correlational and based on managers' reports. Applying 12 questions to every proposal could also slow organisations down or become box-ticking: it suits rare, important decisions, not routine ones (Bezos's point, next topic). Finally, the checklist assumes the reviewer is less biased than the team; a leader who already favours the proposal may use it as a rubber stamp.

**Think about it:** Why do the authors direct the checklist at the decision-maker reviewing a team's recommendation, rather than asking teams to debias themselves?

<details><summary>Model answer</summary>

Because people can't easily see their own biases (the bias blind spot), but they can see others'. A reviewer outside the team is better placed to notice that the team has fallen in love with a plan or anchored on a number. Teams can still use the questions on themselves as preparation, but the main safeguard is an independent, systematic review.
</details>

## 6. Recall
Q: What is the central idea of the Kahneman–Lovallo–Sibony article?
A: Individuals can't reliably debias themselves, but decision-makers can review the process behind others' recommendations with a checklist aimed at specific biases.

Q: What are the three groups of questions?
A: One to ask yourself (self-interest), eight to ask the recommenders (questions 2–9), and three about the proposal itself (questions 10–12).

Q: Which question addresses confirmation bias, and what is the fix?
A: "Have credible alternatives been considered?" Fix: request additional options.

Q: How does the checklist address anchoring?
A: By asking where the numbers came from, and re-anchoring with figures from other models or benchmarks.

Q: What does "Is the worst case bad enough?" target, and what is the fix?
A: Disaster neglect; fix it with a premortem.

Q: Why does the checklist include "Is the team overly cautious?"
A: Loss aversion can make teams too timid, especially when failure is punished personally; the fix is to share or remove risk through incentives.

Q: What should you do when a checklist question raises a concern?
A: Ask for a specific fix, such as more options, outside-view numbers, dissenting views or a premortem, rather than simply rejecting the proposal.

Q: For which decisions is the checklist designed?
A: Important, non-routine decisions based on a team's recommendation, not everyday choices.

@@ 3 | TOPIC | One-way and two-way doors | Match how much effort a decision gets to how reversible it is. | MUST
# One-way and two-way doors

> **Source:** [Amazon 2015 Letter to Shareholders (section on Type 1 and Type 2 decisions)](https://www.sec.gov/Archives/edgar/data/1018724/000119312516530910/d168744dex991.htm) — Jeff Bezos · Primary source · ~15 min · Essential
> **What to read:** Read only the passage on Type 1 (irreversible, 'one-way door') vs Type 2 (reversible) decisions and the warning about using a heavy process for everything.
> **Note:** Published April 2016 as an SEC filing exhibit.

## 1. Why It Matters
After premortems and 12-question checklists, a sensible worry appears: if every decision got this treatment, nothing would ever ship. This short passage solves that problem. It sorts decisions by **reversibility** and argues that most decisions are reversible and should be made quickly by individuals or small groups, while a few are irreversible and deserve slow, careful process. Matching effort to reversibility is a metacognitive skill: deciding *how* to decide before deciding. For an engineering lead it is one of the most practical ideas in the course.

## 2. Big Picture
**Analogy: trying on clothes versus getting a tattoo.** You can try on a jacket in a shop in a minute; if it looks bad, you take it off. There is no point agonising. A tattoo is different: it's hard to undo, so you think for weeks, look at examples, maybe ask friends. Most people instinctively match their care to reversibility in these cases. Organisations often don't: they treat every jacket like a tattoo.

Bezos's thesis: **Type 1** decisions are consequential and irreversible or nearly so, "one-way doors", and need careful, deliberate, consultative process. **Type 2** decisions are reversible, "two-way doors", and should be made quickly by people with good judgement or small groups. Large organisations drift towards using the heavy Type 1 process for everything, and pay in slowness and lost experimentation.

## 3. Key Ideas

### The two types
In his 2015 letter to shareholders, Bezos described:
- **Type 1 decisions:** consequential and irreversible or nearly irreversible. Once you walk through the door and don't like what's on the other side, you can't get back to where you were. These should be made methodically, carefully and slowly, with a lot of deliberation and consultation.
- **Type 2 decisions:** changeable and reversible. If you make a poor one, you don't have to live with the consequences for long; you can reopen the door and go back. These can and should be made quickly by individuals with good judgement or small groups.

His claim is that **most decisions are Type 2**.

### The failure mode he warns about
As organisations grow, Bezos says, they tend to apply the heavyweight Type 1 process to most decisions, including many Type 2 decisions. The results are slowness, unthinking risk aversion, too little experimentation and therefore less invention. He frames it as a tendency that has to be actively resisted.

The opposite mistake is also possible: treating a one-way door as if it were a two-way door, for example making a hasty choice of a database or a public API that will be very costly to undo. The letter concentrates on the first error; your own setting may suffer more from the second. Notice which one you tend to make.

### Context in the letter
The passage sits in a letter that argues that invention requires experimentation, and experimentation requires being willing to fail. Fast Type 2 decisions are what make many cheap experiments possible. In the following year's letter (2016), Bezos added related advice: most decisions should probably be made with about 70% of the information you wish you had, and if you disagree with a decision but it is not a one-way door, you can "disagree and commit". These are worth knowing, but they are not in the 2015 passage.

### Reversibility is a spectrum and can be designed
Few decisions are perfectly reversible or irreversible. Ask:
- **What does undoing it cost?** Time, money, data migration, customer trust, team morale.
- **How long until we know?** A decision that is reversible in theory but only discovered as bad after two years is effectively one-way.
- **Can we make it more reversible?** Feature flags, canary releases, trial periods, small pilots, contracts with exit clauses, abstraction layers. Good engineering often turns one-way doors into two-way doors.

| Decision | Door | Process |
|---|---|---|
| Button colour, internal tool choice, sprint order | Two-way | One person decides; review later |
| Public API contract, primary database, firing someone | One-way (or nearly) | Premortem, checklist, consultation, decision journal |
| Hiring a senior engineer | Mostly one-way | Structured process; trial project if possible |
| Rolling out a new on-call policy | Two-way if piloted | Pilot one team for a month, then decide |

### How this connects
- **Week 21:** two-way doors give fast feedback, which is how judgement improves. One-way doors give slow, rare feedback, so they need the outside view.
- **Week 22:** the premortem and checklist belong mainly to one-way doors.
- **Week 23:** making decisions reversible keeps a system adaptable.

## 4. Apply It
Tanvir's team spends three meetings debating which logging library to use in a new service. Meanwhile a decision about whether to expose an internal ID format in the public mobile API goes through in a five-minute Slack thread. Tanvir sees the mismatch. The logging library is wrapped behind their own interface and could be swapped in a day: a two-way door. He asks one engineer to choose by Friday. The public ID format will be cached by thousands of mobile installs and used by partners: once shipped, effectively a one-way door. He schedules a 30-minute review with the mobile lead and a short premortem ("It's a year later and we regret this ID format. Why?"), which reveals that the format leaks customer counts to competitors.

**Your exercise:**
1. List five decisions currently pending at work or home.
2. For each, estimate the cost of undoing it and how long it would take to discover it was wrong.
3. Classify each as one-way, two-way, or "could be made two-way" (and how: pilot, flag, trial period).
4. For the two-way doors, name who decides and by when, and cut process. For one-way doors, schedule a premortem or checklist.
5. Note which error you tend to make more often: over-processing two-way doors or rushing one-way doors.

*Reflection: what do you gain emotionally from treating a small decision as a big one? (Consider safety from blame, delay, and the comfort of consensus.)*

## 5. Read It Critically
This is a CEO's letter to shareholders, not research: it describes Amazon's culture as its leader sees it and is partly written to reassure investors. The Type 1/Type 2 split is a useful heuristic, but reversibility is often misjudged: "reversible" decisions can have hidden costs (customer trust, data, morale), and teams under time pressure may label a decision two-way to avoid scrutiny. Amazon's fast-decision culture has also been criticised in other areas, such as working conditions, so don't treat the company as proof that the advice always works. Survivorship (Week 12) applies too: we hear this advice from a company that succeeded.

**Think about it:** A colleague says, "Any decision is reversible if you're willing to pay enough." Is the distinction still useful?

<details><summary>Model answer</summary>

Yes, because the useful question is not "possible to reverse?" but "how costly and how slow to reverse, relative to the value of deciding fast?" The distinction is a spectrum of reversal cost. It tells you how much process a decision deserves, and it prompts you to design decisions to be cheaper to reverse (pilots, flags, exit clauses), which is often the best move of all.
</details>

## 6. Recall
Q: What is a Type 1 (one-way door) decision?
A: A consequential decision that is irreversible or nearly so; it should be made slowly and carefully, with deliberation and consultation.

Q: What is a Type 2 (two-way door) decision?
A: A reversible decision whose consequences you don't have to live with for long; it should be made quickly by individuals or small groups with good judgement.

Q: What failure does Bezos say large organisations tend towards?
A: Using the heavy Type 1 process for most decisions, including Type 2 ones, causing slowness, risk aversion, too little experimentation and less invention.

Q: What is the opposite error?
A: Treating a one-way door as a two-way door: making an irreversible decision hastily.

Q: Name three ways to make a decision more reversible in software.
A: Feature flags, canary releases or pilots, and abstraction layers (also trial periods, exit clauses).

Q: Why is a decision that is "reversible" but only found to be wrong after two years effectively one-way?
A: Because the cost of reversal grows with time, and the slow feedback means you live with it for a long time before you can act.

Q: Which tools from this week belong mainly to one-way doors?
A: The premortem and the 12-question checklist.

@@ 3 | TOPIC | The WRAP process | Widen options, reality-test assumptions, attain distance, prepare to be wrong. | NICE
# The WRAP process

> **Source:** [Decisive: How to Make Better Choices in Life and Work (2013)](https://openlibrary.org/search?title=Decisive&author=Heath) — Chip Heath & Dan Heath · Book chapters · ~90 min · Optional
> **What to read:** Read ch. 1 'The Four Villains of Decision Making'; then read one chapter per WRAP step that fits a decision you face (e.g. 'Avoid a Narrow Frame', 'Consider the Opposite', 'Ooch', 'Set a Tripwire').

## 1. Why It Matters
This week's tools each tackle one part of a decision: the premortem stress-tests a plan, the checklist audits a recommendation, Bezos sizes the process. The Heath brothers offer a single, memorable sequence that covers a whole decision from framing to follow-up. It is written for a general audience, full of stories, and easy to remember under pressure. It is optional because most of its ingredients appear elsewhere in this course, but the **tripwire** idea in particular is a practical addition to your decision journal.

## 2. Big Picture
**Analogy: a hiking route with checkpoints.** Before a long hike you look at several routes, not just the first one (widen options). You check the weather and ask someone who has walked it (reality-test). You decide the night before, not when you're cold and tired at the trailhead (attain distance). And you agree in advance: "If we're not at the hut by 3 pm, we turn back" (a tripwire, preparing to be wrong).

Chip and Dan Heath argue that four "villains" spoil decisions, and that a process called **WRAP** counters each: **W**iden your options, **R**eality-test your assumptions, **A**ttain distance before deciding, **P**repare to be wrong.

## 3. Key Ideas

### Ch. 1 — The four villains
| Villain | What it does | WRAP step that counters it |
|---|---|---|
| **Narrow framing** | Treats a choice as "this or not this", missing other options | **Widen** your options |
| **Confirmation bias** | Gathers information that supports what we already want | **Reality-test** your assumptions |
| **Short-term emotion** | Lets the feelings of the moment drive the choice | **Attain** distance |
| **Overconfidence** | Assumes we know how the future will unfold | **Prepare** to be wrong |

The chapter opens with a manager deciding whether to fire an underperforming employee, a classic "whether or not" frame. The authors cite research on organisational decisions suggesting that few decisions considered more than one alternative, and that "whether or not" decisions failed more often than those with several options (check the chapter for the figures).

### The WRAP steps (selected chapters)
- **Widen your options:** avoid a narrow frame. Ask "What else could we do?" and the "vanishing options" test: if you couldn't choose any current option, what would you do? Consider "this *and* that" instead of "this *or* that".
- **Reality-test your assumptions:** **consider the opposite**: what would have to be true for the option you dislike to be the best one? Seek disconfirming information, ask experts about base rates rather than predictions, and **ooch**: run small experiments before committing ("dip a toe in").
- **Attain distance:** short-term emotion fades. Techniques include **10/10/10** (how will I feel about this in 10 minutes, 10 months, 10 years?) and asking "What would I advise my best friend to do?" Clarify core priorities so you can choose between them.
- **Prepare to be wrong:** **bookend** the future (imagine both a very good and a very bad outcome and prepare for each, which is close to a premortem), and **set a tripwire**: a pre-agreed signal or date that forces you to revisit the decision. Tripwires counter the drift of escalating commitment (Week 18): without one, you keep going because you have always kept going.

### Tripwires in practice
A good tripwire is specific and agreed in advance: a deadline ("revisit on 1 June"), a quantity ("if costs exceed 120% of budget"), or a signal ("if two senior engineers ask to leave the project"). It doesn't make the decision for you; it guarantees the decision gets made again, deliberately.

## 4. Apply It
Tanvir has committed to building an internal feature-flag service rather than buying one. The build is two months in. Without a tripwire, it would continue indefinitely, because every month the sunk cost grows. He writes one into his decision journal: "If by 30 April the service still lacks percentage rollouts *or* has caused one production incident, we re-run the buy-vs-build comparison with fresh quotes." He shares it with his director so it can't quietly lapse.

**Your exercise:**
1. Choose one current commitment: a project, a subscription, an investment, a habit, a course.
2. Write what success should look like by a specific date.
3. Set a **tripwire**: a date, a number or a signal that will force a deliberate review.
4. Write what the review will consider (options, fresh information) so it isn't a rubber stamp.
5. Put the tripwire in your calendar and in your decision journal; tell one other person.

*Reflection: which of your current commitments are you continuing mainly because stopping would feel like admitting a mistake?*

## 5. Read It Critically
*Decisive* is popular-science synthesis: lively stories, many drawn from business, and summarised research. The stories are chosen to illustrate the framework, which makes the framework look more powerful than evidence alone would justify. Some cited findings come from single studies or managers' self-reports. The framework itself repackages well-established ideas (consider alternatives, seek disconfirmation, premortems), so its value is as a memory aid rather than as new science.

**Think about it:** How is a tripwire different from simply "keeping an eye on" a decision?

<details><summary>Model answer</summary>

"Keeping an eye on it" relies on noticing and on willingness to reopen the decision, both of which escalation of commitment and self-justification erode. A tripwire is specified in advance, while you are not yet invested, and is concrete (a date, number or signal), so it triggers a review automatically instead of relying on judgement in the moment.
</details>

## 6. Recall
Q: What are the four villains of decision-making in *Decisive*?
A: Narrow framing, confirmation bias, short-term emotion and overconfidence.

Q: What does WRAP stand for?
A: Widen your options, Reality-test your assumptions, Attain distance before deciding, Prepare to be wrong.

Q: What is "ooching"?
A: Running small, cheap experiments to test an option before fully committing.

Q: What is the 10/10/10 technique for?
A: Attaining distance from short-term emotion by asking how you'll feel about the choice in 10 minutes, 10 months and 10 years.

Q: What is a tripwire, and which bias does it counter?
A: A pre-agreed date, number or signal that forces you to revisit a decision; it counters escalation of commitment and drift.

@@ 3 | TOPIC | Practice — Decision process drill | Apply premortems, the checklist and reversibility to real decisions. | MUST
# Practice — Decision process drill

> **Exercise** · ~60 min · Essential

## Goal
Use the week's three tools on real decisions: a premortem on a project, the 12-question checklist on a proposal, and a reversibility triage of five pending decisions. Then change at least one plan and the speed of at least one decision as a result.

## Steps
1. **Premortem (25 min).** Pick a real project starting soon or under way.
   - With your team (ideal): 2 min to brief, 1 min to state the failure ("It's [date]; the project failed badly"), 5 min of silent writing, 10 min of round-robin sharing, 5 min to choose the top risks and owners.
   - Alone: write a one-paragraph failure story, then list reasons for 5 minutes.
   - Either way, finish with three plan changes or warning signals, and add them to your decision journal under "What I'll watch".
2. **12-question checklist (20 min).** Pick one pending proposal, ideally someone else's (a design doc, a vendor choice, a purchase). Answer all 12 questions in one line each and mark them OK / concern / can't tell. Write the specific fix you'll ask for on each concern.
3. **Door triage (10 min).** List five pending decisions. For each: one-way or two-way, reversal cost, time to find out, and the process you'll use. For at least one two-way door, decide today or delegate it. For at least one one-way door, add a step (premortem, checklist, outside view or tripwire).
4. **Log (5 min).** Record the drill in your Thinking Journal: what each tool found that you hadn't seen before.

## Template
**Premortem record**
| Failure reason | Likelihood (H/M/L) | Impact (H/M/L) | Plan change or warning signal | Owner |
|---|---|---|---|---|
| | | | | |

**Checklist record**
| # | Question (short) | OK / concern / can't tell | Evidence | Fix requested |
|---|---|---|---|---|
| 1 | Self-interest? | | | |
| … | | | | |
| 12 | Too cautious? | | | |

**Door triage**
| Decision | One-way / two-way | Cost to reverse | Time to find out | Process: speed up or slow down? |
|---|---|---|---|---|
| | | | | |

## Worked Example
**Premortem:** Tanvir runs it with his team on "Migrate user sessions from in-memory to Redis by end of quarter." Top reasons from 19 written: (1) session serialisation breaks for old mobile app versions (H/H); (2) Redis failover was never tested, so the first failover logs everyone out (M/H); (3) the work stalls when two engineers are pulled onto a customer escalation (H/M). Changes: compatibility tests against the three oldest supported app versions; a failover game-day in week 2; one engineer named as "protected" from escalations.

**Checklist:** a product manager proposes a loyalty-points feature "to raise retention 15%". Concerns: Q2, the PM is clearly in love with it; Q5, no alternatives such as fixing the onboarding drop-off; Q7, "15%" came from a competitor's press release (anchor); Q8, "it worked for the competitor" (halo); Q11, no worst case (points liability on the balance sheet). Fix requested: two alternatives, a retention estimate from their own data, and a one-week experiment.

**Door triage:**
| Decision | Door | Process |
|---|---|---|
| Which CI runner image to use | Two-way | Delegated to Mitu; decide by Friday |
| Team's code-review rotation | Two-way | Try for 3 sprints, then review |
| Public webhook payload format | One-way | Partner review + premortem |
| Promoting a senior engineer | Mostly one-way | Structured evidence; discuss with peer lead |
| Personal: switching pension fund | Two-way-ish (fees to switch) | Outside view on fund returns; decide in 2 weeks |

His journal note: "Three meetings saved on two-way doors this month. The webhook format was about to go out without review."

## Reflect
- Which tool produced the most surprising information? Why there?
- During the premortem, did anyone (including you) hold back a reason? What made it hard to say?
- Did you find yourself defending the proposal you were checking? Whose proposal was it?
- Which decisions were you over-processing, and what was that protecting you from?

## What Good Looks Like
- [ ] A premortem on a real project, with silent writing first and at least 10 reasons.
- [ ] At least three concrete plan changes or warning signals recorded in the decision journal.
- [ ] All 12 checklist questions answered for one real proposal, with fixes for each concern.
- [ ] Five decisions classified with reversal cost and time to find out.
- [ ] At least one decision sped up and one slowed down as a result.
- [ ] A journal note on what the tools revealed that you wouldn't otherwise have seen.

@@ 2 | MODULE | Week 23 — Systems thinking | Explain behaviour as the result of system structure (feedback, delays) rather than individual events. | MUST
# Week 23 — Systems thinking

**Time this week:** about 235 min essential (235 min with every optional item). **Level:** Advanced.

| # | Item | Type | Time | Priority |
|---|---|---|---|---|
| 1 | Stocks, flows, feedback loops and system traps | Book chapters | 130 min | Essential |
| 2 | Leverage points | Essay | 45 min | Essential |
| 3 | Practice — Causal loop diagram | Practice | 60 min | Essential |

**Guiding question:** *Why does the same problem keep coming back, no matter who is in charge or how hard we try?*

So far the course has looked at single judgements and single decisions. This week zooms out. Many recurring problems (technical debt, on-call burnout, a budget that never balances) are not caused by one bad decision but by the **structure** of a system: stocks that accumulate, feedback loops that reinforce or balance, and delays that make us overreact. Meadows's primer teaches you to see that structure and recognise eight common traps. Her leverage-points essay ranks where to intervene, from tweaking numbers (weak) to changing goals and mindsets (strong). The practice row asks you to draw your own recurring problem as a causal loop diagram.

**Suggested order:**
1. Session 1: recall, then Meadows Introduction and ch. 1; skim the ch. 2 diagrams.
2. Session 2: ch. 4 and ch. 5 (the traps).
3. Session 3: the leverage-points essay.
4. Session 4: the causal loop diagram.

**Start-of-week recall (no notes):**
1. Describe the steps of a premortem and why it surfaces more risks than "what could go wrong?".
2. Name six of the twelve biases in the Kahneman–Lovallo–Sibony checklist.
3. What is a two-way door, and what process does it deserve?

@@ 3 | TOPIC | Stocks, flows, feedback loops and system traps | Explain behaviour as the result of system structure (feedback, delays) rather than individual events. | MUST
# Stocks, flows, feedback loops and system traps

> **Source:** [Thinking in Systems: A Primer (2008)](https://openlibrary.org/search?title=Thinking+in+Systems&author=Meadows) — Donella H. Meadows · Book chapters · ~130 min · Essential
> **What to read:** Read the Introduction, ch. 1 'The Basics', ch. 4 'Why Systems Surprise Us' and ch. 5 'System Traps… and Opportunities'. Skim ch. 2's 'systems zoo' for the diagrams. Learn the traps: policy resistance, tragedy of the commons, drift to low performance, escalation, success to the successful, shifting the burden, rule beating, seeking the wrong goal.

## 1. Why It Matters
When something goes wrong repeatedly, we look for the event or the person behind it: the bad deploy, the careless engineer, the expensive month. Meadows shows why that rarely works: the same behaviour keeps reappearing because it is produced by the system's **structure**. Replace the people and the pattern continues. Learning to see stocks, flows, feedback loops and delays gives you a new kind of explanation, one that predicts recurring problems and points to fixes that last. This is the causal reasoning of Week 13 extended to loops, where effects feed back to become causes.

## 2. Big Picture
**Analogy: a bathtub.** The water level is a **stock**: it can only change through the tap (an **inflow**) and the drain (an **outflow**). If the tap runs faster than the drain, the level rises, however much you wish it wouldn't. If you want a lower level, staring at the water does nothing; you must change a flow. And when you turn the tap, the level responds only gradually, so if you keep adjusting by watching the level, you overshoot.

Meadows's thesis: a system is a set of elements connected in a way that achieves something, and its behaviour over time comes mainly from its structure: stocks, flows, feedback loops and delays. Events are just the visible surface. Understanding structure explains why systems surprise us and why well-meant interventions fail, and it reveals recurring traps that have known ways out.

## 3. Key Ideas

### Introduction and ch. 1 — The basics
A **system** has three parts: **elements** (the things), **interconnections** (the relationships and flows of information between them) and a **function or purpose** (what the system actually does, revealed by its behaviour, not by its stated goals). Meadows's key observation is that the least visible parts matter most. Change the elements (replace players on a football team) and the system stays recognisably the same. Change the interconnections (the rules of the game) or the purpose (play to lose) and it becomes a different system.

**Stocks and flows.** A **stock** is anything that accumulates: water, money in an account, trust, bugs in a backlog, knowledge in a team. **Flows** change stocks over time. Stocks change only gradually, so they act as **buffers and delays**: they let inflows and outflows differ for a while. That is why a team can ship features faster than it pays down debt for months before anything visibly breaks.

**Feedback loops.** When a change in a stock affects the flows into or out of that same stock, there is a feedback loop.
- A **balancing loop** pushes a stock towards a goal and resists change: a thermostat, a cup of coffee cooling to room temperature, hiring when the team is overloaded.
- A **reinforcing loop** amplifies change, producing exponential growth or collapse: interest on savings, word-of-mouth growth, a flaky test suite that people ignore, so it gets flakier.

**Delays** in balancing loops cause **oscillation**: by the time a correction takes effect, conditions have changed, so you overshoot. Meadows's example from the systems "zoo" in ch. 2 is a car dealer adjusting orders to inventory, whose stock swings up and down because of delays in perception, response and delivery. Ch. 2 also shows **shifting dominance** (which loop drives behaviour changes over time) and **limits to growth**: every reinforcing loop eventually meets a balancing constraint.

### Ch. 4 — Why systems surprise us
Meadows lists ways our mental models mislead us:
- **Beguiling events:** we focus on events ("the server crashed"), less on patterns of behaviour over time, and least on the structure that produces them. Explanations at the event level can't predict or change much.
- **Linear minds in a nonlinear world:** we expect effects proportional to causes, but systems have thresholds and sudden shifts.
- **Nonexistent boundaries:** where we draw a system's boundary is our choice; problems often come from things we left outside it.
- **Layers of limits:** growth is limited by the scarcest input at any moment, and when you relieve one limit, another becomes binding.
- **Ubiquitous delays:** delays are everywhere, and we consistently underestimate them.
- **Bounded rationality:** people make reasonable decisions using the information they have locally (a term from Herbert Simon), but those locally sensible choices can add up to results no one wants. Blaming individuals misses this: put someone else in the same position with the same information, and they'll do much the same. (Hold on to this for Week 24.)

### Ch. 5 — System traps… and opportunities
Meadows describes common structures that produce problem behaviour, called **archetypes**, each with a way out.

| Trap | What happens | Way out (Meadows's direction) |
|---|---|---|
| **Policy resistance** | Actors pull a stock towards different goals; each push provokes counter-pushes; nothing changes | Let go; bring actors together to find a shared larger goal |
| **Tragedy of the commons** | Individuals overuse a shared resource because the cost is spread over everyone | Educate, privatise, or regulate with mutually agreed rules and feedback |
| **Drift to low performance** | Standards are set by past performance, so each dip lowers the goal | Keep absolute standards; let the best performances raise the bar |
| **Escalation** | Each side tries to outdo the other (arms races, price wars) | Unilaterally step back, or negotiate a balancing loop |
| **Success to the successful** | Winners gain the means to win more | Diversify; level the playing field; limit the winner's share |
| **Shifting the burden to the intervener** (addiction) | A quick fix relieves symptoms while the system's own ability to solve the problem weakens | Avoid it; strengthen the system's own capacity; wean off the fix |
| **Rule beating** | People obey the letter of rules while defeating their purpose | Redesign rules so creativity goes towards the purpose |
| **Seeking the wrong goal** | The system optimises an indicator that doesn't reflect real welfare | Choose indicators that reflect the real goal; don't confuse effort with results |

Software teams meet all of these: "drift to low performance" in test coverage that each quarter is "good enough compared with last quarter", "shifting the burden" when a heroic engineer always fixes production so the team never learns the system, "seeking the wrong goal" when story points become the target (Goodhart's law: when a measure becomes a target, it ceases to be a good measure).

### How to read a causal loop diagram
Arrows link variables; a "+" (or "s") means they move in the **same** direction, a "−" (or "o") in the **opposite** direction. Count the "−" links around a loop: an even number makes it reinforcing (R), an odd number balancing (B). Mark delays with "||" on the arrow.

## 4. Apply It
Tanvir's team has a recurring on-call crisis. Every few months, pages spike, people burn out, and leadership responds with a "stability sprint". Pages drop, feature pressure returns, and the cycle repeats. Each incident review blames a specific bug.

Drawing the structure, he sees a stock (unaddressed operational issues) with an inflow (shortcuts under deadline pressure) and an outflow (reliability work). The stability sprint is a balancing loop with a long delay, which is why the system oscillates. Worse, one senior engineer always fixes the hardest pages at night. That is **shifting the burden**: the team's own ability to handle incidents never grows. The way out is not another stability sprint but reserving a fixed share of each sprint for reliability, and pairing others with the senior engineer on pages.

**Your exercise:**
1. Choose one recurring problem from work or personal life.
2. Sketch its **behaviour over time**: a rough graph of the key variable over months.
3. Identify one **stock** and its main inflows and outflows.
4. Find one reinforcing and one balancing loop, and mark any delays.
5. Compare with the eight traps: which one fits best? Write Meadows's way out in your own words, applied to your case.
6. Keep the sketch; you will refine it in this week's causal loop practice.

*Reflection: what was your explanation of this problem before you drew it? Was it at the level of events, behaviour or structure?*

## 5. Read It Critically
Meadows wrote a primer, and its strength is clarity rather than proof: the archetypes are tools for seeing, not laws. Causal loop diagrams can be drawn to fit almost any story, so they can give a false sense of understanding (the illusion of explanatory depth from Week 4); testing them against data or simulation is better. Some of Meadows's world-modelling work (the 1972 *Limits to Growth*) was controversial; critics argued its models were too aggregated and pessimistic, though defenders note later comparisons of its scenarios with real data. Her values (sustainability, humility) are explicit and shape her examples; that is honest, but worth noticing.

**Think about it:** Why might replacing the "careless" engineer behind a recurring incident not stop the incidents?

<details><summary>Model answer</summary>

Because the behaviour may come from the structure, not the person: the same deadline pressure, missing information, incentives and delays would push any replacement towards similar choices (bounded rationality). Firing the person changes an element, which is usually the weakest kind of change. Changing the information flows, rules or goals that produced the choices is more likely to stop the pattern.
</details>

## 6. Recall
Q: What are the three parts of a system, and which usually matters least for behaviour?
A: Elements, interconnections and function or purpose. Changing the elements usually matters least.

Q: What is a stock, and how can it change?
A: Anything that accumulates (water, money, debt, trust); it changes only through its inflows and outflows.

Q: What is the difference between a balancing and a reinforcing loop?
A: A balancing loop pushes towards a goal and resists change; a reinforcing loop amplifies change, producing growth or collapse.

Q: Why do delays in a balancing loop cause oscillation?
A: Corrections take effect after conditions have changed, so you overshoot in one direction, then the other.

Q: What is "bounded rationality" in Meadows's sense, and why does it matter for blame?
A: People act sensibly on the limited information they have locally; their choices can add up to bad outcomes, so others in the same position would act similarly. Blaming individuals misses the structure.

Q: Describe "shifting the burden to the intervener" and its way out.
A: A quick fix relieves symptoms while weakening the system's own ability to solve the problem; the way out is to strengthen that capacity and wean the system off the fix.

Q: What is "drift to low performance", and how do you escape it?
A: Standards are set by recent performance, so each dip lowers the goal; keep absolute standards and let the best performances set the bar.

Q: In a causal loop diagram, how do you tell whether a loop is reinforcing or balancing?
A: Count the opposite-direction (−) links: an even number means reinforcing, an odd number means balancing.

@@ 3 | TOPIC | Leverage points | Rank interventions from weak (parameters) to powerful (goals, paradigms). | MUST
# Leverage points

> **Source:** [Leverage Points: Places to Intervene in a System (1999)](https://donellameadows.org/archives/leverage-points-places-to-intervene-in-a-system/) — Donella Meadows · Essay · ~45 min · Essential
> **What to read:** Read the full essay (also ch. 6 of the book). Notice her honesty about how counter-intuitive the high-leverage points are.

## 1. Why It Matters
Once you can see a system, the next question is where to push. Most organisational and personal fixes go to the most visible, least powerful places: change a target, add budget, tighten a deadline. Meadows's essay ranks twelve kinds of intervention from weak to strong, and explains why the powerful ones are rarely tried and often resisted. For a team lead, this is the difference between adjusting the WIP limit forever and changing what the team is actually rewarded for.

## 2. Big Picture
**Analogy: tuning a car versus choosing where to drive.** You can adjust tyre pressure (a parameter): helpful, small. You can replace the engine (structure): bigger. You can change the destination (the goal), and suddenly the route, speed and car all change. Or you can question whether you need to drive at all (the paradigm). The further up you go, the less effort it takes to change everything else, and the harder it is to make the change.

Meadows's thesis: there are places in a system where a small shift produces big changes in behaviour, and they follow a rough order of effectiveness. Numbers and parameters are at the bottom; information flows, rules, the power to self-organise, goals and paradigms are near the top. People often find high leverage points intuitively, she adds, but then push them in the wrong direction.

## 3. Key Ideas

### The origin and the warning
Meadows says she wrote the first version of the list in frustration at a meeting about the global trading system, and that it is tentative, offered for discussion rather than as a law. She credits Jay Forrester, the founder of system dynamics, with the observation that people often know where a leverage point is but push it the wrong way (for example, pushing for more growth when slower growth would help). High-leverage points are **counter-intuitive**.

### The twelve leverage points (from least to most effective)
| # | Leverage point | Software / team example |
|---|---|---|
| 12 | **Constants, parameters, numbers** (subsidies, taxes, standards) | Change the sprint length, the bonus, the SLA target |
| 11 | **Sizes of buffers and stabilising stocks**, relative to their flows | Keep spare capacity; bigger cash reserve; larger connection pool |
| 10 | **Structure of material stocks and flows** (physical networks, age structures) | Team topology, service architecture, office layout |
| 9 | **Lengths of delays**, relative to the rate of system change | Shorten deploy pipeline from a day to minutes; faster code review |
| 8 | **Strength of negative (balancing) feedback loops**, relative to the impacts they try to correct | Alerts, error budgets, automatic rollbacks |
| 7 | **Gain around driving positive (reinforcing) feedback loops** | Slow the "debt → slower → shortcuts" spiral; dampen success-to-the-successful |
| 6 | **Structure of information flows** (who has access to what information) | Make costs, incident data or customer pain visible to those who cause them |
| 5 | **Rules of the system** (incentives, punishments, constraints) | Definition of done, promotion criteria, blameless reviews |
| 4 | **The power to add, change, evolve or self-organise system structure** | Letting teams change their own processes and tools |
| 3 | **Goals of the system** | "Ship features" vs "customers succeed with the product" |
| 2 | **The mindset or paradigm** out of which the system arises | "Incidents are someone's fault" vs "incidents reveal the system" |
| 1 | **The power to transcend paradigms** | Holding any paradigm lightly; knowing none is the whole truth |

### Notes on the levels
- **Parameters (12):** Meadows estimates that most attention goes here, yet parameters rarely change behaviour, because the structure stays the same. They matter when they push the system past a threshold.
- **Buffers (11):** bigger buffers stabilise, but they are often physical and expensive to change.
- **Delays (9):** a delay that is long relative to how fast the system changes causes oscillation (Meadows's ch. 2 car dealer). Shortening delays is powerful but often hard; sometimes it is better to slow the system down so the delay matters less.
- **Information flows (6):** one of her best-known examples concerns houses with identical design where those with the electricity meter in the front hall, in plain view, used noticeably less electricity than those with the meter in the basement (check the essay for the figure). Adding a missing feedback loop is often cheap and powerful.
- **Rules (5):** to understand a system's behaviour, she suggests, look at who makes the rules and who benefits from them.
- **Self-organisation (4):** the ability to evolve new structure is what makes systems resilient; experimentation and diversity are the raw material.
- **Goals (3):** change the goal and every element bends to serve it. A new leader who changes the goal can change a whole organisation.
- **Paradigms (2) and transcending them (1):** paradigms are the shared, unstated assumptions out of which goals, rules and structures grow. They can change fast in one person, slowly in societies. Meadows describes the highest point as staying unattached to any paradigm, which echoes Graham's "keep your identity small" (Week 19).

### What to do with it
- When proposing a fix, label its level. If it is 12, ask what the equivalent at 6, 5 or 3 would be.
- Expect resistance at the higher levels: people defend goals and paradigms.
- Check direction: are you pushing the leverage point the right way?

## 4. Apply It
Tanvir's company has a problem with code-review turnaround: pull requests wait two to three days. Previous fixes were all parameters: "reviews within 24 hours" (12), and a reminder bot (a weak 8). He walks up the list. Information (6): a dashboard showing each team's PR age, visible to everyone, including authors waiting. Rules (5): a team rule that you check the review queue before starting new work, plus a limit of two open PRs per person. Goals (3): the team's goal shifts from "story points completed" to "changes in production", so reviewing becomes progress instead of an interruption. Review time drops to under a day within a month, without the reminder bot.

**Your exercise:**
1. Take the recurring problem from the previous note (your system sketch).
2. List every fix you or others have tried. Label each with its leverage level (12 to 1).
3. Propose at least three new interventions at levels 6, 5 and 3 (information, rules, goals).
4. For each, ask whether you are pushing in the right direction: could it make the problem worse?
5. Pick the one you could start within a month and note who would resist it and why.

*Reflection: why do you think most of your past fixes sat near the bottom of the list? What made them feel like the natural choice?*

## 5. Read It Critically
The ordering is Meadows's informed judgement, not an empirical result, and she says so. In practice levels overlap: a new rule can also be a new information flow. Higher leverage is not always better: changing goals or paradigms is slow, risky and may not be in your power, while a parameter change can be exactly right if it pushes the system past a threshold. "Transcending paradigms" is hard to make operational. The electricity-meter story is widely repeated and plausible, but it comes from a single anecdotal study (check her source before quoting numbers).

**Think about it:** Why do people spend most of their effort on parameters if they are the weakest leverage point?

<details><summary>Model answer</summary>

Parameters are visible, measurable, easy to argue about and within most people's authority; changing them doesn't threaten anyone's goals or worldview. Higher leverage points are less visible, need cooperation, and challenge existing power and identity, so they meet resistance. The effort also produces a satisfying sense of action (an event-level fix), even if the structure, and so the behaviour, stays the same.
</details>

## 6. Recall
Q: Which leverage point does Meadows place at the bottom, and which at the top?
A: Bottom (12): constants, parameters and numbers. Top (1): the power to transcend paradigms.

Q: List leverage points 6, 5, 4 and 3.
A: 6 information flows; 5 rules of the system; 4 the power to self-organise (change system structure); 3 the goals of the system.

Q: What is leverage point 2?
A: The mindset or paradigm out of which the system (its goals, rules and structure) arises.

Q: Why can changing information flows be so powerful?
A: It restores missing feedback: people who cause effects start seeing them and adjust, often cheaply.

Q: What warning did Meadows take from Jay Forrester?
A: People often find leverage points intuitively but push them in the wrong direction.

Q: When can a parameter change be the right intervention?
A: When it pushes the system past a threshold that changes its behaviour, or when higher levels are out of reach.

Q: Why do delays matter as a leverage point?
A: A delay that is long relative to how fast the system changes causes oscillation and overshoot; shortening it (or slowing the system) stabilises behaviour.

Q: A team keeps raising its bug-fix target. What higher-leverage alternatives might it try?
A: Make bug impact visible to developers (information), change the definition of done or review rules (rules), or change the goal from features shipped to customer outcomes (goals).

@@ 3 | TOPIC | Practice — Causal loop diagram | Model a recurring problem as a system and find a higher-leverage intervention. | MUST
# Practice — Causal loop diagram

> **Exercise** · ~60 min · Essential

## Goal
Model one recurring problem as a system: draw its causal loop diagram, mark loops and delays, name the trap it matches, and propose at least one intervention above the "parameters" level. Notice which event-level explanation you had been using.

## Steps
1. **Choose the problem (5 min).** It must *recur*: technical debt, on-call overload, missed estimates, a household budget that never balances, a habit you keep restarting. Write the event-level explanation you have been using ("Sprint 12 slipped because of the vendor").
2. **Sketch behaviour over time (5 min).** A rough graph of one or two key variables over months. Is it growing, declining, oscillating, or stuck?
3. **List variables (10 min).** Name 6–10 quantities that can go up or down ("schedule pressure", not "the deadline"). Mark which are stocks.
4. **Draw links (15 min).** Connect them with arrows; label each "+" (same direction) or "−" (opposite). Mark delays with "||". Use paper, a whiteboard, or a text sketch like the template.
5. **Find loops (5 min).** Trace each closed loop. Count the "−" links: even = reinforcing (R), odd = balancing (B). Name each loop in a few words.
6. **Name the trap (5 min).** Compare with Meadows's eight traps. Which fits best? Write her way out in your words.
7. **Intervene (10 min).** Propose one intervention at level 6 or above (information, rules, self-organisation, goals, paradigm). Say which link or loop it changes, and what might push back.
8. **Reflect (5 min).** Answer the reflection question in your Thinking Journal.

## Template
```text
Problem:                         Event-level explanation I'd been using:
Behaviour over time (sketch / description):

Variables (S = stock):
Links:   A --(+)--> B     B --(−)--> C     C --(+, ||delay)--> A
Loops:   R1 "name": A → B → … → A   (number of − links: _ → R/B)
         B1 "name": …
Trap it matches:                 Meadows's way out:
Intervention (level #):          Link/loop it changes:
Who/what will resist:
Reflection: which event-level explanation had I been using, and what did it miss?
```

## Worked Example
**Problem:** Tanvir's team's technical debt. **Event explanation he'd been using:** "We got unlucky with the Q2 customer escalations."

**Behaviour over time:** velocity has declined slowly for 18 months, with brief recoveries after each "cleanup sprint".

```text
Technical debt (S) --(+)--> Time per feature
Time per feature --(+)--> Schedule pressure
Schedule pressure --(+)--> Shortcuts taken
Shortcuts taken --(+, ||months)--> Technical debt
  R1 "Debt spiral": 0 negative links → reinforcing

Schedule pressure --(+, ||1 quarter)--> Cleanup sprints approved
Cleanup sprints --(−)--> Technical debt
Technical debt --(+)--> Time per feature --(+)--> Schedule pressure
  B1 "Occasional cleanup": 1 negative link → balancing, with a long delay
```

**Trap:** mainly **shifting the burden**. Cleanup sprints are the quick fix; they relieve symptoms, but the team's routine ability to keep code healthy never develops. There is also **drift to low performance**: the bar for "acceptable" code quality has quietly dropped each quarter.

**Intervention (level 5, rules, plus level 6, information):** a standing rule that every feature estimate includes refactoring of the code it touches (the "boy-scout rule" made explicit), and a monthly chart showing time-per-feature in the three most-changed modules, shared with the product manager. This weakens the "shortcuts → debt" link and gives the people who set deadlines the missing feedback. **Resistance:** the product manager will see estimates rise by 10–20% at first.

**Reflection:** "I'd been explaining each slowdown by its own event (escalations, a vendor, a sick colleague). Each was true, but every quarter has some such events. The structure turns ordinary events into a steady decline."

## Reflect
- Before drawing, what did you think the cause was? How much of that survived?
- Which link were you least sure about? How could you check it with data?
- Did your diagram include *your own* behaviour as a variable? If not, why not?
- Who else would draw this diagram differently, and what would they add?

## What Good Looks Like
- [ ] A truly recurring problem, with a behaviour-over-time sketch.
- [ ] 6–10 variables named as quantities, with stocks marked.
- [ ] Every link signed; at least one delay marked.
- [ ] At least one reinforcing and one balancing loop, correctly identified.
- [ ] A named trap with Meadows's way out applied to the case.
- [ ] One intervention at leverage level 6 or higher, with the link it changes and likely resistance.
- [ ] A written answer to: which event-level explanation had I been using?

@@ 2 | MODULE | Week 24 — Complex failure, root causes and problem solving | Understand why failures in complex systems have many contributing causes, and why hindsight distorts our view. | MUST
# Week 24 — Complex failure, root causes and problem solving

**Time this week:** about 110 min essential (185 min with every optional item). **Level:** Advanced.

| # | Item | Type | Time | Priority |
|---|---|---|---|---|
| 1 | How complex systems fail | Essay | 20 min | Essential |
| 2 | Blameless postmortems | Book chapter (free online) | 30 min | Essential |
| 3 | Heuristics for solving problems | Book chapters | 60 min | Recommended |
| 4 | Recording decisions in engineering | Essay | 15 min | Optional |
| 5 | Practice — Postmortem and problem-solving drill | Practice | 60 min | Essential |

**Guiding question:** *When something fails, how do I learn the most from it, and when I face a hard problem, how do I approach it methodically?*

This week closes Phase 5 by applying systems thinking to failure. Cook's 18 short points argue that failures in complex systems always have several contributing causes and that "root cause" and "human error" are judgements shaped by hindsight. Google's SRE chapter shows how an engineering organisation turns that idea into a practice: blameless postmortems. Together they link Week 18 (blame breeds self-justification), Week 21 (hindsight and resulting) and Week 23 (structure over events). Pólya then turns from looking back to looking forward: a four-phase method for solving problems, with "look back" as its metacognitive step. Nygard's short essay (optional) gives teams a decision journal: the Architecture Decision Record.

**Suggested order:**
1. Session 1: recall, then Cook (short) and the SRE chapter.
2. Session 2: Pólya Part I and the summary list.
3. Session 3: the postmortem.
4. Session 4: the Pólya problem; optionally Nygard and one ADR.

**Start-of-week recall (no notes):**
1. Explain the bathtub model: what is a stock, what is a flow, and why do stocks change slowly?
2. Name five of Meadows's system traps and one way out.
3. List Meadows's leverage points from 6 up to 1.

@@ 3 | TOPIC | How complex systems fail | Understand why failures in complex systems have many contributing causes, and why hindsight distorts our view. | MUST
# How complex systems fail

> **Source:** [How Complex Systems Fail (1998)](https://how.complexsystems.fail/) — Richard I. Cook · Essay · ~20 min · Essential
> **What to read:** Short — 18 numbered points. Pay attention to the claims that post-accident attribution to a single 'root cause' is fundamentally wrong, and that hindsight bias distorts post-accident assessment. Compare with the Five Whys technique in the original syllabus.

## 1. Why It Matters
After an outage, the instinct is to find *the* cause: the bad config push, the engineer who ran the wrong command. Then you fix that one thing, perhaps discipline that one person, and move on. Cook, a physician and safety researcher, argues that this picture is wrong for complex systems, from hospitals to distributed software. Failures need several things to go wrong together, and hindsight makes the person nearest the failure look careless. This short essay changes how you read incident reports, and it underlies modern blameless postmortems. It is also Meadows's bounded rationality (Week 23) applied to accidents.

## 2. Big Picture
**Analogy: slices of Swiss cheese.** Imagine a system's defences as slices of Swiss cheese stacked in a row: code review, tests, monitoring, on-call. Each slice has holes, and the holes move around. Normally a hole in one slice is blocked by the next. An accident happens only when holes in several slices line up at the same moment. (The image is James Reason's, often used alongside Cook's essay.) Asking for "the root cause" is like asking which slice's hole caused the accident: the question has no single answer.

Cook's thesis, in 18 numbered points: complex systems are hazardous, heavily defended, and always running with some latent flaws. Catastrophe needs several failures together. Single "root causes" and "human error" are not findings but judgements made in hindsight. Safety is created continuously by people adapting, not by components.

## 3. Key Ideas

### The 18 points, grouped
Cook's points are short; here they are in four groups, paraphrased.

**The nature of complex systems (1–6)**
1. Complex systems are intrinsically hazardous.
2. They are heavily and successfully defended against failure (technical, human and organisational defences).
3. Catastrophe requires multiple failures; single-point failures are not enough.
4. They contain changing mixtures of latent failures. Eliminating all of them is impossible.
5. They run in degraded mode: something is always partly broken.
6. Catastrophe is always just around the corner.

**Cause and hindsight (7–8)**
7. Post-accident attribution to a "root cause" is fundamentally wrong. Because failures need several contributors, there is no single cause; picking one reflects social and cultural needs (to blame, to close the matter), not the technical facts.
8. Hindsight biases post-accident assessments of human performance. Knowing the outcome makes the path to it look obvious, and makes people's actions look worse than they appeared at the time.

**Practitioners at the "sharp end" (9–13)**
9. Human operators have dual roles: producing the work *and* defending against failure. After an accident, people emphasise the defending role; before it, organisations push the producing role.
10. All practitioner actions are gambles, taken under uncertainty. Afterwards, a failed gamble is called an error and a successful one is called skill (Duke's resulting, Week 21).
11. Actions at the sharp end resolve all ambiguity. Organisations' goals are often vague or conflicting ("be safe" and "be fast"); front-line people have to resolve the conflict in each action, and are judged on whichever goal turns out to matter.
12. Human practitioners are the adaptable element of complex systems.
13. Human expertise in complex systems is constantly changing (people come and go, technology changes, so expertise must be continually rebuilt).

**Change, defences and safety (14–18)**
14. Change introduces new forms of failure.
15. Views of "cause" limit the effectiveness of defences against future events. Fixes aimed at the "root cause" or the "human error" tend to add rules or remove the operator's discretion, which may not help and can add complexity.
16. Safety is a characteristic of systems, not of their components.
17. People continuously create safety, by adapting moment to moment.
18. Failure-free operations require experience with failure: people need to know where the edges of safe performance are.

### Cook versus the Five Whys
The **Five Whys** (from Toyota's production system) asks "why?" repeatedly until it reaches a root cause. It can be useful for simple, linear problems, and asking "why" more than once is a good habit. But it produces a single chain, so it tends to pick one path through a web of contributors, and where it stops depends on the investigator. Cook would say the chain reflects the investigator's choices more than the system.

| Five Whys | Cook's view |
|---|---|
| One chain of causes | A web of contributing factors |
| Stops at a "root cause" | No privileged stopping point |
| Often ends at a person or a missing rule | Asks why the action made sense at the time |
| Implies a single fix | Implies several improvements and continued learning |

### What to do with it
- In incident reviews, list **contributing factors**, not one root cause.
- For each human action, ask "**Why did this make sense at the time?**" with only the information available then.
- Look for the **conflicting goals** the front line was balancing (speed versus safety).
- Treat near-misses as free lessons: they show where defences held.

## 4. Apply It
A payment outage hits Tanvir's company: an engineer applied a database migration that locked a large table during peak hours. The first draft of the incident report says: "Root cause: engineer ran migration without checking table size." Tanvir rewrites it with Cook in mind. Contributing factors: the migration tool gave no warning about locking; staging had a tenth of production data, so the migration ran instantly there; the team had been asked to finish the feature before a partner launch (conflicting goals, point 11); the runbook said migrations were "safe during business hours", which had been true for small tables; and the on-call alert fired only after five minutes. The engineer's action was a reasonable gamble given what he knew (point 10). The fixes become a lock-time check in the tool, production-sized staging data for large tables, and an updated runbook, not a reprimand.

**Your exercise:**
1. Find a real incident report or failure story (your company's, or a public postmortem from a well-known tech company).
2. Highlight every sentence that names a single cause or a person's error.
3. For each, write the question "Why did this make sense at the time?" and answer it from the information the person had.
4. List at least four contributing factors and map each to one of Cook's 18 points.
5. Rewrite the report's "root cause" section as "contributing factors" in five lines.

*Reflection: when you first read the incident, whose action did you judge as the mistake? How quickly did that judgement form, and what changed it?*

## 5. Read It Critically
Cook's essay is a distilled set of claims from medicine and safety science, not an empirical paper; it assumes rather than demonstrates much. "Root cause is fundamentally wrong" is a strong position: many engineers argue that root-cause analysis, done well, already looks for multiple causes, and that the label matters less than the practice. The view can also be misused to deny accountability for genuine negligence or reckless choices; blameless does not mean consequence-free for repeated, knowing violations. And the essay gives little guidance on *which* contributing factors to fix first; for that you need judgement about leverage (Week 23).

**Think about it:** If there's no single root cause, how do you decide what to fix after an incident?

<details><summary>Model answer</summary>

List the contributing factors, then prioritise fixes by how much they reduce risk across many possible future incidents, not just this one: improve defences that were missing or weak (detection, safeguards in tools), information flows (what operators could see), and conflicting goals (what pressured the gamble). Prefer fixes that are higher-leverage and that don't simply add rules or remove discretion. Several small fixes across different "slices" usually beat one big fix to "the" cause.
</details>

## 6. Recall
Q: Why does Cook say catastrophe requires multiple failures?
A: Complex systems are heavily defended, so a single failure is normally caught; accidents happen only when several flaws combine.

Q: Why does Cook call post-accident attribution to a "root cause" fundamentally wrong?
A: Because failures have several necessary contributors; picking one reflects social needs (blame, closure), not the technical facts.

Q: How does hindsight bias affect post-accident assessments?
A: Knowing the outcome makes the path to it seem obvious and makes people's actions look worse than they seemed at the time.

Q: What does "all practitioner actions are gambles" mean, and how does it link to Week 21?
A: Actions are taken under uncertainty; afterwards, failed gambles are called errors and successful ones skill. That is resulting.

Q: What does it mean that complex systems "run in degraded mode"?
A: Something is always partly broken or flawed; the system works despite latent failures.

Q: Why might "fixing the human error" make a system less safe?
A: Such fixes often add rules or remove operator discretion, adding complexity and reducing the adaptability that creates safety.

Q: What question should you ask about each human action in an incident?
A: Why did this action make sense at the time, given what the person knew?

Q: What is the main weakness of the Five Whys for complex failures?
A: It follows a single causal chain and stops at an arbitrary "root cause", missing the web of contributing factors.

@@ 3 | TOPIC | Blameless postmortems | Run reviews that find contributing factors without blame. | MUST
# Blameless postmortems

> **Source:** [Site Reliability Engineering, ch. 15 'Postmortem Culture: Learning from Failure'](https://sre.google/sre-book/postmortem-culture/) — Google (Betsy Beyer et al., eds.) · Book chapter (free online) · ~30 min · Essential
> **What to read:** Read the chapter. Link it to Weeks 18 and 21: blame produces self-justification and hides information.

## 1. Why It Matters
Cook explains why blame misreads failure. This chapter shows what an engineering organisation does instead, every week, at scale. Google's Site Reliability Engineering (SRE) teams write a **postmortem** after significant incidents and insist it be **blameless**. The reason is not kindness alone: people who expect blame hide information, justify their actions (Week 18) and stop reporting near-misses. For Tanvir, now responsible for how his team handles incidents, this chapter is a practical template, and an example of turning a thinking principle into a cultural habit.

## 2. Big Picture
**Analogy: an airline's anonymous incident reporting.** Aviation became much safer partly because pilots can report their own mistakes and near-misses without being punished. If every report risked your licence, nobody would report, and the airline would learn only from crashes. Blameless postmortems apply the same deal to software: tell us exactly what happened and what you were thinking, and we will fix the system, not punish you.

The chapter's thesis: a postmortem is a written record of an incident, its impact, the actions taken, its causes and the follow-up actions to prevent recurrence. To work, it must be blameless (focused on systems and processes, not individuals), collaborative, reviewed and shared, and supported by a culture that rewards writing them.

## 3. Key Ideas

### What a postmortem is, and when to write one
The chapter defines a postmortem as a written record covering an incident's impact, the actions taken to mitigate or resolve it, the root cause or causes, and follow-up actions. Teams agree on **triggers** in advance so that writing one is routine, not an accusation. The chapter lists examples such as:
- user-visible downtime or degradation beyond a threshold;
- data loss of any kind;
- on-call engineer intervention (a release rollback, rerouting traffic);
- resolution time above a threshold;
- a monitoring failure (the incident was found by a human, not an alert).

Anyone involved can also request a postmortem for an event that doesn't meet the triggers.

### Blameless means focusing on systems
A blameless postmortem assumes that everyone involved had good intentions and did the right thing with the information they had. It focuses on identifying contributing causes without pointing at individuals or teams for bad or inappropriate behaviour. The chapter's core argument is that you can't "fix" people, but you can fix systems and processes so they better support people making good choices. It contrasts blaming language ("we need to rewrite the whole system because X keeps breaking it") with constructive language that describes the problem and proposes improvements (check the chapter for its example wording).

Why it matters, in this course's terms:
- **Blame triggers self-justification** (Week 18): people defend their actions instead of describing them accurately.
- **Blame hides information:** if incidents lead to punishment, people stop surfacing them, and the organisation loses its feedback (Week 17's condition for learning).
- **Blame is resulting** (Week 21): the person was judged by the outcome, not by what they knew.

### Collaborate and share
The chapter describes postmortems as collaborative documents: written in a shared document with real-time editing and comments, drawing on templates, and announced to a wide audience. A postmortem is not finished until it has been **reviewed** by senior engineers, who check things such as:
- Was the key incident data collected for posterity?
- Are the impact assessments complete?
- Was the root cause analysed in enough depth?
- Is the action plan appropriate, and are the resulting bug fixes properly prioritised?
- Were the outcomes shared with relevant stakeholders?

The chapter makes the point that an unreviewed postmortem is barely better than none, and that action items must be tracked to completion.

### Building the culture
Writing postmortems takes time and can feel risky, so the chapter describes activities Google uses to make them normal and valued:
- **Postmortem of the month:** an interesting, well-written postmortem is shared widely.
- **Discussion groups and reading clubs:** teams read and discuss past postmortems.
- **Wheel of Misfortune:** role-playing exercises where engineers re-enact a past incident (a "fire drill" using real history).
- **Visible rewards:** senior leaders acknowledge and celebrate good postmortems and the people who write them, including people who own up to their part.
- **Asking for feedback** on the process itself, to improve it.

### Note the vocabulary tension
The chapter uses the phrase "root cause", which Cook rejects. In practice Google's template allows several causes, and the blameless principle does much of the work Cook asks for. When you write your own, prefer "contributing factors" and keep the blameless mindset; the label matters less than looking for several causes.

| Blameful review | Blameless review |
|---|---|
| "Who did this?" | "What happened, and why did it make sense at the time?" |
| One cause, usually a person | Several contributing factors |
| Fix: reprimand, new rule | Fix: tools, information, process, defences |
| People hide near-misses | Near-misses get reported |

## 4. Apply It
After the payment outage from the Cook note, Tanvir's director asks in Slack: "Who ran the migration?" Tanvir replies that he'll share the postmortem by Thursday and the engineer's name isn't important. He sets up the postmortem in a shared document, invites the engineer to write the timeline (he knows it best), and adds a line at the top: "This review is blameless: we describe actions and reasons, not fault." The engineer writes candidly that he had noticed the table size, checked the runbook, and saw "safe during business hours". That detail, which he would have kept quiet if he expected blame, turns out to be the most useful finding: the runbook was wrong for three other large tables too. Tanvir asks a senior engineer from another team to review the postmortem and adds it to the team's monthly reading.

**Your exercise:**
1. Write down your team's current postmortem triggers, or propose five if you have none.
2. Take your team's most recent incident review (or any public postmortem). Check it against the chapter's review questions: data collected, impact complete, causes deep enough, actions appropriate and tracked, shared?
3. Highlight any blaming language and rewrite two sentences in blameless form.
4. Propose one culture practice from the chapter (postmortem of the month, Wheel of Misfortune, reading club) and plan how to start it in the next month.

*Reflection: think of a time your own mistake caused a problem. What did you leave out when you explained it, and why?*

## 5. Read It Critically
This chapter describes Google's practice as Google presents it, written by its own engineers in a book that also promotes its SRE model. It reports no data on how much postmortems reduce incidents. Large companies have resources (time, tooling, senior reviewers) that small teams lack; you may need a much lighter version. Blamelessness also has limits that the chapter discusses only briefly: deliberate misconduct still needs a response, and "blameless" can become a slogan while people are still quietly judged in promotions. The safety research community (Cook, Sidney Dekker and others) would push further than the chapter, dropping "root cause" altogether.

**Think about it:** How does a blameless culture improve the *accuracy* of information, not just morale?

<details><summary>Model answer</summary>

When people expect blame, they protect themselves: they leave out what they were thinking, what they saw and ignored, and the near-misses they handled quietly. Those are exactly the details that reveal how the system really works. Removing the threat of blame removes the motive for self-justification and concealment, so the organisation gets a more complete and honest picture, the feedback it needs to learn.
</details>

## 6. Recall
Q: What does a postmortem record, according to the SRE chapter?
A: The incident, its impact, the actions taken to mitigate or resolve it, its causes, and follow-up actions to prevent recurrence.

Q: Why agree on postmortem triggers in advance?
A: So that writing a postmortem is routine and expected, not an accusation or a matter of debate after each incident.

Q: Name three postmortem triggers from the chapter.
A: User-visible downtime beyond a threshold, any data loss, on-call intervention such as a rollback (also long resolution time, monitoring failure).

Q: What assumption does a blameless postmortem make about the people involved?
A: That they had good intentions and acted reasonably with the information they had.

Q: Why does blame lead to worse information?
A: People who fear blame justify themselves and hide details and near-misses, so the organisation loses the feedback it needs.

Q: Why does a postmortem need review?
A: To check that data, impact, causes and action items are complete and appropriate; an unreviewed postmortem often changes nothing.

Q: What is the "Wheel of Misfortune"?
A: A role-playing exercise where engineers re-enact a past incident to practise response and learn from it.

Q: How does the SRE chapter's use of "root cause" differ from Cook's view?
A: The chapter uses the term (allowing several causes), while Cook argues that attributing failure to any root cause is fundamentally wrong.

@@ 3 | TOPIC | Heuristics for solving problems | Use Pólya's four phases (understand, plan, carry out, look back) and his heuristic questions. | SHOULD
# Heuristics for solving problems

> **Source:** [How to Solve It (2nd ed. 1957; Princeton Science Library ed. 2014)](https://openlibrary.org/search?title=How+to+Solve+It&author=Polya) — George Pólya · Book chapters · ~60 min · Recommended
> **What to read:** Read Part I ('In the Classroom') and the one-page 'How to Solve It' summary list. The examples are mathematical, but the questions carry over: 'What is the unknown?', 'Do you know a related problem?', 'Can you solve a simpler or partial version?', 'Can you work backwards?', and 'look back' — the metacognitive step.

## 1. Why It Matters
Most of this course has been about evaluating: arguments, evidence, decisions, failures. But much of an engineer's day is spent *solving*: a bug that won't reproduce, a design that won't fit, a performance problem with no obvious cause. Pólya, a mathematician, wrote the classic guide to how problem solvers actually make progress. His four phases are a plan–monitor–evaluate cycle (Week 4) for problems, and his questions are portable prompts for getting unstuck. The final phase, "look back", is the step most people skip and the one that turns a solved problem into lasting skill.

## 2. Big Picture
**Analogy: a good doctor's consultation.** First, the doctor listens and examines until she understands what is actually wrong (understand). Then she considers what has worked for similar patients and picks a treatment (plan). She gives it, checking each step (carry out). At the follow-up, she asks whether it worked and what this case teaches her for the next patient (look back). A doctor who skips the first step treats the wrong illness; one who skips the last never improves.

Pólya's thesis: problem solving can be taught by making the solver's thought process explicit. Four phases (**understand the problem, devise a plan, carry out the plan, look back**) and a set of general questions help you find a way in. Teachers should ask these questions naturally so students learn to ask them of themselves.

## 3. Key Ideas

### Part I — In the classroom
Pólya writes for teachers, who should help students "unobtrusively": ask questions that the student could have asked themselves, so the student internalises them. His worked example is a geometry problem: finding the diagonal of a rectangular box given its length, width and height. A teacher guides the student through the phases with general questions ("What is the unknown?", "Do you know a related problem?") until the student sees that the diagonal is the hypotenuse of a right triangle whose other side is itself a diagonal of the base.

### The four phases and their questions
**1. Understanding the problem.** You must see clearly what is required.
- What is the unknown? What are the data? What is the condition?
- Is the condition sufficient to determine the unknown? Redundant? Contradictory?
- Draw a figure. Introduce suitable notation.
- Separate the parts of the condition.

**2. Devising a plan.** Find the connection between the data and the unknown.
- Have you seen it before, or the same problem in a slightly different form?
- Do you know a related problem? Look at the unknown, and think of a familiar problem with the same or a similar unknown.
- Here is a related problem already solved. Can you use its result or its method?
- Can you restate the problem? Go back to definitions.
- If you can't solve it, try a related problem: a more general one, a more special one, an analogous one, or part of the problem.
- Did you use all the data and the whole condition?

**3. Carrying out the plan.** Check each step. Can you see clearly that it is correct? Can you prove it?

**4. Looking back.** Examine the solution.
- Can you check the result? Can you check the argument?
- Can you derive the result differently? Can you see it at a glance?
- Can you use the result, or the method, for some other problem?

### Heuristics worth borrowing
Pólya's later sections (a "short dictionary of heuristic") expand on several moves. The most useful for engineers:
- **Working backwards:** start from what you want and ask what would immediately produce it, then what would produce that.
- **Specialisation and generalisation:** try a smaller case (one record, one request) or a more general version that turns out to be easier.
- **Auxiliary problems:** solve a simpler, related problem as a stepping stone.
- **Decomposing and recombining:** split the condition into parts, solve them, recombine.
- **Analogy:** find a problem with similar structure. This is Willingham's "deep structure" (Week 1) put to use.

### Why "look back" is the metacognitive step
Looking back is where learning transfers: by asking "Can I use this method elsewhere?", you extract the deep structure from a particular problem's surface. It also catches errors ("Can I check the result?") and builds a personal library of methods. It is to problem solving what the postmortem is to incidents and the review is to the decision journal.

| Pólya phase | Course link |
|---|---|
| Understand the problem | Framing; "What is the real question?" (capstone step 1) |
| Devise a plan | Related problems, analogies, deep structure (Week 1) |
| Carry out the plan | Monitoring (Week 4) |
| Look back | Evaluation, postmortems, decision reviews |

## 4. Apply It
Tanvir's team has a bug: some customers occasionally receive duplicate invoice emails. Two engineers have been trying fixes for days. Tanvir sits down with them and uses Pólya. **Understand:** what exactly is the unknown? Not "why duplicates?" but "under what conditions does one invoice event produce two sends?" Data: 14 duplicate cases, all between 02:00 and 03:00. **Plan:** "Do you know a related problem?" One engineer remembers a past duplicate-message bug caused by a consumer timing out and its message being redelivered. **Specialise:** they replay one invoice event in staging with an artificially slow email provider. Two sends. **Carry out:** they make the send idempotent with a deduplication key and check each step. **Look back:** "Where else could this happen?" Two other consumers have the same pattern; they fix them too and add "idempotent consumers" to the design-review checklist.

**Your exercise:**
1. Choose an open problem: a stubborn bug, a design question, a personal logistics or money problem.
2. **Understand (10 min):** write the unknown, the data and the condition. Draw a diagram.
3. **Plan (10 min):** go through Pólya's plan questions and write an answer to at least four. Try one specialisation or one working-backwards step.
4. **Carry out (as long as needed):** keep a short log of each step and how you checked it.
5. **Look back (10 min):** check the result another way, and write where else the method applies. Note which question unlocked the problem.

*Reflection: which phase do you usually rush? What happens to your problems when you do?*

## 5. Read It Critically
Pólya's examples are mathematical, mostly short problems with known answers; real engineering problems are messier, with unclear goals and missing data. Research on teaching general heuristics (including Alan Schoenfeld's work in mathematics education) suggests that heuristics alone help less than Pólya hoped: students also need domain knowledge, control over when to use which heuristic, and beliefs that persistence pays off. This is Willingham's point again. Treat the questions as prompts that work with your expertise, not as a substitute for it.

**Think about it:** Why might "Do you know a related problem?" be the most powerful of Pólya's questions for an experienced engineer, and the least useful for a beginner?

<details><summary>Model answer</summary>

Because its power depends on having a library of solved problems and seeing deep structure, which comes with experience. An experienced engineer can map a new bug onto a past pattern (redelivery, race condition, cache staleness); a beginner has fewer patterns and tends to notice surface features instead. For beginners, specialising or drawing the problem may help more, while they build that library through "look back".
</details>

## 6. Recall
Q: What are Pólya's four phases?
A: Understand the problem, devise a plan, carry out the plan, look back.

Q: What three things should you identify to understand a problem?
A: The unknown, the data and the condition.

Q: What should you try if you can't solve the problem as stated?
A: A related problem: more general, more special, analogous, or part of the problem.

Q: What does "working backwards" mean?
A: Starting from the goal and asking what would immediately produce it, then what would produce that, until you reach what you have.

Q: Why is "look back" called the metacognitive step?
A: It evaluates the solution and extracts the method for future problems, building transferable skill.

Q: How does Pólya think teachers should help students?
A: Unobtrusively, by asking general questions students could ask themselves, so they internalise them.

Q: What did later research (e.g. Schoenfeld) add to Pólya's approach?
A: Heuristics need domain knowledge, control over when to use them, and productive beliefs; on their own they help less than hoped.

@@ 3 | TOPIC | Recording decisions in engineering | Record context and trade-offs so future readers (including you) can evaluate decisions fairly. | NICE
# Recording decisions in engineering

> **Source:** [Documenting Architecture Decisions (2011)](https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions) — Michael Nygard · Essay · ~15 min · Optional
> **What to read:** Short. An Architecture Decision Record is a decision journal for teams.

## 1. Why It Matters
Six months after a technical decision, a new team member looks at the code and asks, "Why on earth did they do it this way?" Without a record, there are two bad options: accept the decision blindly, or reverse it blindly, possibly breaking something its authors had good reasons to protect. Both are the hindsight problem of Weeks 21 and 24, at team scale. Nygard's short essay proposes a lightweight fix, the Architecture Decision Record (ADR). It is the decision journal from Week 21, made shared and kept next to the code.

## 2. Big Picture
**Analogy: a ship's logbook.** A captain records not just where the ship went but why: "changed course at 14:00 to avoid storm reported to the west." A later reader, seeing the odd route on the map, can judge it fairly. Without the log, the route looks like a mistake.

Nygard's thesis: record each architecturally significant decision in a short, numbered document with a fixed structure (context, decision, status, consequences), kept in the code repository. Small, readable records survive where large architecture documents go stale.

## 3. Key Ideas

### The problem
Nygard notes that in agile projects, large architecture documents are rarely written and, when written, rarely read or updated. Yet the *motivation* behind decisions gets lost. A newcomer then faces his dilemma: blindly accept a decision they don't understand, or blindly change it and risk damage.

### The format
Each ADR is a short text file (Nygard suggests one or two pages), numbered sequentially and never reused, with these sections:
- **Title:** a short noun phrase, e.g. "ADR 9: Use PostgreSQL for order storage".
- **Context:** the forces at play: technical, political, social and project constraints. Written neutrally, as facts.
- **Decision:** the response to those forces, in full sentences and active voice ("We will…").
- **Status:** proposed, accepted, deprecated or superseded (with a link to the ADR that replaces it).
- **Consequences:** what becomes easier and harder as a result, including the negative ones.

Records live in the project repository (for example, `doc/arch/adr-NNN.md`), so they are versioned with the code. A reversed decision is not deleted: the old ADR is marked superseded, preserving history. Nygard frames each record as a conversation with a future developer.

### Why it is a thinking tool
| Decision journal field (Week 21) | ADR equivalent |
|---|---|
| Context, what I know | Context |
| Options considered | Often included in Context |
| Choice and reasons | Decision |
| Expected outcome | Consequences |
| Review | Status: superseded / deprecated |

Writing "Consequences", especially the negative ones, is a small premortem. Writing "Context" protects the decision from resulting: later readers can judge it by what was known.

## 4. Apply It
Tanvir's team chose a message queue over direct HTTP calls between services last quarter. Already a new engineer has proposed "simplifying" back to HTTP. Tanvir writes ADR 14. Context: traffic bursts of ten times normal at month-end; the downstream billing service can't scale fast enough; a past incident when synchronous calls cascaded into an outage. Decision: "We will use a queue between ordering and billing." Consequences: smoother load and isolation from billing outages; harder debugging and eventual consistency, so the customer sees "invoice pending" for up to a minute. The new engineer reads it, agrees the context still holds, and instead proposes better tracing to address the debugging cost.

**Your exercise:**
1. Choose a technical decision made in the last few months (yours or your team's).
2. Write an ADR with Title, Context, Decision, Status and Consequences, at most one page.
3. In Consequences, list at least two negatives honestly.
4. Commit it to the repository (or a shared docs folder) and number it.
5. Add a review date to your decision journal: is the context still true?

*Reflection: when you wrote the Context section, what did you realise you had never actually written down or checked?*

## 5. Read It Critically
This is a short blog post, not research; its value is practical, and there is little formal evidence on ADRs' effect. ADRs can become bureaucratic if required for every small choice, so reserve them for one-way-door decisions (Week 22). They also record only the decision-makers' view of the context, which may already be shaped by the biases you have studied; they preserve reasoning but don't guarantee it was good.

**Think about it:** How does an ADR help a future reader avoid hindsight bias?

<details><summary>Model answer</summary>

It records the context and expected consequences *at the time*, so a later reader can judge the decision by what was known then rather than by how things turned out. It also shows whether the original conditions still hold, which tells the reader whether the decision should now change, rather than whether it was "wrong".
</details>

## 6. Recall
Q: What problem does Nygard say ADRs solve?
A: Lost motivation behind decisions, which forces newcomers either to accept decisions blindly or change them blindly.

Q: What are the sections of an ADR?
A: Title, Context, Decision, Status, Consequences.

Q: What happens to an ADR when a decision is reversed?
A: It is kept and marked superseded, with a link to the new ADR, preserving history.

Q: Why keep ADRs in the code repository?
A: They are versioned with the code, easy to find, and small enough to stay current.

Q: How is an ADR like a decision journal?
A: Both record context, choice, reasons and expected consequences before the outcome is known, so the decision can be reviewed fairly later.

@@ 3 | TOPIC | Practice — Postmortem and problem-solving drill | Analyse a real failure and solve a real problem with explicit method. | MUST
# Practice — Postmortem and problem-solving drill

> **Exercise** · ~60 min · Essential

## Goal
Analyse one real failure without blame, finding several contributing factors and explaining why each action made sense at the time. Then solve one open problem explicitly with Pólya's four phases, noting which question unlocked it.

## Steps
**Part 1: Blameless postmortem (35 min)**
1. **Choose the failure (2 min).** A work incident, or a personal one: a missed deadline, a failed exam, a bad purchase. It should be recent enough that you can reconstruct the timeline.
2. **Timeline (10 min).** List events with times or dates, and for each human action, what the person (perhaps you) knew at that moment. Use only information available then.
3. **Contributing factors (10 min).** At least four, from different "slices": tools, information, process, goals or pressures, people's workload, luck. No single root cause.
4. **Why it made sense (5 min).** For each key action, one sentence: "It made sense at the time because…". If you can't write it, you don't yet understand the event.
5. **Actions (5 min).** Two to four improvements, each with an owner and date, preferably above the parameter level (Week 23). Mark what went *well* too: which defences held?
6. **Check for blame (3 min).** Reread and remove any sentence that judges a person rather than describing an action.

**Part 2: Pólya drill (25 min)**
1. **Choose an open problem:** a bug, design question, planning or money problem you haven't solved yet.
2. **Understand (5 min):** unknown, data, condition; draw it.
3. **Plan (8 min):** go through the plan questions; try at least one of: related problem, specialise, work backwards, solve part.
4. **Carry out (as time allows):** log each step and how you checked it.
5. **Look back (5 min):** check the result; where else does the method apply? Which question unlocked it?

## Template
```text
BLAMELESS POSTMORTEM
Title:                      Date of event:            Author(s):
Summary (3 lines): what happened, impact, current status
Impact:
Timeline:
  time | event / action | what was known at that moment
Contributing factors (≥4):
  1.            2.            3.            4.
Why each key action made sense at the time:
What went well (defences that held):
Where we got lucky:
Action items: action | owner | due | leverage level
Lessons:

PÓLYA LOG
Unknown:            Data:            Condition:
Related problem / heuristic tried:
Plan:
Steps and checks:
Result and check:
Look back: method reusable for…   Question that unlocked it:
```

## Worked Example
**Postmortem (personal):** Tanvir missed the deadline for submitting his team's quarterly plan by four days.

*Timeline:* Monday, director's email sets Friday deadline; Tanvir estimates "half a day". Tuesday–Wednesday, two hiring interviews and a production incident. Thursday evening, he starts and finds he needs capacity numbers from another team. Friday, the other team's lead is on leave. The following Tuesday, he submits.

*Contributing factors:* (1) estimate made by inside view, no reference class: last quarter's plan took two days; (2) a dependency on another team's data, not identified until he started; (3) calendar had no protected time, so the incident absorbed the slack; (4) no early-warning signal: he didn't tell the director until the deadline passed; (5) bad luck: the incident and the colleague's leave.

*Why it made sense:* starting Thursday made sense because, with a half-day estimate, there seemed to be plenty of time; postponing for the incident was the right priority.

*What went well:* the incident response itself; the eventual plan was good.

*Actions:* reference-class estimate for recurring reports (keep a log of actual time); "first 30 minutes" rule: open any planning task on day one to discover dependencies; a tripwire: if a deliverable is not started two days before deadline, notify the requester.

**Pólya:** problem: how to fit two on-call rotations into a team of seven without anyone on call more than one week in five. *Understand:* the unknown is a schedule; condition: two people on call each week, nobody more than once in five weeks. *Specialise:* try a five-week cycle. That needs 10 on-call slots but seven people can each do at most one per five weeks, so 7 slots only. *Look at the condition:* the constraint is impossible as stated. *Restate:* either allow 2-in-7 weeks or add a secondary rotation from a neighbouring team. The question that unlocked it: "Is the condition sufficient? Is it contradictory?" Look back: check feasibility (slots needed vs available) before designing any rotation.

## Reflect
- In the postmortem, where did you first reach for blame (of yourself or someone else)? What did you write instead?
- Which contributing factor would a single "root cause" analysis have missed?
- In the Pólya drill, which phase did you want to skip? What did slowing down there reveal?
- What do this week's two tools have in common? (Hint: both end by looking back.)

## What Good Looks Like
- [ ] A timeline that records what was known at each moment, not what is known now.
- [ ] At least four contributing factors from different categories; no single root cause.
- [ ] A "why it made sense at the time" sentence for each key action.
- [ ] Actions with owners and dates, at least one above the parameter level; what went well also recorded.
- [ ] No blaming language on reread.
- [ ] A Pólya log covering all four phases, with the unlocking question named.
- [ ] A "look back" note on where the method can be reused.
