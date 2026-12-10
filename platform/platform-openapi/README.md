# platform-openapi

Shared OpenAPI 3 / Swagger UI configuration with JWT Bearer authentication.

## Provided Components
- `PlatformOpenApiAutoConfiguration` — registers an `OpenAPI` bean with `bearerAuth` (`HTTP bearer`, `JWT`) security scheme.
- `PlatformOpenApiProperties` — customizes `platform.openapi.title`, `description`, `version`, and contact details per service.
