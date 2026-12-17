package com.ecommerce.platform.integration;

import com.ecommerce.customer.api.CrmAnalyticsPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class PlatformCrmAnalyticsAdapter implements CrmAnalyticsPort {

    private final JdbcTemplate jdbcTemplate;

    public PlatformCrmAnalyticsAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<OrderCustomerSnapshot> fetchAllActiveOrderSnapshots() {
        return jdbcTemplate.query(
                """
                SELECT LOWER(customer_email) AS email,
                       customer_name,
                       customer_phone,
                       shipping_city,
                       order_status,
                       total_amount,
                       currency_code,
                       created_at
                FROM ordering.customer_order
                WHERE deleted_at IS NULL
                ORDER BY created_at DESC
                """,
                (rs, rowNum) -> new OrderCustomerSnapshot(
                        rs.getString("email"),
                        rs.getString("customer_name"),
                        rs.getString("customer_phone"),
                        rs.getString("shipping_city"),
                        rs.getString("order_status"),
                        rs.getBigDecimal("total_amount"),
                        rs.getString("currency_code"),
                        toInstant(rs.getTimestamp("created_at"))
                )
        );
    }

    @Override
    public List<RegisteredCustomerSnapshot> fetchRegisteredCustomers() {
        return jdbcTemplate.query(
                """
                SELECT DISTINCT u.id, u.username, LOWER(u.email) AS email,
                       u.full_name, u.preferred_locale, u.active, u.created_at
                FROM identity.app_user u
                JOIN identity.user_role ur ON ur.user_id = u.id
                JOIN identity.role r ON r.id = ur.role_id
                WHERE r.code = 'CUSTOMER'
                ORDER BY u.created_at DESC
                """,
                (rs, rowNum) -> new RegisteredCustomerSnapshot(
                        rs.getObject("id", UUID.class),
                        rs.getString("username"),
                        rs.getString("email"),
                        rs.getString("full_name"),
                        rs.getString("preferred_locale"),
                        rs.getBoolean("active"),
                        toInstant(rs.getTimestamp("created_at"))
                )
        );
    }

    @Override
    public List<CustomerOrderBrief> fetchOrdersByCustomerEmail(String normalizedEmail) {
        return jdbcTemplate.query(
                """
                SELECT id, order_number, tracking_code, order_status, payment_status,
                       total_amount, currency_code, created_at
                FROM ordering.customer_order
                WHERE deleted_at IS NULL
                  AND LOWER(customer_email) = ?
                ORDER BY created_at DESC
                LIMIT 30
                """,
                (rs, rowNum) -> new CustomerOrderBrief(
                        rs.getObject("id", UUID.class),
                        rs.getString("order_number"),
                        rs.getObject("tracking_code", UUID.class),
                        rs.getString("order_status"),
                        rs.getString("payment_status"),
                        rs.getBigDecimal("total_amount"),
                        rs.getString("currency_code"),
                        toInstant(rs.getTimestamp("created_at"))
                ),
                normalizedEmail
        );
    }

    @Override
    public List<CustomerTicketBrief> fetchTicketsByCustomerEmail(String normalizedEmail) {
        return jdbcTemplate.query(
                """
                SELECT id, ticket_number, tracking_code, subject, status, priority, created_at
                FROM support.support_ticket
                WHERE LOWER(customer_email) = ?
                ORDER BY created_at DESC
                LIMIT 20
                """,
                (rs, rowNum) -> new CustomerTicketBrief(
                        rs.getObject("id", UUID.class),
                        rs.getString("ticket_number"),
                        rs.getObject("tracking_code", UUID.class),
                        rs.getString("subject"),
                        rs.getString("status"),
                        rs.getString("priority"),
                        toInstant(rs.getTimestamp("created_at"))
                ),
                normalizedEmail
        );
    }

    @Override
    public List<String> fetchOpenTicketEmails() {
        return jdbcTemplate.queryForList(
                """
                SELECT LOWER(customer_email)
                FROM support.support_ticket
                WHERE status IN ('OPEN', 'IN_PROGRESS')
                """,
                String.class
        );
    }

    private static Instant toInstant(Timestamp ts) {
        return ts == null ? Instant.now() : ts.toInstant();
    }
}