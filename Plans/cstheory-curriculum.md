# Computer Science Theory — Curriculum (Level 1–3 map)

Source: `cstheory.txt` (3 units: Algorithms, Cryptography, Information Theory).
Hierarchy: **Topic (unit) → Subtopic (lesson) → Subject → Notes** (notes are written later, on request).
Class: F = FOUNDATION, C = CORE, A = ADVANCED, O = OPTIONAL. Time = estimated study time with exercises.
Rows marked **[ADDED]** are not in the source list: recommended by me to close gaps. Source challenges, explorations and projects are folded into the subject they practise.
Note: `cstheory.txt` has no lesson headings in Unit 2 and 3 groupings, so those groupings are inferred from the item order.

## Dependency overview

```mermaid
flowchart LR
  P0["T0 Prerequisites [ADDED]"] --> A["T1 Algorithms"]
  A --> B["T2 Cryptography"]
  P0 --> B
  P0 --> C["T3 Information Theory"]
  B -->|"modular arithmetic, randomness"| C
  A -->|"recursion, complexity"| B
```

---

## T0 — Prerequisites [ADDED] (~6 h)

### T0.1 Working Tools [ADDED]
| ID | Subject | Learning objective | Class | Prereq | Time |
|---|---|---|---|---|---|
| 0.1.1 | Binary numbers and bits | Convert between decimal and binary; explain what a bit is | F | none | 40 m |
| 0.1.2 | Arrays, loops and pseudocode | Read and write pseudocode over an array | F | none | 50 m |
| 0.1.3 | Logarithms and exponents (review) | Explain log₂ as "how many halvings" | F | none | 50 m |
| 0.1.4 | Basic probability | Compute simple and conditional probabilities | F | none | 60 m |
| 0.1.5 | Mathematical induction | Prove a statement for all n by induction | C | 0.1.3 | 60 m |
| 0.1.6 | The call stack | Trace function calls and returns | F | 0.1.2 | 40 m |

---

## T1 — Algorithms (~38 h)

### T1.1 Intro to algorithms
| ID | Subject | Learning objective | Class | Prereq | Time |
|---|---|---|---|---|---|
| 1.1.1 | What an algorithm is (guessing game, route-finding, algorithms in your life) | Define an algorithm and name its properties | F | none | 45 m |
| 1.1.2 | Correctness and loop invariants [ADDED] | Argue why an algorithm is correct | C | 0.1.2, 1.1.1 | 50 m |

### T1.2 Binary search
| 1.2.1 | Binary search idea and implementation (incl. challenge) | Implement binary search on a sorted array | F | 1.1.1, 0.1.2 | 70 m |
| 1.2.2 | Running time of binary search | Derive ⌈log₂ n⌉ + 1 steps | C | 1.2.1, 0.1.3 | 40 m |

### T1.3 Asymptotic notation
| ID | Subject | Learning objective | Class | Prereq | Time |
|---|---|---|---|---|---|
| 1.3.1 | Why we measure growth, not seconds (asymptotic notation intro) | Explain why constants and low-order terms are dropped | F | 1.2.2 | 40 m |
| 1.3.2 | Functions in asymptotic notation and comparing function growth | Rank common functions by growth | C | 1.3.1 | 50 m |
| 1.3.3 | Big-Θ notation | State and use the tight bound | C | 1.3.1 | 45 m |
| 1.3.4 | Big-O notation | State and use the upper bound | C | 1.3.3 | 45 m |
| 1.3.5 | Big-Ω notation | State and use the lower bound | C | 1.3.3 | 40 m |
| 1.3.6 | Best, worst and average case [ADDED] | Separate case analysis from O/Ω/Θ | C | 1.3.4, 1.3.5 | 35 m |

### T1.4 Selection sort
| 1.4.1 | Sorting and swap | State the sorting problem; implement swap | F | 0.1.2 | 35 m |
| 1.4.2 | Find minimum in a subarray | Implement the min-index helper | F | 1.4.1 | 30 m |
| 1.4.3 | Selection sort pseudocode and implementation | Implement selection sort | F | 1.4.2 | 50 m |
| 1.4.4 | Analysis of selection sort | Prove Θ(n²) | C | 1.4.3, 1.3.3 | 40 m |
| 1.4.5 | Project: Selection sort visualizer | Build an animated visualizer | O | 1.4.3 | 120 m |

### T1.5 Insertion sort
| 1.5.1 | Insert into a sorted prefix | Implement `insert` | F | 1.4.1 | 40 m |
| 1.5.2 | Insertion sort pseudocode and implementation | Implement insertion sort | F | 1.5.1 | 50 m |
| 1.5.3 | Analysis of insertion sort | Show best Θ(n), worst Θ(n²) | C | 1.5.2, 1.3.6 | 45 m |
| 1.5.4 | Stability and in-place sorting [ADDED] | Define and test stability | C | 1.5.2 | 30 m |

