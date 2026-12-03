@@ 1 | MODULE | Phase 9 — Fine-tuning vs Prompting vs RAG | Choosing a customisation strategy, how fine-tuning and LoRA work, training data, and open-weight models | SHOULD
# Phase 9: Fine-tuning vs Prompting vs RAG

Sooner or later someone asks: "Shouldn't we just fine-tune a model on our docs?" This phase gives you a clear answer, with reasons. There are three main ways to customise model behaviour. **Prompting** changes what you tell the model on each call. **RAG** changes what knowledge it sees on each call. **Fine-tuning** changes the model's weights. They solve different problems, and they combine.

The first topic is a decision framework. The next two explain how fine-tuning works (supervised fine-tuning, parameter-efficient methods such as LoRA, and preference tuning) and how to prepare training data, which is where most fine-tuning projects succeed or fail. The last topic covers **open-weight models and self-hosting**: when running your own model makes sense, what it costs to operate, and how quantisation and serving engines fit in.

For DocPilot the answer will be "RAG plus good prompts", with a narrow fine-tune considered only for one high-volume step. Seeing why is the point of the phase.

@@ 2 | MODULE | Customising models | Decision framework, fine-tuning mechanics, training data and self-hosting | SHOULD
# Customising models

The four topics move from strategy to mechanics to operations. Start with the **decision framework**, because most teams that fine-tune too early would have been better served by better prompts or retrieval. Then learn what **fine-tuning** actually changes inside a model, and why parameter-efficient methods made it affordable. **Data preparation** explains how to build a training set that teaches the behaviour you want without teaching mistakes. Finally, **open-weight models** covers the build-versus-buy decision for running models on your own infrastructure.

@@ 3 | TOPIC | The decision framework: prompt, RAG or fine-tune | Matching knowledge, behaviour, cost and latency needs to the right technique | MUST
# The decision framework: prompt, RAG or fine-tune

## 1. In Simple Words
**Analogy: getting a new hire productive.** You can give them clear written instructions for each task (prompting). You can give them access to the company wiki to look things up (RAG). Or you can send them on a months-long training course that changes how they work by habit (fine-tuning). Instructions are instant, the wiki keeps them current, and training builds habits but is slow and expensive to redo when things change.

| New hire | Technique |
|---|---|
| Instructions for each task | Prompting (system prompt, examples) |
| Looking things up in the wiki | RAG |
| Months of training that build habits | Fine-tuning |
| Wiki updated daily | Re-indexing docs, no retraining |
| Retraining after a policy change | Re-running fine-tuning |

Use prompting for instructions and format, RAG for knowledge, and fine-tuning for consistent behaviour or style at scale that prompting can't achieve cheaply. Fine-tuning is a poor way to add facts.

## 2. How It Works
**What each technique changes:**

| | Prompting | RAG | Fine-tuning |
|---|---|---|---|
| Changes | Instructions per call | Knowledge per call | Model weights |
| Good for | Format, tone, rules, few-shot behaviour | Private, changing, citable facts | Narrow, consistent behaviour; style; shorter prompts; small-model quality on one task |
| Update speed | Minutes | Minutes to hours (re-index) | Days (data, training, eval) |
| Upfront cost | Low | Medium (pipeline) | High (data labelling, training, eval) |
| Per-call cost | Long prompts cost tokens | Context tokens | Can be lower: shorter prompts, smaller model |
| Citations and access control | n/a | Natural | Not possible from weights |
| Hallucination of facts | Unchanged | Reduced | Can increase if used to "teach facts" |

**Decision steps:**
1. **Prompt first.** Write a strong prompt with examples and measure with evals.
2. **Missing knowledge?** Add RAG. Don't fine-tune to inject facts: models memorise facts unreliably from fine-tuning, you can't cite them, and they go stale.
3. **Still failing on behaviour** (format consistency, domain style, classification boundaries) across many examples, **and** you have hundreds to thousands of quality examples? Consider fine-tuning.
4. **High volume and cost/latency pressure?** Fine-tune a smaller model to match a large model on one narrow task (distillation).
5. **Combine:** a fine-tuned model can still use RAG and prompts.

**Availability:** fine-tuning options for the largest proprietary models are limited and vary by provider and cloud platform; open-weight models can always be fine-tuned (verify current version for your provider).

## 3. Worked Example
Score DocPilot's needs against the three options with a small rule-based helper that mirrors the steps above.

