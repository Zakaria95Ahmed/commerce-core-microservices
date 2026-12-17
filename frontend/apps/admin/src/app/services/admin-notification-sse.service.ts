import { isPlatformBrowser } from '@angular/common';
import { Injectable, OnDestroy, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { resolveApiBaseUrl } from '@frontend/platform-http';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminErpInventoryApiService,
  NotificationLogDto,
} from './admin-erp-inventory-api.service';

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class AdminNotificationSseService implements OnDestroy {
  private readonly api = inject(AdminErpInventoryApiService);
  private readonly auth = inject(AuthStateService);
  private readonly i18n = inject(I18nService);
  private readonly toast = inject(ToastNotificationService);
  private readonly platformId = inject(PLATFORM_ID);

  readonly notifications = signal<readonly NotificationLogDto[]>([]);
  readonly unreadCount = signal<number>(0);
  readonly connected = signal<boolean>(false);
  readonly loading = signal<boolean>(false);

  readonly hasUnread = computed(() => this.unreadCount() > 0);

  private activeController: AbortController | null = null;
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null;
  private running = false;
  private reconnectAttempt = 0;

  async start(): Promise<void> {
    if (!isPlatformBrowser(this.platformId) || this.running) {
      return;
    }
    if (!this.auth.isAuthenticated()) {
      return;
    }
    if (!this.auth.hasPermission('order:read') && !this.auth.hasPermission('audit:read')) {
      return;
    }
    this.running = true;
    await this.loadRecent();
    void this.openStreamLoop();
  }

  stop(): void {
    this.running = false;
    this.connected.set(false);
    if (this.reconnectTimer !== null) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    if (this.activeController) {
      this.activeController.abort();
      this.activeController = null;
    }
  }

  markAllRead(): void {
    this.unreadCount.set(0);
  }

  async loadRecent(): Promise<void> {
    this.loading.set(true);
    try {
      const page = await this.api.listNotifications(0, 15);
      this.notifications.set(page.items);
    } catch {
      // ignore transient load failures
    } finally {
      this.loading.set(false);
    }
  }

  handleIncomingEvent(rawEventName: string, rawData: string): void {
    if (rawEventName === 'connected') {
      this.connected.set(true);
      this.reconnectAttempt = 0;
      return;
    }
    if (rawEventName === 'ping' || !rawData.trim()) {
      return;
    }
    try {
      const parsed = JSON.parse(rawData) as NotificationLogDto;
      if (!parsed || !parsed.id) {
        return;
      }
      const alreadyPresent = this.notifications().some((n) => n.id === parsed.id);
      this.notifications.update((list) =>
        [parsed, ...list.filter((item) => item.id !== parsed.id)].slice(0, 25)
      );
      if (!alreadyPresent) {
        this.unreadCount.update((c) => c + 1);
        const prefix = this.i18n.locale() === 'ar' ? 'إشعار جديد: ' : 'New notification: ';
        this.toast.success(`${prefix}${parsed.subject}`);
      }
    } catch {
      // ignore malformed SSE JSON frames
    }
  }

  ngOnDestroy(): void {
    this.stop();
  }

  private async openStreamLoop(): Promise<void> {
    if (!this.running || !isPlatformBrowser(this.platformId)) {
      return;
    }
    const token = this.auth.accessToken();
    if (!token) {
      this.stop();
      return;
    }

    const controller = new AbortController();
    this.activeController = controller;

    try {
      const response = await fetch(`${API_BASE}/api/v1/admin/notifications/stream`, {
        method: 'GET',
        headers: {
          Authorization: `Bearer ${token}`,
          Accept: 'text/event-stream',
        },
        signal: controller.signal,
      });

      if (!response.ok || !response.body) {
        throw new Error(`SSE stream HTTP ${response.status}`);
      }

      this.connected.set(true);
      this.reconnectAttempt = 0;

      const reader = response.body.getReader();
      const decoder = new TextDecoder('utf-8');
      let buffer = '';

      while (this.running) {
        const { value, done } = await reader.read();
        if (done) {
          break;
        }
        buffer += decoder.decode(value, { stream: true });
        buffer = this.consumeSseBuffer(buffer);
      }
    } catch {
      // Connection closed, timed out, or aborted — schedule reconnect if still running
    } finally {
      this.connected.set(false);
      if (this.activeController === controller) {
        this.activeController = null;
      }
      if (this.running && this.auth.accessToken()) {
        const delayMs = Math.min(15_000, 3_000 * Math.pow(1.5, this.reconnectAttempt));
        this.reconnectAttempt++;
        this.reconnectTimer = setTimeout(() => {
          this.reconnectTimer = null;
          void this.openStreamLoop();
        }, delayMs);
      }
    }
  }

  private consumeSseBuffer(buffer: string): string {
    const normalized = buffer.replace(/\r\n/g, '\n');
    const blocks = normalized.split('\n\n');
    const remainder = blocks.pop() ?? '';

    for (const block of blocks) {
      let eventName = 'message';
      const dataLines: string[] = [];
      for (const line of block.split('\n')) {
        if (line.startsWith('event:')) {
          eventName = line.slice(6).trim();
        } else if (line.startsWith('data:')) {
          dataLines.push(line.slice(5).trim());
        }
      }
      if (dataLines.length > 0) {
        this.handleIncomingEvent(eventName, dataLines.join('\n'));
      }
    }
    return remainder;
  }
}