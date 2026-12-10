import { Component, inject } from '@angular/core';
import { ToastService } from './toast.service';

@Component({
  selector: 'sa-toast-container',
  standalone: true,
  template: `
    <div class="sa-toasts" aria-live="polite">
      @for (msg of toasts.messages(); track msg.id) {
        <div class="sa-toast" [class]="'sa-toast-' + msg.kind" role="status">
          <span>{{ msg.text }}</span>
          <button type="button" (click)="toasts.dismiss(msg.id)" aria-label="Dismiss">&times;</button>
        </div>
      }
    </div>
  `,
  styles: [
    `
      .sa-toasts {
        position: fixed;
        right: 1rem;
        bottom: 1rem;
        z-index: 9999;
        display: flex;
        flex-direction: column;
        gap: 0.5rem;
        max-width: 24rem;
      }
      .sa-toast {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 0.75rem;
        padding: 0.75rem 1rem;
        border-radius: 0.625rem;
        color: #ffffff;
        font-size: 0.875rem;
        font-weight: 500;
        box-shadow: 0 10px 25px rgba(15, 23, 42, 0.22);
      }
      .sa-toast-success { background: #0f766e; }
      .sa-toast-error { background: #b91c1c; }
      .sa-toast-info { background: #1d4ed8; }
      .sa-toast-warning { background: #b45309; }
      button {
        border: none;
        background: transparent;
        color: inherit;
        font-size: 1.1rem;
        cursor: pointer;
      }
    `,
  ],
})
export class ToastContainerComponent {
  readonly toasts = inject(ToastService);
}
