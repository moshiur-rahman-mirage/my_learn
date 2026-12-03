@@ 1 | MODULE | Phase 1 — How LLMs Work | Tokens, embeddings, transformers, training stages, sampling, context windows and hallucination | MUST
# Phase 1: How LLMs Work

You already build backends that call databases, queues and third-party APIs. A large language model (LLM) is one more dependency, but an unusual one: it is probabilistic, it charges per token, and it can be confidently wrong. This phase gives you a working mental model of what happens between "send prompt" and "receive text", at the level an engineer needs to make good design decisions. You will not derive any maths here.

The topics follow the data. Text is split into **tokens**, tokens become **embeddings** (vectors), a **transformer** mixes those vectors using **attention**, and the model outputs a probability for every possible next token. **Sampling** picks one, and the loop repeats inside a limited **context window**. Finally, you will see why this design produces **hallucinations** and what that means for the app you build.

**Running example: DocPilot.** Across this plan you build DocPilot, an internal support assistant for a fictional company called Northwind Logistics. Employees ask it questions such as "How do I rotate my VPN certificate?" and it answers from Northwind's internal docs, with citations. Each phase adds a piece.

@@ 2 | MODULE | From text to numbers | How text becomes tokens and tokens become vectors | MUST
# From text to numbers

A neural network can only do arithmetic on numbers. Before a model can "read" a DocPilot question, two conversions happen. First a **tokenizer** chops the text into pieces from a fixed vocabulary and maps each piece to an integer ID. Then an **embedding table** turns each ID into a long vector of floating-point numbers that captures something about its meaning.

These two steps explain a surprising number of practical facts: why APIs bill per token rather than per word, why models sometimes miscount letters, why non-English text costs more, and why "similar meaning" can be computed with a dot product. The second idea, embeddings, returns in Phase 5 as the foundation of vector search and RAG.

@@ 3 | TOPIC | Tokens and tokenization | What a token is, how BPE builds a vocabulary, and why billing and limits use tokens | MUST
# Tokens and tokenization

## 1. In Simple Words
**Analogy: a Scrabble bag with whole-word tiles.** Imagine a Scrabble set that has single letters, but also ready-made tiles for common chunks like "ing", "the" and "certificate". To spell a word you grab the biggest tiles that fit. Common words take one tile; rare words take several small ones.

| Scrabble | LLM |
|---|---|
| The set of available tiles | The tokenizer's vocabulary (tens of thousands to a few hundred thousand entries) |
| Picking the biggest tile that fits | Merging characters into the longest known pieces |
| Number of tiles used | Token count, which is what you are billed for |
| Tile number printed on the back | Token ID, the integer the model actually sees |

A token is a chunk of text, often a word or part of a word, that the model treats as one unit. Models never see letters or words directly; they see a list of token IDs. Everything about limits and cost is measured in tokens.

## 2. How It Works
Most modern tokenizers use **byte-pair encoding (BPE)** or a close relative (WordPiece, SentencePiece unigram).

Training a BPE tokenizer (done once, before the model is trained):
1. Start with a vocabulary of all single bytes (256 entries), so any text can be encoded.
2. Count every adjacent pair of symbols in a large corpus.
3. Merge the most frequent pair into a new symbol and add it to the vocabulary.
4. Repeat until the vocabulary reaches the target size.

Encoding new text replays those merges in order. Frequent words end up as one token; rare words, typos, code identifiers and many non-Latin scripts split into several.

Useful rules of thumb for English prose (approximate, and they differ by tokenizer):

| Measure | Rough value |
|---|---|
| Characters per token | about 4 |
| Tokens per English word | about 1.3 |
| 1,000 tokens | about 750 words |

Consequences you will meet in practice:
- **Billing and limits** use tokens: input tokens, output tokens, and the context window are all token counts.
- **Different models, different tokenizers.** The same text can have noticeably different token counts on different model families. Always count with the provider's own tool.
- **Character-level tasks are hard.** Asking "how many r's in strawberry" is awkward because the model sees two or three chunks, not ten letters.
- **Language cost.** Languages under-represented in the tokenizer's training data can take two to four times more tokens for the same meaning.
- **Whitespace and formatting count.** Pretty-printed JSON with deep indentation burns tokens on spaces.

## 3. Worked Example
DocPilot will send a system prompt plus retrieved docs with every question. Let's estimate size and then get an exact count.

A tiny BPE simulation shows how merges work:

```python
from collections import Counter

words = ["low", "lower", "lowest", "newest", "widest"]
corpus = [list(w) + ["</w>"] for w in words]

def most_common_pair(corpus):
    pairs = Counter()
    for symbols in corpus:
        for a, b in zip(symbols, symbols[1:]):
            pairs[(a, b)] += 1
    return pairs.most_common(1)[0][0]

def merge(corpus, pair):
    out = []
    for symbols in corpus:
        merged, i = [], 0
        while i < len(symbols):
            if i < len(symbols) - 1 and (symbols[i], symbols[i + 1]) == pair:
                merged.append(symbols[i] + symbols[i + 1])
                i += 2
            else:
                merged.append(symbols[i])
                i += 1
        out.append(merged)
    return out

for step in range(4):
    pair = most_common_pair(corpus)
    corpus = merge(corpus, pair)
    print(step + 1, pair, corpus[2])
```

