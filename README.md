# Order Service Backend (Part 1)

A backend service for a simple e-commerce shop, built with Spring Boot. This README covers Part 1 of the assessment: full CRUD for orders, RESTful conventions, and a unit test suite. Part 2 (status transition rules, cancellation reasons, item immutability, named sort strategies) is implemented as a separate, subsequent commit.

## Prerequisites

- **JDK 21**: Required to run the build.
- No local Gradle installation is needed (the included wrapper handles it).

## Tech Stack

- **Java**: 21
- **Spring Boot**: 4.1.0
- **Build tool**: Gradle
- **Testing**: JUnit 5, Mockito, Spring's `@WebMvcTest` / MockMvc, JaCoCo for coverage

## Database
By default, the application runs against an in-memory **H2 database** — no external setup is required. Data does not persist across restarts. 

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

Returns `201 Created` with a server-generated `orderId`, status: `CREATED`, and a computed `totalAmount` of 3.70.

### Read a single order

```bash
curl http://localhost:8080/api/orders/{id}
```

Returns `200 OK`, or `404 Not Found` if the id doesn't exist, or `400 Bad Request` if the id isn't a valid UUID.

### List orders (paginated)

```bash
curl "http://localhost:8080/api/orders?page=0&size=20&sort=createdAt"
```

Returns a paginated envelope (`content`, `totalElements`, `totalPages`, etc.). Invalid sort fields or negative page/size values return `400 Bad Request`.

### Update an order

```bash
curl -X PUT http://localhost:8080/api/orders/{id} \
  -H "Content-Type: application/json" \
  -d '{
        "customerName": "Andi Wijaya",
        "items": [
          { "productName": "Orange", "quantity": 2, "unitPrice": 1.00 }
        ],
        "status": "PAID"
      }'
```

`status` is optional — if omitted, the order's current status is left unchanged. `totalAmount` is always recomputed server-side from the submitted items.

### Cancel an order

Handled through the same update endpoint:

```bash
curl -X PUT http://localhost:8080/api/orders/{id} \
  -H "Content-Type: application/json" \
  -d '{ "customerName": "Andi Wijaya", "items": [...], "status": "CANCELLED" }'
```

### Delete an order

```bash
curl -X DELETE http://localhost:8080/api/orders/{id}
```

Returns `200 OK`. A repeated delete on the same id returns `404 Not Found`.

## Design Decisions

* `totalAmount` is server-computed, never client-supplied. It's calculated from the submitted line items on every create and update. Any `totalAmount` value sent by the client is silently ignored since the server's computed value always wins in this case. This also means the "total that does not match the line items" case from the spec can't occur because there is no client-supplied total to disagree with.
* `orderId`, `createdAt`, `updatedAt` are entirely server-managed. They have no corresponding fields in the create/update request DTOs, so a client cannot set or override them regardless of what's included in the request body.
* `status` is unconstrained in Part 1. Any of the five enum values can be set via the update endpoint, in any order, with no sequencing rules such as `CREATED` → `DELIVERED` directly is currently allowed. This is intentional: the spec introduces transition constraints (`SHIPPED` requires `PAID` first, no reactivating `DELIVERED`/`CANCELLED`) explicitly in Part 2, not Part 1. Part 2 will add this validation on top of the existing update path.
* `status` is optional on update; omitting it leaves the current status unchanged, rather than requiring every `PUT` to restate it. This avoids accidentally resetting an order's status when only `customerName` or items are being changed.
* Cancel for now isn't a separate endpoint in Part 1. It's handled via the generic `PUT` endpoint with status: `CANCELLED`, consistent with how "pay" and "ship" are also just status changes through the same update path. This may be revisited in Part 2, since cancellation will require a reason field that doesn't belong on the general update DTO.
* Validation failures return structured, field-level errors (`400`) via a global exception handler, covering empty item lists, negative quantities, missing/blank `customerName`, malformed UUIDs in the path, malformed JSON bodies, and invalid enum values for `status` with a message listing the allowed values.
* Sorting and pagination are validated explicitly. Unknown sort fields and negative page/size values return `400 Bad Request` rather than propagating an unhandled exception. Named sort strategies (e.g. `?sort=newest` as shown in the spec's reference request) are deferred to Part 2, since the spec explicitly frames extensible named ordering rules as a Part 2 requirement; Part 1 accepts raw entity field names for sorting.

### Assumptions:

* Currency is not modelled explicitly; all monetary values are treated as a single implicit currency.
* `unitPrice` and `totalAmount` use `BigDecimal` for precision; no explicit rounding strategy is applied beyond what's submitted.
* Line item `quantity` must be a positive integer (≥ 1); zero or negative quantities are rejected.
* No authentication/authorization is implemented in Part 1. All endpoints are unauthenticated.

### Scope deliberately omitted from Part 1 (per spec, these are introduced in Part 2):

* Status transition legality rules
* Cancellation reason requirement
* Item immutability after payment
* Named, extensible sort strategies

### What I'd improve given more time:

* Add a `@SpringBootTest` with a real H2 datasource to automate what's currently only manually verified (e.g. confirming `PropertyReferenceException` handling end-to-end through the real repository layer, rather than relying on a mocked service in `@WebMvcTest`).
* Add a constants-based approach for sortable field names to avoid raw string references to entity fields.

