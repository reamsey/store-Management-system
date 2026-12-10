import { describe, expect, it } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { MoneyPipe } from './pipes';
import { I18nService } from 'i18n';

describe('MoneyPipe', () => {
  it('formats USD and converts to KHR cleanly', () => {
    TestBed.configureTestingModule({ providers: [MoneyPipe] });
    const i18n = TestBed.inject(I18nService);
    const pipe = TestBed.runInInjectionContext(() => new MoneyPipe());

    i18n.setCurrency('USD');
    expect(pipe.transform(15.5, 'USD')).toBe('$15.50');

    i18n.setExchangeRate(4050);
    i18n.setCurrency('KHR');
    expect(pipe.transform(2, 'USD')).toBe('៛8,100');
  });
});
