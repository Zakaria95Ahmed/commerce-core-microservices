package com.ecommerce.payment.infrastructure.provider;

import com.ecommerce.payment.domain.model.PaymentTransactionStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Component
public class SandboxCardPaymentProvider implements PaymentProvider {

    private final boolean enabled;

    public SandboxCardPaymentProvider(@Value("${app.payments.sandbox-card.enabled:true}") boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public String code() {
        return "CARD_SANDBOX";
    }

    @Override
    public ProviderStatusInfo statusInfo() {
        return new ProviderStatusInfo(
                "CARD_SANDBOX",
                "بطاقة تجريبية (Sandbox)",
                "Sandbox Test Card",
                "DEV",
                "SANDBOX",
                enabled,
                true,
                List.of("VISA_TEST", "MASTERCARD_TEST")
        );
    }

    @Override
    public CreatePaymentResult createPayment(CreatePaymentRequest request) {
        String ref = "SBX-" + request.currencyCode().toUpperCase(Locale.ROOT) + "-"
                + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT);
        return new CreatePaymentResult(PaymentTransactionStatus.PAID, ref, null, "SANDBOX");
    }

    @Override
    public boolean verifyWebhookSignature(String rawBody, Map<String, String> headers, Map<String, String> queryParams) {
        return false;
    }

    @Override
    public WebhookParseResult parseWebhook(String rawBody, Map<String, String> queryParams) {
        throw new UnsupportedOperationException("Sandbox card settles synchronously");
    }

    @Override
    public VerificationResult verify(String providerReference) {
        return new VerificationResult(true, PaymentTransactionStatus.PAID, "Sandbox transaction settled");
    }

    @Override
    public boolean refund(String providerReference, BigDecimal amount, String currencyCode, String reason) {
        return true;
    }
}