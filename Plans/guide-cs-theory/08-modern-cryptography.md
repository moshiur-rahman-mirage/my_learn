@@ 2 | MODULE | 2.7 Modern cryptography | Public-key ideas: Diffie-Hellman, RSA, and how hashes and signatures fit in |
Until the 1970s, two people needed to meet in advance to share a secret key. Public-key cryptography solved this: you can publish a key openly and still receive secrets. This lesson builds the tools (unique prime factorisation, the discrete logarithm, Euler's totient) and then assembles RSA, finishing with hashes and digital signatures. Guiding question: how can two strangers agree on a secret while an eavesdropper listens to everything?

@@ 3 | TOPIC | The Fundamental Theorem of Arithmetic | Factor numbers into primes uniquely | MUST
## 1. In Simple Words
Every Lego model is built from the same basic bricks, and every whole number greater than 1 is built by multiplying **prime bricks**. 360 is $2 \cdot 2 \cdot 2 \cdot 3 \cdot 3 \cdot 5$, and no other set of primes multiplies to 360. Primes are the atoms of the integers.

## 2. How It Works
**Fundamental theorem of arithmetic.** Every integer $n > 1$ can be written as a product of primes, and this factorisation is **unique** apart from the order of the factors.
$$360 = 2^3 \cdot 3^2 \cdot 5$$

Why uniqueness matters: it lets us talk about *the* prime factors of a number, compute gcds from factorisations, and define the totient function. For an RSA modulus $n = pq$, there is exactly one pair of primes $p, q$; whoever knows them can decrypt, and nobody else can find them quickly.

| Task | Using factorisations |
|---|---|
| gcd | take the smaller exponent of each prime |
| lcm | take the larger exponent |
| Number of divisors | multiply (exponent + 1) |

Example: $360 = 2^3 3^2 5^1$ has $(3+1)(2+1)(1+1) = 24$ divisors.

**The asymmetry.** Multiplying two primes is easy; recovering them from the product is hard:

| Direction | Task | Effort |
|---|---|---|
| Forward | $p \cdot q$ | a few operations (quadratic in the digit count) |
| Backward | factor $pq$ | best known methods are much slower than any polynomial (sub-exponential) |

This asymmetry is the foundation of RSA. (It is *believed* hard, not proved; quantum computers running Shor's algorithm would factor efficiently, which motivates post-quantum cryptography.)

## 3. Worked Example
Factor 360 by repeated division and use it for gcd(360, 84).

$84 = 2^2 \cdot 3 \cdot 7$. Common primes: 2 (min exponent 2), 3 (min exponent 1). $\gcd = 2^2 \cdot 3 = 12$.

```java
import java.util.ArrayList;
import java.util.List;

public class PrimeFactors {
    static List<Long> factor(long n) {
        List<Long> out = new ArrayList<>();
        for (long d = 2; d * d <= n; d++) {
            while (n % d == 0) { out.add(d); n /= d; }
        }
        if (n > 1) out.add(n);
        return out;
    }
    public static void main(String[] args) {
        System.out.println(factor(360));    // [2, 2, 2, 3, 3, 5]
        System.out.println(factor(84));     // [2, 2, 3, 7]
        System.out.println(factor(3233));   // [53, 61]
    }
}
```

## 4. Pitfalls
- **Counting 1 as a prime factor.** It is not prime.
- **Assuming factoring is easy because the loop is short.** Cost explodes with digits.
- **Thinking uniqueness holds in every number system.** It can fail in other rings; for integers it holds.
- **Ignoring repeated primes** when counting divisors.

## 5. Try It
Factor 1,001 and state how many divisors it has.

<details><summary>Answer</summary>
$1001 = 7 \cdot 11 \cdot 13$; $(1+1)^3 = 8$ divisors.
</details>

## 6. Recall
Q: What does the fundamental theorem of arithmetic say?
A: Every integer greater than 1 is a product of primes in exactly one way (ignoring order).

Q: Which direction is easy: multiplying primes or factoring their product?
A: Multiplying.

Q: Why does RSA rely on uniqueness?
A: The modulus $pq$ determines its two primes, which only the key owner knows.

@@ 3 | TOPIC | Public-Key Cryptography and the Discrete Logarithm Problem | Explain asymmetric keys and a one-way function built from modular exponentiation | MUST
## 1. In Simple Words
A **padlock** can be snapped shut by anyone, but only the key-holder can open it. Alice sends Bob an open padlock (her *public key*) and keeps the key (her *private key*). Anyone can lock a box with the padlock; only Alice can open it. No secret ever had to travel.

## 2. How It Works
| | Symmetric (AES) | Asymmetric (RSA, ECC) |
|---|---|---|
| Keys | one shared secret | public/private pair |
| Speed | very fast | much slower |
| Problem | sharing the key | trusting the public key |
| Use | bulk data | key exchange, signatures |

Real systems are **hybrid**: use public-key methods to agree on a symmetric key, then encrypt data with the fast symmetric cipher (this is what TLS does).

**One-way functions.** Public-key schemes need a function that is easy to compute but hard to reverse, unless you have a secret ("trapdoor").

**Discrete logarithm problem (DLP).** Pick a prime $p$ and a base $g$. Computing $y = g^x \bmod p$ is easy (fast exponentiation, $O(\log x)$ steps). Given $y$, $g$ and $p$, finding $x$ is the discrete logarithm, believed hard for large $p$.

| p = 23, g = 5 | |
|---|---|
| $x$ | 1, 2, 3, 4, 5, 6 |
| $5^x \bmod 23$ | 5, 2, 10, 4, 20, 8 |

Going right is trivial; given "8", finding "6" means searching. With a 2,000-bit prime, searching is hopeless.

**Time-complexity exploration.** Compare effort in the number of bits $b$:

| Task | Growth |
|---|---|
| Multiply two b-bit numbers | about $b^2$ |
| Modular exponentiation | about $b^3$ |
| Factor or discrete log (best classical) | sub-exponential, enormously larger |

Doubling the key size makes legitimate users do about 8 times more work but attackers vastly more.

## 3. Worked Example
Find $x$ with $5^x \equiv 8 \pmod{23}$ by brute force, and see why it will not scale.

```java
public class DiscreteLog {
    public static void main(String[] args) {
        long p = 23, g = 5, target = 8;
        long y = 1;
        for (long x = 1; x < p; x++) {
            y = y * g % p;
            if (y == target) { System.out.println("x = " + x); break; }  // x = 6
        }
    }
}
```
Brute force takes up to $p$ steps. For $p \approx 2^{2048}$ that is far beyond any computer. Smarter classical algorithms exist but remain infeasible at proper sizes. (Use a 2,048-bit or larger modulus, or elliptic curves; check current guidance, e.g. NIST, since recommendations change.)

## 4. Pitfalls
- **"Public key means insecure."** Only the private key must be secret.
- **Forgetting trust.** You must know a public key really belongs to Alice (certificates solve this).
- **Using small toy parameters** in production.
- **Thinking asymmetric replaces symmetric.** It complements it.

## 5. Try It
Using the table, solve $5^x \equiv 4 \pmod{23}$.

<details><summary>Answer</summary>
$x = 4$.
</details>

## 6. Recall
Q: What are the public and private keys?
A: The public key encrypts or verifies and is shared; the private key decrypts or signs and is kept secret.

Q: What is the discrete logarithm problem?
A: Given $g$, $p$ and $g^x \bmod p$, find $x$.

Q: Why use hybrid encryption?
A: Public-key operations are slow, so they only establish a fast symmetric key.

@@ 3 | TOPIC | Diffie-Hellman Key Exchange | Agree on a shared secret over a public channel | MUST
## 1. In Simple Words
Alice and Bob each pick a secret colour of paint and mix it with a public shared colour (yellow). They swap the mixtures in public, then each adds their *own* secret colour to the other's mixture. Both end with the same final colour (public + Alice's + Bob's) while an eavesdropper, who sees only the intermediate mixtures, cannot unmix paint to find it.

## 2. How It Works
Public parameters: a prime $p$ and a base $g$.
1. Alice picks secret $a$, sends $A = g^a \bmod p$.
2. Bob picks secret $b$, sends $B = g^b \bmod p$.
3. Alice computes $s = B^a \bmod p$. Bob computes $s = A^b \bmod p$.

Both equal $g^{ab} \bmod p$:
$$B^a = (g^b)^a = g^{ab} = (g^a)^b = A^b.$$

An eavesdropper sees $p, g, A, B$ and needs $g^{ab}$. That is the **Diffie-Hellman problem**, believed as hard as the discrete logarithm (computing $a$ from $A$).

| Step | Alice | Public channel | Bob |
|---|---|---|---|
| 1 | secret $a = 6$ | $p = 23, g = 5$ | secret $b = 15$ |
| 2 | $A = 5^6 \bmod 23 = 8$ | 8 → | |
| 3 | | ← 19 | $B = 5^{15} \bmod 23 = 19$ |
| 4 | $19^6 \bmod 23 = 2$ | | $8^{15} \bmod 23 = 2$ |

Shared secret: **2** (this becomes the key for a symmetric cipher).

**Weakness: man in the middle.** Plain DH does not authenticate. An attacker can sit between the two and run separate exchanges with each. Real protocols add signatures or certificates to confirm who is who.

## 3. Worked Example
```java
import java.math.BigInteger;
import java.security.SecureRandom;

public class DiffieHellman {
    public static void main(String[] args) {
        BigInteger p = BigInteger.valueOf(23), g = BigInteger.valueOf(5);
        BigInteger a = BigInteger.valueOf(6), b = BigInteger.valueOf(15);

        BigInteger A = g.modPow(a, p);          // 8
        BigInteger B = g.modPow(b, p);          // 19
        System.out.println(B.modPow(a, p));     // 2
        System.out.println(A.modPow(b, p));     // 2

        // Realistic sizes: use a large safe prime and random secrets
        SecureRandom rnd = new SecureRandom();
        BigInteger bigP = BigInteger.probablePrime(512, rnd);   // demo only; real DH uses standardised 2048+ bit groups
        BigInteger x = new BigInteger(256, rnd), y = new BigInteger(256, rnd);
        BigInteger s1 = g.modPow(y, bigP).modPow(x, bigP);
        BigInteger s2 = g.modPow(x, bigP).modPow(y, bigP);
        System.out.println(s1.equals(s2));      // true
    }
}
```

## 4. Pitfalls
- **No authentication.** Add signatures to defeat man-in-the-middle.
- **Small $p$ or a bad group.** Use standardised groups (2048+ bits) or elliptic-curve DH.
- **Reusing secrets $a$ or $b$** weakens forward secrecy; use fresh values per session.
- **Using the raw shared number as a key.** Derive keys with a key-derivation function.

## 5. Try It
With $p = 23$, $g = 5$, Alice's secret 4 and Bob's secret 3, find the shared secret.

<details><summary>Answer</summary>
$A = 5^4 \bmod 23 = 4$, $B = 5^3 \bmod 23 = 10$. Shared: $10^4 \bmod 23 = 18$ and $4^3 \bmod 23 = 64 - 46 = 18$. Secret 18.
</details>

## 6. Recall
Q: What is exchanged publicly in Diffie-Hellman?
A: $p$, $g$, and the values $g^a \bmod p$ and $g^b \bmod p$.

Q: What is the shared secret?
A: $g^{ab} \bmod p$.

Q: What attack does plain DH not stop?
A: A man-in-the-middle attack, since it has no authentication.

@@ 3 | TOPIC | Euler's Totient Function | Count numbers coprime to n and use Euler's theorem | MUST
## 1. In Simple Words
Imagine a circular track with $n$ marked posts. You start at post 0 and take steps of a fixed size $k$. If $k$ and $n$ share no common factor, you visit **every** post before returning. The number of step sizes that behave this way (coprime to $n$) is the **totient** $\varphi(n)$. It measures how many "well-behaved" numbers live mod $n$.

## 2. How It Works
$\varphi(n)$ is the number of integers in $1 \dots n$ that are coprime to $n$ (gcd 1).

| n | Coprime numbers | $\varphi(n)$ |
|---|---|---|
| 7 | 1, 2, 3, 4, 5, 6 | 6 |
| 12 | 1, 5, 7, 11 | 4 |
| 15 | 1, 2, 4, 7, 8, 11, 13, 14 | 8 |

**Rules:**
- For a prime $p$: $\varphi(p) = p - 1$.
- For a prime power: $\varphi(p^k) = p^k - p^{k-1}$.
- If $\gcd(m, n) = 1$: $\varphi(mn) = \varphi(m)\varphi(n)$.
- Hence for two distinct primes: $\varphi(pq) = (p-1)(q-1)$.

**Euler's theorem** (generalising Fermat): if $\gcd(a, n) = 1$ then
$$a^{\varphi(n)} \equiv 1 \pmod n.$$
For prime $n = p$, this is Fermat's little theorem. Check: $7^{8} \bmod 15 = 1$ since $\varphi(15) = 8$.

**Why RSA cares.** Computing $\varphi(pq) = (p-1)(q-1)$ is trivial if you know $p, q$, but computing $\varphi(n)$ from $n$ alone is as hard as factoring. That knowledge gap is the trapdoor.

## 3. Worked Example
$\varphi(55)$: $55 = 5 \cdot 11$, so $\varphi = 4 \cdot 10 = 40$. Brute-force count confirms 40.

```java
public class Totient {
    static long gcd(long a, long b) { return b == 0 ? a : gcd(b, a % b); }
    static long totientBrute(long n) {
        long count = 0;
        for (long k = 1; k <= n; k++) if (gcd(k, n) == 1) count++;
        return count;
    }
    public static void main(String[] args) {
        System.out.println(totientBrute(12));   // 4
        System.out.println(totientBrute(55));   // 40
        System.out.println((5 - 1) * (11 - 1)); // 40  (formula)
    }
}
```

## 4. Pitfalls
- **Using $\varphi(pq) = pq - 1$.** That is only true for a prime.
- **Applying multiplicativity to non-coprime factors.** $\varphi(4 \cdot 6) \neq \varphi(4)\varphi(6)$.
- **Forgetting the $\gcd(a, n) = 1$ condition** in Euler's theorem.
- **Confusing $\varphi$ with the prime counting function $\pi$.**

## 5. Try It
Compute $\varphi(35)$ and $\varphi(36)$.

<details><summary>Answer</summary>
$\varphi(35) = 4 \cdot 6 = 24$. $36 = 2^2 3^2$: $\varphi = (4-2)(9-3) = 12$.
</details>

## 6. Recall
Q: What does $\varphi(n)$ count?
A: The integers from 1 to n that are coprime to n.

Q: What is $\varphi(pq)$ for distinct primes p and q?
A: $(p-1)(q-1)$.

Q: What does Euler's theorem say?
A: If $\gcd(a, n) = 1$ then $a^{\varphi(n)} \equiv 1 \pmod n$.

@@ 3 | TOPIC | RSA Encryption | Generate keys, encrypt and decrypt, and see why it works | MUST
## 1. In Simple Words
RSA is a padlock built from a multiplication that is hard to undo. Everyone sees the public lock $(n, e)$, where $n$ is the product of two secret primes. Locking a message is raising it to a power mod $n$. Unlocking needs a matching power $d$, which you can only compute if you know $\varphi(n)$, which requires knowing the primes.

## 2. How It Works
**Key generation**
1. Choose two large distinct primes $p$ and $q$.
2. Compute $n = pq$ and $\varphi(n) = (p-1)(q-1)$.
3. Choose $e$ with $1 < e < \varphi(n)$ and $\gcd(e, \varphi(n)) = 1$ (a common choice is 65537).
4. Compute $d = e^{-1} \bmod \varphi(n)$ (extended Euclid).
5. **Public key:** $(n, e)$. **Private key:** $d$ (and $p, q$ kept secret or discarded).

**Encrypt** message $m$ (a number $0 \le m < n$): $c = m^e \bmod n$.
**Decrypt:** $m = c^d \bmod n$.

**Why it works.** Since $ed \equiv 1 \pmod{\varphi(n)}$, write $ed = 1 + k\varphi(n)$. Then
$$c^d = m^{ed} = m \cdot (m^{\varphi(n)})^k \equiv m \cdot 1^k = m \pmod n$$
by Euler's theorem (for $m$ coprime to $n$; the other case also works for $n = pq$).

**Security.** An attacker knows $n, e, c$. To find $d$ they need $\varphi(n)$, i.e. the factorisation of $n$. With $n$ of 2,048 bits or more, factoring is infeasible with known classical methods. Use at least 2,048 bits (check current recommendations).

**Practical notes:** raw ("textbook") RSA is insecure; real use adds random **padding** (OAEP) and encrypts only a short symmetric key. Keys come from a library, never hand-rolled.

| Step | Toy ($p=5$, $q=11$) | Classic ($p=61$, $q=53$) |
|---|---|---|
| $n$ | 55 | 3233 |
| $\varphi(n)$ | 40 | 3120 |
| $e$ | 3 | 17 |
| $d$ | 27 ($3\cdot27 = 81 \equiv 1$) | 2753 |
| message $m$ | 8 | 65 |
| $c = m^e \bmod n$ | $8^3 = 512 \equiv 17$ | 2790 |
| $m = c^d \bmod n$ | $17^{27} \bmod 55 = 8$ | 65 |

## 3. Worked Example
```java
import java.math.BigInteger;

public class Rsa {
    public static void main(String[] args) {
        BigInteger p = BigInteger.valueOf(61), q = BigInteger.valueOf(53);
        BigInteger n = p.multiply(q);                                     // 3233
        BigInteger phi = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE)); // 3120
        BigInteger e = BigInteger.valueOf(17);
        BigInteger d = e.modInverse(phi);                                 // 2753

        BigInteger m = BigInteger.valueOf(65);
        BigInteger c = m.modPow(e, n);                                    // 2790
        BigInteger back = c.modPow(d, n);                                 // 65
        System.out.println("n=" + n + " d=" + d + " c=" + c + " m=" + back);
    }
}
```
Output: `n=3233 d=2753 c=2790 m=65`.

## 4. Pitfalls
- **Message not smaller than $n$.** Encryption needs $m < n$; split or hybrid-encrypt.
- **Textbook RSA without padding.** Deterministic and malleable. Use OAEP.
- **Small $e$ with tiny messages** can be broken by taking an ordinary root. Padding fixes it.
- **Poorly chosen primes** (too close, reused, weak randomness) let attackers factor $n$.
- **Hand-rolling crypto.** Use vetted libraries (`KeyPairGenerator`, `Cipher`).

## 5. Try It
With $p = 3$, $q = 11$, $e = 7$, find $n$, $\varphi(n)$ and $d$.

<details><summary>Answer</summary>
$n = 33$, $\varphi = 20$. $7d \equiv 1 \pmod{20}$: $7 \cdot 3 = 21$, so $d = 3$.
</details>

## 6. Recall
Q: What is the RSA public key and private key?
A: Public: $(n, e)$; private: $d$, derived using the secret primes.

Q: What equations encrypt and decrypt?
A: $c = m^e \bmod n$ and $m = c^d \bmod n$.

Q: Why does RSA work?
A: $ed \equiv 1 \pmod{\varphi(n)}$ and Euler's theorem make $m^{ed} \equiv m$.

@@ 3 | TOPIC | Hash Functions and Digital Signatures | Check integrity with hashes and prove authorship with signatures | SHOULD
## 1. In Simple Words
A **hash** is a fingerprint: any file, however large, is squashed into a short fixed-size code, and even a tiny change to the file gives a completely different fingerprint. A **digital signature** is a hash that you stamp with your private key: anyone can check the stamp with your public key, but only you can create it.

## 2. How It Works
**Cryptographic hash function** $H$ properties:
1. **Deterministic**: same input, same output.
2. **Fixed size**: SHA-256 always outputs 256 bits.
3. **One-way**: cannot recover the input from the hash.
4. **Collision resistant**: cannot practically find two inputs with the same hash.
5. **Avalanche effect**: a tiny input change flips about half the output bits.

**Signature scheme (RSA style):**
1. Sign: compute $h = H(\text{message})$, then $s = h^d \bmod n$ using the **private** key.
2. Verify: compute $h' = s^e \bmod n$ with the **public** key and compare it with $H(\text{message})$.

This is RSA "in reverse": the private key operates first. If the message was altered, the hashes differ; if someone else signed, $s^e$ does not match.

| Goal | Tool |
|---|---|
| Detect changes | hash |
| Prove who sent it | signature |
| Hide contents | encryption |

Toy numbers ($n = 55, e = 3, d = 27$): hash value 12 → signature $12^{27} \bmod 55 = 23$; verification: $23^3 \bmod 55 = 12$ ✓.

Hashes (not plain SHA-256) are also used to store passwords; use a slow, salted password hash (bcrypt, Argon2, PBKDF2), not a bare fast hash.

## 3. Worked Example
```java
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.HexFormat;

public class HashSign {
    public static void main(String[] args) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        System.out.println(HexFormat.of().formatHex(md.digest("hello".getBytes(StandardCharsets.UTF_8))));
        // 2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824
        System.out.println(HexFormat.of().formatHex(md.digest("Hello".getBytes(StandardCharsets.UTF_8))));
        // 185f8db32271fe25f561a6fc938b2e264306ec304eda518007d1764826381969  (one letter changed)

        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair kp = kpg.generateKeyPair();

        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(kp.getPrivate());
        signer.update("pay 100 to Rahim".getBytes(StandardCharsets.UTF_8));
        byte[] sig = signer.sign();

        Signature verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(kp.getPublic());
        verifier.update("pay 100 to Rahim".getBytes(StandardCharsets.UTF_8));
        System.out.println(verifier.verify(sig));          // true
        verifier.initVerify(kp.getPublic());
        verifier.update("pay 900 to Rahim".getBytes(StandardCharsets.UTF_8));
        System.out.println(verifier.verify(sig));          // false (tampered)
    }
}
```

## 4. Pitfalls
- **Using MD5 or SHA-1** for security. Both have practical collision attacks. Use SHA-256 or better.
- **Treating a hash as encryption.** It hides nothing about guessable inputs.
- **Storing passwords with a single fast hash.** Add a salt and use a slow function.
- **Signing the raw message instead of its hash** is inefficient and unsafe. Sign the digest, as libraries do.

## 5. Try It
Why must a verifier use the *public* key and a signer the *private* key?

<details><summary>Answer</summary>
Only the private-key holder can produce a value that the public key will verify, so the signature proves the signer. Anyone can verify without being able to forge.
</details>

## 6. Recall
Q: What is the avalanche effect?
A: A tiny input change gives a completely different hash.

Q: What does a digital signature prove?
A: That the holder of the private key signed exactly this message.

Q: Which key signs and which verifies?
A: The private key signs; the public key verifies.
