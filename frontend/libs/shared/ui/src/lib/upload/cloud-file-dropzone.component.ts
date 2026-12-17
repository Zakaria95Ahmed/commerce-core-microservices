import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';

@Component({
  selector: 'ui-cloud-file-dropzone',
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: [`
    .cz-dropzone {
      border: 2px dashed color-mix(in srgb, var(--color-border) 85%, #e14949 15%);
      background: color-mix(in srgb, var(--color-surface) 88%, transparent);
      transition: border-color 0.18s ease, background-color 0.18s ease, box-shadow 0.18s ease;
    }
    .cz-dropzone:hover,
    .cz-dropzone.is-dragging {
      border-color: #e14949;
      background: color-mix(in srgb, #fe696a 7%, var(--color-surface));
      box-shadow: 0 8px 24px -12px rgba(225, 73, 73, 0.35);
    }
    .cz-upload-icon {
      transition: transform 0.2s ease;
    }
    .cz-dropzone:hover .cz-upload-icon,
    .cz-dropzone.is-dragging .cz-upload-icon {
      transform: translateY(-4px) scale(1.04);
    }
  `],
  template: `
    <div class="rounded-2xl border border-[var(--color-border)] bg-[var(--color-card)] p-4 sm:p-5 space-y-3.5 text-start">
      <div class="flex flex-wrap items-start justify-between gap-2">
        <div class="space-y-0.5">
          <p class="text-sm font-extrabold text-[var(--color-text)]">{{ label() }}</p>
          <p class="text-[11px] text-[var(--color-text-muted)]">{{ resolvedHint() }}</p>
        </div>
        @if (previewUrl() && !uploading()) {
          <button
            type="button"
            class="h-8 px-3 rounded-lg border border-rose-400/40 bg-rose-500/10 hover:bg-rose-500/15 text-rose-600 dark:text-rose-300 text-xs font-bold cursor-pointer"
            (click)="clearSelected.emit()"
          >
            {{ isAr() ? 'إزالة الملف' : 'Remove' }}
          </button>
        }
      </div>

      <label
        class="cz-dropzone rounded-xl px-4 py-7 flex flex-col items-center justify-center text-center gap-3 cursor-pointer select-none"
        [class.is-dragging]="isDragging()"
        [class.opacity-60]="uploading()"
        (dragover)="onDragOver($event)"
        (dragleave)="isDragging.set(false)"
        (drop)="onDrop($event)"
      >
        <input
          type="file"
          class="sr-only"
          [accept]="accept()"
          [disabled]="uploading()"
          (change)="onFileInput($event)"
        />

        <!-- Soft-tinted Cloud with Bold Upward Arrow entering into it -->
        <div class="cz-upload-icon">
          <svg
            class="w-16 h-14"
            viewBox="0 0 80 68"
            fill="none"
            xmlns="http://www.w3.org/2000/svg"
            aria-hidden="true"
          >
            <path
              d="M21 51H59.5C67.5 51 74 44.8 74 37C74 29.8 68.5 23.9 61.4 23.1C59.3 13.3 50.6 6 40 6C31.3 6 23.8 11 20.3 18.4C19.3 18.1 18.2 18 17 18C10.9 18 6 22.9 6 29C6 30.2 6.2 31.3 6.5 32.3C3.8 34.8 2 38.4 2 42.5C2 47.2 5.8 51 10.5 51H21Z"
              class="fill-rose-500/20 stroke-rose-500 dark:fill-rose-400/20 dark:stroke-rose-400"
              stroke-width="3.2"
              stroke-linecap="round"
              stroke-linejoin="round"
            />
            <path
              d="M40 24L27.5 38.5H34.5V60H45.5V38.5H52.5L40 24Z"
              class="fill-white dark:fill-slate-900 stroke-rose-500 dark:stroke-rose-400"
              stroke-width="3.2"
              stroke-linejoin="round"
            />
          </svg>
        </div>

        <div class="space-y-1">
          <p class="text-sm font-bold text-[var(--color-text)]">
            {{ isAr() ? 'اسحب الملف وأفلته هنا للرفع، أو انقر للاختيار' : 'Drag and drop file here to upload, or click to browse' }}
          </p>
          <p class="text-[11px] text-[var(--color-text-muted)]">
            {{ selectedFileName() || (isAr() ? 'يدعم الصور المتعددة، الصوتيات، والفيديو' : 'Supports images, audio, and video files') }}
          </p>
        </div>

        <span class="mt-1 h-9 px-4 rounded-lg bg-rose-500 hover:bg-rose-600 text-white text-xs font-bold inline-flex items-center gap-2 shadow-xs">
          <span>{{ isAr() ? 'اختيار ملف من الجهاز' : 'Choose File' }}</span>
        </span>
      </label>

      @if (uploading()) {
        <div class="space-y-1.5">
          <div class="flex items-center justify-between text-xs font-bold text-rose-600 dark:text-rose-300">
            <span>{{ isAr() ? 'جاري رفع الملف...' : 'Uploading file...' }}</span>
            <span class="numeric-isolate">{{ progress() }}%</span>
          </div>
          <div class="w-full h-2 rounded-full bg-[var(--color-border)] overflow-hidden">
            <div class="h-full bg-rose-500 transition-all duration-150" [style.width.%]="progress()"></div>
          </div>
        </div>
      }

      @if (previewUrl()) {
        <div class="p-3 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] flex flex-col sm:flex-row sm:items-center gap-3">
          @if (mediaKind() === 'AUDIO') {
            <audio controls [src]="previewUrl()!" class="w-full max-w-md h-10"></audio>
          } @else if (mediaKind() === 'VIDEO') {
            <video controls [src]="previewUrl()!" class="w-48 h-28 rounded-lg border border-[var(--color-border)] bg-black object-cover"></video>
          } @else {
            <div class="w-20 h-20 rounded-xl border border-[var(--color-border)] bg-[var(--color-card)] p-1.5 flex items-center justify-center overflow-hidden shrink-0">
              <img [src]="previewUrl()!" [alt]="label()" class="max-h-16 w-auto object-contain" />
            </div>
          }
          <div class="min-w-0 space-y-0.5">
            <p class="text-xs font-bold text-emerald-600 dark:text-emerald-400">
              {{ isAr() ? 'تم رفع الملف وجاهز للحفظ' : 'File uploaded and ready to save' }}
            </p>
            <p class="text-[11px] font-mono text-[var(--color-text-muted)] break-all numeric-isolate" dir="ltr">
              {{ previewUrl() }}
            </p>
          </div>
        </div>
      }
    </div>
  `,
})
export class CloudFileDropzoneComponent {
  readonly label = input.required<string>();
  readonly locale = input<'ar' | 'en'>('ar');
  readonly accept = input<string>(
    'image/png,image/jpeg,image/webp,image/gif,image/avif,image/bmp,image/tiff,audio/mpeg,audio/wav,audio/ogg,audio/mp4,audio/aac,video/mp4,video/webm,video/quicktime'
  );
  readonly hintText = input<string | null>(null);
  readonly previewUrl = input<string | null>(null);
  readonly selectedFileName = input<string | null>(null);
  readonly uploading = input<boolean>(false);
  readonly progress = input<number>(0);

