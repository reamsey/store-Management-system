import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CustomerDto, GatewayApiClient, SupplierDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn, ToastService } from 'ui';

@Component({
  selector: 'app-partners-page',
  standalone: true,
  imports: [FormsModule, TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <h2>{{ 'nav.partners' | t }}</h2>

      <form class="sa-card sa-form-grid" (ngSubmit)="createSupplier()">
        <div class="sa-field">
          <label>Supplier Code</label>
          <input name="code" [(ngModel)]="code" required placeholder="SUP-001" />
        </div>
        <div class="sa-field">
          <label>Supplier Name</label>
          <input name="name" [(ngModel)]="name" required placeholder="Phnom Penh Wholesale" />
        </div>
        <div class="sa-field">
          <label>Phone</label>
          <input name="phone" [(ngModel)]="phone" placeholder="+85512345678" />
        </div>
        <button type="submit" class="sa-btn sa-btn-primary">Add Supplier</button>
      </form>

      <div class="sa-card">
        <h3>Suppliers</h3>
        <sa-data-table [columns]="supplierColumns" [rows]="suppliers()" [loading]="loading()" />
      </div>

      <div class="sa-card">
        <h3>Customers</h3>
        <sa-data-table [columns]="customerColumns" [rows]="customers()" [loading]="loading()" />
      </div>
    </div>
  `,
})
export class PartnersPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);

  readonly suppliers = signal<SupplierDto[]>([]);
  readonly customers = signal<CustomerDto[]>([]);
  readonly loading = signal(false);

  code = '';
  name = '';
  phone = '';

  readonly supplierColumns: TableColumn<SupplierDto>[] = [
    { key: 'code', labelKey: 'Code' },
    { key: 'name', labelKey: 'Name' },
    { key: 'phone', labelKey: 'Phone' },
    { key: 'status', labelKey: 'common.status' },
  ];

  readonly customerColumns: TableColumn<CustomerDto>[] = [
    { key: 'code', labelKey: 'Code' },
    { key: 'name', labelKey: 'Name' },
    { key: 'phone', labelKey: 'Phone' },
    { key: 'status', labelKey: 'common.status' },
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.listSuppliers().subscribe({
      next: (res) => {
        this.suppliers.set(res.content);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
    this.api.listCustomers().subscribe({
      next: (res) => this.customers.set(res.content),
      error: () => {},
    });
  }

  createSupplier(): void {
    if (!this.code || !this.name) return;
    this.api.createSupplier({ code: this.code, name: this.name, phone: this.phone || undefined }).subscribe({
      next: () => {
        this.toast.showSuccess('Supplier created');
        this.code = '';
        this.name = '';
        this.phone = '';
        this.load();
      },
      error: () => this.toast.showError('Failed to create supplier'),
    });
  }
}
