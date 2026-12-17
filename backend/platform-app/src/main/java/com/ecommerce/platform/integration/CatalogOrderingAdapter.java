package com.ecommerce.platform.integration;

import com.ecommerce.catalog.api.CatalogOrderFacade;
import com.ecommerce.ordering.api.OrderCatalogPort;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class CatalogOrderingAdapter implements OrderCatalogPort {

    private final CatalogOrderFacade catalogOrderFacade;

    public CatalogOrderingAdapter(CatalogOrderFacade catalogOrderFacade) {
        this.catalogOrderFacade = catalogOrderFacade;
    }

    @Override
    public Map<UUID, OrderableProductSnapshot> reserveStock(Map<UUID, Integer> requestedQuantities) {
        Map<UUID, CatalogOrderFacade.CatalogProductSnapshot> reserved =
                catalogOrderFacade.reserveStockForOrder(requestedQuantities);

        Map<UUID, OrderableProductSnapshot> result = new LinkedHashMap<>();
        reserved.forEach((id, snap) -> result.put(id, new OrderableProductSnapshot(
                snap.productId(),
                snap.sku(),
                snap.slug(),
                snap.nameAr(),
                snap.nameEn(),
                snap.primaryImageUrl(),
                snap.effectivePrice(),
                snap.currencyCode()
        )));
        return result;
    }

    @Override
    public void releaseStock(Map<UUID, Integer> quantitiesToRestore) {
        catalogOrderFacade.releaseStockForOrder(quantitiesToRestore);
    }
}