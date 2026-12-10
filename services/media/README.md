# Media Service

MinIO/S3 asset upload, image thumbnail generation, pre-signed URLs, and PostgreSQL metadata registry for Store Management SaaS.

- **Port**: `8086`
- **Database**: `media_db` (user: `media_svc`)
- **Gateway Prefix**: `/api/media/**`

## Local Run

```powershell
mvn -B -f services/media/pom.xml spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## Endpoints

- `POST /v1/media/upload` — upload file via multipart form-data (validates type & size, generates thumbnails for images, prefixes keys by `business_id`)
- `POST /v1/media/presign-upload` — create metadata entry and return time-limited S3 pre-signed PUT URL
- `GET /v1/media` — paged list of tenant media assets
- `GET /v1/media/{id}` — get asset metadata and time-limited download URLs
- `GET /v1/media/{id}/download-url` — issue fresh time-limited pre-signed GET URLs
- `DELETE /v1/media/{id}` — delete S3 object/thumbnail and mark asset deleted

## Kafka Events

- **Publishes**: `media.uploaded.v1`, `media.deleted.v1` (to `media.events`)
