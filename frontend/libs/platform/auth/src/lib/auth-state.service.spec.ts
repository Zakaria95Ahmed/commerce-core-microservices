import {
  HttpClient,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AuthStateService, AuthTokenResponse } from './auth-state.service';
import { authTokenInterceptor } from './auth.interceptor';

const MOCK_AUTH_RESPONSE: AuthTokenResponse = {
  accessToken: 'jwt-access-token-1',
  tokenType: 'Bearer',
  expiresInSeconds: 900,
  user: {
    id: '11111111-1111-1111-1111-111111111111',
    username: 'superadmin',
    email: 'admin@store.eg',
    fullName: 'المدير العام',
    preferredLocale: 'ar',
    roles: ['SUPER_ADMIN'],
    permissions: ['product:read', 'product:create', 'product:delete:hard'],
  },
};

describe('AuthStateService & authTokenInterceptor', () => {
  let auth: AuthStateService;
  let http: HttpClient;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authTokenInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    auth = TestBed.inject(AuthStateService);
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    auth.clearSession();
    localStorage.clear();
  });

  it('fails closed on roles/permissions before login and keeps access token in memory only', async () => {
    expect(auth.isAuthenticated()).toBe(false);
    expect(auth.hasRole('SUPER_ADMIN')).toBe(false);
    expect(auth.hasPermission('product:read')).toBe(false);

    const loginPromise = auth.login('superadmin', 'Admin@12345');
    const req = httpMock.expectOne('http://localhost:8080/api/v1/auth/login');
    expect(req.request.method).toBe('POST');
    expect(req.request.withCredentials).toBe(true);
    req.flush(MOCK_AUTH_RESPONSE);

    const profile = await loginPromise;
    expect(profile.username).toBe('superadmin');
    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.accessToken()).toBe('jwt-access-token-1');
    expect(auth.hasRole('SUPER_ADMIN')).toBe(true);
    expect(auth.hasPermission('product:delete:hard')).toBe(true);
    expect(auth.hasPermission('unknown:perm')).toBe(false);
    expect(localStorage.length).toBe(0);
  });

  it('attaches Bearer token and rotates transparently via CSRF-protected refresh on 401', async () => {
    const loginPromise = auth.login('superadmin', 'Admin@12345');
    httpMock.expectOne('http://localhost:8080/api/v1/auth/login').flush(MOCK_AUTH_RESPONSE);
    await loginPromise;

    let responseData: { ok: boolean } | undefined;
    http.get<{ ok: boolean }>('http://localhost:8080/api/v1/products').subscribe((data) => {
      responseData = data;
    });

    const firstAttempt = httpMock.expectOne('http://localhost:8080/api/v1/products');
    expect(firstAttempt.request.headers.get('Authorization')).toBe('Bearer jwt-access-token-1');
    firstAttempt.flush({ code: 'SESSION_EXPIRED' }, { status: 401, statusText: 'Unauthorized' });

    const refreshReq = httpMock.expectOne('http://localhost:8080/api/v1/auth/refresh');
    expect(refreshReq.request.headers.get('X-Requested-With')).toBe('XMLHttpRequest');
    expect(refreshReq.request.withCredentials).toBe(true);
    refreshReq.flush({
      ...MOCK_AUTH_RESPONSE,
      accessToken: 'jwt-access-token-2',
    });

    const retryAttempt = httpMock.expectOne('http://localhost:8080/api/v1/products');
    expect(retryAttempt.request.headers.get('Authorization')).toBe('Bearer jwt-access-token-2');
    retryAttempt.flush({ ok: true });

    expect(responseData).toEqual({ ok: true });
    expect(auth.accessToken()).toBe('jwt-access-token-2');
  });

  it('clears in-memory session on logout with CSRF header', async () => {
    const loginPromise = auth.login('superadmin', 'Admin@12345');
    httpMock.expectOne('http://localhost:8080/api/v1/auth/login').flush(MOCK_AUTH_RESPONSE);
    await loginPromise;

    const logoutPromise = auth.logout();
    const logoutReq = httpMock.expectOne('http://localhost:8080/api/v1/auth/logout');
    expect(logoutReq.request.headers.get('X-Requested-With')).toBe('XMLHttpRequest');
    expect(logoutReq.request.withCredentials).toBe(true);
    logoutReq.flush(null, { status: 204, statusText: 'No Content' });

    await logoutPromise;
    expect(auth.isAuthenticated()).toBe(false);
    expect(auth.accessToken()).toBeNull();
  });
});