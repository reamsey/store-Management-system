import { describe, expect, it } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from 'auth';
import { App } from './app';

describe('POS App', () => {
  it('renders POS Terminal shell for CASHIER role', () => {
    TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([])],
    });
    const auth = TestBed.inject(AuthService);
    auth.setSessionForTest('tok-pos', {
      subject: 'cashier-1',
      username: 'cashier',
      businessId: '11111111-1111-1111-1111-111111111111',
      branchIds: [],
      roles: ['CASHIER'],
    });

    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('POS Terminal');
  });
});
