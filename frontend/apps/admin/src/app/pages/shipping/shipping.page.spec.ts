import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthStateService } from '@frontend/platform-auth';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminShippingPageComponent } from './shipping.page';

describe('AdminShippingPageComponent (P2-3)', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminShippingPageComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: AuthStateService,
          useValue: {
            user: signal({ id: '1', username: 'superadmin', fullName: 'Admin', roles: ['SUPER_ADMIN'], permissions: [] }),
            hasPermission: () => true,
          },
        },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('loads shipping zones and carriers overview', async () => {
    const fixture = TestBed.createComponent(AdminShippingPageComponent);
    const comp = fixture.componentInstance;

    const initP = comp.ngOnInit();
    httpMock.expectOne((r) => r.method === 'GET' && r.url.endsWith('/api/v1/admin/shipping/zones')).flush([
      {
        id: 'z-1', code: 'CAIRO_GIZA', name: 'القاهرة الكبرى', nameAr: 'القاهرة الكبرى', nameEn: 'Greater Cairo',
        citiesCsv: 'القاهرة,الجيزة', cities: ['القاهرة', 'الجيزة'], shippingFee: 50, freeShippingThreshold: 1500,
        estimatedDaysMin: 1, estimatedDaysMax: 2, estimatedDeliveryDays: '1-2', sortOrder: 1, active: true, updatedAt: '2026-12-17T10:00:00Z',
      },
    ]);
    httpMock.expectOne((r) => r.method === 'GET' && r.url.endsWith('/api/v1/admin/shipping/carriers')).flush([
      {
        id: 'c-1', code: 'BOSTA', name: 'بوسطة', nameAr: 'بوسطة', nameEn: 'Bosta',
        trackingUrlTemplate: 'https://bosta.co/{trackingNumber}', contactPhone: '16154', active: true, updatedAt: '2026-12-17T10:00:00Z',
      },
    ]);
    await initP;

    expect(comp.zones().length).toBe(1);
    expect(comp.carriers().length).toBe(1);
  });
});