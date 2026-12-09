# ==============================================================================
# Procura Backend - Production Multi-Stage Dockerfile
# Java 21 / Spring Boot 3
# ==============================================================================

# Stage 1: Build & Package Artifact
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /workspace

# Install Maven
RUN apk add --no-cache maven

# Cache dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and build production jar
COPY src src
RUN mvn clean package -DskipTests -B

# Stage 2: Minimal Production Runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Security: Create non-root system user and group
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Install curl/wget for container health checks
RUN apk add --no-cache wget

# Copy compiled JAR from builder stage
COPY --from=builder /workspace/target/*.jar /app/app.jar
RUN chown -R appuser:appgroup /app

USER appuser

# Container network & environment defaults
EXPOSE 8080
ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_OPTS="-Xms256m -Xmx1024m -XX:+UseG1GC -Djava.security.egd=file:/dev/./urandom"

# Container Healthcheck using enhanced /api/health endpoint
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/api/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
