@@ 1 | MODULE | Phase 8 — API Security | OWASP API Security Top 10, property-level authorization, rate limiting, validation and business flows | MUST
# Phase 8: API Security

BankLite is mostly APIs: the browser app, the mobile app, partners and internal services all talk JSON over HTTP. APIs expose business logic and object IDs directly, have no UI to "hide" anything, and are called by scripts at machine speed. OWASP therefore keeps a separate list, the **OWASP API Security Top 10** (2023 edition at the time of writing; verify current version).

This phase starts with an overview of that list and then goes deep on the API risks not already covered by the authorization phase: property-level authorization (mass assignment and excessive data exposure), resource consumption and rate limiting, input validation with schemas, and finally the "business" risks: sensitive flows that bots abuse, forgotten API versions, and trusting third-party APIs too much.

Object-level authorization (API1, BOLA) was covered in *IDOR and Object-Level Authorization*; function-level authorization (API5) in *Authorization Models and RBAC* and *Enforcing Authorization in Spring and Express*.

@@ 2 | MODULE | API risks and controls | The API Top 10 and the controls every BankLite endpoint needs | MUST
# API risks and controls

Read the overview first to map each API risk to the topic where it is handled. Then work through the four control topics. Together they give a checklist for every new BankLite endpoint: who may call it (authentication), which objects and properties they may touch (authorization), what input shapes are allowed (schema validation), how often and how much (rate and resource limits), and how bots could abuse the business flow behind it.

@@ 3 | TOPIC | OWASP API Security Top 10 Overview | The ten API risks, how they differ from the web Top 10 and where each is handled | MUST
# OWASP API Security Top 10 Overview

## 1. In Simple Words
**Analogy: a restaurant's kitchen hatch versus its dining room.** The dining room (web UI) has waiters who only show you the menu and bring what you ordered. The kitchen hatch (API) lets anyone who knows the order codes ask for anything directly: "dish 42, extra portion, deliver to table 9". Without a strict chef at the hatch, people order dishes for other tables, ask for 500 portions, or use old codes from a menu that was retired years ago.

| Restaurant | API |
|---|---|
| Order codes | Endpoints and object IDs |
| "Deliver to table 9" | Acting on another user's object (BOLA) |
| "Also tell me the recipe" | Requesting hidden properties |
| 500 portions | Unrestricted resource consumption |
| Old menu codes still work | Forgotten API versions |
| Ingredients from a dodgy supplier | Unsafe consumption of third-party APIs |

## 2. How It Works
**The 2023 list** (verify current version):

| ID | Risk | Meaning | Covered in |
|---|---|---|---|
| API1 | Broken Object Level Authorization (BOLA) | Acting on objects by ID without ownership check | *IDOR and Object-Level Authorization* |
| API2 | Broken Authentication | Weak token, credential and session handling | Phase 5 |
| API3 | Broken Object Property Level Authorization (BOPLA) | Reading or writing properties the caller should not (mass assignment, excessive data exposure) | *BOPLA: Mass Assignment and Excessive Data Exposure* |
| API4 | Unrestricted Resource Consumption | No limits on requests, payload size, page size, costly operations, or paid third-party calls | *Rate Limiting and Resource Consumption* |
| API5 | Broken Function Level Authorization | Calling admin or privileged functions | Phase 6 |
| API6 | Unrestricted Access to Sensitive Business Flows | Automated abuse of legitimate flows (sign-up bonuses, buying out stock) | *Business Flows, Inventory and Third-Party APIs* |
| API7 | Server-Side Request Forgery | API fetches attacker-chosen URLs | *SSRF in Depth* |
| API8 | Security Misconfiguration | CORS, headers, verbose errors, unpatched stacks | *A02 Security Misconfiguration*, Phase 9 |
| API9 | Improper Inventory Management | Unknown, old or undocumented endpoints and environments | *Business Flows, Inventory and Third-Party APIs* |
| API10 | Unsafe Consumption of APIs | Trusting data from third-party APIs without validation | *Business Flows, Inventory and Third-Party APIs* |

