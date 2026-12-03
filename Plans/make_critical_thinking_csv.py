"""Generate critical-thinking-plan.csv (UTF-8 with BOM) for the Critical Thinking & Metacognition syllabus."""
import csv, sys
from urllib.parse import quote_plus

OUT = sys.argv[1]
COLS = ["Level", "Phase", "Week", "Topic", "Subtopic", "Learning_Objective", "Reading_Type",
        "Resource_Title", "Author", "Resource_Link", "Reading_Guide", "Practical_Exercise",
        "Estimated_Time_Minutes", "Priority", "Completed", "Notes"]

def ol(title, author):
    return f"https://openlibrary.org/search?title={quote_plus(title)}&author={quote_plus(author)}"

# Books (links resolve to Open Library records; buy/borrow any edition)
TFS = ("Thinking, Fast and Slow (2011)", "Daniel Kahneman", ol("Thinking, Fast and Slow", "Kahneman"))
SCOUT = ("The Scout Mindset (2021)", "Julia Galef", ol("The Scout Mindset", "Galef"))
WESTON = ("A Rulebook for Arguments (4th or 5th ed.)", "Anthony Weston", ol("A Rulebook for Arguments", "Weston"))
THINKAGAIN = ("Think Again: How to Reason and Argue (2018)", "Walter Sinnott-Armstrong", ol("Think Again How to Reason and Argue", "Sinnott-Armstrong"))
CB = ("Calling Bullshit: The Art of Skepticism in a Data-Driven World (2020)", "Carl T. Bergstrom & Jevin D. West", ol("Calling Bullshit", "Bergstrom"))
MIS = ("Make It Stick: The Science of Successful Learning (2014)", "Peter C. Brown, Henry L. Roediger III & Mark A. McDaniel", ol("Make It Stick", "Brown"))
DENNETT = ("Intuition Pumps and Other Tools for Thinking (2013)", "Daniel C. Dennett", ol("Intuition Pumps and Other Tools for Thinking", "Dennett"))
SPIEGEL = ("The Art of Statistics: Learning from Data (2019)", "David Spiegelhalter", ol("The Art of Statistics", "Spiegelhalter"))
PEARL = ("The Book of Why (2018)", "Judea Pearl & Dana Mackenzie", ol("The Book of Why", "Pearl"))
TAVRIS = ("Mistakes Were Made (But Not by Me) (3rd ed. 2020)", "Carol Tavris & Elliot Aronson", ol("Mistakes Were Made (But Not by Me)", "Tavris"))
SUPER = ("Superforecasting: The Art and Science of Prediction (2015)", "Philip E. Tetlock & Dan Gardner", ol("Superforecasting", "Tetlock"))
BETS = ("Thinking in Bets (2018)", "Annie Duke", ol("Thinking in Bets", "Annie Duke"))
DECISIVE = ("Decisive: How to Make Better Choices in Life and Work (2013)", "Chip Heath & Dan Heath", ol("Decisive", "Heath"))
MEADOWS = ("Thinking in Systems: A Primer (2008)", "Donella H. Meadows", ol("Thinking in Systems", "Meadows"))
POLYA = ("How to Solve It (2nd ed. 1957; Princeton Science Library ed. 2014)", "George Pólya", ol("How to Solve It", "Polya"))
AMBROSE = ("How Learning Works: Seven Research-Based Principles for Smart Teaching (2010)", "Susan A. Ambrose et al.", ol("How Learning Works", "Ambrose"))

P1 = "Phase 1 – Foundations: How Minds Work (and Fail)"
P2 = "Phase 2 – Arguments, Charity and Clear Language"
P3 = "Phase 3 – Evidence, Numbers and Causes"
P4 = "Phase 4 – Biases, Self-Deception and Intellectual Humility"
P5 = "Phase 5 – Decisions, Uncertainty and Systems"
P6 = "Phase 6 – Integration, Transfer and Mastery"

rows = []
def R(level, phase, week, topic, sub, obj, rtype, res, guide, ex, mins, prio, notes=""):
    title, author, link = res
    rows.append([level, phase, week, topic, sub, obj, rtype, title, author, link, guide, ex, mins, prio, "FALSE", notes])

NONE = ("—", "—", "")
def PR(title):  # a practice row with no external resource
    return (title, "Self (you)", "")

# ---------------- PHASE 1 ----------------
L = "Foundation"
w = 1; T = "Orientation and baseline"
R(L, P1, w, T, "Why critical thinking is hard to learn",
  "Explain why critical thinking does not transfer automatically and what that implies for how to practise it.",
  "Essay",
  ("Critical Thinking: Why Is It So Hard to Teach? (American Educator, Summer 2007)", "Daniel T. Willingham",
   "https://people.bath.ac.uk/edspd/Weblinks/MA_ULL/Resources/Learning%20to%20Learn/Willingham%202008%20AEPR.pdf"),
  "Read all of it (~12 pages). Track three claims: (1) thinking skills are bound to domain knowledge; (2) people fail to see the deep structure of a problem when its surface changes; (3) taught metacognitive strategies help, but only modestly. This is the design rationale for the whole plan: practise every tool on your own domains.",
  "Write a half-page note: 'Which two domains will I practise in?' (e.g. software engineering and personal finance). List three recurring decisions or disagreements in each — these become your practice material for the whole course.",
  50, "Essential", "Linked copy is the 2008 reprint (Arts Education Policy Review). The original is on aft.org (American Educator, Summer 2007, pp. 8–19).")
R(L, P1, w, T, "What scholars mean by critical thinking",
  "Distinguish critical-thinking abilities from critical-thinking dispositions.",
  "Encyclopedia article",
  ("Critical Thinking (Stanford Encyclopedia of Philosophy)", "David Hitchcock", "https://plato.stanford.edu/entries/critical-thinking/"),
  "Skim only the sections on examples, the definition, and abilities vs dispositions. Note how often the dispositions (willingness to suspend judgement, to seek reasons, to reconsider) matter as much as the skills.",
  "Rate yourself 1–5 on five dispositions from the article. Keep the ratings; you will compare them with behaviour you actually record in your journal.",
  40, "Optional", "Reference-quality overview; return to it later if you want the academic map of the field.")
R(L, P1, w, T, "Baseline: metacognitive awareness",
  "Take a measurement of your current metacognitive knowledge and regulation.",
  "Assessment",
  ("Assessing Metacognitive Awareness (Contemporary Educational Psychology 19, 1994) – Metacognitive Awareness Inventory", "Gregory Schraw & Rayne Sperling Dennison",
   "https://doi.org/10.1006/ceps.1994.1033"),
  "You only need the 52-item inventory (in the paper's appendix; university teaching centres also post free copies). Read the short description of the two factors: knowledge of cognition and regulation of cognition.",
  "Complete the inventory honestly; record both sub-scores. You will retake it in Week 27. Remember self-reports are imperfect — this is one data point, not the verdict.",
  30, "Essential")
R(L, P1, w, T, "Baseline: a thinking sample and a calibration check",
  "Produce a record of how you reason today, so improvement can be measured rather than assumed.",
  "Practice", PR("Baseline thinking sample + 10-question calibration test"),
  "Set up a Thinking Journal (notebook or document). Entry template: situation · my claim/decision · confidence (%) · my reasons · what would change my mind · later outcome · lesson.",
  "(1) Pick one live decision or contested question in your work. Write ~600 words: what you believe, why, how confident you are, and what evidence would change your mind. Seal it — do not reread until Week 27. (2) Give 90%-confidence ranges for 10 quantities you are unsure of (e.g. length of the Nile, year a company was founded). Check answers. A well-calibrated person captures about 9 of 10; most people capture 4–6.",
  60, "Essential")

