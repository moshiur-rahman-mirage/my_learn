@@ 2 | MODULE | 1.6 Recursive algorithms | Solving a problem by solving smaller copies of itself |
Recursion is a function calling itself on a smaller input. It looks like magic until you see the pattern: a **base case** that stops, and a **recursive case** that makes progress. This lesson covers factorial, palindromes, powers, branching recursion with the Sierpinski gasket, and how to avoid wasted repeat work. Guiding question: how can a function trust a smaller version of itself?

@@ 3 | TOPIC | Recursion and the Factorial Function | Write factorial iteratively and recursively and see the base and recursive cases | MUST
## 1. In Simple Words
Russian nesting dolls: to know how many dolls are inside, open the outer one, and ask the same question about the doll inside. The smallest doll cannot be opened (the **base case**). Every other doll answers "1 + the answer for the doll inside" (the **recursive case**).

Factorial fits perfectly: $5! = 5 \times 4!$, and $4! = 4 \times 3!$, down to $1! = 1$.

## 2. How It Works
$n! = n \times (n-1) \times \dots \times 1$, with $0! = 1$. Two ways to compute:

**Iterative:** a loop multiplies a running product.

**Recursive:** $n! = n \cdot (n-1)!$ with base case $0! = 1$.

Every recursive function needs:
1. **Base case(s):** inputs answered directly.
2. **Recursive case:** reduces to a *smaller* problem of the same type.
3. **Progress:** each call moves toward a base case.

The call stack (see Phase 0) holds each pending multiplication until the base case returns, then the answers multiply on the way back.

```mermaid
flowchart TB
  A["fact(3) = 3 * fact(2)"] --> B["fact(2) = 2 * fact(1)"]
  B --> C["fact(1) = 1 * fact(0)"]
  C --> D["fact(0) = 1"]
```

Cost: $n$ calls, so $\Theta(n)$ time and $\Theta(n)$ stack space for the recursive version, versus $O(1)$ extra space for the loop.

## 3. Worked Example
Unwind `fact(4)`: $4 \cdot (3 \cdot (2 \cdot (1 \cdot 1))) = 24$.

```java
public class Factorial {
    static long iterative(int n) {
        long result = 1;
        for (int i = 2; i <= n; i++) result *= i;
        return result;
    }
    static long recursive(int n) {
        if (n == 0) return 1;            // base case
        return n * recursive(n - 1);     // recursive case
    }
    public static void main(String[] args) {
        System.out.println(iterative(5));  // 120
        System.out.println(recursive(5));  // 120
        System.out.println(recursive(20)); // 2432902008176640000
    }
}
```

`long` overflows after 20!. For bigger values use `BigInteger`.

## 4. Pitfalls
- **Missing base case.** `StackOverflowError`. Fix: write the base case first.
- **Wrong direction** (`recursive(n + 1)`): no progress. Fix: check the argument shrinks.
- **Assuming recursion is always faster or slower.** It trades clarity for stack memory.
- **Integer overflow.** 21! exceeds `long`. Fix: `BigInteger` or limit n.

## 5. Try It
Write a recursive method `sumTo(n)` returning 1 + 2 + ... + n.

<details><summary>Answer</summary>
`static int sumTo(int n) { if (n == 0) return 0; return n + sumTo(n - 1); }`
</details>

## 6. Recall
Q: What two parts does every recursive function need?
A: A base case and a recursive case that moves toward it.

Q: What is 0! by convention?
A: 1.

Q: What extra cost does recursion have compared with a loop?
A: Stack space, one frame per pending call.

@@ 3 | TOPIC | Properties of Recursive Algorithms and Recursion on Strings | Check recursion is well-formed and use it to test palindromes | MUST
## 1. In Simple Words
To check whether a word reads the same backwards (a **palindrome**), compare the first and last letters. If they differ, it is not one. If they match, peel both off and ask the same question about what remains. The leftover word is a smaller copy of the same problem, like peeling an onion.

## 2. How It Works
A well-formed recursive algorithm obeys three laws:
1. It has a **base case** that does not recurse.
2. It **changes state toward** the base case.
3. It **calls itself** on the smaller problem.

Palindrome recursion:
- Base cases: a string of length 0 or 1 *is* a palindrome.
- Recursive case: if first and last characters are equal, the answer is whether the *middle* (without both ends) is a palindrome; otherwise false.

