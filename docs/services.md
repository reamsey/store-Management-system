# Backend Services Catalog

Inventory of all Store Management SaaS backend services, ports, and dedicated PostgreSQL databases.

## Infrastructure & Edge Services

| Service | Port | Config File | Description | Status |
| --- | --- | --- | --- | --- |
| `config-server` | `8888` | `services/config-server/src/main/resources/application.yml` | Spring Cloud Config Server (`config-repo/` native backend) | Implemented |
| `api-gateway` | `8080` | `config-repo/api-gateway.yml` | Reactive Spring Cloud Gateway (Consul routing, JWT, CORS, Redis rate limit) | Implemented |

## Domain Microservices

| Service | Port | Database (`user`) | Config File | Description | Status |
| --- | --- | --- | --- | --- | --- |
| `user` | `8096` | `user_db` (`user_svc`) | `config-repo/user.yml` | User profiles, branch assignments, and Keycloak lifecycle | Implemented |
| `access-control` | `8082` | `access_control_db` (`access_control_svc`) | `config-repo/access-control.yml` | Roles, permissions, staff assignments, and effective permissions | Implemented |
| `business` | `8083` | `business_db` (`business_svc`) | `config-repo/business.yml` | Store tenant registration, branch management, settings, and platform admin lifecycle | Implemented |
| `subscription` | `8084` | `subscription_db` (`subscription_svc`) | `config-repo/subscription.yml` | SaaS plans, quotas, and subscriptions | Implemented |
| `reference-data` | `8085` | `reference_data_db` (`reference_data_svc`) | `config-repo/reference-data.yml` | Units, product types, payment methods, currencies, statuses, and exchange rates | Implemented |
| `media` | `8086` | `media_db` (`media_svc`) | `config-repo/media.yml` | MinIO/S3 asset uploads and metadata | Implemented |
| `product-service` | `8081` | `product_db` (`product_svc`) | `config-repo/product-service.yml` | Products, SKUs, categories, brands, barcodes, selling price and cost price | Implemented |
| `partner` | `8089` | `partner_db` (`partner_svc`) | `config-repo/partner.yml` | Suppliers and customers directory | Implemented |
| `purchase` | `8090` | `purchase_db` (`purchase_svc`) | `config-repo/purchase.yml` | Purchase orders and goods receipts | Implemented |
| `inventory` | `8091` | `inventory_db` (`inventory_svc`) | `config-repo/inventory.yml` | Stock levels, movements, and transfers | Implemented |
| `sales` | `8092` | `sales_db` (`sales_svc`) | `config-repo/sales.yml` | POS checkout, invoices, and returns | Implemented |
| `payment` | `8093` | `payment_db` (`payment_svc`) | `config-repo/payment.yml` | Payment intents, settlements, and refunds | Implemented |
| `reporting` | `8094` | `reporting_db` (`reporting_svc`) | `config-repo/reporting.yml` | Sales, inventory, and financial analytics | Implemented |
| `notification` | `8095` | `notification_db` (`notification_svc`) | `config-repo/notification.yml` | Email, SMS, and push notifications | Implemented |
