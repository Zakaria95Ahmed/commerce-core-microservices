package com.ecommerce.ordering;

import com.ecommerce.ordering.api.OrderCatalogPort;
import com.ecommerce.ordering.api.OrderCatalogPort.OrderableProductSnapshot;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderCouponPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderCouponPort.AppliedCoupon;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderNotificationPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPaymentPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPaymentPort.PaymentAuthResult;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPricingConfigPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPricingConfigPort.PricingRules;
import com.ecommerce.ordering.application.OrderService;
import com.ecommerce.ordering.domain.entity.CustomerOrder;
import com.ecommerce.ordering.domain.model.OrderStatus;
import com.ecommerce.ordering.domain.model.PaymentMethod;
import com.ecommerce.ordering.domain.model.PaymentStatus;
import com.ecommerce.ordering.infrastructure.persistence.CustomerOrderRepository;
import com.ecommerce.ordering.web.dto.OrderDtos.PlaceOrderItemRequest;
import com.ecommerce.ordering.web.dto.OrderDtos.PlaceOrderRequest;
import com.ecommerce.ordering.web.dto.OrderDtos.UpdateOrderStatusRequest;
import com.ecommerce.sharedweb.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private CustomerOrderRepository orderRepository;
    @Mock private OrderCatalogPort catalogPort;
    @Mock private OrderPricingConfigPort pricingConfigPort;
    @Mock private OrderCouponPort couponPort;
    @Mock private OrderPaymentPort paymentPort;
    @Mock private OrderNotificationPort notificationPort;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderRepository, catalogPort, pricingConfigPort, couponPort, paymentPort, notificationPort
        );
    }

    @Test
    void shouldApplyCouponDynamicPricingAuthorizePaymentAndNotify() {
        UUID prodId = UUID.randomUUID();
        when(orderRepository.findWithDetailsByIdempotencyKey("idem-123")).thenReturn(Optional.empty());
        when(catalogPort.reserveStock(Map.of(prodId, 2))).thenReturn(Map.of(
                prodId,
                new OrderableProductSnapshot(
                        prodId, "SW-001", "smart-watch", "ساعة ذكية", "Smart Watch",
                        null, new BigDecimal("500.0000"), "EGP"
                )
        ));
        when(couponPort.redeemCoupon("WELCOME10", new BigDecimal("1000.0000"), "EGP"))
                .thenReturn(new AppliedCoupon("WELCOME10", new BigDecimal("100.0000")));
        when(pricingConfigPort.getPricingRules())
                .thenReturn(new PricingRules(new BigDecimal("2000.00"), new BigDecimal("75.00"), new BigDecimal("14.00")));
        when(paymentPort.authorize(any(), any(), eq("COD"), any(), eq("EGP")))
                .thenReturn(new PaymentAuthResult("COD_PENDING", "COD-ABC123"));
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        PlaceOrderRequest req = new PlaceOrderRequest(
                "أحمد علي", "ahmed@example.com", "01001234567",
                "الشرقية", "أبو كبير - الشارع الرئيسي", "التوصيل مساءً",
                "WELCOME10",
                PaymentMethod.COD,
                List.of(new PlaceOrderItemRequest(prodId, 2))
        );

        var created = orderService.placeOrder(req, "idem-123", "ar");

        assertThat(created.couponCode()).isEqualTo("WELCOME10");
        assertThat(created.discountAmount()).isEqualByComparingTo("100.0000");
        assertThat(created.shippingAmount()).isEqualByComparingTo("75.0000");
        assertThat(created.taxAmount()).isEqualByComparingTo("126.0000");
        assertThat(created.totalAmount()).isEqualByComparingTo("1101.0000");
        assertThat(created.paymentStatus()).isEqualTo(PaymentStatus.COD_PENDING);
        verify(notificationPort).notifyOrderPlaced(eq("ahmed@example.com"), any(), any(), any(), eq("EGP"));
    }

    @Test
    void shouldEnforceOrderStateMachineAndRestoreStockOnCancel() {
        UUID prodId = UUID.randomUUID();
        when(orderRepository.findWithDetailsByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(catalogPort.reserveStock(Map.of(prodId, 1))).thenReturn(Map.of(
                prodId,
                new OrderableProductSnapshot(
                        prodId, "MS-001", "mouse", "ماوس ألعاب", "Gaming Mouse",
                        null, new BigDecimal("700.0000"), "EGP"
                )
        ));
        when(pricingConfigPort.getPricingRules())
                .thenReturn(new PricingRules(new BigDecimal("2000.00"), new BigDecimal("75.00"), new BigDecimal("14.00")));
        when(paymentPort.authorize(any(), any(), eq("COD"), any(), eq("EGP")))
                .thenReturn(new PaymentAuthResult("COD_PENDING", "COD-XYZ"));

        final CustomerOrder[] savedHolder = new CustomerOrder[1];
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(inv -> {
            savedHolder[0] = inv.getArgument(0);
            return savedHolder[0];
        });

        PlaceOrderRequest req = new PlaceOrderRequest(
                "محمد", "m@example.com", "01009998877",
                "القاهرة", "مدينة نصر", null, null,
                PaymentMethod.COD,
                List.of(new PlaceOrderItemRequest(prodId, 1))
        );
        orderService.placeOrder(req, "idem-456", "ar");

        CustomerOrder persisted = savedHolder[0];
        when(orderRepository.findWithDetailsById(persisted.getId())).thenReturn(Optional.of(persisted));

        assertThatThrownBy(() -> orderService.updateOrderStatus(
                persisted.getId(), new UpdateOrderStatusRequest(OrderStatus.DELIVERED, "Skip"), "ar"
        )).isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(catalogPort, never()).releaseStock(any());

        var cancelled = orderService.updateOrderStatus(
                persisted.getId(), new UpdateOrderStatusRequest(OrderStatus.CANCELLED, "Customer requested"), "ar"
        );
        assertThat(cancelled.orderStatus()).isEqualTo(OrderStatus.CANCELLED);
        verify(catalogPort).releaseStock(Map.of(prodId, 1));
        verify(notificationPort).notifyOrderStatusChanged("m@example.com", persisted.getOrderNumber(), "CANCELLED");
    }
}