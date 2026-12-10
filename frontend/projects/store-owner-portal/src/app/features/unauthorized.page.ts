import { Component } from '@angular/core';

@Component({
  selector: 'app-unauthorized-page',
  standalone: true,
  template: `
    <div class="sa-card">
      <h2>Access Restricted</h2>
      <p>Your account does not hold a role permitted to access this portal section.</p>
    </div>
  `,
})
export class UnauthorizedPageComponent {}
