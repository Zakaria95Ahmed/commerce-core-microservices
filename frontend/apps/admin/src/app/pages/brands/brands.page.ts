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
  AdminBrandDto,
  AdminCatalogApiService,
} from '../../services/admin-catalog-api.service';

export type BrandViewMode =
  | 'extra-large'
  | 'large'
  | 'medium'
  | 'small'
  | 'list'
  | 'details'
  | 'tiles'
  | 'content';

export type BrandSortMode =
  | 'orderAsc'
  | 'orderDesc'
  | 'nameAsc'
  | 'nameDesc'
  | 'statusActive'
  | 'createdDesc';

interface ViewModeOption {
  readonly id: BrandViewMode;
  readonly labelAr: string;
  readonly labelEn: string;
}

interface SortModeOption {
  readonly id: BrandSortMode;
  readonly labelAr: string;
  readonly labelEn: string;
}

const BRAND_VIEW_MODE_KEY = 'ecom_admin_brands_view_mode_v1';

const VALID_VIEW_MODES: ReadonlySet<string> = new Set<BrandViewMode>([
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
  selector: 'admin-brands-page',
  imports: [RouterLink],
  templateUrl: './brands.page.html',
  styleUrl: './brands.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:click)': 'onDocumentClick($event)',
    '(document:keydown.escape)': 'onEscapeKey()',
  },
})
export class AdminBrandsPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  readonly catalogApi = inject(AdminCatalogApiService);
  private readonly toast = inject(ToastNotificationService);
  private readonly platformId = inject(PLATFORM_ID);

  readonly viewMenuContainer = viewChild<ElementRef<HTMLElement>>('viewMenuContainer');
  readonly sortMenuContainer = viewChild<ElementRef<HTMLElement>>('sortMenuContainer');

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly brands = signal<readonly AdminBrandDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly deletingId = signal<number | null>(null);
  readonly togglingId = signal<number | null>(null);
  readonly previewTarget = signal<AdminBrandDto | null>(null);
  readonly softDeleteTarget = signal<AdminBrandDto | null>(null);

  readonly searchQuery = signal<string>('');
  readonly statusFilter = signal<'all' | 'active' | 'inactive'>('all');
  readonly viewMode = signal<BrandViewMode>(this.loadSavedViewMode());
  readonly sortMode = signal<BrandSortMode>('orderAsc');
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
    { id: 'statusActive', labelAr: 'النشطة أولًا', labelEn: 'Active first' },
    { id: 'createdDesc', labelAr: 'الأحدث أولًا', labelEn: 'Newest first' },
  ];

  readonly filteredSortedBrands = computed<readonly AdminBrandDto[]>(() => {
    const q = this.searchQuery().trim().toLowerCase();
    const st = this.statusFilter();
    const locale = this.i18n.locale();

    const filtered = this.brands().filter((b) => {
      if (st === 'active' && !b.active) return false;
      if (st === 'inactive' && b.active) return false;
      if (!q) return true;
      return (
        b.name.toLowerCase().includes(q) ||
        b.nameAr.toLowerCase().includes(q) ||
        (b.nameEn ?? '').toLowerCase().includes(q) ||
        b.slug.toLowerCase().includes(q)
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
      case 'statusActive':
        return list.sort((a, b) => Number(b.active) - Number(a.active) || a.sortOrder - b.sortOrder);
      case 'createdDesc':
        return list.sort((a, b) => b.createdAt.localeCompare(a.createdAt));
      case 'orderAsc':
      default:
        return list.sort((a, b) => a.sortOrder - b.sortOrder || a.id - b.id);
    }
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
      const list = await this.catalogApi.listBrands();
      this.brands.set(list);
      const currentPreview = this.previewTarget();
      if (currentPreview) {
        this.previewTarget.set(list.find((b) => b.id === currentPreview.id) ?? null);
      }
    } finally {
      this.loading.set(false);
    }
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

  selectViewMode(mode: BrandViewMode): void {
    this.viewMode.set(mode);
    this.viewMenuOpen.set(false);
    if (isPlatformBrowser(this.platformId)) {
      try {
        localStorage.setItem(BRAND_VIEW_MODE_KEY, mode);
      } catch {
        // ignore storage errors
      }
    }
  }

  selectSortMode(mode: BrandSortMode): void {
    this.sortMode.set(mode);
    this.sortMenuOpen.set(false);
  }

  onStatusFilterChange(event: Event): void {
    const val = (event.target as HTMLSelectElement).value;
    if (val === 'active' || val === 'inactive' || val === 'all') {
      this.statusFilter.set(val);
    }
  }

  openPreviewDialog(brand: AdminBrandDto): void {
    this.previewTarget.set(brand);
  }

  closePreviewDialog(): void {
    this.previewTarget.set(null);
  }

  async toggleActive(brand: AdminBrandDto): Promise<void> {
    if (this.togglingId() === brand.id || !this.auth.hasPermission('product:update')) return;
    const nextActive = !brand.active;
    this.togglingId.set(brand.id);
    try {
      const updated = await this.catalogApi.updateBrandStatus(brand.id, nextActive);
      this.brands.update((list) => list.map((item) => (item.id === updated.id ? updated : item)));
      if (this.previewTarget()?.id === updated.id) {
        this.previewTarget.set(updated);
      }
      this.toast.success(
        nextActive
          ? (this.isAr() ? `تم تنشيط ماركة "${updated.name}" وإعادة عرضها في المتجر` : `Activated brand "${updated.name}"`)
          : (this.isAr() ? `تم تعطيل ماركة "${updated.name}" وإخفاؤها مؤقتًا من المتجر` : `Deactivated brand "${updated.name}"`)
      );
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.togglingId.set(null);
    }
  }

  openSoftDeleteDialog(brand: AdminBrandDto): void {
    if (this.deletingId() !== null) return;
    this.softDeleteTarget.set(brand);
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
      await this.catalogApi.softDeleteBrand(target.id);
      this.brands.update((list) => list.filter((item) => item.id !== target.id));
      if (this.previewTarget()?.id === target.id) this.previewTarget.set(null);
      this.softDeleteTarget.set(null);
      this.toast.success(
        this.isAr()
          ? `تم نقل ماركة "${target.name}" إلى سلة المهملات وإخفاؤها من الموقع — يمكنك استرجاعها في أي وقت.`
          : `Moved brand "${target.name}" to trash and hidden from the storefront — you can restore it anytime.`
      );
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.deletingId.set(null);
    }
  }

  private loadSavedViewMode(): BrandViewMode {
    if (!isPlatformBrowser(this.platformId)) return 'details';
    try {
      const saved = localStorage.getItem(BRAND_VIEW_MODE_KEY);
      if (saved && VALID_VIEW_MODES.has(saved)) return saved as BrandViewMode;
    } catch {
      // ignore storage errors
    }
    return 'details';
  }

  private buildExportDoc(): ExportTableDocument {
    const ar = this.isAr();
    const list = this.filteredSortedBrands();
    const dateStamp = new Date().toISOString().slice(0, 10);
    return {
      fileName: `brands-${dateStamp}`,
      title: ar ? 'تقرير ماركات المتجر' : 'Store Brands Report',
      subtitle: ar ? `إجمالي الماركات: ${list.length}` : `Total Brands: ${list.length}`,
      locale: this.i18n.locale(),
      columns: ar
        ? [
            { header: 'الترتيب', numeric: true },
            { header: 'الاسم (عربي)' },
            { header: 'الاسم (إنجليزي)' },
            { header: 'Slug' },
            { header: 'الموقع الإلكتروني' },
            { header: 'الحالة' },
          ]
        : [
            { header: 'Order', numeric: true },
            { header: 'Name (AR)' },
            { header: 'Name (EN)' },
            { header: 'Slug' },
            { header: 'Website' },
            { header: 'Status' },
          ],
      rows: list.map((b) => [
        b.sortOrder,
        b.nameAr,
        b.nameEn ?? '-',
        b.slug,
        b.websiteUrl ?? '-',
        b.active ? (ar ? 'نشط' : 'Active') : (ar ? 'متوقف' : 'Inactive'),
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