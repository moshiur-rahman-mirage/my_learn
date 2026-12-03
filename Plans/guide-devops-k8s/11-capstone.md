@@ 1 | MODULE | Phase 11 — Capstone: ShipIt End to End | Assemble the full platform, run the commit-to-production pipeline, and operate ShipIt with runbooks and game days |
# Phase 11: Capstone: ShipIt End to End

Each earlier phase added one layer to ShipIt. The capstone puts all the layers together and makes you run them as one system: Terraform creates the AWS foundation, Argo CD bootstraps the platform add-ons and ShipIt itself from Git, GitHub Actions builds, tests, scans, signs and promotes every commit, Argo Rollouts releases it as a canary judged by Prometheus, and dashboards, alerts and a runbook let you operate it.

The three topics are a build guide, not new theory. First you assemble the architecture and repository layout, with the final hardened manifest that collects every best practice from Phases 2–10. Then you trace a single commit through the whole pipeline, with timings and gates. Finally you operate the system: write the runbook, run failure drills (a bad release, a node loss, a leaked secret), and measure your DORA metrics. Doing the capstone on a kind cluster is fine; the AWS version is optional and costs money, so destroy it when finished.

```mermaid
flowchart LR
    A["Architecture and repos"] --> B["Commit to production"]
    B --> C["Operate: runbook and game days"]
```

**Prerequisites:** all previous phases.

@@ 2 | MODULE | Building and running ShipIt end to end | Architecture, the full pipeline, and day-two operations | MUST
# Building and running ShipIt end to end

Treat this section as a project with a definition of done. ShipIt is "done" when: a merged pull request reaches production without anyone running `kubectl` or `terraform` by hand; a bad release is stopped automatically before most users notice; the on-call engineer can diagnose a problem from dashboards, logs and traces in minutes using the runbook; and you can rebuild the environment from Git. Each topic ends with checks you can tick off.

@@ 3 | TOPIC | Capstone architecture and repository layout | The full ShipIt platform, how the repositories fit together, and the final production manifest | MUST
# Capstone architecture and repository layout

## 1. In Simple Words

**Analogy: opening night of a theatre production.** For months each team rehearsed separately: set builders, lighting, actors, ticketing. Opening night is when it all runs together, cued from one script, and every team knows its part and the emergency procedures.

| Theatre | ShipIt platform |
|---|---|
| The building | AWS foundation from Terraform: VPC, EKS, RDS, ECR |
| Stage crew and lighting | Platform add-ons: ingress, cert-manager, monitoring, ESO, Kyverno, Argo Rollouts |
| The actors | ShipIt API and notifier |
| The script | Git repositories |
| Stage manager calling cues | Argo CD reconciling from Git |
| Rehearsal pipeline | GitHub Actions CI |
| Emergency procedures | Runbook, alerts, rollback |

The architecture is simply every earlier phase connected, with Git as the single source of truth for code, infrastructure and deployments.

## 2. How It Works

**Components and their owners**

| Layer | Components | Source of truth | Applied by |
|---|---|---|---|
| Cloud foundation | VPC, EKS, RDS, ECR, IAM roles, Secrets Manager entries | `infra/terraform/envs/*` | Terraform pipeline (Phase 8) |
| Platform add-ons | AWS Load Balancer Controller or ingress controller, cert-manager, ExternalDNS, kube-prometheus-stack, Loki, Tempo, OTel Collector, ESO, Kyverno, Argo Rollouts | `shipit-gitops/platform/*` (Helm values) | Argo CD app of apps |
| Application | ShipIt Rollout, Service, Ingress, HPA, PDB, NetworkPolicies, ExternalSecret, ServiceMonitor | `shipit-gitops/shipit/overlays/*` | Argo CD, one Application per environment |
| Code and image | Spring Boot source, Dockerfile, tests | `shipit` repo | GitHub Actions CI |

**Repositories**

```text
shipit/                         # application repo
  app/ Dockerfile .github/workflows/ci.yml release.yml
  infra/terraform/              # or a separate infra repo
shipit-gitops/                  # deployment repo, watched by Argo CD
  bootstrap/root-app.yaml       # app of apps
  platform/<addon>/             # Helm values per add-on
  shipit/base/ overlays/{dev,staging,prod}/
```

