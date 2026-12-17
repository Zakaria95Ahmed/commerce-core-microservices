import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';

@Component({
  selector: 'ui-theme-toggle-switch',
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [`
    .cz-theme-switch {
      position: relative;
      display: inline-flex;
      align-items: center;
      width: 60px;
      height: 30px;
      padding: 3px;
      border-radius: 9999px;
      border: 2px solid #cbd5e1;
      background: linear-gradient(135deg, #38bdf8 0%, #60a5fa 55%, #93c5fd 100%);
      box-shadow: inset 0 2px 5px rgba(15, 23, 42, 0.2), 0 1px 3px rgba(15, 23, 42, 0.14);
      cursor: pointer;
      transition: background 0.3s ease, border-color 0.3s ease, box-shadow 0.25s ease;
      overflow: hidden;
      flex-shrink: 0;
    }

    .cz-theme-switch:hover {
      box-shadow: inset 0 2px 5px rgba(15, 23, 42, 0.24), 0 0 0 3px rgba(99, 102, 241, 0.2);
    }

    .cz-theme-switch:focus-visible {
      outline: 2px solid #6366f1;
      outline-offset: 2px;
    }

    .cz-theme-switch.is-dark {
      border-color: #94a3b8;
      background: linear-gradient(135deg, #0b1220 0%, #172033 60%, #1e293b 100%);
      box-shadow: inset 0 2px 6px rgba(0, 0, 0, 0.55), 0 1px 4px rgba(0, 0, 0, 0.3);
    }

    .cz-track-icons {
      position: absolute;
      inset: 0;
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding-inline: 6px;
      pointer-events: none;
    }

    .cz-sun-scene,
    .cz-night-scene {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      transition: opacity 0.26s ease, transform 0.28s ease;
    }

    .cz-theme-switch:not(.is-dark) .cz-sun-scene {
      opacity: 1;
      transform: scale(1) rotate(0deg);
    }

    .cz-theme-switch:not(.is-dark) .cz-night-scene {
      opacity: 0.25;
      transform: scale(0.8);
    }

    .cz-theme-switch.is-dark .cz-sun-scene {
      opacity: 0.22;
      transform: scale(0.8) rotate(-35deg);
    }

    .cz-theme-switch.is-dark .cz-night-scene {
      opacity: 1;
      transform: scale(1);
    }

    .cz-thumb {
      position: relative;
      z-index: 2;
      width: 20px;
      height: 20px;
      border-radius: 9999px;
      background: radial-gradient(circle at 35% 35%, #ffffff 0%, #f1f5f9 75%, #e2e8f0 100%);
      box-shadow: 0 2px 5px rgba(15, 23, 42, 0.32);
      transform: translateX(30px);
      transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1), background 0.3s ease;
    }

    .cz-theme-switch.is-dark .cz-thumb {
      transform: translateX(0px);
      background: radial-gradient(circle at 35% 35%, #ffffff 0%, #e2e8f0 80%, #cbd5e1 100%);
    }
  `],
  template: `
    <button
      type="button"
      dir="ltr"
      role="switch"
      class="cz-theme-switch"
      [class.is-dark]="isDark()"
      [attr.aria-checked]="isDark()"
      [attr.aria-label]="ariaLabel()"
      [title]="ariaLabel()"
      (click)="toggled.emit()"
    >
      <span class="sr-only">{{ accessibleText() }}</span>

      <span class="cz-track-icons" aria-hidden="true">
        <!-- Daylight Sun -->
        <span class="cz-sun-scene">
          <svg class="w-4 h-4" viewBox="0 0 24 24" fill="none">
            <circle cx="12" cy="12" r="4.6" fill="#fde047" />
            <g stroke="#fef08a" stroke-width="2" stroke-linecap="round">
              <line x1="12" y1="2.2" x2="12" y2="4.6" />
              <line x1="12" y1="19.4" x2="12" y2="21.8" />
              <line x1="2.2" y1="12" x2="4.6" y2="12" />
              <line x1="19.4" y1="12" x2="21.8" y2="12" />
              <line x1="5.1" y1="5.1" x2="6.8" y2="6.8" />
              <line x1="17.2" y1="17.2" x2="18.9" y2="18.9" />
              <line x1="18.9" y1="5.1" x2="17.2" y2="6.8" />
              <line x1="6.8" y1="17.2" x2="5.1" y2="18.9" />
            </g>
          </svg>
        </span>

        <!-- Night Stars + Crescent Moon -->
        <span class="cz-night-scene">
          <svg class="w-5 h-4" viewBox="0 0 28 20" fill="none">
            <path d="M5.5 3.5L6.2 5.2L8 5.9L6.2 6.6L5.5 8.3L4.8 6.6L3 5.9L4.8 5.2L5.5 3.5Z" fill="#facc15" />
            <circle cx="10.2" cy="13.2" r="1.15" fill="#fde047" />
            <circle cx="3.2" cy="12" r="0.85" fill="#fef08a" />
            <path
              d="M22.2 13.6A6.8 6.8 0 0 1 15.1 3.4a7.2 7.2 0 1 0 9.6 9.5c-.8.4-1.6.7-2.5.7Z"
              fill="#facc15"
            />
          </svg>
        </span>
      </span>

      <span class="cz-thumb" aria-hidden="true"></span>
    </button>
  `,
})
export class ThemeToggleSwitchComponent {
  readonly isDark = input<boolean>(false);
  readonly locale = input<'ar' | 'en'>('ar');
  readonly toggled = output<void>();

  readonly accessibleText = computed(() => {
    const ar = this.locale() === 'ar';
    return this.isDark() ? (ar ? 'فاتح' : 'Light') : (ar ? 'داكن' : 'Dark');
  });

  readonly ariaLabel = computed(() => {
    const ar = this.locale() === 'ar';
    return this.isDark()
      ? (ar ? 'التبديل إلى الوضع الفاتح' : 'Switch to Light Mode')
      : (ar ? 'التبديل إلى الوضع الداكن' : 'Switch to Dark Mode');
  });
}