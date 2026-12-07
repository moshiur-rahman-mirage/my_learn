@@ 1 | MODULE | Phase 2 — Cryptography | From the Caesar cipher to RSA: how secrets are hidden, broken and shared |
Cryptography is the science of keeping messages secret, authentic and unaltered. This phase follows its history. We start with ancient ciphers that fall to simple counting, move to the unbreakable one-time pad and why it is impractical, then build the mathematics (modular arithmetic, primes, randomness) that powers modern public-key systems such as Diffie-Hellman and RSA.

The central theme: **security comes from problems that are easy in one direction and hard in the other**, like multiplying two primes versus factoring their product. That links straight back to the P versus NP idea in the algorithms phase.

**Path:** 2.1 Ancient cryptography, 2.2 Ciphers, 2.3 Challenge, 2.4 Modular arithmetic, 2.5 Primality tests, 2.6 Randomized algorithms, 2.7 Modern cryptography.

@@ 2 | MODULE | 2.1 Ancient cryptography | Classical ciphers and the first ways to break them |
These are the ciphers of Roman generals, medieval clerks and wartime machines. They are simple enough to do by hand, and each one teaches a lesson about what makes a cipher strong or weak. Guiding question: what clue does a message leak even when its letters are scrambled?

@@ 3 | TOPIC | What Is Cryptography and the Caesar Cipher | Define cryptography and encrypt with a shift | MUST
## 1. In Simple Words
Imagine passing a note in class. You do not want the teacher to read it, so you and your friend agree on a rule: "move every letter three places forward in the alphabet". Anyone who finds the note sees nonsense, but your friend, who knows the rule, can undo it. The rule is the **cipher**; the amount "three" is the **key**.

Julius Caesar reportedly used exactly this trick for military messages.

## 2. How It Works
**Vocabulary**

| Term | Meaning |
|---|---|
| Plaintext | the original readable message |
| Ciphertext | the scrambled message |
| Encryption | plaintext → ciphertext |
| Decryption | ciphertext → plaintext |
| Key | the secret that controls the scrambling |
| Cipher | the algorithm that does the scrambling |

Goals of cryptography: **confidentiality** (only intended readers understand), **integrity** (no undetected changes), **authenticity** (you know who sent it).

**Caesar cipher.** Number the letters A=0, B=1, ..., Z=25. To encrypt with key $k$:
$$C = (P + k) \bmod 26,\qquad P = (C - k) \bmod 26$$
Shifting past Z wraps around to A. That wrap-around is modular arithmetic (explored later).

**Weakness.** There are only 25 useful keys. An attacker can try every one (**brute force**) in seconds. A good cipher must resist this: the number of possible keys must be astronomically large.

**Kerckhoffs's principle:** assume the enemy knows the cipher; security must rest only on the key.

## 3. Worked Example
Encrypt `HELLO` with key 3: H(7)→10=K, E(4)→7=H, L(11)→14=O, L→O, O(14)→17=R. Result `KHOOR`.

```java
public class Caesar {
    static String shift(String text, int k) {
        StringBuilder sb = new StringBuilder();
        for (char ch : text.toCharArray()) {
            if (ch >= 'A' && ch <= 'Z') {
                int v = ((ch - 'A') + k) % 26;
                if (v < 0) v += 26;             // handle negative keys
                sb.append((char) ('A' + v));
            } else {
                sb.append(ch);                   // keep spaces and punctuation
            }
        }
        return sb.toString();
    }
    public static void main(String[] args) {
        String c = shift("HELLO", 3);
        System.out.println(c);                  // KHOOR
        System.out.println(shift(c, -3));       // HELLO
        for (int k = 1; k <= 25; k++)            // brute force
            System.out.println(k + ": " + shift("KHOOR", -k));
    }
}
```

