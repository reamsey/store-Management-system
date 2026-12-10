# Product Service

Store Management SaaS catalog microservice (`port 8081`) managing categories, brands, products, variants/SKUs, barcodes, and prices (`USD`/`KHR`).

## Database & Configuration
- **Database**: `product_db` (`product_svc`) via Flyway migrations (`src/main/resources/db/migration/V1__init.sql`).
- **Config Server**: `services/config-server/config-repo/product-service.yml` (`dev` and `docker` profiles).
- **API Prefix via Gateway**: `/api/product-service/v1/...` (mapped at `/v1/...` inside the service).
