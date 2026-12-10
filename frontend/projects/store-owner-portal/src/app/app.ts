import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { GatewayApiClient, NotificationDto } from 'api-client';
import { AuthService } from 'auth';
import { AppShellComponent, NavItem, ToastService } from 'ui';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, AppShellComponent],
  template: `
    <sa-app-shell
      titleKey="app.ownerPortal"
      [navItems]="navItems"
      [showNotifications]="true"
      [unreadCount]="unreadCount()"
      [notifications]="notifications()"
      (markAllRead)="onMarkAllRead()"
      (signOut)="onLogout()">
      <router-outlet />
    </sa-app-shell>
  `,
})
export class App implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);

  readonly unreadCount = signal(0);
  readonly notifications = signal<NotificationDto[]>([]);

  readonly navItems: NavItem[] = [
    { labelKey: 'nav.dashboard', route: '/dashboard', roles: ['OWNER', 'MANAGER', 'ACCOUNTANT'] },
    { labelKey: 'nav.products', route: '/products', roles: ['OWNER', 'MANAGER', 'STOCK_KEEPER'] },
    { labelKey: 'nav.partners', route: '/partners', roles: ['OWNER', 'MANAGER'] },
    { labelKey: 'nav.purchases', route: '/purchases', roles: ['OWNER', 'MANAGER', 'STOCK_KEEPER'] },
    { labelKey: 'nav.inventory', route: '/inventory', roles: ['OWNER', 'MANAGER', 'STOCK_KEEPER'] },
    { labelKey: 'nav.sales', route: '/sales', roles: ['OWNER', 'MANAGER', 'ACCOUNTANT'] },
    { labelKey: 'nav.payments', route: '/payments', roles: ['OWNER', 'MANAGER', 'ACCOUNTANT'] },
    { labelKey: 'nav.staff', route: '/staff', roles: ['OWNER'] },
    { labelKey: 'nav.reports', route: '/reports', roles: ['OWNER', 'MANAGER', 'ACCOUNTANT'] },
    { labelKey: 'nav.subscription', route: '/subscription', roles: ['OWNER'] },
    { labelKey: 'nav.settings', route: '/settings', roles: ['OWNER', 'MANAGER'] },
  ];

  ngOnInit(): void {
    if (!this.auth.authenticated()) {
      return;
    }
    this.api.getMyPermissions().subscribe({
      next: (perms) => this.auth.setPermissions(perms),
      error: () => {},
    });
    this.loadNotifications();
  }

  loadNotifications(): void {
    this.api.getUnreadNotificationCount().subscribe({
      next: (c) => this.unreadCount.set(c),
      error: () => {},
    });
    this.api.listNotifications(false).subscribe({
      next: (page) => this.notifications.set(page.content),
      error: () => {},
    });
  }

  onMarkAllRead(): void {
    this.api.markAllNotificationsRead().subscribe({
      next: () => {
        this.unreadCount.set(0);
        this.notifications.update((list) => list.map((n) => ({ ...n, readFlag: true })));
        this.toast.showSuccess('Notifications marked read');
      },
      error: () => {},
    });
  }

  onLogout(): void {
    void this.auth.logout();
  }
}
