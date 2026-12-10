# Store Management SaaS

Multi-tenant Store Management SaaS monorepo built with Spring Boot 4 (JDK 25, Maven), Angular, PostgreSQL 17, Redis, Apache Kafka, Keycloak, Consul, and MinIO.

## Repository Structure

```text
.
├── docs/        # Architecture notes and Kafka event catalog
├── frontend/    # Angular workspace (Store Owner Portal, POS / Cashier App, Platform Admin Portal)
├── infra/       # Local Docker Compose stack, Keycloak realm, PostgreSQL init scripts
├── platform/    # Shared Maven multi-module platform libraries
└── services/    # 14 Spring Boot microservices (one directory per service)
```

## Local Infrastructure

### Prerequisites

- Docker Engine & Docker Compose v2+

### Start Infrastructure

1. (Optional) Copy the environment template if you want to customize ports or credentials:

   ```bash
   cp infra/.env.example infra/.env
   ```

2. Start all infrastructure services from `infra/`:

   ```bash
   cd infra
   docker compose up -d
   ```

   Or from the repository root:

   ```bash
   docker compose -f infra/docker-compose.yml up -d
   ```

3. Verify all services are healthy (and `minio-init` exited with code `0`):

   ```bash
   docker compose -f infra/docker-compose.yml ps -a
   ```

4. Stop services (preserving data volumes):

   ```bash
   docker compose -f infra/docker-compose.yml down
   ```

5. Stop services and reset all local volumes (re-runs Postgres init & MinIO bootstrap on next start):

   ```bash
   docker compose -f infra/docker-compose.yml down -v
   ```

## Service Endpoints & Defaults

| Component | Port / URL | Default Credentials / Notes |
| --- | --- | --- |
| **PostgreSQL 17** | `localhost:5432` | Admin: `postgres` / `postgres`; per-service users (`<service>_svc` / `store_saas_dev`) |
| **Redis** | `localhost:6379` | No password in local dev |
| **Kafka (KRaft)** | `localhost:9092` | External listener for host services; internal container listener `kafka:29092` |
| **Kafka UI** | http://localhost:8099 | Cluster: `store-saas-local` |
| **Keycloak** | http://localhost:8180 | Admin: `admin` / `admin`; imports `store-saas` realm ([token guide](infra/keycloak/README.md)) |
| **Consul** | http://localhost:8500 | Server + UI enabled |
| **MinIO S3 API** | http://localhost:9000 | `minioadmin` / `minioadmin` |
| **MinIO Console** | http://localhost:9001 | Buckets: `product-images`, `business-logos`, `documents` |

### PostgreSQL Service Databases

`infra/postgres/01-init-databases.sh` creates one isolated database and owner role per microservice:

- `user_db` (`user_svc`)
- `access_control_db` (`access_control_svc`)
- `business_db` (`business_svc`)
- `subscription_db` (`subscription_svc`)
- `reference_data_db` (`reference_data_svc`)
- `media_db` (`media_svc`)
- `product_db` (`product_svc`)
- `partner_db` (`partner_svc`)
- `purchase_db` (`purchase_svc`)
- `inventory_db` (`inventory_svc`)
- `sales_db` (`sales_svc`)
- `payment_db` (`payment_svc`)
- `reporting_db` (`reporting_svc`)
- `notification_db` (`notification_svc`)
