import { TestBed } from '@angular/core/testing';

import {
  beforeEach,
  describe,
  expect,
  it,
} from 'vitest';

import { CartStateService } from '@frontend/storefront-cart-state';

import { StorefrontCatalogComponent } from './storefront-catalog';

describe('StorefrontCatalogComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StorefrontCatalogComponent],
    }).compileComponents();

    TestBed.inject(CartStateService).clear();
  });

  it('should create the catalog page', () => {
    const fixture = TestBed.createComponent(StorefrontCatalogComponent);

    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render four products', () => {
    const fixture = TestBed.createComponent(StorefrontCatalogComponent);

    fixture.detectChanges();

    const products =
      fixture.nativeElement.querySelectorAll('.product-card');

    expect(products.length).toBe(4);
  });

  it('should add a product to the shared cart state', () => {
    const fixture = TestBed.createComponent(StorefrontCatalogComponent);

    fixture.detectChanges();

    const button = fixture.nativeElement.querySelector(
      '.product-card ec-button button',
    ) as HTMLButtonElement | null;

    expect(button).toBeTruthy();

    button?.click();

    expect(TestBed.inject(CartStateService).itemCount()).toBe(1);
  });

  it('should increment the quantity when adding the same product twice', () => {
    const fixture = TestBed.createComponent(StorefrontCatalogComponent);

    fixture.componentInstance.addToCart('product-1');
    fixture.componentInstance.addToCart('product-1');

    expect(TestBed.inject(CartStateService).itemCount()).toBe(2);
    expect(TestBed.inject(CartStateService).distinctProductCount()).toBe(1);
  });
});