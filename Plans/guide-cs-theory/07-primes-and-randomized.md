@@ 2 | MODULE | 2.5 Primality test | Deciding whether a number is prime, and finding all primes up to n |
RSA needs very large primes, so we must be able to recognise them. This lesson starts with the obvious method (trial division), counts its cost in time and memory, then introduces the Sieve of Eratosthenes and the surprising regularity of primes described by the prime number theorem. Guiding question: how do you test a number for primality, and how does the cost grow?

@@ 3 | TOPIC | Trial Division and Algorithmic Efficiency | Test primality by dividing up to the square root and count the cost | MUST
## 1. In Simple Words
Is 91 prime? You try dividing it by 2, 3, 4, ... and see whether any divisor fits evenly. You can stop early: if 91 had a factor larger than its square root (about 9.5), the matching partner factor would be smaller than 9.5, so you would have found it already. Checking candidates up to $\sqrt{n}$ is enough.

## 2. How It Works
A **prime** is an integer greater than 1 whose only positive divisors are 1 and itself; a **composite** has another divisor. 1 is neither.

**Why $\sqrt{n}$ is enough.** If $n = ab$ with $a \le b$, then $a \le \sqrt{n}$. So a composite always has a factor at most $\sqrt n$.

**Improvements:**
1. Handle 2 separately, then only test odd divisors (halves the work).
2. Stop when $d^2 > n$ (avoid computing a square root with floating point).

**Cost.** About $\sqrt{n}/2$ divisions. That sounds small but is not, since the true input size is the number of *digits* (or bits) $b$ of $n$, and $\sqrt{n} \approx 2^{b/2}$:

| n | Divisions (roughly) | Verdict |
|---|---|---|
| $10^6$ | 500 | instant |
| $10^{12}$ | 500,000 | fast |
| $10^{18}$ | 500 million | seconds to minutes |
| 600-digit number | $10^{299}$ | impossible |

That is **exponential** in the number of bits. RSA numbers have hundreds of digits, so trial division is useless there, which is exactly why we need cleverer tests (Fermat, later) and why factoring-based security works.

**Memory.** Trial division uses almost no memory (a few variables). It uses *time* instead. Computer memory is a long row of numbered cells; this idea matters for the sieve.

## 3. Worked Example
Test 91: odd divisors 3, 5, 7 (stop since $9^2 = 81 < 91$ and $11^2 > 91$, but $7 \mid 91$ already). $91 = 7 \times 13$, composite.

```java
public class TrialDivision {
    static boolean isPrime(long n) {
        if (n < 2) return false;
        if (n % 2 == 0) return n == 2;
        for (long d = 3; d * d <= n; d += 2) {
            if (n % d == 0) return false;
        }
        return true;
    }
    public static void main(String[] args) {
        System.out.println(isPrime(91));            // false (7 * 13)
        System.out.println(isPrime(97));            // true
        System.out.println(isPrime(1_000_000_007L)); // true
    }
}
```
For 1,000,000,007 the loop runs about 16,000 times.

## 4. Pitfalls
- **Treating 1 as prime.** It is not.
- **Looping to $n-1$.** Needlessly slow; stop at $\sqrt{n}$.
- **Using `Math.sqrt` and floating point** can misjudge boundaries; `d * d <= n` is exact (watch for overflow with very large `n`).
- **Judging cost by n instead of by digits.** Each extra 2 digits multiplies the work by about 10, so cost is exponential in the digit count. Judge scalability by input *length*.

## 5. Try It
How many odd divisors does the loop try when testing a prime near 10,000?

<details><summary>Answer</summary>
Odd $d$ from 3 up to 99: 49 values.
</details>

## 6. Recall
Q: Why is it enough to test divisors up to $\sqrt{n}$?
A: Any composite has a factor no larger than its square root.

Q: How does trial division scale with the number of bits?
A: Exponentially, roughly $2^{b/2}$ divisions.

Q: Which number is neither prime nor composite?
A: 1.

