@@ 1 | MODULE | Phase 6 - Enterprise Integration Patterns | How the ERP talks to banks, apps, partners and other systems reliably | MUST
# Phase 6: Enterprise Integration Patterns

No ERP lives alone. Meghna Foods has a field-sales Android app, bank portals, a biometric attendance device, an e-commerce shop, the tax authority's portal, and customs documents for exports. Each connection can fail, duplicate messages or drift out of sync. Integration architecture is the discipline of making those connections predictable.

```mermaid
flowchart LR
    A["Integration styles"] --> B["Sync and async"]
    B --> C["Platforms and APIs"]
    C --> D["Events and outbox"]
    D --> E["Reliability and monitoring"]
```

**Prerequisites:** Phases 1 to 3. Basic knowledge of REST and message queues helps.

@@ 2 | MODULE | Styles and platforms | Four basic ways to connect systems and the tools that carry them | MUST
# Styles and platforms

**Shared analogy: ways to send a message across a city.** You can leave a parcel at a depot for later pickup (file transfer), phone someone and wait for the answer (synchronous call), post a letter and carry on (messaging), or put up a notice board everyone can read (shared database). Each fits different needs.

@@ 3 | TOPIC | Integration Styles and Classic Patterns | File transfer, shared database, remote call and messaging; core enterprise integration patterns | MUST
# Integration Styles and Classic Patterns

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Four ways for two shops to coordinate: swap order books at the end of the day (file), read the same notice board (shared database), phone each other (remote call), or drop notes in each other's letterbox (messaging). The patterns describe which to use when, and what to do when a letter goes missing.

## 2. How It Works
**The four styles:**

| Style | How | Good for | Risk |
|---|---|---|---|
| File transfer | CSV, XML or JSON files exchanged on schedule | Banks, batch, legacy | Latency, format drift, partial files |
| Shared database | Systems read and write the same tables | Very tight coupling | Breaks encapsulation, locks, upgrades |
| Remote procedure / API | Call a function or REST endpoint | Immediate answer, queries | Availability coupling |
| Messaging | Send messages through a broker or queue | Decoupling, reliability | Operational complexity, ordering |

**Frequently used patterns** (names from the enterprise integration pattern vocabulary):
- **Message channel and endpoint**: the pipe and the connection points.
- **Message translator**: converts one format to another (ERP XML to bank file).
- **Canonical data model**: one common format in the middle, to avoid N times N translations.
- **Content-based router**: sends a message to different destinations depending on content.
- **Splitter and aggregator**: break a batch into items and combine replies.
- **Publish-subscribe**: one producer, many consumers.
- **Message filter and enricher**: drop or add data.
- **Dead-letter queue**: where bad messages go for inspection.
- **Request-reply and correlation ID**: match answers to questions.

**Point-to-point versus hub.** With 6 systems, point-to-point may need up to $\frac{n(n-1)}{2} = 15$ connections; a hub needs 6. This is the main argument for a middleware or integration platform, although it becomes a single point of failure and a team bottleneck if mismanaged.

```mermaid
flowchart LR
    A["Field-sales app"] --> H["Integration hub"]
    B["E-commerce"] --> H
    C["Banks"] --> H
    D["Attendance device"] --> H
    H --> ERP["ERP"]
    H --> TAX["Tax portal"]
```

## 3. Worked Example
Meghna Foods interface inventory with the chosen style:

| Interface | Direction | Style | Reason |
|---|---|---|---|
| Field-sales orders | App to ERP | API with queue on app side | Offline capture, retry |
| Bank statements | Bank to ERP | File (MT940 or CSV; verify formats) | Bank supports files |
| Salary payments | ERP to bank | File | Bank requires file |
| Attendance | Device to HR | File or API each hour | Device limitation |
| E-commerce stock | ERP to shop | API / messaging | Near real-time |
| Tax return data | ERP to portal | File upload or API (verify portal support) | Government interface |

Count for a hub design: 6 external systems, 6 connections to the hub, against up to 15 point-to-point pairs. For six systems the hub requires 6 adapters; with eight systems, 8 versus 28.

## 4. Pitfalls
- **Shared database integration.** Hidden coupling; use APIs or messages.
- **Everything real-time.** Real-time costs more; use batch where hours of delay are acceptable.
- **No canonical model.** Each translation is custom; define core business objects.
- **Ignoring the receiving system's availability.** Use queues so the sender continues.
- **Interfaces without an owner.** Assign a business and a technical owner per interface.

