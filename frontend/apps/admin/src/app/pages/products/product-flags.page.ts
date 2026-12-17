import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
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
  readonly products = signal<readonly AdminProductDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly busyKey = signal<string | null>(null);
  readonly searchTerm = signal<string>('');
  private lastLoadedLocale: string | null = null;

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