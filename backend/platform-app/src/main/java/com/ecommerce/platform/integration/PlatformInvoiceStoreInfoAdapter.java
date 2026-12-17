package com.ecommerce.platform.integration;

import com.ecommerce.ordering.api.InvoiceStoreInfoPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class PlatformInvoiceStoreInfoAdapter implements InvoiceStoreInfoPort {

    private final JdbcTemplate jdbcTemplate;

    public PlatformInvoiceStoreInfoAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public InvoiceStoreInfo loadStoreInfo() {
        try {
            List<InvoiceStoreInfo> rows = jdbcTemplate.query(
                    """
                    SELECT store_name_ar, store_name_en, support_email, support_phone, vat_rate_percent
                    FROM settings.store_settings
                    LIMIT 1
                    """,
                    (rs, rowNum) -> new InvoiceStoreInfo(
                            nonBlankOr(rs.getString("store_name_ar"), InvoiceStoreInfo.defaults().storeNameAr()),
                            nonBlankOr(rs.getString("store_name_en"), InvoiceStoreInfo.defaults().storeNameEn()),
                            nonBlankOr(rs.getString("support_email"), InvoiceStoreInfo.defaults().supportEmail()),
                            nonBlankOr(rs.getString("support_phone"), InvoiceStoreInfo.defaults().supportPhone()),
                            rs.getBigDecimal("vat_rate_percent") != null
                                    ? rs.getBigDecimal("vat_rate_percent")
                                    : BigDecimal.ZERO
                    )
            );
            return rows.isEmpty() ? InvoiceStoreInfo.defaults() : rows.get(0);
        } catch (Exception ignored) {
            return InvoiceStoreInfo.defaults();
        }
    }

    private static String nonBlankOr(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val.trim();
    }
}