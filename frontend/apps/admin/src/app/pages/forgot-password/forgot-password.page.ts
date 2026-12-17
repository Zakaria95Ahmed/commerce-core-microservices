import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ThemeService } from '@frontend/ui';

@Component({
  selector: 'admin-forgot-password-page',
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
          <h1 class="text-xl font-extrabold">{{ isAr() ? 'استعادة كلمة المرور' : 'Forgot Password' }}</h1>
          <p class="text-xs text-[var(--color-text-muted)]">
            {{ isAr() ? 'أدخل بريدك الإلكتروني لإرسال رمز إعادة التعيين الصالح لمرة واحدة لمدة 30 دقيقة.' : 'Enter your email address to receive a one-time reset token valid for 30 minutes.' }}
          </p>
        </div>

        @if (submitted()) {
          <div class="p-4 rounded-xl bg-emerald-500/12 border border-emerald-500/35 text-emerald-700 dark:text-emerald-300 text-xs space-y-2 text-start leading-relaxed">
            <p class="font-bold">{{ isAr() ? 'تم استلام طلبك بنجاح' : 'Reset Request Accepted' }}</p>
            <p>{{ isAr() ? 'إذا كان البريد مسجلًا ومفعلًا، فقد تم إرسال رمز إعادة التعيين (يمكنك مراجعته أيضًا في سجل الإشعارات ببيئة التطوير).' : 'If an active account matches that email, reset instructions have been dispatched.' }}</p>
            <a routerLink="/reset-password" class="inline-block font-bold underline pt-1">
              {{ isAr() ? 'الانتقال لإدخال رمز إعادة التعيين ←' : 'Enter your reset token →' }}
            </a>
          </div>
        } @else {
          @if (errorMsg()) {
            <p role="alert" class="p-3 rounded-lg bg-red-500/15 border border-red-500/40 text-red-700 dark:text-red-300 text-xs font-semibold text-start">{{ errorMsg() }}</p>
          }

          <form (ngSubmit)="onSubmit()" class="space-y-4 text-start">
            <div class="space-y-1.5">
              <label for="adm-fp-email" class="block text-xs font-bold">{{ isAr() ? 'البريد الإلكتروني *' : 'Email Address *' }}</label>
              <input id="adm-fp-email" name="email" type="email" dir="ltr" required class="w-full h-11 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm numeric-isolate focus:outline-none focus:border-[#5254e8]" placeholder="name@store.eg" [value]="email()" (input)="email.set($any($event.target).value)" />
            </div>
            <button type="submit" [disabled]="loading()" class="w-full h-11 rounded-lg cz-btn-mint text-sm font-bold cursor-pointer disabled:opacity-50">
              {{ loading() ? i18n.t('common.loading') : (isAr() ? 'إرسال رمز الاستعادة' : 'Send Reset Token') }}
            </button>
          </form>
        }

        <div class="pt-3 border-t border-[var(--color-border)] text-center text-xs text-[var(--color-text-muted)]">
          <a routerLink="/login" class="font-bold text-[#4f46e5] dark:text-sky-300 hover:underline">
            {{ isAr() ? 'العودة لتسجيل الدخول' : 'Back to Sign In' }}
          </a>
        </div>
      </main>

      <footer class="w-full max-w-5xl mx-auto text-center text-[11px] text-[var(--color-text-muted)]">
        © <span class="numeric-isolate">2026</span> {{ isAr() ? 'جميع الحقوق محفوظة.' : 'All rights reserved.' }}
      </footer>
    </div>
  `,
})
export class AdminForgotPasswordPageComponent {
  readonly i18n = inject(I18nService);
  readonly theme = inject(ThemeService);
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