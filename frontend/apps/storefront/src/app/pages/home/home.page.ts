import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import { StorefrontCartService } from '../../services/storefront-cart.service';
import {
  StorefrontCatalogApiService,
  StorefrontHomepageDto,
  StorefrontProductDto,
} from '../../services/storefront-catalog-api.service';
import { StorefrontConfigService } from '../../services/storefront-config.service';
import { StorefrontSeoService } from '../../services/storefront-seo.service';
import { StorefrontWishlistService } from '../../services/storefront-wishlist.service';

@Component({
  selector: 'storefront-home-page',
  imports: [RouterLink],
  templateUrl: './home.page.html',
  styleUrl: './home.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontHomePageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly catalogApi = inject(StorefrontCatalogApiService);
  readonly config = inject(StorefrontConfigService);
  readonly wishlist = inject(StorefrontWishlistService);
  private readonly cart = inject(StorefrontCartService);
  private readonly toast = inject(ToastNotificationService);
  private readonly seo = inject(StorefrontSeoService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly homepage = signal<StorefrontHomepageDto | null>(null);
  readonly loading = signal<boolean>(true);
  readonly error = signal<string | null>(null);
  readonly activeSlideIndex = signal<number>(0);

  private lastLoadedLocale: string | null = null;

  readonly slides = computed<readonly StorefrontProductDto[]>(() => {
    const h = this.homepage();
    if (!h) { return []; }
    const list: StorefrontProductDto[] = [];
    if (h.adOne) { list.push(h.adOne); }
    for (const p of h.featured) {
      if (!list.some((x) => x.id === p.id)) { list.push(p); }
    }
    if (list.length === 0 && h.bestDeal) { list.push(h.bestDeal); }
    return list;
  });

  readonly activeSlide = computed<StorefrontProductDto | null>(() => {
    const list = this.slides();
    if (list.length === 0) { return null; }
    return list[this.activeSlideIndex() % list.length];
  });

  constructor() {
    effect(() => {
      const loc = this.i18n.locale();
      if (this.lastLoadedLocale !== null && this.lastLoadedLocale !== loc) {
        this.lastLoadedLocale = loc;
        this.updateSeo();
        void this.loadHomepage();
      }
    });
  }

  async ngOnInit(): Promise<void> {
    this.lastLoadedLocale = this.i18n.locale();
    this.updateSeo();
    await this.loadHomepage();
  }

  private updateSeo(): void {
    this.seo.setPageMeta(
      this.isAr() ? 'الرئيسية — المتجر الإلكتروني' : 'Home — Smart Tech Store',
      this.isAr()
        ? 'تسوق أحدث الأجهزة الإلكترونية والعروض الأسبوعية الحصرية.'
        : 'Shop latest electronics and weekly exclusive promotions.'
    );
  }

  async loadHomepage(): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    try {
      const data = await this.catalogApi.getHomepage();
      this.homepage.set(data);
    } catch {
      this.error.set(this.i18n.translateError('NETWORK_ERROR'));
    } finally {
      this.loading.set(false);
    }
  }

  nextSlide(): void {
    const total = this.slides().length;
    if (total > 1) {
      this.activeSlideIndex.update((i) => (i + 1) % total);
    }
  }

  prevSlide(): void {
    const total = this.slides().length;
    if (total > 1) {
      this.activeSlideIndex.update((i) => (i - 1 + total) % total);
    }
  }

  async toggleWishlist(product: StorefrontProductDto): Promise<void> {
    const added = await this.wishlist.toggle(product);
    this.toast.success(
      added
        ? (this.isAr() ? `تمت إضافة "${product.name}" إلى المفضلة` : `Added "${product.name}" to wishlist`)
        : (this.isAr() ? `تمت إزالة "${product.name}" من المفضلة` : `Removed "${product.name}" from wishlist`)
    );
  }

  addToCart(product: StorefrontProductDto): void {
    this.cart.addProduct(product, 1);
    this.toast.success(
      this.isAr() ? `تمت إضافة "${product.name}" إلى السلة` : `Added "${product.name}" to cart`
    );
  }
}