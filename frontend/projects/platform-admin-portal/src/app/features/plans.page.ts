import { Component, OnInit, inject, signal } from '@angular/core';
import { GatewayApiClient, PlanDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn } from 'ui';

@Component({
  selector: 'app-plans-page',
  standalone: true,
  imports: [TranslatePipe, DataTableComponent],
  template: `
    <div class="adm-page">
      <h2>{{ 'nav.plans' | t }}</h2>
      <sa-data-table [columns]="columns" [rows]="plans()" />
    </div>
  `,
})
export class PlansPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  readonly plans = signal<PlanDto[]>([]);

  readonly columns: TableColumn<PlanDto>[] = [
    { key: 'code', labelKey: 'Code' },
    { key: 'name', labelKey: 'Plan Name' },
    { key: 'monthlyPrice', labelKey: 'Monthly' },
    { key: 'yearlyPrice', labelKey: 'Yearly' },
    { key: 'currency', labelKey: 'Currency' },
  ];

  ngOnInit(): void {
    this.api.listPlans().subscribe({ next: (p) => this.plans.set(p), error: () => {} });
  }
}
