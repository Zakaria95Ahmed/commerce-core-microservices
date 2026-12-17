import { Routes } from '@angular/router';

export const appRoutes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () =>
      import('@frontend/storefront-home').then(
        (module) => module.StorefrontHomeComponent,
      ),
  },
  {
    path: 'catalog',
    loadComponent: () =>
      import('@frontend/storefront-catalog').then(
        (module) => module.StorefrontCatalogComponent,
      ),
  },
  {
    path: '**',
    redirectTo: '',
  },
];