### T1.6 Recursive algorithms
| 1.6.1 | Recursion and the factorial function (iterative vs recursive) | Write the same function both ways | F | 0.1.6 | 55 m |
| 1.6.2 | Properties of recursive algorithms | State base case, recursive case, progress | C | 1.6.1 | 40 m |
| 1.6.3 | Recursion on strings: palindromes | Solve the palindrome check recursively | C | 1.6.2 | 40 m |
| 1.6.4 | Computing powers recursively | Reduce a power from n to log n multiplications | C | 1.6.2 | 45 m |
| 1.6.5 | Multiple recursion: the Sierpinski gasket | Draw a fractal with branching recursion | C | 1.6.2 | 45 m |
| 1.6.6 | Improving efficiency of recursive functions | Apply memoization to cut repeated work | C | 1.6.5 | 50 m |
| 1.6.7 | Project: Recursive art | Create original recursive artwork | O | 1.6.5 | 90 m |

### T1.7 Towers of Hanoi
| 1.7.1 | Rules and three-disk solution | Solve the puzzle by hand | F | 1.6.2 | 30 m |
| 1.7.2 | Recursive solution and its cost | Implement it; derive 2ⁿ − 1 moves | C | 1.7.1, 0.1.5 | 60 m |

### T1.8 Merge sort
| 1.8.1 | Divide and conquer | Describe divide, conquer, combine | C | 1.6.2 | 40 m |
| 1.8.2 | Overview and implementation of merge sort | Implement the recursive sort | C | 1.8.1 | 50 m |
| 1.8.3 | Linear-time merging | Implement `merge` in Θ(n) | C | 1.8.2 | 45 m |
| 1.8.4 | Analysis of merge sort | Derive Θ(n log n) | C | 1.8.3, 1.3.3 | 55 m |
| 1.8.5 | Recurrence relations and the recursion tree [ADDED] | Solve T(n)=2T(n/2)+n | A | 1.8.4 | 60 m |

### T1.9 Quick sort
| 1.9.1 | Overview of quicksort | Explain pivot and partition | C | 1.8.1 | 40 m |
| 1.9.2 | Linear-time partitioning | Implement `partition` | C | 1.9.1 | 50 m |
| 1.9.3 | Implementing quicksort | Implement the full sort | C | 1.9.2 | 45 m |
| 1.9.4 | Analysis of quicksort | Show Θ(n log n) average, Θ(n²) worst | C | 1.9.3, 1.3.6 | 55 m |
| 1.9.5 | Pivot choice and randomised quicksort [ADDED] | Avoid worst case with random pivots | A | 1.9.4, 0.1.4 | 40 m |

### T1.10 Graph representation
| 1.10.1 | Describing graphs | Define vertices, edges, directed, weighted | F | none | 40 m |
| 1.10.2 | Representing graphs (matrix, list) and challenge: store a graph | Pick and code a representation | C | 1.10.1, 0.1.2 | 55 m |

### T1.11 Breadth-first search
| 1.11.1 | BFS and its uses | Explain level-by-level exploration, shortest path in unweighted graphs | C | 1.10.2 | 40 m |
| 1.11.2 | The BFS algorithm and implementation | Implement BFS with a queue | C | 1.11.1 | 60 m |
| 1.11.3 | Analysis of breadth-first search | Show Θ(V + E) | C | 1.11.2, 1.3.3 | 40 m |

### T1.12 Further learning
| 1.12.1 | Where to go from here (survey of next topics) | Map the next fields: DFS, Dijkstra, DP, P vs NP | O | all T1 | 30 m |
| 1.12.2 | P vs NP, a first look [ADDED] | Explain "easy to check vs easy to find" | O | 1.3.2 | 45 m |

---

## T2 — Cryptography (~34 h)

### T2.1 Ancient cryptography
| ID | Subject | Learning objective | Class | Prereq | Time |
|---|---|---|---|---|---|
| 2.1.1 | What is cryptography? | Define goals: secrecy, integrity, authenticity | F | none | 35 m |
| 2.1.2 | The Caesar cipher (incl. exploration) | Encrypt, decrypt, brute-force it | F | 2.1.1 | 45 m |
| 2.1.3 | Frequency analysis (Frequency Fingerprint Exploration) | Break a substitution cipher by letter frequency | C | 2.1.2 | 50 m |
| 2.1.4 | Polyalphabetic cipher (Vigenère, exploration) | Explain how it hides frequencies | C | 2.1.3 | 50 m |
| 2.1.5 | The one-time pad | Explain why a random key as long as the message works | C | 2.1.4 | 45 m |
| 2.1.6 | Perfect secrecy (exploration, frequency stability, "How uniform are you?") | Define perfect secrecy | A | 2.1.5, 0.1.4 | 60 m |
| 2.1.7 | The Enigma encryption machine | Describe how Enigma worked and how it was broken | O | 2.1.4 | 40 m |
| 2.1.8 | Pseudorandom number generators (Random Walk exploration) | Explain why computers produce only pseudo-randomness | C | 2.1.5 | 50 m |

