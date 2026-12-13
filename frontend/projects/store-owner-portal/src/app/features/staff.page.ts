import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { GatewayApiClient, RoleAssignmentDto, RoleDto, UserProfileDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn, ToastService } from 'ui';

@Component({
  selector: 'app-staff-page',
  standalone: true,
  imports: [FormsModule, TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <h2>{{ 'nav.staff' | t }}</h2>
        <div style="display:flex;gap:0.5rem">
          <input [(ngModel)]="searchQuery" [placeholder]="'common.search' | t" (keyup.enter)="loadUsers()" />
          <button type="button" class="sa-btn" (click)="loadUsers()">{{ 'common.search' | t }}</button>
          <button type="button" class="sa-btn" (click)="syncUsers()">Sync Keycloak Users</button>
          <button type="button" class="sa-btn" (click)="seedDefaults()">Seed Default Roles</button>
        </div>
      </div>

      <form class="sa-card sa-form-grid" (ngSubmit)="saveUser()">
        <div class="sa-field">
          <label>Username</label>
          <input
            name="username"
            [(ngModel)]="username"
            [disabled]="editingUserId() !== null"
            required
            placeholder="cashier2" />
        </div>
        <div class="sa-field">
          <label>Full Name</label>
          <input name="name" [(ngModel)]="fullName" required placeholder="Dara Sok" />
        </div>
        <div class="sa-field">
          <label>Email</label>
          <input
            name="email"
            type="email"
            [(ngModel)]="email"
            [disabled]="editingUserId() !== null"
            required
            placeholder="dara@storesaas.local" />
        </div>
        <div class="sa-field">
          <label>Phone</label>
          <input name="phone" [(ngModel)]="phone" placeholder="+85512345678" />
        </div>
        @if (editingUserId() === null) {
          <div class="sa-field">
            <label>Password</label>
            <div style="display:flex;gap:0.35rem;align-items:center">
              <input
                name="password"
                [type]="showPassword() ? 'text' : 'password'"
                [(ngModel)]="password"
                minlength="8"
                placeholder="Password123!"
                style="flex:1;min-width:0" />
              <button type="button" class="sa-btn" (click)="showPassword.set(!showPassword())">
                {{ showPassword() ? 'Hide' : 'Show' }}
              </button>
            </div>
          </div>
        }
        <div class="sa-field">
          <label>Role</label>
          <select name="roleCode" [(ngModel)]="selectedRoleCode" required>
            @for (r of availableRoleCodes(); track r) {
              <option [value]="r">{{ r }}</option>
            }
          </select>
        </div>
        <div style="display:flex;gap:0.5rem;align-items:end">
          <button type="submit" class="sa-btn sa-btn-primary">
            {{ editingUserId() ? 'Update User' : 'Add User' }}
          </button>
          @if (editingUserId()) {
            <button type="button" class="sa-btn" (click)="resetForm()">{{ 'common.cancel' | t }}</button>
          }
        </div>
      </form>

      <div class="sa-card">
        <h3>Staff Profiles</h3>
        <div style="overflow-x:auto">
          <table style="width:100%;border-collapse:collapse;font-size:0.9rem">
            <thead>
              <tr style="background:#f8fafc;color:#475569;text-align:left">
                <th style="padding:0.7rem">Username</th>
                <th style="padding:0.7rem">Full Name</th>
                <th style="padding:0.7rem">Email</th>
                <th style="padding:0.7rem">Phone</th>
                <th style="padding:0.7rem">Role</th>
                <th style="padding:0.7rem">{{ 'common.status' | t }}</th>
                <th style="padding:0.7rem">{{ 'common.actions' | t }}</th>
              </tr>
            </thead>
            <tbody>
              @if (loading()) {
                <tr>
                  <td colspan="7" style="padding:1.25rem;text-align:center;color:#64748b">{{ 'common.loading' | t }}</td>
                </tr>
              } @else if (users().length === 0) {
                <tr>
                  <td colspan="7" style="padding:1.25rem;text-align:center;color:#64748b">
                    No staff created via Staff Manager yet. Use the form above to add a user.
                  </td>
                </tr>
              } @else {
                @for (u of users(); track u.id) {
                  <tr style="border-top:1px solid #f1f5f9">
                    <td style="padding:0.7rem">{{ u.username }}</td>
                    <td style="padding:0.7rem">{{ u.name || u.fullName || '-' }}</td>
                    <td style="padding:0.7rem">{{ u.email }}</td>
                    <td style="padding:0.7rem">{{ u.phone || '-' }}</td>
                    <td style="padding:0.7rem"><strong>{{ resolveUserRole(u) }}</strong></td>
                    <td style="padding:0.7rem">{{ u.status }}</td>
                    <td style="padding:0.7rem;display:flex;flex-wrap:wrap;gap:0.4rem">
                      <button type="button" class="sa-btn" (click)="startEdit(u)">{{ 'common.edit' | t }}</button>
                      @if (u.status === 'ACTIVE') {
                        <button type="button" class="sa-btn" (click)="toggleStatus(u, false)">Disable</button>
                      } @else {
                        <button type="button" class="sa-btn sa-btn-primary" (click)="toggleStatus(u, true)">Enable</button>
                      }
                      <button type="button" class="sa-btn sa-btn-danger" (click)="deleteUser(u)">{{ 'common.delete' | t }}</button>
                    </td>
                  </tr>
                }
              }
            </tbody>
          </table>
        </div>
      </div>

      <div class="sa-card">
        <h3>Roles & Permissions</h3>
        <sa-data-table [columns]="roleColumns" [rows]="roles()" [loading]="loading()" />
      </div>
    </div>
  `,
})
export class StaffPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);

  private readonly defaultRoles = ['OWNER', 'MANAGER', 'CASHIER', 'STOCK_KEEPER', 'ACCOUNTANT'];

  readonly users = signal<UserProfileDto[]>([]);
  readonly roles = signal<RoleDto[]>([]);
  readonly assignments = signal<RoleAssignmentDto[]>([]);
  readonly loading = signal(false);
  readonly editingUserId = signal<string | null>(null);
  readonly showPassword = signal(false);

  searchQuery = '';
  username = '';
  fullName = '';
  email = '';
  phone = '';
  password = 'Password123!';
  selectedRoleCode = 'CASHIER';

  readonly roleColumns: TableColumn<RoleDto>[] = [
    { key: 'code', labelKey: 'Code' },
    { key: 'name', labelKey: 'Role' },
    { key: 'description', labelKey: 'Description' },
    {
      key: 'permissionCodes',
      labelKey: 'Permissions',
      render: (r) => (r.permissionCodes ?? r.permissions ?? []).join(', ') || '-',
    },
  ];

  ngOnInit(): void {
    this.loadRoles(true);
    this.loadUsers(true);
    this.loadAssignments();
  }

  availableRoleCodes(): string[] {
    const dynamic = this.roles().map((r) => r.code).filter(Boolean);
    return dynamic.length ? Array.from(new Set([...dynamic, ...this.defaultRoles])) : this.defaultRoles;
  }

  loadUsers(autoSyncIfEmpty = false): void {
    this.loading.set(true);
    const trimmed = this.searchQuery.trim();
    this.api.listUsers({ q: trimmed || undefined, size: 50 }).subscribe({
      next: (r) => {
        const storeStaff = r.content.filter((u) => !u.platformAdmin);
        if (storeStaff.length === 0 && autoSyncIfEmpty && !trimmed) {
          this.syncUsers(true);
        } else {
          this.users.set(storeStaff);
          this.loading.set(false);
        }
      },
      error: () => this.loading.set(false),
    });
  }

  syncUsers(silent = false): void {
    this.loading.set(true);
    this.api.syncKeycloakUsers().subscribe({
      next: (synced) => {
        this.users.set(synced.filter((u) => !u.platformAdmin));
        this.loading.set(false);
        if (!silent) {
          this.toast.showSuccess(`Synced ${synced.length} user(s) from Keycloak`);
        }
      },
      error: () => {
        this.loading.set(false);
        if (!silent) {
          this.toast.showError('Failed to sync Keycloak users');
        }
      },
    });
  }

  loadRoles(autoSeedIfEmpty = false): void {
    this.api.listRoles().subscribe({
      next: (list) => {
        if (list.length === 0 && autoSeedIfEmpty) {
          this.seedDefaults();
        } else {
          this.roles.set(list);
        }
      },
      error: () => {},
    });
  }

  loadAssignments(): void {
    this.api.listRoleAssignments().subscribe({
      next: (list) => this.assignments.set(list.filter((a) => a.active)),
      error: () => {},
    });
  }

  seedDefaults(): void {
    this.api.seedDefaultRoles().subscribe({
      next: (list) => {
        this.roles.set(list);
        this.toast.showSuccess('Default roles synced');
      },
      error: () => {},
    });
  }

  resolveUserRole(user: UserProfileDto): string {
    if (user.roleCode) {
      return user.roleCode;
    }
    const assigned = this.assignments().find(
      (a) => a.userId === user.keycloakUserId || a.userId === user.id || a.userId === user.username,
    );
    return assigned?.roleCode ?? '-';
  }

  startEdit(user: UserProfileDto): void {
    this.editingUserId.set(user.id);
    this.username = user.username;
    this.fullName = user.name || user.fullName || '';
    this.email = user.email;
    this.phone = user.phone || '';
    const currentRole = this.resolveUserRole(user);
    this.selectedRoleCode = currentRole !== '-' ? currentRole : 'CASHIER';
  }

  resetForm(): void {
    this.editingUserId.set(null);
    this.username = '';
    this.fullName = '';
    this.email = '';
    this.phone = '';
    this.password = 'Password123!';
    this.showPassword.set(false);
    this.selectedRoleCode = 'CASHIER';
  }

  saveUser(): void {
    const editId = this.editingUserId();
    if (!this.fullName.trim()) {
      return;
    }

    if (editId) {
      const existing = this.users().find((u) => u.id === editId);
      this.api
        .updateUser(editId, {
          name: this.fullName.trim(),
          phone: this.phone.trim() || undefined,
          roleCode: this.selectedRoleCode,
        })
        .subscribe({
          next: (updated) => {
            this.syncAccessControlRole(updated.keycloakUserId || existing?.keycloakUserId || updated.id, this.selectedRoleCode);
            this.toast.showSuccess(`Updated ${updated.username} (${this.selectedRoleCode})`);
            this.resetForm();
            this.loadUsers();
          },
          error: () => this.toast.showError('Failed to update user'),
        });
      return;
    }

    if (!this.username.trim() || !this.email.trim()) {
      return;
    }
    this.api
      .createUser({
        username: this.username.trim(),
        name: this.fullName.trim(),
        email: this.email.trim(),
        phone: this.phone.trim() || undefined,
        temporaryPassword: this.password.trim() || 'Password123!',
        roleCode: this.selectedRoleCode,
      })
      .subscribe({
        next: (created) => {
          this.syncAccessControlRole(created.keycloakUserId || created.id, this.selectedRoleCode);
          this.toast.showSuccess(`Created ${created.username} (${this.selectedRoleCode})`);
          this.resetForm();
          this.loadUsers();
        },
        error: () => this.toast.showError('Failed to create user (check unique username/email & Keycloak)'),
      });
  }

  toggleStatus(user: UserProfileDto, enable: boolean): void {
    const call$ = enable ? this.api.enableUser(user.id) : this.api.disableUser(user.id);
    call$.subscribe({
      next: () => {
        this.toast.showSuccess(`${user.username} ${enable ? 'enabled' : 'disabled'}`);
        this.loadUsers();
      },
      error: () => this.toast.showError(`Failed to ${enable ? 'enable' : 'disable'} user`),
    });
  }

  deleteUser(user: UserProfileDto): void {
    this.api.deleteUser(user.id).subscribe({
      next: () => {
        this.toast.showWarning(`Deleted ${user.username}`);
        if (this.editingUserId() === user.id) {
          this.resetForm();
        }
        this.loadUsers();
      },
      error: () => this.toast.showError('Failed to delete user'),
    });
  }

  private syncAccessControlRole(subjectId: string, roleCode: string): void {
    const targetRole = this.roles().find((r) => r.code.toUpperCase() === roleCode.toUpperCase());
    if (!targetRole) {
      return;
    }
    const existing = this.assignments().filter((a) => a.userId === subjectId && a.active);
    for (const old of existing) {
      if (old.roleId !== targetRole.id) {
        this.api.removeRoleAssignment(old.id).subscribe({ error: () => {} });
      }
    }
    if (!existing.some((a) => a.roleId === targetRole.id)) {
      this.api.assignRole(subjectId, targetRole.id).subscribe({
        next: () => this.loadAssignments(),
        error: () => {},
      });
    } else {
      this.loadAssignments();
    }
  }
}
