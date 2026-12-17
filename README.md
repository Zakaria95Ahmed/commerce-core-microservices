# Arabic-First White-Label E-Commerce Platform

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