## 5. Try It
Choose a style for each: daily exchange rates to ERP, payment approval from a mobile app, nightly export to a data warehouse.

<details><summary>Answer</summary>

Rates: API pull on a schedule or file; payment approval: synchronous API; warehouse: file or change-data-capture batch.
</details>

## 6. Recall
Q: What are the four classic integration styles?
A: File transfer, shared database, remote procedure or API, and messaging.

Q: What does a canonical data model avoid?
A: Many pairwise format translations between systems.

Q: What is a dead-letter queue?
A: A holding place for messages that could not be processed, for inspection and replay.

Q: How many point-to-point links could 8 systems need?
A: 8 x 7 / 2 = 28.

@@ 3 | TOPIC | Synchronous versus Asynchronous Integration and API Design | When to wait for an answer, REST, webhooks and versioning | MUST
# Synchronous versus Asynchronous Integration and API Design

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Ordering at a counter and waiting for your coffee is synchronous. Dropping an order in a drive-through box and getting a text when it is ready is asynchronous. The first is simple but blocks you; the second frees you but needs a notification path.

## 2. How It Works
**Synchronous (request-response):** caller waits. Best for quick queries and user-facing validation (price check, credit check, tax ID validation). Chain of calls multiplies latency and failure risk: if each of 3 services has 99.9 percent availability, the chain has about 99.7 percent.

$$A_{\text{chain}} = \prod_i A_i$$

**Asynchronous:** caller sends a message and continues; the result arrives later by callback, polling or event. Best for long operations (posting thousands of lines), flaky networks and bursts.

| Aspect | Sync | Async |
|---|---|---|
| Coupling | Tight in time | Loose in time |
| Complexity | Low | Higher: ordering, duplicates, status |
| User feedback | Immediate | Later status or notification |
| Failure | Caller sees error | Retry and dead letters |

**REST API design basics:**
- Resources as nouns (`/sales-orders/123`), verbs by HTTP method.
- Idempotency: PUT and DELETE are idempotent; POST needs an idempotency key.
- Standard status codes (200, 201, 400, 401, 404, 409, 429, 5xx).
- Pagination, filtering, consistent error body.
- **Versioning**: `/v1/`, additive changes only within a version, deprecation notice.
- Authentication: OAuth 2.0 or API keys with scopes, TLS everywhere; rate limits.

**Webhooks** push events to an endpoint; the receiver must verify a signature and respond quickly, then process asynchronously.

**Bulk versus chatty:** one batch call of 500 lines beats 500 calls of one line.

```mermaid
sequenceDiagram
    participant App as Field-sales app
    participant GW as API gateway
    participant ERP as ERP
    App->>GW: POST /v1/sales-orders (Idempotency-Key)
    GW->>ERP: Forward authenticated request
    ERP-->>GW: 202 Accepted, order id
    GW-->>App: 202 Accepted
    ERP-->>App: Webhook: order confirmed
```

## 3. Worked Example
Availability of a synchronous chain for order checkout: ERP price (99.9 percent), credit service (99.5 percent), stock service (99.9 percent).

Chain = 0.999 x 0.995 x 0.999 = 0.99301, about 99.3 percent: roughly 5 hours of failure in a month (0.7 percent of 720 hours = 5.04 hours).

Redesign: the app takes the order offline, queues it, and the ERP validates asynchronously. The order confirmation arrives within minutes by webhook; the user is not blocked. Only a quick price lookup remains synchronous, and it uses a cached price list as fallback. Effective availability for order capture becomes that of the app and local queue, with the ERP outage showing only as a delay.

## 4. Pitfalls
- **Long synchronous calls from a UI.** Timeouts and double-clicks; use async with status.
- **No idempotency key on POST.** Retries create duplicates; require a key.
- **Breaking API changes in place.** Version and deprecate with notice.
- **Trusting webhooks blindly.** Verify signatures and re-fetch if needed.
- **Exposing the ERP database as an API.** Create a stable API layer, not table access.

## 5. Try It
Compute the monthly downtime of a chain of two services at 99.5 and 99.8 percent (720-hour month).

<details><summary>Answer</summary>

0.995 x 0.998 = 0.99301; unavailability 0.699 percent x 720 = about 5.03 hours.
</details>

