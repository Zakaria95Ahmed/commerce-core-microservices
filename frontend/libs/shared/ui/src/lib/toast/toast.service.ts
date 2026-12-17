import { Injectable, signal } from '@angular/core';

export type ToastType = 'success' | 'info' | 'warning' | 'error';

export interface ToastAction {
  readonly label: string;
  readonly handler: () => void;
}

export interface ToastItem {
  readonly id: string;
  readonly type: ToastType;
  readonly message: string;
  readonly role: 'status' | 'alert';
  readonly durationMs: number | null;
  readonly action?: ToastAction;
}

export interface ToastOptions {
  readonly durationMs?: number | null;
  readonly action?: ToastAction;
}

const DEFAULT_DURATIONS_MS: Record<ToastType, number | null> = {
  success: 4000,
  info: 5000,
  warning: 7000,
  error: 30000,
};

const MAX_VISIBLE_TOASTS = 3;

@Injectable({ providedIn: 'root' })
export class ToastNotificationService {
  private readonly _toasts = signal<readonly ToastItem[]>([]);
  private readonly timers = new Map<string, ReturnType<typeof setTimeout>>();
  private sequence = 0;

  readonly toasts = this._toasts.asReadonly();

  show(type: ToastType, message: string, options?: ToastOptions): string | null {
    const trimmed = message.trim();
    if (!trimmed) {
      return null;
    }

    // Prevent duplicate active toasts of same type + message
    const existing = this._toasts().find(
      (item) => item.type === type && item.message === trimmed
    );
    if (existing) {
      return existing.id;
    }

    const id = `toast-${++this.sequence}`;
    const durationMs =
      options?.durationMs !== undefined
        ? options.durationMs
        : DEFAULT_DURATIONS_MS[type];
    const role: 'status' | 'alert' =
      type === 'warning' || type === 'error' ? 'alert' : 'status';

    const toast: ToastItem = {
      id,
      type,
      message: trimmed,
      role,
      durationMs,
      action: options?.action,
    };

    this._toasts.update((current) => {
      const next = [...current, toast];
      if (next.length > MAX_VISIBLE_TOASTS) {
        const evicted = next.shift();
        if (evicted) {
          this.clearTimer(evicted.id);
        }
      }
      return next;
    });

    if (durationMs !== null && durationMs > 0) {
      this.scheduleDismiss(id, durationMs);
    }

    return id;
  }

  success(message: string, options?: ToastOptions): string | null {
    return this.show('success', message, options);
  }

  info(message: string, options?: ToastOptions): string | null {
    return this.show('info', message, options);
  }

  warning(message: string, options?: ToastOptions): string | null {
    return this.show('warning', message, options);
  }

  error(message: string, options?: ToastOptions): string | null {
    return this.show('error', message, options);
  }

  pause(id: string): void {
    this.clearTimer(id);
  }

  resume(id: string): void {
    const toast = this._toasts().find((item) => item.id === id);
    if (toast && toast.durationMs !== null && toast.durationMs > 0) {
      this.scheduleDismiss(id, toast.durationMs);
    }
  }

  dismiss(id: string): void {
    this.clearTimer(id);
    this._toasts.update((current) => current.filter((item) => item.id !== id));
  }

  clearAll(): void {
    for (const id of this.timers.keys()) {
      this.clearTimer(id);
    }
    this._toasts.set([]);
  }

  private scheduleDismiss(id: string, delayMs: number): void {
    this.clearTimer(id);
    const timer = setTimeout(() => this.dismiss(id), delayMs);
    this.timers.set(id, timer);
  }

  private clearTimer(id: string): void {
    const timer = this.timers.get(id);
    if (timer) {
      clearTimeout(timer);
      this.timers.delete(id);
    }
  }
}