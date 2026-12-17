# Operational Runbooks & Disaster Recovery (RPO / RTO)

## 1. Recovery Objectives (Baseline Targets)
- **RPO (Recovery Point Objective):** <= 24 hours (daily automated pg_dump + media archive; <= 15 minutes when WAL archiving is enabled).
- **RTO (Recovery Time Objective):** <= 30 minutes via scripts/restore-db-media.(ps1|sh).
- **Restore Verification Rule (Spec v2.1 Section 14.3):** A backup is never considered valid until restored into an isolated staging environment and verified.

## 2. Backup & Restore Drill

### Create Verified Backup
    # Linux / macOS
    ./scripts/backup-db-media.sh ecommerce-postgres ecommerce ecommerce

    # Windows PowerShell
    .\scripts\backup-db-media.ps1 -ContainerName ecommerce-postgres

### Execute Restore Drill
    # Linux / macOS
    ./scripts/restore-db-media.sh ./backups/<timestamp> ecommerce-postgres ecommerce ecommerce

    # Windows PowerShell
    .\scripts\restore-db-media.ps1 -BackupDir .\backups\<timestamp> -ContainerName ecommerce-postgres

## 3. Incident Runbooks

### 3.1 Payment Webhook Failure / Missed Settlement
1. Check payment.payment_webhook_event for processing_status and inspect backend logs for INVALID_WEBHOOK_SIGNATURE.
2. Verify PAYMOB_HMAC_SECRET / MOYASAR_WEBHOOK_SECRET environment variables match the merchant dashboard.
3. Trigger manual reconciliation via POST /api/v1/admin/payments/reconcile (requires order:status:update) or wait for the scheduled job.

### 3.2 Outbox Lag / Notification Delivery Delay
1. Query: SELECT status, COUNT(*), MIN(occurred_at) FROM ordering.outbox_event GROUP BY status;
2. Inspect last_error for rows with status = 'FAILED' (retry_count >= 5).
3. Once fixed, reset affected rows to PENDING (retry_count = 0); notification.inbox_event guarantees idempotent delivery.

### 3.3 Liquibase Migration Failure on Deployment
1. Do NOT edit already-applied changeSets.
2. Check databasechangeloglock if a container crashed mid-migration.
3. Roll back APP_IMAGE_TAG to the previous immutable tag and restore from the pre-deployment backup snapshot if needed.

### 3.4 Server Export Job Failure or Disk Pressure
1. Inspect reporting.export_job (status = 'FAILED', error_message).
2. Prune aged generated export files in EXPORT_STORAGE_DIR older than 7 days.
3. Confirm container disk usage has >= 20% free headroom.

### 3.5 Production Deployment & Rollback
1. Tag release image immutably (APP_IMAGE_TAG=x.y.z).
2. Take pre-deploy backup (backup-db-media).
3. Deploy: docker compose -f deploy/docker-compose.prod.yml --env-file deploy/.env up -d
4. Run smoke test (scripts/smoke-test-e2e.sh).
5. On failure, revert APP_IMAGE_TAG to previous known-good tag and re-apply docker compose up -d.