import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import { catchError, throwError } from 'rxjs';

const IDEMPOTENT_URL_PATTERNS = [
  /\/api\/v1\/orders\b/i,
  /\/api\/v1\/checkout\b/i,
  /\/api\/v1\/payments\b/i,
  /\/api\/v1\/inventory\/reservations\b/i,
];

function generateIdempotencyKey(): string {
  if (
    typeof crypto !== 'undefined' &&
    typeof crypto.randomUUID === 'function'
  ) {
    return crypto.randomUUID();
  }
  return `idem-${Date.now()}-${Math.random().toString(36).slice(2, 12)}`;
}

function extractProblemErrorCode(error: HttpErrorResponse): string {
  if (error.status === 0) {
    return 'NETWORK_ERROR';
  }
  if (typeof error.error === 'object' && error.error !== null) {
    const body = error.error as Record<string, unknown>;
    const serverCode = body['code'];
    if (typeof serverCode === 'string' && serverCode.trim().length > 0) {
      return serverCode.trim();
    }
  }
  if (error.status === 401) {
    return 'SESSION_EXPIRED';
  }
  if (error.status === 403) {
    return 'FORBIDDEN';
  }
  return 'UNEXPECTED_ERROR';
}

export const languageInterceptor: HttpInterceptorFn = (req, next) => {
  const i18n = inject(I18nService);
  if (req.headers.has('Accept-Language')) {
    return next(req);
  }
  return next(
    req.clone({
      setHeaders: {
        'Accept-Language': i18n.locale(),
      },
    })
  );
};

export const idempotencyInterceptor: HttpInterceptorFn = (req, next) => {
  const isMutating =
    req.method === 'POST' || req.method === 'PUT' || req.method === 'PATCH';
  const requiresKey = IDEMPOTENT_URL_PATTERNS.some((pattern) =>
    pattern.test(req.url)
  );

  if (!isMutating || !requiresKey || req.headers.has('Idempotency-Key')) {
    return next(req);
  }

  return next(
    req.clone({
      setHeaders: {
        'Idempotency-Key': generateIdempotencyKey(),
      },
    })
  );
};

export const errorToastInterceptor: HttpInterceptorFn = (req, next) => {
  const i18n = inject(I18nService);
  const toast = inject(ToastNotificationService);

  return next(req).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse) {
        const code = extractProblemErrorCode(error);
        const translated = i18n.translateError(code);
        if (error.status === 409 || error.status === 401) {
          toast.warning(translated);
        } else {
          toast.error(translated);
        }
      }
      return throwError(() => error);
    })
  );
};