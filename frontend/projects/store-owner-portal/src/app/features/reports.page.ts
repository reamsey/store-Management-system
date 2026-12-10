import { Component, OnInit, inject, signal } from '@angular/core';
import { GatewayApiClient, ProfitReport } from 'api-client';
import { TranslatePipe } from 'i18n';
import { KpiCardComponent, MoneyPipe } from 'ui';

@Component({
  selector: 'app-reports-page',
  standalone: true,
  imports: [TranslatePipe, KpiCardComponent, MoneyPipe],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <h2>{{ 'nav.reports' | t }}</h2>
        <a class="sa-btn sa-btn-primary" [href]="exportUrl" target="_blank" rel="noopener">
          Export Sales CSV
        </a>
      </div>
      @if (profit(); as p) {
        <div class="sa-grid-kpi">
          <sa-kpi-card [label]="'owner.revenue' | t" [value]="p.grossRevenue | money" [accent]="true" />
          <sa-kpi-card label="COGS" [value]="p.cogsTotal | money" />
          <sa-kpi-card [label]="'owner.profit' | t" [value]="p.grossProfit | money" />
          <sa-kpi-card label="Margin %" [value]="p.grossMarginPercent + '%'" />
          <sa-kpi-card label="Purchase Cost" [value]="p.totalPurchaseCost | money" />
        </div>
      }
    </div>
  `,
})
export class ReportsPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  readonly profit = signal<ProfitReport | null>(null);
  readonly exportUrl = this.api.getSalesExportUrl();

  ngOnInit(): void {
    this.api.getProfitReport().subscribe({
      next: (r) => this.profit.set(r),
      error: () => {},
    });
  }
}
