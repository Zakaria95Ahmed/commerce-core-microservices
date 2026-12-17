package com.ecommerce.platform.integration;

import com.ecommerce.catalog.api.CatalogInventoryFacade;
import com.ecommerce.inventory.api.InventoryStockPort;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CatalogInventoryAdapter implements InventoryStockPort {

    private final CatalogInventoryFacade catalogInventoryFacade;

    public CatalogInventoryAdapter(CatalogInventoryFacade catalogInventoryFacade) {
        this.catalogInventoryFacade = catalogInventoryFacade;
    }

    @Override
    public ProductStockSnapshot adjustProductStock(UUID productId, int quantityDelta) {
        var res = catalogInventoryFacade.adjustStock(productId, quantityDelta);
        return new ProductStockSnapshot(res.productId(), res.sku(), res.nameAr(), res.nameEn(), res.balanceAfter());
    }
}