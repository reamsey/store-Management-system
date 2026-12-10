import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { GatewayApiClient } from 'api-client';
import { TranslatePipe } from 'i18n';
import { ToastService } from 'ui';

@Component({
  selector: 'app-pos-returns',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  template: `
    <div class="pos-card" style="max-width:520px">
      <h2>{{ 'pos.salesReturn' | t }}</h2>
      <form (ngSubmit)="submitReturn()" style="display:flex;flex-direction:column;gap:0.75rem">
        <label>Sale Order ID</label>
        <input name="saleId" [(ngModel)]="saleId" required />
        <label>Product ID</label>
        <input name="productId" [(ngModel)]="productId" required />
        <label>Quantity</label>
        <input name="qty" type="number" min="1" [(ngModel)]="qty" required />
        <label>Reason</label>
        <input name="reason" [(ngModel)]="reason" placeholder="Customer return" />
        <button type="submit" class="pos-btn pos-btn-primary">Confirm Return</button>
      </form>
      @if (statusMsg()) {
        <p>{{ statusMsg() }}</p>
      }
    </div>
  `,
})
export class PosReturnsPageComponent {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);

  saleId = '';
  productId = '';
  qty = 1;
  reason = 'Customer return';
  readonly statusMsg = signal('');

  submitReturn(): void {
    if (!this.saleId || !this.productId) return;
    this.api
      .createSalesReturn({
        saleOrderId: this.saleId,
        reason: this.reason,
        lines: [{ productId: this.productId, qty: Number(this.qty) }],
      })
      .subscribe({
        next: () => {
          this.statusMsg.set('Return recorded.');
          this.toast.showSuccess('Sales return submitted');
        },
        error: () => this.toast.showError('Return failed'),
      });
  }
}
