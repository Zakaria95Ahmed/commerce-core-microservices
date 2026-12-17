import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { I18nService } from './i18n.service';

describe('I18nService', () => {
  let service: I18nService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(I18nService);
  });

  it('defaults to Arabic (RTL) and switches cleanly to English (LTR)', () => {
    expect(service.locale()).toBe('ar');
    expect(service.direction()).toBe('rtl');
    expect(service.t('nav.home')).toBe('الرئيسية');

    service.setLocale('en');

    expect(service.locale()).toBe('en');
    expect(service.direction()).toBe('ltr');
    expect(document.documentElement.lang).toBe('en');
    expect(document.documentElement.dir).toBe('ltr');
    expect(service.t('nav.home')).toBe('Home');
  });

  it('interpolates parameters and translates backend error codes with fallback', () => {
    expect(service.t('orders.trackingCode', { code: 'ORD-991' })).toContain(
      'ORD-991'
    );
    expect(service.translateError('PRODUCT_FLAG_LIMIT_REACHED')).toContain(
      'للحد الأقصى'
    );
    expect(service.translateError('UNKNOWN_SERVER_CODE')).toBe(
      service.t('errors.UNEXPECTED_ERROR')
    );
  });

  it('enforces Latin digits (0-9) and ISO 4217 currency precision in Arabic locale', () => {
    service.setLocale('ar');

    const egpFormatted = service.formatMoney('400.5', 'EGP');
    const kwdFormatted = service.formatMoney('10.125', 'KWD');

    expect(egpFormatted).toMatch(/[0-9]/);
    expect(egpFormatted).not.toMatch(/[٠-٩]/);
    expect(egpFormatted).toContain('400.50');
    expect(egpFormatted).toContain('EGP');

    expect(kwdFormatted).toContain('10.125');
    expect(kwdFormatted).toContain('KWD');
  });
});