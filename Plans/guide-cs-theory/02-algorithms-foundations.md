@@ 1 | MODULE | Phase 1 — Algorithms | What algorithms are, how to measure them, and the classic searching, sorting, recursion and graph algorithms |
An algorithm is a precise recipe for solving a problem. This phase teaches you to write one, prove it works, and predict how fast it will be before you run it. We start with a guessing game and binary search, learn the language of growth (Big-O, Big-Omega, Big-Theta), then study sorting (selection, insertion, merge, quick), recursion and Towers of Hanoi, and finish with graphs and breadth-first search.

The thread running through all of it: **the same problem can have a slow and a fast algorithm, and the difference grows enormous as inputs grow.** Searching a billion sorted items takes about 30 steps with binary search, versus up to a billion with a naive scan.

**Path:** 1.1 Intro, 1.2 Binary search, 1.3 Asymptotic notation, 1.4 to 1.5 simple sorts, 1.6 to 1.7 recursion, 1.8 to 1.9 fast sorts, 1.10 to 1.11 graphs, 1.12 further learning.

@@ 2 | MODULE | 1.1 Intro to algorithms | What an algorithm is and how we know it is correct |
This lesson answers "what is an algorithm and why should you care?" using a guessing game and route-finding, then shows how to argue that an algorithm is correct. Guiding question: how do I know a procedure always works, not just on the examples I tried?

@@ 3 | TOPIC | What an Algorithm Is | Define an algorithm and spot its properties in everyday tasks | MUST
## 1. In Simple Words
An algorithm is a **recipe**. A good recipe lists exact steps, uses clear ingredients (input), and ends with a finished dish (output). It does not say "cook until it feels right"; every step is unambiguous, and it eventually stops.

Your phone's map app uses a route-finding algorithm. A teacher picking a student by drawing names from a hat uses another. Learning to *design* and *compare* recipes is the whole point of this phase.

## 2. How It Works
An algorithm has these properties:

| Property | Meaning |
|---|---|
| Input | zero or more values it starts with |
| Output | at least one result |
| Definite | each step is precise |
| Finite | it stops after a limited number of steps |
| Effective | each step is simple enough to actually carry out |

**The guessing game.** I think of a number from 1 to 100. You may ask "is it higher or lower than X?". Strategy A (guess 1, 2, 3...) can take 100 guesses. Strategy B (always guess the middle of the remaining range) needs at most 7. Both are algorithms; B is *better* because it uses fewer steps.

**Route-finding.** Given a map, find the shortest path from A to B. The input is a map, the output a path. Several algorithms exist; they differ in speed and in what maps they handle. (You will meet the unweighted version, BFS, near the end of this phase.)

We judge algorithms on **correctness** (right answer) and **efficiency** (time and memory).

## 3. Worked Example
Algorithm "largest in an array":
1. Let `best` be the first element.
2. For each remaining element, if it is bigger than `best`, replace `best`.
3. Return `best`.

```java
public class Largest {
    static int largest(int[] a) {
        int best = a[0];
        for (int i = 1; i < a.length; i++) {
            if (a[i] > best) best = a[i];
        }
        return best;
    }
    public static void main(String[] args) {
        System.out.println(largest(new int[]{4, 9, 2, 7})); // 9
    }
}
```

It is definite, finite (the loop runs `length - 1` times), and always correct for a non-empty array.

## 4. Pitfalls
- **Vague steps** such as "pick a good one". Fix: define "good" exactly.
- **Forgetting the empty input.** `largest(new int[0])` crashes. Decide what should happen.
- **Equating "works on my test" with correct.** See the next topic on correctness.
- **Thinking only code is an algorithm.** The idea comes first; code is one way to write it.

## 5. Try It
Write the steps (not code) to find whether a word appears in an unsorted list. How many comparisons in the worst case for 1,000 words?

<details><summary>Answer</summary>
Compare the target with each word in turn; stop when found. Worst case (absent or last): 1,000 comparisons.
</details>

## 6. Recall
Q: What is an algorithm?
A: A finite, precise sequence of steps that turns input into output.

Q: What two things do we judge an algorithm on?
A: Correctness and efficiency.

Q: Why is "guess the middle" better than guessing 1, 2, 3?
A: It halves the possibilities each time, needing at most about 7 guesses instead of 100.

