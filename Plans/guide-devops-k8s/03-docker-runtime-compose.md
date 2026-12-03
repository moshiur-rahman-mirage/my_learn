@@ 1 | MODULE | Phase 3 — Docker Networking, Storage, Compose and Image Security | Container networks, volumes, a full local stack with Compose, scanning and advanced BuildKit features |
# Phase 3: Docker Networking, Storage, Compose and Image Security

Phase 2 gave ShipIt an image. A single image is not a system: the API must find Postgres by name, the database must keep its data when its container is replaced, and the whole stack should start with one command on any laptop. Then, before an image goes anywhere near production, you need to know what is inside it and whether it carries known vulnerabilities.

This phase covers Docker networking (how containers find and reach each other), storage (volumes versus bind mounts), Docker Compose (the ShipIt stack as code, with health-ordered start-up), image scanning with minimal base images, and BuildKit features that matter in CI: build secrets, remote caches and multi-architecture builds. Many ideas here reappear in Kubernetes with different names: networks become Services, volumes become PersistentVolumeClaims.

```mermaid
flowchart LR
    A["Networks"] --> B["Volumes"]
    B --> C["Compose stack"]
    C --> D["Image scanning"]
    D --> E["BuildKit: secrets, cache, multi-arch"]
```

**Prerequisites:** Phase 2, ShipIt's multi-stage Dockerfile.

@@ 2 | MODULE | Networking, storage and Compose | How containers talk, where their data lives, and running the ShipIt stack locally | MUST
# Networking, storage and Compose

Containers are disposable and isolated by design, which raises two practical questions: how does one container reach another, and where does data go that must outlive a container? Docker answers with user-defined networks (with built-in DNS by container name) and volumes (storage managed outside the container's writable layer). Docker Compose then captures both, plus environment variables, ports and start-up order, in one YAML file. For ShipIt, `docker compose up` becomes the standard way to run the API, Postgres and the notifier locally and in integration tests.

@@ 3 | TOPIC | Docker networking | Bridge, user-defined networks, container DNS, port publishing and host networking | MUST
# Docker networking

## 1. In Simple Words

**Analogy: an office building's internal phone system.** Inside the building, colleagues call each other by name through the switchboard (container DNS on a user-defined network). Outside callers can only reach desks that have a public direct line (published ports). Some rooms have no phone at all (the `none` network).

| Office phones | Docker networking |
|---|---|
| Internal switchboard with a directory | User-defined bridge network with DNS |
| Calling a colleague by name | Connecting to `db:5432` |
| Public direct line to a desk | Published port `-p 8080:8080` |
| Separate departments with their own switchboards | Separate networks isolate groups of containers |
| A room with no phone | `--network none` |

Containers on the same user-defined network reach each other by name on their internal ports. The outside world reaches a container only through a published port.

## 2. How It Works

**Network drivers**

| Driver | What it does | Use |
|---|---|---|
| `bridge` (default `bridge` network) | Private network on the host with NAT; **no DNS by name** | Legacy, avoid for multi-container apps |
| `bridge` (user-defined) | Same, plus built-in DNS resolving container and service names | Default for multi-container apps; Compose creates one per project |
| `host` | Container shares the host's network stack, no isolation, no port mapping | Rare: performance-sensitive or network tools (Linux only in practice) |
| `none` | Loopback only | Batch jobs that need no network |
| `overlay` | Spans multiple hosts | Docker Swarm; Kubernetes uses CNI plugins instead |

**Port publishing.** `-p HOST:CONTAINER` adds a NAT rule. `-p 8080:8080` binds all host interfaces; `-p 127.0.0.1:5432:5432` binds only localhost, which is what you want for a dev database. Container-to-container traffic on the same network never needs published ports; it uses the container port directly.

**DNS.** On user-defined networks, Docker runs an embedded DNS server at `127.0.0.11` inside each container. Names resolve to container IPs; network aliases let several containers share a name (simple round-robin).

**Linux firewall note.** Docker writes its own iptables rules, so a published port can bypass a host firewall such as `ufw`. Bind sensitive ports to `127.0.0.1` or do not publish them.

**`localhost` inside a container** is the container itself, not your laptop. To reach a service on the host from a container, Docker Desktop provides `host.docker.internal` (on Linux add `--add-host=host.docker.internal:host-gateway`).

## 3. Worked Example

Run ShipIt and Postgres by hand on a user-defined network:

```bash
docker network create shipit-net

docker run -d --name db --network shipit-net \
  -e POSTGRES_DB=shipit -e POSTGRES_USER=shipit -e POSTGRES_PASSWORD=shipit \
  -p 127.0.0.1:5432:5432 postgres:16

docker run -d --name api --network shipit-net \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/shipit \
  -e SPRING_DATASOURCE_USERNAME=shipit -e SPRING_DATASOURCE_PASSWORD=shipit \
  -p 8080:8080 shipit-api:dev

docker run --rm --network shipit-net busybox nslookup db
curl -s http://localhost:8080/actuator/health
```

What happens:
- `api` reaches Postgres at `db:5432` because both are on `shipit-net`; the name `db` resolves through Docker's DNS. (If ShipIt starts before Postgres is ready it fails and exits; Compose's health-based ordering in the next topic solves that.)
- The database port is published only on `127.0.0.1`, so your IDE can connect but other machines cannot.
- `nslookup db` from a throwaway container returns the database container's private IP (something like `172.18.0.2`; your number will differ).
- `curl` on the host reaches ShipIt through the published port 8080 and should report `{"status":"UP",...}` once it has started.

