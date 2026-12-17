package com.ecommerce.ordering.application;

import com.ecommerce.ordering.api.OrderCatalogPort;
import com.ecommerce.ordering.api.OrderCatalogPort.OrderableProductSnapshot;
import com.ecommerce.ordering.api.OrderHardDeleteHook;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderCouponPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderNotificationPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPaymentPort;
import com.ecommerce.ordering.api.OrderIntegrationPorts.OrderPricingConfigPort;
import com.ecommerce.ordering.api.event.OrderPlacedEvent;
import com.ecommerce.ordering.api.event.OrderStatusChangedEvent;
import com.ecommerce.ordering.domain.entity.CustomerOrder;
import com.ecommerce.ordering.domain.entity.OrderItem;
import com.ecommerce.ordering.domain.entity.OrderStatusHistory;
import com.ecommerce.ordering.domain.entity.OrderingOutboxEvent;
import com.ecommerce.ordering.domain.model.OrderStatus;
import com.ecommerce.ordering.domain.model.PaymentMethod;
import com.ecommerce.ordering.domain.model.PaymentStatus;
import com.ecommerce.ordering.infrastructure.persistence.CustomerOrderRepository;
import com.ecommerce.ordering.infrastructure.persistence.OrderingOutboxRepository;
import com.ecommerce.ordering.web.dto.OrderDtos.HardDeleteOrderRequest;
import com.ecommerce.ordering.web.dto.OrderDtos.OrderItemResponse;
import com.ecommerce.ordering.web.dto.OrderDtos.OrderPageResponse;
import com.ecommerce.ordering.web.dto.OrderDtos.OrderResponse;
import com.ecommerce.ordering.web.dto.OrderDtos.OrderStatusHistoryResponse;
import com.ecommerce.ordering.web.dto.OrderDtos.PlaceOrderItemRequest;
import com.ecommerce.ordering.web.dto.OrderDtos.PlaceOrderRequest;
import com.ecommerce.ordering.web.dto.OrderDtos.UpdateOrderStatusRequest;
import com.ecommerce.ordering.web.dto.ShippingDtos.AssignOrderShipmentRequest;
import com.ecommerce.ordering.web.dto.ShippingDtos.ShippingQuoteResponse;
import com.ecommerce.sharedkernel.money.Money;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedsecurity.CurrentUserPasswordVerifier;
import com.ecommerce.sharedweb.error.DomainException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final DateTimeFormatter ORDER_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final CustomerOrderRepository orderRepository;
    private final OrderCatalogPort catalogPort;
    private final OrderPricingConfigPort pricingConfigPort;
    private final OrderCouponPort couponPort;
    private final OrderPaymentPort paymentPort;
    private final OrderNotificationPort notificationPort;
    private final OrderingOutboxRepository outboxRepository;
    private final ObjectProvider<CurrentUserPasswordVerifier> passwordVerifierProvider;
    private final ObjectProvider<OrderHardDeleteHook> hardDeleteHookProvider;
    private final ObjectProvider<ShippingService> shippingServiceProvider;

    @Autowired
    public OrderService(
            CustomerOrderRepository orderRepository,
            OrderCatalogPort catalogPort,
            OrderPricingConfigPort pricingConfigPort,
            OrderCouponPort couponPort,
            OrderPaymentPort paymentPort,
            OrderNotificationPort notificationPort,
            OrderingOutboxRepository outboxRepository,
            ObjectProvider<CurrentUserPasswordVerifier> passwordVerifierProvider,
            ObjectProvider<OrderHardDeleteHook> hardDeleteHookProvider,
            ObjectProvider<ShippingService> shippingServiceProvider
    ) {
        this.orderRepository = orderRepository;
        this.catalogPort = catalogPort;
        this.pricingConfigPort = pricingConfigPort;
        this.couponPort = couponPort;
        this.paymentPort = paymentPort;
        this.notificationPort = notificationPort;
        this.outboxRepository = outboxRepository;
        this.passwordVerifierProvider = passwordVerifierProvider;
        this.hardDeleteHookProvider = hardDeleteHookProvider;
        this.shippingServiceProvider = shippingServiceProvider;
    }

    public OrderService(
            CustomerOrderRepository orderRepository,
            OrderCatalogPort catalogPort,
            OrderPricingConfigPort pricingConfigPort,
            OrderCouponPort couponPort,
            OrderPaymentPort paymentPort,
            OrderNotificationPort notificationPort,
            OrderingOutboxRepository outboxRepository,
            ObjectProvider<CurrentUserPasswordVerifier> passwordVerifierProvider,
            ObjectProvider<OrderHardDeleteHook> hardDeleteHookProvider
    ) {
        this(orderRepository, catalogPort, pricingConfigPort, couponPort, paymentPort, notificationPort, outboxRepository, passwordVerifierProvider, hardDeleteHookProvider, null);
    }

    public OrderService(
            CustomerOrderRepository orderRepository,
            OrderCatalogPort catalogPort,
            OrderPricingConfigPort pricingConfigPort,
            OrderCouponPort couponPort,
            OrderPaymentPort paymentPort,
            OrderNotificationPort notificationPort
    ) {
        this(orderRepository, catalogPort, pricingConfigPort, couponPort, paymentPort, notificationPort, null, null, null);
    }

    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request, String idempotencyKey, String acceptLanguage) {
        return placeOrderInternal(request, idempotencyKey, acceptLanguage, true);
    }

    @Transactional
    public OrderResponse createAdminOrder(PlaceOrderRequest request, String idempotencyKey, String acceptLanguage) {
        return placeOrderInternal(request, idempotencyKey, acceptLanguage, false);
    }

    private OrderResponse placeOrderInternal(
            PlaceOrderRequest request,
            String idempotencyKey,
            String acceptLanguage,
            boolean bindCustomerUser
    ) {
        String resolvedLocale = normalizeLocale(acceptLanguage);
        String cleanKey = (idempotencyKey == null || idempotencyKey.isBlank()) ? null : idempotencyKey.trim();

        if (cleanKey != null) {
            Optional<CustomerOrder> existing = orderRepository.findWithDetailsByIdempotencyKey(cleanKey);
            if (existing.isPresent()) {
                return toResponse(existing.get(), resolvedLocale, false);
            }
        }

        Map<UUID, Integer> requestedQtyByProduct = new LinkedHashMap<>();
        for (PlaceOrderItemRequest item : request.items()) {
            requestedQtyByProduct.merge(item.productId(), item.quantity(), Integer::sum);
        }

        Map<UUID, OrderableProductSnapshot> snapshots = catalogPort.reserveStock(requestedQtyByProduct);

        String currencyCode = null;
        BigDecimal subtotal = BigDecimal.ZERO;
        if (shippingQuote != null) {
            order.applyShippingMetadata(
                    shippingQuote.zoneCode(),
                    shippingQuote.zoneName(),
                    shippingQuote.estimatedDeliveryDays()
            );
        }

        for (Map.Entry<UUID, Integer> entry : requestedQtyByProduct.entrySet()) {
            OrderableProductSnapshot snap = snapshots.get(entry.getKey());
            if (currencyCode == null) {
                currencyCode = snap.currencyCode();
            } else if (!currencyCode.equals(snap.currencyCode())) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Mixed currencies in one order are not allowed");
            }
            BigDecimal lineTotal = snap.effectivePrice()
                    .multiply(BigDecimal.valueOf(entry.getValue()))
                    .setScale(4, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);
        }

        String appliedCouponCode = null;
        BigDecimal discountAmount = BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            var applied = couponPort.redeemCoupon(request.couponCode(), subtotal, currencyCode);
            appliedCouponCode = applied.code();
            discountAmount = applied.discountAmount().setScale(4, RoundingMode.HALF_UP);
        }

        BigDecimal discountedSubtotal = subtotal.subtract(discountAmount).max(BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP);

        var rules = pricingConfigPort.getPricingRules();
        ShippingService shipSvc = shippingServiceProvider == null ? null : shippingServiceProvider.getIfAvailable();
        ShippingQuoteResponse shippingQuote = shipSvc != null
                ? shipSvc.resolveQuote(request.shippingCity(), discountedSubtotal, rules, resolvedLocale)
                : null;
        BigDecimal shippingFee = shippingQuote != null
                ? shippingQuote.shippingFee().setScale(4, RoundingMode.HALF_UP)
                : (discountedSubtotal.compareTo(rules.freeShippingThreshold()) >= 0
                        ? BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP)
                        : rules.flatShippingFee().setScale(4, RoundingMode.HALF_UP));
        BigDecimal taxAmount = discountedSubtotal
                .multiply(rules.vatRatePercent())
                .divide(HUNDRED, 4, RoundingMode.HALF_UP);
        BigDecimal totalAmount = discountedSubtotal.add(shippingFee).add(taxAmount).setScale(4, RoundingMode.HALF_UP);

        Instant now = Instant.now();
        UUID orderId = UUID.randomUUID();
        String orderNumber = "ORD-" + ORDER_DATE_FMT.format(now) + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);

        var paymentResult = paymentPort.authorize(orderId, orderNumber, request.paymentMethod().name(), totalAmount, currencyCode);

        Optional<AuthenticatedUser> currentUser = AuthenticatedUser.current();
        UUID userId = bindCustomerUser ? currentUser.map(AuthenticatedUser::userId).orElse(null) : null;
        String actor = currentUser.map(AuthenticatedUser::username).orElse("guest");

        CustomerOrder order = CustomerOrder.place(
                orderId,
                orderNumber,
                userId,
                request.customerName(),
                request.customerEmail(),
                request.customerPhone(),
                request.shippingCity(),
                request.shippingAddress(),
                request.shippingNotes(),
                request.paymentMethod(),
                PaymentStatus.valueOf(paymentResult.status()),
                paymentResult.reference(),
                appliedCouponCode,
                Money.of(discountAmount, currencyCode),
                Money.of(subtotal, currencyCode),
                Money.of(shippingFee, currencyCode),
                Money.of(taxAmount, currencyCode),
                Money.of(totalAmount, currencyCode),
                cleanKey,
                actor,
                now
        );

        if (shippingQuote != null) {
            order.applyShippingMetadata(
                    shippingQuote.zoneCode(),
                    shippingQuote.zoneName(),
                    shippingQuote.estimatedDeliveryDays()
            );
        }

        for (Map.Entry<UUID, Integer> entry : requestedQtyByProduct.entrySet()) {
            OrderableProductSnapshot snap = snapshots.get(entry.getKey());
            int qty = entry.getValue();
            BigDecimal lineTotal = snap.effectivePrice().multiply(BigDecimal.valueOf(qty)).setScale(4, RoundingMode.HALF_UP);
            order.addItem(
                    snap.productId(), snap.sku(), snap.slug(), snap.nameAr(), snap.nameEn(),
                    snap.primaryImageUrl(), snap.effectivePrice(), qty, lineTotal
            );
        }

        CustomerOrder saved = orderRepository.save(order);
        enqueueOrderPlacedEvent(saved, now);
        return toResponse(saved, resolvedLocale, false);
    }

    public OrderResponse trackByCode(UUID trackingCode, String acceptLanguage) {
        CustomerOrder order = orderRepository.findWithDetailsByTrackingCode(trackingCode)
                .filter(o -> !o.isDeleted())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order tracking code not found"));
        return toResponse(order, normalizeLocale(acceptLanguage), true);
    }

    public OrderPageResponse listMyOrders(UUID userId, int page, int size, String acceptLanguage) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<UUID> idPage = orderRepository.findOrderIdsByCustomerUserId(userId, PageRequest.of(safePage, safeSize));
        List<OrderResponse> items = hydrateOrdersInOrder(idPage.getContent(), normalizeLocale(acceptLanguage));
        return new OrderPageResponse(items, idPage.getNumber(), idPage.getSize(), idPage.getTotalElements(), idPage.getTotalPages());
    }

    public OrderPageResponse listAdminOrders(String q, OrderStatus status, int page, int size, String acceptLanguage) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String cleanQ = (q == null || q.isBlank()) ? "" : q.trim().toLowerCase(Locale.ROOT);
        Page<UUID> idPage = orderRepository.searchAdminOrderIds(cleanQ, status, PageRequest.of(safePage, safeSize));
        List<OrderResponse> items = hydrateOrdersInOrder(idPage.getContent(), normalizeLocale(acceptLanguage));
        return new OrderPageResponse(items, idPage.getNumber(), idPage.getSize(), idPage.getTotalElements(), idPage.getTotalPages());
    }

    public OrderPageResponse listTrashedOrders(String q, int page, int size, String acceptLanguage) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String cleanQ = (q == null || q.isBlank()) ? "" : q.trim().toLowerCase(Locale.ROOT);
        Page<UUID> idPage = orderRepository.searchTrashedOrderIds(cleanQ, PageRequest.of(safePage, safeSize));
        List<OrderResponse> items = hydrateOrdersInOrder(idPage.getContent(), normalizeLocale(acceptLanguage));
        return new OrderPageResponse(items, idPage.getNumber(), idPage.getSize(), idPage.getTotalElements(), idPage.getTotalPages());
    }

    public OrderResponse getAdminOrder(UUID orderId, String acceptLanguage) {
        CustomerOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        return toResponse(order, normalizeLocale(acceptLanguage), false);
    }

    @Transactional
    public OrderResponse updateOrderStatus(UUID orderId, UpdateOrderStatusRequest request, String acceptLanguage) {
        CustomerOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));

        if (order.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "ORDER_DELETED", "Restore order from trash before updating status");
        }

        if (!order.getOrderStatus().canTransitionTo(request.status())) {
            throw new DomainException(
                    HttpStatus.CONFLICT,
                    "INVALID_ORDER_TRANSITION",
                    "Cannot transition order from " + order.getOrderStatus() + " to " + request.status(),
                    Map.of("currentStatus", order.getOrderStatus().name(), "requestedStatus", request.status().name())
            );
        }

        boolean wasPaidBeforeTransition = order.getPaymentStatus() == PaymentStatus.PAID;
        String actor = AuthenticatedUser.current().map(AuthenticatedUser::username).orElse("admin");
        Instant now = Instant.now();
        order.transitionTo(request.status(), request.note(), actor, now);

        if (request.status() == OrderStatus.CANCELLED) {
            Map<UUID, Integer> restoreMap = new LinkedHashMap<>();
            for (OrderItem item : order.getItems()) {
                restoreMap.merge(item.getProductId(), item.getQuantity(), Integer::sum);
            }
            catalogPort.releaseStock(restoreMap);
        } else if (request.status() == OrderStatus.DELIVERED && order.getPaymentMethod() == PaymentMethod.COD) {
            paymentPort.markCodCollected(order.getId());
        } else if (request.status() == OrderStatus.RETURNED && wasPaidBeforeTransition) {
            paymentPort.refundOrder(order.getId(), request.note());
        }

        CustomerOrder saved = orderRepository.save(order);
        enqueueOrderStatusChangedEvent(saved, now);
        return toResponse(saved, normalizeLocale(acceptLanguage), false);
    }

    @Transactional
    public OrderResponse assignShipment(UUID orderId, AssignOrderShipmentRequest request, String acceptLanguage) {
        CustomerOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        if (order.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "ORDER_DELETED", "Restore order from trash before assigning shipment");
        }

        String locale = normalizeLocale(acceptLanguage);
        String carrierCode = request.carrierCode();
        String carrierName = request.carrierName();
        String trackingUrl = request.trackingUrl();

        ShippingService shipSvc = shippingServiceProvider == null ? null : shippingServiceProvider.getIfAvailable();
        if (shipSvc != null && carrierCode != null && !carrierCode.isBlank()) {
            var carrierOpt = shipSvc.findCarrierByCode(carrierCode);
            if (carrierOpt.isPresent()) {
                var carrier = carrierOpt.get();
                carrierCode = carrier.getCode();
                if (carrierName == null || carrierName.isBlank()) {
                    carrierName = carrier.resolveName(locale);
                }
                if (trackingUrl == null || trackingUrl.isBlank()) {
                    trackingUrl = carrier.buildTrackingUrl(request.trackingNumber());
                }
            }
        }

        Instant now = Instant.now();
        order.assignShipment(
                carrierCode,
                carrierName,
                request.trackingNumber(),
                trackingUrl,
                request.estimatedDeliveryDays(),
                now
        );

        boolean statusChanged = false;
        if (request.markDispatched() && order.getOrderStatus().canTransitionTo(OrderStatus.DISPATCHED)) {
            String actor = AuthenticatedUser.current().map(AuthenticatedUser::username).orElse("admin");
            String note = (request.note() != null && !request.note().isBlank())
                    ? request.note().trim()
                    : ("Dispatched via " + (carrierName != null ? carrierName : "Carrier") + " #" + request.trackingNumber().trim());
            order.transitionTo(OrderStatus.DISPATCHED, note, actor, now);
            statusChanged = true;
        }

        CustomerOrder saved = orderRepository.save(order);
        if (statusChanged) {
            enqueueOrderStatusChangedEvent(saved, now);
        }
        return toResponse(saved, locale, false);
    }

    @Transactional
    public void softDeleteOrder(UUID orderId) {
        CustomerOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        if (!order.isDeleted()) {
            order.softDelete(Instant.now());
            orderRepository.save(order);
        }
    }

    @Transactional
    public OrderResponse restoreOrder(UUID orderId, String acceptLanguage) {
        CustomerOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        if (order.isDeleted()) {
            order.restore(Instant.now());
            order = orderRepository.save(order);
        }
        return toResponse(order, normalizeLocale(acceptLanguage), false);
    }

    @Transactional
    public void hardDeleteOrder(UUID orderId, HardDeleteOrderRequest request) {
        CustomerOrder order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        if (!order.isDeleted()) {
            throw new DomainException(HttpStatus.CONFLICT, "ITEM_NOT_IN_TRASH", "Order must be in trash before permanent deletion");
        }
        CurrentUserPasswordVerifier verifier = passwordVerifierProvider == null ? null : passwordVerifierProvider.getIfAvailable();
        if (verifier != null) {
            verifier.verifyCurrentUserPassword(request.confirmPassword());
        }
        if (!order.getOrderNumber().equalsIgnoreCase(request.confirmOrderNumber().trim())) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "VALIDATION_FAILED",
                    "Confirmation order number does not match the target order"
            );
        }
        String orderNumber = order.getOrderNumber();
        orderRepository.delete(order);
        OrderHardDeleteHook hook = hardDeleteHookProvider == null ? null : hardDeleteHookProvider.getIfAvailable();
        if (hook != null) {
            hook.onOrderHardDeleted(orderId.toString(), orderNumber);
        }
    }

    private void enqueueOrderPlacedEvent(CustomerOrder saved, Instant now) {
        if (outboxRepository != null) {
            UUID eventId = UUID.randomUUID();
            Map<String, String> payloadMap = new LinkedHashMap<>();
            payloadMap.put("eventId", eventId.toString());
            payloadMap.put("orderId", saved.getId().toString());
            payloadMap.put("orderNumber", saved.getOrderNumber());
            payloadMap.put("trackingCode", saved.getTrackingCode().toString());
            payloadMap.put("customerEmail", saved.getCustomerEmail());
            payloadMap.put("totalAmount", saved.getTotalAmount().toPlainString());
            payloadMap.put("currencyCode", saved.getCurrencyCode());
            payloadMap.put("occurredAt", now.toString());
            outboxRepository.save(OrderingOutboxEvent.pending(
                    eventId,
                    saved.getId().toString(),
                    OrderPlacedEvent.EVENT_TYPE,
                    toJson(payloadMap),
                    now
            ));
        } else if (notificationPort != null) {
            notificationPort.notifyOrderPlaced(
                    saved.getCustomerEmail(), saved.getOrderNumber(), saved.getTrackingCode(), saved.getTotalAmount(), saved.getCurrencyCode()
            );
        }
    }

    private void enqueueOrderStatusChangedEvent(CustomerOrder saved, Instant now) {
        if (outboxRepository != null) {
            UUID eventId = UUID.randomUUID();
            Map<String, String> payloadMap = new LinkedHashMap<>();
            payloadMap.put("eventId", eventId.toString());
            payloadMap.put("orderId", saved.getId().toString());
            payloadMap.put("orderNumber", saved.getOrderNumber());
            payloadMap.put("customerEmail", saved.getCustomerEmail());
            payloadMap.put("newStatus", saved.getOrderStatus().name());
            payloadMap.put("occurredAt", now.toString());
            outboxRepository.save(OrderingOutboxEvent.pending(
                    eventId,
                    saved.getId().toString(),
                    OrderStatusChangedEvent.EVENT_TYPE,
                    toJson(payloadMap),
                    now
            ));
        } else if (notificationPort != null) {
            notificationPort.notifyOrderStatusChanged(saved.getCustomerEmail(), saved.getOrderNumber(), saved.getOrderStatus().name());
        }
    }

    private static String toJson(Map<String, String> map) {
        try {
            return JSON.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize outbox event payload", e);
        }
    }

    private List<OrderResponse> hydrateOrdersInOrder(List<UUID> orderedIds, String locale) {
        if (orderedIds.isEmpty()) return List.of();
        Map<UUID, CustomerOrder> byId = orderRepository.findAllWithDetailsByIdIn(orderedIds).stream()
                .collect(Collectors.toMap(CustomerOrder::getId, Function.identity()));
        return orderedIds.stream().map(byId::get).filter(Objects::nonNull).map(o -> toResponse(o, locale, false)).toList();
    }

    private OrderResponse toResponse(CustomerOrder order, String locale, boolean maskPii) {
        List<OrderItemResponse> itemDtos = order.getItems().stream()
                .map(i -> new OrderItemResponse(
                        i.getId(), i.getProductId(), i.getSku(), i.getProductSlug(),
                        i.resolveName(locale), i.getPrimaryImageUrl(), i.getUnitPrice(), i.getQuantity(), i.getLineTotal()
                ))
                .toList();

        List<OrderStatusHistoryResponse> historyDtos = order.getStatusHistory().stream()
                .sorted(Comparator.comparing(OrderStatusHistory::getChangedAt))
                .map(h -> new OrderStatusHistoryResponse(
                        h.getId(), h.getFromStatus(), h.getToStatus(), h.getNote(), h.getChangedBy(), h.getChangedAt()
                ))
                .toList();

        int totalItemsCount = order.getItems().stream().mapToInt(OrderItem::getQuantity).sum();
        List<OrderStatus> allowedNext = order.getOrderStatus().allowedTargets().stream().toList();

        return new OrderResponse(
                order.getId(), order.getTrackingCode(), order.getOrderNumber(), order.getCustomerName(),
                maskPii ? maskEmail(order.getCustomerEmail()) : order.getCustomerEmail(),
                maskPii ? maskPhone(order.getCustomerPhone()) : order.getCustomerPhone(),
                order.getShippingCity(), order.getShippingAddress(), order.getShippingNotes(),
                order.getPaymentMethod(), order.getPaymentStatus(), order.getPaymentReference(),
                order.getOrderStatus(), allowedNext, order.getCurrencyCode(),
                order.getCouponCode(), order.getDiscountAmount(),
                order.getSubtotalAmount(), order.getShippingAmount(), order.getTaxAmount(), order.getTotalAmount(),
                totalItemsCount, itemDtos, historyDtos,
                order.isDeleted(), order.getDeletedAt(),
                order.getCreatedAt(), order.getUpdatedAt(),
                order.getShippingZoneCode(), order.getShippingZoneName(),
                order.getCarrierCode(), order.getCarrierName(),
                order.getCarrierTrackingNumber(), order.getCarrierTrackingUrl(),
                order.getEstimatedDeliveryDays()
        );
    }

    private static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 2) return "***" + (at >= 0 ? email.substring(at) : "");
        return email.substring(0, 2) + "***" + email.substring(at);
    }

    private static String maskPhone(String phone) {
        if (phone.length() <= 4) return "****";
        return "****" + phone.substring(phone.length() - 4);
    }

    private static String normalizeLocale(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) return "ar";
        return acceptLanguage.split(",")[0].trim().toLowerCase(Locale.ROOT).startsWith("en") ? "en" : "ar";
    }
}