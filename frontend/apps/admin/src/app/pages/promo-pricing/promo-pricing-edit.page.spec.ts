import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AdminPromoPricingEditPageComponent } from './promo-pricing-edit.page';

describe('AdminPromoPricingEditPageComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminPromoPricingEditPageComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ id: 'p-71' }) } },
        },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => { httpMock.verify(); vi.restoreAllMocks(); });

  it('loads product and sends full backend-compatible PUT payload with updated promoPrice', async () => {
    const navSpy = vi.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    const fixture = TestBed.createComponent(AdminPromoPricingEditPageComponent);
    fixture.detectChanges();

    const mockProduct = {
      id: 'p-71', sku: 'SW-071', slug: 'smart-watch', categoryId: 4, categorySlug: 'smart-watch',
      categoryName: 'ساعات ذكية', name: 'ساعة ذكية', shortDescription: 'وصف قصير',
      description: 'وصف', specifications: null, nameAr: 'ساعة ذكية', nameEn: 'smart watch',
      shortDescriptionAr: 'وصف قصير', shortDescriptionEn: null, descriptionAr: 'وصف', descriptionEn: null,
      specificationsAr: null, specificationsEn: null, originalPrice: 400, promoPrice: null,
      effectivePrice: 400, currencyCode: 'EGP', onPromo: false, inStock: true, stockQuantity: 15,
      primaryImageUrl: '/media/watch.png',
      flags: { bestDeal: false, adOne: false, featured: false, trending: false },
      active: true, deleted: false, deletedAt: null, version: 3,
      createdAt: '2026-12-14T00:00:00Z', updatedAt: '2026-12-14T00:00:00Z',
    };
    httpMock.expectOne('http://localhost:8080/api/v1/admin/catalog/products/p-71').flush(mockProduct);

    await new Promise((resolve) => setTimeout(resolve, 0));
    fixture.detectChanges();

    const comp = fixture.componentInstance;
    comp.promoPriceInput.set('299');
    expect(comp.previewIsOnPromo()).toBe(true);

    const savePromise = comp.onSavePromo();
    const putReq = httpMock.expectOne('http://localhost:8080/api/v1/admin/catalog/products/p-71');
    expect(putReq.request.method).toBe('PUT');
    expect(putReq.request.body.originalPrice).toBe(400);
    expect(putReq.request.body.promoPrice).toBe(299);
    expect(putReq.request.body.expectedVersion).toBe(3);
    expect(putReq.request.body.categoryId).toBe(4);
    expect(putReq.request.body.nameAr).toBe('ساعة ذكية');

    putReq.flush({ ...mockProduct, promoPrice: 299, effectivePrice: 299, onPromo: true, version: 4 });
    await savePromise;

    expect(navSpy).toHaveBeenCalledWith('/promo-pricing');
  });
});