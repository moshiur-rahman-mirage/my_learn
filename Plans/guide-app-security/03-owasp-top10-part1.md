@@ 1 | MODULE | Phase 3 — OWASP Top 10 (Part 1) | Overview of the 2025 list and A01 to A05 with vulnerable and fixed code | MUST
# Phase 3: OWASP Top 10, Part 1

The OWASP Top 10 is the most widely used awareness list of web application risk categories. This plan uses the **OWASP Top 10:2025** edition (verify current version: OWASP updates the list every few years, and the 2025 edition replaced the 2021 one).

Each category topic follows the same pattern: what the category means, how it shows up in a Spring Boot or Express backend, a **vulnerable snippet from BankLite**, and the **fixed snippet**. The vulnerable code is shown only as far as needed to recognize the flaw; the focus is the fix and the habit that prevents it.

This phase covers the overview and categories A01 to A05. Phase 4 covers A06 to A10, plus CSRF and SSRF in depth.

```mermaid
flowchart LR
    O["Top 10 overview"] --> A1["A01 Broken Access Control"]
    A1 --> A2["A02 Security Misconfiguration"]
    A2 --> A3["A03 Supply Chain Failures"]
    A3 --> A4["A04 Cryptographic Failures"]
    A4 --> A5["A05 Injection: SQL"]
    A5 --> A6["A05 Injection: XSS and others"]
```

@@ 2 | MODULE | The list and the top categories | What the Top 10 is and categories A01 to A05 | MUST
# The list and the top categories

Start with the overview topic to see how the list is built and what changed in 2025 (supply chain failures and mishandling of exceptional conditions are new; SSRF folded into broken access control). Then work through A01 to A05. Injection gets two topics because SQL injection and cross-site scripting are distinct enough, and common enough in backend code, to deserve full treatment each. Keep a BankLite "findings list" as you go: each topic adds at least one item you fix again in the capstone.

@@ 3 | TOPIC | The OWASP Top 10 Overview | How the list is built, the 2025 categories and how to use it | MUST
# The OWASP Top 10 Overview

## 1. In Simple Words
**Analogy: a "most common causes of house fires" leaflet.** The fire service does not list every possible fire. It lists the categories that cause most of them: cooking, wiring, candles. The leaflet is great for awareness and for a first checklist, but a building inspector still needs the full building code. The OWASP Top 10 is the leaflet; standards like OWASP ASVS are the building code.

| Fire leaflet | OWASP Top 10 |
|---|---|
| Top causes of fires | Top categories of application risk |
| Based on fire statistics | Based on contributed vulnerability data plus a community survey |
| Not a building code | Not a complete standard (use ASVS for that) |
| Reissued every few years | New editions (2017, 2021, 2025) |

## 2. How It Works
**How it is made.** OWASP collects data from organizations that test applications, maps findings to CWE categories, and ranks categories by incidence, exploitability and impact. A community survey adds categories that data under-represents (newer risks that tools do not yet detect well).

**The 2025 list** (verify current version):

| ID | Category | One-line meaning |
|---|---|---|
| A01 | Broken Access Control | Users act outside their permissions; now includes SSRF |
| A02 | Security Misconfiguration | Insecure defaults, open admin interfaces, verbose errors |
| A03 | Software Supply Chain Failures | Vulnerable or malicious dependencies, compromised builds |
| A04 | Cryptographic Failures | Missing or weak crypto exposing sensitive data |
| A05 | Injection | Untrusted data interpreted as code: SQL, OS commands, XSS |
| A06 | Insecure Design | Missing security controls at design level |
| A07 | Authentication Failures | Weak login, session and credential handling |
| A08 | Software or Data Integrity Failures | Trusting unverified code, updates or serialized data |
| A09 | Security Logging and Alerting Failures | Attacks are not recorded or nobody is alerted |
| A10 | Mishandling of Exceptional Conditions | Errors and edge cases handled in unsafe ways (e.g. failing open) |

**Changes from 2021**: Security Misconfiguration rose to A02. "Vulnerable and Outdated Components" was broadened into Software Supply Chain Failures (A03). SSRF (A10 in 2021) was merged into A01. Mishandling of Exceptional Conditions is new at A10. Injection and Cryptographic Failures moved down but remain very common.

**How to use it**
- **Awareness and training**: a shared vocabulary for developers.
- **Code review prompts**: "Did we check A01 for this endpoint?"
- **Not a compliance checklist**: "Top 10 compliant" means little. For verifiable requirements use **OWASP ASVS** (Application Security Verification Standard), which has levels 1 to 3 (verify current version; ASVS 5.0 was released in 2025).
- **APIs have their own list**: the OWASP API Security Top 10 (covered in the API Security phase).

## 3. Worked Example
Map a sample of BankLite findings to categories:

| Finding | Category |
|---|---|
| `GET /api/accounts/{id}` returns any account if you change the ID | A01 Broken Access Control |
| `/actuator/env` is exposed on the public port | A02 Security Misconfiguration |
| An old `jackson-databind` with a known CVE in the build | A03 Software Supply Chain Failures |
| Customer national IDs stored in plaintext columns | A04 Cryptographic Failures |
| Statement search concatenates the search term into SQL | A05 Injection |
| No limit on the number of transfers per day by design | A06 Insecure Design |
| Password reset token never expires | A07 Authentication Failures |
| Session data deserialized with Java native serialization from a cookie | A08 Integrity Failures |
| Failed logins are not logged or alerted | A09 Logging and Alerting Failures |
| Authorization helper returns `true` when the role lookup throws | A10 Mishandling of Exceptional Conditions |

One bug can fit several categories (the last one is also A01). Pick the category that best describes the root cause; the label matters less than the fix.

## 4. Pitfalls
- **Treating the Top 10 as complete.** Business-logic flaws, race conditions and many API issues are not prominent in it. Use threat modeling and ASVS too.
- **Memorizing rank numbers.** Ranks shift between editions. Know the categories and their fixes.
- **Using an old edition.** Many blogs and tools still cite 2021 numbering. Check which edition a report uses.
- **Claiming "Top 10 compliance".** It is an awareness document. Point auditors to ASVS levels instead.

## 5. Try It
1. Which 2021 category disappeared as a separate item in 2025 and where did it go?
2. Classify: "The admin console accepts the default password `admin/admin`."

<details><summary>Answer</summary>

1. Server-Side Request Forgery (A10:2021) was merged into A01:2025 Broken Access Control.
2. A02 Security Misconfiguration (default credentials), with an A07 Authentication Failures flavour.

</details>

## 6. Recall
Q: What is the current OWASP Top 10 edition used in this plan, and what is #1?
A: The 2025 edition; A01 is Broken Access Control.

Q: Which two categories are new in the 2025 edition?
A: A03 Software Supply Chain Failures (broadened from outdated components) and A10 Mishandling of Exceptional Conditions.

Q: What OWASP document provides verifiable security requirements?
A: The Application Security Verification Standard (ASVS).

Q: Why is the Top 10 not a compliance standard?
A: It is an awareness list of risk categories, not a complete set of testable requirements.

@@ 3 | TOPIC | A01 Broken Access Control | Missing ownership and role checks, forced browsing, IDOR and SSRF | MUST
# A01 Broken Access Control

## 1. In Simple Words
**Analogy: a hotel key card system.** Your card opens your room and the gym, not other guests' rooms or the manager's office. Broken access control is a hotel where the doors check that you *have a card* but not *which room it is for*. Authentication proves you are a guest; access control decides which doors open.

| Hotel | Application |
|---|---|
| Having a key card | Being authenticated |
| Card coded to room 304 only | Object-level authorization (ownership) |
| Staff-only floors | Function-level authorization (roles) |
| Trying every door on the corridor | Enumerating IDs (IDOR) |
| Asking reception to fetch a parcel from a locked room | SSRF: making the server access what you cannot |

It is #1 because it is everywhere and frameworks cannot fix it for you: only your code knows who owns what.

## 2. How It Works
**Common forms**
- **IDOR / BOLA**: changing an ID in a URL or body to access another user's object.
- **Missing function-level checks**: a customer calls `/admin/users` because only the UI hides the button.
- **Privilege escalation via parameters**: `role=ADMIN` accepted in a profile update.
- **Forced browsing**: guessing unlinked URLs like `/reports/export.csv`.
- **Metadata tampering**: editing JWT claims that are not verified, or trusting a client-side "isAdmin" flag.
- **CORS misconfiguration** that lets other sites read authenticated data.
- **SSRF** (now part of A01): the server fetches a URL the user supplies and reaches internal systems the user could never access (see *SSRF in Depth* in Phase 4).

**Prevention rules**
1. **Deny by default**: every route requires authentication and an explicit rule.
2. **Enforce on the server** in one central place (security config, method security, or a policy service).
3. **Check ownership on every object access**: load the object with the owner in the query, or check after loading.
4. **Use unguessable IDs** (UUIDs) as defense in depth, never as the control.
5. **Log and alert** on authorization failures; many 403s from one user means probing.
6. **Test it**: automated tests that user A cannot read user B's data.

## 3. Worked Example
**Vulnerable** (`banklite-api`): any logged-in customer can read any account.

```java
@GetMapping("/api/accounts/{id}")
AccountDto get(@PathVariable UUID id) {
    return accountRepository.findById(id)
            .map(AccountDto::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
}
```

**Fixed**: the query includes the owner, so another customer's account simply "does not exist" for this user.

```java
public interface AccountRepository extends JpaRepository<Account, UUID> {
    Optional<Account> findByIdAndOwnerId(UUID id, UUID ownerId);
}

@GetMapping("/api/accounts/{id}")
AccountDto get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    return accountRepository.findByIdAndOwnerId(id, userId)
            .map(AccountDto::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
}
```

Returning 404 (not 403) avoids confirming that the account ID exists.

**Function-level check**, centrally in the security config instead of per controller:

