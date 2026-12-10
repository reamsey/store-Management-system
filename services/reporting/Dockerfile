# Build from repository root: docker build -f services/reporting/Dockerfile -t store-saas/reporting .
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY platform ./platform
RUN mvn -B -f platform/pom.xml install -DskipTests

COPY services/reporting ./services/reporting
RUN mvn -B -f services/reporting/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/services/reporting/target/*.jar /app/app.jar

USER appuser
EXPOSE 8094
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
