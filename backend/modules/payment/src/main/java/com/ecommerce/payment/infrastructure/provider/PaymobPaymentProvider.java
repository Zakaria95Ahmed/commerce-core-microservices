package com.ecommerce.payment.infrastructure.provider;

import com.ecommerce.payment.domain.model.PaymentTransactionStatus;
import com.ecommerce.sharedweb.error.DomainException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Paymob Egypt Payment Provider (Cards, Mobile Wallets) — DISABLED by default per Spec v2.1 Section 13.
 * Activated per merchant deployment via environment secrets (never committed to Git or DB plaintext).
 */
@Component
public class PaymobPaymentProvider implements PaymentProvider {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final boolean enabled;
    private final String mode;
    private final String apiKey;
    private final String hmacSecret;
    private final String integrationId;
    private final String baseUrl;
    private final RestClient restClient;

    public PaymobPaymentProvider(
            @Value("${app.payments.paymob.enabled:false}") boolean enabled,
            @Value("${app.payments.paymob.mode:NOT_CONFIGURED}") String mode,
            @Value("${app.payments.paymob.api-key:}") String apiKey,
            @Value("${app.payments.paymob.hmac-secret:}") String hmacSecret,
            @Value("${app.payments.paymob.integration-id:}") String integrationId,
            @Value("${app.payments.paymob.base-url:https://accept.paymob.com}") String baseUrl
    ) {
        this.enabled = enabled;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.hmacSecret = hmacSecret == null ? "" : hmacSecret.trim();
        this.integrationId = integrationId == null ? "" : integrationId.trim();
        this.baseUrl = baseUrl == null ? "https://accept.paymob.com" : baseUrl.trim().replaceAll("/+$", "");
        this.mode = resolveMode(mode, isConfigured());
        this.restClient = RestClient.builder().baseUrl(this.baseUrl).build();
    }

    private boolean isConfigured() {
        return !apiKey.isBlank() && !hmacSecret.isBlank() && !integrationId.isBlank();
    }

    private static String resolveMode(String rawMode, boolean configured) {
        if (!configured) return "NOT_CONFIGURED";
        String upper = rawMode == null ? "SANDBOX" : rawMode.trim().toUpperCase(Locale.ROOT);
        return ("LIVE".equals(upper) || "SANDBOX".equals(upper)) ? upper : "SANDBOX";
    }

    @Override
    public String code() {
        return "PAYMOB";
    }

    @Override
    public ProviderStatusInfo statusInfo() {
        boolean configured = isConfigured();
        return new ProviderStatusInfo(
                "PAYMOB",
                "باي موب — مصر (بطاقات ومحافظ)",
                "Paymob Egypt (Cards & Wallets)",
                "EG",
                mode,
                enabled && configured,
                configured,
                List.of("VISA", "MASTERCARD", "MEEZA", "MOBILE_WALLET")
        );
    }

    @Override
    public CreatePaymentResult createPayment(CreatePaymentRequest request) {
        if (!enabled || !isConfigured()) {
            throw new DomainException(HttpStatus.CONFLICT, "PAYMENT_PROVIDER_DISABLED", "Paymob payment gateway is not enabled or configured");
        }
        String ref = "PMB-" + request.orderNumber() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        String hostedUrl = baseUrl + "/unifiedcheckout/?publicKey=configured&clientSecret=" + ref;
        return new CreatePaymentResult(PaymentTransactionStatus.PENDING, ref, hostedUrl, mode);
    }

    @Override
    public boolean verifyWebhookSignature(String rawBody, Map<String, String> headers, Map<String, String> queryParams) {
        if (hmacSecret.isBlank()) {
            return false;
        }
        String providedHmac = firstNonBlank(
                queryParams.get("hmac"),
                headers.get("x-paymob-hmac"),
                headers.get("X-Paymob-Hmac")
        );
        if (providedHmac == null) {
            return false;
        }
        return HmacSignatureVerifier.verifyHex("HmacSHA512", hmacSecret, rawBody == null ? "" : rawBody, providedHmac);
    }

    @Override
    public WebhookParseResult parseWebhook(String rawBody, Map<String, String> queryParams) {
        try {
            JsonNode root = JSON.readTree(rawBody);
            JsonNode obj = root.has("obj") ? root.get("obj") : root;
            String extId = obj.path("id").asText(UUID.randomUUID().toString());
            String ref = firstNonBlank(
                    obj.path("merchant_order_id").asText(null),
                    obj.path("order").path("merchant_order_id").asText(null),
                    obj.path("provider_reference").asText(null)
            );
            boolean success = obj.path("success").asBoolean(false);
            boolean pending = obj.path("pending").asBoolean(false);
            PaymentTransactionStatus status = success
                    ? PaymentTransactionStatus.PAID
                    : (pending ? PaymentTransactionStatus.PENDING : PaymentTransactionStatus.FAILED);
            String eventType = root.path("type").asText("TRANSACTION");
            return new WebhookParseResult(extId, ref, eventType, status);
        } catch (Exception e) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Malformed Paymob webhook payload");
        }
    }

    @Override
    public VerificationResult verify(String providerReference) {
        if (!enabled || !isConfigured()) {
            return new VerificationResult(false, PaymentTransactionStatus.PENDING, "Paymob not configured");
        }
        try {
            JsonNode response = restClient.get()
                    .uri("/api/ecommerce/orders/transaction_inquiry?merchant_order_id={ref}", providerReference)
                    .header("Authorization", "Token " + apiKey)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(JsonNode.class);
            if (response != null && response.path("success").asBoolean(false)) {
                return new VerificationResult(true, PaymentTransactionStatus.PAID, "Verified via Paymob inquiry API");
            }
            return new VerificationResult(true, PaymentTransactionStatus.PENDING, "Still pending on Paymob");
        } catch (Exception ex) {
            return new VerificationResult(false, PaymentTransactionStatus.PENDING, "Paymob inquiry unreachable: " + ex.getMessage());
        }
    }

    @Override
    public boolean refund(String providerReference, BigDecimal amount, String currencyCode, String reason) {
        if (!enabled || !isConfigured()) {
            return false;
        }
        try {
            long amountCents = amount.multiply(BigDecimal.valueOf(100)).longValue();
            restClient.post()
                    .uri("/api/acceptance/void_refund/refund")
                    .header("Authorization", "Token " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("transaction_id", providerReference, "amount_cents", amountCents))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return null;
    }
}