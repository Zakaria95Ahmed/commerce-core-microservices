package com.ecommerce.catalog.application;

import com.ecommerce.catalog.domain.entity.ProductMedia;
import com.ecommerce.catalog.web.dto.CatalogResponses.ProductMediaItemResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ProductMediaMapper {

    @Mapping(target = "url", source = "mediaUrl")
    ProductMediaItemResponse toResponse(ProductMedia entity);
}