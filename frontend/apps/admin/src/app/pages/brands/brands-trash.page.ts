import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import { AdminBrandDto, AdminCatalogApiService } from '../../services/admin-catalog-api.service';

@Component({
  selector: 'admin-brands-trash-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="space-y-5 text-start">
      <div class="cz-admin-card rounded-xl p-4 flex flex-wrap items-center justify-between gap-3">
        <div class="space-y-0.5">
          <h1 class="text-lg font-extrabold text-[var(--color-text)]">{{ isAr() ? 'سلة محذوفات الماركات' : 'Brands Trash' }}</h1>
          <p class="text-xs text-[var(--color-text-muted)]">
            {{ isAr() ? 'يمكنك استرجاع الماركات المحذوفة مؤقتًا إلى المتجر أو حذفها نهائيًا.' : 'Restore soft-deleted brands back to the store or permanently delete them.' }}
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
          <p class="p-10 text-center text-sm text-[var(--color-text-muted)]">{{ isAr() ? 'سلة محذوفات الماركات فارغة حاليًا.' : 'Brands trash is currently empty.' }}</p>
        } @else {
          <table class="w-full border-collapse text-xs text-start">
            <thead>
              <tr class="border-b border-[var(--color-border)] bg-[var(--color-surface)] text-[var(--color-text-muted)] font-bold">
                <th class="py-3.5 px-4 text-start">{{ isAr() ? 'الماركة' : 'Brand' }}</th>
                <th class="py-3.5 px-4 text-start">{{ isAr() ? 'الاسم (إنجليزي)' : 'Name (EN)' }}</th>
                <th class="py-3.5 px-4 text-start">Slug</th>
                <th class="py-3.5 px-4 text-start">{{ isAr() ? 'تاريخ الحذف' : 'Deleted At' }}</th>
                <th class="py-3.5 px-4 text-end">{{ isAr() ? 'إجراءات' : 'Actions' }}</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-[var(--color-border)]">
              @for (b of trashed(); track b.id) {
                <tr class="hover:bg-[var(--color-surface)]/70">
                  <td class="py-3 px-4 font-bold text-[var(--color-text)]">{{ b.nameAr }}</td>
                  <td class="py-3 px-4 text-[var(--color-text-muted)]">{{ b.nameEn || '—' }}</td>
                  <td class="py-3 px-4 font-mono text-[11px] text-[var(--color-text-muted)] numeric-isolate">{{ b.slug }}</td>
                  <td class="py-3 px-4 text-[var(--color-text-muted)] numeric-isolate">{{ b.deletedAt ? i18n.formatDate(b.deletedAt) : '—' }}</td>
                  <td class="py-3 px-4 text-end">
                    <div class="inline-flex items-center gap-2">
                      @if (auth.hasPermission('product:restore')) {
                        <button type="button" [disabled]="busyId() === b.id" class="h-8 px-3.5 rounded-lg bg-[#16b57c] hover:bg-[#119c6a] text-white text-xs font-bold cursor-pointer disabled:opacity-50" (click)="onRestore(b)">{{ i18n.t('common.restore') }}</button>
                      }
                      @if (auth.hasPermission('product:delete:hard')) {
                        <button type="button" [disabled]="busyId() === b.id" class="h-8 px-3.5 rounded-lg bg-[#dc2626] hover:bg-[#b91c1c] text-white text-xs font-bold cursor-pointer disabled:opacity-50" (click)="openHardDeleteDialog(b)">{{ isAr() ? 'حذف نهائي' : 'Delete Forever' }}</button>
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
              <h2 class="text-base font-extrabold text-red-600">{{ isAr() ? 'تأكيد الحذف النهائي' : 'Confirm Permanent Deletion' }}</h2>
              <p class="text-xs text-[var(--color-text-muted)]">{{ isAr() ? 'اكتب اسم الماركة وأدخل كلمة مرور المدير العام لتأكيد الحذف النهائي:' : 'Type the brand name and your current admin password to confirm:' }}</p>
              <p class="p-2.5 rounded-lg bg-[var(--color-surface)] border border-[var(--color-border)] text-xs font-bold select-all">{{ target.name }}</p>
            </div>
            <div class="space-y-2.5">
              <input type="text" autocomplete="off" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm focus:outline-none focus:border-red-500" [placeholder]="target.name" [value]="confirmInput()" (input)="confirmInput.set($any($event.target).value)" />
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
export class AdminBrandsTrashPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  private readonly api = inject(AdminCatalogApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly trashed = signal<readonly AdminBrandDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly busyId = signal<number | null>(null);
  readonly hardDeleteTarget = signal<AdminBrandDto | null>(null);
  readonly confirmInput = signal<string>('');
  readonly confirmPassword = signal<string>('');
  readonly showConfirmPassword = signal<boolean>(false);
  private lastLoadedLocale: string | null = null;

  readonly canConfirmHardDelete = computed(() => {
    const target = this.hardDeleteTarget();
    if (!target || this.confirmPassword().trim().length === 0) return false;
    const typed = this.confirmInput().trim().toLowerCase();
    if (!typed) return false;
    return (
      typed === target.name.trim().toLowerCase() ||
      typed === target.nameAr.trim().toLowerCase() ||
      (target.nameEn !== null && typed === target.nameEn.trim().toLowerCase()) ||
      typed === target.slug.trim().toLowerCase()
    );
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
      this.trashed.set(await this.api.listTrashedBrands());
    } finally {
      this.loading.set(false);
    }
  }

  async onRestore(b: AdminBrandDto): Promise<void> {
    if (this.busyId() === b.id) return;
    this.busyId.set(b.id);
    try {
      await this.api.restoreBrand(b.id);
      this.toast.success(this.isAr() ? `تم استرجاع ماركة "${b.name}" بنجاح` : `Restored brand "${b.name}"`);
      await this.loadTrash();
    } finally {
      this.busyId.set(null);
    }
  }

  openHardDeleteDialog(b: AdminBrandDto): void {
    this.hardDeleteTarget.set(b);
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
      await this.api.hardDeleteBrand(target.id, this.confirmInput().trim(), this.confirmPassword());
      this.toast.success(this.isAr() ? `تم حذف "${target.name}" نهائيًا وتوثيقه في التدقيق` : `Permanently deleted "${target.name}"`);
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