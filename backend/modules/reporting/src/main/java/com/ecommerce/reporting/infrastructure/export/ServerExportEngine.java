package com.ecommerce.reporting.infrastructure.export;

import com.ecommerce.reporting.api.ReportingExportDataPort.ExportDataset;
import com.ecommerce.reporting.domain.model.ExportFormat;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Server-side document export engine per Spec v2.1 Section 12.2:
 * - Excel (.xlsx) via Apache POI SXSSF streaming (handles 50,000+ rows with bounded heap)
 * - Word (.docx) via Apache POI XWPF with Arabic RTL paragraph & table direction
 * - PDF (.pdf) via OpenPDF with Arabic RTL run direction & Unicode TTF embedding
 * - CSV (.csv) with UTF-8 BOM
 */
@Component
public class ServerExportEngine {

    private static final List<String> CANDIDATE_UNICODE_FONTS = List.of(
            "C:/Windows/Fonts/arial.ttf",
            "C:/Windows/Fonts/tahoma.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
            "/usr/share/fonts/truetype/noto/NotoSansArabic-Regular.ttf"
    );

    public void writeExport(ExportFormat format, ExportDataset dataset, String locale, OutputStream out) throws IOException {
        boolean isRtl = !"en".equalsIgnoreCase(locale);
        switch (format) {
            case XLSX -> writeXlsxStreaming(dataset, isRtl, out);
            case DOCX -> writeDocx(dataset, isRtl, out);
            case PDF -> writePdf(dataset, isRtl, out);
            case CSV -> writeCsv(dataset, out);
        }
    }

