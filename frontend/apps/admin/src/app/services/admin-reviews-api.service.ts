import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { resolveApiBaseUrl } from '@frontend/platform-http';
import { firstValueFrom } from 'rxjs';

export type ReviewStatusCode = 'APPROVED' | 'PENDING' | 'HIDDEN';

export interface AdminProductReviewDto {
  readonly id: string;
  readonly productId: string;
  readonly productSku: string;
  readonly productSlug: string;
  readonly productName: string;
  readonly userId: string;
  readonly authorName: string;
  readonly rating: number;
  readonly title: string | null;
  readonly comment: string;
  readonly verifiedPurchase: boolean;
  readonly status: ReviewStatusCode;
  readonly adminReply: string | null;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface AdminReviewsOverviewDto {
  readonly totalCount: number;
  readonly approvedCount: number;
  readonly pendingCount: number;
  readonly hiddenCount: number;
  readonly averageRating: number;
  readonly items: readonly AdminProductReviewDto[];
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class AdminReviewsApiService {
  private readonly http = inject(HttpClient);

  listReviews(q = '', status = ''): Promise<AdminReviewsOverviewDto> {
    let params = new HttpParams();
    if (q.trim()) params = params.set('q', q.trim());
    if (status.trim()) params = params.set('status', status.trim());
    return firstValueFrom(
      this.http.get<AdminReviewsOverviewDto>(`${API_BASE}/api/v1/admin/catalog/reviews`, { params })
    );
  }

  moderateReview(id: string, status: ReviewStatusCode, adminReply?: string | null): Promise<AdminProductReviewDto> {
    return firstValueFrom(
      this.http.patch<AdminProductReviewDto>(`${API_BASE}/api/v1/admin/catalog/reviews/${id}/moderate`, {
        status,
        adminReply: adminReply?.trim() || null,
      })
    );
  }

  deleteReview(id: string): Promise<void> {
    return firstValueFrom(
      this.http.delete<void>(`${API_BASE}/api/v1/admin/catalog/reviews/${id}`)
    );
  }
}