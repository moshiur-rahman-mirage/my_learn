@@ 1 | MODULE | Phase 6 — Packaging: Helm and Kustomize | Templated charts, releases and rollbacks, and patch-based overlays for multiple environments |
# Phase 6: Packaging: Helm and Kustomize

By now ShipIt has a Deployment, Service, Ingress, ConfigMap, HPA, PDB, ServiceAccount and NetworkPolicies, and it must run in dev, staging and prod with different replica counts, hostnames, resources and image tags. Copying the YAML three times and editing by hand guarantees drift. This phase covers the two standard answers.

**Helm** is a package manager: a chart is a set of templates plus default values, and each installation is a versioned release you can upgrade and roll back. It is also how you install most third-party software (cert-manager, Prometheus, Argo CD). **Kustomize** takes plain YAML and applies patches per environment, with no templating language; it is built into `kubectl`. Many teams use both: Helm for third-party apps, Kustomize or Helm for their own. Argo CD (Phase 7) understands both natively.

```mermaid
flowchart LR
    A["Helm chart structure"] --> B["Releases, upgrades, rollbacks"]
    B --> C["Kustomize overlays"]
    C --> D["Argo CD in Phase 7"]
```

**Prerequisites:** Phases 4–5. Install Helm 3.x or 4.x (verify current version; Helm 4 renamed a few flags); Kustomize ships with `kubectl` (`kubectl apply -k`).

@@ 2 | MODULE | Helm | Charts, values and templates, then releases, upgrades, rollbacks and dependencies | MUST
# Helm

Helm turns a folder of templated manifests into an installable, versioned package. You write templates once, expose the parts that vary as values, and install the chart many times with different values files. Helm records every install and upgrade as a release revision stored in the cluster, so you can see history and roll back. The first topic builds a chart for ShipIt; the second covers the release lifecycle, hooks, dependencies, OCI registries, and the habits that keep charts maintainable.

@@ 3 | TOPIC | Helm charts: structure, values and templates | Chart.yaml, values.yaml, Go templates, helpers, and rendering locally | MUST
# Helm charts: structure, values and templates

## 1. In Simple Words

**Analogy: a form letter with mail merge.** You write one letter with blanks ("Dear {name}, your order {number}…") and a spreadsheet of values per recipient. Mail merge produces a finished letter for each row. You fix a typo once in the template, not in a thousand letters.

| Mail merge | Helm |
|---|---|
| Letter template with blanks | `templates/*.yaml` with `{{ .Values.x }}` |
| Default values | `values.yaml` |
| One recipient's spreadsheet row | `values-prod.yaml` or `--set` overrides |
| The merge step | `helm template` / `helm install` rendering |
| The finished letters | Plain Kubernetes manifests sent to the API |

A chart is a template package. Values fill the blanks. Helm renders plain YAML and applies it.

## 2. How It Works

**Chart layout**

```text
deploy/helm/shipit-api/
  Chart.yaml            # name, chart version, appVersion, dependencies
  values.yaml           # defaults
  values.schema.json    # optional: validates values
  templates/
    _helpers.tpl        # named templates (labels, names)
    deployment.yaml
    service.yaml
    ingress.yaml
    hpa.yaml
    NOTES.txt           # printed after install
```

**Two versions in `Chart.yaml`:** `version` is the chart's own SemVer (bump on every chart change); `appVersion` is the app version it deploys by default (ShipIt `1.4.0`).

**Template language** is Go templates plus Sprig functions:

| Construct | Example | Purpose |
|---|---|---|
| Value lookup | `{{ .Values.image.tag }}` | Insert a value |
| Built-ins | `.Release.Name`, `.Release.Namespace`, `.Chart.AppVersion` | Release and chart metadata |
| Default | `{{ .Values.image.tag \| default .Chart.AppVersion }}` | Fallback |
| Condition | `{{- if .Values.ingress.enabled }} ... {{- end }}` | Optional resources |
| Loop | `{{- range .Values.ingress.hosts }}` | Repeated blocks |
| Indentation | `{{- toYaml .Values.resources \| nindent 12 }}` | Insert a YAML block at the right depth |
| Named template | `{{ include "shipit-api.labels" . }}` | Reuse from `_helpers.tpl` |
| Checksum | `{{ include (print $.Template.BasePath "/configmap.yaml") . \| sha256sum }}` | Roll Pods on config change |

`{{-` and `-}}` trim whitespace on that side; indentation mistakes are the most common Helm bug.

**Precedence of values** (last wins): chart `values.yaml` → `-f values-staging.yaml` (in order given) → `--set key=value`.

