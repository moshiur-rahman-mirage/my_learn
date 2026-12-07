@@ 1 | MODULE | Phase 3 — Information Theory | How to measure, compress and protect information |
Information theory asks surprisingly practical questions: How much information is in a message? How small can we compress it? How fast can we send it reliably over a noisy line? The field was founded by Claude Shannon in 1948, but its roots go back to writing, the telegraph and Morse code.

This phase follows the same path: from the history of writing and early telegraphs, through variable-length codes, to the modern ideas of channel capacity, entropy, compression and error correction. You will reuse bits and logarithms (Phase 0), probability, XOR (Phase 2) and the tree thinking from algorithms.

**Path:** 3.1 Ancient information theory, 3.2 Source encoding, 3.3 Modern information theory.

@@ 2 | MODULE | 3.1 Ancient information theory | Writing as the first technology for storing and sending information |
Before telegraphs and computers, people already solved the problem of putting speech into symbols. This lesson sets the vocabulary of information theory and looks at the history of writing. Guiding question: what does it mean to *encode* an idea in symbols?

@@ 3 | TOPIC | What Is Information Theory? | Define information, encoding, channel and noise | MUST
## 1. In Simple Words
Think of sending a friend a message by shouting across a river. You must (1) choose words (**encode** your idea), (2) shout them (**transmit**), (3) survive wind and splashing (**noise**), and (4) hope your friend hears and understands (**decode**). Information theory is the mathematics of doing this as efficiently and reliably as possible.

## 2. How It Works
Shannon's model of communication:

```mermaid
flowchart LR
  S["Source"] --> E["Encoder"]
  E --> C["Channel"]
  N["Noise"] --> C
  C --> D["Decoder"]
  D --> R["Receiver"]
```

| Part | Meaning | Example |
|---|---|---|
| Source | produces the message | a person writing a text |
| Encoder | turns it into symbols or signals | text to bits |
| Channel | the medium that carries signals | cable, air, radio |
| Noise | random disturbance | static, interference |
| Decoder | recovers the message | bits to text |

**Two big questions**
1. **Source coding (compression):** how short can we make the encoding without losing the message?
2. **Channel coding (error correction):** how can we add the right redundancy so noise does not ruin it?

Key insight: *information* is not the meaning; it is the **reduction of uncertainty**. A message you already knew carries no information; a surprising message carries a lot. This is why "the sun rose this morning" tells you nothing new, and "it snowed in Dhaka" tells you plenty.

Measured in **bits** (a bit is the information in one fair yes/no answer).

## 3. Worked Example
A friend picks a number from 1 to 8. How many yes/no questions do you need? Each question can halve the options: 8 → 4 → 2 → 1, so **3 questions**, i.e. 3 bits of information. Choosing from 1,000 numbers needs about 10 questions.

```java
public class TwentyQuestions {
    public static void main(String[] args) {
        int secret = 6, low = 1, high = 8, questions = 0;
        while (low < high) {
            int mid = (low + high) / 2;
            questions++;
            if (secret <= mid) high = mid; else low = mid + 1;   // "is it <= mid?"
        }
        System.out.println("found " + low + " after " + questions + " questions"); // 3
    }
}
```
Note this is binary search from Phase 1: asking the best yes/no questions is the same as halving.

## 4. Pitfalls
- **Equating information with meaning or importance.** In Shannon's sense it is about surprise.
- **Thinking "more symbols" means "more information".** Repeating "aaaa..." carries little.
- **Confusing a bit (information unit) with a binary digit (storage).** A stored bit may carry less than 1 bit of information.
- **Ignoring noise.** Efficient codes without protection break in the real world.

## 5. Try It
How many yes/no questions guarantee finding a card among 52?

<details><summary>Answer</summary>
$\lceil \log_2 52 \rceil = 6$ questions (since $2^5 = 32 < 52 \le 64$).
</details>

## 6. Recall
Q: What is information in Shannon's sense?
A: The reduction of uncertainty, measured in bits.

Q: What two problems does information theory address?
A: Compression (source coding) and reliable transmission (channel coding).

Q: How many bits for a choice among 8 equal options?
A: 3.

@@ 3 | TOPIC | Writing, Alphabets and the Rosetta Stone | See how encoding systems evolved and how redundancy enables decoding | SHOULD
## 1. In Simple Words
Writing is humanity's oldest compression and storage technology. Early scripts used a separate picture for each idea, requiring thousands of symbols. The **alphabet** was a breakthrough: a few dozen symbols for *sounds*, which can spell any word. It is like replacing a huge dictionary of pictures with a small set of building blocks.

## 2. How It Works
| System | Symbol stands for | Number of symbols |
|---|---|---|
| Logographic (e.g. Chinese characters, hieroglyphs in part) | a word or idea | thousands |
| Syllabic (e.g. Japanese kana) | a syllable | tens to hundreds |
| Alphabetic (Latin, Greek, Arabic, Bengali is an abugida variant) | a sound | ~20 to 50 |

Fewer symbols are easier to learn, teach and typeset, but the same message needs *more symbols* in sequence. A tradeoff: **alphabet size vs message length**. It also shows an information theory theme: encoding choice changes cost.

The alphabet's history (dates are approximate and debated): early alphabetic writing appears among Semitic-speaking people in the Sinai and Egypt region in the second millennium BCE; Phoenician script spread by trade; Greeks added vowels; Latin descended from Greek via Etruscan.

