@@ 1 | MODULE | Phase 5 — Authentication | Password hashing, MFA, sessions, JWT, OAuth 2.0 with PKCE, OpenID Connect and passkeys | MUST
# Phase 5: Authentication

Authentication answers "who is this?". It is where attackers aim first, because a stolen identity bypasses every authorization check behind it. Phase 4 showed how authentication fails (A07). This phase teaches how to build it correctly as a backend engineer.

The order follows the life of a login: store passwords safely, add a second factor, keep the user logged in with a session or a token, and validate tokens properly. Then you move to delegated and federated login with OAuth 2.0 and OpenID Connect, and finish with passkeys, the phishing-resistant replacement for passwords.

**BankLite's target design** after this phase: customers log in to `banklite-web` through an OpenID Connect provider with passkey or password + TOTP; `banklite-web` keeps a server-side session in Redis (no tokens in the browser); it calls `banklite-api` with short-lived access tokens that the API validates as an OAuth 2.0 resource server.

```mermaid
flowchart LR
    P["Password hashing"] --> M["MFA"]
    M --> S["Sessions"]
    S --> J["JWT validation"]
    J --> R["Refresh tokens and revocation"]
    R --> O["OAuth 2.0 + PKCE"]
    O --> C["OpenID Connect"]
    C --> K["Passkeys"]
```

@@ 2 | MODULE | Credentials and factors | Storing passwords and adding a second factor | MUST
# Credentials and factors

Two topics on the "proof" part of authentication. First, how to store passwords so that a database leak does not hand attackers every customer's password: slow, salted, memory-hard hashing with Argon2id or bcrypt. Second, multi-factor authentication: why it stops most account takeover, how TOTP works under the hood, and which factors resist phishing. You implement both for BankLite.

@@ 3 | TOPIC | Password Storage and Hashing | Why fast hashes fail and how to use Argon2id, bcrypt and Spring's DelegatingPasswordEncoder | MUST
# Password Storage and Hashing

## 1. In Simple Words
**Analogy: a paper shredder that takes ten minutes per page.** You never need to un-shred a password; you only need to check whether a new attempt produces the same shreds. A normal hash is a shredder that takes a microsecond, so a thief with your shredded pile can try billions of guesses per second. A password hash is a deliberately slow, memory-hungry shredder. One login barely notices the delay; a thief trying billions of guesses is stopped cold. A unique salt is like adding a random sticker to each page before shredding, so two people with the same password produce different shreds.

| Shredder | Password storage |
|---|---|
| Shredding (one-way) | Hashing, not encryption |
| Random sticker per page | Per-user salt |
| Ten minutes per page | Work factor (cost, memory, iterations) |
| Secret ingredient kept in the safe | Optional pepper stored outside the DB |

## 2. How It Works
**Why not SHA-256?** It is designed to be fast. GPUs compute billions of SHA-256 hashes per second, so most real passwords fall quickly to dictionary attacks. Unsalted hashes are also vulnerable to precomputed tables and reveal users who share a password.

**Password hashing algorithms** (OWASP Password Storage Cheat Sheet recommendations; verify current version):

| Algorithm | Notes | Example parameters |
|---|---|---|
| **Argon2id** | First choice; memory-hard, resists GPU/ASIC attacks | m = 19 MiB, t = 2, p = 1 (OWASP minimum) |
| **scrypt** | Memory-hard alternative | N = 2^17, r = 8, p = 1 |
| **bcrypt** | Widely available, good fallback | cost 10 or more; input limited to 72 bytes |
| **PBKDF2** | Use when FIPS compliance requires it | e.g. 600,000 iterations with HMAC-SHA-256 |

**Encoded hash strings** carry the algorithm, parameters and salt, so you can verify old hashes and upgrade parameters later:

```text
$argon2id$v=19$m=19456,t=2,p=1$<salt-base64>$<hash-base64>
$2a$12$<22-char-salt><31-char-hash>                     (bcrypt, cost 12)
```

**Tuning**: choose parameters so one hash takes very roughly tens to a few hundred milliseconds on your servers, and check that login concurrency does not exhaust CPU or memory. Rate limiting the login endpoint also protects your CPU.

**Upgrading**: on successful login, if the stored hash uses old parameters or an old algorithm, rehash the plaintext you just verified and save the new hash. For legacy fast hashes you can wrap them now (`argon2(sha1(password))`) and convert fully at next login.

**Pepper**: an extra secret (HMAC key) applied before hashing and stored in a secret manager, not the DB. It helps if only the database leaks, but adds key-management work. Optional.

## 3. Worked Example
**Spring Security** in `banklite-api`. `DelegatingPasswordEncoder` prefixes each hash with its algorithm ID, so you can migrate gradually:

```java
@Bean
PasswordEncoder passwordEncoder() {
    String idForEncode = "argon2";
    Map<String, PasswordEncoder> encoders = new HashMap<>();
    encoders.put("argon2", Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8());
    encoders.put("bcrypt", new BCryptPasswordEncoder(12));  // verify older hashes
    return new DelegatingPasswordEncoder(idForEncode, encoders);
}
```

(`Argon2PasswordEncoder` needs Bouncy Castle on the classpath.) Stored values look like `{argon2}$argon2id$v=19$...` or `{bcrypt}$2a$12$...`. Registering a user:

```java
String hash = passwordEncoder.encode(rawPassword);     // new random salt every time
customer.setPasswordHash(hash);
```

To upgrade on login, implement `UserDetailsPasswordService`; Spring's `DaoAuthenticationProvider` calls it when `upgradeEncoding(hash)` returns true.

**Node.js** in `banklite-web` with the `argon2` package:

```js
import argon2 from 'argon2';

const hash = await argon2.hash(password, {
  type: argon2.argon2id,
  memoryCost: 19456,   // KiB = 19 MiB
  timeCost: 2,
  parallelism: 1
});
const ok = await argon2.verify(hash, attempt);
if (ok && argon2.needsRehash(hash, { memoryCost: 19456, timeCost: 2 })) {
  await users.updateHash(userId, await argon2.hash(attempt, { type: argon2.argon2id, memoryCost: 19456, timeCost: 2 }));
}
```

