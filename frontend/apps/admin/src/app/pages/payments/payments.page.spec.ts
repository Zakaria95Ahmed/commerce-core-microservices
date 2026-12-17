import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthStateService } from '@frontend/platform-auth';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AdminPaymentsPageComponent } from './payments.page';

describe('AdminPaymentsPageComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminPaymentsPageComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: AuthStateService,
          useValue: {
            user: signal({
              id: 'u-1',
              username: 'superadmin',
              fullName: 'Super Admin',
              roles: ['SUPER_ADMIN'],
              permissions: ['order:read', 'order:status:update', 'order:export'],
            }),
            hasPermission: () => true,
          },
        },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    vi.restoreAllMocks();
  });

  it('loads payment transactions & providers and processes a refund', async () => {
    const fixture = TestBed.createComponent(AdminPaymentsPageComponent);
    const comp = fixture.componentInstance;

    const initPromise = comp.ngOnInit();

    const listReq = httpMock.expectOne((r) => r.method === 'GET' && r.url.endsWith('/api/v1/admin/payments'));
    listReq.flush({
      items: [
        {
          id: 'tx-1',
          orderId: 'ord-1',
          orderNumber: 'ORD-1001',
          paymentMethod: 'CARD_SANDBOX',
          status: 'PAID',
          amount: 500,
          currencyCode: 'EGP',
          providerReference: 'PAY-1001',
          refundReason: null,
          refundedAt: null,
          createdAt: '2026-12-17T10:00:00Z',
          updatedAt: '2026-12-17T10:00:00Z',
        },
      ],
      page: 0,
      size: 30,
      totalElements: 1,
      totalPages: 1,
    });

    const provReq = httpMock.expectOne((r) => r.method === 'GET' && r.url.endsWith('/api/v1/admin/payments/providers'));
    provReq.flush([
      {
        code: 'COD',
        displayNameAr: 'الدفع عند الاستلام',
        displayNameEn: 'Cash on Delivery',
        market: 'GLOBAL',
        mode: 'LIVE',
        enabled: true,
        configured: true,
        supportedMethods: ['COD'],
      },
      {
        code: 'PAYMOB_EG',
        displayNameAr: 'باي موب مصر',
        displayNameEn: 'Paymob Egypt',
        market: 'EG',
        mode: 'NOT_CONFIGURED',
        enabled: false,
        configured: false,
        supportedMethods: ['CARD', 'WALLET'],
      },
    ]);

    await initPromise;
    expect(comp.transactions().length).toBe(1);
    expect(comp.providers().length).toBe(2);

    vi.spyOn(window, 'prompt').mockReturnValue('Customer requested refund');
    const refundPromise = comp.onRefund(comp.transactions()[0]);

    const refundReq = httpMock.expectOne(
      (r) => r.method === 'POST' && r.url.endsWith('/api/v1/admin/payments/tx-1/refund')
    );
    refundReq.flush({
      ...comp.transactions()[0],
      status: 'REFUNDED',
      refundReason: 'Customer requested refund',
      refundedAt: '2026-12-17T11:00:00Z',
    });

    await refundPromise;
    expect(comp.transactions()[0].status).toBe('REFUNDED');
  });

  it('triggers payment reconciliation and refreshes ledger', async () => {
    const fixture = TestBed.createComponent(AdminPaymentsPageComponent);
    const comp = fixture.componentInstance;

    const initPromise = comp.ngOnInit();
    httpMock.expectOne((r) => r.method === 'GET' && r.url.endsWith('/api/v1/admin/payments')).flush({
      items: [],
      page: 0,
      size: 30,
      totalElements: 0,
      totalPages: 0,
    });
    httpMock.expectOne((r) => r.method === 'GET' && r.url.endsWith('/api/v1/admin/payments/providers')).flush([]);
    await initPromise;

    const recPromise = comp.onTriggerReconciliation();
    const recReq = httpMock.expectOne((r) => r.method === 'POST' && r.url.endsWith('/api/v1/admin/payments/reconcile'));
    recReq.flush({ checkedCount: 4, updatedCount: 2, executedAt: '2026-12-17T12:00:00Z' });

    await Promise.resolve();
    await Promise.resolve();
    httpMock.expectOne((r) => r.method === 'GET' && r.url.endsWith('/api/v1/admin/payments')).flush({
      items: [],
      page: 0,
      size: 30,
      totalElements: 0,
      totalPages: 0,
    });

    await recPromise;
    expect(comp.lastReconcile()?.checkedCount).toBe(4);
    expect(comp.lastReconcile()?.updatedCount).toBe(2);
  });
});