  readonly fileSelected = output<File>();
  readonly clearSelected = output<void>();

  readonly isDragging = signal<boolean>(false);
  readonly isAr = computed(() => this.locale() === 'ar');

  readonly resolvedHint = computed(() => {
    if (this.hintText()) return this.hintText()!;
    return this.isAr()
      ? 'الصيغ المدعومة: PNG, JPG, WEBP, GIF, AVIF, BMP, TIFF • MP3, WAV, OGG, M4A • MP4, WEBM, MOV (حتى 100MB)'
      : 'Supported: PNG, JPG, WEBP, GIF, AVIF, BMP, TIFF • MP3, WAV, OGG, M4A • MP4, WEBM, MOV (Max 100MB)';
  });

  readonly mediaKind = computed<'IMAGE' | 'AUDIO' | 'VIDEO'>(() => {
    const raw = (this.previewUrl() || this.selectedFileName() || '').toLowerCase();
    if (/\.(mp3|wav|ogg|oga|m4a|aac)(\?|#|$)/.test(raw)) return 'AUDIO';
    if (/\.(mp4|webm|mov)(\?|#|$)/.test(raw)) return 'VIDEO';
    return 'IMAGE';
  });

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    if (!this.uploading()) {
      this.isDragging.set(true);
    }
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.isDragging.set(false);
    if (this.uploading()) return;
    const file = event.dataTransfer?.files?.[0];
    if (file) {
      this.fileSelected.emit(file);
    }
  }

  onFileInput(event: Event): void {
    const inputEl = event.target as HTMLInputElement;
    const file = inputEl.files?.[0];
    if (file) {
      this.fileSelected.emit(file);
      inputEl.value = '';
    }
  }
}