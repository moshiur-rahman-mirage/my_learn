@@ 1 | MODULE | Phase 10 — Supply Chain, Secrets and Security Testing | Dependency security, SBOMs, secrets management, SAST, DAST, code review and security tests in CI | MUST
# Phase 10: Supply Chain, Secrets and Security Testing

The earlier phases taught you what secure code looks like. This phase is about keeping it secure over time, in a team, with hundreds of dependencies and a pipeline that deploys many times a day.

The first section handles what goes *into* your build: third-party dependencies (A03 Software Supply Chain Failures in depth) and secrets (API keys, database passwords, signing keys) that must never end up in Git or images. The second section is about *finding* problems: static analysis (SAST) and secure code review, dynamic testing (DAST) and how all the scanners fit into CI/CD, and writing your own security tests so that every fixed BankLite bug stays fixed.

Tool names are examples, not endorsements; the market changes quickly (verify current version and licensing of any tool before adopting it).

@@ 2 | MODULE | What goes into the build | Dependencies, SBOMs, build integrity and secrets | MUST
# What goes into the build

BankLite's own code is a small fraction of what runs in production: Spring Boot, Jackson, Hibernate, the JDBC driver, Express, its middleware and their transitive dependencies, plus base images and CI actions. The first topic covers how to know what you ship, how to find and fix known vulnerabilities, and how to make builds trustworthy. The second covers secrets: where they live, how apps get them, how to rotate them, and what to do when one leaks into a commit.

@@ 3 | TOPIC | Dependency Security and SCA | Software composition analysis, triage, updates, SBOMs and build provenance | MUST
# Dependency Security and SCA

## 1. In Simple Words
**Analogy: a food recall system.** Supermarkets keep a record of which batch of which product went onto which shelf. When a supplier announces "batch 4471 of this sauce is contaminated", the shop finds every jar within minutes and pulls it. Software composition analysis (SCA) is that record plus the recall feed: it lists every library in your build and matches it against published vulnerabilities.

| Food recall | Software |
|---|---|
| Product batch record | Lockfile and SBOM |
| Recall notice | CVE / security advisory |
| Matching notices to shelves | SCA scan |
| Pulling the jar | Upgrading or removing the dependency |
| Seal from a trusted factory | Signed artifacts and provenance |

## 2. How It Works
**SCA tools** read your manifests and lockfiles (`pom.xml`, `package-lock.json`), build the full dependency tree, and match components against vulnerability databases (NVD, GitHub Advisory Database, OSV). Examples: OWASP Dependency-Check, `npm audit`, GitHub Dependabot, Snyk, Trivy, Grype (verify current version).

**Triage questions for each finding**

| Question | Why |
|---|---|
| Is the vulnerable component in the runtime classpath, or test/build only? | Test-only findings are lower risk |
| Is the vulnerable function reachable from our code? | Some tools do reachability analysis |
| Is it exposed to untrusted input? | Exposure raises likelihood |
| Is there a fixed version? Is it a patch or a major upgrade? | Drives effort and timeline |
| Is there a known exploited status (e.g. CISA KEV list)? | Known exploitation means fix now |

**Remediation SLAs** (example policy): critical and exploited within days, high within 2 weeks, medium within a quarter. Suppressions need a reason, an owner and an expiry date.

**Keep upgrades small and continuous**: automated update PRs (Dependabot, Renovate) with tests; use the Spring Boot BOM so Spring manages compatible versions; avoid pinning transitive versions by hand unless patching a CVE, and remove the override when the parent catches up.

**SBOM** (software bill of materials): a machine-readable inventory of components, in CycloneDX or SPDX format, generated during the build and stored with each release. When a new CVE appears, you query SBOMs to see which deployed versions contain the component.

**Build integrity**
- Reproducible, isolated CI builds from the lockfile (`npm ci`, Maven with fixed versions).
- Pin CI actions and base images by digest/SHA.
- Sign artifacts and images (e.g. Sigstore cosign) and verify signatures at deploy time.
- Record provenance (which source commit and pipeline produced the artifact); the SLSA framework defines levels for this (verify current version).
- Use an internal registry proxy so builds do not fetch directly from the internet.

## 3. Worked Example
BankLite's pipeline gains an SCA and SBOM stage. Maven side, generating a CycloneDX SBOM:

```xml
<plugin>
  <groupId>org.cyclonedx</groupId>
  <artifactId>cyclonedx-maven-plugin</artifactId>
  <version>${cyclonedx.version}</version> <!-- verify current version -->
  <executions>
    <execution>
      <phase>package</phase>
      <goals><goal>makeAggregateBom</goal></goals>
    </execution>
  </executions>
</plugin>
```

This writes `target/bom.json` (and `bom.xml`), which CI stores as a release artifact.

Node side, in CI:

```bash
npm ci --ignore-scripts          # exact lockfile versions, no install scripts
npm audit --omit=dev --audit-level=high
npm sbom --sbom-format cyclonedx > sbom.json   # npm 10+; verify current version
```

**Triage example**: the scan reports a high-severity CVE in a YAML parsing library pulled in transitively by a test tool.

| Step | Result |
|---|---|
| Scope | `test` scope only, not in the production jar |
| Reachable from production? | No |
| Fix available? | Yes, minor version |
| Decision | Upgrade in the next routine dependency PR; no emergency release |

Contrast: a critical CVE in the JSON library used to parse every request body, with a public exploit. That is runtime, reachable and exposed: patch, test and release the same day, and check logs for exploitation attempts.

## 4. Pitfalls
- **Failing every build on every finding.** Teams then disable the scanner. Fail on high/critical in runtime scope, track the rest.
- **Permanent suppressions.** They hide new risk. Require an expiry and review.
- **Updating only when a CVE forces you.** Big jumps break things and slow emergency patches. Update continuously in small steps.
- **Scanning source but not images.** OS packages in the base image have CVEs too. Scan container images.
- **Trusting new packages because they are popular.** Check maintenance, maintainers and install scripts before adding a dependency; fewer dependencies mean less risk.

## 5. Try It
1. A new critical CVE is announced in a logging library. Which artifact lets you answer "which BankLite releases in production are affected?" in minutes?
2. List three questions to ask before adding a new npm dependency to `banklite-web`.

<details><summary>Answer</summary>

1. The SBOMs stored for each release (queried by component name and version), combined with a record of which release is deployed where.
2. Is it actively maintained and widely used? How many transitive dependencies and install scripts does it bring? Could we write the small piece we need ourselves or use the standard library? Also check its license and recent security history.

</details>

## 6. Recall
Q: What does software composition analysis do?
A: It inventories all direct and transitive dependencies and matches them against known vulnerability databases.

Q: What is an SBOM used for?
A: A machine-readable component list per release, used to find affected releases quickly when new vulnerabilities appear.

Q: Which factors raise the priority of a dependency CVE?
A: Runtime scope, reachable vulnerable code, exposure to untrusted input, and known active exploitation.

Q: How do signing and provenance protect the supply chain?
A: They prove an artifact was built from a known commit by a trusted pipeline and was not altered before deployment.

@@ 3 | TOPIC | Secrets Management | Secret stores, injection into apps, rotation, scanning and responding to a leaked secret | MUST
# Secrets Management

## 1. In Simple Words
**Analogy: a key box with a guard.** In a badly run office, door keys are taped under desks and copied for anyone who asks. In a well-run one, keys live in a locked key box; a guard hands a key only to people on the list, writes each loan in a book, and changes the locks regularly. A secret manager is that key box with a guard.

| Office | Secrets |
|---|---|
| Keys taped under desks | Secrets in code, config files, images, chat |
| Locked key box | Secret manager (Vault, cloud secret managers) |
| Guard's list | Access policies per service identity |
| Loan book | Audit log |
| Changing locks | Rotation |
| Keys that expire at 6pm | Dynamic, short-lived credentials |

## 2. How It Works
**What counts as a secret**: database passwords, API keys, OAuth client secrets, signing and encryption keys, webhook secrets, TLS private keys, cloud credentials, session secrets.

**Where secrets must not be**: source code, `application.yml`/`.env` files in Git, container images, CI logs, front-end bundles, tickets and chat, and log files.

**Storage options**

| Option | Notes |
|---|---|
| Secret manager (HashiCorp Vault, AWS Secrets Manager, GCP Secret Manager, Azure Key Vault) | Central, access-controlled, audited, supports rotation |
| Kubernetes Secrets | Base64, not encryption by default; enable encryption at rest and RBAC, or sync from a secret manager |
| Environment variables | Common injection mechanism; can leak via process listings, crash dumps and debug endpoints |
| Files mounted at runtime | Often safer than env vars; readable only by the app user |