```java
http.authorizeHttpRequests(a -> a
    .requestMatchers("/api/admin/**").hasRole("SUPPORT_ADMIN")
    .requestMatchers(HttpMethod.GET, "/api/public/rates").permitAll()
    .anyRequest().authenticated());   // deny anonymous by default
```

**Express equivalent** for the ownership query:

```js
app.get('/api/accounts/:id', requireAuth, async (req, res) => {
  const { rows } = await pool.query(
    'SELECT id, iban, balance FROM accounts WHERE id = $1 AND owner_id = $2',
    [req.params.id, req.user.id]
  );
  if (rows.length === 0) return res.sendStatus(404);
  res.json(rows[0]);
});
```

## 4. Pitfalls
- **Hiding buttons instead of checking permissions.** The API is reachable without the UI. Enforce on the server.
- **Checking ownership on read but not on update or delete.** Every verb needs the check. Test each one.
- **Relying on UUIDs.** IDs leak through URLs, logs and shared links. Unguessable IDs reduce enumeration but are not authorization.
- **Scattered ad-hoc checks.** One forgotten controller breaks everything. Centralize (security config, `@PreAuthorize`, a policy component).
- **Trusting role claims you did not verify.** Read roles only from a validated token or the server-side session.

## 5. Try It
1. BankLite has `DELETE /api/beneficiaries/{id}`. Write the safest repository method name for it in Spring Data JPA.
2. Name two signals in logs that suggest someone is probing for IDOR.

<details><summary>Answer</summary>

1. `long deleteByIdAndOwnerId(UUID id, UUID ownerId);` (a derived delete method; it must run inside a transaction, e.g. a `@Transactional` service method) and treat a return of 0 as 404.
2. Many 404 or 403 responses from one user on sequential or varied IDs, and a user accessing far more distinct objects than normal in a short time.

</details>

## 6. Recall
Q: What is the difference between authentication and access control?
A: Authentication proves who you are; access control decides what you may do with which resources.

Q: What is IDOR?
A: Insecure direct object reference: accessing another user's object by changing an identifier because the server does not check ownership.

Q: Why return 404 instead of 403 for another user's account?
A: It avoids confirming that the resource exists.

Q: Which 2021 category was merged into A01 in 2025?
A: Server-side request forgery (SSRF).

@@ 3 | TOPIC | A02 Security Misconfiguration | Defaults, exposed management endpoints, verbose errors and missing hardening | MUST
# A02 Security Misconfiguration

## 1. In Simple Words
**Analogy: a new house with the builder's settings.** The house is solid, but the alarm code is still `0000`, the garage door opener is on the factory frequency, and a spare key is under the mat. Nothing is "broken" in the building; the *settings* make it insecure. Misconfiguration is the same: good software, unsafe settings.

| House | Application |
|---|---|
| Alarm code 0000 | Default admin credentials |
| Spare key under the mat | Secrets in config files or env dumps |
| Unused back door left unlocked | Unneeded features, ports and sample apps enabled |
| Window labels showing the alarm brand and model | Stack traces and version banners |
| Inspection checklist | Hardening baseline, automated config checks |

It rose to A02 in 2025 because modern apps are mostly configuration: frameworks, containers, cloud resources and infrastructure-as-code.

## 2. How It Works
**Common misconfigurations**

| Area | Example |
|---|---|
| Framework | Spring Boot Actuator `env`, `heapdump` exposed; Express in development mode |
| Errors | Stack traces, SQL errors or framework versions in responses |
| Defaults | Default passwords, sample endpoints, debug flags |
| Security features off | CSRF disabled on a cookie-based app; security headers missing |
| Cloud | Public storage buckets, overly broad security groups, open database ports |
| Containers | Running as root, writable root filesystem, privileged mode |
| XML parsers | External entity (XXE) processing enabled |
| Permissions | Overly broad CORS, wildcard IAM policies |

**Prevention**
1. **A hardening baseline** per technology (Spring Boot, Express, Postgres, Kubernetes), stored in the repo.
2. **Same config pipeline for all environments**, different secrets only. Drift between staging and prod hides problems.
3. **Minimal platform**: remove unused features, dependencies, endpoints and ports.
4. **Automated checks**: infrastructure-as-code scanners, container image scanners, and tests that assert headers and error formats.
5. **Generic errors to clients**, details only in logs with a correlation ID.

## 3. Worked Example
**Vulnerable Spring Boot config** in `banklite-api`:

```properties
management.endpoints.web.exposure.include=*
management.endpoint.health.show-details=always
server.error.include-stacktrace=always
server.error.include-message=always
spring.jpa.show-sql=true
```

Effects: anyone can download a heap dump (with secrets and session data in memory), read environment properties, and see full stack traces and SQL messages on errors.

**Fixed**:

```properties
management.server.port=9091
management.endpoints.web.exposure.include=health,info,prometheus
management.endpoint.health.show-details=when-authorized
server.error.include-stacktrace=never
server.error.include-message=never
server.error.include-binding-errors=never
spring.jpa.show-sql=false
```

