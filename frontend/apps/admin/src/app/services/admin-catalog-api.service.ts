import { resolveApiBaseUrl } from '@frontend/platform-http';
import {
  HttpClient,
  HttpEvent,
  HttpEventType,
  HttpParams,
  HttpRequest,
  HttpResponse,
  HttpUploadProgressEvent,
} from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { MediaUploadService, UploadProgressEvent } from '@frontend/platform-http';
import { Observable, filter, firstValueFrom, map, throwError } from 'rxjs';

export interface AdminCategoryDto {
  readonly id: number;
  readonly slug: string;
  readonly name: string;
  readonly description: string | null;
  readonly nameAr: string;
  readonly nameEn: string | null;
  readonly descriptionAr?: string | null;
  readonly descriptionEn?: string | null;
  readonly sortOrder: number;
  readonly active: boolean;
  readonly deleted?: boolean;
  readonly deletedAt?: string | null;
}

export interface SaveCategoryPayload {
  readonly slug: string;
  readonly nameAr: string;
  readonly descriptionAr?: string | null;
  readonly nameEn?: string | null;
  readonly descriptionEn?: string | null;
  readonly sortOrder: number;
  readonly active: boolean;
}

export interface AdminBrandDto {
  readonly id: number;
  readonly slug: string;
  readonly name: string;
  readonly description: string | null;
  readonly nameAr: string;
  readonly nameEn: string | null;
  readonly descriptionAr: string | null;
  readonly descriptionEn: string | null;
  readonly logoUrl: string | null;
  readonly websiteUrl: string | null;
  readonly sortOrder: number;
  readonly active: boolean;
  readonly deleted: boolean;
  readonly deletedAt: string | null;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface SaveBrandPayload {
  readonly slug: string;
  readonly nameAr: string;
  readonly nameEn?: string | null;
  readonly descriptionAr?: string | null;
  readonly descriptionEn?: string | null;
  readonly logoUrl?: string | null;
  readonly websiteUrl?: string | null;
  readonly sortOrder: number;
  readonly active: boolean;
}

export interface AdminProductMediaDto {
  readonly id?: string;
  readonly url: string;
  readonly mediaKind: 'IMAGE' | 'VIDEO' | 'AUDIO';
  readonly sortOrder: number;
}

export interface ProductFlagsDto {
  readonly bestDeal: boolean;
  readonly adOne: boolean;
  readonly featured: boolean;
  readonly trending: boolean;
}

export interface AdminProductDto {
  readonly id: string;
  readonly sku: string;
  readonly slug: string;
  readonly categoryId: number;
  readonly categorySlug: string;
  readonly categoryName: string;
  readonly brandId?: number | null;
  readonly brandSlug?: string | null;
  readonly brandName?: string | null;
  readonly name: string;
  readonly shortDescription: string | null;
  readonly description: string | null;
  readonly specifications: string | null;
  readonly nameAr: string;
  readonly nameEn: string | null;
  readonly shortDescriptionAr: string | null;
  readonly shortDescriptionEn: string | null;
  readonly descriptionAr: string | null;
  readonly descriptionEn: string | null;
  readonly specificationsAr: string | null;
  readonly specificationsEn: string | null;
  readonly originalPrice: number;
  readonly promoPrice: number | null;
  readonly effectivePrice: number;
  readonly currencyCode: string;
  readonly onPromo: boolean;
  readonly inStock: boolean;
  readonly stockQuantity: number;
  readonly primaryImageUrl: string | null;
  readonly mediaGallery?: readonly AdminProductMediaDto[];
  readonly flags: ProductFlagsDto;
  readonly active: boolean;
  readonly deleted: boolean;
  readonly deletedAt: string | null;
  readonly version: number;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface AdminProductPageDto {
  readonly items: readonly AdminProductDto[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

export interface SaveProductPayload {
  readonly sku?: string;
  readonly slug?: string;
  readonly categoryId: number;
  readonly brandId?: number | null;
  readonly nameAr: string;
  readonly shortDescriptionAr?: string | null;
  readonly descriptionAr?: string | null;
  readonly specificationsAr?: string | null;
  readonly nameEn?: string | null;
  readonly shortDescriptionEn?: string | null;
  readonly descriptionEn?: string | null;
  readonly specificationsEn?: string | null;
  readonly originalPrice: number;
  readonly promoPrice?: number | null;
  readonly currencyCode: string;
  readonly stockQuantity: number;
  readonly primaryImageUrl?: string | null;
  readonly mediaGallery?: readonly AdminProductMediaDto[];
  readonly expectedVersion?: number;
}

export interface AdminHeroSliderDto {
  readonly id: string;
  readonly badge: string | null;
  readonly title: string;
  readonly subtitle: string | null;
  readonly ctaLabel: string | null;
  readonly badgeAr: string | null;
  readonly badgeEn: string | null;
  readonly titleAr: string;
  readonly titleEn: string | null;
  readonly subtitleAr: string | null;
  readonly subtitleEn: string | null;
  readonly ctaLabelAr: string | null;
  readonly ctaLabelEn: string | null;
  readonly ctaUrl: string | null;
  readonly imageUrl: string | null;
  readonly backgroundColor: string | null;
  readonly sortOrder: number;
  readonly active: boolean;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface SaveHeroSliderPayload {
  readonly badgeAr?: string | null;
  readonly badgeEn?: string | null;
  readonly titleAr: string;
  readonly titleEn?: string | null;
  readonly subtitleAr?: string | null;
  readonly subtitleEn?: string | null;
  readonly ctaLabelAr?: string | null;
  readonly ctaLabelEn?: string | null;
  readonly ctaUrl?: string | null;
  readonly imageUrl?: string | null;
  readonly backgroundColor?: string | null;
  readonly sortOrder: number;
  readonly active: boolean;
}

export interface UploadedMediaDto {
  readonly id: string;
  readonly originalFilename: string;
  readonly storedFilename: string;
  readonly publicUrl: string;
  readonly mimeType: string;
  readonly mediaKind: string;
  readonly sizeBytes: number;
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class AdminCatalogApiService {
  private readonly http = inject(HttpClient);
  private readonly mediaUpload = inject(MediaUploadService);

  readonly mediaOrigin = API_BASE;

  resolveMediaUrl(url: string | null | undefined): string | null {
    if (!url) {
      return null;
    }
    if (url.startsWith('http://') || url.startsWith('https://')) {
      return url;
    }
    return `${API_BASE}${url.startsWith('/') ? '' : '/'}${url}`;
  }

  // ---------- Categories ----------

  listCategories(): Promise<readonly AdminCategoryDto[]> {
    return firstValueFrom(
      this.http.get<readonly AdminCategoryDto[]>(`${API_BASE}/api/v1/admin/catalog/categories`)
    );
  }

  listTrashedCategories(): Promise<readonly AdminCategoryDto[]> {
    return firstValueFrom(
      this.http.get<readonly AdminCategoryDto[]>(`${API_BASE}/api/v1/admin/catalog/categories/trash`)
    );
  }

  getCategory(id: number): Promise<AdminCategoryDto> {
    return firstValueFrom(
      this.http.get<AdminCategoryDto>(`${API_BASE}/api/v1/admin/catalog/categories/${id}`)
    );
  }

  createCategory(payload: SaveCategoryPayload): Promise<AdminCategoryDto> {
    return firstValueFrom(
      this.http.post<AdminCategoryDto>(`${API_BASE}/api/v1/admin/catalog/categories`, payload)
    );
  }

  updateCategory(id: number, payload: SaveCategoryPayload): Promise<AdminCategoryDto> {
    return firstValueFrom(
      this.http.put<AdminCategoryDto>(`${API_BASE}/api/v1/admin/catalog/categories/${id}`, payload)
    );
  }

  updateCategoryStatus(id: number, active: boolean): Promise<AdminCategoryDto> {
    return firstValueFrom(
      this.http.patch<AdminCategoryDto>(`${API_BASE}/api/v1/admin/catalog/categories/${id}/status`, { active })
    );
  }

  softDeleteCategory(id: number): Promise<void> {
    return firstValueFrom(
      this.http.delete<void>(`${API_BASE}/api/v1/admin/catalog/categories/${id}`)
    );
  }

  restoreCategory(id: number): Promise<AdminCategoryDto> {
    return firstValueFrom(
      this.http.post<AdminCategoryDto>(`${API_BASE}/api/v1/admin/catalog/categories/${id}/restore`, {})
    );
  }

  hardDeleteCategory(id: number, confirmName: string, confirmPassword: string): Promise<void> {
    return firstValueFrom(
      this.http.post<void>(`${API_BASE}/api/v1/admin/catalog/categories/${id}/hard-delete`, {
        confirmName,
        confirmPassword,
      })
    );
  }

  // ---------- Brands ----------

  listBrands(): Promise<readonly AdminBrandDto[]> {
    return firstValueFrom(
      this.http.get<readonly AdminBrandDto[]>(`${API_BASE}/api/v1/admin/catalog/brands`)
    );
  }

  listTrashedBrands(): Promise<readonly AdminBrandDto[]> {
    return firstValueFrom(
      this.http.get<readonly AdminBrandDto[]>(`${API_BASE}/api/v1/admin/catalog/brands/trash`)
    );
  }

  getBrand(id: number): Promise<AdminBrandDto> {
    return firstValueFrom(
      this.http.get<AdminBrandDto>(`${API_BASE}/api/v1/admin/catalog/brands/${id}`)
    );
  }

  createBrand(payload: SaveBrandPayload): Promise<AdminBrandDto> {
    return firstValueFrom(
      this.http.post<AdminBrandDto>(`${API_BASE}/api/v1/admin/catalog/brands`, payload)
    );
  }

  updateBrand(id: number, payload: SaveBrandPayload): Promise<AdminBrandDto> {
    return firstValueFrom(
      this.http.put<AdminBrandDto>(`${API_BASE}/api/v1/admin/catalog/brands/${id}`, payload)
    );
  }

  updateBrandStatus(id: number, active: boolean): Promise<AdminBrandDto> {
    return firstValueFrom(
      this.http.patch<AdminBrandDto>(`${API_BASE}/api/v1/admin/catalog/brands/${id}/status`, { active })
    );
  }

  softDeleteBrand(id: number): Promise<void> {
    return firstValueFrom(
      this.http.delete<void>(`${API_BASE}/api/v1/admin/catalog/brands/${id}`)
    );
  }

  restoreBrand(id: number): Promise<AdminBrandDto> {
    return firstValueFrom(
      this.http.post<AdminBrandDto>(`${API_BASE}/api/v1/admin/catalog/brands/${id}/restore`, {})
    );
  }

  hardDeleteBrand(id: number, confirmName: string, confirmPassword: string): Promise<void> {
    return firstValueFrom(
      this.http.post<void>(`${API_BASE}/api/v1/admin/catalog/brands/${id}/hard-delete`, {
        confirmName,
        confirmPassword,
      })
    );
  }

  // ---------- Products ----------

  listProducts(filters: {
    q?: string;
    category?: string;
    onPromo?: boolean;
    page?: number;
    size?: number;
  }): Promise<AdminProductPageDto> {
    let params = new HttpParams()
      .set('page', String(filters.page ?? 0))
      .set('size', String(filters.size ?? 50));

    if (filters.q && filters.q.trim().length > 0) {
      params = params.set('q', filters.q.trim());
    }
    if (filters.category && filters.category.trim().length > 0) {
      params = params.set('category', filters.category.trim());
    }
    if (filters.onPromo) {
      params = params.set('onPromo', 'true');
    }

    return firstValueFrom(
      this.http.get<AdminProductPageDto>(`${API_BASE}/api/v1/admin/catalog/products`, { params })
    );
  }

  listTrash(q = '', page = 0, size = 50): Promise<AdminProductPageDto> {
    let params = new HttpParams().set('page', String(page)).set('size', String(size));
    if (q.trim().length > 0) {
      params = params.set('q', q.trim());
    }
    return firstValueFrom(
      this.http.get<AdminProductPageDto>(`${API_BASE}/api/v1/admin/catalog/products/trash`, { params })
    );
  }

  getProduct(id: string): Promise<AdminProductDto> {
    return firstValueFrom(
      this.http.get<AdminProductDto>(`${API_BASE}/api/v1/admin/catalog/products/${id}`)
    );
  }

  createProduct(payload: SaveProductPayload): Promise<AdminProductDto> {
    return firstValueFrom(
      this.http.post<AdminProductDto>(`${API_BASE}/api/v1/admin/catalog/products`, payload)
    );
  }

  updateProduct(id: string, payload: SaveProductPayload): Promise<AdminProductDto> {
    return firstValueFrom(
      this.http.put<AdminProductDto>(`${API_BASE}/api/v1/admin/catalog/products/${id}`, payload)
    );
  }

  updateFlags(id: string, flags: ProductFlagsDto): Promise<AdminProductDto> {
    return firstValueFrom(
      this.http.patch<AdminProductDto>(`${API_BASE}/api/v1/admin/catalog/products/${id}/flags`, flags)
    );
  }

  updateProductStatus(id: string, active: boolean): Promise<AdminProductDto> {
    return firstValueFrom(
      this.http.patch<AdminProductDto>(`${API_BASE}/api/v1/admin/catalog/products/${id}/status`, { active })
    );
  }

  softDeleteProduct(id: string): Promise<void> {
    return firstValueFrom(
      this.http.delete<void>(`${API_BASE}/api/v1/admin/catalog/products/${id}`)
    );
  }

  restoreProduct(id: string): Promise<AdminProductDto> {
    return firstValueFrom(
      this.http.post<AdminProductDto>(`${API_BASE}/api/v1/admin/catalog/products/${id}/restore`, {})
    );
  }

  hardDeleteProduct(id: string, confirmProductName: string, confirmPassword: string): Promise<void> {
    return firstValueFrom(
      this.http.post<void>(`${API_BASE}/api/v1/admin/catalog/products/${id}/hard-delete`, {
        confirmProductName,
        confirmPassword,
      })
    );
  }

  // ---------- Hero Sliders ----------

  listSliders(): Promise<readonly AdminHeroSliderDto[]> {
    return firstValueFrom(
      this.http.get<readonly AdminHeroSliderDto[]>(`${API_BASE}/api/v1/admin/catalog/sliders`)
    );
  }

  createSlider(payload: SaveHeroSliderPayload): Promise<AdminHeroSliderDto> {
    return firstValueFrom(
      this.http.post<AdminHeroSliderDto>(`${API_BASE}/api/v1/admin/catalog/sliders`, payload)
    );
  }

  updateSlider(id: string, payload: SaveHeroSliderPayload): Promise<AdminHeroSliderDto> {
    return firstValueFrom(
      this.http.put<AdminHeroSliderDto>(`${API_BASE}/api/v1/admin/catalog/sliders/${id}`, payload)
    );
  }

  updateSliderStatus(id: string, active: boolean): Promise<AdminHeroSliderDto> {
    return firstValueFrom(
      this.http.patch<AdminHeroSliderDto>(`${API_BASE}/api/v1/admin/catalog/sliders/${id}/status`, { active })
    );
  }

  deleteSlider(id: string): Promise<void> {
    return firstValueFrom(
      this.http.delete<void>(`${API_BASE}/api/v1/admin/catalog/sliders/${id}`)
    );
  }

  uploadProductImage(file: File): Observable<UploadProgressEvent<UploadedMediaDto>> {
    try {
      this.mediaUpload.validateFile(file);
    } catch (validationError) {
      return throwError(() => validationError);
    }

    const formData = new FormData();
    formData.append('file', file, file.name);

    const request = new HttpRequest('POST', `${API_BASE}/api/v1/admin/media`, formData, {
      reportProgress: true,
    });

    return this.http.request<UploadedMediaDto>(request).pipe(
      filter(
        (
          event: HttpEvent<UploadedMediaDto>
        ): event is HttpUploadProgressEvent | HttpResponse<UploadedMediaDto> =>
          event.type === HttpEventType.UploadProgress ||
          event.type === HttpEventType.Response
      ),
      map(
        (
          event: HttpUploadProgressEvent | HttpResponse<UploadedMediaDto>
        ): UploadProgressEvent<UploadedMediaDto> => {
          if (event.type === HttpEventType.UploadProgress) {
            const total = event.total && event.total > 0 ? event.total : file.size;
            const percent =
              total > 0 ? Math.min(100, Math.round((event.loaded / total) * 100)) : 0;
            return { status: 'progress', percent };
          }
          return { status: 'done', body: event.body };
        }
      )
    );
  }
}