# Multi-stage Production Dockerfile for Notification Microservice (Spring Boot 4.2.0 / Java 21 LTS, Non-Root)
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

COPY pom.xml ./
COPY libs/ libs/
COPY modules/ modules/
COPY platform-app/ platform-app/
COPY services/ services/

RUN mvn -B -DskipTests -pl services/notification-service -am package

FROM eclipse-temurin:21-jre-alpine AS runtime
RUN addgroup -S appgroup && adduser -S appuser -G appgroup && apk add --no-cache wget
WORKDIR /app
COPY --from=builder --chown=appuser:appgroup /build/services/notification-service/target/notification-service-*.jar /app/app.jar

USER appuser
EXPOSE 8082

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8082/actuator/health/readiness | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]