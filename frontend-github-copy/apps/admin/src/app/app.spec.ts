import { TestBed } from '@angular/core/testing';
import {
  beforeEach,
  describe,
  expect,
  it,
} from 'vitest';

import { App } from './app';

describe('Admin App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
    }).compileComponents();
  });

  it('should create the admin application', () => {
    const fixture = TestBed.createComponent(App);

    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render the admin dashboard heading', () => {
    const fixture = TestBed.createComponent(App);

    fixture.detectChanges();

    const nativeElement = fixture.nativeElement as HTMLElement;

    const heading = nativeElement.querySelector(
      '.admin-page-heading h1',
    );

    expect(heading?.textContent).toContain('نظرة عامة');
  });

  it('should render four statistic cards', () => {
    const fixture = TestBed.createComponent(App);

    fixture.detectChanges();

    const nativeElement = fixture.nativeElement as HTMLElement;
    const cards = nativeElement.querySelectorAll('.admin-stat-card');

    expect(cards.length).toBe(4);
  });

  it('should change the active navigation item', () => {
    const fixture = TestBed.createComponent(App);

    fixture.detectChanges();

    const nativeElement = fixture.nativeElement as HTMLElement;

    const buttons = Array.from(
      nativeElement.querySelectorAll('.admin-nav__item'),
    ) as HTMLButtonElement[];

    const productsButton = buttons.find((button) =>
      button.textContent?.includes('المنتجات'),
    );

    expect(productsButton).toBeDefined();

    productsButton?.click();
    fixture.detectChanges();

    const heading = nativeElement.querySelector(
      '.admin-page-heading h1',
    );

    expect(heading?.textContent).toContain('المنتجات');
    expect(productsButton?.getAttribute('aria-current')).toBe('page');
  });

  it('should update the demo refresh message', () => {
    const fixture = TestBed.createComponent(App);

    fixture.detectChanges();

    const nativeElement = fixture.nativeElement as HTMLElement;

    const refreshButton = nativeElement.querySelector(
      '.admin-page-heading ec-button button',
    ) as HTMLButtonElement | null;

    expect(refreshButton).toBeTruthy();

    refreshButton?.click();
    fixture.detectChanges();

    const message = nativeElement.querySelector(
      '.admin-refresh-message',
    );

    expect(message?.textContent).toContain('تم تحديث العرض التجريبي');
  });
});