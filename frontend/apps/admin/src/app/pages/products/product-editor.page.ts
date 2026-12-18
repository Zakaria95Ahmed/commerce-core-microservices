import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { MediaUploadValidationError } from '@frontend/platform-http';
import { CloudFileDropzoneComponent, ToastNotificationService } from '@frontend/ui';
import {
  AdminBrandDto,
  AdminCatalogApiService,
  AdminCategoryDto,
  AdminProductMediaDto,
} from '../../services/admin-catalog-api.service';

@Component({
  selector: 'admin-product-editor-page',
  imports: [FormsModule, RouterLink, CloudFileDropzoneComponent],
  templateUrl: './product-editor.page.html',
  styleUrl: './product-editor.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminProductEditorPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly api = inject(AdminCatalogApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly productId = signal<string | null>(null);
  readonly categories = signal<readonly AdminCategoryDto[]>([]);
  readonly brands = signal<readonly AdminBrandDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly saving = signal<boolean>(false);

  readonly uploading = signal<boolean>(false);
  readonly uploadPercent = signal<number>(0);
  readonly selectedFileName = signal<string | null>(null);

  readonly galleryUploading = signal<boolean>(false);
  readonly galleryUploadPercent = signal<number>(0);
  readonly galleryUploadStatusText = signal<string | null>(null);
  readonly galleryDragging = signal<boolean>(false);

  readonly sku = signal('');
  readonly slug = signal('');
  readonly categoryId = signal<number>(0);
  readonly brandId = signal<number | null>(null);
  readonly nameAr = signal('');
  readonly nameEn = signal('');
  readonly shortDescriptionAr = signal('');
  readonly shortDescriptionEn = signal('');
  readonly descriptionAr = signal('');
  readonly descriptionEn = signal('');
  readonly specificationsAr = signal('');
  readonly specificationsEn = signal('');
  readonly originalPrice = signal<string>('');
  readonly promoPrice = signal<string>('');
  readonly currencyCode = signal<string>('EGP');
  readonly stockQuantity = signal<number>(10);
  readonly primaryImageUrl = signal<string>('');
  readonly mediaGallery = signal<readonly AdminProductMediaDto[]>([]);
  readonly version = signal<number>(0);

  async ngOnInit(): Promise<void> {
    this.loading.set(true);
    try {
      const [cats, brandsList] = await Promise.all([
        this.api.listCategories(),
        this.api.listBrands().catch(() => []),
      ]);
      this.categories.set(cats);
      this.brands.set(brandsList);
      if (cats.length > 0) {
        this.categoryId.set(cats[0].id);
      }

      const id = this.route.snapshot.paramMap.get('id');
      if (id) {
        this.productId.set(id);
        const existing = await this.api.getProduct(id);
        this.sku.set(existing.sku);
        this.slug.set(existing.slug);
        this.categoryId.set(existing.categoryId);
        this.brandId.set(existing.brandId ?? null);
        this.nameAr.set(existing.nameAr);
        this.nameEn.set(existing.nameEn ?? '');
        this.shortDescriptionAr.set(existing.shortDescriptionAr ?? '');
        this.shortDescriptionEn.set(existing.shortDescriptionEn ?? '');
        this.descriptionAr.set(existing.descriptionAr ?? '');
        this.descriptionEn.set(existing.descriptionEn ?? '');
        this.specificationsAr.set(existing.specificationsAr ?? '');
        this.specificationsEn.set(existing.specificationsEn ?? '');
        this.originalPrice.set(String(existing.originalPrice));
        this.promoPrice.set(existing.promoPrice !== null ? String(existing.promoPrice) : '');
        this.currencyCode.set(existing.currencyCode);
        this.stockQuantity.set(existing.stockQuantity);
        this.primaryImageUrl.set(existing.primaryImageUrl ?? '');
        this.mediaGallery.set(existing.mediaGallery ?? []);
        this.version.set(existing.version);
      }
    } finally {
      this.loading.set(false);
    }
  }

  onBrandChange(rawValue: string): void {
    const trimmed = rawValue.trim();
    if (!trimmed) {
      this.brandId.set(null);
      return;
    }
    const parsed = Number(trimmed);
    this.brandId.set(Number.isNaN(parsed) || parsed <= 0 ? null : parsed);
  }

  onMediaFileSelected(file: File): void {
    this.selectedFileName.set(file.name);
    this.uploading.set(true);
    this.uploadPercent.set(0);

    this.api.uploadProductImage(file).subscribe({
      next: (evt) => {
        if (evt.status === 'progress') {
          this.uploadPercent.set(evt.percent);
        } else if (evt.status === 'done' && evt.body) {
          const previousPrimary = this.primaryImageUrl().trim();
          const newUrl = evt.body.publicUrl;
          const newKind = this.resolveKind(evt.body.mediaKind, newUrl);

          // Keep previous cover inside gallery automatically so adding another image never loses it
          if (previousPrimary && previousPrimary !== newUrl) {
            const prevKind = this.resolveKind(undefined, previousPrimary);
            this.appendGalleryItem(previousPrimary, prevKind);
          }

          this.primaryImageUrl.set(newUrl);
          this.appendGalleryItem(newUrl, newKind);
          this.uploadPercent.set(100);
          this.uploading.set(false);
          this.toast.success(
            this.isAr() ? 'تم رفع الصورة الرئيسية وإضافتها للمعرض بنجاح' : 'Primary cover uploaded and added to gallery'
          );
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

  onGalleryInputChange(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = input.files ? Array.from(input.files) : [];
    input.value = '';
    if (files.length > 0) {
      void this.uploadMultipleGalleryFiles(files);
    }
  }

  onGalleryDragOver(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.galleryDragging.set(true);
  }

  onGalleryDragLeave(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.galleryDragging.set(false);
  }

  onGalleryDrop(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.galleryDragging.set(false);
    const files = event.dataTransfer?.files ? Array.from(event.dataTransfer.files) : [];
    if (files.length > 0) {
      void this.uploadMultipleGalleryFiles(files);
    }
  }

  async uploadMultipleGalleryFiles(files: readonly File[]): Promise<void> {
    if (files.length === 0 || this.galleryUploading()) return;

    this.galleryUploading.set(true);
    let successCount = 0;

    try {
      for (let i = 0; i < files.length; i++) {
        const file = files[i];
        this.galleryUploadPercent.set(Math.round((i / files.length) * 100));
        this.galleryUploadStatusText.set(
          this.isAr()
            ? `جاري رفع ${i + 1} من ${files.length}: ${file.name}`
            : `Uploading ${i + 1} of ${files.length}: ${file.name}`
        );

        try {
          const uploaded = await this.uploadSingleFileAsPromise(file, (pct) => {
            const overall = Math.round(((i + pct / 100) / files.length) * 100);
            this.galleryUploadPercent.set(overall);
          });

          if (uploaded) {
            const kind = this.resolveKind(uploaded.mediaKind, uploaded.publicUrl);
            this.appendGalleryItem(uploaded.publicUrl, kind);
            if (!this.primaryImageUrl().trim() && kind === 'IMAGE') {
              this.primaryImageUrl.set(uploaded.publicUrl);
            }
            successCount++;
          }
        } catch (err: unknown) {
          if (err instanceof MediaUploadValidationError) {
            this.toast.error(`${file.name}: ${err.message}`);
          } else if (!(err instanceof HttpErrorResponse)) {
            this.toast.error(`${file.name}: ${this.i18n.translateError('VALIDATION_FAILED')}`);
          }
        }
      }

      if (successCount > 0) {
        this.toast.success(
          this.isAr()
            ? `تمت إضافة ${successCount} ملف/صور إلى معرض المنتج بنجاح`
            : `Added ${successCount} media file(s) to product gallery`
        );
      }
    } finally {
      this.galleryUploading.set(false);
      this.galleryUploadPercent.set(0);
      this.galleryUploadStatusText.set(null);
    }
  }

  private async uploadSingleFileAsPromise(
    file: File,
    onProgress: (pct: number) => void
  ): Promise<{ publicUrl: string; mediaKind: string } | null> {
    return new Promise((resolve, reject) => {
      let resultBody: { publicUrl: string; mediaKind: string } | null = null;
      this.api.uploadProductImage(file).subscribe({
        next: (evt) => {
          if (evt.status === 'progress') {
            onProgress(evt.percent);
          } else if (evt.status === 'done' && evt.body) {
            resultBody = evt.body;
          }
        },
        error: (e) => reject(e),
        complete: () => resolve(resultBody),
      });
    });
  }

  private appendGalleryItem(url: string, kind: 'IMAGE' | 'VIDEO' | 'AUDIO'): void {
    this.mediaGallery.update((list) => {
      if (list.some((item) => item.url === url)) {
        return list;
      }
      return [...list, { url, mediaKind: kind, sortOrder: list.length }];
    });
  }

  moveGalleryItem(index: number, delta: -1 | 1): void {
    const target = index + delta;
    const list = [...this.mediaGallery()];
    if (target < 0 || target >= list.length) return;
    const [moved] = list.splice(index, 1);
    list.splice(target, 0, moved);
    this.mediaGallery.set(list.map((item, idx) => ({ ...item, sortOrder: idx })));
  }

  setGalleryItemAsPrimary(item: AdminProductMediaDto): void {
    this.primaryImageUrl.set(item.url);
    this.toast.success(
      this.isAr() ? 'تم تعيين الملف كصورة رئيسية للمنتج' : 'Set as primary product cover'
    );
  }

  removeGalleryItem(index: number): void {
    this.mediaGallery.update((list) =>
      list.filter((_, idx) => idx !== index).map((item, idx) => ({ ...item, sortOrder: idx }))
    );
  }

  clearPrimaryMedia(): void {
    this.primaryImageUrl.set('');
    this.selectedFileName.set(null);
    this.uploadPercent.set(0);
  }

  async onSubmit(): Promise<void> {
    const ar = this.isAr();
    const orig = Number.parseFloat(this.originalPrice());
    const promoRaw = this.promoPrice().trim();
    const promo = promoRaw.length > 0 ? Number.parseFloat(promoRaw) : null;

    if (!this.productId() && (!this.sku().trim() || !this.slug().trim())) {
      this.toast.warning(ar ? 'يرجى إدخال رمز المنتج (SKU) والـ Slug.' : 'Please enter both SKU and Slug.');
      return;
    }
    if (!this.nameAr().trim()) {
      this.toast.warning(ar ? 'يرجى إدخال اسم المنتج بالعربية.' : 'Please enter the Arabic product name.');
      return;
    }
    if (Number.isNaN(orig) || orig <= 0) {
      this.toast.warning(ar ? 'يجب أن يكون السعر الأصلي أكبر من صفر.' : 'Original price must be greater than 0.');
      return;
    }
    if (promo !== null && (Number.isNaN(promo) || promo <= 0 || promo >= orig)) {
      this.toast.warning(
        ar
          ? 'يجب أن يكون سعر العرض أكبر من صفر وأقل من السعر الأصلي.'
          : 'Promo price must be greater than 0 and less than the original price.'
      );
      return;
    }

    const normalizedGallery = this.mediaGallery().map((item, idx) => ({
      url: item.url,
      mediaKind: item.mediaKind,
      sortOrder: idx,
    }));

    this.saving.set(true);
    try {
      const id = this.productId();
      if (id) {
        await this.api.updateProduct(id, {
          categoryId: this.categoryId(),
          brandId: this.brandId(),
          nameAr: this.nameAr().trim(),
          nameEn: this.nameEn().trim() || null,
          shortDescriptionAr: this.shortDescriptionAr().trim() || null,
          shortDescriptionEn: this.shortDescriptionEn().trim() || null,
          descriptionAr: this.descriptionAr().trim() || null,
          descriptionEn: this.descriptionEn().trim() || null,
          specificationsAr: this.specificationsAr().trim() || null,
          specificationsEn: this.specificationsEn().trim() || null,
          originalPrice: orig,
          promoPrice: promo,
          currencyCode: this.currencyCode(),
          stockQuantity: Number(this.stockQuantity()),
          primaryImageUrl: this.primaryImageUrl().trim() || null,
          mediaGallery: normalizedGallery,
          expectedVersion: this.version(),
        });
      } else {
        await this.api.createProduct({
          sku: this.sku().trim(),
          slug: this.slug().trim(),
          categoryId: this.categoryId(),
          brandId: this.brandId(),
          nameAr: this.nameAr().trim(),
          nameEn: this.nameEn().trim() || null,
          shortDescriptionAr: this.shortDescriptionAr().trim() || null,
          shortDescriptionEn: this.shortDescriptionEn().trim() || null,
          descriptionAr: this.descriptionAr().trim() || null,
          descriptionEn: this.descriptionEn().trim() || null,
          specificationsAr: this.specificationsAr().trim() || null,
          specificationsEn: this.specificationsEn().trim() || null,
          originalPrice: orig,
          promoPrice: promo,
          currencyCode: this.currencyCode(),
          stockQuantity: Number(this.stockQuantity()),
          primaryImageUrl: this.primaryImageUrl().trim() || null,
          mediaGallery: normalizedGallery,
        });
      }
      this.toast.success(this.i18n.t('common.save'));
      await this.router.navigate(['/products']);
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.saving.set(false);
    }
  }

  private resolveKind(rawKind: string | undefined, url: string): 'IMAGE' | 'VIDEO' | 'AUDIO' {
    const up = (rawKind ?? '').toUpperCase();
    if (up === 'VIDEO' || up === 'AUDIO' || up === 'IMAGE') return up;
    const lower = url.toLowerCase();
    if (lower.endsWith('.mp4') || lower.endsWith('.webm') || lower.endsWith('.mov')) return 'VIDEO';
    if (lower.endsWith('.mp3') || lower.endsWith('.wav') || lower.endsWith('.ogg') || lower.endsWith('.m4a') || lower.endsWith('.aac')) return 'AUDIO';
    return 'IMAGE';
  }
}