**Why APIs need their own list**
- APIs expose IDs and properties directly, so authorization at object and property level dominates.
- Clients are often scripts, so rate and business-flow abuse matter more.
- APIs multiply: versions, internal and partner APIs, staging copies. Inventory is a real problem.
- APIs consume other APIs, so trust flows in both directions.

**GraphQL and gRPC** have the same risks plus specifics: GraphQL needs depth and complexity limits, field-level authorization and usually disabled introspection in production; gRPC needs the same authentication and authorization as REST, plus message size limits.

## 3. Worked Example
Review BankLite's `GET /api/v2/customers/{id}` with the list in hand:

```http
GET /api/v2/customers/7d1e... HTTP/1.1
Authorization: Bearer eyJ...

200 OK
{"id":"7d1e...","name":"Alice Doe","email":"alice@example.com",
 "nationalId":"AB123456C","riskScore":0.12,"kycNotes":"...","passwordHash":"$argon2id$..."}
```

| Check | Finding |
|---|---|
| API1 | Works for any customer ID, not only your own: BOLA |
| API3 | Returns `nationalId`, `riskScore`, `kycNotes`, `passwordHash`: excessive data exposure |
| API4 | No rate limit; endpoint can be scraped |
| API9 | `/api/v1/customers/{id}` still live and returns the same data without auth on staging |
| API8 | Response lacks `Cache-Control: no-store` |

Fixes: scope by the caller (`/api/v2/me` for customers), a response DTO with only `id`, `name`, `email`, a per-user rate limit, retire v1 and staging exposure, and add `no-store`. Each fix is detailed in the following topics.

## 4. Pitfalls
- **Using only the web Top 10 for APIs.** It underweights property-level authorization, inventory and business-flow abuse. Use both lists.
- **Relying on the API gateway for everything.** Gateways handle authentication, rate limits and schemas well, but cannot know object ownership. Authorization stays in the service.
- **Assuming internal APIs are safe.** Internal APIs are reachable through SSRF and compromised services. Apply the same checks.
- **Leaving GraphQL introspection and unbounded queries on.** Add depth/complexity limits and field-level authorization.

## 5. Try It
1. Classify: "The mobile app's old `/api/v1/transfers` endpoint skips the daily limit check that v2 enforces."
2. Classify: "BankLite stores the address returned by a postcode-lookup API directly in HTML without encoding."

<details><summary>Answer</summary>

1. API9 Improper Inventory Management (an old version with weaker controls), with an API6 business-flow aspect.
2. API10 Unsafe Consumption of APIs (third-party data trusted without validation or encoding), leading to stored XSS.

</details>

## 6. Recall
Q: What is API1 in the OWASP API Security Top 10?
A: Broken Object Level Authorization (BOLA): accessing objects by ID without an ownership check.

Q: What does BOPLA cover?
A: Reading or writing object properties the caller should not, including mass assignment and excessive data exposure.

Q: What is improper inventory management?
A: Not knowing all your API endpoints, versions and environments, so old or undocumented ones stay exposed.

Q: Why can't an API gateway solve BOLA?
A: Ownership depends on business data inside the service, which the gateway does not have.

@@ 3 | TOPIC | BOPLA: Mass Assignment and Excessive Data Exposure | Request DTOs, response DTOs, field-level rules and Jackson and Express patterns | MUST
# BOPLA: Mass Assignment and Excessive Data Exposure

## 1. In Simple Words
**Analogy: a form at the bank counter.** The customer fills in a change-of-address form. A careless clerk types *every* box the customer wrote on into the system, including a box the customer drew themselves labelled "credit limit: 1,000,000" (mass assignment). Another careless clerk answers "what's my address on file?" by photocopying the entire customer file, internal notes and all (excessive data exposure). A good clerk copies only the boxes that belong on the form and shows only what the customer may see.

| Bank counter | API |
|---|---|
| Boxes on the official form | Allowed request fields (request DTO) |
| Box the customer drew themselves | Extra JSON property like `"role"` or `"creditLimit"` |
| Copying every box into the system | Binding request JSON straight onto an entity |
| Photocopying the whole file | Serializing the entity in the response |
| Printing only the address | Response DTO |