Each call shrinks the string by 2, so about $n/2$ calls: $\Theta(n)$ time. Careful: `substring` copies characters in Java, making the naive version $\Theta(n^2)$ in the worst case. Passing indices avoids copying.

| Input | First/last | Next call |
|---|---|---|
| racecar | r = r | aceca |
| aceca | a = a | cec |
| cec | c = c | e |
| e | base case | true |

## 3. Worked Example
```java
public class Palindrome {
    static boolean isPal(String s, int lo, int hi) {
        if (lo >= hi) return true;                  // 0 or 1 characters left
        if (s.charAt(lo) != s.charAt(hi)) return false;
        return isPal(s, lo + 1, hi - 1);            // shrink by 2
    }
    static boolean isPalindrome(String s) {
        return isPal(s, 0, s.length() - 1);
    }
    public static void main(String[] args) {
        System.out.println(isPalindrome("racecar")); // true
        System.out.println(isPalindrome("level"));   // true
        System.out.println(isPalindrome("hello"));   // false
        System.out.println(isPalindrome(""));        // true
    }
}
```
Index arguments keep each call $O(1)$, so the total is $\Theta(n)$.

## 4. Pitfalls
- **Ignoring case and spaces.** "A man a plan..." needs cleaning first (`toLowerCase`, remove non-letters).
- **Base case only for length 0.** An odd-length string reaches length 1; handle `lo >= hi`.
- **Copying substrings each call** raises hidden cost.
- **Not shrinking enough** (e.g. recursing on the same string).

## 5. Try It
Trace `isPalindrome("abca")`.

<details><summary>Answer</summary>
lo=0, hi=3: 'a' = 'a', recurse. lo=1, hi=2: 'b' ≠ 'c', return false.
</details>

## 6. Recall
Q: What are the base cases for palindromes?
A: Empty or single-character strings: true.

Q: Why pass indices rather than substrings?
A: Substring copies cost extra time.

Q: What must each recursive call do to the problem?
A: Make it smaller, moving toward a base case.

@@ 3 | TOPIC | Recursive Powers | Compute x to the n using halving for logarithmic time | SHOULD
## 1. In Simple Words
To compute $2^{10}$ you could multiply 2 by itself nine times. A cleverer way: compute $2^5$ once, then **square** it. Squaring half the exponent halves the work every step, like folding a sheet of paper instead of tearing off one strip at a time.

## 2. How It Works
Naive: $x^n = x \cdot x^{n-1}$ takes $n$ multiplications ($\Theta(n)$).

Fast (exponentiation by squaring):
- If $n = 0$: result is 1.
- If $n$ is even: $x^n = (x^{n/2})^2$.
- If $n$ is odd: $x^n = x \cdot (x^{(n-1)/2})^2$.

Compute the half-power **once** and reuse it. Computing it twice would waste the saving and bring you back to $\Theta(n)$.

Number of calls is about $\log_2 n$, so time is $\Theta(\log n)$ multiplications. This exact idea reappears as *fast modular exponentiation*, the engine of RSA.

| n | Naive multiplications | Squaring calls |
|---|---|---|
| 10 | 10 | 4 |
| 1,000 | 1,000 | 10 |
| 1,000,000 | 1,000,000 | 20 |

## 3. Worked Example
$3^{13}$: 13 is odd, so $3 \cdot (3^6)^2$. $3^6 = (3^3)^2$, $3^3 = 3\cdot(3^1)^2$, $3^1 = 3 \cdot (3^0)^2 = 3$. Unwind: $3^1 = 3$, $3^3 = 3 \cdot 9 = 27$, $3^6 = 729$, $3^{13} = 3 \cdot 729^2 = 3 \cdot 531441 = 1594323$.

```java
public class Power {
    static long power(long x, int n) {
        if (n == 0) return 1;
        long half = power(x, n / 2);       // computed once
        return (n % 2 == 0) ? half * half : x * half * half;
    }
    public static void main(String[] args) {
        System.out.println(power(3, 13)); // 1594323
        System.out.println(power(2, 10)); // 1024
    }
}
```

## 4. Pitfalls
- **Calling `power(x, n/2)` twice.** That makes the cost linear again. Store it in a variable.
- **Negative exponents.** Return $1/x^{|n|}$ with doubles; handle `Integer.MIN_VALUE` carefully.
- **Overflow.** `long` overflows quickly; use `BigInteger` or modular arithmetic.
- **Forgetting the odd case.** Integer division drops the remainder; multiply by x once.

