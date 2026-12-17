package com.ecommerce.reporting.domain.model;

public enum ExportReportType {
    ORDERS("order:export"),
    PRODUCTS("product:export"),
    CUSTOMERS("crm:read"),
    PAYMENTS("order:export");

    private final String requiredPermission;

    ExportReportType(String requiredPermission) {
        this.requiredPermission = requiredPermission;
    }

    public String requiredPermission() {
        return requiredPermission;
    }
}