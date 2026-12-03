@@ 1 | MODULE | Phase 11 — Detect, Respond, Build Securely and Capstone | Security logging, monitoring and incident response, secure SDLC, secure architecture and the BankLite capstone | MUST
# Phase 11: Detect, Respond, Build Securely, and the Capstone

Prevention eventually fails somewhere, so the last phase starts with what happens next: recording the right events, noticing attacks quickly, and responding in an organized way. It then steps back to the process and architecture level: how security fits into every stage of the software development lifecycle, and which architectural patterns make secure systems easier to build. That part connects directly to your software architecture studies.

The phase ends with a two-part **capstone**. In Part 1 you threat-model the whole of BankLite using everything from Phases 1 to 10. In Part 2 you harden it: prioritize the findings, apply fixes, and prove them with tests, scans and a release checklist. The capstone is defensive throughout: the goal is a documented, verified set of controls, not a list of attacks.

@@ 2 | MODULE | Detect and respond | Security logging, audit trails, monitoring, alerting and incident response | SHOULD
# Detect and respond

A09 Security Logging and Alerting Failures told you *what* goes wrong. These two topics show how to build it right. First, the logging and audit design for BankLite: structured security events, correlation IDs, redaction, and a tamper-resistant audit trail for sensitive actions. Second, turning events into alerts that reach a person, and what that person does next: a lightweight incident response process with roles, a runbook and a blameless review.

@@ 3 | TOPIC | Security Logging and Audit Trails | Structured security events, correlation IDs, redaction and tamper-resistant audit records | MUST
# Security Logging and Audit Trails

## 1. In Simple Words
**Analogy: a ship's logbook.** A ship's log records every important event (course changes, weather, incidents) with time and the officer on watch, in ink, in numbered pages. Nobody can quietly tear out a page. When something goes wrong, investigators reconstruct exactly what happened. Application logs are the diagnostic notes; the audit trail is the ship's logbook for security-relevant actions.

| Ship | Application |
|---|---|
| Timestamped entries | UTC timestamps on structured events |
| Officer on watch | Actor: user ID or service identity |
| Voyage number on each page | Correlation / request ID |
| Ink and numbered pages | Append-only, tamper-evident audit storage |
| Not writing the safe combination in the log | Redacting secrets and PII |

## 2. How It Works
**Two streams with different purposes**

| | Application/security logs | Audit trail |
|---|---|---|
| Purpose | Operations, detection, debugging | Accountability, compliance, investigations |
| Content | Requests, errors, auth events, anomalies | Who did what to which business object, before/after |
| Storage | Log pipeline to a SIEM/log platform | Append-only table or immutable store |
| Retention | Weeks to months (hot), longer archived | Years, per regulation (verify for your jurisdiction) |

**Event design**: use a stable event name (`auth.login.failure`, `transfer.created`, `admin.customer.viewed`), and consistent fields: `timestamp`, `event`, `outcome`, `actor.id`, `actor.type`, `source.ip`, `user_agent`, `target.type`, `target.id`, `request_id`, plus event-specific fields.

**Correlation**: generate or accept a request ID at the edge (`X-Request-Id` or W3C `traceparent`), put it in the logging context (MDC in Java, child logger in Node), pass it to downstream calls. One ID then links the browser request, `banklite-web`, `banklite-api` and the database audit row.

**Redaction**: never log passwords, tokens, session IDs, full card numbers, secrets; mask identifiers where full values are not needed (IBAN `DE89****3000`). Configure redaction in the logger, not in each call site, so new code is protected by default.

**Integrity**: ship logs off the host quickly; restrict who can delete; for audit data use append-only permissions, write-once storage (object lock), or hash chaining so tampering is detectable.

**Privacy**: logs with personal data fall under privacy laws. Define retention, access control and purpose.

## 3. Worked Example
**Java: request ID in MDC** for `banklite-api`, so every log line carries it:

```java
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class RequestIdFilter extends OncePerRequestFilter {
    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9-]{8,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String incoming = req.getHeader("X-Request-Id");
        String id = (incoming != null && SAFE.matcher(incoming).matches()) ? incoming : UUID.randomUUID().toString();
        MDC.put("request_id", id);
        res.setHeader("X-Request-Id", id);
        try {
            chain.doFilter(req, res);
        } finally {
            MDC.remove("request_id");        // threads are pooled: always clean up
        }
    }
}
```

The incoming header is validated before use, because it is client input that ends up in logs (log injection).

**Audit trail table** in PostgreSQL, append-only for the application role:

```sql
CREATE TABLE bank.audit_events (
  id          bigserial PRIMARY KEY,
  occurred_at timestamptz NOT NULL DEFAULT now(),
  actor_id    uuid NOT NULL,
  actor_type  text NOT NULL,          -- customer, support, service
  action      text NOT NULL,          -- e.g. payee.added, limit.overridden
  target_type text NOT NULL,
  target_id   text NOT NULL,
  request_id  text,
  details     jsonb NOT NULL DEFAULT '{}'
);
GRANT INSERT, SELECT ON bank.audit_events TO banklite_app;
GRANT USAGE ON SEQUENCE bank.audit_events_id_seq TO banklite_app;
-- no UPDATE or DELETE for the app; retention purges run under a separate, audited role
```

