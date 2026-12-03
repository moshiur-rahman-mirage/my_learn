@@ 1 | MODULE | Phase 9 — Secure Framework Configuration | Spring Security architecture and hardening, service-to-service security, Express hardening and Node.js pitfalls | MUST
# Phase 9: Secure Framework Configuration

Frameworks give you strong security building blocks, but only if you understand how they are wired and which defaults to keep, change or add. This phase turns the ideas from Phases 2 to 8 into concrete configuration for BankLite's two stacks.

For **Spring Boot** (`banklite-api`): how Spring Security's filter chain works, so that you can read and reason about any configuration; a hardening baseline for a Spring Boot service; and securing service-to-service calls with client credentials and mutual TLS.

For **Node.js/Express** (`banklite-web`): a hardening baseline for Express, and the Node-specific bug classes (prototype pollution, ReDoS, unsafe `eval`, event-loop blocking) that Java developers often do not expect.

Versions matter here: examples target Spring Boot 3.x with Spring Security 6.x and Express 5 on a current LTS Node.js (verify current version; Spring Boot 4 / Spring Security 7 change some APIs, so check the migration notes for your version).

@@ 2 | MODULE | Spring Boot and Spring Security | How the filter chain works and a hardening baseline for banklite-api | MUST
# Spring Boot and Spring Security

Spring Security is powerful and often treated as magic: copy a config, hope it works. These three topics remove the magic. First the architecture: servlet filters, `FilterChainProxy`, multiple `SecurityFilterChain`s and the order of the built-in filters. Then a complete hardening baseline for `banklite-api`, collecting settings from earlier phases in one place. Finally, how `banklite-api` authenticates to other services and how they authenticate to it, with OAuth 2.0 client credentials and mTLS.

@@ 3 | TOPIC | Spring Security Architecture | Servlet filters, FilterChainProxy, multiple SecurityFilterChains and the security context | MUST
# Spring Security Architecture

## 1. In Simple Words
**Analogy: airport security lanes.** Passengers enter one building (the servlet container). A dispatcher at the entrance (FilterChainProxy) sends each person to the right lane: crew lane, passenger lane, cargo entrance (security filter chains matched by URL). Each lane has stations in a fixed order: passport check, bag scan, body scan (filters). Once cleared, you get a boarding pass that later checkpoints read (the security context).

| Airport | Spring Security |
|---|---|
| Building entrance | Servlet container's filter chain |
| Dispatcher | `DelegatingFilterProxy` → `FilterChainProxy` |
| Different lanes | Several `SecurityFilterChain` beans, each with a `securityMatcher` |
| Stations in each lane | Ordered security filters (CORS, CSRF, authentication, authorization) |
| Boarding pass | `Authentication` in the `SecurityContextHolder` |
| Gate check | `AuthorizationFilter` and method security |

## 2. How It Works
**The path of a request**
1. The servlet container calls its filters. One of them is `DelegatingFilterProxy`, a bridge into the Spring context.
2. It delegates to `FilterChainProxy` (bean name `springSecurityFilterChain`).
3. `FilterChainProxy` picks the **first** `SecurityFilterChain` whose matcher matches the request. Only that chain runs.
4. The chain's filters run in a defined order. Simplified:

| Order | Filter | Job |
|---|---|---|
| Early | `SecurityContextHolderFilter` | Loads the security context (e.g. from the session) |
| | `HeaderWriterFilter` | Adds security headers |
| | `CorsFilter` | Handles CORS and preflights |
| | `CsrfFilter` | Checks CSRF tokens on unsafe methods |
| | `LogoutFilter` | Handles logout URL |
| | Authentication filters (`UsernamePasswordAuthenticationFilter`, `BearerTokenAuthenticationFilter`, `OAuth2LoginAuthenticationFilter`) | Turn credentials into an `Authentication` |
| | `ExceptionTranslationFilter` | Turns `AuthenticationException` into 401/login redirect and `AccessDeniedException` into 403 |
| Last | `AuthorizationFilter` | Applies `authorizeHttpRequests` rules |

5. Authentication filters delegate to an `AuthenticationManager` (usually `ProviderManager`), which asks `AuthenticationProvider`s (`DaoAuthenticationProvider` for passwords, `JwtAuthenticationProvider` for JWTs).
6. On success, the `Authentication` (principal + authorities) is stored in the `SecurityContextHolder` (thread-local by default) for the rest of the request; controllers read it via `@AuthenticationPrincipal`.
7. After the filter chain, method security (`@PreAuthorize`) can check again inside services.

