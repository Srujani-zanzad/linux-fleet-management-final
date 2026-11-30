# ==============================================================================
# Multi-stage Dockerfile for Fleet Management Backend (Spring Boot)
# ==============================================================================
# This Dockerfile uses a multi-stage build strategy:
#
# Stage 1 (Builder): Full Maven + JDK environment to compile the application
#   - Downloads dependencies and compiles source code
#   - Creates the final JAR artifact
#   - This stage is NOT included in the final image (saves ~600MB)
#
# Stage 2 (Runtime): Lightweight JRE-only runtime
#   - Copies only the compiled JAR from builder stage
#   - Runs the application with minimal footprint
#   - Final image size: ~200MB instead of ~800MB with single-stage build
#
# Build:   docker build -t fleet-backend:latest .
# Run:     docker run -p 8080:8080 -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/fleetdb fleet-backend:latest
# ==============================================================================

# ==============================================================================
# STAGE 1: Build Stage
# ==============================================================================
# Use Maven 3.9 with OpenJDK 17 to compile the Spring Boot application.
# This stage contains ~700MB of build tools (Maven, full JDK) that won't be
# included in the final image, keeping it lean.
FROM maven:3.9-eclipse-temurin-17 AS builder

# Set working directory for the build
WORKDIR /app

# Copy pom.xml first (and only pom.xml)
# This allows Docker to cache the dependency download layer separately.
# If only source code changes (src/), dependencies won't be re-downloaded.
COPY pom.xml .

# Download Maven dependencies into the local cache
# The -B flag runs in batch mode (non-interactive)
# This creates a separate layer for dependencies, enabling efficient caching:
# - If pom.xml unchanged → this layer is cached, saves ~2 minutes per build
# - If pom.xml changed → only re-download, don't recompile
RUN mvn dependency:go-offline -B

# Copy source code into the container
# This happens AFTER dependency download for optimal layer caching
COPY src/ src/

# Build the application
# mvn package: compile source, run tests, package into JAR
# -DskipTests: skip unit/integration tests for faster builds (optional, remove for safety)
# Creates /app/target/fleet-backend-*.jar (the production artifact)
RUN mvn package -DskipTests


# ==============================================================================
# STAGE 2: Runtime Stage
# ==============================================================================
# Use lightweight Java Runtime Environment (JRE) for the final image.
# eclipse-temurin:17-jre-alpine is only ~190MB, compared to full JDK (~500MB).
# This is the image that gets deployed and run in production.
FROM eclipse-temurin:17-jre-alpine

# Set working directory for the application
WORKDIR /app

# Copy the compiled JAR from the builder stage
# --from=builder: reference files from the previous stage
# /app/target/*.jar: the built artifact from the builder
# app.jar: rename it for clarity
# This is the ONLY artifact needed from builder; all build tools are discarded
COPY --from=builder /app/target/*.jar app.jar

# Document which port the application listens on
# (Informational only; actual port binding is -p flag at runtime)
EXPOSE 8080

# Start the Spring Boot application when the container runs
# java -jar app.jar: execute the packaged Spring Boot application
# The application will:
#   - Load configuration from application.properties
#   - Connect to PostgreSQL (SPRING_DATASOURCE_URL env var)
#   - Start the embedded Tomcat server on port 8080
#   - Begin accepting REST API requests
CMD ["java", "-jar", "app.jar"]