Output:
```text
1 ('l', 'o') ['lo', 'w', 'e', 's', 't', '</w>']
2 ('lo', 'w') ['low', 'e', 's', 't', '</w>']
3 ('e', 's') ['low', 'es', 't', '</w>']
4 ('es', 't') ['low', 'est', '</w>']
```

After four merges, "lowest" is three symbols instead of seven. Real tokenizers run tens of thousands of merges.

For the real count, ask the provider. With the Anthropic SDK (verify current version):

```python
import anthropic

client = anthropic.Anthropic()  # reads ANTHROPIC_API_KEY
count = client.messages.count_tokens(
    model="claude-sonnet-5-5",
    system="You are DocPilot, Northwind's internal support assistant.",
    messages=[{"role": "user", "content": "How do I rotate my VPN certificate?"}],
)
print(count.input_tokens)
```

Budget estimate: a 1,500-word system prompt plus five 400-word doc chunks is about 3,500 words, roughly 4,500 tokens of input per question before the user even types.

## 4. Pitfalls
- **Estimating with `len(text.split())`.** Words are not tokens. Use the provider's counter, or at least multiply words by about 1.3 for English.
- **Reusing one model's tokenizer for another.** Counts drift between families; budget with the tokenizer of the model you call.
- **Forgetting output tokens.** Output is usually priced higher than input. Set `max_tokens` deliberately.
- **Sending bloated JSON.** Minify structured data or convert it to compact text before putting it in a prompt.
- **Expecting exact character manipulation.** For counting letters or reversing strings, do it in code, not in the model.

## 5. Try It
1. Run the BPE script with two more merge steps. What does `corpus[3]` ("newest") look like?
2. A user pastes a 12,000-character log file into DocPilot. Roughly how many tokens is that?

<details><summary>Answer</summary>

1. Step 5 merges `('est', '</w>')`, so "newest" becomes `['n', 'e', 'w', 'est</w>']`. Step 6 merges `('low', '</w>')` (from "low"), which leaves "newest" unchanged. Frequent endings get merged before rarer stems like "new".
2. Logs are dense with symbols and numbers, so expect fewer than 4 characters per token: somewhere around 3,000 to 4,000 tokens. Count it exactly before deciding whether to truncate.
</details>

## 6. Recall
Q: What is a token?
A: A chunk of text from the tokenizer's fixed vocabulary, often a word or word piece, mapped to an integer ID that the model processes.

Q: How does BPE build its vocabulary?
A: It starts from single bytes and repeatedly merges the most frequent adjacent pair into a new symbol until the vocabulary reaches a target size.

Q: Roughly how many tokens is 750 English words?
A: About 1,000 tokens, though the exact figure depends on the tokenizer.

Q: Why do models struggle to count letters in a word?
A: They see a few multi-letter tokens rather than individual characters.

@@ 3 | TOPIC | Embeddings: meaning as vectors | How token and text embeddings place meaning in a geometric space | MUST
# Embeddings: meaning as vectors

## 1. In Simple Words
**Analogy: a map of a city's restaurants.** Put every restaurant on a map where nearby means similar: sushi bars cluster in one corner, pizza places in another, and a "Japanese-Italian fusion" spot sits between them. You can find "places like this one" by looking at neighbours.

| Restaurant map | Embeddings |
|---|---|
| A restaurant | A token, sentence or document |
| Its coordinates | Its embedding vector (hundreds or thousands of numbers) |
| Nearby restaurants | Texts with similar meaning |
| Map has 2 dimensions | Embedding space has hundreds to thousands of dimensions |

An embedding is a list of numbers that represents meaning, so that similar meanings land close together. Inside an LLM, each token gets an embedding as the first step. Separately, **embedding models** turn whole passages into one vector, which is what DocPilot will use to search docs.

## 2. How It Works
**Two kinds of embeddings matter to you:**

| Kind | Where it lives | What it represents | You use it for |
|---|---|---|---|
| Token embeddings | First layer of every LLM | One token, before context is mixed in | Nothing directly; it is internal |
| Text (sentence) embeddings | Output of a dedicated embedding model | A whole sentence, paragraph or chunk | Semantic search, clustering, deduplication, RAG |

**Token embeddings.** The model holds an embedding table with one row per vocabulary entry. Token ID 1534 simply selects row 1534. These rows are learned during training: tokens used in similar contexts drift to similar positions. The vector for "certificate" starts context-free; the transformer layers then adjust it based on surrounding words (see *Transformers and attention, intuitively*).

**Text embeddings.** An embedding model (often a transformer encoder trained with a contrastive objective) reads a passage and outputs one fixed-length vector. Training pushes pairs that belong together (a question and its answer, a title and its body) close, and unrelated pairs apart.

**Measuring closeness.** The standard measure is **cosine similarity**: the cosine of the angle between two vectors, from -1 (opposite) to 1 (same direction). If vectors are normalised to length 1, cosine similarity equals the dot product, which is fast to compute. See *Cosine similarity, dot product and vector math* in Phase 2.

