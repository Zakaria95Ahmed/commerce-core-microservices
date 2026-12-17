package com.ecommerce.sharedsecurity;

/**
 * Verifies the raw password of the currently authenticated user before executing
 * critical operations such as permanent Hard Delete (Spec v2.1 Section 8.4).
 */
public interface CurrentUserPasswordVerifier {

    void verifyCurrentUserPassword(String rawPassword);
}