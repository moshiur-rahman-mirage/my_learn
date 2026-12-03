@@ 1 | MODULE | Phase 5 — Kubernetes Configuration, Reliability and Access | ConfigMaps and Secrets, namespaces, probes, resources, autoscaling, disruption handling, storage, RBAC and troubleshooting |
# Phase 5: Kubernetes Configuration, Reliability and Access

Phase 4 got ShipIt running in Kubernetes. This phase makes it production-worthy. A Deployment that runs is not the same as a service that survives node drains, traffic spikes, slow JVM start-ups and a teammate's mistaken `kubectl delete`.

You will externalize configuration with ConfigMaps and Secrets, organize the cluster with namespaces, labels and quotas, tell Kubernetes when ShipIt is alive and ready (probes), size it honestly (requests and limits), let it scale (HPA), keep it available during maintenance (graceful shutdown, PodDisruptionBudgets, topology spread), give stateful parts real disks (PersistentVolumes), and control who may do what (RBAC). The phase ends with a troubleshooting playbook you will use for the rest of your career.

```mermaid
flowchart LR
    A["ConfigMaps and Secrets"] --> B["Namespaces and labels"]
    B --> C["Probes"]
    C --> D["Requests and limits"]
    D --> E["Autoscaling"]
    E --> F["Disruptions and shutdown"]
    F --> G["Storage"]
    G --> H["RBAC"]
    H --> I["Troubleshooting"]
```

**Prerequisites:** Phase 4, a kind cluster with ShipIt deployed.

@@ 2 | MODULE | Configuration and organization | Injecting configuration and secrets, and organizing objects with namespaces, labels and quotas | MUST
# Configuration and organization

The same ShipIt image must run in dev, staging and prod. What differs (database URLs, feature toggles, log levels, passwords) is injected at runtime through ConfigMaps and Secrets. As the number of objects grows, you also need structure: namespaces to separate teams and environments, labels so Services, Deployments and tools can find the right objects, and quotas so one team cannot starve the others. These two topics cover both, including the uncomfortable truth that a Kubernetes Secret is only base64-encoded by default.

@@ 3 | TOPIC | ConfigMaps and Secrets | Environment variables versus mounted files, base64 is not encryption, reloads and immutability | MUST
# ConfigMaps and Secrets

## 1. In Simple Words

**Analogy: a hotel guest's welcome pack and room safe.** Every room is identical (the image). The welcome pack on the desk tells this guest their wifi name and breakfast time (ConfigMap). The code for the room safe is handed over privately (Secret). Change the welcome pack and the room is still the same room.

| Hotel | Kubernetes |
|---|---|
| Identical rooms | One container image for every environment |
| Welcome pack | ConfigMap: non-sensitive settings |
| Safe code | Secret: passwords, tokens, keys |
| Pack on the desk vs card in an envelope | Environment variable vs mounted file |
| Reprinting the pack | Updating the ConfigMap (Pods may need a restart to see it) |

ConfigMaps and Secrets are key-value objects. Pods read them as environment variables or as files in a mounted volume.

## 2. How It Works

**Ways to consume**

| Method | Syntax | Updates when the object changes? |
|---|---|---|
| Single env var | `env[].valueFrom.configMapKeyRef` / `secretKeyRef` | No, only at container start |
| All keys as env vars | `envFrom` | No |
| Mounted volume | `volumes[].configMap` / `secret` | Yes, eventually (kubelet sync, up to about a minute), unless mounted with `subPath` |

Spring Boot reads env vars through relaxed binding, and mounted files with `spring.config.import=optional:configtree:/etc/shipit/secrets/`, where each file name becomes a property name.

**Secrets are not encrypted by default.** Values are base64-encoded (an encoding, not encryption) and stored in etcd. Protect them with:
- **Encryption at rest** for etcd (EKS supports envelope encryption with KMS).
- **RBAC**: few people and ServiceAccounts may `get` or `list` Secrets. Anyone who can create Pods in a namespace can mount its Secrets, so namespace access matters.
- **External secret stores** (AWS Secrets Manager, Vault) synced into the cluster, and no Secrets in Git (Phase 10).

**Types:** `Opaque` (generic), `kubernetes.io/tls`, `kubernetes.io/dockerconfigjson` (image pull credentials), and others.

**Rolling out config changes.** Env vars do not change in running Pods. Options: change an annotation on the Pod template (Helm and Kustomize do this with a content hash, Phase 6), use a reloader controller, or use immutable ConfigMaps with versioned names (`shipit-config-v7`). `immutable: true` also reduces API server load.

**Size limit:** 1 MiB per object; ConfigMaps are not for large files.

## 3. Worked Example

```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: shipit-config
  namespace: shipit
data:
  SPRING_PROFILES_ACTIVE: prod
  LOGGING_LEVEL_COM_SHIPIT: INFO
  SHIPIT_ORDERS_MAX_ITEMS: "50"
---
apiVersion: v1
kind: Secret
metadata:
  name: shipit-db
  namespace: shipit
type: Opaque
stringData:
  username: shipit
  password: change-me-in-a-secret-store
  url: postgresql://shipit:change-me-in-a-secret-store@postgres:5432/shipit
```

Used in the Deployment's container spec:

```yaml
containers:
  - name: api
    image: ghcr.io/shipit-demo/shipit-api:sha-3f9c2ab
    envFrom:
      - configMapRef:
          name: shipit-config
    env:
      - name: SPRING_DATASOURCE_URL
        value: jdbc:postgresql://postgres:5432/shipit
      - name: SPRING_DATASOURCE_USERNAME
        valueFrom:
          secretKeyRef:
            name: shipit-db
            key: username
      - name: SPRING_DATASOURCE_PASSWORD
        valueFrom:
          secretKeyRef:
            name: shipit-db
            key: password
```

Notes:
- `stringData` lets you write plain text; the API server stores it base64-encoded under `data`. `kubectl get secret shipit-db -o jsonpath='{.data.password}' | base64 -d` prints the password, which shows why RBAC on Secrets matters.
- ConfigMap values must be strings, so numbers are quoted (`"50"`).
- `LOGGING_LEVEL_COM_SHIPIT` maps to `logging.level.com.shipit` through relaxed binding.
- This Secret manifest is for a local cluster only; in real environments it comes from an external secret store and is never committed.

## 4. Pitfalls

- **Committing Secret manifests to Git.** Base64 is readable by anyone. Fix: External Secrets Operator, Sealed Secrets or SOPS (Phase 10).
- **Expecting env vars to update live.** Fix: trigger a rollout (hash annotation or `kubectl rollout restart`).
- **`subPath` mounts not updating.** Fix: mount the whole volume directory if you need live updates.
- **Unquoted numbers and booleans in ConfigMap `data`.** The API rejects them. Fix: quote them.
- **Logging configuration on start-up including secrets.** Fix: never log full env or config dumps in production.

## 5. Try It

1. Create the ConfigMap, change `LOGGING_LEVEL_COM_SHIPIT` to `DEBUG`, and check whether running Pods see it. Then run `kubectl rollout restart deployment/shipit-api -n shipit`.
2. Decode `c2hpcGl0` with `base64 -d`. What does this tell you about Secret storage?

<details><summary>Answer</summary>
1. Running Pods keep `INFO` because env vars are read only at start; after the restart, new Pods use `DEBUG`.
2. It decodes to `shipit`. Base64 is an encoding anyone can reverse, so Secrets need RBAC, encryption at rest and external stores.
</details>

