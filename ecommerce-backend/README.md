# 🛒 Microservices E-Commerce Backend

A production-grade backend system built with **Spring Boot**, **Spring Cloud**, and **Docker** — following microservices architecture principles with JWT authentication, Redis caching, and service discovery.

---

## 🏗️ Architecture

```
                        ┌─────────────────────────────────────────────┐
                        │              CLIENT (REST / Postman)         │
                        └───────────────────┬─────────────────────────┘
                                            │ HTTP :8080
                        ┌───────────────────▼─────────────────────────┐
                        │              API GATEWAY                     │
                        │   • JWT validation                           │
                        │   • Route forwarding                         │
                        │   • X-User-Name header injection             │
                        └──────┬──────────┬──────────┬────────────────┘
                               │          │          │
               ┌───────────────▼─┐  ┌─────▼──────┐  ┌▼──────────────┐
               │  USER SERVICE   │  │  PRODUCT   │  │ ORDER SERVICE │
               │  :8081          │  │  SERVICE   │  │ :8083         │
               │                 │  │  :8082     │  │               │
               │ • Register      │  │            │  │ • Create order│
               │ • Login / JWT   │  │ • CRUD     │  │ • Cancel      │
               │ • BCrypt        │  │ • Search   │  │ • Feign calls │
               └────────┬────────┘  │ • Redis ✦  │  └──────┬────────┘
                        │           └─────┬──────┘         │
                        │                 │                 │
               ┌────────▼─────────────────▼─────────────────▼────────┐
               │               MySQL  (4 separate DBs)                │
               │    userdb | productdb | orderdb | paymentdb          │
               └──────────────────────────────────────────────────────┘
                                                          │
                                              ┌───────────▼──────────┐
                                              │   PAYMENT SERVICE    │
                                              │   :8084              │
                                              │   • Mock processing  │
                                              │   • 90% success rate │
                                              │   • Refund support   │
                                              └──────────────────────┘

               ✦ Redis Cache (product-by-id, category, paginated lists)
               All services register with Eureka Server (:8761)
```

---

## 🧰 Tech Stack

| Layer             | Technology                                      |
|-------------------|-------------------------------------------------|
| Framework         | Spring Boot 3.2, Spring Cloud 2023              |
| Authentication    | Spring Security 6, JWT (jjwt 0.12)              |
| Service Discovery | Netflix Eureka                                  |
| API Gateway       | Spring Cloud Gateway (reactive)                 |
| Inter-service     | OpenFeign                                       |
| Caching           | Redis (Spring Cache abstraction, per-cache TTL) |
| Persistence       | MySQL 8, Spring Data JPA, Hibernate             |
| Containerization  | Docker, Docker Compose                          |
| Build             | Maven 3.9 (multi-module)                        |
| Java              | Java 17                                         |

---

## 🚀 Running Locally

### Prerequisites
- Docker & Docker Compose installed
- Java 17+ (for local dev only)
- Maven 3.9+ (for local dev only)

### Start Everything with Docker

```bash
git clone https://github.com/YOUR_USERNAME/ecommerce-backend.git
cd ecommerce-backend
docker-compose up --build
```

Services will start in this order automatically:
1. MySQL + Redis
2. Eureka Server (`http://localhost:8761`)
3. All microservices
4. API Gateway (`http://localhost:8080`)

> ⏳ First build takes ~3–4 minutes (Maven downloads dependencies). Subsequent starts are fast.

### Verify all services registered with Eureka
Open `http://localhost:8761` in your browser — you should see all 5 services registered.

---

## 📡 API Reference

All requests go through the **API Gateway on port 8080**.

### Auth (no token required)

| Method | Endpoint              | Description       |
|--------|-----------------------|-------------------|
| POST   | `/api/auth/register`  | Register new user |
| POST   | `/api/auth/login`     | Login, get JWT    |

**Register**
```json
POST /api/auth/register
{
  "email": "prachi@example.com",
  "password": "password123",
  "firstName": "Prachi",
  "lastName": "Thakur"
}
```

