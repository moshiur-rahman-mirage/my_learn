@@ 1 | MODULE | Phase 7 — Agents and Tool Use | The agent loop, tool design, planning, MCP, memory, multi-agent patterns and guardrails | SHOULD
# Phase 7: Agents and Tool Use

In Phase 4 you wired one tool into DocPilot. An **agent** goes further: the model runs in a loop, deciding which tool to call next, looking at the result, and continuing until the task is done. That makes it possible to handle requests like "My VPN fails with E-4012; check whether there's an open incident, and if not, open a ticket with my laptop details", which need several lookups and decisions in an order you can't fully script in advance.

Agents are powerful and easy to over-use. They cost more, take longer and fail in more creative ways than a fixed chain. The first section covers the **agent loop**, **tool design** and **planning patterns**. The second covers the ecosystem: the **Model Context Protocol (MCP)** for plugging tools into any agent, **memory and state**, and **workflows versus agents and multi-agent systems**. The third covers **guardrails, permissions and human approval**, which decide whether an agent is safe to ship.

@@ 2 | MODULE | Agent fundamentals | The agent loop, designing tools and planning patterns | SHOULD
# Agent fundamentals

An agent is a model plus tools plus a loop, with a stopping rule. Everything else is detail, but the details decide whether it works: the tools must be designed for a model rather than for a programmer, and the loop needs limits on steps, tokens and time.

The first topic builds a working agent loop for DocPilot. The second shows how to design tools the model uses correctly: clear names, tight schemas, compact results and helpful errors. The third covers planning: ReAct-style reasoning between steps, explicit plans for longer tasks, and how to decide whether a task needs an agent at all.

@@ 3 | TOPIC | What an agent is: the agent loop | Model, tools and loop with stopping rules, budgets and traces | SHOULD
# What an agent is: the agent loop

## 1. In Simple Words
**Analogy: a junior technician with a toolbox and a radio.** You give the technician a goal ("get the printer on floor 3 working"). They look, try a tool, check the result, try something else, and radio you when done or stuck. You set limits: "call me after 30 minutes or before you buy any parts."

| Technician | Agent |
|---|---|
| Goal | User request plus system prompt |
| Toolbox | Tool definitions |
| Trying something and checking | Tool call, then reading the tool result |
| Deciding the next step | The model choosing its next action each turn |
| "Call me after 30 minutes" | Step, token and time budgets |
| "Ask before buying parts" | Human approval for risky actions |
| Job notes | Trace log of every step |

An agent is an LLM that repeatedly chooses actions (tool calls), observes the results and decides what to do next, until it produces a final answer or hits a limit.

## 2. How It Works
**The loop:**
1. Send the conversation plus tool definitions.
2. If the model returns `tool_use` blocks, execute them, append results, go to 1.
3. If it returns a final text answer (`stop_reason="end_turn"`), stop.
4. Also stop when a budget is exhausted: max steps, max tokens, wall-clock time, or cost.

**Workflow vs agent:**

| | Workflow (chain) | Agent |
|---|---|---|
| Who decides the steps | Your code | The model, at run time |
| Predictability | High | Lower |
| Cost and latency | Lower, bounded | Higher, variable |
| Best for | Known procedures | Open-ended tasks with variable paths |

**What makes agents work in practice:**
- A capable model (agentic tasks benefit most from stronger models).
- Few, well-designed tools (next topic).
- Clear system prompt: goal, constraints, when to stop, when to ask the user.
- Good observations: tool results that tell the model what happened and what's possible next.
- Budgets and a final fallback message.
- Full traces: every model call, tool call, arguments, result, tokens and latency.

**Frameworks:** you can write the loop yourself (about 40 lines), use the provider SDK's tool runner, or adopt an agent framework (Claude Agent SDK, LangGraph, OpenAI Agents SDK, Spring AI and others; verify current versions). Writing it yourself once is the best way to understand what frameworks do.

## 3. Worked Example
A self-written agent loop with budgets, run against a scripted fake model so the control flow can be tested offline. The fake returns the same block shapes the real API does.

```python
from dataclasses import dataclass, field

@dataclass
class Block:
    type: str
    text: str = ""
    id: str = ""
    name: str = ""
    input: dict = field(default_factory=dict)

@dataclass
class Reply:
    stop_reason: str
    content: list
    tokens: int

def find_incidents(service: str) -> str:
    return "INC-2231 open: VPN gateway vpn-dhk degraded since 08:10 UTC" if service == "vpn" else "none"

def create_ticket(summary: str) -> str:
    return "Created NW-10400"

TOOLS = {"find_incidents": find_incidents, "create_ticket": create_ticket}

SCRIPT = iter([
    Reply("tool_use", [Block("tool_use", id="t1", name="find_incidents", input={"service": "vpn"})], 180),
    Reply("end_turn", [Block("text", text="There is an open incident (INC-2231) on the Dhaka VPN gateway. "
                                         "No new ticket is needed; it should resolve once the incident closes.")], 90),
])

def fake_model(messages):
    return next(SCRIPT)

def run_agent(question, model, max_steps=6, max_tokens=5_000):
    messages = [{"role": "user", "content": question}]
    used = 0
    for step in range(1, max_steps + 1):
        reply = model(messages)
        used += reply.tokens
        if reply.stop_reason != "tool_use":
            return "".join(b.text for b in reply.content if b.type == "text"), step, used
        if used > max_tokens:
            return "Stopped: token budget exceeded.", step, used
        messages.append({"role": "assistant", "content": reply.content})
        results = []
        for b in reply.content:
            if b.type == "tool_use":
                output = TOOLS[b.name](**b.input)
                print(f"step {step}: {b.name}({b.input}) -> {output}")
                results.append({"type": "tool_result", "tool_use_id": b.id, "content": output})
        messages.append({"role": "user", "content": results})
    return "Stopped: step limit reached.", max_steps, used

answer, steps, tokens = run_agent("VPN fails with E-4012 in Dhaka. Open a ticket if needed.", fake_model)
print(answer)
print("steps:", steps, "tokens:", tokens)
```