@@ 3 | TOPIC | Correctness and Loop Invariants | Argue that a loop-based algorithm is correct using an invariant | SHOULD
## 1. In Simple Words
Picture a cashier counting a pile of cash. After counting each note, they keep a running total in mind: "so far, the total of the notes I have counted is X". That sentence stays true after *every* note. It is a **loop invariant**: a fact that is true before the loop, stays true after each pass, and, when the loop ends, tells you the answer.

## 2. How It Works
To prove a loop correct, show three things:
1. **Initialization:** the invariant is true before the first pass.
2. **Maintenance:** if it is true before a pass, it is true after.
3. **Termination:** when the loop stops, the invariant plus the stop condition gives the desired result.

It is induction applied to loops: initialization is the base case, maintenance is the step.

For `largest` from the last topic, the invariant is: *"At the start of each pass with index i, `best` is the largest of `a[0..i-1]`."*

| Check | Argument |
|---|---|
| Initialization | i = 1, `best = a[0]` is the largest of `a[0..0]` |
| Maintenance | the pass compares `a[i]` with `best` and keeps the larger, so `best` is the largest of `a[0..i]` |
| Termination | at i = length, `best` is the largest of the whole array |

## 3. Worked Example
Prove `sum` is correct.

```java
static int sum(int[] a) {
    int total = 0;
    for (int i = 0; i < a.length; i++) {
        total += a[i];
    }
    return total;
}
```

Invariant: "at the start of the pass for index i, `total` = a[0] + ... + a[i-1]". Before the loop (i = 0) the sum of nothing is 0, matching `total = 0`. Each pass adds `a[i]`, so the invariant holds for i+1. When i = length, `total` is the sum of the entire array. Done.

You can also make the invariant executable during testing with Java's `assert` (run with `java -ea`), but the proof is what gives confidence for all inputs.

## 4. Pitfalls
- **An invariant that is too weak** (true, but does not help conclude). Fix: it must combine with the exit condition to give the goal.
- **Off-by-one in the invariant** ("up to i" vs "before i"). Fix: say exactly which indices.
- **Skipping termination.** A loop may be "correct" yet never stop.
- **Testing only a few inputs** and calling it proof.

## 5. Try It
State a loop invariant for a loop that computes $n!$ with `result *= i` for `i = 1..n`.

<details><summary>Answer</summary>
At the start of the pass with value i, `result` = (i − 1)!.
</details>

## 6. Recall
Q: What is a loop invariant?
A: A statement that is true before the loop and after every pass.

Q: What three steps prove a loop correct?
A: Initialization, maintenance, termination.

Q: Which proof technique does an invariant resemble?
A: Induction.

@@ 2 | MODULE | 1.2 Binary search | Finding a value in sorted data by halving the range |
Binary search is the first algorithm that shows why efficiency matters. You will implement it and then count exactly how many steps it needs. Guiding question: how can we find one item among a billion in about thirty looks?

@@ 3 | TOPIC | Binary Search | Implement binary search on a sorted array | MUST
## 1. In Simple Words
Open a dictionary to find "mango". You do not start at page one. You open near the middle, see "L", realise "mango" comes later, and throw away the first half. Repeat on the remaining half. Each look *halves* what is left.

That is binary search: **it works only if the data is sorted**, because sortedness lets one comparison rule out half.

## 2. How It Works
Keep two indices, `low` and `high`, that bound where the target could still be.
1. Compute `mid = low + (high - low) / 2`.
2. If `a[mid]` equals the target, return `mid`.
3. If `a[mid]` is less than the target, the target must be to the right: `low = mid + 1`.
4. Otherwise it must be to the left: `high = mid - 1`.
5. If `low > high`, the target is not present: return -1.

```mermaid
flowchart LR
  A["Range low..high"] --> B{"a[mid] vs target"}
  B -->|"equal"| C["found"]
  B -->|"less"| D["search right half"]
  B -->|"greater"| E["search left half"]
```

Why `low + (high - low) / 2` rather than `(low + high) / 2`? With huge arrays, `low + high` can overflow `int` and go negative. The first form cannot.

## 3. Worked Example
Find 23 in `[2, 5, 8, 12, 16, 23, 38, 56, 72, 91]` (indices 0 to 9).

| Step | low | high | mid | a[mid] | Decision |
|---|---|---|---|---|---|
| 1 | 0 | 9 | 4 | 16 | 16 < 23, go right, low = 5 |
| 2 | 5 | 9 | 7 | 56 | 56 > 23, go left, high = 6 |
| 3 | 5 | 6 | 5 | 23 | found at index 5 |