## 2. How It Works
**Mass assignment (write side)**: frameworks map JSON to objects automatically. If the target is your JPA entity or a database row object, any field the client sends can be set: `role`, `verified`, `ownerId`, `balance`, `creditLimit`.

**Excessive data exposure (read side)**: returning the full entity and expecting the front end to hide fields. Anyone can read the raw JSON.

**Fixes**

| Fix | How |
|---|---|
| Separate request DTOs per use case | `UpdateProfileRequest` has only `phone` and `address` |
| Reject unknown properties | Jackson `FAIL_ON_UNKNOWN_PROPERTIES=true` (Spring Boot sets it to false by default); JSON Schema `additionalProperties: false`; zod `.strict()` |
| Separate response DTOs per audience | `CustomerSelfView`, `CustomerSupportView` (masked national ID), never the entity |
| Field-level authorization | Some fields writable only by some roles; check in the service |
| Mask or omit sensitive fields | Last 4 digits only; omit hashes, internal scores and notes |
| GraphQL | Field-level authorization in resolvers or directives |

**Why not `@JsonIgnore` on entities?** It works for one view, but the same entity is used in many places, and a new field is exposed by default. Explicit DTOs are allow lists: new entity fields stay hidden until you add them.

## 3. Worked Example
**Vulnerable** profile update in `banklite-api`:

```java
@PutMapping("/api/me")
Customer update(@RequestBody Customer body, @AuthenticationPrincipal Jwt jwt) {
    body.setId(UUID.fromString(jwt.getSubject()));
    return customerRepository.save(body);   // client can set role, kycStatus, creditLimit...
}                                           // ...and the response returns passwordHash, nationalId
```

**Fixed**: request DTO with only editable fields, explicit copy onto the loaded entity, response DTO with only visible fields.

```java
public record UpdateProfileRequest(
        @Pattern(regexp = "\\+[1-9][0-9]{7,14}") String phone,
        @Valid AddressDto address) {}

public record CustomerSelfView(UUID id, String name, String email, String phone, AddressDto address) {
    static CustomerSelfView from(Customer c) {
        return new CustomerSelfView(c.getId(), c.getName(), c.getEmail(), c.getPhone(),
                AddressDto.from(c.getAddress()));
    }
}

@PutMapping("/api/me")
CustomerSelfView update(@Valid @RequestBody UpdateProfileRequest req, @AuthenticationPrincipal Jwt jwt) {
    Customer c = customerRepository.findById(UUID.fromString(jwt.getSubject())).orElseThrow();
    if (req.phone() != null) c.setPhone(req.phone());
    if (req.address() != null) c.setAddress(req.address().toEntity());
    return CustomerSelfView.from(customerRepository.save(c));
}
```

Reject unknown fields globally so `{"role":"ADMIN"}` returns 400 instead of being silently ignored (useful for spotting probing):

```properties
spring.jackson.deserialization.fail-on-unknown-properties=true
```

**Express with zod**:

```js
import { z } from 'zod';

const UpdateProfile = z.object({
  phone: z.string().regex(/^\+[1-9][0-9]{7,14}$/).optional(),
  address: z.object({ line1: z.string().max(100), city: z.string().max(60), postcode: z.string().max(12) }).optional()
}).strict();                                    // unknown keys such as "role" cause a validation error

app.put('/api/me', requireAuth, async (req, res) => {
  const parsed = UpdateProfile.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: 'invalid_request' });
  const c = await customers.update(req.user.id, parsed.data);   // only validated keys
  res.json({ id: c.id, name: c.name, email: c.email, phone: c.phone, address: c.address });
});
```

## 4. Pitfalls
- **Binding requests to entities.** Every entity field becomes writable. Use request DTOs.
- **Returning entities.** New sensitive columns leak automatically. Use response DTOs as allow lists.
- **Filtering in the front end.** The JSON is visible in dev tools. Filter on the server.
- **One DTO for all roles.** Support staff and customers need different views. Create per-audience DTOs.
- **Silently ignoring unknown properties.** It hides probing and client bugs. Reject them where practical.

## 5. Try It
1. Which BankLite fields must never be in any customer-facing response?
2. A partner API needs `name` and `iban` of accounts the partner is authorized for. How do you build that response?