**The Rosetta Stone** (found in 1799; now in the British Museum) carries the same decree in three scripts: Egyptian hieroglyphs, Demotic, and ancient Greek. Scholars could read Greek, so it gave a *known message* alongside the unknown. Jean-François Champollion built on work by Thomas Young and others to decipher hieroglyphs in 1822, noticing that some signs spelled sounds.

Information-theory lesson: decipherment works because language has **redundancy** (repeated names, structure, parallel texts). Without redundancy, you could never separate signal from noise.

## 3. Worked Example
Compare costs: spell the 5-letter word "WATER" with an alphabet of 26 letters, and compare with one pictogram.

| Scheme | Symbols needed | Bits per symbol | Total bits |
|---|---|---|---|
| One symbol per word (vocabulary of 50,000) | 1 | $\log_2 50000 \approx 15.6$ | about 16 |
| Letters (26) | 5 | $\log_2 26 \approx 4.7$ | about 24 |

Letters cost more bits for one word, but with 26 symbols you can write words *never seen before*; a 50,000-word table cannot.

```java
public class SymbolCost {
    public static void main(String[] args) {
        double perWord = Math.log(50_000) / Math.log(2);
        double perLetter = Math.log(26) / Math.log(2);
        System.out.printf("one symbol/word: %.1f bits%n", perWord);              // 15.6
        System.out.printf("WATER by letters: %.1f bits%n", 5 * perLetter);       // 23.5
    }
}
```

## 4. Pitfalls
- **Saying the alphabet "was invented by one person at one time".** Its origins are gradual and debated.
- **Thinking the Rosetta Stone alone solved hieroglyphs.** Decipherment took decades of insight.
- **Assuming smaller alphabets are always better.** They trade symbol count for length.
- **Treating dates as exact.** Early alphabet dates are estimates.

## 5. Try It
Why did a text in a *known* language beside an *unknown* one make decipherment possible?

<details><summary>Answer</summary>
Matching names and repeated phrases gives anchor points; the shared meaning acts like a known plaintext (a crib).
</details>

## 6. Recall
Q: What is the advantage of an alphabet over a logographic system?
A: Few symbols can spell any word, including new ones.

Q: What three scripts appear on the Rosetta Stone?
A: Hieroglyphic, Demotic and Greek.

Q: Why does decipherment rely on redundancy?
A: Repeated structure lets you match patterns and test guesses.

@@ 2 | MODULE | 3.2 Source encoding | Turning messages into signals efficiently, from semaphores to Morse code |
Telegraphs forced people to design codes with real costs: every dot, flash or pulse took time. This lesson follows visual and electrical telegraphs and the invention of Morse code, which already used the idea that frequent symbols deserve shorter codes. Guiding question: how do you choose the shortest code for the most common messages?

@@ 3 | TOPIC | Early Telegraphs: Visual and Electrical | Compare semaphore, electrostatic and electromagnetic signalling | SHOULD
## 1. In Simple Words
Imagine relaying news across a country with towers on hills. Each tower has big arms that form shapes; the next tower, miles away, reads the shape through a telescope and copies it. That is a **visual telegraph**, the "internet" of the 1790s. Electricity later replaced the telescopes.

## 2. How It Works
| System | Period (approx.) | How it signals | Limits |
|---|---|---|---|
| Visual / optical (Chappe semaphore, France) | 1790s | arm positions read by telescope | daylight, weather, relay staff |
| Electrostatic telegraphs | late 1700s to early 1800s | static-electricity sparks or pith-ball movements along wires | weak, short range, insulation problems |
| Electromagnetic telegraph | 1830s to 1840s | current deflects a needle or magnet along a wire | needs a steady current source and wires |

**The battery and electromagnetism.** Alessandro Volta's battery (1800) gave a steady current, unlike fleeting static sparks. Hans Christian Ørsted (1820) found that a current deflects a compass needle, linking electricity and magnetism. Together they made reliable long-distance signalling possible: close a switch at one end, a magnet reacts at the other.

**Information theory view.** All of them solve the same problem: a channel with a small set of distinguishable states (arm shapes, spark/no spark, current on/off). The message must be encoded into sequences of those states, and every system suffers noise (fog, leaks, wire resistance) and has a limited signalling speed.

```mermaid
flowchart LR
  A["Message"] --> B["Encode to symbols"]
  B --> C["Signal on channel"]
  C --> D["Decode"]
```

## 3. Worked Example
A semaphore with 8 distinguishable arm positions carries $\log_2 8 = 3$ bits per signal. If each position takes 20 seconds to set and read, the rate is 3 bits per 20 s = 0.15 bit/s. An electrical on/off line (1 bit per pulse) sending 10 pulses per second carries 10 bit/s, over 60 times faster.

```java
public class TelegraphRate {
    public static void main(String[] args) {
        double semaphoreBits = Math.log(8) / Math.log(2);   // 3 bits per signal
        double semaphoreRate = semaphoreBits / 20.0;        // bits per second
        double electricalRate = 1.0 * 10;                   // 1 bit per pulse, 10 pulses/s
        System.out.printf("semaphore %.2f bit/s, electrical %.0f bit/s, ratio %.0f%n",
                semaphoreRate, electricalRate, electricalRate / semaphoreRate);
        // semaphore 0.15 bit/s, electrical 10 bit/s, ratio 67
    }
}
```

