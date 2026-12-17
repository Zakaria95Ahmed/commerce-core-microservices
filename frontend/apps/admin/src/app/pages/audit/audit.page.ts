import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AdminOpsApiService, AuditLogDto } from '../../services/admin-ops-api.service';

@Component({
  selector: 'admin-audit-page',
  templateUrl: './audit.page.html',
  styleUrl: './audit.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminAuditPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  private readonly api = inject(AdminOpsApiService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly logs = signal<readonly AuditLogDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly searchQuery = signal<string>('');
  readonly entityType = signal<string>('');

  async ngOnInit(): Promise<void> {
    await this.loadLogs();
  }

  async loadLogs(): Promise<void> {
    this.loading.set(true);
    try {
      const page = await this.api.listAuditLogs(this.searchQuery(), this.entityType());
      this.logs.set(page.items);
    } finally {
      this.loading.set(false);
    }
  }
}