## 4. Pitfalls
- **Negative remainders.** In Java `-1 % 26` is `-1`. Add 26 if the result is negative.
- **Confusing cipher and code.** A cipher changes letters by rule; a code replaces words with other words (next topic).
- **Believing secrecy of the method is security.** Kerckhoffs: only the key should be secret.
- **Encrypting lower-case letters with an upper-case-only routine.** Normalise first.

## 5. Try It
Decrypt `URYYB` by brute force. (Hint: it is a common greeting.)

<details><summary>Answer</summary>
Shift back 13: `HELLO` (this is ROT13).
</details>

## 6. Recall
Q: What is the formula for the Caesar cipher?
A: $C = (P + k) \bmod 26$.

Q: Why is the Caesar cipher weak?
A: Only 25 possible keys, so brute force is trivial.

Q: What is Kerckhoffs's principle?
A: A system should stay secure even if everything except the key is public.

@@ 3 | TOPIC | Frequency Analysis | Break substitution ciphers by counting letters | MUST
## 1. In Simple Words
Imagine a Scrabble bag. In English, some letters are plentiful (E, T, A) and some rare (Z, Q). If someone scrambles a long message by swapping each letter for another *consistently*, the plentiful letters still look plentiful in the scramble. The most common letter in the ciphertext probably stands for E. The message leaks its own **fingerprint**.

## 2. How It Works
In English text, approximate letter frequencies (typical values; they vary by text):

| Letter | E | T | A | O | I | N | ... | Q | Z |
|---|---|---|---|---|---|---|---|---|---|
| Frequency | ~12.7% | ~9.1% | ~8.2% | ~7.5% | ~7.0% | ~6.7% | | ~0.1% | ~0.07% |

A **substitution cipher** replaces each letter by another using a fixed mapping. Caesar is a special case (a shift). Substitution changes *which* letter is used but not *how often*, so the frequency pattern survives.

Attack steps:
1. Count how often each ciphertext letter appears.
2. Match the most frequent to E, next to T, A, and so on.
3. For a Caesar cipher, one match is enough: the shift is `(cipher letter) - E`.
4. Use common words ("THE", "AND") and double letters to refine.

This needs enough text: a short message may not follow the averages. **Frequency stability** means that the pattern holds more reliably as the text gets longer.

A *general* substitution cipher has $26! \approx 4\times10^{26}$ keys, too many for brute force, but frequency analysis still breaks it. Lesson: a huge key space is necessary but not sufficient.

## 3. Worked Example
Ciphertext (shift unknown): `TLLATLHAAOLVSKIYPKNLHAUVVU`. Count letters: L appears 5 times, A 4 times, V 3 times. The most frequent letter L probably stands for E. L(11) − E(4) = 7, so the key is 7. Decrypting with shift −7 gives `MEETMEATTHEOLDBRIDGEATNOON`, i.e. "meet me at the old bridge at noon".

```java
public class FreqAttack {
    static int guessShift(String cipher) {
        int[] counts = new int[26];
        for (char ch : cipher.toCharArray())
            if (ch >= 'A' && ch <= 'Z') counts[ch - 'A']++;
        int best = 0;
        for (int i = 1; i < 26; i++) if (counts[i] > counts[best]) best = i;
        return (best - ('E' - 'A') + 26) % 26;   // assume the top letter is E
    }
    public static void main(String[] args) {
        String c = "TLLATLHAAOLVSKIYPKNLHAUVVU";
        System.out.println(guessShift(c));        // 7
    }
}
```

## 4. Pitfalls
- **Short messages.** With 20 letters, E may not be the top letter. Try the next candidates.
- **Assuming the language is English.** Frequencies differ per language.
- **Ignoring word structure.** Patterns such as "THE" confirm guesses quickly.
- **Thinking a bigger key space defeats this.** The leak is in the *statistics*, not in the key size.

## 5. Try It
A ciphertext's most common letter is X. Assuming it stands for E, what Caesar shift was used?

<details><summary>Answer</summary>
X(23) − E(4) = 19.
</details>

## 6. Recall
Q: What is frequency analysis?
A: Counting letter occurrences to map ciphertext letters back to likely plaintext letters.

