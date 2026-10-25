# CraveFlow — Production-Grade Food Delivery & Real-Time Tracking Platform

CraveFlow is an enterprise-grade full-stack food delivery application built with **Spring Boot 3.3.2**, **Java 21/25**, **React 19**, **TypeScript**, and **Tailwind CSS v4**. It features real-time GPS telemetry, STOMP/WebSocket tracking, verified sandbox payment processing, and dedicated role-based portals for Customers, Restaurant Owners, Delivery Partners, and Platform Admins.

---

## 🌟 Key Features

1. **Complete Customer Ordering Journey**
   - Public restaurant and categorized menu discovery.
   - Dynamic cart management with server-side price recalculation (client prices are never trusted).
   - Address validation with haversine distance checks ($\le$ 15 km limit).
   - Checkout with idempotency safeguards and instant sandbox payment simulation.

2. **Real-Time GPS Delivery Tracking**
   - STOMP over SockJS WebSocket channel with JWT subscription-level authorization (`/topic/orders/{id}/**`).
   - Interactive Leaflet map displaying restaurant, rider, and dropoff pins with dynamic viewport bounding.
   - Live GPS telemetry broadcast over WebSocket topics (`/topic/orders/{orderId}/tracking`).
   - Telemetry simulation mode: interpolate movement between restaurant and customer dropoff for demos; production clients push real hardware coordinates via REST endpoint.

3. **Role-Based Portals & Dashboards**
   - **Customer Portal**: Restaurant browsing, cart, order history, live order tracking with ETA.
   - **Restaurant Owner Portal (`/restaurant-dashboard`)**: Incoming order lifecycle transitions (`CONFIRMED` $\to$ `PREPARING` $\to$ `READY_FOR_PICKUP`), store open/close toggle, in-stock item availability toggles.
   - **Delivery Partner Portal (`/delivery-dashboard`)**: Available pickup pool, 1-click assignment acceptance, status transitions (`PICKED_UP` $\to$ `OUT_FOR_DELIVERY` $\to$ `DELIVERED`), and interactive demo GPS simulation controller.
   - **Admin Operations Center (`/admin`)**: Platform telemetry, registered user metrics, gross merchandise volume (GMV across all non-cancelled orders), active restaurant fleet counts, and live transaction ledger.

4. **Security & Authorization**
   - Stateless JWT authentication with BCrypt password hashing.
   - Role-Based Access Control (`CUSTOMER`, `RESTAURANT_OWNER`, `DELIVERY_PARTNER`, `ADMIN`).
   - Strict IDOR (Insecure Direct Object Reference) prevention on orders, delivery telemetry, and payments.
   - WebSocket subscription authorization interceptor preventing unauthorized topic eavesdropping.
   - Production profile isolation: demo database seeder is disabled in `prod` mode (`@Profile("!prod")`).

---

## 🏗️ Architecture & Stack

```
┌─────────────────────────────────────────────────────────────┐
│                      Client Layer                           │
│   React 19 + TypeScript + Vite + Tailwind CSS + Leaflet     │
└──────────────┬──────────────────────────────┬───────────────┘
               │ HTTP REST APIs               │ STOMP / SockJS
               ▼                              ▼
┌─────────────────────────────────────────────────────────────┐
│                   Spring Boot 3.3.2                         │
│  - Spring Security + JWT Filter + STOMP Channel Interceptor │
│  - REST Controllers (Context Path: /api)                    │
│  - Service Layer (Business Logic & Access Control)          │
│  - Spring Data JPA + Hibernate                              │
└──────────────────────────────┬──────────────────────────────┘
                               │
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                      Database Layer                         │
│   - Local/Dev: In-Memory H2 (MySQL Mode) or MySQL 8.0+      │
│   - Production: MySQL 8.0+ / PostgreSQL (HikariCP Pooled)   │
└─────────────────────────────────────────────────────────────┘
```

---

## 🚀 Quick Start Guide

### Prerequisites
- **Java**: OpenJDK 21 or OpenJDK 25 (Set `JAVA_HOME`)
- **Node.js**: v18+ & npm
- **Maven Wrapper**: Included (`mvnw.cmd` on Windows, `./mvnw` on Linux/macOS)

### 1. Start the Backend
The backend defaults to the `local` profile using in-memory H2 (MySQL syntax mode), pre-seeded with 14 restaurants and test accounts:

**Windows PowerShell:**
```powershell
$env:JAVA_HOME = "C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\jbr" # or your JDK path
cd backend
.\mvnw.cmd spring-boot:run
```

**Linux / macOS:**
```bash
cd backend
./mvnw spring-boot:run
```

The backend starts on `http://localhost:8081` with context path `/api`:
- **Health Check**: `http://localhost:8081/api/health`
- **Swagger / OpenAPI**: `http://localhost:8081/api/swagger-ui/index.html`

### 2. Start the Frontend
```bash
cd frontend
npm install
npm run dev
```

