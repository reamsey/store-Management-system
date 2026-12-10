# Build from repository root: docker build -f services/reference-data/Dockerfile -t store-saas/reference-data .
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY platform ./platform
RUN mvn -B -f platform/pom.xml install -DskipTests

COPY services/reference-data ./services/reference-data
RUN mvn -B -f services/reference-data/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/services/reference-data/target/*.jar /app/app.jar

USER appuser
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