Write the audit row **in the same transaction** as the business change, so an action can never succeed without its audit record.

**Node: redaction in pino** for `banklite-web`:

```js
import pino from 'pino';

export const logger = pino({
  redact: {
    paths: ['req.headers.authorization', 'req.headers.cookie', '*.password', '*.otp', '*.token'],
    censor: '[REDACTED]'
  }
});

logger.info({ event: 'auth.login.success', actor: { id: user.id }, request_id: req.id });
```

## 4. Pitfalls
- **Free-text log messages.** They cannot be queried or alerted on reliably. Use structured events with stable names.
- **Missing correlation IDs.** Investigations then guess across services. Propagate one ID end to end.
- **Redaction at each call site.** Someone eventually forgets. Configure redaction centrally.
- **Audit records written outside the transaction.** A crash leaves actions without records. Write them atomically.
- **Unlimited retention of personal data.** Privacy laws require limits. Define retention per log type.

## 5. Try It
1. Which BankLite support-console actions should create audit records?
2. Why validate the incoming `X-Request-Id` before logging it?

<details><summary>Answer</summary>

1. Viewing a customer profile or statement, revealing a masked field, unlocking an account, changing limits, resetting MFA, changing contact details, and granting or using elevated roles.
2. It is client input; without validation it could contain newlines or very long strings to forge or flood log entries.

</details>

## 6. Recall
Q: How does an audit trail differ from application logs?
A: It records who did what to which business object for accountability, is append-only and kept longer.

Q: What is a correlation ID for?
A: Linking all log entries of one request across services.

Q: Why write the audit record in the same transaction as the change?
A: So the change cannot succeed without its audit record.

Q: Where should log redaction be configured?
A: Centrally in the logger configuration, so new code is protected by default.

@@ 3 | TOPIC | Monitoring, Alerting and Incident Response Basics | Detection rules, alert routing, the incident lifecycle, runbooks and blameless reviews | SHOULD
# Monitoring, Alerting and Incident Response Basics

## 1. In Simple Words
**Analogy: a fire brigade.** Smoke detectors (detection rules) raise the alarm; the call centre (alert routing) sends the right crew; the crew follows drilled procedures (runbooks): contain the fire, rescue people, put it out; afterwards investigators find the cause and update building codes (post-incident review). Nobody improvises the plan while the building burns.

| Fire brigade | Security operations |
|---|---|
| Smoke detector | Detection rule on logs and metrics |
| Call centre | Alert routing to on-call |
| Crew roles | Incident commander, investigator, communicator |
| Drilled procedures | Runbooks |
| Contain, extinguish | Containment, eradication |
| Investigation and new codes | Blameless review and follow-up actions |

## 2. How It Works
**Good detection rules for BankLite** (start with a few high-signal ones):

| Rule | Signal of |
|---|---|
| > 20 failed logins for one account in 5 min | Brute force on an account |
| Many accounts with failures from one IP or ASN | Credential stuffing |
| One user receiving many 404/403 on distinct account IDs | IDOR probing |
| Refresh token reuse detected | Token theft |
| New payee + large transfer within minutes, from a new device | Account takeover fraud |
| Admin role granted or MFA reset by support | Privileged change (verify it was legitimate) |
| Spike in 5xx or validation errors on one endpoint | Fuzzing or attack in progress |
| Secret-manager access from an unexpected identity | Credential misuse |

**Alert quality**: every alert has an owner, a severity, a runbook link and enough context (user, IP, request IDs) to act. Tune or delete alerts that are never actionable.

**Incident lifecycle** (the classic phases from NIST SP 800-61 Rev. 2; Rev. 3, published in 2025, reorganizes them around the NIST Cybersecurity Framework 2.0 functions, but the practical steps are the same; verify current version):
1. **Prepare**: on-call rota, runbooks, access to logs, contact list, practice exercises.
2. **Detect and analyze**: confirm it is real, assess scope and severity.
3. **Contain**: stop the bleeding: block an IP range, disable a feature flag, revoke sessions and tokens, rotate a key.
4. **Eradicate and recover**: fix the root cause, restore normal service, monitor closely.
5. **Post-incident review**: blameless write-up, timeline, root causes, follow-up actions with owners.

**Roles in a small team**: an incident commander (coordinates, decides), an investigator (works the technical problem), a communicator (updates stakeholders, customers and, where required, regulators; data breach notification deadlines vary by law, e.g. 72 hours under GDPR for notifying the authority).

**Preserve evidence**: snapshot logs and affected systems before changing them where possible; keep a timeline as you go.

## 3. Worked Example
**Scenario**: Saturday 02:10, the alert "refresh token reuse detected" fires for 40 different customers within 15 minutes.