<details><summary>Answer</summary>

1. Password hash, MFA secrets, full national ID, internal risk scores, KYC notes, refresh token hashes, internal flags such as fraud holds (show a neutral status instead).
2. A dedicated `PartnerAccountView(name, iban)` record mapped from the entity after an authorization check that the partner has consent for that account.

</details>

## 6. Recall
Q: What is mass assignment?
A: Automatic binding of request fields onto internal objects, letting clients set properties like role or balance.

Q: What is excessive data exposure?
A: Returning more properties than the caller should see and relying on the client to hide them.

Q: Why are explicit DTOs better than @JsonIgnore on entities?
A: DTOs are allow lists, so new entity fields stay hidden until deliberately added.

Q: Which Spring Boot property rejects unknown JSON properties?
A: spring.jackson.deserialization.fail-on-unknown-properties=true.

@@ 3 | TOPIC | Rate Limiting and Resource Consumption | Token buckets, keys for limits, payload and page limits, timeouts and cost controls | MUST
# Rate Limiting and Resource Consumption

## 1. In Simple Words
**Analogy: a ticket roll at a deli counter.** Each customer can take a few tickets at once, and the machine adds a new ticket every few seconds. A queue jumper who grabs the whole roll gets stopped, and the counter keeps working for everyone. A token bucket rate limiter works exactly like that: a bucket holds tokens up to a capacity, refills at a steady rate, and each request spends one.

| Deli | Rate limiting |
|---|---|
| Tickets in the machine | Tokens in the bucket |
| Max tickets held | Capacity (burst size) |
| New ticket every few seconds | Refill rate |
| No ticket, no service | 429 Too Many Requests |
| One machine per counter | Limit per user, API key or IP |

API4 is wider than request rates: payload sizes, page sizes, expensive operations, file uploads and paid third-party calls (SMS, KYC checks) all need limits.

## 2. How It Works
**Algorithms**

| Algorithm | Behaviour | Notes |
|---|---|---|
| Fixed window | N requests per clock minute | Simple; allows bursts at window edges |
| Sliding window | N requests in any rolling minute | Smoother; slightly more state |
| Token bucket | Burst up to capacity, then steady rate | Most common; allows natural bursts |

**What to key on**

| Key | Use for |
|---|---|
| Authenticated user / API key | Most endpoints after login |
| Account or target identifier | Login (per username), password reset (per email), OTP verification |
| IP address | Anonymous endpoints; weak alone (botnets, shared NAT) |
| Global | Protect a dependency (e.g. total SMS sends per minute) |

**Where to enforce**: an API gateway or ingress for coarse limits; the application for business-aware limits (per account, per operation). With several instances, use a shared store (Redis) or the gateway, otherwise each instance has its own bucket.

**Other resource limits**
- Request body size (`server.tomcat.max-swallow-size`, `spring.servlet.multipart.max-file-size`; Express `express.json({ limit: '100kb' })`).
- Maximum page size (`size <= 100`), maximum items per batch request.
- Timeouts on every outbound call and DB query; connection pool limits.
- Regex and parsing limits (ReDoS, deep JSON nesting).
- Quotas on costly actions: SMS OTPs per number per hour, statement PDF generation per day.
- GraphQL query depth and complexity limits.

**Responses**: `429 Too Many Requests` with `Retry-After`; optionally `RateLimit` headers (IETF draft; verify current version).

## 3. Worked Example
A minimal token bucket in Java, run with a simulated clock so the behaviour is visible:

```java
public class TokenBucket {
    private final long capacity;
    private final double refillPerNano;
    private double tokens;
    private long lastNanos;

    TokenBucket(long capacity, long tokensPerMinute, long nowNanos) {
        this.capacity = capacity;
        this.refillPerNano = tokensPerMinute / 60_000_000_000.0;
        this.tokens = capacity;
        this.lastNanos = nowNanos;
    }

    synchronized boolean tryConsume(long nowNanos) {
        tokens = Math.min(capacity, tokens + (nowNanos - lastNanos) * refillPerNano);
        lastNanos = nowNanos;
        if (tokens >= 1) { tokens -= 1; return true; }
        return false;
    }

    public static void main(String[] args) {
        long t = 0;
        TokenBucket b = new TokenBucket(5, 10, t);           // burst of 5, then 10 per minute
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 7; i++) sb.append(b.tryConsume(t) ? "Y" : "N");
        System.out.println("burst at t=0s:  " + sb);
        t += 6_000_000_000L;                                  // 6 seconds later: 1 token refilled
        System.out.println("t=6s:  " + b.tryConsume(t) + " " + b.tryConsume(t));
        t += 30_000_000_000L;                                 // 30 more seconds: 5 tokens (capped at capacity 5)
        int ok = 0;
        for (int i = 0; i < 10; i++) if (b.tryConsume(t)) ok++;
        System.out.println("t=36s: allowed " + ok + " of 10");
    }
}
```

```text
burst at t=0s:  YYYYYNN
t=6s:  true false
t=36s: allowed 5 of 10
```

Five requests pass as a burst, then two are rejected. At 10 tokens per minute one token refills every 6 seconds. After 30 more seconds the bucket is full again (capacity 5), so 5 of 10 pass. In production use a library (Bucket4j for Java, with a Redis or JCache backend for clusters) or your gateway, not hand-written code; this is to understand the mechanics.

**Express** for `banklite-web`, using a shared Redis store so all instances share counts:

```js
import rateLimit from 'express-rate-limit';
import { RedisStore } from 'rate-limit-redis';

const otpLimiter = rateLimit({
  windowMs: 60 * 60 * 1000,               // 1 hour
  limit: 5,                                // 5 OTP sends per user per hour
  keyGenerator: req => `otp:${req.user.id}`,
  standardHeaders: 'draft-7',
  legacyHeaders: false,
  store: new RedisStore({ sendCommand: (...args) => redis.sendCommand(args) })
});

app.post('/api/mfa/sms/send', requireAuth, otpLimiter, sendOtpHandler);
app.use(express.json({ limit: '100kb' }));   // cap JSON body size for all routes
```

(Check the `express-rate-limit` and `rate-limit-redis` docs for your versions; option names have changed over time.)

## 4. Pitfalls
- **IP-only limits.** Botnets rotate IPs; offices share one IP. Combine per-user, per-target and per-IP keys.
- **In-memory limiters with many instances.** Each instance allows the full rate. Use a shared store or the gateway.
- **Forgetting costly side effects.** Unlimited SMS or KYC calls create real bills (SMS pumping fraud). Add quotas per number and globally.
- **Unbounded page sizes.** `?size=1000000` dumps the database. Cap and validate.
- **No timeouts.** One slow dependency exhausts threads. Set connect and read timeouts everywhere.

## 5. Try It
1. Choose rate-limit keys for BankLite's `POST /password-reset` (anonymous, takes an email).
2. Why might the same bucket for `GET /api/accounts` and `POST /api/transfers` be a poor choice?

<details><summary>Answer</summary>

1. Per target email (e.g. 3 per hour), per IP (e.g. 20 per hour), and a global cap on outgoing reset emails. Always return the same response whether or not the email exists.
2. They have very different cost and risk. Reads can have a generous limit; transfers need a tight one plus business limits (daily amount, number of new payees).

</details>

## 6. Recall
Q: How does a token bucket limiter work?
A: A bucket holds up to a capacity of tokens, refills at a fixed rate, and each request consumes one; empty means reject.

Q: What HTTP status signals rate limiting?
A: 429 Too Many Requests, ideally with a Retry-After header.

Q: Why is IP-based limiting alone weak?
A: Attackers rotate IPs and many legitimate users share IPs, so limits must also key on user or target.

Q: Name three resource limits besides request rate.
A: Request body size, maximum page size and timeouts on outbound calls and queries.

@@ 3 | TOPIC | Input Validation and Schema Enforcement | Allow-list validation, Bean Validation, OpenAPI schemas, canonicalization and file uploads | MUST
# Input Validation and Schema Enforcement