Output:
```text
step 1: find_incidents({'service': 'vpn'}) -> INC-2231 open: VPN gateway vpn-dhk degraded since 08:10 UTC
There is an open incident (INC-2231) on the Dhaka VPN gateway. No new ticket is needed; it should resolve once the incident closes.
steps: 2 tokens: 270
```

The model chose to check incidents first and then decided no ticket was needed: a path you didn't hard-code. Swapping `fake_model` for a function that calls `client.messages.create(..., tools=...)` gives the real agent, and the same fake makes a cheap unit test for the loop.

## 4. Pitfalls
- **No budgets.** Agents can loop (calling the same tool repeatedly); cap steps, tokens and time.
- **Agents for fixed procedures.** If the steps are always the same, write a workflow.
- **Too many tools.** Dozens of overlapping tools confuse tool selection; keep the set small and distinct.
- **No traces.** Debugging an agent without step logs is guesswork.
- **Silent failures.** When a limit is hit, return a clear message and hand off to a human.

## 5. Try It
1. What does `run_agent` return if the script contains seven `tool_use` replies in a row?
2. Give one DocPilot request that needs an agent and one that doesn't.

<details><summary>Answer</summary>

1. After step 6 it exits the loop and returns "Stopped: step limit reached." with steps = 6.
2. Agent: "Check if there's an outage affecting me and open a ticket with my laptop details if not." Not an agent: "How long are VPN certificates valid?" (a single RAG answer).
</details>

## 6. Recall
Q: What is an AI agent?
A: An LLM in a loop that chooses tool calls, observes results and decides next steps until it answers or hits a limit.

Q: How does an agent differ from a workflow?
A: In a workflow, code fixes the sequence of steps; in an agent, the model decides the steps at run time.

Q: What budgets should every agent loop have?
A: Limits on steps, tokens, wall-clock time and cost, plus a fallback message.

Q: Why log a full trace for agents?
A: Their paths vary per run, so step-by-step logs are the only way to debug and evaluate them.

@@ 3 | TOPIC | Designing good tools | Names, descriptions, schemas, result shapes and errors that models use correctly | SHOULD
# Designing good tools

## 1. In Simple Words
**Analogy: labelling the switches in a new office.** If the light switches are labelled "S1" to "S12", visitors flip the wrong ones. Label them "Meeting room lights" and "Projector screen down", group related ones, and put a note on the dangerous one ("Fire alarm test: facilities only"), and anyone gets it right first time.

| Office switches | Agent tools |
|---|---|
| Label on the switch | Tool name and description |
| Clear groups | Small set of non-overlapping tools |
| Settings dial with marked positions | Schema with enums and ranges |
| Indicator light | Concise, informative tool result |
| Warning note | Description of side effects and preconditions |

Tools are an interface designed for a model, not a programmer. The model reads names, descriptions and schemas to decide what to call and how, so these need the same care as a public API.

## 2. How It Works
**Principles:**

| Principle | Bad | Good |
|---|---|---|
| Task-level, not low-level | `http_get(url)` | `get_ticket_status(ticket_id)` |
| Clear names | `proc2` | `search_docs` |
| Descriptions say when to use and what returns | "Searches" | "Search Northwind IT/HR docs for how-to and policy questions. Returns up to 5 passages with ids, titles and URLs." |
| Tight schemas | `{"query": any}` | enums, patterns, min/max, required fields |
| Compact results | Raw 200-field JSON | The 5 fields the model needs |
| Helpful errors | Stack trace | "No ticket NW-99999. Ticket IDs look like NW-12345; ask the user to check." |
| Distinct tools | `search`, `find`, `lookup` overlapping | One search tool with a `source` enum |
| Safe defaults | `delete_all=true` allowed | Destructive actions separate and approval-gated |

**Consolidate rather than multiply.** One `search_docs(query, department?)` beats separate `search_it_docs`, `search_hr_docs`, `search_finance_docs`. Fewer tools means fewer wrong choices and fewer tokens in every request.

**Return what helps the next decision.** For a search, include IDs for citations. For a list, include a count and "showing 5 of 37" so the model knows to refine. Truncate long outputs and say so.

**Idempotency and side effects.** Mark side-effecting tools clearly in descriptions, accept an idempotency key, and keep read-only tools separate from write tools so you can grant them separately.

**Test tools with the model.** Run the agent on realistic tasks and read the traces: wrong tool picks and malformed arguments point straight at unclear descriptions or schemas.

## 3. Worked Example
DocPilot's ticket tools, before and after redesign, plus a result formatter that keeps output compact.

Before (programmer-style):
```json
{"name": "tickets", "description": "Ticket API", "input_schema": {"type": "object", "properties": {"op": {"type": "string"}, "data": {"type": "object"}}}}
```

After (model-style):

