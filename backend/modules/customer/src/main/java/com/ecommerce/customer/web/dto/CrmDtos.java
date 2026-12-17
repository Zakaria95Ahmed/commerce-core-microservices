package com.ecommerce.customer.web.dto;

import com.ecommerce.customer.web.dto.CustomerDtos.CustomerAddressResponse;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CrmDtos {

    private CrmDtos() {
    }

    public record UpsertCrmContactRequest(
            @NotBlank @Email @Size(max = 180) String email,
            @Size(max = 160) String fullName,
            @Size(max = 40) String phone,
            @Size(max = 120) String city,
            List<String> tags,
            @Size(max = 30) String lifecycleStage,
            boolean marketingOptIn,
            @Size(max = 40) String acquisitionSource,
            @Size(max = 80) String assignedOwner
    ) {
    }

    public record CreateInteractionRequest(
            @NotBlank @Email @Size(max = 180) String customerEmail,
            @NotBlank @Size(max = 30) String channel,
            @NotBlank @Size(max = 200) String summary,
            String details
    ) {
    }

    public record CreateTaskRequest(
            @NotBlank @Email @Size(max = 180) String customerEmail,
            @NotBlank @Size(max = 200) String title,
            String description,
            @Size(max = 20) String priority,
            LocalDate dueDate,
            @Size(max = 80) String assignedTo
    ) {
    }

    public record UpdateTaskStatusRequest(
            @NotBlank @Size(max = 20) String status
    ) {
    }

    public record CrmInteractionResponse(
            UUID id,
            String customerEmail,
            String channel,
            String summary,
            String details,
            String createdBy,
            Instant createdAt
    ) {
    }

    public record CrmTaskResponse(
            UUID id,
            String customerEmail,
            String title,
            String description,
            String priority,
            String status,
            LocalDate dueDate,
            boolean overdue,
            String assignedTo,
            String createdBy,
            Instant createdAt,
            Instant completedAt
    ) {
    }

    public record CrmOrderBriefResponse(
            UUID id,
            String orderNumber,
            UUID trackingCode,
            String orderStatus,
            String paymentStatus,
            BigDecimal totalAmount,
            String currencyCode,
            Instant createdAt
    ) {
    }

    public record CrmTicketBriefResponse(
            UUID id,
            String ticketNumber,
            UUID trackingCode,
            String subject,
            String status,
            String priority,
            Instant createdAt
    ) {
    }

    public record CrmCustomerSummaryResponse(
            String email,
            UUID userId,
            String username,
            String fullName,
            String phone,
            String city,
            boolean registeredAccount,
            String rfmSegment,
            String lifecycleStage,
            int healthScore,
            List<String> tags,
            boolean marketingOptIn,
            String acquisitionSource,
            String assignedOwner,
            int ordersCount,
            int completedOrdersCount,
            BigDecimal totalSpent,
            BigDecimal averageOrderValue,
            String currencyCode,
            Instant firstOrderAt,
            Instant lastOrderAt,
            long daysSinceLastOrder,
            int addressesCount,
            int openTasksCount,
            int openTicketsCount,
            int interactionsCount,
            Instant createdAt
    ) {
    }

    public record CrmKpiSummaryResponse(
            int totalCustomers,
            int newCustomersLast30Days,
            int repeatCustomers,
            double repeatPurchaseRate,
            BigDecimal totalLifetimeValue,
            BigDecimal averageOrderValue,
            String currencyCode,
            int openTasksCount,
            int overdueTasksCount,
            Map<String, Long> segmentCounts
    ) {
    }

    public record CrmOverviewResponse(
            CrmKpiSummaryResponse kpis,
            List<CrmCustomerSummaryResponse> customers,
            List<CrmTaskResponse> upcomingTasks,
            Instant generatedAt
    ) {
    }

    public record CrmCustomer360Response(
            CrmCustomerSummaryResponse summary,
            List<CustomerAddressResponse> addresses,
            List<CrmOrderBriefResponse> orders,
            List<CrmTicketBriefResponse> tickets,
            List<CrmInteractionResponse> interactions,
            List<CrmTaskResponse> tasks
    ) {
    }
}