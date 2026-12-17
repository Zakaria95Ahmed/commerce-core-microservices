import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { AdminNotificationSseService } from '../services/admin-notification-sse.service';

@Component({
  selector: 'admin-notification-bell',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:click)': 'onDocumentClick($event)',
    '(document:keydown.escape)': 'closeMenu()',
  },
  template: `
    @if (canViewNotifications()) {
      <div #bellContainer class="relative">
        <button
          type="button"
          class="relative w-9 h-9 rounded-full bg-[var(--color-surface)] border border-[var(--color-border)] flex items-center justify-center text-[var(--color-text)] hover:border-[#5254e8] hover:text-[#5254e8] transition-colors cursor-pointer"
          [attr.aria-label]="isAr() ? 'الإشعارات الحية' : 'Live Notifications'"
          [attr.aria-expanded]="open()"
          [title]="sse.connected() ? (isAr() ? 'بث الإشعارات متصل' : 'Live notifications connected') : (isAr() ? 'الإشعارات' : 'Notifications')"
          (click)="toggleMenu()"
        >
          <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9" />
            <path d="M10.3 21a1.94 1.94 0 0 0 3.4 0" />
          </svg>

          <!-- Live SSE Connected Indicator Dot -->
          @if (sse.connected() && !sse.hasUnread()) {
            <span class="absolute top-1 end-1 w-2 h-2 rounded-full bg-emerald-500 ring-2 ring-[var(--color-card)]"></span>
          }

          <!-- Unread Badge -->
          @if (sse.hasUnread()) {
            <span class="absolute -top-1 -end-1 min-w-4.5 h-4.5 px-1 rounded-full bg-[#fe696a] text-white text-[10px] font-bold inline-flex items-center justify-center numeric-isolate">
              {{ sse.unreadCount() > 9 ? '9+' : sse.unreadCount() }}
            </span>
          }
        </button>

        @if (open()) {
          <div class="absolute top-full end-0 mt-2 w-80 sm:w-96 rounded-2xl border border-[var(--color-border)] bg-[var(--color-card)] shadow-xl z-50 overflow-hidden text-start">
            <div class="px-4 py-3 border-b border-[var(--color-border)] flex items-center justify-between gap-2 bg-[var(--color-surface)]/70">
              <div class="flex items-center gap-2">
                <span class="text-xs font-extrabold text-[var(--color-text)]">
                  {{ isAr() ? 'الإشعارات الحية' : 'Live Notifications' }}
                </span>
                <span
                  class="px-2 py-0.5 rounded-full text-[10px] font-bold"
                  [class.bg-emerald-600/15]="sse.connected()"
                  [class.text-emerald-700]="sse.connected()"
                  [class.dark:text-emerald-300]="sse.connected()"
                  [class.bg-slate-500/15]="!sse.connected()"
                  [class.text-slate-600]="!sse.connected()"
                >
                  {{ sse.connected() ? (isAr() ? 'متصل (SSE)' : 'Live SSE') : (isAr() ? 'سجل' : 'Log') }}
                </span>
              </div>

              @if (sse.hasUnread()) {
                <button
                  type="button"
                  class="text-[11px] font-bold text-[#5254e8] hover:underline cursor-pointer"
                  (click)="sse.markAllRead()"
                >
                  {{ isAr() ? 'تحديد كمقروء' : 'Mark read' }}
                </button>
              }
            </div>

            <div class="max-h-80 overflow-y-auto divide-y divide-[var(--color-border)]">
              @if (sse.loading() && sse.notifications().length === 0) {
                <p class="p-6 text-center text-xs text-[var(--color-text-muted)]">{{ i18n.t('common.loading') }}</p>
              } @else if (sse.notifications().length === 0) {
                <p class="p-6 text-center text-xs text-[var(--color-text-muted)]">
                  {{ isAr() ? 'لا توجد إشعارات حديثة.' : 'No recent notifications.' }}
                </p>
              } @else {
                @for (item of sse.notifications().slice(0, 10); track item.id) {
                  <div class="px-4 py-3 hover:bg-[var(--color-surface)]/60 space-y-1">
                    <div class="flex items-center justify-between gap-2">
                      <p class="text-xs font-bold text-[var(--color-text)] truncate">{{ item.subject }}</p>
                      <span class="px-1.5 py-0.5 rounded bg-[var(--color-surface)] border border-[var(--color-border)] text-[9px] font-mono shrink-0">
                        {{ item.channel }}
                      </span>
                    </div>
                    <p class="text-[11px] text-[var(--color-text-muted)] line-clamp-2">{{ item.body }}</p>
                    <p class="text-[10px] text-[var(--color-text-muted)] numeric-isolate">{{ i18n.formatDate(item.createdAt) }}</p>
                  </div>
                }
              }
            </div>

            <div class="px-4 py-2.5 border-t border-[var(--color-border)] bg-[var(--color-surface)]/50 text-center">
              <a
                routerLink="/notifications"
                class="text-xs font-bold text-[#5254e8] hover:underline"
                (click)="closeMenu()"
              >
                {{ isAr() ? 'عرض سجل الإشعارات الكامل ↗' : 'View Full Notifications Log ↗' }}
              </a>
            </div>
          </div>
        }
      </div>
    }
  `,
})
export class AdminNotificationBellComponent implements OnInit, OnDestroy {
  readonly i18n = inject(I18nService);
  readonly sse = inject(AdminNotificationSseService);
  private readonly auth = inject(AuthStateService);

  readonly bellContainer = viewChild<ElementRef<HTMLElement>>('bellContainer');
  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly canViewNotifications = computed(
    () => this.auth.hasPermission('order:read') || this.auth.hasPermission('audit:read')
  );
  readonly open = signal<boolean>(false);

  ngOnInit(): void {
    void this.sse.start();
  }

  ngOnDestroy(): void {
    this.sse.stop();
  }

  toggleMenu(): void {
    const next = !this.open();
    this.open.set(next);
    if (next) {
      this.sse.markAllRead();
    }
  }

  closeMenu(): void {
    this.open.set(false);
  }

  onDocumentClick(event: MouseEvent): void {
    if (!this.open()) return;
    const el = this.bellContainer()?.nativeElement;
    if (el && event.target instanceof Node && !el.contains(event.target)) {
      this.open.set(false);
    }
  }
}