**Properties to know:**
- Dimensions are not individually meaningful ("dimension 37 = colour" is not a thing). Meaning lives in relative positions.
- Vectors from different embedding models are not comparable. Switching models means re-embedding everything.
- Embeddings capture topical and semantic similarity well, but they can miss exact identifiers (error code `E-4012` versus `E-4021`). Phase 6 fixes this with hybrid search.

## 3. Worked Example
Here are toy 3-dimensional "embeddings" for four DocPilot doc titles. Real ones have hundreds of dimensions, but the arithmetic is identical.

```python
import math

docs = {
    "Rotate your VPN certificate": [0.9, 0.1, 0.0],
    "VPN connection drops on Wi-Fi": [0.8, 0.3, 0.1],
    "Submit a travel expense claim": [0.0, 0.2, 0.9],
    "Reset your laptop password": [0.5, 0.7, 0.1],
}
query = [0.85, 0.15, 0.05]  # "my vpn cert expired"

def cosine(a, b):
    dot = sum(x * y for x, y in zip(a, b))
    return dot / (math.sqrt(sum(x * x for x in a)) * math.sqrt(sum(y * y for y in b)))

for title, vec in sorted(docs.items(), key=lambda kv: -cosine(query, kv[1])):
    print(f"{cosine(query, vec):.3f}  {title}")
```

Output:
```text
0.996  Rotate your VPN certificate
0.982  VPN connection drops on Wi-Fi
0.715  Reset your laptop password
0.094  Submit a travel expense claim
```

The query never contains the word "rotate", yet the rotation doc ranks first because its vector points the same way. This is semantic search in miniature.

## 4. Pitfalls
- **Mixing vectors from two embedding models.** Their spaces are unrelated; similarity scores become noise. Store the model name with every vector.
- **Reading meaning into single dimensions.** Only distances and directions carry meaning.
- **Assuming embeddings match exact strings.** IDs, SKUs and error codes need keyword search alongside vectors.
- **Comparing raw scores across models.** A cosine of 0.8 means different things for different models; tune thresholds per model.

## 5. Try It
1. Add a doc "VPN certificate expired error" with vector `[0.88, 0.12, 0.02]`. Where does it rank?
2. Why can't you take an embedding from DocPilot's embedding model and feed it into Claude as input?

<details><summary>Answer</summary>

1. It ranks first with a cosine of about 0.999 (0.9986), since it points almost exactly along the query vector.
2. The chat model has its own internal token embedding table and accepts token IDs, not external vectors. The two spaces are unrelated; you pass text, not vectors, to a chat API.
</details>

## 6. Recall
Q: What is an embedding?
A: A vector of numbers representing an item's meaning, arranged so that similar meanings are close together.

Q: What is the difference between token embeddings and text embeddings?
A: Token embeddings are rows in an LLM's first layer, one per vocabulary token; text embeddings are single vectors produced by an embedding model for a whole passage.

Q: When does cosine similarity equal the dot product?
A: When both vectors are normalised to length 1.

Q: What must you do if you switch embedding models?
A: Re-embed every document, because vectors from different models are not comparable.

@@ 2 | MODULE | Inside the model | Attention, transformers, next-token prediction and how chat models are trained | MUST
# Inside the model

Once text is a sequence of vectors, the **transformer** takes over. Its key idea, **attention**, lets every token look at every other token and pull in the context it needs, so "bank" in "river bank" ends up represented differently from "bank" in "bank transfer". Stack dozens of these layers and you get a model that predicts the next token remarkably well.

The second topic explains how that raw next-token predictor becomes a helpful chat assistant: pretraining on huge text corpora, then instruction tuning and preference training. Knowing these stages explains behaviour you will see daily: why models follow instructions, why they have a knowledge cutoff, and why they are trained to sound confident.

@@ 3 | TOPIC | Transformers and attention, intuitively | How self-attention mixes context into each token and why transformers scale | MUST
# Transformers and attention, intuitively

## 1. In Simple Words
**Analogy: a meeting where everyone takes notes on everyone else.** Picture a meeting where each attendee (a token) asks a question ("who here tells me what I refer to?"), wears a name badge describing what they offer, and holds notes they can share. Each person looks around, decides how relevant every badge is to their question, and copies a weighted mix of the others' notes into their own.

| Meeting | Attention |
|---|---|
| The question each person asks | Query vector (Q) |
| The name badge | Key vector (K) |
| The notes they share | Value vector (V) |
| How relevant a badge is | Score = query · key, turned into weights by softmax |
| Updated notes after the meeting | The token's new, context-aware vector |
| Many meetings in a row | Many stacked transformer layers |

Attention lets each token gather information from the tokens that matter to it. After many layers, each token's vector encodes its meaning in context. The final position's vector is then used to predict the next token.

## 2. How It Works
**One self-attention step**, for each token position:
1. Multiply the token's vector by three learned matrices to get **Q**, **K** and **V**.
2. Score it against every token: `score_j = Q · K_j / sqrt(d)` (dividing by the square root of the dimension keeps numbers stable).
3. Apply **softmax** to turn scores into weights that sum to 1.
4. Output = weighted sum of all the V vectors.

