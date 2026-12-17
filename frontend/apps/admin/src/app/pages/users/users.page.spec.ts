import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { AdminUsersPageComponent } from './users.page';

describe('AdminUsersPageComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminUsersPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => { httpMock.verify(); });

  it('loads users and roles and toggles user status', async () => {
    const fixture = TestBed.createComponent(AdminUsersPageComponent);
    fixture.detectChanges();

    const mockUser = {
      id: 'u-2', username: 'customer', email: 'customer@store.eg', fullName: 'عميل تجريبي',
      preferredLocale: 'ar', active: true, locked: false, roles: ['CUSTOMER'],
      createdAt: '2026-12-14T00:00:00Z', updatedAt: '2026-12-14T00:00:00Z',
    };
    httpMock.expectOne('http://localhost:8080/api/v1/admin/users').flush([mockUser]);
    httpMock.expectOne('http://localhost:8080/api/v1/admin/roles').flush([
      { id: 7, code: 'CUSTOMER', nameAr: 'عميل', nameEn: 'Customer', permissions: ['customer:self'] },
    ]);

    await new Promise((resolve) => setTimeout(resolve, 0));
    fixture.detectChanges();

    const comp = fixture.componentInstance;
    expect(comp.users()).toHaveLength(1);

    const togglePromise = comp.toggleActive(mockUser);
    const patchReq = httpMock.expectOne('http://localhost:8080/api/v1/admin/users/u-2/status');
    expect(patchReq.request.method).toBe('PATCH');
    patchReq.flush({ ...mockUser, active: false });

    await togglePromise;
    expect(comp.users()[0].active).toBe(false);
  });
});