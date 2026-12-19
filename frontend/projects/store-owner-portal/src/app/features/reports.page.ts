import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { REPORT_GROUPS } from './report-catalog';

@Component({
  selector: 'app-reports-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="sa-page">
      <div class="sa-toolbar">
        <div>
          <h2 style="margin:0">Business &amp; Sales Reports</h2>
          <small style="color:#64748b">Choose a report below to open it on its own page.</small>
        </div>
      </div>

      @for (group of groups; track group.id) {
        <section class="sa-card">
          <div style="margin-bottom:0.85rem">
            <h3 style="margin:0">{{ group.title }}</h3>
            <small style="color:#64748b">{{ group.description }}</small>
          </div>
          <div
            style="
              display:grid;
              grid-template-columns:repeat(auto-fill,minmax(240px,1fr));
              gap:0.75rem;
            ">
            @for (item of group.items; track item.key) {
              <a
                [routerLink]="['/reports', item.key]"
                style="
                  display:flex;
                  flex-direction:column;
                  justify-content:space-between;
                  gap:0.5rem;
                  padding:0.95rem 1rem;
                  border:1px solid #e2e8f0;
                  border-radius:10px;
                  background:#f8fafc;
                  color:inherit;
                  text-decoration:none;
                ">
                <div>
                  <div style="font-weight:700;font-size:0.98rem;color:#0f172a">{{ item.title }}</div>
                  <p style="margin:0.35rem 0 0;font-size:0.83rem;color:#475569;line-height:1.4">
                    {{ item.description }}
                  </p>
                </div>
                <span style="font-size:0.82rem;font-weight:600;color:#0f766e">Open Report →</span>
              </a>
            }
          </div>
        </section>
      }
    </div>
  `,
})
export class ReportsPageComponent {
  readonly groups = REPORT_GROUPS;
}
