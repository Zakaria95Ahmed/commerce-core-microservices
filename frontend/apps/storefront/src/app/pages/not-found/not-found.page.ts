import { Location } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';

@Component({
  selector: 'storefront-not-found-page',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [
    `
      .nf-code {
        background: linear-gradient(135deg, var(--color-primary) 0%, #5254e8 55%, var(--color-accent) 100%);
        -webkit-background-clip: text;
        background-clip: text;
        color: transparent;
      }
      .nf-float {
        animation: nfFloat 3.4s ease-in-out infinite;
      }
      @keyframes nfFloat {
        0%, 100% { transform: translateY(0); }
        50% { transform: translateY(-6px); }
      }
    `,
  ],
  template: `
    <section class="min-h-[70dvh] flex items-center justify-center px-4 py-12">
      <div class="w-full max-w-2xl rounded-3xl border border-[var(--color-border)] bg-[var(--color-card)] p-8 sm:p-12 text-center shadow-xl space-y-6">
        <!-- Animated Icon + 404 Hero -->
        <div class="space-y-3">
          <div class="nf-float w-16 h-16 mx-auto rounded-2xl bg-[var(--color-surface)] border border-[var(--color-border)] text-[var(--color-primary)] flex items-center justify-center shadow-sm" aria-hidden="true">
            <svg class="w-8 h-8" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="10" />
              <polygon points="16.24 7.76 14.12 14.12 7.76 16.24 9.88 9.88 16.24 7.76" />
            </svg>
          </div>
          <p class="nf-code text-7xl sm:text-8xl font-black tracking-tight leading-none numeric-isolate">
            404
          </p>
        </div>

        <!-- Title & Message -->
        <div class="space-y-2 max-w-md mx-auto">
          <h1 class="text-xl sm:text-2xl font-extrabold text-[var(--color-text)]">
            {{ isAr() ? 'عذرًا، الصفحة التي تبحث عنها غير موجودة' : 'Oops! Page Not Found' }}
          </h1>
          <p class="text-xs sm:text-sm leading-relaxed text-[var(--color-text-muted)]">
            {{ isAr()
              ? 'قد يكون الرابط الذي أدخلته غير صحيح، أو تم نقل الصفحة أو حذفها. يمكنك البحث عن منتجك أو العودة للصفحة الرئيسية.'
              : 'The link you entered may be incorrect, or the page may have been moved or removed. Try searching below or return home.' }}
          </p>
        </div>

        <!-- Requested Invalid Path Pill -->
        <div class="inline-flex items-center gap-2 max-w-full px-3.5 py-1.5 rounded-full bg-[var(--color-surface)] border border-[var(--color-border)] text-xs text-[var(--color-text-muted)]">
          <span class="shrink-0 font-semibold">{{ isAr() ? 'العنوان المطلوب:' : 'Requested URL:' }}</span>
          <code dir="ltr" class="font-mono text-[var(--color-primary)] truncate numeric-isolate">{{ attemptedUrl() }}</code>
        </div>

        <!-- Quick Product Search -->
        <form
          class="max-w-md mx-auto flex items-center gap-2"
          (submit)="$event.preventDefault(); onQuickSearch()"
        >
          <input
            type="search"
            class="flex-1 h-11 px-4 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] text-xs sm:text-sm text-start focus:outline-none focus:border-[var(--color-accent)]"
            [placeholder]="isAr() ? 'ابحث عن منتج داخل المتجر...' : 'Search for products in the store...'"
            [value]="searchTerm()"
            (input)="searchTerm.set($any($event.target).value)"
          />
          <button
            type="submit"
            class="h-11 px-5 rounded-xl bg-[var(--color-accent)] hover:opacity-95 text-white text-xs sm:text-sm font-bold shrink-0 cursor-pointer transition-opacity"
          >
            {{ isAr() ? 'بحث' : 'Search' }}
          </button>
        </form>

        <!-- Primary Navigation Actions -->
        <div class="flex flex-wrap items-center justify-center gap-3 pt-2">
          <a
            routerLink="/"
            class="h-11 px-6 rounded-xl bg-[var(--color-primary)] hover:opacity-95 text-white text-xs sm:text-sm font-bold inline-flex items-center gap-2 shadow-sm transition-opacity"
          >
            <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" />
              <polyline points="9 22 9 12 15 12 15 22" />
            </svg>
            <span>{{ isAr() ? 'الصفحة الرئيسية' : 'Back to Home' }}</span>
          </a>

          <a
            routerLink="/shop"
            class="h-11 px-5 rounded-xl bg-[#5254e8] hover:bg-[#4648d6] text-white text-xs sm:text-sm font-bold inline-flex items-center gap-2 shadow-sm transition-colors"
          >
            <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4Z" />
              <line x1="3" y1="6" x2="21" y2="6" />
              <path d="M16 10a4 4 0 0 1-8 0" />
            </svg>
            <span>{{ isAr() ? 'تصفح المتجر' : 'Browse Shop' }}</span>
          </a>

          <button
            type="button"
            class="h-11 px-5 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] hover:border-[var(--color-primary)] text-xs sm:text-sm font-bold text-[var(--color-text)] inline-flex items-center gap-2 cursor-pointer transition-colors"
            (click)="goBack()"
          >
            <span>{{ isAr() ? 'الرجوع للخلف' : 'Go Back' }}</span>
          </button>
        </div>
      </div>
    </section>
  `,
})
export class StorefrontNotFoundPageComponent {
  readonly i18n = inject(I18nService);
  private readonly router = inject(Router);
  private readonly location = inject(Location);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly attemptedUrl = signal<string>(this.router.url);
  readonly searchTerm = signal<string>('');

  async onQuickSearch(): Promise<void> {
    const q = this.searchTerm().trim();
    await this.router.navigate(['/shop'], { queryParams: q ? { q } : {} });
  }

  goBack(): void {
    this.location.back();
  }
}