Q: Why does a substitution cipher leak information?
A: It keeps each letter's frequency pattern, only changing the letters' names.

Q: Is a large key space alone enough for security?
A: No; statistical leaks can break the cipher anyway.

@@ 3 | TOPIC | Polyalphabetic Cipher (Vigenere) | Use a repeating keyword to flatten letter frequencies | SHOULD
## 1. In Simple Words
A Caesar cipher is a single combination lock dial turned to one fixed number. A **polyalphabetic** cipher uses *several* dials in rotation: the first letter uses shift A, the next shift B, the next shift C, and then it cycles. Because the same plaintext letter can encrypt into different ciphertext letters, the letter counts no longer reveal E.

## 2. How It Works
The **Vigenère cipher** uses a keyword such as `LEMON`. Convert each key letter to a number (L = 11, E = 4, M = 12, O = 14, N = 13) and use it as the shift for the corresponding plaintext letter, repeating the key:
$$C_i = (P_i + K_{i \bmod m}) \bmod 26$$
where $m$ is the key length.

| Plain | A | T | T | A | C | K | A | T | D | A | W | N |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Key | L | E | M | O | N | L | E | M | O | N | L | E |
| Cipher | L | X | F | O | P | V | E | F | R | N | H | R |

Note the two T's in "ATTACK" become X and F, and the A's become L, O, E, N.

**Strength:** frequency analysis on the whole text fails, as the counts are flattened.

**Weakness:** if the key length $m$ is found, the text splits into $m$ separate Caesar ciphers, each breakable by frequency analysis. Repeated patterns in the ciphertext reveal the key length (the Kasiski method). Vigenère was considered "unbreakable" for about 300 years until this was published in the 19th century.

## 3. Worked Example
```java
public class Vigenere {
    static String crypt(String text, String key, boolean encrypt) {
        StringBuilder sb = new StringBuilder();
        int j = 0;
        for (char ch : text.toCharArray()) {
            int k = key.charAt(j % key.length()) - 'A';
            if (!encrypt) k = -k;
            int v = ((ch - 'A') + k + 26) % 26;
            sb.append((char) ('A' + v));
            j++;
        }
        return sb.toString();
    }
    public static void main(String[] args) {
        String c = crypt("ATTACKATDAWN", "LEMON", true);
        System.out.println(c);                              // LXFOPVEFRNHR
        System.out.println(crypt(c, "LEMON", false));       // ATTACKATDAWN
    }
}
```
The key alone is the secret; the cipher's code can be public.

## 4. Pitfalls
- **Short keys.** A 3-letter key gives only 3 Caesar ciphers, easy to break.
- **Reusing the same key on many messages** leaks repeated patterns.
- **Keys with repeated words** ("AAAA") degrade to Caesar.
- **Treating "polyalphabetic" as "unbreakable."** It is not; only the one-time pad earns that word.

## 5. Try It
Encrypt `HI` with key `AB`.

<details><summary>Answer</summary>
H + A(0) = H; I + B(1) = J. Result `HJ`.
</details>

## 6. Recall
Q: What makes Vigenère stronger than Caesar?
A: The same plaintext letter can map to different ciphertext letters, flattening frequencies.

Q: How is Vigenère usually broken?
A: Find the key length, then solve each position as a Caesar cipher.

Q: What is the key in `LEMON` terms?
A: The repeating shifts 11, 4, 12, 14, 13.

@@ 3 | TOPIC | The One-Time Pad and Perfect Secrecy | Explain why a random key as long as the message is unbreakable | MUST
## 1. In Simple Words
Suppose your key is a book of random shifts, one fresh shift for *every single letter*, and you tear out and burn each page after use. An eavesdropper who sees the ciphertext cannot tell whether it hides "ATTACK" or "RETREAT" of the same length, because for every guess there is *some* key that would fit.

## 2. How It Works
**One-time pad (OTP)** conditions:
1. The key is **truly random**.
2. The key is **as long as the message**.
3. The key is **used only once**.
4. The key is kept **secret**.

