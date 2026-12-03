@@ 1 | MODULE | Phase 11 — Capstone: Build DocPilot | Requirements and architecture, build milestones, and the evaluation and launch plan | MUST
# Phase 11: Capstone: Build DocPilot

This phase turns the whole plan into one project you build end to end: **DocPilot**, Northwind Logistics' internal support assistant that answers employee questions from company docs with citations, respects document permissions, checks ticket status, and opens tickets with user approval.

The three topics follow a real project's lifecycle. **Requirements and architecture** turns a vague request into measurable goals, a component diagram and the key design decisions (each pointing back to the phase that taught it). **Build milestones** sequences the work so you have a working, evaluated system early and improve it in measured steps. **Evaluation, launch and operations** defines the go/no-go gate, the rollout plan and the runbook for running DocPilot after launch.

Treat each milestone as a weekend or a sprint. By the end you'll have a portfolio project that demonstrates the full AI-engineering skill set on top of the backend skills you already have: Java/Spring or Python services, Postgres, observability and CI.

@@ 2 | MODULE | DocPilot project | From requirements to a launched, monitored assistant | MUST
# DocPilot project

Each topic here is a working document for the project, not just a lesson: copy the requirement table, the milestone plan and the launch checklist into your own repo and fill them in as you build. The worked examples are small, runnable pieces (an SLO budget check, an end-to-end pipeline skeleton, a launch gate) that you'll grow into the real system. Where a design decision was explained earlier, the topic names that earlier topic in italics so you can revisit it.

@@ 3 | TOPIC | Capstone requirements and architecture | Goals, non-functional targets, components and key design decisions for DocPilot | MUST
# Capstone requirements and architecture

## 1. In Simple Words
**Analogy: an architect's brief before building a house.** Before anyone pours concrete, the architect writes down who lives there, how many rooms, the budget, the local rules, and draws the floor plan. Changing a wall on paper costs nothing; changing it after construction is expensive.

| House brief | DocPilot design |
|---|---|
| Who lives there | Users and their top tasks |
| Rooms and features | Functional requirements |
| Budget, energy rating, building codes | Cost, latency, security and privacy targets |
| Floor plan | Component architecture |
| Choice of materials | Key design decisions (models, vector store, frameworks) |

Write down measurable goals and constraints first, then design the components to meet them. Every later decision is checked against this brief.

## 2. How It Works
**Users and tasks:** 1,200 Northwind employees across London, Rotterdam and Dhaka; about 3,000 questions per working day; top tasks are IT how-to, HR policy, expenses, ticket status.

**Functional requirements:**
1. Answer questions from Confluence, Google Drive and the Git-hosted IT handbook, with citations and links.
2. Say "I couldn't find this" when docs don't cover a question, and offer to open a ticket.
3. Respect document permissions per user.
4. Multi-turn conversations with follow-up questions.
5. Tools: ticket status (read), incident lookup (read), create ticket (write, with confirmation).
6. Web UI and Slack bot, both streaming.

**Non-functional targets (SLOs):**

| Target | Value |
|---|---|
| Time to first token p95 | ≤ 2.5 s |
| Full answer p95 | ≤ 8 s |
| Answer correctness (held-out eval) | ≥ 85% |
| Faithfulness | ≥ 95% |
| Abstention accuracy | ≥ 90% |
| Permission leaks in tests | 0 |
| Model + embedding cost | ≤ $2,000/month (internal budget) |
| Doc freshness | Edited docs searchable within 1 hour |

**Architecture:**

```text
 Web UI / Slack ──► API gateway (Spring Boot: auth via SSO, rate limits, SSE streaming)
                        │
                        ▼
                 DocPilot service (Python/FastAPI)
   ┌──────────────┬──────────────┬───────────────┬───────────────┐
   │ Query rewrite │ Hybrid       │ Rerank        │ Generate +     │
   │ (small model) │ retrieval    │ (cross-enc.)  │ validate       │
   └──────────────┴──────┬───────┴───────────────┴──────┬────────┘
                         ▼                               ▼
           Postgres + pgvector + full-text        Tools (tickets, incidents)
                         ▲                         via policy gate / MCP
                         │
   Ingestion workers (scheduled + webhooks): load → clean → chunk → embed → upsert, ACL sync
   Cross-cutting: OpenTelemetry traces, cost metrics, eval runner in CI, Redis answer cache
```