| Time | Action | Phase |
|---|---|---|
| 02:12 | On-call acknowledges; opens incident channel, becomes incident commander | Detect |
| 02:20 | Logs (by `request_id`) show reused tokens all come from one ASN, and all victims logged in via the same third-party "budget app" integration | Analyze |
| 02:25 | Reuse detection already revoked those token families. Commander disables the integration's OAuth client and blocks the ASN at the edge | Contain |
| 02:40 | Check for damage: any transfers or payee changes from the attacker sessions before revocation? Two payee additions found and reversed; transfers held by the new-payee cooling-off rule | Analyze/Recover |
| 03:30 | Integration partner contacted; they confirm a breach of their token storage | Analyze |
| Monday | Affected customers notified; partner re-onboarded with sender-constrained tokens; legal assesses notification duties | Recover |
| +1 week | Blameless review | Review |

Review outcomes (follow-ups with owners): require partners to use sender-constrained tokens (DPoP or mTLS); per-partner anomaly alert; runbook "Disable a partner integration" added with exact steps; tabletop exercise scheduled.

What made this go well: refresh token rotation with reuse detection (Phase 5) both detected and contained the theft; the new-payee cooling-off period (an A06 design control) stopped money leaving; correlation IDs made the analysis fast.

## 4. Pitfalls
- **Alerts without runbooks.** On-call staff lose time deciding what to do at 2am. Write short runbooks for each alert.
- **Destroying evidence while fixing.** Rebuilding servers before snapshotting logs erases the trail. Preserve first where feasible.
- **Blame-focused reviews.** People hide mistakes next time. Focus on systems and conditions.
- **Never practicing.** The first real incident becomes the rehearsal. Run tabletop exercises.
- **Forgetting legal and customer communication.** Notification duties have deadlines. Involve legal and communications early.

## 5. Try It
1. Write the first three containment options for "an attacker is enumerating account IDs via `GET /api/accounts/{id}`".
2. Which information should every BankLite alert include?

<details><summary>Answer</summary>

1. Block or rate-limit the offending accounts/tokens and IPs; revoke the sessions used; if the endpoint is actually vulnerable, deploy the ownership fix or temporarily disable the endpoint with a feature flag. Then check which data was returned.
2. Rule name and severity, time window, affected user/account IDs, source IP/ASN, sample request IDs, a link to the relevant dashboard or query, and the runbook link.

</details>

## 6. Recall
Q: What are the phases of incident response?
A: Prepare, detect and analyze, contain, eradicate and recover, and post-incident review.

Q: What makes an alert actionable?
A: An owner, a severity, enough context to investigate, and a runbook.

Q: What is the purpose of a blameless post-incident review?
A: To find systemic causes and improvements without punishing individuals, so people report problems openly.

Q: What should you do before rebuilding a compromised system?
A: Preserve evidence such as logs and snapshots where feasible.

@@ 2 | MODULE | Build securely | Secure SDLC practices and secure architecture patterns | SHOULD
# Build securely

Individual fixes do not scale; habits and structures do. The secure SDLC topic places every practice from this plan into the stage of development where it is cheapest: requirements, design, coding, testing, release and operations, with a maturity view so you can improve step by step. The architecture topic looks at patterns that make whole classes of bugs less likely: backend-for-frontend, API gateways, zero trust between services, segmentation and secure-by-default "paved road" templates. These are the topics where your architecture studies and security meet.

@@ 3 | TOPIC | Secure SDLC and Security Requirements | Security activities per lifecycle stage, ASVS-based requirements, security champions and maturity models | SHOULD
# Secure SDLC and Security Requirements

## 1. In Simple Words
**Analogy: building safety into a car from the drawing board.** Car makers do not build a car and then bolt on airbags at the end. Safety requirements are in the first sketches, crash simulations run during design, parts are tested as they are made, and finished cars are crash-tested before sale. A secure software development lifecycle (SDLC) does the same: security activities at every stage, each catching problems when they are cheapest to fix.

| Car making | Software |
|---|---|
| Safety requirements in the brief | Security requirements in stories |
| Crash simulations | Threat modeling |
| Quality checks on the line | Code review, SAST, SCA in CI |
| Crash tests before sale | DAST, pen tests, release gates |
| Recalls and field reports | Vulnerability management, incident response |

## 2. How It Works
**Activities by stage**

| Stage | Activities | From this plan |
|---|---|---|
| Requirements | Security requirements, abuse cases, data classification, compliance needs | Phases 1, 4 (A06) |
| Design | Threat modeling, secure architecture patterns, design review | Phase 1, this phase |
| Implementation | Secure coding standard, framework baselines, peer review, SAST, secret scanning | Phases 3–9, 10 |
| Verification | Security tests, SCA, DAST, pen testing | Phase 10 |
| Release | Release checklist, signed artifacts, configuration review | Phases 9, 10 |
| Operations | Logging, monitoring, incident response, patching, vulnerability disclosure | This phase |

**Security requirements from ASVS**: instead of inventing requirements, select OWASP ASVS requirements for your level (Level 1 baseline for all apps, Level 2 for apps handling sensitive data, which includes a banking app, Level 3 for the most critical; verify current version, ASVS 5.0). Turn them into acceptance criteria and test cases.

