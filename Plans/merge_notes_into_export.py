"""Fill the note column of an app export CSV from a guide folder, keeping ids (for Sync).

The guide rows must match the export rows one to one: same order, same level, type and name.
Run:  python -X utf8 merge_notes_into_export.py guide-bi-analyst bi-analyst-learning-plan.csv [out.csv]
(default out: <export>-with-notes.csv). Existing notes are only overwritten when they are empty.
"""
import csv
import pathlib
import re
import sys

HERE = pathlib.Path(__file__).parent
guide, export = HERE / sys.argv[1], HERE / sys.argv[2]
out = HERE / (sys.argv[3] if len(sys.argv) > 3 else export.stem + "-with-notes.csv")
MARKER = re.compile(r"^@@\s*(\d)\s*\|\s*(MODULE|TOPIC)\s*\|(.*)$")

grows = []
for path in sorted(guide.glob("*.md")):
    cur = None
    for line in path.read_text(encoding="utf-8").splitlines():
        m = MARKER.match(line)
        if m:
            cur = {"level": m.group(1), "type": m.group(2),
                   "name": m.group(3).split("|")[0].strip(), "body": []}
            grows.append(cur)
        elif cur is not None:
            cur["body"].append(line)

with export.open(encoding="utf-8-sig", newline="") as f:
    reader = csv.DictReader(f)
    fields, erows = reader.fieldnames, list(reader)

problems = []
if len(grows) != len(erows):
    problems.append(f"row count differs: guide {len(grows)} vs export {len(erows)}")
for i, (g, e) in enumerate(zip(grows, erows)):
    if (g["level"], g["type"], g["name"]) != (e["level"], e["type"], e["name"]):
        problems.append(f"row {i + 2}: guide {g['level']}/{g['type']}/{g['name']!r} "
                        f"vs export {e['level']}/{e['type']}/{e['name']!r}")
if problems:
    print("\n".join(problems[:30]))
    sys.exit(1)

filled = 0
for g, e in zip(grows, erows):
    body = "\n".join(g["body"]).strip()
    if body and not e["note"].strip().replace("Q:t\nA:A", ""):
        e["note"], e["note_format"] = body, "MARKDOWN"
        filled += 1

with out.open("w", encoding="utf-8-sig", newline="") as f:
    w = csv.DictWriter(f, fieldnames=fields)
    w.writeheader()
    w.writerows(erows)
print(f"{filled} notes filled -> {out.name}")
