@@ 1 | MODULE | Phase 6 — RAG End to End | Ingestion, chunking, dense and hybrid retrieval, reranking, query rewriting, grounded answers and debugging | MUST
# Phase 6: RAG End to End

Retrieval-augmented generation (RAG) is the core of DocPilot: find the passages in Northwind's docs that answer the question, put them in the prompt, and have the model answer from them with citations. It is the most common production LLM pattern because it gives a model fresh, private knowledge without retraining, and makes answers checkable.

RAG looks simple in a demo and gets hard in production. Most failures come from retrieval, not generation: the right passage was never found, was split in half, or was outranked by a near-duplicate. This phase builds the pipeline in three sections. **Ingestion**: the architecture, loading and cleaning docs, and chunking. **Retrieval**: dense search and top-k tuning, hybrid search with BM25 and reciprocal rank fusion, reranking, and query rewriting. **Generation**: grounded prompts with citations, and a systematic way to debug failures.

Phase 8 then shows how to measure every stage with evals.

@@ 2 | MODULE | Ingestion | RAG architecture, loading and cleaning documents, and chunking | MUST
# Ingestion

Ingestion is the offline half of RAG: turning a messy pile of wiki pages, PDFs and Markdown files into clean, well-sized, well-labelled chunks with embeddings and metadata. Retrieval quality is capped by ingestion quality. If a table was mangled during PDF extraction or a procedure was split across two chunks, no reranker can fix it later.

The first topic maps the whole RAG system so you can see where each later topic fits. The second covers loading and cleaning: extracting text, preserving structure, stripping boilerplate and capturing metadata such as titles, URLs and permissions. The third covers chunking strategies and how to choose sizes.

@@ 3 | TOPIC | RAG architecture overview | The offline ingestion and online query pipelines and where quality is won or lost | MUST
# RAG architecture overview

## 1. In Simple Words
**Analogy: an open-book exam with a good index.** Before the exam, you prepare: you tab the textbook, write an index and mark key pages (ingestion). In the exam, you read the question, use the index to find the right pages, and write an answer quoting them (retrieval and generation). A bad index ruins the exam even if you write well.

| Open-book exam | RAG |
|---|---|
| Tabbing the book and writing the index | Ingestion: load, clean, chunk, embed, store |
| Reading the question carefully | Query processing: rewrite, classify |
| Finding pages with the index | Retrieval: hybrid search, filtering |
| Picking the 3 best pages | Reranking and selection |
| Writing the answer with page references | Grounded generation with citations |

RAG retrieves relevant passages from your own data at question time and gives them to the model as context. It adds knowledge without retraining, and citations let users verify answers.

## 2. How It Works
**Offline pipeline (ingestion), run on a schedule or on change events:**
1. **Load** documents from sources (Confluence, Google Drive, Git repos, ticket KB).
2. **Clean and normalise** text; keep headings and tables.
3. **Chunk** into passages with metadata (doc ID, title, section, URL, ACLs, updated date).
4. **Embed** chunks; also build a keyword index.
5. **Store** in the vector store and keyword index; delete chunks for removed docs.

**Online pipeline (per question):**
1. **Authenticate** the user; resolve groups.
2. **Rewrite** the query (standalone question, expansions) if needed.
3. **Retrieve** candidates (for example 30 to 50) with hybrid search and ACL filters.
4. **Rerank** to the top 3 to 8.
5. **Build the prompt**: system rules + chunks with IDs + question.
6. **Generate** the answer with citations; stream it.
7. **Validate** citations; log everything for evals.

**Why RAG instead of alternatives:**

| Need | RAG | Fine-tuning | Long context only |
|---|---|---|---|
| Fresh, changing knowledge | Yes: re-index docs | No: retrain needed | Yes, but expensive per call |
| Citations | Natural | Hard | Possible |
| Access control per user | Filter at retrieval | Impossible inside weights | Must filter before sending |
| Large corpus (thousands of docs) | Yes | Partially | Doesn't fit |

**Where quality is lost (typical order of impact):** missing or badly extracted content → poor chunking → retrieval misses → wrong ranking → prompt doesn't force grounding → model misreads context. Debug from the start of the pipeline.

## 3. Worked Example
DocPilot's minimal end-to-end skeleton, with each stage as a function. Later topics replace each stub with a real implementation.

```python
from dataclasses import dataclass

@dataclass
class Chunk:
    id: str
    doc_title: str
    text: str
    allowed_groups: frozenset[str]

KB = [
    Chunk("vpn-01", "VPN certificates", "Certificates are valid for 365 days. Renew in the IT portal under Security.",
          frozenset({"all-staff"})),
    Chunk("vpn-02", "VPN troubleshooting", "If the VPN drops on Wi-Fi, switch GlobalConnect to TCP mode.",
          frozenset({"all-staff"})),
    Chunk("hr-07", "Salary bands", "Band 4 ranges are confidential.", frozenset({"hr-team"})),
]

def retrieve(question: str, groups: set[str], k: int = 2) -> list[Chunk]:
    words = set(question.lower().split())
    allowed = [c for c in KB if c.allowed_groups & groups]           # ACL filter first
    scored = sorted(allowed, key=lambda c: -len(words & set(c.text.lower().split())))
    return scored[:k]

def build_prompt(question: str, chunks: list[Chunk]) -> str:
    docs = "\n".join(f'<doc id="{c.id}" title="{c.doc_title}">{c.text}</doc>' for c in chunks)
    return f"<docs>\n{docs}\n</docs>\n<question>{question}</question>\nAnswer only from <docs>; cite ids."

question = "how long are vpn certificates valid"
chunks = retrieve(question, {"all-staff"})
print([c.id for c in chunks])
print(build_prompt(question, chunks))
```

Output:
```text
['vpn-01', 'vpn-02']
<docs>
<doc id="vpn-01" title="VPN certificates">Certificates are valid for 365 days. Renew in the IT portal under Security.</doc>
<doc id="vpn-02" title="VPN troubleshooting">If the VPN drops on Wi-Fi, switch GlobalConnect to TCP mode.</doc>
</docs>
<question>how long are vpn certificates valid</question>
Answer only from <docs>; cite ids.
```

The prompt then goes to the model as in Phase 4. The confidential HR chunk is never a candidate for a non-HR user, because the ACL filter runs before scoring.

## 4. Pitfalls
- **Blaming the model first.** Most bad RAG answers trace to retrieval or ingestion; inspect the retrieved chunks before editing prompts.
- **No deletion path.** Removed or restricted docs must leave the index promptly.
- **Skipping metadata.** Without titles, URLs and dates, you can't cite, filter or prefer fresh docs.
- **One giant pipeline function.** Keep stages separate and logged so you can evaluate each.
- **Treating RAG as a one-off build.** Docs change daily; ingestion is an ongoing data pipeline with monitoring.

## 5. Try It
1. Run `retrieve` for "salary band ranges" as an `all-staff` user and as an `hr-team` user. What changes?
2. List the online pipeline stages that add latency, and which could run in parallel.

<details><summary>Answer</summary>