## 3. Worked Example

`values.yaml` (excerpt):

```yaml
replicaCount: 3
image:
  repository: ghcr.io/shipit-demo/shipit-api
  tag: ""
resources:
  requests:
    cpu: 500m
    memory: 1Gi
  limits:
    memory: 1Gi
ingress:
  enabled: true
  className: nginx
  host: api.shipit.example.com
autoscaling:
  enabled: false
  minReplicas: 3
  maxReplicas: 12
```

`templates/deployment.yaml` (excerpt):

```gotemplate
apiVersion: apps/v1
kind: Deployment
metadata:
  name: {{ include "shipit-api.fullname" . }}
  labels:
    {{- include "shipit-api.labels" . | nindent 4 }}
spec:
  {{- if not .Values.autoscaling.enabled }}
  replicas: {{ .Values.replicaCount }}
  {{- end }}
  selector:
    matchLabels:
      {{- include "shipit-api.selectorLabels" . | nindent 6 }}
  template:
    metadata:
      labels:
        {{- include "shipit-api.selectorLabels" . | nindent 8 }}
    spec:
      containers:
        - name: api
          image: "{{ .Values.image.repository }}:{{ .Values.image.tag | default .Chart.AppVersion }}"
          ports:
            - name: http
              containerPort: 8080
          resources:
            {{- toYaml .Values.resources | nindent 12 }}
```

`values-prod.yaml` overrides only what differs:

```yaml
replicaCount: 6
image:
  tag: sha-9d41e07
autoscaling:
  enabled: true
  minReplicas: 6
  maxReplicas: 20
```

Render locally before installing:

```bash
helm lint deploy/helm/shipit-api
helm template shipit-api deploy/helm/shipit-api -f deploy/helm/shipit-api/values-prod.yaml -n shipit > /tmp/rendered.yaml
```

With prod values, autoscaling is enabled, so the rendered Deployment has **no** `replicas` field (the HPA owns it), and the image becomes `ghcr.io/shipit-demo/shipit-api:sha-9d41e07`. Without a tag override, it would fall back to `appVersion`, giving `:1.4.0`. The `nindent 12` puts the resources block exactly under `resources:` at 12 spaces.

## 4. Pitfalls

- **Wrong indentation with `toYaml`.** Invalid YAML or fields in the wrong place. Fix: always `nindent` with the right number, and check with `helm template`.
- **Templating everything.** A values file that mirrors the whole Kubernetes API is harder than plain YAML. Fix: expose only what really varies.
- **Not bumping `version`.** Caches and repositories serve stale charts. Fix: bump chart version on every change, ideally in CI.
- **Secrets in values files committed to Git.** Fix: reference existing Secrets created by External Secrets (Phase 10).
- **Unquoted strings that look like numbers or booleans** (`tag: 1.10` becomes `1.1`). Fix: quote values, or use `| quote` in templates.

## 5. Try It

1. Add a `podAnnotations` value (map) and render it into the Pod template metadata using `toYaml` and `nindent`, only when non-empty.
2. With `values.yaml` saying `replicaCount: 3`, `-f values-prod.yaml` saying 6 and `--set replicaCount=8`, what is rendered?

<details><summary>Answer</summary>
1. Under `template.metadata`: `{{- with .Values.podAnnotations }}` newline `annotations:` newline `{{- toYaml . | nindent 8 }}` newline `{{- end }}` (indent the `annotations:` key to 6 spaces).
2. `replicas: 8`, since `--set` has the highest precedence (assuming autoscaling is disabled).
</details>

## 6. Recall

Q: What is the difference between `version` and `appVersion` in Chart.yaml?
A: `version` is the chart package's SemVer; `appVersion` is the application version the chart deploys by default.

Q: What is the precedence order of Helm values?
A: Chart `values.yaml`, then `-f` files in order, then `--set`, with later sources overriding earlier ones.

Q: Why use `nindent` with `toYaml`?
A: To insert a YAML block on a new line at the correct indentation inside the template.

Q: How do you see what a chart will produce without installing it?
A: `helm template` (or `helm install --dry-run`), together with `helm lint`.

@@ 3 | TOPIC | Helm releases, upgrades, rollbacks and dependencies | Release lifecycle, atomic upgrades, hooks, subcharts, OCI registries and helm diff | SHOULD
# Helm releases, upgrades, rollbacks and dependencies

## 1. In Simple Words

**Analogy: software updates on your phone with a restore point.** Each update is recorded with a version number. If the new version misbehaves, you restore the previous one. Some updates run a one-off migration step before installing, and some apps install helper apps they depend on.