w = 2; T = "Two modes of thinking"
R(L, P1, w, T, "System 1 and System 2, WYSIATI, substitution",
  "Recognise when a fast, intuitive answer has quietly replaced a hard question.",
  "Book chapters", TFS,
  "Read the Introduction and Part I: ch. 1 'The Characters of the Story', ch. 3 'The Lazy Controller', ch. 7 'A Machine for Jumping to Conclusions', ch. 9 'Answering an Easier Question' (~70 pages). Treat 'System 1/2' as Kahneman intends — useful characters, not brain regions. Key ideas: WYSIATI ('what you see is all there is') and substitution.",
  "Each day this week, catch one moment where you answered an easier question than the one asked (e.g. 'Is this candidate good?' became 'Did I like them?'). Log it in the journal.",
  120, "Essential", "Skip ch. 4 'The Associative Machine': many of its priming studies failed to replicate, and Kahneman publicly acknowledged relying on them too heavily. A good first lesson in reading critically even trusted authors.")
R(L, P1, w, T, "Cognitive reflection",
  "Experience the pull of an intuitive wrong answer and notice what it feels like to override it.",
  "Academic article",
  ("Cognitive Reflection and Decision Making (Journal of Economic Perspectives 19(4), 2005)", "Shane Frederick", "https://doi.org/10.1257/089533005775196732"),
  "Answer the three Cognitive Reflection Test questions on the first page BEFORE reading further. Then read the introduction and the discussion; skim the statistics.",
  "Write down how confident you were in each first answer. Reflection: what did 'feeling sure' feel like when you were wrong? That feeling is the thing metacognition has to learn to distrust.",
  30, "Recommended")
R(L, P1, w, T, "Reflection: where intuition serves you",
  "Begin separating situations where fast thinking is reliable from those where it is not.",
  "Practice", PR("WYSIATI audit"),
  "No reading.",
  "For one real decision this week, list what information you did NOT have and how it could have changed the answer. Then list two areas where your quick judgement is usually right. Why there? (Keep this — Week 17 returns to it.)",
  30, "Essential")

w = 3; T = "Scout mindset and motivated reasoning"
R(L, P1, w, T, "Soldier vs scout mindset",
  "Explain how motivated reasoning protects comfort, self-image and belonging at the cost of accuracy.",
  "Book chapters", SCOUT,
  "Read Part I, chapters 1–3 ('Two Types of Thinking', 'What the Soldier Is Protecting', 'Why Truth Is More Valuable Than We Realize'). Note the two questions we unconsciously ask: 'Can I believe this?' (for welcome claims) vs 'Must I believe this?' (for unwelcome ones).",
  "List which needs soldier mindset serves for you (comfort, self-esteem, morale, persuasion, image, belonging) with one concrete example each.",
  90, "Essential")
R(L, P1, w, T, "The research behind motivated reasoning",
  "Understand the psychological evidence that goals shape which evidence we accept.",
  "Academic article",
  ("The Case for Motivated Reasoning (Psychological Bulletin 108(3), 1990)", "Ziva Kunda", "https://doi.org/10.1037/0033-2909.108.3.480"),
  "Dense but foundational. Read the introduction and the concluding discussion. Key point: we are constrained by our ability to build a seemingly reasonable justification — motivation biases the search, it does not let us believe anything.",
  "Write one paragraph applying Kunda's 'illusion of objectivity' to a technical argument you have won or lost.",
  45, "Optional")
R(L, P1, w, T, "Can-I / Must-I log",
  "Detect asymmetric standards of evidence in your own thinking.",
  "Practice", PR("Double-standard log"),
  "No reading.",
  "Record five claims you met this week (news, Slack, code review). For each: did you ask 'Can I believe this?' or 'Must I believe this?' Would you have used the same standard if the claim had favoured the other side? Reflection: which of your beliefs are tied to your identity as an engineer or learner?",
  40, "Essential")

w = 4; T = "Metacognition: monitoring your own thinking"
R(L, P1, w, T, "The original model of metacognition",
  "Describe metacognitive knowledge, experiences, goals and strategies, and use them to name what happens when you think.",
  "Academic article",
  ("Metacognition and Cognitive Monitoring: A New Area of Cognitive-Developmental Inquiry (American Psychologist 34(10), 1979)", "John H. Flavell", "https://doi.org/10.1037/0003-066X.34.10.906"),
  "Short (about 5 pages) and very readable. Focus on the model's four parts. The most useful idea: 'metacognitive experiences' — the feeling of confusion or of knowing — are signals to act on.",
  "For three days, note each time you feel confused or 'sure'. What did you do next? Did you act on the signal or ignore it?",
  30, "Essential")
R(L, P1, w, T, "Plan – monitor – evaluate",
  "Build a personal set of planning, monitoring and evaluating questions.",
  "Academic article",
  ("Promoting Student Metacognition (CBE—Life Sciences Education 11(2), 2012)", "Kimberly D. Tanner", "https://pmc.ncbi.nlm.nih.gov/articles/PMC3366894/"),
  "Written for teachers, but the question tables (planning / monitoring / evaluating, for a single task and for learning in general) are the most practical metacognition resource in this plan. Read the framing, then study the tables.",
  "Adapt Tanner's tables into your own 6-question checklist (2 plan, 2 monitor, 2 evaluate). Use it on one real work task: before (goal, approach, time estimate, confidence), two check-ins during, and an after-review (what worked, estimate error).",
  60, "Essential")
R(L, P1, w, T, "The illusion of explanatory depth",
  "Experience the gap between feeling you understand something and being able to explain it.",
  "Academic article",
  ("The Misunderstood Limits of Folk Science: An Illusion of Explanatory Depth (Cognitive Science 26(5), 2002)", "Leonid Rozenblit & Frank Keil", "https://doi.org/10.1207/s15516709cog2605_1"),
  "Read the abstract and Study 1 only. Do the exercise BEFORE reading.",
  "Rate 1–7 how well you understand (a) how a zipper works, (b) how an HTTPS connection is set up, (c) how a central bank changes interest rates. Write a step-by-step causal explanation of each. Re-rate. Record the drop — this is the gap your study habits must close.",
  40, "Essential")
R(L, P1, w, T, "Limits of introspection",
  "Recognise that we often cannot directly see the causes of our own judgements.",
  "Academic article",
  ("Telling More Than We Can Know: Verbal Reports on Mental Processes (Psychological Review 84(3), 1977)", "Richard E. Nisbett & Timothy D. Wilson", "https://doi.org/10.1037/0033-295X.84.3.231"),
  "Long classic; read the introduction, a few experiments, and the conclusion. Implication for this course: metacognition must rely on written records and outcomes, not on remembering 'why I decided'.",
  "Re-read one journal entry from Week 1. Does the reason you wrote then match the reason you would give now?",
  60, "Optional")

