package com.ecommerce.customer.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CrmAnalyticsPort {

    record OrderCustomerSnapshot(
            String email,
            String customerName,
            String customerPhone,
            String shippingCity,
            String orderStatus,
            BigDecimal totalAmount,
            String currencyCode,
            Instant createdAt
    ) {
    }

    record RegisteredCustomerSnapshot(
            UUID userId,
            String username,
            String email,
            String fullName,
            String preferredLocale,
            boolean active,
            Instant createdAt
    ) {
    }

    record CustomerOrderBrief(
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

    record CustomerTicketBrief(
            UUID id,
            String ticketNumber,
            UUID trackingCode,
            String subject,
            String status,
            String priority,
            Instant createdAt
    ) {
    }

    List<OrderCustomerSnapshot> fetchAllActiveOrderSnapshots();

    List<RegisteredCustomerSnapshot> fetchRegisteredCustomers();

    List<CustomerOrderBrief> fetchOrdersByCustomerEmail(String normalizedEmail);

    List<CustomerTicketBrief> fetchTicketsByCustomerEmail(String normalizedEmail);

    List<String> fetchOpenTicketEmails();
}