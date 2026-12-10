import { Component, OnInit, inject, signal } from '@angular/core';
import { GatewayApiClient, SaleOrderDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn } from 'ui';

@Component({
  selector: 'app-sales-page',
  standalone: true,
  imports: [TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <h2>{{ 'nav.sales' | t }}</h2>
        <button type="button" class="sa-btn" (click)="load()">{{ 'common.refresh' | t }}</button>
      </div>
      <sa-data-table [columns]="columns" [rows]="rows()" [loading]="loading()" />
    </div>
  `,
})
export class SalesPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  readonly rows = signal<SaleOrderDto[]>([]);
  readonly loading = signal(false);

  readonly columns: TableColumn<SaleOrderDto>[] = [
    { key: 'saleNumber', labelKey: 'Sale #' },
    { key: 'receiptNumber', labelKey: 'Receipt #' },
    { key: 'status', labelKey: 'common.status' },
    { key: 'paymentMethod', labelKey: 'Method' },
    { key: 'totalAmount', labelKey: 'common.total' },
    { key: 'currency', labelKey: 'Currency' },
  ];

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.api.listSaleOrders().subscribe({
      next: (r) => { this.rows.set(r.content); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }
}