```python
def recommend(need: dict) -> list[str]:
    plan = ["prompting (always the baseline)"]
    if need["private_or_changing_knowledge"] or need["needs_citations"] or need["per_user_access"]:
        plan.append("RAG")
    if (need["behaviour_gap_after_prompting"] and need["labelled_examples"] >= 500
            and need["task_is_narrow_and_stable"]):
        plan.append("fine-tune a model for the narrow step")
    elif need["behaviour_gap_after_prompting"]:
        plan.append("improve prompts/examples and collect labelled data before fine-tuning")
    if need["calls_per_day"] > 100_000 and need["task_is_narrow_and_stable"]:
        plan.append("consider distilling into a smaller model")
    return plan

docpilot_answers = dict(private_or_changing_knowledge=True, needs_citations=True, per_user_access=True,
                        behaviour_gap_after_prompting=False, labelled_examples=120,
                        task_is_narrow_and_stable=False, calls_per_day=3_000)
docpilot_router = dict(private_or_changing_knowledge=False, needs_citations=False, per_user_access=False,
                       behaviour_gap_after_prompting=True, labelled_examples=4_000,
                       task_is_narrow_and_stable=True, calls_per_day=150_000)

print("answers:", recommend(docpilot_answers))
print("router: ", recommend(docpilot_router))
```

Output:
```text
answers: ['prompting (always the baseline)', 'RAG']
router:  ['prompting (always the baseline)', 'fine-tune a model for the narrow step', 'consider distilling into a smaller model']
```

DocPilot's main Q&A needs fresh, citable, permission-aware knowledge: RAG. If the question router later handles 150,000 calls a day (say, after DocPilot is added to every Slack channel) and has 4,000 labelled examples, a small fine-tuned classifier becomes worth evaluating.

## 4. Pitfalls
- **Fine-tuning to add knowledge.** Facts go stale, can't be cited and are recalled unreliably; use RAG.
- **Fine-tuning before a strong prompt baseline.** You can't tell if the fine-tune helped without one.
- **Underestimating total cost.** Data labelling, evaluation and re-training on every change usually exceed the training bill.
- **Ignoring lock-in.** A fine-tune is tied to one base model; moving to a newer model means redoing it.
- **Treating options as exclusive.** Most production systems combine prompting, RAG and sometimes a fine-tuned component.

## 5. Try It
1. Northwind wants DocPilot to always answer in its house writing style. Which technique first?
2. Change `labelled_examples` for the router to 200. What does `recommend` return?

<details><summary>Answer</summary>

1. Prompting with a style guide and a few examples. Consider fine-tuning only if evals show the style is inconsistent and you have many approved examples.
2. `['prompting (always the baseline)', 'improve prompts/examples and collect labelled data before fine-tuning', 'consider distilling into a smaller model']`. Distillation still appears because volume is high, but it would need the labelled data first.
</details>

## 6. Recall
Q: Which technique should add private, changing knowledge to an LLM app?
A: RAG, because it keeps facts current, citable and filterable by permission.

Q: What is fine-tuning good for?
A: Consistent narrow behaviour, style or format, shorter prompts, and making a small model match a large one on a specific task.

Q: Why is fine-tuning a poor way to teach facts?
A: Facts are recalled unreliably, can't be cited, and go stale until you retrain.

Q: What should always come before fine-tuning?
A: A strong prompt baseline measured with evals.

@@ 3 | TOPIC | How fine-tuning works: SFT, LoRA and preference tuning | What changes in the weights, parameter-efficient methods and training settings | SHOULD
# How fine-tuning works: SFT, LoRA and preference tuning

## 1. In Simple Words
**Analogy: tailoring a ready-made suit.** You don't weave new cloth (pretraining). Full alteration re-cuts the whole suit (full fine-tuning): powerful but costly. A tailor can instead add small adjustable panels at key seams (LoRA adapters): the suit fits you, the original stays intact, and you can swap panels for different occasions.

| Tailoring | Fine-tuning |
|---|---|
| Weaving cloth | Pretraining from scratch |
| Re-cutting the whole suit | Full fine-tuning of all weights |
| Small panels at the seams | LoRA low-rank adapters |
| Swapping panels per occasion | Loading different adapters per task |
| Fitting session with feedback | Preference tuning (DPO) |

