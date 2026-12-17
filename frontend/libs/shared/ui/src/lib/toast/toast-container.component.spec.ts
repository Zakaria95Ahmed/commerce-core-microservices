import { TestBed } from '@angular/core/testing';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { ToastContainerComponent } from './toast-container.component';
import { ToastNotificationService } from './toast.service';

describe('ToastContainerComponent', () => {
  afterEach(() => {
    TestBed.inject(ToastNotificationService).clearAll();
  });

  it('renders active toasts with proper ARIA roles and executes action button', async () => {
    await TestBed.configureTestingModule({
      imports: [ToastContainerComponent],
    }).compileComponents();

    const service = TestBed.inject(ToastNotificationService);
    const undoSpy = vi.fn();
    service.success('تم نقل المنتج إلى المحذوفات', {
      action: { label: 'تراجع', handler: undoSpy },
    });
    service.error('تعذر الاتصال بالخادم');

    const fixture = TestBed.createComponent(ToastContainerComponent);
    fixture.detectChanges();

    const cards = fixture.nativeElement.querySelectorAll('.toast-card') as NodeListOf<HTMLElement>;
    expect(cards.length).toBe(2);
    expect(cards[0].getAttribute('role')).toBe('status');
    expect(cards[1].getAttribute('role')).toBe('alert');

    const actionBtn = cards[0].querySelector('.toast-action-btn') as HTMLButtonElement;
    actionBtn.click();
    fixture.detectChanges();

    expect(undoSpy).toHaveBeenCalledTimes(1);
    expect(service.toasts()).toHaveLength(1);
  });
});