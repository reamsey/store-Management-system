# Build from repository root: docker build -f services/payment/Dockerfile -t store-saas/payment .
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY platform ./platform
RUN mvn -B -f platform/pom.xml install -DskipTests

COPY services/payment ./services/payment
RUN mvn -B -f services/payment/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/services/payment/target/*.jar /app/app.jar

USER appuser
EXPOSE 8093
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
