@@ 1 | MODULE | Phase 6 — Authorization | RBAC, ABAC, object-level access, IDOR and enforcing decisions in Spring and Express | MUST
# Phase 6: Authorization

Authentication tells you *who* the caller is; authorization decides *what they may do*. Broken access control is A01 in the OWASP Top 10 and BOLA is API1 in the API Security Top 10, so this is where most real breaches of business applications happen.

The phase moves from models to code. First, role-based access control (RBAC) and its limits. Second, attribute-based and relationship-based models (ABAC, ReBAC) and policy engines, for rules like "a customer may view an account they own or are a joint holder of, during business hours". Third, object-level authorization and IDOR, including database row-level security. Fourth, how to enforce all of this consistently in Spring Security and Express, and how to test it.

For BankLite you will end the phase with three roles (`CUSTOMER`, `SUPPORT`, `SUPPORT_ADMIN`), an ownership rule for every account-scoped endpoint, joint accounts, and tests that prove customer A can never see customer B's data.

@@ 2 | MODULE | Models and enforcement | From roles to policies, from policies to code | MUST
# Models and enforcement

The first two topics are about *modeling*: picking the right way to express who may do what. The last two are about *enforcement*: making sure every request actually goes through the decision, in one consistent place, with tests. A good model enforced in only 39 of 40 endpoints is still a breach. Keep the architecture view in mind: where does the policy decision point live, where are the enforcement points, and what data do they need?

@@ 3 | TOPIC | Authorization Models and RBAC | Permissions, roles, role hierarchies and where RBAC breaks down | MUST
# Authorization Models and RBAC

## 1. In Simple Words
**Analogy: job titles and building badges.** In an office, badges are not programmed person by person. Each job title (cashier, branch manager, cleaner) gets a set of doors, and each person gets a title. When someone is promoted, you change their title, not 40 door entries. That is role-based access control: permissions attach to roles, and users get roles.

| Office | RBAC |
|---|---|
| Doors and actions | Permissions (`account:read`, `transfer:create`) |
| Job title | Role (`CUSTOMER`, `SUPPORT`) |
| Giving someone a title | Role assignment |
| Manager badge opens everything a cashier's does | Role hierarchy |
| Cashier cannot also approve their own refunds | Separation of duties |

RBAC answers "what kind of user may do this action?". It does not answer "on *which* objects?" on its own.

## 2. How It Works
**Core elements**: users, roles, permissions, and the assignments between them. Check **permissions** in code, not role names, so you can reshape roles without touching code.

```text
CUSTOMER       -> account:read:own, transfer:create:own, payee:manage:own
SUPPORT        -> customer:read, account:read:any, note:create
SUPPORT_ADMIN  -> SUPPORT + customer:unlock, limit:override
AUDITOR        -> audit:read   (read-only, no customer changes)
```

**Design rules**
- **Least privilege**: start with nothing, add what each job needs.
- **Separation of duties**: conflicting permissions (create payment / approve payment) never in one role, and the system blocks one person doing both steps on the same item.
- **Role hierarchy** sparingly: it reduces duplication, but makes "who can do X?" harder to answer.
- **Time-bound elevation**: support staff request `SUPPORT_ADMIN` for an hour with a ticket reference, instead of holding it permanently.
- **Review** role assignments periodically (access recertification).

**Where RBAC breaks down**
- **Ownership and relationships**: "customer may read *their* account" is not a role.
- **Context**: time, location, amount, device trust.
- **Role explosion**: creating `SUPPORT_EU_READONLY_WEEKEND` roles to encode attributes. That is the sign you need ABAC or ReBAC (next topic).

In practice, RBAC handles the coarse "function-level" check and ownership/attribute rules handle the "object-level" check. You need both.

## 3. Worked Example
BankLite's roles in Spring Security, with permissions as authorities and a role hierarchy:

```java
@Bean
static RoleHierarchy roleHierarchy() {
    return RoleHierarchyImpl.fromHierarchy("""
        ROLE_SUPPORT_ADMIN > ROLE_SUPPORT
        """);
}

@Bean
SecurityFilterChain api(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(a -> a
            .requestMatchers(HttpMethod.POST, "/api/admin/customers/*/unlock").hasRole("SUPPORT_ADMIN")
            .requestMatchers("/api/admin/**").hasRole("SUPPORT")
            .requestMatchers("/api/audit/**").hasRole("AUDITOR")
            .requestMatchers("/api/**").hasRole("CUSTOMER")
            .anyRequest().denyAll())
        .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()));
    return http.build();
}
```

