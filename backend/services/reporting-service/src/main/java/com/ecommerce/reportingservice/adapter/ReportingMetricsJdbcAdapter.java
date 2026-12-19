package com.ecommerce.reportingservice.adapter;

import com.ecommerce.reporting.api.ReportingMetricsPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Read-only CQRS projection adapter for Dashboard KPIs in the standalone Reporting Microservice.
 * Never writes to any foreign schema; strictly owns reporting.export_job for mutations.
 */
@Component
public class ReportingMetricsJdbcAdapter implements ReportingMetricsPort {

    private final JdbcTemplate jdbcTemplate;

    public ReportingMetricsJdbcAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public DashboardMetricsSnapshot fetchDashboardMetrics() {
        long totalOrders = queryLong("SELECT COUNT(*) FROM ordering.customer_order");
        long pendingOrders = queryLong("SELECT COUNT(*) FROM ordering.customer_order WHERE order_status IN ('PLACED', 'PROCESSING', 'QUALITY_CHECK')");
        BigDecimal grossRevenue = Objects.requireNonNullElse(
                jdbcTemplate.queryForObject(
                        "SELECT COALESCE(SUM(total_amount), 0) FROM ordering.customer_order WHERE order_status NOT IN ('CANCELLED', 'RETURNED')",
                        BigDecimal.class
                ),
                BigDecimal.ZERO
        );
        long activeProducts = queryLong("SELECT COUNT(*) FROM catalog.product WHERE deleted_at IS NULL AND active = true");
        long lowStockProducts = queryLong("SELECT COUNT(*) FROM catalog.product WHERE deleted_at IS NULL AND active = true AND stock_quantity <= 5");
        long totalUsers = queryLong("SELECT COUNT(*) FROM identity.app_user");
        long openTickets = queryLong("SELECT COUNT(*) FROM support.support_ticket WHERE status IN ('OPEN', 'IN_PROGRESS')");
        long activeCoupons = queryLong("SELECT COUNT(*) FROM promotion.coupon WHERE active = true");

        Map<String, Long> ordersByStatus = new LinkedHashMap<>();
        jdbcTemplate.query(
                "SELECT order_status, COUNT(*) AS cnt FROM ordering.customer_order GROUP BY order_status",
                rs -> {
                    ordersByStatus.put(rs.getString("order_status"), rs.getLong("cnt"));
                }
        );

        List<TopSellingProductMetric> topProducts = jdbcTemplate.query(
                """
                SELECT i.sku, i.product_name_ar, i.product_name_en,
                       SUM(i.quantity) AS units_sold,
                       SUM(i.line_total) AS revenue
                FROM ordering.order_item i
                JOIN ordering.customer_order o ON o.id = i.order_id
                WHERE o.order_status NOT IN ('CANCELLED', 'RETURNED')
                GROUP BY i.sku, i.product_name_ar, i.product_name_en
                ORDER BY units_sold DESC
                LIMIT 5
                """,
                (rs, rowNum) -> new TopSellingProductMetric(
                        rs.getString("sku"),
                        rs.getString("product_name_ar"),
                        rs.getString("product_name_en"),
                        rs.getLong("units_sold"),
                        rs.getBigDecimal("revenue")
                )
        );

        return new DashboardMetricsSnapshot(
                totalOrders,
                pendingOrders,
                grossRevenue,
                "EGP",
                activeProducts,
                lowStockProducts,
                totalUsers,
                openTickets,
                activeCoupons,
                ordersByStatus,
                topProducts
        );
    }

    private long queryLong(String sql) {
        return Objects.requireNonNullElse(jdbcTemplate.queryForObject(sql, Long.class), 0L);
    }
}