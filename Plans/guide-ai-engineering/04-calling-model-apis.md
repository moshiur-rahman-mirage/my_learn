@@ 1 | MODULE | Phase 4 — Calling Model APIs | Messages API, conversations, streaming, structured output, tool calling, cost, reliability and Spring AI | MUST
# Phase 4: Calling Model APIs

This is where your backend experience pays off. An LLM API is an HTTP service with JSON in and JSON out, rate limits, timeouts, retries and a bill. The differences from a normal API are that responses are non-deterministic, can take many seconds, are often streamed, and cost money per token.

The first section covers the **Messages API**: a first call, multi-turn **conversation state**, and **streaming**. The second section makes outputs machine-usable: **structured output with JSON schemas** and **tool (function) calling**, the feature that lets a model ask your code to do things. The third section covers what keeps you employed: **token accounting and cost**, **retries, timeouts and rate limits**, and calling models from **Java and Spring Boot**.

Examples use the Anthropic Python SDK with models such as `claude-sonnet-5-5`. Other providers have similar shapes. SDK details change often, so check the current docs before copying code into production (verify current version). Code that calls a live API was compiled but not executed in this guide.

@@ 2 | MODULE | Messages API basics | First call, conversation state and streaming | MUST
# Messages API basics

Every chat-model API reduces to one operation: send a list of messages, get the next assistant message back. Everything else, from conversation memory to chat UIs, is built by your application on top of that stateless call.

This section starts with a single request and the fields of its response (`content`, `stop_reason`, `usage`), then shows how to manage multi-turn conversations by storing and trimming history yourself, and finally how to **stream** tokens as they are generated so users see the answer forming instead of staring at a spinner. DocPilot's API layer, built here, is reused by every later phase.

@@ 3 | TOPIC | Your first Messages API call | Request parameters, response fields, stop reasons and usage | MUST
# Your first Messages API call

## 1. In Simple Words
**Analogy: sending a letter to an expert by courier.** You put your instructions and question in an envelope, say how long the reply may be, and hand it to the courier. The reply comes back with the answer, a note on why the expert stopped writing, and a receipt showing how many pages you're paying for.

| Courier letter | API call |
|---|---|
| Expert's name on the envelope | `model` |
| Standing instructions | `system` |
| Your question | `messages` |
| "Reply in at most 2 pages" | `max_tokens` |
| Why they stopped | `stop_reason` |
| Receipt | `usage` (input and output tokens) |

A Messages API call sends a model ID, optional system prompt, a list of messages and a token limit, and returns content blocks, a stop reason and token usage.

## 2. How It Works
**Request (Anthropic Messages API):**

| Field | Required | Meaning |
|---|---|---|
| `model` | Yes | Model ID, for example `claude-sonnet-5-5` |
| `max_tokens` | Yes | Upper limit on output tokens |
| `messages` | Yes | List of `{role, content}`; starts with `user`, alternates |
| `system` | No | System prompt (string or list of text blocks) |
| `temperature` | No | Sampling randomness, 0 to 1 |
| `stop_sequences` | No | Strings that end generation early |
| `tools`, `tool_choice` | No | Tool definitions (see *Tool calling*) |
| `metadata` | No | For example an opaque user ID for abuse tracking |

`content` can be a plain string or a list of **content blocks**: `text`, `image`, `document`, `tool_use`, `tool_result` and others.

**Response:**

| Field | Meaning |
|---|---|
| `id` | Request ID; log it for support tickets |
| `content` | List of blocks; usually one `text` block |
| `stop_reason` | `end_turn` (finished), `max_tokens` (cut off), `stop_sequence`, `tool_use` (wants a tool), and others (verify current version) |
| `usage` | `input_tokens`, `output_tokens`, plus cache fields when caching is used |

**Setup:**
- Install: `pip install anthropic`.
- Set the key in the environment (`ANTHROPIC_API_KEY`), never in code or the repo.
- Create one client and reuse it; it manages connection pooling.

**Choosing a model:** providers offer tiers. Larger models (for example `claude-opus-5-5`) are strongest and priciest; mid-tier (`claude-sonnet-5-5`) balances quality and cost; small models are fastest and cheapest. Start with the mid-tier, then move steps up or down based on evals (see *Token accounting, cost and model selection*).

## 3. Worked Example
DocPilot's thin API wrapper. It always checks `stop_reason` and logs usage.

```python
import logging
import anthropic

log = logging.getLogger("docpilot.llm")
client = anthropic.Anthropic()  # reads ANTHROPIC_API_KEY from the environment

def ask(system: str, user_text: str, *, model: str = "claude-sonnet-5-5", max_tokens: int = 800) -> str:
    response = client.messages.create(
        model=model,
        max_tokens=max_tokens,
        temperature=0.2,
        system=system,
        messages=[{"role": "user", "content": user_text}],
    )
    log.info(
        "llm_call id=%s model=%s stop=%s in=%d out=%d",
        response.id, response.model, response.stop_reason,
        response.usage.input_tokens, response.usage.output_tokens,
    )
    if response.stop_reason == "max_tokens":
        log.warning("answer truncated at %d tokens", max_tokens)
    return "".join(block.text for block in response.content if block.type == "text")

if __name__ == "__main__":
    logging.basicConfig(level=logging.INFO)
    print(ask("You are DocPilot, Northwind's support assistant.", "What can you help me with?"))
```

A response object for that call looks like this (values illustrative):

```json
{
  "id": "msg_01AbC...",
  "type": "message",
  "role": "assistant",
  "model": "claude-sonnet-5-5",
  "content": [{"type": "text", "text": "I can help with IT and HR questions..."}],
  "stop_reason": "end_turn",
  "usage": {"input_tokens": 24, "output_tokens": 61}
}
```

Joining all `text` blocks (rather than taking `content[0]`) keeps the wrapper correct when responses include thinking or tool blocks.

## 4. Pitfalls
- **Ignoring `stop_reason`.** A `max_tokens` stop means a truncated answer; raise the limit or ask for shorter output.
- **Assuming `content[0]` is text.** With tools or thinking enabled, the first block may be something else. Filter by type.
- **Creating a new client per request.** You lose connection reuse; create one and share it.
- **Hard-coding API keys.** Use environment variables or a secrets manager; rotate keys if they leak.
- **Not logging request IDs and usage.** You need both for debugging, support and cost tracking.

