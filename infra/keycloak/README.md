# Keycloak Local Configuration (`store-saas`)

`store-saas-realm.json` is imported automatically on container startup via `start-dev --import-realm` in `infra/docker-compose.yml`.

## Realm Summary
- **Realm**: `store-saas`
- **Token Lifespans**: Access token `300s` (5 minutes), SSO idle/max session (refresh token) `1800s` (30 minutes).
- **PKCE Public Clients** (`S256`, Authorization Code flow):
  - `store-owner-portal` (`http://localhost:4200/*`)
  - `pos-app` (`http://localhost:4201/*`)
  - `platform-admin-portal` (`http://localhost:4202/*`)
- **CLI Testing Client**: `dev-cli` (public client with Direct Access Grants enabled for `curl` testing).
- **Realm Roles**: `PLATFORM_ADMIN`, `OWNER`, `MANAGER`, `CASHIER`, `STOCK_KEEPER`, `ACCOUNTANT`.
- **Custom Access Token Claims** (via `tenant-claims` scope):
  - `business_id` (`String`)
  - `branch_ids` (`String[]`, multivalued)

## Seed Users
All seed users share password `Password123!` and seed `business_id` `11111111-1111-1111-1111-111111111111`:

| Username | Role | `branch_ids` |
| --- | --- | --- |
| `admin` | `PLATFORM_ADMIN` | `22222222-2222-2222-2222-222222222221`, `22222222-2222-2222-2222-222222222222` |
| `owner` | `OWNER` | `22222222-2222-2222-2222-222222222221`, `22222222-2222-2222-2222-222222222222` |
| `manager` | `MANAGER` | `22222222-2222-2222-2222-222222222221` |
| `cashier` | `CASHIER` | `22222222-2222-2222-2222-222222222221` |
| `stockkeeper` | `STOCK_KEEPER` | `22222222-2222-2222-2222-222222222221` |
| `accountant` | `ACCOUNTANT` | `22222222-2222-2222-2222-222222222221`, `22222222-2222-2222-2222-222222222222` |

## Fetching a Token with `curl`

### Bash / Git Bash
```bash
TOKEN=$(curl -s -X POST "http://localhost:8180/realms/store-saas/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=dev-cli" \
  -d "grant_type=password" \
  -d "username=owner" \
  -d "password=Password123!" | jq -r .access_token)

# Call API Gateway with the token
curl -i -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/product-service/v1/products
```

### PowerShell
```powershell
$resp = Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8180/realms/store-saas/protocol/openid-connect/token" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body "client_id=dev-cli&grant_type=password&username=owner&password=Password123!"

$token = $resp.access_token
curl.exe -i -H "Authorization: Bearer $token" http://localhost:8080/api/product-service/v1/products
```

> **Note**: Keycloak skips `--import-realm` if `store-saas` already exists in the `keycloak_data` volume. To re-import after changes, run `docker compose -f infra/docker-compose.yml down -v` and `up -d`.
