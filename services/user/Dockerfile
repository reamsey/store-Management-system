# Build from repository root: docker build -f services/user/Dockerfile -t store-saas/user .
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY platform ./platform
RUN mvn -B -f platform/pom.xml install -DskipTests

COPY services/user ./services/user
RUN mvn -B -f services/user/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/services/user/target/*.jar /app/app.jar

USER appuser
EXPOSE 8096
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
