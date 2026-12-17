package com.ecommerce.payment.infrastructure.provider;

import com.ecommerce.payment.domain.model.PaymentTransactionStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Payment gateway abstraction per Spec v2.1 Section 13.
 * Never handles raw card PAN, CVV, or expiry; uses Hosted Payment Page / Redirect / Tokenization.
 */
public interface PaymentProvider {

    record ProviderStatusInfo(
            String code,
            String displayNameAr,
            String displayNameEn,
            String market,
            String mode,
            boolean enabled,
            boolean configured,
            List<String> supportedMethods
    ) {
    }

    record CreatePaymentRequest(
            UUID orderId,
            String orderNumber,
            BigDecimal amount,
            String currencyCode
    ) {
    }

    record CreatePaymentResult(
            PaymentTransactionStatus initialStatus,
            String providerReference,
            String checkoutUrl,
            String gatewayMode
    ) {
    }

    record WebhookParseResult(
            String externalEventId,
            String providerReference,
            String eventType,
            PaymentTransactionStatus resolvedStatus
    ) {
    }

    record VerificationResult(
            boolean reachable,
            PaymentTransactionStatus resolvedStatus,
            String note
    ) {
    }

    String code();

    ProviderStatusInfo statusInfo();

    CreatePaymentResult createPayment(CreatePaymentRequest request);

    boolean verifyWebhookSignature(String rawBody, Map<String, String> headers, Map<String, String> queryParams);

    WebhookParseResult parseWebhook(String rawBody, Map<String, String> queryParams);

    VerificationResult verify(String providerReference);

    boolean refund(String providerReference, BigDecimal amount, String currencyCode, String reason);
}