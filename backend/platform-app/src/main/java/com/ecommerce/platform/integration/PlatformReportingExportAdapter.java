package com.ecommerce.platform.integration;

import com.ecommerce.audit.api.AuditRecorder;
import com.ecommerce.notification.api.NotificationDispatcher;
import com.ecommerce.reporting.api.ReportingExportDataPort;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Component
public class PlatformReportingExportAdapter implements ReportingExportDataPort {

    private final JdbcTemplate jdbcTemplate;
    private final AuditRecorder auditRecorder;
    private final NotificationDispatcher notificationDispatcher;

    public PlatformReportingExportAdapter(
            JdbcTemplate jdbcTemplate,
            AuditRecorder auditRecorder,
            NotificationDispatcher notificationDispatcher
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.auditRecorder = auditRecorder;
        this.notificationDispatcher = notificationDispatcher;
    }

    @Override
    public ExportDataset loadDataset(String reportType, String locale, String searchQuery) {
        boolean isAr = !"en".equalsIgnoreCase(locale);
        String q = (searchQuery == null || searchQuery.isBlank()) ? "" : searchQuery.trim().toLowerCase(Locale.ROOT);
        String date = LocalDate.now(ZoneOffset.UTC).toString();

        return switch (reportType.toUpperCase(Locale.ROOT)) {
            case "PRODUCTS" -> loadProducts(isAr, q, date);
            case "CUSTOMERS" -> loadCustomers(isAr, q, date);
            case "PAYMENTS" -> loadPayments(isAr, q, date);
            default -> loadOrders(isAr, q, date);
        };
    }

    private ExportDataset loadOrders(boolean isAr, String q, String date) {
        List<String> cols = isAr
                ? List.of("رقم الطلب", "العميل", "البريد الإلكتروني", "الحالة", "حالة الدفع", "الإجمالي", "العملة", "التاريخ")
                : List.of("Order #", "Customer", "Email", "Order Status", "Payment Status", "Total", "Currency", "Created At");
        List<List<String>> rows = jdbcTemplate.query(
                """
                SELECT order_number, customer_name, customer_email, order_status, payment_status,
                       total_amount, currency_code, created_at
                FROM ordering.customer_order
                WHERE deleted_at IS NULL
                  AND (? = '' OR LOWER(order_number) LIKE CONCAT('%', ?, '%') OR LOWER(customer_name) LIKE CONCAT('%', ?, '%'))
                ORDER BY created_at DESC
                LIMIT 50000
                """,
                (rs, n) -> List.of(
                        str(rs.getString("order_number")),
                        str(rs.getString("customer_name")),
                        str(rs.getString("customer_email")),
                        str(rs.getString("order_status")),
                        str(rs.getString("payment_status")),
                        rs.getBigDecimal("total_amount") == null ? "0" : rs.getBigDecimal("total_amount").toPlainString(),
                        str(rs.getString("currency_code")),
                        String.valueOf(rs.getTimestamp("created_at"))
                ),
                q, q, q
        );
        return new ExportDataset(
                isAr ? "تقرير الطلبات (خادم المنصة)" : "Orders Report (Server Export)",
                (isAr ? "تاريخ التوليد: " : "Generated: ") + date + " — " + rows.size(),
                cols,
                rows
        );
    }

    private ExportDataset loadProducts(boolean isAr, String q, String date) {
        List<String> cols = isAr
                ? List.of("رمز المنتج SKU", "اسم المنتج", "السعر الأصلي", "سعر العرض", "العملة", "المخزون", "الحالة")
                : List.of("SKU", "Product Name", "Original Price", "Promo Price", "Currency", "Stock", "Active");
        List<List<String>> rows = jdbcTemplate.query(
                """
                SELECT p.sku,
                       COALESCE(t_req.name, t_ar.name, p.sku) AS product_name,
                       p.original_price, p.promo_price, p.currency_code, p.stock_quantity, p.active
                FROM catalog.product p
                LEFT JOIN catalog.product_translation t_ar ON t_ar.product_id = p.id AND t_ar.locale = 'ar'
                LEFT JOIN catalog.product_translation t_req ON t_req.product_id = p.id AND t_req.locale = ?
                WHERE p.deleted_at IS NULL
                  AND (? = '' OR LOWER(p.sku) LIKE CONCAT('%', ?, '%') OR LOWER(COALESCE(t_ar.name, '')) LIKE CONCAT('%', ?, '%'))
                ORDER BY p.created_at DESC
                LIMIT 50000
                """,
                (rs, n) -> List.of(
                        str(rs.getString("sku")),
                        str(rs.getString("product_name")),
                        rs.getBigDecimal("original_price") == null ? "0" : rs.getBigDecimal("original_price").toPlainString(),
                        rs.getBigDecimal("promo_price") == null ? "-" : rs.getBigDecimal("promo_price").toPlainString(),
                        str(rs.getString("currency_code")),
                        String.valueOf(rs.getInt("stock_quantity")),
                        rs.getBoolean("active") ? (isAr ? "نشط" : "Active") : (isAr ? "متوقف" : "Inactive")
                ),
                isAr ? "ar" : "en", q, q, q
        );
        return new ExportDataset(
                isAr ? "تقرير المنتجات (خادم المنصة)" : "Products Report (Server Export)",
                (isAr ? "تاريخ التوليد: " : "Generated: ") + date + " — " + rows.size(),
                cols,
                rows
        );
    }

