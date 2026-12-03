@@ 1 | MODULE | Phase 2 — Docker Fundamentals | Containers versus VMs, images and layers, registries, Dockerfiles, multi-stage builds and the JVM in containers |
# Phase 2: Docker Fundamentals

A container image is the unit of delivery for everything that follows: Kubernetes runs images, pipelines build and scan images, GitOps deploys image tags. This phase explains what a container really is (a Linux process with fences around it, not a small VM), how images are stacked from cached layers, how registries store and address them, and how to write a Dockerfile that produces a small, fast-building, secure image.

By the end, ShipIt has a production-quality multi-stage Dockerfile that builds the JAR inside a JDK image, extracts Spring Boot's layers, and runs on a slim JRE image as a non-root user, with JVM memory settings that respect container limits.

```mermaid
flowchart LR
    A["Namespaces and cgroups"] --> B["Images and layers"]
    B --> C["Registries, tags, digests"]
    C --> D["Dockerfile instructions"]
    D --> E["Multi-stage Spring Boot build"]
    E --> F["Best practices and Node.js"]
    F --> G["JVM in containers"]
```

**Prerequisites:** Docker Desktop or Docker Engine (verify current version), Phase 1 topics on processes and signals.

@@ 2 | MODULE | Containers and images | What a container is, how images are built from layers, and how registries address them | MUST
# Containers and images

Three ideas carry most of Docker: isolation (namespaces and cgroups make one process look like it has its own machine), layering (an image is a stack of read-only filesystem diffs, shared and cached), and addressing (a registry stores images by name, mutable tag and immutable digest). Understand these and Docker's behaviour stops being magic: you will know why a one-line change rebuilds everything after it, why two images share disk space, and why production should deploy digests rather than tags.

@@ 3 | TOPIC | Containers versus virtual machines | Namespaces, cgroups, the shared kernel, and what that means for isolation | MUST
# Containers versus virtual machines

## 1. In Simple Words

**Analogy: houses versus flats in one building.** A virtual machine is a detached house: its own foundations, plumbing and wiring (a full guest operating system with its own kernel). A container is a flat in an apartment block: it has its own front door, rooms and meter, but shares the building's foundations and main pipes (the host kernel).

| Building | Computing |
|---|---|
| Detached house with its own foundations | VM with its own kernel, on a hypervisor |
| Flat in a shared building | Container sharing the host kernel |
| Walls and front door of a flat | Namespaces: what a process can see |
| Electricity and water meter per flat | cgroups: how much CPU and memory it may use |
| Building foundations | Linux kernel |

A container is an ordinary Linux process that the kernel fences off. That is why containers start in milliseconds and are small, and also why isolation is weaker than a VM's.

## 2. How It Works

**Namespaces** limit what a process can see:

| Namespace | Isolates | Effect inside the container |
|---|---|---|
| PID | Process IDs | Your app sees itself as PID 1 |
| NET | Network interfaces, ports, routes | Own IP address and port space |
| MNT | Mount points | Own root filesystem (from the image) |
| UTS | Hostname | Own hostname |
| IPC | Shared memory, semaphores | No access to host IPC |
| USER | User and group IDs | Root inside can map to an unprivileged user outside (rootless mode) |

**cgroups (control groups)** limit what a process can use: CPU shares and quotas, memory (exceed it and the OOM killer sends SIGKILL), process count and I/O. Modern distributions use cgroup v2.

**Union filesystem.** The image's read-only layers are stacked with a thin writable layer on top (overlayfs). Writes go to the top layer and disappear when the container is removed.

**The runtime stack.** `docker run` goes Docker CLI → Docker daemon (`dockerd`) → `containerd` (manages container lifecycle and images) → `runc` (creates namespaces and cgroups, starts the process). Kubernetes talks to containerd or CRI-O directly through the Container Runtime Interface; it does not need Docker. Images are standardized by the OCI (Open Container Initiative), so an image built with Docker runs anywhere.

**On macOS and Windows** containers need a Linux kernel, so Docker Desktop runs a small Linux VM (WSL2 on Windows) and containers live inside it.

| | VM | Container |
|---|---|---|
| Kernel | Own guest kernel | Shared host kernel |
| Start time | Seconds to minutes | Milliseconds to seconds |
| Size | GBs | MBs to hundreds of MBs |
| Isolation | Strong (hardware virtualization) | Process level; a kernel bug can break out |
| Typical use | Different OSes, strong multi-tenant isolation | Packaging and running applications |

## 3. Worked Example

See that a container is just a process:

```bash
docker run -d --name demo --memory 256m --cpus 0.5 nginx:1.27-alpine
docker exec demo ps          # inside: nginx master is PID 1
docker exec demo hostname    # inside: the container ID, not the host name
docker inspect --format '{{.State.Pid}}' demo   # the same process's PID on the host (or in the Docker VM)
docker stats --no-stream demo                   # memory limit column shows 256MiB
docker rm -f demo
```

Inside the container, `ps` lists only nginx processes, with the master as PID 1. On the host (inside the Docker Desktop VM on Mac/Windows), `docker inspect` returns a normal, large PID for that same process. Same process, two views: that is the PID namespace. `docker stats` shows the 256 MiB limit enforced by cgroups. (The image tag is an example; verify current version.)

## 4. Pitfalls

