@@ 1 | MODULE | Phase 7 — Cryptography for Developers | Hashing vs MAC vs encryption, AES-GCM, signatures, randomness, key management and what not to do | MUST
# Phase 7: Cryptography for Developers

You do not need to design ciphers to write secure software, but you must choose the right primitive, call it correctly and manage its keys. Almost all real-world crypto failures are of that kind: encryption where a hash was needed, a reused nonce, a key in Git, `Math.random()` for a token.

The phase is built around questions you face as a backend engineer:
- Do I need to hide this data, prove it was not changed, or prove who created it? (hashing, MAC, encryption, signatures)
- How do I encrypt a field correctly? (AES-GCM)
- When do I need public-key crypto? (signatures, key exchange, JWT signing)
- How do I make tokens nobody can guess? (CSPRNG)
- Where do keys live and how do they rotate? (KMS, envelope encryption)
- What should I never do? (the mistakes list)

All code uses the standard Java Cryptography Architecture (JCA) and Node's built-in `crypto` module, and every example was run to produce the output shown.

@@ 2 | MODULE | Primitives and how to use them | Hashes, MACs, symmetric and asymmetric encryption, signatures and randomness | MUST
# Primitives and how to use them

Four topics, one per family of tools. Start with the comparison topic, because picking the wrong family (hashing instead of encryption, encryption instead of a MAC) is the most common mistake. Then learn the two workhorses in detail: authenticated symmetric encryption with AES-GCM, and digital signatures with asymmetric keys. Finish with randomness, which every token, session ID, nonce and key depends on. BankLite uses each of these somewhere: password hashes, webhook MACs, encrypted national IDs, signed statements and reset tokens.

@@ 3 | TOPIC | Hashing, MACs and Encryption Compared | Which primitive gives which guarantee and how to choose | MUST
# Hashing, MACs and Encryption Compared

## 1. In Simple Words
**Analogy: three ways to protect a letter.**
- A **fingerprint** of the letter (hash): anyone can take it, it identifies the content uniquely, and you cannot rebuild the letter from it.
- A **wax seal with your family crest** (MAC): only people who own the crest stamp can make it, and it shows the letter was not changed. Your sibling has the same stamp, so the seal proves "someone from the family", not which one.
- A **locked box** (encryption): only someone with the key can read the letter.
- A **notarized signature** (digital signature, next topics): anyone can check it, but only you could have made it.

| Tool | Hides content? | Detects change? | Needs a key? | Proves who? |
|---|---|---|---|---|
| Hash (SHA-256) | No (one-way) | Yes, if the hash itself is trusted | No | No |
| MAC (HMAC-SHA256) | No | Yes | Shared secret | "Someone with the secret" |
| Encryption (AES-GCM) | Yes | Yes (AEAD modes) | Secret key | No |
| Signature (Ed25519, RSA-PSS) | No | Yes | Private key signs, public verifies | Yes, the private key holder |

## 2. How It Works
**Cryptographic hash** (SHA-256, SHA-3): fixed-size output, one-way, collision-resistant, and any change to the input changes the output completely. Uses: integrity checks of downloads (when the hash comes from a trusted place), content addressing, hashing high-entropy tokens before storage. **Not** for passwords (too fast; see *Password Storage and Hashing*). MD5 and SHA-1 are broken for collision resistance; do not use them for security.

**MAC** (HMAC-SHA256): a hash keyed with a secret. Without the key, nobody can compute a valid tag. Uses: webhook signatures, signed cookies, CSRF tokens bound to a session, API request signing. Verify with a **constant-time comparison**.

**Symmetric encryption** (AES-256-GCM, ChaCha20-Poly1305): the same key encrypts and decrypts. Modern AEAD modes provide confidentiality *and* integrity. Uses: field encryption, file encryption, TLS record protection.

**Asymmetric cryptography** (RSA, elliptic curves): key pairs. Used for signatures, key exchange and encrypting small values (like other keys) to a public key.

**Decision guide**

| Need | Use |
|---|---|
| Store passwords | Password hash (Argon2id, bcrypt) |
| Store a high-entropy token for lookup | SHA-256 of the token |
| Prove a webhook came from a partner who shares a secret | HMAC-SHA256 |
| Hide a field, decrypt later | AES-GCM with a KMS-managed key |
| Prove a document came from BankLite to anyone | Digital signature |
| Search on an encrypted field (exact match) | Store an HMAC of the value as a "blind index" next to the ciphertext |

## 3. Worked Example
**Hashes change completely on any change** (Python, first 16 hex chars shown):

```python
import hashlib
print(hashlib.sha256(b'transfer 100 to bob').hexdigest()[:16])
print(hashlib.sha256(b'transfer 100 to bob.').hexdigest()[:16])
```

```text
75b79cfda6fb3276
406591af83844ea4
```

One extra dot, an unrelated output. But a hash alone does not stop an attacker who can change both the message and the hash. That is why webhooks use a MAC.

**HMAC webhook verification** for BankLite's card-processor webhook (Node.js). The partner signs `timestamp.body` with a shared secret:

