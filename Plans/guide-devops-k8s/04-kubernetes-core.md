@@ 1 | MODULE | Phase 4 — Kubernetes Core | Architecture, the declarative model, Pods, Deployments, other workload types, Services, Ingress and NetworkPolicies |
# Phase 4: Kubernetes Core

Docker runs containers on one machine. Kubernetes runs them across a fleet: it decides which node each container lands on, restarts it when it dies, replaces it during updates, and gives groups of containers a stable network identity. You describe the state you want in YAML; controllers work constantly to make reality match.

This phase covers the core objects every backend engineer must read and write fluently. It starts with the architecture (control plane and nodes) and the declarative workflow with `kubectl` on a local `kind` cluster, then the workload objects (Pods, Deployments, StatefulSets, DaemonSets, Jobs) and finally networking (Services, Ingress and Gateway API, NetworkPolicies). ShipIt moves from Compose to a set of manifests in `deploy/k8s/`.

```mermaid
flowchart LR
    A["Architecture"] --> B["Declarative model and kubectl"]
    B --> C["Pods"]
    C --> D["Deployments"]
    D --> E["StatefulSets, DaemonSets, Jobs"]
    D --> F["Services and DNS"]
    F --> G["Ingress and Gateway API"]
    F --> H["NetworkPolicies"]
```

**Prerequisites:** Phases 2–3. Install `kubectl` and `kind` (verify current versions). Examples assume Kubernetes 1.30 or newer (verify current version).

@@ 2 | MODULE | Architecture and the declarative model | Control plane, nodes, controllers, kubectl and a local cluster | MUST
# Architecture and the declarative model

Before writing manifests, understand who reads them. A Kubernetes cluster is a database of desired state (etcd behind the API server) plus a set of control loops that each own one job: the scheduler places Pods, the Deployment controller manages ReplicaSets, the kubelet on each node runs containers. Nothing "executes" your YAML once; controllers reconcile continuously. That single idea explains self-healing, rolling updates and GitOps. The second topic turns it into a daily workflow with `kubectl apply`, `diff`, `get`, `describe` and a disposable `kind` cluster.

@@ 3 | TOPIC | Kubernetes architecture | API server, etcd, scheduler, controller manager, kubelet, kube-proxy, CNI and the reconciliation loop | MUST
# Kubernetes architecture

## 1. In Simple Words

**Analogy: an airport.** The control tower (control plane) holds the flight plan for every aircraft and decides which gate each one uses. Ground crews at each gate (kubelets on nodes) do the physical work. Nobody at the tower flies a plane; they keep checking that reality matches the plan and send instructions when it does not.

| Airport | Kubernetes |
|---|---|
| Control tower front desk, the only way to file plans | API server |
| The master flight-plan ledger | etcd |
| Gate assignment officer | Scheduler |
| Supervisors checking each schedule is kept | Controllers (controller manager) |
| Gate and its ground crew | Node with kubelet and container runtime |
| Airport road signs and shuttles | kube-proxy and the CNI network |

The control plane stores desired state and runs control loops. Nodes run your containers and report back.

## 2. How It Works

**Control plane components**

| Component | Job |
|---|---|
| `kube-apiserver` | The only component that talks to etcd. Authenticates, authorizes, validates and stores objects. Everything (kubectl, controllers, kubelets) goes through it |
| `etcd` | Consistent key-value store holding all cluster state. Back it up (managed services do this for you) |
| `kube-scheduler` | Picks a node for each unscheduled Pod based on resource requests, affinity, taints and tolerations |
| `kube-controller-manager` | Runs built-in controllers: Deployment, ReplicaSet, Node, Job, EndpointSlice and more |
| `cloud-controller-manager` | Talks to the cloud: creates load balancers, attaches volumes, labels nodes with zones |

**Node components**

| Component | Job |
|---|---|
| `kubelet` | Watches the API for Pods assigned to its node, starts containers through the CRI, runs probes, reports status |
| Container runtime | containerd or CRI-O, which pull images and run containers |
| `kube-proxy` | Programs iptables or IPVS rules so Service IPs reach Pods (some CNIs, such as Cilium, replace it with eBPF) |
| CNI plugin | Gives every Pod an IP and connects Pods across nodes (Calico, Cilium, AWS VPC CNI) |

**The reconciliation loop.** Each controller repeats: *observe* current state through the API, *compare* with desired state, *act* to close the gap. Controllers do not call each other; they communicate only by reading and writing objects. This is why the system heals itself: if a node dies, the ReplicaSet controller sees fewer running Pods than desired and creates replacements, which the scheduler places elsewhere.

**Networking model rules.** Every Pod gets its own IP; all Pods can reach all other Pods without NAT (unless a NetworkPolicy blocks it); containers in one Pod share the IP and talk over `localhost`.

**Managed Kubernetes** (EKS, GKE, AKS) runs the control plane for you; you manage node groups (or use serverless options like Fargate or EKS Auto Mode; verify current offerings) and workloads.

## 3. Worked Example

Trace `kubectl apply -f deployment.yaml` for ShipIt with 3 replicas:

1. `kubectl` sends the Deployment to the **API server**, which authenticates you, checks RBAC, runs admission controllers, and stores it in **etcd**.
2. The **Deployment controller** sees a new Deployment and creates a **ReplicaSet** with `replicas: 3`.
3. The **ReplicaSet controller** sees 0 of 3 Pods and creates 3 Pod objects with no node assigned.
4. The **scheduler** sees 3 unscheduled Pods, filters nodes with enough free CPU and memory for the requests, scores the rest (spreading, affinity), and writes `nodeName` on each Pod.
5. The **kubelet** on each chosen node sees a Pod bound to it, asks containerd to pull `ghcr.io/shipit-demo/shipit-api:sha-3f9c2ab` and start it, and the **CNI** assigns a Pod IP.
6. The kubelet runs probes and reports `Ready`. The **EndpointSlice controller** adds the Pod IP to the `shipit-api` Service, and **kube-proxy** updates rules on every node.

Now kill a node: after the node is marked unhealthy and the eviction timeout passes (minutes by default), its Pods are deleted, the ReplicaSet controller creates replacements, and steps 4–6 repeat on healthy nodes. You did nothing.

