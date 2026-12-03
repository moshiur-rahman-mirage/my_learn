@@ 1 | MODULE | Phase 10 — DevSecOps: Supply Chain, Secrets and Pod Security | Security scanning in the pipeline, SBOMs and image signing, secrets management, and hardened Pods with admission policy |
# Phase 10: DevSecOps: Supply Chain, Secrets and Pod Security

Every phase so far has added a security habit along the way: non-root images, scanning, OIDC instead of keys, RBAC, NetworkPolicies. This phase pulls them together into a deliberate DevSecOps practice, where security checks run automatically in the same pipeline as tests, instead of in a review at the end.

Two attack surfaces get attention. The **software supply chain**: everything between a developer's keyboard and the running container (dependencies, build systems, registries) can be tampered with, so you scan code and dependencies, produce SBOMs, sign images and verify signatures before they run. The **runtime**: secrets must come from a proper store rather than Git, and Pods must run with minimal privileges enforced by policy, not by hope. ShipIt finishes this phase with a signed image, an SBOM, secrets synced from AWS Secrets Manager and Pods that pass the Kubernetes `restricted` Pod Security Standard.

```mermaid
flowchart LR
    A["Pipeline scanning"] --> B["SBOM, signing, provenance"]
    B --> C["Secrets management"]
    C --> D["Pod security and admission policy"]
```

**Prerequisites:** Phases 3, 5 and 7.

@@ 2 | MODULE | Securing the supply chain | Scanning code, dependencies, secrets and IaC in CI, then proving what you built with SBOMs, signatures and provenance | MUST
# Securing the supply chain

Attacks such as compromised build servers, malicious package versions and hijacked CI actions showed that attackers often target how software is built rather than the software itself. Defence works in two layers. First, find known problems early: static analysis of your code, dependency and image vulnerability scanning, secret detection and infrastructure-as-code checks, all as pipeline gates. Second, make the artifact verifiable: an SBOM listing what is inside, a cryptographic signature saying who built it, and provenance saying how, which the cluster checks before admitting the image.

@@ 3 | TOPIC | Security scanning in the pipeline | SAST, dependency scanning, secret detection, IaC and container scanning, and shifting left without noise | MUST
# Security scanning in the pipeline

## 1. In Simple Words

**Analogy: airport security layers.** Your bag is checked when you check in (dependencies), scanned by X-ray (image scan), your pockets are checked at the gate (secrets), and the aircraft itself is inspected by engineers (infrastructure config). Each layer catches different things; none catches everything.

| Airport | Pipeline |
|---|---|
| Inspecting what you wrote on the forms | SAST: static analysis of your own code |
| Checking the bags you brought | SCA: dependency vulnerability scanning |
| Pocket check for forbidden items | Secret scanning |
| Aircraft maintenance inspection | IaC scanning (Terraform, Kubernetes YAML, Dockerfiles) |
| Final X-ray before boarding | Container image scanning |
| Test flight | DAST: testing the running app |

"Shift left" means running these checks early, in pull requests, where fixing is cheap.

## 2. How It Works

| Check | Finds | Example tools | When |
|---|---|---|---|
| SAST | Injection, unsafe deserialization, weak crypto in your code | CodeQL, Semgrep, SonarQube, SpotBugs + Find Security Bugs | Every PR |
| SCA | Known CVEs and licence problems in dependencies | Dependabot, Renovate, OWASP Dependency-Check, Snyk, Trivy fs, OSV-Scanner | Every PR and daily |
| Secret scanning | API keys, passwords, private keys in code and history | Gitleaks, TruffleHog, GitHub secret scanning with push protection | Pre-commit hook, every push |
| IaC scanning | Public buckets, privileged Pods, open security groups | Checkov, Trivy config, KICS, kube-linter | Every PR touching infra or manifests |
| Image scanning | CVEs in OS packages and app libraries in the image | Trivy, Grype, registry scanners | After build, then continuously |
| DAST | Runtime issues: missing headers, auth flaws | OWASP ZAP baseline scan | Against staging |

