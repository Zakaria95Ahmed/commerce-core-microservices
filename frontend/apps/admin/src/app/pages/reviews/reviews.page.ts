import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminProductReviewDto,
  AdminReviewsApiService,
  AdminReviewsOverviewDto,
  ReviewStatusCode,
} from '../../services/admin-reviews-api.service';

@Component({
  selector: 'admin-reviews-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="space-y-5 text-start">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 class="text-xl font-bold">{{ isAr() ? 'إدارة تقييمات ومراجعات المنتجات' : 'Product Reviews Moderation' }}</h1>
          <p class="text-xs text-[var(--color-text-muted)]">
            {{ isAr() ? 'اعتماد أو إخفاء مراجعات العملاء والرد عليها رسميًا باسم المتجر.' : 'Approve, hide, reply to, or remove customer product reviews.' }}
          </p>
        </div>
        <button type="button" class="h-9 px-3.5 rounded-lg border border-[var(--color-border)] bg-[var(--color-card)] text-xs font-bold cursor-pointer" (click)="loadReviews()">
          {{ isAr() ? 'تحديث' : 'Refresh' }}
        </button>
      </div>

      @if (overview(); as ov) {
        <div class="grid grid-cols-2 lg:grid-cols-5 gap-3">
          <article class="p-4 rounded-xl border border-[var(--color-border)] bg-[var(--color-card)]">
            <p class="text-[11px] text-[var(--color-text-muted)]">{{ isAr() ? 'إجمالي التقييمات' : 'Total Reviews' }}</p>
            <p class="text-2xl font-extrabold mt-1 numeric-isolate">{{ ov.totalCount }}</p>
          </article>
          <article class="p-4 rounded-xl border border-[var(--color-border)] bg-[var(--color-card)]">
            <p class="text-[11px] text-[var(--color-text-muted)]">{{ isAr() ? 'متوسط التقييم' : 'Average Rating' }}</p>
            <p class="text-2xl font-extrabold text-amber-500 mt-1 numeric-isolate">★ {{ ov.averageRating.toFixed(1) }}</p>
          </article>
          <article class="p-4 rounded-xl border border-[var(--color-border)] bg-[var(--color-card)]">
            <p class="text-[11px] text-[var(--color-text-muted)]">{{ isAr() ? 'معتمدة' : 'Approved' }}</p>
            <p class="text-2xl font-extrabold text-emerald-600 mt-1 numeric-isolate">{{ ov.approvedCount }}</p>
          </article>
          <article class="p-4 rounded-xl border border-[var(--color-border)] bg-[var(--color-card)]">
            <p class="text-[11px] text-[var(--color-text-muted)]">{{ isAr() ? 'بانتظار المراجعة' : 'Pending' }}</p>
            <p class="text-2xl font-extrabold text-amber-600 mt-1 numeric-isolate">{{ ov.pendingCount }}</p>
          </article>
          <article class="p-4 rounded-xl border border-[var(--color-border)] bg-[var(--color-card)]">
            <p class="text-[11px] text-[var(--color-text-muted)]">{{ isAr() ? 'مخفية' : 'Hidden' }}</p>
            <p class="text-2xl font-extrabold text-slate-500 mt-1 numeric-isolate">{{ ov.hiddenCount }}</p>
          </article>
        </div>
      }

      <!-- Filters -->
      <div class="p-4 rounded-xl border border-[var(--color-border)] bg-[var(--color-card)] grid grid-cols-1 md:grid-cols-3 gap-3">
        <div class="md:col-span-2 flex gap-2">
          <input
            type="search"
            class="flex-1 h-10 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs"
            [placeholder]="isAr() ? 'بحث باسم المنتج أو العميل أو محتوى التعليق...' : 'Search product, customer, or comment...'"
            [value]="searchQuery()"
            (input)="searchQuery.set($any($event.target).value)"
            (keyup.enter)="loadReviews()"
          />
          <button type="button" class="h-10 px-4 rounded-lg bg-[#5254e8] text-white text-xs font-bold cursor-pointer" (click)="loadReviews()">
            {{ i18n.t('common.confirm') }}
          </button>
        </div>

        <select
          class="h-10 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs font-semibold"
          [value]="statusFilter()"
          (change)="statusFilter.set($any($event.target).value); loadReviews()"
        >
          <option value="">{{ i18n.t('common.viewAll') }}</option>
          <option value="APPROVED">APPROVED</option>
          <option value="PENDING">PENDING</option>
          <option value="HIDDEN">HIDDEN</option>
        </select>
      </div>

      <!-- Reviews List -->
      @if (loading()) {
        <p class="p-8 text-center text-xs text-[var(--color-text-muted)]">{{ i18n.t('common.loading') }}</p>
      } @else if (reviews().length === 0) {
        <p class="p-8 rounded-xl border border-[var(--color-border)] bg-[var(--color-card)] text-center text-xs text-[var(--color-text-muted)]">
          {{ i18n.t('common.emptyState') }}
        </p>
      } @else {
        <div class="space-y-3">
          @for (rev of reviews(); track rev.id) {
            <article class="p-5 rounded-xl border border-[var(--color-border)] bg-[var(--color-card)] space-y-3">
              <div class="flex flex-wrap items-start justify-between gap-3">
                <div class="space-y-1">
                  <div class="flex flex-wrap items-center gap-2">
                    <span class="text-sm font-extrabold text-[var(--color-text)]">{{ rev.productName || rev.productSlug }}</span>
                    <span class="text-[11px] font-mono text-[var(--color-text-muted)] numeric-isolate">{{ rev.productSku }}</span>
                    @if (rev.verifiedPurchase) {
                      <span class="px-2 py-0.5 rounded-full bg-emerald-600/15 text-emerald-700 dark:text-emerald-300 text-[10px] font-bold">
                        ✓ {{ isAr() ? 'مشتري موثّق' : 'Verified' }}
                      </span>
                    }
                  </div>
                  <p class="text-xs text-[var(--color-text-muted)]">
                    {{ rev.authorName }} • <span class="text-amber-500 font-bold numeric-isolate">{{ rev.rating }} ★</span> •
                    <span class="numeric-isolate">{{ i18n.formatDate(rev.createdAt) }}</span>
                  </p>
                </div>

                <span
                  class="px-2.5 py-0.5 rounded-full text-[11px] font-bold"
                  [class.bg-emerald-600/15]="rev.status === 'APPROVED'"
                  [class.text-emerald-700]="rev.status === 'APPROVED'"
                  [class.dark:text-emerald-300]="rev.status === 'APPROVED'"
                  [class.bg-amber-500/15]="rev.status === 'PENDING'"
                  [class.text-amber-700]="rev.status === 'PENDING'"
                  [class.dark:text-amber-300]="rev.status === 'PENDING'"
                  [class.bg-slate-500/15]="rev.status === 'HIDDEN'"
                  [class.text-slate-600]="rev.status === 'HIDDEN'"
                  [class.dark:text-slate-300]="rev.status === 'HIDDEN'"
                >
                  {{ rev.status }}
                </span>
              </div>

              @if (rev.title) {
                <p class="text-xs font-bold text-[var(--color-text)]">{{ rev.title }}</p>
              }
              <p class="text-xs text-[var(--color-text-muted)] leading-relaxed whitespace-pre-line">{{ rev.comment }}</p>

              @if (auth.hasPermission('product:update')) {
                <div class="pt-3 border-t border-[var(--color-border)] space-y-2.5">
                  <div class="flex flex-col sm:flex-row gap-2">
                    <input
                      type="text"
                      class="flex-1 h-9 px-3 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface)] text-xs"
                      [placeholder]="isAr() ? 'اكتب رد إدارة المتجر على هذا التقييم...' : 'Write an official store reply...'"
                      [value]="getDraftReply(rev)"
                      (input)="setDraftReply(rev.id, $any($event.target).value)"
                    />
                    <button
                      type="button"
                      [disabled]="busyId() === rev.id"
                      class="h-9 px-3.5 rounded-lg bg-[#5254e8] hover:bg-[#4648d6] text-white text-xs font-bold cursor-pointer disabled:opacity-50"
                      (click)="onModerate(rev, rev.status)"
                    >
                      {{ isAr() ? 'حفظ الرد' : 'Save Reply' }}
                    </button>
                  </div>

                  <div class="flex flex-wrap items-center gap-2 text-xs">
                    @if (rev.status !== 'APPROVED') {
                      <button type="button" [disabled]="busyId() === rev.id" class="h-8 px-3 rounded-md bg-emerald-600 text-white font-bold cursor-pointer disabled:opacity-50" (click)="onModerate(rev, 'APPROVED')">
                        {{ isAr() ? 'اعتماد وإظهار' : 'Approve' }}
                      </button>
                    }
                    @if (rev.status !== 'HIDDEN') {
                      <button type="button" [disabled]="busyId() === rev.id" class="h-8 px-3 rounded-md bg-amber-600 text-white font-bold cursor-pointer disabled:opacity-50" (click)="onModerate(rev, 'HIDDEN')">
                        {{ isAr() ? 'إخفاء' : 'Hide' }}
                      </button>
                    }
                    @if (auth.hasPermission('product:delete:soft')) {
                      <button type="button" [disabled]="busyId() === rev.id" class="h-8 px-3 rounded-md bg-red-600/15 text-red-600 dark:text-red-300 font-bold cursor-pointer disabled:opacity-50" (click)="onDelete(rev)">
                        {{ i18n.t('common.delete') }}
                      </button>
                    }
                  </div>
                </div>
              }
            </article>
          }
        </div>
      }
    </section>
  `,
})
export class AdminReviewsPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  private readonly api = inject(AdminReviewsApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly overview = signal<AdminReviewsOverviewDto | null>(null);
  readonly reviews = computed<readonly AdminProductReviewDto[]>(() => this.overview()?.items ?? []);
  readonly loading = signal<boolean>(true);
  readonly busyId = signal<string | null>(null);
  readonly searchQuery = signal<string>('');
  readonly statusFilter = signal<string>('');
  private readonly replyDrafts = signal<Readonly<Record<string, string>>>({});

  async ngOnInit(): Promise<void> {
    await this.loadReviews();
  }

  async loadReviews(): Promise<void> {
    this.loading.set(true);
    try {
      this.overview.set(await this.api.listReviews(this.searchQuery(), this.statusFilter()));
    } finally {
      this.loading.set(false);
    }
  }

  getDraftReply(rev: AdminProductReviewDto): string {
    const drafts = this.replyDrafts();
    return rev.id in drafts ? drafts[rev.id] : (rev.adminReply ?? '');
  }

  setDraftReply(id: string, value: string): void {
    this.replyDrafts.update((curr) => ({ ...curr, [id]: value }));
  }

  async onModerate(rev: AdminProductReviewDto, nextStatus: ReviewStatusCode): Promise<void> {
    if (this.busyId() === rev.id) return;
    this.busyId.set(rev.id);
    try {
      await this.api.moderateReview(rev.id, nextStatus, this.getDraftReply(rev));
      this.toast.success(this.isAr() ? 'تم تحديث حالة التقييم بنجاح' : 'Review updated successfully');
      await this.loadReviews();
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.busyId.set(null);
    }
  }

  async onDelete(rev: AdminProductReviewDto): Promise<void> {
    if (this.busyId() === rev.id) return;
    this.busyId.set(rev.id);
    try {
      await this.api.deleteReview(rev.id);
      this.toast.success(this.isAr() ? 'تم حذف التقييم' : 'Review deleted');
      await this.loadReviews();
    } finally {
      this.busyId.set(null);
    }
  }
}