## 6. Recall
Q: How do you compute availability of a serial chain?
A: Multiply the availabilities of each component.

Q: When is asynchronous integration preferable?
A: Long operations, unreliable networks and bursts where the caller should not wait.

Q: What is an idempotency key for?
A: Letting the server recognise a retried request and avoid processing it twice.

Q: What should a webhook receiver do first?
A: Verify the signature and respond quickly, then process asynchronously.

@@ 3 | TOPIC | Integration Platforms: ESB, iPaaS, API Gateway and ETL | Choosing the right tool to carry interfaces | SHOULD
# Integration Platforms: ESB, iPaaS, API Gateway and ETL

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
A city has a central post office (ESB), a courier app that works from the cloud (iPaaS), a security gate at the building's entrance (API gateway), and a freight truck for bulk goods (ETL). You choose by what you are shipping.

## 2. How It Works
| Tool | Purpose | Examples (verify current products) | Fit |
|---|---|---|---|
| API gateway | Front door: auth, rate limit, routing, logging | Kong, cloud gateways | Exposing and protecting APIs |
| ESB / integration server | Central routing, transformation, orchestration | Apache Camel based servers, commercial suites | On-premise, many legacy protocols |
| iPaaS | Cloud-hosted integration with connectors | Several vendors | Mix of SaaS apps, small team |
| Message broker | Queues and topics | RabbitMQ, Kafka | Decoupling, events, streaming |
| ETL/ELT | Bulk data movement and transformation | Airbyte, dbt, SQL jobs | Analytics, migration |
| Custom code | Direct integration | Spring Boot, Python | Few interfaces, special logic |

**Selection criteria:** number and variety of interfaces, skills available, volume and latency, hosting rules, monitoring needs, cost (licences versus staff), vendor lock-in.

**Architecture guidance:**
- Keep business logic in the ERP or domain services, not hidden in the middleware.
- Treat integration flows as code: version control, tests, CI/CD, configuration per environment.
- Standardise error handling, logging and security across flows.
- Avoid the "smart pipe" anti-pattern in which the ESB becomes a second business system nobody understands.

**Brokers:** queue (one consumer gets each message) versus topic (all subscribers get a copy); message retention and replay (Kafka-style log) versus delete-on-ack (queue-style).

```mermaid
flowchart TB
    EXT["External apps"] --> GW["API gateway"]
    GW --> INT["Integration layer: Camel or code"]
    INT --> BRK[("Message broker")]
    BRK --> ERP["ERP"]
    INT --> ETL["ETL to warehouse"]
```

## 3. Worked Example
Meghna Foods has 8 interfaces, a team of 3 developers who know Java, and no appetite for a large licence.

Decision table:

| Option | Licence | Skills fit | Effort for 8 interfaces | Verdict |
|---|---|---|---|---|
| Commercial ESB | High | Low | Medium | Rejected |
| iPaaS | Subscription | Medium | Low | Candidate if data allowed in cloud |
| Spring Boot services plus RabbitMQ | None | High | Medium | Chosen |

An API gateway fronts the field-sales and e-commerce APIs. Estimated effort: 8 interfaces x 10 days = 80 days plus 20 days platform setup = 100 days, against 60 days for iPaaS plus recurring subscription. The team accepts higher build effort for lower recurring cost and in-house control.

## 4. Pitfalls
- **Buying a platform before knowing the interfaces.** Inventory first.
- **Logic hidden in the bus.** Hard to debug; keep rules in domain code.
- **No environment strategy for flows.** Test and production endpoints confused; parameterise.
- **Single point of failure.** Run the platform highly available.
- **Lock-in blindness.** Check how to export flows.

## 5. Try It
Pick tools for: nightly sales export to warehouse; real-time stock events to the e-commerce shop; a partner API with rate limits.

<details><summary>Answer</summary>

ETL/ELT job; broker with consumer or webhook; API gateway.
</details>

## 6. Recall
Q: What does an API gateway do?
A: Provides a secured front door with authentication, throttling, routing and logging.

Q: Queue versus topic?
A: A queue delivers each message to one consumer; a topic delivers a copy to every subscriber.

Q: What is the smart pipe anti-pattern?
A: Putting business logic in the middleware, making it a hidden second application.

Q: Why treat integration flows as code?
A: To use version control, tests and automated deployment for them.

