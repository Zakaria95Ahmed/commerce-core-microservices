import { resolveStorefrontOrigin } from '@frontend/platform-http';
import { Location } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ThemeService } from '@frontend/ui';

@Component({
  selector: 'admin-not-found-page',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [
    `
      .adm-nf-code {
        background: linear-gradient(135deg, #5254e8 0%, #0284c7 50%, #16b57c 100%);
        -webkit-background-clip: text;
        background-clip: text;
        color: transparent;
      }
      .adm-nf-float {
        animation: admNfFloat 3.4s ease-in-out infinite;
      }
      @keyframes admNfFloat {
        0%, 100% { transform: translateY(0); }
        50% { transform: translateY(-6px); }
      }
    `,
  ],
  template: `
    <div class="min-h-dvh flex flex-col justify-between bg-[var(--color-surface)] text-[var(--color-text)] p-4 sm:p-6">
      <!-- Top Bar -->
      <header class="w-full max-w-5xl mx-auto flex items-center justify-between gap-3">
        <a
          [routerLink]="auth.isAuthenticated() ? '/dashboard' : '/login'"
          class="inline-flex items-center gap-2 font-black text-xl tracking-tight text-[var(--color-text)]"
        >
          <span class="w-8 h-8 rounded-lg bg-[#5254e8] text-white text-sm flex items-center justify-center shadow-xs">A</span>
          <span>ADMIN</span>
        </a>

        <div class="flex items-center gap-2 text-xs">
          <button
            type="button"
            class="h-8 px-3 rounded-md border border-[var(--color-border)] bg-[var(--color-card)] font-bold hover:border-[#5254e8] cursor-pointer"
            (click)="toggleLanguage()"
          >
            {{ isAr() ? 'English' : 'العربية' }}
          </button>
          <button
            type="button"
            class="h-8 px-3 rounded-md border border-[var(--color-border)] bg-[var(--color-card)] font-semibold hover:border-[#5254e8] cursor-pointer"
            (click)="toggleDarkMode()"
          >
            {{ theme.resolvedMode() === 'dark' ? (isAr() ? 'فاتح' : 'Light') : (isAr() ? 'داكن' : 'Dark') }}
          </button>
        </div>
      </header>

      <!-- Centered 404 Card -->
      <main class="w-full max-w-xl mx-auto my-auto cz-admin-card rounded-3xl p-8 sm:p-11 text-center space-y-6">
        <div class="space-y-3">
          <div class="adm-nf-float w-16 h-16 mx-auto rounded-2xl bg-[#5254e8]/12 border border-[#5254e8]/25 text-[#5254e8] dark:text-sky-300 flex items-center justify-center" aria-hidden="true">
            <svg class="w-8 h-8" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="11" cy="11" r="8" />
              <line x1="21" y1="21" x2="16.65" y2="16.65" />
              <line x1="8.5" y1="8.5" x2="13.5" y2="13.5" />
              <line x1="13.5" y1="8.5" x2="8.5" y2="13.5" />
            </svg>
          </div>
          <p class="adm-nf-code text-7xl sm:text-8xl font-black tracking-tight leading-none numeric-isolate">
            404
          </p>
        </div>

        <div class="space-y-2 max-w-md mx-auto">
          <h1 class="text-xl sm:text-2xl font-extrabold text-[var(--color-text)]">
            {{ isAr() ? 'الصفحة المطلوبة غير موجودة' : 'Page Not Found' }}
          </h1>
          <p class="text-xs sm:text-sm leading-relaxed text-[var(--color-text-muted)]">
            {{ isAr()
              ? 'العنوان الذي حاولت الوصول إليه غير مسجّل في لوحة التحكم أو تم تعديله. تحقق من الرابط أو انتقل إلى أحد الأقسام التالية.'
              : 'The admin route you tried to reach does not exist or has been moved. Verify the URL or navigate using the shortcuts below.' }}
          </p>
        </div>

        <div class="inline-flex items-center gap-2 max-w-full px-3.5 py-1.5 rounded-full bg-[var(--color-surface)] border border-[var(--color-border)] text-xs text-[var(--color-text-muted)]">
          <span class="shrink-0 font-semibold">{{ isAr() ? 'المسار:' : 'Path:' }}</span>
          <code dir="ltr" class="font-mono text-[#5254e8] dark:text-sky-300 truncate numeric-isolate">{{ attemptedUrl() }}</code>
        </div>

        <div class="flex flex-wrap items-center justify-center gap-2.5 pt-2">
          @if (auth.isAuthenticated()) {
            <a
              routerLink="/dashboard"
              class="h-10 px-5 rounded-xl bg-[#5254e8] hover:bg-[#4648d6] text-white text-xs font-bold inline-flex items-center gap-2 shadow-sm transition-colors"
            >
              <span>{{ isAr() ? 'لوحة التحكم' : 'Dashboard' }}</span>
            </a>
            <a
              routerLink="/products"
              class="h-10 px-5 rounded-xl bg-[#16b57c] hover:bg-[#119c6a] text-white text-xs font-bold inline-flex items-center gap-2 shadow-sm transition-colors"
            >
              <span>{{ isAr() ? 'قائمة المنتجات' : 'Products List' }}</span>
            </a>
          } @else {
            <a
              routerLink="/login"
              class="h-10 px-5 rounded-xl bg-[#5254e8] hover:bg-[#4648d6] text-white text-xs font-bold inline-flex items-center gap-2 shadow-sm transition-colors"
            >
              <span>{{ isAr() ? 'تسجيل الدخول' : 'Sign In' }}</span>
            </a>
            <a
              [href]="storefrontOrigin"
              class="h-10 px-5 rounded-xl bg-[#16b57c] hover:bg-[#119c6a] text-white text-xs font-bold inline-flex items-center gap-2 shadow-sm transition-colors"
            >
              <span>{{ isAr() ? 'زيارة المتجر ↗' : 'Visit Storefront ↗' }}</span>
            </a>
          }

          <button
            type="button"
            class="h-10 px-5 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] hover:border-[#5254e8] text-xs font-bold text-[var(--color-text)] cursor-pointer transition-colors"
            (click)="goBack()"
          >
            {{ isAr() ? 'الرجوع للخلف' : 'Go Back' }}
          </button>
        </div>
      </main>

      <footer class="w-full max-w-5xl mx-auto text-center text-[11px] text-[var(--color-text-muted)]">
        © <span class="numeric-isolate">2026</span> {{ isAr() ? 'جميع الحقوق محفوظة.' : 'All rights reserved.' }}
      </footer>
    </div>
  `,
})
export class AdminNotFoundPageComponent {
  readonly storefrontOrigin = resolveStorefrontOrigin();
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  readonly theme = inject(ThemeService);
  private readonly router = inject(Router);
  private readonly location = inject(Location);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly attemptedUrl = signal<string>(this.router.url);

  toggleLanguage(): void {
    this.i18n.toggleLocale();
  }

  toggleDarkMode(): void {
    this.theme.toggleMode();
  }

  goBack(): void {
    this.location.back();
  }
}