import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ThemeService, ToastContainerComponent } from '@frontend/ui';
import { StorefrontCartService } from '../services/storefront-cart.service';
import { StorefrontConfigService } from '../services/storefront-config.service';

@Component({
  selector: 'storefront-shell-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ToastContainerComponent],
  templateUrl: './storefront-shell.layout.html',
  styleUrl: './storefront-shell.layout.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontShellLayoutComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly theme = inject(ThemeService);
  readonly cart = inject(StorefrontCartService);
  readonly config = inject(StorefrontConfigService);
  private readonly router = inject(Router);

  readonly searchTerm = signal('');

  ngOnInit(): void {
    void this.config.loadPublicConfig();
  }

  onSearchInput(event: Event): void {
    this.searchTerm.set((event.target as HTMLInputElement).value);
  }

  async submitSearch(): Promise<void> {
    const q = this.searchTerm().trim();
    await this.router.navigate(['/shop'], {
      queryParams: q ? { q } : {},
    });
  }

  onCurrencyChange(event: Event): void {
    this.config.selectCurrency((event.target as HTMLSelectElement).value);
  }

  toggleLanguage(): void {
    this.i18n.toggleLocale();
  }

  toggleTheme(): void {
    const nextMode = this.theme.resolvedMode() === 'dark' ? 'light' : 'dark';
    this.theme.save({ ...this.theme.activeConfig(), mode: nextMode });
  }
}