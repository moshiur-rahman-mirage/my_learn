"""One-off: build guide-critical-thinking/*.md skeletons from critical-thinking-plan.csv.

Week modules get a generated overview; each plan row becomes a TOPIC with a source header and a
<!-- WRITE --> placeholder that the note writers replace. Refuses to overwrite existing files.
Run from Plans/:  python -X utf8 make_critical_thinking_guide_skeleton.py
"""
import csv, pathlib, sys

HERE = pathlib.Path(__file__).parent
SRC = HERE / "critical-thinking-plan.csv"
OUT = HERE / "guide-critical-thinking"
PRIO = {"Essential": "MUST", "Recommended": "SHOULD", "Optional": "NICE"}
PRACTICE_TYPES = {"Practice", "Assessment", "Review", "Capstone"}

PHASES = {
    "Phase 1": ("01-foundations.md", "Phase 1 — Foundations: How Minds Work (and Fail)",
                "Two modes of thinking, motivated reasoning, metacognition, and learning that sticks",
                "See your own mind as a fallible instrument and set up the tools (journal, cards, checklists) you will use all course."),
    "Phase 2": ("02-arguments.md", "Phase 2 — Arguments, Charity and Clear Language",
                "Reconstructing, mapping and fairly criticising arguments, logic, fallacies and clear writing",
                "Take arguments apart and rebuild them fairly, including your own, then write so your claims can be checked."),
    "Phase 3": ("03-evidence.md", "Phase 3 — Evidence, Numbers and Causes",
                "Source checking, numbers and selection effects, causation, Bayesian updating and fragile science",
                "Move from judging arguments to judging the evidence and numbers underneath them."),
    "Phase 4": ("04-biases.md", "Phase 4 — Biases, Self-Deception and Intellectual Humility",
                "Heuristics, overconfidence, valid intuition, self-justification, blind spots and changing your mind",
                "Move from spotting bias in others to correcting it in yourself through process rather than willpower."),
    "Phase 5": ("05-decisions-systems.md", "Phase 5 — Decisions, Uncertainty and Systems",
                "Calibration, forecasting, decision quality, premortems, systems thinking and complex failure",
                "Make better decisions under uncertainty, learn from outcomes without hindsight bias, and see systems instead of events."),
    "Phase 6": ("06-mastery.md", "Phase 6 — Integration, Transfer and Mastery",
                "Deliberate practice, transfer, the capstone decision memo, re-measurement and lasting habits",
                "Pull everything together on a real decision, measure how your thinking changed, and keep the habits going."),
}

rows = list(csv.DictReader(SRC.open(encoding="utf-8-sig")))
if OUT.exists() and any(OUT.glob("*.md")):
    sys.exit(f"{OUT} already has .md files; not overwriting")
OUT.mkdir(exist_ok=True)

def clean(s):
    return s.replace("|", "/").strip()

def topic_name(r):
    sub = clean(r["Subtopic"])
    return f"Practice — {sub}" if r["Reading_Type"] in PRACTICE_TYPES else sub

files = {}
for key, (fname, title, desc, goal) in PHASES.items():
    files[key] = [f"@@ 1 | MODULE | {title} | {desc} |",
                  f"# {title}", "", f"**Goal of this phase:** {goal}", "", "<!-- WRITE: phase intro -->", ""]

weeks = {}
for r in rows:
    weeks.setdefault((r["Phase"].split(" –")[0], int(r["Week"])), []).append(r)

for (pkey, wk), items in sorted(weeks.items(), key=lambda x: x[0][1]):
    lines = files[pkey]
    topic = clean(items[0]["Topic"])
    ess = sum(int(i["Estimated_Time_Minutes"]) for i in items if i["Priority"] == "Essential")
    allm = sum(int(i["Estimated_Time_Minutes"]) for i in items)
    lines += [f"@@ 2 | MODULE | Week {wk} — {topic} | {clean(items[0]['Learning_Objective'])[:160]} | MUST",
              f"# Week {wk} — {topic}", "",
              f"**Time this week:** about {ess} min essential ({allm} min with every optional item). **Level:** {items[0]['Level']}.", "",
              "| # | Item | Type | Time | Priority |", "|---|---|---|---|---|"]
    for n, i in enumerate(items, 1):
        lines.append(f"| {n} | {topic_name(i)} | {i['Reading_Type']} | {i['Estimated_Time_Minutes']} min | {i['Priority']} |")
    lines += ["", "<!-- WRITE: week overview -->", ""]
    for i in items:
        prio = PRIO[i["Priority"]]
        lines.append(f"@@ 3 | TOPIC | {topic_name(i)} | {clean(i['Learning_Objective'])} | {prio}")
        lines.append(f"# {topic_name(i)}")
        lines.append("")
        res = f"*{i['Resource_Title']}*"
        if i["Resource_Link"]:
            res = f"[{i['Resource_Title']}]({i['Resource_Link']})"
        if i["Reading_Type"] not in PRACTICE_TYPES:
            lines.append(f"> **Source:** {res} — {i['Author']} · {i['Reading_Type']} · ~{i['Estimated_Time_Minutes']} min · {i['Priority']}")
            lines.append(f"> **What to read:** {i['Reading_Guide']}")
        else:
            lines.append(f"> **Exercise** · ~{i['Estimated_Time_Minutes']} min · {i['Priority']}")
            if i["Author"] != "Self (you)" or i["Resource_Link"]:
                lines.append(f"> **Uses:** {res} — {i['Author']}")
            if i["Reading_Guide"] and i["Reading_Guide"] != "No reading.":
                lines.append(f"> **Setup:** {i['Reading_Guide']}")
        if i["Notes"]:
            lines.append(f"> **Note:** {i['Notes']}")
        lines += ["", f"<!-- PLAN EXERCISE: {i['Practical_Exercise']} -->", "<!-- WRITE -->", ""]

for key, (fname, *_rest) in PHASES.items():
    (OUT / fname).write_text("\n".join(files[key]).rstrip() + "\n", encoding="utf-8")

(OUT / "_sections.txt").write_text(
    "## 1. Why It Matters\n## 2. Big Picture\n## 3. Key Ideas\n## 4. Apply It\n## 5. Read It Critically\n## 6. Recall\n",
    encoding="utf-8")
print("wrote", len(PHASES), "files,", len(rows), "topics")
