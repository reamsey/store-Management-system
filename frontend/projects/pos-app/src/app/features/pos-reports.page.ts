import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { CashierShiftDto, GatewayApiClient, ProductDto, SaleOrderDto } from 'api-client';
import { AuthService } from 'auth';
import { MoneyPipe, ToastService, formatDateTime } from 'ui';
import { I18nService, TranslatePipe } from 'i18n';

type PosReportKey = 'by-invoice' | 'by-product' | 'by-shift';

interface PosReportCard {
  key: PosReportKey;
  title: string;
  description: string;
}

const POS_REPORT_CARDS: PosReportCard[] = [
  {
    key: 'by-invoice',
    title: 'By Invoice Number',
    description: 'Search sales by invoice #, receipt #, shift, product, or status and reprint 80mm receipts.',
  },
  {
    key: 'by-product',
    title: 'By Product Number',
    description: 'Summary of quantity sold, invoice count, and total sales grouped by SKU and barcode.',
  },
  {
    key: 'by-shift',
    title: 'By Shift',
    description: 'Review open and closed shifts with deposit money, expected cash, counted cash, and variance.',
  },
];

interface ProductSalesSummary {
  productId: string;
  sku: string;
  barcode: string;
  productName: string;
  invoiceCount: number;
  qtySold: number;
  totalAmount: number;
}

