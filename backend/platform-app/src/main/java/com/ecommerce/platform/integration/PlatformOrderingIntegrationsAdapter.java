package com.ecommerce.platform.integration;

import com.ecommerce.notification.api.NotificationDispatcher;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderCouponPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderNotificationPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPaymentPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPricingConfigPort;
import com.ecommerce.payment.api.PaymentProcessingFacade;
import com.ecommerce.promotion.api.PromotionOrderFacade;
import com.ecommerce.settings.api.StoreSettingsQueryFacade;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class PlatformOrderingIntegrationsAdapter
        implements OrderPricingConfigPort, OrderCouponPort, OrderPaymentPort, OrderNotificationPort {

    private final StoreSettingsQueryFacade settingsQueryFacade;
    private final PromotionOrderFacade promotionOrderFacade;
    private final PaymentProcessingFacade paymentProcessingFacade;
    private final NotificationDispatcher notificationDispatcher;

    public PlatformOrderingIntegrationsAdapter(
            StoreSettingsQueryFacade settingsQueryFacade,
            PromotionOrderFacade promotionOrderFacade,
            PaymentProcessingFacade paymentProcessingFacade,
            NotificationDispatcher notificationDispatcher
    ) {
        this.settingsQueryFacade = settingsQueryFacade;
        this.promotionOrderFacade = promotionOrderFacade;
        this.paymentProcessingFacade = paymentProcessingFacade;
        this.notificationDispatcher = notificationDispatcher;
    }

    @Override
    public PricingRules getPricingRules() {
        var r = settingsQueryFacade.getPricingRules();
        return new PricingRules(r.freeShippingThreshold(), r.flatShippingFee(), r.vatRatePercent());
    }

    @Override
    public AppliedCoupon redeemCoupon(String code, BigDecimal subtotal, String currencyCode) {
        var redeemed = promotionOrderFacade.redeemCoupon(code, subtotal, currencyCode);
        return new AppliedCoupon(redeemed.code(), redeemed.discountAmount());
    }

    @Override
    public PaymentAuthResult authorize(UUID orderId, String orderNumber, String paymentMethod, BigDecimal amount, String currencyCode) {
        var auth = paymentProcessingFacade.authorize(orderId, orderNumber, paymentMethod, amount, currencyCode);
        return new PaymentAuthResult(auth.status(), auth.providerReference());
    }

    @Override
    public void markCodCollected(UUID orderId) {
        paymentProcessingFacade.markSettledForOrder(orderId);
    }

    @Override
    public void refundOrder(UUID orderId, String reason) {
        paymentProcessingFacade.refundForOrder(orderId, reason);
    }

    @Override
    public void notifyOrderPlaced(String customerEmail, String orderNumber, UUID trackingCode, BigDecimal totalAmount, String currencyCode) {
        notificationDispatcher.dispatch(
                "EMAIL",
                customerEmail,
                "تأكيد الطلب " + orderNumber,
                "تم استلام طلبك بنجاح بإجمالي " + totalAmount + " " + currencyCode + " — رمز التتبع: " + trackingCode,
                "ORDER_PLACED",
                orderNumber
        );
    }

    @Override
    public void notifyOrderStatusChanged(String customerEmail, String orderNumber, String newStatus) {
        notificationDispatcher.dispatch(
                "EMAIL",
                customerEmail,
                "تحديث حالة الطلب " + orderNumber,
                "تم تحديث حالة طلبك رقم " + orderNumber + " إلى: " + newStatus,
                "ORDER_STATUS_CHANGED",
                orderNumber
        );
    }
}