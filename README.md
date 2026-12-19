# Arabic-First White-Label E-Commerce Platform

<!-- ARCHITECTURE-TRACKS-START -->
## Event-Driven Microservices Architecture (Strangler-Fig Evolution)

Standalone **Event-Driven Microservices** edition evolved via the **Strangler Fig** pattern from a 15-schema Java 21 / Spring Boot 4.2.0 Modular Monolith, powered by **Apache Kafka 3.9 (KRaft)** and **PostgreSQL 17**, with **zero changes** to the Angular 22 frontends (Storefront SSR `:4200` & Admin CSR `:4300`) and **zero OpenAPI contract drift**.

### Distributed Service Topology

| Service / Component | Port | Ownership & Role | Key Engineering Patterns |
| :--- | :---: | :--- | :--- |
| **`api-gateway`** | `8080` | Unified edge proxy for Storefront & Admin | Java 21 Virtual Threads, `X-Correlation-Id`, live SSE pass-through, per-route **Circuit Breaker** (`CLOSED`/`OPEN`/`HALF_OPEN`) |
| **`core-platform`** | `8081` | Transactional Core (Catalog, Identity, Cart, Orders, Payments) | ACID checkout, **Transactional Outbox** (`ordering.outbox_event`), ArchUnit DAG boundaries |
| **`notification-service`** | `8082` | Owns `notification` schema & live admin alerts | Kafka Consumer, **Idempotent Inbox** (`notification.inbox_event`), 3x retry + **DLT**, live **SSE** stream |
| **`reporting-service`** | `8083` | Owns `reporting` schema & KPI/export engine | Workload isolation, streaming **SXSSF Excel** (50k+ rows), Arabic RTL **Word/PDF**, Kafka `EXPORT_READY` & audit publisher |
| **Apache Kafka (KRaft)** | `9092` | Event backbone (Kafka UI on `:8090`) | `ecommerce.ordering.events`, `ecommerce.notification.commands`, `ecommerce.audit.events` + `*.DLT` |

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

### Quick Start (Microservices Stack)

- **Local Development (Windows / PowerShell):**
  ```powershell
  .\scripts\start-microservices.ps1
  # Stop all services & Kafka:
  .\scripts\stop-microservices.ps1
  ```
- **Full Containerized Stack (Docker Compose):**
  ```bash
  docker compose -f deploy/docker-compose.microservices.yml up --build
  ```

### Architecture & Diagnostics Links
- **Architecture Decision Record:** [`docs/ADR-001-STRANGLER-FIG-MICROSERVICES.md`](https://github.com/Zakaria95Ahmed/commerce-core-microservices/blob/main/docs/ADR-001-STRANGLER-FIG-MICROSERVICES.md)
- **Full Distributed Compose:** [`deploy/docker-compose.microservices.yml`](https://github.com/Zakaria95Ahmed/commerce-core-microservices/blob/main/deploy/docker-compose.microservices.yml)
- **Release Tag:** [`v2.0.0-microservices`](https://github.com/Zakaria95Ahmed/commerce-core-microservices/releases/tag/v2.0.0-microservices)
- **Live Gateway Diagnostics:** `/api/v1/gateway/routes` and `/api/v1/gateway/circuits`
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