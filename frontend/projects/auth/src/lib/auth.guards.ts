import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  if (auth.authenticated()) {
    return true;
  }
  void auth.login();
  return false;
};

export function roleGuard(allowedRoles: string[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.authenticated()) {
      void auth.login();
      return false;
    }
    if (auth.hasAnyRole(allowedRoles)) {
      return true;
    }
    return router.createUrlTree(['/unauthorized']);
  };
}