## 4. Pitfalls
- **Assuming more states per signal always means faster.** Time per signal and error rate matter too.
- **Mixing up electrostatic and electromagnetic.** Static charge versus current-driven magnetism.
- **Over-crediting one inventor.** Several people worked in parallel.
- **Treating the numbers as historical measurements.** The example uses assumed values to teach the calculation.

## 5. Try It
A signaller can choose among 16 lamp patterns each 10 seconds. What is the bit rate?

<details><summary>Answer</summary>
$\log_2 16 = 4$ bits per 10 s, i.e. 0.4 bit/s.
</details>

## 6. Recall
Q: Why was the battery important to telegraphs?
A: It supplied a steady current, unlike brief static sparks.

Q: What does bits per signal equal for n distinguishable states?
A: $\log_2 n$.

Q: What limits any telegraph's speed besides the number of states?
A: Signalling time and noise or error rate.

@@ 3 | TOPIC | Decision Trees and Morse Code | Use variable-length codes where common symbols are short | MUST
## 1. In Simple Words
Samuel Morse noticed that in English the letter E is extremely common and Q is rare. Why give them codes of the same length? Using one short blip for E and a longer pattern for Q makes *average* messages shorter. It is like giving your most-used apps the biggest, quickest buttons on your phone's home screen.

## 2. How It Works
**Morse code** uses dots (short) and dashes (long) plus gaps. A few entries:

| Letter | Code | Length | Typical frequency |
|---|---|---|---|
| E | `.` | 1 | very common |
| T | `-` | 1 | common |
| A | `.-` | 2 | common |
| N | `-.` | 2 | common |
| S | `...` | 3 | common |
| Q | `--.-` | 4 | rare |
| Z | `--..` | 4 | rare |

**Variable-length codes.** The cost is that the receiver must know where one letter ends. Morse uses *pauses* as a third symbol: short gap between letters, longer gap between words. Without pauses, `.-` could be "A" or "ET".

**Decision tree view.** Any binary code can be drawn as a tree: go left for dot, right for dash; letters sit at nodes. The code length of a letter equals its depth.

```mermaid
flowchart TD
  R["start"] -->|"dot"| E["E"]
  R -->|"dash"| T["T"]
  E -->|"dot"| I["I"]
  E -->|"dash"| A["A"]
  T -->|"dot"| N["N"]
  T -->|"dash"| M["M"]
```

**Prefix-free codes.** If no code is the beginning of another, the receiver can decode instantly without pauses. In a tree this means letters sit only at *leaves*. Morse itself is **not** prefix-free (E `.` is a prefix of A `.-`), which is why gaps are needed.

**Average length** $= \sum p_i \ell_i$ (probability times code length). Putting short codes on likely symbols minimises it.

## 3. Worked Example
Message "SEE": Morse `... . .` (with gaps), 5 dots total. A fixed 5-bit code per letter would need 15 bits. Using a toy frequency table:

| Symbol | Probability | Fixed code length | Variable code length |
|---|---|---|---|
| E | 0.5 | 2 | 1 |
| T | 0.25 | 2 | 2 |
| A | 0.125 | 2 | 3 |
| N | 0.125 | 2 | 3 |

Average fixed = 2 bits. Average variable = $0.5\cdot1 + 0.25\cdot2 + 0.125\cdot3 + 0.125\cdot3 = 1.75$ bits.

```java
public class AvgLength {
    public static void main(String[] args) {
        double[] p = {0.5, 0.25, 0.125, 0.125};
        int[] len = {1, 2, 3, 3};
        double avg = 0;
        for (int i = 0; i < p.length; i++) avg += p[i] * len[i];
        System.out.println(avg);   // 1.75
    }
}
```

## 4. Pitfalls
- **Forgetting the gaps.** Morse without pauses is ambiguous.
- **Making rare symbols short.** That raises the average.
- **Assuming variable-length means always shorter.** It helps only when frequencies are uneven.
- **Confusing prefix-free with fixed length.** Prefix-free codes can still vary in length.

## 5. Try It
Is the code {A=0, B=01, C=1} prefix-free? Can the string `01` be decoded in more than one way?

<details><summary>Answer</summary>
No: `0` (A) is a prefix of `01` (B). And `01` can be read as B, or as A followed by C, so decoding is ambiguous.
</details>

## 6. Recall
Q: Why are E and T short in Morse?
A: They are the most common letters, so short codes reduce average length.

Q: What is a prefix-free code?
A: A code where no codeword is the start of another, so decoding is unambiguous.

Q: How is the average code length computed?
A: The sum of each symbol's probability times its code length.

@@ 2 | MODULE | 3.3 Modern information theory | Capacity, entropy, compression and error correction |
Shannon's 1948 paper turned these ideas into precise mathematics. You will learn how to measure information with entropy, how Markov models describe language, how to compress with Huffman codes, and how to correct errors, ending with the search for extraterrestrial intelligence as an application. Guiding question: what are the fundamental limits of compression and of reliable communication?

@@ 3 | TOPIC | Symbol Rate and Channel Capacity | Distinguish how fast you signal from how much you can reliably send | MUST
## 1. In Simple Words
A highway has a **speed limit** (how often cars pass: symbol rate) and a **number of lanes** (how many distinct things each symbol can express). But if the road is foggy (noise), cars crash and fewer get through reliably. **Channel capacity** is the maximum rate of *reliable* information a noisy road can carry, however clever your driving.