Encryption is Vigenère with a random key as long as the message: $C_i = (P_i + K_i) \bmod 26$.

**Perfect secrecy** means that seeing the ciphertext tells you *nothing* about the plaintext: the probability of each message after seeing $C$ is the same as before. Claude Shannon proved the OTP achieves it (and that any perfectly secret cipher needs a key at least as long as the message).

Why does it work? For a given ciphertext, every plaintext of the same length is possible, each with a matching key. Key `VCX` turns `CAT` into `XCQ`; key `UOK` turns `DOG` into the *same* `XCQ`. The attacker cannot decide which pair is real.

| Property | OTP |
|---|---|
| Security | perfect if rules are followed |
| Key size | = message size |
| Key distribution | must be shared securely in advance |
| Reuse | catastrophic |

**Why we do not use it everywhere:** sharing a key as long as every message is as hard as sharing the message. Used in special situations (high-value diplomatic channels).

**Key reuse disaster:** if two messages share one pad, subtracting the ciphertexts cancels the key, leaving a relationship between the two plaintexts.

## 3. Worked Example
```java
public class OneTimePadLetters {
    public static void main(String[] args) {
        String plain = "CAT", key = "VCX";
        StringBuilder c = new StringBuilder();
        for (int i = 0; i < plain.length(); i++)
            c.append((char) ('A' + ((plain.charAt(i) - 'A') + (key.charAt(i) - 'A')) % 26));
        System.out.println(c);                 // XCQ

        // Same ciphertext decrypts to DOG with a different key:
        String key2 = "UOK";
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < c.length(); i++)
            d.append((char) ('A' + ((c.charAt(i) - 'A') - (key2.charAt(i) - 'A') + 26) % 26));
        System.out.println(d);                 // DOG
    }
}
```

## 4. Pitfalls
- **Using a pseudo-random generator as the pad.** That is no longer a true OTP (see PRNG topic).
- **Reusing the pad.** Fix: never; destroy it after use.
- **Short or repeating keys** turn it back into Vigenère.
- **Calling any strong cipher "perfectly secret."** Only OTP-like schemes with these conditions qualify.

## 5. Try It
Why can an attacker not brute-force a one-time pad?

<details><summary>Answer</summary>
Every candidate key yields some plausible plaintext of the right length, so nothing singles out the true one.
</details>

## 6. Recall
Q: What are the three key conditions of a one-time pad?
A: Truly random, as long as the message, never reused.

Q: What is perfect secrecy?
A: Ciphertext reveals no information about the plaintext.

Q: Why is the OTP impractical?
A: The key must be as long as the message and shared securely beforehand.

@@ 3 | TOPIC | The Enigma Machine | Describe how a rotor machine worked and why it was broken | NICE
## 1. In Simple Words
Enigma was a typewriter that scrambled letters electrically. Think of a mechanical odometer: every time you press a key, a wheel clicks forward, so the *same* letter is encrypted differently each time. It is a Vigenère-like idea with an enormous "key" produced by gears.

## 2. How It Works
Main parts (of the common military model):
- **Keyboard and lamp board:** type a letter, a different letter lights up.
- **Rotors:** wheels with scrambled wiring; the first steps forward after each keypress, the next after a full turn (like an odometer), and so on. This gives a long polyalphabetic sequence.
- **Reflector:** sends the signal back through the rotors, making encryption and decryption the *same* operation with the same settings.
- **Plugboard:** swaps pairs of letters before and after the rotors, hugely increasing the possible settings.

A side effect of the reflector: **no letter can ever encrypt to itself.** That is a weakness; an attacker who guesses a phrase ("weather report") can rule out alignments where a letter would match itself.

Daily keys set the rotor order, starting positions and plugboard. The total number of settings was enormous (on the order of $10^{20}$ or more depending on the model), too many for brute force at the time.

