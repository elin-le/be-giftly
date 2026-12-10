# Load Testing

The k6 growth scenario in `scripts/k6/growth-scenario.js` exercises only the public, read-only product and category APIs. Each virtual user requests the product list, requests categories once every five iterations, then waits two seconds. It does not create accounts, mutate data, or place orders.

## Run

Start the target application first. On macOS with Docker Desktop, the default URL `http://host.docker.internal:8080` reaches an application running on the host. Pull the k6 image and run one level at a time; review the summary before increasing the load:

```sh
docker pull grafana/k6:latest
docker run --rm -v "$PWD/scripts/k6:/scripts:ro" grafana/k6:latest run -e TARGET_VUS=50 /scripts/growth-scenario.js
docker run --rm -v "$PWD/scripts/k6:/scripts:ro" grafana/k6:latest run -e TARGET_VUS=100 /scripts/growth-scenario.js
docker run --rm -v "$PWD/scripts/k6:/scripts:ro" grafana/k6:latest run -e TARGET_VUS=300 /scripts/growth-scenario.js
docker run --rm -v "$PWD/scripts/k6:/scripts:ro" grafana/k6:latest run -e TARGET_VUS=500 /scripts/growth-scenario.js
```

Each standard run ramps up over 15 seconds, holds the target for 30 seconds, and ramps down over 15 seconds. The script enforces at least 99% successful checks and less than 1% failed HTTP requests. Do not run these levels as an unchecked loop. Although the script accepts up to 500 VUs, only try 500 after lower levels remain stable and the local environment is monitored.

For a different host or a short smoke test, set `BASE_URL`, `TARGET_VUS`, `RAMP_DURATION`, and `HOLD_DURATION` using k6's `-e NAME=value` options. `TARGET_VUS` is limited to 500.

## Results recorded on 2026-12-08

Each standard run used k6 v2.4.0, ramped for 15 seconds, held for 30 seconds, and ramped down for 15 seconds. The host was macOS with 10 CPU cores and 24 GiB RAM; both builds used the development PostgreSQL 16 container. Metrics aggregate product and category requests. These are one run per level, not statistical averages.

| Build | Peak VUs | Requests/s | Average | p95 | p99 | Error rate |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Before batching | 50 | 22.06 | 66.87 ms | 111.24 ms | — | 0% |
| Before batching | 100 | 43.79 | 54.68 ms | 123.83 ms | — | 0% |
| Before batching | 300 | 108.77 | 440.26 ms | 969.82 ms | — | 0% |
| Before batching | 500 | 118.14 | 1.59 s | 2.57 s | 2.61 s | 0% |
| Batched reads | 100 | 44.56 | 25.61 ms | 56.96 ms | 88.23 ms | 0% |
| Batched reads | 300 | 135.57 | 17.92 ms | 43.20 ms | 69.80 ms | 0% |
| Batched reads | 500 | 221.64 | 41.19 ms | 172.58 ms | 300.60 ms | 0% |

All runs passed the scenario thresholds and completed all HTTP checks. At 500 VUs, the new run's throughput was about 1.88x the earlier 118.14 req/s result and p95 was about 14.9x lower. This is encouraging evidence for the batched catalog reads, not a rigorous causal benchmark: each point was run once, the old app remained idle on port 8080 while the new build ran on 8081, and the host/database were shared.

### Product-list query plan

Ran read-only `EXPLAIN (ANALYZE, BUFFERS)` for the `ProductRepository.searchProductsCursor` default-filter query (`LIMIT 21`) against the local database's 100 product rows. PostgreSQL used a sequential scan and top-N heapsort: 13 shared buffer hits, 0.069 ms execution time, and 0.164 ms planning time. This small-dataset result does not establish performance at production scale; it did not justify adding an index for this query without a larger representative dataset.

### Resource samples during the batched-build runs

System/JVM/PostgreSQL values were sampled about every four seconds during each ~60-second run; the table gives observed peaks, not continuous telemetry. JVM CPU can exceed 100% because the process uses more than one core. DB connection counts include both local application instances.

| Peak VUs | Giftly JVM CPU | Giftly RSS | PostgreSQL CPU | PostgreSQL memory | Active DB connections (peak / total) | Host CPU idle (minimum sample) |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 100 | 30.7% | 470 MiB | 24.9% | 90 MiB | 2 / 21 | 29.8% |
| 300 | 73.5% | 469 MiB | 59.4% | 91 MiB | 2 / 21 | 34.5% |
| 500 | 153.0% | 467 MiB | 118.9% | 90 MiB | 2 / 21 | 13.9% |

At 500 VUs the host had a sampled minimum of 13.9% idle CPU; the JVM and PostgreSQL reached 153% and 118.9% CPU respectively, while response p95 remained 172.58 ms. CPU is the next capacity limit to investigate. The PostgreSQL connection ceiling was 100, well above the observed two active connections (21 total, including both app instances). `/actuator/health` remains protected (401), so these measurements use host process/container and `pg_stat_activity` sampling rather than application metrics.

## Scope and interpretation

This read-only workload repeatedly exercises two APIs; it is not a real-user model, purchase journey, or production-capacity guarantee. The p95 improvement supports keeping the N+1/batch-fetch optimization, but repeat the tests in an isolated environment and use multiple runs before attributing the entire gain to code changes. CPU/RAM samples are discrete, and the connection count is shared across instances. Add endpoint-specific latency, JVM/connection-pool telemetry, representative larger data, mixed purchase/concurrency tests, and query plans before claiming overall scalability. Do not run load tests against production or a database containing data that must be preserved.