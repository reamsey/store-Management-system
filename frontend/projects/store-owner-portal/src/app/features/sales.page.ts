import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CashierShiftDto, GatewayApiClient, ProductDto, SaleOrderDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn, formatDateTime } from 'ui';

@Component({
  selector: 'app-sales-page',
  standalone: true,
  imports: [FormsModule, TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <h2>{{ 'nav.sales' | t }}</h2>
        <div style="display:flex;gap:0.5rem;flex-wrap:wrap">
          <input [(ngModel)]="invoiceQuery" placeholder="Invoice / Receipt #" (keyup.enter)="load()" />
          <select [(ngModel)]="shiftId" (ngModelChange)="load()">
            <option value="">All Shifts</option>
            @for (s of shifts(); track s.id) {
              <option [value]="s.id">{{ s.id.slice(0, 8) }} ({{ s.status }}) - {{ formatDate(s.openedAt) }}</option>
            }
          </select>
          <select [(ngModel)]="productId" (ngModelChange)="load()">
            <option value="">All Products</option>
            @for (p of products(); track p.id) {
              <option [value]="p.id">{{ p.sku }} — {{ p.name }}</option>
            }
          </select>
          <button type="button" class="sa-btn" (click)="load()">{{ 'common.search' | t }}</button>
          <button type="button" class="sa-btn" (click)="reset()">Reset</button>
        </div>
      </div>
      <sa-data-table [columns]="columns" [rows]="rows()" [loading]="loading()" />
    </div>
  `,
})
export class SalesPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  readonly rows = signal<SaleOrderDto[]>([]);
  readonly shifts = signal<CashierShiftDto[]>([]);
  readonly products = signal<ProductDto[]>([]);
  readonly loading = signal(false);

  invoiceQuery = '';
  shiftId = '';
  productId = '';

  readonly productMap = computed(() => {
    const m = new Map<string, ProductDto>();
    for (const p of this.products()) m.set(p.id, p);
    return m;
  });

  readonly columns: TableColumn<SaleOrderDto>[] = [
    { key: 'saleNumber', labelKey: 'Invoice #' },
    { key: 'receiptNumber', labelKey: 'Receipt #' },
    { key: 'shiftId', labelKey: 'Shift', render: (o) => (o.shiftId ? o.shiftId.slice(0, 8) : '-') },
    {
      key: 'lines',
      labelKey: 'Products',
      render: (o) =>
        o.lines
          .map((l) => `${this.productMap().get(l.productId)?.sku ?? l.productName ?? l.productId.slice(0, 8)} x${l.qty}`)
          .join(', '),
    },
    { key: 'status', labelKey: 'common.status' },
    { key: 'paymentMethod', labelKey: 'Method' },
    { key: 'totalAmount', labelKey: 'common.total' },
    { key: 'currency', labelKey: 'Currency' },
    { key: 'createdAt', labelKey: 'Created Date & Time', render: (o) => formatDateTime(o.createdAt) },
    { key: 'completedAt', labelKey: 'Completed Date & Time', render: (o) => formatDateTime(o.completedAt) },
  ];

  formatDate(iso?: string): string {
    return formatDateTime(iso);
  }

  ngOnInit(): void {
    this.api.listShifts({ size: 50 }).subscribe({ next: (r) => this.shifts.set(r.content), error: () => {} });
    this.api.listProducts({ size: 200 }).subscribe({ next: (r) => this.products.set(r.content), error: () => {} });
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api
      .listSaleOrders({
        size: 100,
        invoiceNumber: this.invoiceQuery.trim() || undefined,
        shiftId: this.shiftId || undefined,
        productId: this.productId || undefined,
      })
      .subscribe({
        next: (r) => { this.rows.set(r.content); this.loading.set(false); },
        error: () => this.loading.set(false),
      });
  }

  reset(): void {
    this.invoiceQuery = '';
    this.shiftId = '';
    this.productId = '';
    this.load();
  }
}
