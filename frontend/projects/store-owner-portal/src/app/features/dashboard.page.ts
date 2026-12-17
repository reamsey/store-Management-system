import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
  BranchDto,
  DashboardSummary,
  GatewayApiClient,
  ProductDto,
  ProfitReport,
  PurchaseReportRowDto,
  SaleOrderDto,
  SalesReportRowDto,
} from 'api-client';
import { I18nService, TranslatePipe } from 'i18n';
import { MoneyPipe, ProductImageComponent, UtcDatePipe } from 'ui';

interface AnalyticsPoint {
  date: string;
  label: string;
  sales: number;
  purchases: number;
  sx: number;
  sy: number;
  px: number;
  py: number;
}

@Component({
  selector: 'app-dashboard-page',
  standalone: true,
  imports: [FormsModule, RouterLink, TranslatePipe, MoneyPipe, ProductImageComponent, UtcDatePipe],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar no-print">
        <div>
          <h2 style="margin:0">{{ 'nav.dashboard' | t }}</h2>
          <small style="color:#64748b">
            Overview for {{ branchLabel() }} | {{ fromDate }} to {{ toDate }}
          </small>
        </div>
        <div style="display:flex;gap:0.5rem;flex-wrap:wrap;align-items:center">
          <select [(ngModel)]="branchId" (ngModelChange)="load()" style="padding:0.45rem 0.65rem;border:1px solid #cbd5e1;border-radius:0.5rem">
            <option value="">All Branches</option>
            @for (b of branches(); track b.id) {
              <option [value]="b.id">{{ b.name }}</option>
            }
          </select>
          <select [(ngModel)]="preset" (ngModelChange)="applyPreset($event)" style="padding:0.45rem 0.65rem;border:1px solid #cbd5e1;border-radius:0.5rem">
            <option value="TODAY">Today</option>
            <option value="7D">Last 7 Days</option>
            <option value="30D">Last 30 Days</option>
            <option value="CUSTOM">Custom Range</option>
          </select>
          <input type="date" [(ngModel)]="fromDate" (ngModelChange)="onManualDate()" style="padding:0.42rem;border:1px solid #cbd5e1;border-radius:0.5rem" />
          <input type="date" [(ngModel)]="toDate" (ngModelChange)="onManualDate()" style="padding:0.42rem;border:1px solid #cbd5e1;border-radius:0.5rem" />
          <a class="sa-btn" style="background:#0f172a;color:#ffffff;border-color:#0f172a;text-decoration:none" href="http://localhost:4201/sell" target="_blank" rel="noopener">
            POS
          </a>
          <a class="sa-btn sa-btn-primary" style="text-decoration:none" routerLink="/reports">Business Reports</a>
          <button type="button" class="sa-btn" (click)="load()">{{ 'common.refresh' | t }}</button>
        </div>
      </div>

      @if (topCashierLabel() || topProductLabel()) {
        <div style="background:#fff7ed;border:1px solid #fed7aa;color:#9a3412;padding:0.75rem 1rem;border-radius:0.75rem;display:flex;justify-content:space-between;flex-wrap:wrap;gap:0.75rem;font-size:0.9rem">
          <span>
            <strong>Top Cashier:</strong> {{ topCashierLabel() || 'No completed sales yet' }}
          </span>
          @if (topProductLabel(); as topProd) {
            <span><strong>Top Product:</strong> {{ topProd }}</span>
          }
        </div>
      }

      @if (summary(); as dash) {
        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(220px,1fr));gap:1rem">
          <div style="background:linear-gradient(135deg,#312e81,#4338ca);color:#ffffff;border-radius:0.875rem;padding:1.15rem;display:flex;flex-direction:column;gap:0.45rem">
            <span style="font-size:0.75rem;opacity:0.85;text-transform:uppercase">Total Sales ({{ dash.totalSalesCount }})</span>
            <strong style="font-size:1.65rem">{{ dash.grossRevenue | money }}</strong>
            <a routerLink="/sales" style="color:#e0e7ff;font-size:0.82rem;text-decoration:none;margin-top:0.25rem">View Details →</a>
          </div>
          <div style="background:linear-gradient(135deg,#c2410c,#f59e0b);color:#ffffff;border-radius:0.875rem;padding:1.15rem;display:flex;flex-direction:column;gap:0.45rem">
            <span style="font-size:0.75rem;opacity:0.9;text-transform:uppercase">Gross Profit ({{ profit()?.grossMarginPercent ?? 0 }}%)</span>
            <strong style="font-size:1.65rem">{{ dash.grossProfit | money }}</strong>
            <a routerLink="/reports" style="color:#ffedd5;font-size:0.82rem;text-decoration:none;margin-top:0.25rem">View Details →</a>
          </div>
          <div style="background:linear-gradient(135deg,#047857,#10b981);color:#ffffff;border-radius:0.875rem;padding:1.15rem;display:flex;flex-direction:column;gap:0.45rem">
            <span style="font-size:0.75rem;opacity:0.9;text-transform:uppercase">Purchases ({{ purchaseReceiptCount() }} receipts)</span>
            <strong style="font-size:1.65rem">{{ dash.totalPurchaseCost | money }}</strong>
            <a routerLink="/purchases" style="color:#d1fae5;font-size:0.82rem;text-decoration:none;margin-top:0.25rem">View Details →</a>
          </div>
          <div style="background:linear-gradient(135deg,#b91c1c,#ef4444);color:#ffffff;border-radius:0.875rem;padding:1.15rem;display:flex;flex-direction:column;gap:0.45rem">
            <span style="font-size:0.75rem;opacity:0.9;text-transform:uppercase">Pending / Unpaid ({{ pendingCount() }})</span>
            <strong style="font-size:1.65rem">{{ pendingTotal() | money }}</strong>
            <a routerLink="/sales" style="color:#fee2e2;font-size:0.82rem;text-decoration:none;margin-top:0.25rem">View Details →</a>
          </div>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:1rem">
          <div class="sa-card" style="display:flex;flex-direction:column;gap:0.35rem">
            <strong style="font-size:1.35rem;color:#dc2626">{{ dash.lowStockItemCount }}</strong>
            <span style="font-size:0.85rem;color:#334155">{{ 'owner.lowStock' | t }}</span>
            <a routerLink="/inventory" style="font-size:0.8rem;color:#0f766e;text-decoration:none;margin-top:0.25rem">Check Now →</a>
          </div>
          <div class="sa-card" style="display:flex;flex-direction:column;gap:0.35rem">
            <strong style="font-size:1.35rem;color:#0f172a">{{ dash.totalStockValuation | money }}</strong>
            <span style="font-size:0.85rem;color:#334155">{{ 'owner.stockValuation' | t }}</span>
            <a routerLink="/inventory" style="font-size:0.8rem;color:#0f766e;text-decoration:none;margin-top:0.25rem">View Report →</a>
          </div>
          <div class="sa-card" style="display:flex;flex-direction:column;gap:0.35rem">
            <strong style="font-size:1.35rem;color:#0f172a">{{ dash.cogsTotal | money }}</strong>
            <span style="font-size:0.85rem;color:#334155">Cost of Goods Sold (COGS)</span>
            <a routerLink="/reports" style="font-size:0.8rem;color:#0f766e;text-decoration:none;margin-top:0.25rem">View Report →</a>
          </div>
          <div class="sa-card" style="display:flex;flex-direction:column;gap:0.35rem">
            <strong style="font-size:1.35rem;color:#0f172a">{{ openShiftsCount() }}</strong>
            <span style="font-size:0.85rem;color:#334155">Open Cashier Shifts</span>
            <a routerLink="/sales" style="font-size:0.8rem;color:#0f766e;text-decoration:none;margin-top:0.25rem">View Details →</a>
          </div>
        </div>
      }

      <div class="sa-split-analytics">
        <div class="sa-card" style="display:flex;flex-direction:column;gap:0.75rem">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:0.5rem">
            <h3 style="margin:0">Sales vs Purchase Analytics</h3>
            <div style="display:flex;gap:1rem;font-size:0.82rem;color:#475569">
              <span><span style="display:inline-block;width:10px;height:10px;border-radius:50%;background:#4f46e5;margin-right:4px"></span>Sales</span>
              <span><span style="display:inline-block;width:10px;height:10px;border-radius:50%;background:#ef4444;margin-right:4px"></span>Purchases</span>
            </div>
          </div>

          @if (analyticsPoints().length === 0) {
            <div style="padding:2rem;text-align:center;color:#64748b;background:#f8fafc;border-radius:0.75rem">
              No daily sales or purchase analytics recorded in this date range.
            </div>
          } @else {
            <svg viewBox="0 0 680 230" width="100%" style="max-height:240px;overflow:visible">
              <defs>
                <linearGradient id="salesAreaGrad" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stop-color="#4f46e5" stop-opacity="0.22" />
                  <stop offset="100%" stop-color="#4f46e5" stop-opacity="0.02" />
                </linearGradient>
                <linearGradient id="purchaseAreaGrad" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stop-color="#ef4444" stop-opacity="0.18" />
                  <stop offset="100%" stop-color="#ef4444" stop-opacity="0.02" />
                </linearGradient>
              </defs>
              @for (tick of chartTicks(); track tick.y) {
                <line x1="56" [attr.y1]="tick.y" x2="656" [attr.y2]="tick.y" stroke="#e2e8f0" stroke-dasharray="3 3" />
                <text x="48" [attr.y]="tick.y + 4" text-anchor="end" fill="#64748b" font-size="10">{{ tick.label }}</text>
              }
              <polygon [attr.points]="salesAreaPoints()" fill="url(#salesAreaGrad)" />
              <polygon [attr.points]="purchaseAreaPoints()" fill="url(#purchaseAreaGrad)" />
              <polyline fill="none" stroke="#4f46e5" stroke-width="2.5" [attr.points]="salesLinePoints()" />
              <polyline fill="none" stroke="#ef4444" stroke-width="2.5" [attr.points]="purchaseLinePoints()" />
              @for (pt of analyticsPoints(); track pt.date) {
                <circle [attr.cx]="pt.sx" [attr.cy]="pt.sy" r="4" fill="#4f46e5" stroke="#ffffff" stroke-width="1.5" />
                <circle [attr.cx]="pt.px" [attr.cy]="pt.py" r="4" fill="#ef4444" stroke="#ffffff" stroke-width="1.5" />
                <text [attr.x]="pt.sx" y="218" text-anchor="middle" fill="#64748b" font-size="10">{{ pt.label }}</text>
              }
            </svg>
          }
        </div>

        <div class="sa-card">
          <h3 style="margin-top:0">Quick Stats</h3>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:0.75rem">
            <div style="background:#f8fafc;border-radius:0.65rem;padding:0.85rem">
              <div style="font-size:0.78rem;color:#64748b">Active Products</div>
              <strong style="font-size:1.25rem">{{ productCount() }}</strong>
            </div>
            <div style="background:#f8fafc;border-radius:0.65rem;padding:0.85rem">
              <div style="font-size:0.78rem;color:#64748b">Customers</div>
              <strong style="font-size:1.25rem">{{ customerCount() }}</strong>
            </div>
            <div style="background:#f8fafc;border-radius:0.65rem;padding:0.85rem">
              <div style="font-size:0.78rem;color:#64748b">Suppliers</div>
              <strong style="font-size:1.25rem">{{ supplierCount() }}</strong>
            </div>
            <div style="background:#f8fafc;border-radius:0.65rem;padding:0.85rem">
              <div style="font-size:0.78rem;color:#64748b">Completed Payments</div>
              <strong style="font-size:1.25rem">{{ completedPaymentsCount() }}</strong>
            </div>
            <div style="background:#f8fafc;border-radius:0.65rem;padding:0.85rem">
              <div style="font-size:0.78rem;color:#64748b">Stock Movements</div>
              <strong style="font-size:1.25rem">{{ stockMovementsCount() }}</strong>
            </div>
            <div style="background:#f8fafc;border-radius:0.65rem;padding:0.85rem">
              <div style="font-size:0.78rem;color:#64748b">Profit Margin</div>
              <strong style="font-size:1.25rem">{{ profit()?.grossMarginPercent ?? 0 }}%</strong>
            </div>
          </div>
        </div>
      </div>

      <div class="sa-split-equal">
        <div class="sa-card">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:0.75rem">
            <h3 style="margin:0">Top Selling Products</h3>
            <a routerLink="/products" style="font-size:0.85rem;color:#0f766e;text-decoration:none">View All</a>
          </div>
          <div style="overflow-x:auto">
            <table style="width:100%;border-collapse:collapse;font-size:0.88rem">
              <thead>
                <tr style="background:#f8fafc;color:#475569;text-align:left">
                  <th style="padding:0.6rem">Product</th>
                  <th style="padding:0.6rem">Qty</th>
                  <th style="padding:0.6rem">{{ 'owner.revenue' | t }}</th>
                  <th style="padding:0.6rem">{{ 'owner.profit' | t }}</th>
                </tr>
              </thead>
              <tbody>
                @if ((summary()?.topProducts?.length ?? 0) === 0) {
                  <tr>
                    <td colspan="4" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td>
                  </tr>
                } @else {
                  @for (tp of summary()?.topProducts ?? []; track tp.productId) {
                    <tr style="border-top:1px solid #f1f5f9">
                      <td style="padding:0.6rem;display:flex;align-items:center;gap:0.5rem">
                        <sa-product-image
                          [mediaId]="productMap().get(tp.productId)?.imageMediaId"
                          [name]="productLabel(tp.productId)"
                          [size]="34" />
                        <span>{{ productLabel(tp.productId) }}</span>
                      </td>
                      <td style="padding:0.6rem">{{ tp.qtySold }}</td>
                      <td style="padding:0.6rem">{{ tp.revenueTotal | money }}</td>
                      <td style="padding:0.6rem"><strong>{{ tp.grossProfit | money }}</strong></td>
                    </tr>
                  }
                }
              </tbody>
            </table>
          </div>
        </div>

        <div class="sa-card">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:0.75rem">
            <h3 style="margin:0">Recent Sales</h3>
            <a routerLink="/sales" style="font-size:0.85rem;color:#0f766e;text-decoration:none">View All</a>
          </div>
          <div style="overflow-x:auto">
            <table style="width:100%;border-collapse:collapse;font-size:0.88rem">
              <thead>
                <tr style="background:#f8fafc;color:#475569;text-align:left">
                  <th style="padding:0.6rem">Invoice #</th>
                  <th style="padding:0.6rem">Date &amp; Time</th>
                  <th style="padding:0.6rem">Method</th>
                  <th style="padding:0.6rem">{{ 'common.status' | t }}</th>
                  <th style="padding:0.6rem">{{ 'common.total' | t }}</th>
                </tr>
              </thead>
              <tbody>
                @if (recentOrders().length === 0) {
                  <tr>
                    <td colspan="5" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td>
                  </tr>
                } @else {
                  @for (o of recentOrders(); track o.id) {
                    <tr style="border-top:1px solid #f1f5f9">
                      <td style="padding:0.6rem"><strong>{{ o.saleNumber }}</strong></td>
                      <td style="padding:0.6rem">{{ o.createdAt | utcDate }}</td>
                      <td style="padding:0.6rem">{{ o.paymentMethod }}</td>
                      <td style="padding:0.6rem">{{ o.status }}</td>
                      <td style="padding:0.6rem"><strong>{{ o.totalAmount | money }}</strong></td>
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
export class DashboardPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  readonly i18n = inject(I18nService);

  readonly summary = signal<DashboardSummary | null>(null);
  readonly profit = signal<ProfitReport | null>(null);
  readonly salesRows = signal<SalesReportRowDto[]>([]);
  readonly purchaseRows = signal<PurchaseReportRowDto[]>([]);
  readonly branches = signal<BranchDto[]>([]);
  readonly products = signal<ProductDto[]>([]);
  readonly orders = signal<SaleOrderDto[]>([]);
  readonly loading = signal(false);

  readonly productCount = signal(0);
  readonly customerCount = signal(0);
  readonly supplierCount = signal(0);
  readonly completedPaymentsCount = signal(0);
  readonly stockMovementsCount = signal(0);
  readonly openShiftsCount = signal(0);

  preset: 'TODAY' | '7D' | '30D' | 'CUSTOM' = '30D';
  branchId = '';
  fromDate = this.isoDaysAgo(30);
  toDate = this.isoDaysAgo(0);

  readonly productMap = computed(() => {
    const map = new Map<string, ProductDto>();
    for (const p of this.products()) {
      map.set(p.id, p);
    }
    return map;
  });

  readonly branchLabel = computed(() => {
    if (!this.branchId) return 'All Branches';
    return this.branches().find((b) => b.id === this.branchId)?.name ?? 'Selected Branch';
  });

  readonly purchaseReceiptCount = computed(() =>
    this.purchaseRows().reduce((sum, r) => sum + Number(r.receiptCount ?? 0), 0),
  );

  readonly pendingOrders = computed(() => this.orders().filter((o) => o.status === 'PENDING_PAYMENT'));
  readonly pendingCount = computed(() => this.pendingOrders().length);
  readonly pendingTotal = computed(() =>
    this.pendingOrders().reduce((sum, o) => sum + Number(o.totalAmount ?? 0), 0),
  );

  readonly recentOrders = computed(() => this.orders().slice(0, 6));

  readonly topCashierLabel = computed(() => {
    const tally = new Map<string, { count: number; total: number }>();
    for (const r of this.salesRows()) {
      const key = r.cashierId || 'Cashier';
      const cur = tally.get(key) ?? { count: 0, total: 0 };
      cur.count += Number(r.saleCount ?? 0);
      cur.total += Number(r.grossRevenue ?? 0);
      tally.set(key, cur);
    }
    let best: { id: string; count: number; total: number } | null = null;
    for (const [id, v] of tally.entries()) {
      if (!best || v.total > best.total) {
        best = { id, ...v };
      }
    }
    if (!best) return '';
    return `${best.id} (${best.count} sales · ${this.i18n.formatMoney(best.total, this.i18n.currency() === 'KHR' ? 'KHR' : 'USD')})`;
  });

  readonly topProductLabel = computed(() => {
    const first = this.summary()?.topProducts?.[0];
    if (!first) return '';
    return `${this.productLabel(first.productId)} (${first.qtySold} sold)`;
  });

  readonly analyticsPoints = computed<AnalyticsPoint[]>(() => {
    const byDate = new Map<string, { sales: number; purchases: number }>();
    for (const s of this.salesRows()) {
      const cur = byDate.get(s.reportDate) ?? { sales: 0, purchases: 0 };
      cur.sales += Number(s.grossRevenue ?? 0);
      byDate.set(s.reportDate, cur);
    }
    for (const p of this.purchaseRows()) {
      const cur = byDate.get(p.reportDate) ?? { sales: 0, purchases: 0 };
      cur.purchases += Number(p.totalCost ?? 0);
      byDate.set(p.reportDate, cur);
    }
    const dates = Array.from(byDate.keys()).sort();
    if (dates.length === 0) return [];
    const maxVal = Math.max(
      1,
      ...dates.map((d) => Math.max(byDate.get(d)!.sales, byDate.get(d)!.purchases)),
    );
    const leftX = 64;
    const width = 584;
    const topY = 20;
    const height = 175;
    return dates.map((d, idx) => {
      const v = byDate.get(d)!;
      const x = dates.length === 1 ? leftX + width / 2 : leftX + (idx / (dates.length - 1)) * width;
      const sy = topY + height - (v.sales / maxVal) * height;
      const py = topY + height - (v.purchases / maxVal) * height;
      return {
        date: d,
        label: d.slice(5),
        sales: v.sales,
        purchases: v.purchases,
        sx: Math.round(x),
        sy: Math.round(sy),
        px: Math.round(x),
        py: Math.round(py),
      };
    });
  });

  readonly chartTicks = computed(() => {
    const pts = this.analyticsPoints();
    const maxVal = pts.length ? Math.max(1, ...pts.map((p) => Math.max(p.sales, p.purchases))) : 100;
    return [0, 0.25, 0.5, 0.75, 1].map((ratio) => {
      const val = maxVal * ratio;
      const y = Math.round(195 - ratio * 175);
      return { y, label: this.i18n.formatMoney(this.i18n.convertAmount(val, 'USD', this.i18n.currency())) };
    });
  });

  readonly salesLinePoints = computed(() =>
    this.analyticsPoints().map((p) => `${p.sx},${p.sy}`).join(' '),
  );

  readonly purchaseLinePoints = computed(() =>
    this.analyticsPoints().map((p) => `${p.px},${p.py}`).join(' '),
  );

  readonly salesAreaPoints = computed(() => {
    const pts = this.analyticsPoints();
    if (pts.length === 0) return '';
    return `${pts[0].sx},195 ${this.salesLinePoints()} ${pts[pts.length - 1].sx},195`;
  });

  readonly purchaseAreaPoints = computed(() => {
    const pts = this.analyticsPoints();
    if (pts.length === 0) return '';
    return `${pts[0].px},195 ${this.purchaseLinePoints()} ${pts[pts.length - 1].px},195`;
  });

  ngOnInit(): void {
    this.api.listBranches().subscribe({ next: (b) => this.branches.set(b), error: () => {} });
    this.api.listProducts({ page: 0, size: 200 }).subscribe({
      next: (r) => {
        this.products.set(r.content);
        this.productCount.set(r.totalElements);
      },
      error: () => {},
    });
    this.api.listCustomers({ size: 1 }).subscribe({ next: (r) => this.customerCount.set(r.totalElements), error: () => {} });
    this.api.listSuppliers({ size: 1 }).subscribe({ next: (r) => this.supplierCount.set(r.totalElements), error: () => {} });
    this.api.listPayments({ size: 50 }).subscribe({
      next: (r) => this.completedPaymentsCount.set(r.content.filter((p) => p.status === 'COMPLETED').length),
      error: () => {},
    });
    this.api.listStockMovements({ size: 1 }).subscribe({ next: (r) => this.stockMovementsCount.set(r.totalElements), error: () => {} });
    this.api.listShifts({ size: 50 }).subscribe({
      next: (r) => this.openShiftsCount.set(r.content.filter((s) => s.status === 'OPEN').length),
      error: () => {},
    });
    this.load();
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
      this.load();
    }
  }

  onManualDate(): void {
    this.preset = 'CUSTOM';
    this.load();
  }

  load(): void {
    this.loading.set(true);
    const branch = this.branchId || undefined;
    this.api.getDashboard(this.fromDate, this.toDate, branch).subscribe({
      next: (data) => {
        this.summary.set(data);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
    this.api.getProfitReport(this.fromDate, this.toDate, branch).subscribe({
      next: (p) => this.profit.set(p),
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
    this.api.listSaleOrders({ branchId: branch, size: 50 }).subscribe({
      next: (r) => this.orders.set(r.content),
      error: () => {},
    });
  }

  productLabel(productId: string): string {
    const p = this.productMap().get(productId);
    return p ? `${p.name} (${p.sku})` : productId.slice(0, 8);
  }

  private isoDaysAgo(days: number): string {
    const d = new Date();
    d.setDate(d.getDate() - days);
    return d.toISOString().slice(0, 10);
  }
}
