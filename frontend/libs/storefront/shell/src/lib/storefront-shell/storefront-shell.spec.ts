import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import {
  beforeEach,
  describe,
  expect,
  it,
} from 'vitest';

import { StorefrontShell } from './storefront-shell';

@Component({
  standalone: true,
  imports: [StorefrontShell],
  template: `
    <storefront-shell [cartCount]="3">
      <main id="projected-page">Home page content</main>
    </storefront-shell>
  `,
})
class StorefrontShellHostComponent {}

describe('StorefrontShell', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [
        StorefrontShell,
        StorefrontShellHostComponent,
      ],
      providers: [
        provideRouter([]),
      ],
    }).compileComponents();
  });

  it('should create the shell component', () => {
    const fixture = TestBed.createComponent(StorefrontShell);

    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render the projected application content', () => {
    const fixture = TestBed.createComponent(StorefrontShellHostComponent);

    fixture.detectChanges();

    const content: HTMLElement =
      fixture.nativeElement.querySelector('#projected-page');

    expect(content).toBeTruthy();
    expect(content.textContent).toContain('Home page content');
  });

  it('should display the cart count input', () => {
    const fixture = TestBed.createComponent(StorefrontShellHostComponent);

    fixture.detectChanges();

    const cartCount: HTMLElement =
      fixture.nativeElement.querySelector('[data-testid="cart-count"]');

    expect(cartCount.textContent?.trim()).toBe('3');
  });
});