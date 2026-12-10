import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { AuthConfig, AuthUser } from './auth.models';

declare global {
  interface Window {
    __STORESAAS_TEST_AUTH__?: {
      token: string;
      user: AuthUser;
      permissions?: string[];
    };
  }
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private keycloak: Keycloak | null = null;
  private config: AuthConfig | null = null;

  readonly initialized = signal(false);
  readonly authenticated = signal(false);
  readonly token = signal<string | null>(null);
  readonly user = signal<AuthUser | null>(null);
  readonly permissions = signal<string[]>([]);

  readonly roles = computed(() => this.user()?.roles ?? []);
  readonly businessId = computed(() => this.user()?.businessId ?? null);

  async init(config: AuthConfig): Promise<boolean> {
    this.config = config;

    if (typeof window !== 'undefined' && window.__STORESAAS_TEST_AUTH__) {
      const mock = window.__STORESAAS_TEST_AUTH__;
      this.token.set(mock.token);
      this.user.set(mock.user);
      this.permissions.set(mock.permissions ?? []);
      this.authenticated.set(true);
      this.initialized.set(true);
      return true;
    }

    const kc = new Keycloak({
      url: config.keycloakUrl,
      realm: config.realm,
      clientId: config.clientId,
    });
    this.keycloak = kc;

    try {
      const ok = await kc.init({
        onLoad: config.autoLogin === false ? 'check-sso' : 'login-required',
        pkceMethod: 'S256',
        checkLoginIframe: false,
      });
      this.syncFromKeycloak(ok);
      this.initialized.set(true);
      return ok;
    } catch {
      this.authenticated.set(false);
      this.initialized.set(true);
      return false;
    }
  }

  async login(): Promise<void> {
    if (this.keycloak) {
      await this.keycloak.login({ redirectUri: window.location.href });
    }
  }

  async logout(): Promise<void> {
    this.authenticated.set(false);
    this.token.set(null);
    this.user.set(null);
    this.permissions.set([]);
    if (this.keycloak) {
      await this.keycloak.logout({ redirectUri: window.location.origin });
    }
  }

  async getValidToken(): Promise<string | null> {
    if (typeof window !== 'undefined' && window.__STORESAAS_TEST_AUTH__) {
      return window.__STORESAAS_TEST_AUTH__.token;
    }
    if (!this.keycloak || !this.authenticated()) {
      return this.token();
    }
    try {
      const refreshed = await this.keycloak.updateToken(30);
      if (refreshed) {
        this.syncFromKeycloak(true);
      }
      return this.keycloak.token ?? this.token();
    } catch {
      await this.login();
      return null;
    }
  }

  setPermissions(perms: string[]): void {
    this.permissions.set(perms);
  }

  hasRole(role: string): boolean {
    const normalized = role.replace(/^ROLE_/, '');
    return this.roles().some((r) => r.replace(/^ROLE_/, '') === normalized);
  }

  hasAnyRole(allowed: string[]): boolean {
    if (!allowed.length) {
      return true;
    }
    return allowed.some((r) => this.hasRole(r));
  }

  hasPermission(code: string): boolean {
    const perms = this.permissions();
    if (!perms.length) {
      return true;
    }
    return perms.includes(code) || perms.includes('*');
  }

  setSessionForTest(token: string, user: AuthUser, perms: string[] = []): void {
    this.token.set(token);
    this.user.set(user);
    this.permissions.set(perms);
    this.authenticated.set(true);
    this.initialized.set(true);
  }

  private syncFromKeycloak(isAuthenticated: boolean): void {
    this.authenticated.set(isAuthenticated);
    if (!isAuthenticated || !this.keycloak) {
      this.token.set(null);
      this.user.set(null);
      return;
    }
    this.token.set(this.keycloak.token ?? null);
    const parsed = (this.keycloak.tokenParsed ?? {}) as Record<string, unknown>;
    const realmAccess = (parsed['realm_access'] ?? {}) as { roles?: string[] };
    const branchIdsRaw = parsed['branch_ids'];
    this.user.set({
      subject: String(parsed['sub'] ?? ''),
      username: String(parsed['preferred_username'] ?? parsed['sub'] ?? 'user'),
      email: parsed['email'] ? String(parsed['email']) : undefined,
      fullName: parsed['name'] ? String(parsed['name']) : undefined,
      businessId: parsed['business_id'] ? String(parsed['business_id']) : undefined,
      branchIds: Array.isArray(branchIdsRaw) ? branchIdsRaw.map(String) : [],
      roles: Array.isArray(realmAccess.roles) ? realmAccess.roles.map(String) : [],
    });
  }
}