Fine-tuning continues training a pretrained model on your examples so it shifts towards your desired outputs. Parameter-efficient methods like LoRA train a tiny add-on instead of all the weights.

## 2. How It Works
**Supervised fine-tuning (SFT):** training examples are conversations (system, user, ideal assistant reply). The loss is cross-entropy on the assistant tokens only: the model learns to produce your ideal replies given those inputs. Same mechanics as pretraining (see *Loss functions and gradient descent*), with a much smaller, curated dataset.

**Full fine-tuning vs parameter-efficient (PEFT):**

| | Full fine-tuning | LoRA / QLoRA |
|---|---|---|
| Trains | All weights | Small low-rank matrices added to attention (and sometimes MLP) layers |
| Trainable parameters | 100% | Often well under 1% |
| GPU memory | Very high | Much lower (QLoRA also quantises the frozen base to 4-bit) |
| Output | A whole new model copy | A small adapter file (megabytes) |
| Multiple tasks | One model copy per task | One base plus many swappable adapters |

**LoRA idea:** instead of updating a big weight matrix W (d × d), learn two small matrices A (d × r) and B (r × d) with a small rank r (for example 8 or 16), and use W + B·A. With d = 4,096 and r = 16, that is 131,072 trainable numbers instead of about 16.8 million per matrix.

**Preference tuning:** given pairs (preferred, rejected) for the same prompt, **DPO** (direct preference optimisation) raises the likelihood of preferred answers relative to rejected ones, without a separate reward model. Useful for tone and "which of two good answers is better" judgements.

**Key hyperparameters:**

| Setting | Effect | Typical starting point |
|---|---|---|
| Epochs | Passes over data; too many overfits | 1 to 3 |
| Learning rate | Step size | Provider/library default |
| LoRA rank r | Adapter capacity | 8 to 16 |
| Batch size | Examples per step | Hardware-dependent |

**Hosted vs self-run:** providers and cloud platforms offer managed fine-tuning for some models (upload JSONL, get a model ID). Libraries such as Hugging Face TRL and PEFT let you fine-tune open-weight models on your own GPUs (verify current versions and availability).

**Always evaluate** the fine-tuned model against the prompted baseline on the held-out eval set, and check for regressions on general behaviour (fine-tuning can erode skills outside the task).

## 3. Worked Example
Compute LoRA's parameter savings for a transformer layer stack, and the size of the adapter file.

```python
def lora_params(d_model: int, rank: int, matrices_per_layer: int, layers: int) -> int:
    return 2 * d_model * rank * matrices_per_layer * layers  # A (d x r) + B (r x d)

def full_params(d_model: int, matrices_per_layer: int, layers: int) -> int:
    return d_model * d_model * matrices_per_layer * layers

d, layers, mats = 4_096, 32, 4  # adapt q, k, v and output projections in 32 layers
for r in (8, 16, 64):
    lora = lora_params(d, r, mats, layers)
    full = full_params(d, mats, layers)
    print(f"r={r:2d}: LoRA={lora / 1e6:5.1f}M params ({lora / full:.2%} of the adapted weights), "
          f"adapter ~{lora * 2 / 1e6:.0f} MB in 16-bit")
```

Output:
```text
r= 8: LoRA=  8.4M params (0.39% of the adapted weights), adapter ~17 MB in 16-bit
r=16: LoRA= 16.8M params (0.78% of the adapted weights), adapter ~34 MB in 16-bit
r=64: LoRA= 67.1M params (3.12% of the adapted weights), adapter ~134 MB in 16-bit
```

At rank 16, the adapter trains about 17 million numbers instead of about 2.1 billion in those projection matrices, and ships as a ~34 MB file. That is why one GPU can fine-tune a mid-sized open model, and why one server can host many task adapters on a single base model.

## 4. Pitfalls
- **Too many epochs on a small dataset.** The model memorises; watch validation loss and evals.
- **Training on bad examples.** The model faithfully learns your mistakes; curate data (next topic).
- **No baseline comparison.** Compare against the best prompted model, not against an un-prompted base.
- **Ignoring capability regressions.** Test general behaviour and safety, not only the target task.
- **Forgetting the serving side.** A fine-tuned model needs hosting, versioning and its own eval pipeline.

## 5. Try It
1. How many LoRA parameters for r = 4 with the same settings?
2. Why might you use DPO after SFT rather than SFT alone?

<details><summary>Answer</summary>

