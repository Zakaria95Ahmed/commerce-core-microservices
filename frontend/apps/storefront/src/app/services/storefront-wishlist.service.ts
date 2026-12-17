import { isPlatformBrowser } from '@angular/common';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, PLATFORM_ID, computed, effect, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { resolveApiBaseUrl } from '@frontend/platform-http';
import { firstValueFrom } from 'rxjs';
import { StorefrontProductDto } from './storefront-catalog-api.service';

export interface StorefrontWishlistItemDto {
  readonly id: string;
  readonly productId: string;
  readonly sku: string;
  readonly slug: string;
  readonly name: string;
  readonly originalPrice: number;
  readonly promoPrice: number | null;
  readonly effectivePrice: number;
  readonly currencyCode: string;
  readonly onPromo: boolean;
  readonly inStock: boolean;
  readonly stockQuantity: number;
  readonly primaryImageUrl: string | null;
  readonly addedAt: string;
}

const GUEST_WISHLIST_KEY = 'ecom_storefront_wishlist_v1';
const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class StorefrontWishlistService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthStateService);
  private readonly i18n = inject(I18nService);
  private readonly platformId = inject(PLATFORM_ID);

  readonly items = signal<readonly StorefrontWishlistItemDto[]>(this.loadGuestItems());
  readonly loading = signal<boolean>(false);

  readonly productIds = computed<ReadonlySet<string>>(
    () => new Set(this.items().map((item) => item.productId))
  );

  readonly count = computed<number>(() => this.items().length);

  private lastSyncedAuth = false;
  private lastLocale: string | null = null;

  constructor() {
    effect(() => {
      const authenticated = this.auth.isAuthenticated();
      const loc = this.i18n.locale();

      if (!isPlatformBrowser(this.platformId)) {
        return;
      }

      if (authenticated && !this.lastSyncedAuth) {
        this.lastSyncedAuth = true;
        this.lastLocale = loc;
        void this.syncAndLoadFromServer();
      } else if (!authenticated && this.lastSyncedAuth) {
        this.lastSyncedAuth = false;
        this.lastLocale = loc;
        this.items.set(this.loadGuestItems());
      } else if (authenticated && this.lastLocale !== null && this.lastLocale !== loc) {
        this.lastLocale = loc;
        void this.loadFromServer();
      }
    });
  }

  isWishlisted(productId: string): boolean {
    return this.productIds().has(productId);
  }

  async refresh(): Promise<void> {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }
    if (this.auth.isAuthenticated()) {
      await this.syncAndLoadFromServer();
    } else {
      this.items.set(this.loadGuestItems());
    }
  }

  async toggle(product: StorefrontProductDto): Promise<boolean> {
    if (this.isWishlisted(product.id)) {
      await this.remove(product.id);
      return false;
    }
    await this.add(product);
    return true;
  }

  async add(product: StorefrontProductDto): Promise<void> {
    if (this.isWishlisted(product.id)) {
      return;
    }

    const optimistic: StorefrontWishlistItemDto = {
      id: `local-${product.id}`,
      productId: product.id,
      sku: product.sku,
      slug: product.slug,
      name: product.name,
      originalPrice: product.originalPrice,
      promoPrice: product.promoPrice,
      effectivePrice: product.effectivePrice,
      currencyCode: product.currencyCode,
      onPromo: product.onPromo,
      inStock: product.inStock,
      stockQuantity: product.stockQuantity,
      primaryImageUrl: product.primaryImageUrl,
      addedAt: new Date().toISOString(),
    };

    this.items.update((list) => [optimistic, ...list.filter((i) => i.productId !== product.id)]);

    if (!this.auth.isAuthenticated()) {
      this.persistGuestItems(this.items());
      return;
    }

    try {
      const saved = await firstValueFrom(
        this.http.post<StorefrontWishlistItemDto>(
          `${API_BASE}/api/v1/customer/wishlist/${encodeURIComponent(product.id)}`,
          {},
          { headers: this.localeHeaders() }
        )
      );
      this.items.update((list) => [saved, ...list.filter((i) => i.productId !== product.id)]);
    } catch {
      // Roll back optimistic state on server failure
      this.items.update((list) => list.filter((i) => i.productId !== product.id));
    }
  }

  async remove(productId: string): Promise<void> {
    const previous = this.items();
    this.items.update((list) => list.filter((i) => i.productId !== productId));

    if (!this.auth.isAuthenticated()) {
      this.persistGuestItems(this.items());
      return;
    }

    try {
      await firstValueFrom(
        this.http.delete<void>(
          `${API_BASE}/api/v1/customer/wishlist/${encodeURIComponent(productId)}`
        )
      );
    } catch {
      this.items.set(previous);
    }
  }

  private async syncAndLoadFromServer(): Promise<void> {
    this.loading.set(true);
    try {
      const guestItems = this.loadGuestItems();
      if (guestItems.length > 0) {
        const synced = await firstValueFrom(
          this.http.post<readonly StorefrontWishlistItemDto[]>(
            `${API_BASE}/api/v1/customer/wishlist/sync`,
            { productIds: guestItems.map((g) => g.productId) },
            { headers: this.localeHeaders() }
          )
        );
        this.clearGuestItems();
        this.items.set(synced);
      } else {
        const remote = await firstValueFrom(
          this.http.get<readonly StorefrontWishlistItemDto[]>(
            `${API_BASE}/api/v1/customer/wishlist`,
            { headers: this.localeHeaders() }
          )
        );
        this.items.set(remote);
      }
    } catch {
      // Keep current items silently if offline
    } finally {
      this.loading.set(false);
    }
  }

  private async loadFromServer(): Promise<void> {
    this.loading.set(true);
    try {
      const remote = await firstValueFrom(
        this.http.get<readonly StorefrontWishlistItemDto[]>(
          `${API_BASE}/api/v1/customer/wishlist`,
          { headers: this.localeHeaders() }
        )
      );
      this.items.set(remote);
    } catch {
      // Ignore transient errors
    } finally {
      this.loading.set(false);
    }
  }

  private localeHeaders(): HttpHeaders {
    return new HttpHeaders({ 'Accept-Language': this.i18n.locale() });
  }

  private loadGuestItems(): readonly StorefrontWishlistItemDto[] {
    if (!isPlatformBrowser(this.platformId)) {
      return [];
    }
    try {
      const raw = localStorage.getItem(GUEST_WISHLIST_KEY);
      if (!raw) return [];
      const parsed = JSON.parse(raw);
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  }

  private persistGuestItems(items: readonly StorefrontWishlistItemDto[]): void {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }
    try {
      localStorage.setItem(GUEST_WISHLIST_KEY, JSON.stringify(items));
    } catch {
      // Ignore storage quota errors
    }
  }

  private clearGuestItems(): void {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }
    try {
      localStorage.removeItem(GUEST_WISHLIST_KEY);
    } catch {
      // Ignore storage errors
    }
  }
}