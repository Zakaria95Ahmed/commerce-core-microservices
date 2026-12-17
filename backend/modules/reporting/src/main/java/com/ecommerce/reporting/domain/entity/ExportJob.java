package com.ecommerce.reporting.domain.entity;

import com.ecommerce.reporting.domain.model.ExportFormat;
import com.ecommerce.reporting.domain.model.ExportJobStatus;
import com.ecommerce.reporting.domain.model.ExportReportType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "export_job", schema = "reporting")
public class ExportJob {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "report_type", nullable = false, length = 40)
    private ExportReportType reportType;

    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, length = 16)
    private ExportFormat format;

    @Column(name = "locale", nullable = false, length = 10)
    private String locale;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ExportJobStatus status;

    @Column(name = "row_count", nullable = false)
    private int rowCount;

    @Column(name = "async_mode", nullable = false)
    private boolean asyncMode;

    @Column(name = "file_name", length = 200)
    private String fileName;

    @Column(name = "stored_path", length = 500)
    private String storedPath;

    @Column(name = "requested_by", nullable = false, length = 80)
    private String requestedBy;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected ExportJob() {
        // Required by JPA
    }

    private ExportJob(
            UUID id,
            ExportReportType reportType,
            ExportFormat format,
            String locale,
            boolean asyncMode,
            String requestedBy,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.reportType = Objects.requireNonNull(reportType, "reportType is required");
        this.format = Objects.requireNonNull(format, "format is required");
        this.locale = "en".equalsIgnoreCase(locale) ? "en" : "ar";
        this.status = ExportJobStatus.QUEUED;
        this.asyncMode = asyncMode;
        this.requestedBy = (requestedBy == null || requestedBy.isBlank()) ? "admin" : requestedBy.trim();
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
    }

    public static ExportJob queued(
            ExportReportType reportType,
            ExportFormat format,
            String locale,
            boolean asyncMode,
            String requestedBy,
            Instant now
    ) {
        return new ExportJob(UUID.randomUUID(), reportType, format, locale, asyncMode, requestedBy, now);
    }

    public void markRunning() {
        this.status = ExportJobStatus.RUNNING;
    }

    public void markReady(int rowCount, String fileName, String storedPath, Instant now) {
        this.status = ExportJobStatus.READY;
        this.rowCount = Math.max(0, rowCount);
        this.fileName = fileName;
        this.storedPath = storedPath;
        this.errorMessage = null;
        this.completedAt = Objects.requireNonNull(now, "completedAt is required");
    }

    public void markFailed(String error, Instant now) {
        this.status = ExportJobStatus.FAILED;
        this.errorMessage = error != null && error.length() > 1000 ? error.substring(0, 1000) : error;
        this.completedAt = Objects.requireNonNull(now, "completedAt is required");
    }

    public UUID getId() { return id; }
    public ExportReportType getReportType() { return reportType; }
    public ExportFormat getFormat() { return format; }
    public String getLocale() { return locale; }
    public ExportJobStatus getStatus() { return status; }
    public int getRowCount() { return rowCount; }
    public boolean isAsyncMode() { return asyncMode; }
    public String getFileName() { return fileName; }
    public String getStoredPath() { return storedPath; }
    public String getRequestedBy() { return requestedBy; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
}