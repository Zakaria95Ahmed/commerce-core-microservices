import { isPlatformBrowser } from '@angular/common';
import { Injectable, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import { StorefrontProductDto } from './storefront-catalog-api.service';

export interface StorefrontCartItem {
  readonly productId: string;
  readonly slug: string;
  readonly sku: string;
  readonly name: string;
  readonly unitPrice: number;
  readonly currencyCode: string;
  readonly imageUrl: string | null;
  readonly quantity: number;
  readonly maxStock: number;
}

export interface AppliedCartCoupon {
  readonly code: string;
  readonly title: string | null;
  readonly discountAmount: number;
}

const CART_STORAGE_KEY = 'ecom_storefront_cart_v1';

@Injectable({ providedIn: 'root' })
export class StorefrontCartService {
  private readonly platformId = inject(PLATFORM_ID);
  private readonly _items = signal<readonly StorefrontCartItem[]>(this.loadInitialItems());
  private readonly _appliedCoupon = signal<AppliedCartCoupon | null>(null);

  readonly items = this._items.asReadonly();
  readonly appliedCoupon = this._appliedCoupon.asReadonly();
  readonly totalItems = computed(() =>
    this._items().reduce((sum, item) => sum + item.quantity, 0)
  );
  readonly subtotal = computed(() =>
    this._items().reduce((sum, item) => sum + item.unitPrice * item.quantity, 0)
  );
  readonly currencyCode = computed(() => this._items()[0]?.currencyCode ?? 'EGP');

  setAppliedCoupon(coupon: AppliedCartCoupon | null): void {
    this._appliedCoupon.set(coupon);
  }

  addProduct(product: StorefrontProductDto, quantity = 1): void {
    if (!product.inStock || quantity <= 0) {
      return;
    }
    const safeQty = Math.max(1, Math.floor(quantity));

    this._items.update((current) => {
      const existing = current.find((item) => item.productId === product.id);
      if (existing) {
        const nextQty = Math.min(product.stockQuantity, existing.quantity + safeQty);
        return current.map((item) =>
          item.productId === product.id
            ? { ...item, quantity: nextQty, unitPrice: product.effectivePrice, name: product.name }
            : item
        );
      }
      const nextItem: StorefrontCartItem = {
        productId: product.id,
        slug: product.slug,
        sku: product.sku,
        name: product.name,
        unitPrice: product.effectivePrice,
        currencyCode: product.currencyCode,
        imageUrl: product.primaryImageUrl,
        quantity: Math.min(product.stockQuantity, safeQty),
        maxStock: product.stockQuantity,
      };
      return [...current, nextItem];
    });
    this._appliedCoupon.set(null);
    this.persist();
  }

  updateQuantity(productId: string, quantity: number): void {
    if (quantity <= 0) {
      this.removeItem(productId);
      return;
    }
    this._items.update((current) =>
      current.map((item) =>
        item.productId === productId
          ? { ...item, quantity: Math.min(item.maxStock, Math.floor(quantity)) }
          : item
      )
    );
    this._appliedCoupon.set(null);
    this.persist();
  }

  removeItem(productId: string): void {
    this._items.update((current) => current.filter((item) => item.productId !== productId));
    this._appliedCoupon.set(null);
    this.persist();
  }

  clear(): void {
    this._items.set([]);
    this._appliedCoupon.set(null);
    this.persist();
  }

  private loadInitialItems(): readonly StorefrontCartItem[] {
    if (!isPlatformBrowser(this.platformId)) {
      return [];
    }
    try {
      const raw = localStorage.getItem(CART_STORAGE_KEY);
      if (!raw) {
        return [];
      }
      const parsed = JSON.parse(raw) as unknown;
      return Array.isArray(parsed) ? (parsed as StorefrontCartItem[]) : [];
    } catch {
      return [];
    }
  }

  private persist(): void {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }
    try {
      localStorage.setItem(CART_STORAGE_KEY, JSON.stringify(this._items()));
    } catch {
      // ignore storage quota errors
    }
  }
}