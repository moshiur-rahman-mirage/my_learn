@@ 1 | MODULE | Phase 4 — OWASP Top 10 (Part 2) | A06 to A10 with vulnerable and fixed code, plus CSRF and SSRF in depth | MUST
# Phase 4: OWASP Top 10, Part 2

This phase finishes the OWASP Top 10:2025 (verify current version) with categories A06 to A10. These are less about a single bad line of code and more about design, process and error handling: insecure design, authentication failures, integrity failures (including unsafe deserialization), logging and alerting failures, and the new category on mishandling exceptional conditions.

Two classic attacks then get their own deep-dive topics. **CSRF** is not a separate Top 10 category any more, but every cookie-based backend must handle it. **SSRF** was folded into A01, yet it deserves full treatment because cloud metadata endpoints make it so damaging.

Keep adding to your BankLite findings list. By the end of this phase you will have touched every Top 10 category with at least one concrete fix.

@@ 2 | MODULE | Design, identity, integrity and failure handling | Categories A06 to A10 | MUST
# Design, identity, integrity and failure handling

A06 Insecure Design reminds you that correct code can implement a broken idea. A07 covers how logins, credentials and sessions fail (Phase 5 then teaches authentication properly). A08 is about trusting code or data whose integrity you never checked, from CI artifacts to serialized objects. A09 is about noticing attacks at all. A10 is about what your code does when things go wrong: exceptions, timeouts, nulls and partial failures. Each topic shows a BankLite vulnerable snippet and its fix.

@@ 3 | TOPIC | A06 Insecure Design | Flaws in the idea rather than the code, business-logic abuse and secure design patterns | MUST
# A06 Insecure Design

## 1. In Simple Words
**Analogy: a perfectly built bridge in the wrong place.** The engineers welded every beam correctly, but the design has no railing and no weight limit. Better welding cannot fix that; the plan must change. Insecure design is a missing or wrong security control at the design level. Implementation bugs are bad welds; design flaws are missing railings.

| Bridge | Software |
|---|---|
| Bad weld | Implementation bug (e.g. SQL injection) |
| No railing in the plans | Missing control (e.g. no transfer limit) |
| Load tests on paper | Threat modeling |
| Building code | Secure design patterns, reference architectures |

You catch design flaws with threat modeling and abuse cases, not with scanners.

## 2. How It Works
**Typical design flaws**

| Flaw | Example |
|---|---|
| Missing business limits | Unlimited transfers per day; unlimited loan applications |
| Trusting the client for business rules | Price, interest rate or discount computed in the browser |
| Race conditions by design | "Check balance, then debit" in two separate steps with no lock |
| Weak recovery flows | Account recovery by answering "security questions" whose answers are on social media |
| No step-up for risky actions | Adding a new payee requires no re-authentication |
| Missing tenant isolation | Multi-tenant data separated only by a filter someone may forget |
| Credential reset exposing existence | "No account with this email" message enabling enumeration |

**Secure design practices**
1. **Security requirements with user stories**: "As a customer I can add a payee" plus "adding a payee requires MFA and triggers a notification email".
2. **Abuse cases** alongside use cases: "As a fraudster I want to drain an account quickly".
3. **Threat model** each significant feature (Phase 1).
4. **Reusable secure components**: one vetted auth module, one money-movement service, paved-road templates.
5. **Limits and quotas** for every resource and money flow.
6. **Plausibility checks**: amounts, frequencies, locations.

## 3. Worked Example
**Vulnerable design**: transfers check the balance in Java, then update in a separate statement. Two concurrent requests can both pass the check and overdraw the account.

```java
@Transactional
public void transfer(UUID from, UUID to, BigDecimal amount) {
    Account src = accounts.findById(from).orElseThrow();
    if (src.getBalance().compareTo(amount) < 0) throw new InsufficientFundsException();
    src.setBalance(src.getBalance().subtract(amount));        // lost-update race under READ COMMITTED
    accounts.findById(to).orElseThrow().credit(amount);
}
```

**Fixed design**: an atomic conditional update in the database, a daily limit, and an idempotency key so retries do not double-spend.

```java
@Transactional
public TransferResult transfer(UUID userId, TransferRequest req) {
    if (transferRepo.existsByIdempotencyKey(req.idempotencyKey())) {
        return transferRepo.resultFor(req.idempotencyKey());          // safe retry
    }
    limits.checkDailyLimit(userId, req.amount());                      // business control

    int updated = jdbc.update("""
        UPDATE accounts SET balance = balance - ?
        WHERE id = ? AND owner_id = ? AND balance >= ?
        """, req.amount(), req.fromAccountId(), userId, req.amount());
    if (updated == 0) throw new InsufficientFundsOrNotOwnerException();

    jdbc.update("UPDATE accounts SET balance = balance + ? WHERE id = ?",
            req.amount(), req.toAccountId());
    return transferRepo.record(userId, req);   // unique constraint on idempotency_key as a final guard
}
```

