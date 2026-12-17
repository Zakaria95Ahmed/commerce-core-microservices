import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { StorefrontOrderApiService } from './storefront-order-api.service';

describe('StorefrontOrderApiService (P2-2 Server PDF Invoices)', () => {
  let httpMock: HttpTestingController;
  let service: StorefrontOrderApiService;

  beforeEach(() => {
    if (typeof URL.createObjectURL !== 'function') {
      Object.defineProperty(URL, 'createObjectURL', { writable: true, value: () => 'blob:mock' });
    }
    if (typeof URL.revokeObjectURL !== 'function') {
      Object.defineProperty(URL, 'revokeObjectURL', { writable: true, value: () => undefined });
    }
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
    service = TestBed.inject(StorefrontOrderApiService);
  });

  afterEach(() => {
    httpMock.verify();
    vi.restoreAllMocks();
  });

  it('requests tracked order tax invoice PDF with Accept-Language header', async () => {
    const createUrlSpy = vi.spyOn(URL, 'createObjectURL').mockReturnValue('blob:mock');
    vi.spyOn(URL, 'revokeObjectURL').mockImplementation(() => undefined);

    const p = service.downloadPublicInvoicePdf('11111111-1111-1111-1111-111111111111', 'ORD-100', 'ar');
    const req = httpMock.expectOne(
      (r) => r.method === 'GET' && r.url.endsWith('/api/v1/orders/track/11111111-1111-1111-1111-111111111111/invoice.pdf')
    );
    expect(req.request.headers.get('Accept-Language')).toBe('ar');
    expect(req.request.responseType).toBe('blob');
    req.flush(new Blob(['%PDF-1.4'], { type: 'application/pdf' }));

    await p;
    expect(createUrlSpy).toHaveBeenCalledTimes(1);
  });

  it('requests authenticated customer order tax invoice PDF', async () => {
    vi.spyOn(URL, 'createObjectURL').mockReturnValue('blob:mock-my');
    vi.spyOn(URL, 'revokeObjectURL').mockImplementation(() => undefined);

    const p = service.downloadMyOrderInvoicePdf('22222222-2222-2222-2222-222222222222', 'ORD-200', 'en');
    const req = httpMock.expectOne(
      (r) => r.method === 'GET' && r.url.endsWith('/api/v1/orders/my/22222222-2222-2222-2222-222222222222/invoice.pdf')
    );
    expect(req.request.headers.get('Accept-Language')).toBe('en');
    req.flush(new Blob(['%PDF-1.4'], { type: 'application/pdf' }));

    await p;
  });
});