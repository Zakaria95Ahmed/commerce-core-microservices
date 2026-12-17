import { resolveApiBaseUrl } from '@frontend/platform-http';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface StorefrontCategoryDto {
  readonly id: number;
  readonly slug: string;
  readonly name: string;
  readonly description: string | null;
  readonly sortOrder: number;
  readonly active: boolean;
}

export interface StorefrontProductMediaDto {
  readonly id?: string;
  readonly url: string;
  readonly mediaKind: 'IMAGE' | 'VIDEO' | 'AUDIO';
  readonly sortOrder: number;
}

export interface StorefrontProductFlagsDto {
  readonly bestDeal: boolean;
  readonly adOne: boolean;
  readonly featured: boolean;
  readonly trending: boolean;
}

export interface StorefrontProductDto {
  readonly id: string;
  readonly sku: string;
  readonly slug: string;
  readonly categoryId: number;
  readonly categorySlug: string;
  readonly categoryName: string;
  readonly name: string;
  readonly shortDescription: string | null;
  readonly description: string | null;
  readonly specifications: string | null;
  readonly originalPrice: number;
  readonly promoPrice: number | null;
  readonly effectivePrice: number;
  readonly currencyCode: string;
  readonly onPromo: boolean;
  readonly inStock: boolean;
  readonly stockQuantity: number;
  readonly primaryImageUrl: string | null;
  readonly mediaGallery?: readonly StorefrontProductMediaDto[];
  readonly flags: StorefrontProductFlagsDto;
}

export interface StorefrontProductPageDto {
  readonly items: readonly StorefrontProductDto[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

export interface StorefrontHomepageDto {
  readonly bestDeal: StorefrontProductDto | null;
  readonly adOne: StorefrontProductDto | null;
  readonly featured: readonly StorefrontProductDto[];
  readonly trending: readonly StorefrontProductDto[];
  readonly categories: readonly StorefrontCategoryDto[];
}

const API_BASE = resolveApiBaseUrl();

@Injectable({ providedIn: 'root' })
export class StorefrontCatalogApiService {
  private readonly http = inject(HttpClient);

  resolveMediaUrl(url: string | null | undefined): string | null {
    if (!url) {
      return null;
    }
    if (url.startsWith('http://') || url.startsWith('https://')) {
      return url;
    }
    return `${API_BASE}${url.startsWith('/') ? '' : '/'}${url}`;
  }

  getHomepage(): Promise<StorefrontHomepageDto> {
    return firstValueFrom(
      this.http.get<StorefrontHomepageDto>(`${API_BASE}/api/v1/catalog/homepage`)
    );
  }

  listCategories(): Promise<readonly StorefrontCategoryDto[]> {
    return firstValueFrom(
      this.http.get<readonly StorefrontCategoryDto[]>(`${API_BASE}/api/v1/catalog/categories`)
    );
  }

  searchProducts(filters: {
    q?: string;
    category?: string;
    onPromo?: boolean;
    page?: number;
    size?: number;
  }): Promise<StorefrontProductPageDto> {
    let params = new HttpParams()
      .set('page', String(filters.page ?? 0))
      .set('size', String(filters.size ?? 24));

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
      this.http.get<StorefrontProductPageDto>(`${API_BASE}/api/v1/catalog/products`, { params })
    );
  }

  getProductBySlug(slug: string): Promise<StorefrontProductDto> {
    return firstValueFrom(
      this.http.get<StorefrontProductDto>(
        `${API_BASE}/api/v1/catalog/products/${encodeURIComponent(slug)}`
      )
    );
  }
}