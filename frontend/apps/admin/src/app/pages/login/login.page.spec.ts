import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { LoginPageComponent } from './login.page';

describe('LoginPageComponent (Admin)', () => {
  it('renders Arabic login title by default and switches to English', async () => {
    await TestBed.configureTestingModule({
      imports: [LoginPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    const fixture = TestBed.createComponent(LoginPageComponent);
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('تسجيل الدخول');

    fixture.componentInstance.toggleLanguage();
    fixture.detectChanges();

    expect(el.textContent).toContain('Sign In');
  });
});