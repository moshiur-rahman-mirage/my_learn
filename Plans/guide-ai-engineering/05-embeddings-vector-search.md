@@ 1 | MODULE | Phase 5 — Embeddings and Vector Search | Generating embeddings, nearest-neighbour search, pgvector, choosing a vector store, and filtering | MUST
# Phase 5: Embeddings and Vector Search

DocPilot cannot send all of Northwind's 4,000 doc pages with every question. It needs to find the handful of passages that matter, even when the user's words don't match the doc's words ("cert expired" versus "certificate renewal"). That is semantic search, and it runs on embeddings.

The first section turns text into vectors with an **embedding API** and explains how **nearest-neighbour search** scales from a brute-force loop to approximate indexes like HNSW. The second section is about storage: **pgvector** in the Postgres you already run, how to **choose a vector database** when Postgres is not enough, and **metadata filtering and multi-tenancy**, which is how DocPilot makes sure an employee never retrieves a document they are not allowed to see.

This phase is infrastructure; Phase 6 builds the full RAG pipeline on top of it.

@@ 2 | MODULE | Embeddings in practice | Calling embedding models and searching vectors efficiently | MUST
# Embeddings in practice

Phase 1 explained what an embedding is. This section is about producing and searching them in a real system. The first topic covers embedding APIs and local models: which inputs to send, batching, query versus document modes, normalisation, and why you must record the model version next to every vector.

The second topic covers search. A brute-force scan over every vector is exact and fine for tens of thousands of chunks. Beyond that, approximate nearest-neighbour (ANN) indexes such as HNSW and IVF trade a little recall for large speed-ups. You will measure that trade-off yourself with a small experiment.

@@ 3 | TOPIC | Generating embeddings with an API | Embedding providers, query versus document inputs, batching and storing model metadata | MUST
# Generating embeddings with an API

## 1. In Simple Words
**Analogy: a library's cataloguing machine.** Every new book goes through a machine that stamps it with coordinates on a giant "topic map". Visitors' questions go through the same machine, so the question lands near the books about it. Swap the machine for a new model and all the old stamps are meaningless; every book must be re-stamped.

| Library | Embeddings |
|---|---|
| Cataloguing machine | Embedding model |
| Coordinates stamped on a book | Document vector |
| Visitor's question stamped the same way | Query vector |
| Re-stamping after a machine upgrade | Re-embedding the corpus |
| Machine's model plate | Model name and version stored with each vector |

An embedding API takes text and returns a vector. You embed documents once at ingestion time and each query at search time, with the same model.

## 2. How It Works
**Provider options (verify current versions and dimensions):**

| Option | Example | Notes |
|---|---|---|
| Hosted API | Voyage AI (recommended by Anthropic, which does not offer its own embedding model), OpenAI `text-embedding-3-small/large`, Cohere, Google | No infrastructure; per-token pricing; data leaves your network |
| Open-weight local | `sentence-transformers` models (for example `all-MiniLM-L6-v2`, BGE, E5 families) | Free per call; needs CPU/GPU; data stays in-house |
| Cloud-managed | Bedrock, Vertex AI, Azure endpoints | Fits existing cloud contracts and data residency |

**Key parameters:**
- **Input type.** Many models embed queries and documents slightly differently (Voyage's `input_type="query"` / `"document"`, E5's `"query: "` / `"passage: "` prefixes). Use them; they improve retrieval.
- **Dimensions.** Typical sizes are 384 to 3,072. Some models allow choosing a smaller size to save storage.
- **Max input length.** Each model has a token limit per input; longer text is truncated, often silently. Chunk first (Phase 6).
- **Normalisation.** Many APIs return unit-length vectors; if not, normalise before storing if you'll use dot product.

**Production practices:**
1. **Batch** inputs (dozens to hundreds per request) for throughput; respect rate limits.
2. **Store metadata** with each vector: `embedding_model`, `model_version`, `dimensions`, `created_at`, and a hash of the source text.
3. **Skip unchanged text** by comparing content hashes, so re-ingestion only embeds what changed.
4. **Plan migrations:** to switch models, embed into a new column or index, backfill, evaluate, then cut over.
5. **Cache query embeddings** for repeated questions.