## 5. Try It
How many recursive calls does `power(5, 32)` make (including the base case)?

<details><summary>Answer</summary>
Exponents 32, 16, 8, 4, 2, 1, 0: 7 calls.
</details>

## 6. Recall
Q: What identity speeds up powers?
A: $x^n = (x^{n/2})^2$ (times x if n is odd).

Q: What is the time complexity?
A: $\Theta(\log n)$ multiplications.

Q: Why compute the half power once?
A: Computing it twice cancels the saving.

@@ 3 | TOPIC | Multiple Recursion, Sierpinski Gasket and Memoization | See branching recursion and fix repeated work with a cache | SHOULD
## 1. In Simple Words
Branching recursion is like a family tree where each person has two children: each call makes *two* smaller calls. The **Sierpinski gasket** is a famous fractal made this way: draw a triangle, then draw three smaller triangles in its corners, then three in each of those, forever.

When many branches ask the same question, you waste time. **Memoization** is a notebook: write answers down and look them up instead of recomputing.

## 2. How It Works
**Sierpinski.** `draw(triangle, depth)`: if depth is 0, fill the triangle; otherwise, call `draw` on the three corner triangles with depth - 1. The number of smallest triangles is $3^{depth}$.

**Fibonacci** shows the cost of repeated branching: $F(n) = F(n-1) + F(n-2)$, with $F(0)=0$, $F(1)=1$.

```mermaid
flowchart TB
  A["F(4)"] --> B["F(3)"]
  A --> C["F(2)"]
  B --> D["F(2)"]
  B --> E["F(1)"]
  C --> F["F(1)"]
  C --> G["F(0)"]
```
`F(2)` is computed twice already; for large n the number of calls grows like $\Theta(2^n)$ (more precisely about $1.6^n$).

**Memoization** stores each `F(k)` the first time it is computed. Each value is calculated once, so time drops to $\Theta(n)$.

## 3. Worked Example
```java
import java.util.HashMap;
import java.util.Map;

public class Fib {
    static long calls = 0;
    static long slow(int n) {
        calls++;
        if (n < 2) return n;
        return slow(n - 1) + slow(n - 2);
    }
    static Map<Integer, Long> memo = new HashMap<>();
    static long fast(int n) {
        if (n < 2) return n;
        Long cached = memo.get(n);
        if (cached != null) return cached;
        long v = fast(n - 1) + fast(n - 2);
        memo.put(n, v);
        return v;
    }
    public static void main(String[] args) {
        System.out.println(slow(30) + " in " + calls + " calls"); // 832040 in 2692537 calls
        System.out.println(fast(90));                            // 2880067194370816120
    }
}
```
`slow(30)` makes about 2.7 million calls; `fast(30)` makes about 59.

## 4. Pitfalls
- **Assuming two recursive calls are always cheap.** They can double each level.
- **Memoizing without a stable key.** The cache must be keyed by *all* parameters that affect the result.
- **Unbounded cache memory.** Fine for small n; plan for larger problems.
- **Stack depth.** `fast(100000)` would still overflow the stack; use a loop.

## 5. Try It
How many smallest triangles has a Sierpinski gasket of depth 4?

<details><summary>Answer</summary>
$3^4 = 81$.
</details>

## 6. Recall
Q: Why is naive Fibonacci slow?
A: It recomputes the same subproblems, giving exponential time.

Q: What is memoization?
A: Caching each result the first time so it is computed only once.

Q: How does the Sierpinski gasket grow with depth d?
A: $3^d$ smallest triangles.

@@ 2 | MODULE | 1.7 Towers of Hanoi | A puzzle that shows recursion at its clearest |
Towers of Hanoi is the classic example of a problem that is hard to solve by brute force but trivial once you think recursively. Guiding question: how can you move a stack of n disks by only trusting that you can move a stack of n-1?

@@ 3 | TOPIC | Towers of Hanoi | Solve Hanoi recursively and derive 2^n - 1 moves | MUST
## 1. In Simple Words
Three pegs, a stack of disks of different sizes on the first peg. Move the whole stack to the last peg, one disk at a time, never putting a bigger disk on a smaller one. Imagine you are the boss: to move 5 disks you tell an assistant "move the top 4 out of the way", move the biggest disk yourself, then tell the assistant "now put those 4 on top". The assistant uses the same trick on 3 disks. Each person trusts the next.

