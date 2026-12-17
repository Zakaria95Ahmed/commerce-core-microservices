package com.ecommerce.ordering.api;

import java.math.BigDecimal;
import java.util.UUID;

public final class OrderIntegrationPorts {

    private OrderIntegrationPorts() {
    }

    public interface OrderPricingConfigPort {
        record PricingRules(BigDecimal freeShippingThreshold, BigDecimal flatShippingFee, BigDecimal vatRatePercent) {
        }

        PricingRules getPricingRules();
    }

    public interface OrderCouponPort {
        record AppliedCoupon(String code, BigDecimal discountAmount) {
        }

        AppliedCoupon redeemCoupon(String code, BigDecimal subtotal, String currencyCode);
    }

    public interface OrderPaymentPort {
        record PaymentAuthResult(String status, String reference) {
        }

        PaymentAuthResult authorize(UUID orderId, String orderNumber, String paymentMethod, BigDecimal amount, String currencyCode);

        void markCodCollected(UUID orderId);

        void refundOrder(UUID orderId, String reason);
    }

    public interface OrderNotificationPort {
        void notifyOrderPlaced(String customerEmail, String orderNumber, UUID trackingCode, BigDecimal totalAmount, String currencyCode);

        void notifyOrderStatusChanged(String customerEmail, String orderNumber, String newStatus);
    }
}