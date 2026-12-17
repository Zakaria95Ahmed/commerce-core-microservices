package com.ecommerce.catalog.domain.model;

/**
 * Homepage merchandising flags with server-enforced maximum counts per Technical Specification v2.1.
 */
public enum ProductFlagType {
    BEST_DEAL(1),
    AD_ONE(1),
    FEATURED(3),
    TRENDING(8);

    private final int maxAllowed;

    ProductFlagType(int maxAllowed) {
        this.maxAllowed = maxAllowed;
    }

    public int maxAllowed() {
        return maxAllowed;
    }
}