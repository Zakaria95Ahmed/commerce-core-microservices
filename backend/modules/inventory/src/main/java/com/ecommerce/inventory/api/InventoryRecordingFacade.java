package com.ecommerce.inventory.api;

import java.util.UUID;

public interface InventoryRecordingFacade {

    void recordPurchaseOrderReceipt(UUID productId, int quantity, String poNumber, String actor);
}