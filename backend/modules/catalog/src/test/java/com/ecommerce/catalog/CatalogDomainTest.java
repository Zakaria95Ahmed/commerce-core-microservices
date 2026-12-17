package com.ecommerce.catalog;

import com.ecommerce.catalog.domain.entity.Category;
import com.ecommerce.catalog.domain.entity.Product;
import com.ecommerce.catalog.domain.model.ProductFlagType;
import com.ecommerce.sharedkernel.money.Money;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogDomainTest {

    @Test
    void shouldFallbackToArabicWhenEnglishTranslationIsAbsent() {
        Instant now = Instant.now();
        Category watches = Category.create("smart-watches", "ساعات ذكية", null, "Smart Watches", null, 1, now);
        Product product = Product.create(
                "SW-001", "smart-watch-pro", watches,
                "ساعة ذكية برو", "وصف مختصر", "وصف كامل", "مقاومة للماء",
                Money.of("400.00", "EGP"), null, 15, "/media/watch.webp", now
        );

        assertThat(product.resolveTranslation("ar").getName()).isEqualTo("ساعة ذكية برو");
        assertThat(product.resolveTranslation("en").getName()).isEqualTo("ساعة ذكية برو");

        product.upsertTranslation("en", "Smart Watch Pro", "Short desc", "Full desc", "Waterproof");
        assertThat(product.resolveTranslation("en").getName()).isEqualTo("Smart Watch Pro");
    }

    @Test
    void shouldValidatePromoPriceAndComputeEffectivePrice() {
        Instant now = Instant.now();
        Category cat = Category.create("pc-accessories", "ملحقات الحاسوب", null, "PC Accessories", null, 4, now);
        Product mouse = Product.create(
                "MS-001", "redragon-gaming-mouse", cat,
                "ماوس ألعاب ريد دراجون", null, null, null,
                Money.of("590.00", "EGP"), Money.of("499.00", "EGP"), 20, null, now
        );

        assertThat(mouse.isOnPromo()).isTrue();
        assertThat(mouse.effectivePriceMoney().toDecimalString()).isEqualTo("499.00");

        assertThatThrownBy(() -> mouse.updatePricing(Money.of("500.00", "EGP"), Money.of("550.00", "EGP"), now))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("strictly less than original price");
    }

    @Test
    void shouldClearFlagsOnSoftDeleteAndPreserveFlagMaxLimits() {
        Instant now = Instant.now();
        Category cat = Category.create("smartphones", "هواتف ذكية", null, "Smartphones", null, 2, now);
        Product phone = Product.create(
                "PH-013", "iphone-13-pro-max", cat,
                "آيفون 13 برو ماكس", null, null, null,
                Money.of("40000.00", "EGP"), null, 5, null, now
        );

        phone.updateFlags(true, false, true, true, now);
        assertThat(phone.isFlagBestDeal()).isTrue();

        phone.softDelete(now.plusSeconds(10));
        assertThat(phone.isDeleted()).isTrue();
        assertThat(phone.isActive()).isFalse();
        assertThat(phone.isFlagBestDeal()).isFalse();
        assertThat(phone.isFlagFeatured()).isFalse();
        assertThat(phone.isFlagTrending()).isFalse();

        assertThat(ProductFlagType.BEST_DEAL.maxAllowed()).isEqualTo(1);
        assertThat(ProductFlagType.AD_ONE.maxAllowed()).isEqualTo(1);
        assertThat(ProductFlagType.FEATURED.maxAllowed()).isEqualTo(3);
        assertThat(ProductFlagType.TRENDING.maxAllowed()).isEqualTo(8);
    }
}