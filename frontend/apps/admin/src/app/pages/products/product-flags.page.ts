import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { MediaUploadValidationError } from '@frontend/platform-http';
import {
  ExportTableDocument,
  ToastNotificationService,
  exportTableToCsv,
  exportTableToDocx,
  exportTableToPdf,
  exportTableToXlsx,
} from '@frontend/ui';
import {
  AdminCatalogApiService,
  AdminHeroSliderDto,
  AdminProductDto,
  ProductFlagsDto,
} from '../../services/admin-catalog-api.service';

export type ProductFlagKey = keyof ProductFlagsDto;

@Component({
  selector: 'admin-product-flags-page',
  imports: [RouterLink],
  templateUrl: './product-flags.page.html',
  styleUrl: './product-flags.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminProductFlagsPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  readonly catalogApi = inject(AdminCatalogApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly canManageFlags = computed(
    () =>
      this.auth.hasPermission('product:flag:manage') ||
      this.auth.hasPermission('product:flags:manage') ||
      this.auth.hasPermission('product:update')
  );

  readonly products = signal<readonly AdminProductDto[]>([]);
  readonly sliders = signal<readonly AdminHeroSliderDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly busyKey = signal<string | null>(null);
  readonly searchTerm = signal<string>('');
  private lastLoadedLocale: string | null = null;

  // Hero Slider Editor State
  readonly sliderFormOpen = signal<boolean>(false);
  readonly editingSliderId = signal<string | null>(null);
  readonly savingSlider = signal<boolean>(false);
  readonly uploadingSliderImage = signal<boolean>(false);
  readonly sBadgeAr = signal('وصل حديثًا!');
  readonly sBadgeEn = signal('Just arrived!');
  readonly sTitleAr = signal('');
  readonly sTitleEn = signal('');
  readonly sSubtitleAr = signal('');
  readonly sSubtitleEn = signal('');
  readonly sCtaLabelAr = signal('تسوق الآن');
  readonly sCtaLabelEn = signal('Shop Now');
  readonly sCtaUrl = signal('/shop');
  readonly sImageUrl = signal('');
  readonly sBgColor = signal('#3aafd2');
  readonly sSortOrder = signal<number>(1);
  readonly sActive = signal<boolean>(true);

  readonly presetColors = [
    { hex: '#3aafd2', labelAr: 'أزرق سماوي', labelEn: 'Sky Blue' },
    { hex: '#1e293b', labelAr: 'كحلي داكن', labelEn: 'Dark Navy' },
    { hex: '#5254e8', labelAr: 'بنفسجي تقني', labelEn: 'Indigo' },
    { hex: '#0d9488', labelAr: 'أخضر زمردي', labelEn: 'Emerald' },
    { hex: '#e11d48', labelAr: 'أحمر عروض', labelEn: 'Promo Crimson' },
  ] as const;

  readonly filteredProducts = computed<readonly AdminProductDto[]>(() => {
    const q = this.searchTerm().trim().toLowerCase();
    if (!q) {
      return this.products();
    }
    return this.products().filter(
      (p) =>
        p.name.toLowerCase().includes(q) ||
        p.nameAr.toLowerCase().includes(q) ||
        (p.nameEn ?? '').toLowerCase().includes(q) ||
        p.sku.toLowerCase().includes(q) ||
        p.categoryName.toLowerCase().includes(q)
    );
  });

  readonly flagCounts = computed(() => {
    const list = this.products();
    return {
      bestDeal: list.filter((p) => p.flags.bestDeal).length,
      adOne: list.filter((p) => p.flags.adOne).length,
      featured: list.filter((p) => p.flags.featured).length,
      trending: list.filter((p) => p.flags.trending).length,
    };
  });

  constructor() {
    effect(() => {
      const loc = this.i18n.locale();
      if (this.lastLoadedLocale !== null && this.lastLoadedLocale !== loc) {
        this.lastLoadedLocale = loc;
        void this.loadAll();
      }
    });
  }

  async ngOnInit(): Promise<void> {
    this.lastLoadedLocale = this.i18n.locale();
    await this.loadAll();
  }

  async loadAll(): Promise<void> {
    this.loading.set(true);
    void this.loadSliders();
    try {
      const page = await this.catalogApi.listProducts({ size: 100 });
      this.products.set(page.items);
    } finally {
      this.loading.set(false);
    }
  }

  async loadSliders(): Promise<void> {
    try {
      this.sliders.set(await this.catalogApi.listSliders());
    } catch {
      this.sliders.set([]);
    }
  }

  openNewSliderForm(): void {
    this.editingSliderId.set(null);
    this.sBadgeAr.set('وصل حديثًا!');
    this.sBadgeEn.set('Just arrived!');
    this.sTitleAr.set('');
    this.sTitleEn.set('');
    this.sSubtitleAr.set('');
    this.sSubtitleEn.set('');
    this.sCtaLabelAr.set('تسوق الآن');
    this.sCtaLabelEn.set('Shop Now');
    this.sCtaUrl.set('/shop');
    this.sImageUrl.set('');
    this.sBgColor.set('#3aafd2');
    this.sSortOrder.set(this.sliders().length + 1);
    this.sActive.set(true);
    this.sliderFormOpen.set(true);
  }

  editSlider(s: AdminHeroSliderDto): void {
    this.editingSliderId.set(s.id);
    this.sBadgeAr.set(s.badgeAr ?? '');
    this.sBadgeEn.set(s.badgeEn ?? '');
    this.sTitleAr.set(s.titleAr);
    this.sTitleEn.set(s.titleEn ?? '');
    this.sSubtitleAr.set(s.subtitleAr ?? '');
    this.sSubtitleEn.set(s.subtitleEn ?? '');
    this.sCtaLabelAr.set(s.ctaLabelAr ?? 'تسوق الآن');
    this.sCtaLabelEn.set(s.ctaLabelEn ?? 'Shop Now');
    this.sCtaUrl.set(s.ctaUrl ?? '/shop');
    this.sImageUrl.set(s.imageUrl ?? '');
    this.sBgColor.set(s.backgroundColor ?? '#3aafd2');
    this.sSortOrder.set(s.sortOrder);
    this.sActive.set(s.active);
    this.sliderFormOpen.set(true);
  }

  closeSliderForm(): void {
    this.sliderFormOpen.set(false);
    this.editingSliderId.set(null);
  }

  prefillSliderFromProduct(productId: string): void {
    const p = this.products().find((x) => x.id === productId);
    if (!p) return;
    this.sTitleAr.set(p.nameAr);
    this.sTitleEn.set(p.nameEn ?? p.nameAr);
    this.sSubtitleAr.set(p.shortDescriptionAr ?? p.descriptionAr ?? '');
    this.sSubtitleEn.set(p.shortDescriptionEn ?? p.descriptionEn ?? '');
    this.sCtaUrl.set(`/products/${p.slug}`);
    if (p.primaryImageUrl) {
      this.sImageUrl.set(p.primaryImageUrl);
    }
  }

  onSliderImageInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;

    this.uploadingSliderImage.set(true);
    this.catalogApi.uploadProductImage(file).subscribe({
      next: (evt) => {
        if (evt.status === 'done' && evt.body) {
          this.sImageUrl.set(evt.body.publicUrl);
          this.uploadingSliderImage.set(false);
          this.toast.success(this.isAr() ? 'تم رفع صورة السلايدر بنجاح' : 'Slider image uploaded');
        }
      },
      error: (err: unknown) => {
        this.uploadingSliderImage.set(false);
        if (err instanceof MediaUploadValidationError) {
          this.toast.error(err.message);
        } else if (!(err instanceof HttpErrorResponse)) {
          this.toast.error(this.i18n.translateError('VALIDATION_FAILED'));
        }
      },
    });
  }

  async saveSlider(event: Event): Promise<void> {
    event.preventDefault();
    if (this.savingSlider() || !this.sTitleAr().trim()) return;

    this.savingSlider.set(true);
    try {
      const payload = {
        badgeAr: this.sBadgeAr().trim() || null,
        badgeEn: this.sBadgeEn().trim() || null,
        titleAr: this.sTitleAr().trim(),
        titleEn: this.sTitleEn().trim() || null,
        subtitleAr: this.sSubtitleAr().trim() || null,
        subtitleEn: this.sSubtitleEn().trim() || null,
        ctaLabelAr: this.sCtaLabelAr().trim() || null,
        ctaLabelEn: this.sCtaLabelEn().trim() || null,
        ctaUrl: this.sCtaUrl().trim() || '/shop',
        imageUrl: this.sImageUrl().trim() || null,
        backgroundColor: this.sBgColor().trim() || '#3aafd2',
        sortOrder: Number(this.sSortOrder()) || 0,
        active: this.sActive(),
      };

      const id = this.editingSliderId();
      if (id) {
        await this.catalogApi.updateSlider(id, payload);
        this.toast.success(this.isAr() ? 'تم تحديث شريحة السلايدر بنجاح' : 'Hero slide updated');
      } else {
        await this.catalogApi.createSlider(payload);
        this.toast.success(this.isAr() ? 'تمت إضافة شريحة السلايدر بنجاح' : 'Hero slide added');
      }
      this.closeSliderForm();
      this.sliders.set(await this.catalogApi.listSliders());
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.savingSlider.set(false);
    }
  }

  async toggleSliderActive(s: AdminHeroSliderDto): Promise<void> {
    const updated = await this.catalogApi.updateSliderStatus(s.id, !s.active);
    this.sliders.update((list) => list.map((item) => (item.id === updated.id ? updated : item)));
    this.toast.success(this.isAr() ? 'تم تحديث حالة الشريحة' : 'Slide status updated');
  }

  async deleteSlider(s: AdminHeroSliderDto): Promise<void> {
    await this.catalogApi.deleteSlider(s.id);
    this.sliders.update((list) => list.filter((item) => item.id !== s.id));
    this.toast.success(this.isAr() ? 'تم حذف شريحة السلايدر' : 'Hero slide deleted');
  }

  async onToggleFlag(product: AdminProductDto, flagKey: ProductFlagKey): Promise<void> {
    const lockKey = `${product.id}:${flagKey}`;
    if (this.busyKey() === lockKey) {
      return;
    }

    const nextFlags: ProductFlagsDto = {
      ...product.flags,
      [flagKey]: !product.flags[flagKey],
    };

    this.busyKey.set(lockKey);
    try {
      const updated = await this.catalogApi.updateFlags(product.id, nextFlags);
      this.products.update((list) => list.map((item) => (item.id === updated.id ? updated : item)));
      this.toast.success(
        this.isAr() ? 'تم تحديث أعلام الصفحة الرئيسية بنجاح' : 'Homepage flags updated successfully'
      );
    } catch (err: unknown) {
      const apiCode =
        err instanceof HttpErrorResponse
          ? ((err.error as { code?: string } | null)?.code ?? 'PRODUCT_FLAG_LIMIT_REACHED')
          : 'PRODUCT_FLAG_LIMIT_REACHED';
      this.toast.error(this.i18n.translateError(apiCode));
    } finally {
      this.busyKey.set(null);
    }
  }

  private buildExportDoc(): ExportTableDocument {
    const ar = this.isAr();
    const dateStamp = new Date().toISOString().slice(0, 10);
    return {
      fileName: `products-flags-${dateStamp}`,
      title: ar ? 'تقرير منتجات وأعلام الصفحة الرئيسية' : 'Products & Homepage Flags Report',
      subtitle: ar ? `عدد المنتجات: ${this.filteredProducts().length}` : `Products Count: ${this.filteredProducts().length}`,
      locale: this.i18n.locale(),
      columns: ar
        ? [
            { header: 'SKU' },
            { header: 'الاسم' },
            { header: 'أفضل عرض' },
            { header: 'إعلان 1' },
            { header: 'مميز' },
            { header: 'رائج' },
            { header: 'السعر', numeric: true },
            { header: 'العملة' },
            { header: 'تاريخ الإنشاء' },
            { header: 'التصنيف' },
          ]
        : [
            { header: 'SKU' },
            { header: 'Name' },
            { header: 'Best Promo' },
            { header: 'Pub1' },
            { header: 'Special' },
            { header: 'Trend' },
            { header: 'Price', numeric: true },
            { header: 'Currency' },
            { header: 'Created Date' },
            { header: 'Category' },
          ],
      rows: this.filteredProducts().map((p) => [
        p.sku,
        p.name,
        p.flags.bestDeal ? (ar ? 'نعم' : 'YES') : (ar ? 'لا' : 'NO'),
        p.flags.adOne ? (ar ? 'نعم' : 'YES') : (ar ? 'لا' : 'NO'),
        p.flags.featured ? (ar ? 'نعم' : 'YES') : (ar ? 'لا' : 'NO'),
        p.flags.trending ? (ar ? 'نعم' : 'YES') : (ar ? 'لا' : 'NO'),
        p.effectivePrice,
        p.currencyCode,
        this.i18n.formatDate(p.createdAt),
        p.categoryName,
      ]),
    };
  }

  exportToCsv(): void {
    exportTableToCsv(this.buildExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف CSV بنجاح' : 'Exported CSV file');
  }

  exportToExcel(): void {
    exportTableToXlsx(this.buildExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف Excel (.xlsx) بنجاح' : 'Exported Excel (.xlsx) file');
  }

  printPdf(): void {
    exportTableToPdf(this.buildExportDoc());
  }

  exportToWord(): void {
    exportTableToDocx(this.buildExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف Word (.docx) بنجاح' : 'Exported Word (.docx) file');
  }
}