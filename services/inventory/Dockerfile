# Build from repository root: docker build -f services/inventory/Dockerfile -t store-saas/inventory .
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY platform ./platform
RUN mvn -B -f platform/pom.xml install -DskipTests

COPY services/inventory ./services/inventory
RUN mvn -B -f services/inventory/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/services/inventory/target/*.jar /app/app.jar

USER appuser
EXPOSE 8091
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
