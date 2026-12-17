import { describe, expect, it } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { MoneyPipe, UtcDatePipe, formatDateTime } from './pipes';
import { ProductImageComponent } from './product-image.component';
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

describe('UtcDatePipe & formatDateTime', () => {
  it('formats ISO datetime strings with date and time including seconds', () => {
    const pipe = new UtcDatePipe();
    expect(pipe.transform(undefined)).toBe('-');
    expect(pipe.transform(null)).toBe('-');

    const formatted = formatDateTime('2026-12-15T03:22:16Z');
    expect(formatted).toContain('2026');
    expect(formatted).toMatch(/\d{2}:\d{2}:\d{2}/);
    expect(pipe.transform('2026-12-15T03:22:16Z')).toBe(formatted);
  });
});

describe('ProductImageComponent', () => {
  it('renders fallback SVG initials when no mediaId is provided', () => {
    TestBed.configureTestingModule({ imports: [ProductImageComponent] });
    const fixture = TestBed.createComponent(ProductImageComponent);
    fixture.componentRef.setInput('name', 'Matcha Bottle');
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('MB');
    expect((fixture.nativeElement as HTMLElement).querySelector('svg')).not.toBeNull();
  });
});
