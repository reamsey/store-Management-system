# platform-common

Shared primitives, constants, and execution contexts used across all platform libraries and microservices.

## Provided Components
- `PlatformConstants` — standard headers (`X-Correlation-Id`), JWT claim keys, MDC keys, supported currencies (`USD`, `KHR`), and pagination bounds.
- `TenantContext` — thread-local `business_id` holder with `AutoCloseable` scope and MDC sync.
- `CorrelationIdContext` — MDC-backed correlation ID getter/generator.
- `Money` — immutable `BigDecimal` + currency value object (`USD` scale 2, `KHR` scale 0).
- `Guard` — null and blank validation helpers.
