# Tomato Live — System Architecture

## 1. Overview

Tomato Live is a Java 21 and Spring Boot backend for a food delivery platform. The application is designed around secure REST APIs, reliable order processing, data consistency, and asynchronous backend workflows.

The system uses PostgreSQL for persistent data storage and Redis for supporting infrastructure.

## 2. Technology Stack

- **Language:** Java 21
- **Framework:** Spring Boot 4
- **Security:** Spring Security, JWT, BCrypt
- **Database:** PostgreSQL
- **Cache / Supporting Infrastructure:** Redis-compatible service
- **ORM:** Spring Data JPA / Hibernate
- **API Documentation:** OpenAPI / Swagger
- **Deployment:** Docker, Render
- **Build Tool:** Maven

## 3. Package Structure

The application follows a package-by-type structure:

```text
com.example.tomatolive
├── config
├── controller
├── dto
├── entity
├── exception
├── repository
├── security
└── service
```

### Package Responsibilities

| Package | Responsibility |
|---|---|
| controller | Handles HTTP requests and responses |
| dto | Request and response data transfer objects |
| entity | JPA entities mapped to database tables |
| repository | Database access through Spring Data JPA |
| service | Business logic and transaction handling |
| security | JWT authentication and request filtering |
| config | Application and infrastructure configuration |
| exception | Centralized exception handling |

Controllers communicate with services, services coordinate business logic, and repositories handle persistence. DTOs are used at API boundaries rather than exposing JPA entities directly.

## 4. Authentication Flow

1. A user registers through `POST /api/auth/register`.
2. The password is hashed using BCrypt before storage.
3. A user logs in through `POST /api/auth/login`.
4. The server validates credentials and issues a JWT.
5. Protected requests include the token in the `Authorization: Bearer <token>` header.
6. The JWT filter validates the token and establishes the authenticated user context.
7. Role-based authorization controls access to protected resources.

Supported roles include CUSTOMER, RESTAURANT, RIDER, and ADMIN. Public registration does not allow ADMIN role creation.

## 5. Order Management Flow

The order management module handles order creation, retrieval, and lifecycle transitions.

- Orders use UUID identifiers.
- Order items are persisted separately.
- Order status changes follow an explicit state-transition workflow.
- Idempotency records help prevent duplicate order creation when clients retry requests.
- Order events maintain a record of relevant lifecycle changes.
- Optimistic locking through `@Version` helps protect against concurrent updates.

The order workflow is designed to preserve data consistency during concurrent operations.

## 6. Payment Webhook Flow

The payment webhook endpoint receives payment provider events.

1. The application receives the raw request body and signature header.
2. It verifies the HMAC-SHA256 signature using a server-side secret.
3. It validates the signature timestamp to reject stale requests.
4. It checks the payment event identifier to prevent duplicate processing.
5. It processes valid events within a transaction.
6. Successful payment events update the associated order's payment state.

Webhook secrets are supplied through environment variables and are not stored in source code.

## 7. Error Handling

A centralized exception handler provides consistent API error responses.

The response structure includes:

- `timestamp`
- `status`
- `code`
- `message`
- `details`

Validation failures, missing resources, malformed JSON, duplicate email registrations, and unexpected server errors are handled centrally.

## 8. Database Design Principles

The application uses PostgreSQL with Spring Data JPA.

Key design decisions include:

- UUID identifiers for core user and order records.
- Explicit identifier columns instead of unnecessary entity relationships.
- Database constraints for data integrity.
- Optimistic locking for concurrent order updates.
- Transaction boundaries around operations that must succeed or fail together.

## 9. Deployment Architecture

The application is packaged using a multi-stage Docker build.

- Maven and Java 21 are used to build the application.
- A Java 21 runtime image executes the packaged JAR.
- The application is deployed on Render.
- PostgreSQL and Redis-compatible infrastructure are configured through environment variables.

Sensitive configuration such as database credentials, JWT secrets, and webhook secrets is not committed to Git.

## 10. Future Improvements

The following areas are intended extensions of the current implementation:

- Queue-driven asynchronous rider dispatch.
- Nearest available rider selection with capacity enforcement.
- Rider location updates and live customer tracking through SSE.
- ETA calculation and continuous tracking updates.
- Expanded automated integration and concurrency tests.
- Production-level monitoring and operational health checks.

These extensions are separate from the currently implemented authentication, order management, and payment webhook functionality.