## 3. Worked Example
DocPilot's embedding step, written against a small interface so the provider can change. Two implementations: Voyage (hosted) and sentence-transformers (local).

```python
import hashlib
from dataclasses import dataclass
from typing import Protocol

class Embedder(Protocol):
    model: str
    def embed(self, texts: list[str], kind: str) -> list[list[float]]: ...

class VoyageEmbedder:
    def __init__(self, model: str = "voyage-3.5"):  # verify current model name
        import voyageai
        self.client = voyageai.Client()  # reads VOYAGE_API_KEY
        self.model = model

    def embed(self, texts: list[str], kind: str) -> list[list[float]]:
        result = self.client.embed(texts, model=self.model, input_type=kind)
        return result.embeddings

class LocalEmbedder:
    def __init__(self, model: str = "sentence-transformers/all-MiniLM-L6-v2"):
        from sentence_transformers import SentenceTransformer
        self.encoder = SentenceTransformer(model)
        self.model = model

    def embed(self, texts: list[str], kind: str) -> list[list[float]]:
        vectors = self.encoder.encode(texts, normalize_embeddings=True, batch_size=64)
        return vectors.tolist()

@dataclass
class EmbeddedChunk:
    chunk_id: str
    text_sha256: str
    model: str
    vector: list[float]

def embed_chunks(chunks: dict[str, str], embedder: Embedder, known_hashes: dict[str, str],
                 batch_size: int = 64) -> list[EmbeddedChunk]:
    todo = [(cid, text) for cid, text in chunks.items()
            if known_hashes.get(cid) != hashlib.sha256(text.encode()).hexdigest()]
    out: list[EmbeddedChunk] = []
    for start in range(0, len(todo), batch_size):
        batch = todo[start:start + batch_size]
        vectors = embedder.embed([text for _, text in batch], kind="document")
        for (cid, text), vec in zip(batch, vectors):
            out.append(EmbeddedChunk(cid, hashlib.sha256(text.encode()).hexdigest(), embedder.model, vec))
    return out
```

Usage: `embed_chunks(chunks, LocalEmbedder(), known_hashes={})` embeds everything the first time; on the nightly re-run, passing the stored hashes means only edited chunks are re-embedded. Queries use `embedder.embed([question], kind="query")[0]`. With `all-MiniLM-L6-v2` each vector has 384 dimensions.

## 4. Pitfalls
- **Different models for queries and documents.** Vectors must come from the same model (and the right query/document mode).
- **Silent truncation.** Inputs over the model's limit get cut; chunk text before embedding.
- **No model metadata.** Without it, a partial migration mixes incompatible vectors. Store model name and version per row.
- **Re-embedding everything nightly.** Hash content and embed only changes.
- **Sending sensitive docs to an external API without approval.** Check data policies; use a local or in-region model if required.

## 5. Try It
1. How much raw storage do 120,000 chunks need at 1,024 dimensions in float32?
2. Northwind switches from model A to model B. Outline a zero-downtime migration.

<details><summary>Answer</summary>

1. 120,000 × 1,024 × 4 bytes ≈ 491 MB, plus index overhead.
2. Add a new vector column or index for model B, backfill embeddings in batches, run retrieval evals on B, switch queries to B behind a flag, monitor, then drop A.
</details>

## 6. Recall
Q: Why use separate query and document input types when a model supports them?
A: The model was trained to embed them slightly differently, which improves retrieval quality.

Q: What metadata should be stored with each vector?
A: The embedding model name and version, dimensions, creation time and a hash of the source text.

Q: What happens when text exceeds an embedding model's input limit?
A: It is usually truncated, often silently, so the end of the text isn't represented.

Q: Does Anthropic offer its own embedding model?
A: No; Anthropic points users to third-party embedding providers such as Voyage AI.

@@ 3 | TOPIC | Nearest-neighbour search: brute force to HNSW and IVF | Exact versus approximate search, index types and the recall-speed trade-off | MUST
# Nearest-neighbour search: brute force to HNSW and IVF

## 1. In Simple Words
**Analogy: finding the nearest coffee shop.** Brute force means measuring the distance to every coffee shop in the country: exact but slow. IVF means first picking the few nearest neighbourhoods, then checking only shops there. HNSW is like a road network with motorways, main roads and side streets: you take the motorway close to your area, then smaller roads until you arrive.

