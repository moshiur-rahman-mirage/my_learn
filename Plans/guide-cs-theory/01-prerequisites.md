@@ 1 | MODULE | Phase 0 — Prerequisites | Small tools you need before the algorithms, cryptography and information theory units |
Everything in this plan rests on a handful of small ideas: how numbers look in binary, what a logarithm counts, how to calculate a probability, how induction proves things, and how a computer keeps track of function calls. None of them is hard, but each one shows up again and again. If you meet "log n" in the algorithms unit and it feels like noise, the fix is a ten-minute detour back here.

Skim any topic you already know and do its Recall cards. All code in this plan is Java; you need only a recent JDK (17 or later) and a text editor.

**Order:** Bits and Binary, then Logarithms, then Probability, then Induction, then the Call Stack.

@@ 2 | MODULE | Working tools | Binary, logarithms, probability, induction and the call stack |
These five topics are the vocabulary of the whole plan. Guiding question: which basic idea will I keep reusing, and can I explain it to a friend in two sentences?

@@ 3 | TOPIC | Bits and Binary Numbers | Convert between decimal and binary and see why a bit is a yes/no answer | MUST
## 1. In Simple Words
Think of a row of light switches. Each switch is either off or on, and nothing in between. A **bit** is one such switch. A row of switches can show many patterns, and we agree that each pattern means a number or a letter.

Binary is just counting with two symbols (0 and 1) instead of ten. Computers use it because a switch with two states is cheap and reliable. Later, in information theory, a bit becomes a unit of *information*: the answer to one yes/no question.

## 2. How It Works
In decimal, each position is worth ten times the one to its right: ones, tens, hundreds. In binary each position is worth **two** times the one to its right: 1, 2, 4, 8, 16, ...

| Position (from right) | 7 | 6 | 5 | 4 | 3 | 2 | 1 | 0 |
|---|---|---|---|---|---|---|---|---|
| Worth | 128 | 64 | 32 | 16 | 8 | 4 | 2 | 1 |

To read a binary number, add the worth of every position that holds a 1. To write a number, repeatedly divide by 2 and collect the remainders (read them backwards).

With $n$ bits you can make $2^n$ different patterns: 8 bits give 256 patterns (a *byte*). That count, $2^n$, comes back in the cryptography unit (key sizes) and in information theory (message space).

## 3. Worked Example
Convert 37 to binary. Divide by 2: 37 → 18 r **1**, 18 → 9 r **0**, 9 → 4 r **1**, 4 → 2 r **0**, 2 → 1 r **0**, 1 → 0 r **1**. Reading remainders from last to first gives `100101`. Check: 32 + 4 + 1 = 37.

```java
public class Bits {
    public static void main(String[] args) {
        int n = 37;
        System.out.println(Integer.toBinaryString(n));      // 100101
        System.out.println(Integer.parseInt("100101", 2));  // 37
        System.out.println(1 << 8);                         // 256 = 2^8 patterns
    }
}
```

`1 << 8` shifts the bit 1 left by eight places, which is $2^8$.

## 4. Pitfalls
- **Reading binary left to right as decimal.** `100101` is not one hundred thousand. Fix: always use place values.
- **Forgetting that n bits give 2ⁿ patterns, not n.** Adding one bit *doubles* the patterns.
- **Confusing a bit with a byte.** 1 byte = 8 bits.
- **Thinking binary is "how computers think".** It is just a notation; the number is the same in any base.

## 5. Try It
1. Write 100 in binary.
2. How many different messages can a 10-bit label carry?

<details><summary>Answer</summary>
1. 64 + 32 + 4 = 100, so `1100100`.
2. $2^{10} = 1024$.
</details>

## 6. Recall
Q: What does one bit represent?
A: One of two states (0 or 1), the answer to one yes/no question.

Q: How many patterns can n bits make?
A: $2^n$.

Q: What is each binary place worth compared to the place on its right?
A: Twice as much.