w = 5; T = "Learning that sticks"
R(L, P1, w, T, "Retrieval and illusions of knowing",
  "Replace rereading and highlighting with retrieval practice, and recognise fluency illusions.",
  "Book chapters", MIS,
  "Read ch. 1 'Learning Is Misunderstood', ch. 2 'To Learn, Retrieve', ch. 5 'Avoid Illusions of Knowing'. The rest of the book comes in Week 25. Key idea: the ease of rereading feels like learning but mostly is not; effortful recall is.",
  "From now on, after every reading: close the book, write a 5-minute brain dump, then make 3–5 question-and-answer cards. Start each study week with 10 minutes of recall from the previous week, without notes.",
  140, "Essential", "This week is placed early on purpose: it makes the rest of the course stick.")
R(L, P1, w, T, "Which study techniques work",
  "Rank common study techniques by evidence and audit your own habits.",
  "Essay",
  ("Strengthening the Student Toolbox: Study Strategies to Boost Learning (American Educator, Fall 2013)", "John Dunlosky", "https://www.aft.org/ae/fall2013/dunlosky"),
  "Accessible summary of Dunlosky et al. (2013, Psychological Science in the Public Interest). Note the ten techniques and their ratings; practice testing and distributed practice rate highest.",
  "Estimate what share of your current study time goes to low-utility techniques (rereading, highlighting, summarising). Set one rule to change it.",
  40, "Recommended")

# ---------------- PHASE 2 ----------------
L = "Foundation → Intermediate"
w = 6; T = "The anatomy of an argument"
R(L, P2, w, T, "Premises, conclusions, generalisations and analogies",
  "Reconstruct an argument in standard form, including unstated premises.",
  "Book chapters", WESTON,
  "Read the introduction and the first three chapters (general rules for short arguments; arguments by example/generalisation; arguments by analogy). Short and dense — each rule is a question you can ask of any argument.",
  "Turn each rule into a question (e.g. 'Are the examples representative?') and keep the list; you will grow it into a checklist in Week 9.",
  50, "Essential")
R(L, P2, w, T, "Why argue, and how to spot and complete arguments",
  "Use arguments as tools for understanding rather than winning; supply missing premises charitably.",
  "Book chapters", THINKAGAIN,
  "Read Part I (Why to Argue) and the first half of Part II (spotting, stopping and completing arguments). Pay attention to 'assuring', 'guarding' and 'discounting' words — they show where an arguer is confident or exposed.",
  "Highlight assuring/guarding/discounting words in one opinion piece and one internal design document.",
  90, "Recommended", "Free alternative: Duke's Coursera course 'Think Again I: How to Understand Arguments' (free to audit): https://www.coursera.org/learn/understanding-arguments")
R(L, P2, w, T, "Reconstruction drill",
  "Apply standard-form reconstruction to real arguments, including your own.",
  "Practice", PR("Three reconstructions"),
  "No reading.",
  "Reconstruct three arguments in numbered premise–conclusion form: an op-ed, a technical proposal (RFC or design doc), and an argument you made recently. Make hidden premises explicit. Mark the weakest premise in each. Reflection: was your own argument harder to reconstruct fairly? Why?",
  60, "Essential")

L = "Intermediate"
w = 7; T = "Charity, steelmanning and argument mapping"
R(L, P2, w, T, "Thinking tools: mistakes, Rapoport's rules, Sturgeon's law",
  "Use a small set of practical habits for fair, productive criticism.",
  "Book chapters", DENNETT,
  "Read the section 'A Dozen General Thinking Tools' (about 45 pages, very short chapters). Focus on: using mistakes, reductio ad absurdum, Rapoport's rules (restate the other view so well its holder thanks you before you criticise it), Sturgeon's law, Occam's broom, the 'surely' alarm, rhetorical questions, and 'deepities'.",
  "Pick one tool per day and use it deliberately in a meeting, review or conversation. Log what happened.",
  75, "Essential", "Free taste: Dennett's 2013 Observer extract 'Daniel Dennett's seven tools for thinking': https://www.theguardian.com/books/2013/may/19/daniel-dennett-intuition-pumps-thinking-tools")
R(L, P2, w, T, "Why practice and argument mapping work",
  "Understand the evidence that critical thinking improves through deliberate practice with visible reasoning.",
  "Academic article",
  ("Teaching Critical Thinking: Some Lessons from Cognitive Science (College Teaching 53(1), 2005)", "Tim van Gelder", "https://doi.org/10.3200/CTCH.53.1.41-48"),
  "Short and practical. Six lessons; the key ones are that critical thinking is hard, needs deliberate practice, and is helped by making the structure of reasoning visible (argument maps).",
  "Write which of the six lessons this plan already applies and which you need to add.",
  40, "Recommended")
R(L, P2, w, T, "Map a real disagreement",
  "Represent a disagreement as a map of claims, reasons, objections and rebuttals, and steelman the side you oppose.",
  "Practice", PR("Argument map + steelman"),
  "Paper, a whiteboard, or a text-based tool (e.g. Argdown, https://argdown.org) all work.",
  "Map one live disagreement (team decision or public debate): main claim at top, reasons and objections below, evidence at the leaves. Then write the opposing view following Rapoport's rules. If you can, ask someone who holds that view whether you got it right.",
  60, "Essential")

w = 8; T = "Deduction, conditionals, necessary and sufficient"
R(L, P2, w, T, "Valid forms and common invalid forms",
  "Tell validity from soundness; spot affirming the consequent and denying the antecedent.",
  "Book chapter", WESTON,
  "Read the chapter on deductive arguments (modus ponens, modus tollens, hypothetical syllogism, disjunctive syllogism, dilemma, reductio ad absurdum).",
  "Write one example of each form from your own work.",
  40, "Essential")
R(L, P2, w, T, "Validity and soundness, more formally",
  "Use the precise definitions of argument, validity and soundness.",
  "Open textbook",
  ("forall x: Calgary – An Introduction to Formal Logic (free)", "P. D. Magnus, Tim Button et al.", "https://forallx.openlogicproject.org/"),
  "Read Part I only (the first three short chapters: arguments, the scope of logic, other logical notions). Stop before symbolisation unless you enjoy it.",
  "Build two arguments that are valid but unsound, and two that are invalid with true premises and a true conclusion.",
  50, "Recommended")
R(L, P2, w, T, "Conditionals at work",
  "Apply conditional reasoning to specifications and debugging.",
  "Practice", PR("Wason task + requirements and debugging drill"),
  "Before reading anything, try the Wason selection task (cards showing E, K, 4, 7; rule: 'If a card has a vowel on one side, it has an even number on the other'. Which cards must you turn over?). Answer: E and 7.",
  "(1) Rewrite five requirements from your work as 'if', 'only if' or 'unless' statements; mark necessary vs sufficient conditions. (2) Find affirming the consequent in a debugging story ('If the cache is stale, users see old data; users see old data; so the cache is stale'). What other causes fit the symptom?",
  45, "Essential")

w = 9; T = "Induction, sources, causes and fallacies"
R(L, P2, w, T, "Sources, causal arguments and fallacies",
  "Judge arguments from authority and causal arguments, and use fallacies as questions rather than labels.",
  "Book chapters", WESTON,
  "Read the chapters on arguments about sources (authority) and arguments about causes, plus the appendix on fallacies.",
  "Add the new questions to your Week 6 list.",
  50, "Essential")
R(L, P2, w, T, "How not to argue: fallacies and refutation",
  "Recognise fallacies of clarity, relevance and vacuity, and refute arguments constructively.",
  "Book chapters", THINKAGAIN,
  "Read the second half of Part II (evaluating arguments) and Part III (How Not to Argue: avoiding fallacies; refuting arguments), plus the Conclusion 'Rules to Follow'.",
  "Find one example each of equivocation, a straw man and begging the question in recent material.",
  90, "Recommended")