@@ 3 | TOPIC | Sieve of Eratosthenes and the Time-Space Tradeoff | List all primes up to n by crossing out multiples | MUST
## 1. In Simple Words
Write the numbers 2 to 30 on a sheet. Circle 2 and cross out every multiple of 2. The next uncrossed number (3) must be prime, so circle it and cross out its multiples. Keep going. What is left circled is the list of primes. You never divide anything; you just cross out. It is like a **net with finer and finer holes** catching all composites.

## 2. How It Works
1. Make a table `isPrime[2..n]`, initially all true.
2. For each `p` from 2 while $p^2 \le n$: if `isPrime[p]`, mark `p*p, p*p+p, p*p+2p, ...` as composite. (Start at $p^2$ because smaller multiples were already crossed out by smaller primes.)
3. The numbers still true are the primes.

Cost: roughly $n \log\log n$ operations, almost linear. Memory: $\Theta(n)$ cells.

**Time-space tradeoff.** Compare two ways of answering "is $k$ prime?" for many queries:

| Approach | Setup | Per query | Memory |
|---|---|---|---|
| Trial division | none | up to $\sqrt{k}/2$ divisions | tiny |
| Sieve | $\approx n \log\log n$ once | $O(1)$ table lookup | $n$ cells |

You spend memory (a big table) to buy speed. If the table gets too big, the tradeoff stops being affordable. Using a `BitSet` instead of `boolean[]` cuts memory by 8: sieving to $10^9$ with `boolean[]` costs about 1 GB in Java, but with bits only about 125 MB.

## 3. Worked Example
Sieve up to 30.

| After crossing multiples of | Remaining (uncrossed) |
|---|---|
| start | 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18 19 20 21 22 23 24 25 26 27 28 29 30 |
| 2 | 2 3 5 7 9 11 13 15 17 19 21 23 25 27 29 |
| 3 (from 9) | 2 3 5 7 11 13 17 19 23 25 29 |
| 5 (from 25) | 2 3 5 7 11 13 17 19 23 29 |

Primes up to 30: 2, 3, 5, 7, 11, 13, 17, 19, 23, 29 (ten of them).

```java
public class Sieve {
    static boolean[] sieve(int n) {
        boolean[] isPrime = new boolean[n + 1];
        for (int i = 2; i <= n; i++) isPrime[i] = true;
        for (long p = 2; p * p <= n; p++) {
            if (isPrime[(int) p]) {
                for (long m = p * p; m <= n; m += p) isPrime[(int) m] = false;
            }
        }
        return isPrime;
    }
    public static void main(String[] args) {
        boolean[] s = sieve(30);
        StringBuilder sb = new StringBuilder();
        for (int i = 2; i <= 30; i++) if (s[i]) sb.append(i).append(' ');
        System.out.println(sb);       // 2 3 5 7 11 13 17 19 23 29

        boolean[] big = sieve(1_000_000);
        System.out.println(big[999_983]);   // true: a prime, answered by lookup
    }
}
```
After the sieve is built, "is 999,983 prime?" is one array read.

## 4. Pitfalls
- **Starting inner loops at $2p$.** It works but wastes time; start at $p^2$.
- **`int` overflow in `p * p`.** Use `long`.
- **Sieving to astronomically large n.** Memory runs out (a "segmented" sieve helps).
- **Using the sieve for one huge number.** Wrong tool; it lists *all* primes up to n.

## 5. Try It
After sieving up to 50, which prime's multiples do you stop crossing at?

<details><summary>Answer</summary>
You process primes up to $\lfloor\sqrt{50}\rfloor = 7$ (2, 3, 5, 7).
</details>

## 6. Recall
Q: How does the sieve find primes?
A: It crosses out multiples of each prime; what remains is prime.

Q: What is the tradeoff versus trial division?
A: It spends $\Theta(n)$ memory to get $O(1)$ queries after one setup.

Q: Why start crossing at $p^2$?
A: Smaller multiples were already removed by smaller primes.