### T2.2 Ciphers
| 2.2.1 | Ciphers vs. codes | Distinguish a cipher from a code | F | 2.1.1 | 25 m |
| 2.2.2 | Shift cipher | Express the shift cipher with arithmetic | F | 2.1.2 | 30 m |
| 2.2.3 | XOR bitwise operation | Compute XOR and state its properties | F | 0.1.1 | 40 m |
| 2.2.4 | XOR and the one-time pad | Implement a bitwise one-time pad | C | 2.2.3, 2.1.5 | 45 m |
| 2.2.5 | Bitwise operators | Use AND, OR, NOT, shifts | F | 2.2.3 | 40 m |

### T2.3 Cryptography challenge 101
| 2.3.1 | Challenge: intro, discovery, clues 1–4, checkpoints 1–3, what's next | Apply ciphers and frequency analysis to solve a multi-step puzzle | C | 2.1.3, 2.2.4 | 150 m |

### T2.4 Modular arithmetic *(prerequisite to Modern cryptography; study before T2.5)*
| 2.4.1 | What is modular arithmetic; the modulo operator | Compute a mod n | F | none | 40 m |
| 2.4.2 | Congruence modulo, congruence relation | Decide when a ≡ b (mod n) | C | 2.4.1 | 40 m |
| 2.4.3 | Equivalence relations | Verify reflexive, symmetric, transitive | A | 2.4.2 | 40 m |
| 2.4.4 | The quotient-remainder theorem | Write a = qn + r | C | 2.4.1 | 35 m |
| 2.4.5 | Modular addition and subtraction | Calculate within a modulus | C | 2.4.2 | 40 m |
| 2.4.6 | Modular multiplication | Calculate within a modulus | C | 2.4.5 | 40 m |
| 2.4.7 | Modular exponentiation (fast, by repeated squaring) | Compute aᵇ mod n in O(log b) | C | 2.4.6, 0.1.3 | 60 m |
| 2.4.8 | The Euclidean algorithm | Compute gcd; relate to complexity | C | 1.6.2, 2.4.4 | 55 m |
| 2.4.9 | Modular inverses (extended Euclid) [ADDED detail] | Find a⁻¹ mod n | A | 2.4.8, 2.4.6 | 60 m |

### T2.5 Primality test
| 2.5.1 | Primes and trial division | Test primality by dividing up to √n | F | 2.4.1 | 45 m |
| 2.5.2 | What is computer memory (RAM, bits) | Describe memory as indexed cells | F | 0.1.1 | 30 m |
| 2.5.3 | Algorithmic efficiency of primality tests | Compare the cost of trial division variants | C | 2.5.1, 1.3.4 | 40 m |
| 2.5.4 | Sieve of Eratosthenes | Generate all primes up to n | C | 2.5.1 | 55 m |
| 2.5.5 | Primality test with a sieve | Use a precomputed sieve to test numbers | C | 2.5.4 | 40 m |
| 2.5.6 | Time–space tradeoff | Explain trading memory for speed | C | 2.5.5 | 35 m |
| 2.5.7 | The prime number theorem (prime density spiral, prime gaps) | State π(n) ≈ n / ln n and what it implies | A | 2.5.4 | 55 m |

### T2.6 Randomized algorithms
| 2.6.1 | Randomized algorithms (intro, "guess the coin") | Explain how randomness can speed things up | C | 0.1.4 | 45 m |
| 2.6.2 | Conditional probability visualised | Compute P(A\|B) | C | 0.1.4 | 45 m |
| 2.6.3 | Random primality test; trial vs random division | Compare random division with trial division | C | 2.6.1, 2.5.1 | 40 m |
| 2.6.4 | Fermat's little theorem | State and apply aᵖ⁻¹ ≡ 1 (mod p) | A | 2.4.7 | 55 m |
| 2.6.5 | Fermat primality test | Implement it; discuss false positives (Carmichael numbers) | A | 2.6.4, 2.6.3 | 60 m |

