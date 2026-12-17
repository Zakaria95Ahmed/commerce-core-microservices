package com.ecommerce.reporting.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface ReportingMetricsPort {

    record TopSellingProductMetric(
            String sku,
            String nameAr,
            String nameEn,
            long unitsSold,
            BigDecimal revenue
    ) {
    }

    record DashboardMetricsSnapshot(
            long totalOrders,
            long pendingOrders,
            BigDecimal grossRevenue,
            String baseCurrency,
            long activeProducts,
            long lowStockProducts,
            long totalUsers,
            long openTickets,
            long activeCoupons,
            Map<String, Long> ordersByStatus,
            List<TopSellingProductMetric> topProducts
    ) {
    }

    DashboardMetricsSnapshot fetchDashboardMetrics();
}