1. 2 × 4,096 × 4 × 4 × 32 = 4,194,304, about 4.2 million.
2. SFT teaches the format and typical answers; DPO then teaches finer preferences between two plausible answers (tone, conciseness, when to abstain), which are hard to express as single ideal targets.
</details>

## 6. Recall
Q: What does supervised fine-tuning train on?
A: Example conversations with ideal assistant replies, using cross-entropy loss on the assistant tokens.

Q: How does LoRA reduce training cost?
A: It freezes the base weights and trains small low-rank matrices added to selected layers, often under 1% of parameters.

Q: What does DPO need as training data?
A: Pairs of preferred and rejected responses for the same prompt.

Q: What must you compare a fine-tuned model against?
A: The best prompted baseline on a held-out eval set, plus checks for regressions in general behaviour.

@@ 3 | TOPIC | Preparing fine-tuning data | Sourcing, formatting, cleaning, deduplicating and splitting training examples | NICE
# Preparing fine-tuning data

## 1. In Simple Words
**Analogy: building a flashcard deck for a student.** The student will learn exactly what the cards say, including any wrong answers. A good deck covers every type of question, has no duplicates that over-train one fact, has consistent answer style, and keeps some cards aside for the final test.

| Flashcard deck | Fine-tuning data |
|---|---|
| Card front and back | Input and ideal output |
| Wrong answer on a card | Label noise the model will learn |
| Covering every question type | Coverage and balance |
| Same card ten times | Duplicates causing over-fitting |
| Cards kept aside for the test | Held-out validation and test sets |

Fine-tuning data is a set of input-output examples in the provider's format. Quality, consistency and coverage matter far more than raw quantity.

## 2. How It Works
**Format:** most chat fine-tuning APIs take JSON Lines, one conversation per line, in the same message format as inference, for example `{"messages": [{"role": "system", ...}, {"role": "user", ...}, {"role": "assistant", ...}]}` (exact schema varies by provider; verify current version).

**Sources:**
1. Human-labelled examples (best quality, slowest).
2. Production logs with corrections (approved answers, resolved routing decisions).
3. Distillation: a strong model generates outputs, humans spot-check, a smaller model trains on them. Check provider terms before training on another provider's outputs.

**Quality checklist:**

| Check | Why |
|---|---|
| Consistent output format and style | Inconsistency teaches inconsistency |
| Correct labels (spot-check a sample, measure agreement) | Noise caps quality |
| Coverage of categories, phrasings and edge cases | Model can't learn what it never saw |
| Class balance (or deliberate weighting) | Avoid bias towards majority labels |
| Deduplication, including near-duplicates | Prevents memorisation and leakage |
| No PII or secrets | Models can regurgitate training data |
| Same system prompt as production (or none, consistently) | Train/serve mismatch hurts |
| Leakage-free split from eval data | Honest evaluation |

**How much?** It depends on task difficulty: a narrow classifier may improve with a few hundred good examples; style and complex behaviour usually need more. Start small, measure, add data where evals show weakness.

## 3. Worked Example
Prepare DocPilot router training data: validate labels, remove near-duplicates, check balance, split, and write JSONL.

```python
import json
import random
import re
from collections import Counter

LABELS = {"IT", "HR", "Finance", "Facilities", "Other"}
raw = [
    ("My laptop won't connect to Wi-Fi", "IT"),
    ("my laptop wont connect to wifi!!", "IT"),
    ("How many parental leave days do I get?", "HR"),
    ("When are travel expenses reimbursed?", "Finance"),
    ("Projector on floor 3 is broken", "Facilities"),
    ("VPN error E-4012 after renewal", "IT"),
    ("Can I carry over unused leave?", "HR"),
    ("Best pizza near the office?", "Other"),
    ("Payroll missing this month", "finance"),
    ("Desk lamp flickering", "Facility"),
]

def normalise(text: str) -> str:
    return re.sub(r"[^a-z0-9 ]", "", text.lower().replace("-", " ")).replace("wifi", "wi fi").strip()

clean, seen, rejected = [], set(), []
for text, label in raw:
    label = {"finance": "Finance"}.get(label, label)
    if label not in LABELS:
        rejected.append((text, label))
        continue
    key = normalise(text)
    if key in seen:
        continue
    seen.add(key)
    clean.append((text, label))

print("kept:", len(clean), "rejected:", rejected)
print("balance:", dict(Counter(label for _, label in clean)))

random.Random(1).shuffle(clean)
split = int(len(clean) * 0.75)
train, valid = clean[:split], clean[split:]
SYSTEM = "Route the employee question to one team: IT, HR, Finance, Facilities or Other."
lines = [json.dumps({"messages": [{"role": "system", "content": SYSTEM},
                                  {"role": "user", "content": t},
                                  {"role": "assistant", "content": l}]}) for t, l in train]
print("train:", len(train), "valid:", len(valid))
print(lines[0])
```

