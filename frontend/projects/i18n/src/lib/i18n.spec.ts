import { describe, expect, it } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { I18nService } from './i18n.service';

describe('I18nService', () => {
  it('switches between English and Khmer and converts USD/KHR', () => {
    TestBed.configureTestingModule({});
    const service = TestBed.inject(I18nService);

    service.setLanguage('en');
    expect(service.t('nav.products')).toBe('Products');

    service.setLanguage('km');
    expect(service.t('nav.products')).toBe('ផលិតផល');

    service.setExchangeRate(4050);
    expect(service.convertAmount(10, 'USD', 'KHR')).toBe(40500);
    expect(service.formatMoney(12.5, 'USD')).toBe('$12.50');
    expect(service.formatMoney(50625, 'KHR')).toBe('៛50,625');
  });
});
