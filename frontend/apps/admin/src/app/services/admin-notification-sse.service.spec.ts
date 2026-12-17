import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import { describe, expect, it, vi } from 'vitest';
import { AdminErpInventoryApiService } from './admin-erp-inventory-api.service';
import { AdminNotificationSseService } from './admin-notification-sse.service';

describe('AdminNotificationSseService (P1-3)', () => {
  it('processes incoming SSE notification frames, deduplicates, and updates unread badge', () => {
    const toastMock = { success: vi.fn(), error: vi.fn(), warning: vi.fn() };

    TestBed.configureTestingModule({
      providers: [
        { provide: AdminErpInventoryApiService, useValue: { listNotifications: vi.fn().mockResolvedValue({ items: [] }) } },
        { provide: AuthStateService, useValue: { isAuthenticated: signal(true), accessToken: signal('tok'), hasPermission: () => true } },
        { provide: I18nService, useValue: { locale: signal<'ar' | 'en'>('ar') } },
        { provide: ToastNotificationService, useValue: toastMock },
      ],
    });

    const sse = TestBed.inject(AdminNotificationSseService);
    sse.handleIncomingEvent('connected', '{"status":"CONNECTED"}');
    expect(sse.connected()).toBe(true);

    const payload = JSON.stringify({
      id: 'notif-1',
      channel: 'IN_APP',
      recipient: 'superadmin',
      subject: 'طلب جديد #ORD-99',
      body: 'تم إنشاء طلب جديد',
      status: 'SENT',
      templateCode: 'ORDER_PLACED',
      createdAt: '2026-12-17T12:00:00Z',
    });

    sse.handleIncomingEvent('notification', payload);
    sse.handleIncomingEvent('notification', payload); // duplicate ignored

    expect(sse.notifications().length).toBe(1);
    expect(sse.unreadCount()).toBe(1);
    expect(toastMock.success).toHaveBeenCalledTimes(1);

    sse.markAllRead();
    expect(sse.unreadCount()).toBe(0);
  });
});