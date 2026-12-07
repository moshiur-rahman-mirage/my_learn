@@ 2 | MODULE | 2.4 Modular arithmetic | Clock arithmetic, the number system behind modern cryptography |
Modern ciphers do not scramble letters; they do arithmetic on huge numbers *with wrap-around*. That wrap-around arithmetic is called modular arithmetic. This lesson builds it from the clock face: the modulo operator, congruence, the quotient-remainder theorem, addition, multiplication, fast exponentiation, the Euclidean algorithm and modular inverses. Study it before the primality and RSA lessons, because everything there rests on it. Guiding question: what happens to arithmetic when numbers wrap around?

@@ 3 | TOPIC | The Modulo Operator and Congruence | Compute remainders and decide when two numbers are congruent | MUST
## 1. In Simple Words
On a 12-hour clock, 10 o'clock plus 5 hours is 3 o'clock, not 15. The clock "wraps around" at 12. The **modulo** operation finds where you land: $15 \bmod 12 = 3$. Two times are "the same on the clock" even if the raw numbers differ: 3, 15 and 27 all look like 3 o'clock. We say they are **congruent** modulo 12.

## 2. How It Works
$a \bmod n$ is the remainder when $a$ is divided by $n$, in the range $0, 1, \dots, n-1$.

**Congruence:** $a \equiv b \pmod n$ means $a$ and $b$ have the same remainder mod $n$, equivalently $n$ divides $a - b$.

| Statement | Why |
|---|---|
| $38 \equiv 14 \pmod{12}$ | $38 - 14 = 24 = 2 \cdot 12$ |
| $17 \equiv 2 \pmod 5$ | both leave remainder 2 |
| $-7 \equiv 3 \pmod 5$ | $-7 - 3 = -10$, divisible by 5 |

**Be careful with negatives.** Mathematically, $-7 \bmod 5 = 3$. In Java, the operator `%` is the *remainder* and keeps the sign of the dividend: `-7 % 5` is `-2`. To get the mathematical answer use `Math.floorMod(-7, 5)`, which returns 3.

**Residue classes.** All integers split into $n$ groups by remainder. Modulo 3 gives three groups: {..., −3, 0, 3, 6, ...}, {..., −2, 1, 4, 7, ...}, {..., −1, 2, 5, 8, ...}. Arithmetic on remainders mirrors arithmetic on whole numbers.

## 3. Worked Example
What day of the week is it 100 days after a Monday? Days repeat every 7. $100 \bmod 7 = 2$ (since $98 = 14 \cdot 7$), so two days after Monday: Wednesday.

```java
public class Modulo {
    public static void main(String[] args) {
        System.out.println(100 % 7);                // 2
        System.out.println(-7 % 5);                 // -2  (Java remainder)
        System.out.println(Math.floorMod(-7, 5));   // 3   (mathematical mod)
        System.out.println(Math.floorMod(38, 12) == Math.floorMod(14, 12)); // true
    }
}
```

## 4. Pitfalls
- **Trusting `%` for negatives.** Use `Math.floorMod`.
- **Confusing "mod" with a remainder in notation.** $a \equiv b \pmod n$ is a *relation* between two numbers; $a \bmod n$ is a *value*.
- **Modulus 0.** Undefined; Java throws `ArithmeticException`.
- **Thinking remainder can equal n.** It is always $0 \dots n-1$.

## 5. Try It
Is $53 \equiv 8 \pmod 9$? What is $-1 \bmod 26$?

<details><summary>Answer</summary>
$53 - 8 = 45 = 5 \cdot 9$, yes. $-1 \bmod 26 = 25$.
</details>

## 6. Recall
Q: What does $a \equiv b \pmod n$ mean?
A: $n$ divides $a - b$; they have the same remainder mod $n$.

Q: What does Java's `-7 % 5` return?
A: -2; use `Math.floorMod` for 3.

Q: What range does $a \bmod n$ take?
A: 0 to $n-1$.

@@ 3 | TOPIC | The Quotient-Remainder Theorem and Equivalence Relations | See why every integer has a unique remainder and why congruence sorts numbers into classes | SHOULD
## 1. In Simple Words
Share 47 sweets among 5 children. Each gets 9 and 2 are left over: $47 = 5 \cdot 9 + 2$. No matter how you try, with a leftover less than 5, there is only **one** way to split. That uniqueness is the quotient-remainder theorem, and it is what makes "the remainder" a well-defined thing.