## 6. Recall

Q: What is the difference between a ConfigMap and a Secret?
A: Both hold key-value config; Secrets are meant for sensitive data, are handled more carefully by RBAC and tooling, and can be encrypted at rest.

Q: Are Kubernetes Secrets encrypted by default?
A: No, they are only base64-encoded unless etcd encryption at rest is configured.

Q: Do environment variables from a ConfigMap update in running Pods?
A: No; they are set at container start, so Pods must be restarted. Mounted volumes (without subPath) do update.

Q: How can a Deployment roll out automatically when its config changes?
A: Put a hash of the config in a Pod template annotation, so a config change alters the template and triggers a rollout.

@@ 3 | TOPIC | Namespaces, labels, annotations and quotas | Organizing objects, recommended labels, selectors, ResourceQuota and LimitRange | MUST
# Namespaces, labels, annotations and quotas

## 1. In Simple Words

**Analogy: a shared office floor.** The floor is split into team areas (namespaces). Every item has stickers saying which project and owner it belongs to (labels), so you can say "collect all laptops of project ShipIt". Longer notes are taped on the back for the IT department (annotations). Each team has a budget for desks and power (quotas).

| Office floor | Kubernetes |
|---|---|
| Team areas | Namespaces |
| Project stickers you can filter by | Labels and selectors |
| Notes for other departments | Annotations (tool metadata, not for selection) |
| Team budget | ResourceQuota |
| Default desk size per person | LimitRange |

Namespaces divide one cluster into named areas. Labels are how Kubernetes objects find each other. Quotas keep any one area from using everything.

## 2. How It Works

**Namespaces** scope names (two `shipit-api` Deployments can exist in different namespaces), RBAC, quotas and NetworkPolicies. Some objects are cluster-wide: Nodes, PersistentVolumes, StorageClasses, ClusterRoles, Namespaces themselves. Common patterns: one namespace per app per environment (`shipit-staging`, `shipit`), or one cluster per environment with namespaces per team. Namespaces are a soft boundary, not strong isolation for hostile tenants.

**Labels** are short key-value pairs used by selectors. The recommended set:

| Label | Example |
|---|---|
| `app.kubernetes.io/name` | `shipit-api` |
| `app.kubernetes.io/instance` | `shipit-api-prod` |
| `app.kubernetes.io/version` | `1.4.0` |
| `app.kubernetes.io/component` | `api` |
| `app.kubernetes.io/part-of` | `shipit` |
| `app.kubernetes.io/managed-by` | `Helm` |

**Selectors:** equality (`app.kubernetes.io/name=shipit-api`) and set-based (`environment in (staging,prod)`). Services, Deployments, NetworkPolicies, PDBs and `kubectl -l` all use them.

**Annotations** hold non-identifying metadata, often read by tools: `prometheus.io/scrape`, `cert-manager.io/cluster-issuer`, change-cause notes, checksums. They can be large and are never used for selection.

**ResourceQuota** caps a namespace's totals: CPU and memory requests and limits, number of Pods, Services, PVCs, LoadBalancers. Once a quota on CPU or memory exists, every Pod must declare those values, or creation is rejected.

**LimitRange** sets per-container defaults and min/max, so Pods without requests get sensible values instead of being rejected.

## 3. Worked Example

ShipIt's production namespace with a quota and defaults:

```yaml
apiVersion: v1
kind: Namespace
metadata:
  name: shipit
  labels:
    app.kubernetes.io/part-of: shipit
    environment: prod
---
apiVersion: v1
kind: ResourceQuota
metadata:
  name: shipit-quota
  namespace: shipit
spec:
  hard:
    requests.cpu: "8"
    requests.memory: 16Gi
    limits.memory: 24Gi
    pods: "40"
    services.loadbalancers: "0"
---
apiVersion: v1
kind: LimitRange
metadata:
  name: shipit-defaults
  namespace: shipit
spec:
  limits:
    - type: Container
      defaultRequest:
        cpu: 250m
        memory: 512Mi
      default:
        memory: 1Gi
      max:
        memory: 4Gi
```

Effects:
- The team can request at most 8 CPUs and 16 GiB in total; a ninth CPU's worth of requests is rejected with `exceeded quota`.
- `services.loadbalancers: "0"` forces traffic through the shared Ingress or Gateway.
- A container with no resources gets a 250m CPU / 512 Mi request and a 1 Gi memory limit from the LimitRange. Note there is no default CPU limit: many teams avoid CPU limits (next section).

Useful queries:

```bash
kubectl get pods -A -l app.kubernetes.io/part-of=shipit
kubectl describe resourcequota shipit-quota -n shipit   # used versus hard
kubectl get pods -n shipit -L app.kubernetes.io/version  # version as a column
```

## 4. Pitfalls

- **Everything in `default`.** No separation of access or quotas. Fix: a namespace per app and environment.
- **Treating namespaces as a security wall.** Fix: add RBAC, NetworkPolicies, Pod Security and, for hostile tenants, separate clusters.
- **Inconsistent labels.** Selectors and dashboards break. Fix: standard `app.kubernetes.io/*` labels from a Helm chart or Kustomize.
- **Adding a quota without a LimitRange.** Pods without requests suddenly fail to create. Fix: add LimitRange defaults together with the quota.
- **Putting large data in labels.** Values are limited to 63 characters. Fix: annotations.

## 5. Try It

1. With the quota above, four Pods each request 2 CPU. Can a fifth Pod requesting 100m be created?
2. Write a command listing all Pods across the cluster that are part of ShipIt and running version 1.4.0.

<details><summary>Answer</summary>
1. No. 4 × 2 = 8 CPUs, which already uses the full `requests.cpu: "8"`, so any further CPU request exceeds the quota.
2. `kubectl get pods -A -l app.kubernetes.io/part-of=shipit,app.kubernetes.io/version=1.4.0`.
</details>

## 6. Recall

Q: What do namespaces scope?
A: Object names, RBAC permissions, resource quotas and network policies; some objects such as Nodes and PersistentVolumes are cluster-wide.

Q: What is the difference between labels and annotations?
A: Labels are short identifying key-values used by selectors; annotations hold non-identifying metadata for tools and are never selected on.

Q: What does a ResourceQuota do?
A: It caps total resource requests, limits and object counts in a namespace.

Q: Why pair a ResourceQuota with a LimitRange?
A: With a CPU or memory quota, Pods must declare requests; a LimitRange supplies defaults so Pods without them are not rejected.

@@ 2 | MODULE | Reliability | Probes, resource sizing, autoscaling, graceful shutdown and surviving voluntary disruptions | MUST
# Reliability

Kubernetes can only keep ShipIt healthy if ShipIt tells it the truth. Probes say whether the JVM is alive and ready for traffic. Requests and limits say how much CPU and memory it needs, which drives scheduling, eviction and autoscaling. The HorizontalPodAutoscaler adds Pods under load; the cluster autoscaler adds nodes when Pods do not fit. Finally, graceful shutdown, PodDisruptionBudgets and topology spread constraints keep the service up during rolling updates, node upgrades and zone failures. Most real outages on Kubernetes trace back to one of these four topics being skipped.

@@ 3 | TOPIC | Liveness, readiness and startup probes | What each probe does, Spring Boot Actuator health groups, and safe timing values | MUST
# Liveness, readiness and startup probes