```python
CREATE_TICKET = {
    "name": "create_ticket",
    "description": (
        "Open a new Northwind service-desk ticket. Side effect: creates a real ticket. "
        "Only use after checking find_incidents shows no matching open incident, "
        "and after the user has confirmed they want a ticket."
    ),
    "input_schema": {
        "type": "object",
        "properties": {
            "team": {"type": "string", "enum": ["IT", "HR", "Finance", "Facilities"]},
            "summary": {"type": "string", "maxLength": 120},
            "details": {"type": "string", "maxLength": 2000},
            "priority": {"type": "string", "enum": ["low", "normal", "high"]},
        },
        "required": ["team", "summary", "priority"],
    },
}

def format_search_results(hits: list[dict], total: int, limit: int = 3) -> str:
    lines = [f"Showing {min(limit, len(hits))} of {total} results."]
    for h in hits[:limit]:
        snippet = h["text"][:120] + ("..." if len(h["text"]) > 120 else "")
        lines.append(f'[{h["id"]}] {h["title"]} (updated {h["updated"]}): {snippet}')
    if total > limit:
        lines.append("Refine the query or add a department filter to narrow results.")
    return "\n".join(lines)

hits = [
    {"id": "vpn-guide#2", "title": "VPN Certificates > Renewal", "updated": "2026-10-02",
     "text": "If renewal fails with error E-4012, restart the GlobalConnect client and try again."},
    {"id": "vpn-guide#1", "title": "VPN Certificates > Renewal", "updated": "2026-10-02",
     "text": "Open the IT portal and go to Security > Certificates > Renew."},
]
print(format_search_results(hits, total=12))
```

Output:
```text
Showing 2 of 12 results.
[vpn-guide#2] VPN Certificates > Renewal (updated 2026-10-02): If renewal fails with error E-4012, restart the GlobalConnect client and try again.
[vpn-guide#1] VPN Certificates > Renewal (updated 2026-10-02): Open the IT portal and go to Security > Certificates > Renew.
Refine the query or add a department filter to narrow results.
```

The result gives IDs for citations, freshness dates, a count, and a hint for the next action, all in a few lines.

## 4. Pitfalls
- **Wrapping raw APIs one-to-one.** Fifty endpoint tools overwhelm the model; build task-level tools.
- **Vague descriptions.** The model chooses tools by description; write them like docs for a new teammate.
- **Dumping huge results.** Big outputs cost tokens and bury the useful bits; summarise and paginate.
- **Hiding side effects.** Say clearly when a tool changes real data; gate it.
- **Errors without guidance.** Tell the model what went wrong and what to try instead.

## 5. Try It
1. Rewrite this description: "gets user". The tool returns the requesting employee's name, office, laptop model and manager.
2. Why put "only use after the user has confirmed" in the description and also enforce it in code?

<details><summary>Answer</summary>

1. "Get the profile of the employee asking the question: name, office, laptop model and manager. Use when a ticket or answer depends on their office or device. Takes no arguments."
2. The description guides the model's behaviour, but models can still ignore it; code enforcement (an approval step) guarantees it.
</details>

## 6. Recall
Q: Why prefer task-level tools over raw API wrappers?
A: They match how the model thinks about the task, reduce wrong choices and need fewer steps and tokens.

Q: What should a tool description include?
A: What the tool does, when to use it, what it returns, and any side effects or preconditions.

Q: Why keep tool results compact?
A: Large outputs waste tokens and bury the information the model needs for its next decision.

Q: How should a tool report errors?
A: With a clear message saying what went wrong and what to try instead, returned as a tool result.

@@ 3 | TOPIC | Planning, ReAct and multi-step workflows | Reason-act-observe loops, explicit plans and choosing the right level of autonomy | SHOULD
# Planning, ReAct and multi-step workflows

## 1. In Simple Words
**Analogy: a detective's notebook.** A good detective writes: "Thought: the butler had keys. Action: check the key log. Observation: keys signed out at 9pm. Thought: so..." For a big case, they also write a plan on the first page and tick items off, revising it when a clue changes things.

| Detective | Agent planning |
|---|---|
| Thought, action, observation lines | ReAct loop |
| Plan on the first page | Explicit plan (to-do list) |
| Revising the plan after a clue | Re-planning |
| Ticking items off | Tracking plan state |

Planning helps agents handle multi-step tasks: think about the next step, act, observe the result, and keep an explicit plan for longer jobs.

## 2. How It Works
**ReAct (reason + act):** the model alternates short reasoning with tool calls. Each observation feeds the next thought. Modern tool-calling APIs and thinking modes give you this naturally: thinking or a short text block before each tool call is the "thought", the tool call is the "act", the tool result is the "observation". Some models support thinking between tool calls (interleaved thinking; verify current version).

**Plan-and-execute:** first ask for a plan (a list of steps), then execute steps, possibly with a cheaper model, and re-plan when a step fails or reveals something new. Good for long tasks; adds a call.

**Levels of autonomy (choose the lowest that works):**

| Level | Description | Example |
|---|---|---|
| 0. Single call | One prompt, no tools | Summarise a doc |
| 1. Fixed chain | Code-defined steps | DocPilot RAG answer |
| 2. Router | Model picks one of several fixed paths | IT vs HR answer flows |
| 3. Tool-using agent | Model picks tools in a loop | Incident check, then ticket |
| 4. Planning agent | Writes and revises its own plan over many steps | Investigate a recurring outage across logs and tickets |

**Useful workflow patterns** (often better than full autonomy):
- **Orchestrator-workers:** one call splits work, workers handle parts in parallel, a final call combines.
- **Evaluator-optimizer:** generate, critique against criteria, revise, with a fixed max of rounds.
- **Parallelisation:** independent sub-tasks run concurrently, results merged.

