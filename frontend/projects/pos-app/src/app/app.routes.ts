import { Routes } from '@angular/router';
import { roleGuard } from 'auth';

const posRoles = ['CASHIER', 'OWNER', 'MANAGER'];

export const routes: Routes = [
  { path: '', redirectTo: 'sell', pathMatch: 'full' },
  {
    path: 'sell',
    canActivate: [roleGuard(posRoles)],
    loadComponent: () => import('./features/pos-terminal.page').then((m) => m.PosTerminalPageComponent),
  },
  {
    path: 'returns',
    canActivate: [roleGuard(posRoles)],
    loadComponent: () => import('./features/pos-returns.page').then((m) => m.PosReturnsPageComponent),
  },
  {
    path: 'reports',
    canActivate: [roleGuard(posRoles)],
    loadComponent: () => import('./features/pos-reports.page').then((m) => m.PosReportsPageComponent),
  },
  {
    path: 'reports/:reportKey',
    canActivate: [roleGuard(posRoles)],
    loadComponent: () => import('./features/pos-reports.page').then((m) => m.PosReportsPageComponent),
  },
  {
    path: 'unauthorized',
    loadComponent: () => import('./features/unauthorized.page').then((m) => m.UnauthorizedPageComponent),
  },
];
