import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { StorefrontCartService } from '../../services/storefront-cart.service';
import { StorefrontConfigService } from '../../services/storefront-config.service';
import { StorefrontCartPageComponent } from './cart.page';

describe('StorefrontCartPageComponent (Coupons & Multi-Currency)', () => {
  let httpMock: HttpTestingController;
  let cart: StorefrontCartService;
  let config: StorefrontConfigService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [StorefrontCartPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    httpMock = TestBed.inject(HttpTestingController);
    cart = TestBed.inject(StorefrontCartService);
    config = TestBed.inject(StorefrontConfigService);
    cart.clear();
  });

  afterEach(() => {
    httpMock.verify();
    cart.clear();
  });

  it('applies WELCOME10 coupon and formats KWD with 3 decimal places', async () => {
    cart.addProduct(
      {
        id: 'p-1',
        sku: 'SW-PRO-001',
        slug: 'smart-watch-ultra-pro',
        categoryId: 1,
        categorySlug: 'smart-watches',
        categoryName: 'ساعات ذكية',
        name: 'ساعة ذكية ألترا برو',
        shortDescription: null,
        description: null,
        specifications: null,
        originalPrice: 2450,
        promoPrice: 2000,
        effectivePrice: 2000,
        currencyCode: 'EGP',
        onPromo: true,
        inStock: true,
        stockQuantity: 10,
        primaryImageUrl: null,
        flags: { bestDeal: true, adOne: false, featured: false, trending: true },
      },
      1
    );

    const fixture = TestBed.createComponent(StorefrontCartPageComponent);
    const comp = fixture.componentInstance;
    comp.couponInput.set('WELCOME10');

    const applyPromise = comp.applyCoupon();
    const req = httpMock.expectOne('http://localhost:8080/api/v1/promotions/validate');
    expect(req.request.method).toBe('POST');
    req.flush({
      valid: true,
      code: 'WELCOME10',
      title: 'خصم 10%',
      discountType: 'PERCENTAGE',
      discountValue: 10,
      discountAmount: 200,
      finalSubtotal: 1800,
      currencyCode: 'EGP',
      reasonCode: null,
    });

    await applyPromise;
    expect(comp.discountAmount()).toBe(200);
    expect(comp.discountedSubtotal()).toBe(1800);

    // Verify 3-decimal currency formatting (KWD)
    config.setCurrenciesForTest([
      {
        code: 'KWD',
        name: 'دينار كويتي',
        nameAr: 'دينار كويتي',
        nameEn: 'Kuwaiti Dinar',
        symbol: 'د.ك',
        symbolAr: 'د.ك',
        symbolEn: 'KWD',
        decimalPlaces: 3,
        rateFromBase: 0.00615,
        baseCurrency: false,
        active: true,
      },
    ]);
    config.selectCurrency('KWD');
    expect(config.formatFromBase(1000)).toContain('6.150');
  });
});