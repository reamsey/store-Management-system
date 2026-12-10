# platform-client

Declarative `@HttpExchange` HTTP clients backed by `@LoadBalanced RestClient` (Consul discovery), propagating JWT bearer tokens and correlation IDs.

## Provided Components
- `PlatformClientFactory` — builds `@HttpExchange` proxies targeting `http://<service-name>`.
- `AuthAndCorrelationInterceptor` — injects `Authorization: Bearer <jwt>` and `X-Correlation-Id` headers.
- `PlatformClientErrorHandler` — translates downstream RFC 9457 `ProblemDetail` errors into `BusinessException`.
- `BearerTokenProvider` — SPI with automatic `JwtAuthenticationToken` lookup when Spring Security is present.