- **Treating containers as lightweight VMs** (SSH daemon inside, many services in one container). Fix: one main process per container; use `docker exec` for access.
- **Assuming strong isolation.** Containers share a kernel. Fix: do not run untrusted code without extra sandboxing (gVisor, Kata, Firecracker), and avoid `--privileged`.
- **Running as root inside.** Root in a container is root on the kernel unless user namespaces are used. Fix: a non-root `USER` in the Dockerfile (later topic).
- **Expecting data to survive `docker rm`.** The writable layer is deleted. Fix: volumes (Phase 3).
- **Thinking Kubernetes requires Docker.** Fix: Kubernetes uses containerd or CRI-O via CRI; Docker-built images still work because they are OCI images.

## 5. Try It

1. Run `docker run --rm -it --memory 64m alpine sh -c 'cat /sys/fs/cgroup/memory.max'` (cgroup v2). What does it print?
2. Why does a Linux container image not run natively on a Windows kernel?

<details><summary>Answer</summary>
1. `67108864`, which is 64 × 1024 × 1024 bytes, the cgroup memory limit Docker set.
2. A container uses the host kernel's system calls; a Linux binary needs a Linux kernel, which Docker Desktop provides through a WSL2 or VM-based Linux kernel.
</details>

## 6. Recall

Q: What is the core difference between a VM and a container?
A: A VM runs its own guest kernel on a hypervisor; a container is an isolated process that shares the host kernel.

Q: What do namespaces and cgroups each do?
A: Namespaces limit what a process can see (PIDs, network, mounts); cgroups limit what it can use (CPU, memory, processes).

Q: What are containerd and runc?
A: containerd manages images and container lifecycle; runc is the low-level runtime that creates namespaces and cgroups and starts the process.

Q: What happens when a container exceeds its cgroup memory limit?
A: The kernel's OOM killer sends SIGKILL, and the container exits with code 137.

@@ 3 | TOPIC | Images, layers and the build cache | How layers stack, how the cache decides what to rebuild, and ordering instructions for speed | MUST
# Images, layers and the build cache

## 1. In Simple Words

**Analogy: a stack of transparent sheets on an overhead projector.** The bottom sheet has the base drawing (the OS), the next adds furniture (the JDK), the next adds labels (your app). You see the combined picture. If you change the bottom sheet, every sheet above must be redrawn to fit; if you change only the top sheet, the others are reused.

| Projector | Docker |
|---|---|
| Transparent sheet | Image layer (a filesystem diff) |
| Combined picture | The container's root filesystem |
| Redrawing every sheet above a changed one | Cache invalidation of all later steps |
| Sharing a base sheet between presentations | Layers shared between images on disk and in registries |

Order your Dockerfile from things that rarely change (base image, dependencies) to things that change often (your source code), and most builds reuse cached layers.

## 2. How It Works

**Layers.** Each filesystem-changing instruction (`RUN`, `COPY`, `ADD`) creates a layer. Metadata instructions (`ENV`, `EXPOSE`, `CMD`, `LABEL`, `USER`, `WORKDIR`) only change the image config. An image is a manifest pointing to an ordered list of layers plus a config. Layers are content-addressed by SHA-256, so identical layers are stored once and shared.

**Deleting does not shrink.** If a `RUN` downloads 200 MB and a later `RUN` deletes it, the 200 MB still lives in the earlier layer. Clean up in the same `RUN`, or use a multi-stage build.

**How the build cache decides**

| Instruction | Cache key |
|---|---|
| `FROM` | The base image digest |
| `RUN` | The command string (plus the parent layer); the command is not re-run if the text is unchanged |
| `COPY` / `ADD` | A checksum of the copied files' content and metadata |
| Any step | If any earlier step missed the cache, every later step rebuilds |

So `RUN apt-get update` with unchanged text stays cached forever, even as packages change upstream. Rebuild periodically with `--pull --no-cache` to pick up security patches.

**`.dockerignore`** keeps files out of the build context: `target/`, `node_modules/`, `.git/`, `.env`. Smaller context means faster builds, fewer accidental cache misses, and no secrets copied into the image.

**BuildKit** is the default builder in current Docker. It builds independent stages in parallel and supports cache mounts and build secrets (Phase 3).

## 3. Worked Example

Two orderings for a Maven project. Suppose you change one Java file.

```dockerfile
# Slow: any source change invalidates the dependency download
FROM eclipse-temurin:21-jdk
WORKDIR /workspace
COPY . .
RUN ./mvnw -B package -DskipTests
```

```dockerfile
# Fast: dependencies are cached until pom.xml changes
FROM eclipse-temurin:21-jdk
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -B dependency:go-offline
COPY src/ src/
RUN ./mvnw -B package -DskipTests
```

With the second file and only `src/` changed:

| Step | Result |
|---|---|
| `FROM` | cached |
| `COPY .mvn/`, `COPY mvnw pom.xml` | cached (same content) |
| `RUN dependency:go-offline` | cached (parent unchanged) |
| `COPY src/` | rebuilt (content changed) |
| `RUN package` | rebuilt |

If dependency download takes 90 seconds and compile 20 seconds, the change takes about 20 seconds instead of 110. Inspect layers with:

```bash
docker history shipit-api:dev     # each layer, the instruction that made it, and its size
docker image inspect --format '{{len .RootFS.Layers}}' shipit-api:dev
```

(`dependency:go-offline` does not fetch every plugin a build might need; a cache mount, shown in Phase 3, is the more robust option.)