1. As `all-staff`, the HR chunk is filtered out and only VPN chunks (with zero overlap) come back; as `hr-team`, only the HR chunk is allowed, so it is returned. A real system should answer "I couldn't find this" for the first user.
2. Query rewriting, retrieval, reranking and generation add latency. Keyword and vector retrieval can run in parallel; rewriting can be skipped for first-turn questions.
</details>

## 6. Recall
Q: What are the two pipelines in a RAG system?
A: An offline ingestion pipeline (load, clean, chunk, embed, store) and an online query pipeline (rewrite, retrieve, rerank, prompt, generate, validate).

Q: Why does RAG suit DocPilot better than fine-tuning?
A: Docs change often, answers need citations, and access control must be enforced per user, all of which RAG handles at retrieval time.

Q: Where do most RAG quality problems originate?
A: In ingestion and retrieval: bad extraction, poor chunking or missed and misranked passages.

Q: Why apply ACL filters before scoring candidates?
A: So restricted content is never retrieved or placed in the prompt for unauthorised users.

@@ 3 | TOPIC | Document loading and cleaning | Extracting text from HTML, PDF and wikis while keeping structure and metadata | MUST
# Document loading and cleaning

## 1. In Simple Words
**Analogy: preparing ingredients before cooking.** Vegetables arrive with packaging, labels and dirt. You unwrap, wash and chop them, but you keep the label that says where each came from and when it expires. Cook with dirty ingredients and the whole dish suffers.

| Kitchen prep | Document ingestion |
|---|---|
| Packaging | Navigation menus, footers, cookie banners, page chrome |
| Dirt | Broken encoding, hyphenation, repeated headers |
| The vegetable itself | Body text, headings, lists, tables |
| Label with origin and date | Metadata: source URL, title, owner, updated date, ACL |

Loading and cleaning turns raw files into clean text with structure and metadata. It's unglamorous, and it has a large effect on answer quality.

## 2. How It Works
**By source type:**

| Source | Approach | Watch out for |
|---|---|---|
| HTML / wiki pages | Use the wiki's API (gives clean storage format and metadata) or parse HTML; keep `h1`–`h3`, lists, tables | Navigation, sidebars, macros, duplicated breadcrumbs |
| Markdown / Git docs | Parse headings directly | Front matter, code blocks, relative links |
| PDF | Text-layer extraction (pypdf, pdfplumber) or layout-aware parsers; OCR for scans | Two-column layouts, headers/footers on every page, tables flattened into word soup, hyphenated line breaks |
| Office docs | Dedicated parsers (python-docx, etc.) or convert to HTML/Markdown | Tracked changes, comments, embedded images |
| Tickets / chat | API export; keep question and accepted resolution | Noise, signatures, PII |

**Cleaning steps:**
1. Normalise Unicode (NFKC) and whitespace; fix encoding errors.
2. Remove boilerplate: repeated headers and footers, navigation, "last edited by" lines.
3. Re-join hyphenated words split at line ends.
4. Convert to a structured intermediate format, usually Markdown with headings, so chunking can follow sections.
5. Convert tables to Markdown tables or one "row: column=value" line per row.
6. Describe images when they hold key content (a multimodal model can caption diagrams).
7. Drop or flag low-value pages (empty stubs, "moved to..." pages) and exact duplicates.

**Metadata to capture:** `doc_id`, `title`, `url`, `section_path` (for example "VPN > Certificates > Renewal"), `author/owner`, `updated_at`, `department`, `allowed_groups`, `source_system`, `content_sha256`.

**Incremental loading:** fetch only docs changed since the last run (most wiki APIs support "modified since"), process deletes, and keep a manifest table of `doc_id → hash, last_seen`.

## 3. Worked Example
Clean an exported wiki HTML page into Markdown-like text with metadata, using only the standard library.

```python
from html.parser import HTMLParser
import unicodedata

class WikiExtractor(HTMLParser):
    SKIP = {"nav", "footer", "script", "style", "aside"}
    BLOCK = {"p", "li", "h1", "h2", "h3", "tr"}

    def __init__(self):
        super().__init__()
        self.skip_depth = 0
        self.lines, self.current, self.prefix = [], [], ""
        self.title = ""
        self.in_title = False

    def handle_starttag(self, tag, attrs):
        if tag in self.SKIP:
            self.skip_depth += 1
        elif tag == "title":
            self.in_title = True
        elif tag in ("h1", "h2", "h3"):
            self.prefix = "#" * int(tag[1]) + " "
        elif tag == "li":
            self.prefix = "- "
        elif tag in ("td", "th") and "".join(self.current).strip():
            self.current.append(" | ")

    def handle_endtag(self, tag):
        if tag in self.SKIP:
            self.skip_depth -= 1
        elif tag == "title":
            self.in_title = False
        elif tag in self.BLOCK and self.current:
            text = " ".join("".join(self.current).split())
            self.lines.append(self.prefix + text)
            self.current, self.prefix = [], ""

    def handle_data(self, data):
        if self.in_title:
            self.title += data
        elif not self.skip_depth:
            self.current.append(data)

raw = """<html><head><title>VPN Certificates - Northwind Wiki</title></head><body>
<nav>Home > IT > Network</nav>
<h1>VPN Certificates</h1>
<p>Certificates are valid for 365 days.</p>
<h2>Renewal</h2>
<ol><li>Open the IT portal.</li><li>Go to Security &gt; Certificates.</li></ol>
<table><tr><th>Office</th><th>Gateway</th></tr><tr><td>Dhaka</td><td>vpn-dhk.northwind.example</td></tr></table>
<footer>Last edited by j.doe</footer></body></html>"""

parser = WikiExtractor()
parser.feed(unicodedata.normalize("NFKC", raw))
doc = {"title": parser.title.split(" - ")[0], "text": "\n".join(parser.lines)}
print(doc["title"])
print(doc["text"])
```

Output:
```text
VPN Certificates
# VPN Certificates
Certificates are valid for 365 days.
## Renewal
- Open the IT portal.
- Go to Security > Certificates.
Office | Gateway
Dhaka | vpn-dhk.northwind.example
```

Navigation and footer are gone, the non-breaking space is normalised, headings and list items keep their structure, and table rows stay aligned. In production you'd use a robust parser (or the wiki's API) and add `url`, `updated_at` and `allowed_groups` from the source system.

## 4. Pitfalls
- **Flattening everything to plain text.** Lost headings and table structure hurt chunking and answers; keep a structured intermediate format.
- **Ignoring PDF layout.** Two-column pages and tables come out scrambled; inspect samples and use layout-aware tools.
- **Keeping boilerplate.** Repeated footers in every chunk pollute embeddings and retrieval.
- **No permission capture.** If ACLs aren't loaded with content, you can't filter later.
- **Never looking at the output.** Print 20 random cleaned docs and read them; most ingestion bugs are obvious to a human.

## 5. Try It
1. Add `"header"` to `SKIP`. What problem does that solve on many wiki themes?
2. A PDF policy has "Northwind Confidential - Page 3 of 12" on every page. How do you remove it generically?

<details><summary>Answer</summary>

1. Many themes put site headers (logo, search, menus) in a `<header>` element; skipping it removes more boilerplate.
2. Detect lines that repeat across most pages (after replacing digits with a placeholder) and drop them; this catches running headers and footers without hard-coding text.
</details>

