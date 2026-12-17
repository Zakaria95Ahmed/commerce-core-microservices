import { Route } from '@angular/router';
import { authGuard, permissionGuard } from '@frontend/platform-auth';
import { AdminShellLayoutComponent } from './layout/admin-shell.layout';
import { AdminCurrenciesPageComponent } from './pages/currencies/currencies.page';
import { LoginPageComponent } from './pages/login/login.page';
import { AdminOrdersListPageComponent } from './pages/orders/orders-list.page';
import { AdminProductEditorPageComponent } from './pages/products/product-editor.page';
import { AdminProductFlagsPageComponent } from './pages/products/product-flags.page';
import { AdminProductsListPageComponent } from './pages/products/products-list.page';
import { AdminProductsTrashPageComponent } from './pages/products/products-trash.page';
import { AdminPromotionsPageComponent } from './pages/promotions/promotions.page';
import { AdminSettingsPageComponent } from './pages/settings/settings.page';

export const appRoutes: Route[] = [
  {
    path: 'login',
    component: LoginPageComponent,
  },
  {
    path: '',
    component: AdminShellLayoutComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'products' },
      { path: 'dashboard', pathMatch: 'full', redirectTo: 'products' },
      {
        path: 'products',
        component: AdminProductsListPageComponent,
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'products/new',
        component: AdminProductEditorPageComponent,
        canActivate: [permissionGuard('product:create')],
      },
      {
        path: 'products/:id/edit',
        component: AdminProductEditorPageComponent,
        canActivate: [permissionGuard('product:update')],
      },
      {
        path: 'products/flags',
        component: AdminProductFlagsPageComponent,
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'trash',
        component: AdminProductsTrashPageComponent,
        canActivate: [permissionGuard('product:read')],
      },
      {
        path: 'orders',
        component: AdminOrdersListPageComponent,
        canActivate: [permissionGuard('order:read')],
      },
      {
        path: 'promotions',
        component: AdminPromotionsPageComponent,
        canActivate: [permissionGuard('promotion:manage')],
      },
      {
        path: 'currencies',
        component: AdminCurrenciesPageComponent,
        canActivate: [permissionGuard('currency:manage')],
      },
      {
        path: 'settings',
        component: AdminSettingsPageComponent,
        canActivate: [permissionGuard('settings:manage')],
      },
    ],
  },
  { path: '**', redirectTo: 'products' },
];