```js
import crypto from 'node:crypto';

function sign(secret, timestamp, rawBody) {
  return crypto.createHmac('sha256', secret).update(`${timestamp}.${rawBody}`).digest('hex');
}

function verify(secret, timestamp, rawBody, signatureHex, nowSeconds) {
  if (Math.abs(nowSeconds - Number(timestamp)) > 300) return false;       // 5-minute replay window
  const expected = Buffer.from(sign(secret, timestamp, rawBody), 'hex');
  const given = Buffer.from(signatureHex, 'hex');
  return given.length === expected.length && crypto.timingSafeEqual(given, expected);
}

const secret = 'whsec_demo_only';
const body = '{"cardId":"c_77","event":"card.frozen"}';
const ts = '1796040600';
const sig = sign(secret, ts, body);
console.log(sig.length);
console.log(verify(secret, ts, body, sig, 1796040650));
console.log(verify(secret, ts, body.replace('frozen', 'unfrozen'), sig, 1796040650));
console.log(verify(secret, ts, body, sig, 1796041600));
```

```text
64
true
false
false
```

Line by line: a hex HMAC-SHA256 is 64 characters; the genuine webhook verifies; a modified body fails; a replay 1,000 seconds later fails the time window. In Express, compute the MAC over the **raw** body bytes (`express.raw({ type: 'application/json' })` on that route), not over re-serialized JSON.

## 4. Pitfalls
- **Hashing to "protect" low-entropy data.** Hashed phone numbers or national IDs can be brute-forced by trying every possible value. Use a keyed HMAC (blind index) or encryption.
- **Comparing MACs with `==` or `equals`.** Early-exit comparison can leak timing. Use `crypto.timingSafeEqual` or `MessageDigest.isEqual`.
- **Encryption without integrity.** AES-CBC or CTR without a MAC lets attackers flip bits. Use AEAD (GCM, ChaCha20-Poly1305).
- **Using MD5/SHA-1 for security.** Both have practical collisions. Use SHA-256 or better.
- **MAC over parsed JSON.** Re-serialization changes bytes. Verify the raw body exactly as received.

## 5. Try It
1. Which primitive for each: (a) proving a downloaded JAR matches what the vendor published on their HTTPS site, (b) storing customers' email addresses so support can read them, (c) checking that a "remember me" cookie value was issued by BankLite?
2. Why does the webhook signature include a timestamp?

<details><summary>Answer</summary>

1. (a) Compare a SHA-256 hash from the vendor's trusted site (or better, verify the vendor's signature). (b) Encryption with AES-GCM if you need field-level protection (otherwise access control plus disk encryption). (c) A MAC (HMAC) over the value, or simply an opaque random token looked up server-side.
2. To prevent replay: a captured valid webhook cannot be resent later because the timestamp falls outside the allowed window, and changing the timestamp breaks the MAC.

</details>

## 6. Recall
Q: What does a MAC prove that a plain hash does not?
A: That the message was produced by someone holding the shared secret, so an attacker cannot change message and tag together.

Q: Why should MAC tags be compared in constant time?
A: Early-exit comparison leaks timing information that can help forge a valid tag.

Q: Why is a plain hash weak for protecting phone numbers?
A: The input space is small, so every possible number can be hashed and matched.

Q: What does AEAD stand for and why does it matter?
A: Authenticated encryption with associated data; it provides confidentiality and integrity together.

@@ 3 | TOPIC | Symmetric Encryption with AES-GCM | Keys, nonces, tags, associated data and a correct Java implementation | MUST
# Symmetric Encryption with AES-GCM

## 1. In Simple Words
**Analogy: a tamper-evident safe with a one-time combination wheel.** The key opens the safe (AES key). Each time you lock something away, you spin a fresh random starting position on the wheel (the nonce); reusing a position lets a thief compare two deposits. When the safe closes, it seals itself with a strip that tears if anyone forces it (the authentication tag). You can also write a label on the outside, not secret but glued to the seal so it cannot be swapped (associated data).

| Safe | AES-GCM |
|---|---|
| Key | 128- or 256-bit AES key |
| Fresh wheel position | 96-bit random nonce (IV), never reused with the same key |
| Tamper strip | 128-bit authentication tag |
| Label glued to the seal | Associated data (AAD), e.g. record ID |
| Contents | Ciphertext |

## 2. How It Works
**AES** is a block cipher; a **mode** turns it into a usable scheme. **GCM** (Galois/Counter Mode) encrypts with a counter stream and computes an authentication tag over the ciphertext and AAD. Decryption checks the tag first and fails if anything was modified.

**Rules for GCM**
1. **Key**: from a CSPRNG or a KMS, 256 bits is common. Never derive it from a password directly (if you must, use a KDF like Argon2/PBKDF2 with a salt).
2. **Nonce**: 12 bytes, unique for every encryption with the same key. Random nonces are fine up to a very large number of messages per key (NIST guidance limits random-nonce use to about 2^32 encryptions per key); rotate keys well before that.
3. **Tag**: keep the full 128 bits.
4. **AAD**: bind context, such as `customer:42`, so a ciphertext copied into another row fails to decrypt.
5. **Storage format**: `nonce || ciphertext || tag`, often Base64-encoded, plus a key ID so you know which key to use after rotation.