**Multiple chains**: use one chain per "kind" of traffic with different authentication styles, ordered with `@Order` and restricted with `securityMatcher`. Without a `securityMatcher`, a chain matches everything, so it must be last.

**Debugging**: `logging.level.org.springframework.security=TRACE` prints which chain and filters ran (development only). `@EnableWebSecurity(debug = true)` also prints the chain (never in production; it logs sensitive request details).

## 3. Worked Example
BankLite has three kinds of traffic in one Spring Boot app: stateless API calls with JWTs, the support console with OIDC login and sessions, and Actuator on the management port.

```java
@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean @Order(1)
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.GET, "/api/public/rates").permitAll()
                .anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(c -> c.disable());          // safe here: no cookies, bearer tokens only
        return http.build();
    }

    @Bean @Order(2)
    SecurityFilterChain console(HttpSecurity http) throws Exception {
        http.securityMatcher("/admin/**", "/login/**", "/oauth2/**", "/logout")
            .authorizeHttpRequests(a -> a.anyRequest().hasRole("SUPPORT"))
            .oauth2Login(Customizer.withDefaults())
            .logout(Customizer.withDefaults());   // CSRF stays enabled: cookie sessions
        return http.build();
    }

    @Bean @Order(3)
    SecurityFilterChain denyRest(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(a -> a.anyRequest().denyAll());   // catch-all: deny
        return http.build();
    }
}
```

Trace `POST /api/transfers` with a bearer token: chain 1 matches → `BearerTokenAuthenticationFilter` validates the JWT → `AuthorizationFilter` checks `authenticated()` → controller. Trace `GET /admin/customers` without a session: chain 2 → no authentication → `ExceptionTranslationFilter` redirects to OIDC login. Trace `GET /random`: chain 3 → 403.

Note the CSRF decision: disabled only in the chain where browsers never send credentials automatically. Disabling it in chain 2 would reopen CSRF for the console.

## 4. Pitfalls
- **Two chains without matchers, or wrong order.** The first matching chain wins; a catch-all chain at `@Order(1)` swallows everything. Put specific chains first.
- **Disabling CSRF globally because the API is stateless.** If any chain uses cookies, it needs CSRF. Decide per chain.
- **Using `web.ignoring()` for static or "public" paths.** Ignored paths skip all security filters, including headers. Use `permitAll()` instead.
- **Debug mode in production.** `debug = true` and TRACE logging leak request data. Use them locally only.
- **Assuming the context propagates to new threads.** `SecurityContextHolder` is thread-local. Use `DelegatingSecurityContextExecutor` or similar for async work.

## 5. Try It
1. A request to `/api/public/rates` returns 401 even though `permitAll()` is set. What would you check first?
2. Why is `permitAll()` preferable to `web.ignoring()` for `/api/public/rates`?

<details><summary>Answer</summary>

1. Which chain matched (TRACE logs), whether an earlier chain without a matcher caught it, and whether an invalid `Authorization` header is being sent: the bearer filter rejects bad tokens with 401 even on permitted paths.
2. With `permitAll()` the request still passes through the filter chain, so security headers, CORS handling and the firewall still apply. `ignoring()` skips them entirely.

</details>

## 6. Recall
Q: What does FilterChainProxy do?
A: It selects the first SecurityFilterChain whose matcher matches the request and runs that chain's filters.

Q: Which filter turns AccessDeniedException into a 403 response?
A: ExceptionTranslationFilter.

Q: Where is the authenticated user stored during a request?
A: In the SecurityContextHolder, thread-local by default.

Q: Why must a chain without a securityMatcher come last?
A: It matches every request, so any chain after it would never be used.

@@ 3 | TOPIC | Hardening a Spring Boot Application | A consolidated baseline for banklite-api covering config, errors, Actuator, headers, sessions and runtime | MUST
# Hardening a Spring Boot Application

## 1. In Simple Words
**Analogy: preparing a new house before moving in.** You change the locks, set the alarm code, close the windows nobody uses, put valuables in a safe and test the smoke detectors. None of it is hard; the risk is forgetting one item. A hardening baseline is the moving-in checklist for a Spring Boot service, written down once and applied to every service.

