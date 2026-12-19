import { Routes } from '@angular/router';
import { roleGuard } from 'auth';

const ownerRoles = ['OWNER', 'MANAGER', 'STOCK_KEEPER', 'ACCOUNTANT'];

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  {
    path: 'dashboard',
    canActivate: [roleGuard(ownerRoles)],
    loadComponent: () => import('./features/dashboard.page').then((m) => m.DashboardPageComponent),
  },
  {
    path: 'products',
    canActivate: [roleGuard(['OWNER', 'MANAGER', 'STOCK_KEEPER'])],
    loadComponent: () => import('./features/products.page').then((m) => m.ProductsPageComponent),
  },
  {
    path: 'partners',
    canActivate: [roleGuard(['OWNER', 'MANAGER'])],
    loadComponent: () => import('./features/partners.page').then((m) => m.PartnersPageComponent),
  },
  {
    path: 'purchases',
    canActivate: [roleGuard(['OWNER', 'MANAGER', 'STOCK_KEEPER'])],
    loadComponent: () => import('./features/purchases.page').then((m) => m.PurchasesPageComponent),
  },
  {
    path: 'inventory',
    canActivate: [roleGuard(['OWNER', 'MANAGER', 'STOCK_KEEPER'])],
    loadComponent: () => import('./features/inventory.page').then((m) => m.InventoryPageComponent),
  },
  {
    path: 'sales',
    canActivate: [roleGuard(['OWNER', 'MANAGER', 'ACCOUNTANT'])],
    loadComponent: () => import('./features/sales.page').then((m) => m.SalesPageComponent),
  },
  {
    path: 'payments',
    canActivate: [roleGuard(['OWNER', 'MANAGER', 'ACCOUNTANT'])],
    loadComponent: () => import('./features/payments.page').then((m) => m.PaymentsPageComponent),
  },
  {
    path: 'staff',
    canActivate: [roleGuard(['OWNER'])],
    loadComponent: () => import('./features/staff.page').then((m) => m.StaffPageComponent),
  },
  {
    path: 'reports',
    canActivate: [roleGuard(['OWNER', 'MANAGER', 'ACCOUNTANT'])],
    loadComponent: () => import('./features/reports.page').then((m) => m.ReportsPageComponent),
  },
  {
    path: 'reports/:reportKey',
    canActivate: [roleGuard(['OWNER', 'MANAGER', 'ACCOUNTANT'])],
    loadComponent: () => import('./features/report-detail.page').then((m) => m.ReportDetailPageComponent),
  },
  {
    path: 'subscription',
    canActivate: [roleGuard(['OWNER'])],
    loadComponent: () => import('./features/subscription.page').then((m) => m.SubscriptionPageComponent),
  },
  {
    path: 'settings',
    canActivate: [roleGuard(['OWNER', 'MANAGER'])],
    loadComponent: () => import('./features/settings.page').then((m) => m.SettingsPageComponent),
  },
  {
    path: 'unauthorized',
    loadComponent: () => import('./features/unauthorized.page').then((m) => m.UnauthorizedPageComponent),
  },
];