It was broken through mathematics, captured codebooks, operator mistakes (predictable message starts, repeated keys) and electromechanical machines; Polish mathematicians first, then Alan Turing and colleagues at Bletchley Park, using guessed words ("cribs").

## 3. Worked Example
A tiny model of one stepping rotor in Java shows how the same letter changes:

```java
public class MiniRotor {
    static final String WIRING = "EKMFLGDQVZNTOWYHXUSPAIBRCJ"; // a historical rotor wiring
    static int position = 0;

    static char encrypt(char c) {
        position = (position + 1) % 26;               // step before encrypting
        int in = (c - 'A' + position) % 26;
        int out = (WIRING.charAt(in) - 'A' - position + 26) % 26;
        return (char) ('A' + out);
    }
    public static void main(String[] args) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5; i++) sb.append(encrypt('A'));
        System.out.println(sb);   // JKCHB: same input letter, different output each step
    }
}
```
Pressing `A` five times yields five different letters. (This is a simplified teaching model with a single rotor, not a full Enigma.)

## 4. Pitfalls
- **Thinking Enigma was "unbreakable" by design.** Procedural mistakes and structure weaknesses helped breakers.
- **Believing it was broken by one person.** It was a team and multi-nation effort.
- **Thinking machine complexity equals security.** Weaknesses in structure (no self-encryption) mattered.
- **Overstating exact numbers.** Settings counts vary by model; treat figures as approximate.

## 5. Try It
Why did the reflector make encryption and decryption identical, and what weakness did it create?

<details><summary>Answer</summary>
The signal path is symmetric, so typing the ciphertext with the same settings returns the plaintext. But the path can never map a letter to itself, a pattern attackers exploited.
</details>

## 6. Recall
Q: Which Enigma part made the cipher polyalphabetic?
A: The stepping rotors, changing the mapping with each keypress.

Q: What structural weakness did the reflector cause?
A: No letter could encrypt to itself.

Q: What helped breakers guess message content?
A: Predictable phrases called cribs, such as weather reports.

@@ 3 | TOPIC | Pseudorandom Number Generators | Explain why computers make only pseudo-randomness and when that is enough | SHOULD
## 1. In Simple Words
A computer follows exact rules, so it cannot truly "roll a die". A **pseudorandom number generator (PRNG)** is like a shuffled deck of cards that was shuffled by a fixed recipe. If you know the starting arrangement (the **seed**) and the recipe, you can predict every card. It *looks* random, but it is completely determined.

## 2. How It Works
A PRNG keeps an internal **state**. Each call updates the state and outputs a number. The classic simple type is the **linear congruential generator (LCG)**:
$$X_{n+1} = (a X_n + c) \bmod m$$

| Quality | Meaning |
|---|---|
| Deterministic | same seed gives the same sequence |
| Periodic | sequence eventually repeats; a long period is good |
| Uniform | all values equally likely over the long run |

Example with $a=5, c=3, m=16$, seed 7: 6, 1, 8, 11, 10, 5, 12, 15, ... All 16 values appear before the pattern repeats (a full period).

**Random walk.** Generate a random step (+1 or −1) repeatedly; the position over time wanders, a standard way to *visualise* randomness (and to model stock prices, diffusion, Markov processes later).

| Use | Need |
|---|---|
| Games, simulation, shuffling | ordinary PRNG (`java.util.Random`) |
| Cryptographic keys | a **cryptographically secure** PRNG (`java.security.SecureRandom`): unpredictable even if you see past output |

LCG output is **predictable**: from a few outputs, an attacker can recover the parameters and predict the rest. Never use it for secrets.

## 3. Worked Example
```java
import java.security.SecureRandom;
import java.util.Random;

public class Prng {
    public static void main(String[] args) {
        // Tiny LCG
        int x = 7;
        for (int i = 0; i < 8; i++) {
            x = (5 * x + 3) % 16;
            System.out.print(x + " ");        // 6 1 8 11 10 5 12 15
        }
        System.out.println();

        // Same seed, same sequence
        Random r1 = new Random(42), r2 = new Random(42);
        System.out.println(r1.nextInt(100) == r2.nextInt(100)); // true

        // Secrets: use SecureRandom
        byte[] key = new byte[16];
        new SecureRandom().nextBytes(key);
        System.out.println(key.length);       // 16 unpredictable bytes
    }
}
```