Matchers are evaluated in order: the most specific rule must come first, and the last rule denies anything not matched (`denyAll`). `RoleHierarchyImpl.fromHierarchy` exists in Spring Security 6.3+ (verify current version); older versions use `setHierarchy`. In Spring Security 6.x, a `RoleHierarchy` bean is picked up by `authorizeHttpRequests` and method security.

For roles to appear as `ROLE_*` authorities from a JWT, map the token's `roles` claim with a `JwtAuthenticationConverter` (`setAuthoritiesClaimName("roles")`, `setAuthorityPrefix("ROLE_")`).

**Separation of duties** in a service method for large transfers that need approval:

```java
public void approve(UUID transferId, UUID approverId) {
    PendingTransfer t = pending.findById(transferId).orElseThrow();
    if (t.createdBy().equals(approverId)) {
        throw new AccessDeniedException("Creator cannot approve own transfer");
    }
    t.approve(approverId);
}
```

The role check says *who may approve at all*; the business rule says *not your own*.

## 4. Pitfalls
- **Checking role names everywhere in code.** Renaming a role becomes a risky refactor. Check permissions or central rules.
- **RBAC alone for object access.** A `CUSTOMER` role does not limit *which* account. Add ownership checks.
- **Role explosion.** Dozens of near-duplicate roles mean attributes are hiding in role names. Move to attributes or relationships.
- **Permanent admin rights.** Use time-bound, ticketed elevation and log it.
- **Wrong matcher order.** A broad rule before a specific one shadows it. Order from most to least specific and end with deny.

## 5. Try It
1. BankLite support staff need to view customer profiles but must not see full national IDs except when verifying identity on a call. How would you model this?
2. Why end the matcher list with `denyAll()` rather than `authenticated()`?

<details><summary>Answer</summary>

1. `SUPPORT` gets `customer:read` with masked national IDs. A separate permission `customer:read:nationalid` is granted only for a short time through an audited "verify identity" action linked to an active call or ticket.
2. `denyAll()` blocks any path you forgot to classify, even for logged-in users (deny by default). `authenticated()` would let any customer reach unclassified admin-like paths.

</details>

## 6. Recall
Q: In RBAC, what are permissions attached to?
A: Roles, which are then assigned to users.

Q: What can RBAC not express on its own?
A: Object-level rules like ownership, relationships and contextual conditions.

Q: What is separation of duties?
A: Ensuring conflicting actions, such as creating and approving the same payment, cannot be done by one person.

Q: What is a sign that RBAC is being stretched too far?
A: Role explosion: many near-duplicate roles that encode attributes like region or time.

@@ 3 | TOPIC | ABAC, ReBAC and Policy Engines | Attribute and relationship rules, policy decision and enforcement points, OPA and Cedar style engines | SHOULD
# ABAC, ReBAC and Policy Engines

## 1. In Simple Words
**Analogy: a nightclub bouncer with a rulebook versus a guest list.** A plain guest list is RBAC. A rulebook says "over 18 *and* wristband for tonight *and* not after 2am *unless* VIP" (attributes: ABAC). A third style says "you may enter if you are on the list *or* you are the plus-one of someone on the list" (relationships: ReBAC). As rules grow, clubs write them down in one book that every bouncer uses, instead of each bouncer remembering their own version (a policy engine).

| Nightclub | Authorization |
|---|---|
| Age, wristband colour, time | Attributes of user, resource, environment |
| Plus-one of a member | Relationship (joint holder, delegate) |
| Shared rulebook | Policy |
| Bouncer at the door | Policy enforcement point (PEP) |
| The person who decides by reading the rulebook | Policy decision point (PDP) |

## 2. How It Works
**ABAC (attribute-based access control)**: decisions use attributes of the **subject** (role, department, MFA level), the **resource** (owner, status, amount, classification), the **action** (read, approve), and the **environment** (time, IP risk, device).

> Allow `transfer:approve` if subject.role = SUPPORT_ADMIN and resource.amount <= subject.approvalLimit and resource.createdBy != subject.id and subject.mfa = true.

