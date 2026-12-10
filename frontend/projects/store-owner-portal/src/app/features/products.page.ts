import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { GatewayApiClient, ProductDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn, ToastService } from 'ui';

@Component({
  selector: 'app-products-page',
  standalone: true,
  imports: [FormsModule, TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <h2>{{ 'nav.products' | t }}</h2>
        <div style="display:flex;gap:0.5rem">
          <input [(ngModel)]="searchQuery" [placeholder]="'common.search' | t" (keyup.enter)="load(0)" />
          <button type="button" class="sa-btn" (click)="load(0)">{{ 'common.search' | t }}</button>
        </div>
      </div>

      <form class="sa-card sa-form-grid" (ngSubmit)="create()">
        <div class="sa-field">
          <label>SKU</label>
          <input name="sku" [(ngModel)]="sku" required placeholder="SKU-001" />
        </div>
        <div class="sa-field">
          <label>Name (EN)</label>
          <input name="name" [(ngModel)]="name" required placeholder="Jasmine Tea" />
        </div>
        <div class="sa-field">
          <label>Barcode</label>
          <input name="barcode" [(ngModel)]="barcode" placeholder="8850001001" />
        </div>
        <div class="sa-field">
          <label>Cost Price</label>
          <input name="costPrice" type="number" step="0.01" [(ngModel)]="costPrice" required />
        </div>
        <div class="sa-field">
          <label>Selling Price</label>
          <input name="sellingPrice" type="number" step="0.01" [(ngModel)]="sellingPrice" required />
        </div>
        <div class="sa-field">
          <label>Reorder Level</label>
          <input name="reorderLevel" type="number" [(ngModel)]="reorderLevel" />
        </div>
        <button type="submit" class="sa-btn sa-btn-primary">{{ 'common.create' | t }}</button>
      </form>

      <sa-data-table
        [columns]="columns"
        [rows]="rows()"
        [loading]="loading()"
        [page]="page()"
        [totalPages]="totalPages()"
        (pageChange)="load($event)" />
    </div>
  `,
})
export class ProductsPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);

  readonly rows = signal<ProductDto[]>([]);
  readonly loading = signal(false);
  readonly page = signal(0);
  readonly totalPages = signal(1);

  searchQuery = '';
  sku = '';
  name = '';
  barcode = '';
  costPrice = 2;
  sellingPrice = 4.5;
  reorderLevel = 5;

  readonly columns: TableColumn<ProductDto>[] = [
    { key: 'sku', labelKey: 'SKU' },
    { key: 'name', labelKey: 'nav.products' },
    { key: 'barcode', labelKey: 'Barcode' },
    { key: 'costPrice', labelKey: 'Cost' },
    { key: 'sellingPrice', labelKey: 'Price' },
    { key: 'currency', labelKey: 'Currency' },
  ];

  ngOnInit(): void {
    this.load(0);
  }

  load(p: number): void {
    this.loading.set(true);
    this.api.listProducts({ page: p, size: 15, q: this.searchQuery || undefined }).subscribe({
      next: (res) => {
        this.rows.set(res.content);
        this.page.set(res.page);
        this.totalPages.set(res.totalPages || 1);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  create(): void {
    if (!this.sku || !this.name) return;
    this.api
      .createProduct({
        sku: this.sku,
        name: this.name,
        barcode: this.barcode || undefined,
        costPrice: Number(this.costPrice),
        sellingPrice: Number(this.sellingPrice),
        currency: 'USD',
        reorderLevel: Number(this.reorderLevel),
        active: true,
      })
      .subscribe({
        next: () => {
          this.toast.showSuccess('Product created');
          this.sku = '';
          this.name = '';
          this.barcode = '';
          this.load(0);
        },
        error: () => this.toast.showError('Failed to create product'),
      });
  }
}