## 2. How It Works
**Symbol rate (baud):** symbols per second. With $M$ distinguishable symbol levels, each symbol carries $\log_2 M$ bits, so
$$\text{bit rate} = \text{symbol rate} \times \log_2 M.$$
Example: 1,000 symbols/s with 4 levels gives 2,000 bit/s.

**Why not just add more levels or signal faster?** Noise blurs neighbouring levels together, and bandwidth limits how fast you can switch.

**Shannon-Hartley capacity** for a channel of bandwidth $B$ (Hz) and signal-to-noise ratio $S/N$:
$$C = B \log_2\!\left(1 + \frac{S}{N}\right) \text{ bits per second}.$$
Shannon's astonishing result: *below* $C$, you can communicate with arbitrarily small error (using clever codes); *above* $C$, reliable communication is impossible.

| Channel | Bandwidth | S/N | Capacity |
|---|---|---|---|
| Old phone line | 3,000 Hz | 1000 (30 dB) | about 29,900 bit/s |
| Better SNR (10000) | 3,000 Hz | 10000 | about 39,900 bit/s |

Note: raising SNR tenfold adds only about 3.3 bits per Hz (a log); widening bandwidth helps more directly.

## 3. Worked Example
Compute the capacity of the phone line: $3000 \cdot \log_2(1001) \approx 3000 \cdot 9.967 = 29{,}902$ bit/s.

```java
public class Capacity {
    static double capacity(double bandwidthHz, double snr) {
        return bandwidthHz * Math.log(1 + snr) / Math.log(2);
    }
    public static void main(String[] args) {
        System.out.printf("%.0f bit/s%n", capacity(3000, 1000));    // 29902
        System.out.printf("%.0f bit/s%n", capacity(3000, 10000));   // 39864
        double dB = 30;
        System.out.printf("%.0f%n", Math.pow(10, dB / 10));         // 1000  (30 dB = 1000x)
    }
}
```

## 4. Pitfalls
- **Quoting SNR in decibels inside the formula.** Convert to a plain ratio first: ratio $= 10^{dB/10}$.
- **Confusing symbol rate with bit rate.** Multiply by bits per symbol.
- **Thinking capacity can be beaten with better hardware alone.** It is a fundamental limit (for given $B$ and $S/N$).
- **Forgetting coding is needed to *approach* capacity.** The theorem says it is possible, not how.

## 5. Try It
A channel signals 2,400 symbols/s with 16 levels. What is the raw bit rate?

<details><summary>Answer</summary>
$2400 \times \log_2 16 = 2400 \times 4 = 9{,}600$ bit/s.
</details>

## 6. Recall
Q: How do you get bit rate from symbol rate?
A: Multiply by $\log_2 M$, where M is the number of symbol levels.

Q: What is the Shannon-Hartley formula?
A: $C = B \log_2(1 + S/N)$.

Q: What happens when you transmit above capacity?
A: Reliable communication is impossible.

@@ 3 | TOPIC | Measuring Information and Message Space | Quantify surprise in bits | MUST
## 1. In Simple Words
If your friend says "the sun will rise tomorrow", you learn almost nothing. If they say "I won the lottery", you learn a lot. **Information equals surprise.** The rarer the event, the more bits it carries. We measure surprise on a scale where one fair coin flip equals exactly 1 bit.

## 2. How It Works
**Message space.** With $n$ binary symbols there are $2^n$ possible messages. Picking one message out of $N$ equally likely ones takes $\log_2 N$ bits.

| Bits | Possible messages |
|---|---|
| 1 | 2 |
| 8 | 256 |
| 20 | 1,048,576 |
| 128 | $3.4 \times 10^{38}$ |

**Self-information of an event** with probability $p$:
$$I(p) = -\log_2 p = \log_2 \frac{1}{p}\ \text{bits}.$$

| Event | p | Information |
|---|---|---|
| Certain event | 1 | 0 bits |
| Fair coin shows heads | 1/2 | 1 bit |
| One face of a fair die | 1/6 | 2.58 bits |
| Specific card from a shuffled deck | 1/52 | 5.70 bits |
| Birthday guess (day of year) | 1/365 | 8.51 bits |

**Why a logarithm?** Information from two independent events should *add*, while probabilities *multiply*. The log turns products into sums: $-\log(p_1 p_2) = -\log p_1 - \log p_2$.

## 3. Worked Example
How much information does rolling a 6 carry, versus learning that the coin landed heads and the die rolled 6?

- Roll 6: $\log_2 6 = 2.585$ bits.
- Heads and 6 together: $p = 1/12$, $\log_2 12 = 3.585$ bits = 1 + 2.585 ✓ (additivity).

```java
public class SelfInfo {
    static double bits(double p) { return -Math.log(p) / Math.log(2); }
    public static void main(String[] args) {
        System.out.printf("%.3f%n", bits(1.0 / 6));          // 2.585
        System.out.printf("%.3f%n", bits(1.0 / 12));         // 3.585
        System.out.printf("%.3f%n", bits(1.0 / 6) + bits(1.0 / 2)); // 3.585
    }
}
```

## 4. Pitfalls
- **Using probability 0.** $\log 0$ is undefined; impossible events never occur.
- **Thinking information depends on meaning.** It depends only on probability.
- **Using `Math.log` as base 2.** Divide by `Math.log(2)`.
- **Forgetting the minus sign** and getting negative bits.