## 5. Try It
1. Modify `ask` to accept `stop_sequences` and stop at the string `"END"`.
2. A response has `stop_reason="max_tokens"` and 800 output tokens. What are two fixes?

<details><summary>Answer</summary>

1. Add a parameter `stop_sequences: list[str] | None = None` and pass `stop_sequences=stop_sequences or []` to `messages.create`. The response then has `stop_reason="stop_sequence"` when it hits `"END"`.
2. Increase `max_tokens`, or tighten the prompt ("under 150 words") so the answer fits. For long outputs, split the task into parts.
</details>

## 6. Recall
Q: What three fields are required in an Anthropic Messages API request?
A: `model`, `max_tokens` and `messages`.

Q: What does `stop_reason="max_tokens"` mean?
A: The output hit the token limit and is probably cut off.

Q: Where does the system prompt go in the Anthropic API?
A: In the top-level `system` field.

Q: What should you log for every LLM call?
A: The request ID, model, stop reason and input and output token counts (plus prompt version).

@@ 3 | TOPIC | Multi-turn conversations and state | Storing, resending and trimming history in a stateless API | MUST
# Multi-turn conversations and state

## 1. In Simple Words
**Analogy: a doctor with no memory who reads your file each visit.** Every time you visit, the doctor remembers nothing, so the receptionist hands over your full file. Long files take longer to read, so eventually someone writes a one-page summary of the old visits and keeps only recent notes in full.

| Clinic | Conversation API |
|---|---|
| Doctor with no memory | Stateless model |
| Patient file | Message history stored by your app |
| Handing over the file | Resending messages each call |
| One-page summary of old visits | Summarised older turns |
| Filing cabinet | Your database (keyed by conversation ID) |

The API remembers nothing between calls. Your app stores the conversation, sends the relevant history each turn, and trims or summarises it as it grows.

## 2. How It Works
**Each turn:**
1. Load the conversation's messages from storage.
2. Append the new user message.
3. Call the API with the history (within budget).
4. Append the assistant reply and save.

**Storage design (backend view):**

| Table | Columns |
|---|---|
| `conversations` | id, user_id, created_at, summary, prompt_version |
| `messages` | id, conversation_id, role, content (JSON), tokens, created_at |

Store content as JSON, because messages may contain multiple blocks (text, tool use, tool results). Store token counts so trimming does not need re-counting.

**Trimming strategies:**

| Strategy | How | Trade-off |
|---|---|---|
| Sliding window | Keep the last N turns | Simple; forgets early facts |
| Token budget | Keep newest turns until a token cap | Predictable cost |
| Summary + window | Summarise older turns into a short note in the prompt | Keeps key facts; costs an extra call occasionally |
| Retrieval over history | Embed past turns, retrieve relevant ones | Good for very long sessions; more complex |

**Rules:**
- Keep `user`/`assistant` alternation valid after trimming (do not start with an assistant turn).
- Never drop a `tool_use` block without its matching `tool_result` (Phase 4 *Tool calling*); APIs reject unmatched pairs.
- For RAG apps, do not keep old retrieved documents in history; re-retrieve per turn and store only the question and answer.

## 3. Worked Example
A conversation store with token-budget trimming that keeps alternation valid.

```python
from dataclasses import dataclass, field

@dataclass
class Turn:
    role: str
    content: str
    tokens: int

@dataclass
class Conversation:
    summary: str = ""
    turns: list[Turn] = field(default_factory=list)

    def add(self, role: str, content: str) -> None:
        self.turns.append(Turn(role, content, tokens=max(1, len(content) // 4)))

    def window(self, budget: int) -> list[dict]:
        kept, used = [], 0
        for turn in reversed(self.turns):
            if used + turn.tokens > budget:
                break
            kept.insert(0, turn)
            used += turn.tokens
        while kept and kept[0].role != "user":  # API needs a user turn first
            kept.pop(0)
        return [{"role": t.role, "content": t.content} for t in kept]

conv = Conversation(summary="User is on a Windows laptop in the Dhaka office.")
conv.add("user", "My VPN keeps disconnecting every few minutes on office Wi-Fi.")
conv.add("assistant", "Try switching the GlobalConnect protocol to TCP in Settings > Advanced.")
conv.add("user", "Done, still drops.")
conv.add("assistant", "Then renew your certificate in the IT portal: Security > Certificates > Renew.")
conv.add("user", "Renewed it. Now what?")

for budget in (100, 26):
    msgs = conv.window(budget)
    print(budget, [m["role"] for m in msgs], "first:", msgs[0]["content"][:25])
```

Output:
```text
100 ['user', 'assistant', 'user', 'assistant', 'user'] first: My VPN keeps disconnectin
26 ['user'] first: Renewed it. Now what?
```

With a 26-token budget (the newest turns are estimated at 5 and 20 tokens), the window keeps the last assistant turn and the newest user turn, then drops the leading assistant turn to restore valid alternation, leaving only "Renewed it. Now what?". That question is ambiguous on its own, which is why DocPilot sends the stored summary in the system prompt and rewrites follow-ups before retrieval (see *Prompt chaining and task decomposition*). The API call then becomes `client.messages.create(..., system=SYSTEM + "\n<summary>" + conv.summary + "</summary>", messages=conv.window(3000))`.

## 4. Pitfalls
- **Assuming the API keeps sessions.** It doesn't; persist history yourself.
- **Unbounded history.** Cost grows every turn and eventually exceeds the window. Trim by tokens.
- **Breaking alternation or tool pairs when trimming.** Validate the trimmed list before sending.
- **Storing retrieved docs in history.** It bloats every later call; re-retrieve per turn.
- **Storing sensitive content forever.** Set retention policies for conversation logs (Phase 10).

## 5. Try It
1. With a budget of 40 tokens, which turns does `window` return? (Token estimates: 15, 18, 4, 20, 5 for the five turns.)
2. Why is the summary placed in the system prompt rather than as a fake user message?