R(L, P2, w, T, "Fallacies in context",
  "Understand why many 'fallacies' are reasonable in some contexts (e.g. deferring to genuine experts).",
  "Encyclopedia article",
  ("Fallacies (Internet Encyclopedia of Philosophy)", "Bradley Dowden", "https://iep.utm.edu/fallacy/"),
  "Read the opening sections on what a fallacy is; use the long A–Z list only as a reference.",
  "Find one case where an 'appeal to authority' was the right move and say why.",
  30, "Optional")
R(L, P2, w, T, "Your argument checklist",
  "Condense the rules into a short checklist you will actually use.",
  "Practice", PR("Personal 10-question argument checklist"),
  "No reading.",
  "Turn your rule-questions into a checklist of no more than 10 questions (e.g. 'What must be true for this to follow?', 'Is the authority expert on this exact question, and independent?', 'What else could explain this?'). Apply it to two articles. Remove any question you never used.",
  45, "Essential")

w = 10; T = "Clear language — review and Mastery Check 1"
R(L, P2, w, T, "Clear language and clear thought",
  "Connect vague, inflated language with vague thinking, and write more precisely.",
  "Essay",
  ("Politics and the English Language (1946)", "George Orwell",
   "https://www.orwellfoundation.com/the-orwell-foundation/orwell/essays-and-other-works/politics-and-the-english-language/"),
  "Read the whole essay. Note the six rules at the end and Orwell's point that the rules are less important than the attitude behind them.",
  "Rewrite one vague paragraph from your workplace (strategy statement, status update) so every claim could be checked.",
  40, "Essential")
R(L, P2, w, T, "Writing as a test of understanding",
  "Use writing to find gaps in your own thinking.",
  "Essay", ("Putting Ideas into Words (2022)", "Paul Graham", "https://paulgraham.com/words.html"),
  "Very short. Connect it to the illusion of explanatory depth (Week 4).",
  "No separate exercise — the mastery check below is the exercise.",
  10, "Essential")
R(L, P2, w, T, "Cumulative review: Weeks 1–9",
  "Retrieve and connect what you have learned, and find your gaps.",
  "Review", PR("Blank-page review"),
  "No new reading.",
  "Without notes, write a half-page per week (Weeks 1–9): the core idea, one example from your life, and one question you still have. Then check against your notes and cards. Mark gaps and re-study only those.",
  60, "Essential")
R(L, P2, w, T, "Mastery Check 1: map and critique",
  "Show that you can analyse a substantial argument fairly and clearly.",
  "Assessment", PR("Mastery Check 1 – argument analysis"),
  "Choose a well-argued essay or internal proposal of about 2,000 words that you disagree with, or are unsure about.",
  "Produce (a) an argument map, (b) a one-page charitable critique, (c) a verdict with a % confidence. Score yourself 0–2 on each: main claim stated in one sentence; key premises including hidden ones; strongest objection identified; no straw men; plain, checkable language. Then ask a colleague (or an AI assistant told to be a harsh reviewer) to critique it, and compare their view with your self-score. Write down where your self-assessment was off.",
  120, "Essential")

# ---------------- PHASE 3 ----------------
w = 11; T = "Information, misinformation and lateral reading"
R(L, P3, w, T, "What bullshit is and how it spreads",
  "Recognise claims made without regard to truth, and how the information ecosystem rewards them.",
  "Book chapters", CB,
  "Read ch. 1 'Bullshit Everywhere', ch. 2 'Medium, Message, and Misinformation', ch. 3 'The Nature of Bullshit'. Note Brandolini's principle (refuting nonsense takes far more effort than producing it) and the 'black box' heuristic — you can often judge the inputs and outputs without understanding the method.",
  "Collect three examples of 'black box' claims from your field and apply the heuristic.",
  90, "Essential", "Companion course site with case studies and lecture videos (University of Washington): https://www.callingbullshit.org/")
R(L, P3, w, T, "SIFT: Stop, Investigate the source, Find better coverage, Trace claims",
  "Check sources quickly using the lateral-reading habits of professional fact-checkers.",
  "Essay", ("SIFT (The Four Moves) (2019)", "Mike Caulfield", "https://hapgood.us/2019/06/19/sift-the-four-moves/"),
  "Short. The key change: leave the page and see what others say about the source, instead of judging it by its own look.",
  "Fact-check three claims (an industry statistic, a health claim, a claim about AI capabilities) with SIFT, 10 minutes each. Record your confidence before and after. Was your first impression a good guide?",
  45, "Essential", "Free book-length version: 'Web Literacy for Student Fact-Checkers' (Caulfield, 2017): https://webliteracy.pressbooks.com/ . Book: 'Verified' (Caulfield & Wineburg, 2023).")

w = 12; T = "Numbers, samples and selection effects"
R(L, P3, w, T, "Numbers, denominators and selection bias",
  "Spot misleading numbers, missing denominators and biased samples.",
  "Book chapters", CB,
  "Read ch. 5 'Numbers and Nonsense' and ch. 6 'Selection Bias'. Note Goodhart's law, percentages vs percentage points, and survivorship and right-censoring examples.",
  "See the combined exercise below.",
  80, "Essential")
R(L, P3, w, T, "Small samples and regression to the mean",
  "Avoid reading causes into chance variation.",
  "Book chapters", TFS,
  "Read ch. 10 'The Law of Small Numbers' and ch. 17 'Regression to the Mean'. Kahneman's flight-instructor story is the one to remember.",
  "See the combined exercise below.",
  50, "Essential")
R(L, P3, w, T, "Statistics as clear thinking",
  "Build intuition for summarising and communicating numbers honestly.",
  "Book chapters", SPIEGEL,
  "Read the Introduction and chapters 1–3 (proportions, summarising numbers, populations and measurement). The best non-technical statistics book for this purpose.",
  "Redraw one chart from a report so it answers the real question more honestly.",
  90, "Optional")
R(L, P3, w, T, "Metrics audit",
  "Apply number sense to your own organisation's data.",
  "Practice", PR("Dashboard audit"),
  "No reading.",
  "Take one report or dashboard you rely on. Find (1) a missing or shifting denominator, (2) a possible selection or survivorship effect, (3) a story that might be regression to the mean (e.g. 'the worst-performing team improved after we intervened'). Reflection: which of these had you already believed without checking?",
  45, "Essential")

w = 13; T = "Correlation, causation and rival explanations"
R(L, P3, w, T, "Causality",
  "Separate correlation from causation and list rival explanations.",
  "Book chapter", CB,
  "Read ch. 4 'Causality'. Note confounders, reverse causation, and how a causal word ('boosts', 'leads to') slips into reporting on correlational studies.",
  "See the exercise below.",
  45, "Essential")
R(L, P3, w, T, "What causes what?",
  "Understand how randomised trials and observational studies differ in what they can show.",
  "Book chapter", SPIEGEL,
  "Read ch. 4 'What Causes What?'. Note the Bradford Hill criteria as a way to judge causal claims without an experiment.",
  "Apply the Bradford Hill criteria to one causal claim in your field.",
  50, "Recommended")