## 1. In Simple Words

**Analogy: a hospital's checks on a patient.** A pulse check asks "is the patient alive?"; if not, start resuscitation (restart). A fitness check asks "can this patient take visitors right now?"; if not, keep visitors away for a while, but don't resuscitate (stop sending traffic). After surgery, staff wait for the patient to wake before running either check (startup).

| Hospital | Kubernetes |
|---|---|
| Pulse check, resuscitate if it fails | Liveness probe: restart the container |
| "Ready for visitors?" | Readiness probe: remove from Service endpoints |
| Recovery period after surgery | Startup probe: hold the other probes until the app has started |

Liveness answers "is it stuck?", readiness answers "should it get traffic now?", startup answers "has it finished booting?". Mixing them up causes restart storms.

## 2. How It Works

**Probe mechanisms:** `httpGet` (2xx–3xx = success), `tcpSocket`, `exec` (exit code 0), and `grpc`.

**Timing fields**

| Field | Meaning | Default |
|---|---|---|
| `initialDelaySeconds` | Wait before the first probe | 0 |
| `periodSeconds` | Interval | 10 |
| `timeoutSeconds` | Probe timeout | 1 |
| `failureThreshold` | Consecutive failures before acting | 3 |
| `successThreshold` | Consecutive successes to be OK again (must be 1 for liveness and startup) | 1 |

**Behaviour**

| Probe | On failure | While running |
|---|---|---|
| Startup | Restart after `failureThreshold × periodSeconds` | Liveness and readiness are disabled until it succeeds once |
| Liveness | Container is killed and restarted | Runs all the time |
| Readiness | Pod removed from Service endpoints; no restart | Runs all the time, including during shutdown |

**What each should check:**
- **Liveness**: only the process itself (can it answer HTTP? is it deadlocked?). Never check the database: if Postgres has a blip, every ShipIt Pod would restart at once and make things worse.
- **Readiness**: whether this instance can serve: started up, connection pool available, warm caches. Including the database here is a design choice: it stops traffic to Pods that cannot serve, but if the database is down for all Pods, every Pod becomes unready and the Service has no endpoints. Many teams keep readiness local and let the app return errors fast.
- **Startup**: the same endpoint as liveness, with a generous threshold for slow JVM starts.

**Spring Boot Actuator** exposes `/actuator/health/liveness` (from `LivenessState`) and `/actuator/health/readiness` (from `ReadinessState`) when probes are enabled (automatic when it detects Kubernetes). During graceful shutdown Spring marks readiness as refusing traffic. You can add indicators to the readiness group with `management.endpoint.health.group.readiness.include=readinessState,db`.

## 3. Worked Example

ShipIt's probes. It starts in 20–40 seconds on a 0.5 CPU node and occasionally up to 90 seconds:

```yaml
containers:
  - name: api
    image: ghcr.io/shipit-demo/shipit-api:sha-3f9c2ab
    ports:
      - name: http
        containerPort: 8080
    startupProbe:
      httpGet:
        path: /actuator/health/liveness
        port: http
      periodSeconds: 5
      failureThreshold: 30
    livenessProbe:
      httpGet:
        path: /actuator/health/liveness
        port: http
      periodSeconds: 10
      timeoutSeconds: 2
      failureThreshold: 3
    readinessProbe:
      httpGet:
        path: /actuator/health/readiness
        port: http
      periodSeconds: 5
      timeoutSeconds: 2
      failureThreshold: 3
```

Work through the numbers:
- Startup budget = 30 × 5 s = **150 s** before Kubernetes gives up and restarts the container, enough for a 90-second worst case.
- Once started, a hung JVM is restarted after about 3 × 10 s = **30 s** of failed liveness checks.
- A Pod that becomes unready leaves the Service after about 3 × 5 s = **15 s**, and returns after one success.
- No `initialDelaySeconds` is needed: the startup probe handles the boot period, and probes begin quickly so a fast start is noticed quickly.

Without the startup probe, a liveness probe with default settings would kill ShipIt after 30 seconds of booting, every time, producing `CrashLoopBackOff` with no error in the logs.

## 4. Pitfalls

- **Liveness checks that include the database.** A database blip restarts every Pod. Fix: liveness checks only the process.
- **No startup probe for a slow JVM.** Liveness kills it mid-boot. Fix: a startup probe with a generous budget.
- **Same endpoint and aggressive settings for liveness and readiness.** Brief overload causes restarts. Fix: readiness reacts quickly; liveness tolerates longer failures.
- **1-second default timeout under GC pauses.** Fix: `timeoutSeconds: 2` or more for JVMs.
- **Health endpoints doing heavy work.** Fix: keep probe handlers cheap; run expensive checks in the background.

## 5. Try It

1. Set ShipIt's liveness probe to a wrong path (`/actuator/healthz`) on the kind cluster. Watch `kubectl get pods -w` and `kubectl describe pod`. What happens and how long does it take?
2. A Pod's startup probe has `periodSeconds: 10` and `failureThreshold: 12`. What is the maximum boot time allowed?

<details><summary>Answer</summary>
1. If the startup probe uses the same wrong path, the container restarts after the startup budget; if only liveness is wrong, it restarts about 30 s after starting, repeatedly, ending in `CrashLoopBackOff`. Events show `Liveness probe failed: HTTP probe failed with statuscode: 404`.
2. 12 × 10 = 120 seconds.
</details>

## 6. Recall

Q: What happens when a liveness probe fails?
A: After `failureThreshold` consecutive failures the kubelet kills and restarts the container.

Q: What happens when a readiness probe fails?
A: The Pod is removed from Service endpoints so it gets no traffic, but it is not restarted.

Q: What is a startup probe for?
A: Giving slow-starting apps time to boot; it disables liveness and readiness checks until it succeeds once.

Q: Why should liveness probes not check the database?
A: A database outage would make every Pod fail liveness and restart at once, turning a dependency blip into a full outage.

@@ 3 | TOPIC | Resource requests, limits and QoS | CPU and memory units, scheduling, throttling, OOM kills, QoS classes and right-sizing | MUST
# Resource requests, limits and QoS

## 1. In Simple Words

**Analogy: booking seats on a train with standing room.** A reservation guarantees your seat (request). The conductor will not sell more reservations than seats, so placement is based on reservations. You may stand in the aisle when there's room (using more than requested). But there is a hard rule on luggage weight (memory limit): exceed it and you are put off the train.

| Train | Kubernetes |
|---|---|
| Seat reservation | Request: guaranteed, used for scheduling |
| Seats in the carriage | Node allocatable CPU and memory |
| Standing in the aisle if there is space | Using CPU above the request |
| Speed restriction on a crowded train | CPU limit: throttling |
| Luggage limit, removed if exceeded | Memory limit: OOM kill |

Requests decide where a Pod fits. Limits cap what it can use. CPU over the limit is slowed down; memory over the limit is killed.

## 2. How It Works

**Units.** CPU: `1` = one vCPU or core, `500m` = half a core. Memory: `Mi`, `Gi` (powers of 2) versus `M`, `G` (powers of 10); `512Mi` = 536,870,912 bytes.

**Requests**
- The scheduler places a Pod only on a node whose allocatable resources minus other Pods' requests can fit it. Actual usage is not considered.
- CPU requests become cgroup weights: under contention, CPU is shared in proportion to requests.
- HPA utilization percentages are relative to requests.