<details><summary>Answer</summary>

1. Newest first: 5 (total 5), 20 (25), 4 (29); adding 18 gives 47, over 40. Kept: user "Done, still drops.", assistant renew turn, user "Renewed it". It starts with a user turn, so all three are kept.
2. The system prompt is the natural place for background context and keeps the message list a true record of the dialogue; it also avoids confusing the model about who said what.
</details>

## 6. Recall
Q: Does a chat-model API remember previous calls?
A: No; the app must store history and resend the relevant part every turn.

Q: Name three history-trimming strategies.
A: Sliding window of N turns, token-budget trimming, and summary of old turns plus a recent window.

Q: What constraint must survive trimming?
A: The message list must start with a user turn, alternate correctly, and keep tool_use and tool_result pairs together.

Q: Why not keep retrieved documents in RAG chat history?
A: They inflate every later call; re-retrieve for each new question instead.

@@ 3 | TOPIC | Streaming responses | Server-sent events, streaming in the SDK, and relaying tokens to a web client | MUST
# Streaming responses

## 1. In Simple Words
**Analogy: a live sports commentary versus a match report.** A match report arrives after the game is over. Live commentary tells you what is happening as it happens. Both describe the same match, but live commentary feels far faster.

| Sports coverage | LLM response |
|---|---|
| Match report after the final whistle | Non-streaming response after all tokens are generated |
| Live commentary | Streaming tokens as they are generated |
| Time until the first word | Time to first token (TTFT) |
| Final score at the end | Final message with usage and stop reason |

Streaming sends the response in small pieces as the model generates it. Total time is about the same, but the user sees text within a second instead of waiting for the full answer.

## 2. How It Works
**Latency anatomy:** total time ≈ TTFT (prompt processing plus queueing) + output tokens × time per token. A 400-token answer at roughly 50 to 100 tokens per second takes several seconds; streaming makes the first words appear after TTFT alone (speeds vary by model and load).

**Wire format:** streaming APIs use **server-sent events (SSE)** over HTTP. The Anthropic stream emits typed events (verify current version):

| Event | Contains |
|---|---|
| `message_start` | Message ID, model, initial usage |
| `content_block_start` | A new block (text or tool_use) begins |
| `content_block_delta` | A text chunk (`text_delta`) or partial tool JSON (`input_json_delta`) |
| `content_block_stop` | Block finished |
| `message_delta` | Final `stop_reason` and output token count |
| `message_stop` | Stream finished |
| `ping`, `error` | Keep-alive and errors |

**SDK helpers** hide most of this: `client.messages.stream(...)` gives a context manager with a `text_stream` iterator and `get_final_message()` for usage.

**Relaying to a browser:** your backend calls the model with streaming and forwards chunks to the client via SSE or WebSocket. Spring WebFlux (`Flux<ServerSentEvent<String>>`), FastAPI (`StreamingResponse`) and Node (`res.write`) all do this well.

**Design considerations:**
- **Post-processing:** validation that needs the full answer (citation checks) runs after the stream ends. Either stream and then show a warning badge, or buffer when strict validation is required.
- **Cancellation:** if the user closes the tab, abort the upstream request to stop paying for tokens.
- **Proxies and load balancers** may buffer SSE; disable buffering (for example `X-Accel-Buffering: no` on nginx) and set long idle timeouts.
- **Errors mid-stream** can arrive after a 200 status; handle the `error` event.

## 3. Worked Example
DocPilot streams answers to its web UI through a FastAPI endpoint.

```python
import anthropic
from fastapi import FastAPI
from fastapi.responses import StreamingResponse

app = FastAPI()
client = anthropic.AsyncAnthropic()
SYSTEM = "You are DocPilot, Northwind's internal support assistant. Be concise."

async def sse_answer(question: str):
    async with client.messages.stream(
        model="claude-sonnet-5-5",
        max_tokens=800,
        system=SYSTEM,
        messages=[{"role": "user", "content": question}],
    ) as stream:
        async for text in stream.text_stream:
            safe = text.replace("\n", "\\n")  # one SSE data line per chunk
            yield f"data: {safe}\n\n"
        final = await stream.get_final_message()
        yield f"event: done\ndata: {final.usage.output_tokens}\n\n"

@app.get("/ask")
async def ask(q: str):
    return StreamingResponse(
        sse_answer(q),
        media_type="text/event-stream",
        headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
    )
```

What the browser receives (illustrative):
```text
data: To renew

data:  your VPN certificate,

data:  open the IT portal...

event: done
data: 87
```

A browser client reads it with `new EventSource("/ask?q=...")`, appending each `data` chunk to the answer and closing the connection on the `done` event. When the client disconnects, the framework cancels the generator, which exits the `async with` block and closes the upstream stream.

## 4. Pitfalls
- **Buffering proxies.** Nginx or API gateways can hold the whole stream; disable buffering and test end to end.
- **Not cancelling upstream on disconnect.** You keep paying for tokens nobody reads.
- **Running full-answer validation per chunk.** Validate after the stream completes, or buffer if validation must block display.
- **Forgetting mid-stream errors.** A 200 response can still end with an error event; show a retry option.
- **Newlines in SSE data.** A raw newline ends the data line; escape or split into multiple `data:` lines.

## 5. Try It
1. A model has 0.8 s TTFT and generates 60 tokens per second. How long until a 300-token answer is complete, and when does the user see the first word with streaming?
2. Why might DocPilot buffer instead of stream for an "HR policy" answer?

<details><summary>Answer</summary>

1. Total ≈ 0.8 + 300/60 = 5.8 seconds. With streaming, the first words appear after about 0.8 seconds.
2. If the answer must pass a strict check (for example, every claim must cite a policy section) before display, buffering lets you validate and retry before the user sees anything.
</details>

## 6. Recall
Q: What does streaming improve: total latency or perceived latency?
A: Mainly perceived latency: users see the first tokens after the time to first token rather than after the full answer.

Q: What protocol do LLM streaming APIs typically use?
A: Server-sent events (SSE) over HTTP.

