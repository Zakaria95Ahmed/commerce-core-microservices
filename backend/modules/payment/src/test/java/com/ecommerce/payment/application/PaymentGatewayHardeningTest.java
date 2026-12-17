package com.ecommerce.payment.application;

import com.ecommerce.payment.domain.entity.PaymentTransaction;
import com.ecommerce.payment.domain.model.PaymentTransactionStatus;
import com.ecommerce.payment.infrastructure.persistence.PaymentTransactionRepository;
import com.ecommerce.payment.infrastructure.persistence.PaymentWebhookEventRepository;
import com.ecommerce.payment.infrastructure.provider.CodPaymentProvider;
import com.ecommerce.payment.infrastructure.provider.HmacSignatureVerifier;
import com.ecommerce.payment.infrastructure.provider.MoyasarPaymentProvider;
import com.ecommerce.payment.infrastructure.provider.PaymobPaymentProvider;
import com.ecommerce.sharedweb.error.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentGatewayHardeningTest {

    @Test
    void paymobAndMoyasarAreDisabledAndNotConfiguredByDefault() {
        PaymobPaymentProvider paymob = new PaymobPaymentProvider(false, "NOT_CONFIGURED", "", "", "", "https://accept.paymob.com");
        MoyasarPaymentProvider moyasar = new MoyasarPaymentProvider(false, "NOT_CONFIGURED", "", "", "https://api.moyasar.com");
        CodPaymentProvider cod = new CodPaymentProvider(true);

        PaymentGatewayService service = new PaymentGatewayService(
                List.of(cod, paymob, moyasar),
                mock(PaymentTransactionRepository.class),
                mock(PaymentWebhookEventRepository.class)
        );

        assertThat(paymob.statusInfo().enabled()).isFalse();
        assertThat(paymob.statusInfo().mode()).isEqualTo("NOT_CONFIGURED");
        assertThat(moyasar.statusInfo().enabled()).isFalse();
        assertThat(moyasar.statusInfo().mode()).isEqualTo("NOT_CONFIGURED");

        // Only COD appears in public checkout providers by default
        assertThat(service.listEnabledPublicProviders()).extracting("code").containsExactly("COD");
        // Admin sees all 3 with status
        assertThat(service.listAllProviders()).hasSize(3);
    }

    @Test
    void verifiesHmacAndDeduplicatesReplayedWebhooks() {
        String secret = "test-moyasar-webhook-secret";
        MoyasarPaymentProvider moyasar = new MoyasarPaymentProvider(true, "SANDBOX", "sk_test_123", secret, "https://api.moyasar.com");
        PaymentTransactionRepository txRepo = mock(PaymentTransactionRepository.class);
        PaymentWebhookEventRepository whRepo = mock(PaymentWebhookEventRepository.class);

        PaymentGatewayService service = new PaymentGatewayService(List.of(moyasar), txRepo, whRepo);

        String payload = """
                {"id":"evt_999","type":"payment_paid","data":{"id":"pay_1","status":"paid","metadata":{"provider_reference":"MYS-ORD-1"}}}
                """.trim();
        String validSig = HmacSignatureVerifier.computeHex("HmacSHA256", secret, payload);

        // 1. Invalid HMAC must be rejected with 401
        assertThatThrownBy(() -> service.handleWebhook("MOYASAR", payload, Map.of("x-moyasar-signature", "bad-hmac"), Map.of()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("HMAC");

        // 2. Valid HMAC settles pending transaction once
        PaymentTransaction tx = PaymentTransaction.createWithGateway(
                UUID.randomUUID(), "ORD-1", "MOYASAR", "MOYASAR", "SANDBOX", null,
                PaymentTransactionStatus.PENDING, new BigDecimal("500.00"), "SAR", "MYS-ORD-1", Instant.now()
        );
        when(whRepo.existsByProviderCodeAndExternalEventId("MOYASAR", "evt_999")).thenReturn(false).thenReturn(true);
        when(txRepo.findByProviderReference("MYS-ORD-1")).thenReturn(Optional.of(tx));

        var first = service.handleWebhook("MOYASAR", payload, Map.of("x-moyasar-signature", validSig), Map.of());
        assertThat(first.duplicate()).isFalse();
        assertThat(first.status()).isEqualTo("SETTLED");
        assertThat(tx.getStatus()).isEqualTo(PaymentTransactionStatus.PAID);

        // 3. Replayed webhook with same event ID is ignored idempotently
        var replay = service.handleWebhook("MOYASAR", payload, Map.of("x-moyasar-signature", validSig), Map.of());
        assertThat(replay.duplicate()).isTrue();
        assertThat(replay.status()).isEqualTo("DUPLICATE_IGNORED");
        verify(txRepo, times(1)).save(any(PaymentTransaction.class));
    }
}