## 5. Try It
How many bits to identify one of 1,000,000 equally likely items?

<details><summary>Answer</summary>
$\log_2 10^6 \approx 19.93$, so about 20 bits.
</details>

## 6. Recall
Q: What is the self-information of an event with probability p?
A: $-\log_2 p$ bits.

Q: Why is a logarithm used?
A: Independent events' information should add while their probabilities multiply.

Q: How many messages can n bits express?
A: $2^n$.

@@ 3 | TOPIC | Markov Chains and Modelling Language | Predict the next symbol from the current one | SHOULD
## 1. In Simple Words
Predicting the weather: if today is sunny, tomorrow is probably sunny again, but if it is rainy, tomorrow may well be rainy. You do not need the whole history, only **today**. A **Markov chain** is a system where the next state depends only on the current state. Applied to text, the next letter or word depends on the previous one, which captures some of the structure of language.

## 2. How It Works
A Markov chain has **states** and **transition probabilities** that sum to 1 from each state.

Weather example:

| From \ To | Sunny | Rainy |
|---|---|---|
| Sunny | 0.8 | 0.2 |
| Rainy | 0.4 | 0.6 |

```mermaid
flowchart LR
  S["Sunny"] -->|"0.8"| S
  S -->|"0.2"| R["Rainy"]
  R -->|"0.6"| R
  R -->|"0.4"| S
```

**Markov's origin.** Andrey Markov (early 1900s) studied sequences of vowels and consonants in a Russian poem to show that dependent events still follow stable long-run laws.

**Markov text.** To model English at the word level: count how often each word follows each other word in a sample text; turn counts to probabilities; generate by repeatedly choosing the next word at random with those probabilities.

- Order 0 (letters independent): gibberish with right letter frequencies.
- Order 1 (depends on the previous symbol): plausible letter pairs.
- Higher orders: text increasingly looks like the source but may just copy chunks.

Shannon used such models to show language is **partly predictable**, so it carries less than the maximum bits per letter, which is the basis for compression.

## 3. Worked Example
Corpus: `the cat sat on the mat and the cat ran`. The word "the" is followed by cat (2 times) and mat (1 time), so $P(\text{cat}\mid\text{the}) = 2/3$, $P(\text{mat}\mid\text{the}) = 1/3$.

```java
import java.util.*;

public class MarkovText {
    public static void main(String[] args) {
        String[] words = "the cat sat on the mat and the cat ran".split(" ");
        Map<String, Map<String, Integer>> counts = new TreeMap<>();
        for (int i = 0; i + 1 < words.length; i++)
            counts.computeIfAbsent(words[i], k -> new TreeMap<>())
                  .merge(words[i + 1], 1, Integer::sum);
        System.out.println(counts.get("the"));   // {cat=2, mat=1}

        // generate 8 words from a fixed seed
        Random rnd = new Random(5);
        String w = "the";
        StringBuilder sb = new StringBuilder(w);
        for (int i = 0; i < 7; i++) {
            Map<String, Integer> next = counts.get(w);
            if (next == null) break;                        // dead end (like "ran")
            int total = next.values().stream().mapToInt(Integer::intValue).sum();
            int r = rnd.nextInt(total);
            for (Map.Entry<String, Integer> e : next.entrySet()) {
                r -= e.getValue();
                if (r < 0) { w = e.getKey(); break; }
            }
            sb.append(' ').append(w);
        }
        System.out.println(sb);
    }
}
```
The first line prints `{cat=2, mat=1}`; the generated sentence depends on the random seed.

## 4. Pitfalls
- **Thinking Markov models understand language.** They only track local statistics.
- **Using too high an order on a small corpus.** It just regurgitates the text.
- **Transition rows not summing to 1.**
- **Believing the future depends on only "recent past" in reality.** That is a modelling assumption.

## 5. Try It
In the weather chain, if today is Rainy, what is the probability that the day after tomorrow is Sunny?

<details><summary>Answer</summary>
Rainy→Sunny→Sunny: 0.4·0.8 = 0.32. Rainy→Rainy→Sunny: 0.6·0.4 = 0.24. Total 0.56.
</details>

## 6. Recall
Q: What is the Markov property?
A: The next state depends only on the current state.

Q: What does a Markov text model learn from a corpus?
A: Counts, hence probabilities, of which symbol follows which.

Q: Why does it matter to information theory?
A: It shows language is predictable, so it can be compressed.

@@ 3 | TOPIC | Information Entropy | Compute the average information of a source | MUST
## 1. In Simple Words
Two coins: one fair, one that lands heads 90% of the time. Which is more **unpredictable**? The fair one, obviously. **Entropy** gives that unpredictability a number: the *average surprise per outcome*. A fair coin has 1 bit of entropy; the loaded coin has only about 0.47 bits. Entropy is also the **shortest average code length** achievable when compressing the source.

## 2. How It Works
For a source with outcome probabilities $p_1, \dots, p_k$:
$$H = -\sum_{i=1}^{k} p_i \log_2 p_i.$$
(Use $0 \log 0 = 0$.)

**Properties**
- $H \ge 0$, and $H = 0$ if one outcome is certain.
- $H$ is **maximal** when all outcomes are equally likely: $H_{\max} = \log_2 k$.
- More predictable means lower entropy.