**Security in user stories**: add security acceptance criteria to stories that touch sensitive areas.

> Story: As a customer, I can add a payee.
> Security criteria: requires MFA step-up; payee cannot receive more than 500 in the first 24 hours; customer gets an email notification; event `payee.added` is audited; only the account holder can add payees (negative test).

**People**: security champions in each team (developers with extra security training who review designs and PRs and connect to the central security team); regular short training on real findings from your own codebase.

**Vulnerability disclosure**: a published way for outsiders to report issues (`security.txt` per RFC 9116, a disclosure policy), with a process for triage and fix timelines.

**Maturity models** such as OWASP SAMM help assess where you are and plan the next improvements (verify current version). Improve one practice at a time; a perfect process on paper that nobody follows is worse than a small one people use.

## 3. Worked Example
BankLite's "Definition of Done" for any story touching money, credentials or personal data:

```text
[ ] Security acceptance criteria written and met (from ASVS L2 where applicable)
[ ] Threat model updated if a trust boundary, data flow or new external party changed
[ ] Request/response DTOs with validation; no entity exposure
[ ] Authorization enforced in the policy layer; negative tests for other users' objects
[ ] Security events logged (no secrets); audit records for sensitive actions
[ ] Rate and resource limits defined
[ ] SAST, SCA and secret scan clean for new findings (high/critical)
[ ] Reviewed by a second developer using the security checklist; champion review for high-risk changes
[ ] Feature flag / kill switch for new money-moving features
```

A lightweight **risk-based trigger** decides how much process a change needs:

| Change | Process |
|---|---|
| Copy change in the UI | Normal review |
| New read endpoint on own data | Checklist review + authorization tests |
| New money movement, new external integration, auth changes | Threat model session, champion review, DAST, possibly pen test before launch |

This keeps security effort proportional, so teams do not see it as a blanket tax.

## 4. Pitfalls
- **Security only at the end ("pen test before go-live").** Late findings are expensive and often accepted as risk. Shift activities left.
- **Heavy process for every change.** Teams route around it. Use risk-based triggers.
- **Requirements like "the system shall be secure".** Untestable. Use specific requirements from ASVS.
- **Champions without time.** A title without allocated time changes nothing. Budget their hours.
- **No way for outsiders to report bugs.** Researchers then post publicly or give up. Publish `security.txt` and a policy.

## 5. Try It
1. Write security acceptance criteria for the story "As a customer I can change my email address."
2. Which SDLC stage is cheapest for catching the "check-then-debit race" and how?

<details><summary>Answer</summary>

1. Requires re-authentication or MFA; confirmation link sent to the *new* address and a notification to the *old* address with a way to cancel; the old address remains active until confirmed; password reset emails are not sent to the new address for 24 hours; the event is audited; rate limited.
2. Design: threat modeling/abuse cases ("two transfers at once") lead to the atomic-update design before any code is written. Next cheapest is code review with the money-movement checklist, then a concurrency test.

</details>

## 6. Recall
Q: What is a secure SDLC?
A: A development lifecycle with security activities at every stage, from requirements to operations.

Q: How can ASVS be used in requirements?
A: Select requirements for the app's level and turn them into acceptance criteria and tests.

Q: What is a security champion?
A: A developer in a product team with extra security training who reviews designs and code and links to the security team.

Q: Why use risk-based triggers for security activities?
A: To spend effort proportionally, so high-risk changes get deep review without burdening trivial ones.

@@ 3 | TOPIC | Secure Architecture Patterns | Backend-for-frontend, gateways, zero trust, segmentation, tenancy and paved roads | SHOULD
# Secure Architecture Patterns

## 1. In Simple Words
**Analogy: the layout of a bank branch.** A good branch layout makes security natural: customers wait in a public hall, talk to tellers through a counter, cash stays behind locked doors that only certain staff can open, and the vault is in its own room with its own lock and camera. Security does not depend on every employee remembering every rule; the building itself channels people correctly. Secure architecture patterns do the same for software.

| Bank branch | Architecture |
|---|---|
| Public hall and counter | Edge: CDN/WAF, API gateway, BFF |
| Teller acting for the customer | Backend-for-frontend holding tokens server-side |
| Staff-only doors with badge readers | Zero trust: every service authenticates and authorizes calls |
| Separate vault room | Network segmentation and isolated data stores |
| Standard branch blueprint | Paved road templates |

## 2. How It Works
**Patterns and what they prevent**

