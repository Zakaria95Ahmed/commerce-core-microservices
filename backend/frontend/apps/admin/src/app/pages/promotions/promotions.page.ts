import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminCouponDto,
  AdminStoreConfigApiService,
  DiscountTypeCode,
} from '../../services/admin-store-config-api.service';

@Component({
  selector: 'admin-promotions-page',
  imports: [FormsModule],
  templateUrl: './promotions.page.html',
  styleUrl: './promotions.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminPromotionsPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  private readonly api = inject(AdminStoreConfigApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly coupons = signal<readonly AdminCouponDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly saving = signal<boolean>(false);
  readonly editingId = signal<string | null>(null);

  readonly code = signal('');
  readonly titleAr = signal('');
  readonly titleEn = signal('');
  readonly discountType = signal<DiscountTypeCode>('PERCENTAGE');
  readonly discountValue = signal<string>('10');
  readonly currencyCode = signal<string>('EGP');
  readonly minOrderAmount = signal<string>('0');
  readonly maxDiscountAmount = signal<string>('');
  readonly usageLimit = signal<string>('');
  readonly active = signal<boolean>(true);

  async ngOnInit(): Promise<void> {
    await this.loadCoupons();
  }

  async loadCoupons(): Promise<void> {
    this.loading.set(true);
    try {
      this.coupons.set(await this.api.listCoupons());
    } finally {
      this.loading.set(false);
    }
  }

  startEdit(coupon: AdminCouponDto): void {
    this.editingId.set(coupon.id);
    this.code.set(coupon.code);
    this.titleAr.set(coupon.titleAr);
    this.titleEn.set(coupon.titleEn ?? '');
    this.discountType.set(coupon.discountType);
    this.discountValue.set(String(coupon.discountValue));
    this.currencyCode.set(coupon.currencyCode);
    this.minOrderAmount.set(String(coupon.minOrderAmount));
    this.maxDiscountAmount.set(coupon.maxDiscountAmount !== null ? String(coupon.maxDiscountAmount) : '');
    this.usageLimit.set(coupon.usageLimit !== null ? String(coupon.usageLimit) : '');
    this.active.set(coupon.active);
  }

  resetForm(): void {
    this.editingId.set(null);
    this.code.set('');
    this.titleAr.set('');
    this.titleEn.set('');
    this.discountType.set('PERCENTAGE');
    this.discountValue.set('10');
    this.currencyCode.set('EGP');
    this.minOrderAmount.set('0');
    this.maxDiscountAmount.set('');
    this.usageLimit.set('');
    this.active.set(true);
  }

  async onSubmit(): Promise<void> {
    const cleanCode = this.code().trim().toUpperCase();
    const val = Number.parseFloat(this.discountValue());
    const minOrder = Number.parseFloat(this.minOrderAmount() || '0');
    const maxDiscRaw = this.maxDiscountAmount().trim();
    const maxDisc = maxDiscRaw ? Number.parseFloat(maxDiscRaw) : null;
    const limitRaw = this.usageLimit().trim();
    const limit = limitRaw ? Number.parseInt(limitRaw, 10) : null;

    if (!cleanCode || !this.titleAr().trim() || Number.isNaN(val) || val <= 0) {
      this.toast.warning(this.i18n.t('errors.VALIDATION_FAILED'));
      return;
    }

    this.saving.set(true);
    try {
      const payload = {
        code: cleanCode,
        titleAr: this.titleAr().trim(),
        titleEn: this.titleEn().trim() || null,
        discountType: this.discountType(),
        discountValue: val,
        currencyCode: this.currencyCode(),
        minOrderAmount: Number.isNaN(minOrder) ? 0 : minOrder,
        maxDiscountAmount: maxDisc,
        usageLimit: limit,
        active: this.active(),
      };

      const id = this.editingId();
      if (id) {
        await this.api.updateCoupon(id, payload);
      } else {
        await this.api.createCoupon(payload);
      }

      this.toast.success(this.i18n.t('common.save'));
      this.resetForm();
      await this.loadCoupons();
    } finally {
      this.saving.set(false);
    }
  }

  async onDelete(coupon: AdminCouponDto): Promise<void> {
    const ok = window.confirm(
      this.isAr() ? `حذف القسيمة ${coupon.code} نهائيًا؟` : `Delete coupon ${coupon.code}?`
    );
    if (!ok) {
      return;
    }
    await this.api.deleteCoupon(coupon.id);
    this.toast.success(`${this.i18n.t('common.delete')}: ${coupon.code}`);
    if (this.editingId() === coupon.id) {
      this.resetForm();
    }
    await this.loadCoupons();
  }
}