## 2. How It Works
To move $n$ disks from `from` to `to` using `via`:
1. Move $n-1$ disks from `from` to `via` (recursive).
2. Move the largest disk from `from` to `to`.
3. Move $n-1$ disks from `via` to `to` (recursive).
Base case: $n = 0$, do nothing (or $n = 1$, move one disk).

Let $T(n)$ be the number of moves: $T(n) = 2T(n-1) + 1$, $T(0)=0$.

| n | T(n) |
|---|---|
| 1 | 1 |
| 2 | 3 |
| 3 | 7 |
| 4 | 15 |
| 10 | 1,023 |
| 64 | 18,446,744,073,709,551,615 |

The pattern $T(n) = 2^n - 1$ (proved by induction in Phase 0). Time is $\Theta(2^n)$: adding one disk **doubles** the work. The 64-disk legend (a move a second) would take about 585 billion years.

## 3. Worked Example
Three disks A (from), C (to), B (via): 7 moves.

```java
public class Hanoi {
    static int moves = 0;
    static void solve(int n, char from, char to, char via) {
        if (n == 0) return;
        solve(n - 1, from, via, to);
        moves++;
        System.out.println("Move disk " + n + " from " + from + " to " + to);
        solve(n - 1, via, to, from);
    }
    public static void main(String[] args) {
        solve(3, 'A', 'C', 'B');
        System.out.println("total " + moves); // total 7
    }
}
```
Output:
```
Move disk 1 from A to C
Move disk 2 from A to B
Move disk 1 from C to B
Move disk 3 from A to C
Move disk 1 from B to A
Move disk 2 from B to C
Move disk 1 from A to C
total 7
```

## 4. Pitfalls
- **Mixing up the roles of the pegs** in the recursive calls. Write down `from`, `to`, `via` for each call.
- **Thinking you must simulate every move mentally.** Trust the recursion for the smaller problem.
- **Assuming it can be made polynomial.** The optimal move count really is $2^n - 1$.
- **Printing for large n.** n = 30 would print over a billion lines.

## 5. Try It
How many moves for 6 disks?

<details><summary>Answer</summary>
$2^6 - 1 = 63$.
</details>

## 6. Recall
Q: What is the recurrence for Hanoi moves?
A: $T(n) = 2T(n-1) + 1$.

Q: What is the number of moves for n disks?
A: $2^n - 1$.

Q: What happens to the work when you add one disk?
A: It roughly doubles.

@@ 2 | MODULE | 1.8 Merge sort | Divide and conquer sorting in n log n time |
Selection and insertion sort take quadratic time. Merge sort breaks the barrier by splitting the list, sorting each half recursively, and merging. Guiding question: why does splitting in half beat looping over everything?

@@ 3 | TOPIC | Divide and Conquer and Merge Sort | Implement merge sort with a linear-time merge | MUST
## 1. In Simple Words
Two teachers have to sort 100 exam papers alphabetically. One splits the stack into two piles of 50 and gives one to a colleague. Each of them does the same until the piles are single papers (already sorted!). Then they merge pairs of sorted piles by repeatedly taking the smaller top paper. **Divide, conquer, combine.**

## 2. How It Works
**Divide and conquer** has three stages: *divide* the problem into smaller copies, *conquer* them recursively (base case: size 0 or 1), *combine* the answers.

Merge sort:
1. If length ≤ 1, return.
2. Sort the left half and the right half recursively.
3. **Merge** the two sorted halves into one sorted array.

**Linear-time merge:** keep one pointer at the front of each sorted half; repeatedly copy the smaller of the two front elements to the output and advance that pointer; when one half is exhausted, copy the rest of the other. Each element is copied once: $\Theta(n)$.

```mermaid
flowchart TB
  A["[38 27 43 3]"] --> B["[38 27]"]
  A --> C["[43 3]"]
  B --> D["[38]"]
  B --> E["[27]"]
  C --> F["[43]"]
  C --> G["[3]"]
```
Then merge back: [27 38] and [3 43] merge into [3 27 38 43].