| Pattern | What it does | Prevents or limits |
|---|---|---|
| Backend-for-frontend (BFF) | Browser talks to its own backend with a session cookie; BFF holds OAuth tokens and calls APIs | Token theft from browser storage via XSS; CORS complexity |
| API gateway | Central authentication, rate limits, schema validation, routing of documented endpoints only | Unauthenticated access, inventory gaps (API9), resource abuse |
| Zero trust | No implicit trust from network location; each call authenticated (mTLS, tokens) and authorized | Lateral movement after one compromise; SSRF to internal APIs |
| Segmentation | Networks and accounts split by tier and sensitivity; databases reachable only from their service | Blast radius of a breach |
| Data minimization and tokenization | Sensitive data held in one small, hardened service; others hold tokens | Wide exposure of card numbers or national IDs |
| Multi-tenant isolation | Tenant ID enforced in every layer (token, query, RLS) or separate databases for large tenants | Cross-tenant leaks |
| Event-driven with signed or authenticated messages | Consumers validate producers and schemas | Poisoned messages, spoofed events |
| Paved road / golden path | Service templates with security baselines built in | Each team rediscovering (or forgetting) controls |
| Immutable infrastructure | Servers replaced, not patched by hand; config as code | Drift and unreviewed changes |

**Trade-offs to discuss in an architecture review**
- Gateways centralize control but can become a single point of failure and a bottleneck; keep object-level authorization in services.
- Zero trust adds certificate and token management; service meshes automate it at an operational cost.
- Tokenization services add a dependency on a highly available, highly secured component.
- More segmentation means more network rules to manage; infrastructure-as-code with review keeps it sane.

**Security in architecture decision records (ADRs)**: for every significant decision, record the security consequences (new trust boundaries, data flows, controls required) next to performance and cost.

## 3. Worked Example
BankLite's target architecture after this plan:

```mermaid
flowchart LR
    B["Browser"] -->|"HTTPS, __Host- session cookie"| E["CDN / WAF"]
    E --> W["banklite-web (BFF, Express)"]
    W -->|"session in"| R[("Redis")]
    W -->|"OAuth access token, mTLS"| G["API gateway: authN, rate limits, schemas"]
    G --> A["banklite-api (Spring Boot)"]
    A -->|"least-privilege role, RLS"| D[("PostgreSQL")]
    A -->|"tokenize / detokenize"| T["PII vault service"]
    T --> K["KMS"]
    A -->|"signed events"| Q[("Event bus")]
    Q --> N["Notification service"]
    S["Support console (OIDC + MFA)"] --> G
    A -->|"egress proxy allow list"| P["Partners"]
```

How each element maps to earlier phases:

| Element | Control | Phase |
|---|---|---|
| BFF with Redis sessions | No tokens in the browser, HttpOnly cookies, CSRF | 2, 5, 9 |
| Gateway | Authentication, rate limits, schema validation, inventory | 8 |
| `banklite-api` policies + RLS | Object-level authorization in depth | 6 |
| PII vault + KMS | Encryption and tokenization of national IDs | 7 |
| mTLS + service tokens | Zero trust between services | 9 |
| Egress proxy | SSRF containment, partner allow list | 4, 8 |
| Signed events | Integrity of asynchronous messages | 4 (A08) |
| Support console via OIDC with MFA | Strong staff authentication, audited actions | 5, 11 |

An ADR excerpt: *"Decision: national IDs are stored only in the PII vault service; other services store a token. Security consequences: a breach of `banklite-api`'s database no longer exposes national IDs; the vault becomes a critical dependency and requires its own threat model, strict access policies, and availability target."*

## 4. Pitfalls
- **Relying on the perimeter.** Once inside, flat networks let attackers move freely. Assume breach and authenticate internally.
- **Putting all authorization in the gateway.** It cannot know ownership. Keep object-level checks in services.
- **Tokens in the browser "because SPAs do that".** A BFF removes a whole class of token theft. Consider it for high-value apps.
- **Paved roads that are optional and outdated.** Teams fork once and drift. Maintain templates and make them the easiest option.
- **Security missing from ADRs.** Decisions then create trust boundaries nobody threat-modeled. Add a security consequences section.

## 5. Try It
1. Which BankLite risks does the BFF pattern reduce, and which new component must be protected because of it?
2. Write the "security consequences" line for an ADR choosing Kafka for transfer events.

<details><summary>Answer</summary>

1. It removes tokens from browser storage (XSS token theft), avoids CORS for the front end, and centralizes CSRF and session handling. The BFF and its Redis session store become high-value components that need hardening and monitoring.
2. Example: "Transfer events contain account IDs and amounts: topics require TLS and per-service ACLs (producer: `banklite-api` only; consumers: notification and ledger); consumers validate schemas and treat events as untrusted input; retention limited to 7 days; event payloads exclude personal data beyond IDs."

</details>

## 6. Recall
Q: What does the backend-for-frontend pattern protect against?
A: Token theft from the browser, since the BFF keeps OAuth tokens server-side and uses an HttpOnly session cookie.

Q: What is zero trust in service architecture?
A: No implicit trust based on network location; every call is authenticated and authorized.

Q: Why should object-level authorization stay in services rather than the gateway?
A: Only the service has the business data needed to decide ownership.

Q: What is a paved road?
A: A maintained, secure-by-default template or platform path that makes the secure option the easiest one.

@@ 2 | MODULE | Capstone: secure BankLite end to end | Threat-model the whole system, then harden and verify it | MUST
# Capstone: secure BankLite end to end

