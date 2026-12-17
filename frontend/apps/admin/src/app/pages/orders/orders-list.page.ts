import { isPlatformBrowser } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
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
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import {
  ExportTableDocument,
  ToastNotificationService,
  exportTableToCsv,
  exportTableToDocx,
  exportTableToPdf,
  exportTableToXlsx,
  printInvoicePdf,
} from '@frontend/ui';
import {
  AdminOrderApiService,
  AdminOrderDto,
  AdminOrderStatus,
} from '../../services/admin-order-api.service';
import { AdminShippingApiService, AdminShippingCarrierDto } from '../../services/admin-shipping-api.service';

export type OrderViewMode =
  | 'extra-large'
  | 'large'
  | 'medium'
  | 'small'
  | 'list'
  | 'details'
  | 'tiles'
  | 'content';

export type OrderSortMode =
  | 'createdDesc'
  | 'createdAsc'
  | 'amountDesc'
  | 'amountAsc'
  | 'itemsDesc'
  | 'customerAsc';

interface ViewModeOption {
  readonly id: OrderViewMode;
  readonly labelAr: string;
  readonly labelEn: string;
}

interface SortModeOption {
  readonly id: OrderSortMode;
  readonly labelAr: string;
  readonly labelEn: string;
}

const ORDER_VIEW_MODE_KEY = 'ecom_admin_orders_view_mode_v1';

