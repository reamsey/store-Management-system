# User Service

Store Management SaaS user profile and Keycloak provisioning microservice (`port 8096`) managing tenant-scoped staff profiles, branch assignments, and enable/disable lifecycle.

## Database & Configuration
- **Database**: `user_db` (`user_svc`) via Flyway migrations (`src/main/resources/db/migration/V1__init.sql`).
- **Config Server**: `services/config-server/config-repo/user.yml` (`dev` and `docker` profiles).
- **API Prefix via Gateway**: `/api/user/v1/users`
- **Kafka Topic**: `user.events` (`user.created.v1`, `user.disabled.v1`).
