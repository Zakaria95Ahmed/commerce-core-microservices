import { resolveStorefrontOrigin } from '@frontend/platform-http';
import { isPlatformBrowser } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  PLATFORM_ID,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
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
import { Subscription } from 'rxjs';
import {
  AdminBrandDto,
  AdminCatalogApiService,
  AdminCategoryDto,
  AdminProductDto,
} from '../../services/admin-catalog-api.service';

export type ProductViewMode =
  | 'extra-large'
  | 'large'
  | 'medium'
  | 'small'
  | 'list'
  | 'details'
  | 'tiles'
  | 'content';

export type ProductSortMode =
  | 'createdDesc'
  | 'createdAsc'
  | 'nameAsc'
  | 'nameDesc'
  | 'priceAsc'
  | 'priceDesc'
  | 'stockAsc';

interface ViewModeOption {
  readonly id: ProductViewMode;
  readonly labelAr: string;
  readonly labelEn: string;
}

interface SortModeOption {
  readonly id: ProductSortMode;
  readonly labelAr: string;
  readonly labelEn: string;
}

const VIEW_MODE_STORAGE_KEY = 'ecom_admin_products_view_mode_v1';
const STOREFRONT_ORIGIN = resolveStorefrontOrigin();

const VALID_VIEW_MODES: ReadonlySet<string> = new Set<ProductViewMode>([
  'extra-large',
  'large',
  'medium',
  'small',
  'list',
  'details',
  'tiles',
  'content',
]);

@Component({
  selector: 'admin-products-list-page',
  imports: [RouterLink],
  templateUrl: './products-list.page.html',
  styleUrl: './products-list.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:click)': 'onDocumentClick($event)',
    '(document:keydown.escape)': 'onEscapeKey()',
  },
})
export class AdminProductsListPageComponent implements OnInit, OnDestroy {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  readonly catalogApi = inject(AdminCatalogApiService);
  private readonly toast = inject(ToastNotificationService);
  private readonly route = inject(ActivatedRoute);
  private readonly platformId = inject(PLATFORM_ID);

  readonly viewMenuContainer = viewChild<ElementRef<HTMLElement>>('viewMenuContainer');
  readonly sortMenuContainer = viewChild<ElementRef<HTMLElement>>('sortMenuContainer');

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly products = signal<readonly AdminProductDto[]>([]);
  readonly categories = signal<readonly AdminCategoryDto[]>([]);
  readonly brands = signal<readonly AdminBrandDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly deletingId = signal<string | null>(null);
  readonly togglingId = signal<string | null>(null);
  readonly softDeleteTarget = signal<AdminProductDto | null>(null);
  readonly previewTarget = signal<AdminProductDto | null>(null);

  readonly searchQuery = signal<string>('');
  readonly selectedCategory = signal<string>('');
  readonly statusFilter = signal<'all' | 'active' | 'inactive'>('all');
  readonly viewMode = signal<ProductViewMode>(this.loadSavedViewMode());
  readonly sortMode = signal<ProductSortMode>('createdDesc');
  readonly viewMenuOpen = signal<boolean>(false);
  readonly sortMenuOpen = signal<boolean>(false);

  readonly viewOptions: readonly ViewModeOption[] = [
    { id: 'extra-large', labelAr: 'أيقونات كبيرة جدًا', labelEn: 'Extra large icons' },
    { id: 'large', labelAr: 'أيقونات كبيرة', labelEn: 'Large icons' },
    { id: 'medium', labelAr: 'أيقونات متوسطة', labelEn: 'Medium icons' },
    { id: 'small', labelAr: 'أيقونات صغيرة', labelEn: 'Small icons' },
    { id: 'list', labelAr: 'قائمة', labelEn: 'List' },
    { id: 'details', labelAr: 'تفاصيل (جدول)', labelEn: 'Details' },
    { id: 'tiles', labelAr: 'مربعات متجانبة', labelEn: 'Tiles' },
    { id: 'content', labelAr: 'محتوى', labelEn: 'Content' },
  ];

  readonly sortOptions: readonly SortModeOption[] = [
    { id: 'createdDesc', labelAr: 'الأحدث أولًا', labelEn: 'Newest first' },
    { id: 'createdAsc', labelAr: 'الأقدم أولًا', labelEn: 'Oldest first' },
    { id: 'nameAsc', labelAr: 'الاسم (أ ← ي)', labelEn: 'Name (A–Z)' },
    { id: 'nameDesc', labelAr: 'الاسم (ي ← أ)', labelEn: 'Name (Z–A)' },
    { id: 'priceAsc', labelAr: 'السعر: الأقل أولًا', labelEn: 'Price: Low to High' },
    { id: 'priceDesc', labelAr: 'السعر: الأعلى أولًا', labelEn: 'Price: High to Low' },
    { id: 'stockAsc', labelAr: 'المخزون: الأقل أولًا', labelEn: 'Stock: Low to High' },
  ];

