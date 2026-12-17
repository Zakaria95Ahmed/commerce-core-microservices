package com.ecommerce.reporting.infrastructure.export;

import com.ecommerce.reporting.api.ReportingExportDataPort.ExportDataset;
import com.ecommerce.reporting.domain.model.ExportFormat;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ServerExportEngineTest {

    private final ServerExportEngine engine = new ServerExportEngine();

    @Test
    void streamsFiftyThousandRowsToValidXlsxWithoutOom() throws Exception {
        List<List<String>> rows = new ArrayList<>(50_000);
        for (int i = 1; i <= 50_000; i++) {
            rows.add(List.of("ORD-" + i, "عميل " + i, "PAID", "1500.00", "EGP"));
        }
        ExportDataset dataset = new ExportDataset(
                "تقرير الطلبات (50 ألف صف)",
                "اختبار الأداء",
                List.of("رقم الطلب", "العميل", "الحالة", "الإجمالي", "العملة"),
                rows
        );

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        engine.writeExport(ExportFormat.XLSX, dataset, "ar", out);
        byte[] bytes = out.toByteArray();

        // PKZIP signature for valid OOXML .xlsx
        assertThat(bytes.length).isGreaterThan(100_000);
        assertThat(bytes[0]).isEqualTo((byte) 0x50);
        assertThat(bytes[1]).isEqualTo((byte) 0x4B);
    }

    @Test
    void generatesValidArabicRtlDocxAndPdf() throws Exception {
        ExportDataset dataset = new ExportDataset(
                "تقرير المبيعات",
                "2026-12-16",
                List.of("المنتج", "السعر", "العملة"),
                List.of(List.of("هاتف ذكي", "25000.00", "EGP"))
        );

        ByteArrayOutputStream docxOut = new ByteArrayOutputStream();
        engine.writeExport(ExportFormat.DOCX, dataset, "ar", docxOut);
        byte[] docxBytes = docxOut.toByteArray();
        assertThat(docxBytes[0]).isEqualTo((byte) 0x50);
        assertThat(docxBytes[1]).isEqualTo((byte) 0x4B);

        ByteArrayOutputStream pdfOut = new ByteArrayOutputStream();
        engine.writeExport(ExportFormat.PDF, dataset, "ar", pdfOut);
        byte[] pdfBytes = pdfOut.toByteArray();
        assertThat(new String(pdfBytes, 0, 5)).isEqualTo("%PDF-");
    }
}