**Limits**
- **CPU limit**: the container is throttled by CFS quota once it uses its share of each 100 ms period. It never gets killed, but latency spikes. Many teams set no CPU limit for latency-sensitive services and rely on requests, while some platforms require limits for fairness. Know the trade-off.
- **Memory limit**: exceeding it triggers the OOM killer: exit 137, `OOMKilled`. Always set a memory limit for JVM services; usually equal to the request, so the JVM's percentage-based heap is predictable.

**QoS classes** (decide eviction order under node memory pressure)

| Class | Rule | Evicted |
|---|---|---|
| Guaranteed | Every container has requests = limits for both CPU and memory | Last |
| Burstable | At least one request or limit set, not Guaranteed | Middle |
| BestEffort | No requests or limits at all | First |

**Right-sizing.** Start from measurements: look at p95 or p99 CPU and peak memory over a week in Prometheus (Phase 9), set requests near typical usage plus headroom, and revisit. VPA in recommendation mode or tools like Goldilocks can suggest values.

## 3. Worked Example

ShipIt measured usage: CPU average 300m, peaks 900m at start-up and under bursts; memory steady at about 800 Mi with the 75% heap setting under a 1 Gi limit.

```yaml
resources:
  requests:
    cpu: 500m
    memory: 1Gi
  limits:
    memory: 1Gi
```

Reasoning:
- CPU request 500m covers normal load with headroom; no CPU limit, so start-up and bursts can use idle CPU on the node (faster JVM start).
- Memory request = limit = 1 Gi. Heap max is 768 Mi (75%), leaving about 256 Mi for non-heap, matching Phase 2's calculation.
- QoS class: **Burstable** (no CPU limit, so not Guaranteed).

Scheduling check on a node with 4 CPU and 15 Gi allocatable that already runs Pods requesting 3.2 CPU and 9 Gi:
- Free requests: 4 − 3.2 = 0.8 CPU, 15 − 9 = 6 Gi.
- A ShipIt Pod needs 0.5 CPU and 1 Gi, so **one** fits (0.8 ≥ 0.5). A second does not (0.3 CPU left). It goes to another node, or stays `Pending` with `0/3 nodes are available: Insufficient cpu` until the cluster autoscaler adds a node.

```bash
kubectl top pods -n shipit                   # actual usage (needs metrics-server)
kubectl describe node <node> | grep -A8 "Allocated resources"
kubectl get pod <pod> -n shipit -o jsonpath='{.status.qosClass}'
```

## 4. Pitfalls

- **No requests at all.** Pods are BestEffort, packed too tightly, and evicted first. Fix: always set CPU and memory requests.
- **Tight CPU limits on JVMs.** Slow start-up, GC pauses and throttling-induced latency. Fix: no CPU limit, or a generous one; watch the `container_cpu_cfs_throttled_periods_total` metric.
- **Memory limit far above the request.** Nodes overcommit and Pods get OOM-killed or evicted under pressure. Fix: memory request = limit for most services.
- **Requests copied from a template and never revisited.** Wasted money or starved Pods. Fix: right-size from metrics each quarter.
- **Mixing up `Mi` and `M`.** Fix: use `Mi` and `Gi` consistently.

## 5. Try It

1. A Pod has two containers: A with requests = limits = 500m / 512Mi, B with requests 100m / 128Mi and no limits. What is its QoS class?
2. Why might a Pod stay `Pending` even though `kubectl top nodes` shows the nodes at 20% CPU?

<details><summary>Answer</summary>
1. Burstable: Guaranteed requires every container to have equal requests and limits for both CPU and memory, and container B has no limits.
2. Scheduling uses requests, not actual usage. If existing Pods request most of the allocatable CPU, there is no room even though actual usage is low.
</details>

## 6. Recall

Q: What is the difference between a resource request and a limit?
A: A request is the guaranteed amount used for scheduling; a limit is the maximum the container may use.

Q: What happens when a container exceeds its CPU limit versus its memory limit?
A: Over the CPU limit it is throttled; over the memory limit it is OOM-killed.

Q: What are the three QoS classes?
A: Guaranteed (requests equal limits for all containers), Burstable (some requests or limits) and BestEffort (none); BestEffort is evicted first.

Q: Why do many teams skip CPU limits for latency-sensitive services?
A: CPU limits cause throttling and latency spikes even when the node has idle CPU; requests already guarantee a fair share.

@@ 3 | TOPIC | Autoscaling: HPA, VPA and cluster autoscaling | Horizontal and vertical Pod autoscaling, scaling behaviour, KEDA, and node autoscalers like Karpenter | MUST
# Autoscaling: HPA, VPA and cluster autoscaling

## 1. In Simple Words

**Analogy: a supermarket at rush hour.** When queues grow, the manager opens more tills (more Pods). If there are not enough tills in the building, head office opens a temporary extra building next door (more nodes). Separately, a consultant might suggest that each till needs a bigger counter (bigger Pods).

| Supermarket | Kubernetes |
|---|---|
| Opening more tills | HorizontalPodAutoscaler (HPA): more replicas |
| Bigger counter per till | VerticalPodAutoscaler (VPA): bigger requests |
| Extra building | Cluster Autoscaler or Karpenter: more nodes |
| Queue length | The metric: CPU, requests per second, queue depth |
| Not closing tills the moment a queue clears | Scale-down stabilization window |

Pod autoscalers change how many or how big your Pods are. Node autoscalers change how many machines exist to hold them. You usually need both.

## 2. How It Works

**HPA formula**

```text
desiredReplicas = ceil( currentReplicas × currentMetricValue / targetMetricValue )
```

For CPU, the metric is average utilization as a percentage of **requests** across Pods (from metrics-server). The HPA checks about every 15 seconds and ignores changes within a 10% tolerance (verify current defaults).

**Metric types (`autoscaling/v2`)**

| Type | Example | Source |
|---|---|---|
| Resource | CPU 70% of request | metrics-server |
| Pods | `http_requests_per_second` per Pod | Prometheus Adapter |
| Object | Requests on an Ingress | Custom metrics API |
| External | SQS queue length | External metrics API, often KEDA |

**Behaviour.** Scale-up is fast by default; scale-down uses a 300-second stabilization window to avoid flapping. You can add policies such as "add at most 4 Pods per minute".

**KEDA** (Kubernetes Event-Driven Autoscaling) scales on event sources (Kafka lag, SQS depth, cron) and can scale to zero, which plain HPA cannot.

**VPA** recommends or sets requests based on observed usage. In `Auto`/`Recreate` mode it evicts Pods to resize them (in-place resize is arriving in newer versions; verify current version). Do not let VPA and HPA both act on CPU for the same Deployment. A common pattern: VPA in recommendation-only mode for right-sizing, HPA for scaling.

**Node autoscaling.** The Cluster Autoscaler adds nodes from predefined node groups when Pods are `Pending` for lack of resources, and removes underused nodes. **Karpenter** (common on EKS) watches pending Pods and launches right-sized instances directly, picking instance types and spot or on-demand, and consolidates nodes to save money.

**Scale-up is not instant:** new node (1–3 minutes) + image pull + JVM start + readiness. Keep a buffer (min replicas, target 60–70% CPU) for spikes.

## 3. Worked Example

ShipIt HPA: between 3 and 12 replicas, targeting 70% CPU utilization of the 500m request.