  readonly sortedProducts = computed<readonly AdminProductDto[]>(() => {
    const st = this.statusFilter();
    const list = this.products().filter((p) => {
      if (st === 'active') return p.active;
      if (st === 'inactive') return !p.active;
      return true;
    });
    const locale = this.i18n.locale();
    switch (this.sortMode()) {
      case 'createdAsc':
        return list.sort((a, b) => a.createdAt.localeCompare(b.createdAt));
      case 'nameAsc':
        return list.sort((a, b) => a.name.localeCompare(b.name, locale));
      case 'nameDesc':
        return list.sort((a, b) => b.name.localeCompare(a.name, locale));
      case 'priceAsc':
        return list.sort((a, b) => a.effectivePrice - b.effectivePrice);
      case 'priceDesc':
        return list.sort((a, b) => b.effectivePrice - a.effectivePrice);
      case 'stockAsc':
        return list.sort((a, b) => a.stockQuantity - b.stockQuantity);
      case 'createdDesc':
      default:
        return list.sort((a, b) => b.createdAt.localeCompare(a.createdAt));
    }
  });

  readonly inactiveCategoryIds = computed<ReadonlySet<number>>(() => {
    const ids = new Set<number>();
    for (const cat of this.categories()) {
      if (!cat.active) {
        ids.add(cat.id);
      }
    }
    return ids;
  });

  readonly inactiveBrandIds = computed<ReadonlySet<number>>(() => {
    const ids = new Set<number>();
    for (const b of this.brands()) {
      if (!b.active) {
        ids.add(b.id);
      }
    }
    return ids;
  });

  isHiddenByBrand(product: AdminProductDto): boolean {
    return product.active && product.brandId != null && this.inactiveBrandIds().has(product.brandId);
  }

  isHiddenByCategory(product: AdminProductDto): boolean {
    return product.active && this.inactiveCategoryIds().has(product.categoryId);
  }

  readonly activeViewLabel = computed(() => {
    const opt = this.viewOptions.find((o) => o.id === this.viewMode());
    if (!opt) {
      return this.isAr() ? 'عرض' : 'View';
    }
    return this.isAr() ? opt.labelAr : opt.labelEn;
  });

