@@ 1 | MODULE | Phase 7 — CI/CD and GitOps | Pipeline design, GitHub Actions, testing stages, image publishing with OIDC, deployment strategies, migrations, Argo CD and progressive delivery |
# Phase 7: CI/CD and GitOps

This is where the DORA metrics from Phase 1 actually move. Continuous integration turns every push into a tested, scanned, versioned image. Continuous delivery takes that image through environments with as little human toil as possible, and deployment strategies such as rolling, blue-green and canary limit the damage when a release is bad. GitOps changes who does the deploying: instead of the pipeline pushing into the cluster with powerful credentials, an agent in the cluster (Argo CD) pulls the desired state from Git and keeps reconciling it.

ShipIt's pipeline after this phase: on every pull request, build and test (unit plus Testcontainers integration tests); on merge to `main`, build a multi-arch image, scan it, push it to GHCR or ECR using OIDC (no stored cloud keys), and bump the image tag in a GitOps repo. Argo CD syncs dev and staging automatically and production through a canary rollout guarded by Prometheus metrics.

```mermaid
flowchart LR
    A["CI/CD concepts"] --> B["GitHub Actions"]
    B --> C["Testing stages"]
    C --> D["Build, scan, push with OIDC"]
    D --> E["Rolling, blue-green, canary"]
    E --> F["Migrations and feature flags"]
    F --> G["GitOps with Argo CD"]
    G --> H["Argo Rollouts canary"]
```

**Prerequisites:** Phases 2–6; a GitHub repository for ShipIt.

@@ 2 | MODULE | Pipeline foundations | What a good pipeline looks like and how GitHub Actions expresses it | MUST
# Pipeline foundations

A pipeline is the automated path from a commit to a running release. Good pipelines share a few properties regardless of tool: they are fast (minutes, not hours), they fail early on cheap checks, they build an artifact once and promote the same artifact through environments, and they are defined as code next to the application. The first topic covers those principles; the second translates them into GitHub Actions workflows with jobs, caching, matrices, reusable workflows and environment protection rules.

@@ 3 | TOPIC | CI/CD concepts and pipeline design | CI versus continuous delivery versus deployment, stages, build once promote many, and fast feedback | MUST
# CI/CD concepts and pipeline design

## 1. In Simple Words

**Analogy: a car assembly line with quality gates.** Parts are checked as they arrive (lint and unit tests), the car is assembled once (build), then it passes inspection stations in order (integration tests, security scan, test drive in staging). The car that leaves the factory is the same one that passed inspection; nobody rebuilds it for the customer.

| Assembly line | CI/CD |
|---|---|
| Checking parts on arrival | Lint, compile, unit tests: fast, cheap checks first |
| Assembling the car once | Building one image per commit |
| Inspection stations | Integration tests, scans, staging smoke tests |
| Same car to the customer | Promoting the same image digest to production |
| Stopping the line on a defect | A failed stage blocks everything after it |

CI keeps the main branch always working. CD keeps it always releasable, and continuous deployment releases every good change automatically.

## 2. How It Works

**Three terms people mix up**

| Term | Meaning |
|---|---|
| Continuous Integration | Every change is merged to the mainline often and verified by an automated build and tests |
| Continuous Delivery | Every change that passes the pipeline *could* be released at the push of a button; the release decision may be manual |
| Continuous Deployment | Every change that passes is released to production automatically |

**Typical stages for ShipIt**

| Stage | Trigger | Target time | Fails on |
|---|---|---|---|
| Lint and static checks | Every push and PR | < 1 min | Formatting, Checkstyle, hadolint, `helm lint` |
| Unit tests | Every push and PR | 1–3 min | Test failures, coverage drop below threshold |
| Integration tests | Every PR | 3–8 min | Testcontainers tests against real Postgres |
| Build image | Merge to `main` | 2–5 min | Build errors |
| Scan and SBOM | After build | 1–2 min | Fixable HIGH/CRITICAL CVEs, secrets |
| Push and tag | After scan | < 1 min | Registry errors |
| Deploy to dev/staging | Automatic | Minutes | Smoke test failures |
| Deploy to prod | Automatic or approval | Minutes | Canary analysis failure |

**Principles**
- **Build once, promote many.** Never rebuild per environment; promote the same digest. Configuration differs, the artifact does not.
- **Fail fast.** Order stages from cheapest to most expensive; run independent jobs in parallel.
- **Pipeline as code.** Workflow files live in the repo and are reviewed like code.
- **Hermetic and reproducible.** Pinned tool versions, lockfiles, pinned base images.
- **Keep it under about 10–15 minutes** from push to a deployable artifact; slow pipelines lead to batching, which raises risk.
- **Every failure is actionable.** Flaky tests get fixed or quarantined, not retried forever.

**Push versus pull deployment.** In push-based CD, the pipeline runs `kubectl` or `helm` against the cluster and needs cluster credentials. In pull-based CD (GitOps), the pipeline only updates Git, and an in-cluster agent applies it. ShipIt uses pull-based CD for Kubernetes (later in this phase).

## 3. Worked Example

ShipIt's flow from commit to production, with times from a real-looking run:

```text
PR opened ──► lint (40 s) ─┬─► unit tests (2 min) ─┬─► PR checks green ─► review ─► merge
                           └─► integration (5 min) ┘
merge to main ──► build multi-arch image (4 min) ──► scan + SBOM (1 min) ──► push sha-9d41e07
             ──► bump tag in gitops repo (dev, staging) ──► Argo CD sync (1 min) ──► smoke test
             ──► PR to bump prod tag ──► approve ──► Argo Rollouts canary (20 min) ──► 100%
```

Lead time from merge to production: about 4 + 1 + 1 + 1 + review of the prod PR + 20 min canary. Without the human approval, it is roughly 30 minutes, which puts ShipIt in a strong lead-time band.

What "build once" means concretely: the prod deployment references `ghcr.io/shipit-demo/shipit-api@sha256:...`, the exact digest that passed scans and staging tests. Staging and prod differ only in their Kustomize overlay (replicas, resources, config).

## 4. Pitfalls

- **Rebuilding the image for production.** Different bytes than what was tested. Fix: promote the tested digest.
- **Slow, serial pipelines.** Developers batch changes to avoid waiting. Fix: parallel jobs, caching, splitting slow test suites.
- **Ignoring flaky tests.** Everyone learns to click "re-run". Fix: track flakiness, quarantine and fix.
- **Environment-specific builds** (`mvn -Pprod package`). Fix: one artifact, runtime configuration.
- **Manual steps hidden in the pipeline** ("then SSH and restart"). Fix: automate or remove them; manual approval is fine, manual work is not.

## 5. Try It

