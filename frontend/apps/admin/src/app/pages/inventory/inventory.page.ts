import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { I18nService } from '@frontend/i18n';
import { AuthStateService } from '@frontend/platform-auth';
import { ToastNotificationService } from '@frontend/ui';
import { AdminCatalogApiService, AdminProductDto } from '../../services/admin-catalog-api.service';
import {
  AdminErpInventoryApiService,
  StockMovementDto,
  StockMovementTypeCode,
} from '../../services/admin-erp-inventory-api.service';

@Component({
  selector: 'admin-inventory-page',
  imports: [FormsModule],
  templateUrl: './inventory.page.html',
  styleUrl: './inventory.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminInventoryPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  readonly auth = inject(AuthStateService);
  private readonly invApi = inject(AdminErpInventoryApiService);
  private readonly catalogApi = inject(AdminCatalogApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly movements = signal<readonly StockMovementDto[]>([]);
  readonly products = signal<readonly AdminProductDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly saving = signal<boolean>(false);

  readonly searchQuery = signal('');
  readonly typeFilter = signal('');
  readonly selectedProductId = signal('');
  readonly movementType = signal<StockMovementTypeCode>('STOCK_IN');
  readonly quantity = signal<number>(5);
  readonly referenceCode = signal('');
  readonly note = signal('');

  async ngOnInit(): Promise<void> {
    await this.loadAll();
  }

  async loadAll(): Promise<void> {
    this.loading.set(true);
    try {
      const [movPage, prodPage] = await Promise.all([
        this.invApi.listMovements(this.searchQuery(), this.typeFilter()),
        this.catalogApi.listProducts({ size: 100 }),
      ]);
      this.movements.set(movPage.items);
      this.products.set(prodPage.items);
      if (!this.selectedProductId() && prodPage.items.length > 0) {
        this.selectedProductId.set(prodPage.items[0].id);
      }
    } finally {
      this.loading.set(false);
    }
  }

  async onRecordMovement(): Promise<void> {
    if (!this.selectedProductId() || this.quantity() === 0) {
      this.toast.warning(this.i18n.t('errors.VALIDATION_FAILED'));
      return;
    }
    this.saving.set(true);
    try {
      const created = await this.invApi.recordMovement({
        productId: this.selectedProductId(),
        movementType: this.movementType(),
        quantity: Number(this.quantity()),
        referenceCode: this.referenceCode().trim() || null,
        note: this.note().trim() || null,
      });
      this.referenceCode.set('');
      this.note.set('');
      this.toast.success(`${created.sku}: ${created.quantityDelta > 0 ? '+' : ''}${created.quantityDelta}`);
      await this.loadAll();
    } finally {
      this.saving.set(false);
    }
  }
}