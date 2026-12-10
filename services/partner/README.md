# Partner Service

Suppliers, customers, contact persons, and POS customer quick-create directory for Store Management SaaS.

- **Port**: `8089`
- **Database**: `partner_db` (user: `partner_svc`)
- **Gateway Prefix**: `/api/partner/**`

## Local Run

```powershell
mvn -B -f services/partner/pom.xml spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Endpoints

- `GET/POST/PUT /v1/partners/suppliers` & `/v1/partners/suppliers/{id}` — supplier CRUD & search (`q` matches code/name/phone)
- `GET/POST /v1/partners/suppliers/{id}/contacts` — supplier contact persons
- `GET/POST/PUT /v1/partners/customers` & `/v1/partners/customers/{id}` — customer CRUD & search (`q` matches code/name/phone)
- `POST /v1/partners/customers/quick` — quick-create customer endpoint for POS cashiers
- `GET/POST /v1/partners/customers/{id}/contacts` — customer contact persons

## Kafka Events

- **Publishes**: `partner.created.v1`, `partner.updated.v1` (to `partner.events`)
