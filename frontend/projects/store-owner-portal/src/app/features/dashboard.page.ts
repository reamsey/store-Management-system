import { Component, OnInit, inject, signal } from '@angular/core';
import { DashboardSummary, GatewayApiClient } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, KpiCardComponent, MoneyPipe, TableColumn } from 'ui';

@Component({
  selector: 'app-dashboard-page',
  standalone: true,
  imports: [TranslatePipe, KpiCardComponent, DataTableComponent, MoneyPipe],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <h2>{{ 'nav.dashboard' | t }}</h2>
        <button type="button" class="sa-btn" (click)="load()">{{ 'common.refresh' | t }}</button>
      </div>

      @if (summary(); as dash) {
        <div class="sa-grid-kpi">
          <sa-kpi-card [label]="'owner.revenue' | t" [value]="dash.grossRevenue | money" [accent]="true" />
          <sa-kpi-card [label]="'owner.profit' | t" [value]="dash.grossProfit | money" />
          <sa-kpi-card [label]="'owner.salesCount' | t" [value]="'' + dash.totalSalesCount" />
          <sa-kpi-card [label]="'owner.lowStock' | t" [value]="'' + dash.lowStockItemCount" />
          <sa-kpi-card [label]="'owner.stockValuation' | t" [value]="dash.totalStockValuation | money" />
        </div>
      }

      <div class="sa-card">
        <h3>Top Products</h3>
        <sa-data-table
          [columns]="columns"
          [rows]="summary()?.topProducts ?? []"
          [loading]="loading()" />
      </div>
    </div>
  `,
})
export class DashboardPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);

  readonly summary = signal<DashboardSummary | null>(null);
  readonly loading = signal(false);

  readonly columns: TableColumn<DashboardSummary['topProducts'][number]>[] = [
    { key: 'productId', labelKey: 'nav.products' },
    { key: 'qtySold', labelKey: 'common.total' },
    { key: 'revenueTotal', labelKey: 'owner.revenue' },
    { key: 'grossProfit', labelKey: 'owner.profit' },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.getDashboard().subscribe({
      next: (data) => {
        this.summary.set(data);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }
}
