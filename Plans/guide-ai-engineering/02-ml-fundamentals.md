@@ 1 | MODULE | Phase 2 — ML Fundamentals a Developer Needs | Loss and gradient descent, overfitting, classification metrics, vector maths and when classic ML wins | SHOULD
# Phase 2: ML Fundamentals a Developer Needs

You do not need a maths degree to build with LLMs, but a handful of machine-learning ideas come up constantly: in eval reports, in vendor docs, in fine-tuning discussions and in design reviews. This phase gives you exactly those ideas, explained with code you can run in plain Python.

The first section covers **how models learn**: a loss function measures error, gradient descent reduces it, and overfitting is what happens when a model memorises instead of generalising. The second section covers **how we measure models**: precision, recall and F1 for classification (you will use them to score DocPilot's retrieval and routing), the vector maths behind similarity search, and a practical guide to when a small classic model beats an LLM call.

Treat this phase as the vocabulary you need to read Phases 5 to 9 without guessing.

@@ 2 | MODULE | Learning from data | Loss functions, gradient descent, overfitting and data splits | SHOULD
# Learning from data

Every model you will use, from a spam filter to Claude, was produced by the same recipe: define a **loss** that measures how wrong the model is, then adjust parameters a little at a time in the direction that lowers the loss (**gradient descent**). The scale differs by many orders of magnitude, the idea does not.

The second topic covers the main way this recipe fails: **overfitting**, where a model scores brilliantly on the data it trained on and poorly on anything new. The defence, keeping separate training, validation and test sets, is also the core discipline behind LLM evaluation in Phase 8. If you tune DocPilot's prompt against the same 20 questions you report results on, you are overfitting too.

@@ 3 | TOPIC | Loss functions and gradient descent | How a model measures its error and adjusts parameters to reduce it | SHOULD
# Loss functions and gradient descent

## 1. In Simple Words
**Analogy: walking down a foggy hill.** You stand somewhere on a hillside in thick fog and want to reach the valley. You cannot see the valley, but you can feel which way the ground slopes under your feet. Take a step downhill, feel again, repeat.

| Foggy hill | Training |
|---|---|
| Your position | The model's current parameters (weights) |
| Height above the valley | The loss: how wrong the model is |
| Slope under your feet | The gradient: direction of steepest increase in loss |
| Step size | Learning rate |
| Reaching the valley floor | Converging to low loss |

Training means repeatedly nudging parameters in the direction that reduces the loss. A loss function turns "how wrong" into a single number so this nudging can be automated.

## 2. How It Works
**Common loss functions:**

| Task | Loss | Idea |
|---|---|---|
| Predict a number (regression) | Mean squared error (MSE) | Average of (prediction - truth) squared |
| Pick a class (classification) | Cross-entropy | `-log(probability given to the true class)` |
| Next-token prediction (LLMs) | Cross-entropy over the vocabulary | Same as classification, with ~100k classes |
| Embedding training | Contrastive loss | Pull matching pairs together, push others apart |

**Gradient descent update:** `w_new = w_old - learning_rate * dLoss/dw`

- The gradient `dLoss/dw` says how much the loss changes if `w` increases slightly.
- Subtracting it moves downhill.
- **Learning rate too high**: you overshoot and bounce or diverge. **Too low**: training crawls.

**Variants:**
- **Stochastic / mini-batch gradient descent**: estimate the gradient from a small batch of examples rather than the whole dataset. Noisy but much faster. This is how all large models train.
- **Adam / AdamW**: adapt the step size per parameter using running averages of gradients. The default optimiser for transformers.
- **Backpropagation**: the algorithm that computes gradients for every weight in a deep network efficiently, by applying the chain rule backwards through the layers.

**Epoch** = one full pass over the training data. **Batch size** = examples per update. **Step** = one update.

**Why you care as an AI engineer:** fine-tuning APIs expose learning rate, epochs and batch size (Phase 9); training-loss curves are how you spot a broken fine-tune; and "loss" appears throughout model docs.

## 3. Worked Example
DocPilot wants to estimate answer latency from the number of output tokens. Fit `latency = w * tokens + b` with gradient descent on four measurements.

```python
data = [(100, 1.6), (200, 2.7), (300, 3.6), (400, 4.7)]  # (output tokens, seconds)

w, b = 0.0, 0.0
lr = 0.000001

def mse(w, b):
    return sum((w * x + b - y) ** 2 for x, y in data) / len(data)

for step in range(20001):
    grad_w = sum(2 * (w * x + b - y) * x for x, y in data) / len(data)
    grad_b = sum(2 * (w * x + b - y) for x, y in data) / len(data)
    w -= lr * grad_w
    b -= lr * grad_b * 1000  # larger step for the bias, which has a small gradient
    if step in (0, 100, 1000, 20000):
        print(f"step {step:5d}  w={w:.5f}  b={b:.3f}  loss={mse(w, b):.4f}")
```

Output:
```text
step     0  w=0.00183  b=0.006  loss=8.0934
step   100  w=0.01201  b=0.059  loss=0.0508
step  1000  w=0.01154  b=0.198  loss=0.0290
step 20000  w=0.01020  b=0.599  loss=0.0020
```

The model learns roughly "0.6 seconds of overhead plus about 10 ms per output token". Loss falls fast at first, then slowly, which is the typical shape of a training curve. The exact least-squares answer is w = 0.0102 and b = 0.60, so after 20,000 steps the fit has essentially converged.

## 4. Pitfalls
- **Learning rate set by guesswork.** Too high and loss explodes or oscillates; start from the provider's default and adjust only with evidence.
- **Reading a falling training loss as success.** Training loss always falls; watch validation loss (next topic).
- **Unscaled features.** Inputs with very different scales (tokens in hundreds, flags in 0/1) make one learning rate fit badly. Normalise inputs.
- **Confusing epochs with steps.** Ten epochs on 1,000 examples with batch size 10 is 1,000 steps.

## 5. Try It
1. Change `lr` to `0.00005`. What happens to the loss?
2. A fine-tuning job's loss drops from 2.1 to 0.02 in one epoch. Is that good news?

<details><summary>Answer</summary>

1. The weight update overshoots: the loss is already about 484 after the first step, then explodes to astronomically large numbers and finally `nan`. That is divergence from too large a learning rate. (At `0.00001` it still converges, just faster.)
2. Probably not. A near-zero training loss that fast usually means memorisation (overfitting) or a data problem such as duplicates. Check validation loss and real evals.
</details>

## 6. Recall
Q: What is a loss function?
A: A function that turns a model's error on examples into a single number to minimise.

Q: What is the gradient descent update rule?
A: New weight equals old weight minus learning rate times the gradient of the loss with respect to that weight.

Q: What happens if the learning rate is too high?
A: Updates overshoot, so the loss oscillates or diverges.

Q: What loss do LLMs use for next-token prediction?
A: Cross-entropy: the negative log probability of the true next token.

@@ 3 | TOPIC | Overfitting and train, validation and test splits | Why models memorise and how separate data splits catch it | MUST
# Overfitting and train, validation and test splits

## 1. In Simple Words
**Analogy: a student who memorises past papers.** A student who memorises the answers to last year's exam scores 100% on those papers and fails this year's exam with new questions. A good teacher keeps some practice papers hidden for a mock exam, and the real exam is sealed until the end.

| Exam prep | ML |
|---|---|
| Past papers studied | Training set |
| Mock exam used to decide what to revise | Validation set (for tuning choices) |
| Sealed final exam | Test set (reported once) |
| Memorising answers | Overfitting |
| Understanding the subject | Generalisation |

Overfitting means a model fits its training data so closely, including noise, that it performs worse on new data. Separate data splits are how you detect it.

## 2. How It Works
**The three splits:**

| Split | Used for | Typical share |
|---|---|---|
| Train | Fitting parameters | 70 to 80% |
| Validation | Choosing hyperparameters, prompts, models; early stopping | 10 to 15% |
| Test | One final, honest estimate | 10 to 15% |

**Signs of overfitting:** training loss keeps falling while validation loss flattens and then rises. The gap between train and validation scores widens.

**Causes:** too little data, too many parameters or epochs, duplicates or leakage between splits, and repeatedly tuning against the same evaluation set.

**Underfitting** is the opposite: the model is too simple or undertrained, and both training and validation scores are poor.

**Defences:**
- More and more varied data.
- Early stopping when validation loss stops improving.
- Fewer epochs or a lower learning rate when fine-tuning.
- Regularisation (weight decay, dropout).
- Strict deduplication across splits.

**Data leakage** is when information from the test set sneaks into training or tuning. Examples: the same support ticket appearing in train and test with tiny wording changes; splitting by row when the same customer appears in both; or normalising using statistics computed over all data.

**The LLM-app version of overfitting.** You may never train a model, but you will tune prompts. If you keep editing DocPilot's prompt until it passes your 30 favourite questions, the prompt is overfit to those questions. Keep a **dev set** you iterate on and a **held-out set** you only run before release (Phase 8).

## 3. Worked Example
Detect overfitting from a fine-tuning run's loss log, and pick the early-stopping epoch.

```python
train_loss = [1.90, 1.20, 0.80, 0.52, 0.31, 0.18, 0.09]
val_loss   = [1.95, 1.30, 0.98, 0.91, 0.93, 1.02, 1.15]

best_epoch = min(range(len(val_loss)), key=lambda i: val_loss[i])
print("best epoch:", best_epoch + 1, "val loss:", val_loss[best_epoch])
for epoch, (t, v) in enumerate(zip(train_loss, val_loss), start=1):
    flag = "  <- overfitting" if epoch > best_epoch + 1 else ""
    print(f"epoch {epoch}: train={t:.2f} val={v:.2f} gap={v - t:.2f}{flag}")
```

Output:
```text
best epoch: 4 val loss: 0.91
epoch 1: train=1.90 val=1.95 gap=0.05
epoch 2: train=1.20 val=1.30 gap=0.10
epoch 3: train=0.80 val=0.98 gap=0.18
epoch 4: train=0.52 val=0.91 gap=0.39
epoch 5: train=0.31 val=0.93 gap=0.62  <- overfitting
epoch 6: train=0.18 val=1.02 gap=0.84  <- overfitting
epoch 7: train=0.09 val=1.15 gap=1.06  <- overfitting
```

Keep the epoch-4 checkpoint. After that, training loss keeps improving but the model is memorising.

A leakage-safe split for DocPilot's question set groups by source document, so near-duplicate questions about one doc never straddle splits:

```python
import random

questions = [
    ("How do I rotate my VPN cert?", "vpn-guide"),
    ("VPN certificate renewal steps?", "vpn-guide"),
    ("How do I file travel expenses?", "expenses"),
    ("Where is the expense form?", "expenses"),
    ("Reset my laptop password", "password"),
    ("Forgot Windows password", "password"),
]
docs = sorted({doc for _, doc in questions})
random.Random(7).shuffle(docs)
test_docs = set(docs[:1])
train = [q for q, d in questions if d not in test_docs]
test = [q for q, d in questions if d in test_docs]
print(len(train), "train /", len(test), "test; test docs:", test_docs)
```

Output:
```text
4 train / 2 test; test docs: {'vpn-guide'}
```

Both VPN questions land in the same split, so the test set never contains a paraphrase of a training question.

## 4. Pitfalls
- **Reporting the validation score as the final result.** You tuned on it, so it is optimistic. Report the test score.
- **Random row splits with near-duplicates.** Group by document, customer or time before splitting.
- **Peeking at the test set repeatedly.** Every peek turns it into a validation set.
- **Too small a test set.** With 20 questions, one answer moves the score 5 points; use enough examples for the decision you need.

## 5. Try It
1. In the loss log, what would early stopping with "patience 2" (stop after 2 epochs without improvement) do?
2. DocPilot's eval questions were written by reading the docs. Real users phrase things differently. What risk is this?

<details><summary>Answer</summary>

1. Validation loss is best at epoch 4; epochs 5 and 6 do not improve it, so training stops after epoch 6 and restores the epoch-4 checkpoint.
2. Distribution shift: the eval set does not represent production queries, so scores look better than reality. Add real (anonymised) user questions to the eval set.
</details>

## 6. Recall
Q: What is overfitting?
A: When a model fits its training data, including noise, so closely that it performs worse on new data.

Q: What are the train, validation and test sets for?
A: Train fits parameters, validation guides tuning choices, and test gives one final unbiased estimate.

Q: What is the classic loss-curve sign of overfitting?
A: Training loss keeps falling while validation loss stops improving and starts rising.

Q: How can prompt engineering overfit?
A: By tuning a prompt until it passes a small fixed question set, so it no longer generalises to new questions.

@@ 2 | MODULE | Measuring models | Classification metrics, vector maths, and choosing between classic ML and LLMs | MUST
# Measuring models

Building with LLMs is mostly a measurement problem. Is the new prompt better? Does reranking help retrieval? Is the router sending billing questions to the right team? This section gives you the core tools.

**Precision, recall and F1** score any yes/no or category decision, and they reappear in Phase 8 as retrieval metrics. **Vector maths** (dot product, norms, cosine similarity) is the arithmetic behind every embedding search in Phases 5 and 6. Finally, **classic ML versus LLMs** helps you avoid using a large model where a small, cheap, fast classifier does the job better.

@@ 3 | TOPIC | Precision, recall, F1 and the confusion matrix | Scoring classifiers and retrievers, and choosing which error matters more | MUST
# Precision, recall, F1 and the confusion matrix

## 1. In Simple Words
**Analogy: a fishing net.** You cast a net to catch salmon in a river that also has other fish. Precision asks "of everything in my net, how much is salmon?" Recall asks "of all the salmon in the river, how many did I catch?" A tiny net catches only salmon (high precision) but misses most (low recall). A huge net catches every salmon and a lot of junk.

| Fishing | Metrics |
|---|---|
| Salmon in the net | True positives (TP) |
| Other fish in the net | False positives (FP) |
| Salmon left in the river | False negatives (FN) |
| Other fish left in the river | True negatives (TN) |

Precision is how trustworthy your positive predictions are. Recall is how complete they are. F1 combines both into one number.

## 2. How It Works
**Confusion matrix (binary):**

| | Predicted yes | Predicted no |
|---|---|---|
| **Actually yes** | TP | FN |
| **Actually no** | FP | TN |

**Formulas:**
- Precision = TP / (TP + FP)
- Recall = TP / (TP + FN)
- F1 = 2 × Precision × Recall / (Precision + Recall) (the harmonic mean, which punishes imbalance)
- Accuracy = (TP + TN) / total

**Why accuracy misleads:** if 2% of DocPilot questions are security incidents, a classifier that always says "not an incident" is 98% accurate and useless. Use precision and recall for rare classes.

**Which error matters more?**

| Situation | Prioritise | Because |
|---|---|---|
| Flagging security incidents for escalation | Recall | Missing one is costly; a false alarm is cheap |
| Auto-closing tickets as "resolved" | Precision | Wrongly closing a real problem angers users |
| Retrieving chunks for RAG | Recall at top-k first | The answer must be in the context to be used |
| Showing citations to users | Precision | Irrelevant citations erode trust |

**Multi-class:** compute per-class precision and recall, then average. **Macro** averaging treats each class equally; **micro** averaging pools all decisions (dominated by big classes).

**Thresholds:** most classifiers output a score. Raising the threshold usually increases precision and lowers recall. Pick the threshold based on the cost of each error type.

**Retrieval versions** (Phase 8): precision@k = relevant results in the top k / k; recall@k = relevant results in the top k / all relevant results.

## 3. Worked Example
DocPilot routes questions to "IT", "HR" or "Finance". Score the router on 10 labelled questions.

```python
from collections import Counter

truth = ["IT", "IT", "HR", "Finance", "IT", "HR", "Finance", "IT", "HR", "IT"]
pred  = ["IT", "HR", "HR", "Finance", "IT", "IT", "IT", "IT", "HR", "IT"]

labels = ["IT", "HR", "Finance"]
pairs = Counter(zip(truth, pred))
f1s = []
for label in labels:
    tp = pairs[(label, label)]
    fp = sum(pairs[(t, label)] for t in labels if t != label)
    fn = sum(pairs[(label, p)] for p in labels if p != label)
    precision = tp / (tp + fp) if tp + fp else 0.0
    recall = tp / (tp + fn) if tp + fn else 0.0
    f1 = 2 * precision * recall / (precision + recall) if precision + recall else 0.0
    f1s.append(f1)
    print(f"{label:8s} P={precision:.2f} R={recall:.2f} F1={f1:.2f}")

accuracy = sum(t == p for t, p in zip(truth, pred)) / len(truth)
print(f"accuracy={accuracy:.2f} macro-F1={sum(f1s) / len(f1s):.2f}")
```

Output:
```text
IT       P=0.67 R=0.80 F1=0.73
HR       P=0.67 R=0.67 F1=0.67
Finance  P=1.00 R=0.50 F1=0.67
accuracy=0.70 macro-F1=0.69
```

Finance has perfect precision but misses half of finance questions: one went to IT. If finance questions are urgent (payroll), recall is the number to improve.

## 4. Pitfalls
- **Reporting accuracy on imbalanced data.** Use per-class precision and recall.
- **Optimising one metric alone.** 100% recall is easy (say yes to everything). Report both, or F1, plus the business cost.
- **Ignoring macro versus micro.** Micro hides poor performance on small classes; macro exposes it.
- **Tiny eval sets.** With two Finance examples, "50% recall" is one question. Collect more before deciding.

## 5. Try It
1. A security-incident detector flagged 40 messages; 30 were real incidents. There were 50 real incidents in total. Compute precision, recall and F1.
2. Which matters more for DocPilot's "this answer may be wrong, please verify" warning: precision or recall?

<details><summary>Answer</summary>

1. Precision = 30/40 = 0.75. Recall = 30/50 = 0.60. F1 = 2 × 0.75 × 0.60 / 1.35 = about 0.67.
2. It is a trade-off. Too many false warnings (low precision) and users ignore them; missed warnings (low recall) let wrong answers through. Most teams start by favouring recall on high-risk topics (security, payroll) and precision elsewhere.
</details>

## 6. Recall
Q: What is precision?
A: TP / (TP + FP): the share of positive predictions that are correct.

Q: What is recall?
A: TP / (TP + FN): the share of actual positives that were found.

Q: Why is accuracy misleading for rare classes?
A: Always predicting the majority class gives high accuracy while catching none of the rare cases.

Q: What is the difference between macro and micro averaging?
A: Macro averages per-class scores equally; micro pools all decisions, so large classes dominate.

@@ 3 | TOPIC | Vectors, dot product and cosine similarity | The vector maths behind embedding search, with normalisation and distance metrics | SHOULD
# Vectors, dot product and cosine similarity

## 1. In Simple Words
**Analogy: arrows on a compass.** Picture each document as an arrow from the centre of a compass. Two arrows pointing the same way are about the same thing, even if one is longer (a longer document, a stronger signal). Cosine similarity measures only the angle between arrows, ignoring length.

| Compass arrows | Vector maths |
|---|---|
| An arrow | A vector (an embedding) |
| Arrow length | Norm (magnitude) |
| Angle between arrows | What cosine similarity measures |
| Shrinking every arrow to the same length | Normalisation |
| Distance between arrow tips | Euclidean distance |

Embedding search boils down to "find the vectors pointing most nearly the same way as the query vector". Three numbers do the work: dot product, norm and cosine.

## 2. How It Works
For vectors `a` and `b` with `n` dimensions:

| Measure | Formula | Range | Meaning |
|---|---|---|---|
| Dot product | `sum(a_i * b_i)` | any | Large when aligned and long |
| Norm (L2) | `sqrt(sum(a_i^2))` | ≥ 0 | Length of the vector |
| Cosine similarity | `a·b / (‖a‖ ‖b‖)` | -1 to 1 | Angle only |
| Euclidean distance | `sqrt(sum((a_i - b_i)^2))` | ≥ 0 | Straight-line gap |
| Cosine distance | `1 - cosine` | 0 to 2 | Used by some databases (pgvector's `<=>`) |

**Key identity:** if both vectors are normalised (norm = 1), then
- cosine similarity = dot product, and
- squared Euclidean distance = 2 - 2 × cosine.

So for normalised vectors, ranking by cosine, dot product or Euclidean distance gives the **same order**. That is why many systems normalise once at write time and use the cheap dot product at query time.

**Which metric to use?** Follow the embedding model's documentation. Most text embedding models are trained for cosine similarity, and many already return normalised vectors (verify current version for your model).

**Dimensions and cost:** a 1,024-dimension float32 vector takes 4 KB. A million chunks is about 4 GB of raw vectors before index overhead. Some models support shorter vectors (truncation or quantisation) to trade a little quality for storage.

**Curse of dimensionality (intuition):** in very high dimensions, random vectors tend to be nearly orthogonal, so cosine scores between unrelated texts cluster in a band rather than at zero. Absolute thresholds ("0.8 means relevant") must be calibrated per model.

## 3. Worked Example
Show that normalising makes dot product and cosine rankings agree, while raw dot product can mislead.

```python
import math

def norm(v):
    return math.sqrt(sum(x * x for x in v))

def normalise(v):
    n = norm(v)
    return [x / n for x in v]

def dot(a, b):
    return sum(x * y for x, y in zip(a, b))

query = [1.0, 1.0, 0.0]
docs = {
    "short VPN note": [0.9, 1.1, 0.0],
    "long VPN guide": [2.0, 1.5, 0.4],
    "expense policy": [3.0, 0.0, 3.0],
}

for name, v in docs.items():
    cos = dot(query, v) / (norm(query) * norm(v))
    print(f"{name:15s} dot={dot(query, v):.2f} cosine={cos:.3f} "
          f"dot_normalised={dot(normalise(query), normalise(v)):.3f}")
```

Output:
```text
short VPN note  dot=2.00 cosine=0.995 dot_normalised=0.995
long VPN guide  dot=3.50 cosine=0.978 dot_normalised=0.978
expense policy  dot=3.00 cosine=0.500 dot_normalised=0.500
```

By raw dot product, "expense policy" (3.00) beats "short VPN note" (2.00) just because its vector is long. Cosine, or dot product on normalised vectors, ranks the VPN docs first, which is what the user wants.

## 4. Pitfalls
- **Using raw dot product on unnormalised vectors.** Long vectors win regardless of direction. Normalise or use cosine.
- **Mixing metrics between index and query.** An index built for L2 distance queried as if it were cosine returns odd results. Configure both consistently.
- **Fixed similarity thresholds across models.** Calibrate on labelled examples for each model.
- **Ignoring storage maths.** Dimensions × 4 bytes × chunk count adds up; plan capacity.

## 5. Try It
1. Compute the cosine similarity of `[1, 0]` and `[0, 1]`, and of `[1, 2]` and `[2, 4]`.
2. Two normalised vectors have cosine 0.8. What is their Euclidean distance?

<details><summary>Answer</summary>

1. 0 (perpendicular, unrelated) and 1 (same direction; the second is just twice as long).
2. Squared distance = 2 - 2 × 0.8 = 0.4, so distance = sqrt(0.4), about 0.632.
</details>

## 6. Recall
Q: What does cosine similarity measure?
A: The angle between two vectors, ignoring their lengths; 1 means same direction, 0 unrelated, -1 opposite.

Q: When are dot product and cosine similarity equal?
A: When both vectors are normalised to length 1.

Q: Why can raw dot product mislead in search?
A: Long vectors score high even when they point in a different direction from the query.

Q: How much raw storage do one million 1,024-dimension float32 vectors take?
A: About 4 GB (1,024 × 4 bytes × 1,000,000), before index overhead.

@@ 3 | TOPIC | Classic ML versus LLMs | When a small classifier, rules or search beat an LLM call, and when they don't | NICE
# Classic ML versus LLMs

## 1. In Simple Words
**Analogy: hiring a consultant versus using a calculator.** A top consultant can handle almost any question, but is expensive, slow to book and occasionally creative with facts. A calculator does one job instantly, for free, the same way every time. You would not call the consultant to add up a receipt.

| Tools | AI options |
|---|---|
| Consultant | A frontier LLM |
| Junior analyst | A small or fast LLM |
| Calculator | Rules, regex, a small trained classifier |
| Library index | Keyword or vector search |

LLMs are general-purpose and great for open-ended language tasks. For narrow, high-volume, well-defined tasks with labelled data, a classic model or plain code is often cheaper, faster and more predictable.

## 2. How It Works
**Compare the options:**

| Factor | Rules / regex | Classic ML (logistic regression, gradient boosting, small fine-tuned encoder) | LLM API |
|---|---|---|---|
| Setup | Minutes | Needs labelled data (hundreds to thousands of examples) | A prompt |
| Latency | Microseconds | Milliseconds | Hundreds of ms to seconds |
| Cost per call | ~0 | ~0 once trained | Per-token |
| Handles new phrasing | Poorly | Moderately | Very well |
| Explainability | Full | Medium | Low |
| Determinism | Full | Full | Approximate |
| Open-ended generation | No | No | Yes |

**Decision rules of thumb:**
1. **Exact patterns** (email addresses, ticket IDs, dates): use code.
2. **Narrow classification with lots of labels and high volume** (spam, language detection, sentiment at millions per day): classic ML or a small encoder model.
3. **Few or no labels, fuzzy categories, changing requirements**: start with an LLM. You can later distil its labels into a small model.
4. **Generation, summarisation, reasoning over documents, conversation**: LLM.
5. **Tabular prediction** (churn, fraud from numeric features): gradient-boosted trees remain hard to beat.

**A common hybrid pattern ("LLM as labeller"):**
1. Use an LLM to label a few thousand examples.
2. Have humans spot-check a sample.
3. Train a small classifier on the labels.
4. Route low-confidence cases back to the LLM.

**Cascades:** try the cheap method first; escalate when confidence is low. DocPilot can answer "What's the Wi-Fi password policy?" from an FAQ cache by exact or near-exact match, and only call the LLM for everything else.

## 3. Worked Example
DocPilot must detect messages that contain an internal ticket ID (format `NW-` followed by 5 digits) to auto-link them. A rule is perfect here. It must also decide whether a message is a complaint, which is fuzzy: a good fit for an LLM, or a classifier once labels exist.

```python
import re

TICKET = re.compile(r"\bNW-\d{5}\b")
messages = [
    "Still waiting on NW-10342, any update?",
    "Where do I find the VPN guide?",
    "Ticket nw-55555 was closed but not fixed",
]
for m in messages:
    ids = TICKET.findall(m)
    ids_ci = re.findall(r"\bNW-\d{5}\b", m, flags=re.IGNORECASE)
    print(f"{ids!s:12} {ids_ci!s:12} {m}")
```

Output:
```text
['NW-10342'] ['NW-10342'] Still waiting on NW-10342, any update?
[]           []           Where do I find the VPN guide?
[]           ['nw-55555'] Ticket nw-55555 was closed but not fixed
```

The rule costs nothing, runs in microseconds, and its one failure (lower case) was found and fixed by inspection. A cost comparison for the complaint detector at 50,000 messages a day, using illustrative prices (not real ones): an LLM call with 300 input and 5 output tokens at $1 per million input tokens and $5 per million output tokens costs about $0.0003 per message, roughly $16 a day. A small classifier on an existing server costs close to nothing per call. If quality is similar, the classifier wins at this volume; if requirements change weekly, the LLM's flexibility may be worth $16 a day.

## 4. Pitfalls
- **Using an LLM for regex-shaped problems.** It is slower, costs money and can still miss cases.
- **Training a classifier without enough labels.** A few dozen examples rarely beat a well-prompted LLM; start with the LLM and collect labels.
- **Ignoring volume.** Per-call costs that look tiny become large at millions of calls.
- **Forgetting maintenance.** Classic models need retraining when data drifts; LLM prompts need evals. Both need ownership.

## 5. Try It
1. For each DocPilot task, pick rules, classic ML or an LLM: (a) detect the user's language, (b) extract a laptop serial number of the form `NWL-` + 8 alphanumerics, (c) write a friendly answer from three doc chunks.
2. Sketch a two-stage cascade for complaint detection.

<details><summary>Answer</summary>

1. (a) A small language-ID library (classic ML), (b) a regex, (c) an LLM.
2. Stage 1: a small classifier scores each message. Above 0.9 or below 0.1, accept its label. In between, call an LLM with a short classification prompt. Log LLM labels to retrain the classifier.
</details>

## 6. Recall
Q: When is a regex better than an LLM?
A: When the pattern is exact and well defined, such as ticket IDs or email addresses.

Q: When does classic ML beat an LLM?
A: For narrow, high-volume tasks with plenty of labelled data, where speed, cost and determinism matter.

Q: What is the "LLM as labeller" pattern?
A: Use an LLM to label data, spot-check it, then train a small cheap model on those labels.

Q: What is a model cascade?
A: Try a cheap method first and escalate to a more expensive model only when confidence is low.
