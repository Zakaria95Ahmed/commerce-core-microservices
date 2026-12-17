import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { resolveApiBaseUrl } from '@frontend/platform-http';
import { firstValueFrom } from 'rxjs';

export type ServerExportReportType = 'ORDERS' | 'PRODUCTS' | 'CUSTOMERS' | 'PAYMENTS';
export type ServerExportFormat = 'XLSX' | 'DOCX' | 'PDF' | 'CSV';
export type ServerExportStatus = 'QUEUED' | 'RUNNING' | 'READY' | 'FAILED';

export interface ServerExportJobDto {
  readonly id: string;
  readonly reportType: ServerExportReportType;
  readonly format: ServerExportFormat;
  readonly locale: string;
  readonly status: ServerExportStatus;
  readonly rowCount: number;
  readonly asyncMode: boolean;
  readonly fileName: string | null;
  readonly downloadUrl: string | null;
  readonly requestedBy: string;
  readonly errorMessage: string | null;
  readonly createdAt: string;
  readonly completedAt: string | null;
}

export interface PaymentProviderStatusDto {
  readonly code: string;
  readonly displayNameAr: string;
  readonly displayNameEn: string;
  readonly market: string;
  readonly mode: 'NOT_CONFIGURED' | 'SANDBOX' | 'LIVE';
  readonly enabled: boolean;
  readonly configured: boolean;
  readonly supportedMethods: readonly string[];
}

export interface ReconciliationSummaryDto {
  readonly checkedCount: number;
  readonly updatedCount: number;
  readonly executedAt: string;
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class AdminServerExportService {
  private readonly http = inject(HttpClient);

  requestExport(
    reportType: ServerExportReportType,
    format: ServerExportFormat,
    q = '',
    forceAsync = false,
    locale?: 'ar' | 'en'
  ): Promise<ServerExportJobDto> {
    const headers = locale ? new HttpHeaders({ 'Accept-Language': locale }) : undefined;
    return firstValueFrom(
      this.http.post<ServerExportJobDto>(
        `${API_BASE}/api/v1/admin/reports/exports`,
        {
          reportType,
          format,
          q: q.trim() || null,
          forceAsync,
        },
        headers ? { headers } : undefined
      )
    );
  }

  listExportJobs(): Promise<readonly ServerExportJobDto[]> {
    return firstValueFrom(
      this.http.get<readonly ServerExportJobDto[]>(`${API_BASE}/api/v1/admin/reports/exports`)
    );
  }

  getExportJob(jobId: string): Promise<ServerExportJobDto> {
    return firstValueFrom(
      this.http.get<ServerExportJobDto>(`${API_BASE}/api/v1/admin/reports/exports/${jobId}`)
    );
  }

  async downloadExportFile(jobId: string, fallbackName: string): Promise<void> {
    const blob = await firstValueFrom(
      this.http.get(`${API_BASE}/api/v1/admin/reports/exports/${jobId}/download`, {
        responseType: 'blob',
      })
    );
    if (typeof document === 'undefined' || typeof URL === 'undefined') return;
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = fallbackName;
    link.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  listPaymentProviders(): Promise<readonly PaymentProviderStatusDto[]> {
    return firstValueFrom(
      this.http.get<readonly PaymentProviderStatusDto[]>(`${API_BASE}/api/v1/admin/payments/providers`)
    );
  }

  triggerPaymentReconciliation(): Promise<ReconciliationSummaryDto> {
    return firstValueFrom(
      this.http.post<ReconciliationSummaryDto>(`${API_BASE}/api/v1/admin/payments/reconcile`, {})
    );
  }
}