package com.ecommerce.reporting.application;

import com.ecommerce.reporting.api.ReportingMetricsPort;
import com.ecommerce.reporting.web.dto.ReportingDtos.DashboardSummaryResponse;
import com.ecommerce.reporting.web.dto.ReportingDtos.TopProductRow;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Locale;

@Service
public class ReportingService {

    private final ReportingMetricsPort metricsPort;

    public ReportingService(ReportingMetricsPort metricsPort) {
        this.metricsPort = metricsPort;
    }

    public DashboardSummaryResponse getDashboardSummary(String acceptLanguage) {
        boolean isEn = acceptLanguage != null && acceptLanguage.trim().toLowerCase(Locale.ROOT).startsWith("en");
        var snap = metricsPort.fetchDashboardMetrics();

        var topRows = snap.topProducts().stream()
                .map(p -> new TopProductRow(
                        p.sku(),
                        (isEn && p.nameEn() != null && !p.nameEn().isBlank()) ? p.nameEn() : p.nameAr(),
                        p.unitsSold(),
                        p.revenue()
                ))
                .toList();

        return new DashboardSummaryResponse(
                snap.totalOrders(),
                snap.pendingOrders(),
                snap.grossRevenue(),
                snap.baseCurrency(),
                snap.activeProducts(),
                snap.lowStockProducts(),
                snap.totalUsers(),
                snap.openTickets(),
                snap.activeCoupons(),
                snap.ordersByStatus(),
                topRows,
                Instant.now()
        );
    }
}