1. List ShipIt's pipeline stages in order and mark which can run in parallel.
2. Is a pipeline with an approval click before production continuous delivery or continuous deployment?

<details><summary>Answer</summary>
1. Lint, unit tests and integration tests can run in parallel after checkout; build depends on tests passing; scan depends on build; push depends on scan; deploys follow in order.
2. Continuous delivery: every change is releasable, but release to production needs a human decision.
</details>

## 6. Recall

Q: What is the difference between continuous delivery and continuous deployment?
A: In continuous delivery every passing change can be released on demand; in continuous deployment every passing change is released automatically.

Q: What does "build once, promote many" mean?
A: Build one artifact per commit and deploy that same artifact (digest) to every environment, changing only configuration.

Q: Why order pipeline stages from cheap to expensive?
A: So common failures are caught in seconds by fast checks before spending minutes on slow tests and builds.

Q: What is the difference between push-based and pull-based deployment?
A: Push-based pipelines apply changes to the cluster with credentials; pull-based (GitOps) agents in the cluster pull desired state from Git.

@@ 3 | TOPIC | GitHub Actions workflows | Workflows, triggers, jobs, steps, runners, caching, matrices, reusable workflows and environments | MUST
# GitHub Actions workflows

## 1. In Simple Words

**Analogy: a kitchen order ticket system.** An order (event) prints a ticket (workflow run). The ticket lists dishes (jobs) that different cooks can prepare in parallel on separate stations (runners). Each dish has numbered steps. Some dishes wait for others ("plate dessert after mains"). Common sauces come from a shared recipe book (reusable actions).

| Kitchen | GitHub Actions |
|---|---|
| Order arrives | Event: `push`, `pull_request`, `workflow_dispatch`, `schedule` |
| Ticket | Workflow run defined in `.github/workflows/*.yml` |
| Dish | Job, runs on its own runner |
| Station | Runner: GitHub-hosted VM or self-hosted machine |
| Recipe step | Step: a shell command (`run`) or an action (`uses`) |
| Shared recipe book | Marketplace actions and reusable workflows |
| "After mains" | `needs:` |

A workflow is YAML in your repo. Events start it, jobs run in parallel unless linked with `needs`, and steps run in order inside a job.

## 2. How It Works

**Core syntax**

| Key | Purpose |
|---|---|
| `on` | Triggers, with filters (`branches`, `paths`) |
| `permissions` | Scopes of the automatic `GITHUB_TOKEN` (set minimal at top level) |
| `concurrency` | Cancel or queue overlapping runs for the same branch |
| `jobs.<id>.runs-on` | Runner label (`ubuntu-latest`, `ubuntu-24.04-arm`, self-hosted labels; verify current labels) |
| `jobs.<id>.needs` | Dependencies between jobs |
| `jobs.<id>.if` | Conditions, such as `github.ref == 'refs/heads/main'` |
| `jobs.<id>.strategy.matrix` | Run the job for each combination of values |
| `jobs.<id>.environment` | Deployment environment with protection rules and secrets |
| `steps[].uses` / `run` | An action, or shell commands |
| `outputs` | Pass values between jobs |

**Expressions and contexts:** `${{ github.sha }}`, `${{ secrets.X }}`, `${{ vars.Y }}`, `${{ needs.build.outputs.digest }}`, `${{ matrix.java }}`.

**Caching.** `actions/setup-java` with `cache: maven` caches `~/.m2` keyed on `pom.xml` hashes. Docker layer caching uses `cache-from: type=gha`.

**Reusable workflows** (`on: workflow_call`) let a platform team publish a standard pipeline that services call with `uses: org/pipelines/.github/workflows/java-service.yml@v2`. Composite actions bundle steps.

**Environments** (`dev`, `staging`, `production`) can require reviewers, restrict which branches deploy, add wait timers and hold environment-specific secrets.

**Security basics:** pin third-party actions to a full commit SHA (tags can move), set `permissions: contents: read` by default, never echo secrets, and be careful with `pull_request_target` (it runs with secrets on code from forks).

## 3. Worked Example

ShipIt's CI workflow for pull requests and `main` (action versions are examples; verify current version, and pin to SHAs in real repos):

```yaml
name: ci

on:
  pull_request:
  push:
    branches: [main]

permissions:
  contents: read

concurrency:
  group: ci-${{ github.ref }}
  cancel-in-progress: true

jobs:
  test:
    runs-on: ubuntu-latest
    strategy:
      fail-fast: false
      matrix:
        java: ["21", "25"]
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: ${{ matrix.java }}
          cache: maven
      - name: Unit and integration tests
        run: ./mvnw -B verify
      - name: Upload test reports
        if: failure()
        uses: actions/upload-artifact@v4
        with:
          name: surefire-reports-java-${{ matrix.java }}
          path: target/surefire-reports/

  lint-manifests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Render Kustomize overlays
        run: |
          for env in staging prod; do
            kubectl kustomize "deploy/kustomize/overlays/$env" > "/tmp/$env.yaml"
          done
      - name: Lint Dockerfile
        run: docker run --rm -i hadolint/hadolint < Dockerfile
```

How it runs:
- A PR triggers `test` twice (Java 21 and 25) and `lint-manifests`, all three in parallel.
- `fail-fast: false` lets the Java 25 job finish even if Java 21 fails, so you see both results.
- A new push to the same PR cancels the older run (`concurrency`).
- `./mvnw verify` runs unit tests (Surefire) and integration tests (Failsafe, if configured); Testcontainers works because GitHub-hosted Ubuntu runners have Docker.
- Reports are uploaded only on failure, to keep artifacts small.
- `GITHUB_TOKEN` can only read the repo contents.

Branch protection then requires `test (21)`, `test (25)` and `lint-manifests` to pass before merge. The image build job follows in the topic on publishing images.

## 4. Pitfalls

- **Default broad token permissions.** A compromised step can push code. Fix: `permissions: contents: read` at the top, grant more per job.
- **Unpinned third-party actions** (`@main`, or tags). A hijacked action runs in your pipeline. Fix: pin to commit SHAs and let Dependabot update them.
- **`pull_request_target` checking out PR code.** Untrusted code with secrets. Fix: use `pull_request` for building fork PRs.
- **No `concurrency`.** Wasted minutes and racing deploys. Fix: concurrency groups, especially for deploy jobs.
- **Giant single job.** No parallelism, unclear failures. Fix: split into jobs with `needs`.

## 5. Try It

1. Add a `paths-ignore` filter so changes only to `docs/**` do not trigger CI.
2. How would a later `build` job run only on `main` and only after `test` and `lint-manifests` pass?

