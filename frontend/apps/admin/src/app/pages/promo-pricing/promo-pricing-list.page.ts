import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import {
  AdminCatalogApiService,
  AdminProductDto,
} from '../../services/admin-catalog-api.service';

@Component({
  selector: 'admin-promo-pricing-list-page',
  imports: [RouterLink],
  templateUrl: './promo-pricing-list.page.html',
  styleUrl: './promo-pricing-list.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminPromoPricingListPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  readonly catalogApi = inject(AdminCatalogApiService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly products = signal<readonly AdminProductDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly searchTerm = signal<string>('');
  readonly promoOnlyFilter = signal<boolean>(false);
  private lastLoadedLocale: string | null = null;

  readonly filteredProducts = computed<readonly AdminProductDto[]>(() => {
    const q = this.searchTerm().trim().toLowerCase();
    const onlyPromo = this.promoOnlyFilter();
    return this.products().filter((p) => {
      if (onlyPromo && !p.onPromo) {
        return false;
      }
      if (!q) {
        return true;
      }
      return (
        p.name.toLowerCase().includes(q) ||
        p.nameAr.toLowerCase().includes(q) ||
        (p.nameEn ?? '').toLowerCase().includes(q) ||
        p.sku.toLowerCase().includes(q)
      );
    });
  });

  constructor() {
    effect(() => {
      const loc = this.i18n.locale();
      if (this.lastLoadedLocale !== null && this.lastLoadedLocale !== loc) {
        this.lastLoadedLocale = loc;
        void this.loadProducts();
      }
    });
  }

  async ngOnInit(): Promise<void> {
    this.lastLoadedLocale = this.i18n.locale();
    await this.loadProducts();
  }

  async loadProducts(): Promise<void> {
    this.loading.set(true);
    try {
      const page = await this.catalogApi.listProducts({ size: 100 });
      this.products.set(page.items);
    } finally {
      this.loading.set(false);
    }
  }

  onSearchInput(event: Event): void {
    this.searchTerm.set((event.target as HTMLInputElement).value);
  }
}