**Making plans robust:** keep the plan in a structured form (JSON list with status), show it to the model each turn, require the model to update it, and cap re-plans.

## 3. Worked Example
DocPilot's plan-and-execute helper for "Prepare my laptop handover: list open tickets, check certificate expiry, and draft an email to my manager." The plan is structured so code can track it.

```python
import json

plan_json = """{
  "goal": "Laptop handover checklist",
  "steps": [
    {"id": 1, "action": "list_my_tickets", "status": "pending"},
    {"id": 2, "action": "get_certificate_expiry", "status": "pending"},
    {"id": 3, "action": "draft_email_to_manager", "status": "pending", "needs": [1, 2]}
  ]
}"""

def run_plan(plan: dict, tools: dict) -> dict:
    results = {}
    for step in plan["steps"]:
        if any(results.get(n) is None for n in step.get("needs", [])):
            step["status"] = "blocked"
            continue
        try:
            inputs = {n: results[n] for n in step.get("needs", [])}
            results[step["id"]] = tools[step["action"]](inputs)
            step["status"] = "done"
        except Exception as err:  # record the failure; a re-plan call could follow
            step["status"] = f"failed: {err}"
            results[step["id"]] = None
    return results

tools = {
    "list_my_tickets": lambda _: ["NW-10342 (VPN drops, in progress)"],
    "get_certificate_expiry": lambda _: "2027-03-14",
    "draft_email_to_manager": lambda r: (
        f"Hi Ana, handing over my laptop. Open tickets: {', '.join(r[1])}. "
        f"VPN certificate valid until {r[2]}."
    ),
}
plan = json.loads(plan_json)
results = run_plan(plan, tools)
print([s["status"] for s in plan["steps"]])
print(results[3])
```

Output:
```text
['done', 'done', 'done']
Hi Ana, handing over my laptop. Open tickets: NW-10342 (VPN drops, in progress). VPN certificate valid until 2027-03-14.
```

In a full agent, the LLM produces `plan_json`, code executes steps (calling the LLM only for the email draft), and a failed or blocked step triggers one re-plan call. Because the plan is data, it can be shown to the user before execution.

## 4. Pitfalls
- **Maximum autonomy by default.** Start at the lowest level that solves the task; climb only when evals show the need.
- **Plans only in free text.** Structured plans can be tracked, displayed and validated.
- **Unlimited re-planning.** Cap revisions; otherwise agents can churn without progress.
- **Long reasoning on every step.** It slows the agent; reserve deeper thinking for hard decisions.
- **No user checkpoint.** For multi-step actions with side effects, show the plan and ask for approval.

## 5. Try It
1. Make `get_certificate_expiry` raise an exception. What statuses do the steps end with?
2. Which autonomy level fits "draft a reply to this HR question using our policy docs"?

<details><summary>Answer</summary>

1. `['done', 'failed: ...', 'blocked']`: step 3 is blocked because it needs step 2's result.
2. Level 1, a fixed chain (retrieve policy, draft answer); no agent is needed.
</details>

## 6. Recall
Q: What is ReAct?
A: A pattern where the model alternates reasoning, tool actions and observations of results.

Q: What is plan-and-execute?
A: First generate a plan of steps, then execute them, re-planning when a step fails or reveals new information.

Q: Why choose the lowest level of autonomy that works?
A: Lower levels are cheaper, faster, more predictable and easier to test.

Q: Why represent agent plans as structured data?
A: Code can track status, enforce dependencies, show the plan to users and validate it.

@@ 2 | MODULE | Agent ecosystem | MCP, memory and state, and workflows versus multi-agent systems | SHOULD
# Agent ecosystem

Once you have one agent working, three practical questions follow. How do you connect it to many systems without writing custom glue for each? The **Model Context Protocol (MCP)** standardises how tools and data sources are exposed to AI applications. How does the agent remember things across steps and sessions? **Memory and state** covers working memory, persistent memory and what not to store. And when should you split work across several agents? **Workflows versus multi-agent systems** gives you criteria, because more agents usually mean more cost and more ways to fail.

@@ 3 | TOPIC | Model Context Protocol (MCP) | Hosts, clients and servers; exposing tools and resources to any AI app | SHOULD
# Model Context Protocol (MCP)

## 1. In Simple Words
**Analogy: USB for AI tools.** Before USB, every printer, mouse and camera needed its own port and driver. USB defined one plug and one protocol, so any device works with any computer. MCP does this for AI: write a tool server once, and any MCP-capable app (an IDE assistant, a desktop chat app, your own agent) can use it.

| USB | MCP |
|---|---|
| Computer | Host application (chat app, IDE, your agent) |
| USB controller | MCP client inside the host |
| Device | MCP server (wraps your system) |
| Device capabilities | Tools, resources and prompts the server exposes |
| Cable type (USB-A, USB-C) | Transport (stdio, streamable HTTP) |

MCP is an open protocol for connecting AI applications to tools and data. A server exposes capabilities; a client in the host discovers and calls them.

## 2. How It Works
**Roles:**
- **Host:** the AI application the user interacts with.
- **Client:** a connector inside the host, one per server connection.
- **Server:** a program exposing capabilities from a system (Jira, Postgres, your doc search).

**Capabilities a server can expose:**

| Primitive | Controlled by | Example |
|---|---|---|
| Tools | The model (with host approval) | `search_docs`, `create_ticket` |
| Resources | The application or user | A doc page or file the user attaches as context |
| Prompts | The user | A "/summarise-incident" template |