| Source | Probabilities | Entropy |
|---|---|---|
| Fair coin | 0.5, 0.5 | 1.000 bit |
| Loaded coin | 0.9, 0.1 | 0.469 bit |
| Fair 4-sided die | 0.25 ×4 | 2.000 bits |
| Skewed 3-outcome | 0.5, 0.25, 0.25 | 1.500 bits |
| Skewed 4-outcome | 0.7, 0.1, 0.1, 0.1 | 1.357 bits |
| English letters (single-letter frequencies) | ~26 values | about 4.2 bits (vs $\log_2 26 = 4.7$) |

With context (previous letters), English's entropy per letter is much lower, roughly 1 to 2 bits by Shannon's estimates, so English text compresses by a large factor.

**Source coding theorem (informal).** You cannot compress a source below $H$ bits per symbol on average without losing information, and you can get arbitrarily close.

**Redundancy** $= \log_2 k - H$: the "wasted" capacity that makes errors detectable and also makes compression possible.

## 3. Worked Example
Entropy of $(0.5, 0.25, 0.25)$: $-(0.5 \log_2 0.5 + 0.25 \log_2 0.25 + 0.25 \log_2 0.25) = 0.5 + 0.5 + 0.5 = 1.5$ bits. Matching code: A=`0`, B=`10`, C=`11` has average length $0.5\cdot1 + 0.25\cdot2 + 0.25\cdot2 = 1.5$, hitting the entropy exactly.

```java
public class Entropy {
    static double entropy(double... p) {
        double h = 0;
        for (double x : p) if (x > 0) h -= x * Math.log(x) / Math.log(2);
        return h;
    }
    public static void main(String[] args) {
        System.out.printf("%.3f%n", entropy(0.5, 0.5));              // 1.000
        System.out.printf("%.3f%n", entropy(0.9, 0.1));              // 0.469
        System.out.printf("%.3f%n", entropy(0.5, 0.25, 0.25));       // 1.500
        System.out.printf("%.3f%n", entropy(0.25, 0.25, 0.25, 0.25));// 2.000
    }
}
```

## 4. Pitfalls
- **Confusing entropy with disorder in physics.** Same formula family, different context.
- **Forgetting that probabilities must sum to 1.**
- **Applying entropy to a single message.** It describes the *source*.
- **Assuming you can always hit $H$ exactly.** Integer code lengths give only an approximation (Huffman gets within 1 bit).

## 5. Try It
Compute the entropy of a source with probabilities (0.5, 0.5, 0.0) and of (1/3, 1/3, 1/3).

<details><summary>Answer</summary>
1 bit (the zero-probability outcome adds nothing). $\log_2 3 \approx 1.585$ bits.
</details>

## 6. Recall
Q: What is the entropy formula?
A: $H = -\sum p_i \log_2 p_i$.

Q: When is entropy highest?
A: When all outcomes are equally likely.

Q: What does entropy tell us about compression?
A: The minimum average bits per symbol for lossless compression.

@@ 3 | TOPIC | Compression Codes and Huffman Coding | Build an optimal prefix code from symbol frequencies | MUST
## 1. In Simple Words
Pack a suitcase by putting items you use most near the top so they are quickest to reach. **Huffman coding** does this with bits: frequent symbols get short bit patterns, rare symbols get long ones. Done cleverly, you save a large fraction of the space with *no loss at all*.

## 2. How It Works
**Lossless vs lossy.** Lossless compression (ZIP, PNG) lets you rebuild the exact original. Lossy (JPEG, MP3) throws away detail that people barely notice.

**Huffman algorithm** (builds a binary tree bottom-up):
1. Create a node for each symbol with its frequency.
2. Repeatedly take the **two least frequent** nodes, merge them into a parent whose frequency is the sum.
3. Stop when one node (the root) remains.
4. Read codes: left edge = 0, right edge = 1.

The result is a **prefix-free** code, and it is **optimal** among symbol-by-symbol codes. Its average length $L$ satisfies $H \le L < H + 1$.

Example frequencies per 100 symbols: A 45, B 13, C 12, D 16, E 9, F 5.

| Symbol | Freq | Code | Length |
|---|---|---|---|
| A | 45 | `0` | 1 |
| B | 13 | `101` | 3 |
| C | 12 | `100` | 3 |
| D | 16 | `111` | 3 |
| E | 9 | `1101` | 4 |
| F | 5 | `1100` | 4 |

Total bits per 100 symbols: $45 + 39 + 36 + 48 + 36 + 20 = 224$, i.e. **2.24 bits per symbol**, compared with 3 bits for a fixed code (6 symbols need $\lceil\log_2 6\rceil = 3$). That is a 25% saving. The entropy of this source is about 2.22 bits, so Huffman is very close to the limit.

Different tie-breaks give different but equally good codes; the lengths' total is the same.

**Limits.** No lossless method can shrink *every* input (counting argument: there are fewer short strings than long ones). Already-random data does not compress.

