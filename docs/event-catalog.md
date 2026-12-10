# Event Catalog

Kafka events published and consumed across the Store Management SaaS microservices.

| Topic | Event Type | Version | Producer | Consumers | Description |
| --- | --- | --- | --- | --- | --- |
| `product.events` | `product.created.v1` | `1` | `product-service` | `inventory`, `reporting`, `sales` | Emitted when a product is created |
| `product.events` | `product.updated.v1` | `1` | `product-service` | `inventory`, `reporting`, `sales` | Emitted when a product, variant, barcode, or price changes |
| `product.events` | `product.deleted.v1` | `1` | `product-service` | `inventory`, `reporting`, `sales` | Emitted when a product is deleted |
| `reference-data.events` | `reference.exchange-rate-changed.v1` | `1` | `reference-data` | `sales`, `purchase`, `payment`, `reporting` | Emitted when a business-scoped exchange rate is created or updated |
| `business.events` | `business.created.v1` | `1` | `business` | `access-control`, `subscription`, `user` | Emitted when a new business tenant registers |
| `business.events` | `business.suspended.v1` | `1` | `business` | `access-control`, `subscription`, `notification` | Emitted when a platform admin suspends a business |
| `business.events` | `business.activated.v1` | `1` | `business` | `access-control`, `subscription`, `notification` | Emitted when a platform admin activates a business |
| `business.events` | `branch.created.v1` | `1` | `business` | `inventory`, `sales`, `reporting` | Emitted when a branch is created for a business |
| `user.events` | `user.created.v1` | `1` | `user` | `access-control`, `notification` | Emitted when a user profile and Keycloak account are created |
| `user.events` | `user.disabled.v1` | `1` | `user` | `access-control`, `notification` | Emitted when a user account is disabled |
| `access-control.events` | `role.changed.v1` | `1` | `access-control` | `notification`, `reporting` | Emitted when a role is created, updated, deactivated, or assigned/revoked for staff |
