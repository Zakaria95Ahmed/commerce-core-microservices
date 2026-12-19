package com.ecommerce.reportingservice.adapter;

import com.ecommerce.reporting.api.ReportingExportDataPort;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Standalone Reporting Service adapter:
 * - Reads reporting datasets via read-only SQL projections.
 * - Publishes EXPORT_READY commands to Apache Kafka (consumed by notification-service:8082 -> Admin SSE).
 * - Publishes structured ExportAuditEvent messages to Apache Kafka (zero cross-schema writes).
 */
@Component
public class ReportingExportKafkaAdapter implements ReportingExportDataPort {

    private static final Logger log = LoggerFactory.getLogger(ReportingExportKafkaAdapter.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final JdbcTemplate jdbcTemplate;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String notificationCommandsTopic;
    private final String auditEventsTopic;

    public ReportingExportKafkaAdapter(
            JdbcTemplate jdbcTemplate,
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${app.kafka.topics.notification-commands:ecommerce.notification.commands}") String notificationCommandsTopic,
            @Value("${app.kafka.topics.audit-events:ecommerce.audit.events}") String auditEventsTopic
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.kafkaTemplate = kafkaTemplate;
        this.notificationCommandsTopic = notificationCommandsTopic;
        this.auditEventsTopic = auditEventsTopic;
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

    @Override
    public void notifyExportReady(UUID jobId, String reportType, String format, String fileName, String requestedBy) {
        try {
            NotificationCommandEnvelope command = new NotificationCommandEnvelope(
                    UUID.randomUUID().toString(),
                    "EXPORT_READY",
                    "IN_APP",
                    (requestedBy == null || requestedBy.isBlank()) ? "superadmin" : requestedBy,
                    "اكتمل تجهيز التصدير (" + reportType + " - " + format + ")",
                    "الملف " + fileName + " جاهز الآن للتنزيل من مركز التقارير (Job ID: " + jobId + ").",
                    "EXPORT_READY",
                    jobId.toString(),
                    Instant.now().toString()
            );
            String payload = JSON.writeValueAsString(command);
            kafkaTemplate.send(notificationCommandsTopic, jobId.toString(), payload).get(10, TimeUnit.SECONDS);
            log.info("[Reporting -> Kafka] Published EXPORT_READY for job {} -> {}", jobId, notificationCommandsTopic);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("[Reporting -> Kafka] Interrupted publishing EXPORT_READY for job {}", jobId);
        } catch (Exception ex) {
            log.warn("[Reporting -> Kafka] Failed publishing EXPORT_READY for job {}: {}", jobId, ex.getMessage());
        }
    }

    @Override
    public void recordExportAudit(UUID jobId, String reportType, String format, int rowCount, String requestedBy) {
        String actorId = AuthenticatedUser.current().map(u -> u.userId().toString()).orElse(null);
        ExportAuditEvent auditEvent = new ExportAuditEvent(
                UUID.randomUUID().toString(),
                actorId,
                requestedBy,
                "SERVER_EXPORT_" + reportType + "_" + format,
                "REPORT_EXPORT",
                jobId.toString(),
                "Generated server export " + reportType + " (" + format + ", " + rowCount + " rows)",
                Instant.now().toString()
        );
        try {
            String payload = JSON.writeValueAsString(auditEvent);
            kafkaTemplate.send(auditEventsTopic, jobId.toString(), payload).get(5, TimeUnit.SECONDS);
            log.info("[Reporting Audit] {} by {} ({} rows, job={})",
                    auditEvent.action(), requestedBy, rowCount, jobId);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("[Reporting Audit] Interrupted sending audit event for job {}", jobId);
        } catch (Exception ex) {
            log.warn("[Reporting Audit] Could not publish audit event for job {}: {}", jobId, ex.getMessage());
        }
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
                isAr ? "تقرير الطلبات (خدمة التقارير)" : "Orders Report (Reporting Microservice)",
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
                isAr ? "تقرير المنتجات (خدمة التقارير)" : "Products Report (Reporting Microservice)",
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
                isAr ? "تقرير العملاء CRM (خدمة التقارير)" : "CRM Customers Report (Reporting Microservice)",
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
                isAr ? "تقرير المدفوعات (خدمة التقارير)" : "Payments Report (Reporting Microservice)",
                (isAr ? "تاريخ التوليد: " : "Generated: ") + date + " — " + rows.size(),
                cols,
                rows
        );
    }

    private static String str(String v) {
        return v == null ? "" : v;
    }

    public record NotificationCommandEnvelope(
            String eventId,
            String eventType,
            String channel,
            String recipient,
            String subject,
            String body,
            String templateCode,
            String referenceId,
            String occurredAt
    ) {
    }

    public record ExportAuditEvent(
            String eventId,
            String actorId,
            String actorUsername,
            String action,
            String resourceType,
            String resourceId,
            String summary,
            String occurredAt
    ) {
    }
}