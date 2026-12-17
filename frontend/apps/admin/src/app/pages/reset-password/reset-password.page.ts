import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ThemeService, ToastNotificationService } from '@frontend/ui';

@Component({
  selector: 'admin-reset-password-page',
  imports: [FormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="min-h-dvh flex flex-col justify-between bg-[var(--color-surface)] text-[var(--color-text)] p-4 sm:p-6">
      <header class="w-full max-w-5xl mx-auto flex items-center justify-between gap-3">
        <a routerLink="/login" class="inline-flex items-center gap-2 font-black text-xl tracking-tight text-[var(--color-text)]">
          <span class="w-8 h-8 rounded-lg bg-[#5254e8] text-white text-sm flex items-center justify-center">A</span>
          <span>ADMIN</span>
        </a>
        <div class="flex items-center gap-2 text-xs">
          <button type="button" class="h-8 px-3 rounded-md border border-[var(--color-border)] bg-[var(--color-card)] font-bold cursor-pointer" (click)="i18n.toggleLocale()">
            {{ isAr() ? 'English' : 'العربية' }}
          </button>
          <button type="button" class="h-8 px-3 rounded-md border border-[var(--color-border)] bg-[var(--color-card)] font-semibold cursor-pointer" (click)="theme.toggleMode()">
            {{ theme.resolvedMode() === 'dark' ? (isAr() ? 'فاتح' : 'Light') : (isAr() ? 'داكن' : 'Dark') }}
          </button>
        </div>
      </header>

      <main class="w-full max-w-md mx-auto my-auto cz-admin-card rounded-2xl p-7 sm:p-8 space-y-5">
        <div class="text-center space-y-1">
          <h1 class="text-xl font-extrabold">{{ isAr() ? 'تعيين كلمة مرور جديدة' : 'Set New Password' }}</h1>
          <p class="text-xs text-[var(--color-text-muted)]">
            {{ isAr() ? 'أدخل رمز الاستعادة ثم اختر كلمة مرور قوية جديدة.' : 'Paste your one-time token and choose a strong new password.' }}
          </p>
        </div>

        @if (errorMsg()) {
          <p role="alert" class="p-3 rounded-lg bg-red-500/15 border border-red-500/40 text-red-700 dark:text-red-300 text-xs font-semibold text-start">{{ errorMsg() }}</p>
        }

        <form (ngSubmit)="onSubmit()" class="space-y-3.5 text-start">
          <div class="space-y-1">
            <label for="adm-rp-token" class="block text-xs font-bold">{{ isAr() ? 'رمز إعادة التعيين *' : 'Reset Token *' }}</label>
            <input id="adm-rp-token" name="token" type="text" dir="ltr" required class="w-full h-11 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs font-mono numeric-isolate" [value]="token()" (input)="token.set($any($event.target).value)" />
          </div>

          <div class="space-y-1">
            <label for="adm-rp-new" class="block text-xs font-bold">{{ isAr() ? 'كلمة المرور الجديدة (8 أحرف+) *' : 'New Password (8+ chars) *' }}</label>
            <div class="relative">
              <input id="adm-rp-new" name="newPassword" [type]="showPass() ? 'text' : 'password'" autocomplete="new-password" required class="w-full h-11 ps-3.5 pe-10 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm" [value]="newPassword()" (input)="newPassword.set($any($event.target).value)" />
              <button type="button" class="absolute inset-y-0 end-0 px-3 text-sm cursor-pointer" (click)="showPass.set(!showPass())">{{ showPass() ? '🔓' : '🔒' }}</button>
            </div>
          </div>

          <div class="space-y-1">
            <label for="adm-rp-confirm" class="block text-xs font-bold">{{ isAr() ? 'تأكيد كلمة المرور *' : 'Confirm Password *' }}</label>
            <input id="adm-rp-confirm" name="confirmPassword" [type]="showPass() ? 'text' : 'password'" autocomplete="new-password" required class="w-full h-11 px-3.5 rounded-lg border bg-[var(--color-surface)] text-sm" [class.border-[var(--color-border)]]="confirmPassword().length === 0" [class.border-emerald-500]="confirmPassword().length > 0 && passwordsMatch()" [class.border-red-500]="confirmPassword().length > 0 && !passwordsMatch()" [value]="confirmPassword()" (input)="confirmPassword.set($any($event.target).value)" />
          </div>

          <button type="submit" [disabled]="loading() || !passwordsMatch() || newPassword().length < 8" class="w-full h-11 rounded-lg cz-btn-mint text-sm font-bold cursor-pointer disabled:opacity-50">
            {{ loading() ? i18n.t('common.loading') : (isAr() ? 'حفظ كلمة المرور الجديدة' : 'Update Password') }}
          </button>
        </form>

        <div class="pt-3 border-t border-[var(--color-border)] text-center text-xs">
          <a routerLink="/login" class="font-bold text-[#4f46e5] dark:text-sky-300 hover:underline">{{ isAr() ? 'العودة لتسجيل الدخول' : 'Back to Sign In' }}</a>
        </div>
      </main>

      <footer class="w-full max-w-5xl mx-auto text-center text-[11px] text-[var(--color-text-muted)]">© 2026</footer>
    </div>
  `,
})
export class AdminResetPasswordPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly theme = inject(ThemeService);
  private readonly auth = inject(AuthStateService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly token = signal('');
  readonly newPassword = signal('');
  readonly confirmPassword = signal('');
  readonly showPass = signal(false);
  readonly loading = signal(false);
  readonly errorMsg = signal<string | null>(null);
  readonly passwordsMatch = computed(() => this.newPassword().length > 0 && this.newPassword() === this.confirmPassword());

  ngOnInit(): void {
    const qToken = this.route.snapshot.queryParamMap.get('token');
    if (qToken) this.token.set(qToken);
  }

  async onSubmit(): Promise<void> {
    this.errorMsg.set(null);
    if (!this.passwordsMatch() || this.newPassword().length < 8 || !this.token().trim()) return;
    this.loading.set(true);
    try {
      await this.auth.resetPassword({
        token: this.token(),
        newPassword: this.newPassword(),
        confirmPassword: this.confirmPassword(),
      });
      this.toast.success(this.isAr() ? 'تم تحديث كلمة المرور بنجاح — سجّل الدخول الآن' : 'Password updated — please sign in');
      await this.router.navigate(['/login']);
    } catch (err: unknown) {
      if (err instanceof HttpErrorResponse) {
        const body = err.error as { code?: string } | null;
        this.errorMsg.set(this.i18n.translateError(body?.code ?? 'INVALID_RESET_TOKEN'));
      } else {
        this.errorMsg.set(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.loading.set(false);
    }
  }
}