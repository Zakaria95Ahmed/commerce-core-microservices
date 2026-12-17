import { DOCUMENT } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { describe, expect, it } from 'vitest';
import { SeoService } from './seo.service';

describe('SeoService (SSR / SEO)', () => {
  it('injects canonical, hreflang alternates, robots and JSON-LD for localized routes and products', () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([])],
    });
    const seo = TestBed.inject(SeoService);
    const doc = TestBed.inject(DOCUMENT);

    seo.applyRouteSeo('/en/shop');
    expect(doc.documentElement.lang).toBe('en');
    expect(doc.documentElement.dir).toBe('ltr');
    expect(doc.head.querySelector('link[rel="canonical"]')?.getAttribute('href')).toContain('/en/shop');
    expect(doc.head.querySelector('link[rel="alternate"][hreflang="ar"]')?.getAttribute('href')).toContain('/ar/shop');
    expect(doc.head.querySelector('link[rel="alternate"][hreflang="en"]')?.getAttribute('href')).toContain('/en/shop');

    seo.applyProductSeo({
      name: 'Galaxy S24 Ultra',
      slug: 'galaxy-s24-ultra',
      sku: 'SAM-S24U',
      effectivePrice: 45000,
      currencyCode: 'EGP',
      inStock: true,
    });
    const jsonLd = doc.head.querySelector('script#ecom-jsonld')?.textContent ?? '';
    expect(jsonLd).toContain('"@type":"Product"');
    expect(jsonLd).toContain('"sku":"SAM-S24U"');
  });
});