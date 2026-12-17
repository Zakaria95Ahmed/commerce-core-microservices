import { resolveApiBaseUrl } from '@frontend/platform-http';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export type StockMovementTypeCode = 'STOCK_IN' | 'STOCK_OUT' | 'ADJUSTMENT' | 'PURCHASE_ORDER';
export type PurchaseOrderStatusCode = 'DRAFT' | 'ORDERED' | 'RECEIVED' | 'CANCELLED';
export type NotificationChannelCode = 'EMAIL' | 'WHATSAPP' | 'IN_APP';

export interface StockMovementDto {
  readonly id: string;
  readonly productId: string;
  readonly sku: string;
  readonly productName: string;
  readonly movementType: StockMovementTypeCode;
  readonly quantityDelta: number;
  readonly balanceAfter: number;
  readonly referenceCode: string | null;
  readonly note: string | null;
  readonly createdBy: string;
  readonly createdAt: string;
}

export interface StockMovementPageDto {
  readonly items: readonly StockMovementDto[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

export interface SupplierDto {
  readonly id: string;
  readonly code: string;
  readonly name: string;
  readonly nameAr: string;
  readonly nameEn: string | null;
  readonly contactName: string | null;
  readonly phone: string | null;
  readonly email: string | null;
  readonly address: string | null;
  readonly active: boolean;
  readonly createdAt: string;
}

export interface PurchaseOrderItemDto {
  readonly id: string;
  readonly productId: string;
  readonly sku: string;
  readonly productName: string;
  readonly quantity: number;
  readonly unitCost: number;
  readonly lineTotal: number;
}

export interface PurchaseOrderDto {
  readonly id: string;
  readonly poNumber: string;
  readonly supplierId: string;
  readonly supplierName: string;
  readonly status: PurchaseOrderStatusCode;
  readonly allowedNextStatuses: readonly PurchaseOrderStatusCode[];
  readonly currencyCode: string;
  readonly totalCost: number;
  readonly notes: string | null;
  readonly createdBy: string;
  readonly orderedAt: string | null;
  readonly receivedAt: string | null;
  readonly items: readonly PurchaseOrderItemDto[];
  readonly createdAt: string;
}

export interface NotificationLogDto {
  readonly id: string;
  readonly channel: NotificationChannelCode;
  readonly recipient: string;
  readonly subject: string;
  readonly body: string;
  readonly status: string;
  readonly templateCode: string | null;
  readonly createdAt: string;
}

export interface NotificationPageDto {
  readonly items: readonly NotificationLogDto[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class AdminErpInventoryApiService {
  private readonly http = inject(HttpClient);

  listMovements(q = '', type = '', page = 0, size = 30): Promise<StockMovementPageDto> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (q.trim()) { params = params.set('q', q.trim()); }
    if (type.trim()) { params = params.set('type', type.trim()); }
    return firstValueFrom(
      this.http.get<StockMovementPageDto>(`${API_BASE}/api/v1/admin/inventory/movements`, { params })
    );
  }

  recordMovement(payload: {
    productId: string;
    movementType: StockMovementTypeCode;
    quantity: number;
    referenceCode?: string | null;
    note?: string | null;
  }): Promise<StockMovementDto> {
    return firstValueFrom(
      this.http.post<StockMovementDto>(`${API_BASE}/api/v1/admin/inventory/movements`, payload)
    );
  }

  listSuppliers(): Promise<readonly SupplierDto[]> {
    return firstValueFrom(
      this.http.get<readonly SupplierDto[]>(`${API_BASE}/api/v1/admin/erp/suppliers`)
    );
  }

  createSupplier(payload: {
    code: string;
    nameAr: string;
    nameEn?: string | null;
    contactName?: string | null;
    phone?: string | null;
    email?: string | null;
    address?: string | null;
    active: boolean;
  }): Promise<SupplierDto> {
    return firstValueFrom(
      this.http.post<SupplierDto>(`${API_BASE}/api/v1/admin/erp/suppliers`, payload)
    );
  }

  listPurchaseOrders(): Promise<readonly PurchaseOrderDto[]> {
    return firstValueFrom(
      this.http.get<readonly PurchaseOrderDto[]>(`${API_BASE}/api/v1/admin/erp/purchase-orders`)
    );
  }

  createPurchaseOrder(payload: {
    supplierId: string;
    currencyCode: string;
    notes?: string | null;
    items: readonly { productId: string; sku: string; productName: string; quantity: number; unitCost: number }[];
  }): Promise<PurchaseOrderDto> {
    return firstValueFrom(
      this.http.post<PurchaseOrderDto>(`${API_BASE}/api/v1/admin/erp/purchase-orders`, payload)
    );
  }

  updatePurchaseOrderStatus(poId: string, status: PurchaseOrderStatusCode): Promise<PurchaseOrderDto> {
    return firstValueFrom(
      this.http.patch<PurchaseOrderDto>(`${API_BASE}/api/v1/admin/erp/purchase-orders/${poId}/status`, { status })
    );
  }

  listNotifications(page = 0, size = 30): Promise<NotificationPageDto> {
    const params = new HttpParams().set('page', String(page)).set('size', String(size));
    return firstValueFrom(
      this.http.get<NotificationPageDto>(`${API_BASE}/api/v1/admin/notifications`, { params })
    );
  }

  sendTestNotification(payload: {
    channel: NotificationChannelCode;
    recipient: string;
    subject: string;
    body: string;
  }): Promise<NotificationLogDto> {
    return firstValueFrom(
      this.http.post<NotificationLogDto>(`${API_BASE}/api/v1/admin/notifications/test`, payload)
    );
  }
}