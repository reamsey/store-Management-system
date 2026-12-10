import { Component, input } from '@angular/core';

@Component({
  selector: 'sa-kpi-card',
  standalone: true,
  template: `
    <div class="sa-kpi" [class.accent]="accent()">
      <span class="sa-kpi-label">{{ label() }}</span>
      <strong class="sa-kpi-value">{{ value() }}</strong>
      @if (hint()) {
        <small class="sa-kpi-hint">{{ hint() }}</small>
      }
    </div>
  `,
  styles: [
    `
      .sa-kpi {
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-radius: 0.875rem;
        padding: 1rem 1.25rem;
        display: flex;
        flex-direction: column;
        gap: 0.3rem;
        box-shadow: 0 1px 3px rgba(15, 23, 42, 0.04);
      }
      .sa-kpi.accent {
        border-color: #0f766e;
        background: linear-gradient(135deg, #f0fdfa 0%, #ffffff 100%);
      }
      .sa-kpi-label {
        font-size: 0.8rem;
        color: #64748b;
        font-weight: 600;
        text-transform: uppercase;
        letter-spacing: 0.04em;
      }
      .sa-kpi-value {
        font-size: 1.55rem;
        color: #0f172a;
        font-weight: 700;
      }
      .sa-kpi-hint {
        font-size: 0.78rem;
        color: #475569;
      }
    `,
  ],
})
export class KpiCardComponent {
  readonly label = input.required<string>();
  readonly value = input.required<string>();
  readonly hint = input<string>();
  readonly accent = input(false);
}
