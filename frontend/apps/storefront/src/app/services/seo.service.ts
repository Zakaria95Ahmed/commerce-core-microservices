import { DOCUMENT } from '@angular/common';
import { Injectable, inject } from '@angular/core';
import { Meta, Title } from '@angular/platform-browser';
import { NavigationEnd, Router } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { resolveStorefrontOrigin } from '@frontend/platform-http';
import { filter } from 'rxjs';

export interface ProductSeoPayload {
  readonly name: string;
  readonly description?: string | null;
  readonly slug: string;
  readonly sku: string;
  readonly effectivePrice: number;
  readonly currencyCode: string;
  readonly inStock: boolean;
  readonly primaryImageUrl?: string | null;
}

@Injectable({ providedIn: 'root' })
export class SeoService {
  private readonly doc = inject(DOCUMENT);
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);
  private readonly router = inject(Router);
  private readonly i18n = inject(I18nService);

  private trackingInitialized = false;

  initRouteTracking(): void {
    if (this.trackingInitialized) return;
    this.trackingInitialized = true;

    this.applyRouteSeo(this.router.url || '/');
    this.router.events
      .pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd))
      .subscribe((e) => this.applyRouteSeo(e.urlAfterRedirects));
  }

  applyRouteSeo(rawUrl: string): void {
    const cleanPath = (rawUrl || '/').split('?')[0].split('#')[0] || '/';
    const strippedPath = cleanPath.replace(/^\/(ar|en)(?=\/|$)/, '') || '/';
    const locale = cleanPath.startsWith('/en')
      ? 'en'
      : cleanPath.startsWith('/ar')
        ? 'ar'
        : this.i18n.locale();

    const htmlEl = this.doc.documentElement;
    if (htmlEl) {
      htmlEl.lang = locale;
      htmlEl.dir = locale === 'ar' ? 'rtl' : 'ltr';
    }

    const isAr = locale === 'ar';
    const origin = this.resolveOrigin();
    const localizedSuffix = strippedPath === '/' ? '' : strippedPath;
    const canonicalUrl = `${origin}/${locale}${localizedSuffix}`;
    const arUrl = `${origin}/ar${localizedSuffix}`;
    const enUrl = `${origin}/en${localizedSuffix}`;

    const pageTitle = this.resolveTitle(strippedPath, isAr);
    const description = isAr
      ? 'منصة التجارة الإلكترونية العربية — تصفح أفضل المنتجات والعروض الحصرية مع تتبع فوري للطلبات.'
      : 'Arabic-first E-Commerce Storefront — browse featured products, exclusive offers, and live order tracking.';

    this.title.setTitle(pageTitle);
    this.meta.updateTag({ name: 'description', content: description });
    this.meta.updateTag({ property: 'og:title', content: pageTitle });
    this.meta.updateTag({ property: 'og:description', content: description });
    this.meta.updateTag({ property: 'og:type', content: strippedPath.startsWith('/products/') ? 'product' : 'website' });
    this.meta.updateTag({ property: 'og:url', content: canonicalUrl });
    this.meta.updateTag({ property: 'og:locale', content: isAr ? 'ar_EG' : 'en_US' });
    this.meta.updateTag({ name: 'twitter:card', content: 'summary_large_image' });

    this.upsertLink('canonical', canonicalUrl);
    this.upsertAlternate('ar', arUrl);
    this.upsertAlternate('en', enUrl);
    this.upsertAlternate('x-default', arUrl);

    const noindex =
      strippedPath.startsWith('/cart') ||
      strippedPath.startsWith('/checkout') ||
      strippedPath.startsWith('/account') ||
      strippedPath.startsWith('/forgot-password') ||
      strippedPath.startsWith('/reset-password');
    this.meta.updateTag({ name: 'robots', content: noindex ? 'noindex, nofollow' : 'index, follow' });

    this.setJsonLd({
      '@context': 'https://schema.org',
      '@type': 'WebSite',
      name: isAr ? 'المتجر الإلكتروني' : 'Online Store',
      url: origin,
      inLanguage: locale,
      potentialAction: {
        '@type': 'SearchAction',
        target: `${origin}/${locale}/shop?q={search_term_string}`,
        'query-input': 'required name=search_term_string',
      },
    });
  }

  applyProductSeo(product: ProductSeoPayload): void {
    const locale = this.i18n.locale();
    const isAr = locale === 'ar';
    const origin = this.resolveOrigin();
    const productUrl = `${origin}/${locale}/products/${product.slug}`;
    const desc = (product.description || product.name).slice(0, 160);

    this.title.setTitle(`${product.name} | ${isAr ? 'المتجر الإلكتروني' : 'Online Store'}`);
    this.meta.updateTag({ name: 'description', content: desc });
    this.meta.updateTag({ property: 'og:title', content: product.name });
    this.meta.updateTag({ property: 'og:description', content: desc });
    this.meta.updateTag({ property: 'og:type', content: 'product' });
    this.meta.updateTag({ property: 'og:url', content: productUrl });

    this.setJsonLd({
      '@context': 'https://schema.org',
      '@type': 'Product',
      name: product.name,
      sku: product.sku,
      description: desc,
      image: product.primaryImageUrl || undefined,
      url: productUrl,
      offers: {
        '@type': 'Offer',
        priceCurrency: product.currencyCode,
        price: product.effectivePrice,
        availability: product.inStock ? 'https://schema.org/InStock' : 'https://schema.org/OutOfStock',
      },
    });
  }

  private resolveOrigin(): string {
    const origin = resolveStorefrontOrigin();
    return origin || 'http://localhost:4200';
  }

  private resolveTitle(path: string, isAr: boolean): string {
    const brand = isAr ? 'المتجر الإلكتروني' : 'Online Store';
    if (path === '/' || path === '') return isAr ? `الرئيسية | ${brand}` : `Home | ${brand}`;
    if (path.startsWith('/shop')) return isAr ? `المتجر والمنتجات | ${brand}` : `Shop Catalog | ${brand}`;
    if (path.startsWith('/cart')) return isAr ? `سلة المشتريات | ${brand}` : `Shopping Cart | ${brand}`;
    if (path.startsWith('/checkout')) return isAr ? `إتمام الطلب | ${brand}` : `Checkout | ${brand}`;
    if (path.startsWith('/track')) return isAr ? `تتبع الطلب | ${brand}` : `Track Order | ${brand}`;
    if (path.startsWith('/support')) return isAr ? `الدعم الفني | ${brand}` : `Customer Support | ${brand}`;
    if (path.startsWith('/account')) return isAr ? `حسابي | ${brand}` : `My Account | ${brand}`;
    return brand;
  }

  private upsertLink(rel: string, href: string): void {
    if (!this.doc.head) return;
    let el = this.doc.head.querySelector(`link[rel="${rel}"]`) as HTMLLinkElement | null;
    if (!el) {
      el = this.doc.createElement('link');
      el.setAttribute('rel', rel);
      this.doc.head.appendChild(el);
    }
    el.setAttribute('href', href);
  }

  private upsertAlternate(hreflang: string, href: string): void {
    if (!this.doc.head) return;
    let el = this.doc.head.querySelector(`link[rel="alternate"][hreflang="${hreflang}"]`) as HTMLLinkElement | null;
    if (!el) {
      el = this.doc.createElement('link');
      el.setAttribute('rel', 'alternate');
      el.setAttribute('hreflang', hreflang);
      this.doc.head.appendChild(el);
    }
    el.setAttribute('href', href);
  }

  private setJsonLd(schemaObject: Record<string, unknown>): void {
    if (!this.doc.head) return;
    let script = this.doc.head.querySelector('script#ecom-jsonld') as HTMLScriptElement | null;
    if (!script) {
      script = this.doc.createElement('script');
      script.id = 'ecom-jsonld';
      script.type = 'application/ld+json';
      this.doc.head.appendChild(script);
    }
    script.textContent = JSON.stringify(schemaObject);
  }
}