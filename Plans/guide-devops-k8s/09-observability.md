@@ 1 | MODULE | Phase 9 — Observability | Metrics, logs and traces, SLOs and error budgets, Prometheus and PromQL, Micrometer, Grafana and alerting, and OpenTelemetry |
# Phase 9: Observability

A deployment pipeline that ships ten times a day is only safe if you can see, within minutes, when something goes wrong and why. Observability is the ability to answer new questions about a running system from the signals it emits, without shipping new code to ask them.

This phase starts with the three signal types (metrics, logs, traces) and the language of reliability targets: SLIs, SLOs and error budgets. It then instruments ShipIt end to end: Spring Boot Actuator and Micrometer expose metrics, Prometheus scrapes and stores them, PromQL queries them, Grafana shows them and Alertmanager pages people on SLO burn rates rather than on every CPU blip. Structured JSON logs with trace IDs flow to Loki, and OpenTelemetry traces show a single slow order request across ShipIt, Postgres and the notifier. The canary analysis from Phase 7 runs on exactly these metrics.

```mermaid
flowchart LR
    A["Signals and observability"] --> B["SLIs, SLOs, error budgets"]
    B --> C["Prometheus and PromQL"]
    C --> D["Micrometer in ShipIt"]
    D --> E["Grafana and alerting"]
    E --> F["Structured logs"]
    F --> G["OpenTelemetry tracing"]
```

**Prerequisites:** Phases 4–7. A kind cluster with the kube-prometheus-stack Helm chart installed (verify current version).

@@ 2 | MODULE | Foundations of observability | The three signals, monitoring versus observability, and reliability targets | MUST
# Foundations of observability

Before installing tools, agree on what you measure and why. Metrics are cheap numbers over time, good for alerting and trends; logs are detailed records of individual events; traces follow one request across services. Each answers a different question, and they work best linked together. Equally important is deciding what "working" means for users: an SLO turns a vague wish ("ShipIt should be fast and reliable") into a number that drives alerting, release decisions and engineering priorities.

@@ 3 | TOPIC | Metrics, logs and traces | The three signals, monitoring versus observability, golden signals, RED and USE | MUST
# Metrics, logs and traces

## 1. In Simple Words

**Analogy: a car's dashboard, its trip log and a GPS track.** The dashboard shows a few live numbers: speed, fuel, temperature (metrics). The logbook records specific events: "11:02 warning light on" (logs). The GPS track shows the exact route one journey took and where it slowed down (a trace).

| Car | Observability |
|---|---|
| Dashboard gauges | Metrics: numeric time series |
| Logbook entries | Logs: timestamped event records |
| GPS route of one trip | Trace: one request's path across services |
| Warning light | Alert |
| Mechanic investigating a strange noise | Observability: exploring signals to answer new questions |

Monitoring tells you *that* something is wrong, from questions you prepared in advance. Observability lets you find out *why*, including for problems you never anticipated.

## 2. How It Works

| Signal | Shape | Cost | Best for | Typical tools |
|---|---|---|---|---|
| Metrics | Name + labels + number over time | Cheap per data point, but grows with label cardinality | Dashboards, alerting, trends, capacity | Prometheus, CloudWatch, Datadog |
| Logs | Text or JSON event per line | Expensive at volume | Details of a specific error, audit | Loki, Elasticsearch/OpenSearch, CloudWatch Logs |
| Traces | Tree of spans with timings per request | Medium; usually sampled | Latency breakdown across services, dependencies | Tempo, Jaeger, X-Ray, vendor APMs |

**Correlation is the superpower.** A metric spike leads to an exemplar trace, and the trace ID leads to the exact log lines. This requires the same `trace_id` in logs and traces and consistent labels (`service`, `namespace`, `version`).

**What to measure: three classic checklists**

| Method | For | Signals |
|---|---|---|
| Four golden signals (Google SRE) | User-facing services | Latency, traffic, errors, saturation |
| RED | Request-driven services | Rate, Errors, Duration |
| USE | Resources (CPU, disks, pools) | Utilization, Saturation, Errors |

For ShipIt: RED on HTTP endpoints, USE on the JVM (heap, GC), the Hikari connection pool and the Pods' CPU and memory.

**Cardinality.** Each unique combination of label values is a separate time series. A label like `user_id` or `order_id` creates millions of series and can take Prometheus down. Use bounded labels (`method`, `status`, `uri` template) and put high-cardinality data in logs or traces.

**Pull versus push.** Prometheus pulls (scrapes) metrics from `/metrics` endpoints; OpenTelemetry and most log agents push to collectors. Both are fine; the OpenTelemetry Collector can bridge them.

## 3. Worked Example

An incident with ShipIt, using all three signals:

1. **Metric:** an alert fires: p95 latency of `POST /orders` is 2.4 s against a normal 180 ms; error rate unchanged. Traffic is normal. Saturation: the Hikari pool shows `hikaricp_connections_pending` rising from 0 to 15.
2. **Trace:** an exemplar trace for a slow request shows: `POST /orders` 2.41 s total → `hikari getConnection` 2.1 s → `INSERT orders` 40 ms → `HTTP POST notifier` 200 ms. The time is spent *waiting for a connection*, not in the query.
3. **Logs:** filtering ShipIt logs by that `trace_id` shows a warning from a new nightly export job: it started at 02:00 in the same Pods and holds 8 of the 10 pool connections with long-running queries.

Diagnosis in minutes: the export job starves the request path's connection pool. Fix: move the export to a separate Job with its own pool (Phase 4's CronJob), and add an alert on pending connections. No single signal would have shown all of this: metrics said *what*, the trace said *where*, the logs said *why*.

## 4. Pitfalls

