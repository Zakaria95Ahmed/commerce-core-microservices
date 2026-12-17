import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import {
  AdminOpsApiService,
  SupportTicketDto,
  TicketStatusCode,
} from '../../services/admin-ops-api.service';

@Component({
  selector: 'admin-support-page',
  templateUrl: './support.page.html',
  styleUrl: './support.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminSupportPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  private readonly api = inject(AdminOpsApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly tickets = signal<readonly SupportTicketDto[]>([]);
  readonly selected = signal<SupportTicketDto | null>(null);
  readonly loading = signal<boolean>(true);
  readonly busy = signal<boolean>(false);
  readonly searchQuery = signal<string>('');
  readonly statusFilter = signal<string>('');
  readonly replyInput = signal<string>('');

  async ngOnInit(): Promise<void> {
    await this.loadTickets();
  }

  async loadTickets(): Promise<void> {
    this.loading.set(true);
    try {
      const page = await this.api.listTickets(this.searchQuery(), this.statusFilter());
      this.tickets.set(page.items);
      const current = this.selected();
      if (current) {
        this.selected.set(page.items.find((t) => t.id === current.id) ?? null);
      }
    } finally {
      this.loading.set(false);
    }
  }

  selectTicket(ticket: SupportTicketDto): void {
    this.selected.set(ticket);
    this.replyInput.set('');
  }

  async sendReply(): Promise<void> {
    const ticket = this.selected();
    const msg = this.replyInput().trim();
    if (!ticket || !msg || this.busy()) { return; }
    this.busy.set(true);
    try {
      const updated = await this.api.replyTicket(ticket.id, msg);
      this.tickets.update((list) => list.map((t) => (t.id === updated.id ? updated : t)));
      this.selected.set(updated);
      this.replyInput.set('');
      this.toast.success(this.isAr() ? 'تم إرسال الرد بنجاح' : 'Reply sent');
    } finally {
      this.busy.set(false);
    }
  }

  async changeStatus(status: TicketStatusCode): Promise<void> {
    const ticket = this.selected();
    if (!ticket || this.busy()) { return; }
    this.busy.set(true);
    try {
      const updated = await this.api.updateTicketStatus(ticket.id, status);
      this.tickets.update((list) => list.map((t) => (t.id === updated.id ? updated : t)));
      this.selected.set(updated);
      this.toast.success(`${updated.ticketNumber} → ${status}`);
    } finally {
      this.busy.set(false);
    }
  }
}