# order-events
A small order service in Java that accepts an order over REST, publishes an OrderCreated event to Kafka, and has a consumer that applies the event to a PostgreSQL database with idempotency, retries and a dead-letter topic.
