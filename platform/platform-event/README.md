# platform-event

Async Kafka event envelope, publisher, and idempotent event consumer deduplication.

## Provided Components
- `EventEnvelope<T>` — canonical event wrapper (`eventId`, `type`, `version`, `occurredAt`, `businessId`, `correlationId`, `payload`).
- `KafkaEventPublisher` — publishes `EventEnvelope` partitioned by `businessId` with `X-Correlation-Id` Kafka headers.
- `ProcessedEventStore` — deduplication store (`JdbcProcessedEventStore` backed by `processed_events` table, plus `InMemoryProcessedEventStore` fallback).
- `IdempotentEventConsumer` — deduplicates by `eventId` and binds `TenantContext` and `CorrelationIdContext` around event handlers.