const VALID_VIEW_MODES: ReadonlySet<string> = new Set<OrderViewMode>([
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
  selector: 'admin-orders-list-page',
  imports: [RouterLink],
  templateUrl: './orders-list.page.html',
  styleUrl: './orders-list.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:click)': 'onDocumentClick($event)',
    '(document:keydown.escape)': 'onEscapeKey()',
  },
})
export class AdminOrdersListPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  private readonly orderApi = inject(AdminOrderApiService);
  private readonly shippingApi = inject(AdminShippingApiService);
  private readonly toast = inject(ToastNotificationService);
  private readonly platformId = inject(PLATFORM_ID);

  readonly viewMenuContainer = viewChild<ElementRef<HTMLElement>>('viewMenuContainer');
  readonly sortMenuContainer = viewChild<ElementRef<HTMLElement>>('sortMenuContainer');

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly orders = signal<readonly AdminOrderDto[]>([]);
  readonly selectedOrder = signal<AdminOrderDto | null>(null);
  readonly loading = signal<boolean>(true);
  readonly updating = signal<boolean>(false);
  readonly deletingId = signal<string | null>(null);
  readonly downloadingInvoiceId = signal<string | null>(null);
  readonly softDeleteTarget = signal<AdminOrderDto | null>(null);
  readonly searchQuery = signal<string>('');
  readonly statusFilter = signal<string>('');
  readonly statusNote = signal<string>('');
  readonly carriers = signal<readonly AdminShippingCarrierDto[]>([]);
  readonly shipmentPanelOpen = signal<boolean>(false);
  readonly shipCarrierCode = signal<string>('');
  readonly shipTrackingNumber = signal<string>('');
  readonly shipMarkDispatched = signal<boolean>(true);
  readonly savingShipment = signal<boolean>(false);

  readonly viewMode = signal<OrderViewMode>(this.loadSavedViewMode());
  readonly sortMode = signal<OrderSortMode>('createdDesc');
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
    { id: 'amountDesc', labelAr: 'الإجمالي: الأعلى أولًا', labelEn: 'Total: High to Low' },
    { id: 'amountAsc', labelAr: 'الإجمالي: الأقل أولًا', labelEn: 'Total: Low to High' },
    { id: 'itemsDesc', labelAr: 'عدد القطع: الأكثر أولًا', labelEn: 'Items: Most first' },
    { id: 'customerAsc', labelAr: 'اسم العميل (أ ← ي)', labelEn: 'Customer (A–Z)' },
  ];

  readonly sortedOrders = computed<readonly AdminOrderDto[]>(() => {
    const list = [...this.orders()];
    const locale = this.i18n.locale();
    switch (this.sortMode()) {
      case 'createdAsc':
        return list.sort((a, b) => a.createdAt.localeCompare(b.createdAt));
      case 'amountDesc':
        return list.sort((a, b) => b.totalAmount - a.totalAmount);
      case 'amountAsc':
        return list.sort((a, b) => a.totalAmount - b.totalAmount);
      case 'itemsDesc':
        return list.sort((a, b) => b.totalItemsCount - a.totalItemsCount);
      case 'customerAsc':
        return list.sort((a, b) => a.customerName.localeCompare(b.customerName, locale));
      case 'createdDesc':
      default:
        return list.sort((a, b) => b.createdAt.localeCompare(a.createdAt));
    }
  });

  readonly activeViewLabel = computed(() => {
    const opt = this.viewOptions.find((o) => o.id === this.viewMode());
    if (!opt) {
      return this.isAr() ? 'عرض' : 'View';
    }
    return this.isAr() ? opt.labelAr : opt.labelEn;
  });

  private lastLoadedLocale: string | null = null;

  constructor() {
    effect(() => {
      const loc = this.i18n.locale();
      if (this.lastLoadedLocale !== null && this.lastLoadedLocale !== loc) {
        this.lastLoadedLocale = loc;
        void this.loadOrders();
      }
    });
  }

  async ngOnInit(): Promise<void> {
    this.lastLoadedLocale = this.i18n.locale();
    await this.loadOrders();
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
    this.closeConsult();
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

  selectViewMode(mode: OrderViewMode): void {
    this.viewMode.set(mode);
    this.viewMenuOpen.set(false);
    if (isPlatformBrowser(this.platformId)) {
      try {
        localStorage.setItem(ORDER_VIEW_MODE_KEY, mode);
      } catch {
        // ignore storage errors
      }
    }
  }

  selectSortMode(mode: OrderSortMode): void {
    this.sortMode.set(mode);
    this.sortMenuOpen.set(false);
  }

  private loadSavedViewMode(): OrderViewMode {
    if (!isPlatformBrowser(this.platformId)) {
      return 'details';
    }
    try {
      const saved = localStorage.getItem(ORDER_VIEW_MODE_KEY);
      if (saved && VALID_VIEW_MODES.has(saved)) {
        return saved as OrderViewMode;
      }
    } catch {
      // ignore storage errors
    }
    return 'details';
  }

  async loadOrders(): Promise<void> {
    this.loading.set(true);
    try {
      const page = await this.orderApi.listOrders({
        q: this.searchQuery(),
        status: this.statusFilter(),
      });
      this.orders.set(page.items);
      const currentSelected = this.selectedOrder();
      if (currentSelected) {
        const refreshed = page.items.find((o) => o.id === currentSelected.id) ?? null;
        this.selectedOrder.set(refreshed);
      }
    } finally {
      this.loading.set(false);
    }
  }

  selectOrder(order: AdminOrderDto): void {
    this.selectedOrder.set(order);
    this.statusNote.set('');
  }

  openSoftDeleteDialog(order: AdminOrderDto): void {
    if (this.deletingId()) return;
    this.softDeleteTarget.set(order);
  }

  closeSoftDeleteDialog(): void {
    if (this.deletingId()) return;
    this.softDeleteTarget.set(null);
  }

  async confirmSoftDelete(): Promise<void> {
    const target = this.softDeleteTarget();
    if (!target || this.deletingId() === target.id) return;
    this.deletingId.set(target.id);
    try {
      await this.orderApi.softDeleteOrder(target.id);
      this.orders.update((list) => list.filter((o) => o.id !== target.id));
      if (this.selectedOrder()?.id === target.id) this.selectedOrder.set(null);
      this.softDeleteTarget.set(null);
      this.toast.success(
        this.isAr()
          ? `تم نقل الطلب ${target.orderNumber} إلى سلة المهملات — يمكنك استرجاعه في أي وقت.`
          : `Moved order ${target.orderNumber} to trash — you can restore it anytime.`
      );
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.deletingId.set(null);
    }
  }

  async toggleShipmentPanel(): Promise<void> {
    const next = !this.shipmentPanelOpen();
    this.shipmentPanelOpen.set(next);
    const ord = this.selectedOrder();
    if (next && ord) {
      this.shipCarrierCode.set(ord.carrierCode ?? '');
      this.shipTrackingNumber.set(ord.carrierTrackingNumber ?? '');
      if (this.carriers().length === 0) {
        this.carriers.set(await this.shippingApi.listCarriers().catch(() => []));
        if (!this.shipCarrierCode() && this.carriers().length > 0) {
          this.shipCarrierCode.set(this.carriers()[0].code);
        }
      }
    }
  }

  async saveOrderShipment(): Promise<void> {
    const ord = this.selectedOrder();
    if (!ord || this.savingShipment() || !this.shipTrackingNumber().trim()) return;
    this.savingShipment.set(true);
    try {
      const updated = await this.orderApi.assignShipment(ord.id, {
        carrierCode: this.shipCarrierCode().trim() || null,
        trackingNumber: this.shipTrackingNumber().trim(),
        markDispatched: this.shipMarkDispatched(),
        note: this.statusNote().trim() || null,
      });
      this.orders.update((list) => list.map((o) => (o.id === updated.id ? updated : o)));
      this.selectedOrder.set(updated);
      this.shipmentPanelOpen.set(false);
      this.toast.success(
        this.isAr() ? `تم حفظ بوليصة الشحن للطلب ${updated.orderNumber}` : `Saved shipment AWB for ${updated.orderNumber}`
      );
    } finally {
      this.savingShipment.set(false);
    }
  }

  closeConsult(): void {
    this.selectedOrder.set(null);
    this.shipmentPanelOpen.set(false);
    this.statusNote.set('');
  }

  onStatusFilterChange(event: Event): void {
    this.statusFilter.set((event.target as HTMLSelectElement).value);
    void this.loadOrders();
  }

  async transitionSelected(nextStatus: AdminOrderStatus): Promise<void> {
    const order = this.selectedOrder();
    if (!order || this.updating()) {
      return;
    }
    this.updating.set(true);
    try {
      const updated = await this.orderApi.updateStatus(order.id, nextStatus, this.statusNote());
      this.orders.update((list) => list.map((o) => (o.id === updated.id ? updated : o)));
      this.selectedOrder.set(updated);
      this.statusNote.set('');
      this.toast.success(`${updated.orderNumber} → ${this.statusLabel(updated.orderStatus)}`);
    } finally {
      this.updating.set(false);
    }
  }

  private buildOrdersExportDoc(): ExportTableDocument {
    const ar = this.isAr();
    const list = this.sortedOrders();
    const dateStamp = new Date().toISOString().slice(0, 10);
    return {
      fileName: `orders-${dateStamp}`,
      title: ar ? 'تقرير طلبات المتجر' : 'Store Orders Report',
      subtitle: ar ? `إجمالي الطلبات: ${list.length}` : `Total Orders: ${list.length}`,
      locale: this.i18n.locale(),
      columns: ar
        ? [
            { header: 'رقم الطلب' },
            { header: 'العميل' },
            { header: 'التاريخ' },
            { header: 'عدد القطع', numeric: true },
            { header: 'الإجمالي', numeric: true },
            { header: 'العملة' },
            { header: 'رمز التتبع (UUID)' },
            { header: 'الحالة' },
          ]
        : [
            { header: 'Order #' },
            { header: 'Customer' },
            { header: 'Date' },
            { header: 'Total Items', numeric: true },
            { header: 'Total', numeric: true },
            { header: 'Currency' },
            { header: 'Tracking UUID' },
            { header: 'Status' },
          ],
      rows: list.map((o) => [
        o.orderNumber,
        o.customerName,
        this.i18n.formatDate(o.createdAt),
        o.totalItemsCount,
        o.totalAmount,
        o.currencyCode,
        o.trackingCode,
        this.statusLabel(o.orderStatus),
      ]),
    };
  }

  exportOrdersCsv(): void {
    exportTableToCsv(this.buildOrdersExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف CSV بنجاح' : 'Exported CSV file');
  }

  exportOrdersXlsx(): void {
    exportTableToXlsx(this.buildOrdersExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف Excel (.xlsx) بنجاح' : 'Exported Excel (.xlsx) file');
  }

  exportOrdersPdf(): void {
    exportTableToPdf(this.buildOrdersExportDoc());
  }

  exportOrdersDocx(): void {
    exportTableToDocx(this.buildOrdersExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف Word (.docx) بنجاح' : 'Exported Word (.docx) file');
  }

  async downloadServerInvoicePdf(ord: AdminOrderDto): Promise<void> {
    if (this.downloadingInvoiceId() === ord.id) return;
    this.downloadingInvoiceId.set(ord.id);
    try {
      await this.orderApi.downloadInvoicePdf(ord.id, ord.orderNumber, this.i18n.locale());
      this.toast.success(
        this.isAr() ? `تم تحميل الفاتورة الضريبية ${ord.orderNumber} (PDF + QR)` : `Downloaded Tax Invoice ${ord.orderNumber} (PDF + QR)`
      );
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.downloadingInvoiceId.set(null);
    }
  }

  printSelectedOrderInvoice(ord: AdminOrderDto): void {
    const ar = this.isAr();
    printInvoicePdf({
      locale: this.i18n.locale(),
      storeName: ar ? 'المتجر الإلكتروني الذكي' : 'SmartTech Store',
      storePhone: '+20 100 481 0818',
      storeEmail: 'support@store.eg',
      orderNumber: ord.orderNumber,
      trackingCode: ord.trackingCode,
      issuedAt: this.i18n.formatDate(ord.createdAt, {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
      }),
      orderStatusLabel: this.statusLabel(ord.orderStatus),
      paymentMethodLabel: ord.paymentMethod,
      paymentStatusLabel: ord.paymentStatus,
      paymentReference: ord.paymentReference,
      customerName: ord.customerName,
      customerEmail: ord.customerEmail,
      customerPhone: ord.customerPhone,
      shippingCity: ord.shippingCity,
      shippingAddress: ord.shippingAddress,
      shippingNotes: ord.shippingNotes,
      items: ord.items.map((item) => ({
        name: item.productName,
        quantity: item.quantity,
        lineTotalFormatted: this.i18n.formatMoney(item.lineTotal, ord.currencyCode),
      })),
      subtotalFormatted: this.i18n.formatMoney(ord.subtotalAmount, ord.currencyCode),
      shippingFormatted: this.i18n.formatMoney(ord.shippingAmount, ord.currencyCode),
      taxFormatted: this.i18n.formatMoney(ord.taxAmount, ord.currencyCode),
      totalFormatted: this.i18n.formatMoney(ord.totalAmount, ord.currencyCode),
    });
  }

  statusBadgeClass(status: AdminOrderStatus): string {
    switch (status) {
      case 'DELIVERED':
        return 'bg-emerald-500/15 text-emerald-600';
      case 'PROCESSING':
      case 'QUALITY_CHECK':
      case 'DISPATCHED':
        return 'bg-amber-500/15 text-amber-600';
      default:
        return 'bg-rose-500/15 text-rose-600';
    }
  }

  statusLabel(status: AdminOrderStatus): string {
    const ar = this.isAr();
    switch (status) {
      case 'PLACED':
        return ar ? 'جديد' : 'Placed';
      case 'PROCESSING':
        return ar ? 'قيد التجهيز' : 'Processing';
      case 'QUALITY_CHECK':
        return ar ? 'فحص الجودة' : 'Quality Check';
      case 'DISPATCHED':
        return ar ? 'تم الشحن' : 'Dispatched';
      case 'DELIVERED':
        return ar ? 'تم التسليم' : 'Delivered';
      case 'CANCELLED':
        return ar ? 'ملغي' : 'Cancelled';
      case 'RETURNED':
        return ar ? 'مرتجع' : 'Returned';
    }
  }
}