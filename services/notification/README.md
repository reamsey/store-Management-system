# Notification Service

Port: `8095`  
Database: `notification_db` (`notification_svc`)

## Responsibilities

- Multi-tenant in-app notification inbox (`INFO`, `WARNING`, `CRITICAL`) and unread tracking
- Pluggable `NotificationChannel` delivery (`InAppNotificationChannel` with real-time SSE, plus `LoggingEmailNotificationChannel`)
- Idempotent consumption of Kafka domain events (`inventory.stock-low.v1`, `payment.payment-completed.v1`, `payment.payment-failed.v1`, `subscription.changed.v1`, `subscription.expiring.v1`)

## Key Endpoints

- `GET /v1/notifications?unreadOnly=false`
- `GET /v1/notifications/unread-count`
- `PATCH /v1/notifications/{id}/read`
- `POST /v1/notifications/read-all`
- `GET /v1/notifications/stream` (Server-Sent Events)
