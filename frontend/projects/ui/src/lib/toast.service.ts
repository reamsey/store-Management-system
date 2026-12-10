import { Injectable, signal } from '@angular/core';

export interface ToastMessage {
  id: number;
  kind: 'success' | 'error' | 'info' | 'warning';
  text: string;
}

@Injectable({ providedIn: 'root' })
export class ToastService {
  private seq = 1;
  readonly messages = signal<ToastMessage[]>([]);

  showSuccess(text: string): void {
    this.push('success', text);
  }

  showError(text: string): void {
    this.push('error', text);
  }

  showInfo(text: string): void {
    this.push('info', text);
  }

  showWarning(text: string): void {
    this.push('warning', text);
  }

  dismiss(id: number): void {
    this.messages.update((items) => items.filter((m) => m.id !== id));
  }

  private push(kind: ToastMessage['kind'], text: string): void {
    const id = this.seq++;
    this.messages.update((items) => [...items, { id, kind, text }]);
    setTimeout(() => this.dismiss(id), 4500);
  }
}
