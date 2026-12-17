import { resolveApiBaseUrl } from '@frontend/platform-http';
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export type DiscountTypeCode = 'PERCENTAGE' | 'FIXED_AMOUNT';

export interface AdminCouponDto {
  readonly id: string;
  readonly code: string;
  readonly title: string;
  readonly titleAr: string;
  readonly titleEn: string | null;
  readonly discountType: DiscountTypeCode;
  readonly discountValue: number;
  readonly currencyCode: string;
  readonly minOrderAmount: number;
  readonly maxDiscountAmount: number | null;
  readonly usageLimit: number | null;
  readonly usedCount: number;
  readonly startsAt: string | null;
  readonly endsAt: string | null;
  readonly active: boolean;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface SaveCouponPayload {
  readonly code: string;
  readonly titleAr: string;
  readonly titleEn?: string | null;
  readonly discountType: DiscountTypeCode;
  readonly discountValue: number;
  readonly currencyCode: string;
  readonly minOrderAmount: number;
  readonly maxDiscountAmount?: number | null;
  readonly usageLimit?: number | null;
  readonly startsAt?: string | null;
  readonly endsAt?: string | null;
  readonly active: boolean;
}

export interface AdminCurrencyDto {
  readonly code: string;
  readonly name: string;
  readonly nameAr: string;
  readonly nameEn: string;
  readonly symbol: string;
  readonly symbolAr: string;
  readonly symbolEn: string;
  readonly decimalPlaces: number;
  readonly rateFromBase: number;
  readonly baseCurrency: boolean;
  readonly active: boolean;
  readonly updatedAt: string;
}

export interface AdminStoreSettingsDto {
  readonly storeName: string;
  readonly storeNameAr: string;
  readonly storeNameEn: string;
  readonly tagline: string | null;
  readonly taglineAr: string | null;
  readonly taglineEn: string | null;
  readonly supportEmail: string;
  readonly supportPhone: string;
  readonly whatsappNumber: string | null;
  readonly defaultLocale: string;
  readonly defaultCurrency: string;
  readonly themePreset: string;
  readonly themeMode: string;
  readonly primaryColor: string;
  readonly accentColor: string;
  readonly freeShippingThreshold: number;
  readonly flatShippingFee: number;
  readonly vatRatePercent: number;
  readonly updatedAt: string;
}

export interface UpdateStoreSettingsPayload {
  readonly storeNameAr: string;
  readonly storeNameEn: string;
  readonly taglineAr?: string | null;
  readonly taglineEn?: string | null;
  readonly supportEmail: string;
  readonly supportPhone: string;
  readonly whatsappNumber?: string | null;
  readonly defaultLocale: string;
  readonly defaultCurrency: string;
  readonly themePreset: string;
  readonly themeMode: string;
  readonly primaryColor: string;
  readonly accentColor: string;
  readonly freeShippingThreshold: number;
  readonly flatShippingFee: number;
  readonly vatRatePercent: number;
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class AdminStoreConfigApiService {
  private readonly http = inject(HttpClient);

  listCoupons(): Promise<readonly AdminCouponDto[]> {
    return firstValueFrom(
      this.http.get<readonly AdminCouponDto[]>(`${API_BASE}/api/v1/admin/promotions`)
    );
  }

  createCoupon(payload: SaveCouponPayload): Promise<AdminCouponDto> {
    return firstValueFrom(
      this.http.post<AdminCouponDto>(`${API_BASE}/api/v1/admin/promotions`, payload)
    );
  }

  updateCoupon(id: string, payload: SaveCouponPayload): Promise<AdminCouponDto> {
    return firstValueFrom(
      this.http.put<AdminCouponDto>(`${API_BASE}/api/v1/admin/promotions/${id}`, payload)
    );
  }

  deleteCoupon(id: string): Promise<void> {
    return firstValueFrom(
      this.http.delete<void>(`${API_BASE}/api/v1/admin/promotions/${id}`)
    );
  }

  listCurrencies(): Promise<readonly AdminCurrencyDto[]> {
    return firstValueFrom(
      this.http.get<readonly AdminCurrencyDto[]>(`${API_BASE}/api/v1/admin/currencies`)
    );
  }

  updateCurrency(code: string, rateFromBase: number, active: boolean): Promise<AdminCurrencyDto> {
    return firstValueFrom(
      this.http.put<AdminCurrencyDto>(`${API_BASE}/api/v1/admin/currencies/${code}`, {
        rateFromBase,
        active,
      })
    );
  }

  getSettings(): Promise<AdminStoreSettingsDto> {
    return firstValueFrom(
      this.http.get<AdminStoreSettingsDto>(`${API_BASE}/api/v1/admin/settings`)
    );
  }

  updateSettings(payload: UpdateStoreSettingsPayload): Promise<AdminStoreSettingsDto> {
    return firstValueFrom(
      this.http.put<AdminStoreSettingsDto>(`${API_BASE}/api/v1/admin/settings`, payload)
    );
  }
}