**Causal masking.** In a decoder (the GPT/Claude style), a token may only attend to earlier positions, not future ones. That is what makes it a next-token predictor.

**Multi-head attention.** The model runs several attention computations in parallel ("heads"), each with its own Q/K/V matrices. One head might track grammar, another coreference ("it" refers to "certificate"), another formatting. Their outputs are concatenated.

**A transformer block** = multi-head attention, then a small feed-forward network applied to each position, with residual connections and normalisation around both. Models stack tens to over a hundred blocks.

**Positional information.** Attention by itself ignores order, so models add position signals (modern models typically use rotary position embeddings).

**Why it matters to an engineer:**

| Property | Practical effect |
|---|---|
| Every token attends to every earlier token | Cost grows with context length; long prompts are slower and pricier |
| Generation is one token at a time | Output tokens dominate latency; streaming helps perceived speed |
| Keys and values can be cached per prefix | Providers offer prompt caching for repeated prefixes (Phase 10) |
| Attention is learned, not guaranteed | Facts buried in the middle of long contexts can be missed |

## 3. Worked Example
Compute one attention step by hand for the token "it" in "The certificate expired so renew it", using tiny 2-D vectors.

```python
import math

tokens = ["certificate", "expired", "renew", "it"]
keys = {"certificate": [1.0, 0.2], "expired": [0.1, 0.9], "renew": [0.3, 0.4], "it": [0.2, 0.1]}
values = {"certificate": [10.0, 0.0], "expired": [0.0, 10.0], "renew": [5.0, 5.0], "it": [1.0, 1.0]}
query_it = [2.0, 0.3]  # "it" is looking for a noun to refer to
d = 2

scores = [sum(q * k for q, k in zip(query_it, keys[t])) / math.sqrt(d) for t in tokens]
exps = [math.exp(s) for s in scores]
weights = [e / sum(exps) for e in exps]
output = [sum(w * values[t][i] for w, t in zip(weights, tokens)) for i in range(2)]

for t, w in zip(tokens, weights):
    print(f"{t:12s} {w:.2f}")
print("new vector for 'it':", [round(x, 2) for x in output])
```

Output:
```text
certificate  0.49
expired      0.16
renew        0.19
it           0.16
new vector for 'it': [6.04, 2.71]
```

"it" puts nearly half its attention on "certificate", so its new vector leans towards the certificate's value. Real models learn Q, K and V so that this kind of linking happens automatically.

## 4. Pitfalls
- **Thinking the model "reads" like a human.** It computes weighted mixes of vectors; there is no guaranteed step where it checks every fact in your context.
- **Assuming long context is free.** Attention cost grows with length, so 100k-token prompts are slower and cost more. Retrieve only what you need.
- **Treating attention weights as explanations.** They are a weak signal of why a model answered something; do not build audit features on them.
- **Ignoring position effects.** Put key instructions and the most relevant docs where models handle them well (beginning or end), and test it.

## 5. Try It
1. Change `query_it` to `[0.1, 2.0]`. Which token gets the most attention now, and why?
2. Why does a decoder model need causal masking during training?

<details><summary>Answer</summary>

1. "expired" wins with a weight of about 0.45, because the query now points along the second dimension, where "expired" has its large key value.
2. Training asks the model to predict each next token. If a position could attend to future tokens, it could simply copy the answer, and it would learn nothing useful.
</details>

## 6. Recall
Q: What are Q, K and V in attention?
A: Query, key and value vectors: a token's query is compared with every key to get weights, which are used to average the values.

Q: What does causal masking do?
A: It stops each token attending to later tokens, so the model can only use the past to predict the next token.

Q: Why use multiple attention heads?
A: Each head can learn a different kind of relationship, such as syntax or coreference, in parallel.

Q: Why are long prompts slower and more expensive?
A: Every token attends to the tokens before it, so compute grows with context length.

@@ 3 | TOPIC | Next-token prediction and training stages | Pretraining, instruction tuning and preference training, and what each gives you | MUST
# Next-token prediction and training stages

## 1. In Simple Words
**Analogy: training a new support hire.** First they read every manual, forum and book in the library for years (pretraining): they know a lot but ramble. Then a mentor shows them thousands of model answers to real tickets (instruction tuning): now they respond in the right format. Finally, managers rate pairs of their answers and they learn which style people prefer (preference training): polite, helpful, safe.

| New hire | LLM |
|---|---|
| Reading the library | Pretraining on trillions of tokens |
| Copying model answers | Supervised fine-tuning (SFT) on instruction-response pairs |
| Learning from manager ratings | RLHF or similar preference optimisation |
| Their reading stopped at a date | Knowledge cutoff |

An LLM is, at its core, a function that outputs a probability for every possible next token. Generation repeats that one step. The training stages shape *which* continuations are likely.

## 2. How It Works
**The core loop (inference):**
1. Tokenise the prompt.
2. Run the transformer; get a probability distribution over the vocabulary for the next position.
3. Pick a token (see *Sampling*), append it, repeat until a stop token or `max_tokens`.

**Stage 1: Pretraining.** The model sees huge amounts of text and learns to predict the next token. The loss is cross-entropy: how surprised the model was by the true next token. To predict well, it must absorb grammar, facts, coding patterns and reasoning shortcuts. Result: a **base model** that continues text but does not reliably follow instructions.

