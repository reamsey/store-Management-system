import { Component, OnInit, inject, signal } from '@angular/core';
import { BranchDto, BusinessDto, GatewayApiClient } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn } from 'ui';

@Component({
  selector: 'app-settings-page',
  standalone: true,
  imports: [TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <h2>{{ 'nav.settings' | t }}</h2>
      @if (business(); as b) {
        <div class="sa-card">
          <h3>{{ b.name }}</h3>
          <p>Currency: {{ b.defaultCurrency }} | Status: {{ b.status }}</p>
        </div>
      }
      <div class="sa-card">
        <h3>Branches</h3>
        <sa-data-table [columns]="columns" [rows]="branches()" />
      </div>
    </div>
  `,
})
export class SettingsPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  readonly business = signal<BusinessDto | null>(null);
  readonly branches = signal<BranchDto[]>([]);

  readonly columns: TableColumn<BranchDto>[] = [
    { key: 'code', labelKey: 'Code' },
    { key: 'name', labelKey: 'Name' },
    { key: 'address', labelKey: 'Address' },
    { key: 'status', labelKey: 'common.status' },
  ];

  ngOnInit(): void {
    this.api.getCurrentBusiness().subscribe({ next: (b) => this.business.set(b), error: () => {} });
    this.api.listBranches().subscribe({ next: (list) => this.branches.set(list), error: () => {} });
  }
}
