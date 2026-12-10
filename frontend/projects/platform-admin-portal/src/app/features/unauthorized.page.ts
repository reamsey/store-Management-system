import { Component } from '@angular/core';

@Component({
  selector: 'app-admin-unauthorized',
  standalone: true,
  template: `
    <div class="adm-card">
      <h2>Platform Admin Required</h2>
      <p>Only PLATFORM_ADMIN users can access the Platform Admin Portal.</p>
    </div>
  `,
})
export class UnauthorizedPageComponent {}
