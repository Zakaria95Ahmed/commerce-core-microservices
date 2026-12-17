import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { MediaUploadValidationError } from '@frontend/platform-http';
import { CloudFileDropzoneComponent, ToastNotificationService } from '@frontend/ui';
import { AdminCatalogApiService } from '../../services/admin-catalog-api.service';

@Component({
  selector: 'admin-brand-editor-page',
  imports: [RouterLink, CloudFileDropzoneComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="max-w-3xl mx-auto space-y-5 text-start">
      <div class="flex items-center justify-between gap-3">
        <h1 class="text-xl font-extrabold text-[var(--color-text)]">
          {{ brandId() !== null
            ? (isAr() ? 'تعديل ماركة' : 'Edit Brand')
            : (isAr() ? 'إضافة ماركة جديدة' : 'Add New Brand') }}
        </h1>
        <a routerLink="/brands" class="h-9 px-4 rounded-lg border border-[var(--color-border)] bg-[var(--color-card)] text-xs font-bold inline-flex items-center">
          {{ i18n.t('common.back') }}
        </a>
      </div>

      @if (loading()) {
        <p class="p-10 text-center text-sm text-[var(--color-text-muted)] cz-admin-card rounded-xl">{{ i18n.t('common.loading') }}</p>
      } @else {
        <form class="cz-admin-card rounded-2xl p-6 space-y-5" (submit)="$event.preventDefault(); onSubmit()">
          <div class="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
            <div class="space-y-1.5">
              <label for="brand-name-ar" class="block font-bold">{{ isAr() ? 'اسم الماركة (عربي) *' : 'Brand Name (Arabic) *' }}</label>
              <input id="brand-name-ar" type="text" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm focus:outline-none focus:border-[var(--color-indigo)]" [value]="nameAr()" (input)="nameAr.set($any($event.target).value)" />
            </div>

            <div class="space-y-1.5">
              <label for="brand-name-en" class="block font-bold">{{ isAr() ? 'اسم الماركة (إنجليزي)' : 'Brand Name (English)' }}</label>
              <input id="brand-name-en" type="text" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm focus:outline-none focus:border-[var(--color-indigo)]" [value]="nameEn()" (input)="onNameEnInput($any($event.target).value)" />
            </div>

            <div class="space-y-1.5">
              <label for="brand-slug" class="block font-bold">Slug *</label>
              <input id="brand-slug" type="text" dir="ltr" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm font-mono numeric-isolate focus:outline-none focus:border-[var(--color-indigo)]" placeholder="e.g. samsung" [value]="slug()" (input)="slugTouched.set(true); slug.set($any($event.target).value)" />
            </div>

            <div class="space-y-1.5">
              <label for="brand-website" class="block font-bold">{{ isAr() ? 'الموقع الإلكتروني' : 'Website URL' }}</label>
              <input id="brand-website" type="url" dir="ltr" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm numeric-isolate focus:outline-none focus:border-[var(--color-indigo)]" placeholder="https://..." [value]="websiteUrl()" (input)="websiteUrl.set($any($event.target).value)" />
            </div>

            <div class="space-y-1.5">
              <label for="brand-order" class="block font-bold">{{ isAr() ? 'ترتيب العرض' : 'Sort Order' }}</label>
              <input id="brand-order" type="number" class="w-full h-10 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-sm numeric-isolate" [value]="sortOrder()" (input)="sortOrder.set(+$any($event.target).value || 0)" />
            </div>

            <div class="space-y-1.5">
              <label for="brand-active" class="block font-bold">{{ isAr() ? 'الحالة' : 'Status' }}</label>
              <select id="brand-active" class="w-full h-10 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs font-bold" [value]="active() ? 'true' : 'false'" (change)="active.set($any($event.target).value === 'true')">
                <option value="true">{{ isAr() ? 'نشط' : 'Active' }}</option>
                <option value="false">{{ isAr() ? 'متوقف' : 'Inactive' }}</option>
              </select>
            </div>

            <div class="space-y-1.5">
              <label for="brand-desc-ar" class="block font-bold">{{ isAr() ? 'الوصف (عربي)' : 'Description (Arabic)' }}</label>
              <textarea id="brand-desc-ar" rows="3" class="w-full p-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs" [value]="descriptionAr()" (input)="descriptionAr.set($any($event.target).value)"></textarea>
            </div>

            <div class="space-y-1.5">
              <label for="brand-desc-en" class="block font-bold">{{ isAr() ? 'الوصف (إنجليزي)' : 'Description (English)' }}</label>
              <textarea id="brand-desc-en" rows="3" class="w-full p-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs" [value]="descriptionEn()" (input)="descriptionEn.set($any($event.target).value)"></textarea>
            </div>
          </div>

          <!-- Brand Logo Cloud Dropzone -->
          <ui-cloud-file-dropzone
            [label]="isAr() ? 'شعار الماركة' : 'Brand Logo'"
            [locale]="i18n.locale()"
            [accept]="'image/png,image/jpeg,image/webp,image/gif,image/avif,image/bmp,image/tiff'"
            [hintText]="isAr() ? 'الصيغ المدعومة: PNG, JPG, WEBP, GIF, AVIF, BMP, TIFF (حتى 15MB)' : 'Supported: PNG, JPG, WEBP, GIF, AVIF, BMP, TIFF (Max 15MB)'"
            [previewUrl]="api.resolveMediaUrl(logoUrl())"
            [selectedFileName]="selectedLogoName()"
            [uploading]="uploading()"
            [progress]="uploadPercent()"
            (fileSelected)="onLogoFileSelected($event)"
            (clearSelected)="clearLogo()"
          />

          <div class="flex items-center justify-end gap-2.5 pt-3 border-t border-[var(--color-border)]">
            <a routerLink="/brands" class="h-10 px-5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs font-bold inline-flex items-center">{{ i18n.t('common.cancel') }}</a>
            <button type="submit" [disabled]="saving() || uploading()" class="h-10 px-6 rounded-lg bg-[#16b57c] hover:bg-[#119c6a] text-white text-xs font-bold cursor-pointer disabled:opacity-50">
              {{ saving() ? i18n.t('common.loading') : i18n.t('common.save') }}
            </button>
          </div>
        </form>
      }
    </section>
  `,
})
export class AdminBrandEditorPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly api = inject(AdminCatalogApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly brandId = signal<number | null>(null);
  readonly loading = signal<boolean>(false);
  readonly saving = signal<boolean>(false);
  readonly uploading = signal<boolean>(false);
  readonly uploadPercent = signal<number>(0);
  readonly selectedLogoName = signal<string | null>(null);
  readonly slugTouched = signal<boolean>(false);

  readonly slug = signal('');
  readonly nameAr = signal('');
  readonly nameEn = signal('');
  readonly descriptionAr = signal('');
  readonly descriptionEn = signal('');
  readonly logoUrl = signal('');
  readonly websiteUrl = signal('');
  readonly sortOrder = signal<number>(1);
  readonly active = signal<boolean>(true);

  async ngOnInit(): Promise<void> {
    const rawId = this.route.snapshot.paramMap.get('id');
    if (rawId) {
      const id = Number(rawId);
      if (!Number.isNaN(id) && id > 0) {
        this.brandId.set(id);
        this.slugTouched.set(true);
        this.loading.set(true);
        try {
          const b = await this.api.getBrand(id);
          this.slug.set(b.slug);
          this.nameAr.set(b.nameAr);
          this.nameEn.set(b.nameEn ?? '');
          this.descriptionAr.set(b.descriptionAr ?? '');
          this.descriptionEn.set(b.descriptionEn ?? '');
          this.logoUrl.set(b.logoUrl ?? '');
          this.websiteUrl.set(b.websiteUrl ?? '');
          this.sortOrder.set(b.sortOrder);
          this.active.set(b.active);
        } finally {
          this.loading.set(false);
        }
      }
    }
  }

  onNameEnInput(val: string): void {
    this.nameEn.set(val);
    if (!this.slugTouched() && this.brandId() === null) {
      const autoSlug = val.trim().toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '');
      this.slug.set(autoSlug);
    }
  }

  onLogoFileSelected(file: File): void {
    this.selectedLogoName.set(file.name);
    this.uploading.set(true);
    this.uploadPercent.set(0);

    this.api.uploadProductImage(file).subscribe({
      next: (evt) => {
        if (evt.status === 'progress') {
          this.uploadPercent.set(evt.percent);
        } else if (evt.status === 'done' && evt.body) {
          this.logoUrl.set(evt.body.publicUrl);
          this.uploadPercent.set(100);
          this.uploading.set(false);
          this.toast.success(this.isAr() ? 'تم رفع شعار الماركة بنجاح' : 'Brand logo uploaded');
        }
      },
      error: (err: unknown) => {
        this.uploading.set(false);
        this.uploadPercent.set(0);
        if (err instanceof MediaUploadValidationError) {
          this.toast.error(err.message);
        } else if (!(err instanceof HttpErrorResponse)) {
          this.toast.error(this.i18n.translateError('VALIDATION_FAILED'));
        }
      },
    });
  }

  clearLogo(): void {
    this.logoUrl.set('');
    this.selectedLogoName.set(null);
    this.uploadPercent.set(0);
  }

  async onSubmit(): Promise<void> {
    const ar = this.isAr();
    if (!this.nameAr().trim()) {
      this.toast.warning(ar ? 'يرجى إدخال اسم الماركة بالعربية.' : 'Please enter the Arabic brand name.');
      return;
    }
    if (!this.slug().trim()) {
      this.toast.warning(ar ? 'يرجى إدخال الرابط (Slug).' : 'Please enter the brand slug.');
      return;
    }

    this.saving.set(true);
    try {
      const payload = {
        slug: this.slug().trim(),
        nameAr: this.nameAr().trim(),
        nameEn: this.nameEn().trim() || null,
        descriptionAr: this.descriptionAr().trim() || null,
        descriptionEn: this.descriptionEn().trim() || null,
        logoUrl: this.logoUrl().trim() || null,
        websiteUrl: this.websiteUrl().trim() || null,
        sortOrder: Number(this.sortOrder()) || 0,
        active: this.active(),
      };
      const id = this.brandId();
      if (id !== null) {
        await this.api.updateBrand(id, payload);
      } else {
        await this.api.createBrand(payload);
      }
      this.toast.success(this.i18n.t('common.save'));
      await this.router.navigate(['/brands']);
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.saving.set(false);
    }
  }
}