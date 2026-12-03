@@ 1 | MODULE | Phase 1 — DevOps Foundations | Culture, DORA metrics, the ShipIt project, Linux and shell essentials, Git workflows |
# Phase 1: DevOps Foundations

This phase sets up everything the rest of the plan stands on. You already write Spring Boot and Node.js services; DevOps is about getting that code to users quickly, safely and repeatedly, then keeping it healthy. Before touching Docker or Kubernetes you need three things: a shared idea of what "good delivery" means (DevOps culture and the DORA metrics), comfort with the Linux machine your containers really run on (processes, signals, shell scripts, network tools), and a Git workflow that lets a pipeline build every change.

You also meet **ShipIt**, the running example: a Spring Boot order API with a Postgres database. In this phase it is a JAR on a laptop. By the capstone it is a signed container image, deployed to Kubernetes by a GitOps pipeline, with dashboards, alerts and a rollback plan.

```mermaid
flowchart LR
    A["DevOps culture"] --> B["DORA metrics"]
    B --> C["ShipIt project"]
    C --> D["Linux processes and signals"]
    D --> E["Shell scripting"]
    E --> F["Network toolbox"]
    F --> G["Git workflows"]
```

**Prerequisites:** a terminal (Linux, macOS or WSL2 on Windows), Git, JDK 21 and Maven or Gradle.

@@ 2 | MODULE | DevOps culture and measurement | What DevOps means, how to measure delivery, and the ShipIt running example | MUST
# DevOps culture and measurement

DevOps started as a reaction to a wall between developers, who were rewarded for shipping change, and operations, who were rewarded for stability. The two goals looked opposed. Years of industry research showed they are not: teams that deploy more often also tend to fail less and recover faster, because small changes are easier to test, review and undo.

These three topics give you the vocabulary (CALMS, the "three ways"), the scoreboard (the four DORA metrics) and the project you will improve throughout the plan. Read them before the tooling phases so you know *why* each tool exists: every later tool should move at least one DORA metric in the right direction.

@@ 3 | TOPIC | What DevOps is and is not | CALMS, the three ways, you build it you run it, and common myths | MUST
# What DevOps is and is not

## 1. In Simple Words

**Analogy: a restaurant kitchen and its dining room.** In a badly run restaurant, cooks push plates through a hatch and never hear whether diners liked the food; waiters take complaints but cannot change the recipe. In a good one, the chef walks the floor, the waiters taste new dishes before service, and the whole team reviews the night together.

| Restaurant | Software |
|---|---|
| Cooks who never see diners | Developers who "throw code over the wall" |
| Waiters handling complaints | Operations handling incidents |
| Chef tasting and walking the floor | Developers owning code in production |
| Prep stations and checklists | Automation: pipelines, infrastructure as code |
| Nightly review | Blameless postmortems |

DevOps is a way of working where the people who build a service also share responsibility for releasing and running it. Tools support it, but the core is shared goals, fast feedback and automation of repetitive work.

## 2. How It Works

**CALMS** is a common checklist for a DevOps transformation:

| Letter | Meaning | What it looks like for ShipIt |
|---|---|---|
| C | Culture | Devs are on the on-call rota; incidents get blameless reviews |
| A | Automation | Every commit is built, tested and packaged by a pipeline |
| L | Lean | Small batches; work in progress is limited; no week-long branches |
| M | Measurement | DORA metrics and SLOs are visible on a dashboard |
| S | Sharing | Runbooks, dashboards and pipeline code live in the repo for everyone |

**The three ways** (from the DevOps literature) describe the flow of work:
1. **Flow**: make work move fast from commit to production. Small changes, automated builds, no manual hand-offs.
2. **Feedback**: make problems visible quickly. Tests in the pipeline, monitoring and alerts in production.
3. **Continual learning**: experiment, review failures without blame, and turn lessons into automation.

**"You build it, you run it."** The team that writes ShipIt also owns its pager, its dashboards and its deploy pipeline. This changes behaviour: if you are woken at 3 a.m. by a missing readiness probe, you add it.

**Platform engineering** is the current answer to "every team cannot be expert in everything". A platform team builds paved roads (a standard pipeline template, a Helm chart, a cluster) and product teams consume them self-service. DevOps is the culture; the platform is the product that makes it cheap.

**Where SRE fits.** Site Reliability Engineering is one concrete way to practise DevOps: it adds SLOs, error budgets and a cap on manual toil. You meet SLOs in Phase 9.

## 3. Worked Example

ShipIt today (the "before" picture) and the target state you will build in this plan:

| Activity | Before | After this plan |
|---|---|---|
| Build | `mvn package` on one developer's laptop | GitHub Actions on every push |
| Package | JAR copied by `scp` | Versioned container image in a registry |
| Configure servers | Click-ops in the AWS console | Terraform modules reviewed in pull requests |
| Deploy | Friday night, manual, 2 hours | Argo CD sync, many times a day, minutes |
| Know it is broken | Customer emails support | Alert on SLO burn rate within minutes |
| After an outage | Find who to blame | Blameless postmortem with action items |

Notice that each row replaces a manual, risky step with an automated, repeatable one, and each change shortens a feedback loop.

## 4. Pitfalls