Splitting app and GitOps repos keeps deployment history clean (each commit is a deployment) and lets CI hold only a token for the GitOps repo, never cluster credentials.

**Request path:** user → Route 53 (ExternalDNS) → ALB or NLB with TLS → ingress or Gateway → ShipIt Service (stable or canary) → Pods across three AZs → RDS Multi-AZ via a security group, with the invoice bucket reached through IRSA.

**Telemetry path:** Pods expose `/actuator/prometheus` (ServiceMonitor) → Prometheus → Grafana and Alertmanager → PagerDuty and Slack; stdout JSON → Fluent Bit → Loki; OTLP → Collector → Tempo.

**Bootstrap order:** Terraform (network → EKS → data → IAM) → install Argo CD (Helm or Terraform `helm_release`) → apply `bootstrap/root-app.yaml` → Argo CD installs add-ons in sync waves (CRDs and operators first, then policies, then apps).

## 3. Worked Example

The final ShipIt Rollout in the Kustomize base: every practice from earlier phases in one manifest.

```yaml
apiVersion: argoproj.io/v1alpha1
kind: Rollout
metadata:
  name: shipit-api
  labels:
    app.kubernetes.io/name: shipit-api
    app.kubernetes.io/part-of: shipit
spec:
  revisionHistoryLimit: 5
  selector:
    matchLabels:
      app.kubernetes.io/name: shipit-api
  strategy:
    canary:
      canaryService: shipit-api-canary
      stableService: shipit-api
      trafficRouting:
        nginx:
          stableIngress: shipit-api
      steps:
        - setWeight: 10
        - pause: {duration: 5m}
        - analysis:
            templates:
              - templateName: shipit-error-rate
        - setWeight: 50
        - pause: {duration: 10m}
  template:
    metadata:
      labels:
        app.kubernetes.io/name: shipit-api
        app.kubernetes.io/part-of: shipit
    spec:
      serviceAccountName: shipit-api
      automountServiceAccountToken: false
      terminationGracePeriodSeconds: 45
      securityContext:
        runAsNonRoot: true
        runAsUser: 10001
        runAsGroup: 10001
        seccompProfile:
          type: RuntimeDefault
      topologySpreadConstraints:
        - maxSkew: 1
          topologyKey: topology.kubernetes.io/zone
          whenUnsatisfiable: ScheduleAnyway
          labelSelector:
            matchLabels:
              app.kubernetes.io/name: shipit-api
      containers:
        - name: api
          image: ghcr.io/shipit-demo/shipit-api:sha-9d41e07
          ports:
            - name: http
              containerPort: 8080
          envFrom:
            - configMapRef:
                name: shipit-config
          env:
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
          resources:
            requests:
              cpu: 500m
              memory: 1Gi
            limits:
              memory: 1Gi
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
          readinessProbe:
            httpGet:
              path: /actuator/health/readiness
              port: http
            periodSeconds: 5
            timeoutSeconds: 2
          lifecycle:
            preStop:
              sleep:
                seconds: 10
          securityContext:
            allowPrivilegeEscalation: false
            readOnlyRootFilesystem: true
            capabilities:
              drop: ["ALL"]
          volumeMounts:
            - name: tmp
              mountPath: /tmp
      volumes:
        - name: tmp
          emptyDir:
            sizeLimit: 256Mi
```

Mapping lines to phases: non-root and read-only filesystem (Phases 2 and 10), probes and graceful shutdown (Phase 5), requests and limits sized from Phase 2's JVM calculation, topology spread (Phase 5), secrets from ESO (Phase 10), canary with analysis (Phase 7). There is no `replicas` field because the HPA (targeting `kind: Rollout`) owns it. `SPRING_DATASOURCE_URL` comes from the overlay's ConfigMap because it differs per environment, and the overlay pins the image by digest.

## 4. Pitfalls

