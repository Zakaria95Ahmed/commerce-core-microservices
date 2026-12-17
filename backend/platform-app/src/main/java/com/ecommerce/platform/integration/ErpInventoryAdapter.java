package com.ecommerce.platform.integration;

import com.ecommerce.erp.api.ErpInventoryPort;
import com.ecommerce.inventory.api.InventoryRecordingFacade;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ErpInventoryAdapter implements ErpInventoryPort {

    private final InventoryRecordingFacade inventoryRecordingFacade;

    public ErpInventoryAdapter(InventoryRecordingFacade inventoryRecordingFacade) {
        this.inventoryRecordingFacade = inventoryRecordingFacade;
    }

    @Override
    public void receiveProductStock(UUID productId, int quantity, String poNumber, String actor) {
        inventoryRecordingFacade.recordPurchaseOrderReceipt(productId, quantity, poNumber, actor);
    }
}