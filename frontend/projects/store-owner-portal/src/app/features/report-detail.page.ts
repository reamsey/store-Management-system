import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  BranchDto,
  CategoryDto,
  CustomerDto,
  DailyClosingReportDto,
  GatewayApiClient,
  ProductDto,
  ProfitReport,
  PurchaseReportRowDto,
  SaleOrderDto,
  SalesReturnDto,
  StockSnapshotDto,
  UnitDto,
} from 'api-client';
import { TranslatePipe } from 'i18n';
import { KpiCardComponent, MoneyPipe, ProductImageComponent, ToastService, UtcDatePipe, formatDateTime } from 'ui';
import { REPORT_DEFINITIONS, REPORT_GROUPS, ReportKey, findReport } from './report-catalog';

interface SalesBucketRow {
  key: string;
  label: string;
  orderCount: number;
  itemCount: number;
  subtotal: number;
  discountTotal: number;
  taxTotal: number;
  netTotal: number;
  cashTotal: number;
  nonCashTotal: number;
  extra?: string;
}

interface ProductBreakdownRow {
  productId: string;
  sku: string;
  name: string;
  imageMediaId?: string;
  categoryName: string;
  unitName: string;
  invoiceCount: number;
  qtySold: number;
  revenue: number;
}

interface CategoryBreakdownRow {
  categoryId: string;
  name: string;
  productCount: number;
  invoiceCount: number;
  qtySold: number;
  revenue: number;
}