```yaml
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: shipit-api
  namespace: shipit
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: shipit-api
  minReplicas: 3
  maxReplicas: 12
  metrics:
    - type: Resource
      resource:
        name: cpu
        target:
          type: Utilization
          averageUtilization: 70
  behavior:
    scaleUp:
      policies:
        - type: Pods
          value: 4
          periodSeconds: 60
    scaleDown:
      stabilizationWindowSeconds: 300
      policies:
        - type: Percent
          value: 50
          periodSeconds: 60
```

Scenario: 4 replicas, each using 490m on average under a traffic spike.
- Utilization = 490 / 500 = 98%.
- desired = ceil(4 × 98 / 70) = ceil(5.6) = **6** replicas. The scale-up policy allows up to +4 per minute, so 6 is reached in one step.
- If load later falls to 140m per Pod across 6 Pods: 28% → ceil(6 × 28 / 70) = ceil(2.4) = 3. After the 300 s window, it drops at most 50% per minute: 6 → 3 (exactly 50%), and `minReplicas: 3` holds it there.

Remove `replicas` from the Deployment manifest when an HPA owns it, or every GitOps sync resets the count.

## 4. Pitfalls

- **No CPU requests.** HPA cannot compute utilization and shows `<unknown>`. Fix: set requests; install metrics-server.
- **Scaling on CPU for I/O-bound services.** CPU stays low while latency grows. Fix: scale on requests per second, queue depth or concurrency (custom metrics or KEDA).
- **`maxReplicas` beyond what the database can handle.** Twelve Pods × 20 connections = 240 connections. Fix: size `maxReplicas` with the DB connection budget in mind, or use a pooler like PgBouncer or RDS Proxy.
- **HPA and VPA both on CPU.** They fight. Fix: VPA recommendation mode only, or scale on different metrics.
- **No node autoscaling.** New Pods stay Pending. Fix: Cluster Autoscaler or Karpenter, plus some headroom.

## 5. Try It

1. ShipIt has 5 replicas at 84% average CPU with a 70% target. How many replicas does the HPA want?
2. Why can't a standard HPA scale a Deployment to zero, and what tool can?

<details><summary>Answer</summary>
1. ceil(5 × 84 / 70) = ceil(6.0) = 6.
2. With zero Pods there is no Pod metric to read, and `minReplicas` must be at least 1 by default. KEDA can scale to and from zero based on external event sources.
</details>

## 6. Recall

Q: What is the HPA formula?
A: desiredReplicas = ceil(currentReplicas × currentMetric / targetMetric).

Q: CPU utilization in an HPA is a percentage of what?
A: Of the Pods' CPU requests, not of node capacity or limits.

Q: What does Karpenter or the Cluster Autoscaler do?
A: Adds nodes when Pods are Pending for lack of resources and removes underused nodes.

Q: Why is there a scale-down stabilization window?
A: To avoid flapping: replicas are only removed after the lower recommendation holds for the window (300 s by default).

@@ 3 | TOPIC | Graceful shutdown, PodDisruptionBudgets and topology spread | Zero-downtime termination, preStop, PDBs for drains, and spreading across nodes and zones | SHOULD
# Graceful shutdown, PodDisruptionBudgets and topology spread

## 1. In Simple Words

**Analogy: a restaurant closing one section at a time.** Before closing a section, the host stops seating new guests there (out of endpoints), waits for current diners to finish (graceful shutdown), and never closes more sections than the rule allows so the restaurant stays open (PodDisruptionBudget). Sections are spread across both floors, so a broken lift does not close everything (topology spread).

| Restaurant | Kubernetes |
|---|---|
| Stop seating new guests | Pod removed from Service endpoints |
| Let diners finish | SIGTERM handling, graceful shutdown |
| A short pause before turning off the lights | `preStop` sleep |
| "At most one section closed at a time" | PodDisruptionBudget |
| Sections on both floors | Topology spread across zones and nodes |

Pods are deleted all the time: rollouts, node upgrades, autoscaler consolidation. These three tools make sure deletions never become outages.

## 2. How It Works

**The shutdown race.** When a Pod is deleted, two things start in parallel: (a) the kubelet runs `preStop` and sends SIGTERM; (b) endpoints are updated and every node's kube-proxy and the ingress controller remove the Pod. If (a) wins, the app stops while some proxies still send it requests, giving 502s. The fix is a short `preStop` delay (5–10 s) so routing catches up before the app stops accepting connections. Kubernetes 1.29+ has a native `sleep` action for `preStop` (verify current version); otherwise use `exec` with `sleep` (needs a shell in the image).

**Inside the app:** Spring Boot's `server.shutdown=graceful` stops accepting new requests and waits for in-flight ones up to `spring.lifecycle.timeout-per-shutdown-phase`. Budget: `preStop` + app drain must be less than `terminationGracePeriodSeconds`.

**Voluntary versus involuntary disruptions.** Node drains, upgrades and autoscaler scale-downs are voluntary and use the Eviction API, which respects PDBs. Node crashes are involuntary; PDBs cannot prevent them, only spreading and replicas help.

**PodDisruptionBudget:** `minAvailable` or `maxUnavailable` (number or percentage) for Pods matching a selector. A drain waits rather than violating it. Note PDBs do not limit Deployment rolling updates; `maxUnavailable` in the Deployment strategy does that.

**Topology spread constraints** distribute replicas across a topology key: `topology.kubernetes.io/zone` or `kubernetes.io/hostname`. `maxSkew: 1` means the replica counts per domain differ by at most one. `whenUnsatisfiable: DoNotSchedule` is a hard rule; `ScheduleAnyway` is a preference.

## 3. Worked Example

ShipIt's Pod template additions and its PDB:

```yaml
spec:
  terminationGracePeriodSeconds: 45
  topologySpreadConstraints:
    - maxSkew: 1
      topologyKey: topology.kubernetes.io/zone
      whenUnsatisfiable: ScheduleAnyway
      labelSelector:
        matchLabels:
          app.kubernetes.io/name: shipit-api
    - maxSkew: 1
      topologyKey: kubernetes.io/hostname
      whenUnsatisfiable: ScheduleAnyway
      labelSelector:
        matchLabels:
          app.kubernetes.io/name: shipit-api
  containers:
    - name: api
      image: ghcr.io/shipit-demo/shipit-api:sha-3f9c2ab
      lifecycle:
        preStop:
          sleep:
            seconds: 10
```

```yaml
apiVersion: policy/v1
kind: PodDisruptionBudget
metadata:
  name: shipit-api
  namespace: shipit
spec:
  maxUnavailable: 1
  selector:
    matchLabels:
      app.kubernetes.io/name: shipit-api
```

Timeline when a ShipIt Pod is evicted during a node drain:

| Time | Event |
|---|---|
| 0 s | Eviction allowed by the PDB (only 1 Pod may be down). Pod marked Terminating; endpoint removal starts; `preStop` sleeps |
| 0–10 s | Proxies stop routing to the Pod; in-flight requests keep being served |
| 10 s | SIGTERM; Spring stops accepting new connections and drains, up to 20 s (`timeout-per-shutdown-phase`) |
| ≤ 30 s | JVM exits 0 or 143 |
| 45 s | SIGKILL deadline, never reached in the normal case |

With 6 replicas across 3 zones, the spread gives 2 per zone; losing a zone leaves 4 serving Pods while replacements start. The drain moves Pods one at a time because of the PDB.

## 4. Pitfalls

