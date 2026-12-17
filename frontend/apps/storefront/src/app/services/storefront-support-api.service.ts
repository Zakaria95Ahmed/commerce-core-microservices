import { resolveApiBaseUrl } from '@frontend/platform-http';
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface PublicTicketReplyDto {
  readonly id: string;
  readonly authorName: string;
  readonly authorType: string;
  readonly message: string;
  readonly createdAt: string;
}

export interface PublicSupportTicketDto {
  readonly id: string;
  readonly ticketNumber: string;
  readonly trackingCode: string;
  readonly customerName: string;
  readonly customerEmail: string;
  readonly orderNumber: string | null;
  readonly subject: string;
  readonly message: string;
  readonly status: string;
  readonly priority: string;
  readonly replies: readonly PublicTicketReplyDto[];
  readonly createdAt: string;
}

export interface OpenSupportTicketPayload {
  readonly customerName: string;
  readonly customerEmail: string;
  readonly customerPhone?: string | null;
  readonly orderNumber?: string | null;
  readonly subject: string;
  readonly message: string;
  readonly priority: 'LOW' | 'NORMAL' | 'HIGH';
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class StorefrontSupportApiService {
  private readonly http = inject(HttpClient);

  openTicket(payload: OpenSupportTicketPayload): Promise<PublicSupportTicketDto> {
    return firstValueFrom(
      this.http.post<PublicSupportTicketDto>(`${API_BASE}/api/v1/support/tickets`, payload)
    );
  }

  trackTicket(trackingCode: string): Promise<PublicSupportTicketDto> {
    return firstValueFrom(
      this.http.get<PublicSupportTicketDto>(
        `${API_BASE}/api/v1/support/tickets/track/${encodeURIComponent(trackingCode.trim())}`
      )
    );
  }
}