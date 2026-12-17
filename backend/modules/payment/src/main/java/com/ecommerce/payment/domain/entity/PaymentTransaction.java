package com.ecommerce.payment.domain.entity;

import com.ecommerce.payment.domain.model.PaymentTransactionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "payment_transaction", schema = "payment")
public class PaymentTransaction {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;

    @Column(name = "order_number", nullable = false, length = 40)
    private String orderNumber;

    @Column(name = "payment_method", nullable = false, length = 30)
    private String paymentMethod;

    @Column(name = "provider_code", nullable = false, length = 30)
    private String providerCode;

    @Column(name = "gateway_mode", nullable = false, length = 20)
    private String gatewayMode;

    @Column(name = "checkout_url", length = 1000)
    private String checkoutUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PaymentTransactionStatus status;

    @Column(name = "amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "provider_reference", nullable = false, unique = true, length = 120)
    private String providerReference;

    @Column(name = "refund_reason", length = 500)
    private String refundReason;

    @Column(name = "refunded_at")
    private Instant refundedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PaymentTransaction() {
        // Required by JPA
    }

    private PaymentTransaction(
            UUID id,
            UUID orderId,
            String orderNumber,
            String paymentMethod,
            String providerCode,
            String gatewayMode,
            String checkoutUrl,
            PaymentTransactionStatus status,
            BigDecimal amount,
            String currencyCode,
            String providerReference,
            Instant now
    ) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.orderId = Objects.requireNonNull(orderId, "orderId is required");
        this.orderNumber = Objects.requireNonNull(orderNumber, "orderNumber is required").trim();
        this.paymentMethod = Objects.requireNonNull(paymentMethod, "paymentMethod is required").trim().toUpperCase(Locale.ROOT);
        this.providerCode = (providerCode == null || providerCode.isBlank()) ? this.paymentMethod : providerCode.trim().toUpperCase(Locale.ROOT);
        this.gatewayMode = (gatewayMode == null || gatewayMode.isBlank()) ? "LIVE" : gatewayMode.trim().toUpperCase(Locale.ROOT);
        this.checkoutUrl = (checkoutUrl == null || checkoutUrl.isBlank()) ? null : checkoutUrl.trim();
        this.status = Objects.requireNonNull(status, "status is required");
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Amount must not be negative");
        }
        this.amount = amount.setScale(4, RoundingMode.HALF_UP);
        this.currencyCode = Objects.requireNonNull(currencyCode, "currencyCode is required").trim().toUpperCase(Locale.ROOT);
        this.providerReference = Objects.requireNonNull(providerReference, "providerReference is required").trim();
        this.createdAt = Objects.requireNonNull(now, "createdAt is required");
        this.updatedAt = now;
    }

    public static PaymentTransaction create(
            UUID orderId,
            String orderNumber,
            String paymentMethod,
            PaymentTransactionStatus status,
            BigDecimal amount,
            String currencyCode,
            String providerReference,
            Instant now
    ) {
        return createWithGateway(orderId, orderNumber, paymentMethod, paymentMethod, "LIVE", null, status, amount, currencyCode, providerReference, now);
    }

    public static PaymentTransaction createWithGateway(
            UUID orderId,
            String orderNumber,
            String paymentMethod,
            String providerCode,
            String gatewayMode,
            String checkoutUrl,
            PaymentTransactionStatus status,
            BigDecimal amount,
            String currencyCode,
            String providerReference,
            Instant now
    ) {
        return new PaymentTransaction(
                UUID.randomUUID(), orderId, orderNumber, paymentMethod, providerCode, gatewayMode, checkoutUrl,
                status, amount, currencyCode, providerReference, now
        );
    }

    public void markPaid(Instant now) {
        if (this.status == PaymentTransactionStatus.REFUNDED) {
            throw new IllegalStateException("Cannot settle a refunded transaction");
        }
        this.status = PaymentTransactionStatus.PAID;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void markFailed(Instant now) {
        if (this.status == PaymentTransactionStatus.PAID || this.status == PaymentTransactionStatus.REFUNDED) {
            return;
        }
        this.status = PaymentTransactionStatus.FAILED;
        this.updatedAt = Objects.requireNonNull(now, "updatedAt is required");
    }

    public void markRefunded(String reason, Instant now) {
        if (this.status != PaymentTransactionStatus.PAID) {
            throw new IllegalStateException("Only PAID transactions can be refunded");
        }
        this.status = PaymentTransactionStatus.REFUNDED;
        this.refundReason = (reason == null || reason.isBlank()) ? "Admin refund" : reason.trim();
        this.refundedAt = Objects.requireNonNull(now, "now is required");
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public UUID getOrderId() { return orderId; }
    public String getOrderNumber() { return orderNumber; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getProviderCode() { return providerCode; }
    public String getGatewayMode() { return gatewayMode; }
    public String getCheckoutUrl() { return checkoutUrl; }
    public PaymentTransactionStatus getStatus() { return status; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrencyCode() { return currencyCode; }
    public String getProviderReference() { return providerReference; }
    public String getRefundReason() { return refundReason; }
    public Instant getRefundedAt() { return refundedAt; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}