**Nonce reuse is catastrophic** in GCM: it reveals the XOR of the two plaintexts and lets attackers forge tags. That is why the nonce must come fresh from `SecureRandom` on every call.

**Mode comparison**

| Mode | Integrity? | Verdict |
|---|---|---|
| ECB | No, and reveals patterns | Never use |
| CBC | No (needs separate MAC) | Legacy; padding-oracle risk |
| CTR | No | Only with a MAC |
| GCM | Yes | Default choice |
| ChaCha20-Poly1305 | Yes | Good alternative, fast without AES hardware |

Note that `Cipher.getInstance("AES")` in Java defaults to `AES/ECB/PKCS5Padding`. Always name the full transformation.

## 3. Worked Example
BankLite's field encryptor for national ID numbers (Java 21, JCA only). In production the key comes from a KMS (see *Key Management and Envelope Encryption*); here it is generated locally to make the example runnable.

```java
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

public class FieldCrypto {
    private static final int NONCE_LEN = 12;      // 96-bit nonce, recommended for GCM
    private static final int TAG_BITS = 128;
    private static final SecureRandom RNG = new SecureRandom();
    private final SecretKey key;

    FieldCrypto(SecretKey key) { this.key = key; }

    String encrypt(String plaintext, String context) throws Exception {
        byte[] nonce = new byte[NONCE_LEN];
        RNG.nextBytes(nonce);                                         // fresh nonce every call
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
        c.updateAAD(context.getBytes(StandardCharsets.UTF_8));        // binds ciphertext to its row
        byte[] ct = c.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
        byte[] out = ByteBuffer.allocate(NONCE_LEN + ct.length).put(nonce).put(ct).array();
        return Base64.getEncoder().encodeToString(out);
    }

    String decrypt(String stored, String context) throws Exception {
        byte[] in = Base64.getDecoder().decode(stored);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, in, 0, NONCE_LEN));
        c.updateAAD(context.getBytes(StandardCharsets.UTF_8));
        byte[] pt = c.doFinal(in, NONCE_LEN, in.length - NONCE_LEN); // throws AEADBadTagException if tampered
        return new String(pt, StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws Exception {
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(256);
        FieldCrypto fc = new FieldCrypto(kg.generateKey());

        String a = fc.encrypt("AB123456C", "customer:42");
        String b = fc.encrypt("AB123456C", "customer:42");
        System.out.println("same plaintext, same ciphertext? " + a.equals(b));
        System.out.println("stored length: " + a.length());
        System.out.println("decrypted: " + fc.decrypt(a, "customer:42"));
        try {
            fc.decrypt(a, "customer:43");                              // copied to another row
        } catch (javax.crypto.AEADBadTagException e) {
            System.out.println("wrong context rejected: " + e.getClass().getSimpleName());
        }
    }
}
```

Output:

```text
same plaintext, same ciphertext? false
stored length: 52
decrypted: AB123456C
wrong context rejected: AEADBadTagException
```

Why each line: random nonces make equal plaintexts encrypt differently (hiding duplicates); 12 nonce + 9 plaintext + 16 tag = 37 bytes, which is 52 Base64 characters; the correct context decrypts; and the same ciphertext pasted into customer 43's row fails the tag check because the AAD differs. Because equal values encrypt differently, you cannot search with `WHERE national_id_enc = ?`; add an HMAC blind index column for exact-match lookups.

## 4. Pitfalls
- **`Cipher.getInstance("AES")`.** That is ECB in Java. Always use `"AES/GCM/NoPadding"`.
- **Static or counter nonces shared across instances.** Two servers using the same counter reuse nonces. Use random 12-byte nonces from `SecureRandom`.
- **Catching `AEADBadTagException` and continuing.** A failed tag means tampering or a wrong key. Treat it as an error, never return partial data.
- **No key ID in the stored value.** After rotation you will not know which key to use. Prefix a key version.
- **Encrypting everything "just in case".** Encrypted fields cannot be indexed, sorted or searched normally. Encrypt high-sensitivity fields and use access control and disk encryption for the rest.

## 5. Try It
1. Why does encrypting the same national ID twice give different ciphertexts, and why is that desirable?
2. Design the column layout for an encrypted, searchable `national_id` in BankLite.

<details><summary>Answer</summary>

1. Each encryption uses a fresh random nonce. Otherwise an attacker with database access could see which customers share a value or match ciphertexts against known ones.
2. `national_id_enc` (key version + nonce + ciphertext + tag, Base64) and `national_id_idx` (HMAC-SHA256 of the normalized value with a separate index key, hex), with a unique index on `national_id_idx`. Lookups compute the HMAC and query the index column.

</details>

## 6. Recall
Q: What happens if a GCM nonce is reused with the same key?
A: It leaks the relationship between plaintexts and allows tag forgery, breaking both confidentiality and integrity.

