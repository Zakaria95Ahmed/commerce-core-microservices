package com.ecommerce.payment.web.dto;

import com.ecommerce.payment.domain.model.PaymentTransactionStatus;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record RefundPaymentRequest(
            @Size(max = 500) String reason
    ) {
    }

    public record PaymentProviderStatusResponse(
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

    public record WebhookAckResponse(
            String provider,
            String externalEventId,
            boolean duplicate,
            String status
    ) {
    }

    public record ReconciliationSummaryResponse(
            int checkedCount,
            int updatedCount,
            Instant executedAt
    ) {
    }

    public record PaymentTransactionResponse(
            UUID id,
            UUID orderId,
            String orderNumber,
            String paymentMethod,
            PaymentTransactionStatus status,
            BigDecimal amount,
            String currencyCode,
            String providerReference,
            String refundReason,
            Instant refundedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record PaymentTransactionPageResponse(
            List<PaymentTransactionResponse> items,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }
}