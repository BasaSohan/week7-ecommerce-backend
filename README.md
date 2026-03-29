# E-Commerce Backend with Database Integration

> **Week 7 Project** – Spring Boot · Spring Data JPA · PostgreSQL · Flyway · HikariCP

A production-ready e-commerce backend demonstrating relational database integration, transaction management, query optimisation, and RESTful API design.

---

## Project Overview

This application implements the full back-end for an e-commerce platform, including:

- **Product catalogue** with category hierarchy, pagination, and keyword search
- **Order management** with atomic stock decrement inside a single database transaction
- **User authentication** foundation (BCrypt password hashing, Spring Security)
- **Payment recording** with gateway stub ready for real provider integration
- **Database migrations** via Flyway (schema → seed data → indexes)
- **Connection pooling** via HikariCP (10 max connections, configurable)
- **Caching** via Spring Cache (products and categories cached in-process)
- **Auditing** via Spring Data JPA (`@CreatedDate`, `@LastModifiedDate`)

---

## Technology Stack

| Layer           | Technology              | Version  |
|-----------------|-------------------------|----------|
| Language        | Java                    | 17       |
| Framework       | Spring Boot             | 3.2.0    |
| ORM             | Spring Data JPA / Hibernate | 6.x  |
| Database        | PostgreSQL              | 15       |
| Migrations      | Flyway                  | 9.x      |
| Connection Pool | HikariCP                | 5.x      |
| Security        | Spring Security         | 6.x      |
| Caching         | Spring Cache (ConcurrentMap) | –   |
| Boilerplate     | Lombok                  | 1.18.x   |
| Object Mapping  | MapStruct               | 1.5.5    |
| Containerisation| Docker / Docker Compose | –        |
| Testing         | JUnit 5 · Mockito · MockMvc | –    |

---

## Database Schema

```
users              products            categories
──────────         ────────────        ────────────────────
id (PK)            id (PK)             id (PK)
name               name                name
email (UNIQUE)     description         description
password           price (NUMERIC)     parent_category_id (FK → self)
role               stock
created_at         category_id (FK)
updated_at         created_at
                   updated_at

orders             order_items         payments
──────────         ────────────        ────────────────────
id (PK)            id (PK)             id (PK)
order_number       order_id   (FK)     order_id (FK, UNIQUE)
user_id    (FK)    product_id (FK)     amount
total_amount       quantity            payment_method
status             unit_price          status
shipping_address   subtotal            transaction_id
created_at                             created_at
updated_at

Relationships:
  User ──< Orders ──< OrderItems >── Products >── Categories
  Order ──1 Payment
```

### Entity Relationships

| Relationship | Type | Notes |
|---|---|---|
| User → Orders | One-to-Many | Cascade ALL, orphanRemoval |
| Order → OrderItems | One-to-Many | Cascade ALL, orphanRemoval |
| OrderItem → Product | Many-to-One | Lazy fetch, price snapshot |
| Order → Payment | One-to-One | Lazy fetch, owning side on payments |
| Product → Category | Many-to-One | Lazy fetch |
| Category → Category | Self-referencing | Parent-child hierarchy |

---

## Project Structure

