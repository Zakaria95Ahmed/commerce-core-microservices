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
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Moyasar Saudi Arabia Payment Provider (Mada, Apple Pay, Visa/MC) — DISABLED by default per Spec v2.1 Section 13.
 */
@Component
public class MoyasarPaymentProvider implements PaymentProvider {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final boolean enabled;
    private final String mode;
    private final String secretKey;
    private final String webhookSecret;
    private final String baseUrl;
    private final RestClient restClient;

    public MoyasarPaymentProvider(
            @Value("${app.payments.moyasar.enabled:false}") boolean enabled,
            @Value("${app.payments.moyasar.mode:NOT_CONFIGURED}") String mode,
            @Value("${app.payments.moyasar.secret-key:}") String secretKey,
            @Value("${app.payments.moyasar.webhook-secret:}") String webhookSecret,
            @Value("${app.payments.moyasar.base-url:https://api.moyasar.com}") String baseUrl
    ) {
        this.enabled = enabled;
        this.secretKey = secretKey == null ? "" : secretKey.trim();
        this.webhookSecret = webhookSecret == null ? "" : webhookSecret.trim();
        this.baseUrl = baseUrl == null ? "https://api.moyasar.com" : baseUrl.trim().replaceAll("/+$", "");
        this.mode = resolveMode(mode, isConfigured());
        this.restClient = RestClient.builder().baseUrl(this.baseUrl).build();
    }

    private boolean isConfigured() {
        return !secretKey.isBlank() && !webhookSecret.isBlank();
    }

    private static String resolveMode(String rawMode, boolean configured) {
        if (!configured) return "NOT_CONFIGURED";
        String upper = rawMode == null ? "SANDBOX" : rawMode.trim().toUpperCase(Locale.ROOT);
        return ("LIVE".equals(upper) || "SANDBOX".equals(upper)) ? upper : "SANDBOX";
    }

    @Override
    public String code() {
        return "MOYASAR";
    }

    @Override
    public ProviderStatusInfo statusInfo() {
        boolean configured = isConfigured();
        return new ProviderStatusInfo(
                "MOYASAR",
                "ميسّر — السعودية (مدى، Apple Pay، بطاقات)",
                "Moyasar Saudi Arabia (Mada, Apple Pay, Cards)",
                "SA",
                mode,
                enabled && configured,
                configured,
                List.of("MADA", "APPLE_PAY", "VISA", "MASTERCARD")
        );
    }

    @Override
    public CreatePaymentResult createPayment(CreatePaymentRequest request) {
        if (!enabled || !isConfigured()) {
            throw new DomainException(HttpStatus.CONFLICT, "PAYMENT_PROVIDER_DISABLED", "Moyasar payment gateway is not enabled or configured");
        }
        String ref = "MYS-" + request.orderNumber() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        String hostedUrl = baseUrl + "/v1/invoices/" + ref;
        return new CreatePaymentResult(PaymentTransactionStatus.PENDING, ref, hostedUrl, mode);
    }

    @Override
    public boolean verifyWebhookSignature(String rawBody, Map<String, String> headers, Map<String, String> queryParams) {
        if (webhookSecret.isBlank()) {
            return false;
        }
        String providedSig = firstNonBlank(
                headers.get("x-moyasar-signature"),
                headers.get("X-Moyasar-Signature"),
                headers.get("x-signature")
        );
        if (providedSig == null) {
            return false;
        }
        return HmacSignatureVerifier.verifyHex("HmacSHA256", webhookSecret, rawBody == null ? "" : rawBody, providedSig);
    }

    @Override
    public WebhookParseResult parseWebhook(String rawBody, Map<String, String> queryParams) {
        try {
            JsonNode root = JSON.readTree(rawBody);
            JsonNode data = root.has("data") ? root.get("data") : root;
            String extId = root.path("id").asText(data.path("id").asText(UUID.randomUUID().toString()));
            String ref = firstNonBlank(
                    data.path("metadata").path("provider_reference").asText(null),
                    data.path("invoice_id").asText(null),
                    data.path("id").asText(null)
            );
            String rawStatus = data.path("status").asText("").toLowerCase(Locale.ROOT);
            PaymentTransactionStatus status = switch (rawStatus) {
                case "paid", "captured" -> PaymentTransactionStatus.PAID;
                case "failed", "voided" -> PaymentTransactionStatus.FAILED;
                case "refunded" -> PaymentTransactionStatus.REFUNDED;
                default -> PaymentTransactionStatus.PENDING;
            };
            String eventType = root.path("type").asText("payment_" + rawStatus);
            return new WebhookParseResult(extId, ref, eventType, status);
        } catch (Exception e) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Malformed Moyasar webhook payload");
        }
    }

    @Override
    public VerificationResult verify(String providerReference) {
        if (!enabled || !isConfigured()) {
            return new VerificationResult(false, PaymentTransactionStatus.PENDING, "Moyasar not configured");
        }
        try {
            JsonNode response = restClient.get()
                    .uri("/v1/payments/{id}", providerReference)
                    .header("Authorization", basicAuthHeader())
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(JsonNode.class);
            String st = response == null ? "" : response.path("status").asText("").toLowerCase(Locale.ROOT);
            if ("paid".equals(st) || "captured".equals(st)) {
                return new VerificationResult(true, PaymentTransactionStatus.PAID, "Verified via Moyasar API");
            }
            if ("failed".equals(st)) {
                return new VerificationResult(true, PaymentTransactionStatus.FAILED, "Failed on Moyasar");
            }
            return new VerificationResult(true, PaymentTransactionStatus.PENDING, "Still pending on Moyasar");
        } catch (Exception ex) {
            return new VerificationResult(false, PaymentTransactionStatus.PENDING, "Moyasar API unreachable: " + ex.getMessage());
        }
    }

    @Override
    public boolean refund(String providerReference, BigDecimal amount, String currencyCode, String reason) {
        if (!enabled || !isConfigured()) {
            return false;
        }
        try {
            long halalas = amount.multiply(BigDecimal.valueOf(100)).longValue();
            restClient.post()
                    .uri("/v1/payments/{id}/refund", providerReference)
                    .header("Authorization", basicAuthHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("amount", halalas))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private String basicAuthHeader() {
        String encoded = Base64.getEncoder().encodeToString((secretKey + ":").getBytes(StandardCharsets.UTF_8));
        return "Basic " + encoded;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return null;
    }
}