| Coffee shops | Vector search |
|---|---|
| Measuring every shop | Brute-force (flat) search |
| Neighbourhoods | IVF clusters (lists) |
| How many neighbourhoods to check | `nprobe` / `probes` |
| Motorway, main road, side street | HNSW graph layers |
| Missing a shop just over the border | Lower recall from approximation |

Nearest-neighbour search finds the k vectors most similar to a query. Exact search compares against everything; approximate (ANN) indexes skip most comparisons and occasionally miss a true neighbour.

## 2. How It Works
**Brute force (flat):** compute similarity with every vector, keep the top k. Cost grows linearly with corpus size. With optimised maths libraries it is fast enough up to roughly tens or hundreds of thousands of vectors, and always 100% accurate.

**IVF (inverted file):**
1. Cluster vectors into `lists` groups with k-means; each cluster has a centroid.
2. At query time, find the `nprobe` closest centroids and search only those clusters.
3. More probes → higher recall, slower queries. Needs training data to build clusters; rebuild if data shifts a lot.

**HNSW (hierarchical navigable small world):**
1. Build a layered graph: each vector links to its near neighbours; upper layers are sparse "express" links.
2. Search starts at the top layer, greedily moves towards the query, then descends.
3. Parameters: `M` (links per node), `ef_construction` (build quality), `ef_search` (query breadth). Higher values → better recall, more memory or time.
4. Excellent recall/speed; higher memory use and slower builds than IVF.

**Comparison:**

| Index | Recall | Query speed | Memory | Build | Updates |
|---|---|---|---|---|---|
| Flat | 100% | Slow at scale | Low | None | Trivial |
| IVF | Tunable (probes) | Fast | Low | Needs training | OK; quality drifts |
| HNSW | High, tunable (ef) | Very fast | Higher | Slower | Good |
| Quantised (PQ, binary) | Lower | Very fast | Very low | Training | Varies |

**Recall@k for ANN** = overlap between the ANN top-k and the exact top-k. Measure it on your data when tuning.

**Rule of thumb for DocPilot-sized corpora** (tens of thousands of chunks): HNSW with default parameters, or even flat search, is fine. Index tuning matters at millions of vectors.

## 3. Worked Example
Compare brute force with a simple IVF on 5,000 random 32-dimensional vectors, measuring recall@10 and comparisons per query.

```python
import math
import random

rng = random.Random(0)
DIM, N, K = 32, 5_000, 10

def unit(v):
    n = math.sqrt(sum(x * x for x in v))
    return [x / n for x in v]

def dot(a, b):
    return sum(x * y for x, y in zip(a, b))

data = [unit([rng.gauss(0, 1) for _ in range(DIM)]) for _ in range(N)]
queries = [unit([rng.gauss(0, 1) for _ in range(DIM)]) for _ in range(20)]

def exact_top_k(q):
    return set(sorted(range(N), key=lambda i: -dot(q, data[i]))[:K])

# IVF with 50 lists: centroids sampled from data, one pass of assignment (no k-means refinement)
centroids = [data[i] for i in rng.sample(range(N), 50)]
lists = {c: [] for c in range(50)}
for i, v in enumerate(data):
    lists[max(range(50), key=lambda c: dot(v, centroids[c]))].append(i)

def ivf_top_k(q, nprobe):
    probe = sorted(range(50), key=lambda c: -dot(q, centroids[c]))[:nprobe]
    candidates = [i for c in probe for i in lists[c]]
    top = sorted(candidates, key=lambda i: -dot(q, data[i]))[:K]
    return set(top), len(candidates)

truth = [exact_top_k(q) for q in queries]
for nprobe in (1, 5, 15):
    recalls, scanned = [], []
    for q, t in zip(queries, truth):
        found, n = ivf_top_k(q, nprobe)
        recalls.append(len(found & t) / K)
        scanned.append(n)
    print(f"nprobe={nprobe:2d} recall@10={sum(recalls) / len(recalls):.2f} "
          f"vectors scanned={sum(scanned) / len(scanned):.0f} of {N}")
```

Output:
```text
nprobe= 1 recall@10=0.15 vectors scanned=103 of 5000
nprobe= 5 recall@10=0.42 vectors scanned=501 of 5000
nprobe=15 recall@10=0.73 vectors scanned=1502 of 5000
```

