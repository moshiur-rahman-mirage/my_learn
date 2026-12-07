@@ 2 | MODULE | 1.10 Graph representation | Describing networks of things and how to store them |
Graphs model anything made of items and connections: roads, friendships, web links, flight routes. Before you can search a graph, you must describe it and choose a way to store it in memory. Guiding question: how do I write a map as data?

@@ 3 | TOPIC | Describing and Representing Graphs | Define graphs and store them as an adjacency list or matrix | MUST
## 1. In Simple Words
A metro map is a graph: stations are dots (**vertices**), tracks between them are lines (**edges**). Nothing about the exact geography matters; only *who is connected to whom*. A friend network is a graph too: people are vertices, friendships are edges.

## 2. How It Works
**Vocabulary**

| Term | Meaning |
|---|---|
| Vertex (node) | an item |
| Edge | a connection between two vertices |
| Undirected | edges go both ways (friendship) |
| Directed | edges have a direction (follows on social media) |
| Weighted | edges carry a number (distance, cost) |
| Neighbours | vertices joined by an edge |
| Degree | number of edges at a vertex |
| Path | a sequence of vertices joined by edges |

**Two ways to store a graph with V vertices and E edges:**

| | Adjacency matrix | Adjacency list |
|---|---|---|
| Structure | V×V table; cell = 1 if edge | for each vertex, a list of neighbours |
| Memory | $\Theta(V^2)$ | $\Theta(V + E)$ |
| Is there an edge u–v? | $O(1)$ | $O(\text{degree})$ |
| List neighbours of u | $O(V)$ | $O(\text{degree})$ |
| Best for | dense graphs | sparse graphs (most real ones) |

A social network with a billion people can not use a matrix ($10^{18}$ cells), but an adjacency list is fine since each person has few friends.

## 3. Worked Example
Graph with vertices 0 to 4 and edges 0–1, 0–2, 1–3, 2–3, 3–4.

Matrix:
```
    0 1 2 3 4
0 [ 0 1 1 0 0 ]
1 [ 1 0 0 1 0 ]
2 [ 1 0 0 1 0 ]
3 [ 0 1 1 0 1 ]
4 [ 0 0 0 1 0 ]
```
List: `0: [1, 2]`, `1: [0, 3]`, `2: [0, 3]`, `3: [1, 2, 4]`, `4: [3]`.

```java
import java.util.ArrayList;
import java.util.List;

public class Graph {
    private final List<List<Integer>> adj = new ArrayList<>();
    Graph(int vertices) {
        for (int i = 0; i < vertices; i++) adj.add(new ArrayList<>());
    }
    void addEdge(int u, int v) {          // undirected
        adj.get(u).add(v);
        adj.get(v).add(u);
    }
    List<Integer> neighbours(int u) { return adj.get(u); }

    public static void main(String[] args) {
        Graph g = new Graph(5);
        int[][] edges = {{0,1},{0,2},{1,3},{2,3},{3,4}};
        for (int[] e : edges) g.addEdge(e[0], e[1]);
        System.out.println(g.neighbours(3)); // [1, 2, 4]
    }
}
```

## 4. Pitfalls
- **Adding an undirected edge in only one direction.** Add both, or the graph becomes directed.
- **Using a matrix for a huge sparse graph.** Memory explodes.
- **Confusing vertex labels with indices** when labels are names. Map names to numbers.
- **Duplicate edges.** Decide whether to allow them; check before inserting.

## 5. Try It
How many cells does an adjacency matrix for 10,000 vertices have, and how many list entries does a graph with 30,000 undirected edges need?

<details><summary>Answer</summary>
$10{,}000^2 = 100$ million cells. A list stores each undirected edge twice: 60,000 entries (plus 10,000 lists).
</details>

## 6. Recall
Q: What are vertices and edges?
A: Vertices are the items; edges are the connections between them.

Q: When is an adjacency list better than a matrix?
A: For sparse graphs, since it uses $\Theta(V + E)$ memory.