**Stage 2: Supervised fine-tuning (SFT).** Train further on curated conversations: a prompt and an ideal response. The model learns the assistant format, roles and turn-taking.

**Stage 3: Preference training.** Humans (or AI raters guided by written principles) compare responses. Techniques include RLHF (train a reward model, then optimise the LLM with reinforcement learning), DPO (optimise directly on preference pairs) and constitution-based AI feedback. This stage shapes helpfulness, honesty, refusal behaviour and tone.

**Stage 4 (many recent models): reasoning training.** Reinforcement learning on tasks with checkable answers (maths, code) teaches models to produce longer internal reasoning before answering. Providers expose this as "thinking" or "reasoning" modes (verify current version).

**What each stage means for you:**

| Fact | Consequence for DocPilot |
|---|---|
| Knowledge frozen at a cutoff | It cannot know Northwind's docs; you must supply them (RAG) |
| Trained to be helpful | It may guess rather than say "I don't know"; instruct it to abstain |
| Learned a chat format | Use roles properly; the system prompt sets behaviour |
| Probabilistic outputs | Same prompt can give different answers; design tests accordingly |

## 3. Worked Example
A model's raw output for the next token is a vector of **logits** (scores). Softmax turns them into probabilities. Suppose DocPilot's answer so far is "To rotate your VPN" and the model scores five candidates:

```python
import math

logits = {" certificate": 4.0, " cert": 2.5, " key": 2.0, " password": 0.5, " banana": -3.0}
total = sum(math.exp(v) for v in logits.values())
probs = {tok: math.exp(v) / total for tok, v in logits.items()}

for tok, p in sorted(probs.items(), key=lambda kv: -kv[1]):
    print(f"{tok!r:16} {p:.3f}")

true_next = " certificate"
print("cross-entropy loss:", round(-math.log(probs[true_next]), 3))
```

Output:
```text
' certificate'   0.720
' cert'          0.161
' key'           0.097
' password'      0.022
' banana'        0.001
cross-entropy loss: 0.329
```

If the true next token is " certificate", the loss is low (0.329). If it had been " password", the loss would be `-ln(0.022)`, about 3.8. Pretraining nudges billions of weights to lower this loss across trillions of examples.

## 4. Pitfalls
- **"The model looks things up."** A plain LLM call does not search anything; it predicts from weights plus your prompt. Tools or RAG add lookup.
- **Expecting knowledge after the cutoff.** Provide current facts in the prompt.
- **Treating fluent text as verified.** Preference training rewards confident, helpful-sounding answers; verify against sources.
- **Using a base model for chat.** Use instruction-tuned models for applications; base models are for research and some fine-tuning.

## 5. Try It
1. Using the logits above, compute the loss if the true next token were " key".
2. A teammate says "Claude must have read our wiki, it knows our product name." Give two other explanations.

<details><summary>Answer</summary>

1. `-ln(0.097)` is about 2.33.
2. The name may be a common word or appear on the public web, or the information was in the prompt or retrieved context. A model only knows private docs if they are supplied at request time or were public before the cutoff.
</details>

## 6. Recall
Q: What does an LLM output at each step?
A: A probability distribution over every token in its vocabulary for the next position.

Q: What are the main training stages of a chat model?
A: Pretraining on large text corpora, supervised fine-tuning on example conversations, and preference training such as RLHF or DPO.

Q: What is cross-entropy loss in next-token prediction?
A: The negative log of the probability the model gave to the true next token; lower means less surprised.

Q: Why does a model need RAG to answer questions about internal docs?
A: Its knowledge is frozen at the training cutoff and never included your private documents.

@@ 2 | MODULE | Generation controls and limits | Sampling settings, context windows and hallucination | MUST
# Generation controls and limits

You now know the model produces a probability distribution for each next token. This section covers the levers and limits that turn that distribution into real responses. **Sampling parameters** (temperature, top-p, top-k) decide how adventurous each pick is. The **context window** caps how much text, input plus output, the model can handle in one call. And **hallucination**, the model stating false things fluently, follows directly from how generation works.

These three ideas drive concrete DocPilot design choices: a low temperature for factual answers, a token budget for retrieved docs, and a grounding strategy with citations so users can check claims.

@@ 3 | TOPIC | Sampling: temperature, top-p and top-k | How decoding settings trade predictability against variety | MUST
# Sampling: temperature, top-p and top-k

## 1. In Simple Words
**Analogy: a jukebox with a "surprise me" dial.** The jukebox ranks songs by how much you will like them. Dial at zero: it always plays the top song. Turn it up: lower-ranked songs get a real chance. Top-k says "only consider the top 10"; top-p says "only consider the songs that together make up 90% of the likely picks".

| Jukebox | Sampling |
|---|---|
| Song ranking | Next-token probabilities |
| "Surprise me" dial | Temperature |
| Only the top 10 songs | Top-k |
| Smallest set covering 90% of likelihood | Top-p (nucleus sampling) |

Sampling settings control how the next token is chosen from the probabilities. Low temperature gives focused, repeatable output; high temperature gives varied, creative, and more error-prone output.

