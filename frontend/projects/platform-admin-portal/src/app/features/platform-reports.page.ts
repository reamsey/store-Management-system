import { Component, OnInit, inject, signal } from '@angular/core';
import { GatewayApiClient } from 'api-client';
import { TranslatePipe } from 'i18n';
import { KpiCardComponent } from 'ui';

@Component({
  selector: 'app-platform-reports-page',
  standalone: true,
  imports: [TranslatePipe, KpiCardComponent],
  template: `
    <div class="adm-page">
      <h2>{{ 'nav.platformReports' | t }}</h2>
      <div class="adm-grid">
        <sa-kpi-card label="Total Businesses" [value]="'' + businessCount()" [accent]="true" />
        <sa-kpi-card label="Available Plans" [value]="'' + planCount()" />
        <sa-kpi-card label="Platform Users" [value]="'' + userCount()" />
      </div>
    </div>
  `,
})
export class PlatformReportsPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  readonly businessCount = signal(0);
  readonly planCount = signal(0);
  readonly userCount = signal(0);

  ngOnInit(): void {
    this.api.adminListBusinesses().subscribe({ next: (b) => this.businessCount.set(b.totalElements), error: () => {} });
    this.api.listPlans().subscribe({ next: (p) => this.planCount.set(p.length), error: () => {} });
    this.api.listUsers().subscribe({ next: (u) => this.userCount.set(u.totalElements), error: () => {} });
  }
}
