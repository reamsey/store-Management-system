import { Component, inject } from '@angular/core';
import { I18nService } from './i18n.service';
import { CurrencyCode, LanguageCode } from './translations';

@Component({
  selector: 'sa-language-switcher',
  standalone: true,
  template: `
    <div class="sa-switcher" role="group" aria-label="Language and currency selector">
      <button
        type="button"
        class="sa-pill"
        [class.active]="i18n.lang() === 'en'"
        (click)="switchLang('en')">
        EN
      </button>
      <button
        type="button"
        class="sa-pill"
        [class.active]="i18n.lang() === 'km'"
        (click)="switchLang('km')">
        ខ្មែរ
      </button>
      <span class="sa-sep">|</span>
      <button
        type="button"
        class="sa-pill"
        [class.active]="i18n.currency() === 'USD'"
        (click)="switchCurrency('USD')">
        USD
      </button>
      <button
        type="button"
        class="sa-pill"
        [class.active]="i18n.currency() === 'KHR'"
        (click)="switchCurrency('KHR')">
        KHR
      </button>
    </div>
  `,
  styles: [
    `
      .sa-switcher {
        display: inline-flex;
        align-items: center;
        gap: 0.25rem;
        background: rgba(15, 23, 42, 0.06);
        padding: 0.25rem 0.5rem;
        border-radius: 9999px;
      }
      .sa-pill {
        border: none;
        background: transparent;
        padding: 0.25rem 0.55rem;
        border-radius: 9999px;
        font-size: 0.8rem;
        font-weight: 600;
        cursor: pointer;
        color: #334155;
      }
      .sa-pill.active {
        background: #0f172a;
        color: #ffffff;
      }
      .sa-sep {
        color: #94a3b8;
        margin: 0 0.125rem;
      }
    `,
  ],
})
export class LanguageSwitcherComponent {
  readonly i18n = inject(I18nService);

  switchLang(lang: LanguageCode): void {
    this.i18n.setLanguage(lang);
  }

  switchCurrency(currency: CurrencyCode): void {
    this.i18n.setCurrency(currency);
  }
}
