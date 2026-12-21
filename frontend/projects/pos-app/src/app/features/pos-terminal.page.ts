import { Component, ElementRef, HostListener, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { BranchDto, CashierShiftDto, CategoryDto, GatewayApiClient, ProductDto, SaleOrderDto, StockBalanceDto, UnitDto } from 'api-client';
import { AuthService } from 'auth';
import { I18nService, TranslatePipe } from 'i18n';
import { MoneyPipe, ProductImageComponent, ToastService, UtcDatePipe } from 'ui';

interface CartLine {
  product: ProductDto;
  qty: number;
  lineDiscount: number;
}

interface HeldCart {
  id: string;
  label: string;
  heldAt: string;
  lines: CartLine[];
  orderDiscount: number;
}

interface ClosingShiftReport {
  shiftId: string;
  seller: string;
  openedAt: string;
  closedAt: string;
  depositUsd: number;
  depositKhr: number;
  depositTotalUsd: number;
  orderCount: number;
  cashSalesUsd: number;
  nonCashSalesUsd: number;
  totalSalesUsd: number;
  expectedCashUsd: number;
  countedCashUsd: number;
  countedCashKhr: number;
  countedTotalUsd: number;
  varianceUsd: number;
}

@Component({
  selector: 'app-pos-terminal',
  standalone: true,
  imports: [FormsModule, TranslatePipe, MoneyPipe, ProductImageComponent, UtcDatePipe],
  template: `
    <div class="pos-terminal-shell">
      <div class="pos-card no-print" style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:0.75rem">
        @if (shift(); as s) {
          <div>
            <strong>Shift OPEN ({{ sellerLabel() }})</strong> | Opened: {{ s.openedAt | utcDate }} | Deposit: {{ formatShiftDeposit(s) }} | Expected: {{ i18n.formatMoney(s.expectedCash, 'USD') }} ({{ i18n.formatMoney(i18n.convertAmount(s.expectedCash, 'USD', 'KHR'), 'KHR') }})
          </div>
          <div style="display:flex;gap:0.5rem;align-items:center;flex-wrap:wrap">
            <label style="font-size:0.85rem;color:#475569">Counted USD ($):</label>
            <input type="number" min="0" step="0.01" [(ngModel)]="countedCashUsd" style="width:95px" placeholder="0" />
            <label style="font-size:0.85rem;color:#475569">Counted KHR (៛):</label>
            <input type="number" min="0" step="100" [(ngModel)]="countedCashKhr" style="width:115px" placeholder="0" />
            <small style="color:#475569">(= {{ i18n.formatMoney(combinedCountedUsd(), 'USD') }})</small>
            <button type="button" class="pos-btn pos-btn-warn" (click)="openCloseShiftConfirm()">{{ 'pos.closeShift' | t }}</button>
          </div>
        } @else {
          <div><strong>No Open Cashier Shift ({{ sellerLabel() }})</strong></div>
          <div style="display:flex;gap:0.5rem;align-items:center;flex-wrap:wrap">
            <label style="font-size:0.85rem;color:#475569">USD ($):</label>
            <input type="number" min="0" step="0.01" [(ngModel)]="openingCashUsd" style="width:95px" placeholder="50" />
            <label style="font-size:0.85rem;color:#475569">KHR (៛):</label>
            <input type="number" min="0" step="100" [(ngModel)]="openingCashKhr" style="width:115px" placeholder="0" />
            <button type="button" class="pos-btn pos-btn-primary" (click)="openShift()">{{ 'pos.openShift' | t }}</button>
          </div>
        }
      </div>

      <div class="pos-grid no-print">
        <div class="pos-card">
          <div style="display:flex;gap:0.5rem">
            <input
              #barcodeInput
              [(ngModel)]="barcodeQuery"
              (ngModelChange)="currentPage.set(0)"
              [placeholder]="'pos.scanBarcode' | t"
              (keyup.enter)="scanBarcode()"
              style="flex:1;padding:0.65rem;font-size:1rem;border:1px solid #94a3b8;border-radius:0.5rem" />
            <button type="button" class="pos-btn pos-btn-primary" (click)="scanBarcode()">Scan</button>
            <button type="button" class="pos-btn" (click)="loadCatalog()">{{ 'common.refresh' | t }}</button>
          </div>

          <div style="display:flex;gap:0.4rem;flex-wrap:wrap;align-items:center;margin-top:0.65rem">
            <button
              type="button"
              class="pos-btn"
              [class.pos-btn-primary]="selectedCategoryId() === ''"
              (click)="selectCategory('')">
              All ({{ products().length }})
            </button>
            @for (c of categories(); track c.id) {
              <button
                type="button"
                class="pos-btn"
                [class.pos-btn-primary]="selectedCategoryId() === c.id"
                (click)="selectCategory(c.id)">
                {{ c.name }}
              </button>
            }
            <span
              [style.background]="allowNegativeStock() ? '#fef3c7' : '#dcfce7'"
              [style.color]="allowNegativeStock() ? '#92400e' : '#166534'"
              style="margin-left:auto;padding:0.25rem 0.6rem;border-radius:999px;font-size:0.78rem;font-weight:700">
              {{ allowNegativeStock() ? 'Over-Stock Sale: ALLOWED' : 'Over-Stock Sale: BLOCKED' }}
            </span>
          </div>

          @if (productsLoading()) {
            <div class="pos-empty">{{ 'common.loading' | t }}</div>
          } @else if (filteredProducts().length === 0) {
            <div class="pos-empty">
              No available items match this filter.
            </div>
          } @else {
            <div class="pos-products">
              @for (p of pagedProducts(); track p.id) {
                <button type="button" class="pos-tile" (click)="addToCart(p)">
                  <div class="pos-tile-media">
                    <sa-product-image [mediaId]="p.imageMediaId" [name]="p.name" [size]="92" />
                  </div>
                  <strong>{{ p.name }}</strong>
                  <small>{{ p.sku }}@if (unitName(p.unitId); as u) { · {{ u }} }</small>
                  <small
                    [style.color]="remainingStock(p.id) <= 0 ? '#dc2626' : '#047857'"
                    style="font-weight:600">
                    {{ remainingStock(p.id) <= 0 ? 'Out of stock (' + remainingStock(p.id) + ')' : 'Stock: ' + remainingStock(p.id) }}
                  </small>
                  <span>{{ p.sellingPrice | money }}</span>
                </button>
              }
            </div>

            <div class="pos-pager">
              <span>{{ pageRangeLabel() }}</span>
              <div style="display:flex;gap:0.4rem;align-items:center">
                <button type="button" class="pos-btn" [disabled]="currentPage() <= 0" (click)="goToPage(currentPage() - 1)">
                  {{ 'common.previous' | t }}
                </button>
                <span>{{ 'common.page' | t }} {{ currentPage() + 1 }} {{ 'common.of' | t }} {{ totalPages() }}</span>
                <button type="button" class="pos-btn" [disabled]="currentPage() + 1 >= totalPages()" (click)="goToPage(currentPage() + 1)">
                  {{ 'common.next' | t }}
                </button>
              </div>
            </div>
          }
        </div>

        <div class="pos-card" style="display:flex;flex-direction:column;gap:0.75rem">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <h3 style="margin:0">{{ 'pos.cart' | t }}</h3>
            <div style="display:flex;gap:0.4rem">
              <button type="button" class="pos-btn" (click)="holdCart()" [disabled]="cart().length === 0">
                {{ 'pos.holdCart' | t }}
              </button>
              @if (heldCarts().length > 0) {
                <button type="button" class="pos-btn" (click)="resumeLatestHold()">
                  {{ 'pos.resumeCart' | t }} ({{ heldCarts().length }})
                </button>
              }
            </div>
          </div>

          @for (line of cart(); track line.product.id) {
            <div style="display:flex;justify-content:space-between;align-items:center;border-bottom:1px solid #f1f5f9;padding-bottom:0.45rem">
              <div style="display:flex;align-items:center;gap:0.5rem">
                <sa-product-image [mediaId]="line.product.imageMediaId" [name]="line.product.name" [size]="38" />
                <div>
                  <strong>{{ line.product.name }}</strong>
                  <div style="font-size:0.8rem;color:#64748b">
                    {{ line.product.sellingPrice | money }}@if (unitName(line.product.unitId); as u) { / {{ u }} } x {{ line.qty }}
                  </div>
                </div>
              </div>
              <div style="display:flex;gap:0.35rem;align-items:center">
                <button type="button" class="pos-btn" (click)="adjustQty(line.product.id, -1)">-</button>
                <span>{{ line.qty }}</span>
                <button type="button" class="pos-btn" (click)="adjustQty(line.product.id, 1)">+</button>
              </div>
            </div>
          }

          <div style="display:flex;justify-content:space-between;align-items:center">
            <label>Order Discount (USD)</label>
            <input type="number" min="0" step="0.01" [(ngModel)]="orderDiscount" style="width:110px;padding:0.35rem" />
          </div>

          <div style="background:#f8fafc;padding:0.75rem;border-radius:0.5rem">
            <div style="display:flex;justify-content:space-between;font-size:1.15rem;font-weight:700">
              <span>{{ 'common.total' | t }} (USD)</span>
              <span>{{ i18n.formatMoney(grandTotalUsd(), 'USD') }}</span>
            </div>
            <div style="display:flex;justify-content:space-between;color:#475569;font-size:0.95rem">
              <span>KHR Equivalent</span>
              <span>{{ i18n.formatMoney(i18n.convertAmount(grandTotalUsd(), 'USD', 'KHR'), 'KHR') }}</span>
            </div>
          </div>

          <button
            type="button"
            class="pos-btn pos-btn-primary"
            style="padding:0.85rem;font-size:1rem"
            [disabled]="cart().length === 0 || !shift()"
            (click)="openCheckout()">
            {{ 'pos.checkout' | t }}
          </button>
        </div>
      </div>

      @if (shiftPromptOpen() && !shift()) {
        <div class="pos-modal-backdrop no-print">
          <form class="pos-modal" (ngSubmit)="openShift()">
            <h3 style="margin-top:0">Open Cashier Shift</h3>
            <p style="margin-top:0;color:#475569">Seller: <strong>{{ sellerLabel() }}</strong></p>
            @if (branches().length > 1) {
              <div style="margin-bottom:0.75rem">
                <label style="display:block;margin-bottom:0.25rem">Branch</label>
                <select name="shiftBranchId" [(ngModel)]="branchId" (ngModelChange)="loadCurrentShift(false)" style="width:100%;padding:0.45rem">
                  @for (b of branches(); track b.id) {
                    <option [value]="b.id">{{ b.name }}</option>
                  }
                </select>
              </div>
            }
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:0.75rem;margin-bottom:0.75rem">
              <div>
                <label style="display:block;margin-bottom:0.25rem">Deposit — US Dollar ($)</label>
                <input name="promptOpeningCashUsd" type="number" min="0" step="0.01" [(ngModel)]="openingCashUsd" required style="width:100%;padding:0.45rem" />
              </div>
              <div>
                <label style="display:block;margin-bottom:0.25rem">Deposit — Khmer Riel (៛)</label>
                <input name="promptOpeningCashKhr" type="number" min="0" step="100" [(ngModel)]="openingCashKhr" required style="width:100%;padding:0.45rem" />
              </div>
            </div>
            <p style="margin:0 0 0.85rem 0;font-size:0.85rem;color:#475569">
              Total Deposit: <strong>{{ i18n.formatMoney(combinedOpeningUsd(), 'USD') }}</strong> /
              <strong>{{ i18n.formatMoney(i18n.convertAmount(combinedOpeningUsd(), 'USD', 'KHR'), 'KHR') }}</strong>
            </p>
            <div style="display:flex;justify-content:flex-end;gap:0.5rem">
              <button type="button" class="pos-btn" (click)="shiftPromptOpen.set(false)">Later</button>
              <button type="submit" class="pos-btn pos-btn-primary">Open Shift & Start Selling</button>
            </div>
          </form>
        </div>
      }

      @if (checkoutOpen()) {
        <div class="pos-modal-backdrop no-print">
          <div class="pos-modal">
            <h3>{{ 'pos.checkout' | t }}</h3>
            <div style="display:flex;gap:0.5rem;margin-bottom:0.75rem">
              <button type="button" class="pos-btn" [class.pos-btn-primary]="paymentMethod === 'CASH'" (click)="paymentMethod = 'CASH'">{{ 'pos.cash' | t }}</button>
              <button type="button" class="pos-btn" [class.pos-btn-primary]="paymentMethod === 'KHQR'" (click)="paymentMethod = 'KHQR'">{{ 'pos.khqr' | t }}</button>
              <button type="button" class="pos-btn" [class.pos-btn-primary]="paymentMethod === 'BANK_TRANSFER'" (click)="paymentMethod = 'BANK_TRANSFER'">{{ 'pos.bankTransfer' | t }}</button>
            </div>
            <p><strong>Total:</strong> {{ i18n.formatMoney(grandTotalUsd(), 'USD') }} / {{ i18n.formatMoney(i18n.convertAmount(grandTotalUsd(), 'USD', 'KHR'), 'KHR') }}</p>
            @if (paymentMethod === 'CASH') {
              <div style="margin-bottom:0.75rem">
                <div style="display:grid;grid-template-columns:1fr 1fr;gap:0.65rem;margin-bottom:0.5rem">
                  <div>
                    <label style="display:block;font-size:0.85rem;margin-bottom:0.2rem">{{ 'pos.amountTendered' | t }} (USD $)</label>
                    <input type="number" min="0" step="0.01" [(ngModel)]="amountTenderedUsd" style="width:100%;padding:0.45rem" />
                  </div>
                  <div>
                    <label style="display:block;font-size:0.85rem;margin-bottom:0.2rem">{{ 'pos.amountTendered' | t }} (KHR ៛)</label>
                    <input type="number" min="0" step="100" [(ngModel)]="amountTenderedKhr" style="width:100%;padding:0.45rem" />
                  </div>
                </div>
                <p style="margin:0">
                  <strong>{{ 'pos.changeDue' | t }}:</strong>
                  {{ i18n.formatMoney(cashChangeDueUsd(), 'USD') }} /
                  {{ i18n.formatMoney(i18n.convertAmount(cashChangeDueUsd(), 'USD', 'KHR'), 'KHR') }}
                </p>
              </div>
            }
            @if (paymentMethod === 'KHQR') {
              <p style="background:#f8fafc;padding:0.65rem;border-radius:0.5rem">KHQR QR will be generated upon submitting order and confirmed automatically/manually.</p>
            }
            <div style="display:flex;justify-content:flex-end;gap:0.5rem">
              <button type="button" class="pos-btn" [disabled]="submittingSale()" (click)="checkoutOpen.set(false)">{{ 'common.cancel' | t }}</button>
              <button type="button" class="pos-btn pos-btn-primary" [disabled]="submittingSale()" (click)="submitSale()">
                {{ submittingSale() ? 'Checking stock...' : 'Confirm Payment' }}
              </button>
            </div>
          </div>
        </div>
      }

      @if (closeShiftConfirmOpen() && shift(); as s) {
        <div class="pos-modal-backdrop no-print">
          <div class="pos-modal" style="max-width:460px">
            <h3 style="margin-top:0">Confirm Close Shift</h3>
            <p style="margin-top:0;color:#475569">
              Please confirm that the <strong>total sale</strong> and <strong>money deposit</strong> below are correct before closing this shift.
            </p>
            <div style="background:#f8fafc;border:1px solid #e2e8f0;border-radius:0.5rem;padding:0.75rem;display:flex;flex-direction:column;gap:0.45rem;font-size:0.92rem;margin-bottom:1rem">
              <div style="display:flex;justify-content:space-between">
                <span style="color:#475569">Cashier / Shift</span>
                <strong>{{ sellerLabel() }} (#{{ s.id.slice(0, 8) }})</strong>
              </div>
              <div style="display:flex;justify-content:space-between">
                <span style="color:#475569">Open Shift</span>
                <strong>{{ s.openedAt | utcDate }}</strong>
              </div>
              <hr style="border:none;border-top:1px solid #e2e8f0;margin:0.15rem 0" />
              <div style="display:flex;justify-content:space-between">
                <span style="color:#475569">Money Deposit</span>
                <strong>{{ formatShiftDeposit(s) }}</strong>
              </div>
              <div style="display:flex;justify-content:space-between">
                <span style="color:#475569">Total Sales ({{ openShiftActiveOrders().length }} orders)</span>
                <strong>{{ i18n.formatMoney(openShiftTotalSales(), 'USD') }} / {{ i18n.formatMoney(i18n.convertAmount(openShiftTotalSales(), 'USD', 'KHR'), 'KHR') }}</strong>
              </div>
              <div style="display:flex;justify-content:space-between;font-size:0.84rem;color:#64748b">
                <span>Cash Sales / Non-Cash</span>
                <span>{{ openShiftCashSales() | money }} / {{ openShiftNonCashSales() | money }}</span>
              </div>
              <div style="display:flex;justify-content:space-between">
                <span style="color:#475569">Expected Drawer</span>
                <strong>{{ i18n.formatMoney(s.expectedCash, 'USD') }} / {{ i18n.formatMoney(i18n.convertAmount(s.expectedCash, 'USD', 'KHR'), 'KHR') }}</strong>
              </div>
              <div style="display:flex;justify-content:space-between">
                <span style="color:#475569">Counted Cash</span>
                <strong>{{ i18n.formatMoney(combinedCountedUsd(), 'USD') }} ({{ i18n.formatMoney(countedCashUsd, 'USD') }} + {{ i18n.formatMoney(countedCashKhr, 'KHR') }})</strong>
              </div>
              <div style="display:flex;justify-content:space-between">
                <span style="color:#475569">Variance</span>
                <strong [style.color]="(combinedCountedUsd() - s.expectedCash) < 0 ? '#dc2626' : '#047857'">
                  {{ i18n.formatMoney(combinedCountedUsd() - s.expectedCash, 'USD') }}
                </strong>
              </div>
            </div>
            <div style="display:flex;justify-content:flex-end;gap:0.5rem">
              <button type="button" class="pos-btn" [disabled]="closingShift()" (click)="closeShiftConfirmOpen.set(false)">
                {{ 'common.cancel' | t }}
              </button>
              <button type="button" class="pos-btn pos-btn-primary" [disabled]="closingShift()" (click)="confirmCloseShift()">
                {{ closingShift() ? 'Closing...' : 'Confirm & Print Report' }}
              </button>
            </div>
          </div>
        </div>
      }

      @if (closingReport(); as rep) {
        <div class="pos-card">
          <div class="receipt-80mm">
            <h4 style="text-align:center;margin:0 0 0.5rem 0">Closing Shift Report</h4>
            <p style="margin:0 0 0.5rem 0">
              Shift: #{{ rep.shiftId.slice(0, 8) }}<br />
              Cashier: {{ rep.seller }}<br />
              Open Shift: {{ rep.openedAt | utcDate }}<br />
              Closing Date: {{ rep.closedAt | utcDate }}
            </p>
            <hr />
            <div style="display:flex;justify-content:space-between">
              <span>Deposit (USD)</span>
              <span>{{ i18n.formatMoney(rep.depositUsd, 'USD') }}</span>
            </div>
            <div style="display:flex;justify-content:space-between">
              <span>Deposit (KHR)</span>
              <span>{{ i18n.formatMoney(rep.depositKhr, 'KHR') }}</span>
            </div>
            <div style="display:flex;justify-content:space-between;font-weight:700">
              <span>Total Deposit</span>
              <span>{{ i18n.formatMoney(rep.depositTotalUsd, 'USD') }}</span>
            </div>
            <hr />
            <div style="display:flex;justify-content:space-between">
              <span>Orders</span>
              <span>{{ rep.orderCount }}</span>
            </div>
            <div style="display:flex;justify-content:space-between">
              <span>Cash Sales</span>
              <span>{{ i18n.formatMoney(rep.cashSalesUsd, 'USD') }}</span>
            </div>
            <div style="display:flex;justify-content:space-between">
              <span>Non-Cash Sales</span>
              <span>{{ i18n.formatMoney(rep.nonCashSalesUsd, 'USD') }}</span>
            </div>
            <div style="display:flex;justify-content:space-between;font-weight:700">
              <span>TOTAL SALES</span>
              <span>{{ i18n.formatMoney(rep.totalSalesUsd, 'USD') }}</span>
            </div>
            <div style="display:flex;justify-content:space-between;font-size:0.85em">
              <span>TOTAL SALES (KHR)</span>
              <span>{{ i18n.formatMoney(i18n.convertAmount(rep.totalSalesUsd, 'USD', 'KHR'), 'KHR') }}</span>
            </div>
            <hr />
            <div style="display:flex;justify-content:space-between">
              <span>Expected Drawer</span>
              <span>{{ i18n.formatMoney(rep.expectedCashUsd, 'USD') }}</span>
            </div>
            <div style="display:flex;justify-content:space-between">
              <span>Counted Cash</span>
              <span>{{ i18n.formatMoney(rep.countedTotalUsd, 'USD') }}</span>
            </div>
            <div style="display:flex;justify-content:space-between;font-weight:700">
              <span>Variance</span>
              <span>{{ i18n.formatMoney(rep.varianceUsd, 'USD') }}</span>
            </div>
          </div>
          <div class="no-print" style="display:flex;justify-content:center;gap:0.5rem;margin-top:0.5rem">
            <button type="button" class="pos-btn pos-btn-primary" (click)="printReceipt()">Print 80mm Closing Report</button>
            <button type="button" class="pos-btn" (click)="closingReport.set(null)">Dismiss</button>
          </div>
        </div>
      }

      @if (lastReceipt(); as receipt) {
        <div class="pos-card">
          <div class="receipt-80mm">
            <h4 style="text-align:center;margin:0">StoreSaaS POS Receipt</h4>
            <p>
              Invoice: {{ receipt.saleNumber }}<br />
              @if (receipt.receiptNumber) {
                Receipt: {{ receipt.receiptNumber }}<br />
              }
              Date &amp; Time: {{ (receipt.completedAt || receipt.createdAt) | utcDate }}<br />
              Method: {{ receipt.paymentMethod }}<br />
              Cashier: {{ receipt.cashierUserId || sellerLabel() }}<br />
              Status: {{ receipt.status }}
            </p>
            <hr />
            @for (line of receipt.lines; track line.productId) {
              <div style="display:flex;justify-content:space-between">
                <span>{{ line.productName || line.productId }} x{{ line.qty }}</span>
                <span>{{ line.lineTotal }}</span>
              </div>
            }
            <hr />
            <div style="display:flex;justify-content:space-between;font-weight:700">
              <span>TOTAL</span>
              <span>{{ i18n.formatMoney(receipt.totalAmount, receipt.currency) }}</span>
            </div>
          </div>
          <div class="no-print" style="text-align:center">
            <button type="button" class="pos-btn pos-btn-primary" (click)="printReceipt()">{{ 'pos.printReceipt' | t }}</button>
          </div>
        </div>
      }

      <footer class="pos-footer-bar no-print">
        @if (shift(); as s) {
          <div class="pos-footer-group">
            <div class="pos-footer-metric">
              <span class="pos-footer-label">Open Shift</span>
              <strong>#{{ s.id.slice(0, 8) }} · {{ sellerLabel() }}</strong>
            </div>
            <div class="pos-footer-metric">
              <span class="pos-footer-label">Deposit Money (USD + KHR)</span>
              <strong>{{ formatShiftDeposit(s) }}</strong>
              <small style="color:#94a3b8;font-size:0.75rem">
                Equiv: {{ i18n.formatMoney(s.openingCash, 'USD') }} / {{ i18n.formatMoney(i18n.convertAmount(s.openingCash, 'USD', 'KHR'), 'KHR') }}
              </small>
            </div>
            <div class="pos-footer-metric">
              <span class="pos-footer-label">All Sales ({{ openShiftActiveOrders().length }} orders)</span>
              <strong class="pos-footer-accent">
                {{ i18n.formatMoney(openShiftTotalSales(), 'USD') }} / {{ i18n.formatMoney(i18n.convertAmount(openShiftTotalSales(), 'USD', 'KHR'), 'KHR') }}
              </strong>
              <small style="color:#94a3b8;font-size:0.75rem">
                Cash: {{ openShiftCashSales() | money }} · Non-Cash: {{ openShiftNonCashSales() | money }}
              </small>
            </div>
            <div class="pos-footer-metric">
              <span class="pos-footer-label">Expected Drawer (Deposit + Cash)</span>
              <strong>{{ i18n.formatMoney(s.expectedCash, 'USD') }} / {{ i18n.formatMoney(i18n.convertAmount(s.expectedCash, 'USD', 'KHR'), 'KHR') }}</strong>
            </div>
            <div class="pos-footer-metric">
              <span class="pos-footer-label">Total Shift Money (Deposit + All Sales)</span>
              <strong class="pos-footer-accent">
                {{ i18n.formatMoney(s.openingCash + openShiftTotalSales(), 'USD') }} / {{ i18n.formatMoney(i18n.convertAmount(s.openingCash + openShiftTotalSales(), 'USD', 'KHR'), 'KHR') }}
              </strong>
            </div>
          </div>
        } @else {
          <div class="pos-footer-group">
            <div class="pos-footer-metric">
              <span class="pos-footer-label">Open Shift</span>
              <strong>No Open Shift</strong>
            </div>
            <div class="pos-footer-metric">
              <span class="pos-footer-label">Deposit Money (USD + KHR)</span>
              <strong>{{ i18n.formatMoney(openingCashUsd, 'USD') }} + {{ i18n.formatMoney(openingCashKhr, 'KHR') }}</strong>
            </div>
            <div class="pos-footer-metric">
              <span class="pos-footer-label">All Sales (Open Shift)</span>
              <strong>{{ i18n.formatMoney(0, 'USD') }} / {{ i18n.formatMoney(0, 'KHR') }}</strong>
            </div>
            <div class="pos-footer-metric">
              <span class="pos-footer-label">Total Shift Money</span>
              <strong>{{ i18n.formatMoney(combinedOpeningUsd(), 'USD') }} / {{ i18n.formatMoney(i18n.convertAmount(combinedOpeningUsd(), 'USD', 'KHR'), 'KHR') }}</strong>
            </div>
          </div>
        }
      </footer>
    </div>
  `,
})
export class PosTerminalPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  readonly i18n = inject(I18nService);
  readonly Math = Math;

  @ViewChild('barcodeInput') barcodeInput?: ElementRef<HTMLInputElement>;

  readonly shift = signal<CashierShiftDto | null>(null);
  readonly openShiftOrders = signal<SaleOrderDto[]>([]);
  readonly branches = signal<BranchDto[]>([]);
  readonly shiftPromptOpen = signal(false);
  readonly products = signal<ProductDto[]>([]);
  readonly productsLoading = signal(false);
  readonly categories = signal<CategoryDto[]>([]);
  readonly units = signal<UnitDto[]>([]);
  readonly stockBalances = signal<StockBalanceDto[]>([]);
  readonly allowNegativeStock = signal(false);
  readonly selectedCategoryId = signal('');
  readonly currentPage = signal(0);
  readonly pageSize = 12;
  readonly cart = signal<CartLine[]>([]);
  readonly heldCarts = signal<HeldCart[]>([]);
  readonly checkoutOpen = signal(false);
  readonly submittingSale = signal(false);
  readonly closeShiftConfirmOpen = signal(false);
  readonly closingShift = signal(false);
  readonly closingReport = signal<ClosingShiftReport | null>(null);
  readonly lastReceipt = signal<SaleOrderDto | null>(null);

  readonly sellerLabel = computed(() => this.auth.user()?.fullName || this.auth.user()?.username || 'Seller');

  barcodeQuery = '';
  openingCashUsd = 50;
  openingCashKhr = 0;
  countedCashUsd = 50;
  countedCashKhr = 0;
  orderDiscount = 0;
  paymentMethod: 'CASH' | 'KHQR' | 'BANK_TRANSFER' = 'CASH';
  amountTenderedUsd = 0;
  amountTenderedKhr = 0;
  branchId = '22222222-2222-2222-2222-222222222221';

  readonly filteredProducts = computed(() => {
    const catId = this.selectedCategoryId();
    const q = this.barcodeQuery.trim().toLowerCase();
    return this.products().filter((p) => {
      if (catId && p.categoryId !== catId) return false;
      if (!q) return true;
      return p.name.toLowerCase().includes(q) || p.sku.toLowerCase().includes(q) || (p.barcode ?? '').includes(q);
    });
  });

  readonly totalPages = computed(() => Math.max(1, Math.ceil(this.filteredProducts().length / this.pageSize)));

  readonly pagedProducts = computed(() => {
    const safePage = Math.min(this.currentPage(), this.totalPages() - 1);
    const start = Math.max(0, safePage) * this.pageSize;
    return this.filteredProducts().slice(start, start + this.pageSize);
  });

  readonly pageRangeLabel = computed(() => {
    const total = this.filteredProducts().length;
    if (total === 0) return '0 items';
    const safePage = Math.min(this.currentPage(), this.totalPages() - 1);
    const start = Math.max(0, safePage) * this.pageSize + 1;
    const end = Math.min(total, start + this.pagedProducts().length - 1);
    return `Showing ${start}-${end} of ${total} items`;
  });

  readonly grandTotalUsd = computed(() => {
    const subtotal = this.cart().reduce((sum, l) => sum + l.product.sellingPrice * l.qty - l.lineDiscount, 0);
    return Math.max(0, Number((subtotal - this.orderDiscount).toFixed(2)));
  });

  readonly openShiftActiveOrders = computed(() =>
    this.openShiftOrders().filter((o) => o.status !== 'CANCELLED'),
  );

  readonly openShiftTotalSales = computed(() =>
    this.openShiftActiveOrders().reduce((sum, o) => sum + Number(o.totalAmount), 0),
  );

  readonly openShiftCashSales = computed(() =>
    this.openShiftActiveOrders()
      .filter((o) => o.paymentMethod === 'CASH')
      .reduce((sum, o) => sum + Number(o.totalAmount), 0),
  );

  readonly openShiftNonCashSales = computed(() =>
    this.openShiftActiveOrders()
      .filter((o) => o.paymentMethod !== 'CASH')
      .reduce((sum, o) => sum + Number(o.totalAmount), 0),
  );

  ngOnInit(): void {
    this.loadCatalog();
    this.api.listBranches().subscribe({
      next: (b) => {
        this.branches.set(b);
        if (b.length) this.branchId = b[0].id;
        this.loadCurrentShift(true);
      },
      error: () => this.loadCurrentShift(true),
    });
  }

  loadCatalog(): void {
    this.productsLoading.set(true);
    this.api.listProducts({ page: 0, size: 200 }).subscribe({
      next: (p) => {
        this.products.set(p.content);
        this.productsLoading.set(false);
      },
      error: () => {
        this.productsLoading.set(false);
        this.toast.showError('Failed to load products');
      },
    });
    this.api.listCategories().subscribe({ next: (c) => this.categories.set(c.content), error: () => {} });
    this.api.listUnits(true).subscribe({ next: (u) => this.units.set(u), error: () => {} });
    this.loadStockPolicy();
  }

  loadStockPolicy(): void {
    this.api.getBusinessSettings().subscribe({
      next: (s) => this.allowNegativeStock.set(Boolean(s.allowNegativeStock)),
      error: () => {},
    });
    this.api.listStockBalances({ page: 0, size: 100 }).subscribe({
      next: (res) => this.stockBalances.set(res.content),
      error: () => {},
    });
  }

  availableStock(productId: string): number {
    return this.stockBalances()
      .filter((b) => b.productId === productId)
      .reduce((sum, b) => sum + Number(b.available ?? 0), 0);
  }

  reservedInCart(productId: string): number {
    const activeQty = this.cart()
      .filter((l) => l.product.id === productId)
      .reduce((sum, l) => sum + Number(l.qty ?? 0), 0);
    const heldQty = this.heldCarts().reduce(
      (sum, h) =>
        sum +
        h.lines
          .filter((l) => l.product.id === productId)
          .reduce((ls, l) => ls + Number(l.qty ?? 0), 0),
      0,
    );
    return activeQty + heldQty;
  }

  remainingStock(productId: string): number {
    return this.availableStock(productId) - this.reservedInCart(productId);
  }

  unitName(unitId?: string): string {
    if (!unitId) return '';
    return this.units().find((u) => u.id === unitId)?.nameEn ?? '';
  }

  selectCategory(categoryId: string): void {
    this.selectedCategoryId.set(categoryId);
    this.currentPage.set(0);
  }

  goToPage(page: number): void {
    const bounded = Math.max(0, Math.min(page, this.totalPages() - 1));
    this.currentPage.set(bounded);
  }

  loadCurrentShift(promptIfClosed = false): void {
    this.api.getCurrentShift(this.branchId).subscribe({
      next: (s) => {
        this.shift.set(s);
        if (s) {
          this.countedCashUsd = s.openingCashUsd ?? s.openingCash;
          this.countedCashKhr = s.openingCashKhr ?? 0;
          this.loadOpenShiftSales(s.id);
        } else {
          this.openShiftOrders.set([]);
          if (promptIfClosed) {
            this.shiftPromptOpen.set(true);
          }
        }
      },
      error: () => {},
    });
  }

  private loadOpenShiftSales(shiftId: string, page = 0, acc: SaleOrderDto[] = []): void {
    this.api.listSaleOrders({ shiftId, page, size: 100 }).subscribe({
      next: (res) => {
        const combined = [...acc, ...res.content];
        if (page + 1 < res.totalPages) {
          this.loadOpenShiftSales(shiftId, page + 1, combined);
        } else if (this.shift()?.id === shiftId) {
          this.openShiftOrders.set(combined);
        }
      },
      error: () => {},
    });
  }

  @HostListener('window:keydown', ['$event'])
  onKeyDown(ev: KeyboardEvent): void {
    if (ev.key === 'F2') {
      ev.preventDefault();
      this.barcodeInput?.nativeElement.focus();
    } else if (ev.key === 'F6' && this.cart().length > 0) {
      ev.preventDefault();
      this.holdCart();
    } else if (ev.key === 'F9' && this.cart().length > 0 && this.shift()) {
      ev.preventDefault();
      this.openCheckout();
    }
  }

  combineUsdKhr(usd: number, khr: number): number {
    const rate = this.i18n.exchangeRateKhr() || 4050;
    return Number((Number(usd || 0) + Number(khr || 0) / rate).toFixed(2));
  }

  combinedOpeningUsd(): number {
    return this.combineUsdKhr(this.openingCashUsd, this.openingCashKhr);
  }

  combinedCountedUsd(): number {
    return this.combineUsdKhr(this.countedCashUsd, this.countedCashKhr);
  }

  cashChangeDueUsd(): number {
    return Math.max(0, Number((this.combineUsdKhr(this.amountTenderedUsd, this.amountTenderedKhr) - this.grandTotalUsd()).toFixed(2)));
  }

  formatShiftDeposit(shift: CashierShiftDto): string {
    const usd = shift.openingCashUsd ?? shift.openingCash;
    const khr = shift.openingCashKhr ?? 0;
    return `${this.i18n.formatMoney(usd, 'USD')} + ${this.i18n.formatMoney(khr, 'KHR')}`;
  }

  openShift(): void {
    const rate = this.i18n.exchangeRateKhr() || 4050;
    this.api
      .openShift(
        this.branchId,
        Number(this.openingCashUsd || 0),
        'USD',
        Number(this.openingCashKhr || 0),
        rate,
      )
      .subscribe({
        next: (s) => {
          this.shift.set(s);
          this.countedCashUsd = s.openingCashUsd ?? s.openingCash;
          this.countedCashKhr = s.openingCashKhr ?? 0;
          this.openShiftOrders.set([]);
          this.loadOpenShiftSales(s.id);
          this.shiftPromptOpen.set(false);
          this.toast.showSuccess('Shift opened');
          setTimeout(() => this.barcodeInput?.nativeElement.focus(), 50);
        },
        error: () => this.toast.showError('Could not open shift'),
      });
  }

  openCloseShiftConfirm(): void {
    if (!this.shift()) return;
    this.closeShiftConfirmOpen.set(true);
  }

  confirmCloseShift(): void {
    const active = this.shift();
    if (!active || this.closingShift()) return;
    const countedTotalUsd = this.combinedCountedUsd();
    const countedUsdSnapshot = Number(this.countedCashUsd || 0);
    const countedKhrSnapshot = Number(this.countedCashKhr || 0);
    const orderCount = this.openShiftActiveOrders().length;
    const cashSalesUsd = this.openShiftCashSales();
    const nonCashSalesUsd = this.openShiftNonCashSales();
    const totalSalesUsd = this.openShiftTotalSales();
    const depositUsd = Number(active.openingCashUsd ?? active.openingCash ?? 0);
    const depositKhr = Number(active.openingCashKhr ?? 0);
    const depositTotalUsd = Number(active.openingCash ?? 0);
    const expectedCashUsd = Number(active.expectedCash ?? 0);
    const seller = this.sellerLabel();

    this.closingShift.set(true);
    this.api.closeShift(active.id, countedTotalUsd).subscribe({
      next: (s) => {
        this.closingShift.set(false);
        this.closeShiftConfirmOpen.set(false);
        this.lastReceipt.set(null);
        const varianceUsd = Number(s.variance ?? s.varianceAmount ?? (countedTotalUsd - expectedCashUsd));
        this.closingReport.set({
          shiftId: active.id,
          seller,
          openedAt: active.openedAt,
          closedAt: s.closedAt || new Date().toISOString(),
          depositUsd,
          depositKhr,
          depositTotalUsd,
          orderCount,
          cashSalesUsd,
          nonCashSalesUsd,
          totalSalesUsd,
          expectedCashUsd,
          countedCashUsd: countedUsdSnapshot,
          countedCashKhr: countedKhrSnapshot,
          countedTotalUsd,
          varianceUsd,
        });
        this.shift.set(null);
        this.openShiftOrders.set([]);
        this.toast.showInfo(`Shift closed. Variance: ${this.i18n.formatMoney(varianceUsd, 'USD')}`);
        setTimeout(() => this.printReceipt(), 180);
      },
      error: () => {
        this.closingShift.set(false);
        this.toast.showError('Could not close shift');
      },
    });
  }

  scanBarcode(): void {
    const code = this.barcodeQuery.trim();
    if (!code) return;
    const localMatch = this.products().find((p) => p.barcode === code || p.sku.toLowerCase() === code.toLowerCase());
    if (localMatch) {
      this.addToCart(localMatch);
      this.barcodeQuery = '';
      return;
    }
    this.api.lookupByBarcode(code).subscribe({
      next: (p) => {
        this.addToCart(p);
        this.barcodeQuery = '';
      },
      error: () => this.toast.showWarning(`Barcode not found: ${code}`),
    });
  }

  addToCart(product: ProductDto): void {
    if (!this.shift()) {
      this.toast.showWarning('Please open a cashier shift before selling items.');
      this.shiftPromptOpen.set(true);
      return;
    }
    const existing = this.cart().find((l) => l.product.id === product.id);
    const nextQty = (existing?.qty ?? 0) + 1;
    if (!this.allowNegativeStock()) {
      const stock = this.availableStock(product.id);
      if (nextQty > stock) {
        this.toast.showWarning(`Cannot sell over stock for ${product.name}. Available: ${stock}`);
        return;
      }
    }
    this.cart.update((lines) => {
      if (existing) {
        return lines.map((l) => (l.product.id === product.id ? { ...l, qty: l.qty + 1 } : l));
      }
      return [...lines, { product, qty: 1, lineDiscount: 0 }];
    });
  }

  adjustQty(productId: string, delta: number): void {
    if (delta > 0 && !this.allowNegativeStock()) {
      const line = this.cart().find((l) => l.product.id === productId);
      const stock = this.availableStock(productId);
      if (line && line.qty + delta > stock) {
        this.toast.showWarning(`Cannot sell over stock for ${line.product.name}. Available: ${stock}`);
        return;
      }
    }
    this.cart.update((lines) =>
      lines
        .map((l) => (l.product.id === productId ? { ...l, qty: l.qty + delta } : l))
        .filter((l) => l.qty > 0),
    );
  }

  holdCart(): void {
    const snapshot: HeldCart = {
      id: `${Date.now()}`,
      label: `Hold #${this.heldCarts().length + 1}`,
      heldAt: new Date().toISOString(),
      lines: this.cart(),
      orderDiscount: this.orderDiscount,
    };
    this.heldCarts.update((h) => [snapshot, ...h]);
    this.cart.set([]);
    this.orderDiscount = 0;
    this.toast.showInfo('Cart held');
  }

  resumeLatestHold(): void {
    const [latest, ...rest] = this.heldCarts();
    if (!latest) return;
    this.cart.set(latest.lines);
    this.orderDiscount = latest.orderDiscount;
    this.heldCarts.set(rest);
  }

  openCheckout(): void {
    if (!this.shift()) {
      this.toast.showWarning('Please open a cashier shift before selling items.');
      this.shiftPromptOpen.set(true);
      return;
    }
    if (!this.allowNegativeStock()) {
      const overLine = this.cart().find((l) => l.qty > this.availableStock(l.product.id));
      if (overLine) {
        this.toast.showWarning(
          `Cannot sell over stock for ${overLine.product.name}. Available: ${this.availableStock(overLine.product.id)}`,
        );
        return;
      }
    }
    this.amountTenderedUsd = this.grandTotalUsd();
    this.amountTenderedKhr = 0;
    this.checkoutOpen.set(true);
  }

  submitSale(): void {
    if (this.submittingSale() || this.cart().length === 0) {
      return;
    }
    this.submittingSale.set(true);
    forkJoin({
      settings: this.api.getBusinessSettings(),
      balances: this.api.listStockBalances({ page: 0, size: 100 }),
    }).subscribe({
      next: ({ settings, balances }) => {
        const allowNeg = Boolean(settings.allowNegativeStock);
        this.allowNegativeStock.set(allowNeg);
        this.stockBalances.set(balances.content);

        if (!allowNeg) {
          const overLine = this.cart().find((l) => l.qty > this.availableStock(l.product.id));
          if (overLine) {
            this.submittingSale.set(false);
            this.toast.showWarning(
              `Cannot confirm payment: insufficient stock for ${overLine.product.name}. Available: ${this.availableStock(overLine.product.id)}, Requested: ${overLine.qty}`,
            );
            return;
          }
        }
        this.executeCreateSaleOrder();
      },
      error: () => {
        this.submittingSale.set(false);
        this.toast.showError('Could not verify live stock before confirming payment');
      },
    });
  }

  private executeCreateSaleOrder(): void {
    const lines = this.cart().map((l) => ({
      productId: l.product.id,
      variantId: l.product.variantId,
      qty: l.qty,
      lineDiscount: l.lineDiscount,
      fallbackUnitPrice: l.product.sellingPrice,
      fallbackUnitCost: l.product.costPrice,
      fallbackProductName: l.product.name,
    }));
    this.api
      .createSaleOrder({
        branchId: this.branchId,
        currency: 'USD',
        orderDiscountAmount: Number(this.orderDiscount),
        taxAmount: 0,
        paymentMethod: this.paymentMethod,
        lines,
      })
      .subscribe({
        next: (order) => {
          this.submittingSale.set(false);
          this.lastReceipt.set(order);
          this.cart.set([]);
          this.orderDiscount = 0;
          this.checkoutOpen.set(false);
          this.toast.showSuccess(`Sale ${order.saleNumber} submitted (${order.status})`);
          this.openShiftOrders.update((orders) => [order, ...orders.filter((o) => o.id !== order.id)]);
          if (order.status === 'PENDING_PAYMENT') {
            this.pollOrderCompletion(order.id, 6);
          } else {
            this.refreshShift();
            this.loadStockPolicy();
            setTimeout(() => this.loadStockPolicy(), 800);
          }
        },
        error: () => {
          this.submittingSale.set(false);
          this.toast.showError('Sale checkout failed');
        },
      });
  }

  private pollOrderCompletion(orderId: string, remainingTries: number): void {
    if (remainingTries <= 0) {
      return;
    }
    setTimeout(() => {
      this.api.getSaleOrder(orderId).subscribe({
        next: (updated) => {
          if (this.lastReceipt()?.id === orderId) {
            this.lastReceipt.set(updated);
          }
          if (updated.status !== 'PENDING_PAYMENT') {
            this.refreshShift();
            this.loadStockPolicy();
            setTimeout(() => this.loadStockPolicy(), 800);
          } else {
            this.pollOrderCompletion(orderId, remainingTries - 1);
          }
        },
        error: () => {},
      });
    }, 350);
  }

  private refreshShift(): void {
    this.api.getCurrentShift(this.branchId).subscribe({
      next: (s) => {
        this.shift.set(s);
        if (s) {
          this.loadOpenShiftSales(s.id);
        }
      },
      error: () => {},
    });
  }

  printReceipt(): void {
    if (typeof window !== 'undefined') {
      window.print();
    }
  }
}
