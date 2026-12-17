import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import { StorefrontCartService } from '../../services/storefront-cart.service';
import { StorefrontCatalogApiService } from '../../services/storefront-catalog-api.service';
import {
  StorefrontConfigService,
  ValidateCouponResultDto,
} from '../../services/storefront-config.service';

@Component({
  selector: 'storefront-cart-page',
  imports: [RouterLink],
  templateUrl: './cart.page.html',
  styleUrl: './cart.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontCartPageComponent {
  readonly i18n = inject(I18nService);
  readonly cart = inject(StorefrontCartService);
  readonly catalogApi = inject(StorefrontCatalogApiService);
  readonly config = inject(StorefrontConfigService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');

  readonly couponInput = signal('');
  readonly applyingCoupon = signal(false);
  readonly appliedCoupon = signal<ValidateCouponResultDto | null>(null);
  readonly couponError = signal<string | null>(null);

  readonly discountAmount = computed(() => {
    const applied = this.appliedCoupon();
    return applied && applied.valid ? applied.discountAmount : 0;
  });

  readonly discountedSubtotal = computed(() =>
    Math.max(0, this.cart.subtotal() - this.discountAmount())
  );

  readonly shippingEstimate = computed(() => {
    const sub = this.discountedSubtotal();
    if (sub <= 0) {
      return 0;
    }
    return sub >= this.config.freeShippingThreshold() ? 0 : this.config.flatShippingFee();
  });

  readonly vatEstimate = computed(() => {
    const rate = this.config.vatRatePercent() / 100;
    return Math.round(this.discountedSubtotal() * rate * 100) / 100;
  });

  readonly grandTotalEstimate = computed(
    () => this.discountedSubtotal() + this.shippingEstimate() + this.vatEstimate()
  );

  increment(productId: string, currentQty: number): void {
    this.cart.updateQuantity(productId, currentQty + 1);
    this.clearCouponOnCartChange();
  }

  decrement(productId: string, currentQty: number): void {
    this.cart.updateQuantity(productId, currentQty - 1);
    this.clearCouponOnCartChange();
  }

  remove(productId: string): void {
    this.cart.removeItem(productId);
    this.clearCouponOnCartChange();
  }

  async applyCoupon(): Promise<void> {
    const code = this.couponInput().trim();
    if (!code || this.cart.subtotal() <= 0) {
      return;
    }
    this.applyingCoupon.set(true);
    this.couponError.set(null);
    try {
      const res = await this.config.validateCoupon(code, this.cart.subtotal(), this.cart.currencyCode());
      if (res.valid) {
        this.appliedCoupon.set(res);
        this.toast.success(
          this.isAr() ? `تم تطبيق القسيمة ${res.code}` : `Coupon ${res.code} applied`
        );
      } else {
        this.appliedCoupon.set(null);
        this.couponError.set(this.translateCouponReason(res.reasonCode));
      }
    } catch {
      this.appliedCoupon.set(null);
      this.couponError.set(
        this.isAr() ? 'تعذر التحقق من القسيمة حاليًا.' : 'Unable to validate coupon right now.'
      );
    } finally {
      this.applyingCoupon.set(false);
    }
  }

  removeCoupon(): void {
    this.appliedCoupon.set(null);
    this.couponError.set(null);
    this.couponInput.set('');
  }

  private clearCouponOnCartChange(): void {
    if (this.appliedCoupon()) {
      this.appliedCoupon.set(null);
    }
  }

  private translateCouponReason(reason: string | null): string {
    const ar = this.isAr();
    switch (reason) {
      case 'COUPON_NOT_FOUND':
        return ar ? 'كود الخصم غير موجود.' : 'Coupon code not found.';
      case 'COUPON_INACTIVE_OR_EXPIRED':
        return ar ? 'القسيمة منتهية الصلاحية أو غير مفعّلة.' : 'Coupon is inactive or expired.';
      case 'COUPON_MIN_ORDER_NOT_MET':
        return ar ? 'قيمة الطلب أقل من الحد الأدنى المطلوب للقسيمة.' : 'Order subtotal is below coupon minimum.';
      default:
        return ar ? 'كود الخصم غير صالح لهذا الطلب.' : 'Coupon is not valid for this order.';
    }
  }
}