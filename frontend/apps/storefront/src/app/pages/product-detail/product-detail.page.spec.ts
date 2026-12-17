import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { StorefrontProductDetailPageComponent } from './product-detail.page';

describe('StorefrontProductDetailPageComponent (Screen 3 — SEO & JSON-LD)', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [StorefrontProductDetailPageComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { paramMap: of(convertToParamMap({ slug: 'smart-watch-ultra-pro' })) },
        },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.match((r) => r.method === 'GET' && r.url.endsWith('/reviews')).forEach((r) =>
      r.flush({
        productId: 'p-1',
        productSlug: 'smart-watch-ultra-pro',
        averageRating: 0,
        totalReviews: 0,
        ratingCounts: {},
        myReview: null,
        items: [],
      })
    );
    httpMock.verify();
    document.getElementById('ecom-product-jsonld')?.remove();
  });

  it('loads product by slug and injects valid schema.org Product JSON-LD', async () => {
    const fixture = TestBed.createComponent(StorefrontProductDetailPageComponent);
    fixture.detectChanges();

    const req = httpMock.expectOne(
      'http://localhost:8080/api/v1/catalog/products/smart-watch-ultra-pro'
    );
    req.flush({
      id: 'p-1',
      sku: 'SW-PRO-001',
      slug: 'smart-watch-ultra-pro',
      categoryId: 1,
      categorySlug: 'smart-watches',
      categoryName: 'ساعات ذكية',
      name: 'ساعة ذكية ألترا برو',
      shortDescription: 'شاشة AMOLED ومقاومة للماء',
      description: 'وصف كامل للمنتج',
      specifications: 'IP68 | بلوتوث 5.3',
      originalPrice: 2450,
      promoPrice: 1899,
      effectivePrice: 1899,
      currencyCode: 'EGP',
      onPromo: true,
      inStock: true,
      stockQuantity: 25,
      primaryImageUrl: null,
      flags: { bestDeal: true, adOne: false, featured: false, trending: true },
    });

    await fixture.whenStable();
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('ساعة ذكية ألترا برو');
    expect(el.textContent).toContain('SW-PRO-001');

    const jsonLdEl = document.getElementById('ecom-product-jsonld');
    expect(jsonLdEl).toBeTruthy();
    const parsed = JSON.parse(jsonLdEl?.textContent ?? '{}') as Record<string, unknown>;
    expect(parsed['@type']).toBe('Product');
    expect(parsed['sku']).toBe('SW-PRO-001');
  });
});