**Protocol:** JSON-RPC 2.0 messages. The client initialises, lists capabilities (`tools/list`), then calls them (`tools/call`). Transports: **stdio** for local servers launched as a subprocess, and **streamable HTTP** for remote servers, with OAuth-based authorisation for remote access (verify current version of the spec).

**Why it matters to you:**
- Build DocPilot's doc search and ticket tools once as an MCP server; use them from your agent, from engineers' IDE assistants and from desktop chat apps.
- Use existing MCP servers (databases, ticketing, Git) instead of writing glue.

**Security:** an MCP server runs with real credentials. Treat third-party servers like dependencies you execute: review them, pin versions, scope credentials to least privilege, and remember that tool descriptions and results are text the model reads, so a malicious server can attempt prompt injection.

## 3. Worked Example
DocPilot's search exposed as an MCP server with the official Python SDK's FastMCP helper (verify current version).

```python
from mcp.server.fastmcp import FastMCP

mcp = FastMCP("docpilot")

DOCS = {
    "vpn-guide#1": ("VPN Certificates > Renewal", "Open the IT portal and go to Security > Certificates > Renew."),
    "vpn-guide#2": ("VPN Certificates > Renewal", "If renewal fails with error E-4012, restart GlobalConnect."),
}

@mcp.tool()
def search_docs(query: str, limit: int = 3) -> str:
    """Search Northwind IT and HR documentation. Returns passages with ids for citation."""
    words = set(query.lower().split())
    scored = sorted(DOCS.items(), key=lambda kv: -len(words & set(kv[1][1].lower().split())))
    return "\n".join(f"[{cid}] {title}: {text}" for cid, (title, text) in scored[:limit])

@mcp.resource("docpilot://docs/{chunk_id}")
def get_chunk(chunk_id: str) -> str:
    """Full text of one documentation chunk."""
    title, text = DOCS[chunk_id]
    return f"{title}\n\n{text}"

if __name__ == "__main__":
    mcp.run()  # stdio transport by default
```

A host is configured to launch it, typically with a JSON entry like this (format varies by host):

```json
{
  "mcpServers": {
    "docpilot": {"command": "python", "args": ["docpilot_mcp.py"]}
  }
}
```

When the host starts, its client calls `tools/list` and receives `search_docs` with a JSON schema generated from the Python type hints and docstring. When the model decides to search, the host sends `tools/call` with `{"query": "E-4012 renewal", "limit": 3}` and passes the returned text back to the model. The type hints and docstring are your tool design, so the advice from *Designing good tools* applies unchanged.

## 4. Pitfalls
- **Installing unvetted servers.** They run code with your credentials; review, pin and sandbox them.
- **Over-broad credentials.** Give each server the narrowest token it needs (read-only where possible).
- **Exposing every API endpoint as a tool.** Same rule as before: few, task-level tools.
- **Ignoring tool-result injection.** Text returned by a server can contain instructions; treat it as untrusted data.
- **Assuming the spec is static.** MCP is evolving (transports, auth); pin SDK versions and track changes.

## 5. Try It
1. Add an MCP tool `get_ticket_status(ticket_id: str)` to the server.
2. What is the difference between an MCP tool and an MCP resource?

<details><summary>Answer</summary>

1. Add a function decorated with `@mcp.tool()`, typed `ticket_id: str -> str`, with a docstring describing the ID format and what it returns, and look up the ticket inside.
2. Tools are actions the model chooses to call; resources are data the application or user selects to provide as context.
</details>

## 6. Recall
Q: What problem does MCP solve?
A: It standardises how AI applications connect to tools and data, so one server works with any MCP-capable host.

Q: What are the three MCP roles?
A: Host (the AI app), client (connector inside the host) and server (exposes capabilities).

Q: What three primitives can an MCP server expose?
A: Tools, resources and prompts.

Q: Why treat third-party MCP servers with caution?
A: They run with real credentials and can return text that attempts prompt injection.

@@ 3 | TOPIC | Memory and state for agents | Working memory, persistent memory, summaries and what never to store | SHOULD
# Memory and state for agents

## 1. In Simple Words
**Analogy: a nurse's shift handover.** During a shift, the nurse keeps details in their head and on a clipboard (working memory). At handover they write a short summary for the next nurse. The patient's permanent record holds lasting facts like allergies (long-term memory). Nobody copies every conversation into the permanent record.

| Hospital | Agent memory |
|---|---|
| Nurse's head and clipboard | Context window during a task |
| Shift handover note | Conversation or task summary |
| Patient's permanent record | Persistent memory store (database) |
| Allergies, preferences | Durable user facts |
| Not recording gossip | Not storing sensitive or irrelevant data |

Agents are stateless between calls like any LLM. Memory is application data you choose to store and feed back: short-term context, summaries, and durable facts.

## 2. How It Works
**Kinds of memory:**

| Kind | Where | Lifetime | Example for DocPilot |
|---|---|---|---|
| Working memory | Messages in the current context | One task | Tool results so far |
| Scratchpad / task state | Structured state object or file the agent updates | One long task | Plan with step statuses |
| Episodic | Past conversations, summarised | Weeks or months | "Last week: VPN issue resolved by cert renewal" |
| Semantic / profile | Key-value facts | Long-lived | Office = Dhaka, laptop = ThinkPad T14 |

