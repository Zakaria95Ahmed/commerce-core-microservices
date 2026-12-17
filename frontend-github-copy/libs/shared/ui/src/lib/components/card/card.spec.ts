import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';

import { CardComponent } from './card';

@Component({
  standalone: true,
  imports: [CardComponent],
  template: `
    <ec-card variant="outlined" padding="lg">
      <span class="projected-content">Card content</span>
    </ec-card>
  `,
})
class CardHostComponent {}

describe('CardComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CardComponent, CardHostComponent],
    }).compileComponents();
  });

  it('should create the component', () => {
    const fixture = TestBed.createComponent(CardComponent);

    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should use surface variant by default', () => {
    const fixture = TestBed.createComponent(CardComponent);

    fixture.detectChanges();

    const card: HTMLElement =
      fixture.nativeElement.querySelector('.ec-card');

    expect(card.classList.contains('ec-card--surface')).toBe(true);
  });

  it('should apply the outlined variant', () => {
    const fixture = TestBed.createComponent(CardComponent);

    fixture.componentRef.setInput('variant', 'outlined');
    fixture.detectChanges();

    const card: HTMLElement =
      fixture.nativeElement.querySelector('.ec-card');

    expect(card.classList.contains('ec-card--outlined')).toBe(true);
  });

  it('should apply the elevated variant', () => {
    const fixture = TestBed.createComponent(CardComponent);

    fixture.componentRef.setInput('variant', 'elevated');
    fixture.detectChanges();

    const card: HTMLElement =
      fixture.nativeElement.querySelector('.ec-card');

    expect(card.classList.contains('ec-card--elevated')).toBe(true);
  });

  it('should apply the requested padding', () => {
    const fixture = TestBed.createComponent(CardComponent);

    fixture.componentRef.setInput('padding', 'lg');
    fixture.detectChanges();

    const card: HTMLElement =
      fixture.nativeElement.querySelector('.ec-card');

    expect(card.classList.contains('ec-card--padding-lg')).toBe(true);
  });

  it('should support content projection', () => {
    const fixture = TestBed.createComponent(CardHostComponent);

    fixture.detectChanges();

    const projectedContent: HTMLElement =
      fixture.nativeElement.querySelector('.projected-content');

    expect(projectedContent).toBeTruthy();
    expect(projectedContent.textContent?.trim()).toBe('Card content');
  });
});