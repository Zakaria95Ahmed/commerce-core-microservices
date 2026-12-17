import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ThemeService, ToastNotificationService } from '@frontend/ui';

@Component({
  selector: 'admin-register-page',
  imports: [FormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="min-h-dvh flex flex-col justify-between bg-[var(--color-surface)] text-[var(--color-text)] p-4 sm:p-6">
      <!-- Top Bar: Brand + Language / Dark Mode Switchers -->
      <header class="w-full max-w-5xl mx-auto flex items-center justify-between gap-3">
        <a routerLink="/login" class="inline-flex items-center gap-2 font-black text-xl tracking-tight text-[var(--color-text)]">
          <span class="w-8 h-8 rounded-lg bg-[#5254e8] text-white text-sm flex items-center justify-center shadow-xs">A</span>
          <span>ADMIN</span>
        </a>

        <div class="flex items-center gap-2 text-xs">
          <button
            type="button"
            class="h-8 px-3 rounded-md border border-[var(--color-border)] bg-[var(--color-card)] font-bold hover:border-[var(--color-primary)] cursor-pointer"
            (click)="toggleLanguage()"
          >
            {{ isAr() ? 'English' : 'العربية' }}
          </button>
          <button
            type="button"
            class="h-8 px-3 rounded-md border border-[var(--color-border)] bg-[var(--color-card)] font-semibold hover:border-[var(--color-primary)] cursor-pointer"
            (click)="toggleDarkMode()"
          >
            {{ theme.resolvedMode() === 'dark' ? (isAr() ? 'فاتح' : 'Light') : (isAr() ? 'داكن' : 'Dark') }}
          </button>
        </div>
      </header>

      <!-- Centered Registration Card -->
      <main class="w-full max-w-md mx-auto my-8 cz-admin-card rounded-2xl p-7 sm:p-8 space-y-5">
        <div class="text-center space-y-1">
          <h1 class="text-2xl font-extrabold text-[var(--color-text)]">
            {{ isAr() ? 'إنشاء حساب جديد' : 'Create Account' }}
          </h1>
          <p class="text-xs text-[var(--color-text-muted)]">
            {{ isAr() ? 'أدخل بياناتك لإنشاء حساب جديد في المنصة' : 'Fill in your details to create a new account' }}
          </p>
        </div>

        @if (fieldError()) {
          <p role="alert" class="p-3 rounded-lg bg-red-500/10 border border-red-500/30 text-red-600 dark:text-red-400 text-xs font-semibold text-start">
            {{ fieldError() }}
          </p>
        }

        <form (ngSubmit)="onSubmit()" class="space-y-3.5 text-start">
          <div class="space-y-1">
            <label for="adm-reg-fullname" class="block text-xs font-bold">{{ isAr() ? 'الاسم الكامل *' : 'Full Name *' }}</label>
            <input
              id="adm-reg-fullname"
              name="fullName"
              type="text"
              autocomplete="name"
              required
              class="w-full h-11 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm focus:outline-none focus:border-[var(--color-accent)]"
              [placeholder]="isAr() ? 'الاسم الكامل' : 'Full Name'"
              [value]="fullName()"
              (input)="fullName.set($any($event.target).value)"
            />
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div class="space-y-1">
              <label for="adm-reg-username" class="block text-xs font-bold">{{ isAr() ? 'اسم المستخدم *' : 'Username *' }}</label>
              <input
                id="adm-reg-username"
                name="username"
                type="text"
                dir="ltr"
                autocomplete="username"
                required
                class="w-full h-11 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm numeric-isolate focus:outline-none focus:border-[var(--color-accent)]"
                placeholder="username"
                [value]="username()"
                (input)="username.set($any($event.target).value)"
              />
            </div>

            <div class="space-y-1">
              <label for="adm-reg-email" class="block text-xs font-bold">{{ isAr() ? 'البريد الإلكتروني *' : 'Email *' }}</label>
              <input
                id="adm-reg-email"
                name="email"
                type="email"
                dir="ltr"
                autocomplete="email"
                required
                class="w-full h-11 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm numeric-isolate focus:outline-none focus:border-[var(--color-accent)]"
                placeholder="name@example.com"
                [value]="email()"
                (input)="email.set($any($event.target).value)"
              />
            </div>
          </div>

          <!-- Password -->
          <div class="space-y-1">
            <label for="adm-reg-password" class="block text-xs font-bold">{{ isAr() ? 'كلمة المرور *' : 'Password *' }}</label>
            <div class="relative">
              <input
                id="adm-reg-password"
                name="password"
                [type]="showPassword() ? 'text' : 'password'"
                autocomplete="new-password"
                required
                class="w-full h-11 ps-3.5 pe-11 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm focus:outline-none focus:border-[var(--color-accent)]"
                [placeholder]="isAr() ? '8 أحرف على الأقل' : 'At least 8 characters'"
                [value]="password()"
                (input)="password.set($any($event.target).value)"
              />
              <button
                type="button"
                class="absolute inset-y-0 end-0 px-3 text-[var(--color-text-muted)] hover:text-[var(--color-text)] cursor-pointer"
                (click)="showPassword.set(!showPassword())"
              >
                @if (showPassword()) {
                  <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94" /><line x1="1" y1="1" x2="23" y2="23" /></svg>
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

          <!-- Confirm Password -->
          <div class="space-y-1">
            <label for="adm-reg-confirm" class="block text-xs font-bold">{{ isAr() ? 'تأكيد كلمة المرور *' : 'Confirm Password *' }}</label>
            <div class="relative">
              <input
                id="adm-reg-confirm"
                name="confirmPassword"
                [type]="showConfirmPassword() ? 'text' : 'password'"
                autocomplete="new-password"
                required
                class="w-full h-11 ps-3.5 pe-11 rounded-lg border bg-[var(--color-surface)] text-sm focus:outline-none transition-colors"
                [class.border-[var(--color-border)]]="confirmPassword().length === 0"
                [class.border-emerald-500]="confirmPassword().length > 0 && passwordsMatch()"
                [class.border-red-500]="confirmPassword().length > 0 && !passwordsMatch()"
                [placeholder]="isAr() ? 'أعد كتابة كلمة المرور' : 'Re-enter password'"
                [value]="confirmPassword()"
                (input)="confirmPassword.set($any($event.target).value)"
              />
              <button
                type="button"
                class="absolute inset-y-0 end-0 px-3 text-[var(--color-text-muted)] hover:text-[var(--color-text)] cursor-pointer"
                (click)="showConfirmPassword.set(!showConfirmPassword())"
              >
                @if (showConfirmPassword()) {
                  <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94" /><line x1="1" y1="1" x2="23" y2="23" /></svg>
                } @else {
                  <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z" /><circle cx="12" cy="12" r="3" /></svg>
                }
              </button>
            </div>
            @if (confirmPassword().length > 0) {
              @if (passwordsMatch()) {
                <p class="text-[11px] font-semibold text-emerald-600">✓ {{ isAr() ? 'كلمتا المرور متطابقتان' : 'Passwords match' }}</p>
              } @else {
                <p class="text-[11px] font-semibold text-red-500">✕ {{ isAr() ? 'كلمتا المرور غير متطابقتين' : 'Passwords do not match' }}</p>
              }
            }
          </div>

          <button
            type="submit"
            [disabled]="submitting() || (confirmPassword().length > 0 && !passwordsMatch())"
            class="w-full h-11 rounded-lg cz-btn-mint text-sm font-bold shadow-sm cursor-pointer disabled:opacity-50"
          >
            {{ submitting() ? i18n.t('common.loading') : (isAr() ? 'إنشاء الحساب' : 'Create Account') }}
          </button>
        </form>

        <div class="pt-3 border-t border-[var(--color-border)] text-center text-xs text-[var(--color-text-muted)]">
          <span>{{ isAr() ? 'لديك حساب بالفعل؟' : 'Already have an account?' }}</span>
          <a routerLink="/login" class="ms-1.5 font-bold text-[#4f46e5] dark:text-sky-300 hover:underline">
            {{ isAr() ? 'تسجيل الدخول' : 'Sign in' }}
          </a>
        </div>
      </main>

      <footer class="w-full max-w-5xl mx-auto text-center text-[11px] text-[var(--color-text-muted)]">
        © <span class="numeric-isolate">2026</span> {{ isAr() ? 'جميع الحقوق محفوظة.' : 'All rights reserved.' }}
      </footer>
    </div>
  `,
})
export class AdminRegisterPageComponent {
  readonly i18n = inject(I18nService);
  readonly theme = inject(ThemeService);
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
    if (score <= 1) return { level: 'weak' as const, percent: 33, label: ar ? 'ضعيفة' : 'Weak' };
    if (score <= 3) return { level: 'medium' as const, percent: 68, label: ar ? 'متوسطة' : 'Medium' };
    return { level: 'strong' as const, percent: 100, label: ar ? 'قوية' : 'Strong' };
  });

  toggleLanguage(): void {
    this.i18n.toggleLocale();
  }

  toggleDarkMode(): void {
    this.theme.toggleMode();
  }

  async onSubmit(): Promise<void> {
    this.fieldError.set(null);
    const ar = this.isAr();

    if (!this.fullName().trim() || this.username().trim().length < 3 || !this.email().trim()) {
      this.fieldError.set(ar ? 'يرجى استكمال جميع الحقول المطلوبة.' : 'Please complete all required fields.');
      return;
    }
    if (this.password().length < 8) {
      this.fieldError.set(ar ? 'يجب أن تتكون كلمة المرور من 8 أحرف على الأقل.' : 'Password must be at least 8 characters.');
      return;
    }
    if (!this.passwordsMatch()) {
      this.fieldError.set(this.i18n.translateError('PASSWORD_MISMATCH'));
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
      this.toast.success(
        ar
          ? 'تم إنشاء الحساب بنجاح! يمكنك تسجيل الدخول الآن (أو تصفح المتجر).'
          : 'Account created successfully! You can sign in now.'
      );
      await this.router.navigate(['/login']);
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