import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import { Subscription } from 'rxjs';
import {
  PublicSupportTicketDto,
  StorefrontSupportApiService,
} from '../../services/storefront-support-api.service';

@Component({
  selector: 'storefront-support-page',
  imports: [FormsModule],
  templateUrl: './support.page.html',
  styleUrl: './support.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontSupportPageComponent implements OnInit, OnDestroy {
  readonly i18n = inject(I18nService);
  private readonly api = inject(StorefrontSupportApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');

  // New Ticket Form
  readonly customerName = signal('');
  readonly customerEmail = signal('');
  readonly customerPhone = signal('');
  readonly orderNumber = signal('');
  readonly subject = signal('');
  readonly message = signal('');
  readonly submitting = signal(false);

  // Track Ticket
  readonly trackingInput = signal('');
  readonly trackedTicket = signal<PublicSupportTicketDto | null>(null);
  readonly trackingError = signal<string | null>(null);

  private paramSub: Subscription | null = null;

  ngOnInit(): void {
    this.paramSub = this.route.paramMap.subscribe((params) => {
      const code = params.get('trackingCode');
      if (code) {
        this.trackingInput.set(code);
        void this.lookupTicket(code);
      }
    });
  }

  ngOnDestroy(): void {
    this.paramSub?.unsubscribe();
  }

  async onSubmitTicket(): Promise<void> {
    if (!this.customerName().trim() || !this.customerEmail().trim() || !this.subject().trim() || !this.message().trim()) {
      this.toast.warning(this.i18n.t('errors.VALIDATION_FAILED'));
      return;
    }
    this.submitting.set(true);
    try {
      const created = await this.api.openTicket({
        customerName: this.customerName().trim(),
        customerEmail: this.customerEmail().trim(),
        customerPhone: this.customerPhone().trim() || null,
        orderNumber: this.orderNumber().trim() || null,
        subject: this.subject().trim(),
        message: this.message().trim(),
        priority: 'NORMAL',
      });
      this.trackedTicket.set(created);
      this.trackingInput.set(created.trackingCode);
      this.subject.set('');
      this.message.set('');
      this.toast.success(
        this.isAr() ? `تم فتح التذكرة ${created.ticketNumber}` : `Ticket ${created.ticketNumber} created`
      );
      await this.router.navigate(['/support', created.trackingCode]);
    } finally {
      this.submitting.set(false);
    }
  }

  async lookupTicket(code = this.trackingInput()): Promise<void> {
    const clean = code.trim();
    if (!clean) { return; }
    this.trackingError.set(null);
    try {
      this.trackedTicket.set(await this.api.trackTicket(clean));
    } catch {
      this.trackedTicket.set(null);
      this.trackingError.set(
        this.isAr() ? 'لم يتم العثور على تذكرة بهذا الرمز.' : 'No support ticket found for this code.'
      );
    }
  }
}