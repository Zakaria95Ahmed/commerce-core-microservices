import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { resolveAdminOrigin } from '@frontend/platform-http';
import {
  ThemeService,
  ThemeToggleSwitchComponent,
  ToastNotificationService,
} from '@frontend/ui';
import {
  CustomerProfileDto,
  StorefrontAccountApiService,
} from '../../services/storefront-account-api.service';
import { StorefrontConfigService } from '../../services/storefront-config.service';
import { StorefrontCartService } from '../../services/storefront-cart.service';
import { StorefrontCatalogApiService } from '../../services/storefront-catalog-api.service';
import { StorefrontOrderApiService, StorefrontOrderDto } from '../../services/storefront-order-api.service';
import { StorefrontWishlistItemDto, StorefrontWishlistService } from '../../services/storefront-wishlist.service';

export type AccountTab =
  | 'orders'
  | 'addresses'
  | 'payments'
  | 'wishlist'
  | 'notifications'
  | 'settings';

const VALID_TABS: readonly AccountTab[] = [
  'orders',
  'addresses',
  'payments',
  'wishlist',
  'notifications',
  'settings',
];

@Component({
  selector: 'storefront-account-page',
  imports: [FormsModule, RouterLink, ThemeToggleSwitchComponent],
  templateUrl: './account.page.html',
  styleUrl: './account.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontAccountPageComponent implements OnInit {
  readonly adminDashboardUrl = resolveAdminOrigin() + '/dashboard';
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  readonly theme = inject(ThemeService);
  readonly config = inject(StorefrontConfigService);
  readonly catalogApi = inject(StorefrontCatalogApiService);
  readonly wishlist = inject(StorefrontWishlistService);
  private readonly cart = inject(StorefrontCartService);
  private readonly orderApi = inject(StorefrontOrderApiService);
  readonly downloadingInvoiceId = signal<string | null>(null);
  private readonly accountApi = inject(StorefrontAccountApiService);
  private readonly toast = inject(ToastNotificationService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly activeTab = signal<AccountTab>('orders');

  readonly identifier = signal('');
  readonly password = signal('');
  readonly showPassword = signal(false);
  readonly loginError = signal<string | null>(null);
  readonly loggingIn = signal(false);

  readonly profile = signal<CustomerProfileDto | null>(null);
  readonly myOrders = signal<readonly StorefrontOrderDto[]>([]);
  readonly loadingAccount = signal(false);

  readonly addrLabel = signal('المنزل');
  readonly addrRecipient = signal('');
  readonly addrPhone = signal('');
  readonly addrCity = signal('');
  readonly addrStreet = signal('');

  readonly notifyOrderEmail = signal(true);
  readonly notifyPromos = signal(false);

  readonly displayName = computed(() => {
    const p = this.profile();
    if (p?.fullName) return p.fullName;
    const u = this.auth.user();
    return u?.fullName || u?.username || '';
  });

  readonly displayEmail = computed(() => {
    const p = this.profile();
    if (p?.email) return p.email;
    const u = this.auth.user() as { email?: string; username?: string } | null;
    return u?.email || (u?.username ? `@${u.username}` : '');
  });

  async ngOnInit(): Promise<void> {
    this.route.queryParamMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        const raw = params.get('tab') as AccountTab | null;
        if (raw && VALID_TABS.includes(raw)) {
          this.activeTab.set(raw);
        }
      });

    await this.auth.ensureSessionRestored();
    if (this.auth.isAuthenticated()) {
      await this.loadAccountData();
    }
  }

  selectTab(tab: AccountTab): void {
    this.activeTab.set(tab);
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { tab },
      queryParamsHandling: 'merge',
    });
  }

  togglePasswordVisibility(): void {
    this.showPassword.update((v) => !v);
  }

  async onLogin(): Promise<void> {
    this.loginError.set(null);
    if (!this.identifier().trim() || !this.password()) {
      this.loginError.set(this.i18n.t('errors.VALIDATION_FAILED'));
      return;
    }
    this.loggingIn.set(true);
    try {
      await this.auth.login(this.identifier().trim(), this.password());
      this.password.set('');
      this.toast.success(this.isAr() ? 'مرحبًا بعودتك!' : 'Welcome back!');
      await this.loadAccountData();
    } catch (err: unknown) {
      let code = 'UNEXPECTED_ERROR';
      if (err instanceof HttpErrorResponse) {
        if (err.status === 0) code = 'NETWORK_ERROR';
        else if ((err.error as { code?: string } | null)?.code) code = (err.error as { code: string }).code;
        else if (err.status === 401) code = 'INVALID_CREDENTIALS';
        else if (err.status === 403) code = 'FORBIDDEN';
        else if (err.status === 429) code = 'ACCOUNT_LOCKED';
      }
      this.loginError.set(this.i18n.translateError(code));
    } finally {
      this.loggingIn.set(false);
    }
  }

  async loadAccountData(): Promise<void> {
    this.loadingAccount.set(true);
    try {
      const [prof, ordersPage] = await Promise.all([
        this.accountApi.getProfile().catch(() => null),
        this.accountApi.getMyOrders().catch(() => ({ items: [], totalElements: 0 })),
      ]);
      this.profile.set(prof);
      this.myOrders.set(ordersPage.items);
    } finally {
      this.loadingAccount.set(false);
    }
  }

  async onAddAddress(): Promise<void> {
    if (!this.addrRecipient().trim() || !this.addrPhone().trim() || !this.addrCity().trim() || !this.addrStreet().trim()) {
      this.toast.warning(this.i18n.t('errors.VALIDATION_FAILED'));
      return;
    }
    const updated = await this.accountApi.addAddress({
      label: this.addrLabel().trim() || 'المنزل',
      recipientName: this.addrRecipient().trim(),
      phone: this.addrPhone().trim(),
      city: this.addrCity().trim(),
      streetAddress: this.addrStreet().trim(),
      defaultAddress: true,
    });
    this.profile.set(updated);
    this.addrStreet.set('');
    this.toast.success(this.i18n.t('common.save'));
  }

  async onDeleteAddress(addressId: string): Promise<void> {
    const updated = await this.accountApi.deleteAddress(addressId);
    this.profile.set(updated);
    this.toast.success(this.i18n.t('common.delete'));
  }

  onCurrencyChange(event: Event): void {
    this.config.selectCurrency((event.target as HTMLSelectElement).value);
    this.toast.success(this.isAr() ? 'تم تحديث العملة المفضلة' : 'Preferred currency updated');
  }

  addWishlistItemToCart(item: StorefrontWishlistItemDto): void {
    if (!item.inStock) {
      return;
    }
    this.cart.addProduct(
      {
        id: item.productId,
        sku: item.sku,
        slug: item.slug,
        categoryId: 0,
        categorySlug: '',
        categoryName: '',
        name: item.name,
        shortDescription: null,
        description: null,
        specifications: null,
        originalPrice: item.originalPrice,
        promoPrice: item.promoPrice,
        effectivePrice: item.effectivePrice,
        currencyCode: item.currencyCode,
        onPromo: item.onPromo,
        inStock: item.inStock,
        stockQuantity: item.stockQuantity,
        primaryImageUrl: item.primaryImageUrl,
        flags: { bestDeal: false, adOne: false, featured: false, trending: false },
      },
      1
    );
    this.toast.success(
      this.isAr() ? `تمت إضافة "${item.name}" إلى السلة` : `Added "${item.name}" to cart`
    );
  }

  async removeWishlistItem(item: StorefrontWishlistItemDto): Promise<void> {
    await this.wishlist.remove(item.productId);
    this.toast.success(
      this.isAr() ? `تمت إزالة "${item.name}" من المفضلة` : `Removed "${item.name}" from wishlist`
    );
  }

  async downloadOrderInvoicePdf(ord: StorefrontOrderDto): Promise<void> {
    if (this.downloadingInvoiceId() === ord.id) return;
    this.downloadingInvoiceId.set(ord.id);
    try {
      await this.orderApi.downloadMyOrderInvoicePdf(ord.id, ord.orderNumber, this.i18n.locale());
      this.toast.success(
        this.isAr() ? `تم تحميل الفاتورة الضريبية ${ord.orderNumber}` : `Downloaded Tax Invoice ${ord.orderNumber}`
      );
    } catch {
      this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
    } finally {
      this.downloadingInvoiceId.set(null);
    }
  }

  async onLogout(): Promise<void> {
    await this.auth.logout();
    this.profile.set(null);
    this.myOrders.set([]);
  }
}