R(L, P3, w, T, "The ladder of causation",
  "Distinguish association, intervention and counterfactual questions.",
  "Book chapter", PEARL,
  "Read ch. 1 'The Ladder of Causation' only. Ambitious and opinionated; read it as a strong argument, not settled truth.",
  "Classify five questions from your work as rung 1 (seeing), 2 (doing) or 3 (imagining).",
  60, "Optional")
R(L, P3, w, T, "Rival explanations drill",
  "Design cheap tests that separate causal hypotheses.",
  "Practice", PR("Rival explanations drill"),
  "No reading.",
  "Take three causal claims from your work (e.g. 'Since we added code review, bugs dropped'). For each, list rival explanations: confounder, reverse causation, chance, selection, regression, measurement change. Then design the cheapest test that would separate them (staggered rollout, A/B test, before/after with a control group).",
  45, "Essential")

L = "Intermediate → Advanced"
w = 14; T = "Probability, base rates and Bayesian updating"
R(L, P3, w, T, "Bayes' theorem visually",
  "Update beliefs in proportion to the strength of evidence.",
  "Video", ("Bayes theorem, the geometry of changing beliefs", "Grant Sanderson (3Blue1Brown)", "https://www.youtube.com/watch?v=HZGCoVF3YvM"),
  "Watch the whole video (~15 minutes) and pause to predict answers. The aim is a picture of updating, not a formula.",
  "Explain Bayes' rule to someone else (or in writing) using only the picture.",
  25, "Essential")
R(L, P3, w, T, "Base rates and representativeness",
  "Avoid base-rate neglect and the conjunction fallacy.",
  "Book chapters", TFS,
  "Read ch. 14 'Tom W's Specialty', ch. 15 'Linda: Less Is More', ch. 16 'Causes Trump Statistics'. Note how a vivid description crowds out a base rate.",
  "See the exercise below.",
  60, "Essential")
R(L, P3, w, T, "Probability and Bayesian learning",
  "Use natural frequencies and Bayesian reasoning with real data.",
  "Book chapters", SPIEGEL,
  "Read ch. 8 'Probability' and ch. 11 'Learning from Experience the Bayesian Way'.",
  "Redo one Week 13 claim as a Bayesian update.",
  80, "Optional")
R(L, P3, w, T, "Updating with numbers",
  "Practise explicit probabilistic updating on medical and engineering problems.",
  "Practice", PR("Natural frequencies + debugging Bayes"),
  "No reading.",
  "(1) A disease affects 1% of people; a test catches 90% of cases and wrongly flags 9% of healthy people. Use 1,000 imaginary people to find P(disease | positive). (Answer ≈ 9%.) (2) For a recent incident or bug, assign prior probabilities to three hypotheses, then update after each clue, writing the numbers down. Reflection: did you anchor on your first hypothesis?",
  50, "Essential")

w = 15; T = "How science goes wrong — Mastery Check 2"
R(L, P3, w, T, "Don't fool yourself",
  "Adopt the scientist's habit of reporting everything that could undermine your own conclusion.",
  "Essay", ("Cargo Cult Science (Caltech commencement address, 1974)", "Richard P. Feynman", "https://calteches.library.caltech.edu/51/2/CargoCult.htm"),
  "Read the whole address. Key line: 'The first principle is that you must not fool yourself — and you are the easiest person to fool.'",
  "Write what 'leaning over backwards' would mean in your next status report or design review.",
  25, "Essential")
R(L, P3, w, T, "Why published science is fragile",
  "Explain publication bias, p-hacking, and why individual studies mislead.",
  "Book chapter", CB,
  "Read ch. 9 'The Susceptibility of Science'.",
  "See Mastery Check 2.",
  45, "Essential")
R(L, P3, w, T, "The replication crisis",
  "Understand the evidence behind the replication crisis.",
  "Academic article",
  ("Why Most Published Research Findings Are False (PLoS Medicine 2(8), 2005)", "John P. A. Ioannidis", "https://doi.org/10.1371/journal.pmed.0020124"),
  "Read the summary and the corollaries; the argument is clear even if you skip the formulas. Then look at the abstract of Open Science Collaboration (2015), 'Estimating the reproducibility of psychological science', Science 349: https://doi.org/10.1126/science.aac4716",
  "Name two popular psychology findings you have repeated to others. Check whether they replicated.",
  50, "Optional")
R(L, P3, w, T, "Mastery Check 2: evidence dossier",
  "Show that you can judge the quality of evidence on a contested question and reach a calibrated verdict.",
  "Assessment", PR("Mastery Check 2 – evidence dossier"),
  "Choose a contested question in your field (e.g. 'Does test-driven development reduce defects?', 'Does remote work reduce productivity?').",
  "Two pages: find the best 3–5 sources (use SIFT); rate each for design (experiment / observational / anecdote), sample, and conflicts of interest; separate causal from correlational claims; give a verdict as a % confidence and state what evidence would change it. Reflection: how did your confidence move while you researched, and why?",
  150, "Essential")

# ---------------- PHASE 4 ----------------
L = "Advanced"
w = 16; T = "Heuristics and biases"
R(L, P4, w, T, "The original heuristics paper",
  "Explain representativeness, availability and anchoring from the primary source.",
  "Academic article",
  ("Judgment under Uncertainty: Heuristics and Biases (Science 185, 1974)", "Amos Tversky & Daniel Kahneman", "https://doi.org/10.1126/science.185.4157.1124"),
  "Read the whole paper (8 pages). Notice the claim: heuristics are usually useful but lead to systematic errors. Compare how precisely it is written with popular 'bias lists'.",
  "See the exercise below.",
  45, "Essential")
R(L, P4, w, T, "Anchors and availability",
  "Recognise anchoring and availability in estimates and risk judgements.",
  "Book chapters", TFS,
  "Read ch. 11 'Anchors', ch. 12 'The Science of Availability', ch. 13 'Availability, Emotion, and Risk'.",
  "See the exercise below.",
  60, "Essential")
R(L, P4, w, T, "A practitioner's list of misjudgements",
  "See how biases combine in business and life.",
  "Talk transcript", ("The Psychology of Human Misjudgment (1995 talk, revised 2005)", "Charlie Munger", "https://fs.blog/great-talks/psychology-human-misjudgment/"),
  "Long; read the first ten tendencies and the 'lollapalooza' discussion. It is a practitioner's synthesis, not research — check its claims against what you have read.",
  "Pick the tendency you see most often at work and find one example.",
  60, "Optional")
R(L, P4, w, T, "Process fixes, not willpower",
  "Find biases in your own records and design process changes against them.",
  "Practice", PR("Bias audit of your own journal"),
  "Important: knowing the name of a bias barely protects you from it (see Week 18). Fixes must change the process, not rely on 'trying harder'.",
  "Re-read your journal from Weeks 1–15. Find two clear cases of anchoring or availability. For each, design a process fix (e.g. 'Everyone writes their estimate before discussion'; 'Look up the base rate before reading the case details').",
  45, "Essential")

w = 17; T = "Overconfidence, and when to trust intuition"
R(L, P4, w, T, "Illusions of understanding and validity",
  "Recognise overconfidence in stories and expert judgement, and know when simple rules beat intuition.",
  "Book chapters", TFS,
  "Read ch. 19 'The Illusion of Understanding', ch. 20 'The Illusion of Validity', ch. 21 'Intuitions vs. Formulas', ch. 22 'Expert Intuition: When Can We Trust It?'.",
  "See the exercise below.",
  90, "Essential")