## 2. How It Works
**Quotient-remainder theorem.** For any integer $a$ and positive integer $n$ there exist **unique** integers $q$ (quotient) and $r$ (remainder) with
$$a = qn + r,\qquad 0 \le r < n.$$
Then $a \bmod n = r$.

**Equivalence relation.** A relation $\sim$ is an equivalence relation if it is:
1. **Reflexive:** $a \sim a$.
2. **Symmetric:** $a \sim b \Rightarrow b \sim a$.
3. **Transitive:** $a \sim b$ and $b \sim c \Rightarrow a \sim c$.

Congruence mod $n$ passes all three:

| Property | Reason |
|---|---|
| Reflexive | $a - a = 0$ is divisible by $n$ |
| Symmetric | if $n \mid (a-b)$ then $n \mid (b-a)$ |
| Transitive | $(a-b) + (b-c) = a-c$, a sum of multiples of $n$ |

An equivalence relation splits a set into non-overlapping **equivalence classes**; here, the $n$ residue classes. Any member represents the class, so we may compute with the smallest representative.

## 3. Worked Example
Find $q$ and $r$ for $a = -17$, $n = 5$. We need $r$ in $[0,5)$: $-17 = 5 \cdot (-4) + 3$, so $q = -4$, $r = 3$.

```java
public class QuotRem {
    public static void main(String[] args) {
        int a = -17, n = 5;
        int q = Math.floorDiv(a, n);       // -4
        int r = Math.floorMod(a, n);       // 3
        System.out.println(q + " " + r + " " + (q * n + r == a)); // -4 3 true

        // Java's / and % pair differently for negatives:
        System.out.println((a / n) + " " + (a % n));              // -3 -2
    }
}
```
Note: `a / n` truncates toward zero, so Java's `/` and `%` give a remainder of $-2$, outside the $0 \dots n-1$ range.

## 4. Pitfalls
- **Using truncating division for negatives.** Use `floorDiv`/`floorMod`.
- **Forgetting the remainder bound** $r < n$.
- **Thinking congruence equals equality.** $3 \equiv 15 \pmod{12}$ but $3 \ne 15$.
- **Assuming any relation is an equivalence.** "Is less than" is not symmetric.

## 5. Try It
Write 100 as $q \cdot 7 + r$.

<details><summary>Answer</summary>
$100 = 14 \cdot 7 + 2$.
</details>

## 6. Recall
Q: What does the quotient-remainder theorem say?
A: Every integer a is uniquely $qn + r$ with $0 \le r < n$.

Q: What three properties make an equivalence relation?
A: Reflexive, symmetric and transitive.

Q: What are the equivalence classes of congruence mod n?
A: The n residue classes, one for each remainder.

@@ 3 | TOPIC | Modular Addition, Subtraction and Multiplication | Use the rule that you may reduce at every step | MUST
## 1. In Simple Words
Odometers wrap around. If a 5-digit odometer shows 99,998 and you drive 7 km, it shows 00,005. You could add first and reduce at the end, or reduce as you go; the answer is the same. That is the golden rule of modular arithmetic: **you may take the remainder at any stage**.

## 2. How It Works
For any integers $a, b$ and modulus $n$:
$$(a + b) \bmod n = \big((a \bmod n) + (b \bmod n)\big) \bmod n$$
$$(a - b) \bmod n = \big((a \bmod n) - (b \bmod n)\big) \bmod n$$
$$(a \cdot b) \bmod n = \big((a \bmod n)\cdot(b \bmod n)\big) \bmod n$$

Why it works: write $a = q_1 n + r_1$, $b = q_2 n + r_2$. The terms with $n$ vanish when you reduce.

Why it matters for computers: when numbers are huge (hundreds of digits), reducing after every step keeps them small.

**Division is different.** You cannot divide freely: $a / b$ mod $n$ needs the *modular inverse* of $b$ (a later topic), which exists only when $\gcd(b, n) = 1$.

