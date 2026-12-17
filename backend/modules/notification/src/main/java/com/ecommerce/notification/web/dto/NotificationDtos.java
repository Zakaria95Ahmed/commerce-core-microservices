package com.ecommerce.notification.web.dto;

import com.ecommerce.notification.domain.model.NotificationChannel;
import com.ecommerce.notification.domain.model.NotificationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record SendTestNotificationRequest(
            @NotNull NotificationChannel channel,
            @NotBlank @Size(max = 180) String recipient,
            @NotBlank @Size(max = 200) String subject,
            @NotBlank @Size(max = 2000) String body
    ) {
    }

    public record NotificationLogResponse(
            UUID id,
            NotificationChannel channel,
            String recipient,
            String subject,
            String body,
            NotificationStatus status,
            String templateCode,
            String referenceId,
            Instant createdAt,
            Instant sentAt
    ) {
    }

    public record NotificationPageResponse(
            List<NotificationLogResponse> items,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }
}