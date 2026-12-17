import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import {
  beforeEach,
  describe,
  expect,
  it,
} from 'vitest';

import { CartStateService } from '@frontend/storefront-cart-state';

import { App } from './app';
import { appRoutes } from './app.routes';

describe('Storefront App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter(appRoutes)],
    }).compileComponents();

    TestBed.inject(CartStateService).clear();
  });

  it('should create the storefront application', () => {
    const fixture = TestBed.createComponent(App);

    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render the shared storefront shell', () => {
    const fixture = TestBed.createComponent(App);

    fixture.detectChanges();

    expect(
      fixture.nativeElement.querySelector('storefront-shell'),
    ).toBeTruthy();
  });

  it('should reflect the shared cart item count', () => {
    const cart = TestBed.inject(CartStateService);

    cart.addItem('product-1', 3);

    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const count: HTMLElement =
      fixture.nativeElement.querySelector('[data-testid="cart-count"]');

    expect(count.textContent?.trim()).toBe('3');
  });
});