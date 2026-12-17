package com.ecommerce.erp.api;

import java.util.UUID;

public interface ErpInventoryPort {

    void receiveProductStock(UUID productId, int quantity, String poNumber, String actor);
}