**Context management for long tasks:**
- **Compaction:** when context gets long, summarise older steps into a short note and drop the raw tool outputs (some APIs and SDKs offer this automatically; verify current version).
- **Clear stale tool results** that are no longer needed.
- **External state:** store plans, notes and partial results in a database or file the agent reads with a tool.

**Writing memories:** either the app extracts facts after a conversation (an LLM call with a schema), or the agent has a `remember(fact)` tool. Reading memories: inject relevant ones into the system prompt, or provide a `recall(query)` tool.

**Governance (critical):**
- Store only what helps future tasks; users must be able to see and delete their memories.
- Never store secrets, passwords or sensitive personal data in memory.
- Scope memory per user; never leak one user's memories into another's context.
- Expire memories; facts change (the user moves office).
- Treat memories as untrusted text: a stored "fact" could carry injected instructions.

## 3. Worked Example
A tiny profile memory with schema validation, a deny-list for sensitive data and expiry.

```python
import re
from datetime import date, timedelta

ALLOWED_KEYS = {"office", "laptop_model", "preferred_language", "team"}
SENSITIVE = re.compile(r"password|passcode|\b\d{4}-\d{4}-\d{4}-\d{4}\b|salary", re.I)

class ProfileMemory:
    def __init__(self, ttl_days: int = 180):
        self.facts: dict[str, dict[str, tuple[str, date]]] = {}
        self.ttl = timedelta(days=ttl_days)

    def remember(self, user: str, key: str, value: str, today: date) -> str:
        if key not in ALLOWED_KEYS:
            return f"rejected: '{key}' is not an allowed memory key"
        if SENSITIVE.search(value):
            return "rejected: value looks sensitive"
        self.facts.setdefault(user, {})[key] = (value, today)
        return "stored"

    def recall(self, user: str, today: date) -> dict[str, str]:
        return {k: v for k, (v, stored) in self.facts.get(user, {}).items() if today - stored <= self.ttl}

mem = ProfileMemory()
d0 = date(2026, 6, 1)
print(mem.remember("rahim", "office", "Dhaka", d0))
print(mem.remember("rahim", "laptop_model", "ThinkPad T14", d0))
print(mem.remember("rahim", "notes", "likes dark mode", d0))
print(mem.remember("rahim", "team", "my password is hunter2", d0))
print(mem.recall("rahim", d0 + timedelta(days=30)))
print(mem.recall("rahim", d0 + timedelta(days=200)))
print(mem.recall("ana", d0))
```

Output:
```text
stored
stored
rejected: 'notes' is not an allowed memory key
rejected: value looks sensitive
{'office': 'Dhaka', 'laptop_model': 'ThinkPad T14'}
{}
{}
```

Recalled facts go into the system prompt as `<user_profile>` data, so DocPilot can answer "how do I connect to the VPN?" with Dhaka's gateway without asking again. After 200 days they expire, and other users never see Rahim's facts.

## 4. Pitfalls
- **Storing everything.** Memory grows noisy and expensive; store a small set of useful, structured facts.
- **Storing sensitive data.** Filter and block secrets and personal data; respect retention rules.
- **No user control.** Provide a way to view and delete memories.
- **Cross-user leakage.** Key all memory by authenticated user; test it.
- **Trusting stored text.** Memories can carry injected instructions; insert them as data, not instructions.

## 5. Try It
1. What does `recall("rahim", d0 + timedelta(days=180))` return?
2. Design a compaction rule for a long DocPilot agent session.

<details><summary>Answer</summary>

1. Both facts, because 180 days is not greater than the 180-day TTL (`<=` comparison).
2. Example: when context exceeds 60% of the budget, replace all tool results older than the last 3 steps with a one-paragraph summary of findings and decisions, keeping IDs needed for citations.
</details>

## 6. Recall
Q: Are agents stateful between API calls?
A: No; any memory is application data that you store and feed back into the context.

Q: Name four kinds of agent memory.
A: Working memory (context), task state or scratchpad, episodic summaries of past sessions, and semantic profile facts.

Q: What is context compaction?
A: Summarising older steps and dropping raw tool outputs so long tasks fit within the context window.

Q: Name three governance rules for agent memory.
A: Don't store secrets or sensitive data, scope memory per user with view and delete controls, and expire stale facts.

@@ 3 | TOPIC | Workflows versus agents and multi-agent systems | When to split work across agents, common topologies and their costs | NICE
# Workflows versus agents and multi-agent systems

## 1. In Simple Words
**Analogy: a solo chef versus a kitchen brigade.** A small café runs fine with one capable chef. A large restaurant uses a brigade: a head chef who assigns work, and station chefs for sauces, grill and pastry. The brigade handles more volume and specialisation, but needs coordination, and a confused handover ruins a dish.

| Kitchen | AI system |
|---|---|
| Solo chef | Single agent with tools |
| Fixed recipe steps | Workflow |
| Head chef assigning tasks | Orchestrator (lead) agent |
| Station chefs | Sub-agents with focused prompts and tools |
| Handover tickets | Messages or shared state between agents |

Multi-agent systems split a task across several LLM agents, each with its own prompt, tools and context. They help with large, parallelisable or very broad tasks, but cost more and add coordination failures.

## 2. How It Works
**Topologies:**

| Topology | How | Fits |
|---|---|---|
| Orchestrator + sub-agents | Lead agent splits a task, spawns sub-agents (often in parallel), merges results | Broad research, investigating many sources |
| Pipeline of specialists | Fixed sequence of agents (often really a workflow) | Draft → review → format |
| Router to specialists | Classifier sends request to one specialised agent | IT agent vs HR agent |
| Peer/group chat | Agents converse freely | Rarely worth it in production |