| Phone updates | Helm |
|---|---|
| Installed app | Release (`shipit-api` in namespace `shipit`) |
| Update history | Release revisions (stored as Secrets in the namespace) |
| Restore point | `helm rollback shipit-api 4` |
| One-off migration step | Hook (`pre-upgrade` Job) |
| Helper apps installed alongside | Chart dependencies (subcharts) |
| App store | Chart repository or OCI registry |

A release is one installation of a chart. Every install, upgrade or rollback creates a new revision you can inspect and return to.

## 2. How It Works

**Lifecycle commands**

| Command | What it does |
|---|---|
| `helm upgrade --install NAME CHART -n NS -f values.yaml` | Install if missing, else upgrade (idempotent, ideal for CI) |
| `helm upgrade ... --atomic --timeout 5m` | Wait for resources to be ready; roll back automatically on failure (newer Helm versions rename this option; verify current version) |
| `helm history NAME -n NS` | List revisions with status |
| `helm rollback NAME REVISION -n NS` | Re-apply an earlier revision as a new revision |
| `helm get values NAME -n NS` | Values used by the current release |
| `helm get manifest NAME -n NS` | Rendered manifests of the current release |
| `helm uninstall NAME -n NS` | Delete the release's resources |

**How upgrades are computed.** Helm 3 uses a three-way merge between the old manifest, the new manifest and the live state, so manual changes to fields the chart manages may be overwritten.

**Hooks** run resources at lifecycle points: `pre-install`, `post-install`, `pre-upgrade`, `post-upgrade`, `pre-delete`, `test`. A typical use is a database migration Job before upgrade. Hook resources are not managed like normal release resources; set `helm.sh/hook-delete-policy`. With GitOps tools, hooks are translated (Argo CD maps them to sync hooks), so check behaviour.

**Dependencies** are declared in `Chart.yaml` and pulled with `helm dependency update`. Values for a subchart go under its name (`postgresql.auth.database`). Use `condition: postgresql.enabled` to make them optional.

**Distribution.** Charts can be pushed to OCI registries (GHCR, ECR) like images: `helm push shipit-api-0.5.0.tgz oci://ghcr.io/shipit-demo/charts`. Classic HTTP chart repositories (`index.yaml`) still exist.

**helm-diff plugin.** `helm diff upgrade ...` shows what would change, the Helm equivalent of `kubectl diff`.

## 3. Worked Example

ShipIt's `Chart.yaml` with an optional Bitnami-style Postgres for dev:

```yaml
apiVersion: v2
name: shipit-api
description: ShipIt order API
type: application
version: 0.5.0
appVersion: "1.4.0"
dependencies:
  - name: postgresql
    version: "15.x.x"
    repository: oci://registry-1.docker.io/bitnamicharts
    condition: postgresql.enabled
```

(The dependency version and repository are illustrative; check availability and licensing of third-party charts before relying on them, and verify current version.)

A release session:

```bash
helm dependency update deploy/helm/shipit-api
helm upgrade --install shipit-api deploy/helm/shipit-api -n shipit-staging --create-namespace \
  -f deploy/helm/shipit-api/values-staging.yaml --set image.tag=sha-9d41e07 --atomic --timeout 5m

helm history shipit-api -n shipit-staging
# REVISION  STATUS      CHART             APP VERSION  DESCRIPTION
# 3         superseded  shipit-api-0.4.2  1.3.2        Upgrade complete
# 4         superseded  shipit-api-0.5.0  1.4.0        Upgrade complete
# 5         deployed    shipit-api-0.5.0  1.4.0        Upgrade complete

helm rollback shipit-api 4 -n shipit-staging
# creates revision 6, identical in content to revision 4
```

Notes:
- `--atomic` waits until Deployments are ready. If the new Pods never become Ready within 5 minutes, Helm rolls back to the previous revision automatically, and the CI job fails.
- APP VERSION in history shows `appVersion` from the chart even though `image.tag` was overridden, a reminder that the history column is not proof of the running image.
- Rollback never rewrites history; it adds a new revision. The `--set image.tag` was part of revision 5's values; revision 4's values are restored with it.

## 4. Pitfalls

