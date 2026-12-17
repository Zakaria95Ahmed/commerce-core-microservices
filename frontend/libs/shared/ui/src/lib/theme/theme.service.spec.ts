import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';
import { DEFAULT_LIGHT_THEME, ThemeService } from './theme.service';

describe('ThemeService (WCAG AA & CSS Tokens)', () => {
  let service: ThemeService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ThemeService);
  });

  it('starts with accessible WCAG AA default light theme', () => {
    expect(service.resolvedMode()).toBe('light');
    expect(service.isWcagValid()).toBe(true);
    expect(service.primaryContrastRatio()).toBeGreaterThanOrEqual(4.5);
  });

  it('blocks saving when contrast fails WCAG AA (< 4.5:1)', () => {
    const lowContrastResult = service.save({
      ...DEFAULT_LIGHT_THEME,
      primaryColor: '#FDE047',
      primaryForeground: '#FFFFFF',
    });

    expect(lowContrastResult.saved).toBe(false);
    expect(lowContrastResult.primaryContrastRatio).toBeLessThan(4.5);
    expect(service.savedConfig().primaryColor).toBe(
      DEFAULT_LIGHT_THEME.primaryColor
    );
  });

  it('applies preview and persists valid high-contrast dark theme', () => {
    const result = service.save({
      mode: 'dark',
      primaryColor: '#DC2626',
      primaryForeground: '#FFFFFF',
      accentColor: '#10B981',
      surfaceColor: '#0F172A',
      textColor: '#F8FAFC',
    });

    expect(result.saved).toBe(true);
    expect(service.resolvedMode()).toBe('dark');
    expect(document.documentElement.dataset['theme']).toBe('dark');
    expect(
      document.documentElement.style.getPropertyValue('--color-primary')
    ).toBe('#DC2626');
  });
});