- **Installing add-ons by hand "just once".** The cluster cannot be rebuilt from Git. Fix: every add-on as an Argo CD Application with values in Git.
- **Wrong bootstrap order.** Policies or CRD-based resources fail before their operators exist. Fix: sync waves (operators first) and retries.
- **Hidden manual Terraform steps.** Fix: everything through the Terraform pipeline; document any one-time bootstrap (state bucket) in the README.
- **Cost surprises in the AWS version.** NAT gateways, EKS control plane, RDS and load balancers bill per hour. Fix: budgets and alarms; `terraform destroy` after practice.
- **Skipping dev parity.** Fix: run the same manifests on kind with a dev overlay (in-cluster Postgres, no ALB).

## 5. Try It

1. Draw ShipIt's architecture from memory: request path, telemetry path, and the deployment path from commit to Pod. Compare with the tables above.
2. List the sync-wave order you would give these add-ons: Kyverno policies, Kyverno, cert-manager, ClusterIssuer, ShipIt.

<details><summary>Answer</summary>
1. Check that your drawing includes DNS, the load balancer, ingress, Services, Pods across AZs and RDS; Prometheus, Loki and Tempo with their collectors; and CI → registry → GitOps repo → Argo CD → cluster.
2. Wave 0: cert-manager and Kyverno (operators and CRDs). Wave 1: ClusterIssuer and Kyverno policies (need the CRDs). Wave 2: ShipIt (needs certificates and is checked by the policies).
</details>

## 6. Recall

Q: What is the source of truth for each layer of the ShipIt platform?
A: Terraform code for cloud resources, the GitOps repo for platform add-ons and application manifests, and the app repo for code and the image build.

Q: Why keep a separate GitOps repository?
A: Each commit there is a deployment with clean history, and CI only needs a token for that repo, not cluster credentials.

Q: Why does the final Rollout have no `replicas` field?
A: The HPA owns the replica count; a fixed value in Git would be reapplied by Argo CD on every sync and fight the HPA.

Q: What is the bootstrap order for the platform?
A: Terraform layers, then Argo CD, then the root app, which installs operators and CRDs before policies and applications using sync waves.

@@ 3 | TOPIC | Capstone pipeline: from commit to production | Tracing one change through CI, signing, GitOps promotion, canary analysis and DORA measurement | MUST
# Capstone pipeline: from commit to production

## 1. In Simple Words

**Analogy: a parcel moving through a modern logistics network.** The parcel is labelled once (built once), scanned at every hub (gates), sealed (signed), and its tracking page shows every step. If a hub finds damage, it never leaves that hub. The customer receives exactly the parcel that passed every check.

| Logistics | ShipIt pipeline |
|---|---|
| Labelling the parcel once | Building one image per commit |
| Hub scans | Tests, scans, policy checks |
| Tamper seal | cosign signature and SBOM attestation |
| Moving between hubs | Promotion: dev → staging → prod by digest |
| Final delivery check | Canary analysis and smoke tests |
| Tracking page | Git history, Argo CD history, deployment metrics |

This topic follows one commit, "add order cancellation", through every gate to production, and measures the result.

## 2. How It Works

**Workflows**

| Workflow | Trigger | Jobs |
|---|---|---|
| `ci.yml` | Pull request | lint, unit and integration tests (matrix), security scan, manifest render, Terraform plan if infra changed |
| `release.yml` | Push to `main` | publish (multi-arch build, push with OIDC), scan by digest, SBOM + sign, bump dev and staging in GitOps repo, staging smoke test, open prod promotion PR |
| `terraform-*.yml` | Infra paths | plan on PR, apply on merge |
| `drift.yml` | Nightly | Terraform drift and dependency rescans |

**Gates and what each protects**

| Gate | Blocks | Protects |
|---|---|---|
| Branch protection + review | Unreviewed code | Quality, four-eyes principle |
| Tests (Testcontainers) | Broken logic and migrations | Correctness |
| Scans (Gitleaks, Trivy, CodeQL) | Secrets, fixable CVEs, insecure code | Security |
| Kyverno signature check | Unsigned or foreign images | Supply chain |
| Pod Security `restricted` | Over-privileged Pods | Runtime |
| Staging smoke test | Broken deployments | Availability |
| Prod promotion PR + environment approval | Unplanned releases | Change control |
| Canary analysis | Error-rate regressions | Users |

