# ---------------------------------------------------------------
# TaxiFlow - multi-stage Docker build
# Stage 1 builds the JAR with Maven + JDK 17.
# Stage 2 runs it on a small Java 17 runtime image.
# ---------------------------------------------------------------

# ---------- Stage 1: build ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# Download dependencies first so they are cached between builds
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# Tests already run in the Jenkins "Test" stage, so skip them here
RUN mvn -B -q package -DskipTests

# ---------- Stage 2: run ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Run as a non-root user
RUN addgroup -S taxiflow && adduser -S taxiflow -G taxiflow
COPY --from=build /build/target/taxiflow.jar app.jar
USER taxiflow

EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"UP"' || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
