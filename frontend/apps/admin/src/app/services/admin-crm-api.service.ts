import { resolveApiBaseUrl } from '@frontend/platform-http';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export type CrmSegmentCode = 'VIP' | 'LOYAL' | 'NEW' | 'REGULAR' | 'AT_RISK' | 'LEAD' | 'WINBACK';
export type CrmChannelCode = 'NOTE' | 'CALL' | 'WHATSAPP' | 'EMAIL' | 'MEETING' | 'RETENTION';
export type CrmTaskPriority = 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT';
export type CrmTaskStatus = 'OPEN' | 'IN_PROGRESS' | 'DONE' | 'CANCELLED';

export interface CrmCustomerSummaryDto {
  readonly email: string;
  readonly userId: string | null;
  readonly username: string | null;
  readonly fullName: string;
  readonly phone: string | null;
  readonly city: string | null;
  readonly registeredAccount: boolean;
  readonly rfmSegment: CrmSegmentCode;
  readonly lifecycleStage: string;
  readonly healthScore: number;
  readonly tags: readonly string[];
  readonly marketingOptIn: boolean;
  readonly acquisitionSource: string;
  readonly assignedOwner: string | null;
  readonly ordersCount: number;
  readonly completedOrdersCount: number;
  readonly totalSpent: number;
  readonly averageOrderValue: number;
  readonly currencyCode: string;
  readonly firstOrderAt: string | null;
  readonly lastOrderAt: string | null;
  readonly daysSinceLastOrder: number;
  readonly addressesCount: number;
  readonly openTasksCount: number;
  readonly openTicketsCount: number;
  readonly interactionsCount: number;
  readonly createdAt: string;
}

export interface CrmKpiSummaryDto {
  readonly totalCustomers: number;
  readonly newCustomersLast30Days: number;
  readonly repeatCustomers: number;
  readonly repeatPurchaseRate: number;
  readonly totalLifetimeValue: number;
  readonly averageOrderValue: number;
  readonly currencyCode: string;
  readonly openTasksCount: number;
  readonly overdueTasksCount: number;
  readonly segmentCounts: Record<string, number>;
}

export interface CrmTaskDto {
  readonly id: string;
  readonly customerEmail: string;
  readonly title: string;
  readonly description: string | null;
  readonly priority: CrmTaskPriority;
  readonly status: CrmTaskStatus;
  readonly dueDate: string | null;
  readonly overdue: boolean;
  readonly assignedTo: string | null;
  readonly createdBy: string;
  readonly createdAt: string;
  readonly completedAt: string | null;
}

export interface CrmInteractionDto {
  readonly id: string;
  readonly customerEmail: string;
  readonly channel: CrmChannelCode;
  readonly summary: string;
  readonly details: string | null;
  readonly createdBy: string;
  readonly createdAt: string;
}

export interface CrmAddressDto {
  readonly id: string;
  readonly label: string;
  readonly recipientName: string;
  readonly phone: string;
  readonly city: string;
  readonly streetAddress: string;
  readonly notes: string | null;
  readonly defaultAddress: boolean;
}

export interface CrmOrderBriefDto {
  readonly id: string;
  readonly orderNumber: string;
  readonly trackingCode: string;
  readonly orderStatus: string;
  readonly paymentStatus: string;
  readonly totalAmount: number;
  readonly currencyCode: string;
  readonly createdAt: string;
}

export interface CrmTicketBriefDto {
  readonly id: string;
  readonly ticketNumber: string;
  readonly trackingCode: string;
  readonly subject: string;
  readonly status: string;
  readonly priority: string;
  readonly createdAt: string;
}

export interface CrmOverviewDto {
  readonly kpis: CrmKpiSummaryDto;
  readonly customers: readonly CrmCustomerSummaryDto[];
  readonly upcomingTasks: readonly CrmTaskDto[];
  readonly generatedAt: string;
}

export interface CrmCustomer360Dto {
  readonly summary: CrmCustomerSummaryDto;
  readonly addresses: readonly CrmAddressDto[];
  readonly orders: readonly CrmOrderBriefDto[];
  readonly tickets: readonly CrmTicketBriefDto[];
  readonly interactions: readonly CrmInteractionDto[];
  readonly tasks: readonly CrmTaskDto[];
}

export interface UpsertCrmContactPayload {
  readonly email: string;
  readonly fullName?: string | null;
  readonly phone?: string | null;
  readonly city?: string | null;
  readonly tags: readonly string[];
  readonly lifecycleStage: string;
  readonly marketingOptIn: boolean;
  readonly acquisitionSource: string;
  readonly assignedOwner?: string | null;
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class AdminCrmApiService {
  private readonly http = inject(HttpClient);

  getOverview(): Promise<CrmOverviewDto> {
    return firstValueFrom(this.http.get<CrmOverviewDto>(`${API_BASE}/api/v1/admin/crm/overview`));
  }

  getCustomer360(email: string): Promise<CrmCustomer360Dto> {
    const params = new HttpParams().set('email', email.trim());
    return firstValueFrom(
      this.http.get<CrmCustomer360Dto>(`${API_BASE}/api/v1/admin/crm/customers/detail`, { params })
    );
  }

  createContact(payload: UpsertCrmContactPayload): Promise<CrmCustomerSummaryDto> {
    return firstValueFrom(
      this.http.post<CrmCustomerSummaryDto>(`${API_BASE}/api/v1/admin/crm/contacts`, payload)
    );
  }

  updateContact(payload: UpsertCrmContactPayload): Promise<CrmCustomerSummaryDto> {
    return firstValueFrom(
      this.http.put<CrmCustomerSummaryDto>(`${API_BASE}/api/v1/admin/crm/contacts`, payload)
    );
  }

  addInteraction(payload: {
    customerEmail: string;
    channel: CrmChannelCode;
    summary: string;
    details?: string | null;
  }): Promise<CrmInteractionDto> {
    return firstValueFrom(
      this.http.post<CrmInteractionDto>(`${API_BASE}/api/v1/admin/crm/interactions`, payload)
    );
  }

  deleteInteraction(id: string): Promise<void> {
    return firstValueFrom(
      this.http.delete<void>(`${API_BASE}/api/v1/admin/crm/interactions/${id}`)
    );
  }

  createTask(payload: {
    customerEmail: string;
    title: string;
    description?: string | null;
    priority: CrmTaskPriority;
    dueDate?: string | null;
    assignedTo?: string | null;
  }): Promise<CrmTaskDto> {
    return firstValueFrom(
      this.http.post<CrmTaskDto>(`${API_BASE}/api/v1/admin/crm/tasks`, payload)
    );
  }

  updateTaskStatus(id: string, status: CrmTaskStatus): Promise<CrmTaskDto> {
    return firstValueFrom(
      this.http.patch<CrmTaskDto>(`${API_BASE}/api/v1/admin/crm/tasks/${id}/status`, { status })
    );
  }

  deleteTask(id: string): Promise<void> {
    return firstValueFrom(
      this.http.delete<void>(`${API_BASE}/api/v1/admin/crm/tasks/${id}`)
    );
  }
}