If you had used the default bridge network (no `--network`), `db` would not resolve and ShipIt would fail with `UnknownHostException: db`.

## 4. Pitfalls

- **Using the default bridge and expecting names to resolve.** Fix: create a user-defined network (Compose does this for you).
- **Pointing the app at `localhost:5432`.** Inside the container, localhost is the app itself. Fix: use the service name, `db:5432`.
- **Publishing databases on all interfaces.** Fix: `-p 127.0.0.1:5432:5432`, or do not publish at all.
- **Mapping to the wrong container port.** `-p 8080:80` when the app listens on 8080 gives connection refused or reset. Fix: the right side must match the app's listening port.
- **Using `--network host` to "fix" connectivity.** It removes isolation and behaves differently on Docker Desktop. Fix: user-defined networks and correct names.

## 5. Try It

1. Create two networks, `front` and `back`. Put `api` on both and `db` only on `back`, and a `web` container only on `front`. Can `web` resolve `db`?
2. What is the difference between `-p 5432:5432` and `-p 127.0.0.1:5432:5432`?

<details><summary>Answer</summary>
1. No. `web` and `db` share no network, so the name does not resolve and traffic cannot flow. `api` can talk to both (connect it to the second network with `docker network connect back api`).
2. The first listens on every host interface, reachable from other machines; the second only on the host's loopback interface.
</details>

## 6. Recall

Q: Why use a user-defined bridge network instead of the default bridge?
A: User-defined networks provide built-in DNS so containers reach each other by name, and they isolate groups of containers.

Q: Do containers on the same network need published ports to talk to each other?
A: No; they connect directly to each other's container ports. Published ports are only for traffic from outside.

Q: What does `localhost` mean inside a container?
A: The container's own network namespace, not the host machine.

Q: How can a container reach a service running on the Docker Desktop host?
A: Through the special name `host.docker.internal` (on Linux, add it with `--add-host=host.docker.internal:host-gateway`).

@@ 3 | TOPIC | Volumes and bind mounts | Named volumes, bind mounts, tmpfs, permissions, backups and read-only mounts | MUST
# Volumes and bind mounts

## 1. In Simple Words

