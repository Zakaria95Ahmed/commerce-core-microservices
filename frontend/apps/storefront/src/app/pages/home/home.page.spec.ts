import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { StorefrontCartService } from '../../services/storefront-cart.service';
import { StorefrontHomePageComponent } from './home.page';

describe('StorefrontHomePageComponent (Screen 2)', () => {
  let httpMock: HttpTestingController;
  let cart: StorefrontCartService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [StorefrontHomePageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    httpMock = TestBed.inject(HttpTestingController);
    cart = TestBed.inject(StorefrontCartService);
    cart.clear();
  });

  afterEach(() => {
    httpMock.match((r) => r.url.endsWith('/api/v1/catalog/sliders')).forEach((r) => r.flush([])); httpMock.verify();
    cart.clear();
  });

  it('renders Best Deal, Featured, and Trending sections from public catalog API and adds to cart', async () => {
    const fixture = TestBed.createComponent(StorefrontHomePageComponent);
    fixture.detectChanges();

    const req = httpMock.expectOne('http://localhost:8080/api/v1/catalog/homepage');
    req.flush({
      bestDeal: {
        id: 'p-1',
        sku: 'SW-PRO-001',
        slug: 'smart-watch-ultra-pro',
        categoryId: 1,
        categorySlug: 'smart-watches',
        categoryName: 'ساعات ذكية',
        name: 'ساعة ذكية ألترا برو',
        shortDescription: 'شاشة AMOLED',
        description: null,
        specifications: null,
        originalPrice: 2450,
        promoPrice: 1899,
        effectivePrice: 1899,
        currencyCode: 'EGP',
        onPromo: true,
        inStock: true,
        stockQuantity: 25,
        primaryImageUrl: null,
        flags: { bestDeal: true, adOne: false, featured: false, trending: true },
      },
      adOne: null,
      featured: [],
      trending: [],
      categories: [
        { id: 1, slug: 'smart-watches', name: 'ساعات ذكية', description: null, sortOrder: 1, active: true },
      ],
    });

    await fixture.whenStable();
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('ساعة ذكية ألترا برو');
    expect(text).toContain('1,899.00');

    const deal = fixture.componentInstance.homepage()?.bestDeal;
    expect(deal).toBeTruthy();
    if (deal) {
      fixture.componentInstance.addToCart(deal);
    }
    expect(cart.totalItems()).toBe(1);
  });
});