## 6. Recall
Q: Why convert documents to a structured format like Markdown during ingestion?
A: Headings, lists and tables survive, so chunking can follow sections and the model sees structure.

Q: Name three things to strip from wiki pages.
A: Navigation menus, footers and sidebars (plus scripts and repeated "last edited" lines).

Q: Why are PDFs hard to ingest?
A: Text extraction can scramble multi-column layouts and tables, and repeated headers and footers appear on every page.

Q: What metadata should every document carry?
A: Doc ID, title, URL, section path, updated date, owner, department, allowed groups and a content hash.

@@ 3 | TOPIC | Chunking strategies | Fixed-size, recursive and structure-aware chunking, overlap and choosing sizes | MUST
# Chunking strategies

## 1. In Simple Words
**Analogy: cutting a cookbook into recipe cards.** Cut every page at exactly 20 lines and some cards end halfway through a step list. Cut along recipe boundaries and each card is complete. Write the recipe name on top of each card, so even card 3 of a long recipe says what dish it belongs to.

| Recipe cards | Chunking |
|---|---|
| Card | Chunk |
| Cutting every 20 lines | Fixed-size chunking |
| Cutting at recipe and step boundaries | Structure-aware or recursive chunking |
| Repeating the last step on the next card | Overlap |
| Recipe name on every card | Contextual header (title and section path) |

Chunking splits documents into passages small enough to retrieve precisely, but large enough to make sense on their own. Good chunks follow the document's structure and carry their context.

## 2. How It Works
**Why chunk at all?** Embeddings of very long text blur many topics into one vector; models have input limits; and sending whole docs wastes tokens. Smaller chunks give precise retrieval; too small loses context.

**Strategies:**

| Strategy | How | Good for | Weakness |
|---|---|---|---|
| Fixed-size | Every N tokens/characters with overlap | Uniform text, quick baseline | Splits sentences, steps and tables |
| Recursive | Split on the largest separator that fits (sections → paragraphs → sentences → words) | General default | Ignores semantic shifts within a paragraph |
| Structure-aware | Split on headings (Markdown/HTML), keep lists and tables whole | Docs, wikis, manuals | Very long sections still need sub-splitting |
| Semantic | Split where embedding similarity between sentences drops | Unstructured prose | Slower; harder to predict |
| Parent-child (small-to-big) | Retrieve small chunks, then send the larger parent section | Precise retrieval with full context | More storage and logic |

**Starting parameters (tune with evals):** 200 to 500 tokens per chunk with 10 to 20% overlap for prose; keep code blocks, tables and numbered procedures intact where possible.

**Contextual headers:** prefix each chunk with `Title > Section > Subsection`. A chunk that just says "Click Renew" becomes "VPN Certificates > Renewal: Click Renew", which both embeds and reads far better. A stronger variant has an LLM write a one-sentence context for each chunk at ingestion time ("contextual retrieval").

**Chunk IDs:** stable and meaningful (`vpn-guide#renewal-2`), so citations and eval labels survive re-ingestion when the content doesn't change.

## 3. Worked Example
A structure-aware chunker: split on Markdown headings, sub-split long sections by paragraphs, and prefix each chunk with its heading path.

```python
import re

def chunk_markdown(doc_id: str, title: str, text: str, max_words: int = 40) -> list[dict]:
    pieces, path = [], []  # pieces: (heading path, body)
    for block in re.split(r"^(#{1,3} .+)$", text, flags=re.M):
        block = block.strip()
        if not block:
            continue
        heading = re.match(r"^(#{1,3}) (.+)$", block)
        if heading:
            level = len(heading.group(1))
            path = path[: level - 1] + [heading.group(2)]
            continue
        header = " > ".join(path) or title
        buffer = []
        for para in (p.strip() for p in block.split("\n\n") if p.strip()):
            if buffer and len(" ".join(buffer + [para]).split()) > max_words:
                pieces.append((header, " ".join(buffer)))
                buffer = []
            buffer.append(para)
        if buffer:
            pieces.append((header, " ".join(buffer)))
    return [
        {"id": f"{doc_id}#{i}", "text": f"{header}: {body}", "words": len(body.split())}
        for i, (header, body) in enumerate(pieces)
    ]

doc = """# VPN Certificates
Certificates are valid for 365 days and are issued per device.

## Renewal
Open the IT portal and go to Security > Certificates > Renew.

If renewal fails with error E-4012, restart the GlobalConnect client and try again. If it still fails after a restart, open a ticket with the IT service desk and include your device name.

## Lost devices
Report lost laptops within 24 hours so the certificate can be revoked."""

for c in chunk_markdown("vpn-guide", "VPN Certificates", doc):
    print(c["id"], c["words"], "|", c["text"][:70])
```

Output:
```text
vpn-guide#0 11 | VPN Certificates: Certificates are valid for 365 days and are issued p
vpn-guide#1 12 | VPN Certificates > Renewal: Open the IT portal and go to Security > Ce
vpn-guide#2 33 | VPN Certificates > Renewal: If renewal fails with error E-4012, restar
vpn-guide#3 12 | VPN Certificates > Lost devices: Report lost laptops within 24 hours s
```

The "Renewal" section has 45 words (12 + 33), over the 40-word limit, so it was split at a paragraph boundary, and both halves carry the "VPN Certificates > Renewal" header. Retrieval for "E-4012" now lands on a chunk that also says which procedure it belongs to.

## 4. Pitfalls
- **One fixed size for every document type.** FAQs, policies and API references need different treatment; route by type.
- **Splitting procedures and tables.** Keep numbered steps and table rows together, or the answer arrives half-complete.
- **Chunks without context.** "Click Renew" alone is ambiguous; add title and section headers.
- **Unstable chunk IDs.** IDs that change every ingestion break citations, caches and eval labels.
- **Tuning chunk size by intuition.** Compare sizes with retrieval evals (recall@k) on real questions.

## 5. Try It
1. Run the chunker with `max_words=80`. How many chunks do you get?
2. Why might parent-child retrieval suit Northwind's long HR policies?

<details><summary>Answer</summary>

1. Three: the intro, the whole Renewal section (45 words, now under the limit) and Lost devices.
2. Small chunks match specific questions precisely, but policy answers often depend on surrounding clauses (exceptions, eligibility). Retrieving the small chunk and sending its parent section gives the model that context.
</details>

## 6. Recall
Q: Why not embed whole documents instead of chunks?
A: Long-text embeddings blur many topics, inputs may be truncated, and sending whole documents wastes tokens.

Q: What is a contextual header on a chunk?
A: A prefix such as "Title > Section" that tells the embedding model and the LLM where the chunk comes from.

Q: What is parent-child (small-to-big) retrieval?
A: Retrieving with small precise chunks, then sending their larger parent sections to the model for context.

Q: What is a reasonable starting chunk size for prose?
A: Roughly 200 to 500 tokens with 10 to 20 percent overlap, then tune with retrieval evals.

@@ 2 | MODULE | Retrieval | Dense retrieval, hybrid search, reranking and query rewriting | MUST
# Retrieval

If the right chunk isn't in the context, the model can't use it. Retrieval is therefore where most RAG quality is won. This section builds DocPilot's retriever step by step.

