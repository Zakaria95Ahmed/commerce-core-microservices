import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';

import { ButtonComponent } from './button';

@Component({
  standalone: true,
  imports: [ButtonComponent],
  template: '<ec-button variant="danger">Save</ec-button>',
})
class ButtonHostComponent {}

describe('ButtonComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ButtonComponent, ButtonHostComponent],
    }).compileComponents();
  });

  it('should create the component', () => {
    const fixture = TestBed.createComponent(ButtonComponent);

    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render projected content', () => {
    const fixture = TestBed.createComponent(ButtonHostComponent);

    fixture.detectChanges();

    const button: HTMLButtonElement =
      fixture.nativeElement.querySelector('button');

    expect(button).toBeTruthy();
    expect(button.textContent?.trim()).toBe('Save');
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
    expect(
      button.querySelector('.ec-button__spinner'),
    ).toBeTruthy();
  });

  it('should apply the requested variant', () => {
    const fixture = TestBed.createComponent(ButtonComponent);

    fixture.componentRef.setInput('variant', 'danger');
    fixture.detectChanges();

    const button: HTMLButtonElement =
      fixture.nativeElement.querySelector('button');

    expect(button.classList.contains('ec-button--danger')).toBe(true);
  });

  it('should apply the requested size', () => {
    const fixture = TestBed.createComponent(ButtonComponent);

    fixture.componentRef.setInput('size', 'lg');
    fixture.detectChanges();

    const button: HTMLButtonElement =
      fixture.nativeElement.querySelector('button');

    expect(button.classList.contains('ec-button--lg')).toBe(true);
  });
});