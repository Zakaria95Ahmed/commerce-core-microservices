import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { resolveApiBaseUrl } from '@frontend/platform-http';
import { firstValueFrom } from 'rxjs';

export interface AdminShippingZoneDto {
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
  readonly sortOrder: number;
  readonly active: boolean;
  readonly updatedAt: string;
}

export interface SaveShippingZonePayload {
  readonly code: string;
  readonly nameAr: string;
  readonly nameEn?: string | null;
  readonly citiesCsv: string;
  readonly shippingFee: number;
  readonly freeShippingThreshold?: number | null;
  readonly estimatedDaysMin: number;
  readonly estimatedDaysMax: number;
  readonly sortOrder: number;
  readonly active: boolean;
}

export interface AdminShippingCarrierDto {
  readonly id: string;
  readonly code: string;
  readonly name: string;
  readonly nameAr: string;
  readonly nameEn: string | null;
  readonly trackingUrlTemplate: string | null;
  readonly contactPhone: string | null;
  readonly active: boolean;
  readonly updatedAt: string;
}

export interface SaveShippingCarrierPayload {
  readonly code: string;
  readonly nameAr: string;
  readonly nameEn?: string | null;
  readonly trackingUrlTemplate?: string | null;
  readonly contactPhone?: string | null;
  readonly active: boolean;
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class AdminShippingApiService {
  private readonly http = inject(HttpClient);

  listZones(): Promise<readonly AdminShippingZoneDto[]> {
    return firstValueFrom(this.http.get<readonly AdminShippingZoneDto[]>(`${API_BASE}/api/v1/admin/shipping/zones`));
  }

  createZone(payload: SaveShippingZonePayload): Promise<AdminShippingZoneDto> {
    return firstValueFrom(this.http.post<AdminShippingZoneDto>(`${API_BASE}/api/v1/admin/shipping/zones`, payload));
  }

  updateZone(id: string, payload: SaveShippingZonePayload): Promise<AdminShippingZoneDto> {
    return firstValueFrom(this.http.put<AdminShippingZoneDto>(`${API_BASE}/api/v1/admin/shipping/zones/${id}`, payload));
  }

  deleteZone(id: string): Promise<void> {
    return firstValueFrom(this.http.delete<void>(`${API_BASE}/api/v1/admin/shipping/zones/${id}`));
  }

  listCarriers(): Promise<readonly AdminShippingCarrierDto[]> {
    return firstValueFrom(this.http.get<readonly AdminShippingCarrierDto[]>(`${API_BASE}/api/v1/admin/shipping/carriers`));
  }

  createCarrier(payload: SaveShippingCarrierPayload): Promise<AdminShippingCarrierDto> {
    return firstValueFrom(this.http.post<AdminShippingCarrierDto>(`${API_BASE}/api/v1/admin/shipping/carriers`, payload));
  }

  updateCarrier(id: string, payload: SaveShippingCarrierPayload): Promise<AdminShippingCarrierDto> {
    return firstValueFrom(this.http.put<AdminShippingCarrierDto>(`${API_BASE}/api/v1/admin/shipping/carriers/${id}`, payload));
  }

  deleteCarrier(id: string): Promise<void> {
    return firstValueFrom(this.http.delete<void>(`${API_BASE}/api/v1/admin/shipping/carriers/${id}`));
  }
}