import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ThemeService, ToastNotificationService } from '@frontend/ui';

@Component({
  selector: 'admin-login-page',
  imports: [FormsModule, RouterLink],
  templateUrl: './login.page.html',
  styleUrl: './login.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoginPageComponent implements OnInit {
  async ngOnInit(): Promise<void> {
    const restored = await this.auth.ensureSessionRestored();
    if (restored && this.auth.isAdminStaff()) {
      await this.router.navigate(['/dashboard']);
    }
  }

  readonly i18n = inject(I18nService);
  readonly theme = inject(ThemeService);
  private readonly auth = inject(AuthStateService);
  private readonly toast = inject(ToastNotificationService);
  private readonly router = inject(Router);

  readonly identifier = signal('');
  readonly password = signal('');
  readonly showPassword = signal(false);
  readonly submitting = signal(false);
  readonly fieldError = signal<string | null>(null);

  toggleLanguage(): void {
    this.i18n.toggleLocale();
  }

  toggleDarkMode(): void {
    this.theme.toggleMode();
  }

  togglePasswordVisibility(): void {
    this.showPassword.update((v) => !v);
  }

  async onSubmit(): Promise<void> {
    this.fieldError.set(null);
    const idValue = this.identifier().trim();
    const passValue = this.password();

    if (!idValue || !passValue) {
      const msg = this.i18n.t('errors.VALIDATION_FAILED');
      this.fieldError.set(msg);
      this.toast.warning(msg);
      return;
    }

    this.submitting.set(true);
    try {
      await this.auth.login(idValue, passValue);
      this.toast.success(this.i18n.locale() === 'ar' ? 'مرحبًا بعودتك!' : 'Welcome back!');
      await this.router.navigate(['/dashboard']);
    } catch (err: unknown) {
      const code = this.resolveLoginErrorCode(err);
      this.fieldError.set(this.i18n.translateError(code));
    } finally {
      this.submitting.set(false);
    }
  }

  private resolveLoginErrorCode(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 0) {
        return 'NETWORK_ERROR';
      }
      const body = err.error as { code?: string } | null;
      if (body?.code && body.code.trim().length > 0) {
        return body.code.trim();
      }
      if (err.status === 401) {
        return 'INVALID_CREDENTIALS';
      }
      if (err.status === 403) {
        return 'FORBIDDEN';
      }
      if (err.status === 429) {
        return 'ACCOUNT_LOCKED';
      }
    }
    return 'UNEXPECTED_ERROR';
  }
}