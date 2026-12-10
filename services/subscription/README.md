# Subscription Service

SaaS plans, feature quotas, billing cycles, entitlements, and trial lifecycle management for Store Management SaaS.

- **Port**: `8084`
- **Database**: `subscription_db` (user: `subscription_svc`)
- **Gateway Prefix**: `/api/subscription/**`

## Local Run

```powershell
mvn -B -f services/subscription/pom.xml spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Endpoints

- `GET /v1/subscriptions/plans` — list available SaaS plans and features (all authenticated users)
- `POST /v1/subscriptions/plans` — create a SaaS plan (`PLATFORM_ADMIN`)
- `PUT /v1/subscriptions/plans/{id}` — update a SaaS plan (`PLATFORM_ADMIN`)
- `GET /v1/subscriptions/current` — get current tenant subscription, plan limits, and invoices
- `POST /v1/subscriptions/current/change-plan` — subscribe/upgrade/change plan (`OWNER`, `PLATFORM_ADMIN`)
- `POST /v1/subscriptions/current/cancel` — cancel current subscription (`OWNER`, `PLATFORM_ADMIN`)
- `POST /v1/subscriptions/entitlements/check` — evaluate quota (`MAX_BRANCHES`, `MAX_PRODUCTS`, `MAX_STAFF`) or feature flag
- `GET /v1/subscriptions` — list tenant subscriptions across businesses (`PLATFORM_ADMIN`)

## Kafka Events

- **Consumes**: `business.created.v1` (from `business.events` — provisions 14-day `TRIAL` subscription)
- **Publishes**: `subscription.changed.v1`, `subscription.expiring.v1` (to `subscription.events`)