The pattern is the point: scanning about 30% of the vectors recovers nearly three quarters of the true neighbours, and more probes buy more recall. Random high-dimensional vectors are a worst case with no cluster structure; real embeddings cluster by topic, so IVF and HNSW reach much higher recall for the same work.

## 4. Pitfalls
- **Using ANN before you need it.** For small corpora, exact search is simpler and perfectly accurate.
- **Never measuring recall.** Default parameters can silently miss relevant chunks; compare against brute force on a sample.
- **Building IVF on too little data.** Clusters trained on an early, small corpus fit poorly later; rebuild as data grows.
- **Ignoring memory.** HNSW graphs add substantial memory over raw vectors; size the server accordingly.
- **Mismatched distance metric** between index and query (cosine vs L2 vs inner product).

## 5. Try It
1. Run the script with `nprobe=50`. What recall do you get, and why?
2. DocPilot has 60,000 chunks. Which index would you start with?

<details><summary>Answer</summary>

1. Recall 1.00, because probing all 50 lists scans every vector: it becomes brute force.
2. HNSW with default parameters (or flat search if latency is acceptable). At 60,000 vectors either is fast; HNSW leaves headroom for growth.
</details>

## 6. Recall
Q: What is the trade-off in approximate nearest-neighbour search?
A: It skips most comparisons for speed, at the cost of occasionally missing true nearest neighbours (lower recall).

Q: How does IVF search work?
A: It clusters vectors, then at query time searches only the clusters whose centroids are closest to the query.

Q: What does HNSW's `ef_search` control?
A: How many candidates the search explores; higher values improve recall at the cost of speed.

Q: How do you measure ANN quality?
A: Recall@k: the overlap between the ANN results and exact brute-force results for the same queries.

@@ 2 | MODULE | Vector stores | pgvector, choosing a vector database, and metadata filtering with access control | MUST
# Vector stores

Vectors need a home with the usual database duties: durability, indexing, backups, filtering, access control and monitoring. As a backend engineer, your strongest option is often the database you already run: Postgres with the **pgvector** extension stores vectors next to relational data and lets you join, filter and transact.

This section shows pgvector in practice, then compares it with dedicated **vector databases** and search engines so you can choose with clear criteria. It ends with the topic that most often causes real incidents: **metadata filtering and multi-tenancy**, which ensures retrieval respects permissions and still returns enough results.

@@ 3 | TOPIC | pgvector in Postgres | Vector columns, distance operators, HNSW indexes and queries from Python | MUST
# pgvector in Postgres

## 1. In Simple Words
**Analogy: adding a GPS column to your address book.** Your address book already holds names, phone numbers and groups. Add a GPS coordinate column, and you can ask "who lives near this spot, in the 'work' group?" in one lookup, without a separate map app to keep in sync.

| Address book | pgvector |
|---|---|
| Existing columns | Your relational data (doc ID, title, department, ACLs) |
| GPS column | `vector(n)` column |
| "Near this spot" | Distance operator `<=>`, `<->` or `<#>` |
| Index on the GPS column | HNSW or IVFFlat index |
| "...in the work group" | Ordinary `WHERE` clauses |

pgvector is a Postgres extension that adds a vector type, distance operators and ANN indexes. You get vector search with transactions, joins, backups and SQL you already know.

## 2. How It Works
**Setup:** `CREATE EXTENSION IF NOT EXISTS vector;` (managed services such as RDS, Cloud SQL and Azure Postgres support it; check the available pgvector version).

**Distance operators:**

| Operator | Metric | Use with index ops class |
|---|---|---|
| `<->` | L2 (Euclidean) distance | `vector_l2_ops` |
| `<=>` | Cosine distance (1 - cosine similarity) | `vector_cosine_ops` |
| `<#>` | Negative inner product | `vector_ip_ops` |

Order by the operator **ascending** (smaller distance = more similar) and use `LIMIT k`; that pattern lets the planner use the index.

**Indexes:**
- **HNSW:** `CREATE INDEX ... USING hnsw (embedding vector_cosine_ops) WITH (m = 16, ef_construction = 64);` Query-time breadth: `SET hnsw.ef_search = 100;`
- **IVFFlat:** `USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);` and `SET ivfflat.probes = 10;`. Build after loading data.
- Types for large or compressed vectors (`halfvec`, `sparsevec`, binary quantisation) exist in newer releases (verify current version).