**Best practice: identity-based access, no "secret zero"**. The app authenticates to the secret manager using its platform identity (cloud IAM role, Kubernetes service account), so no bootstrap password has to be stored anywhere.

**Dynamic secrets**: the secret manager creates short-lived DB credentials per instance and revokes them on expiry. A leak is useful only for minutes or hours.

**Rotation**: plan for it from the start. Support two valid secrets at once (old and new) during the switch, e.g. accept both webhook secrets for a day, or create the new DB user before removing the old one.

**Detection**: pre-commit hooks and CI secret scanning (gitleaks, TruffleHog, GitHub secret scanning; verify current version); prefixes on your own API keys make them detectable.

## 3. Worked Example
**Vulnerable**: a committed config file in `banklite-api`.

```yaml
# application.yml (committed)
spring:
  datasource:
    url: jdbc:postgresql://db.internal:5432/banklite
    username: banklite_app
    password: S3cr3t-Pa55!
partner:
  cards:
    webhook-secret: whsec_live_4f9a...
```

**Fixed**: placeholders only, with values supplied at runtime from the secret manager (here via environment variables populated by the platform, or by Spring Cloud Vault / a cloud integration):

```yaml
spring:
  datasource:
    url: jdbc:postgresql://db.internal:5432/banklite
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
partner:
  cards:
    webhook-secret: ${CARDS_WEBHOOK_SECRET}
```

**Incident: the old password was in Git history.** Deleting the line in a new commit does not help; history keeps it. Response:

| Step | Action |
|---|---|
| 1. Rotate | Create a new DB password (or user) and deploy it; then disable the old one. Rotation first, cleanup second. |
| 2. Investigate | Check DB and secret-manager audit logs for use of the old credential since the commit date |
| 3. Scope | Who had repo access? Was the repo ever public or forked? |
| 4. Clean up | Optionally rewrite history (e.g. `git filter-repo`) and invalidate caches and forks; treat the secret as compromised regardless |
| 5. Prevent | Add secret scanning in pre-commit and CI; move to dynamic DB credentials |

**Express** side: `SESSION_SECRET` and partner keys are read from `process.env` populated at runtime, never from a committed `.env` file; `.env` is in `.gitignore`, and a `.env.example` with dummy values documents the variables.

## 4. Pitfalls
- **"Removing" a leaked secret with a new commit.** It remains in history and clones. Rotate immediately.
- **Sharing one secret across environments.** A dev leak becomes a prod breach. Separate secrets per environment.
- **Logging configuration at startup.** Many apps print all properties. Mask secrets or do not log config.
- **Secrets in front-end code.** Anything shipped to the browser is public. Keep secrets in the BFF.
- **No rotation plan.** If rotation means downtime, it never happens. Design for two valid secrets during rollover.

## 5. Try It
1. A developer pastes a live API key in a team chat to help debug. What should happen?
2. Why are dynamic database credentials better than a static password in a secret manager?

<details><summary>Answer</summary>

1. Treat it as leaked: rotate the key, check the provider's logs for misuse, delete the message, and remind the team of the secret-sharing process (share access to the secret manager entry, not the value).
2. They are unique per instance and short-lived, so a leaked credential expires quickly, can be traced to one instance, and is revoked automatically.

</details>

## 6. Recall
Q: What is the first step when a secret is found in Git history?
A: Rotate the secret immediately; removing it from history comes later and does not make it safe.

Q: How can an app access a secret manager without a stored bootstrap secret?
A: By authenticating with its platform identity, such as a cloud IAM role or Kubernetes service account.

Q: Are Kubernetes Secrets encrypted by default?
A: No. They are Base64-encoded; encryption at rest and RBAC must be configured.

Q: How do you rotate a secret without downtime?
A: Allow old and new values to be valid during a rollover period, switch clients, then revoke the old one.

@@ 2 | MODULE | Finding problems | SAST, code review, DAST, pipeline integration and security tests | MUST
# Finding problems

No single technique finds everything. Static analysis reads code and finds patterns such as injection sinks; human review finds logic and authorization flaws that tools cannot understand; dynamic testing probes the running app and finds configuration and runtime issues; and your own security tests prove specific threats are handled and stay handled. These three topics show what each technique is good at, how to wire them into BankLite's CI/CD pipeline without drowning in noise, and how to turn threat-model entries into automated tests.