| House | Spring Boot |
|---|---|
| New locks | Authentication on every route, deny by default |
| Alarm code changed | No default credentials, secrets from a vault |
| Unused windows closed | Actuator minimized, unused endpoints removed |
| Valuables in a safe | Secrets and keys in a secret manager/KMS |
| Smoke detectors | Security logging and alerts |
| Not leaving notes on the door | No stack traces or versions in errors |

## 2. How It Works
**Baseline checklist for `banklite-api`**

| Area | Setting |
|---|---|
| Authorization | Deny by default; most-specific matchers first; `@EnableMethodSecurity` with policies on services |
| Authentication | Resource server with issuer, audience and pinned algorithms; short token lifetimes |
| CSRF | On for cookie-based chains; off only for bearer-only stateless chains |
| CORS | Off unless needed; exact origin list |
| Headers | Spring Security defaults (nosniff, frame options, cache control, HSTS) plus CSP for HTML |
| Errors | `include-stacktrace=never`, `include-message=never`; `@RestControllerAdvice` with error IDs |
| Actuator | Separate management port; expose only `health`, `info`, `prometheus`; details only when authorized |
| Input | Bean Validation on all DTOs; `fail-on-unknown-properties=true`; body and multipart size limits |
| Data | Parameterized queries only; least-privilege DB user; `open-in-view=false` |
| Secrets | From a secret manager (Spring Cloud Vault, cloud secret manager integrations), never in `application.yml` in Git |
| TLS | Behind a proxy: `server.forward-headers-strategy=native`; internal TLS/mTLS where required |
| Logging | Security events at INFO/WARN; JSON logs; no secrets; mask PII |
| Dependencies | Spring Boot BOM, regular upgrades, SCA in CI |
| Runtime | Non-root container user, read-only filesystem, minimal base image, JVM flags reviewed |
| Dev tools | `spring-boot-devtools` and H2 console never in production builds |

`spring.jpa.open-in-view=false` is not only a performance setting: it stops lazy loading during view rendering, which otherwise can quietly serialize related entities you never meant to expose.

## 3. Worked Example
The hardened `application.properties` for `banklite-api` (production profile):

```properties
# --- Errors: no internals to clients ---
server.error.include-stacktrace=never
server.error.include-message=never
server.error.include-binding-errors=never
server.error.whitelabel.enabled=false

# --- Proxy and TLS ---
server.forward-headers-strategy=native

# --- Request limits ---
spring.servlet.multipart.max-file-size=5MB
spring.servlet.multipart.max-request-size=6MB
server.tomcat.max-swallow-size=6MB
server.tomcat.connection-timeout=10s

# --- JSON ---
spring.jackson.deserialization.fail-on-unknown-properties=true

# --- Data ---
spring.jpa.open-in-view=false
spring.jpa.show-sql=false
spring.datasource.username=banklite_app
spring.datasource.password=${DB_PASSWORD}

# --- Resource server ---
spring.security.oauth2.resourceserver.jwt.issuer-uri=https://id.banklite.example
spring.security.oauth2.resourceserver.jwt.audiences=banklite-api
spring.security.oauth2.resourceserver.jwt.jws-algorithms=RS256

# --- Actuator ---
management.server.port=9091
management.endpoints.web.exposure.include=health,info,prometheus
management.endpoint.health.show-details=when-authorized
management.info.env.enabled=false
```