Q: What does an undirected edge require in a list?
A: An entry in both endpoints' lists.

@@ 2 | MODULE | 1.11 Breadth-first search | Exploring a graph level by level |
Breadth-first search (BFS) visits a graph in rings: first the start, then its neighbours, then their neighbours. It finds the fewest-hop path in an unweighted graph and powers many real features. Guiding question: how can I explore without getting lost or looping forever?

@@ 3 | TOPIC | Breadth-First Search and Its Analysis | Implement BFS with a queue and show it runs in V plus E time | MUST
## 1. In Simple Words
Drop a stone in a pond. Ripples spread outward in rings: everything one ripple away, then two ripples away. BFS explores a graph in the same rings. In a friend network this answers "who are my friends, then my friends of friends, then their friends", and the ring number is the **degrees of separation**.

## 2. How It Works
Use a **queue** (first in, first out) and a **visited** record.

1. Put the start vertex in the queue and mark it visited, distance 0.
2. While the queue is not empty: remove the front vertex `u`.
3. For each neighbour `v` of `u` that is not visited: mark it visited, set `dist[v] = dist[u] + 1`, record `parent[v] = u`, and add it to the queue.

Because the queue serves older vertices first, all vertices at distance $d$ are processed before any at $d+1$. That is why BFS gives **shortest paths in number of edges**. Following `parent` links backwards rebuilds the path.

**Uses:** shortest hops in unweighted graphs, social degrees of separation, web crawling, solving mazes and puzzles, finding connected components.

**Analysis.** Every vertex enters the queue at most once ($V$ operations). Each vertex's neighbour list is scanned once, and the lists total $2E$ entries for an undirected graph ($E$ for directed). So time is $\Theta(V + E)$ with an adjacency list. Space is $\Theta(V)$ for the queue and records.

## 3. Worked Example
Use the graph from the last topic: edges 0–1, 0–2, 1–3, 2–3, 3–4. BFS from 0.

| Step | Dequeue | Queue after | Distances set |
|---|---|---|---|
| start | | [0] | d(0)=0 |
| 1 | 0 | [1, 2] | d(1)=1, d(2)=1 |
| 2 | 1 | [2, 3] | d(3)=2 |
| 3 | 2 | [3] | (3 already visited) |
| 4 | 3 | [4] | d(4)=3 |
| 5 | 4 | [] | |

```java
import java.util.*;

public class Bfs {
    static int[] bfs(List<List<Integer>> adj, int start) {
        int[] dist = new int[adj.size()];
        Arrays.fill(dist, -1);                 // -1 = not visited
        Deque<Integer> queue = new ArrayDeque<>();
        dist[start] = 0;
        queue.add(start);
        while (!queue.isEmpty()) {
            int u = queue.poll();
            for (int v : adj.get(u)) {
                if (dist[v] == -1) {
                    dist[v] = dist[u] + 1;
                    queue.add(v);
                }
            }
        }
        return dist;
    }
    public static void main(String[] args) {
        int n = 5;
        List<List<Integer>> adj = new ArrayList<>();
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
        int[][] edges = {{0,1},{0,2},{1,3},{2,3},{3,4}};
        for (int[] e : edges) { adj.get(e[0]).add(e[1]); adj.get(e[1]).add(e[0]); }
        System.out.println(Arrays.toString(bfs(adj, 0))); // [0, 1, 1, 2, 3]
    }
}
```

## 4. Pitfalls
- **Not marking visited when enqueuing.** Marking only on dequeue lets a vertex enter the queue many times.
- **Using a stack instead of a queue.** That is depth-first search, which does not give shortest paths.
- **Expecting shortest paths with weighted edges.** BFS counts hops, not total weight (use Dijkstra).
- **Using `LinkedList`/`ArrayList.remove(0)` as a queue.** Removing from the front of an `ArrayList` is $O(n)$; use `ArrayDeque`.

## 5. Try It
In the graph above, what is the path from 0 to 4, and which parent links give it?