**Filtering:** combine `WHERE` with vector ordering. With very selective filters, an ANN index may return too few rows after filtering; newer pgvector versions offer iterative index scans to keep searching (verify current version), or you can rely on a B-tree filter plus exact ordering for small subsets.

**Operations:** HNSW builds can be memory-hungry (`maintenance_work_mem`); use `CREATE INDEX CONCURRENTLY` on live tables; `VACUUM` and `ANALYZE` as usual.

## 3. Worked Example
DocPilot's chunk table and a filtered similarity query.

```sql
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE doc_chunks (
    id            bigserial PRIMARY KEY,
    doc_id        text        NOT NULL,
    chunk_no      int         NOT NULL,
    title         text        NOT NULL,
    department    text        NOT NULL,          -- IT, HR, Finance...
    allowed_groups text[]     NOT NULL,          -- e.g. {all-staff} or {hr-team}
    content       text        NOT NULL,
    content_sha256 text       NOT NULL,
    embedding_model text      NOT NULL,
    embedding     vector(384) NOT NULL,
    updated_at    timestamptz NOT NULL DEFAULT now(),
    UNIQUE (doc_id, chunk_no)
);

CREATE INDEX doc_chunks_embedding_hnsw
    ON doc_chunks USING hnsw (embedding vector_cosine_ops);
CREATE INDEX doc_chunks_groups_gin ON doc_chunks USING gin (allowed_groups);

-- Top 5 chunks the user may see; :groups is the user's groups, :qvec the query embedding
SELECT id, doc_id, title, 1 - (embedding <=> :qvec) AS cosine_similarity
FROM doc_chunks
WHERE allowed_groups && :groups
  AND embedding_model = 'all-MiniLM-L6-v2'
ORDER BY embedding <=> :qvec
LIMIT 5;
```

From Python with psycopg 3 and the `pgvector` adapter:

```python
import numpy as np
import psycopg
from pgvector.psycopg import register_vector

def search(conn: psycopg.Connection, query_vec: list[float], groups: list[str], k: int = 5):
    sql = """
        SELECT doc_id, title, 1 - (embedding <=> %(q)s) AS score
        FROM doc_chunks
        WHERE allowed_groups && %(groups)s AND embedding_model = %(model)s
        ORDER BY embedding <=> %(q)s
        LIMIT %(k)s
    """
    params = {"q": np.array(query_vec), "groups": groups, "model": "all-MiniLM-L6-v2", "k": k}
    with conn.cursor() as cur:
        cur.execute("SET LOCAL hnsw.ef_search = 100")
        cur.execute(sql, params)
        return cur.fetchall()

with psycopg.connect("postgresql://docpilot@localhost/docpilot") as conn:
    register_vector(conn)
    for row in search(conn, [0.0] * 383 + [1.0], ["all-staff", "it-team"]):
        print(row)
```

Each row comes back as `(doc_id, title, score)`, for example `('vpn-guide', 'Rotate your VPN certificate', 0.83)`. The `&&` (array overlap) filter enforces access in the same query as the similarity search, with no second system to keep in sync.

## 4. Pitfalls
- **Ordering by similarity descending** (`ORDER BY 1 - (a <=> b) DESC`). The index is used only when ordering by the distance operator ascending.
- **Operator and ops-class mismatch.** An index built with `vector_l2_ops` is not used for `<=>` queries.
- **Building IVFFlat on an empty table.** Lists are computed from existing data; build after loading.
- **Too-selective filters with ANN.** You may get fewer than k rows; raise `ef_search`, use iterative scans, or partition.
- **Forgetting dimension changes.** `vector(384)` rejects 1,024-dimension vectors; a model switch needs a new column.

## 5. Try It
1. Write the query for "top 3 HR chunks similar to :qvec updated in the last 90 days".
2. Why store `embedding_model` in every row if the column type already fixes the dimension?

<details><summary>Answer</summary>

1. `SELECT id, title FROM doc_chunks WHERE department = 'HR' AND updated_at > now() - interval '90 days' ORDER BY embedding <=> :qvec LIMIT 3;`
2. Two different models can share a dimension (both 384). The column type can't tell them apart; the metadata can, which protects migrations.
</details>