@@ 3 | TOPIC | The Prime Number Theorem and Prime Gaps | Estimate how many primes there are and how common they are | SHOULD
## 1. In Simple Words
Walk along the number line and watch primes appear. At first they are frequent (2, 3, 5, 7, 11, 13), then they thin out, yet **never stop**. It is like a bus that comes less and less often but never fully stops running. The prime number theorem says exactly *how* the buses thin out.

## 2. How It Works
Let $\pi(x)$ be the number of primes up to $x$. Euclid proved there are infinitely many primes. The **prime number theorem** says:
$$\pi(x) \approx \frac{x}{\ln x}$$
with the relative error shrinking as $x$ grows.

| x | $\pi(x)$ (actual) | $x/\ln x$ |
|---|---|---|
| 100 | 25 | 21.7 |
| 1,000 | 168 | 144.8 |
| 10,000 | 1,229 | 1,085.7 |

A consequence: a random number near $x$ is prime with probability about $1/\ln x$.

**Why this matters for RSA.** To generate a 512-bit prime, pick random odd 512-bit numbers and test them. Near $2^{512}$, $\ln(2^{512}) \approx 355$, so about 1 in 355 numbers is prime, and about 1 in 177 among odd numbers. A few hundred tests find one. Primes are plentiful enough to search for.

**Prime gaps** are the distances between consecutive primes. The average gap near $x$ is about $\ln x$, but individual gaps vary: twin primes (gap 2, like 11 and 13) and long gaps (there are arbitrarily long runs of composites, for example $n!+2, \dots, n!+n$). The distribution looks irregular, though its density is orderly.

A famous picture, the **prime spiral** (Ulam spiral), writes integers in a square spiral and shades primes; striking diagonal lines appear, because some quadratic formulas produce many primes.

## 3. Worked Example
Compare the estimate with a real count.

```java
public class PrimeCount {
    public static void main(String[] args) {
        int n = 100_000;
        boolean[] composite = new boolean[n + 1];
        int count = 0;
        for (int i = 2; i <= n; i++) {
            if (!composite[i]) {
                count++;
                for (long m = (long) i * i; m <= n; m += i) composite[(int) m] = true;
            }
        }
        System.out.println(count);                          // 9592
        System.out.println(Math.round(n / Math.log(n)));    // 8686
    }
}
```
$\pi(100{,}000) = 9{,}592$ against the estimate 8,686: about 9% too low, and improving relatively as $x$ grows.

## 4. Pitfalls
- **Treating the estimate as exact.** It is asymptotic.
- **Assuming primes are evenly spaced.** Gaps are irregular.
- **Thinking big primes are rare in a hopeless way.** About 1 in 355 near $2^{512}$ is practical.
- **Confusing "no formula for the n-th prime" with "no pattern at all."** Density is well understood.

## 5. Try It
Roughly how many primes are below 1,000,000? (Use $x/\ln x$.)

<details><summary>Answer</summary>
$10^6 / 13.8 \approx 72{,}400$ (actual: 78,498).
</details>

## 6. Recall
Q: What does the prime number theorem say?
A: The number of primes up to x is about $x/\ln x$.

Q: How likely is a random large number near x to be prime?
A: About $1/\ln x$.

Q: What is a prime gap?
A: The difference between consecutive primes.

@@ 2 | MODULE | 2.6 Randomized algorithms | Using coin flips to get fast answers |
Some problems have no known fast exact method, but a quick random test can give the right answer with overwhelming probability. This lesson explains the idea of randomized algorithms, the conditional probability behind it, and then builds a fast primality test from Fermat's little theorem. Guiding question: how can being allowed to be *occasionally* wrong make an algorithm vastly faster?

@@ 3 | TOPIC | Randomized Algorithms and Conditional Probability | Explain Las Vegas and Monte Carlo algorithms and compute error probabilities | MUST
## 1. In Simple Words
You are in a school hall of 1,000 students, half of whom wear a red badge. You want any red-badged student. Instead of scanning the room in order, just **pick a student at random**. Half the time you succeed immediately; on average you need only two tries. Randomness avoids having to be systematic.