## 3. Worked Example
```java
import java.util.*;

public class Huffman {
    record Node(char sym, int freq, Node left, Node right) {}

    static void collect(Node n, String prefix, Map<Character, String> out) {
        if (n.left == null) { out.put(n.sym, prefix.isEmpty() ? "0" : prefix); return; }
        collect(n.left, prefix + "0", out);
        collect(n.right, prefix + "1", out);
    }
    public static void main(String[] args) {
        char[] syms = {'A', 'B', 'C', 'D', 'E', 'F'};
        int[] freq = {45, 13, 12, 16, 9, 5};
        PriorityQueue<Node> pq = new PriorityQueue<>(Comparator.comparingInt(Node::freq));
        for (int i = 0; i < syms.length; i++) pq.add(new Node(syms[i], freq[i], null, null));
        while (pq.size() > 1) {
            Node a = pq.poll(), b = pq.poll();
            pq.add(new Node('\0', a.freq() + b.freq(), a, b));
        }
        Map<Character, String> codes = new TreeMap<>();
        collect(pq.poll(), "", codes);
        int total = 0;
        for (int i = 0; i < syms.length; i++) total += freq[i] * codes.get(syms[i]).length();
        System.out.println("total bits per 100 symbols: " + total);   // 224
        System.out.println("A = " + codes.get('A'));                    // A = 0
    }
}
```
The exact bit patterns for B to F may differ from the table (tie-breaking), but the total cost is 224.

## 4. Pitfalls
- **Forgetting to send the code table** (or the frequencies) to the decoder.
- **Assuming it works well for uniform data.** No gain when all symbols are equally likely.
- **Treating compression as encryption.** It hides nothing.
- **Compressing already compressed data** expecting a gain.

## 5. Try It
Build a Huffman code for frequencies A 5, B 2, C 1, D 1. What is the total cost?

<details><summary>Answer</summary>
Merge the two smallest: C (1) + D (1) = 2. Then B (2) + that node (2) = 4. Then A (5) + 4 = 9. Lengths: A 1, B 2, C 3, D 3. Cost = 5·1 + 2·2 + 1·3 + 1·3 = 15 bits for 9 symbols; fixed 2-bit code needs 18.
</details>

## 6. Recall
Q: What does Huffman coding do?
A: Gives shorter bit codes to more frequent symbols, making an optimal prefix code.

Q: How does Huffman's average length relate to entropy?
A: $H \le L < H + 1$.

Q: Can lossless compression shrink every possible file?
A: No; some inputs must stay the same size or grow.

@@ 3 | TOPIC | Error Correction | Add smart redundancy so errors can be detected and fixed | MUST
## 1. In Simple Words
If you tell a friend a phone number over a crackly line, you might say each digit twice. If they hear "5, 5, 7, 3" you know something went wrong. If you say each digit *three* times, they can take a vote and fix single mistakes. **Error correction** adds carefully planned extra bits so the receiver can detect and even repair damage.

## 2. How It Works
**Repetition code:** send each bit 3 times; decode by majority vote. Corrects any single flip per group. Cost: three times the data, so a rate of 1/3.

**Parity bit:** append one bit so the total number of 1s is even. Detects any single flip, but cannot say *where* it happened and misses two flips.

**Hamming distance:** the number of positions in which two codewords differ. A code with minimum distance $d$ **detects** $d - 1$ errors and **corrects** $\lfloor (d-1)/2 \rfloor$.

**Hamming(7,4) code** protects 4 data bits using 3 parity bits (7 total), correcting any single-bit error. Bit positions 1 to 7; parity bits sit at positions 1, 2 and 4:
- $p_1$ checks positions 1, 3, 5, 7.
- $p_2$ checks positions 2, 3, 6, 7.
- $p_3$ checks positions 4, 5, 6, 7.

At the receiver, recompute the three checks. The failing checks, read as binary ($p_3p_2p_1$), give the **position of the error** directly.

| Scheme | Overhead | Detects | Corrects |
|---|---|---|---|
| Parity (1 bit per block) | small | 1 error | none |
| Repetition ×3 | 200% | 2 | 1 |
| Hamming(7,4) | 75% | 2 | 1 |

Real systems: RAM with ECC, QR codes, CDs and DVDs (Reed-Solomon), satellite links, and TCP's checksums (detection with retransmission).

Shannon's theorem says good codes exist that make the error as small as you like at any rate below capacity.

## 3. Worked Example
Data bits `1011`. Layout positions 1 to 7: `p1 p2 d1 p3 d2 d3 d4` = `? ? 1 ? 0 1 1`.
- $p_1$: bits at 3,5,7 = 1,0,1 → XOR 0 → $p_1 = 0$.
- $p_2$: bits at 3,6,7 = 1,1,1 → XOR 1 → $p_2 = 1$.
- $p_3$: bits at 5,6,7 = 0,1,1 → XOR 0 → $p_3 = 0$.

Codeword: `0110011`. Flip position 6 (becomes `0110001`). Checks: group 1 (1,3,5,7: 0,1,0,1) passes; group 2 (2,3,6,7: 1,1,0,1) fails; group 3 (4,5,6,7: 0,0,0,1) fails. Binary $p_3p_2p_1 = 110 = 6$: the error is at position 6. Flip it back.