## 4. Pitfalls
- **Seeding with the current time** and calling that a secret. Fix: let `SecureRandom` seed itself from the OS.
- **Using `Math.random()` or `Random` for passwords or keys.** They are predictable.
- **Expecting "random" to mean "evenly spaced".** True randomness has clumps and streaks.
- **Using `% m` on a biased generator** can skew results slightly; use `nextInt(bound)`.

## 5. Try It
Compute the next two LCG values after 15 with $a=5, c=3, m=16$.

<details><summary>Answer</summary>
$5\cdot15+3 = 78 \bmod 16 = 14$; $5\cdot14+3 = 73 \bmod 16 = 9$.
</details>

## 6. Recall
Q: What is a PRNG?
A: A deterministic algorithm that produces numbers that look random from a seed.

Q: Why must keys not come from `java.util.Random`?
A: Its output is predictable; use `SecureRandom`.

Q: What does the seed determine?
A: The entire sequence.

@@ 2 | MODULE | 2.2 Ciphers | The vocabulary and the bitwise tools behind modern ciphers |
Modern ciphers work on bits, not letters. This lesson separates ciphers from codes, re-expresses the shift cipher with arithmetic, and introduces XOR, the simplest and most important bitwise operation in cryptography. Guiding question: how do I scramble bits so that the same operation also unscrambles them?

@@ 3 | TOPIC | Ciphers versus Codes and the Shift Cipher | Distinguish a cipher from a code and write the shift cipher as arithmetic | SHOULD
## 1. In Simple Words
A **code** is a dictionary: "Operation Sunrise" stands for "invade on Friday". A **cipher** is a rule that scrambles individual letters or bits, whatever the meaning: "shift every letter by 3". A code needs a codebook; a cipher needs a key and works on *any* message.

## 2. How It Works
| | Code | Cipher |
|---|---|---|
| Works on | words or phrases | letters, bits or bytes |
| Needs | a codebook | an algorithm plus a key |
| Messages it can express | only those in the book | anything |
| Example | "Eagle has landed" | Caesar, AES |

**Shift cipher as arithmetic.** Turn letters into numbers and use modular addition: $E_k(x) = (x + k) \bmod 26$, $D_k(y) = (y - k) \bmod 26$. Because decrypting is just the opposite shift, a cipher is a *pair of inverse functions* chosen by a key.

Why this view matters: once everything is a number or a bit, we can use mathematics (and later, computers) to design and attack ciphers.

For bytes the same idea gives $E_k(x) = (x + k) \bmod 256$.

## 3. Worked Example
Shift bytes of "Hi" by key 5: 'H' = 72 → 77 = 'M'; 'i' = 105 → 110 = 'n'. Result "Mn".

```java
public class ByteShift {
    static String shift(String s, int k) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray())
            sb.append((char) ((c + k) % 256));   // assumes characters below 256
        return sb.toString();
    }
    public static void main(String[] args) {
        String c = shift("Hi", 5);
        System.out.println(c);                       // Mn
        System.out.println(shift(c, 256 - 5));       // Hi (undo: shift by -5 mod 256)
    }
}
```

## 4. Pitfalls
- **Using "code" and "cipher" interchangeably** ("breaking the code" in casual speech). In cryptography they differ.
- **Forgetting non-letter characters** when shifting on 26 letters.
- **Assuming a code is stronger.** A captured codebook breaks everything.
- **Applying `%` to negatives.** Add the modulus first.

## 5. Try It
Is replacing "attack" with "picnic" a code or a cipher?

<details><summary>Answer</summary>
A code: whole words replaced using an agreed table.
</details>

