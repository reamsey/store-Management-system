# Build from repository root: docker build -f services/subscription/Dockerfile -t store-saas/subscription .
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY platform ./platform
RUN mvn -B -f platform/pom.xml install -DskipTests

COPY services/subscription ./services/subscription
RUN mvn -B -f services/subscription/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/services/subscription/target/*.jar /app/app.jar

USER appuser
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