## 2. How It Works
A **randomized algorithm** uses random numbers in its logic. Two main types:

| Type | Result | Running time | Example |
|---|---|---|---|
| **Las Vegas** | always correct | random (fast on average) | randomized quicksort |
| **Monte Carlo** | right *with high probability* | fixed | Fermat primality test |

**Reducing error by repetition.** If each independent run of a Monte Carlo test is wrong with probability at most $p$, then after $k$ runs the error is at most $p^k$. With $p = 1/2$, $k = 40$ gives about $10^{-12}$.

**Conditional probability** (visual): in a table of 100 students, 40 wear glasses, 30 are in the chess club, and 12 are both. Then
$$P(\text{chess} \mid \text{glasses}) = \frac{12}{40} = 0.3.$$
"Given glasses" means: look only at the 40 with glasses, and ask what fraction of them are in chess.

**One-sided error.** Many tests can be wrong in only one direction. A test that says "composite" is always right; a test that says "prime" might be a bluff. Then repeated "prime" answers raise confidence, and one "composite" settles the matter.

**Guess the coin.** A hidden coin is heads or tails. With no information you guess 50% right. Any deterministic strategy can be defeated by an adversary who knows it, while a random guess cannot be exploited: this is why randomness is valuable against adversaries.

## 3. Worked Example
Random search for a "1" in an array of half 0s and half 1s.

```java
import java.util.Random;

public class RandomSearch {
    public static void main(String[] args) {
        int n = 1000;
        int[] a = new int[n];
        for (int i = 0; i < n / 2; i++) a[i] = 1;       // all the 1s first: worst for left-to-right scan
        for (int i = n / 2; i < n; i++) a[i] = 0;

        Random rnd = new Random(7);
        long totalTries = 0;
        int trials = 100_000;
        for (int t = 0; t < trials; t++) {
            int tries = 1;
            while (a[rnd.nextInt(n)] != 1) tries++;
            totalTries += tries;
        }
        System.out.printf("average tries: %.2f%n", (double) totalTries / trials); // about 2.00
    }
}
```
Expected tries = $1/p = 1/0.5 = 2$. Reverse the array and a left-to-right scan takes 501 tries, but the random method still averages about 2.

## 4. Pitfalls
- **Thinking "randomized" means "unreliable".** Error can be made astronomically small.
- **Dependent repeats.** Error shrinks as $p^k$ only if runs are independent (fresh random choices).
- **Confusing $P(A \mid B)$ and $P(B \mid A)$.**
- **Using a weak random source** for security.

## 5. Try It
A Monte Carlo test errs with probability at most 1/4 per run. How many independent runs push the error below $10^{-9}$?

<details><summary>Answer</summary>
$4^{k} > 10^9 \Rightarrow k \ge 15$ (since $4^{15} \approx 1.07\times10^9$).
</details>

## 6. Recall
Q: What is the difference between Las Vegas and Monte Carlo algorithms?
A: Las Vegas is always correct but has random running time; Monte Carlo is fast but may be wrong with small probability.

Q: How does repetition help a Monte Carlo test?
A: Independent runs multiply the error probabilities, shrinking it exponentially.

Q: What is $P(A \mid B)$?
A: The probability of A among cases where B is true.

@@ 3 | TOPIC | Fermat's Little Theorem | State and use a^(p-1) = 1 mod p | MUST
## 1. In Simple Words
Take a prime $p$, say 7, and a number $a$ not divisible by it, say 3. Multiply the numbers 1 to 6 by 3 modulo 7: you get 3, 6, 2, 5, 1, 4. The **same six numbers**, just shuffled! Multiplying by $a$ mixes up the non-zero residues but never creates or loses any. This shuffle forces a neat pattern: $3^6 \equiv 1 \pmod 7$.

## 2. How It Works
**Fermat's little theorem.** If $p$ is prime and $p \nmid a$, then
$$a^{p-1} \equiv 1 \pmod p.$$
Equivalent form: $a^p \equiv a \pmod p$ for every integer $a$.