## 1. In Simple Words
**Analogy: a letterbox with a slot shaped for envelopes.** A letterbox slot accepts envelopes of a certain size and nothing else. Bricks, parcels and wet paint stay outside. Input validation is shaping the slot: decide exactly what valid input looks like (type, length, format, range) and reject everything else at the door, before it reaches the house.

| Letterbox | Validation |
|---|---|
| Slot size | Length and size limits |
| Envelope shape only | Type and format (UUID, IBAN, amount) |
| Approved senders list | Allow lists (currency codes) |
| Inspector checking contents | Business rules (amount within daily limit) |
| "Return to sender" | 400 Bad Request |

Validation reduces attack surface and catches bugs, but it is not a replacement for output encoding or parameterized queries.

## 2. How It Works
**Allow list, not block list**: define what is valid ("3-letter ISO currency code from this set") rather than what is bad ("no `<script>`"). Block lists are always incomplete.

**Layers of validation**

| Layer | Checks | Tool |
|---|---|---|
| Syntactic | Type, length, format, range, required fields, no unknown fields | JSON Schema / OpenAPI, Bean Validation, zod |
| Semantic | Business meaning: date in the future, amount within limit, currency supported | Service code |
| Authorization | May this caller use this value (owns this account)? | Policy layer |

**Canonicalize first**: normalize before validating. Unicode normalization (NFC/NFKC) for names and usernames, trimming, lower-casing emails for comparisons, resolving file paths before checking them. Otherwise an input can pass validation in one form and be interpreted in another.

**Specific input types**
- **Money**: `BigDecimal`/string decimal with fixed scale, positive, maximum; never floating point.
- **IDs**: UUID format; reject anything else early.
- **Emails, URLs**: validate format; for URLs also scheme allow list (`https:`) to block `javascript:`.
- **File paths**: never build paths from user input; if unavoidable, resolve and check the result stays inside a base directory.
- **File uploads**: limit size; check type by content (magic bytes), not just extension or `Content-Type`; store outside the web root with generated names; scan; serve from a separate domain with `Content-Disposition: attachment`.
- **Regex**: avoid patterns with nested quantifiers on untrusted input (ReDoS); bound input length first.

**Schema-first APIs**: define requests in OpenAPI and enforce them at the gateway or with middleware, so docs and validation agree.

## 3. Worked Example
**Spring Bean Validation** on the transfer request (from the STRIDE topic) plus a semantic check in the service:

```java
public record TransferRequest(
        @NotNull UUID fromAccountId,
        @NotNull UUID toAccountId,
        @NotNull @DecimalMin("0.01") @DecimalMax("10000.00") @Digits(integer = 7, fraction = 2)
        BigDecimal amount,
        @NotNull @Pattern(regexp = "EUR|GBP|USD") String currency,
        @Size(max = 140) @Pattern(regexp = "[\\p{L}\\p{N} .,'/-]*") String reference,
        @NotBlank @Size(max = 64) String idempotencyKey) {}

@PostMapping("/api/transfers")
ResponseEntity<TransferResult> create(@Valid @RequestBody TransferRequest req,
                                      @AuthenticationPrincipal Jwt jwt) {
    if (req.fromAccountId().equals(req.toAccountId())) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Accounts must differ"); // semantic rule
    }
    return ResponseEntity.ok(transferService.transfer(UUID.fromString(jwt.getSubject()), req));
}
```

Invalid input produces a 400 (`MethodArgumentNotValidException`) before any business code runs. The `reference` pattern allows letters and digits in any language plus a few punctuation marks; it does not make output encoding optional.

**Path traversal** check for statement downloads stored on disk:

```java
Path base = Path.of("/data/statements").toRealPath();
Path requested = base.resolve(fileNameFromDb).normalize();
if (!requested.startsWith(base)) {
    throw new AccessDeniedException("Invalid path");
}
```

Even though the file name comes from the database, the check is cheap defense in depth against a poisoned value like `../../etc/passwd`.

**Upload type check by content** (Node), for PDF payslips:

```js
const MAX = 5 * 1024 * 1024;
function looksLikePdf(buf) {
  return buf.length > 4 && buf.subarray(0, 5).toString('latin1') === '%PDF-';
}
// after receiving the file into memory with a size limit (e.g. multer limits.fileSize = MAX):
if (!looksLikePdf(req.file.buffer)) return res.status(400).json({ error: 'pdf_required' });
const key = `payslips/${crypto.randomUUID()}.pdf`;   // generated name, never the user's file name
```