## 4. Pitfalls

- **`COPY . .` early in the file.** Every edit busts the cache. Fix: copy dependency manifests first, then source.
- **Cleaning up in a separate `RUN`.** The files stay in the earlier layer. Fix: `RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*` in one instruction.
- **No `.dockerignore`.** Fix: exclude build output, VCS data and secrets.
- **Trusting a cached `apt-get update` forever.** Fix: scheduled rebuilds with `--pull`, plus image scanning.
- **Chasing a tiny layer count.** Fewer layers is not a goal by itself. Fix: optimize for cache hits and final size.

## 5. Try It

1. Write a `.dockerignore` for ShipIt.
2. An image has `RUN curl -o /tmp/big.tar.gz ...` then `RUN tar xzf /tmp/big.tar.gz && rm /tmp/big.tar.gz`. Is the tarball in the final image?

<details><summary>Answer</summary>
1. For example: `target/`, `.git/`, `.idea/`, `*.iml`, `.env`, `compose*.yaml`, `deploy/`, `infra/`.
2. Yes. It is stored in the first `RUN` layer; deleting it later only hides it. Download, extract and delete in one `RUN`, or use a multi-stage build.
</details>

## 6. Recall

Q: Which Dockerfile instructions create filesystem layers?
A: `RUN`, `COPY` and `ADD`; others such as `ENV`, `CMD` and `EXPOSE` only change image metadata.

Q: What happens to the cache when one step misses?
A: Every later step is rebuilt, which is why rarely changing steps go first.

Q: How does Docker decide whether a `COPY` step is cached?
A: It compares a checksum of the copied files' content and metadata with the previous build.

Q: Why doesn't deleting a file in a later `RUN` shrink the image?
A: The file remains in the earlier read-only layer; the later layer only marks it as deleted.

@@ 3 | TOPIC | Registries, tags and digests | Image naming, mutable tags versus immutable digests, pushing, pulling and tagging strategy | MUST
# Registries, tags and digests

## 1. In Simple Words

**Analogy: a library with shelf labels and ISBNs.** A library shelf label like "Latest bestseller" can be moved to a different book tomorrow. The ISBN printed inside a book always identifies exactly that edition.

| Library | Registry |
|---|---|
| The library | Registry (Docker Hub, GHCR, Amazon ECR) |
| A book series | Repository (`ghcr.io/shipit-demo/shipit-api`) |
| Movable shelf label | Tag (`1.4.0`, `latest`) |
| ISBN | Digest (`sha256:...`), derived from content |
| Library card | Registry credentials |

Tags are convenient names that can move. Digests are fingerprints that never change. Humans read tags; production deployments should be able to pin digests.

## 2. How It Works

**Full image reference**

```text
ghcr.io/shipit-demo/shipit-api:1.4.0@sha256:<64 hex chars>
|______| |__________________| |___| |______________________|
registry   repository path     tag        digest
```

If you omit the registry, Docker assumes `docker.io` (Docker Hub); if you omit the tag, it assumes `latest`. `nginx` is really `docker.io/library/nginx:latest`.

**Common registries**

| Registry | Notes |
|---|---|
| Docker Hub | Public default; pull rate limits for anonymous and free users (verify current limits) |
| GitHub Container Registry (ghcr.io) | Integrates with GitHub Actions `GITHUB_TOKEN` |
| Amazon ECR | IAM-based auth, image scanning, lifecycle policies, can enforce tag immutability |
| Harbor, Artifactory, Nexus | Self-hosted, with proxy caches and scanning |

**Digests.** A digest is the SHA-256 of the image manifest. Same content gives the same digest. A **multi-architecture** image has an *index* (manifest list) whose digest points to per-platform manifests (`linux/amd64`, `linux/arm64`); the client picks the one matching its CPU.

**Tagging strategy for ShipIt**

| Tag | Mutable? | Purpose |
|---|---|---|
| `sha-3f9c2ab` | No (by convention) | Exact build of a commit; what pipelines deploy |
| `1.4.0` | No (by convention) | Release version |
| `1.4`, `1` | Yes | Convenience for consumers who want the latest patch |
| `latest` | Yes | Local experiments only, never in production manifests |

Enable **tag immutability** where the registry supports it (ECR does) so `1.4.0` can never be overwritten.

## 3. Worked Example

Build, tag and push ShipIt to GHCR, then resolve the digest:

```bash
echo "$GHCR_TOKEN" | docker login ghcr.io -u shipit-bot --password-stdin

docker build -t ghcr.io/shipit-demo/shipit-api:sha-3f9c2ab .
docker tag ghcr.io/shipit-demo/shipit-api:sha-3f9c2ab ghcr.io/shipit-demo/shipit-api:1.4.0
docker push ghcr.io/shipit-demo/shipit-api:sha-3f9c2ab
docker push ghcr.io/shipit-demo/shipit-api:1.4.0   # layers already uploaded, so only the tag is added

# The repo digest is known after a push or pull
docker inspect --format '{{index .RepoDigests 0}}' ghcr.io/shipit-demo/shipit-api:1.4.0
docker buildx imagetools inspect ghcr.io/shipit-demo/shipit-api:1.4.0
```

