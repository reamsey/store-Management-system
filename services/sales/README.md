# Sales Service

POS cashier shifts, sales orders, discounts, gapless per-branch receipt numbering, and sales returns for Store Management SaaS.

- **Port**: `8092`
- **Database**: `sales_db` (user: `sales_svc`)
- **Gateway Prefix**: `/api/sales/**`

## Local Run

```powershell
mvn -B -f services/sales/pom.xml spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Endpoints

- `POST /v1/sales/shifts/open` & `POST /v1/sales/shifts/{id}/close` — cashier shift management with cash variance calculation
- `GET/POST /v1/sales/orders` — create POS sale (requires open shift; validates product prices; calls Payment Service to initiate payment -> `PENDING_PAYMENT`)
- `GET /v1/sales/orders/{id}` & `GET /v1/sales/orders/{id}/receipt` — order details and printable receipt lookup
- `POST /v1/sales/returns` — create/confirm sales return linked to completed sale

## Kafka Events

- **Consumes**: `payment.payment-completed.v1`, `payment.payment-failed.v1` (from `payment.events`)
- **Publishes**: `sales.sale-completed.v1`, `sales.return-created.v1` (to `sales.events`)
