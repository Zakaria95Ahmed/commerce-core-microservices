import { resolveStorefrontOrigin } from '@frontend/platform-http';
import { isPlatformBrowser } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnInit,
  PLATFORM_ID,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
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
  AdminCategoryDto,
  AdminProductDto,
} from '../../services/admin-catalog-api.service';

export type CategoryViewMode =
  | 'extra-large'
  | 'large'
  | 'medium'
  | 'small'
  | 'list'
  | 'details'
  | 'tiles'
  | 'content';

export type CategorySortMode =
  | 'orderAsc'
  | 'orderDesc'
  | 'nameAsc'
  | 'nameDesc'
  | 'productsDesc'
  | 'statusActive';

interface ViewModeOption {
  readonly id: CategoryViewMode;
  readonly labelAr: string;
  readonly labelEn: string;
}

interface SortModeOption {
  readonly id: CategorySortMode;
  readonly labelAr: string;
  readonly labelEn: string;
}

const CATEGORY_VIEW_MODE_KEY = 'ecom_admin_categories_view_mode_v1';
const STOREFRONT_ORIGIN = resolveStorefrontOrigin();

const VALID_VIEW_MODES: ReadonlySet<string> = new Set<CategoryViewMode>([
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
  selector: 'admin-categories-page',
  imports: [RouterLink],
  templateUrl: './categories.page.html',
  styleUrl: './categories.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:click)': 'onDocumentClick($event)',
    '(document:keydown.escape)': 'onEscapeKey()',
  },
})
export class AdminCategoriesPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  readonly catalogApi = inject(AdminCatalogApiService);
  private readonly toast = inject(ToastNotificationService);
  private readonly platformId = inject(PLATFORM_ID);

  readonly viewMenuContainer = viewChild<ElementRef<HTMLElement>>('viewMenuContainer');
  readonly sortMenuContainer = viewChild<ElementRef<HTMLElement>>('sortMenuContainer');

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly categories = signal<readonly AdminCategoryDto[]>([]);
  readonly products = signal<readonly AdminProductDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly deletingId = signal<number | null>(null);
  readonly togglingId = signal<number | null>(null);
  readonly previewTarget = signal<AdminCategoryDto | null>(null);
  readonly softDeleteTarget = signal<AdminCategoryDto | null>(null);

  readonly searchQuery = signal<string>('');
  readonly statusFilter = signal<'all' | 'active' | 'inactive'>('all');
  readonly viewMode = signal<CategoryViewMode>(this.loadSavedViewMode());
  readonly sortMode = signal<CategorySortMode>('orderAsc');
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
    { id: 'orderAsc', labelAr: 'الترتيب: تصاعدي', labelEn: 'Sort order: Low to High' },
    { id: 'orderDesc', labelAr: 'الترتيب: تنازلي', labelEn: 'Sort order: High to Low' },
    { id: 'nameAsc', labelAr: 'الاسم (أ ← ي)', labelEn: 'Name (A–Z)' },
    { id: 'nameDesc', labelAr: 'الاسم (ي ← أ)', labelEn: 'Name (Z–A)' },
    { id: 'productsDesc', labelAr: 'المنتجات: الأكثر أولًا', labelEn: 'Products: Most first' },
    { id: 'statusActive', labelAr: 'النشطة أولًا', labelEn: 'Active first' },
  ];

  readonly productCountMap = computed<ReadonlyMap<number, number>>(() => {
    const map = new Map<number, number>();
    for (const prod of this.products()) {
      map.set(prod.categoryId, (map.get(prod.categoryId) ?? 0) + 1);
    }
    return map;
  });

  readonly filteredSortedCategories = computed<readonly AdminCategoryDto[]>(() => {
    const q = this.searchQuery().trim().toLowerCase();
    const st = this.statusFilter();
    const locale = this.i18n.locale();
    const counts = this.productCountMap();

    const filtered = this.categories().filter((cat) => {
      if (st === 'active' && !cat.active) return false;
      if (st === 'inactive' && cat.active) return false;
      if (!q) return true;
      return (
        cat.name.toLowerCase().includes(q) ||
        cat.nameAr.toLowerCase().includes(q) ||
        (cat.nameEn ?? '').toLowerCase().includes(q) ||
        cat.slug.toLowerCase().includes(q)
      );
    });

    const list = [...filtered];
    switch (this.sortMode()) {
      case 'orderDesc':
        return list.sort((a, b) => b.sortOrder - a.sortOrder || b.id - a.id);
      case 'nameAsc':
        return list.sort((a, b) => a.name.localeCompare(b.name, locale));
      case 'nameDesc':
        return list.sort((a, b) => b.name.localeCompare(a.name, locale));
      case 'productsDesc':
        return list.sort((a, b) => (counts.get(b.id) ?? 0) - (counts.get(a.id) ?? 0));
      case 'statusActive':
        return list.sort((a, b) => Number(b.active) - Number(a.active) || a.sortOrder - b.sortOrder);
      case 'orderAsc':
      default:
        return list.sort((a, b) => a.sortOrder - b.sortOrder || a.id - b.id);
    }
  });

  readonly previewCategoryProducts = computed<readonly AdminProductDto[]>(() => {
    const target = this.previewTarget();
    if (!target) return [];
    return this.products().filter((p) => p.categoryId === target.id);
  });

  readonly activeViewLabel = computed(() => {
    const opt = this.viewOptions.find((o) => o.id === this.viewMode());
    if (!opt) return this.isAr() ? 'عرض' : 'View';
    return this.isAr() ? opt.labelAr : opt.labelEn;
  });

  private lastLoadedLocale: string | null = null;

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
    try {
      const [cats, prodsPage] = await Promise.all([
        this.catalogApi.listCategories(),
        this.catalogApi.listProducts({ size: 100 }).catch(() => null),
      ]);
      this.categories.set(cats);
      this.products.set(prodsPage?.items ?? []);
      const currentPreview = this.previewTarget();
      if (currentPreview) {
        this.previewTarget.set(cats.find((c) => c.id === currentPreview.id) ?? null);
      }
    } finally {
      this.loading.set(false);
    }
  }

  productCount(categoryId: number): number {
    return this.productCountMap().get(categoryId) ?? 0;
  }

  onDocumentClick(event: MouseEvent): void {
    if (!(event.target instanceof Node)) return;
    if (this.viewMenuOpen()) {
      const el = this.viewMenuContainer()?.nativeElement;
      if (el && !el.contains(event.target)) this.viewMenuOpen.set(false);
    }
    if (this.sortMenuOpen()) {
      const el = this.sortMenuContainer()?.nativeElement;
      if (el && !el.contains(event.target)) this.sortMenuOpen.set(false);
    }
  }

  onEscapeKey(): void {
    if (this.viewMenuOpen()) this.viewMenuOpen.set(false);
    if (this.sortMenuOpen()) this.sortMenuOpen.set(false);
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

  selectViewMode(mode: CategoryViewMode): void {
    this.viewMode.set(mode);
    this.viewMenuOpen.set(false);
    if (isPlatformBrowser(this.platformId)) {
      try {
        localStorage.setItem(CATEGORY_VIEW_MODE_KEY, mode);
      } catch {
        // ignore storage errors
      }
    }
  }

  selectSortMode(mode: CategorySortMode): void {
    this.sortMode.set(mode);
    this.sortMenuOpen.set(false);
  }

  onStatusFilterChange(event: Event): void {
    const val = (event.target as HTMLSelectElement).value;
    if (val === 'active' || val === 'inactive' || val === 'all') {
      this.statusFilter.set(val);
    }
  }

  openPreviewDialog(cat: AdminCategoryDto): void {
    this.previewTarget.set(cat);
  }

  closePreviewDialog(): void {
    this.previewTarget.set(null);
  }

  async toggleActive(cat: AdminCategoryDto): Promise<void> {
    if (this.togglingId() === cat.id || !this.auth.hasPermission('product:update')) return;
    const nextActive = !cat.active;
    this.togglingId.set(cat.id);
    try {
      const updated = await this.catalogApi.updateCategoryStatus(cat.id, nextActive);
      this.categories.update((list) => list.map((item) => (item.id === updated.id ? updated : item)));
      if (this.previewTarget()?.id === updated.id) {
        this.previewTarget.set(updated);
      }
      this.toast.success(
        nextActive
          ? (this.isAr() ? `تم تنشيط تصنيف "${updated.name}" وإعادة عرضه في المتجر` : `Activated category "${updated.name}"`)
          : (this.isAr() ? `تم تعطيل تصنيف "${updated.name}" وإخفاؤه مؤقتًا من المتجر` : `Deactivated category "${updated.name}"`)
      );
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.togglingId.set(null);
    }
  }

  openSoftDeleteDialog(cat: AdminCategoryDto): void {
    if (this.deletingId() !== null) return;
    this.softDeleteTarget.set(cat);
  }

  closeSoftDeleteDialog(): void {
    if (this.deletingId() !== null) return;
    this.softDeleteTarget.set(null);
  }

  async confirmSoftDelete(): Promise<void> {
    const target = this.softDeleteTarget();
    if (!target || this.deletingId() === target.id) return;

    this.deletingId.set(target.id);
    try {
      await this.catalogApi.softDeleteCategory(target.id);
      this.categories.update((list) => list.filter((item) => item.id !== target.id));
      if (this.previewTarget()?.id === target.id) this.previewTarget.set(null);
      this.softDeleteTarget.set(null);
      this.toast.success(
        this.isAr()
          ? `تم نقل تصنيف "${target.name}" إلى سلة المهملات وإخفاؤه من الموقع — يمكنك استرجاعه في أي وقت.`
          : `Moved category "${target.name}" to trash and hidden from the storefront — you can restore it anytime.`
      );
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.deletingId.set(null);
    }
  }

  storefrontCategoryUrl(slug: string): string {
    return `${STOREFRONT_ORIGIN}/shop?category=${encodeURIComponent(slug)}`;
  }

  private loadSavedViewMode(): CategoryViewMode {
    if (!isPlatformBrowser(this.platformId)) return 'details';
    try {
      const saved = localStorage.getItem(CATEGORY_VIEW_MODE_KEY);
      if (saved && VALID_VIEW_MODES.has(saved)) return saved as CategoryViewMode;
    } catch {
      // ignore storage errors
    }
    return 'details';
  }

  private buildExportDoc(): ExportTableDocument {
    const ar = this.isAr();
    const list = this.filteredSortedCategories();
    const dateStamp = new Date().toISOString().slice(0, 10);
    return {
      fileName: `categories-${dateStamp}`,
      title: ar ? 'تقرير تصنيفات المتجر' : 'Store Categories Report',
      subtitle: ar ? `إجمالي التصنيفات: ${list.length}` : `Total Categories: ${list.length}`,
      locale: this.i18n.locale(),
      columns: ar
        ? [
            { header: 'الترتيب', numeric: true },
            { header: 'الاسم (عربي)' },
            { header: 'الاسم (إنجليزي)' },
            { header: 'Slug' },
            { header: 'عدد المنتجات', numeric: true },
            { header: 'الحالة' },
          ]
        : [
            { header: 'Order', numeric: true },
            { header: 'Name (AR)' },
            { header: 'Name (EN)' },
            { header: 'Slug' },
            { header: 'Products', numeric: true },
            { header: 'Status' },
          ],
      rows: list.map((c) => [
        c.sortOrder,
        c.nameAr,
        c.nameEn ?? '-',
        c.slug,
        this.productCount(c.id),
        c.active ? (ar ? 'نشط' : 'Active') : (ar ? 'متوقف' : 'Inactive'),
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
}