**Benefits:**
- **Context isolation:** each sub-agent gets a clean, focused context, avoiding one huge, noisy context.
- **Parallelism:** independent sub-tasks run at once.
- **Specialisation:** smaller tool sets and prompts per agent.

**Costs:**
- **Tokens:** multi-agent runs can use many times the tokens of a single agent.
- **Coordination errors:** vague sub-task instructions produce duplicate or missing work.
- **Debugging:** traces span agents; you need correlation IDs.
- **Latency** if steps are sequential.

**Decision guide:**
1. Can a fixed workflow do it? Use a workflow.
2. Does one agent with good tools do it within budget? Use one agent.
3. Is the task broad, parallelisable, and valuable enough to justify several times the tokens? Consider orchestrator + sub-agents.

**Making orchestration work:** the lead must give each sub-agent a clear objective, output format, tool guidance and scope boundaries; sub-agents return concise results (not their whole context); cap the number of sub-agents and their budgets.

## 3. Worked Example
DocPilot's monthly "top IT issues" report: an orchestrator splits work by office, sub-agents analyse each office's tickets in parallel, and a final step merges. Simulated with plain functions and threads to show the shape and the token accounting.

```python
from concurrent.futures import ThreadPoolExecutor

TICKETS = {
    "Dhaka": ["VPN E-4012"] * 14 + ["printer jam"] * 3,
    "London": ["SSO loop"] * 9 + ["VPN E-4012"] * 4,
    "Rotterdam": ["scanner sync"] * 11 + ["SSO loop"] * 2,
}

def sub_agent(office: str) -> dict:
    counts = {}
    for t in TICKETS[office]:
        counts[t] = counts.get(t, 0) + 1
    top, n = max(counts.items(), key=lambda kv: kv[1])
    tokens_used = 1_500 + 40 * len(TICKETS[office])  # pretend cost of reading tickets
    return {"office": office, "top_issue": top, "count": n, "tokens": tokens_used}

def orchestrator(offices: list[str]) -> str:
    with ThreadPoolExecutor(max_workers=3) as pool:
        results = list(pool.map(sub_agent, offices))
    total_tokens = sum(r["tokens"] for r in results) + 2_000  # plus lead planning and merge
    lines = [f"- {r['office']}: {r['top_issue']} ({r['count']} tickets)" for r in results]
    return "Top issue per office:\n" + "\n".join(lines) + f"\nTotal tokens: {total_tokens}"

print(orchestrator(["Dhaka", "London", "Rotterdam"]))
```

Output:
```text
Top issue per office:
- Dhaka: VPN E-4012 (14 tickets)
- London: SSO loop (9 tickets)
- Rotterdam: scanner sync (11 tickets)
Total tokens: 8220
```

Each sub-agent only sees its own office's tickets (context isolation), and they run in parallel. The token line is the reminder: the orchestration overhead (here 2,000 tokens, plus 1,500 base per sub-agent) is paid on top of the real work, so it must buy quality or speed.

## 4. Pitfalls
- **Multi-agent by default.** Most tasks are better as a workflow or single agent; start simple.
- **Vague delegation.** Sub-agents need precise objectives, formats and boundaries, or they duplicate and drift.
- **Passing whole contexts between agents.** Return condensed results to keep the lead's context small.
- **No global budget.** Cap sub-agent count, steps and tokens across the whole run.
- **Untraceable runs.** Use a shared trace ID across all agents.

## 5. Try It
1. Add a fourth office with 20 tickets. What is the new token total?
2. Would you use multi-agent for DocPilot's normal Q&A? Why or why not?

<details><summary>Answer</summary>

1. The new sub-agent uses 1,500 + 40 × 20 = 2,300 tokens, so the total becomes 8,220 + 2,300 = 10,520.
2. No. A single RAG workflow answers questions faster and cheaper; there is no broad, parallel sub-task structure that would justify several agents.
</details>

## 6. Recall
Q: What are the main benefits of multi-agent systems?
A: Context isolation, parallel work on independent sub-tasks and specialised prompts and tools.

Q: What are their main costs?
A: Much higher token use, coordination errors, harder debugging and potential latency.

Q: What should an orchestrator give each sub-agent?
A: A clear objective, output format, tool guidance and scope boundaries, plus a budget.

Q: What is the decision order before choosing multi-agent?
A: Try a fixed workflow first, then a single agent, and use multiple agents only for broad, parallel, high-value tasks.

@@ 2 | MODULE | Agent safety | Guardrails, permissions and human-in-the-loop approval | MUST
# Agent safety

An agent that can only read docs can give a wrong answer. An agent that can create tickets, send emails or change account settings can do real damage, through a model mistake, a confused instruction, or an attacker's text hidden in a document. Safety for agents is mostly classic security engineering applied to a new kind of caller: least privilege, validation, approval for risky actions, audit logs and limits. This section's single topic gives you that layered design for DocPilot, and it connects directly to *Prompt injection* in Phase 10.

@@ 3 | TOPIC | Guardrails, permissions and human-in-the-loop | Least privilege, action tiers, approval gates, validation and audit for agents | MUST
# Guardrails, permissions and human-in-the-loop

## 1. In Simple Words
**Analogy: a new employee's access card and sign-off rules.** A new hire's card opens the office and their floor, not the server room. They can order stationery alone, but purchases over $500 need a manager's signature. Security cameras record who went where. If they act strangely, access is suspended.

