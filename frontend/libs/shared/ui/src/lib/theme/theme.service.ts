import { DOCUMENT } from '@angular/common';
import { Injectable, computed, inject, signal } from '@angular/core';
import {
  WCAG_AA_NORMAL_RATIO,
  calculateContrastRatio,
  meetsWcagAA,
} from './contrast.util';

export type ThemeMode = 'light' | 'dark' | 'system';

export interface ThemeConfig {
  readonly mode: ThemeMode;
  readonly primaryColor: string;
  readonly primaryForeground: string;
  readonly accentColor: string;
  readonly surfaceColor: string;
  readonly textColor: string;
}

export interface ThemeSaveResult {
  readonly saved: boolean;
  readonly primaryContrastRatio: number;
  readonly textContrastRatio: number;
  readonly minRequired: number;
}

export const DEFAULT_LIGHT_THEME: ThemeConfig = {
  mode: 'light',
  primaryColor: '#C81E1E',
  primaryForeground: '#FFFFFF',
  accentColor: '#15803D',
  surfaceColor: '#F8FAFC',
  textColor: '#0F172A',
};

export const THEME_PRESETS: Record<string, ThemeConfig> = {
  crimson: DEFAULT_LIGHT_THEME,
  emerald: {
    mode: 'light',
    primaryColor: '#047857',
    primaryForeground: '#FFFFFF',
    accentColor: '#1D4ED8',
    surfaceColor: '#F8FAFC',
    textColor: '#0F172A',
  },
  sapphire: {
    mode: 'light',
    primaryColor: '#1D4ED8',
    primaryForeground: '#FFFFFF',
    accentColor: '#047857',
    surfaceColor: '#F8FAFC',
    textColor: '#0F172A',
  },
};

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly document = inject(DOCUMENT);

  private readonly _savedConfig = signal<ThemeConfig>(DEFAULT_LIGHT_THEME);
  private readonly _activeConfig = signal<ThemeConfig>(DEFAULT_LIGHT_THEME);

  readonly savedConfig = this._savedConfig.asReadonly();
  readonly activeConfig = this._activeConfig.asReadonly();

  readonly resolvedMode = computed<'light' | 'dark'>(() => {
    const mode = this._activeConfig().mode;
    if (mode !== 'system') {
      return mode;
    }
    if (
      typeof window !== 'undefined' &&
      typeof window.matchMedia === 'function' &&
      window.matchMedia('(prefers-color-scheme: dark)').matches
    ) {
      return 'dark';
    }
    return 'light';
  });

  readonly primaryContrastRatio = computed(() => {
    const cfg = this._activeConfig();
    return calculateContrastRatio(cfg.primaryForeground, cfg.primaryColor);
  });

  readonly textContrastRatio = computed(() => {
    const cfg = this._activeConfig();
    return calculateContrastRatio(cfg.textColor, cfg.surfaceColor);
  });

  readonly isWcagValid = computed(() => {
    const cfg = this._activeConfig();
    return (
      meetsWcagAA(cfg.primaryForeground, cfg.primaryColor) &&
      meetsWcagAA(cfg.textColor, cfg.surfaceColor)
    );
  });

  applyPreview(partial: Partial<ThemeConfig>): void {
    const next: ThemeConfig = { ...this._activeConfig(), ...partial };
    this._activeConfig.set(next);
    this.syncDocumentTokens(next);
  }

  toggleMode(): void {
    const current = this._activeConfig();
    const nextDark = this.resolvedMode() !== 'dark';
    this.save({
      ...current,
      mode: nextDark ? 'dark' : 'light',
      surfaceColor: nextDark ? '#141923' : '#F8FAFC',
      textColor: nextDark ? '#F3F5F9' : '#373F50',
    });
  }

  save(candidate?: ThemeConfig): ThemeSaveResult {
    const target = candidate ?? this._activeConfig();
    const primaryContrastRatio = calculateContrastRatio(
      target.primaryForeground,
      target.primaryColor
    );
    const textContrastRatio = calculateContrastRatio(
      target.textColor,
      target.surfaceColor
    );

    const valid =
      primaryContrastRatio >= WCAG_AA_NORMAL_RATIO &&
      textContrastRatio >= WCAG_AA_NORMAL_RATIO;

    if (!valid) {
      return {
        saved: false,
        primaryContrastRatio,
        textContrastRatio,
        minRequired: WCAG_AA_NORMAL_RATIO,
      };
    }

    this._savedConfig.set(target);
    this._activeConfig.set(target);
    this.syncDocumentTokens(target);

    return {
      saved: true,
      primaryContrastRatio,
      textContrastRatio,
      minRequired: WCAG_AA_NORMAL_RATIO,
    };
  }

  restoreDefaults(): void {
    this._savedConfig.set(DEFAULT_LIGHT_THEME);
    this._activeConfig.set(DEFAULT_LIGHT_THEME);
    this.syncDocumentTokens(DEFAULT_LIGHT_THEME);
  }

  private syncDocumentTokens(config: ThemeConfig): void {
    const root = this.document?.documentElement;
    if (!root) {
      return;
    }
    const mode = this.resolvedMode();
    const isDark = mode === 'dark';
    root.dataset['theme'] = mode;
    root.classList.toggle('dark', isDark);
    root.style.setProperty('--color-primary', config.primaryColor);
    root.style.setProperty('--color-primary-fg', config.primaryForeground);
    root.style.setProperty('--color-accent', config.accentColor);
    root.style.setProperty('--color-surface', config.surfaceColor);
    root.style.setProperty('--color-text', config.textColor);
    root.style.setProperty('--color-card', isDark ? '#1f2736' : '#ffffff');
    root.style.setProperty('--color-surface-soft', isDark ? '#1b2230' : '#f6f9fc');
    root.style.setProperty('--color-preview-sky', isDark ? '#253247' : '#edf5fb');
    root.style.setProperty('--color-text-muted', isDark ? '#9aa5b8' : '#7d879c');
    root.style.setProperty('--color-border', isDark ? '#2e384b' : '#e3e9ef');
  }
}