# Architecture Overview

## System Architecture

```mermaid
flowchart TB
    subgraph Clients["Angular 22 Standalone Apps (PKCE)"]
        OwnerPortal["Store Owner Portal (4200)"]
        PosApp["POS / Cashier App (4201)"]
        AdminPortal["Platform Admin Portal (4202)"]
    end

    subgraph Edge["Edge & Platform Infrastructure"]
        Gateway["API Gateway (8080)\nRedis Rate Limiting + JWT"]
        Keycloak["Keycloak (8180)\nstore-saas Realm"]
        Consul["Consul (8500)\nService Discovery"]
        ConfigServer["Config Server (8888)\nCentral YAML Config"]
    end

    subgraph CoreServices["Identity, Tenant & Reference Services"]
        Access["access-control (8082)\naccess_control_db"]
        Business["business (8083)\nbusiness_db"]
        Subscription["subscription (8084)\nsubscription_db"]
        RefData["reference-data (8085)\nreference_data_db + Redis"]
        Media["media (8086)\nmedia_db + MinIO S3"]
        User["user (8096)\nuser_db"]
    end

    subgraph CommerceServices["Catalog, Procurement, Stock, POS & Analytics"]
        Product["product-service (8081)\nproduct_db"]
        Partner["partner (8089)\npartner_db"]
        Purchase["purchase (8090)\npurchase_db"]
        Inventory["inventory (8091)\ninventory_db"]
        Sales["sales (8092)\nsales_db"]
        Payment["payment (8093)\npayment_db"]
        Reporting["reporting (8094)\nreporting_db + Redis"]
        Notification["notification (8095)\nnotification_db + SSE"]
    end

    Kafka[("Apache Kafka KRaft (9092)")]

    OwnerPortal --> Gateway
    PosApp --> Gateway
    AdminPortal --> Gateway

    Clients -. OAuth2 PKCE .-> Keycloak
    Gateway --> CoreServices
    Gateway --> CommerceServices
    CoreServices -. Discover/Config .-> Consul
    CommerceServices -. Discover/Config .-> Consul
    CoreServices -. Config .-> ConfigServer
    CommerceServices -. Config .-> ConfigServer

    Business -- business/branch events --> Kafka
    User -- user events --> Kafka
    Subscription -- subscription events --> Kafka
    Purchase -- purchase.goods-received/return --> Kafka
    Payment -- payment.completed/failed/refund --> Kafka
    Sales -- sales.sale-completed/return --> Kafka
    Inventory -- inventory.stock-changed/low --> Kafka

    Kafka --> Access
    Kafka --> Subscription
    Kafka --> Inventory
    Kafka --> Sales
    Kafka --> Reporting
    Kafka --> Notification
```

## Request Flow & Guarantees

- **Gateway Only**: Frontends call `http://localhost:8080/api/<serviceId>/...` exclusively with Bearer JWT and `X-Correlation-Id`.
- **Multi-Tenancy**: Every business entity extends `TenantBaseEntity` (`business_id` extracted from the Keycloak JWT claim via `TenantContext`, enforced with Hibernate tenant filters and per-service PostgreSQL databases).
- **Idempotent Event Consumption**: Every Kafka consumer records `event_id` in its local `processed_events` table inside `IdempotentEventConsumer` before running transactional domain handlers.
- **Database Ownership**: 14 isolated PostgreSQL 17 schemas/databases (`product_db`, `reference_data_db`, `business_db`, `user_db`, `subscription_db`, `access_control_db`, `media_db`, `partner_db`, `purchase_db`, `inventory_db`, `sales_db`, `payment_db`, `reporting_db`, `notification_db`).