```java
public class BinarySearch {
    static int search(int[] a, int target) {
        int low = 0, high = a.length - 1;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            if (a[mid] == target) return mid;
            else if (a[mid] < target) low = mid + 1;
            else high = mid - 1;
        }
        return -1;
    }
    public static void main(String[] args) {
        int[] a = {2, 5, 8, 12, 16, 23, 38, 56, 72, 91};
        System.out.println(search(a, 23)); // 5
        System.out.println(search(a, 7));  // -1
    }
}
```

## 4. Pitfalls
- **Unsorted input.** The result is meaningless. Fix: sort first, or use a different method.
- **`low < high` instead of `low <= high`.** You skip the last candidate. Fix: use `<=` with `mid ± 1` updates.
- **`low = mid` instead of `mid + 1`.** This can loop forever.
- **Overflow in `(low + high) / 2`.** Use the safe formula.

## 5. Try It
Trace a search for 91 in the array above. How many comparisons?

<details><summary>Answer</summary>
mid = 4 (16, go right), mid = 7 (56, go right), mid = 8 (72, go right), mid = 9 (91, found). 4 comparisons.
</details>

## 6. Recall
Q: What must be true of the array for binary search?
A: It must be sorted.

Q: What does each step do to the search range?
A: It halves it.

Q: Why write `mid = low + (high - low) / 2`?
A: To avoid integer overflow of `low + high`.

@@ 3 | TOPIC | Running Time of Binary Search | Derive that binary search takes about log2 n steps | MUST
## 1. In Simple Words
How many times can you cut a chocolate bar in half before only one square remains? For 16 squares: 16, 8, 4, 2, 1, so 4 cuts. Binary search is exactly that: each comparison cuts the remaining candidates in half, so the number of steps is how many times n can be halved.

## 2. How It Works
Start with n candidates. After 1 step at most $n/2$ remain, after 2 steps at most $n/4$, after $k$ steps at most $n/2^k$. We stop when at most 1 remains:
$$\frac{n}{2^k} \le 1 \;\Rightarrow\; k \ge \log_2 n$$
Counting the final successful comparison, the worst case is $\lfloor \log_2 n \rfloor + 1$ comparisons.

| n | Linear search (worst) | Binary search (worst) |
|---|---|---|
| 8 | 8 | 4 |
| 1,000 | 1,000 | 10 |
| 1,000,000 | 1,000,000 | 20 |
| 1,000,000,000 | 1,000,000,000 | 30 |

Doubling the data adds *one* extra step. We write the growth as $O(\log n)$. Space is $O(1)$ for the loop version (only a few variables).

The catch: the data must already be sorted. Sorting costs more than one search, so binary search shines when you search the same data many times.

## 3. Worked Example
Count steps by instrumenting the code for n = 1,000,000.

```java
public class CountSteps {
    static int steps(int n) {
        int low = 0, high = n - 1, count = 0;
        int target = n; // larger than any element: worst case, never found
        while (low <= high) {
            int mid = low + (high - low) / 2;
            count++;
            if (mid < target) low = mid + 1; // pretend a[mid] < target
            else high = mid - 1;
        }
        return count;
    }
    public static void main(String[] args) {
        System.out.println(steps(1_000_000)); // 20
    }
}
```

The theory predicts $\lfloor \log_2 1{,}000{,}000 \rfloor + 1 = 19 + 1 = 20$. Matches.

## 4. Pitfalls
- **Saying "log n steps" means exactly log n.** It is an upper-bound growth rate; the exact count is the floor plus 1.
- **Forgetting the sort cost.** One search on unsorted data: linear scan is cheaper than sort plus search.
- **Mixing log bases.** In Big-O the base does not matter.
- **Assuming it helps with small n.** For 10 items, the difference is negligible.

## 5. Try It
A sorted list holds 5,000 customers. What is the most comparisons binary search needs?

<details><summary>Answer</summary>
$\lfloor \log_2 5000 \rfloor + 1 = 12 + 1 = 13$ (since $2^{12} = 4096 \le 5000 < 8192$).
</details>

## 6. Recall
Q: What is the worst-case time of binary search?
A: $O(\log n)$, about $\log_2 n$ comparisons.