Q: Which SDK helper gives you just the streamed text in Python?
A: `client.messages.stream(...)` with its `text_stream` iterator.

Q: Why cancel the upstream request when a client disconnects?
A: Otherwise the model keeps generating and you pay for tokens nobody sees.

@@ 2 | MODULE | Structured output and tools | JSON schemas for machine-readable output, and letting the model call your functions | MUST
# Structured output and tools

Free text is fine for humans; code needs structure. This section covers the two features that turn an LLM into a component your backend can rely on.

**Structured output** makes the model return JSON that matches a schema, so you can deserialise it into a Pydantic model or a Java record instead of parsing prose. **Tool calling** (also called function calling) lets the model say "call `search_docs` with these arguments", your code runs the function, and you send the result back. Tool calling is the foundation of agents (Phase 7) and of MCP. Both features use JSON Schema, which you likely already know from OpenAPI specs.

@@ 3 | TOPIC | Structured output with JSON schemas | Getting reliable JSON: schemas, forced tool use, native JSON modes and validation | MUST
# Structured output with JSON schemas

## 1. In Simple Words
**Analogy: a paper form versus a blank sheet.** Ask people to "write down your details" on a blank sheet and you get a hundred formats. Hand them a form with labelled boxes, checkboxes and "date: DD/MM/YYYY", and every answer can be typed straight into a database.

| Paper form | Structured output |
|---|---|
| Labelled boxes | JSON properties |
| Checkboxes with fixed options | `enum` values |
| "Required" asterisks | `required` fields |
| Clerk who rejects incomplete forms | Validation in code (Pydantic, Jackson) |

Structured output means asking the model for JSON that fits a schema you define, then validating it. Modern APIs can enforce the schema during generation, which makes parsing failures rare.

## 2. How It Works
**Three approaches, weakest to strongest:**

| Approach | How | Reliability |
|---|---|---|
| Prompt only | "Respond with JSON like {...}" | Usually works; sometimes adds prose or breaks syntax |
| Forced tool use | Define one tool whose `input_schema` is your schema and force the model to call it | High; arguments arrive as parsed JSON |
| Native structured output | Pass a JSON schema in a response-format parameter; the provider constrains decoding to the schema | Highest; schema-valid by construction (supported schema features vary) |

Native options (verify current version for exact parameter names):
- OpenAI-style APIs: `response_format={"type": "json_schema", "json_schema": {"name": ..., "schema": ..., "strict": True}}`.
- Anthropic: native structured outputs with a JSON schema parameter on recent models; forced tool use works on all tool-capable models.

**Design good schemas:**
- Use `enum` for categories; never let the model invent label spellings.
- Mark fields `required`; allow `null` explicitly for "unknown" rather than letting the model guess.
- Add `description` to each property; the model reads them.
- Keep nesting shallow and field names self-explanatory.
- Put a free-text `reasoning` field **before** the decision field if you want reasoning first (order influences generation).

**Always validate anyway.** Schema-valid does not mean correct: a valid `"team": "IT"` can still be the wrong team. Validate types with Pydantic, then apply business rules.

## 3. Worked Example
DocPilot triages each question into a structured ticket. Using forced tool use with a Pydantic model as the source of the schema:

```python
from typing import Literal
import anthropic
from pydantic import BaseModel, Field

class Triage(BaseModel):
    team: Literal["IT", "HR", "Finance", "Facilities", "Other"]
    urgency: Literal["low", "normal", "high"]
    summary: str = Field(description="One sentence, under 20 words")
    ticket_id: str | None = Field(description="Ticket ID like NW-12345 if mentioned, else null")

TRIAGE_TOOL = {
    "name": "record_triage",
    "description": "Record the triage decision for an employee question.",
    "input_schema": Triage.model_json_schema(),
}

client = anthropic.Anthropic()

def triage(question: str) -> Triage:
    response = client.messages.create(
        model="claude-sonnet-5-5",
        max_tokens=300,
        tools=[TRIAGE_TOOL],
        tool_choice={"type": "tool", "name": "record_triage"},  # force this tool
        messages=[{"role": "user", "content": f"Triage this employee question:\n{question}"}],
    )
    tool_block = next(b for b in response.content if b.type == "tool_use")
    return Triage.model_validate(tool_block.input)  # raises ValidationError if wrong

if __name__ == "__main__":
    result = triage("Payroll didn't arrive this month and rent is due tomorrow. Ref NW-10342.")
    print(result.model_dump())
```

Expected shape of the result (the exact summary wording varies):
```json
{"team": "Finance", "urgency": "high", "summary": "Employee's salary was not paid this month.", "ticket_id": "NW-10342"}
```

The Pydantic model is the single source of truth: it generates the JSON Schema sent to the API and validates what comes back. In Java, a record plus a JSON Schema generator and Jackson plays the same role.

## 4. Pitfalls
- **Parsing JSON out of prose with regex.** Use forced tools or native structured output.
- **Free-text categories.** Without `enum`, you get "IT", "it", "Tech support". Constrain them.
- **No "unknown" option.** Without nullable fields or an "Other" value, the model invents values.
- **Trusting schema-valid output as correct.** Validate business rules and measure accuracy with evals.
- **Huge, deeply nested schemas.** They increase errors and tokens; split into steps if needed.

## 5. Try It
1. Add a `language` field restricted to "en", "bn" or "other".
2. Why include `ticket_id: str | None` rather than `ticket_id: str`?

<details><summary>Answer</summary>

1. `language: Literal["en", "bn", "other"]`. Pydantic adds it to the schema as an enum and to `required`.
2. Most questions have no ticket ID. A required string would push the model to invent one; a nullable field gives it a valid way to say "none".
</details>

## 6. Recall
Q: What are three ways to get structured output from an LLM?
A: Prompting for JSON, forcing a tool call whose input schema is your schema, and native schema-constrained output modes.

Q: Why use `enum` in output schemas?
A: It restricts categories to exact allowed values so the model cannot invent spellings or labels.

Q: How do you force the Anthropic API to call a specific tool?
A: Set `tool_choice={"type": "tool", "name": "<tool name>"}`.

