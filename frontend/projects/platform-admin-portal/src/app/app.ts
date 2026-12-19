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
      titleKey="app.adminPortal"
      [navItems]="navItems"
      (signOut)="logout()">
      <router-outlet />
    </sa-app-shell>
  `,
})
export class App {
  private readonly auth = inject(AuthService);

  readonly navItems: NavItem[] = [
    { labelKey: 'nav.businesses', route: '/businesses', roles: ['PLATFORM_ADMIN'] },
    { labelKey: 'nav.plans', route: '/plans', roles: ['PLATFORM_ADMIN'] },
    { labelKey: 'nav.units', route: '/units', roles: ['PLATFORM_ADMIN'] },
    { labelKey: 'nav.users', route: '/users', roles: ['PLATFORM_ADMIN'] },
    { labelKey: 'nav.inventory', route: '/inventory', roles: ['PLATFORM_ADMIN'] },
    { labelKey: 'nav.moderation', route: '/moderation', roles: ['PLATFORM_ADMIN'] },
    { labelKey: 'nav.platformReports', route: '/reports', roles: ['PLATFORM_ADMIN'] },
  ];

  logout(): void {
    void this.auth.logout();
  }
}
