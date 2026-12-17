import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { ToastItem, ToastNotificationService } from './toast.service';

@Component({
  selector: 'ui-toast-container',
  templateUrl: './toast-container.component.html',
  styleUrl: './toast-container.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ToastContainerComponent {
  readonly toastService = inject(ToastNotificationService);
  readonly closeAriaLabel = input<string>('إغلاق الإشعار');

  onMouseEnter(toast: ToastItem): void {
    this.toastService.pause(toast.id);
  }

  onMouseLeave(toast: ToastItem): void {
    this.toastService.resume(toast.id);
  }

  onAction(toast: ToastItem): void {
    toast.action?.handler();
    this.toastService.dismiss(toast.id);
  }

  dismiss(id: string): void {
    this.toastService.dismiss(id);
  }
}