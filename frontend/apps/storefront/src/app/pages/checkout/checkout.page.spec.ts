import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { StorefrontCartService } from '../../services/storefront-cart.service';
import { StorefrontCheckoutPageComponent } from './checkout.page';

describe('StorefrontCheckoutPageComponent (Screen 8 — 3-Step Checkout)', () => {
  let httpMock: HttpTestingController;
  let cart: StorefrontCartService;
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [StorefrontCheckoutPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    httpMock = TestBed.inject(HttpTestingController);
    cart = TestBed.inject(StorefrontCartService);
    router = TestBed.inject(Router);
    cart.clear();
  });

  afterEach(() => { httpMock.verify(); cart.clear(); });

  it('submits order with Idempotency-Key and applied couponCode, clears cart, and navigates to /track/:uuid', async () => {
    cart.addProduct(
      {
        id: 'p-1', sku: 'SW-PRO-001', slug: 'smart-watch-ultra-pro', categoryId: 1,
        categorySlug: 'smart-watches', categoryName: 'ساعات ذكية', name: 'ساعة ذكية ألترا برو',
        shortDescription: null, description: null, specifications: null, originalPrice: 2450,
        promoPrice: 1899, effectivePrice: 1899, currencyCode: 'EGP', onPromo: true, inStock: true,
        stockQuantity: 10, primaryImageUrl: null,
        flags: { bestDeal: true, adOne: false, featured: false, trending: true },
      },
      1
    );
    cart.setAppliedCoupon({ code: 'WELCOME10', title: 'خصم 10%', discountAmount: 189.9 });

    const navSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(StorefrontCheckoutPageComponent);
    const comp = fixture.componentInstance;

    comp.customerName.set('أحمد');
    comp.customerEmail.set('ahmed@store.eg');
    comp.customerPhone.set('01001234567');
    comp.shippingCity.set('الشرقية');
    comp.shippingAddress.set('أبو كبير');
    comp.goToStep2();
    comp.goToStep3();

    const submitPromise = comp.submitOrder();
    const req = httpMock.expectOne('http://localhost:8080/api/v1/orders');
    expect(req.request.method).toBe('POST');
    expect(req.request.headers.get('Idempotency-Key')).toMatch(/^chk-/);
    expect(req.request.body.couponCode).toBe('WELCOME10');

    req.flush({
      id: 'ord-1', trackingCode: '3355d72e-b5fc-498d-81e9-9aea8287c75f',
      orderNumber: 'ORD-20261214-ABC123', customerName: 'أحمد', customerEmail: 'ahmed@store.eg',
      customerPhone: '01001234567', shippingCity: 'الشرقية', shippingAddress: 'أبو كبير',
      shippingNotes: null, paymentMethod: 'COD', paymentStatus: 'COD_PENDING',
      paymentReference: 'COD-123', orderStatus: 'PLACED',
      allowedNextStatuses: ['PROCESSING', 'CANCELLED'], currencyCode: 'EGP',
      couponCode: 'WELCOME10', discountAmount: 189.9,
      subtotalAmount: 1899, shippingAmount: 75, taxAmount: 239.27, totalAmount: 2023.37,
      totalItemsCount: 1, items: [], statusHistory: [],
      createdAt: '2026-12-14T00:00:00Z', updatedAt: '2026-12-14T00:00:00Z',
    });

    await submitPromise;
    expect(cart.totalItems()).toBe(0);
    expect(cart.appliedCoupon()).toBeNull();
    expect(navSpy).toHaveBeenCalledWith(['/track', '3355d72e-b5fc-498d-81e9-9aea8287c75f']);
  });
});