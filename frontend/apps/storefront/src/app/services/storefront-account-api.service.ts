import { resolveApiBaseUrl } from '@frontend/platform-http';
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { StorefrontOrderDto } from './storefront-order-api.service';

export interface CustomerAddressDto {
  readonly id: string;
  readonly label: string;
  readonly recipientName: string;
  readonly phone: string;
  readonly city: string;
  readonly streetAddress: string;
  readonly notes: string | null;
  readonly defaultAddress: boolean;
}

export interface CustomerProfileDto {
  readonly id: string;
  readonly userId: string;
  readonly fullName: string;
  readonly email: string;
  readonly phone: string | null;
  readonly preferredLocale: string;
  readonly addresses: readonly CustomerAddressDto[];
  readonly updatedAt: string;
}

export interface MyOrdersPageDto {
  readonly items: readonly StorefrontOrderDto[];
  readonly totalElements: number;
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class StorefrontAccountApiService {
  private readonly http = inject(HttpClient);

  getProfile(): Promise<CustomerProfileDto> {
    return firstValueFrom(this.http.get<CustomerProfileDto>(`${API_BASE}/api/v1/customer/profile`));
  }

  updateProfile(payload: { fullName: string; email: string; phone?: string | null; preferredLocale: string }): Promise<CustomerProfileDto> {
    return firstValueFrom(this.http.put<CustomerProfileDto>(`${API_BASE}/api/v1/customer/profile`, payload));
  }

  addAddress(payload: {
    label: string;
    recipientName: string;
    phone: string;
    city: string;
    streetAddress: string;
    notes?: string | null;
    defaultAddress: boolean;
  }): Promise<CustomerProfileDto> {
    return firstValueFrom(this.http.post<CustomerProfileDto>(`${API_BASE}/api/v1/customer/addresses`, payload));
  }

  deleteAddress(addressId: string): Promise<CustomerProfileDto> {
    return firstValueFrom(this.http.delete<CustomerProfileDto>(`${API_BASE}/api/v1/customer/addresses/${addressId}`));
  }

  getMyOrders(): Promise<MyOrdersPageDto> {
    return firstValueFrom(this.http.get<MyOrdersPageDto>(`${API_BASE}/api/v1/orders/my`));
  }
}