- **"DevOps is a job title or a team."** A separate "DevOps team" that runs all deploys just rebuilds the wall. Fix: put delivery skills inside product teams and have a platform team provide tools, not tickets.
- **Buying tools first.** Kubernetes will not fix a team that deploys once a quarter out of fear. Fix: measure first (DORA), then pick the tool that removes the biggest bottleneck.
- **Automating a broken process.** A pipeline that automates a three-approval change board is still slow. Fix: simplify the process, then automate it.
- **Blame after incidents.** People hide mistakes, so you never learn. Fix: blameless postmortems that ask "what made this easy to get wrong?"
- **Ignoring toil.** Repeating the same manual fix every week is a signal. Fix: track toil and automate the top item each sprint.

## 5. Try It

1. Pick a service you work on. Fill in the "before" column of the table above for it, honestly.
2. Which single row would save the most pain if automated first, and why?

<details><summary>Answer</summary>
There is no single right answer. Usually the best first step is an automated build and test on every push (CI), because every later improvement (images, deploys, GitOps) needs a trusted, repeatable build artifact.
</details>

## 6. Recall

Q: What does CALMS stand for?
A: Culture, Automation, Lean, Measurement and Sharing: a checklist for a DevOps adoption.

Q: What are the "three ways" of DevOps?
A: Flow (fast path from commit to production), feedback (detect problems quickly) and continual learning (experiment and learn from failure).

Q: What does "you build it, you run it" mean?
A: The team that writes a service also owns operating it in production, including on-call, which motivates them to build reliable software.

Q: How does platform engineering relate to DevOps?
A: A platform team builds self-service paved roads (pipelines, clusters, templates) so product teams can practise DevOps without each becoming infrastructure experts.

@@ 3 | TOPIC | DORA metrics | Deployment frequency, lead time, change failure rate, recovery time, and how to measure them | MUST
# DORA metrics

## 1. In Simple Words

**Analogy: a delivery company's dashboard.** A courier firm tracks how many parcels go out per day, how long a parcel takes from order to doorstep, how many arrive damaged, and how fast a damaged parcel is replaced. Two numbers measure speed; two measure quality.

| Courier | DORA metric |
|---|---|
| Parcels sent per day | Deployment frequency |
| Time from order to doorstep | Lead time for changes |
| Share of parcels arriving damaged | Change failure rate |
| Time to replace a damaged parcel | Failed deployment recovery time (formerly MTTR) |

The DORA metrics come from the DevOps Research and Assessment programme, which surveyed thousands of teams. They found that speed and stability go together: top performers score well on all four.

## 2. How It Works

| Metric | Definition | How to measure it |
|---|---|---|
| Deployment frequency | How often you deploy to production | Count successful production deploys per day/week from the CD tool |
| Lead time for changes | Time from commit to that commit running in production | Deploy timestamp minus commit timestamp, take the median |
| Change failure rate | Share of deployments that cause a failure needing a fix (rollback, hotfix, patch) | Failed deploys / total deploys |
| Failed deployment recovery time | How long it takes to restore service after a failed deployment | Incident resolved time minus incident start, median |

**Throughput vs stability.** The first two are throughput; the last two are stability. Gaming one at the cost of another is easy (deploy ten times a day, but break half of them), which is why you track all four together.

**Performance bands.** The yearly State of DevOps report groups teams into clusters, roughly "elite/high" (on-demand deploys, lead time under a day, recovery under an hour) down to "low" (monthly or rarer deploys, lead time of months). The exact thresholds and cluster names change between report years (verify current version), so use them as direction, not as a target to hit to the minute.

**Recent additions.** Newer reports also discuss **reliability** (meeting your availability and latency goals) and a fifth metric for **rework rate** (unplanned deployments to fix user-facing bugs). Treat these as companions to the four core metrics (verify current version).

**What moves the metrics:**
- Small batch size and trunk-based development reduce lead time and failure rate.
- Automated tests and deployment pipelines raise frequency.
- Good monitoring, fast rollback and feature flags shorten recovery time.

## 3. Worked Example

ShipIt deploy log for one week (all times UTC):

| Deploy | Commit time | Deploy time | Result |
|---|---|---|---|
| D1 | Mon 09:00 | Mon 15:00 | OK |
| D2 | Tue 10:00 | Wed 10:00 | Failed, rolled back after 40 min |
| D3 | Wed 11:00 | Wed 13:00 | OK |
| D4 | Thu 08:00 | Thu 12:00 | OK |
| D5 | Fri 09:00 | Fri 11:00 | Failed, hotfix after 2 h |

Work it out:
- **Deployment frequency** = 5 per week (1 per working day).
- **Lead times** = 6 h, 24 h, 2 h, 4 h, 2 h. Sorted: 2, 2, 4, 6, 24. **Median = 4 h**. (The mean is 7.6 h; the median is preferred because one slow change distorts the mean.)
- **Change failure rate** = 2 / 5 = **40%**.
- **Recovery times** = 40 min and 120 min. **Median = 80 min** (with two values the median is their average).

Interpretation: throughput is decent, but 40% failures is high. The next investment for ShipIt is better testing in CI (Phase 7) and safer rollouts (canary), not faster deploys.