## 2. How It Works
**Temperature (T)** divides the logits before softmax: `p_i = softmax(logit_i / T)`.
- T < 1 sharpens the distribution: the top token dominates.
- T = 1 keeps the model's raw distribution.
- T > 1 flattens it: unlikely tokens get more chance.
- T near 0 approaches **greedy decoding** (always the top token).

**Top-k** keeps only the k most likely tokens, renormalises, then samples.

**Top-p (nucleus)** sorts tokens by probability and keeps the smallest set whose cumulative probability reaches p, then samples from that set. It adapts: when the model is confident the set is tiny; when unsure, it is larger.

**Typical settings:**

| Task | Temperature | Notes |
|---|---|---|
| Extraction, classification, JSON | 0 to 0.2 | Repeatability matters |
| DocPilot factual answers | 0 to 0.3 | Grounded, consistent |
| Drafting emails, summaries | 0.5 to 0.8 | Some variety |
| Brainstorming names | 0.9 to 1.0 | Variety is the point |

**Important facts:**
- Temperature 0 is *not* a determinism guarantee. Floating-point effects, batching on the provider side and model updates can still vary output.
- Providers usually advise tuning temperature *or* top-p, not both. Some newer models restrict or ignore these parameters, especially in reasoning modes (verify current version).
- Ranges differ: Anthropic's temperature runs 0 to 1; some other APIs allow up to 2 (verify current version).

## 3. Worked Example
Apply temperature and top-p to five candidate tokens.

```python
import math

logits = {"certificate": 4.0, "cert": 2.5, "key": 2.0, "password": 0.5, "banana": -3.0}

def softmax(scores, temperature):
    scaled = {t: s / temperature for t, s in scores.items()}
    m = max(scaled.values())
    exps = {t: math.exp(s - m) for t, s in scaled.items()}
    total = sum(exps.values())
    return {t: e / total for t, e in exps.items()}

for temp in (0.5, 1.0, 1.5):
    probs = softmax(logits, temp)
    print(temp, {t: round(p, 3) for t, p in probs.items()})

def top_p(probs, p):
    kept, cumulative = [], 0.0
    for tok, pr in sorted(probs.items(), key=lambda kv: -kv[1]):
        kept.append(tok)
        cumulative += pr
        if cumulative >= p:
            break
    return kept

print("top-p 0.9 at T=1:", top_p(softmax(logits, 1.0), 0.9))
```

Output:
```text
0.5 {'certificate': 0.935, 'cert': 0.047, 'key': 0.017, 'password': 0.001, 'banana': 0.0}
1.0 {'certificate': 0.72, 'cert': 0.161, 'key': 0.097, 'password': 0.022, 'banana': 0.001}
1.5 {'certificate': 0.575, 'cert': 0.212, 'key': 0.152, 'password': 0.056, 'banana': 0.005}
top-p 0.9 at T=1: ['certificate', 'cert', 'key']
```

At T=0.5 "certificate" is chosen about 94% of the time. At T=1.5 it drops to 58%, and "password" has a 5.6% chance, which in a factual answer is a mistake waiting to happen. Top-p 0.9 cuts the tail ("password", "banana") entirely.

In an API call:

```python
import anthropic

client = anthropic.Anthropic()
reply = client.messages.create(
    model="claude-sonnet-5-5",
    max_tokens=400,
    temperature=0.2,
    messages=[{"role": "user", "content": "Summarise our VPN policy in 3 bullets."}],
)
print(reply.content[0].text)
```

## 4. Pitfalls
- **Believing temperature 0 is deterministic.** Design tests to tolerate small wording differences; compare meaning, not exact strings.
- **High temperature for facts.** It increases the chance of picking a wrong token that the model then commits to.
- **Tuning temperature and top-p together blindly.** Change one, measure with evals, then decide.
- **Fixing bad prompts with sampling.** If answers are wrong at T=0, the problem is the prompt or context, not the dial.

## 5. Try It
1. At T=1, what does top-p 0.7 keep? What about 0.95?
2. DocPilot sometimes gives two different answers to the same question. List two fixes.

<details><summary>Answer</summary>

1. Top-p 0.7 keeps only "certificate" (0.720 already passes 0.7). Top-p 0.95 keeps "certificate", "cert" and "key" (cumulative 0.881 before "key", 0.978 after).
2. Lower the temperature, and give clearer grounded context and instructions so the right answer is far more probable. Also cache answers to frequent questions if consistency matters.
</details>

## 6. Recall
Q: What does temperature do mathematically?
A: It divides the logits before softmax; values below 1 sharpen the distribution and values above 1 flatten it.

Q: How does top-p differ from top-k?
A: Top-k keeps a fixed number of tokens; top-p keeps the smallest set whose cumulative probability reaches p, so its size adapts.

Q: Is temperature 0 fully deterministic?
A: No. Provider-side batching, floating-point effects and model updates can still change outputs.

Q: What temperature range suits DocPilot's factual answers?
A: Low, roughly 0 to 0.3, for focused and consistent output.

@@ 3 | TOPIC | Context windows and their limits | What fits in a call, how input and output share it, and how to budget | MUST
# Context windows and their limits