## 3. Worked Example
```java
import java.util.Arrays;

public class MergeSort {
    static void sort(int[] a, int lo, int hi) {      // sorts a[lo..hi)
        if (hi - lo <= 1) return;
        int mid = lo + (hi - lo) / 2;
        sort(a, lo, mid);
        sort(a, mid, hi);
        merge(a, lo, mid, hi);
    }
    static void merge(int[] a, int lo, int mid, int hi) {
        int[] tmp = new int[hi - lo];
        int i = lo, j = mid, k = 0;
        while (i < mid && j < hi)
            tmp[k++] = (a[i] <= a[j]) ? a[i++] : a[j++];   // <= keeps it stable
        while (i < mid) tmp[k++] = a[i++];
        while (j < hi)  tmp[k++] = a[j++];
        System.arraycopy(tmp, 0, a, lo, tmp.length);
    }
    public static void main(String[] args) {
        int[] a = {38, 27, 43, 3, 9, 82, 10};
        sort(a, 0, a.length);
        System.out.println(Arrays.toString(a)); // [3, 9, 10, 27, 38, 43, 82]
    }
}
```
Merging `[27, 38]` and `[3, 43]`: compare 27 vs 3, take 3; 27 vs 43, take 27; 38 vs 43, take 38; copy 43. Result `[3, 27, 38, 43]`.

## 4. Pitfalls
- **Merging without a temp array** can overwrite unread values. Fix: copy to a buffer.
- **Forgetting the leftover elements** after one half empties.
- **Allocating a new array per call** is slow; allocate once for large inputs.
- **Using `<` instead of `<=` in the merge** breaks stability.

## 5. Try It
Merge `[2, 8, 9]` and `[1, 5, 10]` by hand.

<details><summary>Answer</summary>
1, 2, 5, 8, 9, 10.
</details>

## 6. Recall
Q: What are the three steps of divide and conquer?
A: Divide, conquer (recurse), combine.

Q: What is the cost of the merge step?
A: $\Theta(n)$, each element is copied once.

Q: Is this implementation stable?
A: Yes, because the merge takes from the left half when values are equal.

@@ 3 | TOPIC | Analysis of Merge Sort and Recurrences | Derive the n log n running time with a recursion tree | MUST
## 1. In Simple Words
Picture the splitting as a tree of boxes. At the top, one box of n items. Next level, two boxes of n/2. Next, four boxes of n/4, and so on. At *every level* the total number of items is n, and merging them costs about n work. If the tree has about $\log_2 n$ levels, the total cost is $n \times \log_2 n$.

## 2. How It Works
Let $T(n)$ be the time on n items. We split into two halves (each costing $T(n/2)$) and merge in $cn$ time:
$$T(n) = 2T(n/2) + cn,\qquad T(1) = c$$

**Recursion tree:**

| Level | Number of boxes | Size of each | Work per level |
|---|---|---|---|
| 0 | 1 | n | cn |
| 1 | 2 | n/2 | cn |
| 2 | 4 | n/4 | cn |
| ... | ... | ... | cn |
| $\log_2 n$ | n | 1 | cn |

There are $\log_2 n + 1$ levels, each costing $cn$:
$$T(n) = cn(\log_2 n + 1) = \Theta(n \log n)$$

This is the same for best, worst and average case, because splitting and merging never depend on the order. **Space:** $\Theta(n)$ for the temporary buffer (plus $O(\log n)$ stack).

Compare with $\Theta(n^2)$ sorts:

| n | n² | n log₂ n |
|---|---|---|
| 1,000 | 1,000,000 | ~10,000 |
| 1,000,000 | 10¹² | ~20,000,000 |

For a million items, merge sort does about 50,000 times less work than a quadratic sort.

## 3. Worked Example
Verify with a counter for n = 8: levels = 3, so about $8 \times 3 = 24$ element copies in merging.

```java
public class MergeCount {
    static long copies = 0;
    static void sort(int[] a, int lo, int hi) {
        if (hi - lo <= 1) return;
        int mid = (lo + hi) / 2;
        sort(a, lo, mid); sort(a, mid, hi);
        copies += hi - lo;                 // merge copies hi-lo elements
    }
    public static void main(String[] args) {
        sort(new int[8], 0, 8);
        System.out.println(copies);        // 24 = 8 * log2(8)
        copies = 0;
        sort(new int[1024], 0, 1024);
        System.out.println(copies);        // 10240 = 1024 * 10
    }
}
```

