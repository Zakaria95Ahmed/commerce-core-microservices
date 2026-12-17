package com.ecommerce.ordering.infrastructure.invoice;

import com.ecommerce.ordering.api.InvoiceStoreInfoPort.InvoiceStoreInfo;
import com.ecommerce.ordering.domain.entity.CustomerOrder;
import com.ecommerce.ordering.domain.entity.OrderItem;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class OrderInvoicePdfGenerator {

    private static final DateTimeFormatter ISO_DISPLAY_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private static final List<String> CANDIDATE_UNICODE_FONTS = List.of(
            "C:/Windows/Fonts/arial.ttf",
            "C:/Windows/Fonts/tahoma.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
            "/usr/share/fonts/truetype/noto/NotoSansArabic-Regular.ttf"
    );

    public byte[] generatePdf(CustomerOrder order, InvoiceStoreInfo storeInfo, String locale) throws IOException {
        boolean isAr = !"en".equalsIgnoreCase(locale);
        InvoiceStoreInfo info = storeInfo != null ? storeInfo : InvoiceStoreInfo.defaults();
        String storeName = isAr ? info.storeNameAr() : info.storeNameEn();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 30, 30, 30, 30);

        try {
            PdfWriter.getInstance(document, baos);
            document.open();

            BaseFont baseFont = resolveUnicodeBaseFont();
            Color navy = new Color(30, 41, 59);
            Color primary = new Color(82, 84, 232);
            Color muted = new Color(100, 116, 139);
            Color darkText = new Color(15, 23, 42);
            Color softBg = new Color(248, 250, 252);
            Color borderCol = new Color(203, 213, 225);

            Font headerTitleFont = new Font(baseFont, 16, Font.BOLD, Color.WHITE);
            Font headerSubFont = new Font(baseFont, 9.5f, Font.NORMAL, new Color(226, 232, 240));
            Font sectionTitleFont = new Font(baseFont, 10, Font.BOLD, navy);
            Font bodyFont = new Font(baseFont, 9, Font.NORMAL, darkText);
            Font bodyBoldFont = new Font(baseFont, 9, Font.BOLD, darkText);
            Font mutedFont = new Font(baseFont, 8.5f, Font.NORMAL, muted);
            Font tblHeaderFont = new Font(baseFont, 9, Font.BOLD, Color.WHITE);
            Font totalFont = new Font(baseFont, 11, Font.BOLD, primary);

            // 1. Header Banner (Title + Store + Embedded QR Code)
            PdfPTable banner = new PdfPTable(new float[]{3.6f, 1.4f});
            banner.setWidthPercentage(100);
            banner.setSpacingAfter(14);
            if (isAr) banner.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);

            PdfPCell titleCell = new PdfPCell();
            titleCell.setBackgroundColor(navy);
            titleCell.setBorder(Rectangle.NO_BORDER);
            titleCell.setPadding(16);
            if (isAr) titleCell.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);

            Paragraph pStore = new Paragraph(storeName, headerTitleFont);
            pStore.setAlignment(isAr ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            titleCell.addElement(pStore);

            Paragraph pDocType = new Paragraph(
                    isAr ? "فاتورة ضريبية مبسطة / Tax Invoice" : "Official Tax Invoice",
                    headerSubFont
            );
            pDocType.setSpacingBefore(3);
            pDocType.setAlignment(isAr ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            titleCell.addElement(pDocType);

            Paragraph pMeta = new Paragraph(
                    (isAr ? "رقم الفاتورة: " : "Invoice #: ") + order.getOrderNumber()
                            + "  |  "
                            + (isAr ? "تاريخ الإصدار: " : "Issued: ") + ISO_DISPLAY_FMT.format(order.getCreatedAt()),
                    headerSubFont
            );
            pMeta.setSpacingBefore(6);
            pMeta.setAlignment(isAr ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            titleCell.addElement(pMeta);
            banner.addCell(titleCell);

            // QR Code Cell
            PdfPCell qrCell = new PdfPCell();
            qrCell.setBackgroundColor(navy);
            qrCell.setBorder(Rectangle.NO_BORDER);
            qrCell.setPadding(10);
            qrCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            qrCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            byte[] qrPng = renderQrPng(buildQrVerificationPayload(order, info), 120);
            Image qrImage = Image.getInstance(qrPng);
            qrImage.scaleToFit(74, 74);
            qrImage.setAlignment(Element.ALIGN_CENTER);
            qrCell.addElement(qrImage);
            banner.addCell(qrCell);
            document.add(banner);

            // 2. Seller & Customer Info Grid
            PdfPTable infoGrid = new PdfPTable(2);
            infoGrid.setWidthPercentage(100);
            infoGrid.setSpacingAfter(14);
            if (isAr) infoGrid.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);

            PdfPCell customerBox = createBoxCell(softBg, borderCol, isAr);
            addLine(customerBox, isAr ? "بيانات العميل والشحن" : "Bill & Ship To", sectionTitleFont, isAr);
            addLine(customerBox, order.getCustomerName(), bodyBoldFont, isAr);
            addLine(customerBox, order.getCustomerEmail() + "  |  " + order.getCustomerPhone(), bodyFont, isAr);
            addLine(customerBox, order.getShippingCity() + " - " + order.getShippingAddress(), bodyFont, isAr);
            if (order.getShippingNotes() != null && !order.getShippingNotes().isBlank()) {
                addLine(customerBox, (isAr ? "ملاحظات: " : "Notes: ") + order.getShippingNotes(), mutedFont, isAr);
            }
            infoGrid.addCell(customerBox);

            PdfPCell paymentBox = createBoxCell(softBg, borderCol, isAr);
            addLine(paymentBox, isAr ? "تفاصيل المتجر والدفع" : "Seller & Payment Details", sectionTitleFont, isAr);
            addLine(paymentBox, info.supportEmail() + "  |  " + info.supportPhone(), bodyFont, isAr);
            addLine(paymentBox,
                    (isAr ? "حالة الطلب: " : "Order Status: ") + order.getOrderStatus().name(),
                    bodyFont, isAr);
            addLine(paymentBox,
                    (isAr ? "وسيلة الدفع: " : "Payment: ") + order.getPaymentMethod().name()
                            + " (" + order.getPaymentStatus().name() + ")",
                    bodyFont, isAr);
            if (order.getPaymentReference() != null && !order.getPaymentReference().isBlank()) {
                addLine(paymentBox,
                        (isAr ? "مرجع الدفع: " : "Payment Ref: ") + order.getPaymentReference(),
                        mutedFont, isAr);
            }
            infoGrid.addCell(paymentBox);
            document.add(infoGrid);

            // 3. Line Items Table
            PdfPTable itemsTable = new PdfPTable(new float[]{0.6f, 1.5f, 3.3f, 0.9f, 1.4f, 1.5f});
            itemsTable.setWidthPercentage(100);
            itemsTable.setHeaderRows(1);
            itemsTable.setSpacingAfter(14);
            if (isAr) itemsTable.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);

            List<String> headers = isAr
                    ? List.of("#", "رمز الصنف", "المنتج", "الكمية", "سعر الوحدة", "الإجمالي")
                    : List.of("#", "SKU", "Product", "Qty", "Unit Price", "Line Total");

            for (String h : headers) {
                PdfPCell hc = new PdfPCell(new Phrase(h, tblHeaderFont));
                hc.setBackgroundColor(navy);
                hc.setBorderColor(navy);
                hc.setPadding(7);
                if (isAr) hc.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);
                itemsTable.addCell(hc);
            }

            List<OrderItem> sortedItems = order.getItems().stream()
                    .sorted(Comparator.comparing(OrderItem::getSku))
                    .toList();

            int idx = 1;
            for (OrderItem item : sortedItems) {
                Color bg = (idx % 2 == 0) ? softBg : Color.WHITE;
                addDataCell(itemsTable, String.valueOf(idx), bodyFont, bg, borderCol, isAr);
                addDataCell(itemsTable, item.getSku(), mutedFont, bg, borderCol, isAr);
                addDataCell(itemsTable, item.resolveName(isAr ? "ar" : "en"), bodyBoldFont, bg, borderCol, isAr);
                addDataCell(itemsTable, String.valueOf(item.getQuantity()), bodyFont, bg, borderCol, isAr);
                addDataCell(itemsTable, formatMoney(item.getUnitPrice(), order.getCurrencyCode()), bodyFont, bg, borderCol, isAr);
                addDataCell(itemsTable, formatMoney(item.getLineTotal(), order.getCurrencyCode()), bodyBoldFont, bg, borderCol, isAr);
                idx++;
            }
            document.add(itemsTable);

            // 4. Financial Totals Breakdown
            PdfPTable totalsTable = new PdfPTable(new float[]{2.2f, 1.6f});
            totalsTable.setWidthPercentage(52);
            totalsTable.setHorizontalAlignment(isAr ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
            totalsTable.setSpacingAfter(16);
            if (isAr) totalsTable.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);

            addTotalRow(totalsTable, isAr ? "المجموع الفرعي" : "Subtotal",
                    formatMoney(order.getSubtotalAmount(), order.getCurrencyCode()), bodyFont, bodyBoldFont, Color.WHITE, borderCol, isAr);

            if (order.getDiscountAmount() != null && order.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
                String discountLabel = isAr ? "الخصم" : "Discount";
                if (order.getCouponCode() != null && !order.getCouponCode().isBlank()) {
                    discountLabel += " (" + order.getCouponCode() + ")";
                }
                addTotalRow(totalsTable, discountLabel,
                        "-" + formatMoney(order.getDiscountAmount(), order.getCurrencyCode()), bodyFont, bodyBoldFont, Color.WHITE, borderCol, isAr);
            }

            addTotalRow(totalsTable, isAr ? "الشحن" : "Shipping",
                    formatMoney(order.getShippingAmount(), order.getCurrencyCode()), bodyFont, bodyBoldFont, Color.WHITE, borderCol, isAr);

            addTotalRow(totalsTable, isAr ? "ضريبة القيمة المضافة (VAT)" : "VAT / Tax",
                    formatMoney(order.getTaxAmount(), order.getCurrencyCode()), bodyFont, bodyBoldFont, Color.WHITE, borderCol, isAr);

            addTotalRow(totalsTable, isAr ? "الإجمالي المستحق" : "Grand Total",
                    formatMoney(order.getTotalAmount(), order.getCurrencyCode()), totalFont, totalFont, softBg, borderCol, isAr);

            document.add(totalsTable);

            // 5. Footer Verification Line
            PdfPTable footer = new PdfPTable(1);
            footer.setWidthPercentage(100);
            if (isAr) footer.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);
            PdfPCell fc = new PdfPCell();
            fc.setBorder(Rectangle.TOP);
            fc.setBorderColor(borderCol);
            fc.setPaddingTop(8);
            if (isAr) fc.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);
            Paragraph pTrack = new Paragraph(
                    (isAr ? "رمز التتبع والتحقق (UUID): " : "Order Tracking & Verification UUID: ")
                            + order.getTrackingCode()
                            + "  |  ZATCA-TLV: " + encodeZatcaTlvBase64(order, info),
                    mutedFont
            );
            pTrack.setAlignment(isAr ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            fc.addElement(pTrack);
            footer.addCell(fc);
            document.add(footer);

        } catch (Exception e) {
            throw new IOException("Failed to render invoice PDF: " + e.getMessage(), e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
        return baos.toByteArray();
    }

    public String buildQrVerificationPayload(CustomerOrder order, InvoiceStoreInfo storeInfo) {
        InvoiceStoreInfo info = storeInfo != null ? storeInfo : InvoiceStoreInfo.defaults();
        return "INV:" + order.getOrderNumber()
                + "\nSELLER:" + info.storeNameEn()
                + "\nDATE:" + order.getCreatedAt()
                + "\nTOTAL:" + formatAmount(order.getTotalAmount()) + " " + order.getCurrencyCode()
                + "\nVAT:" + formatAmount(order.getTaxAmount()) + " " + order.getCurrencyCode()
                + "\nTRACK:" + order.getTrackingCode();
    }

    public String encodeZatcaTlvBase64(CustomerOrder order, InvoiceStoreInfo storeInfo) {
        InvoiceStoreInfo info = storeInfo != null ? storeInfo : InvoiceStoreInfo.defaults();
        ByteArrayOutputStream tlv = new ByteArrayOutputStream();
        writeTlv(tlv, 1, info.storeNameEn());
        writeTlv(tlv, 2, order.getOrderNumber());
        writeTlv(tlv, 3, order.getCreatedAt().toString());
        writeTlv(tlv, 4, formatAmount(order.getTotalAmount()));
        writeTlv(tlv, 5, formatAmount(order.getTaxAmount()));
        return Base64.getEncoder().encodeToString(tlv.toByteArray());
    }

    private static void writeTlv(ByteArrayOutputStream out, int tag, String value) {
        byte[] bytes = (value == null ? "" : value).getBytes(StandardCharsets.UTF_8);
        int len = Math.min(bytes.length, 255);
        out.write(tag & 0xFF);
        out.write(len & 0xFF);
        out.write(bytes, 0, len);
    }

    private static byte[] renderQrPng(String content, int size) throws Exception {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 1);

        BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints);
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                img.setRGB(x, y, matrix.get(x, y) ? 0x0F172A : 0xFFFFFF);
            }
        }
        ByteArrayOutputStream pngOut = new ByteArrayOutputStream();
        ImageIO.write(img, "PNG", pngOut);
        return pngOut.toByteArray();
    }

    private static PdfPCell createBoxCell(Color bg, Color border, boolean isAr) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(bg);
        cell.setBorderColor(border);
        cell.setPadding(10);
        if (isAr) cell.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);
        return cell;
    }

    private static void addLine(PdfPCell cell, String text, Font font, boolean isAr) {
        Paragraph p = new Paragraph(text == null ? "" : text, font);
        p.setSpacingAfter(2.5f);
        p.setAlignment(isAr ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        cell.addElement(p);
    }

    private static void addDataCell(PdfPTable table, String text, Font font, Color bg, Color border, boolean isAr) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(border);
        cell.setPadding(6);
        if (isAr) cell.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);
        table.addCell(cell);
    }

    private static void addTotalRow(
            PdfPTable table,
            String label,
            String value,
            Font labelFont,
            Font valueFont,
            Color bg,
            Color border,
            boolean isAr
    ) {
        PdfPCell lCell = new PdfPCell(new Phrase(label, labelFont));
        lCell.setBackgroundColor(bg);
        lCell.setBorderColor(border);
        lCell.setPadding(6);
        if (isAr) lCell.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);
        table.addCell(lCell);

        PdfPCell vCell = new PdfPCell(new Phrase(value, valueFont));
        vCell.setBackgroundColor(bg);
        vCell.setBorderColor(border);
        vCell.setPadding(6);
        vCell.setHorizontalAlignment(isAr ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
        if (isAr) vCell.setRunDirection(PdfWriter.RUN_DIRECTION_RTL);
        table.addCell(vCell);
    }

    private static String formatAmount(BigDecimal amount) {
        return (amount == null ? BigDecimal.ZERO : amount).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String formatMoney(BigDecimal amount, String currency) {
        return formatAmount(amount) + " " + (currency == null ? "EGP" : currency);
    }

    private static BaseFont resolveUnicodeBaseFont() throws IOException {
        for (String candidate : CANDIDATE_UNICODE_FONTS) {
            if (Files.isRegularFile(Path.of(candidate))) {
                try {
                    return BaseFont.createFont(candidate, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                } catch (Exception ignored) {
                    // Fall through to next Unicode font
                }
            }
        }
        return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
    }
}