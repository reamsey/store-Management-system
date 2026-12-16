import { Component, OnInit, inject, signal } from '@angular/core';
import { GatewayApiClient, StockBalanceDto, StockMovementDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn, formatDateTime } from 'ui';

@Component({
  selector: 'app-inventory-page',
  standalone: true,
  imports: [TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <h2>{{ 'nav.inventory' | t }}</h2>
        <button type="button" class="sa-btn" (click)="load()">{{ 'common.refresh' | t }}</button>
      </div>
      <div class="sa-card">
        <h3>Stock Balances</h3>
        <sa-data-table [columns]="balanceColumns" [rows]="balances()" [loading]="loading()" />
      </div>
      <div class="sa-card">
        <h3>Stock Movements</h3>
        <sa-data-table [columns]="movementColumns" [rows]="movements()" [loading]="loading()" />
      </div>
    </div>
  `,
})
export class InventoryPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  readonly balances = signal<StockBalanceDto[]>([]);
  readonly movements = signal<StockMovementDto[]>([]);
  readonly loading = signal(false);

  readonly balanceColumns: TableColumn<StockBalanceDto>[] = [
    { key: 'productId', labelKey: 'Product' },
    { key: 'locationId', labelKey: 'Location' },
    { key: 'onHand', labelKey: 'On Hand' },
    { key: 'reserved', labelKey: 'Reserved' },
    { key: 'available', labelKey: 'Available' },
    { key: 'updatedAt', labelKey: 'Updated', render: (b) => formatDateTime(b.updatedAt) },
  ];

  readonly movementColumns: TableColumn<StockMovementDto>[] = [
    { key: 'movementType', labelKey: 'Type' },
    { key: 'referenceType', labelKey: 'Reference' },
    { key: 'productId', labelKey: 'Product' },
    { key: 'qty', labelKey: 'Qty' },
    { key: 'unitCost', labelKey: 'Unit Cost' },
    { key: 'createdAt', labelKey: 'Date & Time', render: (m) => formatDateTime(m.createdAt) },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.listStockBalances().subscribe({
      next: (res) => { this.balances.set(res.content); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
    this.api.listStockMovements().subscribe({
      next: (res) => this.movements.set(res.content),
      error: () => {},
    });
  }
}