**Making it work without drowning in noise**
- Gate on **new** findings in the PR diff where tools support it, and on HIGH/CRITICAL with fixes for dependencies and images.
- Upload results in SARIF so findings appear in GitHub's Security tab and inline in PRs.
- Triage with a documented exception process (reason, owner, expiry).
- Automate fixes: Dependabot or Renovate opens upgrade PRs; good test coverage makes merging them safe.
- Measure: open criticals, median time to fix, percentage of repos with scanning enabled.

**Leaked secret response:** revoke and rotate first, then remove from code. Removing from Git history alone is not enough: assume it was copied the moment it was pushed.

## 3. Worked Example

A security job added to ShipIt's CI (versions are examples; verify current version and pin by SHA):

```yaml
  security:
    runs-on: ubuntu-latest
    permissions:
      contents: read
      security-events: write
    steps:
      - uses: actions/checkout@v4
        with:
          fetch-depth: 0
      - name: Secret scan
        run: docker run --rm -v "$PWD:/repo" zricethezav/gitleaks:latest detect --source /repo --redact
      - name: Dependency and IaC scan
        run: |
          docker run --rm -v "$PWD:/src" aquasec/trivy:latest fs --scanners vuln,misconfig \
            --severity HIGH,CRITICAL --ignore-unfixed --exit-code 1 /src
      - name: CodeQL init
        uses: github/codeql-action/init@v3
        with:
          languages: java
      - name: Build for CodeQL
        run: ./mvnw -B -q compile
      - name: CodeQL analyze
        uses: github/codeql-action/analyze@v3
```

A sample run on a feature branch finds:

| Tool | Finding | Action |
|---|---|---|
| Gitleaks | AWS access key in `src/test/resources/application-test.yaml` | Revoke the key in IAM immediately, remove it, use Testcontainers/LocalStack credentials instead |
| Trivy fs | `jackson-databind` HIGH CVE with a fix in a newer patch | Bump the Spring Boot version (manages Jackson) |
| Trivy misconfig | Kubernetes Deployment without `runAsNonRoot` | Add the security context (topic below) |
| CodeQL | SQL built by string concatenation in a native query | Use a parameterized query |

Every finding appears in the PR, the job fails until the HIGH items are fixed, and the leaked key is treated as an incident, not just a code change. `fetch-depth: 0` gives Gitleaks the whole history so older leaks are found too.

## 4. Pitfalls

- **Scanning only the main branch.** Problems are found after merge. Fix: scan in PRs, plus scheduled scans of `main`.
- **Gating on everything on day one.** Hundreds of old findings block all work. Fix: baseline existing issues, gate on new ones, burn the backlog down.
- **Removing a leaked secret from history and calling it done.** Fix: revoke and rotate first.
- **Ignoring licence results.** Legal risk with copyleft dependencies. Fix: a licence policy in SCA.
- **Treating scanners as the whole security programme.** Fix: combine with threat modelling, code review and least privilege.

## 5. Try It

1. Add a Gitleaks pre-commit hook to your local ShipIt clone and try committing a fake key such as `AKIA` followed by 16 uppercase characters. What happens?
2. Which scanner type would catch a Terraform security group open to `0.0.0.0/0` on port 5432?

<details><summary>Answer</summary>
1. The hook blocks the commit and reports the rule (AWS access key) and the file and line. Tools may ignore well-known example keys; generate a random-looking one.
2. IaC scanning, such as Checkov or Trivy config.
</details>

## 6. Recall

Q: What is the difference between SAST and SCA?
A: SAST analyses your own source code for insecure patterns; SCA checks third-party dependencies for known vulnerabilities and licence issues.

Q: What is the first thing to do when a secret is pushed to Git?
A: Revoke and rotate it, because it must be assumed compromised; cleaning history comes afterwards.

Q: What does "shift left" mean in security?
A: Running security checks early in development and CI, where issues are cheaper and faster to fix.

Q: How do you keep security gates from blocking all work on legacy code?
A: Baseline existing findings, gate on new ones (and fixable HIGH/CRITICAL), and track the backlog separately.

@@ 3 | TOPIC | SBOMs, image signing and provenance | Syft SBOMs, cosign keyless signing, attestations, SLSA levels and verifying images at admission | SHOULD
# SBOMs, image signing and provenance

## 1. In Simple Words