The `WHERE ... balance >= ?` makes check-and-debit one atomic statement; the row lock taken by `UPDATE` serializes concurrent debits on the same account. A `CHECK (balance >= 0)` constraint adds a last layer. If the destination update fails, the transaction rolls back both changes.

## 4. Pitfalls
- **Expecting scanners to find design flaws.** Tools see code patterns, not missing business rules. Threat-model and write abuse cases.
- **Adding security at the end.** Retrofitting limits or step-up auth after launch is expensive. Put security requirements in the first design.
- **Check-then-act across separate statements.** Under concurrency the check is stale. Use atomic conditional updates, locks or constraints.
- **Unlimited anything.** Every money flow, message and expensive operation needs a limit.

## 5. Try It
1. Write two abuse cases for BankLite's "refer a friend, get 20 credit" feature.
2. What design control prevents a double transfer when the user's mobile app retries after a timeout?

<details><summary>Answer</summary>

1. "As a fraudster I create hundreds of fake accounts to refer myself" (needs identity verification, payout only after real activity, velocity limits). "As a user I refer, collect the bonus and close the account at once" (needs a holding period before the bonus can be withdrawn).
2. An idempotency key sent with the request and stored with a unique constraint, so a retry returns the original result instead of creating a second transfer.

</details>

## 6. Recall
Q: What distinguishes insecure design from an implementation bug?
A: A design flaw is a missing or wrong control in the plan itself; perfect code cannot fix it.

Q: What is an abuse case?
A: A user story written from an attacker's or fraudster's point of view, used to find needed controls.

Q: How do you prevent a check-then-debit race in SQL?
A: Use one atomic conditional UPDATE (WHERE balance >= amount) and check the affected row count.

Q: Which practice finds design flaws early?
A: Threat modeling with abuse cases during design.

@@ 3 | TOPIC | A07 Authentication Failures | Credential stuffing, weak passwords, session fixation and broken recovery | MUST
# A07 Authentication Failures

## 1. In Simple Words
**Analogy: a nightclub door.** The bouncer checks ID (authentication). Failures: the bouncer accepts any laminated card (weak verification), lets the same person try 1,000 fake IDs (no rate limit), keeps the wristband valid for a month (long sessions), or hands a wristband to someone who says "I lost mine" (weak recovery).

| Nightclub | Authentication |
|---|---|
| ID check | Password, MFA, passkey |
| Trying many IDs | Brute force and credential stuffing |
| Wristband | Session ID or token |
| Re-using the wristband from someone else | Session fixation or hijacking |
| "I lost my wristband" desk | Password reset and account recovery |

## 2. How It Works
**Common failures**

| Failure | Fix |
|---|---|
| No defense against credential stuffing (leaked username/password lists tried at scale) | Rate limiting per account and per IP, MFA, breached-password checks, bot detection |
| Weak or common passwords allowed | Minimum length (NIST SP 800-63B: at least 8, prefer longer; verify current version), block known-breached passwords, no forced complexity rules or periodic rotation |
| Passwords stored poorly | Argon2id/bcrypt (see Phase 5) |
| Session ID not renewed at login (session fixation) | Issue a new session ID on login and on privilege change |
| Sessions never expire, logout does not invalidate | Idle and absolute timeouts; server-side invalidation |
| Username enumeration | Same message and similar timing for "wrong user" and "wrong password" |
| Weak recovery | Long random single-use reset tokens with short expiry; notify the user; no security questions |
| MFA can be skipped | Enforce MFA server-side on every login path, including API and mobile |
| JWTs with `alg: none` or unverified | Pin algorithms and verify every token (Phase 5) |

## 3. Worked Example
**Vulnerable login** in `banklite-web` (Express):

```js
app.post('/login', async (req, res) => {
  const user = await users.findByEmail(req.body.email);
  if (!user) return res.status(401).json({ error: 'No account with that email' });   // enumeration
  if (user.password !== sha256(req.body.password))                                     // fast hash
    return res.status(401).json({ error: 'Wrong password' });
  req.session.userId = user.id;                                                        // no session regeneration
  res.json({ ok: true });
});
```

**Fixed**:

```js
import argon2 from 'argon2';
import rateLimit from 'express-rate-limit';

const loginLimiter = rateLimit({ windowMs: 15 * 60 * 1000, limit: 20, standardHeaders: 'draft-7', legacyHeaders: false });
const DUMMY_HASH = await argon2.hash('dummy-password-for-timing');

app.post('/login', loginLimiter, async (req, res, next) => {
  const { email, password } = req.body;
  if (typeof email !== 'string' || typeof password !== 'string') return res.sendStatus(400);

  const user = await users.findByEmail(email.toLowerCase());
  const ok = await argon2.verify(user?.passwordHash ?? DUMMY_HASH, password); // similar timing either way
  if (!user || !ok) {
    await failedLogins.record(email, req.ip);             // feeds per-account throttling and alerts
    return res.status(401).json({ error: 'Invalid email or password' });
  }

  req.session.regenerate(err => {                         // new session ID: prevents fixation
    if (err) return next(err);
    req.session.userId = user.id;
    req.session.mfaPending = user.mfaEnabled;             // MFA step required before full access
    res.json({ mfaRequired: user.mfaEnabled });
  });
});
```

