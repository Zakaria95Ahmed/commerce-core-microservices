import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';

@Component({
  selector: 'storefront-reset-password-page',
  imports: [FormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="max-w-md mx-auto py-10 px-4 text-start">
      <div class="rounded-2xl border border-[var(--color-border)] bg-[var(--color-card)] p-7 shadow-lg space-y-5">
        <div class="text-center space-y-1">
          <h1 class="text-2xl font-extrabold">{{ isAr() ? 'تعيين كلمة مرور جديدة' : 'Set New Password' }}</h1>
          <p class="text-xs text-[var(--color-text-muted)]">{{ isAr() ? 'أدخل رمز الاستعادة وكلمة المرور الجديدة.' : 'Enter your one-time token and your new password.' }}</p>
        </div>

        @if (errorMsg()) {
          <p role="alert" class="p-3 rounded-lg bg-red-500/15 border border-red-500/40 text-red-700 dark:text-red-300 text-xs font-semibold">{{ errorMsg() }}</p>
        }

        <form (ngSubmit)="onSubmit()" class="space-y-3.5">
          <input type="text" name="token" dir="ltr" required class="w-full h-11 px-3.5 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] text-xs font-mono numeric-isolate" [placeholder]="isAr() ? 'رمز إعادة التعيين *' : 'Reset Token *'" [value]="token()" (input)="token.set($any($event.target).value)" />
          <div class="relative">
            <input [type]="showPass() ? 'text' : 'password'" name="newPassword" autocomplete="new-password" required class="w-full h-11 ps-3.5 pe-10 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] text-sm" [placeholder]="isAr() ? 'كلمة المرور الجديدة (8 أحرف+) *' : 'New Password (8+ chars) *'" [value]="newPassword()" (input)="newPassword.set($any($event.target).value)" />
            <button type="button" class="absolute inset-y-0 end-0 px-3 text-sm cursor-pointer" (click)="showPass.set(!showPass())">{{ showPass() ? '🔓' : '🔒' }}</button>
          </div>
          <input [type]="showPass() ? 'text' : 'password'" name="confirmPassword" autocomplete="new-password" required class="w-full h-11 px-3.5 rounded-xl border bg-[var(--color-surface)] text-sm" [class.border-[var(--color-border)]]="confirmPassword().length === 0" [class.border-emerald-500]="confirmPassword().length > 0 && passwordsMatch()" [class.border-red-500]="confirmPassword().length > 0 && !passwordsMatch()" [placeholder]="isAr() ? 'تأكيد كلمة المرور *' : 'Confirm Password *'" [value]="confirmPassword()" (input)="confirmPassword.set($any($event.target).value)" />

          <button type="submit" [disabled]="loading() || !passwordsMatch() || newPassword().length < 8" class="w-full h-11 rounded-xl bg-[var(--color-accent)] text-white font-bold text-sm cursor-pointer disabled:opacity-50">
            {{ loading() ? i18n.t('common.loading') : (isAr() ? 'حفظ كلمة المرور الجديدة' : 'Update Password') }}
          </button>
        </form>

        <p class="text-center text-xs pt-3 border-t border-[var(--color-border)]">
          <a routerLink="/account" class="font-bold text-[var(--color-accent)] dark:text-sky-300 hover:underline">{{ isAr() ? 'العودة إلى تسجيل الدخول' : 'Back to Sign In' }}</a>
        </p>
      </div>
    </section>
  `,
})
export class StorefrontResetPasswordPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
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
      await this.router.navigate(['/account']);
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