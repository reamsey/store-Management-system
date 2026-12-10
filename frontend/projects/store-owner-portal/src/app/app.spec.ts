import { describe, expect, it } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from 'auth';
import { App } from './app';

describe('Store Owner Portal App', () => {
  it('renders Store Owner Portal shell for authenticated OWNER', () => {
    TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    const auth = TestBed.inject(AuthService);
    auth.setSessionForTest('tok', {
      subject: 'owner-1',
      username: 'owner',
      businessId: '11111111-1111-1111-1111-111111111111',
      branchIds: [],
      roles: ['OWNER'],
    });

    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Store Owner Portal');
    expect(compiled.textContent).toContain('Products');
    expect(compiled.textContent).toContain('Purchases');
  });
});