    private ExportDataset loadCustomers(boolean isAr, String q, String date) {
        List<String> cols = isAr
                ? List.of("الاسم", "البريد الإلكتروني", "الهاتف", "اللغة المفضلة", "تاريخ التسجيل")
                : List.of("Full Name", "Email", "Phone", "Locale", "Created At");
        List<List<String>> rows = jdbcTemplate.query(
                """
                SELECT full_name, email, COALESCE(phone, '-') AS phone, preferred_locale, created_at
                FROM customer.customer_profile
                WHERE (? = '' OR LOWER(full_name) LIKE CONCAT('%', ?, '%') OR LOWER(email) LIKE CONCAT('%', ?, '%'))
                ORDER BY created_at DESC
                LIMIT 50000
                """,
                (rs, n) -> List.of(
                        str(rs.getString("full_name")),
                        str(rs.getString("email")),
                        str(rs.getString("phone")),
                        str(rs.getString("preferred_locale")),
                        String.valueOf(rs.getTimestamp("created_at"))
                ),
                q, q, q
        );
        return new ExportDataset(
                isAr ? "تقرير العملاء CRM (خادم المنصة)" : "CRM Customers Report (Server Export)",
                (isAr ? "تاريخ التوليد: " : "Generated: ") + date + " — " + rows.size(),
                cols,
                rows
        );
    }

    private ExportDataset loadPayments(boolean isAr, String q, String date) {
        List<String> cols = isAr
                ? List.of("رقم الطلب", "الوسيلة", "البوابة", "المرجع", "الحالة", "المبلغ", "العملة", "التاريخ")
                : List.of("Order #", "Method", "Provider", "Reference", "Status", "Amount", "Currency", "Created At");
        List<List<String>> rows = jdbcTemplate.query(
                """
                SELECT order_number, payment_method, provider_code, provider_reference, status, amount, currency_code, created_at
                FROM payment.payment_transaction
                WHERE (? = '' OR LOWER(order_number) LIKE CONCAT('%', ?, '%') OR LOWER(provider_reference) LIKE CONCAT('%', ?, '%'))
                ORDER BY created_at DESC
                LIMIT 50000
                """,
                (rs, n) -> List.of(
                        str(rs.getString("order_number")),
                        str(rs.getString("payment_method")),
                        str(rs.getString("provider_code")),
                        str(rs.getString("provider_reference")),
                        str(rs.getString("status")),
                        rs.getBigDecimal("amount") == null ? "0" : rs.getBigDecimal("amount").toPlainString(),
                        str(rs.getString("currency_code")),
                        String.valueOf(rs.getTimestamp("created_at"))
                ),
                q, q, q
        );
        return new ExportDataset(
                isAr ? "تقرير المدفوعات (خادم المنصة)" : "Payments Report (Server Export)",
                (isAr ? "تاريخ التوليد: " : "Generated: ") + date + " — " + rows.size(),
                cols,
                rows
        );
    }

    @Override
    public void notifyExportReady(UUID jobId, String reportType, String format, String fileName, String requestedBy) {
        notificationDispatcher.dispatch(
                "IN_APP",
                requestedBy,
                "اكتمل تجهيز التصدير (" + reportType + " - " + format + ")",
                "الملف " + fileName + " جاهز الآن للتنزيل من مركز التقارير (Job ID: " + jobId + ").",
                "EXPORT_READY",
                jobId.toString()
        );
    }

    @Override
    public void recordExportAudit(UUID jobId, String reportType, String format, int rowCount, String requestedBy) {
        UUID actorId = AuthenticatedUser.current().map(AuthenticatedUser::userId).orElse(null);
        auditRecorder.record(
                actorId,
                requestedBy,
                "SERVER_EXPORT_" + reportType + "_" + format,
                "REPORT_EXPORT",
                jobId.toString(),
                "Generated server export " + reportType + " (" + format + ", " + rowCount + " rows)",
                null
        );
    }

    private static String str(String v) {
        return v == null ? "" : v;
    }
}