```bash
kubectl get pods -n kube-system # etcd, apiserver, scheduler, controller-manager, coredns, kube-proxy
```

## 4. Pitfalls

- **Thinking `kubectl apply` "runs" something.** It only stores desired state. Fix: watch `kubectl get events` and Pod status to see controllers act.
- **Running workloads on control-plane nodes.** Fix: keep the default taint on control-plane nodes; use managed control planes.
- **No etcd backup on self-managed clusters.** Losing etcd means losing the cluster's state. Fix: scheduled snapshots, or a managed service.
- **Confusing kube-proxy with an HTTP proxy.** It programs packet rules; it does not handle HTTP. Fix: HTTP routing belongs to Ingress or Gateway controllers.
- **Expecting instant failover after a node dies.** Fix: run several replicas spread across nodes and zones so traffic keeps flowing while replacements start.

## 5. Try It

1. Create a kind cluster and list `kube-system` Pods. Match each to a component in the tables above.
2. Which component decides *which node* a Pod runs on, and which one actually *starts* the container?

<details><summary>Answer</summary>
1. You should see `etcd-*`, `kube-apiserver-*`, `kube-controller-manager-*`, `kube-scheduler-*`, `coredns-*`, `kube-proxy-*` and a CNI Pod (`kindnet-*`).
2. The scheduler chooses the node; the kubelet on that node starts the container through the container runtime.
</details>

## 6. Recall

Q: What does the API server do?
A: It is the single entry point for all cluster operations: it authenticates, authorizes, validates and persists objects in etcd.

Q: What is a reconciliation loop?
A: A controller repeatedly observes actual state, compares it with desired state, and acts to close the gap.

Q: What does the kubelet do?
A: It runs on each node, starts the containers of Pods assigned to that node via the container runtime, runs probes and reports status.

Q: What does a CNI plugin provide?
A: Pod IP addresses and Pod-to-Pod networking across nodes.

@@ 3 | TOPIC | The declarative model, kubectl and local clusters | Manifests, apply versus create, diff, get, describe, logs, contexts and kind | MUST
# The declarative model, kubectl and local clusters

## 1. In Simple Words

**Analogy: a thermostat versus a heater switch.** With a switch you say "heat on now" and must remember to turn it off (imperative). With a thermostat you say "keep it at 21 °C" and it works out what to do, again and again (declarative).

| Heating | Kubernetes |
|---|---|
| Flip the heater on | `kubectl run`, `kubectl scale` (imperative commands) |
| Set the thermostat to 21 °C | A manifest with `replicas: 3` applied with `kubectl apply` |
| Thermostat checking the temperature | Controllers reconciling |
| Writing the target on the wall | Keeping manifests in Git (GitOps later) |

Declarative manifests in Git are the source of truth. `kubectl apply` sends them to the cluster; controllers make it so. Imperative commands are for exploring and emergencies.

## 2. How It Works

**Anatomy of a manifest.** Every object has four top-level parts:
```text
apiVersion: apps/v1        # API group and version
kind: Deployment           # object type
metadata:                  # name, namespace, labels, annotations
spec:                      # desired state (status is written by controllers)
```

**apply versus create versus replace**

| Command | Behaviour |
|---|---|
| `kubectl create -f` | Fails if the object exists |
| `kubectl apply -f` | Creates or updates; merges your fields with live state (client-side, or `--server-side`) |
| `kubectl replace -f` | Replaces the whole object; fails if missing |
| `kubectl delete -f` | Deletes the objects in the file |

**Everyday commands**

| Task | Command |
|---|---|
| Preview changes | `kubectl diff -f deploy/k8s/` |
| Apply a folder | `kubectl apply -f deploy/k8s/` |
| List with more columns | `kubectl get pods -o wide` |
| Full detail plus events | `kubectl describe pod <name>` |
| Logs (previous crashed container) | `kubectl logs <pod> --previous` |
| Shell into a container | `kubectl exec -it <pod> -- sh` |
| Forward a port to your laptop | `kubectl port-forward svc/shipit-api 8080:80` |
| Explain a field | `kubectl explain deployment.spec.strategy` |
| Generate YAML instead of guessing | `kubectl create deployment x --image=y --dry-run=client -o yaml` |
| Wait for a rollout | `kubectl rollout status deployment/shipit-api` |

**Contexts and namespaces.** `~/.kube/config` holds clusters, users and contexts. `kubectl config get-contexts` lists them; `kubectl config use-context kind-shipit` switches. Set a default namespace with `kubectl config set-context --current --namespace=shipit`. Many production incidents start with a command run against the wrong context, so show the context in your shell prompt.

**Local clusters**

| Tool | How it runs | Notes |
|---|---|---|
| kind | Nodes are Docker containers | Fast, multi-node, used in CI |
| minikube | VM or container | Many add-ons |
| k3d | k3s in Docker | Lightweight |
| Docker Desktop | Built-in single node | Easiest start |

## 3. Worked Example

A two-node kind cluster for ShipIt, with port 80 mapped for Ingress later:

```yaml
# kind-config.yaml
kind: Cluster
apiVersion: kind.x-k8s.io/v1alpha4
name: shipit
nodes:
  - role: control-plane
    extraPortMappings:
      - containerPort: 80
        hostPort: 80
        protocol: TCP
  - role: worker
```

```bash
kind create cluster --config kind-config.yaml
kubectl config current-context        # kind-shipit
kubectl create namespace shipit
kind load docker-image shipit-api:dev --name shipit   # copy a local image into the cluster's nodes

kubectl create deployment shipit-api --image=shipit-api:dev -n shipit --dry-run=client -o yaml > deploy/k8s/deployment.yaml
kubectl apply -f deploy/k8s/deployment.yaml
kubectl get pods -n shipit -w
```

`kind load docker-image` avoids pushing to a registry for local tests. The generated YAML is a starting point that you then edit (add ports, probes, resources). From now on, change the file and re-run `kubectl diff` then `kubectl apply`, instead of editing live objects with `kubectl edit`. (A Deployment generated this way uses `imagePullPolicy: IfNotPresent` for a non-`latest` tag, so the loaded image is used without a pull.)

## 4. Pitfalls