**Dense retrieval** uses embeddings and is great at paraphrase but weak at exact identifiers. **Hybrid search** adds BM25 keyword scoring and merges the two lists with reciprocal rank fusion. **Reranking** with a cross-encoder re-scores the top candidates far more precisely than vector similarity alone. **Query rewriting** fixes the input side: turning follow-ups into standalone questions, expanding acronyms, or generating a hypothetical answer to search with (HyDE). Each step is measured with recall@k, which you met in Phase 2.

@@ 3 | TOPIC | Dense retrieval and top-k tuning | Vector search for RAG, choosing k, score thresholds and measuring recall@k | MUST
# Dense retrieval and top-k tuning

## 1. In Simple Words
**Analogy: asking a well-read friend for book recommendations.** Your friend understands what you mean even with vague words, and suggests books by topic. Ask for "the one with code E-4012" and they shrug: they remember themes, not serial numbers. How many suggestions you ask for matters too: one might miss; twenty buries the good ones.

| Friend's recommendations | Dense retrieval |
|---|---|
| Understanding vague wording | Matching by meaning via embeddings |
| Forgetting serial numbers | Weakness on exact IDs and rare terms |
| Number of suggestions | k (top-k) |
| "Only if you're fairly sure" | Similarity threshold |

Dense retrieval embeds the question and finds the nearest chunk vectors. Choosing k (and sometimes a threshold) balances finding the answer against flooding the prompt.

## 2. How It Works
**Steps:**
1. Embed the (possibly rewritten) query with the query mode of the embedding model.
2. Search the vector index with ACL and metadata filters.
3. Return the top k candidates with scores.

**Two different k values:**
- **Retrieval k** (candidates): larger, for example 20 to 50, when a reranker follows.
- **Context k** (sent to the LLM): smaller, for example 3 to 8, chosen by evals and token budget.

**Measuring:** build a labelled set of questions with the chunk IDs that answer them, then compute:
- **recall@k**: share of questions where at least one relevant chunk is in the top k (or the share of relevant chunks found).
- **MRR** (mean reciprocal rank): average of 1/rank of the first relevant chunk.

**Thresholds:** a minimum similarity can drop clearly irrelevant chunks and enable "I couldn't find this". Scores are model-specific and vary by query, so calibrate on labelled data and prefer reranker scores for thresholds.

**Dense retrieval strengths and weaknesses:**

| Strong | Weak |
|---|---|
| Paraphrases ("cert expired" ↔ "certificate renewal") | Exact codes, SKUs, error numbers |
| Multilingual (with multilingual models) | Rare internal jargon the model never saw |
| Typos, informal phrasing | Negation and precise constraints ("not for contractors") |

## 3. Worked Example
Measure recall@k and MRR for DocPilot's dense retriever on labelled questions. The ranked results stand in for a real vector search output.

```python
labelled = {  # question -> relevant chunk ids
    "vpn cert expired": {"vpn-guide#1"},
    "error E-4012 when renewing": {"vpn-guide#2"},
    "how many leave days": {"hr-leave#0"},
    "lost my laptop": {"vpn-guide#3", "it-assets#4"},
}
dense_results = {  # question -> ranked chunk ids from the vector search
    "vpn cert expired": ["vpn-guide#1", "vpn-guide#0", "vpn-guide#2", "hr-leave#0"],
    "error E-4012 when renewing": ["vpn-guide#1", "vpn-guide#0", "it-net#7", "vpn-guide#2"],
    "how many leave days": ["hr-leave#2", "hr-leave#0", "hr-leave#1", "fin-01#0"],
    "lost my laptop": ["it-assets#4", "vpn-guide#3", "it-assets#1", "vpn-guide#0"],
}

def recall_at_k(k):
    hits = sum(bool(set(dense_results[q][:k]) & rel) for q, rel in labelled.items())
    return hits / len(labelled)

def mrr():
    total = 0.0
    for q, rel in labelled.items():
        rank = next((i for i, cid in enumerate(dense_results[q], 1) if cid in rel), None)
        total += 1 / rank if rank else 0.0
    return total / len(labelled)

for k in (1, 2, 3, 4):
    print(f"recall@{k} = {recall_at_k(k):.2f}")
print(f"MRR = {mrr():.3f}")
```

Output:
```text
recall@1 = 0.50
recall@2 = 0.75
recall@3 = 0.75
recall@4 = 1.00
MRR = 0.688
```

The exact-code question ("E-4012") only finds its chunk at rank 4, which is the classic dense-retrieval weakness. Raising k to 4 fixes recall but sends more noise; the better fix is hybrid search (next topic).

## 4. Pitfalls
- **Choosing k by gut feel.** Plot recall@k on labelled questions and pick the knee of the curve within your token budget.
- **Same k for retrieval and context.** Retrieve broadly, then rerank and send few.
- **Global similarity thresholds.** They drift by query type; calibrate and prefer reranker scores.
- **No labelled set.** Without one you can't tell whether a change helped. Start with 50 real questions.
- **Expecting exact-match behaviour.** Codes and IDs need keyword search.

## 5. Try It
1. Compute recall@2 if the E-4012 query's results were `["vpn-guide#2", ...]`.
2. Why might MRR matter more than recall@5 for DocPilot's citations?

<details><summary>Answer</summary>

1. Every question then has a relevant chunk in its top 2: vpn cert (rank 1), E-4012 (rank 1), leave (rank 2), laptop (rank 1), so recall@2 = 1.00.
2. Models tend to rely more on the first chunks, and citations shown first should be the best evidence; MRR rewards putting the relevant chunk at the very top.
</details>

## 6. Recall
Q: What is recall@k in retrieval?
A: The share of questions for which a relevant chunk appears in the top k results.

Q: What is MRR?
A: Mean reciprocal rank: the average of 1 divided by the rank of the first relevant result.

Q: Why use a larger retrieval k than context k?
A: Retrieve many candidates for recall, then rerank and send only the best few to save tokens and reduce noise.

Q: What is dense retrieval's main weakness?
A: Exact identifiers and rare terms, such as error codes and product SKUs.

@@ 3 | TOPIC | Hybrid search: BM25 plus vectors with rank fusion | Keyword scoring, combining result lists with reciprocal rank fusion, and weighting | MUST
# Hybrid search: BM25 plus vectors with rank fusion

## 1. In Simple Words
**Analogy: two detectives on one case.** One detective is great at reading people and motives (meaning). The other is obsessive about exact fingerprints and serial numbers (keywords). Each produces a suspect list. You trust suspects who appear high on both lists most.

| Detectives | Hybrid search |
|---|---|
| Motive-reading detective | Dense (vector) retrieval |
| Fingerprint detective | BM25 keyword retrieval |
| Two suspect lists | Two ranked result lists |
| Combining the lists | Reciprocal rank fusion (RRF) |

Hybrid search runs keyword and vector retrieval and merges the results. It catches both paraphrases and exact terms, and it is one of the most reliable RAG improvements.

## 2. How It Works
**BM25** scores a document for a query by summing, over query terms:
- **IDF**: rare terms count more (`E-4012` is rare; "the" is common).
- **Term frequency** with saturation: repeated terms help, with diminishing returns (parameter `k1`, typically 1.2 to 2.0).
- **Length normalisation**: long documents don't win just by being long (parameter `b`, typically 0.75).

