import { Route } from '@angular/router';
import { localeRouteGuard } from './guards/locale-route.guard';
import { StorefrontShellLayoutComponent } from './layout/storefront-shell.layout';

const storefrontChildRoutes: Route[] = [
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => import('./pages/home/home.page').then((m) => m.StorefrontHomePageComponent),
  },
  {
    path: 'shop',
    loadComponent: () => import('./pages/shop/shop.page').then((m) => m.StorefrontShopPageComponent),
  },
  {
    path: 'products/:slug',
    loadComponent: () =>
      import('./pages/product-detail/product-detail.page').then((m) => m.StorefrontProductDetailPageComponent),
  },
  {
    path: 'cart',
    loadComponent: () => import('./pages/cart/cart.page').then((m) => m.StorefrontCartPageComponent),
  },
  {
    path: 'checkout',
    loadComponent: () =>
      import('./pages/checkout/checkout.page').then((m) => m.StorefrontCheckoutPageComponent),
  },
  {
    path: 'track',
    loadComponent: () =>
      import('./pages/track-order/track-order.page').then((m) => m.StorefrontTrackOrderPageComponent),
  },
  {
    path: 'track/:trackingCode',
    loadComponent: () =>
      import('./pages/track-order/track-order.page').then((m) => m.StorefrontTrackOrderPageComponent),
  },
  {
    path: 'support',
    loadComponent: () =>
      import('./pages/support/support.page').then((m) => m.StorefrontSupportPageComponent),
  },
  {
    path: 'support/:trackingCode',
    loadComponent: () =>
      import('./pages/support/support.page').then((m) => m.StorefrontSupportPageComponent),
  },
  {
    path: 'forgot-password',
    loadComponent: () =>
      import('./pages/forgot-password/forgot-password.page').then((m) => m.StorefrontForgotPasswordPageComponent),
  },
  {
    path: 'reset-password',
    loadComponent: () =>
      import('./pages/reset-password/reset-password.page').then((m) => m.StorefrontResetPasswordPageComponent),
  },
  {
    path: 'register',
    loadComponent: () =>
      import('./pages/register/register.page').then((m) => m.StorefrontRegisterPageComponent),
  },
  {
    path: 'account',
    loadComponent: () =>
      import('./pages/account/account.page').then((m) => m.StorefrontAccountPageComponent),
  },
  {
    path: '**',
    loadComponent: () =>
      import('./pages/not-found/not-found.page').then((m) => m.StorefrontNotFoundPageComponent),
  },
];

export const appRoutes: Route[] = [
  {
    path: 'ar',
    component: StorefrontShellLayoutComponent,
    canActivate: [localeRouteGuard('ar')],
    children: storefrontChildRoutes,
  },
  {
    path: 'en',
    component: StorefrontShellLayoutComponent,
    canActivate: [localeRouteGuard('en')],
    children: storefrontChildRoutes,
  },
  {
    path: '',
    component: StorefrontShellLayoutComponent,
    children: storefrontChildRoutes,
  },
];