- **Editing live objects with `kubectl edit`.** The change is lost on the next apply from Git. Fix: change the manifest and apply it.
- **Wrong context.** Fix: show context in your prompt (kube-ps1 or similar), use separate kubeconfigs for production, and prefer GitOps for prod changes.
- **Mixing imperative scale with declarative replicas.** The next apply resets replicas. Fix: put the count in Git, or let an HPA own it and remove `replicas` from the manifest.
- **Applying without diffing.** Fix: `kubectl diff` before every manual apply.
- **Using `:latest` with kind-loaded images.** The default pull policy for `latest` is `Always`, so the Pod tries to pull and fails. Fix: use a specific tag.

## 5. Try It

1. Create the kind cluster, generate a Deployment for `nginx:1.27-alpine`, change `replicas` to 3 in the file, run `kubectl diff`, then apply.
2. You ran `kubectl scale deployment shipit-api --replicas=5`, and the manifest says 3. What happens after the next `kubectl apply`?

<details><summary>Answer</summary>
1. `kubectl diff` shows `replicas: 1` changing to `3`; after apply, three Pods appear.
2. Replicas go back to 3, because the manifest's declared value is applied again.
</details>

## 6. Recall

Q: What is the difference between imperative and declarative management in Kubernetes?
A: Imperative commands say what to do now; declarative manifests describe the desired state and controllers keep reconciling toward it.

Q: What are the four top-level parts of a Kubernetes manifest?
A: `apiVersion`, `kind`, `metadata` and `spec` (with `status` written by the system).

Q: Why prefer `kubectl apply` over `kubectl create` for manifests in Git?
A: `apply` creates or updates idempotently, so the same command works on every run.

Q: What does `kind load docker-image` do?
A: Copies a locally built image into the kind cluster's node containers so Pods can use it without a registry.

@@ 2 | MODULE | Workloads | Pods, Deployments, and the specialised controllers for stateful, per-node and batch work | MUST
# Workloads

A Pod is the smallest thing Kubernetes runs, but you almost never create Pods directly. Controllers create them for you, and the controller you choose defines the behaviour: a Deployment for stateless services like ShipIt (interchangeable replicas, rolling updates), a StatefulSet when each replica needs a stable name and its own disk, a DaemonSet for one Pod per node (log agents), and Jobs or CronJobs for work that runs to completion. Picking the right one is a common interview question and a frequent source of production pain when chosen wrongly.

@@ 3 | TOPIC | Pods | Containers sharing network and storage, Pod lifecycle, restart policy, init and sidecar containers | MUST
# Pods

## 1. In Simple Words

**Analogy: a shared flat.** Flatmates share one address and one front door (one IP), can shout to each other across the hall (localhost), share the kitchen cupboards (shared volumes), and move in and out together (scheduled together on one node). One flatmate may arrive first to set up the wifi (init container) before the others move in.

| Shared flat | Pod |
|---|---|
| Flatmates | Containers |
| One address | One Pod IP |
| Shouting across the hall | `localhost` between containers |
| Shared cupboards | Shared volumes |
| Setting up wifi before moving in | Init container |
| A flatmate who handles the post for everyone | Sidecar container (log shipper, proxy) |

A Pod is one or more containers that are always scheduled together on the same node and share network and storage. Most Pods have one main container.

## 2. How It Works

**Lifecycle phases:** `Pending` (accepted, not yet running: scheduling or image pull), `Running`, `Succeeded`, `Failed`, `Unknown`. Inside, each container has a state: `Waiting` (with a reason like `ImagePullBackOff` or `CrashLoopBackOff`), `Running`, or `Terminated` (with exit code and reason).

**restartPolicy** applies to all containers in the Pod: `Always` (default, required for Deployments), `OnFailure`, `Never` (common in Jobs). Restarts back off exponentially up to five minutes, which is what `CrashLoopBackOff` means: "it keeps crashing; I am waiting before the next try".

**Init containers** run to completion, in order, before app containers start. Use them for one-time setup: waiting for a dependency, running a migration, fetching config.

**Sidecar containers.** Since Kubernetes 1.29 (stable in 1.33; verify current version), a sidecar is declared as an init container with `restartPolicy: Always`. It starts before the main container, keeps running alongside it, and stops after it, which fixes old ordering problems for proxies and log shippers.

**Pods are ephemeral.** A Pod is never moved; when it dies or its node fails, a controller creates a *new* Pod with a new name and IP. Never depend on a Pod's IP; use a Service.

**Termination sequence:** Pod marked `Terminating` → removed from Service endpoints → `preStop` hook runs → SIGTERM to containers → wait up to `terminationGracePeriodSeconds` (default 30) → SIGKILL.

## 3. Worked Example

A standalone Pod for experiments (production uses a Deployment, next topic). The init container waits for Postgres:

```yaml
apiVersion: v1
kind: Pod
metadata:
  name: shipit-api-debug
  namespace: shipit
  labels:
    app.kubernetes.io/name: shipit-api
spec:
  initContainers:
    - name: wait-for-db
      image: busybox:1.36
      command: ["sh", "-c", "until nc -z postgres 5432; do echo waiting for db; sleep 2; done"]
  containers:
    - name: api
      image: ghcr.io/shipit-demo/shipit-api:sha-3f9c2ab
      ports:
        - name: http
          containerPort: 8080
      env:
        - name: SPRING_DATASOURCE_URL
          value: jdbc:postgresql://postgres:5432/shipit
  terminationGracePeriodSeconds: 30
```

```bash
kubectl apply -f pod.yaml
kubectl get pod shipit-api-debug -n shipit
# NAME               READY   STATUS     RESTARTS   AGE
# shipit-api-debug   0/1     Init:0/1   0          5s
kubectl logs shipit-api-debug -n shipit -c wait-for-db   # "waiting for db" lines
```

`Init:0/1` means zero of one init containers have finished. Once a `postgres` Service exists and accepts connections, the status becomes `Running` with `1/1` ready. If you delete this Pod, nothing recreates it, which is exactly why you use a Deployment for real workloads.

## 4. Pitfalls