<details><summary>Answer</summary>
1. Under both `pull_request:` and `push:` add `paths-ignore: ["docs/**"]`. (If CI checks are required by branch protection, skipped workflows can block merges; a common workaround is a lightweight always-run job.)
2. `needs: [test, lint-manifests]` and `if: github.ref == 'refs/heads/main'` on the `build` job.
</details>

## 6. Recall

Q: How do jobs and steps differ in GitHub Actions?
A: Jobs run on separate runners, in parallel unless linked by `needs`; steps run sequentially within one job on the same runner.

Q: Why set `permissions: contents: read` at the top of a workflow?
A: It limits the automatic `GITHUB_TOKEN` to the minimum, reducing damage if a step is compromised.

Q: Why pin third-party actions to a commit SHA?
A: Tags and branches can be moved to malicious code; a full SHA is immutable.

Q: What are GitHub environments used for?
A: Deployment targets with protection rules (required reviewers, branch restrictions, wait timers) and environment-scoped secrets.

@@ 2 | MODULE | Testing and artifacts | Test stages that give confidence fast, and publishing scanned images with short-lived credentials | MUST
# Testing and artifacts

A pipeline is only as trustworthy as its tests and only as secure as its credentials. This section covers which tests belong at which stage (the test pyramid adapted to services, with Testcontainers for real Postgres in CI, contract tests and post-deploy smoke tests) and then the publishing job: building the multi-arch image with cache, tagging it from Git metadata, scanning it, and pushing it to GHCR and Amazon ECR using OpenID Connect instead of long-lived access keys.

@@ 3 | TOPIC | Testing stages in the pipeline | Unit, integration with Testcontainers, contract, end-to-end and smoke tests, and where each runs | MUST
# Testing stages in the pipeline

## 1. In Simple Words

**Analogy: checking a new restaurant dish.** The chef tastes each sauce alone (unit test), then the complete plate with real ingredients (integration test), checks the plate matches what the menu promises (contract test), runs a full dinner service rehearsal (end-to-end), and on opening night tastes the first plate that leaves the kitchen (smoke test).

| Restaurant | Testing |
|---|---|
| Tasting one sauce | Unit test: one class, mocks for the rest |
| Whole plate with real ingredients | Integration test: real Postgres via Testcontainers |
| Matches the menu description | Contract test: API matches what consumers expect |
| Full rehearsal | End-to-end test across services |
| First plate on opening night | Smoke test right after deploy |

Many fast tests at the bottom, fewer slow ones at the top. Each layer catches a different kind of bug.

## 2. How It Works

**The test pyramid for a service like ShipIt**

| Layer | Scope | Speed | Where it runs | Share of tests |
|---|---|---|---|---|
| Unit | Single class or function | Milliseconds | Every push | Most |
| Integration (slice) | Spring context + real DB/broker in containers | Seconds | Every PR | Many |
| Contract | API shape between consumer and provider | Seconds | Every PR, both sides | Some |
| End-to-end | Several deployed services | Minutes | Staging, nightly or pre-prod | Few |
| Smoke | A few critical paths on the real deployment | Seconds | After each deploy | Very few |

**Testcontainers** starts real dependencies (Postgres, Kafka, Redis) in Docker from your test code. It beats H2 or mocks for database code because you test real SQL, real migrations and real constraints. Spring Boot 3.1+ supports `@ServiceConnection`, which wires the container's URL and credentials into the Spring context automatically.