Q: What is associated data (AAD) in AES-GCM?
A: Data that is authenticated but not encrypted, such as a record ID, binding the ciphertext to its context.

Q: What does Java's Cipher.getInstance("AES") default to?
A: AES in ECB mode with PKCS5 padding, which must not be used.

Q: How can you search for an exact value in an encrypted column?
A: Store a keyed HMAC of the value as a blind index and query that column.

@@ 3 | TOPIC | Asymmetric Cryptography and Digital Signatures | Key pairs, RSA vs elliptic curves, signatures, key exchange and certificates | SHOULD
# Asymmetric Cryptography and Digital Signatures

## 1. In Simple Words
**Analogy: a padlock factory and a signet ring.**
- **Encryption**: you hand out open padlocks (public keys) to anyone. They can lock a box and send it, but only you hold the key (private key) that opens them.
- **Signatures**: you press your unique signet ring (private key) into wax; anyone with a picture of your seal (public key) can check the impression, but nobody else can make it.

| Analogy | Asymmetric crypto |
|---|---|
| Open padlocks handed out | Public key for encryption or key exchange |
| Your one key to all padlocks | Private key |
| Signet ring impression | Digital signature |
| Picture of the seal in the town hall | Public key in a certificate or JWKS |
| Town hall vouching for the picture | Certificate authority |

The point of asymmetric crypto: parties can verify or send secrets without ever sharing a secret first.

## 2. How It Works
**Uses**

| Use | How | BankLite example |
|---|---|---|
| Digital signatures | Sign with private key, verify with public key | Identity provider signs JWTs (RS256/ES256); BankLite signs PDF statements |
| Key exchange | (EC)DH derives a shared secret over a public channel | TLS handshakes |
| Encrypting small data to a recipient | Encrypt a random symmetric key with the recipient's public key (hybrid encryption) | Partner file exchange |
| Authentication | Prove possession of a private key | mTLS, passkeys, SSH |

**Algorithms** (verify current version of guidance, e.g. NIST and your platform):

| Algorithm | Notes |
|---|---|
| RSA | 2048-bit minimum, 3072+ for long-lived keys; use RSA-PSS for signatures and RSA-OAEP for encryption, not textbook RSA or PKCS#1 v1.5 encryption |
| ECDSA (P-256) | Smaller keys and signatures; needs a good random nonce per signature (libraries handle it) |
| Ed25519 | Modern, fast, deterministic signatures, hard to misuse; in the JDK since Java 15 |
| X25519 / ECDH | Key exchange |
| Post-quantum (ML-KEM, ML-DSA) | Standardized by NIST in 2024; being added to TLS and platforms (JDK 24 added ML-KEM and ML-DSA APIs); verify current version |

**Hybrid encryption**: asymmetric operations are slow and limited in size, so you encrypt data with a random AES key and encrypt only that key with the recipient's public key. TLS, PGP and KMS envelope encryption all follow this pattern.

**Trusting public keys**: a public key is only useful if you know whose it is. Certificates (signed by a CA), pinned keys in configuration, or a JWKS fetched over TLS from a known issuer provide that link.

## 3. Worked Example
BankLite signs monthly statement summaries so that customers and auditors can verify them later, using Ed25519 from the JDK:

```java
import java.nio.charset.StandardCharsets;
import java.security.*;

public class SignDemo {
    public static void main(String[] args) throws Exception {
        KeyPair kp = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();   // private key stays in the issuer
        byte[] statement = "account=7f3a;period=2026-10;closing=1520.40".getBytes(StandardCharsets.UTF_8);

        Signature signer = Signature.getInstance("Ed25519");
        signer.initSign(kp.getPrivate());
        signer.update(statement);
        byte[] sig = signer.sign();

        Signature verifier = Signature.getInstance("Ed25519");
        verifier.initVerify(kp.getPublic());                                       // anyone with the public key
        verifier.update(statement);
        System.out.println("signature bytes: " + sig.length);
        System.out.println("valid: " + verifier.verify(sig));

        byte[] tampered = "account=7f3a;period=2026-10;closing=9520.40".getBytes(StandardCharsets.UTF_8);
        verifier.initVerify(kp.getPublic());
        verifier.update(tampered);
        System.out.println("tampered valid: " + verifier.verify(sig));
    }
}
```

Output:

```text
signature bytes: 64
valid: true
tampered valid: false
```

Changing one digit of the closing balance invalidates the signature. In production the private key lives in a KMS or HSM that exposes a "sign" operation, so application code never sees the key bytes; the public key is published (for example in a JWKS document) so verifiers can fetch it.

**Contrast with HMAC**: with HMAC, the auditor would need the shared secret to verify, and then could forge statements too. Signatures separate "can verify" from "can create".

