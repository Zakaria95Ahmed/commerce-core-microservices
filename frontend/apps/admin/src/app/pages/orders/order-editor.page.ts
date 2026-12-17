import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import { AdminCatalogApiService, AdminProductDto } from '../../services/admin-catalog-api.service';
import { AdminOrderApiService, AdminPaymentMethod } from '../../services/admin-order-api.service';

interface DraftOrderLine {
  readonly productId: string;
  readonly quantity: number;
}

@Component({
  selector: 'admin-order-editor-page',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="max-w-4xl mx-auto space-y-5 text-start">
      <div class="flex items-center justify-between gap-3">
        <h1 class="text-xl font-extrabold text-[var(--color-text)]">
          {{ isAr() ? 'إضافة طلب جديد' : 'Create New Order' }}
        </h1>
        <a routerLink="/orders" class="h-9 px-4 rounded-lg border border-[var(--color-border)] bg-[var(--color-card)] text-xs font-bold inline-flex items-center">
          {{ i18n.t('common.back') }}
        </a>
      </div>

      @if (loadingProducts()) {
        <p class="p-10 text-center text-sm text-[var(--color-text-muted)] cz-admin-card rounded-xl">{{ i18n.t('common.loading') }}</p>
      } @else {
        <form class="cz-admin-card rounded-2xl p-6 space-y-6" (submit)="$event.preventDefault(); onSubmit()">
          <!-- Customer & Shipping Info -->
          <div class="space-y-3">
            <h2 class="text-sm font-extrabold text-[var(--color-text)]">{{ isAr() ? 'بيانات العميل والشحن' : 'Customer & Shipping Details' }}</h2>
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
              <div class="space-y-1.5">
                <label for="ord-name" class="block font-bold">{{ isAr() ? 'اسم العميل *' : 'Customer Name *' }}</label>
                <input id="ord-name" type="text" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm" [value]="customerName()" (input)="customerName.set($any($event.target).value)" />
              </div>
              <div class="space-y-1.5">
                <label for="ord-email" class="block font-bold">{{ isAr() ? 'البريد الإلكتروني *' : 'Email *' }}</label>
                <input id="ord-email" type="email" dir="ltr" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm numeric-isolate" [value]="customerEmail()" (input)="customerEmail.set($any($event.target).value)" />
              </div>
              <div class="space-y-1.5">
                <label for="ord-phone" class="block font-bold">{{ isAr() ? 'رقم الهاتف *' : 'Phone *' }}</label>
                <input id="ord-phone" type="tel" dir="ltr" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm numeric-isolate" [value]="customerPhone()" (input)="customerPhone.set($any($event.target).value)" />
              </div>
              <div class="space-y-1.5">
                <label for="ord-city" class="block font-bold">{{ isAr() ? 'المدينة / المحافظة *' : 'City *' }}</label>
                <input id="ord-city" type="text" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm" [value]="shippingCity()" (input)="shippingCity.set($any($event.target).value)" />
              </div>
              <div class="md:col-span-2 space-y-1.5">
                <label for="ord-addr" class="block font-bold">{{ isAr() ? 'عنوان التوصيل *' : 'Shipping Address *' }}</label>
                <input id="ord-addr" type="text" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm" [value]="shippingAddress()" (input)="shippingAddress.set($any($event.target).value)" />
              </div>
              <div class="space-y-1.5">
                <label for="ord-pay" class="block font-bold">{{ isAr() ? 'طريقة الدفع' : 'Payment Method' }}</label>
                <select id="ord-pay" class="w-full h-10 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs font-bold" [value]="paymentMethod()" (change)="paymentMethod.set($any($event.target).value)">
                  <option value="COD">{{ isAr() ? 'الدفع عند الاستلام (COD)' : 'Cash on Delivery (COD)' }}</option>
                  <option value="CARD_SANDBOX">{{ isAr() ? 'بطاقة بنكية (Sandbox)' : 'Bank Card (Sandbox)' }}</option>
                </select>
              </div>
              <div class="space-y-1.5">
                <label for="ord-coupon" class="block font-bold">{{ isAr() ? 'كود خصم (اختياري)' : 'Coupon Code (Optional)' }}</label>
                <input id="ord-coupon" type="text" dir="ltr" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm font-mono uppercase numeric-isolate" [value]="couponCode()" (input)="couponCode.set($any($event.target).value)" />
              </div>
              <div class="md:col-span-2 space-y-1.5">
                <label for="ord-notes" class="block font-bold">{{ isAr() ? 'ملاحظات الشحن' : 'Shipping Notes' }}</label>
                <input id="ord-notes" type="text" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs" [value]="shippingNotes()" (input)="shippingNotes.set($any($event.target).value)" />
              </div>
            </div>
          </div>

          <!-- Order Items -->
          <div class="space-y-3 pt-4 border-t border-[var(--color-border)]">
            <div class="flex items-center justify-between gap-2">
              <h2 class="text-sm font-extrabold text-[var(--color-text)]">{{ isAr() ? 'منتجات الطلب' : 'Order Items' }}</h2>
              <button type="button" class="h-8 px-3 rounded-lg bg-[#2563eb] hover:bg-[#1d4ed8] text-white text-xs font-bold cursor-pointer" (click)="addLine()">
                + {{ isAr() ? 'إضافة منتج' : 'Add Item' }}
              </button>
            </div>

            <div class="space-y-2.5">
              @for (line of lines(); track $index; let idx = $index) {
                <div class="flex flex-wrap items-center gap-2.5 p-3 rounded-xl bg-[var(--color-surface)] border border-[var(--color-border)]">
                  <select
                    class="flex-1 min-w-52 h-10 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-card)] text-xs font-semibold"
                    [value]="line.productId"
                    (change)="updateLineProduct(idx, $any($event.target).value)"
                  >
                    @for (p of availableProducts(); track p.id) {
                      <option [value]="p.id">
                        {{ p.name }} — {{ i18n.formatMoney(p.effectivePrice, p.currencyCode) }} ({{ isAr() ? 'المخزون:' : 'Stock:' }} {{ p.stockQuantity }})
                      </option>
                    }
                  </select>

                  <input
                    type="number"
                    min="1"
                    class="w-24 h-10 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-card)] text-xs font-bold text-center numeric-isolate"
                    [value]="line.quantity"
                    (input)="updateLineQty(idx, +$any($event.target).value || 1)"
                  />

                  @if (lines().length > 1) {
                    <button type="button" class="h-10 px-3 rounded-lg bg-[#e93d5d] text-white text-xs font-bold cursor-pointer" (click)="removeLine(idx)">✕</button>
                  }
                </div>
              }
            </div>

            <div class="p-3.5 rounded-xl bg-[var(--color-surface)] border border-[var(--color-border)] flex items-center justify-between text-xs numeric-isolate">
              <span class="font-bold text-[var(--color-text-muted)]">{{ isAr() ? 'المجموع الفرعي التقديري (قبل الشحن والضريبة):' : 'Estimated Subtotal (before shipping & VAT):' }}</span>
              <span class="text-base font-extrabold text-[var(--color-primary)]">{{ i18n.formatMoney(estimatedSubtotal(), 'EGP') }}</span>
            </div>
          </div>

          <div class="flex items-center justify-end gap-2.5 pt-3 border-t border-[var(--color-border)]">
            <a routerLink="/orders" class="h-10 px-5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs font-bold inline-flex items-center">{{ i18n.t('common.cancel') }}</a>
            <button type="submit" [disabled]="saving() || availableProducts().length === 0" class="h-10 px-6 rounded-lg bg-[#16b57c] hover:bg-[#119c6a] text-white text-xs font-bold cursor-pointer disabled:opacity-50">
              {{ saving() ? i18n.t('common.loading') : (isAr() ? 'تأكيد وإنشاء الطلب' : 'Create Order') }}
            </button>
          </div>
        </form>
      }
    </section>
  `,
})
export class AdminOrderEditorPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  private readonly catalogApi = inject(AdminCatalogApiService);
  private readonly orderApi = inject(AdminOrderApiService);
  private readonly toast = inject(ToastNotificationService);
  private readonly router = inject(Router);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly availableProducts = signal<readonly AdminProductDto[]>([]);
  readonly loadingProducts = signal<boolean>(true);
  readonly saving = signal<boolean>(false);

  readonly customerName = signal('');
  readonly customerEmail = signal('');
  readonly customerPhone = signal('');
  readonly shippingCity = signal('');
  readonly shippingAddress = signal('');
  readonly shippingNotes = signal('');
  readonly couponCode = signal('');
  readonly paymentMethod = signal<AdminPaymentMethod>('COD');
  readonly lines = signal<readonly DraftOrderLine[]>([]);

  readonly estimatedSubtotal = computed(() => {
    const byId = new Map(this.availableProducts().map((p) => [p.id, p]));
    return this.lines().reduce((sum, l) => {
      const prod = byId.get(l.productId);
      return sum + (prod ? prod.effectivePrice * l.quantity : 0);
    }, 0);
  });

  async ngOnInit(): Promise<void> {
    this.loadingProducts.set(true);
    try {
      const page = await this.catalogApi.listProducts({ size: 100 });
      const inStock = page.items.filter((p) => p.stockQuantity > 0 && !p.deleted);
      this.availableProducts.set(inStock);
      if (inStock.length > 0) {
        this.lines.set([{ productId: inStock[0].id, quantity: 1 }]);
      }
    } finally {
      this.loadingProducts.set(false);
    }
  }

  addLine(): void {
    const first = this.availableProducts()[0];
    if (!first) return;
    this.lines.update((list) => [...list, { productId: first.id, quantity: 1 }]);
  }

  removeLine(index: number): void {
    this.lines.update((list) => list.filter((_, i) => i !== index));
  }

  updateLineProduct(index: number, productId: string): void {
    this.lines.update((list) => list.map((l, i) => (i === index ? { ...l, productId } : l)));
  }

  updateLineQty(index: number, quantity: number): void {
    const safe = Math.max(1, quantity);
    this.lines.update((list) => list.map((l, i) => (i === index ? { ...l, quantity: safe } : l)));
  }

  async onSubmit(): Promise<void> {
    const ar = this.isAr();
    if (
      !this.customerName().trim() ||
      !this.customerEmail().trim() ||
      !this.customerPhone().trim() ||
      !this.shippingCity().trim() ||
      !this.shippingAddress().trim() ||
      this.lines().length === 0
    ) {
      this.toast.warning(ar ? 'يرجى استكمال جميع حقول العميل والشحن واختيار منتج واحد على الأقل.' : 'Please complete customer/shipping fields and select at least one item.');
      return;
    }

    this.saving.set(true);
    try {
      const created = await this.orderApi.createOrder({
        customerName: this.customerName().trim(),
        customerEmail: this.customerEmail().trim(),
        customerPhone: this.customerPhone().trim(),
        shippingCity: this.shippingCity().trim(),
        shippingAddress: this.shippingAddress().trim(),
        shippingNotes: this.shippingNotes().trim() || null,
        couponCode: this.couponCode().trim() || null,
        paymentMethod: this.paymentMethod(),
        items: this.lines(),
      });
      this.toast.success(
        ar ? `تم إنشاء الطلب بنجاح: ${created.orderNumber}` : `Order created: ${created.orderNumber}`
      );
      await this.router.navigate(['/orders']);
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.saving.set(false);
    }
  }
}