R(L, P4, w, T, "Conditions for real intuitive expertise",
  "Decide when intuition can be trusted: a regular environment plus extensive practice with fast, clear feedback.",
  "Academic article",
  ("Conditions for Intuitive Expertise: A Failure to Disagree (American Psychologist 64(6), 2009)", "Daniel Kahneman & Gary Klein", "https://doi.org/10.1037/a0016755"),
  "A rare joint paper by two researchers from opposing camps — itself a model of productive disagreement. Focus on the two conditions and on the claim that subjective confidence is not a reliable sign of accuracy.",
  "See the exercise below.",
  60, "Essential")
R(L, P4, w, T, "The Dunning–Kruger effect, critically",
  "Read a famous finding in the original and judge its popular version.",
  "Academic article",
  ("Unskilled and Unaware of It (Journal of Personality and Social Psychology 77(6), 1999)", "Justin Kruger & David Dunning", "https://doi.org/10.1037/0022-3514.77.6.1121"),
  "Read Study 1 and the general discussion. Then compare: the popular 'Mount Stupid' curve does not appear in the paper, and later work argues part of the pattern is statistical artefact (regression to the mean, better-than-average effect).",
  "Write a three-sentence summary of what the paper actually shows versus what the internet says it shows.",
  45, "Optional", "The original syllabus listed Dunning–Kruger as settled fact; this row deliberately teaches it as a case study in reading research critically.")
R(L, P4, w, T, "Intuition validity audit",
  "Map where your own fast judgements are trustworthy.",
  "Practice", PR("Intuition validity audit"),
  "No reading. Return to your Week 2 notes.",
  "List five fast judgements you make at work (task estimates, code smells, hiring, guessing a bug's location, judging people). For each, rate: how regular is the environment? how quick and clear is the feedback? Decide where to trust your gut, where to use a checklist or formula, and where to seek outside input.",
  40, "Essential")

w = 18; T = "Self-justification and blind spots"
R(L, P4, w, T, "Cognitive dissonance and self-justification",
  "Explain how small self-justifications build into firm convictions — and how to stop the slide.",
  "Book chapters", TAVRIS,
  "Read the Introduction, ch. 1 'Cognitive Dissonance: The Engine of Self-Justification', ch. 2 'Pride and Prejudice… and Other Blind Spots', and the final chapter 'Letting Go and Owning Up'. Remember the 'pyramid of choice': two similar people, one small choice, end up far apart.",
  "Recall a decision you defended for a long time. Where on the pyramid did you start justifying instead of evaluating?",
  110, "Essential")
R(L, P4, w, T, "Noticing your own bias",
  "Use thought experiments to catch bias in your own thinking.",
  "Book chapters", SCOUT,
  "Read Part II, ch. 4 'Signs of a Scout' and ch. 5 'Noticing Bias'. Her thought experiments: double standard test, outsider test, conformity test, selective sceptic test, status quo bias test.",
  "Run all five tests on one current belief or pending decision. Record what each revealed.",
  50, "Essential")
R(L, P4, w, T, "The bias blind spot",
  "Recognise that we see bias in others far more easily than in ourselves.",
  "Academic article",
  ("The Bias Blind Spot: Perceptions of Bias in Self Versus Others (Personality and Social Psychology Bulletin 28(3), 2002)", "Emily Pronin, Daniel Y. Lin & Lee Ross", "https://doi.org/10.1177/0146167202286008"),
  "Read the introduction and Study 1. Implication: use other people and written processes to check your thinking.",
  "Name one person whose honest feedback you will ask for before your next important decision.",
  40, "Optional")

w = 19; T = "Changing your mind, identity — Mastery Check 3"
R(L, P4, w, T, "How to be wrong, and holding identity lightly",
  "Change your mind gracefully and stop beliefs from becoming identities.",
  "Book chapters", SCOUT,
  "Read Part IV (ch. 10 'How to Be Wrong', ch. 11 'Lean In to Confusion', ch. 12 'Escape Your Echo Chamber') and Part V (ch. 13–15 on identity). Skim Part III if short of time.",
  "See Mastery Check 3.",
  100, "Essential")
R(L, P4, w, T, "Keep your identity small",
  "Notice which topics you cannot discuss calmly, and why.",
  "Essay", ("Keep Your Identity Small (2009)", "Paul Graham", "https://paulgraham.com/identity.html"),
  "Very short.",
  "List three labels you identify with (e.g. a programming language, a methodology, a political view). For each, write one belief you would find hard to give up because of it.",
  15, "Essential")
R(L, P4, w, T, "Why reasoning works better in groups",
  "Understand the argumentative theory of reasoning and what it implies about using other people to check your thinking.",
  "Academic article",
  ("Why Do Humans Reason? Arguments for an Argumentative Theory (Behavioral and Brain Sciences 34(2), 2011)", "Hugo Mercier & Dan Sperber", "https://doi.org/10.1017/S0140525X10000968"),
  "Read the abstract, the target article's opening sections, and its conclusion (skip the many peer commentaries). Claim: we are poor at evaluating our own arguments but good at evaluating others' — so code review, red teams and debate are features, not overhead.",
  "Set up one structured disagreement (a red-team review or 'devil's advocate' role) for a real decision.",
  60, "Optional", "Book-length version: 'The Enigma of Reason' (2017).")
R(L, P4, w, T, "Mastery Check 3: belief update challenge",
  "Show that you can examine a belief you care about and update it in proportion to the evidence.",
  "Assessment", PR("Mastery Check 3 – steelman and update"),
  "Choose a belief on a contested question that you hold with ≥70% confidence.",
  "(1) Write the strongest case against it (steelman). (2) Read the best advocate of the other side (a book chapter or long essay, not a tweet). (3) Ideological Turing test: write the opposing view and, if possible, have someone who holds it rate how convincing it is. (4) Record your new confidence and exactly what moved it — even a 70→65% shift counts. Reflection: what did it feel like, and where did you resist?",
  90, "Essential")

# ---------------- PHASE 5 ----------------
w = 20; T = "Calibration and forecasting"
R(L, P5, w, T, "What makes forecasters accurate",
  "Make, score and improve probabilistic forecasts.",
  "Book chapters", SUPER,
  "Read ch. 1 'An Optimistic Skeptic', ch. 3 'Keeping Score', ch. 8 'Perpetual Beta', and the Appendix 'Ten Commandments for Aspiring Superforecasters'. Note: Brier scores, the outside view first, then the inside view, and updating often in small steps.",
  "See the exercise below.",
  100, "Essential", "Commandments summary from Good Judgment: https://goodjudgment.com/philip-tetlocks-10-commandments-of-superforecasting/")
R(L, P5, w, T, "How sure are you?",
  "Check whether your confidence matches your accuracy.",
  "Book chapter", SCOUT,
  "Read ch. 6 'How Sure Are You?' and do its calibration practice.",
  "Compare your result with your Week 1 calibration test.",
  35, "Essential")
R(L, P5, w, T, "Forecasting log",
  "Build feedback on your judgement — the ingredient intuition needs (Week 17).",
  "Practice", ("Forecasting log (optionally on Good Judgment Open)", "Self (you)", "https://www.gjopen.com/"),
  "Use a spreadsheet: question · date · probability · resolution date · outcome.",
  "Make 15 forecasts with probabilities that resolve within 1–8 weeks: about 10 from work ('This feature ships by the 15th': 70%) and 5 public questions. Score them in Week 27 (Brier score and a simple calibration table).",
  45, "Essential")

