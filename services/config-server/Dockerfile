# Build from repository root: docker build -f services/config-server/Dockerfile -t store-saas/config-server .
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY platform ./platform
RUN mvn -B -f platform/pom.xml install -DskipTests

COPY services/config-server ./services/config-server
RUN mvn -B -f services/config-server/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/services/config-server/target/*.jar /app/app.jar
COPY --from=build /workspace/services/config-server/config-repo /app/config-repo

USER appuser
EXPOSE 8888
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
