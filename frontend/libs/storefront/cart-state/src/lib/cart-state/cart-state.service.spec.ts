import { TestBed } from '@angular/core/testing';

import {
  beforeEach,
  describe,
  expect,
  it,
} from 'vitest';

import { CartStateService } from './cart-state.service';

describe('CartStateService', () => {
  let service: CartStateService;

  beforeEach(() => {
    TestBed.configureTestingModule({});

    service = TestBed.inject(CartStateService);
    service.clear();
  });

  it('should start with an empty cart', () => {
    expect(service.items()).toEqual([]);
    expect(service.itemCount()).toBe(0);
    expect(service.distinctProductCount()).toBe(0);
  });

  it('should add a product to the cart', () => {
    service.addItem('product-1');

    expect(service.items()).toEqual([
      {
        productId: 'product-1',
        quantity: 1,
      },
    ]);

    expect(service.itemCount()).toBe(1);
  });

  it('should increase quantity when adding an existing product', () => {
    service.addItem('product-1');
    service.addItem('product-1', 2);

    expect(service.itemCount()).toBe(3);
    expect(service.distinctProductCount()).toBe(1);
  });

  it('should update an existing product quantity', () => {
    service.addItem('product-1', 3);
    service.setQuantity('product-1', 5);

    expect(service.itemCount()).toBe(5);
  });

  it('should remove a product when its quantity becomes zero', () => {
    service.addItem('product-1', 2);
    service.setQuantity('product-1', 0);

    expect(service.items()).toEqual([]);
    expect(service.itemCount()).toBe(0);
  });

  it('should remove a specific product', () => {
    service.addItem('product-1');
    service.addItem('product-2');

    service.removeItem('product-1');

    expect(service.distinctProductCount()).toBe(1);
    expect(service.items()[0].productId).toBe('product-2');
  });

  it('should clear the cart', () => {
    service.addItem('product-1');
    service.addItem('product-2');

    service.clear();

    expect(service.items()).toEqual([]);
    expect(service.itemCount()).toBe(0);
  });

  it('should ignore invalid product identifiers and quantities', () => {
    service.addItem('');
    service.addItem('product-1', -2);
    service.addItem('product-2', Number.NaN);

    expect(service.items()).toEqual([]);
    expect(service.itemCount()).toBe(0);
  });
});