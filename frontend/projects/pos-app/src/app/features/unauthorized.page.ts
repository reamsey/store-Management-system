import { Component } from '@angular/core';

@Component({
  selector: 'app-pos-unauthorized',
  standalone: true,
  template: `
    <div class="pos-card">
      <h2>POS Access Denied</h2>
      <p>Cashier, Manager, or Owner role required to operate POS terminal.</p>
    </div>
  `,
})
export class UnauthorizedPageComponent {}
