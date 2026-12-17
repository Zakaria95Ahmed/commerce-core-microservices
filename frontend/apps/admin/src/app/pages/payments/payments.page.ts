import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminCommerceApiService,
  AdminPaymentTxDto,
} from '../../services/admin-commerce-api.service';
import {
  AdminServerExportService,
  PaymentProviderStatusDto,
  ReconciliationSummaryDto,
  ServerExportFormat,
} from '../../services/admin-server-export.service';

@Component({
  selector: 'admin-payments-page',
  templateUrl: './payments.page.html',
  styleUrl: './payments.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminPaymentsPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  private readonly api = inject(AdminCommerceApiService);
  private readonly exportApi = inject(AdminServerExportService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly canExportPayments = computed(() => {
    const isSuper = this.auth.user()?.roles?.includes('SUPER_ADMIN') ?? false;
    return isSuper || this.auth.hasPermission('order:export');
  });

  readonly transactions = signal<readonly AdminPaymentTxDto[]>([]);
  readonly providers = signal<readonly PaymentProviderStatusDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly loadingProviders = signal<boolean>(true);
  readonly reconciling = signal<boolean>(false);
  readonly lastReconcile = signal<ReconciliationSummaryDto | null>(null);
  readonly exportingFormat = signal<ServerExportFormat | null>(null);
  readonly busyId = signal<string | null>(null);
  readonly searchQuery = signal<string>('');
  readonly statusFilter = signal<string>('');

  async ngOnInit(): Promise<void> {
    await Promise.all([this.loadPayments(), this.loadProviders()]);
  }

  async loadPayments(): Promise<void> {
    this.loading.set(true);
    try {
      const page = await this.api.listPayments(this.searchQuery(), this.statusFilter());
      this.transactions.set(page.items);
    } finally {
      this.loading.set(false);
    }
  }

  async loadProviders(): Promise<void> {
    this.loadingProviders.set(true);
    try {
      this.providers.set(await this.exportApi.listPaymentProviders());
    } catch {
      this.providers.set([]);
    } finally {
      this.loadingProviders.set(false);
    }
  }

  async onTriggerReconciliation(): Promise<void> {
    if (this.reconciling()) return;
    this.reconciling.set(true);
    try {
      const summary = await this.exportApi.triggerPaymentReconciliation();
      this.lastReconcile.set(summary);
      this.toast.success(
        this.isAr()
          ? `اكتملت التسوية: تم فحص ${summary.checkedCount} معاملة وتحديث ${summary.updatedCount}.`
          : `Reconciliation complete: checked ${summary.checkedCount}, updated ${summary.updatedCount}.`
      );
      await this.loadPayments();
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.reconciling.set(false);
    }
  }

  async onQuickExport(format: ServerExportFormat): Promise<void> {
    if (this.exportingFormat() !== null) return;
    this.exportingFormat.set(format);
    try {
      const job = await this.exportApi.requestExport(
        'PAYMENTS',
        format,
        this.searchQuery(),
        false,
        this.i18n.locale()
      );
      if (job.status === 'READY') {
        const fallback = job.fileName || `payments.${format.toLowerCase()}`;
        await this.exportApi.downloadExportFile(job.id, fallback);
        this.toast.success(
          this.isAr() ? `تم تصدير سجل المدفوعات (${format})` : `Payments exported (${format})`
        );
      } else {
        this.toast.success(
          this.isAr()
            ? 'تمت جدولة تصدير المدفوعات في الخلفية؛ يمكنك متابعته من لوحة الإحصائيات.'
            : 'Payments export queued in background; check Dashboard Export Center.'
        );
      }
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.exportingFormat.set(null);
    }
  }

  async onRefund(tx: AdminPaymentTxDto): Promise<void> {
    if (tx.status !== 'PAID' || this.busyId() === tx.id) { return; }
    const reason = window.prompt(
      this.isAr()
        ? `أدخل سبب استرداد المعاملة ${tx.providerReference}:`
        : `Enter refund reason for ${tx.providerReference}:`,
      this.isAr() ? 'استرداد بناءً على طلب العميل' : 'Customer requested refund'
    );
    if (reason === null) { return; }

    this.busyId.set(tx.id);
    try {
      const updated = await this.api.refundPayment(tx.id, reason);
      this.transactions.update((list) => list.map((item) => (item.id === updated.id ? updated : item)));
      this.toast.success(
        this.isAr() ? `تم استرداد المعاملة ${updated.providerReference}` : `Refunded ${updated.providerReference}`
      );
    } finally {
      this.busyId.set(null);
    }
  }
}