| Operation | Example mod 10 |
|---|---|
| Addition | $(7 + 8) \bmod 10 = 5$ |
| Subtraction | $(3 - 8) \bmod 10 = 5$ |
| Multiplication | $(7 \cdot 8) \bmod 10 = 56 \bmod 10 = 6$ |

**Multiplication table mod 5** (note every non-zero row is a permutation, because 5 is prime):

| × | 1 | 2 | 3 | 4 |
|---|---|---|---|---|
| 1 | 1 | 2 | 3 | 4 |
| 2 | 2 | 4 | 1 | 3 |
| 3 | 3 | 1 | 4 | 2 |
| 4 | 4 | 3 | 2 | 1 |

## 3. Worked Example
What is the last digit of $123456 \times 987654$? We only need the product mod 10: $6 \times 4 = 24$, so 4.

```java
public class ModArith {
    static long add(long a, long b, long n) { return Math.floorMod(a + b, n); }
    static long sub(long a, long b, long n) { return Math.floorMod(a - b, n); }
    static long mul(long a, long b, long n) {
        return Math.floorMod(Math.floorMod(a, n) * Math.floorMod(b, n), n);
    }
    public static void main(String[] args) {
        System.out.println(add(7, 8, 10));                   // 5
        System.out.println(sub(3, 8, 10));                   // 5
        System.out.println(mul(123456, 987654, 10));         // 4
        // Check against the full product (fits in long)
        System.out.println((123456L * 987654L) % 10);        // 4
    }
}
```

## 4. Pitfalls
- **Overflow in the product** `a * b` when $n$ is large (above about $3\times10^9$ with `long`). Fix: use `BigInteger` or reduce first.
- **Negative results** from subtraction. Use `floorMod`.
- **Dividing normally.** Not allowed without an inverse.
- **Reducing exponents like numbers.** $a^{b} \bmod n$ is not $a^{(b \bmod n)}$ in general.

## 5. Try It
Compute $(47 \cdot 58) \bmod 9$ using remainders only.

<details><summary>Answer</summary>
$47 \bmod 9 = 2$, $58 \bmod 9 = 4$, product 8. So 8.
</details>

## 6. Recall
Q: May you reduce modulo n in the middle of a calculation?
A: Yes, for addition, subtraction and multiplication.

Q: Why is division different?
A: It needs a modular inverse, which exists only when the divisor is coprime to n.

Q: Why reduce early on a computer?
A: It keeps numbers small and avoids overflow.

@@ 3 | TOPIC | Fast Modular Exponentiation | Compute a to the b mod n quickly by repeated squaring | MUST
## 1. In Simple Words
To walk 1,000 steps you could take them one by one, or double your stride each time: 1, 2, 4, 8, ... and combine a few big strides. **Fast exponentiation** does the same with powers: instead of multiplying $a$ by itself $b$ times, we square repeatedly and combine only the squares we need. Combined with taking remainders at every step, it makes RSA possible.

## 2. How It Works
Write the exponent in binary. For example $13 = 1101_2 = 8 + 4 + 1$, so $a^{13} = a^8 \cdot a^4 \cdot a^1$.

**Algorithm (square-and-multiply):**
1. Set `result = 1`, `base = a mod n`.
2. While the exponent is greater than 0:
   - If the exponent is odd, set `result = result × base mod n`.
   - Set `base = base × base mod n`.
   - Halve the exponent (drop its last bit).
3. Return `result`.

Cost: about $\log_2 b$ iterations, each a multiplication and a reduction. So $O(\log b)$ multiplications.

| Method | Multiplications for $b \approx 2^{1000}$ |
|---|---|
| Naive | about $10^{301}$ (impossible) |
| Square-and-multiply | at most about 2,000 |

This turns an impossible computation into a trivial one. Meanwhile the *reverse* problem (finding $b$ given $a$, $a^b \bmod n$ and $n$) is the **discrete logarithm problem**, believed hard.

## 3. Worked Example
Compute $7^{13} \bmod 11$.

| Exponent | Odd? | result | base after squaring |
|---|---|---|---|
| 13 | yes | $1 \cdot 7 = 7$ | $49 \bmod 11 = 5$ |
| 6 | no | 7 | $25 \bmod 11 = 3$ |
| 3 | yes | $7 \cdot 3 = 21 \bmod 11 = 10$ | $9$ |
| 1 | yes | $10 \cdot 9 = 90 \bmod 11 = 2$ | (unused) |