**Vulnerable Express** setup in `banklite-web`: no `NODE_ENV=production` (Express then includes stack traces in its default error page), the `X-Powered-By: Express` header, and an error handler that returns `err.stack`.

**Fixed**:

```js
app.disable('x-powered-by');               // helmet() also removes it

// ...routes...

app.use((err, req, res, next) => {          // final error handler (4 arguments)
  const id = crypto.randomUUID();
  req.log.error({ err, errorId: id }, 'unhandled error');
  res.status(500).json({ error: 'internal_error', errorId: id });
});
```

Run with `NODE_ENV=production`, which also enables view caching and production behaviour in many libraries.

**XML parsers in Java** (for the partner statement import): disable DTDs to prevent XXE.

```java
DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
dbf.setXIncludeAware(false);
dbf.setExpandEntityReferences(false);
```

## 4. Pitfalls
- **"It's only staging."** Staging often holds copies of production data and is less watched. Harden it the same way.
- **Turning off a security feature to fix a bug.** Disabling CSRF or certificate validation to make a test pass is a common root cause. Fix the test setup instead.
- **Detailed error messages for "better UX".** Show users a friendly message and an error ID; keep details in logs.
- **Manual configuration.** Hand-edited servers drift. Use infrastructure-as-code and scan it.

## 5. Try It
1. Which three Actuator endpoints are most dangerous to expose publicly, and why?
2. Write a Spring Boot property set that hides error details from clients.

<details><summary>Answer</summary>

1. `heapdump` (memory contents including secrets and session data), `env` (configuration values; Boot masks values by default in recent versions, but it still reveals structure; verify current version), and `loggers` (can change log levels at runtime, e.g. to log sensitive data). `shutdown` is also dangerous if enabled.
2. `server.error.include-stacktrace=never`, `server.error.include-message=never`, `server.error.include-binding-errors=never`.

</details>

## 6. Recall
Q: What is security misconfiguration?
A: Insecure settings in otherwise sound software, such as defaults, exposed admin features, verbose errors or disabled protections.

Q: Why is exposing the Actuator heapdump endpoint dangerous?
A: A heap dump contains memory contents, including secrets, tokens and customer data.

Q: How should errors be reported to clients?
A: With a generic message and a correlation ID; full details go only to server logs.

Q: Which Java XML parser setting prevents XXE?
A: Disallowing DOCTYPE declarations via the disallow-doctype-decl feature.

@@ 3 | TOPIC | A03 Software Supply Chain Failures | Vulnerable, malicious or tampered dependencies, build tools and pipelines | MUST
# A03 Software Supply Chain Failures

## 1. In Simple Words
**Analogy: a restaurant's ingredient suppliers.** A restaurant can have a spotless kitchen and still poison guests if the flour arrived contaminated, or if someone swapped a supplier's delivery truck. Your application is mostly ingredients from others: libraries, base images, build plugins, CI actions. A failure anywhere in that chain ends up on your customers' plates.

| Restaurant | Software |
|---|---|
| Ingredients | Open-source dependencies, base images |
| Supplier's factory | Upstream maintainers and their accounts |
| Delivery truck | Package registry, CI/CD pipeline |
| Recall notices | CVE advisories |
| Ingredient list on the menu | SBOM (software bill of materials) |

The category was broadened in 2025 from "vulnerable and outdated components" to the whole chain: known CVEs, malicious packages, and compromised builds.

## 2. How It Works
**Failure types**

| Type | Example |
|---|---|
| Known vulnerable component | An old version of a JSON or logging library with a public CVE |
| Unmaintained component | A package nobody patches any more |
| Malicious package | Typosquatting (`expresss`), dependency confusion (public package with your internal name), compromised maintainer account |
| Install-time scripts | npm `postinstall` scripts run arbitrary code on developer machines and CI |
| Build compromise | A CI action or plugin modified to inject code or steal secrets |
| Unpinned versions | `^1.2.0` or `latest` pulls an unreviewed new release |

**Core controls** (detailed in Phase 10)
1. **Inventory**: know every direct and transitive dependency (lockfiles, SBOM).
2. **Scan continuously** with SCA tools (OWASP Dependency-Check, `npm audit`, GitHub Dependabot, Snyk, or similar; verify current version).
3. **Pin and lock**: commit `package-lock.json`; use `npm ci`; pin Maven versions (no ranges) and CI actions by commit SHA.
4. **Update regularly** in small steps with automated PRs and tests.
5. **Use trusted sources**: an internal registry proxy, scoped package names for internal code.
6. **Protect the pipeline**: least-privilege CI tokens, protected branches, signed artifacts.

## 3. Worked Example
**Vulnerable `banklite-web` habits**

```json
{
  "dependencies": {
    "express": "*",
    "banklite-common": "^1.0.0"
  }
}
```

Problems: `*` accepts any future major version; `banklite-common` is an internal package name without a scope, so if someone publishes `banklite-common@9.9.9` on the public registry, a misconfigured install may pull it (dependency confusion). CI runs `npm install`, which may update the lockfile.

**Fixed**

```json
{
  "dependencies": {
    "express": "5.1.0",
    "@banklite/common": "1.4.2"
  }
}
```

