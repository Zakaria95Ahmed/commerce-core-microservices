import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import { AdminOrderApiService, AdminOrderDto } from '../../services/admin-order-api.service';

@Component({
  selector: 'admin-orders-trash-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="space-y-5 text-start">
      <div class="cz-admin-card rounded-xl p-4 flex flex-wrap items-center justify-between gap-3">
        <div class="space-y-0.5">
          <h1 class="text-lg font-extrabold text-[var(--color-text)]">{{ isAr() ? 'سلة محذوفات الطلبات' : 'Orders Trash' }}</h1>
          <p class="text-xs text-[var(--color-text-muted)]">
            {{ isAr() ? 'يمكنك استرجاع الطلبات المحذوفة مؤقتًا إلى قائمة الطلبات أو حذفها نهائيًا.' : 'Restore soft-deleted orders back to active orders or permanently delete them.' }}
          </p>
        </div>
        <button type="button" class="h-9 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer" (click)="loadTrash()">
          <span>↻</span><span>{{ isAr() ? 'تحديث' : 'Refresh' }}</span>
        </button>
      </div>

      <div class="cz-admin-card rounded-xl overflow-x-auto">
        @if (loading()) {
          <p class="p-8 text-center text-sm text-[var(--color-text-muted)]">{{ i18n.t('common.loading') }}</p>
        } @else if (trashed().length === 0) {
          <p class="p-10 text-center text-sm text-[var(--color-text-muted)]">{{ isAr() ? 'سلة محذوفات الطلبات فارغة حاليًا.' : 'Orders trash is currently empty.' }}</p>
        } @else {
          <table class="w-full border-collapse text-xs text-start">
            <thead>
              <tr class="border-b border-[var(--color-border)] bg-[var(--color-surface)] text-[var(--color-text-muted)] font-bold">
                <th class="py-3.5 px-4 text-start">{{ isAr() ? 'رقم الطلب' : 'Order #' }}</th>
                <th class="py-3.5 px-4 text-start">{{ isAr() ? 'العميل' : 'Customer' }}</th>
                <th class="py-3.5 px-4 text-start">{{ isAr() ? 'الإجمالي' : 'Total' }}</th>
                <th class="py-3.5 px-4 text-start">{{ isAr() ? 'تاريخ الحذف' : 'Deleted At' }}</th>
                <th class="py-3.5 px-4 text-end">{{ isAr() ? 'إجراءات' : 'Actions' }}</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-[var(--color-border)]">
              @for (ord of trashed(); track ord.id) {
                <tr class="hover:bg-[var(--color-surface)]/70">
                  <td class="py-3 px-4 font-mono font-bold numeric-isolate">{{ ord.orderNumber }}</td>
                  <td class="py-3 px-4 font-bold text-[var(--color-text)]">{{ ord.customerName }}</td>
                  <td class="py-3 px-4 font-bold numeric-isolate">{{ i18n.formatMoney(ord.totalAmount, ord.currencyCode) }}</td>
                  <td class="py-3 px-4 text-[var(--color-text-muted)] numeric-isolate">{{ ord.deletedAt ? i18n.formatDate(ord.deletedAt) : '—' }}</td>
                  <td class="py-3 px-4 text-end">
                    <div class="inline-flex items-center gap-2">
                      @if (auth.hasPermission('order:restore')) {
                        <button type="button" [disabled]="busyId() === ord.id" class="h-8 px-3.5 rounded-lg bg-[#16b57c] hover:bg-[#119c6a] text-white text-xs font-bold cursor-pointer disabled:opacity-50" (click)="onRestore(ord)">{{ i18n.t('common.restore') }}</button>
                      }
                      @if (auth.hasPermission('order:delete:hard')) {
                        <button type="button" [disabled]="busyId() === ord.id" class="h-8 px-3.5 rounded-lg bg-[#dc2626] hover:bg-[#b91c1c] text-white text-xs font-bold cursor-pointer disabled:opacity-50" (click)="openHardDeleteDialog(ord)">{{ isAr() ? 'حذف نهائي' : 'Delete Forever' }}</button>
                      }
                    </div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        }
      </div>

      @if (hardDeleteTarget(); as target) {
        <div class="fixed inset-0 z-50 bg-black/55 backdrop-blur-xs flex items-center justify-center p-4" (click)="closeHardDeleteDialog()">
          <div class="w-full max-w-md rounded-xl border border-[var(--color-border)] bg-[var(--color-card)] p-6 space-y-4 text-start shadow-2xl" (click)="$event.stopPropagation()">
            <div class="space-y-1">
              <h2 class="text-base font-extrabold text-red-600">{{ isAr() ? 'تأكيد الحذف النهائي للطلب' : 'Confirm Permanent Order Deletion' }}</h2>
              <p class="text-xs text-[var(--color-text-muted)]">{{ isAr() ? 'اكتب رقم الطلب وأدخل كلمة مرور المدير العام للتأكيد:' : 'Type the order number and your current admin password to confirm:' }}</p>
              <p class="p-2.5 rounded-lg bg-[var(--color-surface)] border border-[var(--color-border)] text-xs font-mono font-bold select-all numeric-isolate">{{ target.orderNumber }}</p>
            </div>
            <div class="space-y-2.5">
              <input type="text" dir="ltr" autocomplete="off" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm font-mono numeric-isolate focus:outline-none focus:border-red-500" [placeholder]="target.orderNumber" [value]="confirmInput()" (input)="confirmInput.set($any($event.target).value)" />
              <div class="relative">
                <input
                  [type]="showConfirmPassword() ? 'text' : 'password'"
                  autocomplete="current-password"
                  class="w-full h-10 ps-3.5 pe-10 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm focus:outline-none focus:border-red-500"
                  [placeholder]="isAr() ? 'كلمة مرور المدير العام *' : 'Current admin password *'"
                  [value]="confirmPassword()"
                  (input)="confirmPassword.set($any($event.target).value)"
                  (keyup.enter)="canConfirmHardDelete() && confirmHardDelete()"
                />
                <button type="button" class="absolute inset-y-0 end-0 px-3 text-sm cursor-pointer" (click)="showConfirmPassword.set(!showConfirmPassword())">
                  {{ showConfirmPassword() ? '🔓' : '🔒' }}
                </button>
              </div>
            </div>
            <div class="flex justify-end gap-2">
              <button type="button" class="h-10 px-4 rounded-lg border border-[var(--color-border)] text-xs font-bold cursor-pointer" (click)="closeHardDeleteDialog()">{{ i18n.t('common.cancel') }}</button>
              <button type="button" [disabled]="!canConfirmHardDelete() || busyId() === target.id" class="h-10 px-5 rounded-lg bg-red-600 hover:bg-red-700 text-white text-xs font-bold cursor-pointer disabled:opacity-40" (click)="confirmHardDelete()">{{ isAr() ? 'تأكيد الحذف النهائي' : 'Delete Permanently' }}</button>
            </div>
          </div>
        </div>
      }
    </section>
  `,
})
export class AdminOrdersTrashPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  private readonly api = inject(AdminOrderApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly trashed = signal<readonly AdminOrderDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly busyId = signal<string | null>(null);
  readonly hardDeleteTarget = signal<AdminOrderDto | null>(null);
  readonly confirmInput = signal<string>('');
  readonly confirmPassword = signal<string>('');
  readonly showConfirmPassword = signal<boolean>(false);
  private lastLoadedLocale: string | null = null;

  readonly canConfirmHardDelete = computed(() => {
    const target = this.hardDeleteTarget();
    if (!target || this.confirmPassword().trim().length === 0) return false;
    return this.confirmInput().trim().toLowerCase() === target.orderNumber.trim().toLowerCase();
  });

  constructor() {
    effect(() => {
      const loc = this.i18n.locale();
      if (this.lastLoadedLocale !== null && this.lastLoadedLocale !== loc) {
        this.lastLoadedLocale = loc;
        void this.loadTrash();
      }
    });
  }

  async ngOnInit(): Promise<void> {
    this.lastLoadedLocale = this.i18n.locale();
    await this.loadTrash();
  }

  async loadTrash(): Promise<void> {
    this.loading.set(true);
    try {
      const page = await this.api.listTrashedOrders();
      this.trashed.set(page.items);
    } finally {
      this.loading.set(false);
    }
  }

  async onRestore(ord: AdminOrderDto): Promise<void> {
    if (this.busyId() === ord.id) return;
    this.busyId.set(ord.id);
    try {
      await this.api.restoreOrder(ord.id);
      this.toast.success(this.isAr() ? `تم استرجاع الطلب ${ord.orderNumber}` : `Restored order ${ord.orderNumber}`);
      await this.loadTrash();
    } finally {
      this.busyId.set(null);
    }
  }

  openHardDeleteDialog(ord: AdminOrderDto): void {
    this.hardDeleteTarget.set(ord);
    this.confirmInput.set('');
    this.confirmPassword.set('');
    this.showConfirmPassword.set(false);
  }

  closeHardDeleteDialog(): void {
    this.hardDeleteTarget.set(null);
    this.confirmInput.set('');
    this.confirmPassword.set('');
  }

  async confirmHardDelete(): Promise<void> {
    const target = this.hardDeleteTarget();
    if (!target || this.busyId() === target.id || !this.canConfirmHardDelete()) return;
    this.busyId.set(target.id);
    try {
      await this.api.hardDeleteOrder(target.id, this.confirmInput().trim(), this.confirmPassword());
      this.toast.success(this.isAr() ? `تم حذف الطلب ${target.orderNumber} نهائيًا وتوثيقه في التدقيق` : `Permanently deleted ${target.orderNumber}`);
      this.closeHardDeleteDialog();
      await this.loadTrash();
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.busyId.set(null);
    }
  }
}