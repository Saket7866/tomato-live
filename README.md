# Tomato Live – Food Delivery Backend

A Java-based backend for a food delivery platform, designed around secure APIs, reliable order processing, and rider delivery workflows.

## Overview

Tomato Live is a Spring Boot backend project that models the core operations of a food delivery system. The project focuses on authentication, order lifecycle management, payment webhook processing, and the foundations for rider dispatch and live order tracking.

## Tech Stack

- **Language:** Java 21
- **Framework:** Spring Boot 4
- **Security:** Spring Security, JWT, BCrypt
- **Database:** PostgreSQL, Spring Data JPA / Hibernate
- **Caching / Messaging Infrastructure:** Redis
- **Build Tool:** Maven
- **Deployment:** Docker, Render
- **API Documentation:** OpenAPI / Swagger

## Implemented Features

### 1. Authentication and Authorization
- User registration and login using JWT authentication.
- Password hashing using BCrypt.
- Role-based access for Customer, Restaurant, Rider, and Admin.
- Protected API endpoints using Spring Security.

### 2. Order Management
- Order creation and retrieval through REST APIs.
- Order lifecycle management with controlled status transitions.
- Idempotency handling to prevent duplicate order processing.
- Order event tracking and transactional updates.

### 3. Payment Webhooks
- Payment webhook endpoint with HMAC-SHA256 signature verification.
- Timestamp validation and constant-time signature comparison.
- Duplicate webhook event handling.
- Transactional payment processing.

### 4. Error Handling
- Centralized exception handling.
- Consistent API error response structure.
- Validation and resource-not-found handling.

## Project Architecture

The application follows a package-by-type structure:

- `controller` – REST API endpoints
- `service` – Business logic
- `repository` – Database access
- `entity` – JPA entities
- `dto` – Request and response objects
- `exception` – Global exception handling
- `config` – Application configuration
- `security` – JWT authentication and authorization

## Running Locally

### Prerequisites
- Java 21
- Maven
- PostgreSQL
- Redis

### Configuration

Configure the following environment variables:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `REDIS_URL`
- `JWT_SECRET`
- `WEBHOOK_SECRET`
- `EVAL_ENABLED`

Do not commit credentials or secret values to source control.

### Run the application

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

## Deployment

The application is containerized using Docker and deployed on Render.

Live API: https://tomato-live-api-tgmz.onrender.com

## Project Status

The core authentication, order management, and payment webhook workflows have been developed. Rider dispatch, live tracking, and production-level scalability are areas requiring further implementation and verification.

## Engineering Focus

This project explores:
- Secure authentication and role-based access.
- Idempotent API and webhook processing.
- Transaction management and data consistency.
- Controlled order state transitions.
- Containerization and cloud deployment.

---

**Note:** This is a learning and backend engineering project. It is not yet a production-validated system.