- **Upgrades without waiting.** Helm reports success while Pods crash. Fix: `--wait` or `--atomic` with a timeout.
- **`--set` for many values in CI.** Hard to review and reproduce. Fix: values files in Git, `--set` only for the image tag.
- **Hook Jobs that are not idempotent or never cleaned up.** The next upgrade fails because the Job exists. Fix: `hook-delete-policy: before-hook-creation,hook-succeeded` and idempotent migrations.
- **Manual `kubectl edit` on Helm-managed resources.** Overwritten or causes confusing diffs. Fix: change values and upgrade.
- **Unpinned dependency ranges in production.** Fix: commit `Chart.lock` and pin versions.

## 5. Try It

1. Install ShipIt's chart twice in the same cluster as `shipit-api-blue` and `shipit-api-green` in one namespace. What must the templates do to avoid name collisions?
2. After `helm rollback shipit-api 4`, what number does the new revision get if the latest was 5?

<details><summary>Answer</summary>
1. Derive resource names from `.Release.Name` (the `fullname` helper) and include `app.kubernetes.io/instance: {{ .Release.Name }}` in selector labels so Services select only their own release's Pods.
2. 6. A rollback is recorded as a new revision with the old content.
</details>

## 6. Recall

Q: What is a Helm release?
A: One installed instance of a chart in a namespace, with a numbered history of revisions.

Q: What does `helm upgrade --install --atomic` do?
A: Installs or upgrades idempotently, waits for readiness, and rolls back automatically if the upgrade fails.

Q: What are Helm hooks used for?
A: Running resources such as migration Jobs at lifecycle points like pre-upgrade or post-install.

Q: How does `helm rollback` record history?
A: It creates a new revision whose content matches the chosen earlier revision.

@@ 2 | MODULE | Kustomize | Plain-YAML bases and overlays, patches, generators, and choosing between Kustomize and Helm | MUST
# Kustomize

Kustomize starts from the opposite philosophy to Helm: no templates at all. You keep valid, plain Kubernetes YAML as a base and describe per-environment differences as patches in overlays. Because everything stays real YAML, any tool can read the base, and diffs between environments are small and explicit. Kustomize is built into `kubectl` and supported natively by Argo CD. This topic builds ShipIt's base and three overlays, then compares the two tools so you can choose deliberately.

@@ 3 | TOPIC | Kustomize bases and overlays | kustomization.yaml, patches, images, generators, components, and Kustomize versus Helm | MUST
# Kustomize bases and overlays

## 1. In Simple Words

**Analogy: a base recipe with regional variations.** A restaurant chain has one master recipe for its curry. The Delhi branch adds more chilli, the London branch uses less salt. Each branch keeps only a card saying "master recipe, plus these changes", never a full rewritten copy.

| Restaurant chain | Kustomize |
|---|---|
| Master recipe | Base: plain YAML manifests |
| Branch card "plus these changes" | Overlay: `kustomization.yaml` with patches |
| More chilli | A patch changing replicas or resources |
| Branch name on the menu | `namePrefix`, `namespace`, labels |
| Spice mix prepared fresh each day | ConfigMap generator with a content hash |

Kustomize reads a base, applies an overlay's changes, and outputs final YAML. No template syntax: every file is valid Kubernetes YAML on its own.

## 2. How It Works

**`kustomization.yaml` fields**

| Field | Purpose |
|---|---|
| `resources` | Files or directories (other kustomizations) to include |
| `namespace` | Set namespace on all objects |
| `namePrefix` / `nameSuffix` | Rename all objects (references are updated) |
| `labels` | Add labels (optionally to selectors too) |
| `images` | Change image name, tag or digest without a patch |
| `replicas` | Change replica counts |
| `patches` | Strategic merge patches or JSON 6902 patches, targeted by kind and name |
| `configMapGenerator` / `secretGenerator` | Generate ConfigMaps from literals or files, with a hash suffix |
| `components` | Reusable optional bundles of changes (for example "enable HPA") |
| `helmCharts` | Inflate a Helm chart (needs `--enable-helm`) |

**Hash suffix magic.** A generated ConfigMap gets a name like `shipit-config-7h2m9k4d5c`. References in Deployments are rewritten to the hashed name, so changing the config changes the Pod template and triggers a rollout automatically.

**Commands:** `kubectl kustomize deploy/kustomize/overlays/prod` renders; `kubectl apply -k ...` applies; `kubectl diff -k ...` previews. The standalone `kustomize` binary is usually newer than the one in `kubectl`.

**Kustomize versus Helm**

| Question | Kustomize | Helm |
|---|---|---|
| Templating language | None, plain YAML plus patches | Go templates |
| Packaging and versioning | No package format | Versioned charts in repositories |
| Release history and rollback | None (Git and GitOps provide it) | Built in |
| Best for | Your own apps with a few environments | Distributing apps to many users; third-party software |
| Learning curve | Low | Medium |
| Logic (loops, conditionals) | Very limited (by design) | Full |

