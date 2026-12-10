import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, inject, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { AUTH_CONFIG, AuthService, authInterceptor } from 'auth';
import { routes } from './app.routes';

const adminAuthConfig = {
  keycloakUrl: 'http://localhost:8180',
  realm: 'store-saas',
  clientId: 'platform-admin-portal',
};

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withInterceptors([authInterceptor])),
    { provide: AUTH_CONFIG, useValue: adminAuthConfig },
    provideAppInitializer(() => inject(AuthService).init(adminAuthConfig)),
  ],
};