Spring Security handles session fixation for you by default (it changes the session ID on login, `sessionFixation().changeSessionId()`), and its `DelegatingPasswordEncoder` handles hashing.

## 4. Pitfalls
- **IP-only rate limiting.** Credential stuffing comes from huge botnets. Also limit per account and add MFA.
- **Account lockout that is too strict.** Locking after 3 failures lets attackers lock out every customer (a DoS). Prefer increasing delays, CAPTCHA, or temporary soft locks with notification.
- **Different error messages or response times.** They reveal which emails exist. Keep both identical.
- **Forgetting other login paths.** Mobile APIs, legacy endpoints and "remember me" tokens must have the same protections.
- **Forcing password rotation every 90 days.** Current NIST guidance advises against periodic forced changes; require a change only on evidence of compromise (verify current version).

## 5. Try It
1. Why does the fixed login verify against a dummy hash when the user does not exist?
2. List three properties of a secure password-reset token.

<details><summary>Answer</summary>

1. So that the response takes roughly as long as for a real user. Otherwise a fast "no such user" response reveals which emails are registered.
2. Long and random (at least 128 bits from a CSPRNG), single use, short expiry (e.g. 15–30 minutes), stored hashed, and invalidated when the password changes.

</details>

## 6. Recall
Q: What is credential stuffing?
A: Trying username/password pairs leaked from other sites against your login, at scale.

Q: What is session fixation and its fix?
A: An attacker plants a known session ID before login; issuing a new session ID at login prevents it.

Q: How do you prevent username enumeration at login?
A: Use the same error message and similar response time for unknown user and wrong password.

Q: What does current NIST guidance say about forced periodic password changes?
A: Do not require them; change passwords only on evidence of compromise.

@@ 3 | TOPIC | A08 Software or Data Integrity Failures | Unverified updates, CI artifacts, untrusted deserialization and signed data | MUST
# A08 Software or Data Integrity Failures

## 1. In Simple Words
**Analogy: a sealed medicine bottle.** You trust a medicine because the seal is intact and the label comes from a known pharmacy. If you accept an unsealed bottle from a stranger, the contents could be anything. Integrity failures are when software accepts code or data without checking the seal: unsigned updates, unverified build artifacts, or serialized objects from users that the app "rehydrates" into live objects.

| Medicine | Software |
|---|---|
| Factory seal | Digital signature, checksum, MAC |
| Known pharmacy | Trusted publisher, trusted CI pipeline |
| Unsealed bottle from a stranger | Unsigned artifact, cookie with serialized object |
| Pills that come alive inside you | Deserialization that runs code |

## 2. How It Works
**Forms of integrity failure**

| Form | Example | Fix |
|---|---|---|
| Insecure deserialization | Java `ObjectInputStream.readObject()` on request data; YAML loaders that instantiate arbitrary types | Do not deserialize untrusted data into objects; use data-only formats (JSON) mapped to specific DTO classes |
| Polymorphic JSON | Jackson default typing (`enableDefaultTyping`/`activateDefaultTyping` with broad validators) lets JSON pick the class | Keep default typing off; use explicit subtypes with `@JsonTypeInfo` + `@JsonSubTypes` |
| Unsigned client state | Price or role stored in a cookie or hidden field without a MAC | Keep state server-side, or sign it (HMAC) and verify |
| Unverified artifacts | CI deploys a jar downloaded from anywhere; scripts loaded from a CDN without SRI | Sign and verify artifacts; Subresource Integrity (`integrity="sha384-..."`) |
| Insecure CI/CD | Anyone can push to the release branch; build steps pull unpinned tools | Protected branches, reviews, pinned versions, least-privilege CI tokens |
| Auto-update without signatures | An agent downloads updates over HTTP | Verify signatures before installing |

**Why Java native deserialization is dangerous**: `readObject` constructs objects of any class on the classpath that is `Serializable`, running their `readObject` methods. Chains of such "gadget" classes in common libraries have allowed remote code execution. The safe rule: never deserialize untrusted bytes with Java serialization. If legacy code must, use a deserialization filter (`ObjectInputFilter`, Java 9+) with a strict allow list.

## 3. Worked Example
**Vulnerable**: BankLite's old "remember dashboard preferences" feature stored a serialized Java object in a cookie.

```java
// VULNERABLE: deserializing attacker-controlled bytes
byte[] bytes = Base64.getDecoder().decode(cookie.getValue());
try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
    Preferences prefs = (Preferences) in.readObject();   // the cast happens AFTER the object graph is built
}
```

**Fixed**: plain JSON mapped to a fixed record type, with a size limit; no class names are taken from input.

```java
public record Preferences(@Pattern(regexp = "light|dark") String theme,
                          @Min(5) @Max(100) int pageSize) {}

private final ObjectMapper mapper = new ObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);

Preferences readPrefs(String cookieValue) throws JsonProcessingException {
    if (cookieValue.length() > 512) throw new IllegalArgumentException("too large");
    String json = new String(Base64.getUrlDecoder().decode(cookieValue), StandardCharsets.UTF_8);
    return mapper.readValue(json, Preferences.class);
}
```