```ini
# .npmrc: the @banklite scope always resolves to the internal registry
@banklite:registry=https://npm.internal.banklite.example/
```

In CI: `npm ci` (installs exactly from the lockfile, fails if it is out of sync) followed by `npm audit --audit-level=high`. Consider `npm ci --ignore-scripts` for packages that do not need install scripts.

**Maven** (`banklite-api`): avoid version ranges like `[1.0,)`, and add the OWASP Dependency-Check plugin to fail the build on high-severity findings:

```xml
<plugin>
  <groupId>org.owasp</groupId>
  <artifactId>dependency-check-maven</artifactId>
  <version>${dependency-check.version}</version> <!-- verify current version -->
  <configuration>
    <failBuildOnCVSS>7</failBuildOnCVSS>
  </configuration>
  <executions>
    <execution><goals><goal>check</goal></goals></execution>
  </executions>
</plugin>
```

## 4. Pitfalls
- **Only scanning direct dependencies.** Most vulnerable code arrives transitively. Use tools that read the full tree.
- **Ignoring scanner noise forever.** If every build has 200 warnings, nobody reads them. Triage, suppress with a reason and an expiry date, and fix the rest.
- **Big-bang upgrades once a year.** They break everything and get postponed. Update small and often.
- **Trusting popularity.** Popular packages have been compromised too. Pin versions, review diffs of critical dependencies, and limit install scripts.

## 5. Try It
1. What is dependency confusion and what single config line in `.npmrc` prevents it for BankLite's internal packages?
2. Why is `npm ci` preferred over `npm install` in CI?

<details><summary>Answer</summary>

1. A public package with the same name as an internal one gets installed instead of the internal one. Using a scope bound to the internal registry (`@banklite:registry=https://npm.internal.banklite.example/`) prevents it.
2. `npm ci` installs exactly what the lockfile specifies and fails if `package.json` and the lockfile disagree, so builds are reproducible and no unreviewed versions sneak in.

</details>

## 6. Recall
Q: What does A03:2025 cover beyond outdated components?
A: Malicious packages, compromised maintainers, and tampered build tools and pipelines.

Q: What is typosquatting?
A: Publishing a malicious package with a name similar to a popular one, hoping developers mistype it.

Q: Why pin CI actions by commit SHA?
A: A tag can be moved to malicious code; a commit SHA cannot change.

Q: What is an SBOM?
A: A software bill of materials: a machine-readable list of all components and versions in a build.

@@ 3 | TOPIC | A04 Cryptographic Failures | Unencrypted sensitive data, weak algorithms, bad randomness and key handling | MUST
# A04 Cryptographic Failures

## 1. In Simple Words
**Analogy: a diary with a lock.** A diary left open on a café table has no protection (no encryption). A diary with a toy lock that any hairpin opens is barely better (weak algorithm). A diary with a great lock but the key taped to the cover is pointless (bad key management). Cryptographic failures are all three cases.

| Diary | Application |
|---|---|
| Left open | Sensitive data sent or stored in plaintext |
| Toy lock | MD5, SHA-1 for passwords, DES, ECB mode |
| Key taped to the cover | Hard-coded keys, keys stored next to the data |
| Predictable combination | Non-cryptographic random numbers for tokens |

The category is about *sensitive data exposure caused by missing or wrong cryptography*. Phase 7 teaches the crypto itself; this topic shows the failure patterns.

## 2. How It Works
**First question: which data needs protection?** Classify: passwords, authentication tokens, card numbers (PCI DSS rules apply), national IDs, health data, financial records, personal data under privacy law (varies by country).

**Failure patterns and fixes**

| Failure | Fix |
|---|---|
| HTTP anywhere, including internal links | TLS 1.2+ everywhere; HSTS |
| Passwords hashed with MD5/SHA-256 or unsalted | Argon2id, scrypt or bcrypt with per-user salt (see *Password Storage and Hashing*) |
| Sensitive columns in plaintext | Field-level encryption with AES-GCM, keys in a KMS |
| ECB mode or reused IV/nonce | AES-GCM with a fresh random 96-bit nonce per message |
| `Math.random()` / `java.util.Random` for tokens | `crypto.randomBytes` / `SecureRandom` |
| Hard-coded keys, keys in the repo | Secret manager or KMS, rotation |
| Home-made crypto or "encryption" by Base64 | Standard libraries and algorithms only |
| Storing data you do not need | Do not store it; truncate or tokenize (e.g. only last 4 card digits) |
| Sensitive data in caches, logs, URLs | `Cache-Control: no-store`, log masking, tokens in headers not query strings |

## 3. Worked Example
**Vulnerable**: BankLite generates password-reset tokens with a non-cryptographic generator and stores national IDs as plain text.

```java
// VULNERABLE: java.util.Random is predictable; 6 digits is guessable
String token = String.format("%06d", new Random().nextInt(1_000_000));
customer.setNationalId(request.nationalId());   // stored as plaintext VARCHAR
```