  private lastLoadedLocale: string | null = null;
  private querySub: Subscription | null = null;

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
    this.querySub = this.route.queryParamMap.subscribe((params) => {
      const q = params.get('q') ?? '';
      const cat = params.get('category') ?? '';
      this.searchQuery.set(q);
      this.selectedCategory.set(cat);
      void this.loadAll();
    });
  }

  ngOnDestroy(): void {
    this.querySub?.unsubscribe();
  }

  onDocumentClick(event: MouseEvent): void {
    if (!(event.target instanceof Node)) {
      return;
    }
    if (this.viewMenuOpen()) {
      const el = this.viewMenuContainer()?.nativeElement;
      if (el && !el.contains(event.target)) {
        this.viewMenuOpen.set(false);
      }
    }
    if (this.sortMenuOpen()) {
      const el = this.sortMenuContainer()?.nativeElement;
      if (el && !el.contains(event.target)) {
        this.sortMenuOpen.set(false);
      }
    }
  }

  onEscapeKey(): void {
    if (this.viewMenuOpen()) {
      this.viewMenuOpen.set(false);
    }
    if (this.sortMenuOpen()) {
      this.sortMenuOpen.set(false);
    }
    this.closePreviewDialog();
    this.closeSoftDeleteDialog();
  }

  toggleViewMenu(): void {
    this.sortMenuOpen.set(false);
    this.viewMenuOpen.update((v) => !v);
  }

  toggleSortMenu(): void {
    this.viewMenuOpen.set(false);
    this.sortMenuOpen.update((v) => !v);
  }

  selectViewMode(mode: ProductViewMode): void {
    this.viewMode.set(mode);
    this.viewMenuOpen.set(false);
    if (isPlatformBrowser(this.platformId)) {
      try {
        localStorage.setItem(VIEW_MODE_STORAGE_KEY, mode);
      } catch {
        // ignore storage errors
      }
    }
  }

  selectSortMode(mode: ProductSortMode): void {
    this.sortMode.set(mode);
    this.sortMenuOpen.set(false);
  }

  openPreviewDialog(product: AdminProductDto): void {
    this.previewTarget.set(product);
  }

  closePreviewDialog(): void {
    this.previewTarget.set(null);
  }

  storefrontProductUrl(slug: string): string {
    return `${STOREFRONT_ORIGIN}/products/${encodeURIComponent(slug)}`;
  }

  private loadSavedViewMode(): ProductViewMode {
    if (!isPlatformBrowser(this.platformId)) {
      return 'large';
    }
    try {
      const saved = localStorage.getItem(VIEW_MODE_STORAGE_KEY);
      if (saved && VALID_VIEW_MODES.has(saved)) {
        return saved as ProductViewMode;
      }
    } catch {
      // ignore storage errors
    }
    return 'large';
  }

  async loadAll(): Promise<void> {
    this.loading.set(true);
    try {
      const [cats, brandsList, page] = await Promise.all([
        this.catalogApi.listCategories().catch(() => []),
        this.catalogApi.listBrands().catch(() => []),
        this.catalogApi.listProducts({
          q: this.searchQuery() || undefined,
          category: this.selectedCategory() || undefined,
          size: 100,
        }),
      ]);
      this.categories.set(cats);
      this.brands.set(brandsList);
      this.products.set(page.items);
      const activePreview = this.previewTarget();
      if (activePreview) {
        const refreshed = page.items.find((p) => p.id === activePreview.id) ?? null;
        this.previewTarget.set(refreshed);
      }
    } finally {
      this.loading.set(false);
    }
  }

  private buildExportDoc(): ExportTableDocument {
    const ar = this.isAr();
    const list = this.sortedProducts();
    const dateStamp = new Date().toISOString().slice(0, 10);
    return {
      fileName: `products-catalog-${dateStamp}`,
      title: ar ? 'كتالوج منتجات المتجر' : 'Store Products Catalog',
      subtitle: ar ? `إجمالي المنتجات: ${list.length}` : `Total Products: ${list.length}`,
      locale: this.i18n.locale(),
      columns: ar
        ? [
            { header: 'SKU' },
            { header: 'الاسم' },
            { header: 'التصنيف' },
            { header: 'السعر الأصلي', numeric: true },
            { header: 'سعر العرض', numeric: true },
            { header: 'العملة' },
            { header: 'المخزون', numeric: true },
            { header: 'تاريخ الإنشاء' },
          ]
        : [
            { header: 'SKU' },
            { header: 'Name' },
            { header: 'Category' },
            { header: 'Original Price', numeric: true },
            { header: 'Promo Price', numeric: true },
            { header: 'Currency' },
            { header: 'Stock', numeric: true },
            { header: 'Created' },
          ],
      rows: list.map((p) => [
        p.sku,
        p.name,
        p.categoryName,
        p.originalPrice,
        p.promoPrice ?? '-',
        p.currencyCode,
        p.stockQuantity,
        this.i18n.formatDate(p.createdAt),
      ]),
    };
  }

  exportCsv(): void {
    exportTableToCsv(this.buildExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف CSV بنجاح' : 'Exported CSV file');
  }

  exportXlsx(): void {
    exportTableToXlsx(this.buildExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف Excel (.xlsx) بنجاح' : 'Exported Excel (.xlsx) file');
  }

  exportPdf(): void {
    exportTableToPdf(this.buildExportDoc());
  }

  exportDocx(): void {
    exportTableToDocx(this.buildExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف Word (.docx) بنجاح' : 'Exported Word (.docx) file');
  }

  onStatusFilterChange(event: Event): void {
    const val = (event.target as HTMLSelectElement).value;
    if (val === 'all' || val === 'active' || val === 'inactive') {
      this.statusFilter.set(val);
    }
  }

  async toggleActive(product: AdminProductDto): Promise<void> {
    if (this.togglingId() === product.id || !this.auth.hasPermission('product:update')) return;
    const nextActive = !product.active;
    this.togglingId.set(product.id);
    try {
      const updated = await this.catalogApi.updateProductStatus(product.id, nextActive);
      this.products.update((list) => list.map((item) => (item.id === updated.id ? updated : item)));
      if (this.previewTarget()?.id === updated.id) {
        this.previewTarget.set(updated);
      }
      this.toast.success(
        nextActive
          ? (this.isAr() ? `تم تنشيط منتج "${updated.name}" وإعادة عرضه في المتجر` : `Activated product "${updated.name}"`)
          : (this.isAr() ? `تم تعطيل منتج "${updated.name}" وإخفاؤه مؤقتًا من المتجر` : `Deactivated product "${updated.name}"`)
      );
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.togglingId.set(null);
    }
  }

  onSoftDelete(product: AdminProductDto): void {
    this.openSoftDeleteDialog(product);
  }

  openSoftDeleteDialog(product: AdminProductDto): void {
    if (this.deletingId()) {
      return;
    }
    this.softDeleteTarget.set(product);
  }

  closeSoftDeleteDialog(): void {
    if (this.deletingId()) {
      return;
    }
    this.softDeleteTarget.set(null);
  }

  async confirmSoftDelete(): Promise<void> {
    const target = this.softDeleteTarget();
    if (!target || this.deletingId() === target.id) {
      return;
    }

    this.deletingId.set(target.id);
    try {
      await this.catalogApi.softDeleteProduct(target.id);
      this.products.update((list) => list.filter((item) => item.id !== target.id));
      if (this.previewTarget()?.id === target.id) {
        this.previewTarget.set(null);
      }
      this.softDeleteTarget.set(null);
      this.toast.success(
        this.isAr()
          ? `تم نقل "${target.name}" إلى سلة المهملات وإخفاؤه من الموقع — يمكنك استرجاعه في أي وقت.`
          : `Moved "${target.name}" to trash and hidden from the storefront — you can restore it anytime.`
      );
    } finally {
      this.deletingId.set(null);
    }
  }
}