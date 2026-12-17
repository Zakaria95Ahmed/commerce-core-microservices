package com.ecommerce.support.web.dto;

import com.ecommerce.support.domain.model.TicketPriority;
import com.ecommerce.support.domain.model.TicketStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SupportDtos {

    private SupportDtos() {
    }

    public record CreateTicketRequest(
            @NotBlank @Size(max = 160) String customerName,
            @NotBlank @Email @Size(max = 180) String customerEmail,
            @Size(max = 40) String customerPhone,
            @Size(max = 40) String orderNumber,
            @NotBlank @Size(max = 200) String subject,
            @NotBlank @Size(max = 3000) String message,
            TicketPriority priority
    ) {
    }

    public record ReplyTicketRequest(
            @NotBlank @Size(max = 3000) String message
    ) {
    }

    public record UpdateTicketStatusRequest(
            @NotNull TicketStatus status
    ) {
    }

    public record TicketReplyResponse(
            UUID id,
            String authorName,
            String authorType,
            String message,
            Instant createdAt
    ) {
    }

    public record SupportTicketResponse(
            UUID id,
            String ticketNumber,
            UUID trackingCode,
            String customerName,
            String customerEmail,
            String customerPhone,
            String orderNumber,
            String subject,
            String message,
            TicketStatus status,
            TicketPriority priority,
            List<TicketReplyResponse> replies,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record SupportTicketPageResponse(
            List<SupportTicketResponse> items,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }
}