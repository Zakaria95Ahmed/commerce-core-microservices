import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminCatalogApiService,
  AdminProductDto,
} from '../../services/admin-catalog-api.service';

@Component({
  selector: 'admin-products-trash-page',
  templateUrl: './products-trash.page.html',
  styleUrl: './products-trash.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminProductsTrashPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  readonly api = inject(AdminCatalogApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly trashedProducts = signal<readonly AdminProductDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly busyId = signal<string | null>(null);
  readonly hardDeleteTarget = signal<AdminProductDto | null>(null);
  readonly confirmNameInput = signal<string>('');
  readonly confirmPasswordInput = signal<string>('');
  readonly showConfirmPassword = signal<boolean>(false);
  private lastLoadedLocale: string | null = null;

  readonly canConfirmHardDelete = computed(() => {
    const target = this.hardDeleteTarget();
    if (!target || this.confirmPasswordInput().trim().length === 0) {
      return false;
    }
    const typed = this.confirmNameInput().trim().toLowerCase();
    if (!typed) {
      return false;
    }
    return (
      typed === target.name.trim().toLowerCase() ||
      typed === target.nameAr.trim().toLowerCase() ||
      (target.nameEn !== null && typed === target.nameEn.trim().toLowerCase())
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
      const page = await this.api.listTrash();
      this.trashedProducts.set(page.items);
    } finally {
      this.loading.set(false);
    }
  }

  async onRestore(product: AdminProductDto): Promise<void> {
    if (this.busyId() === product.id) return;
    this.busyId.set(product.id);
    try {
      await this.api.restoreProduct(product.id);
      this.toast.success(
        this.isAr()
          ? `تم استرجاع "${product.name}" إلى قائمة المنتجات`
          : `Restored "${product.name}" to catalog`
      );
      await this.loadTrash();
    } finally {
      this.busyId.set(null);
    }
  }

  openHardDeleteDialog(product: AdminProductDto): void {
    this.hardDeleteTarget.set(product);
    this.confirmNameInput.set('');
    this.confirmPasswordInput.set('');
    this.showConfirmPassword.set(false);
  }

  closeHardDeleteDialog(): void {
    this.hardDeleteTarget.set(null);
    this.confirmNameInput.set('');
    this.confirmPasswordInput.set('');
  }

  onConfirmInput(event: Event): void {
    this.confirmNameInput.set((event.target as HTMLInputElement).value);
  }

  onConfirmPasswordInput(event: Event): void {
    this.confirmPasswordInput.set((event.target as HTMLInputElement).value);
  }

  async confirmHardDelete(): Promise<void> {
    const target = this.hardDeleteTarget();
    if (!target || this.busyId() === target.id || !this.canConfirmHardDelete()) return;
    this.busyId.set(target.id);
    try {
      await this.api.hardDeleteProduct(
        target.id,
        this.confirmNameInput().trim(),
        this.confirmPasswordInput()
      );
      this.toast.success(
        this.isAr()
          ? `تم حذف "${target.name}" نهائيًا وتوثيق العملية في سجل التدقيق`
          : `Permanently deleted "${target.name}" and logged to audit`
      );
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