Two topics, best done over several sessions. Part 1 is a full threat model of BankLite: scope, data-flow diagram, STRIDE per trust boundary, ratings, and a prioritized backlog that references the OWASP Top 10 and API Top 10. Part 2 takes that backlog and works through it: fixes mapped to the topics in this plan, tests and scans that prove each fix, and a release checklist. Treat it like a real engagement: write the artifacts down (Mermaid diagram, tables, ADRs, tests), because producing them is the skill you want to keep.

@@ 3 | TOPIC | Capstone Part 1: Threat Model BankLite | Scope, data-flow diagram, STRIDE per boundary, ratings and a prioritized backlog | MUST
# Capstone Part 1: Threat Model BankLite

## 1. In Simple Words
**Analogy: a home security survey before moving in.** A security adviser walks through the whole house with you: every door, window and garage entrance, where valuables are kept, who has keys, what the neighbourhood is like. They write down each weakness, how likely and how bad it is, and what to fix first. This capstone is that survey for BankLite, done with the tools from Phase 1 and the knowledge from every phase since.

| Home survey | Threat model |
|---|---|
| Floor plan | Data-flow diagram |
| Valuables | Assets and data classification |
| Doors and windows | Entry points and trust boundaries |
| Weakness list | STRIDE threats |
| "Fix the back door first" | Risk-rated backlog |

## 2. How It Works
**Step 1: Scope and assets.** In scope: customer web app (`banklite-web`), core API (`banklite-api`), support console, PostgreSQL, Redis, event bus, notification service, identity provider integration, card-processor webhook, partner statement import. Assets: money (balances, transfers), customer PII (name, contact, national ID), credentials (password hashes, MFA secrets, passkeys, tokens, sessions), keys and secrets, audit logs, availability of transfers.

**Step 2: Data-flow diagram.** Draw external entities (customer, support staff, card processor, partner bank, identity provider), processes, stores and flows, and mark trust boundaries: internet/edge, edge/application, application/data, application/partners, staff/console.

**Step 3: STRIDE per boundary crossing.** For each flow that crosses a boundary, walk S-T-R-I-D-E and write threats as "actor can ... by ... causing ...".

**Step 4: Map to known categories.** Tag each threat with OWASP Top 10:2025 and API Security Top 10 IDs. This checks coverage: any category with no threats deserves a second look.

**Step 5: Rate and prioritize.** Likelihood x impact on a 1–5 scale; mark chains (two mediums that combine into a critical).

**Step 6: Record assumptions and out-of-scope items.** For example "the identity provider is trusted and separately assessed", "physical security of the data centre is out of scope".

**Deliverables**: `threat-model.md` in the repo containing the DFD (Mermaid), assets table, threats table with IDs, ratings, mitigations and owners, and assumptions.

## 3. Worked Example
**DFD** (simplified):

```mermaid
flowchart LR
    C["Customer"] -->|"1 HTTPS"| W["banklite-web"]
    ST["Support staff"] -->|"2 HTTPS + OIDC"| SC["Support console"]
    W -->|"3 token + mTLS"| A["banklite-api"]
    SC -->|"4 token"| A
    A -->|"5 SQL"| D[("PostgreSQL")]
    W -->|"6"| R[("Redis sessions")]
    CP["Card processor"] -->|"7 webhook"| A
    A -->|"8 fetch CSV"| PB["Partner bank"]
    A -->|"9 events"| Q[("Event bus")]
    IDP["Identity provider"] -.->|"10 tokens, JWKS"| W
```

**Threat table excerpt** (fill the full version yourself):

| ID | Flow | STRIDE | Threat | OWASP | L | I | Risk | Mitigation (topic) |
|---|---|---|---|---|---|---|---|---|
| T01 | 1 | S | Credential stuffing takes over customer accounts | A07 | 5 | 5 | 25 | Rate limits per account/IP, MFA, breached-password check (*A07*, *MFA*) |
| T02 | 3 | E/I | Customer reads or transfers from others' accounts by changing IDs | A01, API1 | 4 | 5 | 20 | Scoped queries, policy layer, RLS, negative tests (*IDOR*) |
| T03 | 3 | T | Concurrent transfers overdraw account | A06 | 3 | 5 | 15 | Atomic conditional update, idempotency key (*A06*) |
| T04 | 7 | S/T | Forged webhook freezes or unfreezes cards | A08 | 3 | 4 | 12 | HMAC with timestamp, raw-body verification (*Hashing, MACs and Encryption*) |
| T05 | 8 | E | Import URL used to reach metadata service | A01 (SSRF), API7 | 3 | 5 | 15 | Host allow list, IP checks, no redirects, egress proxy (*SSRF*) |
| T06 | 2 | E | Support agent abuses access to view customer data | A01 | 2 | 4 | 8 | Ticket-bound access, audit trail, alerts (*ABAC*, *Audit trails*) |
| T07 | 6 | I | Redis reachable from other workloads; sessions stolen | A02 | 2 | 5 | 10 | Private network, AUTH/TLS, network policy (*Sessions*) |
| T08 | 1 | I | Stored XSS in payee nickname in support console | A05 | 3 | 4 | 12 | Output encoding, CSP with nonces (*XSS*, *Security headers*) |
| T09 | all | R | Disputed transfer cannot be attributed | A09 | 3 | 3 | 9 | Audit trail in same transaction, correlation IDs (*Audit trails*) |
| T10 | 9 | T | Spoofed event triggers notifications or ledger entries | A08 | 2 | 4 | 8 | Topic ACLs per service, schema validation (*Secure architecture*) |
| T11 | build | T | Malicious dependency in `banklite-web` | A03 | 2 | 5 | 10 | Lockfile, `npm ci --ignore-scripts`, SCA, scoped registry (*Dependency security*) |
| T12 | 3 | D | Statement export endpoint exhausts CPU | API4 | 3 | 3 | 9 | Quotas, async generation, limits (*Rate limiting*) |

