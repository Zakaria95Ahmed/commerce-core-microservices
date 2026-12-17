package com.ecommerce.payment.infrastructure.provider;

import com.ecommerce.payment.domain.model.PaymentTransactionStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class CodPaymentProvider implements PaymentProvider {

    private final boolean enabled;

    public CodPaymentProvider(@Value("${app.payments.cod.enabled:true}") boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public String code() {
        return "COD";
    }

    @Override
    public ProviderStatusInfo statusInfo() {
        return new ProviderStatusInfo(
                "COD",
                "الدفع عند الاستلام",
                "Cash on Delivery (COD)",
                "ALL",
                "LIVE",
                enabled,
                true,
                List.of("CASH")
        );
    }

    @Override
    public CreatePaymentResult createPayment(CreatePaymentRequest request) {
        String ref = "COD-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
        return new CreatePaymentResult(PaymentTransactionStatus.COD_PENDING, ref, null, "LIVE");
    }

    @Override
    public boolean verifyWebhookSignature(String rawBody, Map<String, String> headers, Map<String, String> queryParams) {
        return false;
    }

    @Override
    public WebhookParseResult parseWebhook(String rawBody, Map<String, String> queryParams) {
        throw new UnsupportedOperationException("COD does not accept external webhooks");
    }

    @Override
    public VerificationResult verify(String providerReference) {
        return new VerificationResult(true, PaymentTransactionStatus.COD_PENDING, "Settled upon courier delivery");
    }

    @Override
    public boolean refund(String providerReference, BigDecimal amount, String currencyCode, String reason) {
        return true;
    }
}