## 4. Pitfalls
- **Saying "merge sort is in place."** It needs $\Theta(n)$ extra memory.
- **Forgetting the merge cost** in the recurrence (dropping the $+cn$ gives nonsense).
- **Assuming exact powers of two.** For other n the result is still $\Theta(n \log n)$.
- **Believing it always beats quicksort.** In practice quicksort often has a smaller constant (next lesson).

## 5. Try It
Solve $T(n) = 2T(n/2) + n$ for $n = 16$, with $T(1) = 1$.

<details><summary>Answer</summary>
Levels: 16, 8, 4, 2, 1 gives 5 levels. Merge levels cost 16 each ×4 = 64, plus the 16 leaves cost 1 each: 16. Total 80 = 16·(4+1).
</details>

## 6. Recall
Q: What is the recurrence of merge sort?
A: $T(n) = 2T(n/2) + cn$.

Q: Why is the total $n \log n$?
A: There are about $\log_2 n$ levels and each does $cn$ work.

Q: What is merge sort's extra space?
A: $\Theta(n)$.

@@ 2 | MODULE | 1.9 Quick sort | Sorting by partitioning around a pivot |
Quicksort is the other famous fast sort. It does its work *before* recursing (partition) rather than after (merge). It is usually faster in practice, but has a risky worst case. Guiding question: what does it mean to place one element in its final position?

@@ 3 | TOPIC | Quicksort and Partitioning | Implement partition and quicksort | MUST
## 1. In Simple Words
At a school sports day you pick one child as the **pivot** and say: "Anyone shorter, stand on the left; anyone taller, stand on the right." After that, the pivot is standing in exactly the right spot. Now repeat the instruction separately for the left group and the right group.

## 2. How It Works
1. Choose a pivot (we use the last element).
2. **Partition:** rearrange so every element ≤ pivot is on its left and every element > pivot is on its right; the pivot lands in its final position.
3. Recursively quicksort the left part and the right part.

**Linear-time partition (Lomuto scheme):** keep a boundary `i` marking the end of the "small" zone. Scan with `j`. If `a[j] <= pivot`, grow the small zone and swap `a[j]` into it. At the end, swap the pivot into `i + 1`.

Invariant: during the scan, `a[lo..i]` ≤ pivot, `a[i+1..j-1]` > pivot.

One partition does $n-1$ comparisons, so $\Theta(n)$.

## 3. Worked Example
Partition `[8, 3, 7, 1, 5]` with pivot 5 (last).

| j | a[j] | Action | Array | i |
|---|---|---|---|---|
| 0 | 8 | greater, skip | 8 3 7 1 5 | -1 |
| 1 | 3 | small, i=0, swap a[0]↔a[1] | 3 8 7 1 5 | 0 |
| 2 | 7 | skip | 3 8 7 1 5 | 0 |
| 3 | 1 | small, i=1, swap a[1]↔a[3] | 3 1 7 8 5 | 1 |
| end | | swap pivot into i+1=2 | 3 1 **5** 8 7 | |

Now sort `[3, 1]` and `[8, 7]`.

```java
import java.util.Arrays;

public class QuickSort {
    static int partition(int[] a, int lo, int hi) {
        int pivot = a[hi];
        int i = lo - 1;
        for (int j = lo; j < hi; j++) {
            if (a[j] <= pivot) {
                i++;
                int t = a[i]; a[i] = a[j]; a[j] = t;
            }
        }
        int t = a[i + 1]; a[i + 1] = a[hi]; a[hi] = t;
        return i + 1;
    }
    static void sort(int[] a, int lo, int hi) {   // inclusive bounds
        if (lo >= hi) return;
        int p = partition(a, lo, hi);
        sort(a, lo, p - 1);
        sort(a, p + 1, hi);
    }
    public static void main(String[] args) {
        int[] a = {8, 3, 7, 1, 5};
        sort(a, 0, a.length - 1);
        System.out.println(Arrays.toString(a)); // [1, 3, 5, 7, 8]
    }
}
```

## 4. Pitfalls
- **Recursing on `p` instead of `p - 1` / `p + 1`.** The pivot is already placed; including it can loop forever.
- **Off-by-one in the final pivot swap.** It goes to `i + 1`.
- **Assuming it is stable.** It is not.
- **Using `<` vs `<=` inconsistently.** Many equal keys can make partitions lopsided.

## 5. Try It
Partition `[4, 2, 6, 3]` with pivot 3. What is the pivot's final index?

<details><summary>Answer</summary>
Only 2 is ≤ 3. Result `[2, 3, 6, 4]`, pivot at index 1.
</details>