Available in Elasticsearch/OpenSearch, Postgres full-text search (`ts_rank`, similar in spirit though not identical to BM25), SQLite FTS5 (`bm25()`), and libraries like `rank_bm25`.

**Fusion methods:**

| Method | How | Notes |
|---|---|---|
| Reciprocal rank fusion (RRF) | `score(d) = Σ 1 / (k + rank_i(d))`, usually k = 60 | Uses ranks only; no score calibration needed; robust default |
| Weighted score blend | `α × norm(dense) + (1-α) × norm(bm25)` | Needs score normalisation; tune α |
| Rerank the union | Merge candidates, let a cross-encoder decide | Best quality; extra latency |

**Practical setup for DocPilot:** retrieve top 30 from each method in parallel, fuse with RRF, then rerank the top 30 fused candidates down to 5.

**Tokenisation for BM25 matters:** keep codes like `E-4012` and `NW-10342` as single tokens (custom analysers), and handle case and stemming consistently.

## 3. Worked Example
Implement BM25 and RRF in plain Python and fix the "E-4012" query from the previous topic.

```python
import math
import re
from collections import Counter

chunks = {
    "vpn-guide#0": "VPN certificates are valid for 365 days and are issued per device",
    "vpn-guide#1": "Renewal: open the IT portal and renew your VPN certificate",
    "vpn-guide#2": "If renewal fails with error E-4012 restart the GlobalConnect client",
    "it-net#7": "Wi-Fi drops: switch the VPN client to TCP mode",
}

def tokens(text):
    return re.findall(r"[a-z0-9]+(?:-[0-9]+)?", text.lower())

docs = {cid: tokens(t) for cid, t in chunks.items()}
avg_len = sum(len(d) for d in docs.values()) / len(docs)
df = Counter(term for d in docs.values() for term in set(d))

def bm25(query, k1=1.5, b=0.75):
    scores = {}
    for cid, d in docs.items():
        tf = Counter(d)
        s = 0.0
        for term in tokens(query):
            if term not in tf:
                continue
            idf = math.log(1 + (len(docs) - df[term] + 0.5) / (df[term] + 0.5))
            s += idf * tf[term] * (k1 + 1) / (tf[term] + k1 * (1 - b + b * len(d) / avg_len))
        scores[cid] = s
    return sorted(scores, key=lambda c: -scores[c])

def rrf(*rankings, k=60):
    fused = Counter()
    for ranking in rankings:
        for rank, cid in enumerate(ranking, start=1):
            fused[cid] += 1 / (k + rank)
    return [cid for cid, _ in fused.most_common()]

query = "error E-4012 when renewing"
dense = ["vpn-guide#1", "vpn-guide#0", "it-net#7", "vpn-guide#2"]  # from the vector search
keyword = bm25(query)
print("bm25: ", keyword)
print("dense:", dense)
print("rrf:  ", rrf(dense, keyword))
```

Output:
```text
bm25:  ['vpn-guide#2', 'vpn-guide#0', 'vpn-guide#1', 'it-net#7']
dense: ['vpn-guide#1', 'vpn-guide#0', 'it-net#7', 'vpn-guide#2']
rrf:   ['vpn-guide#1', 'vpn-guide#0', 'vpn-guide#2', 'it-net#7']
```

BM25 puts the E-4012 chunk first because "e-4012" is a rare, exact term. After fusion it rises from rank 4 (dense) to rank 3, so it now makes a top-3 context that dense search alone missed. The three fused scores are very close (about 0.0323, 0.0323 and 0.0320): RRF rewards being decent on both lists, and a reranker (next topic) makes the final call, which here should put the E-4012 chunk first.

## 4. Pitfalls
- **Default tokenisers that split codes.** `E-4012` split into `e` and `4012` loses its rarity; customise the analyser.
- **Blending raw scores.** BM25 and cosine scores have different scales; use RRF or normalise.
- **Running searches sequentially.** Run keyword and vector retrieval in parallel to save latency.
- **Assuming hybrid always helps.** Measure recall@k on your labelled set; tune the candidate counts per method.
- **Forgetting ACL filters on the keyword side.** Both retrievers need the same permission filters.

## 5. Try It
1. Compute the RRF score of `vpn-guide#2` (dense rank 4, BM25 rank 1) with k = 60.
2. Which DocPilot queries benefit most from BM25?

<details><summary>Answer</summary>

1. 1/(60+4) + 1/(60+1) = 0.015625 + 0.016393 ≈ 0.0320.
2. Queries with exact identifiers: error codes, ticket numbers, product and hostnames, policy numbers and acronyms.
</details>

## 6. Recall
Q: What three ideas make up BM25?
A: Inverse document frequency for rare terms, saturating term frequency, and document length normalisation.

Q: What is the reciprocal rank fusion formula?
A: Each document's score is the sum over result lists of 1 divided by (k + its rank), commonly with k = 60.

Q: Why is RRF a robust default for hybrid search?
A: It uses ranks only, so it doesn't require calibrating different score scales.

Q: Why must BM25 tokenisation preserve codes like E-4012?
A: Splitting them destroys the rare exact term that gives BM25 its advantage.

@@ 3 | TOPIC | Reranking with cross-encoders | Re-scoring candidates with a model that reads query and passage together | SHOULD
# Reranking with cross-encoders

## 1. In Simple Words
**Analogy: CV screening, then interviews.** A recruiter skims 500 CVs quickly by keywords and picks 30 (fast, rough). Then a hiring manager interviews those 30 properly, reading each against the exact job (slow, precise), and picks the best 5.

| Hiring | Retrieval |
|---|---|
| CV skim | First-stage retrieval (vectors, BM25) |
| Shortlist of 30 | Candidate set |
| Interview against the job | Cross-encoder scoring of (query, chunk) pairs |
| Final 5 | Context sent to the LLM |

A reranker is a model that reads the query and a candidate chunk together and outputs a relevance score. It is much more accurate than vector similarity, but too slow to run over the whole corpus, so it re-scores a shortlist.

## 2. How It Works
**Bi-encoder vs cross-encoder:**

| | Bi-encoder (embeddings) | Cross-encoder (reranker) |
|---|---|---|
| Input | Query and chunk encoded separately | Query and chunk encoded together |
| Precompute chunk side | Yes, at ingestion | No, scored per query |
| Speed | Very fast (vector search) | Slower (one model pass per pair) |
| Accuracy | Good | Better: sees word-level interactions |
| Use | First stage over millions | Second stage over 20 to 100 candidates |

**Options (verify current versions):** open models such as `cross-encoder/ms-marco-MiniLM-L-6-v2` or BGE rerankers via `sentence-transformers`; hosted rerank APIs (Cohere, Voyage); or an LLM asked to score relevance (accurate but expensive and slower).

**Pipeline:** hybrid retrieval → top 30 to 50 → rerank → keep top 3 to 8, or keep all above a calibrated score threshold → prompt.

**Benefits:** better precision in the context, fewer tokens per request (you can send 4 chunks instead of 10), and reranker scores are more reliable for "no good answer found" thresholds than raw cosine scores.

