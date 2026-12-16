import { Component, OnInit, inject, signal } from '@angular/core';
import { GatewayApiClient, PlanDto, SubscriptionDto } from 'api-client';
import { TranslatePipe } from 'i18n';
import { MoneyPipe, ToastService, UtcDatePipe } from 'ui';

@Component({
  selector: 'app-subscription-page',
  standalone: true,
  imports: [TranslatePipe, MoneyPipe, UtcDatePipe],
  template: `
    <div class="sa-page">
      <h2>{{ 'nav.subscription' | t }}</h2>
      @if (subscription(); as sub) {
        <div class="sa-card">
          <h3>Current Plan: {{ sub.planCode }}</h3>
          <p>Status: <strong>{{ sub.status }}</strong></p>
          @if (sub.trialEndsAt) {
            <p>Trial Ends: {{ sub.trialEndsAt | utcDate }}</p>
          }
          @if (sub.currentPeriodStart || sub.currentPeriodEnd) {
            <p>Period: {{ sub.currentPeriodStart | utcDate }} to {{ sub.currentPeriodEnd | utcDate }}</p>
          }
        </div>
      }
      <div class="sa-grid-kpi">
        @for (plan of plans(); track plan.id) {
          <div class="sa-card">
            <h3>{{ plan.name }} ({{ plan.code }})</h3>
            <p>{{ plan.monthlyPrice | money }} / month</p>
            <button type="button" class="sa-btn sa-btn-primary" (click)="upgrade(plan.code)">
              Select Plan
            </button>
          </div>
        }
      </div>
    </div>
  `,
})
export class SubscriptionPageComponent implements OnInit {
  private readonly api = inject(GatewayApiClient);
  private readonly toast = inject(ToastService);

  readonly subscription = signal<SubscriptionDto | null>(null);
  readonly plans = signal<PlanDto[]>([]);

  ngOnInit(): void {
    this.api.getCurrentSubscription().subscribe({ next: (s) => this.subscription.set(s), error: () => {} });
    this.api.listPlans().subscribe({ next: (p) => this.plans.set(p), error: () => {} });
  }

  upgrade(planCode: string): void {
    this.api.upgradePlan(planCode).subscribe({
      next: (s) => {
        this.subscription.set(s);
        this.toast.showSuccess(`Subscription updated to ${planCode}`);
      },
      error: () => this.toast.showError('Failed to update plan'),
    });
  }
}