<details><summary>Answer</summary>
0 → 1 → 3 → 4 (or 0 → 2 → 3 → 4), 3 hops. Parent of 4 is 3, parent of 3 is 1 (reached first), parent of 1 is 0.
</details>

## 6. Recall
Q: Which data structure drives BFS?
A: A queue (FIFO).

Q: What does BFS compute in an unweighted graph?
A: The fewest-edge distance from the start to every reachable vertex.

Q: What is BFS's running time with adjacency lists?
A: $\Theta(V + E)$.

@@ 2 | MODULE | 1.12 Further learning | Where algorithms go next, including P versus NP |
You now hold the core toolkit: searching, sorting, recursion, divide and conquer and graph search. This lesson maps the road ahead and introduces the biggest open question in computer science. Guiding question: are there problems that are easy to check but apparently hard to solve?

@@ 3 | TOPIC | Where to Go from Here and P versus NP | Name the next algorithm families and explain easy-to-check versus easy-to-find | NICE
## 1. In Simple Words
A Sudoku is hard to *solve* but trivially quick to *check*: look at each row, column and box. Many important problems have this shape. The question "is every problem that is quick to check also quick to solve?" is called **P versus NP**, and nobody knows the answer.

## 2. How It Works
**Next steps after this phase**

| Area | Idea | Starting point |
|---|---|---|
| Depth-first search | explore deep before wide | uses a stack/recursion |
| Shortest paths with weights | Dijkstra, Bellman-Ford | weighted graphs |
| Dynamic programming | memoization on a grand scale | knapsack, edit distance |
| Greedy algorithms | locally best choice | scheduling, Huffman codes |
| Data structures | heaps, hash tables, trees | faster searching and sorting |

**P and NP.**
- **P:** problems solvable in polynomial time, $O(n^k)$ for some constant k (sorting, shortest path).
- **NP:** problems whose *proposed answer* can be verified in polynomial time (Sudoku, factoring a number, scheduling puzzles).
- Every problem in P is in NP. The open question is whether **P = NP**.
- **NP-complete** problems are the hardest in NP: if any one has a fast algorithm, all do (travelling salesman decision version, Boolean satisfiability).

Why it matters in this plan: modern cryptography *assumes* some problems (factoring, discrete logarithm) are hard to solve yet easy to check. If P = NP, many of today's ciphers would fall (though factoring is not known to be NP-complete).

## 3. Worked Example
Factoring is hard to find but easy to check. Given "$3233 = 53 \times 61$", verification is one multiplication.

```java
public class CheckVsFind {
    static boolean verify(long n, long p, long q) { return p * q == n; }  // fast

    static long[] find(long n) {                     // slow for huge n
        for (long p = 2; p * p <= n; p++)
            if (n % p == 0) return new long[]{p, n / p};
        return null;
    }
    public static void main(String[] args) {
        System.out.println(verify(3233, 53, 61));       // true
        long[] f = find(3233);
        System.out.println(f[0] + " x " + f[1]);        // 53 x 61
    }
}
```
For a 600-digit number, `verify` is instant while `find` would take longer than the age of the universe.

## 4. Pitfalls
- **"NP means not polynomial."** It stands for *nondeterministic polynomial*; NP problems may be easy.
- **Assuming hard-looking means NP-complete.** Factoring's status is unknown.
- **Thinking P ≠ NP is proved.** It is open (and a Millennium Prize problem).
- **Treating "slow in practice" as "hard in theory."** Complexity classes describe scaling.

## 5. Try It
Is "does this list contain a given number?" in P? Is verifying a claimed Sudoku solution?

<details><summary>Answer</summary>
Both are in P: a linear scan, and a linear check of rows, columns and boxes.
</details>

## 6. Recall
Q: What is the P versus NP question?
A: Whether every problem whose answer can be verified quickly can also be solved quickly.

Q: Give an easy-to-check, hard-to-find example.
A: Factoring a large number into primes.

Q: Why does P versus NP matter to cryptography?
A: Security relies on problems believed hard to solve but easy to verify.