**Costs:** added latency (tens to hundreds of milliseconds depending on model, hardware and candidate count), and GPU or API cost. Batch all pairs in one call.

## 3. Worked Example
DocPilot reranks fused candidates with an open cross-encoder.

```python
from sentence_transformers import CrossEncoder

reranker = CrossEncoder("cross-encoder/ms-marco-MiniLM-L-6-v2")

def rerank(query: str, candidates: list[dict], keep: int = 4, min_score: float | None = None) -> list[dict]:
    pairs = [(query, c["text"]) for c in candidates]
    scores = reranker.predict(pairs, batch_size=32)
    ranked = sorted(zip(candidates, scores), key=lambda cs: -cs[1])
    kept = [dict(c, rerank_score=float(s)) for c, s in ranked
            if min_score is None or s >= min_score]
    return kept[:keep]

candidates = [
    {"id": "vpn-guide#1", "text": "VPN Certificates > Renewal: open the IT portal and renew your certificate."},
    {"id": "vpn-guide#2", "text": "VPN Certificates > Renewal: if renewal fails with error E-4012, restart GlobalConnect."},
    {"id": "vpn-guide#0", "text": "VPN Certificates: certificates are valid for 365 days."},
    {"id": "it-net#7", "text": "Wi-Fi drops: switch the VPN client to TCP mode."},
]
for c in rerank("error E-4012 when renewing", candidates, keep=2):
    print(c["id"], round(c["rerank_score"], 2))
```

Expected result: `vpn-guide#2` first, since it is the only candidate that mentions the error code and failure, followed by `vpn-guide#1`. The exact scores depend on the model version (this model outputs unbounded logits, not probabilities), so calibrate `min_score` on labelled data rather than copying a number.

## 4. Pitfalls
- **Reranking the whole corpus.** Cross-encoders score pairs one at a time; use them on a shortlist.
- **Copying thresholds between models.** Score scales differ; calibrate per model.
- **Ignoring latency.** Measure p95 with your candidate count; reduce candidates or use a smaller model if needed.
- **Reranking without first-stage recall.** A reranker can only reorder what retrieval found; fix recall first.
- **Truncation.** Rerankers have input limits; very long chunks get cut, so keep chunks reasonably sized.

## 5. Try It
1. DocPilot retrieves 40 candidates and reranks them on CPU at about 4 ms per pair, batched. Roughly how much latency does reranking add, and how could you reduce it?
2. Why can reranking reduce token cost?

<details><summary>Answer</summary>

1. About 160 ms. Reduce candidates (for example to 20 after RRF), use a smaller reranker, run on a GPU, or use a hosted rerank API.
2. Better ordering means the top 3 to 4 chunks usually contain the answer, so you can send fewer chunks than you would without reranking.
</details>

## 6. Recall
Q: What is the difference between a bi-encoder and a cross-encoder?
A: A bi-encoder embeds query and chunk separately for fast vector search; a cross-encoder reads them together for a more accurate but slower relevance score.

Q: Where does a reranker sit in the RAG pipeline?
A: After first-stage retrieval, re-scoring a shortlist of 20 to 100 candidates before the top few go to the LLM.

Q: Why are reranker scores better for "no answer found" thresholds?
A: They measure query-passage relevance more directly and reliably than raw embedding similarity.

Q: Can a reranker fix poor first-stage recall?
A: No; it can only reorder candidates that retrieval already found.

@@ 3 | TOPIC | Query rewriting, expansion and HyDE | Improving the search query: standalone rewrites, multi-query and hypothetical answers | SHOULD
# Query rewriting, expansion and HyDE

## 1. In Simple Words
**Analogy: a reference librarian rephrasing your question.** You say "that thing for the VPN that ran out". The librarian asks themselves "they mean the VPN certificate expiry", searches for that, and also tries "certificate renewal". Sometimes they even imagine what the answer page would look like and look for pages like it.

| Librarian | Query processing |
|---|---|
| Rephrasing your vague question | Query rewriting |
| Trying several phrasings | Multi-query expansion |
| Expanding "VPN cert" to "VPN certificate" | Synonym and acronym expansion |
| Imagining the answer page | HyDE (hypothetical document embeddings) |

Users write short, vague or context-dependent questions. Rewriting the query before retrieval turns them into searches that match how the docs are written.

## 2. How It Works
**Techniques:**

| Technique | How | Helps when |
|---|---|---|
| Standalone rewrite | LLM turns a follow-up into a self-contained question using chat history | Multi-turn chat ("what about Dhaka?") |
| Acronym/synonym expansion | Glossary lookup in code, or LLM expansion | Internal jargon (GC = GlobalConnect) |
| Multi-query | LLM generates 3 to 5 phrasings; retrieve for each; fuse with RRF | Ambiguous or broad questions |
| Decomposition | Split a compound question into sub-questions | "Compare leave policy for London and Dhaka" |
| HyDE | LLM writes a hypothetical answer; embed that and search | Short queries whose wording differs from docs |
| Metadata extraction | LLM or rules extract filters (office=Dhaka, dept=HR) | Questions naming offices, dates, products |

**HyDE idea:** a question ("vpn cert expired?") and its answer passage look different in embedding space. A hypothetical answer ("To renew an expired VPN certificate, open the IT portal...") looks like the real doc, so it lands nearer to it. The hypothetical text is used only for search, never shown to the user, because it may be wrong.

**Cost control:** use a small fast model; skip rewriting for first-turn, already-specific questions; cache rewrites; run multi-query retrievals in parallel.

**Keep the original query too.** Retrieve with both original and rewritten queries and fuse, so a bad rewrite can't completely derail retrieval.

## 3. Worked Example
A glossary expansion in code plus an LLM rewrite step that returns structured output.

```python
import re

GLOSSARY = {"gc": "GlobalConnect", "vpn": "VPN", "cert": "certificate", "pto": "paid time off"}

def expand(query: str) -> str:
    def repl(match: re.Match) -> str:
        word = match.group(0)
        full = GLOSSARY.get(word.lower())
        return f"{word} ({full})" if full and full.lower() != word.lower() else word
    return re.sub(r"[A-Za-z]+", repl, query)

print(expand("gc keeps asking for my cert"))
print(expand("how much PTO do I have"))
```

Output:
```text
gc (GlobalConnect) keeps asking for my cert (certificate)
how much PTO (paid time off) do I have
```

Then a small model produces a standalone query, sub-queries and a HyDE passage in one structured call (verify current version for model ID):

```python
import anthropic

client = anthropic.Anthropic()
REWRITE_TOOL = {
    "name": "search_plan",
    "description": "Plan document searches for an employee question.",
    "input_schema": {
        "type": "object",
        "properties": {
            "standalone_query": {"type": "string"},
            "sub_queries": {"type": "array", "items": {"type": "string"}, "maxItems": 3},
            "hypothetical_answer": {"type": "string", "description": "2-3 sentences, for search only"},
            "office": {"type": ["string", "null"], "enum": ["London", "Dhaka", "Rotterdam", None]},
        },
        "required": ["standalone_query", "sub_queries", "hypothetical_answer", "office"],
    },
}

def plan_search(history: list[str], question: str) -> dict:
    response = client.messages.create(
        model="claude-haiku-5-5",
        max_tokens=400,
        tools=[REWRITE_TOOL],
        tool_choice={"type": "tool", "name": "search_plan"},
        messages=[{"role": "user", "content": "Conversation:\n" + "\n".join(history)
                   + f"\n\nLatest question: {expand(question)}"}],
    )
    return next(b.input for b in response.content if b.type == "tool_use")
```