**Why (sketch).** Since $a$ is invertible mod $p$, the list $a\cdot1, a\cdot2, \dots, a\cdot(p-1)$ is a permutation of $1, 2, \dots, p-1$ modulo $p$. Multiply them all:
$$a^{p-1}(p-1)! \equiv (p-1)! \pmod p.$$
Since $(p-1)!$ has no factor $p$, it is invertible; cancel it to get $a^{p-1} \equiv 1$.

| Check | Result |
|---|---|
| $3^6 \bmod 7$ | $729 = 104\cdot7 + 1$, so 1 ✓ |
| $2^{12} \bmod 13$ | 4096 mod 13 = 1 ✓ |
| $2^{10} \bmod 11$ | 1024 mod 11 = 1 ✓ |

**Consequences:**
1. **Inverse:** $a^{-1} \equiv a^{p-2} \pmod p$. (E.g. inverse of 2 mod 11 is $2^9 = 512 \equiv 6$, and $2\cdot6 = 12 \equiv 1$.)
2. **Exponent reduction:** exponents can be reduced mod $p-1$ (for $a$ coprime to $p$): $a^{k} \equiv a^{k \bmod (p-1)}$.
3. **A primality filter:** if $a^{n-1} \not\equiv 1 \pmod n$ for some $a$, then $n$ is **definitely composite** (next topic).

The theorem needs $p$ prime. For composite moduli the generalisation is Euler's theorem, covered with the totient.

## 3. Worked Example
Compute $5^{100} \bmod 13$. Since $13$ is prime, $5^{12} \equiv 1$. $100 = 8\cdot12 + 4$, so $5^{100} \equiv 5^4 = 625 = 48\cdot13 + 1 \equiv 1$.

```java
import java.math.BigInteger;

public class FermatLittle {
    public static void main(String[] args) {
        BigInteger p = BigInteger.valueOf(13);
        BigInteger a = BigInteger.valueOf(5);
        System.out.println(a.modPow(BigInteger.valueOf(12), p));   // 1
        System.out.println(a.modPow(BigInteger.valueOf(100), p));  // 1
        // inverse of 2 mod 11 via Fermat: 2^(11-2)
        System.out.println(BigInteger.TWO.modPow(BigInteger.valueOf(9), BigInteger.valueOf(11))); // 6
    }
}
```

## 4. Pitfalls
- **Applying it to composite moduli.** $2^{14} \equiv 4 \pmod{15}$, not 1.
- **Forgetting $p \nmid a$.** If $a$ is a multiple of $p$, then $a^{p-1} \equiv 0$.
- **Thinking the converse is true.** $a^{n-1} \equiv 1$ does not prove $n$ is prime (next topic).
- **Mixing exponent modulus.** Reduce exponents mod $p-1$, not mod $p$.

## 5. Try It
Find $3^{50} \bmod 11$.

<details><summary>Answer</summary>
$3^{10} \equiv 1 \pmod{11}$, so $3^{50} = (3^{10})^5 \equiv 1$.
</details>

## 6. Recall
Q: What does Fermat's little theorem state?
A: For prime p and a not divisible by p, $a^{p-1} \equiv 1 \pmod p$.

Q: What is the inverse of a mod a prime p?
A: $a^{p-2} \bmod p$.

Q: Does $a^{n-1} \equiv 1 \pmod n$ prove n is prime?
A: No, it only fails to prove it composite.

@@ 3 | TOPIC | The Fermat Primality Test | Test large numbers quickly with random bases and understand its weak spot | MUST
## 1. In Simple Words
A bouncer checks IDs with a quick spot test. A fake ID usually fails the test; a real one always passes. Passing does *not* prove authenticity (some very good fakes pass), but failing proves it is fake. Fermat's test is the same: if a number fails, it is definitely composite; if it passes many tests, it is very probably prime.

