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

## Order flow: Saga, idempotency and outbox

### Saga (choreography)
1. `POST /api/orders` saves the order as **PENDING** and reduces the stock.
2. An `OrderCreated` event goes to the Kafka topic `order-events`.
3. payment-service answers on `payment-events` with `COMPLETED` or `FAILED`.
4. `COMPLETED` makes the order **CONFIRMED**. Anything else makes it **CANCELLED** and the stock is restored (the compensating action).
5. Results for orders that are no longer PENDING are ignored.

### Idempotency
- `POST /api/orders` accepts an optional `Idempotency-Key` header. The same key from the same user returns the same order (HTTP 200 with the header `Idempotent-Replay: true`) and does not create or charge a second time.
- The table `idempotency_records` has a unique (user_email, idempotency_key).

### Transactional outbox
- The event is saved in the table `outbox_events` in the **same transaction** as the order, so the order and its event are never out of sync.
- A scheduled job runs every 2 seconds, sends unsent rows to Kafka and marks them sent. If Kafka is down, the rows wait and are sent later.
- Delivery is **at least once**. Consumers are idempotent.

### Known limitations
- The relay works with a single instance. With many instances it needs row locking or Debezium.
- If a user cancels an order while payment is running, the payment may still complete. A refund event is planned.
- Payment is simulated.

## Resilience
Calls from order-service to product-service use a circuit breaker with a 4 second timeout (Resilience4j through Spring Cloud CircuitBreaker).

- 4xx answers (404 product not found, 409 insufficient stock) are normal business answers. They do not count as failures.
- If product-service is down, slow or returns 5xx, the circuit opens after 5 calls with at least 50% failures, and order-service answers 503 immediately for 10 seconds, then tries 3 trial calls.
- Known limitation: if product-service reduces stock but answers slower than 4 seconds, the order fails while the stock is already reduced. A stock reservation step in the Saga would fix this.