Q: What does doubling n do to the number of steps?
A: It adds one step.

Q: What condition is required before searching?
A: The data must be sorted.

@@ 2 | MODULE | 1.3 Asymptotic notation | The language for describing how running time grows |
Seconds depend on the machine; growth rates do not. Asymptotic notation lets us say "this algorithm grows like n squared" regardless of hardware. We cover why growth beats stopwatch time, then Big-O, Big-Omega and Big-Theta, how to compare functions, and best, worst and average cases. Guiding question: when input size doubles, what happens to the running time?

@@ 3 | TOPIC | Why Growth Rate Beats Stopwatch Time | See why we ignore constants and compare functions by growth | MUST
## 1. In Simple Words
Two couriers deliver parcels. Courier A is a cyclist: slow start (a 10-minute sign-in) but gains 1 km every 2 minutes. Courier B is a motorbike with no sign-in but a bumpy road costing a lot per km as distance grows. For a short trip, B wins. For a very long trip, A wins, forever. What matters in the long run is **how the cost grows**, not the small fixed costs.

## 2. How It Works
We count the **number of basic operations** as a function of input size n, then keep only the **dominant term** and drop constant multipliers.

| Exact count | Simplified growth |
|---|---|
| $3n + 5$ | $n$ (linear) |
| $2n^2 + 100n + 7$ | $n^2$ (quadratic) |
| $5\log n + 40$ | $\log n$ |
| $7$ | $1$ (constant) |

Why drop constants? A faster computer multiplies all times by a constant, so constants describe the *machine*, not the *algorithm*. Why drop low-order terms? For large n, $n^2$ swamps $100n$.

Common growth classes, slowest-growing first:
$1 < \log n < n < n\log n < n^2 < n^3 < 2^n < n!$

| n | log n | n | n log n | n² | 2ⁿ |
|---|---|---|---|---|---|
| 10 | 3 | 10 | 33 | 100 | 1,024 |
| 100 | 7 | 100 | 664 | 10,000 | 1.3×10³⁰ |
| 1,000 | 10 | 1,000 | 9,966 | 1,000,000 | astronomically large |

## 3. Worked Example
Compare $f(n) = 100n$ and $g(n) = n^2$.

```java
public class Crossover {
    public static void main(String[] args) {
        for (int n : new int[]{10, 50, 100, 101, 1000}) {
            long f = 100L * n;
            long g = (long) n * n;
            System.out.println(n + ": f=" + f + " g=" + g + " -> "
                    + (f < g ? "f cheaper" : f == g ? "equal" : "g cheaper"));
        }
    }
}
```

Output:
```
10: f=1000 g=100 -> g cheaper
50: f=5000 g=2500 -> g cheaper
100: f=10000 g=10000 -> equal
101: f=10100 g=10201 -> f cheaper
1000: f=100000 g=1000000 -> f cheaper
```
Beyond n = 100 the linear one always wins, even with a big constant.

## 4. Pitfalls
- **Believing a smaller constant wins.** It wins only for small n.
- **Ignoring n entirely.** If n is always tiny, a "slow" algorithm may be fine.
- **Dropping terms too early.** Keep them while counting; drop only when summarising.
- **Confusing growth with speed.** A $\log n$ algorithm can still be slower on a particular small input.

## 5. Try It
Simplify $4n^3 + 30n^2 + 9$ to its growth class. Then say which is faster for large n: $n\log n$ or $n^2$.

<details><summary>Answer</summary>
Cubic ($n^3$). $n \log n$ grows slower, so it is faster for large n.
</details>

## 6. Recall
Q: Why do we drop constant factors?
A: They depend on the machine, not on how the algorithm scales.

Q: Which term do we keep in $2n^2 + 100n$?
A: $n^2$, the dominant term.

Q: Order these: $n^2$, $\log n$, $n$.
A: $\log n < n < n^2$.

@@ 3 | TOPIC | Big-O, Big-Omega and Big-Theta | Use the three bounds to describe upper, lower and tight growth | MUST
## 1. In Simple Words
Think about travel time to the airport. "It takes **at most** 90 minutes" is an upper bound (Big-O). "It takes **at least** 40 minutes" is a lower bound (Big-Omega). If both are about an hour, "it takes about an hour" is a tight bound (Big-Theta). Each notation is a statement about a function's growth, not a single number.

## 2. How It Works
Let $f(n)$ be the running time.

