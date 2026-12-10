# Build from repository root: docker build -f services/partner/Dockerfile -t store-saas/partner .
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY platform ./platform
RUN mvn -B -f platform/pom.xml install -DskipTests

COPY services/partner ./services/partner
RUN mvn -B -f services/partner/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/services/partner/target/*.jar /app/app.jar

USER appuser
EXPOSE 8089
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
