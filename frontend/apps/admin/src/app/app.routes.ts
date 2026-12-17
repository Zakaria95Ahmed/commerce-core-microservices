import { Route } from '@angular/router';
import { authGuard, permissionGuard } from '@frontend/platform-auth';
import { AdminShellLayoutComponent } from './layout/admin-shell.layout';
import { LoginPageComponent } from './pages/login/login.page';

export const appRoutes: Route[] = [
  { path: 'login', component: LoginPageComponent },
  {
    path: 'forgot-password',
    loadComponent: () => import('./pages/forgot-password/forgot-password.page').then((m) => m.AdminForgotPasswordPageComponent),
  },
  {
    path: 'reset-password',
    loadComponent: () => import('./pages/reset-password/reset-password.page').then((m) => m.AdminResetPasswordPageComponent),
  },
  {
    path: 'forbidden',
    loadComponent: () => import('./pages/forbidden/forbidden.page').then((m) => m.AdminForbiddenPageComponent),
  },
  {
    path: 'register',
    loadComponent: () => import('./pages/register/register.page').then((m) => m.AdminRegisterPageComponent),
  },
  {
    path: '',
    component: AdminShellLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'promo-pricing' },
      {
        path: 'dashboard',
        loadComponent: () => import('./pages/dashboard/dashboard.page').then((m) => m.AdminDashboardPageComponent),
        canActivate: [permissionGuard('order:read')],
      },
      {
        path: 'promo-pricing',
        loadComponent: () =>
          import('./pages/promo-pricing/promo-pricing-list.page').then((m) => m.AdminPromoPricingListPageComponent),
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'promo-pricing/:id',
        loadComponent: () =>
          import('./pages/promo-pricing/promo-pricing-edit.page').then((m) => m.AdminPromoPricingEditPageComponent),
        canActivate: [permissionGuard('product:update')],
      },
      {
        path: 'products',
        loadComponent: () =>
          import('./pages/products/products-list.page').then((m) => m.AdminProductsListPageComponent),
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'products/new',
        loadComponent: () =>
          import('./pages/products/product-editor.page').then((m) => m.AdminProductEditorPageComponent),
        canActivate: [permissionGuard('product:create')],
      },
      {
        path: 'products/:id/edit',
        loadComponent: () =>
          import('./pages/products/product-editor.page').then((m) => m.AdminProductEditorPageComponent),
        canActivate: [permissionGuard('product:update')],
      },
      {
        path: 'reviews',
        loadComponent: () => import('./pages/reviews/reviews.page').then((m) => m.AdminReviewsPageComponent),
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'products/flags',
        loadComponent: () =>
          import('./pages/products/product-flags.page').then((m) => m.AdminProductFlagsPageComponent),
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'trash',
        loadComponent: () =>
          import('./pages/products/products-trash.page').then((m) => m.AdminProductsTrashPageComponent),
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'categories',
        loadComponent: () =>
          import('./pages/categories/categories.page').then((m) => m.AdminCategoriesPageComponent),
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'categories/new',
        loadComponent: () =>
          import('./pages/categories/category-editor.page').then((m) => m.AdminCategoryEditorPageComponent),
        canActivate: [permissionGuard('product:create')],
      },
      {
        path: 'categories/:id/edit',
        loadComponent: () =>
          import('./pages/categories/category-editor.page').then((m) => m.AdminCategoryEditorPageComponent),
        canActivate: [permissionGuard('product:update')],
      },
      {
        path: 'categories/trash',
        loadComponent: () =>
          import('./pages/categories/categories-trash.page').then((m) => m.AdminCategoriesTrashPageComponent),
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'brands',
        loadComponent: () =>
          import('./pages/brands/brands.page').then((m) => m.AdminBrandsPageComponent),
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'brands/new',
        loadComponent: () =>
          import('./pages/brands/brand-editor.page').then((m) => m.AdminBrandEditorPageComponent),
        canActivate: [permissionGuard('product:create')],
      },
      {
        path: 'brands/:id/edit',
        loadComponent: () =>
          import('./pages/brands/brand-editor.page').then((m) => m.AdminBrandEditorPageComponent),
        canActivate: [permissionGuard('product:update')],
      },
      {
        path: 'brands/trash',
        loadComponent: () =>
          import('./pages/brands/brands-trash.page').then((m) => m.AdminBrandsTrashPageComponent),
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'orders',
        loadComponent: () => import('./pages/orders/orders-list.page').then((m) => m.AdminOrdersListPageComponent),
        canActivate: [permissionGuard('order:read')],
      },
      {
        path: 'orders/new',
        loadComponent: () => import('./pages/orders/order-editor.page').then((m) => m.AdminOrderEditorPageComponent),
        canActivate: [permissionGuard('order:status:update')],
      },
      {
        path: 'orders/trash',
        loadComponent: () => import('./pages/orders/orders-trash.page').then((m) => m.AdminOrdersTrashPageComponent),
        canActivate: [permissionGuard('order:read')],
      },
      {
        path: 'shipping',
        loadComponent: () => import('./pages/shipping/shipping.page').then((m) => m.AdminShippingPageComponent),
        canActivate: [permissionGuard('order:read')],
      },
      {
        path: 'payments',
        loadComponent: () => import('./pages/payments/payments.page').then((m) => m.AdminPaymentsPageComponent),
        canActivate: [permissionGuard('order:read')],
      },
      {
        path: 'customers',
        loadComponent: () => import('./pages/customers/customers.page').then((m) => m.AdminCustomersPageComponent),
        canActivate: [permissionGuard('crm:read')],
      },
      {
        path: 'inventory',
        loadComponent: () => import('./pages/inventory/inventory.page').then((m) => m.AdminInventoryPageComponent),
        canActivate: [permissionGuard('inventory:read')],
      },
      {
        path: 'erp',
        loadComponent: () => import('./pages/erp/erp.page').then((m) => m.AdminErpPageComponent),
        canActivate: [permissionGuard('erp:manage')],
      },
      {
        path: 'notifications',
        loadComponent: () =>
          import('./pages/notifications/notifications.page').then((m) => m.AdminNotificationsPageComponent),
        canActivate: [permissionGuard('order:read')],
      },
      {
        path: 'support',
        loadComponent: () => import('./pages/support/support.page').then((m) => m.AdminSupportPageComponent),
        canActivate: [permissionGuard('support:read')],
      },
      {
        path: 'promotions',
        loadComponent: () => import('./pages/promotions/promotions.page').then((m) => m.AdminPromotionsPageComponent),
        canActivate: [permissionGuard('promotion:manage')],
      },
      {
        path: 'currencies',
        loadComponent: () => import('./pages/currencies/currencies.page').then((m) => m.AdminCurrenciesPageComponent),
        canActivate: [permissionGuard('currency:manage')],
      },
      {
        path: 'settings',
        loadComponent: () => import('./pages/settings/settings.page').then((m) => m.AdminSettingsPageComponent),
        canActivate: [permissionGuard('settings:manage')],
      },
      {
        path: 'users',
        loadComponent: () => import('./pages/users/users.page').then((m) => m.AdminUsersPageComponent),
        canActivate: [permissionGuard('user:read')],
      },
      {
        path: 'audit',
        loadComponent: () => import('./pages/audit/audit.page').then((m) => m.AdminAuditPageComponent),
        canActivate: [permissionGuard('audit:read')],
      },
    ],
  },
  {
    path: '**',
    loadComponent: () =>
      import('./pages/not-found/not-found.page').then((m) => m.AdminNotFoundPageComponent),
  },
];