import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { I18nService } from '@frontend/i18n';
import { ToastNotificationService } from '@frontend/ui';
import { AdminCatalogApiService, AdminProductDto } from '../../services/admin-catalog-api.service';
import {
  AdminErpInventoryApiService,
  PurchaseOrderDto,
  PurchaseOrderStatusCode,
  SupplierDto,
} from '../../services/admin-erp-inventory-api.service';

@Component({
  selector: 'admin-erp-page',
  imports: [FormsModule],
  templateUrl: './erp.page.html',
  styleUrl: './erp.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminErpPageComponent implements OnInit {
  readonly i18n = inject(I18nService);
  private readonly erpApi = inject(AdminErpInventoryApiService);
  private readonly catalogApi = inject(AdminCatalogApiService);
  private readonly toast = inject(ToastNotificationService);

  readonly isAr = computed(() => this.i18n.locale() === 'ar');
  readonly suppliers = signal<readonly SupplierDto[]>([]);
  readonly purchaseOrders = signal<readonly PurchaseOrderDto[]>([]);
  readonly products = signal<readonly AdminProductDto[]>([]);
  readonly loading = signal<boolean>(true);
  readonly busy = signal<boolean>(false);

  // Quick PO Creation
  readonly selectedSupplierId = signal('');
  readonly selectedProductId = signal('');
  readonly poQty = signal<number>(10);
  readonly poUnitCost = signal<string>('1000');
  readonly poNotes = signal('');

  async ngOnInit(): Promise<void> {
    await this.loadAll();
  }

  async loadAll(): Promise<void> {
    this.loading.set(true);
    try {
      const [sups, pos, prodPage] = await Promise.all([
        this.erpApi.listSuppliers(),
        this.erpApi.listPurchaseOrders(),
        this.catalogApi.listProducts({ size: 100 }),
      ]);
      this.suppliers.set(sups);
      this.purchaseOrders.set(pos);
      this.products.set(prodPage.items);
      if (!this.selectedSupplierId() && sups.length > 0) { this.selectedSupplierId.set(sups[0].id); }
      if (!this.selectedProductId() && prodPage.items.length > 0) { this.selectedProductId.set(prodPage.items[0].id); }
    } finally {
      this.loading.set(false);
    }
  }

  async onCreatePo(): Promise<void> {
    const prod = this.products().find((p) => p.id === this.selectedProductId());
    const cost = Number.parseFloat(this.poUnitCost());
    if (!this.selectedSupplierId() || !prod || this.poQty() <= 0 || Number.isNaN(cost) || cost <= 0) {
      this.toast.warning(this.i18n.t('errors.VALIDATION_FAILED'));
      return;
    }
    this.busy.set(true);
    try {
      const created = await this.erpApi.createPurchaseOrder({
        supplierId: this.selectedSupplierId(),
        currencyCode: 'EGP',
        notes: this.poNotes().trim() || null,
        items: [{ productId: prod.id, sku: prod.sku, productName: prod.name, quantity: Number(this.poQty()), unitCost: cost }],
      });
      this.poNotes.set('');
      this.toast.success(`${created.poNumber}`);
      await this.loadAll();
    } finally {
      this.busy.set(false);
    }
  }

  async transitionPo(po: PurchaseOrderDto, nextStatus: PurchaseOrderStatusCode): Promise<void> {
    this.busy.set(true);
    try {
      const updated = await this.erpApi.updatePurchaseOrderStatus(po.id, nextStatus);
      this.purchaseOrders.update((list) => list.map((p) => (p.id === updated.id ? updated : p)));
      this.toast.success(`${updated.poNumber} → ${updated.status}`);
    } finally {
      this.busy.set(false);
    }
  }
}