```java
public class Hamming74 {
    static int[] encode(int d1, int d2, int d3, int d4) {
        int[] c = new int[8];              // use indices 1..7
        c[3] = d1; c[5] = d2; c[6] = d3; c[7] = d4;
        c[1] = c[3] ^ c[5] ^ c[7];
        c[2] = c[3] ^ c[6] ^ c[7];
        c[4] = c[5] ^ c[6] ^ c[7];
        return c;
    }
    static int syndrome(int[] c) {
        int s1 = c[1] ^ c[3] ^ c[5] ^ c[7];
        int s2 = c[2] ^ c[3] ^ c[6] ^ c[7];
        int s3 = c[4] ^ c[5] ^ c[6] ^ c[7];
        return s3 * 4 + s2 * 2 + s1;       // 0 = no error, else position
    }
    public static void main(String[] args) {
        int[] c = encode(1, 0, 1, 1);
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 7; i++) sb.append(c[i]);
        System.out.println(sb);                    // 0110011
        c[6] ^= 1;                                 // noise flips position 6
        int pos = syndrome(c);
        System.out.println("error at " + pos);     // error at 6
        c[pos] ^= 1;                               // repair
        System.out.println(syndrome(c));           // 0
    }
}
```

## 4. Pitfalls
- **Confusing detection with correction.** Parity detects only.
- **Assuming it fixes multiple errors.** Hamming(7,4) fixes one; two errors can be miscorrected.
- **Ignoring burst errors.** Real channels corrupt runs of bits; interleaving or Reed-Solomon helps.
- **Adding redundancy without limit.** It lowers the useful data rate.

## 5. Try It
Decode a repetition-3 group `1 0 1`.

<details><summary>Answer</summary>
Majority vote gives 1 (two of three are 1).
</details>

## 6. Recall
Q: What does a parity bit achieve?
A: It detects a single bit error but cannot locate it.

Q: How many errors can a code with minimum distance 3 correct?
A: One.

Q: How does Hamming(7,4) find the error position?
A: The failing parity checks, read as a binary number, equal the position.

@@ 3 | TOPIC | The Search for Extraterrestrial Intelligence | Apply entropy, redundancy and coding ideas to spotting and designing an alien message | NICE
## 1. In Simple Words
Suppose a radio telescope picks up a signal from space. How would you know it is a *message* and not just cosmic static? You would look for **structure**. Random noise has high entropy and no pattern; an intelligent message has repetition and organisation (low entropy compared with the maximum). Information theory is the toolbox for that judgement.

## 2. How It Works
**Distinguishing signal from noise**
- **Narrow bandwidth:** natural processes rarely concentrate power in a very narrow frequency band; many searches look for narrow-band signals.
- **Statistical structure:** compute entropy or compression ratio. Noise barely compresses; structured data compresses well.
- **Repetition and redundancy:** repeated blocks suggest design (like the redundancy in a human language).
- **Self-explanatory encoding:** use counting, simple mathematics and picture grids that any technological civilisation could notice.

**The Arecibo message (1974).** A radio message of **1,679 bits** was sent toward a star cluster. The number 1,679 equals $23 \times 73$, the product of two primes. A receiver that tries to arrange the bits into a rectangle has *only one* sensible choice (23 by 73 or 73 by 23), which yields a picture of numbers, DNA and the solar system. Choosing a semiprime length builds the decoding hint into the message itself.

**Error correction matters too.** Interstellar signals are extremely faint, so strong error-correcting codes and repetition are essential.

**Communicating assumptions.** Any decoding requires shared assumptions (binary, counting, primes). Messages try to lean only on universal mathematics.

## 3. Worked Example
Test "structure" with a crude compression check: random-looking text versus patterned text.

```java
import java.io.ByteArrayOutputStream;
import java.util.Random;
import java.util.zip.Deflater;

public class StructureTest {
    static int compressedSize(byte[] data) {
        Deflater d = new Deflater();
        d.setInput(data);
        d.finish();
        byte[] buf = new byte[data.length * 2 + 64];
        int size = 0;
        while (!d.finished()) size += d.deflate(buf);
        d.end();
        return size;
    }
    public static void main(String[] args) {
        byte[] noise = new byte[1679];
        new Random(3).nextBytes(noise);
        byte[] pattern = new byte[1679];
        for (int i = 0; i < pattern.length; i++) pattern[i] = (byte) ((i % 23 < 8) ? 1 : 0);

        System.out.println("noise:   " + compressedSize(noise) + " bytes");     // close to 1679, may exceed
        System.out.println("pattern: " + compressedSize(pattern) + " bytes");    // far smaller
        System.out.println(23 * 73);                                              // 1679
    }
}
```
Noise barely compresses; the patterned data shrinks to a small fraction. Exact sizes depend on the compressor version.

## 4. Pitfalls
- **Calling any low-entropy signal alien.** Natural phenomena (pulsars) are very regular.
- **Assuming aliens use our number system.** Messages rely on mathematical universals as a guess.
- **Forgetting interference from human technology.** Many "detections" prove to be satellites or equipment.
- **Treating the Arecibo hint as proven to work.** It is a design argument, not a tested fact.

## 5. Try It
Why is 1,679 a clever message length compared with, say, 1,680?

<details><summary>Answer</summary>
1,679 has only the factorisation 23 × 73, so only one rectangular layout is possible. 1,680 has many factor pairs, so the picture is ambiguous.
</details>

## 6. Recall
Q: What distinguishes a message from noise statistically?
A: Structure and redundancy: lower entropy and better compressibility than random noise.

Q: Why was the Arecibo message 1,679 bits long?
A: It is the product of two primes (23 and 73), forcing a unique 2D arrangement.

Q: Why are error-correcting codes vital for interstellar signals?
A: The signals are extremely weak, so noise would otherwise corrupt them.
