package com.ecommerce.ordering.api;

public interface OrderHardDeleteHook {

    void onOrderHardDeleted(String orderId, String orderNumber);
}