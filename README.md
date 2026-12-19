# Arabic-First White-Label E-Commerce Platform

<!-- ARCHITECTURE-TRACKS-START -->
## Architecture Tracks (Dual-Branch Strategy)

This repository intentionally maintains **two parallel, production-verified architecture tracks** sharing the same PostgreSQL 17 database schema design and untouched Angular 22 frontends (Storefront SSR `:4200` & Admin CSR `:4300`):

| Track / Branch | Architecture Style | Target Use Case | Key Highlights |
| :--- | :--- | :--- | :--- |
| **[`main`](https://github.com/Zakaria95Ahmed/commerce-core-platform/tree/main)** | **Modular Monolith** (15 Isolated Schemas) | Cost-efficient commercial VPS deployment & strong ACID checkout | ArchUnit-enforced DAG boundaries, Liquibase per module, OpenAPI 3.1 zero-drift, single-JVM simplicity |
| **[`microservices-evolution`](https://github.com/Zakaria95Ahmed/commerce-core-platform/tree/microservices-evolution)** (`v2.0.0-microservices`) | **Event-Driven Microservices** (Strangler Fig + Apache Kafka) | High-scale distributed systems & workload isolation | Virtual-Thread API Gateway (`:8080`) with Circuit Breaker, Core Platform (`:8081`), Notification Service (`:8082` + SSE + Inbox/DLT), Reporting Service (`:8083` SXSSF/DOCX/PDF) |

### Microservices Evolution Quick Links
- **Architecture Decision Record:** [`docs/ADR-001-STRANGLER-FIG-MICROSERVICES.md`](https://github.com/Zakaria95Ahmed/commerce-core-platform/blob/microservices-evolution/docs/ADR-001-STRANGLER-FIG-MICROSERVICES.md)
- **Full Distributed Stack (Docker Compose):** [`deploy/docker-compose.microservices.yml`](https://github.com/Zakaria95Ahmed/commerce-core-platform/blob/microservices-evolution/deploy/docker-compose.microservices.yml)
- **Release Snapshot:** [`v2.0.0-microservices`](https://github.com/Zakaria95Ahmed/commerce-core-platform/releases/tag/v2.0.0-microservices)

```text
Angular Frontends (:4200 Storefront SSR / :4300 Admin CSR) -- Zero Frontend Changes
                         |
                         v
            API Gateway (:8080, Virtual Threads)
      [Correlation-ID | SSE Streaming | Circuit Breaker]
         /                   |                     \
        v                    v                      v
Core Platform (:8081)  Notification (:8082)   Reporting (:8083)
[Transactional Outbox] [Idempotent Inbox/SSE] [SXSSF/DOCX/PDF]
        |                    ^                      |
        +-----> Apache Kafka 3.9 (KRaft) <----------+
           (ordering.events / notification.commands / audit.events + DLT)
```
<!-- ARCHITECTURE-TRACKS-END -->

- **Backend:** Spring Boot 4.2.0 / Java 21 LTS Modular Monolith (15 domain modules + 4 shared libraries, ArchUnit & Maven Enforcer)
- **Database:** PostgreSQL 17 with per-module schemas & Liquibase XML
- **Frontend:** Angular 22.3 Nx Monorepo (`apps/storefront` SSR + SEO, `apps/admin` CSR + `noindex`, Tailwind v4 logical RTL)
- **Messaging & Contracts:** Transactional Outbox/Inbox, OpenAPI 3.1 (`contracts/openapi/openapi.json`) + `ng-openapi-gen`
- **Features:** JWT + Rotating Refresh Cookie, RBAC + Overrides, Hard Delete Password + Audit, Server Exports (POI SXSSF/XWPF + OpenPDF), Payment Gateways (COD, Paymob, Moyasar), and CRM 360°

## Quick Start (Local Development)
    powershell -ExecutionPolicy Bypass -File .\scripts\start-dev.ps1
    powershell -ExecutionPolicy Bypass -File .\scripts\verify-all.ps1
    powershell -ExecutionPolicy Bypass -File .\scripts\smoke-test-e2e.ps1

## Production Deployment (Docker Compose)
    cp deploy/.env.example deploy/.env
    docker compose -f deploy/docker-compose.prod.yml --env-file deploy/.env up -d --build

## Documentation
- Operational Runbooks: docs/RUNBOOKS.md
- OpenAPI Contract: contracts/openapi/openapi.json