# platform-database

Shared JPA persistence base classes, automatic `business_id` tenant isolation, and Flyway conventions.

## Provided Components
- `BaseEntity` — UUID primary key, UTC `createdAt`/`updatedAt`, `createdBy`/`updatedBy`, and `@Version` optimistic locking.
- `TenantBaseEntity` — extends `BaseEntity` with `business_id`, `@PrePersist` auto-population from `TenantContext`, and Hibernate `tenantFilter`.
- `TenantFilterAspect` & `TenantFilterSupport` — enables Hibernate `tenantFilter` on Spring Data repository calls.
- `PlatformAuditorAware` — populates audit actor from Spring Security or `"system"`.
- `FlywayConventions` — enforces `V<version>__<snake_case>.sql` naming and `ddl-auto=validate`.
