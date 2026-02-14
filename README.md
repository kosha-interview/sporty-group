# Sporty Groups - Kafka + RocketMQ Home Assignment

## System overview

The project consists of a few modules and infrastructure(kafka+rocketMq)
The whole system defined in docker-compose.yaml

There is a module generator which is generates and sends bets and sports event outcomes instead of manual input and it configured to run
when current docker-compose.yaml started thus you can look ath the system executuion without any additional action.
To see the system execution just open Grafana's dashboard at http://localhost:3000/d/sporty-business-metrics/sporty-business-metrics (details of the panels are below)

If you wish to run the system withput automatic generation then just set following property of container generator as next:

generator:
  environment:
    ENABLED: false

## Run the system:

```bash
cd docker
docker compose up --build -d --wait --wait-timeout 120
```
after run the command above look at the console output and wait for the last line will be  "Container sporty-grafana Healthy" and then open the Grafana.

## Stop the system
NOTE: The system storage is not persisted so after restart all info will be cleared

```bash
cd docker
docker compose down
```

## Send manual input

The comand below will register 10 bets for event with ID = 9401 and four bets ar winners:

```bash
curl -sS -X POST http://localhost:8082/api/bets \
  -H 'Content-Type: application/json' \
  -d '[
{"userId":3001,"eventId":9401,"eventMarketId":1,"eventWinnerId":101,"betAmount":10.00},
{"userId":3002,"eventId":9401,"eventMarketId":1,"eventWinnerId":101,"betAmount":11.00},
{"userId":3003,"eventId":9401,"eventMarketId":1,"eventWinnerId":101,"betAmount":12.00},
{"userId":3004,"eventId":9401,"eventMarketId":1,"eventWinnerId":101,"betAmount":13.00},
{"userId":3005,"eventId":9401,"eventMarketId":1,"eventWinnerId":102,"betAmount":14.00},
{"userId":3006,"eventId":9401,"eventMarketId":1,"eventWinnerId":102,"betAmount":15.00},
{"userId":3007,"eventId":9401,"eventMarketId":1,"eventWinnerId":102,"betAmount":16.00},
{"userId":3008,"eventId":9401,"eventMarketId":1,"eventWinnerId":102,"betAmount":17.00},
{"userId":3009,"eventId":9401,"eventMarketId":1,"eventWinnerId":102,"betAmount":18.00},
{"userId":3010,"eventId":9401,"eventMarketId":1,"eventWinnerId":102,"betAmount":19.00}
]'

```
The next command sends event outcome:

```bash
curl -sS -X POST http://localhost:8081/api/event-outcomes \
  -H 'Content-Type: application/json' \
  -d '{"eventId":9401,"eventName":"Manual event 9401","eventWinnerId":101}'
```

## Services

- `ingestion` (`8081`) receives event outcomes via REST (`POST /api/event-outcomes`), validates input, and publishes event outcome messages to Kafka topic `event-outcomes`.
- `matcher` (`8082`) accepts bet batches via REST (`POST /api/bets`), stores bets in H2, consumes event outcomes from Kafka, matches unsettled bets, and sends settlement messages to RocketMQ topic `bet-settlements`.
- `settlement` (`8083`) consumes settlement messages from RocketMQ and updates settlement business metrics (`consumed`, `win`, `lose`, `redelivered`).
- `generator` (`8084`) is an optional traffic generator. It creates synthetic events and bets, sends event outcomes to `ingestion`, and sends bet batches to `matcher`.

## Observability

- `prometheus` (`9090`) scrapes metrics from `/actuator/prometheus` endpoints of all services.

### Check Prometheus metrics scraping:

```bash
curl http://localhost:9090/api/v1/targets
```

- `grafana` (`3000`) provides the pre-provisioned dashboard `Sporty Business Metrics`.

## Check the business metrics in Grafana

- URL: `http://localhost:3000/d/sporty-business-metrics/sporty-business-metrics`
- Login: `admin`
- Password: `admin`
- Dashboard: `Sporty / Sporty Business Metrics`

Business metrics shown in Grafana:

- `Event Pipeline (per 1m)` shows throughput in ops/s calculated from a 1-minute rate window:
  - `generated` = `sum(rate(events_generated_total[1m]))`  
    Event generation rate in `generator`.
  - `published to kafka` = `sum(rate(event_outcomes_published_total[1m]))`  
    Rate of event outcomes successfully published by `ingestion`.
  - `consumed by matcher` = `sum(rate(event_outcomes_consumed_total[1m]))`  
    Rate of event outcomes consumed by `matcher`.

- `Bet Pipeline (per 1m)` shows bet flow throughput in ops/s (1-minute rate window):
  - `generated` = `sum(rate(bets_generated_total[1m]))`  
    Bet generation rate in `generator`.
  - `accepted by matcher` = `sum(rate(bets_received_total[1m]))`  
    Rate of bets accepted and stored by `matcher`.
  - `matched` = `sum(rate(bets_matched_total[1m]))`  
    Rate of bets matched to event outcomes in `matcher`.

- `Settlement Pipeline (per 1m)` shows settlement transport/processing throughput in ops/s (1-minute rate window):
  - `sent to rocketmq` = `sum(rate(settlements_sent_total[1m]))`  
    Rate of settlement messages sent by `matcher`.
  - `consumed in settlement` = `sum(rate(settlements_consumed_total[1m]))`  
    Rate of settlement messages consumed by `settlement`.
  - `redelivered` = `sum(rate(settlements_redelivered_total[1m]))`  
    Rate of RocketMQ redeliveries (`reconsumeTimes > 0`).

- KPI `Win Rate (total)`:
  - Formula: `100 * sum(settlements_win_total) / (sum(settlements_win_total) + sum(settlements_lose_total))`
  - Meaning: percentage of winning bets among all settled bets since the current run start.

- KPI `Bets Settled (total)`:
  - Formula: `100 * (sum(settlements_consumed_total) - sum(settlements_redelivered_total)) / sum(bets_received_total)`
  - Meaning: ratio of effectively consumed settlement messages to accepted bets (for the current run).

- `Business Totals` panel shows cumulative counters since services start:
  - `events generated` = `sum(events_generated_total)`  
    Total number of events produced by `generator` (counted when an event generation cycle starts).
  - `bets generated` = `sum(bets_generated_total)`  
    Total number of bets created by `generator` for all generated events (before sending to `matcher`).
  - `bets in matcher` = `sum(bets_received_total)`  
    Total number of bets accepted by `matcher` via `/api/bets` and registered in matcher storage.
  - `settlement consumed` = `sum(settlements_consumed_total)`  
    Total number of settlement messages consumed by `settlement` from RocketMQ.
  - `wins` = `sum(settlements_win_total)`  
    Total number of consumed settlement messages classified as winning (`isWin=true`).
  - `loses` = `sum(settlements_lose_total)`  
    Total number of consumed settlement messages classified as losing (`isWin=false`).

Note: `settlement consumed`, `wins`, and `loses` may include redelivered messages if RocketMQ re-delivers them.

## Docker structure

Dockerfiles:
- `ingestion/Dockerfile.ingestion`
- `matcher/Dockerfile.matcher`
- `settlement/Dockerfile.settlement`
- `generator/Dockerfile.generator`

Compose:
- `docker/docker-compose.yaml`

Prometheus:
- `docker/prometheus/prometheus.yml`

Grafana:
- `docker/grafana/provisioning/datasources/datasource.yml`
- `docker/grafana/provisioning/dashboards/dashboard.yml`
- `docker/grafana/dashboards/business-metrics.json`