## 4. Pitfalls
- **Textbook RSA or PKCS#1 v1.5 encryption.** Vulnerable to padding-oracle attacks. Use RSA-OAEP, or better, use a library's hybrid encryption.
- **Encrypting large data with RSA directly.** It is limited in size and slow. Use hybrid encryption.
- **Trusting a public key from the same untrusted channel as the message.** An attacker can swap both. Anchor trust in a certificate, pinned key or trusted JWKS URL.
- **Private keys in the repository or container image.** Keep them in a KMS/HSM or secret manager, with rotation.
- **Ignoring algorithm agility.** Hard-coding one algorithm everywhere makes migration (for example to post-quantum) painful. Include key IDs and algorithm identifiers in formats.

## 5. Try It
1. Why does the identity provider sign JWTs with RS256 or ES256 instead of HS256 when ten BankLite services verify them?
2. A partner wants to send BankLite a 50 MB encrypted file. Outline the scheme.

<details><summary>Answer</summary>

1. With asymmetric signatures, services only need the public key, so a compromised service cannot forge tokens. With HS256 every verifier holds the signing secret.
2. The partner generates a random AES-256 key, encrypts the file with AES-GCM, encrypts the AES key with BankLite's RSA-OAEP or X25519-based public key, and sends both. BankLite decrypts the AES key with its private key (in a KMS/HSM) and then the file. Ideally the partner also signs the package.

</details>

## 6. Recall
Q: In digital signatures, which key signs and which verifies?
A: The private key signs; the public key verifies.

Q: What is hybrid encryption?
A: Encrypting data with a random symmetric key and encrypting that key with the recipient's public key.

Q: Why prefer Ed25519 for new signatures?
A: It is fast, has small keys and signatures, and its deterministic design is hard to misuse.

Q: How does a verifier know a public key really belongs to the issuer?
A: Through a trust anchor: a CA-signed certificate, a pinned key, or a JWKS fetched over TLS from a known issuer.

@@ 3 | TOPIC | Secure Randomness and Tokens | CSPRNGs, entropy, token formats, constant-time comparison and hashing tokens at rest | MUST
# Secure Randomness and Tokens

## 1. In Simple Words
**Analogy: lottery balls versus a magician's deck.** A real lottery machine produces numbers nobody can predict. A magician's "random" card comes from a stacked deck: it looks random, but someone who knows the trick predicts it. `java.util.Random` and `Math.random()` are the magician's deck: fine for games and simulations, predictable to an attacker who sees a few outputs. Security tokens need the lottery machine: a cryptographically secure random number generator (CSPRNG).

| Analogy | Code |
|---|---|
| Lottery machine | `SecureRandom`, `crypto.randomBytes`, `crypto.randomUUID` |
| Stacked deck | `Random`, `Math.random()`, timestamps, sequential IDs |
| Number of possible tickets | Entropy (bits) |
| Checking a ticket without revealing which digit is wrong | Constant-time comparison |

## 2. How It Works
**Where randomness is security-critical**: session IDs, CSRF tokens, password-reset and email-verification tokens, API keys, OAuth `state`, PKCE verifiers, WebAuthn challenges, nonces and IVs, cryptographic keys, salts.

**How much entropy?** At least 128 bits for anything an attacker might guess online or offline; 256 bits is common and cheap. 16 random bytes = 128 bits; 32 bytes = 256 bits.

**Sources**

| Platform | Use | Avoid |
|---|---|---|
| Java | `SecureRandom` (one shared instance is fine and thread-safe), `UUID.randomUUID()` (122 random bits from SecureRandom) | `Random`, `ThreadLocalRandom`, `Math.random()` for security |
| Node.js | `crypto.randomBytes(n)`, `crypto.randomUUID()`, `crypto.randomInt()` | `Math.random()` |
| Browser | `crypto.getRandomValues()` | `Math.random()` |

**Token formats**
- Encode random bytes as Base64url (URL- and header-safe) or hex.
- Add a recognizable prefix for API keys (`bl_live_...`) so secret scanners can detect leaks and support staff can identify the type.
- For short human-typed codes (6-digit OTPs), entropy is low, so security comes from **short expiry and strict attempt limits**, not from the code.

**Storing tokens**: store a SHA-256 hash of high-entropy tokens (reset tokens, API keys, refresh tokens). Lookup: hash the presented token and query by hash. A database leak then reveals nothing usable.

**Comparing secrets**: use constant-time comparison (`MessageDigest.isEqual`, `crypto.timingSafeEqual`) when comparing a presented secret to an expected value. When you look up by hash in the DB, the comparison is on hashes, which removes most timing risk.

## 3. Worked Example
**Vulnerable** API-key generation in `banklite-web`:

```js
// VULNERABLE: Math.random() is not cryptographically secure and has limited internal state
const apiKey = 'bl_' + Math.random().toString(36).slice(2);
```

**Fixed**: 256 random bits with a prefix, and only the hash stored.

```js
import crypto from 'node:crypto';

export function newApiKey() {
  const secret = crypto.randomBytes(32).toString('base64url');   // 43 characters, 256 bits
  const key = `bl_live_${secret}`;
  const hash = crypto.createHash('sha256').update(key).digest('hex');
  return { key, hash, last4: key.slice(-4) };   // show `key` once; store hash and last4
}

export async function findClientByApiKey(presented) {
  if (typeof presented !== 'string' || !presented.startsWith('bl_live_')) return null;
  const hash = crypto.createHash('sha256').update(presented).digest('hex');
  return apiClients.findByKeyHash(hash);        // indexed lookup by hash
}
```

