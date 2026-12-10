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
| `subscription.events` | `subscription.changed.v1` | `1` | `subscription` | `notification`, `business` | Emitted when a tenant starts a trial, changes plan, or cancels a subscription |
| `subscription.events` | `subscription.expiring.v1` | `1` | `subscription` | `notification` | Emitted daily when an active or trial subscription is nearing expiration |
| `partner.events` | `partner.created.v1` | `1` | `partner` | `purchase`, `sales`, `reporting` | Emitted when a supplier or customer is created |
| `partner.events` | `partner.updated.v1` | `1` | `partner` | `purchase`, `sales`, `reporting` | Emitted when a supplier or customer profile is updated |
| `media.events` | `media.uploaded.v1` | `1` | `media` | `product-service`, `business` | Emitted when a media file is uploaded and processed |
| `media.events` | `media.deleted.v1` | `1` | `media` | `product-service`, `business` | Emitted when a media asset is deleted |
| `purchase.events` | `purchase.goods-received.v1` | `1` | `purchase` | `inventory`, `reporting` | Emitted when a goods receipt is confirmed |
| `purchase.events` | `purchase.return-created.v1` | `1` | `purchase` | `inventory`, `reporting` | Emitted when a purchase return is confirmed |
| `inventory.events` | `inventory.stock-changed.v1` | `1` | `inventory` | `reporting` | Emitted after every stock balance mutation (IN, OUT, ADJUSTMENT, TRANSFER, COUNT) |
| `inventory.events` | `inventory.stock-low.v1` | `1` | `inventory` | `notification`, `reporting` | Emitted when available stock drops at or below reorder threshold |
| `payment.events` | `payment.payment-completed.v1` | `1` | `payment` | `sales`, `reporting`, `notification` | Emitted when a Cash, KHQR, or Bank Transfer payment completes |
| `payment.events` | `payment.payment-failed.v1` | `1` | `payment` | `sales`, `notification` | Emitted when a pending payment fails |
| `payment.events` | `payment.refund-completed.v1` | `1` | `payment` | `reporting`, `notification` | Emitted when a partial or full refund completes |
| `sales.events` | `sales.sale-completed.v1` | `1` | `sales` | `inventory`, `reporting` | Emitted when payment succeeds and receipt is issued |
| `sales.events` | `sales.return-created.v1` | `1` | `sales` | `inventory`, `reporting` | Emitted when a customer sales return is confirmed |
