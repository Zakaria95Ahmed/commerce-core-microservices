# Multi-stage Production Dockerfile for Core Platform Service (Spring Boot 4.2.0 / Java 21 LTS, Non-Root)
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

COPY pom.xml ./
COPY libs/ libs/
COPY modules/ modules/
COPY platform-app/ platform-app/
COPY services/ services/

RUN mvn -B -DskipTests -pl platform-app -am package

FROM eclipse-temurin:21-jre-alpine AS runtime
RUN addgroup -S appgroup && adduser -S appuser -G appgroup \
    && apk add --no-cache wget ttf-dejavu fontconfig

WORKDIR /app
RUN mkdir -p /app/storage/media /app/storage/exports && chown -R appuser:appgroup /app

COPY --from=builder --chown=appuser:appgroup /build/platform-app/target/platform-app-*.jar /app/app.jar

USER appuser
EXPOSE 8081

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget -qO- http://127.0.0.1:${SERVER_PORT:-8080}/actuator/health/readiness | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]