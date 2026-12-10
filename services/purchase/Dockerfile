# Build from repository root: docker build -f services/purchase/Dockerfile -t store-saas/purchase .
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY platform ./platform
RUN mvn -B -f platform/pom.xml install -DskipTests

COPY services/purchase ./services/purchase
RUN mvn -B -f services/purchase/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/services/purchase/target/*.jar /app/app.jar

USER appuser
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
