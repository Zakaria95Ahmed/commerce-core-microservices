import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthStateService } from './auth-state.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthStateService);
  const router = inject(Router);
  if (auth.isAuthenticated()) {
    return true;
  }
  return auth.ensureSessionRestored().then((restored) =>
    restored && auth.isAuthenticated() ? true : router.createUrlTree(['/login'])
  );
};

export function permissionGuard(requiredPermission: string): CanActivateFn {
  return () => {
    const auth = inject(AuthStateService);
    const router = inject(Router);
    if (auth.isAuthenticated()) {
      return auth.hasPermission(requiredPermission) ? true : router.createUrlTree(['/forbidden']);
    }
    return auth.ensureSessionRestored().then((restored) => {
      if (!restored || !auth.isAuthenticated()) {
        return router.createUrlTree(['/login']);
      }
      return auth.hasPermission(requiredPermission) ? true : router.createUrlTree(['/forbidden']);
    });
  };
}