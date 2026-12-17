package com.ecommerce.payment.application;

import com.ecommerce.payment.api.PaymentProcessingFacade;
import com.ecommerce.payment.domain.entity.PaymentTransaction;
import com.ecommerce.payment.domain.model.PaymentTransactionStatus;
import com.ecommerce.payment.infrastructure.persistence.PaymentTransactionRepository;
import com.ecommerce.payment.web.dto.PaymentDtos.PaymentTransactionPageResponse;
import com.ecommerce.payment.web.dto.PaymentDtos.PaymentTransactionResponse;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PaymentService implements PaymentProcessingFacade {

    private final PaymentTransactionRepository repository;

    public PaymentService(PaymentTransactionRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public AuthorizedPayment authorize(
            UUID orderId,
            String orderNumber,
            String paymentMethod,
            BigDecimal amount,
            String currencyCode
    ) {
        String method = paymentMethod == null ? "COD" : paymentMethod.trim().toUpperCase(Locale.ROOT);
        PaymentTransactionStatus initialStatus;
        String reference;
        if ("CARD_SANDBOX".equals(method)) {
            initialStatus = PaymentTransactionStatus.PAID;
            reference = "SBX-" + currencyCode.toUpperCase(Locale.ROOT) + "-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT);
        } else {
            initialStatus = PaymentTransactionStatus.COD_PENDING;
            reference = "COD-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT);
        }

        PaymentTransaction tx = PaymentTransaction.create(
                orderId, orderNumber, method, initialStatus, amount, currencyCode, reference, Instant.now()
        );
        PaymentTransaction saved = repository.save(tx);
        return new AuthorizedPayment(saved.getId(), saved.getStatus().name(), saved.getProviderReference());
    }

    @Override
    @Transactional
    public void markSettledForOrder(UUID orderId) {
        repository.findFirstByOrderIdOrderByCreatedAtDesc(orderId).ifPresent(tx -> {
            if (tx.getStatus() == PaymentTransactionStatus.COD_PENDING || tx.getStatus() == PaymentTransactionStatus.PENDING) {
                tx.markPaid(Instant.now());
                repository.save(tx);
            }
        });
    }

    @Override
    @Transactional
    public void refundForOrder(UUID orderId, String reason) {
        repository.findFirstByOrderIdOrderByCreatedAtDesc(orderId).ifPresent(tx -> {
            if (tx.getStatus() == PaymentTransactionStatus.PAID) {
                tx.markRefunded(reason, Instant.now());
                repository.save(tx);
            }
        });
    }

    public PaymentTransactionPageResponse listTransactions(String q, PaymentTransactionStatus status, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String cleanQ = (q == null || q.isBlank()) ? "" : q.trim().toLowerCase(Locale.ROOT);
        Page<PaymentTransaction> result = repository.searchTransactions(cleanQ, status, PageRequest.of(safePage, safeSize));
        var items = result.getContent().stream().map(PaymentService::toResponse).toList();
        return new PaymentTransactionPageResponse(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public PaymentTransactionResponse refundById(UUID txId, String reason) {
        PaymentTransaction tx = repository.findById(txId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Payment transaction not found"));
        if (tx.getStatus() != PaymentTransactionStatus.PAID) {
            throw new DomainException(HttpStatus.CONFLICT, "PAYMENT_NOT_REFUNDABLE", "Only PAID transactions can be refunded");
        }
        tx.markRefunded(reason, Instant.now());
        return toResponse(repository.save(tx));
    }

    private static PaymentTransactionResponse toResponse(PaymentTransaction t) {
        return new PaymentTransactionResponse(
                t.getId(), t.getOrderId(), t.getOrderNumber(), t.getPaymentMethod(),
                t.getStatus(), t.getAmount(), t.getCurrencyCode(), t.getProviderReference(),
                t.getRefundReason(), t.getRefundedAt(), t.getCreatedAt(), t.getUpdatedAt()
        );
    }
}