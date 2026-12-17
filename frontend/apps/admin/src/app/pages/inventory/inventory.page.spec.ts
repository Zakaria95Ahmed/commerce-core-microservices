import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminInventoryPageComponent } from './inventory.page';

describe('AdminInventoryPageComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminInventoryPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => { httpMock.verify(); });

  it('loads stock movements ledger', async () => {
    const fixture = TestBed.createComponent(AdminInventoryPageComponent);
    fixture.detectChanges();

    httpMock.expectOne((r) => r.url === 'http://localhost:8080/api/v1/admin/inventory/movements').flush({
      items: [{
        id: 'm-1', productId: 'p-1', sku: 'SW-PRO-001', productName: 'ساعة ذكية ألترا برو',
        movementType: 'PURCHASE_ORDER', quantityDelta: 10, balanceAfter: 28,
        referenceCode: 'PO-20261214-B2A819', note: 'Auto-stocked', createdBy: 'superadmin',
        createdAt: '2026-12-14T00:00:00Z',
      }],
      page: 0, size: 30, totalElements: 1, totalPages: 1,
    });
    httpMock.expectOne((r) => r.url === 'http://localhost:8080/api/v1/admin/catalog/products').flush({
      items: [], page: 0, size: 100, totalElements: 0, totalPages: 0,
    });

    await new Promise((resolve) => setTimeout(resolve, 0));
    fixture.detectChanges();
    expect(fixture.componentInstance.movements()).toHaveLength(1);
  });
});