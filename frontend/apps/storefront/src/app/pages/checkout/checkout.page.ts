import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import { StorefrontCartService } from '../../services/storefront-cart.service';
import { StorefrontConfigService } from '../../services/storefront-config.service';
import {
  PaymentMethodCode,
  StorefrontOrderApiService,
  StorefrontShippingZoneDto,
} from '../../services/storefront-order-api.service';

function createIdempotencyKey(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return `chk-${crypto.randomUUID()}`;
  }
  return `chk-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
}

@Component({
  selector: 'storefront-checkout-page',
  imports: [FormsModule, RouterLink],
  templateUrl: './checkout.page.html',
  styleUrl: './checkout.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontCheckoutPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly cart = inject(StorefrontCartService);
  readonly config = inject(StorefrontConfigService);
  private readonly orderApi = inject(StorefrontOrderApiService);
  private readonly toast = inject(ToastNotificationService);
  private readonly router = inject(Router);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly step = signal<1 | 2 | 3>(1);
  readonly submitting = signal<boolean>(false);
  readonly validationError = signal<string | null>(null);
  readonly shippingZones = signal<readonly StorefrontShippingZoneDto[]>([]);

  readonly customerName = signal('');
  readonly customerEmail = signal('');
  readonly customerPhone = signal('');
  readonly shippingCity = signal('');
  readonly shippingAddress = signal('');
  readonly shippingNotes = signal('');
  readonly paymentMethod = signal<PaymentMethodCode>('COD');

  private idempotencyKey = createIdempotencyKey();

  readonly matchedZone = computed<StorefrontShippingZoneDto | null>(() => {
    const city = this.shippingCity().trim().toLowerCase();
    if (!city) return null;
    for (const z of this.shippingZones()) {
      if (
        z.code.toLowerCase() === city ||
        z.nameAr.toLowerCase().includes(city) ||
        (z.nameEn && z.nameEn.toLowerCase().includes(city))
      ) {
        return z;
      }
      for (const token of z.cities) {
        const t = token.trim().toLowerCase();
        if (t && (city.includes(t) || t.includes(city))) {
          return z;
        }
      }
    }
    return null;
  });

  readonly discountAmount = computed(() => this.cart.appliedCoupon()?.discountAmount ?? 0);
  readonly discountedSubtotal = computed(() => Math.max(0, this.cart.subtotal() - this.discountAmount()));
  readonly effectiveFreeShippingThreshold = computed(
    () => this.matchedZone()?.freeShippingThreshold ?? this.config.freeShippingThreshold()
  );
  readonly shippingEstimate = computed(() => {
    const sub = this.discountedSubtotal();
    if (sub <= 0) return 0;
    const threshold = this.effectiveFreeShippingThreshold();
    if (threshold > 0 && sub >= threshold) return 0;
    return this.matchedZone()?.shippingFee ?? this.config.flatShippingFee();
  });
  readonly vatEstimate = computed(
    () => Math.round(this.discountedSubtotal() * (this.config.vatRatePercent() / 100) * 100) / 100
  );
  readonly totalEstimate = computed(
    () => this.discountedSubtotal() + this.shippingEstimate() + this.vatEstimate()
  );

  async ngOnInit(): Promise<void> {
    try {
      const zones = await this.orderApi.listShippingZones();
      this.shippingZones.set(zones);
    } catch {
      this.shippingZones.set([]);
    }
  }

  pickZoneCity(zone: StorefrontShippingZoneDto): void {
    const firstCity = zone.cities[0] ?? zone.name;
    this.shippingCity.set(firstCity);
  }

  goToStep2(): void {
    this.validationError.set(null);
    if (
      !this.customerName().trim() ||
      !this.customerEmail().trim() ||
      !this.customerPhone().trim() ||
      !this.shippingCity().trim() ||
      !this.shippingAddress().trim()
    ) {
      this.validationError.set(this.i18n.t('errors.VALIDATION_FAILED'));
      return;
    }
    this.step.set(2);
  }

  goToStep3(): void {
    this.validationError.set(null);
    this.step.set(3);
  }

  setPaymentMethod(method: PaymentMethodCode): void {
    this.paymentMethod.set(method);
  }

  async submitOrder(): Promise<void> {
    if (this.submitting() || this.cart.items().length === 0) {
      return;
    }

    this.submitting.set(true);
    this.validationError.set(null);
    try {
      const order = await this.orderApi.placeOrder(
        {
          customerName: this.customerName().trim(),
          customerEmail: this.customerEmail().trim(),
          customerPhone: this.customerPhone().trim(),
          shippingCity: this.shippingCity().trim(),
          shippingAddress: this.shippingAddress().trim(),
          shippingNotes: this.shippingNotes().trim() || null,
          couponCode: this.cart.appliedCoupon()?.code ?? null,
          paymentMethod: this.paymentMethod(),
          items: this.cart.items().map((i) => ({
            productId: i.productId,
            quantity: i.quantity,
          })),
        },
        this.idempotencyKey
      );

      this.orderApi.rememberPlacedOrder(order);
      this.cart.clear();
      this.idempotencyKey = createIdempotencyKey();
      this.toast.success(
        this.isAr()
          ? `تم تأكيد الطلب بنجاح: ${order.orderNumber}`
          : `Order placed successfully: ${order.orderNumber}`
      );
      await this.router.navigate(['/track', order.trackingCode]);
    } catch {
      this.validationError.set(
        this.isAr()
          ? 'تعذر إتمام الطلب. يرجى مراجعة البيانات أو المخزون المتاح.'
          : 'Unable to place order. Please check your details or available stock.'
      );
    } finally {
      this.submitting.set(false);
    }
  }
}