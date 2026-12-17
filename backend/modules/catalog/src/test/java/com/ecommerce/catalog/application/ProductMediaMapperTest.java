package com.ecommerce.catalog.application;

import com.ecommerce.catalog.domain.entity.ProductMedia;
import com.ecommerce.catalog.web.dto.CatalogResponses.ProductMediaItemResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProductMediaMapperTest {

    @Test
    void shouldMapProductMediaEntityToResponseDto() {
        ProductMediaMapper mapper = Mappers.getMapper(ProductMediaMapper.class);
        UUID productId = UUID.randomUUID();
        ProductMedia entity = ProductMedia.create(productId, "/media/demo.mp4", "VIDEO", 2, Instant.now());

        ProductMediaItemResponse dto = mapper.toResponse(entity);

        assertThat(dto.id()).isEqualTo(entity.getId());
        assertThat(dto.url()).isEqualTo("/media/demo.mp4");
        assertThat(dto.mediaKind()).isEqualTo("VIDEO");
        assertThat(dto.sortOrder()).isEqualTo(2);
    }
}