@@ 3 | TOPIC | SAST and Secure Code Review | Static analysis tools, taint analysis, triage and a secure code review checklist | MUST
# SAST and Secure Code Review

## 1. In Simple Words
**Analogy: a spell checker and an editor.** A spell checker (SAST) reads every word quickly and flags known mistakes, with some false alarms, but it cannot tell whether your argument makes sense. An editor (human reviewer) reads more slowly but notices that paragraph three contradicts paragraph one. You want both: the tool for breadth, the human for meaning.

| Writing | Code security |
|---|---|
| Spell checker | SAST tool (Semgrep, CodeQL, SonarQube, SpotBugs with Find Security Bugs) |
| Known misspellings | Known vulnerable patterns (concatenated SQL, `th:utext`) |
| False alarms on names | False positives |
| Editor checking the argument | Reviewer checking authorization and business logic |
| Style guide | Secure coding standard and review checklist |

## 2. How It Works
**SAST** analyzes source or bytecode without running it.
- **Pattern rules** match risky constructs (e.g. `Runtime.exec` with string concatenation).
- **Taint analysis** follows data from **sources** (request parameters) through the code to **sinks** (SQL execution, HTML output, file paths) and reports flows without a **sanitizer** (parameter binding, encoding).
- Runs on every pull request; fast tools in the PR, deeper scans nightly.

**Strengths and limits**

| SAST finds well | SAST misses |
|---|---|
| Injection flows, unsafe APIs, hard-coded secrets, weak crypto calls, insecure deserialization | Missing authorization checks, IDOR, business logic, race conditions, misconfigured infrastructure, design flaws |

**Handling findings**: triage each as true positive, false positive or accepted risk. Mark false positives in the tool with a reason so they do not return. Write **custom rules** for your codebase's own dangerous patterns (for example, BankLite's rule "any repository method `findById` on `Account` used in a controller").

**Secure code review**: every change touching authentication, authorization, money movement, crypto, input parsing or external calls gets a security-focused review. Small PRs make this realistic.

**BankLite review checklist**

| Area | Questions |
|---|---|
| Authentication | Does every new endpoint require authentication unless deliberately public? |
| Authorization | Is ownership checked for every object ID in path, query and body? Is the check in the service/policy layer? |
| Input | Is there a request DTO with validation and no unknown fields? |
| Output | Response DTO only? No entities, no sensitive fields? |
| Injection | Parameterized queries only? No string-built SQL, shell or templates? |
| Errors | Fail closed? No details leaked? Transactions roll back on error? |
| Secrets/crypto | No secrets in code? Standard libraries, correct modes, CSPRNG? |
| Logging | Security events logged without secrets? |
| Dependencies | New libraries justified and scanned? |
| Limits | Rate, size, page and time limits on new operations? |

## 3. Worked Example
A custom Semgrep rule for BankLite that flags JDBC queries built by concatenation (Semgrep syntax; verify against current Semgrep docs):

```yaml
rules:
  - id: banklite-jdbctemplate-string-concat
    languages: [java]
    severity: ERROR
    message: SQL built with string concatenation; use ? placeholders and pass values as arguments
    patterns:
      - pattern-either:
          - pattern: $JDBC.query($A + $B, ...)
          - pattern: $JDBC.queryForObject($A + $B, ...)
          - pattern: $JDBC.update($A + $B, ...)
      - pattern-not: $JDBC.$M("..." + "...", ...)
```

The `pattern-not` line excludes concatenation of two string literals (a long SQL string split over lines), which is safe. The fixed search method from *A05 Injection: SQL Injection* would still be flagged because it appends `orderBy`, a variable chosen from an allow list. That is a true "needs human check" case: the reviewer confirms the allow list and marks it with an inline suppression comment and a reason.

**A review finding no tool would catch**, from a BankLite PR:

```java
@PostMapping("/api/accounts/{id}/close")
void close(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    accountService.close(id);          // reviewer: where is the ownership check?
}
```

No injection, no dangerous API, so SAST stays silent. The checklist question "is ownership checked for every object ID?" catches it. The fix adds `@PreAuthorize("@accountPolicy.canClose(authentication, #id)")` on `AccountService.close` plus a negative test.

