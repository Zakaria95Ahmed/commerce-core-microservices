package com.ecommerce.reporting.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class ReportingDtos {

    private ReportingDtos() {
    }

    public record TopProductRow(
            String sku,
            String name,
            long unitsSold,
            BigDecimal revenue
    ) {
    }

    public record DashboardSummaryResponse(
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
            List<TopProductRow> topProducts,
            Instant generatedAt
    ) {
    }
}