**ReBAC (relationship-based access control)**: decisions follow a graph of relationships: user *is owner of* account, user *is joint holder of* account, user *is delegate of* business customer. Google's Zanzibar paper popularized this; OpenFGA and SpiceDB are open-source implementations (verify current version).

**Architecture terms** (from XACML, now used generally)

| Component | Role | BankLite example |
|---|---|---|
| PEP (enforcement point) | Intercepts the request, asks for a decision, enforces it | Spring filter, `@PreAuthorize`, Express middleware |
| PDP (decision point) | Evaluates policy and returns allow/deny | In-process policy class, OPA sidecar, Cedar library |
| PIP (information point) | Supplies attributes | Account repository, user directory |
| PAP (administration point) | Where policies are written and managed | Git repo with policy files and reviews |

**Policy engines**
- **Open Policy Agent (OPA)** with the Rego language, often run as a sidecar or library.
- **Cedar** (from AWS), a policy language designed to be analyzable.
- **In-code policies**: a single Java/TypeScript policy module is often enough for one service. Do not add an engine you do not need.

**Benefits of central policies**: one place to read and review rules, testable with unit tests, consistent across services, decisions can be logged.

**Costs**: latency of remote PDP calls, attribute fetching, and an extra system to operate. A common pattern is the PDP as a library or sidecar with cached attributes.

## 3. Worked Example
An in-code ABAC/ReBAC policy for BankLite accounts (Java), used by every endpoint that touches an account:

```java
@Component("accountPolicy")
public class AccountPolicy {
    private final AccountRelations relations;     // PIP: owner and joint-holder lookups

    public AccountPolicy(AccountRelations relations) { this.relations = relations; }

    public boolean canView(Authentication auth, UUID accountId) {
        UUID userId = userId(auth);
        return relations.isOwnerOrJointHolder(userId, accountId)       // ReBAC
            || hasAuthority(auth, "account:read:any");                // support staff
    }

    public boolean canTransferFrom(Authentication auth, UUID accountId, BigDecimal amount) {
        UUID userId = userId(auth);
        if (!relations.isOwnerOrJointHolder(userId, accountId)) return false;
        boolean large = amount.compareTo(new BigDecimal("5000.00")) > 0;
        return !large || hasAuthority(auth, "amr:mfa");               // ABAC: step-up for large amounts
    }

    private static UUID userId(Authentication auth) {
        return UUID.fromString(auth.getName());
    }

    private static boolean hasAuthority(Authentication auth, String a) {
        return auth.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals(a));
    }
}
```