**Chain check**: T08 (stored XSS in the console) + T06 (support access) = an attacker plants script in a payee nickname that runs in a support agent's browser with support privileges. Combined risk is higher than either alone: raise T08 to critical.

**Coverage check**: A10 (exceptional conditions) has no threat yet. Add T13: "fraud-check timeout lets transfers through (fail open)", L3 x I5 = 15.

## 4. Pitfalls
- **Starting with tools instead of the diagram.** Scans find what scanners find. The DFD shows where to look.
- **Too abstract threats.** "Data breach" is not actionable. Name the flow, actor and method.
- **Skipping staff and partners.** Insiders and integrations are frequent breach paths. Include them as external entities.
- **Ignoring chains.** Individually medium issues can combine. Check pairs that share a component.
- **A model nobody maintains.** Store it in the repo and update it in design reviews.

## 5. Try It
1. Complete STRIDE for flow 10 (identity provider tokens and JWKS to `banklite-web`): give one threat each for S, T and D.
2. Rate T13 and decide whether it blocks release.

<details><summary>Answer</summary>

1. S: tokens from another issuer or tenant accepted (validate `iss` against an allow list). T: JWKS fetched over an insecure channel and replaced (HTTPS with certificate validation, pinned issuer URL). D: identity provider outage prevents all logins (existing sessions continue, clear error page, provider SLA, monitoring).
2. Likelihood 3 (vendor timeouts happen), impact 5 (unchecked fraudulent transfers), risk 15: critical. It blocks release until the check fails closed with a manual review queue.

</details>

## 6. Recall
Q: What are the six steps of the capstone threat model?
A: Scope and assets, data-flow diagram, STRIDE per boundary crossing, mapping to OWASP categories, rating and prioritizing, and recording assumptions.

Q: Why map threats to OWASP Top 10 and API Top 10 categories?
A: To check coverage; categories with no threats prompt a second look.

Q: What is a threat chain?
A: Two or more weaknesses that combine into a higher risk than each alone.

Q: Where should the threat model live?
A: In the repository next to the code, updated with design changes.

@@ 3 | TOPIC | Capstone Part 2: Harden and Verify BankLite | Fix plan, mapping fixes to controls, verification evidence and a release checklist | MUST
# Capstone Part 2: Harden and Verify BankLite

## 1. In Simple Words
**Analogy: fixing the house and getting the inspection certificate.** After the survey, a builder fixes the issues in priority order, and an inspector checks each fix and signs a certificate listing what was verified. You do not just say "we fixed the back door"; you show the new lock, the receipt and the test that it holds. Hardening BankLite works the same way: every fix comes with evidence.

| House | BankLite |
|---|---|
| Survey findings | Threat backlog from Part 1 |
| Builder's work order | Fix plan by priority |
| Receipts and photos | Pull requests, configs, ADRs |
| Inspector's tests | Security tests, scans, review sign-off |
| Certificate | Release checklist and residual-risk record |

## 2. How It Works
**Step 1: Plan by risk.** Critical first (T01, T02, T03, T05, T08, T13), then high, then medium. Group fixes that share a mechanism (for example, all ownership checks through one policy component).

**Step 2: Fix at the right layer.** Prefer fixes that remove a class of bugs over one-off patches:

| Instead of | Prefer |
|---|---|
| Adding an ownership `if` in one controller | A policy component + scoped repository methods + RLS + a test matrix |
| Escaping one field | Auto-escaping templates everywhere, banning `th:utext` with a SAST rule, CSP |
| Rotating one leaked secret | Secret manager + dynamic credentials + secret scanning |

**Step 3: Verify every fix with evidence.**

| Evidence type | Example |
|---|---|
| Automated test | `customerCannotReadOtherCustomersStatement`, `parallelDebitsCannotOverdraw` |
| Configuration test | Headers, cookie flags, Actuator exposure, error format |
| Scan result | SAST custom rule passes; SCA clean for high/critical; ZAP baseline with no FAIL rules |
| Review | Security checklist completed on the PR; champion sign-off |
| Monitoring | Alert rule exists and was tested with synthetic events |

**Step 4: Record residual risk.** Items accepted for now, with owner and review date.