@@ 3 | TOPIC | Logarithms as Counting Halvings | See log base 2 as the number of times you can halve something | MUST
## 1. In Simple Words
Imagine a phone book with 1,000 pages. You open it in the middle, discard half, open the middle of what is left, discard half, and so on. How many times can you halve before one page remains? About **10**. That number, 10, is $\log_2 1000$ (roughly). A logarithm answers: "how many times do I halve (or double) to get there?"

It is the *reverse* of exponentiation. $2^{10} = 1024$ asks "what do I get after 10 doublings?"; $\log_2 1024 = 10$ asks "how many doublings did it take?"

## 2. How It Works
$$\log_2 n = k \iff 2^k = n$$

| n | 2 | 8 | 1,024 | 1,048,576 (~1 million) | ~1 billion |
|---|---|---|---|---|---|
| log₂ n | 1 | 3 | 10 | 20 | ~30 |

The key surprise: $\log_2 n$ grows **very slowly**. Doubling the input adds only 1 to the log. That is why an algorithm that halves its work each step (binary search) can handle a billion items in about 30 steps.

Useful rules:
- $\log_2(ab) = \log_2 a + \log_2 b$ (multiplying adds logs).
- $\log_2(2^k) = k$.
- Changing base multiplies by a constant: $\log_{10} n = \log_2 n / \log_2 10$. Because only a constant differs, in algorithm analysis we often write just "log n" without a base.
- Logs of non-powers are not whole numbers; $\log_2 100 \approx 6.64$.

## 3. Worked Example
How many halvings until a list of 100 items reaches size 1 (or less)? 100 → 50 → 25 → 12 → 6 → 3 → 1, which is 6 halvings, and $\lfloor \log_2 100 \rfloor = 6$.

```java
public class Halvings {
    static int halvings(int n) {
        int count = 0;
        while (n > 1) {
            n = n / 2;   // integer division drops the remainder
            count++;
        }
        return count;
    }
    public static void main(String[] args) {
        System.out.println(halvings(100));        // 6
        System.out.println(halvings(1_000_000));  // 19
        System.out.println(Math.log(100) / Math.log(2)); // 6.643856189774725
    }
}
```

Java has no `log2`; divide `Math.log` values to change base.

## 4. Pitfalls
- **Thinking log n is "close to n".** It is tiny. log₂ of a billion is about 30.
- **Mixing up log and exponent.** Doubling n *adds* 1 to log₂ n, while adding 1 to n *doubles* 2ⁿ. They are inverses, so they behave in opposite ways.
- **Using `Math.log` as if base 2.** In Java it is the natural log (base e).
- **Worrying about the base in Big-O.** All bases differ by a constant, so they are the same growth class.

## 5. Try It
1. What is $\log_2 4096$?
2. If one step halves the problem, about how many steps for 5 million items?

<details><summary>Answer</summary>
1. $4096 = 2^{12}$, so 12.
2. $2^{22} \approx 4.2$ million, $2^{23} \approx 8.4$ million, so about 22 to 23 steps.
</details>

## 6. Recall
Q: What does $\log_2 n$ count?
A: How many times you can halve n (or double up from 1) to reach n.

Q: What does doubling n do to $\log_2 n$?
A: It adds exactly 1.

Q: Why is the base irrelevant in Big-O?
A: Changing base multiplies by a constant factor, which Big-O ignores.

@@ 3 | TOPIC | Probability Basics | Calculate simple, independent and conditional probabilities | MUST
## 1. In Simple Words
Probability is a number between 0 and 1 that says how likely something is. Picture a jar of 10 marbles, 3 red and 7 blue. Reach in blindly: the chance of red is 3 out of 10. Probability is "favourable outcomes divided by all equally likely outcomes".

Cryptography uses probability to ask "how likely is a guess to work?", randomized algorithms use it to "bet" on a good answer, and information theory uses it to measure surprise.

## 2. How It Works
- **Basic rule:** $P(A) = \dfrac{\text{favourable}}{\text{total}}$, always between 0 (impossible) and 1 (certain).
- **Complement:** $P(\text{not } A) = 1 - P(A)$.
- **Independent events** (one does not affect the other), like two coin flips: $P(A \text{ and } B) = P(A)\cdot P(B)$.
- **Either-or for exclusive events:** $P(A \text{ or } B) = P(A) + P(B)$ if they cannot both happen.
- **Conditional probability** is the chance of A *given that B already happened*:
$$P(A \mid B) = \frac{P(A \text{ and } B)}{P(B)}$$
It "zooms in" on the world where B is true.

