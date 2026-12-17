import { DOCUMENT } from '@angular/common';
import { Injectable, inject } from '@angular/core';
import { Meta, Title } from '@angular/platform-browser';
import { StorefrontProductDto } from './storefront-catalog-api.service';

const JSON_LD_SCRIPT_ID = 'ecom-product-jsonld';

@Injectable({ providedIn: 'root' })
export class StorefrontSeoService {
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);
  private readonly document = inject(DOCUMENT);

  setPageMeta(pageTitle: string, description: string): void {
    this.title.setTitle(pageTitle);
    this.meta.updateTag({ name: 'description', content: description });
    this.meta.updateTag({ property: 'og:title', content: pageTitle });
    this.meta.updateTag({ property: 'og:description', content: description });
    this.meta.updateTag({ property: 'og:type', content: 'website' });
    this.clearProductJsonLd();
  }

  setProductSeo(product: StorefrontProductDto, brandName: string, imageUrl: string | null): void {
    const pageTitle = `${product.name} | ${brandName}`;
    const desc = product.shortDescription ?? product.description ?? product.name;

    this.title.setTitle(pageTitle);
    this.meta.updateTag({ name: 'description', content: desc });
    this.meta.updateTag({ property: 'og:title', content: pageTitle });
    this.meta.updateTag({ property: 'og:description', content: desc });
    this.meta.updateTag({ property: 'og:type', content: 'product' });

    const schemaPayload: Record<string, unknown> = {
      '@context': 'https://schema.org',
      '@type': 'Product',
      name: product.name,
      sku: product.sku,
      description: desc,
      category: product.categoryName,
      offers: {
        '@type': 'Offer',
        priceCurrency: product.currencyCode,
        price: product.effectivePrice,
        availability: product.inStock
          ? 'https://schema.org/InStock'
          : 'https://schema.org/OutOfStock',
      },
    };
    if (imageUrl) {
      schemaPayload['image'] = [imageUrl];
    }

    this.upsertJsonLd(schemaPayload);
  }

  clearProductJsonLd(): void {
    const existing = this.document.getElementById(JSON_LD_SCRIPT_ID);
    if (existing) {
      existing.remove();
    }
  }

  private upsertJsonLd(payload: Record<string, unknown>): void {
    let script = this.document.getElementById(JSON_LD_SCRIPT_ID) as HTMLScriptElement | null;
    if (!script) {
      script = this.document.createElement('script');
      script.id = JSON_LD_SCRIPT_ID;
      script.type = 'application/ld+json';
      this.document.head.appendChild(script);
    }
    script.textContent = JSON.stringify(payload);
  }
}