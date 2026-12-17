import { DOCUMENT } from '@angular/common';
import { Injectable, computed, inject, signal } from '@angular/core';
import { ar, TranslationDictionary } from './dictionaries/ar';
import { en } from './dictionaries/en';
import {
  ApiErrorCode,
  NestedKeyOf,
  SupportedLocale,
  TextDirection,
  TranslationParams,
  Widen,
} from './i18n.types';

export type TranslationKey = NestedKeyOf<TranslationDictionary>;

const DICTIONARIES: Record<SupportedLocale, Widen<TranslationDictionary>> = {
  ar,
  en,
};

const INTL_LOCALES: Record<SupportedLocale, string> = {
  ar: 'ar-EG-u-nu-latn-ca-gregory',
  en: 'en-US-u-nu-latn-ca-gregory',
};

@Injectable({ providedIn: 'root' })
export class I18nService {
  private readonly document = inject(DOCUMENT);

  private readonly _locale = signal<SupportedLocale>('ar');

  readonly locale = this._locale.asReadonly();
  readonly direction = computed<TextDirection>(() =>
    this._locale() === 'ar' ? 'rtl' : 'ltr'
  );
  readonly isRtl = computed(() => this.direction() === 'rtl');
  readonly dictionary = computed(() => DICTIONARIES[this._locale()]);

  setLocale(locale: SupportedLocale): void {
    this._locale.set(locale);
    this.syncDocumentAttributes(locale);
  }

  toggleLocale(): void {
    this.setLocale(this._locale() === 'ar' ? 'en' : 'ar');
  }

  t(key: TranslationKey, params?: TranslationParams): string {
    const raw = this.resolveKey(this.dictionary(), key);
    if (!params) {
      return raw;
    }
    return Object.entries(params).reduce(
      (acc, [paramKey, paramValue]) =>
        acc.replaceAll(`{{${paramKey}}}`, String(paramValue)),
      raw
    );
  }

  translateError(code: string | null | undefined): string {
    const errorDict = this.dictionary().errors as Record<string, string>;
    if (code && Object.prototype.hasOwnProperty.call(errorDict, code)) {
      return errorDict[code as ApiErrorCode];
    }
    return this.dictionary().errors.UNEXPECTED_ERROR;
  }

  formatNumber(value: number, options?: Intl.NumberFormatOptions): string {
    return new Intl.NumberFormat(INTL_LOCALES[this._locale()], options).format(
      value
    );
  }

  formatMoney(
    amount: number | string,
    currencyCode = 'EGP',
    options?: Intl.NumberFormatOptions
  ): string {
    const numericAmount =
      typeof amount === 'string' ? Number.parseFloat(amount) : amount;
    if (Number.isNaN(numericAmount)) {
      return `0 ${currencyCode}`;
    }
    return new Intl.NumberFormat(INTL_LOCALES[this._locale()], {
      style: 'currency',
      currency: currencyCode.toUpperCase(),
      currencyDisplay: 'code',
      ...options,
    }).format(numericAmount);
  }

  formatDate(
    date: Date | string | number,
    options: Intl.DateTimeFormatOptions = {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
    }
  ): string {
    const parsed = date instanceof Date ? date : new Date(date);
    return new Intl.DateTimeFormat(
      INTL_LOCALES[this._locale()],
      options
    ).format(parsed);
  }

  pluralCategory(count: number): Intl.LDMLPluralRule {
    return new Intl.PluralRules(INTL_LOCALES[this._locale()]).select(count);
  }

  private syncDocumentAttributes(locale: SupportedLocale): void {
    const htmlElement = this.document?.documentElement;
    if (!htmlElement) {
      return;
    }
    htmlElement.lang = locale;
    htmlElement.dir = locale === 'ar' ? 'rtl' : 'ltr';
  }

  private resolveKey(
    dict: Widen<TranslationDictionary>,
    key: TranslationKey
  ): string {
    const segments = key.split('.');
    let current: unknown = dict;
    for (const segment of segments) {
      if (
        typeof current === 'object' &&
        current !== null &&
        segment in current
      ) {
        current = (current as Record<string, unknown>)[segment];
      } else {
        return key;
      }
    }
    return typeof current === 'string' ? current : key;
  }
}