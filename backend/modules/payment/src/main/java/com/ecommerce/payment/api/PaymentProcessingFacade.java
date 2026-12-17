package com.ecommerce.payment.api;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentProcessingFacade {

    record AuthorizedPayment(
            UUID transactionId,
            String status,
            String providerReference
    ) {
    }

    AuthorizedPayment authorize(
            UUID orderId,
            String orderNumber,
            String paymentMethod,
            BigDecimal amount,
            String currencyCode
    );

    void markSettledForOrder(UUID orderId);

    void refundForOrder(UUID orderId, String reason);
}