- **Big-O (upper bound):** $f(n) = O(g(n))$ if, for large enough n, $f(n) \le c\cdot g(n)$ for some constant $c > 0$. "Grows no faster than g."
- **Big-Omega (lower bound):** $f(n) = \Omega(g(n))$ if $f(n) \ge c\cdot g(n)$ for large n. "Grows at least as fast as g."
- **Big-Theta (tight bound):** $f(n) = \Theta(g(n))$ if both hold: g bounds f from above and below. "Grows like g."

```mermaid
flowchart LR
  O["O(g): ceiling"] --- T["Theta(g): both"]
  W["Omega(g): floor"] --- T
```

| Notation | Says | Example for $f(n) = 3n + 5$ |
|---|---|---|
| $O(n)$ | at most linear | true |
| $O(n^2)$ | at most quadratic | true but loose |
| $\Omega(n)$ | at least linear | true |
| $\Theta(n)$ | exactly linear growth | true, the best description |

Big-O is loose by nature: if $f = O(n)$ then also $f = O(n^2)$. Prefer the **tightest** bound, i.e. Theta when you can.

## 3. Worked Example
Show $3n + 5 = O(n)$. We need $c$ and $n_0$ with $3n + 5 \le c n$ for all $n \ge n_0$. Take $c = 4$ and $n_0 = 5$: $3n + 5 \le 3n + n = 4n$ whenever $n \ge 5$. ✓

Check the same function is $\Omega(n)$: $3n + 5 \ge 3n$ for all $n$, so $c = 3$ works. Both bounds hold, so $3n + 5 = \Theta(n)$.

A code example that matches the maths:

```java
static int countPairs(int[] a) {          // Theta(n^2)
    int count = 0;
    for (int i = 0; i < a.length; i++)       // n times
        for (int j = i + 1; j < a.length; j++) // about n/2 on average
            count++;
    return count;                          // n(n-1)/2 pairs
}
```
The total is $n(n-1)/2 = \tfrac{1}{2}n^2 - \tfrac{1}{2}n$, which is $\Theta(n^2)$.

## 4. Pitfalls
- **"Big-O means worst case."** No. Big-O is an upper bound on *any* function; worst case is a separate idea (next topics).
- **Treating $=$ as true equality.** "$f = O(g)$" really means "f belongs to the family bounded by g".
- **Giving a loose bound without saying.** "It is $O(n^3)$" is true but unhelpful for a linear algorithm.
- **Forgetting the "large n" part.** The definitions only demand the inequality beyond some $n_0$.

## 5. Try It
Is $5n^2 + 2n = \Theta(n^2)$? Is it $O(n^3)$?

<details><summary>Answer</summary>
Yes: $5n^2 \le 5n^2 + 2n \le 7n^2$ for $n \ge 1$. It is also $O(n^3)$ (true, but not tight).
</details>

## 6. Recall
Q: What does $f = O(g)$ mean?
A: For large n, f is at most a constant times g (an upper bound).

Q: What does $\Theta(g)$ assert?
A: f is bounded above and below by constant multiples of g, a tight bound.

Q: Is $O(n)$ also $O(n^2)$?
A: Yes, since linear growth is also bounded by quadratic; the bound is just loose.

@@ 3 | TOPIC | Best, Worst and Average Case | Separate the case analysis from the O, Omega and Theta symbols | SHOULD
## 1. In Simple Words
Looking for your house key in a bag of 10 items: lucky day, it is the first thing you touch (**best case**); unlucky day, it is the last (**worst case**); on a typical day you check about half (**average case**). The notations (O, Ω, Θ) describe *how a count grows*; best/worst/average say *which situation* you are counting.

## 2. How It Works
For an algorithm, the amount of work depends on the *specific input*, not just its size n. So we define:

| Case | Question | Linear search for a key in n items |
|---|---|---|
| Best | what is the least work for any input of size n? | 1 comparison (first item) |
| Worst | what is the most? | n comparisons (last or absent) |
| Average | what is the expected work over a stated distribution of inputs? | about n/2 if the key is present and equally likely anywhere |

You can attach any notation to any case: "the worst case is $\Theta(n)$" is a precise statement. "The best case is $\Theta(1)$" is also precise.

We usually quote the **worst case**, since it is a guarantee. Average case needs assumptions about the inputs; best case is rarely informative alone.