**Key decisions (and where they were taught):**

| Decision | Choice | See |
|---|---|---|
| Knowledge approach | RAG, no fine-tuning | *The decision framework: prompt, RAG or fine-tune* |
| Vector store | pgvector in existing Postgres | *Choosing a vector database* |
| Retrieval | Hybrid BM25 + dense with RRF, then rerank | *Hybrid search*, *Reranking with cross-encoders* |
| Permissions | ACL filter inside the SQL query | *Metadata filtering and multi-tenancy* |
| Models | Small model for rewrite/routing, mid-tier for answers, evaluated per step | *Token accounting, cost and model selection* |
| Tools | Read tools automatic; create-ticket gated by confirmation | *Guardrails, permissions and human-in-the-loop* |
| Gateway | Spring Boot, reusing existing SSO and rate limiting | *Calling LLMs from Java and Spring Boot* |

## 3. Worked Example
Check that the latency and cost targets are plausible before building, using a per-step budget and the cost formula from Phase 4. Prices are illustrative placeholders.

```python
steps_ms = {"auth+gateway": 40, "rewrite (small model)": 350, "hybrid retrieval": 80,
            "rerank 30 candidates": 150, "model TTFT": 1_200}
ttft_budget = sum(steps_ms.values())
output_tokens, tokens_per_sec = 250, 60
full_answer = ttft_budget + output_tokens / tokens_per_sec * 1000

questions_per_month = 3_000 * 22
cost_per_q = (450 * 1 + 25 * 5) / 1e6 + (3_800 * 3 + 250 * 15) / 1e6  # small rewrite + mid answer
monthly = questions_per_month * cost_per_q

print(f"estimated TTFT: {ttft_budget} ms (target 2500)")
print(f"estimated full answer: {full_answer:.0f} ms (target 8000)")
print(f"estimated model cost: ${monthly:,.0f}/month (budget 2000)")
```

Output:
```text
estimated TTFT: 1820 ms (target 2500)
estimated full answer: 5987 ms (target 8000)
estimated model cost: $1,038/month (budget 2000)
```

Both latency targets have headroom, and estimated model cost is about half the budget, leaving room for judge-based evals, re-embedding and growth. If the rewrite step pushed TTFT over budget, the fallback design is to skip rewriting on first-turn questions.

## 4. Pitfalls
- **Vague goals** ("make it helpful"). Every requirement needs a number or a test.
- **Designing without a permission model.** Decide ACL handling before ingestion, not after a leak.
- **Choosing tools by popularity.** Map each decision to a requirement and record it in an ADR.
- **Ignoring the existing platform.** Reuse SSO, Postgres, observability and CI you already run.
- **No cost estimate.** Estimate before building; it shapes model and context choices.

## 5. Try It
1. Write two more non-functional requirements DocPilot should have.
2. Recompute the monthly cost if the answer step sends 6,000 input tokens instead of 3,800.

<details><summary>Answer</summary>

1. Examples: availability of 99.5% during office hours across time zones; conversation logs retained no longer than 90 days with PII redacted; graceful degradation to search-only results if the model API is unavailable.
2. Answer step = (6,000 × 3 + 250 × 15) / 1e6 = $0.02175; plus rewrite $0.000575 = $0.022325 per question; × 66,000 ≈ $1,473 per month.
</details>

## 6. Recall
Q: What should come before DocPilot's architecture diagram?
A: Users, tasks, functional requirements and measurable non-functional targets such as latency, quality, cost and security.

Q: Why does DocPilot use RAG rather than fine-tuning?
A: Docs change often, answers need citations, and permissions must be enforced per user.

Q: Where is document access control enforced in DocPilot?
A: In the retrieval SQL query via an ACL filter, using groups from the authenticated session.

Q: Why estimate latency and cost before building?
A: To confirm the design can meet targets and to shape choices such as models, context size and extra steps.

@@ 3 | TOPIC | Capstone build milestones | Sequencing DocPilot from a walking skeleton to a hardened assistant | MUST
# Capstone build milestones

## 1. In Simple Words
**Analogy: building a road, lane by lane.** You don't build a six-lane motorway in one go before letting any traffic through. You open one lane end to end, watch the traffic, then add lanes, signs and lights where jams actually happen.