- **Creating bare Pods in production.** No self-healing or rolling updates. Fix: a Deployment or another controller.
- **Several unrelated apps in one Pod.** They scale and fail together. Fix: one app per Pod; extra containers only for tightly coupled helpers.
- **Using init containers for long waits without a timeout.** The Pod sits in `Init` forever. Fix: make the app retry connections, or add a timeout to the loop.
- **Hard-coding Pod IPs.** Fix: Services and DNS names.
- **Misreading `CrashLoopBackOff` as the error.** It is a symptom. Fix: `kubectl logs --previous` and `kubectl describe pod` to find the real exit reason.

## 5. Try It

1. Add a second container (`busybox:1.36`, `command: ["sleep","3600"]`) to the Pod and run `kubectl exec shipit-api-debug -c busybox -- wget -qO- localhost:8080/actuator/health`. Why does `localhost` reach the API?
2. A Pod shows `ImagePullBackOff`. Name two causes.

<details><summary>Answer</summary>
1. Containers in a Pod share one network namespace, so `localhost:8080` is the API container.
2. A wrong image name or tag, or missing registry credentials (`imagePullSecrets`) for a private registry; also registry rate limits.
</details>

## 6. Recall

Q: What do containers in the same Pod share?
A: The network namespace (one IP, talk over localhost), optionally volumes, and the same node and lifecycle.

Q: What does `CrashLoopBackOff` mean?
A: A container keeps exiting and Kubernetes is waiting an increasing back-off delay before restarting it.

Q: What is an init container?
A: A container that runs to completion before the app containers start, used for setup tasks.

Q: What is the Pod termination sequence?
A: Endpoints removal, `preStop` hook, SIGTERM, wait up to the grace period (30 s by default), then SIGKILL.

@@ 3 | TOPIC | Deployments and ReplicaSets | Replicas, selectors, rolling update parameters, rollout history and rollback | MUST
# Deployments and ReplicaSets

## 1. In Simple Words

**Analogy: replacing the staff of a 24-hour shop shift by shift.** The manager wants three cashiers on duty at all times. To switch to new uniforms, she brings in one new cashier, and only when that person is at the till does one old cashier go home, repeating until everyone wears the new uniform. The shop never closes.

| Shop | Kubernetes |
|---|---|
| Manager with the staffing plan | Deployment |
| "Three cashiers on duty" | `replicas: 3`, kept by a ReplicaSet |
| Old uniform team and new uniform team | Old ReplicaSet and new ReplicaSet |
| One in, one out | Rolling update with `maxSurge` and `maxUnavailable` |
| "At the till" | Pod is Ready (readiness probe passes) |

A Deployment manages ReplicaSets, and each ReplicaSet keeps a fixed number of identical Pods running. Changing the Pod template creates a new ReplicaSet and shifts Pods over gradually.

## 2. How It Works

**Selectors and labels.** `spec.selector.matchLabels` must match `spec.template.metadata.labels`. The selector is immutable after creation, so choose stable labels (`app.kubernetes.io/name: shipit-api`), not version labels.

**What triggers a rollout:** any change to `spec.template` (image, env, resources, annotations). Changing `replicas` scales the current ReplicaSet without a rollout.

**RollingUpdate parameters**

| Field | Meaning | Default |
|---|---|---|
| `maxSurge` | Extra Pods allowed above `replicas` during the update | 25% |
| `maxUnavailable` | Pods allowed below `replicas` during the update | 25% |
| `minReadySeconds` | A new Pod must stay Ready this long before it counts | 0 |
| `progressDeadlineSeconds` | Mark rollout as failed if no progress in this time | 600 |
| `revisionHistoryLimit` | Old ReplicaSets kept for rollback | 10 |

Percentages round: surge rounds up, unavailable rounds down. The other strategy, `Recreate`, kills all old Pods before starting new ones (downtime, but no two versions at once).

**Rollback.** Old ReplicaSets are kept at zero replicas. `kubectl rollout undo` scales an old one back up. With GitOps (Phase 7), you roll back by reverting the commit instead.

## 3. Worked Example

ShipIt's Deployment (probes and resources are added in Phase 5):

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: shipit-api
  namespace: shipit
  labels:
    app.kubernetes.io/name: shipit-api
spec:
  replicas: 4
  revisionHistoryLimit: 5
  selector:
    matchLabels:
      app.kubernetes.io/name: shipit-api
  strategy:
    type: RollingUpdate
    rollingUpdate:
      maxSurge: 1
      maxUnavailable: 0
  minReadySeconds: 10
  template:
    metadata:
      labels:
        app.kubernetes.io/name: shipit-api
    spec:
      containers:
        - name: api
          image: ghcr.io/shipit-demo/shipit-api:sha-3f9c2ab
          ports:
            - name: http
              containerPort: 8080
