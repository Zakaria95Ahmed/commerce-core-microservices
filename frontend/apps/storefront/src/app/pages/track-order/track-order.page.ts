import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService, printInvoicePdf } from '@frontend/ui';
import { Subscription } from 'rxjs';
import { StorefrontConfigService } from '../../services/storefront-config.service';
import {
  OrderStatusCode,
  PaymentMethodCode,
  PaymentStatusCode,
  StorefrontOrderApiService,
  StorefrontOrderDto,
} from '../../services/storefront-order-api.service';

const LINEAR_STEPS: readonly OrderStatusCode[] = [
  'PLACED',
  'PROCESSING',
  'QUALITY_CHECK',
  'DISPATCHED',
  'DELIVERED',
];

@Component({
  selector: 'storefront-track-order-page',
  templateUrl: './track-order.page.html',
  styleUrl: './track-order.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontTrackOrderPageComponent implements OnInit, OnDestroy {
  readonly i18n = inject(I18nService);
  readonly config = inject(StorefrontConfigService);
  private readonly orderApi = inject(StorefrontOrderApiService);
  private readonly toast = inject(ToastNotificationService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly trackingInput = signal('');
  readonly order = signal<StorefrontOrderDto | null>(null);
  readonly placedSnapshot = signal<StorefrontOrderDto | null>(null);
  readonly loading = signal(false);
  readonly downloadingInvoice = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly linearSteps = LINEAR_STEPS;

  readonly hasFreshReceipt = computed(() => {
    const current = this.order();
    const snap = this.placedSnapshot();
    return Boolean(current && snap && current.trackingCode === snap.trackingCode);
  });

  private paramSub: Subscription | null = null;

  ngOnInit(): void {
    this.paramSub = this.route.paramMap.subscribe((params) => {
      const code = params.get('trackingCode');
      if (code) {
        this.trackingInput.set(code);
        void this.lookup(code);
      }
    });
  }

  ngOnDestroy(): void {
    this.paramSub?.unsubscribe();
  }

  async onSearchSubmit(): Promise<void> {
    const code = this.trackingInput().trim();
    if (!code) {
      return;
    }
    await this.router.navigate(['/track', code]);
  }

  async lookup(code: string): Promise<void> {
    this.loading.set(true);
    this.errorMessage.set(null);
    this.placedSnapshot.set(this.orderApi.getPlacedOrderSnapshot(code));
    try {
      const result = await this.orderApi.trackOrder(code);
      this.order.set(result);
    } catch {
      this.order.set(null);
      this.errorMessage.set(
        this.isAr()
          ? 'لم يتم العثور على طلب بهذا الرمز. يرجى التأكد من رمز التتبع.'
          : 'No order found for this tracking code. Please verify the UUID.'
      );
    } finally {
      this.loading.set(false);
    }
  }

  async downloadServerInvoicePdf(): Promise<void> {
    const live = this.order();
    if (!live || this.downloadingInvoice()) return;
    this.downloadingInvoice.set(true);
    try {
      await this.orderApi.downloadPublicInvoicePdf(live.trackingCode, live.orderNumber, this.i18n.locale());
      this.toast.success(
        this.isAr() ? `تم تحميل الفاتورة الضريبية ${live.orderNumber} (PDF + QR)` : `Downloaded Tax Invoice ${live.orderNumber} (PDF + QR)`
      );
    } catch {
      this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
    } finally {
      this.downloadingInvoice.set(false);
    }
  }

  printOrderInvoice(): void {
    const live = this.order();
    if (!live) {
      return;
    }
    const snap = this.placedSnapshot();
    const useSnap = snap && snap.trackingCode === live.trackingCode ? snap : null;
    const settings = this.config.settings();

    printInvoicePdf({
      locale: this.i18n.locale(),
      storeName: this.config.storeBrandName(),
      storePhone: settings?.supportPhone ?? '+20 100 481 0818',
      storeEmail: settings?.supportEmail ?? 'support@store.eg',
      orderNumber: live.orderNumber,
      trackingCode: live.trackingCode,
      issuedAt: this.i18n.formatDate(live.createdAt, {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
      }),
      orderStatusLabel: this.statusLabel(live.orderStatus),
      paymentMethodLabel: this.paymentMethodLabel(live.paymentMethod),
      paymentStatusLabel: this.paymentStatusLabel(live.paymentStatus),
      paymentReference: live.paymentReference ?? useSnap?.paymentReference ?? null,
      customerName: useSnap?.customerName || live.customerName,
      customerEmail: useSnap?.customerEmail || live.customerEmail,
      customerPhone: useSnap?.customerPhone || live.customerPhone,
      shippingCity: useSnap?.shippingCity || live.shippingCity,
      shippingAddress: useSnap?.shippingAddress || live.shippingAddress,
      shippingNotes: useSnap?.shippingNotes ?? live.shippingNotes,
      items: live.items.map((item) => ({
        name: item.productName,
        sku: item.sku,
        quantity: item.quantity,
        unitPriceFormatted: this.i18n.formatMoney(item.unitPrice, live.currencyCode),
        lineTotalFormatted: this.i18n.formatMoney(item.lineTotal, live.currencyCode),
      })),
      subtotalFormatted: this.i18n.formatMoney(live.subtotalAmount, live.currencyCode),
      discountFormatted:
        live.discountAmount && live.discountAmount > 0
          ? this.i18n.formatMoney(live.discountAmount, live.currencyCode)
          : null,
      shippingFormatted: this.i18n.formatMoney(live.shippingAmount, live.currencyCode),
      taxFormatted: this.i18n.formatMoney(live.taxAmount, live.currencyCode),
      totalFormatted: this.i18n.formatMoney(live.totalAmount, live.currencyCode),
    });
  }

  isStepReached(stepCode: OrderStatusCode): boolean {
    const current = this.order()?.orderStatus;
    if (!current || current === 'CANCELLED' || current === 'RETURNED') {
      return false;
    }
    return LINEAR_STEPS.indexOf(stepCode) <= LINEAR_STEPS.indexOf(current);
  }

  paymentMethodLabel(method: PaymentMethodCode): string {
    const ar = this.isAr();
    return method === 'CARD_SANDBOX'
      ? ar
        ? 'بطاقة بنكية'
        : 'Bank Card'
      : ar
        ? 'الدفع عند الاستلام (COD)'
        : 'Cash on Delivery (COD)';
  }

  paymentStatusLabel(status: PaymentStatusCode): string {
    const ar = this.isAr();
    switch (status) {
      case 'PAID':
        return ar ? 'مدفوع' : 'Paid';
      case 'COD_PENDING':
        return ar ? 'مستحق عند الاستلام' : 'Due on Delivery';
      case 'REFUNDED':
        return ar ? 'مسترد' : 'Refunded';
      case 'FAILED':
        return ar ? 'فشل الدفع' : 'Payment Failed';
      default:
        return ar ? 'قيد الانتظار' : 'Pending';
    }
  }

  statusLabel(status: OrderStatusCode): string {
    const ar = this.isAr();
    switch (status) {
      case 'PLACED':
        return ar ? 'تم استلام الطلب' : 'Order Placed';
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