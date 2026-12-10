# platform-logging

Request correlation ID propagation and structured JSON logging for Spring Boot microservices.

## Provided Components
- `CorrelationIdFilter` — reads/generates `X-Correlation-Id`, writes it to response headers and SLF4J MDC (`correlationId`).
- `logback-spring-platform.xml` — reusable Logback JSON appender (`logstash-logback-encoder` 9.0) emitting UTC timestamps and `correlationId`, `businessId`, and `userId` MDC fields. Include from a service's `logback-spring.xml` via `<include resource="logback-spring-platform.xml"/>`.