Better still: store preferences in the database keyed by user ID, so the cookie carries nothing.

If legacy Java serialization cannot be removed yet, add a JVM-wide filter as a stopgap:

```text
-Djdk.serialFilter=com.banklite.prefs.*;java.lang.*;java.util.*;!*
```

**Subresource Integrity** for a third-party script in `banklite-web`:

```html
<script src="https://cdn.example.net/chart.umd.min.js"
        integrity="sha384-...base64-hash-of-the-exact-file..."
        crossorigin="anonymous"></script>
```

If the CDN serves a modified file, the hash does not match and the browser refuses to run it.

## 4. Pitfalls
- **Casting after `readObject` "for safety".** The dangerous code runs during deserialization, before the cast. Do not deserialize untrusted input at all.
- **Enabling Jackson default typing for convenience.** It lets input choose classes. Use explicit subtype lists.
- **Signing without verifying.** A signature only helps if every consumer checks it and rejects failures.
- **Trusting the CI runner blindly.** Pipelines hold deploy keys. Protect branches, review workflow changes, and pin third-party actions by SHA.

## 5. Try It
1. Why is moving from Java serialization to JSON safer, if both turn bytes into objects?
2. BankLite puts `{"tier":"gold"}` in a cookie to show premium features. How do you stop users editing it?

<details><summary>Answer</summary>

1. JSON mapped to a specific DTO only creates that known type and its fields; the input cannot choose arbitrary classes or trigger their deserialization logic.
2. Keep tier server-side and look it up per request. If it must be client-side, sign it with an HMAC using a server secret and verify before use, but server-side is simpler and avoids stale data.

</details>

## 6. Recall
Q: Why is Java native deserialization of untrusted data dangerous?
A: It can instantiate arbitrary serializable classes and run their logic, which gadget chains turn into remote code execution.

Q: What is Subresource Integrity?
A: A hash in the script or link tag that the browser checks before running a third-party file.

Q: What is the safe alternative to deserializing objects from users?
A: Parse a data-only format like JSON into a fixed DTO type, with validation and size limits.

Q: What does a JVM serialization filter do?
A: It restricts which classes ObjectInputStream may deserialize, as a stopgap allow list.

@@ 3 | TOPIC | A09 Security Logging and Alerting Failures | Missing security events, useless logs and alerts nobody receives | MUST
# A09 Security Logging and Alerting Failures

## 1. In Simple Words
**Analogy: a shop's CCTV that records to a disconnected tape.** Cameras that record nothing, or record but nobody ever watches, or show only the ceiling, do not stop theft. Logging and alerting failures are the same: either security events are not recorded, the records lack the details you need, or nobody is alerted when something bad happens.

| CCTV | Application |
|---|---|
| Camera not recording | Security events not logged |
| Camera pointing at the ceiling | Logs without who/what/when |
| Tape overwritten every hour | Retention too short |
| Nobody watching the monitors | No alerts or alerts to an unread inbox |
| Thief can erase tapes | Logs editable by the app or attacker |

The 2025 edition renamed the category to stress **alerting**: logs alone do not stop anything.

## 2. How It Works
**Events BankLite must log** (as structured events):
- Authentication: login success and failure, MFA failure, lockouts, password changes and resets.
- Authorization failures (403s), especially repeated ones.
- High-value actions: transfers above thresholds, new payees, email/phone changes, role changes.
- Admin and support actions, especially viewing customer data.
- Input validation failures that suggest probing; server errors.
- Security configuration changes and key rotations.

**What each event needs**: timestamp (UTC), event type, actor (user ID, service), source (IP, user agent), target (account ID), outcome, correlation/request ID.

**What logs must never contain**: passwords, full tokens or session IDs, card numbers, full national IDs, secrets, encryption keys.

**Alerting**: detection rules on the log stream, for example "more than 20 failed logins for one account in 5 minutes", "one user hit 50 distinct account IDs with 404s", "admin role granted". Alerts go to a monitored channel with a runbook.

**Integrity and retention**: ship logs off the host to a central store the app cannot modify; keep them long enough for investigation and legal requirements (often a year or more for financial services; verify for your jurisdiction).

(Phase 11 covers implementation in depth: structured logging, audit trails and incident response.)

## 3. Worked Example
**Vulnerable**: failures are swallowed and the only log line leaks the password.

```java
try {
    authManager.authenticate(new UsernamePasswordAuthenticationToken(email, password));
} catch (AuthenticationException e) {
    log.debug("login failed for " + email + " with " + password);   // secret in logs, at DEBUG (off in prod)
    throw e;
}
```

**Fixed**: listen to Spring Security's authentication events and log structured, secret-free records.