Q: Does schema-valid output mean the content is correct?
A: No; it guarantees shape, not truth, so validate business rules and run evals.

@@ 3 | TOPIC | Tool and function calling | Defining tools, the tool-use round trip, parallel calls and error handling | MUST
# Tool and function calling

## 1. In Simple Words
**Analogy: a manager with an assistant who can make phone calls.** The manager (the model) can't leave the office, but knows which colleagues to call for what. They write a note: "Call Finance, ask for invoice 123's status." The assistant (your code) makes the call and reports back. The manager then writes the final reply.

| Office | Tool calling |
|---|---|
| Phone directory with job descriptions | Tool definitions (name, description, input schema) |
| Manager's note | `tool_use` block with arguments |
| Assistant making the call | Your code executing the function |
| Report back | `tool_result` block |
| Final reply | The model's text answer |

The model never runs code itself. It asks your application to run a named function with JSON arguments; you execute it and send back the result.

## 2. How It Works
**The round trip:**
1. You send messages plus `tools` (each with `name`, `description`, `input_schema`).
2. The model replies with `stop_reason="tool_use"` and one or more `tool_use` blocks (`id`, `name`, `input`).
3. Your code runs each function.
4. You send a new `user` message containing `tool_result` blocks, each with the matching `tool_use_id`.
5. The model continues: either another tool call or a final text answer.

**`tool_choice` options** (Anthropic; verify current version): `auto` (model decides), `any` (must call some tool), `tool` (must call a named one), `none`.

**Writing tool definitions:**
- The description is a prompt: say what the tool does, when to use it, and what it returns.
- Use precise schemas with enums and required fields.
- Return compact, relevant results (not a 2 MB JSON dump).
- Return errors as results with `is_error: true` and a helpful message, so the model can recover.

**Parallel tool calls:** the model may request several tools in one turn (for example, look up two tickets). Run them concurrently and return all results in one message.

**Security:** tool arguments come from the model, which may be influenced by user input or documents. Validate arguments, enforce the user's permissions in your code, and require confirmation for actions with side effects (Phase 7 *Guardrails*).

## 3. Worked Example
DocPilot gets a `get_ticket_status` tool. The loop runs until the model stops asking for tools.

```python
import json
import anthropic

client = anthropic.Anthropic()
TICKETS = {"NW-10342": {"status": "In progress", "owner": "IT Network", "updated": "2026-11-28"}}

TOOLS = [{
    "name": "get_ticket_status",
    "description": "Look up the current status of a Northwind service-desk ticket by ID (format NW-12345).",
    "input_schema": {
        "type": "object",
        "properties": {"ticket_id": {"type": "string", "pattern": "^NW-[0-9]{5}$"}},
        "required": ["ticket_id"],
    },
}]

def run_tool(name: str, args: dict) -> tuple[str, bool]:
    if name == "get_ticket_status":
        ticket = TICKETS.get(args["ticket_id"])
        if ticket is None:
            return f"No ticket found with ID {args['ticket_id']}.", True
        return json.dumps(ticket), False
    return f"Unknown tool {name}", True

def chat(question: str, max_rounds: int = 5) -> str:
    messages = [{"role": "user", "content": question}]
    for _ in range(max_rounds):
        response = client.messages.create(
            model="claude-sonnet-5-5", max_tokens=600, tools=TOOLS, messages=messages,
        )
        if response.stop_reason != "tool_use":
            return "".join(b.text for b in response.content if b.type == "text")
        messages.append({"role": "assistant", "content": response.content})
        results = []
        for block in response.content:
            if block.type == "tool_use":
                output, is_error = run_tool(block.name, block.input)
                results.append({"type": "tool_result", "tool_use_id": block.id,
                                "content": output, "is_error": is_error})
        messages.append({"role": "user", "content": results})
    return "Sorry, I couldn't finish that request."

if __name__ == "__main__":
    print(chat("What's happening with ticket NW-10342?"))
```

The message list after one round trip:
```text
user:      What's happening with ticket NW-10342?
assistant: [tool_use id=toolu_01.. name=get_ticket_status input={"ticket_id": "NW-10342"}]
user:      [tool_result tool_use_id=toolu_01.. content={"status": "In progress", ...}]
assistant: Ticket NW-10342 is in progress with the IT Network team (last updated 28 Nov 2026).
```

Note the `max_rounds` cap: it stops runaway loops. The SDKs also offer a higher-level tool runner that automates this loop (verify current version).

## 4. Pitfalls
- **Vague tool descriptions.** The model picks tools by description; be specific about purpose and inputs.
- **Mismatched `tool_use_id`s or missing results.** Every `tool_use` must get a `tool_result` in the next user message.
- **Throwing exceptions instead of returning errors.** Return an error result so the model can retry or explain.
- **Trusting arguments.** Validate them and enforce authorisation server-side; the model is not an auth layer.
- **No loop limit.** Cap rounds and total tokens per request.

## 5. Try It
1. What does the model receive if the user asks about `NW-99999`?
2. Add a second tool, `search_docs(query: str)`, to `TOOLS`. What should its description say?

<details><summary>Answer</summary>

1. A `tool_result` with content "No ticket found with ID NW-99999." and `is_error: true`; the model should tell the user it couldn't find that ticket.
2. Something like: "Search Northwind's internal IT and HR documentation. Use for how-to and policy questions. Returns up to 5 relevant passages with their IDs."
</details>

## 6. Recall
Q: Does the model execute tools itself?
A: No; it returns a tool_use request and your code executes the function and returns a tool_result.

Q: What links a tool_result to its request?
A: The `tool_use_id`, which must match the `id` of the tool_use block.

Q: How should a tool report a failure?
A: Return a tool_result with a helpful error message and `is_error: true`, so the model can recover.

Q: Why cap the number of tool rounds?
A: To prevent runaway loops that waste tokens and time.

@@ 2 | MODULE | Cost, latency and reliability | Token economics, retries and rate limits, and calling LLMs from Spring Boot | MUST
# Cost, latency and reliability

An LLM feature that is accurate but costs $2 per request, takes 30 seconds, or fails every time the provider has a busy hour will not survive production. This section covers the operational side of calling models.

