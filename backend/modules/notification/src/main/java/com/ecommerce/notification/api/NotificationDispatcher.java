package com.ecommerce.notification.api;

import java.util.UUID;

public interface NotificationDispatcher {

    void dispatch(String channel, String recipient, String subject, String body, String templateCode, String referenceId);

    default boolean dispatchIdempotent(
            UUID eventId,
            String eventType,
            String channel,
            String recipient,
            String subject,
            String body,
            String templateCode,
            String referenceId
    ) {
        dispatch(channel, recipient, subject, body, templateCode, referenceId);
        return true;
    }
}