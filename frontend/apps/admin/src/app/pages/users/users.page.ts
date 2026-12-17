import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import {
  ExportTableDocument,
  ToastNotificationService,
  exportTableToCsv,
  exportTableToDocx,
  exportTableToPdf,
  exportTableToXlsx,
} from '@frontend/ui';
import {
  AdminOpsApiService,
  AdminUserDto,
  PermissionSummaryDto,
  RoleSummaryDto,
  UserPermissionOverrideDto,
} from '../../services/admin-ops-api.service';

@Component({
  selector: 'admin-users-page',
  imports: [FormsModule],
  templateUrl: './users.page.html',
  styleUrl: './users.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:keydown.escape)': 'closeCreateModal()',
  },
})
export class AdminUsersPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  private readonly api = inject(AdminOpsApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly users = signal<readonly AdminUserDto[]>([]);
  readonly roles = signal<readonly RoleSummaryDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly saving = signal<boolean>(false);
  readonly busyUserId = signal<string | null>(null);

  // Filters
  readonly searchQuery = signal<string>('');
  readonly roleFilter = signal<string>('ALL');
  readonly statusFilter = signal<'all' | 'active' | 'disabled'>('all');

  // Create User Modal (prevents browser login autofill pollution)
  readonly createModalOpen = signal<boolean>(false);
  readonly username = signal('');
  readonly email = signal('');
  readonly fullName = signal('');
  readonly password = signal('');
  readonly showPassword = signal<boolean>(false);
  readonly selectedRoleCode = signal('SUPPORT');

  // Individual Permission Overrides Modal (GAP-09)
  readonly overrideTargetUser = signal<AdminUserDto | null>(null);
  readonly allPermissions = signal<readonly PermissionSummaryDto[]>([]);
  readonly userOverrides = signal<readonly UserPermissionOverrideDto[]>([]);
  readonly loadingOverrides = signal<boolean>(false);
  readonly savingOverride = signal<boolean>(false);
  readonly overridePermCode = signal<string>('');
  readonly overrideEffect = signal<'ALLOW' | 'DENY'>('ALLOW');
  readonly overrideReason = signal<string>('');

  readonly filteredUsers = computed<readonly AdminUserDto[]>(() => {
    const q = this.searchQuery().trim().toLowerCase();
    const rf = this.roleFilter();
    const sf = this.statusFilter();

    return this.users().filter((u) => {
      if (rf !== 'ALL' && !u.roles.includes(rf)) return false;
      if (sf === 'active' && !u.active) return false;
      if (sf === 'disabled' && u.active) return false;
      if (!q) return true;
      return (
        u.fullName.toLowerCase().includes(q) ||
        u.username.toLowerCase().includes(q) ||
        u.email.toLowerCase().includes(q)
      );
    });
  });

  async ngOnInit(): Promise<void> {
    await this.loadAll();
  }

  async loadAll(): Promise<void> {
    this.loading.set(true);
    try {
      const [users, roles] = await Promise.all([this.api.listUsers(), this.api.listRoles()]);
      this.roles.set(roles);
      this.users.set(users);
      if (roles.length > 0 && !roles.some((r) => r.code === this.selectedRoleCode())) {
        const preferred = roles.find((r) => r.code === 'SUPPORT' || r.code === 'CUSTOMER') ?? roles[0];
        this.selectedRoleCode.set(preferred.code);
      }
    } finally {
      this.loading.set(false);
    }
  }

  openCreateModal(): void {
    this.username.set('');
    this.email.set('');
    this.fullName.set('');
    this.password.set('');
    this.showPassword.set(false);
    this.createModalOpen.set(true);
  }

  async openOverridesModal(user: AdminUserDto): Promise<void> {
    this.overrideTargetUser.set(user);
    this.overrideReason.set('');
    this.overrideEffect.set('ALLOW');
    this.loadingOverrides.set(true);
    try {
      const [perms, overrides] = await Promise.all([
        this.allPermissions().length > 0 ? Promise.resolve(this.allPermissions()) : this.api.listPermissions(),
        this.api.listUserOverrides(user.id),
      ]);
      this.allPermissions.set(perms);
      this.userOverrides.set(overrides);
      if (perms.length > 0 && !this.overridePermCode()) {
        this.overridePermCode.set(perms[0].code);
      }
    } finally {
      this.loadingOverrides.set(false);
    }
  }

  closeOverridesModal(): void {
    if (this.savingOverride()) return;
    this.overrideTargetUser.set(null);
    this.userOverrides.set([]);
  }

  async saveUserOverride(): Promise<void> {
    const target = this.overrideTargetUser();
    if (!target || !this.overridePermCode() || this.savingOverride()) return;
    this.savingOverride.set(true);
    try {
      await this.api.upsertUserOverride(target.id, {
        permissionCode: this.overridePermCode(),
        effect: this.overrideEffect(),
        reason: this.overrideReason().trim() || null,
      });
      this.overrideReason.set('');
      this.userOverrides.set(await this.api.listUserOverrides(target.id));
      this.toast.success(this.isAr() ? 'تم حفظ استثناء الصلاحية بنجاح' : 'Permission override saved');
    } finally {
      this.savingOverride.set(false);
    }
  }

  async removeUserOverride(overrideId: string): Promise<void> {
    const target = this.overrideTargetUser();
    if (!target) return;
    await this.api.deleteUserOverride(target.id, overrideId);
    this.userOverrides.set(await this.api.listUserOverrides(target.id));
    this.toast.success(this.isAr() ? 'تم حذف استثناء الصلاحية' : 'Permission override removed');
  }

  closeCreateModal(): void {
    if (this.saving()) return;
    this.createModalOpen.set(false);
  }

  isCurrentUser(user: AdminUserDto): boolean {
    return this.auth.user()?.id === user.id;
  }

  roleLabel(code: string): string {
    const found = this.roles().find((r) => r.code === code);
    if (!found) return code;
    return this.isAr() ? `${found.nameAr} (${found.code})` : `${found.nameEn} (${found.code})`;
  }

  async onCreateUser(): Promise<void> {
    if (!this.username().trim() || !this.email().trim() || !this.fullName().trim() || this.password().length < 8) {
      this.toast.warning(this.i18n.t('errors.VALIDATION_FAILED'));
      return;
    }
    this.saving.set(true);
    try {
      await this.api.createUser({
        username: this.username().trim(),
        email: this.email().trim(),
        fullName: this.fullName().trim(),
        password: this.password(),
        roleCodes: [this.selectedRoleCode()],
      });
      this.createModalOpen.set(false);
      this.toast.success(this.isAr() ? 'تم إنشاء المستخدم بنجاح' : 'User created successfully');
      await this.loadAll();
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.saving.set(false);
    }
  }

  async toggleActive(user: AdminUserDto): Promise<void> {
    if (this.busyUserId() === user.id || this.isCurrentUser(user)) return;
    this.busyUserId.set(user.id);
    try {
      const updated = await this.api.updateUserStatus(user.id, !user.active);
      this.users.update((list) => list.map((u) => (u.id === updated.id ? updated : u)));
      this.toast.success(
        updated.active
          ? (this.isAr() ? `تم تنشيط حساب ${updated.username}` : `Activated ${updated.username}`)
          : (this.isAr() ? `تم تعطيل حساب ${updated.username}` : `Disabled ${updated.username}`)
      );
    } finally {
      this.busyUserId.set(null);
    }
  }

  async changeSingleRole(user: AdminUserDto, event: Event): Promise<void> {
    const select = event.target as HTMLSelectElement;
    const roleCode = select.value;
    if (!roleCode || this.busyUserId() === user.id) return;

    this.busyUserId.set(user.id);
    try {
      const updated = await this.api.updateUserRoles(user.id, [roleCode]);
      this.users.update((list) => list.map((u) => (u.id === updated.id ? updated : u)));
      this.toast.success(`${updated.username} → ${roleCode}`);
    } catch {
      select.value = user.roles[0] ?? '';
    } finally {
      this.busyUserId.set(null);
    }
  }

  private buildExportDoc(): ExportTableDocument {
    const ar = this.isAr();
    const list = this.filteredUsers();
    const dateStamp = new Date().toISOString().slice(0, 10);
    return {
      fileName: `users-rbac-${dateStamp}`,
      title: ar ? 'تقرير المستخدمين والأدوار (RBAC)' : 'Users & Roles (RBAC) Report',
      subtitle: ar ? `إجمالي الحسابات: ${list.length}` : `Total Accounts: ${list.length}`,
      locale: this.i18n.locale(),
      columns: ar
        ? [
            { header: 'الاسم الكامل' },
            { header: 'اسم المستخدم' },
            { header: 'البريد الإلكتروني' },
            { header: 'الدور' },
            { header: 'الحالة' },
          ]
        : [
            { header: 'Full Name' },
            { header: 'Username' },
            { header: 'Email' },
            { header: 'Role' },
            { header: 'Status' },
          ],
      rows: list.map((u) => [
        u.fullName,
        u.username,
        u.email,
        u.roles.join(', '),
        u.active ? (ar ? 'نشط' : 'Active') : (ar ? 'معطّل' : 'Disabled'),
      ]),
    };
  }

  exportXlsx(): void { exportTableToXlsx(this.buildExportDoc()); }
  exportCsv(): void { exportTableToCsv(this.buildExportDoc()); }
  exportPdf(): void { exportTableToPdf(this.buildExportDoc()); }
  exportDocx(): void { exportTableToDocx(this.buildExportDoc()); }
}