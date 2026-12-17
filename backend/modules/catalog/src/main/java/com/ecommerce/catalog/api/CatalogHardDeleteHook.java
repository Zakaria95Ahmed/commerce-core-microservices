package com.ecommerce.catalog.api;

public interface CatalogHardDeleteHook {

    void onHardDeleted(String entityType, String entityId, String displayName, String mediaUrlToClean);
}