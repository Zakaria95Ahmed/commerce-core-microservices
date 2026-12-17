import {
  HttpClient,
  HttpEventType,
  HttpResponse,
  HttpXhrBackend,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import { firstValueFrom, of, toArray } from 'rxjs';
import { afterEach, describe, expect, it } from 'vitest';
import {
  errorToastInterceptor,
  idempotencyInterceptor,
  languageInterceptor,
} from './http.interceptors';
import {
  MediaUploadService,
  MediaUploadValidationError,
} from './media-upload.service';

describe('Platform HTTP Interceptors', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let i18n: I18nService;
  let toast: ToastNotificationService;

  function setup(): void {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(
          withInterceptors([
            languageInterceptor,
            idempotencyInterceptor,
            errorToastInterceptor,
          ])
        ),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    i18n = TestBed.inject(I18nService);
    toast = TestBed.inject(ToastNotificationService);
  }

  afterEach(() => {
    httpMock?.verify();
    toast?.clearAll();
  });

  it('attaches Accept-Language and Idempotency-Key on order POST requests', () => {
    setup();
    i18n.setLocale('ar');

    http.post('/api/v1/orders', { items: [] }).subscribe();

    const req = httpMock.expectOne('/api/v1/orders');
    expect(req.request.headers.get('Accept-Language')).toBe('ar');
    expect(req.request.headers.get('Idempotency-Key')).toBeTruthy();
    req.flush({ id: 'ord-1' });
  });

  it('maps backend 409 PRODUCT_FLAG_LIMIT_REACHED to translated warning toast', () => {
    setup();
    i18n.setLocale('ar');

    http.patch('/api/v1/products/1/flags', { bestDeal: true }).subscribe({
      error: () => {
        // expected
      },
    });

    const req = httpMock.expectOne('/api/v1/products/1/flags');
    req.flush(
      { code: 'PRODUCT_FLAG_LIMIT_REACHED' },
      { status: 409, statusText: 'Conflict' }
    );

    expect(toast.toasts()).toHaveLength(1);
    expect(toast.toasts()[0].type).toBe('warning');
    expect(toast.toasts()[0].message).toContain('للحد الأقصى');
  });
});

describe('MediaUploadService (Gate 6 — XHR Progress & Security)', () => {
  it('emits per-file XHR upload progress events from 0% to 100% and completes', async () => {
    const fakeXhrBackend = {
      handle: () =>
        of(
          { type: HttpEventType.UploadProgress, loaded: 50, total: 100 },
          { type: HttpEventType.UploadProgress, loaded: 100, total: 100 },
          new HttpResponse({ status: 201, body: { mediaId: 'img-101' } })
        ),
    };

    TestBed.configureTestingModule({
      providers: [{ provide: HttpXhrBackend, useValue: fakeXhrBackend }],
    });

    const service = TestBed.inject(MediaUploadService);
    const file = new File(['dummy-image-bytes'], 'watch.webp', {
      type: 'image/webp',
    });

    const events = await firstValueFrom(
      service.uploadFile<{ mediaId: string }>('/api/v1/media', file).pipe(toArray())
    );

    expect(events).toEqual([
      { status: 'progress', percent: 50 },
      { status: 'progress', percent: 100 },
      { status: 'done', body: { mediaId: 'img-101' } },
    ]);
  });

  it('rejects SVG uploads per security policy', () => {
    TestBed.configureTestingModule({
      providers: [{ provide: HttpXhrBackend, useValue: { handle: () => of() } }],
    });
    const service = TestBed.inject(MediaUploadService);
    const svgFile = new File(['<svg></svg>'], 'evil.svg', {
      type: 'image/svg+xml',
    });

    expect(() => service.validateFile(svgFile)).toThrow(
      MediaUploadValidationError
    );
  });
});