| Situation | Calculation |
|---|---|
| Fair coin shows heads | 1/2 |
| Two heads in a row | 1/2 × 1/2 = 1/4 |
| At least one head in two flips | 1 − 1/4 = 3/4 |
| Red marble, then another red (no replacement) | 3/10 × 2/9 = 1/15 |

The last row is *not independent*: the first draw changes the jar.

## 3. Worked Example
A box has 3 red and 7 blue marbles. Given that the first marble drawn was red (and kept out), what is the chance the second is red? The jar now has 9 marbles, 2 red, so $P = 2/9$. Compare this with simulation:

```java
import java.util.Random;

public class Marbles {
    public static void main(String[] args) {
        Random rnd = new Random(42);
        int firstRed = 0, bothRed = 0;
        for (int t = 0; t < 1_000_000; t++) {
            int red = 3, total = 10;
            if (rnd.nextInt(total) < red) {         // first draw red
                firstRed++;
                red--; total--;
                if (rnd.nextInt(total) < red) bothRed++;
            }
        }
        System.out.printf("P(second red | first red) ~ %.3f%n",
                (double) bothRed / firstRed);        // close to 0.222
    }
}
```

The estimate hovers near $2/9 \approx 0.222$ (exact digits depend on the generator).

## 4. Pitfalls
- **Multiplying dependent events as if independent.** Check whether the first outcome changes the second.
- **The gambler's fallacy.** After five heads, the next flip is still 1/2.
- **Confusing P(A|B) with P(B|A).** "Most pilots are men" is not "most men are pilots".
- **Forgetting probabilities sum to 1** across all possible outcomes.

## 5. Try It
1. Roll two fair dice. What is the chance both show 6?
2. A test has a 5% false-alarm rate. What is the chance of *no* false alarm in 3 independent tests?

<details><summary>Answer</summary>
1. 1/6 × 1/6 = 1/36.
2. $0.95^3 \approx 0.857$.
</details>

## 6. Recall
Q: What is $P(\text{not } A)$?
A: $1 - P(A)$.

Q: How do you combine two independent events with "and"?
A: Multiply their probabilities.

Q: What does $P(A \mid B)$ mean?
A: The probability of A given that B has already happened.

@@ 3 | TOPIC | Mathematical Induction | Prove a statement for every n by a base case and a step | SHOULD
## 1. In Simple Words
Picture an endless line of dominoes. If you can show (1) the **first** domino falls and (2) **any** falling domino knocks over the next one, then all of them fall. That is induction: prove a base case, prove the step "if true for k, then true for k+1", and the statement holds for every whole number.

We use it to prove things about recursion and loops, such as "this algorithm uses exactly $2^n - 1$ moves".

## 2. How It Works
To prove statement $S(n)$ for all $n \ge n_0$:
1. **Base case:** show $S(n_0)$ is true.
2. **Inductive hypothesis:** assume $S(k)$ is true for some $k \ge n_0$.
3. **Inductive step:** using that assumption, show $S(k+1)$ is true.

Why it is valid: $S(n_0)$ is true, which gives $S(n_0+1)$, which gives $S(n_0+2)$, and so on forever.

Classic target: $1 + 2 + \dots + n = \dfrac{n(n+1)}{2}$.

| Step | Work |
|---|---|
| Base (n = 1) | LHS = 1, RHS = 1·2/2 = 1 ✓ |
| Hypothesis | assume $1+\dots+k = k(k+1)/2$ |
| Step | $1+\dots+k+(k+1) = \dfrac{k(k+1)}{2} + (k+1) = \dfrac{(k+1)(k+2)}{2}$ ✓ |

## 3. Worked Example
Prove that $1 + 2 + 4 + \dots + 2^{n-1} = 2^n - 1$.

- Base n = 1: left side is 1, right side is $2^1 - 1 = 1$.
- Assume it holds for k: sum $= 2^k - 1$.
- For k+1, add the next term $2^k$: $(2^k - 1) + 2^k = 2\cdot 2^k - 1 = 2^{k+1} - 1$. ✓

