import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminShippingApiService,
  AdminShippingCarrierDto,
  AdminShippingZoneDto,
} from '../../services/admin-shipping-api.service';

@Component({
  selector: 'admin-shipping-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="space-y-6 text-start">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 class="text-xl font-bold">{{ isAr() ? 'مناطق الشحن وشركات التوصيل' : 'Shipping Zones & Carriers' }}</h1>
          <p class="text-xs text-[var(--color-text-muted)]">
            {{ isAr()
              ? 'تسعير الشحن ديناميكيًا حسب المحافظة/المدينة وإدارة شركات التوصيل وروابط تتبع البوليصة (AWB).'
              : 'Configure city-based dynamic shipping fees, free-shipping thresholds, and carrier tracking templates.' }}
          </p>
        </div>
        <button type="button" class="h-9 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-card)] text-xs font-bold cursor-pointer" (click)="loadAll()">
          {{ isAr() ? 'تحديث' : 'Refresh' }}
        </button>
      </div>

      <!-- Tabs -->
      <div class="inline-flex p-1 rounded-xl border border-[var(--color-border)] bg-[var(--color-card)] text-xs font-bold gap-1">
        <button type="button" class="px-4 py-2 rounded-lg cursor-pointer transition-colors" [class.bg-[#5254e8]]="activeTab() === 'zones'" [class.text-white]="activeTab() === 'zones'" (click)="activeTab.set('zones')">
          {{ isAr() ? 'مناطق الشحن (' + zones().length + ')' : 'Shipping Zones (' + zones().length + ')' }}
        </button>
        <button type="button" class="px-4 py-2 rounded-lg cursor-pointer transition-colors" [class.bg-[#5254e8]]="activeTab() === 'carriers'" [class.text-white]="activeTab() === 'carriers'" (click)="activeTab.set('carriers')">
          {{ isAr() ? 'شركات التوصيل (' + carriers().length + ')' : 'Carriers (' + carriers().length + ')' }}
        </button>
      </div>

      @if (loading()) {
        <p class="p-8 text-center text-xs text-[var(--color-text-muted)]">{{ i18n.t('common.loading') }}</p>
      } @else if (activeTab() === 'zones') {
        <!-- Zone Editor Form -->
        @if (canManage()) {
          <form class="p-5 rounded-2xl border border-[var(--color-border)] bg-[var(--color-card)] space-y-4 text-xs" (submit)="saveZone($event)">
            <div class="flex items-center justify-between">
              <h2 class="text-sm font-extrabold">
                {{ editingZoneId() ? (isAr() ? 'تعديل منطقة شحن' : 'Edit Shipping Zone') : (isAr() ? 'إضافة منطقة شحن جديدة' : 'Add Shipping Zone') }}
              </h2>
              @if (editingZoneId()) {
                <button type="button" class="text-[11px] font-bold text-red-600 cursor-pointer" (click)="resetZoneForm()">{{ i18n.t('common.cancel') }}</button>
              }
            </div>
            <div class="grid grid-cols-1 md:grid-cols-4 gap-3">
              <div>
                <label class="block font-bold mb-1">{{ isAr() ? 'الكود *' : 'Code *' }}</label>
                <input type="text" class="w-full h-9 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] font-mono" placeholder="DELTA_EAST" [value]="zCode()" (input)="zCode.set($any($event.target).value)" required />
              </div>
              <div>
                <label class="block font-bold mb-1">{{ isAr() ? 'الاسم (عربي) *' : 'Arabic Name *' }}</label>
                <input type="text" dir="rtl" class="w-full h-9 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)]" [value]="zNameAr()" (input)="zNameAr.set($any($event.target).value)" required />
              </div>
              <div>
                <label class="block font-bold mb-1">{{ isAr() ? 'الاسم (إنجليزي)' : 'English Name' }}</label>
                <input type="text" dir="ltr" class="w-full h-9 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)]" [value]="zNameEn()" (input)="zNameEn.set($any($event.target).value)" />
              </div>
              <div class="grid grid-cols-2 gap-2">
                <div>
                  <label class="block font-bold mb-1">{{ isAr() ? 'سعر الشحن *' : 'Fee *' }}</label>
                  <input type="number" step="0.01" min="0" class="w-full h-9 px-2.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] numeric-isolate" [value]="zFee()" (input)="zFee.set($any($event.target).value)" required />
                </div>
                <div>
                  <label class="block font-bold mb-1">{{ isAr() ? 'الشحن المجاني فوق' : 'Free Over' }}</label>
                  <input type="number" step="0.01" min="0" class="w-full h-9 px-2.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] numeric-isolate" [value]="zFreeThreshold()" (input)="zFreeThreshold.set($any($event.target).value)" />
                </div>
              </div>
            </div>
            <div class="grid grid-cols-1 md:grid-cols-12 gap-3 items-end">
              <div class="md:col-span-7">
                <label class="block font-bold mb-1">{{ isAr() ? 'المدن / المحافظات المشمولة (مفصولة بفاصلة) *' : 'Covered Cities (comma-separated) *' }}</label>
                <input type="text" class="w-full h-9 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)]" placeholder="الشرقية, الزقازيق, أبو كبير, Sharqia" [value]="zCities()" (input)="zCities.set($any($event.target).value)" required />
              </div>
              <div class="md:col-span-2 grid grid-cols-2 gap-1.5">
                <div>
                  <label class="block font-bold mb-1">{{ isAr() ? 'من (يوم)' : 'Min d' }}</label>
                  <input type="number" min="1" class="w-full h-9 px-2 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] numeric-isolate" [value]="zMinDays()" (input)="zMinDays.set(+$any($event.target).value)" />
                </div>
                <div>
                  <label class="block font-bold mb-1">{{ isAr() ? 'إلى (يوم)' : 'Max d' }}</label>
                  <input type="number" min="1" class="w-full h-9 px-2 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] numeric-isolate" [value]="zMaxDays()" (input)="zMaxDays.set(+$any($event.target).value)" />
                </div>
              </div>
              <div class="md:col-span-3 flex items-center justify-end gap-2">
                <label class="inline-flex items-center gap-1.5 cursor-pointer">
                  <input type="checkbox" [checked]="zActive()" (change)="zActive.set($any($event.target).checked)" />
                  <span>{{ isAr() ? 'مفعّلة' : 'Active' }}</span>
                </label>
                <button type="submit" [disabled]="saving()" class="h-9 px-4 rounded-lg bg-[#16b57c] hover:bg-[#119c6a] text-white font-bold cursor-pointer disabled:opacity-50">
                  {{ saving() ? '...' : i18n.t('common.save') }}
                </button>
              </div>
            </div>
          </form>
        }

        <!-- Zones Table -->
        <div class="rounded-2xl border border-[var(--color-border)] bg-[var(--color-card)] overflow-x-auto">
          <table class="w-full border-collapse text-xs text-start">
            <thead>
              <tr class="border-b border-[var(--color-border)] bg-[var(--color-surface)] text-[var(--color-text-muted)]">
                <th class="p-3 text-start">{{ isAr() ? 'المنطقة' : 'Zone' }}</th>
                <th class="p-3 text-start">{{ isAr() ? 'المدن المغطاة' : 'Cities' }}</th>
                <th class="p-3 text-start">{{ isAr() ? 'التكلفة' : 'Fee' }}</th>
                <th class="p-3 text-start">{{ isAr() ? 'مجاني فوق' : 'Free Over' }}</th>
                <th class="p-3 text-start">{{ isAr() ? 'المدة' : 'ETA' }}</th>
                <th class="p-3 text-start">{{ isAr() ? 'الحالة' : 'Status' }}</th>
                <th class="p-3 text-end">{{ isAr() ? 'إجراء' : 'Action' }}</th>
              </tr>
            </thead>
            <tbody>
              @for (z of zones(); track z.id) {
                <tr class="border-b border-[var(--color-border)] last:border-b-0 hover:bg-[var(--color-surface)]/70">
                  <td class="p-3">
                    <p class="font-bold">{{ z.name }}</p>
                    <p class="text-[10px] font-mono text-[var(--color-text-muted)]">{{ z.code }}</p>
                  </td>
                  <td class="p-3 max-w-xs text-[11px] text-[var(--color-text-muted)]">{{ z.citiesCsv }}</td>
                  <td class="p-3 font-bold numeric-isolate">{{ z.shippingFee }}</td>
                  <td class="p-3 numeric-isolate">{{ z.freeShippingThreshold ?? '—' }}</td>
                  <td class="p-3 numeric-isolate">{{ z.estimatedDeliveryDays }} {{ isAr() ? 'أيام' : 'days' }}</td>
                  <td class="p-3">
                    <span class="px-2 py-0.5 rounded-full text-[10px] font-bold" [class.bg-emerald-600/15]="z.active" [class.text-emerald-700]="z.active" [class.bg-slate-500/15]="!z.active" [class.text-slate-600]="!z.active">
                      {{ z.active ? (isAr() ? 'نشطة' : 'Active') : (isAr() ? 'متوقفة' : 'Inactive') }}
                    </span>
                  </td>
                  <td class="p-3 text-end">
                    @if (canManage()) {
                      <div class="inline-flex gap-1.5">
                        <button type="button" class="px-2.5 py-1 rounded bg-[#5254e8]/15 text-[#5254e8] font-bold cursor-pointer" (click)="editZone(z)">{{ isAr() ? 'تعديل' : 'Edit' }}</button>
                        <button type="button" class="px-2.5 py-1 rounded bg-red-500/15 text-red-600 font-bold cursor-pointer" (click)="deleteZone(z)">{{ i18n.t('common.delete') }}</button>
                      </div>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <!-- Carrier Editor Form -->
        @if (canManage()) {
          <form class="p-5 rounded-2xl border border-[var(--color-border)] bg-[var(--color-card)] space-y-4 text-xs" (submit)="saveCarrier($event)">
            <div class="flex items-center justify-between">
              <h2 class="text-sm font-extrabold">
                {{ editingCarrierId() ? (isAr() ? 'تعديل شركة شحن' : 'Edit Carrier') : (isAr() ? 'إضافة شركة توصيل جديدة' : 'Add Shipping Carrier') }}
              </h2>
              @if (editingCarrierId()) {
                <button type="button" class="text-[11px] font-bold text-red-600 cursor-pointer" (click)="resetCarrierForm()">{{ i18n.t('common.cancel') }}</button>
              }
            </div>
            <div class="grid grid-cols-1 md:grid-cols-4 gap-3">
              <div>
                <label class="block font-bold mb-1">{{ isAr() ? 'الكود *' : 'Code *' }}</label>
                <input type="text" class="w-full h-9 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] font-mono" placeholder="DHL" [value]="cCode()" (input)="cCode.set($any($event.target).value)" required />
              </div>
              <div>
                <label class="block font-bold mb-1">{{ isAr() ? 'الاسم (عربي) *' : 'Arabic Name *' }}</label>
                <input type="text" dir="rtl" class="w-full h-9 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)]" [value]="cNameAr()" (input)="cNameAr.set($any($event.target).value)" required />
              </div>
              <div>
                <label class="block font-bold mb-1">{{ isAr() ? 'الاسم (إنجليزي)' : 'English Name' }}</label>
                <input type="text" dir="ltr" class="w-full h-9 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)]" [value]="cNameEn()" (input)="cNameEn.set($any($event.target).value)" />
              </div>
              <div>
                <label class="block font-bold mb-1">{{ isAr() ? 'هاتف خدمة العملاء' : 'Support Phone' }}</label>
                <input type="text" class="w-full h-9 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] numeric-isolate" [value]="cPhone()" (input)="cPhone.set($any($event.target).value)" />
              </div>
            </div>
            <div class="flex flex-col sm:flex-row gap-3 items-end">
              <div class="flex-1 w-full">
                <label class="block font-bold mb-1">{{ isAr() ? 'قالب رابط التتبع (استخدم {trackingNumber})' : 'Tracking URL Template (use {trackingNumber})' }}</label>
                <input type="url" dir="ltr" class="w-full h-9 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] font-mono" placeholder="https://carrier.example/track?id={trackingNumber}" [value]="cUrlTemplate()" (input)="cUrlTemplate.set($any($event.target).value)" />
              </div>
              <label class="inline-flex items-center gap-1.5 h-9 cursor-pointer">
                <input type="checkbox" [checked]="cActive()" (change)="cActive.set($any($event.target).checked)" />
                <span>{{ isAr() ? 'مفعّلة' : 'Active' }}</span>
              </label>
              <button type="submit" [disabled]="saving()" class="h-9 px-5 rounded-lg bg-[#16b57c] hover:bg-[#119c6a] text-white font-bold cursor-pointer disabled:opacity-50">
                {{ saving() ? '...' : i18n.t('common.save') }}
              </button>
            </div>
          </form>
        }

        <!-- Carriers Grid -->
        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
          @for (c of carriers(); track c.id) {
            <article class="p-4 rounded-2xl border border-[var(--color-border)] bg-[var(--color-card)] space-y-2 text-xs">
              <div class="flex items-start justify-between gap-2">
                <div>
                  <h3 class="text-sm font-extrabold">{{ c.name }}</h3>
                  <p class="text-[11px] font-mono text-[var(--color-text-muted)]">{{ c.code }} {{ c.contactPhone ? '• ' + c.contactPhone : '' }}</p>
                </div>
                <span class="px-2 py-0.5 rounded-full text-[10px] font-bold" [class.bg-emerald-600/15]="c.active" [class.text-emerald-700]="c.active" [class.bg-slate-500/15]="!c.active" [class.text-slate-600]="!c.active">
                  {{ c.active ? (isAr() ? 'نشطة' : 'Active') : (isAr() ? 'متوقفة' : 'Inactive') }}
                </span>
              </div>
              @if (c.trackingUrlTemplate) {
                <p dir="ltr" class="text-[11px] font-mono text-[var(--color-text-muted)] truncate">{{ c.trackingUrlTemplate }}</p>
              }
              @if (canManage()) {
                <div class="flex items-center justify-end gap-2 pt-2 border-t border-[var(--color-border)]">
                  <button type="button" class="px-2.5 py-1 rounded bg-[#5254e8]/15 text-[#5254e8] font-bold cursor-pointer" (click)="editCarrier(c)">{{ isAr() ? 'تعديل' : 'Edit' }}</button>
                  <button type="button" class="px-2.5 py-1 rounded bg-red-500/15 text-red-600 font-bold cursor-pointer" (click)="deleteCarrier(c)">{{ i18n.t('common.delete') }}</button>
                </div>
              }
            </article>
          }
        </div>
      }
    </section>
  `,
})
export class AdminShippingPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  private readonly auth = inject(AuthStateService);
  private readonly api = inject(AdminShippingApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly canManage = computed(
    () => this.auth.hasPermission('settings:manage') || this.auth.hasPermission('order:status:update')
  );

  readonly activeTab = signal<'zones' | 'carriers'>('zones');
  readonly zones = signal<readonly AdminShippingZoneDto[]>([]);
  readonly carriers = signal<readonly AdminShippingCarrierDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly saving = signal<boolean>(false);

  // Zone form state
  readonly editingZoneId = signal<string | null>(null);
  readonly zCode = signal('');
  readonly zNameAr = signal('');
  readonly zNameEn = signal('');
  readonly zCities = signal('');
  readonly zFee = signal('60');
  readonly zFreeThreshold = signal('2000');
  readonly zMinDays = signal(1);
  readonly zMaxDays = signal(3);
  readonly zActive = signal(true);

  // Carrier form state
  readonly editingCarrierId = signal<string | null>(null);
  readonly cCode = signal('');
  readonly cNameAr = signal('');
  readonly cNameEn = signal('');
  readonly cUrlTemplate = signal('');
  readonly cPhone = signal('');
  readonly cActive = signal(true);

  async ngOnInit(): Promise<void> {
    await this.loadAll();
  }

  async loadAll(): Promise<void> {
    this.loading.set(true);
    try {
      const [z, c] = await Promise.all([this.api.listZones(), this.api.listCarriers()]);
      this.zones.set(z);
      this.carriers.set(c);
    } finally {
      this.loading.set(false);
    }
  }

  editZone(z: AdminShippingZoneDto): void {
    this.editingZoneId.set(z.id);
    this.zCode.set(z.code);
    this.zNameAr.set(z.nameAr);
    this.zNameEn.set(z.nameEn ?? '');
    this.zCities.set(z.citiesCsv);
    this.zFee.set(String(z.shippingFee));
    this.zFreeThreshold.set(z.freeShippingThreshold !== null ? String(z.freeShippingThreshold) : '');
    this.zMinDays.set(z.estimatedDaysMin);
    this.zMaxDays.set(z.estimatedDaysMax);
    this.zActive.set(z.active);
  }

  resetZoneForm(): void {
    this.editingZoneId.set(null);
    this.zCode.set('');
    this.zNameAr.set('');
    this.zNameEn.set('');
    this.zCities.set('');
    this.zFee.set('60');
    this.zFreeThreshold.set('2000');
    this.zMinDays.set(1);
    this.zMaxDays.set(3);
    this.zActive.set(true);
  }

  async saveZone(event: Event): Promise<void> {
    event.preventDefault();
    if (this.saving()) return;
    const fee = Number.parseFloat(this.zFee());
    const thresholdRaw = this.zFreeThreshold().trim();
    const threshold = thresholdRaw ? Number.parseFloat(thresholdRaw) : null;
    if (Number.isNaN(fee) || fee < 0) return;

    this.saving.set(true);
    try {
      const payload = {
        code: this.zCode().trim(),
        nameAr: this.zNameAr().trim(),
        nameEn: this.zNameEn().trim() || null,
        citiesCsv: this.zCities().trim(),
        shippingFee: fee,
        freeShippingThreshold: threshold,
        estimatedDaysMin: Math.max(1, Number(this.zMinDays())),
        estimatedDaysMax: Math.max(1, Number(this.zMaxDays())),
        sortOrder: this.zones().length + 1,
        active: this.zActive(),
      };
      const id = this.editingZoneId();
      if (id) {
        await this.api.updateZone(id, payload);
      } else {
        await this.api.createZone(payload);
      }
      this.toast.success(this.i18n.t('common.save'));
      this.resetZoneForm();
      await this.loadAll();
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.saving.set(false);
    }
  }

  async deleteZone(z: AdminShippingZoneDto): Promise<void> {
    await this.api.deleteZone(z.id);
    this.toast.success(this.isAr() ? 'تم حذف منطقة الشحن' : 'Shipping zone deleted');
    await this.loadAll();
  }

  editCarrier(c: AdminShippingCarrierDto): void {
    this.editingCarrierId.set(c.id);
    this.cCode.set(c.code);
    this.cNameAr.set(c.nameAr);
    this.cNameEn.set(c.nameEn ?? '');
    this.cUrlTemplate.set(c.trackingUrlTemplate ?? '');
    this.cPhone.set(c.contactPhone ?? '');
    this.cActive.set(c.active);
  }

  resetCarrierForm(): void {
    this.editingCarrierId.set(null);
    this.cCode.set('');
    this.cNameAr.set('');
    this.cNameEn.set('');
    this.cUrlTemplate.set('');
    this.cPhone.set('');
    this.cActive.set(true);
  }

  async saveCarrier(event: Event): Promise<void> {
    event.preventDefault();
    if (this.saving()) return;
    this.saving.set(true);
    try {
      const payload = {
        code: this.cCode().trim(),
        nameAr: this.cNameAr().trim(),
        nameEn: this.cNameEn().trim() || null,
        trackingUrlTemplate: this.cUrlTemplate().trim() || null,
        contactPhone: this.cPhone().trim() || null,
        active: this.cActive(),
      };
      const id = this.editingCarrierId();
      if (id) {
        await this.api.updateCarrier(id, payload);
      } else {
        await this.api.createCarrier(payload);
      }
      this.toast.success(this.i18n.t('common.save'));
      this.resetCarrierForm();
      await this.loadAll();
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.saving.set(false);
    }
  }

  async deleteCarrier(c: AdminShippingCarrierDto): Promise<void> {
    await this.api.deleteCarrier(c.id);
    this.toast.success(this.isAr() ? 'تم حذف شركة التوصيل' : 'Carrier deleted');
    await this.loadAll();
  }
}