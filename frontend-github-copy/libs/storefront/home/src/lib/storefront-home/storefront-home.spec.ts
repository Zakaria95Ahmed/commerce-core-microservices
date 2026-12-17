import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import {
  beforeEach,
  describe,
  expect,
  it,
} from 'vitest';

import { StorefrontHomeComponent } from './storefront-home';

describe('StorefrontHomeComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StorefrontHomeComponent],
      providers: [provideRouter([])],
    }).compileComponents();
  });

  it('should create the home page', () => {
    const fixture = TestBed.createComponent(StorefrontHomeComponent);

    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render the hero heading', () => {
    const fixture = TestBed.createComponent(StorefrontHomeComponent);

    fixture.detectChanges();

    const heading = fixture.nativeElement.querySelector(
      '.storefront-hero__title',
    ) as HTMLElement | null;

    expect(heading?.textContent).toContain('تضيف قيمة ليومك');
  });

  it('should render four categories', () => {
    const fixture = TestBed.createComponent(StorefrontHomeComponent);

    fixture.detectChanges();

    const categories = fixture.nativeElement.querySelectorAll(
      '.storefront-category-link',
    );

    expect(categories.length).toBe(4);
  });
});