The frontend starts on `http://localhost:5173`. Vite automatically proxies `/api` and `/api/ws` (WebSocket) to `http://localhost:8081`.

---

## 🔑 Pre-Seeded Test Credentials

All test accounts share the password: `password123`

| Role | Email | Password | Primary Portal |
| :--- | :--- | :--- | :--- |
| **Customer** | `testuser@example.com` | `password123` | Storefront & Order Tracking (`/orders`) |
| **Restaurant Owner** | `owner@example.com` | `password123` | Store Portal (`/restaurant-dashboard`) |
| **Delivery Partner** | `delivery@example.com` | `password123` | Delivery Portal (`/delivery-dashboard`) |
| **Platform Admin** | `admin@example.com` | `password123` | Admin Operations Center (`/admin`) |

---

## 📡 Live Telemetry & WebSocket Protocol

### STOMP Connection
- **Endpoint**: `/api/ws` (SockJS fallback enabled)
- **Authentication**: JWT token sent via STOMP `CONNECT` headers:
  ```json
  { "Authorization": "Bearer <jwt-token>" }
  ```

### Subscriptions
- `/topic/orders/{orderId}/status` — Real-time order lifecycle changes (`CONFIRMED`, `PREPARING`, `READY_FOR_PICKUP`, `PICKED_UP`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED`).
- `/topic/orders/{orderId}/tracking` — Live GPS coordinates, rider details, and ETA updates.

### Subscription Authorization
WebSocket subscriptions are strictly verified in `StompSecurityChannelInterceptor`. Only the authenticated customer who placed the order, the restaurant owner whose kitchen is preparing it, the assigned delivery rider, or an admin can subscribe. Unauthorized subscription attempts are rejected with `AccessDeniedException`.

---

## 💳 Sandbox Payment Architecture
- Endpoint: `POST /api/payments/sandbox`
- Validates order ownership and ensures the payment amount strictly matches the server-calculated order total.
- Automatically generates a unique transaction reference (e.g., `TXN-673E4A7AC31B`).
- Marks the payment `SUCCESS` and records timestamps without third-party payment gateway costs.

> [!NOTE]
> All sandbox payments in CraveFlow are simulated. No real currency is charged.

---

## 🧭 GPS Telemetry & Simulation Disclosure

- **Demo / Simulation Mode**: In the delivery rider dashboard (`/delivery-dashboard`), clicking "Start GPS Movement" generates smooth coordinate interpolation between the restaurant latitude/longitude and customer delivery address. Coordinates are broadcast to the STOMP broker topic `/topic/orders/{orderId}/tracking`.
- **Production Mode**: In real deployments, mobile or device clients push hardware GPS updates via `PATCH /api/delivery/tracking/{orderId}/location` with `{ "latitude": ..., "longitude": ... }`.

---

## 📋 Key REST API Endpoints

### Authentication (`/api/auth`)
- `POST /api/auth/register` — Register a customer account
- `POST /api/auth/login` — Login and receive JWT access & refresh tokens
- `POST /api/auth/register/delivery-partner` — Register as a delivery rider

### Restaurants & Menus (`/api/restaurants`)
- `GET /api/restaurants` — Public paginated restaurant discovery with search and cuisine filtering
- `GET /api/restaurants/{id}` — Restaurant detail
- `GET /api/restaurants/{id}/menu` — Menu categories and food items
- `GET /api/restaurants/me` — Authenticated owner's restaurant profile
- `PATCH /api/restaurants/{id}/status` — Toggle restaurant open/close

### Cart (`/api/cart`)
- `GET /api/cart` — Get authenticated customer's cart
- `POST /api/cart/items` — Add food item to cart
- `PATCH /api/cart/items/{id}` — Update item quantity
- `DELETE /api/cart/items/{id}` — Remove item from cart
- `DELETE /api/cart` — Clear cart

### Orders (`/api/orders`)
- `POST /api/orders` — Place order from current cart (server-side total computation)
- `GET /api/orders` — Get authenticated customer's order history
- `GET /api/orders/{id}` — Order details
- `PATCH /api/orders/{id}/status` — Transition order lifecycle state (owner/rider/admin)
- `POST /api/orders/{id}/cancel` — Cancel eligible order
- `GET /api/orders/restaurant/{restaurantId}` — Get restaurant orders

### Delivery & Tracking (`/api/delivery` & `/api/orders/{id}/tracking`)
- `GET /api/delivery/available` — Available orders ready for rider assignment
- `POST /api/delivery/orders/{orderId}/accept` — Accept delivery assignment
- `GET /api/delivery/my-deliveries` — Authenticated rider's active deliveries
- `PATCH /api/delivery/tracking/{orderId}/location` — Broadcast updated GPS coordinate
- `GET /api/orders/{orderId}/tracking` — Get live tracking snapshot

### Payments (`/api/payments`)
- `POST /api/payments/sandbox` — Authorize sandbox payment
- `GET /api/payments/{id}` — Get payment details
- `GET /api/payments/order/{orderId}` — Get payment by order ID

### Admin Operations (`/api/admin`)
- `GET /api/admin/dashboard` — Platform metrics: total orders, GMV revenue, restaurant fleet, recent transactions

---

## 🧪 Verification & Automated Testing

### 1. Run Complete Backend Test Suite (318 Tests)
```powershell
$env:JAVA_HOME = "C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\jbr"
cd backend
.\mvnw.cmd test
```
All 318 unit and integration tests execute with 0 failures and 0 errors:
- Controller security & validation tests
- Service business logic & order calculation tests
- STOMP WebSocket authorization tests
- Data mapping and entity tests

### 2. Frontend TypeScript Check & Production Build
```powershell
cd frontend
npm.cmd run build
```
Executes `tsc -b && vite build` verifying strict TypeScript typings and producing minified production bundle in `dist/`.

### 3. Complete End-to-End User Journey (9 Stages)
With backend and frontend running:
```powershell
powershell -ExecutionPolicy Bypass -File .\test-e2e.ps1
```
Executes the full automated workflow:
1. Public restaurant & menu discovery
2. Customer login
3. Cart add & total price recalculation
4. Address selection & order placement
5. Sandbox payment authorization
6. Restaurant owner lifecycle transitions (`CONFIRMED` $\to$ `PREPARING` $\to$ `READY_FOR_PICKUP`)
7. Delivery rider assignment & GPS telemetry update
8. Customer tracking state verification
9. Platform admin dashboard GMV verification

---

## 🚢 Production Deployment Readiness

### Recommended Database
For production environments, **do not use in-memory H2**. Deploy a managed **MySQL 8.0+** or **PostgreSQL 15+** database with:
- Connection pooling via HikariCP (`spring.datasource.hikari.maximum-pool-size: 20`)
- Schema validation (`spring.jpa.hibernate.ddl-auto: validate`)
- Database migrations managed via Flyway or Liquibase

### Environment Variables (.env)
Use `.env.example` as a template. Set the following variables in production:

| Variable | Description | Example |
| :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Active Spring profile | `prod` |
| `SERVER_PORT` | HTTP port | `8081` |
| `DB_URL` | JDBC database URL | `jdbc:mysql://db.prod.internal:3306/craveflow?useSSL=true` |
| `DB_USERNAME` | Database user | `craveflow_app` |
| `DB_PASSWORD` | Strong database password | `...` |
| `CORS_ORIGINS` | Allowed web origins | `https://craveflow.example.com` |
| `JWT_SECRET` | 256-bit Base64 secret key | `...` |
| `JWT_EXPIRATION` | Access token TTL in ms | `86400000` (24h) |
| `VITE_API_BASE_URL` | Frontend API URL | `https://api.craveflow.example.com/api` |
| `VITE_WS_URL` | Frontend WebSocket URL | `https://api.craveflow.example.com/api/ws` |

### Production Build & Launch
1. **Backend**:
   ```bash
   cd backend
   ./mvnw clean package -DskipTests
   java -Dspring.profiles.active=prod -jar target/craveflow-backend-0.0.1-SNAPSHOT.jar
   ```
2. **Frontend**:
   ```bash
   cd frontend
   npm run build
   # Serve the `dist/` directory using Nginx, Caddy, or a CDN
   ```

### Health Check & Troubleshooting
- **Liveness/Readiness probe**: `GET /api/health` returns `{"service":"CraveFlow Backend","status":"UP"}` with HTTP 200.
- **Port Conflict**: Check listening processes with `Get-NetTCPConnection -LocalPort 8081` (Windows) or `lsof -i :8081` (Linux).
- **CORS Issues**: Ensure `CORS_ORIGINS` includes the exact scheme and domain of the frontend.

---

## 🎯 Placement / Interview Demo Checklist

When demonstrating CraveFlow:
1. **Discovery**: Open `http://localhost:5173`. Browse restaurants, search for sushi or burgers, view detailed menus.
2. **Order Placement**: Log in as `testuser@example.com` / `password123`. Add items to cart. Observe server-side calculated totals, taxes, and delivery fee. Complete checkout.
3. **Sandbox Payment**: Proceed to pay. Instant authorization occurs with simulated transaction reference.
4. **Kitchen Workflow**: In a separate browser tab, log in as `owner@example.com` / `password123`. Open `/restaurant-dashboard`. Observe the new order appear. Advance through `CONFIRMED` $\to$ `PREPARING` $\to$ `READY_FOR_PICKUP`.
5. **Rider Assignment & Live Telemetry**: In a third tab, log in as `delivery@example.com` / `password123`. Open `/delivery-dashboard`. Accept the available assignment. Start GPS movement.
6. **Live Map Tracking**: Switch back to the customer tab (`/orders/{id}/track`). Watch the interactive Leaflet map update in real time as the rider coordinates move toward the destination over STOMP WebSocket.
7. **Admin Metrics**: Open `/admin` logged in as `admin@example.com` / `password123`. Inspect the updated platform GMV revenue, total orders, and transaction log.
