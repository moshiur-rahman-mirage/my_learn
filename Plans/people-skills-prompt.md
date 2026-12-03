# Plan prompt: People Skills: Small Talk, Influence & Leadership

Follow `Plans/agent-brief-plans.md` for the file format, the six headings and the build check. This file adds the plan-specific requirements.

**Learner:** a software engineer in Bangladesh (also studying engineering management, MBA and IELTS). Comfortable with technical work; wants to become confident and natural in conversation and grow into a respected leader. Loves analogies.

**Goal:** change real behaviour, not just knowledge. After 12 weeks the learner can start and sustain conversations with strangers and colleagues, network at events without awkwardness, speak up in meetings, give and receive feedback, and lead a small team with trust.

**Structure:** Phase (level 1) → Section (level 2) → Topic (level 3), 10–13 phases, 60–70 topics, MUST/SHOULD/NICE. Folder: `Plans/guide-people-skills/` (`_sections.txt` is already there). Phase order, from the foundations upward:
1. Self-awareness and mindset (social anxiety, fixed vs growth mindset, habit formation); include a 1–5 self-assessment of every skill
2. Behaviour-change science (habit loops, tiny habits, implementation intentions, deliberate practice)
3. Listening (active listening, curiosity, follow-up questions)
4. Small talk (openers, keeping the thread going, the FORD topics, graceful exits, remembering names)
5. Body language, voice and presence
6. Storytelling and being interesting
7. Networking and relationship building
8. Assertiveness and difficult conversations (saying no, conflict, nonviolent communication)
9. Influence and persuasion, ethically
10. Leadership foundations (trust, psychological safety, leadership styles)
11. Leading people (1:1s, feedback models such as SBI, coaching, delegation, motivation, running meetings)
12. Leading through change and difficulty
13. Capstone: a 30-day challenge, the final self-assessment repeated, and a phrase bank (openers, transitions, polite ways to say no, feedback sentence starters) as Q/A cards

**Topic content (the six headings stay exactly as in the brief):**
1. In Simple Words: an everyday analogy.
2. How It Works: the psychology or research behind it. Name the source idea (Carnegie, Cialdini, Edmondson, Fogg, Rosenberg and so on). Never invent statistics, studies or quotes.
3. Worked Example: a realistic scripted dialogue as **Weak version** vs **Strong version**, with notes on what changed. Use settings that fit Bangladesh (office tea break, client call, wedding, tech meetup, standup) as well as global ones.
4. Pitfalls: include overdoing the technique and sounding fake or manipulative.
5. Try It: framed as a **Field Mission**, a real-world task for this week with a measurable target (e.g. "ask 3 follow-up questions in 2 conversations") and 2–3 reflection/journal questions. The answer block can hold tips instead of answers.
6. Recall: Q:/A: cards with key phrases and principles.

**Also include:**
- Introvert-friendly variations where a technique drains energy.
- Notes where norms differ between cultures, e.g. eye contact, directness and hierarchy in South Asian workplaces vs Western ones.
- Honesty about weak evidence: say so for power posing, the "7% words / Mehrabian" myth, and similar claims.

**Running example:** a fictional engineer, **Tanvir**, who grows from quiet developer to team lead across the plan.

**Build check:** `python -X utf8 build_plan_csv.py guide-people-skills _check-people.csv`, clean, then delete the scratch CSV.
