import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminOrdersListPageComponent } from './orders-list.page';

describe('AdminOrdersListPageComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminOrdersListPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('loads admin orders and transitions selected order status', async () => {
    const fixture = TestBed.createComponent(AdminOrdersListPageComponent);
    fixture.detectChanges();

    const listReq = httpMock.expectOne(
      (req) => req.url === 'http://localhost:8080/api/v1/admin/orders'
    );
    const mockOrder = {
      id: 'ord-1',
      trackingCode: '3355d72e-b5fc-498d-81e9-9aea8287c75f',
      orderNumber: 'ORD-20261214-E2CBD7',
      customerName: 'عميل تجريبي',
      customerEmail: 'buyer@store.eg',
      customerPhone: '01001234567',
      shippingCity: 'الشرقية',
      shippingAddress: 'أبو كبير',
      shippingNotes: null,
      paymentMethod: 'COD',
      paymentStatus: 'COD_PENDING',
      paymentReference: 'COD-999',
      orderStatus: 'PLACED',
      allowedNextStatuses: ['PROCESSING', 'CANCELLED'],
      currencyCode: 'EGP',
      subtotalAmount: 1899,
      shippingAmount: 75,
      taxAmount: 265.86,
      totalAmount: 2239.86,
      totalItemsCount: 1,
      items: [],
      statusHistory: [],
      createdAt: '2026-12-14T00:00:00Z',
      updatedAt: '2026-12-14T00:00:00Z',
    };
    listReq.flush({ items: [mockOrder], page: 0, size: 30, totalElements: 1, totalPages: 1 });

    await fixture.whenStable();
    fixture.detectChanges();

    const comp = fixture.componentInstance;
    expect(comp.orders()).toHaveLength(1);
    comp.selectOrder(comp.orders()[0]);

    const transitionPromise = comp.transitionSelected('PROCESSING');
    const patchReq = httpMock.expectOne('http://localhost:8080/api/v1/admin/orders/ord-1/status');
    expect(patchReq.request.method).toBe('PATCH');
    patchReq.flush({ ...mockOrder, orderStatus: 'PROCESSING', allowedNextStatuses: ['QUALITY_CHECK', 'CANCELLED'] });

    await transitionPromise;
    expect(comp.selectedOrder()?.orderStatus).toBe('PROCESSING');
  });
});