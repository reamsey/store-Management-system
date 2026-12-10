---
trigger: always_on
---

# Backend Standards

- **Package Structure**: Package by feature, with `api`, `application`, `domain`, and `infrastructure` layers inside each feature.
- **Platform Libraries**: Consume shared concerns (`security`, `exceptions`, `logging`, `validation`, `web`, `database`, `client`, `event`, `openapi`) from the platform libraries. Never copy them into a service.
- **Database Migrations**: Make DB changes only through Flyway migrations. Never use `ddl-auto: update`.
- **API & Mapping**: Use DTOs for all API endpoints; never expose JPA entities. Use MapStruct for mapping.
- **Error Responses**: Format errors using RFC 9457 `ProblemDetail` with stable error codes.
- **Service Baseline**: Include a `Dockerfile`, OpenAPI docs, unit tests, and integration tests with Testcontainers in every service.
- **Money & Time**: Use `BigDecimal` with an explicit currency for money. Store and process timestamps in UTC (`Instant`).
