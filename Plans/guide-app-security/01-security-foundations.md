@@ 1 | MODULE | Phase 1 — Security Foundations | CIA, risk, attack surface, defense in depth, least privilege and threat modeling with STRIDE | MUST
# Phase 1: Security Foundations

This plan teaches application security from the defender's side: how to design, write, configure and test backend code so it resists attack. You already build services with Java/Spring Boot, Node.js and SQL; here you learn to look at the same code with a second pair of eyes.

**Running example: BankLite.** BankLite is a fictional small bank. It has a Spring Boot API (`banklite-api`) that owns customers, accounts and transfers in PostgreSQL, a Node.js/Express backend-for-frontend (`banklite-web`) that serves the browser app, and a small admin console for support staff. In every phase you find a weakness in BankLite and fix it. In the capstone you threat-model and harden the whole thing.

This first phase gives you the vocabulary every later topic uses: what "secure" means (CIA), how to talk about risk, where attacks enter (attack surface), the design principles that limit damage (defense in depth, least privilege), and a repeatable way to find threats before writing code (threat modeling with STRIDE).

```mermaid
flowchart LR
    A["CIA triad"] --> B["Risk vocabulary"]
    B --> C["Attack surface"]
    C --> D["Defense in depth and least privilege"]
    D --> E["Threat modeling process"]
    E --> F["STRIDE"]
    F --> G["Rating threats"]
```

@@ 2 | MODULE | Core security ideas | What security protects, how risk is expressed and the principles that limit damage | MUST
# Core security ideas

Before learning any specific attack, you need a shared language. These four topics answer: what are we protecting (confidentiality, integrity, availability), how bad is a given weakness (risk = likelihood times impact), where can an attacker touch the system (attack surface), and how do we design so that one mistake is not fatal (defense in depth, least privilege, secure defaults). Every later phase, from SQL injection to key management, is an application of these ideas. When you justify a security fix to a teammate or an architect, you will usually argue in exactly these terms.

@@ 3 | TOPIC | The CIA Triad and Security Goals | Confidentiality, integrity, availability, plus authenticity and accountability | MUST
# The CIA Triad and Security Goals

## 1. In Simple Words
**Analogy: a bank vault.** A vault must keep strangers from *seeing* what is inside (confidentiality), keep anyone from *changing* the contents unnoticed (integrity), and still *open* for the staff during business hours (availability). A vault that is welded shut is perfectly confidential and useless.

| Vault | Application |
|---|---|
| Nobody outside can look in | Confidentiality: only authorized parties read data |
| Sealed bags show tampering | Integrity: data and code change only in authorized ways |
| The vault opens at 9am | Availability: the service works for legitimate users |
| Signature book at the door | Accountability: actions are traceable to a person |

Security is the job of keeping these properties true while someone actively tries to break them. Every vulnerability in this plan damages at least one of them.

## 2. How It Works
**The three core goals**

| Goal | Question | Typical attack | Typical control |
|---|---|---|---|
| Confidentiality | Who can read this? | Data leak, IDOR, sniffing | Access control, encryption, TLS |
| Integrity | Who can change this, and would we notice? | SQL injection, tampered JWT, forged transfer | Authorization, MACs/signatures, input validation |
| Availability | Will it work when needed? | DoS, resource exhaustion, ransomware | Rate limits, timeouts, backups, redundancy |

**Extended goals** that come up constantly:
- **Authenticity**: the data or request really comes from who it claims (verified by authentication and signatures).
- **Accountability / non-repudiation**: an action can be tied to an actor, who cannot plausibly deny it (audit logs, signatures).
- **Privacy**: personal data is collected and used only as agreed and as law allows (GDPR and similar laws; requirements vary by country).

**Goals conflict.** More encryption and more checks can slow the system (availability). Detailed logs help accountability but can leak personal data (confidentiality). Security design is choosing the balance consciously, not maximizing one property.

**Classifying data.** Teams usually label data so they know which goal matters most: *public* (marketing pages), *internal* (feature flags), *confidential* (customer email, balances), *restricted* (passwords, card numbers, keys). The label drives the controls.

## 3. Worked Example
Map BankLite's data and features to CIA:

| BankLite item | Most critical goal | Why | First control |
|---|---|---|---|
| Account balance | Confidentiality + integrity | Leaking it embarrasses; changing it is theft | Ownership check, transactions with constraints |
| `POST /api/transfers` | Integrity | A forged or replayed transfer moves real money | Authentication, CSRF defense, idempotency key |
| Login page | Availability + confidentiality | Credential stuffing, account lockout DoS | Rate limiting, MFA |
| Audit log | Integrity + accountability | Attackers erase traces | Append-only storage, separate permissions |
| Password hashes | Confidentiality | Offline cracking if leaked | Argon2id/bcrypt, restricted DB access |