```java
@Component
class AuthEventLogger {
    private static final Logger SECURITY = LoggerFactory.getLogger("SECURITY");

    @EventListener
    void onSuccess(AuthenticationSuccessEvent e) {
        SECURITY.info("event=auth.login.success user={}", e.getAuthentication().getName());
    }

    @EventListener
    void onFailure(AbstractAuthenticationFailureEvent e) {
        SECURITY.warn("event=auth.login.failure user={} reason={}",
                e.getAuthentication().getName(), e.getException().getClass().getSimpleName());
    }
}
```

Spring Boot publishes these events through its default `AuthenticationEventPublisher` (verify for your version; you can define a `DefaultAuthenticationEventPublisher` bean explicitly). A JSON log encoder (e.g. Boot's structured logging support in recent versions, or logstash-logback-encoder) turns these into fields your SIEM can query; the IP and request ID can come from MDC set by a filter.

Detection rule in plain terms: `count(event=auth.login.failure) by user > 20 within 5m` raises an alert to the on-call channel.

## 4. Pitfalls
- **Logging at DEBUG only.** Production runs at INFO or WARN, so DEBUG security events vanish. Use a dedicated security logger at INFO/WARN.
- **Logging secrets "temporarily".** Logs are copied to many systems. Never log credentials or tokens; mask identifiers.
- **Alerts to an unmonitored mailbox.** Alerts need an owner, a channel and a runbook.
- **Too many noisy alerts.** Alert fatigue means real alerts get ignored. Start with a few high-signal rules and tune.
- **Unescaped user data in log lines.** Newlines can forge fake entries (log injection). Use structured logging.

## 5. Try It
1. List the fields you would log for a successful high-value transfer.
2. Why should logs be shipped to a separate system?

<details><summary>Answer</summary>

1. UTC timestamp, event type (`transfer.created`), user ID, session or token ID hash, source IP, user agent, source and destination account IDs (or masked), amount, outcome, MFA used yes/no, correlation ID.
2. So an attacker who compromises the application host cannot delete or alter them, and so they survive host failures.

</details>

## 6. Recall
Q: Why was "alerting" added to the A09 name in 2025?
A: Because logs without timely alerts to a responsible person do not stop or limit attacks.

Q: Name four security events every banking app should log.
A: Login success and failure, authorization failures, high-value transfers, and changes to credentials or contact details.

Q: What must never appear in logs?
A: Passwords, tokens, session IDs, keys, full card numbers and similar secrets.

Q: How do you prevent log injection?
A: Use structured logging and encode or strip line breaks in user data.

@@ 3 | TOPIC | A10 Mishandling of Exceptional Conditions | Failing open, leaking errors, unchecked edge cases and partial failures | MUST
# A10 Mishandling of Exceptional Conditions

## 1. In Simple Words
**Analogy: a lift during a power cut.** A safe lift has brakes that clamp *on* when power is lost. A badly designed one releases the brakes. Nobody tests the power cut until it happens. Mishandling exceptional conditions is software whose error paths are the badly designed lift: when something unexpected happens (an exception, a timeout, a null, a full disk), it falls into an unsafe state.

| Lift | Software |
|---|---|
| Normal operation | Happy path |
| Power cut | Exception, timeout, unexpected input |
| Brakes clamp on | Fail closed, deny, roll back |
| Brakes release | Fail open, partial update, leaked details |
| Emergency drill | Tests for error paths |

This category is **new in 2025**. It groups weaknesses about improper error handling, unchecked return values and failing open.

## 2. How It Works
**Patterns in this category**

| Pattern | Example | Fix |
|---|---|---|
| Failing open | Authorization check throws, and the catch block allows access | Default to deny in every error path |
| Swallowed exceptions | `catch (Exception e) {}` hides a failed debit | Handle specifically or propagate; log with context |
| Information leakage | Stack trace, SQL or internal hostnames in error responses | Generic error with ID; details in logs |
| Partial state on failure | Debit succeeds, credit throws, no rollback | Transactions; compensating actions in distributed flows (sagas) |
| Unchecked return values | Ignoring `updated == 0` or `File.delete()` returning false | Check results; treat "nothing happened" as an error where it matters |
| Unhandled edge input | Null, empty, huge, negative, Unicode edge cases, integer overflow | Validate; use `BigDecimal` for money; `Math.addExact` |
| Resource exhaustion on error | Retry storms; resources not closed on exceptions | Bounded retries with backoff; try-with-resources |
| Unhandled promise rejections in Node | Process crashes or request hangs | Central error middleware; Express 5 forwards rejected async handlers to it |

**Principles**
1. **Fail closed**: an unknown state is a denied state.
2. **Atomicity**: either the whole operation happens or none of it.
3. **One global error handler** that maps exceptions to safe responses.
4. **Test the unhappy path**: timeouts, exceptions from dependencies, invalid input.

## 3. Worked Example
**Vulnerable** permission helper and controller in `banklite-api`:

```java
boolean canViewStatement(UUID userId, UUID accountId) {
    try {
        return permissionClient.check(userId, accountId);   // remote call
    } catch (Exception e) {
        return true;    // "don't block customers if the permission service is slow"
    }
}

@ExceptionHandler(Exception.class)
ResponseEntity<String> handle(Exception e) {
    return ResponseEntity.status(500).body(e.toString());   // leaks class names, messages, SQL
}
```

**Fixed**: deny on failure, record the event, and return a generic problem response.

```java
boolean canViewStatement(UUID userId, UUID accountId) {
    try {
        return permissionClient.check(userId, accountId);
    } catch (RestClientException e) {
        log.error("event=authz.check.error user={} account={}", userId, accountId, e);
        return false;                                         // fail closed
    }
}

@RestControllerAdvice
class GlobalErrors {
    private static final Logger log = LoggerFactory.getLogger(GlobalErrors.class);

    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception e) {
        String errorId = UUID.randomUUID().toString();
        log.error("errorId={}", errorId, e);                 // full details only in logs
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
        pd.setProperty("errorId", errorId);
        return pd;
    }
}
```

**Money arithmetic edge case**: `double` cannot represent 0.10 exactly, and `int` cents can overflow silently. Use `BigDecimal` with explicit scale and rounding, and `Math.addExact` for counters that must not wrap.

```java
BigDecimal fee = amount.multiply(new BigDecimal("0.015")).setScale(2, RoundingMode.HALF_EVEN);
```

## 4. Pitfalls
- **Catching `Exception` and returning a default.** Defaults like `true`, empty list or zero often mean "allow" or "lose data". Catch specific exceptions and decide deliberately.
- **Different errors for "not found" and "forbidden".** They leak existence. Map both to the same response where it matters.
- **Testing only the happy path.** Add tests that make dependencies throw and time out, and assert the safe outcome.
- **Ignoring affected-row counts.** An `UPDATE` that touched 0 rows is a failure (wrong owner, insufficient funds), not a success.

## 5. Try It
1. A transfer debits account A, then the credit to account B fails with a constraint error. With `@Transactional` on the service method, what happens? What if the exception is caught inside the method and not rethrown?
2. Write a test idea for the fixed `canViewStatement`.

<details><summary>Answer</summary>

1. With the exception propagating out of the `@Transactional` method, Spring rolls back both updates (for unchecked exceptions by default). If caught and swallowed, the transaction commits the debit alone, losing money. Rethrow, or mark the transaction rollback-only.
2. Mock `permissionClient.check` to throw `ResourceAccessException` (a `RestClientException` subclass) and assert that the method returns false and that the statement endpoint returns 404/403.

</details>

## 6. Recall
Q: What does A10:2025 Mishandling of Exceptional Conditions cover?
A: Unsafe behaviour on errors and edge cases, such as failing open, swallowed exceptions, leaked error details and partial state.

Q: What should an authorization check return if the permission service times out?
A: Deny (fail closed) and log the error.

Q: Why should a global error handler return an error ID?
A: Users and support can quote it to find the detailed log entry without exposing internals in the response.

Q: Which Java type should represent money?
A: BigDecimal with explicit scale and rounding mode.

@@ 2 | MODULE | Two classic attacks in depth | Cross-site request forgery and server-side request forgery | SHOULD
# Two classic attacks in depth

CSRF and SSRF sound alike but are opposites. CSRF abuses the *victim's browser*: another site makes the browser send a request to BankLite with the victim's cookies. SSRF abuses *your server*: the attacker makes BankLite's backend send requests to places the attacker cannot reach, such as cloud metadata services and internal admin APIs. Both are common in backend code, both have well-defined fixes, and both appear again in the Spring Security and Express hardening topics.

@@ 3 | TOPIC | CSRF and Its Defenses | How cross-site request forgery works and synchronizer tokens, SameSite and Fetch Metadata | SHOULD
# CSRF and Its Defenses

## 1. In Simple Words
**Analogy: a signed blank cheque in your pocket.** Your browser carries your session cookie everywhere like a signed blank cheque. A malicious site cannot see the cheque, but it can trick your browser into handing it to the bank along with a filled-in form: "pay the attacker 500". The bank sees a valid signature and pays. CSRF defenses add a second secret the attacker's page cannot know: a code only BankLite's own pages have.

| Cheque analogy | CSRF |
|---|---|
| Signed cheque carried automatically | Session cookie sent automatically |
| Stranger fills in the amount | Attacker's page builds the request |
| Bank checks only the signature | Server checks only the cookie |
| Secret code only your own chequebook has | CSRF token |

## 2. How It Works
**Conditions for CSRF**
1. Authentication is carried automatically by the browser (cookies, HTTP Basic, client certificates).
2. The action is state-changing and predictable (all parameters known to the attacker).
3. No unpredictable value or origin check is required.

APIs that require an `Authorization: Bearer` header set by JavaScript are not CSRF-prone, because browsers never add that header automatically. That is a different trade-off (token storage, see Phase 5).

**Defenses**

| Defense | How it works | Notes |
|---|---|---|
| Synchronizer token | Server stores a random token in the session; pages include it in forms or a header; server compares | Classic, strong |
| Double-submit cookie (signed) | Token in a cookie and in a header; server checks they match; token is HMAC-bound to the session | Stateless option; unsigned version is weaker |
| `SameSite=Lax/Strict` cookies | Browser does not send the cookie on cross-site POSTs | Strong layer, but not complete (same-site subdomains, top-level GET) |
| Fetch Metadata (`Sec-Fetch-Site`) | Reject state-changing requests where `Sec-Fetch-Site: cross-site` | Modern browsers send it; good extra layer |
| Origin header check | Reject if `Origin` is present and not your origin | Simple supporting check |
| Custom header requirement | Require e.g. `X-Requested-With`; cross-site forms cannot set headers, and CORS preflight blocks fetch | Only works if CORS is strict |
| Re-authentication for critical actions | Ask for password, MFA or passkey on large transfers | Also protects against session theft |

Never change state with GET; CSRF tokens are usually not checked on GET.

## 3. Worked Example
**Spring Security** (cookie-based session in `banklite-api` admin console): CSRF protection is on by default. For a single-page app that reads the token from a cookie and sends it in a header, recent Spring Security 6.x releases offer a one-line SPA mode (verify current version):

```java
http.csrf(csrf -> csrf.spa());   // cookie-to-header token with BREACH protection
```

On versions without `spa()`, the equivalent manual setup is:

```java
http.csrf(csrf -> csrf
    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())    // JS can read XSRF-TOKEN cookie
    .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()));     // accept the raw token in X-XSRF-TOKEN
```

(Spring's documentation adds a small custom handler so that the deferred token cookie is always rendered; see their SPA guide.)

**Vulnerable**: disabling CSRF globally "because the front end got 403s":

```java
http.csrf(AbstractHttpConfigurer::disable);   // with cookie sessions, this re-opens CSRF
```

**Express** (`banklite-web`): the old `csurf` package is deprecated, so use a maintained library such as `csrf-csrf` (signed double submit) or a small synchronizer-token middleware. Plus a Fetch Metadata guard:

```js
// Reject cross-site state-changing requests (defense in depth alongside a CSRF token)
function fetchMetadataGuard(req, res, next) {
  const site = req.get('Sec-Fetch-Site');
  const unsafe = !['GET', 'HEAD', 'OPTIONS'].includes(req.method);
  if (unsafe && site === 'cross-site') return res.sendStatus(403);
  next();
}
app.use(fetchMetadataGuard);
```

Requests from old browsers send no `Sec-Fetch-Site` header and pass this guard, which is why it complements the token rather than replacing it.

## 4. Pitfalls
- **Disabling CSRF protection to fix a 403.** Fix the client to send the token instead.
- **Relying only on SameSite.** Same-site subdomains and browser differences remain. Keep tokens for cookie-authenticated state changes.
- **Tokens in GET URLs.** They leak through logs and Referer. Send them in a header or form body.
- **Accepting a token that is not tied to the session.** A token from the attacker's own session would then work. Bind it to the user's session.
- **Assuming JSON bodies are immune.** Servers that also accept `text/plain` or form encodings can be targeted by simple cross-site requests. Enforce `Content-Type: application/json`.

## 5. Try It
1. BankLite's mobile API uses `Authorization: Bearer` tokens only. Does it need CSRF tokens?
2. Why does `SameSite=Lax` not protect a state-changing `GET /api/payees/delete?id=7`?

<details><summary>Answer</summary>

1. No, because the browser never attaches the bearer token automatically. It needs CSRF protection only if some endpoints also accept cookies.
2. Lax sends cookies on top-level cross-site GET navigations, so a link or redirect from another site would carry the cookie. State changes must not use GET.

</details>

## 6. Recall
Q: What makes an endpoint vulnerable to CSRF?
A: It changes state, relies on credentials the browser sends automatically, and requires no unpredictable value or origin check.

Q: How does a synchronizer token stop CSRF?
A: The server requires a random per-session token that pages on other sites cannot read or guess.

Q: Why are bearer-token APIs not CSRF-prone?
A: Browsers do not attach Authorization headers automatically, so a cross-site page cannot send the token.

Q: What does the Sec-Fetch-Site header tell the server?
A: Whether a request came from the same origin, same site, a cross-site page or direct navigation.

@@ 3 | TOPIC | SSRF in Depth | Server-side request forgery, cloud metadata, allow lists and network controls | SHOULD
# SSRF in Depth

## 1. In Simple Words
**Analogy: asking the office assistant to fetch a file.** You are a visitor in the lobby. You cannot enter the records room, but you can ask the friendly assistant: "please fetch the document at this address". If the assistant fetches whatever address you name, you can make them bring you the HR records. SSRF is a server that fetches URLs on a user's behalf and so reaches places the user cannot.

| Office | SSRF |
|---|---|
| Visitor in the lobby | External attacker |
| Assistant with an access badge | Your server, inside the network |
| "Fetch from this address" | A URL parameter (webhook, avatar, import, PDF render) |
| Records room | Internal services, cloud metadata endpoint, admin APIs |
| Assistant's list of allowed rooms | Destination allow list |

## 2. How It Works
**Where SSRF appears**: "import from URL", webhook registrations, link previews, avatar or image fetching, PDF/HTML rendering, XML parsers resolving external entities, and integrations that take a partner's base URL.

**Why it is serious**
- **Cloud metadata**: cloud instances expose a link-local metadata service (e.g. `169.254.169.254`) that can return temporary credentials. AWS IMDSv2 requires a session token obtained with a PUT, which blocks most simple SSRF (enforce IMDSv2; verify current version of your provider's guidance).
- **Internal services** that trust the network: admin panels, Actuator, Elasticsearch, Redis HTTP interfaces.
- **Port scanning** of the internal network through response timing.

**Why blocklists fail**: an attacker can use alternative IP notations, DNS names that resolve to internal IPs, redirects to internal addresses, IPv6 forms, and DNS rebinding (the name resolves to a public IP at validation time and an internal IP at request time).

**Layered defenses**
1. **Avoid user-supplied URLs** where possible: let users pick from known integrations by ID.
2. **Allow list destinations**: exact hosts (and scheme `https`, standard port).
3. **Resolve and check IPs**, reject private, loopback, link-local and other special ranges; connect to the *checked* IP so DNS rebinding cannot swap it.
4. **Disable redirects** or re-validate each hop.
5. **Network egress control**: the fetcher runs in a segment that can only reach the internet through an egress proxy with its own allow list; block metadata IPs.
6. **Do not return raw responses** to the user; return parsed, expected data only.
7. **Timeouts and size limits**.

## 3. Worked Example
**Vulnerable**: BankLite lets business customers import a CSV statement "from URL".

```java
@PostMapping("/api/imports")
ImportResult importFromUrl(@RequestBody ImportRequest req) {
    String csv = restClient.get().uri(req.url()).retrieve().body(String.class);  // fetches anything
    return importer.parse(csv);
}
```

**Fixed**: only partner hosts on an allow list, HTTPS only, IPs checked, no redirects, and limits.

```java
private static final Set<String> ALLOWED_HOSTS = Set.of("exports.partnerbank.example");

URI validated(String raw) throws UnknownHostException {
    URI uri = URI.create(raw);
    if (!"https".equals(uri.getScheme()) || uri.getUserInfo() != null
            || !ALLOWED_HOSTS.contains(uri.getHost()) || (uri.getPort() != -1 && uri.getPort() != 443)) {
        throw new IllegalArgumentException("destination not allowed");
    }
    for (InetAddress a : InetAddress.getAllByName(uri.getHost())) {
        if (a.isLoopbackAddress() || a.isSiteLocalAddress() || a.isLinkLocalAddress()
                || a.isAnyLocalAddress() || a.isMulticastAddress()) {
            throw new IllegalArgumentException("destination resolves to internal address");
        }
    }
    return uri;
}

HttpClient client = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NEVER)
        .connectTimeout(Duration.ofSeconds(3))
        .build();
```

Notes: the host allow list is the main control; the IP check is a second layer. `InetAddress` helpers do not cover every special range (for example IPv6 unique-local `fc00::/7` or carrier-grade NAT `100.64.0.0/10`), and the HTTP client resolves DNS again, so a strict design also pins the resolved IP or sends traffic through an egress proxy that enforces the allow list. Read the body with a size cap and a request timeout.

**Express** follows the same structure: `new URL(raw)`, check `protocol === 'https:'` and an allow-listed `hostname`, use `dns.promises.lookup(host, { all: true })` to check addresses, and set `redirect: 'manual'` with `fetch`.

## 4. Pitfalls
- **Blocklisting `localhost` and `169.254.169.254` strings.** Alternate encodings, DNS names and redirects bypass string checks. Allow list and check resolved IPs.
- **Following redirects.** An allowed host can redirect to an internal address. Disable redirects or re-validate each one.
- **Returning the fetched body to the user.** That turns blind SSRF into full data theft. Return only parsed results.
- **Relying on application checks alone.** Add network egress restrictions so the fetcher cannot reach internal ranges even if code checks fail.
- **Leaving IMDSv1 enabled.** Enforce the token-based metadata version on cloud instances.

## 5. Try It
1. Why is validating the hostname string and then letting the HTTP client resolve it again risky?
2. Suggest a design for BankLite's avatar upload that avoids SSRF entirely.

<details><summary>Answer</summary>

1. DNS rebinding: the name can resolve to a public IP during validation and to an internal IP when the client connects. Pin the validated IP or enforce destinations at an egress proxy.
2. Do not fetch URLs: let users upload the image file directly, validate type and size, re-encode it server-side, and store it in a bucket served from a separate domain.

</details>

## 6. Recall
Q: What is SSRF?
A: Server-side request forgery: making a server send requests to destinations chosen by the attacker, often internal ones.

Q: Why is the cloud metadata endpoint a prime SSRF target?
A: It can return temporary cloud credentials for the instance's role.

Q: Why are blocklists weak against SSRF?
A: Alternate IP formats, DNS names, redirects and DNS rebinding bypass string-based blocks.

Q: Name two network-level SSRF controls.
A: An egress proxy with a destination allow list, and blocking metadata and private ranges from the fetching service.