@Component({
  selector: 'app-report-detail-page',
  standalone: true,
  imports: [FormsModule, RouterLink, TranslatePipe, KpiCardComponent, MoneyPipe, ProductImageComponent, UtcDatePipe],
  template: `
    <div class="sa-page">
      @if (reportDef(); as def) {
        <div class="sa-toolbar no-print">
          <div style="display:flex;align-items:center;gap:0.75rem;flex-wrap:wrap">
            <a routerLink="/reports" class="sa-btn" style="text-decoration:none">← All Reports</a>
            <div>
              <h2 style="margin:0">{{ def.title }}</h2>
              <small style="color:#64748b">
                {{ def.description }}
                @if (!isStockReport()) {
                  · Period: {{ preset === 'ALL' ? 'All Time' : fromDate + ' to ' + toDate }}
                }
                · Updated: {{ generatedAt() }}
              </small>
            </div>
          </div>
          <div style="display:flex;gap:0.5rem;flex-wrap:wrap;align-items:center">
            <select
              aria-label="Switch Report"
              [ngModel]="reportKey()"
              (ngModelChange)="switchReport($event)"
              style="padding:0.45rem 0.65rem;border:1px solid #cbd5e1;border-radius:8px;background:#fff;font-size:0.88rem">
              @for (group of reportGroups; track group.id) {
                <optgroup [label]="group.title">
                  @for (item of group.items; track item.key) {
                    <option [value]="item.key">{{ item.title }}</option>
                  }
                </optgroup>
              }
            </select>
            <button type="button" class="sa-btn" (click)="loadAll()">{{ 'common.refresh' | t }}</button>
            <button type="button" class="sa-btn" (click)="printReport()">Print Report</button>
            <button type="button" class="sa-btn sa-btn-primary" (click)="downloadCsv()">Export Sales CSV</button>
          </div>
        </div>

        @if (!isStockReport()) {
          <div class="sa-card sa-form-grid no-print">
            @if (!isDailyClosing()) {
              <div class="sa-field">
                <label>Branch</label>
                <select name="branchId" [(ngModel)]="branchId" (ngModelChange)="onFilterChange()">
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
                  <option value="YEAR">This Year</option>
                  <option value="ALL">All Time</option>
                  <option value="CUSTOM">Custom Date Range</option>
                </select>
              </div>
              <div class="sa-field">
                <label>From Date</label>
                <input name="fromDate" type="date" [(ngModel)]="fromDate" (ngModelChange)="onManualDate()" />
              </div>
            }
            <div class="sa-field">
              <label>{{ isDailyClosing() ? 'Report Date' : 'To Date' }}</label>
              <input name="toDate" type="date" [(ngModel)]="toDate" (ngModelChange)="onManualDate()" />
            </div>
          </div>
        }

        @switch (reportKey()) {
          @case ('daily-sales') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Days" [value]="dailySales().length + ''" />
              <sa-kpi-card label="Orders" [value]="completedOrders().length + ''" />
              <sa-kpi-card label="Discounts" [value]="totalDiscountsAmount() | money" />
              <sa-kpi-card label="Net Sales" [value]="totalSalesNet() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Date</th>
                      <th style="padding:0.65rem">Orders</th>
                      <th style="padding:0.65rem">Items Sold</th>
                      <th style="padding:0.65rem">Gross Subtotal</th>
                      <th style="padding:0.65rem">Discounts</th>
                      <th style="padding:0.65rem">Tax</th>
                      <th style="padding:0.65rem">Cash</th>
                      <th style="padding:0.65rem">Non-Cash</th>
                      <th style="padding:0.65rem">Net Sales</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (dailySales().length === 0) {
                      <tr><td colspan="9" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
                    } @else {
                      @for (row of dailySales(); track row.key) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem"><strong>{{ row.label }}</strong></td>
                          <td style="padding:0.65rem">{{ row.orderCount }}</td>
                          <td style="padding:0.65rem">{{ row.itemCount }}</td>
                          <td style="padding:0.65rem">{{ row.subtotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.discountTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.taxTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.cashTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.nonCashTotal | money }}</td>
                          <td style="padding:0.65rem"><strong>{{ row.netTotal | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('weekly-sales') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Weeks" [value]="weeklySales().length + ''" />
              <sa-kpi-card label="Orders" [value]="completedOrders().length + ''" />
              <sa-kpi-card label="Discounts" [value]="totalDiscountsAmount() | money" />
              <sa-kpi-card label="Net Sales" [value]="totalSalesNet() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Week</th>
                      <th style="padding:0.65rem">Orders</th>
                      <th style="padding:0.65rem">Items Sold</th>
                      <th style="padding:0.65rem">Gross Subtotal</th>
                      <th style="padding:0.65rem">Discounts</th>
                      <th style="padding:0.65rem">Tax</th>
                      <th style="padding:0.65rem">Cash</th>
                      <th style="padding:0.65rem">Non-Cash</th>
                      <th style="padding:0.65rem">Net Sales</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (weeklySales().length === 0) {
                      <tr><td colspan="9" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
                    } @else {
                      @for (row of weeklySales(); track row.key) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem"><strong>{{ row.label }}</strong></td>
                          <td style="padding:0.65rem">{{ row.orderCount }}</td>
                          <td style="padding:0.65rem">{{ row.itemCount }}</td>
                          <td style="padding:0.65rem">{{ row.subtotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.discountTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.taxTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.cashTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.nonCashTotal | money }}</td>
                          <td style="padding:0.65rem"><strong>{{ row.netTotal | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('monthly-sales') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Months" [value]="monthlySales().length + ''" />
              <sa-kpi-card label="Orders" [value]="completedOrders().length + ''" />
              <sa-kpi-card label="Discounts" [value]="totalDiscountsAmount() | money" />
              <sa-kpi-card label="Net Sales" [value]="totalSalesNet() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Month</th>
                      <th style="padding:0.65rem">Orders</th>
                      <th style="padding:0.65rem">Items Sold</th>
                      <th style="padding:0.65rem">Gross Subtotal</th>
                      <th style="padding:0.65rem">Discounts</th>
                      <th style="padding:0.65rem">Tax</th>
                      <th style="padding:0.65rem">Cash</th>
                      <th style="padding:0.65rem">Non-Cash</th>
                      <th style="padding:0.65rem">Net Sales</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (monthlySales().length === 0) {
                      <tr><td colspan="9" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
                    } @else {
                      @for (row of monthlySales(); track row.key) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem"><strong>{{ row.label }}</strong></td>
                          <td style="padding:0.65rem">{{ row.orderCount }}</td>
                          <td style="padding:0.65rem">{{ row.itemCount }}</td>
                          <td style="padding:0.65rem">{{ row.subtotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.discountTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.taxTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.cashTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.nonCashTotal | money }}</td>
                          <td style="padding:0.65rem"><strong>{{ row.netTotal | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('annual-sales') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Years" [value]="annualSales().length + ''" />
              <sa-kpi-card label="Orders" [value]="completedOrders().length + ''" />
              <sa-kpi-card label="Discounts" [value]="totalDiscountsAmount() | money" />
              <sa-kpi-card label="Net Sales" [value]="totalSalesNet() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Year</th>
                      <th style="padding:0.65rem">Orders</th>
                      <th style="padding:0.65rem">Items Sold</th>
                      <th style="padding:0.65rem">Gross Subtotal</th>
                      <th style="padding:0.65rem">Discounts</th>
                      <th style="padding:0.65rem">Tax</th>
                      <th style="padding:0.65rem">Cash</th>
                      <th style="padding:0.65rem">Non-Cash</th>
                      <th style="padding:0.65rem">Net Sales</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (annualSales().length === 0) {
                      <tr><td colspan="9" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
                    } @else {
                      @for (row of annualSales(); track row.key) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem"><strong>{{ row.label }}</strong></td>
                          <td style="padding:0.65rem">{{ row.orderCount }}</td>
                          <td style="padding:0.65rem">{{ row.itemCount }}</td>
                          <td style="padding:0.65rem">{{ row.subtotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.discountTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.taxTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.cashTotal | money }}</td>
                          <td style="padding:0.65rem">{{ row.nonCashTotal | money }}</td>
                          <td style="padding:0.65rem"><strong>{{ row.netTotal | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('by-product') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Products Sold" [value]="salesByProduct().length + ''" />
              <sa-kpi-card label="Orders" [value]="completedOrders().length + ''" />
              <sa-kpi-card label="Net Sales" [value]="totalSalesNet() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Product</th>
                      <th style="padding:0.65rem">Category</th>
                      <th style="padding:0.65rem">Unit</th>
                      <th style="padding:0.65rem">Invoices</th>
                      <th style="padding:0.65rem">Qty</th>
                      <th style="padding:0.65rem">Revenue</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (salesByProduct().length === 0) {
                      <tr><td colspan="6" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
                    } @else {
                      @for (p of salesByProduct(); track p.productId) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem;display:flex;align-items:center;gap:0.45rem">
                            <sa-product-image [mediaId]="p.imageMediaId" [name]="p.name" [size]="32" />
                            <div>
                              <strong>{{ p.name }}</strong>
                              <div style="font-size:0.75rem;color:#64748b">{{ p.sku }}</div>
                            </div>
                          </td>
                          <td style="padding:0.65rem">{{ p.categoryName }}</td>
                          <td style="padding:0.65rem">{{ p.unitName }}</td>
                          <td style="padding:0.65rem">{{ p.invoiceCount }}</td>
                          <td style="padding:0.65rem">{{ p.qtySold }}</td>
                          <td style="padding:0.65rem"><strong>{{ p.revenue | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('by-category') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Categories" [value]="salesByCategory().length + ''" />
              <sa-kpi-card label="Orders" [value]="completedOrders().length + ''" />
              <sa-kpi-card label="Net Sales" [value]="totalSalesNet() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Category</th>
                      <th style="padding:0.65rem">Products</th>
                      <th style="padding:0.65rem">Invoices</th>
                      <th style="padding:0.65rem">Qty</th>
                      <th style="padding:0.65rem">Share</th>
                      <th style="padding:0.65rem">Revenue</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (salesByCategory().length === 0) {
                      <tr><td colspan="6" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
                    } @else {
                      @for (c of salesByCategory(); track c.categoryId) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem"><strong>{{ c.name }}</strong></td>
                          <td style="padding:0.65rem">{{ c.productCount }}</td>
                          <td style="padding:0.65rem">{{ c.invoiceCount }}</td>
                          <td style="padding:0.65rem">{{ c.qtySold }}</td>
                          <td style="padding:0.65rem">{{ sharePercent(c.revenue) }}%</td>
                          <td style="padding:0.65rem"><strong>{{ c.revenue | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('by-cashier') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Cashiers" [value]="salesByCashier().length + ''" />
              <sa-kpi-card label="Orders" [value]="completedOrders().length + ''" />
              <sa-kpi-card label="Net Sales" [value]="totalSalesNet() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Cashier</th>
                      <th style="padding:0.65rem">Orders</th>
                      <th style="padding:0.65rem">Items</th>
                      <th style="padding:0.65rem">Cash</th>
                      <th style="padding:0.65rem">Non-Cash</th>
                      <th style="padding:0.65rem">Total</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (salesByCashier().length === 0) {
                      <tr><td colspan="6" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
                    } @else {
                      @for (r of salesByCashier(); track r.key) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem"><strong>{{ r.label }}</strong></td>
                          <td style="padding:0.65rem">{{ r.orderCount }}</td>
                          <td style="padding:0.65rem">{{ r.itemCount }}</td>
                          <td style="padding:0.65rem">{{ r.cashTotal | money }}</td>
                          <td style="padding:0.65rem">{{ r.nonCashTotal | money }}</td>
                          <td style="padding:0.65rem"><strong>{{ r.netTotal | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('by-branch') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Branches" [value]="salesByBranch().length + ''" />
              <sa-kpi-card label="Orders" [value]="completedOrders().length + ''" />
              <sa-kpi-card label="Net Sales" [value]="totalSalesNet() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Branch</th>
                      <th style="padding:0.65rem">Orders</th>
                      <th style="padding:0.65rem">Items</th>
                      <th style="padding:0.65rem">Discounts</th>
                      <th style="padding:0.65rem">Total</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (salesByBranch().length === 0) {
                      <tr><td colspan="5" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
                    } @else {
                      @for (r of salesByBranch(); track r.key) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem"><strong>{{ r.label }}</strong></td>
                          <td style="padding:0.65rem">{{ r.orderCount }}</td>
                          <td style="padding:0.65rem">{{ r.itemCount }}</td>
                          <td style="padding:0.65rem">{{ r.discountTotal | money }}</td>
                          <td style="padding:0.65rem"><strong>{{ r.netTotal | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('by-payment-method') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Methods" [value]="salesByPaymentMethod().length + ''" />
              <sa-kpi-card label="Orders" [value]="completedOrders().length + ''" />
              <sa-kpi-card label="Net Sales" [value]="totalSalesNet() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Method</th>
                      <th style="padding:0.65rem">Orders</th>
                      <th style="padding:0.65rem">Items</th>
                      <th style="padding:0.65rem">Share</th>
                      <th style="padding:0.65rem">Total</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (salesByPaymentMethod().length === 0) {
                      <tr><td colspan="5" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
                    } @else {
                      @for (r of salesByPaymentMethod(); track r.key) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem"><strong>{{ r.label }}</strong></td>
                          <td style="padding:0.65rem">{{ r.orderCount }}</td>
                          <td style="padding:0.65rem">{{ r.itemCount }}</td>
                          <td style="padding:0.65rem">{{ sharePercent(r.netTotal) }}%</td>
                          <td style="padding:0.65rem"><strong>{{ r.netTotal | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('by-customer') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Customers" [value]="salesByCustomer().length + ''" />
              <sa-kpi-card label="Orders" [value]="completedOrders().length + ''" />
              <sa-kpi-card label="Net Sales" [value]="totalSalesNet() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Customer</th>
                      <th style="padding:0.65rem">Orders</th>
                      <th style="padding:0.65rem">Items</th>
                      <th style="padding:0.65rem">Discounts</th>
                      <th style="padding:0.65rem">Total</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (salesByCustomer().length === 0) {
                      <tr><td colspan="5" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
                    } @else {
                      @for (r of salesByCustomer(); track r.key) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem">
                            <strong>{{ r.label }}</strong>
                            @if (r.extra) {
                              <div style="font-size:0.75rem;color:#64748b">{{ r.extra }}</div>
                            }
                          </td>
                          <td style="padding:0.65rem">{{ r.orderCount }}</td>
                          <td style="padding:0.65rem">{{ r.itemCount }}</td>
                          <td style="padding:0.65rem">{{ r.discountTotal | money }}</td>
                          <td style="padding:0.65rem"><strong>{{ r.netTotal | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('discounts') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Discounted Orders" [value]="discountedOrders().length + ''" />
              <sa-kpi-card label="Total Discounts" [value]="totalDiscountsAmount() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Invoice #</th>
                      <th style="padding:0.65rem">Date &amp; Time</th>
                      <th style="padding:0.65rem">Cashier</th>
                      <th style="padding:0.65rem">Branch</th>
                      <th style="padding:0.65rem">Subtotal</th>
                      <th style="padding:0.65rem">Line Discount</th>
                      <th style="padding:0.65rem">Order Discount</th>
                      <th style="padding:0.65rem">Total Discount</th>
                      <th style="padding:0.65rem">Final Total</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (discountedOrders().length === 0) {
                      <tr><td colspan="9" style="padding:1rem;text-align:center;color:#64748b">No discounted transactions in this period.</td></tr>
                    } @else {
                      @for (o of discountedOrders(); track o.id) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem"><strong>{{ o.saleNumber }}</strong></td>
                          <td style="padding:0.65rem">{{ o.createdAt | utcDate }}</td>
                          <td style="padding:0.65rem">{{ o.cashierUserId || '-' }}</td>
                          <td style="padding:0.65rem">{{ branchName(o.branchId) }}</td>
                          <td style="padding:0.65rem">{{ o.subtotalAmount | money }}</td>
                          <td style="padding:0.65rem">{{ (o.lineDiscountTotal ?? 0) | money }}</td>
                          <td style="padding:0.65rem">{{ (o.orderDiscountAmount ?? 0) | money }}</td>
                          <td style="padding:0.65rem;color:#b45309"><strong>{{ orderDiscountTotal(o) | money }}</strong></td>
                          <td style="padding:0.65rem"><strong>{{ o.totalAmount | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('refunds') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Refunds / Returns" [value]="filteredReturns().length + ''" />
              <sa-kpi-card label="Total Refunded" [value]="totalRefundsAmount() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Return #</th>
                      <th style="padding:0.65rem">Invoice #</th>
                      <th style="padding:0.65rem">Date &amp; Time</th>
                      <th style="padding:0.65rem">Reason</th>
                      <th style="padding:0.65rem">Refund Total</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (filteredReturns().length === 0) {
                      <tr><td colspan="5" style="padding:1rem;text-align:center;color:#64748b">No refunds/returns recorded in this period.</td></tr>
                    } @else {
                      @for (ret of filteredReturns(); track ret.id) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem"><strong>{{ ret.returnNumber }}</strong></td>
                          <td style="padding:0.65rem">{{ orderSaleNumber(ret.saleOrderId) }}</td>
                          <td style="padding:0.65rem">{{ ret.confirmedAt | utcDate }}</td>
                          <td style="padding:0.65rem">{{ ret.reason || '-' }}</td>
                          <td style="padding:0.65rem;color:#dc2626"><strong>{{ ret.refundTotal | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('cancelled') {
            <div class="sa-grid-kpi">
              <sa-kpi-card label="Cancelled Orders" [value]="cancelledOrders().length + ''" />
              <sa-kpi-card label="Total Cancelled" [value]="totalCancelledAmount() | money" [accent]="true" />
            </div>
            <div class="sa-card">
              <div style="overflow-x:auto">
                <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
                  <thead>
                    <tr style="background:#f8fafc;color:#475569;text-align:left">
                      <th style="padding:0.65rem">Invoice #</th>
                      <th style="padding:0.65rem">Date &amp; Time</th>
                      <th style="padding:0.65rem">Cashier</th>
                      <th style="padding:0.65rem">Method</th>
                      <th style="padding:0.65rem">Amount</th>
                    </tr>
                  </thead>
                  <tbody>
                    @if (cancelledOrders().length === 0) {
                      <tr><td colspan="5" style="padding:1rem;text-align:center;color:#64748b">No cancelled transactions in this period.</td></tr>
                    } @else {
                      @for (c of cancelledOrders(); track c.id) {
                        <tr style="border-top:1px solid #f1f5f9">
                          <td style="padding:0.65rem"><strong>{{ c.saleNumber }}</strong></td>
                          <td style="padding:0.65rem">{{ c.createdAt | utcDate }}</td>
                          <td style="padding:0.65rem">{{ c.cashierUserId || '-' }}</td>
                          <td style="padding:0.65rem">{{ c.paymentMethod }}</td>
                          <td style="padding:0.65rem;color:#dc2626"><strong>{{ c.totalAmount | money }}</strong></td>
                        </tr>
                      }
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }

          @case ('profit-loss') {
            @if (profit(); as p) {
              <div class="sa-grid-kpi">
                <sa-kpi-card [label]="'owner.revenue' | t" [value]="p.grossRevenue | money" [accent]="true" />
                <sa-kpi-card label="COGS" [value]="p.cogsTotal | money" />
                <sa-kpi-card [label]="'owner.profit' | t" [value]="p.grossProfit | money" />
                <sa-kpi-card label="Margin %" [value]="p.grossMarginPercent + '%'" />
                <sa-kpi-card label="Purchase Cost" [value]="p.totalPurchaseCost | money" />
              </div>
            } @else {
              <div class="sa-card" style="padding:1rem;color:#64748b">Loading profit &amp; loss summary...</div>
            }
          }

          @case ('daily-closing') {
            @if (dailyClosing(); as dc) {
              <div class="sa-grid-kpi">
                <sa-kpi-card label="Sales Count" [value]="dc.saleCount + ''" />
                <sa-kpi-card label="Gross Revenue" [value]="dc.grossRevenue | money" [accent]="true" />
                <sa-kpi-card label="Gross Profit" [value]="dc.grossProfit | money" />
              </div>
              <div class="sa-card">
                <h3 style="margin-top:0">Payment Breakdown ({{ dc.reportDate }})</h3>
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
                          <td colspan="5" style="padding:1rem;text-align:center;color:#64748b">
                            No payment activity recorded for {{ dc.reportDate }}.
                          </td>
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
            } @else {
              <div class="sa-card" style="padding:1rem;color:#64748b">Loading daily closing summary...</div>
            }
          }

          @case ('purchases') {
            <div class="sa-card">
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
                      <tr><td colspan="4" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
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
          }

          @case ('stock-valuation') {
            <div class="sa-card">
              <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:0.75rem">
                <h3 style="margin:0">Current Inventory Valuation</h3>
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
                      <tr><td colspan="6" style="padding:1rem;text-align:center;color:#64748b">{{ 'common.empty' | t }}</td></tr>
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
          }
        }
      } @else {
        <div class="sa-card">
          <h3 style="margin-top:0">Report Not Found</h3>
          <p style="color:#64748b">The requested report does not exist.</p>
          <a routerLink="/reports" class="sa-btn sa-btn-primary" style="text-decoration:none">← Back to All Reports</a>
        </div>
      }
    </div>
  `,
})
export class ReportDetailPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly reportGroups = REPORT_GROUPS;
  readonly reportDefs = REPORT_DEFINITIONS;
  readonly reportKey = signal<ReportKey | null>(null);
  readonly reportDef = computed(() => findReport(this.reportKey()));
  readonly isStockReport = computed(() => this.reportKey() === 'stock-valuation');
  readonly isDailyClosing = computed(() => this.reportKey() === 'daily-closing');

  readonly profit = signal<ProfitReport | null>(null);
  readonly dailyClosing = signal<DailyClosingReportDto | null>(null);
  readonly purchaseRows = signal<PurchaseReportRowDto[]>([]);
  readonly stockRows = signal<StockSnapshotDto[]>([]);
  readonly orders = signal<SaleOrderDto[]>([]);
  readonly returns = signal<SalesReturnDto[]>([]);
  readonly branches = signal<BranchDto[]>([]);
  readonly products = signal<ProductDto[]>([]);
  readonly categories = signal<CategoryDto[]>([]);
  readonly units = signal<UnitDto[]>([]);
  readonly customers = signal<CustomerDto[]>([]);
  readonly generatedAt = signal(formatDateTime(new Date()));

  preset: 'TODAY' | '7D' | '30D' | 'YEAR' | 'ALL' | 'CUSTOM' = '30D';
  branchId = '';
  fromDate = this.isoDaysAgo(30);
  toDate = this.isoDaysAgo(0);
  lowStockOnly = false;

  readonly productMap = computed(() => {
    const map = new Map<string, ProductDto>();
    for (const p of this.products()) map.set(p.id, p);
    return map;
  });

  readonly categoryMap = computed(() => {
    const map = new Map<string, CategoryDto>();
    for (const c of this.categories()) map.set(c.id, c);
    return map;
  });

  readonly unitMap = computed(() => {
    const map = new Map<string, UnitDto>();
    for (const u of this.units()) map.set(u.id, u);
    return map;
  });

  readonly customerMap = computed(() => {
    const map = new Map<string, CustomerDto>();
    for (const c of this.customers()) map.set(c.id, c);
    return map;
  });

  readonly orderNumberMap = computed(() => {
    const map = new Map<string, string>();
    for (const o of this.orders()) map.set(o.id, o.saleNumber);
    return map;
  });

  readonly filteredOrders = computed(() =>
    this.orders().filter((o) => {
      if (this.branchId && o.branchId !== this.branchId) return false;
      return this.inDateRange(o.completedAt || o.createdAt);
    }),
  );

  readonly completedOrders = computed(() =>
    this.filteredOrders().filter((o) => o.status !== 'CANCELLED'),
  );

  readonly cancelledOrders = computed(() =>
    this.filteredOrders().filter((o) => o.status === 'CANCELLED'),
  );

  readonly discountedOrders = computed(() =>
    this.completedOrders().filter((o) => this.orderDiscountTotal(o) > 0),
  );

  readonly filteredReturns = computed(() =>
    this.returns().filter((r) => {
      if (this.branchId && r.branchId !== this.branchId) return false;
      return this.inDateRange(r.confirmedAt);
    }),
  );

  readonly totalSalesNet = computed(() =>
    this.completedOrders().reduce((s, o) => s + Number(o.totalAmount ?? 0), 0),
  );
  readonly totalDiscountsAmount = computed(() =>
    this.discountedOrders().reduce((s, o) => s + this.orderDiscountTotal(o), 0),
  );
  readonly totalRefundsAmount = computed(() =>
    this.filteredReturns().reduce((s, r) => s + Number(r.refundTotal ?? 0), 0),
  );
  readonly totalCancelledAmount = computed(() =>
    this.cancelledOrders().reduce((s, o) => s + Number(o.totalAmount ?? 0), 0),
  );

  readonly dailySales = computed(() =>
    this.aggregateOrders(
      this.completedOrders(),
      (o) => this.toLocalDateStr(o.completedAt || o.createdAt),
      (key) => key,
    ).sort((a, b) => b.key.localeCompare(a.key)),
  );

  readonly weeklySales = computed(() =>
    this.aggregateOrders(
      this.completedOrders(),
      (o) => this.isoWeekKey(o.completedAt || o.createdAt),
      (key) => key,
    ).sort((a, b) => b.key.localeCompare(a.key)),
  );

  readonly monthlySales = computed(() =>
    this.aggregateOrders(
      this.completedOrders(),
      (o) => this.toLocalDateStr(o.completedAt || o.createdAt).slice(0, 7),
      (key) => key,
    ).sort((a, b) => b.key.localeCompare(a.key)),
  );

  readonly annualSales = computed(() =>
    this.aggregateOrders(
      this.completedOrders(),
      (o) => this.toLocalDateStr(o.completedAt || o.createdAt).slice(0, 4),
      (key) => key,
    ).sort((a, b) => b.key.localeCompare(a.key)),
  );

  readonly salesByCashier = computed(() =>
    this.aggregateOrders(
      this.completedOrders(),
      (o) => o.cashierUserId || 'unknown',
      (k) => (k === 'unknown' ? 'Unassigned Cashier' : k),
    ).sort((a, b) => b.netTotal - a.netTotal),
  );

  readonly salesByBranch = computed(() =>
    this.aggregateOrders(
      this.completedOrders(),
      (o) => o.branchId,
      (id) => this.branchName(id),
    ).sort((a, b) => b.netTotal - a.netTotal),
  );

  readonly salesByPaymentMethod = computed(() =>
    this.aggregateOrders(
      this.completedOrders(),
      (o) => o.paymentMethod || 'OTHER',
      (m) => m,
    ).sort((a, b) => b.netTotal - a.netTotal),
  );

  readonly salesByCustomer = computed(() =>
    this.aggregateOrders(
      this.completedOrders(),
      (o) => o.customerId || 'walk-in',
      (id) => {
        if (id === 'walk-in') return 'Walk-in Customer';
        return this.customerMap().get(id)?.name ?? id.slice(0, 8);
      },
      (id) => {
        if (id === 'walk-in') return undefined;
        return this.customerMap().get(id)?.phone;
      },
    ).sort((a, b) => b.netTotal - a.netTotal),
  );

  readonly salesByProduct = computed<ProductBreakdownRow[]>(() => {
    const agg = new Map<string, ProductBreakdownRow & { orderIds: Set<string> }>();
    for (const order of this.completedOrders()) {
      for (const line of order.lines) {
        const prod = this.productMap().get(line.productId);
        const cat = prod?.categoryId ? this.categoryMap().get(prod.categoryId)?.name ?? '-' : '-';
        const unit = prod?.unitId ? this.unitMap().get(prod.unitId)?.nameEn ?? '-' : '-';
        const existing = agg.get(line.productId);
        if (existing) {
          existing.qtySold += Number(line.qty);
          existing.revenue += Number(line.lineTotal);
          existing.orderIds.add(order.id);
          existing.invoiceCount = existing.orderIds.size;
        } else {
          agg.set(line.productId, {
            productId: line.productId,
            sku: prod?.sku ?? line.productId.slice(0, 8),
            name: line.productName || prod?.name || line.productId,
            imageMediaId: prod?.imageMediaId,
            categoryName: cat,
            unitName: unit,
            invoiceCount: 1,
            qtySold: Number(line.qty),
            revenue: Number(line.lineTotal),
            orderIds: new Set([order.id]),
          });
        }
      }
    }
    return Array.from(agg.values())
      .map(({ orderIds: _, ...rest }) => rest)
      .sort((a, b) => b.revenue - a.revenue);
  });

  readonly salesByCategory = computed<CategoryBreakdownRow[]>(() => {
    const agg = new Map<string, CategoryBreakdownRow & { productIds: Set<string>; orderIds: Set<string> }>();
    for (const order of this.completedOrders()) {
      for (const line of order.lines) {
        const prod = this.productMap().get(line.productId);
        const catId = prod?.categoryId || 'uncategorized';
        const catName =
          catId === 'uncategorized' ? 'Uncategorized' : this.categoryMap().get(catId)?.name ?? 'Uncategorized';
        const existing = agg.get(catId);
        if (existing) {
          existing.qtySold += Number(line.qty);
          existing.revenue += Number(line.lineTotal);
          existing.productIds.add(line.productId);
          existing.orderIds.add(order.id);
          existing.productCount = existing.productIds.size;
          existing.invoiceCount = existing.orderIds.size;
        } else {
          agg.set(catId, {
            categoryId: catId,
            name: catName,
            productCount: 1,
            invoiceCount: 1,
            qtySold: Number(line.qty),
            revenue: Number(line.lineTotal),
            productIds: new Set([line.productId]),
            orderIds: new Set([order.id]),
          });
        }
      }
    }
    return Array.from(agg.values())
      .map(({ productIds: _p, orderIds: _o, ...rest }) => rest)
      .sort((a, b) => b.revenue - a.revenue);
  });

  ngOnInit(): void {
    this.api.listBranches().subscribe({ next: (b) => this.branches.set(b), error: () => {} });
    this.api.listProducts({ page: 0, size: 200 }).subscribe({ next: (r) => this.products.set(r.content), error: () => {} });
    this.api.listCategories().subscribe({ next: (r) => this.categories.set(r.content), error: () => {} });
    this.api.listUnits(false).subscribe({ next: (u) => this.units.set(u), error: () => {} });
    this.api.listCustomers({ size: 100 }).subscribe({ next: (r) => this.customers.set(r.content), error: () => {} });

    this.route.paramMap.subscribe((params) => {
      const key = params.get('reportKey');
      const def = findReport(key);
      this.reportKey.set(def ? def.key : null);
      if (def) {
        this.loadAll();
      }
    });
  }

  switchReport(key: string): void {
    if (findReport(key)) {
      void this.router.navigate(['/reports', key]);
    }
  }

  applyPreset(value: 'TODAY' | '7D' | '30D' | 'YEAR' | 'ALL' | 'CUSTOM'): void {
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
    } else if (value === 'YEAR') {
      this.fromDate = `${new Date().getFullYear()}-01-01`;
      this.toDate = this.isoDaysAgo(0);
    } else if (value === 'ALL') {
      this.fromDate = '2020-01-01';
      this.toDate = this.isoDaysAgo(0);
    }
    if (value !== 'CUSTOM') {
      this.onFilterChange();
    }
  }

  onManualDate(): void {
    this.preset = 'CUSTOM';
    this.onFilterChange();
  }

  onFilterChange(): void {
    this.loadFinancials();
  }

  loadAll(): void {
    const key = this.reportKey();
    if (!key) return;
    this.generatedAt.set(formatDateTime(new Date()));
    if (key === 'profit-loss' || key === 'daily-closing' || key === 'purchases' || key === 'stock-valuation') {
      this.loadFinancials();
      return;
    }
    this.loadAllOrders(0, []);
    if (key === 'refunds') {
      this.loadAllReturns(0, []);
    }
  }

  private loadFinancials(): void {
    const key = this.reportKey();
    const branch = this.branchId || undefined;
    if (key === 'profit-loss') {
      this.api.getProfitReport(this.fromDate, this.toDate, branch).subscribe({
        next: (r) => this.profit.set(r),
        error: () => {},
      });
    } else if (key === 'daily-closing') {
      this.api.getDailyClosingReport(this.toDate).subscribe({
        next: (d) => this.dailyClosing.set(d),
        error: () => {},
      });
    } else if (key === 'purchases') {
      this.api.getPurchasesReport(this.fromDate, this.toDate, branch).subscribe({
        next: (rows) => this.purchaseRows.set(rows),
        error: () => {},
      });
    } else if (key === 'stock-valuation') {
      this.loadStock();
    }
  }

  private loadAllOrders(page: number, acc: SaleOrderDto[]): void {
    this.api.listSaleOrders({ page, size: 100 }).subscribe({
      next: (res) => {
        const combined = [...acc, ...res.content];
        if (page + 1 < res.totalPages && page < 10) {
          this.loadAllOrders(page + 1, combined);
        } else {
          this.orders.set(combined);
        }
      },
      error: () => {},
    });
  }

  private loadAllReturns(page: number, acc: SalesReturnDto[]): void {
    this.api.listSalesReturns({ page, size: 100 }).subscribe({
      next: (res) => {
        const combined = [...acc, ...res.content];
        if (page + 1 < res.totalPages && page < 10) {
          this.loadAllReturns(page + 1, combined);
        } else {
          this.returns.set(combined);
        }
      },
      error: () => {},
    });
  }

  loadStock(): void {
    this.api.getStockReport(this.lowStockOnly).subscribe({
      next: (rows) => this.stockRows.set(rows),
      error: () => {},
    });
  }

  orderDiscountTotal(o: SaleOrderDto): number {
    const lineDisc = Number(o.lineDiscountTotal ?? 0);
    const orderDisc = Number(o.orderDiscountAmount ?? 0);
    const direct = Number(o.discountTotal ?? 0);
    return Math.max(direct, Number((lineDisc + orderDisc).toFixed(2)));
  }

  sharePercent(amount: number): string {
    const total = this.totalSalesNet();
    if (total <= 0) return '0.0';
    return ((amount / total) * 100).toFixed(1);
  }

  branchName(id: string): string {
    return this.branches().find((b) => b.id === id)?.name ?? id.slice(0, 8);
  }

  orderSaleNumber(saleOrderId: string): string {
    return this.orderNumberMap().get(saleOrderId) ?? saleOrderId.slice(0, 8);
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
          a.download = `${this.reportKey() ?? 'sales-report'}-${this.fromDate}-to-${this.toDate}.csv`;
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

  private aggregateOrders(
    orders: SaleOrderDto[],
    keyFn: (o: SaleOrderDto) => string,
    labelFn: (key: string) => string,
    extraFn?: (key: string) => string | undefined,
  ): SalesBucketRow[] {
    const map = new Map<string, SalesBucketRow>();
    for (const o of orders) {
      const key = keyFn(o);
      const itemQty = o.lines.reduce((sum, l) => sum + Number(l.qty ?? 0), 0);
      const disc = this.orderDiscountTotal(o);
      const total = Number(o.totalAmount ?? 0);
      const isCash = o.paymentMethod === 'CASH';
      const cur = map.get(key);
      if (cur) {
        cur.orderCount += 1;
        cur.itemCount += itemQty;
        cur.subtotal += Number(o.subtotalAmount ?? total);
        cur.discountTotal += disc;
        cur.taxTotal += Number(o.taxAmount ?? 0);
        cur.netTotal += total;
        cur.cashTotal += isCash ? total : 0;
        cur.nonCashTotal += isCash ? 0 : total;
      } else {
        map.set(key, {
          key,
          label: labelFn(key),
          extra: extraFn ? extraFn(key) : undefined,
          orderCount: 1,
          itemCount: itemQty,
          subtotal: Number(o.subtotalAmount ?? total),
          discountTotal: disc,
          taxTotal: Number(o.taxAmount ?? 0),
          netTotal: total,
          cashTotal: isCash ? total : 0,
          nonCashTotal: isCash ? 0 : total,
        });
      }
    }
    return Array.from(map.values());
  }

  private inDateRange(iso?: string): boolean {
    if (!iso || this.preset === 'ALL') return true;
    const dateStr = this.toLocalDateStr(iso);
    return dateStr >= this.fromDate && dateStr <= this.toDate;
  }

  private toLocalDateStr(iso?: string): string {
    const d = iso ? new Date(iso) : new Date();
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  private isoWeekKey(iso?: string): string {
    const d = iso ? new Date(iso) : new Date();
    const target = new Date(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()));
    const dayNum = target.getUTCDay() || 7;
    target.setUTCDate(target.getUTCDate() + 4 - dayNum);
    const yearStart = new Date(Date.UTC(target.getUTCFullYear(), 0, 1));
    const week = Math.ceil(((target.getTime() - yearStart.getTime()) / 86400000 + 1) / 7);
    return `${target.getUTCFullYear()}-W${String(week).padStart(2, '0')}`;
  }

  private isoDaysAgo(days: number): string {
    const d = new Date();
    d.setDate(d.getDate() - days);
    return this.toLocalDateStr(d.toISOString());
  }
}
