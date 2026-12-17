import { DOCUMENT } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { I18nService } from '@frontend/i18n';
import {
  ThemeMode,
  ThemeService,
  ToastNotificationService,
  calculateContrastRatio,
  meetsWcagAA,
} from '@frontend/ui';
import { AdminStoreConfigApiService } from '../../services/admin-store-config-api.service';

@Component({
  selector: 'admin-settings-page',
  imports: [FormsModule],
  templateUrl: './settings.page.html',
  styleUrl: './settings.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminSettingsPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  private readonly api = inject(AdminStoreConfigApiService);
  private readonly theme = inject(ThemeService);
  private readonly toast = inject(ToastNotificationService);
  private readonly document = inject(DOCUMENT);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly loading = signal(true);
  readonly saving = signal(false);

  readonly storeNameAr = signal('');
  readonly storeNameEn = signal('');
  readonly taglineAr = signal('');
  readonly taglineEn = signal('');
  readonly supportEmail = signal('');
  readonly supportPhone = signal('');
  readonly whatsappNumber = signal('');
  readonly defaultLocale = signal('ar');
  readonly defaultCurrency = signal('EGP');
  readonly themePreset = signal('classic-red');
  readonly themeMode = signal('light');
  readonly primaryColor = signal('#c81e1e');
  readonly accentColor = signal('#15803d');
  readonly freeShippingThreshold = signal('2000');
  readonly flatShippingFee = signal('75');
  readonly vatRatePercent = signal('14');

  readonly primaryContrast = computed(() => {
    try {
      return calculateContrastRatio(this.primaryColor(), '#ffffff');
    } catch {
      return 0;
    }
  });

  readonly accentContrast = computed(() => {
    try {
      return calculateContrastRatio(this.accentColor(), '#ffffff');
    } catch {
      return 0;
    }
  });

  readonly primaryMeetsAA = computed(() => {
    try {
      return meetsWcagAA(this.primaryColor(), '#ffffff');
    } catch {
      return false;
    }
  });

  readonly accentMeetsAA = computed(() => {
    try {
      return meetsWcagAA(this.accentColor(), '#ffffff');
    } catch {
      return false;
    }
  });

  async ngOnInit(): Promise<void> {
    this.loading.set(true);
    try {
      const s = await this.api.getSettings();
      this.storeNameAr.set(s.storeNameAr);
      this.storeNameEn.set(s.storeNameEn);
      this.taglineAr.set(s.taglineAr ?? '');
      this.taglineEn.set(s.taglineEn ?? '');
      this.supportEmail.set(s.supportEmail);
      this.supportPhone.set(s.supportPhone);
      this.whatsappNumber.set(s.whatsappNumber ?? '');
      this.defaultLocale.set(s.defaultLocale);
      this.defaultCurrency.set(s.defaultCurrency);
      this.themePreset.set(s.themePreset);
      this.themeMode.set(s.themeMode);
      this.primaryColor.set(s.primaryColor);
      this.accentColor.set(s.accentColor);
      this.freeShippingThreshold.set(String(s.freeShippingThreshold));
      this.flatShippingFee.set(String(s.flatShippingFee));
      this.vatRatePercent.set(String(s.vatRatePercent));
    } finally {
      this.loading.set(false);
    }
  }

  applyPreset(preset: string, primary: string, accent: string): void {
    this.themePreset.set(preset);
    this.primaryColor.set(primary);
    this.accentColor.set(accent);
  }

  async onSubmit(): Promise<void> {
    if (!this.primaryMeetsAA() || !this.accentMeetsAA()) {
      this.toast.warning(
        this.isAr()
          ? 'يرجى اختيار ألوان تحقق معيار تباين WCAG AA (4.5:1 على الأقل).'
          : 'Please choose colors meeting WCAG AA contrast (at least 4.5:1).'
      );
      return;
    }

    this.saving.set(true);
    try {
      const updated = await this.api.updateSettings({
        storeNameAr: this.storeNameAr().trim(),
        storeNameEn: this.storeNameEn().trim(),
        taglineAr: this.taglineAr().trim() || null,
        taglineEn: this.taglineEn().trim() || null,
        supportEmail: this.supportEmail().trim(),
        supportPhone: this.supportPhone().trim(),
        whatsappNumber: this.whatsappNumber().trim() || null,
        defaultLocale: this.defaultLocale(),
        defaultCurrency: this.defaultCurrency(),
        themePreset: this.themePreset(),
        themeMode: this.themeMode(),
        primaryColor: this.primaryColor(),
        accentColor: this.accentColor(),
        freeShippingThreshold: Number.parseFloat(this.freeShippingThreshold() || '0'),
        flatShippingFee: Number.parseFloat(this.flatShippingFee() || '0'),
        vatRatePercent: Number.parseFloat(this.vatRatePercent() || '0'),
      });

      this.document.documentElement.style.setProperty('--color-primary', updated.primaryColor);
      this.document.documentElement.style.setProperty('--color-accent', updated.accentColor);
      const nextMode: ThemeMode =
        updated.themeMode === 'dark' || updated.themeMode === 'system' ? updated.themeMode : 'light';
      this.theme.save({ ...this.theme.activeConfig(), mode: nextMode });

      this.toast.success(this.i18n.t('common.save'));
    } finally {
      this.saving.set(false);
    }
  }
}