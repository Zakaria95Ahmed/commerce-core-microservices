import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminCommerceApiService,
  AdminPaymentTxDto,
} from '../../services/admin-commerce-api.service';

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
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly transactions = signal<readonly AdminPaymentTxDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly busyId = signal<string | null>(null);
  readonly searchQuery = signal<string>('');
  readonly statusFilter = signal<string>('');

  async ngOnInit(): Promise<void> {
    await this.loadPayments();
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