| Road building | DocPilot build |
|---|---|
| One lane open end to end | Walking skeleton: question in, cited answer out |
| Traffic counters | Eval set and traces from day one |
| Adding lanes where jams happen | Improving the weakest measured stage |
| Signs and lights | Guardrails, caching, monitoring |

Build a thin end-to-end version first, measure it, then improve one stage at a time, with evals proving each step helped.

## 2. How It Works
**Milestones:**

| # | Milestone | Deliverable | Exit criterion |
|---|---|---|---|
| M0 | Eval set first | 80 labelled cases (questions, expected chunks, must-include facts, abstain cases) | Reviewed by an IT and an HR doc owner |
| M1 | Walking skeleton | Ingest one space (IT handbook), fixed-size chunks, dense retrieval, grounded prompt, CLI | End-to-end answer with citations; baseline scores recorded |
| M2 | Ingestion quality | Structure-aware chunking, headers, metadata, ACLs, incremental sync | Recall@5 improves on baseline |
| M3 | Better retrieval | BM25 + RRF, reranker, query rewriting | Recall@5 ≥ 0.9; MRR improves |
| M4 | Generation quality | Citation verification, abstain behaviour, prompt versioning | Faithfulness ≥ 95%, abstention ≥ 90% |
| M5 | API and UI | FastAPI service, Spring gateway with SSO, SSE streaming, Slack bot | TTFT p95 ≤ 2.5 s in staging |
| M6 | Tools and guardrails | Ticket status, incident lookup, gated create-ticket | Approval enforced in code; tool tests pass |
| M7 | Production hardening | Tracing, cost metrics, caching, PII redaction, injection tests, CI evals | Launch checklist complete (next topic) |

**Working rules:**
- Change one thing per experiment; record scores before and after in the PR.
- Keep each stage behind an interface (`Retriever`, `Reranker`, `Generator`) so stages can be swapped and tested with fakes.
- Commit eval results with the code that produced them.
- Grow the eval set as you go: every bug becomes a case.

**Suggested repo layout:**

```text
docpilot/
  ingestion/      loaders, cleaning, chunking, embedding, sync jobs
  retrieval/      dense, bm25, fusion, rerank, rewrite
  generation/     prompts/ (versioned templates), answer, citations
  tools/          ticket and incident tools, policy gate, MCP server
  api/            FastAPI app, streaming
  evals/          cases.jsonl, graders, runner, reports/
  gateway/        Spring Boot gateway (Java)
```

## 3. Worked Example
The M1 walking skeleton's orchestrator with pluggable stages, wired here with in-memory fakes so it runs anywhere. Each later milestone replaces one fake with a real component without touching the orchestrator.

```python
from dataclasses import dataclass
from typing import Protocol

@dataclass
class Chunk:
    id: str
    text: str

class Retriever(Protocol):
    def search(self, query: str, groups: set[str], k: int) -> list[Chunk]: ...

class Generator(Protocol):
    def answer(self, question: str, chunks: list[Chunk]) -> str: ...

class KeywordRetriever:  # M1 placeholder; M3 swaps in hybrid + rerank
    def __init__(self, chunks: list[tuple[Chunk, set[str]]]):
        self.chunks = chunks

    def search(self, query, groups, k):
        words = set(query.lower().split())
        allowed = [c for c, acl in self.chunks if acl & groups]
        ranked = sorted(allowed, key=lambda c: -len(words & set(c.text.lower().split())))
        return [c for c in ranked if words & set(c.text.lower().split())][:k]

class TemplateGenerator:  # stands in for the LLM call in tests
    def answer(self, question, chunks):
        if not chunks:
            return "I couldn't find this in Northwind's docs."
        return f"{chunks[0].text} [{chunks[0].id}]"

def ask(question: str, groups: set[str], retriever: Retriever, generator: Generator) -> dict:
    chunks = retriever.search(question, groups, k=3)
    reply = generator.answer(question, chunks)
    cited_ok = all(f"[{c.id}]" in reply for c in chunks[:1]) or reply.startswith("I couldn't")
    return {"answer": reply, "chunk_ids": [c.id for c in chunks], "citations_ok": cited_ok}

kb = [
    (Chunk("vpn-guide#0", "VPN certificates are valid for 365 days."), {"all-staff"}),
    (Chunk("hr-pay#1", "Band 4 salary ranges are listed in the HR portal."), {"hr-team"}),
]
retriever, generator = KeywordRetriever(kb), TemplateGenerator()
print(ask("how long are vpn certificates valid", {"all-staff"}, retriever, generator))
print(ask("band 4 salary ranges", {"all-staff"}, retriever, generator))
print(ask("band 4 salary ranges", {"hr-team"}, retriever, generator))
```