The same rule written for OPA in Rego would look like this (shown for comparison; test with OPA's own tooling):

```text
package banklite.accounts

default allow_view := false

allow_view if {
    input.account.owner_id == input.user.id
}

allow_view if {
    input.user.id in input.account.joint_holder_ids
}

allow_view if {
    "account:read:any" in input.user.permissions
}
```

Either way, the controller or service only *asks* the policy; it does not contain the rule.

## 4. Pitfalls
- **Adopting a policy engine for one simple rule.** Operational cost outweighs benefit. Start with one in-code policy module; move to an engine when many services share rules.
- **Fetching attributes from the request.** "amount" or "owner" must come from your database, not from the client.
- **Remote PDP with fail open.** If the PDP is unreachable, deny (A10).
- **Policies without tests.** Policies are code. Unit-test allow and deny cases, especially edge cases.
- **Unlogged decisions.** For sensitive actions, log the decision and the inputs used (without secrets) for audit.

## 5. Try It
1. Write the rule "support staff may view a customer's transactions only if there is an open ticket for that customer assigned to them" as an ABAC sentence.
2. In the BankLite policy above, which part is ReBAC and which is ABAC?

<details><summary>Answer</summary>

1. Allow `transaction:read` if subject has role SUPPORT and there exists a ticket where ticket.customerId = resource.customerId and ticket.status = OPEN and ticket.assignee = subject.id.
2. `isOwnerOrJointHolder` is relationship-based (ReBAC); the amount threshold plus MFA requirement is attribute-based (ABAC).

</details>

## 6. Recall
Q: What four attribute groups does ABAC use?
A: Subject, resource, action and environment attributes.

Q: What is ReBAC?
A: Relationship-based access control: decisions follow relationships like owner, joint holder or delegate.

Q: What is the difference between a PEP and a PDP?
A: The PEP intercepts the request and enforces the decision; the PDP evaluates the policy and returns the decision.

Q: Where must resource attributes like owner come from?
A: From trusted server-side data, never from the request.

@@ 3 | TOPIC | IDOR and Object-Level Authorization | Scoped queries, multi-tenancy, indirect references and PostgreSQL row-level security | MUST
# IDOR and Object-Level Authorization

## 1. In Simple Words
**Analogy: numbered lockers at a gym.** Your locker is number 214. If the gym gives you a key that opens any locker as long as you know the number, everyone's belongings are one guess away. An insecure direct object reference (IDOR) is exactly that: the app uses an ID from the request to fetch an object and never asks "is this *your* locker?".

| Gym | Application |
|---|---|
| Locker number | Object ID in URL or body |
| Master key that opens any number | Lookup by ID without ownership |
| Key cut for locker 214 only | Query scoped to the current user |
| Lockers in a separate room per club | Tenant isolation |
| The building only lets you into your own room | Database row-level security |

The API world calls this BOLA (Broken Object Level Authorization), API1 in the OWASP API Security Top 10.

## 2. How It Works
**Where IDs hide**: path (`/accounts/{id}`), query (`?statementId=`), body (`"fromAccountId"`), headers, GraphQL arguments, file names (`/files/2026-11-statement-8812.pdf`), and nested objects (`/accounts/{a}/transactions/{t}`: is `t` actually in `a`?).

**Enforcement patterns**, from best to weakest:

| Pattern | Description |
|---|---|
| Scoped queries | Every query includes the owner/tenant: `WHERE id = ? AND owner_id = ?` |
| Load then check policy | Load the object, then call a central policy (`canView(user, account)`) before returning |
| Row-level security in the database | The DB itself filters rows by a session variable (defense in depth) |
| Indirect references | Map per-user handles (`account 1, 2, 3` in this session) to real IDs |
| Unguessable IDs | UUIDs reduce enumeration; never sufficient alone |

**Nested resources**: check the whole chain. `/accounts/A/transactions/T` must verify the user may access A *and* T belongs to A.

**Multi-tenancy**: for business customers with many users, every query carries the tenant ID from the authenticated context. A forgotten tenant filter is a cross-customer breach. Frameworks help: Hibernate filters or `@TenantId` (Hibernate 6), or database RLS.

**PostgreSQL row-level security (RLS)** enforces the rule even if a developer forgets the `WHERE` clause. The app sets the current user per transaction; policies filter rows.

## 3. Worked Example
**Vulnerable**: nested statement download in Express.

```js
app.get('/api/accounts/:accountId/statements/:statementId', requireAuth, async (req, res) => {
  const { rows } = await pool.query('SELECT * FROM statements WHERE id = $1', [req.params.statementId]);
  res.json(rows[0]);   // accountId ignored; any statement ID works
});
```

**Fixed**: the query joins through the account to the owner (or joint holders), so all three IDs must line up.

```js
app.get('/api/accounts/:accountId/statements/:statementId', requireAuth, async (req, res) => {
  const { rows } = await pool.query(
    `SELECT s.id, s.period, s.file_key
       FROM statements s
       JOIN account_holders h ON h.account_id = s.account_id
      WHERE s.id = $1 AND s.account_id = $2 AND h.user_id = $3`,
    [req.params.statementId, req.params.accountId, req.user.id]
  );
  if (rows.length === 0) return res.sendStatus(404);
  res.json(rows[0]);
});
```

**Defense in depth with PostgreSQL RLS**:

```sql
ALTER TABLE bank.statements ENABLE ROW LEVEL SECURITY;

CREATE POLICY statements_by_holder ON bank.statements
  USING (EXISTS (
    SELECT 1 FROM bank.account_holders h
     WHERE h.account_id = statements.account_id
       AND h.user_id = current_setting('banklite.user_id')::uuid));
```

The app sets the variable inside each transaction, using a parameter rather than string building:

```sql
SELECT set_config('banklite.user_id', $1, true);   -- true = local to the current transaction
```

Notes: RLS does not apply to the table owner or superusers by default, so the app must connect as a separate, non-owner role (as in the least-privilege topic); `FORCE ROW LEVEL SECURITY` makes it apply to the owner too. With connection pools, always use the transaction-local form so one request's user ID never leaks into the next request on the same connection.

## 4. Pitfalls
- **Checking the parent but not the child.** Verifying access to account A, then loading transaction T by ID alone, lets users read any transaction. Constrain T by A.
- **Ownership checks only on GET.** PUT, PATCH and DELETE need the same checks; test all verbs.
- **Trusting IDs from earlier responses.** "The client got this ID from us, so it's fine" ignores that clients can send any ID.
- **Session-level RLS variables with pooling.** A non-local `set_config` can leak to another request. Use transaction-local settings.
- **Hiding behind UUIDs.** IDs leak in logs, emails and support tickets. Always authorize.

## 5. Try It
1. Write a Spring Data JPA method for "find transaction by ID within account, for a holder of that account".
2. Why does RLS not replace application-level checks?

<details><summary>Answer</summary>

1. With a JPQL query: `@Query("SELECT t FROM Txn t JOIN AccountHolder h ON h.accountId = t.accountId WHERE t.id = :txnId AND t.accountId = :accountId AND h.userId = :userId") Optional<Txn> findForHolder(@Param("txnId") UUID txnId, @Param("accountId") UUID accountId, @Param("userId") UUID userId);` (an entity join with `ON`, supported since JPA 2.1/Hibernate 5.1).
2. RLS covers row visibility, not actions like "may approve" or "amount within limit", and it depends on the app setting the right user variable. It is a safety net; the application policy is still the primary check.

</details>

## 6. Recall
Q: What is IDOR (BOLA)?
A: Accessing another user's object by changing its identifier, because the server does not check that the caller may access that object.

Q: What is the most robust code pattern against IDOR?
A: Scoping every query by the authenticated owner or tenant, for example WHERE id = ? AND owner_id = ?.

Q: What must you check for nested resources like /accounts/A/transactions/T?
A: That the user may access A and that T belongs to A.

Q: Why use transaction-local settings with PostgreSQL RLS and connection pools?
A: So the user ID set for one request cannot leak to another request reusing the same connection.

@@ 3 | TOPIC | Enforcing Authorization in Spring and Express | Method security, central policies, deny by default and authorization tests | MUST
# Enforcing Authorization in Spring and Express

## 1. In Simple Words
**Analogy: airport security checkpoints.** Airports do not ask each gate agent to invent their own security check. Every passenger passes the same central checkpoint (coarse check), and each gate checks the boarding pass for *that* flight (fine check). If any gate let people board without a pass, the whole system fails. Enforcement in code is the same: one consistent mechanism at every entrance, plus a specific check per resource, and tests that walk through every gate.

| Airport | Code |
|---|---|
| Central checkpoint | URL-level rules in the security filter chain |
| Boarding pass for this flight | Method-level / object-level check |
| Official rulebook | Central policy component |
| Inspectors testing gates | Authorization tests |

## 2. How It Works
**Layers of enforcement**

| Layer | Spring | Express |
|---|---|---|
| Authentication for everything | `anyRequest().authenticated()` / `denyAll()` | Global `requireAuth` middleware before routers, with an explicit public allow list |
| Function-level (roles) | `requestMatchers(...).hasRole(...)` | `requireRole('SUPPORT')` middleware per router |
| Object-level | `@PreAuthorize("@accountPolicy.canView(authentication, #id)")` or service checks | Policy function called in the handler or a param middleware |
| Data-level | Scoped repository queries, RLS | Scoped SQL, RLS |
| Property-level | Response DTOs; separate DTOs per role | Explicit response mapping |

**Principles**
- **Deny by default** at the router level, so new endpoints are protected automatically.
- **Single policy component** per resource type, called from everywhere.
- **Service layer, not only controllers**: other entry points (message consumers, scheduled jobs, GraphQL resolvers) call services too.
- **Fail closed** on errors in policy evaluation.
- **Test the matrix**: for each endpoint and role, assert the expected status, including other users' objects.

## 3. Worked Example
**Spring method security** using the `AccountPolicy` bean from the previous topic:

```java
@Configuration
@EnableMethodSecurity            // enables @PreAuthorize/@PostAuthorize (Spring Security 6)
class MethodSecurityConfig {}

@Service
class StatementService {
    @PreAuthorize("@accountPolicy.canView(authentication, #accountId)")
    public List<StatementDto> list(UUID accountId) {
        return statements.findByAccountId(accountId).stream().map(StatementDto::from).toList();
    }
}
```

`#accountId` refers to the method parameter (compile with `-parameters`, which Spring Boot's Maven/Gradle setup does by default). Because the annotation is on the service, a Kafka consumer or batch job calling `list` is also checked (as long as it calls through the Spring proxy, not via `this`).

**Authorization test** with Spring's test support (`spring-security-test`):

```java
@WebMvcTest(StatementController.class)
@Import({MethodSecurityConfig.class, SecurityConfig.class, AccountPolicy.class, StatementService.class})
class StatementAuthzTest {
    @Autowired MockMvc mvc;
    @MockitoBean AccountRelations relations;      // Spring Boot 3.4+; use @MockBean on older versions
    @MockitoBean StatementRepository statements;

    static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    static final UUID BOBS_ACCOUNT = UUID.fromString("00000000-0000-0000-0000-0000000000b1");

    @Test
    void customerCannotListAnotherCustomersStatements() throws Exception {
        when(relations.isOwnerOrJointHolder(ALICE, BOBS_ACCOUNT)).thenReturn(false);
        mvc.perform(get("/api/accounts/{id}/statements", BOBS_ACCOUNT)
                .with(jwt().jwt(j -> j.subject(ALICE.toString()))
                           .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
           .andExpect(status().isForbidden());
    }
}
```

`AccessDeniedException` from `@PreAuthorize` becomes 403 by default. If you prefer 404 for objects the user may not know about, translate it in a `@RestControllerAdvice` for those endpoints.

**Express**: deny by default with a public allow list, then routers with role and policy middleware.

```js
const PUBLIC = new Set(['/health', '/api/public/rates', '/login']);
app.use((req, res, next) => (PUBLIC.has(req.path) ? next() : requireAuth(req, res, next)));

const requireRole = role => (req, res, next) =>
  req.user?.roles?.includes(role) ? next() : res.sendStatus(403);

app.use('/api/admin', requireRole('SUPPORT'), adminRouter);

accountsRouter.param('accountId', async (req, res, next, accountId) => {
  try {
    if (!(await accountPolicy.canView(req.user, accountId))) return res.sendStatus(404);
    next();
  } catch (err) {
    next(err);                                   // error handler returns 500, never allows
  }
});
```

`router.param` runs for every route on that router that has `:accountId`, so new routes inherit the check.

## 4. Pitfalls
- **Annotations on controllers only.** Non-HTTP entry points bypass them. Put checks in services or the policy layer.
- **Self-invocation in Spring.** Calling a `@PreAuthorize` method via `this.method()` skips the proxy and the check. Call through another bean.
- **Allow by default in Express.** Mounting a new router before the auth middleware leaves it open. Apply auth globally first and keep a short public list.
- **Testing only the happy path.** Most authorization bugs show up only when another user's ID is used. Add negative tests for every endpoint.
- **Swallowing policy errors.** A `catch` that calls `next()` without an error allows the request. Pass errors to the error handler.

## 5. Try It
1. Write the `@PreAuthorize` expression for `transfer(UUID fromAccountId, BigDecimal amount)` using `accountPolicy.canTransferFrom`.
2. Design a minimal authorization test matrix for `GET /api/accounts/{id}`.

<details><summary>Answer</summary>

1. `@PreAuthorize("@accountPolicy.canTransferFrom(authentication, #fromAccountId, #amount)")`.
2. Anonymous → 401; owner → 200; joint holder → 200; another customer → 404 (or 403); `SUPPORT` → 200 with masked fields; `AUDITOR` → 403; nonexistent ID → 404 (same as another customer's).

</details>

## 6. Recall
Q: Why put @PreAuthorize on service methods rather than only controllers?
A: So every entry point, including consumers and scheduled jobs, passes through the same check.

Q: What does self-invocation do to Spring method security?
A: It bypasses the proxy, so the security annotation is not applied.

Q: How do you make new Express routes protected by default?
A: Apply authentication globally before routers and keep an explicit, short list of public paths.

Q: What should an authorization test suite include for every object endpoint?
A: Negative tests where a user requests another user's object, for each HTTP method.
