"""Build cybersecurity-plan.csv from src/*.txt (run: python -I build.py)."""
import csv, glob, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
PHASES = {
    1: ("Phase 1 - Fundamentals", "Security principles, networking, HTTP/TLS, DNS, operating systems, authentication, encryption and vulnerability vocabulary needed before studying attacks."),
    2: ("Phase 2 - Intermediate", "Common network, web, API, database, identity and malware attacks, and the misconfigurations behind them."),
    3: ("Phase 3 - Advanced", "Supply chain, cloud and container attacks, exploitation concepts, cryptographic weaknesses, threat modelling and attack chain analysis."),
    4: ("Phase 4 - Expert", "APTs, zero-day research, multi-stage attacks, detection engineering, red/blue teaming, security architecture, incident response and threat intelligence."),
}
SECTIONS = [  # (key, heading)
    ("def", "1. Definition"), ("why", "2. Why It Exists"), ("how", "3. How It Works"),
    ("cls", "4. Attack Classification"), ("int", "5. Technical Internals"),
    ("PREV", "6. Prerequisites"), ("ex", "7. Real-World Example"), ("imp", "8. Impact"),
    ("det", "9. Detection"), ("prev", "10. Prevention and Mitigation"),
    ("code", "11. Defensive Implementation"), ("lab", "12. Testing and Lab Exercise"),
    ("rel", "13. Related Concepts"), ("mis", "14. Common Misconceptions"),
    ("key", "15. Key Takeaways"), ("q", "16. Knowledge Assessment"), ("ref", "References"),
]

def parse():
    subs, module = [], None
    for f in sorted(glob.glob(os.path.join(HERE, "src", "*.txt"))):
        cur = None
        for raw in open(f, encoding="utf-8").read().split("\n"):
            line = raw.rstrip()
            if line.startswith("#MODULE "):
                module = line[8:].strip(); continue
            if line.startswith("@ "):
                p = [x.strip() for x in line[2:].split("|")]
                cur = dict(id=p[0], parent=p[1], level=int(p[2]), name=p[3], pri=p[4],
                           mins=int(p[5]) + 30, pre=[] if p[6] == "-" else [x.strip() for x in p[6].split(",")],
                           module=module, f={}, file=os.path.basename(f))
                subs.append(cur); key = None; continue
            if cur is None or not line.strip():
                continue
            m = re.match(r"^(desc|def|why|how|cls|int|ex|imp|det|prev|code|lab|rel|mis|key|q|ref|deep|jcode|steps|scen):\s?(.*)$", line)
            if m:
                key = m.group(1)
                cur["f"][key] = (cur["f"].get(key, "") + "\n" if key in cur["f"] else "") + m.group(2)
            elif key:
                cur["f"][key] += "\n" + line
    byid = {x["id"]: x for x in subs}
    for f in sorted(glob.glob(os.path.join(HERE, "src", "add", "*.txt"))):
        cur = None; key = None
        for raw in open(f, encoding="utf-8").read().split("\n"):
            line = raw.rstrip()
            if line.startswith("@+ "):
                cur = byid[line[3:].strip()]; key = None; continue
            if cur is None or not line.strip(): continue
            m = re.match(r"^(deep|jcode|steps|scen):\s?(.*)$", line)
            if m:
                key = m.group(1)
                cur["f"][key] = (cur["f"][key] + "\n" if key in cur["f"] else "") + m.group(2)
            elif key:
                cur["f"][key] += "\n" + line
    return subs

def validate(subs):
    ids = [s["id"] for s in subs]; byid = {s["id"]: s for s in subs}; errs = []
    if len(set(ids)) != len(ids): errs.append("duplicate ids")
    names = [s["name"].lower() for s in subs]
    if len(set(names)) != len(names): errs.append("duplicate subject names")
    need = ["desc"] + [k for k, _ in SECTIONS if k not in ("PREV", "ref")] + ["ref"]
    for s in subs:
        if s["parent"] != "-" and s["parent"] not in byid: errs.append(f"{s['id']} bad parent {s['parent']}")
        for p in s["pre"]:
            if p not in byid: errs.append(f"{s['id']} bad prereq {p}")
            elif byid[p]["level"] > s["level"]: errs.append(f"{s['id']} prereq {p} is higher level")
        for k in need:
            if not s["f"].get(k, "").strip(): errs.append(f"{s['id']} missing {k}")
        n = len([l for l in s["f"].get("q", "").split("\n") if "||" in l])
        if n != 5: errs.append(f"{s['id']} has {n} questions")
        for k in ("deep", "jcode", "steps"):
            if not s["f"].get(k, "").strip(): errs.append(f"{s['id']} missing addendum {k}")
        ns = len([l for l in s["f"].get("scen", "").split("\n") if "||" in l])
        if ns != 5: errs.append(f"{s['id']} has {ns} scenario questions")
    # cycle check
    state = {}
    def dfs(i):
        if state.get(i) == 1: errs.append(f"cycle at {i}"); return
        if state.get(i) == 2: return
        state[i] = 1
        for p in byid[i]["pre"]:
            if p in byid: dfs(p)
        state[i] = 2
    for i in ids: dfs(i)
    return errs

