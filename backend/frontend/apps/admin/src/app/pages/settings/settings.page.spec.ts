import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ToastNotificationService } from '@frontend/ui';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminSettingsPageComponent } from './settings.page';

describe('AdminSettingsPageComponent (WCAG AA Theme Guard)', () => {
  let httpMock: HttpTestingController;
  let toast: ToastNotificationService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminSettingsPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
    toast = TestBed.inject(ToastNotificationService);
  });

  afterEach(() => {
    httpMock.verify();
    toast.clearAll();
  });

  it('blocks saving low-contrast colors that fail WCAG AA', async () => {
    const fixture = TestBed.createComponent(AdminSettingsPageComponent);
    fixture.detectChanges();

    httpMock.expectOne('http://localhost:8080/api/v1/admin/settings').flush({
      storeName: 'المتجر الإلكتروني الذكي',
      storeNameAr: 'المتجر الإلكتروني الذكي',
      storeNameEn: 'Smart Tech Store',
      tagline: null,
      taglineAr: null,
      taglineEn: null,
      supportEmail: 'support@store.eg',
      supportPhone: '+201004810818',
      whatsappNumber: null,
      defaultLocale: 'ar',
      defaultCurrency: 'EGP',
      themePreset: 'classic-red',
      themeMode: 'light',
      primaryColor: '#c81e1e',
      accentColor: '#15803d',
      freeShippingThreshold: 2000,
      flatShippingFee: 75,
      vatRatePercent: 14,
      updatedAt: '2026-12-14T00:00:00Z',
    });

    await fixture.whenStable();
    fixture.detectChanges();

    const comp = fixture.componentInstance;
    expect(comp.primaryMeetsAA()).toBe(true);

    // Light yellow on white fails WCAG AA
    comp.primaryColor.set('#ffffaa');
    expect(comp.primaryMeetsAA()).toBe(false);

    await comp.onSubmit();
    expect(toast.toasts()).toHaveLength(1);
    expect(toast.toasts()[0].type).toBe('warning');
  });
});