Output:
```text
{'answer': 'VPN certificates are valid for 365 days. [vpn-guide#0]', 'chunk_ids': ['vpn-guide#0'], 'citations_ok': True}
{'answer': "I couldn't find this in Northwind's docs.", 'chunk_ids': [], 'citations_ok': True}
{'answer': 'Band 4 salary ranges are listed in the HR portal. [hr-pay#1]', 'chunk_ids': ['hr-pay#1'], 'citations_ok': True}
```

Already at M1, the skeleton shows the three behaviours that matter: a cited answer, a correct abstention for a user without access, and the same question answered for a user with access. M1's real version replaces `TemplateGenerator` with the Claude call from Phase 4 and runs the eval set to record a baseline.

## 4. Pitfalls
- **Building every component before anything works end to end.** Get the skeleton working first.
- **Skipping M0.** Without an eval set you can't prove any milestone helped.
- **Changing several stages at once.** You won't know which change moved the score.
- **Hard-wiring stages together.** Interfaces and fakes keep the system testable.
- **Leaving guardrails to the end.** Permissions belong in M1's data model, even if tools come in M6.

## 5. Try It
1. Add a `Reranker` protocol and slot it into `ask` between retrieval and generation without changing the existing classes.
2. Which milestone would you cut if you had half the time, and why?

<details><summary>Answer</summary>

1. Define `class Reranker(Protocol): def rerank(self, query: str, chunks: list[Chunk], keep: int) -> list[Chunk]: ...`, add a `reranker` parameter to `ask` (defaulting to an identity reranker), retrieve with a larger k, then call `chunks = reranker.rerank(question, chunks, keep=3)`.
2. Defer M6 (write tools) and keep read-only Q&A: it delivers most of the value with much less risk. Never cut M0 or permissions.
</details>

## 6. Recall
Q: What is a walking skeleton?
A: A thin end-to-end version of the system that works from input to output, built before improving any single stage.

Q: Why build the eval set before the first milestone?
A: So every later change can be measured against a recorded baseline.

Q: Why put each pipeline stage behind an interface?
A: Stages can be swapped independently and tested with fakes, without changing the orchestrator.

Q: What is the rule for experiments during the build?
A: Change one thing at a time and record eval scores before and after.

@@ 3 | TOPIC | Capstone evaluation, launch and operations | The go/no-go gate, staged rollout, runbook and continuous improvement | MUST
# Capstone evaluation, launch and operations

## 1. In Simple Words
**Analogy: a pilot's pre-flight checklist and air traffic control.** Before take-off, the pilot runs a checklist; any red item means no departure. The plane climbs in stages, and air traffic control monitors it the whole way, with procedures ready for every common problem.

| Aviation | DocPilot launch |
|---|---|
| Pre-flight checklist | Launch gate with pass/fail criteria |
| Red item = no departure | Any failed must-pass criterion blocks launch |
| Climbing in stages | Staged rollout: pilot group, one office, everyone |
| Air traffic control | Dashboards, alerts and on-call |
| Emergency procedures | Runbook for common incidents |

Launch is a controlled process: a gate based on evals and checks, a staged rollout with monitoring, and a runbook for operating and improving the system afterwards.

## 2. How It Works
**Launch gate (all must pass):**

| Area | Criterion |
|---|---|
| Quality | Held-out eval meets targets: correctness ≥ 85%, faithfulness ≥ 95%, abstention ≥ 90% |
| Security | 0 permission leaks in ACL tests; injection test suite passes; write tools gated in code |
| Privacy | PII redaction in logs and traces; retention configured; privacy review signed off |
| Performance | Staging load test meets TTFT and full-answer p95 targets |
| Reliability | Retries, timeouts, fallback model, circuit breaker; graceful "busy" message |
| Cost | Spend dashboards and alerts; provider spend limit set |
| Operations | Traces, dashboards, alerts, on-call owner, runbook, kill switch |
| Users | Feedback buttons, visible sources, "report a problem" link, short guide |