**Contract testing** (Pact, Spring Cloud Contract) records what a consumer (for example `shipit-notifier`) expects from a provider (ShipIt's `GET /orders/{id}`), and verifies the provider against it in the provider's pipeline. It catches breaking API changes without a full end-to-end environment.

**Smoke tests and synthetic checks** run immediately after deployment (the `smoke-test.sh` from Phase 1) and continuously in production (synthetic monitoring).

**Quality gates:** coverage thresholds (JaCoCo), mutation testing for critical code, static analysis (SpotBugs, Sonar), and dependency checks.

## 3. Worked Example

A ShipIt repository integration test with Testcontainers and Flyway migrations:

```java
@SpringBootTest
@Testcontainers
class OrderRepositoryIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    OrderRepository orders;

    @Test
    void savesAndFindsOrder() {
        Order saved = orders.save(new Order("cust-42", 2500, OrderStatus.NEW));

        Optional<Order> found = orders.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getAmountCents()).isEqualTo(2500);
    }
}
```

What happens when CI runs `./mvnw verify`:
1. Testcontainers pulls `postgres:16` (cached after the first run) and starts it on a random port.
2. `@ServiceConnection` sets the datasource URL, username and password for the Spring context.
3. Spring Boot runs Flyway migrations from `db/migration`, so the schema is the real production schema.
4. The test saves and reads an order with real SQL. A broken migration or a column type mismatch fails here, not in staging.
5. The container stops after the test class.

Naming the class `*IT` lets the Maven Failsafe plugin run it in the `integration-test` phase, separate from fast Surefire unit tests. The test needs Docker; GitHub-hosted Ubuntu runners have it.

The pipeline then adds, after deployment to staging, `./smoke-test.sh https://staging.api.shipit.example.com`, and a failed smoke test blocks promotion to prod.

## 4. Pitfalls

- **H2 instead of real Postgres.** SQL dialect differences hide bugs. Fix: Testcontainers with the same major version as production.
- **An inverted pyramid** (mostly slow end-to-end tests). Slow and flaky pipelines. Fix: push coverage down to unit and integration tests.
- **Shared test databases.** Tests interfere with each other. Fix: a fresh container per test class (or reusable containers with cleanup).
- **No post-deploy check.** The pipeline goes green while production returns 500s. Fix: smoke tests after each deploy and automated rollback on failure.
- **Retrying flaky tests forever.** Fix: find the root cause (timing, shared state, ordering).

## 5. Try It

1. Write a Testcontainers test that checks a Flyway migration adds a `NOT NULL` column `currency` with default `'EUR'` to `orders`.
2. Which layer of tests would catch `shipit-notifier` breaking because ShipIt renamed `amount` to `amountCents`?

<details><summary>Answer</summary>
1. Start Postgres with `@ServiceConnection`, let Flyway run, insert a row without `currency` using `JdbcTemplate`, then query `SELECT currency FROM orders` and assert it equals `EUR`.
2. A consumer-driven contract test (for example Pact) verified in ShipIt's pipeline; an end-to-end test could also catch it, but later and more slowly.
</details>

## 6. Recall

Q: Why use Testcontainers instead of an in-memory database?
A: It runs the real database engine, so SQL, migrations and constraints behave exactly as in production.

Q: What does a contract test verify?
A: That a provider's API still satisfies the expectations recorded by its consumers, without deploying both.

Q: What is a smoke test?
A: A small set of checks on critical paths run right after a deployment to confirm the release works.

Q: What does the test pyramid recommend?
A: Many fast unit tests, fewer integration and contract tests, and very few slow end-to-end tests.

@@ 3 | TOPIC | Building, scanning and pushing images with OIDC | docker/metadata and build-push actions, GHCR and ECR, OIDC federation to AWS, and promotion by digest | MUST
# Building, scanning and pushing images with OIDC

## 1. In Simple Words

**Analogy: a visitor badge instead of a master key.** Instead of giving the courier a permanent copy of the warehouse key, the front desk checks the courier's company ID and prints a badge that works only for the loading dock and expires in an hour.

| Warehouse | Pipeline |
|---|---|
| Permanent key copy | Long-lived AWS access keys stored as GitHub secrets |
| Courier's company ID | GitHub's OIDC token: "this is repo shipit-demo/shipit, branch main" |
| Front desk checking it | AWS IAM OIDC identity provider and role trust policy |
| One-hour loading dock badge | Temporary STS credentials for one role |
| Loading the parcel | Pushing the image to ECR |

With OIDC, the pipeline proves who it is with a short-lived signed token and gets temporary cloud credentials. Nothing secret is stored in the repository settings.

## 2. How It Works

**OIDC flow (GitHub Actions to AWS)**
1. The job declares `permissions: id-token: write`.
2. `aws-actions/configure-aws-credentials` requests a JWT from GitHub's OIDC provider. Claims include `repo`, `ref`, `environment` and `sub` (for example `repo:shipit-demo/shipit:ref:refs/heads/main`).
3. It calls `sts:AssumeRoleWithWebIdentity` with that token.
4. AWS checks the role's trust policy: issuer `token.actions.githubusercontent.com`, audience `sts.amazonaws.com`, and `sub` matching your repo and branch.
5. AWS returns credentials valid for about an hour (configurable).

The **trust policy condition on `sub`** is the critical security control: without it, any GitHub repository could assume your role.

**Image metadata.** `docker/metadata-action` turns Git context into tags and OCI labels: `sha-<short>`, SemVer tags on release tags, and labels like `org.opencontainers.image.revision`.

**Build and push.** `docker/build-push-action` with Buildx builds multi-platform images, uses the GitHub Actions cache, and outputs the pushed **digest**, which later steps use for scanning, signing and deployment.

**Registry permissions.** For GHCR, `permissions: packages: write` lets `GITHUB_TOKEN` push. For ECR, the IAM role needs `ecr:GetAuthorizationToken` plus push actions on the specific repository.

## 3. Worked Example

IAM role trust policy for ShipIt's pipeline (only `main` of one repo may assume it):

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Principal": { "Federated": "arn:aws:iam::111122223333:oidc-provider/token.actions.githubusercontent.com" },
      "Action": "sts:AssumeRoleWithWebIdentity",
      "Condition": {
        "StringEquals": {
          "token.actions.githubusercontent.com:aud": "sts.amazonaws.com",
          "token.actions.githubusercontent.com:sub": "repo:shipit-demo/shipit:ref:refs/heads/main"
        }
      }
    }
  ]
}
```

The publish job (action versions are examples; verify current version):

```yaml
  publish:
    needs: [test, lint-manifests]
    if: github.ref == 'refs/heads/main'
    runs-on: ubuntu-latest
    permissions:
      contents: read
      id-token: write
    outputs:
      digest: ${{ steps.build.outputs.digest }}
    steps:
      - uses: actions/checkout@v4
      - uses: aws-actions/configure-aws-credentials@v4
        with:
          role-to-assume: arn:aws:iam::111122223333:role/shipit-ci-ecr-push
          aws-region: eu-west-1
      - id: ecr
        uses: aws-actions/amazon-ecr-login@v2
      - id: meta
        uses: docker/metadata-action@v5
        with:
          images: ${{ steps.ecr.outputs.registry }}/shipit-api
          tags: |
            type=sha,prefix=sha-
            type=semver,pattern={{version}}
      - uses: docker/setup-qemu-action@v3
      - uses: docker/setup-buildx-action@v3
      - id: build
        uses: docker/build-push-action@v6
        with:
          context: .
          platforms: linux/amd64,linux/arm64
          push: true
          tags: ${{ steps.meta.outputs.tags }}
          labels: ${{ steps.meta.outputs.labels }}
          cache-from: type=gha
          cache-to: type=gha,mode=max
      - name: Scan pushed image
        run: |
          docker run --rm -e AWS_ACCESS_KEY_ID -e AWS_SECRET_ACCESS_KEY -e AWS_SESSION_TOKEN -e AWS_REGION \
            aquasec/trivy:latest image --severity HIGH,CRITICAL --ignore-unfixed --exit-code 1 \
            "${{ steps.ecr.outputs.registry }}/shipit-api@${{ steps.build.outputs.digest }}"
