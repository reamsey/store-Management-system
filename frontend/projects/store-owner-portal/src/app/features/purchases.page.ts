import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { GatewayApiClient, ProductDto, PurchaseOrderDto, SupplierDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn, ToastService, formatDateTime } from 'ui';

@Component({
  selector: 'app-purchases-page',
  standalone: true,
  imports: [FormsModule, TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <h2>{{ 'nav.purchases' | t }}</h2>

      <form class="sa-card sa-form-grid" (ngSubmit)="createAndReceive()">
        <div class="sa-field">
          <label>Supplier</label>
          <select name="supplierId" [(ngModel)]="supplierId" required>
            @for (s of suppliers(); track s.id) {
              <option [value]="s.id">{{ s.name }}</option>
            }
          </select>
        </div>
        <div class="sa-field">
          <label>Product</label>
          <select name="productId" [(ngModel)]="productId" required>
            @for (p of products(); track p.id) {
              <option [value]="p.id">{{ p.sku }} - {{ p.name }}</option>
            }
          </select>
        </div>
        <div class="sa-field">
          <label>Quantity</label>
          <input name="qty" type="number" min="1" [(ngModel)]="qty" required />
        </div>
        <div class="sa-field">
          <label>Unit Cost (USD)</label>
          <input name="unitCost" type="number" step="0.01" [(ngModel)]="unitCost" required />
        </div>
        <button type="submit" class="sa-btn sa-btn-primary">Create PO & Receive Stock</button>
      </form>

      <sa-data-table [columns]="columns" [rows]="orders()" [loading]="loading()" />
    </div>
  `,
})
export class PurchasesPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);

  readonly orders = signal<PurchaseOrderDto[]>([]);
  readonly suppliers = signal<SupplierDto[]>([]);
  readonly products = signal<ProductDto[]>([]);
  readonly loading = signal(false);

  supplierId = '';
  productId = '';
  branchId = '22222222-2222-2222-2222-222222222221';
  locationId = '33333333-3333-3333-3333-333333333331';
  qty = 10;
  unitCost = 2;

  readonly columns: TableColumn<PurchaseOrderDto>[] = [
    { key: 'orderNumber', labelKey: 'PO #' },
    { key: 'status', labelKey: 'common.status' },
    { key: 'totalAmount', labelKey: 'common.total' },
    { key: 'currency', labelKey: 'Currency' },
    { key: 'createdAt', labelKey: 'Date & Time', render: (po) => formatDateTime(po.createdAt) },
    { key: 'approvedAt', labelKey: 'Approved', render: (po) => formatDateTime(po.approvedAt) },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.listPurchaseOrders().subscribe({
      next: (res) => {
        this.orders.set(res.content);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
    this.api.listSuppliers().subscribe({
      next: (res) => {
        this.suppliers.set(res.content);
        if (res.content.length && !this.supplierId) this.supplierId = res.content[0].id;
      },
      error: () => {},
    });
    this.api.listProducts().subscribe({
      next: (res) => {
        this.products.set(res.content);
        if (res.content.length && !this.productId) this.productId = res.content[0].id;
      },
      error: () => {},
    });
    this.api.listBranches().subscribe({
      next: (b) => { if (b.length) this.branchId = b[0].id; },
      error: () => {},
    });
    this.api.listLocations().subscribe({
      next: (l) => { if (l.content.length) this.locationId = l.content[0].id; },
      error: () => {},
    });
  }

  createAndReceive(): void {
    if (!this.supplierId || !this.productId) return;
    const selectedProduct = this.products().find((p) => p.id === this.productId);
    const lineItem = {
      productId: this.productId,
      variantId: selectedProduct?.variantId,
      qtyOrdered: Number(this.qty),
      unitCost: Number(this.unitCost),
    };
    this.api
      .createPurchaseOrder({
        supplierId: this.supplierId,
        branchId: this.branchId,
        currency: 'USD',
        lines: [lineItem],
      })
      .subscribe({
        next: (po) => {
          this.api.approvePurchaseOrder(po.id).subscribe({
            next: () => {
              this.api
                .receiveGoods({
                  purchaseOrderId: po.id,
                  branchId: this.branchId,
                  locationId: this.locationId,
                  confirmImmediately: true,
                  lines: [
                    {
                      productId: this.productId,
                      variantId: selectedProduct?.variantId,
                      qtyReceived: Number(this.qty),
                      unitCost: Number(this.unitCost),
                    },
                  ],
                })
                .subscribe({
                  next: () => {
                    this.toast.showSuccess(`Goods receipt confirmed for ${po.orderNumber}`);
                    this.load();
                  },
                  error: () => this.toast.showError('Goods receipt failed'),
                });
            },
            error: () => this.toast.showError('PO approval failed'),
          });
        },
        error: () => this.toast.showError('PO creation failed'),
      });
  }
}
