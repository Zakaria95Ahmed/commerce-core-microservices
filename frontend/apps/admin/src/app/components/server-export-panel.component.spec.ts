import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import { describe, expect, it, vi } from 'vitest';
import {
  AdminServerExportService,
  ServerExportJobDto,
} from '../services/admin-server-export.service';
import { ServerExportPanelComponent } from './server-export-panel.component';

describe('ServerExportPanelComponent (P1-1)', () => {
  it('loads recent jobs and triggers sync download when READY', async () => {
    const readyJob: ServerExportJobDto = {
      id: 'job-1',
      reportType: 'ORDERS',
      format: 'XLSX',
      locale: 'ar',
      status: 'READY',
      rowCount: 12,
      asyncMode: false,
      fileName: 'orders-2026-12-17.xlsx',
      downloadUrl: '/api/v1/admin/reports/exports/job-1/download',
      requestedBy: 'superadmin',
      errorMessage: null,
      createdAt: '2026-12-17T10:00:00Z',
      completedAt: '2026-12-17T10:00:01Z',
    };

    const exportApiMock = {
      listExportJobs: vi.fn().mockResolvedValue([]),
      requestExport: vi.fn().mockResolvedValue(readyJob),
      downloadExportFile: vi.fn().mockResolvedValue(undefined),
      getExportJob: vi.fn().mockResolvedValue(readyJob),
    };

    const authMock = {
      user: signal({ username: 'superadmin', fullName: 'Admin', roles: ['SUPER_ADMIN'] }),
      hasPermission: vi.fn().mockReturnValue(true),
    };

    const i18nMock = {
      locale: signal<'ar' | 'en'>('ar'),
      t: (k: string) => k,
      formatDate: (v: string) => v,
      translateError: (c: string) => c,
    };

    const toastMock = {
      success: vi.fn(),
      error: vi.fn(),
      warning: vi.fn(),
    };

    TestBed.configureTestingModule({
      imports: [ServerExportPanelComponent],
      providers: [
        { provide: AdminServerExportService, useValue: exportApiMock },
        { provide: AuthStateService, useValue: authMock },
        { provide: I18nService, useValue: i18nMock },
        { provide: ToastNotificationService, useValue: toastMock },
      ],
    });

    const fixture = TestBed.createComponent(ServerExportPanelComponent);
    const comp = fixture.componentInstance;
    await comp.ngOnInit();

    expect(exportApiMock.listExportJobs).toHaveBeenCalledTimes(1);
    expect(comp.allowedReportOptions().length).toBe(4);

    await comp.triggerExport('XLSX');

    expect(exportApiMock.requestExport).toHaveBeenCalledWith('ORDERS', 'XLSX', '', false, 'ar');
    expect(exportApiMock.downloadExportFile).toHaveBeenCalledWith('job-1', 'orders-2026-12-17.xlsx');
    expect(comp.jobs().length).toBe(1);
  });
});