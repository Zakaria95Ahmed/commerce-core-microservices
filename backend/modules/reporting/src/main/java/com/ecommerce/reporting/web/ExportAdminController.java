package com.ecommerce.reporting.web;

import com.ecommerce.reporting.application.ExportJobService;
import com.ecommerce.reporting.application.ExportJobService.ExportDownloadPayload;
import com.ecommerce.reporting.application.ExportJobService.ExportJobResponse;
import com.ecommerce.reporting.domain.model.ExportFormat;
import com.ecommerce.reporting.domain.model.ExportReportType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/reports/exports")
public class ExportAdminController {

    private final ExportJobService exportJobService;

    public ExportAdminController(ExportJobService exportJobService) {
        this.exportJobService = exportJobService;
    }

    public record CreateExportJobRequest(
            @NotNull ExportReportType reportType,
            @NotNull ExportFormat format,
            String q,
            boolean forceAsync
    ) {
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('order:export', 'product:export', 'crm:read')")
    public ResponseEntity<ExportJobResponse> createExport(
            @Valid @RequestBody CreateExportJobRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        ExportJobResponse res = exportJobService.createExportJob(
                request.reportType(), request.format(), acceptLanguage, request.q(), request.forceAsync()
        );
        HttpStatus status = res.asyncMode() ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(res);
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('order:export', 'product:export', 'crm:read')")
    public List<ExportJobResponse> listJobs() {
        return exportJobService.listRecentJobs();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('order:export', 'product:export', 'crm:read')")
    public ExportJobResponse getJob(@PathVariable("id") UUID id) {
        return exportJobService.getJob(id);
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("hasAnyAuthority('order:export', 'product:export', 'crm:read')")
    public ResponseEntity<Resource> downloadExport(@PathVariable("id") UUID id) {
        ExportDownloadPayload payload = exportJobService.resolveDownload(id);
        Resource resource = new FileSystemResource(payload.filePath());
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(payload.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(payload.contentType()))
                .body(resource);
    }
}