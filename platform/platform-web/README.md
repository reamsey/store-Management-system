# platform-web

Standard API response wrappers, pagination models, and REST conventions.

## Provided Components
- `ApiResponse<T>` — consistent response envelope (`success`, `data`, `message`, `timestamp`, `correlationId`).
- `PageResponse<T>` — standardized pagination response metadata (`content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last`).
- `PageRequestParams` — bounded pagination/sorting parameters (`0 <= page`, `1 <= size <= 100`).
- `WebConventions` — shared `/api/v1` prefix and `Idempotency-Key` header constants.