def note(s, byid):
    f = s["f"]; out = [f"# {s['name']}", "",
        f"**ID:** {s['id']} | **Priority:** {s['pri']} | **Estimated time:** {s['mins']} min | **Level:** {s['level']}", ""]
    status = ("Review status: link existence checked 2026-12-06 (some government sites block automated checks, "
              "so a 403 is not proof the page is missing). Claims were not independently verified against the "
              "sources unless stated; check dates and figures before citing.")
    for key, head in SECTIONS:
        if key == "int":
            body = f["int"] + "\n\n" + f["deep"]
        elif key == "code":
            body = f["code"] + "\n\nWorked example:\n" + f["jcode"]
        elif key == "lab":
            body = f["lab"] + "\n\nStep by step:\n" + f["steps"]
        elif key == "ref":
            body = f["ref"] + "\n\n" + status
        elif key == "PREV":
            body = "\n".join(f"- {p} {byid[p]['name']}" for p in s["pre"]) or "None: this is an entry point."
        elif key == "q":
            qs = [l.split("||") for l in f["q"].split("\n") if "||" in l]
            sc = [l.split("||") for l in f["scen"].split("\n") if "||" in l]
            body = "Conceptual questions\n\n" + "\n\n".join(f"**Q{i+1}.** {a.strip()}\n**A{i+1}.** {b.strip()}" for i, (a, b) in enumerate(qs))
            body += "\n\nScenario questions\n\n" + "\n\n".join(f"**Q{i+6}.** {a.strip()}\n**A{i+6}.** {b.strip()}" for i, (a, b) in enumerate(sc))
        else:
            body = f[key]
        out += [f"## {head}", "", body, ""]
    return "\n".join(out).strip()

def main():
    subs = parse(); errs = validate(subs)
    if errs:
        print("\n".join(errs)); sys.exit(1)
    byid = {s["id"]: s for s in subs}
    rows = []
    for ph in sorted(PHASES):
        ps = [s for s in subs if s["level"] == ph]
        if not ps: continue
        mods = []
        for s in ps:
            if s["module"] not in mods: mods.append(s["module"])
        rows.append([1, "MODULE", PHASES[ph][0],
                     PHASES[ph][1], "", "",
                     f"{len(ps)} subjects in {len(mods)} modules, about {sum(s['mins'] for s in ps)/60:.1f} hours of study.\n\n" + PHASES[ph][1]])
        for mi, m in enumerate(mods, 1):
            ms = [s for s in ps if s["module"] == m]
            rows.append([2, "MODULE", f"{ph}.{mi} {m}",
                         f"{len(ms)} subjects, about {sum(s['mins'] for s in ms)} minutes", "", "",
                         "Subjects: " + "; ".join(s["name"] for s in ms)])
            for s in ms:
                rows.append([3, "TOPIC", s["name"], s["f"]["desc"].strip(), s["pri"], "FALSE", note(s, byid)])
    out = os.path.join(os.path.dirname(HERE), "cybersecurity-plan.csv")
    with open(out, "w", encoding="utf-8-sig", newline="") as fh:
        w = csv.writer(fh, lineterminator="\n")
        w.writerow(["level", "type", "name", "description", "priority", "completed", "content"])
        w.writerows(rows)
    # round-trip check
    back = list(csv.DictReader(open(out, encoding="utf-8-sig", newline="")))
    assert len(back) == len(rows)
    mx = max(len(r["content"]) for r in back)
    print(f"OK: {len(subs)} subjects, {len(rows)} rows, {sum(s['mins'] for s in subs)/60:.1f} h, max content {mx} chars -> {out}")
    from collections import Counter
    print(Counter(s["level"] for s in subs), Counter(s["pri"] for s in subs))

main()
