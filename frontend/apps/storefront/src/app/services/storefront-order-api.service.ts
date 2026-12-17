import { resolveApiBaseUrl } from '@frontend/platform-http';
import { isPlatformBrowser } from '@angular/common';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, PLATFORM_ID, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export type OrderStatusCode =
  | 'PLACED'
  | 'PROCESSING'
  | 'QUALITY_CHECK'
  | 'DISPATCHED'
  | 'DELIVERED'
  | 'CANCELLED'
  | 'RETURNED';

export type PaymentMethodCode = 'COD' | 'CARD_SANDBOX';
export type PaymentStatusCode = 'PENDING' | 'PAID' | 'FAILED' | 'REFUNDED' | 'COD_PENDING';

export interface StorefrontShippingZoneDto {
  readonly id: string;
  readonly code: string;
  readonly name: string;
  readonly nameAr: string;
  readonly nameEn: string | null;
  readonly citiesCsv: string;
  readonly cities: readonly string[];
  readonly shippingFee: number;
  readonly freeShippingThreshold: number | null;
  readonly estimatedDaysMin: number;
  readonly estimatedDaysMax: number;
  readonly estimatedDeliveryDays: string;
}

export interface PlaceOrderItemPayload {
  readonly productId: string;
  readonly quantity: number;
}

export interface PlaceOrderPayload {
  readonly customerName: string;
  readonly customerEmail: string;
  readonly customerPhone: string;
  readonly shippingCity: string;
  readonly shippingAddress: string;
  readonly shippingNotes?: string | null;
  readonly couponCode?: string | null;
  readonly paymentMethod: PaymentMethodCode;
  readonly items: readonly PlaceOrderItemPayload[];
}

export interface StorefrontOrderItemDto {
  readonly id: string;
  readonly productId: string;
  readonly sku: string;
  readonly productSlug: string;
  readonly productName: string;
  readonly primaryImageUrl: string | null;
  readonly unitPrice: number;
  readonly quantity: number;
  readonly lineTotal: number;
}

export interface StorefrontOrderHistoryDto {
  readonly id: string;
  readonly fromStatus: OrderStatusCode | null;
  readonly toStatus: OrderStatusCode;
  readonly note: string | null;
  readonly changedBy: string | null;
  readonly changedAt: string;
}

export interface StorefrontOrderDto {
  readonly id: string;
  readonly trackingCode: string;
  readonly orderNumber: string;
  readonly customerName: string;
  readonly customerEmail: string;
  readonly customerPhone: string;
  readonly shippingCity: string;
  readonly shippingAddress: string;
  readonly shippingNotes: string | null;
  readonly paymentMethod: PaymentMethodCode;
  readonly paymentStatus: PaymentStatusCode;
  readonly paymentReference: string | null;
  readonly orderStatus: OrderStatusCode;
  readonly allowedNextStatuses: readonly OrderStatusCode[];
  readonly currencyCode: string;
  readonly couponCode?: string | null;
  readonly discountAmount?: number;
  readonly subtotalAmount: number;
  readonly shippingAmount: number;
  readonly taxAmount: number;
  readonly totalAmount: number;
  readonly totalItemsCount: number;
  readonly items: readonly StorefrontOrderItemDto[];
  readonly statusHistory: readonly StorefrontOrderHistoryDto[];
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

const API_BASE = resolveApiBaseUrl();
const RECENT_ORDER_PREFIX = 'ecom_recent_invoice_v1:';

@Injectable({ providedIn: 'root' })
export class StorefrontOrderApiService {
  private readonly http = inject(HttpClient);
  private readonly platformId = inject(PLATFORM_ID);
  private readonly recentOrders = new Map<string, StorefrontOrderDto>();

  listShippingZones(): Promise<readonly StorefrontShippingZoneDto[]> {
    return firstValueFrom(
      this.http.get<readonly StorefrontShippingZoneDto[]>(`${API_BASE}/api/v1/shipping/zones`)
    );
  }

  placeOrder(payload: PlaceOrderPayload, idempotencyKey: string): Promise<StorefrontOrderDto> {
    const headers = new HttpHeaders({ 'Idempotency-Key': idempotencyKey });
    return firstValueFrom(
      this.http.post<StorefrontOrderDto>(`${API_BASE}/api/v1/orders`, payload, { headers })
    );
  }

  trackOrder(trackingCode: string): Promise<StorefrontOrderDto> {
    return firstValueFrom(
      this.http.get<StorefrontOrderDto>(
        `${API_BASE}/api/v1/orders/track/${encodeURIComponent(trackingCode.trim())}`
      )
    );
  }

  async downloadPublicInvoicePdf(trackingCode: string, orderNumber: string, locale: 'ar' | 'en'): Promise<void> {
    const headers = new HttpHeaders({ 'Accept-Language': locale });
    const blob = await firstValueFrom(
      this.http.get(`${API_BASE}/api/v1/orders/track/${encodeURIComponent(trackingCode.trim())}/invoice.pdf`, {
        headers,
        responseType: 'blob',
      })
    );
    this.triggerPdfBlobDownload(blob, `invoice-${orderNumber}.pdf`);
  }

  async downloadMyOrderInvoicePdf(orderId: string, orderNumber: string, locale: 'ar' | 'en'): Promise<void> {
    const headers = new HttpHeaders({ 'Accept-Language': locale });
    const blob = await firstValueFrom(
      this.http.get(`${API_BASE}/api/v1/orders/my/${encodeURIComponent(orderId)}/invoice.pdf`, {
        headers,
        responseType: 'blob',
      })
    );
    this.triggerPdfBlobDownload(blob, `invoice-${orderNumber}.pdf`);
  }

  private triggerPdfBlobDownload(blob: Blob, filename: string): void {
    if (!isPlatformBrowser(this.platformId) || typeof document === 'undefined' || typeof URL === 'undefined') {
      return;
    }
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename;
    link.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  rememberPlacedOrder(order: StorefrontOrderDto): void {
    this.recentOrders.set(order.trackingCode, order);
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }
    try {
      sessionStorage.setItem(`${RECENT_ORDER_PREFIX}${order.trackingCode}`, JSON.stringify(order));
    } catch {
      // ignore sessionStorage quota errors
    }
  }

  getPlacedOrderSnapshot(trackingCode: string): StorefrontOrderDto | null {
    const key = trackingCode.trim();
    const cached = this.recentOrders.get(key);
    if (cached) {
      return cached;
    }
    if (!isPlatformBrowser(this.platformId)) {
      return null;
    }
    try {
      const raw = sessionStorage.getItem(`${RECENT_ORDER_PREFIX}${key}`);
      if (!raw) {
        return null;
      }
      const parsed = JSON.parse(raw) as StorefrontOrderDto;
      this.recentOrders.set(key, parsed);
      return parsed;
    } catch {
      return null;
    }
  }
}