## 1. In Simple Words
**Analogy: a whiteboard in a meeting room.** Everything the model can consider in one call must be written on one whiteboard: the instructions, the conversation so far, the documents, and the answer it is writing. When the board is full, something must be erased. The model remembers nothing between meetings except what you write on the board again.

| Whiteboard | Context window |
|---|---|
| Board size | Maximum tokens per call |
| Rules written at the top | System prompt |
| Notes from earlier discussion | Previous messages you resend |
| Reference printouts pinned up | Retrieved documents |
| Space left for the answer | Room for output tokens (`max_tokens`) |

The context window is the maximum number of tokens a model can process in one request, counting input and output. The model is stateless: every call must include everything it needs.

## 2. How It Works
**Budget equation:**

`system + tools + conversation history + retrieved context + user message + max_tokens <= context window`

Context windows on current frontier models run from hundreds of thousands of tokens up to about a million on some models and tiers (verify current version). Maximum *output* per call is much smaller than the window and set separately.

**Bigger is not automatically better:**

| Issue | Effect |
|---|---|
| Cost | You pay for every input token on every call |
| Latency | Longer prompts take longer to process before the first output token |
| Attention dilution | Models can miss facts placed in the middle of very long contexts ("lost in the middle") |
| Noise | Irrelevant documents can distract the model and lower answer quality |

**Strategies for staying within budget:**
1. **Retrieve, don't dump.** Send the top few relevant chunks, not the entire knowledge base (Phase 6).
2. **Trim history.** Keep the last N turns, and summarise older ones into a short note.
3. **Truncate inputs.** Cap pasted logs or files; keep head and tail.
4. **Reserve output space.** Compute the input size first, then set `max_tokens`.
5. **Cache stable prefixes.** System prompts and fixed docs can use prompt caching (Phase 10).

**Statelessness.** Chat UIs feel like memory, but the app resends history each turn. That is also why conversation cost grows with every turn.

## 3. Worked Example
DocPilot's budget planner. Assume a 200,000-token window, a 2,000-token answer limit and a policy of using at most 30,000 input tokens per call to control cost.

```python
WINDOW = 200_000
MAX_OUTPUT = 2_000
INPUT_POLICY = 30_000

system_tokens = 1_200
tool_tokens = 800
user_tokens = 60
history = [900, 1_100, 750, 1_400, 1_000, 1_300]  # oldest first
chunk_tokens = [450] * 40  # 40 candidate chunks from retrieval

fixed = system_tokens + tool_tokens + user_tokens
kept_history = []
for turn in reversed(history):           # keep most recent turns first
    if sum(kept_history) + turn > 4_000:
        break
    kept_history.insert(0, turn)

remaining = min(INPUT_POLICY, WINDOW - MAX_OUTPUT) - fixed - sum(kept_history)
n_chunks = min(len(chunk_tokens), remaining // 450)

total_input = fixed + sum(kept_history) + n_chunks * 450
print("history turns kept:", len(kept_history), "tokens:", sum(kept_history))
print("chunks that fit:", n_chunks)
print("total input:", total_input, "+ output reserve:", MAX_OUTPUT)
```

Output:
```text
history turns kept: 3 tokens: 3700
chunks that fit: 40
total input: 23760 + output reserve: 2000
```

Walkthrough: the fourth-newest turn (750) would push history to 4,450, over the 4,000 cap, so three turns stay. Remaining budget = 30,000 - 2,060 - 3,700 = 24,240 tokens, room for 53 chunks, but only 40 candidates exist, so all 40 fit (2,060 + 3,700 + 18,000 = 23,760). In practice DocPilot would send far fewer than 40 chunks, because relevance drops off quickly; the budget is a ceiling, not a target.

## 4. Pitfalls
- **Assuming the model remembers earlier calls.** It does not; resend history or a summary.
- **Filling the window because you can.** Cost and noise rise; send the most relevant material.
- **Forgetting output space.** If input nearly fills the window, the response gets cut off. Check `stop_reason` for `max_tokens`.
- **Unbounded chat history.** Cost per turn grows linearly; trim or summarise.
- **Burying the key instruction in the middle.** Put critical instructions in the system prompt or right next to the question.

## 5. Try It
1. Change the history cap from 4,000 to 6,000 tokens. How many turns are kept?
2. Why is a summary of old turns better than simply dropping them?

<details><summary>Answer</summary>

