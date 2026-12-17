import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnInit,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { resolveAdminOrigin } from '@frontend/platform-http';
import {
  ThemeService,
  ThemeToggleSwitchComponent,
  ToastContainerComponent,
} from '@frontend/ui';
import { StorefrontCartService } from '../services/storefront-cart.service';
import {
  StorefrontCatalogApiService,
  StorefrontCategoryDto,
} from '../services/storefront-catalog-api.service';
import { StorefrontConfigService } from '../services/storefront-config.service';
import { StorefrontWishlistService } from '../services/storefront-wishlist.service';

@Component({
  selector: 'storefront-shell-layout',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    ToastContainerComponent,
    ThemeToggleSwitchComponent,
  ],
  templateUrl: './storefront-shell.layout.html',
  styleUrl: './storefront-shell.layout.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:click)': 'onDocumentClick($event)',
    '(document:keydown.escape)': 'closeAllMenus()',
  },
})
export class StorefrontShellLayoutComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly theme = inject(ThemeService);
  readonly cart = inject(StorefrontCartService);
  readonly wishlist = inject(StorefrontWishlistService);
  readonly config = inject(StorefrontConfigService);
  readonly auth = inject(AuthStateService);
  private readonly catalogApi = inject(StorefrontCatalogApiService);
  private readonly router = inject(Router);

  readonly adminDashboardUrl = resolveAdminOrigin() + '/dashboard';

  readonly departmentsContainer = viewChild<ElementRef<HTMLElement>>('departmentsContainer');
  readonly accountMenuContainer = viewChild<ElementRef<HTMLElement>>('accountMenuContainer');

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly searchTerm = signal('');
  readonly categories = signal<readonly StorefrontCategoryDto[]>([]);
  readonly promoCount = signal<number>(0);
  readonly departmentsOpen = signal<boolean>(false);
  readonly accountMenuOpen = signal<boolean>(false);

  readonly supportPhone = computed(() => this.config.settings()?.supportPhone ?? '+20 100 481 0818');

  readonly userDisplayName = computed(() => {
    const u = this.auth.user();
    if (!u) return '';
    return u.fullName || u.username;
  });

  readonly userSubtitle = computed(() => {
    const u = this.auth.user() as { email?: string; username?: string } | null;
    if (!u) return '';
    return u.email || (u.username ? `@${u.username}` : '');
  });

  private lastLoadedLocale: string | null = null;

  constructor() {
    effect(() => {
      const loc = this.i18n.locale();
      if (this.lastLoadedLocale !== null && this.lastLoadedLocale !== loc) {
        this.lastLoadedLocale = loc;
        void this.loadNavMeta();
      }
    });
  }

  ngOnInit(): void {
    this.lastLoadedLocale = this.i18n.locale();
    void this.auth.ensureSessionRestored();
    void this.config.loadPublicConfig();
    void this.loadNavMeta();
  }

  private async loadNavMeta(): Promise<void> {
    try {
      const [cats, promoPage] = await Promise.all([
        this.catalogApi.listCategories(),
        this.catalogApi.searchProducts({ onPromo: true, size: 1 }),
      ]);
      this.categories.set(cats);
      this.promoCount.set(promoPage.totalElements);
    } catch {
      // ignore during SSR/offline
    }
  }

  onDocumentClick(event: MouseEvent): void {
    if (this.departmentsOpen()) {
      const container = this.departmentsContainer()?.nativeElement;
      if (container && event.target instanceof Node && !container.contains(event.target)) {
        this.departmentsOpen.set(false);
      }
    }
    if (this.accountMenuOpen()) {
      const accContainer = this.accountMenuContainer()?.nativeElement;
      if (accContainer && event.target instanceof Node && !accContainer.contains(event.target)) {
        this.accountMenuOpen.set(false);
      }
    }
  }

  onSearchInput(event: Event): void {
    this.searchTerm.set((event.target as HTMLInputElement).value);
  }

  async submitSearch(): Promise<void> {
    const q = this.searchTerm().trim();
    await this.router.navigate(['/shop'], { queryParams: q ? { q } : {} });
  }

  toggleDepartments(): void {
    this.accountMenuOpen.set(false);
    this.departmentsOpen.update((v) => !v);
  }

  closeDepartments(): void {
    this.departmentsOpen.set(false);
  }

  toggleAccountMenu(): void {
    this.departmentsOpen.set(false);
    this.accountMenuOpen.update((v) => !v);
  }

  closeAccountMenu(): void {
    this.accountMenuOpen.set(false);
  }

  closeAllMenus(): void {
    this.departmentsOpen.set(false);
    this.accountMenuOpen.set(false);
  }

  async onLogout(): Promise<void> {
    this.accountMenuOpen.set(false);
    await this.auth.logout();
    await this.router.navigate(['/']);
  }

  onCurrencyChange(event: Event): void {
    this.config.selectCurrency((event.target as HTMLSelectElement).value);
  }

  toggleLanguage(): void {
    this.i18n.toggleLocale();
  }

  toggleTheme(): void {
    this.theme.toggleMode();
  }
}