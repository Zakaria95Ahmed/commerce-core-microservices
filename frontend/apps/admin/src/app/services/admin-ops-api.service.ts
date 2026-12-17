import { resolveApiBaseUrl } from '@frontend/platform-http';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface TopProductMetricDto {
  readonly sku: string;
  readonly name: string;
  readonly unitsSold: number;
  readonly revenue: number;
}

export interface DashboardSummaryDto {
  readonly totalOrders: number;
  readonly pendingOrders: number;
  readonly grossRevenue: number;
  readonly baseCurrency: string;
  readonly activeProducts: number;
  readonly lowStockProducts: number;
  readonly totalUsers: number;
  readonly openTickets: number;
  readonly activeCoupons: number;
  readonly ordersByStatus: Record<string, number>;
  readonly topProducts: readonly TopProductMetricDto[];
  readonly generatedAt: string;
}

export type TicketStatusCode = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED';
export type TicketPriorityCode = 'LOW' | 'NORMAL' | 'HIGH';

export interface TicketReplyDto {
  readonly id: string;
  readonly authorName: string;
  readonly authorType: string;
  readonly message: string;
  readonly createdAt: string;
}

export interface SupportTicketDto {
  readonly id: string;
  readonly ticketNumber: string;
  readonly trackingCode: string;
  readonly customerName: string;
  readonly customerEmail: string;
  readonly customerPhone: string | null;
  readonly orderNumber: string | null;
  readonly subject: string;
  readonly message: string;
  readonly status: TicketStatusCode;
  readonly priority: TicketPriorityCode;
  readonly replies: readonly TicketReplyDto[];
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface SupportTicketPageDto {
  readonly items: readonly SupportTicketDto[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

export interface AuditLogDto {
  readonly id: string;
  readonly actorUserId: string | null;
  readonly actorUsername: string;
  readonly action: string;
  readonly entityType: string;
  readonly entityId: string | null;
  readonly summary: string;
  readonly ipAddress: string | null;
  readonly occurredAt: string;
}

export interface AuditLogPageDto {
  readonly items: readonly AuditLogDto[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

export interface PermissionSummaryDto {
  readonly id: number;
  readonly code: string;
  readonly descriptionAr: string;
  readonly descriptionEn: string;
}

export interface UserPermissionOverrideDto {
  readonly id: string;
  readonly permissionCode: string;
  readonly descriptionAr: string;
  readonly descriptionEn: string;
  readonly effect: 'ALLOW' | 'DENY';
  readonly reason: string | null;
  readonly createdAt: string;
}

export interface RoleSummaryDto {
  readonly id: number;
  readonly code: string;
  readonly nameAr: string;
  readonly nameEn: string;
  readonly permissions: readonly string[];
}

export interface AdminUserDto {
  readonly id: string;
  readonly username: string;
  readonly email: string;
  readonly fullName: string;
  readonly preferredLocale: string;
  readonly active: boolean;
  readonly locked: boolean;
  readonly roles: readonly string[];
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface CreateAdminUserPayload {
  readonly username: string;
  readonly email: string;
  readonly fullName: string;
  readonly password: string;
  readonly roleCodes: readonly string[];
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class AdminOpsApiService {
  private readonly http = inject(HttpClient);

  getDashboardSummary(): Promise<DashboardSummaryDto> {
    return firstValueFrom(
      this.http.get<DashboardSummaryDto>(`${API_BASE}/api/v1/admin/reports/summary`)
    );
  }

  listTickets(q = '', status = '', page = 0, size = 30): Promise<SupportTicketPageDto> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (q.trim()) { params = params.set('q', q.trim()); }
    if (status.trim()) { params = params.set('status', status.trim()); }
    return firstValueFrom(
      this.http.get<SupportTicketPageDto>(`${API_BASE}/api/v1/admin/support/tickets`, { params })
    );
  }

  replyTicket(ticketId: string, message: string): Promise<SupportTicketDto> {
    return firstValueFrom(
      this.http.post<SupportTicketDto>(`${API_BASE}/api/v1/admin/support/tickets/${ticketId}/replies`, {
        message: message.trim(),
      })
    );
  }

  updateTicketStatus(ticketId: string, status: TicketStatusCode): Promise<SupportTicketDto> {
    return firstValueFrom(
      this.http.patch<SupportTicketDto>(`${API_BASE}/api/v1/admin/support/tickets/${ticketId}/status`, {
        status,
      })
    );
  }

  listAuditLogs(q = '', entityType = '', page = 0, size = 40): Promise<AuditLogPageDto> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (q.trim()) { params = params.set('q', q.trim()); }
    if (entityType.trim()) { params = params.set('entityType', entityType.trim()); }
    return firstValueFrom(
      this.http.get<AuditLogPageDto>(`${API_BASE}/api/v1/admin/audit`, { params })
    );
  }

  listUsers(): Promise<readonly AdminUserDto[]> {
    return firstValueFrom(
      this.http.get<readonly AdminUserDto[]>(`${API_BASE}/api/v1/admin/users`)
    );
  }

  listRoles(): Promise<readonly RoleSummaryDto[]> {
    return firstValueFrom(
      this.http.get<readonly RoleSummaryDto[]>(`${API_BASE}/api/v1/admin/roles`)
    );
  }

  createUser(payload: CreateAdminUserPayload): Promise<AdminUserDto> {
    return firstValueFrom(
      this.http.post<AdminUserDto>(`${API_BASE}/api/v1/admin/users`, payload)
    );
  }

  updateUserStatus(userId: string, active: boolean): Promise<AdminUserDto> {
    return firstValueFrom(
      this.http.patch<AdminUserDto>(`${API_BASE}/api/v1/admin/users/${userId}/status`, { active })
    );
  }

  listPermissions(): Promise<readonly PermissionSummaryDto[]> {
    return firstValueFrom(
      this.http.get<readonly PermissionSummaryDto[]>(`${API_BASE}/api/v1/admin/permissions`)
    );
  }

  listUserOverrides(userId: string): Promise<readonly UserPermissionOverrideDto[]> {
    return firstValueFrom(
      this.http.get<readonly UserPermissionOverrideDto[]>(`${API_BASE}/api/v1/admin/users/${userId}/overrides`)
    );
  }

  upsertUserOverride(
    userId: string,
    payload: { permissionCode: string; effect: 'ALLOW' | 'DENY'; reason?: string | null }
  ): Promise<UserPermissionOverrideDto> {
    return firstValueFrom(
      this.http.put<UserPermissionOverrideDto>(`${API_BASE}/api/v1/admin/users/${userId}/overrides`, payload)
    );
  }

  deleteUserOverride(userId: string, overrideId: string): Promise<void> {
    return firstValueFrom(
      this.http.delete<void>(`${API_BASE}/api/v1/admin/users/${userId}/overrides/${overrideId}`)
    );
  }

  updateUserRoles(userId: string, roleCodes: readonly string[]): Promise<AdminUserDto> {
    return firstValueFrom(
      this.http.put<AdminUserDto>(`${API_BASE}/api/v1/admin/users/${userId}/roles`, { roleCodes })
    );
  }
}