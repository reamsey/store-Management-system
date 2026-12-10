# API Gateway

Reactive Spring Cloud Gateway (`port 8080`) routing `/api/{service-name}/**` to microservices discovered via Consul.

## Capabilities
- **Discovery Routing**: Routes `/api/{service-name}/**` via Consul (`lb://{service-name}`) and strips `/api/{service-name}`.
- **Security**: Validates Keycloak JWTs and rejects unauthenticated requests with RFC 9457 `ProblemDetail` (`401`/`403`), permitting `/actuator/health/**`, `/actuator/info`, and configured public paths.
- **CORS**: Allows `http://localhost:4200`, `4201`, and `4202`.
- **Rate Limiting**: Redis-backed `RequestRateLimiter` keyed by authenticated tenant/user (`business_id:sub`) or client IP.
- **Correlation ID**: `CorrelationIdWebFilter` assigns/forwards `X-Correlation-Id` on all downstream and client responses.
- **Config Server**: Imports configuration from `config-server` (`spring.config.import: optional:configserver:...`).