```

Updating the image from `sha-3f9c2ab` to `sha-9d41e07` with `maxSurge: 1, maxUnavailable: 0`:

| Step | Old Pods | New Pods (Ready) | Total |
|---|---|---|---|
| Start | 4 | 0 | 4 |
| Surge one new Pod | 4 | 1 (starting) | 5 |
| New Pod Ready for 10 s, remove one old | 3 | 1 | 4 |
| Repeat | 2 | 2 | 4 |
| Repeat | 1 | 3 | 4 |
| Done | 0 | 4 | 4 |

Capacity never drops below 4 Ready Pods. If new Pods never become Ready (a bad image), the rollout stalls with the old Pods still serving, and after `progressDeadlineSeconds` it is marked failed.

```bash
kubectl set image deployment/shipit-api api=ghcr.io/shipit-demo/shipit-api:sha-9d41e07 -n shipit
kubectl rollout status deployment/shipit-api -n shipit
kubectl rollout history deployment/shipit-api -n shipit
kubectl rollout undo deployment/shipit-api -n shipit    # back to the previous revision
```

(`kubectl set image` is fine for learning; in the pipeline the image tag changes in Git.)

## 4. Pitfalls

- **No readiness probe.** Kubernetes considers a Pod Ready as soon as it starts, so a rolling update sends traffic to a JVM still booting. Fix: readiness probes (Phase 5).
- **Version label in the selector.** The selector is immutable, so the next version cannot be deployed. Fix: stable name labels in the selector; versions in other labels.
- **`maxUnavailable: 25%` on a small Deployment under load.** With 4 replicas, one Pod is removed early. Fix: `maxUnavailable: 0` with `maxSurge: 1` for capacity-sensitive services.
- **Incompatible database changes with rolling updates.** Two versions run at once. Fix: backward-compatible migrations (expand and contract, Phase 7).
- **Relying on `rollout undo` in GitOps setups.** Argo CD reapplies Git. Fix: revert in Git.

## 5. Try It

1. With `replicas: 10`, `maxSurge: 25%`, `maxUnavailable: 25%`, what are the maximum total Pods and minimum available Pods during a rollout?
2. Why does changing `replicas` not create a new ReplicaSet?

<details><summary>Answer</summary>
1. Surge rounds up: 25% of 10 = 2.5 → 3, so up to 13 Pods. Unavailable rounds down: 2.5 → 2, so at least 8 available.
2. Only changes to the Pod template create a new ReplicaSet; replica count is a scaling change applied to the current ReplicaSet.
</details>

## 6. Recall

Q: How does a Deployment relate to ReplicaSets?
A: A Deployment creates a ReplicaSet per Pod template version and shifts replicas between them during rollouts.

Q: What do `maxSurge` and `maxUnavailable` control?
A: How many Pods may exist above the desired count, and how many may be unavailable below it, during a rolling update.

Q: What triggers a new rollout?
A: Any change to the Deployment's Pod template (`spec.template`), such as a new image or environment variable.

Q: How do you roll back a Deployment imperatively?
A: `kubectl rollout undo deployment/<name>`, which scales the previous ReplicaSet back up.

@@ 3 | TOPIC | StatefulSets, DaemonSets, Jobs and CronJobs | Choosing the right controller for stateful, per-node and batch workloads | SHOULD
# StatefulSets, DaemonSets, Jobs and CronJobs

## 1. In Simple Words

**Analogy: different kinds of workers in a hospital.** Temporary agency nurses are interchangeable (Deployment). Surgeons each have a named operating theatre and their own instruments, and you always call the same one for follow-up (StatefulSet). Every ward has exactly one fire marshal (DaemonSet: one per node). The overnight cleaning crew comes, finishes the job and leaves (Job), on a fixed schedule (CronJob).

| Hospital | Controller |
|---|---|
| Interchangeable agency nurses | Deployment |
| Named surgeons with their own theatre | StatefulSet |
| One fire marshal per ward | DaemonSet |
| Cleaning crew that finishes and leaves | Job |
| Nightly cleaning schedule | CronJob |

Each controller manages Pods, but with different guarantees about identity, placement and completion.

## 2. How It Works

| Controller | Pod identity | Storage | Typical use |
|---|---|---|---|
| Deployment | Random names, interchangeable | Shared or none | Stateless APIs like ShipIt |
| StatefulSet | Stable names `name-0`, `name-1`, stable DNS through a headless Service | One PVC per Pod from `volumeClaimTemplates` | Databases, Kafka, ZooKeeper, Elasticsearch |
| DaemonSet | One Pod per (matching) node | Often host paths | Log agents, node exporters, CNI, CSI drivers |
| Job | Runs until N successful completions | Any | Migrations, batch exports, one-off tasks |
| CronJob | Creates Jobs on a cron schedule | Any | Nightly reports, cleanup |

**StatefulSet guarantees:** Pods are created in order (0, 1, 2) and deleted in reverse by default; each keeps its name and PVC across rescheduling; DNS `postgres-0.postgres.shipit.svc.cluster.local` always points at the same replica. It does **not** make a database highly available by itself; replication is the database's job.

**Job fields:** `completions`, `parallelism`, `backoffLimit` (retries, default 6), `activeDeadlineSeconds`, `ttlSecondsAfterFinished` (auto-cleanup).

**CronJob fields:** `schedule` (standard cron, in the controller's time zone unless `timeZone` is set), `concurrencyPolicy` (`Allow`, `Forbid`, `Replace`), `startingDeadlineSeconds`, `successfulJobsHistoryLimit`.

**Should ShipIt's Postgres run in Kubernetes?** For learning and dev, a StatefulSet (or an operator such as CloudNativePG) is fine. For production, this plan uses Amazon RDS (Phase 8): backups, failover and patching are handled for you. Running databases on Kubernetes is possible with mature operators, but it is an operational commitment.

## 3. Worked Example

A nightly CronJob that archives delivered ShipIt orders older than 90 days:

```yaml
apiVersion: batch/v1
kind: CronJob
metadata:
  name: shipit-archive-orders
  namespace: shipit
spec:
  schedule: "30 2 * * *"
  timeZone: "Etc/UTC"
  concurrencyPolicy: Forbid
  successfulJobsHistoryLimit: 3
  failedJobsHistoryLimit: 3
  jobTemplate:
    spec:
      backoffLimit: 2
      activeDeadlineSeconds: 1800
      ttlSecondsAfterFinished: 86400
      template:
        spec:
          restartPolicy: Never
          containers:
            - name: archive
              image: postgres:16
              command:
                - sh
                - -c
                - >
                  psql "$DATABASE_URL" -v ON_ERROR_STOP=1 -c
                  "DELETE FROM orders WHERE status = 'DELIVERED' AND created_at < now() - interval '90 days';"
              env:
                - name: DATABASE_URL
                  valueFrom:
                    secretKeyRef:
                      name: shipit-db
                      key: url
```

Reading it:
- Runs at 02:30 UTC daily. `Forbid` skips a run if yesterday's is still going.
- Up to 2 retries (`backoffLimit`), killed after 30 minutes, and the finished Job is deleted after a day.
- `restartPolicy: Never` means each retry is a new Pod, so you keep failed Pods' logs.
- The connection string comes from a Secret (Phase 5); `url` must be a libpq URL such as `postgresql://user:pass@host:5432/shipit`.

(In a real system you would copy rows to an archive table or object storage before deleting.) Test without waiting for 02:30: `kubectl create job --from=cronjob/shipit-archive-orders manual-run -n shipit`.

## 4. Pitfalls

- **Running a database as a Deployment with a shared volume.** Two Pods corrupt one data directory. Fix: StatefulSet with one PVC per replica, or a managed database.
- **Expecting StatefulSets to provide replication.** Fix: configure the database's own replication, or use an operator.
- **CronJob overlap.** A slow job starts again while the old one runs. Fix: `concurrencyPolicy: Forbid`.
- **Non-idempotent Jobs.** Retries repeat side effects (double emails). Fix: design jobs to be safe to rerun.
- **Finished Jobs piling up.** Fix: `ttlSecondsAfterFinished` and history limits.

