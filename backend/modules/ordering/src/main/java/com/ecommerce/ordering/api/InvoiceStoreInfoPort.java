package com.ecommerce.ordering.api;

import java.math.BigDecimal;

public interface InvoiceStoreInfoPort {

    record InvoiceStoreInfo(
            String storeNameAr,
            String storeNameEn,
            String supportEmail,
            String supportPhone,
            BigDecimal vatRatePercent
    ) {
        public static InvoiceStoreInfo defaults() {
            return new InvoiceStoreInfo(
                    "المتجر الإلكتروني الذكي",
                    "SmartTech Store",
                    "support@store.eg",
                    "+20 100 481 0818",
                    new BigDecimal("14.00")
            );
        }
    }

    InvoiceStoreInfo loadStoreInfo();
}