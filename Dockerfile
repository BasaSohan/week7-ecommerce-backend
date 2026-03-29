# =============================================================================
# Dockerfile – Multi-stage build for the E-Commerce Backend
#
# Stage 1 (builder): Compiles the source and packages the fat-JAR using Maven.
# Stage 2 (runtime): Copies only the JAR into a minimal JRE image.
#
# Multi-stage builds keep the final image lean (~200 MB vs ~600 MB for
# a single-stage build that includes Maven and the full JDK).
# =============================================================================

# ── Stage 1: Build ────────────────────────────────────────────────────────────
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /build

# Copy dependency descriptors first for better layer caching.
# Docker only re-downloads dependencies when pom.xml changes.
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy the full source tree and build (skip tests – run separately in CI)
COPY src ./src
RUN mvn clean package -DskipTests -B

# ── Stage 2: Runtime ──────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Create a non-root user for security (principle of least privilege)
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser

# Copy only the packaged JAR from the builder stage
COPY --from=builder /build/target/ecommerce-backend-*.jar app.jar

# Expose the default Spring Boot port
EXPOSE 8080

# JVM tuning flags:
#   -XX:+UseContainerSupport    honours cgroup CPU/memory limits inside Docker
#   -XX:MaxRAMPercentage=75.0   uses 75% of the container's RAM for the heap
#   -Djava.security.egd         speeds up SecureRandom on Linux (less /dev/random blocking)
ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-jar", "app.jar"]