**Java** equivalent for reset tokens:

```java
private static final SecureRandom RNG = new SecureRandom();

static String newToken() {
    byte[] b = new byte[32];
    RNG.nextBytes(b);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
}
```

The customer sees the API key once at creation, with `last4` shown afterwards so they can tell keys apart. If the database leaks, attackers get hashes of 256-bit values, which cannot be reversed.

## 4. Pitfalls
- **`Math.random()` or `java.util.Random` for tokens.** Their outputs can be predicted from observed values. Use the CSPRNG.
- **Timestamps or user IDs in tokens as the secret part.** They are guessable. Tokens must be random; put metadata in the database.
- **Storing API keys in plaintext.** A DB leak becomes an API compromise. Store hashes and show the key once.
- **Modulo bias for random codes.** `bytes[0] % 10` is not uniform. Use `crypto.randomInt(0, 1_000_000)` or `SecureRandom.nextInt(1_000_000)`.
- **Seeding SecureRandom with a fixed value.** On some providers that makes output deterministic. Let it self-seed.

## 5. Try It
1. How many bits of entropy does `crypto.randomBytes(16).toString('hex')` provide, and how long is the string?
2. Generate a 6-digit OTP correctly in Java and Node.

<details><summary>Answer</summary>

1. 128 bits; 32 hex characters (2 per byte).
2. Java: `String.format("%06d", secureRandom.nextInt(1_000_000))`. Node: `String(crypto.randomInt(0, 1_000_000)).padStart(6, '0')`. Pair it with a short expiry and attempt limits.

</details>

## 6. Recall
Q: Why is Math.random() unsuitable for security tokens?
A: It is not cryptographically secure; its outputs can be predicted from observed values.

Q: How much entropy should a security token have?
A: At least 128 bits; 256 bits is common.

Q: How should high-entropy tokens such as API keys be stored?
A: As SHA-256 hashes, looked up by hashing the presented token.

Q: What protects a low-entropy 6-digit code?
A: Short expiry and strict limits on attempts.

@@ 2 | MODULE | Keys and mistakes | Managing keys over their lifetime and the crypto mistakes to avoid | SHOULD
# Keys and mistakes

Strong algorithms are worthless if the key sits in `application.yml` in Git. These two topics cover the operational side of cryptography. Key management: where keys live (KMS, HSM, secret managers), envelope encryption, rotation and access control. Then a consolidated list of mistakes that keep showing up in code reviews and breach reports, each with its fix, which doubles as a crypto review checklist for BankLite.

@@ 3 | TOPIC | Key Management and Envelope Encryption | KMS, HSM, data keys, key hierarchy, rotation and access policies | SHOULD
# Key Management and Envelope Encryption

## 1. In Simple Words
**Analogy: a hotel's master key system.** Each room has its own key (data key). Room keys are kept in a key cabinet locked with the manager's master key (key encryption key). The master key never leaves the manager's safe (KMS/HSM); the manager unlocks the cabinet only for authorized staff, and every opening is logged. If one room key is lost, only that room is exposed; changing the master key does not require changing every room lock.

| Hotel | Key management |
|---|---|
| Room key | Data encryption key (DEK) |
| Cabinet of room keys, locked | DEKs stored encrypted ("wrapped") next to the data |
| Manager's master key | Key encryption key (KEK) / KMS key |
| Manager's safe | KMS or HSM, keys never exported |
| Logbook | KMS audit log (who decrypted what, when) |

## 2. How It Works
**Envelope encryption**
1. Ask the KMS to generate a data key. It returns the DEK in plaintext *and* the DEK encrypted under a KMS key.
2. Encrypt the data locally with the plaintext DEK (AES-GCM), then discard the plaintext DEK from memory.
3. Store the ciphertext and the encrypted DEK together.
4. To decrypt: send the encrypted DEK to the KMS (which checks IAM permissions and logs the call), get the plaintext DEK, decrypt locally.

Benefits: bulk data never goes to the KMS; the KMS key never leaves the KMS; access is controlled and audited centrally; rotating the KEK means re-wrapping small DEKs, not re-encrypting all data.

**Key hierarchy for BankLite**

| Key | Where | Purpose |
|---|---|---|
| KMS key `banklite/pii` | Cloud KMS (HSM-backed) | Wraps DEKs for PII field encryption |
| DEKs | Stored wrapped with records or per table/tenant | Encrypt fields with AES-GCM |
| HMAC index key | Secret manager | Blind index for searchable encrypted fields |
| JWT signing key | Identity provider / KMS sign API | Signs access tokens |
| TLS private keys | Certificate manager / ingress | TLS termination |

**Lifecycle**: generate (in KMS/HSM, never by hand), distribute (via IAM, not copies), use (least privilege: the statement service can decrypt only its own key), rotate (scheduled, e.g. yearly for KEKs, and immediately on suspicion), revoke/disable, destroy (with a waiting period). Keep old key versions available for decryption until data is re-encrypted.