For history "User: How do I get a parking permit in London?" and the question "what about Dhaka?", the plan would contain `standalone_query` = "How do I get a parking permit at the Dhaka office?" and `office` = "Dhaka", which becomes a metadata filter. Retrieval then runs for the original query, the standalone query and the HyDE passage, and fuses results with RRF.

## 4. Pitfalls
- **Rewriting every query with a large model.** It adds latency and cost; use a small model and skip when unnecessary.
- **Dropping the original query.** A bad rewrite then ruins retrieval; fuse original and rewritten results.
- **Showing HyDE text to users.** It's a guess for search purposes only.
- **Letting the rewrite invent filters.** Constrain extracted filters with enums and validate them.
- **Not evaluating.** Measure recall@k with and without rewriting on multi-turn and short queries.

## 5. Try It
1. Add "sso" → "single sign-on" to the glossary and expand "sso broken after password change".
2. When might HyDE hurt retrieval?

<details><summary>Answer</summary>

1. `sso (single sign-on) broken after password change`.
2. When the model's hypothetical answer is confidently wrong or about a different topic (for example, describing a generic VPN product instead of Northwind's), pulling retrieval towards the wrong docs. Fusing with the original query limits the damage.
</details>

## 6. Recall
Q: Why rewrite follow-up questions before retrieval?
A: Follow-ups depend on earlier turns, so they lack the words needed to find relevant docs.

Q: What is HyDE?
A: Generating a hypothetical answer with an LLM and searching with its embedding, because it resembles real answer passages.

Q: What is multi-query retrieval?
A: Generating several phrasings of the question, retrieving for each, and fusing the results.

Q: Why keep the original query alongside rewrites?
A: So a poor rewrite can't completely derail retrieval; results are fused.

@@ 2 | MODULE | Generation | Grounded prompts with citations, and debugging RAG failures | MUST
# Generation

With good chunks in hand, the final step is to make the model answer **from** them, say so when they don't contain the answer, and show which chunk supports each claim. The first topic builds DocPilot's grounded answer prompt and citation format, including validation in code.

The second topic is the one you will return to most often in production: a systematic method for **debugging RAG failures**. When a user reports a bad answer, you trace it stage by stage (was the content ingested, chunked well, retrieved, ranked, included, and used faithfully?) instead of guessing and tweaking prompts.

@@ 3 | TOPIC | Grounded answer prompts and citations | Making the model answer only from context, abstain when needed and cite sources | MUST
# Grounded answer prompts and citations

## 1. In Simple Words
**Analogy: a lawyer's brief with exhibits.** A good brief makes claims and cites the exhibit for each one: "The contract was signed on 3 May (Exhibit B)." If no exhibit supports a point, the lawyer leaves it out. The judge can check every citation.

| Lawyer's brief | Grounded answer |
|---|---|
| Exhibits | Retrieved chunks with IDs |
| Claim plus exhibit reference | Sentence plus [chunk-id] citation |
| Leaving out unsupported points | Answering only from context |
| "We have no evidence on this" | Abstaining ("I couldn't find this") |
| Judge checking citations | Code validating citation IDs; users clicking sources |

A grounded prompt tells the model to answer only from provided documents, cite them, and abstain when they don't contain the answer. Code then checks the citations.

## 2. How It Works
**Grounding instructions that work:**
1. "Answer using only the information in `<docs>`."
2. "After each sentence that uses a document, cite its id in square brackets."
3. "If the documents don't contain the answer, say exactly: `I couldn't find this in Northwind's docs.` Then suggest the IT service desk."
4. "If documents conflict, prefer the most recently updated and mention the conflict."
5. "Do not use outside knowledge for Northwind-specific facts (names, numbers, procedures)."

**Order:** documents first, then the question, then the instructions repeated briefly at the end for long contexts.

**Citation formats:**

| Format | Pros | Cons |
|---|---|---|
| Inline IDs `[vpn-guide#2]` | Simple; easy to validate with regex | Model may cite the wrong chunk |
| Structured output: `{answer, citations: [{id, quote}]}` | Quotes can be verified as exact substrings | More tokens; more parsing |
| Provider citation features | The API returns exact cited spans of supplied documents (verify current version) | Provider-specific |

**Validation in code:**
- Every cited ID must be one you sent.
- Every quote (if requested) must appear verbatim in the cited chunk.
- Answers without citations, other than the abstain message, are suspicious.
- Map IDs to titles and URLs for the UI.

**Answer quality touches:** keep it concise; use numbered steps for procedures; show the source list below the answer; include the doc's updated date so users can judge freshness.

## 3. Worked Example
DocPilot asks for structured output with quotes, then verifies them.

```python
answer = {
    "answer": "Restart the GlobalConnect client and try again [vpn-guide#2]. "
              "If it still fails, open a ticket with the IT service desk [vpn-guide#2].",
    "citations": [
        {"id": "vpn-guide#2", "quote": "restart the GlobalConnect client and try again"},
        {"id": "vpn-guide#2", "quote": "open a ticket with the IT service desk"},
        {"id": "vpn-guide#1", "quote": "renewal takes up to 24 hours"},
    ],
}
sent = {
    "vpn-guide#1": "Open the IT portal and go to Security > Certificates > Renew.",
    "vpn-guide#2": "If renewal fails with error E-4012, restart the GlobalConnect client and try again. "
                   "If it still fails, open a ticket with the IT service desk.",
}

def verify(answer: dict, sent: dict) -> list[str]:
    problems = []
    for c in answer["citations"]:
        if c["id"] not in sent:
            problems.append(f"unknown id {c['id']}")
        elif c["quote"].lower() not in sent[c["id"]].lower():
            problems.append(f"quote not found in {c['id']}: {c['quote']!r}")
    if not answer["citations"] and "couldn't find" not in answer["answer"]:
        problems.append("no citations")
    return problems

print(verify(answer, sent) or "all citations verified")
```

Output:
```text
["quote not found in vpn-guide#1: 'renewal takes up to 24 hours'"]
```

The third citation quotes text that isn't in the chunk: a fabricated supporting quote. DocPilot drops that citation and logs the event for evals; if a sentence in the answer depends only on a failed citation, the answer is regenerated or flagged.

## 4. Pitfalls
- **No abstain instruction.** The model fills gaps with general knowledge that may be wrong for Northwind.
- **Trusting citation IDs without checking.** Verify IDs and, ideally, quotes.
- **Context dumping.** Twenty loosely relevant chunks invite mixing facts from the wrong doc; send fewer, better chunks.
- **Hiding conflicts.** Old and new policy versions both retrieved? Prefer the newer and say so, or filter outdated docs at ingestion.
- **Long walls of text.** Procedures as numbered steps, with sources listed beneath.

