import { Component, OnInit, inject, signal } from '@angular/core';
import { BusinessDto, GatewayApiClient } from 'api-client';
import { TranslatePipe } from 'i18n';
import { ToastService, UtcDatePipe } from 'ui';

@Component({
  selector: 'app-businesses-page',
  standalone: true,
  imports: [TranslatePipe, UtcDatePipe],
  template: `
    <div class="adm-page">
      <div style="display:flex;justify-content:space-between;align-items:center">
        <h2>{{ 'nav.businesses' | t }}</h2>
        <button type="button" class="adm-btn" (click)="load()">{{ 'common.refresh' | t }}</button>
      </div>
      <div class="adm-card">
        <table style="width:100%;border-collapse:collapse">
          <thead>
            <tr>
              <th style="text-align:left;padding:0.5rem">Name</th>
              <th style="text-align:left;padding:0.5rem">Currency</th>
              <th style="text-align:left;padding:0.5rem">{{ 'common.status' | t }}</th>
              <th style="text-align:left;padding:0.5rem">Created Date &amp; Time</th>
              <th style="text-align:left;padding:0.5rem">{{ 'common.actions' | t }}</th>
            </tr>
          </thead>
          <tbody>
            @for (b of businesses(); track b.id) {
              <tr style="border-top:1px solid #f1f5f9">
                <td style="padding:0.65rem">{{ b.name }}</td>
                <td style="padding:0.65rem">{{ b.defaultCurrency }}</td>
                <td style="padding:0.65rem">{{ b.status }}</td>
                <td style="padding:0.65rem">{{ b.createdAt | utcDate }}</td>
                <td style="padding:0.65rem;display:flex;gap:0.4rem">
                  <button type="button" class="adm-btn adm-btn-danger" (click)="suspend(b.id)">Suspend</button>
                  <button type="button" class="adm-btn adm-btn-primary" (click)="activate(b.id)">Activate</button>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class BusinessesPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);
  readonly businesses = signal<BusinessDto[]>([]);

  ngOnInit(): void { this.load(); }

  load(): void {
    this.api.adminListBusinesses().subscribe({ next: (r) => this.businesses.set(r.content), error: () => {} });
  }

  suspend(id: string): void {
    this.api.adminSuspendBusiness(id).subscribe({
      next: () => { this.toast.showWarning('Business suspended'); this.load(); },
      error: () => this.toast.showError('Failed to suspend business'),
    });
  }

  activate(id: string): void {
    this.api.adminActivateBusiness(id).subscribe({
      next: () => { this.toast.showSuccess('Business activated'); this.load(); },
      error: () => this.toast.showError('Failed to activate business'),
    });
  }
}
