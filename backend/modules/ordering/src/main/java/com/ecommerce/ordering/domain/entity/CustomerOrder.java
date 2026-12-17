package com.ecommerce.ordering.domain.entity;

import com.ecommerce.ordering.domain.model.OrderStatus;
import com.ecommerce.ordering.domain.model.PaymentMethod;
import com.ecommerce.ordering.domain.model.PaymentStatus;
import com.ecommerce.sharedkernel.money.Money;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "customer_order", schema = "ordering")
public class CustomerOrder {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "tracking_code", nullable = false, unique = true, updatable = false)
    private UUID trackingCode;

    @Column(name = "order_number", nullable = false, unique = true, length = 40)
    private String orderNumber;

    @Column(name = "customer_user_id")
    private UUID customerUserId;

    @Column(name = "customer_name", nullable = false, length = 160)
    private String customerName;

    @Column(name = "customer_email", nullable = false, length = 180)
    private String customerEmail;

    @Column(name = "customer_phone", nullable = false, length = 40)
    private String customerPhone;

    @Column(name = "shipping_city", nullable = false, length = 120)
    private String shippingCity;

    @Column(name = "shipping_address", nullable = false, length = 500)
    private String shippingAddress;

    @Column(name = "shipping_notes", length = 500)
    private String shippingNotes;

    @Column(name = "shipping_zone_code", length = 40)
    private String shippingZoneCode;

    @Column(name = "shipping_zone_name", length = 160)
    private String shippingZoneName;

    @Column(name = "carrier_code", length = 40)
    private String carrierCode;

    @Column(name = "carrier_name", length = 160)
    private String carrierName;

    @Column(name = "carrier_tracking_number", length = 120)
    private String carrierTrackingNumber;

    @Column(name = "carrier_tracking_url", length = 500)
    private String carrierTrackingUrl;

    @Column(name = "estimated_delivery_days", length = 40)
    private String estimatedDeliveryDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 30)
    private PaymentStatus paymentStatus;

    @Column(name = "payment_reference", length = 120)
    private String paymentReference;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_status", nullable = false, length = 30)
    private OrderStatus orderStatus;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "coupon_code", length = 50)
    private String couponCode;

    @Column(name = "discount_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal discountAmount;

    @Column(name = "subtotal_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal subtotalAmount;

    @Column(name = "shipping_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal shippingAmount;

    @Column(name = "tax_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal taxAmount;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalAmount;

    @Column(name = "idempotency_key", unique = true, length = 128)
    private String idempotencyKey;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<OrderItem> items = new LinkedHashSet<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<OrderStatusHistory> statusHistory = new LinkedHashSet<>();

    protected CustomerOrder() {
        // Required by JPA
    }

    private CustomerOrder(
            UUID id,
            UUID trackingCode,
            String orderNumber,
            UUID customerUserId,
            String customerName,
            String customerEmail,
            String customerPhone,
            String shippingCity,
            String shippingAddress,
            String shippingNotes,
            PaymentMethod paymentMethod,
            PaymentStatus paymentStatus,
            String paymentReference,
            String couponCode,
            Money discount,
            Money subtotal,
            Money shipping,
            Money tax,
            Money total,
            String idempotencyKey,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.trackingCode = Objects.requireNonNull(trackingCode, "trackingCode is required");
        this.orderNumber = requireNonBlank(orderNumber, "orderNumber");
        this.customerUserId = customerUserId;
        this.customerName = requireNonBlank(customerName, "customerName");
        this.customerEmail = requireNonBlank(customerEmail, "customerEmail");
        this.customerPhone = requireNonBlank(customerPhone, "customerPhone");
        this.shippingCity = requireNonBlank(shippingCity, "shippingCity");
        this.shippingAddress = requireNonBlank(shippingAddress, "shippingAddress");
        this.shippingNotes = shippingNotes == null ? null : shippingNotes.trim();
        this.paymentMethod = Objects.requireNonNull(paymentMethod, "paymentMethod is required");
        this.paymentStatus = Objects.requireNonNull(paymentStatus, "paymentStatus is required");
        this.paymentReference = paymentReference;
        this.orderStatus = OrderStatus.PLACED;
        this.currencyCode = subtotal.currencyCode();
        this.couponCode = (couponCode == null || couponCode.isBlank()) ? null : couponCode.trim().toUpperCase();
        this.discountAmount = discount.normalizeForStorage().amount();
        this.subtotalAmount = subtotal.normalizeForStorage().amount();
        this.shippingAmount = shipping.normalizeForStorage().amount();
        this.taxAmount = tax.normalizeForStorage().amount();
        this.totalAmount = total.normalizeForStorage().amount();
        this.idempotencyKey = (idempotencyKey == null || idempotencyKey.isBlank()) ? null : idempotencyKey.trim();
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        this.updatedAt = now;
    }

    public static CustomerOrder place(
            UUID orderId,
            String orderNumber,
            UUID customerUserId,
            String customerName,
            String customerEmail,
            String customerPhone,
            String shippingCity,
            String shippingAddress,
            String shippingNotes,
            PaymentMethod paymentMethod,
            PaymentStatus paymentStatus,
            String paymentReference,
            String couponCode,
            Money discount,
            Money subtotal,
            Money shipping,
            Money tax,
            Money total,
            String idempotencyKey,
            String actor,
            Instant now
    ) {
        CustomerOrder order = new CustomerOrder(
                orderId, UUID.randomUUID(), orderNumber, customerUserId, customerName, customerEmail,
                customerPhone, shippingCity, shippingAddress, shippingNotes, paymentMethod, paymentStatus,
                paymentReference, couponCode, discount, subtotal, shipping, tax, total, idempotencyKey, now
        );
        order.statusHistory.add(OrderStatusHistory.record(order, null, OrderStatus.PLACED, "Order placed", actor, now));
        return order;
    }

    public void addItem(
            UUID productId,
            String sku,
            String productSlug,
            String productNameAr,
            String productNameEn,
            String primaryImageUrl,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal
    ) {
        this.items.add(OrderItem.create(
                this, productId, sku, productSlug, productNameAr, productNameEn, primaryImageUrl, unitPrice, quantity, lineTotal
        ));
    }

    public void transitionTo(OrderStatus nextStatus, String note, String actor, Instant now) {
        if (!this.orderStatus.canTransitionTo(nextStatus)) {
            throw new IllegalStateException("Invalid order transition from " + this.orderStatus + " to " + nextStatus);
        }
        OrderStatus previous = this.orderStatus;
        this.orderStatus = nextStatus;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");

        if (nextStatus == OrderStatus.DELIVERED && this.paymentMethod == PaymentMethod.COD) {
            this.paymentStatus = PaymentStatus.PAID;
        } else if (nextStatus == OrderStatus.RETURNED && this.paymentStatus == PaymentStatus.PAID) {
            this.paymentStatus = PaymentStatus.REFUNDED;
        }

        this.statusHistory.add(OrderStatusHistory.record(this, previous, nextStatus, note, actor, now));
    }

    public void applyShippingMetadata(String zoneCode, String zoneName, String estimatedDays) {
        this.shippingZoneCode = (zoneCode == null || zoneCode.isBlank()) ? null : zoneCode.trim();
        this.shippingZoneName = (zoneName == null || zoneName.isBlank()) ? null : zoneName.trim();
        this.estimatedDeliveryDays = (estimatedDays == null || estimatedDays.isBlank()) ? null : estimatedDays.trim();
    }

    public void assignShipment(
            String carrierCode,
            String carrierName,
            String trackingNumber,
            String trackingUrl,
            String estimatedDeliveryDays,
            Instant now
    ) {
        this.carrierCode = (carrierCode == null || carrierCode.isBlank()) ? null : carrierCode.trim();
        this.carrierName = (carrierName == null || carrierName.isBlank()) ? null : carrierName.trim();
        this.carrierTrackingNumber = (trackingNumber == null || trackingNumber.isBlank()) ? null : trackingNumber.trim();
        this.carrierTrackingUrl = (trackingUrl == null || trackingUrl.isBlank()) ? null : trackingUrl.trim();
        if (estimatedDeliveryDays != null && !estimatedDeliveryDays.isBlank()) {
            this.estimatedDeliveryDays = estimatedDeliveryDays.trim();
        }
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public String getShippingZoneCode() { return shippingZoneCode; }
    public String getShippingZoneName() { return shippingZoneName; }
    public String getCarrierCode() { return carrierCode; }
    public String getCarrierName() { return carrierName; }
    public String getCarrierTrackingNumber() { return carrierTrackingNumber; }
    public String getCarrierTrackingUrl() { return carrierTrackingUrl; }
    public String getEstimatedDeliveryDays() { return estimatedDeliveryDays; }

    public UUID getId() { return id; }
    public UUID getTrackingCode() { return trackingCode; }
    public String getOrderNumber() { return orderNumber; }
    public UUID getCustomerUserId() { return customerUserId; }
    public String getCustomerName() { return customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public String getCustomerPhone() { return customerPhone; }
    public String getShippingCity() { return shippingCity; }
    public String getShippingAddress() { return shippingAddress; }
    public String getShippingNotes() { return shippingNotes; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public String getPaymentReference() { return paymentReference; }
    public OrderStatus getOrderStatus() { return orderStatus; }
    public String getCurrencyCode() { return currencyCode; }
    public String getCouponCode() { return couponCode; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public BigDecimal getSubtotalAmount() { return subtotalAmount; }
    public BigDecimal getShippingAmount() { return shippingAmount; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getDeletedAt() { return deletedAt; }
    public boolean isDeleted() { return deletedAt != null; }

    public void softDelete(Instant now) {
        this.deletedAt = Objects.requireNonNull(now, "deletedAt is required");
        this.updatedAt = now;
    }

    public void restore(Instant now) {
        this.deletedAt = null;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }
    public Set<OrderItem> getItems() { return Collections.unmodifiableSet(items); }
    public Set<OrderStatusHistory> getStatusHistory() { return Collections.unmodifiableSet(statusHistory); }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}