```
week7-ecommerce-backend/
├── src/main/java/com/ecommerce/
│   ├── EcommerceApplication.java          # Application entry point
│   ├── config/
│   │   ├── DatabaseConfig.java            # JPA Auditing + Transaction management
│   │   ├── CacheConfig.java               # Spring Cache (products, categories)
│   │   └── SecurityConfig.java            # HTTP security rules + BCrypt encoder
│   ├── controller/
│   │   ├── ProductController.java         # GET/POST/PUT/DELETE /api/products
│   │   ├── OrderController.java           # GET/POST/PUT /api/orders
│   │   ├── UserController.java            # /api/auth/register|login, /api/users/profile
│   │   └── PaymentController.java         # POST /api/payments/{orderId}
│   ├── service/
│   │   ├── ProductService.java            # Catalogue CRUD + caching
│   │   ├── OrderService.java              # Transactional order creation + cancellation
│   │   ├── UserService.java               # Registration + profile management
│   │   └── PaymentService.java            # Payment processing (gateway stub)
│   ├── repository/
│   │   ├── ProductRepository.java         # Custom search, price filter, stock queries
│   │   ├── OrderRepository.java           # JOIN FETCH queries, daily sales report
│   │   ├── UserRepository.java            # findByEmail, existsByEmail
│   │   ├── CategoryRepository.java        # findAllTopLevel (cached)
│   │   └── PaymentRepository.java         # findByOrderId, findByTransactionId
│   ├── model/
│   │   ├── entity/
│   │   │   ├── User.java                  # Audited, BCrypt password, Role enum
│   │   │   ├── Product.java               # BigDecimal price, stock, Category FK
│   │   │   ├── Category.java              # Self-referencing parent-child
│   │   │   ├── Order.java                 # Order number, status, total snapshot
│   │   │   ├── OrderItem.java             # Unit price + subtotal snapshot
│   │   │   └── Payment.java               # Gateway transaction ID, status
│   │   ├── dto/
│   │   │   ├── ProductDTO.java            # Bean Validation annotations
│   │   │   ├── OrderDTO.java              # Nested OrderItemDTO
│   │   │   └── UserDTO.java               # Password excluded from responses
│   │   └── enums/
│   │       ├── Role.java                  # USER | ADMIN
│   │       ├── OrderStatus.java           # PENDING → CONFIRMED → SHIPPED → DELIVERED
│   │       └── PaymentStatus.java         # PENDING | COMPLETED | FAILED | REFUNDED
│   ├── exception/
│   │   ├── GlobalExceptionHandler.java    # Centralised error responses
│   │   ├── ResourceNotFoundException.java # 404
│   │   ├── InsufficientStockException.java# 409
│   │   └── PaymentFailedException.java    # 402
│   └── resources/
│       ├── application.yml                # Full datasource, JPA, Flyway, cache config
│       └── db/migration/
│           ├── V1__initial_schema.sql     # Tables + constraints + comments
│           ├── V2__seed_data.sql          # 12 categories, 3 users, 10 products, 3 orders
│           └── V3__add_indexes.sql        # 15 targeted indexes + ANALYZE
├── src/test/java/com/ecommerce/
│   ├── ProductServiceTest.java            # Unit tests (Mockito)
│   ├── OrderServiceTest.java              # Unit tests (Mockito)
│   ├── ProductRepositoryTest.java         # @DataJpaTest slice (H2 in-memory)
│   └── ProductControllerTest.java         # @WebMvcTest slice (MockMvc)
├── docker-compose.yml                     # PostgreSQL 15 + Spring Boot app
├── Dockerfile                             # Multi-stage build
├── pom.xml                                # Dependencies + annotation processors
└── README.md
```

---

## Setup Instructions

### Prerequisites

| Requirement | Minimum Version |
|---|---|
| Java JDK | 17 |
| Maven | 3.8 |
| Docker & Docker Compose | 24.x |
| PostgreSQL *(manual only)* | 15 |

### Option A – Docker Compose (Recommended)

```bash
# 1. Clone / unzip the project
cd week7-ecommerce-backend

# 2. Start PostgreSQL and the application
docker-compose up -d

# 3. Verify both containers are healthy
docker-compose ps

# 4. Stream application logs
docker-compose logs -f app

# Application is available at http://localhost:8080
```

### Option B – Manual Setup

```bash
# 1. Start PostgreSQL and create the database
psql -U postgres -c "CREATE DATABASE ecommerce_db;"

# 2. (Optional) Override credentials in application.yml or via environment variables
export DB_USERNAME=postgres
export DB_PASSWORD=yourpassword

# 3. Build the fat-JAR (skipping tests for speed)
mvn clean package -DskipTests

# 4. Run the application
java -jar target/ecommerce-backend-1.0.0.jar

# Application is available at http://localhost:8080
# Flyway automatically applies V1, V2, V3 migrations on startup
```

---

## Database Configuration

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/ecommerce_db
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:password}
    hikari:
      maximum-pool-size: 10        # Max concurrent DB connections
      minimum-idle: 5              # Connections kept warm
      connection-timeout: 30000    # ms before giving up on a connection
      max-lifetime: 1800000        # ms before retiring a connection

  jpa:
    hibernate:
      ddl-auto: validate           # Flyway owns DDL; Hibernate only validates
    properties:
      hibernate:
        jdbc.batch_size: 20        # Batch INSERT/UPDATE for bulk operations

  flyway:
    enabled: true
    locations: classpath:db/migration
```

---

## API Endpoints

### Products

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/api/products` | Paginated catalogue; `?keyword=` for search | Public |
| GET | `/api/products/{id}` | Single product detail | Public |
| POST | `/api/products` | Create product | ADMIN |
| PUT | `/api/products/{id}` | Update product | ADMIN |
| DELETE | `/api/products/{id}` | Delete product | ADMIN |
| GET | `/api/products/low-stock?threshold=10` | Items needing restock | ADMIN |

