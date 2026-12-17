package com.ecommerce.reporting.web;

import com.ecommerce.reporting.application.ReportingService;
import com.ecommerce.reporting.web.dto.ReportingDtos.DashboardSummaryResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/reports")
public class ReportingAdminController {

    private final ReportingService reportingService;

    public ReportingAdminController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyAuthority('order:read', 'audit:read')")
    public DashboardSummaryResponse getSummary(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        return reportingService.getDashboardSummary(acceptLanguage);
    }
}