- **No preStop delay.** Brief 502s on every rollout. Fix: a 5–10 s `preStop` sleep.
- **Grace period shorter than preStop plus drain.** SIGKILL cuts requests. Fix: `terminationGracePeriodSeconds` greater than the sum.
- **PDB with `minAvailable` equal to replicas** (or `maxUnavailable: 0`). Drains hang forever and cluster upgrades get stuck. Fix: allow at least one disruption.
- **All replicas on one node or zone.** One failure takes everything. Fix: topology spread or anti-affinity.
- **Hard `DoNotSchedule` spread with too few nodes.** Pods stay Pending. Fix: `ScheduleAnyway` unless you need the guarantee.

## 5. Try It

1. With 5 replicas and `minAvailable: 60%`, how many Pods can a drain evict at once?
2. Run a load test (`hey` or `k6`) against ShipIt while doing `kubectl rollout restart`. Compare error counts with and without the `preStop` sleep.

<details><summary>Answer</summary>
1. 60% of 5 = 3 must stay available, so 2 may be evicted at the same time.
2. Without the sleep you usually see a few 502 or connection-reset errors per Pod replaced; with it, typically none.
</details>

## 6. Recall

Q: Why add a `preStop` sleep to a web service?
A: Endpoint removal and SIGTERM happen in parallel; a short sleep lets proxies stop routing to the Pod before it stops accepting connections.

Q: What does a PodDisruptionBudget protect against?
A: Voluntary disruptions such as node drains taking down too many Pods at once; it cannot prevent node crashes.

Q: What does `maxSkew: 1` mean in a topology spread constraint?
A: The number of matching Pods in any two topology domains may differ by at most one.

Q: How must the grace period relate to preStop and app drain time?
A: `terminationGracePeriodSeconds` must exceed the preStop delay plus the app's drain time, or SIGKILL interrupts requests.

@@ 2 | MODULE | Storage, access control and troubleshooting | Persistent volumes, RBAC with ServiceAccounts, and a systematic debugging playbook | MUST
# Storage, access control and troubleshooting

Three practical skills close out Kubernetes core. Storage: how a Pod gets a disk that outlives it, through PersistentVolumeClaims and StorageClasses, and why ShipIt's production database lives outside the cluster anyway. Access control: how RBAC decides what people, pipelines and Pods may do, with ServiceAccounts as the identity of workloads (including access to AWS through IRSA or Pod Identity). Troubleshooting: a step-by-step playbook for Pending, CrashLoopBackOff, ImagePullBackOff, OOMKilled and "the Service doesn't answer", including ephemeral debug containers for distroless images.

@@ 3 | TOPIC | Persistent storage: PV, PVC and StorageClass | Dynamic provisioning, access modes, reclaim policies, CSI drivers and volume binding | MUST
# Persistent storage: PV, PVC and StorageClass

## 1. In Simple Words

**Analogy: renting a storage unit.** You fill out a request form saying "I need 20 m², climate controlled" (PersistentVolumeClaim). The facility has unit types with price lists (StorageClasses) and either has a unit ready or builds one on demand (dynamic provisioning). The unit you get (PersistentVolume) is yours until you cancel, and the contract says whether it is emptied or kept after you leave (reclaim policy).

| Storage facility | Kubernetes |
|---|---|
| Request form | PVC (size, access mode, class) |
| Unit types and price list | StorageClass (gp3 SSD, io2, EFS) |
| The actual unit | PV (an EBS volume, an EFS share) |
| Building a unit on demand | Dynamic provisioning by a CSI driver |
| Emptied or kept after you leave | `reclaimPolicy: Delete` or `Retain` |

Pods ask for storage through a PVC. A StorageClass tells the CSI driver how to create a real disk to satisfy it.

## 2. How It Works

**Objects**
- **PersistentVolume (PV)**: a piece of storage in the cluster, cluster-scoped.
- **PersistentVolumeClaim (PVC)**: a namespaced request for storage; binds one-to-one to a PV.
- **StorageClass**: provisioner (CSI driver), parameters (disk type, IOPS, encryption), reclaim policy, binding mode, whether expansion is allowed.

**Access modes**

| Mode | Meaning | Example backends |
|---|---|---|
| `ReadWriteOnce` (RWO) | Mounted read-write by one node | EBS, most block storage |
| `ReadWriteOncePod` | One Pod only | CSI drivers that support it |
| `ReadOnlyMany` (ROX) | Many nodes, read-only | NFS, EFS |
| `ReadWriteMany` (RWX) | Many nodes read-write | EFS, NFS, CephFS |

**Binding mode.** `WaitForFirstConsumer` delays creating the disk until a Pod is scheduled, so the disk is created in the same availability zone as the Pod. EBS volumes are zonal; with `Immediate` binding you can end up with a disk in zone A and a Pod forced to zone B.

**Reclaim policy.** `Delete` (default for dynamic provisioning) deletes the disk when the PVC is deleted; `Retain` keeps it for manual recovery. Use `Retain` or snapshots for anything you cannot lose.

**StatefulSets** create one PVC per replica from `volumeClaimTemplates` (`data-postgres-0`, `data-postgres-1`). Deleting the StatefulSet does not delete these PVCs by default.

**Snapshots and expansion.** `VolumeSnapshot` objects (with CSI snapshot support) create point-in-time copies; `allowVolumeExpansion: true` lets you grow a PVC by editing its size.

## 3. Worked Example

A gp3 StorageClass on EKS and a dev Postgres StatefulSet for ShipIt:

```yaml
apiVersion: storage.k8s.io/v1
kind: StorageClass
metadata:
  name: gp3
provisioner: ebs.csi.aws.com
parameters:
  type: gp3
  encrypted: "true"
reclaimPolicy: Retain
volumeBindingMode: WaitForFirstConsumer
allowVolumeExpansion: true
---
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: postgres
  namespace: shipit-dev
spec:
  serviceName: postgres
  replicas: 1
  selector:
    matchLabels:
      app.kubernetes.io/name: postgres
  template:
    metadata:
      labels:
        app.kubernetes.io/name: postgres
    spec:
      containers:
        - name: postgres
          image: postgres:16
          env:
            - name: POSTGRES_DB
              value: shipit
            - name: PGDATA
              value: /var/lib/postgresql/data/pgdata
            - name: POSTGRES_PASSWORD
              valueFrom:
                secretKeyRef:
                  name: shipit-db
                  key: password
          ports:
            - containerPort: 5432
          volumeMounts:
            - name: data
              mountPath: /var/lib/postgresql/data
  volumeClaimTemplates:
    - metadata:
        name: data
      spec:
        accessModes: ["ReadWriteOnce"]
        storageClassName: gp3
        resources:
          requests:
            storage: 20Gi
```

What happens:
1. The StatefulSet creates PVC `data-postgres-0` (20 Gi, gp3). It stays `Pending` until the Pod is scheduled (`WaitForFirstConsumer`).
2. The scheduler places `postgres-0` in, say, zone `eu-west-1b`; the EBS CSI driver creates an encrypted gp3 volume in `eu-west-1b` and a PV bound to the PVC.
3. If `postgres-0` is deleted, the replacement mounts the same volume, so data survives. It must run in `eu-west-1b`, since EBS cannot attach across zones.
4. `PGDATA` points to a subdirectory because a fresh ext4 volume has a `lost+found` folder that makes `initdb` refuse the mount root.