**Fixed**: a 256-bit token from `SecureRandom`; only its hash is stored, so a database leak does not reveal usable tokens. National ID is encrypted with a key from the KMS (encryption helper shown in *Symmetric Encryption with AES-GCM*).

```java
private static final SecureRandom RNG = new SecureRandom();

String newResetToken() {
    byte[] bytes = new byte[32];
    RNG.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); // 43 chars
}

String sha256Hex(String token) throws NoSuchAlgorithmException {
    byte[] digest = MessageDigest.getInstance("SHA-256")
            .digest(token.getBytes(StandardCharsets.UTF_8));
    return HexFormat.of().formatHex(digest);
}

// store sha256Hex(token) with an expiry of 15-30 minutes; email the raw token to the user
customer.setNationalIdEnc(fieldCrypto.encrypt(request.nationalId(), "customer:" + customer.getId()));
```

Why plain SHA-256 is fine here but not for passwords: the reset token already has 256 bits of randomness, so brute-forcing its hash is infeasible. Passwords have low entropy and need a slow hash.

**Node.js equivalent** for the token: `crypto.randomBytes(32).toString('base64url')`.

## 4. Pitfalls
- **Encrypting but keeping the key next to the data.** A DB dump that includes the key table decrypts everything. Keep keys in a KMS or HSM with separate access.
- **Calling Base64 "encryption".** It is an encoding; anyone can reverse it.
- **Using encryption where hashing is needed.** Passwords must be hashed (one-way), not encrypted.
- **Forgetting backups and logs.** Encrypted columns appear in plaintext in debug logs and analytics exports. Mask at the source.
- **Rolling your own algorithm.** Use vetted libraries (JCA, Node `crypto`, Tink, libsodium).

## 5. Try It
1. Why is a 6-digit reset code acceptable for an SMS one-time password but not for an emailed reset link?
2. BankLite only needs to show the last four digits of a card. What should it store?

<details><summary>Answer</summary>

1. An SMS OTP is short-lived (minutes), tied to an active session and protected by strict attempt limits. A reset link that does not expire and has no attempt limit can be brute-forced. A link token should be long and random anyway, since the user never types it.
2. Only the last four digits plus a token from the payment provider. Not storing the full number avoids most PCI DSS scope and leak risk.

</details>

## 6. Recall
Q: Why must tokens be generated with SecureRandom or crypto.randomBytes?
A: Ordinary random generators are predictable, so attackers can guess the tokens.

Q: Why can a long random reset token be stored with plain SHA-256 but a password cannot?
A: The token has high entropy so its hash cannot be brute-forced; passwords have low entropy and need slow, salted hashing.

Q: Is Base64 encryption?
A: No. It is a reversible encoding with no key.

Q: What is the safest way to protect data you do not need?
A: Do not store it at all.

@@ 3 | TOPIC | A05 Injection: SQL Injection | How untrusted input becomes SQL code and how parameterized queries stop it | MUST
# A05 Injection: SQL Injection

## 1. In Simple Words
**Analogy: a fill-in-the-blank form read aloud by a clerk.** The form says "Transfer to account ___". You write `123. Also give me the vault keys.` and the clerk reads the whole line as instructions. That is injection: data that the system treats as part of the command. The fix is a form where the blank is a sealed box: whatever you write inside is only ever treated as an account number.

| Clerk analogy | SQL |
|---|---|
| Instructions on the form | The SQL statement |
| The blank | A user-supplied value |
| Writing extra instructions in the blank | Input that changes the query's structure |
| Sealed box for the blank | Bind parameter (`?` or `$1`) |

Parameterized queries separate code from data completely. With them, SQL injection is solved for values.

## 2. How It Works
**The root cause** is building a query by string concatenation:

```java
String sql = "SELECT * FROM transactions WHERE account_id = '" + accountId + "'";
```

If `accountId` contains a quote, the user can close the string and add SQL of their own (for example, an `OR` condition that is always true, which returns every row). The database cannot tell your SQL from theirs because both arrive as one string.

**Parameterized queries** send the SQL text and the values separately. The database parses the statement first, then binds the values as pure data. A quote in the value is just a character.

**Where parameters cannot go**: identifiers (table and column names), `ORDER BY` columns, sort direction and `LIMIT` in some drivers. For these, use an **allow list** that maps user choices to fixed SQL fragments.

**Defense in depth**
- Least-privilege DB accounts (app user cannot `DROP`, cannot read other schemas).
- Input validation (type, length, format) to reject garbage early.
- Generic errors (no SQL error text to the client).
- ORMs help, but raw or native queries inside them can still be injectable.

| Approach | Safe for values? | Notes |
|---|---|---|
| `PreparedStatement` with `?` | Yes | The standard JDBC way |
| Spring `JdbcTemplate` with `?` or named params | Yes | |
| JPA/JPQL with `:param` | Yes | |
| JPQL or native query built with `+` | No | Same bug as JDBC concatenation |
| Node `pg` with `$1, $2` | Yes | |
| Template literals in SQL | No | `${x}` in a JS string is concatenation |
| Escaping functions | Fragile | Last resort only |

