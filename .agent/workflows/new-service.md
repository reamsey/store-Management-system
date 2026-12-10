---
name: new-service
description: Scaffold a new Spring Boot 4 microservice in services/{name} using platform libraries, Flyway, Config Server, Consul, OpenAPI, Dockerfile, and Testcontainers.
---

# New Microservice Workflow (`new-service`)

Use this workflow when asked to create a new backend microservice with:
- `name`: kebab-case service name (e.g., `product`, `access-control`, `sales`)
- `port`: HTTP port (e.g., `8087`)
- `description`: concise service summary

Derive identifiers consistently:
- `{pkg}` = `{name}` with `-` removed (e.g., `access-control` -> `accesscontrol`)
- `{db}` = `{name}` with `-` replaced by `_` (e.g., `access-control` -> `access_control`)
- `{ServiceClass}` = PascalCase `{name}` + `Application` (e.g., `AccessControlApplication`)

---

## Step 1: Create `services/{name}` Maven Module & Feature Structure

1. Remove any placeholder `.gitkeep` in `services/{name}/`.
2. Create `services/{name}/pom.xml`:
   - Inherit `org.springframework.boot:spring-boot-starter-parent:4.1.3` with `<java.version>25</java.version>` and `<maven.compiler.release>25</maven.compiler.release>`.
   - Import `com.storesaas.platform:platform-bom:1.0.0-SNAPSHOT` (`<type>pom</type>`, `<scope>import</scope>`).
   - Add platform dependencies: `platform-common`, `platform-exception`, `platform-logging`, `platform-security`, `platform-validation`, `platform-web`, `platform-database`, `platform-client`, `platform-event`, `platform-openapi`.
   - Add Spring/DB dependencies: `spring-boot-starter-actuator`, `spring-cloud-starter-config`, `spring-cloud-starter-consul-discovery`, `org.postgresql:postgresql` (`runtime`), `org.mapstruct:mapstruct`.
   - Configure `maven-compiler-plugin` with `org.mapstruct:mapstruct-processor` in `<annotationProcessorPaths>` and `spring-boot-maven-plugin`.
   - Add Spring Boot 4 modular test dependencies (`<scope>test</scope>`): `spring-boot-starter-webmvc-test`, `spring-boot-starter-security-test`, `spring-boot-starter-data-jpa-test`, `org.springframework.boot:spring-boot-testcontainers`, `org.testcontainers:testcontainers-junit-jupiter`, `org.testcontainers:testcontainers-postgresql`, `org.testcontainers:testcontainers-kafka`.
   - Configure `maven-failsafe-plugin` (or surefire + failsafe for `*IT.java`) so unit tests run in `mvn test` and Testcontainers `*IT` tests run in `mvn verify`.
3. Create `services/{name}/src/main/java/com/storesaas/{pkg}/{ServiceClass}.java` (`@SpringBootApplication`).
4. Create the feature-first package structure under `com.storesaas.{pkg}.<feature>/`:
   - `api/` (REST controllers, request/response DTOs)
   - `application/` (use-case services, MapStruct mappers)
   - `domain/` (JPA entities extending `TenantBaseEntity`/`BaseEntity`, repository interfaces, domain rules)
   - `infrastructure/` (Kafka publishers/consumers, external `@HttpExchange` clients, persistence adapters)
   Never expose JPA entities from `api/`; always read `business_id` from JWT claims (`CurrentUserProvider` / `TenantContext`), never from request bodies.

## Step 2: Add Flyway V1 Migration, `application.yml`, Consul & Dockerfile

1. Create `services/{name}/src/main/resources/db/migration/V1__init.sql` (following `FlywayConventions`):
   - Create `processed_events`:
     ```sql
     CREATE TABLE IF NOT EXISTS processed_events (
         event_id UUID PRIMARY KEY,
         event_type VARCHAR(128) NOT NULL,
         processed_at TIMESTAMPTZ NOT NULL
     );
     ```
   - Add initial service business tables with `business_id VARCHAR(64) NOT NULL` (and `INDEX`), `created_at TIMESTAMPTZ NOT NULL`, `updated_at TIMESTAMPTZ NOT NULL`, `created_by VARCHAR(128)`, `updated_by VARCHAR(128)`, and `version BIGINT NOT NULL DEFAULT 0`.
