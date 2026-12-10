# Payment Service

Customer payments (`CASH`, `KHQR`, `BANK_TRANSFER`), supplier payments, refunds, and idempotent payment handling for Store Management SaaS.

- **Port**: `8093`
- **Database**: `payment_db` (user: `payment_svc`)
- **Gateway Prefix**: `/api/payment/**`

## Local Run

```powershell
mvn -B -f services/payment/pom.xml spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Endpoints

- `GET/POST /v1/payments` — list payments or create a payment with idempotency key (`CASH` completes immediately; `KHQR` generates a mock QR payload in `PENDING`)
- `GET /v1/payments/{id}` — get payment details
- `POST /v1/payments/{id}/confirm` — confirm `PENDING` KHQR / Bank Transfer payment
- `POST /v1/payments/{id}/fail` — mark `PENDING` payment `FAILED`
- `POST /v1/payments/{id}/refunds` — issue partial or full refund
- `GET/POST /v1/payments/supplier-payments` — record outbound supplier payment against a purchase order

## Kafka Events

- **Publishes**: `payment.payment-completed.v1`, `payment.payment-failed.v1`, `payment.refund-completed.v1` (to `payment.events`)