## 4. Pitfalls
- **Running SAST with default rules and never tuning.** Noise leads to ignored results. Tune, triage and add custom rules.
- **Believing a clean SAST scan means secure.** Authorization and logic flaws are invisible to it. Keep human review.
- **Reviewing huge PRs.** Security issues hide in 3,000-line diffs. Keep changes small and flag sensitive areas.
- **No shared checklist.** Each reviewer checks different things. Use a short, specific checklist.
- **Fixing the finding, not the pattern.** If one controller lacked a check, search for others and add a rule.

## 5. Try It
1. Name two BankLite bugs from earlier phases that SAST would likely find and two it would likely miss.
2. Write one checklist question for reviewing a change to the transfer service.

<details><summary>Answer</summary>

1. Likely found: SQL concatenation in statement search; `th:utext` with user data (and hard-coded keys). Likely missed: missing ownership check on account endpoints (IDOR); check-then-debit race in transfers; failing open in the fraud check.
2. "Is the debit an atomic conditional update with a checked row count, inside a transaction, with an idempotency key and daily limit enforced?"

</details>

## 6. Recall
Q: What is taint analysis?
A: Tracking untrusted data from sources to sensitive sinks and reporting flows that lack a sanitizer.

Q: Which vulnerability classes does SAST typically miss?
A: Missing authorization, IDOR, business logic flaws, race conditions and design issues.

Q: How should false positives be handled?
A: Mark them in the tool with a reason so they do not reappear, and tune rules if they are frequent.

Q: When should a change get a security-focused review?
A: When it touches authentication, authorization, money movement, crypto, input parsing or external calls.

@@ 3 | TOPIC | DAST and Security Testing in CI/CD | Dynamic scanning, pipeline stages, gates, and where penetration tests fit | SHOULD
# DAST and Security Testing in CI/CD

## 1. In Simple Words
**Analogy: a building inspector versus the architect's drawings.** Reviewing drawings (SAST) catches design and wiring mistakes on paper. But some problems only show up in the finished building: a fire door that sticks, an alarm that is not connected. An inspector walks through the real building and tries the doors (DAST). A security pipeline is the construction schedule that says which inspection happens at which stage.

| Building | Software |
|---|---|
| Checking drawings | SAST, SCA, secret scanning on code |
| Walking the finished building | DAST against a running app |
| Inspection schedule | CI/CD pipeline stages |
| "No occupancy until fire inspection passes" | Quality gate |
| Specialist structural survey | Manual penetration test |

