import { Injectable, signal } from '@angular/core';
import { CurrencyCode, LanguageCode, TRANSLATIONS } from './translations';

@Injectable({ providedIn: 'root' })
export class I18nService {
  readonly lang = signal<LanguageCode>(this.readStoredLang());
  readonly currency = signal<CurrencyCode>(this.readStoredCurrency());
  readonly exchangeRateKhr = signal<number>(4050);

  setLanguage(lang: LanguageCode): void {
    this.lang.set(lang);
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem('storesaas.lang', lang);
    }
  }

  setCurrency(currency: CurrencyCode): void {
    this.currency.set(currency);
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem('storesaas.currency', currency);
    }
  }

  setExchangeRate(rate: number): void {
    if (Number.isFinite(rate) && rate > 0) {
      this.exchangeRateKhr.set(rate);
    }
  }

  t(key: string): string {
    const current = this.lang();
    return TRANSLATIONS[current][key] ?? TRANSLATIONS.en[key] ?? key;
  }

  convertAmount(amount: number, from: CurrencyCode, to: CurrencyCode): number {
    if (from === to) {
      return amount;
    }
    const rate = this.exchangeRateKhr();
    return from === 'USD' ? Math.round(amount * rate) : Number((amount / rate).toFixed(2));
  }

  formatMoney(amount: number | string | null | undefined, currency?: CurrencyCode): string {
    const num = Number(amount ?? 0);
    const active = currency ?? this.currency();
    if (active === 'KHR') {
      return `៛${Math.round(num).toLocaleString('en-US')}`;
    }
    return `$${num.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  }

  private readStoredLang(): LanguageCode {
    if (typeof localStorage === 'undefined') {
      return 'en';
    }
    return localStorage.getItem('storesaas.lang') === 'km' ? 'km' : 'en';
  }

  private readStoredCurrency(): CurrencyCode {
    if (typeof localStorage === 'undefined') {
      return 'USD';
    }
    return localStorage.getItem('storesaas.currency') === 'KHR' ? 'KHR' : 'USD';
  }
}