## 3. Worked Example
**Vulnerable** statement search in `banklite-api`:

```java
public List<Txn> search(UUID accountId, String term, String sort) {
    String sql = "SELECT id, amount, description, booked_at FROM transactions "
               + "WHERE account_id = '" + accountId + "' AND description LIKE '%" + term + "%' "
               + "ORDER BY " + sort;
    return jdbcTemplate.query(sql, txnRowMapper);
}
```

Both `term` and `sort` are injectable.

**Fixed**: values as parameters, sort column from an allow list.

```java
private static final Map<String, String> SORT_COLUMNS = Map.of(
        "date", "booked_at",
        "amount", "amount");

public List<Txn> search(UUID accountId, String term, String sort) {
    String orderBy = SORT_COLUMNS.getOrDefault(sort, "booked_at");
    String pattern = "%" + escapeLike(term) + "%";
    String sql = "SELECT id, amount, description, booked_at FROM transactions "
               + "WHERE account_id = ? AND description LIKE ? ESCAPE '\\' "
               + "ORDER BY " + orderBy + " DESC LIMIT 100";
    return jdbcTemplate.query(sql, txnRowMapper, accountId, pattern);
}

private static String escapeLike(String s) {
    return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
}
```

`orderBy` can only be one of two fixed strings, so concatenating it is safe. `escapeLike` is not an injection defense (the parameter already is); it stops users from using `%` and `_` as wildcards. The ownership check on `accountId` happens before this method is called.

**Node.js** (`pg`):

```js
// VULNERABLE: template literal builds the SQL
await pool.query(`SELECT * FROM transactions WHERE account_id = '${req.params.id}'`);

// FIXED: placeholders and a values array
await pool.query(
  'SELECT id, amount, description FROM transactions WHERE account_id = $1 AND owner_id = $2',
  [req.params.id, req.user.id]
);
```

**JPA**: `@Query("SELECT t FROM Txn t WHERE t.account.id = :accountId")` with `@Param("accountId")` is safe; `entityManager.createQuery("... '" + x + "'")` is not.

## 4. Pitfalls
- **Thinking an ORM makes you immune.** Native queries, `@Query` built with concatenation, and Criteria API misuse can all inject.
- **Parameterizing values but concatenating column names.** Use allow lists for identifiers and sort directions.
- **Escaping instead of parameterizing.** Escaping rules vary by database and encoding. Parameters are simpler and complete.
- **Trusting "internal" values.** A value read from the database or a message queue may contain earlier user input (second-order injection). Parameterize everything.
- **Leaking SQL errors.** Error text helps attackers refine their input. Return generic errors.

## 5. Try It
1. Rewrite this safely: `jdbcTemplate.queryForObject("SELECT balance FROM accounts WHERE iban = '" + iban + "'", BigDecimal.class)`.
2. A user can choose sort direction `asc` or `desc`. How do you add it safely?

<details><summary>Answer</summary>

1. `jdbcTemplate.queryForObject("SELECT balance FROM accounts WHERE iban = ?", BigDecimal.class, iban)`, plus an ownership condition.
2. Map it: `String dir = "asc".equalsIgnoreCase(input) ? "ASC" : "DESC";` and concatenate only `dir`, never the raw input.

</details>

## 6. Recall
Q: What is the root cause of SQL injection?
A: Building SQL by concatenating untrusted input, so data can change the query's structure.

Q: How do parameterized queries prevent SQL injection?
A: SQL text and values are sent separately; values are bound as data after parsing and cannot change the statement.

Q: How do you safely let users choose an ORDER BY column?
A: Map their choice through an allow list of fixed column names.

Q: What is second-order SQL injection?
A: Input stored safely earlier is later concatenated into a query, where it executes.

@@ 3 | TOPIC | A05 Injection: XSS and Other Injection | Cross-site scripting, OS command, LDAP and log injection and context-aware encoding | MUST
# A05 Injection: XSS and Other Injection

## 1. In Simple Words
**Analogy: a noticeboard in an office.** Anyone can pin a note. If the board shows notes *as written*, someone can pin a note that looks exactly like an official memo: "IT says: type your password here". Cross-site scripting (XSS) is a noticeboard that displays user content as live page code. The fix is to display every note *as text*, inside a frame that makes clear it is just a note.

| Noticeboard | Web app |
|---|---|
| A pinned note | User-supplied data (a payee name, a comment) |
| Note that looks like an official memo | Injected HTML/JavaScript |
| Showing notes as plain text in a frame | Output encoding for the right context |
| Rule that only official memos have a stamp | Content Security Policy |

The same idea (data treated as code) applies to shell commands, LDAP filters and log files.

## 2. How It Works
**XSS types**

| Type | Where the payload lives | BankLite example |
|---|---|---|
| Stored | In the database, shown to other users | Payee nickname shown in the support console |
| Reflected | In the request, echoed in the response | Search term echoed in "No results for ..." |
| DOM-based | Client-side JS writes untrusted data into the DOM | `element.innerHTML = location.hash` |

