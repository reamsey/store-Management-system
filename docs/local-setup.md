# Local Setup & Verification Guide

## 1. Prerequisites

- JDK 25 & Maven 3.9+
- Docker Desktop (for PostgreSQL 17, Redis 7, Apache Kafka KRaft, Keycloak 26, Consul 1.20, MinIO, and Testcontainers `*IT` tests)
- Node.js 26+ & npm 11+ (Angular CLI 22)

## 2. Start Shared Infrastructure

```powershell
cd "infra"
copy .env.example .env
docker compose up -d
```

Service URLs:

- Keycloak Admin Console: `http://localhost:8180` (`admin` / `admin`) — auto-imports `store-saas` realm
- Consul UI: `http://localhost:8500`
- Kafka UI: `http://localhost:8099`
- MinIO Console: `http://localhost:9001` (`minioadmin` / `minioadmin`)

Seeded Keycloak demo accounts (password: `Password123!`):

- `admin` (`PLATFORM_ADMIN`)
- `owner` (`OWNER`)
- `manager` (`MANAGER`)
- `cashier` (`CASHIER`)
- `stockkeeper` (`STOCK_KEEPER`)
- `accountant` (`ACCOUNTANT`)

## 3. Build & Verify Backend (Unit + Testcontainers Integration Tests)

With Docker Desktop running:

```powershell
mvn -B verify
```

Or run a single service without starting external infrastructure (uses Testcontainers):

```powershell
mvn -B verify -pl services/sales -am
```

To run services locally, start `services/config-server` (`8888`) and `services/api-gateway` (`8080`) first, then launch the domain microservices (`product-service`..`notification`) with profile `dev`.

## 4. Build, Test & Run Frontend Workspace

```powershell
cd "frontend"
npm install
npm run test
npm run build
```

Serve individual portals:

- Store Owner Portal (`http://localhost:4200`): `npm run start:owner`
- POS / Cashier App (`http://localhost:4201`): `npm run start:pos`
- Platform Admin Portal (`http://localhost:4202`): `npm run start:admin`

## 5. Run Playwright End-to-End Tests

With Docker Compose, backend services, and frontend apps running:

```powershell
cd "frontend"
$env:E2E_LIVE="true"
$env:E2E_UI="true"
npm run e2e
```

## 6. Full Containerized Stack (All Services + 3 Portals)

Build and start infrastructure, all 16 Spring Boot containers, and all 3 Angular Nginx portals (`4200`/`4201`/`4202`):

```powershell
docker compose -f infra\docker-compose.yml -f infra\docker-compose.full.yml up -d --build
```
