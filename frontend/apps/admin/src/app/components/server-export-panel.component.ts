import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminServerExportService,
  ServerExportFormat,
  ServerExportJobDto,
  ServerExportReportType,
} from '../services/admin-server-export.service';

interface ReportTypeOption {
  readonly code: ServerExportReportType;
  readonly labelAr: string;
  readonly labelEn: string;
  readonly permission: string;
}

const REPORT_OPTIONS: readonly ReportTypeOption[] = [
  { code: 'ORDERS', labelAr: 'الطلبات (Orders)', labelEn: 'Orders', permission: 'order:export' },
  { code: 'PRODUCTS', labelAr: 'المنتجات (Products)', labelEn: 'Products', permission: 'product:export' },
  { code: 'CUSTOMERS', labelAr: 'العملاء (Customers)', labelEn: 'Customers', permission: 'crm:read' },
  { code: 'PAYMENTS', labelAr: 'المدفوعات (Payments)', labelEn: 'Payments', permission: 'order:export' },
];

@Component({
  selector: 'admin-server-export-panel',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (allowedReportOptions().length > 0) {
      <section class="p-5 rounded-2xl border border-[var(--color-border)] bg-[var(--color-card)] space-y-5 text-start">
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div class="space-y-1">
            <h2 class="text-base font-extrabold text-[var(--color-text)]">
              {{ isAr() ? 'مركز التصدير الخادمي للتقارير (XLSX / DOCX / PDF / CSV)' : 'Server-Side Report Export Center (XLSX / DOCX / PDF / CSV)' }}
            </h2>
            <p class="text-xs text-[var(--color-text-muted)]">
              {{ isAr()
                ? 'توليد الملفات مباشرةً على الخادم بدعم كامل للعربية (RTL) والتدفق المتزامن أو الخلفي (Async) حتى 50,000+ صف.'
                : 'Generates reports on the server with full Arabic RTL/LTR layout and automatic sync/async streaming for large datasets.' }}
            </p>
          </div>
          <button
            type="button"
            class="h-9 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs font-bold hover:border-[#5254e8] cursor-pointer"
            [disabled]="loadingJobs()"
            (click)="loadJobs()"
          >
            {{ isAr() ? 'تحديث سجل المهام' : 'Refresh Jobs' }}
          </button>
        </div>

        <!-- Export Controls -->
        <div class="p-4 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)]/70 space-y-4">
          <div class="grid grid-cols-1 md:grid-cols-12 gap-3 items-end text-xs">
            <div class="md:col-span-4 space-y-1">
              <label for="exp-report-type" class="block font-bold text-[var(--color-text)]">
                {{ isAr() ? 'نوع التقرير' : 'Report Dataset' }}
              </label>
              <select
                id="exp-report-type"
                class="w-full h-10 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-card)] text-xs font-semibold"
                [value]="selectedReport()"
                (change)="selectedReport.set($any($event.target).value)"
              >
                @for (opt of allowedReportOptions(); track opt.code) {
                  <option [value]="opt.code">{{ isAr() ? opt.labelAr : opt.labelEn }}</option>
                }
              </select>
            </div>

            <div class="md:col-span-5 space-y-1">
              <label for="exp-search-q" class="block font-bold text-[var(--color-text)]">
                {{ isAr() ? 'تصفية اختيارية (كلمة بحث)' : 'Optional Filter Query' }}
              </label>
              <input
                id="exp-search-q"
                type="search"
                class="w-full h-10 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-card)] text-xs"
                [placeholder]="isAr() ? 'مثال: اسم منتج، بريد عميل، أو رقم طلب...' : 'e.g. product name, email, order #...'"
                [value]="searchQuery()"
                (input)="searchQuery.set($any($event.target).value)"
              />
            </div>

            <div class="md:col-span-3 flex items-center h-10">
              <label class="inline-flex items-center gap-2 cursor-pointer select-none font-semibold text-[var(--color-text-muted)]">
                <input
                  type="checkbox"
                  class="w-4 h-4 accent-[#5254e8]"
                  [checked]="forceAsync()"
                  (change)="forceAsync.set($any($event.target).checked)"
                />
                <span>{{ isAr() ? 'تشغيل خلفي (Async)' : 'Background (Async)' }}</span>
              </label>
            </div>
          </div>

          <div class="flex flex-wrap items-center gap-2.5 pt-1">
            <span class="text-xs font-bold text-[var(--color-text-muted)]">
              {{ isAr() ? 'تصدير بصيغة:' : 'Export as:' }}
            </span>

            <button
              type="button"
              [disabled]="busyFormat() !== null"
              class="h-9 px-3.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
              (click)="triggerExport('XLSX')"
            >
              <span>{{ busyFormat() === 'XLSX' ? '...' : 'Excel (.xlsx)' }}</span>
            </button>

            <button
              type="button"
              [disabled]="busyFormat() !== null"
              class="h-9 px-3.5 rounded-lg bg-blue-600 hover:bg-blue-700 text-white text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
              (click)="triggerExport('DOCX')"
            >
              <span>{{ busyFormat() === 'DOCX' ? '...' : 'Word (.docx)' }}</span>
            </button>

            <button
              type="button"
              [disabled]="busyFormat() !== null"
              class="h-9 px-3.5 rounded-lg bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
              (click)="triggerExport('PDF')"
            >
              <span>{{ busyFormat() === 'PDF' ? '...' : 'PDF (.pdf)' }}</span>
            </button>

            <button
              type="button"
              [disabled]="busyFormat() !== null"
              class="h-9 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-card)] hover:border-[#5254e8] text-[var(--color-text)] text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer disabled:opacity-50"
              (click)="triggerExport('CSV')"
            >
              <span>{{ busyFormat() === 'CSV' ? '...' : 'CSV (.csv)' }}</span>
            </button>
          </div>
        </div>

        <!-- Recent Export Jobs Table -->
        <div class="space-y-2">
          <div class="flex items-center justify-between">
            <h3 class="text-xs font-extrabold text-[var(--color-text-muted)] uppercase tracking-wide">
              {{ isAr() ? 'أحدث مهام التصدير' : 'Recent Export Jobs' }}
            </h3>
            <span class="text-[11px] text-[var(--color-text-muted)] numeric-isolate">{{ jobs().length }}</span>
          </div>

          <div class="rounded-xl border border-[var(--color-border)] overflow-x-auto">
            @if (loadingJobs() && jobs().length === 0) {
              <p class="p-5 text-center text-xs text-[var(--color-text-muted)]">{{ i18n.t('common.loading') }}</p>
            } @else if (jobs().length === 0) {
              <p class="p-5 text-center text-xs text-[var(--color-text-muted)]">
                {{ isAr() ? 'لا توجد مهام تصدير مسجلة بعد. اختر صيغة أعلاه لتوليد أول تقرير.' : 'No export jobs yet. Pick a format above to generate your first report.' }}
              </p>
            } @else {
              <table class="w-full border-collapse text-xs text-start">
                <thead>
                  <tr class="border-b border-[var(--color-border)] bg-[var(--color-surface)] text-[var(--color-text-muted)]">
                    <th class="p-2.5 text-start">{{ isAr() ? 'التقرير' : 'Report' }}</th>
                    <th class="p-2.5 text-start">{{ isAr() ? 'الصيغة' : 'Format' }}</th>
                    <th class="p-2.5 text-start">{{ isAr() ? 'النمط' : 'Mode' }}</th>
                    <th class="p-2.5 text-start">{{ isAr() ? 'الصفوف' : 'Rows' }}</th>
                    <th class="p-2.5 text-start">{{ isAr() ? 'الحالة' : 'Status' }}</th>
                    <th class="p-2.5 text-start">{{ isAr() ? 'بواسطة' : 'By' }}</th>
                    <th class="p-2.5 text-start">{{ isAr() ? 'التاريخ' : 'Created' }}</th>
                    <th class="p-2.5 text-end">{{ isAr() ? 'تحميل' : 'Download' }}</th>
                  </tr>
                </thead>
                <tbody>
                  @for (job of jobs(); track job.id) {
                    <tr class="border-b border-[var(--color-border)] last:border-b-0 hover:bg-[var(--color-surface)]/70">
                      <td class="p-2.5 font-bold">{{ reportLabel(job.reportType) }}</td>
                      <td class="p-2.5">
                        <span class="px-2 py-0.5 rounded bg-[var(--color-surface)] border border-[var(--color-border)] font-mono font-bold text-[11px]">
                          {{ job.format }}
                        </span>
                      </td>
                      <td class="p-2.5 text-[11px] text-[var(--color-text-muted)]">
                        {{ job.asyncMode ? (isAr() ? 'خلفي (Async)' : 'Async') : (isAr() ? 'فوري (Sync)' : 'Sync') }}
                      </td>
                      <td class="p-2.5 font-mono numeric-isolate">{{ job.rowCount }}</td>
                      <td class="p-2.5">
                        <span
                          class="px-2 py-0.5 rounded-full text-[11px] font-bold"
                          [class.bg-emerald-600/15]="job.status === 'READY'"
                          [class.text-emerald-700]="job.status === 'READY'"
                          [class.dark:text-emerald-300]="job.status === 'READY'"
                          [class.bg-amber-500/15]="job.status === 'QUEUED' || job.status === 'RUNNING'"
                          [class.text-amber-700]="job.status === 'QUEUED' || job.status === 'RUNNING'"
                          [class.dark:text-amber-300]="job.status === 'QUEUED' || job.status === 'RUNNING'"
                          [class.bg-red-600/15]="job.status === 'FAILED'"
                          [class.text-red-700]="job.status === 'FAILED'"
                          [class.dark:text-red-300]="job.status === 'FAILED'"
                          [title]="job.errorMessage || ''"
                        >
                          {{ job.status }}
                        </span>
                      </td>
                      <td class="p-2.5 text-[var(--color-text-muted)]">{{ job.requestedBy }}</td>
                      <td class="p-2.5 numeric-isolate text-[var(--color-text-muted)]">{{ i18n.formatDate(job.createdAt) }}</td>
                      <td class="p-2.5 text-end">
                        @if (job.status === 'READY') {
                          <button
                            type="button"
                            [disabled]="downloadingId() === job.id"
                            class="px-3 py-1 rounded-md bg-[#5254e8] hover:bg-[#4648d6] text-white text-[11px] font-bold cursor-pointer disabled:opacity-50"
                            (click)="downloadJob(job)"
                          >
                            {{ downloadingId() === job.id ? '...' : (isAr() ? 'تحميل الملف' : 'Download') }}
                          </button>
                        } @else if (job.status === 'FAILED') {
                          <span class="text-[11px] text-red-600 dark:text-red-400 truncate max-w-36 inline-block" [title]="job.errorMessage || ''">
                            {{ isAr() ? 'فشل التوليد' : 'Failed' }}
                          </span>
                        } @else {
                          <span class="text-[11px] text-amber-600 dark:text-amber-400 font-semibold">
                            {{ isAr() ? 'جاري التجهيز...' : 'Processing...' }}
                          </span>
                        }
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            }
          </div>
        </div>
      </section>
    }
  `,
})
export class ServerExportPanelComponent implements OnInit {
  readonly i18n = inject(I18nService);
  private readonly auth = inject(AuthStateService);
  private readonly exportApi = inject(AdminServerExportService);
  private readonly toast = inject(ToastNotificationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');

  readonly allowedReportOptions = computed(() => {
    const isSuper = this.auth.user()?.roles?.includes('SUPER_ADMIN') ?? false;
    return REPORT_OPTIONS.filter((opt) => isSuper || this.auth.hasPermission(opt.permission));
  });

  readonly selectedReport = signal<ServerExportReportType>('ORDERS');
  readonly searchQuery = signal<string>('');
  readonly forceAsync = signal<boolean>(false);
  readonly jobs = signal<readonly ServerExportJobDto[]>([]);
  readonly loadingJobs = signal<boolean>(false);
  readonly busyFormat = signal<ServerExportFormat | null>(null);
  readonly downloadingId = signal<string | null>(null);

  private pollTimer: ReturnType<typeof setInterval> | null = null;
  private pollTicks = 0;

  constructor() {
    this.destroyRef.onDestroy(() => this.stopPolling());
  }

  async ngOnInit(): Promise<void> {
    const allowed = this.allowedReportOptions();
    if (allowed.length === 0) {
      return;
    }
    if (!allowed.some((o) => o.code === this.selectedReport())) {
      this.selectedReport.set(allowed[0].code);
    }
    await this.loadJobs();
  }

  reportLabel(code: ServerExportReportType): string {
    const found = REPORT_OPTIONS.find((o) => o.code === code);
    if (!found) return code;
    return this.isAr() ? found.labelAr : found.labelEn;
  }

  async loadJobs(): Promise<void> {
    this.loadingJobs.set(true);
    try {
      const list = await this.exportApi.listExportJobs();
      this.jobs.set(list);
      if (list.some((j) => j.status === 'QUEUED' || j.status === 'RUNNING')) {
        this.ensurePolling();
      } else {
        this.stopPolling();
      }
    } catch {
      // Ignore silent load errors when unauthorized
    } finally {
      this.loadingJobs.set(false);
    }
  }

  async triggerExport(format: ServerExportFormat): Promise<void> {
    if (this.busyFormat() !== null) return;
    this.busyFormat.set(format);
    try {
      const job = await this.exportApi.requestExport(
        this.selectedReport(),
        format,
        this.searchQuery(),
        this.forceAsync(),
        this.i18n.locale()
      );
      this.jobs.update((list) => [job, ...list.filter((item) => item.id !== job.id)].slice(0, 30));

      if (job.status === 'READY') {
        this.toast.success(
          this.isAr()
            ? `تم تجهيز التقرير (${job.rowCount} صف) وجاري التحميل`
            : `Export ready (${job.rowCount} rows) — downloading`
        );
        await this.downloadJob(job);
      } else if (job.status === 'QUEUED' || job.status === 'RUNNING') {
        this.toast.success(
          this.isAr()
            ? 'تمت جدولة مهمة التصدير في الخلفية؛ سيتم تحديث الحالة تلقائيًا.'
            : 'Export job queued in background; status will refresh automatically.'
        );
        this.ensurePolling();
      } else {
        this.toast.error(job.errorMessage || this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.busyFormat.set(null);
    }
  }

  async downloadJob(job: ServerExportJobDto): Promise<void> {
    if (this.downloadingId() === job.id) return;
    this.downloadingId.set(job.id);
    try {
      const fallback = job.fileName || `${job.reportType.toLowerCase()}.${job.format.toLowerCase()}`;
      await this.exportApi.downloadExportFile(job.id, fallback);
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.downloadingId.set(null);
    }
  }

  private ensurePolling(): void {
    if (this.pollTimer !== null) return;
    this.pollTicks = 0;
    this.pollTimer = setInterval(() => {
      this.pollTicks++;
      if (this.pollTicks > 30) {
        this.stopPolling();
        return;
      }
      void this.pollPendingJobs();
    }, 2000);
  }

  private async pollPendingJobs(): Promise<void> {
    const pending = this.jobs().filter((j) => j.status === 'QUEUED' || j.status === 'RUNNING');
    if (pending.length === 0) {
      this.stopPolling();
      return;
    }
    try {
      const updates = await Promise.all(
        pending.map((j) => this.exportApi.getExportJob(j.id).catch(() => j))
      );
      const mapById = new Map(updates.map((u) => [u.id, u]));
      let newlyReady = 0;
      this.jobs.update((list) =>
        list.map((item) => {
          const updated = mapById.get(item.id);
          if (updated && item.status !== 'READY' && updated.status === 'READY') {
            newlyReady++;
          }
          return updated ?? item;
        })
      );
      if (newlyReady > 0) {
        this.toast.success(
          this.isAr()
            ? 'اكتملت مهمة التصدير في الخلفية وأصبحت جاهزة للتحميل!'
            : 'Background export job completed and is ready for download!'
        );
      }
      if (!this.jobs().some((j) => j.status === 'QUEUED' || j.status === 'RUNNING')) {
        this.stopPolling();
      }
    } catch {
      this.stopPolling();
    }
  }

  private stopPolling(): void {
    if (this.pollTimer !== null) {
      clearInterval(this.pollTimer);
      this.pollTimer = null;
    }
  }
}