import { HttpErrorResponse, HttpHandlerFn, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthStateService } from './auth-state.service';

function attachBearer(req: HttpRequest<unknown>, token: string): HttpRequest<unknown> {
  return req.clone({
    setHeaders: { Authorization: `Bearer ${token}` },
  });
}

export const authTokenInterceptor: HttpInterceptorFn = (req: HttpRequest<unknown>, next: HttpHandlerFn) => {
  const auth = inject(AuthStateService);
  const isAuthEndpoint = req.url.includes('/api/v1/auth/login') || req.url.includes('/api/v1/auth/register') || req.url.includes('/api/v1/auth/forgot-password') || req.url.includes('/api/v1/auth/reset-password') || req.url.includes('/api/v1/auth/refresh');

  const token = auth.accessToken();
  const outboundReq = token && !isAuthEndpoint ? attachBearer(req, token) : req;

  return next(outboundReq).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401 && !isAuthEndpoint) {
        return auth.refreshToken().pipe(
          switchMap((freshToken) => {
            if (!freshToken) {
              return throwError(() => error);
            }
            return next(attachBearer(req, freshToken));
          }),
          catchError(() => throwError(() => error))
        );
      }
      return throwError(() => error);
    })
  );
};