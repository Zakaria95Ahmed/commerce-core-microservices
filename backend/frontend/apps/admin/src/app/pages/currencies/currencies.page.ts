import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminCurrencyDto,
  AdminStoreConfigApiService,
} from '../../services/admin-store-config-api.service';

interface EditableCurrencyRow {
  readonly dto: AdminCurrencyDto;
  rateInput: string;
  activeInput: boolean;
}

@Component({
  selector: 'admin-currencies-page',
  templateUrl: './currencies.page.html',
  styleUrl: './currencies.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminCurrenciesPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  private readonly api = inject(AdminStoreConfigApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly rows = signal<EditableCurrencyRow[]>([]);
  readonly loading = signal<boolean>(true);
  readonly busyCode = signal<string | null>(null);

  async ngOnInit(): Promise<void> {
    await this.loadCurrencies();
  }

  async loadCurrencies(): Promise<void> {
    this.loading.set(true);
    try {
      const list = await this.api.listCurrencies();
      this.rows.set(
        list.map((dto) => ({
          dto,
          rateInput: String(dto.rateFromBase),
          activeInput: dto.active,
        }))
      );
    } finally {
      this.loading.set(false);
    }
  }

  updateRateField(code: string, value: string): void {
    this.rows.update((list) =>
      list.map((row) => (row.dto.code === code ? { ...row, rateInput: value } : row))
    );
  }

  updateActiveField(code: string, active: boolean): void {
    this.rows.update((list) =>
      list.map((row) => (row.dto.code === code ? { ...row, activeInput: active } : row))
    );
  }

  async saveRow(row: EditableCurrencyRow): Promise<void> {
    const rate = Number.parseFloat(row.rateInput);
    if (Number.isNaN(rate) || rate <= 0) {
      this.toast.warning(this.i18n.t('errors.VALIDATION_FAILED'));
      return;
    }

    this.busyCode.set(row.dto.code);
    try {
      const updated = await this.api.updateCurrency(row.dto.code, rate, row.activeInput);
      this.rows.update((list) =>
        list.map((item) =>
          item.dto.code === updated.code
            ? { dto: updated, rateInput: String(updated.rateFromBase), activeInput: updated.active }
            : item
        )
      );
      this.toast.success(`${updated.code}: ${this.i18n.t('common.save')}`);
    } finally {
      this.busyCode.set(null);
    }
  }
}