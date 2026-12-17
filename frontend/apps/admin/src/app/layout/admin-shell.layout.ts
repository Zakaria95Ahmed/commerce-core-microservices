import { resolveStorefrontOrigin } from '@frontend/platform-http';
import { isPlatformBrowser } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  PLATFORM_ID,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ThemeService, ThemeToggleSwitchComponent, ToastContainerComponent } from '@frontend/ui';
import { AdminNotificationBellComponent } from '../components/admin-notification-bell.component';

const SIDEBAR_COLLAPSED_KEY = 'ecom_admin_sidebar_collapsed_v1';

@Component({
  selector: 'admin-shell-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ToastContainerComponent, ThemeToggleSwitchComponent, AdminNotificationBellComponent],
  templateUrl: './admin-shell.layout.html',
  styleUrl: './admin-shell.layout.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:click)': 'onDocumentClick($event)',
    '(document:keydown.escape)': 'closeAccountMenu()',
  },
})
export class AdminShellLayoutComponent {
  readonly storefrontOrigin = resolveStorefrontOrigin();
  readonly storefrontAccountUrl = resolveStorefrontOrigin() + '/account';
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  readonly theme = inject(ThemeService);
  private readonly router = inject(Router);
  private readonly platformId = inject(PLATFORM_ID);

  readonly accountMenuContainer = viewChild<ElementRef<HTMLElement>>('accountMenuContainer');

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly mobileMenuOpen = signal(false);
  readonly sidebarCollapsed = signal<boolean>(this.loadSidebarCollapsed());
  readonly sidebarTab = signal<'categories' | 'menu'>('categories');
  readonly productsGroupOpen = signal(true);
  readonly categoriesGroupOpen = signal(false);
  readonly brandsGroupOpen = signal(false);
  readonly ordersGroupOpen = signal(false);
  readonly headerSearch = signal('');
  readonly accountMenuOpen = signal(false);

  onDocumentClick(event: MouseEvent): void {
    if (!this.accountMenuOpen()) {
      return;
    }
    const container = this.accountMenuContainer()?.nativeElement;
    if (container && event.target instanceof Node && !container.contains(event.target)) {
      this.accountMenuOpen.set(false);
    }
  }

  closeAccountMenu(): void {
    this.accountMenuOpen.set(false);
  }

  toggleMobileMenu(): void {
    this.mobileMenuOpen.update((v) => !v);
  }

  closeMobileMenu(): void {
    this.mobileMenuOpen.set(false);
  }

  toggleSidebarCollapsed(): void {
    const next = !this.sidebarCollapsed();
    this.sidebarCollapsed.set(next);
    this.persistSidebarCollapsed(next);
  }

  onProductsGroupClick(): void {
    if (this.sidebarCollapsed()) {
      this.sidebarCollapsed.set(false);
      this.persistSidebarCollapsed(false);
      this.productsGroupOpen.set(true);
      return;
    }
    this.productsGroupOpen.update((v) => !v);
  }

  onCategoriesGroupClick(): void {
    if (this.sidebarCollapsed()) {
      this.sidebarCollapsed.set(false);
      this.persistSidebarCollapsed(false);
      this.categoriesGroupOpen.set(true);
      return;
    }
    this.categoriesGroupOpen.update((v) => !v);
  }

  onBrandsGroupClick(): void {
    if (this.sidebarCollapsed()) {
      this.sidebarCollapsed.set(false);
      this.persistSidebarCollapsed(false);
      this.brandsGroupOpen.set(true);
      return;
    }
    this.brandsGroupOpen.update((v) => !v);
  }

  onOrdersGroupClick(): void {
    if (this.sidebarCollapsed()) {
      this.sidebarCollapsed.set(false);
      this.persistSidebarCollapsed(false);
      this.ordersGroupOpen.set(true);
      return;
    }
    this.ordersGroupOpen.update((v) => !v);
  }

  toggleLanguage(): void {
    this.i18n.toggleLocale();
  }

  toggleDarkMode(): void {
    this.theme.toggleMode();
  }

  async submitHeaderSearch(): Promise<void> {
    const q = this.headerSearch().trim();
    await this.router.navigate(['/products'], { queryParams: q ? { q } : {} });
  }

  async onLogout(): Promise<void> {
    this.accountMenuOpen.set(false);
    await this.auth.logout();
    await this.router.navigateByUrl('/login');
  }

  private loadSidebarCollapsed(): boolean {
    if (!isPlatformBrowser(this.platformId)) {
      return false;
    }
    try {
      return localStorage.getItem(SIDEBAR_COLLAPSED_KEY) === 'true';
    } catch {
      return false;
    }
  }

  private persistSidebarCollapsed(collapsed: boolean): void {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }
    try {
      localStorage.setItem(SIDEBAR_COLLAPSED_KEY, String(collapsed));
    } catch {
      // ignore storage errors
    }
  }
}