    public void writeXlsxStreaming(ExportDataset dataset, boolean isRtl, OutputStream out) throws IOException {
        try (SXSSFWorkbook workbook = new SXSSFWorkbook(100)) {
            workbook.setCompressTempFiles(true);
            SXSSFSheet sheet = workbook.createSheet("Report");
            sheet.setRightToLeft(isRtl);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            var headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            Row headerRow = sheet.createRow(0);
            List<String> cols = dataset.columns();
            for (int c = 0; c < cols.size(); c++) {
                Cell cell = headerRow.createCell(c);
                cell.setCellValue(cols.get(c));
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(c, 20 * 256);
            }

            List<List<String>> rows = dataset.rows();
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                List<String> values = rows.get(r);
                for (int c = 0; c < values.size(); c++) {
                    row.createCell(c).setCellValue(values.get(c) == null ? "" : values.get(c));
                }
            }

            workbook.write(out);
            workbook.dispose();
        }
    }

    public void writeDocx(ExportDataset dataset, boolean isRtl, OutputStream out) throws IOException {
        try (XWPFDocument document = new XWPFDocument()) {
            XWPFParagraph titlePara = document.createParagraph();
            titlePara.setAlignment(isRtl ? ParagraphAlignment.RIGHT : ParagraphAlignment.LEFT);
            if (isRtl) applyRtlParagraph(titlePara);
            XWPFRun titleRun = titlePara.createRun();
            titleRun.setBold(true);
            titleRun.setFontSize(15);
            titleRun.setColor("1E293B");
            titleRun.setText(dataset.title());

            if (dataset.subtitle() != null && !dataset.subtitle().isBlank()) {
                XWPFParagraph subPara = document.createParagraph();
                subPara.setAlignment(isRtl ? ParagraphAlignment.RIGHT : ParagraphAlignment.LEFT);
                if (isRtl) applyRtlParagraph(subPara);
                XWPFRun subRun = subPara.createRun();
                subRun.setFontSize(10);
                subRun.setColor("64748B");
                subRun.setText(dataset.subtitle());
            }

            int colCount = Math.max(1, dataset.columns().size());
            int totalRows = dataset.rows().size() + 1;
            XWPFTable table = document.createTable(totalRows, colCount);
            if (isRtl) {
                var tblPr = table.getCTTbl().getTblPr();
                if (tblPr == null) {
                    tblPr = table.getCTTbl().addNewTblPr();
                }
                tblPr.addNewBidiVisual();
            }

            XWPFTableRow headerRow = table.getRow(0);
            for (int c = 0; c < dataset.columns().size(); c++) {
                XWPFTableCell cell = headerRow.getCell(c);
                cell.setColor("1E293B");
                setCellText(cell, dataset.columns().get(c), true, "FFFFFF", isRtl);
            }

            for (int r = 0; r < dataset.rows().size(); r++) {
                XWPFTableRow row = table.getRow(r + 1);
                List<String> values = dataset.rows().get(r);
                for (int c = 0; c < Math.min(colCount, values.size()); c++) {
                    XWPFTableCell cell = row.getCell(c);
                    if (r % 2 == 1) {
                        cell.setColor("F1F5F9");
                    }
                    setCellText(cell, values.get(c), false, "0F172A", isRtl);
                }
            }

            document.write(out);
        }
    }

    public void writePdf(ExportDataset dataset, boolean isRtl, OutputStream out) throws IOException {
        Document document = new Document(PageSize.A4.rotate(), 24, 24, 28, 28);
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            BaseFont baseFont = resolveUnicodeBaseFont();
            Font titleFont = new Font(baseFont, 14, Font.BOLD, new Color(30, 41, 59));
            Font subFont = new Font(baseFont, 9, Font.NORMAL, new Color(100, 116, 139));
            Font headerFont = new Font(baseFont, 9, Font.BOLD, Color.WHITE);
            Font bodyFont = new Font(baseFont, 8.5f, Font.NORMAL, new Color(15, 23, 42));

            PdfPTable headerBox = new PdfPTable(1);
            headerBox.setWidthPercentage(100);
            if (isRtl) headerBox.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);
            PdfPCell titleCell = new PdfPCell();
            titleCell.setBorder(PdfPCell.NO_BORDER);
            titleCell.setPaddingBottom(8);
            if (isRtl) titleCell.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);
            Paragraph pTitle = new Paragraph(dataset.title(), titleFont);
            pTitle.setAlignment(isRtl ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            titleCell.addElement(pTitle);
            if (dataset.subtitle() != null && !dataset.subtitle().isBlank()) {
                Paragraph pSub = new Paragraph(dataset.subtitle(), subFont);
                pSub.setAlignment(isRtl ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
                titleCell.addElement(pSub);
            }
            headerBox.addCell(titleCell);
            document.add(headerBox);

            int colCount = Math.max(1, dataset.columns().size());
            PdfPTable table = new PdfPTable(colCount);
            table.setWidthPercentage(100);
            table.setHeaderRows(1);
            if (isRtl) table.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);

            Color headerBg = new Color(30, 41, 59);
            Color zebraBg = new Color(241, 245, 249);
            Color borderColor = new Color(203, 213, 225);

            for (String col : dataset.columns()) {
                PdfPCell cell = new PdfPCell(new Phrase(col, headerFont));
                cell.setBackgroundColor(headerBg);
                cell.setBorderColor(headerBg);
                cell.setPadding(6);
                if (isRtl) cell.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);
                table.addCell(cell);
            }

            int rowIdx = 0;
            for (List<String> row : dataset.rows()) {
                for (int c = 0; c < colCount; c++) {
                    String val = c < row.size() && row.get(c) != null ? row.get(c) : "";
                    PdfPCell cell = new PdfPCell(new Phrase(val, bodyFont));
                    if (rowIdx % 2 == 1) cell.setBackgroundColor(zebraBg);
                    cell.setBorderColor(borderColor);
                    cell.setPadding(5);
                    if (isRtl) cell.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);
                    table.addCell(cell);
                }
                rowIdx++;
            }

            document.add(table);
        } catch (Exception e) {
            throw new IOException("PDF generation failed: " + e.getMessage(), e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    public void writeCsv(ExportDataset dataset, OutputStream out) throws IOException {
        out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        try (OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8)) {
            writer.write(joinCsvRow(dataset.columns()));
            writer.write("\r\n");
            for (List<String> row : dataset.rows()) {
                writer.write(joinCsvRow(row));
                writer.write("\r\n");
            }
            writer.flush();
        }
    }

    private static String joinCsvRow(List<String> cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(',');
            String v = cells.get(i) == null ? "" : cells.get(i).replace("\"", "\"\"");
            sb.append('"').append(v).append('"');
        }
        return sb.toString();
    }

    private static void setCellText(XWPFTableCell cell, String text, boolean bold, String hexColor, boolean isRtl) {
        XWPFParagraph p = cell.getParagraphs().isEmpty() ? cell.addParagraph() : cell.getParagraphs().get(0);
        p.setAlignment(isRtl ? ParagraphAlignment.RIGHT : ParagraphAlignment.LEFT);
        if (isRtl) applyRtlParagraph(p);
        XWPFRun run = p.createRun();
        run.setBold(bold);
        run.setFontSize(9);
        run.setColor(hexColor);
        run.setText(text == null ? "" : text);
    }

    private static void applyRtlParagraph(XWPFParagraph p) {
        var pPr = p.getCTP().isSetPPr() ? p.getCTP().getPPr() : p.getCTP().addNewPPr();
        pPr.addNewBidi();
    }

    private static BaseFont resolveUnicodeBaseFont() throws IOException {
        for (String candidate : CANDIDATE_UNICODE_FONTS) {
            if (Files.isRegularFile(Path.of(candidate))) {
                try {
                    return BaseFont.createFont(candidate, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                } catch (Exception ignored) {
                    // Fall through to next available Unicode font
                }
            }
        }
        return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
    }
}