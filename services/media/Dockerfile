# Build from repository root: docker build -f services/media/Dockerfile -t store-saas/media .
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY platform ./platform
RUN mvn -B -f platform/pom.xml install -DskipTests

COPY services/media ./services/media
RUN mvn -B -f services/media/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/services/media/target/*.jar /app/app.jar

USER appuser
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