## 4. Pitfalls

- **Using metrics to rank individuals.** People will game them. Fix: report DORA metrics per team or service, and use them to find bottlenecks.
- **Measuring lead time from ticket creation.** That mixes in product planning time. Fix: start the clock at the first commit (or merge) of the change.
- **Counting every deploy to staging.** Only production deploys count. Fix: tag the production deploy step in the pipeline and count that.
- **Not defining "failure".** Teams argue whether a minor bug counts. Fix: write a rule, for example "any deploy followed by a rollback, hotfix or incident within 24 h".
- **Chasing frequency alone.** Fix: always look at the stability pair next to it.

## 5. Try It

1. Another week for ShipIt: lead times 1 h, 3 h, 3 h, 5 h, 30 h, 2 h; one of the six deploys failed and took 25 minutes to recover. Compute median lead time and change failure rate.

<details><summary>Answer</summary>
Sorted lead times: 1, 2, 3, 3, 5, 30. With six values the median is the average of the 3rd and 4th: (3 + 3) / 2 = 3 h. Change failure rate = 1 / 6, about 17%. Recovery time = 25 min.
</details>

## 6. Recall

Q: What are the four DORA metrics?
A: Deployment frequency, lead time for changes, change failure rate and failed deployment recovery time (formerly MTTR).

Q: Which DORA metrics measure throughput and which measure stability?
A: Deployment frequency and lead time measure throughput; change failure rate and recovery time measure stability.

Q: Why use the median for lead time rather than the mean?
A: One unusually slow change pulls the mean up a lot, while the median shows the typical change.

Q: What key finding of DORA research challenges the speed-versus-stability trade-off?
A: High performers deploy more often and also have lower failure rates and faster recovery, because small, automated changes are safer.

@@ 3 | TOPIC | The ShipIt running project | The Spring Boot order API, its Postgres database, environments and the journey through this plan | MUST
# The ShipIt running project

## 1. In Simple Words

**Analogy: a house you renovate room by room.** Instead of studying plumbing, wiring and roofing in the abstract, you own one house and fix one part per weekend. By the end you understand how each part connects because you did it on the same building.

| Renovation | This plan |
|---|---|
| The house | ShipIt, one Spring Boot service plus Postgres |
| Weekend jobs | Phases: containerize, orchestrate, automate, observe, secure |
| Building permits and blueprints | Terraform, Helm charts, pipelines in Git |
| Final inspection | The capstone |

ShipIt is fictional but realistic: it is the kind of service a backend engineer actually ships. Every example in the plan uses it, so configuration builds up from phase to phase.

## 2. How It Works

**The service**