## 3. Worked Example
```java
public class Linear {
    static int comparisons;
    static int find(int[] a, int key) {
        comparisons = 0;
        for (int i = 0; i < a.length; i++) {
            comparisons++;
            if (a[i] == key) return i;
        }
        return -1;
    }
    public static void main(String[] args) {
        int[] a = {7, 3, 9, 1, 5};
        find(a, 7); System.out.println("best:  " + comparisons);  // 1
        find(a, 5); System.out.println("worst: " + comparisons);  // 5
        find(a, 8); System.out.println("absent:" + comparisons);  // 5
    }
}
```

Average (key present, uniformly random position): $(1 + 2 + \dots + n)/n = (n+1)/2$ comparisons, which is $\Theta(n)$.

## 4. Pitfalls
- **Equating "average" with "typical input".** Average is relative to an assumed distribution; state it.
- **Using best case as a selling point.** It hides bad behaviour.
- **Thinking worst case = Big-O and best case = Big-Omega.** Not fixed pairs; you can state O and Ω for each case.
- **Ignoring that the worst case may be rare** (e.g. quicksort), which is why randomised methods exist.

## 5. Try It
For binary search, what is the best case and the worst case?

<details><summary>Answer</summary>
Best: the target is at the first `mid`, 1 comparison, $\Theta(1)$. Worst: $\Theta(\log n)$.
</details>

## 6. Recall
Q: What are the three cases?
A: Best, worst and average case, each describing which input of size n we count.

Q: Which is usually quoted as a guarantee?
A: The worst case.

Q: Can Θ describe a best case?
A: Yes; notations and cases are independent choices.

@@ 2 | MODULE | 1.4 Selection sort | A first, simple sorting algorithm |
Sorting puts data in order, which makes searching fast and many other tasks easier. Selection sort is the most intuitive way to do it. We build it from tiny helpers (swap, find minimum), then analyse it. Guiding question: how much work does the simplest strategy cost?

@@ 3 | TOPIC | Selection Sort and Its Analysis | Implement selection sort and prove it takes quadratic time | MUST
## 1. In Simple Words
Line up kids by height. Scan the whole row, pick the **shortest**, and move them to the front. Then scan the *rest*, pick the shortest, move them to position two. Keep going. Each round "selects" the next smallest and fixes it in place.

## 2. How It Works
Sorting means rearranging so each element is less than or equal to the next. Two helpers do the work:

1. **swap(a, i, j):** exchange two elements using a temporary variable.
2. **indexOfMin(a, start):** the index of the smallest element in `a[start..end]`.

Algorithm: for each position `i` from 0 to n-2, find the smallest element in `a[i..n-1]` and swap it into position `i`.

Invariant: after pass `i`, the first `i+1` positions hold the smallest `i+1` elements in sorted order.

**Analysis.** Pass 0 scans n elements, pass 1 scans n-1, and so on. Total comparisons:
$$(n-1) + (n-2) + \dots + 1 = \frac{n(n-1)}{2}$$
That is $\Theta(n^2)$ in the best, worst *and* average case, because the scan happens regardless of the input order. Swaps are at most n-1. Space: $O(1)$ (in place).

## 3. Worked Example
Sort `[64, 25, 12, 22, 11]`.

| Pass | Array after pass | Moved |
|---|---|---|
| start | 64 25 12 22 11 | |
| 0 | **11** 25 12 22 64 | min 11 swapped with 64 |
| 1 | 11 **12** 25 22 64 | |
| 2 | 11 12 **22** 25 64 | |
| 3 | 11 12 22 **25** 64 | |

```java
import java.util.Arrays;

public class SelectionSort {
    static void swap(int[] a, int i, int j) {
        int t = a[i]; a[i] = a[j]; a[j] = t;
    }
    static int indexOfMin(int[] a, int start) {
        int min = start;
        for (int i = start + 1; i < a.length; i++)
            if (a[i] < a[min]) min = i;
        return min;
    }
    static void sort(int[] a) {
        for (int i = 0; i < a.length - 1; i++)
            swap(a, i, indexOfMin(a, i));
    }
    public static void main(String[] args) {
        int[] a = {64, 25, 12, 22, 11};
        sort(a);
        System.out.println(Arrays.toString(a)); // [11, 12, 22, 25, 64]
    }
}
```

Project idea (optional): print the array after each pass, or draw it as bars to build a visualiser.