**Promotion by digest.** The `publish` job outputs the digest; every later job and every overlay uses it. The prod PR changes one line: the digest in `overlays/prod/kustomization.yaml`.

**Measuring DORA automatically.** Deployment frequency and lead time come from the GitOps repo (commit time of the app change versus the time Argo CD reports the prod sync healthy); change failure rate from rollbacks, aborted canaries and hotfix PRs; recovery time from incident start and resolution timestamps.

## 3. Worked Example

The end of `release.yml`: promotion jobs after `publish` (from Phase 7) and signing (from Phase 10). Versions are examples; verify current version.

```yaml
  promote-staging:
    needs: [publish]
    runs-on: ubuntu-latest
    environment: staging
    steps:
      - name: Bump staging digest in the GitOps repo
        env:
          GITOPS_TOKEN: ${{ secrets.GITOPS_TOKEN }}
          DIGEST: ${{ needs.publish.outputs.digest }}
        run: |
          git clone "https://x-access-token:${GITOPS_TOKEN}@github.com/shipit-demo/shipit-gitops.git"
          cd shipit-gitops/shipit/overlays/staging
          kustomize edit set image "ghcr.io/shipit-demo/shipit-api@${DIGEST}"
          git config user.name "shipit-ci"
          git config user.email "ci@shipit.example.com"
          git commit -am "staging: shipit-api ${GITHUB_SHA::7}"
          git push
      - uses: actions/checkout@v4
      - name: Wait for rollout and smoke test
        run: |
          sleep 120
          ./scripts/smoke-test.sh https://staging.api.shipit.example.com

  promote-prod-pr:
    needs: [publish, promote-staging]
    runs-on: ubuntu-latest
    steps:
      - name: Open production promotion PR
        env:
          GH_TOKEN: ${{ secrets.GITOPS_TOKEN }}
          DIGEST: ${{ needs.publish.outputs.digest }}
        run: |
          git clone "https://x-access-token:${GH_TOKEN}@github.com/shipit-demo/shipit-gitops.git"
          cd shipit-gitops
          git switch -c "promote/${GITHUB_SHA::7}"
          (cd shipit/overlays/prod && kustomize edit set image "ghcr.io/shipit-demo/shipit-api@${DIGEST}")
          git config user.name "shipit-ci"
          git config user.email "ci@shipit.example.com"
          git commit -am "prod: shipit-api ${GITHUB_SHA::7}"
          git push -u origin HEAD
          gh pr create --title "Promote shipit-api ${GITHUB_SHA::7} to prod" \
            --body "Image digest ${DIGEST}. Passed staging smoke tests."
```

