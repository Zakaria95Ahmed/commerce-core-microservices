import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';

@Component({
  selector: 'storefront-forgot-password-page',
  imports: [FormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="max-w-md mx-auto py-10 px-4 text-start">
      <div class="rounded-2xl border border-[var(--color-border)] bg-[var(--color-card)] p-7 shadow-lg space-y-5">
        <div class="text-center space-y-1">
          <h1 class="text-2xl font-extrabold">{{ isAr() ? 'استعادة كلمة المرور' : 'Forgot Password' }}</h1>
          <p class="text-xs text-[var(--color-text-muted)]">
            {{ isAr() ? 'أدخل بريدك الإلكتروني المسجّل لإرسال رمز إعادة التعيين.' : 'Enter your registered email to receive a reset token.' }}
          </p>
        </div>

        @if (submitted()) {
          <div class="p-4 rounded-xl bg-emerald-500/12 border border-emerald-500/35 text-emerald-700 dark:text-emerald-300 text-xs space-y-2 leading-relaxed">
            <p class="font-bold">{{ isAr() ? 'تم إرسال طلب استعادة كلمة المرور' : 'Reset Instructions Dispatched' }}</p>
            <p>{{ isAr() ? 'إذا كان البريد الإلكتروني مسجلًا لدينا فستصلك رسالة تحتوي على رمز الاستعادة الصالح لمدة 30 دقيقة.' : 'If that email is registered, you will receive a 30-minute one-time reset token.' }}</p>
            <a routerLink="/reset-password" class="inline-block font-bold underline pt-1">
              {{ isAr() ? 'إدخال رمز إعادة التعيين ←' : 'Enter reset token →' }}
            </a>
          </div>
        } @else {
          @if (errorMsg()) {
            <p role="alert" class="p-3 rounded-lg bg-red-500/15 border border-red-500/40 text-red-700 dark:text-red-300 text-xs font-semibold">{{ errorMsg() }}</p>
          }

          <form (ngSubmit)="onSubmit()" class="space-y-4">
            <input type="email" name="email" dir="ltr" required class="w-full h-11 px-3.5 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] text-sm numeric-isolate" [placeholder]="isAr() ? 'البريد الإلكتروني *' : 'Email Address *'" [value]="email()" (input)="email.set($any($event.target).value)" />
            <button type="submit" [disabled]="loading()" class="w-full h-11 rounded-xl bg-[var(--color-accent)] text-white font-bold text-sm cursor-pointer disabled:opacity-50">
              {{ loading() ? i18n.t('common.loading') : (isAr() ? 'إرسال رمز الاستعادة' : 'Send Reset Token') }}
            </button>
          </form>
        }

        <p class="text-center text-xs text-[var(--color-text-muted)] pt-3 border-t border-[var(--color-border)]">
          <a routerLink="/account" class="font-bold text-[var(--color-accent)] dark:text-sky-300 hover:underline">{{ isAr() ? 'العودة إلى تسجيل الدخول' : 'Back to Sign In' }}</a>
        </p>
      </div>
    </section>
  `,
})
export class StorefrontForgotPasswordPageComponent {
  readonly i18n = inject(I18nService);
  private readonly auth = inject(AuthStateService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly email = signal('');
  readonly loading = signal(false);
  readonly submitted = signal(false);
  readonly errorMsg = signal<string | null>(null);

  async onSubmit(): Promise<void> {
    this.errorMsg.set(null);
    if (!this.email().trim()) return;
    this.loading.set(true);
    try {
      await this.auth.forgotPassword(this.email());
      this.submitted.set(true);
    } catch (err: unknown) {
      if (err instanceof HttpErrorResponse && err.status === 0) {
        this.errorMsg.set(this.i18n.translateError('NETWORK_ERROR'));
      } else if (err instanceof HttpErrorResponse && err.status === 429) {
        this.errorMsg.set(this.i18n.translateError('RATE_LIMIT_EXCEEDED'));
      } else {
        this.errorMsg.set(this.i18n.translateError('VALIDATION_FAILED'));
      }
    } finally {
      this.loading.set(false);
    }
  }
}