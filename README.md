# CraveFlow — Full-Stack Food Delivery Platform (Shahbad Markanda Edition)

[![Java](https://img.shields.io/badge/Java-21%20LTS-orange.svg)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.2-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-19-blue.svg)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.7-blue.svg)](https://www.typescriptlang.org/)
[![Vite](https://img.shields.io/badge/Vite-8.2-purple.svg)](https://vitejs.dev/)
[![Tailwind CSS](https://img.shields.io/badge/Tailwind%20CSS-v4-38B2AC.svg)](https://tailwindcss.com/)
[![Operational Location](https://img.shields.io/badge/Operational%20Location-Shahbad%20Markanda%20(136135)-emerald.svg)]()
[![GPS Status](https://img.shields.io/badge/GPS%20Tracking-Completely%20Removed-lightgrey.svg)]()
[![Order Timeline](https://img.shields.io/badge/Timeline-6--Stage%20Deterministic-blue.svg)]()
[![Unit Tests](https://img.shields.io/badge/Backend%20Tests-335%20Passing-success.svg)]()

CraveFlow is a full-stack, enterprise-grade food delivery application inspired by Zomato and Swiggy, engineered with **Spring Boot 3.3.2**, **Java 21 LTS**, **React 19**, **TypeScript**, and **Tailwind CSS v4**.

Initial operational deployment: **Shahbad Markanda, Haryana, India — PIN Code 136135**.

---

## 📑 Table of Contents
- [Architecture & Tech Stack](#-architecture--tech-stack)
- [Zero-GPS & Privacy-First Architecture](#-zero-gps--privacy-first-architecture)
- [Shahbad Markanda Location & Address System](#-shahbad-markanda-location--address-system)
- [Restaurant Discovery & Authentic Menus](#-restaurant-discovery--authentic-menus)
- [Key Features & Role Portals](#-key-features--role-portals)
- [Deep-Dive Technical Design](#-deep-dive-technical-design)
  - [1. Cart Synchronization & Concurrency Control](#1-cart-synchronization--concurrency-control)
  - [2. Zero-Trust Server-Side Pricing Engine](#2-zero-trust-server-side-pricing-engine)
  - [3. ACID Transactional Order Placement](#3-acid-transactional-order-placement)
  - [4. Security, RBAC & IDOR Prevention](#4-security-rbac--idor-prevention)
  - [5. Real-Time WebSocket Order Status Stream](#5-real-time-websocket-order-status-stream)
  - [6. Admin Operations Center & Order Supervision](#6-admin-operations-center--order-supervision)
- [Placement & Interview Talking Points (10–12 LPA Guide)](#-placement--interview-talking-points-1012-lpa-guide)
- [Quick Start & Setup Instructions](#-quick-start--setup-instructions)
- [Pre-Seeded Credentials](#-pre-seeded-credentials)
- [Verification & Automated Test Suite](#-verification--automated-test-suite)
- [Key REST API Specifications](#-key-rest-api-specifications)
- [Production Deployment & Configuration](#-production-deployment--configuration)

---

## 🏗️ Architecture & Tech Stack

```mermaid
flowchart TD
    subgraph Client ["Client Layer (React 19 + TypeScript + Vite)"]
        UI[Tailwind CSS v4 + Lucide Icons]
        Context[Auth, Cart, Location Contexts]
        Timeline[6-Stage Order Status Timeline]
        GuestStore[(LocalStorage / Guest Cart)]
    end

    subgraph Security ["Security & Gateway Layer"]
        Filter[JwtAuthenticationFilter]
        Entry[SecurityFilterChain / CORS Engine]
        StompAuth[StompSecurityChannelInterceptor]
    end

    subgraph Backend ["Spring Boot 3.3.2 Modular Backend"]
        Controllers[REST Controllers /api]
        Services[Service Layer: OrderService, CartService, PricingService, CatalogSeederService]
        Broker[SimpleBroker WebSocket STOMP Broker]
        Repos[Spring Data JPA Repositories]
    end

    subgraph Storage ["Database Layer"]
        DB[(MySQL 8.0+ / In-Memory H2 MySQL Mode)]
    end

    UI <--> Context
    Context <--> GuestStore
    Context -- HTTP REST --> Filter --> Controllers --> Services --> Repos --> DB
    Timeline -- WebSocket STOMP over SockJS --> StompAuth --> Broker
    Services -- Real-Time Status Broadcast --> Broker
```

### Core Technologies
- **Backend**: Spring Boot 3.3.2, Java 21 LTS, Spring Security 6, Spring Data JPA, Hibernate ORM 6.5, Jakarta Validation, Lombok.
- **Frontend**: React 19, TypeScript 5.7, Vite 8, Tailwind CSS v4, Lucide React, Framer Motion.
- **Real-Time Communication**: Spring WebSocket (`@EnableWebSocketMessageBroker`), STOMP over SockJS, channel-level subscription authorization (`/topic/orders/{orderId}/status`).
- **Database & Persistence**: In-memory H2 (MySQL Mode) for instant zero-dependency local development; MySQL 8.0+ with HikariCP connection pooling for production.
- **Testing**: JUnit 5, Mockito, Spring Boot Test, MockMvc, AssertJ, PowerShell Automated End-to-End Test Harness.

---

## 📍 Zero-GPS & Privacy-First Architecture

In strict adherence to project specifications:
- **No Leaflet maps**: All map dependencies (`leaflet`, `react-leaflet`, `@types/leaflet`), map canvases, and OpenStreetMap tiles were completely removed.
- **No Browser Geolocation**: `navigator.geolocation` and GPS permission dialogs are completely disabled. No user location is probed via browser APIs.
- **Deterministic 6-Stage Order Timeline**: Order tracking displays a responsive, visual status timeline:
  $$\text{PLACED} \longrightarrow \text{CONFIRMED} \longrightarrow \text{PREPARING} \longrightarrow \text{READY\_FOR\_PICKUP} \longrightarrow \text{OUT\_FOR\_DELIVERY} \longrightarrow \text{DELIVERED}$$
  (or $\text{CANCELLED}$ with automatic refund notice).
- **Real-Time Lifecycle Broadcast**: The client subscribes to `/topic/orders/{orderId}/status` over WebSocket STOMP, updating steps live without polling.
- **Fair Flat Delivery Pricing**: Delivery fees within Shahbad Markanda are flat/restaurant-configured (e.g. ₹20–₹35, waived for orders $\ge$ ₹499), replacing distance-based GPS pricing.

---

## 🏘️ Shahbad Markanda Location & Address System

CraveFlow operates initially and exclusively in **Shahbad Markanda, Haryana, PIN Code 136135**:
- **Supported Localities**: Model Town, Sadar Bazar, Ladwa Road, GT Road, Barara Road, Subhash Nagar, Mohan Nagar, Railway Station Road, HUDA Sector 1, Peace Colony, Vishwakarma Colony, etc.
- **Location Modal**: Quick 1-click locality selector and detailed manual address entry (House/Flat No., Street/Colony, Locality, Landmark, PIN 136135).
- **Serviceability Enforcement**: Addresses with invalid PIN codes outside 136135 are validated and rejected gracefully.
- **Address Book Management**: Customers can save, edit, and delete multiple addresses labeled as Home, Work, or Other in their profile and select any saved address during checkout.

---

## 🍽️ Restaurant Discovery & Authentic Menus

The platform seeds and supports authentic Shahbad Markanda demo dining options:

1. **Markanda Highway Dhaba (Demo)** — Near Markanda Bridge, GT Road (Dal Makhani, Paneer Butter Masala, Amritsari Kulcha, Butter Naans, Tandoori Roti).
2. **Sardar Ji De Chole Bhature (Demo)** — Main Market, Sadar Bazar (Special Paneer Chole Bhature, Aloo Puri Thali, Lassi Malai Maar Ke, Samosa Chaat).
3. **Royal Sweet Palace (Demo)** — Shop 14, Ladwa Road (Hot Jalebi with Rabri, Rasmalai, Kaju Katli, Motichoor Ladoo, Dhokla).
4. **The Pizza Hearth (Demo)** — Opposite Community Center, Model Town (Farmhouse Supreme Pizza, Paneer Makhani Pizza, Cheesy Garlic Bread, Choco Lava Cake).
5. **Chowk Chaat Corner (Demo)** — Near Aggarwal Dharamshala, Subhash Nagar (Dahi Bhalla Papdi Chaat, Golgappe / Pani Puri, Butter Pav Bhaji, Aloo Tikki).
6. **Golden Wok Chinese (Demo)** — Barara Road Chowk (Veg Hakka Noodles, Chilli Paneer Gravy, Crispy Veg Spring Rolls, Honey Chilli Potato, Momos).
7. **Pind Di Rasoi (Demo)** — Mohan Nagar Main Street (Special Punjabi Thali, Sarson Ka Saag & Makki Roti, Shahi Paneer Thali, Dal Tadka).
8. **Dosa Junction (Demo)** — Station Road, Near Railway Crossing (Masala Dosa Classic, Mysore Butter Masala Dosa, Idli Sambar, Medu Vada, Filter Coffee).

---

## 🌟 Key Features & Role Portals

| Portal / Module | Capabilities |
| :--- | :--- |
| **Customer Storefront** | Shahbad locality selector, restaurant discovery, cuisine filters, vegetarian toggle, instant search, food item modal with ingredient list. |
| **Cart & Checkout** | LocalStorage guest cart, atomic login migration, single-restaurant enforcement, coupon engine (`CRAVE20`, `WELCOME150`), address selector, Cash on Delivery & Razorpay sandbox. |
| **Order Status Tracker** | Visual 6-stage lifecycle timeline, dynamic ETA indicator, cancel order option, live WebSocket status reception over `/topic/orders/{id}/status`. |
| **Restaurant Owner Portal** | View kitchen orders, transition orders (`CONFIRMED` $\to$ `PREPARING` $\to$ `READY_FOR_PICKUP`), toggle store open/closed, toggle food item availability in real-time. |
| **Delivery Partner Portal** | Unassigned order dispatch pool, 1-click delivery claim, streamlined execution flow (`PICKED_UP` $\to$ `OUT_FOR_DELIVERY` $\to$ `DELIVERED`). |
| **Admin Operations Center** | Platform GMV, total volume, active restaurants & riders, order supervision ledger with status override controls, 1-click Shahbad Markanda catalog seeder. |

---

## 🔬 Deep-Dive Technical Design

### 1. Cart Synchronization & Concurrency Control
- **Guest Cart Persistence**: Unauthenticated users can add items without friction; saved in `localStorage` (`craveflow_guest_cart`).
- **Atomic Cart Migration**: On registration or login, guest items are automatically pushed to `POST /api/cart/items` and local storage is cleared.
- **Single-Restaurant Constraint**: A cart only holds items from one restaurant at a time. Adding items from another restaurant prompts the user and cleanses old cart state cleanly.
- **Race Condition Defense**: `CartService.addItem` synchronizes on the user's cart entity. If the item exists, its quantity is incremented (`Math.min(99, existing.getQuantity() + addQty)`) and unit price refreshed from database. Duplicate clicks never create duplicate database rows.

### 2. Zero-Trust Server-Side Pricing Engine
In production applications, client-submitted prices and totals must never be trusted.
- `PricingService` recalculates all totals strictly on the server:
  - **Subtotal**: Calculated directly from canonical database records (`item.getQuantity() * foodItem.getPrice()`).
  - **Delivery Fee**: Flat ₹30 or restaurant-configured rate, waived if subtotal $\ge$ ₹499.
  - **Taxes**: 5% GST on food subtotal + 18% GST on platform fee (₹5.00).
  - **Coupons**: Validates date windows, minimum order values, and computes percentage or flat discounts with upper caps.

### 3. ACID Transactional Order Placement
Executed inside an `@Transactional` boundary in `OrderService.placeOrder`:
1. Validates cart non-empty and restaurant currently open and active.
2. Validates all cart food items are in stock.
3. Recalculates trusted server bill via `PricingService`.
4. Creates `Order` entity with status `PLACED`, snapshotting item prices.
5. Increments coupon usage count if applied.
6. Saves `OrderItem` entities in database.
7. **Atomically clears the user's cart** (`cart.getItems().clear()`).
8. Broadcasts placement notification.

### 4. Security, RBAC & IDOR Prevention
- **Stateless JWT**: Standard Bearer token authentication validated by `JwtAuthenticationFilter`.
- **Role-Based Access Control**: Strict `@PreAuthorize` guards (`hasRole('CUSTOMER')`, `hasRole('RESTAURANT_OWNER')`, `hasRole('DELIVERY_PARTNER')`, `hasRole('ADMIN')`).
- **IDOR Prevention**: `validateOrderAccess(User user, Order order)` verifies ownership before returning any order detail. Cross-user order inspection attempts are blocked with HTTP 400.
- **WebSocket STOMP Channel Authorization**: `StompSecurityChannelInterceptor` intercepts all `SUBSCRIBE` frames to `/topic/orders/{orderId}/**`, ensuring callers can only listen to orders they own.

### 5. Real-Time WebSocket Order Status Stream
- **Protocol**: STOMP over SockJS at `/api/ws`.
- **Topic**: `/topic/orders/{orderId}/status`.
- Whenever restaurant owners, delivery partners, or admins transition an order's status, `SimpMessagingTemplate` sends the updated `OrderStatus` DTO to the topic, triggering instant UI updates without polling.

### 6. Admin Operations Center & Order Supervision
The `/admin` portal provides:
- Real-time business intelligence: Total orders, active stores, delivery fleet count, platform revenue (GMV).
- **Order Supervision Table**: Displays all orders across Shahbad Markanda with an administrative status action dropdown for customer support overrides.
- **1-Click Catalog Seeding**: Endpoint `POST /api/admin/catalog/seed` idempotently seeds and refreshes the Shahbad Markanda restaurant ecosystem.

---

## 🎯 Placement & Interview Talking Points (10–12 LPA Guide)

### Q1: "Why did you remove GPS tracking and replace it with a status timeline?"
> **Answer**: "For hyper-local food delivery in a town like Shahbad Markanda (PIN 136135), GPS tracking introduces significant battery drain, flaky client permissions, expensive map tile API dependencies, and high WebSocket server overhead without adding real user value. Replacing moving map markers with a deterministic 6-stage lifecycle timeline (`PLACED` $\to$ `CONFIRMED` $\to$ `PREPARING` $\to$ `READY_FOR_PICKUP` $\to$ `OUT_FOR_DELIVERY` $\to$ `DELIVERED`) backed by STOMP WebSocket status events provides an instantaneous, accessible, privacy-friendly user experience that scales efficiently."

### Q2: "How do you protect against cart race conditions and price tampering?"
> **Answer**: "We enforce a zero-trust server architecture. The frontend only sends the `deliveryAddressId` and optional `couponCode`. The server-side `PricingService` fetches actual prices from the database `FoodItem` entities, recalculates subtotal, applies GST (5% food, 18% service), and applies flat local delivery fees. In `CartService`, operations run within an `@Transactional` boundary; adding existing items executes an atomic quantity increment rather than inserting duplicate database rows."

### Q3: "How do you ensure data isolation between different customer accounts (IDOR)?"
> **Answer**: "We combine URL-level role guards with data-level entity validation. At the controller level, Spring Security checks `@PreAuthorize`. Inside `OrderService`, before any order detail is serialized, `validateOrderAccess` checks if the authenticated user's ID matches `order.getUser().getId()` (or matches the restaurant owner or assigned delivery partner). If not, it halts immediately. The same logic is mirrored at the WebSocket broker level using `StompSecurityChannelInterceptor` to block unauthorized topic subscriptions."

---

## 🚀 Quick Start & Setup Instructions

### Prerequisites
- **Java**: Eclipse Temurin JDK 21 LTS (`Adoptium`)
- **Node.js**: v18+ and `npm`
- **Maven Wrapper**: Included (`mvnw.cmd` on Windows, `./mvnw` on Linux/macOS)

### 1. Start the Backend
```powershell
$env:JAVA_HOME = "C:\Users\agrim\jdk21_extracted\jdk-21.0.6+7"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```
- **API Context Path**: `http://localhost:8081/api`
- **Actuator Health**: `http://localhost:8081/api/actuator/health`
- **H2 Console**: `http://localhost:8081/api/h2-console` (JDBC URL: `jdbc:h2:mem:craveflow`, User: `sa`, Password: empty)

### 2. Start the Frontend
```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```
The application opens at `http://localhost:5173`. Vite proxies `/api` and `/api/ws` to backend port 8081.

---

## 🔑 Pre-Seeded Credentials

All seeded accounts share the default password: **`password123`**

| Role | Email | Password | Primary Portal / Purpose |
| :--- | :--- | :--- | :--- |
| **Customer** | `testuser@example.com` | `password123` | Storefront, Cart, Checkout, Order Tracking |
| **Restaurant Owner** | `owner@example.com` | `password123` | Kitchen Management (`/restaurant-dashboard`) |
| **Delivery Partner** | `delivery@example.com` | `password123` | Rider Pickup & Delivery (`/delivery-dashboard`) |
| **Platform Admin** | `admin@example.com` | `password123` | Platform Analytics & Operations (`/admin`) |

---

## 🧪 Verification & Automated Test Suite

### 1. Run Complete Backend Test Suite (335 Tests)
```powershell
$env:JAVA_HOME = "C:\Users\agrim\jdk21_extracted\jdk-21.0.6+7"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
cd backend
.\mvnw.cmd test
```
**Results**: `335 tests run, 0 failures, 0 errors, 0 skipped` (100% passing).

### 2. Run Comprehensive 15-Step End-to-End User Journey
```powershell
.\test-e2e-user-journey.ps1
```
Verifies registration, login, restaurant & menu discovery, additive cart additions, debounced quantity changes, item deletion, server-side bill recalculation, checkout in Shahbad Markanda (136135), order placement, and status tracking.

---

## 📄 Key REST API Specifications

| Method | Endpoint | Description | Auth / Role |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/restaurants` | List restaurants (supports `locality`, `query`, `cuisine`, `vegetarianOnly`) | Public |
| `GET` | `/api/restaurants/{id}/menu` | Get restaurant menu with categories & items | Public |
| `GET` | `/api/cart` | Get current user's cart | Authenticated |
| `POST` | `/api/cart/items` | Add item to cart (atomic quantity increment) | Authenticated |
| `PUT` | `/api/cart/items/{id}` | Update cart item quantity | Authenticated |
| `DELETE` | `/api/cart/items/{id}` | Remove item from cart | Authenticated |
| `POST` | `/api/orders/calculate-bill` | Zero-trust server-side bill calculation | Authenticated |
| `POST` | `/api/orders` | Place order (ACID transactional checkout) | Customer |
| `GET` | `/api/orders/{id}` | Get order details & status (IDOR protected) | Authenticated |
| `PATCH` | `/api/orders/{id}/status` | Update order status | Owner / Rider / Admin |
| `GET` | `/api/admin/dashboard` | Platform metrics & recent orders | Admin |
| `GET` | `/api/admin/orders` | List all platform orders | Admin |
| `POST` | `/api/admin/catalog/seed` | Seed Shahbad Markanda catalog | Admin |