(`promote-prod-pr` lists `publish` in `needs` because a job can only read outputs of jobs it directly depends on. The fixed `sleep 120` is a shortcut; a sturdier version polls Argo CD's API or `kubectl argo rollouts status` with a read-only token.)

Timeline for the cancellation feature, merged at 10:00:

| Time | Event |
|---|---|
| 09:20 | PR opened; CI green after 7 min (tests, scans, render) |
| 09:55 | Approved; merged at 10:00 |
| 10:06 | Image built for two platforms, scanned, signed, pushed |
| 10:07 | Staging digest bumped; Argo CD syncs; Kyverno verifies the signature |
| 10:11 | Staging smoke test passes; prod PR opened |
| 10:30 | Prod PR approved and merged |
| 10:31–10:52 | Canary: 10% → analysis → 50% → 100% |
| 10:52 | Argo CD reports `shipit-prod` Synced and Healthy |

Lead time from merge to production = 52 minutes, of which 19 were waiting for the human approval. The feature itself stays dark behind its flag (Phase 7) until product turns it on.

## 4. Pitfalls

- **Rebuilding for prod.** Breaks traceability and signature checks. Fix: promote the digest only.
- **Fixed sleeps instead of real health checks.** Flaky or slow pipelines. Fix: poll rollout status with a timeout.
- **A long-lived personal token for the GitOps repo.** Fix: a GitHub App or fine-grained token scoped to that repo.
- **Prod PRs that pile up unmerged.** Many changes ship together, raising risk. Fix: review promotions promptly or move to automatic promotion once canary analysis is trusted.
- **Not measuring.** Improvements stay anecdotal. Fix: a DORA dashboard from Git and Argo CD data.

## 5. Try It

1. Implement `release.yml` for your ShipIt repo on a kind cluster, using a local GitOps repo and Argo CD. Measure your merge-to-production lead time for five changes.
2. Which single change to the pipeline above would cut lead time the most, and what must be true before you make it?

<details><summary>Answer</summary>
1. Results vary; record median lead time as in Phase 1's DORA topic.
2. Removing the manual prod approval (continuous deployment). Before doing so, canary analysis, smoke tests and alerting must be trusted, and the change failure rate should be low.
</details>

## 6. Recall

Q: How is an image promoted from staging to production in the capstone?
A: By changing the image digest in the prod overlay of the GitOps repo through a pull request; nothing is rebuilt.

Q: Which gate stops an image pushed from a laptop from running?
A: The Kyverno image verification policy, which requires a signature from the CI workflow's identity.

Q: Where do DORA lead time numbers come from in this setup?
A: From the app commit or merge time and the time Argo CD reports the production sync as healthy.

Q: Why do feature flags still matter with a fast pipeline?
A: They separate deployment from release, so code can ship dark and be enabled gradually or switched off without a deploy.

@@ 3 | TOPIC | Capstone operations: runbook, game days and rollback drills | Writing the runbook, practising failures, blameless postmortems and the final readiness checklist | MUST
# Capstone operations: runbook, game days and rollback drills

## 1. In Simple Words

**Analogy: fire drills in an office.** Everyone knows where the exits are because they practised, not because they read a poster once. After each drill, the fire warden notes what went wrong (a blocked door) and fixes it before a real fire.

| Fire safety | Operations |
|---|---|
| Evacuation plan on the wall | Runbook |
| Fire drill | Game day: deliberately injected failure |
| Fire warden | Incident commander |
| Notes after the drill | Blameless postmortem |
| Fixing the blocked door | Action items: alerts, automation, docs |

A platform is only reliable if people can operate it under stress. Runbooks and practice turn a 3 a.m. panic into a checklist.

## 2. How It Works

**Runbook structure per alert**
1. What the alert means and the user impact.
2. Dashboards and queries to open first.
3. Diagnosis steps, most likely cause first.
4. Mitigations (rollback, scale, feature flag off, failover), with exact commands or Git actions.
5. Escalation: who to call and when.

**Incident roles:** incident commander (coordinates, decides), operations lead (hands on keyboard), communications lead (status page and stakeholders). Small teams combine roles but keep the commander separate from the person debugging.

**Mitigate first, investigate second.** Restoring service (rollback, flag off) comes before root-cause analysis.

**Game day scenarios for ShipIt**

| Scenario | Inject | Expected automatic response | What humans verify |
|---|---|---|---|
| Bad release | Image that returns 5% errors | Canary analysis aborts; traffic back to stable | Alert fired, Argo CD shows Degraded, revert the GitOps commit |
| Pod crash | `kubectl delete pod` repeatedly | ReplicaSet recreates; PDB and spread keep capacity | No SLO burn |
| Node loss | Drain or terminate a node | Pods rescheduled; autoscaler adds a node | Time to full capacity |
| DB failover | RDS reboot with failover | Hikari reconnects after brief errors | Error burst size, alert behaviour |
| Secret rotation | Rotate DB password | ESO syncs; reloader rolls Pods | No auth errors after rollout |
| Leaked credential | Commit a fake key | Push protection or Gitleaks blocks | Rotation procedure is known |
| Dependency slow | Add latency to notifier (fault injection) | Timeouts and async design contain it | ShipIt latency SLO holds |

Tools: plain `kubectl` and AWS console actions, AWS Fault Injection Service, Chaos Mesh or LitmusChaos for repeatable experiments. Start in staging; graduate to small, well-communicated production experiments.

**Blameless postmortem:** timeline, impact (SLO budget consumed), contributing factors (not "human error"), what went well, action items with owners and dates.

## 3. Worked Example

An excerpt from `docs/runbook.md`, the entry linked from the fast-burn alert:

```text
## ShipItErrorBudgetFastBurn

Meaning: ShipIt's 5xx ratio is above 14.4x the allowed rate over 1 h and 5 min.
At this rate the 30-day error budget is gone in about two days. Users see failed orders.

1. Open Grafana "ShipIt overview": which endpoints, which version (check the version label), since when?
2. Was there a deploy in the last hour? Check Argo CD history for shipit-prod and Argo Rollouts status:
     kubectl argo rollouts get rollout shipit-api -n shipit
   If a canary is running: abort it
     kubectl argo rollouts abort shipit-api -n shipit
   If the release is fully promoted: revert the last commit in shipit-gitops/shipit/overlays/prod and merge.
3. No deploy? Check dependencies: RDS (CloudWatch: connections, CPU, failover events),
   Hikari pending connections panel, notifier latency in Tempo.
4. Feature-related errors? Turn off the newest feature flag (see flags list in docs/flags.md).
5. Not resolved in 15 minutes: page the secondary on-call and the database owner.
```

Game day result, "bad release" scenario, run in staging with synthetic traffic of 1,200 requests per minute:

| Time | Event |
|---|---|
| 14:00 | Bad image promoted; canary at 10% (about 120 requests per minute) |
| 14:05 | First analysis: canary error rate 5.1% (threshold 1%) — failure 1 |
| 14:06 | Second measurement fails — rollout aborted, 100% back to stable |
| 14:06 | Slack alert from Argo CD notifications; Argo CD shows Degraded |
| 14:12 | Engineer follows runbook step 2, reverts the GitOps commit |

Failed requests ≈ 120 per minute × 6 minutes × 5% ≈ **36**, which is about 0.004% of a 30-day budget sized for 1,200 requests per minute at 99.9% (1,200 × 43,200 minutes × 0.001 ≈ 51,840 allowed failures). Action items: the fast-burn page did not fire because the canary's errors were diluted in the total rate, which is expected and fine; add a Slack notification on aborted rollouts (done), and document how to read the Rollout's analysis run in the runbook.

**Final readiness checklist for ShipIt:**
- Rebuild from Git: `terraform apply` per layer plus Argo CD bootstrap brings up a working environment.
- No human cluster-admin credentials used for routine changes.
- Every paging alert has a runbook entry, and every scenario in the table has been drilled once.
- DORA dashboard shows deployment frequency, lead time, change failure rate and recovery time.

## 4. Pitfalls

- **Runbooks that are never tested.** Commands rot. Fix: use the runbook in every game day and update it immediately.
- **Investigating before mitigating.** Users suffer while you debug. Fix: roll back or flag off first.
- **Postmortems that end in "be more careful".** Nothing changes. Fix: systemic action items with owners.
- **Chaos experiments without a hypothesis or abort plan.** Fix: state the expected outcome and the stop condition before starting.
- **Only one person can operate the system.** Fix: rotate on-call and game day roles.

## 5. Try It

1. Run the "bad release" and "node loss" game days on your kind or staging setup. Write a short postmortem for each with at least two action items.
2. In the bad-release drill, why did the overall fast-burn alert not fire, and is that a problem?

<details><summary>Answer</summary>
1. Results vary; a good postmortem has a timeline, impact in error-budget terms, contributing factors and owned action items.
2. Only 10% of traffic hit the canary, so the overall error rate (about 0.5%) stayed below the 1.44% fast-burn threshold. That is the point of a canary: it limits impact so much that the SLO alert is not needed; the abort itself should notify the team.
</details>

## 6. Recall

Q: What sections should a runbook entry have?
A: Meaning and user impact, dashboards to open, diagnosis steps, mitigations with exact commands, and escalation.

Q: What is a game day?
A: A planned exercise where failures are deliberately injected to test systems, alerts, runbooks and people.

Q: Why mitigate before finding the root cause?
A: Restoring service quickly limits user impact and error budget burn; root-cause analysis can follow calmly.

Q: What makes a postmortem blameless and useful?
A: It focuses on system and process factors rather than individuals and ends with specific, owned action items.
