import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { StorefrontSupportPageComponent } from './support.page';

describe('StorefrontSupportPageComponent', () => {
  let httpMock: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [StorefrontSupportPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => { httpMock.verify(); });

  it('submits a new support ticket and displays returned ticket number', async () => {
    const navSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const fixture = TestBed.createComponent(StorefrontSupportPageComponent);
    const comp = fixture.componentInstance;

    comp.customerName.set('أحمد');
    comp.customerEmail.set('ahmed@store.eg');
    comp.subject.set('استفسار شحن');
    comp.message.set('متى يصل الطلب؟');

    const submitPromise = comp.onSubmitTicket();
    const req = httpMock.expectOne('http://localhost:8080/api/v1/support/tickets');
    expect(req.request.method).toBe('POST');
    req.flush({
      id: 't-1', ticketNumber: 'TKT-20261214-NEW001',
      trackingCode: 'aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee',
      customerName: 'أحمد', customerEmail: 'ahmed@store.eg', orderNumber: null,
      subject: 'استفسار شحن', message: 'متى يصل الطلب؟', status: 'OPEN', priority: 'NORMAL',
      replies: [], createdAt: '2026-12-14T00:00:00Z',
    });

    await submitPromise;
    expect(comp.trackedTicket()?.ticketNumber).toBe('TKT-20261214-NEW001');
    expect(navSpy).toHaveBeenCalledWith(['/support', 'aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee']);
  });
});