- **Logs only.** You grep through gigabytes during an outage. Fix: metrics for detection, logs for detail.
- **High-cardinality labels.** Prometheus memory explodes. Fix: bounded label values; IDs go in logs and traces.
- **Dashboards nobody looks at, alerts on everything.** Fix: alert on symptoms users feel (SLOs), dashboards for diagnosis.
- **No correlation IDs.** Signals cannot be joined. Fix: propagate trace context and log `trace_id`.
- **Averages for latency.** They hide the slow tail. Fix: percentiles (p95, p99) from histograms.

## 5. Try It

1. Classify each as RED or USE: (a) HTTP 5xx per second, (b) disk queue length, (c) p99 request duration, (d) connection pool usage percent.
2. Why is `customer_id` a bad metric label but a fine log field?

<details><summary>Answer</summary>
1. (a) RED errors, (b) USE saturation, (c) RED duration, (d) USE utilization.
2. Each distinct label value creates a new time series, so unbounded IDs explode metric storage; logs store each event once, so an ID field costs little.
</details>

## 6. Recall

Q: What are the three main observability signals?
A: Metrics (numeric time series), logs (event records) and traces (the path and timing of one request across services).

Q: What is the difference between monitoring and observability?
A: Monitoring checks known conditions and alerts on them; observability lets you investigate unknown problems by exploring rich, correlated signals.

Q: What are the four golden signals?
A: Latency, traffic, errors and saturation.

Q: What is metric cardinality and why does it matter?
A: The number of unique label combinations; each is a time series, so unbounded labels can overwhelm the metrics system.

@@ 3 | TOPIC | SLIs, SLOs and error budgets | Choosing indicators, setting objectives, computing budgets, and burn-rate alerting | MUST
# SLIs, SLOs and error budgets

## 1. In Simple Words

**Analogy: a train company's punctuality promise.** The company measures the share of trains arriving within five minutes of schedule (indicator), promises 99% of trains will (objective), and so accepts that 1 in 100 may be late (budget). If they've already used most of this month's lateness allowance by the 10th, they postpone track experiments and focus on reliability.

| Trains | Reliability engineering |
|---|---|
| Share of trains within 5 minutes | SLI: service level indicator |
| "99% on time this month" | SLO: service level objective |
| 1% allowed lateness | Error budget |
| Refund promise in the ticket terms | SLA: contract with penalties |
| Allowance used up, freeze experiments | Error budget policy |

An SLO says how reliable a service needs to be, from the user's point of view, and the error budget says how much unreliability you can spend on change and risk.

## 2. How It Works

**SLI** = good events / valid events, measured where users feel it (load balancer or ingress logs or metrics, not CPU). Common SLIs:

| Type | Good event |
|---|---|
| Availability | Request returned a non-5xx response |
| Latency | Request completed faster than a threshold (e.g. 300 ms) |
| Freshness | Data updated within N minutes |
| Correctness | Output matched expected result (for pipelines) |

**SLO** = target for an SLI over a window, often 28 or 30 days rolling. Choose it from user needs and current performance, not "as many nines as possible". Each extra nine costs roughly ten times more.

| SLO | Allowed bad time in 30 days |
|---|---|
| 99% | 7 h 12 min |
| 99.5% | 3 h 36 min |
| 99.9% | 43.2 min |
| 99.95% | 21.6 min |
| 99.99% | 4.32 min |

**SLA** is a contract with consequences (credits). Set SLOs tighter than SLAs so you notice before you pay.

**Error budget policy.** Agree in advance: while budget remains, ship freely; when it is exhausted, prioritize reliability work, slow or freeze risky releases, and hold a review.

**Burn-rate alerting.** Burn rate = actual error rate / allowed error rate. A burn rate of 1 uses exactly the budget over the window; 14.4 uses 2% of a 30-day budget in one hour. The widely used multi-window, multi-burn-rate approach pages when both a long and a short window burn fast (for example 14.4× over 1 h and over 5 min), and opens a ticket for slow burns (for example 1× over 3 days). This catches real problems quickly without paging for short blips.

## 3. Worked Example

ShipIt SLOs, measured at the ingress, over 30 days:
- **Availability:** 99.9% of `POST /orders` and `GET /orders/{id}` requests return non-5xx.
- **Latency:** 99% of those requests complete in under 300 ms.

ShipIt serves about 2,000 requests per minute → 2,000 × 60 × 24 × 30 = **86,400,000** requests per 30 days.
- Availability error budget = 0.1% × 86.4 M = **86,400 failed requests**.
- Allowed error rate = 0.001. If the current error rate is 1.44%, the burn rate = 0.0144 / 0.001 = **14.4**. At that pace, one hour uses 14.4 / 720 hours = 2% of the monthly budget, and the whole budget would be gone in 720 / 14.4 = **50 hours**.

A Prometheus recording rule and a fast-burn alert (the alert condition for the 1 h and 5 min windows):

```yaml
groups:
  - name: shipit-slo
    rules:
      - record: shipit:error_ratio:rate5m
        expr: |
          sum(rate(http_server_requests_seconds_count{service="shipit-api",status=~"5.."}[5m]))
          /
          sum(rate(http_server_requests_seconds_count{service="shipit-api"}[5m]))
      - record: shipit:error_ratio:rate1h
        expr: |
          sum(rate(http_server_requests_seconds_count{service="shipit-api",status=~"5.."}[1h]))
          /
          sum(rate(http_server_requests_seconds_count{service="shipit-api"}[1h]))
      - alert: ShipItErrorBudgetFastBurn
        expr: shipit:error_ratio:rate1h > (14.4 * 0.001) and shipit:error_ratio:rate5m > (14.4 * 0.001)
        labels:
          severity: page
        annotations:
          summary: "ShipIt is burning its 30-day error budget at more than 14.4x"
```