w = 21; T = "Decision quality vs outcome quality"
R(L, P5, w, T, "Resulting, luck and learning from outcomes",
  "Judge decisions by process and information, not only by outcome.",
  "Book chapters", BETS,
  "Read the Introduction and ch. 1 'Life Is Poker, Not Chess'; skim ch. 2 'Wanna Bet?'; read ch. 3 'Bet to Learn: Fielding the Unfolding Future'. Key ideas: 'resulting' (judging a decision by its result), and asking 'Wanna bet?' to test how sure you really are.",
  "See the exercise below.",
  100, "Essential")
R(L, P5, w, T, "The outside view and the planning fallacy",
  "Start estimates from a reference class before adjusting for specifics.",
  "Book chapters", TFS,
  "Read ch. 23 'The Outside View' and ch. 24 'The Engine of Capitalism'.",
  "Re-estimate one upcoming project using a reference class (how long did similar projects really take?) before using your inside view.",
  40, "Essential")
R(L, P5, w, T, "Decision journal",
  "Record decisions so you can learn from them without hindsight bias.",
  "Practice", PR("Decision journal"),
  "Template: date · decision · context · options considered · choice · expected outcome with probability · what I'll watch · how I feel (tired, rushed, angry?) · review date.",
  "Log every significant decision from now on. Retro-review two past decisions: separate the quality of the decision from luck. Write what you would decide again with the same information.",
  45, "Essential")

w = 22; T = "Decision processes: premortems, checklists, reversibility"
R(L, P5, w, T, "The premortem",
  "Surface hidden risks by imagining the project has already failed.",
  "Article", ("Performing a Project Premortem (Harvard Business Review, Sept 2007)", "Gary Klein", "https://hbr.org/2007/09/performing-a-project-premortem"),
  "Two pages. Note why imagining failure as certain ('it failed — why?') produces more reasons than asking 'what could go wrong?'.",
  "See the exercise below.",
  10, "Essential")
R(L, P5, w, T, "A 12-question decision-quality checklist",
  "Review the decision process behind a recommendation, not just its content.",
  "Article", ("Before You Make That Big Decision… (Harvard Business Review, June 2011)", "Daniel Kahneman, Dan Lovallo & Olivier Sibony", "https://hbr.org/2011/06/the-big-idea-before-you-make-that-big-decision"),
  "Read all of it and copy the 12 questions (self-interest, affect heuristic, groupthink, saliency, confirmation, availability, anchoring, halo, sunk cost, overconfidence, disaster neglect, loss aversion).",
  "See the exercise below.",
  40, "Essential")
R(L, P5, w, T, "One-way and two-way doors",
  "Match how much effort a decision gets to how reversible it is.",
  "Primary source", ("Amazon 2015 Letter to Shareholders (section on Type 1 and Type 2 decisions)", "Jeff Bezos", "https://www.sec.gov/Archives/edgar/data/1018724/000119312516530910/d168744dex991.htm"),
  "Read only the passage on Type 1 (irreversible, 'one-way door') vs Type 2 (reversible) decisions and the warning about using a heavy process for everything.",
  "See the exercise below.",
  15, "Essential", "Published April 2016 as an SEC filing exhibit.")
R(L, P5, w, T, "The WRAP process",
  "Widen options, reality-test assumptions, attain distance, prepare to be wrong.",
  "Book chapters", DECISIVE,
  "Read ch. 1 'The Four Villains of Decision Making'; then read one chapter per WRAP step that fits a decision you face (e.g. 'Avoid a Narrow Frame', 'Consider the Opposite', 'Ooch', 'Set a Tripwire').",
  "Set a tripwire (a pre-agreed point to revisit) on one current commitment.",
  90, "Optional")
R(L, P5, w, T, "Decision process drill",
  "Apply premortems, the checklist and reversibility to real decisions.",
  "Practice", PR("Premortem + checklist + door classification"),
  "No reading.",
  "(1) Run a premortem on a real project (with your team if possible; alone is fine). (2) Apply the 12-question checklist to one pending proposal. (3) Classify five pending decisions as one-way or two-way, and speed up or slow down your process accordingly.",
  60, "Essential")

w = 23; T = "Systems thinking"
R(L, P5, w, T, "Stocks, flows, feedback loops and system traps",
  "Explain behaviour as the result of system structure (feedback, delays) rather than individual events.",
  "Book chapters", MEADOWS,
  "Read the Introduction, ch. 1 'The Basics', ch. 4 'Why Systems Surprise Us' and ch. 5 'System Traps… and Opportunities'. Skim ch. 2's 'systems zoo' for the diagrams. Learn the traps: policy resistance, tragedy of the commons, drift to low performance, escalation, success to the successful, shifting the burden, rule beating, seeking the wrong goal.",
  "See the exercise below.",
  130, "Essential")
R(L, P5, w, T, "Leverage points",
  "Rank interventions from weak (parameters) to powerful (goals, paradigms).",
  "Essay", ("Leverage Points: Places to Intervene in a System (1999)", "Donella Meadows", "https://donellameadows.org/archives/leverage-points-places-to-intervene-in-a-system/"),
  "Read the full essay (also ch. 6 of the book). Notice her honesty about how counter-intuitive the high-leverage points are.",
  "See the exercise below.",
  45, "Essential")
R(L, P5, w, T, "Causal loop diagram",
  "Model a recurring problem as a system and find a higher-leverage intervention.",
  "Practice", PR("Causal loop diagram of a work problem"),
  "No reading.",
  "Draw a causal loop diagram of a recurring problem (e.g. technical debt → slower delivery → schedule pressure → more shortcuts → more debt). Mark reinforcing and balancing loops and delays. Name the system trap it matches, and propose one intervention above the 'parameters' level. Reflection: which event-level explanation had you been using?",
  60, "Essential")

w = 24; T = "Complex failure, root causes and problem solving"
R(L, P5, w, T, "How complex systems fail",
  "Understand why failures in complex systems have many contributing causes, and why hindsight distorts our view.",
  "Essay", ("How Complex Systems Fail (1998)", "Richard I. Cook", "https://how.complexsystems.fail/"),
  "Short — 18 numbered points. Pay attention to the claims that post-accident attribution to a single 'root cause' is fundamentally wrong, and that hindsight bias distorts post-accident assessment. Compare with the Five Whys technique in the original syllabus.",
  "See the exercise below.",
  20, "Essential")
R(L, P5, w, T, "Blameless postmortems",
  "Run reviews that find contributing factors without blame.",
  "Book chapter (free online)", ("Site Reliability Engineering, ch. 15 'Postmortem Culture: Learning from Failure'", "Google (Betsy Beyer et al., eds.)", "https://sre.google/sre-book/postmortem-culture/"),
  "Read the chapter. Link it to Weeks 18 and 21: blame produces self-justification and hides information.",
  "See the exercise below.",
  30, "Essential")
R(L, P5, w, T, "Heuristics for solving problems",
  "Use Pólya's four phases (understand, plan, carry out, look back) and his heuristic questions.",
  "Book chapters", POLYA,
  "Read Part I ('In the Classroom') and the one-page 'How to Solve It' summary list. The examples are mathematical, but the questions carry over: 'What is the unknown?', 'Do you know a related problem?', 'Can you solve a simpler or partial version?', 'Can you work backwards?', and 'look back' — the metacognitive step.",
  "See the exercise below.",
  60, "Recommended")
