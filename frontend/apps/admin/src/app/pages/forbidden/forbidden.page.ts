import { resolveStorefrontOrigin } from '@frontend/platform-http';
import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';

@Component({
  selector: 'admin-forbidden-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="min-h-dvh flex items-center justify-center bg-[var(--color-surface)] text-[var(--color-text)] p-6">
      <div class="w-full max-w-md cz-admin-card rounded-2xl p-8 text-center space-y-5">
        <div class="w-14 h-14 mx-auto rounded-2xl bg-red-500/15 text-red-500 flex items-center justify-center text-2xl" aria-hidden="true">
          🚫
        </div>
        <div class="space-y-1.5">
          <h1 class="text-xl font-extrabold">
            {{ isAr() ? 'غير مصرّح بالدخول إلى لوحة التحكم' : 'Admin Access Restricted' }}
          </h1>
          <p class="text-xs leading-relaxed text-[var(--color-text-muted)]">
            {{ isAr()
              ? 'هذا الحساب لا يملك صلاحيات إدارية للوصول إلى هذه الصفحة. يمكنك العودة إلى المتجر أو تسجيل الدخول بحساب إداري.'
              : 'This account does not have administrative permissions for this page. You can return to the storefront or sign in with a staff account.' }}
          </p>
        </div>
        <div class="flex flex-wrap items-center justify-center gap-2.5 pt-2">
          <a
            [href]="storefrontAccountUrl"
            class="h-10 px-5 rounded-lg bg-[#5254e8] hover:bg-[#4648d6] text-white text-xs font-bold inline-flex items-center gap-1.5"
          >
            <span>{{ isAr() ? 'العودة إلى المتجر ↗' : 'Back to Storefront ↗' }}</span>
          </a>
          <button
            type="button"
            class="h-10 px-4 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs font-bold cursor-pointer"
            (click)="switchAccount()"
          >
            {{ isAr() ? 'تبديل الحساب' : 'Switch Account' }}
          </button>
        </div>
      </div>
    </div>
  `,
})
export class AdminForbiddenPageComponent {
  readonly storefrontAccountUrl = resolveStorefrontOrigin() + '/account';
  readonly i18n = inject(I18nService);
  private readonly auth = inject(AuthStateService);
  private readonly router = inject(Router);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');

  async switchAccount(): Promise<void> {
    await this.auth.logout();
    await this.router.navigateByUrl('/login');
  }
}