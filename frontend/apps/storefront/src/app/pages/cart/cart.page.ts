import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import { StorefrontCartService } from '../../services/storefront-cart.service';
import { StorefrontCatalogApiService } from '../../services/storefront-catalog-api.service';
import { StorefrontConfigService } from '../../services/storefront-config.service';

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
  readonly couponInput = signal(this.cart.appliedCoupon()?.code ?? '');
  readonly applyingCoupon = signal(false);
  readonly appliedCoupon = this.cart.appliedCoupon;
  readonly couponError = signal<string | null>(null);

  readonly discountAmount = computed(() => this.cart.appliedCoupon()?.discountAmount ?? 0);
  readonly discountedSubtotal = computed(() => Math.max(0, this.cart.subtotal() - this.discountAmount()));
  readonly shippingEstimate = computed(() => {
    const sub = this.discountedSubtotal();
    return sub <= 0 ? 0 : sub >= this.config.freeShippingThreshold() ? 0 : this.config.flatShippingFee();
  });
  readonly vatEstimate = computed(() => Math.round(this.discountedSubtotal() * (this.config.vatRatePercent() / 100) * 100) / 100);
  readonly grandTotalEstimate = computed(() => this.discountedSubtotal() + this.shippingEstimate() + this.vatEstimate());

  increment(productId: string, currentQty: number): void {
    this.cart.updateQuantity(productId, currentQty + 1);
  }

  decrement(productId: string, currentQty: number): void {
    this.cart.updateQuantity(productId, currentQty - 1);
  }

  remove(productId: string): void {
    this.cart.removeItem(productId);
  }

  async applyCoupon(): Promise<void> {
    const code = this.couponInput().trim();
    if (!code || this.cart.subtotal() <= 0) { return; }
    this.applyingCoupon.set(true);
    this.couponError.set(null);
    try {
      const res = await this.config.validateCoupon(code, this.cart.subtotal(), this.cart.currencyCode());
      if (res.valid) {
        this.cart.setAppliedCoupon({
          code: res.code,
          title: res.title,
          discountAmount: res.discountAmount,
        });
        this.toast.success(this.isAr() ? `تم تطبيق القسيمة ${res.code}` : `Coupon ${res.code} applied`);
      } else {
        this.cart.setAppliedCoupon(null);
        this.couponError.set(this.isAr() ? 'كود الخصم غير صالح لهذا الطلب.' : 'Coupon is not valid for this order.');
      }
    } catch {
      this.cart.setAppliedCoupon(null);
      this.couponError.set(this.isAr() ? 'تعذر التحقق من القسيمة حاليًا.' : 'Unable to validate coupon right now.');
    } finally {
      this.applyingCoupon.set(false);
    }
  }

  removeCoupon(): void {
    this.cart.setAppliedCoupon(null);
    this.couponError.set(null);
    this.couponInput.set('');
  }
}