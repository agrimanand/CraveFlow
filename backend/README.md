# CraveFlow Backend

Spring Boot backend for the CraveFlow food delivery platform.

## Requirements

- Java 21
- Maven 3.9+
- MySQL 8.0+

## Setup

1. Install Java 21 and ensure `JAVA_HOME` is set.
2. Create a MySQL database (or let the app create it):
   ```sql
   CREATE DATABASE craveflow;
   ```
3. Copy `.env.example` to `.env` and update with your credentials.
4. Set environment variables or pass them on startup.

## Running

```bash
# Using Maven wrapper
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Or with Maven
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## Build

```bash
./mvnw clean package -DskipTests
java -jar target/craveflow-backend-0.0.1-SNAPSHOT.jar
```

## API

Base URL: `http://localhost:8080/api`

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/health` | GET | Health check |
| `/actuator/health` | GET | Spring Actuator health |

## Architecture

```
com.craveflow/
├── config/        → App configuration (CORS, WebSocket, Auditing)
├── controller/    → REST API controllers
├── service/       → Business logic
├── repository/    → Data access (Spring Data JPA)
├── entity/        → JPA entities
├── dto/           → Request/Response DTOs
├── mapper/        → Entity ↔ DTO mappers
├── exception/     → Global error handling
├── security/      → JWT auth, Spring Security config
├── websocket/     → Real-time delivery tracking
└── util/          → Utilities
```

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_URL` | `jdbc:mysql://localhost:3306/craveflow...` | MySQL JDBC URL |
| `DB_USERNAME` | `root` | Database username |
| `DB_PASSWORD` | _(empty)_ | Database password |
| `SERVER_PORT` | `8080` | Server port |
| `CORS_ORIGINS` | `http://localhost:5173` | Allowed CORS origins |
| `JWT_SECRET` | _(placeholder)_ | JWT signing key (256-bit) |
| `JWT_EXPIRATION` | `86400000` | Token expiry (24h) |
