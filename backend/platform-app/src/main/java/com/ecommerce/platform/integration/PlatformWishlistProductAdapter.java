package com.ecommerce.platform.integration;

import com.ecommerce.customer.api.WishlistProductPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class PlatformWishlistProductAdapter implements WishlistProductPort {

    private final JdbcTemplate jdbcTemplate;

    public PlatformWishlistProductAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Map<UUID, WishlistProductSnapshot> findActiveProductsByIds(Collection<UUID> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Map.of();
        }
        List<UUID> uniqueIds = new ArrayList<>(new LinkedHashSet<>(productIds));
        String placeholders = String.join(",", Collections.nCopies(uniqueIds.size(), "?"));
        String sql = """
                SELECT p.id,
                       p.sku,
                       p.slug,
                       COALESCE(pt_ar.name, pt_en.name, p.sku) AS name_ar,
                       COALESCE(pt_en.name, pt_ar.name, p.sku) AS name_en,
                       p.original_price,
                       p.promo_price,
                       p.currency_code,
                       p.on_promo,
                       p.in_stock,
                       p.stock_quantity,
                       p.primary_image_url
                FROM catalog.product p
                LEFT JOIN catalog.product_translation pt_ar
                       ON pt_ar.product_id = p.id AND pt_ar.locale = 'ar'
                LEFT JOIN catalog.product_translation pt_en
                       ON pt_en.product_id = p.id AND pt_en.locale = 'en'
                WHERE p.id IN (%s)
                  AND p.active = TRUE
                  AND p.deleted_at IS NULL
                """.formatted(placeholders);

        Map<UUID, WishlistProductSnapshot> result = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            UUID id = UUID.fromString(rs.getString("id"));
            BigDecimal originalPrice = rs.getBigDecimal("original_price");
            BigDecimal promoPrice = rs.getBigDecimal("promo_price");
            boolean onPromo = rs.getBoolean("on_promo");
            BigDecimal effectivePrice = (onPromo && promoPrice != null) ? promoPrice : originalPrice;

            WishlistProductSnapshot snap = new WishlistProductSnapshot(
                    id,
                    rs.getString("sku"),
                    rs.getString("slug"),
                    rs.getString("name_ar"),
                    rs.getString("name_en"),
                    originalPrice,
                    promoPrice,
                    effectivePrice,
                    rs.getString("currency_code"),
                    onPromo,
                    rs.getBoolean("in_stock"),
                    rs.getInt("stock_quantity"),
                    rs.getString("primary_image_url")
            );
            result.put(id, snap);
        }, uniqueIds.toArray());

        return result;
    }

    @Override
    public boolean existsActiveProduct(UUID productId) {
        if (productId == null) {
            return false;
        }
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM catalog.product WHERE id = ? AND active = TRUE AND deleted_at IS NULL",
                Integer.class,
                productId
        );
        return count != null && count > 0;
    }
}