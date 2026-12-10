# platform-exception

Standardized exception handling returning RFC 9457 `ProblemDetail` payloads.

## Provided Components
- `ErrorCode` & `CommonErrorCode` — stable error codes paired with HTTP statuses.
- `BusinessException` — runtime exception with `ErrorCode`, detail map, and convenience factories.
- `ProblemDetailFactory` — uniform RFC 9457 `ProblemDetail` builder (`errorCode`, `timestamp`, `correlationId`).
- `GlobalExceptionHandler` — `@RestControllerAdvice` auto-configured for Spring WebMVC services.