Now classify a bug: support staff can view any customer's statement by changing the ID in the URL. That breaks **confidentiality**. If the same endpoint also accepted `PUT`, it would break **integrity**. Naming the property tells you the impact in one word.

## 4. Pitfalls
- **Thinking security means only confidentiality.** Integrity failures (silent balance changes) are often worse for a bank. Ask all three questions for every feature.
- **Forgetting availability is a security goal.** An unbounded query or file upload can take BankLite down. Treat resource limits as security controls.
- **Treating encryption as the answer to everything.** Encryption protects confidentiality; it does nothing against an authorized-but-malicious request. You still need authorization.
- **Logging everything for accountability.** Logging passwords or full card numbers trades one goal for another. Log the actor and action, not the secret.

## 5. Try It
1. For BankLite's "change email address" feature, write one threat against each of C, I and A.
2. Classify these as public, internal, confidential or restricted: interest-rate page, JWT signing key, customer phone number, Kubernetes namespace names.

<details><summary>Answer</summary>

1. C: the new email is shown to another user. I: an attacker changes the victim's email and then resets the password (account takeover). A: the endpoint sends verification emails without a rate limit, so it can be used to flood inboxes or exhaust the mail quota.
2. Public, restricted, confidential, internal.

</details>

## 6. Recall
Q: What do the letters in the CIA triad stand for?
A: Confidentiality (only authorized reads), integrity (only authorized changes), availability (works for legitimate users when needed).

Q: Which CIA goal does a forged money transfer violate?
A: Integrity, because data changed in an unauthorized way.

Q: Why is a rate limit a security control?
A: It protects availability (and slows guessing attacks) by bounding how much work one client can cause.

Q: What does accountability add to CIA?
A: The ability to trace an action to the actor who did it, usually through reliable audit logs.

@@ 3 | TOPIC | Assets, Threats, Vulnerabilities and Risk | The risk vocabulary and how likelihood and impact combine | MUST
# Assets, Threats, Vulnerabilities and Risk

## 1. In Simple Words
**Analogy: a house in a storm season.** Your house and family are the *assets*. A storm is the *threat*. A loose roof tile is the *vulnerability*. The chance the storm hits *and* the tile flies, multiplied by the cost of the damage, is the *risk*. A strong roof is a *control*. You cannot stop storms; you can fix tiles.

| House | Security term |
|---|---|
| Family, furniture | Asset |
| Storm, burglar | Threat (and threat actor) |
| Loose tile, open window | Vulnerability |
| Burglar climbing in the open window | Exploit / attack |
| New lock | Control (countermeasure) |

These words get mixed up constantly. Using them precisely makes security discussions shorter and decisions clearer.

## 2. How It Works
**Definitions**
- **Asset**: anything of value: data, money, reputation, uptime, credentials, compute.
- **Threat actor**: who might attack: an opportunistic bot, a fraudster, a disgruntled insider, a competitor, an organized group.
- **Threat**: a possible harmful event ("a customer reads another customer's statement").
- **Vulnerability**: a weakness that lets the threat happen (a missing ownership check).
- **Exploit**: the concrete technique that uses the vulnerability.
- **Control**: a measure that reduces likelihood or impact. Controls are *preventive* (input validation), *detective* (alerts), or *corrective* (backups, key rotation).
- **Risk**: the expected harm, usually estimated as **likelihood x impact**.

**Risk responses** (choose one per risk, write it down):

| Response | Meaning | BankLite example |
|---|---|---|
| Mitigate | Add controls | Add MFA to admin login |
| Avoid | Remove the feature or data | Do not store full card numbers at all |
| Transfer | Shift to someone else | Use a payment provider; buy cyber insurance |
| Accept | Live with it, with a named owner | Low-impact info leak on a marketing page |

**Residual risk** is what remains after controls. It never reaches zero. The goal is risk the business consciously accepts.

**Vulnerability identifiers you will meet**
- **CVE**: an ID for a specific publicly known vulnerability in a product (e.g. a library version).
- **CWE**: a category of weakness (CWE-89 is SQL injection). CVEs are instances; CWEs are types.
- **CVSS**: a 0–10 severity score for a CVE based on how it can be exploited and its impact. It is a severity, not your risk: your context matters (verify current version; CVSS 4.0 is the latest major version as of this writing).