## 2. How It Works
**Fermat test for $n$:**
1. Pick a random base $a$ in $2 \dots n-2$.
2. Compute $a^{n-1} \bmod n$ with fast modular exponentiation.
3. If the result is not 1, report **composite** (certain).
4. Otherwise report **probably prime**. Repeat with new bases $k$ times.

Cost: $O(k \log n)$ multiplications. Even for a 1,000-digit number this takes a fraction of a second; trial division would take forever.

**False positives.** A composite that passes for base $a$ is called a *Fermat liar*. For most composites at least half of all bases are witnesses, so the error after $k$ rounds is at most $2^{-k}$. Example: $n = 91 = 7\cdot13$: base 2 gives $2^{90} \equiv 64$ (caught), but base 3 gives 1 (fooled). 34 of the 88 bases in $2 \dots 90$ fool the test.

**The weak spot: Carmichael numbers.** Some composites, such as $561 = 3\cdot11\cdot17$, pass for *every* base coprime to them. A base that shares a factor with 561 (like 3) exposes it, but those are rare for large $n$. So Fermat's test can be fooled systematically, and real systems use the stronger **Miller-Rabin** test instead, which closes this hole (recommended extension, not in your source list).

| n | Base | $a^{n-1} \bmod n$ | Conclusion |
|---|---|---|---|
| 15 | 2 | 4 | composite for certain |
| 91 | 2 | 64 | composite for certain |
| 91 | 3 | 1 | probably prime (wrong!) |
| 561 | 2 | 1 | probably prime (wrong!) |
| 561 | 3 | 375 | composite for certain |

## 3. Worked Example
```java
import java.math.BigInteger;
import java.util.Random;

public class FermatTest {
    static boolean probablyPrime(BigInteger n, int rounds, Random rnd) {
        if (n.compareTo(BigInteger.valueOf(4)) < 0)
            return n.equals(BigInteger.TWO) || n.equals(BigInteger.valueOf(3));
        BigInteger nMinus1 = n.subtract(BigInteger.ONE);
        for (int i = 0; i < rounds; i++) {
            BigInteger a;
            do {
                a = new BigInteger(n.bitLength(), rnd);
            } while (a.compareTo(BigInteger.TWO) < 0 || a.compareTo(n.subtract(BigInteger.TWO)) > 0);
            if (!a.modPow(nMinus1, n).equals(BigInteger.ONE)) return false;  // certainly composite
        }
        return true;                                                          // probably prime
    }
    public static void main(String[] args) {
        Random rnd = new Random(1);
        System.out.println(probablyPrime(BigInteger.valueOf(97), 20, rnd));   // true
        System.out.println(probablyPrime(BigInteger.valueOf(15), 20, rnd));   // false
        BigInteger big = new BigInteger("170141183460469231731687303715884105727"); // 2^127 - 1, prime
        System.out.println(probablyPrime(big, 20, rnd));                      // true
        // Carmichael number fooled by base 2:
        System.out.println(BigInteger.TWO.modPow(BigInteger.valueOf(560), BigInteger.valueOf(561))); // 1
    }
}
```
In practice use `BigInteger.isProbablePrime(certainty)` or `BigInteger.probablePrime(bits, rnd)`, which use stronger tests.

## 4. Pitfalls
- **Reading "passes" as "is prime".** It means only "probably".
- **Using a fixed base** (always 2): an adversary can pick a composite that fools it.
- **Testing only one round** on numbers that matter.
- **Ignoring Carmichael numbers.** Use Miller-Rabin in production.

## 5. Try It
Run the Fermat test on $n = 21$ with $a = 2$. Prime or composite?

<details><summary>Answer</summary>
$2^{20} \bmod 21$: $2^6 = 64 \equiv 1$, so $2^{20} = 2^{18}\cdot 2^2 \equiv 4$. Not 1, so 21 is certainly composite.
</details>

## 6. Recall
Q: What does a failed Fermat test prove?
A: That n is definitely composite.

Q: What does a passed Fermat test prove?
A: Only that n is probably prime.

Q: What are Carmichael numbers?
A: Composite numbers that pass the Fermat test for every base coprime to them (e.g. 561).
