# Order Processing Observability Demo

A small, runnable Spring Boot project for learning how logs, metrics, and distributed traces fit together across two services.

## What is included

- `order-service` on port 8081 accepts an order and calls Payment Service.
- `payment-service` on port 8082 simulates a one second payment operation.
- Prometheus scrapes both services' Actuator metrics.
- Grafana Alloy reads Docker container logs and sends them to Loki.
- Zipkin stores the distributed traces.
- Grafana starts with Prometheus and Loki data sources plus a prebuilt dashboard.

The Docker images are pinned so the class setup is repeatable. Spring Boot is pinned to 3.5.16 and both applications use Java 21.

## Requirements

- Docker Desktop with Docker Compose v2, using Linux containers.
- About 4 GB of free memory for the full stack.

You do not need Java or Maven installed when you use Docker Compose. The Dockerfiles build both applications with Maven.

## Start everything

From this folder, run:

```bash
docker compose -f observability/docker-compose.yml up --build -d
```

The first start downloads images and builds the services, so it can take several minutes. Follow startup with:

```bash
docker compose -f observability/docker-compose.yml ps
docker compose -f observability/docker-compose.yml logs -f order-service payment-service
```

## Place an order

In PowerShell:

```powershell
Invoke-RestMethod -Method Post `
  -Uri http://localhost:8081/orders `
  -ContentType 'application/json' `
  -Body '{"product":"Laptop","quantity":2}'
```

On macOS, Linux, or Git Bash:

```bash
curl -i -X POST http://localhost:8081/orders \
  -H 'Content-Type: application/json' \
  -d '{"product":"Laptop","quantity":2}'
```

The response includes an order ID and a successful payment status. A successful call takes about one second because Payment Service includes a visible simulated delay.

### Exercise a failure

Send an order for the reserved product `FAIL`:

```powershell
Invoke-RestMethod -Method Post `
  -Uri http://localhost:8081/orders `
  -ContentType 'application/json' `
  -Body '{"product":"FAIL","quantity":1}'
```

Payment Service responds with HTTP 422 and Order Service returns HTTP 502. This generates error logs, error metrics, and a failed trace for exploration.

## Explore observability

| Tool | URL | What to inspect |
| --- | --- | --- |
| Grafana | [http://localhost:3000](http://localhost:3000) | Login `admin` / `admin`; open the provisioned **Order Processing Observability** dashboard or Explore. |
| Prometheus | [http://localhost:9090](http://localhost:9090) | Check **Status → Targets** and run PromQL queries. |
| Zipkin | [http://localhost:9411](http://localhost:9411) | Click **Run Query**, open a trace, and inspect the Order and Payment spans. |
| Order Service health | [http://localhost:8081/actuator/health](http://localhost:8081/actuator/health) | Verify the service is ready. |
| Payment Service health | [http://localhost:8082/actuator/health](http://localhost:8082/actuator/health) | Verify the service is ready. |

Grafana is provisioned with these data sources:

- Prometheus: `http://prometheus:9090`
- Loki: `http://loki:3100`

Example LogQL in Grafana Explore:

```logql
{service_name="order-service"}
{service_name="payment-service"} |= "Payment"
{service_name=~"order-service|payment-service"} |= "ERROR"
```

Example PromQL:

```promql
sum by (application) (rate(http_server_requests_seconds_count[1m]))
sum by (application) (rate(http_server_requests_seconds_sum[1m]))
  / sum by (application) (rate(http_server_requests_seconds_count[1m]))
sum by (application) (jvm_memory_used_bytes{area="heap"})
```

Make a few requests first; rate queries need samples over time before they show useful values.

## Stop the stack

```bash
docker compose -f observability/docker-compose.yml down
```

To also remove locally stored Prometheus and Loki data:

```bash
docker compose -f observability/docker-compose.yml down -v
```

## Run services from Maven instead

If you prefer to run the applications on your host, start only the observability stack:

```bash
docker compose -f observability/docker-compose.yml up -d loki alloy prometheus zipkin grafana
```

For Maven mode, edit the Prometheus service in `observability/docker-compose.yml` to mount `./prometheus-host.yml` at `/etc/prometheus/prometheus.yml` instead of `./prometheus.yml`, then recreate Prometheus with `docker compose -f observability/docker-compose.yml up -d --force-recreate prometheus`. This config scrapes `host.docker.internal:8081` and `host.docker.internal:8082`.

In separate terminals, run each service from its folder. Set `LOGGING_FILE_NAME` so Alloy can collect Maven logs from the shared `logs` folder:

```powershell
# In order-service, then in a separate terminal in payment-service:
$env:LOGGING_FILE_NAME = "../logs/order-service.log"
mvn spring-boot:run
```

Use `../logs/payment-service.log` in the payment-service terminal. The default payment URL and Zipkin URL already point to host ports. On macOS or Linux, use `export LOGGING_FILE_NAME=../logs/order-service.log` before starting each service. Docker Compose mode remains the simplest way to run the full demo.

## Project layout

```text
ObservabilityDemo/
├── order-service/
├── payment-service/
└── observability/
    ├── docker-compose.yml
    ├── alloy.alloy
    ├── loki-config.yml
    ├── prometheus.yml
    └── grafana/
        ├── dashboards/
        └── provisioning/
```

This is a local teaching demo, not a production deployment. It uses in-memory/default single-node storage, exposes dashboards without TLS, and gives Grafana its default demo credentials. Do not expose it to an untrusted network.