R(L, P5, w, T, "Recording decisions in engineering",
  "Record context and trade-offs so future readers (including you) can evaluate decisions fairly.",
  "Essay", ("Documenting Architecture Decisions (2011)", "Michael Nygard", "https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions"),
  "Short. An Architecture Decision Record is a decision journal for teams.",
  "Write one ADR for a recent technical decision.",
  15, "Optional")
R(L, P5, w, T, "Postmortem and problem-solving drill",
  "Analyse a real failure and solve a real problem with explicit method.",
  "Practice", PR("Blameless postmortem + Pólya run"),
  "No reading.",
  "(1) Write a blameless postmortem of a real failure (a work incident, or a personal one such as a missed deadline): timeline, contributing factors (not one root cause), why each action made sense at the time, actions to take. (2) Work an open problem through Pólya's four phases and note which heuristic question unlocked it.",
  60, "Essential")

# ---------------- PHASE 6 ----------------
L = "Mastery"
w = 25; T = "Deliberate practice and transfer"
R(L, P6, w, T, "Interleaving, desirable difficulty and growing ability",
  "Design practice that builds lasting, transferable skill.",
  "Book chapters", MIS,
  "Read ch. 3 'Mix Up Your Practice', ch. 4 'Embrace Difficulties', ch. 7 'Increase Your Abilities', ch. 8 'Make It Stick'. Ch. 6 on learning styles is optional (its message: the 'learning styles' matching idea lacks evidence).",
  "See the exercise below.",
  120, "Essential")
R(L, P6, w, T, "Desirable difficulties",
  "Tell difficulties that help learning from those that only slow it down.",
  "Book chapter (free PDF)", ("Making Things Hard on Yourself, But in a Good Way: Creating Desirable Difficulties to Enhance Learning (2011)", "Elizabeth L. Bjork & Robert A. Bjork", "https://bjorklab.psych.ucla.edu/wp-content/uploads/sites/13/2016/04/EBjork_RBjork_2011.pdf"),
  "Short (about 9 pages). Note the difference between performance during practice and long-term learning.",
  "See the exercise below.",
  30, "Recommended")
R(L, P6, w, T, "Becoming a self-directed learner",
  "Use the cycle: assess the task, evaluate your strengths and weaknesses, plan, apply strategies and monitor, reflect and adjust.",
  "Book chapter", AMBROSE,
  "Read ch. 7 'How Do Students Become Self-Directed Learners?'. Written for teachers; read it as a description of the metacognitive cycle you are now running on yourself.",
  "Compare the chapter's cycle with your Week 4 checklist and revise the checklist.",
  50, "Optional", "For the research behind deliberate practice: Ericsson, Krampe & Tesch-Römer (1993), Psychological Review 100(3): https://doi.org/10.1037/0033-295X.100.3.363")
R(L, P6, w, T, "Your thinking practice plan",
  "Turn the course into a sustainable, domain-specific practice routine.",
  "Practice", PR("Personal practice plan"),
  "Revisit Willingham (Week 1): critical thinking grows inside domains.",
  "For your main domain, choose three sub-skills (e.g. estimating, reconstructing arguments in design reviews, forming hypotheses when debugging). For each: a feedback source, a weekly 20–30 minute drill, and a way to tell you are improving.",
  45, "Essential")

w = 26; T = "Capstone project"
R(L, P6, w, T, "Capstone: a real decision, fully reasoned",
  "Integrate argument analysis, evidence evaluation, causal and systems reasoning, decision methods and metacognitive reflection on one real problem.",
  "Capstone", PR("Capstone decision memo"),
  "Choose a real, open problem from software engineering, business or personal finance — ideally one where you are personally involved.",
  "Write a 4–6 page decision memo: (1) framing — what is the real question?; (2) map of stakeholders' arguments (steelmanned); (3) evidence dossier with quality ratings; (4) causal model or system diagram; (5) options with probabilities and rough expected values; (6) premortem and the 12-question checklist; (7) decision, confidence, and tripwires; (8) metacognitive appendix — where your thinking went wrong during the project, which biases you caught, what you would do differently.",
  300, "Essential", "Spread over the week in 4–5 sessions. A real decision beats an invented case study.")
R(L, P6, w, T, "Peer critique",
  "Use other people to find the errors you cannot see yourself.",
  "Assessment", PR("External critique of the capstone"),
  "Ask a knowledgeable colleague to critique the memo. If no one is available, ask an AI assistant to act as a hostile reviewer — and judge its points critically too.",
  "Before receiving feedback, predict the three weakest points. Compare your prediction with the critique: this measures your metacognitive accuracy.",
  45, "Essential")

w = 27; T = "Re-baseline, review and your thinking operating system"
R(L, P6, w, T, "Re-measure",
  "Measure how your thinking has changed rather than assuming it has.",
  "Assessment", PR("Re-baseline"),
  "No new reading.",
  "(1) Retake the Metacognitive Awareness Inventory. (2) Without rereading it, redo the Week 1 thinking sample on the same issue; then open the original and compare. (3) Score your forecasting log: Brier score plus a table of stated confidence vs actual hit rate. Write one page on what changed and what did not.",
  90, "Essential")
R(L, P6, w, T, "Cumulative review: rules you actually use",
  "Turn the course into a short set of personal principles grounded in your own experience.",
  "Review", PR("Ten working rules"),
  "No new reading.",
  "From memory, write your '10 rules I actually use', each with a real example from your journal. Drop any rule with no example. Compare with the original syllabus's five questions — what would you now add or change?",
  45, "Essential")
R(L, P6, w, T, "Thinking operating system",
  "Keep the habits going after the course ends.",
  "Practice", PR("Ongoing routine"),
  "No reading.",
  "Set recurring calendar entries: weekly (20 min) — journal, decision log, open forecasts; monthly (45 min) — review resolved decisions and forecasts, update your rules; quarterly — one book from the further-reading list, read with the retrieval method; yearly — a new capstone and an MAI retake.",
  30, "Essential")
R(L, P6, w, T, "Further reading after the course",
  "Go deeper where your capstone showed gaps.",
  "Reading list", ("Further reading (pick by need)", "Various", ""),
  "Noise (Kahneman, Sibony & Sunstein, 2021) — variability in judgement; The Enigma of Reason (Mercier & Sperber, 2017); The Knowledge Illusion (Sloman & Fernbach, 2017); Risk Savvy (Gigerenzer, 2014) — risk literacy and simple heuristics; Rationality (Pinker, 2021) — wide-ranging synthesis; The Rationality Quotient (Stanovich, West & Toplak, 2016) — advanced; Superforecasting, the remaining chapters; Thinking in Systems ch. 6–7.",
  "Choose by the weakest area in your Week 27 re-measure, not by what is popular.",
  0, "Optional")

with open(OUT, "w", newline="", encoding="utf-8-sig") as f:
    wr = csv.writer(f, quoting=csv.QUOTE_MINIMAL)
    wr.writerow(COLS)
    wr.writerows(rows)

# summary
from collections import defaultdict
ess = defaultdict(int); allm = defaultdict(int)
for r in rows:
    allm[r[2]] += r[12]
    if r[13] == "Essential": ess[r[2]] += r[12]
print("rows", len(rows))
for wk in sorted(allm):
    print(wk, "essential", ess[wk], "all", allm[wk])
print("total essential h", round(sum(ess.values())/60, 1), "total all h", round(sum(allm.values())/60, 1))
