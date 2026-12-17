package com.ecommerce.payment;

import com.ecommerce.payment.application.PaymentService;
import com.ecommerce.payment.domain.entity.PaymentTransaction;
import com.ecommerce.payment.domain.model.PaymentTransactionStatus;
import com.ecommerce.payment.infrastructure.persistence.PaymentTransactionRepository;
import com.ecommerce.sharedweb.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentTransactionRepository repository;

    private PaymentService service;

    @BeforeEach
    void setUp() {
        service = new PaymentService(repository);
    }

    @Test
    void shouldAuthorizeCodAsPendingAndCardSandboxAsPaid() {
        when(repository.save(any(PaymentTransaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var cod = service.authorize(UUID.randomUUID(), "ORD-1", "COD", new BigDecimal("500.00"), "EGP");
        assertThat(cod.status()).isEqualTo("COD_PENDING");
        assertThat(cod.providerReference()).startsWith("COD-");

        var card = service.authorize(UUID.randomUUID(), "ORD-2", "CARD_SANDBOX", new BigDecimal("500.00"), "EGP");
        assertThat(card.status()).isEqualTo("PAID");
        assertThat(card.providerReference()).startsWith("SBX-EGP-");
    }

    @Test
    void shouldRejectRefundForUnpaidTransaction() {
        PaymentTransaction tx = PaymentTransaction.create(
                UUID.randomUUID(), "ORD-1", "COD", PaymentTransactionStatus.COD_PENDING,
                new BigDecimal("500.00"), "EGP", "COD-12345", Instant.now()
        );
        when(repository.findById(tx.getId())).thenReturn(Optional.of(tx));

        assertThatThrownBy(() -> service.refundById(tx.getId(), "Cancelled"))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }
}