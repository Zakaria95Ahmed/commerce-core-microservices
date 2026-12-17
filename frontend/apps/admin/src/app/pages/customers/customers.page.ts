import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import {
  ExportTableDocument,
  ToastNotificationService,
  exportTableToCsv,
  exportTableToDocx,
  exportTableToPdf,
  exportTableToXlsx,
} from '@frontend/ui';
import {
  AdminCrmApiService,
  CrmChannelCode,
  CrmCustomer360Dto,
  CrmCustomerSummaryDto,
  CrmOverviewDto,
  CrmTaskDto,
  CrmTaskPriority,
  CrmTaskStatus,
} from '../../services/admin-crm-api.service';

export type CrmSortMode = 'clvDesc' | 'ordersDesc' | 'healthDesc' | 'recentOrder' | 'nameAsc' | 'inactiveDesc';
export type CrmViewTab = 'table' | 'cards' | 'tasks';
export type ProfileTab = 'overview' | 'timeline' | 'tasks' | 'orders';

@Component({
  selector: 'admin-customers-page',
  imports: [RouterLink],
  templateUrl: './customers.page.html',
  styleUrl: './customers.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:keydown.escape)': 'onEscape()',
  },
})
export class AdminCustomersPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  private readonly crmApi = inject(AdminCrmApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');

  readonly overview = signal<CrmOverviewDto | null>(null);
  readonly loading = signal<boolean>(true);
  readonly searchQuery = signal<string>('');
  readonly segmentFilter = signal<string>('ALL');
  readonly sortMode = signal<CrmSortMode>('clvDesc');
  readonly viewTab = signal<CrmViewTab>('table');

  // Customer 360 Modal State
  readonly detail360 = signal<CrmCustomer360Dto | null>(null);
  readonly loadingDetail = signal<boolean>(false);
  readonly profileTab = signal<ProfileTab>('overview');
  readonly savingProfile = signal<boolean>(false);

  // 360 Editable Contact Metadata
  readonly editFullName = signal<string>('');
  readonly editPhone = signal<string>('');
  readonly editCity = signal<string>('');
  readonly editLifecycle = signal<string>('AUTO');
  readonly editSource = signal<string>('STOREFRONT');
  readonly editOwner = signal<string>('');
  readonly editMarketingOptIn = signal<boolean>(true);
  readonly editTags = signal<readonly string[]>([]);
  readonly newTagInput = signal<string>('');

  // 360 Add Interaction Form
  readonly noteChannel = signal<CrmChannelCode>('CALL');
  readonly noteSummary = signal<string>('');
  readonly noteDetails = signal<string>('');
  readonly savingNote = signal<boolean>(false);

  // 360 Add Task Form
  readonly taskTitle = signal<string>('');
  readonly taskPriority = signal<CrmTaskPriority>('NORMAL');
  readonly taskDueDate = signal<string>('');
  readonly taskDesc = signal<string>('');
  readonly savingTask = signal<boolean>(false);

  // Add Lead Modal State
  readonly leadModalOpen = signal<boolean>(false);
  readonly leadEmail = signal<string>('');
  readonly leadFullName = signal<string>('');
  readonly leadPhone = signal<string>('');
  readonly leadCity = signal<string>('');
  readonly leadSource = signal<string>('WHATSAPP');
  readonly leadTagsText = signal<string>('');
  readonly savingLead = signal<boolean>(false);

  readonly presetTags: readonly string[] = ['VIP', 'جملة / Wholesale', 'عميل متكرر', 'تحقق قبل الشحن', 'اهتمام بالعروض'];

  readonly segmentOptions = computed(() => {
    const ar = this.isAr();
    const counts = this.overview()?.kpis.segmentCounts ?? {};
    const total = this.overview()?.kpis.totalCustomers ?? 0;
    return [
      { id: 'ALL', label: ar ? 'الكل' : 'All', count: total },
      { id: 'VIP', label: ar ? 'كبار العملاء (VIP)' : 'VIP', count: counts['VIP'] ?? 0 },
      { id: 'LOYAL', label: ar ? 'عملاء دائمون' : 'Loyal', count: counts['LOYAL'] ?? 0 },
      { id: 'NEW', label: ar ? 'عملاء جدد' : 'New', count: counts['NEW'] ?? 0 },
      { id: 'REGULAR', label: ar ? 'منتظمون' : 'Regular', count: counts['REGULAR'] ?? 0 },
      { id: 'AT_RISK', label: ar ? 'معرّضون للفقد' : 'At-Risk', count: counts['AT_RISK'] ?? 0 },
      { id: 'LEAD', label: ar ? 'عملاء محتملون' : 'Leads', count: counts['LEAD'] ?? 0 },
    ];
  });

  readonly filteredCustomers = computed<readonly CrmCustomerSummaryDto[]>(() => {
    const list = this.overview()?.customers ?? [];
    const q = this.searchQuery().trim().toLowerCase();
    const seg = this.segmentFilter();
    const locale = this.i18n.locale();

    const filtered = list.filter((c) => {
      if (seg !== 'ALL' && c.rfmSegment !== seg) return false;
      if (!q) return true;
      return (
        c.fullName.toLowerCase().includes(q) ||
        c.email.toLowerCase().includes(q) ||
        (c.phone ?? '').toLowerCase().includes(q) ||
        (c.city ?? '').toLowerCase().includes(q) ||
        c.tags.some((t) => t.toLowerCase().includes(q))
      );
    });

    const sorted = [...filtered];
    switch (this.sortMode()) {
      case 'ordersDesc':
        return sorted.sort((a, b) => b.ordersCount - a.ordersCount || b.totalSpent - a.totalSpent);
      case 'healthDesc':
        return sorted.sort((a, b) => b.healthScore - a.healthScore || b.totalSpent - a.totalSpent);
      case 'recentOrder':
        return sorted.sort((a, b) => (b.lastOrderAt ?? '').localeCompare(a.lastOrderAt ?? ''));
      case 'inactiveDesc':
        return sorted.sort((a, b) => b.daysSinceLastOrder - a.daysSinceLastOrder);
      case 'nameAsc':
        return sorted.sort((a, b) => a.fullName.localeCompare(b.fullName, locale));
      case 'clvDesc':
      default:
        return sorted.sort((a, b) => b.totalSpent - a.totalSpent || b.ordersCount - a.ordersCount);
    }
  });

  readonly upcomingTasks = computed<readonly CrmTaskDto[]>(() => this.overview()?.upcomingTasks ?? []);

  async ngOnInit(): Promise<void> {
    await this.loadOverview();
  }

  async loadOverview(): Promise<void> {
    this.loading.set(true);
    try {
      this.overview.set(await this.crmApi.getOverview());
    } finally {
      this.loading.set(false);
    }
  }

  onEscape(): void {
    if (this.leadModalOpen()) {
      this.leadModalOpen.set(false);
    } else if (this.detail360()) {
      this.closeCustomer360();
    }
  }

  async openCustomer360(email: string, tab: ProfileTab = 'overview'): Promise<void> {
    this.profileTab.set(tab);
    this.loadingDetail.set(true);
    try {
      const data = await this.crmApi.getCustomer360(email);
      this.detail360.set(data);
      this.hydrateEditFields(data.summary);
    } catch (err: unknown) {
      if (!(err instanceof HttpErrorResponse)) {
        this.toast.error(this.i18n.translateError('UNEXPECTED_ERROR'));
      }
    } finally {
      this.loadingDetail.set(false);
    }
  }

  closeCustomer360(): void {
    this.detail360.set(null);
  }

  private hydrateEditFields(s: CrmCustomerSummaryDto): void {
    this.editFullName.set(s.fullName);
    this.editPhone.set(s.phone ?? '');
    this.editCity.set(s.city ?? '');
    this.editLifecycle.set(s.lifecycleStage || 'AUTO');
    this.editSource.set(s.acquisitionSource || 'STOREFRONT');
    this.editOwner.set(s.assignedOwner ?? '');
    this.editMarketingOptIn.set(s.marketingOptIn);
    this.editTags.set([...s.tags]);
    this.newTagInput.set('');
  }

  addTag(rawTag: string): void {
    const clean = rawTag.trim();
    if (!clean) return;
    if (!this.editTags().includes(clean)) {
      this.editTags.update((list) => [...list, clean]);
    }
    this.newTagInput.set('');
  }

  removeTag(tag: string): void {
    this.editTags.update((list) => list.filter((t) => t !== tag));
  }

  async saveCustomerMetadata(): Promise<void> {
    const current = this.detail360();
    if (!current || this.savingProfile()) return;

    this.savingProfile.set(true);
    try {
      await this.crmApi.updateContact({
        email: current.summary.email,
        fullName: this.editFullName().trim() || current.summary.fullName,
        phone: this.editPhone().trim() || null,
        city: this.editCity().trim() || null,
        tags: this.editTags(),
        lifecycleStage: this.editLifecycle(),
        marketingOptIn: this.editMarketingOptIn(),
        acquisitionSource: this.editSource(),
        assignedOwner: this.editOwner().trim() || null,
      });
      this.toast.success(this.isAr() ? 'تم تحديث ملف العميل في CRM بنجاح' : 'Customer CRM profile updated');
      const [refreshedDetail, refreshedOverview] = await Promise.all([
        this.crmApi.getCustomer360(current.summary.email),
        this.crmApi.getOverview(),
      ]);
      this.detail360.set(refreshedDetail);
      this.hydrateEditFields(refreshedDetail.summary);
      this.overview.set(refreshedOverview);
    } finally {
      this.savingProfile.set(false);
    }
  }

  async submitInteraction(): Promise<void> {
    const current = this.detail360();
    if (!current || !this.noteSummary().trim() || this.savingNote()) return;

    this.savingNote.set(true);
    try {
      await this.crmApi.addInteraction({
        customerEmail: current.summary.email,
        channel: this.noteChannel(),
        summary: this.noteSummary().trim(),
        details: this.noteDetails().trim() || null,
      });
      this.noteSummary.set('');
      this.noteDetails.set('');
      this.toast.success(this.isAr() ? 'تم تسجيل التفاعل في سجل العميل' : 'Interaction logged');
      const [refreshedDetail, refreshedOverview] = await Promise.all([
        this.crmApi.getCustomer360(current.summary.email),
        this.crmApi.getOverview(),
      ]);
      this.detail360.set(refreshedDetail);
      this.overview.set(refreshedOverview);
    } finally {
      this.savingNote.set(false);
    }
  }

  async deleteInteraction(id: string): Promise<void> {
    const current = this.detail360();
    if (!current) return;
    await this.crmApi.deleteInteraction(id);
    this.detail360.set(await this.crmApi.getCustomer360(current.summary.email));
    this.overview.set(await this.crmApi.getOverview());
  }

  async submitTask(): Promise<void> {
    const current = this.detail360();
    if (!current || !this.taskTitle().trim() || this.savingTask()) return;

    this.savingTask.set(true);
    try {
      await this.crmApi.createTask({
        customerEmail: current.summary.email,
        title: this.taskTitle().trim(),
        description: this.taskDesc().trim() || null,
        priority: this.taskPriority(),
        dueDate: this.taskDueDate().trim() || null,
      });
      this.taskTitle.set('');
      this.taskDesc.set('');
      this.taskDueDate.set('');
      this.toast.success(this.isAr() ? 'تمت إضافة مهمة المتابعة بنجاح' : 'Follow-up task created');
      const [refreshedDetail, refreshedOverview] = await Promise.all([
        this.crmApi.getCustomer360(current.summary.email),
        this.crmApi.getOverview(),
      ]);
      this.detail360.set(refreshedDetail);
      this.overview.set(refreshedOverview);
    } finally {
      this.savingTask.set(false);
    }
  }

  async updateTaskStatus(task: CrmTaskDto, status: CrmTaskStatus): Promise<void> {
    await this.crmApi.updateTaskStatus(task.id, status);
    this.toast.success(this.isAr() ? 'تم تحديث حالة المهمة' : 'Task status updated');
    this.overview.set(await this.crmApi.getOverview());
    const current = this.detail360();
    if (current) {
      this.detail360.set(await this.crmApi.getCustomer360(current.summary.email));
    }
  }

  async deleteTask(taskId: string): Promise<void> {
    await this.crmApi.deleteTask(taskId);
    this.overview.set(await this.crmApi.getOverview());
    const current = this.detail360();
    if (current) {
      this.detail360.set(await this.crmApi.getCustomer360(current.summary.email));
    }
  }

  openAddLeadModal(): void {
    this.leadEmail.set('');
    this.leadFullName.set('');
    this.leadPhone.set('');
    this.leadCity.set('');
    this.leadSource.set('WHATSAPP');
    this.leadTagsText.set('');
    this.leadModalOpen.set(true);
  }

  async submitLead(): Promise<void> {
    const ar = this.isAr();
    if (!this.leadEmail().trim() || !this.leadFullName().trim()) {
      this.toast.warning(ar ? 'يرجى إدخال الاسم والبريد الإلكتروني.' : 'Please enter full name and email.');
      return;
    }
    this.savingLead.set(true);
    try {
      const tags = this.leadTagsText()
        .split(',')
        .map((t) => t.trim())
        .filter((t) => t.length > 0);
      await this.crmApi.createContact({
        email: this.leadEmail().trim(),
        fullName: this.leadFullName().trim(),
        phone: this.leadPhone().trim() || null,
        city: this.leadCity().trim() || null,
        tags,
        lifecycleStage: 'LEAD',
        marketingOptIn: true,
        acquisitionSource: this.leadSource(),
      });
      this.leadModalOpen.set(false);
      this.toast.success(ar ? 'تمت إضافة العميل المحتمل إلى CRM بنجاح' : 'Lead added to CRM');
      await this.loadOverview();
    } finally {
      this.savingLead.set(false);
    }
  }

  segmentLabel(seg: string): string {
    const ar = this.isAr();
    switch (seg) {
      case 'VIP': return ar ? 'كبار العملاء (VIP)' : 'VIP';
      case 'LOYAL': return ar ? 'عميل دائم' : 'Loyal';
      case 'NEW': return ar ? 'عميل جديد' : 'New';
      case 'REGULAR': return ar ? 'منتظم' : 'Regular';
      case 'AT_RISK': return ar ? 'معرّض للفقد' : 'At-Risk';
      case 'WINBACK': return ar ? 'استعادة' : 'Win-back';
      case 'LEAD': return ar ? 'عميل محتمل' : 'Lead';
      default: return seg;
    }
  }

  segmentBadgeClass(seg: string): string {
    switch (seg) {
      case 'VIP': return 'bg-amber-500/15 text-amber-600 dark:text-amber-300 border border-amber-500/30';
      case 'LOYAL': return 'bg-emerald-500/15 text-emerald-600 dark:text-emerald-300 border border-emerald-500/30';
      case 'NEW': return 'bg-sky-500/15 text-sky-600 dark:text-sky-300 border border-sky-500/30';
      case 'AT_RISK': return 'bg-red-500/15 text-red-600 dark:text-red-300 border border-red-500/30';
      case 'LEAD': return 'bg-purple-500/15 text-purple-600 dark:text-purple-300 border border-purple-500/30';
      default: return 'bg-slate-500/15 text-slate-600 dark:text-slate-300 border border-slate-500/30';
    }
  }

  channelLabel(ch: string): string {
    const ar = this.isAr();
    switch (ch) {
      case 'CALL': return ar ? 'مكالمة هاتفية' : 'Phone Call';
      case 'WHATSAPP': return ar ? 'واتساب' : 'WhatsApp';
      case 'EMAIL': return ar ? 'بريد إلكتروني' : 'Email';
      case 'MEETING': return ar ? 'اجتماع' : 'Meeting';
      case 'RETENTION': return ar ? 'استبقاء / عرض خاص' : 'Retention Offer';
      default: return ar ? 'ملاحظة داخلية' : 'Internal Note';
    }
  }

  priorityBadgeClass(p: string): string {
    switch (p) {
      case 'URGENT': return 'bg-red-600/15 text-red-600 dark:text-red-300';
      case 'HIGH': return 'bg-amber-500/15 text-amber-600 dark:text-amber-300';
      case 'LOW': return 'bg-slate-500/15 text-slate-500';
      default: return 'bg-sky-500/15 text-sky-600 dark:text-sky-300';
    }
  }

  whatsappLink(phone: string | null): string | null {
    if (!phone) return null;
    const digits = phone.replace(/[^\d]/g, '');
    if (digits.length < 7) return null;
    const normalized = digits.startsWith('01') ? `2${digits}` : digits;
    return `https://wa.me/${normalized}`;
  }

  private buildExportDoc(): ExportTableDocument {
    const ar = this.isAr();
    const list = this.filteredCustomers();
    const dateStamp = new Date().toISOString().slice(0, 10);
    return {
      fileName: `crm-customers-${dateStamp}`,
      title: ar ? 'تقرير نظام إدارة علاقات العملاء (CRM)' : 'E-Commerce CRM Customers Report',
      subtitle: ar ? `إجمالي العملاء: ${list.length}` : `Total Customers: ${list.length}`,
      locale: this.i18n.locale(),
      columns: ar
        ? [
            { header: 'العميل' },
            { header: 'البريد الإلكتروني' },
            { header: 'الهاتف' },
            { header: 'المدينة' },
            { header: 'الشريحة' },
            { header: 'الطلبات', numeric: true },
            { header: 'إجمالي الإنفاق (CLV)', numeric: true },
            { header: 'درجة الولاء', numeric: true },
            { header: 'الوسوم' },
          ]
        : [
            { header: 'Customer' },
            { header: 'Email' },
            { header: 'Phone' },
            { header: 'City' },
            { header: 'Segment' },
            { header: 'Orders', numeric: true },
            { header: 'Lifetime Value', numeric: true },
            { header: 'Health Score', numeric: true },
            { header: 'Tags' },
          ],
      rows: list.map((c) => [
        c.fullName,
        c.email,
        c.phone ?? '-',
        c.city ?? '-',
        this.segmentLabel(c.rfmSegment),
        c.ordersCount,
        this.i18n.formatMoney(c.totalSpent, c.currencyCode),
        `${c.healthScore}%`,
        c.tags.join(', ') || '-',
      ]),
    };
  }

  exportXlsx(): void {
    exportTableToXlsx(this.buildExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف Excel (.xlsx) بنجاح' : 'Exported Excel (.xlsx)');
  }

  exportCsv(): void {
    exportTableToCsv(this.buildExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف CSV بنجاح' : 'Exported CSV');
  }

  exportPdf(): void {
    exportTableToPdf(this.buildExportDoc());
  }

  exportDocx(): void {
    exportTableToDocx(this.buildExportDoc());
    this.toast.success(this.isAr() ? 'تم تصدير ملف Word (.docx) بنجاح' : 'Exported Word (.docx)');
  }
}