`docker tag` copies nothing; it adds a second name to the same image ID. The second push uploads no layers because the registry already has them (it reports "Layer already exists"). In a Kubernetes manifest you can then write `image: ghcr.io/shipit-demo/shipit-api:1.4.0@sha256:...`; when both are present, the digest wins and the tag is only a readable hint.

## 4. Pitfalls

- **Deploying `latest`.** Two nodes can pull different images, and rollbacks are impossible to reason about. Fix: SHA or SemVer tags, ideally pinned by digest.
- **Assuming tags are immutable.** Anyone with push rights can move them. Fix: registry tag immutability and digest pinning.
- **Docker Hub rate limits breaking CI.** Fix: authenticate pulls, or use a pull-through cache or mirror in your own registry.
- **Long-lived personal tokens in CI.** Fix: the CI system's short-lived identity (GitHub `GITHUB_TOKEN`, OIDC to AWS for ECR; Phase 7).
- **Registries growing without bound.** Fix: lifecycle policies, for example keep the last 30 `sha-*` tags and all release tags.

## 5. Try It

1. Write the fully expanded reference of `postgres:16`.
2. Why might `docker pull postgres:16` on an ARM Mac and on an x86 CI runner return different image IDs, yet both be "postgres:16"?

<details><summary>Answer</summary>
1. `docker.io/library/postgres:16`.
2. The tag points to a multi-architecture index; each machine pulls the manifest for its own platform (`linux/arm64` versus `linux/amd64`), which has different layers and therefore a different ID.
</details>

## 6. Recall

Q: What is the difference between an image tag and a digest?
A: A tag is a mutable human-readable label; a digest is an immutable SHA-256 of the manifest that always identifies the same content.

Q: What does Docker assume when you omit the registry and tag?
A: The registry defaults to `docker.io` (with `library/` for official images) and the tag defaults to `latest`.

Q: What is a multi-architecture image?
A: An image index that points to separate manifests per platform, so each client pulls the variant for its CPU and OS.

Q: Why should production avoid the `latest` tag?
A: It is mutable and ambiguous, so you cannot tell or reproduce what is running and rollbacks become unreliable.

@@ 2 | MODULE | Writing Dockerfiles | Instructions, multi-stage builds, best practices for Java and Node.js, and the JVM inside a container | MUST
# Writing Dockerfiles

A Dockerfile is a recipe that should be boring: reproducible, cache-friendly, small in output and secure by default. This section walks from the instruction set (with the classic `CMD` versus `ENTRYPOINT` question) to a multi-stage build tailored for Spring Boot, a checklist of best practices with the Node.js equivalent for `shipit-notifier`, and finally the runtime side: how the JVM sizes its heap and threads inside cgroup limits. The ShipIt Dockerfile written here is the one the CI pipeline builds in Phase 7.

@@ 3 | TOPIC | Dockerfile instructions and CMD versus ENTRYPOINT | FROM, RUN, COPY, ENV, ARG, WORKDIR, USER, EXPOSE, exec versus shell form | MUST
# Dockerfile instructions and CMD versus ENTRYPOINT

## 1. In Simple Words

**Analogy: a coffee machine with a default drink.** The machine always brews (ENTRYPOINT: the fixed program), and by default it makes a medium latte (CMD: the default arguments). A customer can press a button for a different size, which replaces only the default, not the machine.

| Coffee machine | Dockerfile |
|---|---|
| The brewing mechanism | `ENTRYPOINT`: the executable that always runs |
| Default drink settings | `CMD`: default arguments (or the default command if there is no ENTRYPOINT) |
| Customer's button | Arguments after the image name in `docker run` |
| Replacing the machine | `docker run --entrypoint ...` |

A Dockerfile is a list of instructions, each producing a layer or a metadata change. A few instructions do most of the work.

## 2. How It Works

| Instruction | Purpose | Notes |
|---|---|---|
| `FROM image AS name` | Base image, starts a stage | Pin a version tag, optionally a digest |
| `WORKDIR /app` | Set working directory, create it if missing | Prefer over `RUN cd ...` |
| `COPY src dest` | Copy from build context or another stage (`--from=build`) | Prefer over `ADD` |
| `ADD` | Like COPY, plus URL download and auto-extracting local tar files | Use only when you need those features |
| `RUN cmd` | Execute at build time, creates a layer | Combine related commands |
| `ENV KEY=value` | Environment variable at build and run time | Do not put secrets here; they stay in the image |
| `ARG NAME=default` | Build-time variable (`--build-arg`) | Not present at runtime; still visible in history, so not for secrets |
| `USER 10001` | User for later instructions and the running container | Run as non-root |
| `EXPOSE 8080` | Documents the port | Does not publish it; `-p` does |
| `HEALTHCHECK` | Command Docker runs to check health | Ignored by Kubernetes, which uses probes |
| `LABEL` | Metadata such as `org.opencontainers.image.source` | Useful for traceability |
| `ENTRYPOINT` / `CMD` | What runs when the container starts | See below |

**Exec form versus shell form**
- Exec form: `ENTRYPOINT ["java", "-jar", "app.jar"]`. Runs the binary directly as PID 1, receives signals.
- Shell form: `ENTRYPOINT java -jar app.jar`. Runs `/bin/sh -c "java -jar app.jar"`; the shell is PID 1 and does not forward SIGTERM. Also, shell-form ENTRYPOINT ignores CMD and `docker run` arguments.

**How ENTRYPOINT and CMD combine (both in exec form)**

