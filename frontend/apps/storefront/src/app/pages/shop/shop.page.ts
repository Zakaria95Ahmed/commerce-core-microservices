import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, effect, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import { Subscription } from 'rxjs';
import { StorefrontCartService } from '../../services/storefront-cart.service';
import {
  StorefrontCatalogApiService,
  StorefrontCategoryDto,
  StorefrontProductDto,
} from '../../services/storefront-catalog-api.service';
import { StorefrontConfigService } from '../../services/storefront-config.service';
import { StorefrontSeoService } from '../../services/storefront-seo.service';
import { StorefrontWishlistService } from '../../services/storefront-wishlist.service';

@Component({
  selector: 'storefront-shop-page',
  imports: [RouterLink],
  templateUrl: './shop.page.html',
  styleUrl: './shop.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontShopPageComponent implements OnInit, OnDestroy {
  readonly i18n = inject(I18nService);
  readonly catalogApi = inject(StorefrontCatalogApiService);
  readonly config = inject(StorefrontConfigService);
  readonly wishlist = inject(StorefrontWishlistService);
  private readonly cart = inject(StorefrontCartService);
  private readonly toast = inject(ToastNotificationService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly seo = inject(StorefrontSeoService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly products = signal<readonly StorefrontProductDto[]>([]);
  readonly categories = signal<readonly StorefrontCategoryDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly totalElements = signal<number>(0);
  readonly totalPages = signal<number>(1);
  readonly currentPage = signal<number>(0);

  readonly searchQuery = signal<string>('');
  readonly selectedCategory = signal<string>('');
  readonly onPromoOnly = signal<boolean>(false);
  readonly minPrice = signal<string>('');
  readonly maxPrice = signal<string>('');
  readonly sortBy = signal<'default' | 'priceAsc' | 'priceDesc'>('default');
  readonly viewMode = signal<'grid' | 'list'>('grid');

  private lastLoadedLocale: string | null = null;
  private querySub: Subscription | null = null;

  readonly displayedProducts = computed<readonly StorefrontProductDto[]>(() => {
    const min = this.minPrice().trim() ? Number.parseFloat(this.minPrice()) : null;
    const max = this.maxPrice().trim() ? Number.parseFloat(this.maxPrice()) : null;
    let list = [...this.products()];
    if (min !== null && !Number.isNaN(min)) {
      list = list.filter((p) => p.effectivePrice >= min);
    }
    if (max !== null && !Number.isNaN(max)) {
      list = list.filter((p) => p.effectivePrice <= max);
    }
    if (this.sortBy() === 'priceAsc') {
      list.sort((a, b) => a.effectivePrice - b.effectivePrice);
    } else if (this.sortBy() === 'priceDesc') {
      list.sort((a, b) => b.effectivePrice - a.effectivePrice);
    }
    return list;
  });

  readonly pageNumbers = computed(() =>
    Array.from({ length: Math.max(1, this.totalPages()) }, (_, idx) => idx)
  );

  constructor() {
    effect(() => {
      const loc = this.i18n.locale();
      if (this.lastLoadedLocale !== null && this.lastLoadedLocale !== loc) {
        this.lastLoadedLocale = loc;
        void this.reloadLocaleData();
      }
    });
  }

  async ngOnInit(): Promise<void> {
    this.lastLoadedLocale = this.i18n.locale();
    this.categories.set(await this.catalogApi.listCategories().catch(() => []));
    this.querySub = this.route.queryParamMap.subscribe((params) => {
      this.searchQuery.set(params.get('q') ?? '');
      this.selectedCategory.set(params.get('category') ?? '');
      this.onPromoOnly.set(params.get('onPromo') === 'true');
      this.currentPage.set(0);

      this.seo.setPageMeta(
        this.onPromoOnly()
          ? (this.isAr() ? 'عروض هذا الأسبوع' : 'Promo this week')
          : (this.isAr() ? 'المنتجات — المتجر' : 'Products — Shop'),
        this.isAr() ? 'تصفح جميع المنتجات والعروض.' : 'Browse all products and promotions.'
      );
      void this.loadProducts();
    });
  }

  ngOnDestroy(): void {
    this.querySub?.unsubscribe();
  }

  private async reloadLocaleData(): Promise<void> {
    this.categories.set(await this.catalogApi.listCategories().catch(() => []));
    await this.loadProducts();
  }

  async loadProducts(): Promise<void> {
    this.loading.set(true);
    try {
      const page = await this.catalogApi.searchProducts({
        q: this.searchQuery() || undefined,
        category: this.selectedCategory() || undefined,
        onPromo: this.onPromoOnly() ? true : undefined,
        page: this.currentPage(),
        size: 12,
      });
      this.products.set(page.items);
      this.totalElements.set(page.totalElements);
      this.totalPages.set(page.totalPages);
    } finally {
      this.loading.set(false);
    }
  }

  async selectCategory(slug: string): Promise<void> {
    await this.router.navigate(['/shop'], {
      queryParams: {
        q: this.searchQuery() || null,
        category: slug || null,
        onPromo: this.onPromoOnly() ? 'true' : null,
      },
    });
  }

  async goToPage(pageIdx: number): Promise<void> {
    if (pageIdx < 0 || pageIdx >= this.totalPages()) { return; }
    this.currentPage.set(pageIdx);
    await this.loadProducts();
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