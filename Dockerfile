# Stage 1: Build application with Maven from repository root
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /build

RUN apk add --no-cache ca-certificates curl bash maven && update-ca-certificates

ENV MAVEN_OPTS="-Xms64m -Xmx384m"

# Copy pom.xml and source code from backend directory
COPY backend/pom.xml ./
COPY backend/src src

# Build production jar
RUN mvn clean package -DskipTests -B

# Stage 2: Minimal Production JRE Image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Ensure public root CA certificates are installed and trusted for TLS connections (TiDB Cloud, Razorpay)
RUN apk add --no-cache ca-certificates && update-ca-certificates

# Create unprivileged application user
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copy built artifact
COPY --from=builder /build/target/app.jar app.jar

# Set permissions
RUN chown -R appuser:appgroup /app
USER appuser

EXPOSE 8081

ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_OPTS="-Xms128m -Xmx384m -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Dserver.port=${PORT:-8081} -jar app.jar"]
