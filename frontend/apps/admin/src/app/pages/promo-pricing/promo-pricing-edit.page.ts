import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminCatalogApiService,
  AdminProductDto,
  SaveProductPayload,
} from '../../services/admin-catalog-api.service';

@Component({
  selector: 'admin-promo-pricing-edit-page',
  imports: [FormsModule, RouterLink],
  templateUrl: './promo-pricing-edit.page.html',
  styleUrl: './promo-pricing-edit.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminPromoPricingEditPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly catalogApi = inject(AdminCatalogApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly product = signal<AdminProductDto | null>(null);
  readonly loading = signal<boolean>(true);
  readonly saving = signal<boolean>(false);
  readonly validationError = signal<string | null>(null);

  readonly originalPriceInput = signal<string>('');
  readonly promoPriceInput = signal<string>('');

  private currentId: string | null = null;
  private lastLoadedLocale: string | null = null;

  readonly parsedOriginalPrice = computed(() => {
    const val = Number.parseFloat(this.originalPriceInput());
    return Number.isNaN(val) ? 0 : val;
  });

  readonly parsedPromoPrice = computed<number | null>(() => {
    const raw = this.promoPriceInput().trim();
    if (!raw) {
      return null;
    }
    const val = Number.parseFloat(raw);
    return Number.isNaN(val) ? null : val;
  });

  readonly previewIsOnPromo = computed(() => {
    const promo = this.parsedPromoPrice();
    return promo !== null && promo > 0 && promo < this.parsedOriginalPrice();
  });

  constructor() {
    effect(() => {
      const loc = this.i18n.locale();
      if (this.lastLoadedLocale !== null && this.lastLoadedLocale !== loc && this.currentId) {
        this.lastLoadedLocale = loc;
        void this.loadProduct(this.currentId);
      }
    });
  }

  async ngOnInit(): Promise<void> {
    this.lastLoadedLocale = this.i18n.locale();
    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      await this.router.navigateByUrl('/promo-pricing');
      return;
    }
    this.currentId = id;
    await this.loadProduct(id);
  }

  async loadProduct(id: string): Promise<void> {
    this.loading.set(true);
    try {
      const p = await this.catalogApi.getProduct(id);
      this.product.set(p);
      this.originalPriceInput.set(String(p.originalPrice));
      this.promoPriceInput.set(p.promoPrice !== null ? String(p.promoPrice) : '');
    } finally {
      this.loading.set(false);
    }
  }

  async onSavePromo(): Promise<void> {
    const p = this.product();
    if (!p || this.saving()) {
      return;
    }
    this.validationError.set(null);

    const orig = this.parsedOriginalPrice();
    const promo = this.parsedPromoPrice();

    if (orig <= 0) {
      this.validationError.set(
        this.isAr() ? 'يجب أن يكون السعر الأصلي أكبر من صفر.' : 'Original price must be greater than zero.'
      );
      return;
    }

    if (promo !== null && (promo <= 0 || promo >= orig)) {
      this.validationError.set(
        this.isAr()
          ? 'يجب أن يكون سعر العرض أكبر من صفر وأقل من السعر الأصلي.'
          : 'Promo price must be greater than 0 and less than the original price.'
      );
      return;
    }

    await this.persistUpdate(p, orig, promo);
  }

  async onClearPromo(): Promise<void> {
    const p = this.product();
    if (!p || this.saving()) {
      return;
    }
    this.promoPriceInput.set('');
    await this.persistUpdate(p, this.parsedOriginalPrice() || p.originalPrice, null);
  }

  private async persistUpdate(
    p: AdminProductDto,
    originalPrice: number,
    promoPrice: number | null
  ): Promise<void> {
    this.saving.set(true);
    try {
      const payload: SaveProductPayload = {
        sku: p.sku,
        slug: p.slug,
        categoryId: p.categoryId,
        nameAr: p.nameAr,
        shortDescriptionAr: p.shortDescriptionAr,
        descriptionAr: p.descriptionAr,
        specificationsAr: p.specificationsAr,
        nameEn: p.nameEn,
        shortDescriptionEn: p.shortDescriptionEn,
        descriptionEn: p.descriptionEn,
        specificationsEn: p.specificationsEn,
        originalPrice,
        promoPrice,
        currencyCode: p.currencyCode,
        stockQuantity: p.stockQuantity,
        primaryImageUrl: p.primaryImageUrl,
        expectedVersion: p.version,
      };
      const updated = await this.catalogApi.updateProduct(p.id, payload);
      this.product.set(updated);
      this.toast.success(
        this.isAr() ? 'تم تحديث سعر العرض بنجاح' : 'Promotion price updated successfully'
      );
      await this.router.navigateByUrl('/promo-pricing');
    } finally {
      this.saving.set(false);
    }
  }
}