The short window makes the alert stop quickly once the problem is fixed; the long window stops a 2-minute blip from paging anyone. (Here the SLI is measured from ShipIt's own metrics for simplicity; ingress metrics capture failures where ShipIt is down entirely.) Tools such as Sloth or Pyrra generate these rules from a short SLO definition.

## 4. Pitfalls

- **SLIs on internal metrics** (CPU, memory). They don't reflect user pain. Fix: measure requests at the edge.
- **100% targets.** Impossible and freezes all change. Fix: pick a target users actually need.
- **Alerting on every error spike.** Pager fatigue. Fix: burn-rate alerts on SLOs.
- **SLOs no one acts on.** Fix: an agreed error budget policy, reviewed monthly.
- **Too many SLOs.** Fix: two or three per user journey.

## 5. Try It

1. A service has a 99.5% availability SLO over 30 days and 10 million requests. What is the error budget? If 30,000 requests have failed by day 12, how much budget remains?
2. What burn rate exhausts a 30-day budget in exactly 3 days?

<details><summary>Answer</summary>
1. 0.5% × 10,000,000 = 50,000 failed requests. Remaining = 20,000 (40% of budget) with 18 days left, so the team should be cautious.
2. 30 / 3 = 10.
</details>

## 6. Recall

Q: What is the difference between an SLI, an SLO and an SLA?
A: An SLI is a measured ratio of good events; an SLO is the target for it; an SLA is a contract with penalties if a (usually looser) target is missed.

Q: What is an error budget?
A: The amount of unreliability allowed by the SLO (100% minus the target) over the window, which can be spent on releases and experiments.

Q: What is a burn rate?
A: How fast the error budget is being consumed relative to the rate that would use exactly all of it over the SLO window.

Q: Why use multi-window burn-rate alerts?
A: The long window confirms a significant problem and the short window makes the alert fire and clear quickly, which avoids paging for brief blips.

@@ 2 | MODULE | Metrics with Prometheus and Grafana | Prometheus data model and PromQL, instrumenting ShipIt with Micrometer, dashboards and alert routing | MUST
# Metrics with Prometheus and Grafana

Prometheus is the default metrics system for Kubernetes: it discovers targets through the Kubernetes API, scrapes them on a schedule, stores time series locally, and evaluates recording and alerting rules. Grafana visualizes them, and Alertmanager groups, silences and routes alerts to Slack or PagerDuty. The kube-prometheus-stack Helm chart installs all of it with the Prometheus Operator, so scrape targets are declared as `ServiceMonitor` objects next to your app. Three topics: the data model and PromQL, Micrometer instrumentation in Spring Boot, and dashboards with alerting.

@@ 3 | TOPIC | Prometheus and PromQL | Data model, metric types, scraping and service discovery, rate, histograms, and recording rules | MUST
# Prometheus and PromQL

## 1. In Simple Words

**Analogy: a meter reader on a fixed round.** Every 30 seconds the reader visits each house (target), writes down the electricity meter value with the address and floor (labels) in a ledger (time series database). The meter only ever goes up (counter); to know how much power was used per hour, you compare two readings (rate).

| Meter reading | Prometheus |
|---|---|
| Round of houses | Scrape targets discovered from Kubernetes |
| Visiting every 30 s | Scrape interval |
| Address and floor | Labels |
| Ever-increasing meter | Counter |
| Thermometer reading | Gauge |
| Usage per hour from two readings | `rate()` |
| The ledger | Time series database (TSDB) |

Prometheus pulls numbers from your apps on a schedule, stores them with labels, and lets you query them with PromQL.

## 2. How It Works

**A time series** is a metric name plus labels, with timestamped values:
```text
http_server_requests_seconds_count{service="shipit-api", method="POST", uri="/orders", status="201"}  10452
```

**Metric types**

| Type | Behaviour | Example | Query with |
|---|---|---|---|
| Counter | Only increases (resets on restart) | Requests served, errors | `rate()`, `increase()` |
| Gauge | Goes up and down | Heap used, queue size, Pods ready | Directly, `avg_over_time()` |
| Histogram | Counts observations in buckets plus `_sum` and `_count` | Request duration | `histogram_quantile()` |
| Summary | Client-computed quantiles | Legacy latency metrics | Cannot be aggregated across Pods |

**Scraping in Kubernetes.** With the Prometheus Operator, a `ServiceMonitor` selects Services by label and names the port and path to scrape. Prometheus adds target labels such as `namespace`, `pod`, `service` and `job`.

**PromQL essentials**

| Query | Meaning |
|---|---|
| `up{namespace="shipit"}` | 1 if a target was scraped successfully, 0 if not |
| `rate(x_total[5m])` | Per-second rate over 5 minutes, handles counter resets |
| `sum by (status) (rate(...[5m]))` | Aggregate across Pods, keep `status` |
| `histogram_quantile(0.95, sum by (le) (rate(x_bucket[5m])))` | p95 from histogram buckets |
| `increase(x_total[1h])` | Total increase over an hour |
| `a / b` | Ratio, matched on identical labels (use `on()` / `ignoring()` if needed) |
| `max_over_time(g[1h])` | Peak of a gauge |

**Rules of thumb:** always `rate` a counter before `sum`; the range should be at least four scrape intervals; aggregate with `sum by (le)` before `histogram_quantile`.

**Recording rules** precompute expensive queries (as in the SLO topic); **alerting rules** fire when an expression is true for a `for:` duration.

**Long-term storage.** Local Prometheus keeps days to weeks. For months of data and a global view across clusters: Thanos, Grafana Mimir, Cortex, or managed services such as Amazon Managed Service for Prometheus.

## 3. Worked Example

A ServiceMonitor for ShipIt (requires the Prometheus Operator; the `release` label must match the stack's selector, a common default with kube-prometheus-stack, verify for your install):

```yaml
apiVersion: monitoring.coreos.com/v1
kind: ServiceMonitor
metadata:
  name: shipit-api
  namespace: shipit
  labels:
    release: kube-prometheus-stack
spec:
  selector:
    matchLabels:
      app.kubernetes.io/name: shipit-api
  endpoints:
    - port: http
      path: /actuator/prometheus
      interval: 30s
```

Three queries and how to read them:

```text
# 1. Requests per second by status, across all ShipIt Pods
sum by (status) (rate(http_server_requests_seconds_count{service="shipit-api"}[5m]))

# 2. Error ratio
sum(rate(http_server_requests_seconds_count{service="shipit-api", status=~"5.."}[5m]))
/
sum(rate(http_server_requests_seconds_count{service="shipit-api"}[5m]))

# 3. p95 latency of POST /orders
histogram_quantile(0.95,
  sum by (le) (rate(http_server_requests_seconds_bucket{service="shipit-api", uri="/orders", method="POST"}[5m])))
```

Working through query 1 with numbers: if the counter for status 201 went from 10,452 to 13,452 over the last 300 seconds across all Pods, `rate` gives 3,000 / 300 = **10 requests per second**. If one Pod restarted in between (its counter dropped to 0), `rate` detects the reset and adds the post-reset increase instead of producing a negative value. That is why you `rate` per series first and `sum` afterwards; summing raw counters first would hide resets.

For query 3, if buckets show 95% of requests under the `0.25` bucket boundary but not under `0.1`, the p95 is interpolated between 0.1 and 0.25 s, so bucket boundaries determine accuracy.

## 4. Pitfalls

- **`sum` before `rate`.** Counter resets produce wrong spikes. Fix: `sum(rate(x[5m]))`, never `rate(sum(x)[5m])`.
- **Too short a range** (`[30s]` with 30-second scrapes). Gaps and empty results. Fix: at least 4× the scrape interval.
- **Averaging percentiles across Pods.** Mathematically wrong. Fix: aggregate histogram buckets, then compute the quantile.
- **ServiceMonitor not picked up.** Label does not match the Prometheus `serviceMonitorSelector`. Fix: check the selector in the Prometheus resource.
- **Unbounded labels** such as raw URIs with IDs (`/orders/123`). Fix: use URI templates (`/orders/{id}`), which Micrometer does by default for Spring MVC.

## 5. Try It

1. Write a query for the number of ShipIt Pods currently being scraped successfully.
2. A counter increased by 7,200 over 1 hour. What does `rate(x[1h])` return?

<details><summary>Answer</summary>
1. `sum(up{namespace="shipit", service="shipit-api"})`.
2. 7,200 / 3,600 = 2 per second (Prometheus extrapolates slightly at window edges, so the exact value can differ a little).
</details>

## 6. Recall

Q: What are the four Prometheus metric types?
A: Counter (only increases), gauge (up and down), histogram (bucketed observations) and summary (client-side quantiles).

Q: Why must you apply `rate()` before `sum()` on counters?
A: `rate` handles counter resets per series; summing raw counters first hides resets and gives wrong results.

Q: How do you compute a p95 latency across Pods?
A: `histogram_quantile(0.95, sum by (le) (rate(metric_bucket[5m])))`, aggregating buckets before computing the quantile.

Q: What is a ServiceMonitor?
A: A Prometheus Operator resource that tells Prometheus which Services, ports and paths to scrape.

@@ 3 | TOPIC | Instrumenting ShipIt with Actuator and Micrometer | Built-in metrics, common tags, histograms, custom business metrics and exemplars | MUST
# Instrumenting ShipIt with Actuator and Micrometer

## 1. In Simple Words

**Analogy: SLF4J for metrics.** Just as you log through SLF4J without caring whether Logback or Log4j writes the file, you record metrics through Micrometer without caring whether Prometheus, Datadog or CloudWatch stores them. Spring Boot pre-wires the common gauges, like a new car that comes with a speedometer and fuel gauge; you add the special ones, like a "parcels delivered today" counter.

| Car / logging | Micrometer |
|---|---|
| SLF4J facade | Micrometer API (`MeterRegistry`) |
| Logback backend | Registry implementation: `micrometer-registry-prometheus` |
| Factory-fitted gauges | Auto-configured JVM, HTTP, Hikari, Tomcat metrics |
| Custom gauge you install | Your own `Counter`, `Timer`, `Gauge` |
| Sticker with car ID on every gauge | Common tags (`application`, `env`) |

Spring Boot Actuator plus Micrometer give ShipIt hundreds of useful metrics with one dependency, and a clean API for business metrics.

## 2. How It Works

**Dependencies:** `spring-boot-starter-actuator` and `io.micrometer:micrometer-registry-prometheus`. Expose the endpoint with `management.endpoints.web.exposure.include=health,info,prometheus` (Phase 1 config).

**What you get automatically**

| Area | Example metrics |
|---|---|
| HTTP server | `http_server_requests_seconds_count/sum/bucket` with `method`, `uri`, `status`, `outcome`, `exception` |
| JVM | `jvm_memory_used_bytes`, `jvm_gc_pause_seconds`, `jvm_threads_live_threads` |
| Connection pool | `hikaricp_connections_active`, `hikaricp_connections_pending` |
| Web server | `tomcat_threads_busy_threads` |
| Process | `process_cpu_usage`, `process_uptime_seconds` |
| HTTP clients | `http_client_requests_seconds` for `RestClient`/`WebClient` built from Spring's builders |

**Meter types:** `Counter` (`.increment()`), `Timer` (records durations, becomes a histogram with buckets if enabled), `DistributionSummary` (sizes such as order value), `Gauge` (samples a value from an object), `LongTaskTimer` (in-flight long tasks).

**Histograms.** Percentile histograms are off by default for HTTP timers. Enable them per meter name with `management.metrics.distribution.percentiles-histogram.http.server.requests=true`, and optionally set SLO buckets (`management.metrics.distribution.slo.http.server.requests=100ms,300ms,1s`) so the 300 ms SLO boundary is an exact bucket.

**Common tags** go on every meter: `management.metrics.tags.application=shipit-api` and `env` from an environment variable.

**Exemplars.** With tracing enabled, Micrometer can attach a trace ID to histogram samples, so Grafana can jump from a latency spike to an example trace (requires Prometheus exemplar storage; verify current support).

**Observation API.** Spring Boot 3 uses Micrometer's `Observation` so one instrumentation produces both a metric and a trace span (`@Observed` or `ObservationRegistry`).

## 3. Worked Example

`application.yaml` additions:

```yaml
management:
  metrics:
    tags:
      application: shipit-api
      env: ${SHIPIT_ENV:local}
    distribution:
      percentiles-histogram:
        http.server.requests: true
      slo:
        http.server.requests: 100ms,300ms,1s
```

A business metric: orders created, by payment method, and order value:

```java
@Service
class OrderService {

    private final OrderRepository orders;
    private final MeterRegistry registry;
    private final DistributionSummary orderValue;

    OrderService(OrderRepository orders, MeterRegistry registry) {
        this.orders = orders;
        this.registry = registry;
        this.orderValue = DistributionSummary.builder("shipit.order.value")
                .baseUnit("cents")
                .description("Value of created orders")
                .register(registry);
    }

    Order create(CreateOrder cmd) {
        Order saved = orders.save(Order.from(cmd));
        registry.counter("shipit.orders.created", "payment_method", cmd.paymentMethod().name()).increment();
        orderValue.record(saved.getAmountCents());
        return saved;
    }
}
```

After three card orders and one PayPal order of 2,500, 1,000, 4,000 and 500 cents, `/actuator/prometheus` shows (other lines omitted):

```text
shipit_orders_created_total{application="shipit-api",env="local",payment_method="CARD"} 3.0
shipit_orders_created_total{application="shipit-api",env="local",payment_method="PAYPAL"} 1.0
shipit_order_value_cents_count{application="shipit-api",env="local"} 4
shipit_order_value_cents_sum{application="shipit-api",env="local"} 8000.0
```

Micrometer converts dots to underscores, adds `_total` to counters and the base unit to the summary name. The average order value is `sum / count` = 8000 / 4 = **2,000 cents**; in PromQL, `rate(..._sum[1h]) / rate(..._count[1h])`. `payment_method` is a bounded enum, so it is a safe label; a customer ID would not be.

## 4. Pitfalls

- **Endpoint not exposed** or blocked by Spring Security. Prometheus shows the target as down. Fix: expose `prometheus` and allow it (ideally on a separate management port not reachable from the internet).
- **No histogram buckets.** You cannot compute p95 across Pods. Fix: enable percentiles-histogram for key timers.
- **Unbounded tag values** (user IDs, raw paths, exception messages). Fix: enums and templates only.
- **Registering meters per request** with `Timer.builder(...).register()` inside hot paths with changing names. Fix: names are constant; only bounded tags vary.
- **Exposing actuator publicly.** `env`, `heapdump` and others leak secrets. Fix: expose only what is needed, and protect the management port.

## 5. Try It

1. Add a `Timer` named `shipit.payment.authorize` around the payment call, tagged with `outcome` (`success` or `failure`). Which Prometheus metrics appear?
2. Why configure an SLO bucket at exactly 300 ms?

<details><summary>Answer</summary>
1. `shipit_payment_authorize_seconds_count`, `_sum` and `_max` per `outcome` (plus `_bucket` series if a histogram is enabled for it).
2. So the share of requests under 300 ms can be read exactly from the `le="0.3"` bucket instead of being interpolated, which makes the latency SLI precise.
</details>

## 6. Recall

Q: What role does Micrometer play in a Spring Boot app?
A: It is a vendor-neutral metrics facade; the app records meters through it and a registry exports them to Prometheus or another backend.

Q: Which dependency exposes `/actuator/prometheus`?
A: `micrometer-registry-prometheus`, together with Actuator and the endpoint included in `management.endpoints.web.exposure.include`.

Q: How do you enable latency histograms for HTTP requests in Spring Boot?
A: Set `management.metrics.distribution.percentiles-histogram.http.server.requests=true` (optionally with SLO buckets).

Q: Why should metric tags be bounded?
A: Every distinct tag value creates a new time series, so unbounded values overload the metrics backend.

@@ 3 | TOPIC | Grafana dashboards and alerting | Dashboard design, Alertmanager routing, grouping, silences, runbooks and on-call hygiene | SHOULD
# Grafana dashboards and alerting

## 1. In Simple Words

**Analogy: a hospital ward's monitors and nurse call system.** Monitors by each bed show trends for doctors doing rounds (dashboards). Only specific conditions trigger the nurse call (alerts), routed to the right nurse on shift (routing), grouped so ten beeps from one patient arrive as one call (grouping), and muted while a procedure is underway (silences). Each alarm has a laminated card saying what to do (runbook).

| Hospital | Observability |
|---|---|
| Bedside monitors | Grafana dashboards |
| Nurse call conditions | Prometheus alerting rules |
| Switchboard routing to the nurse on shift | Alertmanager routes and receivers |
| Ten beeps as one call | Grouping |
| Muting during a procedure | Silences and inhibition |
| Laminated card | Runbook link in the alert |

Dashboards help humans investigate; alerts interrupt humans, so they must be rare, urgent and actionable.

## 2. How It Works

**Dashboard design**
- One **service overview** per service: RED panels (rate, errors, p50/p95/p99 latency), SLO and remaining error budget, saturation (CPU, memory, connection pool, JVM heap), and deploy markers (annotations) so you see whether a change preceded a problem.
- **Template variables** (`namespace`, `pod`, `env`) instead of copies of dashboards.
- Top-down layout: user-facing health at the top, internals below.
- Dashboards as code: JSON in Git, provisioned via ConfigMaps (the Grafana sidecar in kube-prometheus-stack) or the Grafana Terraform provider.

**Alertmanager**

| Feature | Purpose |
|---|---|
| Route tree | Match labels (`severity`, `team`) to receivers |
| Receivers | Slack, PagerDuty, Opsgenie, email, webhooks |
| `group_by`, `group_wait`, `group_interval` | Batch related alerts into one notification |
| `repeat_interval` | How often to remind for unresolved alerts |
| Inhibition | Suppress dependent alerts (e.g. Pod alerts when the whole cluster is down) |
| Silences | Mute alerts temporarily during maintenance |

**Severity levels:** `page` (wake someone: user impact now or soon, such as fast SLO burn), `ticket` (handle in working hours: slow burn, disk filling in days), and dashboards only for everything else.

**Alert quality checklist:** symptom-based, linked to a runbook, owned by a team, tested (fires in a drill), reviewed after every page ("was this useful?").

## 3. Worked Example

Alertmanager configuration for ShipIt's team (receivers' secrets come from mounted files or Secrets):

```yaml
route:
  receiver: shipit-slack
  group_by: ["alertname", "namespace"]
  group_wait: 30s
  group_interval: 5m
  repeat_interval: 4h
  routes:
    - matchers:
        - severity="page"
        - namespace=~"shipit.*"
      receiver: shipit-pagerduty
      continue: true
    - matchers:
        - namespace=~"shipit.*"
      receiver: shipit-slack
receivers:
  - name: shipit-pagerduty
    pagerduty_configs:
      - routing_key_file: /etc/alertmanager/secrets/pagerduty-key
  - name: shipit-slack
    slack_configs:
      - api_url_file: /etc/alertmanager/secrets/slack-webhook
        channel: "#shipit-alerts"
        send_resolved: true
inhibit_rules:
  - source_matchers:
      - alertname="ShipItErrorBudgetFastBurn"
    target_matchers:
      - alertname="ShipItHighLatency"
    equal: ["namespace"]
```

How it behaves during an outage:
1. `ShipItErrorBudgetFastBurn` (severity `page`) fires. After `group_wait` 30 s, PagerDuty pages the on-call engineer; `continue: true` lets it also reach Slack.
2. `ShipItHighLatency` fires a minute later for the same namespace but is inhibited, because the fast-burn alert already explains the situation.
3. Nothing repeats for 4 hours unless resolved; on resolution Slack gets a "resolved" message.
4. During a planned database upgrade, the team adds a 30-minute silence matching `namespace="shipit"` with a comment and owner.

The alert's `annotations.runbook_url` links to `docs/runbook.md#error-budget-fast-burn` (Phase 11), so the engineer opening the page knows the first three checks to make.

## 4. Pitfalls

- **Alerting on causes** (CPU 80%, one Pod restarted). Pages with no user impact. Fix: page on symptoms (SLO burn), ticket on causes.
- **No runbook.** The on-call engineer guesses at 3 a.m. Fix: every paging alert links to a runbook.
- **Noisy alerts left alone.** People mute the channel. Fix: review every page weekly; delete or tune useless alerts.
- **Dashboards built by hand in the UI.** Lost on reinstall, no review. Fix: dashboards as code.
- **Silences with no expiry or owner.** Real problems are hidden later. Fix: short silences with comments.

## 5. Try It

1. Build a ShipIt overview dashboard with four rows: SLO and budget, RED, saturation, deploy annotations. Which PromQL query shows remaining error budget for the 30-day availability SLO?
2. Why use `group_by: [alertname, namespace]` instead of grouping by `pod`?

<details><summary>Answer</summary>
1. For example `1 - ((1 - avg_over_time(shipit:availability:ratio_rate5m[30d])) / 0.001)`, where the recording rule is the good-request ratio; 1 means a full budget, 0 means exhausted. Tools like Sloth generate such rules.
2. One incident affecting six Pods should produce one notification, not six; grouping by Pod splits it.
</details>

## 6. Recall

Q: What does Alertmanager do?
A: It receives alerts from Prometheus and groups, deduplicates, inhibits, silences and routes them to receivers such as PagerDuty or Slack.

Q: What should page a human versus create a ticket?
A: Page for current or imminent user impact such as fast SLO burn; ticket for slow-burning issues that can wait for working hours.

Q: What is alert inhibition?
A: Suppressing alerts that are explained by another firing alert, such as latency alerts during a known outage alert.

Q: What makes an alert actionable?
A: It reflects a real symptom, has an owner and a runbook, and requires a human response.

@@ 2 | MODULE | Logs and traces | Structured logging and aggregation, and distributed tracing with OpenTelemetry | MUST
# Logs and traces

Metrics tell you that ShipIt is slow; logs and traces tell you which requests, where and why. This section makes ShipIt's logs structured JSON on stdout with trace IDs, ships them with an agent to a log store (Loki in this plan, with OpenSearch and CloudWatch as alternatives), and then adds distributed tracing with OpenTelemetry: context propagation across ShipIt, Postgres and the Node.js notifier, the Collector as a pipeline, and sampling strategies that keep costs sane.

@@ 3 | TOPIC | Structured logging and log aggregation | JSON logs to stdout, levels, correlation IDs, Fluent Bit, Loki and LogQL, retention and PII | MUST
# Structured logging and log aggregation

## 1. In Simple Words

**Analogy: a library catalogue versus a pile of handwritten notes.** A pile of notes contains the information, but finding all notes about one topic means reading everything. Catalogue cards with fixed fields (author, subject, date) let you find exactly what you want in seconds.

| Library | Logging |
|---|---|
| Handwritten notes | Free-text log lines |
| Catalogue card fields | JSON fields: `level`, `logger`, `trace_id`, `order_id` |
| Collecting notes from every branch | Log agent on each node (Fluent Bit, Vector, Promtail-style agents) |
| Central catalogue | Log store: Loki, OpenSearch, CloudWatch Logs |
| Searching by subject | LogQL or query DSL filters |
| Throwing out old notes | Retention policy |

Write logs as structured events to stdout; let the platform collect, index and expire them.

## 2. How It Works

**The Kubernetes log path:** the app writes to stdout and stderr → the container runtime writes files under `/var/log/pods/` on the node → a DaemonSet agent tails them, adds Kubernetes metadata (namespace, pod, container, labels) → ships to the store. `kubectl logs` reads the node files directly and only works for live or recently terminated containers.

**Structured logging.** JSON with consistent field names. Spring Boot 3.4+ supports structured logging natively (`logging.structured.format.console=ecs` or `logstash`; verify current version); older apps use the Logstash Logback encoder.

**Levels:** ERROR (needs attention), WARN (unexpected but handled), INFO (business events, start-up, one line per request at most), DEBUG (off in production, switch on per logger when investigating).

**Correlation.** Include `trace_id` and `span_id` (Micrometer Tracing puts them in the MDC automatically) and business IDs like `order_id` as fields. This links logs to traces and lets you follow one order.

**Log stores compared**

| Store | Indexing | Cost profile | Query |
|---|---|---|---|
| Loki | Indexes only labels; content stored compressed in object storage | Cheap at volume | LogQL |
| Elasticsearch / OpenSearch | Full-text index of every field | Powerful, more expensive | Lucene / query DSL |
| CloudWatch Logs | Managed | Pay per GB ingested and stored | Logs Insights |

**Loki labels** must be low-cardinality (namespace, app, level); everything else is filtered at query time from JSON fields.

**PII and secrets.** Never log passwords, tokens, full card numbers, or more personal data than needed. Mask at the source (log patterns, custom serializers) and set retention to what you need (for example 14–30 days hot, longer in cheap storage for audit).

## 3. Worked Example

ShipIt configuration for JSON logs on the console:

```yaml
logging:
  structured:
    format:
      console: ecs
  level:
    root: INFO
    com.shipit: INFO
```

Logging an order event with a field instead of string concatenation (SLF4J 2 fluent API):

```java
log.atInfo()
   .setMessage("order created")
   .addKeyValue("order_id", saved.getId())
   .addKeyValue("amount_cents", saved.getAmountCents())
   .log();
```

A resulting line (shortened):

```json
{"@timestamp":"2026-11-30T10:15:02.114Z","log.level":"INFO","message":"order created","service.name":"shipit-api","trace.id":"4bf92f3577b34da6a3ce929d0e0e4736","span.id":"00f067aa0ba902b7","order_id":"5f1c7a2e-1f0b-4d8e-9a77-2a3a6c1d9e10","amount_cents":2500}
```

Querying in Grafana with LogQL:

```text
{namespace="shipit", app="shipit-api"} | json | log_level="ERROR"
{namespace="shipit"} | json | trace_id="4bf92f3577b34da6a3ce929d0e0e4736"
sum by (log_level) (count_over_time({namespace="shipit"} | json [5m]))
```

The first finds errors, the second follows one request across ShipIt and the notifier (if both log the same trace ID field name), and the third turns logs into a metric of lines per level. The `| json` stage flattens nested keys with underscores, so `log.level` becomes `log_level` and `trace.id` becomes `trace_id`. Field names in your output depend on the chosen format (ECS uses dotted names; check yours before writing queries).

## 4. Pitfalls

- **Logging to files inside containers.** Lost on restart, invisible to agents. Fix: stdout.
- **Multi-line stack traces split into many entries.** Fix: JSON logs keep the stack trace in one field.
- **High-cardinality Loki labels** (pod name is acceptable, request IDs are not). Fix: keep IDs in the log body.
- **DEBUG in production by default.** Huge cost and noise. Fix: INFO, with dynamic per-logger level changes (Actuator `loggers` endpoint, protected).
- **Logging PII and secrets.** Legal and security risk. Fix: masking, reviews, scanners in CI.

## 5. Try It

1. Configure ShipIt to log JSON, run it in kind, and query `{namespace="shipit"} | json | level="WARN"` style filters in Grafana's Explore view. Adjust field names to what your format emits.
2. Why does Loki store log content cheaply compared with Elasticsearch?

<details><summary>Answer</summary>
1. The exact field (`log_level`, `level`) depends on the JSON format; look at one raw line first.
2. Loki indexes only a small set of labels and keeps the log text compressed in object storage, scanning it at query time; Elasticsearch builds a full-text index of every field.
</details>

## 6. Recall

Q: Where should a containerized app write its logs?
A: To stdout and stderr, from where the runtime and a node agent collect them.

Q: Why use structured (JSON) logs?
A: Fields can be filtered and aggregated reliably, and correlation IDs like `trace_id` can be queried directly.

Q: How do logs get from a Pod to a central store in Kubernetes?
A: The runtime writes container output to node log files, and a DaemonSet agent tails them, adds metadata and ships them.

Q: What must never appear in logs?
A: Secrets such as passwords and tokens, and unnecessary personal data; mask at the source.

@@ 3 | TOPIC | Distributed tracing with OpenTelemetry | Spans and context propagation, the OTel Java agent and Micrometer Tracing, the Collector, sampling and backends | MUST
# Distributed tracing with OpenTelemetry

## 1. In Simple Words

**Analogy: a parcel with a tracking number.** A parcel passes through a depot, a sorting centre, a lorry and a local van. Each stage scans the same tracking number and records arrival and departure times. Afterwards you see the whole journey and which stage caused the delay.

| Parcel tracking | Tracing |
|---|---|
| Tracking number | Trace ID |
| One stage's scan in and out | Span (start time, duration, attributes) |
| "Came from the sorting centre" | Parent span ID |
| Label passed to the next carrier | Context propagation (`traceparent` header) |
| Central tracking website | Tracing backend (Tempo, Jaeger, X-Ray) |
| Only tracking some parcels in detail | Sampling |

A trace is the tree of spans for one request across services. OpenTelemetry (OTel) is the vendor-neutral standard for producing and shipping them.

## 2. How It Works

**Data model.** A **trace** has a 16-byte trace ID. Each **span** has a span ID, parent span ID, name, start and end time, status, and attributes (`http.request.method`, `db.system`, `order_id`). Span kinds: server, client, internal, producer, consumer.

**Context propagation.** The W3C Trace Context header carries IDs between services:
```text
traceparent: 00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01
             version-trace id-parent span id-flags (01 = sampled)
```
Instrumented HTTP clients add it; servers read it and continue the trace. Messaging systems carry it in message headers.

**OpenTelemetry pieces**

| Piece | Role |
|---|---|
| API and SDK | Create spans, metrics and logs in code |
| Auto-instrumentation | Java agent (`-javaagent:opentelemetry-javaagent.jar`), Node.js auto-instrumentations: spans for HTTP, JDBC, Kafka without code changes |
| OTLP | Wire protocol to send telemetry (gRPC 4317, HTTP 4318) |
| Collector | Receives, processes (batching, attribute filtering, tail sampling) and exports to one or more backends |
| Semantic conventions | Standard attribute names |

**Two options for Spring Boot:** the OTel Java agent (broadest automatic coverage), or Micrometer Tracing with the OTel bridge (`micrometer-tracing-bridge-otel` plus an OTLP exporter), which builds on Spring's Observation API. Spring Boot 4 adds a dedicated OpenTelemetry starter (verify current version). Pick one per service to avoid duplicate spans.

**Sampling**

| Strategy | Where decided | Pros | Cons |
|---|---|---|---|
| Head-based (e.g. 10% ratio, parent-based) | At the first service | Cheap, simple | Might drop the one interesting slow request |
| Tail-based | In the Collector after the trace completes | Keep all errors and slow traces, sample the rest | Collector must buffer whole traces; more resources |

**Deployment in Kubernetes:** apps send OTLP to a Collector (a DaemonSet agent per node and/or a central gateway Deployment); the Collector exports to Tempo, Jaeger, X-Ray or a vendor. The OpenTelemetry Operator can inject auto-instrumentation into Pods via an annotation.

## 3. Worked Example

ShipIt with the OTel Java agent added through environment variables in the Deployment (the agent JAR is copied into the image at `/otel/opentelemetry-javaagent.jar`):

```yaml
env:
  - name: JAVA_TOOL_OPTIONS
    value: "-XX:MaxRAMPercentage=75.0 -javaagent:/otel/opentelemetry-javaagent.jar"
  - name: OTEL_SERVICE_NAME
    value: shipit-api
  - name: OTEL_EXPORTER_OTLP_ENDPOINT
    value: http://otel-collector.observability:4318
  - name: OTEL_EXPORTER_OTLP_PROTOCOL
    value: http/protobuf
  - name: OTEL_TRACES_SAMPLER
    value: parentbased_traceidratio
  - name: OTEL_TRACES_SAMPLER_ARG
    value: "0.2"
  - name: OTEL_RESOURCE_ATTRIBUTES
    value: deployment.environment=prod,service.version=1.4.0
```

A Collector pipeline that keeps every error and every slow trace, and 10% of the rest:

```yaml
receivers:
  otlp:
    protocols:
      grpc: {}
      http: {}
processors:
  batch: {}
  tail_sampling:
    decision_wait: 10s
    policies:
      - name: errors
        type: status_code
        status_code:
          status_codes: [ERROR]
      - name: slow
        type: latency
        latency:
          threshold_ms: 500
      - name: baseline
        type: probabilistic
        probabilistic:
          sampling_percentage: 10
exporters:
  otlp/tempo:
    endpoint: tempo.observability:4317
    tls:
      insecure: true
service:
  pipelines:
    traces:
      receivers: [otlp]
      processors: [tail_sampling, batch]
      exporters: [otlp/tempo]
```

A trace for `POST /orders` then looks like:

```text
POST /orders                    shipit-api       412 ms
├─ SELECT customers             shipit-api (JDBC) 8 ms
├─ INSERT orders                shipit-api (JDBC) 11 ms
└─ POST /notifications          shipit-api client 380 ms
   └─ POST /notifications       shipit-notifier   376 ms
      └─ smtp send              shipit-notifier   360 ms
```

The waterfall shows that sending email synchronously costs 360 ms of the 412 ms. The fix is architectural: publish an event and send email asynchronously. Note the two samplers interact: the app keeps 20% (head sampling), and the Collector's tail policies choose among those. The `tail_sampling` processor is in the Collector "contrib" distribution, and policy syntax can change between versions (verify current version).

## 4. Pitfalls

- **Broken propagation.** Each service shows its own disconnected trace. Fix: instrumented HTTP clients and message headers; check proxies do not strip `traceparent`.
- **Two instrumentations at once** (agent plus Micrometer bridge). Duplicate spans. Fix: choose one.
- **100% sampling at high traffic.** Huge cost. Fix: head sampling with a ratio, tail sampling for errors and slow requests.
- **Unbounded or sensitive attributes** (full SQL with values, request bodies). Fix: semantic conventions and attribute filtering in the Collector.
- **Apps exporting directly to vendors.** Lock-in and config scattered everywhere. Fix: send to a Collector, export from there.

## 5. Try It

1. Decode `traceparent: 00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-00`. Is this request sampled?
2. Why can tail-based sampling keep all slow traces while head-based sampling cannot?

<details><summary>Answer</summary>
1. Version 00, trace ID `0af7651916cd43dd8448eb211c80319c`, parent span `b7ad6b7169203331`, flags `00`: not sampled.
2. Head sampling decides at the first span before the request's duration is known; tail sampling decides after the whole trace has finished, when duration and errors are known.
</details>

## 6. Recall

Q: What is a span?
A: One timed operation in a trace, with a name, start and end time, attributes, status and a parent span ID.

Q: How is trace context passed between services?
A: In headers such as W3C `traceparent`, which carries the trace ID, parent span ID and sampling flag.

Q: What does the OpenTelemetry Collector do?
A: It receives telemetry over OTLP and other protocols, processes it (batching, filtering, sampling) and exports it to one or more backends.

Q: What is the difference between head-based and tail-based sampling?
A: Head-based sampling decides at the start of a trace; tail-based sampling decides after the trace completes, so it can keep errors and slow requests.
