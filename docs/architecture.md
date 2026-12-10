# Architecture Overview

- **Client Applications**: Store Owner Portal, POS / Cashier App, Platform Admin Portal (Angular standalone components + signals).
- **Edge & Cross-Cutting**: API Gateway, Keycloak (JWT / OAuth2 PKCE), Consul (service discovery), Config Server (centralized config), Platform Libraries.
- **Microservices (14)**: `user`, `access-control`, `business`, `subscription`, `reference-data`, `media`, `product`, `partner`, `purchase`, `inventory`, `sales`, `payment`, `reporting`, `notification`.
- **Messaging & Data**: Apache Kafka (KRaft) event backbone, PostgreSQL 17 (one database per service), Redis cache, MinIO/S3 object storage.
