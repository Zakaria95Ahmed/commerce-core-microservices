package com.ecommerce.catalog.application;

import com.ecommerce.catalog.domain.entity.HeroSlider;
import com.ecommerce.catalog.infrastructure.persistence.HeroSliderRepository;
import com.ecommerce.catalog.web.dto.HeroSliderDtos.HeroSliderResponse;
import com.ecommerce.catalog.web.dto.HeroSliderDtos.SaveHeroSliderRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HeroSliderServiceTest {

    @Test
    void shouldCreateAndLocalizeHeroSlider() {
        HeroSliderRepository repo = mock(HeroSliderRepository.class);
        when(repo.save(any(HeroSlider.class))).thenAnswer(inv -> inv.getArgument(0));

        HeroSliderService service = new HeroSliderService(repo);
        HeroSliderResponse created = service.createSlider(
                new SaveHeroSliderRequest(
                        "عرض حصري", "Exclusive Deal",
                        "خصم 30% على الشاشات الذكية", "30% Off Smart TVs",
                        "لفترة محدودة مع توصيل مجاني", "Limited time with free shipping",
                        "تسوق الآن", "Shop Now",
                        "/shop?onPromo=true", "/media/tv-banner.jpg", "#3aafd2",
                        1, true
                ),
                "en"
        );

        assertThat(created.title()).isEqualTo("30% Off Smart TVs");
        assertThat(created.badge()).isEqualTo("Exclusive Deal");
        assertThat(created.ctaUrl()).isEqualTo("/shop?onPromo=true");
        assertThat(created.active()).isTrue();

        when(repo.findAllByActiveTrueOrderBySortOrderAscCreatedAtDesc())
                .thenReturn(List.of(HeroSlider.create(
                        "وصل حديثًا", "Just Arrived", "ساعات 2026", "2026 Watches",
                        null, null, "تسوق", "Shop", "/shop", null, "#1e293b", 1, true, created.createdAt()
                )));
        List<HeroSliderResponse> arList = service.listPublicSliders("ar");
        assertThat(arList).hasSize(1);
        assertThat(arList.get(0).title()).isEqualTo("ساعات 2026");
    }
}