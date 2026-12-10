---
trigger: always_on
---

# Architecture

- **System**: Store Management SaaS with 14 backend microservices (`user`, `access-control`, `business`, `subscription`, `reference-data`, `media`, `product`, `partner`, `purchase`, `inventory`, `sales`, `payment`, `reporting`, `notification`) and 3 Angular apps (`Store Owner Portal`, `POS / Cashier App`, `Platform Admin Portal`).
- **Tech Stack**: Backend uses Spring Boot 4, JDK 25, Maven, PostgreSQL, Redis, MinIO/S3, and Apache Kafka. Frontend uses Angular (standalone components, signals).
- **Request Flow**: Route all traffic as `Frontend -> API Gateway -> Security (Keycloak JWT) -> Microservice -> Database`.
- **Gateway Only**: Call only the API Gateway from frontends; never call any microservice directly.
- **Database Ownership**: Give each service its own PostgreSQL database. Never read or write another service's tables.
- **Sync vs. Async**: Use synchronous REST only when the caller needs an immediate answer (validation, lookups). Use Kafka events for state changes that other services react to.
- **Discovery & Config**: Register every service with Consul and load configuration from Config Server.
- **Multi-Tenancy**: Include `business_id` on every business table. Always read `business_id` from the JWT claim, never from the request body.
