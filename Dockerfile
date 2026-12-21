# syntax=docker/dockerfile:1.7
# One Dockerfile for every service. Build a service with:  docker build --target <service> -t streamforge/<service>:dev .

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY . .
# The cache mount keeps downloaded dependencies between builds, so only the first build is slow.
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre-jammy AS runtime
# curl is only used for container health checks, and the base image itself is pinned.
# hadolint ignore=DL3008
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system --gid 10001 app \
    && useradd --system --uid 10001 --gid app --no-create-home app
WORKDIR /app
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

FROM runtime AS api-gateway
COPY --from=build --chown=10001:10001 /workspace/api-gateway/target/api-gateway-*.jar /app/app.jar
EXPOSE 8080

FROM runtime AS catalog-service
COPY --from=build --chown=10001:10001 /workspace/catalog-service/target/catalog-service-*.jar /app/app.jar
EXPOSE 8081

FROM runtime AS playback-service
COPY --from=build --chown=10001:10001 /workspace/playback-service/target/playback-service-*.jar /app/app.jar
EXPOSE 8082

FROM runtime AS graphql-service
COPY --from=build --chown=10001:10001 /workspace/graphql-service/target/graphql-service-*.jar /app/app.jar
EXPOSE 8083

FROM runtime AS assistant-service
COPY --from=build --chown=10001:10001 /workspace/assistant-service/target/assistant-service-*.jar /app/app.jar
EXPOSE 8084
