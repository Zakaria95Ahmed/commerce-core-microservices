package com.ecommerce.reporting.api;

import java.util.List;
import java.util.UUID;

public interface ReportingExportDataPort {

    record ExportDataset(
            String title,
            String subtitle,
            List<String> columns,
            List<List<String>> rows
    ) {
    }

    ExportDataset loadDataset(String reportType, String locale, String searchQuery);

    void notifyExportReady(UUID jobId, String reportType, String format, String fileName, String requestedBy);

    void recordExportAudit(UUID jobId, String reportType, String format, int rowCount, String requestedBy);
}