This exact sum shows up in Towers of Hanoi. A quick Java sanity check (a check is not a proof, but it catches slips):

```java
public class SumCheck {
    public static void main(String[] args) {
        long sum = 0;
        for (int n = 1; n <= 10; n++) {
            sum += 1L << (n - 1);              // add 2^(n-1)
            System.out.println(n + ": " + sum + " == " + ((1L << n) - 1));
        }
    }
}
```

## 4. Pitfalls
- **Skipping the base case.** Without it you may "prove" false things.
- **Assuming what you want to prove** for k+1. Only assume it for k.
- **Algebra slip in the step.** Always finish by matching the exact form of $S(k+1)$.
- **Believing examples prove it.** Checking n = 1..10 is evidence, not a proof.

## 5. Try It
Prove by induction that $n < 2^n$ for all $n \ge 1$.

<details><summary>Answer</summary>
Base: 1 &lt; 2. Step: assume $k < 2^k$. Then $k + 1 < 2^k + 1 \le 2^k + 2^k = 2^{k+1}$, because $2^k \ge 1$.
</details>

## 6. Recall
Q: What two things does an induction proof need?
A: A base case and an inductive step showing S(k) implies S(k+1).

Q: What is the domino analogy?
A: The first domino falls and each falling domino knocks the next, so all fall.

Q: Why is checking many examples not a proof?
A: It cannot cover every n; induction covers all n.

@@ 3 | TOPIC | The Call Stack | Trace how function calls pile up and unwind in memory | MUST
## 1. In Simple Words
Imagine a stack of plates in a canteen. You put a new plate on top, and you can only take the top one off. When a function calls another function, the computer puts a "plate" (a **stack frame**) holding the caller's place and local variables on the pile. When the called function finishes, its plate comes off and the caller resumes exactly where it stopped.

Recursion makes this stack visible: every recursive call adds a plate.

## 2. How It Works
- Each call creates a **frame** with parameters, local variables, and a "return to here" address.
- Calls push frames; returns pop them (**LIFO**: last in, first out).
- Memory for the stack is limited. Too many nested calls cause a `StackOverflowError` in Java.
- A function's variables are private to its frame, so two active calls to the same method do not interfere.

```mermaid
flowchart TB
  A["main()"] --> B["a(2)"]
  B --> C["b(1)"]
  C --> D["c(0) returns"]
```

Calling order: main → a → b → c. Returning order is the reverse: c finishes first.

## 3. Worked Example
```java
public class StackDemo {
    static int c(int x) { System.out.println("c " + x); return x + 1; }
    static int b(int x) { System.out.println("b " + x); return c(x - 1) * 2; }
    static int a(int x) { System.out.println("a " + x); return b(x - 1) + 10; }

    public static void main(String[] args) {
        System.out.println("result " + a(2));
    }
}
```

Output:
```
a 2
b 1
c 0
result 12
```
Trace: `a(2)` calls `b(1)`, which calls `c(0)`, which returns 1. `b` returns 1·2 = 2. `a` returns 2 + 10 = 12. The prints show calls going *in*; the returns happen on the way *out*.

## 4. Pitfalls
- **Thinking a call "forgets" the caller.** The stack keeps the caller's place.
- **Infinite recursion.** No base case means frames pile until `StackOverflowError`. Fix: guarantee progress to a base case.
- **Assuming variables are shared across calls.** Each frame has its own copy (objects on the heap are shared through references).
- **Believing deep recursion is free.** Each frame costs memory; Java's default stack allows roughly thousands to tens of thousands of frames (varies by JVM).

## 5. Try It
Draw the stack at the deepest moment of `a(2)` above. How many frames exist?

<details><summary>Answer</summary>
Four frames: main, a, b, c (top).
</details>

## 6. Recall
Q: What order does the call stack use?
A: LIFO, last in first out.

Q: What error shows when recursion never stops?
A: `StackOverflowError`.

Q: What does a stack frame hold?
A: Parameters, local variables and where to resume in the caller.