**Analogy: a hotel room and a storage locker.** A hotel room is cleaned after you check out; anything you left is gone (the container's writable layer). A storage locker you rent separately keeps your things across many hotel stays (a named volume). Bringing your own suitcase from home and unpacking it in the room is a bind mount: the room uses your belongings directly.

| Hotel | Docker storage |
|---|---|
| Room cleaned at checkout | Container writable layer, deleted with the container |
| Rented storage locker | Named volume, managed by Docker |
| Your own suitcase from home | Bind mount of a host directory |
| A whiteboard wiped every night | `tmpfs` mount in memory |

Use named volumes for data the container owns (databases), bind mounts for files you edit on the host (source code in development, config files), and tmpfs for scratch data that must never touch disk.

## 2. How It Works

| Type | Syntax | Lives where | Good for |
|---|---|---|---|
| Named volume | `-v db-data:/var/lib/postgresql/data` | Docker-managed area (`/var/lib/docker/volumes/`) | Database files, persistent app data |
| Anonymous volume | `-v /data` or `VOLUME` in a Dockerfile | Docker-managed, random name | Rarely what you want |
| Bind mount | `-v "$PWD/config":/config:ro` | Any host path | Dev source code, config files, sockets |
| tmpfs | `--tmpfs /tmp` | Memory | Scratch files, secrets in memory |

The `--mount` syntax is more explicit and preferred in scripts: `--mount type=volume,source=db-data,target=/var/lib/postgresql/data`.

**Copy-on-first-use.** When an *empty* named volume is mounted over a path that has files in the image, Docker copies the image's files into the volume. Bind mounts never do this; they hide whatever the image had at that path.

**Permissions.** Files keep numeric UIDs. A non-root container (UID 10001) cannot write to a bind-mounted host folder owned by your user (UID 1000) unless permissions allow it. Fix with matching ownership, `--user`, or group permissions.

**Read-only.** Append `:ro` (or `readonly` with `--mount`) so the container cannot modify config. You can go further with `--read-only` for the whole root filesystem plus a tmpfs for `/tmp`; Kubernetes has the same idea (`readOnlyRootFilesystem`, Phase 10).

**Lifecycle.** `docker rm` keeps named volumes; `docker rm -v` removes anonymous ones; `docker volume rm` or `docker compose down -v` deletes named ones. Volumes are not backups: they live on one disk on one machine.

**Postgres image note.** The official `postgres` image up to version 17 stores data in `/var/lib/postgresql/data`; version 18 changed the default data path (verify current version), so check the image docs when upgrading.

## 3. Worked Example

Persist ShipIt's database, prove it survives, then back it up:

```bash
docker volume create shipit-db
docker run -d --name db -e POSTGRES_PASSWORD=shipit -e POSTGRES_USER=shipit -e POSTGRES_DB=shipit \
  -v shipit-db:/var/lib/postgresql/data postgres:16

sleep 5   # give Postgres a moment to initialize on first start
docker exec db psql -U shipit -d shipit -c "CREATE TABLE ping(id int); INSERT INTO ping VALUES (1);"
docker rm -f db                       # container gone, volume stays

docker run -d --name db -e POSTGRES_PASSWORD=shipit -e POSTGRES_USER=shipit -e POSTGRES_DB=shipit \
  -v shipit-db:/var/lib/postgresql/data postgres:16
sleep 5
docker exec db psql -U shipit -d shipit -tAc "SELECT count(*) FROM ping;"   # prints 1

# Logical backup (preferred for databases) to a file on the host
docker exec db pg_dump -U shipit -d shipit --format=custom > shipit.dump
```

The row survives because the data directory lives in the `shipit-db` volume, not in the container layer. The backup uses `pg_dump` instead of copying raw files, because copying the files of a running database can produce an inconsistent copy. For a dev setup with live code reload, a bind mount works: `-v "$PWD/src":/workspace/src`.

## 4. Pitfalls

- **Database data in the container layer.** Gone on `docker rm`. Fix: named volume.
- **`docker compose down -v` by habit.** It deletes named volumes too. Fix: only use `-v` when you mean to wipe data.
- **Bind mount permission errors with non-root images.** Fix: align UIDs or use named volumes in production-like setups.
- **Mounting over a directory the image needs.** A bind mount on `/app` hides the JAR. Fix: mount specific subpaths.
- **Treating volumes as backups.** Fix: scheduled logical backups (`pg_dump`) or managed database snapshots.

## 5. Try It

1. Start `nginx:1.27-alpine` with a bind mount of a local `site/` folder at `/usr/share/nginx/html:ro` and an `index.html` inside. Edit the file and reload the browser. What happens?
2. Why does an empty named volume mounted at `/usr/share/nginx/html` still show nginx's default page?

<details><summary>Answer</summary>
1. The change appears immediately, because nginx reads the host file through the bind mount.
2. Docker copies the image's existing files into an empty named volume on first mount; bind mounts never do this.
</details>

## 6. Recall

Q: What is the difference between a named volume and a bind mount?
A: A named volume is storage managed by Docker; a bind mount maps a specific host path into the container.

Q: When do you use tmpfs mounts?
A: For scratch or sensitive data that should live only in memory and never be written to disk.

Q: Does `docker rm` delete a named volume?
A: No. Named volumes survive until removed with `docker volume rm` or `docker compose down -v`.

Q: Why back up Postgres with `pg_dump` rather than copying volume files?
A: Copying files of a running database can produce an inconsistent copy; `pg_dump` produces a consistent logical snapshot.

@@ 3 | TOPIC | Docker Compose for the ShipIt stack | Services, networks, volumes, healthchecks, depends_on, env files, profiles and overrides | MUST
# Docker Compose for the ShipIt stack

## 1. In Simple Words

**Analogy: a theatre production's cue sheet.** Instead of shouting instructions to each actor, the stage manager follows one written cue sheet: who enters, in which order, with which props, and only after the lights are ready. Anyone can run the same show from the same sheet.

| Theatre | Compose |
|---|---|
| Cue sheet | `compose.yaml` |
| Actor | Service (container) |
| "Enter only after lights are ready" | `depends_on` with `condition: service_healthy` |
| Props room | Volumes |
| Stage | The project's network |
| Optional extra scene | Profile |

Compose describes a multi-container application in one YAML file and runs it with one command. It is ideal for local development, demos and CI integration tests. It is not a production orchestrator for many hosts; that is Kubernetes' job.

## 2. How It Works

**Key elements**

| Key | Purpose |
|---|---|
| `services.<name>.image` / `build` | Use an image or build one from a Dockerfile |
| `environment` / `env_file` | Variables for the container |
| `ports` | Publish to the host |
| `volumes` | Named volumes or bind mounts |
| `depends_on` | Start order; with `condition: service_healthy` waits for a passing healthcheck |
| `healthcheck` | Command that decides if the container is healthy |
| `profiles` | Services that start only when the profile is enabled |
| `restart` | Restart policy, such as `unless-stopped` |

Compose creates a network named after the project, so services reach each other by service name. It also interpolates `${VAR}` from your shell or a `.env` file next to the Compose file (that `.env` feeds interpolation; `env_file:` feeds containers).

**Override files.** `compose.yaml` plus `compose.override.yaml` are merged automatically. Use `-f compose.yaml -f compose.ci.yaml` for other combinations.

**Common commands**

```bash
docker compose up -d --build     # build if needed and start in background
docker compose ps                 # status and health
docker compose logs -f api        # follow one service's logs
docker compose exec db psql -U shipit
docker compose --profile full up -d
docker compose down               # stop and remove containers and network (keeps volumes)
```

The file format no longer needs a top-level `version:` key; current Compose ignores it (verify current version).

## 3. Worked Example

ShipIt's `compose.yaml`:

```yaml
name: shipit

services:
  db:
    image: postgres:16
    environment:
      POSTGRES_DB: shipit
      POSTGRES_USER: shipit
      POSTGRES_PASSWORD: ${DB_PASSWORD:-shipit}
    volumes:
      - db-data:/var/lib/postgresql/data
    ports:
      - "127.0.0.1:5432:5432"
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U shipit -d shipit"]
      interval: 5s
      timeout: 3s
      retries: 10
      start_period: 10s

  api:
    build: .
    image: shipit-api:dev
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/shipit
      SPRING_DATASOURCE_USERNAME: shipit
      SPRING_DATASOURCE_PASSWORD: ${DB_PASSWORD:-shipit}
      JAVA_TOOL_OPTIONS: -XX:MaxRAMPercentage=75.0
    ports:
      - "8080:8080"
    depends_on:
      db:
        condition: service_healthy
    restart: unless-stopped

  notifier:
    build: ./notifier
    profiles: ["full"]
    environment:
      ORDERS_API_URL: http://api:8080
    depends_on:
      - api

volumes:
  db-data:
```

Walkthrough:
- `docker compose up -d --build` starts `db`, waits until `pg_isready` succeeds, then starts `api`. Without the health condition, ShipIt would often start first and fail its first database connection.
- `notifier` starts only with `--profile full`.
- `${DB_PASSWORD:-shipit}` reads from the shell or `.env`, with a dev default. Real secrets never go in this file.
- `docker compose ps` shows `db` as `healthy`. The `api` service has no Docker healthcheck here because Kubernetes probes will cover it later.

A CI override that removes host ports to avoid clashes on shared runners:

```yaml
services:
  db:
    ports: !reset []
  api:
    ports: !reset []
```

`!reset` is Compose's merge tag for clearing a list from the base file (verify current version).

## 4. Pitfalls

- **Plain `depends_on` treated as "wait until ready".** It only orders container start. Fix: a healthcheck and `condition: service_healthy`; the app should also retry connections.
- **Committing `.env` with real secrets.** Fix: commit `.env.example`, git-ignore `.env`.
- **Using Compose as the production platform for many hosts.** No scheduling, self-healing across nodes or rolling updates. Fix: Kubernetes (or a managed container service).
- **Port clashes with a local Postgres.** Fix: change the host side (`"127.0.0.1:5433:5432"`).
- **Stale images after code changes.** `up` reuses existing images. Fix: `up --build`.

## 5. Try It

1. Add a `pgadmin` service (image `dpage/pgadmin4`) in a `tools` profile, published on `127.0.0.1:5050`.
2. `docker compose up` starts the API before Postgres accepts connections, even with `depends_on: [db]`. Why, and how do you fix it?

<details><summary>Answer</summary>
1. Add a service with `image: dpage/pgadmin4`, `profiles: ["tools"]`, `ports: ["127.0.0.1:5050:80"]`, and `PGADMIN_DEFAULT_EMAIL` / `PGADMIN_DEFAULT_PASSWORD` environment variables; start it with `--profile tools`.
2. The short form of `depends_on` waits only for the container to start, not to be ready. Add a healthcheck to `db` and use `condition: service_healthy`.
</details>

## 6. Recall

Q: What does `depends_on` with `condition: service_healthy` do?
A: It delays starting a service until the dependency's healthcheck reports healthy.

Q: How do services in one Compose project find each other?
A: By service name, through DNS on the network Compose creates for the project.

Q: What are Compose profiles for?
A: Marking optional services that start only when their profile is enabled with `--profile`.

Q: Does `docker compose down` delete named volumes?
A: No, only with `-v`.

@@ 2 | MODULE | Image security and advanced builds | Scanning images, choosing minimal bases, build secrets, remote caches and multi-architecture images | MUST
# Image security and advanced builds

An image is software you are about to run with access to your data. Every package in it is a possible vulnerability, and every secret baked into a layer is a leak waiting to happen. This section covers how scanners find known vulnerabilities, how to cut the number of findings by shrinking the base image, and how to gate pipelines on results without drowning in noise. It then covers BuildKit features that every CI pipeline uses: secret mounts that keep credentials out of layers, registry or CI caches that make cold runners fast, and multi-architecture builds for ARM nodes such as AWS Graviton. Phase 10 builds on this with SBOMs and image signing.

@@ 3 | TOPIC | Image scanning and minimal base images | CVEs, Trivy and Grype, severity gates, ignore files, distroless and rebuild cadence | MUST
# Image scanning and minimal base images

## 1. In Simple Words

**Analogy: food safety inspection of packaged ingredients.** Every ingredient in a ready meal has a supplier and a batch number. When a batch is recalled, the inspector checks the label list and flags meals containing it. The fewer ingredients, the fewer recalls can affect you.

| Food safety | Image scanning |
|---|---|
| Ingredient label | Package list inside the image (OS packages, JARs, npm modules) |
| Recall notice | CVE (Common Vulnerabilities and Exposures) entry |
| Inspector | Scanner: Trivy, Grype, Docker Scout, registry scanners |
| Fewer ingredients | Minimal base image |
| Recall with no replacement yet | Unfixed CVE |

Scanners compare what is in your image with databases of known vulnerabilities. They do not find bugs in your own code; they find known-vulnerable versions of things you included.

## 2. How It Works

**What scanners inspect:** OS packages (dpkg, apk, rpm databases), language dependencies (JARs inside a fat JAR, `package-lock.json`, Python wheels), sometimes misconfigurations and embedded secrets.

**Severity** comes from CVSS scores and vendor ratings: CRITICAL, HIGH, MEDIUM, LOW, UNKNOWN. Severity alone is not risk: a critical CVE in a library function you never call matters less than a medium one on your exposed login path. Signals such as EPSS (exploit probability) and the CISA KEV list (known exploited vulnerabilities) help prioritize.

**Gating policy that works in practice**

| Rule | Reason |
|---|---|
| Fail the build on CRITICAL and HIGH **with a fix available** | Actionable now |
| Report MEDIUM and LOW, do not fail | Avoid alert fatigue |
| Allow time-boxed exceptions in an ignore file with a reason and expiry | Unfixable or not-applicable findings |
| Rescan images already in the registry daily | New CVEs appear for old images |

**Shrinking the attack surface**

| Base | Contents | Typical findings |
|---|---|---|
| Full OS (`ubuntu`, `debian`) | Shell, package manager, many libraries | Many |
| `-slim` variants | Trimmed OS | Fewer |
| Alpine | musl, BusyBox | Few, but musl caveats |
| Distroless (`gcr.io/distroless/java21-debian12`) | Runtime only, no shell | Very few |
| Hardened minimal images (Chainguard-style, Docker Hardened Images) | Minimal, frequently rebuilt | Near zero (verify current offerings) |

**Rebuild cadence.** Most findings disappear just by rebuilding on a patched base image. Schedule weekly rebuilds and let tools like Renovate or Dependabot bump base image tags and dependencies through pull requests.

## 3. Worked Example

Scan ShipIt with Trivy locally and as a CI gate:

```bash
# Human-readable report of everything
trivy image shipit-api:dev

# CI gate: fail only on fixable HIGH and CRITICAL findings
trivy image --severity HIGH,CRITICAL --ignore-unfixed --exit-code 1 shipit-api:dev
```

Suppose the report shows:

| Library | CVE | Severity | Installed | Fixed in |
|---|---|---|---|---|
| libssl3 (OS) | CVE-A | HIGH | 3.0.2-0ubuntu1.10 | 3.0.2-0ubuntu1.12 |
| jackson-databind (JAR) | CVE-B | HIGH | 2.15.0 | 2.15.1 |
| zlib (OS) | CVE-C | CRITICAL | 1.2.13 | (none) |

(Placeholder IDs and versions for illustration.) Actions:
- CVE-A: rebuild with `docker build --pull` to get the patched base image.
- CVE-B: bump the dependency (often by bumping Spring Boot, whose BOM manages Jackson).
- CVE-C: no fix exists, so `--ignore-unfixed` skips it in the gate; record it in `.trivyignore` with an expiry date and check whether ShipIt's code path is affected.

`.trivyignore` entry with a reason:

```text
# zlib CVE-C: no upstream fix yet; not reachable from ShipIt (no untrusted compression input). Review by 2027-01-31.
CVE-C
```

Moving the runtime stage to a distroless Java base removes the shell and package manager, usually cutting OS findings sharply (the exact count depends on the date of the scan).

## 4. Pitfalls

- **Failing builds on every LOW finding.** Teams start ignoring the scanner. Fix: gate on fixable HIGH and CRITICAL, report the rest.
- **Scanning only at build time.** New CVEs land on images already running. Fix: registry or cluster rescans and alerts.
- **Ignoring without expiry.** Exceptions become permanent. Fix: reason plus review date in the ignore file.
- **Assuming a clean scan means secure.** Scanners only know published CVEs. Fix: also do code scanning, least privilege and runtime hardening (Phase 10).
- **Never rebuilding.** Fix: scheduled rebuilds with `--pull` and automated dependency bump PRs.

## 5. Try It

1. Run `trivy image eclipse-temurin:21-jre` and `trivy image gcr.io/distroless/java21-debian12` and compare the OS package counts and findings.
2. A HIGH CVE is in a package that only exists in your build stage. Does it affect production?

<details><summary>Answer</summary>
1. The distroless image typically has far fewer OS packages and findings; exact numbers depend on the scan date.
2. No, if the final image does not contain it. Scan the final runtime image, which is what you ship; build-stage packages are discarded.
</details>

## 6. Recall

Q: What does a container image scanner actually detect?
A: Known vulnerabilities (CVEs) in OS packages and application dependencies inside the image, by matching versions against vulnerability databases.

Q: What is a practical CI gating policy for scan results?
A: Fail on HIGH and CRITICAL findings that have a fix available, report the rest, and allow documented, time-limited exceptions.

Q: What is the single most effective way to remove many OS-level findings?
A: Rebuild on a fresh, patched, minimal base image such as a slim or distroless variant.

Q: Why rescan images already in the registry?
A: New CVEs are published every day for packages already deployed, so a clean scan last month may not be clean today.

@@ 3 | TOPIC | BuildKit: build secrets, caching and multi-architecture images | Secret mounts, registry and GitHub Actions caches, buildx and multi-platform builds | SHOULD
# BuildKit: build secrets, caching and multi-architecture images

## 1. In Simple Words

**Analogy: a professional kitchen's lockbox, pantry and two menus.** The chef borrows the key to the wine cellar for one task and hands it back (build secret: available during one step, never written down). Prepared stock is kept in a shared pantry so the next shift does not start from scratch (remote cache). The same recipe is cooked for both the gas and induction kitchens (multi-architecture build).

| Kitchen | BuildKit |
|---|---|
| Borrowed key, returned | `RUN --mount=type=secret`: secret file exists only during that step |
| Shared pantry across shifts | Remote cache (`--cache-to` / `--cache-from`) |
| Same recipe for two kitchens | `--platform linux/amd64,linux/arm64` |
| Head chef coordinating | `docker buildx` |

BuildKit is Docker's modern build engine, driven by `docker buildx`. Three features matter most for pipelines: secrets that never land in a layer, caches that survive across ephemeral CI runners, and one image name that works on x86 and ARM.

## 2. How It Works

**Build secrets.** `ARG` and `ENV` values end up in image metadata or history. A secret mount puts a file at a path (default `/run/secrets/<id>`) only while that `RUN` executes:

```dockerfile
RUN --mount=type=secret,id=maven_settings,target=/root/.m2/settings.xml \
    ./mvnw -B -q package -DskipTests
```
Supplied with `docker buildx build --secret id=maven_settings,src=$HOME/.m2/settings.xml .`. SSH agent forwarding for private Git repos works the same way with `--mount=type=ssh`.

**Cache mounts** (`--mount=type=cache`) persist tool caches like `~/.m2` or `~/.npm` between builds on the same builder.

**Remote layer cache.** CI runners usually start empty, so the local cache is lost. Export and import it:

| Backend | Flags | Notes |
|---|---|---|
| Registry | `--cache-to type=registry,ref=REPO:buildcache,mode=max` / `--cache-from type=registry,ref=REPO:buildcache` | Works anywhere |
| GitHub Actions | `--cache-to type=gha,mode=max` / `--cache-from type=gha` | Uses the Actions cache service |
| Inline | `--cache-to type=inline` | Stores cache metadata in the image itself, final stage only |

`mode=max` caches layers of all stages (including the build stage), not just the final image.

**Multi-architecture builds.** AWS Graviton and Apple Silicon are ARM64; many CI runners are AMD64. `buildx` builds both and pushes a single index:

- With **QEMU emulation**: simple, but slow for compiling (Maven builds under emulation can take several times longer).
- With **native builders** per architecture, or with cross-compilation in the build stage (`FROM --platform=$BUILDPLATFORM`), which is fast. Java is a good fit: the JAR is architecture-neutral, so build once on the native platform and only the runtime stage differs.

## 3. Worked Example

ShipIt's Dockerfile, adjusted so Maven always runs on the build machine's native platform:

```dockerfile
# syntax=docker/dockerfile:1
FROM --platform=$BUILDPLATFORM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 \
    --mount=type=secret,id=maven_settings,target=/root/.m2/settings.xml \
    ./mvnw -B -q package -DskipTests
RUN java -Djarmode=tools -jar target/shipit-api.jar extract --layers --launcher --destination target/extracted

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 --no-create-home shipit
WORKDIR /app
COPY --from=build /workspace/target/extracted/dependencies/ ./
COPY --from=build /workspace/target/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/target/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/target/extracted/application/ ./
USER 10001
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
```

Build for two platforms, with a registry cache and a private Maven mirror secret:

```bash
docker buildx create --name shipit-builder --use
docker buildx build \
  --platform linux/amd64,linux/arm64 \
  --secret id=maven_settings,src="$HOME/.m2/settings.xml" \
  --cache-from type=registry,ref=ghcr.io/shipit-demo/shipit-api:buildcache \
  --cache-to type=registry,ref=ghcr.io/shipit-demo/shipit-api:buildcache,mode=max \
  -t ghcr.io/shipit-demo/shipit-api:sha-3f9c2ab \
  --push .
docker buildx imagetools inspect ghcr.io/shipit-demo/shipit-api:sha-3f9c2ab
```

Results:
- `--platform=$BUILDPLATFORM` runs Maven natively once; the JAR is copied into both an AMD64 and an ARM64 JRE runtime stage (only the runtime base image differs, and it needs no `RUN` that emulates heavy work except the small `useradd`).
- `imagetools inspect` lists one index with two manifests, `linux/amd64` and `linux/arm64`.
- `settings.xml` with the mirror password never appears in any layer or in `docker history`.
- The next CI run on a fresh runner pulls cached layers from the `buildcache` tag.

(Copying `src/` before dependency resolution here keeps the example short; the cache mount on `~/.m2` keeps downloads fast anyway.)

## 4. Pitfalls

- **Passing secrets with `--build-arg`.** Visible in history and provenance. Fix: `--secret` with a secret mount.
- **Expecting a multi-platform build to load into local Docker.** The classic image store cannot hold an index (unless the containerd image store is enabled). Fix: `--push`, or build a single platform with `--load` for local tests.
- **Compiling under QEMU emulation.** Very slow. Fix: `$BUILDPLATFORM` for the build stage, or native ARM runners.
- **Cache without `mode=max`.** Build stage layers are not cached, so Maven still runs. Fix: `mode=max`.
- **Forgetting the `# syntax` line on old Docker versions.** Mount flags are rejected. Fix: keep `# syntax=docker/dockerfile:1` at the top.

## 5. Try It

1. Build ShipIt with `--secret` and then run `docker history --no-trunc` on the image. Search for your Maven password.
2. Why can the JAR built on AMD64 run unchanged in the ARM64 runtime image?

<details><summary>Answer</summary>
1. It does not appear: secret mounts are not recorded in layers or history.
2. Java bytecode is platform-independent; only the JVM (in the runtime base image) must match the CPU architecture.
</details>

## 6. Recall

Q: How does a BuildKit secret mount differ from a build argument?
A: A secret mount exposes a file only during one `RUN` step and never stores it in layers or history; build args are recorded in image metadata.

Q: Why do CI pipelines need a remote build cache?
A: CI runners usually start empty, so exporting and importing the layer cache (registry or GitHub Actions backend) avoids rebuilding from scratch.

Q: What does `FROM --platform=$BUILDPLATFORM` do?
A: Runs that stage on the build machine's native architecture, avoiding slow emulation for compile steps in multi-platform builds.

Q: What does `mode=max` add to cache export?
A: It caches layers from all build stages, not just those in the final image.
