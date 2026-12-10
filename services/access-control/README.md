# Access Control Service

Tenant-scoped roles, permissions, staff role assignments, and effective permission resolution for the Store Management SaaS platform.

- **Port**: `8082`
- **Database**: `access_control_db` (user: `access_control_svc`)
- **Gateway Prefix**: `/api/access-control/**`

## Local Run

```powershell
mvn -B -f services/access-control/pom.xml spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Endpoints

- `GET /v1/access-control/permissions` — list global permission catalog (all authenticated users)
- `GET /v1/access-control/roles` — list roles for current business (`OWNER`, `MANAGER`, `PLATFORM_ADMIN`)
- `GET /v1/access-control/roles/{id}` — get role details (`OWNER`, `MANAGER`, `PLATFORM_ADMIN`)
- `POST /v1/access-control/roles` — create a custom role (`OWNER`, `PLATFORM_ADMIN`)
- `PUT /v1/access-control/roles/{id}` — update role permissions or metadata (`OWNER`, `PLATFORM_ADMIN`)
- `POST /v1/access-control/roles/seed-defaults` — seed default roles (`OWNER`, `MANAGER`, `CASHIER`, `STOCK_KEEPER`, `ACCOUNTANT`)
- `GET /v1/access-control/assignments` — list staff role assignments (`OWNER`, `MANAGER`, `PLATFORM_ADMIN`)
- `POST /v1/access-control/assignments` — assign role to staff member (`OWNER`, `MANAGER`, `PLATFORM_ADMIN`)
- `DELETE /v1/access-control/assignments/{id}` — revoke staff role assignment (`OWNER`, `MANAGER`, `PLATFORM_ADMIN`)
- `GET /v1/access-control/me/permissions` — resolve effective roles and permissions for the authenticated user
- `GET /v1/access-control/staff` — list staff profiles synced from `user.created.v1`

## Kafka Events

- **Consumes**: `business.created.v1` (from `business.events`), `user.created.v1` / `user.disabled.v1` (from `user.events`)
- **Publishes**: `role.changed.v1` (to `access-control.events`)
