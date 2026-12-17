import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { StorefrontAccountPageComponent } from './account.page';

describe('StorefrontAccountPageComponent', () => {
  it('renders login form when customer is not authenticated', async () => {
    await TestBed.configureTestingModule({
      imports: [StorefrontAccountPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    const fixture = TestBed.createComponent(StorefrontAccountPageComponent);
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('تسجيل الدخول');
  });
});