@@ 2 | MODULE | Reliability | Events, duplicates, failures and observability | MUST
# Reliability

**Shared analogy: a postal service with tracking.** Letters can be lost, delivered twice or arrive out of order. A good service gives each parcel a number, a receipt, and a lost-parcel desk. Reliability patterns do the same for messages.

@@ 3 | TOPIC | Event-Driven Integration and the Outbox Pattern | Publishing business events without losing or inventing them | SHOULD
# Event-Driven Integration and the Outbox Pattern

**Level: Advanced | Priority: SHOULD**

## 1. In Simple Words
A shop rings a bell whenever something notable happens: "invoice posted!". Anyone interested listens. The danger: the clerk posts the invoice but faints before ringing the bell, or rings the bell for an invoice that failed. The outbox pattern writes the "bell to ring" note in the same transaction as the invoice, so the two never disagree.

## 2. How It Works
**Events versus commands.** An event states a fact in the past (`InvoicePosted`); a command asks for something (`PostInvoice`). Events allow loosely coupled reactions: reporting, notifications, warehouse updates.

**Event payload choices:**
- **Thin (notification)**: id and type; consumers call back for details.
- **Fat (state transfer)**: full data; consumers need not call back but copies may go stale.
Include event ID, type, timestamp, version and correlation ID.

**The dual-write problem:** updating the database and sending a message are two separate operations. If the second fails, systems diverge.

**Transactional outbox:**
1. In one database transaction, write the business data and an outbox row.
2. A relay process reads unsent outbox rows and publishes them to the broker.
3. After a confirmed publish, mark them sent.
This gives **at-least-once** delivery; consumers must tolerate duplicates.

**Delivery guarantees:** at-most-once (may lose), at-least-once (may duplicate), exactly-once (practically achieved by at-least-once plus idempotent consumers).

**Ordering:** guaranteed only within a partition or queue; design events so order does not matter, or key by entity.

**Other patterns:** saga for multi-step business transactions across services (with compensating steps), change data capture (CDC) to stream database changes.

```mermaid
sequenceDiagram
    participant S as Service
    participant DB as Database
    participant R as Relay
    participant B as Broker
    S->>DB: Insert invoice and outbox row (one transaction)
    R->>DB: Read unsent rows
    R->>B: Publish InvoicePosted
    B-->>R: Ack
    R->>DB: Mark row sent
```

## 3. Worked Example
Minimal runnable outbox demonstration in Python with sqlite (output from an actual run):

```python
import sqlite3
db = sqlite3.connect(":memory:")
db.executescript("""
CREATE TABLE invoice(id INTEGER PRIMARY KEY, total INTEGER);
CREATE TABLE outbox(id INTEGER PRIMARY KEY, topic TEXT, payload TEXT, sent INTEGER DEFAULT 0);
""")
with db:   # one transaction
    cur = db.execute("INSERT INTO invoice(total) VALUES (115000)")
    db.execute("INSERT INTO outbox(topic,payload) VALUES (?,?)",
               ("invoice.posted", '{"invoice_id": %d}' % cur.lastrowid))
published = []
for row in db.execute("SELECT id, topic, payload FROM outbox WHERE sent=0").fetchall():
    published.append((row[1], row[2]))        # pretend to publish
    db.execute("UPDATE outbox SET sent=1 WHERE id=?", (row[0],))
print(published)
print(db.execute("SELECT COUNT(*) FROM outbox WHERE sent=0").fetchone()[0])
```

```
[('invoice.posted', '{"invoice_id": 1}')]
0
```

If the relay crashes after publishing but before marking sent, the row is published again next run: a duplicate. That is why the consumer in the next topic must be idempotent. At Meghna, `InvoicePosted` feeds the e-commerce shop (customer statement) and the reporting warehouse.

## 4. Pitfalls
- **Dual write without outbox.** Silent divergence; use outbox or CDC.
- **Assuming exactly-once.** Design for duplicates.
- **Giant events.** Large payloads slow brokers; consider thin events.
- **Relying on global ordering.** Brokers rarely give it; key by entity.
- **No schema versioning.** Consumers break on change; add version and evolve additively.

## 5. Try It
Explain what happens if the relay publishes then crashes before marking, and how to make the consumer safe.

<details><summary>Answer</summary>

The event is published again (duplicate). The consumer stores processed event IDs and ignores repeats, or uses naturally idempotent updates.
</details>