## 5. Try It

1. Which controller fits each: (a) Fluent Bit on every node, (b) a Flyway migration before deploy, (c) a 3-node Kafka cluster, (d) the ShipIt API?
2. What does `concurrencyPolicy: Replace` do?

<details><summary>Answer</summary>
1. (a) DaemonSet, (b) Job, (c) StatefulSet (usually through an operator), (d) Deployment.
2. If a new run is due while the previous Job is still running, the old Job is cancelled and replaced by the new one.
</details>

## 6. Recall

Q: What does a StatefulSet guarantee that a Deployment does not?
A: Stable Pod names and DNS identities, ordered start and stop, and a dedicated persistent volume per replica.

Q: What is a DaemonSet used for?
A: Running one copy of a Pod on every (matching) node, such as log or metrics agents.

Q: What is the difference between a Job and a CronJob?
A: A Job runs Pods until a task completes; a CronJob creates Jobs on a cron schedule.

Q: Why must Jobs be idempotent?
A: Failed Pods are retried up to `backoffLimit`, so any side effect may happen more than once.

@@ 2 | MODULE | Kubernetes networking | Services and DNS, external traffic with Ingress and Gateway API, and NetworkPolicies | MUST
# Kubernetes networking

Pods come and go with new IPs, so clients need something stable to talk to. A Service gives a group of Pods a fixed virtual IP and DNS name and load-balances across the Ready ones. For HTTP traffic from outside the cluster, Ingress (and its successor, the Gateway API) adds host and path routing and TLS in front of Services. Finally, NetworkPolicies decide which Pods may talk to which, turning the default "everyone can reach everyone" network into a least-privilege one. ShipIt gets a Service, a public hostname with TLS, and a policy that lets only the API reach Postgres.

@@ 3 | TOPIC | Services and cluster DNS | ClusterIP, NodePort, LoadBalancer, headless Services, EndpointSlices and DNS names | MUST
# Services and cluster DNS

## 1. In Simple Words

**Analogy: a company's main phone number.** Customers call one number that never changes. The switchboard forwards each call to whichever support agent is free and at their desk. Agents join and leave all day, but the number stays the same.

| Phone system | Kubernetes |
|---|---|
| The main number | Service ClusterIP and DNS name |
| Support agents | Pods matching the Service selector |
| "At their desk" | Pod is Ready |
| The switchboard's list of agents | EndpointSlices |
| A public toll-free line | `LoadBalancer` Service |

A Service selects Pods by label and gives them one stable name and IP. Only Ready Pods receive traffic.

## 2. How It Works

**Service types**

| Type | Reachable from | How |
|---|---|---|
| `ClusterIP` (default) | Inside the cluster | Virtual IP, programmed by kube-proxy |
| `NodePort` | Outside, via any node's IP on a high port (30000–32767) | Builds on ClusterIP |
| `LoadBalancer` | Outside, through a cloud load balancer | Builds on NodePort; the cloud controller provisions an LB (an NLB on AWS with the AWS Load Balancer Controller) |
| `ExternalName` | Inside | DNS CNAME to an external name (e.g. an RDS endpoint) |
| Headless (`clusterIP: None`) | Inside | No virtual IP; DNS returns Pod IPs directly; used by StatefulSets |

**Ports:** `port` is what clients use on the Service; `targetPort` is the container port (a number or a named port like `http`).

**EndpointSlices.** The EndpointSlice controller watches Pods matching the selector and records the IPs of Ready ones. kube-proxy (or the eBPF dataplane) routes Service traffic to them, typically chosen at random per connection.

**DNS.** CoreDNS gives every Service a name: `<service>.<namespace>.svc.cluster.local`. From the same namespace, `<service>` alone works; from another, use `<service>.<namespace>`. Headless Services give StatefulSet Pods individual names like `postgres-0.postgres.shipit.svc.cluster.local`.

**Load balancing is per connection, not per request.** With HTTP keep-alive or gRPC (HTTP/2), one client connection sticks to one Pod. For even per-request balancing of long-lived connections, use client-side balancing or a service mesh.

## 3. Worked Example

ShipIt's Service, plus an in-cluster Postgres Service for dev:

```yaml
apiVersion: v1
kind: Service
metadata:
  name: shipit-api
  namespace: shipit
  labels:
    app.kubernetes.io/name: shipit-api
spec:
  type: ClusterIP
  selector:
    app.kubernetes.io/name: shipit-api
  ports:
    - name: http
      port: 80
      targetPort: http
---
apiVersion: v1
kind: Service
metadata:
  name: postgres
  namespace: shipit
spec:
  selector:
    app.kubernetes.io/name: postgres
  ports:
    - name: postgres
      port: 5432
      targetPort: 5432
```

Check it:

```bash
kubectl get svc,endpointslices -n shipit
kubectl run tmp --rm -it --image=busybox:1.36 -n shipit --restart=Never -- \
  wget -qO- http://shipit-api/actuator/health
kubectl port-forward svc/shipit-api 8080:80 -n shipit
```

- Clients call `http://shipit-api` (port 80); the Service forwards to the container's named port `http` (8080).
- The EndpointSlice lists the IPs of the four Ready ShipIt Pods. A Pod failing readiness disappears from the list until it recovers.
- If the Endpoints list is empty, the selector does not match the Pod labels, or no Pod is Ready: the most common Service bug.
- `port-forward` is for debugging from your laptop; real external traffic goes through Ingress (next topic).

## 4. Pitfalls

- **Selector and label mismatch.** The Service exists but has no endpoints. Fix: compare `kubectl get pods --show-labels` with the selector.
- **`targetPort` pointing at the wrong port.** Connection refused. Fix: use named ports so the Service follows the container definition.
- **One `LoadBalancer` Service per microservice.** Each costs a cloud load balancer. Fix: one Ingress or Gateway in front of many ClusterIP Services.
- **Uneven load with gRPC or keep-alive.** Fix: client-side load balancing, connection max-age, or a mesh.
- **Pinging a ClusterIP to test it.** Virtual IPs often do not answer ICMP. Fix: test the TCP port with `nc` or `wget`.

