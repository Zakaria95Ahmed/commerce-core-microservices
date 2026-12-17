import { resolveApiBaseUrl } from '@frontend/platform-http';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export type PaymentTxStatusCode = 'PENDING' | 'COD_PENDING' | 'PAID' | 'FAILED' | 'REFUNDED';

export interface AdminPaymentTxDto {
  readonly id: string;
  readonly orderId: string;
  readonly orderNumber: string;
  readonly paymentMethod: string;
  readonly status: PaymentTxStatusCode;
  readonly amount: number;
  readonly currencyCode: string;
  readonly providerReference: string;
  readonly refundReason: string | null;
  readonly refundedAt: string | null;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface AdminPaymentTxPageDto {
  readonly items: readonly AdminPaymentTxDto[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

export interface AdminCustomerAddressDto {
  readonly id: string;
  readonly label: string;
  readonly recipientName: string;
  readonly phone: string;
  readonly city: string;
  readonly streetAddress: string;
  readonly notes: string | null;
  readonly defaultAddress: boolean;
}

export interface AdminCustomerProfileDto {
  readonly id: string;
  readonly userId: string;
  readonly fullName: string;
  readonly email: string;
  readonly phone: string | null;
  readonly preferredLocale: string;
  readonly addresses: readonly AdminCustomerAddressDto[];
  readonly updatedAt: string;
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class AdminCommerceApiService {
  private readonly http = inject(HttpClient);

  listPayments(q = '', status = '', page = 0, size = 30): Promise<AdminPaymentTxPageDto> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (q.trim()) { params = params.set('q', q.trim()); }
    if (status.trim()) { params = params.set('status', status.trim()); }
    return firstValueFrom(
      this.http.get<AdminPaymentTxPageDto>(`${API_BASE}/api/v1/admin/payments`, { params })
    );
  }

  refundPayment(txId: string, reason?: string): Promise<AdminPaymentTxDto> {
    return firstValueFrom(
      this.http.post<AdminPaymentTxDto>(`${API_BASE}/api/v1/admin/payments/${txId}/refund`, {
        reason: reason?.trim() || null,
      })
    );
  }

  listCustomers(): Promise<readonly AdminCustomerProfileDto[]> {
    return firstValueFrom(
      this.http.get<readonly AdminCustomerProfileDto[]>(`${API_BASE}/api/v1/admin/customers`)
    );
  }
}