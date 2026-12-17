import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminPromotionsPageComponent } from './promotions.page';

describe('AdminPromotionsPageComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminPromotionsPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('loads coupons and creates a new coupon', async () => {
    const fixture = TestBed.createComponent(AdminPromotionsPageComponent);
    fixture.detectChanges();

    httpMock.expectOne('http://localhost:8080/api/v1/admin/promotions').flush([
      {
        id: 'cpn-1',
        code: 'WELCOME10',
        title: 'خصم 10%',
        titleAr: 'خصم 10%',
        titleEn: '10% Off',
        discountType: 'PERCENTAGE',
        discountValue: 10,
        currencyCode: 'EGP',
        minOrderAmount: 500,
        maxDiscountAmount: 500,
        usageLimit: 500,
        usedCount: 0,
        startsAt: null,
        endsAt: null,
        active: true,
        createdAt: '2026-12-14T00:00:00Z',
        updatedAt: '2026-12-14T00:00:00Z',
      },
    ]);

    await fixture.whenStable();
    fixture.detectChanges();

    const comp = fixture.componentInstance;
    expect(comp.coupons()).toHaveLength(1);

    comp.code.set('EID20');
    comp.titleAr.set('خصم العيد 20%');
    comp.discountValue.set('20');

    const submitPromise = comp.onSubmit();
    const postReq = httpMock.expectOne('http://localhost:8080/api/v1/admin/promotions');
    expect(postReq.request.method).toBe('POST');
    postReq.flush({
      id: 'cpn-2',
      code: 'EID20',
      title: 'خصم العيد 20%',
      titleAr: 'خصم العيد 20%',
      titleEn: null,
      discountType: 'PERCENTAGE',
      discountValue: 20,
      currencyCode: 'EGP',
      minOrderAmount: 0,
      maxDiscountAmount: null,
      usageLimit: null,
      usedCount: 0,
      startsAt: null,
      endsAt: null,
      active: true,
      createdAt: '2026-12-14T00:00:00Z',
      updatedAt: '2026-12-14T00:00:00Z',
    });

    await Promise.resolve();
    httpMock.expectOne('http://localhost:8080/api/v1/admin/promotions').flush([]);
    await submitPromise;
    expect(comp.code()).toBe('');
  });
});