## 6. Recall
Q: What is the dual-write problem?
A: Updating a database and sending a message are separate steps, so one can succeed and the other fail, leaving systems inconsistent.

Q: How does the outbox pattern solve it?
A: It stores the event in the same transaction as the data, and a relay publishes it afterwards.

Q: What delivery guarantee does the outbox give?
A: At-least-once, so duplicates are possible.

Q: Event versus command?
A: An event states something that happened; a command requests that something happen.

@@ 3 | TOPIC | Idempotency, Retries and Error Handling | Making interfaces safe to repeat and easy to repair | MUST
# Idempotency, Retries and Error Handling

**Level: Intermediate | Priority: MUST**

## 1. In Simple Words
Pressing a lift button three times does not call three lifts. The system treats repeated presses as one request. An idempotent interface behaves the same way: receiving the same message twice has the same effect as once.

## 2. How It Works
**Idempotency techniques:**
- **Idempotency key / message ID** stored in a processed table with a unique constraint.
- **Natural idempotence:** "set stock of item X to 40" rather than "reduce by 5".
- **Upserts** keyed by external ID.
- **Version checks:** ignore messages older than the stored version.

**Retry policy:**
- Retry only **transient** errors (timeout, 503, 429); never retry 400-type validation errors.
- **Exponential backoff with jitter**: wait 1 s, 2 s, 4 s ... plus random spread to avoid synchronised storms.
- **Max attempts**, then move to a **dead-letter queue** for human repair.
- **Circuit breaker**: stop calling a failing service for a while.
- **Timeouts** on every remote call.

**Error classes and handling:**

| Error | Example | Action |
|---|---|---|
| Transient technical | Network timeout | Retry with backoff |
| Permanent technical | Invalid credentials | Alert, stop |
| Business validation | Unknown item code | Dead-letter with reason, notify data owner |
| Poison message | Cannot be parsed | Dead-letter, never retry forever |

**Reprocessing:** an admin screen to inspect, fix and replay dead-lettered messages; audit who replayed what.

**Compensation:** when a multi-step process fails midway, undo with a compensating action (credit note) rather than deleting.

```mermaid
flowchart TD
    M["Message arrives"] --> D{"Already processed?"}
    D -- "Yes" --> ACK["Acknowledge and skip"]
    D -- "No" --> P["Process"]
    P --> OK{"Success?"}
    OK -- "Yes" --> REC["Record message id and ack"]
    OK -- "Transient failure" --> RT["Retry with backoff"]
    OK -- "Permanent failure" --> DLQ["Dead-letter queue and alert"]
```

## 3. Worked Example
Order message from the field-sales app handled with a processed-messages table (output from an actual run):

```python
import sqlite3
db = sqlite3.connect(":memory:")
db.executescript("""
CREATE TABLE sales_order(id INTEGER PRIMARY KEY, customer TEXT, amount INTEGER);
CREATE TABLE processed_msg(msg_id TEXT PRIMARY KEY);
""")
def handle(msg):
    try:
        with db:
            db.execute("INSERT INTO processed_msg(msg_id) VALUES (?)", (msg["id"],))
            db.execute("INSERT INTO sales_order(customer, amount) VALUES (?,?)",
                       (msg["customer"], msg["amount"]))
        return "processed"
    except sqlite3.IntegrityError:
        return "duplicate ignored"
m = {"id": "fs-1001", "customer": "Agora", "amount": 250000}
print(handle(m)); print(handle(m))
print(db.execute("SELECT COUNT(*), SUM(amount) FROM sales_order").fetchone())
```

```
processed
duplicate ignored
(1, 250000)
```

The second delivery changed nothing: one order of BDT 250,000. Backoff schedule for retries: 1, 2, 4, 8, 16 seconds (plus jitter); after 5 failures the message goes to the dead-letter queue and the integration owner is alerted.

## 4. Pitfalls
- **Retrying everything.** Validation errors never succeed; classify.
- **Retry without limit.** Floods and hides the problem; cap and dead-letter.
- **Check-then-insert races.** Two workers pass the check; rely on a unique constraint.
- **Silent dead-letter queues.** Nobody looks; alert and assign owners.
- **Non-idempotent "increment" messages.** Prefer absolute values or keys.

## 5. Try It
Design the table and constraint for deduplicating inbound bank statement lines.

<details><summary>Answer</summary>

