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


## Terraform
This project uses Terraform to deploy necessary services on Docker. Terraform application name uses the "-tf" suffix to not compete for resources with compose, but both use the same ports, so they can't be running at the same time. (`docker compose down` before `terraform apply`).

### Created resources
* An internal network for communication between services
* A postgres container
  * A storage volume for data persistence

### Plan example
```shell
terraform plan
```

Output: (truncated):
```
Terraform used the selected providers to generate the following execution plan. Resource actions are indicated with the following symbols:
  + create

Terraform will perform the following actions:

  # docker_container.postgres will be created
  + resource "docker_container" "postgres" {
      + attach                                      = false
      + bridge                                      = (known after apply)

...

Plan: 4 to add, 0 to change, 0 to destroy.

Changes to Outputs:
  + postgres_container_name = "order-events-tf-postgres"
  + postgres_jdbc_url       = "jdbc:postgresql://localhost:5432/orders"
  + postgres_port           = 5432
```

After `terraform apply`:
```
docker_volume.pgdata: Refreshing state... [id=order-events-tf-pgdata]
docker_image.postgres: Refreshing state... [id=sha256:a3b48114862b375a73475637947e96ac529f8833eb805f85e9b3c7257e5f03e8postgres:19.0-trixie]
docker_network.orders: Refreshing state... [id=d78a33f6116be00fd5dd253349d3899ed134ca1e90b4236009d78d10cf0afc44]
docker_container.postgres: Refreshing state... [id=fa0a94843aa23ea3e37e19d0b876c3077dd93f99cf716321cdcf9a840d8ce1bd]

No changes. Your infrastructure matches the configuration.

Terraform has compared your real infrastructure against your configuration and found no differences, so no changes are needed.
```