In production ShipIt uses Amazon RDS (Phase 8), and this StatefulSet is for dev only.

## 4. Pitfalls

- **`Immediate` binding with zonal disks.** Pods become unschedulable. Fix: `WaitForFirstConsumer`.
- **`reclaimPolicy: Delete` on important data.** Deleting a namespace deletes the disks. Fix: `Retain`, snapshots and backups.
- **Expecting RWX from EBS.** Fix: EFS (or another file system) for shared read-write volumes.
- **Treating PVs as backups.** Fix: VolumeSnapshots, database-level backups, and restore drills.
- **Mounting a volume at a database's data root that contains `lost+found`.** Fix: a subdirectory via `PGDATA` or `subPath`.

## 5. Try It

1. On kind (which ships a local-path StorageClass), create a PVC of 1 Gi and a Pod that writes a file to it. Delete and recreate the Pod. Is the file still there?
2. Why is a StatefulSet Pod with an EBS volume tied to one availability zone?

<details><summary>Answer</summary>
1. Yes, the PVC and its PV persist independently of the Pod (on kind, the data lives on the node's local path).
2. EBS volumes exist in a single zone and can only attach to instances in that zone, so the Pod must be scheduled there.
</details>

## 6. Recall

Q: What is the relationship between a PV, a PVC and a StorageClass?
A: A PVC requests storage; a StorageClass tells the provisioner how to create it; the resulting PV is the actual storage bound to that PVC.

Q: Why use `volumeBindingMode: WaitForFirstConsumer`?
A: It delays disk creation until a Pod is scheduled, so zonal disks are created in the Pod's zone.

Q: What does `reclaimPolicy: Retain` do?
A: Keeps the underlying volume when the PVC is deleted, allowing manual recovery.

Q: Which access mode allows many nodes to write to one volume?
A: `ReadWriteMany`, supported by shared file systems such as EFS or NFS, not by EBS.

@@ 3 | TOPIC | RBAC and ServiceAccounts | Roles, ClusterRoles, bindings, workload identity, least privilege, and access to AWS from Pods | MUST
# RBAC and ServiceAccounts

## 1. In Simple Words

**Analogy: job descriptions and staff badges.** A job description lists what a role may do ("read invoices, approve refunds up to 100"). A badge assignment says which person holds that role, and in which department. Machines have badges too: the vending machine may access the payment network, nothing else.

| Office | Kubernetes RBAC |
|---|---|
| Job description for one department | Role (namespaced) |
| Company-wide job description | ClusterRole |
| Assigning a badge to a person | RoleBinding / ClusterRoleBinding |
| Staff member | User or Group (from the cluster's authentication) |
| Machine's badge | ServiceAccount, the identity of a Pod |

RBAC answers "may this identity do this verb on this resource here?". Everything is denied unless a binding allows it.

## 2. How It Works

**Rules** are combinations of `apiGroups`, `resources`, optional `resourceNames` and `verbs` (`get`, `list`, `watch`, `create`, `update`, `patch`, `delete`). There are no deny rules; permissions only add up.

| Object | Scope | Grants |
|---|---|---|
| Role + RoleBinding | One namespace | Permissions in that namespace |
| ClusterRole + RoleBinding | One namespace | Reuse a cluster-wide definition in one namespace |
| ClusterRole + ClusterRoleBinding | Whole cluster | Cluster-wide permissions, including cluster-scoped resources |

Built-in ClusterRoles: `view`, `edit`, `admin`, `cluster-admin`.

**Who are the subjects?** Kubernetes has no user database. Humans authenticate through the provider (on EKS: IAM principals mapped through access entries or the older `aws-auth` ConfigMap; elsewhere OIDC). Groups come from the identity provider. Pods use **ServiceAccounts**: every namespace has `default`, and each Pod gets a short-lived, auto-rotated token projected into it.

**Least privilege for workloads.**
- Most apps (ShipIt included) need **no** Kubernetes API access. Give them a dedicated ServiceAccount with no bindings and set `automountServiceAccountToken: false`.
- Controllers and CI deployers get narrowly scoped Roles.
- Dangerous verbs: `create pods` (can mount any Secret in the namespace), `get secrets`, `escalate`, `bind`, `impersonate`, and wildcards.

**Cloud access from Pods.** On EKS, a ServiceAccount can be linked to an IAM role through **IRSA** (IAM Roles for Service Accounts, using an OIDC provider and an annotation) or **EKS Pod Identity** (an association managed by EKS). The Pod gets temporary AWS credentials; no access keys in Secrets. GKE and AKS have equivalent workload identity features.

## 3. Worked Example

ShipIt's ServiceAccount for S3 access (invoice PDFs) with no Kubernetes permissions, plus a read-only Role for the support team:

```yaml
apiVersion: v1
kind: ServiceAccount
metadata:
  name: shipit-api
  namespace: shipit
  annotations:
    eks.amazonaws.com/role-arn: arn:aws:iam::111122223333:role/shipit-api-invoices
automountServiceAccountToken: false
---
apiVersion: rbac.authorization.k8s.io/v1
kind: Role
metadata:
  name: shipit-support-readonly
  namespace: shipit
rules:
  - apiGroups: [""]
    resources: ["pods", "pods/log", "services", "events"]
    verbs: ["get", "list", "watch"]
  - apiGroups: ["apps"]
    resources: ["deployments", "replicasets"]
    verbs: ["get", "list", "watch"]
---
apiVersion: rbac.authorization.k8s.io/v1
kind: RoleBinding
metadata:
  name: shipit-support-readonly
  namespace: shipit
subjects:
  - kind: Group
    name: shipit-support
    apiGroup: rbac.authorization.k8s.io
roleRef:
  kind: Role
  name: shipit-support-readonly
  apiGroup: rbac.authorization.k8s.io
```

The Deployment sets `serviceAccountName: shipit-api`. Check permissions without trial and error:

```bash
kubectl auth can-i list pods -n shipit --as=jane --as-group=shipit-support            # yes
kubectl auth can-i get secrets -n shipit --as=jane --as-group=shipit-support          # no
kubectl auth can-i list pods -n shipit --as=system:serviceaccount:shipit:shipit-api   # no
```

The support group can read Pods, logs and Deployments but not Secrets, and cannot change anything. ShipIt's ServiceAccount has no Kubernetes permissions, yet the AWS SDK in ShipIt picks up temporary credentials for the `shipit-api-invoices` IAM role. (With IRSA the IAM credentials come from a separate projected token, so `automountServiceAccountToken: false` does not break them; verify for your setup.)

## 4. Pitfalls

- **Binding `cluster-admin` to CI or apps.** One leaked token owns the cluster. Fix: narrowly scoped Roles per namespace; GitOps so CI does not need cluster credentials at all.
- **Using the `default` ServiceAccount.** Any permission added to it applies to every Pod in the namespace. Fix: one ServiceAccount per workload.
- **Granting `create pods` casually.** It implies access to every Secret in the namespace. Fix: treat it as highly privileged.
- **Wildcards (`*`) in rules.** They include future resources. Fix: list resources and verbs explicitly.
- **AWS access keys in Kubernetes Secrets.** Fix: IRSA or EKS Pod Identity.

## 5. Try It

1. Write a Role that lets a CI deployer patch only the `shipit-api` Deployment in `shipit-staging`.
2. Why is `ClusterRole` + `RoleBinding` a useful combination?

<details><summary>Answer</summary>
1. `apiGroups: ["apps"]`, `resources: ["deployments"]`, `resourceNames: ["shipit-api"]`, `verbs: ["get", "patch"]`, in a Role in `shipit-staging`, bound to the CI identity with a RoleBinding.
2. You define common permissions once (for example `view`) and grant them per namespace without creating cluster-wide access.
</details>

## 6. Recall

Q: What is the difference between a Role and a ClusterRole?
A: A Role grants permissions within one namespace; a ClusterRole is defined cluster-wide and can grant cluster-scoped or all-namespace access, or be bound per namespace.

Q: What is a ServiceAccount?
A: The identity a Pod uses to talk to the Kubernetes API (and, through IRSA or Pod Identity, to cloud APIs).

Q: How do you check whether an identity has a permission?
A: `kubectl auth can-i <verb> <resource> -n <ns> --as=<user>` (and `--as-group` for groups).

Q: How should Pods on EKS get AWS credentials?
A: Through IRSA or EKS Pod Identity, which give temporary credentials for an IAM role linked to the ServiceAccount, instead of stored access keys.

@@ 3 | TOPIC | Troubleshooting Pods and Services | A systematic playbook for Pending, CrashLoopBackOff, ImagePullBackOff, OOMKilled and unreachable Services | MUST
# Troubleshooting Pods and Services

## 1. In Simple Words

**Analogy: a doctor's differential diagnosis.** A good doctor doesn't guess. She checks vital signs, asks what changed, orders the right test for each suspicion, and rules causes out one by one. A Pod's status is the symptom; events, logs and descriptions are the tests.

| Doctor | Kubernetes |
|---|---|
| Symptom | Pod status: Pending, CrashLoopBackOff, ImagePullBackOff |
| Patient history | `kubectl describe` events, recent deploys |
| Blood test | `kubectl logs`, `--previous` |
| Scan | `kubectl get -o yaml`, metrics |
| Examination with instruments | `kubectl exec`, `kubectl debug` |

Every Pod problem falls into a few buckets. Learn the bucket from the status, then use the matching command.

## 2. How It Works

**The playbook**

| Status | Meaning | First commands | Common causes |
|---|---|---|---|
| `Pending` | Not scheduled or volume not ready | `kubectl describe pod` → Events | Insufficient CPU/memory, taints without tolerations, node selector or affinity mismatch, PVC Pending, quota exceeded |
| `ContainerCreating` (stuck) | Scheduled, setup failing | `describe pod` | Volume attach failure, missing Secret or ConfigMap, CNI out of IPs |
| `ImagePullBackOff` / `ErrImagePull` | Cannot pull the image | `describe pod` | Typo in tag, private registry without `imagePullSecrets` or node IAM permissions, rate limits, wrong architecture |
| `CrashLoopBackOff` | Container starts then exits repeatedly | `kubectl logs --previous`, `describe` (Last State, exit code) | App error on start (bad config, DB unreachable), liveness probe killing it, wrong command |
| `OOMKilled` (exit 137) | Exceeded memory limit | `describe pod`, metrics | Limit too low, heap percentage too high, leak |
| `Running` but not `Ready` | Readiness probe failing | `describe` (probe events), `logs` | Wrong probe path or port, dependency down, slow start |
| `Evicted` | Node pressure | `describe pod`, node conditions | Node out of memory or disk; BestEffort Pods first |
| Service not answering | Routing problem | `kubectl get endpointslices`, test from a Pod | Selector mismatch, no Ready Pods, wrong `targetPort`, NetworkPolicy |

**Key commands**

```bash
kubectl get pods -n shipit -o wide
kubectl describe pod <pod> -n shipit
kubectl logs <pod> -n shipit -c api --previous
kubectl get events -n shipit --sort-by=.lastTimestamp
kubectl debug -it <pod> -n shipit --image=busybox:1.36 --target=api
kubectl run tmp --rm -it -n shipit --image=busybox:1.36 --restart=Never -- sh
```

**Ephemeral debug containers.** Distroless images have no shell. `kubectl debug --target=api` adds a temporary container with tools to the running Pod, sharing the target's process namespace, so you can inspect processes and the network without rebuilding the image.

**Ask "what changed?"** Most incidents follow a change: a deploy, a config change, a node upgrade, a certificate expiry. Check `kubectl rollout history` and your GitOps history early.

## 3. Worked Example

After a deploy, ShipIt Pods show `CrashLoopBackOff`.

```bash
kubectl get pods -n shipit
# NAME                          READY   STATUS             RESTARTS      AGE
# shipit-api-7d9c6b5f4d-2xk8p   0/1     CrashLoopBackOff   4 (30s ago)   3m

kubectl describe pod shipit-api-7d9c6b5f4d-2xk8p -n shipit
# Last State:  Terminated
#   Reason:    Error
#   Exit Code: 1

kubectl logs shipit-api-7d9c6b5f4d-2xk8p -n shipit --previous | tail -5
# ... org.postgresql.util.PSQLException: FATAL: password authentication failed for user "shipit"
```

Reasoning:
1. Exit code 1 with reason `Error` means the app exited by itself, not a probe kill (that would show liveness events) and not memory (that would be 137 / `OOMKilled`).
2. The previous container's log shows the database rejected the password.
3. What changed? The deploy also rotated the `shipit-db` Secret, but the RDS password was not updated. Fix the Secret (or the database password), then `kubectl rollout restart deployment/shipit-api -n shipit`.

A second case: Pods `Pending` with event `0/3 nodes are available: 3 Insufficient memory`. The new release raised the memory request from 1 Gi to 4 Gi. Either revert the request, or let the node autoscaler add capacity.

Because the rolling update used `maxUnavailable: 0`, the old ReplicaSet kept serving the whole time: the bad release never took traffic. Good defaults turn a broken deploy into a non-event.

## 4. Pitfalls

- **Reading only current logs of a crashing container.** They are empty or from the new attempt. Fix: `--previous`.
- **Ignoring events.** Scheduling, probe and pull errors appear only there. Fix: `describe` and `get events` first.
- **Debugging from your laptop.** Network paths differ. Fix: test from a Pod in the same namespace.
- **Restarting things before collecting evidence.** Fix: capture `describe`, logs and events, then act.
- **Installing tools into production images for debugging.** Fix: `kubectl debug` ephemeral containers.

## 5. Try It

1. Deploy ShipIt with image tag `sha-doesnotexist`. Which status appears and what does `describe` say?
2. A Pod is `Running` but `0/1` Ready and the Service has no endpoints. Where do you look first?

<details><summary>Answer</summary>
1. `ErrImagePull` then `ImagePullBackOff`; the events show `Failed to pull image ... not found` (or `manifest unknown`).
2. `kubectl describe pod` for readiness probe failure events (path, port, status code), then the app logs.
</details>

## 6. Recall

Q: What does a `Pending` Pod usually indicate, and where do you look?
A: The scheduler could not place it (resources, taints, affinity, PVC); the reason is in `kubectl describe pod` events.

Q: How do you see logs from a container that already crashed?
A: `kubectl logs <pod> --previous`.

Q: How do you debug a distroless container with no shell?
A: Attach an ephemeral debug container with `kubectl debug -it <pod> --image=busybox --target=<container>`.

Q: A Service has no endpoints. What are the two usual causes?
A: The selector does not match the Pod labels, or no matching Pod is Ready.
