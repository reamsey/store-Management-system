import { Routes } from '@angular/router';
import { roleGuard } from 'auth';

const adminOnly = ['PLATFORM_ADMIN'];

export const routes: Routes = [
  { path: '', redirectTo: 'businesses', pathMatch: 'full' },
  {
    path: 'businesses',
    canActivate: [roleGuard(adminOnly)],
    loadComponent: () => import('./features/businesses.page').then((m) => m.BusinessesPageComponent),
  },
  {
    path: 'plans',
    canActivate: [roleGuard(adminOnly)],
    loadComponent: () => import('./features/plans.page').then((m) => m.PlansPageComponent),
  },
  {
    path: 'units',
    canActivate: [roleGuard(adminOnly)],
    loadComponent: () => import('./features/units.page').then((m) => m.UnitsPageComponent),
  },
  {
    path: 'users',
    canActivate: [roleGuard(adminOnly)],
    loadComponent: () => import('./features/users.page').then((m) => m.UsersPageComponent),
  },
  {
    path: 'inventory',
    canActivate: [roleGuard(adminOnly)],
    loadComponent: () => import('./features/inventory.page').then((m) => m.AdminInventoryPageComponent),
  },
  {
    path: 'moderation',
    canActivate: [roleGuard(adminOnly)],
    loadComponent: () => import('./features/moderation.page').then((m) => m.ModerationPageComponent),
  },
  {
    path: 'reports',
    canActivate: [roleGuard(adminOnly)],
    loadComponent: () => import('./features/platform-reports.page').then((m) => m.PlatformReportsPageComponent),
  },
  {
    path: 'unauthorized',
    loadComponent: () => import('./features/unauthorized.page').then((m) => m.UnauthorizedPageComponent),
  },
];
