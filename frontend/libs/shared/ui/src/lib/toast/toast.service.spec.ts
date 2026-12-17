import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ToastNotificationService } from './toast.service';

describe('ToastNotificationService', () => {
  let service: ToastNotificationService;

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({});
    service = TestBed.inject(ToastNotificationService);
  });

  afterEach(() => {
    service.clearAll();
    vi.useRealTimers();
  });

  it('enforces max 3 visible toasts and prevents duplicates', () => {
    service.success('تم حفظ المنتج');
    service.success('تم حفظ المنتج'); // duplicate ignored
    service.info('جارٍ تجهيز التصدير');
    service.warning('تحذير تغيير السعر');
    service.error('فشل الاتصال بالخادم');

    const active = service.toasts();
    expect(active).toHaveLength(3);
    expect(active[0].type).toBe('info');
    expect(active[2].type).toBe('error');
    expect(active[2].role).toBe('alert');
    expect(active[2].durationMs).toBe(30000);
  });

  it('auto-dismisses success toast after 4s and keeps error toast persistent', () => {
    service.success('تمت الإضافة للسلة');
    service.error('خطأ حرج');

    vi.advanceTimersByTime(4000);

    expect(service.toasts()).toHaveLength(1);
    expect(service.toasts()[0].type).toBe('error');
  });
});