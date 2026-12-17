import { ChangeDetectionStrategy, Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ServerExportPanelComponent } from '../../components/server-export-panel.component';
import { AdminOpsApiService, DashboardSummaryDto } from '../../services/admin-ops-api.service';

@Component({
  selector: 'admin-dashboard-page',
  imports: [RouterLink, ServerExportPanelComponent],
  templateUrl: './dashboard.page.html',
  styleUrl: './dashboard.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminDashboardPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  private readonly api = inject(AdminOpsApiService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly summary = signal<DashboardSummaryDto | null>(null);
  readonly loading = signal<boolean>(true);
  private lastLoadedLocale: string | null = null;

  readonly statusRows = computed(() => {
    const map = this.summary()?.ordersByStatus ?? {};
    return Object.entries(map).map(([status, count]) => ({ status, count }));
  });

  constructor() {
    effect(() => {
      const loc = this.i18n.locale();
      if (this.lastLoadedLocale !== null && this.lastLoadedLocale !== loc) {
        this.lastLoadedLocale = loc;
        void this.loadSummary();
      }
    });
  }

  async ngOnInit(): Promise<void> {
    this.lastLoadedLocale = this.i18n.locale();
    await this.loadSummary();
  }

  async loadSummary(): Promise<void> {
    this.loading.set(true);
    try {
      this.summary.set(await this.api.getDashboardSummary());
    } finally {
      this.loading.set(false);
    }
  }
}