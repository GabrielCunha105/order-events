# order-events

![CI](https://github.com/GabrielCunha105/order-events/actions/workflows/ci.yml/badge.svg?branch=main)

A small order service in Java that accepts an order over REST, publishes an OrderCreated event to Kafka, and has a consumer that applies the event to a PostgreSQL database with idempotency, retries and a dead-letter topic.

## How to run

```shell
cp .env.example .env
docker compose up -d
docker compose ps # expect "healthy"
```

### Creating an Order

```shell
curl -si -X POST localhost:8080/orders -H 'Content-Type: application/json' \
  -d '{"customerId":"8b5e0f0a-6a1e-4d3c-9a71-0b9f5c9d2e11","items":[{"sku":"A-1","quantity":2,"unitPriceCents":1500}],"totalCents":3000}'
```

## What happens on failure
* **Processing fails before database commit**: Nothing changes -> Event goes to retry
* **Processing fails after database commit**: Order is processed in the database -> Event goes to retry -> No-op (idempotent consumer)
* **Poisoned event in Kafka topic** -> processing fails repeatedly -> goes to DLT
* **Kafka message with malformed JSON**: Not handled yet, will block the partition

### Reprocessing
Records are processed at least once. A record processed but not yet committed can be redelivered. `ack-mode=record` bounds the replay window to one record. The idempotent consumer makes the replay harmless.


## Tests
CI runs the suite on every push/PR.   
Images published to `ghcr.io/<owner>/order-events:<sha>` on `main`.

```shell
mvn verify
```
* **OrderApiIntegrationTests**: REST API validation tests
* **OrderServiceIntegrationTests**: Idempotency
* **OrderEventFlowIntegrationTests**: End-to-end validation
* **ConsumerDistributionIntegrationTests**: *Not implemented yet*