```

Result for commit `9d41e07…`: the image is pushed as `…/shipit-api:sha-9d41e07` for two platforms, the job output `digest` is `sha256:…`, and the scan runs against that exact digest using the temporary AWS credentials that `configure-aws-credentials` exported as environment variables. (Trivy is shown with `latest` for brevity; pin a version in real pipelines, or use the official Trivy action.) A failed scan fails the job, so nothing downstream deploys the image, although it is already in the registry; a stricter variant builds with `load: true` for one platform, scans locally, and only then pushes. The `type=semver` line only produces a tag when the workflow runs on a Git tag such as `v1.4.0`.

## 4. Pitfalls

- **Trust policy without a `sub` condition.** Any GitHub repo can assume the role. Fix: restrict `sub` to repo and branch or environment.
- **Long-lived access keys in secrets.** They leak and never expire. Fix: OIDC and delete the keys.
- **Deploying by tag after scanning by digest.** The tag could be moved in between. Fix: pass the digest downstream and deploy by digest.
- **QEMU builds for compile-heavy stages.** Slow. Fix: `$BUILDPLATFORM` in the Dockerfile (Phase 3) or native ARM runners.
- **Overly broad ECR permissions** (`ecr:*` on `*`). Fix: push actions on the single repository ARN.

## 5. Try It

1. Change the trust policy so only deployments through the GitHub `production` environment can assume a deploy role.
2. Why does the job need `id-token: write` even though it does not write anything to GitHub?

<details><summary>Answer</summary>
1. Match `sub` to `repo:shipit-demo/shipit:environment:production` (the `sub` claim uses the environment when the job declares one).
2. That permission allows the job to request an OIDC ID token from GitHub; it does not grant write access to the repository.
</details>

## 6. Recall

Q: What problem does OIDC federation from CI to AWS solve?
A: It removes long-lived access keys: the pipeline exchanges a short-lived signed token for temporary credentials.

Q: Which trust policy condition is essential for GitHub OIDC roles?
A: A condition on the `sub` claim restricting which repository, branch or environment may assume the role.

Q: What does `docker/metadata-action` provide?
A: Image tags and OCI labels derived from Git context, such as `sha-<short>` and SemVer tags.

Q: Why pass the image digest to later pipeline steps?
A: So scanning, signing and deployment all refer to exactly the same immutable image.

@@ 2 | MODULE | Deployment strategies | Rolling, blue-green and canary releases, plus the database and feature-flag techniques that make them safe | MUST
# Deployment strategies

How you replace version N with version N+1 decides how many users a bad release can hurt and how fast you can undo it. Kubernetes gives you rolling updates for free; blue-green and canary add control at the cost of extra capacity or tooling. None of them help if the database schema change is not backward compatible, or if a half-finished feature has to wait for a release train, so this section pairs the strategies with expand-and-contract migrations and feature flags.

@@ 3 | TOPIC | Rolling, blue-green and canary deployments | How each works on Kubernetes, trade-offs, rollback speed and choosing one | MUST
# Rolling, blue-green and canary deployments

## 1. In Simple Words

**Analogy: changing a restaurant's menu.** Rolling: swap dishes one table at a time until every table has the new menu. Blue-green: prepare a second, identical dining room with the new menu, then move all guests at once, keeping the old room ready in case something goes wrong. Canary: give the new menu to one table in twenty, watch their faces, and expand only if they're happy.

| Menu change | Strategy |
|---|---|
| Table by table | Rolling update |
| Second dining room, switch everyone at once | Blue-green |
| One table in twenty first | Canary |
| Watching faces | Metrics analysis: error rate, latency |
| Moving guests back | Rollback |

All three get a new version out. They differ in how much risk you take, how much capacity you need and how quickly you can undo.

## 2. How It Works

| Strategy | Mechanism on Kubernetes | Extra capacity | Rollback speed | Users exposed to a bad release | Both versions live at once? |
|---|---|---|---|---|---|
| Recreate | Delete all old Pods, start new | None | Slow (redeploy) | All, plus downtime | No |
| Rolling | Deployment `RollingUpdate` | `maxSurge` Pods | Minutes (roll back the Deployment) | Grows as rollout proceeds | Yes |
| Blue-green | Two Deployments; Service selector or route switches | 2× during release | Seconds (switch back) | All, at switch time | Briefly, then one |
| Canary | Small share of traffic to new version, increased in steps with analysis | Small | Seconds (route all to stable) | Only the canary share | Yes, for the duration |

**Traffic splitting for canaries** needs either a replica ratio (1 canary Pod of 10 gives roughly 10%, coarse) or a traffic-aware layer: Gateway API weights, ingress controllers, a service mesh (Istio, Linkerd), or the AWS ALB with weighted target groups. Argo Rollouts and Flagger automate the steps.

**Analysis** decides whether to continue: compare the canary's error rate and p95 latency with the stable version or with fixed thresholds, using Prometheus queries.

**Choosing**

| Situation | Good choice |
|---|---|
| Most stateless services, good tests | Rolling (default) |
| Must switch atomically, e.g. incompatible client protocol, or need instant rollback | Blue-green |
| High traffic, user-facing, risk of subtle regressions | Canary with automated analysis |
| Low traffic | Canary analysis lacks data; use rolling plus synthetic tests |

**Related:** *shadowing* (mirroring traffic to the new version without returning its responses) and *A/B testing* (routing by user attributes for product experiments) are traffic techniques with different goals.

## 3. Worked Example

ShipIt handles 2,000 requests per minute; normal error rate is 0.2%. Release 1.5.0 has a bug that fails 5% of requests.

| Strategy | What happens | Failed requests before rollback |
|---|---|---|
| Rolling, 6 replicas, no analysis | Rollout completes in about 3 minutes; alerts fire after 5 minutes; rollback takes 3 minutes. Exposure ramps from 0% to 100% then back | Roughly: ramp up 3 min at an average of 50% traffic → 2,000 × 3 × 0.5 × 0.05 = 150; 5 min at 100% → 2,000 × 5 × 0.05 = 500; ramp down → ~150. **About 800** |
| Blue-green, switch, alert after 5 min, switch back in seconds | 100% exposed for about 5 minutes | 2,000 × 5 × 0.05 = **500** |
| Canary 10% for 5 min with automated analysis | Analysis sees canary error rate 5% versus 0.2% after its first check and aborts | 2,000 × 0.10 × 5 × 0.05 = **50** at most, likely fewer |

The canary limits the damage to about a tenth because only 10% of users ever see the bad version, and automation reacts faster than a human paging cycle.

Blue-green with plain Kubernetes Services, switching the selector:

```yaml
apiVersion: v1
kind: Service
metadata:
  name: shipit-api
  namespace: shipit
spec:
  selector:
    app.kubernetes.io/name: shipit-api
    track: green
  ports:
    - name: http
      port: 80
      targetPort: http