A table with unique (bank_account, statement_date, line_reference) or a hash of the line; insert fails on duplicates, which are skipped.
</details>

## 6. Recall
Q: What does idempotent mean for an interface?
A: Processing the same message several times has the same effect as processing it once.

Q: Which errors should be retried?
A: Transient ones such as timeouts, 503 and 429, not validation errors.

Q: What is exponential backoff with jitter?
A: Increasing wait times between retries with random variation to avoid synchronised retry storms.

Q: Why use a unique constraint for dedupe?
A: It makes the database enforce uniqueness even under concurrent workers.

@@ 3 | TOPIC | Integration Monitoring, Security and Data Contracts | Observability, access control and agreed message formats | SHOULD
# Integration Monitoring, Security and Data Contracts

**Level: Intermediate | Priority: SHOULD**

## 1. In Simple Words
A parcel service tracks every parcel, locks its vans, and publishes the label format that senders must use. Integration needs tracking (monitoring), locks (security) and label rules (contracts).

## 2. How It Works
**Monitoring (observability):**
- **Logs** with correlation ID across systems.
- **Metrics**: messages per minute, error rate, queue depth, latency percentiles, age of the oldest message.
- **Traces** across services.
- **Dashboards and alerts** with thresholds and on-call owners.
- **Business monitoring**: "orders received from app but not in ERP in 15 minutes", reconciliation counts between systems.

**Alert design:** actionable, with owner and runbook. Avoid alert floods.

**Security:**
- TLS for transport; secrets in a vault, not code.
- Least-privilege service accounts per interface.
- Authentication: OAuth 2.0 client credentials or signed requests (HMAC); IP allow-lists for banks.
- Validate and sanitise input; limit payload size.
- Mask personal data in logs; log retention policy.
- Audit log of who changed the integration configuration.

**Data contracts:** a written, versioned definition of each interface: schema (JSON Schema or XSD), mandatory fields, code lists, error codes, SLAs, and change process. Contract tests in CI validate both sides.

**SLA and runbooks:** expected latency, availability, recovery steps, escalation. Test failover and replay quarterly.

**Capacity:** peak message rate times average processing time determines workers. For Little's law:

$$L = \lambda W$$

where $L$ is messages in the system, $\lambda$ the arrival rate and $W$ the average time each spends in the system.

```mermaid
flowchart LR
    SRC["Interfaces"] --> LOG["Logs and metrics"]
    LOG --> DASH["Dashboard"]
    LOG --> ALR["Alerts"]
    ALR --> OWN["On-call owner and runbook"]
```

## 3. Worked Example
Peak load at Meghna: 20 orders per second arrive from the field-sales app at month-end rush; each takes 0.5 seconds to process.

By Little's law: $L = 20 \times 0.5 = 10$ messages in flight; so at least 10 parallel workers are needed. With a safety factor of 2: 20 workers. Alerts:

| Metric | Warning | Critical | Owner |
|---|---|---|---|
| Queue depth | 500 | 2,000 | Integration lead |
| Oldest message age | 5 min | 15 min | Integration lead |
| Error rate | 2 percent | 10 percent | Integration lead |
| Missing orders reconciliation | 1 | 10 | Sales ops |

The data contract for `SalesOrder v1` lists required fields (externalId, customerCode, lines[ itemCode, qty, unit, price ]), the allowed unit codes and error codes. A breaking change requires `v2` and a three-month overlap.

## 4. Pitfalls
- **Monitoring only technical health.** The queue can be green while orders are missing; add business checks.
- **Logging secrets or personal data.** Mask them.
- **Contracts in emails.** Version them in a repository.
- **Alerts without owners.** They are ignored; assign.
- **Never testing recovery.** Replays fail when first needed; rehearse.

## 5. Try It
Use Little's law: 8 messages per second, 1.5 seconds each. How many workers at minimum?

<details><summary>Answer</summary>

L = 8 x 1.5 = 12 workers.
</details>

## 6. Recall
Q: What is a correlation ID?
A: An identifier passed through all systems handling one business request, used to join logs.

Q: Why add business-level monitoring?
A: Technical health can be fine while business data is missing; reconciliation checks catch that.

Q: What does a data contract include?
A: Schema, mandatory fields, code lists, error codes, SLAs and a change process.

Q: State Little's law.
A: Items in the system equal arrival rate times average time in the system.