## 5. Try It
1. Extend `verify` to flag answers that cite more than 4 distinct chunks.
2. Write the exact abstain sentence and one follow-up suggestion for DocPilot.

<details><summary>Answer</summary>

1. Add `if len({c["id"] for c in answer["citations"]}) > 4: problems.append("too many sources")`.
2. "I couldn't find this in Northwind's docs. You can raise a request with the IT service desk at it-help.northwind.example." (Use your real service-desk link.)
</details>

## 6. Recall
Q: What three behaviours should a grounded RAG prompt require?
A: Answer only from the provided documents, cite document IDs, and abstain with a fixed message when the answer isn't there.

Q: Why ask for quotes in citations?
A: Code can check that each quote appears verbatim in the cited chunk, catching fabricated support.

Q: How should conflicting documents be handled?
A: Prefer the most recently updated source and mention the conflict, or remove outdated docs at ingestion.

Q: Why is sending fewer, better chunks often better than many?
A: Less noise means less chance of mixing facts from the wrong document, plus lower cost.

@@ 3 | TOPIC | RAG failure modes and debugging | Tracing a bad answer through ingestion, retrieval, ranking and generation | MUST
# RAG failure modes and debugging

## 1. In Simple Words
**Analogy: tracing a lost parcel.** When a parcel doesn't arrive, you don't blame the delivery driver first. You check: was it shipped, was it labelled correctly, did it reach the depot, was it loaded on the right van, was it delivered to the right door? The tracking log shows exactly where it went wrong.

| Lost parcel | Bad RAG answer |
|---|---|
| Never shipped | Content not ingested |
| Wrong label | Bad chunking or metadata |
| Didn't reach the depot | Not retrieved |
| Wrong van | Retrieved but ranked out of the context |
| Wrong door | In context, but the model ignored or misread it |
| Tracking log | Per-request trace of every stage |

Debug RAG stage by stage, starting from the data, using logged traces. Most failures sit upstream of the model.

## 2. How It Works
**Failure taxonomy:**

| # | Stage | Symptom | Check | Typical fix |
|---|---|---|---|---|
| 1 | Missing content | Answer not in any doc | Search the source system | Write the doc; or abstain correctly |
| 2 | Ingestion | Content exists but text is garbled or absent | Look at the stored chunk text | Fix parser, PDF/table handling |
| 3 | Chunking | Answer split across chunks; chunk lacks context | Read neighbouring chunks | Structure-aware chunking, headers, parent-child |
| 4 | Retrieval miss | Right chunk not in top 50 | Search the index with the query; check filters | Hybrid search, query rewriting, better embeddings |
| 5 | Ranking | Right chunk at rank 15, context k = 5 | Inspect fused and reranked lists | Reranker, tune k |
| 6 | Permission/filter | Chunk excluded by filters | Check user groups and chunk ACL | Fix ACL sync or filter logic |
| 7 | Generation: ignored context | Right chunk in prompt, answer wrong | Read the full prompt | Clearer grounding instructions, fewer distractors, stronger model |
| 8 | Generation: unfaithful | Answer adds facts not in docs | Compare answer to chunks | Abstain rule, citation checks, temperature |
| 9 | Stale content | Old version retrieved | Check `updated_at` | Delete superseded docs; prefer recent |

**Required trace per request (log it):** original and rewritten query, filters, candidate IDs with scores from each retriever, fused and reranked lists, final chunk IDs in the prompt, prompt version, model, answer, citations and validation result.

**Debugging routine for a reported bad answer:**
1. Find the expected source chunk ID (ask the reporter or search).
2. Walk the table from row 1 downwards; stop at the first stage that fails.
3. Add the question with its expected chunk to the eval set, so the fix is permanently tested.
4. Fix, re-run the eval set, ship.

## 3. Worked Example
An automatic stage locator: given a trace and the expected chunk, report where the failure occurred.

```python
def locate_failure(trace: dict, expected: str, index_ids: set[str]) -> str:
    if expected not in index_ids:
        return "1-2: not in index (missing content or ingestion)"
    if expected in trace["filtered_out"]:
        return "6: removed by permission or metadata filter"
    if expected not in trace["candidates"]:
        return "4: retrieval miss (not in candidates)"
    if expected not in trace["context_ids"]:
        rank = trace["reranked"].index(expected) + 1 if expected in trace["reranked"] else None
        return f"5: ranking (reranked position {rank}, context k={len(trace['context_ids'])})"
    if expected not in trace["cited_ids"]:
        return "7: in context but not used by the model"
    return "8 or OK: cited; check faithfulness of the wording"

index_ids = {"vpn-guide#0", "vpn-guide#1", "vpn-guide#2", "hr-leave#0", "it-assets#4"}
trace = {
    "filtered_out": set(),
    "candidates": ["vpn-guide#1", "vpn-guide#0", "it-assets#4", "vpn-guide#2"],
    "reranked": ["vpn-guide#1", "vpn-guide#0", "it-assets#4", "vpn-guide#2"],
    "context_ids": ["vpn-guide#1", "vpn-guide#0", "it-assets#4"],
    "cited_ids": ["vpn-guide#1"],
}
print(locate_failure(trace, "vpn-guide#2", index_ids))
print(locate_failure(trace, "vpn-guide#9", index_ids))
print(locate_failure(trace, "vpn-guide#0", index_ids))
```

Output:
```text
5: ranking (reranked position 4, context k=3)
1-2: not in index (missing content or ingestion)
7: in context but not used by the model
```

For the E-4012 question, the right chunk was retrieved but ranked fourth with only three chunks sent: a ranking problem, fixed by hybrid search and a reranker, not by prompt edits.

## 4. Pitfalls
- **Editing the prompt first.** Check data and retrieval before touching generation.
- **No traces.** Without per-stage logs you can only guess; log candidates, scores and final context IDs.
- **Fixing one question without a regression test.** Add each reported failure to the eval set.
- **Ignoring "correct abstentions".** If the docs truly don't cover it, "I couldn't find this" is the right answer; the fix is writing the doc.
- **Testing only with your own phrasing.** Use real user questions from logs.

## 5. Try It
1. Classify: the right chunk is in the prompt and cited, but the answer says "90 days" while the chunk says "365 days".
2. What would you log to distinguish failure 4 (retrieval miss) from failure 6 (filtered out)?

<details><summary>Answer</summary>

1. Failure 8: unfaithful generation. Fixes: stricter grounding prompt, quote-based citations with verification, number checks against cited text, lower temperature.
2. Log candidates before and after filtering (or the IDs removed by filters), plus the user's resolved groups, so you can see whether the chunk was found and then excluded.
</details>

## 6. Recall
Q: What is the first question to ask when debugging a bad RAG answer?
A: Is the correct content actually in the index, correctly extracted? Work downstream from there.

Q: What should a RAG request trace contain?
A: Original and rewritten queries, filters, candidates with scores, reranked list, final context IDs, prompt version, model, answer and citation checks.

Q: The right chunk ranks 6th but only 4 are sent. Which stage failed?
A: Ranking; fix with a reranker, hybrid search or a different context k.

Q: What should you do after fixing a reported failure?
A: Add the question and expected chunk to the eval set so the fix stays tested.