## 4. Pitfalls
- **Swapping without a temp variable** (`a[i] = a[j]; a[j] = a[i];` loses a value).
- **Scanning from `i` instead of `i + 1`** is harmless but wastes one comparison.
- **Thinking it is fast on sorted input.** It is still $\Theta(n^2)$.
- **Assuming it is stable.** Selection sort can reorder equal items.

## 5. Try It
How many comparisons does selection sort make on 10 elements?

<details><summary>Answer</summary>
$10 \cdot 9 / 2 = 45$, regardless of order.
</details>

## 6. Recall
Q: What does each pass of selection sort do?
A: Finds the minimum of the unsorted part and swaps it to the front of that part.

Q: What is its running time?
A: $\Theta(n^2)$ in all cases.

Q: How many swaps at most?
A: n − 1.

@@ 2 | MODULE | 1.5 Insertion sort | Sorting by inserting each card into place |
Insertion sort is how most people sort a hand of playing cards. It is also adaptive: it runs faster on nearly sorted data. Guiding question: can an algorithm exploit existing order?

@@ 3 | TOPIC | Insertion Sort and Stability | Implement insertion sort, analyse best and worst case, and define stability | MUST
## 1. In Simple Words
You are dealt playing cards one at a time. For each new card, you slide it leftwards through the cards already in your hand until it fits. Your left hand always holds a sorted group; the right hand holds the unsorted rest.

## 2. How It Works
Maintain a sorted prefix `a[0..i-1]`. Take `a[i]` (the **key**), shift every larger element in the prefix one place right, and drop the key into the gap.

Invariant: before pass `i`, `a[0..i-1]` contains the original first i elements in sorted order.

**Analysis.**
- **Best case** (already sorted): each pass does one comparison. $\Theta(n)$.
- **Worst case** (reverse sorted): pass `i` shifts all `i` elements. Total $1 + 2 + \dots + (n-1) = n(n-1)/2$, which is $\Theta(n^2)$.
- **Average case:** about half the worst case, still $\Theta(n^2)$.
- Space: $O(1)$, in place.

**Stability.** A sort is *stable* if equal keys keep their original relative order. Insertion sort is stable when it shifts only elements *strictly greater* than the key. Stability matters when sorting by one field after another (sort by name, then stably by city).

| Algorithm | Best | Worst | Stable |
|---|---|---|---|
| Selection | Θ(n²) | Θ(n²) | no (typically) |
| Insertion | Θ(n) | Θ(n²) | yes |

## 3. Worked Example
Sort `[5, 2, 4, 6, 1]`. Brackets mark the sorted prefix.

| Pass | Key | Result |
|---|---|---|
| 1 | 2 | [2 5] 4 6 1 |
| 2 | 4 | [2 4 5] 6 1 |
| 3 | 6 | [2 4 5 6] 1 |
| 4 | 1 | [1 2 4 5 6] |

```java
import java.util.Arrays;

public class InsertionSort {
    static void sort(int[] a) {
        for (int i = 1; i < a.length; i++) {
            int key = a[i];
            int j = i - 1;
            while (j >= 0 && a[j] > key) {  // strictly greater: keeps it stable
                a[j + 1] = a[j];
                j--;
            }
            a[j + 1] = key;
        }
    }
    public static void main(String[] args) {
        int[] a = {5, 2, 4, 6, 1};
        sort(a);
        System.out.println(Arrays.toString(a)); // [1, 2, 4, 5, 6]
    }
}
```

## 4. Pitfalls
- **`a[j] >= key` in the loop.** That breaks stability and does extra work.
- **Checking `a[j]` before `j >= 0`.** Fix: put `j >= 0` first so you do not read index -1.
- **Overwriting the key.** Save it in a variable before shifting.
- **Forgetting it is great for small or nearly sorted data.** Real libraries use it for small chunks.

## 5. Try It
How many shifts does insertion sort perform on `[4, 3, 2, 1]`?

<details><summary>Answer</summary>
Pass 1: 1 shift, pass 2: 2, pass 3: 3. Total 6, which is 4·3/2.
</details>

## 6. Recall
Q: What is insertion sort's best-case time and when does it occur?
A: $\Theta(n)$ on already sorted input.

Q: What does "stable" mean?
A: Equal items keep their original relative order.

Q: What is the worst case?
A: $\Theta(n^2)$, for reverse sorted input.
