import { describe, expect, it } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  it('checks roles and businessId claims cleanly', () => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    const service = TestBed.inject(AuthService);

    service.setSessionForTest(
      'jwt-token-123',
      {
        subject: 'user-1',
        username: 'owner',
        businessId: '11111111-1111-1111-1111-111111111111',
        branchIds: ['branch-1'],
        roles: ['OWNER'],
      },
      ['product:read', 'product:write'],
    );

    expect(service.authenticated()).toBe(true);
    expect(service.businessId()).toBe('11111111-1111-1111-1111-111111111111');
    expect(service.hasRole('OWNER')).toBe(true);
    expect(service.hasAnyRole(['OWNER', 'MANAGER'])).toBe(true);
    expect(service.hasAnyRole(['PLATFORM_ADMIN'])).toBe(false);
    expect(service.hasPermission('product:write')).toBe(true);
    expect(service.hasPermission('admin:suspend')).toBe(false);
  });
});
