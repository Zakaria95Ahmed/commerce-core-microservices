import {
  HttpClient,
  HttpEvent,
  HttpEventType,
  HttpRequest,
  HttpResponse,
  HttpUploadProgressEvent,
  HttpXhrBackend,
} from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, filter, map, throwError } from 'rxjs';

export const MAX_IMAGE_BYTES = 15 * 1024 * 1024;  // 15MB
export const MAX_AUDIO_BYTES = 25 * 1024 * 1024;  // 25MB
export const MAX_VIDEO_BYTES = 100 * 1024 * 1024; // 100MB

const ALLOWED_IMAGE_MIMES = new Set([
  'image/jpeg',
  'image/png',
  'image/webp',
  'image/gif',
  'image/avif',
  'image/bmp',
  'image/tiff',
]);

const ALLOWED_AUDIO_MIMES = new Set([
  'audio/mpeg',
  'audio/wav',
  'audio/ogg',
  'audio/mp4',
  'audio/aac',
]);

const ALLOWED_VIDEO_MIMES = new Set([
  'video/mp4',
  'video/webm',
  'video/quicktime',
]);

const PROHIBITED_EXTENSIONS = [
  '.svg',
  '.svgz',
  '.exe',
  '.sh',
  '.bat',
  '.ps1',
  '.js',
  '.html',
  '.htm',
];

const EXTENSION_TO_MIME: Readonly<Record<string, string>> = {
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.jfif': 'image/jpeg',
  '.png': 'image/png',
  '.webp': 'image/webp',
  '.gif': 'image/gif',
  '.avif': 'image/avif',
  '.bmp': 'image/bmp',
  '.tif': 'image/tiff',
  '.tiff': 'image/tiff',
  '.mp3': 'audio/mpeg',
  '.wav': 'audio/wav',
  '.ogg': 'audio/ogg',
  '.oga': 'audio/ogg',
  '.m4a': 'audio/mp4',
  '.aac': 'audio/aac',
  '.mp4': 'video/mp4',
  '.webm': 'video/webm',
  '.mov': 'video/quicktime',
};

function normalizeMime(rawMime: string, lowerName: string): string {
  const clean = (rawMime || '').trim().toLowerCase();
  if (clean && clean !== 'application/octet-stream') {
    switch (clean) {
      case 'image/jpg':
      case 'image/pjpeg':
        return 'image/jpeg';
      case 'audio/mp3':
        return 'audio/mpeg';
      case 'audio/x-wav':
      case 'audio/wave':
        return 'audio/wav';
      case 'audio/x-m4a':
      case 'audio/m4a':
        return 'audio/mp4';
      default:
        return clean;
    }
  }
  const dotIdx = lowerName.lastIndexOf('.');
  if (dotIdx >= 0) {
    return EXTENSION_TO_MIME[lowerName.slice(dotIdx)] ?? clean;
  }
  return clean;
}

export type UploadProgressEvent<T> =
  | { readonly status: 'progress'; readonly percent: number }
  | { readonly status: 'done'; readonly body: T | null };

export class MediaUploadValidationError extends Error {
  constructor(
    readonly code: 'SVG_FORBIDDEN' | 'UNSUPPORTED_MEDIA_TYPE' | 'FILE_TOO_LARGE',
    message: string
  ) {
    super(message);
    this.name = 'MediaUploadValidationError';
  }
}

/**
 * Uses HttpXhrBackend explicitly so per-file upload progress events work reliably
 * even when the application configures provideHttpClient(withFetch()) for SSR.
 */
@Injectable({ providedIn: 'root' })
export class MediaUploadService {
  private readonly xhrBackend = inject(HttpXhrBackend);
  private readonly xhrHttp = new HttpClient(this.xhrBackend);

  validateFile(file: File): void {
    const lowerName = file.name.toLowerCase();
    if (
      file.type.toLowerCase() === 'image/svg+xml' ||
      lowerName.endsWith('.svg') ||
      lowerName.endsWith('.svgz')
    ) {
      throw new MediaUploadValidationError(
        'SVG_FORBIDDEN',
        'SVG uploads are prohibited by security policy.'
      );
    }

    if (PROHIBITED_EXTENSIONS.some((ext) => lowerName.endsWith(ext))) {
      throw new MediaUploadValidationError(
        'UNSUPPORTED_MEDIA_TYPE',
        'This file extension is prohibited by security policy.'
      );
    }

    const resolvedMime = normalizeMime(file.type, lowerName);

    if (ALLOWED_IMAGE_MIMES.has(resolvedMime)) {
      if (file.size > MAX_IMAGE_BYTES) {
        throw new MediaUploadValidationError(
          'FILE_TOO_LARGE',
          'Image exceeds maximum allowed size of 15MB.'
        );
      }
      return;
    }

    if (ALLOWED_AUDIO_MIMES.has(resolvedMime)) {
      if (file.size > MAX_AUDIO_BYTES) {
        throw new MediaUploadValidationError(
          'FILE_TOO_LARGE',
          'Audio file exceeds maximum allowed size of 25MB.'
        );
      }
      return;
    }

    if (ALLOWED_VIDEO_MIMES.has(resolvedMime)) {
      if (file.size > MAX_VIDEO_BYTES) {
        throw new MediaUploadValidationError(
          'FILE_TOO_LARGE',
          'Video exceeds maximum allowed size of 100MB.'
        );
      }
      return;
    }

    throw new MediaUploadValidationError(
      'UNSUPPORTED_MEDIA_TYPE',
      `Unsupported media MIME type: ${file.type || 'unknown'}`
    );
  }

  uploadFile<T>(
    url: string,
    file: File,
    fieldName = 'file'
  ): Observable<UploadProgressEvent<T>> {
    try {
      this.validateFile(file);
    } catch (validationError) {
      return throwError(() => validationError);
    }

    const formData = new FormData();
    formData.append(fieldName, file, file.name);

    const request = new HttpRequest('POST', url, formData, {
      reportProgress: true,
    });

    return this.xhrHttp.request<T>(request).pipe(
      filter(
        (
          event: HttpEvent<T>
        ): event is HttpUploadProgressEvent | HttpResponse<T> =>
          event.type === HttpEventType.UploadProgress ||
          event.type === HttpEventType.Response
      ),
      map(
        (
          event: HttpEvent<T>
        ): UploadProgressEvent<T> => {
          if (event.type === HttpEventType.UploadProgress) {
            const total =
              event.total && event.total > 0 ? event.total : file.size;
            const percent =
              total > 0
                ? Math.min(100, Math.round((event.loaded / total) * 100))
                : 0;
            return { status: 'progress', percent };
          }
          return { status: 'done', body: (event as HttpResponse<T>).body };
        }
      )
    );
  }
}