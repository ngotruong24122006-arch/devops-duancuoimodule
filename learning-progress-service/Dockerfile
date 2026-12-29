# syntax=docker/dockerfile:1
# Build context = thư mục gốc repo:  docker build -f learning-progress-service/Dockerfile -t olp/learning-progress-service .
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle gradle.properties ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --version --no-daemon
COPY common-web common-web
COPY config-server config-server
COPY discovery-server discovery-server
COPY api-gateway api-gateway
COPY user-service user-service
COPY course-service course-service
COPY enrollment-service enrollment-service
COPY learning-progress-service learning-progress-service
COPY assessment-service assessment-service
COPY notification-service notification-service
RUN ./gradlew :learning-progress-service:bootJar -x test --no-daemon --console=plain

FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache curl tzdata \
    && addgroup -S olp && adduser -S olp -G olp
WORKDIR /app
COPY --from=build --chown=olp:olp /workspace/learning-progress-service/build/libs/app.jar app.jar
USER olp
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError -Djava.security.egd=file:/dev/./urandom" \
    TZ=UTC
EXPOSE 8084
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=5 \
    CMD curl -fs http://localhost:8084/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
