# Config Server

Centralized Spring Cloud Config Server (`port 8888`) serving native configuration files from `config-repo/` and registering with Consul.

## Run Locally

```bash
cd services/config-server
mvn spring-boot:run
```

Verify health and a sample config profile:
- `GET http://localhost:8888/actuator/health`
- `GET http://localhost:8888/product-service/dev`
- `GET http://localhost:8888/api-gateway/docker`