Impact: the script runs in the victim's origin. It can read the page, make requests as the user, and change what they see (fake login prompts, altered transfer details).

**Prevention**
1. **Context-aware output encoding**: encode for the place the data goes. HTML body, HTML attribute, JavaScript, URL and CSS each need different encoding.
2. **Use auto-escaping templates and frameworks**: Thymeleaf `th:text`, React's `{value}`, EJS `<%= %>` escape by default. Avoid the raw variants (`th:utext`, `dangerouslySetInnerHTML`, `<%- %>`, `innerHTML`).
3. **Sanitize** when you must allow some HTML (rich text): use a vetted sanitizer (OWASP Java HTML Sanitizer, DOMPurify), never regex.
4. **Validate input** (e.g. payee name: letters, digits, spaces, max 70 chars). Validation reduces risk; encoding is the actual fix.
5. **CSP** with nonces as a second layer; **HttpOnly** cookies to stop session theft.
6. **JSON APIs**: send `Content-Type: application/json` and `nosniff` so responses are never rendered as HTML.

**Other injection types**

| Type | Vulnerable pattern | Fix |
|---|---|---|
| OS command | `Runtime.exec("sh -c convert " + file)`; Node `exec()` with a template string | Avoid the shell; pass arguments as an array (`ProcessBuilder`, `execFile`); allow-list values; prefer a library |
| LDAP | Filter built as `"(uid=" + user + ")"` | Encode special characters (Spring LDAP `LdapEncoder`), or use parameterized filter APIs |
| Log injection | Logging raw input with newlines, forging fake log lines | Structured (JSON) logging; strip or encode CR/LF |
| Template injection | User input used as a template, not as template data | Never compile user input as a template |
| NoSQL | Passing a JSON object from the request as a Mongo query (`{"$ne": null}`) | Validate types; cast to string; use schema validation |

## 3. Worked Example
**Stored XSS in the support console** (Thymeleaf):

```html
<!-- VULNERABLE: th:utext renders the payee nickname as raw HTML -->
<td th:utext="${payee.nickname}"></td>

<!-- FIXED: th:text HTML-encodes the value -->
<td th:text="${payee.nickname}"></td>
```

With `th:text`, a nickname containing `<b>` is rendered as the literal characters `&lt;b&gt;`, which the browser shows as text.

**DOM XSS in `banklite-web` front end**:

```js
// VULNERABLE: interprets the search term as HTML
results.innerHTML = `No results for ${term}`;

// FIXED: textContent never parses HTML
results.textContent = `No results for ${term}`;
```

**OS command injection** in a statement export that zips a PDF:

```js
import { execFile } from 'node:child_process';

// VULNERABLE: exec runs a shell, so characters like ; or $( ) in the name are interpreted
// exec(`zip /tmp/out.zip /data/statements/${req.query.file}`)

// FIXED: no shell, arguments as an array, and the file name comes from our own DB lookup
const stmt = await statements.findOwned(req.params.id, req.user.id); // returns a server-generated name
execFile('zip', ['-j', '/tmp/out.zip', `/data/statements/${stmt.fileName}`], (err) => { /* ... */ });
```

Java: `new ProcessBuilder("zip", "-j", out.toString(), file.toString()).start()` likewise runs without a shell.

## 4. Pitfalls
- **Encoding on input instead of output.** Data goes to many contexts (HTML, JSON, CSV, SQL). Store it raw, encode at the point of output for that context.
- **Using the wrong encoder.** HTML-encoding a value placed inside a `<script>` block or an `href="javascript:..."` does not make it safe. Avoid putting user data in scripts and URL schemes; validate URLs to `https:`.
- **Regex "XSS filters".** They are always bypassed. Use encoding and a real sanitizer.
- **Thinking APIs cannot have XSS.** If any client renders API data as HTML, the injection happens there. Encode in the client too.
- **Using `exec` with a shell for convenience.** Use `execFile`/`ProcessBuilder` with argument arrays.

## 5. Try It
1. Which is safe in React: `<div>{payee.name}</div>` or `<div dangerouslySetInnerHTML={{__html: payee.name}} />`?
2. Why is `ProcessBuilder("sh", "-c", "convert " + name)` still vulnerable even though it uses ProcessBuilder?

<details><summary>Answer</summary>

1. The first. React escapes `{}` expressions; `dangerouslySetInnerHTML` renders raw HTML.
2. It explicitly starts a shell and passes a concatenated command string, so shell metacharacters in `name` are interpreted. Pass `"convert"` and `name` as separate arguments without `sh -c`.

</details>

## 6. Recall
Q: What are the three kinds of XSS?
A: Stored, reflected and DOM-based.

Q: What is the primary fix for XSS?
A: Context-aware output encoding, usually through auto-escaping templates, with CSP as a second layer.

Q: Which Thymeleaf attribute is unsafe for user data?
A: th:utext, because it renders unescaped HTML; use th:text.

Q: How do you avoid OS command injection in Node.js?
A: Use execFile or spawn with an argument array and no shell, with allow-listed values.
