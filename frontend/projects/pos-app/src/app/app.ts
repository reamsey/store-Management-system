import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AuthService } from 'auth';
import { AppShellComponent, NavItem } from 'ui';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, AppShellComponent],
  template: `
    <sa-app-shell
      titleKey="app.posApp"
      [navItems]="navItems"
      (signOut)="logout()">
      <router-outlet />
    </sa-app-shell>
  `,
})
export class App {
  private readonly auth = inject(AuthService);

  readonly navItems: NavItem[] = [
    { labelKey: 'nav.sales', route: '/sell', roles: ['CASHIER', 'OWNER', 'MANAGER'] },
    { labelKey: 'pos.salesReturn', route: '/returns', roles: ['CASHIER', 'OWNER', 'MANAGER'] },
    { labelKey: 'nav.reports', route: '/reports', roles: ['CASHIER', 'OWNER', 'MANAGER'] },
  ];

  logout(): void {
    void this.auth.logout();
  }
}