Calling `encode`/`hash` twice on the same password gives two different strings (different salts); `matches`/`verify` reads the salt from the stored string.

## 4. Pitfalls
- **Fast hashes (MD5, SHA-1, SHA-256) even with salt.** Salt stops precomputation, not speed. Use a password hashing algorithm.
- **Encrypting passwords.** If the key leaks, all passwords leak. Hash instead.
- **bcrypt's 72-byte limit.** Longer inputs are truncated silently (or rejected by some libraries). Prefer Argon2id, or cap password length with a clear message.
- **Comparing hashes with `equals`.** Use the library's `matches`/`verify`, which handle parsing and constant-time comparison.
- **Very low limits on password length.** Allow at least 64 characters and all Unicode; check against breached-password lists instead of complexity rules.

## 5. Try It
1. A leaked BankLite legacy table has unsalted SHA-1 hashes. Describe a migration that protects everyone immediately.
2. Why do two users with the password `Summer2026!` have different bcrypt hashes?

<details><summary>Answer</summary>

1. Immediately replace each stored value with `argon2id(sha1hash)` and mark the record as "wrapped". At login compute `argon2id(sha1(password))` to verify, then store a direct `argon2id(password)` hash. Also force resets for accounts at high risk, since the old hashes were leaked.
2. Each hash uses a fresh random salt stored inside the hash string.

</details>

## 6. Recall
Q: Why is SHA-256 unsuitable for password storage?
A: It is fast, so attackers can test billions of guesses per second against leaked hashes.

Q: Which password hashing algorithm does OWASP recommend first?
A: Argon2id, with bcrypt or scrypt as alternatives and PBKDF2 where FIPS is required.

Q: What does a salt protect against?
A: Precomputed tables and identical hashes for identical passwords.

Q: What does Spring's DelegatingPasswordEncoder add?
A: An algorithm prefix per hash, so multiple algorithms can coexist and be upgraded gradually.

@@ 3 | TOPIC | Multi-Factor Authentication | Factor types, TOTP internals, phishing resistance and step-up authentication | MUST
# Multi-Factor Authentication

## 1. In Simple Words
**Analogy: a bank safe-deposit box.** To open your box you need your key *and* the bank's key, turned together. A thief who copies your key still cannot open it. MFA is the same: a password (something you know) plus something you have (a phone app, a security key) or something you are (a fingerprint that unlocks a device).

| Safe-deposit box | MFA |
|---|---|
| Your key | Password |
| Bank's key | One-time code, push approval, security key |
| Both keys turned together | Both factors checked in one login |
| Extra ID check to remove the whole box | Step-up authentication for risky actions |

MFA blocks the vast majority of automated account takeovers, because leaked passwords alone stop working.

## 2. How It Works
**Factors and their strength**

| Method | Factor | Phishing-resistant? | Notes |
|---|---|---|---|
| SMS / voice code | Have (phone number) | No | SIM swap and interception risk; better than nothing; restricted by NIST |
| Email code | Have (mailbox) | No | Only as recovery or low-risk step |
| TOTP app | Have (shared secret on device) | No | Code can be phished in real time |
| Push approval | Have (device) | Partly | Use number matching to stop "MFA fatigue" spam approvals |
| FIDO2 security key / passkey | Have (+ biometric/PIN) | **Yes** | Bound to the website origin (see *Passkeys and WebAuthn*) |

**TOTP (RFC 6238) internals**
1. At enrolment the server creates a random secret (e.g. 20 bytes), stores it encrypted, and shows it to the user as a QR code (`otpauth://totp/BankLite:alice?secret=BASE32...&issuer=BankLite`).
2. Both sides compute `counter = floor(unixTime / 30)`.
3. `HMAC-SHA1(secret, counter)` is truncated dynamically to a 31-bit number, then reduced mod 10^6 for 6 digits.
4. The server accepts the current step and usually one step either side for clock drift, and rejects reuse of a code already accepted.

**Implementation rules**
- Enforce MFA server-side on *every* login path; the session stays in an "MFA pending" state until the second factor passes.
- Rate-limit code attempts (6 digits = 1,000,000 combinations).
- Store TOTP secrets encrypted; they are as sensitive as passwords.
- Provide recovery codes (single use, hashed) and a careful, audited recovery process.
- **Step-up**: require re-authentication or a fresh factor for high-risk actions (new payee, large transfer, email change).

## 3. Worked Example
A minimal TOTP verifier in plain Java, checked against the RFC 6238 test key (in production, use a maintained library):

```java
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class Totp {
    static String code(byte[] secret, long unixSeconds) throws Exception {
        long counter = unixSeconds / 30;                         // 30-second time step
        byte[] msg = ByteBuffer.allocate(8).putLong(counter).array();
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(secret, "HmacSHA1"));
        byte[] h = mac.doFinal(msg);
        int offset = h[h.length - 1] & 0x0f;                     // dynamic truncation
        int bin = ((h[offset] & 0x7f) << 24) | ((h[offset + 1] & 0xff) << 16)
                | ((h[offset + 2] & 0xff) << 8) | (h[offset + 3] & 0xff);
        return String.format("%06d", bin % 1_000_000);
    }

    static boolean verify(byte[] secret, String submitted, long now) throws Exception {
        boolean ok = false;
        for (int step = -1; step <= 1; step++) {                 // allow one step of clock drift
            String expected = code(secret, now + step * 30L);
            ok |= MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                                        submitted.getBytes(StandardCharsets.US_ASCII));
        }
        return ok;
    }

    public static void main(String[] args) throws Exception {
        byte[] secret = "12345678901234567890".getBytes(StandardCharsets.US_ASCII); // RFC 6238 test key
        System.out.println(code(secret, 59));
        System.out.println(code(secret, 1111111109));
        System.out.println(verify(secret, "081804", 1111111109 + 30));
    }
}
```