@Component({
  selector: 'app-pos-reports',
  standalone: true,
  imports: [FormsModule, RouterLink, TranslatePipe, MoneyPipe],
  template: `
    <div style="display:flex;flex-direction:column;gap:1rem">
      @if (!reportKey()) {
        <div class="pos-card">
          <h2 style="margin:0">Cashier Selling Reports</h2>
          <small style="color:#64748b">Seller: {{ sellerLabel() }} · Choose a report below to open it on its own page.</small>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:0.85rem">
          @for (card of reportCards; track card.key) {
            <a
              [routerLink]="['/reports', card.key]"
              class="pos-card"
              style="display:flex;flex-direction:column;justify-content:space-between;gap:0.6rem;text-decoration:none;color:inherit;border:1px solid #e2e8f0">
              <div>
                <h3 style="margin:0 0 0.35rem 0;color:#0f172a">{{ card.title }}</h3>
                <p style="margin:0;font-size:0.88rem;color:#475569;line-height:1.45">{{ card.description }}</p>
              </div>
              <span style="font-size:0.85rem;font-weight:700;color:#0f766e">Open Report →</span>
            </a>
          }
        </div>
      } @else {
        <div class="pos-card no-print" style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:0.75rem">
          <div style="display:flex;align-items:center;gap:0.75rem;flex-wrap:wrap">
            <a routerLink="/reports" class="pos-btn" style="text-decoration:none">← All Reports</a>
            <div>
              <h2 style="margin:0">{{ activeReportTitle() }}</h2>
              <small style="color:#64748b">Seller: {{ sellerLabel() }} | Updated: {{ reportTimestamp() }}</small>
            </div>
          </div>
          <div style="display:flex;gap:0.5rem;align-items:center;flex-wrap:wrap">
            <select
              aria-label="Switch Report"
              [ngModel]="reportKey()"
              (ngModelChange)="switchReport($event)"
              style="padding:0.45rem 0.65rem;border:1px solid #cbd5e1;border-radius:0.45rem;background:#fff;font-size:0.88rem">
              @for (card of reportCards; track card.key) {
                <option [value]="card.key">{{ card.title }}</option>
              }
            </select>
            <button type="button" class="pos-btn" (click)="reloadAll()">{{ 'common.refresh' | t }}</button>
            <button type="button" class="pos-btn pos-btn-primary" (click)="printReport()">Print Report</button>
          </div>
        </div>

        @if (reportKey() === 'by-invoice' || reportKey() === 'by-product') {
          <div class="pos-card no-print" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:0.75rem;align-items:end">
            @if (reportKey() === 'by-invoice') {
              <div>
                <label style="display:block;font-size:0.8rem;color:#475569;margin-bottom:0.25rem">By Invoice Number</label>
                <input
                  [(ngModel)]="invoiceQuery"
                  placeholder="SO-... or RCP-..."
                  (keyup.enter)="loadOrders()"
                  style="width:100%;padding:0.45rem;border:1px solid #cbd5e1;border-radius:0.4rem" />
              </div>
            }
            <div>
              <label style="display:block;font-size:0.8rem;color:#475569;margin-bottom:0.25rem">By Shift</label>
              <select
                [(ngModel)]="selectedShiftId"
                (ngModelChange)="loadOrders()"
                style="width:100%;padding:0.45rem;border:1px solid #cbd5e1;border-radius:0.4rem">
                <option value="">All My Shifts</option>
                @for (s of shifts(); track s.id) {
                  <option [value]="s.id">{{ formatShiftLabel(s) }}</option>
                }
              </select>
            </div>
            <div>
              <label style="display:block;font-size:0.8rem;color:#475569;margin-bottom:0.25rem">By Product Number (SKU / Barcode)</label>
              <input
                [(ngModel)]="productQuery"
                placeholder="SKU, barcode, or name..."
                (keyup.enter)="loadOrders()"
                style="width:100%;padding:0.45rem;border:1px solid #cbd5e1;border-radius:0.4rem" />
            </div>
            <div>
              <label style="display:block;font-size:0.8rem;color:#475569;margin-bottom:0.25rem">Product</label>
              <select
                [(ngModel)]="selectedProductId"
                (ngModelChange)="loadOrders()"
                style="width:100%;padding:0.45rem;border:1px solid #cbd5e1;border-radius:0.4rem">
                <option value="">All Products</option>
                @for (p of products(); track p.id) {
                  <option [value]="p.id">{{ p.sku }} — {{ p.name }}</option>
                }
              </select>
            </div>
            <div>
              <label style="display:block;font-size:0.8rem;color:#475569;margin-bottom:0.25rem">{{ 'common.status' | t }}</label>
              <select
                [(ngModel)]="selectedStatus"
                (ngModelChange)="loadOrders()"
                style="width:100%;padding:0.45rem;border:1px solid #cbd5e1;border-radius:0.4rem">
                <option value="">All Statuses</option>
                <option value="COMPLETED">COMPLETED</option>
                <option value="PENDING_PAYMENT">PENDING_PAYMENT</option>
                <option value="CANCELLED">CANCELLED</option>
              </select>
            </div>
            <div style="display:flex;gap:0.4rem">
              <button type="button" class="pos-btn pos-btn-primary" (click)="loadOrders()">{{ 'common.search' | t }}</button>
              <button type="button" class="pos-btn" (click)="resetFilters()">Reset</button>
            </div>
          </div>

          <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:0.75rem">
            <div class="pos-card">
              <div style="font-size:0.8rem;color:#64748b">Invoices</div>
              <strong style="font-size:1.35rem">{{ filteredOrders().length }}</strong>
            </div>
            <div class="pos-card">
              <div style="font-size:0.8rem;color:#64748b">Items Sold</div>
              <strong style="font-size:1.35rem">{{ totalQtySold() }}</strong>
            </div>
            <div class="pos-card">
              <div style="font-size:0.8rem;color:#64748b">Total Sales</div>
              <strong style="font-size:1.35rem">{{ totalSalesAmount() | money }}</strong>
            </div>
            <div class="pos-card">
              <div style="font-size:0.8rem;color:#64748b">Cash / Non-Cash</div>
              <strong style="font-size:1.05rem">{{ cashTotal() | money }} / {{ nonCashTotal() | money }}</strong>
            </div>
          </div>
        }

        @if (reportKey() === 'by-invoice') {
          <div class="pos-card">
            <h3 style="margin-top:0">By Invoice Number</h3>
        <div style="overflow-x:auto">
          <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
            <thead>
              <tr style="background:#f8fafc;color:#475569;text-align:left">
                <th style="padding:0.6rem">Invoice #</th>
                <th style="padding:0.6rem">Receipt #</th>
                <th style="padding:0.6rem">Shift</th>
                <th style="padding:0.6rem">Products (SKU x Qty)</th>
                <th style="padding:0.6rem">Method</th>
                <th style="padding:0.6rem">{{ 'common.status' | t }}</th>
                <th style="padding:0.6rem">{{ 'common.total' | t }}</th>
                <th style="padding:0.6rem">Created Date &amp; Time</th>
                <th style="padding:0.6rem">Completed Date &amp; Time</th>
                <th class="no-print" style="padding:0.6rem">{{ 'common.actions' | t }}</th>
              </tr>
            </thead>
            <tbody>
              @if (loading()) {
                <tr>
                  <td colspan="10" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.loading' | t }}</td>
                </tr>
              } @else if (filteredOrders().length === 0) {
                <tr>
                  <td colspan="10" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td>
                </tr>
              } @else {
                @for (o of filteredOrders(); track o.id) {
                  <tr style="border-top:1px solid #f1f5f9">
                    <td style="padding:0.6rem"><strong>{{ o.saleNumber }}</strong></td>
                    <td style="padding:0.6rem">{{ o.receiptNumber || '-' }}</td>
                    <td style="padding:0.6rem">{{ shortShift(o.shiftId) }}</td>
                    <td style="padding:0.6rem">{{ formatOrderLines(o) }}</td>
                    <td style="padding:0.6rem">{{ o.paymentMethod }}</td>
                    <td style="padding:0.6rem">{{ o.status }}</td>
                    <td style="padding:0.6rem"><strong>{{ o.totalAmount | money }}</strong></td>
                    <td style="padding:0.6rem">{{ formatDate(o.createdAt) }}</td>
                    <td style="padding:0.6rem">{{ formatDate(o.completedAt) }}</td>
                    <td class="no-print" style="padding:0.6rem">
                      <button type="button" class="pos-btn" (click)="selectedReceipt.set(o)">{{ 'pos.receipt' | t }}</button>
                    </td>
                  </tr>
                }
              }
            </tbody>
          </table>
        </div>
      </div>

        }

        @if (reportKey() === 'by-product') {
          <div class="pos-card">
            <h3 style="margin-top:0">By Product Number</h3>
        <div style="overflow-x:auto">
          <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
            <thead>
              <tr style="background:#f8fafc;color:#475569;text-align:left">
                <th style="padding:0.6rem">Product # (SKU)</th>
                <th style="padding:0.6rem">Barcode</th>
                <th style="padding:0.6rem">Product Name</th>
                <th style="padding:0.6rem">Invoices</th>
                <th style="padding:0.6rem">Qty Sold</th>
                <th style="padding:0.6rem">Total Sales</th>
              </tr>
            </thead>
            <tbody>
              @if (productSummary().length === 0) {
                <tr>
                  <td colspan="6" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td>
                </tr>
              } @else {
                @for (row of productSummary(); track row.productId) {
                  <tr style="border-top:1px solid #f1f5f9">
                    <td style="padding:0.6rem"><strong>{{ row.sku }}</strong></td>
                    <td style="padding:0.6rem">{{ row.barcode || '-' }}</td>
                    <td style="padding:0.6rem">{{ row.productName }}</td>
                    <td style="padding:0.6rem">{{ row.invoiceCount }}</td>
                    <td style="padding:0.6rem">{{ row.qtySold }}</td>
                    <td style="padding:0.6rem"><strong>{{ row.totalAmount | money }}</strong></td>
                  </tr>
                }
              }
            </tbody>
          </table>
        </div>
      </div>

        }

        @if (reportKey() === 'by-shift') {
          <div class="pos-card">
            <h3 style="margin-top:0">By Shift</h3>
        <div style="overflow-x:auto">
          <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
            <thead>
              <tr style="background:#f8fafc;color:#475569;text-align:left">
                <th style="padding:0.6rem">Shift</th>
                <th style="padding:0.6rem">{{ 'common.status' | t }}</th>
                <th style="padding:0.6rem">Opened</th>
                <th style="padding:0.6rem">Closed</th>
                <th style="padding:0.6rem">{{ 'pos.openingCash' | t }}</th>
                <th style="padding:0.6rem">Expected Cash</th>
                <th style="padding:0.6rem">{{ 'pos.countedCash' | t }}</th>
                <th style="padding:0.6rem">{{ 'pos.variance' | t }}</th>
                <th class="no-print" style="padding:0.6rem">{{ 'common.actions' | t }}</th>
              </tr>
            </thead>
            <tbody>
              @if (shifts().length === 0) {
                <tr>
                  <td colspan="9" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td>
                </tr>
              } @else {
                @for (s of shifts(); track s.id) {
                  <tr style="border-top:1px solid #f1f5f9">
                    <td style="padding:0.6rem"><strong>{{ s.id.slice(0, 8) }}</strong></td>
                    <td style="padding:0.6rem">{{ s.status }}</td>
                    <td style="padding:0.6rem">{{ formatDate(s.openedAt) }}</td>
                    <td style="padding:0.6rem">{{ s.closedAt ? formatDate(s.closedAt) : '-' }}</td>
                    <td style="padding:0.6rem">{{ formatShiftDeposit(s) }}</td>
                    <td style="padding:0.6rem">{{ s.expectedCash | money }}</td>
                    <td style="padding:0.6rem">{{ s.countedCash !== undefined && s.countedCash !== null ? (s.countedCash | money) : '-' }}</td>
                    <td style="padding:0.6rem">{{ shiftVariance(s) !== null ? (shiftVariance(s)! | money) : '-' }}</td>
                    <td class="no-print" style="padding:0.6rem">
                      <button type="button" class="pos-btn" (click)="filterByShift(s.id)">Filter Invoices</button>
                    </td>
                  </tr>
                }
              }
            </tbody>
          </table>
        </div>
      </div>

        }
      }

      @if (selectedReceipt(); as receipt) {
        <div class="pos-modal-backdrop no-print" (click)="selectedReceipt.set(null)">
          <div class="pos-modal" (click)="$event.stopPropagation()">
            <div class="receipt-80mm">
              <h4 style="text-align:center;margin:0">StoreSaaS POS Receipt</h4>
              <p>
                Invoice: {{ receipt.saleNumber }}<br />
                Receipt: {{ receipt.receiptNumber || '-' }}<br />
                Date &amp; Time: {{ formatDate(receipt.completedAt || receipt.createdAt) }}<br />
                @if (receipt.completedAt && receipt.createdAt) {
                  Created: {{ formatDate(receipt.createdAt) }}<br />
                }
                Shift: {{ shortShift(receipt.shiftId) }}<br />
                Method: {{ receipt.paymentMethod }}<br />
                Cashier: {{ receipt.cashierUserId || sellerLabel() }}<br />
                Status: {{ receipt.status }}
              </p>
              <hr />
              @for (line of receipt.lines; track line.productId) {
                <div style="display:flex;justify-content:space-between">
                  <span>{{ productSku(line.productId) }} {{ line.productName || line.productId }} x{{ line.qty }}</span>
                  <span>{{ line.lineTotal }}</span>
                </div>
              }
              <hr />
              <div style="display:flex;justify-content:space-between;font-weight:700">
                <span>TOTAL</span>
                <span>{{ receipt.totalAmount | money }}</span>
              </div>
            </div>
            <div style="display:flex;justify-content:flex-end;gap:0.5rem;margin-top:0.75rem">
              <button type="button" class="pos-btn" (click)="selectedReceipt.set(null)">{{ 'common.cancel' | t }}</button>
              <button type="button" class="pos-btn pos-btn-primary" (click)="printReport()">{{ 'pos.printReceipt' | t }}</button>
            </div>
          </div>
        </div>
      }
    </div>
  `,
})
export class PosReportsPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  readonly i18n = inject(I18nService);

  readonly reportCards = POS_REPORT_CARDS;
  readonly reportKey = signal<PosReportKey | null>(null);
  readonly activeReportTitle = computed(
    () => this.reportCards.find((c) => c.key === this.reportKey())?.title ?? 'Cashier Selling Report',
  );

  readonly orders = signal<SaleOrderDto[]>([]);
  readonly shifts = signal<CashierShiftDto[]>([]);
  readonly products = signal<ProductDto[]>([]);
  readonly loading = signal(false);
  readonly selectedReceipt = signal<SaleOrderDto | null>(null);
  readonly reportTimestamp = signal(formatDateTime(new Date()));

  readonly sellerLabel = computed(() => this.auth.user()?.fullName || this.auth.user()?.username || 'Cashier');

  invoiceQuery = '';
  selectedShiftId = '';
  productQuery = '';
  selectedProductId = '';
  selectedStatus = '';

  readonly productMap = computed(() => {
    const map = new Map<string, ProductDto>();
    for (const p of this.products()) {
      map.set(p.id, p);
    }
    return map;
  });

  readonly filteredOrders = computed(() => {
    const pq = this.productQuery.trim().toLowerCase();
    const pid = this.selectedProductId;
    return this.orders().filter((o) => {
      if (!pq && !pid) return true;
      return o.lines.some((l) => {
        if (pid && l.productId !== pid) return false;
        if (!pq) return true;
        const p = this.productMap().get(l.productId);
        return (
          (l.productName ?? '').toLowerCase().includes(pq) ||
          l.productId.toLowerCase().includes(pq) ||
          (p?.sku ?? '').toLowerCase().includes(pq) ||
          (p?.barcode ?? '').toLowerCase().includes(pq)
        );
      });
    });
  });

  readonly productSummary = computed<ProductSalesSummary[]>(() => {
    const pq = this.productQuery.trim().toLowerCase();
    const pid = this.selectedProductId;
    const agg = new Map<string, ProductSalesSummary & { orderIds: Set<string> }>();
    for (const order of this.filteredOrders()) {
      for (const line of order.lines) {
        if (pid && line.productId !== pid) continue;
        const p = this.productMap().get(line.productId);
        if (pq) {
          const matchesLine =
            (line.productName ?? '').toLowerCase().includes(pq) ||
            line.productId.toLowerCase().includes(pq) ||
            (p?.sku ?? '').toLowerCase().includes(pq) ||
            (p?.barcode ?? '').toLowerCase().includes(pq);
          if (!matchesLine) continue;
        }
        const existing = agg.get(line.productId);
        if (existing) {
          existing.qtySold += Number(line.qty);
          existing.totalAmount += Number(line.lineTotal);
          existing.orderIds.add(order.id);
          existing.invoiceCount = existing.orderIds.size;
        } else {
          agg.set(line.productId, {
            productId: line.productId,
            sku: p?.sku ?? line.productId.slice(0, 8),
            barcode: p?.barcode ?? '',
            productName: line.productName || p?.name || line.productId,
            invoiceCount: 1,
            qtySold: Number(line.qty),
            totalAmount: Number(line.lineTotal),
            orderIds: new Set([order.id]),
          });
        }
      }
    }
    return Array.from(agg.values()).map(({ orderIds: _, ...rest }) => rest);
  });

  readonly totalQtySold = computed(() =>
    this.productSummary().reduce((sum, item) => sum + Number(item.qtySold), 0),
  );

  readonly totalSalesAmount = computed(() =>
    this.filteredOrders().reduce((sum, o) => sum + Number(o.totalAmount), 0),
  );

  readonly cashTotal = computed(() =>
    this.filteredOrders()
      .filter((o) => o.paymentMethod === 'CASH')
      .reduce((sum, o) => sum + Number(o.totalAmount), 0),
  );

  readonly nonCashTotal = computed(() =>
    this.filteredOrders()
      .filter((o) => o.paymentMethod !== 'CASH')
      .reduce((sum, o) => sum + Number(o.totalAmount), 0),
  );

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      const key = params.get('reportKey');
      const matched = this.reportCards.find((c) => c.key === key);
      this.reportKey.set(matched ? matched.key : null);
      if (matched) {
        this.reloadAll();
      }
    });
    this.route.queryParamMap.subscribe((q) => {
      const shiftId = q.get('shiftId');
      if (shiftId) {
        this.selectedShiftId = shiftId;
        if (this.reportKey() === 'by-invoice' || this.reportKey() === 'by-product') {
          this.loadOrders();
        }
      }
    });
  }

  switchReport(key: string): void {
    if (this.reportCards.some((c) => c.key === key)) {
      void this.router.navigate(['/reports', key]);
    }
  }

  reloadAll(): void {
    this.api.listProducts({ page: 0, size: 200 }).subscribe({
      next: (r) => this.products.set(r.content),
      error: () => {},
    });
    this.api.listShifts({ mineOnly: true, size: 50 }).subscribe({
      next: (r) => this.shifts.set(r.content),
      error: () => {},
    });
    this.loadOrders();
  }

  loadOrders(): void {
    this.loading.set(true);
    const trimmedProduct = this.productQuery.trim().toLowerCase();
    const matchedProduct =
      this.selectedProductId ||
      (trimmedProduct
        ? this.products().find(
            (p) =>
              p.sku.toLowerCase() === trimmedProduct ||
              (p.barcode ?? '').toLowerCase() === trimmedProduct,
          )?.id
        : undefined);

    this.api
      .listSaleOrders({
        size: 100,
        mineOnly: true,
        shiftId: this.selectedShiftId || undefined,
        productId: matchedProduct || undefined,
        invoiceNumber: this.invoiceQuery.trim() || undefined,
        status: this.selectedStatus || undefined,
      })
      .subscribe({
        next: (r) => {
          this.orders.set(r.content);
          this.reportTimestamp.set(formatDateTime(new Date()));
          this.loading.set(false);
        },
        error: () => {
          this.loading.set(false);
          this.toast.showError('Failed to load selling report');
        },
      });
  }

  resetFilters(): void {
    this.invoiceQuery = '';
    this.selectedShiftId = '';
    this.productQuery = '';
    this.selectedProductId = '';
    this.selectedStatus = '';
    this.loadOrders();
  }

  filterByShift(shiftId: string): void {
    this.selectedShiftId = shiftId;
    void this.router.navigate(['/reports', 'by-invoice'], { queryParams: { shiftId } });
  }

  productSku(productId: string): string {
    return this.productMap().get(productId)?.sku ?? productId.slice(0, 8);
  }

  formatOrderLines(order: SaleOrderDto): string {
    return order.lines
      .map((l) => `${this.productSku(l.productId)} x${l.qty}`)
      .join(', ');
  }

  formatShiftLabel(s: CashierShiftDto): string {
    return `${s.id.slice(0, 8)} (${s.status}) - ${this.formatDate(s.openedAt)}`;
  }

  shortShift(shiftId?: string): string {
    return shiftId ? shiftId.slice(0, 8) : '-';
  }

  shiftVariance(s: CashierShiftDto): number | null {
    return s.varianceAmount ?? s.variance ?? null;
  }

  formatShiftDeposit(s: CashierShiftDto): string {
    const usd = s.openingCashUsd ?? s.openingCash;
    const khr = s.openingCashKhr ?? 0;
    return `${this.i18n.formatMoney(usd, 'USD')} + ${this.i18n.formatMoney(khr, 'KHR')}`;
  }

  formatDate(iso?: string): string {
    return formatDateTime(iso);
  }

  printReport(): void {
    if (typeof window !== 'undefined') {
      window.print();
    }
  }
}
