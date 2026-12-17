package com.ecommerce.platform.integration;

import com.ecommerce.catalog.api.ProductPurchaseVerificationPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PlatformProductPurchaseVerificationAdapter implements ProductPurchaseVerificationPort {

    private final JdbcTemplate jdbcTemplate;

    public PlatformProductPurchaseVerificationAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean hasVerifiedPurchase(UUID userId, UUID productId) {
        if (userId == null || productId == null) {
            return false;
        }
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM ordering.customer_order o
                JOIN ordering.order_item oi ON oi.order_id = o.id
                WHERE o.customer_user_id = ?
                  AND oi.product_id = ?
                  AND o.deleted_at IS NULL
                  AND o.order_status NOT IN ('CANCELLED', 'RETURNED')
                """,
                Integer.class,
                userId,
                productId
        );
        return count != null && count > 0;
    }
}