A common setup: install third-party software with Helm charts, deploy your own services with Kustomize (or a simple in-house Helm chart), all through Argo CD.

## 3. Worked Example

```text
deploy/kustomize/
  base/
    kustomization.yaml
    deployment.yaml
    service.yaml
  overlays/
    staging/kustomization.yaml
    prod/kustomization.yaml
    prod/resources-patch.yaml
```

`base/kustomization.yaml`:

```yaml
apiVersion: kustomize.config.k8s.io/v1beta1
kind: Kustomization
resources:
  - deployment.yaml
  - service.yaml
labels:
  - pairs:
      app.kubernetes.io/part-of: shipit
configMapGenerator:
  - name: shipit-config
    literals:
      - LOGGING_LEVEL_COM_SHIPIT=INFO
```

`overlays/prod/kustomization.yaml`:

```yaml
apiVersion: kustomize.config.k8s.io/v1beta1
kind: Kustomization
namespace: shipit
resources:
  - ../../base
images:
  - name: ghcr.io/shipit-demo/shipit-api
    newTag: sha-9d41e07
replicas:
  - name: shipit-api
    count: 6
patches:
  - path: resources-patch.yaml
configMapGenerator:
  - name: shipit-config
    behavior: merge
    literals:
      - SPRING_PROFILES_ACTIVE=prod
```

`overlays/prod/resources-patch.yaml` (a strategic merge patch, matched by kind and name):

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: shipit-api
spec:
  template:
    spec:
      containers:
        - name: api
          resources:
            requests:
              cpu: "1"
              memory: 2Gi
            limits:
              memory: 2Gi
```

Render with `kubectl kustomize deploy/kustomize/overlays/prod`. The output has every object in namespace `shipit`, the image tag `sha-9d41e07`, 6 replicas, 1 CPU / 2 Gi for the `api` container (merged by container name, other fields untouched), and a ConfigMap named `shipit-config-<hash>` containing both `LOGGING_LEVEL_COM_SHIPIT=INFO` and `SPRING_PROFILES_ACTIVE=prod`. The Deployment's `configMapRef` is rewritten to that hashed name, assuming the base Deployment uses `envFrom` with `shipit-config`. In CI, bumping the tag is one command: `kustomize edit set image ghcr.io/shipit-demo/shipit-api:sha-1a2b3c4` run inside the overlay folder.

## 4. Pitfalls

- **Copying the base into each overlay.** You lose the point. Fix: overlays contain only differences.
- **Patches that do not match** (wrong name or kind). Kustomize errors or silently adds an object, depending on patch type. Fix: render and review the output in CI.
- **Using `commonLabels` carelessly.** It also changes selectors, which are immutable on existing Deployments. Fix: `labels` with `includeSelectors: false` (the default for `labels`) for new labels.
- **Disabling the name hash** (`disableNameSuffixHash`) without another rollout trigger. Config changes stop rolling Pods. Fix: keep the hash.
- **Trying to build logic in Kustomize.** Fix: if you need loops and conditionals, use Helm.

## 5. Try It

1. Add a `dev` overlay that sets namespace `shipit-dev`, 1 replica and image tag `dev-latest-sha`, and adds a `postgres` StatefulSet only in dev.
2. Why does changing a literal in `configMapGenerator` cause ShipIt Pods to restart, while editing a plain ConfigMap does not?

<details><summary>Answer</summary>
1. `resources: [../../base, postgres.yaml]`, `namespace: shipit-dev`, `replicas` with count 1, `images` with `newTag`. The StatefulSet file lives only in the dev overlay folder.
2. The generator puts a content hash in the ConfigMap's name, and Kustomize rewrites the Deployment's reference; the changed Pod template triggers a rollout. A plain ConfigMap edit leaves the Pod template unchanged.
</details>

## 6. Recall

Q: What is the core idea of Kustomize?
A: Keep plain YAML in a base and apply per-environment changes as patches in overlays, with no templating.

Q: How does Kustomize trigger rollouts on config changes?
A: Generated ConfigMaps and Secrets get a content-hash name suffix, and references to them are rewritten, so the Pod template changes.

Q: When is Helm a better fit than Kustomize?
A: When you distribute an app to many users as a versioned package or need real logic (loops, conditionals) and release history.

Q: How do you change an image tag in a Kustomize overlay without a patch?
A: Use the `images` field (or `kustomize edit set image`) with `newTag` or `digest`.
