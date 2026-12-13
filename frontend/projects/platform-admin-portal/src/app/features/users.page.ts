import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { GatewayApiClient, UserProfileDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { ToastService } from 'ui';

@Component({
  selector: 'app-users-page',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  template: `
    <div class="adm-page">
      <div style="display:flex;justify-content:space-between;align-items:center">
        <h2>{{ 'nav.users' | t }}</h2>
        <div style="display:flex;gap:0.5rem">
          <input [(ngModel)]="query" [placeholder]="'common.search' | t" (keyup.enter)="load()" />
          <button type="button" class="adm-btn" (click)="load()">{{ 'common.search' | t }}</button>
          <button type="button" class="adm-btn" (click)="sync()">Sync Keycloak Users</button>
        </div>
      </div>
      <div class="adm-card">
        <table style="width:100%;border-collapse:collapse">
          <thead>
            <tr>
              <th style="text-align:left;padding:0.5rem">Username</th>
              <th style="text-align:left;padding:0.5rem">Name</th>
              <th style="text-align:left;padding:0.5rem">Email</th>
              <th style="text-align:left;padding:0.5rem">Role</th>
              <th style="text-align:left;padding:0.5rem">{{ 'common.status' | t }}</th>
              <th style="text-align:left;padding:0.5rem">{{ 'common.actions' | t }}</th>
            </tr>
          </thead>
          <tbody>
            @for (u of users(); track u.id) {
              <tr style="border-top:1px solid #f1f5f9">
                <td style="padding:0.65rem">{{ u.username }}</td>
                <td style="padding:0.65rem">{{ u.name || u.fullName || '-' }}</td>
                <td style="padding:0.65rem">{{ u.email }}</td>
                <td style="padding:0.65rem">{{ u.roleCode || '-' }}</td>
                <td style="padding:0.65rem">{{ u.status }}</td>
                <td style="padding:0.65rem;display:flex;gap:0.4rem">
                  @if (u.status === 'ACTIVE') {
                    <button type="button" class="adm-btn" (click)="disable(u.id)">Disable</button>
                  } @else {
                    <button type="button" class="adm-btn adm-btn-primary" (click)="enable(u.id)">Enable</button>
                  }
                  <button type="button" class="adm-btn adm-btn-danger" (click)="remove(u.id)">Delete</button>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class UsersPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);
  readonly users = signal<UserProfileDto[]>([]);
  query = '';

  ngOnInit(): void { this.load(true); }

  load(autoSyncIfEmpty = false): void {
    const trimmed = this.query.trim();
    this.api.listUsers({ q: trimmed || undefined }).subscribe({
      next: (r) => {
        if (r.content.length === 0 && autoSyncIfEmpty && !trimmed) {
          this.sync(true);
        } else {
          this.users.set(r.content);
        }
      },
      error: () => {},
    });
  }

  sync(silent = false): void {
    this.api.syncKeycloakUsers().subscribe({
      next: (synced) => {
        this.users.set(synced);
        if (!silent) {
          this.toast.showSuccess(`Synced ${synced.length} user(s) from Keycloak`);
        }
      },
      error: () => {
        if (!silent) {
          this.toast.showError('Failed to sync Keycloak users');
        }
      },
    });
  }

  disable(id: string): void {
    this.api.adminDisableUser(id).subscribe({
      next: () => { this.toast.showWarning('User disabled'); this.load(); },
      error: () => this.toast.showError('Failed to disable user'),
    });
  }

  enable(id: string): void {
    this.api.enableUser(id).subscribe({
      next: () => { this.toast.showSuccess('User enabled'); this.load(); },
      error: () => this.toast.showError('Failed to enable user'),
    });
  }

  remove(id: string): void {
    this.api.deleteUser(id).subscribe({
      next: () => { this.toast.showWarning('User deleted'); this.load(); },
      error: () => this.toast.showError('Failed to delete user'),
    });
  }
}