## 6. Recall
Q: Which pgvector operator gives cosine distance?
A: `<=>`, which returns 1 minus cosine similarity.

Q: How must a pgvector query be written to use an HNSW index?
A: ORDER BY the distance operator ascending with a LIMIT, using the operator that matches the index's ops class.

Q: What does `hnsw.ef_search` control?
A: The breadth of the HNSW search at query time; higher values improve recall but cost more time.

Q: Why is pgvector attractive for backend teams?
A: Vectors live next to relational data with SQL filtering, joins, transactions and existing backups and operations.

@@ 3 | TOPIC | Choosing a vector database | pgvector, dedicated vector databases and search engines compared by real criteria | SHOULD
# Choosing a vector database

## 1. In Simple Words
**Analogy: choosing where to store tools.** A homeowner keeps tools in the garage they already have. A carpenter with thousands of tools buys a dedicated workshop with racks. A hardware store needs a warehouse with a search catalogue. Each is right for its scale and needs.

| Tool storage | Vector store |
|---|---|
| Existing garage | pgvector in your current Postgres |
| Dedicated workshop | Purpose-built vector database (Qdrant, Weaviate, Milvus, Pinecone...) |
| Warehouse with catalogue search | Search engines with vector support (OpenSearch, Elasticsearch, Vespa) |
| Moving everything later | Migration cost: re-indexing and dual-writing |

Choose based on scale, filtering needs, hybrid search, operations and team skills, not hype. For most internal tools, the database you already operate is enough.

## 2. How It Works
**Categories:**

| Category | Examples | Strengths | Weaknesses |
|---|---|---|---|
| Relational + extension | Postgres + pgvector | One system; SQL joins, transactions, ACL filters; known ops | Tuning at very large scale; fewer search features |
| Purpose-built vector DB | Qdrant, Weaviate, Milvus, Pinecone (managed), Chroma (dev) | Fast ANN at scale, rich filtering, quantisation, managed options | Another system to run and secure; sync with source of truth |
| Search engine with vectors | OpenSearch, Elasticsearch, Vespa | Strong BM25 keyword search + vectors = hybrid search; facets | Heavier ops; JVM tuning; cost |
| In-process library | FAISS, hnswlib, LanceDB | Very fast, no server; great for batch jobs and prototypes | You build persistence, filtering and concurrency |

**Decision criteria:**
1. **Scale:** number of vectors now and in two years; queries per second; latency target.
2. **Filtering:** permission and metadata filters, and how well filtered ANN performs.
3. **Hybrid search:** do you need strong keyword (BM25) matching? (DocPilot does, for error codes.)
4. **Freshness:** how quickly new or edited docs must be searchable.
5. **Operations:** backups, high availability, monitoring, upgrades. Who's on call?
6. **Data governance:** where data lives, encryption, tenancy isolation, deletion guarantees.
7. **Cost:** managed pricing versus servers and engineering time.

**Rough guidance (verify for your workload):**
- Under a few million vectors, existing Postgres: start with pgvector.
- Heavy keyword + vector needs, existing Elastic/OpenSearch: use it.
- Hundreds of millions of vectors, high QPS, or a dedicated platform team: evaluate purpose-built options with a benchmark on your own data.

**Keep a seam:** wrap the store behind a `Retriever` interface (`search(query, filters, k)`), so a later switch touches one module.

## 3. Worked Example
DocPilot's requirements and a weighted scoring matrix (weights and scores are the team's judgement, not universal truths):

| Criterion | Weight | pgvector | Qdrant | OpenSearch |
|---|---|---|---|---|
| Fits scale (80k chunks, 20 QPS) | 3 | 5 | 5 | 5 |
| ACL filtering with SQL joins | 3 | 5 | 4 | 4 |
| Hybrid keyword + vector | 2 | 3 | 4 | 5 |
| Ops effort for this team | 3 | 5 | 3 | 2 |
| Cost | 1 | 5 | 4 | 3 |