**Login Response**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "email": "prachi@example.com",
  "firstName": "Prachi",
  "role": "ROLE_USER",
  "expiresIn": 86400000
}
```

### Products (JWT required)

| Method | Endpoint                        | Description            |
|--------|---------------------------------|------------------------|
| GET    | `/api/products`                 | List all (paginated)   |
| GET    | `/api/products/{id}`            | Get by ID (cached)     |
| GET    | `/api/products/category/{cat}`  | Filter by category     |
| GET    | `/api/products/search?keyword=` | Full-text search       |
| POST   | `/api/products`                 | Create product         |
| PUT    | `/api/products/{id}`            | Update product         |
| DELETE | `/api/products/{id}`            | Delete product         |

### Orders (JWT required)

| Method | Endpoint               | Description          |
|--------|------------------------|----------------------|
| POST   | `/api/orders`          | Place order          |
| GET    | `/api/orders`          | My orders (paginated)|
| GET    | `/api/orders/{id}`     | Order details        |
| PUT    | `/api/orders/{id}/cancel` | Cancel order      |

**Place Order**
```json
POST /api/orders
Authorization: Bearer <token>

{
  "items": [
    { "productId": 1, "quantity": 2 },
    { "productId": 3, "quantity": 1 }
  ],
  "shippingAddress": "123 MG Road, Bangalore, Karnataka"
}
```

### Payments (JWT required)

| Method | Endpoint                     | Description         |
|--------|------------------------------|---------------------|
| GET    | `/api/payments/user`         | My payment history  |
| GET    | `/api/payments/order/{id}`   | Payment for order   |
| PUT    | `/api/payments/{id}/refund`  | Refund payment      |

---

## 🔐 Authentication Flow

```
1. POST /api/auth/login  →  Returns JWT token (24hr expiry)
2. Add header to all subsequent requests:
   Authorization: Bearer <your_token>
3. API Gateway validates JWT and injects X-User-Name header
4. Downstream services read X-User-Name — never re-validate token
```

---

## ⚡ Redis Caching Strategy

The Product Service uses Spring Cache with Redis for three cache regions:

| Cache Name            | Key Pattern             | TTL      |
|-----------------------|-------------------------|----------|
| `product-by-id`       | `{productId}`           | 30 min   |
| `products`            | `all-page-{page}-{size}`| 1 hour   |
| `products-by-category`| `{category}-{page}`     | 30 min   |

Cache is **evicted on write** (create/update/delete) to prevent stale reads.

---

## 🧪 Load Testing

Run a quick load test to measure performance:

```bash
# Install Apache Bench (ab)
sudo apt install apache2-utils    # Ubuntu
brew install httpd                # Mac

# 1. Get a token first
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"prachi@example.com","password":"password123"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")

# 2. Load test: 1000 requests, 50 concurrent — cached endpoint
ab -n 1000 -c 50 -H "Authorization: Bearer $TOKEN" \
  http://localhost:8080/api/products/1

# 3. Compare with uncached (search — not cached)
ab -n 1000 -c 50 -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8080/api/products/search?keyword=phone"
```

> Record the **mean response time** from the ab output and add it to your resume bullet.

---

## 📁 Project Structure

```
ecommerce-backend/
├── pom.xml                    # Parent POM (multi-module)
├── docker-compose.yml
├── eureka-server/             # Service registry :8761
├── api-gateway/               # JWT filter + routing :8080
├── user-service/              # Auth + user management :8081
├── product-service/           # Products + Redis cache :8082
├── order-service/             # Order orchestration :8083
└── payment-service/           # Mock payment processing :8084
```

---

## 📌 Key Design Decisions

- **Stateless auth**: JWT validated only at the gateway — downstream services trust the `X-User-Name` header. No session state anywhere.
- **Cache-aside pattern**: Product service reads from Redis first; falls back to MySQL on miss and populates cache.
- **Stock deduction after payment**: Order service deducts inventory only after payment confirmation — prevents overselling.
- **Separate databases**: Each service owns its own MySQL schema — true data isolation, no cross-service joins.

---

## 📄 License

MIT License — free to use, modify, and distribute.