The magic-byte check is a basic filter; a malware scan and safe rendering (served as download from a separate domain) are still needed.

## 4. Pitfalls
- **Block lists of "bad characters".** They break legitimate input (O'Brien) and miss encodings. Use allow lists for format and encode on output.
- **Validating only in the front end.** Scripts skip it. Validate on the server.
- **Validating before canonicalizing.** `..%2f` or Unicode look-alikes can pass checks. Decode and normalize first, then validate.
- **Trusting `Content-Type` or file extensions.** Both are client-controlled. Check content, re-encode images, and serve uploads safely.
- **Catastrophic regex.** Patterns like `(a+)+$` on long input can freeze a thread. Bound length and use simple patterns.

## 5. Try It
1. Write validation rules for BankLite's IBAN field.
2. Why is `@Pattern(regexp = "^[^<>]*$")` on a payee name not an XSS fix?

<details><summary>Answer</summary>

1. Strip spaces and upper-case; length 15–34; pattern `[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}`; country-specific length; and the mod-97 checksum must equal 1. Then check the payee bank is supported (semantic).
2. It is a block list that misses other contexts (attributes, JavaScript, URLs) and breaks if the value is used elsewhere. Output encoding in the template is the fix; validation only reduces risk.

</details>

## 6. Recall
Q: Why prefer allow-list validation over block lists?
A: Allow lists define exactly what is valid; block lists can never enumerate every malicious variant.

Q: Why canonicalize input before validating?
A: So the value checked is the same form the system later interprets, preventing encoded bypasses.

Q: How should uploaded file types be checked?
A: By content (magic bytes, re-encoding, scanning), not by extension or Content-Type.

Q: Is input validation a fix for SQL injection or XSS?
A: No. It reduces risk, but parameterized queries and output encoding are the fixes.

@@ 3 | TOPIC | Business Flows, Inventory and Third-Party APIs | API6 sensitive flows, API9 inventory management and API10 unsafe consumption of APIs | SHOULD
# Business Flows, Inventory and Third-Party APIs

## 1. In Simple Words
**Analogy: a shop's doors, stockroom list and suppliers.**
- A shop gives a free coffee to every first-time customer. Someone sends 500 "first-time customers" through the door in disguises (abuse of a sensitive business flow).
- The shop forgets it still has an old side door from a previous layout, unlocked (improper inventory).
- The shop accepts every delivery from a supplier without checking the boxes (unsafe consumption of APIs).

| Shop | API risk |
|---|---|
| Free coffee for newcomers, abused at scale | API6 Unrestricted Access to Sensitive Business Flows |
| Forgotten side door | API9 Improper Inventory Management |
| Unchecked supplier boxes | API10 Unsafe Consumption of APIs |

These risks are about the *business* and the *landscape* around the code, so they need product and architecture decisions, not only code fixes.

## 2. How It Works
**API6: sensitive business flows**. A flow is sensitive if automated use at scale hurts the business, even when each single request is legitimate: sign-up bonuses, referral rewards, buying limited stock, booking slots, sending invitations, creating accounts to launder money, testing stolen cards with small payments.

Controls: identify the flows in threat modeling; device fingerprinting and bot detection; per-identity velocity limits (accounts per device, referrals per day); friction where justified (CAPTCHA, MFA step-up, identity verification); delayed rewards (bonus paid after real activity); monitoring for patterns.

**API9: improper inventory management**. You cannot protect what you do not know. Problems: old versions (`/v1`) still live with weaker controls, undocumented debug endpoints, staging environments with production data exposed to the internet, unknown "shadow" APIs, partner integrations nobody owns.

Controls: an API catalogue (OpenAPI spec per service, owner, data classification, environments); routing only documented endpoints through the gateway; a deprecation process with dates and monitoring of old-version traffic; staging not publicly exposed and without real customer data.

**API10: unsafe consumption of APIs**. Developers tend to trust data from third parties more than user input. But partners get breached, return unexpected data, or redirect.

Controls: TLS with certificate validation; validate and size-limit responses with a schema; encode third-party data on output like user data; timeouts and circuit breakers; do not follow redirects blindly; allow-list partner endpoints; least-privilege credentials for each partner; treat webhook payloads as untrusted (verify signatures, then validate).

## 3. Worked Example
**API6 in BankLite**: a "refer a friend, both get 20" promotion. Abuse case: one person creates 300 accounts with generated identities and refers them to themselves.

Controls added:

| Control | Implementation |
|---|---|
| Reward only after real activity | Pay out after the referred account completes KYC and makes 3 card payments over 30 days |
| Velocity limits | Max 5 successful referrals per referrer per month; max 2 accounts per device fingerprint |
| Detection | Alert on clusters: same device, IP range or payout account across new accounts |
| Kill switch | Feature flag to pause the promotion without a deploy |

**API10 in BankLite**: the postcode-lookup partner returns addresses. Vulnerable code trusted them:

```java
// VULNERABLE: no timeout, no validation, response used as-is
AddressResponse r = restClient.get().uri("https://postcodes.partner.example/lookup/{pc}", postcode)
        .retrieve().body(AddressResponse.class);
customer.setAddress(r.toEntity());
```

Fixed:

```java
RestClient partner = RestClient.builder()
        .baseUrl("https://postcodes.partner.example")
        .requestFactory(factoryWithTimeouts(Duration.ofSeconds(2), Duration.ofSeconds(3)))
        .build();

AddressResponse r = partner.get().uri("/lookup/{pc}", postcode)
        .retrieve().body(AddressResponse.class);
Set<ConstraintViolation<AddressResponse>> errors = validator.validate(r);   // same rules as user input
if (r == null || !errors.isEmpty()) {
    throw new PartnerDataException("Invalid address data from partner");
}
customer.setAddress(r.toEntity());
```

`AddressResponse` carries Bean Validation annotations (`@Size(max = 100)` on lines, a postcode pattern), and `factoryWithTimeouts` is a small helper that configures a `JdkClientHttpRequestFactory` or similar with connect and read timeouts. Templates still encode the address on output. Unknown fields in the partner's JSON can be ignored here (a partner adding fields should not break you), but sizes and formats must be checked.

**API9 in BankLite**: the inventory shows `/api/v1/statements` still receives 0.2% of traffic from an old app version. Plan: force-upgrade notice in the app, block v1 at the gateway after a fixed date, and until then route v1 through the same authorization checks as v2.

## 4. Pitfalls
- **Treating bot abuse as a pure security-team problem.** Product owners define what "abuse" means and which friction is acceptable. Involve them.
- **CAPTCHA as the only control.** CAPTCHA-solving services exist. Combine with velocity limits, delayed rewards and detection.
- **No owner for old versions.** Deprecated endpoints without an owner never get removed. Assign owners and sunset dates.
- **Trusting partner data because "it's a bank-grade partner".** Validate and encode everything from outside your trust boundary.
- **Following partner redirects.** A compromised partner can redirect you to internal addresses (SSRF). Disable redirects or re-validate.

## 5. Try It
1. Name two BankLite flows that are "sensitive business flows" and one control for each.
2. What information should an API inventory record per endpoint?

<details><summary>Answer</summary>

1. Account opening (identity verification, device limits) and adding payees (limit per day, MFA step-up, cooling-off period before large first payment). Card test payments are another (velocity limits per card and merchant).
2. Path and version, owning team, environment(s), exposure (public, partner, internal), authentication method, data classification, OpenAPI spec link, and deprecation status/date.

</details>

## 6. Recall
Q: What makes a business flow "sensitive" in API6?
A: Automated use at scale harms the business even though each individual request looks legitimate.

Q: What is the first control for API9?
A: An up-to-date inventory of all APIs, versions and environments with owners.

Q: How should data from third-party APIs be treated?
A: As untrusted input: validate, size-limit, encode on output, and call with timeouts and TLS.

Q: Why are delayed rewards an effective control for referral abuse?
A: Fake accounts rarely complete the real activity required, so mass-created accounts earn nothing.
