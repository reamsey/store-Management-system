# platform-security

Stateless Keycloak JWT resource server configuration and authenticated user helpers.

## Provided Components
- `KeycloakRealmRoleConverter` — maps `realm_access.roles` claims to `ROLE_*` authorities.
- `CurrentUser` & `CurrentUserProvider` — extracts `userId`, `businessId`, `branchIds`, `roles`, `username`, and `email` from the active JWT.
- `TenantSecurityContextFilter` — populates `TenantContext` and MDC (`businessId`, `userId`) from the JWT.
- `ProblemDetailSecurityHandler` — returns RFC 9457 `ProblemDetail` for `401` and `403` responses.
- `PlatformSecurityProperties` — configures `platform.security.enabled` and `platform.security.public-paths`.