### Orders

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/api/orders?userId=1` | User's order history | Authenticated |
| POST | `/api/orders` | Place a new order | Authenticated |
| GET | `/api/orders/{id}` | Order detail with line items | Authenticated |
| PUT | `/api/orders/{id}/cancel` | Cancel PENDING order | Authenticated |
| GET | `/api/orders/report/daily` | Daily sales report | ADMIN |

### Users

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| POST | `/api/auth/register` | Register new account | Public |
| POST | `/api/auth/login` | Authenticate | Public |
| GET | `/api/users/profile?userId=1` | Fetch profile | Authenticated |
| PUT | `/api/users/profile?userId=1` | Update profile | Authenticated |

### Payments

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| POST | `/api/payments/{orderId}?paymentMethod=CREDIT_CARD` | Process payment | Authenticated |

---

## Sample API Usage

### Create an Order

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 2,
    "items": [
      { "productId": 1, "quantity": 2 },
      { "productId": 3, "quantity": 1 }
    ],
    "shippingAddress": "123 Main St, Springfield, IL 62701, USA"
  }'
```

**Response (201 Created):**
```json
{
  "orderId": 4,
  "orderNumber": "ORD-20240125-004",
  "userId": 2,
  "items": [
    {
      "productId": 1,
      "productName": "Sony WH-1000XM5 Headphones",
      "quantity": 2,
      "unitPrice": 349.99,
      "subtotal": 699.98
    },
    {
      "productId": 3,
      "productName": "Anker USB-C to USB-C Cable (6ft)",
      "quantity": 1,
      "unitPrice": 19.99,
      "subtotal": 19.99
    }
  ],
  "totalAmount": 719.97,
  "status": "PENDING",
  "shippingAddress": "123 Main St, Springfield, IL 62701, USA",
  "createdAt": "2024-01-25T14:30:00"
}
```

---

## Transaction Management

Order creation uses a single `@Transactional` boundary covering:

1. User validation
2. Stock check per item – throws `InsufficientStockException` (rollback) if insufficient
3. Order + OrderItem persistence
4. Atomic `UPDATE products SET stock = stock - ?` per line item

If any step fails, **the entire transaction rolls back**: no partial orders are persisted and no stock is consumed.

---

## Query Optimisation Techniques Applied

| Technique | Where Used |
|---|---|
| JOIN FETCH | `OrderRepository.findByUserIdWithItems` – avoids N+1 on order items |
| Pageable | All list endpoints – prevents full table scans |
| `@Cacheable` | `ProductService.getProductById`, `CategoryRepository.findAllTopLevel` |
| `@CacheEvict` | Product create/update/delete – keeps cache consistent |
| `readOnly = true` | All `@Transactional` read methods – skips dirty-checking |
| Atomic UPDATE | `ProductRepository.decrementStock` – prevents lost-update race conditions |
| Partial indexes | `V3`: `idx_order_active` only indexes non-cancelled orders |
| Composite index | `V3`: `idx_order_user_created` for the user+date query pattern |
| ANALYZE | Runs after `V3` so the query planner uses fresh statistics immediately |

---

## Running Tests

```bash
# All tests (unit + integration + web layer)
mvn test

# Specific test class
mvn test -Dtest=ProductServiceTest
mvn test -Dtest=ProductRepositoryTest
mvn test -Dtest=ProductControllerTest
mvn test -Dtest=OrderServiceTest
```

Test coverage breakdown:

| Test Class | Type | Key Scenarios |
|---|---|---|
| `ProductServiceTest` | Unit (Mockito) | CRUD, cache eviction, not-found handling |
| `OrderServiceTest` | Unit (Mockito) | Sufficient stock, insufficient stock rollback, cancel shipped order |
| `ProductRepositoryTest` | Integration (@DataJpaTest + H2) | Keyword search, price filter, low-stock query, atomic decrement |
| `ProductControllerTest` | Web layer (@WebMvcTest + MockMvc) | HTTP status codes, JSON shape, validation errors, 404 mapping |

---

## Database Migration Status

Flyway applies migrations in version order at application startup:

| Version | Script | Description |
|---|---|---|
| V1 | `V1__initial_schema.sql` | 6 tables with PKs, FKs, constraints, and comments |
| V2 | `V2__seed_data.sql` | 12 categories, 3 users, 10 products, 3 sample orders |
| V3 | `V3__add_indexes.sql` | 15 targeted indexes + ANALYZE for planner statistics |

Flyway records applied versions in `flyway_schema_history` and will never re-apply a migration. To add a new migration, create `V4__description.sql` and restart the application.

---

## Actuator Endpoints

| Endpoint | Description |
|---|---|
| `GET /actuator/health` | Application and database health status |
| `GET /actuator/info` | Build information |
| `GET /actuator/metrics` | JVM, HikariCP pool, and HTTP metrics |

---

## Seed Credentials

All seed users have password: **`Password123!`**

| Email | Role |
|---|---|
| admin@ecommerce.com | ADMIN |
| alice@example.com | USER |
| bob@example.com | USER |

> **Note**: These are development credentials only. Change all passwords before any production deployment.