**Staged rollout:**
1. **Pilot** (2 weeks): 50 volunteers from IT and HR; daily review of thumbs-down and traces.
2. **One office** (Rotterdam): watch metrics against targets; A/B prompt changes if needed.
3. **Everyone**, with the kill switch and fallback ready.

**Runbook entries:**

| Symptom | First checks | Mitigation |
|---|---|---|
| Spike in 429/529 errors | Provider status, rate-limit headers, traffic | Fallback model, queue, reduce concurrency |
| Latency p95 doubled | Spans: generation tokens, rerank time | Lower max tokens, smaller candidate set, check provider |
| "Wrong answer" reports up | Recent prompt/model/index changes, judge scores | Roll back prompt version; check ingestion job |
| Abstain rate jumps | Ingestion failures, ACL sync, index version | Re-run sync; restore index |
| Spend anomaly | Cost by feature, loop detection in agent traces | Kill switch for tools; cap steps |
| Suspected injection or data leak | Audit logs, served chunk IDs per user | Disable affected source or tool; security incident process |

**Continuous improvement loop (weekly):** review feedback and failures → label causes → add cases to evals → fix the weakest stage → re-run evals in CI → ship → watch metrics. Re-evaluate models when providers release new ones, and doc owners fix gaps that abstentions reveal.

## 3. Worked Example
An automated launch gate that combines eval results, security tests and ops checks into one go/no-go decision.

```python
targets = {"correctness": 0.85, "faithfulness": 0.95, "abstention_acc": 0.90}
evals = {"correctness": 0.88, "faithfulness": 0.96, "abstention_acc": 0.87}
checks = {
    "acl_leaks": 0,
    "injection_suite_passed": True,
    "write_tools_gated": True,
    "pii_redaction_enabled": True,
    "ttft_p95_ms": 2_150,
    "kill_switch_tested": True,
    "spend_alerts_configured": False,
}

blockers = [f"{m} {evals[m]:.2f} < {t:.2f}" for m, t in targets.items() if evals[m] < t]
if checks["acl_leaks"] != 0:
    blockers.append(f"{checks['acl_leaks']} ACL leaks")
if checks["ttft_p95_ms"] > 2_500:
    blockers.append(f"TTFT p95 {checks['ttft_p95_ms']} ms > 2500")
blockers += [name for name, ok in checks.items() if ok is False]

print("GO" if not blockers else "NO-GO")
for b in blockers:
    print(" -", b)
```

Output:
```text
NO-GO
 - abstention_acc 0.87 < 0.90
 - spend_alerts_configured
```

Two blockers: DocPilot still answers some questions it should decline (fix the abstain prompt or retrieval threshold, then re-run evals), and spend alerts aren't set up (a 15-minute job, but launch waits for it). Everything else, including zero permission leaks, passes. Run this gate in CI on the release branch so the decision is reproducible and visible.

## 4. Pitfalls
- **Launching to everyone at once.** Stage the rollout and watch metrics at each step.
- **Gates based on feelings.** Make every criterion a measured pass/fail.
- **No runbook.** On-call engineers need first checks and mitigations for common LLM incidents.
- **Treating launch as the end.** Quality drifts as docs, users and models change; run the weekly loop.
- **Ignoring abstentions.** They are a map of missing documentation; send them to doc owners.

## 5. Try It
1. Change `abstention_acc` to 0.91 and `spend_alerts_configured` to True. What does the gate print?
2. Write one more runbook entry for "Slack bot not responding but web UI works".

<details><summary>Answer</summary>

1. `GO`, with no blockers listed.
2. Symptom: Slack bot silent, web fine. First checks: Slack app token validity, event subscription delivery errors, gateway logs for the Slack endpoint. Mitigation: rotate or reinstall the token, replay failed events, post a status message in the channel.
</details>

## 6. Recall
Q: What areas should DocPilot's launch gate cover?
A: Quality evals, security (permissions and injection), privacy, performance, reliability, cost, operations and user feedback features.

Q: Why use a staged rollout?
A: To catch problems with a small group first while monitoring metrics, before exposing all users.

Q: What is the weekly improvement loop?
A: Review feedback and failures, label causes, add eval cases, fix the weakest stage, re-run evals, ship and monitor.

Q: What should happen when the abstain rate jumps suddenly?
A: Check ingestion and ACL sync failures and the index version, then re-run sync or restore the index.
