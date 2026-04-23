# order-service

A production-ready Spring Boot microservice skeleton demonstrating event-driven architecture with Apache Kafka. Built as a clean, well-structured reference for backend engineers working with Java microservices.

---

## Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Configuration](#configuration)
- [API Reference](#api-reference)
- [Kafka Topics](#kafka-topics)
- [Running Tests](#running-tests)
- [Docker](#docker)
- [Design Decisions](#design-decisions)
- [Extending This Skeleton](#extending-this-skeleton)

---

## Overview

This service handles order creation and status tracking in an event-driven system. When an order is created via the REST API, the service:

1. Persists the order (in-memory for this skeleton — swap with JPA/MongoDB for production)
2. Publishes an `OrderCreatedEvent` to Kafka for downstream consumers
3. Listens for `OrderProcessedEvent` messages from other services and updates order status accordingly

This pattern — **command in via REST, events out via Kafka** — is the core of most banking and e-commerce microservice platforms.

---

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│                     order-service                       │
│                                                         │
│  POST /api/v1/orders                                    │
│       │                                                 │
│       ▼                                                 │
│  OrderController ──► OrderService ──► OrderEventProducer│
│                           │                    │        │
│                       OrderStore         Kafka Topic    │
│                           │            order.created    │
│                           ▼                             │
│                  OrderEventConsumer                     │
│                       ▲                                 │
│                       │                                 │
│                 Kafka Topic                             │
│               order.processed                          │
│         (published by another service)                  │
└─────────────────────────────────────────────────────────┘
```

### Event Flow

```
Client          order-service        Kafka              Other Service
  │                  │                 │                      │
  │  POST /orders    │                 │                      │
  │─────────────────►│                 │                      │
  │                  │  publish event  │                      │
  │                  │────────────────►│  order.created       │
  │  201 Created     │                 │─────────────────────►│
  │◄─────────────────│                 │                      │
  │                  │                 │  order.processed     │
  │                  │◄────────────────│◄─────────────────────│
  │                  │  update status  │                      │
  │                  │                 │                      │
  │  GET /orders/:id │                 │                      │
  │─────────────────►│                 │                      │
  │  200 (CONFIRMED) │                 │                      │
  │◄─────────────────│                 │                      │
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.2 |
| Language | Java 17 |
| Messaging | Apache Kafka + Spring Kafka |
| API | Spring Web MVC (REST) |
| Validation | Jakarta Bean Validation |
| Observability | Spring Boot Actuator |
| Build | Maven |
| Containerization | Docker + Docker Compose |
| Testing | JUnit 5 + Mockito + AssertJ |
| Boilerplate reduction | Lombok |

---

## Project Structure

```
order-service/
├── src/
│   ├── main/
│   │   ├── java/ir/aliakrami/orderservice/
│   │   │   ├── OrderServiceApplication.java   # Entry point
│   │   │   ├── config/
│   │   │   │   └── KafkaTopicConfig.java       # Topic definitions
│   │   │   ├── controller/
│   │   │   │   ├── OrderController.java        # REST endpoints
│   │   │   │   └── GlobalExceptionHandler.java # Error handling
│   │   │   ├── dto/
│   │   │   │   ├── CreateOrderRequest.java     # Input validation
│   │   │   │   └── OrderResponse.java          # API response shape
│   │   │   ├── event/
│   │   │   │   ├── OrderCreatedEvent.java      # Outbound Kafka event
│   │   │   │   └── OrderProcessedEvent.java    # Inbound Kafka event
│   │   │   ├── model/
│   │   │   │   └── Order.java                  # Domain model
│   │   │   ├── producer/
│   │   │   │   └── OrderEventProducer.java     # Kafka publisher
│   │   │   ├── consumer/
│   │   │   │   └── OrderEventConsumer.java     # Kafka listener
│   │   │   └── service/
│   │   │       └── OrderService.java           # Business logic
│   │   └── resources/
│   │       └── application.yml                 # Configuration
│   └── test/
│       └── java/ir/aliakrami/orderservice/
│           └── OrderServiceTest.java           # Unit tests
├── docker-compose.yml                          # Kafka + Zookeeper + UI
├── Dockerfile                                  # Multi-stage build
├── pom.xml
└── README.md
```

---

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.8+
- Docker + Docker Compose

### 1. Clone the repository

```bash
git clone https://github.com/aliakrami/order-service.git
cd order-service
```

### 2. Start Kafka locally

```bash
docker-compose up -d
```

This starts:
- **Zookeeper** on port `2181`
- **Kafka broker** on port `9092`
- **Kafka UI** on [http://localhost:8090](http://localhost:8090) — browse topics and messages visually

Wait ~10 seconds for Kafka to be ready, then verify:

```bash
docker-compose ps
```

### 3. Run the service

```bash
./mvnw spring-boot:run
```

The service starts on [http://localhost:8080](http://localhost:8080).

### 4. Verify health

```bash
curl http://localhost:8080/actuator/health
```

Expected response:
```json
{
  "status": "UP"
}
```

---

## Configuration

All configuration is in `src/main/resources/application.yml`. Key properties:

| Property | Default | Description |
|---|---|---|
| `spring.kafka.bootstrap-servers` | `localhost:9092` | Kafka broker address |
| `kafka.topics.order-created` | `order.created` | Topic for outbound events |
| `kafka.topics.order-processed` | `order.processed` | Topic for inbound events |
| `server.port` | `8080` | HTTP port |

### Environment variable overrides

The Kafka broker address can be overridden via environment variable — useful for Docker or Kubernetes deployments:

```bash
export KAFKA_BOOTSTRAP_SERVERS=my-kafka-host:9092
./mvnw spring-boot:run
```

---

## API Reference

### Create an order

**POST** `/api/v1/orders`

**Request body:**
```json
{
  "customerId": "customer-123",
  "productId": "product-456",
  "quantity": 2,
  "totalAmount": 99.99
}
```

**Response `201 Created`:**
```json
{
  "orderId": "a3f1c2d4-...",
  "customerId": "customer-123",
  "productId": "product-456",
  "quantity": 2,
  "totalAmount": 99.99,
  "status": "PENDING",
  "createdAt": "2025-04-18T10:23:45.123Z"
}
```

**Validation error `400 Bad Request`:**
```json
{
  "status": 400,
  "message": "Validation failed",
  "details": {
    "quantity": "Quantity must be at least 1",
    "customerId": "Customer ID is required"
  },
  "timestamp": "2025-04-18T10:23:45.123Z"
}
```

---

### Get an order

**GET** `/api/v1/orders/{orderId}`

**Response `200 OK`:**
```json
{
  "orderId": "a3f1c2d4-...",
  "customerId": "customer-123",
  "productId": "product-456",
  "quantity": 2,
  "totalAmount": 99.99,
  "status": "CONFIRMED",
  "createdAt": "2025-04-18T10:23:45.123Z"
}
```

**Not found `404`:**
```json
{
  "status": 404,
  "message": "Order not found: a3f1c2d4-...",
  "timestamp": "2025-04-18T10:23:45.123Z"
}
```

---

### Try it end-to-end with curl

```bash
# 1. Create an order
curl -s -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "customer-123",
    "productId": "product-456",
    "quantity": 2,
    "totalAmount": 99.99
  }' | jq .

# 2. Copy the orderId from the response, then fetch it
curl -s http://localhost:8080/api/v1/orders/{orderId} | jq .

# 3. Open Kafka UI to see the published event
open http://localhost:8090
```

---

## Kafka Topics

| Topic | Direction | Event Type | Description |
|---|---|---|---|
| `order.created` | Outbound | `OrderCreatedEvent` | Published when a new order is accepted |
| `order.processed` | Inbound | `OrderProcessedEvent` | Consumed when a downstream service processes the order |

### OrderCreatedEvent schema

```json
{
  "eventId": "uuid",
  "orderId": "uuid",
  "customerId": "string",
  "productId": "string",
  "quantity": "integer",
  "totalAmount": "decimal",
  "occurredAt": "ISO-8601 timestamp"
}
```

### OrderProcessedEvent schema

```json
{
  "eventId": "uuid",
  "orderId": "uuid",
  "status": "CONFIRMED | COMPLETED | CANCELLED",
  "message": "string",
  "occurredAt": "ISO-8601 timestamp"
}
```

### Simulate an inbound event manually

You can publish a test `OrderProcessedEvent` directly from the Kafka UI at [http://localhost:8090](http://localhost:8090), or using the Kafka CLI:

```bash
docker exec -it kafka kafka-console-producer \
  --broker-list localhost:9092 \
  --topic order.processed

# Then paste:
{"eventId":"test-001","orderId":"YOUR_ORDER_ID","status":"CONFIRMED","message":"Payment verified","occurredAt":"2025-04-18T10:00:00Z"}
```

---

## Running Tests

```bash
# Run all tests
./mvnw test

# Run with output
./mvnw test -pl . -Dtest=OrderServiceTest -Dsurefire.failIfNoSpecifiedTests=false
```

Tests use Mockito to isolate the Kafka producer — no broker is needed to run the test suite.

---

## Docker

### Build the image

```bash
docker build -t order-service:latest .
```

### Run with Docker

```bash
# Start Kafka first
docker-compose up -d zookeeper kafka

# Run the service
docker run -p 8080:8080 \
  -e KAFKA_BOOTSTRAP_SERVERS=host.docker.internal:9092 \
  order-service:latest
```

---

## Design Decisions

**Why an in-memory store instead of a database?**
This skeleton focuses on the Kafka integration pattern. Replacing the `ConcurrentHashMap` with a Spring Data JPA repository requires only changing `OrderService` — the rest of the codebase stays the same. See [Extending This Skeleton](#extending-this-skeleton).

**Why `CompletableFuture` for Kafka publishing?**
Fire-and-forget with async callbacks gives better throughput than blocking on each send. The callback logs success (partition + offset) and failure, making it easy to wire in dead-letter handling or metrics.

**Why separate `event` and `model` packages?**
Domain models and Kafka event schemas evolve independently. Keeping them separate avoids coupling your internal data model to the message contract — important when multiple services consume the same topic.

**Why 3 partitions per topic?**
A sensible default for development that allows up to 3 parallel consumers in the same group. In production, partition count should be sized based on throughput and consumer group size.

---

## Extending This Skeleton

| Goal | What to change |
|---|---|
| Add a real database | Replace `ConcurrentHashMap` in `OrderService` with a Spring Data JPA/MongoDB repository |
| Add Kafka retry + dead-letter | Configure `DefaultErrorHandler` with `DeadLetterPublishingRecoverer` in a `KafkaConfig` bean |
| Add schema registry | Replace `JsonSerializer` with `KafkaAvroSerializer` and add Confluent Schema Registry to `docker-compose.yml` |
| Add security | Add `spring-boot-starter-security` + JWT filter, or wire Keycloak via `spring-boot-starter-oauth2-resource-server` |
| Add distributed tracing | Add `spring-boot-starter-actuator` + Micrometer Tracing + Zipkin/Jaeger |
| Containerize fully | Add the service itself to `docker-compose.yml` with `depends_on: kafka` |

---

## Author

**Ali Akrami** — Senior Backend Engineer specializing in Java, microservices, distributed systems, and cloud-native architecture.

[LinkedIn](https://linkedin.com/in/aliakrami)