```

Two Deployments run with `track: blue` (1.4.0) and `track: green` (1.5.0). Changing the selector from `blue` to `green` moves all new connections at once; changing it back is the rollback. Keep blue running until you are confident.

## 4. Pitfalls

- **Canary without metrics analysis.** It is just a slow rolling update. Fix: automated checks on error rate and latency per version.
- **Blue-green with a shared database and incompatible schema.** Switching back breaks. Fix: backward-compatible migrations (next topic).
- **Forgetting long-lived connections.** Existing keep-alive connections stay on the old version after a switch. Fix: connection draining and max connection age.
- **Canary on low traffic.** Not enough samples to judge. Fix: longer steps, synthetic traffic, or rolling.
- **No per-version metrics.** You cannot compare. Fix: label metrics with version or Pod template hash.

## 5. Try It

1. ShipIt gets 600 requests per minute. A canary at 5% runs for 10 minutes. How many requests does the canary receive, and is that enough to detect a 1% error rate against a 0.2% baseline?
2. Which strategy needs the most spare capacity during release?

<details><summary>Answer</summary>
1. 600 × 0.05 × 10 = 300 requests. At 1% you expect about 3 failures versus about 0.6 at baseline; that difference is too small to be statistically convincing. Use a larger weight, a longer step, or synthetic traffic.
2. Blue-green, which runs a full second copy (double capacity) during the switch.
</details>

## 6. Recall

Q: How does a blue-green deployment work?
A: Run the new version alongside the old at full size, switch all traffic at once, and switch back if problems appear.

Q: How does a canary deployment limit risk?
A: Only a small share of traffic goes to the new version first, and automated analysis decides whether to increase or abort.

Q: What do you need for precise canary traffic percentages?
A: A traffic-splitting layer such as Gateway API weights, an ingress controller, a service mesh or ALB weighted target groups; replica ratios are only approximate.

Q: Which strategy has the fastest rollback?
A: Blue-green and canary, because the stable version is still running and only routing changes.

@@ 3 | TOPIC | Database migrations and feature flags in CD | Flyway in pipelines, expand and contract, backward compatibility, and decoupling deploy from release | MUST
# Database migrations and feature flags in CD

## 1. In Simple Words

**Analogy: renovating a bridge while traffic keeps flowing.** You don't close the old lanes and hope the new ones are finished in time. You build the new lanes next to the old ones (expand), move traffic over gradually, and only demolish the old lanes when nobody uses them (contract). Separately, new lanes can be built but kept closed with cones until opening day (feature flags).

| Bridge works | Delivery |
|---|---|
| Build new lanes beside the old | Expand: add new column or table, keep the old one |
| Traffic using both for a while | Old and new app versions running together |
| Demolish old lanes later | Contract: drop old column in a later release |
| Cones on finished lanes | Feature flag: code deployed but switched off |
| Opening day | Release: flip the flag for some or all users |

During a rolling or canary deploy, two app versions share one database. Every schema change must work with both. Feature flags separate "code is deployed" from "users see it".

## 2. How It Works

**Running migrations.** Options for ShipIt with Flyway:

| Approach | How | Notes |
|---|---|---|
| On app start-up | Spring Boot runs Flyway before serving | Simple; with many replicas Flyway's lock serializes it, but a long migration delays readiness for all Pods |
| Kubernetes Job before rollout | Argo CD `PreSync` hook or Helm `pre-upgrade` Job runs `flyway migrate` | Clear separation; deploy fails if migration fails |
| Pipeline step | CI job runs migrations against the target DB | Needs DB network access and credentials in CI, less favoured |

**Expand and contract (parallel change)** for renaming `amount` to `amount_cents`:

| Release | Schema | App behaviour |
|---|---|---|
| 1 (expand) | Add `amount_cents` (nullable) | Write both columns, read `amount` |
| Backfill | Job copies `amount` × 100 into `amount_cents` in batches | No change |
| 2 | Make `amount_cents` NOT NULL | Write both, read `amount_cents` |
| 3 | No change | Write only `amount_cents` |
| 4 (contract) | Drop `amount` | Only new column exists |

At every step, version N and N+1 both work with the schema, so rollback of the app is always safe.

**Dangerous operations** on big tables: adding a column with a volatile default, adding an index without `CONCURRENTLY` (Postgres), changing column types, long transactions that lock. Test migration timing against a production-sized copy.

**Feature flags**
- **Release flags**: hide unfinished work on `main` (enables trunk-based development).
- **Ops flags / kill switches**: turn off an expensive feature during an incident.
- **Experiment flags**: A/B tests.
- **Permission flags**: features for specific customers.

Tools: OpenFeature (vendor-neutral API), LaunchDarkly, Unleash, Flagsmith, or a simple config table. Flags are technical debt: remove release flags once a feature is fully rolled out.

## 3. Worked Example

ShipIt adds order cancellation, which needs a `cancelled_at` column and a new endpoint.

Flyway migration `V7__add_cancelled_at.sql` (expand only; nullable, so old code is unaffected):

```sql
ALTER TABLE orders ADD COLUMN cancelled_at timestamptz NULL;
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_orders_cancelled_at ON orders (cancelled_at);
```

`CREATE INDEX CONCURRENTLY` cannot run inside a transaction, so this script needs Flyway's per-script setting to run outside a transaction (in Flyway this is a script config file, `V7__add_cancelled_at.sql.conf` containing `executeInTransaction=false`; verify for your Flyway version), and mixing it with other statements is best avoided. Simpler: split into `V7` (column) and `V8` (index, non-transactional).

The endpoint is behind a flag:

```java
@PostMapping("/orders/{id}/cancel")
ResponseEntity<OrderDto> cancel(@PathVariable UUID id) {
    if (!flags.getBooleanValue("order-cancellation", false)) {
        return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(orderService.cancel(id));
}
```

Timeline:
1. Monday: release 1.5.0 deploys V7/V8 and the flagged code. Flag off. Users see nothing. Canary analysis passes because behaviour is unchanged.
2. Tuesday: flag on for internal staff only. Bugs are found and fixed in 1.5.1, no rollback needed.
3. Thursday: flag on for 10% of customers, then 100%.
4. Two weeks later: remove the flag check in 1.6.0.

Deploy (Monday) and release (Thursday) are separate events, and rollback of 1.5.0 at any point is safe because the new column is nullable and unused by older code.

## 4. Pitfalls

- **Rename or drop in one step.** The old version, still running during rollout, crashes. Fix: expand and contract across releases.
- **Long locking migrations at peak time.** Fix: concurrent index creation, batched backfills, test on production-sized data.
- **Assuming app rollback reverts the schema.** It does not. Fix: forward-only migrations that stay compatible with the previous app version.
- **Flags that are never removed.** Code paths multiply. Fix: an expiry date per release flag and a cleanup ticket.
- **Flag evaluation calling a remote service on every request without caching.** Fix: SDKs with local caching and safe defaults.

## 5. Try It

1. Plan the expand and contract steps to split `customer_name` into `first_name` and `last_name`.
2. Why is `ALTER TABLE orders DROP COLUMN amount` unsafe in the same release that stops using it?

<details><summary>Answer</summary>
1. Add both new columns (nullable); write all three; backfill by splitting existing names; switch reads to the new columns; stop writing `customer_name`; drop it in a later release.
2. During the rolling update (and after a rollback) the previous version still reads or writes `amount` and would fail.
</details>

## 6. Recall

Q: What is the expand and contract pattern?
A: Make schema changes in backward-compatible steps: add new structures, migrate and switch usage, and remove old structures only in a later release.

Q: Why must migrations be compatible with the previous app version?
A: During rolling or canary deploys, and after an app rollback, the old version runs against the new schema.

Q: What is the difference between deploying and releasing with feature flags?
A: Deploying puts the code in production; releasing turns the feature on for users, which can happen later and gradually.

Q: Why use `CREATE INDEX CONCURRENTLY` in Postgres migrations?
A: It builds the index without blocking writes to the table, avoiding downtime on large tables.

@@ 2 | MODULE | GitOps | Git as the source of truth for cluster state, Argo CD, and automated canaries with Argo Rollouts | MUST
# GitOps

GitOps applies the Kubernetes reconciliation idea to delivery itself. The desired state of every environment lives in Git; an agent inside the cluster continuously compares the cluster with Git and fixes any difference. Deploying becomes a pull request, rollback becomes a revert, and the audit log is the Git history. CI no longer needs cluster credentials. This section sets up Argo CD for ShipIt's three environments and then replaces the plain Deployment with an Argo Rollouts canary that promotes or aborts based on Prometheus metrics.

@@ 3 | TOPIC | GitOps principles and Argo CD | Declarative, versioned, pulled and reconciled; Applications, sync policies, app-of-apps and image tag updates | MUST
# GitOps principles and Argo CD

## 1. In Simple Words

**Analogy: a building manager with the official floor plan.** The official plan is kept in the town archive (Git). The building manager walks the floors every few minutes; if someone moved a wall without updating the plan, the manager puts it back. To change the building, you file a new plan, it gets approved, and the manager makes the building match.

| Building | GitOps |
|---|---|
| Official floor plan in the archive | Manifests in a Git repository |
| Approval of a new plan | Pull request review |
| Building manager | Argo CD (or Flux) running in the cluster |
| Walking the floors | Continuous reconciliation |
| Unapproved wall moved back | Self-heal reverting manual drift |
| Going back to last year's plan | `git revert` as rollback |

The cluster pulls its desired state from Git and keeps itself in line with it. People and pipelines change Git, not the cluster.

## 2. How It Works

**The four OpenGitOps principles:** the system is (1) **declarative**, (2) **versioned and immutable** (stored in Git with history), (3) **pulled automatically** by agents, and (4) **continuously reconciled**.

**Argo CD objects**

| Object | Purpose |
|---|---|
| `Application` | One source (repo, path, revision; plain YAML, Kustomize or Helm) deployed to one destination (cluster, namespace) |
| `AppProject` | Guardrails: allowed repos, destinations and resource kinds; RBAC for teams |
| `ApplicationSet` | Generates many Applications from a template (per environment, per cluster, per folder) |

**Sync status and health.** *Synced/OutOfSync* compares Git with the cluster. *Healthy/Progressing/Degraded* reflects resource health (for example a Deployment's rollout state).

**Sync policy options**

| Option | Effect |
|---|---|
| `automated` | Sync when Git changes, without a click |
| `prune: true` | Delete resources removed from Git |
| `selfHeal: true` | Revert manual changes in the cluster |
| `syncOptions: CreateNamespace=true` | Create the destination namespace |
| Sync waves and hooks | Order resources (`argocd.argoproj.io/sync-wave`) and run `PreSync` Jobs such as migrations |

**Repo layout.** Many teams keep manifests in a separate GitOps repo (or folder) so application commits and deployment changes have separate histories and permissions. CI's last step opens a PR or commits a tag bump to that repo. Argo CD Image Updater can also watch the registry and write the new tag back to Git (verify current version and maturity).

**App of apps.** One root Application points at a folder of Application manifests, so the whole platform (ingress controller, cert-manager, monitoring, ShipIt) is bootstrapped from Git.

**Argo CD versus Flux:** both are CNCF graduated GitOps tools. Argo CD has a strong web UI and Application model; Flux is a set of controllers with a CLI-first, composable approach.

## 3. Worked Example

ShipIt's GitOps repo:

```text
shipit-gitops/
  apps/
    shipit-staging.yaml
    shipit-prod.yaml
  shipit/                       # Kustomize base and overlays from Phase 6
    base/
    overlays/staging/
    overlays/prod/
```

`apps/shipit-prod.yaml`:

```yaml
apiVersion: argoproj.io/v1alpha1
kind: Application
metadata:
  name: shipit-prod
  namespace: argocd
spec:
  project: shipit
  source:
    repoURL: https://github.com/shipit-demo/shipit-gitops.git
    targetRevision: main
    path: shipit/overlays/prod
  destination:
    server: https://kubernetes.default.svc
    namespace: shipit
  syncPolicy:
    automated:
      prune: true
      selfHeal: true
    syncOptions:
      - CreateNamespace=true
```

CI's final step after publishing image `sha-9d41e07` (for staging it commits directly; for prod it opens a PR):

```bash
git clone https://x-access-token:${GITOPS_TOKEN}@github.com/shipit-demo/shipit-gitops.git
cd shipit-gitops/shipit/overlays/staging
kustomize edit set image "ghcr.io/shipit-demo/shipit-api@${IMAGE_DIGEST}"
git commit -am "deploy shipit-api sha-9d41e07 to staging"
git push
```

What follows:
1. Argo CD notices the new commit (polling about every 3 minutes by default, or instantly with a webhook).
2. The `shipit-staging` Application becomes OutOfSync and auto-syncs, applying the rendered overlay.
3. The Deployment rolls out; Argo CD shows Progressing, then Healthy.
4. Someone runs `kubectl scale deployment shipit-api --replicas=1 -n shipit` during an incident. With `selfHeal`, Argo CD restores the Git value within seconds to minutes, so emergency changes must also go through Git (or self-heal must be paused deliberately).
5. Rollback: `git revert` the tag bump commit; Argo CD syncs the previous digest.

`GITOPS_TOKEN` should be a fine-grained token or GitHub App token limited to the GitOps repo; the CI system never holds cluster credentials.

## 4. Pitfalls

- **CI still running `kubectl apply` in parallel with Argo CD.** Two controllers fight. Fix: Git is the only path to the cluster.
- **Secrets committed in plain text to the GitOps repo.** Fix: External Secrets or Sealed Secrets (Phase 10).
- **`prune` without care.** Moving a file can delete production resources. Fix: review diffs in PRs; use `Prune=false` annotations for critical resources.
- **One giant Application for everything.** Slow syncs and blast radius. Fix: one Application per service per environment, generated with ApplicationSets.
- **Mutable tags in Git.** Argo CD cannot see a change if the tag is reused. Fix: unique SHA tags or digests.

## 5. Try It

1. Write an ApplicationSet with a list generator that creates `shipit-staging` and `shipit-prod` from one template.
2. Why is `git revert` a better rollback than `kubectl rollout undo` in a GitOps setup?

<details><summary>Answer</summary>
1. `generators: - list: elements: [{env: staging, ns: shipit-staging}, {env: prod, ns: shipit}]`, and a template with `name: 'shipit-{{env}}'`, `path: 'shipit/overlays/{{env}}'`, `namespace: '{{ns}}'`.
2. `rollout undo` changes the cluster but not Git, so Argo CD sees drift and reapplies the bad version; a revert changes the source of truth and keeps history.
</details>

## 6. Recall

Q: What are the four GitOps principles?
A: Declarative desired state, versioned and immutable storage, automatic pulling by agents, and continuous reconciliation.

Q: What do `prune` and `selfHeal` do in an Argo CD sync policy?
A: `prune` deletes resources removed from Git; `selfHeal` reverts manual changes made in the cluster.

Q: How does CI deploy in a GitOps model?
A: It updates the image tag or digest in the GitOps repo (commit or PR), and Argo CD applies the change.

Q: What is an ApplicationSet?
A: An Argo CD resource that generates many Applications from a template, for example one per environment or cluster.

@@ 3 | TOPIC | Progressive delivery with Argo Rollouts | Rollout resource, canary steps, traffic routing, AnalysisTemplates with Prometheus, and automatic abort | SHOULD
# Progressive delivery with Argo Rollouts

## 1. In Simple Words

**Analogy: a new medicine trial with a safety board.** The new drug goes to a small group first. A safety board checks the results at fixed points. If side effects exceed a threshold, the trial stops immediately and everyone goes back to the old drug. If results are good, the group grows in stages.

| Medicine trial | Argo Rollouts |
|---|---|
| Small first group | `setWeight: 10` |
| Fixed check points | `pause` steps and analysis runs |
| Safety board | AnalysisTemplate querying Prometheus |
| Side-effect threshold | `successCondition` such as error rate below 1% |
| Stop and revert | Automatic abort to the stable ReplicaSet |
| Expanding the trial | Next step: 25%, 50%, 100% |

Argo Rollouts replaces a Deployment with a Rollout resource that knows how to run canary and blue-green releases step by step, with automated metric checks.

## 2. How It Works

**The Rollout resource** has the same Pod template as a Deployment plus a `strategy` with `canary` or `blueGreen`. The Rollouts controller manages a stable and a canary ReplicaSet.

**Canary steps**

| Step | Meaning |
|---|---|
| `setWeight: 20` | Send 20% of traffic to the canary |
| `pause: {duration: 5m}` | Wait (or `pause: {}` to wait for manual promotion) |
| `analysis` | Run an AnalysisTemplate inline and block until it passes or fails |
| `setCanaryScale` | Control canary replica count separately from weight |

A **background analysis** can run during the whole rollout and abort at any point.

**Traffic routing.** Without a router, weights are approximated with replica counts. With `trafficRouting` (NGINX, ALB, Istio, Traefik, SMI, Gateway API through a plugin; verify current support) the controller sets exact weights on the router, using a `canaryService` and `stableService`.

**AnalysisTemplate** defines metrics with a provider (Prometheus, Datadog, CloudWatch, web, Job), an `interval`, a `count`, a `successCondition` and a `failureLimit`. If the analysis fails, the Rollout aborts: traffic goes back to stable and the canary scales down. The Rollout stays *Degraded* until a new version is pushed or someone retries.

**With Argo CD:** Argo CD syncs the Rollout from Git like any resource and shows its health; the `kubectl argo rollouts` plugin and dashboard show step progress.

## 3. Worked Example

ShipIt production Rollout (Pod template shortened) using NGINX traffic routing:

```yaml
apiVersion: argoproj.io/v1alpha1
kind: Rollout
metadata:
  name: shipit-api
  namespace: shipit
spec:
  replicas: 6
  selector:
    matchLabels:
      app.kubernetes.io/name: shipit-api
  template:
    metadata:
      labels:
        app.kubernetes.io/name: shipit-api
    spec:
      containers:
        - name: api
          image: ghcr.io/shipit-demo/shipit-api:sha-9d41e07
          ports:
            - name: http
              containerPort: 8080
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
        - analysis:
            templates:
              - templateName: shipit-error-rate
---
apiVersion: argoproj.io/v1alpha1
kind: AnalysisTemplate
metadata:
  name: shipit-error-rate
  namespace: shipit
spec:
  metrics:
    - name: error-rate
      interval: 1m
      count: 5
      failureLimit: 1
      successCondition: result[0] < 0.01
      provider:
        prometheus:
          address: http://prometheus-operated.monitoring.svc:9090
          query: |
            sum(rate(http_server_requests_seconds_count{service="shipit-api-canary",status=~"5.."}[2m]))
            /
            sum(rate(http_server_requests_seconds_count{service="shipit-api-canary"}[2m]))
```

Walkthrough of a release:
1. CI bumps the image in Git; Argo CD syncs; the Rollouts controller starts a canary ReplicaSet and sets 10% weight on the NGINX canary Ingress it manages.
2. After 5 minutes, analysis queries the canary's 5xx ratio every minute, 5 times. Each result must be below 1%; more than one failure (`failureLimit: 1`) aborts.
3. If it passes: 50% for 10 minutes, analysis again, then the last step completes and the canary becomes the new stable at 100%.
4. If the canary returns 3% errors: two failed measurements → abort → 100% traffic back to stable within seconds, canary scaled down, Argo CD shows the app Degraded, and the team is alerted.

The query assumes Micrometer's `http_server_requests_seconds_count` metric with a `service` label added by the Prometheus scrape configuration (Phase 9); adjust labels to your setup. Total time for a good release: about 25 minutes, with no human in the loop.

## 4. Pitfalls

- **Analysis on metrics without enough traffic.** `NaN` or noisy results. Fix: handle empty results in the condition (for example `len(result) == 0 || result[0] < 0.01`, with care), longer windows, or synthetic load.
- **Comparing the canary against nothing.** Fixed thresholds miss gradual regressions. Fix: also compare canary with stable latency.
- **Forgetting that Argo CD and Rollouts both touch weights.** Fix: let Rollouts own the canary Ingress; ignore its managed fields in Argo CD if needed.
- **HPA targeting a Deployment that no longer exists.** Fix: point `scaleTargetRef` at the Rollout (`kind: Rollout`, `apiVersion: argoproj.io/v1alpha1`).
- **No alert on aborted rollouts.** A failed release sits unnoticed. Fix: Argo CD notifications or alerts on Rollout phase.

## 5. Try It

1. Add a second metric to the AnalysisTemplate: p95 latency of the canary below 300 ms, using `histogram_quantile`.
2. With `interval: 1m`, `count: 5` and `failureLimit: 1`, how many failed measurements abort the rollout?

<details><summary>Answer</summary>
1. `query: histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{service="shipit-api-canary"}[2m])))` with `successCondition: result[0] < 0.3` (seconds). Histogram buckets must be enabled in Micrometer.
2. Two. The analysis fails when failures exceed `failureLimit`, so one failure is tolerated and the second aborts.
</details>

## 6. Recall

Q: What does Argo Rollouts add on top of a Deployment?
A: Step-by-step canary and blue-green strategies with traffic weights, pauses and automated metric analysis.

Q: What is an AnalysisTemplate?
A: A reusable definition of metric queries, intervals and success or failure conditions used to judge a rollout.

Q: What happens when a canary analysis fails?
A: The Rollout aborts: traffic returns to the stable version and the canary ReplicaSet is scaled down.

Q: Why use traffic routing integration instead of replica-based weights?
A: Routers set exact percentages independent of replica counts, so 10% means 10% even with few Pods.