Answer: 2.

```java
import java.math.BigInteger;

public class ModPow {
    static long modPow(long base, long exp, long mod) {
        long result = 1;
        base = Math.floorMod(base, mod);
        while (exp > 0) {
            if ((exp & 1) == 1) result = result * base % mod;
            base = base * base % mod;
            exp >>= 1;
        }
        return result;
    }
    public static void main(String[] args) {
        System.out.println(modPow(7, 13, 11));                                  // 2
        System.out.println(modPow(5, 117, 19));                                 // 1
        System.out.println(BigInteger.valueOf(7).modPow(
                BigInteger.valueOf(13), BigInteger.valueOf(11)));               // 2
    }
}
```
The `long` version works when `mod` is below about $3\times10^9$; for bigger numbers use `BigInteger.modPow`.

## 4. Pitfalls
- **Computing $a^b$ first and then reducing.** The number has billions of digits. Reduce at every step.
- **Overflow** in `result * base` with big moduli.
- **Forgetting to reduce the starting base.**
- **Believing exponents can be reduced mod n.** (They reduce mod something else, discussed with Fermat/Euler.)

## 5. Try It
Compute $3^{5} \bmod 7$ with square-and-multiply.

<details><summary>Answer</summary>
Exponent 5 odd: result 3, base 9 mod 7 = 2. Exponent 2 even: base 4. Exponent 1 odd: result 3 · 4 = 12 mod 7 = 5. Answer 5 ($243 = 34 \cdot 7 + 5$).
</details>

## 6. Recall
Q: What is the time complexity of square-and-multiply?
A: $O(\log b)$ multiplications.

Q: What do you do when the current exponent bit is 1?
A: Multiply the result by the current base (mod n).

Q: What is the hard reverse problem called?
A: The discrete logarithm problem.

@@ 3 | TOPIC | The Euclidean Algorithm | Find the greatest common divisor by repeated remainders | MUST
## 1. In Simple Words
You want to tile a 252 cm by 105 cm floor with the largest possible square tiles, no cutting. Lay 105 cm squares: you cover 210 cm and have a 42 cm strip left. Now the problem shrinks to 105 by 42; again to 42 by 21; then 21 fits exactly. The tile size is **21**: the greatest common divisor (gcd).

## 2. How It Works
**Key fact:** $\gcd(a, b) = \gcd(b, a \bmod b)$, and $\gcd(a, 0) = a$.

Why: any number that divides both $a$ and $b$ divides $a - qb = a \bmod b$ too, and vice versa, so the common divisors do not change.

Repeat until the remainder is 0; the last non-zero remainder is the gcd.

Speed: the remainder at least halves every two steps, so the number of steps is $O(\log \min(a, b))$. The worst case is consecutive Fibonacci numbers.

Two numbers with $\gcd = 1$ are **coprime**. This matters in RSA: the public exponent must be coprime to a special number.

## 3. Worked Example
$\gcd(252, 105)$:

| a | b | a mod b |
|---|---|---|
| 252 | 105 | 42 |
| 105 | 42 | 21 |
| 42 | 21 | 0 |

The gcd is 21.

```java
public class Euclid {
    static long gcd(long a, long b) {
        while (b != 0) {
            long t = a % b;
            a = b;
            b = t;
        }
        return a;
    }
    static long gcdRecursive(long a, long b) {
        return b == 0 ? a : gcdRecursive(b, a % b);
    }
    public static void main(String[] args) {
        System.out.println(gcd(252, 105));            // 21
        System.out.println(gcdRecursive(17, 5));      // 1  (coprime)
    }
}
```

## 4. Pitfalls
- **Listing divisors instead.** Factoring huge numbers is slow; Euclid avoids it.
- **Negative inputs.** Take absolute values.
- **Thinking it needs $a > b$.** If $a < b$ the first step swaps them.
- **Mixing up gcd and lcm.** $\text{lcm}(a,b) = a b / \gcd(a,b)$.

## 5. Try It
Find $\gcd(1071, 462)$.

<details><summary>Answer</summary>
1071 mod 462 = 147; 462 mod 147 = 21; 147 mod 21 = 0. gcd = 21.
</details>

