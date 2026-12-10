# Platform Libraries

Shared Maven multi-module platform libraries built on **Spring Boot 4.1.3**, **Spring Cloud 2025.1.5**, and **JDK 25**.

## Modules
- [platform-bom](platform-bom/README.md) — BOM pinning Spring Boot 4, Spring Cloud 2025.1, MapStruct, Springdoc, Logstash encoder, and all `platform-*` modules.
- [platform-common](platform-common/README.md) — shared constants, `Money`, `TenantContext`, `CorrelationIdContext`, and `Guard`.
- [platform-exception](platform-exception/README.md) — `BusinessException`, `ErrorCode`, and global RFC 9457 `ProblemDetail` handler.
- [platform-logging](platform-logging/README.md) — `CorrelationIdFilter` and structured JSON Logback include.
- [platform-security](platform-security/README.md) — Keycloak JWT resource server, realm role mapping, and `CurrentUserProvider`.
- [platform-validation](platform-validation/README.md) — `@ValidCurrency`, `@ValidPhone`, `@NotBlankIfPresent`, and `ValidationErrorMapper`.
- [platform-web](platform-web/README.md) — `ApiResponse`, `PageResponse`, `PageRequestParams`, and API conventions.
- [platform-database](platform-database/README.md) — `BaseEntity`, `TenantBaseEntity` (`business_id` Hibernate filter), auditing, and Flyway conventions.
- [platform-client](platform-client/README.md) — `@LoadBalanced` declarative `@HttpExchange` clients via Consul with JWT & correlation propagation.
- [platform-event](platform-event/README.md) — `EventEnvelope`, `KafkaEventPublisher`, and `IdempotentEventConsumer`.
- [platform-openapi](platform-openapi/README.md) — shared OpenAPI 3 configuration with JWT Bearer auth.

## Build & Test

```bash
cd platform
mvn test
```
