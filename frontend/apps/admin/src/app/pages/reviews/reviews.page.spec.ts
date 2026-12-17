import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthStateService } from '@frontend/platform-auth';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminReviewsPageComponent } from './reviews.page';

describe('AdminReviewsPageComponent (P2-1)', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminReviewsPageComponent],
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

  it('loads reviews overview and moderates a review with admin reply', async () => {
    const fixture = TestBed.createComponent(AdminReviewsPageComponent);
    const comp = fixture.componentInstance;

    const initP = comp.ngOnInit();
    httpMock.expectOne((r) => r.method === 'GET' && r.url.endsWith('/api/v1/admin/catalog/reviews')).flush({
      totalCount: 1,
      approvedCount: 1,
      pendingCount: 0,
      hiddenCount: 0,
      averageRating: 5.0,
      items: [
        {
          id: 'rev-1',
          productId: 'p-1',
          productSku: 'SKU-1',
          productSlug: 'watch-1',
          productName: 'ساعة ذكية',
          userId: 'u-1',
          authorName: 'عميل تجريبي',
          rating: 5,
          title: 'ممتازة',
          comment: 'منتج رائع',
          verifiedPurchase: true,
          status: 'APPROVED',
          adminReply: null,
          createdAt: '2026-12-17T10:00:00Z',
          updatedAt: '2026-12-17T10:00:00Z',
        },
      ],
    });
    await initP;

    expect(comp.reviews().length).toBe(1);
    comp.setDraftReply('rev-1', 'شكرًا لك!');

    const modP = comp.onModerate(comp.reviews()[0], 'HIDDEN');
    const patchReq = httpMock.expectOne(
      (r) => r.method === 'PATCH' && r.url.endsWith('/api/v1/admin/catalog/reviews/rev-1/moderate')
    );
    expect(patchReq.request.body).toEqual({ status: 'HIDDEN', adminReply: 'شكرًا لك!' });
    patchReq.flush({ ...comp.reviews()[0], status: 'HIDDEN', adminReply: 'شكرًا لك!' });

    await Promise.resolve();
    await Promise.resolve();
    httpMock.expectOne((r) => r.method === 'GET' && r.url.endsWith('/api/v1/admin/catalog/reviews')).flush({
      totalCount: 1,
      approvedCount: 0,
      pendingCount: 0,
      hiddenCount: 1,
      averageRating: 5.0,
      items: [{ ...comp.reviews()[0], status: 'HIDDEN', adminReply: 'شكرًا لك!' }],
    });

    await modP;
    expect(comp.reviews()[0].status).toBe('HIDDEN');
  });
});