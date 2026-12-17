import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  BranchDto,
  DailyClosingReportDto,
  GatewayApiClient,
  ProductDto,
  ProfitReport,
  PurchaseReportRowDto,
  SalesReportRowDto,
  StockSnapshotDto,
} from 'api-client';
import { TranslatePipe } from 'i18n';
import { KpiCardComponent, MoneyPipe, ProductImageComponent, ToastService, formatDateTime } from 'ui';

@Component({
  selector: 'app-reports-page',
  standalone: true,
  imports: [FormsModule, TranslatePipe, KpiCardComponent, MoneyPipe, ProductImageComponent],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar no-print">
        <div>
          <h2 style="margin:0">Business Reporting &amp; Analytics</h2>
          <small style="color:#64748b">Period: {{ fromDate }} to {{ toDate }} | Updated: {{ generatedAt() }}</small>
        </div>
        <div style="display:flex;gap:0.5rem;flex-wrap:wrap">
          <button type="button" class="sa-btn" (click)="loadAll()">{{ 'common.refresh' | t }}</button>
          <button type="button" class="sa-btn" (click)="printReport()">Print Report</button>
          <button type="button" class="sa-btn sa-btn-primary" (click)="downloadCsv()">Export Sales CSV</button>
        </div>
      </div>

      <div class="sa-card sa-form-grid no-print">
        <div class="sa-field">
          <label>Branch</label>
          <select name="branchId" [(ngModel)]="branchId" (ngModelChange)="loadAll()">
            <option value="">All Branches</option>
            @for (b of branches(); track b.id) {
              <option [value]="b.id">{{ b.name }}</option>
            }
          </select>
        </div>
        <div class="sa-field">
          <label>Period Preset</label>
          <select name="preset" [(ngModel)]="preset" (ngModelChange)="applyPreset($event)">
            <option value="TODAY">Today</option>
            <option value="7D">Last 7 Days</option>
            <option value="30D">Last 30 Days</option>
            <option value="CUSTOM">Custom Date Range</option>
          </select>
        </div>
        <div class="sa-field">
          <label>From Date</label>
          <input name="fromDate" type="date" [(ngModel)]="fromDate" (ngModelChange)="onManualDate()" />
        </div>
        <div class="sa-field">
          <label>To Date</label>
          <input name="toDate" type="date" [(ngModel)]="toDate" (ngModelChange)="onManualDate()" />
        </div>
      </div>

      @if (profit(); as p) {
        <div class="sa-grid-kpi">
          <sa-kpi-card [label]="'owner.revenue' | t" [value]="p.grossRevenue | money" [accent]="true" />
          <sa-kpi-card label="Discounts" [value]="p.discountTotal | money" />
          <sa-kpi-card label="Tax" [value]="p.taxTotal | money" />
          <sa-kpi-card label="COGS" [value]="p.cogsTotal | money" />
          <sa-kpi-card [label]="'owner.profit' | t" [value]="p.grossProfit | money" />
          <sa-kpi-card label="Margin %" [value]="p.grossMarginPercent + '%'" />
          <sa-kpi-card label="Purchase Cost" [value]="p.totalPurchaseCost | money" />
        </div>
      }

      @if (dailyClosing(); as dc) {
        <div class="sa-card">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:0.5rem;margin-bottom:0.75rem">
            <h3 style="margin:0">Daily Closing Summary ({{ dc.reportDate }})</h3>
            <span style="font-size:0.9rem;color:#475569">
              Sales: <strong>{{ dc.saleCount }}</strong> |
              Revenue: <strong>{{ dc.grossRevenue | money }}</strong> |
              Profit: <strong>{{ dc.grossProfit | money }}</strong>
            </span>
          </div>
          <div style="overflow-x:auto">
            <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
              <thead>
                <tr style="background:#f8fafc;color:#475569;text-align:left">
                  <th style="padding:0.65rem">Payment Method</th>
                  <th style="padding:0.65rem">Currency</th>
                  <th style="padding:0.65rem">Collected</th>
                  <th style="padding:0.65rem">Refunded</th>
                  <th style="padding:0.65rem">Net Total</th>
                </tr>
              </thead>
              <tbody>
                @if (dc.paymentBreakdown.length === 0) {
                  <tr>
                    <td colspan="5" style="padding:1rem;text-align:center;color:#64748b">No payment activity recorded for {{ dc.reportDate }}.</td>
                  </tr>
                } @else {
                  @for (pb of dc.paymentBreakdown; track pb.paymentMethod + pb.currency) {
                    <tr style="border-top:1px solid #f1f5f9">
                      <td style="padding:0.65rem"><strong>{{ pb.paymentMethod }}</strong></td>
                      <td style="padding:0.65rem">{{ pb.currency }}</td>
                      <td style="padding:0.65rem">{{ pb.collectedTotal | money }}</td>
                      <td style="padding:0.65rem">{{ pb.refundedTotal | money }}</td>
                      <td style="padding:0.65rem"><strong>{{ pb.netTotal | money }}</strong></td>
                    </tr>
                  }
                }
              </tbody>
            </table>
          </div>
        </div>
      }

      <div class="sa-card">
        <h3 style="margin-top:0">Sales Report by Date &amp; Cashier</h3>
        <div style="overflow-x:auto">
          <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
            <thead>
              <tr style="background:#f8fafc;color:#475569;text-align:left">
                <th style="padding:0.65rem">Date</th>
                <th style="padding:0.65rem">Branch</th>
                <th style="padding:0.65rem">Cashier</th>
                <th style="padding:0.65rem">Sales</th>
                <th style="padding:0.65rem">Revenue</th>
                <th style="padding:0.65rem">Discount</th>
                <th style="padding:0.65rem">Tax</th>
                <th style="padding:0.65rem">COGS</th>
                <th style="padding:0.65rem">Gross Profit</th>
              </tr>
            </thead>
            <tbody>
              @if (salesRows().length === 0) {
                <tr>
                  <td colspan="9" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td>
                </tr>
              } @else {
                @for (r of salesRows(); track r.id) {
                  <tr style="border-top:1px solid #f1f5f9">
                    <td style="padding:0.65rem">{{ r.reportDate }}</td>
                    <td style="padding:0.65rem">{{ branchName(r.branchId) }}</td>
                    <td style="padding:0.65rem">{{ r.cashierId }}</td>
                    <td style="padding:0.65rem">{{ r.saleCount }}</td>
                    <td style="padding:0.65rem">{{ r.grossRevenue | money }}</td>
                    <td style="padding:0.65rem">{{ r.discountTotal | money }}</td>
                    <td style="padding:0.65rem">{{ r.taxTotal | money }}</td>
                    <td style="padding:0.65rem">{{ r.cogsTotal | money }}</td>
                    <td style="padding:0.65rem"><strong>{{ r.grossProfit | money }}</strong></td>
                  </tr>
                }
              }
            </tbody>
          </table>
        </div>
      </div>

      <div class="sa-split-reports">
        <div class="sa-card">
          <h3 style="margin-top:0">Purchase Cost Report</h3>
          <div style="overflow-x:auto">
            <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
              <thead>
                <tr style="background:#f8fafc;color:#475569;text-align:left">
                  <th style="padding:0.65rem">Date</th>
                  <th style="padding:0.65rem">Branch</th>
                  <th style="padding:0.65rem">Receipts</th>
                  <th style="padding:0.65rem">Total Cost</th>
                </tr>
              </thead>
              <tbody>
                @if (purchaseRows().length === 0) {
                  <tr>
                    <td colspan="4" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td>
                  </tr>
                } @else {
                  @for (p of purchaseRows(); track p.id) {
                    <tr style="border-top:1px solid #f1f5f9">
                      <td style="padding:0.65rem">{{ p.reportDate }}</td>
                      <td style="padding:0.65rem">{{ branchName(p.branchId) }}</td>
                      <td style="padding:0.65rem">{{ p.receiptCount }}</td>
                      <td style="padding:0.65rem"><strong>{{ p.totalCost | money }}</strong></td>
                    </tr>
                  }
                }
              </tbody>
            </table>
          </div>
        </div>

        <div class="sa-card">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:0.75rem">
            <h3 style="margin:0">Stock Valuation Report</h3>
            <label class="no-print" style="display:flex;align-items:center;gap:0.4rem;font-size:0.85rem;color:#475569">
              <input type="checkbox" [(ngModel)]="lowStockOnly" (ngModelChange)="loadStock()" />
              Low stock only
            </label>
          </div>
          <div style="overflow-x:auto">
            <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
              <thead>
                <tr style="background:#f8fafc;color:#475569;text-align:left">
                  <th style="padding:0.65rem">Product</th>
                  <th style="padding:0.65rem">On Hand</th>
                  <th style="padding:0.65rem">Available</th>
                  <th style="padding:0.65rem">Unit Cost</th>
                  <th style="padding:0.65rem">Stock Value</th>
                  <th style="padding:0.65rem">Alert</th>
                </tr>
              </thead>
              <tbody>
                @if (stockRows().length === 0) {
                  <tr>
                    <td colspan="6" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td>
                  </tr>
                } @else {
                  @for (s of stockRows(); track s.id) {
                    <tr style="border-top:1px solid #f1f5f9">
                      <td style="padding:0.65rem;display:flex;align-items:center;gap:0.45rem">
                        <sa-product-image
                          [mediaId]="productMap().get(s.productId)?.imageMediaId"
                          [name]="productLabel(s.productId)"
                          [size]="32" />
                        <span>{{ productLabel(s.productId) }}</span>
                      </td>
                      <td style="padding:0.65rem">{{ s.onHand }}</td>
                      <td style="padding:0.65rem">{{ s.available }}</td>
                      <td style="padding:0.65rem">{{ s.unitCost | money }}</td>
                      <td style="padding:0.65rem"><strong>{{ s.stockValue | money }}</strong></td>
                      <td style="padding:0.65rem">
                        <span
                          [style.color]="s.lowStock ? '#dc2626' : '#047857'"
                          style="font-weight:600;font-size:0.8rem">
                          {{ s.lowStock ? 'LOW STOCK' : 'OK' }}
                        </span>
                      </td>
                    </tr>
                  }
                }
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  `,
})
export class ReportsPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);

  readonly profit = signal<ProfitReport | null>(null);
  readonly dailyClosing = signal<DailyClosingReportDto | null>(null);
  readonly salesRows = signal<SalesReportRowDto[]>([]);
  readonly purchaseRows = signal<PurchaseReportRowDto[]>([]);
  readonly stockRows = signal<StockSnapshotDto[]>([]);
  readonly branches = signal<BranchDto[]>([]);
  readonly products = signal<ProductDto[]>([]);
  readonly generatedAt = signal(formatDateTime(new Date()));

  preset: 'TODAY' | '7D' | '30D' | 'CUSTOM' = '30D';
  branchId = '';
  fromDate = this.isoDaysAgo(30);
  toDate = this.isoDaysAgo(0);
  lowStockOnly = false;

  readonly productMap = computed(() => {
    const map = new Map<string, ProductDto>();
    for (const p of this.products()) {
      map.set(p.id, p);
    }
    return map;
  });

  ngOnInit(): void {
    this.api.listBranches().subscribe({ next: (b) => this.branches.set(b), error: () => {} });
    this.api.listProducts({ page: 0, size: 200 }).subscribe({ next: (r) => this.products.set(r.content), error: () => {} });
    this.loadAll();
  }

  applyPreset(value: 'TODAY' | '7D' | '30D' | 'CUSTOM'): void {
    this.preset = value;
    if (value === 'TODAY') {
      this.fromDate = this.isoDaysAgo(0);
      this.toDate = this.isoDaysAgo(0);
    } else if (value === '7D') {
      this.fromDate = this.isoDaysAgo(7);
      this.toDate = this.isoDaysAgo(0);
    } else if (value === '30D') {
      this.fromDate = this.isoDaysAgo(30);
      this.toDate = this.isoDaysAgo(0);
    }
    if (value !== 'CUSTOM') {
      this.loadAll();
    }
  }

  onManualDate(): void {
    this.preset = 'CUSTOM';
    this.loadAll();
  }

  loadAll(): void {
    const branch = this.branchId || undefined;
    this.api.getProfitReport(this.fromDate, this.toDate, branch).subscribe({
      next: (r) => {
        this.profit.set(r);
        this.generatedAt.set(formatDateTime(new Date()));
      },
      error: () => {},
    });
    this.api.getDailyClosingReport(this.toDate).subscribe({
      next: (d) => this.dailyClosing.set(d),
      error: () => {},
    });
    this.api.getSalesReport(this.fromDate, this.toDate, branch).subscribe({
      next: (rows) => this.salesRows.set(rows),
      error: () => {},
    });
    this.api.getPurchasesReport(this.fromDate, this.toDate, branch).subscribe({
      next: (rows) => this.purchaseRows.set(rows),
      error: () => {},
    });
    this.loadStock();
  }

  loadStock(): void {
    this.api.getStockReport(this.lowStockOnly).subscribe({
      next: (rows) => this.stockRows.set(rows),
      error: () => {},
    });
  }

  branchName(id: string): string {
    return this.branches().find((b) => b.id === id)?.name ?? id.slice(0, 8);
  }

  productLabel(productId: string): string {
    const p = this.productMap().get(productId);
    return p ? `${p.name} (${p.sku})` : productId.slice(0, 8);
  }

  downloadCsv(): void {
    this.api.exportSalesCsv(this.fromDate, this.toDate, this.branchId || undefined).subscribe({
      next: (blob) => {
        if (typeof window !== 'undefined' && typeof URL !== 'undefined') {
          const url = URL.createObjectURL(blob);
          const a = document.createElement('a');
          a.href = url;
          a.download = `sales-report-${this.fromDate}-to-${this.toDate}.csv`;
          a.click();
          URL.revokeObjectURL(url);
        }
      },
      error: () => this.toast.showError('Failed to export sales CSV'),
    });
  }

  printReport(): void {
    if (typeof window !== 'undefined') {
      window.print();
    }
  }

  private isoDaysAgo(days: number): string {
    const d = new Date();
    d.setDate(d.getDate() - days);
    return d.toISOString().slice(0, 10);
  }
}
