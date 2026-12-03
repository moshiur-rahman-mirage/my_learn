@@ 1 | MODULE | Phase 2 — Web Basics for Security | HTTP trust, cookies, same-origin policy, CORS, TLS and security headers | MUST
# Phase 2: Web Basics for Security

Most application attacks arrive over HTTP and most browser defenses are built into a few mechanisms: cookies and their attributes, the same-origin policy, CORS, TLS and response headers. You use all of these every day as a backend engineer, but often through defaults you never examined. This phase looks at them through a security lens so that later topics (XSS, CSRF, session handling, JWT storage, Spring Security and Express hardening) make sense.

The rule that ties the phase together: **the server can trust nothing the client sends, and the browser enforces rules only for browsers.** Cookies, origins and headers are protections for honest users in honest browsers. Your server-side checks must work even when the "client" is a script.

```mermaid
flowchart LR
    A["HTTP and client trust"] --> B["Cookies"]
    B --> C["Same-origin policy"]
    C --> D["CORS"]
    A --> E["TLS and HSTS"]
    D --> F["Security headers"]
    E --> F
```

@@ 2 | MODULE | HTTP, cookies and the browser security model | What the server can trust and what the browser enforces | MUST
# HTTP, cookies and the browser security model

These three topics explain the browser's built-in security model. First, why every part of an HTTP request is attacker-controlled. Second, how cookies carry sessions and which attributes (`Secure`, `HttpOnly`, `SameSite`) protect them. Third, the same-origin policy, the browser rule that stops one site's scripts from reading another site's data. Together they explain why XSS is so damaging (it runs inside your origin) and why CSRF works (cookies are sent automatically).

@@ 3 | TOPIC | HTTP Requests and Client Trust | Every header, parameter and body field is attacker-controlled | MUST
# HTTP Requests and Client Trust

## 1. In Simple Words
**Analogy: a letter at a post office.** Anyone can write any return address on an envelope and anything inside it. The post office does not check that "From: Bank Manager" is true. An HTTP request is the same: the method, URL, headers, cookies and body are all written by the sender, who may be a browser, a script, or an attacker with `curl`.

| Letter | HTTP request |
|---|---|
| Return address | `Origin`, `Referer`, `X-Forwarded-For` headers |
| Letter contents | JSON body, form fields |
| Stamp saying "Priority" | A `role=admin` field or `X-Is-Admin: true` header |
| Postal worker | Proxies and load balancers on the way |

The server must decide everything security-relevant from things it controls: its own session store, a verified signature, its database.

## 2. How It Works
**Anatomy of a request**

```http
POST /api/transfers?source=mobile HTTP/1.1
Host: app.banklite.example
Cookie: SESSION=4f9c...; theme=dark
Content-Type: application/json
X-Forwarded-For: 203.0.113.7
Origin: https://app.banklite.example

{"fromAccountId":"a1...","toAccountId":"b2...","amount":"250.00"}
```

Every line above can be set to any value by a non-browser client. Browsers restrict a few things (scripts cannot set `Origin`, `Cookie` or `Host` freely), but attackers do not have to use a browser.

**What you can and cannot trust**

| Source | Trust? | Why |
|---|---|---|
| Path, query, body, headers | No | Sender-controlled |
| Hidden form fields, disabled inputs, client-side validation | No | Changed in dev tools or skipped entirely |
| `X-Forwarded-For`, `X-Real-IP` | Only if set by your own proxy | Clients can send fake ones; configure the trusted proxy hop |
| Session ID cookie | As a lookup key only | Must be validated against the server-side store |
| Signed JWT | Yes, after verifying signature, issuer, audience, expiry | Cryptographic proof it was issued by your auth server |
| Data from your DB | Mostly | But it may contain earlier user input, so still encode it on output |

**HTTP method semantics matter for security.** `GET` and `HEAD` should be *safe* (no state change). Browsers, crawlers and link previews fire `GET` requests freely, and cookies ride along. A state-changing `GET /transfer?to=...` is a CSRF gift. `PUT` and `DELETE` should be idempotent; `POST` is neither safe nor idempotent, which is why transfers need idempotency keys.

**Status codes and information leaks**: `401` means "not authenticated", `403` means "authenticated but not allowed". For resources the user must not even know exist, returning `404` avoids confirming existence.

## 3. Worked Example
A BankLite endpoint initially trusted the client:

```java
// VULNERABLE: trusts a client-supplied header for the user ID
@GetMapping("/api/accounts")
List<AccountDto> myAccounts(@RequestHeader("X-User-Id") UUID userId) {
    return accountService.findByOwner(userId);
}
```

Anyone can send `X-User-Id` with another customer's ID. The fix takes the identity from the authenticated principal, which Spring Security populated after validating the session or token:

```java
// FIXED: identity comes from the verified security context
@GetMapping("/api/accounts")
List<AccountDto> myAccounts(@AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    return accountService.findByOwner(userId);
}
```

For client IPs behind a load balancer, tell the framework which proxy to trust instead of reading the header yourself. In Spring Boot: `server.forward-headers-strategy=native` (and configure the trusted proxy range for Tomcat's `RemoteIpValve` if needed). In Express: `app.set('trust proxy', 1)` trusts exactly one hop, so `req.ip` uses the address your load balancer added.

## 4. Pitfalls
- **Relying on client-side validation.** It improves UX only. Repeat every rule on the server.
- **Reading `X-Forwarded-For` directly.** The first value is client-controlled. Let the framework parse it with a configured number of trusted proxies.
- **State changes on GET.** Link prefetchers and CSRF can trigger them. Use POST/PUT/DELETE for changes.
- **Hidden fields for prices or roles.** Anything sent to the browser can come back modified. Recompute or look up server-side.

## 5. Try It
1. BankLite's loan form sends `"interestRate": 4.5` in the JSON body. What is wrong and how do you fix it?
2. Why is `if (request.getHeader("Referer").startsWith("https://app.banklite.example"))` weak as an access control?

<details><summary>Answer</summary>

1. The client can send any rate, such as 0. The server must compute the rate from its own product rules and ignore any client value.
2. A non-browser client can send any `Referer`, and some browsers strip it for privacy. It can be a supporting CSRF signal but never authorization.

</details>

## 6. Recall
Q: Which parts of an HTTP request can an attacker control?
A: All of them: method, path, query, headers, cookies and body, when they use a non-browser client.

Q: Why should GET requests never change state?
A: Browsers, crawlers and cross-site links send GET requests with cookies automatically, enabling CSRF and accidental actions.

Q: Where should a handler get the current user's ID?
A: From the server-verified security context (session or validated token), never from a request field.

Q: How should you obtain the real client IP behind a load balancer?
A: Configure the framework to trust a fixed number of proxy hops and use its parsed client IP.

@@ 3 | TOPIC | Cookies and Their Security Attributes | Secure, HttpOnly, SameSite, Domain, Path, prefixes and lifetime | MUST
# Cookies and Their Security Attributes

## 1. In Simple Words
**Analogy: a cloakroom ticket.** You hand over your coat and get a numbered ticket. Whoever shows the ticket gets the coat. A session cookie is that ticket: the browser shows it on every visit and the server hands over your account. Cookie attributes are the rules printed on the ticket: "only valid at this venue", "staff only, not readable by guests", "not valid if handed to you by someone outside".

| Cloakroom | Cookie |
|---|---|
| Ticket number | Session ID |
| "Only at this venue" | `Domain` and `Path` |
| "Only in the secure entrance" | `Secure` (HTTPS only) |
| Ticket kept in a sealed sleeve | `HttpOnly` (JavaScript cannot read it) |
| "Invalid if presented on behalf of another venue" | `SameSite` |
| Expiry stamp | `Max-Age` / `Expires` |

Because the browser attaches cookies automatically, they are convenient and dangerous at the same time.

## 2. How It Works
A server sets a cookie with a response header:

```http
Set-Cookie: __Host-SESSION=4f9c2b...; Path=/; Secure; HttpOnly; SameSite=Lax; Max-Age=1800
```

**Attributes**

| Attribute | Effect | Protects against |
|---|---|---|
| `Secure` | Sent only over HTTPS | Sniffing on networks; downgrade |
| `HttpOnly` | Not visible to `document.cookie` | Session theft by XSS (does not stop XSS acting in the page) |
| `SameSite=Strict` | Not sent on any cross-site request | CSRF, but breaks "follow link from email while logged in" |
| `SameSite=Lax` | Sent on top-level cross-site GET navigations only | Most CSRF on POST; default in modern browsers when unset |
| `SameSite=None` | Sent cross-site; requires `Secure` | Needed for embedded third-party widgets only |
| `Domain` | If set, sent to that domain *and all subdomains* | Omit it to restrict to the exact host |
| `Path` | Sent only for matching paths | Organization, not a security boundary |
| `Max-Age`/`Expires` | Persistent cookie; omitted means session cookie | Limits exposure window |

**Cookie prefixes** (enforced by browsers):
- `__Secure-` requires `Secure`.
- `__Host-` requires `Secure`, `Path=/` and *no* `Domain`. This locks the cookie to the exact host, so a compromised `blog.banklite.example` cannot set or overwrite it.

**"Site" vs "origin"**: SameSite works on *sites* (scheme + registrable domain, e.g. `https://banklite.example`). `app.banklite.example` and `admin.banklite.example` are the *same site* but *different origins*. So SameSite does not protect you from a compromised sibling subdomain.

## 3. Worked Example
**Spring Boot** (`banklite-api` if it uses server sessions), in `application.properties`:

```properties
server.servlet.session.cookie.name=__Host-SESSION
server.servlet.session.cookie.secure=true
server.servlet.session.cookie.http-only=true
server.servlet.session.cookie.same-site=lax
server.servlet.session.cookie.path=/
server.servlet.session.timeout=30m
```

**Express** (`banklite-web`) with `express-session`:

```js
import session from 'express-session';

app.set('trust proxy', 1); // TLS terminates at the load balancer
app.use(session({
  name: '__Host-sid',
  secret: process.env.SESSION_SECRET,   // long random value from a secret store
  resave: false,
  saveUninitialized: false,
  store: redisStore,                    // never the default MemoryStore in production
  cookie: {
    secure: true,
    httpOnly: true,
    sameSite: 'lax',
    path: '/',
    maxAge: 30 * 60 * 1000              // 30 minutes, in milliseconds
  }
}));
```

`trust proxy` matters: without it, Express thinks the request is plain HTTP (TLS ended at the proxy) and refuses to set a `Secure` cookie.

## 4. Pitfalls
- **Setting `Domain=banklite.example` "to be safe".** That *widens* the cookie to every subdomain. Omit `Domain`, or use `__Host-`.
- **Believing HttpOnly stops XSS.** It stops cookie *theft*, but injected script can still send requests from the victim's browser with the cookie attached. Fix XSS itself.
- **Relying on SameSite alone for CSRF.** Lax still allows top-level GET, sibling subdomains are same-site, and older clients vary. Keep CSRF tokens for state changes.
- **Storing sensitive data in cookies.** Users can read and edit non-HttpOnly cookies, and all cookies are visible on their device. Store an opaque ID; keep data server-side.

## 5. Try It
1. BankLite sets `Set-Cookie: SESSION=abc; Domain=banklite.example`. List three problems.
2. Why can't you use the `__Host-` prefix together with `Domain=banklite.example`?

<details><summary>Answer</summary>

1. No `Secure` (sent over HTTP), no `HttpOnly` (readable by XSS), no `SameSite` (relies on browser default), and `Domain` shares it with every subdomain.
2. The `__Host-` prefix requires that no `Domain` attribute is present; browsers reject the cookie otherwise. That is the point: host-only.

</details>

## 6. Recall
Q: What does the HttpOnly attribute do?
A: It hides the cookie from JavaScript, so XSS cannot read and exfiltrate it, though it can still use it in requests.

Q: What is the difference between SameSite=Lax and Strict?
A: Strict never sends the cookie cross-site; Lax sends it on top-level cross-site GET navigations.

Q: What does the __Host- prefix require?
A: Secure, Path=/ and no Domain attribute, making the cookie host-only.

Q: Why is omitting Domain safer than setting it?
A: Without Domain the cookie goes only to the exact host; with Domain it goes to all subdomains too.

@@ 3 | TOPIC | The Same-Origin Policy | Origins, what scripts may read across origins and why it matters | MUST
# The Same-Origin Policy

## 1. In Simple Words
**Analogy: apartments in one building.** Every apartment (origin) can *send* letters to any other apartment and can even push a parcel under their door. But you cannot *open your neighbour's mailbox and read their mail*. The same-origin policy (SOP) is that rule inside the browser: a page can send requests anywhere, but its scripts can only *read* responses from its own origin.

| Building | Browser |
|---|---|
| Apartment number | Origin: scheme + host + port |
| Sending a letter to another flat | Making a cross-origin request (form post, image, fetch) |
| Reading the neighbour's mail | Reading a cross-origin response |
| Landlord's rule | Same-origin policy |
| Neighbour gives written permission | CORS headers |

Without SOP, any website you visit could read your bank balance from another tab.

## 2. How It Works
**What is an origin?** The triple `(scheme, host, port)`.

| URL | Same origin as `https://app.banklite.example`? |
|---|---|
| `https://app.banklite.example/accounts` | Yes (path does not matter) |
| `http://app.banklite.example` | No (scheme differs) |
| `https://api.banklite.example` | No (host differs) |
| `https://app.banklite.example:8443` | No (port differs) |

**What SOP restricts and what it does not**

| Action from `evil.example` page | Allowed? |
|---|---|
| Submit a form POST to `app.banklite.example` | Yes (this is why CSRF exists) |
| Load an `<img>`, `<script>`, `<link>` from another origin | Yes (embedding is allowed) |
| `fetch()` to another origin and read the response | No, unless CORS allows it |
| Read the DOM of a cross-origin iframe | No |
| Read cookies of another origin | No |

So SOP protects **reading**, not **sending**. A cross-site form submission still reaches your server with cookies (subject to SameSite). That gap is filled by CSRF defenses.

**Why XSS defeats SOP.** If an attacker gets script running *inside* `app.banklite.example` (XSS), that script *is* same-origin. It can read every response and the DOM. That is why XSS is so severe and why output encoding and CSP matter.

**SOP is a browser feature.** `curl`, Postman and server-to-server calls ignore it. It protects users' browsers, not your API.

## 3. Worked Example
A page on `https://evil.example` runs:

```js
// Runs in the victim's browser while they are logged in to BankLite
fetch('https://app.banklite.example/api/accounts', { credentials: 'include' })
  .then(r => r.json())
  .then(data => console.log(data))
  .catch(err => console.log('Blocked:', err.message));
```

What happens:
1. The browser sends the GET request (with the cookie if SameSite permits; with `SameSite=Lax` a `fetch` subresource request does *not* include it).
2. BankLite's server responds with JSON.
3. The response lacks `Access-Control-Allow-Origin: https://evil.example`, so the browser refuses to expose it to the script. In Chrome the promise rejects with `TypeError: Failed to fetch` and the console shows a CORS error.

The data never reaches the attacker's code. But note step 1: the request *was sent*. If it had been a state-changing POST with a simple content type and the cookie had been attached, the action would have happened even though the response was hidden. SOP alone does not stop CSRF.

## 4. Pitfalls
- **Thinking SOP blocks requests.** It blocks reading responses. State-changing endpoints need CSRF protection.
- **Treating subdomains as the same origin.** `api.` and `app.` are different origins; you need CORS between them (but they are the same *site* for cookies).
- **Relaxing SOP with `document.domain`.** This legacy trick is deprecated and being removed from browsers. Use `postMessage` with origin checks instead.
- **Using `postMessage` without checking `event.origin`.** Any window can post to you. Always verify the sender's origin and validate the data.

## 5. Try It
1. Are `https://banklite.example` and `https://banklite.example:443` the same origin?
2. A colleague says "we don't need CSRF protection, SOP blocks cross-origin requests". Correct them in two sentences.

<details><summary>Answer</summary>

1. Yes. 443 is the default port for HTTPS, so both have the origin `(https, banklite.example, 443)`.
2. SOP stops scripts on other origins from reading our responses, but browsers still send cross-origin form posts and navigations, with cookies where SameSite allows. A forged request can therefore change state even though the attacker never sees the response.

</details>

## 6. Recall
Q: What three parts define an origin?
A: Scheme, host and port.

Q: Does the same-origin policy stop a cross-origin form POST from being sent?
A: No. It stops reading cross-origin responses, not sending requests.

Q: Why does XSS bypass the same-origin policy?
A: The injected script runs inside the victim origin, so it is same-origin by definition.

Q: Does SOP protect an API from curl?
A: No. SOP is enforced only by browsers.

@@ 2 | MODULE | Cross-origin access, transport security and headers | CORS, TLS and the response headers that harden the browser | MUST
# Cross-origin access, transport security and headers

With the browser model in place, these three topics cover the controls you configure on the server. CORS is how you selectively relax the same-origin policy for your own front ends without opening your API to every site. TLS protects data in transit and proves the server's identity; HSTS keeps browsers on HTTPS. Security headers such as CSP, `X-Content-Type-Options` and `frame-ancestors` give the browser extra instructions that limit the damage of XSS and clickjacking. All three are configuration-heavy, so each topic ends with concrete Spring Boot and Express settings for BankLite.

@@ 3 | TOPIC | CORS Done Right | Simple vs preflighted requests, allowed origins, credentials and common misconfigurations | MUST
# CORS Done Right

## 1. In Simple Words
**Analogy: a guest list at a private party.** The same-origin policy says "only residents may come in". CORS is the host handing the doorman a guest list: "these named people may come in too, and these may bring their coats (credentials)". A guest list that says "anyone who says their name is on the list" defeats the purpose.

| Party | CORS |
|---|---|
| Doorman | The browser |
| Guest list | `Access-Control-Allow-Origin` |
| "May bring coats" | `Access-Control-Allow-Credentials: true` |
| Phone call to the host before a big group arrives | Preflight `OPTIONS` request |
| "Anyone saying a name gets in" | Reflecting any `Origin` header |

CORS never *adds* protection to your server. It only *relaxes* the browser's protection. Misconfigured, it lets any site read your users' data.

## 2. How It Works
**Simple requests** (GET/HEAD/POST with only "safe" headers and content type `text/plain`, `application/x-www-form-urlencoded` or `multipart/form-data`) are sent directly; the browser checks the response's `Access-Control-Allow-Origin` before exposing it.

**Preflighted requests** (e.g. `PUT`, `DELETE`, `Content-Type: application/json`, an `Authorization` header) trigger an `OPTIONS` preflight first:

```http
OPTIONS /api/transfers HTTP/1.1
Origin: https://app.banklite.example
Access-Control-Request-Method: POST
Access-Control-Request-Headers: content-type, x-csrf-token
```

The server answers which origins, methods and headers are allowed. Only if they match does the browser send the real request.

**Response headers**

| Header | Meaning |
|---|---|
| `Access-Control-Allow-Origin` | One exact origin, or `*` |
| `Access-Control-Allow-Credentials: true` | Browser may send cookies and expose the response; **cannot** be combined with `*` |
| `Access-Control-Allow-Methods` / `-Headers` | What the real request may use (preflight) |
| `Access-Control-Max-Age` | How long to cache the preflight |
| `Vary: Origin` | Required when the allowed origin varies per request, so caches don't mix responses |

**Dangerous patterns**

| Pattern | Why it is dangerous |
|---|---|
| Echo back whatever `Origin` was sent, plus credentials | Every site can read authenticated responses |
| Allow `null` origin | Sandboxed iframes and local files send `null`; attackers can too |
| Regex like `banklite\.example` without anchors | Matches `banklite.example.evil.net` |
| Allow all subdomains | One XSS on any subdomain becomes full API read access |

## 3. Worked Example
**Spring Security 6** for `banklite-api` (front end on `https://app.banklite.example`):

```java
@Bean
CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration cfg = new CorsConfiguration();
    cfg.setAllowedOrigins(List.of("https://app.banklite.example")); // exact match, no wildcard
    cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
    cfg.setAllowedHeaders(List.of("Content-Type", "X-CSRF-TOKEN", "Idempotency-Key"));
    cfg.setAllowCredentials(true);
    cfg.setMaxAge(Duration.ofHours(1));
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", cfg);
    return source;
}

@Bean
SecurityFilterChain api(HttpSecurity http) throws Exception {
    http.cors(Customizer.withDefaults())   // picks up the CorsConfigurationSource bean
        .authorizeHttpRequests(a -> a.anyRequest().authenticated());
    return http.build();
}
```

**Express** with the `cors` package:

```js
import cors from 'cors';

const allowed = new Set(['https://app.banklite.example']);
app.use('/api', cors({
  origin: (origin, cb) => {
    if (!origin) return cb(null, false);            // no Origin: not a browser CORS call, add no CORS headers
    cb(null, allowed.has(origin));                  // exact set membership, not regex or substring
  },
  credentials: true,
  methods: ['GET', 'POST', 'PUT', 'DELETE'],
  allowedHeaders: ['Content-Type', 'X-CSRF-Token', 'Idempotency-Key'],
  maxAge: 3600
}));
```

Both use exact-match allow lists. The `cors` package sets `Vary: Origin` automatically when `origin` is dynamic. Note that `cb(null, false)` only omits CORS headers; it does not block the request itself, so authentication still applies.

## 4. Pitfalls
- **Treating CORS as access control.** CORS is enforced by browsers only. Your endpoint must still authenticate and authorize every request.
- **Reflecting the Origin header.** Copying `Origin` into `Access-Control-Allow-Origin` with credentials is equivalent to having no SOP. Use an explicit list.
- **Using substring or unanchored regex checks.** `origin.endsWith('banklite.example')` accepts `evilbanklite.example`. Compare whole origins exactly.
- **Missing `Vary: Origin`.** A CDN may cache a response with one origin's header and serve it to another. Set `Vary: Origin` for dynamic values.
- **Enabling CORS when you do not need it.** If the front end and API share an origin (e.g. through the BFF), you need no CORS at all.

## 5. Try It
1. Why does the browser reject `Access-Control-Allow-Origin: *` with `Access-Control-Allow-Credentials: true`?
2. BankLite's front end calls the API at `https://app.banklite.example/api` through the BFF on the same host. Does the API need CORS?

<details><summary>Answer</summary>

1. The spec forbids it to prevent "any site may read credentialed responses". With credentials you must name one exact origin.
2. No. Same scheme, host and port means same origin, so the browser never applies CORS. Not enabling CORS removes a whole class of misconfiguration.

</details>

## 6. Recall
Q: Does CORS make an API more secure?
A: No. It relaxes the browser's same-origin policy; server-side authentication and authorization are still required.

Q: What triggers a CORS preflight?
A: Non-simple requests, such as PUT/DELETE, a JSON content type, or custom headers like Authorization.

Q: Why is reflecting the Origin header with credentials dangerous?
A: It lets any website read authenticated responses from your API in the victim's browser.

Q: Why set Vary: Origin?
A: So caches do not serve a response carrying one origin's CORS header to a different origin.

@@ 3 | TOPIC | TLS and HTTPS for Developers | What TLS guarantees, certificates, versions, HSTS and where TLS terminates | MUST
# TLS and HTTPS for Developers

## 1. In Simple Words
**Analogy: an armored courier with ID.** You give a package to a courier who first shows a government-issued ID (certificate) proving they work for the bank, then carries the package in a locked case only the bank can open (encryption), sealed so tampering is obvious (integrity). TLS gives an HTTP connection all three.

| Courier | TLS |
|---|---|
| Government ID | Certificate signed by a trusted certificate authority (CA) |
| Checking the ID matches the bank's name | Hostname verification |
| Locked case | Encryption with session keys |
| Tamper-evident seal | Message authentication (AEAD) |
| "Only use armored couriers" sign at the door | HSTS |

TLS protects data **in transit**. It says nothing about what happens after the data arrives.

## 2. How It Works
**What TLS guarantees**: confidentiality (eavesdroppers see ciphertext), integrity (modification is detected), and server authentication (you talk to the real `app.banklite.example`, as vouched for by a CA). With *mutual TLS* (mTLS) the client also presents a certificate, which is useful between services.

**Handshake, simplified (TLS 1.3)**
1. Client sends supported versions, cipher suites and a key share.
2. Server replies with its key share and its certificate chain, signed proof it owns the private key.
3. Both derive the same session keys via (EC)DHE key exchange. This gives *forward secrecy*: a later leak of the server's private key does not decrypt recorded traffic.
4. Encrypted application data flows.

**Versions**: use TLS 1.2 and 1.3 only. SSL 2/3, TLS 1.0 and 1.1 are deprecated (RFC 8996). Prefer TLS 1.3 where clients support it (verify current version guidance).

**Certificates**: issued by a CA for one or more hostnames (SAN field). Automate issuance and renewal (ACME/Let's Encrypt, cloud certificate managers). Expired certificates are a top cause of outages.

**HSTS** (`Strict-Transport-Security`) tells the browser to use only HTTPS for this host for `max-age` seconds, so a user typing `banklite.example` is never sent over plain HTTP where an attacker could intercept the first request.

```http
Strict-Transport-Security: max-age=31536000; includeSubDomains
```

**Where TLS terminates**: often at a load balancer or ingress. Traffic behind it may be plain HTTP. In a zero-trust design you re-encrypt to the service (or use a service mesh with mTLS) so that the internal network is not trusted.

## 3. Worked Example
**Java client calling the fraud vendor.** The JDK's `HttpClient` verifies certificates and hostnames by default. The classic mistake is a "trust all" `TrustManager` added to get past a test certificate:

```java
// NEVER DO THIS: accepts any certificate, so anyone on the path can impersonate the vendor
TrustManager[] trustAll = { new X509TrustManager() {
    public void checkClientTrusted(X509Certificate[] c, String a) {}
    public void checkServerTrusted(X509Certificate[] c, String a) {}
    public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
}};
```

The fix for a private CA is to trust *that CA only*, via a truststore:

```java
KeyStore ts = KeyStore.getInstance("PKCS12");
try (InputStream in = Files.newInputStream(Path.of("/etc/banklite/vendor-ca.p12"))) {
    ts.load(in, truststorePassword);
}
TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
tmf.init(ts);
SSLContext ctx = SSLContext.getInstance("TLS");
ctx.init(null, tmf.getTrustManagers(), null);

HttpClient client = HttpClient.newBuilder()
        .sslContext(ctx)
        .connectTimeout(Duration.ofSeconds(3))
        .build();
```

**Node.js equivalent**: never set `NODE_TLS_REJECT_UNAUTHORIZED=0` or `rejectUnauthorized: false`. Pass the private CA instead: `new https.Agent({ ca: fs.readFileSync('/etc/banklite/vendor-ca.pem') })`.

**Spring Boot redirect and HSTS**: Spring Security adds the HSTS header by default on HTTPS responses; behind a proxy set `server.forward-headers-strategy=native` so it knows the original request was HTTPS.

## 4. Pitfalls
- **Disabling certificate validation "temporarily".** It ships to production. Use a proper truststore for test CAs.
- **Assuming HTTPS means the site is safe.** TLS proves you reached the named host, not that the host is honest or bug-free.
- **Mixed content.** An HTTPS page loading HTTP scripts lets attackers inject code. Load every resource over HTTPS (CSP `upgrade-insecure-requests` helps).
- **Turning on HSTS `preload` without care.** Preload lists are hard to leave; every subdomain must support HTTPS first.
- **Plain HTTP inside the cluster forever.** Internal sniffing and SSRF exist. Plan for internal TLS or mTLS on sensitive paths.

## 5. Try It
1. What does forward secrecy protect against?
2. A test fails with `PKIX path building failed` when calling a staging server with a self-signed certificate. What is the correct fix?

<details><summary>Answer</summary>

1. Decryption of previously recorded traffic if the server's long-term private key leaks later, because session keys came from ephemeral key exchange.
2. Add the staging CA (or the certificate) to a truststore used only by that environment's client. Do not disable validation.

</details>

## 6. Recall
Q: What three properties does TLS provide?
A: Confidentiality, integrity, and server authentication (plus client authentication with mTLS).

Q: Which TLS versions should a modern service accept?
A: TLS 1.2 and TLS 1.3 only.

Q: What does HSTS do?
A: It tells browsers to use only HTTPS for the host for a set time, preventing downgrade to HTTP.

Q: What is the danger of a trust-all TrustManager?
A: Any attacker on the network path can present a fake certificate and read or modify the traffic.

@@ 3 | TOPIC | Security Headers and Content Security Policy | CSP, nosniff, frame-ancestors, Referrer-Policy and how to roll them out | SHOULD
# Security Headers and Content Security Policy

## 1. In Simple Words
**Analogy: house rules posted on the fridge for a babysitter.** "Only let in people from this list. Don't open packages that look like food but aren't. Don't let anyone film through the window." The babysitter (browser) follows the rules even if a stranger at the door insists. Security headers are house rules the server sends with each page; the browser enforces them.

| House rule | Header |
|---|---|
| Only food from approved shops | `Content-Security-Policy` (allowed script sources) |
| Don't trust labels, check the contents | `X-Content-Type-Options: nosniff` |
| No filming through the window | `frame-ancestors` (anti-clickjacking) |
| Don't tell visitors where we came from | `Referrer-Policy` |
| Always use the front door with a lock | `Strict-Transport-Security` |

Headers are a second layer. They limit damage when something else (like output encoding) fails.

## 2. How It Works
**The core set**

| Header | Recommended value | Purpose |
|---|---|---|
| `Content-Security-Policy` | Strict policy (below) | Limits where scripts, styles, frames and connections may come from; key XSS mitigation |
| `X-Content-Type-Options` | `nosniff` | Stops browsers from guessing a content type (e.g. running an uploaded `.txt` as script) |
| `Strict-Transport-Security` | `max-age=31536000; includeSubDomains` | HTTPS only |
| `Referrer-Policy` | `strict-origin-when-cross-origin` or `no-referrer` | Avoid leaking URLs (which may hold tokens) to other sites |
| `Permissions-Policy` | e.g. `camera=(), geolocation=()` | Disable powerful browser features you do not use |
| `Cache-Control` | `no-store` on sensitive API responses | Keep balances out of shared caches and back-button history |
| `Cross-Origin-Opener-Policy` | `same-origin` | Isolates your window from cross-origin popups |

`X-Frame-Options: DENY` is the older anti-framing header; CSP `frame-ancestors 'none'` replaces it, but sending both is harmless. `X-XSS-Protection` is obsolete; set it to `0` or omit it.

**A strict CSP**

```http
Content-Security-Policy: default-src 'self'; script-src 'self' 'nonce-r4nd0m'; object-src 'none';
  base-uri 'none'; frame-ancestors 'none'; form-action 'self'; connect-src 'self'
```

- `script-src` with a per-response **nonce** (or hashes) allows only scripts your server marked. Injected `<script>` tags lack the nonce and are blocked. Avoid `'unsafe-inline'` and `'unsafe-eval'`.
- `object-src 'none'` and `base-uri 'none'` close old bypass routes.
- `frame-ancestors 'none'` blocks clickjacking.

**Rollout**: start with `Content-Security-Policy-Report-Only` plus a reporting endpoint, fix violations, then enforce. A CSP that breaks the app gets removed; a report-only phase avoids that.

## 3. Worked Example
**Express** (`banklite-web`) with Helmet and a per-request nonce:

```js
import crypto from 'node:crypto';
import helmet from 'helmet';

app.use((req, res, next) => {
  res.locals.cspNonce = crypto.randomBytes(16).toString('base64');
  next();
});

app.use(helmet({
  contentSecurityPolicy: {
    directives: {
      defaultSrc: ["'self'"],
      scriptSrc: ["'self'", (req, res) => `'nonce-${res.locals.cspNonce}'`],
      objectSrc: ["'none'"],
      baseUri: ["'none'"],
      frameAncestors: ["'none'"],
      formAction: ["'self'"],
      connectSrc: ["'self'"]
    }
  },
  referrerPolicy: { policy: 'strict-origin-when-cross-origin' }
}));
```

The template then renders `<script nonce="<%= cspNonce %>" src="/app.js"></script>`. Helmet also sets `nosniff`, HSTS and other defaults.

**Spring Security** (`banklite-api` admin pages):

```java
http.headers(h -> h
    .contentSecurityPolicy(csp -> csp.policyDirectives(
        "default-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'"))
    .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
    .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000)));
```

Spring Security already sends `nosniff`, `X-Frame-Options: DENY` and `Cache-Control: no-cache, no-store` by default for secured responses.

## 4. Pitfalls
- **CSP with `'unsafe-inline'`.** It allows injected inline scripts, which defeats the main purpose. Use nonces or hashes.
- **Allowing broad CDNs in `script-src`.** Public CDNs host many scripts, including old vulnerable libraries usable for bypasses. Self-host or pin exact URLs with Subresource Integrity.
- **Static nonces.** A nonce must be unpredictable and new for every response, or attackers can reuse it.
- **Treating headers as the fix for XSS.** CSP is a mitigation. Output encoding is the fix.
- **Headers only on HTML.** API JSON responses need `nosniff` and `Cache-Control: no-store` too.

## 5. Try It
1. Why does `script-src 'self'` alone not stop an attacker who can upload a `.js` file to your own origin?
2. Which header stops BankLite's transfer page from being framed by another site?

<details><summary>Answer</summary>

1. The uploaded file is served from `'self'`, so CSP allows it. Serve user uploads from a separate domain, with `Content-Disposition: attachment` and `nosniff`.
2. `Content-Security-Policy: frame-ancestors 'none'` (and legacy `X-Frame-Options: DENY`).

</details>

## 6. Recall
Q: How does a CSP nonce block injected scripts?
A: Only script tags carrying the unpredictable per-response nonce run, and injected tags do not have it.

Q: What does X-Content-Type-Options: nosniff prevent?
A: The browser guessing a content type, such as running a file served as text as a script.

Q: Which CSP directive replaces X-Frame-Options?
A: frame-ancestors.

Q: How should you roll out a new CSP safely?
A: Deploy it as Content-Security-Policy-Report-Only first, fix reported violations, then enforce.
