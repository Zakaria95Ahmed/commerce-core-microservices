import { resolveApiBaseUrl } from '@frontend/platform-http';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export type AdminOrderStatus =
  | 'PLACED'
  | 'PROCESSING'
  | 'QUALITY_CHECK'
  | 'DISPATCHED'
  | 'DELIVERED'
  | 'CANCELLED'
  | 'RETURNED';

export type AdminPaymentMethod = 'COD' | 'CARD_SANDBOX';

export interface CreateAdminOrderItemPayload {
  readonly productId: string;
  readonly quantity: number;
}

export interface CreateAdminOrderPayload {
  readonly customerName: string;
  readonly customerEmail: string;
  readonly customerPhone: string;
  readonly shippingCity: string;
  readonly shippingAddress: string;
  readonly shippingNotes?: string | null;
  readonly couponCode?: string | null;
  readonly paymentMethod: AdminPaymentMethod;
  readonly items: readonly CreateAdminOrderItemPayload[];
}

export interface AdminOrderItemDto {
  readonly id: string;
  readonly productId: string;
  readonly sku: string;
  readonly productName: string;
  readonly unitPrice: number;
  readonly quantity: number;
  readonly lineTotal: number;
}

export interface AdminOrderHistoryDto {
  readonly id: string;
  readonly fromStatus: AdminOrderStatus | null;
  readonly toStatus: AdminOrderStatus;
  readonly note: string | null;
  readonly changedBy: string | null;
  readonly changedAt: string;
}

export interface AdminOrderDto {
  readonly id: string;
  readonly trackingCode: string;
  readonly orderNumber: string;
  readonly customerName: string;
  readonly customerEmail: string;
  readonly customerPhone: string;
  readonly shippingCity: string;
  readonly shippingAddress: string;
  readonly shippingNotes: string | null;
  readonly paymentMethod: string;
  readonly paymentStatus: string;
  readonly paymentReference: string | null;
  readonly orderStatus: AdminOrderStatus;
  readonly allowedNextStatuses: readonly AdminOrderStatus[];
  readonly currencyCode: string;
  readonly subtotalAmount: number;
  readonly shippingAmount: number;
  readonly taxAmount: number;
  readonly totalAmount: number;
  readonly totalItemsCount: number;
  readonly items: readonly AdminOrderItemDto[];
  readonly statusHistory: readonly AdminOrderHistoryDto[];
  readonly deleted?: boolean;
  readonly deletedAt?: string | null;
  readonly shippingZoneCode?: string | null;
  readonly shippingZoneName?: string | null;
  readonly carrierCode?: string | null;
  readonly carrierName?: string | null;
  readonly carrierTrackingNumber?: string | null;
  readonly carrierTrackingUrl?: string | null;
  readonly estimatedDeliveryDays?: string | null;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface AdminOrderPageDto {
  readonly items: readonly AdminOrderDto[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class AdminOrderApiService {
  private readonly http = inject(HttpClient);

  listOrders(filters: { q?: string; status?: string; page?: number; size?: number }): Promise<AdminOrderPageDto> {
    let params = new HttpParams()
      .set('page', String(filters.page ?? 0))
      .set('size', String(filters.size ?? 50));
    if (filters.q && filters.q.trim().length > 0) {
      params = params.set('q', filters.q.trim());
    }
    if (filters.status && filters.status.trim().length > 0) {
      params = params.set('status', filters.status.trim());
    }
    return firstValueFrom(
      this.http.get<AdminOrderPageDto>(`${API_BASE}/api/v1/admin/orders`, { params })
    );
  }

  listTrashedOrders(q = '', page = 0, size = 50): Promise<AdminOrderPageDto> {
    let params = new HttpParams()
      .set('page', String(page))
      .set('size', String(size));
    if (q.trim().length > 0) {
      params = params.set('q', q.trim());
    }
    return firstValueFrom(
      this.http.get<AdminOrderPageDto>(`${API_BASE}/api/v1/admin/orders/trash`, { params })
    );
  }

  createOrder(payload: CreateAdminOrderPayload): Promise<AdminOrderDto> {
    return firstValueFrom(
      this.http.post<AdminOrderDto>(`${API_BASE}/api/v1/admin/orders`, payload)
    );
  }

  updateStatus(orderId: string, status: AdminOrderStatus, note?: string): Promise<AdminOrderDto> {
    return firstValueFrom(
      this.http.patch<AdminOrderDto>(`${API_BASE}/api/v1/admin/orders/${orderId}/status`, {
        status,
        note: note?.trim() || null,
      })
    );
  }

  assignShipment(
    orderId: string,
    payload: {
      carrierCode?: string | null;
      carrierName?: string | null;
      trackingNumber: string;
      trackingUrl?: string | null;
      estimatedDeliveryDays?: string | null;
      markDispatched: boolean;
      note?: string | null;
    }
  ): Promise<AdminOrderDto> {
    return firstValueFrom(
      this.http.patch<AdminOrderDto>(`${API_BASE}/api/v1/admin/orders/${orderId}/shipment`, payload)
    );
  }

  softDeleteOrder(orderId: string): Promise<void> {
    return firstValueFrom(
      this.http.delete<void>(`${API_BASE}/api/v1/admin/orders/${orderId}`)
    );
  }

  restoreOrder(orderId: string): Promise<AdminOrderDto> {
    return firstValueFrom(
      this.http.post<AdminOrderDto>(`${API_BASE}/api/v1/admin/orders/${orderId}/restore`, {})
    );
  }

  async downloadInvoicePdf(orderId: string, orderNumber: string, locale: 'ar' | 'en'): Promise<void> {
    const headers = new HttpHeaders({ 'Accept-Language': locale });
    const blob = await firstValueFrom(
      this.http.get(`${API_BASE}/api/v1/admin/orders/${encodeURIComponent(orderId)}/invoice.pdf`, {
        headers,
        responseType: 'blob',
      })
    );
    if (typeof document === 'undefined' || typeof URL === 'undefined') return;
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `invoice-${orderNumber}.pdf`;
    link.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  hardDeleteOrder(orderId: string, confirmOrderNumber: string, confirmPassword: string): Promise<void> {
    return firstValueFrom(
      this.http.post<void>(`${API_BASE}/api/v1/admin/orders/${orderId}/hard-delete`, {
        confirmOrderNumber,
        confirmPassword,
      })
    );
  }
}