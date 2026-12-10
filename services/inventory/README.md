# Inventory Service

Warehouse locations, stock balances with row-level concurrency locking, immutable stock movement ledger, adjustments, transfers, and stock counts for Store Management SaaS.

- **Port**: `8091`
- **Database**: `inventory_db` (user: `inventory_svc`)
- **Gateway Prefix**: `/api/inventory/**`

## Local Run

```powershell
mvn -B -f services/inventory/pom.xml spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Endpoints

- `GET/POST /v1/inventory/locations` — branch warehouse/storage locations
- `GET /v1/inventory/balances` — query stock balances by location or product
- `GET /v1/inventory/movements` — query immutable stock movement ledger
- `POST /v1/inventory/adjustments` — record stock adjustment (`ADJUSTMENT`)
- `POST /v1/inventory/transfers` — transfer stock between locations (`TRANSFER_OUT` + `TRANSFER_IN`)
- `POST /v1/inventory/counts` & `POST /v1/inventory/counts/{id}/approve` — stock count session and variance reconciliation

## Kafka Events

- **Consumes**: `purchase.goods-received.v1`, `purchase.return-created.v1` (`purchase.events`), `sales.sale-completed.v1`, `sales.return-created.v1` (`sales.events`) via `IdempotentEventConsumer`
- **Publishes**: `inventory.stock-changed.v1`, `inventory.stock-low.v1` (to `inventory.events`)