**Access control**: separate who can *use* a key (app role: encrypt/decrypt) from who can *manage* it (security team: rotate, change policy, schedule deletion). Nobody needs both day to day.

**Where to keep keys** (from worst to best): source code < config files < environment variables < secret manager < KMS/HSM with non-exportable keys.

## 3. Worked Example
Envelope encryption flow in BankLite with a cloud KMS (pseudocode-level Java around a hypothetical `KmsClient` interface, since SDK calls differ by provider; verify current version of your SDK):

```java
public record EncryptedField(String keyId, byte[] wrappedDek, byte[] nonceAndCiphertext) {}

public interface KmsClient {
    DataKey generateDataKey(String kmsKeyId);              // returns plaintext + wrapped DEK
    byte[] decryptDataKey(String kmsKeyId, byte[] wrapped); // IAM-checked and audited
}
public record DataKey(byte[] plaintext, byte[] wrapped) {}

public EncryptedField encrypt(String value, String context) throws Exception {
    DataKey dk = kms.generateDataKey("banklite/pii");
    try {
        SecretKey dek = new SecretKeySpec(dk.plaintext(), "AES");
        byte[] blob = aesGcmEncrypt(dek, value.getBytes(StandardCharsets.UTF_8), context); // as in FieldCrypto
        return new EncryptedField("banklite/pii", dk.wrapped(), blob);
    } finally {
        Arrays.fill(dk.plaintext(), (byte) 0);               // best-effort wipe of plaintext key bytes
    }
}
```

Calling the KMS for every row is slow and costly, so real systems cache a DEK for a limited time or number of uses (the AWS Encryption SDK and Google Tink provide this, along with a standard message format). Prefer such a library over hand-rolled envelope code.

**Rotation scenario**: the security team rotates `banklite/pii` yearly. The KMS keeps old versions for decryption; new DEKs are wrapped with the new version. A background job re-wraps old DEKs (decrypt with old, encrypt with new): cheap, because only small DEKs change. If a DEK itself is suspected compromised, the affected records are re-encrypted with a new DEK.

## 4. Pitfalls
- **One key for everything.** A leak exposes all data and every use. Separate keys per purpose and per data domain.
- **Keys in environment variables visible in dumps.** Process listings, crash reports and `/actuator/env` can expose them. Prefer KMS with IAM-based access.
- **No rotation plan.** Rotation designed after a breach is slow and risky. Store key IDs with ciphertexts from day one.
- **Deleting old keys too early.** Data encrypted with them becomes unreadable forever. Disable first, wait, then destroy after re-encryption.
- **Same people can use and manage keys.** One compromised account then controls everything. Separate roles.

## 5. Try It
1. Why does envelope encryption make KEK rotation cheap?
2. BankLite's statement service needs to decrypt PII; the marketing analytics job does not. How do you enforce that with KMS?

<details><summary>Answer</summary>

1. Only the small wrapped DEKs must be re-encrypted under the new KEK; the bulk data, encrypted with the DEKs, stays as it is.
2. A KMS key policy (or IAM policy) that grants `Decrypt` on `banklite/pii` only to the statement service's role, not to the analytics job's role; KMS audit logs record every decrypt call.

</details>

## 6. Recall
Q: What is envelope encryption?
A: Encrypting data with a data key and encrypting that data key with a master key held in a KMS.

Q: Why should the KMS master key be non-exportable?
A: So it can never be copied out; every use goes through the KMS, which enforces access control and logs it.

Q: Which two roles should be separated for keys?
A: Key users (encrypt/decrypt) and key administrators (rotate, change policy, delete).

Q: What must you store alongside each ciphertext to support rotation?
A: A key identifier or version, plus the wrapped data key when using envelope encryption.

@@ 3 | TOPIC | Cryptography Mistakes to Avoid | A review checklist of common crypto bugs and their fixes | MUST
# Cryptography Mistakes to Avoid

## 1. In Simple Words
**Analogy: a pilot's list of known crash causes.** Aviation became safe by studying crashes and turning them into checklists: "check fuel", "do not take off with ice on the wings". Cryptography has its own crash list. Almost every crypto breach in application code is one of a small set of known mistakes. Learn the list, and you can review crypto code without being a cryptographer.

| Aviation | Crypto |
|---|---|
| Crash reports | Breach write-ups and CVEs |
| Pre-flight checklist | Crypto code review checklist |
| Certified aircraft parts | Vetted libraries and algorithms |
| Home-built engine | Custom crypto |

## 2. How It Works
**The checklist**