```python
weights = {"scale": 3, "acl": 3, "hybrid": 2, "ops": 3, "cost": 1}
scores = {
    "pgvector":   {"scale": 5, "acl": 5, "hybrid": 3, "ops": 5, "cost": 5},
    "Qdrant":     {"scale": 5, "acl": 4, "hybrid": 4, "ops": 3, "cost": 4},
    "OpenSearch": {"scale": 5, "acl": 4, "hybrid": 5, "ops": 2, "cost": 3},
}
max_total = 5 * sum(weights.values())
for name, s in sorted(scores.items(), key=lambda kv: -sum(weights[c] * kv[1][c] for c in weights)):
    total = sum(weights[c] * s[c] for c in weights)
    print(f"{name:10s} {total}/{max_total}")
```

Output:
```text
pgvector   56/60
Qdrant     48/60
OpenSearch 46/60
```

DocPilot starts on pgvector, using Postgres full-text search for the keyword half of hybrid search (Phase 6). The team records an ADR noting the trigger to revisit: more than 5 million chunks or p95 retrieval latency above 150 ms.

## 4. Pitfalls
- **Picking by benchmark charts.** Vendor benchmarks rarely match your filters, data and hardware; test your own workload.
- **Adding a system you can't operate.** Another stateful service means backups, upgrades and on-call.
- **Forgetting the source of truth.** A vector DB is usually a derived index; you must be able to rebuild it from the document store.
- **Ignoring deletion.** When a doc is removed or access is revoked, its vectors must disappear promptly everywhere.
- **No abstraction seam.** Direct calls to one vendor's SDK across the codebase make switching expensive.

## 5. Try It
1. Change the weight of "hybrid" to 5. Does the ranking change?
2. List three events that should trigger re-evaluating DocPilot's choice.

<details><summary>Answer</summary>

1. pgvector: 56 + 3 × 3 = 65; Qdrant: 48 + 4 × 3 = 60; OpenSearch: 46 + 5 × 3 = 61 (out of 75). pgvector still leads; OpenSearch moves to second.
2. Corpus growth past the scale threshold, latency targets missed after tuning, or a requirement such as multilingual keyword search or customer-facing scale that changes the criteria.
</details>

## 6. Recall
Q: When is pgvector usually a good default?
A: When you already run Postgres and have up to a few million vectors, with a need for SQL filtering and joins.

Q: Why consider a search engine like OpenSearch for RAG?
A: It combines strong BM25 keyword search with vector search, which suits hybrid retrieval.

Q: Is a vector database usually the source of truth?
A: No; it is typically a derived index that must be rebuildable from the original documents.

Q: What design seam makes switching vector stores cheaper?
A: Wrapping retrieval behind a single interface, such as `search(query, filters, k)`.

@@ 3 | TOPIC | Metadata filtering and multi-tenancy | Enforcing permissions in retrieval, pre- versus post-filtering, and tenant isolation | MUST
# Metadata filtering and multi-tenancy

## 1. In Simple Words
**Analogy: a library with restricted shelves.** A good librarian checks your card before searching, and only looks on shelves you may access. A bad librarian searches everywhere, finds the ten best books, then removes the restricted ones, sometimes leaving you with two books, or accidentally reading a restricted title aloud.

| Library | Retrieval |
|---|---|
| Library card | User identity and groups |
| Restricted shelves | Documents with access-control lists (ACLs) |
| Checking the card first | Pre-filtering inside the search |
| Removing restricted books afterwards | Post-filtering |
| Separate branch libraries | Separate indexes or schemas per tenant |

Retrieval must only return chunks the user is allowed to see, and should still return enough relevant results. Filters belong inside the search, enforced by your server, never by the model.

## 2. How It Works
**Common metadata:** department, document type, language, product version, region, updated date, and access control (`allowed_groups`, `tenant_id`, sensitivity level).

**Filtering strategies:**

| Strategy | How | Risk |
|---|---|---|
| Pre-filter | Restrict candidates by metadata, then rank by similarity | With ANN, very selective filters can starve the index; needs engine support |
| Post-filter | Retrieve top N by similarity, then drop disallowed | Can return fewer than k, or zero; must over-fetch |
| Filtered ANN (in-index) | Engine applies filters during graph or list traversal | Best of both when supported; check performance with selective filters |
| Partitioning | Separate index or partition per tenant or sensitivity tier | Strong isolation; more objects to manage |

**Multi-tenancy models:**

