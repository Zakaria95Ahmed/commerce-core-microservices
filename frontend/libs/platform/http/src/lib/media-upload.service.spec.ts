import { HttpXhrBackend } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import {
  MAX_AUDIO_BYTES,
  MAX_IMAGE_BYTES,
  MAX_VIDEO_BYTES,
  MediaUploadService,
  MediaUploadValidationError,
} from './media-upload.service';

function fakeFile(name: string, type: string, sizeBytes = 1024): File {
  const file = new File(['x'], name, { type });
  Object.defineProperty(file, 'size', { value: sizeBytes });
  return file;
}

describe('MediaUploadService (Multi-Format Validation)', () => {
  function createService(): MediaUploadService {
    TestBed.configureTestingModule({
      providers: [{ provide: HttpXhrBackend, useValue: {} }],
    });
    return TestBed.inject(MediaUploadService);
  }

  it('accepts extended image, audio, and video formats within limits', () => {
    const svc = createService();
    expect(() => svc.validateFile(fakeFile('hero.avif', 'image/avif', MAX_IMAGE_BYTES))).not.toThrow();
    expect(() => svc.validateFile(fakeFile('scan.tiff', 'image/tiff', 2048))).not.toThrow();
    expect(() => svc.validateFile(fakeFile('clip.mp3', 'audio/mpeg', MAX_AUDIO_BYTES))).not.toThrow();
    expect(() => svc.validateFile(fakeFile('voice.m4a', 'audio/x-m4a', 4096))).not.toThrow();
    expect(() => svc.validateFile(fakeFile('demo.webm', 'video/webm', MAX_VIDEO_BYTES))).not.toThrow();
    expect(() => svc.validateFile(fakeFile('reel.mov', '', 8192))).not.toThrow();
  });

  it('rejects SVG and prohibited executables strictly', () => {
    const svc = createService();
    expect(() => svc.validateFile(fakeFile('logo.svg', 'image/svg+xml'))).toThrowError(MediaUploadValidationError);
    expect(() => svc.validateFile(fakeFile('payload.exe', 'application/octet-stream'))).toThrowError(MediaUploadValidationError);
  });

  it('rejects oversized image, audio, and video files', () => {
    const svc = createService();
    expect(() => svc.validateFile(fakeFile('big.png', 'image/png', MAX_IMAGE_BYTES + 1))).toThrowError(MediaUploadValidationError);
    expect(() => svc.validateFile(fakeFile('big.mp3', 'audio/mpeg', MAX_AUDIO_BYTES + 1))).toThrowError(MediaUploadValidationError);
    expect(() => svc.validateFile(fakeFile('big.mp4', 'video/mp4', MAX_VIDEO_BYTES + 1))).toThrowError(MediaUploadValidationError);
  });
});