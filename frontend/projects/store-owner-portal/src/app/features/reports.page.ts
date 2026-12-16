import { Component, OnInit, inject, signal } from '@angular/core';
import { GatewayApiClient, ProfitReport } from 'api-client';
import { TranslatePipe } from 'i18n';
import { KpiCardComponent, MoneyPipe, formatDateTime } from 'ui';

@Component({
  selector: 'app-reports-page',
  standalone: true,
  imports: [TranslatePipe, KpiCardComponent, MoneyPipe],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <div>
          <h2>{{ 'nav.reports' | t }}</h2>
          @if (profit(); as p) {
            <small style="color:#64748b">Period: {{ p.fromDate }} to {{ p.toDate }} | Updated: {{ generatedAt() }}</small>
          }
        </div>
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
  readonly generatedAt = signal(formatDateTime(new Date()));
  readonly exportUrl = this.api.getSalesExportUrl();

  ngOnInit(): void {
    this.api.getProfitReport().subscribe({
      next: (r) => {
        this.profit.set(r);
        this.generatedAt.set(formatDateTime(new Date()));
      },
      error: () => {},
    });
  }
}
