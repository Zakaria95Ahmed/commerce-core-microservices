import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminPromoPricingListPageComponent } from './promo-pricing-list.page';

describe('AdminPromoPricingListPageComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminPromoPricingListPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => { httpMock.verify(); });

  it('loads products and filters instantly as user types', async () => {
    const fixture = TestBed.createComponent(AdminPromoPricingListPageComponent);
    fixture.detectChanges();

    httpMock.expectOne((r) => r.url === 'http://localhost:8080/api/v1/admin/catalog/products').flush({
      items: [
        {
          id: 'p-1', sku: 'SW-001', slug: 'smart-watch', categoryId: 1, categorySlug: 'watches',
          categoryName: 'ساعات ذكية', name: 'ساعة ذكية ألترا', shortDescription: null,
          description: null, specifications: null, nameAr: 'ساعة ذكية ألترا', nameEn: 'Smart Watch Ultra',
          shortDescriptionAr: null, shortDescriptionEn: null, descriptionAr: null, descriptionEn: null,
          specificationsAr: null, specificationsEn: null, originalPrice: 2000, promoPrice: 1599,
          effectivePrice: 1599, currencyCode: 'EGP', onPromo: true, inStock: true, stockQuantity: 10,
          primaryImageUrl: null, flags: { bestDeal: false, adOne: false, featured: false, trending: false },
          active: true, deleted: false, deletedAt: null, version: 1,
          createdAt: '2026-12-14T00:00:00Z', updatedAt: '2026-12-14T00:00:00Z',
        },
        {
          id: 'p-2', sku: 'KB-002', slug: 'keyboard', categoryId: 2, categorySlug: 'acc',
          categoryName: 'إكسسوارات', name: 'لوحة مفاتيح ميكانيكية', shortDescription: null,
          description: null, specifications: null, nameAr: 'لوحة مفاتيح ميكانيكية', nameEn: 'Mechanical Keyboard',
          shortDescriptionAr: null, shortDescriptionEn: null, descriptionAr: null, descriptionEn: null,
          specificationsAr: null, specificationsEn: null, originalPrice: 900, promoPrice: null,
          effectivePrice: 900, currencyCode: 'EGP', onPromo: false, inStock: true, stockQuantity: 5,
          primaryImageUrl: null, flags: { bestDeal: false, adOne: false, featured: false, trending: false },
          active: true, deleted: false, deletedAt: null, version: 0,
          createdAt: '2026-12-14T00:00:00Z', updatedAt: '2026-12-14T00:00:00Z',
        },
      ],
      page: 0, size: 100, totalElements: 2, totalPages: 1,
    });

    await new Promise((resolve) => setTimeout(resolve, 0));
    fixture.detectChanges();

    const comp = fixture.componentInstance;
    expect(comp.filteredProducts()).toHaveLength(2);

    comp.searchTerm.set('smart');
    expect(comp.filteredProducts()).toHaveLength(1);
    expect(comp.filteredProducts()[0].sku).toBe('SW-001');
  });
});