## 6. Recall
Q: What is the difference between a code and a cipher?
A: A code substitutes meanings from a codebook; a cipher transforms letters or bits by a keyed rule.

Q: What is the decryption formula for a shift cipher?
A: $D_k(y) = (y - k) \bmod 26$.

Q: Why express ciphers with arithmetic?
A: It lets us analyse and implement them mathematically.

@@ 3 | TOPIC | XOR, Bitwise Operators and the XOR One-Time Pad | Use XOR to encrypt and decrypt with the same operation | MUST
## 1. In Simple Words
XOR ("exclusive or") is a **toggle switch**. A key bit of 1 flips the message bit; a key bit of 0 leaves it alone. Flip a bit once and it changes; flip it again with the same key and it flips back. That is why encryption and decryption are the *same* operation.

## 2. How It Works
**Bitwise operators** work on each bit position separately:

| Operator | Java | Example (`1100` and `1010`) | Result |
|---|---|---|---|
| AND | `&` | 1 only if both are 1 | `1000` |
| OR | `\|` | 1 if either is 1 | `1110` |
| XOR | `^` | 1 if the bits differ | `0110` |
| NOT | `~` | flips every bit | |
| Shift left | `<<` | multiply by 2 per shift | |
| Shift right | `>>` | divide by 2 per shift | |

XOR truth table:

| a | b | a ^ b |
|---|---|---|
| 0 | 0 | 0 |
| 0 | 1 | 1 |
| 1 | 0 | 1 |
| 1 | 1 | 0 |

**Key properties:** $a \oplus a = 0$, $a \oplus 0 = a$, XOR is commutative and associative. Therefore
$$(P \oplus K) \oplus K = P \oplus (K \oplus K) = P \oplus 0 = P.$$

**XOR one-time pad:** ciphertext = plaintext ⊕ key, where the key is random, as long as the message, used once. It keeps perfect secrecy: with a uniformly random key bit, each ciphertext bit is equally likely 0 or 1 regardless of the plaintext bit.

Stream ciphers imitate this with a PRNG-generated keystream; this is secure only if the stream is cryptographically strong and **never reused with the same key**.

## 3. Worked Example
Encrypt 'H' (`01001000`) with key `01011010`: XOR gives `00010010`. XOR again with the key: `01001000` = 'H'.

```java
public class XorPad {
    static byte[] xor(byte[] data, byte[] key) {
        byte[] out = new byte[data.length];
        for (int i = 0; i < data.length; i++)
            out[i] = (byte) (data[i] ^ key[i]);
        return out;
    }
    public static void main(String[] args) {
        byte[] msg = "HI".getBytes();
        byte[] key = {0x5A, 0x13};                    // would be random in real use
        byte[] ct = xor(msg, key);
        System.out.printf("%02x %02x%n", ct[0], ct[1]);   // 12 5a
        System.out.println(new String(xor(ct, key)));     // HI
    }
}
```
`H` = 0x48, 0x48 ^ 0x5A = 0x12; `I` = 0x49, 0x49 ^ 0x13 = 0x5A.

## 4. Pitfalls
- **Reusing the key.** $C_1 \oplus C_2 = P_1 \oplus P_2$ leaks the plaintexts' relationship.
- **Short repeating keys** (XOR with "KEY" repeated) is just Vigenère on bytes, breakable.
- **Confusing `^` with exponentiation** in Java.
- **No integrity.** An attacker can flip ciphertext bits to flip chosen plaintext bits; encryption alone does not detect tampering.

## 5. Try It
Compute `1011 ^ 0110`, then XOR the result with `0110`.

<details><summary>Answer</summary>
`1101`; XOR with `0110` gives `1011` again.
</details>

## 6. Recall
Q: Why does XOR encryption decrypt itself?
A: $(P \oplus K) \oplus K = P$ since $K \oplus K = 0$.

Q: When does XOR with a key give perfect secrecy?
A: When the key is truly random, as long as the message and used only once.

