# Reporting Service

Event-driven analytical read models for dashboard KPIs, sales/purchase/stock/profit/daily closing reports, Redis dashboard caching, and CSV exports for Store Management SaaS.

- **Port**: `8094`
- **Database**: `reporting_db` (user: `reporting_svc`)
- **Gateway Prefix**: `/api/reporting/**`

## Local Run

```powershell
mvn -B -f services/reporting/pom.xml spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Endpoints

- `GET /v1/reports/dashboard` — KPI summary (today, week, month, top products, low stock count), cached for 60s
- `GET /v1/reports/sales` & `GET /v1/reports/sales/export` — sales breakdown and CSV export
- `GET /v1/reports/purchases` — daily purchases report
- `GET /v1/reports/stock` — live stock snapshots and low-stock flags
- `GET /v1/reports/profit` — revenue, COGS, gross profit, and margin summary
- `GET /v1/reports/daily-closing` — daily cash, KHQR, and bank transfer totals

## Kafka Events Consumed

- `sales.sale-completed.v1`, `sales.return-created.v1` (`sales.events`)
- `purchase.goods-received.v1`, `purchase.return-created.v1` (`purchase.events`)
- `inventory.stock-changed.v1`, `inventory.stock-low.v1` (`inventory.events`)
- `payment.payment-completed.v1`, `payment.refund-completed.v1` (`payment.events`)