## 6. Recall
Q: What does partition guarantee?
A: Smaller-or-equal elements go left, larger go right, and the pivot sits at its final index.

Q: What is the cost of one partition?
A: $\Theta(n)$.

Q: Is quicksort stable?
A: No.

@@ 3 | TOPIC | Analysis of Quicksort and Random Pivots | Understand the n log n average and n squared worst case | MUST
## 1. In Simple Words
Quicksort is only fast if the pivot splits the group *evenly*. If you pick a pivot that is always the shortest child, the "left group" is empty and the "right group" is everyone else; you barely made progress. With bad luck you do n rounds of n work.

## 2. How It Works
After partition with sizes $k$ and $n-1-k$:
$$T(n) = T(k) + T(n-1-k) + \Theta(n)$$

| Case | Split | Recurrence | Result |
|---|---|---|---|
| Best | halves each time | $T(n) = 2T(n/2) + n$ | $\Theta(n \log n)$ |
| Worst | 0 and n-1 each time | $T(n) = T(n-1) + n$ | $\Theta(n^2)$ |
| Average | random splits | | $\Theta(n \log n)$ |

The worst case happens with a naive last-element pivot on an **already sorted** array. A fix is to choose the pivot **randomly** (or the median of three). Then no particular input is reliably bad: the expected time is $\Theta(n \log n)$ for any input.

Space: $O(\log n)$ expected stack (in place). Real-world: quicksort variants are fast because partitioning is cache friendly and in place. Java's `Arrays.sort` for primitives uses a dual-pivot quicksort; for objects it uses a merge-sort-based stable algorithm (TimSort).

## 3. Worked Example
Count comparisons on sorted vs shuffled input for n = 2,000.

```java
import java.util.Random;

public class QuickCount {
    static long cmp = 0;
    static Random rnd = new Random(1);
    static int partition(int[] a, int lo, int hi, boolean randomPivot) {
        if (randomPivot) {
            int r = lo + rnd.nextInt(hi - lo + 1);
            int t = a[r]; a[r] = a[hi]; a[hi] = t;
        }
        int pivot = a[hi], i = lo - 1;
        for (int j = lo; j < hi; j++) {
            cmp++;
            if (a[j] <= pivot) { i++; int t = a[i]; a[i] = a[j]; a[j] = t; }
        }
        int t = a[i + 1]; a[i + 1] = a[hi]; a[hi] = t;
        return i + 1;
    }
    static void sort(int[] a, int lo, int hi, boolean rp) {
        if (lo >= hi) return;
        int p = partition(a, lo, hi, rp);
        sort(a, lo, p - 1, rp); sort(a, p + 1, hi, rp);
    }
    public static void main(String[] args) {
        int n = 2000;
        int[] sorted = new int[n];
        for (int i = 0; i < n; i++) sorted[i] = i;
        sort(sorted.clone(), 0, n - 1, false);
        System.out.println("fixed pivot, sorted input: " + cmp); // 1999000 = n(n-1)/2
        cmp = 0;
        sort(sorted.clone(), 0, n - 1, true);
        System.out.println("random pivot, sorted input: " + cmp); // about 25000
    }
}
```
The fixed pivot makes exactly $2000 \cdot 1999 / 2 = 1{,}999{,}000$ comparisons; the random pivot needs only about 25,000 (the asymptotic estimate $1.39\, n \log_2 n \approx 30{,}000$ overshoots slightly at this size; the exact count varies with the seed).

## 4. Pitfalls
- **Using a fixed pivot on sorted data.** Fix: randomise or use median-of-three.
- **Deep recursion on the worst case** can overflow the stack. Fix: recurse on the smaller side first.
- **Claiming quicksort is always $n \log n$.** Only on average (or with good pivots).
- **Overlooking many equal keys,** which also unbalance Lomuto's partition.

## 5. Try It
Which input makes the last-element-pivot version worst: sorted, reverse sorted, or random?

<details><summary>Answer</summary>
Both sorted and reverse sorted give the worst case; random input is typically fine.
</details>

## 6. Recall
Q: What is quicksort's worst-case time?
A: $\Theta(n^2)$, when partitions are maximally unbalanced.

Q: What is the average-case time?
A: $\Theta(n \log n)$.

Q: How does a random pivot help?
A: No fixed input is reliably bad, so the expected time is $n \log n$.
