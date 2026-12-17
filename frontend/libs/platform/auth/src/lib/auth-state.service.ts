import { isPlatformBrowser } from '@angular/common';
import { HttpBackend, HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import { Observable, catchError, finalize, firstValueFrom, map, of, shareReplay, tap, throwError } from 'rxjs';

export interface AuthUserProfile {
  readonly id: string;
  readonly username: string;
  readonly email: string;
  readonly fullName: string;
  readonly preferredLocale: string;
  readonly roles: readonly string[];
  readonly permissions: readonly string[];
}

export interface AuthTokenResponse {
  readonly accessToken: string;
  readonly tokenType: string;
  readonly expiresInSeconds: number;
  readonly user: AuthUserProfile;
}

export interface RegisterPayload {
  readonly fullName: string;
  readonly username: string;
  readonly email: string;
  readonly password: string;
  readonly confirmPassword: string;
  readonly preferredLocale?: 'ar' | 'en';
}

function resolveAuthApiBaseUrl(): string {
  const cfg = (globalThis as { __ECOM_CONFIG__?: { apiBaseUrl?: string } }).__ECOM_CONFIG__;
  if (cfg && typeof cfg.apiBaseUrl === 'string') {
    return cfg.apiBaseUrl.replace(/\/+$/, '');
  }
  if (typeof window === 'undefined' || !window.location) {
    return 'http://localhost:8080';
  }
  const host = window.location.hostname;
  const port = window.location.port;
  const isLocalDev = (host === 'localhost' || host === '127.0.0.1')
    && window.location.protocol === 'http:'
    && (port === '4200' || port === '4300' || port === '3000' || port === '');
  return isLocalDev ? 'http://localhost:8080' : '';
}

const ADMIN_PERMISSIONS: readonly string[] = [
  'product:read',
  'order:read',
  'user:read',
  'inventory:read',
  'support:read',
  'settings:manage',
  'audit:read',
  'erp:manage',
  'promotion:manage',
  'currency:manage',
];

@Injectable({ providedIn: 'root' })
export class AuthStateService {
  private readonly http = inject(HttpClient);
  private readonly httpBackend = inject(HttpBackend, { optional: true });
  private readonly silentHttp = this.httpBackend ? new HttpClient(this.httpBackend) : this.http;
  private readonly platformId = inject(PLATFORM_ID);

  private readonly _accessToken = signal<string | null>(null);
  private readonly _user = signal<AuthUserProfile | null>(null);
  private readonly _loading = signal<boolean>(false);
  private inflightRefresh$: Observable<string | null> | null = null;
  private inflightRestore: Promise<boolean> | null = null;
  private sessionChecked = false;

  readonly accessToken = this._accessToken.asReadonly();
  readonly user = this._user.asReadonly();
  readonly loading = this._loading.asReadonly();
  readonly isAuthenticated = computed(() => this._accessToken() !== null && this._user() !== null);

  readonly isAdminStaff = computed(() => {
    const currentUser = this._user();
    if (!currentUser) {
      return false;
    }
    if (currentUser.roles.some((r) => r.toUpperCase() !== 'CUSTOMER')) {
      return true;
    }
    return ADMIN_PERMISSIONS.some((perm) => currentUser.permissions.includes(perm));
  });

  hasRole(roleCode: string): boolean {
    const currentUser = this._user();
    if (!currentUser || !roleCode) {
      return false;
    }
    return currentUser.roles.includes(roleCode);
  }

  hasPermission(permissionCode: string): boolean {
    const currentUser = this._user();
    if (!currentUser || !permissionCode) {
      return false;
    }
    return currentUser.permissions.includes(permissionCode);
  }

  ensureSessionRestored(apiBaseUrl = resolveAuthApiBaseUrl()): Promise<boolean> {
    if (this.isAuthenticated()) {
      this.sessionChecked = true;
      return Promise.resolve(true);
    }
    if (!isPlatformBrowser(this.platformId) || this.sessionChecked) {
      return Promise.resolve(false);
    }
    if (this.inflightRestore) {
      return this.inflightRestore;
    }

    this.inflightRestore = firstValueFrom(
      this.refreshToken(apiBaseUrl).pipe(
        map((token) => Boolean(token)),
        catchError(() => of(false))
      )
    ).finally(() => {
      this.sessionChecked = true;
      this.inflightRestore = null;
    });

    return this.inflightRestore;
  }

  async register(payload: RegisterPayload, apiBaseUrl = resolveAuthApiBaseUrl()): Promise<AuthUserProfile> {
    this._loading.set(true);
    try {
      const res = await firstValueFrom(
        this.http.post<AuthTokenResponse>(
          `${apiBaseUrl}/api/v1/auth/register`,
          {
            fullName: payload.fullName.trim(),
            username: payload.username.trim(),
            email: payload.email.trim(),
            password: payload.password,
            confirmPassword: payload.confirmPassword,
            preferredLocale: payload.preferredLocale ?? 'ar',
          },
          { withCredentials: true }
        )
      );
      this._accessToken.set(res.accessToken);
      this._user.set(res.user);
      this.sessionChecked = true;
      return res.user;
    } finally {
      this._loading.set(false);
    }
  }

  async login(identifier: string, password: string, apiBaseUrl = resolveAuthApiBaseUrl()): Promise<AuthUserProfile> {
    this._loading.set(true);
    try {
      const res = await firstValueFrom(
        this.http.post<AuthTokenResponse>(
          `${apiBaseUrl}/api/v1/auth/login`,
          { identifier: identifier.trim(), password },
          { withCredentials: true }
        )
      );
      this._accessToken.set(res.accessToken);
      this._user.set(res.user);
      this.sessionChecked = true;
      return res.user;
    } finally {
      this._loading.set(false);
    }
  }

  refreshToken(apiBaseUrl = resolveAuthApiBaseUrl()): Observable<string | null> {
    if (this.inflightRefresh$) {
      return this.inflightRefresh$;
    }

    const headers = new HttpHeaders({ 'X-Requested-With': 'XMLHttpRequest' });
    this.inflightRefresh$ = this.silentHttp
      .post<AuthTokenResponse>(`${apiBaseUrl}/api/v1/auth/refresh`, {}, { headers, withCredentials: true })
      .pipe(
        tap((res) => {
          this._accessToken.set(res.accessToken);
          this._user.set(res.user);
          this.sessionChecked = true;
        }),
        map((res) => res.accessToken),
        catchError((err: unknown) => {
          this.clearSession();
          return throwError(() => err);
        }),
        finalize(() => {
          this.inflightRefresh$ = null;
        }),
        shareReplay(1)
      );

    return this.inflightRefresh$;
  }

  async logout(apiBaseUrl = resolveAuthApiBaseUrl()): Promise<void> {
    const headers = new HttpHeaders({ 'X-Requested-With': 'XMLHttpRequest' });
    try {
      await firstValueFrom(
        this.silentHttp.post<void>(`${apiBaseUrl}/api/v1/auth/logout`, {}, { headers, withCredentials: true }).pipe(
          catchError(() => of(undefined))
        )
      );
    } finally {
      this.sessionChecked = true;
      this.clearSession();
    }
  }

  async forgotPassword(email: string, apiBaseUrl = resolveAuthApiBaseUrl()): Promise<{ status: string; message: string }> {
    return firstValueFrom(
      this.http.post<{ status: string; message: string }>(
        `${apiBaseUrl}/api/v1/auth/forgot-password`,
        { email: email.trim() }
      )
    );
  }

  async resetPassword(
    payload: { token: string; newPassword: string; confirmPassword: string },
    apiBaseUrl = resolveAuthApiBaseUrl()
  ): Promise<{ status: string; message: string }> {
    return firstValueFrom(
      this.http.post<{ status: string; message: string }>(
        `${apiBaseUrl}/api/v1/auth/reset-password`,
        {
          token: payload.token.trim(),
          newPassword: payload.newPassword,
          confirmPassword: payload.confirmPassword,
        }
      )
    );
  }

  clearSession(): void {
    this._accessToken.set(null);
    this._user.set(null);
  }
}