| ENTRYPOINT | CMD | `docker run img` runs | `docker run img --debug` runs |
|---|---|---|---|
| none | `["java","-jar","app.jar"]` | `java -jar app.jar` | `--debug` (replaces CMD, fails) |
| `["java","-jar","app.jar"]` | none | `java -jar app.jar` | `java -jar app.jar --debug` |
| `["java","-jar","app.jar"]` | `["--spring.profiles.active=prod"]` | `java -jar app.jar --spring.profiles.active=prod` | `java -jar app.jar --debug` |

In Kubernetes, `command:` overrides ENTRYPOINT and `args:` overrides CMD.

## 3. Worked Example

A first, single-stage Dockerfile for ShipIt using a JAR built outside Docker:

```dockerfile
FROM eclipse-temurin:21-jre
LABEL org.opencontainers.image.source="https://github.com/shipit-demo/shipit"
WORKDIR /app
RUN useradd --system --uid 10001 --no-create-home shipit
COPY target/shipit-api.jar app.jar
USER 10001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
CMD ["--spring.profiles.active=default"]
```

Build and run:

```bash
./mvnw -B package -DskipTests          # needs <finalName>shipit-api</finalName> in pom.xml
docker build -t shipit-api:dev .
docker run --rm -p 8080:8080 shipit-api:dev --spring.profiles.active=local
```

The last command replaces only CMD, so the container runs `java -jar /app/app.jar --spring.profiles.active=local`. `-p 8080:8080` publishes the port; `EXPOSE` alone would not. The `eclipse-temurin` images are Ubuntu-based, so `useradd` is available (verify current version). The JVM prints `Picked up JAVA_TOOL_OPTIONS: ...` at start-up, which confirms the setting reached it. The next topic removes the need to build the JAR outside Docker.

## 4. Pitfalls

- **Shell-form ENTRYPOINT.** Signals are lost and graceful shutdown breaks. Fix: exec form, or `exec` at the end of a wrapper script.
- **Secrets in `ENV` or `ARG`.** They are visible in `docker history` and image config. Fix: inject at runtime, or BuildKit secret mounts for build-time secrets.
- **Using `ADD` for local files.** Unexpected tar extraction or remote downloads. Fix: `COPY`.
- **Unpinned base images** (`FROM eclipse-temurin`). Builds change underneath you. Fix: pin a major version tag such as `21-jre`, or a digest for full reproducibility.
- **Expecting `EXPOSE` to open a port.** Fix: `-p host:container` in Docker, a Service in Kubernetes.

## 5. Try It

1. An image has `ENTRYPOINT ["node"]` and `CMD ["server.js"]`. What runs for `docker run img worker.js`?
2. Why does `docker stop` take 10 seconds for a container with `ENTRYPOINT java -jar app.jar`?

<details><summary>Answer</summary>
1. `node worker.js`: the argument replaces CMD and is appended to ENTRYPOINT.
2. In shell form `/bin/sh` is PID 1 and does not forward SIGTERM to Java, so Docker waits the default 10-second timeout and then sends SIGKILL.
</details>

## 6. Recall

Q: What is the difference between ENTRYPOINT and CMD?
A: ENTRYPOINT is the fixed executable; CMD supplies default arguments (or the default command when there is no ENTRYPOINT) and is replaced by `docker run` arguments.

Q: Why prefer exec form for ENTRYPOINT?
A: The process runs directly as PID 1 and receives signals, instead of being wrapped in `/bin/sh -c`, which swallows them.

Q: Does `EXPOSE` publish a port?
A: No, it only documents the port; publishing needs `-p` in Docker or a Service in Kubernetes.

Q: Which Kubernetes fields override ENTRYPOINT and CMD?
A: `command` overrides ENTRYPOINT and `args` overrides CMD.

@@ 3 | TOPIC | Multi-stage builds for Spring Boot | Build in a JDK stage, extract layers, run on a slim JRE as non-root | MUST
# Multi-stage builds for Spring Boot

## 1. In Simple Words

**Analogy: a furniture workshop and a showroom.** You build a table in the workshop, surrounded by saws, glue and sawdust. You then carry only the finished table to the showroom. Customers never see the tools.

| Furniture | Docker |
|---|---|
| Workshop with tools | Build stage: JDK, Maven, source code, caches |
| Finished table | The application JAR or its extracted layers |
| Showroom | Runtime stage: slim JRE image |
| Carrying the table over | `COPY --from=build ...` |

A multi-stage build uses several `FROM` lines in one Dockerfile. Only the last stage becomes the image you ship, so build tools never reach production. The result is smaller, has fewer vulnerabilities, and builds the same on every machine.

## 2. How It Works

**Stages.** Each `FROM ... AS name` starts a fresh filesystem. Later stages can copy files from earlier ones with `COPY --from=name`. BuildKit skips stages the target does not need and builds independent stages in parallel.

**Spring Boot layers.** A Spring Boot fat JAR contains your classes and every dependency. Dependencies change rarely; your code changes on every commit. Spring Boot can split the JAR into layers:

| Layer | Contents | Changes |
|---|---|---|
| `dependencies` | Released third-party JARs | Rarely |
| `spring-boot-loader` | Boot's launcher classes | Rarely |
| `snapshot-dependencies` | SNAPSHOT JARs | Sometimes |
| `application` | Your classes and resources | Every commit |