Output:
```text
kept: 8 rejected: [('Desk lamp flickering', 'Facility')]
balance: {'IT': 2, 'HR': 2, 'Finance': 2, 'Facilities': 1, 'Other': 1}
train: 6 valid: 2
{"messages": [{"role": "system", "content": "Route the employee question to one team: IT, HR, Finance, Facilities or Other."}, {"role": "user", "content": "Projector on floor 3 is broken"}, {"role": "assistant", "content": "Facilities"}]}
```

The near-duplicate Wi-Fi question was dropped, a lower-case label was normalised, and an invalid label ("Facility") was rejected for human review instead of silently trained on. The first JSONL line has the same message structure the model will see at inference time. Real datasets have hundreds of examples, but the checks are identical.

## 4. Pitfalls
- **Trusting labels without spot checks.** Measure label agreement on a sample; fix guidelines if it's low.
- **Exact-match deduplication only.** Near-duplicates (case, punctuation, spacing) leak between splits.
- **Train/serve prompt mismatch.** Use the same system prompt and format as production.
- **PII in training data.** Fine-tuned models can reproduce training text; scrub it.
- **Unbalanced classes.** The model learns to over-predict the majority label; balance or weight.

## 5. Try It
1. Add `("Printer on 2nd floor jammed", "Facilities")`. What does the balance become?
2. Why reject invalid labels rather than map them automatically?

<details><summary>Answer</summary>

1. Facilities becomes 2: `{'IT': 2, 'HR': 2, 'Finance': 2, 'Facilities': 2, 'Other': 1}` (order may differ).
2. An unknown label may signal a guideline gap or a labelling error; a human should decide, otherwise wrong mappings become training noise.
</details>

## 6. Recall
Q: What format do most chat fine-tuning APIs use?
A: JSON Lines with one conversation per line in the same message format as inference.

Q: Why deduplicate near-duplicates in training data?
A: They cause memorisation and can leak between training and evaluation splits.

Q: Why must training prompts match production prompts?
A: A mismatch between training and serving formats degrades the fine-tuned model's behaviour.

Q: What matters more in fine-tuning data: quantity or quality?
A: Quality: consistent, correct, well-covered examples beat large noisy datasets.

@@ 3 | TOPIC | Open-weight models and self-hosting | When to run your own model, serving engines, quantisation and real costs | NICE
# Open-weight models and self-hosting

## 1. In Simple Words
**Analogy: renting a taxi versus owning a car fleet.** Taxis (hosted APIs) are easy: pay per trip, no maintenance, the latest cars. Owning a fleet (self-hosting) can be cheaper per kilometre at high, steady usage and gives full control, but you pay for garages, mechanics and idle cars whether you drive or not.

| Transport | LLM hosting |
|---|---|
| Taxi per trip | Hosted API priced per token |
| Owning a fleet | Self-hosted open-weight models on your GPUs |
| Garage and mechanics | GPU servers, serving engine, ops team |
| Idle cars | Unused GPU capacity you still pay for |
| Smaller, fuel-efficient car | Smaller or quantised model |

Open-weight models publish their weights so you can run and fine-tune them yourself. Self-hosting gives control over data, latency and customisation, at the price of infrastructure and operational work.

## 2. How It Works
**Why self-host:**
- Data must not leave your network (regulation, contracts).
- Very high steady volume where GPU cost beats per-token pricing.
- Need for deep customisation (fine-tuning, adapters, custom decoding).
- Offline or edge deployment.

**Why not:**
- Frontier proprietary models are often stronger, especially for complex reasoning and agents.
- GPUs are expensive and scarce; utilisation is hard to keep high.
- You own scaling, upgrades, safety filtering, monitoring and on-call.
- Cloud-hosted options (managed endpoints in your cloud region) often satisfy data-residency needs without self-hosting.

**Serving stack:**

