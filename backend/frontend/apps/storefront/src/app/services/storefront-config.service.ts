import { DOCUMENT, isPlatformBrowser } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Injectable, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { firstValueFrom } from 'rxjs';

export interface PublicCurrencyDto {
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
}

export interface PublicStoreSettingsDto {
  readonly storeName: string;
  readonly storeNameAr: string;
  readonly storeNameEn: string;
  readonly tagline: string | null;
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
}

export interface ValidateCouponResultDto {
  readonly valid: boolean;
  readonly code: string;
  readonly title: string | null;
  readonly discountType: 'PERCENTAGE' | 'FIXED_AMOUNT' | null;
  readonly discountValue: number | null;
  readonly discountAmount: number;
  readonly finalSubtotal: number;
  readonly currencyCode: string;
  readonly reasonCode: string | null;
}

const API_BASE = 'http://localhost:8080';
const CURRENCY_STORAGE_KEY = 'ecom_selected_currency_v1';

const DEFAULT_CURRENCIES: readonly PublicCurrencyDto[] = [
  {
    code: 'EGP',
    name: 'جنيه مصري',
    nameAr: 'جنيه مصري',
    nameEn: 'Egyptian Pound',
    symbol: 'ج.م',
    symbolAr: 'ج.م',
    symbolEn: 'EGP',
    decimalPlaces: 2,
    rateFromBase: 1,
    baseCurrency: true,
    active: true,
  },
];

@Injectable({ providedIn: 'root' })
export class StorefrontConfigService {
  private readonly http = inject(HttpClient);
  private readonly i18n = inject(I18nService);
  private readonly platformId = inject(PLATFORM_ID);
  private readonly document = inject(DOCUMENT);

  private readonly _currencies = signal<readonly PublicCurrencyDto[]>(DEFAULT_CURRENCIES);
  private readonly _selectedCode = signal<string>(this.loadInitialCurrencyCode());
  private readonly _settings = signal<PublicStoreSettingsDto | null>(null);

  readonly currencies = this._currencies.asReadonly();
  readonly selectedCurrencyCode = this._selectedCode.asReadonly();
  readonly settings = this._settings.asReadonly();

  readonly activeCurrency = computed(
    () =>
      this._currencies().find((c) => c.code === this._selectedCode()) ??
      this._currencies()[0] ??
      DEFAULT_CURRENCIES[0]
  );

  readonly storeBrandName = computed(() => {
    const s = this._settings();
    if (!s) {
      return this.i18n.t('common.brandName');
    }
    return this.i18n.locale() === 'ar' ? s.storeNameAr : s.storeNameEn;
  });

  readonly freeShippingThreshold = computed(() => this._settings()?.freeShippingThreshold ?? 2000);
  readonly flatShippingFee = computed(() => this._settings()?.flatShippingFee ?? 75);
  readonly vatRatePercent = computed(() => this._settings()?.vatRatePercent ?? 14);

  async loadPublicConfig(): Promise<void> {
    try {
      const [currencies, settings] = await Promise.all([
        firstValueFrom(this.http.get<readonly PublicCurrencyDto[]>(`${API_BASE}/api/v1/currencies`)),
        firstValueFrom(this.http.get<PublicStoreSettingsDto>(`${API_BASE}/api/v1/settings/public`)),
      ]);
      if (currencies.length > 0) {
        this._currencies.set(currencies);
        if (!currencies.some((c) => c.code === this._selectedCode())) {
          this._selectedCode.set(settings.defaultCurrency || currencies[0].code);
        }
      }
      this._settings.set(settings);
      if (isPlatformBrowser(this.platformId)) {
        this.document.documentElement.style.setProperty('--color-primary', settings.primaryColor);
        this.document.documentElement.style.setProperty('--color-accent', settings.accentColor);
      }
    } catch {
      // Fall back silently to defaults if API is unavailable during SSR/offline
    }
  }

  selectCurrency(code: string): void {
    const clean = code.trim().toUpperCase();
    if (!this._currencies().some((c) => c.code === clean)) {
      return;
    }
    this._selectedCode.set(clean);
    if (isPlatformBrowser(this.platformId)) {
      try {
        localStorage.setItem(CURRENCY_STORAGE_KEY, clean);
      } catch {
        // ignore storage errors
      }
    }
  }

  setCurrenciesForTest(list: readonly PublicCurrencyDto[]): void {
    this._currencies.set(list);
  }

  convertFromBase(amountInBase: number): number {
    const cur = this.activeCurrency();
    const factor = Math.pow(10, cur.decimalPlaces);
    return Math.round(amountInBase * cur.rateFromBase * factor) / factor;
  }

  formatFromBase(amountInBase: number): string {
    const cur = this.activeCurrency();
    const converted = this.convertFromBase(amountInBase);
    const formatted = new Intl.NumberFormat('en-US', {
      minimumFractionDigits: cur.decimalPlaces,
      maximumFractionDigits: cur.decimalPlaces,
    }).format(converted);
    const sym = this.i18n.locale() === 'ar' ? cur.symbolAr : cur.symbolEn;
    return `${formatted} ${sym}`;
  }

  validateCoupon(code: string, subtotalInBase: number, currencyCode = 'EGP'): Promise<ValidateCouponResultDto> {
    return firstValueFrom(
      this.http.post<ValidateCouponResultDto>(`${API_BASE}/api/v1/promotions/validate`, {
        code: code.trim().toUpperCase(),
        subtotalAmount: subtotalInBase,
        currencyCode,
      })
    );
  }

  private loadInitialCurrencyCode(): string {
    if (!isPlatformBrowser(this.platformId)) {
      return 'EGP';
    }
    try {
      return localStorage.getItem(CURRENCY_STORAGE_KEY) || 'EGP';
    } catch {
      return 'EGP';
    }
  }
}