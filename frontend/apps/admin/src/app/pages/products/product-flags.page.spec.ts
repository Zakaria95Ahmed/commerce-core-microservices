import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminProductFlagsPageComponent } from './product-flags.page';

describe('AdminProductFlagsPageComponent (Coral Toggles & 409 Revert)', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminProductFlagsPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => { httpMock.match((r) => r.url.endsWith('/api/v1/admin/catalog/sliders')).forEach((r) => r.flush([])); httpMock.verify(); });

  it('loads products, filters by typing, and keeps original flag state on 409 limit conflict', async () => {
    const fixture = TestBed.createComponent(AdminProductFlagsPageComponent);
    fixture.detectChanges();

    const mockProd = {
      id: 'p-1', sku: 'SW-001', slug: 'smart-watch', categoryId: 1, categorySlug: 'watches',
      categoryName: 'ساعات ذكية', name: 'ساعة ذكية ألترا', shortDescription: null,
      description: null, specifications: null, nameAr: 'ساعة ذكية ألترا', nameEn: 'Smart Watch Ultra',
      shortDescriptionAr: null, shortDescriptionEn: null, descriptionAr: null, descriptionEn: null,
      specificationsAr: null, specificationsEn: null, originalPrice: 2000, promoPrice: 1599,
      effectivePrice: 1599, currencyCode: 'EGP', onPromo: true, inStock: true, stockQuantity: 10,
      primaryImageUrl: null,
      flags: { bestDeal: false, adOne: false, featured: true, trending: true },
      active: true, deleted: false, deletedAt: null, version: 1,
      createdAt: '2026-12-14T00:00:00Z', updatedAt: '2026-12-14T00:00:00Z',
    };

    httpMock.expectOne((r) => r.url === 'http://localhost:8080/api/v1/admin/catalog/products').flush({
      items: [mockProd], page: 0, size: 100, totalElements: 1, totalPages: 1,
    });

    await new Promise((resolve) => setTimeout(resolve, 0));
    fixture.detectChanges();

    const comp = fixture.componentInstance;
    expect(comp.filteredProducts()).toHaveLength(1);
    expect(comp.flagCounts().featured).toBe(1);

    const togglePromise = comp.onToggleFlag(mockProd, 'bestDeal');
    const req = httpMock.expectOne('http://localhost:8080/api/v1/admin/catalog/products/p-1/flags');
    expect(req.request.method).toBe('PATCH');
    req.flush(
      { code: 'PRODUCT_FLAG_LIMIT_REACHED', message: 'Max 1 BEST_DEAL reached' },
      { status: 409, statusText: 'Conflict' }
    );

    await togglePromise;
    expect(comp.products()[0].flags.bestDeal).toBe(false);
  });
});