**Token accounting** shows how to estimate and track cost, and how to choose a model tier per task. **Retries, timeouts and rate limits** applies patterns you know from other HTTP services (backoff with jitter, circuit breakers, concurrency limits) to LLM APIs, with their specific error codes. Finally, **Java and Spring Boot** shows how to call models from the stack you already use, with Spring AI's `ChatClient` and the official Java SDK.

@@ 3 | TOPIC | Token accounting, cost and model selection | Estimating per-request cost, tracking spend and matching model tiers to tasks | MUST
# Token accounting, cost and model selection

## 1. In Simple Words
**Analogy: a taxi meter.** A taxi charges a fixed rate per kilometre, plus a different rate while idling, and a luxury car costs more per kilometre than a compact one. To budget, you estimate distance, pick the car the trip needs, and check the meter afterwards.

| Taxi | LLM cost |
|---|---|
| Kilometres driven | Tokens processed |
| Pick-up distance vs ride distance (different rates) | Input tokens vs output tokens (output usually costs more) |
| Luxury vs compact car | Large vs small model tier |
| Meter readout | `usage` in every response |
| Monthly expense report | Cost dashboard per feature and user |

Cost per request = input tokens × input price + output tokens × output price. Model choice, prompt size and answer length are the three levers.

## 2. How It Works
**Formula:** `cost = in_tokens × in_price/1e6 + out_tokens × out_price/1e6`, with prices quoted per million tokens. Discounts can apply for cached input, batch processing and committed use; extra charges can apply for long-context requests and some tools (verify current version of your provider's price list).

**Where tokens come from in a RAG request:**

| Part | Typical size | Lever |
|---|---|---|
| System prompt + examples | 500 to 3,000 | Trim; cache |
| Tool definitions | 100 to 500 per tool | Only send relevant tools |
| Retrieved chunks | 1,000 to 8,000 | Fewer, better chunks (reranking) |
| History | 0 to 5,000 | Trim, summarise |
| Output | 100 to 1,000 | Ask for concise answers; set `max_tokens` |
| Thinking tokens | 0 to many thousands | Enable only where it helps |

**Model selection strategy:**
1. Build the eval set first (Phase 8).
2. Start with a capable mid-tier model; confirm quality.
3. Try a smaller model for each step; keep it where eval scores hold.
4. Use the largest model only where it measurably wins (hard reasoning, complex agents).
5. Re-evaluate when providers release new models; prices and quality shift often.

**Routing:** send easy questions to a small model and hard ones to a larger model, decided by a classifier or rules. Measure that the router itself isn't losing quality.

**Track spend:** log tokens per request with feature, user/team and model; aggregate daily; alert on anomalies (a loop bug can burn a month's budget in hours). Set provider-side spend limits too.

## 3. Worked Example
Estimate DocPilot's monthly cost and compare two designs. Prices below are **illustrative placeholders** (not real list prices): large model $15/$75, mid $3/$15, small $1/$5 per million input/output tokens.

```python
PRICES = {  # (input, output) USD per million tokens; illustrative only
    "large": (15.0, 75.0),
    "mid": (3.0, 15.0),
    "small": (1.0, 5.0),
}

def cost(model: str, tokens_in: int, tokens_out: int) -> float:
    p_in, p_out = PRICES[model]
    return tokens_in * p_in / 1e6 + tokens_out * p_out / 1e6

requests_per_month = 3_000 * 22  # 3,000 questions a day, 22 working days

# Design A: every question -> mid model, 6,000 tokens in, 300 out
a = cost("mid", 6_000, 300)

# Design B: small-model rewrite (400 in / 30 out) + mid answer with reranked context (3,500 in / 300 out)
b = cost("small", 400, 30) + cost("mid", 3_500, 300)

for name, per_request in (("A", a), ("B", b)):
    print(f"design {name}: ${per_request:.5f}/request, ${per_request * requests_per_month:,.2f}/month")
print(f"same as A on the large model: ${cost('large', 6_000, 300) * requests_per_month:,.2f}/month")
```

Output:
```text
design A: $0.02250/request, $1,485.00/month
design B: $0.01555/request, $1,026.30/month
same as A on the large model: $7,425.00/month
```

Cutting retrieved context from 6,000 to 3,500 tokens (via reranking) saves about a third, even after adding a rewrite step. Using the largest model everywhere costs five times design A; it must earn that in eval scores.

## 4. Pitfalls
- **Ignoring output pricing.** Output often costs several times input; verbose answers and thinking tokens add up.
- **Estimating from a single request.** Use real traffic distributions; long-tail requests (huge pastes) dominate cost.
- **Choosing a model by benchmark headlines.** Your eval set decides; small models often suffice for narrow steps.
- **No per-feature attribution.** Tag every request so you know which feature or team spends what.
- **No spend alerts.** A retry or agent loop bug can be very expensive; set budgets and alerts.

## 5. Try It
1. Recompute design A if answers are limited to 150 output tokens.
2. Design C routes 70% of questions to the small model (6,000 in / 300 out) and 30% to mid. What is the monthly cost?

<details><summary>Answer</summary>

1. 6,000 × 3/1e6 + 150 × 15/1e6 = 0.018 + 0.00225 = $0.02025 per request, about $1,336.50 per month.
2. Small: 0.006 + 0.0015 = $0.0075; mid: $0.0225. Blend = 0.7 × 0.0075 + 0.3 × 0.0225 = $0.012 per request, about $792 per month, if the small model's quality holds for that 70%.
</details>

## 6. Recall
Q: How do you compute the cost of one LLM request?
A: Input tokens times input price plus output tokens times output price, with prices usually quoted per million tokens.

Q: Which is usually more expensive per token, input or output?
A: Output tokens are usually priced higher than input tokens.

Q: What is model routing?
A: Sending each request to the cheapest model tier that handles it well, based on rules or a classifier.

Q: What should you tag on every request for cost tracking?
A: Feature, user or team, model ID and token counts.

@@ 3 | TOPIC | Retries, timeouts and rate limits | Handling 429, 529 and 5xx errors with backoff, jitter, limits and fallbacks | MUST
# Retries, timeouts and rate limits

## 1. In Simple Words
**Analogy: calling a busy helpline.** When the line is busy, you don't redial every second (that makes it worse for everyone). You wait a bit, then a bit longer, and you don't all redial at the same moment. If it's down for an hour, you try a different number or leave a message.

| Helpline | LLM API |
|---|---|
| Busy tone | 429 rate limit or 529 overloaded |
| "Please call back in 30 seconds" | `retry-after` header |
| Waiting longer each time | Exponential backoff |
| Not redialling at the same second as everyone else | Jitter |
| Trying another number | Fallback model or provider |
| Hanging up after 10 minutes on hold | Timeout |

LLM APIs fail in predictable ways: rate limits, overload and transient server errors. Retry the retryable ones with exponential backoff and jitter, set timeouts, limit concurrency, and plan a fallback.

## 2. How It Works
**Error types (Anthropic API; others are similar, verify current version):**

| Status | Meaning | Retry? |
|---|---|---|
| 400 | Invalid request (bad schema, too many tokens) | No: fix the request |
| 401 / 403 | Auth or permission problem | No |
| 404 | Unknown model or endpoint | No |
| 413 | Request too large | No: shrink it |
| 429 | Rate limit exceeded (requests or tokens per minute) | Yes, honour `retry-after` |
| 500 | Server error | Yes, with backoff |
| 529 | Overloaded | Yes, with backoff; consider fallback |
| Connection errors / timeouts | Network issue | Yes, if the call is idempotent from your side |

**Rate limits** are usually expressed as requests per minute and input/output tokens per minute, per organisation and model tier. Response headers report remaining capacity (verify current version).

**Exponential backoff with full jitter:** `sleep = random(0, min(cap, base × 2^attempt))`. Jitter spreads retries so many clients don't retry in sync.

**SDK built-ins:** the Anthropic SDK retries some errors automatically (`max_retries`, default 2) and has a configurable `timeout`. Set both explicitly per use case.

**Timeouts:** LLM calls can legitimately take a long time (long outputs, thinking). Prefer streaming for long generations, and set timeouts per endpoint: tight for a 5-token classifier, generous for a long report.

**Protecting the system:**
- **Concurrency limit** (semaphore or bulkhead) so a traffic spike doesn't turn into a wall of 429s.
- **Token-aware queue** for batch jobs, pacing to stay under tokens-per-minute.
- **Circuit breaker:** after repeated failures, stop calling for a cool-down and serve a fallback.
- **Fallbacks:** a smaller model, another region or provider, a cached answer, or a graceful "DocPilot is busy, try again".
- **Idempotency in your own system:** if a retried call triggers side effects (creating a ticket), deduplicate with an idempotency key.

## 3. Worked Example
A retry wrapper with full jitter, tested against a fake flaky API so it runs offline.

```python
import random

class RetryableError(Exception):
    def __init__(self, status: int, retry_after: float | None = None):
        super().__init__(f"status {status}")
        self.status = status
        self.retry_after = retry_after

def call_with_retries(fn, *, max_attempts=5, base=0.5, cap=8.0, sleep=None, rng=random.Random(42)):
    sleep = sleep or (lambda s: None)
    for attempt in range(max_attempts):
        try:
            return fn()
        except RetryableError as err:
            if attempt == max_attempts - 1:
                raise
            delay = err.retry_after if err.retry_after else rng.uniform(0, min(cap, base * 2 ** attempt))
            print(f"attempt {attempt + 1} failed ({err}); sleeping {delay:.2f}s")
            sleep(delay)

failures = iter([RetryableError(529), RetryableError(429, retry_after=2.0), RetryableError(500)])

def flaky_api():
    error = next(failures, None)
    if error:
        raise error
    return "DocPilot answer"

print(call_with_retries(flaky_api))
```

Output:
```text
attempt 1 failed (status 529); sleeping 0.32s
attempt 2 failed (status 429); sleeping 2.00s
attempt 3 failed (status 500); sleeping 0.05s
DocPilot answer
```

The 429 honours `retry-after` exactly; the others use a random delay up to `0.5 × 2^attempt`. In production you would pass `time.sleep` and use the SDK's typed errors, configured like this:

```python
import anthropic

client = anthropic.Anthropic(max_retries=3, timeout=30.0)
fast_client = client.with_options(timeout=5.0, max_retries=1)  # for quick classification calls

try:
    reply = fast_client.messages.create(
        model="claude-sonnet-5-5", max_tokens=5,
        messages=[{"role": "user", "content": "Route: 'printer jammed'. Answer IT or Facilities."}],
    )
except anthropic.RateLimitError:
    reply = None  # queue for later or fall back
except anthropic.APIStatusError as err:
    print("API error", err.status_code)
    reply = None
except anthropic.APIConnectionError:
    reply = None
```

## 4. Pitfalls
- **Retrying 400-class errors.** They will fail again; fix the request and alert.
- **Retries without jitter.** Synchronised retries cause thundering herds.
- **Stacked retries.** SDK retries × your retries × gateway retries can multiply into dozens of attempts. Retry at one layer.
- **One global timeout.** A 60 s timeout on a 5-token classifier hides outages; tune per call type.
- **Retrying non-idempotent side effects.** Use idempotency keys when a retry could create duplicate tickets or emails.

## 5. Try It
1. With `base=0.5` and `cap=8`, what is the maximum delay for attempts 0 to 5?
2. DocPilot runs a nightly job that re-embeds 200,000 chunks. How do you avoid 429s?

<details><summary>Answer</summary>

1. 0.5, 1, 2, 4, 8, 8 seconds (capped at 8).
2. Pace requests below the tokens-per-minute limit with a token-bucket limiter, batch inputs per request, use a bounded worker pool, and retry 429s with backoff. Use a batch API if one is available.
</details>

## 6. Recall
Q: Which LLM API errors should be retried?
A: Rate limits (429), overload (529), server errors (5xx) and connection errors; not 4xx request errors like 400 or 401.

Q: What is full jitter?
A: Sleeping a random time between zero and the exponential backoff ceiling, so clients don't retry in sync.

Q: Why avoid retrying at several layers?
A: The retries multiply, causing many attempts and long delays during outages.

Q: Name two fallbacks when the primary model is unavailable.
A: A smaller or alternative model or provider, or a cached answer or graceful busy message.

@@ 3 | TOPIC | Calling LLMs from Java and Spring Boot | Spring AI ChatClient, structured entities, tools, and the official Java SDK | SHOULD
# Calling LLMs from Java and Spring Boot

## 1. In Simple Words
**Analogy: a universal power adapter.** Your laptop works in any country if you carry an adapter: same laptop, different wall sockets. Spring AI is that adapter: your service code talks to one `ChatClient` interface, and a starter plugs it into Anthropic, OpenAI, a local model or others.

| Travel adapter | Spring AI |
|---|---|
| Your laptop | Your service code |
| Adapter body | `ChatClient` and `VectorStore` abstractions |
| Country-specific plug | Provider starter (Anthropic, OpenAI, Ollama...) |
| Swapping plugs without rewiring | Changing provider via dependency and config |

In the Java world you have two main options: **Spring AI**, which brings familiar Spring patterns (auto-configuration, beans, advisors) to LLMs, and the provider's **official Java SDK** for direct, full-featured access.

## 2. How It Works
**Spring AI (1.x; verify current version):**
- Add a model starter (for Anthropic, `spring-ai-starter-model-anthropic`) via the Spring AI BOM.
- Configure in `application.yml`: API key (from an environment variable), model ID, default options.
- Inject `ChatClient.Builder`, set defaults (system prompt, advisors), build a `ChatClient` bean.

**Fluent API:**

| Call | Purpose |
|---|---|
| `chatClient.prompt().system(..).user(..).call().content()` | Plain text answer |
| `.call().entity(MyRecord.class)` | Structured output mapped to a record |
| `.stream().content()` | `Flux<String>` of streamed tokens |
| `.tools(new TicketTools())` | Expose `@Tool`-annotated methods for tool calling |
| `.advisors(...)` | Cross-cutting behaviour: chat memory, RAG retrieval, logging |

**Other Spring AI pieces:** `EmbeddingModel`, `VectorStore` (pgvector, Redis, and others) with `similaritySearch`, document readers and splitters for ingestion, and observability via Micrometer.

**Official Anthropic Java SDK:** builder-style requests (`MessageCreateParams.builder()...`), sync and async clients, streaming and full access to new API features soon after release. Good when you need provider-specific features Spring AI doesn't expose yet.

**When to choose which:**

| Need | Choose |
|---|---|
| Spring Boot app, portability, RAG building blocks | Spring AI |
| Latest provider features, minimal abstraction | Official SDK |
| Heavy ML/RAG experimentation | Often a Python service, called from Java over HTTP |

## 3. Worked Example
DocPilot's Java gateway answers simple questions and triages tickets, using Spring AI.

```yaml
# application.yml
spring:
  ai:
    anthropic:
      api-key: ${ANTHROPIC_API_KEY}
      chat:
        options:
          model: claude-sonnet-5-5
          max-tokens: 800
          temperature: 0.2
```

```java
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

record Triage(String team, String urgency, String summary) {}

class TicketTools {
    @Tool(description = "Get the status of a Northwind ticket by ID, format NW-12345")
    String ticketStatus(String ticketId) {
        return "NW-10342".equals(ticketId) ? "In progress, owner IT Network" : "Not found";
    }
}

@Service
class DocPilotService {
    private final ChatClient chat;

    DocPilotService(ChatClient.Builder builder) {
        this.chat = builder
                .defaultSystem("You are DocPilot, Northwind's internal support assistant. Be concise.")
                .build();
    }

    String answer(String question) {
        return chat.prompt().user(question).tools(new TicketTools()).call().content();
    }

    Triage triage(String question) {
        return chat.prompt()
                .user(u -> u.text("Triage this question. Team is one of IT, HR, Finance, Facilities, Other. "
                        + "Urgency is low, normal or high. Question: {q}").param("q", question))
                .call()
                .entity(Triage.class);
    }

    Flux<String> stream(String question) {
        return chat.prompt().user(question).stream().content();
    }
}
```

A controller can return `stream(question)` from a WebFlux endpoint with `produces = MediaType.TEXT_EVENT_STREAM_VALUE` to stream tokens to the browser. `entity(Triage.class)` asks the model for JSON matching the record and deserialises it with Jackson; still validate the values (for example, reject a team outside the allowed set).

## 4. Pitfalls
- **Assuming abstractions expose everything.** New provider features (caching controls, citations, thinking) may lag in Spring AI; drop to the SDK when needed.
- **Pinning to milestone versions.** Spring AI's API changed significantly before 1.0; use a GA release and read the upgrade notes (verify current version).
- **Blocking calls on reactive threads.** Use `.stream()` in WebFlux, or run `.call()` on a bounded executor or virtual threads.
- **Skipping validation of `entity()` results.** Records give shape, not correctness.
- **Secrets in `application.yml`.** Reference environment variables or a secret store.

## 5. Try It
1. Change `Triage` so `urgency` is an enum `Urgency { LOW, NORMAL, HIGH }`. What else should you check?
2. When would you put DocPilot's RAG logic in a Python service instead of Spring?

<details><summary>Answer</summary>

1. Jackson maps the enum, but check case handling (the model may output "high"); configure case-insensitive enum parsing or state the exact values in the prompt, and handle mapping failures with a retry.
2. When the team iterates heavily on retrieval, rerankers and eval tooling, which are most mature in Python. Spring can remain the authenticated API gateway calling the Python service.
</details>

## 6. Recall
Q: What is Spring AI's main entry point for chat models?
A: The `ChatClient`, built from an injected `ChatClient.Builder`.

Q: How do you get structured output in Spring AI?
A: Call `.call().entity(MyRecord.class)` to have the response mapped to a Java type.

Q: How do you expose a Java method as a tool in Spring AI?
A: Annotate it with `@Tool(description = ...)` and pass the object to `.tools(...)`.

Q: When should you use the official Java SDK instead of Spring AI?
A: When you need provider-specific or newly released features, or want minimal abstraction.