`${DB_PASSWORD}` is resolved at runtime from the environment or a secret manager integration, so the file in Git holds no secret. Pair the properties with tests that lock in the baseline:

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class HardeningTest {
    @Autowired MockMvc mvc;

    @Test
    void unknownPathIsDeniedAndHeadersPresent() throws Exception {
        mvc.perform(get("/does-not-exist"))
           .andExpect(status().is4xxClientError())
           .andExpect(header().string("X-Content-Type-Options", "nosniff"))
           .andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    @Test
    void errorBodyHasNoStackTrace() throws Exception {
        mvc.perform(get("/api/accounts/not-a-uuid").with(jwt()))
           .andExpect(status().isBadRequest())
           .andExpect(content().string(not(containsString("Exception"))));
    }
}
```

These tests fail the build if someone later turns on stack traces or loosens the deny-by-default rule.

**Container runtime** (Dockerfile excerpt):

```dockerfile
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
USER app
COPY --chown=app:app target/banklite-api.jar /app/app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
```

Run it with a read-only root filesystem and no extra Linux capabilities in your orchestrator (verify current version of the base image and pin it by digest).

## 4. Pitfalls
- **Different settings per environment by hand.** Production drifts from what was tested. Keep profiles in Git and test the production profile.
- **Secrets in `application.yml` "only for dev".** They get copied to prod and into Git history. Use placeholders and a secret source everywhere.
- **Leaving devtools or the H2 console in the build.** They expose powerful endpoints. Exclude them from production artifacts.
- **`open-in-view=true` (the default).** Lazy relations can be serialized unintentionally and DB connections are held longer. Set it to false.
- **No tests for security config.** Config regressions are silent. Assert headers, status codes and error formats in tests.

## 5. Try It
1. Which three items from the baseline would you check first in a code review of a new Spring Boot service, and why?
2. Why set `management.info.env.enabled=false`?

<details><summary>Answer</summary>

1. Deny-by-default authorization (a missing rule exposes data), Actuator exposure (heap dumps and env leak secrets), and error detail settings (stack traces leak internals). These are the most common high-impact misconfigurations.
2. It stops `info.*` environment properties from being published on the `/actuator/info` endpoint, which is often public, so nobody accidentally exposes internal values there.

</details>

## 6. Recall
Q: Why is spring.jpa.open-in-view=false a security-relevant setting?
A: It prevents lazy-loaded relations from being serialized during rendering, avoiding accidental data exposure.

Q: How should Actuator be exposed in production?
A: On a separate internal management port, with only health, info and metrics endpoints, and health details only when authorized.

Q: How do you keep secrets out of application.properties?
A: Use placeholders resolved at runtime from environment variables or a secret manager.

Q: How do you stop security configuration from silently regressing?
A: Write tests that assert status codes, security headers and error body formats.

@@ 3 | TOPIC | Securing Service-to-Service Calls | Client credentials, audience-scoped tokens, mutual TLS and zero-trust networking in Spring | SHOULD
# Securing Service-to-Service Calls

## 1. In Simple Words
**Analogy: staff badges inside a hospital.** Visitors get checked at reception, but inside the building doctors, porters and lab technicians move between departments. A good hospital does not let anyone in a white coat into the pharmacy. Each staff member has a badge stating who they are and which areas they may enter, and the pharmacy door checks it every time. Services inside your network are the staff: each one needs its own identity and narrow permissions, checked at every service.

| Hospital | Microservices |
|---|---|
| Staff badge | Service identity (client ID, certificate, workload identity) |
| Areas printed on the badge | Scopes and audience in a token |
| Pharmacy door reader | Resource server validation in the called service |
| Badge office | Authorization server or certificate authority |
| "White coat means trusted" | The flat-network assumption zero trust rejects |

## 2. How It Works
**Two complementary mechanisms**

| Mechanism | Proves | How |
|---|---|---|
| OAuth 2.0 client credentials | "I am the statement service, allowed scope `accounts:read`" | Service gets a short-lived JWT from the authorization server; callee validates it as a resource server |
| Mutual TLS (mTLS) | "This connection comes from a workload holding a certificate for `statement-service`" | Both sides present certificates from an internal CA; often automated by a service mesh |

Using both gives **defense in depth**: the network layer authenticates the workload, and the application layer authorizes the action.

**Design rules**
- **One identity per service**, never a shared "internal" credential.
- **Audience per callee**: tokens for `banklite-api` should not be accepted by `card-service`.
- **Narrow scopes**: the notification service can read contact details, not move money.
- **Short-lived credentials**: tokens in minutes; certificates in hours or days with automatic rotation.
- **Propagating user context**: when a service acts on behalf of a user, pass the user's identity explicitly, ideally with OAuth token exchange (RFC 8693), rather than letting a powerful service token act for anyone.
- **Network policies** limit who can even connect (Kubernetes NetworkPolicy, security groups).

## 3. Worked Example
**The statement service calls `banklite-api`** with a client-credentials token. Configuration in the *calling* service:

```properties
spring.security.oauth2.client.registration.banklite-api.provider=banklite
spring.security.oauth2.client.registration.banklite-api.client-id=statement-service
spring.security.oauth2.client.registration.banklite-api.client-secret=${STATEMENT_CLIENT_SECRET}
spring.security.oauth2.client.registration.banklite-api.authorization-grant-type=client_credentials
spring.security.oauth2.client.registration.banklite-api.scope=accounts:read
spring.security.oauth2.client.provider.banklite.issuer-uri=https://id.banklite.example
```

```java
@Bean
RestClient bankliteApi(OAuth2AuthorizedClientManager manager) {
    var interceptor = new OAuth2ClientHttpRequestInterceptor(manager);
    interceptor.setClientRegistrationIdResolver(request -> "banklite-api");
    return RestClient.builder()
            .baseUrl("https://banklite-api.internal")
            .requestInterceptor(interceptor)      // fetches, caches and refreshes the token
            .build();
}
```

`OAuth2ClientHttpRequestInterceptor` arrived in Spring Security 6.4 (verify current version); older code uses `WebClient` with `ServletOAuth2AuthorizedClientExchangeFilterFunction`. A `private_key_jwt` client authentication method is stronger than a shared client secret if your authorization server supports it.

**In `banklite-api`**, the endpoint only allows that scope:

```java
.requestMatchers(HttpMethod.GET, "/api/internal/statements/**").hasAuthority("SCOPE_accounts:read")
```

**mTLS with Spring Boot SSL bundles** (Boot 3.1+), when the API also requires client certificates on its internal port:

```properties
spring.ssl.bundle.pem.internal.keystore.certificate=file:/etc/certs/tls.crt
spring.ssl.bundle.pem.internal.keystore.private-key=file:/etc/certs/tls.key
spring.ssl.bundle.pem.internal.truststore.certificate=file:/etc/certs/internal-ca.crt
server.ssl.bundle=internal
server.ssl.client-auth=need
```

`client-auth=need` rejects any TLS connection without a certificate signed by the internal CA. In a service mesh, the sidecar does this instead and the application sees plain HTTP on localhost; then rely on the mesh's authorization policies plus the token check.

## 4. Pitfalls
- **One shared secret for all internal calls.** A single leak compromises every service. Give each service its own identity.
- **Trusting "internal" network position.** SSRF and compromised pods are inside the network. Authenticate and authorize every call.
- **Not checking audience.** A token meant for one service can be replayed against another. Validate `aud`.
- **Service tokens acting for any user.** A compromised service can then act as anyone. Propagate user context explicitly and check it.
- **Manually managed certificates.** They expire and cause outages, so people disable checks. Automate issuance and rotation.

## 5. Try It
1. The notification service needs customers' email addresses from `banklite-api`. Define its scope and the API's rule.
2. What does mTLS add if every call already carries a validated JWT?

<details><summary>Answer</summary>

1. Scope `contacts:read`, audience `banklite-api`. Rule: `GET /api/internal/customers/*/contact` requires `SCOPE_contacts:read` and returns only email and phone, nothing financial.
2. Workload authentication at the connection level: a stolen token cannot be used from a machine without a valid internal certificate, and traffic is encrypted between services.

</details>

## 6. Recall
Q: Which OAuth 2.0 grant do services use to call each other without a user?
A: The client credentials grant.

Q: What does mutual TLS prove?
A: That both ends of the connection hold certificates issued by a trusted CA, authenticating the workloads.

Q: Why give every service its own identity?
A: So access can be scoped per service and one compromised credential does not expose all services.

Q: What is OAuth token exchange used for between services?
A: To obtain a token that carries the user's identity for a downstream call, instead of using a powerful service-wide token.

@@ 2 | MODULE | Node.js and Express | A hardening baseline for banklite-web and Node-specific bug classes | MUST
# Node.js and Express

Express is minimal by design: it ships with almost no security features, so the baseline is built from middleware and conventions. The first topic assembles that baseline for `banklite-web`, BankLite's backend-for-frontend. The second covers bug classes that come from JavaScript's dynamic nature and Node's single-threaded event loop: prototype pollution, regular expression denial of service, dynamic code execution and type confusion from loosely typed input. Java developers often miss these because the JVM's type system rules them out.

@@ 3 | TOPIC | Hardening an Express Application | Helmet, sessions, CSRF, validation, rate limits, error handling and production settings | MUST
# Hardening an Express Application

## 1. In Simple Words
**Analogy: a bare apartment versus a furnished one.** Spring Boot is a furnished apartment: locks, alarm and smoke detectors are installed, you just configure them. Express is a bare apartment with a front door: you choose and install every lock yourself. If you forget one, nothing reminds you. The hardening baseline is the shopping list and the installation order.

| Apartment | Express |
|---|---|
| Door locks | Authentication middleware, deny by default |
| Window bars | Helmet security headers |
| Peephole check | Input validation with schemas |
| Doorbell limit | Rate limiting |
| Alarm on the door | CSRF protection for cookie sessions |
| Fire exit plan | Central error handler |

**Order matters**: middleware runs top to bottom, so security middleware must be registered before the routes it protects.

## 2. How It Works
**Baseline for `banklite-web`**

| Area | Choice |
|---|---|
| Runtime | `NODE_ENV=production`; current LTS Node; run as non-root |
| Headers | `helmet()` with a nonce-based CSP |
| Fingerprinting | `x-powered-by` disabled (Helmet does it) |
| Proxy | `app.set('trust proxy', 1)` matching your real proxy hops |
| Body parsing | `express.json({ limit: '100kb' })`; no `extended` urlencoded parser unless needed |
| Sessions | `express-session` with Redis store, `__Host-` cookie, `secure`, `httpOnly`, `sameSite`, regenerate on login |
| CSRF | Maintained CSRF middleware for cookie-authenticated unsafe methods plus Fetch Metadata guard |
| Validation | zod/Joi/ajv schemas per route, `.strict()` |
| AuthN/Z | Global auth middleware with a short public allow list; role and policy middleware |
| Rate limits | `express-rate-limit` with a shared store |
| Errors | Final error handler returning generic JSON with an error ID |
| Static files | `express.static` with `dotfiles: 'deny'`, no directory listing |
| Dependencies | Lockfile, `npm ci`, audit in CI, minimal packages |

**Express 5 note**: rejected promises from async handlers are forwarded to the error handler automatically. In Express 4 you needed a wrapper or `express-async-errors`, or an unhandled rejection could crash the process or hang the request (verify for your version).

## 3. Worked Example
The skeleton of `banklite-web/app.js`, in the order the middleware must run:

```js
import express from 'express';
import helmet from 'helmet';
import session from 'express-session';
import { RedisStore } from 'connect-redis';
import crypto from 'node:crypto';
import { createClient } from 'redis';
import { apiLimiter } from './limits.js';
import { requireAuth, fetchMetadataGuard, csrfProtection } from './security.js';
import { accountsRouter } from './routes/accounts.js';

const redis = createClient({ url: process.env.REDIS_URL });
await redis.connect();

const app = express();
app.set('trust proxy', 1);

app.use((req, res, next) => {                                  // per-response CSP nonce
  res.locals.cspNonce = crypto.randomBytes(16).toString('base64');
  next();
});
app.use(helmet({
  contentSecurityPolicy: {
    directives: {
      defaultSrc: ["'self'"],
      scriptSrc: ["'self'", (req, res) => `'nonce-${res.locals.cspNonce}'`],
      objectSrc: ["'none'"], baseUri: ["'none'"], frameAncestors: ["'none'"]
    }
  }
}));

app.use(express.json({ limit: '100kb' }));
app.use(session({
  name: '__Host-sid',
  secret: process.env.SESSION_SECRET,
  store: new RedisStore({ client: redis }),
  resave: false,
  saveUninitialized: false,
  cookie: { secure: true, httpOnly: true, sameSite: 'lax', path: '/', maxAge: 15 * 60 * 1000 }
}));

app.get('/health', (req, res) => res.json({ status: 'ok' }));  // public, registered before auth

app.use(fetchMetadataGuard);
app.use(csrfProtection);          // validates token on POST/PUT/PATCH/DELETE
app.use(requireAuth);             // everything below requires a session
app.use('/api', apiLimiter, accountsRouter);

app.use((req, res) => res.status(404).json({ error: 'not_found' }));
app.use((err, req, res, next) => {
  const errorId = crypto.randomUUID();
  console.error(JSON.stringify({ level: 'error', errorId, msg: err.message, stack: err.stack }));
  res.status(err.status === 400 ? 400 : 500).json({ error: 'request_failed', errorId });
});

export default app;
```

Walkthrough: headers first so every response, including errors, gets them; body size limit before anything parses JSON; sessions before CSRF and auth (both need the session); the public health check registered before `requireAuth`; then CSRF and auth guard everything else; 404 and error handlers last. In real code use a structured logger (pino) instead of `console.error`, and make sure secrets such as `SESSION_SECRET` come from a secret manager. Check the `connect-redis` and `redis` package versions you use, as their import styles have changed between major versions.

## 4. Pitfalls
- **Registering routes before security middleware.** Those routes run without headers, CSRF or auth. Keep security middleware at the top.
- **Wrong `trust proxy` value.** `true` trusts any `X-Forwarded-For`, so rate limits by IP can be bypassed. Set the exact hop count or proxy addresses.
- **`MemoryStore` sessions.** Leaks memory and breaks with multiple instances. Use Redis.
- **Using the deprecated `csurf` package.** It is no longer maintained. Use a maintained library or a small synchronizer-token implementation.
- **Leaking `err.message` to clients.** Messages can contain SQL or file paths. Return a generic error with an ID.

## 5. Try It
1. Why must `express.json({ limit })` come before the routes, while its position relative to the CSP nonce middleware does not matter?
2. A teammate adds `app.get('/api/export', ...)` above `app.use(requireAuth)`. What happens?

<details><summary>Answer</summary>

1. The JSON parser must run before handlers read `req.body`, and the limit must apply before any parsing. The nonce middleware is independent of body parsing; it only needs to run before Helmet and the view rendering that use the nonce.
2. The export route is public: middleware registered later never runs for it. Move it below `requireAuth`, or better, into the protected router.

</details>

## 6. Recall
Q: Why does middleware order matter in Express?
A: Middleware runs in registration order, so routes registered before security middleware are not protected by it.

Q: What does helmet() provide?
A: A set of security headers such as CSP, HSTS, nosniff and frame protection, and removal of X-Powered-By.

Q: What should app.set('trust proxy', ...) be set to?
A: The exact number of trusted proxy hops (or their addresses), not true.

Q: What changed for async errors in Express 5?
A: Rejected promises from async handlers are passed to the error handler automatically.

@@ 3 | TOPIC | Node.js Specific Pitfalls | Prototype pollution, ReDoS, eval and dynamic code, type confusion and event-loop blocking | SHOULD
# Node.js Specific Pitfalls

## 1. In Simple Words
**Analogy: a shared family recipe book.** In JavaScript, every object quietly inherits from a shared "family recipe book" (`Object.prototype`). If a guest scribbles "add salt to everything" in that shared book, every dish in the house changes. That is prototype pollution. A second hazard: the house has one cook (the event loop). Give that cook a recipe that takes all night (a catastrophic regex or a huge synchronous loop) and nobody else gets fed.

| Kitchen | Node.js |
|---|---|
| Shared family recipe book | `Object.prototype` |
| Guest scribbling in it | Merging user JSON with a `__proto__` key |
| Every dish changes | All objects inherit the injected property |
| One cook | Single-threaded event loop |
| Recipe that takes all night | ReDoS or CPU-heavy synchronous work |

## 2. How It Works
**Prototype pollution**: unsafe deep-merge, deep-set (`set(obj, 'a.b.c', v)`) or clone functions that follow keys like `__proto__`, `constructor` and `prototype` from user input can write properties onto `Object.prototype`. Effects range from logic bypasses (`if (user.isAdmin)` now true for objects that lack the property) to crashes, and in some library combinations to code execution. Fixes: do not deep-merge user input into objects; validate with strict schemas; copy only allowed keys; use `Map` or `Object.create(null)` for dictionaries keyed by user data; keep libraries updated (many merge libraries had pollution CVEs). `node --disable-proto=delete` removes the `__proto__` accessor as extra hardening.

**ReDoS**: JavaScript's regex engine backtracks. Patterns with nested or overlapping quantifiers, such as `(a+)+$` or `(\w+\s?)*$`, can take exponential time on certain non-matching inputs, blocking the event loop for seconds or more. Fixes: bound input length first; write simple, anchored patterns without nested quantifiers; use a linear-time engine (the `re2` package) for user-supplied patterns or risky inputs; lint with tools that flag unsafe regexes.

**Dynamic code execution**: `eval`, `new Function`, `vm` (not a security sandbox), `setTimeout` with a string, and template engines compiling user input. Fix: never execute strings built from input.

**Type confusion**: `req.query.id` can be a string, an array (`?id=1&id=2`) or an object (with some query parsers, `?id[$ne]=x`). Code that expects a string may misbehave, or pass an operator object straight into a NoSQL query. Fix: validate types with a schema; Express 5 uses a simple query parser by default, which reduces (but does not remove) this.

**Event-loop blocking**: synchronous crypto (`pbkdf2Sync`, `scryptSync`), `JSON.parse` on huge bodies, big synchronous loops. Fix: async APIs, body limits, worker threads for CPU-heavy tasks.

**Others**: `child_process.exec` with interpolated strings (use `execFile`), path traversal with `path.join(base, userInput)` (resolve and check prefix), and `npm` install scripts (see supply chain).

## 3. Worked Example
**Prototype pollution** in a "save dashboard settings" handler, and the fix. This script was run with Node 24:

```js
// VULNERABLE: naive recursive merge of user-supplied JSON into a settings object
function merge(target, source) {
  for (const key of Object.keys(source)) {
    if (typeof source[key] === 'object' && source[key] !== null) {
      if (typeof target[key] !== 'object' || target[key] === null) target[key] = {};
      merge(target[key], source[key]);
    } else {
      target[key] = source[key];
    }
  }
  return target;
}

const body = JSON.parse('{"theme":"dark","__proto__":{"isAdmin":true}}');
merge({}, body);
const someOtherUser = {};
console.log('polluted:', someOtherUser.isAdmin);
delete Object.prototype.isAdmin;   // clean up for the second demo

// FIXED: skip dangerous keys and only copy allowed settings
const ALLOWED = new Set(['theme', 'pageSize']);
function safeSettings(source) {
  const out = Object.create(null);
  for (const [k, v] of Object.entries(source)) {
    if (ALLOWED.has(k) && (typeof v === 'string' || typeof v === 'number')) out[k] = v;
  }
  return out;
}
console.log('safe:', JSON.stringify(safeSettings(body)), ({}).isAdmin);
```

```text
polluted: true
safe: {"theme":"dark"} undefined
```

Why it happens: `JSON.parse` creates an own property literally named `__proto__`. The merge reads it, then evaluates `target['__proto__']`, which is `Object.prototype`, and copies `isAdmin` onto it. A brand-new empty object then reports `isAdmin: true`. The fix copies only allowed keys with primitive values into a prototype-less object, so the dangerous key is never followed. In a real route, a zod `.strict()` schema achieves the same allow-listing.

**Type confusion** guard:

```js
app.get('/api/statements', (req, res) => {
  const { month } = req.query;
  if (typeof month !== 'string' || !/^\d{4}-(0[1-9]|1[0-2])$/.test(month)) return res.sendStatus(400);
  // month is now a well-formed 'YYYY-MM' string
});
```

The regex is anchored, has no nested quantifiers, and runs on a value whose type is checked first.

## 4. Pitfalls
- **Deep-merging request bodies into config or user objects.** That is the classic pollution entry point. Validate and copy allowed keys.
- **Writing clever regexes for validation.** Nested quantifiers can block the server. Keep them simple and bound input length.
- **Treating `vm` as a sandbox.** It is not a security boundary. Never run untrusted code in-process.
- **Assuming query values are strings.** They can be arrays or objects. Check `typeof` or use a schema.
- **Synchronous crypto in request handlers.** It blocks all other requests. Use the async variants.

## 5. Try It
1. Why does `Object.create(null)` help against prototype pollution?
2. A route does `users.find({ email: req.body.email })` on MongoDB. What can go wrong and how do you fix it?

<details><summary>Answer</summary>

1. An object created with a null prototype has no link to `Object.prototype`, so it neither inherits polluted properties nor lets a `__proto__` key reach the shared prototype.
2. If `email` is an object such as `{"$ne": null}`, the query matches any user (NoSQL injection). Validate that `email` is a string with a schema (and consider a sanitizing option in the driver/ODM) before querying.

</details>

## 6. Recall
Q: What is prototype pollution?
A: Writing properties onto Object.prototype through keys like __proto__ in user input, which then appear on all objects.

Q: What causes ReDoS?
A: Regexes with nested or overlapping quantifiers that backtrack exponentially on crafted input, blocking the event loop.

Q: Is Node's vm module a security sandbox?
A: No. It must not be used to run untrusted code.

Q: Why must you check the type of req.query values?
A: Query parsers can produce arrays or objects, leading to logic errors or injection when a string is expected.
