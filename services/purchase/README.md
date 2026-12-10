# Purchase Service

Purchase orders (`DRAFT -> APPROVED -> PARTIALLY_RECEIVED -> RECEIVED / CANCELLED`), goods receipts, and purchase returns for Store Management SaaS.

- **Port**: `8090`
- **Database**: `purchase_db` (user: `purchase_svc`)
- **Gateway Prefix**: `/api/purchase/**`

## Local Run

```powershell
mvn -B -f services/purchase/pom.xml spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Endpoints

- `GET/POST /v1/purchases/orders` & `GET /v1/purchases/orders/{id}` — purchase order CRUD and search
- `POST /v1/purchases/orders/{id}/approve` — approve DRAFT purchase order
- `POST /v1/purchases/orders/{id}/cancel` — cancel DRAFT or APPROVED purchase order
- `GET/POST /v1/purchases/receipts` — list and create/confirm goods receipts against approved orders
- `POST /v1/purchases/receipts/{id}/confirm` — confirm a DRAFT goods receipt
- `GET/POST /v1/purchases/returns` & `POST /v1/purchases/returns/{id}/confirm` — supplier purchase returns

## Kafka Events

- **Publishes**: `purchase.goods-received.v1`, `purchase.return-created.v1` (to `purchase.events`)