2. Create `services/{name}/src/main/resources/application.yml`:
   - `server.port: {port}`
   - `spring.application.name: {name}`
   - `spring.config.import: optional:configserver:${CONFIG_SERVER_URI:http://localhost:8888}`
   - `spring.jpa.hibernate.ddl-auto: validate`, `spring.jpa.open-in-view: false`, `spring.flyway.validate-on-migrate: true`
   - `spring.cloud.consul` registration (`host: ${CONSUL_HOST:localhost}`, `port: ${CONSUL_PORT:8500}`, `discovery.service-name: ${spring.application.name}`, `prefer-ip-address: true`, `health-check-path: /actuator/health`)
   - `platform.openapi.title` and `platform.openapi.description`
   - `docker` profile override (`CONSUL_HOST: consul`)
3. Create `services/{name}/src/main/resources/logback-spring.xml` containing `<include resource="logback-spring-platform.xml"/>`.
4. Create `services/{name}/Dockerfile` (multi-stage `maven:3-eclipse-temurin-25` -> `eclipse-temurin:25-jre-alpine`, non-root user, exposing `{port}`).
5. Create `services/{name}/README.md` documenting local run, endpoints, and DB details.

## Step 3: Add Config Server File in `config-repo/`

Create or update `services/config-server/config-repo/{name}.yml` with:
- Base `server.port: {port}` and `platform.openapi` metadata (`title`, `description`)
- `dev` profile (`spring.config.activate.on-profile: dev`): `jdbc:postgresql://localhost:5432/{db}_db`, username `{db}_svc`, password `${SERVICE_DB_PASSWORD:store_saas_dev}`
- `docker` profile (`spring.config.activate.on-profile: docker`): `jdbc:postgresql://postgres:5432/{db}_db`, username `{db}_svc`, password `${SERVICE_DB_PASSWORD:store_saas_dev}`

## Step 4: Expose Health and OpenAPI Endpoints

1. Expose Actuator health (`management.endpoints.web.exposure.include: health,info`, `management.endpoint.health.probes.enabled: true`) in `application.yml`.
2. Rely on `platform-openapi` (`OpenAPI` bean with `bearerAuth` JWT scheme) and `platform-security` (which permits `/actuator/health/**`, `/v3/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html`).
3. Add a unit/MockMvc test verifying `/actuator/health`, OpenAPI bean/docs availability, and DTO/service behavior.

## Step 5: Add Testcontainers Integration Test Base Class

Create `services/{name}/src/test/java/com/storesaas/{pkg}/AbstractIntegrationTest.java`:
- Annotate with `@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = { "spring.cloud.config.enabled=false", "spring.cloud.consul.enabled=false", "spring.cloud.consul.discovery.enabled=false" })` and `@Testcontainers`.
- Define static `@Container @ServiceConnection` containers using Testcontainers 2.0 packages:
  - `org.testcontainers.postgresql.PostgreSQLContainer` (`postgres:17-alpine`)
  - `org.testcontainers.kafka.KafkaContainer` (`apache/kafka:3.8.1`)
- Add a subclass `{Service}IntegrationIT` extending `AbstractIntegrationTest` that asserts `postgres.isRunning()`, `kafka.isRunning()`, and Flyway + JPA context startup.

## Step 6: Register in Root Build and `docs/services.md`

1. Add `<module>services/{name}</module>` to root `pom.xml` (maintaining reactor order after `platform`).
2. Add or update the `{name}` row in `docs/services.md` with port, database name, user, description, and implementation status.

## Step 7: Build, Test, and Report Results

1. Run `mvn -B -f platform/pom.xml install` if platform libraries changed, then run `mvn -B -f services/{name}/pom.xml test` (and `mvn -B -f services/{name}/pom.xml verify` when Docker is available to execute `*IT` Testcontainers tests).
2. Report the exact commands run, pass/fail counts, and any skipped integration checks (per `.agent/rules/git-and-testing.md`).
