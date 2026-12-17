import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { I18nService } from '@frontend/i18n';

export function localeRouteGuard(locale: 'ar' | 'en'): CanActivateFn {
  return () => {
    const i18n = inject(I18nService);
    if (i18n.locale() !== locale) {
      i18n.setLocale(locale);
    }
    return true;
  };
}