1. Turns are added newest first: 1,300, 1,000, 1,400 (3,700), then 750 (4,450), then 1,100 (5,550); adding 900 would give 6,450, which exceeds 6,000. So 5 turns are kept.
2. A summary keeps important facts (the user's laptop model, what they already tried) at a fraction of the token cost, so later answers stay consistent.
</details>

## 6. Recall
Q: What counts against the context window?
A: All input (system prompt, tools, history, documents, user message) plus the output tokens generated.

Q: Why does a chat app's cost grow each turn?
A: The model is stateless, so the app resends the growing conversation history on every call.

Q: What is "lost in the middle"?
A: The tendency of models to use information at the start and end of a long context better than information buried in the middle.

Q: Name two ways to keep DocPilot within its token budget.
A: Retrieve only the most relevant chunks, and trim or summarise older conversation turns.

@@ 3 | TOPIC | Hallucination and why models make things up | Causes of confident wrong answers and the engineering defences | MUST
# Hallucination and why models make things up

## 1. In Simple Words
**Analogy: an eager intern who never says "I don't know".** Ask the intern about a policy they never read, and instead of admitting it, they produce a plausible answer in the right tone with a made-up section number. They are not lying on purpose; they are pattern-matching what an answer usually looks like.

| Eager intern | LLM |
|---|---|
| Never read the policy | Fact missing from training data and prompt |
| Answers in the right tone | Fluent, confident text |
| Invents a section number | Fabricated citation, API name or number |
| Fix: hand them the policy and say "quote it" | Fix: grounding with retrieved docs and citations |

A hallucination is output that sounds right but is false or unsupported. It happens because the model generates the most plausible continuation, and plausible is not the same as true.

## 2. How It Works
**Root causes:**
1. **Objective mismatch.** Next-token prediction rewards plausibility. There is no built-in "check against reality" step.
2. **Knowledge gaps.** Private, recent or rare facts are missing, but the model still produces an answer-shaped answer.
3. **Training incentives.** Graders and users often reward a confident answer over "I'm not sure", which can teach guessing.
4. **Sampling.** A low-probability wrong token, once chosen, becomes context the model continues consistently from.
5. **Bad or conflicting context.** Retrieved docs that are outdated or irrelevant get faithfully repeated.

**Types you will see in DocPilot:**

| Type | Example |
|---|---|
| Fabricated fact | "VPN certificates expire every 90 days" when the doc says 365 |
| Fabricated source | Citing "IT-Policy-7.3", which does not exist |
| Unfaithful to context | The doc says "contact IT"; the answer says "run `vpnctl reset`" |
| Overgeneralisation | Applying the London office procedure to the Dhaka office |

**Defences (layered, none is complete):**
- **Grounding:** supply relevant docs via RAG and instruct the model to answer only from them.
- **Permission to abstain:** say explicitly "If the docs do not contain the answer, say you don't know."
- **Citations:** require each claim to cite a chunk ID; verify the IDs exist in code.
- **Low temperature** for factual tasks.
- **Structured output plus validation:** check numbers, IDs and enums against your systems.
- **Evals:** measure faithfulness on a test set (Phase 8).
- **UX:** show sources, and make "report wrong answer" one click.

## 3. Worked Example
A cheap post-check DocPilot runs on every answer: every cited chunk ID must be one that was actually sent to the model, and every number in the answer must appear in at least one cited chunk.

```python
import re

sent_chunks = {
    "vpn-01": "VPN certificates are valid for 365 days. Renew them from the IT portal.",
    "vpn-02": "If renewal fails, open a ticket with the IT service desk.",
}
answer = "Certificates last 90 days [vpn-01]. Renew via the portal [vpn-01] or see [it-77]."

cited = set(re.findall(r"\[([a-z0-9-]+)\]", answer))
unknown = cited - sent_chunks.keys()
prose = re.sub(r"\[[^\]]*\]", "", answer)  # drop citation tags before scanning numbers
numbers = set(re.findall(r"\b\d+\b", prose))
cited_text = " ".join(sent_chunks[c] for c in cited & sent_chunks.keys())
unsupported = {n for n in numbers if n not in cited_text}

print("unknown citations:", sorted(unknown))
print("unsupported numbers:", sorted(unsupported))
```

Output:
```text
unknown citations: ['it-77']
unsupported numbers: ['90']
```

Both problems are caught: a citation to a chunk never provided, and a number ("90") that the cited source does not contain (it says 365). DocPilot can then retry with a stricter prompt or show a warning instead of the answer.

## 4. Pitfalls
- **Believing RAG eliminates hallucination.** It reduces it; the model can still ignore or misread context. Keep checks and evals.
- **Not allowing "I don't know".** Without explicit permission, models tend to guess.
- **Trusting citations blindly.** Models can cite real IDs for claims those chunks do not support; check faithfulness in evals.
- **Asking the same model "are you sure?"** It may simply agree or flip. Use a separate grader with clear criteria.
- **Hiding sources from users.** Visible sources let users catch errors and build trust.

## 5. Try It
1. Extend the check so it also flags an answer with no citations at all.
2. Write one system-prompt sentence that reduces fabricated answers for DocPilot.

<details><summary>Answer</summary>

1. Add `if not cited: print("no citations")` (or treat it as a failure) right after extracting `cited`.
2. For example: "Answer only using the provided documents. If they do not contain the answer, reply 'I couldn't find this in Northwind's docs' and suggest contacting the IT service desk."
</details>

## 6. Recall
Q: What is a hallucination?
A: Fluent output that is false or not supported by the model's sources.

Q: Why do LLMs hallucinate?
A: They generate plausible continuations rather than checking facts, and they lack knowledge of private or recent information.

Q: Does RAG eliminate hallucinations?
A: No, it reduces them; the model can still misread or ignore the context, so you still need checks and evals.

Q: Name three practical defences against hallucination.
A: Ground answers in retrieved docs, explicitly allow "I don't know", and require citations that code verifies.
