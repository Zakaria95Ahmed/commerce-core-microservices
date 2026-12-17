import { Component } from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
} from '@angular/forms';

import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';

import { TextFieldComponent } from './text-field';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule, TextFieldComponent],
  template: `
    <form [formGroup]="form">
      <ec-text-field
        id="email"
        label="Email address"
        type="email"
        [required]="true"
        hint="Enter your email address"
        formControlName="email"
      />
    </form>
  `,
})
class ReactiveFormHostComponent {
  readonly form = new FormGroup({
    email: new FormControl('initial@example.com', {
      nonNullable: true,
    }),
  });
}

describe('TextFieldComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [
        TextFieldComponent,
        ReactiveFormHostComponent,
      ],
    }).compileComponents();
  });

  it('should render the label, value, type and required state', () => {
    const fixture = TestBed.createComponent(ReactiveFormHostComponent);

    fixture.detectChanges();

    const input: HTMLInputElement =
      fixture.nativeElement.querySelector('input');

    const label: HTMLLabelElement =
      fixture.nativeElement.querySelector('label');

    expect(label.textContent).toContain('Email address');
    expect(input.value).toBe('initial@example.com');
    expect(input.type).toBe('email');
    expect(input.required).toBe(true);
  });

  it('should update the FormControl when the user types', () => {
    const fixture = TestBed.createComponent(ReactiveFormHostComponent);

    fixture.detectChanges();

    const input: HTMLInputElement =
      fixture.nativeElement.querySelector('input');

    input.value = 'new@example.com';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    expect(fixture.componentInstance.form.controls.email.value)
      .toBe('new@example.com');
  });

  it('should mark the FormControl as touched on blur', () => {
    const fixture = TestBed.createComponent(ReactiveFormHostComponent);

    fixture.detectChanges();

    const input: HTMLInputElement =
      fixture.nativeElement.querySelector('input');

    input.dispatchEvent(new Event('blur'));
    fixture.detectChanges();

    expect(fixture.componentInstance.form.controls.email.touched)
      .toBe(true);
  });

  it('should reflect the disabled state from the FormControl', () => {
    const fixture = TestBed.createComponent(ReactiveFormHostComponent);

    fixture.componentInstance.form.controls.email.disable();
    fixture.detectChanges();

    const input: HTMLInputElement =
      fixture.nativeElement.querySelector('input');

    expect(input.disabled).toBe(true);
  });

  it('should render the validation error and associate it with the input', () => {
    const fixture = TestBed.createComponent(TextFieldComponent);

    fixture.componentRef.setInput('id', 'email');
    fixture.componentRef.setInput('label', 'Email address');
    fixture.componentRef.setInput('invalid', true);
    fixture.componentRef.setInput('errorMessage', 'Invalid email address');

    fixture.detectChanges();

    const input: HTMLInputElement =
      fixture.nativeElement.querySelector('input');

    const error: HTMLElement =
      fixture.nativeElement.querySelector('#email-error');

    expect(input.getAttribute('aria-invalid')).toBe('true');
    expect(input.getAttribute('aria-describedby')).toBe('email-error');
    expect(error.textContent?.trim()).toBe('Invalid email address');
  });

  it('should associate the hint with the input', () => {
    const fixture = TestBed.createComponent(TextFieldComponent);

    fixture.componentRef.setInput('id', 'username');
    fixture.componentRef.setInput('label', 'Username');
    fixture.componentRef.setInput('hint', 'Choose a unique username');

    fixture.detectChanges();

    const input: HTMLInputElement =
      fixture.nativeElement.querySelector('input');

    const hint: HTMLElement =
      fixture.nativeElement.querySelector('#username-hint');

    expect(input.getAttribute('aria-describedby')).toBe('username-hint');
    expect(hint.textContent?.trim()).toBe('Choose a unique username');
  });
});