## 2. How It Works
**DAST** tools (for example OWASP ZAP, Burp Suite, Nuclei; verify current version) send requests to a running application and analyze responses: missing headers, cookie flags, reflected input, verbose errors, known misconfigurations, exposed files. **Authenticated scans** (with a test user's session or token) reach much more. API scans use the OpenAPI spec to know every endpoint.

**DAST strengths and limits**

| Finds well | Misses |
|---|---|
| Missing headers and cookie flags, TLS issues, verbose errors, reflected XSS, exposed admin paths, some injection | Authorization logic across users, business flows, code paths not reached by the crawler |

Only scan systems you own or are authorized to test, in a test environment with test data.

**A pipeline for BankLite**

| Stage | Checks | Gate |
|---|---|---|
| Developer machine | Pre-commit secret scan, IDE SAST plugin | Advisory |
| Pull request | Unit + security tests, SAST (fast rules), SCA, secret scan, IaC scan | Block on high/critical new findings |
| Build | SBOM, container image scan, artifact signing | Block on critical in runtime image |
| Deploy to test | Integration tests, DAST baseline (passive) and API scan, authorization test suite | Block on high |
| Nightly | Full SAST, active authenticated DAST against test environment | Ticket, not block |
| Production | Signature verification at deploy, runtime monitoring | Block unsigned images |
| Periodic | Manual penetration test, threat model review | Findings tracked to closure |

**Gating philosophy**: block on *new* high-severity findings in the PR ("don't make it worse"), track existing debt separately with a burn-down plan. Gates that block for old issues get bypassed.

**Penetration tests** by skilled testers find chained and logic issues that tools miss. Do them before major launches and periodically; give testers architecture docs and test accounts so time goes to depth, not discovery.

## 3. Worked Example
A GitHub Actions job (sketch) that runs a ZAP baseline scan against BankLite's test deployment after deploy. Pin action versions by commit SHA in real use:

```yaml
name: dast-baseline
on:
  workflow_run:
    workflows: ["deploy-test"]
    types: [completed]

jobs:
  zap:
    if: ${{ github.event.workflow_run.conclusion == 'success' }}
    runs-on: ubuntu-latest
    permissions:
      contents: read
      issues: write
    steps:
      - uses: actions/checkout@<pinned-sha>
      - name: ZAP baseline scan
        uses: zaproxy/action-baseline@<pinned-sha>      # verify current version
        with:
          target: https://test.banklite.example
          rules_file_name: .zap/rules.tsv              # tune: IGNORE / WARN / FAIL per rule
          fail_action: true
```

The **baseline** scan is passive: it spiders the site and inspects responses without attacking, so it is safe for shared test environments and fast enough for every deploy. A `rules.tsv` file marks rule IDs as `FAIL` (for example missing CSP or cookie without `Secure`), `WARN` or `IGNORE` with a comment explaining why.

Typical first-run findings for `banklite-web` and their fixes from earlier phases:

| Finding | Fix |
|---|---|
| Cookie without SameSite attribute | Session cookie config (Phase 2) |
| CSP header not set on error pages | Helmet registered before routes and error handler (Phase 9) |
| Server leaks version via `X-Powered-By` | Helmet / `app.disable('x-powered-by')` |
| Application error disclosure | Generic error handler with error ID |

## 4. Pitfalls
- **Unauthenticated scans only.** Most of BankLite sits behind login. Configure authenticated scans with test users.
- **Running active scans against production or shared data.** Active scans submit forms and can create records. Use isolated test environments.
- **Blocking on every legacy finding.** Gates get disabled. Block on new high-severity issues; track the backlog.
- **Treating tools as a substitute for authorization tests.** DAST does not know that user A must not see user B's data. Write those tests yourself.
- **Pen test reports without follow-up.** Track findings to closure and add regression tests.

## 5. Try It
1. Which stage should catch: (a) a hard-coded API key, (b) a missing `Secure` cookie flag, (c) a vulnerable OS package in the base image?
2. Why is a passive baseline scan suitable for every deploy, but an active scan is better nightly?

<details><summary>Answer</summary>

1. (a) Pre-commit and PR secret scanning; (b) DAST baseline after deploy to test (and a hardening test); (c) container image scan in the build stage.
2. Passive scans only observe responses, so they are fast and do not change data. Active scans send attack-like inputs, take longer and may create or modify records, so they run on a schedule in an isolated environment.

</details>

## 6. Recall
Q: What does DAST test?
A: A running application, by sending requests and analyzing responses for security issues.

Q: Why should DAST scans be authenticated?
A: Most functionality is behind login; unauthenticated scans see only a small part of the app.

Q: What is a sensible CI gating rule for security findings?
A: Block new high or critical findings in pull requests and track existing ones separately.

Q: What do manual penetration tests find that tools miss?
A: Chained vulnerabilities, authorization and business-logic flaws, and creative abuse paths.

@@ 3 | TOPIC | Writing Security Tests | Turning threats into automated tests for authorization, validation, headers and abuse cases | SHOULD
# Writing Security Tests

## 1. In Simple Words
**Analogy: fire drills.** A fire plan on paper is a promise; a fire drill proves people actually get out. Security tests are drills for your threat model: each threat you mitigated becomes a test that tries the attack in a safe, controlled way and checks the defense holds. Run the drill on every change, and the fix cannot quietly disappear.

| Fire drill | Security test |
|---|---|
| Fire plan | Threat model entry and mitigation |
| Drill scenario | Abuse-case test |
| "Everyone out in 3 minutes" | Assertion (404, 400, 429, header present) |
| Regular drills | Running in CI on every PR |

## 2. How It Works
**Sources of test cases**
- Threat model rows (each mitigation gets at least one test).
- Fixed vulnerabilities (regression tests for every bug and pen test finding).
- Checklists: OWASP ASVS requirements make good test titles.

**Test types**

| Type | Example for BankLite | Tooling |
|---|---|---|
| Authorization matrix | Every endpoint × role × "own vs other's object" | MockMvc + `spring-security-test`; supertest |
| Input validation | Negative amounts, unknown fields, oversized bodies, wrong types | Parameterized tests |
| Business rules | Daily limit, idempotent retries, self-approval blocked | Service tests with a real DB (Testcontainers) |
| Concurrency | Two parallel debits cannot overdraw | Integration test with threads |
| Configuration | Headers, cookie flags, error format, Actuator exposure | Web layer tests |
| Authentication | Expired, wrong audience and `alg: none` tokens rejected | JWT test helpers |

**Good practice**
- Name tests after the threat: `customerCannotReadOtherCustomersStatement`.
- Test both the deny path and the allow path, so a "deny everything" bug does not pass.
- Use realistic data shapes but never real customer data.
- Keep security tests in the normal suite; a separate suite that nobody runs does not protect you.

## 3. Worked Example
**Concurrency test** for the atomic transfer from *A06 Insecure Design* (JUnit 5, Spring Boot test with a real PostgreSQL via Testcontainers):

```java
@SpringBootTest
@Testcontainers
class TransferConcurrencyTest {
    @Container @ServiceConnection
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16");

    @Autowired TransferService transfers;
    @Autowired TestAccounts accounts;      // test helper that inserts accounts

    @Test
    void parallelDebitsCannotOverdraw() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID from = accounts.create(owner, new BigDecimal("100.00"));
        UUID to = accounts.create(UUID.randomUUID(), BigDecimal.ZERO);

        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                String key = "k-" + i;
                results.add(pool.submit(() -> {
                    try {
                        transfers.transfer(owner, new TransferRequest(from, to,
                                new BigDecimal("30.00"), "EUR", "test", key));
                        return true;
                    } catch (InsufficientFundsOrNotOwnerException e) {
                        return false;
                    }
                }));
            }
            long succeeded = 0;
            for (Future<Boolean> f : results) if (f.get()) succeeded++;
            assertThat(succeeded).isEqualTo(3);                        // 3 x 30 <= 100 < 4 x 30
        }
        assertThat(accounts.balance(from)).isEqualByComparingTo("10.00");
    }
}
```

With the old check-then-debit code, this test fails intermittently with more than 3 successes; with the atomic `UPDATE ... WHERE balance >= ?` it always passes. (`ExecutorService` is `AutoCloseable` since Java 19; `@ServiceConnection` needs Spring Boot 3.1+.)

**Express authorization test** with supertest (Jest/Vitest style):

```js
import request from 'supertest';
import app from '../app.js';
import { loginAs } from './helpers.js';     // returns an agent with a session cookie and CSRF token

test('customer cannot read another customer\'s account', async () => {
  const alice = await loginAs('alice');
  const res = await alice.get('/api/accounts/acc-bob-1');
  expect(res.status).toBe(404);
});

test('unknown properties are rejected on profile update', async () => {
  const alice = await loginAs('alice');
  const res = await alice.put('/api/me').set('X-CSRF-Token', alice.csrf).send({ phone: '+441234567890', role: 'ADMIN' });
  expect(res.status).toBe(400);
});
```

## 4. Pitfalls
- **Testing only that admins can do things.** Most bugs are about who *cannot*. Write deny tests first.
- **Mocking away the security layer.** Tests that bypass filters prove nothing about configuration. Include the real security config in web tests.
- **Flaky concurrency tests ignored.** A flaky failure may be a real race. Investigate before retrying.
- **No regression test after a fix.** The bug returns in the next refactor. Every security fix ships with a test.
- **Real customer data in test fixtures.** Use synthetic data.

## 5. Try It
1. Turn threat T-NEG ("negative amount reverses a transfer") into a test name and assertion.
2. Write the test list for a new endpoint `DELETE /api/payees/{id}`.

<details><summary>Answer</summary>

1. `transferWithNegativeAmountIsRejected`: POST with `amount: "-500.00"` returns 400, and both balances are unchanged.
2. Anonymous → 401; owner deletes own payee → 204 and payee gone; other customer → 404 and payee still present; missing CSRF token (cookie session) → 403; non-UUID ID → 400; deletion is logged as a security event.

</details>

## 6. Recall
Q: Where do good security test cases come from?
A: Threat model mitigations, fixed vulnerabilities and pen test findings, and standards like ASVS.

Q: Why test both deny and allow paths?
A: So that a misconfiguration that denies everything, or allows everything, is caught.

Q: How do you test a race condition in a transfer service?
A: Run many parallel transfers against a real database and assert that the final balance and success count are correct.

Q: What should accompany every security bug fix?
A: A regression test that reproduces the attack and asserts the defense.
