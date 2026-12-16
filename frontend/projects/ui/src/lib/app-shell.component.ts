import { Component, computed, inject, input, output, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { NotificationDto } from 'api-client';
import { AuthService } from 'auth';
import { LanguageSwitcherComponent, TranslatePipe } from 'i18n';
import { ToastContainerComponent } from './toast-container.component';
import { UtcDatePipe } from './pipes';

export interface NavItem {
  labelKey: string;
  route: string;
  roles?: string[];
  permission?: string;
}

@Component({
  selector: 'sa-app-shell',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, LanguageSwitcherComponent, TranslatePipe, ToastContainerComponent, UtcDatePipe],
  template: `
    <div class="sa-layout">
      <aside class="sa-sidebar">
        <div class="sa-brand">
          <div class="sa-logo">S</div>
          <div>
            <div class="sa-brand-name">{{ 'app.brand' | t }}</div>
            <div class="sa-brand-sub">{{ titleKey() | t }}</div>
          </div>
        </div>

        <nav class="sa-nav" aria-label="Primary navigation">
          @for (item of visibleNav(); track item.route) {
            <a [routerLink]="item.route" routerLinkActive="active" class="sa-nav-link">
              {{ item.labelKey | t }}
            </a>
          }
        </nav>

        <div class="sa-sidebar-foot">
          <div class="sa-user-pill">
            <span class="sa-user-name">{{ auth.user()?.fullName || auth.user()?.username || 'Guest' }}</span>
            <small>{{ auth.roles().join(', ') }}</small>
          </div>
          <button type="button" class="sa-logout" (click)="signOut.emit()">
            {{ 'common.logout' | t }}
          </button>
        </div>
      </aside>

      <div class="sa-main">
        <header class="sa-header">
          <h1 class="sa-header-title">{{ titleKey() | t }}</h1>
          <div class="sa-header-actions">
            <sa-language-switcher />
            @if (showNotifications()) {
              <div class="sa-notif-wrap">
                <button
                  type="button"
                  class="sa-notif-btn"
                  (click)="toggleNotifs()"
                  aria-label="Notifications">
                  🔔
                  @if (unreadCount() > 0) {
                    <span class="sa-badge">{{ unreadCount() }}</span>
                  }
                </button>
                @if (notifOpen()) {
                  <div class="sa-notif-drawer">
                    <div class="sa-notif-head">
                      <strong>{{ 'notifications.title' | t }}</strong>
                      <button type="button" class="sa-link-btn" (click)="markAllRead.emit()">
                        {{ 'notifications.markAllRead' | t }}
                      </button>
                    </div>
                    @if (notifications().length === 0) {
                      <p class="sa-notif-empty">{{ 'notifications.empty' | t }}</p>
                    } @else {
                      @for (n of notifications(); track n.id) {
                        <div class="sa-notif-item" [class.unread]="!n.readFlag">
                          <div class="sa-notif-title">{{ n.title }}</div>
                          <div class="sa-notif-msg">{{ n.message }}</div>
                          <small style="color:#64748b">{{ n.createdAt | utcDate }}</small>
                        </div>
                      }
                    }
                  </div>
                }
              </div>
            }
          </div>
        </header>

        <main class="sa-content">
          <ng-content />
        </main>
      </div>
    </div>
    <sa-toast-container />
  `,
  styles: [
    `
      .sa-layout {
        display: grid;
        grid-template-columns: 250px 1fr;
        min-height: 100vh;
        background: #f1f5f9;
        color: #0f172a;
        font-family: Inter, 'Noto Sans Khmer', system-ui, sans-serif;
      }
      .sa-sidebar {
        background: #0f172a;
        color: #f8fafc;
        display: flex;
        flex-direction: column;
        padding: 1.25rem 1rem;
        gap: 1.5rem;
      }
      .sa-brand {
        display: flex;
        align-items: center;
        gap: 0.75rem;
      }
      .sa-logo {
        width: 2.25rem;
        height: 2.25rem;
        border-radius: 0.625rem;
        background: linear-gradient(135deg, #14b8a6, #0284c7);
        display: grid;
        place-items: center;
        font-weight: 800;
      }
      .sa-brand-name { font-weight: 700; font-size: 1rem; }
      .sa-brand-sub { font-size: 0.75rem; color: #94a3b8; }
      .sa-nav {
        display: flex;
        flex-direction: column;
        gap: 0.25rem;
        flex: 1;
      }
      .sa-nav-link {
        color: #cbd5e1;
        text-decoration: none;
        padding: 0.6rem 0.85rem;
        border-radius: 0.5rem;
        font-size: 0.9rem;
        font-weight: 500;
      }
      .sa-nav-link:hover { background: rgba(255, 255, 255, 0.08); color: #ffffff; }
      .sa-nav-link.active { background: #0f766e; color: #ffffff; }
      .sa-sidebar-foot {
        border-top: 1px solid rgba(255, 255, 255, 0.1);
        padding-top: 1rem;
        display: flex;
        flex-direction: column;
        gap: 0.6rem;
      }
      .sa-user-pill { display: flex; flex-direction: column; font-size: 0.85rem; }
      .sa-user-pill small { color: #94a3b8; font-size: 0.72rem; }
      .sa-logout {
        border: 1px solid rgba(255, 255, 255, 0.2);
        background: transparent;
        color: #f8fafc;
        padding: 0.45rem 0.75rem;
        border-radius: 0.5rem;
        cursor: pointer;
      }
      .sa-main { display: flex; flex-direction: column; min-width: 0; }
      .sa-header {
        background: #ffffff;
        border-bottom: 1px solid #e2e8f0;
        padding: 0.85rem 1.5rem;
        display: flex;
        justify-content: space-between;
        align-items: center;
      }
      .sa-header-title { margin: 0; font-size: 1.15rem; font-weight: 700; }
      .sa-header-actions { display: flex; align-items: center; gap: 0.75rem; }
      .sa-notif-wrap { position: relative; }
      .sa-notif-btn {
        position: relative;
        border: 1px solid #e2e8f0;
        background: #ffffff;
        border-radius: 9999px;
        padding: 0.35rem 0.65rem;
        cursor: pointer;
      }
      .sa-badge {
        position: absolute;
        top: -0.3rem;
        right: -0.3rem;
        background: #dc2626;
        color: #ffffff;
        border-radius: 9999px;
        font-size: 0.7rem;
        padding: 0.05rem 0.35rem;
        font-weight: 700;
      }
      .sa-notif-drawer {
        position: absolute;
        right: 0;
        top: 2.5rem;
        width: 20rem;
        max-height: 22rem;
        overflow-y: auto;
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-radius: 0.75rem;
        box-shadow: 0 12px 30px rgba(15, 23, 42, 0.16);
        z-index: 1000;
        padding: 0.75rem;
      }
      .sa-notif-head {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding-bottom: 0.5rem;
        border-bottom: 1px solid #f1f5f9;
      }
      .sa-link-btn { border: none; background: transparent; color: #0f766e; cursor: pointer; font-size: 0.8rem; }
      .sa-notif-item { padding: 0.5rem; border-radius: 0.5rem; margin-top: 0.4rem; background: #f8fafc; }
      .sa-notif-item.unread { background: #f0fdfa; border-left: 3px solid #0f766e; }
      .sa-notif-title { font-weight: 600; font-size: 0.82rem; }
      .sa-notif-msg { font-size: 0.78rem; color: #475569; }
      .sa-notif-empty { color: #64748b; font-size: 0.85rem; padding: 0.75rem 0; }
      .sa-content { padding: 1.5rem; flex: 1; }
      @media (max-width: 900px) {
        .sa-layout { grid-template-columns: 1fr; }
        .sa-sidebar { flex-direction: row; flex-wrap: wrap; align-items: center; }
        .sa-nav { flex-direction: row; flex-wrap: wrap; }
      }
    `,
  ],
})
export class AppShellComponent {
  readonly auth = inject(AuthService);

  readonly titleKey = input.required<string>();
  readonly navItems = input.required<NavItem[]>();
  readonly showNotifications = input(false);
  readonly unreadCount = input(0);
  readonly notifications = input<NotificationDto[]>([]);

  readonly signOut = output<void>();
  readonly markAllRead = output<void>();

  readonly notifOpen = signal(false);

  readonly visibleNav = computed(() =>
    this.navItems().filter(
      (item) =>
        (!item.roles || this.auth.hasAnyRole(item.roles)) &&
        (!item.permission || this.auth.hasPermission(item.permission)),
    ),
  );

  toggleNotifs(): void {
    this.notifOpen.update((open) => !open);
  }
}
