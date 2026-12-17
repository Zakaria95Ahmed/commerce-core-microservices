import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AdminPaymentsPageComponent } from './payments.page';

describe('AdminPaymentsPageComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminPaymentsPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => { httpMock.verify(); vi.restoreAllMocks(); });

  it('loads payment transactions and processes a refund', async () => {
    const fixture = TestBed.createComponent(AdminPaymentsPageComponent);
    fixture.detectChanges();

    const mockTx = {
      id: 'tx-1', orderId: 'ord-1', orderNumber: 'ORD-20261214-70C3C6',
      paymentMethod: 'CARD_SANDBOX', status: 'PAID' as const, amount: 2023.38,
      currencyCode: 'EGP', providerReference: 'SBX-EGP-6FA09234-D',
      refundReason: null, refundedAt: null,
      createdAt: '2026-12-14T00:00:00Z', updatedAt: '2026-12-14T00:00:00Z',
    };
    httpMock.expectOne((r) => r.url === 'http://localhost:8080/api/v1/admin/payments').flush({
      items: [mockTx], page: 0, size: 30, totalElements: 1, totalPages: 1,
    });

    await new Promise((resolve) => setTimeout(resolve, 0));
    fixture.detectChanges();
    const comp = fixture.componentInstance;
    expect(comp.transactions()).toHaveLength(1);

    vi.spyOn(window, 'prompt').mockReturnValue('Duplicate charge');
    const refundPromise = comp.onRefund(mockTx);
    const req = httpMock.expectOne('http://localhost:8080/api/v1/admin/payments/tx-1/refund');
    expect(req.request.method).toBe('POST');
    req.flush({ ...mockTx, status: 'REFUNDED', refundReason: 'Duplicate charge' });

    await refundPromise;
    expect(comp.transactions()[0].status).toBe('REFUNDED');
  });
});