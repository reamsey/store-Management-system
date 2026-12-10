# Build from repository root: docker build -f services/sales/Dockerfile -t store-saas/sales .
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY platform ./platform
RUN mvn -B -f platform/pom.xml install -DskipTests

COPY services/sales ./services/sales
RUN mvn -B -f services/sales/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/services/sales/target/*.jar /app/app.jar

USER appuser
EXPOSE 8092
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
