FROM maven:3.9-eclipse-temurin-26 AS build
WORKDIR /workspace
COPY services/notificaciones-service/pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY services/notificaciones-service/src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:26-jre-jammy
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 --create-home app \
    && mkdir -p /data \
    && chown app:app /data
WORKDIR /app
COPY --from=build --chown=app:app /workspace/target/notificaciones-service-1.0.jar app.jar
USER 10001:10001
EXPOSE 8087
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