**Step 5: Release checklist** before go-live and for every major release.

## 3. Worked Example
**Fix plan with evidence** (excerpt):

| Threat | Fix | Evidence |
|---|---|---|
| T01 credential stuffing | Per-account and per-IP limits on login; TOTP and passkeys; breached-password check at sign-up and change | Rate-limit test returns 429 after the threshold; MFA-pending session cannot call `/api/**`; alert rule "failed logins per account" fires in staging |
| T02 IDOR | `AccountPolicy` + `findByIdAndOwnerId`-style queries + RLS on statements | Authorization matrix tests for every account-scoped endpoint (own: 200, other: 404); RLS test with a raw query as the app role returns 0 rows for another user |
| T03 race | Atomic conditional debit, idempotency key with unique constraint, `CHECK (balance >= 0)` | `parallelDebitsCannotOverdraw` passes 50 runs in CI |
| T05 SSRF | Host allow list, IP checks, redirects disabled, egress proxy, IMDSv2 enforced | Unit tests for rejected URLs (http scheme, other host, private IP); egress proxy denies non-allow-listed hosts in staging |
| T08 stored XSS | `th:text` everywhere, Semgrep rule banning `th:utext` on user data, CSP with nonces in console | Template test renders `<b>x</b>` as text; ZAP shows CSP on all console pages |
| T13 fail open | Fraud check fails closed into manual review queue | Test with mocked timeout asserts transfer status `HELD` |

**Release checklist for BankLite** (store it in the repo and tick it per release):

```text
Identity and access
[ ] All endpoints deny by default; matcher order reviewed
[ ] Authorization matrix tests pass for all account-scoped endpoints
[ ] MFA enforced on every login path; step-up on new payee and large transfers
[ ] Sessions: __Host- cookie, Secure, HttpOnly, SameSite; regenerate on login; idle and absolute timeouts

Input, output and errors
[ ] Request/response DTOs; unknown properties rejected
[ ] Parameterized queries only (SAST rule clean)
[ ] Generic error responses with error IDs; no stack traces
[ ] Fail-closed behaviour tested for fraud and permission services

Configuration
[ ] Security headers and CSP verified by tests and ZAP baseline
[ ] Actuator on management port, minimal exposure
[ ] CORS disabled or exact origins only
[ ] TLS 1.2+ externally; mTLS or tokens internally

Data and secrets
[ ] National IDs encrypted/tokenized; keys in KMS; rotation documented
[ ] No secrets in repo or images (secret scan clean); dynamic DB credentials
[ ] Least-privilege DB role; RLS on statements and audit table append-only

Supply chain
[ ] Lockfiles committed; npm ci; SCA clean for high/critical in runtime scope
[ ] SBOM generated and stored; images signed and verified at deploy

Detection and response
[ ] Security events and audit trail in place; redaction configured
[ ] Alert rules tested; runbooks linked; on-call assigned
[ ] Residual risks recorded with owners and review dates
```

**Residual risk example**: "T06 support abuse: ticket-bound access is planned for next quarter; until then, all support views are audited and a weekly review samples 5% of accesses. Owner: support lead. Review: end of quarter."

## 4. Pitfalls
- **Fixing symptoms one by one.** The same bug reappears elsewhere. Fix the pattern and add a rule or test that catches recurrences.
- **"Fixed" without evidence.** Claims without tests rot. Attach a test, scan or config check to every fix.
- **Checklist theatre.** Ticking boxes without checking defeats the purpose. Link each item to its evidence.
- **Hiding residual risk.** Unrecorded accepted risks surprise everyone later. Record them with owners and dates.
- **Treating the capstone as done forever.** New features change the threat model. Re-run Part 1 for significant changes.

## 5. Try It
1. Choose one high-risk threat from your Part 1 table that is not in the excerpt above and write its fix and evidence row.
2. Which three checklist items would you automate first so that they cannot regress?

<details><summary>Answer</summary>

1. Example: T04 forged webhook. Fix: HMAC-SHA256 over `timestamp.rawBody` with a per-partner secret from the secret manager, a 5-minute window, constant-time comparison, and replay protection by storing processed event IDs. Evidence: tests for a valid signature (200), a modified body (401), an old timestamp (401) and a duplicate event ID (200, but ignored); secret rotation procedure documented.
2. Authorization matrix tests (catch IDOR regressions), header/cookie/error-format tests (catch configuration drift), and SAST plus SCA gates in CI (catch injection patterns and vulnerable dependencies). All run on every PR.

</details>

## 6. Recall
Q: Why prefer fixes that remove a class of bugs?
A: They prevent the same weakness from recurring elsewhere, unlike one-off patches.

Q: What counts as evidence that a security fix works?
A: Automated tests, configuration tests, clean scan results, review sign-off and tested alerts.

Q: What should a residual-risk record contain?
A: The risk, the reason it is accepted, compensating controls, an owner and a review date.

Q: When should the BankLite threat model be revisited?
A: Whenever significant features, trust boundaries, data flows or external parties change.
