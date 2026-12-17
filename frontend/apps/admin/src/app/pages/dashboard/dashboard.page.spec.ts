import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminDashboardPageComponent } from './dashboard.page';

describe('AdminDashboardPageComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminDashboardPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => { httpMock.verify(); });

  it('renders KPI summary metrics and top products from /api/v1/admin/reports/summary', async () => {
    const fixture = TestBed.createComponent(AdminDashboardPageComponent);
    fixture.detectChanges();

    httpMock.expectOne('http://localhost:8080/api/v1/admin/reports/summary').flush({
      totalOrders: 3,
      pendingOrders: 1,
      grossRevenue: 4500,
      baseCurrency: 'EGP',
      activeProducts: 8,
      lowStockProducts: 2,
      totalUsers: 2,
      openTickets: 1,
      activeCoupons: 2,
      ordersByStatus: { PLACED: 1, DELIVERED: 2 },
      topProducts: [{ sku: 'SW-PRO-001', name: 'ساعة ذكية ألترا برو', unitsSold: 2, revenue: 3798 }],
      generatedAt: '2026-12-14T00:00:00Z',
    });

    await fixture.whenStable();
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('4,500.00');
    expect(text).toContain('ساعة ذكية ألترا برو');
    expect(fixture.componentInstance.statusRows()).toHaveLength(2);
  });
});