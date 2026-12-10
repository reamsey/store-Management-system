# Business Service

Store Management SaaS tenant & branch microservice (`port 8083`) handling business registration, store profile, branches, organization settings, and platform admin suspension/activation.

## Database & Configuration
- **Database**: `business_db` (`business_svc`) via Flyway migrations (`src/main/resources/db/migration/V1__init.sql`).
- **Config Server**: `services/config-server/config-repo/business.yml` (`dev` and `docker` profiles).
- **API Prefix via Gateway**: `/api/business/v1/...` and public signup `/api/business/public/v1/businesses/register`.
- **Kafka Topic**: `business.events` (`business.created.v1`, `business.suspended.v1`, `business.activated.v1`, `branch.created.v1`).