## 5. Try It

1. Scale ShipIt to 2 replicas and watch `kubectl get endpointslices -n shipit -w`. What changes?
2. From namespace `billing`, which DNS name reaches ShipIt's Service?

<details><summary>Answer</summary>
1. The terminating Pods are marked not ready (conditions ready=false, terminating=true) as soon as termination starts, so they stop receiving new traffic, and then disappear, leaving two endpoints.
2. `shipit-api.shipit` (or the full `shipit-api.shipit.svc.cluster.local`).
</details>

## 6. Recall

Q: What does a Service provide?
A: A stable virtual IP and DNS name that load-balances across the Ready Pods matching its selector.

Q: What are the main Service types?
A: ClusterIP (internal), NodePort (a port on every node), LoadBalancer (a cloud load balancer), ExternalName (DNS alias) and headless (no virtual IP).

Q: What is the full DNS name of a Service?
A: `<service>.<namespace>.svc.cluster.local`.

Q: Why can gRPC traffic be unevenly balanced by a Service?
A: Services balance per connection, and gRPC reuses one long-lived HTTP/2 connection for many requests.

@@ 3 | TOPIC | Ingress and Gateway API | HTTP routing, ingress controllers, TLS with cert-manager, and the newer Gateway API | MUST
# Ingress and Gateway API

## 1. In Simple Words

**Analogy: a hotel reception desk.** Every guest enters through one front door. The receptionist checks the booking (host name and path) and sends each guest to the right room (Service). Security checks IDs at the door (TLS). The hotel can swap receptionist companies without changing the rooms.

| Hotel | Kubernetes |
|---|---|
| Front door | One external load balancer |
| Rules at reception: "conference guests to floor 3" | Ingress rules or HTTPRoutes: host and path to Service |
| The receptionist company | Ingress controller or Gateway implementation (NGINX, Traefik, AWS LB Controller, Envoy-based) |
| ID check at the door | TLS termination with a certificate |
| Hotel management defining the door | Gateway (owned by the platform team) |

Ingress and Gateway API describe HTTP routing rules. A controller you install reads those rules and configures a real proxy or cloud load balancer.

## 2. How It Works

**Ingress** (`networking.k8s.io/v1`): host and path rules, TLS secrets, and `ingressClassName` to pick the controller. Anything beyond that (timeouts, rewrites, rate limits) is set with controller-specific annotations, which do not carry over between controllers.

**Controllers are not built in.** Common choices: ingress-nginx, Traefik, HAProxy, and the AWS Load Balancer Controller (creates an ALB per Ingress or group). The community ingress-nginx project announced its retirement, with maintenance ending around March 2026 (verify current status); teams are moving to other controllers or to Gateway API.

**Gateway API** is the successor, split into roles:

| Resource | Owner | Purpose |
|---|---|---|
| `GatewayClass` | Infrastructure provider | Which implementation |
| `Gateway` | Platform team | Listeners: ports, protocols, TLS certificates, which namespaces may attach |
| `HTTPRoute` (also `GRPCRoute`, etc.) | App team | Host and path matching, header matching, weighted backends, redirects |

It supports traffic splitting by weight natively, which makes canary releases possible without annotations. HTTPRoute and Gateway are GA (verify current version and implementation support).

**TLS with cert-manager.** cert-manager watches Ingress or Gateway resources, requests certificates from Let's Encrypt or a private CA via ACME, stores them in Secrets and renews them automatically. On AWS, ALBs commonly use ACM certificates instead.

**`pathType`:** `Prefix` matches by path segments (`/orders` matches `/orders/42`), `Exact` matches one path, `ImplementationSpecific` depends on the controller.

## 3. Worked Example

ShipIt exposed at `api.shipit.example.com` with TLS. First as an Ingress:

```yaml
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: shipit-api
  namespace: shipit
  annotations:
    cert-manager.io/cluster-issuer: letsencrypt-prod
spec:
  ingressClassName: nginx
  tls:
    - hosts:
        - api.shipit.example.com
      secretName: shipit-api-tls
  rules:
    - host: api.shipit.example.com
      http:
        paths:
          - path: /
            pathType: Prefix
            backend:
              service:
                name: shipit-api
                port:
                  name: http
```

The same routing with Gateway API, sending 10% of traffic to a canary Service:

```yaml
apiVersion: gateway.networking.k8s.io/v1
kind: HTTPRoute
metadata:
  name: shipit-api
  namespace: shipit
spec:
  parentRefs:
    - name: public-gateway
      namespace: gateway-system
  hostnames:
    - api.shipit.example.com
  rules:
    - matches:
        - path:
            type: PathPrefix
            value: /
      backendRefs:
        - name: shipit-api
          port: 80
          weight: 90
        - name: shipit-api-canary
          port: 80
          weight: 10
```

How a request flows: DNS for `api.shipit.example.com` points to the cloud load balancer → the controller's proxy terminates TLS with the certificate cert-manager stored in `shipit-api-tls` → the host and path match → the request goes to a Ready Pod of the `shipit-api` Service (or 1 in 10 requests to the canary). The `public-gateway` is defined once by the platform team; ShipIt's team only owns its HTTPRoute.

## 4. Pitfalls

- **Creating an Ingress with no controller installed.** Nothing happens and no address appears. Fix: install a controller and set `ingressClassName`.
- **Relying on controller-specific annotations.** Migration becomes a rewrite. Fix: keep annotations minimal, or move to Gateway API.
- **TLS secret in the wrong namespace.** The Ingress must reference a Secret in its own namespace. Fix: let cert-manager create it there.
- **Forgetting DNS.** Fix: create the record pointing at the load balancer, or automate it with ExternalDNS.
- **Using the Let's Encrypt production issuer while testing.** Rate limits kick in. Fix: test with the staging issuer.

## 5. Try It

1. Add a rule so `api.shipit.example.com/notifications` goes to `shipit-notifier` on port 3000 (Ingress version).
2. Name one advantage of Gateway API over Ingress.

<details><summary>Answer</summary>
1. Add a second `paths` entry with `path: /notifications`, `pathType: Prefix`, backend service `shipit-notifier`, port `number: 3000`. The longer prefix wins for matching requests.
2. Any of: role separation (Gateway vs HTTPRoute), portable traffic splitting and header matching without annotations, support for more protocols (gRPC, TCP).
</details>