Copied as four separate `COPY` steps, a code change re-uploads only the small `application` layer (often a few hundred KB) instead of an 80 MB fat JAR. Pushes, pulls and node start-up all get faster.

The extraction command changed across Boot versions: Boot 3.3+ uses `-Djarmode=tools ... extract --layers --launcher`; older versions used `-Djarmode=layertools ... extract`. The launcher class moved to `org.springframework.boot.loader.launch.JarLauncher` in Boot 3.2 (verify current version).

**Alternatives:** Cloud Native Buildpacks (`./mvnw spring-boot:build-image`) and Jib build layered images without a Dockerfile. They are good choices; this plan uses a Dockerfile so every step is visible.

## 3. Worked Example

ShipIt's production Dockerfile:

```dockerfile
# syntax=docker/dockerfile:1

# ---- Stage 1: build ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q dependency:go-offline
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests
RUN java -Djarmode=tools -jar target/shipit-api.jar extract --layers --launcher --destination target/extracted

# ---- Stage 2: runtime ----
FROM eclipse-temurin:21-jre AS runtime
RUN useradd --system --uid 10001 --no-create-home shipit
WORKDIR /app
COPY --from=build /workspace/target/extracted/dependencies/ ./
COPY --from=build /workspace/target/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/target/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/target/extracted/application/ ./
USER 10001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
```

Walkthrough:
- `RUN --mount=type=cache` keeps `~/.m2` between builds without baking it into a layer.
- Tests are skipped here because CI runs them in a separate job before the image build (Phase 7). Some teams run them in the build stage instead; both are valid.
- The runtime stage has no JDK, no Maven, no source, so the image is much smaller than the build stage (the exact size depends on the base image and dependencies).
- The four `COPY --from` lines go from least to most frequently changed.
- `-XX:+ExitOnOutOfMemoryError` makes the JVM exit on OOM so Kubernetes restarts it, instead of limping on.

Build and compare:

```bash
docker build -t shipit-api:dev .
docker build --target build -t shipit-api:build-stage .
docker images | grep shipit-api   # the build-stage image is several times larger
```

## 4. Pitfalls

- **Copying the whole build stage** (`COPY --from=build /workspace /app`). Sources and tools leak in. Fix: copy only the artifacts you need.
- **Wrong extraction command for your Boot version.** The build fails with "Unsupported jarmode". Fix: match the command to your Boot version (see above).
- **Fat JAR as one layer.** Every deploy pushes the full JAR. Fix: layered extraction, Jib or buildpacks.
- **Different JDK major versions** between build (`25-jdk`) and runtime (`21-jre`). Classes compiled for 25 fail on 21 with `UnsupportedClassVersionError`. Fix: use the same major version, or set `maven.compiler.release`.
- **Forgetting `finalName`.** The JAR is called `shipit-api-0.0.1-SNAPSHOT.jar` and the `COPY` fails. Fix: set `<finalName>` or use a wildcard carefully.

## 5. Try It

1. Change one controller method and rebuild. Run `docker history shipit-api:dev`. Which layer sizes changed?
2. How would you produce the image with no Dockerfile at all using Spring Boot's Maven plugin?

<details><summary>Answer</summary>
1. Only the layer from `COPY --from=build .../application/` is new; the dependency layers keep the same IDs and are reused.
2. `./mvnw spring-boot:build-image -Dspring-boot.build-image.imageName=shipit-api:dev`, which uses Cloud Native Buildpacks.
</details>

## 6. Recall

Q: What is a multi-stage build?
A: A Dockerfile with several `FROM` stages where later stages copy only needed artifacts from earlier ones, so build tools are left out of the final image.

Q: Why split a Spring Boot JAR into layers?
A: Dependencies rarely change, so only the small application layer is rebuilt and pushed on each commit.

Q: What are the four Spring Boot layers?
A: `dependencies`, `spring-boot-loader`, `snapshot-dependencies` and `application`.

Q: What does `RUN --mount=type=cache,target=/root/.m2` do?
A: It gives the build step a persistent cache directory for Maven downloads that is reused across builds but not stored in the image.

@@ 3 | TOPIC | Dockerfile best practices and the Node.js variant | Small bases, non-root users, pinning, dockerignore, linting, and a production Node.js image | MUST
# Dockerfile best practices and the Node.js variant

## 1. In Simple Words

**Analogy: packing for a flight with hand luggage only.** You take only what you need (small image), lock your bag (non-root, read-only), label it clearly (labels, pinned versions), and pack the same way every trip (reproducible builds). Overpacking costs you at every security check (scans) and every gate (pull time).

| Packing | Dockerfile practice |
|---|---|
| Only what you need | Minimal base image, production dependencies only |
| Locked bag | Non-root user, no extra privileges |
| Packing list you reuse | Pinned versions, lockfiles |
| Leaving valuables at home | No secrets in the image |
| Labelled bag | OCI labels with source and version |

Good Dockerfiles look alike whatever the language. The same rules apply to ShipIt (Java) and `shipit-notifier` (Node.js).

## 2. How It Works

**Checklist**