| Layer | Examples (verify current versions) |
|---|---|
| Model families | Llama, Mistral, Qwen, Gemma, DeepSeek and others, each with its own licence terms |
| Serving engines | vLLM, Hugging Face TGI, SGLang, NVIDIA TensorRT-LLM; Ollama and llama.cpp for local/dev |
| API shape | Most engines expose an OpenAI-compatible HTTP API, so client code barely changes |
| Optimisations | Continuous batching, paged KV cache, prefix caching, speculative decoding |

**Quantisation:** storing weights in fewer bits (16 → 8 → 4) cuts memory and often raises throughput, with some quality loss that grows at lower bits. Always evaluate the quantised model on your eval set.

**Memory rule of thumb:** weights need about parameters × bytes per parameter (a 7B model at 16-bit is about 14 GB), plus memory for the KV cache, which grows with context length and concurrent requests.

**Licences:** "open weights" is not always "open source"; check licence terms for commercial use, user limits and acceptable-use rules.

## 3. Worked Example
Compare monthly cost of a hosted API with a self-hosted GPU server for a narrow DocPilot task. All prices are **illustrative placeholders**; plug in real quotes.

```python
def hosted_monthly(requests: int, tokens_in: int, tokens_out: int, p_in: float, p_out: float) -> float:
    return requests * (tokens_in * p_in + tokens_out * p_out) / 1e6

def self_hosted_monthly(gpu_hourly: float, gpus: int, ops_hours: float, ops_rate: float) -> float:
    return gpu_hourly * gpus * 24 * 30 + ops_hours * ops_rate

def weights_gb(params_billion: float, bits: int) -> float:
    return params_billion * bits / 8

for monthly_requests in (1_000_000, 10_000_000, 50_000_000):
    api = hosted_monthly(monthly_requests, 400, 20, p_in=1.0, p_out=5.0)
    own = self_hosted_monthly(gpu_hourly=2.5, gpus=2, ops_hours=40, ops_rate=80)
    print(f"{monthly_requests:>11,} req/month: API ${api:>9,.0f} vs self-hosted ${own:,.0f}")

for bits in (16, 8, 4):
    print(f"8B model at {bits}-bit: ~{weights_gb(8, bits):.0f} GB of weights")
```

Output:
```text
  1,000,000 req/month: API $      500 vs self-hosted $6,800
 10,000,000 req/month: API $    5,000 vs self-hosted $6,800
 50,000,000 req/month: API $   25,000 vs self-hosted $6,800
8B model at 16-bit: ~16 GB of weights
8B model at 8-bit: ~8 GB of weights
8B model at 4-bit: ~4 GB of weights
```

With these placeholder numbers, self-hosting only wins somewhere above 10 million short requests a month, and that assumes two GPUs can actually serve the peak load and the small model passes your evals. DocPilot's 66,000 questions a month are nowhere near that, so a hosted API is the right call.

## 4. Pitfalls
- **Comparing GPU price with token price only.** Include ops time, idle capacity, redundancy and peak sizing.
- **Assuming open models match frontier quality.** Run your eval set; the gap varies by task.
- **Skipping quantisation evals.** 4-bit can hurt specific tasks; measure.
- **Ignoring licences.** Check commercial terms before shipping.
- **Building your own serving stack.** Use a mature engine with an OpenAI-compatible API.

## 5. Try It
1. At what monthly request volume does the API cost equal $6,800 in this example?
2. Northwind's legal team says docs can't leave the EU. List two options besides self-hosting.

<details><summary>Answer</summary>

1. Each request costs (400 × 1 + 20 × 5) / 1e6 = $0.0005, so 6,800 / 0.0005 = 13.6 million requests per month.
2. A provider's EU data-residency or regional processing option, or a managed model endpoint in an EU region of your cloud provider (verify current offerings and contract terms).
</details>

## 6. Recall
Q: Name two good reasons to self-host an open-weight model.
A: Strict data control requirements and very high steady volume where GPU cost beats per-token pricing (also deep customisation).

Q: What is quantisation?
A: Storing model weights with fewer bits to save memory and increase speed, at some cost in quality.

Q: Roughly how much memory do 8 billion parameters need at 16-bit?
A: About 16 GB for weights, plus KV-cache memory.

Q: Why do many serving engines expose an OpenAI-compatible API?
A: So existing client code can switch between hosted and self-hosted models with minimal changes.
