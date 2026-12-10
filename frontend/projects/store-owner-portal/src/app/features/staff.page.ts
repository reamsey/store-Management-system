import { Component, OnInit, inject, signal } from '@angular/core';
import { GatewayApiClient, RoleDto, UserProfileDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { DataTableComponent, TableColumn } from 'ui';

@Component({
  selector: 'app-staff-page',
  standalone: true,
  imports: [TranslatePipe, DataTableComponent],
  template: `
    <div class="sa-page">
      <h2>{{ 'nav.staff' | t }}</h2>
      <div class="sa-card">
        <h3>Staff Profiles</h3>
        <sa-data-table [columns]="userColumns" [rows]="users()" [loading]="loading()" />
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
  readonly users = signal<UserProfileDto[]>([]);
  readonly roles = signal<RoleDto[]>([]);
  readonly loading = signal(false);

  readonly userColumns: TableColumn<UserProfileDto>[] = [
    { key: 'username', labelKey: 'Username' },
    { key: 'fullName', labelKey: 'Full Name' },
    { key: 'email', labelKey: 'Email' },
    { key: 'status', labelKey: 'common.status' },
  ];

  readonly roleColumns: TableColumn<RoleDto>[] = [
    { key: 'name', labelKey: 'Role' },
    { key: 'description', labelKey: 'Description' },
    { key: 'permissions', labelKey: 'Permissions', render: (r) => r.permissions?.join(', ') || '-' },
  ];

  ngOnInit(): void {
    this.loading.set(true);
    this.api.listUsers().subscribe({
      next: (r) => { this.users.set(r.content); this.loading.set(false); },
      error: () => this.loading.set(false),
    });
    this.api.listRoles().subscribe({
      next: (r) => this.roles.set(r),
      error: () => {},
    });
  }
}
