import { InjectionToken } from '@angular/core';

export interface AuthConfig {
  keycloakUrl: string;
  realm: string;
  clientId: string;
  autoLogin?: boolean;
}

export interface AuthUser {
  subject: string;
  username: string;
  email?: string;
  fullName?: string;
  businessId?: string;
  branchIds: string[];
  roles: string[];
}

export const AUTH_CONFIG = new InjectionToken<AuthConfig>('AUTH_CONFIG');
