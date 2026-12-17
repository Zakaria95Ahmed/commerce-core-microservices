package com.ecommerce.payment.infrastructure.provider;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;

public final class HmacSignatureVerifier {

    private HmacSignatureVerifier() {
    }

    public static String computeHex(String algorithm, String secret, String message) {
        if (secret == null || secret.isBlank() || message == null) {
            return "";
        }
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), algorithm));
            byte[] digest = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC computation failed for " + algorithm, e);
        }
    }

    public static boolean verifyHex(String algorithm, String secret, String message, String providedHexSignature) {
        if (secret == null || secret.isBlank() || providedHexSignature == null || providedHexSignature.isBlank()) {
            return false;
        }
        String expected = computeHex(algorithm, secret, message).toLowerCase(Locale.ROOT);
        String actual = providedHexSignature.trim().toLowerCase(Locale.ROOT);
        if (actual.startsWith("sha256=")) {
            actual = actual.substring("sha256=".length());
        } else if (actual.startsWith("sha512=")) {
            actual = actual.substring("sha512=".length());
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8)
        );
    }
}