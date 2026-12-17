package com.ecommerce.ordering.domain.model;

import java.util.EnumSet;
import java.util.Set;

public enum OrderStatus {
    PLACED,
    PROCESSING,
    QUALITY_CHECK,
    DISPATCHED,
    DELIVERED,
    CANCELLED,
    RETURNED;

    public boolean canTransitionTo(OrderStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return allowedTargets().contains(target);
    }

    public Set<OrderStatus> allowedTargets() {
        return switch (this) {
            case PLACED -> EnumSet.of(PROCESSING, CANCELLED);
            case PROCESSING -> EnumSet.of(QUALITY_CHECK, CANCELLED);
            case QUALITY_CHECK -> EnumSet.of(DISPATCHED, CANCELLED);
            case DISPATCHED -> EnumSet.of(DELIVERED, RETURNED);
            case DELIVERED -> EnumSet.of(RETURNED);
            case CANCELLED, RETURNED -> EnumSet.noneOf(OrderStatus.class);
        };
    }
}