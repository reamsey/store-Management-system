import { Pipe, PipeTransform, inject } from '@angular/core';
import { CurrencyCode, I18nService } from 'i18n';

@Pipe({
  name: 'money',
  standalone: true,
  pure: false,
})
export class MoneyPipe implements PipeTransform {
  private readonly i18n = inject(I18nService);

  transform(value: number | string | null | undefined, sourceCurrency: CurrencyCode = 'USD'): string {
    const active = this.i18n.currency();
    const numeric = Number(value ?? 0);
    const converted = this.i18n.convertAmount(numeric, sourceCurrency, active);
    return this.i18n.formatMoney(converted, active);
  }
}

export function formatDateTime(value: string | Date | null | undefined): string {
  if (!value) {
    return '-';
  }
  const date = typeof value === 'string' ? new Date(value) : value;
  if (Number.isNaN(date.getTime())) {
    return String(value);
  }
  return date.toLocaleString('en-US', {
    year: 'numeric',
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });
}

@Pipe({
  name: 'utcDate',
  standalone: true,
})
export class UtcDatePipe implements PipeTransform {
  transform(value: string | Date | null | undefined): string {
    return formatDateTime(value);
  }
}
