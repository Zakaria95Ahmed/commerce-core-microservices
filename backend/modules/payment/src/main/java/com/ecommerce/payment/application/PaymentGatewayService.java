package com.ecommerce.payment.application;

import com.ecommerce.payment.domain.entity.PaymentTransaction;
import com.ecommerce.payment.domain.entity.PaymentWebhookEvent;
import com.ecommerce.payment.domain.model.PaymentTransactionStatus;
import com.ecommerce.payment.infrastructure.persistence.PaymentTransactionRepository;
import com.ecommerce.payment.infrastructure.persistence.PaymentWebhookEventRepository;
import com.ecommerce.payment.infrastructure.provider.PaymentProvider;
import com.ecommerce.payment.web.dto.PaymentDtos.PaymentProviderStatusResponse;
import com.ecommerce.payment.web.dto.PaymentDtos.ReconciliationSummaryResponse;
import com.ecommerce.payment.web.dto.PaymentDtos.WebhookAckResponse;
import com.ecommerce.sharedweb.error.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class PaymentGatewayService {

    private static final Logger log = LoggerFactory.getLogger(PaymentGatewayService.class);

    private final Map<String, PaymentProvider> providersByCode;
    private final PaymentTransactionRepository transactionRepository;
    private final PaymentWebhookEventRepository webhookEventRepository;

    public PaymentGatewayService(
            List<PaymentProvider> providers,
            PaymentTransactionRepository transactionRepository,
            PaymentWebhookEventRepository webhookEventRepository
    ) {
        this.providersByCode = new LinkedHashMap<>();
        for (PaymentProvider p : providers) {
            this.providersByCode.put(p.code().toUpperCase(Locale.ROOT), p);
        }
        this.transactionRepository = transactionRepository;
        this.webhookEventRepository = webhookEventRepository;
    }

    public List<PaymentProviderStatusResponse> listAllProviders() {
        return providersByCode.values().stream()
                .map(PaymentProvider::statusInfo)
                .map(PaymentGatewayService::toDto)
                .toList();
    }

    public List<PaymentProviderStatusResponse> listEnabledPublicProviders() {
        return providersByCode.values().stream()
                .map(PaymentProvider::statusInfo)
                .filter(PaymentProvider.ProviderStatusInfo::enabled)
                .map(PaymentGatewayService::toDto)
                .toList();
    }

    @Transactional
    public WebhookAckResponse handleWebhook(
            String providerCode,
            String rawPayload,
            Map<String, String> headers,
            Map<String, String> queryParams
    ) {
        String code = providerCode == null ? "" : providerCode.trim().toUpperCase(Locale.ROOT);
        PaymentProvider provider = providersByCode.get(code);
        if (provider == null) {
            throw new DomainException(HttpStatus.NOT_FOUND, "PAYMENT_PROVIDER_NOT_FOUND", "Unknown payment provider: " + code);
        }

        if (!provider.verifyWebhookSignature(rawPayload, headers, queryParams)) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_WEBHOOK_SIGNATURE", "Webhook HMAC signature verification failed");
        }

        PaymentProvider.WebhookParseResult parsed = provider.parseWebhook(rawPayload, queryParams);
        if (webhookEventRepository.existsByProviderCodeAndExternalEventId(code, parsed.externalEventId())) {
            return new WebhookAckResponse(code, parsed.externalEventId(), true, "DUPLICATE_IGNORED");
        }

        Instant now = Instant.now();
        String safePayload = sanitizePayload(rawPayload);
        PaymentWebhookEvent event = PaymentWebhookEvent.receive(
                code, parsed.externalEventId(), parsed.providerReference(), parsed.eventType(), safePayload, now
        );
        webhookEventRepository.save(event);

        String processingOutcome = "NO_MATCHING_TX";
        if (parsed.providerReference() != null && !parsed.providerReference().isBlank()) {
            var txOpt = transactionRepository.findByProviderReference(parsed.providerReference());
            if (txOpt.isPresent()) {
                PaymentTransaction tx = txOpt.get();
                if (parsed.resolvedStatus() == PaymentTransactionStatus.PAID) {
                    if (tx.getStatus() == PaymentTransactionStatus.PENDING || tx.getStatus() == PaymentTransactionStatus.COD_PENDING) {
                        tx.markPaid(now);
                        transactionRepository.save(tx);
                    }
                    processingOutcome = "SETTLED";
                } else if (parsed.resolvedStatus() == PaymentTransactionStatus.FAILED) {
                    tx.markFailed(now);
                    transactionRepository.save(tx);
                    processingOutcome = "MARKED_FAILED";
                } else {
                    processingOutcome = "PENDING_UNCHANGED";
                }
            }
        }

        event.markProcessed(processingOutcome, now);
        webhookEventRepository.save(event);
        return new WebhookAckResponse(code, parsed.externalEventId(), false, processingOutcome);
    }

    @Scheduled(fixedDelayString = "${app.payments.reconciliation.poll-ms:300000}")
    @Transactional
    public ReconciliationSummaryResponse reconcilePendingPayments() {
        Instant now = Instant.now();
        Instant cutoff = now.minus(Duration.ofMinutes(10));
        List<PaymentTransaction> pending = transactionRepository
                .findTop50ByStatusAndCreatedAtBeforeOrderByCreatedAtAsc(PaymentTransactionStatus.PENDING, cutoff);
        int updated = 0;
        for (PaymentTransaction tx : pending) {
            PaymentProvider provider = providersByCode.get(tx.getProviderCode().toUpperCase(Locale.ROOT));
            if (provider == null) continue;
            PaymentProvider.VerificationResult verification = provider.verify(tx.getProviderReference());
            if (!verification.reachable()) continue;
            if (verification.resolvedStatus() == PaymentTransactionStatus.PAID) {
                tx.markPaid(now);
                transactionRepository.save(tx);
                updated++;
            } else if (verification.resolvedStatus() == PaymentTransactionStatus.FAILED) {
                tx.markFailed(now);
                transactionRepository.save(tx);
                updated++;
            }
        }
        if (updated > 0) {
            log.info("Payment reconciliation updated {} of {} pending transactions", updated, pending.size());
        }
        return new ReconciliationSummaryResponse(pending.size(), updated, now);
    }

    private static String sanitizePayload(String raw) {
        if (raw == null) return "{}";
        String trimmed = raw.trim();
        return trimmed.length() > 4000 ? trimmed.substring(0, 4000) : trimmed;
    }

    private static PaymentProviderStatusResponse toDto(PaymentProvider.ProviderStatusInfo info) {
        return new PaymentProviderStatusResponse(
                info.code(), info.displayNameAr(), info.displayNameEn(),
                info.market(), info.mode(), info.enabled(), info.configured(), info.supportedMethods()
        );
    }
}