| Item | Value |
|---|---|
| Name | `shipit-api` |
| Stack | Java 21, Spring Boot 3.x (verify current version), Spring Web, Spring Data JPA, Flyway, Actuator, Micrometer |
| Build | Maven, produces `target/shipit-api.jar` |
| Port | 8080 (HTTP), Actuator on the same port under `/actuator` |
| Database | PostgreSQL 16 (verify current version), database `shipit`, user `shipit` |
| Endpoints | `POST /orders`, `GET /orders/{id}`, `GET /actuator/health/liveness`, `GET /actuator/health/readiness`, `GET /actuator/prometheus` |
| Config | 12-factor style: everything from environment variables (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`) |

A small companion, `shipit-notifier` (Node.js 22), consumes order events and sends emails; it appears in a few examples to show the Node.js variant of each technique.

**Environments**

| Environment | Where | How it is deployed |
|---|---|---|
| local | Laptop, Docker Compose | `docker compose up` |
| dev | kind cluster or shared dev cluster | Argo CD, auto-sync from `main` |
| staging | EKS cluster, namespace `shipit-staging` | Argo CD, auto-sync after image tag bump |
| prod | EKS cluster, namespace `shipit` | Argo CD, canary rollout, manual promotion gate |

**Repository layout (built up during the plan)**

```text
shipit/
  app/                    # Spring Boot source, pom.xml
  Dockerfile              # Phase 2
  compose.yaml            # Phase 3
  deploy/
    k8s/                  # raw manifests, Phases 4-5
    helm/shipit-api/      # Helm chart, Phase 6
    kustomize/            # base + overlays, Phase 6
  infra/terraform/        # VPC, EKS, RDS, Phase 8
  .github/workflows/      # CI/CD pipelines, Phase 7
  docs/runbook.md         # Phase 11
```

## 3. Worked Example

The `application.yaml` that makes ShipIt container-friendly. Every value that differs per environment comes from an environment variable with a safe local default:

```yaml
server:
  port: 8080
  shutdown: graceful
spring:
  application:
    name: shipit-api
  datasource:
    url: ${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5432/shipit}
    username: ${SPRING_DATASOURCE_USERNAME:shipit}
    password: ${SPRING_DATASOURCE_PASSWORD:shipit}
  lifecycle:
    timeout-per-shutdown-phase: 20s
management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus
  endpoint:
    health:
      probes:
        enabled: true
```

What each choice buys later:
- `server.shutdown: graceful` lets in-flight requests finish when Kubernetes sends SIGTERM (Phase 5).
- Health probes give separate liveness and readiness endpoints for Kubernetes probes.
- The `prometheus` endpoint is what Prometheus scrapes (Phase 9).
- Spring Boot's relaxed binding means `SPRING_DATASOURCE_URL` as an environment variable overrides `spring.datasource.url` even without the `${...}` placeholder; the placeholders just document the defaults.

## 4. Pitfalls

- **Hard-coding environment-specific values** (database host, passwords) in `application.yaml`. Fix: environment variables or mounted config, as above.
- **Writing state to the local disk.** Containers are disposable. Fix: keep state in Postgres or object storage; treat the app as stateless.
- **One giant profile per environment** (`application-prod.yaml` with secrets inside). Fix: keep profiles for behaviour differences only, and inject secrets at runtime.
- **Logging to files.** Fix: log to stdout; the platform collects it (Phase 9).

## 5. Try It

1. Create a Spring Boot project with Web, Data JPA, PostgreSQL driver, Flyway and Actuator. Add the `application.yaml` above and an `Order` entity with `id`, `customerId`, `amountCents` and `status`.
2. Which twelve-factor principle does reading the datasource URL from an environment variable follow?

<details><summary>Answer</summary>
2. Factor III, "Config": store configuration that varies between deploys in the environment, not in the code.
</details>

## 6. Recall

Q: What is ShipIt in this plan?
A: A fictional Spring Boot 3 order API (`shipit-api`) backed by Postgres, taken from a laptop JAR to a GitOps-deployed Kubernetes service.

Q: Why does ShipIt read its datasource settings from environment variables?
A: So the same image runs unchanged in every environment, following the twelve-factor "config in the environment" rule.

Q: What does `server.shutdown: graceful` do in Spring Boot?
A: On shutdown it stops accepting new requests and waits (up to the configured timeout) for in-flight requests to finish.

Q: Why should a containerized service log to stdout instead of files?
A: The container runtime captures stdout and the platform ships it to a log store; files inside a container vanish with it.

@@ 2 | MODULE | Linux and shell essentials | Processes and signals, shell scripting for automation, and the network debugging toolbox | MUST
# Linux and shell essentials

Every container is a Linux process, and every Kubernetes node is a Linux machine. When a Pod will not stop, a health check times out, or a pipeline step fails with exit code 137, the answer is in Linux basics: processes, signals, exit codes, file permissions and networking.

This section is not a full Linux course. It covers the slice a DevOps engineer touches daily: how processes start and stop (and why PID 1 matters in containers), how to write shell scripts that fail loudly instead of silently, and which commands answer "can this thing reach that thing?". Practise in WSL2 or a Linux VM; everything here runs unchanged inside a container later.

@@ 3 | TOPIC | Processes, signals and exit codes | PIDs, SIGTERM versus SIGKILL, exit codes 0, 1, 137, 143, and systemd basics | MUST
# Processes, signals and exit codes

## 1. In Simple Words

**Analogy: closing time at a café.** The manager first says "we're closing, please finish up" (SIGTERM). Polite customers finish their coffee and leave. If someone is still there after the grace period, security walks them out mid-sip (SIGKILL). The receipt at the door says how each visit ended (exit code).

| Café | Linux |
|---|---|
| Customer | Process, with a PID |
| "Please finish up" | SIGTERM (15): can be caught and handled |
| Security escort | SIGKILL (9): cannot be caught, process dies at once |
| Receipt | Exit code (0 = success) |
| Manager who opened the café | PID 1, the parent of everything else |

Kubernetes, Docker and systemd all stop your app the same way: SIGTERM, a grace period, then SIGKILL. Graceful shutdown means handling SIGTERM well.

## 2. How It Works

**Processes.** Every process has a PID and a parent (PPID). `ps -ef` lists them, `top` or `htop` shows live usage. On a normal Linux host, PID 1 is the init system (usually **systemd**). Inside a container, PID 1 is whatever your `ENTRYPOINT` starts.

**Common signals**

| Signal | Number | Default action | Who sends it |
|---|---|---|---|
| SIGHUP | 1 | Terminate (often "reload config") | Terminal closed, `kill -HUP` |
| SIGINT | 2 | Terminate | Ctrl+C |
| SIGKILL | 9 | Kill, cannot be caught | `kill -9`, OOM killer, Kubernetes after grace period |
| SIGTERM | 15 | Terminate, can be caught | `docker stop`, Kubernetes Pod deletion, `systemctl stop` |

**Exit codes.** 0 means success; 1–125 are application errors; 126 = found but not executable; 127 = command not found. When a process is killed by signal N, the shell reports **128 + N**:
- **137** = 128 + 9 (SIGKILL). In Kubernetes this usually means the container was OOM-killed or did not stop within the grace period.
- **143** = 128 + 15 (SIGTERM). A normal stop where the app did not handle SIGTERM by exiting 0 (Java exits with 143 on SIGTERM by default).

**PID 1 is special.** The kernel does not apply default signal actions to PID 1 unless it installs a handler. A shell script running as PID 1 that does not forward signals means `docker stop` waits the full timeout and then SIGKILLs. Fixes: use the exec form of `ENTRYPOINT`, use `exec` in wrapper scripts, or run a tiny init such as `tini` (Phase 2).

**systemd basics** (for VMs and nodes):
```bash
systemctl status kubelet        # is the service running, recent log lines
systemctl restart docker        # stop then start
journalctl -u kubelet -f        # follow the service's logs
systemctl enable --now myapp    # start now and at every boot
```

## 3. Worked Example

A wrapper script that shows the PID 1 problem and its fix:

```bash
#!/usr/bin/env bash
# start.sh: wrapper used as a container entrypoint
set -euo pipefail
echo "Preparing config for ${APP_ENV:-local}"
# BAD:  java -jar /app/shipit-api.jar
#       bash stays PID 1 and does not forward SIGTERM to java.
# GOOD: exec replaces bash with java, so java becomes PID 1 and receives SIGTERM.
exec java -jar /app/shipit-api.jar
```

Watching exit codes in a shell:

```bash
sleep 300 &
pid=$!
kill -TERM "$pid"
wait "$pid"; echo "exit=$?"     # prints exit=143

sleep 300 &
pid=$!
kill -KILL "$pid"
wait "$pid"; echo "exit=$?"     # prints exit=137
```

(Run these lines interactively; under `set -e` the non-zero `wait` would stop the script.) `sleep` has no SIGTERM handler, so it dies from the signal and the shell reports 128 + 15. With SIGKILL it is 128 + 9.

## 4. Pitfalls

- **Reaching for `kill -9` first.** The app cannot flush buffers or close DB connections. Fix: send SIGTERM, wait, and only then SIGKILL.
- **Shell-form entrypoints** (`ENTRYPOINT java -jar app.jar`) wrap the app in `/bin/sh -c`, which swallows signals. Fix: exec form `["java","-jar","app.jar"]`.
- **Reading 137 as "the app crashed".** It means "killed by SIGKILL". Fix: check `kubectl describe pod` for `OOMKilled` versus a grace-period timeout.
- **Zombie processes** piling up when PID 1 never reaps children. Fix: `tini` or `docker run --init`.

## 5. Try It

1. Run `bash -c 'trap "echo got TERM; exit 0" TERM; while true; do sleep 1; done' &` then `kill -TERM %1`. What exit code does `wait` report?
2. A Pod's last state shows exit code 137 and reason `OOMKilled`. What happened?

<details><summary>Answer</summary>
1. 0, because the trap handles SIGTERM and exits cleanly (it may take up to a second, since bash runs the trap after the current `sleep` finishes).
2. The container exceeded its memory limit and the kernel's OOM killer sent SIGKILL (128 + 9 = 137).
</details>

## 6. Recall

Q: What is the difference between SIGTERM and SIGKILL?
A: SIGTERM (15) asks a process to stop and can be caught for cleanup; SIGKILL (9) cannot be caught and kills the process immediately.

Q: What does exit code 137 mean?
A: The process was killed by SIGKILL (128 + 9), commonly an OOM kill or a stop that exceeded the grace period.

Q: Why should wrapper scripts end with `exec`?
A: `exec` replaces the shell with the app so the app becomes PID 1 and receives signals such as SIGTERM directly.

Q: How do Docker and Kubernetes stop a container?
A: They send SIGTERM, wait for a grace period (10 s for `docker stop`, 30 s by default in Kubernetes), then send SIGKILL.

@@ 3 | TOPIC | Shell scripting for automation | Strict mode, quoting, functions, traps, idempotency and exit codes in pipeline scripts | MUST
# Shell scripting for automation

## 1. In Simple Words

**Analogy: a pilot's checklist.** A good checklist stops at the first failed item ("fuel pressure low: abort"), names every item precisely, and can be run twice without harm. A bad one keeps going after a warning light.

| Checklist | Shell script |
|---|---|
| Stop at a failed check | `set -e` and checked exit codes |
| No vague items | Quoted variables, no unset variables (`set -u`) |
| Reusable sub-checklists | Functions |
| Clean up the cockpit even if you abort | `trap ... EXIT` |
| Safe to run twice | Idempotent commands |

Bash is the glue of DevOps: CI steps, container entrypoints and one-off ops tasks. The danger is that bash keeps going after errors by default. Strict mode and a few habits fix most problems.

## 2. How It Works

**Strict mode**

| Setting | Effect |
|---|---|
| `set -e` | Exit when a command fails (with exceptions inside `if`, `&&`, `||`) |
| `set -u` | Error on use of an unset variable |
| `set -o pipefail` | A pipeline fails if any command in it fails, not only the last |
| `set -x` | Print each command before running it (debugging) |

**Quoting.** Always write `"$var"`. Unquoted variables are split on spaces and expanded as globs: `rm -rf $DIR/*` with an empty `DIR` becomes `rm -rf /*`. With `set -u` and quotes, the script stops instead.

**Defaults and required values**
- `${APP_ENV:-dev}`: use `dev` if unset or empty.
- `${IMAGE_TAG:?IMAGE_TAG is required}`: stop with that message if missing.

**Functions and return codes.** Functions return the exit status of their last command; use `return 1` for failure. `local` keeps variables inside the function.

**Traps** run code on exit or on a signal: `trap cleanup EXIT` always runs `cleanup`, even after a failure.

**Idempotency.** Prefer commands that are safe to repeat: `mkdir -p`, `kubectl apply` instead of `create`, `ln -sf`, "create if not exists" checks.

**Retry with backoff** is common when waiting for a service to come up.

## 3. Worked Example

A smoke-test script ShipIt's pipeline runs after each deploy:

```bash
#!/usr/bin/env bash
# smoke-test.sh: fail the pipeline if ShipIt is not healthy after a deploy
set -euo pipefail

BASE_URL="${1:?usage: smoke-test.sh <base-url>}"
MAX_TRIES="${MAX_TRIES:-10}"
TMP_DIR="$(mktemp -d)"

cleanup() { rm -rf "$TMP_DIR"; }
trap cleanup EXIT

wait_for_ready() {
  local try=1 delay=2
  while (( try <= MAX_TRIES )); do
    if curl -fsS "$BASE_URL/actuator/health/readiness" -o "$TMP_DIR/health.json"; then
      echo "ready after $try attempt(s)"
      return 0
    fi
    echo "attempt $try failed, retrying in ${delay}s" >&2
    sleep "$delay"
    try=$(( try + 1 ))
    delay=$(( delay * 2 > 30 ? 30 : delay * 2 ))
  done
  return 1
}

if ! wait_for_ready; then
  echo "ShipIt never became ready at $BASE_URL" >&2
  exit 1
fi

status=$(curl -fsS -o /dev/null -w '%{http_code}' \
  -X POST "$BASE_URL/orders" \
  -H 'Content-Type: application/json' \
  -d '{"customerId":"smoke-test","amountCents":100}')

if [[ "$status" != "201" ]]; then
  echo "POST /orders returned $status, expected 201" >&2
  exit 1
fi
echo "smoke test passed"
```

How it behaves:
- Missing argument: `${1:?...}` prints the usage and exits non-zero.
- `curl -f` makes HTTP 4xx/5xx a failure exit code, so `if curl ...` is false on a 503.
- The delay doubles 2, 4, 8, 16 and is capped at 30 seconds.
- `trap cleanup EXIT` removes the temp folder whether the test passes or fails.
- The non-zero exit makes the CI job red, which can trigger a rollback.

## 4. Pitfalls

- **No `pipefail`.** `curl ... | jq .status` succeeds even when curl fails. Fix: `set -o pipefail`.
- **Unquoted variables.** Fix: quote everything; run `shellcheck` in CI to catch it.
- **Silent `set -e` surprises.** Failures inside `if` conditions or `cmd || true` do not exit. Fix: check important results explicitly.
- **Windows line endings** in scripts committed from Windows: `bad interpreter: /usr/bin/env: 'bash\r'`. Fix: `.gitattributes` with `*.sh text eol=lf`.
- **Growing a 500-line bash script.** Fix: past roughly 100 lines with data structures, switch to Python or Go.

## 5. Try It

1. Write `wait-for-port.sh host port timeout` that exits 0 once the TCP port accepts connections and 1 after the timeout. Hint: bash's `/dev/tcp/host/port` or `nc -z`.
2. Why does `false | true; echo $?` print 0 without pipefail?

<details><summary>Answer</summary>
1. Loop with `if (exec 3<>"/dev/tcp/$host/$port") 2>/dev/null; then exit 0; fi; sleep 1` until `SECONDS` passes the timeout, then `exit 1`.
2. A pipeline's status is the status of its last command (`true`). With `set -o pipefail` it would be 1.
</details>

## 6. Recall

Q: What does `set -euo pipefail` do?
A: Exit on command failure, error on unset variables, and make a pipeline fail when any part fails.

Q: Why quote variables like `"$DIR"` in bash?
A: Unquoted variables are split on whitespace and glob-expanded, which can turn an empty or spaced value into a dangerous command.

Q: What does `${VAR:?message}` do?
A: Stops the script with the message if VAR is unset or empty, a simple way to declare required inputs.

Q: What is `trap cleanup EXIT` for?
A: It runs the cleanup function whenever the script exits, whether it succeeded or failed.

@@ 3 | TOPIC | Network debugging toolbox | DNS, ports and the commands curl, dig, ss, nc and traceroute | SHOULD
# Network debugging toolbox

## 1. In Simple Words

**Analogy: posting a parcel.** To deliver a parcel you need the address (DNS turns a name into an IP), the right door in the building (the port), an open road (routing and firewalls) and someone at the door who answers (a listening process). When a parcel fails, you check each step in order.

| Parcel delivery | Networking |
|---|---|
| Looking up the address | DNS resolution (`dig`, `nslookup`) |
| The road | Routing, firewalls, security groups (`traceroute`, `nc`) |
| The door number | TCP port |
| Someone answering | A process listening on the port (`ss -tlnp`) |
| The conversation | The HTTP request and response (`curl -v`) |

Most "it can't connect" problems in containers and Kubernetes are one of these four steps. Knowing which tool tests which step makes debugging fast.

## 2. How It Works

| Question | Tool | Example |
|---|---|---|
| What IP does this name resolve to? | `dig`, `nslookup`, `getent hosts` | `dig +short postgres.shipit.svc.cluster.local` |
| Is anything listening on this port here? | `ss` (replaces `netstat`) | `ss -tlnp` (TCP, listening, numeric, process) |
| Can I open a TCP connection there? | `nc` | `nc -zv db.internal 5432` |
| Does HTTP work, and what does it return? | `curl` | `curl -v http://localhost:8080/actuator/health` |
| Which hops does traffic take? | `traceroute`, `mtr` | `traceroute api.example.com` |
| What does the traffic look like? | `tcpdump` | `tcpdump -i any port 5432` |

**Reading the result of a connection attempt:**

| Symptom | Likely meaning |
|---|---|
| `Could not resolve host` | DNS problem: wrong name, wrong namespace, resolver down |
| `Connection refused` (fast) | Host reachable, but nothing listening on that port (or wrong port) |
| Timeout (slow) | Packets dropped: firewall, security group, NetworkPolicy, wrong route |
| HTTP 502/503 from a proxy | Proxy is up, the backend behind it is not |

**Listening address matters.** A process bound to `127.0.0.1:8080` only accepts connections from the same network namespace. Inside a container, an app bound to localhost cannot be reached through a published port. Bind to `0.0.0.0` (Spring Boot does by default).

**`/etc/hosts` and `/etc/resolv.conf`** control name lookup. In Kubernetes, `resolv.conf` contains search domains such as `shipit.svc.cluster.local`, which is why a short name like `postgres` works inside the same namespace.

## 3. Worked Example

ShipIt logs `Connection to postgres:5432 refused`. Walk the steps from a debug shell in the same network:

```bash
# 1. Does the name resolve?
getent hosts postgres
# 10.96.14.22     postgres.shipit.svc.cluster.local   -> DNS is fine

# 2. Can we open TCP to it?
nc -zv postgres 5432
# nc: connect to postgres port 5432 (tcp) failed: Connection refused

# 3. On the database host/container: is Postgres listening, and on which address?
ss -tlnp | grep 5432
# LISTEN 0 244 127.0.0.1:5432 0.0.0.0:* users:(("postgres",pid=1,fd=6))
```

Diagnosis: Postgres listens only on `127.0.0.1`, so remote connections are refused. Fix: set `listen_addresses = '*'` (the official Postgres image already does this; a hand-built image may not). After the fix `ss` shows `0.0.0.0:5432` and `nc -zv` reports `succeeded`.

Then confirm HTTP end to end:

```bash
curl -sS -o /dev/null -w '%{http_code} %{time_total}s\n' http://localhost:8080/actuator/health
# 200 0.012s
```

The exact IPs, queue numbers and timings will differ on your machine.

## 4. Pitfalls

- **Testing from the wrong place.** `curl` from your laptop proves nothing about Pod-to-Pod traffic. Fix: test from inside the same network, for example `kubectl run tmp --rm -it --image=busybox -- sh`.
- **Confusing refused with timeout.** They point to different layers. Fix: refused means "check the listener", timeout means "check firewalls and routes".
- **Using `ping` as proof.** Many networks block ICMP. Fix: test the actual TCP port with `nc` or `curl`.
- **Images without tools.** Distroless images have no shell. Fix: use an ephemeral debug container (`kubectl debug`, Phase 5).

## 5. Try It

1. Run `python -m http.server 8000 --bind 127.0.0.1` and then `ss -tlnp | grep 8000`. Restart it with `--bind 0.0.0.0`. What changes?
2. `curl http://orders-api:8080` gives "Could not resolve host" from one namespace but works from another. What is the likely cause?

<details><summary>Answer</summary>
1. The local address column changes from `127.0.0.1:8000` to `0.0.0.0:8000`, meaning it now accepts connections on every interface.
2. Short names resolve only within the same namespace through the search domains. Use `orders-api.<namespace>` or the full `orders-api.<namespace>.svc.cluster.local`.
</details>

## 6. Recall

Q: What does "connection refused" usually mean?
A: The host was reached but nothing is listening on that port (or it listens on a different address or port).

Q: What does a connection timeout usually mean?
A: Packets are being dropped on the way, typically by a firewall, security group or network policy.

Q: Which command shows which processes listen on which ports?
A: `ss -tlnp`: TCP, listening sockets, numeric addresses, with process names.

Q: Why must a containerized app bind to 0.0.0.0 rather than 127.0.0.1?
A: Localhost inside the container is only reachable from within the container's own network namespace, so published ports cannot reach it.

@@ 2 | MODULE | Git workflows for delivery | Branching models, pull requests, versioning and commit conventions that pipelines depend on | MUST
# Git workflows for delivery

A pipeline can only be as fast as the branching model feeding it. If changes live on branches for weeks, merges are painful, CI tests a version of the code nobody will deploy, and lead time grows. This section covers the branching strategies teams actually use, how pull requests and branch protection act as a quality gate, and how commit messages and semantic versioning let tools produce release notes and version numbers automatically. It is one topic because the pieces only make sense together.

@@ 3 | TOPIC | Git workflows: trunk-based, pull requests and versioning | Trunk-based versus GitFlow, branch protection, conventional commits and semantic versions | MUST
# Git workflows: trunk-based, pull requests and versioning

## 1. In Simple Words

**Analogy: a shared document versus everyone's private copy.** If five people edit private copies of a report for a month, merging them is a nightmare. If everyone makes small edits to the shared document every day, reviewed by a colleague, conflicts are tiny.

| Document editing | Git |
|---|---|
| The shared document | `main` (the trunk) |
| A small, reviewed edit | A short-lived branch plus pull request |
| Private copies for a month | Long-lived feature branches (GitFlow style) |
| "Don't publish unchecked text" rule | Branch protection: required reviews and CI checks |
| Version labels on the report (v2.1) | Git tags and semantic versions |

Trunk-based development keeps everyone close to `main`, which is what makes continuous integration and frequent deploys possible.

## 2. How It Works

**Branching models**

| Model | How it works | Good for | Cost |
|---|---|---|---|
| Trunk-based | Branches live hours to a day or two; merge to `main` often; unfinished work hidden behind feature flags | Web services with continuous delivery (ShipIt) | Needs good tests and flags |
| GitHub flow | Branch from `main`, PR, review, merge, deploy | Small teams, simple services | Almost the same as trunk-based |
| GitFlow | `develop`, `feature/*`, `release/*`, `hotfix/*`, `main` | Software with versioned releases supported in parallel (installed products, mobile apps) | Long-lived branches, merge pain, slower lead time |

DORA research associates trunk-based development with higher delivery performance.

**Pull requests and branch protection.** On `main`, enable: require a pull request, at least one approving review, required status checks (build, tests, scans) to pass, branch up to date before merge, and no force pushes. `CODEOWNERS` routes reviews automatically (for example, `/infra/` changes need the platform team).

**Conventional Commits** give commit messages a machine-readable prefix:
```text
feat(orders): add cancel endpoint
fix(db): close connections on shutdown
chore(deps): bump spring-boot to 3.x
feat(api)!: rename amount to amountCents
```
`feat` = new feature, `fix` = bug fix, `!` or a `BREAKING CHANGE:` footer = incompatible change.

**Semantic Versioning (SemVer)** is `MAJOR.MINOR.PATCH`:
- MAJOR for breaking changes, MINOR for backwards-compatible features, PATCH for fixes.
- Tools such as semantic-release or release-please read Conventional Commits to bump the version, tag the commit and write the changelog.

**Image tags from Git.** A common ShipIt convention: every `main` build is tagged with the short commit SHA (`sha-3f9c2ab`), and release tags add `1.4.0`. The SHA tag links any running container straight back to its commit.

## 3. Worked Example

ShipIt is at `1.3.2`. These commits merge to `main` since the last release:

```text
fix(orders): return 404 for unknown order id
feat(orders): support order cancellation
docs: update runbook
```

The highest change is a `feat`, so the next version is **1.4.0** (MINOR bump, PATCH reset). If a later commit is `feat(api)!: remove v1 endpoints`, the next version jumps to **2.0.0**.

Tagging the release by hand (tools do this automatically):

```bash
git switch main && git pull --ff-only
git tag -a v1.4.0 -m "ShipIt 1.4.0: order cancellation"
git push origin v1.4.0
git describe --tags --abbrev=7   # prints v1.4.0 right after tagging
```

A typical trunk-based day: create `feat/cancel-order`, commit twice, open a PR in the afternoon, CI goes green, a teammate approves, squash-merge to `main`, the pipeline builds image `sha-...` and deploys to dev automatically.

## 4. Pitfalls

- **Long-lived feature branches.** Fix: split work into small PRs and hide incomplete features behind flags.
- **Bypassing CI by pushing to `main`.** Fix: branch protection with required checks, applied to admins too.
- **Using `latest` or branch names as the only image tag.** You cannot tell what is running. Fix: tag with the commit SHA and the SemVer release.
- **Huge PRs nobody reviews properly.** Fix: aim for PRs reviewable in about 15 minutes.
- **Committing secrets.** Fix: pre-commit secret scanning and push protection (Phase 10); rotate any leaked secret immediately, because rewriting history is not enough.

## 5. Try It

1. ShipIt is at `2.1.5`. New commits: `fix: null check`, `perf: cache customer lookup`, `fix: typo`. What is the next version under default semantic-release rules?
2. Write the branch protection settings you would enable on `main` for ShipIt.

<details><summary>Answer</summary>
1. `2.1.6`. There is no `feat` and no breaking change. `fix` is a PATCH bump, and the default (Angular) preset also treats `perf` as a PATCH bump, so the result is one PATCH increment.
2. Require pull requests with one or more approvals, require CI status checks (build, test, scan) to pass, require branches to be up to date, block force pushes and deletions, and apply rules to administrators.
</details>

## 6. Recall

Q: What is trunk-based development?
A: Everyone integrates small changes into `main` at least daily using short-lived branches, hiding unfinished work behind feature flags.

Q: When is GitFlow a reasonable choice?
A: When you ship versioned releases that must be supported in parallel, such as installed software or mobile apps.

Q: How do Conventional Commits map to SemVer bumps?
A: `fix` gives a PATCH bump, `feat` a MINOR bump, and a breaking change (`!` or `BREAKING CHANGE:`) a MAJOR bump.

Q: Why tag container images with the commit SHA?
A: It makes every image traceable to exact source code and avoids ambiguous mutable tags like `latest`.
