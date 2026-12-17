import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminErpInventoryApiService,
  NotificationChannelCode,
  NotificationLogDto,
} from '../../services/admin-erp-inventory-api.service';

@Component({
  selector: 'admin-notifications-page',
  imports: [FormsModule],
  templateUrl: './notifications.page.html',
  styleUrl: './notifications.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminNotificationsPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  private readonly api = inject(AdminErpInventoryApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly logs = signal<readonly NotificationLogDto[]>([]);
  readonly loading = signal(true);
  readonly sending = signal(false);

  readonly channel = signal<NotificationChannelCode>('EMAIL');
  readonly recipient = signal('');
  readonly subject = signal('');
  readonly body = signal('');

  async ngOnInit(): Promise<void> {
    await this.loadLogs();
  }

  async loadLogs(): Promise<void> {
    this.loading.set(true);
    try {
      const page = await this.api.listNotifications();
      this.logs.set(page.items);
    } finally {
      this.loading.set(false);
    }
  }

  async onSendTest(): Promise<void> {
    if (!this.recipient().trim() || !this.subject().trim() || !this.body().trim()) {
      this.toast.warning(this.i18n.t('errors.VALIDATION_FAILED'));
      return;
    }
    this.sending.set(true);
    try {
      await this.api.sendTestNotification({
        channel: this.channel(),
        recipient: this.recipient().trim(),
        subject: this.subject().trim(),
        body: this.body().trim(),
      });
      this.subject.set('');
      this.body.set('');
      this.toast.success(this.isAr() ? 'تم إرسال الإشعار وتسجيله' : 'Notification sent');
      await this.loadLogs();
    } finally {
      this.sending.set(false);
    }
  }
}