| Practice | Why | How |
|---|---|---|
| Pin base image versions | Reproducible builds | `node:22-slim`, `eclipse-temurin:21-jre`; digest for full pinning |
| Pick a small base | Fewer CVEs, faster pulls | `-slim`, `-alpine`, distroless or Chainguard-style images |
| Multi-stage builds | No compilers in production | Build stage plus runtime stage |
| Order for caching | Fast rebuilds | Manifests and lockfiles before source |
| `.dockerignore` | Small context, no secrets | Exclude `.git`, `node_modules`, `target`, `.env` |
| Non-root `USER` | Limit damage if compromised | Numeric UID, so Kubernetes `runAsNonRoot` can verify it |
| One process per container | Clear lifecycle, logs, scaling | Sidecars or separate containers for extra processes |
| Exec-form ENTRYPOINT | Signals reach the app | `["node","src/index.js"]` |
| Log to stdout and stderr | Platform collects logs | No log files in the container |
| No secrets in layers | History is readable | Runtime env, mounted secrets, BuildKit `--mount=type=secret` |
| Lint the Dockerfile | Catch mistakes early | `hadolint`, `docker build --check` |

**Alpine caveat.** Alpine uses musl libc instead of glibc. Native modules and some JVM builds can behave differently or be slower; `-slim` (Debian) images are a safer default when unsure.

**Distroless images** contain only the runtime and its libraries: no shell, no package manager. They are excellent for production but harder to debug (use `kubectl debug` with an ephemeral container).

**Node.js specifics:** use `npm ci` (installs exactly the lockfile), install with `--omit=dev` in the runtime stage, set `NODE_ENV=production`, and run as the built-in `node` user in official images.

## 3. Worked Example

`shipit-notifier`, a Node.js 22 service written in TypeScript and compiled to `dist/`:

```dockerfile
# syntax=docker/dockerfile:1
FROM node:22-slim AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY tsconfig.json ./
COPY src/ src/
RUN npm run build

FROM node:22-slim AS runtime
ENV NODE_ENV=production
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --omit=dev
COPY --from=build /app/dist ./dist
USER node
EXPOSE 3000
CMD ["node", "dist/index.js"]
```

Why each line:
- Build stage installs all dependencies (including TypeScript) and compiles.
- Runtime stage reinstalls only production dependencies, so `typescript` and test tools are absent.
- `USER node` is UID 1000 in the official image. If you enforce `runAsNonRoot` in Kubernetes, set `runAsUser: 1000` in the Pod spec or use `USER 1000` so the kubelet can check a numeric UID.
- Node handles SIGTERM only if your code listens for it: add `process.on('SIGTERM', () => server.close(() => process.exit(0)))`. Without a handler, Node as PID 1 ignores SIGTERM, which is the PID 1 rule from Phase 1. Alternatively run `docker run --init` or add `tini`.

Lint it:

```bash
docker run --rm -i hadolint/hadolint < Dockerfile
docker build --check .
```

## 4. Pitfalls

- **`npm install` in images.** It may update the lockfile and give different trees. Fix: `npm ci`.
- **Shipping devDependencies.** Bigger image, more CVEs. Fix: `npm ci --omit=dev` in the runtime stage.
- **Username-only `USER`.** Kubernetes cannot verify `runAsNonRoot` for a name. Fix: numeric UID.
- **Choosing Alpine blindly.** musl differences break native addons. Fix: start with `-slim`; move to Alpine or distroless after testing.
- **No SIGTERM handling in Node.** Rolling updates drop connections. Fix: handle SIGTERM and close the server, or use an init process.

## 5. Try It

1. Run hadolint on the single-stage ShipIt Dockerfile from the previous topic. What does it flag, if anything?
2. Your image runs as `USER node` and the Pod has `runAsNonRoot: true` but no `runAsUser`. The Pod fails with "image has non-numeric user". Give two fixes.

<details><summary>Answer</summary>
1. Results vary by version; common findings are missing version pins for packages and suggestions about `--no-install-recommends` if you install packages.
2. Use `USER 1000` in the Dockerfile, or set `securityContext.runAsUser: 1000` in the Pod spec.
</details>

## 6. Recall

Q: Why use `npm ci` instead of `npm install` in a Dockerfile?
A: `npm ci` installs exactly what the lockfile specifies and fails if it is out of sync, giving reproducible builds.

Q: Why prefer a numeric UID in the `USER` instruction?
A: Kubernetes can only verify `runAsNonRoot` against a numeric user ID.

Q: What is a distroless image?
A: A minimal image containing only the app runtime and its libraries, with no shell or package manager, which reduces attack surface.

Q: What is a risk of Alpine-based images?
A: Alpine uses musl libc, so native modules and some runtimes can break or behave differently than on glibc-based images.

@@ 3 | TOPIC | Running the JVM in containers | Container-aware heap sizing, CPU counts, OOM kills, start-up time and graceful shutdown | MUST
# Running the JVM in containers

## 1. In Simple Words

**Analogy: a tenant in a rented room.** A tenant who thinks they own the whole building fills every room with furniture and gets evicted. A sensible tenant measures the room first and leaves space to move. The JVM must measure its container (the room), not the host (the building).

| Renting | JVM in a container |
|---|---|
| The building | The host node with, say, 64 GB RAM |
| The rented room | The container's cgroup memory limit, say 1 GiB |
| Furniture | Java heap |
| Space to walk around | Non-heap memory: metaspace, thread stacks, code cache, direct buffers |
| Eviction | OOM kill, exit code 137 |

Modern JVMs read cgroup limits automatically. The remaining job is choosing how much of the limit goes to the heap and leaving room for everything else.

## 2. How It Works

