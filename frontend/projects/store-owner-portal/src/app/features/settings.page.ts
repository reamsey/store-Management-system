import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { BranchDto, BusinessDto, GatewayApiClient } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn, ToastService } from 'ui';

@Component({
  selector: 'app-settings-page',
  standalone: true,
  imports: [FormsModule, TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <h2>{{ 'nav.settings' | t }}</h2>
      @if (business(); as b) {
        <div class="sa-card">
          <h3 style="margin-top:0">{{ b.name }}</h3>
          <p style="margin:0;color:#475569">Currency: {{ b.defaultCurrency }} | Status: {{ b.status }}</p>
        </div>
      }

      <div class="sa-card">
        <h3 style="margin-top:0">Sales &amp; Stock Policy</h3>
        <form (ngSubmit)="saveSettings()" style="display:flex;flex-direction:column;gap:0.9rem;max-width:680px">
          <label
            style="
              display:flex;
              align-items:flex-start;
              gap:0.65rem;
              padding:0.85rem 1rem;
              border:1px solid #cbd5e1;
              border-radius:10px;
              background:#f8fafc;
              cursor:pointer;
            ">
            <input
              type="checkbox"
              name="allowNegativeStock"
              [(ngModel)]="allowNegativeStock"
              style="margin-top:0.2rem;transform:scale(1.2)" />
            <div>
              <strong style="display:block;color:#0f172a">
                Allow Salesman / Cashier to Sell Over Stock (Negative Stock)
              </strong>
              <small style="color:#475569">
                @if (allowNegativeStock) {
                  ENABLED: Cashiers can sell items even when quantity is 0 or less than the requested quantity (stock can go negative).
                } @else {
                  DISABLED: Cashiers cannot sell more than the available stock quantity.
                }
              </small>
            </div>
          </label>

          <div class="sa-form-grid">
            <div class="sa-field">
              <label>Default Tax Rate (0.00 - 1.00)</label>
              <input name="taxRate" type="number" min="0" max="1" step="0.01" [(ngModel)]="taxRate" />
            </div>
            <div class="sa-field">
              <label>Default Low-Stock Alert Threshold</label>
              <input name="lowStockDefaultThreshold" type="number" min="0" step="1" [(ngModel)]="lowStockDefaultThreshold" />
            </div>
          </div>

          <div class="sa-field">
            <label>Receipt Footer Message</label>
            <input name="receiptFooter" type="text" maxlength="500" [(ngModel)]="receiptFooter" placeholder="Thank you for shopping with us!" />
          </div>

          <div>
            <button type="submit" class="sa-btn sa-btn-primary" [disabled]="saving()">
              {{ saving() ? 'Saving...' : 'Save Settings' }}
            </button>
          </div>
        </form>
      </div>

      <div class="sa-card">
        <h3 style="margin-top:0">Branches</h3>
        <sa-data-table [columns]="columns" [rows]="branches()" />
      </div>
    </div>
  `,
})
export class SettingsPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);

  readonly business = signal<BusinessDto | null>(null);
  readonly branches = signal<BranchDto[]>([]);
  readonly saving = signal(false);

  allowNegativeStock = false;
  taxRate = 0;
  lowStockDefaultThreshold = 10;
  receiptFooter = '';

  readonly columns: TableColumn<BranchDto>[] = [
    { key: 'code', labelKey: 'Code' },
    { key: 'name', labelKey: 'Name' },
    { key: 'address', labelKey: 'Address' },
    { key: 'status', labelKey: 'common.status' },
  ];

  ngOnInit(): void {
    this.api.getCurrentBusiness().subscribe({ next: (b) => this.business.set(b), error: () => {} });
    this.api.listBranches().subscribe({ next: (list) => this.branches.set(list), error: () => {} });
    this.api.getBusinessSettings().subscribe({
      next: (s) => {
        this.allowNegativeStock = s.allowNegativeStock;
        this.taxRate = Number(s.taxRate ?? 0);
        this.lowStockDefaultThreshold = Number(s.lowStockDefaultThreshold ?? 10);
        this.receiptFooter = s.receiptFooter ?? '';
      },
      error: () => {},
    });
  }

  saveSettings(): void {
    this.saving.set(true);
    this.api
      .updateBusinessSettings({
        allowNegativeStock: this.allowNegativeStock,
        taxRate: Number(this.taxRate || 0),
        lowStockDefaultThreshold: Number(this.lowStockDefaultThreshold || 0),
        receiptFooter: this.receiptFooter?.trim() || undefined,
      })
      .subscribe({
        next: (saved) => {
          this.allowNegativeStock = saved.allowNegativeStock;
          this.taxRate = Number(saved.taxRate ?? 0);
          this.lowStockDefaultThreshold = Number(saved.lowStockDefaultThreshold ?? 10);
          this.receiptFooter = saved.receiptFooter ?? '';
          this.saving.set(false);
          this.toast.showSuccess(
            saved.allowNegativeStock
              ? 'Settings saved: Selling over stock is now ALLOWED'
              : 'Settings saved: Selling over stock is now BLOCKED',
          );
        },
        error: () => {
          this.saving.set(false);
          this.toast.showError('Failed to save store settings');
        },
      });
  }
}
