# Go E-Commerce Backend

A modular monolith e-commerce REST API built with **Java 21**, **Spring Boot**, and **PostgreSQL 19**, designed around clean domain boundaries, strict schema validation, and transactional integrity.

## Architecture & Domain Modules

The application is organized into ten cohesive domain modules:

- **`shared`** — Common audit abstractions (`CreatedAtEntity`, `AuditableEntity`), exception handling, pagination, and shared test infrastructure.
- **`identity`** — Stateless JWT authentication with hashed refresh-token rotation, role-based access control (RBAC), and customer shipping/billing address management.
- **`catalog`** — Product, category, attribute, and variant management with N+1-free storefront filtering and search.
- **`inventory`** — Real-time stock tracking, reservation workflows, and concurrency-safe stock deductions.
- **`pricing`** — Dynamic pricing rules, discounts, and promotional calculations.
- **`cart`** — Persistent shopping cart lifecycle, item validation, and price synchronization.
- **`order`** — Checkout orchestration, immutable order snapshots, and state-machine lifecycle transitions.
- **`payment`** — Payment intent processing, transaction records, and idempotent status updates.
- **`fulfillment`** — Shipment tracking, delivery status updates, and fulfillment workflows.
- **`integration`** — Outbound webhooks and external service adapters.

## Tech Stack

- **Language & Framework:** Java 21, Spring Boot 4, Spring Security, Spring Data JPA
- **Database:** PostgreSQL 19 (schema-validated with `ddl-auto=validate`)
- **Authentication:** JWT Access Tokens + Hashed Refresh Token Rotation
- **Testing:** JUnit 5, Mockito, Testcontainers / Spring Boot Test

## Getting Started

### Prerequisites
- Java 21+
- Maven 3.9+
- PostgreSQL 19
