package com.ecommerce.ordering.application.payment;

import com.ecommerce.ordering.domain.model.PaymentMethod;
import com.ecommerce.ordering.domain.model.PaymentStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class OrderPaymentProcessor {

    public record PaymentInitResult(PaymentStatus status, String reference) {
    }

    public PaymentInitResult initializePayment(PaymentMethod method, BigDecimal totalAmount, String currencyCode) {
        return switch (method) {
            case COD -> new PaymentInitResult(
                    PaymentStatus.COD_PENDING,
                    "COD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
            );
            case CARD_SANDBOX -> new PaymentInitResult(
                    PaymentStatus.PAID,
                    "SBX-" + currencyCode + "-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase()
            );
        };
    }
}