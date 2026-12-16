import { Component, OnInit, inject, signal } from '@angular/core';
import { GatewayApiClient, PaymentDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn, formatDateTime } from 'ui';

@Component({
  selector: 'app-payments-page',
  standalone: true,
  imports: [TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <h2>{{ 'nav.payments' | t }}</h2>
        <button type="button" class="sa-btn" (click)="load()">{{ 'common.refresh' | t }}</button>
      </div>
      <sa-data-table [columns]="columns" [rows]="rows()" [loading]="loading()" />
    </div>
  `,
})
export class PaymentsPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  readonly rows = signal<PaymentDto[]>([]);
  readonly loading = signal(false);

  readonly columns: TableColumn<PaymentDto>[] = [
    { key: 'paymentNumber', labelKey: 'Payment #' },
    { key: 'method', labelKey: 'Method' },
    { key: 'status', labelKey: 'common.status' },
    { key: 'amount', labelKey: 'common.total' },
    { key: 'currency', labelKey: 'Currency' },
    { key: 'createdAt', labelKey: 'Date & Time', render: (p) => formatDateTime(p.createdAt) },
    { key: 'completedAt', labelKey: 'Completed', render: (p) => formatDateTime(p.completedAt) },
  ];

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading.set(true);
    this.api.listPayments().subscribe({
      next: (r) => { this.rows.set(r.content); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
  }
}
