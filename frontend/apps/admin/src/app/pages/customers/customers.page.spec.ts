import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminCustomersPageComponent } from './customers.page';

describe('AdminCustomersPageComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminCustomersPageComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => { httpMock.verify(); });

  it('loads CRM overview and filters customers by RFM segment', async () => {
    const fixture = TestBed.createComponent(AdminCustomersPageComponent);
    fixture.detectChanges();

    httpMock.expectOne('http://localhost:8080/api/v1/admin/crm/overview').flush({
      kpis: {
        totalCustomers: 1,
        newCustomersLast30Days: 1,
        repeatCustomers: 1,
        repeatPurchaseRate: 100,
        totalLifetimeValue: 15000,
        averageOrderValue: 7500,
        currencyCode: 'EGP',
        openTasksCount: 0,
        overdueTasksCount: 0,
        segmentCounts: { VIP: 1, LOYAL: 0, NEW: 0, REGULAR: 0, AT_RISK: 0, LEAD: 0 },
      },
      customers: [
        {
          email: 'vip@store.eg',
          userId: 'u-1',
          username: 'vipuser',
          fullName: 'عميل مميز',
          phone: '01001234567',
          city: 'القاهرة',
          registeredAccount: true,
          rfmSegment: 'VIP',
          lifecycleStage: 'AUTO',
          healthScore: 95,
          tags: ['VIP'],
          marketingOptIn: true,
          acquisitionSource: 'STOREFRONT',
          assignedOwner: null,
          ordersCount: 2,
          completedOrdersCount: 2,
          totalSpent: 15000,
          averageOrderValue: 7500,
          currencyCode: 'EGP',
          firstOrderAt: '2026-12-01T00:00:00Z',
          lastOrderAt: '2026-12-14T00:00:00Z',
          daysSinceLastOrder: 1,
          addressesCount: 1,
          openTasksCount: 0,
          openTicketsCount: 0,
          interactionsCount: 1,
          createdAt: '2026-12-01T00:00:00Z',
        },
      ],
      upcomingTasks: [],
      generatedAt: '2026-12-15T00:00:00Z',
    });

    await new Promise((resolve) => setTimeout(resolve, 0));
    fixture.detectChanges();
    expect(fixture.componentInstance.filteredCustomers()).toHaveLength(1);
    fixture.componentInstance.segmentFilter.set('AT_RISK');
    expect(fixture.componentInstance.filteredCustomers()).toHaveLength(0);
  });
});