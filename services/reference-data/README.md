# Reference Data Service

Store Management SaaS reference data microservice (`port 8085`) managing global units, product types, payment methods, currencies (`USD`/`KHR`), domain statuses, and business-scoped exchange rates.

## Database & Configuration
- **Database**: `reference_data_db` (`reference_data_svc`) via Flyway migrations (`src/main/resources/db/migration/V1__init.sql`).
- **Config Server**: `services/config-server/config-repo/reference-data.yml` (`dev` and `docker` profiles).
- **API Prefix via Gateway**: `/api/reference-data/v1/...` (mapped at `/v1/...` inside the service).
- **Kafka Topic**: `reference-data.events` (`reference.exchange-rate-changed.v1`).
