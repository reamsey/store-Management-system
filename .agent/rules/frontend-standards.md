---
trigger: always_on
---

# Frontend Standards

- **Angular Architecture**: Use standalone components, signals, lazy-loaded routes, and strict TypeScript.
- **Authentication**: Authenticate with `keycloak-js` (Authorization Code + PKCE) and attach the token via an HTTP interceptor.
- **API Calls**: Route all API calls through a typed `api-client` library to the API Gateway.
- **i18n & Currency**: Support Khmer and English localization, and `USD` and `KHR` currencies.
