# Frontend Workspace

Angular 22 workspace using standalone components, signals, strict TypeScript, Khmer (`km`) / English (`en`) i18n, and `USD` / `KHR` currency formatting.

## Libraries

- `projects/auth`: `keycloak-js` Authorization Code + PKCE (`S256`), token refresh, `authInterceptor`, `authGuard`, `roleGuard`
- `projects/api-client`: Typed `GatewayApiClient` targeting `http://localhost:8080/api/<service>/...`
- `projects/ui`: `AppShellComponent`, `DataTableComponent`, `KpiCardComponent`, `ToastContainerComponent`, `MoneyPipe`, `UtcDatePipe`
- `projects/i18n`: `I18nService`, `TranslatePipe` (`t`), `LanguageSwitcherComponent`

## Applications

- `projects/store-owner-portal` (Port `4200`) — `OWNER` / `MANAGER` / `STOCK_KEEPER` / `ACCOUNTANT`
- `projects/pos-app` (Port `4201`) — `CASHIER` touch & barcode checkout + 80mm receipt print
- `projects/platform-admin-portal` (Port `4202`) — `PLATFORM_ADMIN` tenant/plan/user governance

## Commands

```powershell
npm install
npm run test
npm run build
```