**Analogy: a food package's ingredient list, tamper seal and factory certificate.** The ingredient list says what is inside (SBOM). The tamper-evident seal proves nobody opened it after the factory (signature). The certificate says which factory made it, with which process (provenance). The shop refuses packages without an intact seal (admission verification).

| Food package | Supply chain |
|---|---|
| Ingredient list | SBOM: software bill of materials |
| Tamper seal | Image signature (cosign) |
| Factory certificate | Provenance attestation (SLSA) |
| Supermarket checking seals | Admission controller verifying signatures |
| Public register of seals | Transparency log (Rekor) |

Signing proves an image came from your pipeline and was not changed. SBOMs and provenance prove what is in it and how it was built.

## 2. How It Works

**SBOM.** A machine-readable list of components and versions in an artifact, in SPDX or CycloneDX format. Generated by Syft, Trivy, or BuildKit (`--sbom=true`). Uses: answer "are we affected by the new CVE in library X?" in seconds across all images; licence compliance; increasingly a customer or regulatory requirement.

**Signing with Sigstore cosign**
- **Keyless signing**: in CI, cosign uses the workflow's OIDC identity to get a short-lived certificate from Fulcio (Sigstore's CA), signs the image digest, and records the signature in the Rekor transparency log. No long-lived keys to protect.
- **Key-based signing**: a key pair in KMS; simpler to reason about offline, but key management is on you.
- Signatures are stored in the registry next to the image, linked to the **digest**, never a tag.

**Attestations** are signed statements about an artifact: an SBOM attestation, a provenance attestation, a vulnerability scan result. `cosign attest` attaches them; `cosign verify-attestation` checks them.

**SLSA** (Supply-chain Levels for Software Artifacts) defines levels for build integrity. The build track roughly says: L1 provenance exists; L2 provenance is signed by a hosted build platform; L3 the build platform is hardened so even the project's own build steps cannot forge provenance (verify current spec version). GitHub's artifact attestations and the SLSA GitHub generator help reach L2–L3.

**Verification at deploy time.** An admission controller (Kyverno `verifyImages`, Sigstore policy-controller, or Ratify with Gatekeeper) rejects Pods whose images are not signed by the expected identity (for example "GitHub workflow `ci.yml` on `main` in repo `shipit-demo/shipit`").

## 3. Worked Example

Steps added to ShipIt's publish job after the image is pushed (needs `permissions: id-token: write` for keyless signing):

```yaml
      - uses: sigstore/cosign-installer@v3
      - uses: anchore/sbom-action@v0
        with:
          image: ghcr.io/shipit-demo/shipit-api@${{ steps.build.outputs.digest }}
          format: cyclonedx-json
          output-file: sbom.cdx.json
      - name: Sign image and attach SBOM attestation
        env:
          IMAGE: ghcr.io/shipit-demo/shipit-api@${{ steps.build.outputs.digest }}
        run: |
          cosign sign --yes "$IMAGE"
          cosign attest --yes --type cyclonedx --predicate sbom.cdx.json "$IMAGE"
```

Verifying from a laptop or in a deploy check:

```bash
cosign verify ghcr.io/shipit-demo/shipit-api@sha256:<digest> \
  --certificate-identity "https://github.com/shipit-demo/shipit/.github/workflows/ci.yml@refs/heads/main" \
  --certificate-oidc-issuer "https://token.actions.githubusercontent.com"
```

A Kyverno policy that enforces this in the `shipit` namespace:

```yaml
apiVersion: kyverno.io/v1
kind: ClusterPolicy
metadata:
  name: verify-shipit-images
spec:
  validationFailureAction: Enforce
  webhookTimeoutSeconds: 30
  rules:
    - name: shipit-images-signed-by-ci
      match:
        any:
          - resources:
              kinds: ["Pod"]
              namespaces: ["shipit", "shipit-staging"]
      verifyImages:
        - imageReferences:
            - "ghcr.io/shipit-demo/shipit-api*"
          attestors:
            - entries:
                - keyless:
                    subject: "https://github.com/shipit-demo/shipit/.github/workflows/ci.yml@refs/heads/main"
                    issuer: "https://token.actions.githubusercontent.com"
                    rekor:
                      url: https://rekor.sigstore.dev
```