Output (matches the last six digits of the RFC's 8-digit SHA-1 test values 94287082 and 07081804):

```text
287082
081804
true
```

The third line shows drift tolerance: a code from the previous 30-second step is still accepted. `MessageDigest.isEqual` compares in constant time. A real verifier also records the last accepted counter per user to block replay, and counts failed attempts.

## 4. Pitfalls
- **MFA only in the web UI.** If the mobile API or a legacy endpoint skips it, attackers use that path. Enforce in the authentication service.
- **Unlimited code attempts.** Six digits can be brute-forced without limits. Lock the MFA step after a few failures and alert.
- **Weak recovery that bypasses MFA.** "Lost your phone? Answer this question" undoes MFA. Use recovery codes and an audited support process.
- **Push without number matching.** Users approve spam prompts to make them stop. Require entering a number shown on the login screen.
- **Treating TOTP as phishing-proof.** A fake site can relay the code in real time. Offer passkeys for high-value users.

## 5. Try It
1. BankLite wants MFA only "when risky". Name three signals that should trigger step-up.
2. Why must the server remember the last accepted TOTP counter?

<details><summary>Answer</summary>

1. Adding a new payee, a transfer above a threshold, login from a new device or country, changing email or phone, or many recent failed logins.
2. To reject the same code being used twice within its validity window (replay by someone who saw it).

</details>

## 6. Recall
Q: Which MFA methods are phishing-resistant?
A: FIDO2/WebAuthn security keys and passkeys, because they are bound to the website's origin.

Q: How is a TOTP code computed?
A: HMAC-SHA1 of the shared secret and the current 30-second counter, dynamically truncated to 6 digits.

Q: What is step-up authentication?
A: Requiring a fresh or stronger factor before a high-risk action, even in an existing session.

Q: What is MFA fatigue and its mitigation?
A: Spamming push prompts until the user approves; mitigated by number matching and rate limits.

@@ 2 | MODULE | Staying logged in | Server-side sessions, JWT validation, refresh tokens and revocation | MUST
# Staying logged in

After login, the user must not re-authenticate on every click. There are two broad designs. A **server-side session** stores state on the server and gives the browser an opaque ID in a cookie. A **token** (usually a JWT) carries signed claims that any service can verify without a lookup. Each has strengths and failure modes. These three topics cover sessions, JWT validation (including when *not* to use JWT), and refresh tokens and revocation. BankLite ends up with a hybrid: sessions in the browser, short-lived JWTs between services.

@@ 3 | TOPIC | Server-Side Sessions | Session IDs, storage, timeouts, regeneration, logout and scaling with Redis | MUST
# Server-Side Sessions

## 1. In Simple Words
**Analogy: a coat-check ticket again, but now the cloakroom keeps a ledger.** The ticket (session ID) means nothing by itself; it is just a random number. The cloakroom's ledger (session store) says which coat belongs to which number, when it was handed in, and when the cloakroom closes. To end the arrangement, staff cross the number out of the ledger, and the ticket instantly becomes worthless.

| Cloakroom | Session |
|---|---|
| Random ticket number | Session ID in a cookie |
| Ledger | Session store (memory, Redis, JDBC) |
| "Cloakroom closes at midnight" | Absolute timeout |
| "Coats unclaimed for 30 minutes are moved" | Idle timeout |
| Crossing out the number | Server-side invalidation at logout |

The key property: the server is in control and can end a session at once.

## 2. How It Works
**Requirements for session IDs**
- At least 128 bits of entropy from a CSPRNG (frameworks do this; never build your own).
- Sent only in a cookie with `Secure`, `HttpOnly`, `SameSite`, ideally the `__Host-` prefix.
- Never in URLs (they leak through logs, Referer and browser history).

**Lifecycle**

| Event | Action |
|---|---|
| Login | Create a **new** session ID (prevents fixation) |
| Privilege change (MFA passed, role changed) | Rotate the session ID again |
| Each request | Update last-access time; check idle and absolute timeouts |
| Logout | Delete the session server-side and clear the cookie |
| Password change | Invalidate all the user's other sessions |
| Suspicious activity | Admin or user can revoke sessions ("log out all devices") |

**Timeouts for a banking app** (follow your regulator and risk assessment): idle around 5 to 15 minutes, absolute a few hours, with a re-login prompt.

**Scaling**: in-memory sessions break when you run several instances. Use a shared store (Spring Session with Redis or JDBC; `connect-redis` for Express). Protect the store: authentication, TLS, private network; it holds live credentials.

**Session data**: keep it small (user ID, auth time, MFA state, CSRF token). Re-check roles from the source of truth or keep them short-lived.

## 3. Worked Example
**Spring Session with Redis** for the BankLite admin console:

```properties
spring.session.redis.namespace=banklite:admin:session
server.servlet.session.timeout=15m
server.servlet.session.cookie.name=__Host-ADMINSESSION
server.servlet.session.cookie.secure=true
server.servlet.session.cookie.http-only=true
server.servlet.session.cookie.same-site=strict
```

```java
@Bean
SecurityFilterChain admin(HttpSecurity http) throws Exception {
    http
        .authorizeHttpRequests(a -> a.anyRequest().hasRole("SUPPORT"))
        .formLogin(Customizer.withDefaults())
        .sessionManagement(s -> s
            .sessionFixation(f -> f.changeSessionId())      // default, shown for clarity
            .maximumSessions(1))                             // one active session per admin
        .logout(l -> l
            .logoutUrl("/logout")
            .invalidateHttpSession(true)
            .deleteCookies("__Host-ADMINSESSION"));
    return http.build();
}
```

`maximumSessions` needs a `SessionRegistry`; with Spring Session, use its `SpringSessionBackedSessionRegistry` so the limit works across instances. Spring Session's default Redis repository handles idle expiry; enforce an absolute timeout by storing the login time in the session and checking it in a filter.

**Express** "log out everywhere" after a password change, using a per-user index in Redis:

```js
async function revokeAllSessions(userId) {
  const key = `user-sessions:${userId}`;
  const ids = await redis.sMembers(key);          // session IDs recorded at login
  if (ids.length) await redis.del(ids.map(id => `sess:${id}`));  // connect-redis default prefix
  await redis.del(key);
}
```

At login, after `req.session.regenerate`, the app adds `req.session.id` to `user-sessions:<userId>`.

## 4. Pitfalls
- **Not regenerating the ID at login.** Enables session fixation. Spring does it by default; in Express call `req.session.regenerate`.
- **Logout that only deletes the cookie.** The session stays valid on the server, and a stolen ID keeps working. Destroy it server-side.
- **Default in-memory stores in production.** Express's `MemoryStore` leaks memory and does not scale; Spring's in-memory sessions disappear on restart. Use Redis or JDBC.
- **No absolute timeout.** A session kept alive by an auto-refreshing page can last for days. Enforce a maximum lifetime.
- **Unprotected session store.** Anyone who reads Redis can hijack every session. Require authentication and keep it on a private network.

## 5. Try It
1. A customer reports their laptop was stolen while logged in. Which BankLite features help, and what must the backend do?
2. Why should a password change invalidate other sessions but keep the current one (after rotation)?

<details><summary>Answer</summary>

1. "Log out all devices" plus forced password change and MFA reset. The backend deletes every session for the user from the store and revokes refresh tokens.
2. Other sessions may belong to an attacker who knew the old password. The current user just proved knowledge of the old and new password, so their session can continue with a fresh ID.

</details>

## 6. Recall
Q: Why must the session ID change at login?
A: To prevent session fixation, where an attacker plants a known ID before the victim logs in.

Q: What is the main advantage of server-side sessions over self-contained tokens?
A: The server can revoke them instantly by deleting the stored session.

Q: Which two timeouts should a banking session have?
A: An idle timeout and an absolute maximum lifetime.

Q: Where should session IDs never appear?
A: In URLs, where they leak through logs, history and Referer headers.

@@ 3 | TOPIC | JWT Structure and Safe Validation | Claims, signatures, algorithm pinning, validation checklist and sessions vs JWT | MUST
# JWT Structure and Safe Validation

## 1. In Simple Words
**Analogy: a festival wristband with a hologram.** The wristband lists your ticket type and the dates, and the hologram proves the festival issued it. Any gate can check it without phoning the box office. But a wristband cannot be "cancelled" once on your arm, and anyone can *read* what it says. A JWT is that wristband: signed claims that any service can verify locally, readable by anyone, and valid until it expires.

| Wristband | JWT |
|---|---|
| Printed details | Payload claims (`sub`, `roles`, `exp`) |
| Hologram | Signature |
| Festival name | `iss` (issuer) |
| "Valid for Stage A" | `aud` (audience) |
| End date | `exp` (expiry) |
| Cannot cut it off remotely | Hard to revoke before expiry |

JWT gives *integrity* (signed), not *confidentiality*: the payload is Base64url, not encrypted.

## 2. How It Works
**Structure**: `header.payload.signature`, each part Base64url-encoded.

```json
{ "alg": "RS256", "typ": "JWT", "kid": "2026-11-key1" }
{ "iss": "https://id.banklite.example", "sub": "c0a8012e-...", "aud": "banklite-api",
  "exp": 1796040900, "iat": 1796040600, "scope": "accounts:read transfers:write" }
```

**Algorithms**: `HS256` uses one shared secret (anyone who can verify can also forge); `RS256`/`ES256`/`EdDSA` use a private key to sign and a public key to verify. For tokens consumed by several services, use asymmetric signing and publish public keys via a JWKS endpoint.

**Validation checklist** (every request):
1. Parse safely; reject tokens that are too large.
2. **Pin the algorithm(s)** you expect. Never accept `alg: none`. Never let the token header choose between HMAC and RSA (the classic "algorithm confusion" bug, where a public key is used as an HMAC secret).
3. Verify the signature with a key from your trusted issuer's JWKS (select by `kid`, cache, refresh on unknown `kid`).
4. Check `iss` equals your issuer and `aud` contains this service.
5. Check `exp` and `nbf` with small clock skew (e.g. 30–60 seconds).
6. Check token type if your issuer distinguishes access tokens from ID tokens.
7. Then authorize using scopes/roles from the token.

**Sessions vs JWT**

| | Server-side session | JWT access token |
|---|---|---|
| State | On server | In token |
| Revocation | Instant | Only at expiry (or with a denylist) |
| Scaling | Needs shared store | Stateless verification |
| Best for | Browser login | Service-to-service and API calls |
| Browser storage risk | HttpOnly cookie | If kept in `localStorage`, readable by XSS |

Many teams use JWTs as browser sessions and then rebuild revocation, rotation and storage. For browser apps, prefer a server-side session (or a backend-for-frontend that keeps tokens server-side); use JWTs for API-to-API calls.

## 3. Worked Example
**Spring Boot resource server** (`banklite-api`). Spring validates signature, `exp`/`nbf` and `iss` from configuration; add an audience check:

```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=https://id.banklite.example
spring.security.oauth2.resourceserver.jwt.audiences=banklite-api
spring.security.oauth2.resourceserver.jwt.jws-algorithms=RS256
```

```java
http.oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
    .authorizeHttpRequests(a -> a
        .requestMatchers(HttpMethod.POST, "/api/transfers").hasAuthority("SCOPE_transfers:write")
        .anyRequest().authenticated());
```

(The `audiences` property exists in Spring Boot 3.1+; verify current version.)

**Node.js** with the `jose` library:

```js
import { createRemoteJWKSet, jwtVerify } from 'jose';

const JWKS = createRemoteJWKSet(new URL('https://id.banklite.example/.well-known/jwks.json'));

export async function requireJwt(req, res, next) {
  const auth = req.get('Authorization') ?? '';
  const [scheme, token] = auth.split(' ');
  if (scheme !== 'Bearer' || !token) return res.sendStatus(401);
  try {
    const { payload } = await jwtVerify(token, JWKS, {
      issuer: 'https://id.banklite.example',
      audience: 'banklite-api',
      algorithms: ['RS256'],          // pinned: rejects none and HS256
      clockTolerance: 30
    });
    req.user = { id: payload.sub, scopes: String(payload.scope ?? '').split(' ') };
    next();
  } catch {
    res.sendStatus(401);
  }
}
```

**Vulnerable pattern** to recognize: calling a library's `decode()` (which only parses) instead of `verify()`, then trusting `payload.role`.

## 4. Pitfalls
- **Decoding instead of verifying.** `decode` does no signature check. Always verify.
- **Not pinning algorithms.** Letting the header choose enables `none` and algorithm-confusion attacks. Configure an explicit list.
- **Skipping audience checks.** A token issued for another service would be accepted. Validate `aud`.
- **Long-lived access tokens.** A stolen token works until `exp`. Keep access tokens short (minutes) and use refresh tokens.
- **Secrets or personal data in the payload.** Anyone holding the token can read it. Put only identifiers and authorization data in it.

## 5. Try It
1. A JWT header says `"alg": "HS256"` but your API expects RS256 with a public key. What must happen and why?
2. Why is a shared HS256 secret a poor choice when ten services verify tokens?

<details><summary>Answer</summary>

1. Reject it. If the library let the header pick HMAC, an attacker could sign a token using your *public* key as the HMAC secret, and it would verify.
2. Every service that can verify can also forge tokens, so compromising any one of ten services compromises all of them. With RS256/ES256 only the issuer holds the private key.

</details>

## 6. Recall
Q: Is a JWT payload encrypted?
A: No. A signed JWT is only Base64url-encoded; anyone can read the claims.

Q: Name five checks when validating a JWT.
A: Pinned algorithm, valid signature from a trusted key, correct issuer, correct audience, and unexpired exp/nbf.

Q: What is the algorithm-confusion attack?
A: Getting a verifier to treat an RSA public key as an HMAC secret because the token header chose HS256.

Q: When are server-side sessions preferable to JWTs?
A: For browser logins, where instant revocation and HttpOnly cookie storage matter more than stateless verification.

@@ 3 | TOPIC | Refresh Tokens, Rotation and Revocation | Short access tokens, refresh token rotation, reuse detection and logout | SHOULD
# Refresh Tokens, Rotation and Revocation

## 1. In Simple Words
**Analogy: a hotel day pass and the front-desk booking.** Your day pass (access token) opens doors but expires every evening. To get tomorrow's pass, you show your booking reference at the front desk (refresh token). The front desk checks the booking is still valid and that you have not been evicted. Each morning you get a new booking slip and the old one is shredded; if someone ever shows the shredded slip, the desk knows it was copied and cancels the whole stay.

| Hotel | Tokens |
|---|---|
| Day pass, checked at doors | Short-lived access token, verified locally |
| Booking reference at the desk | Refresh token, checked against the server |
| New slip each morning | Refresh token rotation |
| Someone shows an old slip | Reuse detection: revoke the token family |
| Eviction | Revocation at logout or password change |

## 2. How It Works
**Why two tokens?** Access tokens are verified without a database lookup, so they cannot be revoked quickly. Keeping them short (e.g. 5–15 minutes) bounds the damage of theft. Refresh tokens are long-lived but are only sent to the authorization server, which checks them against its store and can revoke them.

**Refresh token rules**
- Opaque random value (not necessarily a JWT), stored server-side as a hash, linked to user, client, device and a *family ID*.
- **Rotation**: each use returns a new refresh token and invalidates the old one.
- **Reuse detection**: if an already-used refresh token is presented, someone copied it. Revoke the whole family and require login.
- Absolute lifetime (e.g. 30 days) and idle lifetime.
- Bound to the client: confidential clients authenticate when refreshing; public clients may use sender-constraining (DPoP) where supported (verify current version).
- Never stored in `localStorage` for browser apps; keep them in the BFF or an HttpOnly cookie restricted to the refresh path.

**Revocation options for access tokens**

| Option | Cost | Use when |
|---|---|---|
| Short expiry only | None | Default |
| Denylist of token IDs (`jti`) until expiry | Lookup per request (cache) | Immediate logout needed for high-risk actions |
| Token introspection (RFC 7662) | Call to auth server | Opaque tokens; highly sensitive APIs |
| Per-user "tokens valid after" timestamp | One cached lookup | "Log out everywhere" |

## 3. Worked Example
Refresh-token rotation with reuse detection in BankLite's token service (Java, simplified):

```java
@Transactional
public TokenPair refresh(String presented, String clientId) {
    String hash = sha256Hex(presented);
    RefreshToken rt = refreshRepo.findByTokenHash(hash)
            .orElseThrow(InvalidGrantException::new);

    if (!rt.clientId().equals(clientId)) throw new InvalidGrantException();

    if (rt.usedAt() != null) {                          // already rotated: token was copied
        refreshRepo.revokeFamily(rt.familyId());
        securityEvents.publish("auth.refresh.reuse", rt.userId());
        throw new InvalidGrantException();
    }
    if (rt.isExpired(clock.instant()) || rt.revoked()) throw new InvalidGrantException();

    refreshRepo.markUsed(rt.id(), clock.instant());
    String newRefresh = randomToken();                  // 256-bit SecureRandom, base64url
    refreshRepo.save(RefreshToken.next(rt, sha256Hex(newRefresh), clock.instant()));
    String access = jwtIssuer.issue(rt.userId(), rt.scopes(), Duration.ofMinutes(10));
    return new TokenPair(access, newRefresh);
}
```

Flow when an attacker steals a refresh token:
1. Attacker uses it first: gets new tokens; the victim's copy is now "used".
2. Victim's app refreshes with its copy: reuse is detected, the family is revoked, both lose access, and an alert fires.
3. Victim logs in again (with MFA); the attacker's tokens are dead.

Without rotation, the attacker could refresh silently for 30 days.

**Logout**: revoke the refresh token family, clear the session/cookies, and, if needed, add the access token's `jti` to a denylist until its `exp`.

## 4. Pitfalls
- **Long-lived access tokens "to avoid refresh complexity".** A stolen one works for hours or days. Keep them short.
- **Storing refresh tokens in plaintext.** A DB leak hands out sessions. Store hashes.
- **No reuse detection.** Rotation without detection only shortens the window slightly. Revoke the family on reuse.
- **Race conditions in rotation.** Two parallel refreshes from the same app can look like reuse. Allow a very short grace period or serialize refreshes in the client.
- **Refresh tokens in browser JavaScript storage.** XSS can steal a long-lived credential. Keep them server-side.

## 5. Try It
1. Access tokens live 10 minutes. A customer clicks "log out" and a stolen access token keeps working. For how long, and how can BankLite shorten that?
2. Why is reuse detection described as "detecting theft after the fact"?

<details><summary>Answer</summary>

1. Up to 10 minutes. Add a `jti` denylist or a per-user "valid after" timestamp checked by the API (cached), or use introspection for sensitive endpoints like transfers.
2. It cannot stop the first use by the attacker; it notices when two parties hold the same token family and then cuts off both.

</details>

## 6. Recall
Q: Why keep access tokens short-lived?
A: They are verified without a lookup and hard to revoke, so short expiry limits the damage of theft.

Q: What is refresh token rotation?
A: Each refresh returns a new refresh token and invalidates the old one.

Q: What should happen when a used refresh token is presented again?
A: Revoke the entire token family, force re-login and raise a security event.

Q: How should refresh tokens be stored server-side?
A: As hashes, with user, client, family, expiry and usage metadata.

@@ 2 | MODULE | Delegated and federated login | OAuth 2.0, OpenID Connect and passkeys | MUST
# Delegated and federated login

OAuth 2.0 lets one application obtain limited access to an API on a user's behalf without seeing their password. OpenID Connect adds a standard way to learn who the user is, so a separate identity provider can handle login for many apps. Passkeys replace passwords altogether with origin-bound public-key credentials. These three topics explain the flows you are most likely to implement or configure as a backend engineer, the parameters that make them secure (PKCE, state, nonce, exact redirect URIs), and how BankLite uses them.

@@ 3 | TOPIC | OAuth 2.0 Authorization Code Flow with PKCE | Roles, the flow step by step, PKCE, state, redirect URI rules and deprecated grants | MUST
# OAuth 2.0 Authorization Code Flow with PKCE

## 1. In Simple Words
**Analogy: a valet key.** You give the parking valet a special key that starts the car and opens the driver's door, but not the boot or the glovebox. You never hand over your house keys. OAuth 2.0 issues valet keys (access tokens) with limited scopes, from an authorization server that the owner trusts, without sharing the owner's password with the app.

| Valet | OAuth 2.0 |
|---|---|
| Car owner | Resource owner (the user) |
| Valet company | Client (the app requesting access) |
| Key cabinet at the hotel desk | Authorization server |
| The car | Resource server (the API) |
| Valet key limits | Scopes |
| Desk asks the owner "allow this valet?" | Consent screen |

OAuth 2.0 is about **authorization** (delegated access). It does not by itself tell the app who the user is; that is OpenID Connect.

## 2. How It Works
**Authorization code flow with PKCE** (the recommended flow for web, mobile and SPA clients; OAuth 2.1 drafts make PKCE mandatory; verify current version):

```mermaid
sequenceDiagram
    participant U as Browser
    participant C as banklite-web (client)
    participant AS as Authorization server
    participant API as banklite-api
    U->>C: Click "Log in"
    C->>C: Create code_verifier, code_challenge, state
    C->>U: Redirect to AS /authorize
    U->>AS: response_type=code, client_id, redirect_uri, scope, state, code_challenge
    AS->>U: Login + consent
    AS->>U: Redirect to redirect_uri?code=...&state=...
    U->>C: Deliver code and state
    C->>C: Check state matches
    C->>AS: POST /token (code, code_verifier, client authentication)
    AS->>C: access_token (+ refresh_token, id_token)
    C->>API: Authorization: Bearer access_token
```

**Security parameters**

| Parameter | Purpose |
|---|---|
| `code_verifier` / `code_challenge` (PKCE) | The client sends `SHA-256(verifier)` up front and the verifier at the token step, so a stolen code is useless without the verifier |
| `state` | Random value tied to the user's session; stops CSRF on the redirect (login CSRF) |
| `redirect_uri` | Must exactly match a pre-registered URI; prevents codes being sent to attacker sites |
| `scope` | Least privilege: request only what you need |
| Client authentication | Confidential clients (server-side) authenticate with a secret or, better, `private_key_jwt`/mTLS |

**Grants to avoid**
- **Implicit grant** (tokens in the URL fragment): deprecated by the OAuth 2.0 Security BCP (RFC 9700). Use code + PKCE.
- **Resource owner password credentials** (app collects the password): deprecated; defeats the purpose.
- **Client credentials** is fine, but only for machine-to-machine calls with no user.

## 3. Worked Example
**PKCE values** in Node.js (what `banklite-web` creates before redirecting):

```js
import crypto from 'node:crypto';

const codeVerifier = crypto.randomBytes(32).toString('base64url');       // 43 chars
const codeChallenge = crypto.createHash('sha256').update(codeVerifier).digest('base64url');
const state = crypto.randomBytes(16).toString('base64url');

req.session.oauth = { codeVerifier, state };   // kept server-side, never sent to the browser
const url = new URL('https://id.banklite.example/authorize');
url.search = new URLSearchParams({
  response_type: 'code',
  client_id: 'banklite-web',
  redirect_uri: 'https://app.banklite.example/callback',
  scope: 'openid accounts:read transfers:write',
  state,
  code_challenge: codeChallenge,
  code_challenge_method: 'S256'
}).toString();
res.redirect(url.toString());
```

On `/callback`, the app compares `req.query.state` to the stored state, then posts `code`, `code_verifier`, `redirect_uri` and its client credentials to the token endpoint.

**Spring Boot** does all of this with `spring-boot-starter-oauth2-client`:

```properties
spring.security.oauth2.client.registration.banklite.client-id=banklite-admin
spring.security.oauth2.client.registration.banklite.client-secret=${ADMIN_CLIENT_SECRET}
spring.security.oauth2.client.registration.banklite.scope=openid,profile,admin.read
spring.security.oauth2.client.registration.banklite.authorization-grant-type=authorization_code
spring.security.oauth2.client.provider.banklite.issuer-uri=https://id.banklite.example
```

`http.oauth2Login(Customizer.withDefaults())` then handles state, redirects and the code exchange (Spring Security uses PKCE for public clients and can be configured to use it for confidential clients too; verify current version).

## 4. Pitfalls
- **Loose redirect URI matching.** Wildcards or prefix matching let attackers receive codes. Register exact URIs.
- **Skipping `state` (or nonce) checks.** Enables login CSRF, where the victim is logged into the attacker's account. Always verify.
- **Using OAuth access tokens as proof of login.** An access token is for the API; it says nothing reliable about who logged in to *your* app. Use OIDC ID tokens.
- **Tokens in the browser for convenience.** A backend-for-frontend that keeps tokens server-side removes XSS token theft.
- **Over-broad scopes.** Request only needed scopes; let the API enforce them.

## 5. Try It
1. An attacker intercepts the authorization code on a mobile device through a malicious app registered for the same URL scheme. Why can't they use it if PKCE is used?
2. Which grant should a nightly batch job use to call `banklite-api`?

<details><summary>Answer</summary>

1. The token endpoint requires the `code_verifier` whose hash matches the `code_challenge` sent earlier, and only the legitimate app holds the verifier.
2. Client credentials, with a narrowly scoped client and a short token lifetime.

</details>

## 6. Recall
Q: What problem does PKCE solve?
A: It binds the authorization code to the client that started the flow, so an intercepted code cannot be exchanged.

Q: What is the state parameter for?
A: It ties the callback to the user's session and prevents CSRF on the redirect.

Q: Which OAuth grants are deprecated?
A: The implicit grant and the resource owner password credentials grant.

Q: Does OAuth 2.0 authenticate users?
A: No. It delegates authorization; OpenID Connect adds authentication.

@@ 3 | TOPIC | OpenID Connect | ID tokens, the nonce, discovery, userinfo and validating login with an identity provider | SHOULD
# OpenID Connect

## 1. In Simple Words
**Analogy: a passport office stamp on your boarding pass.** OAuth gave the app a valet key to the API. OpenID Connect (OIDC) adds a signed statement from a trusted office: "this person is Alice, she proved it at 09:14 with a passkey". Your app trusts the statement because it trusts the office's stamp, so it never needs to check passwords itself.

| Travel | OIDC |
|---|---|
| Passport office | OpenID Provider (identity provider) |
| Airline relying on the passport | Relying party (your app) |
| Signed identity statement | ID token (a JWT) |
| "Issued to this airline" | `aud` = your client ID |
| One-time booking reference on the statement | `nonce` |
| Office address list | Discovery document |

## 2. How It Works
OIDC is a layer on OAuth 2.0. You add the `openid` scope to the authorization code flow and receive an **ID token** alongside the access token.

**ID token claims**

| Claim | Meaning |
|---|---|
| `iss` | Issuer URL of the provider |
| `sub` | Stable unique user ID at that issuer (use `iss`+`sub` as the account key, not email) |
| `aud` | Your client ID |
| `exp`, `iat` | Expiry and issue time |
| `nonce` | Echo of the random value your app sent; prevents replay |
| `auth_time` | When the user actually authenticated (for max-age/step-up checks) |
| `amr`, `acr` | How they authenticated (e.g. `mfa`, `hwk`) and the assurance level |

**Validating an ID token**: signature with the provider's JWKS, `iss` exact match, `aud` contains your client ID, `exp` not passed, `nonce` matches the one stored in the session, and `auth_time`/`acr` if you required fresh or strong authentication.

**Discovery**: `https://issuer/.well-known/openid-configuration` lists the authorize, token, userinfo and JWKS endpoints and supported algorithms. Libraries use it so you configure only the issuer.

**ID token vs access token**

| | ID token | Access token |
|---|---|---|
| Audience | Your client app | The API (resource server) |
| Purpose | Tells the app who logged in | Lets the app call an API |
| Send to APIs? | No | Yes |

**Other features**: the `userinfo` endpoint returns profile claims; `prompt=login` and `max_age` force re-authentication (useful for step-up); RP-initiated logout ends the provider session too.

## 3. Worked Example
BankLite's admin console uses OIDC login via Spring Security and requires MFA for staff:

```java
@Bean
SecurityFilterChain admin(HttpSecurity http) throws Exception {
    http
        .authorizeHttpRequests(a -> a
            .requestMatchers("/admin/**").access((auth, ctx) ->
                new AuthorizationDecision(hasMfa(auth.get())))
            .anyRequest().authenticated())
        .oauth2Login(Customizer.withDefaults());
    return http.build();
}

private static boolean hasMfa(Authentication a) {
    if (a.getPrincipal() instanceof OidcUser user) {
        List<String> amr = user.getIdToken().getClaimAsStringList("amr");
        return amr != null && amr.contains("mfa");
    }
    return false;                                     // fail closed for non-OIDC principals
}
```

Spring's OIDC support already validates the ID token's signature, issuer, audience, expiry and nonce. The custom rule adds a business requirement: staff must have authenticated with MFA. Values in `amr` depend on the provider (RFC 8176 defines common ones), so confirm what yours sends.

**Account linking rule**: when a customer logs in through OIDC, look up the local account by `(iss, sub)`. Do not link by email alone unless the provider asserts `email_verified: true` and you trust that provider, or an attacker who registers your customer's email at a weaker provider could take over the account.

## 4. Pitfalls
- **Using email as the identity key.** Emails change and may be unverified. Key on issuer plus subject.
- **Sending ID tokens to APIs.** APIs should accept access tokens with their own audience.
- **Skipping nonce validation in custom code.** It prevents token replay and injection. Libraries do it; hand-rolled code often forgets.
- **Trusting any issuer.** In multi-tenant setups, an allow list of issuers is required, or tokens from an attacker's tenant may be accepted.
- **Local logout only.** The provider session survives, so "log in" silently succeeds again. Use RP-initiated logout where appropriate.

## 5. Try It
1. What should BankLite use as the unique key for a customer who logs in with an external identity provider?
2. Why does an access token not prove to `banklite-web` who the user is?

<details><summary>Answer</summary>

1. The pair (`iss`, `sub`) from the validated ID token.
2. Its audience is the API, its format may be opaque to the client, and it may have been issued to a different client; only the ID token is addressed to the client and carries authentication details like nonce and auth_time.

</details>

## 6. Recall
Q: What does OpenID Connect add to OAuth 2.0?
A: Standardized authentication: the openid scope, an ID token describing who logged in and how, and discovery and userinfo endpoints.

Q: What does the nonce claim protect against?
A: Replay or injection of an ID token from another login.

Q: Which claims indicate how a user authenticated?
A: amr (methods used) and acr (assurance level), plus auth_time for when.

Q: Should an API accept ID tokens?
A: No. APIs should accept access tokens whose audience is that API.

@@ 3 | TOPIC | Passkeys and WebAuthn | Public-key login, origin binding, registration and authentication ceremonies | SHOULD
# Passkeys and WebAuthn

## 1. In Simple Words
**Analogy: a wax seal that only works on one door.** Imagine you own a unique signet ring. To get into your bank, the door shows you a random word; you press your ring into wax stamped with that word and the door checks the impression against a copy of your seal pattern it keeps. The ring never leaves your hand, and the impression is only accepted by *that* bank's door, so a fake door down the street gains nothing.

| Signet ring | Passkeys |
|---|---|
| Ring kept in your hand | Private key on the device or password manager |
| Seal pattern stored at the bank | Public key stored by the server |
| Random word on the door | Challenge |
| Pressing the ring | Signing the challenge after biometric/PIN unlock |
| Only the real bank's door accepts it | Origin binding (relying party ID) |

Passkeys are FIDO2/WebAuthn credentials. They are phishing-resistant and leave nothing useful to steal from the server.

## 2. How It Works
**Registration ceremony**
1. Server creates a random `challenge` and sends options: relying party ID (`rp.id`, e.g. `banklite.example`), user handle (random, not email), allowed algorithms (ES256, RS256), and whether a discoverable credential and user verification are required.
2. Browser calls `navigator.credentials.create()`; the authenticator creates a new key pair *for this RP ID only* and asks the user for biometric/PIN.
3. Browser returns the public key, credential ID and `clientDataJSON` (containing challenge and origin), plus attestation data.
4. Server verifies challenge, origin, RP ID hash and flags, then stores credential ID, public key, sign count and user ID.

**Authentication ceremony**
1. Server sends a new challenge (and optionally allowed credential IDs).
2. `navigator.credentials.get()`; the authenticator signs `authenticatorData + hash(clientDataJSON)` with the private key after user verification.
3. Server verifies signature with the stored public key, checks challenge, origin, RP ID hash, the user-verified flag and sign counter behaviour.

**Why it resists phishing**: the browser puts the real origin into `clientDataJSON` and authenticators only use a credential for its RP ID. A look-alike site `banklite-secure.example` cannot get a valid signature for `banklite.example`.

**Why server breaches matter less**: the server stores only public keys. Nothing in the database lets an attacker log in.

**Practicalities**
- *Synced* passkeys (in platform password managers) survive device loss; *device-bound* keys (security keys) offer higher assurance.
- Keep a recovery path (another passkey, recovery codes, verified support process) that is not weaker than the passkey itself.
- Use a maintained server library (e.g. `webauthn4j` or Yubico's `java-webauthn-server` for Java, `@simplewebauthn/server` for Node; verify current version). Spring Security 6.4+ includes passkey support (verify current version).

## 3. Worked Example
Server-side verification in `banklite-web` with `@simplewebauthn/server` (authentication step; API shape may differ between versions):

```js
import { verifyAuthenticationResponse } from '@simplewebauthn/server';

app.post('/webauthn/login/finish', async (req, res) => {
  const expectedChallenge = req.session.webauthnChallenge;   // created in /login/start
  delete req.session.webauthnChallenge;                      // single use
  const cred = await credentials.findById(req.body.id);       // stored at registration
  if (!cred || !expectedChallenge) return res.sendStatus(401);

  let verification;
  try {
    verification = await verifyAuthenticationResponse({
      response: req.body,
      expectedChallenge,
      expectedOrigin: 'https://app.banklite.example',
      expectedRPID: 'banklite.example',
      credential: { id: cred.id, publicKey: cred.publicKey, counter: cred.counter },
      requireUserVerification: true
    });
  } catch {
    return res.sendStatus(401);
  }
  if (!verification.verified) return res.sendStatus(401);

  await credentials.updateCounter(cred.id, verification.authenticationInfo.newCounter);
  req.session.regenerate(err => {
    if (err) return res.sendStatus(500);
    req.session.userId = cred.userId;
    req.session.amr = ['hwk', 'user'];   // record strong authentication for later step-up checks
    res.json({ ok: true });
  });
});
```

Every security check in the ceremony maps to one option: `expectedChallenge` (replay), `expectedOrigin` and `expectedRPID` (phishing), `requireUserVerification` (biometric/PIN, making it multi-factor), and the counter (cloned authenticator detection, though many synced passkeys always report 0).

## 4. Pitfalls
- **Reusing challenges.** A challenge must be random, stored server-side and used once. Otherwise signatures can be replayed.
- **Not checking origin and RP ID.** That throws away the phishing resistance. Let the library check, with exact values.
- **Weak fallback.** If "forgot passkey" means an SMS code, attackers target that. Make recovery at least as strong.
- **Using email as the user handle.** The handle is stored on authenticators; use a random ID to avoid leaking personal data.
- **Treating the sign counter as mandatory.** Synced passkeys often send 0. Treat a decreasing non-zero counter as suspicious, not 0 as an error.

## 5. Try It
1. A phishing site at `https://banklite-login.example` proxies everything to BankLite. Why does passkey login fail through it?
2. What does BankLite store per passkey?

<details><summary>Answer</summary>

1. The browser records the phishing origin in `clientDataJSON`, and the authenticator will not use the `banklite.example` credential for a different RP ID. The server's origin check fails.
2. Credential ID, public key, sign counter, user ID, transports and metadata such as creation date and a nickname. No secret that allows login.

</details>

## 6. Recall
Q: Why are passkeys phishing-resistant?
A: Credentials are bound to the relying party ID and the browser reports the real origin, so look-alike sites cannot obtain valid signatures.

Q: What does the server store for a passkey?
A: The public key, credential ID and metadata such as the sign counter; no secret.

Q: What is the purpose of the challenge in WebAuthn?
A: A fresh random value signed by the authenticator, which prevents replay of old responses.

Q: What makes passkey login multi-factor?
A: Possession of the device key plus user verification by biometric or PIN.