## 3. Worked Example
Rate two BankLite issues on a simple 1–5 scale.

| Issue | Likelihood | Impact | Risk (L x I) |
|---|---|---|---|
| A: statement endpoint lacks ownership check, IDs are sequential | 4 (easy to find, anyone logged in) | 5 (all customers' financial data) | 20 |
| B: stack trace shown on a 500 error in the admin console, which is VPN-only | 2 (needs VPN access) | 2 (reveals library versions) | 4 |

Decision: fix A immediately (mitigate), schedule B for the next sprint. If B had been on the public site, likelihood would rise to 4 and risk to 8. Same bug, different context, different risk. That is why a CVSS score alone cannot set your priority.

## 4. Pitfalls
- **Calling every bug a "risk".** A vulnerability is the weakness; risk includes likelihood and impact. A severe vulnerability in unreachable code is low risk.
- **Copying CVSS as priority.** CVSS ignores whether the vulnerable function is reachable in your app. Combine it with exposure and data sensitivity.
- **Accepting risk silently.** Accepted risks need an owner and a review date, or they become forgotten debt.
- **Only preventive controls.** Prevention fails eventually. Add detection (logs, alerts) and correction (backups, key rotation).

## 5. Try It
1. BankLite stores customers' national ID numbers "for future features". Which risk response is best and why?
2. Classify each as asset, threat, vulnerability or control: TLS, customer list, credential-stuffing bot, unhashed password column.

<details><summary>Answer</summary>

1. Avoid: if no feature needs the data, do not store it. Data you do not hold cannot leak.
2. Control, asset, threat (actor), vulnerability.

</details>

## 6. Recall
Q: What is the difference between a threat and a vulnerability?
A: A threat is a possible harmful event or actor; a vulnerability is the weakness that lets it succeed.

Q: How is risk usually estimated?
A: As likelihood times impact, in the context of your system.

Q: What is the difference between CVE and CWE?
A: A CVE identifies one specific vulnerability in a product; a CWE names a general category of weakness.

Q: Name the four risk responses.
A: Mitigate, avoid, transfer and accept.

@@ 3 | TOPIC | Attack Surface | Entry points, trust boundaries and how to shrink what attackers can reach | MUST
# Attack Surface

## 1. In Simple Words
**Analogy: doors and windows of a building.** A burglar can only enter through openings: doors, windows, the loading dock, the air vent. Every opening must be locked and watched. The fewer openings, the fewer things can go wrong. A building with one guarded entrance is easier to protect than one with forty unwatched side doors.

| Building | Application |
|---|---|
| Doors, windows, vents | Endpoints, forms, file uploads, message queues, admin ports |
| Keys and badges | Credentials, tokens, API keys |
| Bricked-up old door | A removed unused endpoint |
| Lobby between street and offices | Trust boundary |

The attack surface is the sum of all the places where untrusted input can enter your system or where data can leave it.

## 2. How It Works
**What counts as attack surface**
- **Network entry points**: public HTTP endpoints, WebSocket channels, gRPC services, open ports (database, Redis, SSH, JMX, Actuator).
- **Input channels**: query strings, headers, cookies, JSON bodies, file uploads, webhooks from partners, messages consumed from Kafka or SQS, CSV imports, emails parsed by the system.
- **Code you did not write**: third-party libraries, browser scripts loaded from CDNs, container base images.
- **People and process**: admin consoles, support tools, CI/CD pipelines, cloud console access.
- **Data stores and outputs**: backups, logs, analytics exports, error pages.

**Trust boundaries.** A trust boundary is a line where data passes from a less-trusted zone to a more-trusted one: browser to API, partner webhook to your queue, your service to the database. Validation, authentication and authorization belong *at* the boundary.

**Reducing the surface**
1. **Remove**: delete unused endpoints, features, debug pages, sample apps and dependencies.
2. **Restrict**: put admin and management interfaces on a private network; bind databases to private addresses only.
3. **Authenticate by default**: every endpoint requires login unless explicitly public.
4. **Narrow inputs**: accept only the fields, types and sizes you need.
5. **Inventory**: keep a list of all APIs and versions (old `v1` endpoints are a classic forgotten door; see the API Security phase).

## 3. Worked Example
Inventory BankLite's surface (first pass):

| Entry point | Who can reach it | Trust boundary crossed | Action |
|---|---|---|---|
| `banklite-web` HTTPS (443) | Internet | Browser to BFF | Keep; WAF and rate limit |
| `banklite-api` `/api/**` | Only `banklite-web` | BFF to API | Make private; require service token |
| `/actuator/**` | Was public | Internet to management | Expose only `health` publicly, move rest to management port |
| PostgreSQL 5432 | Was open to the office network | Network to DB | Restrict to API subnet |
| `/api/v1/statements` | Old mobile app | Internet to API | Deprecate; it lacks newer checks |
| Partner webhook `/hooks/cards` | Card processor | Partner to API | Verify HMAC signature |

Spring Boot setting to keep management endpoints off the public port:

```properties
# application.properties (banklite-api)
management.server.port=9091
management.endpoints.web.exposure.include=health,info
management.endpoint.health.show-details=never
```

With this config, Actuator listens on port 9091 (which the firewall keeps internal) and only `health` and `info` are exposed over HTTP.

## 4. Pitfalls
- **Counting only public URLs.** Message consumers, file imports and admin tools are inputs too. A poisoned Kafka message is just as dangerous as a malicious HTTP body.
- **"Internal means safe."** Internal endpoints get reached via SSRF, compromised laptops or misconfigured networks. Authenticate them anyway.
- **Forgetting old versions.** A deprecated `v1` endpoint that still works keeps all its old bugs. Remove it or route it through the same checks.
- **Exposing every Actuator endpoint.** `env`, `heapdump` and `loggers` reveal secrets or allow changes. Expose the minimum.

## 5. Try It
1. List five entry points for a feature where customers upload a PDF payslip to apply for a loan.
2. Where is the trust boundary when `banklite-api` reads a message that `banklite-web` put on a queue?

<details><summary>Answer</summary>

1. The upload endpoint, the file contents (parsed PDF), the file name and content-type headers, the storage bucket and its URLs, the back-office viewer that renders the file, and any OCR/virus-scan service that processes it.
2. At the consumer in `banklite-api`. It must validate the message as untrusted input even though another internal service produced it.

</details>

## 6. Recall
Q: What is an attack surface?
A: All points where untrusted input can enter a system or data can leave it, including endpoints, inputs, dependencies and admin tools.

Q: What is a trust boundary?
A: A point where data moves from a less-trusted to a more-trusted zone; validation and access checks belong there.

Q: Name three ways to reduce attack surface.
A: Remove unused features, restrict management interfaces to private networks, and require authentication by default.

Q: Why are old API versions a risk?
A: They often keep working without newer security checks and are forgotten in reviews.

@@ 3 | TOPIC | Defense in Depth, Least Privilege and Secure Defaults | Layered controls, minimal permissions, fail closed and keep it simple | MUST
# Defense in Depth, Least Privilege and Secure Defaults

## 1. In Simple Words
**Analogy: a castle.** A castle has a moat, a wall, a gate with guards, an inner keep, and a locked treasury. Attackers who cross the moat still face the wall. That is *defense in depth*. The cook has a key to the kitchen but not to the treasury: *least privilege*. When the gate mechanism breaks, it drops shut rather than staying open: *fail closed* (a secure default).

| Castle | Software |
|---|---|
| Moat, wall, keep | WAF, authentication, authorization, DB permissions, encryption |
| Cook's limited key | Service account with only the permissions it needs |
| Gate drops when broken | Deny access on error |
| Simple layout guards can watch | Simple design that reviewers can understand |

No single control is perfect. Layers mean one failure does not lead straight to the treasury.

## 2. How It Works
**Core design principles** (many trace back to Saltzer and Schroeder's 1975 paper):

| Principle | Meaning | BankLite application |
|---|---|---|
| Defense in depth | Several independent layers | TLS + authentication + ownership check + DB constraint + audit log |
| Least privilege | Minimum rights, minimum time | API DB user cannot `DROP TABLE`; support role cannot transfer money |
| Secure defaults / deny by default | Without explicit permission, the answer is no | `anyRequest().authenticated()` at the end of the security config |
| Fail closed (fail securely) | Errors deny rather than allow | Authorization service timeout returns 403, not 200 |
| Complete mediation | Check every access, not just the first | Check ownership on every request, not only at login |
| Separation of duties | No one person completes a sensitive action alone | Large transfers need a second approver |
| Economy of mechanism | Keep it simple | One central authorization component, not checks copied into 40 controllers |
| Don't rely on obscurity | Security must hold if the design is known | Hidden URLs are not access control |

**Least privilege, layer by layer**
- **Database**: separate users for migrations (DDL) and the running app (DML on its own schema only).
- **Cloud/IAM**: each service gets its own role with only the actions and resources it uses.
- **Containers**: run as a non-root user with a read-only root filesystem.
- **Humans**: just-in-time admin access instead of permanent admin.
- **Tokens**: narrow scopes and short lifetimes.

## 3. Worked Example
**Fail open vs fail closed** in a Java service that asks a fraud service whether a transfer may proceed:

```java
// BAD: fails open. If the fraud service is down, every transfer is allowed.
boolean allowed;
try {
    allowed = fraudClient.check(transfer);
} catch (RestClientException e) {
    log.warn("Fraud check failed, allowing transfer", e);
    allowed = true;
}

// GOOD: fails closed. Errors stop the transfer and are visible.
boolean allowed;
try {
    allowed = fraudClient.check(transfer);
} catch (RestClientException e) {
    log.error("Fraud check unavailable, transfer {} held", transfer.id(), e);
    allowed = false;   // hold for manual review instead of auto-approving
}
```

**Least privilege for the database** (PostgreSQL):

```sql
-- Migration user owns the schema; the app user only reads and writes rows.
CREATE ROLE banklite_app LOGIN PASSWORD :'app_password';
GRANT USAGE ON SCHEMA bank TO banklite_app;
GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA bank TO banklite_app;
GRANT USAGE ON ALL SEQUENCES IN SCHEMA bank TO banklite_app;
-- No DELETE on the ledger, no DDL, no access to other schemas.
REVOKE DELETE ON bank.ledger_entries FROM banklite_app;
```

(`:'app_password'` is a `psql` variable, so the password is not written into the script.) Now even a successful SQL injection cannot drop tables or delete ledger rows: one more layer.

## 4. Pitfalls
- **One strong layer, nothing behind it.** A WAF in front of injectable code only filters known patterns. Fix the code too.
- **Shared all-powerful service accounts.** One `admin` DB user for every service means one breach compromises everything. Give each service its own minimal identity.
- **Fail open "for availability".** Allowing requests when the auth or fraud check errors turns an outage into a breach. Fail closed and alert; design a manual fallback.
- **Security through obscurity as the main control.** Unlisted URLs and custom ports are found quickly. They may add noise but never replace authentication.

## 5. Try It
1. List at least four independent layers that stop a stranger from reading a BankLite statement.
2. A developer says "the admin endpoint is safe because nobody knows the URL". Which principle does this violate?

<details><summary>Answer</summary>

1. TLS (no sniffing), authentication (must log in), ownership check (must own the account), DB row-level security or query filter by owner, audit logging and alerting on unusual access.
2. Don't rely on obscurity (and also deny by default / complete mediation).

</details>

## 6. Recall
Q: What is defense in depth?
A: Using several independent security layers so that one failing control does not expose the asset.

Q: What does least privilege mean for a database user?
A: The app's account gets only the specific operations on the specific tables it needs, with no DDL or admin rights.

Q: What does "fail closed" mean?
A: When a security check errors or times out, the system denies the action instead of allowing it.

Q: What is complete mediation?
A: Checking authorization on every access to a resource, not just once.

@@ 2 | MODULE | Threat modeling | A repeatable way to find design flaws before you write code | MUST
# Threat modeling

Threat modeling is structured thinking about what can go wrong with a design, done early enough to change it. It fits naturally with your architecture studies: you draw the same data-flow and component diagrams you would for a design review, then ask security questions at each trust boundary. These three topics give you a process (the four questions and a data-flow diagram), a checklist for generating threats (STRIDE), and a way to decide what to fix first (simple risk rating). You will use all three in the capstone to threat-model BankLite end to end.

@@ 3 | TOPIC | The Threat Modeling Process | Four questions, data-flow diagrams, trust boundaries and outputs | MUST
# The Threat Modeling Process

## 1. In Simple Words
**Analogy: planning a road trip with a map.** Before a long drive you spread out the map, trace the route, and ask "where could this go wrong?": the mountain pass that closes in snow, the stretch with no fuel stations. You plan around those spots before leaving. Threat modeling is the same: draw the system, trace how data moves, and mark the dangerous crossings before you build.

| Road trip | Threat modeling |
|---|---|
| Map | Data-flow diagram (DFD) |
| Border crossings | Trust boundaries |
| "What could go wrong here?" | Threat identification (STRIDE) |
| Snow chains, spare fuel | Mitigations |
| Checking after the trip | Validating the model |

It is a design activity, not a penetration test. It is cheapest when the design is still on a whiteboard.

## 2. How It Works
**The four questions** (popularized by Adam Shostack and the Threat Modeling Manifesto):
1. **What are we working on?** Draw the system.
2. **What can go wrong?** Generate threats (STRIDE is a common aid).
3. **What are we going to do about it?** Decide mitigations and risk responses.
4. **Did we do a good job?** Review, test the mitigations, update the model when the design changes.

**Data-flow diagram elements**

| Element | Drawn as | Examples |
|---|---|---|
| External entity | Rectangle | Customer browser, card processor |
| Process | Circle/rounded box | `banklite-web`, `banklite-api` |
| Data store | Two parallel lines | PostgreSQL, S3 bucket, Redis |
| Data flow | Arrow | HTTPS request, SQL query, queue message |
| Trust boundary | Dashed line | Internet/DMZ, DMZ/internal, app/DB |

**When to do it**: at design time for new features, when a trust boundary changes (new partner integration, new public endpoint), and as a periodic review of critical flows. Keep it light: a 45-minute session with a diagram and a list beats a 60-page document nobody reads.

**Outputs**
- The diagram (kept in the repo, e.g. as Mermaid).
- A list of threats, each with a mitigation, owner and status (ticket links).
- Assumptions ("the internal network is not trusted", "TLS terminates at the load balancer").
- Security test ideas derived from the threats.

## 3. Worked Example
BankLite's "transfer money" feature as a DFD:

```mermaid
flowchart LR
    U["Customer browser"] -->|"HTTPS + session cookie"| W(("banklite-web"))
    subgraph Internet_boundary["Trust boundary: DMZ"]
      W
    end
    W -->|"HTTPS + service JWT"| A(("banklite-api"))
    subgraph Internal["Trust boundary: internal"]
      A -->|"SQL"| D[("PostgreSQL")]
      A -->|"event"| Q[("Audit queue")]
    end
    A -->|"HTTPS"| F["Fraud service (vendor)"]
```

Walk the arrows that cross a boundary and ask "what can go wrong?":
- Browser to web: stolen session cookie; forged request from another site (CSRF); scripted brute force.
- Web to API: someone on the internal network calls the API directly, skipping the BFF; replayed service token.
- API to DB: injection; the app user has too many privileges.
- API to vendor: vendor outage (fail open?), vendor returns malicious data.

Each becomes a row in the threat list, for example:

| ID | Threat | Mitigation | Owner | Status |
|---|---|---|---|---|
| T1 | CSRF triggers a transfer | SameSite=Lax cookie + CSRF token on state-changing requests | web team | Done |
| T2 | API called directly, bypassing BFF | API validates service JWT audience and issuer; network policy | platform | In progress |
| T3 | Fraud vendor timeout auto-approves | Fail closed, hold transfer | api team | Ticket BL-212 |

## 4. Pitfalls
- **Waiting until the code is done.** Late threat models only produce findings you cannot afford to fix. Do it when the design is still drawn.
- **Boiling the ocean.** Modeling the whole company at once stalls. Model one feature or flow per session.
- **No follow-up.** A threat list without owners and tickets changes nothing. Track mitigations like any other work.
- **Diagram drifts from reality.** Store it next to the code and update it in the same pull request as architectural changes.

## 5. Try It
1. Draw a DFD (boxes and arrows are fine) for BankLite's "upload payslip for a loan" feature and mark the trust boundaries.
2. Write two threats for the arrow from the upload processor to the storage bucket.

<details><summary>Answer</summary>

1. Browser to `banklite-web` (internet boundary), web to an upload service, upload service to the storage bucket and to a virus scanner, back-office viewer reading from the bucket (staff boundary).
2. The bucket is publicly readable, so payslips leak; a malicious file (e.g. a crafted PDF) is later opened by staff in the back-office viewer.

</details>

## 6. Recall
Q: What are the four threat modeling questions?
A: What are we working on? What can go wrong? What are we going to do about it? Did we do a good job?

Q: Which DFD element marks where trust level changes?
A: The trust boundary, usually drawn as a dashed line.

Q: When is threat modeling cheapest?
A: At design time, before code is written, when changes are just edits to a diagram.

Q: What should every identified threat have?
A: A mitigation or risk decision, an owner and a tracked status.

@@ 3 | TOPIC | STRIDE | Six threat categories mapped to the security property each one violates | MUST
# STRIDE

## 1. In Simple Words
**Analogy: a pilot's pre-flight checklist.** A pilot does not rely on memory to spot problems; they walk a fixed list: fuel, flaps, instruments. STRIDE is a checklist of six kinds of things that go wrong. At each element of your diagram you run through the list so you do not forget a whole category.

| Letter | Threat | In one phrase |
|---|---|---|
| S | Spoofing | Pretending to be someone else |
| T | Tampering | Changing data or code |
| R | Repudiation | Denying you did something |
| I | Information disclosure | Seeing what you should not |
| D | Denial of service | Making it unavailable |
| E | Elevation of privilege | Gaining rights you should not have |

STRIDE was created at Microsoft in the late 1990s and is still the most common threat-generation aid for application teams.

## 2. How It Works
**Each threat is the opposite of a security property**

| Threat | Violates | Typical mitigations |
|---|---|---|
| Spoofing | Authenticity | Strong authentication, MFA, mutual TLS, signed tokens |
| Tampering | Integrity | Authorization, input validation, MACs/signatures, TLS |
| Repudiation | Accountability | Audit logs with actor and time, tamper-evident storage |
| Information disclosure | Confidentiality | Access control, encryption, minimal responses, generic errors |
| Denial of service | Availability | Rate limits, timeouts, quotas, size limits, autoscaling |
| Elevation of privilege | Authorization | Deny by default, server-side role checks, least privilege |

**STRIDE per element.** Not every letter applies everywhere:

| DFD element | S | T | R | I | D | E |
|---|---|---|---|---|---|---|
| External entity | x | | x | | | |
| Process | x | x | x | x | x | x |
| Data store | | x | (x, if it holds logs) | x | x | |
| Data flow | | x | | x | x | |

**How to run it**: pick one element or flow, go letter by letter, write any plausible threat in one sentence ("An attacker can ... by ... causing ..."), then move on. Do not debate likelihood during brainstorming; rate afterwards (next topic).

## 3. Worked Example
Apply STRIDE to the process `banklite-api` handling `POST /api/transfers`:

| Letter | Threat | Mitigation |
|---|---|---|
| S | Attacker replays a stolen service JWT to call the API directly | Short token lifetime, audience check, mTLS between web and API |
| T | Customer changes `fromAccountId` in the JSON to someone else's account | Server checks the authenticated user owns `fromAccountId` |
| T | Amount sent as `-500` reverses the direction of the transfer | Validate `amount > 0` and a maximum; DB `CHECK (amount > 0)` |
| R | Customer claims "I never made that transfer" | Audit log: user ID, session ID, IP, time, idempotency key; MFA step-up for large amounts |
| I | Error response includes SQL and the other account's owner name | Generic error body; details only in server logs |
| D | Script submits thousands of tiny transfers | Per-user rate limit and daily transfer limit |
| E | A `role` field in the request body is bound to the user object (mass assignment) | Use a dedicated request DTO without `role`; roles come from the token only |

The request DTO for the tampering and elevation threats:

```java
public record TransferRequest(
        @NotNull UUID fromAccountId,
        @NotNull UUID toAccountId,
        @NotNull @DecimalMin(value = "0.01") @DecimalMax("10000.00")
        @Digits(integer = 7, fraction = 2) BigDecimal amount,
        @NotBlank @Size(max = 64) String idempotencyKey) {
}
```

The DTO contains only fields a customer may set. Ownership of `fromAccountId` is still checked in the service, because validation cannot know who owns what.

## 4. Pitfalls
- **Treating STRIDE as a complete taxonomy.** It misses business-logic abuse (e.g. exploiting a cashback rule). Add a "how could a legitimate user abuse this?" pass.
- **Writing vague threats.** "Hackers attack the API" is useless. Name the actor, the method and the impact.
- **Debating likelihood while brainstorming.** It slows the session. Capture first, rate afterwards.
- **Skipping the data stores.** Backups, logs and caches leak data too. Run I and T on every store.

## 5. Try It
1. Apply STRIDE to the data flow "banklite-web to banklite-api". Give one threat for T, I and D.
2. Which STRIDE letter is "a support agent edits a balance and the log shows no actor"?

<details><summary>Answer</summary>

1. T: someone on the internal network modifies requests in transit if they are plain HTTP (use TLS). I: requests and tokens are sniffed on the network (TLS). D: the flow is flooded and the API's connection pool is exhausted (timeouts, rate limits, pool limits).
2. Repudiation (the action cannot be tied to anyone). It is also tampering, but the missing actor is the repudiation part.

</details>

## 6. Recall
Q: What does STRIDE stand for?
A: Spoofing, Tampering, Repudiation, Information disclosure, Denial of service, Elevation of privilege.

Q: Which security property does spoofing violate?
A: Authenticity, mitigated by authentication.

Q: Which property does repudiation violate and what mitigates it?
A: Accountability; reliable audit logs that record actor, action and time.

Q: What category does STRIDE tend to miss?
A: Business-logic abuse by legitimate users, which needs a separate pass.

@@ 3 | TOPIC | Rating and Prioritizing Threats | Likelihood-impact scoring, CVSS context and turning threats into a backlog | SHOULD
# Rating and Prioritizing Threats

## 1. In Simple Words
**Analogy: a hospital triage desk.** A nurse does not treat patients in arrival order. A patient with chest pain goes before a sprained ankle. Triage uses a quick, consistent scale so that decisions are fast and fair. Threat rating is triage for your threat list: a quick, consistent score that puts the most dangerous items first.

| Triage | Threat rating |
|---|---|
| How likely is this to get worse fast? | Likelihood |
| How bad if it does? | Impact |
| Red, orange, green | Critical, high, medium, low |
| Re-triage as symptoms change | Re-rate when the design or exposure changes |

A rough, consistent score is more useful than a precise, inconsistent one.

## 2. How It Works
**Option 1: a likelihood x impact matrix** (simple, works well for teams).

Likelihood factors: is it reachable from the internet? does it need authentication? how much skill is needed? is there a public exploit? Impact factors: how much data or money? how many users? regulatory consequences? can it be undone?

| Score | Likelihood | Impact |
|---|---|---|
| 1 | Needs insider access and rare skills | Minor, no customer data |
| 3 | Any authenticated user, moderate effort | One customer's data or small money loss |
| 5 | Anonymous, trivial, automated | All customers, large money loss, regulator involved |

Risk = L x I, then bands: 15–25 critical, 8–14 high, 4–7 medium, 1–3 low.

**Option 2: CVSS** for known vulnerabilities (CVEs). CVSS base scores describe the vulnerability in general. Always adjust for your context: is the vulnerable code path used? is the component exposed? (verify current version; CVSS 4.0 adds supplemental and environmental metrics for this).

**Other models you may meet**: DREAD (Damage, Reproducibility, Exploitability, Affected users, Discoverability) is older and criticized as subjective; OWASP Risk Rating Methodology is a fuller likelihood/impact factor model. Pick one and use it consistently.

**From score to action**

| Band | Typical response |
|---|---|
| Critical | Fix before release or within days; consider disabling the feature |
| High | Fix this sprint or next |
| Medium | Plan into backlog with a date |
| Low | Accept with owner, or fix opportunistically |

## 3. Worked Example
BankLite transfer threats from the STRIDE session:

| ID | Threat | L | I | Score | Band |
|---|---|---|---|---|---|
| T-OWN | Change `fromAccountId` to someone else's | 5 (any customer, edit JSON) | 5 (steal money) | 25 | Critical |
| T-NEG | Negative amount reverses transfer | 4 | 4 | 16 | Critical |
| T-DOS | Thousands of tiny transfers | 3 | 3 | 9 | High |
| T-ERR | SQL in error body | 3 | 2 | 6 | Medium |
| T-REP | Customer denies transfer, weak logs | 2 | 3 | 6 | Medium |

Sorted backlog: T-OWN, T-NEG, T-DOS, then T-ERR and T-REP. T-OWN and T-NEG block release. Note that T-ERR would rise to high if the error body also included other customers' names: re-rate when facts change.

## 4. Pitfalls
- **False precision.** Arguing whether something is 3.5 or 4 wastes time. Use coarse scales and move on.
- **Ignoring chained threats.** Two mediums can combine into a critical (info leak of account IDs + IDOR). Note chains explicitly.
- **Rating once, never again.** Exposure changes when you open an endpoint to partners. Re-rate on design changes.
- **Letting the scanner decide.** Tool severities lack your context. Use them as input, not as the final priority.

## 5. Try It
1. Rate this BankLite threat: "The password-reset token is 6 digits and does not expire, and the reset endpoint has no rate limit."
2. Why might a CVSS 9.8 library vulnerability be a low priority for BankLite?

<details><summary>Answer</summary>

1. Likelihood 5 (anonymous, scriptable: one million combinations with no rate limit), impact 5 (account takeover). Score 25, critical. Fix: long random token, short expiry, single use, rate limit.
2. If the vulnerable function is never called or the component is not reachable (e.g. a test-only dependency), the real likelihood is near zero. Still upgrade, but with lower urgency.

</details>

## 6. Recall
Q: What two factors does a simple threat rating multiply?
A: Likelihood and impact.

Q: Why must CVSS scores be adjusted for your system?
A: The base score ignores whether the vulnerable code is reachable or exposed in your context.

Q: What is a common criticism of DREAD?
A: Its factors are subjective, so different people produce very different scores.

Q: What should happen to a critical threat found before release?
A: Fix it before release or disable the feature, since it blocks shipping.
