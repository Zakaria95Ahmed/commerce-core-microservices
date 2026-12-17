import { TestBed } from '@angular/core/testing';
import { describe, expect, it, beforeEach } from 'vitest';

import { ButtonComponent } from './button';

describe('ButtonComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ButtonComponent],
    }).compileComponents();
  });

  it('should create the component', () => {
    const fixture = TestBed.createComponent(ButtonComponent);

    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render projected content', () => {
    const fixture = TestBed.createComponent(ButtonComponent);

    fixture.nativeElement.innerHTML = '<ec-button>Save</ec-button>';
    fixture.detectChanges();

    const button = fixture.nativeElement.querySelector('button');

    expect(button).toBeTruthy();
  });

  it('should disable the button when disabled input is true', () => {
    const fixture = TestBed.createComponent(ButtonComponent);

    fixture.componentRef.setInput('disabled', true);
    fixture.detectChanges();

    const button: HTMLButtonElement =
      fixture.nativeElement.querySelector('button');

    expect(button.disabled).toBe(true);
  });

  it('should disable the button while loading', () => {
    const fixture = TestBed.createComponent(ButtonComponent);

    fixture.componentRef.setInput('loading', true);
    fixture.detectChanges();

    const button: HTMLButtonElement =
      fixture.nativeElement.querySelector('button');

    expect(button.disabled).toBe(true);
    expect(button.getAttribute('aria-busy')).toBe('true');
  });

  it('should apply the requested variant', () => {
    const fixture = TestBed.createComponent(ButtonComponent);

    fixture.componentRef.setInput('variant', 'danger');
    fixture.detectChanges();

    const button: HTMLButtonElement =
      fixture.nativeElement.querySelector('button');

    expect(button.classList.contains('ec-button--danger')).toBe(true);
  });
});