Result: an image built and pushed from a developer laptop, or from a fork's workflow, has no matching signature and is rejected at admission with a policy error. Images from `main`'s CI workflow pass. Kyverno also rewrites tags to digests by default, so what runs is exactly what was verified. (Kyverno's policy API and field names evolve; verify current version.)

## 4. Pitfalls

- **Signing tags instead of digests.** A moved tag points to an unsigned image. Fix: sign and verify digests.
- **Verifying "any valid signature".** Anyone can sign with their own identity via Sigstore. Fix: pin the expected certificate identity and issuer.
- **Generating SBOMs nobody stores or queries.** Fix: attach them as attestations or store them centrally (for example Dependency-Track) and use them when a CVE lands.
- **Enforcing on day one in every namespace.** System components may be unsigned. Fix: start in audit mode, then enforce per namespace.
- **Long-lived signing keys in CI secrets.** Fix: keyless signing with OIDC or keys in KMS.

## 5. Try It

1. Generate an SBOM for `shipit-api:dev` with `syft shipit-api:dev -o cyclonedx-json > sbom.json` and search it for `jackson-databind`. Which version is in the image?
2. Why does keyless signing still give a trustworthy result without a private key you manage?

<details><summary>Answer</summary>
1. The version that Spring Boot's dependency management chose for your Boot version; the SBOM lists it with its package URL (`pkg:maven/com.fasterxml.jackson.core/jackson-databind@...`).
2. The signature is bound to a short-lived certificate issued for a verified OIDC identity (the CI workflow), and the signing event is recorded in a public transparency log, so verifiers check identity and log entry instead of a long-lived key.
</details>

## 6. Recall

Q: What is an SBOM?
A: A machine-readable inventory of the components and versions inside an artifact, in formats such as SPDX or CycloneDX.

Q: What does cosign keyless signing use instead of a long-lived key?
A: The CI's OIDC identity to obtain a short-lived certificate from Fulcio, with the signature recorded in the Rekor transparency log.

Q: What is provenance in SLSA terms?
A: A signed attestation describing how, where and from which source an artifact was built.

Q: How do you make sure only CI-signed images run in a namespace?
A: Use an admission policy (Kyverno verifyImages or Sigstore policy-controller) that requires a signature from the expected identity and issuer.

@@ 2 | MODULE | Runtime security | Getting secrets out of Git and into Pods safely, and enforcing least-privilege Pods with policy | MUST
# Runtime security

A perfectly signed image can still leak if its database password sits in a Git repo, or do damage if it runs as root with every Linux capability. The first topic compares the ways to supply secrets to Kubernetes (External Secrets Operator with a cloud secret store, Sealed Secrets, SOPS, Vault) and shows ShipIt reading its database credentials from AWS Secrets Manager. The second hardens ShipIt's Pods with a security context, enforces the Pod Security Standards per namespace, and adds custom policy with Kyverno.

@@ 3 | TOPIC | Secrets management for Kubernetes | External Secrets Operator, Sealed Secrets, SOPS, Vault, rotation and the GitOps-friendly choice | MUST
# Secrets management for Kubernetes

## 1. In Simple Words

**Analogy: a bank vault and a courier with a locked box.** You don't keep cash in the office drawer. The money stays in the bank vault (secret store), and a trusted courier brings exactly what is needed, when needed, to the right desk (operator syncing into the namespace). Another option is a locked box only the office manager can open, which you can safely leave on any shelf (encrypted secrets in Git).

| Money handling | Secrets |
|---|---|
| Cash in an office drawer | Plain Secret manifests in Git (never) |
| Bank vault | AWS Secrets Manager, Parameter Store, HashiCorp Vault |
| Trusted courier | External Secrets Operator syncing into Kubernetes Secrets |
| Locked box only the manager opens | Sealed Secrets or SOPS-encrypted files in Git |
| Changing the vault code regularly | Rotation |

Secrets should live in a dedicated store with access control, audit and rotation, and reach Pods without ever appearing in plain text in Git.

## 2. How It Works

| Approach | How it works | Strengths | Weaknesses |
|---|---|---|---|
| External Secrets Operator (ESO) | `ExternalSecret` objects in Git reference keys in a store; ESO creates and refreshes Kubernetes Secrets | Store is the source of truth; rotation flows through; audit in the cloud | Depends on the store and operator being available |
| Secrets Store CSI Driver | Mounts secrets from the store as files at Pod start, optional sync to Secrets | No Secret object needed | Pod start depends on the store |
| Sealed Secrets | Encrypt with the controller's public key; only the in-cluster controller can decrypt | Simple, fully GitOps | Re-seal per cluster; rotation is manual |
| SOPS (with KMS, age) | Encrypts values in YAML files; Argo CD or Flux decrypts at sync (via plugins) | Works for any file, readable diffs of keys | Key management and tooling setup |
| Vault (direct) | App or agent sidecar fetches secrets; dynamic, short-lived database credentials | Dynamic secrets, leases, fine-grained policy | Running Vault is a serious operation |

**Authentication to the store** should use workload identity: ESO's ServiceAccount assumes an IAM role via IRSA or Pod Identity with `secretsmanager:GetSecretValue` on specific secrets only.

**Rotation.** RDS can rotate its master password in Secrets Manager automatically. ESO picks up the new value on its refresh interval and updates the Kubernetes Secret; env-var-based apps need a rollout (a reloader controller can do this), while mounted files update in place. Apps should handle reconnection with new credentials gracefully (Hikari reconnects on new connections).

**Kubernetes-side hygiene:** etcd encryption at rest (KMS on EKS), RBAC limiting `get`/`list` on Secrets, no secrets in env vars printed by debug endpoints, and no secrets in container images or Helm values.

## 3. Worked Example

ShipIt's database credentials live in AWS Secrets Manager as JSON under `shipit/prod/db`. A `ClusterSecretStore` (platform team) and an `ExternalSecret` (ShipIt team, committed to the GitOps repo):

```yaml
apiVersion: external-secrets.io/v1
kind: ClusterSecretStore
metadata:
  name: aws-secrets-manager
spec:
  provider:
    aws:
      service: SecretsManager
      region: eu-west-1
      auth:
        jwt:
          serviceAccountRef:
            name: external-secrets
            namespace: external-secrets
---
apiVersion: external-secrets.io/v1
kind: ExternalSecret
metadata:
  name: shipit-db
  namespace: shipit
spec:
  refreshInterval: 1h
  secretStoreRef:
    kind: ClusterSecretStore
    name: aws-secrets-manager
  target:
    name: shipit-db
    creationPolicy: Owner
  data:
    - secretKey: username
      remoteRef:
        key: shipit/prod/db
        property: username
    - secretKey: password
      remoteRef:
        key: shipit/prod/db
        property: password
```

What happens:
1. ESO authenticates to AWS with the IAM role attached to its own ServiceAccount (IRSA), reads `shipit/prod/db`, and creates the Kubernetes Secret `shipit-db` with keys `username` and `password`.
2. ShipIt's Deployment uses `secretKeyRef` to `shipit-db` exactly as in Phase 5; nothing in the app changes.
3. The Git repo contains only the reference, which is safe to review and share.
4. When RDS rotates the password, ESO updates the Secret within the hour (or sooner with a shorter interval or a forced refresh), and a reloader restarts ShipIt so new Pods pick it up.

The `external-secrets.io/v1` API is current in recent ESO releases; older clusters use `v1beta1` (verify current version).

## 4. Pitfalls

- **Base64 Secret manifests in Git.** Anyone with repo access has the password. Fix: ESO references, Sealed Secrets or SOPS.
- **One IAM role that can read every secret.** Fix: scope `GetSecretValue` to the paths each store or namespace needs.
- **Rotation that breaks running apps.** Fix: test rotation in staging; use dual-user rotation for zero-downtime database credential changes.
- **Secrets in Helm values or ConfigMaps.** Fix: always Secret objects, sourced from the store.
- **Assuming the Kubernetes Secret is safe because the store is.** Fix: RBAC on Secrets and etcd encryption still matter.

## 5. Try It

1. Using LocalStack or a sandbox account, create a secret and an ExternalSecret for it on kind, then change the secret value and force a refresh by annotating the ExternalSecret (`force-sync` annotation). Check the Kubernetes Secret.
2. When would you prefer Sealed Secrets over External Secrets?

<details><summary>Answer</summary>
1. After the refresh, `kubectl get secret ... -o jsonpath` shows the new base64 value; Pods using env vars still see the old value until restarted.
2. When there is no cloud secret store (for example on-premises or a home lab) and you want a simple, fully Git-based workflow, accepting manual rotation.
</details>

## 6. Recall

Q: What does the External Secrets Operator do?
A: It reads secrets from an external store such as AWS Secrets Manager or Vault and creates and refreshes matching Kubernetes Secrets.

Q: How do Sealed Secrets make it safe to commit secrets to Git?
A: They are encrypted with the cluster controller's public key, and only that controller can decrypt them.

Q: How should the secrets operator authenticate to AWS?
A: Through workload identity (IRSA or EKS Pod Identity) with a role limited to the specific secrets it needs.

Q: Why does secret rotation sometimes require restarting Pods?
A: Environment variables are read only at container start; mounted secret files update in place but env vars do not.

@@ 3 | TOPIC | Pod security: securityContext, Pod Security Standards and policy | Non-root, read-only filesystems, dropped capabilities, seccomp, PSS levels, and Kyverno policies | SHOULD
# Pod security: securityContext, Pod Security Standards and policy

## 1. In Simple Words

**Analogy: a hotel room key card with limited access.** A guest's card opens their own room and the gym, not the kitchen or the server room. Housekeeping enforces house rules for every room (no candles), and the front desk refuses guests who won't follow them.

| Hotel | Kubernetes |
|---|---|
| Key card limited to your room | `securityContext`: non-root, no extra capabilities |
| Furniture bolted down | `readOnlyRootFilesystem` |
| House rules for every room | Pod Security Standards: privileged, baseline, restricted |
| Front desk refusing rule-breakers | Pod Security Admission and policy engines (Kyverno, Gatekeeper) |
| Custom rules of this hotel | Your own policies: required labels, allowed registries |

A container that is compromised should find itself in a small, locked room. Security contexts build the room; admission policy makes sure every Pod gets one.

## 2. How It Works

**Key `securityContext` fields**

| Field | Level | Effect |
|---|---|---|
| `runAsNonRoot: true` | Pod/container | Refuse to start if the image would run as UID 0 |
| `runAsUser` / `runAsGroup` / `fsGroup` | Pod/container | Fixed numeric IDs; `fsGroup` sets group ownership of mounted volumes |
| `allowPrivilegeEscalation: false` | Container | Blocks setuid binaries from gaining privileges |
| `readOnlyRootFilesystem: true` | Container | Image filesystem cannot be modified; mount `emptyDir` for `/tmp` |
| `capabilities: drop: ["ALL"]` | Container | Remove Linux capabilities (add back only what is needed, like `NET_BIND_SERVICE`) |
| `seccompProfile: type: RuntimeDefault` | Pod/container | Restrict available system calls |
| `privileged: true` | Container | Full host access: never for applications |

Also avoid `hostNetwork`, `hostPID`, `hostPath` volumes, and set `automountServiceAccountToken: false` where the API is not needed.

**Pod Security Standards (PSS)**

| Level | Allows | For |
|---|---|---|
| privileged | Anything | System components (CNI, storage drivers) |
| baseline | Blocks known privilege escalations (privileged, host namespaces, hostPath) | Most third-party apps |
| restricted | Baseline plus non-root, drop ALL capabilities, seccomp, no privilege escalation | Your own services like ShipIt |

**Pod Security Admission** is built into Kubernetes and configured with namespace labels, in three modes: `enforce` (reject), `audit` (record in audit log), `warn` (warn the user). Roll out with `warn` and `audit` first, then `enforce`.

**Policy engines** go beyond PSS: Kyverno (policies written as Kubernetes YAML; can validate, mutate, generate, verify images) and OPA Gatekeeper (Rego). Typical rules: images only from your registries, no `latest` tag, required resource requests, required labels, probes present. Kubernetes also has built-in ValidatingAdmissionPolicy with CEL expressions (GA in 1.30; verify current version).

**Runtime detection** (Falco, Tetragon) watches system calls and alerts on suspicious behaviour, such as a shell spawned in a production container.

## 3. Worked Example

ShipIt's hardened Pod spec (fragment) and the namespace label:

```yaml
spec:
  automountServiceAccountToken: false
  securityContext:
    runAsNonRoot: true
    runAsUser: 10001
    runAsGroup: 10001
    fsGroup: 10001
    seccompProfile:
      type: RuntimeDefault
  containers:
    - name: api
      image: ghcr.io/shipit-demo/shipit-api@sha256:4f1c0d2e9b7a6c5d8e3f2a1b0c9d8e7f6a5b4c3d2e1f0a9b8c7d6e5f4a3b2c1d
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

```yaml
apiVersion: v1
kind: Namespace
metadata:
  name: shipit
  labels:
    pod-security.kubernetes.io/enforce: restricted
    pod-security.kubernetes.io/enforce-version: latest
    pod-security.kubernetes.io/warn: restricted
    pod-security.kubernetes.io/audit: restricted
```

A Kyverno policy that only allows images from ShipIt's registries:

```yaml
apiVersion: kyverno.io/v1
kind: ClusterPolicy
metadata:
  name: allowed-registries
spec:
  validationFailureAction: Enforce
  rules:
    - name: shipit-registries-only
      match:
        any:
          - resources:
              kinds: ["Pod"]
              namespaces: ["shipit", "shipit-staging"]
      validate:
        message: "Images must come from ghcr.io/shipit-demo or the ShipIt ECR registry."
        pattern:
          spec:
            containers:
              - image: "ghcr.io/shipit-demo/* | 111122223333.dkr.ecr.eu-west-1.amazonaws.com/*"
```

Why ShipIt still works: Spring Boot's embedded Tomcat writes temporary files to `/tmp`, which is a writable `emptyDir`; the JVM writes nothing else to the image filesystem; port 8080 needs no capability (only ports below 1024 need `NET_BIND_SERVICE`); UID 10001 matches the `USER` from the Dockerfile in Phase 2. Applying the old, unhardened Deployment now fails with a message like `violates PodSecurity "restricted:latest": allowPrivilegeEscalation != false, unrestricted capabilities, runAsNonRoot != true, seccompProfile`. The digest in the image line is a placeholder. A complete registry policy would also cover `initContainers` and ephemeral containers.

## 4. Pitfalls

- **Enforcing `restricted` without testing.** Apps that write to the filesystem or run as root break. Fix: `warn` and `audit` first, fix workloads, then `enforce`.
- **Read-only root without writable mounts.** Apps crash writing temp files or caches. Fix: `emptyDir` for `/tmp` and any cache directory.
- **Adding capabilities "just in case".** Fix: drop ALL and add back only with a proven need.
- **Policies that cover `containers` only.** Init and ephemeral containers bypass them. Fix: include all container types.
- **Exempting whole namespaces permanently.** Fix: narrow exceptions (Kyverno PolicyExceptions) with owners and review dates.

## 5. Try It

1. Label a kind namespace with `pod-security.kubernetes.io/enforce: restricted` and apply `kubectl run test --image=nginx:1.27-alpine -n <ns>`. What happens, and why?
2. Which `securityContext` setting stops a process from gaining more privileges through a setuid binary?

<details><summary>Answer</summary>
1. It is rejected: the Pod does not set `runAsNonRoot`, does not drop capabilities, does not set `allowPrivilegeEscalation: false` or a seccomp profile. The standard nginx image also runs as root; an unprivileged nginx variant listening on 8080 is needed.
2. `allowPrivilegeEscalation: false`.
</details>

## 6. Recall

Q: What are the three Pod Security Standards levels?
A: Privileged (no restrictions), baseline (blocks known privilege escalations) and restricted (hardened: non-root, dropped capabilities, seccomp, no privilege escalation).

Q: How is Pod Security Admission configured?
A: With namespace labels such as `pod-security.kubernetes.io/enforce: restricted`, plus `warn` and `audit` modes.

Q: Why mount an `emptyDir` when using `readOnlyRootFilesystem`?
A: The app still needs somewhere to write temporary files such as `/tmp`, and an `emptyDir` provides a writable, Pod-scoped directory.

Q: What can a policy engine like Kyverno enforce beyond Pod Security Standards?
A: Custom rules such as allowed registries, no `latest` tags, required labels and resources, image signature verification, and mutations or generated defaults.
