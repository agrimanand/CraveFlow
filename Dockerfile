# Stage 1: Build application with Maven and Java 21 from repository root
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

ENV MAVEN_OPTS="-Xms64m -Xmx384m -Djava.net.preferIPv4Stack=true"

# Configure Google-hosted Maven Central mirror to avoid HTTP 429 errors
RUN mkdir -p /root/.m2 && printf '%s\n' \
    '<settings xmlns="http://maven.apache.org/SETTINGS/1.2.0">' \
    '  <mirrors>' \
    '    <mirror>' \
    '      <id>google-maven-central</id>' \
    '      <mirrorOf>*</mirrorOf>' \
    '      <url>https://maven-central.storage-download.googleapis.com/maven2</url>' \
    '    </mirror>' \
    '  </mirrors>' \
    '</settings>' > /root/.m2/settings.xml

# Copy pom.xml and source code from backend directory
COPY backend/pom.xml ./
COPY backend/src src

# Build production jar with retry and snapshot/release model resolution update
RUN mvn -s /root/.m2/settings.xml clean package -DskipTests -B -U -Dmaven.wagon.http.retryHandler.count=5

# Stage 2: Minimal Production JRE Image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Install trusted CA certificates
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
