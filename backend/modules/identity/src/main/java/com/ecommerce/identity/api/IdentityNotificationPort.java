package com.ecommerce.identity.api;

public interface IdentityNotificationPort {

    void notifyPasswordResetRequested(String recipientEmail, String fullName, String rawResetToken, String locale);
}