## 6. Recall

Q: What is an ingress controller?
A: A component you install (such as Traefik or the AWS Load Balancer Controller) that reads Ingress rules and configures a real proxy or load balancer.

Q: What problem does Gateway API solve compared with Ingress?
A: It standardizes advanced routing (weights, headers, more protocols) without vendor annotations and separates platform-owned Gateways from app-owned routes.

Q: What does cert-manager do?
A: It obtains TLS certificates (for example from Let's Encrypt), stores them as Secrets and renews them automatically.

Q: How does Gateway API enable a canary without extra tooling?
A: An HTTPRoute can list several backends with weights, such as 90 to stable and 10 to canary.

@@ 3 | TOPIC | NetworkPolicies | Default-deny, allowing ingress and egress by labels and namespaces, and DNS egress | SHOULD
# NetworkPolicies

## 1. In Simple Words

**Analogy: key cards in an office building.** By default every door is unlocked and anyone can walk anywhere. Security then issues key cards: the finance room only opens for finance staff, the server room only for IT. Once a room has a card reader, everyone without a matching card is kept out.

| Office | Kubernetes |
|---|---|
| All doors unlocked | Default: all Pods can reach all Pods |
| Card reader on a door | A NetworkPolicy selecting a Pod |
| Card that opens it | `from` / `to` rules matching labels or namespaces |
| "No entry unless on the list" | Default-deny policy |
| Building security system that enforces cards | The CNI plugin (Calico, Cilium, AWS VPC CNI with policy support) |

NetworkPolicies are firewall rules written with labels. They only take effect if your CNI enforces them.

## 2. How It Works

**Selection.** `podSelector` picks the Pods the policy applies to. Once any policy selects a Pod for a direction (`Ingress` or `Egress`), that direction becomes deny-by-default for that Pod, and only listed traffic is allowed. Policies are additive: the union of all policies applies; there is no "deny" rule.

**Peers** in `from` / `to`:
- `podSelector`: Pods in the same namespace with these labels.
- `namespaceSelector`: all Pods in matching namespaces (namespaces carry `kubernetes.io/metadata.name: <name>` automatically).
- Both in the **same** list item: Pods with these labels **in** those namespaces (AND). As **separate** items: either one (OR). This is the most common mistake.
- `ipBlock`: CIDR ranges, for traffic to things outside the cluster.

**Egress and DNS.** If you restrict egress, allow DNS (UDP and TCP 53 to CoreDNS in `kube-system`) or every name lookup fails.

**Typical layering for a namespace:**
1. Default-deny all ingress (and optionally egress).
2. Allow the ingress controller's namespace to reach the API port.
3. Allow the API to reach the database.
4. Allow egress to DNS and required external endpoints.

## 3. Worked Example

Lock down the `shipit` namespace:

```yaml
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: default-deny-ingress
  namespace: shipit
spec:
  podSelector: {}
  policyTypes:
    - Ingress
---
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: allow-ingress-controller-to-api
  namespace: shipit
spec:
  podSelector:
    matchLabels:
      app.kubernetes.io/name: shipit-api
  policyTypes:
    - Ingress
  ingress:
    - from:
        - namespaceSelector:
            matchLabels:
              kubernetes.io/metadata.name: ingress-nginx
      ports:
        - protocol: TCP
          port: 8080
---
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: allow-api-to-postgres
  namespace: shipit
spec:
  podSelector:
    matchLabels:
      app.kubernetes.io/name: postgres
  policyTypes:
    - Ingress
  ingress:
    - from:
        - podSelector:
            matchLabels:
              app.kubernetes.io/name: shipit-api
      ports:
        - protocol: TCP
          port: 5432
```

Result:

| From → To | Allowed? | Why |
|---|---|---|
| Ingress controller → ShipIt :8080 | Yes | Second policy |
| ShipIt → Postgres :5432 | Yes | Third policy |
| Notifier → Postgres :5432 | No | Not matched by any allow rule |
| Any Pod in another namespace → Postgres | No | Default deny plus no matching rule |

Note the policy port is the **container** port (8080), not the Service port (80), because policies see traffic after Service translation. Test with `kubectl run tmp --rm -it --image=busybox:1.36 -n shipit -- nc -zv -w 2 postgres 5432`: it should time out from an unlabelled Pod.

## 4. Pitfalls

- **CNI without policy support.** Policies are accepted but ignored. Fix: confirm your CNI enforces them (on EKS, enable network policy in the VPC CNI or use Calico or Cilium).
- **AND versus OR confusion** with `namespaceSelector` and `podSelector`. Fix: one list item means AND; separate dash items mean OR.
- **Egress deny without DNS.** Everything breaks with name resolution errors. Fix: allow port 53 to `kube-system` CoreDNS.
- **Using Service ports in policies.** Fix: use the Pod's container port.
- **Forgetting monitoring traffic.** Prometheus can no longer scrape. Fix: allow the monitoring namespace to the metrics port.

## 5. Try It

1. Write an egress policy for ShipIt allowing only DNS and Postgres.
2. What does a policy with `podSelector: {}` and `policyTypes: [Ingress]` but no `ingress` rules do?

<details><summary>Answer</summary>
1. `podSelector` for ShipIt, `policyTypes: [Egress]`, egress rules: one to `namespaceSelector` `kubernetes.io/metadata.name: kube-system` plus `podSelector` `k8s-app: kube-dns` on UDP and TCP 53, and one to `podSelector` `app.kubernetes.io/name: postgres` on TCP 5432.
2. It denies all ingress to every Pod in the namespace.
</details>

## 6. Recall

Q: What is the default network behaviour between Pods?
A: All Pods can reach all other Pods; NetworkPolicies are needed to restrict it.

Q: When does a Pod become deny-by-default for ingress?
A: As soon as any NetworkPolicy with policy type Ingress selects it; then only explicitly allowed traffic gets in.

Q: What is the difference between a combined and a separate namespaceSelector and podSelector?
A: In one list item they are ANDed (those Pods in those namespaces); as separate items they are ORed.

Q: What must you allow when restricting egress?
A: DNS traffic to CoreDNS on port 53 (UDP and TCP), or name resolution fails.