| Model | Isolation | Cost and ops |
|---|---|---|
| Shared table with `tenant_id` filter (+ row-level security) | Logical | Cheapest; a bug in a filter can leak data |
| Schema or partition per tenant | Stronger | Moderate |
| Database or cluster per tenant | Strongest | Highest |

**Security rules for DocPilot:**
1. Resolve the user's groups from the identity provider on the server; never trust groups sent by the client or chosen by the LLM.
2. Apply the ACL filter in the retrieval query itself (and consider Postgres row-level security as a second guard).
3. Sync permissions from the source system (wiki, drive) during ingestion, and re-sync on change; revoked access must remove access to chunks quickly.
4. Never place restricted content in a shared cache keyed only by the question text.
5. Log which chunk IDs were served to which user for audits.

## 3. Worked Example
Show how post-filtering starves results while pre-filtering doesn't. Ten chunks match "salary bands"; most are HR-only.

```python
chunks = [  # (chunk_id, similarity to the query, allowed groups)
    ("hr-pay-01", 0.91, {"hr-team"}),
    ("hr-pay-02", 0.89, {"hr-team"}),
    ("hr-pay-03", 0.88, {"hr-team"}),
    ("hr-pay-04", 0.86, {"hr-team"}),
    ("hr-pay-05", 0.84, {"hr-team"}),
    ("faq-pay-01", 0.80, {"all-staff"}),
    ("hr-pay-06", 0.78, {"hr-team"}),
    ("faq-pay-02", 0.74, {"all-staff"}),
    ("faq-pay-03", 0.70, {"all-staff"}),
    ("fin-01", 0.55, {"finance"}),
]
user_groups = {"all-staff", "it-team"}
k = 3

ranked = sorted(chunks, key=lambda c: -c[1])
post = [c[0] for c in ranked[:k] if c[2] & user_groups]
post_overfetch = [c[0] for c in ranked[:k * 3] if c[2] & user_groups][:k]
pre = [c[0] for c in ranked if c[2] & user_groups][:k]

print("post-filter top-3:", post)
print("post-filter, over-fetch 3x:", post_overfetch)
print("pre-filter:", pre)
```

Output:
```text
post-filter top-3: []
post-filter, over-fetch 3x: ['faq-pay-01', 'faq-pay-02', 'faq-pay-03']
pre-filter: ['faq-pay-01', 'faq-pay-02', 'faq-pay-03']
```

Plain post-filtering returns nothing: the top 3 are all HR-only, so DocPilot would wrongly say "I couldn't find anything". Over-fetching helps here, but no fixed multiplier is safe for every query. Pre-filtering (an ACL `WHERE` clause in pgvector, or a filtered ANN search) returns the three staff FAQ chunks, and the HR-only content is never loaded into the prompt.

## 4. Pitfalls
- **Letting the model enforce access** ("don't reveal HR docs to non-HR users"). Once restricted text is in the prompt, it can leak. Filter before retrieval.
- **Trusting client-supplied groups or tenant IDs.** Derive them server-side from the authenticated session.
- **Post-filtering without over-fetch.** Results silently shrink to zero for restricted topics.
- **Stale permissions.** Re-sync ACLs when source permissions change, not only when content changes.
- **Shared caches across users.** Cache keys must include the permission scope.

## 5. Try It
1. Change `user_groups` to `{"hr-team"}`. What does the pre-filter return?
2. Northwind acquires a company whose docs must be fully isolated. Which tenancy model would you choose?

<details><summary>Answer</summary>

1. `['hr-pay-01', 'hr-pay-02', 'hr-pay-03']`, the three most similar chunks the HR team can see.
2. At least a separate schema or partition (or a separate index), plus row-level security, so a missed filter in code can't cross companies. A separate database if contracts or regulation demand it.
</details>

## 6. Recall
Q: Why must access control be applied before retrieval rather than by the LLM?
A: Once restricted text is in the prompt it can leak; only server-side filtering guarantees it never reaches the model.

Q: What is the risk of post-filtering?
A: Results can shrink below k or to zero when top matches are disallowed.

Q: Where should a user's groups come from?
A: From the authenticated session and identity provider on the server, never from the client or the model.

Q: Name three multi-tenancy models for vector data.
A: A shared table with tenant filters, a schema or partition per tenant, or a database or cluster per tenant.
