# ADR-001: Strangler-Fig Evolution from Modular Monolith to Event-Driven Microservices

- **Status:** Accepted & Implemented (`microservices-evolution` branch)
- **Date:** 2026-12-19
- **Stack:** Java 21 LTS (Virtual Threads), Spring Boot 4.2.0, PostgreSQL 17, Apache Kafka 3.9 (KRaft), Angular 22 (Storefront SSR + Admin CSR)

## 1. Context & Dual-Track Strategy

The platform was engineered from day one as a **15-schema Domain-Centric Modular Monolith** with strict ArchUnit boundary enforcement (`module.api.*` only, acyclic DAG, zero Lombok).

- **`main` branch (Commercial Delivery):** Remains a single-deployable Modular Monolith for cost-efficient VPS hosting (~4 GB RAM) and atomic ACID checkout transactions (inventory + coupons + payment + order).
- **`microservices-evolution` branch (Scale & Distributed Architecture):** Demonstrates incremental **Strangler Fig** extraction of high-leverage workloads without breaking the OpenAPI contract or modifying a single line in the Angular frontends.

## 2. Extracted Services & Architectural Justification

| Service | Port | Owned Schema / Infra | Why Extracted? |
| :--- | :---: | :--- | :--- |
| **`api-gateway`** | `8080` | Edge Proxy (Virtual Threads) | Unified entry point for Angular (`4200`/`4300`), `X-Correlation-Id` tracing, `X-Gateway-Route`, SSE streaming, and per-route **Circuit Breaker** (`CLOSED`/`OPEN`/`HALF_OPEN`). |
| **`core-platform`** | `8081` | Transactional Core Schemas + `ordering.outbox_event` | Preserves strong ACID consistency for checkout & inventory while publishing domain events via **Transactional Outbox** to Apache Kafka. |
| **`notification-service`** | `8082` | `notification` schema + Kafka Consumer + SSE | Decouples email/in-app/SSE delivery from checkout latency. Uses **Idempotent Inbox** (`notification.inbox_event`), 3x retry backoff, and **Dead Letter Topics (`*.DLT`)**. |
| **`reporting-service`** | `8083` | `reporting` schema + Kafka Producer | **Workload Isolation:** Heavy `SXSSF` Excel (50k+ rows), `XWPF` Word, and `OpenPDF` generation run in an isolated JVM so admin exports never degrade storefront latency. Publishes `EXPORT_READY` to Kafka for cross-service SSE alerts. |

## 3. Event-Driven Choreography (Apache Kafka KRaft)

1. **Order Placement Flow:** `core-platform (8081)` persists order + `ordering.outbox_event` in one ACID transaction -> `KafkaOrderingEventPublisherAdapter` publishes to `ecommerce.ordering.events` (keyed by `orderNumber` for partition ordering) -> `notification-service (8082)` consumes idempotently via `inbox_event` and pushes live SSE to Admin Portal.
2. **Async Export Flow:** `reporting-service (8083)` generates `.xlsx/.docx/.pdf` asynchronously (`afterCommit`) -> publishes `EXPORT_READY` to `ecommerce.notification.commands` and audit record to `ecommerce.audit.events` -> `notification-service (8082)` delivers the live notification to the admin bell.

## 4. Verification & Zero-Drift Guarantees

- **Zero Frontend Changes:** Both Angular apps (`4200` & `4300`) remain pointed at `http://localhost:8080`.
- **Zero OpenAPI Drift:** `server.forward-headers-strategy=framework` ensures `/v3/api-docs` through `api-gateway` matches `contracts/openapi/openapi.json` byte-for-byte.
- **Automated Verification:** ArchUnit boundaries, Gateway Circuit Breaker integration tests, Kafka consumer & DLT unit tests, and 5/5 End-to-End smoke tests all pass.