| # | Mistake | Fix |
|---|---|---|
| 1 | Inventing your own algorithm or protocol | Use standard algorithms through high-level libraries (JCA with care, Google Tink, libsodium, Node `crypto`) |
| 2 | Encoding mistaken for encryption (Base64, hex, XOR with a constant) | Real encryption with AES-GCM |
| 3 | Fast hashes for passwords | Argon2id/bcrypt/scrypt |
| 4 | ECB mode, or `Cipher.getInstance("AES")` | `AES/GCM/NoPadding` |
| 5 | Reused or predictable nonce/IV | Fresh random 12-byte nonce per encryption |
| 6 | Encryption without integrity (CBC/CTR alone) | AEAD; or encrypt-then-MAC with separate keys |
| 7 | Non-cryptographic randomness | `SecureRandom`, `crypto.randomBytes` |
| 8 | Hard-coded or committed keys | KMS/secret manager; secret scanning |
| 9 | Non-constant-time comparison of secrets | `MessageDigest.isEqual`, `crypto.timingSafeEqual` |
| 10 | Disabling TLS certificate validation | Proper truststores |
| 11 | Deprecated algorithms (MD5, SHA-1, DES, 3DES, RC4, RSA-1024) | SHA-256+, AES, RSA-2048+/ECC |
| 12 | Same key for multiple purposes (encrypt and MAC; prod and test) | Separate keys per purpose and environment (derive with HKDF if needed) |
| 13 | Accepting algorithm choice from input (JWT `alg`) | Pin algorithms server-side |
| 14 | Ignoring decryption/verification failures | Treat as errors; never fall back to unverified data |
| 15 | Passwords used directly as keys | KDF (Argon2id/PBKDF2) with salt, or better, KMS-generated keys |
| 16 | Logging secrets or plaintext of encrypted fields | Mask at the source |

**The meta-rule**: use the highest-level API that solves your problem. "Encrypt this field" should be one call into a vetted library (Tink's `Aead`, the AWS Encryption SDK) rather than you assembling cipher modes, nonces and formats.

**Crypto agility**: include algorithm and key identifiers in stored formats and tokens, so you can migrate (for example to post-quantum signatures) without a flag day.

## 3. Worked Example
A code review of BankLite's old "secure link" feature, which put an encrypted account ID in emailed URLs:

```java
// Found in review
private static final String KEY = "BankLiteSecret16";                       // #8 hard-coded key
String token(String accountId) throws Exception {
    Cipher c = Cipher.getInstance("AES");                                    // #4 ECB by default
    c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(KEY.getBytes(), "AES"));   // #15 password-like key
    return Base64.getEncoder().encodeToString(c.doFinal(accountId.getBytes()));
}
boolean check(String presented, String expected) {
    return presented.equals(expected);                                       // #9 timing (minor here)
}
```

Findings: hard-coded key in source (everyone with repo access, and anyone who decompiles the JAR, can forge links), ECB mode (equal IDs give equal tokens, no integrity), a human-chosen 16-character key, and no expiry.

**Fix**: the real requirement is "a link that proves BankLite issued it for this account and expires". That is not an encryption problem. Replace it with a random, single-use token stored server-side:

```java
String issueLink(UUID accountId) {
    String token = newToken();                                               // 256-bit SecureRandom
    linkRepo.save(new SecureLink(sha256Hex(token), accountId, Instant.now().plus(Duration.ofMinutes(30))));
    return "https://app.banklite.example/l/" + token;
}
```

Lookup by hash, check expiry, mark used. Simpler, revocable, and no key to manage. Many crypto bugs disappear when you ask "do I need crypto at all, or a random lookup token?"

## 4. Pitfalls
- **"It's internal, so weak crypto is fine."** Internal data leaks too, and weak code gets copied to public features. Apply the same standard.
- **Trusting a library's defaults blindly.** Some defaults are unsafe for historical reasons (Java's `"AES"` = ECB). Specify modes and parameters explicitly.
- **Copying crypto snippets from old answers online.** Many use ECB, MD5 or static IVs. Check against current guidance.
- **Assuming encryption gives authorization.** Being able to decrypt is not permission to act. Keep access checks.
- **Crypto where a simpler design works.** Opaque random tokens with server-side state avoid key management entirely.

## 5. Try It
1. Find three mistakes: `MessageDigest.getInstance("MD5").digest((password + "salt").getBytes())`.
2. A teammate wants to "encrypt" user IDs in URLs to stop IDOR. What do you tell them?

<details><summary>Answer</summary>

1. MD5 is broken and fast; a fast hash is wrong for passwords; the salt is a constant shared by all users. Use Argon2id with a per-user random salt via a password encoder.
2. Encrypting IDs only hides them; it does not authorize access, and encrypted IDs can still leak or be replayed. Fix IDOR with ownership checks; use UUIDs if you want non-guessable IDs.

</details>

## 6. Recall
Q: What is the meta-rule for using cryptography in applications?
A: Use the highest-level vetted library API that solves the problem instead of assembling primitives yourself.

Q: Why is using one key for both encryption and MAC a mistake?
A: Keys should be single-purpose; reuse across algorithms can enable attacks and widens the impact of a leak.

Q: What is crypto agility?
A: Designing formats with algorithm and key identifiers so algorithms can be replaced without breaking stored data.

Q: When should you replace crypto with a random server-side token?
A: When you only need an unguessable, revocable reference, such as a reset or share link.
