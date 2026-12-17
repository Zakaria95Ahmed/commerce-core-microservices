import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';

@Component({
  selector: 'storefront-register-page',
  imports: [FormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="max-w-lg mx-auto py-8 px-4 text-start">
      <div class="rounded-2xl border border-[var(--color-border)] bg-[var(--color-card)] p-7 sm:p-8 shadow-lg space-y-6">
        <!-- Header -->
        <div class="text-center space-y-1.5">
          <div class="w-12 h-12 mx-auto rounded-2xl bg-[var(--color-accent)]/15 text-[var(--color-accent)] flex items-center justify-center" aria-hidden="true">
            <svg class="w-6 h-6" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
              <circle cx="9" cy="7" r="4" />
              <line x1="19" y1="8" x2="19" y2="14" />
              <line x1="22" y1="11" x2="16" y2="11" />
            </svg>
          </div>
          <h1 class="text-2xl font-extrabold text-[var(--color-text)]">
            {{ isAr() ? 'إنشاء حساب جديد' : 'Create Account' }}
          </h1>
          <p class="text-xs text-[var(--color-text-muted)]">
            {{ isAr() ? 'سجّل حسابك الآن لمتابعة طلباتك وحفظ عناوين الشحن بسهولة' : 'Register now to track your orders and manage saved addresses' }}
          </p>
        </div>

        @if (fieldError()) {
          <p role="alert" class="p-3 rounded-xl bg-red-500/10 border border-red-500/30 text-red-600 dark:text-red-400 text-xs font-semibold">
            {{ fieldError() }}
          </p>
        }

        <form (ngSubmit)="onSubmit()" class="space-y-4">
          <!-- Full Name -->
          <div class="space-y-1.5">
            <label for="sf-reg-fullname" class="block text-xs font-bold">{{ isAr() ? 'الاسم الكامل *' : 'Full Name *' }}</label>
            <input
              id="sf-reg-fullname"
              name="fullName"
              type="text"
              autocomplete="name"
              required
              class="w-full h-11 px-3.5 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] text-sm focus:outline-none focus:border-[var(--color-accent)] transition-colors"
              [placeholder]="isAr() ? 'مثال: أحمد محمد' : 'e.g. John Doe'"
              [value]="fullName()"
              (input)="fullName.set($any($event.target).value)"
            />
          </div>

          <!-- Username & Email -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
            <div class="space-y-1.5">
              <label for="sf-reg-username" class="block text-xs font-bold">{{ isAr() ? 'اسم المستخدم *' : 'Username *' }}</label>
              <input
                id="sf-reg-username"
                name="username"
                type="text"
                dir="ltr"
                autocomplete="username"
                required
                class="w-full h-11 px-3.5 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] text-sm numeric-isolate focus:outline-none focus:border-[var(--color-accent)] transition-colors"
                placeholder="ahmed_99"
                [value]="username()"
                (input)="username.set($any($event.target).value)"
              />
            </div>

            <div class="space-y-1.5">
              <label for="sf-reg-email" class="block text-xs font-bold">{{ isAr() ? 'البريد الإلكتروني *' : 'Email Address *' }}</label>
              <input
                id="sf-reg-email"
                name="email"
                type="email"
                dir="ltr"
                autocomplete="email"
                required
                class="w-full h-11 px-3.5 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] text-sm numeric-isolate focus:outline-none focus:border-[var(--color-accent)] transition-colors"
                placeholder="name@example.com"
                [value]="email()"
                (input)="email.set($any($event.target).value)"
              />
            </div>
          </div>

          <!-- Password + Strength Meter -->
          <div class="space-y-1.5">
            <label for="sf-reg-password" class="block text-xs font-bold">{{ isAr() ? 'كلمة المرور *' : 'Password *' }}</label>
            <div class="relative">
              <input
                id="sf-reg-password"
                name="password"
                [type]="showPassword() ? 'text' : 'password'"
                autocomplete="new-password"
                required
                class="w-full h-11 ps-3.5 pe-11 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] text-sm focus:outline-none focus:border-[var(--color-accent)] transition-colors"
                [placeholder]="isAr() ? '8 أحرف على الأقل' : 'At least 8 characters'"
                [value]="password()"
                (input)="password.set($any($event.target).value)"
              />
              <button
                type="button"
                class="absolute inset-y-0 end-0 px-3 text-[var(--color-text-muted)] hover:text-[var(--color-text)] cursor-pointer"
                [attr.aria-label]="showPassword() ? (isAr() ? 'إخفاء كلمة المرور' : 'Hide password') : (isAr() ? 'إظهار كلمة المرور' : 'Show password')"
                (click)="showPassword.set(!showPassword())"
              >
                @if (showPassword()) {
                  <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94" /><path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19" /><line x1="1" y1="1" x2="23" y2="23" /></svg>
                } @else {
                  <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z" /><circle cx="12" cy="12" r="3" /></svg>
                }
              </button>
            </div>

            @if (password().length > 0) {
              <div class="space-y-1 pt-1">
                <div class="h-1.5 rounded-full bg-[var(--color-border)] overflow-hidden">
                  <div
                    class="h-full transition-all duration-200 rounded-full"
                    [style.width.%]="passwordStrength().percent"
                    [class.bg-red-500]="passwordStrength().level === 'weak'"
                    [class.bg-amber-500]="passwordStrength().level === 'medium'"
                    [class.bg-emerald-500]="passwordStrength().level === 'strong'"
                  ></div>
                </div>
                <p class="text-[11px] font-semibold" [class.text-red-500]="passwordStrength().level === 'weak'" [class.text-amber-600]="passwordStrength().level === 'medium'" [class.text-emerald-600]="passwordStrength().level === 'strong'">
                  {{ isAr() ? 'قوة كلمة المرور:' : 'Password strength:' }} {{ passwordStrength().label }}
                </p>
              </div>
            }
          </div>

          <!-- Confirm Password + Live Match Feedback -->
          <div class="space-y-1.5">
            <label for="sf-reg-confirm" class="block text-xs font-bold">{{ isAr() ? 'تأكيد كلمة المرور *' : 'Confirm Password *' }}</label>
            <div class="relative">
              <input
                id="sf-reg-confirm"
                name="confirmPassword"
                [type]="showConfirmPassword() ? 'text' : 'password'"
                autocomplete="new-password"
                required
                class="w-full h-11 ps-3.5 pe-11 rounded-xl border bg-[var(--color-surface)] text-sm focus:outline-none transition-colors"
                [class.border-[var(--color-border)]]="confirmPassword().length === 0"
                [class.border-emerald-500]="confirmPassword().length > 0 && passwordsMatch()"
                [class.border-red-500]="confirmPassword().length > 0 && !passwordsMatch()"
                [placeholder]="isAr() ? 'أعد كتابة كلمة المرور' : 'Re-enter your password'"
                [value]="confirmPassword()"
                (input)="confirmPassword.set($any($event.target).value)"
              />
              <button
                type="button"
                class="absolute inset-y-0 end-0 px-3 text-[var(--color-text-muted)] hover:text-[var(--color-text)] cursor-pointer"
                [attr.aria-label]="showConfirmPassword() ? (isAr() ? 'إخفاء تأكيد كلمة المرور' : 'Hide confirm password') : (isAr() ? 'إظهار تأكيد كلمة المرور' : 'Show confirm password')"
                (click)="showConfirmPassword.set(!showConfirmPassword())"
              >
                @if (showConfirmPassword()) {
                  <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94" /><path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19" /><line x1="1" y1="1" x2="23" y2="23" /></svg>
                } @else {
                  <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z" /><circle cx="12" cy="12" r="3" /></svg>
                }
              </button>
            </div>

            @if (confirmPassword().length > 0) {
              @if (passwordsMatch()) {
                <p class="text-[11px] font-semibold text-emerald-600">
                  ✓ {{ isAr() ? 'كلمتا المرور متطابقتان' : 'Passwords match' }}
                </p>
              } @else {
                <p class="text-[11px] font-semibold text-red-500">
                  ✕ {{ isAr() ? 'كلمتا المرور غير متطابقتين' : 'Passwords do not match' }}
                </p>
              }
            }
          </div>

          <button
            type="submit"
            [disabled]="submitting() || (confirmPassword().length > 0 && !passwordsMatch())"
            class="w-full h-11 rounded-xl bg-[var(--color-accent)] hover:opacity-95 text-white font-bold text-sm shadow-sm cursor-pointer disabled:opacity-50 transition-opacity"
          >
            {{ submitting() ? i18n.t('common.loading') : (isAr() ? 'إنشاء الحساب' : 'Create Account') }}
          </button>
        </form>

        <div class="pt-4 border-t border-[var(--color-border)] text-center text-xs text-[var(--color-text-muted)]">
          <span>{{ isAr() ? 'لديك حساب بالفعل؟' : 'Already have an account?' }}</span>
          <a routerLink="/account" class="ms-1.5 font-bold text-[var(--color-accent)] hover:underline">
            {{ isAr() ? 'تسجيل الدخول' : 'Sign In' }}
          </a>
        </div>
      </div>
    </section>
  `,
})
export class StorefrontRegisterPageComponent {
  readonly i18n = inject(I18nService);
  private readonly auth = inject(AuthStateService);
  private readonly toast = inject(ToastNotificationService);
  private readonly router = inject(Router);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');

  readonly fullName = signal('');
  readonly username = signal('');
  readonly email = signal('');
  readonly password = signal('');
  readonly confirmPassword = signal('');
  readonly showPassword = signal(false);
  readonly showConfirmPassword = signal(false);
  readonly submitting = signal(false);
  readonly fieldError = signal<string | null>(null);

  readonly passwordsMatch = computed(
    () => this.password().length > 0 && this.password() === this.confirmPassword()
  );

  readonly passwordStrength = computed(() => {
    const pwd = this.password();
    let score = 0;
    if (pwd.length >= 8) score++;
    if (/[A-Z]/.test(pwd) && /[a-z]/.test(pwd)) score++;
    if (/\d/.test(pwd)) score++;
    if (/[^A-Za-z0-9]/.test(pwd)) score++;

    const ar = this.isAr();
    if (score <= 1) {
      return { level: 'weak' as const, percent: 33, label: ar ? 'ضعيفة' : 'Weak' };
    }
    if (score <= 3) {
      return { level: 'medium' as const, percent: 68, label: ar ? 'متوسطة' : 'Medium' };
    }
    return { level: 'strong' as const, percent: 100, label: ar ? 'قوية' : 'Strong' };
  });

  async onSubmit(): Promise<void> {
    this.fieldError.set(null);
    const ar = this.isAr();

    if (!this.fullName().trim() || this.username().trim().length < 3 || !this.email().trim()) {
      const msg = ar ? 'يرجى استكمال جميع الحقول المطلوبة بشكل صحيح.' : 'Please complete all required fields.';
      this.fieldError.set(msg);
      return;
    }
    if (this.password().length < 8) {
      const msg = ar ? 'يجب أن تتكون كلمة المرور من 8 أحرف على الأقل.' : 'Password must be at least 8 characters.';
      this.fieldError.set(msg);
      return;
    }
    if (!this.passwordsMatch()) {
      const msg = this.i18n.translateError('PASSWORD_MISMATCH');
      this.fieldError.set(msg);
      return;
    }

    this.submitting.set(true);
    try {
      await this.auth.register({
        fullName: this.fullName(),
        username: this.username(),
        email: this.email(),
        password: this.password(),
        confirmPassword: this.confirmPassword(),
        preferredLocale: this.i18n.locale(),
      });
      this.toast.success(ar ? 'تم إنشاء حسابك بنجاح! مرحبًا بك.' : 'Account created successfully! Welcome.');
      await this.router.navigate(['/account']);
    } catch (err: unknown) {
      if (err instanceof HttpErrorResponse) {
        const body = err.error as { code?: string } | null;
        this.fieldError.set(this.i18n.translateError(body?.code ?? 'VALIDATION_FAILED'));
      } else {
        this.fieldError.set(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.submitting.set(false);
    }
  }
}