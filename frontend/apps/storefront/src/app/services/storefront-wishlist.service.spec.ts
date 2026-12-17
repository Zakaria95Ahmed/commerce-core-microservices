import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { StorefrontProductDto } from './storefront-catalog-api.service';
import { StorefrontWishlistService } from './storefront-wishlist.service';

const SAMPLE_PRODUCT: StorefrontProductDto = {
  id: '11111111-1111-1111-1111-111111111111',
  sku: 'WATCH-01',
  slug: 'smart-watch-01',
  categoryId: 1,
  categorySlug: 'smart-watches',
  categoryName: 'Smart Watches',
  name: 'ساعة ذكية برو',
  shortDescription: 'ساعة رياضية ذكية',
  description: null,
  specifications: null,
  originalPrice: 2000,
  promoPrice: 1650,
  effectivePrice: 1650,
  currencyCode: 'EGP',
  onPromo: true,
  inStock: true,
  stockQuantity: 15,
  primaryImageUrl: '/media/watch.png',
  flags: { bestDeal: false, adOne: false, featured: true, trending: true },
};

describe('StorefrontWishlistService (P1-2)', () => {
  let httpMock: HttpTestingController;
  const isAuthenticatedSig = signal(false);

  beforeEach(() => {
    localStorage.clear();
    isAuthenticatedSig.set(false);

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: AuthStateService,
          useValue: {
            isAuthenticated: isAuthenticatedSig.asReadonly(),
            user: signal(null),
          },
        },
        {
          provide: I18nService,
          useValue: { locale: signal<'ar' | 'en'>('ar') },
        },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('toggles wishlist items locally for guest shoppers', async () => {
    const svc = TestBed.inject(StorefrontWishlistService);
    expect(svc.count()).toBe(0);

    const added = await svc.toggle(SAMPLE_PRODUCT);
    expect(added).toBe(true);
    expect(svc.isWishlisted(SAMPLE_PRODUCT.id)).toBe(true);
    expect(svc.count()).toBe(1);

    const removed = await svc.toggle(SAMPLE_PRODUCT);
    expect(removed).toBe(false);
    expect(svc.isWishlisted(SAMPLE_PRODUCT.id)).toBe(false);
    expect(svc.count()).toBe(0);
  });

  it('persists add and remove via backend API for authenticated customers', async () => {
    isAuthenticatedSig.set(true);
    const svc = TestBed.inject(StorefrontWishlistService);

    const addPromise = svc.add(SAMPLE_PRODUCT);
    const addReq = httpMock.expectOne(
      (r) => r.method === 'POST' && r.url.endsWith(`/api/v1/customer/wishlist/${SAMPLE_PRODUCT.id}`)
    );
    addReq.flush({
      id: 'wish-1',
      productId: SAMPLE_PRODUCT.id,
      sku: SAMPLE_PRODUCT.sku,
      slug: SAMPLE_PRODUCT.slug,
      name: SAMPLE_PRODUCT.name,
      originalPrice: 2000,
      promoPrice: 1650,
      effectivePrice: 1650,
      currencyCode: 'EGP',
      onPromo: true,
      inStock: true,
      stockQuantity: 15,
      primaryImageUrl: '/media/watch.png',
      addedAt: '2026-12-17T10:00:00Z',
    });
    await addPromise;

    expect(svc.count()).toBe(1);
    expect(svc.isWishlisted(SAMPLE_PRODUCT.id)).toBe(true);

    const delPromise = svc.remove(SAMPLE_PRODUCT.id);
    const delReq = httpMock.expectOne(
      (r) => r.method === 'DELETE' && r.url.endsWith(`/api/v1/customer/wishlist/${SAMPLE_PRODUCT.id}`)
    );
    delReq.flush(null);
    await delPromise;

    expect(svc.count()).toBe(0);
  });
});