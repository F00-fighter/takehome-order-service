# Order Service Backend Part 2

A backend service for a simple e-commerce shop, built with Spring Boot. This README covers the complete implementation of both Part 1 (Full CRUD, RESTful conventions) and Part 2 (State transitions, immutability, and extensible sorting strategies). 

## Prerequisites

- **JDK 21**: Required to run the build.
- No local Gradle installation is needed (the included wrapper handles it).

## Tech Stack

- **Java**: 21
- **Spring Boot**: 4.1.0
- **Build tool**: Gradle
- **Testing**: JUnit 5, Mockito, Spring's `@WebMvcTest` / MockMvc, JaCoCo for coverage

## Database
By default, the application runs against an in-memory H2 database thus no external setup is required. Data does not persist across restarts. 

## Build, Run, and Test

**Build:**
```bash
.\gradlew build
```

**Run the application:**

```bash
.\gradlew bootRun
```

The service starts on `http://localhost:8080`.

**Run the test suite:**

```bash
.\gradlew test
```

This runs all unit tests (service layer + controller layer) and generates a JaCoCo coverage report.

**View coverage report:**
`build/reports/jacoco/test/html/index.html`

**View test results:**
`build/reports/tests/test/index.html`

The test suite covers both success and failure paths across controller and service layers. This includes validation errors (empty items, negative quantities, malformed JSON), resource not found cases, illegal state transitions, and immutability rules. Pagination and sorting are also tested, including edge conditions such as empty pages and second-page retrieval.

Tests are split between `@WebMvcTest` (controller behavior) and `@MockitoExtension` (service logic), ensuring both layers are validated independently. Coverage is reported via `JaCoCo`, with all mandatory scenarios exercised.

In addition to unit tests, API behavior was verified using `Bruno` collections. While Bruno collections cannot be linked directly in this repository, the included curl commands replicate the tested scenarios.

## API Reference

Base URL: `http://localhost:8080/api/orders`

All responses are wrapped in a consistent envelope:

```json
{
  "status": 200,
  "message": "Order retrieved successfully",
  "data": { ... },
  "timestamp": "2026-07-09T10:00:00Z"
}
```

Error responses use the same envelope shape, with errors instead of data:

```json
{
  "status": 400,
  "message": "Validation failed",
  "errors": { "customerName": "Customer name is required" },
  "timestamp": "2026-07-09T10:00:00Z"
}
```

### Create an order

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
        "customerName": "Andi Wijaya",
        "items": [
          { "productName": "Apple", "quantity": 3, "unitPrice": 0.50 },
          { "productName": "Bread Loaf", "quantity": 1, "unitPrice": 2.20 }
        ]
      }'
```

Returns `201 Created` with a server-generated `orderId`, status `CREATED`, and a computed `totalAmount` of 3.70.

### Read a single order

```bash
curl http://localhost:8080/api/orders/{id}
```

### List orders (paginated & sortable)

```bash
curl "http://localhost:8080/api/orders?page=0&size=20&sort=highest-total"
```

Supported `sort` strategies: `newest` (default), `highest-total`, `oldest-unpaid`.

### Update an order (Name & Items)

```bash
curl -X PUT http://localhost:8080/api/orders/{id} \
  -H "Content-Type: application/json" \
  -d '{
        "customerName": "Andi Wijaya",
        "items": [
          { "productName": "Orange", "quantity": 2, "unitPrice": 1.00 }
        ]
      }'
```

*Note: Status cannot be updated via this endpoint. Once an order is PAID, attempting to modify the `items` array will return a `409 Conflict`. Updating only the `customerName` remains allowed at any stage.*

### Lifecycle & State Transitions

Status changes are handled via dedicated endpoints to strictly enforce business rules and transition payloads.

```bash
# Mark as Paid
curl -X POST http://localhost:8080/api/orders/{id}/pay

# Mark as Shipped (Requires PAID status)
curl -X POST http://localhost:8080/api/orders/{id}/ship

# Mark as Delivered (Requires SHIPPED status)
curl -X POST http://localhost:8080/api/orders/{id}/deliver

# Cancel Order (Requires a reason)
curl -X POST http://localhost:8080/api/orders/{id}/cancel \
  -H "Content-Type: application/json" \
  -d '{ "reason": "Customer changed their mind" }'