| New employee | Agent |
|---|---|
| Access card limited to certain floors | Least-privilege tool permissions |
| Stationery vs big purchases | Action tiers by risk |
| Manager's signature | Human-in-the-loop approval |
| Security cameras | Audit logs and traces |
| Suspending access | Kill switch and rate limits |

Guardrails are the controls around an agent that limit what it can do, check what it does, and require human approval for risky actions. They must be enforced in code, not just requested in the prompt.

## 2. How It Works
**Layered controls:**

| Layer | Control | DocPilot example |
|---|---|---|
| Identity | Agent acts with the *user's* permissions, never broader | Ticket tools use the employee's own token |
| Tool scope | Only tools needed for this feature | Q&A mode has no write tools at all |
| Argument validation | Schema plus business rules in code | Ticket priority "high" only for allowed categories |
| Action tiers | Read / reversible write / irreversible or external | Search: auto; create ticket: confirm; email outside company: blocked |
| Approval | User confirms with a preview before execution | "Create ticket 'VPN E-4012' for IT, priority normal? [Confirm]" |
| Input/output filters | Detect injection patterns, PII, off-topic | Strip hidden instructions in retrieved docs; mask phone numbers |
| Limits | Steps, tokens, rate per user, spend caps | Max 3 tickets per user per day via the agent |
| Audit | Log who, what, when, arguments, approvals | Searchable audit trail |
| Kill switch | Feature flag to disable tools instantly | Turn off write tools during an incident |

**Approval design:** show exactly what will happen (tool, arguments, effect) in plain language, require an explicit click, expire stale approvals, and re-validate at execution time.

**The "lethal trifecta" to avoid:** an agent that (1) reads untrusted content (web, emails, docs), (2) has access to private data, and (3) can send data out (email, HTTP, ticket comments visible externally). Any injected instruction can then exfiltrate data. Remove at least one of the three for a given agent configuration.

**Guardrail models:** a small classifier or LLM can screen inputs and outputs (jailbreak attempts, toxic content, PII). Useful as one layer, never the only one.

## 3. Worked Example
A policy gate between the model's tool request and execution.

```python
from dataclasses import dataclass

TIERS = {"search_docs": "read", "find_incidents": "read", "create_ticket": "confirm", "send_email": "blocked"}
DAILY_TICKET_LIMIT = 3

@dataclass
class ToolRequest:
    user: str
    tool: str
    args: dict

def gate(req: ToolRequest, user_groups: set[str], tickets_today: int, approved: bool) -> str:
    tier = TIERS.get(req.tool, "blocked")  # unknown tools are blocked by default
    if tier == "blocked":
        return "DENY: tool not permitted for this assistant"
    if tier == "read":
        return "ALLOW"
    if req.tool == "create_ticket":
        if req.args.get("team") == "HR" and "employees" not in user_groups:
            return "DENY: contractors cannot open HR tickets"
        if tickets_today >= DAILY_TICKET_LIMIT:
            return "DENY: daily ticket limit reached"
        if not approved:
            return (f"ASK: Create a {req.args['priority']} ticket for {req.args['team']}: "
                    f"'{req.args['summary']}'?")
        return "ALLOW"
    return "DENY: unhandled tier"

req = ToolRequest("rahim", "create_ticket", {"team": "IT", "summary": "VPN E-4012 after renewal", "priority": "normal"})
print(gate(req, {"employees"}, tickets_today=0, approved=False))
print(gate(req, {"employees"}, tickets_today=0, approved=True))
print(gate(req, {"employees"}, tickets_today=3, approved=True))
print(gate(ToolRequest("rahim", "send_email", {"to": "x@external.example"}), {"employees"}, 0, True))
print(gate(ToolRequest("rahim", "delete_user", {}), {"employees"}, 0, True))
```

Output:
```text
ASK: Create a normal ticket for IT: 'VPN E-4012 after renewal'?
ALLOW
DENY: daily ticket limit reached
DENY: tool not permitted for this assistant
DENY: tool not permitted for this assistant
```

The gate runs in your code for every tool request, regardless of what the prompt says. A denial goes back to the model as an error tool result, so it can explain to the user; an `ASK` becomes a confirmation button in the UI.

## 4. Pitfalls
- **Guardrails only in the prompt.** "Never send emails" is a request, not a control. Enforce in code.
- **Agent acting as a super-user.** Use the end user's permissions so the agent can't do what the user couldn't.
- **Allow-by-default for unknown tools.** Default to deny.
- **Vague approval prompts.** Users must see the exact action and arguments.
- **Combining untrusted input, private data and outbound channels.** Break the trifecta.

## 5. Try It
1. A contractor (groups `{"contractors"}`) asks the agent to open an HR ticket. What does the gate return?
2. DocPilot will soon summarise inbound emails from customers. Which trifecta element should you remove?

<details><summary>Answer</summary>

1. "DENY: contractors cannot open HR tickets" (checked before the approval step).
2. Customer emails are untrusted input, and DocPilot has private data, so remove outbound channels in that mode: no email-sending or external-posting tools while processing customer emails.
</details>

## 6. Recall
Q: Why must agent guardrails be enforced in code rather than the prompt?
A: Models can ignore or be tricked out of prompt instructions; code checks always run.

Q: What permissions should an agent act with?
A: The end user's own permissions, never broader service-account access.

Q: What is the "lethal trifecta"?
A: An agent with untrusted input, access to private data and the ability to send data out, which lets injected instructions exfiltrate data.

Q: What should a human approval prompt show?
A: The exact action, its arguments and effect in plain language, requiring explicit confirmation.
