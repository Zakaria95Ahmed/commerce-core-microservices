package com.ecommerce.erp.domain.model;

import java.util.EnumSet;
import java.util.Set;

public enum PurchaseOrderStatus {
    DRAFT,
    ORDERED,
    RECEIVED,
    CANCELLED;

    public boolean canTransitionTo(PurchaseOrderStatus target) {
        return target != null && allowedTargets().contains(target);
    }

    public Set<PurchaseOrderStatus> allowedTargets() {
        return switch (this) {
            case DRAFT -> EnumSet.of(ORDERED, CANCELLED);
            case ORDERED -> EnumSet.of(RECEIVED, CANCELLED);
            case RECEIVED, CANCELLED -> EnumSet.noneOf(PurchaseOrderStatus.class);
        };
    }
}