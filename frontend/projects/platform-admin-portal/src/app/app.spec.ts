import { describe, expect, it } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from 'auth';
import { App } from './app';

describe('Platform Admin Portal App', () => {
  it('renders Platform Admin Portal shell for PLATFORM_ADMIN role', () => {
    TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([])],
    });
    const auth = TestBed.inject(AuthService);
    auth.setSessionForTest('tok-admin', {
      subject: 'admin-1',
      username: 'admin',
      businessId: '11111111-1111-1111-1111-111111111111',
      branchIds: [],
      roles: ['PLATFORM_ADMIN'],
    });

    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Platform Admin Portal');
    expect(fixture.nativeElement.textContent).toContain('Businesses');
  });
});