**Container awareness.** Since JDK 10 (backported to 8u191), the JVM reads cgroup limits for memory and CPU; current JDKs support cgroup v2. Without explicit flags, the default maximum heap is **25% of the container memory limit**, which wastes memory for most services.

**Heap sizing flags**

| Flag | Meaning |
|---|---|
| `-XX:MaxRAMPercentage=75.0` | Max heap = 75% of the container limit |
| `-XX:InitialRAMPercentage=50.0` | Initial heap as a percentage |
| `-Xmx768m` | Fixed max heap (ignores limit changes; harder to maintain) |
| `-XX:+ExitOnOutOfMemoryError` | Exit when the heap is exhausted so the orchestrator restarts the Pod |

**Total memory is more than heap:** heap + metaspace (classes, often 100–200 MB for Spring Boot) + thread stacks (around 1 MB each by default) + code cache + GC overhead + direct buffers (Netty, NIO). That is why 75% is a common ceiling rather than 95%. For small limits (under about 512 MiB), use a lower percentage.

**Two different failures**

| Symptom | Cause | Fix |
|---|---|---|
| `java.lang.OutOfMemoryError: Java heap space` in logs | Heap too small or a leak | Raise heap or fix the leak; take a heap dump |
| Exit 137, `OOMKilled`, no Java error | Total process memory exceeded the cgroup limit | Lower `MaxRAMPercentage`, or raise the limit |

**CPU.** The JVM sizes GC threads, the common ForkJoinPool and some framework thread pools from `Runtime.availableProcessors()`, which reflects the CPU limit (rounded up). With a limit of 0.5 CPU it reports 1 and the JVM picks the Serial GC; with a limit of 2 or more and at least about 1792 MB of memory it uses G1. Override with `-XX:ActiveProcessorCount=2` if needed. CPU throttling under a tight limit shows up as latency spikes, not errors.

**Start-up time.** Spring Boot apps often need 5–20 seconds to start in small containers, longer under tight CPU limits. Options: allow more CPU at start, Class Data Sharing (CDS) archives, Spring AOT, or GraalVM native images (verify current version). Kubernetes `startupProbe` (Phase 5) protects slow starters.

**`JAVA_TOOL_OPTIONS`** is read by every JVM in the container, so you can change flags through an environment variable without rebuilding.

## 3. Worked Example

ShipIt runs with a 1 GiB memory limit (1024 MiB). With `-XX:MaxRAMPercentage=75.0`:

- Max heap = 0.75 × 1024 = **768 MiB**.
- Left for non-heap = 256 MiB. Estimate: metaspace about 120 MiB, 50 threads × 1 MiB = 50 MiB, code cache about 50 MiB, GC structures and buffers about 30 MiB, total about 250 MiB. That is tight but fits.

If ShipIt grows to 200 threads (a larger Tomcat pool), thread stacks alone need about 200 MiB and the total exceeds 1 GiB. The kernel kills the process with exit 137 even though the heap never filled. Fixes: lower to `MaxRAMPercentage=65.0` (heap about 665 MiB) or raise the limit.

Check what the JVM decided inside the container:

```bash
docker run --rm --memory 1g eclipse-temurin:21-jre \
  java -XX:MaxRAMPercentage=75.0 -XX:+PrintFlagsFinal -version | grep -E ' MaxHeapSize | UseG1GC | UseSerialGC '
```

You will see `MaxHeapSize` close to 805306368 bytes (768 MiB; the JVM rounds to its alignment) and which GC was selected for that container shape.

## 4. Pitfalls

- **Relying on the 25% default.** A 2 GiB container uses only 512 MiB of heap. Fix: set `MaxRAMPercentage`.
- **Setting heap equal to the limit** (`-Xmx1g` in a 1 GiB container). Non-heap pushes it over and it is OOM-killed. Fix: leave 25–35% headroom.
- **Very low CPU limits for a JVM.** Slow start and Serial GC pauses. Fix: at least 1 CPU request for latency-sensitive services, or measure carefully.
- **Old JDK 8 builds before 8u191.** They see the host's memory. Fix: upgrade the JDK.
- **Investigating 137 as a heap leak.** Fix: check whether there was a Java OOM error first; if not, it is native or total memory.

## 5. Try It

1. A container limit is 2 GiB and `MaxRAMPercentage=70`. What is the max heap in MiB?
2. A Pod restarts with `OOMKilled` and no `OutOfMemoryError` in the logs. Name two likely causes.

<details><summary>Answer</summary>
1. 0.70 × 2048 = 1433.6, so about 1433 MiB.
2. Non-heap growth (many threads, large metaspace, direct buffers) pushing total memory over the limit, or a heap setting too close to the limit.
</details>

## 6. Recall

Q: What is the JVM's default max heap inside a container?
A: 25% of the container memory limit, which is usually too small for a dedicated service.

Q: What does `-XX:MaxRAMPercentage=75.0` do?
A: Sets the maximum heap to 75% of the container's memory limit, leaving the rest for non-heap memory.

Q: How do you tell a Java heap OOM from a container OOM kill?
A: A heap OOM logs `java.lang.OutOfMemoryError`; a container OOM kill ends with exit code 137 and reason `OOMKilled` without a Java error.

Q: Why is `JAVA_TOOL_OPTIONS` useful in containers?
A: Every JVM reads it at start-up, so JVM flags can be changed through an environment variable without rebuilding the image.