```

### Delete an order

```bash
curl -X DELETE http://localhost:8080/api/orders/{id}
```

## Design Decisions

* `totalAmount` is server-computed, never client-supplied. It's calculated from the submitted line items on every create and update. Any `totalAmount` value sent by the client is silently ignored since the server's computed value always wins in this case. This also means the "total that does not match the line items" case from the spec can't occur because there is no client-supplied total to disagree with.
* `orderId`, `createdAt`, `updatedAt` are entirely server-managed. They have no corresponding fields in the create/update request DTOs, so a client cannot set or override them.
* **Extensible Sorting (Strategy Pattern):** The list endpoint supports multiple ordering rules without relying on hardcoded `if/else` or `switch` statements. An `OrderSortFactory` dynamically registers all implementations of the `OrderSortStrategy` interface at startup. Adding a new rule strictly adheres to the Open/Closed Principle: a developer only needs to create a new class implementing the interface. The existing factory, service, and controller code requires zero modifications.
* **Oldest-Unpaid Strategy (Strict Filtering):** For the `oldest-unpaid` sorting rule, the implementation performs strict data filtering. To optimize this at the database layer and avoid sorting vulnerabilities tied to alphabetical enum string evaluations, a primitive `boolean paid` flag was introduced to the `Order` entity. The `oldest-unpaid` path completely filters out `paid = true` records using an optimized JPA query (`findByPaidFalse`) and orders the remaining unpaid entities by `createdAt ASC` (oldest first).
* **State Machine & Transition Rules:** Status transitions are tightly constrained directly on the `OrderStatus` enum itself via an `allowedNextStatuses()` matrix. This localized state machine ensures that `CREATED` cannot jump directly to `SHIPPED`, and terminal states (`DELIVERED`, `CANCELLED`) cannot be reactivated. Invalid transitions trigger a structured `409 Conflict`.
* **Dedicated Transition Endpoints:** Rather than handling state transitions through the generic `PUT` endpoint, state changes (pay, ship, deliver, cancel) have dedicated RPC-style endpoints (e.g., `POST /api/orders/{id}/pay`). This allows the `cancel` endpoint to cleanly require a `CancelOrderRequest` payload (for the cancellation reason) without polluting the generic update DTO with nullable fields.
* **Item Immutability (Guard Clause):** Once an order is paid (no longer `CREATED`), line items cannot be modified. This is enforced via a guard clause in the service layer. A `PUT` request targeting *only* the `customerName` will succeed regardless of status, but any attempt to submit an `items` array post-payment is loudly rejected with a `409 Conflict`.

### Assumptions:

* Currency is not modelled explicitly; all monetary values are treated as a single implicit currency.
* `unitPrice` and `totalAmount` use `BigDecimal` for precision; no explicit rounding strategy is applied beyond what's submitted.
* Line item `quantity` must be a positive integer (≥ 1); zero or negative quantities are rejected.
* No authentication/authorization is implemented. All endpoints are unauthenticated.

## Optional Assessments Completed

As per the instructions to focus on depth over breadth, I chose to implement the **Architecture** and **Security / Robustness** optional extensions:

1. **Architecture (Design Patterns):** 

For order lifecycle management, I applied the State pattern, encapsulating transition rules within the OrderStatus enum. This ensures illegal transitions are rejected cleanly and new statuses can be added with minimal disruption.

For sorting, I used the Strategy pattern, defining an OrderSortStrategy interface with multiple implementations (Newest, Oldest Unpaid). A Factory class (OrderSortFactory) selects the correct strategy at runtime. This design allows new ordering rules to be added without modifying existing code.

These patterns were chosen to make the codebase navigable and extensible, aligning with the assessment’s requirement to support future rules and states with minimal disruption.

2. **Security & Robustness (Hostile Input Prevention):**

Via the use of DTOs, the request payloads (`OrderCreateRequest`, `OrderUpdateRequest`) physically do not contain fields for `orderId`, `status`, or `totalAmount`. This completely neutralizes hostile inputs attempting to force a specific ID, bypass payment steps, or manipulate the financial total. The server strictly computes these values.

Aside from that, the system aggressively rejects invalid states (e.g., empty item lists, negative item quantities, transitioning to `SHIPPED` from `CREATED`, modifying items post-payment) and returns appropriate HTTP status codes (`400 Bad Request` for validation failures, `409 Conflict` for state machine violations).

### What I'd improve given more time:

* Add a `@SpringBootTest` with a real H2 datasource to automate what's currently only manually verified (e.g. confirming exception handling end-to-end through the real repository layer, rather than relying on a mocked service in `@WebMvcTest`).