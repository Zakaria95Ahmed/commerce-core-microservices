package com.ecommerce.ordering.infrastructure.invoice;

import com.ecommerce.ordering.api.InvoiceStoreInfoPort.InvoiceStoreInfo;
import com.ecommerce.ordering.domain.entity.CustomerOrder;
import com.ecommerce.ordering.domain.model.PaymentMethod;
import com.ecommerce.ordering.domain.model.PaymentStatus;
import com.ecommerce.sharedkernel.money.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OrderInvoicePdfGeneratorTest {

    @Test
    void shouldGenerateValidArabicAndEnglishInvoicePdfsWithEmbeddedQr() throws Exception {
        CustomerOrder order = CustomerOrder.place(
                UUID.randomUUID(),
                "ORD-2026-8842",
                UUID.randomUUID(),
                "أحمد علي",
                "ahmed@example.com",
                "+201001234567",
                "القاهرة",
                "شارع التحرير - الدور 3",
                "الاتصال قبل التوصيل",
                PaymentMethod.CARD_SANDBOX,
                PaymentStatus.PAID,
                "PAY-REF-991",
                "WELCOME10",
                Money.of(new BigDecimal("150.00"), "EGP"),
                Money.of(new BigDecimal("1500.00"), "EGP"),
                Money.of(new BigDecimal("50.00"), "EGP"),
                Money.of(new BigDecimal("189.00"), "EGP"),
                Money.of(new BigDecimal("1589.00"), "EGP"),
                "idem-inv-1",
                "customer",
                Instant.parse("2026-12-17T12:00:00Z")
        );
        order.addItem(
                UUID.randomUUID(), "SW-PRO", "smart-watch-pro",
                "ساعة ذكية برو", "Smart Watch Pro", null,
                new BigDecimal("1500.00"), 1, new BigDecimal("1500.00")
        );

        OrderInvoicePdfGenerator generator = new OrderInvoicePdfGenerator();
        InvoiceStoreInfo storeInfo = InvoiceStoreInfo.defaults();

        byte[] arPdf = generator.generatePdf(order, storeInfo, "ar");
        byte[] enPdf = generator.generatePdf(order, storeInfo, "en");

        assertThat(arPdf.length).isGreaterThan(2500);
        assertThat(new String(arPdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        assertThat(enPdf.length).isGreaterThan(2500);
        assertThat(new String(enPdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        String qrPayload = generator.buildQrVerificationPayload(order, storeInfo);
        assertThat(qrPayload).contains("ORD-2026-8842").contains("1589.00 EGP").contains("189.00 EGP");

        String tlvBase64 = generator.encodeZatcaTlvBase64(order, storeInfo);
        assertThat(tlvBase64).isNotBlank();
    }
}