Q: What is $a \oplus a$?
A: 0.

@@ 2 | MODULE | 2.3 Cryptography challenge 101 | Putting classical ciphers to work on a multi-clue puzzle |
This lesson is a hands-on workshop, based on the "Cryptography challenge 101" sequence in your source list (introduction, the discovery, clues 1 to 4, and three checkpoints). Instead of reproducing the original puzzle, you get a self-made one that uses the same skills. Guiding question: which cipher am I looking at, and what is the cheapest attack?

@@ 3 | TOPIC | Challenge Workshop: Identify and Break the Cipher | Apply frequency analysis, brute force and Vigenere reasoning to unknown messages | SHOULD
## 1. In Simple Words
A detective does not guess blindly. They look at the evidence: letter counts, patterns, message length. This workshop gives you a **toolbox** and a **decision tree** so that any unknown ciphertext can be attacked in a sensible order.

## 2. How It Works
**Decision tree:**

```mermaid
flowchart TD
  A["Ciphertext"] --> B{"Looks like words with spaces kept?"}
  B -->|"yes"| C["Try brute force on shift"]
  B -->|"no"| D{"Letter frequencies peaky like English?"}
  D -->|"yes"| E["Substitution or Caesar: frequency analysis"]
  D -->|"flat"| F["Polyalphabetic: find key length, then split"]
```

Toolbox:
1. **Brute force** all 25 shifts (cheap for Caesar).
2. **Frequency count** (index of coincidence is a number that measures how "peaky" a distribution is; English ≈ 0.067, random letters ≈ 0.038).
3. **Key length** by looking for repeated trigrams and their distances (factors suggest the key length).
4. **Crib dragging:** guess a likely word ("THE", the sender's name) and test positions.
5. **Check plausibility:** a correct decryption reads as language.

**Checkpoint method:** after each clue, write what you know (cipher type, key, plaintext fragment) so you do not lose progress.

## 3. Worked Example
Clue 1: `WKH WUHDVXUH LV EXULHG QHDU WKH ROG RDN`. Spaces are kept; try shifts. Shift −3 gives `THE TREASURE IS BURIED NEAR THE OLD OAK`.

Clue 2 (key length): suppose the ciphertext repeats the trigram `QEB` at positions 0, 6 and 12. The distances 6 and 12 share the factors 2, 3 and 6, so the key length is probably 2, 3 or 6 (test the larger candidates first, then check each).

```java
public class IndexOfCoincidence {
    static double ic(String text) {
        int[] f = new int[26];
        int n = 0;
        for (char c : text.toCharArray())
            if (c >= 'A' && c <= 'Z') { f[c - 'A']++; n++; }
        double sum = 0;
        for (int x : f) sum += (double) x * (x - 1);
        return sum / ((double) n * (n - 1));
    }
    public static void main(String[] args) {
        String sample = "THETREASUREISBURIEDNEARTHEOLDOAK";   // short, so the value is noisy
        System.out.printf("%.3f%n", ic(sample));
    }
}
```
A value near 0.065 suggests English-like text (Caesar or monoalphabetic); near 0.04 suggests a flattened (Vigenère-like) text. Very short texts give noisy values, so use it on 100+ letters.

## 4. Pitfalls
- **Starting with a hard attack** before trying brute force.
- **Not recording intermediate findings.** Use checkpoints.
- **Trusting statistics on tiny texts.** Need dozens of letters.
- **Stopping when output "looks almost right".** A near-miss may mean the right type with a wrong key length.

## 5. Try It
Decrypt `URYYB JBEYQ` (spaces kept).

<details><summary>Answer</summary>
Shift 13: `HELLO WORLD`.
</details>

## 6. Recall
Q: What is the cheapest first attack on an unknown short-key cipher?
A: Brute force over all shifts.

Q: What does a flat letter distribution suggest?
A: A polyalphabetic cipher such as Vigenère.

Q: What is a crib?
A: A guessed piece of plaintext used to test cipher alignments.
