import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { GatewayApiClient, ProductDto, StockBalanceDto, StockMovementDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn, ToastService, formatDateTime } from 'ui';

interface LocationOption {
  id: string;
  code: string;
  name: string;
  branchId: string;
}

@Component({
  selector: 'app-admin-inventory-page',
  standalone: true,
  imports: [FormsModule, TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <h2>Receive Stock &amp; Inventory</h2>
        <button type="button" class="sa-btn" (click)="load()">{{ 'common.refresh' | t }}</button>
      </div>

      <form class="sa-card sa-form-grid" (ngSubmit)="receiveStock()">
        <div class="sa-field">
          <label>Product</label>
          <select name="productId" [(ngModel)]="productId" required>
            @for (p of products(); track p.id) {
              <option [value]="p.id">{{ p.sku }} - {{ p.name }}</option>
            }
          </select>
        </div>
        <div class="sa-field">
          <label>Location</label>
          <select name="locationId" [(ngModel)]="locationId" required>
            @for (loc of locations(); track loc.id) {
              <option [value]="loc.id">{{ loc.name }} ({{ loc.code }})</option>
            }
          </select>
        </div>
        <div class="sa-field">
          <label>Quantity to Receive</label>
          <input name="qty" type="number" min="0.001" step="1" [(ngModel)]="qty" required />
        </div>
        <div class="sa-field">
          <label>Reason / Reference</label>
          <input name="reason" type="text" maxlength="255" [(ngModel)]="reason" placeholder="Admin stock receive" required />
        </div>
        <button type="submit" class="sa-btn sa-btn-primary" [disabled]="submitting() || !productId || !locationId">
          {{ submitting() ? 'Receiving...' : 'Receive Stock' }}
        </button>
      </form>

      <div class="sa-card">
        <h3 style="margin-top:0">Stock Balances</h3>
        <sa-data-table [columns]="balanceColumns" [rows]="balances()" [loading]="loading()" />
      </div>
      <div class="sa-card">
        <h3 style="margin-top:0">Stock Movements</h3>
        <sa-data-table [columns]="movementColumns" [rows]="movements()" [loading]="loading()" />
      </div>
    </div>
  `,
})
export class AdminInventoryPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);

  readonly balances = signal<StockBalanceDto[]>([]);
  readonly movements = signal<StockMovementDto[]>([]);
  readonly products = signal<ProductDto[]>([]);
  readonly locations = signal<LocationOption[]>([]);
  readonly loading = signal(false);
  readonly submitting = signal(false);

  productId = '';
  locationId = '';
  qty = 10;
  reason = 'Admin stock receive';

  readonly balanceColumns: TableColumn<StockBalanceDto>[] = [
    { key: 'productId', labelKey: 'Product', render: (b) => this.productLabel(b.productId) },
    { key: 'locationId', labelKey: 'Location', render: (b) => this.locationLabel(b.locationId) },
    { key: 'onHand', labelKey: 'On Hand' },
    { key: 'reserved', labelKey: 'Reserved' },
    { key: 'available', labelKey: 'Available' },
    { key: 'updatedAt', labelKey: 'Updated', render: (b) => formatDateTime(b.updatedAt) },
  ];

  readonly movementColumns: TableColumn<StockMovementDto>[] = [
    { key: 'movementType', labelKey: 'Type' },
    { key: 'referenceType', labelKey: 'Reference' },
    { key: 'productId', labelKey: 'Product', render: (m) => this.productLabel(m.productId) },
    { key: 'qty', labelKey: 'Qty' },
    { key: 'unitCost', labelKey: 'Unit Cost' },
    { key: 'createdAt', labelKey: 'Date & Time', render: (m) => formatDateTime(m.createdAt) },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.listProducts({ page: 0, size: 200 }).subscribe({
      next: (res) => {
        this.products.set(res.content);
        if (res.content.length && !this.productId) this.productId = res.content[0].id;
      },
      error: () => {},
    });
    this.api.listLocations().subscribe({
      next: (res) => {
        this.locations.set(res.content);
        if (res.content.length && !this.locationId) this.locationId = res.content[0].id;
      },
      error: () => {},
    });
    this.api.listStockBalances({ page: 0, size: 200 }).subscribe({
      next: (res) => { this.balances.set(res.content); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
    this.api.listStockMovements({ page: 0, size: 100 }).subscribe({
      next: (res) => this.movements.set(res.content),
      error: () => {},
    });
  }

  receiveStock(): void {
    if (!this.productId || !this.locationId || Number(this.qty) <= 0) return;
    const product = this.products().find((p) => p.id === this.productId);
    this.submitting.set(true);
    this.api
      .adjustStock({
        locationId: this.locationId,
        productId: this.productId,
        variantId: product?.variantId,
        deltaQty: Number(this.qty),
        reason: this.reason.trim() || 'Admin stock receive',
      })
      .subscribe({
        next: () => {
          this.submitting.set(false);
          this.toast.showSuccess(`Received ${this.qty} of ${product?.name ?? 'item'}`);
          this.load();
        },
        error: () => {
          this.submitting.set(false);
          this.toast.showError('Failed to receive stock');
        },
      });
  }

  private productLabel(id: string): string {
    const p = this.products().find((x) => x.id === id);
    return p ? `${p.name} (${p.sku})` : id;
  }

  private locationLabel(id: string): string {
    const l = this.locations().find((x) => x.id === id);
    return l ? `${l.name} (${l.code})` : id;
  }
}