### T2.7 Modern cryptography
| 2.7.1 | The fundamental theorem of arithmetic | State unique prime factorisation | C | 2.5.1 | 40 m |
| 2.7.2 | Public-key cryptography: what is it? | Explain the key-pair idea and the lock analogy | C | 2.1.1 | 40 m |
| 2.7.3 | The discrete logarithm problem | Explain why it is hard while exponentiation is easy | A | 2.4.7, 2.7.2 | 50 m |
| 2.7.4 | Diffie-Hellman key exchange | Walk through a key exchange | A | 2.7.3 | 60 m |
| 2.7.5 | Time complexity exploration | Compare polynomial vs exponential cost for factoring | C | 1.3.2 | 40 m |
| 2.7.6 | Euler's totient function (exploration) | Compute φ(n) | A | 2.7.1, 2.4.8 | 55 m |
| 2.7.7 | RSA steps 1–4: keys, encryption, decryption | Generate keys and encrypt a message by hand | A | 2.7.6, 2.4.9, 2.7.5 | 110 m |
| 2.7.8 | What should we learn next? (hashing, signatures, TLS) [ADDED topics] | Place RSA in real protocols | O | 2.7.7 | 40 m |
| 2.7.9 | Hash functions and digital signatures [ADDED] | Explain integrity and signing | C | 2.7.7 | 60 m |

---

## T3 — Information Theory (~22 h)

### T3.1 Ancient information theory
| ID | Subject | Learning objective | Class | Prereq | Time |
|---|---|---|---|---|---|
| 3.1.1 | What is information theory? | State the questions the field answers | F | none | 30 m |
| 3.1.2 | Origins of written language | Describe how writing encodes speech | F | none | 35 m |
| 3.1.3 | History of the alphabet | Explain how alphabets reduce the symbol set | F | 3.1.2 | 35 m |
| 3.1.4 | The Rosetta Stone | Show how redundancy enables decipherment | F | 3.1.2 | 30 m |

### T3.2 Source encoding
| 3.2.1 | Visual telegraphs (case study) | Describe signalling by sight | F | 3.1.1 | 35 m |
| 3.2.2 | Decision tree exploration | Encode symbols as yes/no questions | C | 3.2.1 | 40 m |
| 3.2.3 | Electrostatic telegraphs (case study) | Describe early electrical signalling | F | 3.2.1 | 30 m |
| 3.2.4 | The battery and electromagnetism | Explain how current made practical telegraphs | O | 3.2.3 | 30 m |
| 3.2.5 | Morse code and the information age (exploration) | Explain variable-length codes by frequency | C | 3.2.2 | 45 m |

### T3.3 Modern information theory
| 3.3.1 | Symbol rate | Define symbols per second | C | 3.2.5 | 35 m |
| 3.3.2 | Introduction to channel capacity | Explain a channel's limit | C | 3.3.1 | 45 m |
| 3.3.3 | Message space exploration | Count possible messages as 2ⁿ | C | 0.1.1, 3.3.2 | 40 m |
| 3.3.4 | Measuring information | Quantify information in bits | C | 3.3.3, 0.1.3 | 55 m |
| 3.3.5 | Origin of Markov chains (exploration) | Describe state transitions and probabilities | C | 0.1.4 | 50 m |
| 3.3.6 | A mathematical theory of communication; Markov text exploration | Model language as a source with a statistical structure | C | 3.3.5, 3.3.4 | 55 m |
| 3.3.7 | Information entropy | Compute H = −Σ pᵢ log₂ pᵢ | A | 3.3.6 | 70 m |
| 3.3.8 | Compression codes | Build a prefix code and explain Huffman coding | A | 3.3.7, 3.2.5 | 80 m |
| 3.3.9 | Error correction | Show how redundancy detects and fixes errors (parity, Hamming) | A | 3.3.2, 2.2.3 | 70 m |
| 3.3.10 | The search for extraterrestrial intelligence | Apply entropy and redundancy to an alien signal | O | 3.3.7 | 35 m |

---

## Recommended study order
1. T0 → T1.1–T1.5 (searching, growth, simple sorts).
2. T1.6–T1.9 (recursion, divide and conquer, Hanoi), then T1.10–T1.12 (graphs).
3. T2.1–T2.3 (classical ciphers), T2.4 (modular arithmetic), T2.5–T2.6, T2.7 (RSA).
4. T3 (information theory), reusing probability from T0.1.4 and XOR from T2.2.

## Counts
Source-derived subjects ≈ 95 after folding duplicate lesson/quiz titles; **[ADDED]** subjects: 14. Source items **not** merged: none dropped. Totals: T0 ≈ 6 h, T1 ≈ 38 h, T2 ≈ 34 h, T3 ≈ 22 h (≈ 100 h).
