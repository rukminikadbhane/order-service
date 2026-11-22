# order-service

Order management microservice for the E-commerce Microservices project (Spring Boot 4, Java 21, PostgreSQL).

## What it does
- Creates orders for the logged-in user (validates products and stock through product-service)
- Lists the user's orders, gets one order, and cancels an order (stock is restored)
- Keeps a price snapshot per order item, so later price changes do not alter old orders

## Tech
Spring Boot, Spring Data JPA (Hibernate), PostgreSQL, OpenFeign + Eureka (service discovery), Bean Validation, ProblemDetail error responses, JUnit 5 + Mockito.

## Endpoints (called through the API gateway on port 8080)
| Method | Path | Description | Success |
|---|---|---|---|
| POST | `/api/orders` | Create an order | 201 + Location |
| GET | `/api/orders` | My orders, newest first | 200 |
| GET | `/api/orders/{id}` | One of my orders | 200 |
| POST | `/api/orders/{id}/cancel` | Cancel my order and restore stock | 200 |

Errors use RFC 7807 `application/problem+json`:
400 validation, 404 order or product not found, 409 insufficient stock or already cancelled, 503 product-service unavailable.

Example body for `POST /api/orders`:
```json
{ "items": [ { "productId": 19, "quantity": 1 } ] }
```

## How it works with other services
- The gateway verifies the JWT and forwards the user as the `X-User-Email` header.
- order-service calls product-service through Feign (`product-service` is resolved through Eureka) to read products and to reduce or restore stock.
- Each user can only see and cancel their own orders (other users get 404).

## Configuration
| Variable | Purpose | Default |
|---|---|---|
| `DB_PASSWORD` | PostgreSQL password for `order_db` | `changeme` |

Port: `8083`. Database: `order_db` on `localhost:5432`.

## Run locally
Start in this order: PostgreSQL, discovery-server, auth-service, product-service, order-service, api-gateway.
```
set DB_PASSWORD=yourPassword
mvnw.cmd -o spring-boot:run
```

## Tests
```
mvnw.cmd -o test "-Dtest=OrderServiceTest"
```
Unit tests mock the Feign client and the repository (create order, product not found, insufficient stock, stock conflict, cancel, cancel twice, ownership).

## Known limitations
- **Direct access:** order-service trusts the `X-User-Email` header. It must only be reachable through the gateway, which strips and sets this header. A later step will restrict direct access.
- **Partial stock reduction:** if an order has several items and a later item fails, earlier items may already have reduced stock. This will be fixed with the Saga pattern (Kafka) in Week 4.