## 6. Recall
Q: What identity drives Euclid's algorithm?
A: $\gcd(a, b) = \gcd(b, a \bmod b)$.

Q: What is the running time?
A: $O(\log \min(a, b))$ steps.

Q: What does $\gcd = 1$ mean?
A: The numbers are coprime.

@@ 3 | TOPIC | Modular Inverses and the Extended Euclidean Algorithm | Find the number that undoes multiplication mod n | MUST
## 1. In Simple Words
In ordinary arithmetic, dividing by 3 means multiplying by $1/3$, the number that cancels 3. In clock arithmetic there are no fractions, but sometimes another whole number plays the same role. Modulo 40, the number 27 cancels 3, because $3 \times 27 = 81 = 2 \cdot 40 + 1$, which is 1 on the clock. 27 is the **modular inverse** of 3.

## 2. How It Works
The inverse of $a$ modulo $n$, written $a^{-1}$, satisfies
$$a \cdot a^{-1} \equiv 1 \pmod n.$$

**It exists exactly when $\gcd(a, n) = 1$.** (If they share a factor, every multiple of $a$ shares it with $n$ and can never be 1.)

**Finding it: the extended Euclidean algorithm** also finds integers $x, y$ with
$$a x + n y = \gcd(a, n).$$
If the gcd is 1, then $a x \equiv 1 \pmod n$, so $x$ is the inverse (reduce it into $0 \dots n-1$).

Method: run Euclid and work backwards.

Example, inverse of 3 mod 40:
- $40 = 13 \cdot 3 + 1$
- So $1 = 40 - 13 \cdot 3$, hence $x = -13$.
- $-13 \bmod 40 = 27$.

Division mod $n$ then means multiplying by the inverse: $b / a \equiv b \cdot a^{-1}$.

## 3. Worked Example
Inverse of 7 mod 26 (as in decrypting an affine cipher): $26 = 3 \cdot 7 + 5$, $7 = 1 \cdot 5 + 2$, $5 = 2 \cdot 2 + 1$. Back-substitute: $1 = 5 - 2 \cdot 2 = 5 - 2(7 - 5) = 3 \cdot 5 - 2 \cdot 7 = 3(26 - 3 \cdot 7) - 2 \cdot 7 = 3 \cdot 26 - 11 \cdot 7$. So $x = -11 \equiv 15$. Check: $7 \cdot 15 = 105 = 4 \cdot 26 + 1$ ✓.

```java
public class ModInverse {
    // returns {g, x, y} with a*x + b*y = g = gcd(a, b)
    static long[] extGcd(long a, long b) {
        if (b == 0) return new long[]{a, 1, 0};
        long[] r = extGcd(b, a % b);
        long g = r[0], x1 = r[1], y1 = r[2];
        return new long[]{g, y1, x1 - (a / b) * y1};
    }
    static long inverse(long a, long n) {
        long[] r = extGcd(Math.floorMod(a, n), n);
        if (r[0] != 1) throw new ArithmeticException("no inverse: gcd = " + r[0]);
        return Math.floorMod(r[1], n);
    }
    public static void main(String[] args) {
        System.out.println(inverse(3, 40));   // 27
        System.out.println(inverse(7, 26));   // 15
        try { inverse(4, 10); } catch (ArithmeticException e) {
            System.out.println(e.getMessage()); // no inverse: gcd = 2
        }
    }
}
```

## 4. Pitfalls
- **Assuming every number has an inverse.** Only those coprime to n.
- **Returning a negative inverse.** Reduce with `floorMod`.
- **Searching by brute force** for big n. Use the extended algorithm.
- **Mixing up $a^{-1}$ with $1/a$.** It is a whole number mod n.

## 5. Try It
Find the inverse of 5 mod 12. Does 6 have an inverse mod 12?

<details><summary>Answer</summary>
$5 \cdot 5 = 25 = 2\cdot 12 + 1$, so the inverse is 5. 6 has none, since $\gcd(6,12) = 6$.
</details>

## 6. Recall
Q: When does $a^{-1} \bmod n$ exist?
A: Exactly when $\gcd(a, n) = 1$.

Q: What equation does the extended Euclidean algorithm solve?
A: $ax + ny = \gcd(a, n)$.

Q: How do you "divide" mod n?
A: Multiply by the modular inverse.
