package com.ecommerce.reporting.application;

import com.ecommerce.reporting.api.ReportingExportDataPort;
import com.ecommerce.reporting.api.ReportingExportDataPort.ExportDataset;
import com.ecommerce.reporting.domain.entity.ExportJob;
import com.ecommerce.reporting.domain.model.ExportFormat;
import com.ecommerce.reporting.domain.model.ExportJobStatus;
import com.ecommerce.reporting.domain.model.ExportReportType;
import com.ecommerce.reporting.infrastructure.export.ServerExportEngine;
import com.ecommerce.reporting.infrastructure.persistence.ExportJobRepository;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class ExportJobService {

    public static final int SYNC_ROW_LIMIT = 5_000;
    private static final Logger log = LoggerFactory.getLogger(ExportJobService.class);

    private final ExportJobRepository jobRepository;
    private final ReportingExportDataPort dataPort;
    private final ServerExportEngine exportEngine;
    private final Path exportDir;
    private final ExecutorService asyncExecutor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "reporting-export-worker");
        t.setDaemon(true);
        return t;
    });

    public ExportJobService(
            ExportJobRepository jobRepository,
            ReportingExportDataPort dataPort,
            ServerExportEngine exportEngine,
            @Value("${app.reporting.export-dir:./storage/exports}") String exportDir
    ) {
        this.jobRepository = jobRepository;
        this.dataPort = dataPort;
        this.exportEngine = exportEngine;
        this.exportDir = Paths.get(exportDir).toAbsolutePath().normalize();
    }

    public record ExportJobResponse(
            UUID id,
            ExportReportType reportType,
            ExportFormat format,
            String locale,
            ExportJobStatus status,
            int rowCount,
            boolean asyncMode,
            String fileName,
            String downloadUrl,
            String requestedBy,
            String errorMessage,
            Instant createdAt,
            Instant completedAt
    ) {
    }

    public record ExportDownloadPayload(
            String fileName,
            String contentType,
            Path filePath
    ) {
    }

    @Transactional
    public ExportJobResponse createExportJob(
            ExportReportType reportType,
            ExportFormat format,
            String acceptLanguage,
            String searchQuery,
            boolean forceAsync
    ) {
        enforceReportPermission(reportType);
        String locale = (acceptLanguage != null && acceptLanguage.trim().toLowerCase(Locale.ROOT).startsWith("en")) ? "en" : "ar";
        String actor = AuthenticatedUser.current().map(AuthenticatedUser::username).orElse("admin");

        ExportDataset dataset = dataPort.loadDataset(reportType.name(), locale, searchQuery);
        boolean runAsync = forceAsync || dataset.rows().size() > SYNC_ROW_LIMIT;

        ExportJob job = jobRepository.save(ExportJob.queued(reportType, format, locale, runAsync, actor, Instant.now()));
        if (runAsync) {
            UUID jobId = job.getId();
            Runnable workerTask = () -> asyncExecutor.submit(() -> executeAndPersist(jobId, dataset, actor));
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        workerTask.run();
                    }
                });
            } else {
                workerTask.run();
            }
            return toResponse(job);
        }

        ExportJob completed = executeAndPersist(job.getId(), dataset, actor);
        return toResponse(completed);
    }

    @Transactional(readOnly = true)
    public List<ExportJobResponse> listRecentJobs() {
        return jobRepository.findTop30ByOrderByCreatedAtDesc().stream()
                .map(ExportJobService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ExportJobResponse getJob(UUID jobId) {
        ExportJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EXPORT_JOB_NOT_FOUND", "Export job not found"));
        return toResponse(job);
    }

    @Transactional(readOnly = true)
    public ExportDownloadPayload resolveDownload(UUID jobId) {
        ExportJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "EXPORT_JOB_NOT_FOUND", "Export job not found"));
        enforceReportPermission(job.getReportType());
        if (job.getStatus() != ExportJobStatus.READY || job.getStoredPath() == null) {
            throw new DomainException(HttpStatus.CONFLICT, "EXPORT_NOT_READY", "Export file is not ready yet");
        }
        Path path = exportDir.resolve(job.getStoredPath()).normalize();
        if (!path.startsWith(exportDir) || !Files.isRegularFile(path)) {
            throw new DomainException(HttpStatus.NOT_FOUND, "EXPORT_FILE_MISSING", "Export file no longer exists on storage");
        }
        return new ExportDownloadPayload(job.getFileName(), job.getFormat().contentType(), path);
    }

    private ExportJob executeAndPersist(UUID jobId, ExportDataset dataset, String actor) {
        ExportJob job = jobRepository.findById(jobId).orElseThrow();
        job.markRunning();
        jobRepository.save(job);
        try {
            Files.createDirectories(exportDir);
            String dateStamp = LocalDate.now(ZoneOffset.UTC).toString();
            String fileName = job.getReportType().name().toLowerCase(Locale.ROOT) + "-" + dateStamp + job.getFormat().extension();
            String storedFilename = job.getId() + job.getFormat().extension();
            Path targetPath = exportDir.resolve(storedFilename).normalize();
            try (OutputStream out = Files.newOutputStream(targetPath)) {
                exportEngine.writeExport(job.getFormat(), dataset, job.getLocale(), out);
            }
            job.markReady(dataset.rows().size(), fileName, storedFilename, Instant.now());
            ExportJob saved = jobRepository.save(job);
            dataPort.recordExportAudit(saved.getId(), saved.getReportType().name(), saved.getFormat().name(), saved.getRowCount(), actor);
            if (saved.isAsyncMode()) {
                dataPort.notifyExportReady(saved.getId(), saved.getReportType().name(), saved.getFormat().name(), fileName, actor);
            }
            return saved;
        } catch (Exception ex) {
            log.error("Server export job {} failed: {}", jobId, ex.getMessage(), ex);
            job.markFailed(ex.getMessage(), Instant.now());
            return jobRepository.save(job);
        }
    }

    private static void enforceReportPermission(ExportReportType reportType) {
        AuthenticatedUser current = AuthenticatedUser.current().orElse(null);
        if (current == null) {
            return;
        }
        if (!current.hasPermission(reportType.requiredPermission()) && !current.hasRole("SUPER_ADMIN")) {
            throw new DomainException(
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN",
                    "Missing required permission: " + reportType.requiredPermission()
            );
        }
    }

    private static ExportJobResponse toResponse(ExportJob job) {
        String downloadUrl = job.getStatus() == ExportJobStatus.READY
                ? "/api/v1/admin/reports/exports/" + job.getId() + "/download"
                : null;
        return new ExportJobResponse(
                job.getId(),
                job.getReportType(),
                job.getFormat(),
                job.getLocale(),
                job.getStatus(),
                job.getRowCount(),
                job.isAsyncMode(),
                job.getFileName(),
                downloadUrl,
                job.getRequestedBy(),
                job.getErrorMessage(),
                job.getCreatedAt(),
                job.getCompletedAt()
        );
    }
}