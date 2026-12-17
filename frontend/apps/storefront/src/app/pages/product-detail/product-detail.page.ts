import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, effect, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import { Subscription } from 'rxjs';
import { StorefrontCartService } from '../../services/storefront-cart.service';
import {
  StorefrontCatalogApiService,
  StorefrontProductDto,
} from '../../services/storefront-catalog-api.service';
import { StorefrontConfigService } from '../../services/storefront-config.service';
import { StorefrontSeoService } from '../../services/storefront-seo.service';
import { StorefrontWishlistService } from '../../services/storefront-wishlist.service';

export interface ResolvedGalleryItem {
  readonly url: string;
  readonly mediaKind: 'IMAGE' | 'VIDEO' | 'AUDIO';
}

@Component({
  selector: 'storefront-product-detail-page',
  imports: [RouterLink],
  templateUrl: './product-detail.page.html',
  styleUrl: './product-detail.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontProductDetailPageComponent implements OnInit, OnDestroy {
  readonly i18n = inject(I18nService);
  readonly catalogApi = inject(StorefrontCatalogApiService);
  readonly config = inject(StorefrontConfigService);
  readonly wishlist = inject(StorefrontWishlistService);
  private readonly cart = inject(StorefrontCartService);
  private readonly toast = inject(ToastNotificationService);
  private readonly route = inject(ActivatedRoute);
  private readonly seo = inject(StorefrontSeoService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly product = signal<StorefrontProductDto | null>(null);
  readonly loading = signal<boolean>(true);
  readonly error = signal<string | null>(null);
  readonly infoOpen = signal<boolean>(true);
  readonly shippingOpen = signal<boolean>(false);
  readonly selectedMediaIndex = signal<number>(0);

  readonly galleryItems = computed<readonly ResolvedGalleryItem[]>(() => {
    const p = this.product();
    if (!p) return [];
    const items: ResolvedGalleryItem[] = [];
    const seen = new Set<string>();

    const pushMedia = (rawUrl: string | null | undefined, explicitKind?: string) => {
      const resolved = this.catalogApi.resolveMediaUrl(rawUrl);
      if (!resolved || seen.has(resolved)) return;
      seen.add(resolved);
      items.push({ url: resolved, mediaKind: this.inferMediaKind(explicitKind, resolved) });
    };

    pushMedia(p.primaryImageUrl);
    for (const m of p.mediaGallery ?? []) {
      pushMedia(m.url, m.mediaKind);
    }
    return items;
  });

  readonly selectedMedia = computed<ResolvedGalleryItem | null>(() => {
    const list = this.galleryItems();
    if (list.length === 0) return null;
    const idx = Math.max(0, Math.min(this.selectedMediaIndex(), list.length - 1));
    return list[idx];
  });

  private currentSlug: string | null = null;
  private lastLoadedLocale: string | null = null;
  private paramSub: Subscription | null = null;

  constructor() {
    effect(() => {
      const loc = this.i18n.locale();
      if (this.lastLoadedLocale !== null && this.lastLoadedLocale !== loc && this.currentSlug) {
        this.lastLoadedLocale = loc;
        void this.loadProduct(this.currentSlug);
      }
    });
  }

  ngOnInit(): void {
    this.lastLoadedLocale = this.i18n.locale();
    this.paramSub = this.route.paramMap.subscribe((params) => {
      const slug = params.get('slug');
      if (slug) {
        this.currentSlug = slug;
        void this.loadProduct(slug);
      }
    });
  }

  ngOnDestroy(): void {
    this.paramSub?.unsubscribe();
  }

  async loadProduct(slug: string): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    this.selectedMediaIndex.set(0);
    try {
      const detail = await this.catalogApi.getProductBySlug(slug);
      this.product.set(detail);
      const resolvedImage = this.catalogApi.resolveMediaUrl(detail.primaryImageUrl);
      this.seo.setProductSeo(detail, this.config.storeBrandName(), resolvedImage);
    } catch {
      this.error.set(this.i18n.translateError('PRODUCT_NOT_FOUND'));
    } finally {
      this.loading.set(false);
    }
  }

  selectMedia(index: number): void {
    const total = this.galleryItems().length;
    if (index >= 0 && index < total) {
      this.selectedMediaIndex.set(index);
    }
  }

  prevMedia(): void {
    const total = this.galleryItems().length;
    if (total > 1) {
      this.selectedMediaIndex.update((i) => (i - 1 + total) % total);
    }
  }

  nextMedia(): void {
    const total = this.galleryItems().length;
    if (total > 1) {
      this.selectedMediaIndex.update((i) => (i + 1) % total);
    }
  }

  async toggleWishlist(): Promise<void> {
    const p = this.product();
    if (!p) { return; }
    const added = await this.wishlist.toggle(p);
    this.toast.success(
      added
        ? (this.isAr() ? `تمت إضافة "${p.name}" إلى المفضلة` : `Added "${p.name}" to wishlist`)
        : (this.isAr() ? `تمت إزالة "${p.name}" من المفضلة` : `Removed "${p.name}" from wishlist`)
    );
  }

  addToCart(): void {
    const p = this.product();
    if (!p || !p.inStock) { return; }
    this.cart.addProduct(p, 1);
    this.toast.success(
      this.isAr() ? `تمت إضافة "${p.name}" إلى السلة` : `Added "${p.name}" to cart`
    );
  }

  private inferMediaKind(explicit: string | undefined, url: string): 'IMAGE' | 'VIDEO' | 'AUDIO' {
    const up = (explicit ?? '').toUpperCase();
    if (up === 'VIDEO' || up === 'AUDIO' || up === 'IMAGE') return up;
    const lower = url.toLowerCase();
    if (lower.endsWith('.mp4') || lower.endsWith('.webm') || lower.endsWith('.mov')) return 'VIDEO';
    if (lower.endsWith('.mp3') || lower.endsWith('.wav') || lower.endsWith('.ogg') || lower.endsWith('.m4a') || lower.endsWith('.aac')) return 'AUDIO';
    return 'IMAGE';
  }
}