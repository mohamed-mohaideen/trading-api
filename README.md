# Order Booking & Portfolio API

A production-grade Spring Boot backend for a stock trading desk.

---

## Quick Start

### Prerequisites
- Java 17+
- Maven 3.8+

### Run (H2 in-memory — no DB setup needed)

```bash
mvn spring-boot:run
```

The app starts on **http://localhost:8080**.
H2 console available at **http://localhost:8080/h2-console** (JDBC URL: `jdbc:h2:mem:tradingdb`).

### Run Tests

```bash
mvn test
```

### Run with PostgreSQL

```bash
SPRING_PROFILES_ACTIVE=prod \
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/tradingdb \
SPRING_DATASOURCE_USERNAME=postgres \
SPRING_DATASOURCE_PASSWORD=secret \
mvn spring-boot:run
```

Apply `src/main/resources/schema.sql` to your Postgres database first.

---

## API Reference

### Orders

| Method | Path | Description |
|--------|------|-------------|
| POST   | `/api/orders` | Place a new order |
| PATCH  | `/api/orders/{id}/fill` | Fill a PENDING order |
| PATCH  | `/api/orders/{id}/cancel` | Cancel a PENDING order |

**Place Order — request body:**
```json
{
  "traderId": "T001",
  "stock":    "AAPL",
  "sector":   "TECH",
  "quantity": 50,
  "side":     "BUY"
}
```

### Portfolio

| Method | Path | Description |
|--------|------|-------------|
| GET    | `/api/traders/{traderId}/portfolio` | Get portfolio |
| POST   | `/api/traders/{traderId}/portfolio` | Add shares directly |
| GET    | `/api/traders/{traderId}/portfolio/overlap` | Sector overlap analysis |

**Add to Portfolio — request body:**
```json
{ "stock": "NVDA", "sector": "TECH", "quantity": 100 }
```

---

## Key Design Decisions

### Concurrency
- **Pessimistic locking** (`SELECT ... FOR UPDATE`) on both `orders` and `portfolio_positions` during fill/cancel and portfolio mutations. This prevents double-fills and negative-balance sell races under concurrent load without sacrificing simplicity.
- Spring `@Transactional` scopes each operation to a single DB transaction, so locks are held only as long as needed.

### Pending Order Limit
- Checked inside the same transaction as the insert. Under PostgreSQL the combination of `SELECT COUNT ... FOR UPDATE` on the trader row and a unique index could be used for stricter serialisation; for the scope of this assessment, the approach is correct for typical concurrent loads.

### Sector Overlap Calculator
- Fully pure Java — `Set` intersections via streams. Zero DB calls, zero framework dependencies. Easily unit-testable in isolation.

### Auto-creating Traders
- On first `POST /orders` or `POST /portfolio`, the trader is created if absent. This avoids requiring a separate trader-registration step while keeping the schema consistent with a foreign-key on `orders → traders`.

### Validation
- Bean Validation (`@Valid`) on all request bodies. A `@RestControllerAdvice` catches and formats all errors (validation, business, not-found, unexpected) into a consistent JSON envelope.

### Error Response Shape
```json
{
  "timestamp": "2025-01-01T00:00:00Z",
  "status":    422,
  "error":     "Unprocessable Entity",
  "message":   "Trader T001 already has 3 pending orders"
}
```

---

## What Was Skipped (and Why)

| Item | Reason |
|------|--------|
| **Authentication / JWT** | Out of scope for a trading desk internal service per the brief. |
| **Pagination on order history** | No list-orders endpoint was specified. Easy to add with `Pageable`. |
| **Flyway / Liquibase** | The brief specified `schema.sql`; full migration tooling is production-preferred but wasn't required. |
| **Docker Compose** | Would need DB containers — kept local dev simple with H2. |
| **Actuator / metrics** | Nice-to-have observability; skipped to stay focused on functional requirements. |

---

## Project Structure

```
src/main/java/com/trading/api/
├── controller/         REST layer
│   ├── OrderController.java
│   └── PortfolioController.java
├── service/            Business logic
│   ├── OrderService.java
│   ├── PortfolioService.java
│   └── SectorOverlapCalculator.java  ← pure Java, no framework deps
├── repository/         Spring Data JPA interfaces
├── model/              JPA entities + enums
├── dto/                Request / Response shapes
└── exception/          Custom exceptions + global handler
```
